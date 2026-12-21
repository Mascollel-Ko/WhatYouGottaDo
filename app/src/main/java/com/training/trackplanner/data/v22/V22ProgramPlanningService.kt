package com.training.trackplanner.data.v22

import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.ExerciseDao
import com.training.trackplanner.data.CanonicalExerciseMetadataRepository
import com.training.trackplanner.data.ExerciseMetadataUserOverrideDao
import com.training.trackplanner.data.UserMuscleRoleCodec
import com.training.trackplanner.data.GeneratedProgramSkeleton
import com.training.trackplanner.data.ProgramDayIntensity
import com.training.trackplanner.data.ProgramGoal
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.ProgramPeriodizationType
import com.training.trackplanner.data.ProgramSetPrescription
import com.training.trackplanner.data.ProgramSkeletonItem
import com.training.trackplanner.data.ProgramSkeletonRequest
import com.training.trackplanner.data.ProgramTrainingSlot
import com.training.trackplanner.data.WorkoutDao
import com.training.trackplanner.data.ProgramProgressionDao
import com.training.trackplanner.analysis.strengthperformance.RpeRirPolicy
import com.training.trackplanner.analysis.strengthperformance.curve.RepetitionCurveRegistry
import com.training.trackplanner.data.personalized.BBalancedTaskCatalog

