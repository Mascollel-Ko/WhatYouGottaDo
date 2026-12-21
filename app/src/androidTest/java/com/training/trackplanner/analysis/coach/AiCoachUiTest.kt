package com.training.trackplanner.analysis.coach

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.training.trackplanner.R
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class AiCoachUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun consentDisclosesGoogleAiStudioRetentionAndRequiresAnExplicitChoice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var confirmed = 0
        var cancelled = 0
        val opened = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                AiCoachConsentDialog({ confirmed++ }, { cancelled++ }, opened::add)
            }
        }
        compose.onNodeWithText("Gemma 4 31B", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.ai_coach_consent_retention))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.ai_coach_provider_policy)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(AiCoachPrivacyPolicy.PROVIDER_POLICY), opened)
            assertEquals(0, confirmed)
        }
        compose.onNodeWithText(context.getString(R.string.ai_coach_cancel)).performClick()
        compose.runOnIdle {
            assertEquals(1, cancelled)
            assertEquals(0, confirmed)
        }
        compose.onNodeWithText(context.getString(R.string.ai_coach_agree)).performClick()
        compose.runOnIdle { assertEquals(1, confirmed) }
    }

    @Test fun liquidConsentShowsTrainingAndRequiresAdultConfirmation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var agreed = 0
        compose.setContent {
            MaterialTheme {
                AiCoachConsentDialog({ agreed++ }, {}, {}, AiCoachPrivacyPolicy.liquidRoute)
            }
        }
        val agree = compose.onNodeWithText(context.getString(R.string.ai_coach_agree))
        agree.assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.ai_model_training)).performScrollTo().assertIsDisplayed()
        val checkbox = compose.onNodeWithTag("aiWorkoutAdultCheck")
        checkbox.performScrollTo().performClick()
        agree.assertIsNotEnabled()
        compose.onNodeWithTag("aiWorkoutTrainingCheck").performScrollTo().performClick()
        agree.assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, agreed) }
    }

    @Test fun chatGptConsentShowsPlanUsageAndRequiresBothChoices() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val route = AiModelSelection("openai/gpt-test", "openai/gpt-test", "chatgpt/account", "ChatGPT")
        var agreed = 0
        compose.setContent {
            MaterialTheme {
                AiCoachConsentDialog({ agreed++ }, {}, {}, route)
            }
        }
        val agree = compose.onNodeWithText(context.getString(R.string.ai_coach_agree))
        agree.assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.ai_gpt_cost)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.ai_gpt_privacy)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("aiWorkoutAdultCheck").performScrollTo().performClick()
        agree.assertIsNotEnabled()
        compose.onNodeWithTag("aiWorkoutTrainingCheck").performScrollTo().performClick()
        agree.assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, agreed) }
    }

    @Test fun narrowLayoutAnimationStagesAndResult() {
        val state = mutableStateOf(AiCoachState(ready = true, connected = true))
        val english = mutableStateOf(false)
        compose.setContent {
            val activity = LocalContext.current
            val locale = if (english.value) Locale.ENGLISH else Locale.KOREAN
            val configuration = remember(locale) {
                Configuration(activity.resources.configuration).apply {
                    setLocales(LocaleList(locale))
                    fontScale = 1.3f
                }
            }
            val localized = remember(locale) { activity.createConfigurationContext(configuration) }
            val density = LocalDensity.current.density
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides configuration,
                LocalDensity provides Density(density, 1.3f)
            ) {
                MaterialTheme(colorScheme = if (english.value) darkColorScheme() else lightColorScheme()) {
                    Surface(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                                AiCoachCard(
                                    state = state.value, onRequest = {
                                        state.value = state.value.copy(stage = AiCoachStage.CheckingAvailability)
                                    }, onDomain = {}, onDisconnect = {}, onWithdraw = {},
                                    onDelete = {}, onManageKeys = {}, onCancel = {}
                                )
                            }
                        }
                        if (state.value.stage in setOf(AiCoachStage.CheckingAvailability, AiCoachStage.CollectingData,
                                AiCoachStage.RequestingAi, AiCoachStage.PreparingResult)) {
                            AiCoachLoading(state.value.stage) {
                                state.value = state.value.copy(stage = AiCoachStage.Cancelled)
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("aiCoachRequest").performScrollTo().assertIsDisplayed()
        snapshot("coach-ko-card").recycle()
        compose.onNodeWithTag("aiCoachRequest").performClick()
        compose.onNodeWithTag("aiCoachLoading").assertIsDisplayed()
        compose.onNodeWithTag("aiCoachGif").assertIsDisplayed()
        compose.onNodeWithText("무료 AI 모델을 확인 중입니다.").assertIsDisplayed()
        compose.runOnIdle { state.value = state.value.copy(stage = AiCoachStage.CollectingData) }
        compose.onNodeWithText("데이터를 취합 중입니다.").assertIsDisplayed()
        settleWindow()
        val first = snapshot("coach-ko-collecting")
        var different = false
        repeat(5) {
            if (!different) {
                Thread.sleep(175)
                val frame = snapshot("coach-ko-gif-next")
                different = !first.sameAs(frame)
                frame.recycle()
            }
        }
        first.recycle()
        assertTrue("The on-screen loading GIF must display another frame", different)
        compose.runOnIdle {
            state.value = state.value.copy(stage = AiCoachStage.RequestingAi)
            english.value = true
        }
        compose.onNodeWithTag("aiCoachLoading").assertIsDisplayed()
        compose.onNodeWithText("The AI is reviewing your summary.").assertIsDisplayed()
        settleWindow()
        snapshot("coach-en-requesting-dark").recycle()
        compose.runOnIdle { state.value = state.value.copy(stage = AiCoachStage.PreparingResult) }
        compose.onNodeWithText("Preparing the assessment.").assertIsDisplayed()
        compose.onNodeWithTag("aiCoachGif").assertIsDisplayed()
        compose.runOnIdle {
            state.value = state.value.copy(stage = AiCoachStage.Completed, result = AiCoachResult(
                AiCoachAssessment.Paragraph(
                    "Your performance improved across the recorded sessions. Compare effort at the next load."
                ),
                Instant.parse("2026-12-14T14:00:00Z").toEpochMilli(), AiInsightDomain.STRENGTH,
                "2026-12-14", "sample/coach:free", "Sample", AiCoachPrompt.VERSION, "1.2.0",
                "sample-result", AiCoachPrompt.VALIDATION, null
            ))
        }
        compose.onNodeWithTag("aiCoachLoading").assertDoesNotExist()
        compose.onNodeWithTag("aiCoachResult").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("External AI", substring = true, ignoreCase = true).assertExists()
        settleWindow()
        snapshot("coach-en-result-dark").recycle()
        val diagnosis = "동일한 중량과 강도에서 반복수가 늘어 근력 수행이 개선됐고, 확정 기록은 세 번으로 제한적입니다."
        val improvement = "현재 중량과 반복수를 유지하고 여유가 확인되면 한 세트를 추가한 뒤 다음 증량을 결정하세요."
        compose.runOnIdle {
            english.value = false
            state.value = state.value.copy(result = checkNotNull(state.value.result).copy(
                assessment = AiCoachAssessment.Sections(listOf(diagnosis), listOf(improvement))
            ))
        }
        compose.onNodeWithTag("aiCoachDiagnosis").performScrollTo().assertTextEquals("진단").assertIsDisplayed()
        compose.onNodeWithText(diagnosis).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("aiCoachImprovement").performScrollTo().assertTextEquals("개선").assertIsDisplayed()
        compose.onNodeWithText(improvement).performScrollTo().assertIsDisplayed()
        settleWindow()
        snapshot("coach-ko-sections-320dp-130percent").recycle()
    }

    @Test fun displaysAccountUsageWhenKnownAndDoesNotDisableRequestsFromTheSnapshot() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val state = mutableStateOf(AiCoachState(ready = true, connected = true))
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    AiCoachCard(state.value, {}, {}, {}, {}, {}, {}, {})
                }
            }
        }
        compose.onNodeWithTag("aiCoachFreeUsage").assertTextEquals(context.getString(R.string.ai_coach_free_model))
        compose.runOnIdle {
            state.value = state.value.copy(
                freeUsage = AiCoachFreeUsage(50, 50, 0), stage = AiCoachStage.Error, error = AiCoachError.FreeDailyLimit
            )
        }
        compose.onNodeWithTag("aiCoachFreeUsage").assertTextEquals(context.getString(R.string.ai_coach_free_usage, 50, 50, 0))
        compose.onNodeWithText(context.getString(R.string.ai_coach_error_rate_daily)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("aiCoachRequest").performScrollTo().assertIsEnabled()
    }

    @Test fun pickerShowsOnlyThreeCurrentScopes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val state = mutableStateOf(AiCoachState(ready = true, connected = true))
        compose.setContent {
            MaterialTheme {
                AiCoachCard(state.value, {}, { state.value = state.value.copy(scope = it) }, {}, {}, {}, {}, {})
            }
        }
        val overall = context.getString(R.string.ai_coach_overall)
        val badminton = context.getString(R.string.ai_coach_badminton)
        val strength = context.getString(R.string.ai_coach_strength)
        compose.onNodeWithText(context.getString(R.string.ai_coach_scope, overall)).performClick()
        for (label in listOf(overall, badminton, strength)) compose.onNodeWithText(label).assertIsDisplayed()
        for (removed in listOf(R.string.ai_coach_fatigue, R.string.ai_coach_tissue, R.string.ai_coach_plan)) {
            compose.onNodeWithText(context.getString(removed)).assertDoesNotExist()
        }
        compose.onNodeWithText(badminton).performClick()
        compose.onNodeWithText(context.getString(R.string.ai_coach_scope, badminton)).assertIsDisplayed()
    }

    private fun settleWindow() {
        compose.waitForIdle()
        Thread.sleep(450)
    }

    @Test fun deviceKeystoreKeepsTheKeyEncryptedInNoBackupDirectory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.noBackupFilesDir, "ai-coach-instrumentation")
        val cipher = AndroidKeystoreSessionCipher("whatyougottado.ai-coach.instrumentation", "instrumentation")
        val key = "sk-or-v1-synthetic-emulator-only"
        val first = AiCoachLocalStore(dir, cipher)
        try {
            first.connect(key)
            val encrypted = dir.resolve("key").readText()
            assertFalse(encrypted.contains(key))
            assertEquals(key, AiCoachLocalStore(dir, cipher).key())
            assertNull(runCatching {
                AndroidKeystoreSessionCipher("whatyougottado.ai-coach.instrumentation", "wrong-aad").decrypt(encrypted)
            }.getOrNull())
        } finally {
            first.disconnect()
        }
    }

    private fun snapshot(name: String): Bitmap {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        val output = checkNotNull(instrumentation.targetContext.getExternalFilesDir(null)).resolve("$name.png")
        output.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return image
    }
}
