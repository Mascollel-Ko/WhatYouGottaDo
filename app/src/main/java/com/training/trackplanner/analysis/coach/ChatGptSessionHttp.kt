package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** No workout payload, cookies, bearer header, redirects or response logging on the sign-in connection. */
internal object ChatGptSessionHttp {
    internal val client by lazy {
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .build()
    }

    suspend fun call(url: String, form: Map<String, String>?, transport: OkHttpClient = client): JsonObject {
        val publicKeys = url == ChatGptAuth.JWKS
        require(if (publicKeys) form == null else
            (url == ChatGptAuth.TOKEN || url == ChatGptAuth.REVOKE) && !form.isNullOrEmpty())
        val request = Request.Builder().url(url)
            .header("User-Agent", "WhatYouGottaDo/Android")
            .header("Accept", "application/json")
            .header("Cache-Control", "no-store")
        if (form != null) {
            val encoded = FormBody.Builder().apply {
                for ((key, value) in form) add(key, value)
            }.build()
            request.post(object : RequestBody() {
                override fun contentType() = encoded.contentType()
                override fun contentLength() = encoded.contentLength()
                override fun isOneShot() = true
                override fun writeTo(sink: BufferedSink) = encoded.writeTo(sink)
            })
        }
        val built = request.build()
        val revoke = url == ChatGptAuth.REVOKE
        try {
            return execute(transport.newCall(built), revoke)
        } catch (failure: AiCoachFailure) {
            // Only an idempotent public-key read can be repeated after a response failure.
            if (!publicKeys || !retryable(failure)) throw failure
            delay(1000)
            return execute(transport.newCall(built), false)
        }
    }

    private fun retryable(failure: AiCoachFailure): Boolean =
        failure.httpStatus in setOf(408, 502, 503, 504) ||
            (failure.error == AiCoachError.Network && failure.networkCause != AiCoachNetworkCause.Tls)

    private fun network(error: IOException, status: Int? = null) = AiCoachFailure(
        AiCoachError.Network, status, if (error is InterruptedIOException) AiCoachNetworkCause.Timeout
        else oauthNetworkCause(error)
    )

    private suspend fun execute(request: Call, revoke: Boolean): JsonObject = suspendCancellableCoroutine { pending ->
        pending.invokeOnCancellation { request.cancel() }
        request.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (pending.isActive) pending.resumeWithException(network(e))
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val data = response.use {
                        if (!it.isSuccessful) {
                            // A truncated error page must not replace an already received HTTP status.
                            val error = runCatching { body(it) }.getOrNull()
                            val code = error?.obj("error")?.text("code") ?: error?.text("error")
                            throw ChatGptHttp.failure(it.code, code)
                        }
                        if (revoke) JsonObject() else body(it)
                            ?: throw AiCoachFailure(AiCoachError.InvalidResponse, it.code)
                    }
                    if (pending.isActive) pending.resume(data)
                } catch (e: Exception) {
                    val failure = when (e) {
                        is AiCoachFailure -> e
                        is IOException -> network(e, response.code)
                        else -> AiCoachFailure(AiCoachError.InvalidResponse, response.code)
                    }
                    if (pending.isActive) pending.resumeWithException(failure)
                }
            }
        })
    }

    private fun body(response: Response): JsonObject? = response.body?.byteStream()
        ?.bufferedReader(Charsets.UTF_8)?.use { jsonObject(ChatGptHttp.readBounded(it)) }
}
