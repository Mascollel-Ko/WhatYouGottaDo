package com.training.trackplanner.analysis.coach

import android.content.Context
import com.google.gson.JsonParser
import com.training.trackplanner.data.AiPlanConflict
import com.training.trackplanner.data.AiPlanEmpty
import com.training.trackplanner.data.AiPlanPreview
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

internal enum class AiPlanStage { Idle, Model, Consent, Connect, Checking, Collecting, Requesting, PreparingResult, Applying, Restoring, Applied, Restored, Empty, Conflict, Error }

internal data class AiPlanViewState(
    val weeks: Int = 1, val stage: AiPlanStage = AiPlanStage.Idle, val preview: AiPlanPreview? = null,
    val hasUndo: Boolean = false, val hasConsent: Boolean = false, val error: AiCoachError? = null,
    val retryAt: Instant? = null,
    val consentRoute: AiModelSelection? = null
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
    private var action: Job? = null

    fun refresh() {
        if (mutable.value.busy) return
        scope.launch {
            val consent = withContext(Dispatchers.IO) { runCatching { account.hasPlanConsent(remote.selection()) }.getOrDefault(false) }
            val undo = runCatching { data.hasUndo() }.getOrDefault(false)
            mutable.update { it.copy(hasUndo = undo, hasConsent = consent) }
        }
    }

    fun select(weeks: Int) {
        if (!mutable.value.busy && weeks in setOf(1, 2, 4) && weeks != mutable.value.weeks) {
            mutable.update { it.copy(weeks = weeks, preview = null, stage = AiPlanStage.Idle, error = null) }
        }
    }

    fun request(korean: Boolean, consent: Boolean = false) = start(AiPlanStage.Checking) {
        val key = withContext(Dispatchers.IO) { account.key() }
        if (key == null) {
            mutable.update { it.copy(stage = AiPlanStage.Connect) }
            return@start
        }
        remote.requireInputAllowed()
        val selection = remote.selection()
        if (consent && mutable.value.consentRoute != selection) throw AiCoachFailure(AiCoachError.ModelSelectionRequired)
        val route = remote.preflight(key)
        if (selection != null && route.selection != selection) throw AiCoachFailure(AiCoachError.ModelSelectionRequired)
        val allowed = withContext(Dispatchers.IO) {
            if (consent) account.setPlanConsent(true, selection)
            account.hasPlanConsent(selection)
        }
        mutable.update { it.copy(hasConsent = allowed) }
        if (!allowed) {
            mutable.update { it.copy(stage = AiPlanStage.Consent, consentRoute = selection) }
            return@start
        }
        mutable.update { it.copy(stage = AiPlanStage.Collecting) }
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val window = AiPlanWindow(now.atZone(zone).toLocalDate(), zone, mutable.value.weeks)
        val captured = data.capture(window, now)
        val requestId = UUID.randomUUID().toString()
        val payload = withContext(Dispatchers.Default) { AiPlanWire.input(captured, requestId) }
        val (prompt, format) = withContext(Dispatchers.IO) {
            val instructions = context.assets.open("ai-plan/prompt.txt").bufferedReader().use { it.readText().trim() }
            val language = if (korean) "Write the explanation in Korean." else "Write the explanation in English."
            val schema = context.assets.open("ai-plan/response.json").bufferedReader().use { JsonParser.parseReader(it).asJsonObject }
            "$instructions\n$language" to schema
        }
        mutable.update { it.copy(stage = AiPlanStage.Requesting) }
        val answer = remote.plan(key, route, payload, requestId, prompt, format) {
            if (account.key() != key || !account.hasPlanConsent(selection)) throw AiCoachFailure(AiCoachError.InputRejected)
        }
        mutable.update { it.copy(stage = AiPlanStage.PreparingResult) }
        val preview = withContext(Dispatchers.Default) {
            AiPlanSimulation.build(captured.data, answer)
        }
        mutable.update { it.copy(stage = AiPlanStage.Idle, preview = preview) }
    }

    fun apply() {
        val preview = mutable.value.preview?.takeIf { it.changes.isNotEmpty() } ?: return
        start(AiPlanStage.Applying) {
            data.apply(preview, LocalDate.now(), ZoneId.systemDefault())
            mutable.update { it.copy(stage = AiPlanStage.Applied, preview = null, hasUndo = true) }
        }
    }

    fun undo() = start(AiPlanStage.Restoring) {
        data.undo()
        mutable.update { it.copy(stage = AiPlanStage.Restored, hasUndo = false, preview = null) }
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
            } catch (_: AiPlanEmpty) {
                mutable.update { it.copy(stage = AiPlanStage.Empty) }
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
