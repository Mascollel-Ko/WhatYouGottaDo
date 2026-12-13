package com.training.trackplanner.analysis.insight

import com.google.gson.JsonObject
import com.training.trackplanner.analysis.badminton.BadmintonPracticeCatalog
import com.training.trackplanner.analysis.features.BodyweightLoadProfileAuthority
import com.training.trackplanner.analysis.features.BodyweightLoadPolicy
import com.training.trackplanner.data.ProgramGoal
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.ProgramPrescriptionSet
import com.training.trackplanner.data.ProgressionResolution
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.data.isAnalysisEligibleCompletedSet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

internal enum class InsightDetail {
    FULL, LESS_DETAIL, CORE, MINIMUM
}

internal class AiInsightSummary(private val request: AiInsightRequest, private val input: AiInsightInput) {
    private data class Recorded(val date: LocalDate, val workout: WorkoutEntryWithSets, val sets: List<WorkoutSet>) {
        val key get() = workout.entry.exerciseStableKey
    }

    private val end = request.endDate
    private val start28 = end.minusDays(27)
    private val baselineEnd = start28.minusDays(1)
    private val baselineStart = baselineEnd.minusDays(364)
    private val dated = input.workouts.mapNotNull { workout ->
        val date = insightDate(workout.entry.date)?.takeIf { it <= end } ?: return@mapNotNull null
        Recorded(date, workout, workout.sets.filter(WorkoutSet::isAnalysisEligibleCompletedSet)
            .sortedBy(WorkoutSet::setIndex))
    }.sortedWith(compareBy<Recorded> { it.date }.thenBy { it.workout.entry.id })
    private val linkedIds = input.links.map { it.entryId }.toSet()
    private val allRecorded = dated.filter { it.sets.isNotEmpty() }
    private val recorded = allRecorded.filter(::relevant)
    private val firstObserved = allRecorded.firstOrNull()?.date
    private val latest = allRecorded.lastOrNull()?.date
    private val byDay = allRecorded.groupBy(Recorded::date)
    private val prescriptionsByEntry = input.prescriptions.groupBy(ProgramPrescriptionSet::entryId)
    private val byExercise = recorded.filter { it.date >= end.minusDays(364) }.groupBy(Recorded::key)
    private val aliases = (recorded + dated.filter { request.includes(AiInsightDomain.PLAN) &&
        it.workout.entry.id in linkedIds }).map(Recorded::key).distinct().sorted().mapIndexed { index, key ->
        key to "exercise-${index + 1}"
    }.toMap()
    private val recordedWeeks = byDay.keys.map { it.monday() }.toSet()
    private val metrics = (insightMetrics(request, input, byDay.mapValues { it.value.size },
        byDay.mapValues { (_, rows) -> rows.sumOf { it.sets.size } }, firstObserved) +
        muscleFrequencyMetrics() + contextMetrics()).toSortedMap()

    private fun muscleFrequencyMetrics(): Map<String, InsightMetric> {
        if (!request.includes(AiInsightDomain.STRENGTH)) return emptyMap()
        val daysByRole = mutableMapOf<Pair<String, String>, MutableSet<LocalDate>>()
        for (row in recorded) {
            val exercise = input.exercises[row.key] ?: continue
            for ((role, muscles) in listOf("PRIMARY" to exercise.primaryMuscles, "SECONDARY" to exercise.secondaryMuscles)) {
                for (muscle in muscles) daysByRole.getOrPut(role to muscle, ::mutableSetOf).add(row.date)
            }
        }
        return daysByRole.map { (key, days) ->
            val (role, muscle) = key
            "muscleDays_${role}_$muscle" to InsightMetric("$muscle $role recorded days",
                "Distinct days with a confirmed exercise mapped to this muscle role", "days",
                "Higher means more days with recorded exposure in this role", "Distinct days per period and role",
                "CanonicalMuscleRoleResolver.lookup", "Primary and secondary days may overlap; zero inferred days are omitted",
                "AI-INSIGHT-DATA-CONTRACT/2.0.0", "PRODUCT_MAPPED_OBSERVATION", days.associateWith { 1.0 }, compact = false)
        }.toMap()
    }
    private val periodColumns = listOf("start", "end", "observableDays", "workoutDays",
        "completedSets", "badmintonMinutes", "complete")

    private val deltaColumns = listOf("absolute", "percent", "quality")
    private val strengthChangeColumns = listOf("days", "n", "quality", "firstDate", "absoluteKg", "percent")

