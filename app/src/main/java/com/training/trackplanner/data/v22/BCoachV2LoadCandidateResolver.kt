package com.training.trackplanner.data.v22

import com.training.trackplanner.analysis.strengthperformance.StrengthPerformanceRegistry
import com.training.trackplanner.analysis.strengthperformance.StrengthPosteriorModel
import com.training.trackplanner.analysis.strengthperformance.RpeRirPolicy
import com.training.trackplanner.analysis.strengthperformance.curve.ResolvedRepetitionCurve
import com.training.trackplanner.analysis.strengthperformance.curve.RepetitionCurveRegistry
import com.training.trackplanner.analysis.strengthperformance.toPosterior
import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.GeneratedProgramSkeleton
import com.training.trackplanner.data.InitialUserProfileDao
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.ProgramLoadSource
import com.training.trackplanner.data.ProgramSetPrescription
import com.training.trackplanner.data.ProgramSetPrescriptionResolver
import com.training.trackplanner.data.StrengthModelRevisionPolicy
import com.training.trackplanner.data.StrengthPosteriorDao
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sqrt

internal data class BCoachV2LoadModelSnapshot(
    val stableKey: String,
    val tier: String,
    val capacityLow: Double,
    val capacityBase: Double,
    val capacityHigh: Double,
    val curve: ResolvedRepetitionCurve,
    val sourceVersion: String,
    val evidenceIds: List<String>,
    val stale: Boolean = false
)

internal data class BCoachV2LoadResolution(
    val skeleton: GeneratedProgramSkeleton,
    val instructionsByLocalId: Map<String, BCoachV2LoadInstruction>,
    val instructionsBySetId: Map<String, BCoachV2LoadInstruction>,
    val baseRirByLocalId: Map<String, Double>,
    val baseIntensityByLocalId: Map<String, Double>,
    val rirByScenario: Map<BCoachV2Scenario, Map<String, Double>>,
    val intensityByScenario: Map<BCoachV2Scenario, Map<String, Double>>,
    val baseRirBySetId: Map<String, Double>,
    val baseIntensityBySetId: Map<String, Double>,
    val rirByScenarioAndSet: Map<BCoachV2Scenario, Map<String, Double>>,
    val intensityByScenarioAndSet: Map<BCoachV2Scenario, Map<String, Double>>,
    val reasonCodes: List<String>
)

/** Exact-stableKey load resolution only; it never borrows another exercise's capacity. */
internal object BCoachV2LoadCandidateResolver {
    private data class DirectHistoryEstimate(
        val capacityKg: Double,
        val evidenceIds: List<String>,
        val hasRpeEvidence: Boolean,
        val sourceVersion: String,
        val stale: Boolean,
        val lowCapacityKg: Double = capacityKg
    )

    private data class LoadEvidence(
        val model: BCoachV2LoadModelSnapshot?,
        val direct: DirectHistoryEstimate?,
        val recentRows: List<V22HistoryRow>
    )

    private data class RetargetedLoad(val reps: Int, val instruction: BCoachV2LoadInstruction.ExactLoad)

    private const val RECENT_HISTORY_DAYS = 55L
    private const val CALIBRATION_SESSIONS = 3
    private const val TARGET_RIR_TOLERANCE = 1.0

    val canonicalTierAKeys = setOf(
        "barbell_back_squat",
        "barbell_deadlift",
        "barbell_bench_press",
        "ex_e41f4c2b"
    )

