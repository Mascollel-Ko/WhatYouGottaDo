package com.training.trackplanner.analysis.coach

import androidx.lifecycle.Lifecycle
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.util.Base64
import javax.net.ssl.SSLHandshakeException

class ChatGptSignInTest {
    private val server = MockWebServer()
    private var started = false
    private val grant = ChatGptGrant("oaiapp_test", "local+code", "verifier", "http://127.0.0.1:51234/auth/callback", "bound")
    private val lifecycle = MutableStateFlow(Lifecycle.State.CREATED)
    private val states = mutableListOf<ChatGptLoginStep>()
    private var saved = JsonObject()
    private val local by lazy {
        val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost")
            .addSubjectAlternativeName("127.0.0.1").build()
        val identity = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        server.useHttps(identity.sslSocketFactory(), false)
        server.start()
        started = true
        val trust = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
        ChatGptSessionHttp.client.newBuilder()
            .sslSocketFactory(trust.sslSocketFactory(), trust.trustManager)
            .addInterceptor { chain ->
                val request = chain.request()
                check(request.url.host == "auth.openai.com")
                chain.proceed(request.newBuilder().url(server.url(request.url.encodedPath)).build())
            }.build()
    }
    private val client = ChatGptClient({ saved.deepCopy() }, { saved = it.deepCopy() },
        object : ChatGptTransport {
            override suspend fun call(url: String, bearer: String?, form: Map<String, String>?,
                body: JsonObject?, beforePost: () -> Unit): JsonObject {
                assertNull(bearer)
                assertNull(body)
                return ChatGptSessionHttp.call(url, form, local)
            }
        }, { 100L })

    @After fun stop() {
        if (started) server.shutdown()
    }

    private suspend fun finish() = client.completeLogin(null, grant, lifecycle) { states.add(it) }

    private fun signedReply(): Pair<String, String> {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val key = pair.public as RSAPublicKey
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val n = encoder.encodeToString(key.modulus.toByteArray())
        val e = encoder.encodeToString(key.publicExponent.toByteArray())
        val jwks = """{"keys":[{"kid":"local","kty":"RSA","alg":"RS256","n":"$n","e":"$e"}]}"""
        fun encode(text: String) = encoder.encodeToString(text.toByteArray())
        val header = encode("""{"alg":"RS256","kid":"local"}""")
        val claims = encode("""{"iss":"https://auth.openai.com","sub":"p","aud":"oaiapp_test","exp":200,"iat":90,"nonce":"bound"}""")
        val data = "$header.$claims"
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(pair.private)
            update(data.toByteArray())
            encoder.encodeToString(sign())
        }
        val tokens = """{"token_type":"Bearer","access_token":"test-only","refresh_token":"rotate","expires_in":800,
            "scope":"resource.invoke chatgpt.tokens.use.direct","id_token":"$data.$signature"}"""
        return tokens to jwks
    }

    @Test fun browserCallbackWaitsForForegroundAndOnlyPublicKeysAreRetried() = runBlocking<Unit> {
        val (tokens, keys) = signedReply()
        server.enqueue(MockResponse().setBody(tokens))
        server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "1"))
        server.enqueue(MockResponse().setBody(keys))
        val job = async(start = CoroutineStart.UNDISPATCHED) { finish() }
        assertEquals(listOf(ChatGptLoginStep.Return), states)
        assertEquals(0, server.requestCount)
        assertEquals(0, saved.size())
        lifecycle.value = Lifecycle.State.RESUMED
        withTimeout(15_000) { job.await() }
        assertEquals(listOf(ChatGptLoginStep.Return, ChatGptLoginStep.Token, ChatGptLoginStep.SigningKeys,
            ChatGptLoginStep.Verify, ChatGptLoginStep.Save), states)
        assertEquals(3, server.requestCount)
        val exchange = server.takeRequest()
        assertEquals("POST", exchange.method)
        assertEquals("/api/accounts/oauth/token", exchange.path)
        assertEquals("application/x-www-form-urlencoded", exchange.getHeader("Content-Type"))
        val form = exchange.body.readUtf8()
        assertTrue(form.contains("code=local%2Bcode"))
        assertTrue(form.contains("code_verifier=verifier"))
        assertTrue(form.contains("client_id=oaiapp_test"))
        repeat(2) {
            val read = server.takeRequest()
            assertEquals("GET", read.method)
            assertEquals("/.well-known/jwks.json", read.path)
            assertNull(read.getHeader("Authorization"))
            assertEquals(0L, read.bodySize)
        }
        assertTrue(client.status().current!!.allowed)
        assertFalse(saved.toString().contains("local+code"))
    }

    @Test fun cancellationAndDestructionWhileAwayDoNotRedeemTheCode() = runBlocking<Unit> {
        val waiting = async(start = CoroutineStart.UNDISPATCHED) { finish() }
        waiting.cancelAndJoin()
        lifecycle.value = Lifecycle.State.DESTROYED
        val failure = runCatching { finish() }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.ChatGptLogin, failure.error)
        assertEquals(0, server.requestCount)
        assertEquals(0, saved.size())
    }

    @Test fun httpStatusSurvivesAnHtmlErrorAndGrantIsNeverForwardedOrReplayed() = runBlocking<Unit> {
        lifecycle.value = Lifecycle.State.RESUMED
        for (status in listOf(400, 403, 307, 503)) {
            server.enqueue(MockResponse().setResponseCode(status).setHeader("Location", "/wrong")
                .setHeader("Retry-After", "0").setBody("<html>private-server-message</html>"))
            val error = withTimeout(10_000) { runCatching { finish() }.exceptionOrNull() } as AiCoachFailure
            assertEquals(status, error.httpStatus)
            assertNotEquals(AiCoachError.Network, error.error)
            assertFalse(error.toString().contains("private-server-message"))
            assertEquals(ChatGptLoginStep.Token, states.last())
        }
        assertEquals(4, server.requestCount)
        assertEquals(0, saved.size())
    }

    @Test fun transientConnectionFailuresAndTlsHaveSeparateDiagnostics() = runBlocking<Unit> {
        for ((error, expected) in listOf(
            UnknownHostException("private") to AiCoachNetworkCause.Dns,
            SSLHandshakeException("private") to AiCoachNetworkCause.Tls,
            SocketTimeoutException("private") to AiCoachNetworkCause.Timeout
        )) {
            var calls = 0
            val broken = ChatGptSessionHttp.client.newBuilder().addInterceptor { calls++; throw error }.build()
            val failure = runCatching {
                ChatGptSessionHttp.call(ChatGptAuth.JWKS, null, broken)
            }.exceptionOrNull() as AiCoachFailure
            assertEquals(expected, failure.networkCause)
            assertEquals(if (expected == AiCoachNetworkCause.Tls) 1 else 2, calls)
            assertFalse(failure.toString().contains("private"))
        }
    }
}
