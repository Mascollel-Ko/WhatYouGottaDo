package com.training.trackplanner.data

import java.util.Locale

internal data class AiCustomExerciseEvidence(
    val classification: AiCustomExerciseDetails,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>
)

/** Only recognized editor choices. Free-entry metadata and internal coefficients stay local. */
internal data class AiCustomExerciseDetails(
    val recordingMetric: String?,
    val movementPattern: String?,
    val badmintonTransferLevel: String?,
    val badmintonTransferRoles: List<String>,
    val badmintonSkills: List<String>,
    val physicalQualities: List<String>
) {
    companion object {
        fun from(exercise: Exercise, metadata: RuntimeExerciseMetadata): AiCustomExerciseDetails {
            val options = RuntimeMetadataEditorOptions.knownValuesByField()
            fun one(raw: String, allowed: Collection<String>): String? =
                raw.trim().uppercase(Locale.ROOT).takeIf { it in allowed && it != "NONE" }
            fun many(field: String, tokens: MetadataTokenField): List<String> =
                tokens.values.mapNotNull { one(it, options.getValue(field)) }.distinct().sorted()
            return AiCustomExerciseDetails(
                one(metadata.progressMetricType, options.getValue("progressMetricType") + listOf(
                    "LOAD_REPS_OR_REPS", "LOAD_REPS_OR_TIME", "MACHINE_LOAD_REPS", "REPS_AT_LOAD",
                    "VOLUME_LOAD", "TIME", "TIME_OR_REPS", "TIME_DISTANCE", "TIME_DISTANCE_PACE_OR_INTENSITY",
                    "QUALITY_LOAD_REPS"
                )),
                one(metadata.movementFamily, MovementPattern.entries.map { it.name })
                    ?: one(exercise.movementPattern, MovementPattern.entries.map { it.name }),
                metadata.transferLevel.takeUnless {
                    it in setOf(RuntimeBadmintonTransferLevel.NONE, RuntimeBadmintonTransferLevel.UNKNOWN)
                }?.name,
                many("badmintonTransferType", metadata.badmintonTransferType),
                many("badmintonSkillTargets", metadata.badmintonSkillTargets),
                many("badmintonPhysicalQualities", metadata.badmintonPhysicalQualities)
            )
        }
    }
}