    fun resolve(
        skeleton: GeneratedProgramSkeleton,
        request: V22GenerationRequest,
        history: List<V22HistoryRow>,
        exercises: Map<String, Exercise>,
        modelSnapshots: Map<String, BCoachV2LoadModelSnapshot> = emptyMap(),
        mainExerciseKeys: Set<String> = emptySet(),
        rirPolicy: RpeRirPolicy? = null
    ): BCoachV2LoadResolution {
        val instructionsByItem = linkedMapOf<String, BCoachV2LoadInstruction>()
        val instructionsBySet = linkedMapOf<String, BCoachV2LoadInstruction>()
        val baseRirBySet = linkedMapOf<String, Double>()
        val baseIntensityBySet = linkedMapOf<String, Double>()
        val scenarioRirBySet = BCoachV2Scenario.entries.associateWith { linkedMapOf<String, Double>() }
        val scenarioIntensityBySet = BCoachV2Scenario.entries.associateWith { linkedMapOf<String, Double>() }
        val reasons = linkedSetOf<String>()
        val recentStart = request.asOf.minusDays(RECENT_HISTORY_DAYS)
        val blockCalendar = request.blockProgram?.let(::BBlockCalendar)
        val recoveryWeeks = skeleton.weekPlans.filter { it.deloadFlag || "RECOVERY" in it.weekType }
            .mapTo(hashSetOf()) { it.weekIndex }
        val historyByKey = history.filter(::hasResistanceObservation).groupBy(V22HistoryRow::stableKey)
        val evidenceByKey = mutableMapOf<String, LoadEvidence>()
        val timedHistory = history.filter { row -> row.date in recentStart..request.asOf &&
            row.seconds?.let { it.isFinite() && it >= 1.0 && it <= Int.MAX_VALUE } == true
        }.groupBy { it.stableKey to it.setIndex }

        val resolvedItems = skeleton.items.map { item ->
            val exercise = exercises[item.exerciseStableKey]
            val sets = ProgramSetPrescriptionResolver.resolve(item).map { set ->
                if (set.seconds > 0 || set.reps > 0 || exercise?.progressMetricType !in timedMetrics ||
                    item.progressionBinding != null || BCoachV2DoseEvaluator.isExplicitUserExerciseLock(item.selectionReason) ||
                    isSetUserFixed(set, item.weightSource)) return@map set
                val rows = timedHistory[item.exerciseStableKey to set.setIndex].orEmpty()
                val lastDay = rows.maxOfOrNull { it.date } ?: return@map set
                val durations = rows.filter { it.date == lastDay }.mapNotNull { it.seconds?.toInt() }.sorted()
                reasons += "CONFIRMED_DURATION:${item.localId}:${set.setIndex}:$lastDay"
                set.copy(seconds = durations[(durations.size - 1) / 2])
            }
            val key = item.exerciseStableKey
            val step = equipmentStep(request, key, exercise)
            val (model, directEstimate, recentRows) = evidenceByKey.getOrPut(key) {
                loadEvidence(key, historyByKey[key].orEmpty(), request, modelSnapshots[key], rirPolicy)
            }
            val main = key in mainExerciseKeys
            val block = blockCalendar?.blockIndex(item.weekNumber, item.dayOfWeek)
                ?.let { request.blockProgram?.blocks?.get(it) }
            val repRange = block?.takeUnless { item.weekNumber in recoveryWeeks }
                ?.let { BBlockPurposePrescription.retargetRepRange(item, it.goal, exercise, main) }
            val canRetarget = step != null && item.weekNumber !in recoveryWeeks &&
                block?.goal != BBlockGoal.PEAK_EVALUATION && !BCoachSessionComposition.isFixedInSession(item)
            if (model?.tier == "RECENT_HISTORY_CURVE" || directEstimate?.hasRpeEvidence == true) {
                reasons += "RECENT_HISTORY_RIR_CALIBRATION:$key"
            }
            if (directEstimate != null && !directEstimate.hasRpeEvidence) reasons +=
                "DIRECT_HISTORY_COMPLETED_REPS_LOWER_BOUND:${item.exerciseStableKey}"
            if (directEstimate?.stale == true) reasons +=
                "STALE_DIRECT_HISTORY_UNCERTAINTY:${item.exerciseStableKey}"
            val requiresCurrentBodyweight = item.exerciseStableKey == "ex_e41f4c2b"
            if (model?.stale == true) reasons += "STALE_MODEL:${item.exerciseStableKey}"
            if ((model != null || directEstimate != null) && step == null) reasons +=
                "EQUIPMENT_GRID_REQUIRED_ESTIMATE_AVAILABLE:${item.exerciseStableKey}"
            if (model != null && requiresCurrentBodyweight) reasons +=
                "CURRENT_BODYWEIGHT_REQUIRED:${item.exerciseStableKey}"

            val updatedSets = sets.map { set ->
                val setId = setId(item.localId, set.setIndex)
                val fixedBySet = isSetUserFixed(set, item.weightSource)
                val validFixedLoad = fixedBySet && set.loadState == ProgramLoadState.EXPLICIT_LOAD &&
                    set.weightKg.isFinite() && set.weightKg > 0.0
                if (fixedBySet && !validFixedLoad) reasons += "INVALID_USER_FIXED_LOAD:$setId"
                val observedTargetRir = set.targetRpeMin?.takeIf { it.isFinite() && it in 1.0..10.0 }
                    ?.let { 10.0 - it }
                val hasStrongEvidence = model?.stale == false ||
                    (directEstimate?.hasRpeEvidence == true && !directEstimate.stale)
                val targetRir = observedTargetRir ?: targetRir(
                    item.selectionRole, main, hasStrongEvidence
                )
                val observedSetFactor = observedFollowUpFactor(set.setIndex, set.reps, recentRows)
                val setFactor = observedSetFactor ?: followUpSetFactor(set.setIndex)
                if (observedSetFactor != null) reasons +=
                    "OBSERVED_FOLLOW_UP_FACTOR:${item.exerciseStableKey}:set=${set.setIndex}"
                val targetRpe = 10.0 - targetRir
                val nonLoadMetric = nonLoadMetric(set.seconds, set.reps, exercise)
                val metricNeedsInput = set.seconds <= 0 && set.reps <= 0 && exercise?.progressMetricType in timedMetrics
                if (metricNeedsInput) reasons += "NON_LOAD_METRIC_INPUT_REQUIRED:$setId"
                val initialInstruction = when {
                    validFixedLoad -> BCoachV2LoadInstruction.ExactLoad(
                        kg = set.weightKg,
                        tier = "USER_FIXED",
                        targetRir = targetRir,
                        loadSource = BCoachLoadSource.USER_FIXED,
                        capacityKg = model?.takeIf { !it.stale }?.capacityBase ?: directEstimate?.capacityKg,
                        freshRir = model?.takeIf { !it.stale }?.let {
                            predictedRir(it.curve, it.capacityBase, set.weightKg, set.reps)
                        } ?: directEstimate?.let { predictedRirEpley(it.capacityKg, set.weightKg, set.reps) },
                        expectedRir = (model?.takeIf { !it.stale }?.let {
                            predictedRir(it.curve, it.capacityBase, set.weightKg, set.reps)
                        } ?: directEstimate?.let { predictedRirEpley(it.capacityKg, set.weightKg, set.reps) })
                            ?.let { fresh -> workingRir(fresh, set.setIndex, set.reps,
                                set.weightKg / (model?.takeIf { !it.stale }?.capacityBase
                                    ?: directEstimate?.capacityKg ?: set.weightKg),
                                item.restSeconds) },
                        evidenceStatus = BCoachEvidenceStatus.OBSERVED,
                        sourceVersion = "USER_FIXED_LOAD",
                        evidenceIds = listOf(setId)
                    )
                    fixedBySet -> BCoachV2LoadInstruction.Calibrate(
                        reason = "INVALID_USER_FIXED_LOAD",
                        evidenceIds = listOf(setId)
                    )
                    metricNeedsInput -> BCoachV2LoadInstruction.Calibrate(
                        reason = "NON_LOAD_METRIC_INPUT_REQUIRED", evidenceIds = listOf(setId)
                    )
                    exercise?.progressMetricType == "DISTANCE_OR_TIME_LOAD" -> {
                        val rows = timedHistory[item.exerciseStableKey to set.setIndex].orEmpty()
                        val lastDate = rows.maxOfOrNull { it.date }
                        val matching = rows.filter { it.date == lastDate && it.seconds == set.seconds.toDouble() }
                        val kg = matching.map { it.weightKg }.distinct().singleOrNull()
                        if (kg != null && kg.isFinite() && kg > 0.0)
                            BCoachV2LoadInstruction.HoldLastConfirmed(kg, lastDate.toString(),
                                evidenceIds = listOf("${item.exerciseStableKey}:$lastDate:${set.setIndex}:${set.seconds}s"))
                        else BCoachV2LoadInstruction.Calibrate(reason = "TIMED_LOAD_CALIBRATION", evidenceIds = listOf(setId))
                    }
                    nonLoadMetric != null -> BCoachV2LoadInstruction.NonLoadMetric(
                        metric = nonLoadMetric.first,
                        value = nonLoadMetric.second
                    )
                    model != null && !model.stale && !requiresCurrentBodyweight -> {
                        val estimated = modelEstimatedCandidate(model, set.reps, targetRir, setFactor)
                        val kg = step?.let { modelCandidate(model, set.reps, targetRir, it, setFactor) }
                        when {
                            kg != null -> modelInstruction(model, setId, set.reps, targetRir, kg,
                                setFactor, set.setIndex, item.restSeconds)
                            estimated != null && step == null -> modelEstimatedInstruction(model, setId,
                                set.reps, targetRir, estimated, setFactor, set.setIndex, item.restSeconds)
                            else -> fallbackInstruction(
                                item.exerciseStableKey, set.reps, directEstimate, targetRir,
                                step, set.setIndex, setFactor, model, requiresCurrentBodyweight,
                                item.restSeconds
                            )
                    }
                    }
                    else -> fallbackInstruction(
                        item.exerciseStableKey, set.reps, directEstimate, targetRir,
                        step, set.setIndex, setFactor, model, requiresCurrentBodyweight,
                        item.restSeconds
                    )
                }
                val retargeted = if (canRetarget && initialInstruction is BCoachV2LoadInstruction.ExactLoad &&
                    (model?.tier == "RECENT_HISTORY_CURVE" || directEstimate?.hasRpeEvidence == true ||
                        (block != null && model?.stale == false && model.tier != "PROFILE_PR_PRIOR"))
                ) retargetLoad(initialInstruction, set.reps, repRange, checkNotNull(step), set.setIndex,
                    item.restSeconds, model, directEstimate) else null
                val instruction = retargeted?.instruction ?: initialInstruction
                val reps = retargeted?.reps ?: set.reps
                if (retargeted != null) reasons += "RIR_RETARGETED:$setId"
                instructionsBySet[setId] = instruction
                instructionMetrics(
                    instruction, model, directEstimate, reps, set.setIndex, item.restSeconds, setId,
                    baseRirBySet, baseIntensityBySet,
                    scenarioRirBySet, scenarioIntensityBySet
                )
                when (instruction) {
                    is BCoachV2LoadInstruction.ExactLoad -> set.copy(
                        reps = reps,
                        weightKg = instruction.kg,
                        targetRpeMin = set.targetRpeMin ?: targetRpe,
                        loadState = ProgramLoadState.EXPLICIT_LOAD,
                        estimatedLoadKg = instruction.kg,
                        loadSource = instruction.loadSource,
                        freshRir = instruction.freshRir,
                        expectedRir = instruction.expectedRir,
                        relativeIntensity = instruction.capacityKg?.let { instruction.kg / it },
                        evidenceVersion = instruction.sourceVersion
                    )
                    is BCoachV2LoadInstruction.EstimatedLoad -> set.copy(
                        weightKg = 0.0,
                        targetRpeMin = set.targetRpeMin ?: targetRpe,
                        loadState = ProgramLoadState.USER_CALIBRATION_REQUIRED,
                        estimatedLoadKg = instruction.estimatedKg,
                        loadSource = instruction.loadSource,
                        freshRir = instruction.freshRir,
                        expectedRir = instruction.expectedRir,
                        relativeIntensity = instruction.relativeIntensity,
                        evidenceVersion = instruction.sourceVersion
                    )
                    is BCoachV2LoadInstruction.HoldLastConfirmed -> set.copy(
                        weightKg = instruction.kg,
                        targetRpeMin = set.targetRpeMin,
                        loadState = ProgramLoadState.EXPLICIT_LOAD,
                        estimatedLoadKg = instruction.kg,
                        loadSource = BCoachLoadSource.HISTORY_HOLD,
                        evidenceVersion = instruction.sourceVersion
                    )
                    is BCoachV2LoadInstruction.Calibrate -> set.copy(
                        weightKg = 0.0,
                        targetRpeMin = if (exercise?.progressMetricType in timedMetrics) set.targetRpeMin
                            else set.targetRpeMin ?: targetRpe,
                        loadState = ProgramLoadState.USER_CALIBRATION_REQUIRED,
                        estimatedLoadKg = null,
                        loadSource = BCoachLoadSource.CALIBRATION_REQUIRED,
                        freshRir = null,
                        expectedRir = null,
                        relativeIntensity = null,
                        evidenceVersion = instruction.sourceVersion
                    )
                    is BCoachV2LoadInstruction.NonLoadMetric -> set.copy(
                        weightKg = 0.0,
                        targetRpeMin = set.targetRpeMin,
                        loadState = ProgramLoadState.NOT_APPLICABLE,
                        estimatedLoadKg = null,
                        loadSource = BCoachLoadSource.NON_LOAD_METRIC,
                        freshRir = null,
                        expectedRir = null,
                        relativeIntensity = null,
                        evidenceVersion = instruction.sourceVersion
                    )
                }
            }
            instructionsByItem[item.localId] = instructionsBySet.getValue(setId(item.localId, updatedSets.first().setIndex))
            val commonWeight = updatedSets.map { it.weightKg }.distinct().singleOrNull() ?: 0.0
            val itemSources = updatedSets.map { set ->
                when (val instruction = instructionsBySet.getValue(setId(item.localId, set.setIndex))) {
                    is BCoachV2LoadInstruction.ExactLoad -> instruction.loadSource.name
                    is BCoachV2LoadInstruction.EstimatedLoad -> instruction.loadSource.name
                    is BCoachV2LoadInstruction.HoldLastConfirmed -> BCoachLoadSource.HISTORY_HOLD.name
                    is BCoachV2LoadInstruction.Calibrate -> BCoachLoadSource.CALIBRATION_REQUIRED.name
                    is BCoachV2LoadInstruction.NonLoadMetric -> BCoachLoadSource.NON_LOAD_METRIC.name
                }
            }.distinct()
            item.copy(
                reps = updatedSets.map { it.reps }.distinct().singleOrNull() ?: 0,
                weightKg = commonWeight,
                seconds = updatedSets.map { it.seconds }.distinct().singleOrNull() ?: item.seconds,
                weightSource = if (itemSources.size == 1) itemSources.single() else "B_COACH_V2_SET_SPECIFIC",
                setPrescriptions = updatedSets
            )
        }
        val baseRirByItem = aggregateByItem(baseRirBySet)
        val baseIntensityByItem = aggregateByItem(baseIntensityBySet)
        return BCoachV2LoadResolution(
            skeleton = skeleton.copy(items = resolvedItems),
            instructionsByLocalId = instructionsByItem,
            instructionsBySetId = instructionsBySet,
            baseRirByLocalId = baseRirByItem,
            baseIntensityByLocalId = baseIntensityByItem,
            rirByScenario = scenarioRirBySet.mapValues { aggregateByItem(it.value) },
            intensityByScenario = scenarioIntensityBySet.mapValues { aggregateByItem(it.value) },
            baseRirBySetId = baseRirBySet,
            baseIntensityBySetId = baseIntensityBySet,
            rirByScenarioAndSet = scenarioRirBySet,
            intensityByScenarioAndSet = scenarioIntensityBySet,
            reasonCodes = reasons.toList().sorted()
        )
    }

