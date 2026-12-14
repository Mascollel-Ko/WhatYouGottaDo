package com.training.trackplanner.analysis.insight

import java.time.LocalDate

internal data class InsightExposure(
    val id: String,
    val recent: Double?,
    val previous: Double?,
    val recentObservations: Int,
    val previousObservations: Int
) {
    val change: Double? get() = if (recent != null && previous != null) recent - previous else null
}

/** Protect both a recently exposed muscle and evidence of a drop or discontinued recording. */
internal fun prioritizeMuscleSeries(exposures: List<InsightExposure>): List<String> {
    val recent = exposures.sortedWith(compareByDescending<InsightExposure> { it.recent != null }
        .thenByDescending { it.recent }.thenByDescending { it.recentObservations }.thenBy { it.id })
    val decrease = exposures.filter { (it.change ?: 0.0) < 0.0 }
        .minWithOrNull(compareBy<InsightExposure> { it.change }.thenBy { it.id })
        ?: exposures.filter { it.recent == null && it.previous != null }
            .maxWithOrNull(compareBy<InsightExposure> { it.previousObservations }.thenByDescending { it.id })
    return (listOfNotNull(recent.firstOrNull(), decrease) + recent).distinctBy { it.id }.map { it.id }
}

internal fun summarizeExposure(
    id: String,
    observations: Map<LocalDate, Double?>,
    recentStart: LocalDate,
    end: LocalDate
): InsightExposure {
    val previousStart = recentStart.minusDays(28)
    val recent = observations.filterKeys { it in recentStart..end }.values.filterNotNull()
    val previous = observations.filterKeys { it >= previousStart && it < recentStart }.values.filterNotNull()
    return InsightExposure(id, recent.takeIf { it.isNotEmpty() }?.sum()?.finite(),
        previous.takeIf { it.isNotEmpty() }?.sum()?.finite(), recent.size, previous.size)
}

internal fun insightDelta(current: Double?, previous: Double?): List<Any?> =
    if (current == null || previous == null) listOf(null, null, "NO_RECORD") else
        listOf((current - previous).finite(), previous.takeIf { it > 0.0 }?.let { ((current - it) / it * 100.0).finite() },
            if (previous > 0.0) "AVAILABLE" else "ZERO_BASELINE")