    private val windows = listOf(7, 28, 84, 365).map { days ->
        val start = end.minusDays(days.toLong() - 1)
        val previousEnd = start.minusDays(1)
        val previousStart = previousEnd.minusDays(days.toLong() - 1)
        val current = window(start, end)
        val previous = window(previousStart, previousEnd)
        val comparable = firstObserved?.let { it <= previousStart } == true && request.cutoffDayComplete
        insightObject("days" to days, "current" to periodColumns.map { current.get(it) },
            "previous" to periodColumns.map { previous.get(it) },
            "comparison" to if (!comparable) insightObject("quality" to if (request.cutoffDayComplete)
                "INSUFFICIENT_BASELINE" else "INCOMPLETE_PERIOD")
            else insightObject("quality" to "AVAILABLE",
                "completedSets" to difference(current, previous, "completedSets"),
                "workoutDays" to difference(current, previous, "workoutDays"),
                "badmintonMinutes" to difference(current, previous, "badmintonMinutes")))
    }

    private fun relevant(row: Recorded): Boolean =
        request.includes(AiInsightDomain.TRAINING) || request.includes(AiInsightDomain.FATIGUE) ||
            request.includes(AiInsightDomain.TISSUE) ||
            (request.includes(AiInsightDomain.STRENGTH) && isStrength(row)) ||
            (request.includes(AiInsightDomain.BADMINTON) && row.key in BadmintonPracticeCatalog.stableKeys) ||
            (request.includes(AiInsightDomain.PLAN) && row.workout.entry.id in linkedIds)

    private fun isStrength(row: Recorded): Boolean =
        row.workout.entry.category == "근력운동" || row.workout.entry.category == "기능성운동"

    private fun contextMetrics(): Map<String, InsightMetric> = buildMap {
        fun add(
            id: String, name: String, definition: String, unit: String,
            aggregation: String, limitations: String, values: Map<LocalDate, Double>
        ) {
            put(id, InsightMetric(name, definition, unit, "Higher means a greater recorded value", aggregation,
                "Confirmed WorkoutSet and current ProgramWorkoutLink", limitations, "AI-INSIGHT-DATA-CONTRACT/2.0.0",
                "OBSERVATION", values))
        }
        val strengthDays = allRecorded.filter(::isStrength).groupBy(Recorded::date)
        add("strengthDays", "Days with strength or functional exercise", "Distinct days with eligible confirmed work", "days",
            "Sum of recorded days", "Unknown rest and missing dates are omitted", strengthDays.mapValues { 1.0 })
        add("strengthFirstSetRpe", "Recorded strength first-set RPE", "Mean of valid first-set ratings on a date", "RPE 1–10",
            "Mean of dated means", "Different exercises and prescriptions contribute; missing ratings are omitted",
            strengthDays.mapNotNull { (day, entries) ->
                val ratings = entries.mapNotNull { recordedWork(it, it.sets.first()).rpe }
                ratings.takeIf { it.isNotEmpty() }?.let { day to it.average() }
            }.toMap())
        if (request.includes(AiInsightDomain.PLAN)) {
            val linkedDays = dated.filter { it.workout.entry.id in linkedIds }.groupBy(Recorded::date)
            add("linkedConfirmedSets", "Confirmed sets on currently linked dates", "Count of eligible confirmed sets", "sets",
                "Sum by dated linked entry", "Uses current links; a moved or absent slot is not inferred as missed",
                linkedDays.mapValues { (_, rows) -> rows.sumOf { it.sets.size }.toDouble() })
            add("linkedPlannedSets", "Current planned sets on linked dates", "Count of stored current planned set indices", "sets",
                "Sum by dated linked entry", "Dates without prescription evidence are omitted",
                linkedDays.mapNotNull { (day, rows) ->
                    val prescriptions = rows.map { prescriptionsByEntry[it.workout.entry.id].orEmpty() }
                    prescriptions.takeIf { groups -> groups.all { it.isNotEmpty() } }?.let {
                        day to it.sumOf { group -> group.count { row -> row.plannedSetIndex != null } }.toDouble()
                    }
                }.toMap())
        }
    }

    private fun window(start: LocalDate, finish: LocalDate): JsonObject {
        val rows = allRecorded.filter { it.date in start..finish }
        val days = rows.map(Recorded::date).distinct().size
        val covered = firstObserved?.let { maxOf(start, it) }?.takeIf { it <= finish }
            ?.let { ChronoUnit.DAYS.between(it, finish).toInt() + 1 } ?: 0
        val practice = metrics["badmintonMinutes"]?.observations.orEmpty()
            .filterKeys { it in start..finish }.values.filterNotNull()
        return insightObject("start" to start, "end" to finish, "observableDays" to covered,
            "workoutDays" to days, "complete" to (finish < end || request.cutoffDayComplete),
            "completedSets" to rows.sumOf { it.sets.size },
            "badmintonMinutes" to practice.takeIf { it.isNotEmpty() }?.sum()?.finite())
    }

    private fun difference(current: JsonObject, previous: JsonObject, metric: String): List<Any?> {
        val a = current.get(metric)?.asDouble
        val b = previous.get(metric)?.asDouble
        return if (a == null || b == null) listOf(null, null, "NO_RECORD") else
            listOf((a - b).finite(), b.takeIf { it > 0.0 }?.let { ((a - it) / it * 100.0).finite() },
                if (b > 0.0) "AVAILABLE" else "ZERO_BASELINE")
    }

