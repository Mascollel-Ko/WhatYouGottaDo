package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.Instant

internal data class AiModelSelection(
    val model: String, val revision: String, val providerTag: String, val providerName: String
) {
    init {
        require(isDirectModel(model) && isDirectModel(revision) && providerTag.matches(providerPattern))
        require(providerName.isNotBlank() && providerName.length <= 100 && providerName.none(Char::isISOControl))
    }

    val id: String get() = "$model|$revision|$providerTag|$providerName"

    companion object {
        private val modelPattern = Regex("[a-z0-9][a-z0-9_.-]*/[a-z0-9][a-z0-9_.-]*(?::free)?")
        private val providerPattern = Regex("[a-z0-9][a-z0-9.-]*(?:/[a-z0-9][a-z0-9.-]*)*")

        fun isDirectModel(value: String): Boolean =
            value.length <= 160 && ".." !in value && !value.startsWith("openrouter/") && modelPattern.matches(value)
    }
}

internal fun AiModelSelection.allowsWorkoutData() = this in AiCoachPrivacyPolicy.workoutRoutes

internal data class AiModelCandidate(
    val selection: AiModelSelection,
    val title: String,
    val context: Int?,
    val output: Int?,
    val expires: Instant?,
    val strictJson: Boolean,
    val issue: AiCoachError?,
    val workoutEligible: Boolean = false,
    val availabilityUncertain: Boolean = false
)

internal data class AiModelListing(
    val candidates: List<AiModelCandidate>,
    val usage: AiCoachFreeUsage?,
    val accountIssue: AiCoachError?,
    val unavailableListings: Int
)

