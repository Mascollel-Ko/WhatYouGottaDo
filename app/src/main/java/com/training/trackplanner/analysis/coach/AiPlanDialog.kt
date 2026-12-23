package com.training.trackplanner.analysis.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.training.trackplanner.R
import com.training.trackplanner.data.AiPlanCalendarItem
import com.training.trackplanner.data.AiPlanCalendarKind
import com.training.trackplanner.data.AiPlanDecision
import com.training.trackplanner.data.AiPlanExercise
import com.training.trackplanner.data.AiPlanIssue
import com.training.trackplanner.data.AiPlanPreview
import com.training.trackplanner.data.AiPlanRow
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.aiPlanWeeks
import com.training.trackplanner.data.calendarComparison
import com.training.trackplanner.data.aiPlanDoses
import com.training.trackplanner.data.AiPlanDose
import com.training.trackplanner.data.repeatedPrescriptions
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.text.NumberFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiPlanDialog(controller: AiPlanController, account: AiCoachController, models: AiModelController?, close: () -> Unit) {
    val state by controller.state.collectAsState()
    val consideration by controller.consideration.collectAsState()
    val focusManager = LocalFocusManager.current
    val chosen = models?.state?.collectAsState()?.value?.selection
    val auth by account.state.collectAsState()
    val service by account.services.state.collectAsState()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val korean = locale.language != "en"
    val window = state.window
    val committing = state.stage in setOf(AiPlanStage.Applying, AiPlanStage.Restoring)
    var confirmUndo by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(account) { account.refresh() }
    val route = service.choice.chat to service.choice.current?.slot
    var previousRoute by remember(controller) { mutableStateOf(route) }
    LaunchedEffect(route) {
        if (route != previousRoute) controller.clearServiceFailure()
        previousRoute = route
    }
    LaunchedEffect(chosen) {
        controller.refresh()
    }
    Dialog(
        onDismissRequest = { if (!committing) close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Card(Modifier.fillMaxWidth(.93f).fillMaxHeight(.92f).testTag("aiPlanDialog")) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(if (window.todayOnly) R.string.home_today_ai_title else R.string.ai_plan_title), style = MaterialTheme.typography.titleLarge)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!state.busy && state.stage != AiPlanStage.Consent) {
                        state.recent?.let { recent ->
                            if (state.showingResult) {
                                OutlinedButton(onClick = controller::editNew, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.ai_session_new))
                                }
                            } else {
                                OutlinedButton(onClick = controller::reopen,
                                    modifier = Modifier.fillMaxWidth().testTag("aiPlanResume")) {
                                    Text(if (window.todayOnly) stringResource(R.string.ai_session_review)
                                    else stringResource(R.string.ai_session_plan, recent.preview.data.window.weeks))
                                }
                            }
                        }
                    }
                    if (window.todayOnly) {
                        Text(stringResource(R.string.home_today_ai_scope, window.today.toString()))
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (weeks in listOf(1, 2, 4)) {
                                FilterChip(selected = window.weeks == weeks, onClick = { controller.select(weeks) }, enabled = !state.busy,
                                    label = { Text(stringResource(R.string.ai_plan_weeks, weeks)) })
                            }
                        }
                        Text(stringResource(R.string.ai_plan_focus, domainLabel(state.focus.savedDomain)),
                            style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.ai_plan_edit_window))
                        Text(stringResource(R.string.ai_plan_dates, window.start.toString(), window.end.toString()))
                        if (window.end != window.referenceEnd) {
                            Text(stringResource(R.string.ai_plan_reference_window, window.start.toString(), window.referenceEnd.toString()))
                        }
                        if (state.recommend == true && state.preview == null) {
                            Text(stringResource(R.string.ai_plan_empty_hint))
                        }
                    }
                    if (state.preview == null && !state.busy) {
                        if (window.todayOnly && state.stage != AiPlanStage.Consent) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (option in listOf(R.string.home_today_short, R.string.home_today_easy, R.string.home_today_fewer)) {
                                    val label = stringResource(option)
                                    val lines = consideration.lines()
                                    val selected = label in lines
                                    val next = if (selected) lines.filterNot { it == label }.joinToString("\n")
                                        else if (consideration.isBlank()) label else consideration + "\n" + label
                                    FilterChip(selected = selected,
                                        enabled = next.length <= AiRequestConsideration.MAX_LENGTH,
                                        onClick = { controller.editConsideration(next) }, label = { Text(label) })
                                }
                            }
                        }
                        AiRequestConsiderationField(consideration, controller::editConsideration, true,
                            Modifier.testTag("aiPlanConsideration"))
                    }
                    if (!state.busy && state.stage != AiPlanStage.Consent && state.preview == null) {
                        AiServicePicker(account.services, !auth.busy, state.error)
                    }
                    if (state.preview == null && !service.choice.chat && !service.busy && models != null &&
                        state.stage !in setOf(AiPlanStage.Consent, AiPlanStage.Connect) && !state.busy) {
                        AiModelPicker(models, auth.connected, !auth.busy, selectionRequired = state.stage == AiPlanStage.Model,
                            onDismissRequired = controller::cancel, onSelectRequired = { controller.request(korean) })
                    }
                    when (state.stage) {
                        AiPlanStage.Consent -> {
                            val selection = state.consentRoute
                            val checks = rememberWorkoutConsent(selection)
                            if (selection == null) Text(stringResource(R.string.ai_plan_consent))
                            else {
                                AiWorkoutConsentDetails(selection, if (window.todayOnly) R.string.home_today_consent
                                else R.string.ai_model_plan_consent) { openWeb(context, it) }
                                AiWorkoutConsentChecks(checks)
                            }
                            Button(
                                onClick = { focusManager.clearFocus(); controller.request(korean, consent = true) },
                                enabled = selection == null || checks.ready,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.ai_plan_allow))
                            }
                        }
                        AiPlanStage.Connect -> if (!service.choice.chat) {
                            Text(stringResource(R.string.ai_coach_connect_body))
                            val authError = auth.error
                            if (authError != null) Text(stringResource(errorLabel(authError)))
                            if (auth.connected) Text(stringResource(R.string.ai_plan_connected))
                            else OutlinedButton(
                                onClick = { account.connect(korean) { openWeb(context, it) } },
                                enabled = auth.ready && !auth.busy, modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.ai_coach_connect)) }
                        }
                        AiPlanStage.Applying, AiPlanStage.Restoring -> {
                            CircularProgressIndicator()
                            Text(stringResource(if (state.stage == AiPlanStage.Applying) R.string.ai_plan_applying else R.string.ai_plan_restoring))
                        }
                        AiPlanStage.Applied -> Text(stringResource(R.string.ai_plan_applied))
                        AiPlanStage.Restored -> Text(stringResource(R.string.ai_plan_restored))
                        AiPlanStage.Conflict -> Text(stringResource(R.string.ai_plan_conflict))
                        AiPlanStage.Error -> {
                            val error = state.error ?: AiCoachError.Storage
                            AiRequestFailureText(error)
                            if (service.choice.chat) AiRequestFailureAction(error)
                            else AiRequestFailureAction(error) { account.connect(korean) { openWeb(context, it) } }
                            state.retryAt?.let { Text(stringResource(R.string.ai_model_retry,
                                java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.SHORT)
                                    .withZone(ZoneId.systemDefault()).format(it))) }
                        }
                        else -> Unit
                    }
                    if (!state.busy) state.preview?.let {
                        AiPlanResult(it)
                        val model = state.modelUsed
                        val provider = state.providerUsed
                        if (!it.answer.fromRecentHistory && model != null && provider != null) {
                            Text(stringResource(R.string.ai_model_result_route, model, provider),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (!state.busy && state.hasUndo) {
                        OutlinedButton(onClick = { confirmUndo = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.ai_plan_undo))
                        }
                    }
                    if (!state.busy && state.hasConsent) {
                        TextButton(onClick = controller::withdraw) { Text(stringResource(R.string.ai_plan_withdraw)) }
                    }
                }
                if (!state.busy && state.preview?.changes?.isNotEmpty() == true) {
                    Button(onClick = controller::apply, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ai_plan_apply))
                    }
                } else if (!state.busy && state.stage != AiPlanStage.Consent &&
                    (state.stage != AiPlanStage.Model || service.choice.chat) &&
                    state.preview == null) {
                    Button(onClick = { focusManager.clearFocus(); controller.request(korean) }, enabled = !auth.busy &&
                        service.ready && (state.stage != AiPlanStage.Connect || auth.connected || service.choice.chat), modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (window.todayOnly) R.string.home_today_propose else if (state.recommend == true) R.string.ai_plan_recommend else R.string.ai_plan_evaluate))
                    }
                }
                TextButton(onClick = close, enabled = !committing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (state.busy) R.string.ai_session_hide else R.string.ai_plan_close))
                }
            }
        }
    }
    val loadingStage = when (state.stage) {
        AiPlanStage.Checking -> AiCoachStage.CheckingAvailability
        AiPlanStage.Collecting -> AiCoachStage.CollectingData
        AiPlanStage.Requesting -> AiCoachStage.RequestingAi
        AiPlanStage.PreparingResult -> AiCoachStage.PreparingResult
        else -> null
    }
    if (loadingStage != null) AiCoachLoading(loadingStage, onHide = close, onCancel = controller::cancel)
    if (confirmUndo) AlertDialog(
        onDismissRequest = { confirmUndo = false },
        title = { Text(stringResource(R.string.ai_plan_undo)) },
        text = { Text(stringResource(R.string.ai_plan_undo_detail)) },
        confirmButton = { TextButton(onClick = { confirmUndo = false; controller.undo() }) { Text(stringResource(R.string.ai_plan_undo_confirm)) } },
        dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text(stringResource(R.string.ai_coach_cancel)) } }
    )
}

