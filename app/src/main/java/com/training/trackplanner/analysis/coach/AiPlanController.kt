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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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

internal data class AiPlanResultMemory(
    val preview: AiPlanPreview, val focus: AiCoachScope,
    val model: String?, val provider: String?
)

internal data class AiPlanViewState(
    val window: AiPlanWindow = AiPlanWindow.current(1), val stage: AiPlanStage = AiPlanStage.Idle,
    val hasUndo: Boolean = false, val hasConsent: Boolean = false, val error: AiCoachError? = null,
    val retryAt: Instant? = null,
    val consentRoute: AiModelSelection? = null, val recommend: Boolean? = null,
    val focus: AiCoachScope = AiCoachScope.OVERALL,
    val recent: AiPlanResultMemory? = null,
    val showingResult: Boolean = false
) {
    val preview get() = if (showingResult) recent?.preview else null
    val modelUsed get() = if (showingResult) recent?.model else null
    val providerUsed get() = if (showingResult) recent?.provider else null

    fun completed(result: AiPlanPreview, model: String? = null, provider: String? = null) =
        copy(stage = AiPlanStage.Idle, window = result.data.window, showingResult = true,
            recent = AiPlanResultMemory(result, focus, model, provider), consentRoute = null)

    fun editing(next: AiPlanWindow, scope: AiCoachScope = focus): AiPlanViewState {
        if (busy) return this
        val valid = recent?.takeIf {
            it.preview.data.window.today == next.today && it.preview.data.window.zone == next.zone
        }
        return copy(window = next, focus = scope, recent = valid, showingResult = false,
            recommend = null, stage = AiPlanStage.Idle, consentRoute = null, error = null, retryAt = null)
    }

    fun reopen(todayWindow: AiPlanWindow): AiPlanViewState {
        if (busy) return this
        val result = recent ?: return this
        if (result.preview.data.window != todayWindow) return editing(todayWindow)
        return copy(window = todayWindow, focus = result.focus, showingResult = true,
            stage = AiPlanStage.Idle, error = null, retryAt = null, consentRoute = null,
            recommend = result.preview.data.needsRecommendation)
    }

    val busy: Boolean get() = stage in setOf(AiPlanStage.Checking, AiPlanStage.Collecting, AiPlanStage.Requesting,
        AiPlanStage.PreparingResult, AiPlanStage.Applying, AiPlanStage.Restoring)
}