internal class AiModelCatalog(
    private val transport: AiCoachTransport,
    private val approvedWorkoutRoutes: Set<AiModelSelection> = AiCoachPrivacyPolicy.workoutRoutes,
    private val retentionRoutes: Set<AiModelSelection> = AiCoachPrivacyPolicy.retainedWorkoutRoutes,
    private val now: () -> Instant
) {
    suspend fun list(key: String?, workoutOnly: Boolean = false): AiModelListing = coroutineScope {
        val account = key?.let { transport.request("key", it).obj("data") ?: fail(AiCoachError.Account) }
        val accountIssue = when {
            key == null -> AiCoachError.Account
            account?.bool("is_free_tier") != true -> AiCoachError.FreeAccountRequired
            else -> null
        }
        if (workoutOnly && approvedWorkoutRoutes.isEmpty()) {
            return@coroutineScope AiModelListing(emptyList(), account?.let(::freeModelDailyRequests), accountIssue, 0)
        }
        val approvedIds = approvedWorkoutRoutes.map { it.model }.toSet()
        val allowed = if (accountIssue == null) models("models/user", key).associateBy { it.text("id") } else emptyMap()
        val public = models("models").filter {
            directFreeText(it) && (!workoutOnly || it.text("id") in approvedIds)
        }
        val needsZdr = workoutOnly && public.any { model ->
            approvedWorkoutRoutes.any { it.model == model.text("id") && it !in retentionRoutes }
        }
        // A failure fetching ZDR evidence must not suppress independently reviewed routes.
        val strictEndpoints = if (needsZdr) try {
            strictEndpoints()
        } catch (_: AiCoachFailure) {
            null
        } else emptyList()
        val throttle = Semaphore(4)
        val listings = public.map { model ->
            async {
                throttle.withPermit {
                    try {
                        val id = checkNotNull(model.text("id"))
                        candidates(model, allowed[id], endpointListing(id), accountIssue)
                    } catch (_: AiCoachFailure) {
                        null
                    }
                }
            }
        }.awaitAll()
        val candidates = listings.filterNotNull().flatten().mapNotNull { candidate ->
            val selection = candidate.selection
            when {
                !workoutOnly -> candidate
                selection !in approvedWorkoutRoutes -> null
                selection in retentionRoutes -> candidate.copy(workoutEligible = true)
                else -> {
                    val strict = strictEndpoint(selection, strictEndpoints.orEmpty())
                    candidate.copy(
                        workoutEligible = true,
                        issue = candidate.issue ?: if (strict == null) AiCoachError.StrictFreeUnavailable else availabilityIssue(strict),
                        availabilityUncertain = candidate.availabilityUncertain || strict?.uncertain() == true
                    )
                }
            }
        }.distinctBy { it.selection }.sortedWith(
            compareBy<AiModelCandidate> { it.issue != null }
                .thenBy { AiCoachPrivacyPolicy.requiresTrainingConsent(it.selection) }
                .thenBy { it.availabilityUncertain }
                .thenBy { it.selection in retentionRoutes }
                .thenBy { it.title }.thenBy { it.selection.providerTag }
        )
        AiModelListing(candidates, account?.let(::freeModelDailyRequests), accountIssue,
            listings.count { it == null } + (if (strictEndpoints == null) 1 else 0))
    }

    suspend fun workoutRoute(key: String, preference: AiModelSelection?, usage: AiCoachFreeUsage? = null): AiCoachRoute {
        if (approvedWorkoutRoutes.isEmpty()) fail(AiCoachError.StrictFreeUnavailable)
        fun quotaAvailable(route: AiModelSelection) = usage?.remaining != 0 || !route.model.endsWith(":free")
        if (preference != null && preference in approvedWorkoutRoutes) {
            if (!quotaAvailable(preference)) fail(AiCoachError.FreeDailyLimit)
            return verifyWorkout(key, preference)
        }
        val listing = list(key, workoutOnly = true)
        listing.accountIssue?.let(::fail)
        val eligible = listing.candidates.filter { it.issue == null }
        val available = eligible.filter { quotaAvailable(it.selection) }
        val picked = available.firstOrNull { !AiCoachPrivacyPolicy.requiresTrainingConsent(it.selection) }
            ?: fail(when {
                available.isNotEmpty() -> AiCoachError.ModelSelectionRequired
                eligible.isNotEmpty() -> AiCoachError.FreeDailyLimit
                else -> listing.candidates.firstNotNullOfOrNull { it.issue }
                    ?: if (listing.unavailableListings > 0) AiCoachError.ProviderBusy else AiCoachError.StrictFreeUnavailable
            })
        return verifyWorkout(key, picked.selection)
    }

    suspend fun verifyWorkout(key: String, selection: AiModelSelection): AiCoachRoute {
        if (selection !in approvedWorkoutRoutes) fail(AiCoachError.StrictFreeUnavailable)
        if (selection !in retentionRoutes) {
            val strict = strictEndpoint(selection, strictEndpoints()) ?: fail(AiCoachError.StrictFreeUnavailable)
            availabilityIssue(strict)?.let(::fail)
        }
        return verify(key, selection).copy(workoutApproved = true, requireZdr = selection !in retentionRoutes)
    }

    private suspend fun strictEndpoints(): List<JsonObject> =
        transport.request("endpoints/zdr").array("data")?.let(::objects)
            ?: fail(AiCoachError.StrictFreeUnavailable)

    private fun strictEndpoint(selection: AiModelSelection, endpoints: List<JsonObject>): JsonObject? {
        val endpoint = endpoints.singleOrNull {
            it.text("model_id") == selection.model && it.text("tag") == selection.providerTag
        } ?: return null
        val retention = endpoint.get("safety_retention") as? com.google.gson.JsonPrimitive
        return endpoint.takeIf {
            retention?.isBoolean == true && !retention.asBoolean &&
            endpoint.text("provider_name") == selection.providerName &&
            endpoint.text("name") == selection.providerName + " | " + selection.revision + (if (selection.model.endsWith(":free")) ":free" else "") &&
            AiCoachModelPolicy.isFree(endpoint.obj("pricing")) &&
            runCatching { AiCoachModelPolicy.requireActive(endpoint, now()) }.isSuccess
        }
    }

    // -2 has been observed alongside successful recent traffic. It is not evidence
    // of pricing or privacy. Permit one pinned attempt without adding a retry.
    private fun JsonObject.uncertain() = get("status")?.number()?.compareTo((-2).toBigDecimal()) == 0

    private fun availabilityIssue(endpoint: JsonObject): AiCoachError? =
        if (endpoint.get("status")?.number()?.signum() == 0 || endpoint.uncertain()) null
        else AiCoachError.ProviderBusy

    suspend fun verify(key: String, selection: AiModelSelection): AiCoachRoute {
        val public = models("models").find { it.text("id") == selection.model }
            ?: fail(AiCoachError.ModelRetired)
        if (!directFreeText(public)) fail(AiCoachError.FreeUnavailable)
        val allowed = models("models/user", key).find { it.text("id") == selection.model }
            ?: fail(AiCoachError.PrivacyUnavailable)
        val listing = endpointListing(selection.model)
        val candidate = candidates(public, allowed, listing, null).singleOrNull { it.selection == selection }
            ?: fail(AiCoachError.FreeUnavailable)
        candidate.issue?.let(::fail)
        val endpoint = endpoints(listing).single { it.text("tag") == selection.providerTag }
        val context = checkNotNull(candidate.context)
        val completion = minOf(checkNotNull(candidate.output), AiCoachModelPolicy.completionBudget(selection))
        val prompt = minOf(context - completion, endpoint.positiveInt("max_prompt_tokens") ?: context)
        val parameters = strings(endpoint, "supported_parameters")
        return AiCoachRoute(
            selection.model, selection.revision, selection.providerTag, selection.providerName,
            context, prompt, completion, candidate.strictJson, "temperature" in parameters, "reasoning" in parameters,
            maximumOutput = checkNotNull(candidate.output)
        )
    }

    private suspend fun models(path: String, key: String? = null) =
        transport.request(path, key).array("data")?.let(::objects) ?: fail(AiCoachError.InvalidResponse)

    private suspend fun endpointListing(id: String) =
        transport.request("models/$id/endpoints").obj("data")?.takeIf { it.text("id") == id }
            ?: fail(AiCoachError.FreeUnavailable)

    private fun candidates(
        model: JsonObject, allowed: JsonObject?, listing: JsonObject, accountIssue: AiCoachError?
    ): List<AiModelCandidate> {
        val id = checkNotNull(model.text("id"))
        val revision = model.text("canonical_slug")?.takeIf(AiModelSelection::isDirectModel) ?: return emptyList()
        val title = model.text("name")?.takeIf { it.length <= 160 && it.none(Char::isISOControl) } ?: id
        val routes = endpoints(listing)
        return routes.mapNotNull { endpoint ->
            val tag = endpoint.text("tag") ?: return@mapNotNull null
            val provider = endpoint.text("provider_name") ?: return@mapNotNull null
            val selection = runCatching { AiModelSelection(id, revision, tag, provider) }.getOrNull()
                ?: return@mapNotNull null
            val allowedMatches = allowed?.text("canonical_slug") == revision && directFreeText(allowed)
            val parameters = strings(endpoint, "supported_parameters")
            val strict = "structured_outputs" in parameters
            val context = listOfNotNull(model.positiveInt("context_length"), endpoint.positiveInt("context_length")).minOrNull()
                ?.takeIf { endpoint.positiveInt("context_length") != null }
            val output = endpoint.positiveInt("max_completion_tokens")
            val endpointsWithTag = routes.filter { it.text("tag") == tag || it.text("tag")?.startsWith("$tag/") == true }
            val dates = listOfNotNull(model, listing, endpoint, allowed)
            val active = runCatching { dates.forEach { AiCoachModelPolicy.requireActive(it, now()) } }
            val issue = when {
                active.isFailure -> (active.exceptionOrNull() as? AiCoachFailure)?.error ?: AiCoachError.FreeUnavailable
                !AiCoachModelPolicy.isFree(endpoint.obj("pricing")) -> AiCoachError.FreeUnavailable
                endpoint.text("model_id") != id || endpointsWithTag.size != 1 ||
                    endpoint.text("name") != "$provider | $revision" + (if (id.endsWith(":free")) ":free" else "") ->
                    AiCoachError.FreeUnavailable
                "max_tokens" !in parameters || !strict && "response_format" !in parameters -> AiCoachError.ModelJsonUnsupported
                context == null || context <= AiCoachModelPolicy.MAX_COMPLETION_TOKENS ||
                    output == null || output < MINIMUM_OUTPUT ||
                    endpoint.get("max_prompt_tokens")?.isJsonNull == false && endpoint.positiveInt("max_prompt_tokens") == null ->
                    AiCoachError.ModelContext
                accountIssue != null -> accountIssue
                allowed == null -> AiCoachError.PrivacyUnavailable
                !allowedMatches -> AiCoachError.FreeUnavailable
                else -> availabilityIssue(endpoint)
            }
            AiModelCandidate(selection, title, context, output,
                dates.mapNotNull { AiCoachModelPolicy.expiration(it) }.minOrNull(), strict, issue, availabilityUncertain = endpoint.uncertain())
        }
    }

    private fun endpoints(listing: JsonObject) = objects(listing.array("endpoints") ?: fail(AiCoachError.InvalidResponse))

    companion object {
        private const val MINIMUM_OUTPUT = 1024

        private fun directFreeText(model: JsonObject?): Boolean {
            val id = model?.text("id") ?: return false
            val architecture = model?.obj("architecture") ?: return false
            return AiModelSelection.isDirectModel(id) && AiCoachModelPolicy.isFree(model.obj("pricing")) &&
                "text" in strings(architecture, "input_modalities") && "text" in strings(architecture, "output_modalities")
        }

        private fun objects(array: com.google.gson.JsonArray) =
            array.mapNotNull { it.takeIf { node -> node.isJsonObject }?.asJsonObject }

        private fun strings(value: JsonObject, field: String): Set<String> = value.array(field)?.mapNotNull {
            it.takeIf { node -> node.isJsonPrimitive && node.asJsonPrimitive.isString }?.asString
        }?.toSet().orEmpty()

        private fun fail(error: AiCoachError): Nothing = throw AiCoachFailure(error)
    }
}
