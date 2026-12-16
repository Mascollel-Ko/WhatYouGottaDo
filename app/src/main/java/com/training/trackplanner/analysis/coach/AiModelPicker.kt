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
import java.text.NumberFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun AiModelPicker(controller: AiModelController, connected: Boolean, enabled: Boolean) {
    val state by controller.state.collectAsState()
    val selected = state.selection
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.ai_model_picker))
    }
    if (selected != null) {
        Text(stringResource(R.string.ai_model_current, selected.model, selected.providerName),
            style = MaterialTheme.typography.bodySmall)
    }
    if (!open) return
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(controller, connected) { controller.refresh() }
    DisposableEffect(owner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) controller.refresh()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    AiModelPickerDialog(state, connected, controller::refresh, controller::select, controller::test) { open = false }
}

@Composable
internal fun AiModelPickerDialog(
    state: AiModelState, connected: Boolean, refresh: () -> Unit,
    select: (AiModelCandidate) -> Unit, test: (AiModelFixture) -> Unit, close: () -> Unit
) {
    val number = NumberFormat.getIntegerInstance()
    val selected = state.selection
    val listing = state.listing
    val chosen = listing?.candidates?.find { it.selection == selected }
    var fixture by rememberSaveable(selected?.id) { mutableStateOf(AiModelFixture.Timeline) }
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
                        selected?.let { Text(stringResource(R.string.ai_model_current, it.model, it.providerName)) }
                        if (selected != null && listing != null && chosen == null) {
                            Text(stringResource(R.string.ai_model_missing))
                        }
                        TextButton(onClick = refresh, enabled = !state.busy) { Text(stringResource(R.string.ai_model_refresh)) }
                        state.error?.let { FailureText(it) }
                        listing?.accountIssue?.takeUnless { it == AiCoachError.Account && !connected }?.let {
                            Text(stringResource(errorLabel(it)))
                        }
                        if (listing != null && listing.unavailableListings > 0) {
                            Text(stringResource(R.string.ai_model_partial))
                        }
                        if (listing?.candidates?.isEmpty() == true) Text(stringResource(R.string.ai_model_no_routes))
                    }
                    if (chosen != null) item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.ai_model_checks), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.ai_model_fixture_notice))
                                if (AiModelFixture.Short in state.successes) Text(stringResource(R.string.ai_model_short_ok))
                                if (state.successes.any { it != AiModelFixture.Short }) Text(stringResource(R.string.ai_model_full_ok))
                                Text(stringResource(R.string.ai_model_quality_unconfirmed))
                                state.running?.let { Text(stringResource(R.string.ai_model_running, stringResource(fixtureLabel(it)))) }
                                val testable = connected && !state.busy && chosen.issue == null && listing.usage?.remaining != 0
                                OutlinedButton(onClick = { test(AiModelFixture.Short) }, enabled = testable, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.ai_model_short))
                                }
                                Text(stringResource(R.string.ai_model_format, stringResource(fixtureLabel(fixture))))
                                TextButton(
                                    onClick = {
                                        val formats = AiModelFixture.entries.drop(1)
                                        fixture = formats[(formats.indexOf(fixture) + 1) % formats.size]
                                    },
                                    enabled = !state.busy
                                ) { Text(stringResource(R.string.ai_model_change_format)) }
                                OutlinedButton(onClick = { test(fixture) }, enabled = testable, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.ai_model_full))
                                }
                                state.result?.takeIf { it.selection == selected }?.let { TestResult(it) }
                            }
                        }
                    }
                    items(listing?.candidates.orEmpty(), key = { it.selection.id }) { candidate ->
                        ModelCandidate(candidate, selected, connected && !state.busy, number, select)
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
    candidate: AiModelCandidate, selected: AiModelSelection?, enabled: Boolean, number: NumberFormat,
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
            val issue = candidate.issue
            Text(stringResource(when {
                issue != null -> errorLabel(issue)
                selected == selection -> R.string.ai_model_selected
                else -> R.string.ai_model_testable
            }))
            if (issue == null && selected != selection) {
                OutlinedButton(onClick = { select(candidate) }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ai_model_select))
                }
            }
            TextButton(onClick = { details = !details }) {
                Text(stringResource(if (details) R.string.ai_model_hide else R.string.ai_coach_details))
            }
            if (details) {
                Text(selection.model)
                Text(selection.providerTag)
                Text(selection.revision)
                candidate.context?.let { Text(stringResource(R.string.ai_model_context, number.format(it))) }
                candidate.output?.let { Text(stringResource(R.string.ai_model_output, number.format(it))) }
                candidate.expires?.let { Text(stringResource(R.string.ai_model_expires, it.toString().take(10))) }
                Text(stringResource(if (candidate.strictJson) R.string.ai_model_strict else R.string.ai_model_json))
                Text(stringResource(when {
                    policy.allows(selection) -> R.string.ai_model_personal_ready
                    policy.trialOnly -> R.string.ai_model_trial_only
                    else -> R.string.ai_model_synthetic_only
                }))
                ModelPrivacyInfo(selection)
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
    Text(stringResource(errorLabel(failure.error)), color = MaterialTheme.colorScheme.error)
    failure.httpStatus?.let { Text("HTTP $it", style = MaterialTheme.typography.bodySmall) }
    failure.retryAt?.let {
        val formatted = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault()).format(it)
        Text(stringResource(R.string.ai_model_retry, formatted))
    }
}

@Composable
private fun TestResult(result: AiModelTestResult) {
    var showDetail by rememberSaveable(result.fixture, result.receipt != null, result.failure?.error) { mutableStateOf(false) }
    result.receipt?.let {
        Text(stringResource(R.string.ai_model_receipt, it.elapsedMillis, it.inputTokens?.toString() ?: "—",
            it.outputTokens?.toString() ?: "—", it.reasoningTokens?.toString() ?: "—"))
    }
    result.failure?.let { FailureText(it) }
    TextButton(onClick = { showDetail = !showDetail }) {
        Text(stringResource(if (showDetail) R.string.ai_model_hide else R.string.ai_model_http_details))
    }
    if (showDetail) {
        result.events.forEach { Text(it.label(), style = MaterialTheme.typography.bodySmall) }
        result.upstreamError?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

private fun fixtureLabel(fixture: AiModelFixture) = when (fixture) {
    AiModelFixture.Short -> R.string.ai_model_short
    AiModelFixture.Raw -> R.string.ai_model_raw
    AiModelFixture.Profiles -> R.string.ai_model_profiles
    AiModelFixture.Columns -> R.string.ai_model_columns
    AiModelFixture.Timeline -> R.string.ai_model_timeline
}
