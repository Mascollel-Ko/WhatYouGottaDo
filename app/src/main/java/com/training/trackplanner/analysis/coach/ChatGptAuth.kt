package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import java.math.BigInteger
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.util.Base64

internal const val CHATGPT_ISSUER = "https://auth.openai.com"
internal const val CHATGPT_RESOURCE = "https://api.openai.com/v1"
internal const val CHATGPT_USAGE = "https://chatgpt.com/settings/usage"
internal const val CHATGPT_DIRECT = "chatgpt.tokens.use.direct"
internal const val CHATGPT_HANDLE = "chatgpt-local:"
internal val AiModelSelection.isChatGpt: Boolean
    get() = providerName == "ChatGPT" && providerTag.startsWith("chatgpt/") && model.startsWith("openai/")

internal fun chatForm(fields: Map<String, String>) = fields.entries.joinToString("&") {
    it.key + "=" + URLEncoder.encode(it.value, "UTF-8")
}

internal class ChatGptGrant(val clientId: String, val code: String, val verifier: String, val redirect: String, val nonce: String)

internal object ChatGptAuth {
    private const val DYNAMIC = "dynamic_agent_client"
    const val CALLBACK = "/auth/callback"
    const val TOKEN = CHATGPT_ISSUER + "/api/accounts/oauth/token"
    const val REVOKE = CHATGPT_ISSUER + "/api/accounts/oauth/revoke"
    const val JWKS = CHATGPT_ISSUER + "/.well-known/jwks.json"

    fun authorize(redirect: String, host: String, state: String, nonce: String,
        verifier: String, clientId: String?, reconsent: Boolean): String {
        val fields = linkedMapOf(
            "client_id" to (clientId ?: DYNAMIC), "ext_agent_host_id" to host,
            "response_type" to "code", "redirect_uri" to redirect,
            "scope" to "openid profile email offline_access resource.invoke $CHATGPT_DIRECT",
            "resource" to CHATGPT_RESOURCE, "state" to state, "nonce" to nonce,
            "code_challenge_method" to "S256", "code_challenge" to AiCoachOAuth.challenge(verifier)
        )
        if (clientId == null) fields["agent_name_hint"] = "WhatYouGottaDo"
        if (reconsent) fields["prompt"] = "consent"
        return CHATGPT_ISSUER + "/api/accounts/authorize?" + chatForm(fields)
    }

    fun callback(request: String, state: String, registered: String?, verifier: String,
        redirect: String, nonce: String): ChatGptGrant? {
        val parts = request.split(' ')
        if (parts.size != 3 || parts[0] != "GET" || parts[2] !in setOf("HTTP/1.0", "HTTP/1.1")) return null
        val uri = runCatching { URI(parts[1]) }.getOrNull() ?: return null
        if (uri.isAbsolute || uri.rawAuthority != null || uri.rawFragment != null || uri.rawPath != CALLBACK) return null
        val query = mutableMapOf<String, String>()
        for (part in uri.rawQuery.orEmpty().split('&')) {
            val key = part.substringBefore('=')
            if ('=' !in part || key in query || !key.matches(Regex("[a-z_]+"))) return null
            query[key] = runCatching { URLDecoder.decode(part.substringAfter('='), "UTF-8") }.getOrNull() ?: return null
        }
        val observed = query["state"] ?: return null
        if (!MessageDigest.isEqual(observed.toByteArray(), state.toByteArray())) return null
        if ("error" in query) throw AiCoachFailure(AiCoachError.ChatGptPermission)
        val issued = query["client_id"] ?: registered ?: throw AiCoachFailure(AiCoachError.ChatGptLogin)
        if (issued == DYNAMIC || !issued.matches(Regex("[A-Za-z0-9._~-]{4,256}")) ||
            (registered != null && registered != issued)) throw AiCoachFailure(AiCoachError.ChatGptLogin)
        val code = query["code"]?.takeIf { it.length in 8..4096 && it.none(Char::isISOControl) }
            ?: throw AiCoachFailure(AiCoachError.ChatGptLogin)
        return ChatGptGrant(issued, code, verifier, redirect, nonce)
    }

    // Trust only the issuer's fixed HTTPS JWKS, never a key URL in the token.
    fun verifiedIdentity(token: String, keys: JsonObject, clientId: String,
        nonce: String, now: Long, expectedSubject: String?): JsonObject {
        try {
            val parts = token.split('.')
            require(parts.size == 3)
            val decoder = Base64.getUrlDecoder()
            fun decoded(index: Int) = checkNotNull(jsonObject(String(decoder.decode(parts[index]), Charsets.UTF_8)))
            val header = decoded(0)
            require(header.text("alg") == "RS256" && !header.has("crit"))
            val keyId = checkNotNull(header.text("kid"))
            val key = checkNotNull(keys.array("keys")).map { it.asJsonObject }.single {
                it.text("kid") == keyId && it.text("kty") == "RSA" &&
                    (!it.has("use") || it.text("use") == "sig") && (!it.has("alg") || it.text("alg") == "RS256")
            }
            fun integer(name: String) = BigInteger(1, decoder.decode(checkNotNull(key.text(name))))
            val spec = RSAPublicKeySpec(integer("n"), integer("e"))
            require(spec.modulus.bitLength() >= 2048)
            val signature = Signature.getInstance("SHA256withRSA")
            signature.initVerify(KeyFactory.getInstance("RSA").generatePublic(spec))
            signature.update((parts[0] + "." + parts[1]).toByteArray(Charsets.US_ASCII))
            require(signature.verify(decoder.decode(parts[2])))
            val claims = decoded(1)
            val audiences = claims.array("aud")?.map { it.asString } ?: listOfNotNull(claims.text("aud"))
            require(claims.text("iss") == CHATGPT_ISSUER && clientId in audiences)
            if (audiences.size > 1 || claims.has("azp")) require(claims.text("azp") == clientId)
            require(claims.get("exp").asLong > now && claims.get("iat").asLong <= now + 60)
            if (claims.has("nbf")) require(claims.get("nbf").asLong <= now + 60)
            require(claims.text("nonce") == nonce)
            val subject = checkNotNull(claims.text("sub"))
            require(subject.isNotBlank() && (expectedSubject == null || subject == expectedSubject))
            return claims
        } catch (_: Exception) {
            throw AiCoachFailure(AiCoachError.ChatGptLogin)
        }
    }
}
