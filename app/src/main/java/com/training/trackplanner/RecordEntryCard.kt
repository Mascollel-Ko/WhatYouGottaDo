package com.training.trackplanner

import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.ActivityKind
import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.EffectiveMuscleMetadata
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutEntryWithSets
import com.training.trackplanner.data.RecordSetEdit
import com.training.trackplanner.data.RecordSetField.*
import com.training.trackplanner.data.edit
import com.training.trackplanner.data.WorkoutSet
import com.training.trackplanner.data.resolvedActivityKind
import com.training.trackplanner.localization.localizedExerciseName


@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
internal fun WorkoutEntryCard(
    selectedDate: String,
    entryWithSets: WorkoutEntryWithSets,
    exercise: Exercise?,
    muscleMetadata: EffectiveMuscleMetadata? = null,
    highlighted: Boolean = false,
    cardModifier: Modifier = Modifier,
    headerDragModifier: Modifier = Modifier,
    dragging: Boolean = false,
    targetSetId: Long? = null,
    nextSetId: Long? = null,
    targetNavigationRequestId: Long = 0,
    restTimerSessionController: RestTimerSessionController,
    timerState: RestTimerState,
    onOverviewTargetPositioned: (Rect) -> Unit = {},
    onUpdateEntry: (WorkoutEntry) -> Unit,
    onAddSet: () -> Unit,
    onUpdateSet: (RecordSetEdit) -> Unit,
    onDeleteSet: (WorkoutSet) -> Unit,
    onDeleteEntry: () -> Unit,
    onWatchImport: () -> Unit = {},
    onStopRestTimer: () -> Unit,
    programProvenance: @Composable () -> Unit = {}
) {
    val entry = entryWithSets.entry
    val sets = remember(entryWithSets.sets) { entryWithSets.sets.sortedBy { it.setIndex } }
    val showWeight = shouldShowWeight(entry)
    val isSportDurationInput = shouldUseSportDurationInput(entry, exercise, showWeight)
    val confirmedCount = sets.count { it.confirmed }
    val hasConfirmedSet = confirmedCount > 0
    var showBulkEditDialog by rememberSaveable(entry.id) { mutableStateOf(false) }
    var showDetails by rememberSaveable(entry.id) { mutableStateOf(false) }
    var showDeleteEntryDialog by rememberSaveable(entry.id) { mutableStateOf(false) }
    var showExerciseInfo by rememberSaveable(entry.id) { mutableStateOf(false) }
    var pendingWeightSuggestion by remember { mutableStateOf<WeightSuggestion?>(null) }
    val targetSetRequester = remember { BringIntoViewRequester() }
    val exerciseDisplayName = localizedExerciseName(entry.exerciseStableKey, entry.exerciseName)
    val cardColor by animateColorAsState(
        targetValue = if (highlighted || dragging) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 300),
        label = "record-search-highlight"
    )

    LaunchedEffect(targetSetId, targetNavigationRequestId) {
        if (sets.any { set -> set.id == targetSetId }) {
            withFrameNanos { }
            targetSetRequester.bringIntoView()
        }
    }

    if (showExerciseInfo && exercise != null) {
        ExerciseInfoDialog(
            exercise = exercise,
            muscleMetadata = muscleMetadata,
            onDismiss = { showExerciseInfo = false }
        )
    }

    if (showBulkEditDialog) {
        BulkEditDialog(
            entry = entry,
            sets = sets,
            showWeight = showWeight,
            onDismiss = { showBulkEditDialog = false },
            onUpdateSet = onUpdateSet
        )
    }

    if (showDeleteEntryDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteEntryDialog = false },
            title = { Text("운동 삭제", color = MaterialTheme.colorScheme.error) },
            text = {
                Text(
                    stringResource(
                        R.string.record_delete_exercise_confirmation,
                        exerciseDisplayName
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteEntryDialog = false
                        onStopRestTimer()
                        onDeleteEntry()
                    }
                ) {
                    Text("삭제")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteEntryDialog = false }) {
                    Text("취소")
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(cardModifier)
            .testTag(if (highlighted) "record-entry-highlighted-${entry.id}" else "record-entry-${entry.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dragging) 6.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        onOverviewTargetPositioned(coordinates.boundsInRoot())
                    },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "길게 눌러 운동 순서 변경" }
                        .then(headerDragModifier),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.DragIndicator, null, tint = MaterialTheme.colorScheme.outline)
                    MaterialText(
                        text = exerciseDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                if (sets.isNotEmpty()) {
                    Text(
                        "$confirmedCount / ${sets.size}",
                        color = if (confirmedCount == sets.size) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                IconButton(
                    onClick = {
                        if (hasConfirmedSet) {
                            showDeleteEntryDialog = true
                        } else {
                            onStopRestTimer()
                            onDeleteEntry()
                        }
                    }
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline, stringResource(R.string.log_delete_exercise),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (exercise != null) {
                    IconButton(onClick = { showExerciseInfo = true }) {
                        Icon(Icons.Outlined.Info, stringResource(R.string.exercise_info_content_description, exerciseDisplayName),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedButton(
                    modifier = Modifier.defaultMinSize(minWidth = 0.dp),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    onClick = onAddSet
                ) {
                    Text("세트+")
                }
                TextButton(
                    modifier = Modifier.defaultMinSize(minWidth = 0.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    onClick = { showBulkEditDialog = true }
                ) {
                    Text("일괄")
                }
                TextButton(
                    modifier = Modifier.defaultMinSize(minWidth = 0.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    onClick = { showDetails = !showDetails }
                ) {
                    Text(if (showDetails) "접기" else "상세")
                }
            }
            pendingWeightSuggestion?.let { suggestion ->
                WeightSuggestionCard(
                    suggestion = suggestion,
                    onApply = {
                        sets.filter { set ->
                            set.id != suggestion.sourceSetId &&
                                set.weightKg == 0.0 &&
                                !set.manualWeight &&
                                !set.confirmed
                        }.forEach { set ->
                            onUpdateSet(set.copy(weightKg = suggestion.kg, manualWeight = true,
                                loadState = com.training.trackplanner.data.ProgramLoadState.EXPLICIT_LOAD).edit(WEIGHT))
                        }
                        pendingWeightSuggestion = null
                    },
                    onDismiss = { pendingWeightSuggestion = null }
                )
            }
            programProvenance()
            if (isSportDurationInput) {
                TextButton(onClick = onWatchImport) {
                    Text("워치에서 운동시간 가져오기")
                }
            }
            if (sets.any { it.loadState == com.training.trackplanner.data.ProgramLoadState.USER_CALIBRATION_REQUIRED }) {
                Text(
                    text = stringResource(R.string.cold_start_strength_guidance),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider()
            sets.forEach { set ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (set.id == nextSetId && !set.confirmed) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                    .testTag("next-record-set")
                            } else Modifier
                        )
                        .then(
                            if (set.id == targetSetId) {
                                Modifier.bringIntoViewRequester(targetSetRequester)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    WorkoutSetRow(
                        entry = entry,
                        set = set,
                        sets = sets,
                        showWeight = showWeight,
                        isSportDurationInput = isSportDurationInput,
                        canDelete = true,
                        onUpdateSet = onUpdateSet,
                        onDeleteSet = { targetSet ->
                            if (sets.size <= 1) {
                                onStopRestTimer()
                                onDeleteEntry()
                            } else {
                                onDeleteSet(targetSet)
                            }
                        },
                        timerState = timerState,
                        onStopRestTimer = onStopRestTimer,
                        onPositiveWeightEdit = { sourceSet, kg ->
                            val hasEmptyTargets = sets.any { candidate ->
                                candidate.id != sourceSet.id &&
                                    candidate.weightKg == 0.0 &&
                                    !candidate.manualWeight &&
                                    !candidate.confirmed
                            }
                            if (hasEmptyTargets) {
                                pendingWeightSuggestion = WeightSuggestion(
                                    sourceSetId = sourceSet.id,
                                    kg = kg
                                )
                            }
                        },
                        onStartRestTimer = { confirmedSet, effectiveRestSeconds ->
                            restTimerSessionController.start(
                                durationSeconds = effectiveRestSeconds,
                                exerciseStableKey = entry.exerciseStableKey,
                                storedExerciseName = entry.exerciseName,
                                nextSetNumber = nextRestSetNumber(sets, confirmedSet),
                                targetRecordDate = selectedDate,
                                targetEntryId = entry.id,
                                targetSetId = confirmedSet.id
                            )
                        }
                    )
                }
            }
            if (showDetails) {
                HorizontalDivider()
                EntryMetaEditor(
                    entry = entry,
                    onUpdateEntry = onUpdateEntry
                )
            }
        }
    }
}

@Composable
private fun EntryMetaEditor(
    entry: WorkoutEntry,
    onUpdateEntry: (WorkoutEntry) -> Unit
) {
    val isSport = entry.category == "스포츠"
    var restText by rememberSaveable(entry.id) { mutableStateOf(entry.restSeconds.toString()) }
    var rpeText by rememberSaveable(entry.id) { mutableStateOf(entry.rpe?.let(::formatDecimal).orEmpty()) }
    var maxRepsText by rememberSaveable(entry.id) { mutableStateOf(entry.maxReps?.toString().orEmpty()) }
    var notesText by rememberSaveable(entry.id) { mutableStateOf(entry.notes) }

    LaunchedEffect(entry) {
        restText = entry.restSeconds.toString()
        rpeText = entry.rpe?.let(::formatDecimal).orEmpty()
        maxRepsText = entry.maxReps?.toString().orEmpty()
        notesText = entry.notes
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "상세 입력",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                modifier = Modifier.weight(1f),
                value = restText,
                onValueChange = {
                    if (it.isUnsignedInt()) {
                        restText = it
                        onUpdateEntry(entry.copy(restSeconds = it.toIntOrNull() ?: 0))
                    }
                },
                label = { Text("기본 휴식") },
                suffix = { Text("초") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            if (!isSport) {
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = rpeText,
                    onValueChange = {
                        if (isDecimalInput(it)) {
                            rpeText = it
                            onUpdateEntry(entry.copy(rpe = it.toDoubleOrNull()?.coerceIn(0.0, 10.0)))
                        }
                    },
                    label = { Text("전체 RPE") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        }
        if (!isSport) {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = maxRepsText,
                onValueChange = {
                    if (it.isUnsignedInt()) {
                        maxRepsText = it
                        onUpdateEntry(entry.copy(maxReps = it.toIntOrNull()))
                    }
                },
                label = { Text("최대 횟수") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = notesText,
            onValueChange = {
                notesText = it
                onUpdateEntry(entry.copy(notes = it))
            },
            label = { Text("운동 메모") },
            minLines = 1
        )
    }
}



@Composable
private fun WeightSuggestionCard(
    suggestion: WeightSuggestion,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "빈 세트에도 ${formatWeight(suggestion.kg)}kg 적용?",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = onApply
                ) {
                    Text("적용")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                ) {
                    Text("안 함")
                }
            }
        }
    }
}

private data class WeightSuggestion(
    val sourceSetId: Long,
    val kg: Double
)

private fun shouldShowWeight(entry: WorkoutEntry): Boolean =
    entry.category != "스포츠" && entry.category != "유산소운동"

private fun shouldUseSportDurationInput(
    entry: WorkoutEntry,
    exercise: Exercise?,
    showWeight: Boolean
): Boolean {
    if (showWeight) return false
    if (exercise?.resolvedActivityKind() == ActivityKind.SPORT_SESSION) return true
    return entry.category == "스포츠" || entry.category.equals("sport", ignoreCase = true)
}

private fun planSummary(sets: List<WorkoutSet>, showWeight: Boolean): String {
    if (sets.isEmpty()) return "계획 0세트"
    val reps = sets.map { it.reps }.distinct().singleOrNull()
    val weight = sets.map { it.weightKg }.distinct().singleOrNull()
    val seconds = sets.map { it.seconds }.distinct().singleOrNull()
    return buildList {
        add("계획 ${sets.size}세트")
        reps?.takeIf { it > 0 }?.let { add("${it}회") }
        if (showWeight) {
            weight?.takeIf { it > 0.0 }?.let { add("${formatWeight(it)}kg") }
        }
        seconds?.takeIf { it > 0 }?.let { add("${it}초") }
    }.joinToString(" · ")
}

private fun nextRestSetNumber(
    sets: List<WorkoutSet>,
    currentSet: WorkoutSet
): Int? {
    val nextSet = sets.firstOrNull {
        it.setIndex > currentSet.setIndex && !it.confirmed
    }
    return nextSet?.setIndex
}
