package com.training.trackplanner.analysis.coach

import android.content.Context
import com.training.trackplanner.data.AiProgramMode
import com.training.trackplanner.data.GeneratedProgramSkeleton
import com.training.trackplanner.data.v22.AiProgramReview
import com.training.trackplanner.data.v22.AiProgramReviewSession
import com.training.trackplanner.data.v22.BCoachMultiobjectiveDecision
import com.training.trackplanner.data.v22.V22GenerationRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

internal enum class AiProgramStage { Idle, Checking, Consent, Collecting, Requesting, Validating, Comparing, Ready, Error }

internal data class AiProgramState(
    val stage: AiProgramStage = AiProgramStage.Idle,
    val mode: AiProgramMode = AiProgramMode.IMPROVE,
    val consideration: String = "",
    val consentRoute: AiModelSelection? = null,
    val error: AiCoachError? = null,
    val review: AiProgramReview? = null,
    val selectedId: String = "ORIGINAL"
) {
    val busy get() = stage in setOf(AiProgramStage.Checking, AiProgramStage.Collecting,
        AiProgramStage.Requesting, AiProgramStage.Validating, AiProgramStage.Comparing)
}

internal class AiProgramController(
    private val scope: CoroutineScope,
    private val context: Context,
    private val account: AiCoachLocalStore,
    private val remote: OpenRouterAiCoach,
    private val prepare: suspend (V22GenerationRequest, GeneratedProgramSkeleton, BCoachMultiobjectiveDecision?) -> AiProgramReviewSession
) {
    private val mutable = MutableStateFlow(AiProgramState())
    val state = mutable.asStateFlow()
    private var task: Job? = null

    fun mode(mode: AiProgramMode) {
        if (!mutable.value.busy) mutable.update { it.copy(mode = mode, review = null, stage = AiProgramStage.Idle) }
    }

    fun consideration(value: String) {
        if (!mutable.value.busy && value.length <= AiRequestConsideration.MAX_LENGTH) mutable.update { it.copy(consideration = value) }
    }

    fun select(id: String) { mutable.update { it.copy(selectedId = id) } }

    fun request(
        original: GeneratedProgramSkeleton, request: V22GenerationRequest, previous: BCoachMultiobjectiveDecision?,
        korean: Boolean, consent: Boolean = false
    ) {
        if (mutable.value.busy) return
        val pending = mutable.value
        mutable.update { it.copy(stage = AiProgramStage.Checking, error = null, review = null) }
        task = scope.launch {
            try {
                val consideration = AiRequestConsideration.fromDraft(pending.consideration)
                val key = withContext(Dispatchers.IO) { account.requestKey() } ?: throw AiCoachFailure(AiCoachError.Account)
                val route = remote.preflight(key)
                val allowed = withContext(Dispatchers.IO) {
                    if (consent && pending.consentRoute == route.selection) account.setProgramConsent(true, route.selection)
                    (!consent || pending.consentRoute == route.selection) && account.hasProgramConsent(route.selection)
                }
                if (!allowed) {
                    mutable.update { it.copy(stage = AiProgramStage.Consent, consentRoute = route.selection) }
                    return@launch
                }
                mutable.update { it.copy(stage = AiProgramStage.Collecting) }
                val session = withContext(Dispatchers.IO) { prepare(request, original, previous) }
                val id = UUID.randomUUID().toString()
                val (input, schema, prompt) = withContext(Dispatchers.Default) {
                    val payload = AiPlanWire.programInput(session, id, pending.mode)
                    val planFormat = context.assets.open("ai-plan/response.json").bufferedReader().use {
                        checkNotNull(jsonObject(it.readText()))
                    }
                    val system = context.assets.open("ai-plan/program_prompt.txt").bufferedReader().use { it.readText() }
                    Triple(payload, AiPlanWire.programSchema(planFormat), system +
                        if (korean) "\nWrite the explanation in Korean." else "\nWrite the explanation in English.")
                }
                mutable.update { it.copy(stage = AiProgramStage.Requesting) }
                var model = route.model
                val answers = remote.program(key, route, input, id, prompt, schema, pending.mode, session.draft.commandLimit,
                    consideration, onModel = { model = it }, beforePost = {
                        if (account.activeKey() != key || !account.hasProgramConsent(route.selection))
                            throw AiCoachFailure(AiCoachError.InputRejected)
                    }, onValidating = { mutable.update { it.copy(stage = AiProgramStage.Validating) } })
                mutable.update { it.copy(stage = AiProgramStage.Comparing) }
                val review = withContext(Dispatchers.Default) { session.review(answers, model, route.providerName) }
                mutable.update { it.copy(stage = AiProgramStage.Ready, review = review, selectedId = "ORIGINAL") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: AiCoachFailure) {
                mutable.update { it.copy(stage = AiProgramStage.Error, error = failure.error) }
            } catch (_: Exception) {
                mutable.update { it.copy(stage = AiProgramStage.Error, error = AiCoachError.InputRejected) }
            }
        }
    }

    fun approve(current: GeneratedProgramSkeleton): GeneratedProgramSkeleton? {
        val result = mutable.value.review ?: return null
        if (current != result.original) return null
        val selected = result.candidates.firstOrNull { it.id == mutable.value.selectedId } ?: return null
        if (selected.id == "ORIGINAL") return current
        val proposal = selected.proposal ?: return null
        val fingerprint = proposal.decision.proposalFingerprint ?: return null
        val plan = proposal.accept(fingerprint, current).skeleton ?: return null
        val metadata = org.json.JSONObject(plan.planningMetadataJson ?: "{}")
            .put("aiProgramModel", result.model).put("aiProgramProvider", result.provider)
        return plan.copy(planningMetadataJson = metadata.toString())
    }

    fun clearServiceFailure() {
        mutable.update {
            if (it.stage == AiProgramStage.Error)
                it.copy(stage = AiProgramStage.Idle, error = null, consentRoute = null)
            else it
        }
    }

    fun withdraw() {
        if (mutable.value.busy) return
        scope.launch { withContext(Dispatchers.IO) { account.setProgramConsent(false) } }
    }

    fun cancel() {
        task?.cancel()
        task = null
        mutable.value = AiProgramState()
    }
}
