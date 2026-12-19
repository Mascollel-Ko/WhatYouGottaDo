package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightPayload
import com.training.trackplanner.analysis.insight.AiInsightSnapshot
import com.training.trackplanner.analysis.insight.insightSha256
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.net.URI
import java.net.URLDecoder
import java.time.Instant
import javax.net.SocketFactory

private val route = AiCoachModelPolicy.route
private const val FAKE_KEY = "sk-or-v1-test-not-a-credential-123"
private val message = (
    "이전 완료 기간보다 확정 운동일이 늘었습니다. 기록에서 확인한 스쿼트 수행을 기준으로 반복과 목표 강도를 함께 비교하세요. " +
        "다음 운동에서 같은 자세와 여유 반복을 유지한다면 95kg을 시도할 수 있습니다. 이번 주 기록에 남은 변화도 함께 확인하세요. "
).repeat(2).trim()

internal fun coachFixture(data: String): AiInsightPayload = AiInsightPayload(
    data, data.toByteArray(Charsets.UTF_8).size, 0, insightSha256(data)
)

internal fun coachInput(): AiCoachVerifiedInput = AiCoachInputPolicy.inspect(coachFixture(
    """{"schemaVersion":"${AiInsightSnapshot.SCHEMA_VERSION}","summaryEngineVersion":"${AiInsightSnapshot.ENGINE_VERSION}",
        "privacyPolicy":"EXTERNAL_DEFAULT_V1","context":{"firstWorkoutDate":"2025-11-01"},
        "periods":{"windows":[{"comparison":{"confirmed":[5,25]}}]},
        "evidence":{"exercises":[{"sessions":[{"date":"2026-12-05","setCount":1,"sets":[[7,92,null,null,8.5,"SET"]]}]}]}}"""
))