@Composable
private fun AiPlanResult(preview: AiPlanPreview) {
    val catalog = preview.data.exercises.associateBy { it.ref }
    if (preview.changes.isEmpty()) {
        val message = when {
            preview.excluded.isNotEmpty() -> R.string.ai_plan_no_valid_change
            preview.answer.status == AiPlanDecision.INSUFFICIENT_DATA -> R.string.ai_plan_insufficient
            else -> R.string.ai_plan_no_change
        }
        Text(stringResource(message), style = MaterialTheme.typography.titleMedium)
    }
    if (preview.answer.fromRecentHistory) Text(stringResource(R.string.ai_plan_recommend_history))
    AiPlanCalendarComparison(preview)
    var showTotals by rememberSaveable(preview.requestId) { mutableStateOf(false) }
    if (!preview.data.window.todayOnly && (preview.rows.isNotEmpty() || preview.changes.isNotEmpty())) {
        TextButton(onClick = { showTotals = !showTotals }) {
            Text(stringResource(if (showTotals) R.string.ai_plan_hide_totals else R.string.ai_plan_show_totals))
        }
    }
    if (showTotals) AiPlanWeeklyTotals(preview, catalog)
    preview.repeatedPrescriptions().forEach {
        Text(stringResource(R.string.ai_plan_repeated_prescription, it.date, it.exercise, it.count))
    }
    if (preview.pending.isNotEmpty()) Text(stringResource(R.string.ai_plan_affected_suggestions, preview.pending.size))
    if (preview.excluded.isNotEmpty()) {
        Text(stringResource(R.string.ai_plan_excluded), style = MaterialTheme.typography.titleMedium)
        preview.excluded.forEach {
            val name = catalog[it.command.stableKey]?.localName ?: stringResource(R.string.ai_plan_unknown_exercise)
            Text(stringResource(R.string.ai_plan_excluded_row, it.command.date, name, stringResource(
                when (it.issue) {
                    AiPlanIssue.RANGE -> R.string.ai_plan_reason_range
                    AiPlanIssue.IDENTITY -> R.string.ai_plan_reason_identity
                    AiPlanIssue.PROTECTED -> R.string.ai_plan_reason_protected
                    AiPlanIssue.PRESCRIPTION -> R.string.ai_plan_reason_prescription
                    AiPlanIssue.COLLISION -> R.string.ai_plan_reason_collision
                    AiPlanIssue.NO_EFFECT -> R.string.ai_plan_reason_no_effect
                })))
        }
        Text(stringResource(R.string.ai_plan_partial_explanation))
    } else if (!preview.answer.fromRecentHistory) {
        var showRationale by rememberSaveable(preview.requestId) { mutableStateOf(false) }
        TextButton(onClick = { showRationale = !showRationale }) {
            Text(stringResource(if (showRationale) R.string.ai_plan_hide_opinion else R.string.ai_plan_ai_opinion))
        }
        if (showRationale) {
            Text(stringResource(R.string.ai_plan_opinion_limit), style = MaterialTheme.typography.bodySmall)
            Text(preview.answer.assessment)
            Text(preview.answer.proposal)
        }
    }
}

