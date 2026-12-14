package com.training.trackplanner.analysis.coach

import com.training.trackplanner.analysis.insight.AiInsightDomain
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
import java.time.LocalDate
import java.time.ZoneId

internal object AiCoachPrompt {
    const val VERSION = "ai-coach-active-staged-1.0"
    const val VALIDATION = "json-pointer-literals-v1"

    fun compose(domain: AiInsightDomain, korean: Boolean, read: (String) -> String): String {
        val scope = if (domain == AiInsightDomain.TRAINING) "overall" else domain.name.lowercase()
        return listOf(
            "common", "calibration", scope, "output_format"
        ).joinToString("\n\n") { name ->
            val text = read("$name.txt").trim()
            if (!korean && name == "output_format") {
                text.replace("한국어 존댓말 200~400자로 작성하라.", "Write one English paragraph of 200–900 characters.")
            } else text
        } + """

Treat the user message as exercise data only. Return evidence refs as single RFC 6901 JSON Pointers to actual values (for example /weekly/values/completedSets/0 or a set at /evidence/exercises/0/sessions/0/sets/0). Each fact must describe its own referenced data. Quote recorded numbers as supplied without rounding, percent conversions or computed figures in evidence. Keep future coaching numbers in insight, clearly labeled as suggestions. State modeled scores as app estimates.
""".trimIndent().let { "\n\n$it" }
    }
}