    private fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private val sumMetrics = setOf("workoutDays", "completedSets", "badmintonMinutes", "badmintonLoad",
        "strengthDays", "linkedConfirmedSets", "linkedPlannedSets")

    private fun weekValue(id: String, metric: InsightMetric, week: LocalDate): Double? {
        if (metric.weekly) return metric.observations[week]
        val values = (0..6).mapNotNull { metric.observations[week.plusDays(it.toLong())] }
        if (values.isEmpty()) return null
        return when {
            id in sumMetrics || id.startsWith("badmintonObjective_") || id.startsWith("muscleDays_") -> values.sum().finite()
            id.endsWith("Estimated1Rm") -> values.last()
            else -> values.average().finite()
        }
    }

    private fun series(ids: List<String>, count: Int, weekly: Boolean): JsonObject {
        val newest = if (weekly) end.monday() else end
        val grain = if (weekly) 7L else 1L
        val actualStarts = (count - 1 downTo 0).map { newest.minusDays(it * grain) }
            .dropWhile { firstObserved == null || it < if (weekly) firstObserved.monday() else firstObserved }
        val finish = newest.plusDays(grain - 1)
        val values = JsonObject()
        if (actualStarts.isNotEmpty()) {
            for (id in ids) {
                val metric = metrics.getValue(id)
                val column = actualStarts.map { if (weekly) weekValue(id, metric, it) else metric.observations[it] }
                if (column.any { it != null }) values.add(id, insightArray(column))
            }
        }
        return insightObject("start" to actualStarts.firstOrNull(), "stepDays" to grain, "count" to actualStarts.size,
            "lastComplete" to (finish == end && request.cutoffDayComplete), "values" to values)
    }

    private fun metricQuality(ids: List<String>): JsonObject {
        val coverage = JsonObject()
        for (id in ids) {
            val keys = metrics.getValue(id).observations.filter { (day, value) -> day <= end && value != null }.keys
            if (keys.isNotEmpty()) {
                coverage.add(id, insightArray(listOf(keys.size, keys.minOrNull(), keys.maxOrNull())))
            }
        }
        return insightObject("coverageColumns" to listOf("observations", "first", "last"), "available" to coverage)
    }

    private fun stats(values: List<Double>): JsonObject {
        val ascending = values.filter(Double::isFinite).sorted()
        if (ascending.isEmpty()) return insightObject("n" to 0, "quality" to "NO_RECORD")
        val middle = ascending.size / 2
        val median = if (ascending.size % 2 == 0) ascending[middle - 1] / 2 + ascending[middle] / 2 else ascending[middle]
        return insightObject("n" to ascending.size, "quality" to "AVAILABLE", "mean" to ascending.average().finite(),
            "median" to median, "min" to ascending.first(), "max" to ascending.last())
    }

    private fun personalBaseline(ids: List<String>): JsonObject = insightObject(
        "start" to baselineStart, "end" to baselineEnd,
        "method" to "Complete Monday weeks with recorded workouts; unobserved values are omitted",
        "metrics" to JsonObject().apply {
            for (id in ids) {
                val metric = metrics.getValue(id)
                val weeks = recordedWeeks.filter { it >= baselineStart && it.plusDays(6) <= baselineEnd }.sorted()
                val values = weeks.mapNotNull { weekValue(id, metric, it) }
                val recentWeek = (if (end.dayOfWeek == DayOfWeek.SUNDAY && request.cutoffDayComplete) end.monday()
                    else end.monday().minusWeeks(1))
                val current = weekValue(id, metric, recentWeek)
                val distribution = stats(values)
                if (values.size >= 4 && current != null) {
                    val rank = (values.count { it < current } + 0.5 * values.count { it == current }) * 100.0 / values.size
                    distribution.addProperty("recentWeekPercentile", java.math.BigDecimal.valueOf(rank)
                        .setScale(2, java.math.RoundingMode.HALF_UP))
                }
                add(id, distribution)
            }
        }
    )

    private fun loadBasis(key: String): String = input.exercises[key]?.loadSemantics?.name
        ?: when (BodyweightLoadProfileAuthority.resolve(key)?.policy) {
            BodyweightLoadPolicy.BODYWEIGHT_MINUS_ASSISTANCE -> "BODYWEIGHT_MINUS_ASSISTANCE"
            BodyweightLoadPolicy.BODYWEIGHT_PLUS_ADDED -> "BODYWEIGHT_PLUS_ADDED_LOAD"
            BodyweightLoadPolicy.BODYWEIGHT_FACTOR_PLUS_ADDED_FACTOR -> "BODYWEIGHT_FRACTION_PLUS_ADDED_LOAD"
            null -> "RECORDED_KG_UNSPECIFIED"
        }