@Composable
private fun AiPlanCalendarComparison(preview: AiPlanPreview) {
    val days = remember(preview) { preview.calendarComparison() }
    if (days.isEmpty()) return
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(LocalConfiguration.current.locales[0])
    Text(stringResource(R.string.ai_plan_calendar_comparison), style = MaterialTheme.typography.titleMedium)
    days.forEach { (date, items) ->
        HorizontalDivider()
        Text(LocalDate.parse(date).format(dateFormat), style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.testTag("aiPlanDate-$date"))
        items.forEach { AiPlanCalendarRow(it) }
    }
}

@Composable
private fun AiPlanCalendarRow(item: AiPlanCalendarItem) {
    val colors = MaterialTheme.colorScheme
    val kind = item.kind
    val label = when (kind) {
        AiPlanCalendarKind.Existing -> if (item.row.protected) R.string.ai_plan_calendar_protected else R.string.ai_plan_calendar_existing
        AiPlanCalendarKind.Added -> R.string.ai_plan_calendar_add
        AiPlanCalendarKind.Removed -> R.string.ai_plan_calendar_remove
        AiPlanCalendarKind.Changed -> R.string.ai_plan_calendar_change
        AiPlanCalendarKind.MovedOut -> R.string.ai_plan_calendar_move_out
        AiPlanCalendarKind.MovedIn -> R.string.ai_plan_calendar_move_in
    }
    val (background, content) = when (kind) {
        AiPlanCalendarKind.Existing -> colors.surface to colors.onSurface
        AiPlanCalendarKind.Added, AiPlanCalendarKind.MovedIn -> colors.primaryContainer to colors.onPrimaryContainer
        AiPlanCalendarKind.Removed, AiPlanCalendarKind.MovedOut -> colors.errorContainer to colors.onErrorContainer
        AiPlanCalendarKind.Changed -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
    val change = item.change
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("aiPlanCalendar-${kind.name}"),
        shape = MaterialTheme.shapes.medium, color = background, contentColor = content
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
            Text(item.row.entry.exerciseName, style = MaterialTheme.typography.titleSmall)
            if (kind == AiPlanCalendarKind.Changed) {
                change?.before?.let {
                    Text(stringResource(R.string.ai_plan_before), style = MaterialTheme.typography.labelMedium)
                    AiPlanRowPrescription(it)
                    Text(stringResource(R.string.ai_plan_after), style = MaterialTheme.typography.labelMedium)
                }
            }
            AiPlanRowPrescription(item.row)
            if (kind == AiPlanCalendarKind.Removed && change?.before?.link != null) {
                Text(stringResource(R.string.ai_plan_detached))
            }
            if (change?.after == item.row && item.row.link?.needsReview == true && change?.before?.link?.needsReview == false) {
                Text(stringResource(R.string.ai_plan_review_link))
            }
        }
    }
}

