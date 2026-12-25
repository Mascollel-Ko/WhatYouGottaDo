package com.training.trackplanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.TrainingProgram
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.ui.theme.TrainingTrackPlannerTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko")
class UiRefreshTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compactHeaderRetainsHelpAndSummary() {
        compose.setContent {
            TrainingTrackPlannerTheme(darkTheme = true) {
                ScreenHeader("기록", "설명 본문", compact = true, summary = "3 / 8")
            }
        }
        compose.onNodeWithText("3 / 8").assertIsDisplayed()
        compose.onNodeWithText("설명 본문").assertDoesNotExist()
        compose.onNodeWithTag("screenHelp").performClick()
        compose.onNodeWithText("설명 본문").assertIsDisplayed()
        compose.onNodeWithTag("screenHelp").performClick()
        compose.onNodeWithText("설명 본문").assertDoesNotExist()
    }

    @Test fun compactDateKeepsAllActionsIndependent() {
        val calls = mutableListOf<String>()
        compose.setContent {
            TrainingTrackPlannerTheme {
                Box(Modifier.width(300.dp)) {
                    RecordDateSwitcher(LocalDate.of(2026, 12, 25),
                        { calls.add("prev") }, { calls.add("next") }, { calls.add("calendar") })
                }
            }
        }
        compose.onNodeWithContentDescription("이전날").performClick()
        compose.onNodeWithTag("recordOpenCalendar").performClick()
        compose.onNodeWithContentDescription("다음날").performClick()
        compose.runOnIdle { assertEquals(listOf("prev", "calendar", "next"), calls) }
    }

    @Test fun managementMenuDoesNotApplyOrDeleteWhenEditing() {
        val calls = mutableListOf<String>()
        compose.setContent {
            TrainingTrackPlannerTheme {
                ProgramCard(TrainingProgram(id = 5L, stableKey = "user_test", name = "연습", durationDays = 28),
                    onClick = { calls.add("open") }, onApply = { calls.add("apply") },
                    onEdit = { calls.add("edit") }, onDelete = { calls.add("delete") })
            }
        }
        compose.onNodeWithText("삭제").assertDoesNotExist()
        compose.onNodeWithTag("programActions-5").performClick()
        compose.onNodeWithText("수정").performClick()
        compose.runOnIdle { assertEquals(listOf("edit"), calls) }
    }

    @Test fun confirmationIsReachableWithLargeTextAtNarrowWidth() {
        val entry = WorkoutEntry(1, "2026-12-25", "test", "스쿼트", "근력운동")
        val set = WorkoutSet(id = 1, entryId = 1, setIndex = 1, reps = 4, weightKg = 145.0)
        var confirmed = false
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                TrainingTrackPlannerTheme(darkTheme = true) {
                    Box(Modifier.width(258.dp)) {
                        WorkoutSetRow(entry, set, listOf(set), true, false, false,
                            onUpdateSet = { confirmed = it.values.confirmed }, onDeleteSet = {},
                            timerState = RestTimerState.Idle, onStopRestTimer = {},
                            onPositiveWeightEdit = { _, _ -> }, onStartRestTimer = { _, _ -> })
                    }
                }
            }
        }
        compose.onNode(isToggleable()).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(true, confirmed) }
    }
}
