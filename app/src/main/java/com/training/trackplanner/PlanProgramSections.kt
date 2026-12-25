package com.training.trackplanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.ProgramSetPrescription
import com.training.trackplanner.data.ProgramSetPrescriptionResolver
import com.training.trackplanner.data.plannedRpeLabel
import com.training.trackplanner.data.programEffortDisplay
import com.training.trackplanner.data.TrainingProgram
import com.training.trackplanner.data.TrainingProgramItem
import com.training.trackplanner.data.TrainingProgramItemSet
import com.training.trackplanner.localization.localizedExerciseName
import com.training.trackplanner.localization.localizedProgramName

@Composable
internal fun ProgramDaySummaryHeader(weekNumber: Int, dayOfWeek: Int) {
    Text(
        text = programDayLabel(weekNumber, dayOfWeek),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

/** A single lazy item: only the exercise cards entering the viewport are composed. */
@Composable
internal fun ProgramDaySummaryExerciseCard(
    item: TrainingProgramItem,
    storedSets: List<TrainingProgramItemSet>,
    onExerciseInfo: (String) -> Unit,
    availableExerciseKeys: Set<String>,
    translator: MetadataTranslator,
    progressionControl: @Composable (Long) -> Unit = {}
) {
    val displayName = localizedExerciseName(item.exerciseStableKey, item.exerciseName)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    MaterialText(displayName, fontWeight = FontWeight.SemiBold)
                    item.category.takeIf(String::isNotBlank)?.let { category ->
                        Text(
                            translator.translate("exercise.category", category).orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (item.exerciseStableKey in availableExerciseKeys) {
                    IconButton(onClick = { onExerciseInfo(item.exerciseStableKey) }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(
                                R.string.exercise_info_content_description,
                                displayName
                            )
                        )
                    }
                }
            }
            programPrescriptionLines(item, storedSets).forEach { line ->
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
            if (item.restSeconds > 0) {
                Text(
                    stringResource(R.string.inter_set_rest, item.restSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            progressionControl(item.id)
            if (item.prescription.isNotBlank()) {
                Text(
                    item.prescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Retained for existing call sites; the detailed plan list uses item-level virtualization. */
@Composable
internal fun ProgramDaySummarySection(
    weekNumber: Int,
    dayOfWeek: Int,
    items: List<TrainingProgramItem>,
    setsByItemId: Map<Long, List<TrainingProgramItemSet>>,
    onExerciseInfo: (String) -> Unit,
    availableExerciseKeys: Set<String>,
    progressionControl: @Composable (Long) -> Unit = {}
) {
    val translator = rememberMetadataTranslator()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProgramDaySummaryHeader(weekNumber, dayOfWeek)
        items.forEach { item ->
            ProgramDaySummaryExerciseCard(
                item = item,
                storedSets = setsByItemId[item.id].orEmpty(),
                onExerciseInfo = onExerciseInfo,
                availableExerciseKeys = availableExerciseKeys,
                translator = translator,
                progressionControl = progressionControl
            )
        }
    }
}
@Composable
private fun programPrescriptionLines(
    item: TrainingProgramItem,
    storedSets: List<TrainingProgramItemSet>
): List<String> {
    val sets = ProgramSetPrescriptionResolver.resolve(item, storedSets)
    val effort = programEffortDisplay(sets)
    val uniform = sets.map { Triple(it.reps, it.weightKg, it.seconds) }.distinct().size == 1
    return if (uniform) {
        listOf(
            "${pluralStringResource(R.plurals.set_count, sets.size, sets.size)} · " +
                sets.first().displayText() + effort.commonTargetRpeMin.plannedRpeSuffix()
        )
    } else {
        sets.mapIndexed { index, set ->
            val suffix = effort.commonTargetRpeMin?.plannedRpeSuffix()
                ?: effort.perSetTargetRpeMin.getOrNull(index).plannedRpeSuffix()
            "${stringResource(R.string.set_ordinal, set.setIndex)} · ${set.displayText()}${if (index == 0) suffix else if (effort.commonTargetRpeMin != null) "" else suffix}"
        }
    }
}

@Composable
private fun ProgramSetPrescription.displayText(): String =
    buildList {
        if (reps > 0) add(pluralStringResource(R.plurals.repetition_count, reps, reps))
        if (weightKg > 0.0) add("${formatDecimal(weightKg)}kg")
        if (seconds > 0) add(stringResource(R.string.seconds_short, seconds))
    }.ifEmpty { listOf(stringResource(R.string.prescription_none)) }.joinToString(" · ")

private fun Double?.plannedRpeSuffix(): String = plannedRpeLabel(this)?.let { " · $it" }.orEmpty()


@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ProgramCard(
    program: TrainingProgram,
    onClick: () -> Unit,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit = {},
    applyModifier: Modifier = Modifier
) {
    val displayName = localizedProgramName(program)
    var menu by remember(program.id) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MaterialText(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${program.durationDays}일 프로그램", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (program.weeklyTrainingDays > 0) {
                        Text("${program.weeklyTrainingDays}일/주", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.testTag("programActions-${program.id}")) {
                    Icon(Icons.Outlined.MoreVert, stringResource(R.string.ui_program_actions))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("수정") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                        onClick = { menu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.community_publish)) },
                        leadingIcon = { Icon(Icons.Outlined.Share, null) },
                        onClick = { menu = false; onShare() }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("삭제", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onClick, modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small) {
                Text("열기")
            }
            Button(modifier = applyModifier.weight(1f), shape = MaterialTheme.shapes.small, onClick = onApply) {
                Text("적용")
            }
        }
    }
}
