package com.training.trackplanner.analysis.coach

import android.content.res.AssetManager
import com.google.gson.JsonObject

internal enum class AiModelFixture(private val file: String?) {
    Short(null), Raw("raw"), Profiles("v1"), Columns("v2"), Timeline("v4");

    fun load(assets: AssetManager): AiModelSample {
        if (file == null) return AiModelSample(
            "This is a short synthetic free API test. Return a JSON object with one diagnosis item and one improvement item.",
            """{"dataset":"SYNTHETIC_ONLY","exercise":"squat","previousReps":5,"latestReps":6,"kg":30}""",
            checkNotNull(jsonObject("""{"type":"object","additionalProperties":false,"required":["diagnosis","improvement"],
                "properties":{"diagnosis":{"type":"array","items":{"type":"string"}},"improvement":{"type":"array","items":{"type":"string"}}}}""")),
            null
        )
        val messages = assets.open("ai-model-tests/$file.json").bufferedReader().use { reader ->
            jsonObject(reader.readText())?.array("messages")
        } ?: throw AiCoachFailure(AiCoachError.InputRejected)
        val system = checkNotNull(messages[0].asJsonObject.text("content"))
        val user = checkNotNull(messages[1].asJsonObject.text("content"))
        val schema = assets.open("ai-plan/response.json").bufferedReader().use {
            checkNotNull(jsonObject(it.readText())?.obj("json_schema")?.obj("schema"))
        }
        val id = checkNotNull(jsonObject(user)?.text("requestId"))
        return AiModelSample(system.replace(SCHEMA_MARKER + schema, ""), user, schema, id)
    }

    fun validate(content: String?, sample: AiModelSample) {
        if (content.isNullOrBlank()) throw AiCoachFailure(AiCoachError.AnswerEmpty)
        if (sample.requestId == null) {
            if (AiCoachResponsePolicy.parse(content) !is AiCoachAssessment.Sections) {
                throw AiCoachFailure(AiCoachError.AnswerInvalid)
            }
        } else {
            AiPlanWire.answer(content, sample.requestId)
        }
    }

    private companion object {
        const val SCHEMA_MARKER = "\nReturn one JSON object conforming to this schema: "
    }
}

internal data class AiModelSample(val system: String, val user: String, val schema: JsonObject, val requestId: String?)

internal data class AiModelTestReceipt(
    val fixture: AiModelFixture, val elapsedMillis: Long, val inputTokens: Int?, val outputTokens: Int?, val reasoningTokens: Int?
)

internal data class AiModelTestResult(
    val selection: AiModelSelection, val fixture: AiModelFixture,
    val receipt: AiModelTestReceipt?, val failure: AiCoachFailure?,
    val events: List<AiCoachEvaluationEvent>, val upstreamError: String?
)

/** These fields may contain remote text. Present only the stripped synthetic HTTP error, in memory. */
internal fun syntheticErrorDetail(raw: AiCoachHttpError, key: String): String? {
    val error = raw.body?.let(::jsonObject)?.obj("error") ?: return null
    val metadata = error.obj("metadata")
    val origin = raw.headers.entries.firstOrNull { it.key.equals("X-OpenRouter-Error-Origin", true) }?.value
    val upstream = metadata?.text("raw")?.let(::jsonObject)
    val providerError = upstream?.obj("error") ?: upstream
    val fields = listOfNotNull(
        origin, error.text("message"), metadata?.text("limit_source"), metadata?.text("provider_name"),
        providerError?.text("type"), providerError?.text("code"), providerError?.text("status"), providerError?.text("message")
    ).filter { it.isNotBlank() }
    return fields.joinToString(" · ").replace(key, "[redacted]").let { credentials.replace(it, "[redacted]") }
        .take(1000).takeIf { it.isNotBlank() }
}

private val credentials = Regex(
    "(?i)https?://[^\\s]+|(?:sk-[a-z0-9_-]{12,}|bearer\\s+[a-z0-9_.-]+)|[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}" +
        "|(?:user|org|acct|key)[-_][a-z0-9_-]{6,}|(?<![a-z0-9])[a-f0-9]{24,}(?![a-z0-9])"
)
