package com.training.trackplanner.data.v22

import com.training.trackplanner.analysis.badminton.CanonicalBadmintonObjectiveCatalog
import com.training.trackplanner.analysis.core.CanonicalCoreCatalog
import com.training.trackplanner.analysis.strengthperformance.RpeRirPolicy
import com.training.trackplanner.data.*
import org.json.JSONObject

internal data class AiProgramReviewCandidate(
    val id: String,
    val title: String,
    val skeleton: GeneratedProgramSkeleton,
    val evaluation: BCoachV2CandidateEvaluation,
    val alternative: BCoachPlanAlternative,
    val explanation: String? = null,
    val proposal: BCoachMultiobjectiveProposal? = null
)

internal data class AiProgramReview(
    val original: GeneratedProgramSkeleton,
    val candidates: List<AiProgramReviewCandidate>,
    val excluded: List<String>,
    val model: String,
    val provider: String
)

/** Same history and goal weights for every proposed prescription. Does not run the generator/search. */
internal class AiProgramReviewSession(
    val draft: AiProgramDraft,
    private val history: List<V22HistoryRow>,
    private val badmintonHistory: List<V22BadmintonHistorySession>,
    private val exercises: Map<String, Exercise>,
    private val muscles: List<CanonicalMetadataRelation>,
    private val core: CanonicalCoreCatalog,
    private val badminton: CanonicalBadmintonObjectiveCatalog,
    private val main: Set<String>,
    private val models: Map<String, BCoachV2LoadModelSnapshot>,
    private val rirPolicy: RpeRirPolicy?,
    private val confirmedEvidence: String,
    val formerDecision: BCoachMultiobjectiveDecision?
) {
    private val request = draft.request
    private val original = draft.original
    private val weights = BCoachV2GlobalSelector.effectiveGoalWeights(request.bGoalImportance, history.isNotEmpty(),
        formerDecision?.goalWeights?.associate { it.goal to it.effectiveImportance } ?: storedGoalWeights())
    private val capacities = BCoachV2LoadCandidateResolver.referenceCapacityByStableKey(request, history, models, rirPolicy)
    val baseline by lazy { evaluate(original) }

    private fun storedGoalWeights(): Map<BBalancedGoal, Int> {
        val rows = runCatching { JSONObject(original.planningMetadataJson ?: "{}")
            .optJSONObject("bCoachMultiobjectiveDecision")?.optJSONArray("goalWeights") }.getOrNull()
            ?: return emptyMap()
        return (0 until rows.length()).mapNotNull { index ->
            val row = rows.optJSONObject(index) ?: return@mapNotNull null
            val goal = runCatching { BBalancedGoal.valueOf(row.optString("goal")) }.getOrNull()
                ?: return@mapNotNull null
            val value = row.optInt("effectiveImportance").takeIf { it in 1..5 } ?: return@mapNotNull null
            goal to value
        }.toMap()
    }

    private fun evaluate(plan: GeneratedProgramSkeleton): BCoachV2CandidateEvaluation {
        // Calculate candidate-specific load evidence through the existing resolver on a temporary
        // copy of explicit loads. Never copy its generated/retargeted prescriptions into the AI draft.
        val fixed = plan.copy(items = plan.items.map { item ->
            item.copy(setPrescriptions = ProgramSetPrescriptionResolver.resolve(item).map { set ->
                if (set.loadState == ProgramLoadState.EXPLICIT_LOAD && set.weightKg > 0)
                    set.copy(loadSource = ProgramLoadSource.USER_FIXED)
                else set
            })
        })
        val resolved = BCoachV2LoadCandidateResolver.resolve(fixed, request, history, exercises, models, main, rirPolicy)
        val byId = resolved.skeleton.items.associateBy { it.localId }
        val exact = plan.items.flatMap { row ->
            val computed = byId[row.localId]?.let(ProgramSetPrescriptionResolver::resolve).orEmpty()
            ProgramSetPrescriptionResolver.resolve(row).zip(computed).mapNotNull { (before, after) ->
                BCoachV2LoadCandidateResolver.setId(row.localId, before.setIndex).takeIf {
                    before.loadState == ProgramLoadState.EXPLICIT_LOAD &&
                        before.weightKg == after.weightKg && before.reps == after.reps && before.seconds == after.seconds &&
                        before.loadState == after.loadState
                }
            }
        }.toSet()
        return BCoachV2DoseEvaluator.evaluate(
            plan, original, request, history, exercises, muscles, core, badminton, main, weights,
            baseRirBySetId = resolved.baseRirBySetId.filterKeys { it in exact },
            baseIntensityBySetId = resolved.baseIntensityBySetId.filterKeys { it in exact },
            rirByScenarioAndSet = resolved.rirByScenarioAndSet.mapValues { (_, values) -> values.filterKeys { it in exact } },
            intensityByScenarioAndSet = resolved.intensityByScenarioAndSet.mapValues { (_, values) -> values.filterKeys { it in exact } },
            rirPolicy = rirPolicy, badmintonHistory = badmintonHistory, referenceCapacityByStableKey = capacities
        )
    }

    fun inputEvaluation(): Map<String, Any> = metrics(baseline)

    private fun metrics(evaluation: BCoachV2CandidateEvaluation): Map<String, Any> {
        val aliases = draft.capture.data.exercises.associate { it.key to it.ref }
        fun task(id: String): String {
            val parts = id.split(':')
            return parts.joinToString(":") { aliases[it] ?: it }
        }
        return mapOf(
            "objectiveLosses" to evaluation.baseAxes.mapKeys { it.key.name },
            "estimatedMaxSessionMinutes" to evaluation.maximumDayMinutes,
            "sessionTimeColumns" to listOf("week", "day", "expectedMinutes", "upperMinutes"),
            "sessionTimes" to original.items.groupBy { it.weekNumber to it.dayOfWeek }.map { (slot, items) ->
                val time = BCoachV2ScheduleLoad.sessionTime(items, exercises)
                listOf(slot.first, slot.second, time.expectedMinutes, time.upperMinutes)
            },
            "goalWeights" to weights.map { listOf(it.goal.name, it.effectiveImportance, it.normalizedImportance) },
            "taskColumns" to listOf("task", "goal", "week", "plannedDose", "lower", "upper", "scored"),
            "taskDoses" to evaluation.taskWeekDoses.map {
                listOf(task(it.taskId), it.goal.name, it.week, it.dose, it.lower, it.upper, it.scored)
            },
            "constraints" to evaluation.hardConstraints.map { listOf(it.id, it.status.name) },
            "unresolvedCodes" to evaluation.reasonCodes.map { it.substringBefore(':') }.distinct()
        )
    }

    fun review(answers: List<AiPlanAnswer>, model: String, provider: String): AiProgramReview {
        val candidates = mutableListOf(
            AiProgramReviewCandidate("ORIGINAL", "기존 B-Coach", original, baseline,
                alternative("ORIGINAL", "기존 B-Coach", original, baseline, true))
        )
        val signatures = mutableSetOf(original.aiProgramPrescriptionSignature())
        val rejected = mutableListOf<String>()
        for ((index, answer) in answers.withIndex()) {
            if (answer.status == AiPlanDecision.NO_CHANGE) {
                candidates[0] = candidates[0].copy(explanation = answer.assessment + "\n" + answer.proposal)
                continue
            }
            if (answer.status != AiPlanDecision.CHANGE) {
                rejected += "AI 대안 ${index + 1}: 기록 부족"
                continue
            }
            val candidate = try {
                draft.apply(answer)
            } catch (failure: IllegalArgumentException) {
                rejected += "AI 대안 ${index + 1}: 변경 명령 검증 실패 (${failure.message?.takeIf { it.matches(Regex("AI_[A-Z0-9_,:]+")) } ?: "INVALID"})"
                continue
            } catch (failure: IllegalStateException) {
                rejected += "AI 대안 ${index + 1}: 변경 명령 검증 실패 (${failure.message?.takeIf { it.matches(Regex("AI_[A-Z0-9_,:]+")) } ?: "INVALID"})"
                continue
            }
            if (!signatures.add(candidate.aiProgramPrescriptionSignature())) {
                rejected += "AI 대안 ${index + 1}: 기존 후보와 동일"
                continue
            }
            val evaluation = evaluate(candidate)
            val blocking = evaluation.hardConstraints.filter(BCoachConstraintReviewPolicy::blocks)
            if (blocking.isNotEmpty()) {
                rejected += "AI 대안 ${index + 1}: " + blocking.joinToString(" · ") { BCoachConstraintReviewPolicy.label(it.id) }
                continue
            }
            val id = "AI_${index + 1}"
            val title = "AI 제안 ${index + 1}"
            val row = alternative(id, title, candidate, evaluation, false)
            val proposal = proposal(candidate, evaluation, row.copy(candidateId = "RECOMMENDED"))
            candidates += AiProgramReviewCandidate(id, title, candidate, evaluation, row,
                answer.assessment + "\n" + answer.proposal, proposal)
        }
        return AiProgramReview(original, candidates, rejected, model, provider)
    }

    private fun alternative(
        id: String, title: String, plan: GeneratedProgramSkeleton, result: BCoachV2CandidateEvaluation, original: Boolean
    ) = BCoachPlanAlternative(
        BCoachProductionStatus.USER_REVIEW_PROPOSED, title,
        plan.items.sumOf { ProgramSetPrescriptionResolver.resolve(it).size }.toDouble() / plan.request.durationWeeks.coerceAtLeast(1),
        BCoachMultiobjectiveProduction.changes(draft.original, plan).size,
        id, BCoachMultiobjectiveProduction.fingerprint(plan), original,
        axisScores = result.baseAxes,
        scenarioLosses = result.lossesByScenario.mapKeys { it.key.name },
        changeSummary = BCoachMultiobjectiveProduction.changes(draft.original, plan),
        sessionTimes = plan.items.groupBy { it.weekNumber to it.dayOfWeek }
            .mapValues { (_, items) -> BCoachV2ScheduleLoad.sessionTime(items, exercises) },
        weeklyGoalGaps = result.taskWeekDoses.filter { it.scored && it.dose < it.lower }
            .groupBy { it.week }.mapValues { (_, doses) -> doses.map { it.goal }.distinct() },
        reviewConstraints = result.hardConstraints.filter(BCoachConstraintReviewPolicy::requiresReview)
    )

    private fun proposal(plan: GeneratedProgramSkeleton, result: BCoachV2CandidateEvaluation, alternative: BCoachPlanAlternative): BCoachMultiobjectiveProposal {
        val candidate = plan.copy(
            optimizationSummary = ProgramOptimizationSummary(), personalizedDecision = null,
            taskProtocolFrequencyOutcomes = emptyList(),
            planningMetadataJson = JSONObject(plan.planningMetadataJson ?: "{}")
                .put("bCoachConfirmedModelEvidence", confirmedEvidence).put("aiProgramProposal", true).toString()
        )
        val before = BCoachMultiobjectiveProduction.fingerprint(original)
        val after = BCoachMultiobjectiveProduction.fingerprint(candidate)
        val keys = (original.items + candidate.items).map { it.exerciseStableKey }.distinct().sorted()
        val historyHash = BCoachMultiobjectiveProduction.historyFingerprint(history, badmintonHistory)
        val exerciseHash = BCoachMultiobjectiveProduction.exerciseFingerprint(keys, exercises)
        val linkedHash = BCoachMultiobjectiveProduction.linkedEvidenceFingerprint(request)
        val inputHash = BCoachMultiobjectiveProduction.inputFingerprint(request, history, badmintonHistory)
        val decision = BCoachMultiobjectiveDecision(
            engineVersion = BCoachMultiobjectiveProduction.ENGINE_VERSION,
            policyVersion = BCoachMultiobjectiveProduction.POLICY_VERSION,
            sourceOwner = BCoachMultiobjectiveProduction.SOURCE_OWNER,
            evidenceCutoff = request.asOf.toString(),
            status = BCoachProductionStatus.USER_REVIEW_PROPOSED,
            baselineFingerprint = before, candidateFingerprint = after,
            proposalFingerprint = BCoachMultiobjectiveProduction.proposalFingerprint(before, after, inputHash,
                historyHash, exerciseHash, linkedHash),
            inputFingerprint = inputHash, historyFingerprint = historyHash, exerciseFingerprint = exerciseHash,
            linkedEvidenceFingerprint = linkedHash, goalWeights = weights,
            needEnvelopes = result.needEnvelopes,
            baselineObjectives = BCoachV2GlobalSelector.axes(baseline.baseAxes),
            candidateObjectives = BCoachV2GlobalSelector.axes(result.baseAxes),
            hardConstraints = result.hardConstraints, changes = alternative.changeSummary,
            alternatives = listOf(alternative.copy(candidateFingerprint = after, recommended = true)),
            rejectedActionReasons = emptyList(),
            inputAudit = BCoachV2GlobalSelector.inputAudit(request, history, keys, historyHash, exerciseHash, linkedHash, weights) +
                ("candidateOrigin" to "AI_PROGRAM_USER_REVIEW"),
            unknowns = result.reasonCodes,
            mostAdverseModeledScenario = result.lossesByScenario.maxBy { it.value }.key.name,
            fallbackReason = "EXPLICIT_USER_APPROVAL_REQUIRED",
            coefficientSource = BCoachV2Policy.COEFFICIENT_SOURCE,
            effectiveSetBreakdown = result.effectiveSetBreakdown,
            recommendedCandidateId = "RECOMMENDED"
        )
        return BCoachMultiobjectiveProposal(decision, candidate)
    }
}
