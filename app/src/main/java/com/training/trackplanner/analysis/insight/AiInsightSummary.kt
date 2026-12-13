package com.training.trackplanner.analysis.insight

import com.google.gson.JsonObject
import com.training.trackplanner.analysis.badminton.BadmintonPracticeCatalog
import com.training.trackplanner.analysis.features.BodyweightLoadProfileAuthority
import com.training.trackplanner.analysis.features.BodyweightLoadPolicy
import com.training.trackplanner.data.ProgramGoal
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.ProgressionResolution
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.data.isAnalysisEligibleCompletedSet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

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
    private val byDay = recorded.groupBy(Recorded::date)
    private val byExercise = recorded.filter { it.date >= end.minusDays(364) }.groupBy(Recorded::key)
    private val aliases = (recorded + dated.filter { request.includes(AiInsightDomain.PLAN) &&
        it.workout.entry.id in linkedIds }).map(Recorded::key).distinct().sorted().mapIndexed { index, key ->
        key to "exercise-${index + 1}"
    }.toMap()
    private val recordedWeeks = byDay.keys.map { it.monday() }.toSet()
    private val metrics = (insightMetrics(request, input, byDay.mapValues { it.value.size },
        byDay.mapValues { (_, rows) -> rows.sumOf { it.sets.size } }, firstObserved) + muscleFrequencyMetrics()).toSortedMap()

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
                "AI-INSIGHT-DATA-CONTRACT/1.0.0", "PRODUCT_MAPPED_OBSERVATION", days.associateWith { 1.0 }, compact = false)
        }.toMap()
    }
    private val windows = listOf(7, 28, 84, 365).map { days ->
        val start = end.minusDays(days.toLong() - 1)
        val previousEnd = start.minusDays(1)
        val previousStart = previousEnd.minusDays(days.toLong() - 1)
        val current = window(start, end)
        val previous = window(previousStart, previousEnd)
        val comparable = firstObserved?.let { it <= previousStart } == true && request.cutoffDayComplete
        insightObject("days" to days, "current" to current, "previous" to previous,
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
            (request.includes(AiInsightDomain.STRENGTH) && row.workout.entry.category in setOf("근력운동", "기능성운동")) ||
            (request.includes(AiInsightDomain.BADMINTON) && row.key in BadmintonPracticeCatalog.stableKeys) ||
            (request.includes(AiInsightDomain.PLAN) && row.workout.entry.id in linkedIds)

    private fun window(start: LocalDate, finish: LocalDate): JsonObject {
        val rows = recorded.filter { it.date in start..finish }
        val days = rows.map(Recorded::date).distinct().size
        val covered = firstObserved?.let { maxOf(start, it) }?.takeIf { it <= finish }
            ?.let { ChronoUnit.DAYS.between(it, finish).toInt() + 1 } ?: 0
        val practice = metrics["badmintonMinutes"]?.observations.orEmpty()
            .filterKeys { it in start..finish }.values.filterNotNull()
        return insightObject("start" to start, "end" to finish, "observableDays" to covered,
            "workoutDays" to days, "unrecordedOrRestDays" to (covered - days).coerceAtLeast(0),
            "outsideObservedHistoryDays" to (ChronoUnit.DAYS.between(start, finish).toInt() + 1 - covered),
            "complete" to (finish < end || request.cutoffDayComplete),
            "quality" to if (days > 0) "AVAILABLE" else "NO_RECORD",
            "completedSets" to rows.sumOf { it.sets.size },
            "badmintonMinutes" to practice.takeIf { it.isNotEmpty() }?.sum()?.finite())
    }

    private fun difference(current: JsonObject, previous: JsonObject, metric: String): JsonObject {
        val a = current.get(metric)?.asDouble
        val b = previous.get(metric)?.asDouble
        return if (a == null || b == null) insightObject("quality" to "NO_RECORD") else
            insightObject("absolute" to (a - b).finite(),
                "percent" to b.takeIf { it > 0.0 }?.let { ((a - it) / it * 100.0).finite() },
                "quality" to if (b > 0.0) "AVAILABLE" else "ZERO_BASELINE")
    }

    private fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private val sumMetrics = setOf("workoutDays", "completedSets", "badmintonMinutes", "badmintonLoad")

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
        return insightObject("columns" to ids, "rows" to (count - 1 downTo 0).map { offset ->
            val start = newest.minusDays(offset * grain)
            val finish = start.plusDays(grain - 1)
            insightObject("start" to start, "end" to minOf(finish, end),
                "complete" to (finish < end || finish == end && request.cutoffDayComplete),
                "values" to ids.map { id -> metrics.getValue(id).let { if (weekly) weekValue(id, it, start) else it.observations[start] } })
        })
    }

    private fun quality(id: String, metric: InsightMetric): JsonObject {
        val provided = metric.observations.filter { (day, value) -> day <= end && value != null }
        val model = input.trend.persistentStrengthPerformanceSummary
        val status = when {
            provided.isNotEmpty() -> "AVAILABLE"
            id.endsWith("Estimated1Rm") && (model?.lifecycleStatus?.name == "REBUILD_FAILED" || (model?.failedEventCount ?: 0) > 0) -> "CALCULATION_FAILED"
            id.endsWith("Estimated1Rm") && !model.isInsightStrengthCurrent() -> "MODEL_UNAVAILABLE"
            id.endsWith("Estimated1Rm") && byDay.isNotEmpty() -> "INSUFFICIENT_DATA"
            else -> "NO_RECORD"
        }
        return insightObject("quality" to status, "observations" to provided.size,
            "firstObservation" to provided.keys.minOrNull(), "lastObservation" to provided.keys.maxOrNull())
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

    private fun selectedExercises(limit: Int): List<Pair<String, List<Recorded>>> =
        byExercise.entries.filter { (_, rows) -> rows.any { it.date >= start28 } }
            .sortedWith(compareByDescending<Map.Entry<String, List<Recorded>>> { entry ->
                entry.value.count { it.date >= start28 }
            }.thenBy { it.key }).take(limit).map { it.key to it.value }

    private fun exerciseName(key: String) = input.exercises[key]?.approvedName

    private fun exerciseEvidence(level: AiInsightLevel, limit: Int, sessionLimit: Int): JsonObject {
        val selected = selectedExercises(limit)
        val sessions = selected.flatMap { (key, rows) ->
            val recent = rows.filter { it.date >= start28 }.last()
            val canRank = loadBasis(key) in setOf("EXTERNAL_LOAD", "IMPLEMENT_TOTAL_LOAD", "MACHINE_STACK_LOAD")
            val prior = rows.filter { it.date < recent.date }.lastOrNull { predecessor ->
                val a = recent.sets.map { recordedWork(recent, it) }
                val b = predecessor.sets.map { recordedWork(predecessor, it) }
                a.isNotEmpty() && a.all { it.kg != null && it.seconds == null } &&
                    a.map { Triple(it.kg, it.secondaryKg, it.reps) } == b.map { Triple(it.kg, it.secondaryKg, it.reps) }
            }
            val heaviest = if (canRank) rows.filter { it.date >= start28 }.maxByOrNull { row ->
                row.sets.filter { it.reps > 0 }.maxOfOrNull { it.weightKg.finite() ?: 0.0 } ?: 0.0
            } else null
            listOfNotNull(recent to "RECENT_CONFIRMED", prior?.let { it to "MATCHED_PRESCRIPTION" },
                heaviest?.let { it to "PERIOD_HIGHEST_RECORDED_LOAD" })
        }.groupBy { it.first.workout.entry.id }.values
            .sortedBy { matches -> matches.none { it.second == "RECENT_CONFIRMED" } }
            .take(sessionLimit).map { matches ->
            val row = matches.first().first
            insightObject("exercise" to aliases.getValue(row.key), "date" to row.date,
                "selectionReasons" to matches.map { it.second }.distinct(), "setCount" to row.sets.size,
                "setsOmitted" to (row.sets.size - level.setsPerSession).coerceAtLeast(0),
                "sets" to row.sets.take(level.setsPerSession).map { recordedWork(row, it).toJson() })
        }
        return insightObject("exercises" to selected.map { (key, rows) ->
            val recent = rows.filter { it.date >= start28 }
            val reference = recent.last().let { row ->
                row.sets.firstOrNull()?.let { recordedWork(row, it) }
            }
            val comparable = if (reference?.kg != null && reference.seconds == null) rows.mapNotNull { row ->
                row.sets.firstOrNull()?.let { recordedWork(row, it) }?.takeIf {
                    it.kg == reference.kg && it.secondaryKg == reference.secondaryKg && it.seconds == null
                }?.let { row.date to it }
            } else emptyList()
            val latestRep = comparable.lastOrNull()
            val priorRep = latestRep?.let { latest -> comparable.lastOrNull { it.first < latest.first } }
            val matchedRpe = comparable.filter { it.second.reps == reference?.reps && it.second.rpe != null }
            val latestRpe = matchedRpe.lastOrNull()
            val priorRpe = latestRpe?.let { last -> matchedRpe.lastOrNull { it.first < last.first } }
            insightObject("exercise" to aliases.getValue(key), "approvedName" to exerciseName(key), "loadBasis" to loadBasis(key),
                "lastDate" to recent.last().date, "recordedSessions28d" to recent.size,
                "recordedDays28d" to recent.map { it.date }.distinct().size,
                "firstSetsAtSameRecordedLoad" to comparable.size,
                "comparableChange" to insightObject("quality" to if (priorRep != null) "AVAILABLE" else "INSUFFICIENT_BASELINE",
                    "recordedKg" to reference?.kg, "latest" to latestRep?.first, "earlier" to priorRep?.first,
                    "repsDelta" to if (latestRep != null && priorRep != null) latestRep.second.reps - priorRep.second.reps else null,
                    "sameRepsRpeDelta" to if (latestRpe != null && priorRpe != null)
                        checkNotNull(latestRpe.second.rpe) - checkNotNull(priorRpe.second.rpe) else null))
        }, "sessions" to sessions)
    }

    private fun strengthEstimates(seriesLimit: Int): JsonObject? {
        if (!request.includes(AiInsightDomain.STRENGTH)) return null
        val model = input.trend.persistentStrengthPerformanceSummary
        val estimates = model?.targets.orEmpty().sortedBy { it.targetKey }.map { target ->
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
                    insightObject("days" to days, "n" to observations.size,
                        "quality" to if (comparable) "AVAILABLE" else "INSUFFICIENT_BASELINE",
                        "firstDate" to start?.sessionDate,
                        "absoluteKg" to if (comparable) checkNotNull(b) - checkNotNull(a) else null,
                        "percent" to if (comparable && checkNotNull(a) > 0.0) (checkNotNull(b) / a - 1.0) * 100.0 else null)
                },
                "measurements" to if (seriesLimit > 0) valid.takeLast(seriesLimit).map {
                    insightObject("date" to it.sessionDate, "medianKg" to it.posteriorMedianKg?.finite(),
                        "low80Kg" to it.posteriorLow80Kg?.finite(), "high80Kg" to it.posteriorHigh80Kg?.finite())
                } else null)
        }
        return insightObject("lifecycle" to model?.lifecycleStatus?.name, "targets" to estimates)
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
        append(AiInsightSnapshot.ENGINE_VERSION).append('|').append(end).append('|').append(request.domains.sorted()).append('|')
        append(input.goal).append('|').append(firstObserved).append('|').append(latest).append('|').append(request.cutoffDayComplete)
        recorded.forEach { row ->
            appendLine()
            append(row.date).append('|').append(row.key).append('|').append(row.workout.entry.category).append('|').append(loadBasis(row.key))
            row.sets.forEach { set -> append('|').append(recordedWork(row, set)) }
        }
        for ((id, metric) in metrics) appendLine(id + "=" + metric.observations.toSortedMap())
        if (request.includes(AiInsightDomain.STRENGTH)) appendLine(strengthEstimates(0)?.toString())
        if (request.includes(AiInsightDomain.TISSUE)) appendLine(tissue(Int.MAX_VALUE)?.apply { remove("referenceTime") }?.toString())
        if (request.includes(AiInsightDomain.PLAN)) appendLine(plan(Int.MAX_VALUE)?.toString())
    })

    fun project(level: AiInsightLevel, reduction: Int): JsonObject {
        val coreIds = metrics.keys.filter { it in sumMetrics || it.startsWith("ofi") || it.endsWith("Estimated1Rm") }
        val selected = when {
            reduction >= 6 -> coreIds.filterNot { it.endsWith("Estimated1Rm") }
            reduction >= 2 -> coreIds
            level == AiInsightLevel.COMPACT -> metrics.filterValues { it.compact }.keys.toList()
            level == AiInsightLevel.STANDARD -> metrics.keys.filterNot { it.endsWith("_3D") || it.endsWith("_7D") }
            else -> metrics.keys.toList()
        }
        val definitions = JsonObject().apply { selected.forEach { id -> add(id, metrics.getValue(id).descriptor()) } }
        val weekly = series(selected, if (reduction >= 6) 2 else if (reduction >= 4 || reduction == 1 && level == AiInsightLevel.COMPACT) 4
            else if (reduction >= 2) minOf(level.weeks, 12) else level.weeks, true)
        val dailyIds = selected.filter { !metrics.getValue(it).weekly && (it in sumMetrics || it.startsWith("ofi")) }
        val omissions = buildList {
            add("Area-specific aggregates and capped representative sessions replace full records")
            add("Private recovery observations, free text, identifiers and experimental results are excluded")
            if (selected.size < metrics.size) add("Omitted ${metrics.size - selected.size} secondary metric series at this detail level")
            if (reduction > 0) add("Size ceiling removed optional detail in policy order (step $reduction)")
        }
        val ofiSummary = JsonObject().apply {
            selected.filter { it.startsWith("ofi") }.forEach { id ->
                val values = metrics.getValue(id).observations.filterKeys { it in start28..end }.values.filterNotNull()
                add(id, stats(values))
            }
        }
        return insightObject(
            "schemaVersion" to AiInsightSnapshot.SCHEMA_VERSION, "summaryEngineVersion" to AiInsightSnapshot.ENGINE_VERSION,
            "metricDefinitionVersion" to AiInsightSnapshot.METRIC_VERSION, "cutoff" to end,
            "level" to level.name, "scope" to request.domains.sorted().map { it.name }, "privacyPolicy" to "EXTERNAL_DEFAULT_V1",
            "context" to insightObject("firstWorkoutDate" to firstObserved, "lastWorkoutDate" to latest,
                "declaredPrimaryGoal" to input.goal,
                "currentCutoffDayComplete" to request.cutoffDayComplete,
                "coverageMeaning" to "Observable days are calendar days since first confirmed record; blank days are unrecorded or rest"),
            "periods" to windows,
            "metricDictionary" to definitions,
            "metricQuality" to JsonObject().apply { selected.forEach { id -> add(id, quality(id, metrics.getValue(id))) } },
            "weekly" to weekly,
            "daily" to if (level.dailyDays > 0 && reduction == 0 && dailyIds.isNotEmpty()) series(dailyIds, level.dailyDays, false) else null,
            "personalBaseline" to personalBaseline(if (reduction >= 5) selected.filter { it in sumMetrics } else
                selected.filter { it in sumMetrics || it == "ofi" || (level != AiInsightLevel.COMPACT && it.endsWith("_LOAD_DAILY")) }),
            "evidence" to exerciseEvidence(level, if (reduction >= 5) 2 else level.exercises,
                if (reduction >= 6) 1 else if (reduction >= 3) minOf(level.sessions, 3) else level.sessions),
            "strengthEstimates" to strengthEstimates(if (reduction >= 1 || level == AiInsightLevel.COMPACT) 0 else level.weeks),
            "badminton" to badminton(),
            "ofi28d" to ofiSummary.takeUnless { it.size() == 0 },
            "tissue" to tissue(if (reduction >= 6) 1 else if (reduction >= 4 || level == AiInsightLevel.COMPACT) 3 else 8),
            "plan" to plan(if (reduction >= 3 || level == AiInsightLevel.COMPACT) 0 else level.sessions),
            "omissions" to omissions
        )
    }
}
