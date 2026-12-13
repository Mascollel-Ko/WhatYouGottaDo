package com.training.trackplanner.data

import android.content.Context
import com.training.trackplanner.analysis.features.BodyweightEffectiveLoadCalculator
import com.training.trackplanner.analysis.tissue.TissueCalibrationAnchorPolicy
import com.training.trackplanner.analysis.tissue.TissueCurrentState
import com.training.trackplanner.analysis.tissue.TissueCurrentStateAggregator
import com.training.trackplanner.analysis.tissue.TissueEffectiveBaseline
import com.training.trackplanner.analysis.tissue.TissueEffectiveBaselinePolicy
import com.training.trackplanner.analysis.tissue.TissueHistoricalResidualSampler
import com.training.trackplanner.analysis.tissue.TissueHabitualTrainingIntensity
import com.training.trackplanner.analysis.tissue.TissuePerUnitWeightPolicy
import com.training.trackplanner.analysis.tissue.TissuePersonalBaselinePolicy
import com.training.trackplanner.analysis.tissue.TissuePriorRegistryLoader
import com.training.trackplanner.analysis.tissue.TissuePriorUserProfileInputs
import com.training.trackplanner.analysis.tissue.TissueRcvAssetRepository
import com.training.trackplanner.analysis.tissue.TissueRcvEventLedgerBuilder
import com.training.trackplanner.analysis.tissue.TissueRecoveryCurveRepository
import com.training.trackplanner.analysis.tissue.TissueResidualCalculator
import com.training.trackplanner.analysis.tissue.TissueSymptomOverride
import com.training.trackplanner.analysis.tissue.TissueWorkoutRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal class ConnectiveTissueAnalysisService(
    context: Context,
    private val exerciseDao: ExerciseDao,
    private val workoutDao: WorkoutDao,
    private val dailyMetricDao: DailyMetricDao,
    private val initialUserProfileDao: InitialUserProfileDao,
    private val dailyCheckInDao: DailyCheckInDao,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) {
    private val catalog = TissueRcvAssetRepository.fromAssets(context).catalog
    private val curves = TissueRecoveryCurveRepository(catalog.curves)
    private val priorRegistry = TissuePriorRegistryLoader.fromAssets(context)

    suspend fun build(
        nowEpochMillis: Long = System.currentTimeMillis(),
        referenceZone: ZoneId = zoneId
    ): TissueCurrentState =
        calculate(capture(Instant.ofEpochMilli(nowEpochMillis).atZone(referenceZone).toLocalDate()), nowEpochMillis, referenceZone)

    suspend fun planProjection(cutoff: LocalDate): com.training.trackplanner.data.personalized.PlanWeekTissueProjection {
        val input = capture(cutoff)
        val prepared = prepareProjection(input)
        return com.training.trackplanner.data.personalized.CanonicalPlanWeekTissueProjection(cutoff, zoneId) { time, projected ->
            prepared.calculate(time, recordsFrom(input, projected))
        }
    }

    private data class Input(val profile: InitialUserProfile?, val metrics: List<DailyMetric>, val checkIns: List<DailyCheckIn>,
        val exercises: Map<String, Exercise>, val history: List<WorkoutEntryWithSets>)

    private inner class PreparedProjection(
        private val input: Input,
        private val records: List<TissueWorkoutRecord>,
        private val ledger: TissueRcvEventLedgerBuilder.Prepared,
        private val residualCalculator: TissueResidualCalculator,
        private val sampler: TissueHistoricalResidualSampler,
        private val weights: Map<String, com.training.trackplanner.analysis.tissue.TissuePerUnitCalibrationWeight>
    ) {
        private val historyByHour = mutableMapOf<Int, Map<String, Map<LocalDate, Double>>>()
        private val baselineByDateHour = mutableMapOf<Pair<LocalDate, Int>, Map<String, TissueEffectiveBaseline>>()

        fun calculate(
            nowEpochMillis: Long,
            projected: List<TissueWorkoutRecord>
        ): com.training.trackplanner.data.personalized.PlannedTissueCalculation {
            val now = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
            val exposureLedger = ledger.build(projected)
            val currentResiduals = exposureLedger.events.mapNotNull {
                residualCalculator.calculate(it, nowEpochMillis)
            }
            val historyByUnit = historyByHour.getOrPut(nowEpochMillis.let {
                Instant.ofEpochMilli(it).atZone(zoneId).hour
            }) { weights.mapValues { (stableKey, weight) ->
                sampler.sampleUnit(stableKey, ledger.historyResult.events, weight.history, nowEpochMillis.let {
                    Instant.ofEpochMilli(it).atZone(zoneId).hour
                })
            } }
            val localHour = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).hour
            val profileInputs = TissuePriorUserProfileInputs(
                bodyWeightKg = BodyweightEffectiveLoadCalculator.bodyWeightFor(now.toString(), input.metrics, input.profile),
                strengthTrainingExperienceYears = input.profile?.strengthTrainingYears,
                racketSportExperienceYears = input.profile?.badmintonTrainingYears,
                habitualTrainingIntensity = input.profile?.habitualTrainingIntensity?.let {
                    runCatching { TissueHabitualTrainingIntensity.valueOf(it) }.getOrNull()
                }
            )
            val effectiveBaselines = baselineByDateHour.getOrPut(now to localHour) {
                buildBaselines(
                    localHour = localHour,
                    profileInputs = profileInputs,
                    weights = weights,
                    historyByUnit = historyByUnit
                )
            }
            val todayCheckIn = input.checkIns.firstOrNull { it.date == now.toString() }
            val symptomPlan = tissueSymptomOverridePlan(
                discomfort = todayCheckIn?.jointTendonDiscomfort,
                selectedJointComplexKey = todayCheckIn?.jointTendonDiscomfortJointComplexKey,
                loadUnitJointComplexes = catalog.loadUnits.mapValues { it.value.jointComplexStableKey }
            )
            val state = TissueCurrentStateAggregator(catalog).aggregate(
                residuals = currentResiduals,
                effectiveBaselinesByUnit = effectiveBaselines,
                historyByUnit = historyByUnit.mapValues { (_, values) -> values.toSortedMap().values.toList() },
                symptomOverrides = symptomPlan.overridesByLoadUnit,
                diagnostics = buildList {
                    addAll(exposureLedger.diagnostics)
                    priorRegistry.exceptionOrNull()?.let { add("TISSUE_PRIOR_REGISTRY_INVALID: ${it.message ?: it::class.java.simpleName}") }
                }
            ).copy(hasUnscopedHighJointTendonDiscomfort = symptomPlan.unscopedHighDiscomfort)
            val exposure = exposureLedger.events.filter {
                it.performedTime.latestEpochMillis == nowEpochMillis && it.initialExposure > 0.0
            }.groupBy { it.exerciseStableKey }
                .mapValues { (_, rows) -> rows.mapTo(mutableSetOf()) { it.key.loadUnitStableKey } }
            return com.training.trackplanner.data.personalized.PlannedTissueCalculation(state, exposure)
        }

    }

    private fun prepareProjection(input: Input): PreparedProjection {
        val records = recordsFrom(input, input.history)
        val builder = TissueRcvEventLedgerBuilder(catalog, zoneId)
        val ledger = builder.prepare(records)
        val residualCalculator = TissueResidualCalculator(curves, zoneId)
        val confirmedWorkoutDates = records.map(::recordLocalDate).toSet()
        val checkInDates = input.checkIns.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
        val anchorDate = TissueCalibrationAnchorPolicy.latestConfirmationDate(confirmedWorkoutDates, checkInDates)
        val exposureDatesByUnit = ledger.historyResult.events.filter { it.initialExposure > 0.0 }.groupBy {
            it.key.loadUnitStableKey
        }.mapValues { (_, events) -> events.mapNotNull(::eventLocalDate).toSet() }
        val weights = TissuePerUnitWeightPolicy.calculateAll(
            anchorDate = anchorDate,
            confirmedWorkoutDates = confirmedWorkoutDates,
            unitExposureDates = catalog.loadUnits.keys.associateWith { exposureDatesByUnit[it].orEmpty() }
        )
        val sampler = TissueHistoricalResidualSampler(residualCalculator, zoneId)
        return PreparedProjection(input, records, ledger, residualCalculator, sampler, weights)
    }

    private suspend fun capture(cutoff: LocalDate) = Input(initialUserProfileDao.profile(), dailyMetricDao.metricsUntil(cutoff.toString()),
        dailyCheckInDao.all().filter { runCatching { LocalDate.parse(it.date) <= cutoff }.getOrDefault(false) },
        exerciseDao.allExercises().associateBy(Exercise::stableKey), workoutDao.entriesWithSetsUntil(cutoff.toString()))

    private fun recordsFrom(input: Input, rows: List<WorkoutEntryWithSets>): List<TissueWorkoutRecord> = rows.mapNotNull { record ->
        if (record.sets.none(WorkoutSet::isAnalysisEligibleCompletedSet)) return@mapNotNull null
        val exercise = input.exercises[record.entry.exerciseStableKey] ?: return@mapNotNull null
        val bodyWeightKg = BodyweightEffectiveLoadCalculator.bodyWeightFor(record.entry.date, input.metrics, input.profile)
        TissueWorkoutRecord.from(record, exercise, bodyWeightKg)
    }

    private fun calculate(input: Input, nowEpochMillis: Long, referenceZone: ZoneId, projected: List<WorkoutEntryWithSets> = emptyList(),
        exposureObserver: ((List<com.training.trackplanner.analysis.tissue.TissueExposureEvent>) -> Unit)? = null): TissueCurrentState {
        val now = Instant.ofEpochMilli(nowEpochMillis).atZone(referenceZone)
        val today = now.toLocalDate()
        val profile = input.profile
        val dailyMetrics = input.metrics
        val checkIns = input.checkIns
        val records = recordsFrom(input, input.history)
        val ledger = TissueRcvEventLedgerBuilder(catalog, referenceZone).build(records)
        // Projected rows affect exposures, never personal calibration evidence or persisted history.
        val exposureLedger = if (projected.isEmpty()) ledger else
            TissueRcvEventLedgerBuilder(catalog, referenceZone).build(records + recordsFrom(input, projected))
        exposureObserver?.invoke(exposureLedger.events)
        val residualCalculator = TissueResidualCalculator(curves, referenceZone)
        val currentResiduals = exposureLedger.events.mapNotNull { residualCalculator.calculate(it, nowEpochMillis) }
        val confirmedWorkoutDates = records.map { recordLocalDate(it, referenceZone) }.toSet()
        val checkInDates = checkIns.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
        val anchorDate = TissueCalibrationAnchorPolicy.latestConfirmationDate(confirmedWorkoutDates, checkInDates)
        val exposureDatesByUnit = ledger.events.filter { it.initialExposure > 0.0 }.groupBy {
            it.key.loadUnitStableKey
        }.mapValues { (_, events) -> events.mapNotNull { eventLocalDate(it, referenceZone) }.toSet() }
        val weights = TissuePerUnitWeightPolicy.calculateAll(
            anchorDate = anchorDate,
            confirmedWorkoutDates = confirmedWorkoutDates,
            unitExposureDates = catalog.loadUnits.keys.associateWith { exposureDatesByUnit[it].orEmpty() }
        )
        val sampler = TissueHistoricalResidualSampler(residualCalculator, referenceZone)
        val historyByUnit = weights.mapValues { (stableKey, weight) ->
            sampler.sampleUnit(stableKey, ledger.events, weight.history, now.hour)
        }
        val profileInputs = TissuePriorUserProfileInputs(
            bodyWeightKg = BodyweightEffectiveLoadCalculator.bodyWeightFor(today.toString(), dailyMetrics, profile),
            strengthTrainingExperienceYears = profile?.strengthTrainingYears,
            racketSportExperienceYears = profile?.badmintonTrainingYears,
            habitualTrainingIntensity = profile?.habitualTrainingIntensity?.let {
                runCatching { TissueHabitualTrainingIntensity.valueOf(it) }.getOrNull()
            }
        )
        val effectiveBaselines = buildBaselines(
            localHour = now.hour,
            profileInputs = profileInputs,
            weights = weights,
            historyByUnit = historyByUnit
        )
        val todayCheckIn = checkIns.firstOrNull { it.date == today.toString() }
        val symptomPlan = tissueSymptomOverridePlan(
            discomfort = todayCheckIn?.jointTendonDiscomfort,
            selectedJointComplexKey = todayCheckIn?.jointTendonDiscomfortJointComplexKey,
            loadUnitJointComplexes = catalog.loadUnits.mapValues { it.value.jointComplexStableKey }
        )
        return TissueCurrentStateAggregator(catalog).aggregate(
            residuals = currentResiduals,
            effectiveBaselinesByUnit = effectiveBaselines,
            historyByUnit = historyByUnit.mapValues { (_, values) -> values.toSortedMap().values.toList() },
            symptomOverrides = symptomPlan.overridesByLoadUnit,
            diagnostics = buildList {
                addAll(exposureLedger.diagnostics)
                priorRegistry.exceptionOrNull()?.let {
                    add("TISSUE_PRIOR_REGISTRY_INVALID: ${it.message ?: it::class.java.simpleName}")
                }
            }
        ).copy(hasUnscopedHighJointTendonDiscomfort = symptomPlan.unscopedHighDiscomfort)
    }

    private fun buildBaselines(
        localHour: Int,
        profileInputs: TissuePriorUserProfileInputs,
        weights: Map<String, com.training.trackplanner.analysis.tissue.TissuePerUnitCalibrationWeight>,
        historyByUnit: Map<String, Map<LocalDate, Double>>
    ): Map<String, TissueEffectiveBaseline> {
        val registry = priorRegistry.getOrNull() ?: return emptyMap()
        return weights.mapNotNull { (stableKey, weight) ->
            val adjusted = TissueEffectiveBaselinePolicy.adjustedPrior(
                registry,
                stableKey,
                localHour,
                profileInputs
            ) ?: return@mapNotNull null
            val personal = TissuePersonalBaselinePolicy.derive(
                loadUnitStableKey = stableKey,
                priorLoadUnitStableKey = adjusted.loadUnitStableKey,
                meaningfulFloor = adjusted.boundaries.meaningfulFloor,
                calibrationWeight = weight,
                dailyResidualByDate = historyByUnit[stableKey].orEmpty()
            )
            stableKey to TissueEffectiveBaselinePolicy.mix(adjusted, personal, weight)
        }.toMap()
    }

    private fun recordLocalDate(record: TissueWorkoutRecord, referenceZone: ZoneId = zoneId): LocalDate =
        record.entry.performedAt?.let { Instant.ofEpochMilli(it).atZone(referenceZone).toLocalDate() } ?: record.date

    private fun eventLocalDate(event: com.training.trackplanner.analysis.tissue.TissueExposureEvent, referenceZone: ZoneId = zoneId): LocalDate? =
        event.performedTime.earliestEpochMillis?.let { Instant.ofEpochMilli(it).atZone(referenceZone).toLocalDate() }
}

internal data class TissueSymptomOverridePlan(
    val overridesByLoadUnit: Map<String, TissueSymptomOverride>,
    val unscopedHighDiscomfort: Boolean
)

internal fun tissueSymptomOverridePlan(
    discomfort: Int?,
    selectedJointComplexKey: String?,
    loadUnitJointComplexes: Map<String, String>
): TissueSymptomOverridePlan {
    val override = when (discomfort) {
        5 -> TissueSymptomOverride.BLOCK
        4 -> TissueSymptomOverride.CAUTION
        else -> TissueSymptomOverride.NONE
    }
    if (override == TissueSymptomOverride.NONE) return TissueSymptomOverridePlan(emptyMap(), false)

    val matchingUnits = loadUnitJointComplexes.filterValues { it == selectedJointComplexKey }.keys
    return if (matchingUnits.isEmpty()) {
        TissueSymptomOverridePlan(emptyMap(), true)
    } else {
        TissueSymptomOverridePlan(matchingUnits.associateWith { override }, false)
    }
}
