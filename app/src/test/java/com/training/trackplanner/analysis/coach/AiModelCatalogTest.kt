package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class AiModelCatalogTest {
    private val selected = AiModelSelection("test/trainer:free", "test/trainer-20261216", "example/v2", "Example")
    private val now = Instant.parse("2026-12-16T00:00:00Z")

    @Test fun discoveryUsesTextPriceAndProviderCapabilitiesIndependently() = runBlocking {
        val remote = Router()
        val catalog = AiModelCatalog(remote) { now }
        val listing = catalog.list("fixture-key")
        assertEquals(AiCoachFreeUsage(50, 2, 48), listing.usage)
        val row = listing.candidates.single()
        assertEquals(selected, row.selection)
        assertTrue(row.strictJson)
        assertNull(row.issue)
        assertEquals(196_000, catalog.verify("fixture-key", selected).promptLimit)
        assertFalse(remote.calls.any { it == "chat/completions" })
        remote.price = "0.01"
        assertEquals(AiCoachError.FreeUnavailable, catalog.list("fixture-key").candidates.single().issue)
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        remote.price = "0"
        remote.params = """["max_tokens","response_format"]"""
        assertFalse(catalog.verify("fixture-key", selected).strictJson)
        remote.params = """["max_tokens"]"""
        assertEquals(AiCoachError.ModelJsonUnsupported, errorFrom { catalog.verify("fixture-key", selected) })
    }

    @Test fun workoutListingSkipsUnapprovedModelsBeforeFetchingTheirEndpoints() = runBlocking {
        val transport = Router()
        val listing = AiModelCatalog(transport) { Instant.parse("2026-12-17T00:00:00Z") }.list("fixture-key", workoutOnly = true)
        assertTrue(listing.candidates.isEmpty())
        assertFalse(transport.calls.any { it.endsWith("/endpoints") })
        assertEquals(48, listing.usage?.remaining)
    }

    @Test fun automaticAndManualHonorTheRegisteredZdrPolicyEvenWhenOtherModelsAllowRetention() = runBlocking {
        val remote = Router()
        val catalog = AiModelCatalog(remote, setOf(selected)) { now }
        for (preference in listOf(null, selected, AiCoachPrivacyPolicy.liquidRoute)) {
            val route = catalog.workoutRoute("fixture-key", preference)
            assertEquals(selected, route.selection)
            assertTrue(route.workoutApproved)
        }
        for (unverified in listOf(null, "true", "null", "\"false\"")) {
            remote.safetyRetention = unverified
            assertEquals(AiCoachError.StrictFreeUnavailable,
                catalog.list("fixture-key", workoutOnly = true).candidates.single().issue)
            assertEquals(AiCoachError.StrictFreeUnavailable, errorFrom { catalog.workoutRoute("fixture-key", null) })
            assertEquals(AiCoachError.StrictFreeUnavailable, errorFrom { catalog.verifyWorkout("fixture-key", selected) })
        }
        remote.safetyRetention = "false"
        remote.extra = true
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verifyWorkout("fixture-key", selected) })
        assertFalse(remote.calls.any { it == "chat/completions" })
    }

    @Test fun rechecksExpiryPricelessRoutesAccountRulesAndProviderChanges() = runBlocking {
        val remote = Router()
        val catalog = AiModelCatalog(remote) { now }
        remote.expiry = """"2026-12-15""""
        assertEquals(AiCoachError.ModelRetired, errorFrom { catalog.verify("fixture-key", selected) })
        remote.expiry = """"not a date""""
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        remote.expiry = "null"
        remote.price = "null"
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        remote.price = "0"
        remote.status = -2
        val workout = AiModelCatalog(remote, setOf(selected)) { now }
        assertTrue(workout.list("fixture-key", workoutOnly = true).candidates.single().availabilityUncertain)
        assertTrue(workout.workoutRoute("fixture-key", null).requireZdr)
        remote.price = "0.01"
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        remote.price = "0"
        remote.allowed = false
        assertEquals(AiCoachError.PrivacyUnavailable, errorFrom { workout.workoutRoute("fixture-key", null) })
        remote.allowed = true
        remote.status = -99
        assertEquals(AiCoachError.ProviderBusy, errorFrom { workout.workoutRoute("fixture-key", null) })
        remote.status = 0
        remote.tag = "other/v2"
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        remote.tag = selected.providerTag
        remote.extra = true
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        remote.extra = false
        remote.allowed = false
        assertEquals(AiCoachError.PrivacyUnavailable, errorFrom { catalog.verify("fixture-key", selected) })
        assertEquals(AiCoachError.Account, catalog.list(null).candidates.single().issue)
        assertFalse(AiCoachPrivacyPolicy.forRoute(selected).allows(selected))
    }

    @Test fun reviewedNoTrainingRetentionRouteDoesNotRequireZdrAndFreeQuotaIsRouteSpecific() = runBlocking<Unit> {
        val router = Router()
        router.safetyRetention = true.toString()
        val catalog = AiModelCatalog(router, setOf(selected), setOf(selected)) { now }
        val route = catalog.workoutRoute("fixture-key", selected)
        assertTrue(route.workoutApproved)
        assertFalse(route.requireZdr)
        assertEquals(selected, catalog.list("fixture-key", workoutOnly = true).candidates.single().selection)
        assertTrue(AiCoachPrivacyPolicy.liquidRoute.allowsWorkoutData())
        assertTrue(AiCoachPrivacyPolicy.decartRoute.allowsWorkoutData())
        assertEquals(AiCoachError.FreeDailyLimit, errorFrom {
            catalog.workoutRoute("fixture-key", null, AiCoachFreeUsage(50, 50, 0))
        })
        val zeroPrice = selected.copy(model = "test/trainer-zero")
        val zeroRouter = Router(zeroPrice)
        val zeroCatalog = AiModelCatalog(zeroRouter, setOf(zeroPrice), setOf(zeroPrice)) { now }
        assertEquals(zeroPrice, zeroCatalog.workoutRoute("fixture-key", null, AiCoachFreeUsage(50, 50, 0)).selection)
    }

    @Test fun automaticCanProposeTrainingRouteWithoutRequiringTheZdrList() = runBlocking<Unit> {
        val liquid = AiCoachPrivacyPolicy.liquidRoute
        val router = Router(liquid)
        val catalog = AiModelCatalog(router) { now }
        assertEquals(liquid, catalog.workoutRoute("fixture-key", null).selection)
        assertFalse(catalog.workoutRoute("fixture-key", liquid).requireZdr)
        assertFalse("endpoints/zdr" in router.calls)
        router.allowed = false
        assertEquals(AiCoachError.PrivacyUnavailable, errorFrom { catalog.workoutRoute("fixture-key", liquid) })
        router.allowed = true
        router.price = "0.001"
        assertEquals(AiCoachError.FreeUnavailable, errorFrom { catalog.workoutRoute("fixture-key", liquid) })
        assertFalse("chat/completions" in router.calls)
    }

    @Test fun automaticFollowsNewDatedReleasesButRejectsDifferentProvidersAndUnreviewedModels() = runBlocking<Unit> {
        val glm = AiCoachPrivacyPolicy.decartRoute
        val successor = glm.copy(model = "z-ai/glm-5.4:free", revision = "z-ai/glm-5.4-20261220")
        val router = Router(successor)
        val catalog = AiModelCatalog(router) { now }
        assertEquals(successor, catalog.workoutRoute("fixture-key", null).selection)
        assertFalse(successor.copy(providerName = "Different").allowsWorkoutData())
        assertFalse(successor.copy(providerTag = "decart/other").allowsWorkoutData())
        assertFalse(successor.copy(revision = glm.revision).allowsWorkoutData())
        assertFalse(successor.copy(model = "z-ai/glm-5.4-preview:free").allowsWorkoutData())
        assertTrue(AiCoachPrivacyPolicy.restrictedRelease(checkNotNull(jsonObject("""{"name":"GLM (Beta)"}"""))))
        router.safetyRetention = "true"
        assertEquals(AiCoachError.StrictFreeUnavailable, errorFrom { catalog.workoutRoute("fixture-key", null) })
        assertFalse("chat/completions" in router.calls)
    }

    @Test fun performancePriorityRotatesOnProviderFailureAndNeverFollowsAPaidRoute() = runBlocking<Unit> {
        val glm = AiCoachPrivacyPolicy.decartRoute
        val liquid = AiCoachPrivacyPolicy.liquidRoute
        val first = Router(glm)
        val second = Router(liquid)
        var instant = now
        val transport = object : AiCoachTransport {
            override suspend fun request(path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit,
                beforePost: () -> Unit): JsonObject {
                if (path == "models" || path == "models/user") {
                    val result = second.request(path, key, body, onStatus, beforePost)
                    val other = first.request(path, key, body, onStatus, beforePost)
                    result.array("data")!!.addAll(other.array("data")!!)
                    return result
                }
                val source = if (path == "models/" + liquid.model + "/endpoints") second else first
                return source.request(path, key, body, onStatus, beforePost)
            }
        }
        val catalog = AiModelCatalog(transport) { instant }
        assertEquals(glm, catalog.workoutRoute("fixture-key", null).selection)
        catalog.providerFailure(glm, AiCoachFailure(AiCoachError.FreeDailyLimit))
        assertEquals(glm, catalog.workoutRoute("fixture-key", null).selection)
        catalog.providerFailure(glm, AiCoachFailure(AiCoachError.ProviderSharedLimit))
        assertEquals(liquid, catalog.workoutRoute("fixture-key", null).selection)
        assertEquals(glm, catalog.workoutRoute("fixture-key", glm).selection)
        instant = now.plusSeconds(91)
        assertEquals(glm, catalog.workoutRoute("fixture-key", null).selection)
        first.price = "0.001"
        assertEquals(liquid, catalog.workoutRoute("fixture-key", null).selection)
        second.allowed = false
        assertTrue(runCatching { catalog.workoutRoute("fixture-key", null) }.isFailure)
        assertFalse("chat/completions" in first.calls || "chat/completions" in second.calls)
    }

    @Test fun validatesOtherFeeFieldsAndExcludesAliases() {
        assertTrue(AiCoachModelPolicy.isFree(jsonObject("""{"prompt":"0","completion":"0","audio":"1","image":"1"}""")))
        assertFalse(AiCoachModelPolicy.isFree(jsonObject("""{"prompt":"0","completion":"0","reasoning":"0.1"}""")))
        assertFalse(AiCoachModelPolicy.isFree(jsonObject("""{"prompt":"0","completion":"0","request":"0.1"}""")))
        assertFalse(AiCoachModelPolicy.isFree(jsonObject("""{"prompt":"0","completion":"0","input_cache_write":null}""")))
        assertFalse(AiModelSelection.isDirectModel("openrouter/free"))
        assertFalse(AiModelSelection.isDirectModel("~recursive/flint-latest:free"))
        assertTrue(AiModelSelection.isDirectModel("test/independent"))
    }

    private suspend fun errorFrom(call: suspend () -> Unit) =
        (runCatching { call() }.exceptionOrNull() as AiCoachFailure).error

    private inner class Router(private val selected: AiModelSelection = this@AiModelCatalogTest.selected) : AiCoachTransport {
        val calls = mutableListOf<String>()
        var price = "0"
        var params = """["max_tokens","structured_outputs"]"""
        var expiry = "null"
        var allowed = true
        var tag = selected.providerTag
        var extra = false
        var status = 0
        var safetyRetention: String? = "false"

        override suspend fun request(path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit,
            beforePost: () -> Unit): JsonObject {
            calls += path
            val model = """{"id":"${selected.model}","name":"Example workout model","canonical_slug":"${selected.revision}",
                "context_length":262144,"expiration_date":$expiry,"pricing":{"prompt":0,"completion":0},
                "architecture":{"input_modalities":["text"],"output_modalities":["text"]}}"""
            fun endpoint(tag: String) = """{"name":"${selected.providerName} | ${selected.revision}${if (selected.model.endsWith(":free")) ":free" else ""}","model_id":"${selected.model}",
                "tag":"$tag","provider_name":"${selected.providerName}","pricing":{"prompt":0,"completion":0,"request":$price},
                "context_length":200096,"max_completion_tokens":8192,"status":$status,"supported_parameters":$params}"""
            return checkNotNull(jsonObject(when (path) {
                "key" -> """{"data":{"is_free_tier":true,"free_model_daily_requests":{"limit":50,"used":2,"remaining":48}}}"""
                "endpoints/zdr" -> {
                    val safety = safetyRetention?.let { ""","safety_retention":$it""" }.orEmpty()
                    """{"data":[${endpoint(tag).dropLast(1)}$safety}]}"""
                }
                "models/user" -> if (allowed) """{"data":[$model]}""" else """{"data":[]}"""
                "models" -> """{"data":[$model,${model.replace(selected.model, "openrouter/free")},
                    ${model.replace(selected.model, "test/paid").replace("\"prompt\":0", "\"prompt\":0.1")},
                    ${model.replace(selected.model, "test/embed").replace("\"output_modalities\":[\"text\"]",
                        "\"output_modalities\":[\"embeddings\"]") }]}"""
                "models/${selected.model}/endpoints" -> """{"data":{"id":"${selected.model}","endpoints":[${endpoint(tag)}
                    ${if (extra) "," + endpoint("$tag/region") else ""}]}}"""
                else -> error("unexpected API route $path")
            }))
        }
    }
}
