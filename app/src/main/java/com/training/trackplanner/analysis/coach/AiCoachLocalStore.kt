package com.training.trackplanner.analysis.coach

import android.content.Context
import android.util.AtomicFile
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.analysis.insight.insightDate
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import com.training.trackplanner.data.CloudSessionCipher
import java.io.File
import java.io.FileNotFoundException

internal class AiCoachLocalStore(
    private val dir: File,
    private val cipher: CloudSessionCipher,
    private val chatCipher: CloudSessionCipher = cipher
) {
    constructor(context: Context) : this(
        File(context.noBackupFilesDir, "ai-coach-v1"),
        AndroidKeystoreSessionCipher("whatyougottado.ai-coach.aesgcm.v1", "whatyougottado/ai-coach/v1"),
        AndroidKeystoreSessionCipher("whatyougottado.chatgpt.aesgcm.v1", "whatyougottado/chatgpt/v1")
    )

    private companion object {
        val lock = Any()
    }

    val chatGpt = ChatGptClient(
        load = {
            synchronized(lock) {
                val saved = read("chatgpt-v1")
                if (saved == null) JsonObject()
                else try {
                    checkNotNull(jsonObject(chatCipher.decrypt(saved)))
                } catch (_: Exception) {
                    // An unreadable selection must never switch a request to another service.
                    throw AiCoachFailure(AiCoachError.Storage)
                }
            }
        },
        save = { session ->
            synchronized(lock) {
                write("chatgpt-v1", chatCipher.encrypt(session.toString()))
            }
        }
    )

    fun activeKey(): String? = chatGpt.activeKey(::key)

    fun requestKey(): String? = activeKey() ?: if (chatGpt.status().chat)
        throw AiCoachFailure(AiCoachError.ChatGptLogin) else null

    fun key(): String? = synchronized(lock) {
        val encrypted = read("key") ?: return@synchronized null
        // Invalidated Keystore entries must reconnect. Neither ciphertext nor cleartext is logged.
        runCatching { cipher.decrypt(encrypted) }.getOrNull()?.takeIf(::isOpenRouterKey)
    }

    fun connect(key: String) = synchronized(lock) {
        if (!isOpenRouterKey(key)) throw AiCoachFailure(AiCoachError.AuthKeyResponse)
        if (this.key() != key) clearWorkoutConsents()
        try {
            write("key", cipher.encrypt(key))
        } catch (_: Exception) {
            throw AiCoachFailure(AiCoachError.AuthKeyStorage)
        }
        if (runCatching { key() }.getOrNull() != key) {
            runCatching { remove("key") }
            throw AiCoachFailure(AiCoachError.AuthKeyReadback)
        }
    }

    fun disconnect() = synchronized(lock) {
        remove("key")
        clearWorkoutConsents()
        remove("model-tests")
    }

    private fun clearWorkoutConsents() {
        remove("consent")
        remove("plan-consent")
        remove("program-consent")
    }

    fun selection(): AiModelSelection? = synchronized(lock) {
        val value = read("model-selection")?.let(::jsonObject) ?: return@synchronized null
        // Old choices predate automatic routing. A new explicit pin still wins.
        if (value.text("mode") != "manual-v2") return@synchronized null
        runCatching {
            AiModelSelection(checkNotNull(value.text("model")), checkNotNull(value.text("revision")),
                checkNotNull(value.text("providerTag")), checkNotNull(value.text("providerName")))
        }.getOrNull()
    }

    fun select(selection: AiModelSelection?) = synchronized(lock) {
        if (selection() == selection) return@synchronized
        clearWorkoutConsents()
        if (selection == null) {
            remove("model-selection")
            return@synchronized
        }
        write("model-selection", JsonObject().apply {
            addProperty("mode", "manual-v2")
            addProperty("model", selection.model)
            addProperty("revision", selection.revision)
            addProperty("providerTag", selection.providerTag)
            addProperty("providerName", selection.providerName)
        }.toString())
    }

    fun fixtureSuccesses(selection: AiModelSelection): Set<AiModelFixture> = synchronized(lock) {
        val stored = read("model-tests")?.let(::jsonObject)?.array(selection.id)
        AiModelFixture.entries.filter { fixture -> stored?.any {
            it.isJsonPrimitive && it.asJsonPrimitive.isString && it.asString == fixture.name
        } == true }.toSet()
    }

    fun recordFixtureSuccess(selection: AiModelSelection, fixture: AiModelFixture) = synchronized(lock) {
        if (selection() != selection) return@synchronized
        val stored = read("model-tests")?.let(::jsonObject) ?: JsonObject()
        if (stored.size() >= 32 && stored.get(selection.id) == null) stored.remove(stored.keySet().first())
        val tests = fixtureSuccesses(selection) + fixture
        stored.add(selection.id, JsonArray().apply { tests.forEach { add(it.name) } })
        write("model-tests", stored.toString())
    }

    fun hasConsent(route: AiModelSelection? = null): Boolean = hasRouteConsent("consent", route)
    fun hasPlanConsent(route: AiModelSelection? = null): Boolean = hasRouteConsent("plan-consent", route)
    fun setConsent(granted: Boolean, route: AiModelSelection? = null) = setRouteConsent("consent", granted, route)
    fun setPlanConsent(granted: Boolean, route: AiModelSelection? = null) = setRouteConsent("plan-consent", granted, route)

    fun hasProgramConsent(route: AiModelSelection): Boolean = hasRouteConsent("program-consent", route)
    fun setProgramConsent(granted: Boolean, route: AiModelSelection? = null) = setRouteConsent("program-consent", granted, route)

    fun hasStoredPlanConsent(): Boolean = synchronized(lock) {
        read("plan-consent") != null
    }

    private fun matchesPreference(route: AiModelSelection?): Boolean {
        if (route?.isChatGpt == true) {
            return activeKey() == CHATGPT_HANDLE + route.providerTag.substringAfter('/')
        }
        if (chatGpt.status().chat) return false
        val manual = selection()?.takeIf { it.allowsWorkoutData() }
        return route == null || manual == null || route == manual
    }

    private fun hasRouteConsent(file: String, route: AiModelSelection?): Boolean = synchronized(lock) {
        if (!matchesPreference(route)) return@synchronized false
        val saved = read(file) ?: return@synchronized false
        if (route == null) return@synchronized saved == AiCoachPrivacyPolicy.CONSENT_VERSION
        jsonObject(saved)?.text(route.id) == AiCoachPrivacyPolicy.consentBinding(route)
    }

    private fun setRouteConsent(file: String, granted: Boolean, route: AiModelSelection?) = synchronized(lock) {
        if (!granted) remove(file)
        else {
            if (!matchesPreference(route)) throw AiCoachFailure(AiCoachError.ModelSelectionRequired)
            if (route == null) write(file, AiCoachPrivacyPolicy.CONSENT_VERSION)
            else {
                // Keep separate opt-ins across rotations. Withdrawal clears this entire purpose.
                val saved = read(file)?.let(::jsonObject) ?: JsonObject()
                if (saved.size() >= 16 && !saved.has(route.id)) saved.remove(saved.keySet().first())
                saved.addProperty(route.id, AiCoachPrivacyPolicy.consentBinding(route))
                write(file, saved.toString())
            }
        }
    }

    fun result(): AiCoachResult? = synchronized(lock) {
        val data = read("result")?.let(::jsonObject) ?: return@synchronized null
        runCatching {
            val liquid = AiCoachPrivacyPolicy.liquidRoute
            val cutoff = checkNotNull(data.text("cutoff"))
            val model = checkNotNull(data.text("model"))
            val provider = checkNotNull(data.text("provider"))
            val assessment = AiCoachResponsePolicy.read(data)
            val axis = if (model == liquid.model && provider == liquid.providerName && data.bool("workoutDatesRestored") != true) {
                insightDate(cutoff)?.let { AiWorkoutTransfer.Axis(it) }
            } else null
            AiCoachResult(
                assessment = axis?.restore(assessment) ?: assessment,
                timeMillis = data.get("timeMillis").asLong,
                domain = AiInsightDomain.valueOf(checkNotNull(data.text("domain"))),
                cutoff = cutoff,
                model = model,
                provider = provider,
                promptVersion = checkNotNull(data.text("promptVersion")),
                engineVersion = checkNotNull(data.text("engineVersion")),
                fingerprint = checkNotNull(data.text("fingerprint")),
                validation = checkNotNull(data.text("validation")),
                dataRevision = data.text("dataRevision")
            )
        }.getOrNull()
    }

    fun save(result: AiCoachResult) = synchronized(lock) {
        val data = JsonObject().apply {
            when (val assessment = result.assessment) {
                is AiCoachAssessment.Paragraph -> addProperty("insight", assessment.text)
                is AiCoachAssessment.Sections -> {
                    add("diagnosis", JsonArray().apply { assessment.diagnosis.forEach { add(it) } })
                    add("improvement", JsonArray().apply { assessment.improvement.forEach { add(it) } })
                }
            }
            addProperty("timeMillis", result.timeMillis)
            addProperty("domain", result.domain.name)
            addProperty("cutoff", result.cutoff)
            addProperty("model", result.model)
            addProperty("provider", result.provider)
            addProperty("promptVersion", result.promptVersion)
            addProperty("engineVersion", result.engineVersion)
            addProperty("fingerprint", result.fingerprint)
            addProperty("validation", result.validation)
            addProperty("dataRevision", result.dataRevision)
            addProperty("workoutDatesRestored", true)
        }
        write("result", data.toString())
    }

    fun deleteResult() = synchronized(lock) { remove("result") }

    private fun file(name: String) = AtomicFile(File(dir, name))

    private fun read(name: String): String? = try {
        file(name).openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (missing: FileNotFoundException) {
        if (File(dir, name).exists()) throw missing
        null
    }

    private fun write(name: String, value: String) {
        val target = file(name)
        val stream = target.startWrite()
        try {
            stream.write(value.toByteArray(Charsets.UTF_8))
            target.finishWrite(stream)
        } catch (error: Exception) {
            target.failWrite(stream)
            throw error
        }
    }

    private fun remove(name: String) {
        file(name).delete()
        check(!File(dir, name).exists())
    }
}

internal fun isOpenRouterKey(value: String) = value.matches(Regex("sk-or-v1-[A-Za-z0-9_-]{16,128}"))
