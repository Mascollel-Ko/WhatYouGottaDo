package com.training.trackplanner.analysis.coach

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.training.trackplanner.data.AiCustomExerciseEvidence
import com.google.gson.JsonParser
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.analysis.insight.AiInsightLevel
import com.training.trackplanner.analysis.insight.AiInsightPayload
import com.training.trackplanner.analysis.insight.AiInsightProjection
import com.training.trackplanner.analysis.insight.AiInsightRequest
import com.training.trackplanner.analysis.insight.AiInsightSnapshot
import com.training.trackplanner.analysis.insight.insightSha256
import java.time.Instant
import java.time.ZoneId

internal enum class AiCoachScope(val savedDomain: AiInsightDomain, val promptName: String) {
    OVERALL(AiInsightDomain.TRAINING, "overall"),
    BADMINTON(AiInsightDomain.BADMINTON, "badminton"),
    STRENGTH(AiInsightDomain.STRENGTH, "strength");

    fun request(now: Instant, zone: ZoneId): AiInsightRequest =
        if (this == OVERALL) AiInsightRequest(domains = setOf(AiInsightDomain.TRAINING), now = now, zone = zone)
        else AiInsightRequest(
            domains = setOf(savedDomain, AiInsightDomain.FATIGUE, AiInsightDomain.TISSUE, AiInsightDomain.PLAN),
            now = now, zone = zone, primaryTrainingDomain = savedDomain
        )
}

internal enum class AiCoachStage {
    Idle, AccountConnectionRequired, ConnectingAccount, CompletingAccount, SavingAccount, ModelSelectionRequired, ConsentRequired, CheckingAvailability,
    CollectingData, RequestingAi, PreparingResult, Completed, Error, Cancelled
}

internal enum class AiCoachError {
    ChatGptLogin, ChatGptPermission, ChatGptLimit, ChatGptUnavailable, ChatGptContext, ChatGptRevoke,
    Account, FreeUnavailable, StrictFreeUnavailable, ModelRetired, ModelContext, ModelSelectionRequired, ModelJsonUnsupported, FreeAccountRequired, PrivacyUnavailable, ProviderPrivacyPending,
    NoRecords, InputRejected, RequestConsiderationRejected, RateLimit, FreeDailyLimit, FreeMinuteLimit, ProviderBusy, ProviderSharedLimit, TokenMinuteLimit,
    Network, ServiceHttp, ServiceError, InvalidResponse, RouteMismatch, BillingUnverified,
    AnswerTruncated, AnswerIncomplete, AnswerEmpty, AnswerInvalid, ResultStorage, Storage,
    AuthBrowser, AuthCallback, AuthReturn, AuthNetwork, AuthRequest, AuthExchange, AuthCodeRejected, AuthExpired,
    AuthPkce, AuthKeyResponse, AuthKeyStorage, AuthKeyReadback
}

internal fun AiCoachError.needsWorkoutModel() =
    this == AiCoachError.ModelSelectionRequired || this == AiCoachError.ProviderPrivacyPending

internal enum class AiCoachAuthStep {
    ListenerReady, BrowserOpened, CallbackReceived, CallbackRequestRejected, CallbackHostRejected,
    CallbackHostVerified, CallbackQueryPreserved, CallbackQueryMissing, CallbackStateMissing,
    CallbackStateRejected, CallbackStateVerified, CallbackCodeRejected, CallbackCodeAccepted,
    CallbackPageFailed, AppReturned, KeyExchangeStarted, KeyResponseAccepted, KeyStorageStarted,
    KeyReadbackVerified, Connected, Failed
}

internal enum class AiCoachNetworkCause { Dns, Connect, Timeout, Tls, Io }

internal data class AiCoachAuthEvent(
    val step: AiCoachAuthStep,
    val error: AiCoachError? = null,
    val httpStatus: Int? = null,
    val networkCause: AiCoachNetworkCause? = null
) {
    fun label(): String = listOfNotNull(
        step.name, error?.name, httpStatus?.let { "HTTP $it" }, networkCause?.name
    ).joinToString(" · ")
}

internal enum class AiCoachEvaluationStep {
    CheckingAvailability, SummaryStarted, SummaryReady, RequestStarted, HttpStatus, ResponseReceived,
    RouteVerified, BillingVerified, ResponseFinished, InsightExtracted, ResultSaved, ResultDisplayed, Failed
}

internal enum class AiCoachFinish { Stop, Length, Filtered, Error, Other, Missing }

