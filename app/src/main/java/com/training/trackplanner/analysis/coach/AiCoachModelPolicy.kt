package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import com.training.trackplanner.BuildConfig
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

internal data class AiCoachRoute(
    val model: String,
    val revision: String,
    val providerTag: String,
    val providerName: String,
    val contextLimit: Int = 262_144,
    val promptLimit: Int = contextLimit - AiCoachModelPolicy.MAX_COMPLETION_TOKENS
)

/** Only reviewed routes are registered here. There is no backup route. */
internal object AiCoachModelPolicy {
    const val MAX_COMPLETION_TOKENS = 4096
    val route = AiCoachRoute("google/gemma-4-31b-it:free", "google/gemma-4-31b-it-20260402",
        "google-ai-studio", "Google AI Studio")
    val requiredParameters = setOf("temperature", "max_tokens", "response_format", "reasoning")

    fun requireInputAllowed(syntheticValidation: Boolean) {
        if (!AiCoachPrivacyPolicy.PERSONAL_DATA_ALLOWED && !(BuildConfig.DEBUG && syntheticValidation)) {
            throw AiCoachFailure(AiCoachError.ProviderPrivacyPending)
        }
    }

    fun requireActive(metadata: JsonObject, now: Instant) {
        for (field in listOf("expiration_date", "deprecation_date")) {
            val value = metadata.get(field)?.takeUnless { it.isJsonNull } ?: continue
            val date = value.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            val endsAt = date?.let {
                runCatching { Instant.parse(it) }.getOrNull()
                    ?: runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant() }.getOrNull()
            } ?: throw AiCoachFailure(AiCoachError.FreeUnavailable)
            if (now >= endsAt) throw AiCoachFailure(AiCoachError.ModelRetired)
        }
    }

    fun isFree(pricing: JsonObject?): Boolean =
        pricing?.get("prompt")?.number()?.signum() == 0 &&
            pricing.get("completion")?.number()?.signum() == 0 &&
            pricing.entrySet().all { (key, value) -> key == "discount" || value.number()?.signum() == 0 }
}

internal object AiCoachPrivacyPolicy {
    // The exact public free endpoint's personal-data terms still require confirmation.
    const val PERSONAL_DATA_ALLOWED = false
    const val CONSENT_VERSION = "openrouter-google-ai-studio-v1"
    const val OPENROUTER_PRIVACY = "https://openrouter.ai/privacy"
    const val OPENROUTER_SETTINGS = "https://openrouter.ai/settings/privacy"
    const val PROVIDER_POLICY = "https://openrouter.ai/provider/google-ai-studio"
    const val GOOGLE_TERMS = "https://ai.google.dev/gemini-api/terms"
}
