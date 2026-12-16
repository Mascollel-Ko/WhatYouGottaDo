package com.training.trackplanner.analysis.coach

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
}
