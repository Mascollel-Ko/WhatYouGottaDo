package com.training.trackplanner

import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontWeight
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import com.training.trackplanner.data.CloudBackupScheduler
import com.training.trackplanner.analysis.coach.AiCoachOAuth
import com.training.trackplanner.data.ExerciseRuntimeMetadataEditorData
import com.training.trackplanner.localization.localizedUiText
import com.training.trackplanner.ui.theme.TrainingTrackPlannerTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var restTimerSessionController: RestTimerSessionController
    private val restTimerTargets = MutableSharedFlow<RestTimerTarget>(replay = 1)
    private val coachReturns = MutableSharedFlow<Unit>(replay = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restTimerSessionController = RestTimerSessionController(this)
        handleRestTimerIntent(intent)
        handleAiCoachReturn(intent)
        setContent {
            TrainingTrackPlannerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TrainingTrackPlannerApp(
                        restTimerSessionController = restTimerSessionController,
                        restTimerTargets = restTimerTargets,
                        coachReturns = coachReturns
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRestTimerIntent(intent)
        handleAiCoachReturn(intent)
    }

    override fun onResume() {
        super.onResume()
        restTimerSessionController.onResume()
        lifecycleScope.launch {
            val context = applicationContext
            CloudBackupScheduler.ensurePeriodic(context)
            val db = com.training.trackplanner.data.TrainingDatabase.get(context)
            val repository = com.training.trackplanner.data.TrainingRepository(db, context)
            // A warm foreground resume does not recreate TrainingViewModel. Keep
            // this reconciliation in addition to cold-start seedIfNeeded().
            try {
                repository.reconcileProgressionOrphans()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("ProgressionCleanup", "Startup orphan reconciliation failed", error)
            }
            val auth = com.training.trackplanner.data.CloudAuthRepository(context)
            repository.reconcileAutomaticCloudBackup(auth.refreshIfNeeded())
        }
    }

    override fun onPause() {
        restTimerSessionController.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        restTimerSessionController.onDestroy()
        super.onDestroy()
    }

    private fun handleRestTimerIntent(intent: android.content.Intent?) {
        RestTimerNavigation.targetFromIntent(intent)?.let { target ->
            restTimerTargets.tryEmit(target)
        }
    }

    private fun handleAiCoachReturn(intent: android.content.Intent?) {
        if (intent?.action == android.content.Intent.ACTION_VIEW && intent.dataString == AiCoachOAuth.BACK_TO_APP) {
            coachReturns.tryEmit(Unit)
        }
    }
}

internal enum class AppTab(val label: String, val icon: ImageVector) {
    Home("홈", Icons.Outlined.Home),
    Record("기록", Icons.Outlined.EditNote),
    Plan("계획", Icons.AutoMirrored.Outlined.EventNote),
    Exercise("운동", Icons.Outlined.FitnessCenter),
    Analysis("분석", Icons.Outlined.Analytics)
}

@Composable
internal fun TrainingTrackPlannerApp(
    restTimerSessionController: RestTimerSessionController,
    restTimerTargets: SharedFlow<RestTimerTarget>,
    viewModel: TrainingViewModel = viewModel(),
    communityViewModel: CommunityViewModel = viewModel(),
    coachReturns: SharedFlow<Unit>? = null
) {
    var showTodayPlan by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Home) }
    var infoRoute by rememberSaveable { mutableStateOf<AppInfoRoute?>(null) }
    var communityRoute by rememberSaveable { mutableStateOf(false) }
    var recordTarget by remember { mutableStateOf<RestTimerTarget?>(null) }
    var recordTargetRequestId by remember { mutableStateOf(0L) }
    var dismissedTimerIdentity by rememberSaveable { mutableStateOf<String?>(null) }
    var addOnRecordOpen by remember { mutableStateOf(false) }
    var resumeOnRecordOpen by remember { mutableStateOf(false) }
    var timerAddExerciseAvailable by remember { mutableStateOf(false) }
    var timerAddExerciseRequest by rememberSaveable { mutableStateOf(0) }
    var onboardingStep by rememberSaveable { mutableStateOf<OnboardingStep?>(null) }
    var onboardingTarget by remember { mutableStateOf<Pair<OnboardingStep, Rect>?>(null) }
    var tutorialApplyRequest by rememberSaveable { mutableStateOf(0) }
    val timerState by restTimerSessionController.state.collectAsState()
    val cloudAuth by viewModel.cloudAuthState.collectAsState()
    val pendingCustomReviews by viewModel.pendingCustomMuscleRoleReviews.collectAsState()
    val backupRestoreUiState by viewModel.backupRestoreUiState.collectAsState()
    var customReviewDeferred by rememberSaveable { mutableStateOf(false) }
    var customReviewData by remember { mutableStateOf<ExerciseRuntimeMetadataEditorData?>(null) }
    val nextCustomReview = pendingCustomReviews.firstOrNull()
    LaunchedEffect(nextCustomReview?.stableKey) {
        customReviewData = null
        nextCustomReview?.stableKey?.let { stableKey ->
            viewModel.loadExerciseEditor(stableKey) { data ->
                if (data.exercise.stableKey == stableKey) customReviewData = data
            }
        }
    }
    val context = LocalContext.current
    val onboardingStore = remember(context) { OnboardingStore(context) }

    LaunchedEffect(onboardingStore, cloudAuth.firstLaunchChoiceRequired) {
        if (!cloudAuth.firstLaunchChoiceRequired && onboardingStep == null && onboardingStore.shouldAutoStart()) {
            onboardingStep = OnboardingStep.HOME_PROGRAM
        }
    }

    LaunchedEffect(restTimerTargets) {
        restTimerTargets.collect { target ->
            recordTargetRequestId += 1
            recordTarget = target.copy(navigationRequestId = recordTargetRequestId)
            infoRoute = null
            selectedTab = AppTab.Record
        }
    }

    LaunchedEffect(coachReturns) {
        coachReturns?.collect {
            val coach = viewModel.aiCoach
            // Preserve the initiating dialog (including an unsaved program) while ChatGPT connects.
            if (!coach.services.state.value.signingIn) {
                coach.browserReturned()
                infoRoute = null
                communityRoute = false
                if (!showTodayPlan) selectedTab = AppTab.Analysis
            }
        }
    }

    BackHandler(enabled = onboardingStep != null || communityRoute || infoRoute != null || selectedTab != AppTab.Home) {
        if (onboardingStep == null) {
            if (communityRoute) {
                communityRoute = false
            } else if (infoRoute != null) {
                infoRoute = infoRoute?.parent
            } else {
                selectedTab = AppTab.Home
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (infoRoute == null && !communityRoute) {
                    Column {
                        if (RestTimerForegroundBarPolicy.visible(timerState, dismissedTimerIdentity)) {
                            RestTimerForegroundBar(
                                state = timerState,
                                onOpenTarget = {
                                    recordTargetRequestId += 1
                                    recordTarget = RestTimerForegroundBarPolicy.target(
                                        timerState,
                                        recordTargetRequestId
                                    )
                                    infoRoute = null
                                    selectedTab = AppTab.Record
                                },
                                onDismiss = {
                                    dismissedTimerIdentity =
                                        RestTimerForegroundBarPolicy.presentationIdentity(timerState)
                                },
                                showAddExercise = selectedTab == AppTab.Record && timerAddExerciseAvailable,
                                onAddExercise = { timerAddExerciseRequest += 1 }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AppBottomNavigation(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            onAnalysisTargetPositioned = { bounds ->
                                if (onboardingStep == OnboardingStep.ANALYSIS_TAB) {
                                    onboardingTarget = OnboardingStep.ANALYSIS_TAB to bounds
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    communityRoute -> CommunityScreen(
                        viewModel = communityViewModel,
                        trainingViewModel = viewModel,
                        onBack = { communityRoute = false }
                    )
                    infoRoute != null -> when (infoRoute) {
                        AppInfoRoute.AppExplanation -> AppExplanationScreen(
                            onBack = { infoRoute = null },
                            onOpenAnalysisGuide = { infoRoute = AppInfoRoute.AnalysisGuide },
                            onOpenCalculationPrinciples = {
                                infoRoute = AppInfoRoute.CalculationPrinciples
                            }
                        )
                        AppInfoRoute.AnalysisGuide -> AnalysisGuideScreen(
                            onBack = { infoRoute = AppInfoRoute.AppExplanation }
                        )
                        AppInfoRoute.CalculationPrinciples -> CalculationPrinciplesScreen(
                            onBack = { infoRoute = AppInfoRoute.AppExplanation }
                        )
                        null -> Unit
                    }
                    else -> when (selectedTab) {
                        AppTab.Home -> HomeScreen(
                            viewModel = viewModel,
                            onNavigate = { selectedTab = it },
                            showProgramTutorial = onboardingStep == OnboardingStep.HOME_PROGRAM,
                            onTodayPlan = {
                                viewModel.todayPlan.open(com.training.trackplanner.analysis.coach.AiCoachScope.OVERALL)
                                showTodayPlan = true
                            },
                            onOpenToday = { addExercise ->
                                recordTarget = null
                                addOnRecordOpen = addExercise
                                resumeOnRecordOpen = !addExercise
                                selectedTab = AppTab.Record
                            },
                            onOpenCommunity = { communityRoute = true },
                            onOpenAppExplanation = {
                                infoRoute = AppInfoRoute.AppExplanation
                            },
                            onProgramTargetPositioned = { bounds ->
                                if (onboardingStep == OnboardingStep.HOME_PROGRAM) {
                                    onboardingTarget = OnboardingStep.HOME_PROGRAM to bounds
                                }
                            }
                        )
                        AppTab.Record -> RecordScreen(
                            viewModel = viewModel,
                            restTimerSessionController = restTimerSessionController,
                            target = recordTarget,
                            openExercisePicker = addOnRecordOpen && recordTarget == null,
                            resumeOnOpen = resumeOnRecordOpen && recordTarget == null,
                            onOpenRequestHandled = {
                                addOnRecordOpen = false
                                resumeOnRecordOpen = false
                            },
                            onOpenPlan = { selectedTab = AppTab.Plan },
                            timerAddExerciseRequest = timerAddExerciseRequest,
                            onTimerAddExerciseAvailabilityChanged = {
                                timerAddExerciseAvailable = it
                            },
                            showOnboardingWorkoutTarget =
                                onboardingStep == OnboardingStep.RECORD_OVERVIEW,
                            onWorkoutTargetPositioned = { bounds ->
                                if (onboardingStep == OnboardingStep.RECORD_OVERVIEW) {
                                    onboardingTarget = OnboardingStep.RECORD_OVERVIEW to bounds
                                }
                            }
                        )
                        AppTab.Plan -> PlanScreen(
                            viewModel = viewModel,
                            onOpenRecord = {
                                selectedTab = AppTab.Record
                                if (onboardingStep == OnboardingStep.PLAN_APPLY) {
                                    onboardingStep = OnboardingStep.RECORD_OVERVIEW
                                }
                            },
                            onShareProgram = { program ->
                                communityViewModel.requestPublication(program)
                                communityRoute = true
                            },
                            tutorialApplyRequest = tutorialApplyRequest,
                            showOnboardingApplyTarget =
                                onboardingStep == OnboardingStep.PLAN_APPLY,
                            onApplyTargetPositioned = { bounds ->
                                if (onboardingStep == OnboardingStep.PLAN_APPLY) {
                                    onboardingTarget = OnboardingStep.PLAN_APPLY to bounds
                                }
                            }
                        )
                        AppTab.Exercise -> ExerciseScreen(
                            viewModel = viewModel,
                            onReviewCustomMuscles = { customReviewDeferred = false },
                            onDeferCustomMuscleReview = { customReviewDeferred = true }
                        )
                        AppTab.Analysis -> AnalysisScreen(viewModel)
                    }
                }
            }
        }

        if (showTodayPlan && selectedTab == AppTab.Home) {
        com.training.trackplanner.analysis.coach.AiPlanDialog(viewModel.todayPlan, viewModel.aiCoach, viewModel.aiModels) {
            viewModel.todayPlan.close()
            showTodayPlan = false
        }
    }

    onboardingStep?.let { step ->
            OnboardingSpotlight(
                step = step,
                targetBounds = onboardingTarget
                    ?.takeIf { (targetStep) -> targetStep == step }
                    ?.second,
                onTargetClick = {
                    when (step) {
                        OnboardingStep.HOME_PROGRAM -> {
                            selectedTab = AppTab.Plan
                            onboardingStep = OnboardingStep.PLAN_APPLY
                        }
                        OnboardingStep.PLAN_APPLY -> tutorialApplyRequest += 1
                        OnboardingStep.ANALYSIS_TAB -> {
                            selectedTab = AppTab.Analysis
                            onboardingStep = OnboardingStep.ANALYSIS_OVERVIEW
                        }
                        OnboardingStep.RECORD_OVERVIEW,
                        OnboardingStep.ANALYSIS_OVERVIEW -> Unit
                    }
                },
                onNext = {
                    when (step) {
                        OnboardingStep.RECORD_OVERVIEW -> {
                            onboardingStep = OnboardingStep.ANALYSIS_TAB
                        }
                        OnboardingStep.ANALYSIS_OVERVIEW -> {
                            onboardingStore.complete()
                            onboardingStep = null
                        }
                        else -> Unit
                    }
                },
                onSkip = {
                    onboardingStore.skip()
                    onboardingStep = null
                }
            )
        }
        // Display after normal first-launch onboarding and after any backup
        // restore has finished. Unconfirmed exercises remain in the queue.
        if (!customReviewDeferred &&
            !cloudAuth.firstLaunchChoiceRequired &&
            onboardingStep == null &&
            backupRestoreUiState == BackupRestoreUiState.Idle &&
            nextCustomReview != null
        ) {
            customReviewData
                ?.takeIf { it.exercise.stableKey == nextCustomReview.stableKey }
                ?.let { data ->
                    CustomMuscleRoleReviewDialog(
                        initial = data,
                        remaining = pendingCustomReviews.size,
                        onLater = { customReviewDeferred = true },
                        onConfirm = { roles, result ->
                            viewModel.confirmCustomMuscleRoleReview(
                                nextCustomReview.stableKey, roles, result
                            )
                        }
                    )
                }
        }
    }
}

@Composable
internal fun AppBottomNavigation(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    onAnalysisTargetPositioned: (Rect) -> Unit = {}
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        AppTab.entries.forEach { tab ->
            val localizedLabel = localizedUiText(tab.label)
            NavigationBarItem(
                modifier = Modifier.onGloballyPositioned { coordinates ->
                    if (tab == AppTab.Analysis) {
                        onAnalysisTargetPositioned(coordinates.boundsInRoot())
                    }
                },
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = localizedLabel
                    )
                },
                label = {
                    Text(
                        localizedLabel,
                        fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
