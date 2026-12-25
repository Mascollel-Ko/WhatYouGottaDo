package com.training.trackplanner

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.training.trackplanner.analysis.coach.AiPlanViewState
import com.training.trackplanner.analysis.fatigue.FatigueConfidence
import com.training.trackplanner.analysis.fatigue.FatigueReadinessLabel
import com.training.trackplanner.analysis.fatigue.HomeTodaySummaryState
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.localization.localizedExerciseName
import com.training.trackplanner.localization.localizedUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
internal fun homeLocalDate(): LocalDate {
    val owner = LocalLifecycleOwner.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val now = ZonedDateTime.now()
                date = now.toLocalDate()
                val midnight = date.plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, midnight).toMillis().coerceIn(1000L, 60000L))
            }
        }
    }
    return date
}

@Composable
internal fun TodayWorkoutCard(
    viewModel: TrainingViewModel, date: LocalDate, summary: HomeTodaySummaryState,
    openRecord: (Boolean) -> Unit, openPlan: () -> Unit
) {
    val entries by remember(date) { viewModel.entriesForDate(date.toString()) }
        .collectAsState(initial = null)
    val day = remember(entries, date) { entries?.let { HomeWorkout(date, it) } }
    val plan by viewModel.todayPlan.state.collectAsState()
    TodayWorkoutContent(day, date, summary, plan, openRecord, openPlan)
}

