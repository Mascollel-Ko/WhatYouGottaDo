package com.training.trackplanner.analysis.insight

import org.junit.Assert.assertEquals
import org.junit.Test

class AiInsightHighlightPolicyTest {
    @Test fun representativeMusclesFollowEvidenceAndKeepObservedDecline() {
        val focusCases = listOf("CHEST", "BACK_LATS", "QUADS", "HAMSTRINGS", "SHOULDERS", "CALVES", "GLUTES")
        for (focus in focusCases) {
            val exposures = focusCases.map { muscle ->
                InsightExposure(muscle, if (muscle == focus) 20.0 else 6.0, 5.0, 4, 4)
            }
            assertEquals(focus, prioritizeMuscleSeries(exposures).first())
        }

        val exposures = listOf(InsightExposure("CHEST", 20.0, 12.0, 4, 4),
            InsightExposure("CALVES", null, 5.0, 0, 3),
            InsightExposure("HAMSTRINGS", 3.0, 9.0, 2, 4))
        assertEquals(listOf("CHEST", "HAMSTRINGS"), prioritizeMuscleSeries(exposures).take(2))
        assertEquals(listOf("CHEST", "CALVES"), prioritizeMuscleSeries(exposures.take(2)))
    }

    @Test fun missingComparisonAndObservedZeroHaveDifferentSemantics() {
        assertEquals(listOf(4.0, null, "ZERO_BASELINE"), insightDelta(4.0, 0.0))
        assertEquals(listOf(0.0, null, "ZERO_BASELINE"), insightDelta(0.0, 0.0))
        assertEquals(listOf(null, null, "NO_RECORD"), insightDelta(4.0, null))
        assertEquals(listOf(null, null, "NO_RECORD"), insightDelta(null, 4.0))
    }
}