class AiCoachPolicyTest {
    @Test fun oauthVerifierAndCallback() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            AiCoachOAuth.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
        val path = "GET /openrouter/callback?code=mock-code-123&state="
        assertEquals("mock-code-123", AiCoachOAuth.acceptedCode(path + "valid HTTP/1.1", "valid"))
        assertNull(AiCoachOAuth.acceptedCode(path + "wrong HTTP/1.1", "valid"))
        assertNull(AiCoachOAuth.acceptedCode(path + "valid&state=valid HTTP/1.1", "valid"))
        assertNull(AiCoachOAuth.acceptedCode(path + "valid#fragment HTTP/1.1", "valid"))
        assertNull(AiCoachOAuth.acceptedCode(path.replace("/openrouter/callback", "/wrong") + "valid HTTP/1.1", "valid"))
        val steps = mutableListOf<AiCoachAuthStep>()
        assertNull(AiCoachOAuth.acceptedCode(
            "GET /openrouter/callback?wygd=1&code=mock-code-123 HTTP/1.1", "valid", steps::add
        ))
        assertTrue(AiCoachAuthStep.CallbackQueryPreserved in steps)
        assertTrue(AiCoachAuthStep.CallbackStateMissing in steps)
        assertFalse(AiCoachAuthStep.CallbackCodeAccepted in steps)
    }

    @Test fun loopbackRejectsWrongHostAndStateThenConsumesCorrectCodeOnce() = runBlocking<Unit> {
        val steps = mutableListOf<AiCoachAuthStep>()
        AiCoachOAuth.open(false, steps::add).use { oauth ->
            val url = URI(oauth.authorizationUrl).rawQuery.split('&').associate {
                it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8")
            }
            val callback = URI(checkNotNull(url["callback_url"]))
            val validState = checkNotNull(url["state"])
            val challenge = checkNotNull(url["code_challenge"])
            var exchanges = 0
            val remote = object : AiCoachRemote {
                override suspend fun exchange(code: String, verifier: String): String {
                    assertEquals("fake-callback-code", code)
                    assertEquals(challenge, AiCoachOAuth.challenge(verifier))
                    exchanges++
                    return FAKE_KEY
                }
                override suspend fun freeUsage(key: String): AiCoachFreeUsage? = null
                override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit): AiCoachRoute = error("No inference during OAuth")
                override suspend fun evaluate(
                    key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
                    report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
                ): AiCoachReply = error("No inference during OAuth")
            }
            fun send(host: String, state: String): String =
                SocketFactory.getDefault().createSocket(callback.host, callback.port).use { socket ->
                    socket.soTimeout = 2500
                    socket.getOutputStream().write(("GET " + callback.path +
                        "?" + callback.rawQuery + "&code=fake-callback-code&state=$state HTTP/1.1\r\nHost: $host\r\n\r\n").toByteArray())
                    socket.getInputStream().bufferedReader().readText()
                }
            val result = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { oauth.connect(remote) }
            val host = callback.rawAuthority
            assertTrue(send("localhost:" + callback.port, validState).startsWith("HTTP/1.1 400"))
            assertTrue(send(host, "tampered").startsWith("HTTP/1.1 400"))
            val accepted = send(host, validState)
            assertTrue(accepted.startsWith("HTTP/1.1 200"))
            assertTrue(accepted.contains("Cache-Control: no-store"))
            assertTrue(accepted.contains(AiCoachOAuth.BACK_TO_APP))
            assertFalse(accepted.contains("fake-callback-code"))
            assertFalse(accepted.contains(validState))
            assertEquals(FAKE_KEY, result.await())
            assertEquals(1, exchanges)
            assertTrue(AiCoachAuthStep.CallbackHostRejected in steps)
            assertTrue(AiCoachAuthStep.CallbackStateRejected in steps)
            assertTrue(AiCoachAuthStep.CallbackQueryPreserved in steps)
            assertEquals(1, steps.count { it == AiCoachAuthStep.CallbackCodeAccepted })
            assertThrows(java.net.ConnectException::class.java) { send(host, validState) }
        }
    }

    @Test fun oauthHttpFailuresHaveSanitizedStepSpecificErrors() {
        val samples = listOf(
            Triple(400, """{"error":{"message":"Invalid code","code":400}}""", AiCoachError.AuthCodeRejected),
            Triple(400, """{"error":{"name":"ZodError","message":"untrusted body"}}""", AiCoachError.AuthRequest),
            Triple(403, """{"error":{"message":"Invalid code or code_verifier"}}""", AiCoachError.AuthPkce),
            Triple(403, """{"error":{"message":"Authorization code expired"}}""", AiCoachError.AuthExpired),
            Triple(409, """{"error":{"message":"Authorization code already used"}}""", AiCoachError.AuthExpired),
            Triple(503, """{"error":{"message":"untrusted body"}}""", AiCoachError.AuthExchange),
            Triple(307, "{}", AiCoachError.AuthKeyResponse)
        )
        for ((status, raw, expected) in samples) {
            val failure = oauthHttpFailure(status, jsonObject(raw))
            assertEquals(expected, failure.error)
            assertEquals(status, failure.httpStatus)
            assertEquals(null, failure.message)
            val diagnostic = AiCoachAuthEvent(AiCoachAuthStep.Failed, failure.error, failure.httpStatus)
            assertFalse(diagnostic.label().contains("untrusted body"))
        }
    }

    @Test fun rejectsSecretsPrivateFieldsMismatchedHashAndMissingRecords() {
        val fixture = coachInput().payload
        assertEquals(AiCoachError.InputRejected, failure {
            AiCoachInputPolicy.inspect(fixture.copy(payloadFingerprint = "wrong"))
        })
        for (privateField in listOf("\"email\":\"fixture\"", "\"memo\":\"fixture\"", "\"label\":\"example@test.test\"")) {
            assertEquals(AiCoachError.InputRejected, failure {
                AiCoachInputPolicy.inspect(coachFixture(fixture.json.replace("\"context\":{", "\"context\":{$privateField,")))
            })
        }
        assertEquals(AiCoachError.NoRecords, failure {
            AiCoachInputPolicy.inspect(coachFixture(fixture.json.replace("\"firstWorkoutDate\":\"2025-11-01\"", "")))
        })
    }

    @Test fun acceptsShortLongAndMultilineCoachingWithOrWithoutUsableEvidence() {
        val short = "자세를 유지할 수 있다면 다음 스쿼트에서 95kg을 시도하세요."
        val long = message.repeat(3)
        val multiline = "$short\n\n같은 RPE에서 반복수도 비교하세요."
        assertTrue(short.length < 200)
        assertTrue(long.length > 400)
        for (insight in listOf(message, short, long, multiline)) {
            val clean = JsonObject().apply { addProperty("insight", insight) }
            assertEquals(AiCoachAssessment.Paragraph(insight), AiCoachResponsePolicy.parse(clean.toString()))
            clean.addProperty("evidence", "not a pointer, with an unrelated number 357")
            clean.addProperty("extra", "ignored")
            assertEquals(AiCoachAssessment.Paragraph(insight), AiCoachResponsePolicy.parse(clean.toString()))
        }
        assertEquals(AiCoachError.AnswerInvalid, failure { AiCoachResponsePolicy.parse("{}") })
        assertEquals(AiCoachError.AnswerInvalid, failure { AiCoachResponsePolicy.parse("{") })
        assertEquals(AiCoachError.AnswerEmpty, failure { AiCoachResponsePolicy.parse(null) })
        assertEquals(AiCoachError.AnswerEmpty, failure { AiCoachResponsePolicy.parse("""{"insight":" "}""") })
    }

    @Test fun structuredCoachingIgnoresExtraFieldsAndKeepsEveryUsableItemWithoutSplittingIt() {
        val long = message.repeat(3)
        val expected = AiCoachAssessment.Sections(listOf("변화\n조건", long), listOf("Action"))
        val obj = JsonObject().apply {
            add("diagnosis", com.google.gson.JsonArray().apply {
                add("변화\n조건")
                add(" ")
                add(123)
                add(long)
            })
            addProperty("improvement", "Action")
            addProperty("extra", true)
        }
        val fence = "```"
        assertEquals(expected, AiCoachResponsePolicy.parse(fence + "json\n$obj\n" + fence))
        assertEquals(AiCoachAssessment.Sections(emptyList(), listOf("계속 유지하세요.")),
            AiCoachResponsePolicy.parse("""{"improvement":["계속 유지하세요."]}"""))
        assertEquals(AiCoachError.AnswerEmpty, failure {
            AiCoachResponsePolicy.parse("""{"diagnosis":[],"improvement":[" ",null]}""")
        })
    }

    @Test fun promptsUseOnlyTheSelectedScopeAndAnExplicitHypertrophyGoal() {
        val input = coachInput()
        assertFalse(input.hypertrophyGoal)
        val goalPayload = coachFixture(input.payload.json.replace("\"context\":{",
            "\"context\":{\"declaredPrimaryGoal\":\"HYPERTROPHY_PHYSIQUE\","))
        assertTrue(AiCoachInputPolicy.inspect(goalPayload).hypertrophyGoal)
        fun modules(scope: AiCoachScope, hypertrophy: Boolean): List<String> = buildList {
            AiCoachPrompt.compose(scope, true, hypertrophy) { name ->
                add(name)
                name
            }
        }
        assertEquals(listOf("common.txt", "overall.txt", "output_format.txt"), modules(AiCoachScope.OVERALL, false))
        assertEquals(listOf("common.txt", "strength.txt", "hypertrophy.txt", "output_format.txt"),
            modules(AiCoachScope.STRENGTH, true))
        assertEquals(listOf("common.txt", "badminton.txt", "output_format.txt"), modules(AiCoachScope.BADMINTON, true))
        val english = AiCoachPrompt.compose(AiCoachScope.OVERALL, false, false) {
            if (it == "output_format.txt") "한국어 존댓말로 평가 결과를 진단과 개선으로 구분하라." else it
        }
        assertTrue("natural English" in english)
    }

    @Test fun readsOnlyAccountFreeRequestCountersAndNeverUsesCreditFieldsAsCounts() {
        fun account(body: String) = freeModelDailyRequests(checkNotNull(jsonObject(body)))
        assertNull(account("""{"usage_daily":0,"limit":100,"limit_remaining":100}"""))
        assertEquals(AiCoachFreeUsage(50, 7, 43),
            account("""{"free_model_daily_requests":{"limit":50,"used":7,"remaining":43}}"""))
        assertEquals(AiCoachFreeUsage(1000, 1004, 0),
            account("""{"free_model_daily_requests":{"limit":1000,"used":1004,"remaining":0}}"""))
        for (body in listOf(
            """{"limit":50,"used":3}""", """{"limit":50,"used":3,"remaining":-1}""",
            """{"limit":50,"used":3.4,"remaining":47}""", """{"limit":50,"used":3,"remaining":80}"""
        )) assertNull(account("""{"free_model_daily_requests":$body}"""))
    }

    @Test fun distinguishesFreeWindowsUpstreamAndUnknownLimitsAndUsesOnlyReportedResetTimes() {
        val now = Instant.parse("2026-12-14T23:45:00Z")
        val reset = Instant.parse("2026-12-15T00:00:00Z")
        fun classify(raw: String, headers: Map<String, String> = emptyMap()) =
            openRouterRateLimit(jsonObject(raw), headers::get, now)
        val daily = classify("""{"error":{"metadata":{"limit_source":"openrouter_free_tier_daily",
            "headers":{"x-ratelimit-reset":"${reset.toEpochMilli()}"}}}}""")
        assertEquals(AiCoachError.FreeDailyLimit, daily.error)
        assertEquals(429, daily.httpStatus)
        assertEquals(reset, daily.retryAt)
        val minute = classify("""{"error":{"message":"Rate limit exceeded: free-models-per-min."}}""",
            mapOf("X-RateLimit-Reset" to now.plusSeconds(30).toEpochMilli().toString()))
        assertEquals(AiCoachError.FreeMinuteLimit, minute.error)
        assertEquals(now.plusSeconds(30), minute.retryAt)
        val upstream = classify("""{"error":{"metadata":{"limit_source":"upstream_provider_shared_pool"}}}""",
            mapOf("Retry-After" to "Mon, 14 Dec 2026 23:45:45 GMT"))
        assertEquals(AiCoachError.ProviderSharedLimit, upstream.error)
        assertEquals(now.plusSeconds(45), upstream.retryAt)
        val generic = classify("{}", mapOf("Retry-After" to "35"))
        assertEquals(AiCoachError.RateLimit, generic.error)
        assertEquals(now.plusSeconds(35), generic.retryAt)
        assertNull(classify("{}", mapOf("X-RateLimit-Reset" to "0", "Retry-After" to "unknown")).retryAt)
    }

    @Test fun unverifiableFreePlanStopsBeforeCheckingModelsOrSendingRecords() = runBlocking {
        val gateway = OpenRouterAiCoach(object : AiCoachTransport {
            override suspend fun request(
                path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
            ): JsonObject {
                assertEquals("key", path)
                assertEquals(FAKE_KEY, key)
                assertNull(body)
                return checkNotNull(jsonObject("""{"data":{"is_free_tier":false}}"""))
            }
        }, syntheticValidation = true)
        assertEquals(AiCoachError.FreeAccountRequired, runCatching { gateway.preflight(FAKE_KEY) }
            .exceptionOrNull().let { (it as AiCoachFailure).error })
    }

    @Test fun productionPrivacyGateStopsBothFeaturesBeforeNetworkEvenWithAnExistingKey() = runBlocking {
        val transport = object : AiCoachTransport {
            override suspend fun request(
                path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
            ): JsonObject {
                assertEquals("key", path)
                assertNull(body)
                return checkNotNull(jsonObject("""{"data":{"is_free_tier":true}}"""))
            }
        }
        val gateway = OpenRouterAiCoach(transport, selected = { AiCoachPrivacyPolicy.liquidRoute },
            catalog = AiModelCatalog(transport, emptySet()) { java.time.Instant.EPOCH })
        suspend fun failure(block: suspend () -> Unit) =
            (runCatching { block() }.exceptionOrNull() as AiCoachFailure).error
        assertEquals(AiCoachError.StrictFreeUnavailable, failure { gateway.preflight(FAKE_KEY) })
        assertEquals(AiCoachError.StrictFreeUnavailable, failure {
            gateway.evaluate(FAKE_KEY, route, coachInput(), "system", {}) { error("must not post") }
        })
        assertEquals(AiCoachError.StrictFreeUnavailable, failure {
            gateway.plan(FAKE_KEY, route, "{}", "req", "system", checkNotNull(jsonObject("""{"json_schema":{"schema":{}}}"""))) {
                error("must not post")
            }
        })
    }

    @Test fun gemmaRequiresFreePricingAndTheAccountFilteredModel() = runBlocking {
        var allowed = true
        var endpointPrice = "0"
        var provider = route.providerName
        var cost = "0"
        var byok = "false"
        var expires = "null"
        var parameters = """["temperature","max_tokens","response_format","reasoning"]"""
        var callCount = 0
        var beforeSend = 0
        val transport = object : AiCoachTransport {
            override suspend fun request(
                path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
            ): JsonObject {
                val prices = """{"prompt":"0","completion":"0","request":"0"}"""
                val endpointPrices = """{"prompt":"$endpointPrice","completion":"0","request":"0"}"""
                val endpoint = """{"model_id":"${route.model}","name":"${route.providerName} | ${route.revision}:free",
                    "tag":"${route.providerTag}","provider_name":"$provider","pricing":$endpointPrices,
                    "status":0,"context_length":65536,"max_completion_tokens":8192,
                    "expiration_date":$expires,"supported_parameters":$parameters}"""
                val response = when (path) {
                    "key" -> """{"data":{"is_free_tier":true}}"""
                    "models/user" -> {
                        assertEquals(FAKE_KEY, key)
                        if (allowed) """{"data":[{"id":"${route.model}","canonical_slug":"${route.revision}","pricing":$prices}]}"""
                        else """{"data":[]}"""
                    }
                    "models/${route.model}/endpoints" -> """{"data":{"id":"${route.model}","endpoints":[$endpoint]}}"""
                    "chat/completions" -> {
                        beforePost()
                        callCount++
                        assertEquals("json_object", body?.obj("response_format")?.text("type"))
                        val instructions = checkNotNull(body?.array("messages")?.first()?.asJsonObject?.text("content"))
                        val schema = checkNotNull(jsonObject(instructions.substringAfter("conforming to this schema: ")))
                        assertEquals(setOf("diagnosis", "improvement"), schema.array("required")!!.map { it.asString }.toSet())
                        assertEquals("array", schema.obj("properties")?.obj("diagnosis")?.text("type"))
                        assertEquals("string", schema.obj("properties")?.obj("improvement")?.obj("items")?.text("type"))
                        val routing = checkNotNull(body?.obj("provider"))
                        assertEquals(route.model, body?.text("model"))
                        assertNull(body?.get("models"))
                        assertEquals("low", body?.obj("reasoning")?.text("effort"))
                        assertEquals(route.providerTag, routing.getAsJsonArray("only").single().asString)
                        assertFalse(routing.has("data_collection"))
                        assertFalse(routing.has("zdr"))
                        assertEquals(false, routing.bool("allow_fallbacks"))
                        assertTrue(routing.getAsJsonObject("max_price").entrySet().all { it.value.asInt == 0 })
                        return checkNotNull(jsonObject("""{"model":"${route.model}","provider":"$provider",
                            "choices":[{"finish_reason":"stop","message":{}}],
                            "usage":{"cost":$cost,"is_byok":$byok}}""")).apply {
                            getAsJsonArray("choices")[0].asJsonObject.getAsJsonObject("message")
                                .addProperty("content", content("운동일이 5일 증가"))
                        }
                    }
                    else -> error("Unexpected path: $path")
                }
                return checkNotNull(jsonObject(response))
            }
        }
        val gateway = OpenRouterAiCoach(transport, syntheticValidation = true)
        assertEquals(route.copy(contextLimit = 65_536, promptLimit = 61_440), gateway.preflight(FAKE_KEY))
        allowed = false
        assertEquals(AiCoachError.PrivacyUnavailable, (runCatching { gateway.preflight(FAKE_KEY) }
            .exceptionOrNull() as AiCoachFailure).error)
        allowed = true
        endpointPrice = "0.01"
        assertEquals(AiCoachError.FreeUnavailable, (runCatching { gateway.preflight(FAKE_KEY) }
            .exceptionOrNull() as AiCoachFailure).error)
        endpointPrice = "0"
        expires = """"2026-01-01""""
        assertEquals(AiCoachError.ModelRetired, (runCatching { gateway.preflight(FAKE_KEY) }
            .exceptionOrNull() as AiCoachFailure).error)
        expires = "null"
        parameters = """["temperature","max_tokens","reasoning"]"""
        assertEquals(AiCoachError.FreeUnavailable, (runCatching { gateway.preflight(FAKE_KEY) }
            .exceptionOrNull() as AiCoachFailure).error)
        assertEquals(AiCoachError.ModelContext, (runCatching {
            gateway.evaluate(FAKE_KEY, route.copy(promptLimit = 10), coachInput(), "system", {}) { beforeSend++ }
        }.exceptionOrNull() as AiCoachFailure).error)
        assertEquals(0, callCount)
        assertEquals(AiCoachAssessment.Paragraph(message),
            gateway.evaluate(FAKE_KEY, route, coachInput(), "system", {}) { beforeSend++ }.assessment)
        cost = "0.01"
        assertEquals(AiCoachError.BillingUnverified, (runCatching {
            gateway.evaluate(FAKE_KEY, route, coachInput(), "system", {}) { beforeSend++ }
        }.exceptionOrNull() as AiCoachFailure).error)
        cost = "0"
        byok = "true"
        assertEquals(AiCoachError.BillingUnverified, (runCatching {
            gateway.evaluate(FAKE_KEY, route, coachInput(), "system", {}) { beforeSend++ }
        }.exceptionOrNull() as AiCoachFailure).error)
        byok = "false"
        provider = "Google"
        assertEquals(AiCoachError.RouteMismatch, (runCatching {
            gateway.evaluate(FAKE_KEY, route, coachInput(), "system", {}) { beforeSend++ }
        }.exceptionOrNull() as AiCoachFailure).error)
        assertEquals(4, callCount)
        assertEquals(callCount, beforeSend)
    }

    @Test fun distinguishesCompletionFailuresAndConfirmsMissingBillingFieldsByGenerationId() = runBlocking {
        var finish = "stop"
        var responseId = "gen-123-mock"
        var completionCost: String? = "0"
        var generationMetadata = """{"data":{"id":"gen-123-mock","total_cost":0,"is_byok":false}}"""
        var serviceError = false
        var lookups = 0
        val gateway = OpenRouterAiCoach(object : AiCoachTransport {
            override suspend fun request(
                path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
            ): JsonObject = when (path) {
                "chat/completions" -> {
                    onStatus(200)
                    checkNotNull(jsonObject("""{"provider":"${route.providerName}","model":"${route.model}","usage":{},
                        "choices":[{"finish_reason":"$finish","message":{}}]}""")).apply {
                        addProperty("id", responseId)
                        if (serviceError) add("error", JsonObject())
                        completionCost?.let { getAsJsonObject("usage").addProperty("cost", it) }
                        getAsJsonArray("choices")[0].asJsonObject.getAsJsonObject("message")
                            .addProperty("content", content("ignored"))
                    }
                }
                "generation?id=gen-123-mock" -> {
                    assertNull(body)
                    assertEquals(FAKE_KEY, key)
                    lookups++
                    checkNotNull(jsonObject(generationMetadata))
                }
                else -> error("Unexpected path")
            }
        }, syntheticValidation = true)
        val events = mutableListOf<AiCoachEvaluationEvent>()
        suspend fun call() = gateway.evaluate(FAKE_KEY, route, coachInput(), "system", events::add) {}
        suspend fun failed() = (runCatching { call() }.exceptionOrNull() as AiCoachFailure).error
        assertEquals(AiCoachAssessment.Paragraph(message), call().assessment)
        assertTrue(events.any { it.httpStatus == 200 })
        assertTrue(events.any { it.generationId == responseId })
        assertTrue(events.any { it.step == AiCoachEvaluationStep.BillingVerified })
        assertEquals(1, lookups)
        completionCost = null
        assertEquals(AiCoachAssessment.Paragraph(message), call().assessment)
        assertEquals(2, lookups)
        generationMetadata = generationMetadata.replace("false", "true")
        assertEquals(AiCoachError.BillingUnverified, failed())
        generationMetadata = generationMetadata.replace("true", "false").replace("gen-123-mock", "gen-other")
        assertEquals(AiCoachError.BillingUnverified, failed())
        responseId = "https://invalid.test?value=private"
        events.clear()
        assertEquals(AiCoachError.BillingUnverified, failed())
        assertEquals(4, lookups)
        assertTrue(events.none { "private" in it.label() })
        finish = "length"
        assertEquals(AiCoachError.BillingUnverified, failed())
        assertTrue(events.any { it.finish == AiCoachFinish.Length })
        responseId = "gen-123-mock"
        generationMetadata = """{"data":{"id":"gen-123-mock","total_cost":0,"is_byok":false}}"""
        assertEquals(AiCoachError.AnswerTruncated, failed())
        assertEquals(5, lookups)
        finish = "content_filter"
        assertEquals(AiCoachError.AnswerIncomplete, failed())
        serviceError = true
        assertEquals(AiCoachError.ServiceError, failed())
    }

    private fun content(fact: String, ref: String = "/periods/windows/0/comparison/confirmed"): String =
        JsonObject().apply {
            addProperty("insight", message)
            add("evidence", com.google.gson.JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("ref", ref)
                    addProperty("fact", fact)
                })
            })
        }.toString()

    private fun failure(block: () -> Unit) = assertThrows(AiCoachFailure::class.java, block).error
}
