package com.training.trackplanner.analysis.coach

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.training.trackplanner.BuildConfig
import com.training.trackplanner.data.AiPlanAnswer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal interface AiCoachTransport {
    suspend fun request(
        path: String,
        key: String? = null,
        body: JsonObject? = null,
        onStatus: (Int) -> Unit = {},
        beforePost: () -> Unit = {}
    ): JsonObject
}

internal data class AiCoachHttpError(val path: String, val status: Int, val headers: Map<String, String>, val body: String?)

internal class AiCoachHttpsTransport(
    private val syntheticFixtures: Boolean = false,
    private val observeError: ((AiCoachHttpError) -> Unit)? = null
) : AiCoachTransport {
    override suspend fun request(
        path: String,
        key: String?,
        body: JsonObject?,
        onStatus: (Int) -> Unit,
        beforePost: () -> Unit
    ): JsonObject = suspendCancellableCoroutine { continuation ->
        require(
            path.matches(Regex("[A-Za-z0-9_./:-]+")) && !path.startsWith("/") && ".." !in path ||
                path.startsWith("generation?id=") && isGenerationId(path.removePrefix("generation?id="))
        )
        val exchangingKey = path == "auth/keys"
        val generating = path == "chat/completions"
        val connection = URL("https://openrouter.ai/api/v1/$path").openConnection() as HttpsURLConnection
        continuation.invokeOnCancellation { connection.disconnect() }
        Dispatchers.IO.asExecutor().execute {
            try {
                if (!continuation.isActive) return@execute
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 12_000
                connection.readTimeout = 90_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Cache-Control", "no-store")
                if (key != null) connection.setRequestProperty("Authorization", "Bearer $key")
                if (generating) connection.setRequestProperty("X-OpenRouter-Cache", "false")
                if (body != null) {
                    val bytes = body.toString().toByteArray(Charsets.UTF_8)
                    connection.requestMethod = "POST"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setFixedLengthStreamingMode(bytes.size)
                    // Establish TLS first. The fixed-length body can only be sent after reservation.
                    if (generating) connection.connect()
                    if (!continuation.isActive) return@execute
                    beforePost()
                    connection.outputStream.use { it.write(bytes) }
                }
                val status = connection.responseCode
                onStatus(status)
                if (exchangingKey && status != HttpsURLConnection.HTTP_OK) {
                    val bodyText = runCatching {
                        connection.errorStream?.use { it.readLimitedText(8192) }
                    }.getOrNull()
                    throw oauthHttpFailure(status, bodyText?.let(::jsonObject))
                }
                if (status !in 200..299) {
                    val observer = observeError.takeIf { generating && syntheticFixtures || BuildConfig.DEBUG && !exchangingKey }
                    val bodyText = if (status in setOf(400, 404, 413, 422, 429) || observer != null) runCatching {
                        connection.errorStream?.use { it.readLimitedText(8192) }
                    }.getOrNull() else null
                    if (observer != null) {
                        val headers = listOf("X-OpenRouter-Error-Origin", "Retry-After", "X-RateLimit-Reset")
                            .mapNotNull { name -> connection.getHeaderField(name)?.let { name to it } }.toMap()
                        observer(AiCoachHttpError(path.substringBefore('?'), status, headers, bodyText))
                    }
                    if (status == 429) {
                        throw openRouterRateLimit(bodyText?.let(::jsonObject), connection::getHeaderField, Instant.now())
                    }
                    val incompatibility = bodyText?.let(::jsonObject)?.obj("error")?.text("message")?.lowercase().orEmpty()
                    throw AiCoachFailure(when {
                        status == 413 || status in setOf(400, 422) &&
                            ("context length" in incompatibility || "maximum context" in incompatibility) -> AiCoachError.ModelContext
                        status in setOf(400, 422) && ("response_format" in incompatibility || "structured output" in incompatibility) ->
                            AiCoachError.ModelJsonUnsupported
                        status == 401 -> AiCoachError.Account
                        status == 403 && generating -> AiCoachError.PrivacyUnavailable
                        status == 403 -> AiCoachError.Account
                        status == 404 && generating && ("data policy" in incompatibility ||
                            "privacy" in incompatibility || "zero data retention" in incompatibility) -> AiCoachError.PrivacyUnavailable
                        status == 404 && generating && "no endpoints" in incompatibility -> AiCoachError.ProviderBusy
                        status in setOf(402, 404) -> AiCoachError.FreeUnavailable
                        status == 503 -> AiCoachError.ProviderBusy
                        else -> AiCoachError.ServiceHttp
                    }, httpStatus = status)
                }
                val responseError = if (exchangingKey) AiCoachError.AuthKeyResponse else AiCoachError.InvalidResponse
                val response = connection.inputStream.use { it.readLimitedText(if (exchangingKey) 8192 else 5_000_000) }
                val json = response?.let(::jsonObject) ?: throw AiCoachFailure(responseError, httpStatus = status)
                if (continuation.isActive) continuation.resume(json)
            } catch (error: Exception) {
                val publicError = when (error) {
                    is AiCoachFailure -> error
                    is IOException -> if (exchangingKey) {
                        AiCoachFailure(AiCoachError.AuthNetwork, networkCause = oauthNetworkCause(error))
                    } else AiCoachFailure(AiCoachError.Network, networkCause = oauthNetworkCause(error))
                    else -> AiCoachFailure(if (exchangingKey) AiCoachError.AuthExchange else AiCoachError.Storage)
                }
                if (continuation.isActive) continuation.resumeWithException(publicError)
            } finally {
                connection.disconnect()
            }
        }
    }
}

