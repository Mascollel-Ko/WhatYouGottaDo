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
import java.time.ZoneId
import java.net.URI
import java.net.URLDecoder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiCoachControllerTest {
    @get:Rule val temporary = TemporaryFolder()
    private val key = "sk-or-v1-fake-fixture-for-this-test"
    private val route = AiCoachRoute("sample/coach:free", "sample/coach", "test/fp4", "Test")
    private val fakeCipher = object : CloudSessionCipher {
        override fun encrypt(cleartext: String): String = cleartext.reversed()
        override fun decrypt(ciphertext: String): String = ciphertext.reversed()
    }

    @Test fun selectingChatGptIsPersistentAndDoesNotUseAnExistingFreeKey() = runBlocking<Unit> {
        val dir = temporary.newFolder()
        val store = AiCoachLocalStore(dir, fakeCipher)
        store.connect(key)
        val route = AiCoachPrivacyPolicy.liquidRoute
        store.setConsent(true, route)
        store.chatGpt.select(true)
        val restored = AiCoachLocalStore(dir, fakeCipher)
        assertTrue(restored.chatGpt.status().chat)
        assertNull(restored.activeKey())
        assertFalse(restored.hasConsent(route))
        assertEquals(AiCoachError.ChatGptLogin,
            (runCatching { restored.requestKey() }.exceptionOrNull() as AiCoachFailure).error)
        restored.chatGpt.select(false)
        assertEquals(key, restored.requestKey())
        assertTrue(restored.hasConsent(route))
    }

    @Test fun modelChoiceSurvivesRestartAndDoesNotReplaceTheOAuthKeyOrReuseConsent() {
        val dir = temporary.newFolder()
        val initial = AiCoachLocalStore(dir, fakeCipher)
        val first = AiCoachModelPolicy.route.selection
        val second = first.copy(providerTag = "another-lab", providerName = "Another Lab")
        initial.connect(key)
        initial.setConsent(true)
        initial.select(first)
        assertFalse(initial.hasConsent(first))
        initial.setConsent(true, first)
        initial.setPlanConsent(true, first)
        initial.recordFixtureSuccess(first, AiModelFixture.Short)
        val restored = AiCoachLocalStore(dir, fakeCipher)
        assertEquals(first, restored.selection())
        assertEquals(setOf(AiModelFixture.Short), restored.fixtureSuccesses(first))
        assertTrue(restored.hasConsent(first))
        assertTrue(restored.hasPlanConsent(first))
        restored.select(second)
        assertFalse(restored.hasConsent(second))
        assertFalse(restored.hasPlanConsent(first))
        assertEquals(key, restored.key())
        restored.select(first)
        assertFalse(restored.hasConsent(first))
        restored.disconnect()
        assertEquals(first, restored.selection())
        assertTrue(restored.fixtureSuccesses(first).isEmpty())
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
            override suspend fun freeUsage(key: String): AiCoachFreeUsage? = null
            override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit) = error("No evaluation during sign-in")
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String, report: (AiCoachEvaluationEvent) -> Unit,
                beforePost: () -> Unit
            ) = error("No evaluation during sign-in")
        }
        fun controller() = AiCoachController(controllerScope, AiCoachLocalStore(dir, fakeCipher), gateway,
            capture = { error("No data capture during sign-in") }, prompt = { _, _, _ -> "" },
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

    @Test fun trainingOptInIsBoundToRoutePolicyAccountAndPurpose() {
        val dir = temporary.newFolder()
        val store = AiCoachLocalStore(dir, fakeCipher)
        val liquid = AiCoachPrivacyPolicy.liquidRoute
        store.connect(key)
        val glm = AiCoachPrivacyPolicy.decartRoute
        store.select(glm)
        assertThrows(AiCoachFailure::class.java) { store.setConsent(true, liquid) }
        store.select(null)
        dir.resolve("consent").writeText(liquid.id + "|previous-policy|no-training-v2")
        assertFalse(store.hasConsent(liquid))
        store.setConsent(true, liquid)
        assertFalse(store.hasConsent(glm))
        store.setConsent(true, glm)
        assertTrue(AiCoachLocalStore(dir, fakeCipher).hasConsent(liquid))
        assertTrue(store.hasConsent(glm))
        val updated = liquid.copy(revision = "liquid/lfm-3-1.7b-20261202")
        assertFalse(store.hasConsent(updated))
        assertFalse(store.hasPlanConsent(liquid))
        assertFalse(store.hasProgramConsent(liquid))
        store.setPlanConsent(true, liquid)
        store.setProgramConsent(true, liquid)
        store.setPlanConsent(false)
        assertTrue(store.hasConsent(liquid))
        assertTrue(store.hasProgramConsent(liquid))
        assertFalse(store.hasPlanConsent(liquid))
        store.connect(key + "-other")
        assertFalse(store.hasConsent(liquid))
        assertFalse(store.hasProgramConsent(liquid))
        store.setConsent(true, liquid)
        store.setConsent(true, glm)
        store.setConsent(false)
        assertFalse(store.hasConsent(glm))
        assertFalse(store.hasConsent(liquid))
    }

    @Test fun localKeyAndConsentSurviveRestartAndClearOnDisconnect() {
        val dir = temporary.newFolder()
        val first = AiCoachLocalStore(dir, fakeCipher)
        val second = AiCoachLocalStore(dir, fakeCipher)
        first.connect(key)
        dir.resolve("consent").writeText("openrouter-zdr-v1")
        assertFalse(second.hasConsent())
        dir.resolve("consent").writeText("openrouter-meta-30-days-v2")
        dir.resolve("plan-consent").writeText("plan-v1")
        assertFalse(second.hasConsent())
        assertFalse(second.hasPlanConsent())
        first.setConsent(true)
        assertEquals(key, second.key())
        assertTrue(second.hasConsent())
        assertFalse(second.hasPlanConsent())
        first.setPlanConsent(true)
        assertTrue(second.hasPlanConsent())
        second.setConsent(false)
        assertFalse(first.hasConsent())
        assertTrue(first.hasPlanConsent())
        assertEquals(key, first.key())
        first.setConsent(true)
        assertFalse(dir.resolve("key").readText().contains(key))
        first.disconnect()
        assertNull(second.key())
        assertFalse(second.hasConsent())
        assertFalse(second.hasPlanConsent())
        second.connect(key)
        assertEquals(key, first.key())
        assertFalse(second.hasConsent())
    }

    @Test fun legacyParagraphRemainsReadableAndNewSectionsRoundTripInTheSameStore() {
        val dir = temporary.newFolder()
        val store = AiCoachLocalStore(dir, fakeCipher)
        dir.resolve("result").writeText("""{"insight":"Legacy paragraph","timeMillis":1000,"domain":"STRENGTH",
            "cutoff":"2026-12-14","model":"sample/coach:free","provider":"Sample","promptVersion":"old",
            "engineVersion":"1.2.0","fingerprint":"sample","validation":"completed-insight-v2"}""")
        val original = checkNotNull(store.result())
        assertEquals(AiCoachAssessment.Paragraph("Legacy paragraph"), original.assessment)
        val updated = original.copy(assessment = AiCoachAssessment.Sections(listOf("First", "Second"), listOf("Action")))
        store.save(updated)
        assertEquals(updated, AiCoachLocalStore(dir, fakeCipher).result())
        assertFalse(checkNotNull(jsonObject(dir.resolve("result").readText())).has("insight"))
    }

    @Test fun previouslySavedLiquidResultDisplaysLocalDatesOnUpgrade() {
        val dir = temporary.newFolder()
        val store = AiCoachLocalStore(dir, fakeCipher)
        dir.resolve("result").writeText("""{"diagnosis":["1999년 12월 29일까지 운동"],"improvement":["최근 28일"],
            "timeMillis":1000,"domain":"STRENGTH","cutoff":"2026-12-18","model":"liquid/lfm-3-1.7b:free",
            "provider":"Liquid","promptVersion":"previous","engineVersion":"1.2.0","fingerprint":"sample",
            "validation":"completed-coaching-v3"}""")
        val restored = checkNotNull(store.result())
        assertEquals(AiCoachAssessment.Sections(listOf("2026년 12월 9일까지 운동"), listOf("최근 28일")), restored.assessment)
        store.save(restored)
        assertEquals(restored, store.result())
    }

    @Test fun modelIsCheckedBeforeConsentAndSavedResultBecomesStaleWithoutNewCapture() = runBlocking {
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
            override suspend fun freeUsage(key: String): AiCoachFreeUsage? = null
            override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit): AiCoachRoute {
                preflights++
                return route
            }
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
            ): AiCoachReply {
                beforePost()
                assertEquals("최근 훈련 빈도를 중심으로 평가해 주세요.",
                    jsonObject(checkNotNull(input.consideration).message(null))?.text("trainingConsideration"))
                postStarted.complete(Unit)
                completePost.await()
                return AiCoachReply(AiCoachAssessment.Sections(listOf("Synthetic diagnosis"), listOf("Synthetic improvement")), route.model, route.providerName)
            }
        }
        fun setup(controllerScope: CoroutineScope, local: AiCoachLocalStore) = AiCoachController(
            controllerScope, local, gateway, capture = {
                captures++
                assertEquals(AiInsightDomain.STRENGTH, it.primaryTrainingDomain)
                assertTrue(it.includes(AiInsightDomain.FATIGUE))
                assertFalse(it.focuses(AiInsightDomain.FATIGUE))
                captureStarted.complete(Unit)
                completeCapture.await()
                coachInput()
            }, prompt = { _, _, _ -> "system instruction" }, revisions = revisions,
            now = { Instant.parse("2026-12-14T14:00:00Z") }, zone = { ZoneId.of("Asia/Seoul") }
        )
        val controller = setup(scope, store)
        try {
            withTimeout(10_000) {
                controller.state.first { it.ready }
                controller.select(AiCoachScope.STRENGTH)
                controller.editConsideration("최근 훈련 빈도를 중심으로 평가해 주세요.")
                assertEquals(0, captures)
                controller.request(true)
                controller.state.first { it.stage == AiCoachStage.ConsentRequired }
                assertEquals(0, captures)
                assertEquals(1, preflights)

                controller.consent(true)
                captureStarted.await()
                assertEquals(AiCoachStage.CollectingData, controller.state.value.stage)
                controller.request(true)

                completeCapture.complete(Unit)
                postStarted.await()
                assertEquals(AiCoachStage.RequestingAi, controller.state.value.stage)

                completePost.complete(Unit)
                val completed = controller.state.first { it.stage == AiCoachStage.Completed }
                assertEquals(coachInput().payload.payloadFingerprint, completed.result?.fingerprint)
                assertFalse(completed.stale)
                assertEquals("", controller.consideration.value)
                assertFalse(dir.resolve("result").readText().contains("최근 훈련 빈도를"))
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
                assertEquals(1, captures)
                assertEquals(2, preflights)
                controller.withdrawConsent()
                controller.state.first { it.stage == AiCoachStage.Idle }
                while (store.hasConsent()) kotlinx.coroutines.delay(1)
                restored.request(true)
                restored.state.first { it.stage == AiCoachStage.ConsentRequired }
                assertEquals(3, preflights)

            }
        } finally {
            scope.cancel()
        }
    }

    @Test fun transportFailureShowsWhetherSendingStartedAndIsNeverRetried() = runBlocking {
        val store = AiCoachLocalStore(temporary.newFolder(), fakeCipher)
        store.connect(key)
        store.setConsent(true)
        var send = false
        var attempts = 0
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val remote = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String) = error("No OAuth")
            override suspend fun freeUsage(key: String): AiCoachFreeUsage? = null
            override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit) = route
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
            ): AiCoachReply {
                attempts++
                if (send) beforePost()
                throw AiCoachFailure(AiCoachError.Network, networkCause = AiCoachNetworkCause.Connect)
            }
        }
        fun controller() = AiCoachController(
            scope, store, remote, capture = { coachInput() }, prompt = { _, _, _ -> "system" },
            revisions = MutableStateFlow(null), now = { Instant.parse("2026-12-14T14:00:00Z") },
            zone = { ZoneId.of("Asia/Seoul") }
        )
        try {
            withTimeout(10_000) {
                val before = controller()
                before.state.first { it.ready }
                before.request(true)
                val failed = before.state.first { it.stage == AiCoachStage.Error }

                assertEquals(AiCoachNetworkCause.Connect, failed.evaluationEvents.last().networkCause)
                assertTrue(failed.evaluationEvents.none { it.step == AiCoachEvaluationStep.RequestStarted })

                assertEquals(1, attempts)
                send = true
                val after = controller()
                after.state.first { it.ready }
                after.request(true)
                val uncertain = after.state.first { it.stage == AiCoachStage.Error }

                assertTrue(uncertain.evaluationEvents.any { it.step == AiCoachEvaluationStep.RequestStarted })
                assertEquals(2, attempts)
                assertNull(store.result())
            }
        } finally {
            scope.cancel()
        }
    }

    @Test fun upgradeIgnoresOldQuotaAndUsesOpenRouterAccountCountsWithoutBlockingTheThirdRequest() = runBlocking {
        val dir = temporary.newFolder()
        val legacyQuota = dir.resolve("quota").apply { writeText("2026-12-14/2") }
        val store = AiCoachLocalStore(dir, fakeCipher)
        store.connect(key)
        store.setConsent(true)
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        var used = 7
        var sends = 0
        var captures = 0
        val retryAt = Instant.parse("2026-12-15T00:00:00Z")
        val remote = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String) = error("No OAuth")
            override suspend fun freeUsage(key: String) = AiCoachFreeUsage(50, used, 50 - used)
            override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit): AiCoachRoute {
                onUsage(freeUsage(key))
                return route
            }
            override suspend fun evaluate(
                key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
            ): AiCoachReply {
                beforePost()
                sends++
                if (used == 50) throw AiCoachFailure(AiCoachError.FreeDailyLimit, 429, retryAt = retryAt)
                used++
                return AiCoachReply(AiCoachAssessment.Paragraph("Coaching $sends"), route.model, route.providerName)
            }
        }
        val controller = AiCoachController(scope, store, remote, capture = { captures++; coachInput() },
            prompt = { _, _, _ -> "system" }, revisions = MutableStateFlow(null),
            now = { Instant.parse("2026-12-14T14:00:00Z") })
        try {
            withTimeout(10_000) {
                controller.state.first { it.freeUsage?.used == 7 }
                controller.select(AiCoachScope.STRENGTH)
                assertEquals(0, sends)
                assertEquals(0, captures)
                for (updated in 8..10) {
                    controller.request(true)
                    controller.state.first { it.stage == AiCoachStage.Completed && it.freeUsage?.used == updated }
                }
                assertEquals(3, sends)
                assertEquals(3, captures)
                assertEquals("2026-12-14/2", legacyQuota.readText())

                used = 50 // The rest of the account's requests were made outside this app.
                controller.refresh()
                controller.state.first { it.freeUsage == AiCoachFreeUsage(50, 50, 0) }
                assertEquals(3, sends)
                assertEquals(3, captures)
                controller.request(true)
                val limited = controller.state.first { it.stage == AiCoachStage.Error }
                assertEquals(AiCoachError.FreeDailyLimit, limited.error)
                assertEquals(retryAt, limited.retryAt)
                assertEquals(429, limited.evaluationEvents.last().httpStatus)
                assertEquals(4, sends)
                assertEquals(AiCoachAssessment.Paragraph("Coaching 3"), limited.result?.assessment)
            }
        } finally {
            scope.cancel()
        }
    }

    @Test fun cancellationBeforeCaptureCompletesOrAfterSendPreventsResultStorage() = runBlocking {
        val store = AiCoachLocalStore(temporary.newFolder(), fakeCipher)
        store.connect(key)
        store.setConsent(true)
        val capturing = CompletableDeferred<Unit>()
        val captured = CompletableDeferred<Unit>()
        val posted = CompletableDeferred<Unit>()
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        val remote = object : AiCoachRemote {
            override suspend fun exchange(code: String, verifier: String) = error("No OAuth")
            override suspend fun freeUsage(key: String): AiCoachFreeUsage? = null
            override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit) = route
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
            }, prompt = { _, _, _ -> "system" }, revisions = MutableStateFlow(null),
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
                assertTrue(early.state.value.evaluationEvents.none { it.step == AiCoachEvaluationStep.RequestStarted })

                captured.complete(Unit)
                val late = controller()
                late.state.first { it.ready }
                late.request(true)
                posted.await()
                late.cancel()
                assertEquals(AiCoachStage.Cancelled, late.state.value.stage)
                assertTrue(late.state.value.evaluationEvents.any { it.step == AiCoachEvaluationStep.RequestStarted })

                assertNull(store.result())
            }
        } finally {
            scope.cancel()
        }
    }
}