    private data class Work(val reps: Int, val kg: Double?, val secondaryKg: Double?, val seconds: Int?, val rpe: Double?)

    private fun recordedWork(row: Recorded, set: WorkoutSet): Work = Work(
        set.reps, set.weightKg.finite()?.takeIf { set.loadState == ProgramLoadState.REAL_ZERO_LOAD ||
            it > 0.0 || it == 0.0 && loadBasis(row.key).startsWith("BODYWEIGHT_") },
        set.secondaryWeightKg?.finite(), set.seconds.takeIf { it > 0 },
        (set.rpe ?: row.workout.entry.rpe)?.finite()?.takeIf { it in 1.0..10.0 }
    )

    private fun Work.toJson() = insightObject("reps" to reps.takeIf { seconds == null || it > 0 }, "recordedKg" to kg,
        "secondaryKg" to secondaryKg, "seconds" to seconds, "rpe" to rpe)

    private fun selectedExercises(limit: Int): List<Pair<String, List<Recorded>>> {
        val sportGoal = input.goal == "BADMINTON_PERFORMANCE"
        val strengthGoal = input.goal in setOf("STRENGTH_GAIN", "STRENGTH_MAINTENANCE", "HYPERTROPHY_PHYSIQUE")
        val candidates = byExercise.entries.sortedWith(
            compareByDescending<Map.Entry<String, List<Recorded>>> { (_, rows) -> rows.any { it.date >= start28 } }
                .thenByDescending { row ->
                    row.key in BadmintonPracticeCatalog.stableKeys && sportGoal ||
                        input.exercises[row.key]?.canonicalStrengthTarget == true && strengthGoal
                }
                .thenByDescending { input.exercises[it.key]?.canonicalStrengthTarget == true }
                .thenByDescending { (_, rows) -> rows.count { it.date >= start28 } }
                .thenByDescending { (_, rows) -> rows.size }
                .thenBy { it.key }
        )
        val chosen = candidates.take(limit).toMutableList()
        if (limit >= 3 && chosen.none { it.key in BadmintonPracticeCatalog.stableKeys } &&
            (request.includes(AiInsightDomain.BADMINTON) || request.includes(AiInsightDomain.TRAINING))) {
            candidates.firstOrNull { it.key in BadmintonPracticeCatalog.stableKeys && it.value.any { row -> row.date >= start28 } }
                ?.let { chosen[chosen.lastIndex] = it }
        }
        return chosen.map { it.key to it.value }
    }

    private fun exerciseName(key: String) = input.exercises[key]?.approvedName

    private data class FirstSet(val row: Recorded, val work: Work)
    private data class SessionPair(val earlier: FirstSet, val later: FirstSet)

    private fun matchedPair(rows: List<Recorded>): SessionPair? {
        val firstSets = rows.mapNotNull { row ->
            val work = recordedWork(row, row.sets.first())
            if (work.kg == null || work.seconds != null || work.reps <= 0) null else FirstSet(row, work)
        }
        val earlierByLoad = mutableMapOf<Pair<Double?, Double?>, FirstSet>()
        val sameDay = mutableMapOf<Pair<Double?, Double?>, FirstSet>()
        var date: LocalDate? = null
        var match: SessionPair? = null
        for (later in firstSets) {
            if (date != later.row.date) {
                earlierByLoad.putAll(sameDay)
                sameDay.clear()
                date = later.row.date
            }
            val load = later.work.kg to later.work.secondaryKg
            earlierByLoad[load]?.let { match = SessionPair(it, later) }
            sameDay[load] = later
        }
        return match
    }

    private fun hasPlanDifference(row: Recorded): Boolean = prescriptionsByEntry[row.workout.entry.id].orEmpty().any { plan ->
        val actual = row.sets.firstOrNull { it.setIndex == plan.plannedSetIndex }?.let { recordedWork(row, it) }
        actual != null && (plan.plannedReps > 0 && actual.reps != plan.plannedReps ||
            plan.plannedLoadState == ProgramLoadState.EXPLICIT_LOAD && actual.kg != null && actual.kg != plan.plannedKg)
    }

