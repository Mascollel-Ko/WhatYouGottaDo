package com.training.trackplanner.analysis.coach

import androidx.lifecycle.Lifecycle
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

internal enum class ChatGptLoginStep { Browser, Return, Token, SigningKeys, Verify, Save }

internal data class ChatGptProfile(val slot: String, val label: String, val signedIn: Boolean, val allowed: Boolean)
internal data class AiServiceChoice(
    val chat: Boolean = false, val accounts: List<ChatGptProfile> = emptyList(),
    val current: ChatGptProfile? = null, val welcome: Boolean = false
)

internal class ChatGptClient(
    private val load: () -> JsonObject,
    private val save: (JsonObject) -> Unit,
    private val http: ChatGptTransport = ChatGptHttp,
    private val now: () -> Long = { Instant.now().epochSecond }
) {
    private companion object {
        val mutation = Mutex()
        val slug = Regex("gpt-[a-z0-9][a-z0-9._-]{0,130}")
    }

    private fun JsonObject.accounts(): JsonObject =
        obj("accounts") ?: JsonObject().also { add("accounts", it) }

    private fun JsonObject.current(): JsonObject? = text("slot")?.let { accounts().obj(it) }
    private fun JsonObject.permitted(): Boolean {
        val scopes = text("scope").orEmpty().split(' ')
        return CHATGPT_DIRECT in scopes && "resource.invoke" in scopes && !text("access_token").isNullOrBlank()
    }

    fun status(): AiServiceChoice {
        val root = load()
        val profiles = root.accounts().entrySet().mapIndexed { i, (slot, node) ->
            val entry = node.asJsonObject
            val email = entry.text("email").orEmpty().filterNot(Char::isISOControl).take(100)
            ChatGptProfile(slot, "#"+(i + 1)+" "+email, entry.has("access_token"), entry.permitted())
        }
        return AiServiceChoice(root.bool("chat") == true, profiles, profiles.find { it.slot == root.text("slot") },
            root.bool("welcome") == true)
    }

    // A local reference only. Access tokens never enter the OpenRouter transport or UI.
    fun activeKey(free: () -> String?): String? {
        val root = load()
        if (root.bool("chat") != true) return free()
        return root.text("slot")?.takeIf { root.current()?.permitted() == true }?.let { CHATGPT_HANDLE + it }
    }

    suspend fun select(chat: Boolean, slot: String? = null) = mutation.withLock {
        val root = load()
        if (slot != null) {
            if (root.accounts().obj(slot) == null) throw AiCoachFailure(AiCoachError.ChatGptLogin)
            root.addProperty("slot", slot)
        }
        root.addProperty("chat", chat)
        save(root)
    }

    suspend fun dismissWelcome() = mutation.withLock {
        val root = load()
        root.addProperty("welcome", false)
        save(root)
    }

    suspend fun login(
        slot: String?, korean: Boolean, lifecycle: StateFlow<Lifecycle.State>,
        step: (ChatGptLoginStep) -> Unit, open: (String) -> Unit
    ) {
        val root = mutation.withLock {
            val existing = load()
            if (!existing.has("host")) {
                existing.addProperty("host", "urn:uuid:" + UUID.randomUUID())
                save(existing)
            }
            existing
        }
        val old = slot?.let { checkNotNull(root.accounts().obj(it)) }
        val grant = AiCoachOAuth.open(korean).use { listener ->
            withContext(Dispatchers.Main.immediate) {
                listener.chatGpt(checkNotNull(root.text("host")), old?.text("client_id"),
                    old != null && !old.permitted(), open)
            }
        }
        completeLogin(slot, grant, lifecycle, step)
    }

    internal suspend fun completeLogin(
        slot: String?, grant: ChatGptGrant, lifecycle: StateFlow<Lifecycle.State>,
        step: (ChatGptLoginStep) -> Unit
    ) {
        // A local callback can arrive while the browser still owns the foreground.
        // Keep the single-use code in memory until this activity is interactive.
        step(ChatGptLoginStep.Return)
        val returned = withTimeoutOrNull(120_000L) {
            lifecycle.first { it == Lifecycle.State.RESUMED || it == Lifecycle.State.DESTROYED }
        }
        if (returned != Lifecycle.State.RESUMED) throw AiCoachFailure(AiCoachError.ChatGptLogin)
        val old = slot?.let { load().accounts().obj(it) }
        if (slot != null && (old == null || old.text("client_id") != grant.clientId))
            throw AiCoachFailure(AiCoachError.ChatGptLogin)
        step(ChatGptLoginStep.Token)
        val response = http.call(ChatGptAuth.TOKEN, form = mapOf(
            "grant_type" to "authorization_code", "client_id" to grant.clientId, "code" to grant.code,
            "code_verifier" to grant.verifier, "redirect_uri" to grant.redirect, "resource" to CHATGPT_RESOURCE
        ))
        val id = response.text("id_token") ?: throw AiCoachFailure(AiCoachError.ChatGptLogin)
        step(ChatGptLoginStep.SigningKeys)
        val keys = http.call(ChatGptAuth.JWKS)
        step(ChatGptLoginStep.Verify)
        val claims = ChatGptAuth.verifiedIdentity(id, keys, grant.clientId,
            grant.nonce, now(), old?.text("sub"))
        val entry = JsonObject().apply {
            addProperty("client_id", grant.clientId)
            addProperty("sub", claims.text("sub"))
            addProperty("email", claims.text("email"))
        }
        updateTokens(entry, response, refreshing = false)
        step(ChatGptLoginStep.Save)
        mutation.withLock {
            val fresh = load()
            val accounts = fresh.accounts()
            val duplicate = accounts.entrySet().firstOrNull { it.value.asJsonObject.text("client_id") == grant.clientId }
            if (duplicate != null && (duplicate.key != slot || duplicate.value.asJsonObject.text("sub") != claims.text("sub")))
                throw AiCoachFailure(AiCoachError.ChatGptLogin)
            val target = slot ?: UUID.randomUUID().toString()
            accounts.add(target, entry)
            fresh.addProperty("slot", target)
            fresh.addProperty("chat", true)
            if (entry.permitted() && !fresh.has("welcome")) fresh.addProperty("welcome", true)
            save(fresh)
        }
    }

    private fun updateTokens(entry: JsonObject, response: JsonObject, refreshing: Boolean) {
        val access = response.text("access_token")?.takeIf { it.isNotBlank() && it.none(Char::isISOControl) }
        val expiry = response.positiveInt("expires_in")
        if (access == null || expiry == null || !response.text("token_type").equals("Bearer", ignoreCase = true))
            throw AiCoachFailure(AiCoachError.ChatGptLogin)
        val scope = response.text("scope") ?: if (refreshing && !response.has("scope")) entry.text("scope") else null
        entry.addProperty("scope", scope.orEmpty())
        entry.addProperty("access_token", access)
        entry.addProperty("expires", now() + expiry)
        entry.remove("refresh_token")
        response.text("refresh_token")?.takeIf { it.isNotBlank() }?.let { entry.addProperty("refresh_token", it) }
    }

    private fun clear(entry: JsonObject) {
        for (name in listOf("access_token", "refresh_token", "id_token", "expires", "scope")) entry.remove(name)
    }

    suspend fun signOut(): Boolean = mutation.withLock {
        val root = load()
        val entry = root.current() ?: return@withLock true
        val refresh = entry.text("refresh_token")
        val client = checkNotNull(entry.text("client_id"))
        clear(entry)
        save(root)
        if (refresh == null) return@withLock true
        for (attempt in 0..1) {
            try {
                http.call(ChatGptAuth.REVOKE, form = mapOf("token" to refresh,
                    "token_type_hint" to "refresh_token", "client_id" to client))
                return@withLock true
            } catch (e: AiCoachFailure) {
                if (attempt == 0 && (e.error == AiCoachError.Network || (e.httpStatus ?: 0) >= 500)) delay(600)
                else break
            }
        }
        false
    }

    private fun selected(root: JsonObject, handle: String): JsonObject {
        if (root.bool("chat") != true || handle != CHATGPT_HANDLE + root.text("slot"))
            throw AiCoachFailure(AiCoachError.ChatGptLogin)
        return root.current()?.takeIf { it.permitted() } ?: throw AiCoachFailure(AiCoachError.ChatGptPermission)
    }

    private suspend fun bearer(handle: String): String = mutation.withLock {
        val root = load()
        val entry = selected(root, handle)
        if (entry.get("expires").asLong <= now() + 45) {
            val refresh = entry.text("refresh_token") ?: throw AiCoachFailure(AiCoachError.ChatGptLogin)
            val response = try {
                http.call(ChatGptAuth.TOKEN, form = mapOf(
                    "grant_type" to "refresh_token", "client_id" to checkNotNull(entry.text("client_id")),
                    "refresh_token" to refresh, "resource" to CHATGPT_RESOURCE))
            } catch (e: AiCoachFailure) {
                if (e.error == AiCoachError.ChatGptLogin) { clear(entry); save(root) }
                throw e
            }
            updateTokens(entry, response, refreshing = true)
            save(root)
            if (!entry.permitted()) throw AiCoachFailure(AiCoachError.ChatGptPermission)
        }
        checkNotNull(entry.text("access_token"))
    }

    suspend fun preflight(handle: String): AiCoachRoute = withContext(Dispatchers.IO) {
        val catalog = http.call(ChatGptHttp.MODELS, bearer = bearer(handle))
        val model = catalog.array("models")?.firstNotNullOfOrNull { node ->
            node.takeIf { it.isJsonObject }?.asJsonObject?.takeIf { row ->
                row.text("visibility") == "list" && row.text("slug")?.matches(slug) == true
            }
        } ?: throw AiCoachFailure(AiCoachError.ChatGptUnavailable)
        val name = "openai/" + checkNotNull(model.text("slug"))
        val context = model.positiveInt("context_window") ?: 128_000
        if (context <= 8192) throw AiCoachFailure(AiCoachError.ChatGptContext)
        AiCoachRoute(name, name, "chatgpt/" + handle.removePrefix(CHATGPT_HANDLE), "ChatGPT",
            contextLimit = context, promptLimit = context - 8192, completionLimit = 8192,
            workoutApproved = true, maximumOutput = minOf(32_768, context / 4))
    }

    suspend fun generate(handle: String, route: AiCoachRoute, chat: JsonObject,
        beforePost: () -> Unit): Pair<JsonObject, String> = withContext(Dispatchers.IO) {
        if (!route.workoutApproved || !route.selection.isChatGpt || !handle.startsWith(CHATGPT_HANDLE) ||
            route.providerTag != "chatgpt/" + handle.removePrefix(CHATGPT_HANDLE))
            throw AiCoachFailure(AiCoachError.ChatGptPermission)
        val name = route.model.removePrefix("openai/")
        if (!name.matches(slug)) throw AiCoachFailure(AiCoachError.ChatGptUnavailable)
        val body = ChatGptHttp.responsesBody(chat, name)
        if (body.toString().toByteArray().size > route.promptLimit) throw AiCoachFailure(AiCoachError.ChatGptContext)
        val token = bearer(handle)
        val answer = http.call(ChatGptHttp.RESPONSES, bearer = token, body = body) {
            if (selected(load(), handle).text("access_token") != token) throw AiCoachFailure(AiCoachError.ChatGptLogin)
            beforePost()
        }
        val actual = answer.text("model")?.takeIf { it.matches(slug) } ?: name
        answer to actual
    }
}