internal data class AiCoachEvaluationEvent(
    val step: AiCoachEvaluationStep,
    val bytes: Int? = null,
    val httpStatus: Int? = null,
    val generationId: String? = null,
    val route: AiCoachRoute? = null,
    val finish: AiCoachFinish? = null,
    val error: AiCoachError? = null,
    val networkCause: AiCoachNetworkCause? = null
) {
    fun label(): String = listOfNotNull(
        step.name, bytes?.let { "$it B" }, httpStatus?.let { "HTTP $it" }, generationId,
        route?.providerName, route?.model, finish?.name, error?.name, networkCause?.name
    ).joinToString(" · ")
}

internal sealed interface AiCoachAssessment {
    data class Sections(val diagnosis: List<String>, val improvement: List<String>) : AiCoachAssessment
    data class Paragraph(val text: String) : AiCoachAssessment
}

internal data class AiCoachResult(
    val assessment: AiCoachAssessment,
    val timeMillis: Long,
    val domain: AiInsightDomain,
    val cutoff: String,
    val model: String,
    val provider: String,
    val promptVersion: String,
    val engineVersion: String,
    val fingerprint: String,
    val validation: String,
    val dataRevision: String?
)

internal data class AiCoachFreeUsage(val limit: Int, val used: Int, val remaining: Int)

internal data class AiCoachState(
    val ready: Boolean = false,
    val consentRoute: AiModelSelection? = null,
    val connected: Boolean = false,
    val stage: AiCoachStage = AiCoachStage.Idle,
    val freeUsage: AiCoachFreeUsage? = null,
    val retryAt: Instant? = null,
    val scope: AiCoachScope = AiCoachScope.OVERALL,
    val result: AiCoachResult? = null,
    val stale: Boolean = false,
    val error: AiCoachError? = null,
    val authEvents: List<AiCoachAuthEvent> = emptyList(),
    val evaluationEvents: List<AiCoachEvaluationEvent> = emptyList()
) {
    val authenticating: Boolean get() = stage in setOf(
        AiCoachStage.ConnectingAccount, AiCoachStage.CompletingAccount, AiCoachStage.SavingAccount
    )
    val busy: Boolean get() = authenticating || stage in setOf(
        AiCoachStage.CheckingAvailability,
        AiCoachStage.CollectingData, AiCoachStage.RequestingAi, AiCoachStage.PreparingResult
    )
}

internal class AiCoachFailure(
    val error: AiCoachError,
    val httpStatus: Int? = null,
    val networkCause: AiCoachNetworkCause? = null,
    val retryAt: Instant? = null
) : Exception()
internal data class AiCoachVerifiedInput(
    val payload: AiInsightPayload, val hypertrophyGoal: Boolean, val consideration: AiRequestConsideration? = null,
    val customExerciseMetadata: Map<String, AiCustomExerciseEvidence> = emptyMap()
)

internal fun AiInsightSnapshot.toCoachInput(request: AiInsightRequest): AiCoachVerifiedInput {
    val standard = AiInsightLevel.STANDARD
    val compact = AiInsightLevel.COMPACT
    val focused = request.primaryTrainingDomain != null
    val primary = project(if (focused) standard else compact)
    val projection = if (primary is AiInsightProjection.NeedsMoreRoom) {
        if (focused) project(compact, standard.maxBytes) else project(standard)
    } else primary
    val ready = projection as? AiInsightProjection.Ready ?: throw AiCoachFailure(AiCoachError.InputRejected)
    return AiCoachInputPolicy.inspect(ready.payload).copy(customExerciseMetadata = customExerciseMetadata())
}

internal object AiCoachInputPolicy {
    private val rootKeys = setOf(
        "schemaVersion", "summaryEngineVersion", "metricDefinitionVersion", "cutoff", "level", "scope",
        "privacyPolicy", "context", "periods", "exposure", "metricDictionary", "metricQuality", "weekly",
        "daily", "ofiAtCutoff", "personalBaseline", "evidence", "availability", "strengthEstimates",
        "badminton", "ofi28d", "tissue", "plan", "omissions"
    )
    private val privateKeys = setOf(
        "account", "accountid", "accountuserid", "userid", "username", "firstname", "lastname", "email",
        "apikey", "authorization", "token", "accesstoken", "refreshtoken", "verifier", "location", "latitude",
        "longitude", "note", "notes", "memo", "description", "localobservations", "sleephours",
        "healthconnect", "medicalhistory", "diagnosis", "deviceid", "installid"
    )
    private val credential = Regex("""(?i)sk-or-v1-[a-z0-9_-]{16,}|[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}""")

