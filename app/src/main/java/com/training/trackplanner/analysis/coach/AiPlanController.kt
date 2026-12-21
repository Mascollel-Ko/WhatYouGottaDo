package com.training.trackplanner.analysis.coach

import android.content.Context
import com.google.gson.JsonParser
import com.training.trackplanner.data.AiPlanConflict
import com.training.trackplanner.data.AiPlanPreview
import com.training.trackplanner.data.AiPlanRecommendation
import com.training.trackplanner.data.AiPlanSimulation
import com.training.trackplanner.data.AiPlanStore
import com.training.trackplanner.data.AiPlanWindow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal enum class AiPlanStage { Idle, Model, Consent, Connect, Checking, Collecting, Requesting, PreparingResult, Applying, Restoring, Applied, Restored, Conflict, Error }

internal data class AiPlanViewState(
    val window: AiPlanWindow = AiPlanWindow.current(1), val stage: AiPlanStage = AiPlanStage.Idle, val preview: AiPlanPreview? = null,
    val hasUndo: Boolean = false, val hasConsent: Boolean = false, val error: AiCoachError? = null,
    val retryAt: Instant? = null,
    val consentRoute: AiModelSelection? = null, val recommend: Boolean? = null,
    val focus: AiCoachScope = AiCoachScope.OVERALL,
    val modelUsed: String? = null,
    val providerUsed: String? = null
) {
    val busy: Boolean get() = stage in setOf(AiPlanStage.Checking, AiPlanStage.Collecting, AiPlanStage.Requesting,
        AiPlanStage.PreparingResult, AiPlanStage.Applying, AiPlanStage.Restoring)
}