internal class V22ProgramPlanningService(
    private val exerciseDao: ExerciseDao,
    private val workoutDao: WorkoutDao,
    private val canonicalMetadataRepository: CanonicalExerciseMetadataRepository,
    private val bBalancedTaskCatalog: BBalancedTaskCatalog,
    private val userOverrideDao: ExerciseMetadataUserOverrideDao? = null,
    private val progressionDao: ProgramProgressionDao? = null,
    private val v2LoadEvidenceReader: BCoachV2LoadEvidenceReader? = null,
    private val rirPolicy: RpeRirPolicy? = null,
    private val repetitionCurves: RepetitionCurveRegistry? = null
) {
    suspend fun generate(request: V22GenerationRequest): V22GeneratedProgram {
        val effectiveRequest = if (request.mode == V22Mode.B && request.blockProgram == null) {
            request.copy(weeks = 12) // preserve historical B12 callers
        } else request
        val recordedWorkouts = workoutDao.entriesWithSetsUntil(effectiveRequest.asOf.toString())
        val history = V22HistoryInput.fromWorkoutHistory(recordedWorkouts)
        val linkedEvidence = effectiveRequest.sourceProgramStableKey?.let { source ->
            progressionDao?.let { dao ->
                BCoachLinkedExecutionReader.read(
                    sourceProgramStableKey = source,
                    asOf = effectiveRequest.asOf,
                    workouts = recordedWorkouts,
                    applications = dao.applications(),
                    links = dao.links(),
                    prescriptions = dao.prescriptions()
                )
            }
        }
        val coachRequest = if (linkedEvidence == null) effectiveRequest
            else effectiveRequest.copy(
                linkedDuePlannedSets = linkedEvidence.duePlannedSets,
                linkedConfirmedSets = linkedEvidence.confirmedSets,
                linkedEvidenceApplicationId = linkedEvidence.applicationId
            )
        val exercises = exerciseDao.allExercises().associateBy(Exercise::stableKey)
        if (effectiveRequest.mode != V22Mode.B) {
            val plan = V22PythonParityEngine.build(history, effectiveRequest)
            return V22GeneratedProgram(plan, plan.toSkeleton(effectiveRequest, exercises))
        }
        val muscleRelations = UserMuscleRoleCodec.effectiveRelations(
            canonicalMetadataRepository.muscleRelations(), userOverrideDao?.all().orEmpty(), exercises.values.toList()
        )
        val coreCatalog = canonicalMetadataRepository.coreCatalog()
        val badmintonCatalog = canonicalMetadataRepository.badmintonObjectiveCatalog()
        val runtimeMetadata = canonicalMetadataRepository.runtimeMetadataCatalog()
        val badmintonHistory = V22HistoryInput.badmintonFromWorkoutHistory(
            recordedWorkouts,
            exercises,
            badmintonCatalog,
            runtimeMetadata
        )
        // Include sport-category drill repetitions only in the B-Coach evaluator.
        // Keep A/C parity and B seed/roster generation on the original history.
        val coachHistory = history + V22HistoryInput.sportDrillHistory(
            recordedWorkouts, badmintonCatalog
        )
        val mainExerciseKeys = canonicalMetadataRepository.programSlotCapabilityRelations()
            .filter { it.capabilityCode == "MAIN_STRENGTH_SLOT" }
            .mapTo(linkedSetOf()) { it.exerciseStableKey }
        fun buildBalanced(reuseHistoryRoster: Boolean = true) = BBalanced12WeekEngine.build(
            rows = history,
            request = coachRequest,
            exercises = exercises,
            muscleRelations = muscleRelations,
            coreCatalog = coreCatalog,
            badmintonCatalog = badmintonCatalog,
            taskCatalog = bBalancedTaskCatalog,
            mainExerciseKeys = mainExerciseKeys,
            reuseHistoryRoster = reuseHistoryRoster
        )
        val balanced = buildBalanced()
        val comparator = runCatching { V22PythonParityEngine.build(history, coachRequest) }.getOrNull()
            ?.takeIf { plan -> plan.weeks.firstOrNull()?.sessions?.any { it.items.isNotEmpty() } == true }
        val confirmedModels = BCoachConfirmedLiftModel.snapshots(coachRequest.asOf, recordedWorkouts, repetitionCurves, rirPolicy)
        // Preserve the actual plate size the user entered at generation time. The profile
        // can change later; an applied program must never silently pick up a different grid.
        fun withEquipmentSnapshot(value: GeneratedProgramSkeleton): GeneratedProgramSkeleton {
            val metadata = org.json.JSONObject(value.planningMetadataJson ?: "{}")
            metadata.put("bCoachIntegratedLifts", true)
            metadata.put("bCoachConfirmedModelEvidence", confirmedModelEvidence(confirmedModels))
            metadata.put("bCoachProgressionEquipmentSchema", "linked-g-1")
            coachRequest.bShadowPlateOneSideKg
                ?.takeIf { it.isFinite() && it in 0.1..25.0 }
                ?.let { plate ->
                metadata.put("bCoachProgressionEquipmentSchema", "linked-g-1")
                metadata.put("bCoachPlateOneSideKg", plate)
            }
            metadata.put("bCoachDumbbellDisplayedIncrementKg",
                coachRequest.bShadowDumbbellIncrementKg ?: org.json.JSONObject.NULL)
            metadata.put("bCoachMachineDisplayedIncrementKg",
                coachRequest.bShadowMachineIncrementKg ?: org.json.JSONObject.NULL)
            return value.copy(planningMetadataJson = metadata.toString())
        }
        if (coachRequest.blockProgram == null) {
            return V22GeneratedProgram(
                comparator, withEquipmentSnapshot(balanced.toSkeleton(coachRequest, exercises)), balanced
            )
        }
        suspend fun prepare(plan: BBalanced12WeekPlan): BCoachMultiobjectiveProduction.Outcome {
            val candidateSkeleton = withEquipmentSnapshot(plan.toSkeleton(coachRequest, exercises))
            val fallbackSkeleton = withEquipmentSnapshot(plan.toSkeleton(
                coachRequest, exercises, plan.reviewBaselineWeeks.ifEmpty { plan.weeks }
            ))
            val v2StableKeys = (fallbackSkeleton.items + candidateSkeleton.items)
                .mapTo(linkedSetOf(), ProgramSkeletonItem::exerciseStableKey)
            val v2LoadSnapshots = v2LoadEvidenceReader?.read(
                coachRequest.asOf, history, v2StableKeys
            ).orEmpty()
            return BCoachMultiobjectiveProduction.prepare(
                request = coachRequest,
                history = coachHistory,
                badmintonHistory = badmintonHistory,
                exercises = exercises,
                baseline = fallbackSkeleton,
                runtimeMetadata = runtimeMetadata,
                candidate = candidateSkeleton,
                muscleRelations = muscleRelations,
                coreCatalog = coreCatalog,
                badmintonCatalog = badmintonCatalog,
                mainExerciseKeys = mainExerciseKeys,
                recommendedImportance = plan.goalTargets.associate { it.goal to it.importance },
                modelSnapshots = v2LoadSnapshots + confirmedModels.filter { (key, _) ->
                    val stored = v2LoadSnapshots[key]
                    stored == null || stored.stale || stored.tier == "PROFILE_PR_PRIOR"
                },
                rirPolicy = rirPolicy
            )
        }
        val production = prepare(balanced)
        if (production.proposal == null && comparator != null) {
            // A historical roster can be too dense for the current budget. Use the metadata
            // roster as a new starting point while evaluating it against the same actual history.
            val metadataSeed = buildBalanced(reuseHistoryRoster = false)
            val retry = prepare(metadataSeed)
            if (retry.proposal != null) {
                return V22GeneratedProgram(comparator, retry.skeleton, metadataSeed, retry.decision, retry.proposal)
            }
        }
        return V22GeneratedProgram(
            comparator,
            production.skeleton,
            balanced,
            bCoachMultiobjectiveDecision = production.decision,
            bCoachMultiobjectiveProposal = production.proposal
        )
    }

    suspend fun prepareAiProgram(
        request: V22GenerationRequest,
        baseline: GeneratedProgramSkeleton,
        capture: com.training.trackplanner.data.AiPlanCapture,
        runtime: com.training.trackplanner.data.RuntimeExerciseMetadataCatalog,
        formerDecision: BCoachMultiobjectiveDecision?
    ): AiProgramReviewSession {
        val workouts = workoutDao.entriesWithSetsUntil(request.asOf.toString())
        val history = V22HistoryInput.fromWorkoutHistory(workouts)
        val linked = request.sourceProgramStableKey?.let { source ->
            progressionDao?.let { dao ->
                BCoachLinkedExecutionReader.read(source, request.asOf, workouts,
                    dao.applications(), dao.links(), dao.prescriptions())
            }
        }
        val current = request.copy(linkedDuePlannedSets = linked?.duePlannedSets,
            linkedConfirmedSets = linked?.confirmedSets, linkedEvidenceApplicationId = linked?.applicationId)
        val exercises = exerciseDao.allExercises().associateBy(Exercise::stableKey)
        val muscles = UserMuscleRoleCodec.effectiveRelations(canonicalMetadataRepository.muscleRelations(),
            userOverrideDao?.all().orEmpty(), exercises.values.toList())
        val badminton = canonicalMetadataRepository.badmintonObjectiveCatalog()
        val badmintonHistory = V22HistoryInput.badmintonFromWorkoutHistory(workouts, exercises, badminton, runtime)
        val coachHistory = history + V22HistoryInput.sportDrillHistory(workouts, badminton)
        val main = canonicalMetadataRepository.programSlotCapabilityRelations()
            .filter { it.capabilityCode == "MAIN_STRENGTH_SLOT" }.mapTo(linkedSetOf()) { it.exerciseStableKey }
        val keys = history.map { it.stableKey }.toSet() + baseline.items.map { it.exerciseStableKey }
        val confirmedModels = BCoachConfirmedLiftModel.snapshots(current.asOf, workouts, repetitionCurves, rirPolicy)
        val evidence = v2LoadEvidenceReader?.read(current.asOf, history, keys).orEmpty()
        val models = evidence + confirmedModels.filter { (key, _) ->
            val stored = evidence[key]
            stored == null || stored.stale || stored.tier == "PROFILE_PR_PRIOR"
        }
        return AiProgramReviewSession(
            com.training.trackplanner.data.AiProgramDraft(baseline, current, capture, exercises, runtime, main),
            coachHistory, badmintonHistory, exercises, muscles, canonicalMetadataRepository.coreCatalog(),
            badminton, main, models, rirPolicy, confirmedModelEvidence(confirmedModels), formerDecision
        )
    }

    private fun confirmedModelEvidence(models: Map<String, BCoachV2LoadModelSnapshot>) =
        models.toSortedMap().entries.joinToString("|") { (key, model) -> "$key=${model.sourceVersion}:${model.evidenceIds}" }

    /** Rechecks the evidence snapshot before an accepted B proposal can enter persistence. */
    suspend fun validateAcceptedForPersistence(
        skeleton: GeneratedProgramSkeleton
    ): GeneratedProgramSkeleton {
        val snapshot = BCoachMultiobjectiveProduction.acceptedPersistenceSnapshot(skeleton)
            ?: return skeleton
        val recordedWorkouts = workoutDao.entriesWithSetsUntil(snapshot.cutoff.toString())
        val metadata = org.json.JSONObject(skeleton.planningMetadataJson ?: "{}")
        if (metadata.has("bCoachConfirmedModelEvidence")) {
            val current = BCoachConfirmedLiftModel.snapshots(snapshot.cutoff, recordedWorkouts, repetitionCurves, rirPolicy)
            require(metadata.getString("bCoachConfirmedModelEvidence") == confirmedModelEvidence(current)) {
                "B_COACH_HISTORY_CHANGED_REGENERATE_REQUIRED"
            }
        }
        val history = V22HistoryInput.fromWorkoutHistory(recordedWorkouts)
        val exercises = exerciseDao.allExercises().associateBy(Exercise::stableKey)
        val badmintonCatalog = canonicalMetadataRepository.badmintonObjectiveCatalog()
        val badmintonHistory = V22HistoryInput.badmintonFromWorkoutHistory(
            recordedWorkouts,
            exercises,
            badmintonCatalog,
            canonicalMetadataRepository.runtimeMetadataCatalog()
        )
        val coachHistory = history + V22HistoryInput.sportDrillHistory(
            recordedWorkouts, badmintonCatalog
        )
        val linked = snapshot.sourceProgramStableKey?.let { source ->
            progressionDao?.let { dao ->
                BCoachLinkedExecutionReader.read(
                    sourceProgramStableKey = source,
                    asOf = snapshot.cutoff,
                    workouts = recordedWorkouts,
                    applications = dao.applications(),
                    links = dao.links(),
                    prescriptions = dao.prescriptions()
                )
            }
        }
        val linkedFingerprint = BCoachMultiobjectiveProduction.linkedEvidenceFingerprint(
            snapshot.sourceProgramStableKey,
            linked?.applicationId,
            linked?.duePlannedSets,
            linked?.confirmedSets
        )
        BCoachMultiobjectiveProduction.validateAcceptedForPersistence(
            skeleton = skeleton,
            history = coachHistory,
            badmintonHistory = badmintonHistory,
            exercises = exercises,
            currentLinkedEvidenceFingerprint = linkedFingerprint
        )
        return BCoachMultiobjectiveProduction.markAcceptedAndPersisted(skeleton)
    }
}

