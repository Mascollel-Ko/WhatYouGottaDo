package com.training.trackplanner.analysis.coach

import android.content.Context
import android.util.AtomicFile
import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightDomain
import com.training.trackplanner.data.AndroidKeystoreSessionCipher
import com.training.trackplanner.data.CloudSessionCipher
import java.io.File
import java.io.FileNotFoundException
import java.time.LocalDate

internal class AiCoachLocalStore(
    private val dir: File,
    private val cipher: CloudSessionCipher
) {
    constructor(context: Context) : this(
        File(context.noBackupFilesDir, "ai-coach-v1"),
        AndroidKeystoreSessionCipher("whatyougottado.ai-coach.aesgcm.v1", "whatyougottado/ai-coach/v1")
    )

    private companion object {
        val lock = Any()
        const val DAILY_LIMIT = 2
    }

    fun key(): String? = synchronized(lock) {
        val encrypted = read("key") ?: return@synchronized null
        // Invalidated Keystore entries must reconnect. Neither ciphertext nor cleartext is logged.
        runCatching { cipher.decrypt(encrypted) }.getOrNull()?.takeIf(::isOpenRouterKey)
    }

    fun connect(key: String) = synchronized(lock) {
        if (!isOpenRouterKey(key)) throw AiCoachFailure(AiCoachError.AuthKeyResponse)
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
        remove("consent")
    }

    fun hasConsent(): Boolean = synchronized(lock) { read("consent") == AiCoachPrivacyPolicy.CONSENT_VERSION }

    fun setConsent(granted: Boolean) = synchronized(lock) {
        if (granted) write("consent", AiCoachPrivacyPolicy.CONSENT_VERSION) else remove("consent")
    }

    fun remaining(today: LocalDate): Int = synchronized(lock) { DAILY_LIMIT - used(today) }

    fun reserve(today: LocalDate): Boolean = synchronized(lock) {
        val current = used(today)
        if (current >= DAILY_LIMIT) return@synchronized false
        write("quota", "$today/" + (current + 1))
        true
    }

    private fun used(today: LocalDate): Int {
        val fields = read("quota")?.split("/") ?: return 0
        val previous = fields.firstOrNull()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return DAILY_LIMIT
        val count = fields.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..DAILY_LIMIT } ?: return DAILY_LIMIT
        return when {
            previous < today -> 0
            previous > today -> DAILY_LIMIT
            else -> count
        }
    }

    fun result(): AiCoachResult? = synchronized(lock) {
        val data = read("result")?.let(::jsonObject) ?: return@synchronized null
        runCatching {
            AiCoachResult(
                insight = checkNotNull(data.text("insight")),
                timeMillis = data.get("timeMillis").asLong,
                domain = AiInsightDomain.valueOf(checkNotNull(data.text("domain"))),
                cutoff = checkNotNull(data.text("cutoff")),
                model = checkNotNull(data.text("model")),
                provider = checkNotNull(data.text("provider")),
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
            addProperty("insight", result.insight)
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
