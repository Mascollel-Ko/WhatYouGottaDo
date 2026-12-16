package com.training.trackplanner.analysis.coach

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.training.trackplanner.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AiModelPickerUiTest {
    @get:Rule val compose = createComposeRule()

    private val route = AiModelSelection("test/long-model-name-for-narrow-model-picker:free", "test/revision",
        "simulation/routing-variant", "Exercise Research Inference Provider")
    private val candidate = AiModelCandidate(route, "Narrow Model Picker · Long Model Display Name",
        262_144, 8192, null, true, null)

    @Test fun selectionScrollTestsAndMissingRouteStayUsableAtLargeFont() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val state = mutableStateOf(AiModelState(listing = AiModelListing(
            listOf(candidate), AiCoachFreeUsage(50, 3, 47), null, 0
        )))
        val open = mutableStateOf(true)
        var refreshed = 0
        val list = compose.onNodeWithTag("aiModelList")
        fun display(id: Int) = context.getString(id)
        fun reveal(id: Int) = list.performScrollToNode(hasText(display(id)))

        compose.setContent {
            MaterialTheme {
                if (open.value) AiModelPickerDialog(state.value, true, { refreshed++ }, {
                    state.value = state.value.copy(selection = it.selection)
                }, { state.value = state.value.copy(running = it) }, { open.value = false })
            }
        }
        compose.onNodeWithTag("aiModelPicker").assertIsDisplayed()
        reveal(R.string.ai_model_refresh)
        compose.onNodeWithText(display(R.string.ai_model_refresh)).performClick()
        compose.runOnIdle { assertEquals(1, refreshed) }
        reveal(R.string.ai_model_select)
        compose.onNodeWithText(display(R.string.ai_model_select)).performClick()
        reveal(R.string.ai_model_full)
        compose.onNodeWithText(display(R.string.ai_model_full)).assertIsDisplayed()
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        checkNotNull(context.getExternalFilesDir(null)).resolve("ai-free-model-picker-320dp.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        image.recycle()
        compose.onNodeWithText(display(R.string.ai_model_full)).performClick()
        compose.onNodeWithText(display(R.string.ai_model_full)).assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(AiModelFixture.Timeline, state.value.running)
            state.value = state.value.copy(running = null, listing = AiModelListing(emptyList(), null, null, 0))
        }
        reveal(R.string.ai_model_missing)
        compose.onNodeWithText(display(R.string.ai_model_missing)).assertIsDisplayed()
        assertEquals(true, instrumentation.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK))
        compose.waitUntil(5_000) { !open.value }
    }
}