internal fun oauthHttpFailure(status: Int, response: JsonObject?): AiCoachFailure {
    val details = response?.obj("error")
    val message = details?.text("message")?.trim()?.lowercase()
    // Match known descriptions without copying server text into the UI or diagnostic record.
    val error = when {
        status !in 400..599 -> AiCoachError.AuthKeyResponse
        status in setOf(400, 403, 409, 410) && message in setOf(
            "authorization code expired", "authorization code has expired", "authorization code already used",
            "authorization code has already been used", "code already used"
        ) -> AiCoachError.AuthExpired
        message in setOf("invalid code or code_verifier", "invalid code_verifier",
            "code verifier mismatch", "pkce verification failed") -> AiCoachError.AuthPkce
        status in setOf(400, 401, 403) && message in setOf("invalid code", "invalid authorization code") ->
            AiCoachError.AuthCodeRejected
        status == 405 || (status == 400 && (
            details?.text("name") == "ZodError" || message == "invalid code_challenge_method"
        )) -> AiCoachError.AuthRequest
        else -> AiCoachError.AuthExchange
    }
    return AiCoachFailure(error, httpStatus = status)
}

internal fun openRouterRateLimit(
    response: JsonObject?, header: (String) -> String?, receivedAt: Instant
): AiCoachFailure {
    val details = response?.obj("error")
    val metadata = details?.obj("metadata")
    val message = details?.text("message").orEmpty()
    val error = when (metadata?.text("limit_source")) {
        "openrouter_free_tier_daily" -> AiCoachError.FreeDailyLimit
        "openrouter_free_tier_per_minute" -> AiCoachError.FreeMinuteLimit
        "upstream_provider_shared_pool" -> AiCoachError.ProviderSharedLimit
        "upstream_provider_tokens_per_minute", "openrouter_free_tier_tokens_per_minute" -> AiCoachError.TokenMinuteLimit
        else -> when {
            message.contains("tokens per minute", ignoreCase = true) -> AiCoachError.TokenMinuteLimit
            message.startsWith("Rate limit exceeded: free-models-per-day") -> AiCoachError.FreeDailyLimit
            message.startsWith("Rate limit exceeded: free-models-per-min") -> AiCoachError.FreeMinuteLimit
            header("X-OpenRouter-Error-Origin").equals("provider", ignoreCase = true) ||
                !metadata?.text("provider_name").isNullOrBlank() -> AiCoachError.ProviderBusy
            else -> AiCoachError.RateLimit
        }
    }

    val headers = metadata?.obj("headers")
    fun headerValues(name: String) = listOfNotNull(
        header(name),
        headers?.entrySet()?.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
            ?.takeIf { it.isJsonPrimitive }?.asString
    )
    val reset = headerValues("X-RateLimit-Reset").firstNotNullOfOrNull { value ->
        value.trim().toLongOrNull()?.let { epoch ->
            if (epoch in 1_000_000_000L..9_999_999_999L) Instant.ofEpochSecond(epoch) else Instant.ofEpochMilli(epoch)
        }?.takeIf { it > receivedAt }
    }
    val retryAfter = headerValues("Retry-After").firstNotNullOfOrNull { value ->
        runCatching {
            value.trim().toLongOrNull()?.let(receivedAt::plusSeconds)
                ?: ZonedDateTime.parse(value.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
        }.getOrNull()?.takeIf { it > receivedAt }
    }
    return AiCoachFailure(error, httpStatus = 429, retryAt = listOfNotNull(reset, retryAfter).maxOrNull())
}

internal fun freeModelDailyRequests(account: JsonObject): AiCoachFreeUsage? {
    val counters = account.obj("free_model_daily_requests") ?: return null
    fun count(key: String) = counters.get(key)?.takeIf {
        it.isJsonPrimitive && it.asJsonPrimitive.isNumber
    }?.number()?.let { runCatching { it.intValueExact() }.getOrNull() }?.takeIf { it >= 0 }
    val limit = count("limit") ?: return null
    val used = count("used") ?: return null
    val remaining = count("remaining") ?: return null
    if (limit == 0 || remaining > limit) return null
    return AiCoachFreeUsage(limit, used, remaining)
}

internal fun oauthNetworkCause(error: IOException): AiCoachNetworkCause = when (error) {
    is UnknownHostException -> AiCoachNetworkCause.Dns
    is SocketTimeoutException -> AiCoachNetworkCause.Timeout
    is SSLException -> AiCoachNetworkCause.Tls
    is ConnectException -> AiCoachNetworkCause.Connect
    else -> AiCoachNetworkCause.Io
}

private fun java.io.InputStream.readLimitedText(limit: Int): String? {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count == -1) return result.toString(Charsets.UTF_8.name())
        if (result.size() + count > limit) return null
        result.write(buffer, 0, count)
    }
}

