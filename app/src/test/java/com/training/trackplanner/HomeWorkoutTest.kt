package com.training.trackplanner

import com.training.trackplanner.data.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HomeWorkoutTest {
    private val date = LocalDate.of(2026, 12, 23)
    private val entry = WorkoutEntry(1, date.toString(), "squat", "스쿼트", "STRENGTH")
    private val first = WorkoutSet(entryId = 1, setIndex = 1, reps = 4, weightKg = 145.0)
    private val second = first.copy(setIndex = 2)

    @Test fun stateTracksTodaysSetsAndProtectsAStartedExercise() {
        val ready = WorkoutEntryWithSets(entry, listOf(first, second))
        val tomorrow = ready.copy(entry = entry.copy(date = date.plusDays(1).toString()))
        assertEquals(HomeWorkoutStage.Empty, HomeWorkout(date, listOf(tomorrow)).stage)
        val day = HomeWorkout(date, listOf(tomorrow, ready))
        assertEquals(HomeWorkoutStage.Ready, day.stage)
        assertEquals(2, day.total)
        assertTrue(day.canAdjust)
        val started = ready.copy(sets = listOf(first.copy(confirmed = true), second))
        val active = HomeWorkout(date, listOf(started))
        assertEquals(HomeWorkoutStage.Active, active.stage)
        assertFalse(active.canAdjust)
        assertTrue(HomeWorkout(date, listOf(started, ready.copy(entry = entry.copy(id = 2)))).canAdjust)
        val done = HomeWorkout(date, listOf(ready.copy(sets = ready.sets.map { it.copy(confirmed = true) })))
        assertEquals(HomeWorkoutStage.Complete, done.stage)
        assertFalse(done.canAdjust)
    }

    @Test fun setSummaryPreservesDifferentLoadsTimesAndCalibration() {
        assertEquals("145 kg × 4회 × 2세트", homeSetSummary(listOf(first, second), true))
        val mixed = homeSetSummary(listOf(second.copy(weightKg = 137.5), first), true)
        assertTrue(mixed.startsWith("1. 145 kg"))
        assertTrue(mixed.contains("2. 137.5 kg"))
        assertEquals("145 kg + 16 kg × 4회", homeSetSummary(listOf(first.copy(secondaryWeightKg = 16.0)), true))
        assertEquals("90분", homeSetSummary(listOf(first.copy(seconds = 5400, reps = 0,
            loadState = ProgramLoadState.NOT_APPLICABLE)), true))
        assertEquals("Set load × 4 reps", homeSetSummary(listOf(first.copy(
            loadState = ProgramLoadState.USER_CALIBRATION_REQUIRED)), false))
    }
}
