package com.training.trackplanner

import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.RecordEntryOrdering
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.data.aiPlanProtected
import java.math.BigDecimal
import java.time.LocalDate

internal enum class HomeWorkoutStage { Empty, Ready, Active, Complete }

internal class HomeWorkout(date: LocalDate, entries: List<WorkoutEntryWithSets>) {
    val rows = RecordEntryOrdering.ordered(entries.filter { it.entry.date == date.toString() })
    val total = rows.sumOf { it.sets.size }
    val confirmed = rows.sumOf { row -> row.sets.count { it.confirmed } }
    val stage = when {
        rows.isEmpty() -> HomeWorkoutStage.Empty
        total > 0 && confirmed == total && rows.all { it.sets.isNotEmpty() } -> HomeWorkoutStage.Complete
        confirmed > 0 -> HomeWorkoutStage.Active
        else -> HomeWorkoutStage.Ready
    }
    val canAdjust = rows.isEmpty() || rows.any { it.sets.isNotEmpty() && !it.entry.aiPlanProtected(it.sets) }
}

// Keep non-uniform prescriptions in order, including both independent loads.
internal fun homeSetSummary(sets: List<WorkoutSet>, korean: Boolean): String {
    if (sets.isEmpty()) return if (korean) "세트 미입력" else "No sets entered"
    fun kg(value: Double) = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString() + " kg"
    fun count(n: Int) = if (korean) "${n}세트" else if (n == 1) "1 set" else "$n sets"
    val values = sets.sortedBy { it.setIndex }.map { set ->
        val weight = when (set.loadState) {
            ProgramLoadState.USER_CALIBRATION_REQUIRED -> if (korean) "중량 설정" else "Set load"
            ProgramLoadState.NOT_APPLICABLE -> null
            else -> set.weightKg.takeIf { it > 0 || set.loadState == ProgramLoadState.REAL_ZERO_LOAD }?.let(::kg)
        }
        val load = listOfNotNull(weight, set.secondaryWeightKg?.let(::kg)).joinToString(" + ").ifEmpty { null }
        val reps = set.reps.takeIf { it > 0 }?.let { if (korean) "${it}회" else "$it reps" }
        val time = set.seconds.takeIf { it > 0 }?.let {
            val minutes = it / 60
            val seconds = it % 60
            listOfNotNull(
                if (minutes == 0) null else if (korean) "${minutes}분" else "$minutes min",
                if (seconds == 0) null else if (korean) "${seconds}초" else "$seconds s"
            ).joinToString(" ")
        }
        listOfNotNull(load, reps, time).joinToString(" × ")
    }
    if (values.distinct().size == 1) {
        val value = values.first()
        return when {
            value.isEmpty() -> count(sets.size)
            sets.size == 1 -> value
            else -> value + " × " + count(sets.size)
        }
    }
    return values.mapIndexed { index, value -> "${index + 1}. " + value.ifEmpty { "—" } }.joinToString("  ·  ")
}
