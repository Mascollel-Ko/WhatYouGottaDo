package com.training.trackplanner.analysis.coach

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.analysis.insight.AiInsightLevel
import com.training.trackplanner.analysis.insight.AiInsightPayload
import com.training.trackplanner.analysis.insight.AiInsightProjection
import com.training.trackplanner.analysis.insight.AiInsightSnapshot
import com.training.trackplanner.analysis.insight.insightSha256

internal enum class AiCoachStage {
    Idle, AccountConnectionRequired, ConnectingAccount, CompletingAccount, SavingAccount, ConsentRequired, CheckingAvailability,
    CollectingData, RequestingAi, Completed, DailyLimitReached, Error, Cancelled
}

internal enum class AiCoachError {
    Account, FreeUnavailable, FreeAccountRequired, PrivacyUnavailable, NoRecords, InputRejected, RateLimit,
    Network, Response, Storage, DailyLimit,
    AuthBrowser, AuthCallback, AuthReturn, AuthNetwork, AuthRequest, AuthExchange, AuthCodeRejected, AuthExpired,
    AuthPkce, AuthKeyResponse, AuthKeyStorage, AuthKeyReadback
}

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

internal data class AiCoachResult(
    val insight: String,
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

internal data class AiCoachState(
    val ready: Boolean = false,
    val connected: Boolean = false,
    val stage: AiCoachStage = AiCoachStage.Idle,
    val remaining: Int = 2,
    val domain: AiInsightDomain = AiInsightDomain.TRAINING,
    val result: AiCoachResult? = null,
    val stale: Boolean = false,
    val error: AiCoachError? = null,
    val authEvents: List<AiCoachAuthEvent> = emptyList()
) {
    val authenticating: Boolean get() = stage in setOf(
        AiCoachStage.ConnectingAccount, AiCoachStage.CompletingAccount, AiCoachStage.SavingAccount
    )
    val busy: Boolean get() = authenticating || stage in setOf(
        AiCoachStage.CheckingAvailability,
        AiCoachStage.CollectingData, AiCoachStage.RequestingAi
    )
}

internal class AiCoachFailure(
    val error: AiCoachError,
    val httpStatus: Int? = null,
    val networkCause: AiCoachNetworkCause? = null
) : Exception()
internal data class AiCoachVerifiedInput(val payload: AiInsightPayload, val data: JsonObject)

internal fun AiInsightSnapshot.toCoachInput(): AiCoachVerifiedInput {
    val compact = project(AiInsightLevel.COMPACT)
    val projection = if (compact is AiInsightProjection.NeedsMoreRoom) project(AiInsightLevel.STANDARD) else compact
    val ready = projection as? AiInsightProjection.Ready ?: throw AiCoachFailure(AiCoachError.InputRejected)
    return AiCoachInputPolicy.inspect(ready.payload)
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
        return AiCoachVerifiedInput(payload, data)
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
    private val numeric = Regex("""(?<![\d.])[+\-−]?\d+(?:,\d{3})*(?:\.\d+)?(?![\d.])""")
    private val setPointer = Regex("(/evidence/exercises/[0-9]+/sessions/[0-9]+)/sets/[0-9]+")
    private val up = Regex("증가|상승|늘었|increas|rose|higher", RegexOption.IGNORE_CASE)
    private val down = Regex("감소|하락|줄었|decreas|fell|lower", RegexOption.IGNORE_CASE)

    fun insight(content: String, input: JsonObject, korean: Boolean): String {
        val response = jsonObject(content) ?: throw AiCoachFailure(AiCoachError.Response)
        val message = response.text("insight")?.trim().orEmpty()
        val allowedLength = if (korean) 200..400 else 200..900
        val evidence = response.array("evidence")
        if (message.length !in allowedLength || message.any { it == '\r' || it == '\n' } ||
            response.keySet() != setOf("insight", "evidence") || evidence == null ||
            evidence.size() !in 1..3 || evidence.any { !factChecked(it, input) }
        ) throw AiCoachFailure(AiCoachError.Response)
        return message
    }

    private fun factChecked(row: JsonElement, input: JsonObject): Boolean {
        if (!row.isJsonObject) return false
        val evidence = row.asJsonObject
        if (evidence.keySet() != setOf("ref", "fact")) return false
        val ref = evidence.text("ref") ?: return false
        val fact = evidence.text("fact") ?: return false
        val value = resolve(input, ref) ?: return false
        if (fact.isBlank() || fact.length > 340 || value.isJsonNull) return false
        // Verify literal evidence numbers only. A proposed future weight in insight is not an observed fact.
        val observed = numbers(value).toMutableSet()
        setPointer.matchEntire(ref)?.groupValues?.get(1)?.let { parent ->
            resolve(input, parent)?.takeIf(JsonElement::isJsonObject)?.asJsonObject?.let { session ->
                for (key in listOf("date", "setCount")) session.get(key)?.let { observed.addAll(numbers(it)) }
            }
        }
        if (numbers(fact).any { it !in observed }) return false
        if ("/comparison/" in ref && value.isJsonArray) {
            val delta = value.asJsonArray.firstOrNull()?.number()?.signum()
            if (delta != null && ((delta <= 0 && up.containsMatchIn(fact)) ||
                    (delta >= 0 && down.containsMatchIn(fact)))
            ) return false
        }
        return true
    }

    internal fun resolve(input: JsonObject, pointer: String): JsonElement? {
        if (!pointer.startsWith("/") || pointer.length > 160) return null
        val path = pointer.drop(1).split("/")
        if (path.size !in 2..15 || path.first() !in setOf(
                "context", "periods", "evidence", "weekly", "daily", "exposure", "strengthEstimates",
                "badminton", "ofiAtCutoff", "ofi28d", "tissue", "plan", "personalBaseline", "availability"
            )
        ) return null
        var value: JsonElement = input
        for (segment in path) {
            if (Regex("~(?![01])").containsMatchIn(segment)) return null
            val key = segment.replace("~1", "/").replace("~0", "~")
            value = when {
                value.isJsonObject -> value.asJsonObject.get(key)
                value.isJsonArray && key.matches(Regex("0|[1-9][0-9]*")) ->
                    key.toIntOrNull()?.takeIf { it < value.asJsonArray.size() }?.let { value.asJsonArray[it] }
                else -> null
            } ?: return null
        }
        // Prefer an actual metric, row or set rather than an entire high-level evidence container.
        return value.takeIf { it.toString().length <= 3200 }
    }

    private fun numbers(text: String) = numeric.findAll(text).mapNotNull { match ->
        match.value.replace(",", "").replace('−', '-').toBigDecimalOrNull()?.stripTrailingZeros()
    }.toSet()

    private fun numbers(value: JsonElement): Set<java.math.BigDecimal> = when {
        value.isJsonArray -> value.asJsonArray.flatMap(::numbers).toSet()
        value.isJsonObject -> value.asJsonObject.entrySet().flatMap { numbers(it.value) }.toSet()
        value.isJsonPrimitive && value.asJsonPrimitive.isString -> numbers(value.asString)
        else -> value.number()?.stripTrailingZeros()?.let(::setOf).orEmpty()
    }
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
