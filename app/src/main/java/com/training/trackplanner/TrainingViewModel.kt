package com.training.trackplanner

import com.training.trackplanner.analysis.coach.AiModelController
import com.training.trackplanner.analysis.coach.AiProgramController
import com.training.trackplanner.analysis.coach.AiCoachController
import com.training.trackplanner.analysis.coach.AiCoachLocalStore
import com.training.trackplanner.analysis.coach.AiCoachPrompt
import com.training.trackplanner.analysis.coach.OpenRouterAiCoach
import com.training.trackplanner.analysis.coach.toCoachInput
import com.training.trackplanner.data.EffectiveMuscleMetadata
import com.training.trackplanner.data.program.legacy.LegacyAutoRequest
import com.training.trackplanner.data.program.legacy.LegacyAutoSkeleton

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.training.trackplanner.analysis.coach.CoachAnalysisInsightBuilder
import com.training.trackplanner.analysis.coach.CoachAnalysisInsightSummary
import com.training.trackplanner.analysis.coach.CoachCheckInInterpreter
import com.training.trackplanner.analysis.coach.CoachFatigueCauseAnalyzer
import com.training.trackplanner.analysis.coach.CoachFatigueCauseSummary
import com.training.trackplanner.analysis.coach.CoachingSignalsSummary
import com.training.trackplanner.analysis.fatigue.ContributionGrouping
import com.training.trackplanner.analysis.fatigue.DailyFatigueResult
import com.training.trackplanner.analysis.fatigue.FatigueAnalysisMapper
import com.training.trackplanner.analysis.fatigue.FatigueAnalysisPeriod
import com.training.trackplanner.analysis.fatigue.FatigueAnalysisUiState
import com.training.trackplanner.analysis.fatigue.FatigueTarget
import com.training.trackplanner.analysis.fatigue.HomeTodaySummaryState
import com.training.trackplanner.analysis.lab.StrictBayesianLabCoordinator
import com.training.trackplanner.analysis.lab.StrictBayesianLabUiState
import com.training.trackplanner.analysis.lab.StrictLabAnalysisRequest
import com.training.trackplanner.analysis.lab.StrictLabFeatureCatalog
import com.training.trackplanner.analysis.lab.weekly.WeeklyAnalysisSnapshotState
import com.training.trackplanner.analysis.lab.weekly.WeeklyAnalysisSnapshotStore
import com.training.trackplanner.analysis.readiness.PhaseAwareTodayStatus
import com.training.trackplanner.analysis.readiness.TodayReadinessSummary
import com.training.trackplanner.analysis.trends.PerformanceTrendSummary
import com.training.trackplanner.analysis.tissue.TissueCurrentState
import com.training.trackplanner.data.AnalysisStats
import com.training.trackplanner.data.CloudAccountEntryAction
import com.training.trackplanner.data.CloudAccountEntryClassifier
import com.training.trackplanner.data.CloudAuthRepository
import com.training.trackplanner.data.CloudAuthRefreshResult
import com.training.trackplanner.data.CloudAuthResult
import com.training.trackplanner.data.CloudAuthSessionManager
import com.training.trackplanner.data.AccountDeletionClient
import com.training.trackplanner.data.AccountDeletionError
import com.training.trackplanner.data.CloudAuthStatus
import com.training.trackplanner.data.CloudAuthUiState
import com.training.trackplanner.data.CommunityActivityPublisher
import com.training.trackplanner.data.CommunityActivityConfirmationPolicy
import com.training.trackplanner.data.DefaultCommunityActivityPublisher
import com.training.trackplanner.data.CloudBackupState
import com.training.trackplanner.data.CloudCurrentBackupMetadata
import com.training.trackplanner.data.DataTransferDiagnosticCodes
import com.training.trackplanner.data.DataTransferFailure
import com.training.trackplanner.data.DataTransferFormatException
import com.training.trackplanner.data.CalendarConflictMode
import com.training.trackplanner.data.CalendarConflictSummary
import com.training.trackplanner.data.DailyCheckIn
import com.training.trackplanner.data.DailyRecordSummary
import com.training.trackplanner.data.DataTransferReport
import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.ExerciseListRestoreMode
import com.training.trackplanner.data.ExerciseRuntimeMetadataEditorData
import com.training.trackplanner.data.GeneratedProgramSkeleton
import com.training.trackplanner.data.SavedProgramDraft
import com.training.trackplanner.data.ProgramDraftSummary
import com.training.trackplanner.data.ProgramDraftStore
import com.training.trackplanner.data.personalized.PersonalizedPlanningAnswers
import com.training.trackplanner.data.personalized.PersonalizedGenerationConstraints
import com.training.trackplanner.data.personalized.PersonalizedPlanningOutcome
import com.training.trackplanner.data.personalized.PersonalizedPlanningPreflight
import com.training.trackplanner.data.InitialUserProfile
import com.training.trackplanner.data.ProgramBuildProgressState
import com.training.trackplanner.data.ProgramApplyConflictSummary
import com.training.trackplanner.data.ProgramApplyMode
import com.training.trackplanner.data.ProgramApplyErrorMessage
import com.training.trackplanner.data.RecordRangeProgramSummary
import com.training.trackplanner.data.ProgramSkeletonRequest
import com.training.trackplanner.data.RuntimeExerciseMetadata
import com.training.trackplanner.data.SmashSpeedRecord
import com.training.trackplanner.data.TrainingDatabase
import com.training.trackplanner.data.TrainingProgramItem
import com.training.trackplanner.data.TrainingProgramItemSet
import com.training.trackplanner.data.TrainingProgram
import com.training.trackplanner.data.TrainingRepository
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.data.WorkoutRestoreMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.time.LocalDate

class TrainingViewModel(application: Application) : AndroidViewModel(application) {
    private val planPushGuard = AtomicBoolean(false)
    private val _planPushInProgress = MutableStateFlow(false)
    val planPushInProgress: StateFlow<Boolean> = _planPushInProgress.asStateFlow()

    internal constructor(application: Application, publisher: CommunityActivityPublisher) : this(application) {
        communityActivityPublisher = publisher
    }
    private val repository = TrainingRepository(TrainingDatabase.get(application), application)
    private val aiAccount by lazy { AiCoachLocalStore(application) }
    private val aiRemote by lazy { OpenRouterAiCoach(selected = aiAccount::selection, chatGpt = aiAccount.chatGpt) }
    internal val aiModels by lazy { AiModelController(viewModelScope, aiAccount, aiRemote) }
    internal val aiCoach by lazy {
        AiCoachController(
            scope = viewModelScope,
            store = aiAccount,
            remote = aiRemote,
            capture = { request -> repository.aiInsightSnapshot(request).toCoachInput(request) },
            prompt = { domain, korean, hypertrophyGoal ->
                AiCoachPrompt.compose(domain, korean, hypertrophyGoal) { name ->
                    application.assets.open("ai-coach/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            },
            revisions = repository.observeCloudBackupState().map { state ->
                state?.let { it.localRevision.toString() + ":" + it.lastLocalChangeAt }
            }
        )
    }
    private val aiPlanDelegate = lazy {
        com.training.trackplanner.analysis.coach.AiPlanController(
            viewModelScope, application, repository.aiPlan, aiAccount, aiRemote
        )
    }
    internal val aiPlan by aiPlanDelegate
    private val todayPlanDelegate = lazy {
        com.training.trackplanner.analysis.coach.AiPlanController(
            viewModelScope, application, repository.aiPlan, aiAccount, aiRemote, todayOnly = true,
            onCalendarChanged = ::refreshTodayReadiness
        )
    }
    internal val todayPlan by todayPlanDelegate

    private val aiPrograms = linkedMapOf<String, AiProgramController>()

    internal fun aiProgramFor(draftId: String) = aiPrograms.getOrPut(draftId) {
        AiProgramController(viewModelScope, getApplication<Application>(), aiAccount, aiRemote, repository::prepareAiProgram)
    }

    internal fun aiProgramDrafts() = aiPrograms.mapNotNull { (id, controller) ->
        stagedProgramDrafts[id]?.takeIf { it.skeleton != null && it.wasBBlockGenerated }
            ?.let { it.summary() to controller }
    }.asReversed()

    private fun clearAiPreviews() {
        aiPrograms.values.forEach { it.generated(null) }
        if (aiPlanDelegate.isInitialized()) aiPlan.reset()
        if (todayPlanDelegate.isInitialized()) todayPlan.reset()
    }

    private val communityDatabase = TrainingDatabase.get(application)
    private val authSessionManager = CloudAuthSessionManager.forApplication(application)
    private val authRepository = CloudAuthRepository(application, sessionManager = authSessionManager)
    private var lastCommunityActivityKey: String? = null
    private var lastCommunityActivityAt: Long = 0L
    private var communityActivityPublisher: CommunityActivityPublisher = DefaultCommunityActivityPublisher()
    private val currentDate = LocalDate.now()

    val exercises: StateFlow<List<Exercise>> = repository.exercises.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val programs: StateFlow<List<TrainingProgram>> = repository.programs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    // Draft snapshots deliberately do not enter the user's canonical Room/Cloud
    // program data until Save succeeds. In-memory staging survives rotation.
    private val programDraftStore = ProgramDraftStore(application)
    private val _savedProgramDrafts = MutableStateFlow<List<ProgramDraftSummary>>(emptyList())
    internal val savedProgramDrafts: StateFlow<List<ProgramDraftSummary>> = _savedProgramDrafts.asStateFlow()
    private val stagedProgramDrafts = mutableMapOf<String, SavedProgramDraft>()
    private val finalizedDraftIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val draftWriteMutex = Mutex()

    init {
        viewModelScope.launch {
            refreshSavedProgramDrafts()
        }
    }

    internal fun activateProgramDraft(draftId: String) {
        finalizedDraftIds.remove(draftId)
    }

    internal fun stagedProgramDraft(draftId: String): SavedProgramDraft? = stagedProgramDrafts[draftId]

    internal fun stageProgramDraft(value: SavedProgramDraft) {
        if (!finalizedDraftIds.contains(value.draftId)) stagedProgramDrafts[value.draftId] = value
    }

    internal suspend fun loadSavedProgramDraft(draftId: String): SavedProgramDraft? =
        stagedProgramDrafts[draftId] ?: withContext(Dispatchers.IO) {
            programDraftStore.load(draftId)
        }

    internal fun saveProgramDraft(value: SavedProgramDraft, onResult: (Boolean) -> Unit = {}) {
        if (finalizedDraftIds.contains(value.draftId)) return
        stageProgramDraft(value)
        viewModelScope.launch {
            val success = runCatching {
                withContext(Dispatchers.IO) {
                    draftWriteMutex.withLock {
                        if (!finalizedDraftIds.contains(value.draftId)) programDraftStore.save(value)
                    }
                }
            }.isSuccess
            refreshSavedProgramDrafts()
            onResult(success)
        }
    }

    internal fun deleteProgramDraftAfterFinalSave(draftId: String) {
        finalizedDraftIds.add(draftId)
        aiPrograms.remove(draftId)?.generated(null)
        stagedProgramDrafts.remove(draftId)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                draftWriteMutex.withLock { programDraftStore.delete(draftId) }
            }
            refreshSavedProgramDrafts()
        }
    }

    private suspend fun refreshSavedProgramDrafts() {
        _savedProgramDrafts.value = withContext(Dispatchers.IO) { programDraftStore.list() }
    }

    private val _programBuildProgress =
        MutableStateFlow<ProgramBuildProgressState>(ProgramBuildProgressState.Idle)
    val programBuildProgress: StateFlow<ProgramBuildProgressState> = _programBuildProgress.asStateFlow()

    val analysisStats: StateFlow<AnalysisStats> = repository.analysisStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AnalysisStats()
    )