    internal fun equipmentStep(
        request: V22GenerationRequest,
        key: String,
        exercise: Exercise?
    ): Double? = when (BBlockEquipmentIncrements.kind(key, exercise)) {
        BEquipmentIncrementKind.BARBELL -> request.bShadowPlateOneSideKg
            ?.takeIf { it.isFinite() && it > 0.0 }?.times(2.0)
        BEquipmentIncrementKind.DUMBBELL -> request.bShadowDumbbellIncrementKg
            ?.takeIf { it.isFinite() && it > 0.0 }
        BEquipmentIncrementKind.MACHINE -> request.bShadowMachineIncrementKg
            ?.takeIf { it.isFinite() && it > 0.0 }
        BEquipmentIncrementKind.UNKNOWN -> null
    }

    private fun modelCandidate(
        model: BCoachV2LoadModelSnapshot,
        reps: Int,
        targetRir: Double,
        step: Double,
        followUpFactor: Double
    ): Double? {
        if (reps !in 1..20 || step <= 0.0) return null
        val relative = model.curve.evaluate(reps + targetRir).relativeLoad ?: return null
        val firstSet = floorToStep(
            model.capacityBase * relative * BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR,
            step
        )
        val target = floorToStep(firstSet * followUpFactor, step)
        if (!target.isFinite() || target <= 0.0) return null
        var candidate = target
        // A PROFILE_PR_PRIOR lower bound is an uncertainty scenario, not a hard
        // prescription ceiling. Keep the original no-failure guard for posteriors.
        val guardCapacities = if (model.tier == "PROFILE_PR_PRIOR") {
            listOf(model.capacityBase)
        } else {
            listOf(model.capacityLow, model.capacityBase, model.capacityHigh)
        }
        while (candidate > 0.0 && guardCapacities.any { capacity ->
                predictedRir(model.curve, capacity, candidate, reps).let { !it.isFinite() || it < 0.0 }
            }) candidate -= step
        return candidate.takeIf { it > 0.0 }
    }

