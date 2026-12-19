package com.training.trackplanner.analysis.coach

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightPayload
import com.training.trackplanner.analysis.insight.insightSha256
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files

@RunWith(AndroidJUnit4::class)
class AiModelLiveRouteTest {
    @Test fun explicitlyProvisionedFreeAccountRunsShortAndFullSyntheticFixtures() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val credential = context.cacheDir.resolve("openrouter-synthetic-test-credential")
        assumeTrue("Opt-in test requires a developer key in private app cache", credential.isFile)
        val key = try { credential.readText().trim() } finally { credential.delete() }
        check(isOpenRouterKey(key))
        val root = Files.createTempDirectory(context.cacheDir.toPath(), "ai-model-live").toFile()
        val store = AiCoachLocalStore(root,
            AndroidKeystoreSessionCipher("whatyougottado.ai-model-test", "whatyougottado/ai-model-test"))
        try {
            store.connect(key)
            val remote = OpenRouterAiCoach(selected = store::selection)
            val selection = remote.listModels(checkNotNull(store.key())).candidates.single {
                it.selection.model == "nvidia/nemotron-3.5-super-vl:free" && it.selection.providerTag == "nvidia"
            }
            assertEquals(null, selection.issue)
            store.select(selection.selection)
            assertTrue("The existing OpenRouter connection was preserved", store.key() == key)
            for (fixture in listOf(AiModelFixture.Short, AiModelFixture.Timeline)) {
                val events = mutableListOf<AiCoachEvaluationEvent>()
                val receipt = try {
                    remote.runFixture(key, selection.selection, fixture, context.assets, events::add) { }
                } catch (failure: AiCoachFailure) {
                    throw AssertionError("Synthetic ${fixture.name}: ${failure.error}, HTTP ${failure.httpStatus}, events " +
                        events.joinToString { it.label() })
                }
                assertEquals(fixture, receipt.fixture)
                assertTrue((receipt.inputTokens ?: 0) > 0)
                assertTrue(events.any { it.step == AiCoachEvaluationStep.RouteVerified })
                assertTrue(events.any { it.step == AiCoachEvaluationStep.BillingVerified })
                store.recordFixtureSuccess(selection.selection, fixture)
            }
            assertEquals(setOf(AiModelFixture.Short, AiModelFixture.Timeline), store.fixtureSuccesses(selection.selection))
        } finally {
            store.disconnect()
        }
    }
    @Test fun strictWorkoutTransferUsesTheSameCoachAndPlanNetworkPaths() = runBlocking<Unit> {
        val liveRoute = AiCoachPrivacyPolicy.strictWorkoutRoutes.firstOrNull()
        assumeTrue("Opt-in preflight requires an enrolled strict Free route", liveRoute != null)
        val selection = checkNotNull(liveRoute)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val credential = context.cacheDir.resolve("openrouter-workout-transfer-test-credential")
        assumeTrue("Opt-in synthetic test requires a developer key in private app cache", credential.isFile)
        val key = try { credential.readText().trim() } finally { credential.delete() }
        check(isOpenRouterKey(key))
        val root = Files.createTempDirectory(context.cacheDir.toPath(), "ai-workout-transfer").toFile()
        val store = AiCoachLocalStore(root,
            AndroidKeystoreSessionCipher("whatyougottado.workout-transfer-test", "whatyougottado/workout-transfer-test"))
        val https = AiCoachHttpsTransport()
        var posts = 0
        val remote = OpenRouterAiCoach(object : AiCoachTransport {
            override suspend fun request(path: String, key: String?, body: JsonObject?,
                onStatus: (Int) -> Unit, beforePost: () -> Unit): JsonObject {
                val reply = https.request(path, key, body, onStatus, beforePost)
                if (path == "chat/completions") {
                    posts++
                    val user = checkNotNull(body?.array("messages")?.get(1)?.asJsonObject?.text("content"))
                    assertTrue(user.contains("WORKOUT_RELATIVE_V1"))
                    assertTrue(!user.contains("2026-12") && !user.contains("ofiAtCutoff") && !user.contains("zoneId"))
                    val usage = reply.obj("usage")
                    println("Strict Free synthetic POST $posts input=" + usage?.get("prompt_tokens") +
                        " output=" + usage?.get("completion_tokens") + " cost=" + usage?.get("cost") +
                        " byok=" + usage?.get("is_byok"))
                }
                return reply
            }
        }, selected = store::selection)
        try {
            store.connect(key)
            store.select(selection)
            val route = remote.preflight(key)
            val sample = AiModelFixture.Raw.load(context.assets)
            val history = checkNotNull(jsonObject(sample.user)?.obj("history")).toString()
            val input = AiCoachInputPolicy.inspect(AiInsightPayload(history, history.toByteArray().size, 0, insightSha256(history)))
            assertTrue(!store.hasConsent(selection) && !store.hasPlanConsent(selection))
            val results = listOf("coach", "plan").associateWith { feature ->
                runCatching {
                    if (feature == "coach") {
                        store.setConsent(true, selection)
                        val prompt = AiCoachPrompt.compose(AiCoachScope.OVERALL, true, input.hypertrophyGoal) { name ->
                            context.assets.open("ai-coach/$name").bufferedReader().use { it.readText() }
                        }
                        val reply = remote.evaluate(key, route, input, prompt, {}) { check(store.hasConsent(selection)) }
                        assertEquals(selection.providerName, reply.provider)
                    } else {
                        store.setPlanConsent(true, selection)
                        val schema = context.assets.open("ai-plan/response.json").bufferedReader().use {
                            checkNotNull(jsonObject(it.readText()))
                        }
                        val prompt = context.assets.open("ai-plan/prompt.txt").bufferedReader().use { it.readText() }
                        remote.plan(key, route, sample.user, checkNotNull(sample.requestId), prompt, schema) {
                            check(store.hasPlanConsent(selection))
                        }
                    }
                }.exceptionOrNull()?.let { failure ->
                    if (failure is AiCoachFailure) "${failure.error} (HTTP ${failure.httpStatus})" else failure::class.simpleName
                }
            }
            println("Strict Free synthetic outcomes $results")
            assertTrue("Strict Free synthetic outcomes: $results", results.values.all { it == null })
            assertEquals(2, posts)
        } finally {
            store.disconnect()
        }
    }

}