internal fun BBalanced12WeekPlan.toSkeleton(
    request: V22GenerationRequest,
    exercises: Map<String, Exercise>,
    sourceWeeks: List<V22Week> = weeks
): GeneratedProgramSkeleton {
    val blockCalendar = request.blockProgram?.let(::BBlockCalendar)
    val calendarWeeks = blockCalendar?.calendarWeeks ?: input.weeks
    val skeletonRequest = ProgramSkeletonRequest(
        name = request.name,
        goal = ProgramGoal.FUNCTIONAL_CONDITIONING,
        weeklyTrainingDays = input.days,
        sessionMinutes = request.sessionMinutes ?: BCoachV2Policy.DEFAULT_SESSION_MINUTES,
        availableEquipment = request.availableEquipment.orEmpty(),
        excludedExerciseText = "",
        badmintonTransferRatio = 0.0,
        sportStrengthRatio = "AUTO",
        periodizationType = ProgramPeriodizationType.AUTO,
        durationWeeks = calendarWeeks
    )
    val focusByBlock = blocks.associate { it.block to it.focus }
    val items = sourceWeeks.flatMap { week ->
        week.sessions.flatMap { session ->
            session.items.mapIndexed { index, item ->
                val sets = item.sets.mapIndexed { setIndex, set ->
                    ProgramSetPrescription(
                        setIndex = setIndex + 1,
                        reps = set.reps ?: 0,
                        weightKg = 0.0,
                        seconds = set.seconds ?: 0,
                        targetRpeMin = null,
                        loadState = ProgramLoadState.USER_CALIBRATION_REQUIRED
                    )
                }
                val reps = sets.map(ProgramSetPrescription::reps).distinct().singleOrNull() ?: 0
                val seconds = sets.map(ProgramSetPrescription::seconds).distinct().singleOrNull() ?: 0
                val focus = focusByBlock.getValue(week.block)
                val calendar = blockCalendar?.slot(
                    week.block - 1,
                    week.week - blocks[week.block - 1].startWeek,
                    session.session
                )
                val calendarWeek = calendar?.week ?: week.week
                val calendarDay = calendar?.day ?: session.session
                ProgramSkeletonItem(
                    localId = "b-w${calendarWeek}-d${calendarDay}-o${index + 1}-${item.stableKey}",
                    weekNumber = calendarWeek,
                    dayOfWeek = calendarDay,
                    orderIndex = index + 1,
                    exerciseStableKey = item.stableKey,
                    exerciseName = item.exercise,
                    category = item.category,
                    restSeconds = exercises[item.stableKey]?.defaultRestSeconds ?: 60,
                    prescription = item.periodizationPreviewNote(),
                    setCount = item.setCount,
                    reps = reps,
                    weightKg = 0.0,
                    seconds = seconds,
                    selectionReason = "B12_BLOCK_${week.block}_FOCUS_${focus.name}",
                    weightSource = "B12_HISTORY_REFERENCE_NOT_APPROVED_LOAD",
                    trainingSlot = ProgramTrainingSlot.FULL_BODY_BADMINTON_SUPPORT.name,
                    dayIntensity = ProgramDayIntensity.MODERATE.name,
                    stableKey = item.stableKey,
                    selectionRole = "${item.role}|B12_FOCUS_${focus.name}",
                    setPrescriptions = sets
                )
            }
        }
    }
    return GeneratedProgramSkeleton(
        suggestedName = request.name,
        durationDays = blockCalendar?.durationDays ?: input.weeks * 7,
        request = skeletonRequest,
        periodizationType = ProgramPeriodizationType.AUTO,
        weekPlans = (1..calendarWeeks).map { calendarWeek ->
            val active = sourceWeeks.lastOrNull { week ->
                val block = blocks[week.block - 1]
                val mapped = blockCalendar?.slot(week.block - 1, week.week - block.startWeek, 1)
                if (blockCalendar == null) week.week == calendarWeek
                else (1..7).any { day ->
                    blockCalendar.slot(week.block - 1, week.week - block.startWeek, day).week == calendarWeek
                }
            }
            val focus = active?.let { focusByBlock.getValue(it.block) }
            com.training.trackplanner.data.ProgramWeekPlan(
                weekIndex = calendarWeek,
                weekType = if (active == null) "B_BLOCK_RECOVERY"
                    else "B_BALANCED_BLOCK_${active.block}_${focus!!.name}",
                volumeMultiplier = 1.0,
                intensityMultiplier = 1.0,
                heavyExposureLimit = 2,
                lowerBodyFatigueLimit = 8.0,
                axialLoadLimit = 2,
                plyometricLimit = 1,
                deloadFlag = false,
                targetRpeMin = 6.0,
                targetRpeMax = 8.5
            )
        },
        items = items,
        weekDaySchedule = (1..calendarWeeks).associateWith { week ->
            items.asSequence().filter { it.weekNumber == week }.mapTo(linkedSetOf()) { it.dayOfWeek }
        },
        warnings = listOf(
            schema,
            "Historical kilograms are references only; every future load remains USER_CALIBRATION_REQUIRED.",
            "Steady blocks may intentionally keep their weekly prescription unchanged.",
            "Initial kilograms must be calibrated by the user, not fabricated from history."
        ) + limitations,
        templateId = if (schema == BBalanced12WeekEngine.SCHEMA) BBalanced12WeekEngine.TEMPLATE_ID
            else "V2_2_B_BALANCED_BLOCK_PROGRAM_V1",
        representativeTemplate = false,
        planningMetadataJson = if (schema == BBalanced12WeekEngine.BLOCK_SCHEMA) {
            org.json.JSONObject(metadataJson).apply {
                val kinds = org.json.JSONObject()
                sourceWeeks.flatMap(V22Week::sessions).flatMap(V22Session::items)
                    .map(V22ExercisePlan::stableKey).distinct().forEach { key ->
                        kinds.put(key, BBlockEquipmentIncrements.kind(key, exercises[key]).name)
                    }
                put("equipmentIncrementKinds", kinds)
                put("prescriptionSteps", org.json.JSONArray(sourceWeeks.flatMap { week ->
                    week.sessions.flatMap { session ->
                        session.items.map { item ->
                            val steps = Regex("LOAD_STEPS=(-?[0-9]+)")
                                .find(item.plannedProgression.orEmpty())?.groupValues?.getOrNull(1)
                                ?.toIntOrNull() ?: 0
                            org.json.JSONObject().put("block", week.block)
                                .put("localWeek", week.week - blocks[week.block - 1].startWeek)
                                .put("session", session.session)
                                .put("stableKey", item.stableKey)
                                .put("loadSteps", steps)
                        }
                    }
                }))
            }.toString()
        } else metadataJson
    )
}

