package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.StringReader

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
                    assertEquals("schema", data.text("instructions"))
                    assertEquals(false, data.bool("store"))
                    assertEquals(true, data.bool("stream"))
                    assertEquals(2, data.array("input")?.size())
                    assertEquals(setOf("model", "input", "instructions", "store", "stream"), data.keySet())
                    assertFalse(data.toString().contains("fixture"))
                    if (switchBeforePost) root.addProperty("slot", "two")
                    beforePost()
                    posted++
                    if (limit) throw ChatGptHttp.failure(429, null)
                    return json("""{"content":"sample reply","model":"gpt-first"}""")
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
