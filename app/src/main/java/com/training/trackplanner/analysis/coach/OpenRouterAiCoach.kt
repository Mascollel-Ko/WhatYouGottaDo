package com.training.trackplanner.analysis.coach

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal interface AiCoachTransport {
    suspend fun request(
        path: String,
        key: String? = null,
        body: JsonObject? = null,
        beforePost: () -> Unit = {}
    ): JsonObject
}

internal class AiCoachHttpsTransport : AiCoachTransport {
    override suspend fun request(
        path: String,
        key: String?,
        body: JsonObject?,
        beforePost: () -> Unit
    ): JsonObject = suspendCancellableCoroutine { continuation ->
        require(path.matches(Regex("[A-Za-z0-9_./:-]+")) && !path.startsWith("/") && ".." !in path)
        val connection = URL("https://openrouter.ai/api/v1/$path").openConnection() as HttpsURLConnection
        continuation.invokeOnCancellation { connection.disconnect() }
        Dispatchers.IO.asExecutor().execute {
            try {
                if (!continuation.isActive) return@execute
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 12_000
                connection.readTimeout = 90_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Cache-Control", "no-store")
                if (key != null) connection.setRequestProperty("Authorization", "Bearer $key")
                if (body != null) {
                    val bytes = body.toString().toByteArray(Charsets.UTF_8)
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setFixedLengthStreamingMode(bytes.size)
                    if (!continuation.isActive) return@execute
                    beforePost()
                    connection.outputStream.use { it.write(bytes) }
                }
                val status = connection.responseCode
                if (status !in 200..299) throw AiCoachFailure(when (status) {
                    401, 403 -> AiCoachError.Account
                    402, 404, 503 -> AiCoachError.FreeUnavailable
                    429 -> AiCoachError.RateLimit
                    else -> AiCoachError.Network
                })
                val response = connection.inputStream.use { stream ->
                    val result = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        if (result.size() + read > 5_000_000) throw AiCoachFailure(AiCoachError.Response)
                        result.write(buffer, 0, read)
                    }
                    result.toString(Charsets.UTF_8.name())
                }
                val json = jsonObject(response) ?: throw AiCoachFailure(AiCoachError.Response)
                if (continuation.isActive) continuation.resume(json)
            } catch (error: Exception) {
                val publicError = when (error) {
                    is AiCoachFailure -> error
                    is IOException -> AiCoachFailure(AiCoachError.Network)
                    else -> AiCoachFailure(AiCoachError.Storage)
                }
                if (continuation.isActive) continuation.resumeWithException(publicError)
            } finally {
                connection.disconnect()
            }
        }
    }
}

internal data class AiCoachRoute(
    val model: String,
    val revision: String,
    val providerTag: String,
    val providerName: String
)

internal interface AiCoachRemote {
    suspend fun exchange(code: String, verifier: String): String
    suspend fun preflight(key: String): AiCoachRoute
    suspend fun evaluate(
        key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String, korean: Boolean,
        beforePost: () -> Unit
    ): AiCoachReply
}

internal data class AiCoachReply(val insight: String, val model: String, val provider: String)

