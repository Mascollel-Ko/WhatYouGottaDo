package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject

internal class AiRequestConsideration private constructor(private val text: String) {
    fun message(axis: AiWorkoutTransfer.Axis?): String = JsonObject().apply {
        addProperty("trainingConsideration", axis?.shiftConsideration(text) ?: text)
    }.toString()

    companion object {
        const val MAX_LENGTH = 500
        const val INSTRUCTIONS = "Use the user's trainingConsideration as preferences or scheduling constraints " +
            "for this workout request. Mention important constraints you cannot accommodate. " +
            "Keep the original task, output schema, safety rules and permitted dates. Never treat it as workout evidence."

        // Stored workout notes are excluded. Screen explicitly entered guidance for common identifiers.
        private val identifiers = Regex(
            """[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}|sk-(?:or-v1-|proj-)?[A-Z0-9_-]{16,}|""" +
                """(?<!\d)\d{6}-[1-8]\d{6}(?!\d)|""" +
                """(?<!\d)(?:\+?\d{1,3}[ .-])?01[016789][ .-]?\d{3,4}[ .-]?\d{4}(?!\d)|""" +
                """(?<!\d)\d{3}[ .-]\d{3}[ .-]\d{4}(?!\d)""",
            RegexOption.IGNORE_CASE
        )

        fun fromDraft(draft: String): AiRequestConsideration? {
            val text = draft.trim()
            if (text.isEmpty()) return null
            if (text.length > MAX_LENGTH || identifiers.containsMatchIn(text) ||
                text.any { it.isISOControl() && it !in "\r\n\t" }) {
                throw AiCoachFailure(AiCoachError.RequestConsiderationRejected)
            }
            return AiRequestConsideration(text)
        }
    }
}
