package com.training.trackplanner.analysis.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.training.trackplanner.R
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun AiModelPicker(
    controller: AiModelController, connected: Boolean, enabled: Boolean,
    selectionRequired: Boolean = false, onDismissRequired: () -> Unit = {}, onSelectRequired: () -> Unit = {}
) {
    val state by controller.state.collectAsState()
    val selected = state.selection
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.ai_model_picker))
    }
    if (selected?.allowsWorkoutData() == true) {
        Text(stringResource(R.string.ai_model_current, selected.model, selected.providerName),
            style = MaterialTheme.typography.bodySmall)
    } else {
        Text(stringResource(R.string.ai_model_automatic), style = MaterialTheme.typography.bodySmall)
    }
    if (!open && !selectionRequired) return
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(controller, connected) { controller.refresh() }
    DisposableEffect(owner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) controller.refresh()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    AiModelPickerDialog(state, connected, controller::refresh, automatic = {
        controller.useAutomatic {
            open = false
            if (selectionRequired) onSelectRequired()
        }
    }, select = { candidate ->
        controller.select(candidate) {
            open = false
            if (selectionRequired) onSelectRequired()
        }
    }) {
        open = false
        if (selectionRequired) onDismissRequired()
    }
}

@Composable
internal fun AiModelPickerDialog(
    state: AiModelState, connected: Boolean, refresh: () -> Unit,
    select: (AiModelCandidate) -> Unit, automatic: () -> Unit, close: () -> Unit
) {
    val listing = state.listing
    val candidates = listing?.candidates.orEmpty().filter { it.workoutEligible }
    val selected = state.selection?.takeIf { manual ->
        candidates.any { it.selection == manual } || manual.allowsWorkoutData()
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth(.94f).fillMaxHeight(.92f).testTag("aiModelPicker")) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.ai_model_picker), style = MaterialTheme.typography.titleLarge)
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("aiModelList"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(stringResource(if (connected) R.string.ai_plan_connected else R.string.ai_coach_connect_body))
                        listing?.usage?.let {
                            Text(stringResource(R.string.ai_model_quota, it.remaining, it.used, it.limit))
                        } ?: Text(stringResource(R.string.ai_model_quota_unknown))
                        if (state.selection != null && (selected == null || (listing != null &&
                                candidates.none { it.selection == selected }))) {
                            Text(stringResource(R.string.ai_model_workout_required))
                        }
                        OutlinedButton(onClick = automatic, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.ai_model_automatic))
                        }
                        if (selected == null) Text(stringResource(R.string.ai_model_selected))
                        Text(stringResource(R.string.ai_model_auto_explanation), style = MaterialTheme.typography.bodySmall)
                        if (selected == null && !state.busy) {
                            candidates.firstOrNull {
                                it.issue == null && (listing?.usage?.remaining != 0 || !it.selection.model.endsWith(":free"))
                            }?.selection?.let {
                                Text(stringResource(R.string.ai_model_auto_candidate, it.model, it.providerName))
                            }
                        }
                        TextButton(onClick = refresh, enabled = !state.busy) { Text(stringResource(R.string.ai_model_refresh)) }
                        state.error?.let { FailureText(it) }
                        listing?.accountIssue?.takeUnless { it == AiCoachError.Account && !connected }?.let {
                            Text(stringResource(errorLabel(it)))
                        }
                        if (listing != null && listing.unavailableListings > 0) {
                            Text(stringResource(R.string.ai_model_partial))
                        }
                        if (listing != null && candidates.isEmpty()) Text(stringResource(R.string.ai_model_no_routes))
                    }
                    items(candidates, key = { it.selection.id }) { candidate ->
                        ModelCandidate(candidate, selected, connected && !state.busy, select)
                    }
                }
                TextButton(onClick = close, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ai_coach_cancel))
                }
            }
        }
    }
}

@Composable
private fun ModelCandidate(
    candidate: AiModelCandidate, selected: AiModelSelection?, enabled: Boolean,
    select: (AiModelCandidate) -> Unit
) {
    val selection = candidate.selection
    val policy = AiCoachPrivacyPolicy.forRoute(selection)
    val context = LocalContext.current
    var details by rememberSaveable { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(candidate.title, style = MaterialTheme.typography.titleSmall)
            Text(selection.providerName)
            ModelPrivacyInfo(selection)
            val issue = candidate.issue
            if (candidate.availabilityUncertain && issue == null) {
                Text(stringResource(R.string.ai_model_uncertain))
            }
            Text(stringResource(when {
                issue != null -> errorLabel(issue)
                selected == selection -> R.string.ai_model_selected
                else -> R.string.ai_model_personal_ready
            }))
            if (issue == AiCoachError.PrivacyUnavailable) AiRequestFailureAction(issue)
            if (issue == null && selected != selection) {
                OutlinedButton(onClick = { select(candidate) }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ai_model_select))
                }
            }
            TextButton(onClick = { details = !details }) {
                Text(stringResource(if (details) R.string.ai_model_hide else R.string.ai_coach_details))
            }
            if (details) {
                TextButton(onClick = { openWeb(context, policy.providerUrl) }) {
                    Text(stringResource(R.string.ai_coach_provider_policy))
                }
                policy.terms?.let { terms ->
                    TextButton(onClick = { openWeb(context, terms) }) {
                        Text(stringResource(R.string.ai_model_terms))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ModelPrivacyInfo(selection: AiModelSelection) {
    val policy = AiCoachPrivacyPolicy.forRoute(selection)
    Text(stringResource(when (policy.training) {
        AiModelPrivacy.Training.No -> R.string.ai_model_no_training
        AiModelPrivacy.Training.MayTrain -> R.string.ai_model_training
        AiModelPrivacy.Training.Unknown -> R.string.ai_model_training_unknown
    }))
    when {
        policy.retentionDays != null -> Text(stringResource(R.string.ai_model_retention, policy.retentionDays))
        policy.retentionAsNeeded -> Text(stringResource(R.string.ai_workout_transfer_retention_as_needed, policy.legalName ?: selection.providerName))
        policy.noRoutineRetention -> Text(stringResource(R.string.ai_model_no_routine_retention))
        else -> Text(stringResource(R.string.ai_model_retention_unknown))
    }
    policy.regions?.let { Text(stringResource(R.string.ai_model_region, it)) }
}

@Composable
private fun FailureText(failure: AiCoachFailure) {
    AiRequestFailureText(failure.error)
    AiRequestFailureAction(failure.error)
    failure.httpStatus?.let { Text("HTTP $it", style = MaterialTheme.typography.bodySmall) }
    failure.retryAt?.let {
        val formatted = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault()).format(it)
        Text(stringResource(R.string.ai_model_retry, formatted))
    }
}
