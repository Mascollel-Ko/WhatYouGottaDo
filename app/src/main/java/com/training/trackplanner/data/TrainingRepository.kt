package com.training.trackplanner.data

import com.training.trackplanner.data.program.legacy.LegacyAutoGenerationService
import com.training.trackplanner.data.program.legacy.LegacyAutoRequest
import com.training.trackplanner.data.program.legacy.LegacyAutoSkeleton

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.analysis.insight.AiInsightExercise
import com.training.trackplanner.analysis.insight.AiInsightInput
import com.training.trackplanner.analysis.insight.AiInsightSnapshot
import com.training.trackplanner.analysis.insight.AiInsightRequest
import com.training.trackplanner.analysis.coach.CoachingSignalsSummary
import com.training.trackplanner.analysis.core.SystemAnalysisDateProvider
import com.training.trackplanner.analysis.fatigue.DailyFatigueResult
import com.training.trackplanner.analysis.fatigue.HomeTodaySummaryState
import com.training.trackplanner.analysis.lab.weekly.WeeklyAnalysisFeatureSnapshot
import com.training.trackplanner.analysis.readiness.PhaseAwareTodayStatus
import com.training.trackplanner.analysis.readiness.TodayReadinessSummary
import com.training.trackplanner.analysis.strengthperformance.RpeRirPolicy
import com.training.trackplanner.analysis.strengthperformance.StrengthPerformanceRegistry
import com.training.trackplanner.analysis.strengthperformance.curve.RepetitionCurveRegistry
import com.training.trackplanner.analysis.trends.PerformanceTrendSummary
import com.training.trackplanner.analysis.trends.TrendDataPoint
import com.training.trackplanner.analysis.trends.TrendMetricId
import com.training.trackplanner.analysis.trends.WeeklyAnalysisWindow
import com.training.trackplanner.analysis.tissue.TissueCurrentState
import com.training.trackplanner.data.personalized.PersonalizedPlanningAnswers
import com.training.trackplanner.data.personalized.PersonalizedGenerationConstraints
import com.training.trackplanner.data.personalized.PersonalizedPlanningOutcome
import com.training.trackplanner.data.personalized.PersonalizedPlanningPreflight
import com.training.trackplanner.data.personalized.personalizedProgramFingerprint
import com.training.trackplanner.data.v22.V22GeneratedProgram
import com.training.trackplanner.data.v22.V22GenerationRequest
import com.training.trackplanner.data.v22.BCoachMultiobjectiveDecision
import com.training.trackplanner.data.v22.V22ProgramPlanningService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

        private val habitualTrainingIntensityKeys = setOf("LIGHT", "NORMAL", "HARD")
        private val breakCategoryKeys = setOf(
    "NONE",
    "LESS_THAN_1_WEEK",
    "ONE_TO_TWO_WEEKS",
    "THREE_TO_FOUR_WEEKS",
    "FIVE_TO_EIGHT_WEEKS",
    "MORE_THAN_EIGHT_WEEKS"
)
private val breakReasonKeys = setOf("NONE", "SCHEDULE", "FATIGUE", "PAIN_OR_INJURY", "ILLNESS", "OTHER")
private val painAreaKeys = setOf(
    "NONE",
    "NECK",
    "SHOULDER",
    "ELBOW",
    "WRIST_HAND",
    "UPPER_BACK",
    "LOW_BACK",
    "HIP",
    "HAMSTRING",
    "KNEE",
    "CALF_ACHILLES",
    "ANKLE_FOOT",
    "OTHER"
)
private val avoidMovementKeys = setOf(
    "NONE",
    "HEAVY_SQUAT",
    "HEAVY_DEADLIFT",
    "BENCH_OR_PUSH",
    "OVERHEAD_PRESS",
    "JUMP_LANDING",
    "LUNGE_DECELERATION",
    "ROTATION",
    "LONG_BADMINTON",
    "HIGH_INTENSITY_INTERVAL",
    "OTHER"
)
internal val primaryGoalKeys = setOf(
    "BADMINTON_PERFORMANCE",
    "STRENGTH_GAIN",
    "STRENGTH_MAINTENANCE",
    "HYPERTROPHY_PHYSIQUE",
    "RECOVERY_INJURY_PREVENTION",
    "WEIGHT_MANAGEMENT",
    "MIXED"
)

enum class ProgramApplyMode {
    Append,
    Overwrite
}

enum class CalendarConflictMode {
    Append,
    Overwrite
}

data class ProgramApplyConflictSummary(
    val affectedDateCount: Int = 0,
    val existingEntryCount: Int = 0,
    val existingConfirmedSetCount: Int = 0,
    val startDate: String = "",
    val endDate: String = "",
    val newPlannedEntryCount: Int = 0
) {
    val hasExistingEntries: Boolean
        get() = existingEntryCount > 0
}

data class ExerciseDeleteResult(
    val deleted: Boolean,
    val referenced: Boolean
)

internal enum class ProgramDeleteFailurePhase { BACKUP, DATABASE, POST_COMMIT, UNKNOWN }

internal class ProgramDeleteFailure(
    val phase: ProgramDeleteFailurePhase,
    cause: Exception
) : IllegalStateException("Program deletion failed at $phase", cause)