    private fun modelEstimatedCandidate(
        model: BCoachV2LoadModelSnapshot,
        reps: Int,
        targetRir: Double,
        followUpFactor: Double
    ): Double? {
        if (reps !in 1..20) return null
        val relative = model.curve.evaluate(reps + targetRir).relativeLoad ?: return null
        val baseCandidate = model.capacityBase * relative *
            BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR * followUpFactor
        val candidate = if (model.tier == "PROFILE_PR_PRIOR") {
            // The 90% PR scenario remains available to risk scoring, but must not
            // silently override the prescribed target RIR and existing 3% buffer.
            baseCandidate
        } else {
            val lowCapacityCeiling = model.capacityLow * relative * followUpFactor
            minOf(baseCandidate, lowCapacityCeiling)
        }
        return candidate.takeIf { it.isFinite() && it > 0.0 }
    }

    internal fun epleyTrainingWeight(
        capacityKg: Double,
        reps: Int,
        targetRir: Double,
        step: Double,
        setIndex: Int = 1,
        followUpFactor: Double = followUpSetFactor(setIndex)
    ): Double? {
        if (!capacityKg.isFinite() || capacityKg <= 0.0 || reps !in 1..20 ||
            !targetRir.isFinite() || targetRir < 0.0 || !step.isFinite() || step <= 0.0
        ) return null
        val base = capacityKg / (1.0 + (reps + targetRir) / 30.0)
        val firstSet = floorToStep(base * BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR, step)
        return floorToStep(firstSet * followUpFactor, step).takeIf { it > 0.0 }
    }

    internal fun epleyEstimatedTrainingWeight(
        capacityKg: Double,
        reps: Int,
        targetRir: Double,
        followUpFactor: Double = 1.0
    ): Double? {
        if (!capacityKg.isFinite() || capacityKg <= 0.0 || reps !in 1..20 ||
            !targetRir.isFinite() || targetRir < 0.0 || !followUpFactor.isFinite() || followUpFactor <= 0.0
        ) return null
        return (capacityKg / (1.0 + (reps + targetRir) / 30.0) *
            BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR * followUpFactor)
            .takeIf { it.isFinite() && it > 0.0 }
    }

    internal fun epleyEstimatedOneRepMax(weightKg: Double, reps: Double, rir: Double): Double? =
        if (weightKg.isFinite() && weightKg > 0.0 && reps.isFinite() && reps in 1.0..20.0 &&
            rir.isFinite() && rir >= 0.0
        ) weightKg * (1.0 + (reps + rir) / 30.0) else null

    private fun predictedRirEpley(capacityKg: Double, loadKg: Double, reps: Int): Double =
        if (capacityKg > 0.0 && loadKg > 0.0 && reps > 0) 30.0 * (capacityKg / loadKg - 1.0) - reps
        else Double.NaN

    internal fun predictedRir(
        curve: ResolvedRepetitionCurve,
        capacity: Double,
        load: Double,
        plannedReps: Int
    ): Double {
        if (!capacity.isFinite() || capacity <= 0.0 || !load.isFinite() || load <= 0.0) return Double.NaN
        val relative = load / capacity
        if (relative !in 0.0..1.0) return -1.0
        var low = 1.0
        var high = 20.0
        val lowRelative = curve.evaluate(low).relativeLoad ?: return Double.NaN
        val highRelative = curve.evaluate(high).relativeLoad ?: return Double.NaN
        if (relative > lowRelative) return -1.0
        if (relative < highRelative) return 20.0 - plannedReps
        repeat(64) {
            val middle = (low + high) / 2.0
            val value = curve.evaluate(middle).relativeLoad ?: return Double.NaN
            if (value > relative) low = middle else high = middle
        }
        return (low + high) / 2.0 - plannedReps
    }

    private fun modelInstruction(
        model: BCoachV2LoadModelSnapshot,
        setId: String,
        reps: Int,
        targetRir: Double,
        load: Double,
        followUpFactor: Double,
        setIndex: Int,
        restSeconds: Int
    ): BCoachV2LoadInstruction.ExactLoad {
        val fresh = predictedRir(model.curve, model.capacityBase, load, reps)
        return BCoachV2LoadInstruction.ExactLoad(
            kg = load,
            tier = model.tier,
            targetRir = targetRir,
            loadSource = BCoachLoadSource.PERSONAL_MODEL,
            capacityKg = model.capacityBase,
            freshRir = fresh,
            expectedRir = workingRir(fresh, setIndex, reps, load / model.capacityBase, restSeconds),
            conservativeFactor = BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR,
            followUpSetFactor = followUpFactor,
            evidenceStatus = BCoachEvidenceStatus.MODEL_ESTIMATED,
            sourceVersion = model.sourceVersion,
            evidenceIds = model.evidenceIds + setId
        )
    }

    private fun modelEstimatedInstruction(
        model: BCoachV2LoadModelSnapshot,
        setId: String,
        reps: Int,
        targetRir: Double,
        load: Double,
        followUpFactor: Double,
        setIndex: Int,
        restSeconds: Int
    ): BCoachV2LoadInstruction.EstimatedLoad {
        val fresh = predictedRir(model.curve, model.capacityBase, load, reps)
        val intensity = load / model.capacityBase
        return BCoachV2LoadInstruction.EstimatedLoad(
            estimatedKg = load,
            tier = model.tier,
            targetRir = targetRir,
            loadSource = BCoachLoadSource.PERSONAL_MODEL,
            capacityKg = model.capacityBase,
            freshRir = fresh,
            expectedRir = workingRir(fresh, setIndex, reps, intensity, restSeconds),
            relativeIntensity = intensity,
            conservativeFactor = BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR,
            followUpSetFactor = followUpFactor,
            evidenceStatus = BCoachEvidenceStatus.MODEL_ESTIMATED,
            sourceVersion = model.sourceVersion,
            evidenceIds = model.evidenceIds + setId
        )
    }

