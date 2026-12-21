package com.training.trackplanner.analysis.coach

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import com.training.trackplanner.data.InitialUserProfile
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
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AiPlanLiveDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun optInFreeSyntheticRequestAppliesAndUndoesInRoom() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("aiPlanLive") == "true")
        verify(live = true, emptyPlan = InstrumentationRegistry.getArguments().getString("aiPlanEmpty") == "true")
    }

    @Test fun narrowLargeTextPlanFlowKeepsApprovalAndUndoAccessible() = verify(live = false)

    @Test fun emptyCalendarOffersAndRestoresFourWeekRecommendation() = verify(live = false, emptyPlan = true)

    private fun verify(live: Boolean, emptyPlan: Boolean = false) {
        val route = if (live) AiCoachPrivacyPolicy.workoutRoutes.firstOrNull() else fixturePlanModel
        assumeTrue("Live plan test requires an enrolled strict Free route", route != null)
        val selection = checkNotNull(route)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.filesDir, "ai-plan-live-test-key")
        val key = if (live && file.isFile) file.readText().trim().also { check(file.delete()) }
            else if (live) "" else "sk-or-v1-" + "a".repeat(32)
        check(isOpenRouterKey(key))
        val dir = context.noBackupFilesDir.resolve("ai-plan-test-" + UUID.randomUUID())
        val cipher = AndroidKeystoreSessionCipher("whatyougottado.ai-plan.live-test", "synthetic")
        val local = AiCoachLocalStore(dir, cipher)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        val repository = TrainingRepository(db, context)
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1).toString()
        val squat = "barbell_back_squat"
        try {
            local.connect(key)
            if (live) local.select(selection)
            if (!emptyPlan) local.save(AiCoachResult(
                AiCoachAssessment.Sections(listOf("최근 스쿼트를 평가했습니다."), listOf("다음 훈련의 세트 구성을 확인하세요.")),
                Instant.now().toEpochMilli(), AiInsightDomain.STRENGTH, today.toString(),
                AiCoachPrivacyPolicy.liquidRoute.model, AiCoachPrivacyPolicy.liquidRoute.providerName,
                AiCoachPrompt.VERSION, "fixture", "saved-analysis", AiCoachPrompt.VALIDATION, null
            ))
            runBlocking {
                db.exerciseDao().insertAll(SeedData.exercises(context))
                db.initialUserProfileDao().upsert(InitialUserProfile(primaryGoal = "STRENGTH_GAIN"))
                val workouts = db.workoutDao()
                for (offset in listOf(1L, 8L, 15L, 22L)) {
                    val row = workouts.insertEntry(WorkoutEntry(date = today.minusDays(offset).toString(),
                        exerciseStableKey = squat, exerciseName = "스쿼트", category = "근력운동"))
                    workouts.insertSet(WorkoutSet(entryId = row, setIndex = 1, reps = 5, weightKg = 110.0, rpe = 7.0, confirmed = true))
                }
                repeat(if (emptyPlan) 0 else 2) { index ->
                    val row = workouts.insertEntry(WorkoutEntry(date = tomorrow, exerciseStableKey = squat,
                        exerciseName = "스쿼트", category = "근력운동", displayOrder = index + 1, restSeconds = 150))
                    repeat(4) { set -> workouts.insertSet(WorkoutSet(entryId = row, setIndex = set + 1,
                        reps = 5, weightKg = 110.0)) }
                }
            }
            val before = runBlocking { db.workoutDao().allEntriesWithSets() }
            val https = AiCoachHttpsTransport()
            val assets = checkNotNull(context.getExternalFilesDir(null))
            val transport = if (!live) AiPlanFixtureTransport(squat) else object : AiCoachTransport {
                override suspend fun request(
                    path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
                ): JsonObject {
                    val started = System.nanoTime()
                    val response = https.request(path, key, body, onStatus, beforePost)
                    if (path == "chat/completions") {
                        assets.resolve("ai-plan-synthetic-request.json").writeText(checkNotNull(body).toString())
                        val safe = JsonObject().apply {
                            for (field in listOf("id", "model", "provider", "usage")) add(field, response.get(field))
                            addProperty("elapsedMs", (System.nanoTime() - started) / 1_000_000)
                            val choice = response.array("choices")?.firstOrNull()?.asJsonObject
                            addProperty("finish", choice?.text("finish_reason"))
                            addProperty("content", choice?.obj("message")?.text("content"))
                        }
                        assets.resolve("ai-plan-synthetic-response.json").writeText(safe.toString())
                    }
                    return response
                }
            }
            val coach = if (live) OpenRouterAiCoach(transport, selected = local::selection) else
                OpenRouterAiCoach(transport, selected = local::selection, catalog = AiModelCatalog(transport, setOf(selection), now = Instant::now))
            val oauth = AiCoachController(scope, local, coach, capture = { error("not used") },
                prompt = { _, _, _ -> "" }, revisions = emptyFlow())
            val controller = AiPlanController(scope, context, repository.aiPlan, local, coach)
            val configuration = Configuration(context.resources.configuration).apply {
                setLocales(LocaleList(Locale.KOREAN))
                fontScale = 1.3f
            }
            compose.setContent {
                val localized = LocalContext.current.createConfigurationContext(configuration)
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides configuration,
                    LocalDensity provides Density(density, 1.3f)) {
                    MaterialTheme {
                        Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                            AiCoachEntry(oauth, plan = controller)
                        }
                    }
                }
            }
            compose.waitUntil(10_000) { oauth.state.value.ready }
            if (!emptyPlan) compose.onNodeWithText("최근 스쿼트를 평가했습니다.").performScrollTo().assertIsDisplayed()
            if (!live && !emptyPlan) {
                compose.onNodeWithTag("aiCoachConsideration").performScrollTo().performTextInput("평가에서 주간 빈도도 살펴봐 주세요.")
            }
            compose.onNodeWithTag("aiCoachPlan").performScrollTo().performClick()
            if (!emptyPlan) compose.onNodeWithText("분석 관점 · 근력운동 중심").performScrollTo().assertIsDisplayed()
            if (!live && !emptyPlan) {
                compose.onNodeWithTag("aiPlanConsideration").performScrollTo().performTextInput("휴식 간격을 넉넉히 잡아 주세요.")
            }
            if (emptyPlan) {
                compose.onNodeWithText("4주").performClick()
                compose.waitUntil(10_000) { controller.state.value.recommend == true }
                compose.onNodeWithText("AI 계획 추천받기").assertIsDisplayed().performClick()
            } else compose.onNodeWithText("AI 변경 제안받기").assertIsDisplayed().performClick()
            compose.waitUntil(10_000) { controller.state.value.stage == AiPlanStage.Consent }
            compose.onNodeWithTag("aiWorkoutAdultCheck").performScrollTo().performClick()
            compose.onNodeWithText("동의하고 평가받기").performScrollTo().performClick()
            compose.waitUntil(100_000) { !controller.state.value.busy }
            val view = controller.state.value
            assertNotNull(view.toString(), view.preview)
            assertEquals("Live reply must offer a verified adjustment to exercise approval", true, view.preview?.changes?.isNotEmpty())
            if (emptyPlan) {
                val preview = checkNotNull(view.preview)
                val weeks = preview.changes.map {
                    val day = LocalDate.parse(checkNotNull(it.after).entry.date)
                    java.time.temporal.ChronoUnit.DAYS.between(preview.data.window.start, day) / 7
                }.toSet()
                assertEquals(setOf(0L, 1L, 2L, 3L), weeks)
                if (!live) assertTrue(preview.answer.fromRecentHistory)
            }
            if (!live && !emptyPlan) {
                compose.onNodeWithTag("aiPlanCalendar-Added").performScrollTo().assertIsDisplayed()
                compose.onNodeWithTag("aiPlanCalendar-Existing").performScrollTo().assertIsDisplayed()
                compose.onNodeWithTag("aiPlanCalendar-Removed").performScrollTo().assertIsDisplayed()
                compose.onNodeWithText("사용한 모델 " + fixturePlanModel.model + " · " + fixturePlanModel.providerName)
                    .performScrollTo().assertIsDisplayed()
                assertEquals(AiCoachScope.STRENGTH, controller.state.value.focus)
            }
            assertEquals(before, runBlocking { db.workoutDao().allEntriesWithSets() })
            val approve = compose.onNodeWithText("변경 승인하고 반영").assertIsDisplayed()
            compose.waitForIdle()
            val screenshot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val filename = when {
                live -> "ai-plan-320dp-preview.png"
                emptyPlan -> "ai-plan-320dp-recommendation.png"
                else -> "ai-plan-320dp-fixture-preview.png"
            }
            assets.resolve(filename).outputStream().use {
                screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            screenshot.recycle()
            approve.performClick()
            compose.waitUntil(10_000) { controller.state.value.stage == AiPlanStage.Applied }
            assertNotEquals(before, runBlocking { db.workoutDao().allEntriesWithSets() })
            compose.onNodeWithText("최근 조율 되돌리기").performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithText("되돌리기 확인").performClick()
            compose.waitUntil(10_000) { controller.state.value.stage == AiPlanStage.Restored }
            assertEquals(before, runBlocking { db.workoutDao().allEntriesWithSets() })
        } finally {
            scope.cancel()
            local.disconnect()
            dir.deleteRecursively()
            db.close()
        }
    }
}