class TrainingRepository internal constructor(
    private val db: TrainingDatabase,
    private val context: Context,
    private val cloudCurrentDiscovery: suspend (CloudAuthSession) -> CloudCurrentBackupMetadata? = { session ->
        val config = CloudBackupConfig.fromBuildConfig()
        CloudCurrentBackupClient(config, UrlConnectionCloudHttpTransport(config.publishableKey)).discover(session)
    }
) {
    internal fun observeCloudBackupState(): Flow<CloudBackupState?> = db.cloudBackupStateDao().observe()
    private val exerciseDao = db.exerciseDao()
    private val workoutDao = db.workoutDao()
    private val programDao = db.programDao()
    private val dailyMetricDao = db.dailyMetricDao()
    private val dailyCheckInDao = db.dailyCheckInDao()
    private val smashSpeedDao = db.smashSpeedDao()
    private val appMetaDao = db.appMetaDao()
    private val exerciseIdentityMigrationIssueDao = db.exerciseIdentityMigrationIssueDao()
    private val dataTransferReportStore = DataTransferReportStore(appMetaDao)
    private val initialUserProfileDao = db.initialUserProfileDao()
    private val runtimeExerciseMetadataDao = db.runtimeExerciseMetadataDao()
    private val exerciseMetadataUserOverrideDao = db.exerciseMetadataUserOverrideDao()
    private val exerciseRoleRelationDao = db.exerciseRoleRelationDao()
    private val strengthPosteriorDao = db.strengthPosteriorDao()
    private val canonicalMetadataRepository = CanonicalExerciseMetadataRepositoryProvider.get(context)
    private val canonicalRuntimeMetadataCatalog = canonicalMetadataRepository.runtimeMetadataCatalog()
    private val canonicalOfiAxisProfiles = canonicalMetadataRepository.ofiAxisProfiles()
    private val canonicalCoreCatalog = canonicalMetadataRepository.coreCatalog()
    private val badmintonObjectiveCatalog = canonicalMetadataRepository.badmintonObjectiveCatalog()
    private val exerciseRoleRelationAssetLoader = ExerciseRoleRelationAssetLoader(context)
    private val legacyExerciseImportMapper = LegacyExerciseImportMapper.fromAssets(context)
    private val strengthPerformanceRegistry = StrengthPerformanceRegistry.fromContext(context)
    private val repetitionCurveRegistry = RepetitionCurveRegistry.fromContext(context)
    private val rpeRirPolicy = RpeRirPolicy.fromContext(context)
    private val workoutSourceIdentityProvider = WorkoutSourceIdentityProvider(
        db = db,
        appMetaDao = appMetaDao,
        workoutDao = workoutDao
    )
    private val exerciseMetadataReconciliationService = ExerciseMetadataReconciliationService(
        context = context,
        db = db,
        exerciseDao = exerciseDao,
        runtimeMetadataDao = runtimeExerciseMetadataDao,
        relationDao = exerciseRoleRelationDao,
        overrideDao = exerciseMetadataUserOverrideDao,
        appMetaDao = appMetaDao,
        canonicalRepository = canonicalMetadataRepository,
        seedExercisesByStableKey = ::seedExercisesByStableKey
    )
    private val strengthPosteriorEventProcessor = StrengthPosteriorEventProcessor(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        dailyCheckInDao = dailyCheckInDao,
        initialUserProfileDao = initialUserProfileDao,
        posteriorDao = strengthPosteriorDao,
        registry = strengthPerformanceRegistry,
        curves = repetitionCurveRegistry,
        rirPolicy = rpeRirPolicy
    )
    private val strengthPosteriorCoordinator = StrengthPosteriorUpdateCoordinator(
        db = db,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        appMetaDao = appMetaDao,
        posteriorDao = strengthPosteriorDao,
        processor = strengthPosteriorEventProcessor
    )
    private val dailyStatusService = DailyStatusService(
        db = db,
        dailyMetricDao = dailyMetricDao,
        dailyCheckInDao = dailyCheckInDao
    )
    private val exerciseMetadataEditorService = ExerciseMetadataEditorService(
        db = db,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        programDao = programDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        exerciseRoleRelationDao = exerciseRoleRelationDao,
        overrideDao = exerciseMetadataUserOverrideDao,
        canonicalMetadataRepository = canonicalMetadataRepository,
        seedExercisesByStableKey = ::seedExercisesByStableKey,
        semanticRevision = {
            ExerciseMetadataRevisionPolicy.project(context, canonicalMetadataRepository)
                .semanticCanonicalMetadataRevision
        }
    )
    private val backupRestorePlanner = BackupRestorePlanner(
        initialUserProfileDao = initialUserProfileDao,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        programDao = programDao,
        dailyMetricDao = dailyMetricDao,
        dailyCheckInDao = dailyCheckInDao,
        smashSpeedDao = smashSpeedDao,
        runtimeMetadataDao = runtimeExerciseMetadataDao,
        relationDao = exerciseRoleRelationDao,
        overrideDao = exerciseMetadataUserOverrideDao,
        appMetaDao = appMetaDao,
        canonicalExercises = ::seedExercisesByStableKey,
        progressionRows = { ProgramProgressionBackup.export(db) },
        semanticRevision = {
            ExerciseMetadataRevisionPolicy.project(context, canonicalMetadataRepository)
                .semanticCanonicalMetadataRevision
        }
    )
    private val backupRestoreImportService = BackupRestoreImportService(
        db = db,
        initialUserProfileDao = initialUserProfileDao,
        exerciseDao = exerciseDao,
        exerciseRoleRelationDao = exerciseRoleRelationDao,
        workoutDao = workoutDao,
        programDao = programDao,
        dailyMetricDao = dailyMetricDao,
        dailyCheckInDao = dailyCheckInDao,
        dailyStatusService = dailyStatusService,
        smashSpeedDao = smashSpeedDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        exerciseMetadataUserOverrideDao = exerciseMetadataUserOverrideDao,
        appMetaDao = appMetaDao,
        workoutSourceIdentityProvider = workoutSourceIdentityProvider,
        strengthPosteriorDao = strengthPosteriorDao,
        strengthPosteriorCoordinator = strengthPosteriorCoordinator,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        canonicalMetadataRepository = canonicalMetadataRepository,
        restorePlanner = backupRestorePlanner,
        seedExercisesByStableKey = ::seedExercisesByStableKey,
        profileFromRows = { rows -> rows.toInitialUserProfile() }
    )
    private val dailyTimeseriesImportService = DailyTimeseriesImportService(
        db = db,
        dailyStatusService = dailyStatusService
    )
    private var pendingBackupRestore: BackupImportService.PreparedRestore? = null
    private var pendingBackupRestorePlan: BackupRestorePlan? = null
    private val readQueryService = RepositoryReadQueryService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        initialUserProfileDao = initialUserProfileDao
    )
    private val performanceTrendSummaryService = PerformanceTrendSummaryService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        initialUserProfileDao = initialUserProfileDao,
        dailyCheckInDao = dailyCheckInDao,
        smashSpeedDao = smashSpeedDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        canonicalCoreCatalog = canonicalCoreCatalog,
        badmintonObjectiveCatalog = badmintonObjectiveCatalog,
        strengthPosteriorDao = strengthPosteriorDao,
        strengthPerformanceRegistry = strengthPerformanceRegistry,
        appMetaDao = appMetaDao,
        canonicalMuscleRoles = canonicalMetadataRepository.muscleRoleResolver(),
        userOverrideDao = exerciseMetadataUserOverrideDao
    )
    private val weeklyAnalysisFeatureSnapshotService = WeeklyAnalysisFeatureSnapshotService(
        context = context,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        initialUserProfileDao = initialUserProfileDao,
        canonicalMetadataRepository = canonicalMetadataRepository,
        userOverrideDao = exerciseMetadataUserOverrideDao
    )
    private val analysisSummaryService = AnalysisSummaryService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        initialUserProfileDao = initialUserProfileDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        canonicalOfiAxisProfiles = canonicalOfiAxisProfiles,
        strengthPosteriorDao = strengthPosteriorDao,
        strengthPerformanceRegistry = strengthPerformanceRegistry,
        appMetaDao = appMetaDao
    )
    private val smashSpeedService = SmashSpeedService(
        smashSpeedDao = smashSpeedDao
    )
    private val calendarRecordService = CalendarRecordService(
        db = db,
        workoutDao = workoutDao,
        workoutSourceIdentityProvider = workoutSourceIdentityProvider,
        strengthPosteriorCoordinator = strengthPosteriorCoordinator
    )
    private val recordMutationService = RecordMutationService(
        db = db,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        appMetaDao = appMetaDao,
        workoutSourceIdentityProvider = workoutSourceIdentityProvider,
        strengthPosteriorCoordinator = strengthPosteriorCoordinator
    )
    private val recordPresentationOrderService = RecordPresentationOrderService(
        db = db,
        workoutDao = workoutDao,
        appMetaDao = appMetaDao
    )
    private val programPlanService = ProgramPlanService(
        db = db,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        programDao = programDao,
        workoutSourceIdentityProvider = workoutSourceIdentityProvider,
        canonicalMetadataRepository = canonicalMetadataRepository,
        prescriptionNoteFormatter = ::noteFromPrescription,
        builtInProgramKeys = { SeedData.programs(context).mapTo(mutableSetOf(), ProgramSeed::key) }
    )
    private val legacyAutoGenerationService = LegacyAutoGenerationService(
        exerciseDao = exerciseDao
    )
    private val v22ProgramPlanningService = V22ProgramPlanningService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        canonicalMetadataRepository = canonicalMetadataRepository,
        bBalancedTaskCatalog = com.training.trackplanner.data.personalized.BBalancedTaskCatalog.fromAssets(context),
        userOverrideDao = exerciseMetadataUserOverrideDao,
        progressionDao = db.programProgressionDao(),
        v2LoadEvidenceReader = com.training.trackplanner.data.v22.BCoachV2LoadEvidenceReader(
            strengthPosteriorDao, strengthPerformanceRegistry, repetitionCurveRegistry,
            initialUserProfileDao
        ),
        rirPolicy = rpeRirPolicy,
        repetitionCurves = repetitionCurveRegistry
    )
    private val linkedSquatNextWeekService = com.training.trackplanner.data.v22.BCoachLinkedSquatNextWeekService(
        db = db,
        evidenceReader = com.training.trackplanner.data.v22.BCoachSquatShadowEvidenceReader(
            strengthPosteriorDao, workoutDao, strengthPerformanceRegistry, repetitionCurveRegistry
        ),
        rirPolicy = rpeRirPolicy,
        curves = repetitionCurveRegistry
    )
    suspend fun inspectBCoachLinkedSquatNextWeek(
        targetEntryId: Long
    ): com.training.trackplanner.data.v22.BCoachLinkedSquatNextWeekProposal =
        withContext(Dispatchers.IO) { linkedSquatNextWeekService.inspect(targetEntryId) }

    suspend fun approveBCoachLinkedSquatNextWeek(
        targetEntryId: Long, expectedFingerprint: String
    ): Boolean = cloudMutation(CloudMutationScope.APPLICATION) {
        linkedSquatNextWeekService.approve(targetEntryId, expectedFingerprint)
    }

    /**
     * Called after a confirmed squat set mutation. Completion of a real applied-program
     * entry triggers exactly one future next-week B-Coach adjustment. The existing
     * inspected evidence fingerprint and all manual-edit protections are rechecked
     * transactionally by the Gate G service. No generic historical squat matching.
     */
    suspend fun progressBCoachAfterConfirmedSquat(
        sourceEntryId: Long
    ): com.training.trackplanner.data.v22.BCoachPostConfirmOutcome = withContext(Dispatchers.IO) {
        val now = LocalDate.now()
        val source = workoutDao.findEntryById(sourceEntryId)
            ?: return@withContext com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(sourceEntryId, "SOURCE_MISSING")
        if (source.exerciseStableKey !in com.training.trackplanner.data.v22.BCoachConfirmedLiftModel.keys) {
            return@withContext com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(sourceEntryId, "UNSUPPORTED_LIFT")
        }
        if (db.programProgressionDao().link(sourceEntryId) == null) {
            return@withContext com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(sourceEntryId, "SOURCE_NOT_PROGRAM_LINKED")
        }
        val sets = workoutDao.setsForEntry(sourceEntryId)
        if (sets.isEmpty() || sets.any { !it.confirmed }) {
            return@withContext com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(
                sourceEntryId, "WAITING_FOR_CONFIRMED_RPE_SETS"
            )
        }
        val links = db.programProgressionDao().links()
        val records = workoutDao.allEntriesWithSets()
        val target = com.training.trackplanner.data.v22.BCoachPostConfirmLinkResolver.resolve(
            sourceEntryId = sourceEntryId, asOf = now, records = records, links = links
        )
        fun outcome(status: String, detail: String? = null) =
            com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(
                sourceEntryId = sourceEntryId, status = status,
                targetEntryId = target.targetEntryId, detail = detail
            )
        if (target.status != "LINKED_FUTURE_TARGET_READY") {
            return@withContext outcome(target.status)
        }
        // The raw confirmation has already committed. Bring the canonical posterior up
        // to that committed revision before asking the Gate F RPE/e1RM comparator.
        try {
            strengthPosteriorCoordinator.ensureCurrentRevision()
        } catch (failure: kotlinx.coroutines.CancellationException) {
            throw failure
        } catch (failure: Exception) {
            // The posterior is a secondary signal. The observed-only fallback in
            // the linked squat service can still evaluate actual confirmed sets
            // without pretending that a posterior was successfully computed.
            android.util.Log.e("BCoachGateH", "Posterior unavailable; inspect observed-only evidence", failure)
        }
        val futureId = checkNotNull(target.targetEntryId)
        val proposal = linkedSquatNextWeekService.inspect(futureId, now)
        if (!proposal.canApply || proposal.sourceEntryId != sourceEntryId) {
            return@withContext outcome(
                if (proposal.canApply) "SOURCE_LINK_MISMATCH" else proposal.status
            )
        }
        // No silent overwrites of modified plans: approve rechecks the fingerprint,
        // original prescription, all confirmed flags and prior explicit decisions.
        val didApply = cloudMutation(CloudMutationScope.APPLICATION) {
            linkedSquatNextWeekService.approve(
                targetEntryId = futureId,
                expectedFingerprint = checkNotNull(proposal.evidenceFingerprint),
                asOf = now,
                automaticallyAfterConfirm = true
            )
        }
        if (!didApply) return@withContext outcome("STALE_OR_EDITED_TARGET")
        com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(
            sourceEntryId = sourceEntryId,
            status = "NEXT_LINKED_UPDATED",
            targetEntryId = futureId,
            nextLoadKg = proposal.proposedLoadKg,
            nextReps = proposal.proposedReps,
            nextSets = proposal.proposedSets,
            selectedAction = proposal.selectedAction,
            loadsBySetIndex = proposal.loadsBySetIndex,
            repsBySetIndex = proposal.repsBySetIndex,
            omittedSetIndex = proposal.omittedSetIndex
        )
    }

    private val programProgressionService = ProgramProgressionService(db) {
        connectiveTissueAnalysisService.build(System.currentTimeMillis()).loadUnits
            .filter { it.status in setOf(com.training.trackplanner.analysis.tissue.TissueCanonicalStatus.HIGH, com.training.trackplanner.analysis.tissue.TissueCanonicalStatus.VERY_HIGH) }
            .flatMap { it.contributors.map { contributor -> contributor.exerciseStableKey } }.toSet()
    }
    val progressionTracks = db.programProgressionDao().observeTracks()
    suspend fun programEditorSnapshot(programId: Long): ProgramEditorSnapshot = withContext(Dispatchers.IO) {
        db.withTransaction {
            val program = requireNotNull(db.programDao().findProgram(programId))
            val items = db.programDao().itemsForProgram(programId)
            ProgramEditorSnapshot(program, items, db.programDao().programItemSetsForProgram(programId),
                db.programProgressionDao().items().filter { binding -> items.any { it.id == binding.programItemId } },
                db.programProgressionDao().tracks().filter { it.programStableKey == program.stableKey })
        }
    }
    suspend fun progressionDraftContext(): ProgressionDraftContext = withContext(Dispatchers.IO) {
        db.withTransaction {
            val roles = exerciseRoleRelationDao.allTrainingRoles().groupBy { it.exerciseStableKey }
            val metadata = runtimeExerciseMetadataDao.all().associate { it.stableKey to it.toRuntimeMetadata() }
            val eligible = exerciseDao.allExercises().filter { progressionEligible(it,
                roles[it.stableKey].orEmpty().mapTo(mutableSetOf()) { row -> row.trainingRoleCode }, metadata[it.stableKey]) }
            val history = workoutDao.entriesWithSetsUntil(java.time.LocalDate.now().toString()).groupBy { it.entry.exerciseStableKey }
            ProgressionDraftContext(eligible.mapTo(mutableSetOf()) { it.stableKey }, eligible.mapNotNull { exercise ->
                canonicalProgressionOneRm(exercise, history[exercise.stableKey].orEmpty(), metadata[exercise.stableKey])?.let { exercise.stableKey to it }
            }.toMap())
        }
    }
    val progressionItems = db.programProgressionDao().observeItems()
    val programWorkoutLinks = db.programProgressionDao().observeLinks()
    val appliedWorkoutEntries = workoutDao.observeAllEntries()
    val progressionSuggestions = db.programProgressionDao().observeSuggestions()
    val programPrescriptions = db.programProgressionDao().observePrescriptions()
    suspend fun refreshProgression() = withContext(Dispatchers.IO) { programProgressionService.refresh() }
    suspend fun configureProgression(itemId: Long, linkMode: ProgressionLinkMode, trackId: String?, role: ProgressionRole, mode: ProgressionMode, rule: ProgressionRule) = cloudMutation(CloudMutationScope.PROGRAMS) {
        programProgressionService.configure(itemId, linkMode, trackId, role, mode, rule)
    }
    suspend fun resolveProgression(id: String, resolution: ProgressionResolution, kg: Double?): Boolean = cloudMutation(CloudMutationScope.PROGRAMS) {
        programProgressionService.resolve(id, resolution, kg)
    }
    private val personalizedProgramPlanningService = PersonalizedProgramPlanningService(
        persistUserState = { mutation -> db.withCloudRevision(CloudMutationScope.PORTABLE_META, mutation) },
        performancePrescriptions = com.training.trackplanner.data.personalized.PerformancePrescriptionResolver.fromCanonicalPrograms(SeedData.programs(context)),
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        programDao = programDao,
        programProgressionDao = db.programProgressionDao(),
        profileDao = initialUserProfileDao,
        appMetaDao = appMetaDao,
        badmintonCatalog = badmintonObjectiveCatalog,
        dailyMetricDao = dailyMetricDao,
        dailyCheckInDao = dailyCheckInDao,
        strengthPosteriorDao = strengthPosteriorDao,
        strengthPerformanceRegistry = strengthPerformanceRegistry,
        repetitionCurveRegistry = repetitionCurveRegistry,
        rpeRirPolicy = rpeRirPolicy,
        canonicalOfiAxisProfiles = canonicalOfiAxisProfiles,
        physicalQualityCatalog = canonicalMetadataRepository.physicalQualityCatalog(),
        canonicalMovementRelations = canonicalMetadataRepository.movementRelations(),
        canonicalCoreCatalog = canonicalCoreCatalog,
        canonicalMuscleRoles = canonicalMetadataRepository.muscleRoleResolver(),
        userMuscleOverrideDao = exerciseMetadataUserOverrideDao,
        reviewedCanonicalStableKeys = canonicalMetadataRepository.identities().mapTo(linkedSetOf()) { it.stableKey },
        exerciseRoleRelationDao = exerciseRoleRelationDao,
        tissueStateProvider = { cutoff ->
            val endOfDay = cutoff.plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
            connectiveTissueAnalysisService.build(endOfDay)
        },
        tissueProjectionProvider = { cutoff -> connectiveTissueAnalysisService.planProjection(cutoff) }
    )
    private val dailyReadinessInputService = DailyReadinessInputService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        initialUserProfileDao = initialUserProfileDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        dailyStatusService = dailyStatusService,
        canonicalMuscleRoles = canonicalMetadataRepository.muscleRoleResolver(),
        userOverrideDao = exerciseMetadataUserOverrideDao
    )
    private val todayStatusSummaryService = TodayStatusSummaryService(
        dailyReadinessInputService = dailyReadinessInputService
    )
    private val homeSummaryService = HomeSummaryService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        initialUserProfileDao = initialUserProfileDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        canonicalOfiAxisProfiles = canonicalOfiAxisProfiles
    )
    private val coachingSignalsSummaryService = CoachingSignalsSummaryService(
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        dailyStatusService = dailyStatusService
    )
    private val connectiveTissueAnalysisService = ConnectiveTissueAnalysisService(
        context = context,
        exerciseDao = exerciseDao,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        initialUserProfileDao = initialUserProfileDao,
        dailyCheckInDao = dailyCheckInDao
    )

    val exercises: Flow<List<Exercise>> = readQueryService.exercises
    val programs: Flow<List<TrainingProgram>> = programPlanService.programs
    val analysisStats: Flow<AnalysisStats> = readQueryService.analysisStats
    val initialUserProfile: Flow<InitialUserProfile?> = readQueryService.initialUserProfile

    fun observeCheckInForDate(date: String): Flow<DailyCheckIn?> =
        dailyStatusService.observeCheckInForDate(date)

    fun observeRecentCheckIns(startDate: String, endDate: String): Flow<List<DailyCheckIn>> =
        dailyStatusService.observeRecentCheckIns(startDate, endDate)

    fun observeSmashSpeedsForDate(date: String): Flow<List<SmashSpeedRecord>> =
        smashSpeedService.observeForDate(date)

    private suspend fun <T> cloudMutation(scope: CloudMutationScope, mutation: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
            val result = db.withCloudRevision(scope, mutation)
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfChanged(beforeRevision)
            result
        }

    private suspend fun scheduleAutomaticCloudBackupIfChanged(beforeRevision: Long) {
        val state = db.cloudBackupStateDao().getOrCreate()
        if (state.cloudBackupPending && state.localRevision > beforeRevision) {
            CloudBackupScheduler.scheduleIfPending(context, db)
        }
    }

    private suspend fun scheduleAutomaticCloudBackupIfPending() {
        CloudBackupScheduler.scheduleIfPending(context, db)
    }

    suspend fun addSmashSpeed(date: String, speedKmh: Double, note: String? = null) = cloudMutation(CloudMutationScope.SMASH) {
        smashSpeedService.add(date, speedKmh, note)
    }

    suspend fun deleteSmashSpeed(recordId: Long) = cloudMutation(CloudMutationScope.SMASH) {
        smashSpeedService.delete(recordId)
    }

    suspend fun checkInForDate(date: String): DailyCheckIn? =
        dailyStatusService.checkInForDate(date)

    suspend fun recentCheckIns(startDate: String, endDate: String): List<DailyCheckIn> =
        dailyStatusService.recentCheckIns(startDate, endDate)

    suspend fun upsertDailyCheckIn(checkIn: DailyCheckIn) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        dailyStatusService.upsertDailyCheckIn(checkIn)
        LocalRecoveryScheduler.schedule(context)
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun fillSleepHoursIfEmpty(date: String, hours: Double): Boolean = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val changed = dailyStatusService.fillSleepHoursIfEmpty(date, hours)
        if (changed) {
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        }
        changed
    }

    suspend fun replaceSleepHoursFromWatch(date: String, hours: Double): Boolean = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val changed = dailyStatusService.replaceSleepHoursFromWatch(date, hours)
        if (changed) {
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        }
        changed
    }

    suspend fun applyWatchDurationIfUnchanged(
        entryId: Long, setId: Long, expectedSeconds: Int, newSeconds: Int
    ): RecordSetMutationResult? = withContext(Dispatchers.IO) {
        if (newSeconds <= 0 || newSeconds > 24 * 3600) return@withContext null
        val original = db.workoutDao().findSetById(setId) ?: return@withContext null
        if (original.entryId != entryId || original.seconds != expectedSeconds) return@withContext null
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val result = recordMutationService.updateSet(
            original.copy(seconds = newSeconds).edit(RecordSetField.DURATION)
        ) ?: return@withContext null
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        result.takeIf { it.derivedAnalysisDirty }
    }

    suspend fun deleteDailyCheckIn(date: String) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        dailyStatusService.deleteDailyCheckIn(date)
        LocalRecoveryScheduler.schedule(context)
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun todayReadinessSummary(): TodayReadinessSummary =
        todayStatusSummaryService.todayReadinessSummary()

    suspend fun phaseAwareTodayStatus(): PhaseAwareTodayStatus =
        todayStatusSummaryService.phaseAwareTodayStatus()

    suspend fun homeTodaySummary(todayStatus: PhaseAwareTodayStatus? = null): HomeTodaySummaryState =
        homeSummaryService.build(todayStatus)

    /** On-demand capture of the same authorities used by the analysis screens. */
    internal val aiPlan by lazy {
        AiPlanStore(db, canonicalMetadataRepository, strengthPerformanceRegistry,
            workoutSourceIdentityProvider, ::resolvedRuntimeMetadataCatalog, ::aiInsightSnapshot)
    }

    internal suspend fun aiInsightSnapshot(
        request: AiInsightRequest
    ): AiInsightSnapshot = withContext(Dispatchers.IO) {
        val progression = db.programProgressionDao()
        val cutoff = request.endDate.toString()
        val input = db.withTransaction {
            val workouts = workoutDao.entriesWithSetsUntil(cutoff)
            val knownExercises = exerciseDao.allExercises().associateBy(Exercise::stableKey)
            val exerciseKeys = workouts.map { it.entry.exerciseStableKey }.distinct()
            val custom = exerciseKeys.mapNotNull(knownExercises::get).filter(Exercise::isCustom)
            val customRuntime = if (custom.isEmpty()) RuntimeExerciseMetadataCatalog.EMPTY
                else resolvedRuntimeMetadataCatalog(custom)
            val muscleRoles = if (request.includes(AiInsightDomain.STRENGTH) || custom.isNotEmpty()) {
                canonicalMetadataRepository.muscleRoleResolver().withUserOverrides(db.exerciseMetadataUserOverrideDao().all())
            } else null
            AiInsightInput(
                workouts = workouts,
                exercises = exerciseKeys.associateWith { key ->
                    val approvedName = knownExercises[key]?.takeUnless(Exercise::isCustom)
                        ?.let { canonicalMetadataRepository.identity(key)?.exerciseName }
                    val target = strengthPerformanceRegistry.directTarget(key)
                    val semantics = target?.loadSemantics
                        ?: strengthPerformanceRegistry.proxyLoadings(key).map { it.loadSemantics }.distinct().singleOrNull()
                    val lookup = muscleRoles?.lookup(key, isCustom = knownExercises[key]?.isCustom == true)
                    fun roles(role: CanonicalMuscleRole): List<String> =
                        lookup?.forRole(role).orEmpty().map { it.muscleCode }.distinct().sorted()
                    AiInsightExercise(approvedName, semantics, roles(CanonicalMuscleRole.PRIMARY),
                        roles(CanonicalMuscleRole.SECONDARY), canonicalStrengthTarget = target != null,
                        canonicalBadmintonDrill = badmintonObjectiveCatalog.relations(key).any {
                            it.transferLevel.coefficient > 0.0
                        }, customMetadata = knownExercises[key]?.takeIf(Exercise::isCustom)?.let { item ->
                            customRuntime.resolve(item)?.let { AiCustomExerciseDetails.from(item, it) }
                        })
                },
                trend = performanceTrendSummaryService.build(today = request.endDate,
                    insightStrengthWeeks = AiInsightSnapshot.STRENGTH_INPUT_WEEKS),
                fatigue = if (request.includes(AiInsightDomain.FATIGUE) || request.includes(AiInsightDomain.BADMINTON)) {
                    analysisSummaryService.fatigueAnalysisHistory(today = request.endDate)
                } else emptyList(),
                tissue = if (request.includes(AiInsightDomain.TISSUE)) {
                    connectiveTissueAnalysisService.build(request.referenceTime.toEpochMilli(), request.zone)
                } else null,
                goal = initialUserProfileDao.profile()?.primaryGoal?.takeIf { it in primaryGoalKeys && it != "MIXED" },
                checkIns = dailyCheckInDao.between(request.endDate.minusDays(364).toString(), cutoff),
                links = if (request.includes(AiInsightDomain.PLAN)) {
                    val applications = progression.applications().filter { it.appliedAt <= request.referenceTime.toEpochMilli() }
                        .map { it.id }.toSet()
                    progression.links().filter { it.applicationId in applications }
                } else emptyList(),
                prescriptions = if (request.includes(AiInsightDomain.PLAN)) progression.prescriptions() else emptyList(),
                suggestions = progression.suggestions(),
                programs = db.programDao().allPrograms()
            )
        }
        AiInsightSnapshot.build(request, input)
    }

    suspend fun fatigueAnalysisHistory(days: Int = 28 * 7): List<DailyFatigueResult> =
        withContext(Dispatchers.IO) {
            analysisSummaryService.fatigueAnalysisHistory(days)
        }

    suspend fun calendarOfiByDate(startDate: String, endDate: String): Map<String, Int> =
        withContext(Dispatchers.IO) {
            analysisSummaryService.calendarOfiByDate(startDate, endDate)
        }

    suspend fun performanceTrendSummary(): PerformanceTrendSummary = withContext(Dispatchers.IO) {
        performanceTrendSummaryService.build()
    }

    internal suspend fun weeklyAnalysisFeatureSnapshot(
        sourceRevision: Long
    ): WeeklyAnalysisFeatureSnapshot = withContext(Dispatchers.IO) {
        val fullHistorySeries = performanceTrendSummaryService.build(WeeklyAnalysisWindow.FULL_HISTORY).metricSeries
        weeklyAnalysisFeatureSnapshotService.build(fullHistorySeries, sourceRevision)
    }

    suspend fun rebuildStrengthAnalysisFromRawHistory(): PerformanceTrendSummary = withContext(Dispatchers.IO) {
        strengthPosteriorCoordinator.scheduleDerivedResetRebuild()
        strengthPosteriorCoordinator.ensureCurrentRevision()
        performanceTrendSummaryService.build()
    }

    suspend fun connectiveTissueState(): TissueCurrentState = withContext(Dispatchers.IO) {
        connectiveTissueAnalysisService.build()
    }

    suspend fun coachingSignalsSummary(
        history: List<DailyFatigueResult>
    ): CoachingSignalsSummary =
        coachingSignalsSummaryService.build(history)

    fun entriesForDate(date: String): Flow<List<WorkoutEntryWithSets>> =
        readQueryService.entriesForDate(date)

    /**
     * Shared conservative reconciliation for legacy orphans, idempotent on launch
     * and before every local/manual/cloud backup. Only derived progression graph
     * tables are pruned; raw workout records are never changed.
     */
    internal suspend fun reconcileProgressionOrphans(): ProgramProgressionOrphanCleanup.Result =
        withContext(Dispatchers.IO) {
            val previousRevision = db.cloudBackupStateDao().getOrCreate().localRevision
            val result = db.withCloudRevision(CloudMutationScope.PROGRESSION_ORPHANS) {
                ProgramProgressionOrphanCleanup.pruneInTransaction(db)
            }
            if (result.removed > 0) {
                LocalRecoveryScheduler.schedule(context)
                scheduleAutomaticCloudBackupIfChanged(previousRevision)
            }
            result
        }

    private suspend fun pruneProgressionBeforeBackup(): ProgramProgressionOrphanCleanup.Result =
        db.withCloudRevision(CloudMutationScope.PROGRESSION_ORPHANS) {
            ProgramProgressionOrphanCleanup.pruneInTransaction(db)
        }

    suspend fun exportRecordsBackup(
        uri: Uri,
        onReportChanged: (DataTransferReport) -> Unit = {}
    ): RecordCsvTransferResult = withContext(Dispatchers.IO) {
        reconcileProgressionOrphans()
        backupExportService().export(uri, onReportChanged)
    }

    /** Current canonical payload, without a user-selected Uri or any Cloud lineage. */
    internal suspend fun canonicalRecordsBackup(exportedAt: Long = System.currentTimeMillis()): CanonicalBackupContent =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                pruneProgressionBeforeBackup()
                backupExportService().buildCanonicalBackup(exportedAt = exportedAt)
            }
        }

    internal suspend fun uploadCloudBackup(
        session: CloudAuthSession,
        config: CloudBackupConfig = CloudBackupConfig.fromBuildConfig(),
        http: CloudHttpTransport = UrlConnectionCloudHttpTransport(),
        now: Long = System.currentTimeMillis(),
        automatic: Boolean = false,
        expectedCloudCurrentForLocalWins: String? = null
    ): CloudBackupUploadResult = withContext(Dispatchers.IO) {
        if (!automatic) CloudBackupScheduler.cancel(context)
        try {
            CloudBackupRuntimeMutex.withLock {
                // CloudBackupClient captures localRevision BEFORE asking for CSV.
                // Prune first, so cleanup belongs to the uploaded revision.
                // Do not enqueue a second backup while this upload owns
                // CloudBackupRuntimeMutex. The cleanup revision is included in
                // the snapshot obtained immediately below.
                pruneProgressionBeforeBackup()
                val result = CloudBackupClient(
                    db = db,
                    canonicalBackup = { canonicalRecordsBackup() },
                    config = config,
                    http = http
                ).uploadNow(session, now, expectedCloudCurrentForLocalWins)
                scheduleAutomaticCloudBackupIfPending()
                result
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            // The automatic worker classifies the failure and lets WorkManager apply retry
            // backoff. Do not enqueue a replacement here: doing so would turn permanent
            // account/configuration failures into a retry loop.
            throw error
        }
    }

    /** Always query the server, not lastSuccessfulBackupId from an older device state. */
    internal suspend fun discoverCloudCurrentFresh(session: CloudAuthSession): CloudCurrentBackupMetadata? =
        withContext(Dispatchers.IO) { cloudCurrentDiscovery(session) }

    /** LOCAL_WINS is a user-confirmed CAS operation. The Cloud CURRENT recorded
     * in the confirmation UI must still be CURRENT at server promotion time. */
    internal suspend fun replaceCloudCurrentWithLocal(
        session: CloudAuthSession, expectedCloudCurrentId: String
    ): CloudBackupUploadResult {
        check(java.util.UUID.fromString(expectedCloudCurrentId).toString() == expectedCloudCurrentId)
        return uploadCloudBackup(session, expectedCloudCurrentForLocalWins = expectedCloudCurrentId)
    }

    /** CLOUD_WINS is full replacement, not the generic date-by-date CSV import.
     * The caller must first save a verified external CSV archive. Both previous
     * local data and its cloud lineage are also protected by Local Recovery. */
    internal suspend fun replaceLocalWithCloudCurrent(
        session: CloudAuthSession, expectedCloudCurrentId: String
    ) = withContext(Dispatchers.IO) {
        CloudBackupScheduler.cancel(context)
        CloudBackupRuntimeMutex.withLock {
            withLocalDataGate {
                val remote = cloudCurrentDiscovery(session)
                    ?: error("NO_CLOUD_BACKUP")
                check(remote.backupId == expectedCloudCurrentId) { "CURRENT_CHANGED" }
                val downloaded = downloadCloudBackup(session, expectedCloudCurrentId)
                check(downloaded.metadata.status == "CURRENT") { "CURRENT_CHANGED" }
                val data = preflightRecovery(downloaded.csv)
                // Don't replace local data if CURRENT changed during download/preflight.
                check(cloudCurrentDiscovery(session)?.backupId == expectedCloudCurrentId) {
                    "CURRENT_CHANGED"
                }
                localRecovery.protect(RecoveryTrigger.BEFORE_CONFLICT_CLOUD_RESTORE) {
                    db.withTransaction {
                        val state = db.cloudBackupStateDao().getOrCreate()
                        check(state.accountUserId == null ||
                            state.accountUserId.equals(session.userId, ignoreCase = true)) {
                            "ACCOUNT_ARCHIVE_REQUIRED"
                        }
                        applyLocalRecovery(data)
                        check(db.cloudBackupStateDao().adoptVerifiedCloudCurrent(
                            session.userId, expectedCloudCurrentId, System.currentTimeMillis()
                        ) == 1) { "CLOUD_ADOPTION_FAILED" }
                    }
                }
                LocalRecoveryScheduler.schedule(context)
            }
        }
    }

    /** Startup/resume reconciliation. It only schedules an outstanding safe obligation. */
    internal suspend fun reconcileAutomaticCloudBackup(session: CloudAuthSession? = null): Boolean =
        withContext(Dispatchers.IO) {
            val state = db.cloudBackupStateDao().getOrCreate()
            if (!state.cloudBackupPending || !state.cloudBackupEnabled) return@withContext false
            val verified = session ?: CloudAuthRepository(context).refreshIfNeeded()
                ?: return@withContext false
            val account = runCatching { cloudAccountEntrySnapshot(verified) }
                .getOrElse { return@withContext false }
            val action = CloudAccountEntryClassifier.classify(account, verified.userId)
            if (action !in setOf(
                    CloudAccountEntryAction.ENABLE_CLOUD,
                    CloudAccountEntryAction.ADOPT_GUEST_LOCAL_DATA,
                    CloudAccountEntryAction.RESUME_SAME_ACCOUNT
                )
            ) return@withContext false
            CloudBackupScheduler.scheduleIfPending(context, db)
            true
        }

    internal suspend fun setCloudBackupEnabled(enabled: Boolean, userId: String): Boolean =
        withContext(Dispatchers.IO) {
            val changed = db.withTransaction {
                val state = db.cloudBackupStateDao().getOrCreate()
                if (!state.accountUserId.equals(userId, ignoreCase = true)) return@withTransaction false
                db.cloudBackupStateDao().setEnabledForAccount(userId, enabled)
                true
            }
            if (changed && enabled) reconcileAutomaticCloudBackup()
            changed
        }

    internal suspend fun cloudAccountEntrySnapshot(
        session: CloudAuthSession? = null
    ): CloudAccountEntrySnapshot = withContext(Dispatchers.IO) {
        val state = db.cloudBackupStateDao().getOrCreate()
        val hasMeaningfulLocalData = initialUserProfileDao.profile() != null ||
            workoutDao.allEntries().isNotEmpty() || programDao.countPrograms() > 0
        val locallyAcknowledgedBackupId = state.lastSuccessfulBackupId
        val discovered = if (locallyAcknowledgedBackupId == null && session != null) {
            // A missing local acknowledgement is not evidence that the user's Cloud is empty.
            // Query the authenticated account before any bind/upload/restore decision.
            cloudCurrentDiscovery(session)
        } else {
            null
        }
        CloudAccountEntrySnapshot(
            hasMeaningfulLocalData = hasMeaningfulLocalData,
            boundUserId = state.accountUserId,
            cloudCurrentExists = locallyAcknowledgedBackupId != null || discovered != null,
            cloudCurrentBackupId = locallyAcknowledgedBackupId ?: discovered?.backupId,
            cloudCurrentKnown = locallyAcknowledgedBackupId != null || session != null
        )
    }

    internal suspend fun discoverCloudCurrent(
        session: CloudAuthSession
    ): CloudCurrentBackupMetadata? = withContext(Dispatchers.IO) {
        val state = db.cloudBackupStateDao().getOrCreate()
        state.lastSuccessfulBackupId?.let { backupId ->
            CloudCurrentBackupMetadata(backupId = backupId)
        } ?: cloudCurrentDiscovery(session)
    }

    /** Bind only the safe A-without-Cloud, B-without-Cloud, and C login outcomes. */
    internal suspend fun bindCloudAccountIfSafe(userId: String) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val stateDao = db.cloudBackupStateDao()
            val state = stateDao.getOrCreate()
            if (state.accountUserId == null) {
                stateDao.bindAccount(userId)
            } else if (state.accountUserId.equals(userId, ignoreCase = true)) {
                // Preserve an explicit Cloud Backup OFF choice across logout/login. The
                // foreground setting path calls setCloudBackupEnabled(true) when re-enabled.
            }
        }
    }

    internal suspend fun downloadCloudBackup(
        session: CloudAuthSession,
        backupId: String,
        config: CloudBackupConfig = CloudBackupConfig.fromBuildConfig(),
        http: CloudHttpTransport = UrlConnectionCloudHttpTransport(),
        download: CloudDownloadTransport = UrlConnectionCloudDownloadTransport()
    ): CloudBackupDownloadResult = CloudBackupDownloadClient(
        config = config,
        postTransport = http,
        downloadTransport = download
    ).download(session, backupId)

    private fun backupExportService() = BackupExportService(
        context = context,
        workoutDao = workoutDao,
        dailyMetricDao = dailyMetricDao,
        dailyCheckInDao = dailyCheckInDao,
        smashSpeedDao = smashSpeedDao,
        exerciseDao = exerciseDao,
        exerciseRoleRelationDao = exerciseRoleRelationDao,
        initialUserProfileDao = initialUserProfileDao,
        runtimeExerciseMetadataDao = runtimeExerciseMetadataDao,
        exerciseMetadataUserOverrideDao = exerciseMetadataUserOverrideDao,
        appMetaDao = appMetaDao,
        strengthPosteriorDao = strengthPosteriorDao,
        programDao = programDao,
        exerciseIdentityMigrationIssueDao = exerciseIdentityMigrationIssueDao,
        canonicalRuntimeMetadataCatalog = canonicalRuntimeMetadataCatalog,
        canonicalMetadataRepository = canonicalMetadataRepository,
        workoutSourceIdentityProvider = workoutSourceIdentityProvider,
        reportStore = dataTransferReportStore,
        appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
        progressionRows = { ProgramProgressionBackup.export(db) }
    )

    suspend fun latestDataTransferReport(): DataTransferReport? = withContext(Dispatchers.IO) {
        dataTransferReportStore.latest()
    }

    suspend fun recentDataTransferReports(): List<DataTransferReport> = withContext(Dispatchers.IO) {
        dataTransferReportStore.recent()
    }

    suspend fun saveDataTransferReport(uri: Uri, report: DataTransferReport) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(report.detailText())
        } ?: error("진단 보고서 파일을 열 수 없습니다.")
    }

    suspend fun importRecordsBackup(
        uri: Uri,
        onReportChanged: (DataTransferReport) -> Unit = {}
    ): RecordCsvTransferResult = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: throw DataTransferFormatException(
                DataTransferDiagnosticCodes.RESTORE_MANIFEST_INVALID,
                "The restore file is empty or unavailable."
            )
        val service = backupImportService()
        when (RecordCsvBackupRestore.parse(text)) {
            is RecordCsvImportData.DailyTimeseries -> service.import(context, uri, onReportChanged)
            is RecordCsvImportData.Restore -> {
                // Validate first without touching Room. Canonical export performs the
                // same infrastructure normalization; repeat the non-mutating plan
                // after that normalization so recovery creation cannot invalidate it.
                service.prepare(context, uri)
                workoutSourceIdentityProvider.backfillMissingWorkoutSourceIds()
                val prepared = service.prepare(context, uri)
                val plan = service.plan(
                    prepared,
                    WorkoutRestoreMode.APPEND_TO_CURRENT,
                    ExerciseListRestoreMode.PRESERVE_CURRENT_ACTIVE_EXERCISES
                )
                service.execute(prepared, plan, onReportChanged)
            }
        }
    }

    suspend fun prepareRecordsRestore(uri: Uri): BackupRestorePreparation = withContext(Dispatchers.IO) {
        cancelPendingRecordsRestore()
        // A malformed or contradictory backup must not cause even infrastructure writes.
        backupImportService().prepare(context, uri)
        workoutSourceIdentityProvider.backfillMissingWorkoutSourceIds()
        val prepared = backupImportService().prepare(context, uri)
        pendingBackupRestore = prepared
        BackupRestorePreparation(
            hasOverlappingWorkoutDates = prepared.prepared.overlappingDates.isNotEmpty(),
            impact = prepared.prepared.baseImpact
        )
    }

    /** Prepare a verified Cloud canonical payload through the same parser, canonicalizer,
     * planner and protected-restore path used by manual file import. */
    internal suspend fun prepareRecordsRestoreText(
        text: String,
        fileDisplayName: String = "cloud-backup.csv"
    ): BackupRestorePreparation = withContext(Dispatchers.IO) {
        cancelPendingRecordsRestore()
        backupImportService().prepareText(text, fileDisplayName)
        workoutSourceIdentityProvider.backfillMissingWorkoutSourceIds()
        val prepared = backupImportService().prepareText(text, fileDisplayName)
        pendingBackupRestore = prepared
        BackupRestorePreparation(
            hasOverlappingWorkoutDates = prepared.prepared.overlappingDates.isNotEmpty(),
            impact = prepared.prepared.baseImpact
        )
    }

    suspend fun planRecordsRestore(
        workoutMode: WorkoutRestoreMode,
        exerciseMode: ExerciseListRestoreMode
    ): BackupRestoreImpact = withContext(Dispatchers.IO) {
        val prepared = checkNotNull(pendingBackupRestore) { "No prepared backup restore is pending." }
        val plan = backupImportService().plan(prepared, workoutMode, exerciseMode)
        pendingBackupRestorePlan = plan
        plan.impact
    }

    suspend fun confirmRecordsRestore(
        onReportChanged: (DataTransferReport) -> Unit = {}
    ): RecordCsvTransferResult = withContext(Dispatchers.IO) {
        val prepared = checkNotNull(pendingBackupRestore) { "No prepared backup restore is pending." }
        val plan = checkNotNull(pendingBackupRestorePlan) { "No confirmed backup restore plan is pending." }
        try {
            backupImportService().execute(prepared, plan, onReportChanged)
        } finally {
            cancelPendingRecordsRestore()
        }
    }

    fun cancelPendingRecordsRestore() {
        pendingBackupRestore = null
        pendingBackupRestorePlan = null
    }

    internal val localRecovery: LocalRecoveryService by lazy {
        LocalRecoveryService(db, LocalRecoveryStore(
            java.io.File(context.noBackupFilesDir, "recovery"), ::preflightRecovery
        ), { time ->
            pruneProgressionBeforeBackup()
            backupExportService().buildCanonicalBackup(exportedAt = time)
        }, ::applyLocalRecovery)
    }

    /** Creates the one valid previous-state snapshot after canonical preflight. */
    internal suspend fun createLocalRecoverySnapshot(): ValidatedLocalRecovery = localRecovery.snapshot()

    /** Restores the trusted previous snapshot and rotates the current state into recovery. */
    internal suspend fun restoreLocalRecoverySnapshot() = localRecovery.restore()

    internal suspend fun refreshLocalRecoveryIfStable(expected: RecoveryRevision): Boolean =
        localRecovery.refreshStable(expected)

    internal suspend fun protectWithLocalRecovery(
        trigger: RecoveryTrigger,
        operation: suspend () -> Unit
    ) = localRecovery.protect(trigger, operation)

    private suspend fun preflightRecovery(csv: String): RecordCsvImportData.Restore {
        val parsed = RecordCsvBackupRestore.parse(csv) as? RecordCsvImportData.Restore
            ?: error("Local Recovery must contain a canonical restore backup")
        val result = BackupRestoreCanonicalizer(legacyExerciseImportMapper).canonicalize(
            parsed, SeedData.exactExerciseMetadataByStableKey(context))
        // Keep the canonicalizer's exact diagnostic. A generic "PD-BACKUP" does
        // not reveal which persisted row/identity prevented a round-trip.
        result.errors.firstOrNull()?.let { issue ->
            throw DataTransferFormatException(
                issue.code,
                "복구 사전검사: ${issue.messageKo}"
            )
        }
        backupRestorePlanner.prepare(result.data)
        return result.data
    }

    private suspend fun applyLocalRecovery(data: RecordCsvImportData.Restore) {
        check(db.inTransaction())
        clearLocalRecoveryUserData(db)
        val plan = backupRestorePlanner.plan(backupRestorePlanner.prepare(data),
            WorkoutRestoreMode.APPEND_TO_CURRENT, ExerciseListRestoreMode.APPLY_BACKUP_ACTIVE_EXERCISE_LIST)
        backupRestoreImportService.importRestorePlan(plan)
    }

    private fun backupImportService(): BackupImportService = BackupImportService(
        restoreImporter = { data -> localRecovery.externalImport { backupRestoreImportService.importRestoreCsv(data) }.also {
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfPending()
        } },
        restorePlanImporter = { plan -> localRecovery.externalImport {
            backupRestoreImportService.importRestorePlan(plan)
        }.also {
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfPending()
        } },
        restorePlanner = backupRestorePlanner,
        dailyTimeseriesImporter = { data -> localRecovery.externalImport { dailyTimeseriesImportService.importDailyTimeseriesCsv(data) }.also {
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfPending()
        } },
        canonicalizer = BackupRestoreCanonicalizer(legacyExerciseImportMapper),
        canonicalExercises = { SeedData.exactExerciseMetadataByStableKey(context) },
        reportStore = dataTransferReportStore
    )

    fun entryCount(date: String): Flow<Int> =
        readQueryService.entryCount(date)

    fun plannedSetCount(date: String): Flow<Int> =
        readQueryService.plannedSetCount(date)

    fun confirmedSetCount(date: String): Flow<Int> =
        readQueryService.confirmedSetCount(date)

    fun dailySummaries(startDate: String, endDate: String): Flow<List<DailyRecordSummary>> =
        readQueryService.dailySummaries(startDate, endDate)

    fun confirmedExerciseDates(
        startDate: String,
        endDate: String,
        query: String
    ): Flow<List<String>> =
        readQueryService.confirmedExerciseDates(startDate, endDate, query)

    fun programItems(programId: Long): Flow<List<TrainingProgramItem>> =
        programPlanService.programItems(programId)

    fun programItemSets(programId: Long): Flow<List<TrainingProgramItemSet>> =
        programPlanService.programItemSets(programId)

    suspend fun saveInitialUserProfile(profile: InitialUserProfile) = cloudMutation(CloudMutationScope.PROFILE) {
        val existing = initialUserProfileDao.profile()
        initialUserProfileDao.upsert(
            profile.copy(
                id = 1,
                createdAt = existing?.createdAt ?: profile.createdAt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Called only after server-confirmed account deletion. Clear every Room
     * table (including cloud lineage), private drafts and local recovery
     * snapshots; then restore only bundled non-user reference exercises.
     * Manual CSV exports outside app storage cannot be erased here.
     */
    suspend fun purgeLocalAccountData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        val directories = listOf(
            java.io.File(context.noBackupFilesDir, "recovery"),
            java.io.File(context.filesDir, "program_drafts")
        )
        directories.forEach { directory ->
            if (directory.exists()) check(directory.deleteRecursively()) {
                "LOCAL_PRIVATE_FILE_DELETE_FAILED"
            }
        }
        // Preferences hold other personal state, including watch-source IDs,
        // rest timers and custom plate profiles; they are not in the Room DB.
        listOf("watch_health_p1", "training_profile", "rest_timer", "onboarding").forEach { file ->
            check(context.getSharedPreferences(file, Context.MODE_PRIVATE)
                .edit().clear().commit()) { "LOCAL_PREFERENCES_DELETE_FAILED" }
        }
        seedIfNeeded()
    }

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        db.cloudBackupStateDao().getOrCreate()
        runCatching { localRecovery.cleanup() }
        val exerciseSeedVersion = appMetaDao.intValue(META_EXERCISE_SEED_VERSION)
        val programSeedVersion = appMetaDao.intValue(META_PROGRAM_SEED_VERSION)
        val semanticRevision = exerciseMetadataReconciliationService.markRequiredIfNeeded()

        if (exerciseSeedVersion < EXERCISE_SEED_VERSION || exerciseDao.countExercises() == 0) {
            upsertSeedExercises()
            seedExerciseRoleRelations()
            retireReplacedGenericExercises()
            appMetaDao.upsert(
                AppMeta(
                    key = META_EXERCISE_SEED_VERSION,
                    value = EXERCISE_SEED_VERSION.toString()
                )
            )
        }
        if (exerciseMetadataReconciliationService.cutoverBuiltinMuscleOverridesOnce()) {
            // The one-time cutover clears COMPLETED_KEY. Refresh REQUIRED_KEY
            // even if the imported app_meta held an already-current revision.
            exerciseMetadataReconciliationService.markRequiredIfNeeded()
        }
        exerciseMetadataReconciliationService.reconcileIfRequired(semanticRevision)
        workoutSourceIdentityProvider.backfillMissingWorkoutSourceIds()
        repairCustomExerciseStableKeys()
        refreshExerciseAnalysisMetadata()
        repairLegacyProgramStableKeys()

        if (programSeedVersion < PROGRAM_SEED_VERSION) {
            seedMissingPrograms()
            appMetaDao.upsert(
                AppMeta(
                    key = META_PROGRAM_SEED_VERSION,
                    value = PROGRAM_SEED_VERSION.toString()
                )
            )
        }

        programDao.allPrograms().forEach { ProgramProgressionService(db).author(it.id) }
        reconcileProgressionOrphans()
        val strengthAnalysisLifecycle = strengthPosteriorCoordinator.ensureCurrentRevision()

        logDebugSummary()
        strengthAnalysisLifecycle
    }

    private suspend fun upsertSeedExercises() {
        SeedData.exactExerciseMetadataByStableKey(context).values.forEach { seed ->
            val historyOnly = canonicalMetadataRepository.identity(seed.stableKey)?.historyOnly == true
            val existing = exerciseDao.findByStableKey(seed.stableKey)
            if (existing == null) {
                exerciseDao.insertExercise(seed)
            } else if (historyOnly) {
                ExerciseStableKeyPolicy.mergeSeed(existing, seed)?.let { merged ->
                    exerciseDao.updateExercise(merged.copy(isActive = false))
                }
            } else {
                ExerciseStableKeyPolicy.mergeSeed(existing, seed)?.let { merged ->
                    exerciseDao.updateExercise(merged)
                }
            }
        }
    }

    private suspend fun seedExerciseRoleRelations() {
        val stableKeys = exerciseDao.allExercises().mapTo(mutableSetOf(), Exercise::stableKey)
        exerciseRoleRelationAssetLoader.load(stableKeys)
        val trainingRoles = exerciseRoleRelationAssetLoader.trainingRelations()
        val slotCapabilities = exerciseRoleRelationAssetLoader.programSlotCapabilityRelations()
        db.withTransaction {
            canonicalMetadataRepository.identities().forEach { identity ->
                exerciseRoleRelationDao.deleteTrainingRoles(identity.stableKey)
                exerciseRoleRelationDao.deleteProgramSlotCapabilities(identity.stableKey)
            }
            exerciseRoleRelationDao.upsertTrainingRoles(trainingRoles)
            exerciseRoleRelationDao.upsertProgramSlotCapabilities(slotCapabilities)
        }
    }

    private suspend fun retireReplacedGenericExercises() {
        val replacementExercises = REPLACED_GENERIC_EXERCISES.mapValues { (_, replacementKey) ->
            requireNotNull(exerciseDao.findByStableKey(replacementKey)) {
                "Missing replacement exercise: $replacementKey"
            }
        }
        val archivedAt = System.currentTimeMillis()
        db.withTransaction {
            programDao.allProgramItems().forEach { item ->
                val replacement = replacementExercises[item.exerciseStableKey] ?: return@forEach
                programDao.updateProgramItem(
                    item.copy(
                        exerciseStableKey = replacement.stableKey,
                        exerciseName = replacement.name,
                        category = replacement.category
                    )
                )
            }
            REPLACED_GENERIC_EXERCISES.keys.forEach { stableKey ->
                exerciseDao.findByStableKey(stableKey)
                    ?.takeIf { exercise -> !exercise.isCustom }
                    ?.let { exercise ->
                        exerciseDao.updateExercise(
                            exercise.copy(
                                isActive = false,
                                archivedAt = exercise.archivedAt ?: archivedAt
                            )
                        )
                    }
                exerciseRoleRelationDao.deleteTrainingRoles(stableKey)
                exerciseRoleRelationDao.deleteProgramSlotCapabilities(stableKey)
            }
        }
    }

    /**
     * Upgrade review queue: only user-created exercises without an explicit typed
     * muscle-role confirmation. No inferred acceptance from two legacy fields.
     * The typed row (including explicit empty) is the durable completion marker.
     */
    suspend fun pendingCustomMuscleRoleReviews(): List<Exercise> = withContext(Dispatchers.IO) {
        val allOverrides = exerciseMetadataUserOverrideDao.all()
        val confirmed = allOverrides
            .asSequence()
            .filter { it.fieldScope == ExerciseMetadataFieldScope.MUSCLE_RELATION.name &&
                it.fieldKey == UserMuscleRoleCodec.FIELD_KEY }
            .mapTo(mutableSetOf(), ExerciseMetadataUserOverrideEntity::stableKey)
        val oldEditedKeys = allOverrides.asSequence()
            .filter { it.fieldScope == ExerciseMetadataFieldScope.EXERCISE.name &&
                it.fieldKey in setOf("exercise.primaryMuscles", "exercise.secondaryMuscles") }
            .mapTo(mutableSetOf(), ExerciseMetadataUserOverrideEntity::stableKey)
        exerciseDao.allExercises()
            .filter {
                it.stableKey.isNotBlank() && it.stableKey !in confirmed &&
                    (it.isCustom || (it.stableKey in oldEditedKeys &&
                        canonicalMetadataRepository.muscleRoleResolver().lookup(it).kind ==
                            CanonicalMuscleLookupKind.SELECTABLE_WITH_RELATIONS))
            }
            .sortedWith(compareBy({ it.name.lowercase(Locale.ROOT) }, Exercise::stableKey))
    }

    /**
     * A deliberate user confirmation, not automatic import or an exercise rewrite.
     * Existing logs, names, stableKeys, program links and legacy backup fields stay intact.
     */
    suspend fun confirmCustomMuscleRoles(
        stableKey: String,
        roles: List<CanonicalMuscleRoleEntry>
    ): Unit = cloudMutation(CloudMutationScope.EXERCISES) {
        db.withTransaction {
            val exercise = requireNotNull(exerciseDao.findByStableKey(stableKey)) {
                "운동을 찾지 못했습니다."
            }
            val hasOldUserMuscleEdit = exerciseMetadataUserOverrideDao
                .findByStableKey(stableKey).any { row ->
                    row.fieldScope == ExerciseMetadataFieldScope.EXERCISE.name &&
                        row.fieldKey in setOf("exercise.primaryMuscles", "exercise.secondaryMuscles")
                }
            require(stableKey.isNotBlank() && (exercise.isCustom ||
                (hasOldUserMuscleEdit &&
                    canonicalMetadataRepository.muscleRoleResolver().lookup(exercise).kind ==
                        CanonicalMuscleLookupKind.SELECTABLE_WITH_RELATIONS))) {
                "이전 근육 정보 확인 대상이 아닙니다."
            }
            val value = UserMuscleRoleCodec.encode(roles)
            exerciseMetadataUserOverrideDao.upsert(
                ExerciseMetadataUserOverrideEntity(
                    stableKey = stableKey,
                    fieldScope = ExerciseMetadataFieldScope.MUSCLE_RELATION.name,
                    fieldKey = UserMuscleRoleCodec.FIELD_KEY,
                    valueEncoding = ExerciseMetadataValueEncoding.TOKEN_SET.name,
                    value = value,
                    isExplicitEmpty = value.isEmpty(),
                    source = ExerciseMetadataOverrideSource.USER_EDIT.name,
                    semanticCanonicalRevisionAtEdit =
                        ExerciseMetadataRevisionPolicy.project(context, canonicalMetadataRepository)
                            .semanticCanonicalMetadataRevision
                )
            )
        }
    }

    suspend fun exerciseEditorData(exerciseStableKey: String?): ExerciseRuntimeMetadataEditorData =
        withContext(Dispatchers.IO) {
            exerciseMetadataEditorService.exerciseEditorData(exerciseStableKey)
        }

    suspend fun saveExerciseEditor(data: ExerciseRuntimeMetadataEditorData): String =
        cloudMutation(CloudMutationScope.EXERCISES) {
            exerciseMetadataEditorService.saveExerciseEditor(data)
        }

    suspend fun resetExerciseMetadataOverride(exerciseStableKey: String): Boolean =
        cloudMutation(CloudMutationScope.EXERCISES) {
            exerciseMetadataEditorService.resetExerciseMetadataOverride(exerciseStableKey)
        }

    suspend fun resolveRuntimeMetadata(exercise: Exercise): RuntimeExerciseMetadata =
        withContext(Dispatchers.IO) {
            exerciseMetadataEditorService.resolveRuntimeMetadata(exercise)
        }

    suspend fun resolvedRuntimeMetadataByExerciseStableKey(): Map<String, RuntimeExerciseMetadata> =
        withContext(Dispatchers.IO) {
            exerciseMetadataEditorService.resolvedRuntimeMetadataByExerciseStableKey()
        }

    private val effectiveMuscleMetadataResolver by lazy {
        EffectiveMuscleMetadataResolver(canonicalMetadataRepository.muscleRoleResolver())
    }

    /** MUS-00.5: reads persisted muscle overrides before choosing canonical authority. */
    suspend fun resolvedMuscleMetadata(stableKey: String): EffectiveMuscleMetadata? =
        withContext(Dispatchers.IO) {
            val exercise = exerciseDao.findByStableKey(stableKey) ?: return@withContext null
            effectiveMuscleMetadataResolver.resolve(
                exercise, exerciseMetadataUserOverrideDao.findByStableKey(stableKey)
            )
        }

    /** One DAO scan for future list/search consumers; does not mutate saved records. */
    suspend fun resolvedMuscleMetadataByStableKey(): Map<String, EffectiveMuscleMetadata> =
        withContext(Dispatchers.IO) {
            val overridesByKey = exerciseMetadataUserOverrideDao.all()
                .groupBy(ExerciseMetadataUserOverrideEntity::stableKey)
            exerciseDao.allExercises().associate { exercise ->
                exercise.stableKey to effectiveMuscleMetadataResolver.resolve(
                    exercise, overridesByKey[exercise.stableKey].orEmpty()
                )
            }
        }

    private suspend fun repairCustomExerciseStableKeys() {
        exerciseDao.customExercisesWithBlankStableKey().forEach { exercise ->
            exerciseDao.updateExercise(
                exercise.copy(stableKey = exerciseMetadataEditorService.uniqueUserExerciseStableKey())
            )
        }
    }

    private suspend fun resolvedRuntimeMetadataCatalog(
        exercises: List<Exercise>
    ): RuntimeExerciseMetadataCatalog =
        exerciseMetadataEditorService.resolvedRuntimeMetadataCatalog(exercises)

    suspend fun setExerciseActive(exerciseStableKey: String, active: Boolean) = cloudMutation(CloudMutationScope.EXERCISES) {
        exerciseMetadataEditorService.setExerciseActive(exerciseStableKey, active)
    }

    suspend fun deleteExerciseIfUnused(exerciseStableKey: String): ExerciseDeleteResult = cloudMutation(CloudMutationScope.EXERCISES) {
        exerciseMetadataEditorService.deleteExerciseIfUnused(exerciseStableKey)
    }

    suspend fun addWorkoutEntry(date: String, exerciseStableKey: String): Long = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val result = recordMutationService.addWorkoutEntry(date, exerciseStableKey)
        LocalRecoveryScheduler.schedule(context)
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        result
    }

    suspend fun updateWorkoutEntry(entry: WorkoutEntry) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        recordMutationService.updateWorkoutEntry(entry).also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun deleteWorkoutEntry(entry: WorkoutEntry) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        recordMutationService.deleteWorkoutEntry(entry).also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun addSet(entry: WorkoutEntry) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        recordMutationService.addSet(entry).also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun updateSet(set: WorkoutSet) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val result = recordMutationService.updateSet(set).also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        result
    }

    suspend fun updateSet(edit: RecordSetEdit) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val result = recordMutationService.updateSet(edit).also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        result
    }

    suspend fun refreshRecordDerivedState() = withContext(Dispatchers.IO) {
        strengthPosteriorCoordinator.retryPending()
        programProgressionService.refresh()
    }

    suspend fun deleteSet(set: WorkoutSet): Boolean = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        val result = recordMutationService.deleteSet(set).also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
        result
    }

    suspend fun reorderWorkoutEntries(date: String, orderedEntryIds: List<Long>): Boolean =
        cloudMutation(CloudMutationScope.workouts(listOf(date))) {
            recordPresentationOrderService.reorder(date, orderedEntryIds)
        }

    suspend fun createProgram() = cloudMutation(CloudMutationScope.PROGRAMS) {
        programPlanService.createProgram()
    }

    suspend fun generateLegacyAutoSkeleton(request: LegacyAutoRequest): LegacyAutoSkeleton =
        withContext(Dispatchers.IO) {
            legacyAutoGenerationService.generateProgramSkeleton(request)
        }

    suspend fun generateV22Program(request: V22GenerationRequest): V22GeneratedProgram =
        withContext(Dispatchers.IO) {
            v22ProgramPlanningService.generate(request)
        }

    internal suspend fun prepareAiProgram(
        request: V22GenerationRequest, baseline: GeneratedProgramSkeleton,
        formerDecision: BCoachMultiobjectiveDecision?
    ): com.training.trackplanner.data.v22.AiProgramReviewSession = withContext(Dispatchers.IO) {
        db.withTransaction {
            val window = AiProgramDraft.window(baseline, request, java.time.ZoneId.systemDefault())
            val now = minOf(java.time.Instant.now(),
                request.asOf.plusDays(1).atStartOfDay(window.zone).toInstant().minusNanos(1))
            val capture = aiPlan.captureProgram(window, now, baseline.items.map { it.exerciseStableKey }.toSet())
            v22ProgramPlanningService.prepareAiProgram(request, baseline, capture,
                resolvedRuntimeMetadataCatalog(db.exerciseDao().allExercises()), formerDecision)
        }
    }

    suspend fun generatePersonalizedProgram(
        request: ProgramSkeletonRequest,
        answers: PersonalizedPlanningAnswers = PersonalizedPlanningAnswers(),
        constraints: PersonalizedGenerationConstraints = PersonalizedGenerationConstraints(explicitSessionMinutes = request.sessionMinutes),
        cutoff: LocalDate = LocalDate.now(),
        progress: com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter = com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter.NONE,
        existingProgramId: Long? = null
    ): PersonalizedPlanningOutcome = withContext(Dispatchers.IO) {
        val incumbentIndex = programPlanService.canonicalIncumbentPlacementIndex(existingProgramId)
        personalizedProgramPlanningService.generate(
            request = request,
            answers = answers,
            metadata = exerciseMetadataEditorService.resolvedRuntimeMetadataByExerciseStableKey(),
            constraints = constraints,
            cutoff = cutoff, progress = progress,
            incumbentPlacementIndex = incumbentIndex
        )
    }

    suspend fun preparePersonalizedProgram(
        request: ProgramSkeletonRequest,
        constraints: PersonalizedGenerationConstraints = PersonalizedGenerationConstraints(explicitSessionMinutes = request.sessionMinutes),
        cutoff: LocalDate = LocalDate.now(),
        progress: com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter = com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter.NONE
    ): PersonalizedPlanningPreflight = withContext(Dispatchers.IO) {
        personalizedProgramPlanningService.prepare(
            request = request,
            metadata = exerciseMetadataEditorService.resolvedRuntimeMetadataByExerciseStableKey(),
            constraints = constraints,
            cutoff = cutoff, progress = progress
        )
    }

    suspend fun generatePreparedPersonalizedProgram(
        preflight: PersonalizedPlanningPreflight,
        answers: PersonalizedPlanningAnswers,
        progress: com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter = com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter.NONE,
        existingProgramId: Long? = null
    ): GeneratedProgramSkeleton = withContext(Dispatchers.IO) {
        generatePreparedPersonalizedProgramEvaluation(preflight, answers, progress, existingProgramId = existingProgramId).program
    }

    /** Internal production seam exposing B9 diagnostics without changing public consumers. */
    internal suspend fun generatePreparedPersonalizedProgramEvaluation(
        preflight: PersonalizedPlanningPreflight,
        answers: PersonalizedPlanningAnswers,
        progress: com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter = com.training.trackplanner.data.personalized.PersonalizedPlannerProgressReporter.NONE,
        routingMode: com.training.trackplanner.data.personalized.StimulusProductionRoutingMode =
            com.training.trackplanner.data.personalized.StimulusProductionRoutingPolicy.defaultMode,
        existingProgramId: Long? = null
    ): com.training.trackplanner.data.personalized.StimulusProductionGenerationResult = withContext(Dispatchers.IO) {
        val incumbentIndex = programPlanService.canonicalIncumbentPlacementIndex(existingProgramId)
        personalizedProgramPlanningService.generatePreparedProduction(
            preflight = preflight,
            answers = answers,
            metadata = exerciseMetadataEditorService.resolvedRuntimeMetadataByExerciseStableKey(),
            progress = progress,
            routingMode = routingMode,
            incumbentPlacementIndex = incumbentIndex
        )
    }

    suspend fun saveLegacyAutoProgram(existingProgramId: Long?, skeleton: LegacyAutoSkeleton,
        progressionDraft: LegacyProgressionDraft = LegacyProgressionDraft()): Long =
        cloudMutation(CloudMutationScope.PROGRAMS) { programPlanService.saveLegacyAutoProgram(existingProgramId, skeleton, progressionDraft) }

    suspend fun saveGeneratedProgram(
        existingProgramId: Long?,
        skeleton: GeneratedProgramSkeleton
    ): Long {
        return cloudMutation(CloudMutationScope.PROGRAMS) {
            // withCloudRevision owns the Room transaction, so stale-evidence validation and
            // exact accepted-plan persistence cannot observe different database snapshots.
            val validated = v22ProgramPlanningService.validateAcceptedForPersistence(skeleton)
            programPlanService.saveGeneratedProgram(existingProgramId, validated).also { programId ->
                validated.personalizedDecision?.let { decision ->
                    val stableKey = requireNotNull(programPlanService.programStableKey(programId))
                    val fingerprint = personalizedProgramFingerprint(validated.request, validated.items)
                    personalizedProgramPlanningService.persistDecision(programId, stableKey, decision, fingerprint)
                }
            }
        }
    }

    suspend fun deleteProgram(programId: Long) = withContext(Dispatchers.IO) {
        var recoverySucceeded = false
        try {
            localRecovery.protect(RecoveryTrigger.BEFORE_BULK_CHANGE) {
                recoverySucceeded = true
                cloudMutation(CloudMutationScope.PROGRAM_TEMPLATE_DELETE) {
                    programPlanService.deleteProgram(programId)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // Distinguish failure before backup completion from transaction failure
            // and errors after the deletion was committed. Never retry implicitly.
            val phase = if (!recoverySucceeded) {
                ProgramDeleteFailurePhase.BACKUP
            } else {
                when (runCatching { db.programDao().findProgram(programId) != null }.getOrNull()) {
                    true -> ProgramDeleteFailurePhase.DATABASE
                    false -> ProgramDeleteFailurePhase.POST_COMMIT
                    null -> ProgramDeleteFailurePhase.UNKNOWN
                }
            }
            throw ProgramDeleteFailure(phase, error)
        }
    }

    suspend fun addExerciseToProgram(
        programId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exerciseStableKey: String
    ) = cloudMutation(CloudMutationScope.PROGRAMS) {
        programPlanService.addExerciseToProgram(programId, weekNumber, dayOfWeek, exerciseStableKey)
        programPlanService.programFingerprint(programId)?.let { personalizedProgramPlanningService.markProgramEdited(programId, it) }
    }

    suspend fun updateProgramItem(item: TrainingProgramItem) = cloudMutation(CloudMutationScope.PROGRAMS) {
        programPlanService.updateProgramItem(item)
        programPlanService.programFingerprint(item.programId)?.let { personalizedProgramPlanningService.markProgramEdited(item.programId, it) }
    }

    suspend fun deleteProgramItem(item: TrainingProgramItem) = cloudMutation(CloudMutationScope.PROGRAMS) {
        programPlanService.deleteProgramItem(item)
        programPlanService.programFingerprint(item.programId)?.let { personalizedProgramPlanningService.markProgramEdited(item.programId, it) }
    }

    suspend fun recordRangeProgramSummary(
        firstDate: String,
        secondDate: String
    ): RecordRangeProgramSummary = withContext(Dispatchers.IO) {
        programPlanService.recordRangeProgramSummary(firstDate, secondDate)
    }

    suspend fun createProgramFromRecordRange(
        firstDate: String,
        secondDate: String,
        name: String
    ): Long = cloudMutation(CloudMutationScope.PROGRAMS) {
        programPlanService.createProgramFromRecordRange(firstDate, secondDate, name)
    }

    suspend fun programHasDateConflicts(programId: Long, startDate: String): Boolean =
        withContext(Dispatchers.IO) {
            programPlanService.programHasDateConflicts(programId, startDate)
        }

    suspend fun programApplyConflictSummary(
        programId: Long,
        startDate: String
    ): ProgramApplyConflictSummary = withContext(Dispatchers.IO) {
        programPlanService.programApplyConflictSummary(programId, startDate)
    }

    suspend fun applyProgramToDates(
        programId: Long,
        startDate: String,
        mode: ProgramApplyMode
    ) = withContext(Dispatchers.IO) {
        localRecovery.protect(RecoveryTrigger.BEFORE_BULK_CHANGE) {
            cloudMutation(CloudMutationScope.APPLICATION) {
                programPlanService.applyProgramToDates(programId, startDate, mode)
            }
        }
    }

    suspend fun calendarConflictSummary(dates: List<String>): CalendarConflictSummary =
        withContext(Dispatchers.IO) {
            calendarRecordService.calendarConflictSummary(dates)
        }

    suspend fun deleteDate(date: String) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        // Calendar deletes rely on Room atomicity and the existing debounced cloud
        // backup / stable local recovery schedule; no full pre-edit CSV snapshot.
        calendarRecordService.deleteDate(date)
        LocalRecoveryScheduler.schedule(context)
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun deleteDateRange(
        startDate: String,
        endDate: String,
        includeConfirmed: Boolean
    ) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        calendarRecordService.deleteDateRange(startDate, endDate, includeConfirmed)
        LocalRecoveryScheduler.schedule(context)
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun copyDate(
        sourceDate: String,
        targetDate: String,
        keepConfirmed: Boolean,
        conflictMode: CalendarConflictMode
    ) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        localRecovery.protect(RecoveryTrigger.BEFORE_BULK_CHANGE) {
            calendarRecordService.copyDate(sourceDate, targetDate, keepConfirmed, conflictMode)
        }.also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun moveDate(
        sourceDate: String,
        targetDate: String,
        conflictMode: CalendarConflictMode
    ) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        localRecovery.protect(RecoveryTrigger.BEFORE_BULK_CHANGE) {
            calendarRecordService.moveDate(sourceDate, targetDate, conflictMode)
        }.also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    suspend fun pushFuturePlan(startDate: String, dayCount: Int): PlanPushResult =
        withContext(Dispatchers.IO) {
            val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
            val result = calendarRecordService.pushFuturePlan(startDate, dayCount)
            LocalRecoveryScheduler.schedule(context)
            scheduleAutomaticCloudBackupIfChanged(beforeRevision)
            result
        }

    suspend fun copyDateRangeAsPlan(
        sourceStart: String,
        sourceEnd: String,
        targetStart: String,
        conflictMode: CalendarConflictMode,
        keepConfirmed: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val beforeRevision = db.cloudBackupStateDao().getOrCreate().localRevision
        localRecovery.protect(RecoveryTrigger.BEFORE_BULK_CHANGE) {
            calendarRecordService.copyDateRangeAsPlan(sourceStart, sourceEnd, targetStart, conflictMode, keepConfirmed)
        }.also { LocalRecoveryScheduler.schedule(context) }
        scheduleAutomaticCloudBackupIfChanged(beforeRevision)
    }

    @Suppress("unused")
    private suspend fun legacyUpsertRestoredExercise(
        row: RestoreExerciseRow,
        seedByStableKey: Map<String, Exercise>,
        restoredRuntimeOverrideKeys: Set<String>
    ): Boolean {
        val stableKey = row.stableKey.trim()
        require(stableKey.isNotBlank()) { "Restore exercise stableKey must be nonblank." }
        val category = row.category.ifBlank { "근력운동" }
        val csvExercise = Exercise(
            name = row.name,
            category = category,
            detail1 = row.detail1,
            detail2 = row.detail2,
            mode = row.mode,
            description = row.description,
            defaultRestSeconds = row.defaultRestSeconds,
            stableKey = stableKey,
            movementPattern = row.movementPattern,
            movementCategory = row.movementCategory,
            primaryMuscles = row.primaryMuscles,
            secondaryMuscles = row.secondaryMuscles,
            equipment = row.equipment,
            equipmentTags = row.equipment,
            forceType = row.forceType,
            bodyRegion = row.bodyRegion,
            plane = row.plane,
            laterality = row.laterality,
            sportTransferDirect = row.sportTransferDirect,
            sportTransferSupportive = row.sportTransferSupportive,
            loadProfile = row.loadProfile,
            metadataConfidence = row.metadataConfidence.ifBlank { MetadataConfidence.LOW.name },
            imageAssetName = row.imageAssetName,
            isActive = row.isActive,
            archivedAt = if (row.isActive) null else System.currentTimeMillis(),
            isCustom = row.isCustom,
            needsReview = row.needsReview
        )
        val hasRestoredOverride = ExerciseMetadataOverrideBackupMapper.hasOverride(stableKey, restoredRuntimeOverrideKeys)
        val historyOnly = seedByStableKey[ExerciseMetadataOverrideBackupMapper.overrideKey(stableKey)]
            ?.planningEligibility == "HISTORY_ONLY"
        val restored = if (ExerciseSeedMetadataPolicy.isBuiltInStableKey(stableKey, seedByStableKey) && !hasRestoredOverride) {
            ExerciseSeedMetadataPolicy.applyBuiltInSeedMetadata(csvExercise, seedByStableKey)
        } else {
            csvExercise
        }.let { exercise ->
            if (historyOnly) exercise.copy(isActive = false, planningEligibility = "HISTORY_ONLY") else exercise
        }
        val existing = exerciseDao.findByStableKey(stableKey)
        if (existing == null) {
            exerciseDao.insertExercise(restored)
        } else {
            val updated = restored.copy(
                stableKey = existing.stableKey,
                imageAssetName = restored.imageAssetName.ifBlank { existing.imageAssetName },
                isCustom = if (ExerciseSeedMetadataPolicy.isBuiltInStableKey(stableKey, seedByStableKey)) {
                    false
                } else {
                    existing.isCustom || restored.isCustom
                },
                needsReview = existing.needsReview || restored.needsReview
            )
            exerciseDao.updateExercise(
                if (hasRestoredOverride) updated else ExerciseSeedMetadataPolicy.applyBuiltInSeedMetadata(updated, seedByStableKey)
            )
        }
        return true
    }

    private fun List<RestoreProfileRow>.toInitialUserProfile(): InitialUserProfile? {
        if (isEmpty()) return null
        val values = associate { row -> row.key to row.value }
        val recoveryScaleHighIsGood = values["profileRecoveryScaleDirection"]
            ?.trim()
            ?.equals("HIGH_IS_GOOD", ignoreCase = true) == true
        fun recoveryScore(key: String): Int? {
            val value = values[key].toScale5Int() ?: return null
            return if (recoveryScaleHighIsGood || key == "sleepQuality" || key == "currentCondition" || key == "currentMood") {
                value
            } else {
                6 - value
            }
        }
        val sex = normalizeProfileSex(values["sex"].orEmpty().ifBlank { values["gender"].orEmpty() })
        val currentYear = LocalDate.now().year
        val birthYear = values["birthYear"]?.toIntOrNull()?.takeIf { it in 1900..currentYear }
            ?: values["birthYearOrAgeRange"]?.trim()?.toIntOrNull()?.takeIf { it in 1900..currentYear }
        val breakCategory = sanitizeProfileKey(values["trainingBreakCategory"], breakCategoryKeys).ifBlank {
            breakWeeksToProfileCategory(values["breakWeeks"]?.toIntOrNull())
        }
        val breakReason = sanitizeProfileKey(values["trainingBreakReason"], breakReasonKeys).ifBlank {
            if (values["breakDueToPain"].toCsvBoolean()) "PAIN_OR_INJURY" else "NONE"
        }
        val painAreaTags = sanitizeTagList(
            raw = values["painAreaTags"],
            allowed = painAreaKeys,
            legacyText = values["painAreas"]
        )
        val avoidMovementTags = sanitizeTagList(
            raw = values["avoidMovementTags"],
            allowed = avoidMovementKeys,
            legacyText = values["avoidedMovements"]
        )
        return InitialUserProfile(
            id = 1,
            bodyWeightKg = values["bodyWeightKg"]?.toDoubleOrNull(),
            heightCm = values["heightCm"]?.toDoubleOrNull(),
            birthYearOrAgeRange = values["birthYearOrAgeRange"].orEmpty(),
            gender = values["gender"].orEmpty(),
            birthYear = birthYear,
            sex = sex,
            strengthSessionsPerWeek = values["strengthSessionsPerWeek"]?.toDoubleOrNull(),
            strengthMinutesPerSession = values["strengthMinutesPerSession"]?.toIntOrNull(),
            strengthAverageRpe = values["strengthAverageRpe"].toRpeDouble(),
            badmintonSessionsPerWeek = values["badmintonSessionsPerWeek"]?.toDoubleOrNull(),
            badmintonMinutesPerSession = values["badmintonMinutesPerSession"]?.toIntOrNull(),
            badmintonAverageRpe = values["badmintonAverageRpe"].toRpeDouble(),
            strengthTrainingAge = values["strengthTrainingAge"].orEmpty(),
            badmintonTrainingAge = values["badmintonTrainingAge"].orEmpty(),
            strengthTrainingYears = values["strengthTrainingYears"]?.toDoubleOrNull()
                ?: values["strengthTrainingAge"].parseProfileYears(),
            badmintonTrainingYears = values["badmintonTrainingYears"]?.toDoubleOrNull()
                ?: values["badmintonTrainingAge"].parseProfileYears(),
            habitualTrainingIntensity = values["habitualTrainingIntensity"]
                ?.trim()
                ?.uppercase()
                ?.takeIf { it in habitualTrainingIntensityKeys },
            hadRecentTrainingBreak = values["hadRecentTrainingBreak"].toCsvBoolean(),
            breakWeeks = values["breakWeeks"]?.toIntOrNull(),
            breakDueToPain = values["breakDueToPain"].toCsvBoolean(),
            trainingBreakCategory = breakCategory,
            trainingBreakReason = breakReason,
            squatLevel = values["squatLevel"].orEmpty(),
            deadliftLevel = values["deadliftLevel"].orEmpty(),
            benchPressLevel = values["benchPressLevel"].orEmpty(),
            pullUpLevel = values["pullUpLevel"].orEmpty(),
            squatKg = values["squatKg"]?.toDoubleOrNull(),
            deadliftKg = values["deadliftKg"]?.toDoubleOrNull(),
            benchPressKg = values["benchPressKg"]?.toDoubleOrNull(),
            pullUpMaxReps = values["pullUpMaxReps"]?.toIntOrNull(),
            pullUpAddedWeightKg = values["pullUpAddedWeightKg"]?.toDoubleOrNull(),
            smallestPlateKg = values["smallestPlateKg"]?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it in 0.1..25.0 } ?: 1.25,
            dumbbellIncrementKg = values["dumbbellIncrementKg"]?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it in 0.1..50.0 } ?: 1.0,
            machineIncrementKg = values["machineIncrementKg"]?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it in 0.1..100.0 } ?: 2.5,
            typicalSleepHours = values["typicalSleepHours"]?.toDoubleOrNull(),
            usualSleepHours = values["usualSleepHours"]?.toDoubleOrNull()
                ?: values["typicalSleepHours"]?.toDoubleOrNull(),
            sleepQuality = recoveryScore("sleepQuality"),
            currentFatigue = recoveryScore("currentFatigue"),
            currentSoreness = recoveryScore("currentSoreness"),
            currentStress = recoveryScore("currentStress"),
            currentMood = recoveryScore("currentMood"),
            currentCondition = recoveryScore("currentCondition")
                ?: recoveryScore("currentMood"),
            painAreas = values["painAreas"].orEmpty(),
            painAreaTags = painAreaTags,
            avoidedMovements = values["avoidedMovements"].orEmpty(),
            avoidMovementTags = avoidMovementTags,
            goals = values["goals"].orEmpty(),
            primaryGoal = sanitizeProfileKey(values["primaryGoal"], primaryGoalKeys).ifBlank {
                legacyGoalToKey(values["goals"].orEmpty())
            },
            secondaryGoalTags = values["secondaryGoalTags"].orEmpty(),
            freeNote = values["freeNote"].orEmpty(),
            createdAt = values["createdAt"]?.toLongOrNull() ?: System.currentTimeMillis(),
            updatedAt = values["updatedAt"]?.toLongOrNull() ?: System.currentTimeMillis()
        )
    }

    private fun String?.toCsvBoolean(): Boolean =
        when (this?.trim()?.lowercase(Locale.US)) {
            "1", "true", "yes", "y" -> true
            else -> false
        }

    private fun String?.toRpeDouble(): Double? =
        this?.toDoubleOrNull()?.takeIf { value -> value in 1.0..10.0 }

    private fun String?.toScale5Int(): Int? =
        this?.toIntOrNull()?.takeIf { value -> value in 1..5 }

    private fun sanitizeProfileKey(value: String?, allowed: Set<String>): String =
        value?.trim()?.uppercase(Locale.US)?.takeIf { key -> key in allowed }.orEmpty()

    private fun sanitizeTagList(raw: String?, allowed: Set<String>, legacyText: String?): String {
        val tags = raw.orEmpty()
            .split(",", "|", ";")
            .map { value -> value.trim().uppercase(Locale.US) }
            .filter { key -> key in allowed && key != "NONE" }
            .distinct()
        return when {
            tags.isNotEmpty() -> tags.sorted().joinToString(",")
            legacyText.isNullOrBlank() -> "NONE"
            "OTHER" in allowed -> "OTHER"
            else -> "NONE"
        }
    }

    private fun normalizeProfileSex(value: String): String =
        when (value.trim().lowercase(Locale.US)) {
            "male", "m", "남", "남성" -> "MALE"
            "female", "f", "여", "여성" -> "FEMALE"
            else -> "UNSPECIFIED"
        }

    private fun String?.parseProfileYears(): Double? {
        val value = this?.trim()?.lowercase(Locale.US).orEmpty()
        if (value == "반년") return 0.5
        return Regex("""\d+(\.\d+)?""").find(value)?.value?.toDoubleOrNull()
    }

    private fun breakWeeksToProfileCategory(weeks: Int?): String =
        when {
            weeks == null || weeks <= 0 -> "NONE"
            weeks <= 1 -> "LESS_THAN_1_WEEK"
            weeks <= 2 -> "ONE_TO_TWO_WEEKS"
            weeks <= 4 -> "THREE_TO_FOUR_WEEKS"
            weeks <= 8 -> "FIVE_TO_EIGHT_WEEKS"
            else -> "MORE_THAN_EIGHT_WEEKS"
        }

    private fun legacyGoalToKey(value: String): String {
        val goal = value.lowercase(Locale.US)
        return when {
            "배드민턴" in goal -> "BADMINTON_PERFORMANCE"
            "근력" in goal && "유지" in goal -> "STRENGTH_MAINTENANCE"
            "근력" in goal -> "STRENGTH_GAIN"
            "근비대" in goal || "체형" in goal -> "HYPERTROPHY_PHYSIQUE"
            "회복" in goal || "부상" in goal -> "RECOVERY_INJURY_PREVENTION"
            "체중" in goal -> "WEIGHT_MANAGEMENT"
            else -> "MIXED"
        }
    }

    private fun List<WorkoutSet>.matchesRestoreRows(rows: List<RestoreSetRow>): Boolean {
        if (size != rows.size) return false
        return zip(rows).all { (set, row) ->
            set.confirmed == row.setConfirmed &&
                set.reps == row.reps &&
                kotlin.math.abs(set.weightKg - row.weightKg) < 0.001 &&
                set.seconds == row.seconds &&
                set.rpe == row.rpe
        }
    }

    private suspend fun findOrCreateImportedExercise(
        name: String,
        category: String,
        stableKey: String,
        seedByStableKey: Map<String, Exercise> = emptyMap()
    ): Exercise {
        require(stableKey.isNotBlank()) { "Restore exercise stableKey must not be blank." }
        exerciseDao.findByStableKey(stableKey)?.let { existing -> return existing }
        stableKey
            .let { key -> seedByStableKey[key.trim().lowercase()] }
            ?.let { seed ->
                exerciseDao.insertExercise(seed)
                return exerciseDao.findByStableKey(seed.stableKey) ?: seed
            }
        val mapped = Exercise(
            name = name,
            category = category,
            stableKey = stableKey,
            activityKind = ActivityKind.UNKNOWN.name,
            planningEligibility = PlanningEligibility.UNKNOWN.name,
            metadataConfidence = MetadataConfidence.NEEDS_REVIEW.name,
            isCustom = true,
            needsReview = true
        )
        exerciseDao.insertExercise(mapped)
        return exerciseDao.findByStableKey(mapped.stableKey) ?: mapped
    }

    internal suspend fun seedMissingPrograms(
        seeds: List<ProgramSeed> = SeedData.programs(context)
    ) {
        val exercisesByStableKey = exerciseDao.allExercises()
            .associateBy(Exercise::stableKey)
        seeds.forEach { seed ->
            val programName = seed.displayName()
            if (programDao.findProgramByStableKey(seed.key) != null) return@forEach
            if (programDao.findProgramTombstone(seed.key) != null) return@forEach

            val resolvedItems = seed.items.map { itemSeed ->
                itemSeed to exercisesByStableKey[itemSeed.exerciseStableKey]
            }
            val unresolved = resolvedItems.firstOrNull { (itemSeed, exercise) ->
                itemSeed.exerciseStableKey.isBlank() ||
                    exercise?.stableKey.isNullOrBlank() ||
                    canonicalMetadataRepository.identity(itemSeed.exerciseStableKey)?.selectable != true
            }
            if (unresolved != null) {
                if ((context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                    Log.d(
                        "ProgramSeed",
                        "Skipped program '$programName': unresolved '${unresolved.first.exerciseName}' " +
                            "(${unresolved.first.exerciseStableKey})"
                    )
                }
                return@forEach
            }

            db.withTransaction {
                val programId = programDao.insertProgram(
                    TrainingProgram(
                        stableKey = seed.key,
                        name = programName,
                        durationDays = seed.durationDays
                    )
                )
                programDao.insertProgramItems(
                    resolvedItems.map { (itemSeed, resolvedExercise) ->
                        val exercise = requireNotNull(resolvedExercise)
                        TrainingProgramItem(
                            programId = programId,
                            weekNumber = itemSeed.weekNumber,
                            dayOfWeek = itemSeed.dayOfWeek,
                            orderIndex = itemSeed.orderIndex,
                            exerciseStableKey = exercise.stableKey,
                            exerciseName = exercise.name,
                            category = exercise.category,
                            restSeconds = itemSeed.restSeconds,
                            prescription = itemSeed.prescription,
                            setCount = itemSeed.setCount.coerceAtLeast(1),
                            reps = itemSeed.reps,
                            weightKg = itemSeed.weightKg,
                            seconds = itemSeed.seconds
                        )
                    }
                )
            }
        }
    }

    internal suspend fun repairLegacyProgramStableKeys() {
        if (appMetaDao.intValue(META_PROGRAM_STABLE_KEY_REPAIR_VERSION) >= PROGRAM_STABLE_KEY_REPAIR_VERSION) {
            return
        }
        db.withTransaction {
            val legacyPrograms = programDao.allPrograms()
                .filter { program -> program.stableKey.startsWith(ProgramStableKeyPolicy.LEGACY_PREFIX) }
            SeedData.programs(context).forEach { seed ->
                if (programDao.findProgramByStableKey(seed.key) != null) return@forEach
                val matches = legacyPrograms.filter { program ->
                    program.name == seed.displayName() &&
                        program.durationDays == seed.durationDays &&
                        programDao.itemsForProgram(program.id).matchesSeedItems(seed.items)
                }
                if (matches.size == 1) {
                    programDao.updateProgram(matches.single().copy(stableKey = seed.key))
                }
            }
            appMetaDao.upsert(
                AppMeta(
                    key = META_PROGRAM_STABLE_KEY_REPAIR_VERSION,
                    value = PROGRAM_STABLE_KEY_REPAIR_VERSION.toString()
                )
            )
        }
    }

    private fun List<TrainingProgramItem>.matchesSeedItems(seeds: List<ProgramItemSeed>): Boolean {
        val ordered = sortedWith(
            compareBy(TrainingProgramItem::weekNumber)
                .thenBy(TrainingProgramItem::dayOfWeek)
                .thenBy(TrainingProgramItem::orderIndex)
                .thenBy(TrainingProgramItem::id)
        )
        val expected = seeds.sortedWith(
            compareBy(ProgramItemSeed::weekNumber)
                .thenBy(ProgramItemSeed::dayOfWeek)
                .thenBy(ProgramItemSeed::orderIndex)
        )
        return ordered.size == expected.size && ordered.zip(expected).all { (item, seed) ->
            item.weekNumber == seed.weekNumber &&
                item.dayOfWeek == seed.dayOfWeek &&
                item.orderIndex == seed.orderIndex &&
                item.exerciseStableKey == seed.exerciseStableKey &&
                item.category == seed.category &&
                item.restSeconds == seed.restSeconds &&
                item.prescription == seed.prescription &&
                item.setCount == seed.setCount.coerceAtLeast(1) &&
                item.reps == seed.reps &&
                kotlin.math.abs(item.weightKg - seed.weightKg) < 0.001 &&
                item.seconds == seed.seconds
        }
    }

    private fun noteFromPrescription(prescription: String): String {
        val trimmed = prescription.trim()
        if (trimmed.isEmpty()) return ""
        val structureOnly = listOf(
            Regex("""^\d+\s*(세트|sets?|set)?\s*[xX×]\s*\d+\s*(회|reps?)?(\s*@\s*\d+(\.\d+)?\s*kg)?$"""),
            Regex("""^\d+\s*(초|분)\s*[xX×]\s*\d+\s*(세트|sets?)$"""),
            Regex("""^\d+\s*(세트|sets?)\s*[xX×]\s*\d+\s*(초|분)$"""),
            Regex("""^\d+\s*(회|reps?)\s*[xX×]\s*\d+\s*(세트|sets?)$""")
        ).any { it.matches(trimmed) }
        return if (structureOnly) "" else trimmed
    }

    private suspend fun logDebugSummary() {
        val isDebuggable =
            (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!isDebuggable) return

        val analysisDateProvider = SystemAnalysisDateProvider()
        val today = analysisDateProvider.today().format(DateTimeFormatter.ISO_LOCAL_DATE)
        Log.d(
            "TrainingDbSummary",
            listOf(
                "exerciseCount=${exerciseDao.countExercises()}",
                "trainingProgramCount=${programDao.countPrograms()}",
                "trainingProgramItemCount=${programDao.countProgramItems()}",
                "todayWorkoutEntryCount=${workoutDao.countEntriesOnDate(today)}",
                "todayConfirmedSetCount=${workoutDao.countConfirmedSetsOnDate(today)}",
                "todayUnconfirmedSetCount=${workoutDao.countUnconfirmedSetsOnDate(today)}"
            ).joinToString(", ")
        )

        val metadataReport = MetadataSanityChecker.checkAll(exerciseDao.allExercises())
        Log.d(
            "ExerciseMetadataSummary",
            listOf(
                "total=${metadataReport.totalExerciseCount}",
                "confidence=${metadataReport.confidenceCounts}",
                "issueCount=${metadataReport.issueCount}",
                "errorCount=${metadataReport.errorCount}",
                "needsReview=${metadataReport.needsReviewExerciseNames.take(20)}"
            ).joinToString(", ")
        )

    }

    private suspend fun AppMetaDao.intValue(key: String): Int =
        value(key)?.toIntOrNull() ?: 0

    private suspend fun refreshExerciseAnalysisMetadata() {
        val seedByStableKey = seedExercisesByStableKey()
        val runtimeOverrideKeys = runtimeExerciseMetadataDao.all()
            .map(RuntimeExerciseMetadataEntity::toRuntimeMetadata)
            .let(ExerciseMetadataOverrideBackupMapper::overrideKeys)
        exerciseDao.allExercises().forEach { exercise ->
            val hasBuiltInOverride = ExerciseSeedMetadataPolicy.isBuiltInStableKey(exercise.stableKey, seedByStableKey) &&
                ExerciseMetadataOverrideBackupMapper.hasOverride(exercise.stableKey, runtimeOverrideKeys)
            if (hasBuiltInOverride) return@forEach
            val seedBacked = ExerciseSeedMetadataPolicy.applyBuiltInSeedMetadata(exercise, seedByStableKey)
            if (seedBacked == exercise) return@forEach
            val mapped = seedBacked
            if (mapped != exercise) {
                exerciseDao.updateExercise(mapped)
            }
        }
    }

    private fun seedExercisesByStableKey(): Map<String, Exercise> =
        SeedData.exactExerciseMetadataByStableKey(context)

    private fun ProgramSeed.displayName(): String =
        when (name) {
            "배드민턴 웨이트 보조 4주" -> "배드민턴 보조 4주"
            else -> name
        }

    private companion object {
        const val EXERCISE_SEED_VERSION = 11
        const val PROGRAM_SEED_VERSION = 1
        const val PROGRAM_STABLE_KEY_REPAIR_VERSION = 1
        const val META_EXERCISE_SEED_VERSION = "exercise_seed_version"
        const val META_PROGRAM_SEED_VERSION = "program_seed_version"
        const val META_PROGRAM_STABLE_KEY_REPAIR_VERSION = "program_stable_key_repair_version"
        val REPLACED_GENERIC_EXERCISES = mapOf(
            "ex_dd2f732e" to "barbell_reverse_curl",
            "ex_e994008a" to "dumbbell_preacher_curl",
            "ex_eaea872c" to "hip_adduction_machine",
            "pull_up" to "ex_e41f4c2b",
            "single_leg_rdl" to "dumbbell_single_leg_rdl"
        )
    }
}