@Composable
private fun AiPlanWeeklyTotals(preview: AiPlanPreview, catalog: Map<String, AiPlanExercise>) {
    val original = aiPlanWeeks(preview.data.window, preview.data.rows, preview.data.exercises)
    val proposed = aiPlanWeeks(preview.data.window, preview.rows, preview.data.exercises)
    val profiles = preview.data.exercises.associateBy { it.key }
    val number = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0])
    original.zip(proposed).take(preview.data.window.weeks).forEachIndexed { index, (old, next) ->
        Text(stringResource(R.string.ai_plan_week_heading, index + 1, old.start, old.end), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.ai_plan_week_counts, old.days, next.days, old.sets, next.sets, old.emptyDays, next.emptyDays))
        val oldDose = aiPlanDoses(preview.data.rows, profiles, old.start, old.end)
        val nextDose = aiPlanDoses(preview.rows, profiles, old.start, old.end)
        (old.exercises.keys + next.exercises.keys).sorted().forEach { key ->
            val from = old.exercises[key] ?: listOf(0, 0)
            val to = next.exercises[key] ?: listOf(0, 0)
            Text(stringResource(R.string.ai_plan_exercise_counts, catalog.getValue(key).localName, from[0], to[0], from[1], to[1]))
            if (oldDose[key] != nextDose[key]) AiPlanDoseText(oldDose[key], nextDose[key], number)
        }
        AiPlanExposure(R.string.ai_plan_muscle, old.primaryMuscleSets, next.primaryMuscleSets)
        AiPlanExposure(R.string.ai_plan_badminton, old.badmintonDirectSets, next.badmintonDirectSets)
        AiPlanExposure(R.string.ai_plan_core, old.coreDirectSets, next.coreDirectSets)
        AiPlanExposure(R.string.ai_plan_quality, old.qualityDirectCapabilitySets, next.qualityDirectCapabilitySets)
    }
}