    private fun fallbackInstruction(
        stableKey: String,
        reps: Int,
        directEstimate: DirectHistoryEstimate?,
        targetRir: Double,
        step: Double?,
        setIndex: Int,
        followUpFactor: Double,
        model: BCoachV2LoadModelSnapshot?,
        requiresCurrentBodyweight: Boolean,
        restSeconds: Int
    ): BCoachV2LoadInstruction {
        if (!requiresCurrentBodyweight && directEstimate != null) {
            val estimated = epleyEstimatedTrainingWeight(
                directEstimate.capacityKg, reps, targetRir, followUpFactor
            )
            val prescribed = step?.let {
                epleyTrainingWeight(directEstimate.capacityKg, reps, targetRir, it, setIndex, followUpFactor)
            }
            (prescribed ?: estimated)?.let { kg ->
                val fresh = predictedRirEpley(directEstimate.capacityKg, kg, reps)
                val intensity = kg / directEstimate.capacityKg
                if (prescribed == null) return BCoachV2LoadInstruction.EstimatedLoad(
                    estimatedKg = kg,
                    tier = "TIER_C_DIRECT_HISTORY",
                    targetRir = targetRir,
                    loadSource = BCoachLoadSource.DIRECT_HISTORY_ESTIMATE,
                    capacityKg = directEstimate.capacityKg,
                    freshRir = fresh,
                    expectedRir = workingRir(fresh, setIndex, reps, intensity, restSeconds),
                    relativeIntensity = intensity,
                    conservativeFactor = BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR,
                    followUpSetFactor = followUpFactor,
                    evidenceStatus = directEvidenceStatus(directEstimate),
                    sourceVersion = directEstimate.sourceVersion,
                    evidenceIds = directEstimate.evidenceIds
                )
                return BCoachV2LoadInstruction.ExactLoad(
                    kg = kg,
                    tier = "TIER_C_DIRECT_HISTORY",
                    targetRir = targetRir,
                    loadSource = BCoachLoadSource.DIRECT_HISTORY_ESTIMATE,
                    capacityKg = directEstimate.capacityKg,
                    freshRir = fresh,
                    expectedRir = workingRir(fresh, setIndex, reps, intensity, restSeconds),
                    conservativeFactor = BCoachV2Policy.INITIAL_LOAD_CONSERVATIVE_FACTOR,
                    followUpSetFactor = followUpFactor,
                    evidenceStatus = directEvidenceStatus(directEstimate),
                    sourceVersion = directEstimate.sourceVersion,
                    evidenceIds = directEstimate.evidenceIds
                )
            }
        }
        return BCoachV2LoadInstruction.Calibrate(
            when {
                requiresCurrentBodyweight -> "CURRENT_BODYWEIGHT_REQUIRED_FOR_TOTAL_SYSTEM_LOAD"
                model?.stale == true -> "STALE_MODEL_NO_USABLE_DIRECT_HISTORY_ESTIMATE"
                step == null -> "EQUIPMENT_GRID_OR_SAME_EXERCISE_HISTORY_REQUIRED"
                else -> "SAME_EXERCISE_LOAD_EVIDENCE_REQUIRED"
            }
        )
    }

    private fun retargetLoad(
        seed: BCoachV2LoadInstruction.ExactLoad,
        plannedReps: Int,
        allowedReps: IntRange?,
        step: Double,
        setIndex: Int,
        restSeconds: Int,
        model: BCoachV2LoadModelSnapshot?,
        direct: DirectHistoryEstimate?
    ): RetargetedLoad? {
        val capacity = seed.capacityKg ?: return null
        val curve = model?.takeIf { seed.loadSource == BCoachLoadSource.PERSONAL_MODEL }?.curve
        val low = if (curve != null) checkNotNull(model).capacityLow else direct?.lowCapacityKg ?: capacity
        val seedError = abs((seed.expectedRir ?: return null) - seed.targetRir)
        if (!seedError.isFinite() || plannedReps !in 1..20) return null

        fun fresh(capacityKg: Double, weight: Double, reps: Int): Double =
            if (curve == null) predictedRirEpley(capacityKg, weight, reps)
            else predictedRir(curve, capacityKg, weight, reps)

        fun loadFor(capacityKg: Double, reps: Int, freshRir: Double): Double? =
            if (curve == null) capacityKg / (1.0 + (reps + freshRir) / 30.0)
            else curve.evaluate(reps + freshRir).relativeLoad?.let { capacityKg * it }

        fun safe(weight: Double, reps: Int): Boolean =
            workingRir(fresh(low, weight, reps), setIndex, reps, weight / low, restSeconds) >= 0.0

        val seedSafe = safe(seed.kg, plannedReps)
        if (seedSafe && seedError <= TARGET_RIR_TOLERANCE) return null
        val repOptions = allowedReps?.takeIf { plannedReps in it } ?: plannedReps..plannedReps
        val order = compareBy<RetargetedLoad> {
            abs(checkNotNull(it.instruction.expectedRir) - seed.targetRir) > TARGET_RIR_TOLERANCE
        }.thenBy {
            if (abs(checkNotNull(it.instruction.expectedRir) - seed.targetRir) <= TARGET_RIR_TOLERANCE)
                abs(it.reps - plannedReps) else 0
        }.thenBy { abs(checkNotNull(it.instruction.expectedRir) - seed.targetRir) }
            .thenBy { abs(it.reps - plannedReps) }
            .thenBy { it.instruction.kg }

        val candidates = repOptions.asSequence().flatMap { reps ->
            val fatigue = fatigueRir(setIndex, reps, seed.kg / capacity, restSeconds)
            val ideal = loadFor(capacity, reps, seed.targetRir + fatigue)
            val conservative = loadFor(low, reps, fatigue)
            val below = ideal?.let { floorToStep(it, step) }
            sequenceOf(seed.kg, below, below?.plus(step), conservative?.let { floorToStep(it, step) })
                .filterNotNull().filter { it > 0.0 }.distinct().mapNotNull { weight ->
                    if (!safe(weight, reps)) return@mapNotNull null
                    val freshRir = fresh(capacity, weight, reps)
                    val expected = workingRir(freshRir, setIndex, reps, weight / capacity, restSeconds)
                    if (!expected.isFinite()) return@mapNotNull null
                    RetargetedLoad(reps, seed.copy(kg = weight, freshRir = freshRir, expectedRir = expected))
                }
        }
        val best = candidates.minWithOrNull(order) ?: return null
        return best.takeIf {
            !seedSafe || abs(checkNotNull(it.instruction.expectedRir) - seed.targetRir) + 1e-9 < seedError
        }
    }