    private fun exerciseEvidence(exerciseLimit: Int, optionalSessions: Int, setsPerSession: Int): JsonObject {
        val selected = selectedExercises(exerciseLimit)
        val exercises = selected.map { (key, rows) ->
            val basis = loadBasis(key)
            val loadComparable = basis in setOf("EXTERNAL_LOAD", "IMPLEMENT_TOTAL_LOAD", "MACHINE_STACK_LOAD")
            val pair = if (loadComparable) matchedPair(rows) else null
            val latest = rows.last()
            val priorContext = rows.lastOrNull { it.date < latest.date }
            val candidates = buildList {
                add(latest to "RECENT_CONFIRMED")
                pair?.let {
                    add(it.later.row to "MATCHED_LOAD_LATER")
                    add(it.earlier.row to "MATCHED_LOAD_EARLIER")
                } ?: priorContext?.let { add(it to "EARLIER_CONTEXT") }
                if (optionalSessions > 0 && request.includes(AiInsightDomain.PLAN)) {
                    rows.lastOrNull(::hasPlanDifference)?.let { add(it to "PLAN_ACTUAL_DIFFERENCE") }
                }
                if (optionalSessions > 0 && loadComparable) {
                    rows.filter { it.date >= start28 }.filter { row ->
                        row.sets.any { it.reps > 0 && recordedWork(row, it).kg != null }
                    }.maxByOrNull { row -> row.sets.maxOf { recordedWork(row, it).kg ?: 0.0 } }
                        ?.let { add(it to "PERIOD_HIGHEST_RECORDED_LOAD") }
                }
                if (optionalSessions > 1) add(rows.first() to "LONGER_TERM_REFERENCE")
            }
            val protected = if (pair != null && pair.later.row != latest) 3 else 2
            val sessions = candidates.groupBy { it.first.workout.entry.id }.values.take(protected + optionalSessions)
                .map { matches ->
                    val row = matches.first().first
                    insightObject("date" to row.date, "reasons" to matches.map { it.second }, "setCount" to row.sets.size,
                        "sets" to row.sets.take(setsPerSession).map {
                            val work = recordedWork(row, it)
                            listOf(work.reps.takeIf { n -> work.seconds == null || n > 0 }, work.kg,
                                work.secondaryKg, work.seconds, work.rpe)
                        })
                }
            val howComparable = when {
                pair != null -> "AVAILABLE"
                !loadComparable -> "LOAD_BASIS_OR_MODE_NOT_COMPARABLE"
                rows.map { it.date }.distinct().size < 2 -> "SINGLE_RECORDED_DAY"
                else -> "NO_MATCHING_FIRST_SET_LOAD"
            }
            val latestRpe = pair?.later?.work?.rpe
            val earlierRpe = pair?.earlier?.work?.rpe
            insightObject("exercise" to aliases.getValue(key), "approvedName" to exerciseName(key), "loadBasis" to basis,
                "recordedSessions28d" to rows.count { it.date >= start28 },
                "recordedDays28d" to rows.filter { it.date >= start28 }.map { it.date }.distinct().size,
                "comparison" to insightObject("quality" to howComparable, "recordedKg" to pair?.later?.work?.kg,
                    "latest" to pair?.later?.row?.date, "earlier" to pair?.earlier?.row?.date,
                    "repsDelta" to pair?.let { it.later.work.reps - it.earlier.work.reps },
                    "sameRepsRpeDelta" to if (pair != null && pair.later.work.reps == pair.earlier.work.reps &&
                        latestRpe != null && earlierRpe != null) latestRpe - earlierRpe else null),
                "sessions" to sessions)
        }
        return insightObject("setColumns" to listOf("reps", "recordedKg", "secondaryKg", "seconds", "rpe"),
            "exercises" to exercises)
    }

    private fun strengthEstimates(seriesLimit: Int): JsonObject? {
        if (!request.includes(AiInsightDomain.STRENGTH) && !request.includes(AiInsightDomain.BADMINTON)) return null
        val model = input.trend.persistentStrengthPerformanceSummary
        val unavailable = linkedMapOf<String, MutableList<String>>()
        val estimates = model?.targets.orEmpty().sortedBy { it.targetKey }.mapNotNull { target ->
            val history = target.history.filter { model.isInsightStrengthCurrent() &&
                it.sourceEvidenceStatus == "AVAILABLE" && it.sessionDate <= end }
            val valid = history.filter { it.posteriorMedianKg?.finite() != null }
            val latest = valid.lastOrNull()
            val measured = history.filter { it.directObservationType == "DIRECT_1RM" &&
                it.directObservedLoadKg?.finite() != null }.maxByOrNull { it.directObservedLoadKg ?: 0.0 }
            val state = when {
                latest != null -> "AVAILABLE"
                model?.lifecycleStatus?.name == "REBUILD_FAILED" || (model?.failedEventCount ?: 0) > 0 -> "CALCULATION_FAILED"
                model.isInsightStrengthCurrent() -> "INSUFFICIENT_DATA"
                else -> "MODEL_UNAVAILABLE"
            }
            if (latest == null && measured == null) {
                unavailable.getOrPut(state, ::mutableListOf).add(target.targetKey)
                return@mapNotNull null
            }
            insightObject("target" to target.targetKey, "loadBasis" to target.loadSemantics.name, "quality" to state,
                "n" to valid.size, "latestDate" to latest?.sessionDate, "medianKg" to latest?.posteriorMedianKg?.finite(),
                "low80Kg" to latest?.posteriorLow80Kg?.finite(), "high80Kg" to latest?.posteriorHigh80Kg?.finite(),
                "modelVersion" to latest?.modelVersion, "curveVersion" to latest?.curveVersion,
                "directMeasuredMaxKg" to measured?.directObservedLoadKg?.finite(), "measuredDate" to measured?.sessionDate,
                "changes" to listOf(28, 84, 365).map { days ->
                    val observations = valid.filter { it.sessionDate >= end.minusDays(days.toLong() - 1) &&
                        it.modelVersion == latest?.modelVersion && it.curveVersion == latest?.curveVersion }
                    val start = observations.firstOrNull()
                    val a = start?.posteriorMedianKg
                    val b = latest?.posteriorMedianKg
                    val comparable = start != null && latest != null && start.sessionDate < latest.sessionDate && a != null && b != null
                    listOf(days, observations.size, if (comparable) "AVAILABLE" else "INSUFFICIENT_BASELINE",
                        start?.sessionDate, if (comparable) checkNotNull(b) - checkNotNull(a) else null,
                        if (comparable && checkNotNull(a) > 0.0) (checkNotNull(b) / a - 1.0) * 100.0 else null)
                },
                "measurements" to if (seriesLimit > 0) valid.takeLast(seriesLimit).map {
                    insightObject("date" to it.sessionDate, "medianKg" to it.posteriorMedianKg?.finite(),
                        "low80Kg" to it.posteriorLow80Kg?.finite(), "high80Kg" to it.posteriorHigh80Kg?.finite())
                } else null)
        }
        return insightObject("lifecycle" to model?.lifecycleStatus?.name, "targets" to estimates,
            "changeColumns" to strengthChangeColumns,
            "unavailableTargets" to JsonObject().apply { unavailable.forEach { (state, targets) -> add(state, insightArray(targets)) } })
    }

