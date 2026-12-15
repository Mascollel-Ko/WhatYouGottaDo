package com.training.trackplanner.analysis.insight

import com.google.gson.JsonObject
import com.training.trackplanner.analysis.badminton.BadmintonObjective
import com.training.trackplanner.analysis.fatigue.DailyFatigueState
import com.training.trackplanner.analysis.lab.AnalysisMetricRegistry
import com.training.trackplanner.analysis.lab.StrengthAndMuscleMetricSeriesBuilder
import com.training.trackplanner.analysis.strengthperformance.PersistentStrengthPerformanceSummary
import com.training.trackplanner.analysis.strengthperformance.StrengthPerformanceRegistry
import com.training.trackplanner.analysis.trends.TrendMetricId
import java.time.LocalDate

internal data class InsightMetric(
    val name: String,
    val definition: String,
    val unit: String,
    val interpretation: String,
    val aggregation: String,
    val source: String,
    val limitations: String,
    val protocol: String,
    val evidence: String,
    val observations: Map<LocalDate, Double?>,
    val weekly: Boolean = false,
    val compact: Boolean = true
) {
    fun sharedDefinition(): JsonObject = insightObject(
        "unit" to unit, "interpretation" to interpretation, "aggregationMethod" to aggregation,
        "dataSource" to source, "limitations" to limitations, "protocolVersion" to protocol, "evidenceType" to evidence
    )
}