    fun inspect(payload: AiInsightPayload): AiCoachVerifiedInput {
        val size = payload.json.toByteArray(Charsets.UTF_8).size
        if (size !in 1..48_000 || size != payload.utf8Bytes ||
            insightSha256(payload.json) != payload.payloadFingerprint || credential.containsMatchIn(payload.json)
        ) throw AiCoachFailure(AiCoachError.InputRejected)
        val data = jsonObject(payload.json) ?: throw AiCoachFailure(AiCoachError.InputRejected)
        if (data.keySet().any { it !in rootKeys } ||
            data.text("privacyPolicy") != "EXTERNAL_DEFAULT_V1" ||
            data.text("schemaVersion") != AiInsightSnapshot.SCHEMA_VERSION ||
            data.text("summaryEngineVersion") != AiInsightSnapshot.ENGINE_VERSION ||
            !allowedKeys(data)
        ) throw AiCoachFailure(AiCoachError.InputRejected)
        if (data.obj("context")?.text("firstWorkoutDate") == null) {
            throw AiCoachFailure(AiCoachError.NoRecords)
        }
        return AiCoachVerifiedInput(
            payload, data.obj("context")?.text("declaredPrimaryGoal") == "HYPERTROPHY_PHYSIQUE"
        )
    }

    private fun allowedKeys(element: JsonElement): Boolean = when {
        element.isJsonObject -> element.asJsonObject.entrySet().all { (key, value) ->
            key.lowercase().filter(Char::isLetterOrDigit) !in privateKeys && allowedKeys(value)
        }
        element.isJsonArray -> element.asJsonArray.all(::allowedKeys)
        else -> true
    }
}

internal object AiCoachResponsePolicy {
    fun parse(content: String?): AiCoachAssessment {
        val text = content?.trim().orEmpty()
        if (text.isEmpty()) throw AiCoachFailure(AiCoachError.AnswerEmpty)
        val json = if (text.startsWith("```") && text.endsWith("```")) {
            text.substringAfter('\n').dropLast(3).trim()
        } else text
        return read(jsonObject(json) ?: throw AiCoachFailure(AiCoachError.AnswerInvalid))
    }

    fun read(response: JsonObject): AiCoachAssessment {
        if (response.get("error")?.isJsonNull == false) throw AiCoachFailure(AiCoachError.ServiceError)
        val diagnosis = items(response.get("diagnosis"))
        val improvement = items(response.get("improvement"))
        if (diagnosis.isNotEmpty() || improvement.isNotEmpty()) {
            return AiCoachAssessment.Sections(diagnosis, improvement)
        }

        text(response.get("insight"))?.let { return AiCoachAssessment.Paragraph(it) }
        val fields = listOfNotNull(response.get("diagnosis"), response.get("improvement"), response.get("insight"))
        val empty = fields.isNotEmpty() && fields.all { field ->
            field.isJsonNull || string(field)?.isBlank() == true ||
                (field.isJsonArray && field.asJsonArray.all { it.isJsonNull || string(it)?.isBlank() == true })
        }
        throw AiCoachFailure(if (empty) AiCoachError.AnswerEmpty else AiCoachError.AnswerInvalid)
    }

    private fun items(value: JsonElement?): List<String> =
        if (value?.isJsonArray == true) value.asJsonArray.mapNotNull(::text) else listOfNotNull(text(value))

    private fun text(value: JsonElement?): String? = string(value)?.trim()?.takeIf(String::isNotEmpty)

    private fun string(value: JsonElement?): String? =
        value?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
}

internal fun jsonObject(text: String): JsonObject? = runCatching {
    JsonParser.parseString(text).takeIf(JsonElement::isJsonObject)?.asJsonObject
}.getOrNull()

internal fun JsonObject.obj(key: String) = get(key)?.takeIf(JsonElement::isJsonObject)?.asJsonObject
internal fun JsonObject.array(key: String) = get(key)?.takeIf(JsonElement::isJsonArray)?.asJsonArray
internal fun JsonObject.text(key: String) = get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
internal fun JsonObject.bool(key: String) = get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
internal fun JsonElement.number() = if (isJsonPrimitive && (asJsonPrimitive.isNumber || asJsonPrimitive.isString))
    asString.toBigDecimalOrNull() else null
