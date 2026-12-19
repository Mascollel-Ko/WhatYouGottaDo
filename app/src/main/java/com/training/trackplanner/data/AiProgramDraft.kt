package com.training.trackplanner.data

import com.training.trackplanner.data.v22.BBlockCalendar
import com.training.trackplanner.data.v22.BCoachV2Policy
import com.training.trackplanner.data.v22.V22GenerationRequest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

internal enum class AiProgramMode(val maximumCandidates: Int) {
    IMPROVE(1), ALTERNATIVES(3), REBUILD(1)
}

/** Uses transient plan rows solely to reuse the existing command simulator. No DAO writes. */
internal class AiProgramDraft(
    val original: GeneratedProgramSkeleton,
    val request: V22GenerationRequest,
    captured: AiPlanCapture,
    private val exercises: Map<String, Exercise>,
    private val metadata: RuntimeExerciseMetadataCatalog,
    private val mainKeys: Set<String>
) {
    private val ordered = original.items.sortedWith(compareBy({ it.weekNumber }, { it.dayOfWeek }, { it.orderIndex }))
    private val originals = ordered.mapIndexed { i, item -> i.toLong() + 1 to item }.toMap()
    private val calendar = request.blockProgram?.let(::BBlockCalendar)
    private val inputRows = originals.map { (id, item) -> asRow(id, item, captured.data.window) }
    val capture: AiPlanCapture = captured.copy(data = captured.data.copy(
        rows = inputRows,
        exercises = captured.data.exercises.map { profile ->
            profile.copy(selectable = profile.selectable && canAdd(profile.key) && !profile.dual)
        },
        aliases = originals.keys.associateBy { "p$it" },
        pending = emptyList(), crossing = emptyList(),
        programLinkedItems = originals.filterValues { it.progressionBinding != null }.keys
    ))
    val commandLimit = (ordered.size * 2 + 32).coerceIn(64, 320)

    init {
        require(capture.data.window.isProgramDraft && ordered.isNotEmpty())
        require(originals.values.map { it.localId }.distinct().size == originals.size)
        require(originals.values.all { row -> capture.data.exercises.any { it.key == row.exerciseStableKey } })
    }

    fun roles(): List<List<Any>> = originals.map { (id, item) ->
        listOf("p$id", if (item.exerciseStableKey in mainKeys || item.selectionRole.contains("MAIN", true)) "MAIN" else "ASSISTANCE",
            item.progressionBinding != null, item.exerciseStableKey in mainKeys)
    }

    fun recoveryDates(): List<String> = (0 until original.durationDays).mapNotNull { offset ->
        val week = offset / 7 + 1
        val day = offset % 7 + 1
        if (calendar != null && calendar.blockIndex(week, day) == null) capture.data.window.start.plusDays(offset.toLong()).toString()
        else null
    }

    fun apply(answer: AiPlanAnswer): GeneratedProgramSkeleton {
        val result = AiPlanSimulation.build(capture.data, answer)
        require(result.excluded.isEmpty()) { "AI_PLAN_COMMANDS_REJECTED:" + result.excluded.map { it.issue.name }.distinct().joinToString(",") }
        if (answer.status == AiPlanDecision.NO_CHANGE) return original
        require(answer.status == AiPlanDecision.CHANGE && result.changes.isNotEmpty()) { "AI_PLAN_NO_CHANGE" }
        val recovery = recoveryDates().toSet()
        require(result.rows.none { it.entry.date in recovery }) { "AI_PROGRAM_RECOVERY_DAY" }
        val before = inputRows.associateBy { it.entry.id }
        val items = result.rows.groupBy { it.entry.date }.toSortedMap().flatMap { (date, rows) ->
            val offset = ChronoUnit.DAYS.between(capture.data.window.start, LocalDate.parse(date)).toInt()
            require(offset in 0 until original.durationDays)
            val week = offset / 7 + 1
            val day = offset % 7 + 1
            rows.sortedWith(compareBy({ it.entry.displayOrder }, { it.entry.id })).mapIndexed { index, row ->
                val old = originals[row.entry.id]
                val item = old ?: newItem(row.entry.exerciseStableKey, week, day, index + 1, row.entry.id)
                val initial = before[row.entry.id]
                val setsChanged = initial == null || initial.sets != row.sets
                if (!setsChanged) item.copy(weekNumber = week, dayOfWeek = day, orderIndex = index + 1)
                else {
                    require(item.taskProtocolSemanticsJson == null) { "AI_PROGRAM_TASK_PROTOCOL_UNSUPPORTED" }
                    val sets = row.sets.map { set ->
                        require(set.secondaryWeightKg == null)
                        ProgramSetPrescription(set.setIndex, set.reps, set.weightKg, set.seconds,
                            set.targetRpeMin, set.loadState, set.estimatedLoadKg, set.loadSource, set.freshRir,
                            set.expectedRir, set.relativeIntensity, set.evidenceVersion)
                    }
                    val rest = row.sets.map { it.restSecondsOverride ?: row.entry.restSeconds }.distinct().single()
                    val summary = ProgramSetPrescriptionResolver.summarize(sets)
                    item.copy(weekNumber = week, dayOfWeek = day, orderIndex = index + 1,
                        restSeconds = rest, setCount = summary.setCount, reps = summary.reps,
                        seconds = summary.seconds, weightKg = summary.weightKg, setPrescriptions = sets,
                        prescription = "", weightSource = "AI_PROGRAM_PROPOSAL",
                        progressionAnchorSetIndex = item.progressionAnchorSetIndex?.takeIf { it <= sets.size })
                }
            }
        }
        require(items.isNotEmpty())
        val sessions = items.mapNotNull { it.progressionBinding?.sessionKey }.toSet()
        return original.copy(items = items,
            progressionSessions = original.progressionSessions.filter { it.key in sessions })
            .withGeneratedWeekdaysFromItems()
    }

    private fun newItem(key: String, week: Int, day: Int, order: Int, id: Long): ProgramSkeletonItem {
        val exercise = exercises.getValue(key)
        require(canAdd(key))
        val meta = metadata.resolve(exercise) ?: error("AI_PROGRAM_METADATA_MISSING")
        val isMain = key in mainKeys
        val block = calendar?.blockIndex(week, day)
        val template = original.items.firstOrNull { it.weekNumber == week && it.dayOfWeek == day }
            ?: original.items.firstOrNull { calendar?.blockIndex(it.weekNumber, it.dayOfWeek) == block }
        val focus = template?.selectionRole?.substringAfter("|B12_FOCUS_", "")?.takeIf { it.isNotBlank() }
            ?: original.weekPlans.firstOrNull { it.weekIndex == week }?.weekType
                ?.substringAfter("B_BALANCED_BLOCK_")?.substringAfter('_').orEmpty()
        return draftItemForExercise(exercise, meta, week, day, order).copy(
            localId = "ai-program-$id-" + java.util.UUID.randomUUID().toString(),
            trainingSlot = template?.trainingSlot ?: ProgramTrainingSlot.FULL_BODY_BADMINTON_SUPPORT.name,
            dayIntensity = template?.dayIntensity ?: ProgramDayIntensity.MODERATE.name,
            selectionRole = (if (isMain) "MAIN" else "ACCESSORY") + "|B12_FOCUS_$focus",
            selectionReason = "AI_PROGRAM_PROPOSAL",
            progressionRole = if (isMain) ProgressionRole.MAIN else ProgressionRole.ASSISTANCE
        )
    }

    private fun canAdd(key: String): Boolean {
        val exercise = exercises[key] ?: return false
        if (!exercise.isActive || exercise.archivedAt != null || exercise.needsReview ||
            exercise.metadataConfidence.uppercase() in setOf("", "UNKNOWN", "UNREVIEWED", "REVIEW_REQUIRED") ||
            exercise.planningEligibility in setOf("HISTORY_ONLY", "FATIGUE_ONLY", "ANALYSIS_ONLY", "HIDDEN") ||
            exercise.activityKind == "SPORT_SESSION" || BCoachV2Policy.isTestOnlyExercise(exercise) ||
            key in original.request.excludedExerciseStableKeys || metadata.resolve(exercise) == null) return false
        fun tokens(value: String) = value.split(Regex("[,|;/+&]")).map { it.trim().uppercase() }.filter { it.isNotEmpty() }
        val required = tokens(exercise.equipment)
        val available = request.availableEquipment.orEmpty().flatMap(::tokens).toSet()
        return required.all { it in available || it in setOf("BODYWEIGHT", "맨몸") } ||
            exercise.equipment.uppercase() in request.availableEquipment.orEmpty().map(String::uppercase)
    }

    private fun asRow(id: Long, item: ProgramSkeletonItem, window: AiPlanWindow): AiPlanRow {
        val date = window.start.plusDays((item.weekNumber - 1) * 7L + item.dayOfWeek - 1).toString()
        val entry = WorkoutEntry(id = id, date = date, exerciseStableKey = item.exerciseStableKey,
            exerciseName = item.exerciseName, category = item.category, displayOrder = item.orderIndex,
            restSeconds = item.restSeconds, createdAt = id, sessionStableKey = "program-preview:$id")
        val sets = ProgramSetPrescriptionResolver.resolve(item).map { set ->
            WorkoutSet(entryId = id, setIndex = set.setIndex, reps = set.reps, weightKg = set.weightKg,
                seconds = set.seconds, restSecondsOverride = item.restSeconds, loadState = set.loadState,
                targetRpeMin = set.targetRpeMin, estimatedLoadKg = set.estimatedLoadKg,
                loadSource = set.loadSource, freshRir = set.freshRir, expectedRir = set.expectedRir,
                relativeIntensity = set.relativeIntensity, evidenceVersion = set.evidenceVersion)
        }
        return AiPlanRow(entry, sets, null, emptyList())
    }

    companion object {
        fun window(original: GeneratedProgramSkeleton, request: V22GenerationRequest, zone: ZoneId): AiPlanWindow {
            val start = request.planningStartDate?.takeIf { it > request.asOf }
                ?: request.asOf.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            return AiPlanWindow(request.asOf, zone, (original.durationDays + 6) / 7, start, original.durationDays)
        }
    }
}

internal fun GeneratedProgramSkeleton.aiProgramPrescriptionSignature(): List<List<Any>> = items
    .sortedWith(compareBy({ it.weekNumber }, { it.dayOfWeek }, { it.orderIndex }))
    .map { item ->
        listOf(item.weekNumber, item.dayOfWeek, item.orderIndex, item.exerciseStableKey, item.restSeconds,
            ProgramSetPrescriptionResolver.resolve(item).map {
                listOf(it.reps, it.seconds, it.weightKg, it.targetRpeMin, it.loadState)
            })
    }
