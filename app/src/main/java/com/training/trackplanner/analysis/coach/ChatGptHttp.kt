package com.training.trackplanner.analysis.coach

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.BufferedReader
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal interface ChatGptTransport {
    suspend fun call(url: String, bearer: String? = null, form: Map<String, String>? = null,
        body: JsonObject? = null, beforePost: () -> Unit = {}): JsonObject
}

internal object ChatGptHttp : ChatGptTransport {
    const val MODELS = CHATGPT_RESOURCE + "/models"
    const val RESPONSES = CHATGPT_RESOURCE + "/responses"

    override suspend fun call(url: String, bearer: String?, form: Map<String, String>?,
        body: JsonObject?, beforePost: () -> Unit): JsonObject {
        if (url == ChatGptAuth.TOKEN || url == ChatGptAuth.JWKS || url == ChatGptAuth.REVOKE) {
            require(bearer == null && body == null)
            return ChatGptSessionHttp.call(url, form)
        }
        require(form == null && bearer != null)
        return inference(url, bearer, body, beforePost)
    }

    private suspend fun inference(url: String, bearer: String, body: JsonObject?,
        beforePost: () -> Unit): JsonObject = suspendCancellableCoroutine { continuation ->
        require((url == MODELS && body == null) || (url == RESPONSES && body != null))
        val connection = URL(url).openConnection() as HttpsURLConnection
        continuation.invokeOnCancellation { connection.disconnect() }
        Dispatchers.IO.asExecutor().execute {
            try {
                if (!continuation.isActive) return@execute
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 15_000
                connection.readTimeout = if (body == null) 25_000 else 120_000
                connection.setRequestProperty("Accept", if (body == null) "application/json" else "text/event-stream")
                connection.setRequestProperty("Cache-Control", "no-store")
                connection.setRequestProperty("Authorization", "Bearer $bearer")
                val payload = body?.toString()
                if (payload != null) {
                    val bytes = payload.toByteArray(Charsets.UTF_8)
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setFixedLengthStreamingMode(bytes.size)
                    connection.connect()
                    if (!continuation.isActive) return@execute
                    beforePost()
                    if (!continuation.isActive) return@execute
                    connection.outputStream.use { it.write(bytes) }
                }
                val status = connection.responseCode
                if (status !in 200..299) {
                    val error = runCatching {
                        connection.errorStream?.bufferedReader()?.use { jsonObject(readBounded(it)) }
                    }.getOrNull()
                    throw failure(status, error?.obj("error")?.text("code") ?: error?.text("error"))
                }
                val result = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    if (body != null) readStream(reader) else jsonObject(readBounded(reader))
                        ?: throw AiCoachFailure(AiCoachError.InvalidResponse)
                }
                if (continuation.isActive) continuation.resume(result)
            } catch (e: Exception) {
                val failure = when (e) {
                    is AiCoachFailure -> e
                    is IOException -> AiCoachFailure(AiCoachError.Network, networkCause = oauthNetworkCause(e))
                    else -> AiCoachFailure(AiCoachError.InvalidResponse)
                }
                if (continuation.isActive) continuation.resumeWithException(failure)
            } finally {
                connection.disconnect()
            }
        }
    }

    internal fun failure(status: Int?, code: String?): AiCoachFailure = AiCoachFailure(when {
        code == "subscription_sharing_usage_limit_exceeded" || status == 429 -> AiCoachError.ChatGptLimit
        code == "subscription_sharing_usage_unavailable" || status == 503 -> AiCoachError.ChatGptUnavailable
        code in setOf("invalid_grant", "invalid_refresh_token", "token_expired", "refresh_token_expired",
            "refresh_token_invalidated", "refresh_token_reused", "subscription_sharing_invalid_user") ||
            status == 401 -> AiCoachError.ChatGptLogin
        code == "subscription_sharing_user_not_eligible" || status == 403 -> AiCoachError.ChatGptPermission
        code == "context_length_exceeded" -> AiCoachError.ChatGptContext
        else -> AiCoachError.ChatGptUnavailable
    }, httpStatus = status)

    internal fun readBounded(input: BufferedReader): String {
        val text = StringBuilder()
        val buffer = CharArray(4096)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) return text.toString()
            if (text.length + n > 2_000_000) throw AiCoachFailure(AiCoachError.InvalidResponse)
            text.append(buffer, 0, n)
        }
    }

    internal fun responsesBody(chat: JsonObject, slug: String): JsonObject {
        val messages = chat.array("messages")?.map { it.asJsonObject }.orEmpty()
        if (messages.size !in 2..3 || messages.first().text("role") != "system" ||
            messages.drop(1).any { it.text("role") != "user" }) throw AiCoachFailure(AiCoachError.InputRejected)
        return JsonObject().apply {
            addProperty("model", slug)
            addProperty("store", false)
            addProperty("stream", true)
            addProperty("instructions", checkNotNull(messages.first().text("content")))
            add("input", JsonArray().apply {
                for (message in messages.drop(1)) add(JsonObject().apply {
                    addProperty("role", "user")
                    addProperty("content", checkNotNull(message.text("content")))
                })
            })
        }
    }

    // Only a completed SSE stream is eligible for the existing workout parsers.
    internal fun readStream(input: BufferedReader): JsonObject {
        val text = StringBuilder()
        val data = StringBuilder()
        var received = 0L
        while (true) {
            val line = input.readLine()
            received += (line?.length ?: 0) + 1L
            if (received > 12_000_000) throw AiCoachFailure(AiCoachError.InvalidResponse)
            if (!line.isNullOrEmpty()) {
                if (line.startsWith("data:")) data.append(line.substring(5).trimStart()).append('\n')
                continue
            }
            if (data.isEmpty()) {
                if (line == null) break
                continue
            }
            val raw = data.toString().trim()
            data.clear()
            if (raw == "[DONE]") break
            val event = jsonObject(raw) ?: throw AiCoachFailure(AiCoachError.InvalidResponse)
            val response = event.obj("response")
            when (event.text("type")) {
                "response.output_text.delta" -> {
                    text.append(event.text("delta") ?: throw AiCoachFailure(AiCoachError.InvalidResponse))
                    if (text.length > 1_000_000) throw AiCoachFailure(AiCoachError.AnswerTruncated)
                }
                "response.failed", "error" -> throw failure(null, response?.obj("error")?.text("code")
                    ?: event.obj("error")?.text("code") ?: event.text("code"))
                "response.incomplete" -> throw AiCoachFailure(AiCoachError.AnswerIncomplete)
                "response.refusal.delta", "response.refusal.done" -> throw AiCoachFailure(AiCoachError.AnswerInvalid)
                "response.completed" -> {
                    if (response == null || response.text("status") != "completed" ||
                        response.obj("error") != null) throw AiCoachFailure(AiCoachError.AnswerIncomplete)
                    if (text.isBlank()) throw AiCoachFailure(AiCoachError.AnswerEmpty)
                    return JsonObject().apply {
                        addProperty("content", text.toString())
                        addProperty("model", response.text("model"))
                    }
                }
            }
            if (line == null) break
        }
        throw AiCoachFailure(AiCoachError.AnswerIncomplete)
    }
}