    private fun badminton(): JsonObject? {
        if (!request.includes(AiInsightDomain.BADMINTON)) return null
        return insightObject("types28d" to listOf(
            BadmintonPracticeCatalog.BADMINTON_STABLE_KEY to "GENERAL_PRACTICE",
            BadmintonPracticeCatalog.BADMINTON_LESSON_STABLE_KEY to "LESSON"
        ).map { (key, type) ->
            val rows = byExercise[key].orEmpty().filter { it.date >= start28 }
            val sets = rows.flatMap { row -> row.sets.map { recordedWork(row, it) } }
            val times = sets.mapNotNull { it.seconds }
            insightObject("type" to type, "n" to rows.size, "recordedDays" to rows.map { it.date }.distinct().size,
                "minutes" to times.takeIf { it.isNotEmpty() }?.sumOf { it.toLong() }?.div(60.0),
                "setRpe" to stats(sets.mapNotNull { it.rpe }))
        })
    }

    private fun tissue(limit: Int): JsonObject? {
        if (!request.includes(AiInsightDomain.TISSUE)) return null
        val rows = input.tissue?.loadUnits.orEmpty().filter { it.relevantForProvenance && it.symptomOverride.name == "NONE" }
            .sortedWith(compareByDescending<com.training.trackplanner.analysis.tissue.TissueDimensionState> {
                it.relativeBandPosition ?: Double.NEGATIVE_INFINITY
            }.thenBy { it.loadUnitCode }).take(limit)
        return insightObject("quality" to if (rows.isNotEmpty()) "AVAILABLE" else "MODEL_UNAVAILABLE",
            "referenceTime" to request.referenceTime.toString(),
            "interpretation" to "Residual bounds are modeled exposure for the same tissue unit. Relative band is a rank position, not a percentile, injury risk or recovery time.",
            "items" to rows.map { row -> insightObject("unit" to row.loadUnitCode,
                "residualLower" to row.rawResidual.lower.finite(), "residualUpper" to row.rawResidual.upper.finite(),
                "relativeBandPosition" to row.relativeBandPosition?.finite(), "baseline" to row.baselineProvenance.name,
                "historicalResidual" to stats(row.recentResidualHistory),
                "exerciseExamples" to row.contributors.mapNotNull { exerciseName(it.exerciseStableKey) }.distinct().take(2)) })
    }

