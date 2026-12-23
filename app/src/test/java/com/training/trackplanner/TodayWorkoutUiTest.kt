package com.training.trackplanner

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.training.trackplanner.analysis.coach.AiPlanViewState
import com.training.trackplanner.analysis.fatigue.HomeTodaySummaryState
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.ui.theme.TrainingTrackPlannerTheme
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ko")
class TodayWorkoutUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emptyDayOpensPickerAndPlannedDayHasIndependentStartAndAiButtons() {
        val date = LocalDate.now()
        val entry = WorkoutEntry(1, date.toString(), "barbell_back_squat", "스쿼트", "STRENGTH")
        val sets = (1..3).map { WorkoutSet(entryId = 1, setIndex = it, weightKg = 145.0, reps = 4) }
        val day = mutableStateOf(HomeWorkout(date, emptyList()))
        var add: Boolean? = null
        var requests = 0
        compose.setContent {
            TrainingTrackPlannerTheme {
                Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    TodayWorkoutContent(day.value, date, HomeTodaySummaryState.empty(date), AiPlanViewState(),
                        openRecord = { add = it }, openPlan = { requests++ })
                }
            }
        }
        compose.onNodeWithTag("homeStartToday").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(true, add)
            day.value = HomeWorkout(date, listOf(WorkoutEntryWithSets(entry, sets)))
        }
        compose.onNodeWithText("145 kg × 4회 × 3세트").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("homeStartToday").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(false, add); assertEquals(0, requests) }
        compose.onNodeWithText("AI로 오늘 운동 조정").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, requests)
            day.value = HomeWorkout(date, listOf(WorkoutEntryWithSets(entry, sets.map { it.copy(confirmed = true) })))
        }
        compose.onNodeWithTag("homeAdjustToday").assertDoesNotExist()
        compose.onNodeWithText("오늘 기록 보기").performScrollTo().assertIsDisplayed()
    }
}
