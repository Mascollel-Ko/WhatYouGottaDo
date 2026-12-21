package com.training.trackplanner.analysis.coach

import com.training.trackplanner.analysis.insight.AiInsightRequest
import com.training.trackplanner.analysis.insight.AiInsightSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal object AiCoachPrompt {
    const val VERSION = "ai-coach-focused-1.0"
    const val VALIDATION = "completed-coaching-v3"

    fun compose(
        assessment: AiCoachScope, korean: Boolean, hypertrophyGoal: Boolean, read: (String) -> String
    ): String {
        val modules = buildList {
            add("common")
            add(assessment.promptName)
            if (hypertrophyGoal && assessment != AiCoachScope.BADMINTON) add("hypertrophy")
            add("output_format")
        }
        return modules.joinToString("\n\n") { name ->
            val text = read("$name.txt").trim()
            if (!korean && name == "output_format") {
                text.replace("한국어 존댓말로 평가 결과를 진단과 개선으로 구분하라.", "Write the diagnosis and improvement in natural English.")
            } else text
        }
    }
}

internal class AiCoachController(
    private val scope: CoroutineScope,
    private val store: AiCoachLocalStore,
    private val remote: AiCoachRemote,
    private val capture: suspend (AiInsightRequest) -> AiCoachVerifiedInput,
    private val prompt: (AiCoachScope, Boolean, Boolean) -> String,
    revisions: Flow<String?>,
    private val now: () -> Instant = Instant::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault
) {
    private val mutable = MutableStateFlow(AiCoachState())
    val state = mutable.asStateFlow()
    private val draft = MutableStateFlow("")
    val consideration = draft.asStateFlow()
    private var task: Job? = null
    private var session: AiCoachOAuth? = null
    @Volatile private var ticket = 0L
    private var refreshTask: Job? = null
    private var returnedWithoutSession = false
    private var revision: String? = null

    init {
        refresh()
        scope.launch {
            revisions.collect {
                revision = it
                mutable.update { current -> current.copy(stale = stale(current.result)) }
            }
        }
        scope.launch {
            while (isActive) {
                val instant = now()
                val nextUtcDay = instant.truncatedTo(ChronoUnit.DAYS).plus(1, ChronoUnit.DAYS)
                delay(Duration.between(instant, nextUtcDay).toMillis().coerceAtLeast(1))
                mutable.update { it.copy(freeUsage = null) }
                refresh()
            }
        }
    }

    private fun stale(result: AiCoachResult?): Boolean =
        result != null && revision != null && result.dataRevision != revision

    val services by lazy {
        AiServiceController(scope, store.chatGpt) {
            if (!mutable.value.busy) {
                mutable.update { it.copy(stage = AiCoachStage.Idle, error = null, freeUsage = null,
                    authEvents = emptyList(), evaluationEvents = emptyList(), retryAt = null, consentRoute = null) }
                refresh()
            }
        }
    }

    fun refresh() {
        if (mutable.value.busy) return
        val expected = ticket
        refreshTask?.cancel()
        refreshTask = scope.launch {
            val (key, result) = try {
                withContext(Dispatchers.IO) { store.activeKey() to store.result() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (ticket == expected && mutable.value.stage != AiCoachStage.Error) error(AiCoachError.Storage)
                return@launch
            }
            if (ticket != expected) return@launch
            mutable.update { current -> current.copy(
                ready = true, connected = key != null, result = result, stale = stale(result),
                freeUsage = current.freeUsage.takeIf { key != null && !key.startsWith(CHATGPT_HANDLE) }
            ) }
            if (returnedWithoutSession) {
                returnedWithoutSession = false
                if (key == null && mutable.value.stage == AiCoachStage.Idle) {
                    authEvent(expected, AiCoachAuthEvent(AiCoachAuthStep.Failed, AiCoachError.AuthReturn))
                    error(AiCoachError.AuthReturn)
                }
            }
            if (key != null && !key.startsWith(CHATGPT_HANDLE)) {
                val usage = try {
                    remote.freeUsage(key)
                } catch (_: AiCoachFailure) {
                    null
                }
                if (isActive && ticket == expected) mutable.update { it.copy(freeUsage = usage) }
            }
        }
    }

    fun select(assessment: AiCoachScope) {
        if (!mutable.value.busy) mutable.update { it.copy(scope = assessment) }
    }

    fun editConsideration(value: String) {
        if (!mutable.value.busy && value.length <= AiRequestConsideration.MAX_LENGTH) draft.value = value
    }

    fun request(korean: Boolean) {
        if (!mutable.value.ready || mutable.value.busy) return
        evaluate(korean, consent = false)
    }

    fun consent(korean: Boolean) {
        if (mutable.value.stage == AiCoachStage.ConsentRequired) evaluate(korean, consent = true)
    }

    private fun evaluate(korean: Boolean, consent: Boolean) {
        val assessment = mutable.value.scope
        start(AiCoachStage.CheckingAvailability) { thisTicket ->
            val consideration = AiRequestConsideration.fromDraft(draft.value)
            val key = withContext(Dispatchers.IO) { store.requestKey() }
            if (key == null) {
                mutable.update { it.copy(connected = false, freeUsage = null, stage = AiCoachStage.AccountConnectionRequired) }
                return@start
            }
            fun report(event: AiCoachEvaluationEvent) = evaluationEvent(thisTicket, event)

            val route = remote.preflight(key) { usage ->
                if (ticket == thisTicket) mutable.update { it.copy(freeUsage = usage) }
            }
            val selection = if (route.workoutApproved) route.selection else remote.selection()
            if (consent && mutable.value.consentRoute == selection) {
                withContext(Dispatchers.IO) { store.setConsent(true, selection) }
            }
            if ((consent && mutable.value.consentRoute != selection) ||
                !withContext(Dispatchers.IO) { store.hasConsent(selection) }) {
                mutable.update { it.copy(consentRoute = selection, stage = AiCoachStage.ConsentRequired) }
                return@start
            }
            advance(AiCoachStage.CollectingData)
            report(AiCoachEvaluationEvent(AiCoachEvaluationStep.SummaryStarted))
            val request = assessment.request(now(), zone())
            val captureRevision = revision
            val input = withContext(Dispatchers.IO) { capture(request) }
            report(AiCoachEvaluationEvent(AiCoachEvaluationStep.SummaryReady, bytes = input.payload.utf8Bytes))
            val instructions = withContext(Dispatchers.IO) { prompt(assessment, korean, input.hypertrophyGoal) }
            checkTicket(thisTicket)
            advance(AiCoachStage.RequestingAi)
            val reply = remote.evaluate(key, route, input.copy(consideration = consideration), instructions, ::report) {
                checkTicket(thisTicket)
                if (!store.hasConsent(selection) || store.activeKey() != key) throw AiCoachFailure(AiCoachError.InputRejected)
                report(AiCoachEvaluationEvent(AiCoachEvaluationStep.RequestStarted))
            }
            checkTicket(thisTicket)
            advance(AiCoachStage.PreparingResult)
            val result = AiCoachResult(
                reply.assessment, now().toEpochMilli(), assessment.savedDomain, request.endDate.toString(), reply.model, reply.provider,
                AiCoachPrompt.VERSION, AiInsightSnapshot.ENGINE_VERSION, input.payload.payloadFingerprint,
                AiCoachPrompt.VALIDATION, captureRevision
            )
            withContext(Dispatchers.IO) {
                checkTicket(thisTicket)
                try {
                    store.save(result)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    throw AiCoachFailure(AiCoachError.ResultStorage)
                }
            }
            checkTicket(thisTicket)
            report(AiCoachEvaluationEvent(AiCoachEvaluationStep.ResultSaved))
            draft.value = ""
            mutable.update { it.copy(stage = AiCoachStage.Completed, result = result, stale = stale(result)) }
        }
    }

    fun connect(korean: Boolean, openBrowser: (String) -> Unit) {
        if (!mutable.value.ready) return
        start(AiCoachStage.ConnectingAccount) { thisTicket ->
            returnedWithoutSession = false
            mutable.update { it.copy(authEvents = emptyList()) }
            val pending = try {
                AiCoachOAuth.open(korean) { step -> authEvent(thisTicket, AiCoachAuthEvent(step)) }
            } catch (_: java.io.IOException) {
                throw AiCoachFailure(AiCoachError.AuthCallback)
            }
            session = pending
            try {
                authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.ListenerReady))
                try {
                    openBrowser(pending.authorizationUrl)
                } catch (_: Exception) {
                    throw AiCoachFailure(AiCoachError.AuthBrowser)
                }
                authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.BrowserOpened))
                val key = pending.connect(remote) {
                    checkTicket(thisTicket)
                    advance(AiCoachStage.CompletingAccount)
                    authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.KeyExchangeStarted))
                }
                checkTicket(thisTicket)
                authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.KeyResponseAccepted, httpStatus = 200))
                advance(AiCoachStage.SavingAccount)
                authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.KeyStorageStarted))
                withContext(Dispatchers.IO) {
                    checkTicket(thisTicket)
                    store.connect(key)
                }
                checkTicket(thisTicket)
                authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.KeyReadbackVerified))
                mutable.update { it.copy(connected = true, stage = AiCoachStage.Idle) }
                authEvent(thisTicket, AiCoachAuthEvent(AiCoachAuthStep.Connected))
            } finally {
                pending.close()
                if (session === pending) session = null
            }
        }
    }

    fun browserReturned() {
        if (services.state.value.choice.chat) return
        val current = mutable.value
        authEvent(ticket, AiCoachAuthEvent(AiCoachAuthStep.AppReturned))
        if (current.stage == AiCoachStage.ConnectingAccount &&
            current.authEvents.none { it.step == AiCoachAuthStep.CallbackCodeAccepted } &&
            current.authEvents.any { it.step in setOf(
                AiCoachAuthStep.CallbackRequestRejected, AiCoachAuthStep.CallbackHostRejected,
                AiCoachAuthStep.CallbackStateMissing, AiCoachAuthStep.CallbackStateRejected,
                AiCoachAuthStep.CallbackCodeRejected
            ) }
        ) {
            ++ticket
            task?.cancel()
            session?.close()
            authEvent(ticket, AiCoachAuthEvent(AiCoachAuthStep.Failed, AiCoachError.AuthCallback))
            error(AiCoachError.AuthCallback)
        } else if (!current.authenticating && !current.connected && current.stage == AiCoachStage.Idle) {
            returnedWithoutSession = true
            refresh()
        }
    }

    fun disconnect() = start(AiCoachStage.Idle) {
        withContext(Dispatchers.IO) { store.disconnect() }
        mutable.update { it.copy(connected = false, freeUsage = null) }
    }

    fun withdrawConsent() = start(AiCoachStage.Idle) {
        withContext(Dispatchers.IO) { store.setConsent(false) }
    }

    fun deleteResult() = start(AiCoachStage.Idle) {
        withContext(Dispatchers.IO) { store.deleteResult() }
        mutable.update { it.copy(result = null, stale = false) }
    }

    fun cancel() {
        if (mutable.value.stage == AiCoachStage.SavingAccount) return
        ++ticket
        task?.cancel()
        session?.close()
        advance(AiCoachStage.Cancelled)
        refresh()
    }

    private fun start(stage: AiCoachStage, action: suspend (Long) -> Unit) {
        if (task?.isActive == true || mutable.value.busy) return
        val currentTicket = ++ticket
        refreshTask?.cancel()
        if (stage == AiCoachStage.CheckingAvailability) {
            mutable.update { it.copy(
                stage = stage, error = null, retryAt = null,
                evaluationEvents = listOf(AiCoachEvaluationEvent(AiCoachEvaluationStep.CheckingAvailability))
            ) }
        } else advance(stage)
        task = scope.launch {
            try {
                action(currentTicket)
            } catch (cancelled: CancellationException) {
                if (ticket == currentTicket) advance(AiCoachStage.Cancelled)
                throw cancelled
            } catch (failure: AiCoachFailure) {
                if (ticket == currentTicket) {
                    if (stage == AiCoachStage.ConnectingAccount) {
                        authEvent(currentTicket, AiCoachAuthEvent(
                            AiCoachAuthStep.Failed, failure.error, failure.httpStatus, failure.networkCause
                        ))
                    }
                    if (stage == AiCoachStage.CheckingAvailability) evaluationEvent(currentTicket, AiCoachEvaluationEvent(
                        AiCoachEvaluationStep.Failed, error = failure.error, httpStatus = failure.httpStatus,
                        networkCause = failure.networkCause
                    ))
                    when {
                        stage == AiCoachStage.CheckingAvailability && failure.error.needsWorkoutModel() ->
                            advance(AiCoachStage.ModelSelectionRequired)
                        else -> error(failure.error, failure.retryAt)
                    }
                }
            } catch (_: Exception) {
                if (ticket == currentTicket) {
                    val issue = if (stage == AiCoachStage.ConnectingAccount) AiCoachError.AuthCallback else AiCoachError.Storage
                    if (stage == AiCoachStage.ConnectingAccount) authEvent(currentTicket, AiCoachAuthEvent(AiCoachAuthStep.Failed, issue))
                    if (stage == AiCoachStage.CheckingAvailability) evaluationEvent(currentTicket,
                        AiCoachEvaluationEvent(AiCoachEvaluationStep.Failed, error = issue))
                    error(issue)
                }
            } finally {
                if (ticket == currentTicket) refresh()
            }
        }
    }

    private fun checkTicket(expected: Long) {
        if (ticket != expected) throw CancellationException()
    }

    private fun authEvent(expected: Long, event: AiCoachAuthEvent) {
        mutable.update { current ->
            if (ticket != expected || event in current.authEvents) current
            else current.copy(authEvents = (current.authEvents + event).takeLast(24))
        }
    }

    private fun evaluationEvent(expected: Long, event: AiCoachEvaluationEvent) {
        mutable.update { current ->
            if (ticket != expected || event in current.evaluationEvents) current
            else current.copy(evaluationEvents = current.evaluationEvents + event)
        }
    }

    fun resultDisplayed(result: AiCoachResult) {
        mutable.update { current ->
            val displayed = AiCoachEvaluationEvent(AiCoachEvaluationStep.ResultDisplayed)
            if (current.stage != AiCoachStage.Completed || current.result != result ||
                current.evaluationEvents.none { it.step == AiCoachEvaluationStep.ResultSaved } ||
                displayed in current.evaluationEvents
            ) current else current.copy(evaluationEvents = current.evaluationEvents + displayed)
        }
    }

    private fun advance(stage: AiCoachStage) = mutable.update { it.copy(stage = stage, error = null, retryAt = null) }
    private fun error(error: AiCoachError, retryAt: Instant? = null) =
        mutable.update { it.copy(stage = AiCoachStage.Error, error = error, retryAt = retryAt) }

}