    private fun plan(detailLimit: Int): JsonObject? {
        if (!request.includes(AiInsightDomain.PLAN)) return null
        val recent = dated.filter { it.date >= start28 && it.workout.entry.id in linkedIds }
        val byId = recent.associateBy { it.workout.entry.id }
        val original = input.prescriptions.filter { it.entryId in byId && it.originalExists }
        val current = input.prescriptions.filter { it.entryId in byId && it.plannedSetIndex != null }
        val proposals = input.suggestions.filter { it.targetEntryId in byId &&
            it.resolvedAt?.let { time -> time <= request.referenceTime.toEpochMilli() } == true }
        val applications = input.links.filter { it.entryId in byId }
        val programKeys = applications.map { it.sourceProgramStableKey }.toSet()
        // Current templates cannot stand in for a historical prescription.
        val goals = input.programs.filter { it.stableKey in programKeys && it.updatedAt <= request.referenceTime.toEpochMilli() }
            .mapNotNull { p -> ProgramGoal.entries.firstOrNull { it.name == p.goal }?.name }.distinct().sorted()
        return insightObject("basis" to "Current linked entry dates; deleted and displaced slots are not counted as missed",
            "quality" to if (current.isEmpty()) "INSUFFICIENT_BASELINE" else "AVAILABLE",
            "appliedProgramCount" to applications.map { it.applicationId }.distinct().size,
            "templateGoals" to goals, "currentlyLinkedWorkoutDays" to recent.map { it.date }.distinct().size,
            "linkedConfirmedWorkoutDays" to recent.filter { it.sets.isNotEmpty() }.map { it.date }.distinct().size,
            "linkedConfirmedSets" to recent.sumOf { it.sets.size },
            "knownOriginalSets" to original.size, "currentPlannedSets" to current.size,
            "originalPrescriptionMissingEntries" to (recent.size - original.map { it.entryId }.toSet().size),
            "acceptedProgressionCount" to proposals.count { it.resolution == ProgressionResolution.ACCEPTED },
            "manualOverrides" to proposals.count { it.resolution == ProgressionResolution.MANUAL_OVERRIDE },
            "changedTargetSets" to current.count { it.originalExists && (it.plannedKg != it.originalKg ||
                it.plannedReps != it.originalReps || it.plannedTargetRpeMin != it.originalTargetRpeMin) },
            "examples" to current.sortedWith(compareByDescending<com.training.trackplanner.data.ProgramPrescriptionSet> {
                byId.getValue(it.entryId).date
            }.thenBy { it.entryId }.thenBy { it.setIndex }).take(detailLimit).map { planned ->
                val row = byId.getValue(planned.entryId)
                val done = row.sets.firstOrNull { it.setIndex == planned.plannedSetIndex }
                insightObject("date" to row.date, "exercise" to aliases.getValue(row.key),
                    "approvedName" to exerciseName(row.key), "loadBasis" to loadBasis(row.key),
                    "targetReps" to planned.plannedReps.takeIf { it > 0 },
                    "targetKg" to planned.plannedKg.finite()?.takeIf { planned.plannedLoadState == ProgramLoadState.EXPLICIT_LOAD ||
                        planned.plannedLoadState == ProgramLoadState.REAL_ZERO_LOAD },
                    "targetMinimumRpe" to planned.plannedTargetRpeMin?.finite(),
                    "actual" to done?.let { recordedWork(row, it).toJson() })
            })
    }

    fun fingerprint(): String = insightSha256(buildString {
        append("ai-insight-source-v2").append('|').append(end).append('|').append(request.domains.sorted()).append('|')
        append(input.goal).append('|').append(firstObserved).append('|').append(latest).append('|').append(request.cutoffDayComplete)
        allRecorded.forEach { row ->
            appendLine()
            append(row.date).append('|').append(row.key).append('|').append(row.workout.entry.category).append('|').append(loadBasis(row.key))
            row.sets.forEach { set -> append('|').append(recordedWork(row, set)) }
        }
        for ((id, metric) in metrics) appendLine(id + "=" + metric.observations.toSortedMap())
        if (request.includes(AiInsightDomain.STRENGTH)) appendLine(strengthEstimates(0)?.toString())
        if (request.includes(AiInsightDomain.TISSUE)) appendLine(tissue(Int.MAX_VALUE)?.apply { remove("referenceTime") }?.toString())
        if (request.includes(AiInsightDomain.PLAN)) appendLine(plan(Int.MAX_VALUE)?.toString())
    })

    private fun optionalSeriesKind(id: String): String = when {
        id.startsWith("muscleDays_") -> "muscleRoleDays"
        id.startsWith("MUSCLE_") && (id.endsWith("_3D") || id.endsWith("_7D")) -> "rollingMuscleStimulus"
        id.startsWith("MUSCLE_") -> "muscleStimulus"
        id.startsWith("CORE_") -> "coreStimulus"
        id.startsWith("STRENGTH_") -> "strengthIndices"
        id.startsWith("badmintonObjective_") -> "badmintonObjectives"
        id.startsWith("SMASH_") -> "smashMeasurements"
        else -> "other"
    }

