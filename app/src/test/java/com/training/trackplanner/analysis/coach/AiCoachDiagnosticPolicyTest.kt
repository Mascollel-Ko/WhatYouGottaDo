package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCoachDiagnosticPolicyTest {
    @Test fun comparesCreatorWithoutTreatingOrganisationQuotaAsPersonal() {
        val creator = "user_synthetic"
        val salt = "f".repeat(32)
        val proof = MessageDigest.getInstance("SHA-256").digest("$salt:$creator".toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        val reference = JsonObject().apply {
            addProperty("salt", salt)
            addProperty("creatorProof", proof)
        }
        val account = JsonObject().apply { addProperty("creator_user_id", creator) }
        assertEquals(AccountMatch.Same, compareCreator(reference, account))
        account.addProperty("workspace_id", "workspace_synthetic")
        assertEquals(AccountMatch.Same, compareCreator(reference, account))
        account.addProperty("organization_id", "org_synthetic")
        assertEquals(AccountMatch.Organisation, compareCreator(reference, account))
        account.addProperty("creator_user_id", "user_other")
        assertEquals(AccountMatch.Different, compareCreator(reference, account))
        account.remove("creator_user_id")
        assertEquals(AccountMatch.Unknown, compareCreator(reference, account))
        assertEquals(AccountMatch.Unknown, compareCreator(null, account))
    }

    @Test fun keepsProviderErrorStructureAndRedactsSecretsIncludingNestedJson() {
        val key = "sk-or-v1-" + "a".repeat(32)
        val raw = """{"error":{"code":429,"message":"Provider returned error","metadata":{
            "provider_name":"Google AI Studio","limit_source":"upstream_provider_shared_pool",
            "authorization":"Bearer $key","raw":"{\"status\":\"RESOURCE_EXHAUSTED\",
            \"user_id\":\"user_private\",\"code_verifier\":\"abc-secret\",\"email\":\"user@example.com\"}"}}
        }""".replace("\n", "")
        val scrubbed = checkNotNull(redactedDiagnosticError(raw, key))
        for (secret in listOf(key, "user_private", "abc-secret", "user@example.com")) assertFalse(secret in scrubbed)
        for (diagnostic in listOf("429", "Google AI Studio", "upstream_provider_shared_pool", "RESOURCE_EXHAUSTED")) {
            assertTrue(diagnostic in scrubbed)
        }
        assertNull(redactedDiagnosticError("non-JSON $key", key))
    }
}
