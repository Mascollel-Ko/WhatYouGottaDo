package com.training.trackplanner.analysis.coach

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit

/** The documented HTTP loopback exception. Only the browser on this device can reach this listener. */
internal class AiCoachOAuth private constructor(
    private val listener: ServerSocket,
    private val korean: Boolean,
    private val onStep: (AiCoachAuthStep) -> Unit
) : Closeable {
    private val verifier = randomToken()
    private val state = randomToken()
    private val deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(10)
    private val host = "127.0.0.1:" + listener.localPort
    private val callback = "http://$host$CALLBACK_PATH?$CALLBACK_MARKER=1"

    val authorizationUrl: String = "https://openrouter.ai/auth?callback_url=" + form(callback) +
        "&code_challenge=" + challenge(verifier) + "&code_challenge_method=S256&state=" + form(state) +
        "&key_label=WhatYouGottaDo%20AI%20Coach"

    suspend fun connect(remote: AiCoachRemote, onExchange: () -> Unit = {}): String {
        val code = awaitCode()
        onExchange()
        return remote.exchange(code, verifier)
    }

    suspend fun chatGpt(hostId: String, clientId: String?, reconsent: Boolean, open: (String) -> Unit): ChatGptGrant {
        val nonce = randomToken()
        val redirect = "http://" + host + ChatGptAuth.CALLBACK
        open(ChatGptAuth.authorize(redirect, hostId, state, nonce, verifier, clientId, reconsent))
        var grant: ChatGptGrant? = null
        awaitCode { request ->
            grant = ChatGptAuth.callback(request, state, clientId, verifier, redirect, nonce)
            grant?.code
        }
        return checkNotNull(grant)
    }

    private suspend fun awaitCode(
        parse: (String) -> String? = { request -> acceptedCode(request, state, onStep) }
    ): String = withContext(Dispatchers.IO) {
        while (System.nanoTime() < deadline) {
            currentCoroutineContext().ensureActive()
            val socket = try {
                listener.accept()
            } catch (_: SocketTimeoutException) {
                continue
            }
            val accepted = socket.use {
                it.soTimeout = 1800
                var failure: AiCoachFailure? = null
                val code = try {
                    val input = it.getInputStream().buffered()
                    val request = line(input)
                    var hostValue: String? = null
                    for (i in 1..32) {
                        val header = line(input)
                        if (header.isEmpty()) break
                        if (header.startsWith("Host:", ignoreCase = true)) {
                            if (hostValue != null) {
                                onStep(AiCoachAuthStep.CallbackHostRejected)
                                return@use null
                            }
                            hostValue = header.substringAfter(':').trim()
                        }
                        if (i == 32) {
                            onStep(AiCoachAuthStep.CallbackRequestRejected)
                            return@use null
                        }
                    }
                    if (hostValue == host) {
                        parse(request)
                    } else {
                        onStep(AiCoachAuthStep.CallbackHostRejected)
                        null
                    }
                } catch (e: AiCoachFailure) {
                    failure = e
                    null
                } catch (_: IOException) {
                    null
                }
                try {
                    it.getOutputStream().apply { write(browserPage(code != null, korean)); flush() }
                } catch (_: IOException) {
                    if (code != null) onStep(AiCoachAuthStep.CallbackPageFailed)
                }
                failure?.let { throw it }
                // A validated callback belongs to this session even if the browser drops the response.
                code
            }
            if (accepted != null) {
                close()
                return@withContext accepted
            }
        }
        throw AiCoachFailure(AiCoachError.AuthCallback)
    }

    override fun close() {
        listener.close()
    }

    companion object {
        const val BACK_TO_APP = "com.whatyougottado.app://coach/open"
        private const val CALLBACK_PATH = "/openrouter/callback"
        private const val CALLBACK_MARKER = "wygd"
        private val entropy = SecureRandom()

        fun open(korean: Boolean, onStep: (AiCoachAuthStep) -> Unit = {}): AiCoachOAuth {
            val listener = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
            listener.soTimeout = 750
            return AiCoachOAuth(listener, korean, onStep)
        }

        internal fun challenge(verifier: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.UTF_8))
        )

        internal fun acceptedCode(request: String, state: String, onStep: (AiCoachAuthStep) -> Unit = {}): String? {
            val parts = request.split(' ')
            if (parts.size != 3 || parts[0] != "GET" || parts[2] !in setOf("HTTP/1.0", "HTTP/1.1")) return null
            val target = runCatching { URI(parts[1]) }.getOrNull() ?: return null
            if (target.isAbsolute || target.rawAuthority != null || target.rawFragment != null ||
                target.rawPath != CALLBACK_PATH
            ) return null
            onStep(AiCoachAuthStep.CallbackReceived)
            onStep(AiCoachAuthStep.CallbackHostVerified)
            val claims = mutableMapOf<String, String>()
            for (pair in target.rawQuery.orEmpty().split('&').filter(String::isNotEmpty)) {
                val key = pair.substringBefore('=')
                if (key !in setOf("state", "code", CALLBACK_MARKER) || key in claims || '=' !in pair) {
                    onStep(AiCoachAuthStep.CallbackRequestRejected)
                    return null
                }
                claims[key] = runCatching {
                    URLDecoder.decode(pair.substringAfter('='), Charsets.UTF_8.name())
                }.getOrNull() ?: run {
                    onStep(AiCoachAuthStep.CallbackRequestRejected)
                    return null
                }
            }
            onStep(if (claims[CALLBACK_MARKER] == "1") AiCoachAuthStep.CallbackQueryPreserved
                else AiCoachAuthStep.CallbackQueryMissing)
            val observed = claims["state"] ?: run {
                onStep(AiCoachAuthStep.CallbackStateMissing)
                return null
            }
            if (!MessageDigest.isEqual(state.toByteArray(Charsets.UTF_8), observed.toByteArray(Charsets.UTF_8))) {
                onStep(AiCoachAuthStep.CallbackStateRejected)
                return null
            }
            onStep(AiCoachAuthStep.CallbackStateVerified)
            val code = claims["code"]?.takeIf { it.matches(Regex("[A-Za-z0-9._~-]{8,1024}")) }
            onStep(if (code != null) AiCoachAuthStep.CallbackCodeAccepted else AiCoachAuthStep.CallbackCodeRejected)
            return code
        }

        private fun randomToken(): String = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(ByteArray(32).also(entropy::nextBytes))

        private fun form(text: String) = URLEncoder.encode(text, Charsets.UTF_8.name())

        private fun line(input: InputStream): String {
            val line = StringBuilder()
            repeat(8192) {
                val next = input.read()
                if (next == 10) return line.toString().removeSuffix("\r")
                if (next !in 32..126 && next != 13) throw java.io.IOException()
                line.append(next.toChar())
            }
            throw java.io.IOException()
        }

        private fun browserPage(valid: Boolean, korean: Boolean): ByteArray {
            val message = when {
                valid && korean -> "앱으로 돌아가 연결 결과를 확인하세요."
                valid -> "Return to the app to check your connection."
                korean -> "이 연결 요청을 확인할 수 없습니다."
                else -> "This connection request could not be verified."
            }
            val back = if (korean) "앱으로 돌아가기" else "Return to app"
            val html = "<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width'>" +
                "<title>WhatYouGottaDo</title><p>$message</p><p><a href='$BACK_TO_APP'>$back</a></p>"
            val bytes = html.toByteArray(Charsets.UTF_8)
            val status = if (valid) "200 OK" else "400 Bad Request"
            val headers = "HTTP/1.1 $status\r\nContent-Type: text/html; charset=UTF-8\r\nCache-Control: no-store\r\n" +
                "Referrer-Policy: no-referrer\r\nContent-Security-Policy: default-src 'none'; frame-ancestors 'none'\r\n" +
                "Connection: close\r\nContent-Length: " + bytes.size + "\r\n\r\n"
            return headers.toByteArray(Charsets.UTF_8) + bytes
        }
    }
}
