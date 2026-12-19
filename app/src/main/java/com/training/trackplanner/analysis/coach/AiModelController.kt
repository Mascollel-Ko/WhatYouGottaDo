package com.training.trackplanner.analysis.coach

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class AiModelState(
    val selection: AiModelSelection? = null,
    val listing: AiModelListing? = null,
    val refreshing: Boolean = false,
    val error: AiCoachFailure? = null
) {
    val busy get() = refreshing
}

internal class AiModelController(
    private val scope: CoroutineScope,
    private val store: AiCoachLocalStore, private val remote: OpenRouterAiCoach
) {
    private val mutable = MutableStateFlow(AiModelState())
    val state = mutable.asStateFlow()
    private var job: Job? = null

    init {
        scope.launch {
            try {
                val selection = withContext(Dispatchers.IO) { store.selection() }
                mutable.update { if (it.selection == null) it.copy(selection = selection) else it }
            } catch (_: java.io.IOException) {
                mutable.update { it.copy(error = AiCoachFailure(AiCoachError.Storage)) }
            }
        }
    }

    fun refresh() = launch {
        mutable.update { it.copy(refreshing = true, error = null) }
        try {
            val (selection, listing) = withContext(Dispatchers.IO) {
                store.selection() to remote.listModels(store.key(), workoutOnly = true)
            }
            mutable.update { it.copy(selection = selection, listing = listing) }
        } finally {
            mutable.update { it.copy(refreshing = false) }
        }
    }

    fun select(candidate: AiModelCandidate, onSelected: () -> Unit) {
        val selection = candidate.selection
        if (candidate.issue != null || !selection.allowsWorkoutData()) return
        launch {
            withContext(Dispatchers.IO) {
                if (store.key() == null) throw AiCoachFailure(AiCoachError.Account)
                store.select(selection)
            }
            mutable.update { it.copy(selection = selection, error = null) }
            onSelected()
        }
    }

    fun useAutomatic(onSelected: () -> Unit) = launch {
        withContext(Dispatchers.IO) { store.select(null) }
        mutable.update { it.copy(selection = null, error = null) }
        onSelected()
    }

    private fun launch(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        job = scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: AiCoachFailure) {
                mutable.update { it.copy(error = failure) }
            } catch (_: java.io.IOException) {
                mutable.update { it.copy(error = AiCoachFailure(AiCoachError.Storage)) }
            }
        }
    }
}
