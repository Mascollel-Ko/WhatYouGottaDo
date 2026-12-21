package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightPayload
import com.training.trackplanner.data.AiProgramMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.StringReader
import java.net.URI
import java.net.URLDecoder
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.util.Base64

class ChatGptTest {
    private fun json(data: String) = checkNotNull(jsonObject(data))
    private val account = """{"sub":"test","client_id":"oaiapp_fixture","access_token":"fixture","refresh_token":"rotate","scope":"resource.invoke chatgpt.tokens.use.direct","expires":4000}"""
    private var root = json("""{"chat":true,"slot":"one","accounts":{"one":$account,"two":$account}}""")
    private val input = json("""{"messages":[{"role":"system","content":"schema"},{"role":"user","content":"sample"},{"role":"user","content":"preference"}],"temperature":1,"max_tokens":30,"provider":{"only":["free"]}}""")
    private val handle = CHATGPT_HANDLE + "one"
    private var posted = 0
    private var refreshes = 0
    private var revocations = 0
    private var switchBeforePost = false
    private var limit = false
    private var workoutReply: String? = null
    private var catalog = json("""{"models":[{"visibility":"hide","slug":"gpt-hide"},{"visibility":"list","slug":"gpt-first"},{"visibility":"list","slug":"gpt-second"}]}""")

    private val mock = object : ChatGptTransport {
        override suspend fun call(url: String, bearer: String?, form: Map<String, String>?,
            body: JsonObject?, beforePost: () -> Unit): JsonObject {
            when (url) {
                ChatGptAuth.TOKEN -> {
                    assertNull(bearer)
                    assertEquals("rotate", form?.get("refresh_token"))
                    assertEquals("oaiapp_fixture", form?.get("client_id"))
                    assertEquals(CHATGPT_RESOURCE, form?.get("resource"))
                    refreshes++
                    return json("""{"token_type":"Bearer","access_token":"renewed","refresh_token":"next","expires_in":3600}""")
                }
                ChatGptAuth.REVOKE -> {
                    assertNull(bearer)
                    assertEquals("next", form?.get("token"))
                    revocations++
                    return JsonObject()
                }
                ChatGptHttp.MODELS -> {
                    assertEquals(if (refreshes == 0) "fixture" else "renewed", bearer)
                    assertNull(body)
                    return catalog
                }
                ChatGptHttp.RESPONSES -> {
                    assertEquals("fixture", bearer)
                    val data = checkNotNull(body)
                    assertEquals("gpt-first", data.text("model"))
                    if (workoutReply == null) {
                        assertEquals("schema", data.text("instructions"))
                        assertEquals(2, data.array("input")?.size())
                    } else {
                        val sent = data.array("input")!!.single().asJsonObject.text("content")!!
                        assertTrue(sent.contains("2000-01-05"))
                        assertFalse(sent.contains("2026-"))
                        assertFalse(sent.contains("secret"))
                        assertTrue(data.text("instructions")!!.contains("fictional calendar"))
                    }
                    assertEquals(false, data.bool("store"))
                    assertEquals(true, data.bool("stream"))
                    assertEquals(setOf("model", "input", "instructions", "store", "stream"), data.keySet())
                    assertFalse(data.toString().contains("fixture"))
                    if (switchBeforePost) root.addProperty("slot", "two")
                    beforePost()
                    posted++
                    if (limit) throw ChatGptHttp.failure(429, null)
                    return JsonObject().apply {
                        addProperty("content", workoutReply ?: "sample reply")
                        addProperty("model", "gpt-first")
                    }
                }
                else -> error("Unexpected destination")
            }
        }
    }
    private val client = ChatGptClient({ root.deepCopy() }, { root = it.deepCopy() }, mock, { 100L })
    private val remote = OpenRouterAiCoach(transport = object : AiCoachTransport {
        override suspend fun request(path: String, key: String?, body: JsonObject?,
            onStatus: (Int) -> Unit, beforePost: () -> Unit): JsonObject = error("Unexpected OpenRouter call")
    }, chatGpt = client)

    private fun failure(expected: AiCoachError, error: Throwable?) {
        assertEquals(expected, (error as AiCoachFailure).error)
    }

    @Test fun directModeUsesSelectedAccountAndPreservesServerOrder() = runBlocking<Unit> {
        assertEquals(handle, client.activeKey { error("No free key lookup") })
        assertNull(remote.freeUsage(handle))
        val route = remote.preflight(handle)
        assertTrue(route.selection.isChatGpt)
        assertEquals("openai/gpt-first", route.model)
        var checked = false
        val result = client.generate(handle, route, input) { checked = true }
        assertTrue(checked)
        assertEquals("sample reply", result.first.text("content"))
        assertEquals(1, posted)
        client.select(true, "two")
        val other = remote.preflight(CHATGPT_HANDLE + "two")
        assertNotEquals(AiCoachPrivacyPolicy.consentBinding(route.selection),
            AiCoachPrivacyPolicy.consentBinding(other.selection))
        failure(AiCoachError.ChatGptPermission, runCatching {
            client.generate(CHATGPT_HANDLE + "two", route, input) {}
        }.exceptionOrNull())
        assertEquals(1, posted)
    }

