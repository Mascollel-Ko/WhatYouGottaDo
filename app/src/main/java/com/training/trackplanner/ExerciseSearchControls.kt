package com.training.trackplanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.ExerciseSearchMatcher
import com.training.trackplanner.data.ExerciseSearchMode
import com.training.trackplanner.data.EffectiveMuscleMetadata
import com.training.trackplanner.data.RuntimeExerciseMetadata
import com.training.trackplanner.localization.LocalizedPresentation

@Composable
internal fun rememberExerciseSearchNames(exercises: List<Exercise>): Map<String, List<String>> {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0].toLanguageTag()
    return remember(exercises, context, locale) {
        exercises.associate { exercise ->
            exercise.stableKey to listOf(exercise.name,
                if (exercise.isCustom) exercise.name else
                    LocalizedPresentation.exerciseName(context, exercise.stableKey, exercise.name)).distinct()
        }
    }
}

/** Shared by the management list and all exercise picker entry points. */
internal fun searchExerciseResults(
    exercises: List<Exercise>, names: Map<String, List<String>>, query: String,
    mode: ExerciseSearchMode, refine: String, translator: MetadataTranslator,
    muscles: Map<String, EffectiveMuscleMetadata>, presenter: CanonicalMusclePresentation,
    catalogue: MetadataDisplayCatalogue, runtime: Map<String, RuntimeExerciseMetadata>
): List<Exercise> {
    fun allFields(exercise: Exercise, text: String): Boolean =
        ExerciseSearchMatcher.matchesAny(names[exercise.stableKey].orEmpty() +
            listOf(exercise.name, exercise.detail1, exercise.detail2), text) ||
            exercise.matchesMetadataQuery(text, translator, muscles[exercise.stableKey],
                presenter, catalogue, runtime[exercise.stableKey])
    val matched = exercises.filter { exercise ->
        ExerciseSearchMatcher.matchesMode(names[exercise.stableKey] ?: listOf(exercise.name), query, mode) {
            allFields(exercise, query)
        } && allFields(exercise, refine)
    }
    return if (query.isBlank()) matched else matched.sortedBy {
        ExerciseSearchMatcher.nameRank(names[it.stableKey] ?: listOf(it.name), query)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseSearchControls(
    query: String, onQueryChange: (String) -> Unit,
    mode: ExerciseSearchMode, onModeChange: (ExerciseSearchMode) -> Unit,
    refine: String, onRefineChange: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(value = query, onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().testTag("exercise-search-query"),
            label = { Text("운동 검색") }, singleLine = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExerciseSearchMode.entries.forEach { option ->
                FilterChip(selected = option == mode, onClick = { onModeChange(option) },
                    modifier = Modifier.testTag("exercise-search-mode-${option.name}"),
                    label = { Text(when (option) {
                        ExerciseSearchMode.NAME -> "운동명"
                        ExerciseSearchMode.EXACT -> "정확히 일치"
                        ExerciseSearchMode.ALL -> "통합 검색"
                    }) })
            }
        }
        if (query.isNotBlank() || refine.isNotBlank()) {
            OutlinedTextField(value = refine, onValueChange = onRefineChange,
                modifier = Modifier.fillMaxWidth().testTag("exercise-search-refine"),
                label = { Text("검색 결과 내 재검색") }, singleLine = true)
            Text("재검색은 운동명과 운동 정보를 함께 검색합니다.", style = MaterialTheme.typography.labelSmall)
        }
        TextButton(onClick = onClear) { Text("검색·필터 초기화") }
    }
}