internal fun insightMetrics(
    request: AiInsightRequest,
    input: AiInsightInput,
    dailyWorkouts: Map<LocalDate, Int>,
    dailySets: Map<LocalDate, Int>,
    firstObserved: LocalDate?
): Map<String, InsightMetric> = buildMap {
    fun addTraining(id: String, name: String, observations: Map<LocalDate, Int>, definition: String) {
        put(id, InsightMetric(name, definition, "count",
            "Higher means more recorded training", "Sum across dates with records", "WorkoutDao.entriesWithSetsUntil",
            "Unrecorded days may be rest or missing records", "AI-INSIGHT-DATA-CONTRACT/3.0.0",
            "OBSERVATION", observations.mapValues { it.value.toDouble() }))
    }
    addTraining("workoutDays", "Recorded workout days", dailyWorkouts.mapValues { 1 }, "Distinct dates with eligible confirmed work")
    addTraining("completedSets", "Confirmed sets", dailySets, "Count of eligible confirmed sets including timed work")
    val trend = input.trend
    val strengthDetail = request.includes(AiInsightDomain.STRENGTH)
    run {
        val performanceMetrics = listOf(TrendMetricId.STRENGTH_PERFORMANCE, TrendMetricId.STRENGTH_INTENSITY,
            TrendMetricId.STRENGTH_VOLUME, TrendMetricId.STRENGTH_EFFICIENCY)
        val coreMetrics = listOf(TrendMetricId.CORE_TOTAL_STIMULUS_WEEKLY,
            TrendMetricId.CORE_DIRECT_STIMULUS_WEEKLY, TrendMetricId.CORE_INDIRECT_STIMULUS_WEEKLY)
        val muscleMetrics = StrengthAndMuscleMetricSeriesBuilder.MuscleBucket.entries.flatMap {
            listOf(it.dailyMetric, it.threeDayMetric, it.sevenDayMetric)
        }
        val strengthWeeks = trend.strengthWeeks.filter { it.effectiveSets > 0 }
        val relevantMetrics = buildList {
            if (strengthWeeks.isNotEmpty()) addAll(if (strengthDetail) performanceMetrics else performanceMetrics.take(1))
            if (strengthDetail) addAll(coreMetrics + muscleMetrics)
        }
        relevantMetrics.forEach { id ->
            val desc = AnalysisMetricRegistry.descriptor(id) ?: return@forEach
            val observations = if (id in performanceMetrics) strengthWeeks.associate { week ->
                val value = when (id) {
                    TrendMetricId.STRENGTH_INTENSITY -> week.intensityIndex
                    TrendMetricId.STRENGTH_VOLUME -> week.volumeIndex
                    TrendMetricId.STRENGTH_EFFICIENCY -> week.efficiencyIndex
                    else -> week.performanceIndex
                }
                week.weekStart to value.finite()
            } else trend.metricSeries[id].orEmpty().associate { it.weekStart to it.value?.finite() }
            if (observations.values.none { it != null }) return@forEach
            val muscle = id in muscleMetrics
            val core = id.name.startsWith("CORE_")
            put(id.name, InsightMetric(desc.displayName, desc.description, desc.unit ?: "index",
                "Higher indicates more of the described index", "Existing Monday-based weekly value",
                if (id in performanceMetrics) "StrengthPerformanceIndexCalculator / AI 65-week input" else "PerformanceTrendSummary.metricSeries",
                if (muscle || core) "Modeled stimulus, not muscle mass or hard sets"
                else "One AI normalization window; dashboard scores may differ. No direct 1RM. 100 can be a neutral fallback.",
                if (muscle) "STRENGTH-VOLUME/1.7.0" else "AI-INSIGHT-DATA-CONTRACT/3.0.0",
                "PRODUCT_MODEL", observations, weekly = true,
                compact = id == TrendMetricId.STRENGTH_PERFORMANCE ||
                    (request.focuses(AiInsightDomain.STRENGTH) && id in performanceMetrics)))
        }
        if (request.primaryTrainingDomain == AiInsightDomain.BADMINTON) return@run
        val targets = mapOf(
            StrengthPerformanceRegistry.BACK_SQUAT.value to "squat",
            StrengthPerformanceRegistry.BENCH_PRESS.value to "bench",
            StrengthPerformanceRegistry.CONVENTIONAL_DEADLIFT.value to "deadlift",
            StrengthPerformanceRegistry.WEIGHTED_PULL_UP.value to "weightedPullUp"
        )
        trend.persistentStrengthPerformanceSummary?.targets.orEmpty().forEach { target ->
            val key = targets[target.targetKey] ?: return@forEach
            val history = target.history.filter { trend.persistentStrengthPerformanceSummary.isInsightStrengthCurrent() &&
                it.sourceEvidenceStatus == "AVAILABLE" && it.sessionDate <= request.endDate }
            val latest = history.lastOrNull { it.posteriorMedianKg?.finite() != null }
            val segment = history.filter { it.modelVersion == latest?.modelVersion && it.curveVersion == latest?.curveVersion }
                .associate { it.sessionDate to it.posteriorMedianKg?.finite() }
            if (segment.values.none { it != null }) return@forEach
            put(key + "Estimated1Rm", InsightMetric("$key estimated strength", "Stored posterior median",
                if (key == "weightedPullUp") "kg total system load" else "kg",
                "Higher means greater estimated capacity for this canonical target",
                "Latest dated posterior within each week", "PersistentStrengthTargetSummary.history",
                "Model estimate with limited evidence; a measured maximum is a separate observation",
                "STRENGTH-PROXY-PERFORMANCE/3.2.0", "MODEL_ESTIMATE", segment))
        }
    }
    run {
        val practice = trend.badmintonPracticeDailyLoads
        put("badmintonMinutes", InsightMetric("Recorded badminton practice", "Confirmed practice duration", "min",
            "Higher means more recorded time", "Sum of app daily practice duration", "BadmintonPracticeLoadCalculator.dailyLoads",
            "Practice and lessons are exposure; match outcome is not measured", "BADMINTON-VOLUME/1.4.0",
            "OBSERVATION", practice.associate { it.date to it.durationMinutes.finite() }))
        put("badmintonLoad", InsightMetric("Badminton practice load", "Practice minutes multiplied by the app RPE-band factor", "weighted minutes",
            "Higher means greater recorded practice load", "Sum of app daily practice load", "BadmintonPracticeLoadCalculator.dailyLoads",
            "Missing RPE uses factor 1.0; exposure is not measured playing ability",
            "BADMINTON-VOLUME/1.4.0", "PRODUCT_MODEL", practice.associate { it.date to it.practiceLoad.finite() }))
    }
    if (request.includes(AiInsightDomain.BADMINTON)) {
        val objectives = trend.badmintonObjectiveDailyStimulus
        val approved = BadmintonObjective.entries.map { it.name }.toSet()
        objectives.flatMap { it.objectiveStimulus.keys }.distinct().sorted().filter { it in approved }.forEach { key ->
            put("badmintonObjective_" + key, InsightMetric(key, "Canonical drill stimulus attributed to this objective",
                "stimulus units", "Higher means more modeled exposure to the objective", "Sum of daily stimulus",
                "BadmintonObjectiveStimulusCalculator.daily", "Objectives can overlap; no measured skill change",
                "BADMINTON-TRANSFER/2.3.0", "PRODUCT_MODEL",
                objectives.mapNotNull { row -> row.objectiveStimulus[key]?.finite()?.let { row.date to it } }.toMap(),
                compact = false))
        }
        for (id in listOf(TrendMetricId.SMASH_SPEED_TOP3_AVG, TrendMetricId.SMASH_SPEED_BEST,
            TrendMetricId.SMASH_SPEED_AVG, TrendMetricId.SMASH_ATTEMPT_COUNT)) {
            val desc = AnalysisMetricRegistry.descriptor(id) ?: continue
            val values = trend.metricSeries[id].orEmpty().associate { it.weekStart to it.value?.finite() }
            if (values.isEmpty()) continue
            put(id.name, InsightMetric(desc.displayName, desc.description, desc.unit ?: "index", "Higher means a higher observed value",
                "Existing weekly summary of recorded attempts", "SmashSpeedMetricSeriesBuilder", "Depends on measurement and sample size",
                 "AI-INSIGHT-DATA-CONTRACT/3.0.0", "OBSERVATION", values, weekly = true, compact = true))
        }
    }
    if (request.includes(AiInsightDomain.FATIGUE) || request.includes(AiInsightDomain.BADMINTON)) {
        val states = input.fatigue.map { it.state }.filter { firstObserved != null && it.date >= firstObserved }
        val axes = listOf(
            Triple("ofi", "Overall Fatigue Index", DailyFatigueState::overallFatigueIndex),
            Triple("ofiNeural", "High force neural", DailyFatigueState::highForceNeuralScore),
            Triple("ofiSystemic", "Systemic muscular", DailyFatigueState::systemicMuscularScore),
            Triple("ofiLocal", "Local muscular", DailyFatigueState::localMuscularScore),
            Triple("ofiSpeed", "High speed", DailyFatigueState::highSpeedScore),
            Triple("ofiReactive", "Reactive", DailyFatigueState::reactiveScore)
        )
        axes.forEach { (id, name, value) ->
            put(id, InsightMetric(name, "App modeled daily fatigue state on a bounded scale", "OFI points",
                "Higher is greater modeled burden", "Mean and maximum of daily states; never summed",
                "DailyFatigueCalculator.calculateSeries", "Personal or prior calibration; not a physiological or medical measurement",
                "OFI-CORE/1.2.0", "PRODUCT_MODEL", states.associate { it.date to value(it).toDouble() }))
        }
    }
}.toSortedMap()


internal fun PersistentStrengthPerformanceSummary?.isInsightStrengthCurrent(): Boolean =
    this != null && lifecycleStatus.name == "CURRENT" && pendingEventCount == 0 && failedEventCount == 0
