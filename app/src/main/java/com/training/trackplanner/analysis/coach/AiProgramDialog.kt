package com.training.trackplanner.analysis.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.training.trackplanner.BCoachProductionReviewDialog
import com.training.trackplanner.R
import com.training.trackplanner.data.AiProgramMode
import com.training.trackplanner.data.GeneratedProgramSkeleton
import com.training.trackplanner.data.v22.BCoachMultiobjectiveDecision
import com.training.trackplanner.data.v22.V22GenerationRequest

@Composable
internal fun AiProgramDialog(
    controller: AiProgramController, account: AiCoachController, models: AiModelController,
    original: GeneratedProgramSkeleton, request: V22GenerationRequest, previous: BCoachMultiobjectiveDecision?,
    apply: () -> Unit, close: () -> Unit
) {
    val state by controller.state.collectAsState()
    val auth by account.state.collectAsState()
    val service by account.services.state.collectAsState()
    val context = LocalContext.current
    val korean = LocalConfiguration.current.locales[0].language != "en"
    val focus = LocalFocusManager.current
    LaunchedEffect(account) { account.refresh() }
    val route = service.choice.chat to service.choice.current?.slot
    var previousRoute by remember(controller) { mutableStateOf(route) }
    LaunchedEffect(route) {
        if (route != previousRoute) controller.clearServiceFailure()
        previousRoute = route
    }
    fun requestEvaluation(consent: Boolean = false) =
        controller.request(original, request, previous, korean, consent)

    if (state.busy) {
        val label = stringResource(when (state.stage) {
            AiProgramStage.Checking -> R.string.ai_coach_checking
            AiProgramStage.Collecting -> R.string.ai_program_collecting
            AiProgramStage.Requesting -> R.string.ai_program_requesting
            AiProgramStage.Validating -> R.string.ai_program_validating
            else -> R.string.ai_program_comparing
        })
        AiCoachLoading(AiCoachStage.RequestingAi, label, onHide = close, onCancel = {
            controller.cancel()
            close()
        })
        return
    }
    if (state.stage == AiProgramStage.Consent) {
        val selection = checkNotNull(state.consentRoute)
        val checks = rememberWorkoutConsent(selection)
        fun decline() {
            controller.cancel()
            close()
        }
        AlertDialog(onDismissRequest = ::decline, title = { Text(stringResource(R.string.ai_coach_consent_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiWorkoutConsentDetails(selection, R.string.ai_program_consent) { openWeb(context, it) }
                    AiWorkoutConsentChecks(checks)
                }
            },
            confirmButton = {
                TextButton(enabled = checks.ready, onClick = { requestEvaluation(true) }) { Text(stringResource(R.string.ai_coach_agree)) }
            },
            dismissButton = { TextButton(onClick = ::decline) { Text(stringResource(R.string.ai_coach_cancel)) } })
        return
    }
    val review = state.review
    if (state.stage == AiProgramStage.Ready && review != null) {
        BCoachProductionReviewDialog(
            changes = emptyList(), unresolvedCodes = emptyList(), unreliableExerciseCount = 0,
            alternatives = review.candidates.map { it.alternative },
            selectedCandidateId = state.selectedId,
            candidateForReview = { id -> review.candidates.firstOrNull { it.id == id }?.skeleton },
            onSelectCandidate = controller::select, onApply = apply, onDismiss = close,
            aiReview = review, aiCanApply = state.canApply(original),
            aiWeek = state.week, aiDay = state.day, onAiPosition = controller::position
        )
        return
    }
    AlertDialog(onDismissRequest = close,
        title = { Text(stringResource(R.string.ai_program_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("aiProgramOptions"),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (review != null) {
                    OutlinedButton(onClick = controller::resume, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ai_session_review))
                    }
                }
                AiServicePicker(account.services, !auth.busy, state.error)
                if (!service.choice.chat && !auth.connected) {
                    Text(stringResource(R.string.ai_coach_connect_body))
                    OutlinedButton(onClick = { account.connect(korean) { openWeb(context, it) } },
                        enabled = auth.ready && !auth.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ai_coach_connect))
                    }
                    auth.error?.let { AiRequestFailureText(it) }
                }
                if (!service.choice.chat && !service.busy) AiModelPicker(models, auth.connected, !auth.busy)
                for (mode in AiProgramMode.entries) {
                    val label = stringResource(when (mode) {
                        AiProgramMode.IMPROVE -> R.string.ai_program_improve
                        AiProgramMode.ALTERNATIVES -> R.string.ai_program_alternatives
                        AiProgramMode.REBUILD -> R.string.ai_program_rebuild
                    })
                    OutlinedButton(onClick = { controller.mode(mode) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (state.mode == mode) "✓ $label" else label)
                    }
                }
                AiRequestConsiderationField(state.consideration, controller::consideration, true,
                    Modifier.testTag("aiProgramConsideration"))
                state.error?.let { AiRequestFailureText(it); AiRequestFailureAction(it) }
                if (auth.connected || service.choice.current?.allowed == true) TextButton(onClick = controller::withdraw) {
                    Text(stringResource(R.string.ai_plan_withdraw))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = service.ready && (auth.connected || service.choice.chat) && !auth.busy, onClick = { focus.clearFocus(); requestEvaluation() },
                modifier = Modifier.testTag("aiProgramRequest")) {
                Text(stringResource(R.string.ai_program_start))
            }
        },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.ai_coach_cancel)) } })
}
