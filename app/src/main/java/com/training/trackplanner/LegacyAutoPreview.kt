package com.training.trackplanner

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.program.legacy.LegacyAutoSkeleton
import com.training.trackplanner.data.program.legacy.LegacyAutoSkeletonItem
import com.training.trackplanner.data.ProgramSetPrescription
import com.training.trackplanner.data.LegacyAutoSetRows
import com.training.trackplanner.data.LegacyProgressionDraft
import com.training.trackplanner.data.ProgramExecutionDraft
import com.training.trackplanner.data.ExerciseMetadataAdapter
import com.training.trackplanner.data.ProgressMetricRuntimeBehavior
import com.training.trackplanner.data.RuntimeExerciseMetadata
import com.training.trackplanner.data.RuntimeExerciseMetadataDefaults
import com.training.trackplanner.data.program.legacy.deleteDraftItem
import com.training.trackplanner.data.program.legacy.resolvedWeekDaySchedule
import com.training.trackplanner.data.program.legacy.upsertDraftItem
import com.training.trackplanner.data.program.legacy.withWeekDays
import com.training.trackplanner.localization.localizedExerciseName
import com.training.trackplanner.localization.localizedUiText

@Composable
internal fun LegacyAutoSkeletonPreview(
    skeleton: LegacyAutoSkeleton,
    exercises: List<Exercise>,
    metadataByExerciseId: Map<String, RuntimeExerciseMetadata>,
    progressionDraft: LegacyProgressionDraft,
    onProgressionChange: (LegacyProgressionDraft) -> Unit,
    muscleMetadataByKey: Map<String, com.training.trackplanner.data.EffectiveMuscleMetadata> = emptyMap(),
    onSkeletonChange: (LegacyAutoSkeleton) -> Unit
) {
    val execution = remember(skeleton, progressionDraft) { progressionDraft.executionDraft(skeleton) }
    var selectedWeek by rememberSaveable(skeleton.suggestedName) { mutableStateOf(1) }
    var selectedDay by rememberSaveable(skeleton.suggestedName) { mutableStateOf(1) }
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<LegacyAutoSkeletonItem?>(null) }
    var removeDayTarget by remember { mutableStateOf<Int?>(null) }
    val schedule = skeleton.resolvedWeekDaySchedule()
    val selectedDays = schedule[selectedWeek].orEmpty().sorted()

    LaunchedEffect(schedule, selectedWeek) {
        if (selectedWeek !in schedule.keys) selectedWeek = schedule.keys.minOrNull() ?: 1
        val days = schedule[selectedWeek].orEmpty().sorted()
        selectedDay = days.firstOrNull { it == selectedDay } ?: days.firstOrNull() ?: 1
    }

    removeDayTarget?.let { day ->
        AlertDialog(
            onDismissRequest = { removeDayTarget = null },
            title = { Text("요일 제거") },
            text = { Text("이 요일의 운동도 함께 제거됩니다.") },
            confirmButton = {
                Button(
                    onClick = {
                        val nextDays = schedule[selectedWeek].orEmpty() - day
                        onSkeletonChange(skeleton.withWeekDays(selectedWeek, nextDays))
                        removeDayTarget = null
                    }
                ) { Text("제거") }
            },
            dismissButton = {
                TextButton(onClick = { removeDayTarget = null }) { Text("취소") }
            }
        )
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            exercises = exercises.filter(Exercise::isActive),
            muscleMetadataByKey = muscleMetadataByKey,
            runtimeMetadataByKey = metadataByExerciseId,
            onDismiss = { showExercisePicker = false },
            onSelect = { exercise ->
                val metadata = metadataByExerciseId[exercise.stableKey] ?: RuntimeExerciseMetadataDefaults.forExercise(exercise)
                val nextOrder = skeleton.items
                    .filter { it.weekNumber == selectedWeek && it.dayOfWeek == selectedDay }
                    .maxOfOrNull(LegacyAutoSkeletonItem::orderIndex)
                    ?.plus(1)
                    ?: 1
                editingItem = draftItemForExercise(exercise, metadata, selectedWeek, selectedDay, nextOrder)
                showExercisePicker = false
            }
        )
    }

    editingItem?.let { item ->
        LegacyProgramDraftItemDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onSkeletonChange(skeleton.upsertDraftItem(updated))
                editingItem = null
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProgramDraftEditTab(
                    skeleton = skeleton,
                    execution = execution,
                    onProgressionChange = { onProgressionChange(LegacyProgressionDraft.fromExecutionDraft(it)) },
                    selectedWeek = selectedWeek,
                    selectedDay = selectedDay,
                    selectedDays = selectedDays,
                    onSelectWeek = { selectedWeek = it },
                    onSelectDay = { selectedDay = it },
                    onToggleDay = { day ->
                        val currentDays = schedule[selectedWeek].orEmpty()
                        if (day in currentDays) {
                            val hasItems = skeleton.items.any { it.weekNumber == selectedWeek && it.dayOfWeek == day }
                            if (hasItems) {
                                removeDayTarget = day
                            } else {
                                onSkeletonChange(skeleton.withWeekDays(selectedWeek, currentDays - day))
                            }
                        } else {
                            onSkeletonChange(skeleton.withWeekDays(selectedWeek, currentDays + day))
                            selectedDay = day
                        }
                    },
                    onAddExercise = { showExercisePicker = true },
                    onEditItem = { editingItem = it },
                    onDeleteItem = { item -> onSkeletonChange(skeleton.deleteDraftItem(item.localId)) }
                )
            }
        }
    }
}

