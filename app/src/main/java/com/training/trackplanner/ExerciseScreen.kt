package com.training.trackplanner

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.training.trackplanner.data.Exercise
import com.training.trackplanner.data.ExerciseSearchMode
import com.training.trackplanner.data.ExerciseRuntimeMetadataEditorData

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ExerciseScreen(
    viewModel: TrainingViewModel,
    onReviewCustomMuscles: () -> Unit = {},
    onDeferCustomMuscleReview: () -> Unit = {}
) {
    val exercises by viewModel.exercises.collectAsState()
    val pendingCustomReviews by viewModel.pendingCustomMuscleRoleReviews.collectAsState()
    val runtimeMetadataById by viewModel.exerciseRuntimeMetadata.collectAsState()
    val muscleMetadataByKey by viewModel.exerciseMuscleMetadata.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var refine by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(ExerciseSearchMode.NAME) }
    var advanced by remember { mutableStateOf(ExerciseAdvancedSelection()) }
    var selectedCategory by rememberSaveable { mutableStateOf("전체") }
    var selectedSubcategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var manageMode by rememberSaveable { mutableStateOf(false) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Exercise?>(null) }
    var detailCandidate by remember { mutableStateOf<Exercise?>(null) }
    var editorData by remember { mutableStateOf<ExerciseRuntimeMetadataEditorData?>(null) }
    var managementMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val translator = rememberMetadataTranslator()
    val context = LocalContext.current
    val musclePresenter = remember(context) { CanonicalMusclePresentation.from(context) }
    val searchCatalogue = remember(context) { MetadataDisplayCatalogue.from(context) }

    LaunchedEffect(exercises.map(Exercise::stableKey)) {
        if (exercises.isNotEmpty()) viewModel.refreshExerciseRuntimeMetadata()
    }

    val visibleExercises = remember(exercises, showHidden) {
        exercises.filter { exercise -> showHidden || exercise.isActive }
    }
    val categories = remember(visibleExercises) {
        listOf("전체") + visibleExercises.map { it.category }.distinct()
    }
    val names = rememberExerciseSearchNames(visibleExercises)
    val searched = remember(visibleExercises, names, query, refine, mode, selectedCategory,
        translator, muscleMetadataByKey, musclePresenter, runtimeMetadataById, searchCatalogue) {
        searchExerciseResults(visibleExercises.filter {
            selectedCategory == "전체" || it.category == selectedCategory
        }, names, query, mode, refine, translator, muscleMetadataByKey, musclePresenter,
            searchCatalogue, runtimeMetadataById)
    }
    val broadAndSearchFiltered = remember(searched, advanced, muscleMetadataByKey, runtimeMetadataById) {
        searched.filter { advanced.matches(it, muscleMetadataByKey[it.stableKey], runtimeMetadataById[it.stableKey]) }
    }
    val selectedSubcategory = remember(selectedSubcategoryKey) {
        ExerciseSubcategory.entries.firstOrNull { it.name == selectedSubcategoryKey }
    }
    val subcategoryCounts = remember(
        broadAndSearchFiltered, selectedCategory, runtimeMetadataById, muscleMetadataByKey
    ) {
        ExerciseSubcategoryMapper.countsFor(
            exercises = broadAndSearchFiltered,
            broadCategory = selectedCategory,
            metadataByExerciseId = runtimeMetadataById,
            muscleMetadataByKey = muscleMetadataByKey
        ).mapNotNull { (subcategory, count) -> if (count > 0) subcategory to count else null }
    }
    val showSubcategoryOverview = query.isBlank() && refine.isBlank() && advanced.values.isEmpty() &&
        subcategoryCounts.isNotEmpty() && selectedSubcategory == null
    val filtered = remember(
        broadAndSearchFiltered, selectedSubcategory, runtimeMetadataById, muscleMetadataByKey
    ) {
        if (selectedSubcategory == null) {
            broadAndSearchFiltered
        } else {
            broadAndSearchFiltered.filter { exercise ->
                selectedSubcategory in ExerciseSubcategoryMapper.categoriesFor(
                    exercise,
                    runtimeMetadataById[exercise.stableKey],
                    muscleMetadataByKey[exercise.stableKey]
                )
            }
        }
    }

    deleteCandidate?.let { exercise ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("운동 삭제") },
            text = { Text("기존 기록이나 프로그램에서 쓰인 운동은 삭제되지 않습니다. 그 경우 숨김을 사용하세요.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteExerciseIfUnused(exercise.stableKey) { deleted ->
                            managementMessage = if (deleted) {
                                "운동을 삭제했습니다."
                            } else {
                                "삭제하지 않았습니다. 기본 운동이거나 기록에서 사용 중이면 숨김을 사용하세요."
                            }
                        }
                        deleteCandidate = null
                    }
                ) {
                    Text("삭제")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("취소")
                }
            }
        )
    }

    detailCandidate?.let { exercise ->
        ExerciseInfoDialog(
            exercise = exercise,
            onDismiss = { detailCandidate = null },
            metadata = runtimeMetadataById[exercise.stableKey],
            muscleMetadata = muscleMetadataByKey[exercise.stableKey],
            onEditMetadata = {
                detailCandidate = null
                viewModel.loadExerciseEditor(exercise.stableKey) { editorData = it }
            }
        )
    }

    editorData?.let { data ->
        RuntimeMetadataExerciseEditorDialog(
            initial = data,
            onDismiss = { editorData = null },
            onSave = { changed, onResult ->
                viewModel.saveExerciseEditor(changed) { result ->
                    result.onSuccess {
                        if (data.exercise.stableKey.isBlank() && changed.muscleRoles.isEmpty()) {
                            onDeferCustomMuscleReview()
                        }
                        managementMessage = "운동과 런타임 메타데이터를 저장했습니다."
                    }
                    onResult(result)
                }
            },
            onReset = {
                viewModel.resetExerciseMetadataOverride(data.exercise.stableKey) { result ->
                    result.onSuccess {
                        managementMessage = "메타데이터 기본값으로 되돌렸습니다."
                        editorData = null
                    }.onFailure { error ->
                        managementMessage = error.message ?: "메타데이터를 되돌리지 못했습니다."
                    }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "운동",
                compact = true,
                body = "운동 목록과 기본 기록 방식을 확인합니다."
            )
        }
        if (pendingCustomReviews.isNotEmpty()) {
            item {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onReviewCustomMuscles
                ) {
                    Text("근육 정보 확인할 운동 ${pendingCustomReviews.size}개 · 지금 확인")
                }
            }
        }
        item {
            ExerciseSearchControls(query, { query = it; if (it.isBlank()) refine = "" },
                mode, { mode = it }, refine, { refine = it }) {
                query = ""; refine = ""; mode = ExerciseSearchMode.NAME
                advanced = ExerciseAdvancedSelection()
                selectedCategory = "전체"; selectedSubcategoryKey = null
            }
        }
        item {
            ExerciseAdvancedFilterPanel(
                exercises = searched,
                muscleMetadataByKey = muscleMetadataByKey,
                runtimeMetadataByKey = runtimeMetadataById,
                selected = advanced,
                onSelectedChange = { advanced = it }
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExerciseCategoryFilterControls(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onSelect = { category ->
                        selectedCategory = category
                        selectedSubcategoryKey = null
                    }
                )
                if (selectedSubcategory != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = selectedSubcategory.label,
                            style = MaterialTheme.typography.titleSmall
                        )
                        TextButton(onClick = { selectedSubcategoryKey = null }) {
                            Text("세부 분류")
                        }
                    }
                }
                ExerciseManagementControls(
                    manageMode = manageMode,
                    showHidden = showHidden,
                    onAdd = { viewModel.loadExerciseEditor(null) { editorData = it } },
                    onToggleManage = { manageMode = !manageMode },
                    onToggleHidden = { showHidden = !showHidden }
                )
                managementMessage?.let { message -> Text(message) }
            }
        }
        item {
            SearchResultCount(filtered.size, searched.size)
            if (filtered.isEmpty()) InfoCard(stringResource(R.string.ui_no_exercises))
        }
        if (showSubcategoryOverview) {
            items(subcategoryCounts, key = { it.first.name }) { (subcategory, count) ->
                Surface(
                    onClick = { selectedSubcategoryKey = subcategory.name },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(subcategory.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("${count}개", color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(filtered, key = Exercise::stableKey) { exercise ->
                ExerciseListItem(
                    exercise = exercise,
                    selected = false,
                    onClick = { detailCandidate = exercise },
                    onInfo = { detailCandidate = exercise }
                )
                if (manageMode) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.setExerciseActive(exercise.stableKey, !exercise.isActive)
                                managementMessage = if (exercise.isActive) {
                                    "운동을 숨겼습니다."
                                } else {
                                    "운동 숨김을 해제했습니다."
                                }
                            }
                        ) {
                            Text(if (exercise.isActive) "숨김" else "숨김 해제", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { deleteCandidate = exercise }) {
                            Text("삭제", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { viewModel.loadExerciseEditor(exercise.stableKey) { editorData = it } }
                        ) {
                            Text("수정", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ExerciseCategoryFilterControls(
    categories: List<String>,
    selectedCategory: String,
    onSelect: (String) -> Unit
) {
    val translator = rememberMetadataTranslator()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        categories.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onSelect(category) },
                label = {
                    Text(
                        modifier = Modifier.widthIn(min = 40.dp),
                        textAlign = TextAlign.Center,
                        text = if (category == "전체") category else {
                            translator.translate("exercise.category", category).orEmpty()
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            )
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ExerciseManagementControls(
    manageMode: Boolean,
    showHidden: Boolean,
    onAdd: () -> Unit,
    onToggleManage: () -> Unit,
    onToggleHidden: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Button(onClick = onAdd) {
            Text("운동 추가", maxLines = 1, softWrap = false)
        }
        OutlinedButton(onClick = onToggleManage) {
            Text(
                if (manageMode) "관리 종료" else "운동 목록 관리",
                maxLines = 1,
                softWrap = false
            )
        }
        if (manageMode) {
            FilterChip(
                selected = showHidden,
                onClick = onToggleHidden,
                label = { Text("숨김 보기", maxLines = 1, softWrap = false) }
            )
        }
    }
}
