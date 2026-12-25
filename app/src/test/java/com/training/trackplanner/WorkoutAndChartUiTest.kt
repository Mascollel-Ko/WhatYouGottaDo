package com.training.trackplanner

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.training.trackplanner.analysis.trends.ChartSeries
import com.training.trackplanner.analysis.trends.ChartSpec
import com.training.trackplanner.analysis.trends.ChartTimeGranularity
import com.training.trackplanner.analysis.trends.ChartType
import com.training.trackplanner.analysis.trends.TrendDataPoint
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
@Config(sdk = [34], qualifiers = "ko-w360dp-h800dp")
class WorkoutAndChartUiTest {
    @get:Rule val compose = createComposeRule()

    private val squat = WorkoutEntry(9, "2026-12-24", "barbell_back_squat", "스쿼트", "STRENGTH")
    private val first = WorkoutSet(id = 21, entryId = 9, setIndex = 1, reps = 4, weightKg = 145.0, confirmed = true)
    private val second = first.copy(id = 22, setIndex = 2, confirmed = false)

    @Test fun nextUsesExerciseDisplayOrderAndLowestPendingSetIndex() {
        val previous = WorkoutEntryWithSets(squat, listOf(first, second))
        val moved = WorkoutEntryWithSets(squat.copy(id = 12), listOf(
            second.copy(id = 42, entryId = 12, setIndex = 3),
            first.copy(id = 40, entryId = 12),
            second.copy(id = 41, entryId = 12)
        ))
        val day = recordDayProgress(listOf(moved, previous))
        assertEquals(5, day.total)
        assertEquals(2, day.confirmed)
        assertEquals(41L, requireNotNull(day.next?.set).id)
        assertEquals(22L, requireNotNull(recordDayProgress(listOf(previous, moved)).next?.set).id)
    }

    @Test fun emptyEntryCanBeOpenedAndCompletedDayDoesNotJump() {
        val empty = recordDayProgress(listOf(WorkoutEntryWithSets(squat, emptyList())))
        assertEquals(squat, empty.next?.entry)
        assertNull(empty.next?.set)
        val state = mutableStateOf(empty)
        var jumps = 0
        compose.setContent {
            TrainingTrackPlannerTheme { RecordDayProgressCard(state.value) { jumps++ } }
        }
        compose.onNodeWithTag("log-progress").performClick()
        compose.runOnIdle {
            assertEquals(1, jumps)
            state.value = recordDayProgress(listOf(WorkoutEntryWithSets(squat, listOf(first))))
        }
        compose.onNodeWithTag("log-progress").assertHasNoClickAction()
        compose.onNodeWithText("모든 세트를 완료했어요").assertIsDisplayed()
    }

    @Test fun tapSelectsActualDayAndDismissClearsIt() {
        val dates = (0L..2L).map { LocalDate.of(2026, 12, 22).plusDays(it) }
        val spec = ChartSpec(
            ChartType.LINE, "근력",
            lineSeries = listOf(ChartSeries("스쿼트", dates.mapIndexed { i, date -> TrendDataPoint(date, 144.0 + i) })),
            xDomain = dates, timeGranularity = ChartTimeGranularity.DAILY, valueUnit = "kg"
        )
        compose.setContent {
            TrainingTrackPlannerTheme { AnalysisTrendChart(spec, Modifier.height(160.dp)) }
        }
        compose.onNodeWithTag("analysis-cartesian-chart", useUnmergedTree = true).performTouchInput { click() }
        compose.onNodeWithText("스쿼트 145 kg").assertIsDisplayed()
        compose.onNodeWithTag("chart-dismiss", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("chart-value-inspection", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun selectionUsesZoomedDomainAndAxisReflectsZoom() {
        val dates = (0L..4L).map { LocalDate.of(2026, 12, 20).plusDays(it) }
        val spec = ChartSpec(
            ChartType.LINE, "근력",
            lineSeries = listOf(ChartSeries("스쿼트", dates.mapIndexed { i, date -> TrendDataPoint(date, 144.0 + i) }))
        )
        val zoom = PlotChartViewport(2.0, 4.0, 145.0, 148.0)
        val hit = requireNotNull(inspectLineChart(spec, dates, zoom, 0.55))
        assertEquals(3.0, hit.plotX, 0.0)
        assertEquals(147.0, hit.values.single().value, 0.0)
        assertEquals("147.25", plotTickLabel(zoom.yAtFraction(0.25), zoom.ySpan))
    }
}
