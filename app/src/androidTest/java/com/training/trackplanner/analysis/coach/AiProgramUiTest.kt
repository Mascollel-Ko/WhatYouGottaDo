package com.training.trackplanner.analysis.coach

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.training.trackplanner.data.*
import com.training.trackplanner.data.v22.*
import com.training.trackplanner.skeletonFromProgram
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class AiProgramUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun programComparisonKeepsOriginalUntilApprovalAndUsesExistingSavePath() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        val repository = TrainingRepository(db, context)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val account = AiCoachLocalStore(context.noBackupFilesDir.resolve("ai-program-ui-fixture"),
            AndroidKeystoreSessionCipher("whatyougottado.ai-program.ui-test", "synthetic"))
        val today = LocalDate.now()
        val request = newBBalancedGenerationRequest("UI synthetic B", 4, today, 60, true,
            BBalancedGoalImportance(4, 2, 5, 5), availableEquipment = setOf("BODYWEIGHT", "맨몸", "BARBELL", "바벨",
                "플레이트", "랙", "벤치", "DUMBBELL", "덤벨", "KETTLEBELL", "케틀벨", "MACHINE", "머신",
                "케이블", "케이블 머신", "PULL-UP BAR", "철봉", "셔틀콕", "코트", "콘", "마커", "콘/마커"))
        try {
            val generated = runBlocking {
                repository.seedIfNeeded()
                repository.generateV22Program(request)
            }
            val proposal = requireNotNull(generated.bCoachMultiobjectiveProposal)
            val original = requireNotNull(proposal.accept(requireNotNull(proposal.decision.proposalFingerprint),
                generated.skeleton).skeleton)
            val fake = AiProgramFixtureRoute()
            account.disconnect()
            account.select(null)
            account.connect("sk-or-v1-" + "x".repeat(40))
            val gateway = OpenRouterAiCoach(fake, selected = account::selection,
                catalog = AiModelCatalog(fake, setOf(fake.selection)) { Instant.now() })
            val accountController = AiCoachController(scope, account, gateway,
                capture = { error("not used") }, prompt = { _, _, _ -> "" }, revisions = emptyFlow())
            val controller = AiProgramController(scope, context, account, gateway, repository::prepareAiProgram)
            controller.generated(request)
            val modelController = AiModelController(scope, account, gateway)
            val open = mutableStateOf(false)
            val draft = mutableStateOf(original)
            val configuration = Configuration(context.resources.configuration).apply {
                setLocales(LocaleList(Locale.KOREAN))
                fontScale = 1.3f
            }
            compose.setContent {
                val localized = LocalContext.current.createConfigurationContext(configuration)
                CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides configuration,
                    LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                    MaterialTheme {
                        Box(Modifier.width(320.dp)) {
                            Button(onClick = { controller.resume(); open.value = true }, modifier = Modifier.testTag("aiProgramImprove")) {
                                Text("AI로 프로그램 개선")
                            }
                            if (open.value) AiProgramDialog(controller, accountController, modelController, original,
                                request, proposal.decision, apply = {
                                    draft.value = checkNotNull(controller.approve(draft.value))
                                    open.value = false
                                }, close = { open.value = false })
                        }
                    }
                }
            }
            compose.waitUntil(10_000) { accountController.state.value.ready }
            compose.onNodeWithTag("aiProgramImprove").performClick()
            compose.onNodeWithText("여러 대안 만들기 (최대 3개)").performScrollTo().performClick()
            compose.onNodeWithTag("aiProgramRequest").performClick()
            compose.waitUntil(10_000) { controller.state.value.stage == AiProgramStage.Consent }
            compose.onNodeWithTag("aiWorkoutAdultCheck").performScrollTo().performClick()
            compose.onNodeWithText(context.createConfigurationContext(configuration).getString(com.training.trackplanner.R.string.ai_coach_agree)).performClick()
            compose.waitUntil(100_000) { fake.started.isCompleted }
            compose.onNodeWithTag("aiCoachGif").assertIsDisplayed()
            compose.onNodeWithTag("aiSessionHide").performScrollTo().performClick()
            compose.runOnIdle {
                assertFalse(open.value)
                assertTrue(controller.state.value.busy)
                assertEquals(original, draft.value)
            }
            fake.release.complete(Unit)
            compose.waitUntil(100_000) { controller.state.value.stage == AiProgramStage.Ready }
            assertEquals(controller.state.value.review?.excluded.toString(), 3, controller.state.value.review?.candidates?.size)
            compose.onNodeWithTag("aiProgramImprove").performClick()
            compose.onNodeWithTag("b_coach_candidate_AI_2").performScrollTo().performClick()
            compose.onNodeWithTag("b_coach_review_keep").performClick()
            compose.runOnIdle { assertFalse(open.value) }
            compose.onNodeWithTag("aiProgramImprove").performClick()
            compose.runOnIdle {
                assertEquals("AI_2", controller.state.value.selectedId)
                assertEquals(1, fake.posts.get())
            }
            compose.onNodeWithText("AI 변경 이유").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("b_coach_review_apply").performClick()
            compose.runOnIdle { assertFalse(open.value); assertNotEquals(original, draft.value) }
            val saved = runBlocking { repository.saveGeneratedProgram(null, draft.value) }
            val reopened = runBlocking { skeletonFromProgram(repository.programEditorSnapshot(saved)) }
            assertTrue(reopened.items.flatMap(ProgramSetPrescriptionResolver::resolve).any { it.targetRpeMin == 7.25 })
            assertTrue(runBlocking { db.workoutDao().allEntriesWithSets().isEmpty() })
        } finally {
            account.disconnect()
            scope.cancel()
            db.close()
        }
    }
}

