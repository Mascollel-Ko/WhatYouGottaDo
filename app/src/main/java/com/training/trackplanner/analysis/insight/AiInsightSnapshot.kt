package com.training.trackplanner.analysis.insight

import com.google.gson.JsonArray
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.training.trackplanner.analysis.fatigue.DailyFatigueResult
import com.training.trackplanner.analysis.strengthperformance.StrengthLoadSemantics
import com.training.trackplanner.analysis.tissue.TissueCurrentState
import com.training.trackplanner.analysis.trends.PerformanceTrendSummary
import com.training.trackplanner.data.AiCustomExerciseDetails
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
    val sessionsPerExercise: Int,
    val setsPerSession: Int
) {
    COMPACT(16_000, 12, 0, 5, 3, 5),
    STANDARD(48_000, 16, 14, 8, 4, 8),
    EXTENDED(160_000, 53, 28, 16, 5, 16)
}

internal class AiInsightRequest(
    cutoff: LocalDate? = null,
    val domains: Set<AiInsightDomain> = AiInsightDomain.entries.toSet(),
    now: Instant = Instant.now(),
    val zone: ZoneId = ZoneId.systemDefault(),
    val primaryTrainingDomain: AiInsightDomain? = null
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
        if (primaryTrainingDomain != null) {
            require(primaryTrainingDomain == AiInsightDomain.STRENGTH || primaryTrainingDomain == AiInsightDomain.BADMINTON)
            require(primaryTrainingDomain in domains && AiInsightDomain.TRAINING !in domains)
        }
    }

    fun includes(domain: AiInsightDomain): Boolean = domain in domains || AiInsightDomain.TRAINING in domains

    fun focuses(domain: AiInsightDomain): Boolean =
        primaryTrainingDomain?.let { it == domain } ?: (domain in domains && AiInsightDomain.TRAINING !in domains)
}

internal data class AiInsightExercise(
    val approvedName: String?,
    val loadSemantics: StrengthLoadSemantics?,
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val canonicalStrengthTarget: Boolean = false,
    val canonicalBadmintonDrill: Boolean = false,
    val customMetadata: AiCustomExerciseDetails? = null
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

internal data class AiInsightPayload(
    val json: String,
    val utf8Bytes: Int,
    val estimatedTokens: Int,
    val payloadFingerprint: String
)

internal sealed interface AiInsightProjection {
    data class Ready(val payload: AiInsightPayload) : AiInsightProjection
    data class NeedsMoreRoom(
        val reason: Reason,
        val byteLimit: Int,
        val minimumProjectionBytes: Int
    ) : AiInsightProjection

    enum class Reason { HIGHER_DETAIL_OR_NARROWER_SCOPE, REQUIRED_EVIDENCE_EXCEEDS_LIMIT }
}

internal enum class AiInsightCompactExperiment(val byteLimit: Int) {
    B_24KB(24_000),
    C_32KB(32_000)
}
internal data class AiInsightLocalObservation(val date: LocalDate, val sleepHours: Double?, val bodyWeightKg: Double?,
    val perceivedFatigue: Int?, val lowerBodyFatigue: Int?)

internal class AiInsightSnapshot private constructor(
    val inputFingerprint: String,
    val localObservations: List<AiInsightLocalObservation>,
    private val summary: AiInsightSummary
) {
    internal fun customExerciseAliases(): Map<String, String> = summary.customExerciseAliases()

    internal fun customExerciseMetadata() = summary.customExerciseMetadata()

    fun project(level: AiInsightLevel): AiInsightProjection = project(level, level.maxBytes)

    fun compactExperiment(candidate: AiInsightCompactExperiment): AiInsightProjection =
        project(AiInsightLevel.COMPACT, candidate.byteLimit)

    internal fun project(level: AiInsightLevel, byteLimit: Int): AiInsightProjection {
        require(byteLimit > 0)
        var smallest = Int.MAX_VALUE
        for (stage in InsightDetail.entries) {
            val json = summary.project(level, stage).toString()
            val bytes = json.toByteArray(Charsets.UTF_8).size
            smallest = minOf(smallest, bytes)
            if (bytes <= byteLimit) {
                val payload = AiInsightPayload(json, bytes, (bytes + 3) / 4, insightSha256(json))
                return AiInsightProjection.Ready(payload)
            }
        }
        val reason = if (level == AiInsightLevel.EXTENDED) AiInsightProjection.Reason.REQUIRED_EVIDENCE_EXCEEDS_LIMIT
        else AiInsightProjection.Reason.HIGHER_DETAIL_OR_NARROWER_SCOPE
        return AiInsightProjection.NeedsMoreRoom(reason, byteLimit, smallest)
    }

    companion object {
        const val SCHEMA_VERSION = "3.0.0"
        const val STRENGTH_INPUT_WEEKS = 65
        const val ENGINE_VERSION = "1.2.0"
        const val METRIC_VERSION = "1.2.0"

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

internal fun insightArray(values: List<*>): JsonArray = JsonArray().apply {
    values.forEach { add(insightValue(it)) }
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
    is List<*> -> insightArray(value)
    else -> error("Unsupported insight value")
}

internal fun insightSha256(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