    val initialUserProfile: StateFlow<InitialUserProfile?> = repository.initialUserProfile.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )

    val todayCheckIn: StateFlow<DailyCheckIn?> = repository.observeCheckInForDate(currentDate.toString()).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )

    val recentCheckIns: StateFlow<List<DailyCheckIn>> = repository.observeRecentCheckIns(
        currentDate.minusDays(13).toString(),
        currentDate.toString()
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    private val _todayReadinessSummary = MutableStateFlow<TodayReadinessSummary?>(null)
    val todayReadinessSummary: StateFlow<TodayReadinessSummary?> =
        _todayReadinessSummary.asStateFlow()

    private val _phaseAwareTodayStatus = MutableStateFlow<PhaseAwareTodayStatus?>(null)
    val phaseAwareTodayStatus: StateFlow<PhaseAwareTodayStatus?> =
        _phaseAwareTodayStatus.asStateFlow()

    private val _homeTodaySummary = MutableStateFlow(HomeTodaySummaryState.empty())
    val homeTodaySummary: StateFlow<HomeTodaySummaryState> = _homeTodaySummary.asStateFlow()

    private val _performanceTrendSummary = MutableStateFlow<PerformanceTrendSummary?>(null)
    val performanceTrendSummary: StateFlow<PerformanceTrendSummary?> =
        _performanceTrendSummary.asStateFlow()

    private val weeklyAnalysisSnapshotStore = WeeklyAnalysisSnapshotStore(viewModelScope) { revision ->
        repository.weeklyAnalysisFeatureSnapshot(revision)
    }
    internal val weeklyAnalysisSnapshotState: StateFlow<WeeklyAnalysisSnapshotState> =
        weeklyAnalysisSnapshotStore.state
    internal val strictLabFeatureCatalog: StateFlow<StrictLabFeatureCatalog> = weeklyAnalysisSnapshotStore.state
        .map { state ->
            (state as? WeeklyAnalysisSnapshotState.Ready)?.snapshot
                ?.let(StrictLabFeatureCatalog::from)
                ?: StrictLabFeatureCatalog.EMPTY
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StrictLabFeatureCatalog.EMPTY)
    private val timeSeriesAnalysisCoordinator = StrictBayesianLabCoordinator(
        scope = viewModelScope,
        freshSnapshot = weeklyAnalysisSnapshotStore::awaitFresh,
        currentSnapshotFingerprint = {
            (weeklyAnalysisSnapshotStore.state.value as? WeeklyAnalysisSnapshotState.Ready)?.snapshot?.fingerprint
        }
    )
    internal val timeSeriesAnalysisState: StateFlow<StrictBayesianLabUiState> = timeSeriesAnalysisCoordinator.state

    private val _strengthAnalysisRebuildRunning = MutableStateFlow(false)
    val strengthAnalysisRebuildRunning: StateFlow<Boolean> = _strengthAnalysisRebuildRunning.asStateFlow()

    private val _connectiveTissueState = MutableStateFlow<TissueCurrentState?>(null)
    val connectiveTissueState: StateFlow<TissueCurrentState?> = _connectiveTissueState.asStateFlow()

    private var coachFatigueCauses = CoachFatigueCauseSummary.insufficient()
    private var coachCheckInGuidance: List<String> = emptyList()
    private val _coachAnalysisInsight = MutableStateFlow(CoachAnalysisInsightSummary.empty())
    val coachAnalysisInsight: StateFlow<CoachAnalysisInsightSummary> =
        _coachAnalysisInsight.asStateFlow()
    private val _coachingSignalsSummary = MutableStateFlow(CoachingSignalsSummary.empty())
    val coachingSignalsSummary: StateFlow<CoachingSignalsSummary> =
        _coachingSignalsSummary.asStateFlow()

    private var fatigueAnalysisHistory: List<DailyFatigueResult> = emptyList()
    private val analysisRefreshRevision = MutableStateFlow(0L)
    private var contributionSourcesUserSelected = false
    private val _fatigueAnalysisState = MutableStateFlow(FatigueAnalysisUiState())
    val fatigueAnalysisState: StateFlow<FatigueAnalysisUiState> = _fatigueAnalysisState.asStateFlow()

    private val _recordTransferMessage = MutableStateFlow<String?>(null)
    val recordTransferMessage: StateFlow<String?> =
        _recordTransferMessage.asStateFlow()
    private val _dataTransferReport = MutableStateFlow<DataTransferReport?>(null)
    val dataTransferReport: StateFlow<DataTransferReport?> = _dataTransferReport.asStateFlow()
    private val _backupRestoreUiState = MutableStateFlow<BackupRestoreUiState>(BackupRestoreUiState.Idle)
    val backupRestoreUiState: StateFlow<BackupRestoreUiState> = _backupRestoreUiState.asStateFlow()

    private val _cloudAuthState = MutableStateFlow(
        authRepository.currentSession().let { session ->
            CloudAuthUiState(
                status = if (session == null) CloudAuthStatus.LOGGED_OUT else CloudAuthStatus.LOGGED_IN,
                session = session,
                firstLaunchChoiceRequired = authRepository.firstLaunchChoiceRequired()
            )
        }
    )
    internal val cloudAuthState: StateFlow<CloudAuthUiState> = _cloudAuthState.asStateFlow()
    private val _cloudConflictCurrent = MutableStateFlow<CloudCurrentBackupMetadata?>(null)
    internal val cloudConflictCurrent: StateFlow<CloudCurrentBackupMetadata?> = _cloudConflictCurrent.asStateFlow()

    val cloudBackupState: StateFlow<CloudBackupState?> = repository.observeCloudBackupState().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )

    private val _exerciseRuntimeMetadata = MutableStateFlow<Map<String, RuntimeExerciseMetadata>>(emptyMap())
    val exerciseRuntimeMetadata: StateFlow<Map<String, RuntimeExerciseMetadata>> =
        _exerciseRuntimeMetadata.asStateFlow()
    private val _pendingCustomMuscleRoleReviews = MutableStateFlow<List<Exercise>>(emptyList())
    val pendingCustomMuscleRoleReviews: StateFlow<List<Exercise>> =
        _pendingCustomMuscleRoleReviews.asStateFlow()

    private val _exerciseMuscleMetadata = MutableStateFlow<Map<String, EffectiveMuscleMetadata>>(emptyMap())
    val exerciseMuscleMetadata: StateFlow<Map<String, EffectiveMuscleMetadata>> =
        _exerciseMuscleMetadata.asStateFlow()

    // Calendar changes commit and update observable Room state before heavier
    // derived analysis. The conflated worker serializes recalculation after edits.
    private val calendarAnalysisRefreshQueue = Channel<Unit>(Channel.CONFLATED)

    init {
        viewModelScope.launch(Dispatchers.Default) {
            for (ignored in calendarAnalysisRefreshQueue) {
                try {
                    refreshAnalysisSummaries()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    android.util.Log.e("CalendarDerivedRefresh", "Calendar committed; analysis refresh failed", failure)
                    _fatigueAnalysisState.value = _fatigueAnalysisState.value.copy(isLoading = false,
                        errorMessage = "분석 갱신에 실패했습니다. 다시 분석을 열어 주세요.")
                }
            }
        }
    }

    private fun refreshCalendarAnalysisLater() {
        // The screen's existing pending/ready state remains the UI authority.
        _fatigueAnalysisState.value = _fatigueAnalysisState.value.copy(isLoading = true)
        weeklyAnalysisSnapshotStore.markDirty()
        calendarAnalysisRefreshQueue.trySend(Unit)
    }

    private val recordDerivedRefresh = RecordDerivedRefreshCoordinator(
        scope = viewModelScope,
        refresh = {
            repository.refreshRecordDerivedState()
            refreshAnalysisSummaries()
        },
        onFailure = { android.util.Log.e("RecordDerivedRefresh", "Raw record saved; derived refresh failed", it) }
    )

    init {
        viewModelScope.launch {
            var owner = authSessionManager.session.value?.userId
            authSessionManager.session.collect { session ->
                if (owner != session?.userId) clearAiPreviews()
                owner = session?.userId
                val current = _cloudAuthState.value
                _cloudAuthState.value = current.copy(
                    status = if (session == null) CloudAuthStatus.LOGGED_OUT else CloudAuthStatus.LOGGED_IN,
                    session = session,
                    firstLaunchChoiceRequired = authRepository.firstLaunchChoiceRequired(),
                    message = if (session == null) null else current.message
                )
            }
        }
        viewModelScope.launch {
            val refresh = authRepository.refreshIfNeededDetailed()
            val refreshedSession = when (refresh) {
                is CloudAuthRefreshResult.Valid -> refresh.session
                is CloudAuthRefreshResult.TransientFailure -> refresh.session
                is CloudAuthRefreshResult.TerminalFailure,
                CloudAuthRefreshResult.NoSession -> null
            }
            _cloudAuthState.value = _cloudAuthState.value.copy(
                status = if (refreshedSession == null) CloudAuthStatus.LOGGED_OUT else CloudAuthStatus.LOGGED_IN,
                session = refreshedSession,
                message = when (refresh) {
                    is CloudAuthRefreshResult.TransientFailure -> refresh.code
                    is CloudAuthRefreshResult.TerminalFailure -> refresh.code
                    else -> null
                }
            )
            repository.seedIfNeeded()
            com.training.trackplanner.data.CloudBackupScheduler.ensurePeriodic(getApplication())
            repository.reconcileAutomaticCloudBackup(refreshedSession)
            _dataTransferReport.value = repository.latestDataTransferReport()
            refreshExerciseRuntimeMetadataInternal()
            // A killed/coalesced derived job never owns the raw edit. Rebuild from Room on launch.
            repository.refreshRecordDerivedState()
            refreshAnalysisSummaries()
        }
    }

    fun chooseGuest() {
        authRepository.chooseGuest()
        _cloudAuthState.value = _cloudAuthState.value.copy(firstLaunchChoiceRequired = false, message = null)
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            _cloudAuthState.value = _cloudAuthState.value.copy(message = "AUTHENTICATING")
            when (val result = authRepository.signInWithGoogle(activity)) {
                is CloudAuthResult.Success -> {
                    val entryResult = runCatching { repository.cloudAccountEntrySnapshot(result.session) }
                    if (entryResult.isFailure) {
                        // Authentication succeeded, but without a trusted CURRENT answer no
                        // account bind or upload is safe. Keep local Guest data untouched.
                        _cloudAuthState.value = CloudAuthUiState(
                            status = CloudAuthStatus.LOGGED_IN,
                            session = result.session,
                            firstLaunchChoiceRequired = false,
                            message = "CLOUD_CURRENT_DISCOVERY_FAILED"
                        )
                        return@launch
                    }
                    val entry = entryResult.getOrThrow()
                    val action = CloudAccountEntryClassifier.classify(entry, result.session.userId)
                    when (action) {
                        CloudAccountEntryAction.ADOPT_GUEST_LOCAL_DATA -> {
                            runCatching {
                                repository.bindCloudAccountIfSafe(result.session.userId)
                                repository.uploadCloudBackup(result.session)
                            }.onSuccess { upload ->
                                _cloudAuthState.value = CloudAuthUiState(
                                    status = CloudAuthStatus.LOGGED_IN,
                                    session = result.session,
                                    firstLaunchChoiceRequired = false,
                                    message = if (upload.acknowledged) "BACKUP_CURRENT"
                                    else "BACKUP_UPLOADED_PENDING"
                                )
                            }.onFailure { error ->
                                _cloudAuthState.value = CloudAuthUiState(
                                    status = CloudAuthStatus.LOGGED_IN,
                                    session = result.session,
                                    firstLaunchChoiceRequired = false,
                                    message = error.message ?: "CLOUD_UPLOAD_FAILED"
                                )
                            }
                        }
                        CloudAccountEntryAction.ENABLE_CLOUD,
                        CloudAccountEntryAction.RESUME_SAME_ACCOUNT -> {
                            repository.bindCloudAccountIfSafe(result.session.userId)
                            repository.reconcileAutomaticCloudBackup(result.session)
                            _cloudAuthState.value = CloudAuthUiState(
                                status = CloudAuthStatus.LOGGED_IN,
                                session = result.session,
                                firstLaunchChoiceRequired = false
                            )
                        }
                        CloudAccountEntryAction.AUTO_RESTORE_CURRENT -> {
                            repository.bindCloudAccountIfSafe(result.session.userId)
                            _cloudAuthState.value = CloudAuthUiState(
                                status = CloudAuthStatus.LOGGED_IN,
                                session = result.session,
                                firstLaunchChoiceRequired = false
                            )
                            prepareCloudRestore(result.session, entry.cloudCurrentBackupId)
                        }
                        CloudAccountEntryAction.REQUIRE_ACCOUNT_ARCHIVE -> _cloudAuthState.value = CloudAuthUiState(
                            status = CloudAuthStatus.LOGGED_IN,
                            session = result.session,
                            firstLaunchChoiceRequired = false,
                            message = "ACCOUNT_ARCHIVE_REQUIRED"
                        )
                        CloudAccountEntryAction.REQUIRE_GUEST_CLOUD_COMPARISON -> _cloudAuthState.value = CloudAuthUiState(
                            status = CloudAuthStatus.LOGGED_IN,
                            session = result.session,
                            firstLaunchChoiceRequired = false,
                            message = "GUEST_CLOUD_COMPARISON_REQUIRED"
                        )
                        CloudAccountEntryAction.REQUIRE_CLOUD_CURRENT_DISCOVERY -> _cloudAuthState.value = CloudAuthUiState(
                            status = CloudAuthStatus.LOGGED_IN,
                            session = result.session,
                            firstLaunchChoiceRequired = false,
                            message = "CLOUD_CURRENT_DISCOVERY_FAILED"
                        )
                    }
                }
                is CloudAuthResult.Failure -> {
                    val existing = authRepository.currentSession()
                    _cloudAuthState.value = _cloudAuthState.value.copy(
                        status = if (existing == null) CloudAuthStatus.LOGGED_OUT else CloudAuthStatus.LOGGED_IN,
                        session = existing,
                        message = result.code
                    )
                }
            }
        }
    }

    private val accountDeleteRunning = AtomicBoolean(false)
    private val accountDeletionClient = AccountDeletionClient()

    fun deleteCloudAccount(activity: Activity, onResult: (String?, Boolean) -> Unit) {
        if (!accountDeleteRunning.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val current = authRepository.currentSession()
                if (current == null) {
                    onResult("로그인한 계정이 없습니다.", false)
                    return@launch
                }
                val reauth = when (val check = authRepository.reauthenticateForAccountDeletion(activity)) {
                    is CloudAuthResult.Success -> check
                    is CloudAuthResult.Failure -> {
                        onResult(AccountDeletionError.message(check.code), false)
                        return@launch
                    }
                }
                val fresh = reauth.session
                if (!fresh.userId.equals(current.userId, ignoreCase = true)) {
                    onResult(AccountDeletionError.message("GOOGLE_ACCOUNT_MISMATCH"), false)
                    return@launch
                }
                // The server checks the JWT as well as the public-share
                // preservation contract before deleting anything.
                val deletion = accountDeletionClient.delete(fresh, requireNotNull(reauth.googleProof), requireNotNull(reauth.nonce))
                com.training.trackplanner.data.CloudBackupScheduler.cancel(getApplication())
                authRepository.logout()
                _cloudAuthState.value = CloudAuthUiState(
                    status = CloudAuthStatus.LOGGED_OUT,
                    firstLaunchChoiceRequired = false
                )
                try {
                    repository.purgeLocalAccountData()
                    refreshExerciseRuntimeMetadataInternal()
                    refreshAnalysisSummaries()
                    onResult(null, deletion.backupCleanupPending)
                } catch (error: Exception) {
                    android.util.Log.e("AccountDelete", "Server deleted; local purge failed", error)
                    onResult("서버 계정은 삭제됐지만 휴대폰 기록 정리가 완료되지 않았습니다. 앱 데이터를 삭제한 뒤 다시 실행해 주세요.", deletion.backupCleanupPending)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("AccountDelete", "Account deletion failed", error)
                onResult(AccountDeletionError.message(error.message.orEmpty()), false)
            } finally {
                accountDeleteRunning.set(false)
            }
        }
    }

    fun logoutCloud() {
        authRepository.logout()
        com.training.trackplanner.data.CloudBackupScheduler.cancel(getApplication())
        _cloudAuthState.value = CloudAuthUiState(
            status = CloudAuthStatus.LOGGED_OUT,
            firstLaunchChoiceRequired = false
        )
    }

    fun setCloudBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val session = authRepository.refreshIfNeeded() ?: return@launch
            repository.setCloudBackupEnabled(enabled, session.userId)
            if (!enabled) com.training.trackplanner.data.CloudBackupScheduler.cancel(getApplication())
        }
    }

    fun uploadCloudBackup(onCompleted: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val session = authRepository.refreshIfNeeded()
            if (session == null) {
                _cloudAuthState.value = _cloudAuthState.value.copy(message = "LOGIN_REQUIRED")
                onCompleted(false, "LOGIN_REQUIRED")
                return@launch
            }
            _cloudAuthState.value = _cloudAuthState.value.copy(session = session, status = CloudAuthStatus.LOGGED_IN)
            val snapshot = try {
                repository.cloudAccountEntrySnapshot(session)
            } catch (_: Throwable) {
                // Unknown CURRENT is fail-closed: keep Guest/local data and let the user retry.
                _cloudAuthState.value = _cloudAuthState.value.copy(message = "CLOUD_CURRENT_DISCOVERY_FAILED")
                onCompleted(false, "CLOUD_CURRENT_DISCOVERY_FAILED")
                return@launch
            }
            runCatching {
                when (CloudAccountEntryClassifier.classify(snapshot, session.userId)) {
                    CloudAccountEntryAction.ENABLE_CLOUD,
                    CloudAccountEntryAction.RESUME_SAME_ACCOUNT -> repository.uploadCloudBackup(session)
                    CloudAccountEntryAction.ADOPT_GUEST_LOCAL_DATA -> {
                        repository.bindCloudAccountIfSafe(session.userId)
                        repository.uploadCloudBackup(session)
                    }
                    CloudAccountEntryAction.AUTO_RESTORE_CURRENT -> error("AUTO_RESTORE_REQUIRED")
                    CloudAccountEntryAction.REQUIRE_GUEST_CLOUD_COMPARISON -> error("GUEST_CLOUD_COMPARISON_REQUIRED")
                    CloudAccountEntryAction.REQUIRE_CLOUD_CURRENT_DISCOVERY -> error("CLOUD_CURRENT_DISCOVERY_REQUIRED")
                    CloudAccountEntryAction.REQUIRE_ACCOUNT_ARCHIVE -> error("ACCOUNT_ARCHIVE_REQUIRED")
                }
            }.onSuccess { result ->
                _cloudAuthState.value = _cloudAuthState.value.copy(
                    message = if (result.acknowledged) "BACKUP_CURRENT" else "BACKUP_UPLOADED_PENDING"
                )
                onCompleted(result.acknowledged, if (result.acknowledged) null else "BACKUP_UPLOADED_PENDING")
            }.onFailure { error ->
                val code = error.message ?: "CLOUD_UPLOAD_FAILED"
                if (code == "LINEAGE_CONFLICT" || code == "GUEST_CLOUD_COMPARISON_REQUIRED") {
                    _cloudConflictCurrent.value = runCatching {
                        repository.discoverCloudCurrentFresh(session)
                    }.getOrNull()
                }
                _cloudAuthState.value = _cloudAuthState.value.copy(message = code)
                onCompleted(false, if (_cloudConflictCurrent.value != null &&
                    code in setOf("LINEAGE_CONFLICT", "GUEST_CLOUD_COMPARISON_REQUIRED"))
                    "LINEAGE_CONFLICT" else code)
            }
        }
    }

    /** Called only from the explicit two-choice conflict dialog. */
    internal fun keepLocalAndReplaceCloud(onCompleted: (Boolean, String?) -> Unit) {
        val expected = _cloudConflictCurrent.value?.backupId
        if (expected == null) { onCompleted(false, "CLOUD_CURRENT_DISCOVERY_FAILED"); return }
        viewModelScope.launch {
            val session = authRepository.refreshIfNeeded()
            if (session == null) { onCompleted(false, "LOGIN_REQUIRED"); return@launch }
            runCatching { repository.replaceCloudCurrentWithLocal(session, expected) }
                .onSuccess { result ->
                    if (result.acknowledged) {
                        _cloudConflictCurrent.value = null
                        _cloudAuthState.value = _cloudAuthState.value.copy(message = "BACKUP_CURRENT")
                    }
                    onCompleted(result.acknowledged, if (result.acknowledged) null else "BACKUP_UPLOADED_PENDING")
                }.onFailure { error ->
                    val code = error.message ?: "CLOUD_UPLOAD_FAILED"
                    if (code == "CURRENT_CHANGED") {
                        _cloudConflictCurrent.value = runCatching {
                            repository.discoverCloudCurrentFresh(session)
                        }.getOrNull()
                    }
                    _cloudAuthState.value = _cloudAuthState.value.copy(message = code)
                    onCompleted(false, code)
                }
        }
    }

    /** A SAF export must complete before this destructive action is offered. */
    internal fun saveLocalArchiveBeforeCloudReplace(uri: Uri, onCompleted: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.exportRecordsBackup(uri) { report -> _dataTransferReport.value = report }
            }.onSuccess {
                onCompleted(true, null)
            }.onFailure { error ->
                onCompleted(false, error.message ?: "LOCAL_ARCHIVE_FAILED")
            }
        }
    }

    internal fun keepCloudAndReplaceLocal(onCompleted: (Boolean, String?) -> Unit) {
        val expected = _cloudConflictCurrent.value?.backupId
        if (expected == null) { onCompleted(false, "CLOUD_CURRENT_DISCOVERY_FAILED"); return }
        viewModelScope.launch {
            val session = authRepository.refreshIfNeeded()
            if (session == null) { onCompleted(false, "LOGIN_REQUIRED"); return@launch }
            runCatching { repository.replaceLocalWithCloudCurrent(session, expected) }
                .onSuccess {
                    _cloudConflictCurrent.value = null
                    _cloudAuthState.value = _cloudAuthState.value.copy(message = "BACKUP_CURRENT")
                    onCompleted(true, null)
                    // An analysis rebuild failure must not falsely mark committed data as failed.
                    runCatching { refreshExerciseRuntimeMetadataInternal(); refreshAnalysisSummaries() }
                }.onFailure { error ->
                    val code = error.message ?: "CLOUD_RESTORE_FAILED"
                    _cloudAuthState.value = _cloudAuthState.value.copy(message = code)
                    onCompleted(false, code)
                }
        }
    }

    fun restoreCloudBackup() {
        viewModelScope.launch {
            val session = authRepository.refreshIfNeeded()
            if (session == null) {
                _cloudAuthState.value = _cloudAuthState.value.copy(message = "LOGIN_REQUIRED")
                return@launch
            }
            _cloudAuthState.value = _cloudAuthState.value.copy(session = session, status = CloudAuthStatus.LOGGED_IN)
            val snapshot = try {
                repository.cloudAccountEntrySnapshot(session)
            } catch (_: Throwable) {
                _cloudAuthState.value = _cloudAuthState.value.copy(message = "CLOUD_CURRENT_DISCOVERY_FAILED")
                return@launch
            }
            val backupId = snapshot.cloudCurrentBackupId
            if (backupId.isNullOrBlank()) {
                _cloudAuthState.value = _cloudAuthState.value.copy(message = "NO_CLOUD_BACKUP")
                return@launch
            }
            prepareCloudRestore(session, backupId)
        }
    }

    private suspend fun prepareCloudRestore(session: com.training.trackplanner.data.CloudAuthSession, backupId: String?) {
        if (backupId.isNullOrBlank()) {
            _cloudAuthState.value = _cloudAuthState.value.copy(message = "NO_CLOUD_BACKUP")
            return
        }
        _backupRestoreUiState.value = BackupRestoreUiState.Preparing
        runCatching {
            val downloaded = repository.downloadCloudBackup(session, backupId)
            repository.prepareRecordsRestoreText(downloaded.csv)
        }.onSuccess { preparation ->
            _backupRestoreUiState.value = preparation.initialUiState()
            _cloudAuthState.value = _cloudAuthState.value.copy(message = "CLOUD_BACKUP_READY")
        }.onFailure { error ->
            _backupRestoreUiState.value = BackupRestoreUiState.Failed(error.toBackupRestoreFailureReason())
            _cloudAuthState.value = _cloudAuthState.value.copy(message = "CLOUD_RESTORE_FAILED")
        }
    }

    fun entriesForDate(date: String): Flow<List<WorkoutEntryWithSets>> =
        repository.entriesForDate(date)

    fun smashSpeedsForDate(date: String): Flow<List<SmashSpeedRecord>> =
        repository.observeSmashSpeedsForDate(date)

    fun entryCount(date: String): Flow<Int> =
        repository.entryCount(date)

    fun plannedSetCount(date: String): Flow<Int> =
        repository.plannedSetCount(date)

    fun confirmedSetCount(date: String): Flow<Int> =
        repository.confirmedSetCount(date)

    fun dailySummaries(startDate: String, endDate: String): Flow<List<DailyRecordSummary>> =
        repository.dailySummaries(startDate, endDate)

    fun calendarOfiByDate(startDate: String, endDate: String): Flow<Map<String, Int>> =
        analysisRefreshRevision.map {
            repository.calendarOfiByDate(startDate, endDate)
        }

    fun confirmedExerciseDates(
        startDate: String,
        endDate: String,
        query: String
    ): Flow<List<String>> =
        repository.confirmedExerciseDates(startDate, endDate, query)

    fun programItems(programId: Long): Flow<List<TrainingProgramItem>> =
        repository.programItems(programId)

    val progressionTracks = repository.progressionTracks
    suspend fun programEditorSnapshot(programId: Long) = repository.programEditorSnapshot(programId)
    suspend fun progressionDraftContext() = repository.progressionDraftContext()
    val progressionItems = repository.progressionItems
    val programWorkoutLinks = repository.programWorkoutLinks
    val appliedWorkoutEntries = repository.appliedWorkoutEntries
    val progressionSuggestions = repository.progressionSuggestions
    val programPrescriptions = repository.programPrescriptions
    private val _bCoachPostConfirmOutcomes =
        MutableStateFlow<Map<Long, com.training.trackplanner.data.v22.BCoachPostConfirmOutcome>>(emptyMap())
    val bCoachPostConfirmOutcomes:
        StateFlow<Map<Long, com.training.trackplanner.data.v22.BCoachPostConfirmOutcome>> =
        _bCoachPostConfirmOutcomes.asStateFlow()

    suspend fun recheckBCoachAfterConfirmedSquat(
        entryId: Long
    ): com.training.trackplanner.data.v22.BCoachPostConfirmOutcome {
        val result = try {
            repository.progressBCoachAfterConfirmedSquat(entryId)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            android.util.Log.e("BCoachGateH", "After-confirm progression failed", failure)
            com.training.trackplanner.data.v22.BCoachPostConfirmOutcome(
                sourceEntryId = entryId, status = "RECONCILIATION_ERROR"
            )
        }
        _bCoachPostConfirmOutcomes.value =
            _bCoachPostConfirmOutcomes.value + (entryId to result)
        return result
    }

    fun retryBCoachAfterConfirmedSquat(entryId: Long) {
        viewModelScope.launch { recheckBCoachAfterConfirmedSquat(entryId) }
    }

    fun refreshProgression() { viewModelScope.launch { repository.refreshProgression() } }
    suspend fun inspectBCoachLinkedSquatNextWeek(
        entryId: Long
    ): com.training.trackplanner.data.v22.BCoachLinkedSquatNextWeekProposal =
        repository.inspectBCoachLinkedSquatNextWeek(entryId)

    fun approveBCoachLinkedSquatNextWeek(
        entryId: Long, expectedFingerprint: String, onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = runCatching {
                repository.approveBCoachLinkedSquatNextWeek(entryId, expectedFingerprint)
            }.getOrDefault(false)
            onResult(result)
        }
    }
    fun configureProgression(itemId: Long, linkMode: com.training.trackplanner.data.ProgressionLinkMode,
        trackId: String?, role: com.training.trackplanner.data.ProgressionRole,
        mode: com.training.trackplanner.data.ProgressionMode, rule: com.training.trackplanner.data.ProgressionRule) {
        viewModelScope.launch { repository.configureProgression(itemId, linkMode, trackId, role, mode, rule) }
    }
    fun resolveProgression(id: String, resolution: com.training.trackplanner.data.ProgressionResolution, kg: Double?, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(repository.resolveProgression(id, resolution, kg)) }
    }

    fun programItemSets(programId: Long): Flow<List<TrainingProgramItemSet>> =
        repository.programItemSets(programId)

    fun checkInForDate(date: String): Flow<DailyCheckIn?> =
        repository.observeCheckInForDate(date)

    fun saveDailyCheckIn(checkIn: DailyCheckIn) {
        viewModelScope.launch {
            repository.upsertDailyCheckIn(checkIn)
            refreshAnalysisSummaries()
        }
    }

    fun fillSleepHoursIfEmpty(date: String, hours: Double, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val applied = runCatching { repository.fillSleepHoursIfEmpty(date, hours) }.getOrDefault(false)
            if (applied) refreshAnalysisSummaries()
            onResult(applied)
        }
    }

    fun replaceSleepHoursFromWatch(date: String, hours: Double, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val applied = runCatching { repository.replaceSleepHoursFromWatch(date, hours) }.getOrDefault(false)
            if (applied) refreshAnalysisSummaries()
            onResult(applied)
        }
    }

    fun applyWatchDurationIfUnchanged(
        entryId: Long, setId: Long, expectedSeconds: Int, newSeconds: Int,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = runCatching {
                repository.applyWatchDurationIfUnchanged(entryId, setId, expectedSeconds, newSeconds)
            }.getOrNull()
            if (result != null) recordDerivedRefresh.afterCommit(result)
            onResult(result != null)
        }
    }

    fun addSmashSpeed(date: String, speedKmh: Double) {
        viewModelScope.launch {
            repository.addSmashSpeed(date, speedKmh)
            refreshAnalysisSummaries()
        }
    }

    fun deleteSmashSpeed(recordId: Long) {
        viewModelScope.launch {
            repository.deleteSmashSpeed(recordId)
            refreshAnalysisSummaries()
        }
    }

    fun addWorkout(date: String, exerciseStableKey: String, onAdded: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val entryId = repository.addWorkoutEntry(date, exerciseStableKey)
            refreshAnalysisSummaries()
            if (entryId > 0) onAdded(entryId)
        }
    }

    fun updateWorkoutEntry(entry: WorkoutEntry) {
        viewModelScope.launch {
            repository.updateWorkoutEntry(entry)
            refreshAnalysisSummaries()
        }
    }

    fun deleteWorkoutEntry(entry: WorkoutEntry) {
        viewModelScope.launch {
            repository.deleteWorkoutEntry(entry)
            refreshAnalysisSummaries()
        }
    }

    fun addSet(entry: WorkoutEntry) {
        viewModelScope.launch {
            repository.addSet(entry)
            refreshAnalysisSummaries()
        }
    }

    fun updateSet(set: com.training.trackplanner.data.RecordSetEdit) {
        viewModelScope.launch {
            repository.updateSet(set)?.let { result ->
                recordDerivedRefresh.afterCommit(result)
                if (result.derivedAnalysisDirty && set.values.confirmed) {
                    // Real sets are already committed; evaluate only linked squat workouts.
                    // Incomplete sets yield an explicit WAITING status without changing plans.
                    recheckBCoachAfterConfirmedSquat(set.values.entryId)
                }
                if (result.newlyConfirmed) publishCommunityActivityAfterConfirmation(set, result)
            }
        }
    }

    private suspend fun publishCommunityActivityAfterConfirmation(
        set: com.training.trackplanner.data.RecordSetEdit,
        result: com.training.trackplanner.data.RecordSetMutationResult
    ) {
        val session = authRepository.currentSession() ?: return
        val entry = withContext(Dispatchers.IO) { communityDatabase.workoutDao().findEntryById(set.values.entryId) } ?: return
        val now = System.currentTimeMillis()
        if (entry.exerciseStableKey == lastCommunityActivityKey && now - lastCommunityActivityAt < 30_000L) return
        lastCommunityActivityKey = entry.exerciseStableKey
        lastCommunityActivityAt = now
        runCatching { CommunityActivityConfirmationPolicy(communityActivityPublisher).publishIfConfirmed(result, session, entry) }
    }

    fun deleteSet(set: WorkoutSet) {
        viewModelScope.launch {
            repository.deleteSet(set)
            refreshAnalysisSummaries()
        }
    }

    fun reorderWorkoutEntries(date: String, orderedEntryIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderWorkoutEntries(date, orderedEntryIds)
        }
    }

    fun createProgram() {
        viewModelScope.launch {
            repository.createProgram()
        }
    }

    fun generateLegacyAutoSkeleton(
        request: LegacyAutoRequest,
        onResult: (LegacyAutoSkeleton) -> Unit
    ) {
        if (_programBuildProgress.value is ProgramBuildProgressState.Running) return
        viewModelScope.launch {
            _programBuildProgress.value = ProgramBuildProgressState.Running(
                progressPercent = 10,
                message = "입력 조건을 확인하는 중입니다."
            )
            runCatching {
                withTimeout(12_000) {
                    _programBuildProgress.value = ProgramBuildProgressState.Running(
                        progressPercent = 25,
                        message = "규칙표와 운동 풀을 확인하는 중입니다."
                    )
                    val generated = withContext(Dispatchers.Default) {
                        _programBuildProgress.value = ProgramBuildProgressState.Running(
                            progressPercent = 40,
                            message = "주차와 요일 슬롯을 배치하는 중입니다."
                        )
                        repository.generateLegacyAutoSkeleton(request)
                    }
                    _programBuildProgress.value = ProgramBuildProgressState.Running(
                        progressPercent = 85,
                        message = "메인 운동과 보조운동을 정리하는 중입니다."
                    )
                    generated
                }
            }.onSuccess { generated ->
                _programBuildProgress.value = ProgramBuildProgressState.Running(
                    progressPercent = 95,
                    message = "최종 프로그램을 정리하는 중입니다."
                )
                _programBuildProgress.value = ProgramBuildProgressState.Completed(
                    summary = generated.optimizationSummary
                )
                onResult(generated)
            }.onFailure { error ->
                _programBuildProgress.value = ProgramBuildProgressState.Failed(
                    message = if (error is TimeoutCancellationException) {
                        "자동 골자 생성 시간이 길어졌습니다. 조건을 조금 줄이고 다시 시도해 주세요."
                    } else {
                        error.message ?: "자동 골자 생성에 실패했습니다."
                    }
                )
            }
        }
    }

    fun generateV22Program(
        request: com.training.trackplanner.data.v22.V22GenerationRequest,
        onResult: (com.training.trackplanner.data.v22.V22GeneratedProgram) -> Unit
    ) {
        if (_programBuildProgress.value is ProgramBuildProgressState.Running) return
        viewModelScope.launch {
            _programBuildProgress.value = ProgramBuildProgressState.Running(10, "V2-2 기록을 확인하는 중입니다.")
            runCatching {
                withContext(Dispatchers.Default) { repository.generateV22Program(request) }
            }.onSuccess { generated ->
                _programBuildProgress.value = ProgramBuildProgressState.Completed(generated.skeleton.optimizationSummary)
                onResult(generated)
            }.onFailure { error ->
                _programBuildProgress.value = ProgramBuildProgressState.Failed(
                    error.message ?: "V2-2 프로그램 생성에 실패했습니다."
                )
            }
        }
    }

    private val personalizedGenerationRunner by lazy { PersonalizedGenerationRunner(viewModelScope, _programBuildProgress) }

    fun generatePersonalizedProgram(
        request: ProgramSkeletonRequest,
        answers: PersonalizedPlanningAnswers = PersonalizedPlanningAnswers(),
        existingProgramId: Long? = null,
        onOutcome: (PersonalizedPlanningOutcome) -> Unit
    ) {
        val frozenAnswers = answers.copy(values = answers.values.toMap())
        personalizedGenerationRunner.launch({ progress ->
            repository.generatePersonalizedProgram(request, frozenAnswers,
                PersonalizedGenerationConstraints(explicitSessionMinutes = request.sessionMinutes), progress = progress,
                existingProgramId = existingProgramId)
        }) { outcome ->
                when (outcome) {
                    is PersonalizedPlanningOutcome.Questions -> _programBuildProgress.value = ProgramBuildProgressState.Idle
                    is PersonalizedPlanningOutcome.Generated -> {
                        _programBuildProgress.value = ProgramBuildProgressState.Running(100, "프로그램 구성을 완료했습니다.")
                        _programBuildProgress.value = ProgramBuildProgressState.Completed(outcome.skeleton.optimizationSummary)
                    }
                }
                onOutcome(outcome)
        }
    }

    fun preparePersonalizedProgram(
        request: ProgramSkeletonRequest,
        constraints: PersonalizedGenerationConstraints,
        onPrepared: (PersonalizedPlanningPreflight) -> Unit
    ) {
        personalizedGenerationRunner.launch({ progress ->
            repository.preparePersonalizedProgram(request, constraints, progress = progress)
        }) { preflight ->
                _programBuildProgress.value = ProgramBuildProgressState.Idle
                onPrepared(preflight)
        }
    }

    fun generatePreparedPersonalizedProgram(
        preflight: PersonalizedPlanningPreflight,
        answers: PersonalizedPlanningAnswers,
        existingProgramId: Long? = null,
        onResult: (GeneratedProgramSkeleton) -> Unit
    ) {
        val frozenAnswers = answers.copy(values = answers.values.toMap())
        personalizedGenerationRunner.launch({ progress ->
            repository.generatePreparedPersonalizedProgram(preflight, frozenAnswers, progress, existingProgramId)
        }) { generated ->
                _programBuildProgress.value = ProgramBuildProgressState.Running(100, "프로그램 구성을 완료했습니다.")
                _programBuildProgress.value = ProgramBuildProgressState.Completed(generated.optimizationSummary)
                onResult(generated)
        }
    }

    fun saveLegacyAutoProgram(existingProgramId: Long?, skeleton: LegacyAutoSkeleton,
        progressionDraft: com.training.trackplanner.data.LegacyProgressionDraft, onSaved: (Long) -> Unit) {
        viewModelScope.launch { onSaved(repository.saveLegacyAutoProgram(existingProgramId, skeleton, progressionDraft)) }
    }

    fun saveGeneratedProgram(
        existingProgramId: Long?,
        skeleton: GeneratedProgramSkeleton,
        onSaved: (Long) -> Unit,
        onError: (Exception) -> Unit
    ) {
        viewModelScope.launch {
            val programId = try {
                repository.saveGeneratedProgram(existingProgramId, skeleton)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.w("ProgramSave", "Generated program was not saved", error)
                onError(error)
                return@launch
            }
            onSaved(programId)
        }
    }

    fun deleteProgram(
        programId: Long,
        onDeleted: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.deleteProgram(programId)
                stagedProgramDrafts.values.filter { it.sourceProgramId == programId }.forEach {
                    aiPrograms.remove(it.draftId)?.generated(null)
                }
                onDeleted()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Preserve the full exception in logcat while showing a useful
                // failure phase without requiring the user to collect device logs.
                android.util.Log.e("ProgramDelete", "Failed to delete program id=$programId", error)
                // The full database-specific validation error is visible in a
                // dialog, so users do not need ADB just to identify the cause.
                val message = com.training.trackplanner.data.ProgramDeleteFailureMessage.describe(error)
                onError(message)
            }
        }
    }

    fun addExerciseToProgram(
        programId: Long,
        weekNumber: Int,
        dayOfWeek: Int,
        exerciseStableKey: String
    ) {
        viewModelScope.launch {
            repository.addExerciseToProgram(programId, weekNumber, dayOfWeek, exerciseStableKey)
        }
    }

    fun updateProgramItem(item: TrainingProgramItem) {
        viewModelScope.launch {
            repository.updateProgramItem(item)
        }
    }

    fun deleteProgramItem(item: TrainingProgramItem) {
        viewModelScope.launch {
            repository.deleteProgramItem(item)
        }
    }

    fun loadRecordRangeProgramSummary(
        firstDate: String,
        secondDate: String,
        onResult: (RecordRangeProgramSummary) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.recordRangeProgramSummary(firstDate, secondDate))
        }
    }

    fun createProgramFromRecordRange(
        firstDate: String,
        secondDate: String,
        name: String,
        onSaved: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.createProgramFromRecordRange(firstDate, secondDate, name)
            }.onSuccess(onSaved).onFailure { error ->
                onError(error.message ?: "프로그램을 저장하지 못했습니다.")
            }
        }
    }

    fun applyProgram(
        programId: Long,
        startDate: String,
        mode: ProgramApplyMode,
        onResult: (String?) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.applyProgramToDates(programId, startDate, mode)
                onResult(null) // Raw records committed; derived analysis is separate.
                try {
                    refreshAnalysisSummaries()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    android.util.Log.e("ProgramApply", "Applied; derived analysis refresh failed", error)
                    _fatigueAnalysisState.value = _fatigueAnalysisState.value.copy(
                        isLoading = false,
                        errorMessage = "계획은 적용됐지만 분석 갱신에 실패했습니다. 분석 화면을 다시 열어 주세요."
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("ProgramApply", "Program apply failed", error)
                onResult(ProgramApplyErrorMessage.from(error))
            }
        }
    }

    fun checkProgramDateConflicts(
        programId: Long,
        startDate: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.programHasDateConflicts(programId, startDate))
        }
    }

    fun loadProgramApplyConflictSummary(
        programId: Long,
        startDate: String,
        onResult: (ProgramApplyConflictSummary) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                onResult(repository.programApplyConflictSummary(programId, startDate))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("ProgramApply", "Conflict preflight failed", error)
                onError(ProgramApplyErrorMessage.from(error))
            }
        }
    }

    fun saveInitialUserProfile(profile: InitialUserProfile) {
        viewModelScope.launch {
            repository.saveInitialUserProfile(profile)
            refreshAnalysisSummaries()
        }
    }

    fun loadCalendarConflictSummary(
        dates: List<String>,
        onResult: (CalendarConflictSummary) -> Unit
    ) {
        viewModelScope.launch {
            onResult(repository.calendarConflictSummary(dates))
        }
    }

    fun copyDate(
        sourceDate: String,
        targetDate: String,
        keepConfirmed: Boolean,
        conflictMode: CalendarConflictMode
    ) {
        viewModelScope.launch {
            repository.copyDate(sourceDate, targetDate, keepConfirmed, conflictMode)
            refreshAnalysisSummaries()
        }
    }

    fun moveDate(
        sourceDate: String,
        targetDate: String,
        conflictMode: CalendarConflictMode
    ) {
        viewModelScope.launch {
            repository.moveDate(sourceDate, targetDate, conflictMode)
            refreshAnalysisSummaries()
        }
    }

    fun pushFuturePlan(
        startDate: String,
        dayCount: Int,
        onResult: (com.training.trackplanner.data.PlanPushResult) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!planPushGuard.compareAndSet(false, true)) return
        _planPushInProgress.value = true
        viewModelScope.launch {
            try {
                val result = repository.pushFuturePlan(startDate, dayCount)
                if (result.shifted) refreshCalendarAnalysisLater()
                onResult(result)
            } catch (error: Exception) {
                onError(error.message.orEmpty())
            } finally {
                _planPushInProgress.value = false
                planPushGuard.set(false)
            }
        }
    }

    fun deleteDate(date: String) {
        viewModelScope.launch {
            repository.deleteDate(date)
            refreshCalendarAnalysisLater()
        }
    }

    fun deleteDateRange(startDate: String, endDate: String, includeConfirmed: Boolean) {
        viewModelScope.launch {
            repository.deleteDateRange(startDate, endDate, includeConfirmed)
            refreshCalendarAnalysisLater()
        }
    }

    fun setExerciseActive(exerciseStableKey: String, active: Boolean) {
        viewModelScope.launch {
            repository.setExerciseActive(exerciseStableKey, active)
            refreshAnalysisSummaries()
        }
    }

    fun loadExerciseEditor(
        exerciseStableKey: String?,
        onLoaded: (ExerciseRuntimeMetadataEditorData) -> Unit
    ) {
        viewModelScope.launch {
            onLoaded(repository.exerciseEditorData(exerciseStableKey))
        }
    }

    fun refreshExerciseRuntimeMetadata() {
        viewModelScope.launch { refreshExerciseRuntimeMetadataInternal() }
    }

    fun saveExerciseEditor(
        data: ExerciseRuntimeMetadataEditorData,
        onResult: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val result = runCatching { repository.saveExerciseEditor(data) }
            onResult(result)
            if (result.isSuccess) {
                refreshExerciseRuntimeMetadataInternal()
                refreshAnalysisSummaries()
            }
        }
    }

    fun resetExerciseMetadataOverride(
        exerciseStableKey: String,
        onResult: (Result<Boolean>) -> Unit
    ) {
        viewModelScope.launch {
            val result = runCatching { repository.resetExerciseMetadataOverride(exerciseStableKey) }
            if (result.isSuccess) {
                refreshExerciseRuntimeMetadataInternal()
                refreshAnalysisSummaries()
            }
            onResult(result)
        }
    }

    /** Confirmation advances exactly one user-owned exercise; the queue survives app restarts. */
    fun confirmCustomMuscleRoleReview(
        stableKey: String,
        roles: List<com.training.trackplanner.data.CanonicalMuscleRoleEntry>,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = runCatching { repository.confirmCustomMuscleRoles(stableKey, roles) }
            if (result.isSuccess) {
                refreshExerciseRuntimeMetadataInternal()
                refreshAnalysisSummaries()
            }
            onResult(result)
        }
    }

    private suspend fun refreshExerciseRuntimeMetadataInternal() {
        _exerciseRuntimeMetadata.value = repository.resolvedRuntimeMetadataByExerciseStableKey()
        // Same lifecycle as the editor save/reset and initial seed reconciliation.
        _exerciseMuscleMetadata.value = repository.resolvedMuscleMetadataByStableKey()
        _pendingCustomMuscleRoleReviews.value = repository.pendingCustomMuscleRoleReviews()
    }

    fun deleteExerciseIfUnused(exerciseStableKey: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteExerciseIfUnused(exerciseStableKey)
            onResult(result.deleted)
            refreshAnalysisSummaries()
        }
    }

    fun copyDateRangeAsPlan(
        sourceStart: String,
        sourceEnd: String,
        targetStart: String,
        conflictMode: CalendarConflictMode,
        keepConfirmed: Boolean = false
    ) {
        viewModelScope.launch {
            repository.copyDateRangeAsPlan(
                sourceStart = sourceStart,
                sourceEnd = sourceEnd,
                targetStart = targetStart,
                conflictMode = conflictMode,
                keepConfirmed = keepConfirmed
            )
            refreshAnalysisSummaries()
        }
    }

    fun refreshTodayReadiness() {
        viewModelScope.launch {
            refreshAnalysisSummaries()
        }
    }

    fun refreshPerformanceTrend() {
        viewModelScope.launch {
            refreshAnalysisSummaries()
        }
    }

    internal fun prepareTimeSeriesAnalysis(request: StrictLabAnalysisRequest) {
        timeSeriesAnalysisCoordinator.updateRequest(request)
    }

    internal fun runTimeSeriesAnalysis(request: StrictLabAnalysisRequest) {
        timeSeriesAnalysisCoordinator.analyze(request)
    }

    internal fun retryTimeSeriesAnalysis() {
        timeSeriesAnalysisCoordinator.retry()
    }

    internal fun cancelTimeSeriesAnalysis() {
        timeSeriesAnalysisCoordinator.cancel()
    }

    fun retryStrengthAnalysisFromRawHistory() {
        if (_strengthAnalysisRebuildRunning.value) return
        _strengthAnalysisRebuildRunning.value = true
        viewModelScope.launch {
            try {
                _performanceTrendSummary.value = repository.rebuildStrengthAnalysisFromRawHistory()
            } finally {
                _strengthAnalysisRebuildRunning.value = false
            }
        }
    }

    fun selectFatigueAnalysisPeriod(period: FatigueAnalysisPeriod) {
        rebuildFatigueAnalysis(period = period)
    }

    fun toggleFatigueTrendTarget(target: FatigueTarget) {
        val selected = _fatigueAnalysisState.value.detail.selectedFatigueTargets.toMutableSet()
        if (target in selected && selected.size > 1) selected.remove(target) else selected.add(target)
        rebuildFatigueAnalysis(selectedTargets = selected)
    }

    fun selectFatigueContributionTarget(target: FatigueTarget) {
        contributionSourcesUserSelected = false
        rebuildFatigueAnalysis(contributionTarget = target, selectedSourceKeys = emptySet())
    }

    fun selectFatigueContributionGrouping(grouping: ContributionGrouping) {
        contributionSourcesUserSelected = false
        rebuildFatigueAnalysis(grouping = grouping, selectedSourceKeys = emptySet())
    }

    fun selectFatigueContributionSources(sourceKeys: Set<String>) {
        contributionSourcesUserSelected = true
        rebuildFatigueAnalysis(
            selectedSourceKeys = sourceKeys,
            defaultSourcesWhenEmpty = false
        )
    }

    fun backupRecords(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.exportRecordsBackup(uri) { report -> _dataTransferReport.value = report }
            }.onSuccess { result ->
                _recordTransferMessage.value = result.summaryText("기록 백업")
            }.onFailure { error ->
                _recordTransferMessage.value = "기록 백업 실패: ${error.message ?: "알 수 없는 오류"}"
            }
        }
    }

    fun restoreRecords(uri: Uri) {
        viewModelScope.launch {
            _backupRestoreUiState.value = BackupRestoreUiState.Preparing
            runCatching {
                repository.prepareRecordsRestore(uri)
            }.onSuccess { preparation ->
                _backupRestoreUiState.value = preparation.initialUiState()
            }.onFailure { error ->
                val reason = error.toBackupRestoreFailureReason()
                _recordTransferMessage.value = restoreFailureText(reason)
                _backupRestoreUiState.value = BackupRestoreUiState.Failed(reason)
            }
        }
    }

    fun chooseWorkoutRestoreMode(mode: WorkoutRestoreMode) {
        val current = _backupRestoreUiState.value as? BackupRestoreUiState.ChooseWorkoutMode ?: return
        _backupRestoreUiState.value = BackupRestoreUiState.ChooseExerciseMode(mode, current.impact)
    }

    fun chooseExerciseRestoreMode(mode: ExerciseListRestoreMode) {
        val current = _backupRestoreUiState.value as? BackupRestoreUiState.ChooseExerciseMode ?: return
        viewModelScope.launch {
            runCatching { repository.planRecordsRestore(current.workoutMode, mode) }
                .onSuccess { impact ->
                    _backupRestoreUiState.value = BackupRestoreUiState.Confirm(
                        workoutMode = current.workoutMode,
                        exerciseMode = mode,
                        impact = impact
                    )
                }
                .onFailure { error ->
                    val reason = error.toBackupRestoreFailureReason()
                    _recordTransferMessage.value = restoreFailureText(reason)
                    _backupRestoreUiState.value = BackupRestoreUiState.Failed(reason)
                }
        }
    }

    fun backToWorkoutRestoreMode() {
        val current = _backupRestoreUiState.value as? BackupRestoreUiState.ChooseExerciseMode ?: return
        if (current.impact.overlappingWorkoutDateCount > 0) {
            _backupRestoreUiState.value = BackupRestoreUiState.ChooseWorkoutMode(current.impact)
        }
    }

    fun backToExerciseRestoreMode() {
        val current = _backupRestoreUiState.value as? BackupRestoreUiState.Confirm ?: return
        _backupRestoreUiState.value = BackupRestoreUiState.ChooseExerciseMode(
            workoutMode = current.workoutMode,
            impact = current.impact
        )
    }

    fun confirmPreparedRecordsRestore() {
        if (_backupRestoreUiState.value !is BackupRestoreUiState.Confirm) return
        viewModelScope.launch {
            _backupRestoreUiState.value = BackupRestoreUiState.Restoring
            runCatching {
                repository.confirmRecordsRestore { report -> _dataTransferReport.value = report }
            }.onSuccess { result ->
                clearAiPreviews()
                _recordTransferMessage.value = result.summaryText("기록 복원")
                _backupRestoreUiState.value = BackupRestoreUiState.Idle
                // Restores may change exercise identities and saved muscle overrides.
                refreshExerciseRuntimeMetadataInternal()
                refreshAnalysisSummaries()
            }.onFailure { error ->
                val reason = error.toBackupRestoreFailureReason()
                _recordTransferMessage.value = restoreFailureText(reason)
                _backupRestoreUiState.value = BackupRestoreUiState.Failed(reason)
            }
        }
    }

    fun cancelPreparedRecordsRestore() {
        repository.cancelPendingRecordsRestore()
        _backupRestoreUiState.value = BackupRestoreUiState.Idle
    }

    private fun Throwable.toBackupRestoreFailureReason(): BackupRestoreFailureReason =
        if (generateSequence(this) { it.cause }.any { it.isStaleRestorePreflight() }) {
            BackupRestoreFailureReason.STALE_PREFLIGHT
        } else {
            BackupRestoreFailureReason.MALFORMED_BACKUP
        }

    private fun Throwable.isStaleRestorePreflight(): Boolean = when (this) {
        is DataTransferFormatException -> diagnosticCode == DataTransferDiagnosticCodes.RESTORE_PREFLIGHT_STALE
        is DataTransferFailure -> report.errors.any {
            it.code == DataTransferDiagnosticCodes.RESTORE_PREFLIGHT_STALE
        }
        else -> false
    }

    private fun restoreFailureText(reason: BackupRestoreFailureReason): String =
        getApplication<Application>().getString(
            when (reason) {
                BackupRestoreFailureReason.MALFORMED_BACKUP -> R.string.restore_malformed_backup
                BackupRestoreFailureReason.STALE_PREFLIGHT -> R.string.restore_stale_preflight
            }
        )

    fun saveLatestDataTransferReport(uri: Uri) {
        val report = _dataTransferReport.value ?: return
        viewModelScope.launch {
            runCatching { repository.saveDataTransferReport(uri, report) }
                .onFailure { error ->
                    _recordTransferMessage.value =
                        "진단 보고서 저장 실패: ${error.message ?: "알 수 없는 오류"}"
                }
        }
    }

    private suspend fun refreshAnalysisSummaries() {
        analysisRefreshRevision.value += 1
        runCatching {
            repository.fatigueAnalysisHistory()
        }.onSuccess { history ->
            fatigueAnalysisHistory = history
            rebuildFatigueAnalysis()
            val today = history.lastOrNull()?.state?.date ?: currentDate
            val checkIns = repository.recentCheckIns(
                today.minusDays(13).toString(),
                today.toString()
            )
            coachFatigueCauses = CoachFatigueCauseAnalyzer().analyze(
                today = today,
                history = history,
                checkIns = checkIns
            )
            coachCheckInGuidance = CoachCheckInInterpreter().guidance(
                checkIn = checkIns.lastOrNull { it.date == today.toString() },
                objectiveFatigue = history.lastOrNull()?.state
            )
            _coachingSignalsSummary.value = repository.coachingSignalsSummary(history)
            rebuildCoachAnalysisInsight()
        }.onFailure {
            _fatigueAnalysisState.value = _fatigueAnalysisState.value.copy(
                isLoading = false,
                errorMessage = "피로도 기록을 불러오지 못했습니다."
            )
        }
        val phaseStatus = runCatching {
            repository.phaseAwareTodayStatus()
        }.onSuccess { status ->
            _phaseAwareTodayStatus.value = status
            _todayReadinessSummary.value = status.current
            rebuildFatigueAnalysis()
        }.getOrNull()
        runCatching {
            repository.homeTodaySummary(phaseStatus)
        }.onSuccess { summary ->
            _homeTodaySummary.value = summary
            rebuildFatigueAnalysis()
        }
        phaseStatus?.current ?: runCatching {
            repository.todayReadinessSummary()
        }.onSuccess { summary ->
            _todayReadinessSummary.value = summary
            rebuildFatigueAnalysis()
        }.getOrNull()
        runCatching {
            repository.performanceTrendSummary()
        }.onSuccess { summary ->
            _performanceTrendSummary.value = summary
            weeklyAnalysisSnapshotStore.markDirty()
        }
        runCatching {
            repository.connectiveTissueState()
        }.onSuccess { state ->
            _connectiveTissueState.value = state
        }
    }

    private fun rebuildFatigueAnalysis(
        period: FatigueAnalysisPeriod = _fatigueAnalysisState.value.detail.selectedPeriod,
        selectedTargets: Set<FatigueTarget> = _fatigueAnalysisState.value.detail.selectedFatigueTargets,
        contributionTarget: FatigueTarget = _fatigueAnalysisState.value.detail.contributionTarget,
        grouping: ContributionGrouping = _fatigueAnalysisState.value.detail.contributionGrouping,
        selectedSourceKeys: Set<String> = _fatigueAnalysisState.value.detail.selectedContributionSourceKeys,
        defaultSourcesWhenEmpty: Boolean = !contributionSourcesUserSelected
    ) {
        _fatigueAnalysisState.value = FatigueAnalysisMapper.map(
            history = fatigueAnalysisHistory,
            period = period,
            selectedTargets = selectedTargets,
            contributionTarget = contributionTarget,
            grouping = grouping,
            selectedSourceKeys = selectedSourceKeys,
            defaultSourcesWhenEmpty = defaultSourcesWhenEmpty,
            projectedOverallFatigueScore = _homeTodaySummary.value.projectedFatigueScore?.toDouble()
                ?: _homeTodaySummary.value.projectedFatigueSeries?.lastOrNull()?.value,
            hasRemainingUnconfirmedWork = _homeTodaySummary.value.unconfirmedSetCount > 0
        )
    }

    private fun rebuildCoachAnalysisInsight() {
        _coachAnalysisInsight.value = CoachAnalysisInsightBuilder.combine(
            fatigue = coachFatigueCauses,
            checkInGuidance = coachCheckInGuidance
        )
    }
}