internal class AiPlanController(
    private val scope: CoroutineScope, private val context: Context, private val data: AiPlanStore,
    private val account: AiCoachLocalStore, private val remote: OpenRouterAiCoach
) {
    private val mutable = MutableStateFlow(AiPlanViewState())
    val state: StateFlow<AiPlanViewState> = mutable.asStateFlow()
    private val draft = MutableStateFlow("")
    val consideration = draft.asStateFlow()
    private var action: Job? = null

    fun open(focus: AiCoachScope) {
        mutable.update {
            if (it.busy) it
            else it.copy(focus = focus, preview = null, stage = AiPlanStage.Idle, error = null, retryAt = null)
        }
        refresh()
    }

    fun refresh() {
        if (mutable.value.busy) return
        val window = AiPlanWindow.current(mutable.value.window.weeks)
        mutable.update { if (it.window == window) it else it.copy(window = window, preview = null, recommend = null) }
        scope.launch {
            val consent = withContext(Dispatchers.IO) { runCatching { account.hasStoredPlanConsent() }.getOrDefault(false) }
            val undo = runCatching { data.hasUndo() }.getOrDefault(false)
            val recommend = runCatching { data.needsRecommendation(window) }.getOrNull()
            mutable.update {
                val updated = it.copy(hasUndo = undo, hasConsent = consent)
                if (it.window == window && !it.busy && it.preview == null) updated.copy(recommend = recommend) else updated
            }
        }
    }

    fun select(weeks: Int) {
        if (!mutable.value.busy && weeks in setOf(1, 2, 4) && weeks != mutable.value.window.weeks) {
            mutable.update { it.copy(window = AiPlanWindow.current(weeks), preview = null, recommend = null,
                stage = AiPlanStage.Idle, error = null) }
            refresh()
        }
    }

    fun editConsideration(value: String) {
        if (!mutable.value.busy && value.length <= AiRequestConsideration.MAX_LENGTH) draft.value = value
    }

    fun request(korean: Boolean, consent: Boolean = false) = start(AiPlanStage.Checking) {
        mutable.update { it.copy(preview = null, modelUsed = null, providerUsed = null) }
        val consideration = AiRequestConsideration.fromDraft(draft.value)
        val key = withContext(Dispatchers.IO) { account.requestKey() }
        if (key == null) {
            mutable.update { it.copy(stage = AiPlanStage.Connect) }
            return@start
        }
        val route = remote.preflight(key)
        val selection = if (route.workoutApproved) route.selection else remote.selection()
        val allowed = withContext(Dispatchers.IO) {
            if (consent && mutable.value.consentRoute == selection) account.setPlanConsent(true, selection)
            (!consent || mutable.value.consentRoute == selection) && account.hasPlanConsent(selection)
        }
        mutable.update { it.copy(hasConsent = allowed) }
        if (!allowed) {
            mutable.update { it.copy(stage = AiPlanStage.Consent, consentRoute = selection) }
            return@start
        }
        mutable.update { it.copy(stage = AiPlanStage.Collecting) }
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val window = AiPlanWindow(now.atZone(zone).toLocalDate(), zone, mutable.value.window.weeks)
        mutable.update { it.copy(window = window) }
        val captured = data.capture(window, now, mutable.value.focus)
        mutable.update { it.copy(recommend = captured.data.needsRecommendation) }
        val requestId = UUID.randomUUID().toString()
        val payload = withContext(Dispatchers.Default) { AiPlanWire.input(captured, requestId) }
        val (prompt, format) = withContext(Dispatchers.IO) {
            val instructions = context.assets.open("ai-plan/prompt.txt").bufferedReader().use { it.readText().trim() }
            val language = if (korean) "Write the explanation in Korean." else "Write the explanation in English."
            val schema = context.assets.open("ai-plan/response.json").bufferedReader().use { JsonParser.parseReader(it).asJsonObject }
            "$instructions\n$language" to schema
        }
        mutable.update { it.copy(stage = AiPlanStage.Requesting) }
        var modelUsed: String? = null
        val answer = try {
            remote.plan(key, route, payload, requestId, prompt, format, consideration, onModel = { modelUsed = it }) {
                if (account.activeKey() != key || !account.hasPlanConsent(selection)) throw AiCoachFailure(AiCoachError.InputRejected)
            }
        } catch (failure: AiCoachFailure) {
            if (consideration != null || !captured.data.needsRecommendation || failure.error !in setOf(
                    AiCoachError.AnswerTruncated, AiCoachError.AnswerEmpty, AiCoachError.AnswerInvalid
                )) throw failure
            mutable.update { it.copy(stage = AiPlanStage.PreparingResult) }
            val draft = withContext(Dispatchers.Default) {
                AiPlanRecommendation.fromHistory(captured.data, requestId, korean)
            } ?: throw failure
            mutable.update { it.copy(stage = AiPlanStage.Idle, preview = draft) }
            return@start
        }
        mutable.update { it.copy(stage = AiPlanStage.PreparingResult) }
        val preview = withContext(Dispatchers.Default) {
            // A history-based draft cannot interpret typed constraints.
            if (consideration == null) AiPlanRecommendation.preview(captured.data, answer, korean)
            else AiPlanSimulation.build(captured.data, answer)
        }
        mutable.update { it.copy(stage = AiPlanStage.Idle, preview = preview, modelUsed = modelUsed, providerUsed = route.providerName) }
    }

    fun apply() {
        val preview = mutable.value.preview?.takeIf { it.changes.isNotEmpty() } ?: return
        start(AiPlanStage.Applying) {
            data.apply(preview, LocalDate.now(), ZoneId.systemDefault())
            draft.value = ""
            mutable.update { it.copy(stage = AiPlanStage.Applied, preview = null, hasUndo = true) }
            refresh()
        }
    }

    fun undo() = start(AiPlanStage.Restoring) {
        data.undo()
        mutable.update { it.copy(stage = AiPlanStage.Restored, hasUndo = false, preview = null) }
        refresh()
    }

    fun clearServiceFailure() {
        mutable.update {
            if (it.stage == AiPlanStage.Error || it.stage == AiPlanStage.Connect || it.stage == AiPlanStage.Model)
                it.copy(stage = AiPlanStage.Idle, error = null, consentRoute = null, retryAt = null)
            else it
        }
    }

    fun withdraw() {
        if (mutable.value.busy) return
        scope.launch {
            try {
                withContext(Dispatchers.IO) { account.setPlanConsent(false) }
                mutable.update { it.copy(hasConsent = false, preview = null) }
            } catch (_: java.io.IOException) {
                mutable.update { it.copy(stage = AiPlanStage.Error, error = AiCoachError.Storage) }
            }
        }
    }

    fun close() {
        if (mutable.value.stage in setOf(AiPlanStage.Applying, AiPlanStage.Restoring)) return
        cancel()
        draft.value = ""
    }

    fun cancel() {
        if (mutable.value.stage in setOf(AiPlanStage.Applying, AiPlanStage.Restoring)) return
        action?.cancel()
        mutable.update { it.copy(stage = AiPlanStage.Idle, error = null) }
    }

    private fun start(stage: AiPlanStage, block: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(stage = stage, error = null, retryAt = null) }
        action = scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: AiPlanConflict) {
                mutable.update { it.copy(stage = AiPlanStage.Conflict, preview = null) }
            } catch (failure: AiCoachFailure) {
                mutable.update {
                    if (stage == AiPlanStage.Checking && failure.error.needsWorkoutModel()) it.copy(stage = AiPlanStage.Model)
                    else it.copy(stage = AiPlanStage.Error, error = failure.error, retryAt = failure.retryAt)
                }
            } catch (_: Exception) {
                mutable.update { it.copy(stage = AiPlanStage.Error, error = AiCoachError.Storage) }
            }
        }
    }
}
