package com.training.trackplanner.analysis.coach

import android.content.res.AssetManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference

internal data class AiModelState(
    val selection: AiModelSelection? = null,
    val listing: AiModelListing? = null,
    val refreshing: Boolean = false,
    val running: AiModelFixture? = null,
    val result: AiModelTestResult? = null,
    val successes: Set<AiModelFixture> = emptySet(),
    val error: AiCoachFailure? = null
) {
    val busy get() = refreshing || running != null
}

internal class AiModelController(
    private val scope: CoroutineScope, private val assets: AssetManager,
    private val store: AiCoachLocalStore, private val remote: OpenRouterAiCoach
) {
    private val mutable = MutableStateFlow(AiModelState())
    val state = mutable.asStateFlow()
    private var job: Job? = null

    init {
        scope.launch {
            try {
                val (selection, successes) = withContext(Dispatchers.IO) {
                    val selection = store.selection()
                    selection to selection?.let(store::fixtureSuccesses).orEmpty()
                }
                mutable.update { if (it.selection == null) it.copy(selection = selection, successes = successes) else it }
            } catch (_: java.io.IOException) {
                mutable.update { it.copy(error = AiCoachFailure(AiCoachError.Storage)) }
            }
        }
    }

    fun refresh() = launch {
        mutable.update { it.copy(refreshing = true, error = null) }
        try {
            val (selection, listing, successes) = withContext(Dispatchers.IO) {
                val selection = store.selection()
                Triple(selection, remote.listModels(store.key()), selection?.let(store::fixtureSuccesses).orEmpty())
            }
            mutable.update { it.copy(selection = selection, listing = listing, successes = successes) }
        } finally {
            mutable.update { it.copy(refreshing = false) }
        }
    }

    fun select(candidate: AiModelCandidate) {
        if (candidate.issue != null) return
        launch {
            val selection = candidate.selection
            val successes = withContext(Dispatchers.IO) {
                if (store.key() == null) throw AiCoachFailure(AiCoachError.Account)
                store.select(selection)
                store.fixtureSuccesses(selection)
            }
            mutable.update { it.copy(selection = selection, successes = successes, result = null, error = null) }
        }
    }

    fun test(fixture: AiModelFixture) {
        val selection = mutable.value.selection ?: return
        if (mutable.value.listing?.candidates?.none { it.selection == selection && it.issue == null } != false) return
        launch {
            mutable.update { it.copy(running = fixture, result = null, error = null) }
            try {
                val result = withContext(Dispatchers.IO) {
                    val key = store.key() ?: throw AiCoachFailure(AiCoachError.Account)
                    val events = mutableListOf<AiCoachEvaluationEvent>()
                    val error = AtomicReference<String?>()
                    val diagnostic = OpenRouterAiCoach(
                        AiCoachHttpsTransport(syntheticFixtures = true) { error.set(syntheticErrorDetail(it, key)) },
                        selected = store::selection
                    )
                    try {
                        val receipt = diagnostic.runFixture(key, selection, fixture, assets, { events.add(it) }) {
                            if (store.key() != key) throw AiCoachFailure(AiCoachError.Account)
                        }
                        if (store.key() == key && store.selection() == selection) store.recordFixtureSuccess(selection, fixture)
                        AiModelTestResult(selection, fixture, receipt, null, events.toList(), null)
                    } catch (failure: AiCoachFailure) {
                        AiModelTestResult(selection, fixture, null, failure, events.toList(), error.get())
                    }
                }
                val (usage, successes) = withContext(Dispatchers.IO) {
                    val usage = try {
                        store.key()?.let { remote.freeUsage(it) }
                    } catch (_: AiCoachFailure) {
                        null
                    }
                    usage to store.fixtureSuccesses(selection)
                }
                mutable.update { current ->
                    if (current.selection != selection) current else current.copy(
                        result = result, successes = successes, listing = current.listing?.copy(usage = usage)
                    )
                }
            } finally {
                mutable.update { it.copy(running = null) }
            }
        }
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
