package com.training.trackplanner.analysis.coach

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.JsonObject
import com.training.trackplanner.R
import com.training.trackplanner.analysis.badminton.BadmintonPracticeCatalog
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import com.training.trackplanner.data.InitialUserProfile
import com.training.trackplanner.data.ProgramApplication
import com.training.trackplanner.data.ProgramPrescriptionSet
import com.training.trackplanner.data.ProgramWorkoutLink
import com.training.trackplanner.data.ProgressionBase
import com.training.trackplanner.data.ProgressionMode
import com.training.trackplanner.data.ProgressionRole
import com.training.trackplanner.data.ProgressionRule
import com.training.trackplanner.data.SmashSpeedRecord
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class AiCoachLiveDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun syntheticSummaryReachesOpenRouterAndIsSavedAndDisplayed() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("aiCoachLive") == "true")
        val args = InstrumentationRegistry.getArguments()
        val mixed = args.getString("aiCoachCase") == "mixed"
        val productionRoute = args.getString("aiCoachRoute") == "workout"
        val selected = AiCoachPrivacyPolicy.strictWorkoutRoutes.firstOrNull().takeIf { productionRoute }
        assumeTrue("Workout route mode requires an enrolled strict Free route", !productionRoute || selected != null)
        val assessment = args.getString("aiCoachScope")?.let(AiCoachScope::valueOf) ?: AiCoachScope.OVERALL
        val caseName = (if (productionRoute) "workout-" else "") +
            (if (mixed) "mixed-" + assessment.promptName else "matched")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val artifacts = checkNotNull(context.getExternalFilesDir(null))
        val keyFile = File(context.filesDir, "ai-coach-live-test-key")
        val key = if (keyFile.isFile) keyFile.readText().trim().also { check(keyFile.delete()) } else ""
        check(isOpenRouterKey(key)) { "Provision the opt-in free test credential in the app-private file" }

        val dir = context.noBackupFilesDir.resolve("ai-coach-live-synthetic")
        val cipher = AndroidKeystoreSessionCipher("whatyougottado.ai-coach.live-test", "synthetic")
        val store = AiCoachLocalStore(dir, cipher)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val zone = ZoneId.of("Asia/Seoul")
        val clock = Instant.parse("2026-12-07T03:00:00Z")
        val today = clock.atZone(zone).toLocalDate()
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            store.connect(key)
            selected?.let(store::select)
            val repository = TrainingRepository(db, context)
            runBlocking {
                db.exerciseDao().insertAll(SeedData.exercises(context))
                populate(db, today, zone, mixed)
                if (mixed) repository.rebuildStrengthAnalysisFromRawHistory()
            }
            val https = AiCoachHttpsTransport()
            val recorder = object : AiCoachTransport {
                override suspend fun request(
                    path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
                ): JsonObject {
                    val response = https.request(path, key, body, onStatus, beforePost)
                    if (path == "chat/completions") {
                        // This opt-in test sends only the synthetic Room fixture.
                        artifacts.resolve("$caseName-request.json").writeText(checkNotNull(body).toString())
                        val sample = JsonObject().apply {
                            for (field in listOf("id", "model", "provider", "usage")) add(field, response.get(field))
                            val choice = response.array("choices")?.firstOrNull()?.asJsonObject
                            addProperty("finish", choice?.text("finish_reason"))
                            addProperty("content", choice?.obj("message")?.text("content"))
                        }
                        artifacts.resolve("$caseName-response.json").writeText(sample.toString())
                    }
                    return response
                }
            }
            val controller = AiCoachController(
                scope, store, OpenRouterAiCoach(recorder, syntheticValidation = !productionRoute, selected = store::selection),
                capture = { request -> repository.aiInsightSnapshot(request).toCoachInput(request) },
                prompt = { scope, korean, hypertrophyGoal ->
                    AiCoachPrompt.compose(scope, korean, hypertrophyGoal) { file ->
                        context.assets.open("ai-coach/$file").bufferedReader().use { it.readText() }
                    }
                },
                revisions = emptyFlow(), now = { clock }, zone = { zone }
            )
            val configuration = Configuration(context.resources.configuration).apply {
                setLocales(LocaleList(Locale.KOREAN))
                fontScale = 1.3f
            }
            compose.setContent {
                val localized = LocalContext.current.createConfigurationContext(configuration)
                val density = LocalDensity.current.density
                CompositionLocalProvider(
                    LocalContext provides localized, LocalConfiguration provides configuration,
                    LocalDensity provides Density(density, 1.3f)
                ) {
                    MaterialTheme {
                        Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
                            Box(contentAlignment = Alignment.TopCenter) {
                                Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                                    AiCoachEntry(controller)
                                }
                            }
                        }
                    }
                }
            }
            compose.waitUntil(10_000) { controller.state.value.ready }
            val locale = context.createConfigurationContext(configuration)
            if (assessment != AiCoachScope.OVERALL) {
                compose.onNodeWithText(locale.getString(R.string.ai_coach_scope, locale.getString(R.string.ai_coach_overall)))
                    .performScrollTo().performClick()
                val label = if (assessment == AiCoachScope.BADMINTON) R.string.ai_coach_badminton else R.string.ai_coach_strength
                compose.onNodeWithText(locale.getString(label)).performClick()
            }
            compose.onNodeWithTag("aiCoachRequest").performScrollTo().performClick()
            compose.waitUntil(30_000) {
                controller.state.value.stage in setOf(AiCoachStage.ConsentRequired, AiCoachStage.Error)
            }
            assertEquals(controller.state.value.error?.name, AiCoachStage.ConsentRequired, controller.state.value.stage)
            if (productionRoute) compose.onNodeWithTag("aiWorkoutAdultCheck").performScrollTo().performClick()
            compose.onNodeWithText(context.createConfigurationContext(configuration).getString(R.string.ai_coach_agree))
                .performClick()
            compose.waitUntil(120_000) { controller.state.value.stage in setOf(AiCoachStage.Completed, AiCoachStage.Error) }
            val outcome = controller.state.value
            assertEquals(outcome.evaluationEvents.joinToString { it.label() }, AiCoachStage.Completed, outcome.stage)
            val stored = AiCoachLocalStore(dir, cipher).result()
            assertNotNull(stored)
            val sections = checkNotNull(stored!!.assessment as? AiCoachAssessment.Sections)
            assertTrue(sections.diagnosis.isNotEmpty() && sections.improvement.isNotEmpty())
            assertEquals(selected?.providerName ?: AiCoachModelPolicy.route.providerName, stored.provider)
            assertEquals(stored, outcome.result)
            assertEquals(assessment.savedDomain, stored.domain)
            val usage = checkNotNull(outcome.freeUsage) { "OpenRouter did not return account request counts" }
            assertTrue(usage.limit > 0)
            assertTrue(usage.remaining in 0..usage.limit)
            compose.onNodeWithTag("aiCoachFreeUsage").performScrollTo().assertIsDisplayed()
            Log.i("AiCoachLiveTest", "OpenRouterFreeUsage · ${usage.limit} limit · ${usage.used} used · ${usage.remaining} left")
            compose.onNodeWithTag("aiCoachResult").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(sections.diagnosis.first()).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(sections.improvement.first()).performScrollTo().assertIsDisplayed()
            compose.waitUntil(5_000) {
                controller.state.value.evaluationEvents.any { it.step == AiCoachEvaluationStep.ResultDisplayed }
            }
            compose.onNodeWithTag("aiCoachLoading").assertDoesNotExist()
            for (event in controller.state.value.evaluationEvents) Log.i("AiCoachLiveTest", event.label())
            // Android finishes the dialog window's exit animation after its Compose nodes are gone.
            SystemClock.sleep(450)
            for (section in listOf("Diagnosis", "Improvement")) {
                compose.onNodeWithTag("aiCoach$section").performScrollTo().assertIsDisplayed()
                if (section == "Improvement") {
                    compose.onNodeWithText(sections.improvement[minOf(1, sections.improvement.lastIndex)])
                        .performScrollTo().assertIsDisplayed()
                }
                val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
                try {
                    artifacts.resolve("$caseName-$section.png").outputStream().use {
                        screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                } finally {
                    screenshot.recycle()
                }
            }

            if (!mixed && !productionRoute) {
                // These explicit probes use the same free route. The app does not retry failed requests.
                runBlocking {
                    val request = assessment.request(clock, zone)
                    val input = repository.aiInsightSnapshot(request).toCoachInput(request)
                    val prompt = AiCoachPrompt.compose(assessment, true, input.hypertrophyGoal) { file ->
                        context.assets.open("ai-coach/$file").bufferedReader().use { it.readText() }
                    }
                    assertOpenRouterFailure(key, input, prompt, AiCoachError.ServiceHttp) { it.remove("messages") }
                    assertOpenRouterFailure(key, input, prompt, AiCoachError.AnswerTruncated) {
                        it.addProperty("max_tokens", 1)
                        it.addProperty("max_completion_tokens", 1)
                    }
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

    private suspend fun populate(db: TrainingDatabase, today: LocalDate, zone: ZoneId, mixed: Boolean) {
        suspend fun workout(daysAgo: Long, key: String, category: String, reps: Int, kg: Double, rpe: Double, seconds: Int): Long {
            val day = today.minusDays(daysAgo)
            val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
            val dao = db.workoutDao()
            val entry = dao.insertEntry(WorkoutEntry(
                date = day.toString(), exerciseStableKey = key, exerciseName = key,
                category = category, createdAt = time, performedAt = time, firstConfirmedAt = time, completedAt = time
            ))
            dao.insertSet(WorkoutSet(
                entryId = entry, setIndex = 1, reps = reps, weightKg = kg, rpe = rpe, seconds = seconds, confirmed = true
            ))
            return entry
        }
        if (mixed) {
            db.initialUserProfileDao().upsert(InitialUserProfile(primaryGoal = "STRENGTH_GAIN"))
            // The same weekly pattern used by the mixed AI Insight repository fixture.
            for (week in 19L downTo 0L) {
                workout(week * 7 + 5, "barbell_back_squat", "근력운동", 5, 125.0 - week, 7.0, 0)
                workout(week * 7 + 3, BadmintonPracticeCatalog.BADMINTON_STABLE_KEY, "스포츠", 0, 0.0, 6.5,
                    if (week < 4) 110 * 60 else 70 * 60)
                workout(week * 7 + 1, BadmintonPracticeCatalog.BADMINTON_LESSON_STABLE_KEY, "스포츠", 0, 0.0, 6.0, 40 * 60)
                workout(week * 7 + 2, "ex_a61f1e96", "근력운동", 5, 60.0, 7.5, 0)
            }
            val entry = workout(5, "barbell_back_squat", "근력운동", 1, 145.0, 10.0, 0)
            workout(12, "dumbbell_single_leg_rdl", "근력운동", 8, 20.0, 6.0, 0)
            workout(9, "cable_hip_adduction", "근력운동", 10, 10.0, 6.0, 0)
            db.smashSpeedDao().upsert(SmashSpeedRecord(date = today.minusDays(18).toString(), speedKmh = 158.0))
            db.smashSpeedDao().upsert(SmashSpeedRecord(date = today.minusDays(4).toString(), speedKmh = 165.0))
            val progression = db.programProgressionDao()
            progression.putApplication(ProgramApplication(
                id = "synthetic-app", programStableKey = "synthetic-program", programName = "Synthetic",
                startDate = today.minusDays(7).toString(), appliedAt = today.minusDays(8).atStartOfDay(zone).toInstant().toEpochMilli()
            ))
            progression.putLink(ProgramWorkoutLink(
                entryId = entry, applicationId = "synthetic-app", sourceProgramStableKey = "synthetic-program",
                sourceItemId = "synthetic-item", programName = "Synthetic", weekNumber = 1, dayOfWeek = 1,
                trackId = "untracked", trackLabel = "Synthetic", sequence = 0, role = ProgressionRole.MAIN,
                mode = ProgressionMode.DIRECT, basePolicy = ProgressionBase.UNIFORM, anchorSetIndex = null,
                needsReview = false, rule = ProgressionRule()
            ))
            progression.putPrescription(ProgramPrescriptionSet(
                entry, 1, originalReps = 1, originalKg = 142.5, originalSeconds = 0, plannedKg = 145.0,
                originalTargetRpeMin = 9.0, plannedTargetRpeMin = 9.5
            ))
        } else {
            for ((daysAgo, reps) in listOf(35L to 5, 15L to 6, 1L to 7)) {
                workout(daysAgo, "barbell_back_squat", "근력운동", reps, 92.0, 8.5, 0)
            }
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
        }, syntheticValidation = true)
        val events = mutableListOf<AiCoachEvaluationEvent>()
        val failure = runCatching {
            client.evaluate(key, AiCoachModelPolicy.route, input, prompt, events::add) {}
        }.exceptionOrNull() as? AiCoachFailure
        for (event in events) Log.i("AiCoachLiveTest", event.label())
        assertEquals(events.joinToString { it.label() }, expected, failure?.error)
    }
}