@Composable
private fun AiPlanDoseText(old: AiPlanDose?, next: AiPlanDose?, number: NumberFormat) {
    fun label(value: Number?) = value?.let(number::format) ?: "—"
    fun loads(dose: AiPlanDose?): String = dose?.loadRange?.let {
        if (it.start == it.endInclusive) label(it.start) else "${label(it.start)}–${label(it.endInclusive)}"
    } ?: "—"
    Text(stringResource(R.string.ai_plan_dose_days, old?.days ?: 0, next?.days ?: 0))
    if (old?.loadRange != null || next?.loadRange != null) Text(stringResource(R.string.ai_plan_dose_kg, loads(old), loads(next)))
    if (old?.reps != null || next?.reps != null) Text(stringResource(R.string.ai_plan_dose_reps, label(old?.reps), label(next?.reps)))
    if (old?.seconds != null || next?.seconds != null) Text(stringResource(R.string.ai_plan_dose_seconds, label(old?.seconds), label(next?.seconds)))
    if (old?.volumeKgReps != null || next?.volumeKgReps != null) {
        Text(stringResource(R.string.ai_plan_dose_volume, label(old?.volumeKgReps), label(next?.volumeKgReps)))
    }
}

@Composable
private fun AiPlanExposure(label: Int, old: Map<String, Int>, next: Map<String, Int>) {
    val keys = old.keys + next.keys
    if (keys.isEmpty()) return
    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
    keys.sorted().forEach { key ->
        Text(stringResource(R.string.ai_plan_exposure_counts, key.replace('_', ' '), old[key] ?: 0, next[key] ?: 0))
    }
}

@Composable
private fun AiPlanRowPrescription(row: AiPlanRow) {
    val number = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0])
    row.sets.groupBy { listOf(it.reps, it.seconds, it.loadState, it.weightKg, it.secondaryWeightKg,
        it.restSecondsOverride ?: row.entry.restSeconds) }.values.forEach { group ->
        val set = group.first()
        val metrics = mutableListOf(stringResource(R.string.ai_plan_sets, group.size))
        if (set.reps > 0) metrics += stringResource(R.string.ai_plan_reps, set.reps)
        if (set.seconds > 0) metrics += stringResource(R.string.ai_plan_seconds, set.seconds)
        if (set.loadState == ProgramLoadState.USER_CALIBRATION_REQUIRED) metrics += stringResource(R.string.ai_plan_calibration)
        if (set.loadState in setOf(ProgramLoadState.EXPLICIT_LOAD, ProgramLoadState.REAL_ZERO_LOAD)) {
            metrics += stringResource(R.string.ai_plan_kg, number.format(set.weightKg))
            set.secondaryWeightKg?.let { metrics += stringResource(R.string.ai_plan_secondary_kg, number.format(it)) }
        }
        metrics += stringResource(R.string.ai_plan_rest, set.restSecondsOverride ?: row.entry.restSeconds)
        Text(metrics.joinToString(" · "))
    }
}