    @Test fun directRequestsShareWorkoutFiltersAndRestorePlanAndDraftDates() = runBlocking<Unit> {
        val route = remote.preflight(handle)
        var checks = 0
        val history = """{"cutoff":"2026-12-16","email":"secret"}"""
        val input = AiCoachVerifiedInput(AiInsightPayload(history, history.length, 1, "fixture"), false)
        workoutReply = """{"diagnosis":["Training on 2000-01-04"],"improvement":["Keep workload steady"]}"""
        val coach = remote.evaluate(handle, route, input, "system", {}) { checks++ }
        assertEquals("ChatGPT", coach.provider)
        assertEquals(listOf("Training on 2026-12-15"), (coach.assessment as AiCoachAssessment.Sections).diagnosis)

        val raw = """{"requestId":"req","asOfLocalDate":"2026-12-16","applyWindow":["2026-12-17","2027-01-13"],
            "history":$history,"catalog":{"rows":[["barbell_back_squat","Squat"]]}}"""
        val candidate = """{"status":"CHANGE","assessment":"Training","proposal":"Move session",
            "commands":[{"batch":"move","type":"MOVE_ITEM","date":"2000-01-06","itemRef":"p1",
            "stableKey":"barbell_back_squat","toDate":"2000-01-08","newStableKey":null,"newOrder":null,"sets":[]}]}"""
        val format = json("""{"json_schema":{"schema":{"type":"object"}}}""")
        workoutReply = json(candidate).apply { addProperty("requestId", "req") }.toString()
        val plan = remote.plan(handle, route, raw, "req", "system", format) { checks++ }
        val first = plan.commands.single()
        assertEquals("barbell_back_squat", first.stableKey)
        assertEquals("2026-12-17", first.date)
        assertEquals("2026-12-19", first.toDate)
        workoutReply = """{"requestId":"req","candidates":[$candidate]}"""
        val drafts = remote.program(handle, route, raw, "req", "system", JsonObject(),
            AiProgramMode.IMPROVE, 32, null, {}, { checks++ }, {})
        assertEquals(first.stableKey, drafts.single().commands.single().stableKey)
        assertEquals(first.toDate, drafts.single().commands.single().toDate)
        assertEquals(3, posted)
        assertEquals(3, checks)
    }

    @Test fun missingPermissionAndUnavailableCatalogNeverFallBack() = runBlocking<Unit> {
        catalog = json("""{"models":[{"slug":"gpt-hidden","visibility":"hide"}]}""")
        failure(AiCoachError.ChatGptUnavailable, runCatching { remote.preflight(handle) }.exceptionOrNull())
        root.obj("accounts")!!.obj("one")!!.addProperty("scope", "openid profile email")
        assertNull(client.activeKey { error("No fallback") })
        assertFalse(client.status().current!!.allowed)
        failure(AiCoachError.ChatGptPermission, runCatching { remote.preflight(handle) }.exceptionOrNull())
        client.select(false)
        assertEquals("free", client.activeKey { "free" })
        failure(AiCoachError.ChatGptLogin, runCatching { remote.preflight(handle) }.exceptionOrNull())
        assertEquals(0, posted)
    }

    @Test fun changedAccountOrWithdrawnConsentStopsTransmission() = runBlocking<Unit> {
        val route = remote.preflight(handle)
        failure(AiCoachError.InputRejected, runCatching {
            client.generate(handle, route, input) { throw AiCoachFailure(AiCoachError.InputRejected) }
        }.exceptionOrNull())
        switchBeforePost = true
        failure(AiCoachError.ChatGptLogin, runCatching {
            client.generate(handle, route, input) { error("Should stop before consent") }
        }.exceptionOrNull())
        assertEquals(0, posted)
    }

    @Test fun usageLimitDoesNotRetryOrChangeService() = runBlocking<Unit> {
        limit = true
        val route = remote.preflight(handle)
        failure(AiCoachError.ChatGptLimit, runCatching { client.generate(handle, route, input) {} }.exceptionOrNull())
        assertEquals(1, posted)
        assertTrue(client.status().chat)
    }

    @Test fun refreshRotatesOnceAndSignOutRevokesOnlySelectedAccount() = runBlocking<Unit> {
        root.obj("accounts")!!.obj("one")!!.addProperty("expires", 115)
        repeat(2) { remote.preflight(handle) }
        assertEquals(1, refreshes)
        assertTrue(client.signOut())
        assertEquals(1, revocations)
        assertNull(client.activeKey { error("No fallback") })
        assertFalse(client.status().current!!.signedIn)
        assertTrue(client.status().accounts.last().allowed)
        assertEquals("oaiapp_fixture", root.obj("accounts")!!.obj("one")!!.text("client_id"))
    }