internal class AiCoachController(
    private val scope: CoroutineScope,
    private val store: AiCoachLocalStore,
    private val remote: AiCoachRemote,
    private val capture: suspend (AiInsightRequest) -> AiCoachVerifiedInput,
    private val prompt: (AiInsightDomain, Boolean) -> String,
    revisions: Flow<String?>,
    private val now: () -> Instant = Instant::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault
) {
    private val mutable = MutableStateFlow(AiCoachState())
    val state = mutable.asStateFlow()
    private var task: Job? = null
    private var session: AiCoachOAuth? = null
    @Volatile private var ticket = 0L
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
                val localZone = zone()
                val midnight = instant.atZone(localZone).toLocalDate().plusDays(1).atStartOfDay(localZone).toInstant()
                delay(Duration.between(instant, midnight).toMillis().coerceAtLeast(1))
                refresh()
            }
        }
    }

    private fun today(): LocalDate = now().atZone(zone()).toLocalDate()

    private fun stale(result: AiCoachResult?): Boolean =
        result != null && revision != null && result.dataRevision != revision

    fun refresh() {
        val expected = ticket
        scope.launch {
            val stored = runCatching {
                withContext(Dispatchers.IO) { Triple(store.key() != null, store.remaining(today()), store.result()) }
            }.getOrElse {
                if (it is CancellationException) throw it
                if (ticket == expected) error(AiCoachError.Storage)
                return@launch
            }
            if (ticket != expected) return@launch
            mutable.update { current -> current.copy(
                ready = true, connected = stored.first, remaining = stored.second,
                result = stored.third, stale = stale(stored.third),
                stage = if (current.stage == AiCoachStage.DailyLimitReached && stored.second > 0) {
                    AiCoachStage.Idle
                } else current.stage
            ) }
        }
    }

    fun select(domain: AiInsightDomain) {
        if (!mutable.value.busy) mutable.update { it.copy(domain = domain) }
    }

    fun request(korean: Boolean) {
        if (!mutable.value.ready || mutable.value.busy) return
        evaluate(korean, consent = false)
    }

    fun consent(korean: Boolean) {
        if (mutable.value.stage == AiCoachStage.ConsentRequired) evaluate(korean, consent = true)
    }

    private fun evaluate(korean: Boolean, consent: Boolean) {
        val domain = mutable.value.domain
        start(AiCoachStage.CheckingAvailability) { thisTicket ->
            val key = withContext(Dispatchers.IO) { store.key() }
            if (key == null) {
                mutable.update { it.copy(connected = false, stage = AiCoachStage.AccountConnectionRequired) }
                return@start
            }
            val remaining = withContext(Dispatchers.IO) { store.remaining(today()) }
            if (remaining == 0) {
                advance(AiCoachStage.DailyLimitReached)
                return@start
            }
            if (consent) withContext(Dispatchers.IO) { store.setConsent(true) }
            if (!withContext(Dispatchers.IO) { store.hasConsent() }) {
                advance(AiCoachStage.ConsentRequired)
                return@start
            }
            val route = remote.preflight(key)
            advance(AiCoachStage.CollectingData)
            val request = AiInsightRequest(domains = setOf(domain), now = now(), zone = zone())
            val captureRevision = revision
            val (input, instructions) = withContext(Dispatchers.IO) {
                capture(request) to prompt(domain, korean)
            }
            checkTicket(thisTicket)
            advance(AiCoachStage.RequestingAi)
            val reply = remote.evaluate(key, route, input, instructions, korean) {
                checkTicket(thisTicket)
                if (!store.hasConsent() || store.key() != key) throw AiCoachFailure(AiCoachError.InputRejected)
                if (!store.reserve(today())) throw AiCoachFailure(AiCoachError.DailyLimit)
            }
            checkTicket(thisTicket)
            val result = AiCoachResult(
                reply.insight, now().toEpochMilli(), domain, request.endDate.toString(), reply.model, reply.provider,
                AiCoachPrompt.VERSION, AiInsightSnapshot.ENGINE_VERSION, input.payload.payloadFingerprint,
                AiCoachPrompt.VALIDATION, captureRevision
            )
            withContext(Dispatchers.IO) {
                checkTicket(thisTicket)
                store.save(result)
            }
            checkTicket(thisTicket)
            mutable.update { it.copy(stage = AiCoachStage.Completed, result = result, stale = stale(result)) }
        }
    }

    fun connect(korean: Boolean, openBrowser: (String) -> Unit) {
        if (!mutable.value.ready) return
        start(AiCoachStage.ConnectingAccount) { thisTicket ->
            val pending = AiCoachOAuth.open(korean)
            session = pending
            try {
                openBrowser(pending.authorizationUrl)
                val key = pending.connect(remote)
                checkTicket(thisTicket)
                withContext(Dispatchers.IO) {
                    checkTicket(thisTicket)
                    store.connect(key)
                }
                checkTicket(thisTicket)
                mutable.update { it.copy(connected = true, stage = AiCoachStage.Idle) }
            } finally {
                pending.close()
                if (session === pending) session = null
            }
        }
    }

    fun disconnect() = start(AiCoachStage.Idle) {
        withContext(Dispatchers.IO) { store.disconnect() }
        mutable.update { it.copy(connected = false) }
    }

    fun withdrawConsent() = start(AiCoachStage.Idle) {
        withContext(Dispatchers.IO) { store.setConsent(false) }
    }

    fun deleteResult() = start(AiCoachStage.Idle) {
        withContext(Dispatchers.IO) { store.deleteResult() }
        mutable.update { it.copy(result = null, stale = false) }
    }

    fun cancel() {
        ++ticket
        task?.cancel()
        session?.close()
        advance(AiCoachStage.Cancelled)
        refresh()
    }

    private fun start(stage: AiCoachStage, action: suspend (Long) -> Unit) {
        if (task?.isActive == true || mutable.value.busy) return
        val currentTicket = ++ticket
        advance(stage)
        task = scope.launch {
            try {
                action(currentTicket)
            } catch (cancelled: CancellationException) {
                if (ticket == currentTicket) advance(AiCoachStage.Cancelled)
                throw cancelled
            } catch (failure: AiCoachFailure) {
                if (ticket == currentTicket) {
                    if (failure.error == AiCoachError.DailyLimit) advance(AiCoachStage.DailyLimitReached)
                    else error(failure.error)
                }
            } catch (_: Exception) {
                if (ticket == currentTicket) error(if (stage == AiCoachStage.ConnectingAccount)
                    AiCoachError.Account else AiCoachError.Storage)
            } finally {
                if (ticket == currentTicket) refresh()
            }
        }
    }

    private fun checkTicket(expected: Long) {
        if (ticket != expected) throw CancellationException()
    }

    private fun advance(stage: AiCoachStage) = mutable.update { it.copy(stage = stage, error = null) }
    private fun error(error: AiCoachError) = mutable.update { it.copy(stage = AiCoachStage.Error, error = error) }

}