private val fixturePlanModel = AiModelSelection("example/plan:free", "example/plan-20261216", "example/fp4", "Example")

private class AiPlanFixtureTransport(private val exercise: String) : AiCoachTransport {
    override suspend fun request(path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit,
        beforePost: () -> Unit): JsonObject {
        val selection = fixturePlanModel
        val model = selection.model
        val revision = selection.revision
        val zero = """{"prompt":"0","completion":"0"}"""
        val endpoint = """{"tag":"${selection.providerTag}","provider_name":"${selection.providerName}","model_id":"$model",
            "name":"${selection.providerName} | $revision:free","context_length":262144,"max_completion_tokens":8192,
            "status":0,"pricing":$zero,"safety_retention":false,
            "supported_parameters":["temperature","max_tokens","response_format","structured_outputs","reasoning"]}"""
        val result = when (path) {
            "endpoints/zdr" -> """{"data":[$endpoint]}"""
            "key" -> """{"data":{"is_free_tier":true}}"""
            "models", "models/user" -> """
                {"data":[{"id":"$model","canonical_slug":"$revision","pricing":$zero,
                "architecture":{"input_modalities":["text"],"output_modalities":["text"]}}]}
            """.trimIndent()
            "models/$model/endpoints" -> """
                {"data":{"id":"$model","endpoints":[$endpoint]}}
            """.trimIndent()
            "chat/completions" -> {
                beforePost()
                val input = checkNotNull(jsonObject(checkNotNull(body).getAsJsonArray("messages")[1].asJsonObject.text("content")!!))
                val id = input.text("requestId")
                val emptyPlan = input.text("intent") == "RECOMMEND_NEW_PLAN"
                val messages = body.getAsJsonArray("messages")
                if (emptyPlan) assertEquals(2, messages.size()) else {
                    assertEquals("STRENGTH", input.text("focus"))
                    assertEquals("user", messages[2].asJsonObject.text("role"))
                    val context = jsonObject(checkNotNull(messages[2].asJsonObject.text("content")))
                    assertEquals("휴식 간격을 넉넉히 잡아 주세요.", context?.text("trainingConsideration"))
                    assertFalse(body.toString().contains("평가에서 주간 빈도"))
                }
                val text = if (emptyPlan) {
                    "{"
                } else {
                    val firstScheduled = checkNotNull(input.obj("future")?.array("days"))
                        .first { it.asJsonArray[2].asJsonArray.size() > 0 }.asJsonArray
                    val date = firstScheduled[0].asString
                    val next = LocalDate.parse(date).plusDays(1)
                    """
                        {"requestId":"$id","status":"CHANGE","assessment":"스쿼트 처방이 같은 날 겹칩니다.",
                        "proposal":"두 번째 스쿼트만 제거합니다.","commands":[{"batch":"duplicate",
                        "type":"REMOVE_PLANNED_ITEM","date":"$date","itemRef":"p2","stableKey":"$exercise",
                        "newStableKey":null,"toDate":null,"newOrder":null,"sets":[]},
                        {"batch":"new","type":"ADD_EXERCISE","date":"$next","itemRef":null,"stableKey":"$exercise",
                        "newStableKey":null,"toDate":null,"newOrder":null,"sets":[
                          {"reps":5,"seconds":null,"loadKg":null,"secondaryKg":null,"restSeconds":150,
                           "loadState":"USER_CALIBRATION_REQUIRED"}]}]}
                    """.trimIndent()
                }
                val finish = if (emptyPlan) "length" else "stop"
                val response = checkNotNull(jsonObject("""
                    {"id":"gen-synthetic","model":"$model","provider":"${selection.providerName}","usage":{"cost":0,"is_byok":false},
                    "choices":[{"finish_reason":"$finish","message":{}}]}
                """.trimIndent()))
                response.getAsJsonArray("choices")[0].asJsonObject.getAsJsonObject("message").addProperty("content", text)
                onStatus(200)
                return response
            }
            else -> error("Unexpected test route")
        }
        onStatus(200)
        return checkNotNull(jsonObject(result))
    }
}
