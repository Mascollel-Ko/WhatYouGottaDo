package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

internal data class AiCoachRoute(
    val model: String,
    val revision: String,
    val providerTag: String,
    val providerName: String,
    val contextLimit: Int = 262_144,
    val promptLimit: Int = contextLimit - AiCoachModelPolicy.MAX_COMPLETION_TOKENS,
    val completionLimit: Int = AiCoachModelPolicy.MAX_COMPLETION_TOKENS,
    val strictJson: Boolean = false,
    val temperature: Boolean = true,
    val reasoning: Boolean = true,
    val workoutApproved: Boolean = false,
    val requireZdr: Boolean = false,
    val maximumOutput: Int = completionLimit
) {
    val selection get() = AiModelSelection(model, revision, providerTag, providerName)
}

internal object AiCoachModelPolicy {
    const val MAX_COMPLETION_TOKENS = 4096

    // Only the original debug replay uses this reference route.
    val route = AiCoachRoute("google/gemma-4-31b-it:free", "google/gemma-4-31b-it-20260402",
        "google-ai-studio", "Google AI Studio")
    val requiredParameters = setOf("temperature", "max_tokens", "response_format", "reasoning")

    fun completionBudget(selection: AiModelSelection): Int =
        if (selection == AiCoachPrivacyPolicy.liquidRoute || selection == AiCoachPrivacyPolicy.decartRoute) 8192 else MAX_COMPLETION_TOKENS

    fun reasoningBudget(selection: AiModelSelection): Int? =
        if (selection.revision == "nvidia/nemotron-3.5-super-vl-20261015" && selection.providerTag == "nvidia") 1024
        else null

    private fun expiryDates(metadata: JsonObject): List<Instant> =
        listOf("expiration_date", "deprecation_date").mapNotNull { field ->
            val value = metadata.get(field)?.takeUnless { it.isJsonNull } ?: return@mapNotNull null
            val date = value.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            date?.let {
                runCatching { Instant.parse(it) }.getOrNull()
                    ?: runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant() }.getOrNull()
            } ?: throw AiCoachFailure(AiCoachError.FreeUnavailable)
        }

    fun expiration(metadata: JsonObject): Instant? =
        try { expiryDates(metadata).minOrNull() } catch (_: AiCoachFailure) { null }

    fun requireActive(metadata: JsonObject, now: Instant) {
        if (expiryDates(metadata).any { now >= it }) throw AiCoachFailure(AiCoachError.ModelRetired)
    }

    fun isFree(pricing: JsonObject?): Boolean =
        pricing?.get("prompt")?.number()?.signum() == 0 &&
            pricing.get("completion")?.number()?.signum() == 0 &&
            pricing.entrySet().all { (key, value) ->
                // The app sends plain text with no tools, media, web search, or cache writes.
                key in setOf("discount", "image", "audio", "video", "web_search") || value.number()?.signum() == 0
            }
}

internal data class AiModelPrivacy(
    val providerUrl: String,
    val version: String,
    val training: Training,
    val retentionDays: Int?,
    val noRoutineRetention: Boolean = false,
    val terms: String? = null,
    val workoutRoute: AiModelSelection? = null,
    val regions: String? = null,
    val trialOnly: Boolean = false,
    val privacyContact: String? = null,
    val privacyUrl: String? = null,
    val legalName: String? = null,
    val retentionAsNeeded: Boolean = false
) {
    enum class Training { No, MayTrain, Unknown }
    fun allows(selection: AiModelSelection): Boolean =
        !trialOnly && selection == workoutRoute && terms != null && training != Training.Unknown &&
            (noRoutineRetention || retentionAsNeeded || retentionDays != null && retentionDays >= 0)
}

internal object AiCoachPrivacyPolicy {
    const val OPENROUTER_PRIVACY = "https://openrouter.ai/privacy"
    const val OPENROUTER_SETTINGS = "https://openrouter.ai/settings/privacy"
    const val PROVIDER_POLICY = "https://openrouter.ai/provider/google-ai-studio"
    const val GOOGLE_TERMS = "https://ai.google.dev/gemini-api/terms"
    // Kept only for the debug replay and legacy fixture consent. Production never reuses it.
    const val CONSENT_VERSION = "openrouter-google-ai-studio-v1"

    val liquidRoute = AiModelSelection("liquid/lfm-3-1.7b:free", "liquid/lfm-3-1.7b-20261106", "liquid", "Liquid")

    val decartRoute = AiModelSelection("z-ai/glm-5.3:free", "z-ai/glm-5.3-20260816", "decart/fp4", "Decart")

    private val reviewed = mapOf(
        "google-ai-studio" to AiModelPrivacy(PROVIDER_POLICY, "google-2026-12-16", AiModelPrivacy.Training.No, 55,
            terms = GOOGLE_TERMS, regions = "US"),
        "decart/fp4" to AiModelPrivacy("https://openrouter.ai/provider/decart", "decart-2026-12-16",
            AiModelPrivacy.Training.No, null, noRoutineRetention = true,
            terms = "https://cogito.decart.ai/legal/terms.pdf", workoutRoute = decartRoute, regions = "US",
            legalName = "Decart.AI, Inc."),
        "nvidia" to AiModelPrivacy("https://openrouter.ai/provider/nvidia", "nvidia-2026-12-16",
            AiModelPrivacy.Training.MayTrain, null,
            terms = "https://assets.ngc.nvidia.com/products/api-catalog/legal/NVIDIA%20API%20Trial%20Terms%20of%20Service.pdf",
            trialOnly = true),
        "liquid" to AiModelPrivacy("https://openrouter.ai/provider/liquid", "liquid-2026-12-21-explicit-training-v2",
            AiModelPrivacy.Training.MayTrain, null, terms = "https://www.liquid.ai/terms-conditions",
            workoutRoute = liquidRoute, regions = "US", privacyContact = "legal@liquid.ai",
            privacyUrl = "https://www.liquid.ai/privacy-policy", legalName = "Liquid AI, Inc.", retentionAsNeeded = true),
        "recursive/bf16" to AiModelPrivacy("https://openrouter.ai/provider/recursive", "recursive-2026-12-16",
            AiModelPrivacy.Training.No, null)
    )

    // Only explicitly reviewed model, revision and provider combinations qualify.
    val workoutRoutes: Set<AiModelSelection> = reviewed.values.mapNotNull { policy ->
        policy.workoutRoute?.takeIf(policy::allows)
    }.toSet()

    fun requiresTrainingConsent(selection: AiModelSelection): Boolean =
        selection in workoutRoutes && forRoute(selection).training == AiModelPrivacy.Training.MayTrain

    val retainedWorkoutRoutes: Set<AiModelSelection> = workoutRoutes.filterTo(linkedSetOf()) {
        !forRoute(it).noRoutineRetention
    }

    fun forRoute(selection: AiModelSelection): AiModelPrivacy =
        reviewed[selection.providerTag] ?: AiModelPrivacy(
            "https://openrouter.ai/provider/" + selection.providerTag.substringBefore('/'),
            "unreviewed", AiModelPrivacy.Training.Unknown, null
        )

    fun consentBinding(selection: AiModelSelection): String = with(forRoute(selection)) {
        listOf(selection.id, version, training.name, retentionDays, retentionAsNeeded, noRoutineRetention,
            legalName, regions, terms, privacyUrl, providerUrl, AiWorkoutTransfer.VERSION,
            "workout-consent-v3").joinToString("|")
    }
}
