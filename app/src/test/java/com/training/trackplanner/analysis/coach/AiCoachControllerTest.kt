package com.training.trackplanner.analysis.coach

import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.data.CloudSessionCipher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.Callable
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiCoachControllerTest {
    @get:Rule val temporary = TemporaryFolder()
    private val key = "sk-or-v1-fake-fixture-for-this-test"
    private val date = LocalDate.parse("2026-12-14")
    private val route = AiCoachRoute("sample/coach:free", "sample/coach", "test/fp4", "Test")
    private val fakeCipher = object : CloudSessionCipher {
        override fun encrypt(cleartext: String): String = cleartext.reversed()
        override fun decrypt(ciphertext: String): String = ciphertext.reversed()
    }

    @Test fun browserReturnAndRefreshKeepExchangePendingUntilKeyIsReadBack() = runBlocking<Unit> {
        val dir = temporary.newFolder()
        val store = AiCoachLocalStore(dir, fakeCipher)
        val exchangeStarted = CompletableDeferred<Unit>()
        val finishExchange = CompletableDeferred<Unit>()
        val launched = CompletableDeferred<String>()
        val controllerScope = CoroutineScope(coroutineContext + SupervisorJob())
        val gateway = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String): String {
                exchangeStarted.complete(Unit)
                finishExchange.await()
                return key
            }
            override suspend fun preflight(key: String) = error("No evaluation during sign-in")
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String, report: (AiCoachEvaluationEvent) -> Unit,
                beforePost: () -> Unit
            ) = error("No evaluation during sign-in")
        }
        fun controller() = AiCoachController(controllerScope, AiCoachLocalStore(dir, fakeCipher), gateway,
            capture = { error("No data capture during sign-in") }, prompt = { _, _ -> "" },
            revisions = MutableStateFlow(null))
        val subject = controller()
        try {
            withTimeout(10_000) {
                subject.state.first { it.ready }
                subject.connect(true) { launched.complete(it) }
                val parameters = URI(launched.await()).rawQuery.split('&').associate {
                    it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8")
                }
                val callback = parameters.getValue("callback_url") +
                    "&code=mock-authorization-code&state=" + parameters.getValue("state")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    URI(callback).toURL().openConnection().getInputStream().use { it.readBytes() }
                }
                exchangeStarted.await()
                subject.browserReturned()
                subject.refresh()
                assertEquals(AiCoachStage.CompletingAccount, subject.state.value.stage)
                assertFalse(subject.state.value.connected)
                assertNull(store.key())
                finishExchange.complete(Unit)
                subject.state.first { it.connected && it.authEvents.any { event -> event.step == AiCoachAuthStep.Connected } }
                assertEquals(key, store.key())
                assertEquals(2, subject.state.value.remaining)
                controller().state.first { it.ready && it.connected }
            }
        } finally {
            controllerScope.cancel()
        }
    }

    @Test fun cannotConnectIfTheCipherCannotReadItsSavedKey() {
        val brokenCipher = object : CloudSessionCipher {
            override fun encrypt(cleartext: String): String = fakeCipher.encrypt(cleartext)
            override fun decrypt(ciphertext: String): String = error("unreadable")
        }
        val store = AiCoachLocalStore(temporary.newFolder(), brokenCipher)
        val failure = assertThrows(AiCoachFailure::class.java) { store.connect(key) }
        assertEquals(AiCoachError.AuthKeyReadback, failure.error)
        assertNull(store.key())
    }

    @Test fun localRecordsSurviveRestartQuotaIsSharedAndDisconnectDoesNotResetIt() {
        val dir = temporary.newFolder()
        val first = AiCoachLocalStore(dir, fakeCipher)
        val second = AiCoachLocalStore(dir, fakeCipher)
        first.connect(key)
        dir.resolve("consent").writeText("openrouter-zdr-v1")
        assertFalse(second.hasConsent())
        first.setConsent(true)
        assertEquals(key, second.key())
        assertTrue(second.hasConsent())
        second.setConsent(false)
        assertFalse(first.hasConsent())
        assertEquals(key, first.key())
        first.setConsent(true)
        assertFalse(dir.resolve("key").readText().contains(key))
        val executor = Executors.newFixedThreadPool(4)
        try {
            val onlyTwo = executor.invokeAll((1..12).map { attempt ->
                Callable { (if (attempt % 2 == 0) first else second).reserve(date) }
            }).count { it.get() }
            assertEquals(2, onlyTwo)
        } finally {
            executor.shutdownNow()
        }
        first.disconnect()
        assertNull(second.key())
        assertFalse(second.hasConsent())
        second.connect(key)
        assertEquals(0, first.remaining(date))
        assertEquals(2, first.remaining(date.plusDays(1)))
        assertEquals(0, first.remaining(date.minusDays(1)))
    }

    @Test fun userConsentDrivesTwoRealStagesAndSavedResultBecomesStaleWithoutNewCapture() = runBlocking {
        val dir = temporary.newFolder()
        val store = AiCoachLocalStore(dir, fakeCipher)
        store.connect(key)
        val captureStarted = CompletableDeferred<Unit>()
        val completeCapture = CompletableDeferred<Unit>()
        val postStarted = CompletableDeferred<Unit>()
        val completePost = CompletableDeferred<Unit>()
        val revisions = MutableStateFlow("initial")
        var captures = 0
        var preflights = 0
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val gateway = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String) = error("No OAuth")
            override suspend fun preflight(key: String): AiCoachRoute {
                preflights++
                return route
            }
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
            ): AiCoachReply {
                beforePost()
                postStarted.complete(Unit)
                completePost.await()
                return AiCoachReply("Synthetic coaching result", route.model, route.providerName)
            }
        }
        fun setup(controllerScope: CoroutineScope, local: AiCoachLocalStore) = AiCoachController(
            controllerScope, local, gateway, capture = {
                captures++
                assertEquals(setOf(AiInsightDomain.STRENGTH), it.domains)
                captureStarted.complete(Unit)
                completeCapture.await()
                coachInput()
            }, prompt = { _, _ -> "system instruction" }, revisions = revisions,
            now = { Instant.parse("2026-12-14T14:00:00Z") }, zone = { ZoneId.of("Asia/Seoul") }
        )
        val controller = setup(scope, store)
        try {
            withTimeout(10_000) {
                controller.state.first { it.ready }
                controller.select(AiInsightDomain.STRENGTH)
                assertEquals(0, captures)
                controller.request(true)
                controller.state.first { it.stage == AiCoachStage.ConsentRequired }
                assertEquals(0, captures)
                assertEquals(0, preflights)
                assertEquals(2, store.remaining(date))
                controller.consent(true)
                captureStarted.await()
                assertEquals(AiCoachStage.CollectingData, controller.state.value.stage)
                controller.request(true)
                assertEquals(2, store.remaining(date))
                completeCapture.complete(Unit)
                postStarted.await()
                assertEquals(AiCoachStage.RequestingAi, controller.state.value.stage)
                assertEquals(1, store.remaining(date))
                completePost.complete(Unit)
                val completed = controller.state.first { it.stage == AiCoachStage.Completed }
                assertEquals(coachInput().payload.payloadFingerprint, completed.result?.fingerprint)
                assertFalse(completed.stale)
                assertTrue(completed.evaluationEvents.any {
                    it.step == AiCoachEvaluationStep.SummaryReady && it.bytes == coachInput().payload.utf8Bytes
                })
                assertFalse(completed.evaluationEvents.any { it.step == AiCoachEvaluationStep.ResultDisplayed })
                controller.resultDisplayed(checkNotNull(completed.result))
                assertEquals(AiCoachEvaluationStep.ResultDisplayed, controller.state.value.evaluationEvents.last().step)
                revisions.value = "changed"
                controller.state.first { it.stale }
                assertEquals(1, captures)
                val restored = setup(scope, AiCoachLocalStore(dir, fakeCipher))
                val reopened = restored.state.first { it.ready && it.stale }
                assertEquals(completed.result, reopened.result)
                assertEquals(1, reopened.remaining)
                assertEquals(1, captures)
                assertEquals(1, preflights)
                controller.withdrawConsent()
                controller.state.first { it.stage == AiCoachStage.Idle }
                while (store.hasConsent()) kotlinx.coroutines.delay(1)
                restored.request(true)
                restored.state.first { it.stage == AiCoachStage.ConsentRequired }
                assertEquals(1, preflights)
                assertEquals(1, store.remaining(date))
            }
        } finally {
            scope.cancel()
        }
    }

    @Test fun failureBeforeSendingKeepsBothUsesAndUncertainSendKeepsReservation() = runBlocking {
        val store = AiCoachLocalStore(temporary.newFolder(), fakeCipher)
        store.connect(key)
        store.setConsent(true)
        var reserve = false
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val remote = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String) = error("No OAuth")
            override suspend fun preflight(key: String) = route
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
            ): AiCoachReply {
                if (reserve) beforePost()
                throw AiCoachFailure(AiCoachError.Network, networkCause = AiCoachNetworkCause.Connect)
            }
        }
        fun controller() = AiCoachController(
            scope, store, remote, capture = { coachInput() }, prompt = { _, _ -> "system" },
            revisions = MutableStateFlow(null), now = { Instant.parse("2026-12-14T14:00:00Z") },
            zone = { ZoneId.of("Asia/Seoul") }
        )
        try {
            withTimeout(10_000) {
                val before = controller()
                before.state.first { it.ready }
                before.request(true)
                val failed = before.state.first { it.stage == AiCoachStage.Error }
                assertEquals(2, store.remaining(date))
                assertEquals(AiCoachNetworkCause.Connect, failed.evaluationEvents.last().networkCause)
                assertTrue(failed.evaluationEvents.none { it.step == AiCoachEvaluationStep.RequestStarted })

                reserve = true
                val after = controller()
                after.state.first { it.ready }
                after.request(true)
                val uncertain = after.state.first { it.stage == AiCoachStage.Error }
                assertEquals(1, store.remaining(date))
                assertTrue(uncertain.evaluationEvents.any { it.step == AiCoachEvaluationStep.RequestStarted })
                assertNull(store.result())
            }
        } finally {
            scope.cancel()
        }
    }

    @Test fun cancellationBeforePostSpendsNothingAndCancellationAfterPostKeepsReservation() = runBlocking {
        val store = AiCoachLocalStore(temporary.newFolder(), fakeCipher)
        store.connect(key)
        store.setConsent(true)
        val capturing = CompletableDeferred<Unit>()
        val captured = CompletableDeferred<Unit>()
        val posted = CompletableDeferred<Unit>()
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val remote = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String) = error("No OAuth")
            override suspend fun preflight(key: String) = route
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
            ): AiCoachReply {
                beforePost()
                posted.complete(Unit)
                kotlinx.coroutines.awaitCancellation()
            }
        }
        fun controller() = AiCoachController(
            scope, store, remote, capture = {
                capturing.complete(Unit)
                captured.await()
                coachInput()
            }, prompt = { _, _ -> "system" }, revisions = MutableStateFlow(null),
            now = { Instant.parse("2026-12-14T14:00:00Z") }, zone = { ZoneId.of("Asia/Seoul") }
        )
        try {
            withTimeout(10_000) {
                val early = controller()
                early.state.first { it.ready }
                early.request(true)
                capturing.await()
                early.cancel()
                assertEquals(AiCoachStage.Cancelled, early.state.value.stage)
                assertEquals(2, store.remaining(date))
                captured.complete(Unit)
                val late = controller()
                late.state.first { it.ready }
                late.request(true)
                posted.await()
                late.cancel()
                assertEquals(AiCoachStage.Cancelled, late.state.value.stage)
                assertEquals(1, store.remaining(date))
                assertNull(store.result())
            }
        } finally {
            scope.cancel()
        }
    }
}