internal class AiPlanController(
    private val scope: CoroutineScope, private val context: Context, private val data: AiPlanStore,
    private val account: AiCoachLocalStore, private val remote: OpenRouterAiCoach,
    private val todayOnly: Boolean = false,
    private val onCalendarChanged: () -> Unit = {}
) {
    private fun current(weeks: Int) = AiPlanWindow.current(weeks, todayOnly)
    private val mutable = MutableStateFlow(AiPlanViewState(window = current(1)))
    val state: StateFlow<AiPlanViewState> = mutable.asStateFlow()
    private val draft = MutableStateFlow("")
    val consideration = draft.asStateFlow()
    private var action: Job? = null

    fun open(focus: AiCoachScope) {
        mutable.update {
            if (it.busy) it
            else if (it.focus == focus && (it.showingResult || it.stage == AiPlanStage.Error)) it
            else it.editing(current(it.window.weeks), focus)
        }
        refresh()
    }

    fun reopen() {
        val result = mutable.value.recent ?: return
        val current = current(result.preview.data.window.weeks)
        mutable.update { it.reopen(current) }
        refresh()
    }

    fun editNew() {
        mutable.update { it.editing(current(it.window.weeks)) }
        refresh()
    }

    fun refresh() {
        if (mutable.value.busy) return
        val window = current(mutable.value.window.weeks)
        mutable.update { if (it.window == window) it else it.editing(window) }
        scope.launch {
            val consent = withContext(Dispatchers.IO) { runCatching { account.hasStoredPlanConsent() }.getOrDefault(false) }
            val undo = runCatching { data.hasUndo(window.today.takeIf { todayOnly }) }.getOrDefault(false)
            val recommend = runCatching { data.needsRecommendation(window) }.getOrNull()
            mutable.update {
                val updated = it.copy(hasUndo = undo, hasConsent = consent)
                if (it.window == window && !it.busy && it.preview == null) updated.copy(recommend = recommend) else updated
            }
        }
    }

    fun select(weeks: Int) {
        if (!todayOnly && !mutable.value.busy && weeks in setOf(1, 2, 4) && weeks != mutable.value.window.weeks) {
            mutable.update { it.editing(AiPlanWindow.current(weeks)) }
            refresh()
        }
    }

    fun editConsideration(value: String) {
        if (!mutable.value.busy && value.length <= AiRequestConsideration.MAX_LENGTH) draft.value = value
    }

    fun request(korean: Boolean, consent: Boolean = false) = start(AiPlanStage.Checking) {
        mutable.update { it.copy(showingResult = false) }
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
        val window = AiPlanWindow(now.atZone(zone).toLocalDate(), zone, mutable.value.window.weeks, todayOnly = todayOnly)
        if (todayOnly && window != mutable.value.window) throw AiPlanConflict()
        mutable.update { it.copy(window = window) }
        val captured = data.capture(window, now, mutable.value.focus)
        if (todayOnly && captured.data.rows.isNotEmpty() && captured.data.needsRecommendation) throw AiPlanConflict()
        mutable.update { it.copy(recommend = captured.data.needsRecommendation) }
        val requestId = UUID.randomUUID().toString()
        val payload = withContext(Dispatchers.Default) { AiPlanWire.input(captured, requestId) }
        val (prompt, format) = withContext(Dispatchers.IO) {
            val instructions = context.assets.open(if (todayOnly) "ai-plan/today_prompt.txt" else "ai-plan/prompt.txt").bufferedReader().use { it.readText().trim() }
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
            currentCoroutineContext().ensureActive()
            if (todayOnly || consideration != null || !captured.data.needsRecommendation || failure.error !in setOf(
                    AiCoachError.AnswerTruncated, AiCoachError.AnswerEmpty, AiCoachError.AnswerInvalid
                )) throw failure
            mutable.update { it.copy(stage = AiPlanStage.PreparingResult) }
            val draft = withContext(Dispatchers.Default) {
                AiPlanRecommendation.fromHistory(captured.data, requestId, korean)
            } ?: throw failure
            mutable.update { it.completed(draft) }
            return@start
        }
        mutable.update { it.copy(stage = AiPlanStage.PreparingResult) }
        val preview = withContext(Dispatchers.Default) {
            // A history-based draft cannot interpret typed constraints.
            if (!todayOnly && consideration == null) AiPlanRecommendation.preview(captured.data, answer, korean)
            else AiPlanSimulation.build(captured.data, answer)
        }
        mutable.update { it.completed(preview, modelUsed, route.providerName) }
    }

    fun apply() {
        val preview = mutable.value.preview?.takeIf { it.changes.isNotEmpty() } ?: return
        start(AiPlanStage.Applying) {
            data.apply(preview, LocalDate.now(), ZoneId.systemDefault())
            onCalendarChanged()
            draft.value = ""
            mutable.update { it.copy(stage = AiPlanStage.Applied, showingResult = false, recent = null, hasUndo = true) }
            refresh()
        }
    }

    fun undo() = start(AiPlanStage.Restoring) {
        data.undo(LocalDate.now().takeIf { todayOnly })
        onCalendarChanged()
        mutable.update { it.copy(stage = AiPlanStage.Restored, hasUndo = false, showingResult = false, recent = null) }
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
                mutable.update { it.copy(hasConsent = false, showingResult = false, recent = null) }
            } catch (_: java.io.IOException) {
                mutable.update { it.copy(stage = AiPlanStage.Error, error = AiCoachError.Storage) }
            }
        }
    }

    fun close() {
        // The dialog is disposable. The request and its last completed result belong to the ViewModel.
        mutable.update {
            if (it.stage == AiPlanStage.Consent) it.copy(stage = AiPlanStage.Idle, consentRoute = null) else it
        }
    }

    fun reset() {
        action?.cancel()
        draft.value = ""
        mutable.value = AiPlanViewState(window = current(1))
    }

    fun cancel() {
        if (mutable.value.stage in setOf(AiPlanStage.Applying, AiPlanStage.Restoring)) return
        action?.cancel()
        mutable.update { it.copy(stage = AiPlanStage.Idle, error = null, consentRoute = null) }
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
                currentCoroutineContext().ensureActive()
                mutable.update { it.copy(stage = AiPlanStage.Conflict, showingResult = false, recent = null) }
            } catch (failure: AiCoachFailure) {
                currentCoroutineContext().ensureActive()
                mutable.update {
                    if (stage == AiPlanStage.Checking && failure.error.needsWorkoutModel()) it.copy(stage = AiPlanStage.Model)
                    else it.copy(stage = AiPlanStage.Error, error = failure.error, retryAt = failure.retryAt)
                }
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                mutable.update { it.copy(stage = AiPlanStage.Error, error = AiCoachError.Storage) }
            }
        }
    }
}