    private fun instructionMetrics(
        instruction: BCoachV2LoadInstruction,
        model: BCoachV2LoadModelSnapshot?,
        direct: DirectHistoryEstimate?,
        reps: Int,
        setIndex: Int,
        restSeconds: Int,
        setId: String,
        baseRir: MutableMap<String, Double>,
        baseIntensity: MutableMap<String, Double>,
        scenarioRir: Map<BCoachV2Scenario, MutableMap<String, Double>>,
        scenarioIntensity: Map<BCoachV2Scenario, MutableMap<String, Double>>
    ) {
        val load = when (instruction) {
            is BCoachV2LoadInstruction.ExactLoad -> instruction.kg
            is BCoachV2LoadInstruction.EstimatedLoad -> instruction.estimatedKg
            else -> return
        }
        val capacity = when (instruction) {
            is BCoachV2LoadInstruction.ExactLoad -> instruction.capacityKg
            is BCoachV2LoadInstruction.EstimatedLoad -> instruction.capacityKg
            else -> null
        } ?: model?.takeIf { !it.stale }?.capacityBase ?: return
        val source = when (instruction) {
            is BCoachV2LoadInstruction.ExactLoad -> instruction.loadSource
            is BCoachV2LoadInstruction.EstimatedLoad -> instruction.loadSource
            else -> return
        }
        val useCurve = model != null && !model.stale &&
            source != BCoachLoadSource.DIRECT_HISTORY_ESTIMATE
        fun rir(value: Double): Double = if (useCurve) {
            predictedRir(checkNotNull(model).curve, value, load, reps)
        } else predictedRirEpley(value, load, reps)
        val baseIntensityValue = (load / capacity).coerceIn(0.0, 1.5)
        baseRir[setId] = workingRir(rir(capacity), setIndex, reps, baseIntensityValue, restSeconds)
        baseIntensity[setId] = baseIntensityValue
        BCoachV2Scenario.entries.forEach { scenario ->
            val scenarioCapacity = if (useCurve) when (scenario) {
                BCoachV2Scenario.LOW_STRESS -> checkNotNull(model).capacityHigh
                BCoachV2Scenario.BASE -> model.capacityBase
                BCoachV2Scenario.HIGH_STRESS -> model.capacityLow
            } else if (scenario == BCoachV2Scenario.HIGH_STRESS &&
                source == BCoachLoadSource.DIRECT_HISTORY_ESTIMATE
            ) direct?.lowCapacityKg ?: capacity else capacity
            val intensity = (load / scenarioCapacity).coerceIn(0.0, 1.5)
            scenarioRir.getValue(scenario)[setId] =
                workingRir(rir(scenarioCapacity), setIndex, reps, intensity, restSeconds)
            scenarioIntensity.getValue(scenario)[setId] = intensity
        }
    }

    private fun hasResistanceObservation(row: V22HistoryRow): Boolean =
        row.weightKg?.let { it.isFinite() && it in 0.1..1_000.0 } == true &&
            row.reps?.let { it.isFinite() && it in 1.0..20.0 } == true

    private fun loadEvidence(
        key: String,
        rows: List<V22HistoryRow>,
        request: V22GenerationRequest,
        storedModel: BCoachV2LoadModelSnapshot?,
        rirPolicy: RpeRirPolicy?
    ): LoadEvidence {
        val available = rows.filter { it.date <= request.asOf }
        val recent = available.filter { it.date >= request.asOf.minusDays(RECENT_HISTORY_DAYS) }
        val curveEstimate = storedModel?.let { recentHistoryEstimate(key, recent, it.curve, rirPolicy) }
        val direct = recentHistoryEstimate(key, recent, null, rirPolicy)
            ?: completedHistoryEstimate(key, recent.ifEmpty { available }, request.asOf)
        val model = when {
            storedModel == null -> null
            curveEstimate != null -> {
                val factor = curveEstimate.capacityKg / storedModel.capacityBase
                storedModel.copy(
                    tier = "RECENT_HISTORY_CURVE",
                    capacityLow = minOf(curveEstimate.lowCapacityKg, storedModel.capacityLow * factor),
                    capacityBase = curveEstimate.capacityKg,
                    capacityHigh = storedModel.capacityHigh * factor,
                    sourceVersion = curveEstimate.sourceVersion + "|" + storedModel.sourceVersion,
                    evidenceIds = curveEstimate.evidenceIds + storedModel.evidenceIds,
                    stale = false
                )
            }
            direct?.hasRpeEvidence == true -> null
            // A directly completed single is a measured lower bound on capacity.
            direct != null && !direct.stale && !direct.hasRpeEvidence &&
                direct.sourceVersion == "DIRECT_HISTORY_SINGLE_REP_COMPLETED_LOWER_BOUND" &&
                direct.capacityKg > storedModel.capacityBase && storedModel.tier != "CONFIRMED_LIFT_CURVE" -> {
                val factor = direct.capacityKg / storedModel.capacityBase
                storedModel.copy(
                    capacityLow = storedModel.capacityLow * factor,
                    capacityBase = direct.capacityKg,
                    capacityHigh = storedModel.capacityHigh * factor,
                    sourceVersion = storedModel.sourceVersion + "|" + direct.sourceVersion,
                    evidenceIds = storedModel.evidenceIds + direct.evidenceIds
                )
            }
            else -> storedModel
        }
        return LoadEvidence(model, direct, recent)
    }

    private fun recentHistoryEstimate(
        key: String,
        rows: List<V22HistoryRow>,
        curve: ResolvedRepetitionCurve?,
        policy: RpeRirPolicy?
    ): DirectHistoryEstimate? {
        if (policy == null) return null
        fun capacity(weight: Double, reps: Double, rir: Double): Double? =
            if (curve == null) epleyEstimatedOneRepMax(weight, reps, rir)
            else curve.evaluate(reps + rir).relativeLoad?.takeIf { it > 0.0 }?.let { weight / it }

        val anchors = rows.groupBy(V22HistoryRow::date).entries.sortedByDescending { it.key }
            .asSequence().mapNotNull { (day, sets) ->
                val heaviest = sets.maxOf { checkNotNull(it.weightKg) }
                // Sample one early working set per day so warm-ups and long sessions cannot dominate.
                sets.sortedBy(V22HistoryRow::setIndex).firstNotNullOfOrNull { row ->
                    val weight = checkNotNull(row.weightKg)
                    val reps = checkNotNull(row.reps)
                    if (weight < heaviest * 0.95) return@firstNotNullOfOrNull null
                    val distribution = row.rpe?.let(policy::resolve) ?: return@firstNotNullOfOrNull null
                    val center = capacity(weight, reps, distribution.expectedRir) ?: return@firstNotNullOfOrNull null
                    val low = capacity(weight, reps, distribution.probabilities.minOf { it.rir }.toDouble())
                        ?: return@firstNotNullOfOrNull null
                    Triple(center, low, "$key:$day:${row.setIndex}")
                }
            }.take(CALIBRATION_SESSIONS).toList()
        if (anchors.isEmpty()) return null
        return DirectHistoryEstimate(
            capacityKg = median(anchors.map { it.first }),
            evidenceIds = anchors.map { it.third },
            hasRpeEvidence = true,
            sourceVersion = "RECENT_HISTORY_${if (curve == null) "EPLEY" else "CURVE"}:${policy.version}",
            stale = false,
            lowCapacityKg = median(anchors.map { it.second })
        )
    }