private class AiProgramFixtureRoute : AiCoachTransport {
    val selection = AiModelSelection("example/program:free", "example/program-20261219", "example/fp4", "Example")
    val posts = java.util.concurrent.atomic.AtomicInteger()
    val started = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    override suspend fun request(path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit,
        beforePost: () -> Unit): JsonObject {
        val model = selection.model
        val revision = selection.revision
        val endpoint = """{"model_id":"$model","tag":"example/fp4","provider_name":"Example","name":"Example | $revision:free",
            "status":0,"context_length":1000000,"max_completion_tokens":32768,"pricing":{"prompt":0,"completion":0},
            "safety_retention":false,"supported_parameters":["max_tokens","structured_outputs"]}"""
        return when (path) {
            "key" -> checkNotNull(jsonObject("""{"data":{"is_free_tier":true}}"""))
            "models","models/user" -> checkNotNull(jsonObject("""{"data":[{"id":"$model","canonical_slug":"$revision",
                "pricing":{"prompt":0,"completion":0},"architecture":{"input_modalities":["text"],"output_modalities":["text"]}}]}"""))
            "endpoints/zdr" -> checkNotNull(jsonObject("""{"data":[$endpoint]}"""))
            "models/$model/endpoints" -> checkNotNull(jsonObject("""{"data":{"id":"$model","endpoints":[$endpoint]}}"""))
            "chat/completions" -> {
                beforePost()
                posts.incrementAndGet()
                started.complete(Unit)
                release.await()
                val input = checkNotNull(jsonObject(checkNotNull(body!!.array("messages")!![1].asJsonObject.text("content"))))
                val chosenDay = input.obj("future")!!.array("days")!!.first { d ->
                    d.asJsonArray[2].asJsonArray.any { item ->
                        item.asJsonArray[5].asJsonArray.size() >= 2 &&
                            item.asJsonArray[5].asJsonArray.all { set -> !set.asJsonArray[1].isJsonNull } &&
                            item.asJsonArray[1].asString != "split_stance_contralateral_cable_row_dumbbell_press"
                    }
                }.asJsonArray
                val item = chosenDay[2].asJsonArray.first {
                    it.asJsonArray[5].asJsonArray.size() >= 2 &&
                        it.asJsonArray[5].asJsonArray.all { set -> !set.asJsonArray[1].isJsonNull } &&
                        it.asJsonArray[1].asString != "split_stance_contralateral_cable_row_dumbbell_press"
                }.asJsonArray
                val result = JsonObject().apply {
                    addProperty("requestId", input.text("requestId"))
                    add("candidates", JsonArray().apply {
                        for (rpe in listOf(6.25, 7.25)) {
                            add(JsonObject().apply {
                                addProperty("status", "CHANGE"); addProperty("assessment", "합성 프로그램 확인")
                                addProperty("proposal", "목표 RPE 조정")
                                add("commands", JsonArray().apply {
                                    add(checkNotNull(jsonObject("""{"batch":"adjust","type":"UPDATE_PRESCRIPTION","date":"${chosenDay[0].asString}",
                                        "itemRef":"${item[0].asString}","stableKey":"${item[1].asString}","newStableKey":null,"toDate":null,"newOrder":null,"sets":[]}""")).apply {
                                        add("sets", JsonArray().apply {
                                            item[5].asJsonArray.forEach { set ->
                                                val s = set.asJsonArray
                                                add(JsonObject().apply {
                                                    add("reps", s[1]); add("seconds", s[2]); add("loadKg", s[3])
                                                    add("secondaryKg", s[4]); add("restSeconds", s[5]); add("loadState", s[6])
                                                    addProperty("targetRpe", rpe)
                                                })
                                            }
                                        })
                                    })
                                })
                            })
                        }
                    })
                }
                checkNotNull(jsonObject("""{"model":"$model","provider":"Example","usage":{"cost":0,"is_byok":false},
                    "choices":[{"finish_reason":"stop","message":{}}]}""")).apply {
                    array("choices")!![0].asJsonObject.obj("message")!!.addProperty("content", result.toString())
                }
            }
            else -> error("Unsupported fixture route")
        }
    }
}