@Composable
private fun ProgramDraftEditTab(
    skeleton: LegacyAutoSkeleton,
    execution: ProgramExecutionDraft,
    onProgressionChange: (ProgramExecutionDraft) -> Unit,
    selectedWeek: Int,
    selectedDay: Int,
    selectedDays: List<Int>,
    onSelectWeek: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onToggleDay: (Int) -> Unit,
    onAddExercise: () -> Unit,
    onEditItem: (LegacyAutoSkeletonItem) -> Unit,
    onDeleteItem: (LegacyAutoSkeletonItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ProgramTemporalSelector(skeleton.weekPlans.map { it.weekIndex }, setOf(selectedWeek),
            "program-week", { programWeekChipLabel(it) }, onSelectWeek, { programWeekLabel(it) })
        MaterialText(stringResource(R.string.program_week_training_days, selectedWeek), fontWeight = FontWeight.SemiBold)
        ProgramTemporalSelector((1..7).toList(), selectedDays.toSet(),
            "program-day-toggle", { programWeekdayChipLabel(it) }, onToggleDay, { programWeekdayLabel(it) })
        if (selectedDays.isEmpty()) {
            Text("이 주차에 운동 요일을 선택하세요.")
            return@Column
        }
        ProgramTemporalSelector(selectedDays, setOf(selectedDay),
            "program-day-view", { programWeekdayChipLabel(it) }, onSelectDay, { programWeekdayLabel(it) })
        val dayItems = skeleton.items
            .filter { it.weekNumber == selectedWeek && it.dayOfWeek == selectedDay }
            .sortedWith(compareBy<LegacyAutoSkeletonItem> { it.orderIndex }.thenBy { it.localId })
        MaterialText(programWeekdayLabel(selectedDay), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (dayItems.isEmpty()) {
            Text("이 요일에는 아직 운동이 없습니다.")
        } else {
            dayItems.forEach { item ->
                ProgramDraftItemRow(
                    item = item,
                    onEdit = { onEditItem(item) },
                    onDelete = { onDeleteItem(item) }
                )
                val executionItem = execution.items.single { it.localId == item.localId }
                if (executionItem.progressionBinding != null) {
                    Box(Modifier.testTag("legacy-progression-${item.localId}")) {
                        ProgressionDraftControl(executionItem, execution, onChange = onProgressionChange)
                    }
                }
            }
        }
        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = onAddExercise) {
            Text("+ 운동 추가")
        }
    }
}