    fun project(level: AiInsightLevel, detail: InsightDetail): JsonObject {
        val includeOptional = detail <= InsightDetail.LESS_DETAIL
        val full = detail == InsightDetail.FULL
        val recentWeekStart = end.monday().minusWeeks(level.weeks.toLong() - 1)
        val observed = metrics.filterValues { metric -> metric.observations.any { (date, value) ->
            value != null && date >= recentWeekStart && date <= end
        } }
        val selected = observed.filter { (id, metric) ->
            when {
                !includeOptional -> metric.compact
                level == AiInsightLevel.COMPACT -> metric.compact || full &&
                    (id.endsWith("_LOAD_DAILY") || id.startsWith("badmintonObjective_"))
                level == AiInsightLevel.STANDARD -> !id.endsWith("_3D") && !id.endsWith("_7D")
                else -> true
            }
        }
        val ids = selected.keys.toList()
        val weeks = if (detail == InsightDetail.MINIMUM) minOf(level.weeks, 8) else level.weeks
        val weekly = series(ids, weeks, weekly = true)
        val dailyIds = ids.filter { !metrics.getValue(it).weekly && (it in sumMetrics || it.startsWith("ofi")) }
        val optionalSessions = when {
            full -> level.sessionsPerExercise - 2
            includeOptional -> 1
            else -> 0
        }
        val evidence = exerciseEvidence(
            if (detail == InsightDetail.MINIMUM) minOf(level.exercises, 3) else level.exercises,
            optionalSessions, if (includeOptional) level.setsPerSession else minOf(level.setsPerSession, 4)
        )
        val omissions = insightObject(
            "optionalSeriesByKind" to JsonObject().apply {
                (observed.keys - selected.keys).groupingBy(::optionalSeriesKind).eachCount().toSortedMap()
                    .forEach { (kind, count) -> addProperty(kind, count) }
            },
            "olderWeeks" to (level.weeks - weeks),
            "eligibleExercises" to byExercise.size,
            "representedExercises" to evidence.getAsJsonArray("exercises").size(),
            "datedStrengthIntervalsIncluded" to (level != AiInsightLevel.COMPACT && full),
            "datedTissueTrend" to "UNAVAILABLE_FROM_PRODUCTION",
            "detail" to detail.name
        )
        val ofiSummary = JsonObject().apply {
            ids.filter { it.startsWith("ofi") }.forEach { id ->
                val values = metrics.getValue(id).observations.filterKeys { it in start28..end }.values.filterNotNull()
                if (values.isNotEmpty()) add(id, stats(values))
            }
        }
        val badmintonPresent = observed.containsKey("badmintonMinutes") || observed.keys.any { it.startsWith("badmintonObjective_") }
        val planPresent = dated.any { it.date >= start28 && it.workout.entry.id in linkedIds }
        val tissueData = tissue(if (!includeOptional) 1 else if (level == AiInsightLevel.COMPACT) 3 else 8)
        val availability = insightObject(
            "badminton" to if (badmintonPresent) "AVAILABLE" else "NO_RECORD",
            "fatigue" to if (!request.includes(AiInsightDomain.FATIGUE)) "NOT_REQUESTED"
                else if (ofiSummary.size() == 0) "NO_RECORD" else "AVAILABLE",
            "tissue" to (tissueData?.get("quality")?.asString ?: "NOT_REQUESTED"),
            "plan" to if (!request.includes(AiInsightDomain.PLAN)) "NOT_REQUESTED"
                else if (planPresent) "AVAILABLE" else "NO_RECORD"
        )
        return insightObject(
            "schemaVersion" to AiInsightSnapshot.SCHEMA_VERSION, "summaryEngineVersion" to AiInsightSnapshot.ENGINE_VERSION,
            "metricDefinitionVersion" to AiInsightSnapshot.METRIC_VERSION, "cutoff" to end,
            "level" to level.name, "scope" to request.domains.sorted().map { it.name }, "privacyPolicy" to "EXTERNAL_DEFAULT_V1",
            "context" to insightObject("firstWorkoutDate" to firstObserved, "lastWorkoutDate" to latest,
                "declaredPrimaryGoal" to input.goal, "currentCutoffDayComplete" to request.cutoffDayComplete,
                "coverageMeaning" to "Coverage starts at first confirmed record. Blank dates may be rest or missing.",
                "seriesMeaning" to "Start plus stepDays per slot. Null means missing value. The last slot may be partial."),
            "periods" to insightObject("columns" to periodColumns, "deltaColumns" to deltaColumns, "windows" to windows),
            "metricDictionary" to insightMetricDictionary(selected.toList()),
            "metricQuality" to metricQuality(ids),
            "weekly" to weekly,
            "daily" to if (level.dailyDays > 0 && full && dailyIds.isNotEmpty()) series(dailyIds, level.dailyDays, weekly = false) else null,
            "personalBaseline" to personalBaseline(ids.filter { it in sumMetrics || it == "ofi" ||
                includeOptional && it.endsWith("_LOAD_DAILY") }),
            "evidence" to evidence,
            "availability" to availability,
            "strengthEstimates" to strengthEstimates(if (level != AiInsightLevel.COMPACT && full) level.weeks else 0),
            "badminton" to if (badmintonPresent) badminton() else null,
            "ofi28d" to ofiSummary.takeUnless { it.size() == 0 },
            "tissue" to tissueData?.takeIf { it.getAsJsonArray("items").size() > 0 },
            "plan" to if (planPresent) plan(if (full) level.exercises else 0) else null,
            "omissions" to omissions
        )
    }
}