    @Test fun signInUsesPkceAndKeepsRegistrationSeparateFromReauthorization() {
        val redirect = "http://127.0.0.1:1455/auth/callback"
        val host = "urn:uuid:01234567-89ab-4def-8123-0123456789ab"
        fun params(clientId: String?): Map<String, String> {
            val url = URI(ChatGptAuth.authorize(redirect, host, "state", "nonce", "verifier", clientId, clientId != null))
            assertEquals("https://auth.openai.com/api/accounts/authorize", url.toString().substringBefore('?'))
            return url.rawQuery.split('&').associate {
                it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8")
            }
        }
        val first = params(null)
        val again = params("oaiapp_fixture")
        assertEquals("dynamic_agent_client", first["client_id"])
        assertEquals("WhatYouGottaDo", first["agent_name_hint"])
        assertEquals("oaiapp_fixture", again["client_id"])
        assertNull(again["agent_name_hint"])
        assertEquals("consent", again["prompt"])
        for (p in listOf(first, again)) {
            assertEquals(host, p["ext_agent_host_id"])
            assertEquals(redirect, p["redirect_uri"])
            assertEquals("S256", p["code_challenge_method"])
            assertEquals(AiCoachOAuth.challenge("verifier"), p["code_challenge"])
            assertTrue(CHATGPT_DIRECT in p.getValue("scope").split(' '))
            assertNull(p["code_verifier"])
            assertNull(p["client_secret"])
        }
    }

    @Test fun validatedIdentityMustBelongToTheSelectedClientAndLoginAttempt() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val key = pair.public as RSAPublicKey
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val keys = json("""{"keys":[{"kid":"local","kty":"RSA","alg":"RS256"}]}""")
        keys.array("keys")!!.single().asJsonObject.apply {
            addProperty("n", encoder.encodeToString(key.modulus.toByteArray()))
            addProperty("e", encoder.encodeToString(key.publicExponent.toByteArray()))
        }
        fun encoded(text: String) = encoder.encodeToString(text.toByteArray())
        val header = encoded("""{"alg":"RS256","kid":"local"}""")
        val data = encoded("""{"iss":"https://auth.openai.com","sub":"account","aud":"app","exp":200,"iat":90,"nonce":"bound"}""")
        val signed = "$header.$data"
        val signature = Signature.getInstance("SHA256withRSA").run {
            initSign(pair.private)
            update(signed.toByteArray())
            encoder.encodeToString(sign())
        }
        val token = "$signed.$signature"
        fun check(clientId: String = "app", nonce: String = "bound", now: Long = 100, subject: String? = "account") =
            ChatGptAuth.verifiedIdentity(token, keys, clientId, nonce, now, subject)
        assertEquals("account", check().text("sub"))
        failure(AiCoachError.ChatGptLogin, runCatching { check(clientId = "other") }.exceptionOrNull())
        failure(AiCoachError.ChatGptLogin, runCatching { check(nonce = "other") }.exceptionOrNull())
        failure(AiCoachError.ChatGptLogin, runCatching { check(now = 200) }.exceptionOrNull())
        failure(AiCoachError.ChatGptLogin, runCatching { check(subject = "other") }.exceptionOrNull())
    }

    @Test fun callbackBindsStateAndIssuedRegistration() {
        fun grant(query: String, clientId: String? = null) = ChatGptAuth.callback(
            "GET /auth/callback?$query HTTP/1.1", "bound", clientId, "verifier", "redirect", "nonce")
        val ok = "state=bound&code=abcdefgh&client_id=oaiapp_test"
        assertEquals("oaiapp_test", grant(ok)?.clientId)
        assertNull(grant(ok.replace("bound", "wrong")))
        assertNull(grant("$ok&state=bound"))
        failure(AiCoachError.ChatGptPermission, runCatching { grant("state=bound&error=access_denied") }.exceptionOrNull())
        failure(AiCoachError.ChatGptLogin, runCatching { grant("state=bound&code=abcdefgh") }.exceptionOrNull())
        failure(AiCoachError.ChatGptLogin, runCatching { grant(ok, "oaiapp_other") }.exceptionOrNull())
        assertEquals("oaiapp_test", grant("state=bound&code=abcdefgh", "oaiapp_test")?.clientId)
        failure(AiCoachError.ChatGptLogin, runCatching {
            ChatGptAuth.verifiedIdentity("invalid", JsonObject(), "test", "nonce", 100L, null)
        }.exceptionOrNull())
    }

    @Test fun streamRequiresSuccessEvenWhenTextWasReceived() {
        val delta = """{"type":"response.output_text.delta","delta":"연습"}"""
        fun stream(end: String) = ChatGptHttp.readStream(StringReader("data: $delta\n\ndata: $end\n\n").buffered())
        assertEquals("연습", stream("""{"type":"response.completed","response":{"status":"completed"}}""").text("content"))
        failure(AiCoachError.AnswerIncomplete, runCatching { stream("[DONE]") }.exceptionOrNull())
        failure(AiCoachError.AnswerIncomplete, runCatching { stream("""{"type":"response.incomplete"}""") }.exceptionOrNull())
        failure(AiCoachError.ChatGptLimit, runCatching {
            stream("""{"type":"response.failed","response":{"error":{"code":"subscription_sharing_usage_limit_exceeded"}}}""")
        }.exceptionOrNull())
    }
}
