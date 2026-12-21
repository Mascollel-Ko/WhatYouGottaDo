package com.training.trackplanner.analysis.coach

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.training.trackplanner.R
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.Instant
import java.util.Locale

/** Test-only. This activity has no access to the workout repository or plan mutation APIs. */
internal class AiCoachDiagnosticActivity : ComponentActivity() {
    private val running = mutableStateOf(false)
    private val lines = mutableStateOf<List<String>>(emptyList())
    private val korean get() = resources.configuration.locales[0].language != "en"

    private fun label(ko: String, en: String) = if (korean) ko else en

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    Column(
                        Modifier.safeDrawingPadding().fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(label("OpenRouter 합성 진단", "OpenRouter synthetic diagnostic"),
                            style = MaterialTheme.typography.titleLarge)
                        Text(label(
                            "분석 탭에서 연결한 OpenRouter 계정을 사용합니다. 요청에는 앱에 포함된 합성 자료만 들어갑니다.",
                            "Uses the OpenRouter account linked in Analysis. Requests contain only bundled synthetic data."
                        ))
                        OutlinedButton(enabled = !running.value, onClick = { runCheck(null) }) {
                            Text(label("연결·무료 잔여량 확인", "Check connection and free quota"))
                        }
                        DiagnosticFixture.entries.forEach { fixture ->
                            OutlinedButton(enabled = !running.value, onClick = { runCheck(fixture) }) {
                                Text(when (fixture) {
                                    DiagnosticFixture.Short -> label("짧은 합성 요청", "Short synthetic request")
                                    DiagnosticFixture.Plan -> label("압축된 28일 합성 계획 요청", "Packed 28-day synthetic plan")
                                })
                            }
                        }
                        var format by rememberSaveable { mutableStateOf(AiModelFixture.Timeline) }
                        OutlinedButton(enabled = !running.value, onClick = { runSelectedFixture(AiModelFixture.Short) }) {
                            Text(stringResource(R.string.ai_model_short))
                        }
                        val label = when (format) {
                            AiModelFixture.Raw -> R.string.ai_model_raw
                            AiModelFixture.Profiles -> R.string.ai_model_profiles
                            AiModelFixture.Columns -> R.string.ai_model_columns
                            else -> R.string.ai_model_timeline
                        }
                        Text(stringResource(R.string.ai_model_format, stringResource(label)))
                        TextButton(enabled = !running.value, onClick = {
                            val formats = AiModelFixture.entries.drop(1)
                            format = formats[(formats.indexOf(format) + 1) % formats.size]
                        }) { Text(stringResource(R.string.ai_model_change_format)) }
                        OutlinedButton(enabled = !running.value, onClick = { runSelectedFixture(format) }) {
                            Text(stringResource(R.string.ai_model_full))
                        }
                        if (running.value) Text(label("확인 중…", "Checking…"))
                        if (lines.value.isNotEmpty()) {
                            OutlinedButton(onClick = {
                                getSystemService(ClipboardManager::class.java)
                                    .setPrimaryClip(ClipData.newPlainText("OpenRouter diagnostic", lines.value.joinToString("\n\n")))
                            }) { Text(label("진단 결과 복사", "Copy diagnostic result")) }
                            SelectionContainer {
                                Text(lines.value.joinToString("\n\n"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun runSelectedFixture(fixture: AiModelFixture) = runDiagnostic {
        val store = AiCoachLocalStore(applicationContext)
        val key = store.key() ?: throw AiCoachFailure(AiCoachError.Account)
        val selected = store.selection() ?: AiCoachModelPolicy.route.selection
        val events = mutableListOf<AiCoachEvaluationEvent>()
        val remote = OpenRouterAiCoach(selected = { selected })
        try {
            val result = remote.runFixture(key, selected, fixture, assets, events::add) {
                if (store.key() != key) throw AiCoachFailure(AiCoachError.Account)
            }
            listOf(selected.model, fixture.name, result.toString()) + events.map { it.label() }
        } catch (failure: AiCoachFailure) {
            listOf(selected.model, fixture.name, failure.error.name) + events.map { it.label() }
        }
    }

    private fun runCheck(fixture: DiagnosticFixture?) = runDiagnostic { diagnose(fixture) }

    private fun runDiagnostic(check: suspend () -> List<String>) {
        if (running.value) return
        running.value = true
        lines.value = emptyList()
        lifecycleScope.launch {
            try {
                lines.value = withContext(Dispatchers.IO) { check() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                lines.value = listOf(label("진단 자료를 읽지 못했습니다.", "Could not read the diagnostic data."))
            } finally {
                running.value = false
            }
        }
    }

    private suspend fun diagnose(fixture: DiagnosticFixture?): List<String> {
        val store = AiCoachLocalStore(applicationContext)
        val key = store.key() ?: return listOf(label(
            "저장된 OpenRouter 키 없음. 분석 탭 → AI 운동 평가받기 → OpenRouter 계정 연결에서 Google로 로그인해 주세요.",
            "No saved OpenRouter key. In Analysis, request a workout assessment and connect using Google."
        ))
        val records = mutableListOf("UTC ${Instant.now()} · ${fixture?.id ?: "account"}")
        var submitted = false
        val comparison = runCatching {
            assets.open("ai-diagnostic/account-reference.local.json").bufferedReader().use { jsonObject(it.readText()) }
        }.getOrNull()
        val http = AiCoachHttpsTransport { failure ->
            val headers = failure.headers.mapNotNull { (name, value) ->
                value.takeIf { it.length <= 128 && it.matches(Regex("[A-Za-z0-9 ,:+-]+")) }?.let { "$name: $it" }
            }
            records += listOf(
                "${failure.path} · HTTP ${failure.status}",
                headers.joinToString("\n"),
                redactedDiagnosticError(failure.body, key)
                    ?: label("표시 가능한 JSON 오류 본문 없음", "No displayable JSON error body")
            ).filter(String::isNotBlank).joinToString("\n")
        }
        val traced = object : AiCoachTransport {
            override suspend fun request(
                path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
            ): JsonObject {
                val start = SystemClock.elapsedRealtime()
                val route = path.substringBefore('?')
                val response = http.request(path, key, body, onStatus = { status ->
                    records += "$route · HTTP $status · ${SystemClock.elapsedRealtime() - start} ms"
                    onStatus(status)
                }, beforePost = {
                    beforePost()
                    if (route == "chat/completions") submitted = true
                })
                if (route == "key") response.obj("data")?.let { account ->
                    val usage = freeModelDailyRequests(account)
                    records += listOf(
                        label("저장 키 · OpenRouter 인증 성공", "Saved key · OpenRouter authentication succeeded"),
                        "Free plan · ${account.bool("is_free_tier") ?: "unknown"}",
                        if (usage == null) label("무료 잔여량 미제공", "Free quota unavailable")
                        else label("무료 잔여 ${usage.remaining}/${usage.limit} · 사용 ${usage.used}",
                            "Free remaining ${usage.remaining}/${usage.limit} · used ${usage.used}"),
                        label("개발용 키 계정 대조", "Development key account comparison") + " · " +
                            when (compareCreator(comparison, account)) {
                                AccountMatch.Same -> label("동일 개인 계정", "Same personal account")
                                AccountMatch.Different -> label("다른 발급 계정", "Different creator account")
                                AccountMatch.Organisation -> label("발급자는 동일 · 조직 할당량은 비교 불가",
                                    "Same creator · organisation quota not comparable")
                                AccountMatch.Unknown -> label("확인 불가", "Unknown")
                            }
                    ).joinToString("\n")
                }
                if (route == "chat/completions") {
                    val usage = response.obj("usage")
                    fun field(name: String) = response.text(name)
                        ?.takeIf { it.length <= 120 && it.matches(Regex("[A-Za-z0-9 ._/:+-]+")) } ?: "unreported"
                    records += "Model · ${field("model")}\nProvider · ${field("provider")}" +
                        "\nInput/output tokens · ${usage?.get("prompt_tokens")?.number() ?: "unreported"}/" +
                        "${usage?.get("completion_tokens")?.number() ?: "unreported"}" +
                        "\nUsage cost USD · ${usage?.get("cost")?.number() ?: "unreported"}" +
                        "\nBYOK · ${usage?.bool("is_byok") ?: "unreported"}"
                }
                return response
            }
        }
        val remote = OpenRouterAiCoach(traced, syntheticValidation = true)
        try {
            if (fixture == null) {
                remote.freeUsage(key)
            } else {
                val raw = assets.open("ai-diagnostic/${fixture.id}.json").use { it.readBytes() }
                check(sha256(raw) == fixture.sha256)
                val messages = checkNotNull(jsonObject(String(raw, Charsets.UTF_8))?.array("messages"))
                val system = checkNotNull(messages[0].asJsonObject.text("content"))
                val user = checkNotNull(messages[1].asJsonObject.text("content"))
                records += "Fixture · ${fixture.id} · ${fixture.sha256.take(12)} · ${raw.size} B"
                val route = remote.preflight(key)
                val body = remote.testSynthetic(key, route, system, user,
                    report = { event ->
                        if (event.step == AiCoachEvaluationStep.BillingVerified) records += "Verified cost USD · 0 · BYOK false"
                        if (event.finish != null) records += "Finish · ${event.finish}"
                    },
                    beforePost = {
                        if (store.key() != key) throw AiCoachFailure(AiCoachError.Account)
                    }
                )
                records += label("합성 응답", "Synthetic response") + "\n" +
                    (redactedDiagnosticError(body.take(8192), key) ?: label("JSON 응답 아님", "Response is not JSON"))
            }
        } catch (error: AiCoachFailure) {
            records += "Result · ${error.error.name} · ${error.httpStatus?.let { "HTTP $it" } ?: "no HTTP status"}" +
                error.retryAt?.let { " · Retry at $it" }.orEmpty()
            if (submitted) records += label("이 실패의 검증된 생성 비용 정보 없음", "No verified generation cost for this failure")
        }
        if (submitted && store.key() == key) {
            records += label("요청 후 계정 사용량", "Account quota after request")
            try {
                remote.freeUsage(key)
            } catch (error: AiCoachFailure) {
                records += "Quota refresh · ${error.error.name}"
            }
        }
        return records
    }
}

private enum class DiagnosticFixture(val id: String, val sha256: String) {
    Short("short", "70ef961710fc3025379319a62e0aadf345c2501740cec178c7b66d3a13f2b7b5"),
    Plan("plan", "fc1581c471a5b278f00be1f5a3880e3e181a61cc000ba8d280f62dac7e29a455")
}

internal enum class AccountMatch { Same, Different, Organisation, Unknown }

internal fun compareCreator(reference: JsonObject?, account: JsonObject): AccountMatch {
    val salt = reference?.text("salt")?.takeIf { it.matches(Regex("[a-f0-9]{32}")) } ?: return AccountMatch.Unknown
    val expected = reference.text("creatorProof")?.takeIf { it.matches(Regex("[a-f0-9]{64}")) }
        ?: return AccountMatch.Unknown
    val creator = account.text("creator_user_id")?.takeIf { it.matches(Regex("user_[a-zA-Z0-9_-]{1,100}")) }
        ?: return AccountMatch.Unknown
    val actual = sha256("$salt:$creator".toByteArray(Charsets.UTF_8))
    return when {
        actual != expected -> AccountMatch.Different
        account.text("organization_id") != null -> AccountMatch.Organisation
        else -> AccountMatch.Same
    }
}

private fun sha256(value: ByteArray) = MessageDigest.getInstance("SHA-256").digest(value)
    .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 255) }

private val diagnosticGson = GsonBuilder().setPrettyPrinting().create()
private val credentialPattern = Regex(
    "(?i)sk-[a-z0-9_-]{8,}|AIza[a-z0-9_-]{15,}|(?:user|org|workspace)_[a-z0-9_-]+|" +
        "bearer[ :]+[a-z0-9._~-]+|[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}"
)
private val secretField = Regex(
    "(?i)key|authorization|token(?!s$)|secret|verifier|challenge|cookie|state|email|user.?id|account.?id|organi[sz]ation.?id|workspace.?id|" +
        "^request$|^messages$|^prompt$"
)

/** Keep the server's JSON fields, with credentials, account identifiers and echoed requests removed. */
internal fun redactedDiagnosticError(text: String?, key: String): String? {
    val decoded = text?.let(::jsonObject) ?: return null
    fun hide(value: String) = credentialPattern.replace(
        if (key.isEmpty()) value else value.replace(key, "[redacted]"), "[redacted]"
    )
    fun clean(value: JsonElement, depth: Int): JsonElement {
        if (depth >= 8) return JsonPrimitive("[nested data omitted]")
        return when {
            value.isJsonObject -> JsonObject().apply {
                for ((name, item) in value.asJsonObject.entrySet()) {
                    add(hide(name), if (secretField.containsMatchIn(name)) JsonPrimitive("[redacted]") else clean(item, depth + 1))
                }
            }
            value.isJsonArray -> JsonArray().apply {
                for (item in value.asJsonArray) add(clean(item, depth + 1))
            }
            value.isJsonPrimitive && value.asJsonPrimitive.isString -> {
                val raw = value.asString
                val inner = if (raw.trimStart().startsWith("{")) jsonObject(raw) else null
                if (inner == null) JsonPrimitive(hide(raw)) else clean(inner, depth + 1)
            }
            else -> value
        }
    }
    return hide(diagnosticGson.toJson(clean(decoded, 0))).take(8192)
}
