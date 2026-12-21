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

internal fun AiModelSelection.allowsWorkoutData() = AiCoachPrivacyPolicy.forRoute(this).allows(this)

internal data class AiModelCandidate(
    val selection: AiModelSelection,
    val title: String,
    val context: Int?,
    val output: Int?,
    val expires: Instant?,
    val strictJson: Boolean,
    val issue: AiCoachError?,
    val workoutEligible: Boolean = false,
    val availabilityUncertain: Boolean = false,
    val recentUptime: Double? = null
)

internal data class AiModelListing(
    val candidates: List<AiModelCandidate>,
    val usage: AiCoachFreeUsage?,
    val accountIssue: AiCoachError?,
    val unavailableListings: Int
)

internal class AiModelCatalog(
    private val transport: AiCoachTransport,
    private val approvedWorkoutRoutes: Set<AiModelSelection>? = null,
    private val retentionRoutes: Set<AiModelSelection>? = null,
    private val now: () -> Instant
) {
    private fun approved(route: AiModelSelection) = approvedWorkoutRoutes?.contains(route) ?: route.allowsWorkoutData()
    private fun allowsRetention(route: AiModelSelection) = retentionRoutes?.contains(route)
        ?: (route.allowsWorkoutData() && !AiCoachPrivacyPolicy.forRoute(route).noRoutineRetention)

    private fun reviewedModel(model: JsonObject): AiModelSelection? {
        val id = model.text("id") ?: return null
        if (approvedWorkoutRoutes != null) return approvedWorkoutRoutes.firstOrNull { it.model == id }
        val family = AiCoachPrivacyPolicy.family(id) ?: return null
        if (AiCoachPrivacyPolicy.restrictedRelease(model)) return null
        val revision = model.text("canonical_slug")?.takeIf(AiModelSelection::isDirectModel) ?: return null
        return family.copy(model = id, revision = revision).takeIf { approved(it) }
    }

    // Local to this gateway. Demote a busy provider on the next user request.
    // Never replay an inference request or bypass an account-wide quota.
    private val busyUntil = java.util.concurrent.ConcurrentHashMap<String, Instant>()

    fun providerFailure(route: AiModelSelection, failure: AiCoachFailure) {
        if (failure.error in setOf(AiCoachError.ProviderSharedLimit, AiCoachError.ProviderBusy)) {
            busyUntil[route.providerTag] = maxOf(now().plusSeconds(90), failure.retryAt ?: Instant.EPOCH)
        }
    }

    private fun ranking(): Comparator<AiModelCandidate> {
        val instant = now()
        val cooling = busyUntil.filterValues { it > instant }.keys
        return compareBy<AiModelCandidate> { it.issue != null }
            .thenBy { it.selection.providerTag in cooling }
            .thenBy { it.recentUptime == 0.0 || (it.availabilityUncertain && it.recentUptime == null) }
            .thenByDescending { it.strictJson }
            .thenByDescending { (it.output ?: 0) >= 8192 }
            .thenByDescending { (it.context ?: 0) >= 65536 }
            // Prefer the long-form GLM family over compact LFM when both are suitable.
            .thenBy { AiCoachPrivacyPolicy.requiresTrainingConsent(it.selection) }
            .thenByDescending { minOf(it.output ?: 0, 32768) }
            .thenByDescending { it.recentUptime }
            .thenByDescending { it.selection.revision.takeLast(8) }
            .thenBy { it.selection.id }
    }

    suspend fun list(key: String?, workoutOnly: Boolean = false): AiModelListing = coroutineScope {
        val account = key?.let { transport.request("key", it).obj("data") ?: fail(AiCoachError.Account) }
        val accountIssue = when {
            key == null -> AiCoachError.Account
            account?.bool("is_free_tier") != true -> AiCoachError.FreeAccountRequired
            else -> null
        }
        if (workoutOnly && approvedWorkoutRoutes?.isEmpty() == true) {
            return@coroutineScope AiModelListing(emptyList(), account?.let(::freeModelDailyRequests), accountIssue, 0)
        }
        val allowed = if (accountIssue == null) models("models/user", key).associateBy { it.text("id") } else emptyMap()
        val public = models("models").filter {
            directFreeText(it) && (!workoutOnly || reviewedModel(it) != null)
        }
        val needsZdr = workoutOnly && public.any { model ->
            reviewedModel(model)?.let { !allowsRetention(it) } == true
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
                        val listing = endpointListing(id)
                        if (workoutOnly && listOfNotNull(listing, allowed[id]).any(AiCoachPrivacyPolicy::restrictedRelease)) {
                            emptyList()
                        } else candidates(model, allowed[id], listing, accountIssue)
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
                !approved(selection) -> null
                allowsRetention(selection) -> candidate.copy(workoutEligible = true)
                else -> {
                    val strict = strictEndpoint(selection, strictEndpoints.orEmpty())
                    candidate.copy(
                        workoutEligible = true,
                        issue = candidate.issue ?: if (strict == null) AiCoachError.StrictFreeUnavailable else availabilityIssue(strict),
                        availabilityUncertain = candidate.availabilityUncertain || strict?.uncertain() == true
                    )
                }
            }
        }.distinctBy { it.selection }.sortedWith(ranking())
        AiModelListing(candidates, account?.let(::freeModelDailyRequests), accountIssue,
            listings.count { it == null } + (if (strictEndpoints == null) 1 else 0))
    }

    suspend fun workoutRoute(key: String, preference: AiModelSelection?, usage: AiCoachFreeUsage? = null): AiCoachRoute {
        if (approvedWorkoutRoutes?.isEmpty() == true) fail(AiCoachError.StrictFreeUnavailable)
        fun quotaAvailable(route: AiModelSelection) = usage?.remaining != 0 || !route.model.endsWith(":free")
        if (preference != null && approved(preference)) {
            if (!quotaAvailable(preference)) fail(AiCoachError.FreeDailyLimit)
            return verifyWorkout(key, preference)
        }
        val listing = list(key, workoutOnly = true)
        listing.accountIssue?.let(::fail)
        val eligible = listing.candidates.filter { it.issue == null }
        val available = eligible.filter { quotaAvailable(it.selection) }
        // A disappearing or newly paid candidate may be replaced during metadata
        // checks only. The chosen identity is pinned throughout consent and POST.
        var lastFailure: AiCoachFailure? = null
        for (candidate in available) {
            try {
                return verifyWorkout(key, candidate.selection).copy(automatic = true)
            } catch (failure: AiCoachFailure) {
                if (failure.error !in setOf(AiCoachError.ModelRetired, AiCoachError.FreeUnavailable,
                        AiCoachError.StrictFreeUnavailable, AiCoachError.PrivacyUnavailable,
                        AiCoachError.ProviderBusy, AiCoachError.ModelContext, AiCoachError.ModelJsonUnsupported)) throw failure
                lastFailure = failure
            }
        }
        lastFailure?.let { throw it }
        if (eligible.isNotEmpty()) fail(AiCoachError.FreeDailyLimit)
        fail(listing.candidates.firstNotNullOfOrNull { it.issue }
            ?: if (listing.unavailableListings > 0) AiCoachError.ProviderBusy else AiCoachError.StrictFreeUnavailable)
    }

    suspend fun verifyWorkout(key: String, selection: AiModelSelection): AiCoachRoute {
        if (!approved(selection)) fail(AiCoachError.StrictFreeUnavailable)
        val requireZdr = !allowsRetention(selection)
        if (requireZdr) {
            val strict = strictEndpoint(selection, strictEndpoints()) ?: fail(AiCoachError.StrictFreeUnavailable)
            availabilityIssue(strict)?.let(::fail)
        }
        return verify(key, selection, workout = true).copy(workoutApproved = true, requireZdr = requireZdr)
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

    suspend fun verify(key: String, selection: AiModelSelection, workout: Boolean = false): AiCoachRoute {
        val public = models("models").find { it.text("id") == selection.model }
            ?: fail(AiCoachError.ModelRetired)
        if (!directFreeText(public)) fail(AiCoachError.FreeUnavailable)
        val allowed = models("models/user", key).find { it.text("id") == selection.model }
            ?: fail(AiCoachError.PrivacyUnavailable)
        val listing = endpointListing(selection.model)
        if (workout && listOf(public, allowed, listing).any(AiCoachPrivacyPolicy::restrictedRelease)) {
            fail(AiCoachError.StrictFreeUnavailable)
        }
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
            val uptime = listOf("uptime_last_5m", "uptime_last_30m", "uptime_last_1d").firstNotNullOfOrNull {
                endpoint.get(it)?.number()?.toDouble()?.takeIf { percent -> percent in 0.0..100.0 }
            }
            AiModelCandidate(selection, title, context, output,
                dates.mapNotNull { AiCoachModelPolicy.expiration(it) }.minOrNull(), strict, issue,
                availabilityUncertain = endpoint.uncertain(), recentUptime = uptime)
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