internal interface AiCoachRemote {
    fun selection(): AiModelSelection? = null
    suspend fun exchange(code: String, verifier: String): String
    suspend fun freeUsage(key: String): AiCoachFreeUsage?
    suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit = {}): AiCoachRoute
    suspend fun evaluate(
        key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
        report: (AiCoachEvaluationEvent) -> Unit,
        beforePost: () -> Unit
    ): AiCoachReply
}

internal data class AiCoachReply(val assessment: AiCoachAssessment, val model: String, val provider: String)

internal class OpenRouterAiCoach(
    private val transport: AiCoachTransport = AiCoachHttpsTransport(),
    private val syntheticValidation: Boolean = false,
    private val now: () -> Instant = Instant::now,
    private val selected: () -> AiModelSelection? = { null },
    private val catalog: AiModelCatalog = AiModelCatalog(transport, now = now),
    private val chatGpt: ChatGptClient? = null
) : AiCoachRemote {
    private val route = AiCoachModelPolicy.route

    override fun selection() = selected()

    private val debugReplay get() = BuildConfig.DEBUG && syntheticValidation

    suspend fun listModels(key: String?, workoutOnly: Boolean = false): AiModelListing = catalog.list(key, workoutOnly)

    private suspend fun requireFreeAccount(key: String, onUsage: (AiCoachFreeUsage?) -> Unit): AiCoachFreeUsage? {
        val account = account(key)
        val usage = freeModelDailyRequests(account)
        onUsage(usage)
        // The Free plan excludes BYOK, which is billed outside OpenRouter's provider price cap.
        if (account.bool("is_free_tier") != true) throw AiCoachFailure(AiCoachError.FreeAccountRequired)
        return usage
    }

    private fun requireQuota(route: AiCoachRoute, usage: AiCoachFreeUsage?) {
        // OpenRouter documents this counter for :free models. Other zero-price routes
        // are gated by their own exact prices and provider response.
        if (route.model.endsWith(":free") && usage?.remaining == 0) throw AiCoachFailure(AiCoachError.FreeDailyLimit)
    }

    override suspend fun exchange(code: String, verifier: String): String {
        val response = transport.request("auth/keys", body = JsonObject().apply {
            addProperty("code", code)
            addProperty("code_verifier", verifier)
            addProperty("code_challenge_method", "S256")
        })
        return response.text("key")?.takeIf(::isOpenRouterKey)
            ?: throw AiCoachFailure(AiCoachError.AuthKeyResponse, httpStatus = 200)
    }

    private suspend fun account(key: String): JsonObject =
        transport.request("key", key).obj("data") ?: throw AiCoachFailure(AiCoachError.Account)

    override suspend fun freeUsage(key: String): AiCoachFreeUsage? =
        if (key.startsWith(CHATGPT_HANDLE)) null else freeModelDailyRequests(account(key))

    override suspend fun preflight(key: String, onUsage: (AiCoachFreeUsage?) -> Unit): AiCoachRoute {
        if (key.startsWith(CHATGPT_HANDLE)) {
            onUsage(null)
            return chatGpt?.preflight(key) ?: throw AiCoachFailure(AiCoachError.ChatGptLogin)
        }
        val usage = requireFreeAccount(key, onUsage)
        if (!debugReplay) return catalog.workoutRoute(key, selection(), usage).also { requireQuota(it, usage) }
        val selection = selection()
        if (selection != null) return catalog.verify(key, selection).also { requireQuota(it, usage) }
        requireQuota(route, usage)
        check(BuildConfig.DEBUG && syntheticValidation)
        val path = "models/" + route.model + "/endpoints"
        val listing = transport.request(path).obj("data")
        val endpoint = listing?.array("endpoints").objects().filter {
            val tag = it.text("tag").orEmpty()
            tag == route.providerTag || tag.startsWith(route.providerTag + "/")
        }.singleOrNull() ?: throw AiCoachFailure(AiCoachError.FreeUnavailable)
        if (!route.model.endsWith(":free") || listing?.text("id") != route.model ||
            endpoint.text("tag") != route.providerTag || endpoint.text("provider_name") != route.providerName ||
            endpoint.text("model_id") != route.model ||
            endpoint.text("name") != route.providerName + " | " + route.revision + ":free" ||
            endpoint.get("status")?.number()?.signum() != 0 ||
            !AiCoachModelPolicy.isFree(endpoint.obj("pricing")) ||
            AiCoachModelPolicy.requiredParameters.any { field -> endpoint.array("supported_parameters")?.any {
                it.isJsonPrimitive && it.asJsonPrimitive.isString && it.asString == field
            } != true }
        ) throw AiCoachFailure(AiCoachError.FreeUnavailable)
        val checkedAt = now()
        AiCoachModelPolicy.requireActive(endpoint, checkedAt)
        AiCoachModelPolicy.requireActive(listing, checkedAt)
        val context = minOf(route.contextLimit, endpoint.positiveInt("context_length")
            ?: throw AiCoachFailure(AiCoachError.FreeUnavailable))
        val output = endpoint.positiveInt("max_completion_tokens")
            ?: throw AiCoachFailure(AiCoachError.FreeUnavailable)
        if (output < AiCoachModelPolicy.MAX_COMPLETION_TOKENS || context <= AiCoachModelPolicy.MAX_COMPLETION_TOKENS) {
            throw AiCoachFailure(AiCoachError.FreeUnavailable)
        }

        // This catalogue incorporates the user's settings at model level. OpenRouter also applies
        // account and workspace rules to the pinned provider when routing the generation.
        val models = transport.request("models/user", key).array("data")
            ?: throw AiCoachFailure(AiCoachError.InvalidResponse)
        val model = models.objects().singleOrNull { it.text("id") == route.model }
            ?: throw AiCoachFailure(AiCoachError.PrivacyUnavailable)
        if (model.text("canonical_slug") != route.revision || !AiCoachModelPolicy.isFree(model.obj("pricing"))) {
            throw AiCoachFailure(AiCoachError.FreeUnavailable)
        }
        AiCoachModelPolicy.requireActive(model, checkedAt)
        val promptLimit = context - AiCoachModelPolicy.MAX_COMPLETION_TOKENS
        val maxPrompt = endpoint.get("max_prompt_tokens")?.takeUnless { it.isJsonNull }?.let {
            endpoint.positiveInt("max_prompt_tokens") ?: throw AiCoachFailure(AiCoachError.FreeUnavailable)
        } ?: promptLimit
        return route.copy(contextLimit = context, promptLimit = minOf(promptLimit, maxPrompt))
    }

    override suspend fun evaluate(
        key: String, route: AiCoachRoute, input: AiCoachVerifiedInput, prompt: String,
        report: (AiCoachEvaluationEvent) -> Unit,
        beforePost: () -> Unit
    ): AiCoachReply {
        val transfer = if (usesWorkoutTransfer(route)) AiWorkoutTransfer.coach(input.payload.json, input.customExerciseMetadata) else null
        val instructions = if (transfer == null) prompt else prompt + "\n" + AiWorkoutTransfer.INSTRUCTIONS.trim()
        val (message, model) = completedGeneration(key, route, request(
            route, instructions, transfer?.json ?: input.payload.json, JsonParser.parseString(COACH_SCHEMA).asJsonObject,
            input.consideration?.message(transfer?.axis)
        ), report, beforePost)
        val content = message.get("content")
        if (content != null && !content.isJsonNull && message.text("content") == null) {
            throw AiCoachFailure(AiCoachError.AnswerInvalid)
        }
        val assessment = AiCoachResponsePolicy.parse(message.text("content"))
        report(AiCoachEvaluationEvent(AiCoachEvaluationStep.InsightExtracted))
        return AiCoachReply(transfer?.axis?.restore(assessment) ?: assessment, model, route.providerName)
    }

    internal suspend fun plan(
        key: String, route: AiCoachRoute, user: String, requestId: String, prompt: String, responseFormat: JsonObject,
        consideration: AiRequestConsideration? = null,
        onModel: (String) -> Unit = {},
        beforePost: () -> Unit
    ): AiPlanAnswer {
        val transfer = if (usesWorkoutTransfer(route)) AiWorkoutTransfer.plan(user) else null
        val instructions = if (transfer == null) prompt else prompt + "\n" + AiWorkoutTransfer.INSTRUCTIONS.trim()
        val schema = responseFormat.obj("json_schema")?.obj("schema")
            ?: throw AiCoachFailure(AiCoachError.InputRejected)
        val body = request(route, instructions, transfer?.json ?: user, schema, consideration?.message(transfer?.axis))
        val (message, actualModel) = completedGeneration(key, route, body, {}, beforePost)
        val content = message.text("content")?.takeIf { it.isNotBlank() } ?: throw AiCoachFailure(AiCoachError.AnswerEmpty)
        val answer = AiPlanWire.answer(content, requestId)
        onModel(actualModel)
        return transfer?.axis?.restore(answer) ?: answer
    }

    internal suspend fun program(
        key: String, route: AiCoachRoute, user: String, requestId: String,
        prompt: String, schema: JsonObject, mode: com.training.trackplanner.data.AiProgramMode, commandLimit: Int,
        consideration: AiRequestConsideration?, onModel: (String) -> Unit,
        beforePost: () -> Unit, onValidating: () -> Unit
    ): List<AiPlanAnswer> {
        if (!route.workoutApproved) throw AiCoachFailure(AiCoachError.PrivacyUnavailable)
        val transfer = AiWorkoutTransfer.program(user)
        val output = minOf(route.maximumOutput,
            if (commandLimit > 120 || mode.maximumCandidates > 1) 32_768 else 16_384)
        val programRoute = route.copy(completionLimit = output,
            promptLimit = minOf(route.promptLimit, route.contextLimit - output))
        val body = request(programRoute, prompt + "\n" + AiWorkoutTransfer.INSTRUCTIONS.trim(),
            transfer.json, schema, consideration?.message(transfer.axis))
        // The transport verifies the original route again. The larger output budget is
        // bounded by the same endpoint's published context and completion capacity.
        if (body.toString().toByteArray(Charsets.UTF_8).size > programRoute.promptLimit)
            throw AiCoachFailure(if (route.selection.isChatGpt) AiCoachError.ChatGptContext else AiCoachError.ModelContext)
        val (message, model) = completedGeneration(key, route, body, {}, beforePost)
        onValidating()
        val content = message.text("content")?.takeIf { it.isNotBlank() }
            ?: throw AiCoachFailure(AiCoachError.AnswerEmpty)
        val answers = AiPlanWire.programAnswers(content, requestId, mode.maximumCandidates, commandLimit)
            .map(transfer.axis::restore)
        onModel(model)
        return answers
    }

    private fun usesWorkoutTransfer(route: AiCoachRoute): Boolean {
        if (route.workoutApproved) return true
        if (debugReplay && selection() == null) return false
        throw AiCoachFailure(AiCoachError.StrictFreeUnavailable)
    }

    internal suspend fun testSynthetic(
        key: String, route: AiCoachRoute, system: String, user: String,
        report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit
    ): String {
        check(BuildConfig.DEBUG && syntheticValidation)
        val (message, _) = completedGeneration(key, route, messageRequest(route, system, user, null), report, beforePost)
        return message.text("content")?.takeIf { it.isNotBlank() } ?: throw AiCoachFailure(AiCoachError.AnswerEmpty)
    }

    suspend fun runFixture(
        key: String, candidate: AiModelSelection, fixture: AiModelFixture, assets: android.content.res.AssetManager,
        report: (AiCoachEvaluationEvent) -> Unit, verifySession: () -> Unit
    ): AiModelTestReceipt {
        check(BuildConfig.DEBUG)
        val accountUsage = requireFreeAccount(key) {}
        val route = catalog.verify(key, candidate)
        requireQuota(route, accountUsage)
        val sample = fixture.load(assets)
        val started = android.os.SystemClock.elapsedRealtime()
        var tokens: Triple<Int?, Int?, Int?> = Triple(null, null, null)
        val (message, _) = completedGeneration(key, route, request(route, sample.system, sample.user, sample.schema),
            report, verifySession, fixture = true, usage = {
                tokens = Triple(it?.positiveInt("prompt_tokens"), it?.positiveInt("completion_tokens"),
                    it?.obj("completion_tokens_details")?.positiveInt("reasoning_tokens"))
            })
        fixture.validate(message.text("content"), sample)
        report(AiCoachEvaluationEvent(AiCoachEvaluationStep.InsightExtracted))
        return AiModelTestReceipt(fixture, android.os.SystemClock.elapsedRealtime() - started,
            tokens.first, tokens.second, tokens.third)
    }

    private suspend fun completedGeneration(
        key: String, route: AiCoachRoute, body: JsonObject,
        report: (AiCoachEvaluationEvent) -> Unit, beforePost: () -> Unit,
        fixture: Boolean = false, usage: (JsonObject?) -> Unit = {}
    ): Pair<JsonObject, String> {
        // Direct ChatGPT plan requests have no OpenRouter key or routing fallback.
        if (key.startsWith(CHATGPT_HANDLE) || route.selection.isChatGpt) {
            if (!key.startsWith(CHATGPT_HANDLE) || !route.selection.isChatGpt || fixture || debugReplay)
                throw AiCoachFailure(AiCoachError.ChatGptPermission)
            val result = chatGpt?.generate(key, route, body, beforePost) ?: throw AiCoachFailure(AiCoachError.ChatGptLogin)
            report(AiCoachEvaluationEvent(AiCoachEvaluationStep.ResponseReceived))
            return result
        }
        val preference = selection()
        if (!fixture && !debugReplay && !route.workoutApproved) throw AiCoachFailure(AiCoachError.StrictFreeUnavailable)
        if (route.workoutApproved) {
            val pinned = preference?.takeIf { it.allowsWorkoutData() }
            if ((route.automatic && pinned != null) ||
                (!route.automatic && route.selection.allowsWorkoutData() && route.selection != pinned)) {
                throw AiCoachFailure(AiCoachError.ModelSelectionRequired)
            }
            // Repeat the policy check after local input collection and before any inference POST.
            requireQuota(route, requireFreeAccount(key) {})
            if (catalog.verifyWorkout(key, route.selection).copy(automatic = route.automatic) != route) {
                throw AiCoachFailure(AiCoachError.StrictFreeUnavailable)
            }
        }
        if (fixture && route.selection != preference) throw AiCoachFailure(AiCoachError.ModelSelectionRequired)
        // With no exact on-device tokenizer, the entire serialized text (including its envelope)
        // is a conservative budget for this byte-fallback tokenizer. The output budget is reserved separately.
        if (body.toString().toByteArray(Charsets.UTF_8).size > route.promptLimit) {
            throw AiCoachFailure(AiCoachError.ModelContext)
        }
        val response = try {
            transport.request(
                "chat/completions", key, body,
                onStatus = { report(AiCoachEvaluationEvent(AiCoachEvaluationStep.HttpStatus, httpStatus = it)) },
                beforePost = {
                    if (selection() != preference) throw AiCoachFailure(AiCoachError.ModelSelectionRequired)
                    beforePost()
                }
            )
        } catch (failure: AiCoachFailure) {
            if (route.automatic && route.workoutApproved) catalog.providerFailure(route.selection, failure)
            throw failure
        }
        val id = response.text("id")?.takeIf(::isGenerationId)
        report(AiCoachEvaluationEvent(AiCoachEvaluationStep.ResponseReceived, generationId = id))
        if (response.get("error")?.isJsonNull == false) throw AiCoachFailure(AiCoachError.ServiceError)

        val model = response.text("model")
        if (response.text("provider") != route.providerName ||
            model == null || model !in setOf(route.model, route.revision + if (route.model.endsWith(":free")) ":free" else "")
        ) throw AiCoachFailure(AiCoachError.RouteMismatch)
        report(AiCoachEvaluationEvent(AiCoachEvaluationStep.RouteVerified, route = route))

        val choices = response.array("choices") ?: throw AiCoachFailure(AiCoachError.InvalidResponse)
        val choice = choices.singleOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
            ?: throw AiCoachFailure(AiCoachError.InvalidResponse)
        val finish = when (choice.text("finish_reason")) {
            "stop" -> AiCoachFinish.Stop
            "length" -> AiCoachFinish.Length
            "content_filter" -> AiCoachFinish.Filtered
            "error" -> AiCoachFinish.Error
            null -> AiCoachFinish.Missing
            else -> AiCoachFinish.Other
        }
        report(AiCoachEvaluationEvent(AiCoachEvaluationStep.ResponseFinished, finish = finish))
        if (choice.get("error")?.isJsonNull == false || finish == AiCoachFinish.Error) {
            throw AiCoachFailure(AiCoachError.ServiceError)
        }
        if (finish != AiCoachFinish.Stop && finish != AiCoachFinish.Length) {
            throw AiCoachFailure(AiCoachError.AnswerIncomplete)
        }
        verifyBilling(key, id, response.obj("usage"))
        usage(response.obj("usage"))
        report(AiCoachEvaluationEvent(AiCoachEvaluationStep.BillingVerified))
        if (finish == AiCoachFinish.Length) throw AiCoachFailure(AiCoachError.AnswerTruncated)
        val message = choice.obj("message") ?: throw AiCoachFailure(AiCoachError.InvalidResponse)
        return message to model
    }

    private suspend fun verifyBilling(key: String, id: String?, usage: JsonObject?) {
        val cost = usage?.get("cost")?.takeUnless { it.isJsonNull }
        val byok = usage?.get("is_byok")?.takeUnless { it.isJsonNull }
        if ((cost != null && cost.number()?.signum() != 0) ||
            (byok != null && usage?.bool("is_byok") != false)
        ) throw AiCoachFailure(AiCoachError.BillingUnverified)
        if (cost != null && byok != null) return

        // Chat usage can omit BYOK. Verify the same generation using the documented metadata API.
        if (id == null) throw AiCoachFailure(AiCoachError.BillingUnverified)
        val metadata = try {
            transport.request("generation?id=$id", key).obj("data")
        } catch (failure: AiCoachFailure) {
            throw AiCoachFailure(AiCoachError.BillingUnverified, failure.httpStatus, failure.networkCause)
        }
        if (metadata?.text("id") != id || metadata.get("total_cost")?.number()?.signum() != 0 ||
            metadata.bool("is_byok") != false
        ) throw AiCoachFailure(AiCoachError.BillingUnverified)
    }

    private fun request(
        route: AiCoachRoute, system: String, user: String, schema: JsonObject, consideration: String? = null
    ): JsonObject {
        val instructions = if (consideration == null) system else system + "\n" + AiRequestConsideration.INSTRUCTIONS
        return messageRequest(route, "$instructions\nReturn one JSON object conforming to this schema: $schema",
            user, schema, consideration)
    }

    private fun messageRequest(
        route: AiCoachRoute, system: String, user: String, schema: JsonObject?, consideration: String? = null
    ) = JsonObject().apply {
        addProperty("model", route.model)
        addProperty("stream", false)
        if (route.temperature) addProperty("temperature", 0.2)
        addProperty("max_tokens", route.completionLimit)
        if (route.reasoning) add("reasoning", JsonObject().apply {
            val budget = AiCoachModelPolicy.reasoningBudget(route.selection)
            if (budget == null) addProperty("effort", "low") else addProperty("max_tokens", budget)
        })
        add("provider", JsonObject().apply {
            add("only", JsonArray().apply { add(route.providerTag) })
            addProperty("allow_fallbacks", false)
            addProperty("require_parameters", true)
            if (route.workoutApproved) {
                val optedInRoute = AiCoachPrivacyPolicy.requiresTrainingConsent(route.selection)
                addProperty("data_collection", if (optedInRoute) "allow" else "deny")
                if (route.requireZdr) addProperty("zdr", true)
            }
            add("max_price", JsonObject().apply {
                listOf("prompt", "completion", "request", "image").forEach { addProperty(it, 0) }
            })
        })
        add("response_format", JsonObject().apply {
            if (route.strictJson && schema != null) {
                addProperty("type", "json_schema")
                add("json_schema", JsonObject().apply {
                    addProperty("name", "workout_response")
                    addProperty("strict", true)
                    add("schema", schema)
                })
            } else addProperty("type", "json_object")
        })
        add("messages", JsonArray().apply {
            val messages = buildList {
                add("system" to system)
                add("user" to user)
                consideration?.let { add("user" to it) }
            }
            for ((role, content) in messages) {
                add(JsonObject().apply {
                    addProperty("role", role)
                    addProperty("content", content)
                })
            }
        })
    }

    private companion object {
        const val COACH_SCHEMA = """{"type":"object","additionalProperties":false,"required":["diagnosis","improvement"],
          "properties":{"diagnosis":{"type":"array","items":{"type":"string"}},
          "improvement":{"type":"array","items":{"type":"string"}}}}"""
    }
}

internal fun JsonObject.positiveInt(name: String): Int? = get(name)?.number()
    ?.let { runCatching { it.intValueExact() }.getOrNull() }?.takeIf { it > 0 }

private val generationIdPattern = Regex("gen-[A-Za-z0-9_-]{1,128}")

private fun isGenerationId(value: String): Boolean = generationIdPattern.matches(value)

private fun JsonArray?.objects(): List<JsonObject> =
    this?.mapNotNull { it.takeIf { element -> element.isJsonObject }?.asJsonObject }.orEmpty()