@Composable
internal fun TodayWorkoutContent(
    day: HomeWorkout?, date: LocalDate, summary: HomeTodaySummaryState,
    plan: AiPlanViewState, openRecord: (Boolean) -> Unit, openPlan: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val korean = locale.language != "en"
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    var expanded by rememberSaveable(date.toString()) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().testTag("todayWorkout"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val banner = remember {
            Brush.linearGradient(listOf(Color(0xFF101F3D), Color(0xFF1B3F78)))
        }
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(banner).padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(date.format(DateTimeFormatter.ofPattern(if (korean) "M월 d일 EEEE" else "EEEE, MMM d", locale)),
                    style = type.labelLarge, color = Color(0xFFB5D2FF))
                Text(stringResource(R.string.home_today_title), Modifier.semantics { heading() },
                    style = type.headlineMedium, color = Color.White)
                if (day != null && day.rows.isNotEmpty()) {
                    Text(stringResource(R.string.home_today_count, day.rows.size, day.total),
                        color = Color(0xFFE2EDFF), style = type.bodyMedium)
                }
            }
            if (day != null && day.total > 0) {
                val fraction = day.confirmed.toFloat() / day.total
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { fraction }, modifier = Modifier.size(72.dp),
                        color = Color(0xFF6DE3CA), trackColor = Color(0xFF385789),
                        strokeWidth = 6.dp, strokeCap = StrokeCap.Round
                    )
                    if (LocalDensity.current.fontScale <= 1.4f) {
                        Text("${day.confirmed * 100 / day.total}%", color = Color.White,
                            style = type.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (day == null) {
            Text(stringResource(R.string.home_today_loading))
            return@Column
        }
        if (summary.fatigueScore != null && summary.confirmedSetCount == day.confirmed &&
            summary.unconfirmedSetCount == day.total - day.confirmed) {
            TodayConditionStrip(summary)
        }
        Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (day.stage == HomeWorkoutStage.Empty) {
                    Text(stringResource(R.string.home_today_none), style = type.titleMedium)
                    Text(stringResource(R.string.home_today_empty), color = colors.onSurfaceVariant, style = type.bodyMedium)
                } else {
                    if (day.stage == HomeWorkoutStage.Complete) {
                        Text(stringResource(R.string.home_today_complete), color = colors.secondary, style = type.titleMedium)
                    }
                    if (day.total > 0) {
                        Text(stringResource(R.string.home_today_done, day.confirmed, day.total),
                            style = type.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    // Keep the first unfinished movement visible without changing the stored order.
                    val firstPending = day.rows.indexOfFirst { row -> row.sets.isEmpty() || row.sets.any { !it.confirmed } }
                    val start = if (expanded || firstPending < 3) 0 else minOf(firstPending, day.rows.size - 3)
                    val shown = if (expanded) day.rows else day.rows.drop(start).take(3)
                    shown.forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
                        WorkoutLine(start + index, row, korean)
                    }
                    if (day.rows.size > 3) {
                        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text(if (expanded) stringResource(R.string.home_today_less)
                                else stringResource(R.string.home_today_more, day.rows.size - 3))
                        }
                    }
                }
                Button(
                    shape = MaterialTheme.shapes.large,
                    onClick = { openRecord(day.stage == HomeWorkoutStage.Empty) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("homeStartToday")
                ) {
                    Icon(when (day.stage) {
                        HomeWorkoutStage.Empty -> Icons.Outlined.Add
                        HomeWorkoutStage.Complete -> Icons.Outlined.CheckCircle
                        else -> Icons.Filled.PlayArrow
                    }, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(when (day.stage) {
                        HomeWorkoutStage.Empty -> R.string.home_today_add
                        HomeWorkoutStage.Ready -> R.string.home_today_start
                        HomeWorkoutStage.Active -> R.string.home_today_resume
                        HomeWorkoutStage.Complete -> R.string.home_today_finish
                    }), style = type.titleMedium, fontWeight = FontWeight.Bold)
                }
                val sameDay = plan.window.today == date
                if (day.canAdjust || plan.busy || (sameDay && (plan.recent != null || plan.hasUndo || plan.error != null))) {
                    OutlinedButton(onClick = openPlan, shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("homeAdjustToday")) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(when {
                            plan.busy -> R.string.ai_session_progress
                            sameDay && plan.showingResult -> R.string.ai_session_review
                            sameDay && plan.error != null -> R.string.ai_session_continue
                            !day.canAdjust -> R.string.home_today_ai_title
                            day.rows.isEmpty() -> R.string.home_today_ai_new
                            else -> R.string.home_today_ai_edit
                        }), style = type.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutLine(index: Int, row: WorkoutEntryWithSets, korean: Boolean) {
    val colors = MaterialTheme.colorScheme
    val completed = row.sets.count { it.confirmed }
    val done = row.sets.isNotEmpty() && completed == row.sets.size
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(36.dp).background(if (done) colors.secondaryContainer else colors.surfaceVariant, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center) {
            Text(if (done) "✓" else (index + 1).toString().padStart(2, '0'), style = MaterialTheme.typography.labelLarge,
                color = if (done) colors.onSecondaryContainer else colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(localizedExerciseName(row.entry.exerciseStableKey, row.entry.exerciseName),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(remember(row.sets, korean) { homeSetSummary(row.sets, korean) },
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        if (completed > 0) Text("$completed/${row.sets.size}", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
    }
}

@Composable
private fun TodayConditionStrip(summary: HomeTodaySummaryState) {
    val card = summary.fatigueCard
    val colors = MaterialTheme.colorScheme
    val caution = summary.fatigueLabel in setOf(FatigueReadinessLabel.ELEVATED,
        FatigueReadinessLabel.CAUTION, FatigueReadinessLabel.HIGH_FATIGUE)
    val sparse = summary.confidence == FatigueConfidence.LOW
    val background = when {
        sparse -> colors.surfaceVariant
        caution -> colors.tertiaryContainer
        else -> colors.secondaryContainer
    }
    val foreground = when {
        sparse -> colors.onSurfaceVariant
        caution -> colors.onTertiaryContainer
        else -> colors.onSecondaryContainer
    }
    Row(Modifier.fillMaxWidth().background(background, MaterialTheme.shapes.small).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.MonitorHeart, contentDescription = null, tint = foreground, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.home_today_fatigue, localizedUiText(card.primaryPrefix), localizedUiText(card.primary.label)),
                color = foreground, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(card.headline?.takeIf { it.isNotBlank() } ?: summary.fatigueHeadline,
                color = foreground, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