private fun V22ExercisePlan.periodizationPreviewNote(): String {
    val plan = plannedProgression.orEmpty()
    val stage = Regex("B_BLOCK_VOLUME_STEP=(-?[0-9]+)").find(plan)
        ?.groupValues?.getOrNull(1)?.toIntOrNull()
        ?: return "HISTORICAL_REFERENCE_ONLY · USER_CALIBRATION_REQUIRED"
    val applied = Regex("APPLIED_STEPS=([0-9]+)").find(plan)
        ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val loadSteps = Regex("LOAD_STEPS=(-?[0-9]+)").find(plan)
        ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    return when {
        stage == 0 -> "주기화 기준 주차 · 현재 처방 유지"
        applied == 0 -> "주기화 변화 미적용 · 반복·세트·중량 조정 수단을 적용할 수 없음"
        loadSteps != 0 -> "주기화 중량 ${if (loadSteps > 0) "+" else ""}${loadSteps}단계 · 시작 중량 입력 후 실제 중량에 반영"
        else -> "주기화 ${if (stage > 0) "+" else ""}${stage}단계 · 실제 세트·반복 처방에 반영"
    }
}

internal fun V22Plan.toSkeleton(
    request: V22GenerationRequest,
    exercises: Map<String, Exercise>
): GeneratedProgramSkeleton {
    val skeletonRequest = ProgramSkeletonRequest(
        name = request.name,
        goal = ProgramGoal.FUNCTIONAL_CONDITIONING,
        weeklyTrainingDays = request.days,
        sessionMinutes = request.sessionMinutes ?: 0,
        availableEquipment = request.availableEquipment.orEmpty(),
        excludedExerciseText = "",
        badmintonTransferRatio = 0.0,
        sportStrengthRatio = "AUTO",
        periodizationType = ProgramPeriodizationType.AUTO,
        durationWeeks = request.weeks
    )
    val items = weeks.flatMap { week ->
        week.sessions.flatMap { session ->
            session.items.mapIndexed { index, item ->
                val sets = item.sets.mapIndexed { setIndex, set ->
                    ProgramSetPrescription(
                        setIndex = setIndex + 1,
                        reps = set.reps ?: 0,
                        weightKg = set.weightKg ?: 0.0,
                        seconds = set.seconds ?: 0,
                        targetRpeMin = null,
                        loadState = if (set.weightKg != null) {
                            ProgramLoadState.EXPLICIT_LOAD
                        } else {
                            ProgramLoadState.USER_CALIBRATION_REQUIRED
                        }
                    )
                }
                val reps = sets.map(ProgramSetPrescription::reps).distinct().singleOrNull() ?: 0
                val weight = sets.map(ProgramSetPrescription::weightKg).distinct().singleOrNull() ?: 0.0
                val seconds = sets.map(ProgramSetPrescription::seconds).distinct().singleOrNull() ?: 0
                ProgramSkeletonItem(
                    localId = "v22-w${week.week}-d${session.session}-o${index + 1}-${item.stableKey}",
                    weekNumber = week.week,
                    dayOfWeek = session.session,
                    orderIndex = index + 1,
                    exerciseStableKey = item.stableKey,
                    exerciseName = item.exercise,
                    category = item.category,
                    restSeconds = exercises[item.stableKey]?.defaultRestSeconds ?: 60,
                    prescription = "HISTORICAL_REFERENCE_ONLY · REVIEW_REQUIRED_NOT_AUTO_PRESCRIBED",
                    setCount = item.setCount,
                    reps = reps,
                    weightKg = weight,
                    seconds = seconds,
                    selectionReason = "${item.role} · NAME_BASED_ROLE_PROXY_NOT_CANONICAL",
                    weightSource = "V2_2_HISTORICAL_REFERENCE_ONLY",
                    trainingSlot = ProgramTrainingSlot.FULL_BODY_BADMINTON_SUPPORT.name,
                    dayIntensity = ProgramDayIntensity.MODERATE.name,
                    stableKey = item.stableKey,
                    setPrescriptions = sets
                )
            }
        }
    }
    return GeneratedProgramSkeleton(
        suggestedName = request.name,
        durationDays = request.weeks * 7,
        request = skeletonRequest,
        periodizationType = ProgramPeriodizationType.AUTO,
        weekPlans = emptyList(),
        items = items,
        weekDaySchedule = weeks.associate { week -> week.week to week.sessions.mapTo(linkedSetOf(), V22Session::session) },
        warnings = listOf(
            "V2_2_PYTHON_V1_0_PARITY_PORT",
            "Historical RPE remains observation only and is not mapped to target RPE.",
            "Missing historical load is stored as USER_CALIBRATION_REQUIRED."
        ) + limitations,
        templateId = "V2_2_PYTHON_V1_0_${request.mode.name}",
        representativeTemplate = false
    )
}
