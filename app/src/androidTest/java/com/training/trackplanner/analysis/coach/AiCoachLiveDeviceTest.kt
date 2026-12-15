package com.training.trackplanner.analysis.coach

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.JsonObject
import com.training.trackplanner.R
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.analysis.insight.AiInsightRequest
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import com.training.trackplanner.data.SeedData
import com.training.trackplanner.data.TrainingDatabase
import com.training.trackplanner.data.TrainingRepository
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class AiCoachLiveDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun syntheticSummaryReachesOpenRouterAndIsSavedAndDisplayed() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("aiCoachLive") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val keyFile = File(context.filesDir, "ai-coach-live-test-key")
        val key = if (keyFile.isFile) keyFile.readText().trim().also { check(keyFile.delete()) } else ""
        check(isOpenRouterKey(key)) { "Provision the opt-in free test credential in the app-private file" }

        val dir = context.noBackupFilesDir.resolve("ai-coach-live-synthetic")
        val cipher = AndroidKeystoreSessionCipher("whatyougottado.ai-coach.live-test", "synthetic")
        val store = AiCoachLocalStore(dir, cipher)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            store.connect(key)
            val repository = TrainingRepository(db, context)
            runBlocking {
                db.exerciseDao().insertAll(SeedData.exercises(context))
                for ((daysAgo, reps) in listOf(35L to 5, 15L to 6, 1L to 7)) {
                    val day = today.minusDays(daysAgo)
                    val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                    val dao = db.workoutDao()
                    val entry = dao.insertEntry(WorkoutEntry(
                        date = day.toString(), exerciseStableKey = "barbell_back_squat", exerciseName = "Squat",
                        category = "근력운동", createdAt = time, performedAt = time,
                        firstConfirmedAt = time, completedAt = time
                    ))
                    dao.insertSet(WorkoutSet(entryId = entry, setIndex = 1, reps = reps, weightKg = 92.0,
                        rpe = 8.5, confirmed = true))
                }
            }
            val controller = AiCoachController(
                scope, store, OpenRouterAiCoach(),
                capture = { request -> repository.aiInsightSnapshot(request).toCoachInput() },
                prompt = { domain, korean ->
                    AiCoachPrompt.compose(domain, korean) { file ->
                        context.assets.open("ai-coach/$file").bufferedReader().use { it.readText() }
                    }
                },
                revisions = emptyFlow()
            )
            val configuration = Configuration(context.resources.configuration).apply { setLocales(LocaleList(Locale.KOREAN)) }
            compose.setContent {
                val localized = LocalContext.current.createConfigurationContext(configuration)
                CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides configuration) {
                    MaterialTheme {
                        Surface(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())) {
                            AiCoachEntry(controller)
                        }
                    }
                }
            }
            compose.waitUntil(10_000) { controller.state.value.ready }
            compose.onNodeWithTag("aiCoachRequest").performScrollTo().performClick()
            compose.onNodeWithText(context.createConfigurationContext(configuration).getString(R.string.ai_coach_agree))
                .performClick()
            compose.waitUntil(120_000) { controller.state.value.stage in setOf(AiCoachStage.Completed, AiCoachStage.Error) }
            val outcome = controller.state.value
            assertEquals(outcome.evaluationEvents.joinToString { it.label() }, AiCoachStage.Completed, outcome.stage)
            val stored = AiCoachLocalStore(dir, cipher).result()
            assertNotNull(stored)
            assertTrue(stored!!.insight.isNotBlank())
            assertEquals(AiCoachPrivacyPolicy.route.providerName, stored.provider)
            assertEquals(stored, outcome.result)
            val usage = checkNotNull(outcome.freeUsage) { "OpenRouter did not return account request counts" }
            assertTrue(usage.limit > 0)
            assertTrue(usage.remaining in 0..usage.limit)
            compose.onNodeWithTag("aiCoachFreeUsage").performScrollTo().assertIsDisplayed()
            Log.i("AiCoachLiveTest", "OpenRouterFreeUsage · ${usage.limit} limit · ${usage.used} used · ${usage.remaining} left")
            compose.onNodeWithTag("aiCoachResult").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(stored.insight).assertIsDisplayed()
            compose.waitUntil(5_000) {
                controller.state.value.evaluationEvents.any { it.step == AiCoachEvaluationStep.ResultDisplayed }
            }
            compose.onNodeWithTag("aiCoachLoading").assertDoesNotExist()
            for (event in controller.state.value.evaluationEvents) Log.i("AiCoachLiveTest", event.label())
            // Android finishes the dialog window's exit animation after its Compose nodes are gone.
            SystemClock.sleep(450)
            val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            try {
                checkNotNull(context.getExternalFilesDir(null)).resolve("ai-coach-live-synthetic.png")
                    .outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally {
                screenshot.recycle()
            }

            // Probe actual API error and output limit with the same route and synthetic payload.
            // Only the test changes the request. Production never retries a failed generation.
            runBlocking {
                val request = AiInsightRequest(domains = setOf(AiInsightDomain.TRAINING))
                val input = repository.aiInsightSnapshot(request).toCoachInput()
                val prompt = AiCoachPrompt.compose(request.domains.single(), true) { file ->
                    context.assets.open("ai-coach/$file").bufferedReader().use { it.readText() }
                }
                assertOpenRouterFailure(key, input, prompt, AiCoachError.ServiceHttp) { it.remove("messages") }
                assertOpenRouterFailure(key, input, prompt, AiCoachError.AnswerTruncated) {
                    it.addProperty("max_tokens", 1)
                    it.addProperty("max_completion_tokens", 1)
                }
            }
        } finally {
            scope.cancel()
            db.close()
            store.disconnect()
            store.deleteResult()
            dir.deleteRecursively()
        }
    }

    private suspend fun assertOpenRouterFailure(
        key: String, input: AiCoachVerifiedInput, prompt: String, expected: AiCoachError, change: (JsonObject) -> Unit
    ) {
        val https = AiCoachHttpsTransport()
        val client = OpenRouterAiCoach(object : AiCoachTransport {
            override suspend fun request(
                path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
            ): JsonObject {
                assertEquals("chat/completions", path)
                change(checkNotNull(body))
                return https.request(path, key, body, onStatus, beforePost)
            }
        })
        val events = mutableListOf<AiCoachEvaluationEvent>()
        val failure = runCatching {
            client.evaluate(key, AiCoachPrivacyPolicy.route, input, prompt, events::add) {}
        }.exceptionOrNull() as? AiCoachFailure
        for (event in events) Log.i("AiCoachLiveTest", event.label())
        assertEquals(events.joinToString { it.label() }, expected, failure?.error)
    }
}
