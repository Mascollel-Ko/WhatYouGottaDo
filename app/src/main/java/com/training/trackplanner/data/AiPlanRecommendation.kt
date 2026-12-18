package com.training.trackplanner.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal object AiPlanRecommendation {
    fun preview(data: AiPlanData, answer: AiPlanAnswer, korean: Boolean): AiPlanPreview {
        val model = AiPlanSimulation.build(data, answer)
        if (!data.needsRecommendation || model.weeksWithAdditions() == data.window.weeks) return model
        val fallback = fromHistory(data, answer.requestId, korean) ?: return model
        return if (fallback.weeksWithAdditions() > model.weeksWithAdditions()) fallback else model
    }

    fun fromHistory(data: AiPlanData, requestId: String, korean: Boolean): AiPlanPreview? {
        if (!data.needsRecommendation) return null
        val commands = recentWeekCommands(data)
        if (commands.isEmpty()) return null

        return AiPlanSimulation.build(data, AiPlanAnswer(
            requestId, AiPlanDecision.CHANGE, commands = commands, fromRecentHistory = true,
            assessment = if (korean) "최근에 완료한 운동을 바탕으로 시작 계획을 만들었습니다."
                else "This starter plan is based on recently completed workouts.",
            proposal = if (korean) "같은 요일에 익숙한 운동을 배치했습니다. 중량 운동은 시작 전에 중량을 확인해 주세요."
                else "Familiar exercises are scheduled on the same weekdays. Check starting loads before lifting."
        )).takeIf { it.changes.isNotEmpty() }
    }

    private fun AiPlanPreview.weeksWithAdditions(): Int = changes.mapNotNull { change ->
        if (change.before != null) return@mapNotNull null
        change.after?.entry?.date?.let { ChronoUnit.DAYS.between(data.window.start, LocalDate.parse(it)) / 7 }
    }.distinct().size

    private fun recentWeekCommands(data: AiPlanData): List<AiPlanCommand> {
        val catalog = data.exercises.filter { it.selectable }.associateBy { it.key }
        val last = data.recentActual.maxOfOrNull { LocalDate.parse(it.entry.date) } ?: return emptyList()
        val week = data.recentActual.filter { LocalDate.parse(it.entry.date) >= last.minusDays(6) }
        val templates = week.distinctBy { it.entry.date to it.entry.exerciseStableKey }.mapNotNull { performed ->
            val exercise = catalog[performed.entry.exerciseStableKey] ?: return@mapNotNull null
            val load = if (exercise.load == "NO_NUMERIC_LOAD_DECLARED") ProgramLoadState.NOT_APPLICABLE
                else ProgramLoadState.USER_CALIBRATION_REQUIRED
            val sets = performed.sets.mapNotNull { set ->
                val reps = set.reps.takeIf { exercise.repetitions && it in 1..1000 }
                val seconds = set.seconds.takeIf { exercise.seconds && it in 1..86_400 }
                if (reps == null && seconds == null) null else AiPlanSet(
                    reps, seconds, null, null,
                    (set.restSecondsOverride ?: performed.entry.restSeconds).coerceIn(0, 1800), load
                )
            }.take(2)
            if (sets.isEmpty()) null else Template(LocalDate.parse(performed.entry.date).dayOfWeek, exercise.ref, sets)
        }.take(8) // Four weeks must fit the same 32-command limit as a model answer.

        val occupied = data.rows.map { it.entry.date }.toSet()
        return (0L until data.window.weeks * 7L).flatMap { offset ->
            val date = data.window.start.plusDays(offset)
            if (date.toString() in occupied) emptyList()
            else templates.filter { it.day == date.dayOfWeek }.mapIndexed { index, template ->
                AiPlanCommand("history-$offset-$index", AiPlanType.ADD_EXERCISE, date.toString(),
                    null, template.exerciseRef, null, null, null, template.sets)
            }
        }
    }

    private data class Template(val day: DayOfWeek, val exerciseRef: String, val sets: List<AiPlanSet>)
}