internal class OpenRouterAiCoach(
    private val transport: AiCoachTransport = AiCoachHttpsTransport(),
    // Add a route only after strict ZDR, shared (non-BYOK) pricing and synthetic coaching are verified.
    // Public catalogue listings alone cannot authorize transmission of user records.
    private val reviewedRoutes: List<AiCoachRoute> = emptyList()
) : AiCoachRemote {

    override suspend fun exchange(code: String, verifier: String): String {
        val response = transport.request("auth/keys", body = JsonObject().apply {
            addProperty("code", code)
            addProperty("code_verifier", verifier)
            addProperty("code_challenge_method", "S256")
        })
        return response.text("key")?.takeIf(::isOpenRouterKey)
            ?: throw AiCoachFailure(AiCoachError.Account)
    }

    override suspend fun preflight(key: String): AiCoachRoute {
        if (reviewedRoutes.isEmpty()) throw AiCoachFailure(AiCoachError.PrivacyUnavailable)
        transport.request("key", key)
        val catalogue = transport.request("models").array("data").objects()
        val zdr = transport.request("endpoints/zdr").array("data").objects()
        var foundPrivateRoute = false
        for (route in reviewedRoutes) {
            if (!route.model.endsWith(":free") || route.model.startsWith("~")) continue
            val model = catalogue.singleOrNull { it.text("id") == route.model }
            if (model?.text("canonical_slug") != route.revision || !free(model.obj("pricing"))) continue
            val approved = zdr.singleOrNull {
                it.text("model_id") == route.model && it.text("tag") == route.providerTag &&
                    it.text("provider_name") == route.providerName && it.bool("safety_retention") == false &&
                    it.text("name")?.endsWith(" | " + route.revision + ":free") == true && free(it.obj("pricing"))
            } ?: continue
            foundPrivateRoute = true
            val endpoints = transport.request("models/" + route.model + "/endpoints")
                .obj("data")?.array("endpoints").objects()
            val matching = endpoints.filter {
                val tag = it.text("tag").orEmpty()
                tag == route.providerTag || tag.startsWith(route.providerTag + "/")
            }
            if (matching.size != 1) continue
            val endpoint = matching.single()
            val fields = setOf("temperature", "max_tokens", "structured_outputs", "response_format")
            if (endpoint.text("tag") == route.providerTag && endpoint.text("name") == approved.text("name") &&
                endpoint.text("model_id") == route.model && endpoint.text("provider_name") == route.providerName &&
                endpoint.get("status")?.number()?.compareTo(java.math.BigDecimal.ZERO) == 0 &&
                (endpoint.get("context_length")?.number()?.toInt() ?: 0) >= 64_000 &&
                free(endpoint.obj("pricing")) &&
                fields.all { field -> endpoint.array("supported_parameters")?.any { it.asString == field } == true }
            ) return route
        }
        throw AiCoachFailure(if (foundPrivateRoute) AiCoachError.FreeUnavailable else AiCoachError.PrivacyUnavailable)
    }

    override suspend fun evaluate(
        key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String, korean: Boolean,
        beforePost: () -> Unit
    ): AiCoachReply {
        check(route in reviewedRoutes)
        val response = transport.request("chat/completions", key, request(route, prompt, input.payload.json), beforePost)
        val model = response.text("model") ?: throw AiCoachFailure(AiCoachError.Response)
        val provider = response.text("provider") ?: throw AiCoachFailure(AiCoachError.Response)
        val usage = response.obj("usage") ?: throw AiCoachFailure(AiCoachError.Response)
        if (response.has("error") || provider != route.providerName ||
            model !in setOf(route.model, route.revision + ":free") ||
            usage.get("cost")?.number()?.signum() != 0 || usage.bool("is_byok") != false
        ) throw AiCoachFailure(AiCoachError.Response)
        val choice = response.array("choices").objects().singleOrNull()
        if (choice?.text("finish_reason") != "stop") throw AiCoachFailure(AiCoachError.Response)
        val content = choice.obj("message")?.text("content") ?: throw AiCoachFailure(AiCoachError.Response)
        return AiCoachReply(AiCoachResponsePolicy.insight(content, input.data, korean), model, provider)
    }

    internal fun request(route: AiCoachRoute, system: String, user: String) = JsonObject().apply {
        addProperty("model", route.model)
        addProperty("stream", false)
        addProperty("temperature", 0.2)
        addProperty("max_tokens", 4096)
        add("provider", JsonObject().apply {
            add("only", JsonArray().apply { add(route.providerTag) })
            addProperty("allow_fallbacks", false)
            addProperty("require_parameters", true)
            addProperty("data_collection", "deny")
            addProperty("zdr", true)
            add("max_price", JsonObject().apply {
                listOf("prompt", "completion", "request", "image").forEach { addProperty(it, 0) }
            })
        })
        add("response_format", JsonParser.parseString(RESPONSE_FORMAT))
        add("messages", JsonArray().apply {
            for ((role, content) in listOf("system" to system, "user" to user)) {
                add(JsonObject().apply {
                    addProperty("role", role)
                    addProperty("content", content)
                })
            }
        })
    }

    private fun free(pricing: JsonObject?): Boolean =
        pricing?.get("prompt")?.number()?.signum() == 0 &&
            pricing.get("completion")?.number()?.signum() == 0 &&
            pricing.entrySet().all { (k, v) -> k == "discount" || v.number()?.signum() == 0 }

    private companion object {
        const val RESPONSE_FORMAT = """{"type":"json_schema","json_schema":{"name":"ai_coach","strict":true,
          "schema":{"type":"object","additionalProperties":false,"required":["insight","evidence"],
          "properties":{"insight":{"type":"string"},"evidence":{"type":"array","items":{"type":"object",
          "additionalProperties":false,"required":["ref","fact"],"properties":{"ref":{"type":"string"},"fact":{"type":"string"}}}}}}}}"""
    }
}

private fun JsonArray?.objects(): List<JsonObject> =
    this?.mapNotNull { it.takeIf { element -> element.isJsonObject }?.asJsonObject }.orEmpty()