    private fun completedHistoryEstimate(
        key: String,
        rows: List<V22HistoryRow>,
        asOf: java.time.LocalDate
    ): DirectHistoryEstimate? = rows.map { row ->
        val reps = checkNotNull(row.reps)
        val weight = checkNotNull(row.weightKg)
        DirectHistoryEstimate(
            capacityKg = if (reps == 1.0) weight else checkNotNull(epleyEstimatedOneRepMax(weight, reps, 0.0)),
            evidenceIds = listOf("$key:${row.date}:${row.setIndex}"),
            hasRpeEvidence = false,
            sourceVersion = if (reps == 1.0) "DIRECT_HISTORY_SINGLE_REP_COMPLETED_LOWER_BOUND"
                else "DIRECT_HISTORY_EPLEY_COMPLETED_REPS_LOWER_BOUND",
            stale = row.date < asOf.minusDays(RECENT_HISTORY_DAYS)
        ) to row.date
    }.maxWithOrNull(compareBy<Pair<DirectHistoryEstimate, java.time.LocalDate>> { it.first.capacityKg }
        .thenBy { it.second })?.first

    private fun directEvidenceStatus(estimate: DirectHistoryEstimate): BCoachEvidenceStatus = when {
        estimate.stale -> BCoachEvidenceStatus.STALE
        estimate.hasRpeEvidence -> BCoachEvidenceStatus.OBSERVED
        else -> BCoachEvidenceStatus.POLICY_ASSUMED
    }

    internal fun referenceCapacityByStableKey(
        request: V22GenerationRequest,
        history: List<V22HistoryRow>,
        modelSnapshots: Map<String, BCoachV2LoadModelSnapshot> = emptyMap(),
        rirPolicy: RpeRirPolicy? = null
    ): Map<String, Double> {
        val historyByKey = history.filter(::hasResistanceObservation).groupBy(V22HistoryRow::stableKey)
        return (historyByKey.keys + modelSnapshots.keys).sorted().mapNotNull { key ->
            val (model, direct) = loadEvidence(key, historyByKey[key].orEmpty(), request, modelSnapshots[key], rirPolicy)
            val capacity = model?.takeUnless { it.stale }?.capacityBase ?: direct?.capacityKg
            key to (capacity?.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null)
        }.toMap()
    }

    internal fun isSetUserFixed(set: ProgramSetPrescription, itemWeightSource: String): Boolean =
        when (set.loadSource) {
            ProgramLoadSource.USER_FIXED -> true
            ProgramLoadSource.LEGACY_UNKNOWN -> isLegacyUserFixed(itemWeightSource)
            else -> false
        }

    private fun isLegacyUserFixed(weightSource: String): Boolean {
        val source = weightSource.trim().uppercase()
        return source == BCoachLoadSource.USER_FIXED.name || "USER_OVERRIDE" in source ||
            "MANUAL" in source || source == "B_BLOCK_USER_START_LOAD_DERIVED"
    }

    internal fun setId(localId: String, setIndex: Int): String = "$localId#set=$setIndex"

    private fun aggregateByItem(values: Map<String, Double>): Map<String, Double> = values.entries
        .groupBy { it.key.substringBefore("#set=") }
        .mapValues { (_, rows) -> rows.map { it.value }.average() }

    private fun followUpSetFactor(setIndex: Int): Double = when (setIndex) {
        in 2..3 -> BCoachV2Policy.FOLLOW_UP_SET_2_TO_3_FACTOR
        in 4..Int.MAX_VALUE -> BCoachV2Policy.FOLLOW_UP_SET_4_TO_5_FACTOR
        else -> 1.0
    }

