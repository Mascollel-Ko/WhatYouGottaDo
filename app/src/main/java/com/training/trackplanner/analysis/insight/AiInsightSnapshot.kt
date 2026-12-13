package com.training.trackplanner.analysis.insight

import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.training.trackplanner.analysis.fatigue.DailyFatigueResult
import com.training.trackplanner.analysis.strengthperformance.StrengthLoadSemantics
import com.training.trackplanner.analysis.tissue.TissueCurrentState
import com.training.trackplanner.analysis.trends.PerformanceTrendSummary
import com.training.trackplanner.data.DailyCheckIn
import com.training.trackplanner.data.ProgramPrescriptionSet
import com.training.trackplanner.data.ProgramWorkoutLink
import com.training.trackplanner.data.ProgressionSuggestion
import com.training.trackplanner.data.TrainingProgram
import com.training.trackplanner.data.WorkoutEntryWithSets
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal enum class AiInsightDomain { TRAINING, STRENGTH, BADMINTON, FATIGUE, TISSUE, PLAN }

internal enum class AiInsightLevel(
    val maxBytes: Int,
    val weeks: Int,
    val dailyDays: Int,
    val exercises: Int,
    val sessions: Int,
    val setsPerSession: Int
) {
    COMPACT(16_000, 8, 0, 4, 4, 4),
    STANDARD(48_000, 16, 14, 8, 12, 8),
    EXTENDED(160_000, 53, 28, 16, 24, 16)
}

internal class AiInsightRequest(
    cutoff: LocalDate? = null,
    val domains: Set<AiInsightDomain> = AiInsightDomain.entries.toSet(),
    now: Instant = Instant.now(),
    val zone: ZoneId = ZoneId.systemDefault()
) {
    private val today = now.atZone(zone).toLocalDate()
    val endDate = cutoff ?: today
    val cutoffDayComplete = endDate < today
    // Keep the actual reference time for tissue decay. A historical date includes its full local day.
    val referenceTime: Instant = if (cutoffDayComplete) endDate.plusDays(1).atStartOfDay(zone).toInstant().minusMillis(1)
    else Instant.ofEpochMilli(now.toEpochMilli())

    init {
        require(endDate <= today)
        require(domains.isNotEmpty())
    }

    fun includes(domain: AiInsightDomain): Boolean = domain in domains
}

internal data class AiInsightExercise(
    val approvedName: String?,
    val loadSemantics: StrengthLoadSemantics?,
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList()
)

internal data class AiInsightInput(
    val workouts: List<WorkoutEntryWithSets>,
    val exercises: Map<String, AiInsightExercise>,
    val trend: PerformanceTrendSummary,
    val fatigue: List<DailyFatigueResult>,
    val tissue: TissueCurrentState?,
    val goal: String?,
    val checkIns: List<DailyCheckIn>,
    val links: List<ProgramWorkoutLink>,
    val prescriptions: List<ProgramPrescriptionSet>,
    val suggestions: List<ProgressionSuggestion>,
    val programs: List<TrainingProgram>
)

internal data class AiInsightPayload(val json: String, val utf8Bytes: Int, val estimatedTokens: Int)
internal data class AiInsightLocalObservation(val date: LocalDate, val sleepHours: Double?, val bodyWeightKg: Double?,
    val perceivedFatigue: Int?, val lowerBodyFatigue: Int?)

internal class AiInsightSnapshot private constructor(
    val inputFingerprint: String,
    val localObservations: List<AiInsightLocalObservation>,
    private val summary: AiInsightSummary
) {
    fun payload(level: AiInsightLevel): AiInsightPayload {
        var lastSize = 0
        for (reduction in 0..6) {
            val json = summary.project(level, reduction).toString()
            val bytes = json.toByteArray(Charsets.UTF_8).size
            lastSize = bytes
            if (bytes <= level.maxBytes) return AiInsightPayload(json, bytes, (bytes + 3) / 4)
        }
        error("AI insight $level minimum payload reached $lastSize bytes (limit ${level.maxBytes})")
    }

    companion object {
        const val SCHEMA_VERSION = "1.0.0"
        const val ENGINE_VERSION = "1.0.0"
        const val METRIC_VERSION = "1.0.0"

        fun build(request: AiInsightRequest, input: AiInsightInput): AiInsightSnapshot {
            val summary = AiInsightSummary(request, input)
            return AiInsightSnapshot(
                summary.fingerprint(),
                input.checkIns.mapNotNull { row ->
                    val date = insightDate(row.date)?.takeIf { it <= request.endDate } ?: return@mapNotNull null
                    // Local check-in observations only. The persisted row cannot attest to manual vs imported origin.
                    AiInsightLocalObservation(date, row.sleepHours?.finite(), row.bodyWeightKg?.finite(),
                        row.overallFatigue, row.lowerBodyFatigue)
                }.sortedBy { it.date },
                summary
            )
        }
    }
}

internal fun insightDate(value: String): LocalDate? =
    try { LocalDate.parse(value) } catch (_: java.time.format.DateTimeParseException) { null }

internal fun Double.finite(): Double? = takeIf(Double::isFinite)

internal fun insightObject(vararg fields: Pair<String, Any?>): JsonObject = JsonObject().apply {
    for ((name, value) in fields) if (value != null) add(name, insightValue(value))
}

private fun insightValue(value: Any?): com.google.gson.JsonElement = when (value) {
    null -> JsonNull.INSTANCE
    is com.google.gson.JsonElement -> value
    is String -> JsonPrimitive(value)
    is LocalDate -> JsonPrimitive(value.toString())
    is Boolean -> JsonPrimitive(value)
    is Double -> if (value.isFinite()) JsonPrimitive(BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()) else JsonNull.INSTANCE
    is Int -> JsonPrimitive(value)
    is Long -> JsonPrimitive(value)
    is List<*> -> JsonArray().also { a -> value.forEach { a.add(insightValue(it)) } }
    else -> error("Unsupported insight value")
}

internal fun insightSha256(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