@Composable
private fun ProgramDraftItemRow(
    item: LegacyAutoSkeletonItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val displayName = localizedExerciseName(item.exerciseStableKey, item.exerciseName)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MaterialText(displayName, fontWeight = FontWeight.SemiBold)
                programSetSummaryLines(item).forEach { line ->
                    MaterialText(
                        line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onEdit) { Text("수정") }
            TextButton(onClick = onDelete) { Text("삭제") }
        }
    }
}

@Composable
internal fun LegacyProgramDraftItemDialog(
    item: LegacyAutoSkeletonItem,
    onDismiss: () -> Unit,
    onSave: (LegacyAutoSkeletonItem) -> Unit
) {
    val displayName = localizedExerciseName(item.exerciseStableKey, item.exerciseName)
    var sets by remember(item.localId) {
        mutableStateOf(LegacyAutoSetRows.resolve(item))
    }
    var restText by rememberSaveable(item.localId) { mutableStateOf(item.restSeconds.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { MaterialText(displayName) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                    .testTag("program-item-edit-scroll"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sets.forEachIndexed { index, set ->
                    MaterialText(stringResource(R.string.set_ordinal, index + 1), fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgramNumberField(
                            Modifier.weight(1f),
                            "반복",
                            set.reps.toString(),
                            onChange = { value ->
                                sets = sets.updated(
                                    index,
                                    set.copy(reps = (value.toIntOrNull() ?: 0).coerceAtLeast(0))
                                )
                            }
                        )
                        ProgramNumberField(
                            Modifier.weight(1f),
                            stringResource(R.string.duration_label),
                            set.seconds.toString(),
                            onChange = { value ->
                                sets = sets.updated(
                                    index,
                                    set.copy(seconds = (value.toIntOrNull() ?: 0).coerceAtLeast(0))
                                )
                            },
                            suffix = stringResource(R.string.program_unit_seconds)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgramDecimalField(
                            Modifier.weight(1f),
                            "중량",
                            formatDecimal(set.weightKg),
                            onChange = { value ->
                                sets = sets.updated(
                                    index,
                                    set.copy(
                                        weightKg = (value.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                        estimatedLoadKg = (value.toDoubleOrNull() ?: 0.0).takeIf { it > 0.0 },
                                        loadSource = com.training.trackplanner.data.ProgramLoadSource.USER_FIXED,
                                        loadState = com.training.trackplanner.data.ProgramLoadState.EXPLICIT_LOAD,
                                        freshRir = null,
                                        expectedRir = null,
                                        relativeIntensity = null,
                                        evidenceVersion = "USER_WEIGHT_EDIT"
                                    )
                                )
                            },
                            suffix = stringResource(R.string.program_unit_kg)
                        )
                        TextButton(
                            enabled = sets.size > 1,
                            onClick = {
                                sets = sets
                                    .filterIndexed { current, _ -> current != index }
                                    .mapIndexed { current, value -> value.copy(setIndex = current + 1) }
                            }
                        ) {
                            Text("삭제")
                        }
                    }
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val previous = sets.lastOrNull() ?: ProgramSetPrescription(1, 0, 0.0, 0)
                        sets = sets + previous.copy(setIndex = sets.size + 1)
                    }
                ) {
                    Text("세트 추가")
                }
                ProgramNumberField(Modifier.fillMaxWidth(), "휴식", restText, onChange = { restText = it }, suffix = stringResource(R.string.program_unit_seconds))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedSets = sets.mapIndexed { index, set -> set.copy(setIndex = index + 1) }
                    val summary = LegacyAutoSetRows.summarize(normalizedSets)
                    onSave(
                        item.copy(
                            setCount = summary.setCount,
                            reps = summary.reps,
                            seconds = summary.seconds,
                            weightKg = summary.weightKg,
                            restSeconds = (restText.toIntOrNull() ?: 0).coerceAtLeast(0),
                            setPrescriptions = normalizedSets
                        )
                    )
                }
            ) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

private fun List<ProgramSetPrescription>.updated(
    index: Int,
    value: ProgramSetPrescription
): List<ProgramSetPrescription> =
    mapIndexed { current, existing -> if (current == index) value else existing }

@Composable
private fun programSetSummaryLines(item: LegacyAutoSkeletonItem): List<String> {
    val sets = LegacyAutoSetRows.resolve(item)
    val rest = item.restSeconds.takeIf { it > 0 }
        ?.let { stringResource(R.string.rest_seconds_suffix, it) }
        .orEmpty()
    if (sets.map { Triple(it.reps, it.weightKg, it.seconds) }.distinct().size == 1) {
        return listOf(
            "${pluralStringResource(R.plurals.set_count, sets.size, sets.size)} · " +
                "${sets.first().displayText()}$rest"
        )
    }
    return sets.map { set ->
        "${stringResource(R.string.set_ordinal, set.setIndex)} · ${set.displayText()}$rest"
    }
}

@Composable
private fun ProgramSetPrescription.displayText(): String =
    buildList {
        if (reps > 0) add(pluralStringResource(R.plurals.repetition_count, reps, reps))
        if (weightKg > 0.0) add("${formatDecimal(weightKg)}kg")
        if (seconds > 0) add(stringResource(R.string.seconds_short, seconds))
    }.ifEmpty { listOf(stringResource(R.string.prescription_none)) }.joinToString(" · ")

private fun draftItemForExercise(
    exercise: Exercise,
    metadata: RuntimeExerciseMetadata,
    weekNumber: Int,
    dayOfWeek: Int,
    orderIndex: Int
): LegacyAutoSkeletonItem {
    val timed = ExerciseMetadataAdapter.progressMetricBehavior(metadata.progressMetricType) in setOf(
        ProgressMetricRuntimeBehavior.REPS_OR_TIME,
        ProgressMetricRuntimeBehavior.DISTANCE_OR_TIME,
        ProgressMetricRuntimeBehavior.SESSION_DURATION
    )
    return LegacyAutoSkeletonItem(
        localId = "manual-$weekNumber-$dayOfWeek-${exercise.stableKey}-${System.nanoTime()}",
        weekNumber = weekNumber,
        dayOfWeek = dayOfWeek,
        orderIndex = orderIndex,
        exerciseStableKey = exercise.stableKey,
        exerciseName = exercise.name,
        category = exercise.category,
        restSeconds = exercise.defaultRestSeconds,
        prescription = "",
        setCount = 1,
        reps = if (timed) 0 else 10,
        weightKg = 0.0,
        seconds = if (timed) 30 else 0,
        selectionReason = "수동 추가",
        weightSource = "MANUAL_INPUT",
        trainingSlot = metadata.programSlot,
        stableKey = exercise.stableKey,
        movementFamily = metadata.movementFamily,
        movementSubtype = metadata.movementSubtype,
        metadataProgramSlot = metadata.programSlot,
        redundancyGroup = metadata.redundancyGroup,
        strengthProgressionGroup = metadata.strengthProgressionGroup,
        primaryStressProfile = metadata.primaryStressProfile,
        stressMagnitudeHint = metadata.stressMagnitudeHint,
        neuromuscularStressLevel = metadata.neuromuscularStressLevel,
        systemicMuscularStressLevel = metadata.systemicMuscularStressLevel,
        localMuscularStressLevel = metadata.localMuscularStressLevel,
        jointTendonImpactStressLevel = metadata.jointTendonImpactStressLevel,
        movementFocusDemandLevel = metadata.movementFocusDemandLevel,
        recoveryDurationClass = metadata.recoveryDurationClass,
        badmintonTransferLevel = metadata.badmintonTransferLevel,
        primarySlotCapabilities = metadata.badmintonTransferType.values
    )
}