    private fun observedFollowUpFactor(
        setIndex: Int,
        targetReps: Int,
        rows: List<V22HistoryRow>
    ): Double? {
        if (setIndex <= 1) return null
        val ratios = rows.groupBy(V22HistoryRow::date).values.mapNotNull { session ->
            fun closest(index: Int) = session.filter { row ->
                row.setIndex == index && abs((row.reps ?: 0.0) - targetReps) <= 2.0
            }.minByOrNull { row -> abs((row.reps ?: 0.0) - targetReps) }
            val first = closest(1)?.weightKg ?: return@mapNotNull null
            val later = closest(setIndex)?.weightKg ?: return@mapNotNull null
            (later / first).takeIf { it.isFinite() && it in 0.70..1.05 }
        }
        if (ratios.size < 2) return null
        return median(ratios).coerceAtMost(1.0)
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        return (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2.0
    }

    private fun floorToStep(value: Double, step: Double): Double =
        if (value.isFinite() && value > 0.0 && step.isFinite() && step > 0.0) {
            floor((value + 1e-9) / step) * step
        } else 0.0

    private fun targetRir(selectionRole: String, main: Boolean, strongEvidence: Boolean): Double = when {
        !strongEvidence -> 4.0
        "SPORT" in selectionRole -> 3.0
        "HYPERTROPHY" in selectionRole -> 2.5
        "PEAK" in selectionRole -> 2.5
        main || "STRENGTH" in selectionRole -> 3.0
        else -> 3.0
    }

    internal val timedMetrics = setOf("TIME_OR_DISTANCE", "DISTANCE_OR_TIME_LOAD", "DURATION")

    private fun nonLoadMetric(
        seconds: Int,
        reps: Int,
        exercise: Exercise?
    ): Pair<String, Double>? {
        val metric = exercise?.progressMetricType.orEmpty().uppercase()
        return when {
            seconds > 0 -> "SECONDS" to seconds.toDouble()
            listOf("DURATION", "TIME", "HOLD").any(metric::contains) ->
                reps.takeIf { it > 0 }?.let { "REPETITIONS" to it.toDouble() }
            listOf("DISTANCE", "JUMP", "SPEED", "QUALITY", "ACCURACY").any(metric::contains) ->
                (metric.ifBlank { "QUALITY_REPETITIONS" }) to reps.coerceAtLeast(1).toDouble()
            else -> null
        }
    }

    internal fun workingRir(
        freshRir: Double,
        setIndex: Int,
        reps: Int,
        relativeIntensity: Double,
        restSeconds: Int
    ): Double {
        if (!freshRir.isFinite()) return freshRir
        if (setIndex <= 1) return freshRir
        return (freshRir - fatigueRir(setIndex, reps, relativeIntensity, restSeconds)).coerceIn(-1.0, 20.0)
    }

    private fun fatigueRir(setIndex: Int, reps: Int, relativeIntensity: Double, restSeconds: Int): Double {
        val restFactor = (90.0 / restSeconds.coerceAtLeast(30)).coerceIn(0.6, 1.4)
        val perPriorSet = (0.20 + 0.015 * reps.coerceIn(1, 30) +
            0.30 * relativeIntensity.coerceIn(0.0, 1.2)) * restFactor
        return ((setIndex - 1) * perPriorSet).coerceIn(0.0, BCoachV2Policy.WORKING_RIR_MAX_FATIGUE)
    }

    internal fun localCapacity(logMean: Double, logVariance: Double): Triple<Double, Double, Double> {
        val sd = sqrt(logVariance.coerceAtLeast(0.0))
        return Triple(exp(logMean - 1.2815515655446004 * sd), exp(logMean),
            exp(logMean + 1.2815515655446004 * sd))
    }
}

/** Read-only adapter over the already persisted posterior revision. */
internal class BCoachV2LoadEvidenceReader(
    private val posteriorDao: StrengthPosteriorDao,
    private val registry: StrengthPerformanceRegistry,
    private val curves: RepetitionCurveRegistry,
    private val profileDao: InitialUserProfileDao? = null
) {
    suspend fun read(
        asOf: java.time.LocalDate,
        history: List<V22HistoryRow>,
        stableKeys: Set<String>
    ): Map<String, BCoachV2LoadModelSnapshot> {
        val revisionKey = StrengthModelRevisionPolicy.CURRENT_REVISION_KEY
        val revision = posteriorDao.activeRevision(revisionKey)
            ?.takeIf(StrengthModelRevisionPolicy::isCompatible)
        val hasPending = revision != null && posteriorDao.eventsForRevision(revisionKey).any { event ->
            event.status in setOf("PENDING", "FAILED") &&
                runCatching { java.time.LocalDate.parse(event.sessionDate) <= asOf }.getOrDefault(true)
        }
        val modelEntity = if (revision != null && !hasPending) {
            posteriorDao.modelState(StrengthModelRevisionPolicy.modelInstanceKey(revisionKey))
        } else null
        val state = modelEntity?.let { runCatching { StrengthPosteriorModel.fromEntity(it) }.getOrNull() }
        val modelDate = modelEntity?.lastProcessedDate?.let {
            runCatching { java.time.LocalDate.parse(it) }.getOrNull()
        }
        val localStates = if (revision != null && !hasPending) {
            posteriorDao.localStates(revisionKey).associateBy { it.exerciseStableKey }
        } else emptyMap()
        val modelSnapshots = if (revision == null || hasPending) emptyMap() else stableKeys.sorted().mapNotNull { key ->
            val direct = registry.directTarget(key)
            val tier = if (key in BCoachV2LoadCandidateResolver.canonicalTierAKeys && direct != null) "TIER_A"
                else if (localStates[key]?.baselineEstablished == true) "TIER_B" else return@mapNotNull null
            val capacities = if (tier == "TIER_A") {
                val availableState = state ?: return@mapNotNull null
                val distribution = runCatching {
                    StrengthPosteriorModel.distribution(availableState, checkNotNull(direct))
                }.getOrNull() ?: return@mapNotNull null
                Triple(distribution.low80, distribution.median, distribution.high80)
            } else {
                val local = localStates.getValue(key)
                BCoachV2LoadCandidateResolver.localCapacity(local.stateLogMean, local.stateLogVariance)
            }
            if (listOf(capacities.first, capacities.second, capacities.third).any {
                    !it.isFinite() || it <= 0.0
                }) return@mapNotNull null
            val curveEntity = posteriorDao.curvePosterior(
                StrengthModelRevisionPolicy.curveSubjectKey(revisionKey, "exercise:$key")
            ) ?: posteriorDao.curvePosterior(
                StrengthModelRevisionPolicy.curveSubjectKey(revisionKey, "global:user-strength-endurance")
            )
            val personal = curveEntity?.let { runCatching { it.toPosterior() }.getOrNull() }
            val curve = runCatching { curves.resolve(key, personalTheta = personal?.meanTheta ?: 0.0) }
                .getOrNull() ?: return@mapNotNull null
            if (personal != null && personal.canonicalProfileId != curve.profile.id.value) return@mapNotNull null
            val lastProcessed = if (tier == "TIER_A") modelDate
                else runCatching { java.time.LocalDate.parse(localStates.getValue(key).lastProcessedDate) }.getOrNull()
            val stale = lastProcessed == null || lastProcessed > asOf || history.any { row ->
                row.stableKey == key && row.date <= asOf && row.date > lastProcessed
            }
            key to BCoachV2LoadModelSnapshot(
                stableKey = key,
                tier = tier,
                capacityLow = capacities.first,
                capacityBase = capacities.second,
                capacityHigh = capacities.third,
                curve = curve,
                sourceVersion = listOf(
                    revision.revisionKey,
                    modelEntity?.modelVersion ?: "LOCAL_POSTERIOR",
                    curve.profile.provenance.curveVersion
                ).joinToString("|"),
                evidenceIds = listOfNotNull(
                    modelEntity?.stateFingerprint,
                    localStates[key]?.stateFingerprint,
                    curveEntity?.posteriorFingerprint
                ),
                stale = stale
            )
        }.toMap()

        // Onboarding PR values are explicit user evidence, but remain a lower-confidence
        // prior and never replace a compatible posterior for the same exact exercise.
        val profile = profileDao?.profile()
        val profileSnapshots = stableKeys.sorted().mapNotNull { key ->
            if (key in modelSnapshots) return@mapNotNull null
            val target = registry.directTarget(key)?.targetKey ?: return@mapNotNull null
            val pr = when (target) {
                StrengthPerformanceRegistry.BACK_SQUAT -> profile?.squatKg
                StrengthPerformanceRegistry.CONVENTIONAL_DEADLIFT -> profile?.deadliftKg
                else -> null
            }?.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
            val curve = runCatching { curves.resolve(key) }.getOrNull() ?: return@mapNotNull null
            key to BCoachV2LoadModelSnapshot(
                stableKey = key,
                tier = "PROFILE_PR_PRIOR",
                capacityLow = pr * 0.90,
                capacityBase = pr,
                capacityHigh = pr * 1.05,
                curve = curve,
                sourceVersion = "PROFILE_PR_PRIOR|${curve.profile.provenance.curveVersion}",
                evidenceIds = listOf("profile:${target.value}"),
                stale = false
            )
        }.toMap()
        return modelSnapshots + profileSnapshots
    }
}
