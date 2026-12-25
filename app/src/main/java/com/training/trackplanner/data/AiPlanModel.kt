package com.training.trackplanner.data

import com.training.trackplanner.analysis.strengthperformance.StrengthLoadSemantics
import java.time.LocalDate
import java.time.ZoneId

internal data class AiPlanWindow(
    val today: LocalDate, val zone: ZoneId, val weeks: Int,
    val draftStart: LocalDate? = null, val draftDays: Int? = null,
    val todayOnly: Boolean = false
) {
    init {
        if (todayOnly) require(weeks == 1 && draftDays == null && draftStart == null)
        if (draftDays == null) require(weeks in setOf(1, 2, 4) && draftStart == null)
        else require(draftDays in 1..189 && weeks == (draftDays + 6) / 7 &&
            draftStart != null && draftStart > today)
    }
    val isProgramDraft get() = draftDays != null
    val start: LocalDate get() = if (todayOnly) today else draftStart ?: today.plusDays(1)
    val end: LocalDate get() = if (todayOnly) today else start.plusDays((draftDays ?: weeks * 7).toLong() - 1)
    val referenceDays: Int get() = if (todayOnly) 1 else draftDays ?: 28
    val referenceEnd: LocalDate get() = start.plusDays(referenceDays.toLong() - 1)
    fun allows(date: String): Boolean = runCatching { LocalDate.parse(date) in start..end }.getOrDefault(false)

    companion object {
        fun current(weeks: Int, todayOnly: Boolean = false): AiPlanWindow {
            val zone = ZoneId.systemDefault()
            return AiPlanWindow(LocalDate.now(zone), zone, weeks, todayOnly = todayOnly)
        }
    }
}

internal data class AiPlanExercise(
    val key: String, val ref: String, val localName: String, val publicName: String,
    val selectable: Boolean, val category: String, val rest: Int,
    val repetitions: Boolean, val seconds: Boolean, val load: String, val dual: Boolean,
    val muscle: List<List<Any?>>, val badminton: List<List<Any?>>,
    val quality: List<List<Any?>>, val core: List<String>,
    val custom: AiCustomExerciseDetails? = null
)

internal data class AiPlanRow(
    val entry: WorkoutEntry, val sets: List<WorkoutSet>, val link: ProgramWorkoutLink?,
    val prescriptions: List<ProgramPrescriptionSet>
) {
    val protected: Boolean get() = entry.aiPlanProtected(sets)
}

internal fun WorkoutEntry.aiPlanProtected(sets: List<WorkoutSet>): Boolean =
    firstConfirmedAt != null || completedAt != null || performedAt != null || sets.any { it.confirmed }

internal data class AiPlanData(
    val window: AiPlanWindow, val rows: List<AiPlanRow>, val exercises: List<AiPlanExercise>,
    val aliases: Map<String, Long>, val knownLoads: Set<String>,
    val revision: String, val restoreEpoch: String?,
    val pending: List<ProgressionSuggestion>, val crossing: List<Pair<ProgramWorkoutLink, String>>,
    val recentActual: List<WorkoutEntryWithSets> = emptyList(),
    val programLinkedItems: Set<Long> = emptySet()
) {
    val needsRecommendation = rows.none { window.allows(it.entry.date) && !it.protected && it.sets.isNotEmpty() }
}

internal enum class AiPlanType { ADD_EXERCISE, REMOVE_PLANNED_ITEM, REPLACE_EXERCISE, UPDATE_PRESCRIPTION, MOVE_ITEM, REORDER_ITEM }
internal enum class AiPlanDecision { CHANGE, NO_CHANGE, INSUFFICIENT_DATA }
internal enum class AiPlanIssue { RANGE, IDENTITY, PROTECTED, PRESCRIPTION, COLLISION, NO_EFFECT }

internal data class AiPlanSet(
    val reps: Int?, val seconds: Int?, val loadKg: Double?, val secondaryKg: Double?,
    val restSeconds: Int, val loadState: ProgramLoadState,
    val targetRpe: Double? = null
)

internal data class AiPlanCommand(
    val batch: String, val type: AiPlanType, val date: String, val itemRef: String?, val stableKey: String,
    val newStableKey: String?, val toDate: String?, val newOrder: Int?, val sets: List<AiPlanSet>
)

internal data class AiPlanAnswer(
    val requestId: String, val status: AiPlanDecision, val assessment: String,
    val proposal: String, val commands: List<AiPlanCommand>, val fromRecentHistory: Boolean = false
)

internal data class AiPlanExcluded(val command: AiPlanCommand, val issue: AiPlanIssue)

internal data class AiPlanChange(val before: AiPlanRow?, val after: AiPlanRow?)

internal data class AiPlanPreview(
    val requestId: String, val data: AiPlanData, val answer: AiPlanAnswer,
    val rows: List<AiPlanRow>, val changes: List<AiPlanChange>, val excluded: List<AiPlanExcluded>,
    val pending: List<ProgressionSuggestion>
)

internal data class AiPlanWeek(
    val start: String, val end: String, val days: Int, val emptyDays: Int, val visits: Int, val sets: Int,
    val exercises: Map<String, List<Int>>, val primaryMuscleSets: Map<String, Int>,
    val badmintonDirectSets: Map<String, Int>, val coreDirectSets: Map<String, Int>,
    val qualityDirectCapabilitySets: Map<String, Int>
)

internal data class AiPlanDose(
    val days: Int, val reps: Int?, val seconds: Int?, val loadRange: ClosedFloatingPointRange<Double>?,
    val volumeKgReps: Double?
)

internal data class AiPlanRepeatedPrescription(val date: String, val exercise: String, val count: Int)

internal fun AiPlanPreview.repeatedPrescriptions(): List<AiPlanRepeatedPrescription> {
    fun groups(rows: List<AiPlanRow>) = rows.filterNot { it.protected }.groupBy { row ->
        val sets = row.sets.map { set ->
            AiPlanSet(set.reps, set.seconds, set.weightKg, set.secondaryWeightKg,
                set.restSecondsOverride ?: row.entry.restSeconds, set.loadState) to set.targetRpeMin
        }
        Triple(row.entry.date, row.entry.exerciseStableKey, sets)
    }
    val previous = groups(data.rows)
    return groups(rows).mapNotNull { (key, items) ->
        if (items.size <= maxOf(1, previous[key].orEmpty().size)) null
        else AiPlanRepeatedPrescription(key.first, items.first().entry.exerciseName, items.size)
    }
}

/** Planned quantities per exercise. Volume is available only for a fully specified comparable external load. */
internal fun aiPlanDoses(
    rows: List<AiPlanRow>, exercises: Map<String, AiPlanExercise>, start: String, end: String
): Map<String, AiPlanDose> = rows.filter { it.entry.date in start..end }.groupBy { it.entry.exerciseStableKey }
    .mapNotNull { (key, items) ->
        val profile = exercises[key] ?: return@mapNotNull null
        val planned = items.filter { row -> row.sets.any { !it.confirmed } }
        val sets = planned.flatMap { it.sets.filterNot(WorkoutSet::confirmed) }
        if (sets.isEmpty()) return@mapNotNull null
        val loads = sets.filter { it.loadState in setOf(ProgramLoadState.EXPLICIT_LOAD, ProgramLoadState.REAL_ZERO_LOAD) }
        val comparable = StrengthLoadSemantics.entries.any { it.name == profile.load && it.rawLoadIsResolvedMechanicalLoad }
        val volume = if (comparable && loads.size == sets.size && sets.all { it.reps > 0 }) {
            sets.sumOf { it.weightKg * it.reps }
        } else null
        profile.ref to AiPlanDose(
            planned.map { it.entry.date }.distinct().size,
            sets.sumOf { it.reps }.takeIf { it > 0 },
            sets.sumOf { it.seconds }.takeIf { it > 0 },
            loads.takeIf { it.isNotEmpty() }?.let { it.minOf(WorkoutSet::weightKg)..it.maxOf(WorkoutSet::weightKg) },
            volume
        )
    }.toMap()

/** Counts scheduled exposure. Prescribed effort does not constitute measured stimulus. */
internal fun aiPlanWeeks(window: AiPlanWindow, rows: List<AiPlanRow>, exercises: List<AiPlanExercise>): List<AiPlanWeek> {
    val catalog = exercises.associateBy { it.key }
    return (0L until ((window.referenceDays + 6) / 7).toLong()).map { week ->
        val start = window.start.plusDays(7 * week)
        val end = minOf(start.plusDays(6), window.referenceEnd)
        val scheduled = rows.filter { LocalDate.parse(it.entry.date) in start..end }
        val planned = scheduled.map { row -> row.copy(sets = row.sets.filterNot { it.confirmed }) }.filter { it.sets.isNotEmpty() }
        val muscles = sortedMapOf<String, Int>()
        val badminton = sortedMapOf<String, Int>()
        val core = sortedMapOf<String, Int>()
        val quality = sortedMapOf<String, Int>()
        fun count(into: MutableMap<String, Int>, keys: List<String>, sets: Int) {
            keys.distinct().forEach { into[it] = (into[it] ?: 0) + sets }
        }
        planned.forEach { row ->
            val profile = catalog[row.entry.exerciseStableKey] ?: return@forEach
            count(muscles, profile.muscle.filter { it[1] == "PRIMARY" }.map { it[0].toString() }, row.sets.size)
            count(badminton, profile.badminton.filter { it[1] == "DIRECT" }.map { it[0].toString() }, row.sets.size)
            count(core, profile.core.drop(1).takeIf { profile.core.firstOrNull() == "DIRECT" }.orEmpty(), row.sets.size)
            count(quality, profile.quality.filter { it[1] == "DIRECT_CAPABILITY" }.map { it[0].toString() }, row.sets.size)
        }
        val days = planned.map { it.entry.date }.distinct().size
        AiPlanWeek(start.toString(), end.toString(), days, (java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1).toInt() - scheduled.map { it.entry.date }.distinct().size,
            planned.size, planned.sumOf { it.sets.size },
            planned.groupBy { it.entry.exerciseStableKey }.mapKeys { (key, _) -> catalog.getValue(key).ref }
                .mapValues { (_, items) -> listOf(items.size, items.sumOf { it.sets.size }) }.toSortedMap(),
            muscles, badminton, core, quality)
    }
}

internal object AiPlanSimulation {
    private class Blocked(val issue: AiPlanIssue) : RuntimeException()
    private fun check(allowed: Boolean, issue: AiPlanIssue) { if (!allowed) throw Blocked(issue) }


    fun build(data: AiPlanData, answer: AiPlanAnswer): AiPlanPreview {
        val original = data.rows.associateBy { it.entry.id }
        var current = original
        var nextId = -1L
        val rejected = mutableListOf<AiPlanExcluded>()
        val catalog = data.exercises.associateBy { it.ref }
        for (batch in relatedBatches(answer.commands)) {
            val draft = current.toMutableMap()

            try {
                val byItem = batch.filter { it.itemRef != null }.groupBy { it.itemRef }
                for (commands in byItem.values) {
                    val kinds = commands.map { it.type }
                    check(kinds.distinct().size == kinds.size, AiPlanIssue.COLLISION)
                    check(kinds.size == 1 || kinds.none {
                        it == AiPlanType.REMOVE_PLANNED_ITEM || it == AiPlanType.REPLACE_EXERCISE
                    }, AiPlanIssue.COLLISION)
                    check(commands.mapNotNull { it.newOrder }.distinct().size <= 1, AiPlanIssue.COLLISION)
                }
                val order = mutableListOf<Pair<Long, Int>>()
                for (command in batch.sortedBy { it.type != AiPlanType.MOVE_ITEM }) {
                    val target = command.itemRef?.let(data.aliases::get)
                    val rowId = apply(data, original, draft, command, target, catalog, nextId--)
                    command.newOrder?.let { order += checkNotNull(rowId) to it }
                }
                for ((id, position) in order.distinct()) {
                    reorder(draft, draft.getValue(id), position)
                }
                check(draft != current, AiPlanIssue.NO_EFFECT)
                current = draft
            } catch (failure: Blocked) {
                rejected += batch.map { AiPlanExcluded(it, failure.issue) }
            }
        }
        val finalChain = data.crossing.mapNotNull { (link, date) ->
            if (link.entryId !in original) link to date
            else current[link.entryId]?.let { link to it.entry.date }
        }
        current = current.mapValues { (id, row) ->
            if (original[id]?.entry?.date == row.entry.date || row.link == null) row
            else row.copy(link = movedLink(row, row.entry.date, finalChain))
        }
        val changes = (original.keys + current.keys).mapNotNull { id ->
            val before = original[id]
            val after = current[id]
            if (before == after) null else AiPlanChange(before, after)
        }
        val revised = changes.filter { it.before?.entry?.date != it.after?.entry?.date || it.before?.sets != it.after?.sets }
        val changedIds = revised.mapNotNull { it.before?.entry?.id }.toSet()
        val chainFrom = revised.mapNotNull { it.before?.link }.groupBy { it.applicationId to it.trackId }
            .mapValues { (_, links) -> links.minOf { it.sequence } }
        val chainIds = data.crossing.filter { (link, _) ->
            chainFrom[link.applicationId to link.trackId]?.let { link.sequence >= it } == true
        }.map { it.first.entryId }.toSet()
        val removed = changes.filter { it.after == null }.mapNotNull { it.before?.entry?.id }.toSet()
        val pending = data.pending.filter {
            it.sourceEntryId in removed || it.targetEntryId in removed ||
            it.resolution == ProgressionResolution.PENDING &&
                (it.sourceEntryId in changedIds || it.targetEntryId in changedIds || it.targetEntryId in chainIds)
        }
        return AiPlanPreview(answer.requestId, data, answer, current.values.toList(), changes, rejected, pending)
    }

    private fun relatedBatches(commands: List<AiPlanCommand>): List<List<AiPlanCommand>> {
        val groups = mutableListOf<List<AiPlanCommand>>()
        for (batch in commands.groupBy { it.batch }.values) {
            val refs = batch.mapNotNull { it.itemRef }.toSet()
            val matches = groups.filter { group -> group.any { it.itemRef in refs } }
            val first = matches.firstOrNull()?.let(groups::indexOf) ?: groups.size
            groups.removeAll(matches.toSet())
            groups.add(first, (matches.flatten() + batch).sortedBy(commands::indexOf))
        }
        return groups
    }

    private fun apply(
        data: AiPlanData, original: Map<Long, AiPlanRow>, draft: MutableMap<Long, AiPlanRow>,
        command: AiPlanCommand, target: Long?,
        catalog: Map<String, AiPlanExercise>, newId: Long
    ): Long? {
        val kind = command.type
        check(data.window.allows(command.date) && (command.toDate?.let(data.window::allows) ?: true), AiPlanIssue.RANGE)
        val before = target?.let(draft::get)
        if (data.window.todayOnly) {
            // A day with existing entries is never rebuilt. Locked and mixed entries stay intact.
            if (original.isEmpty()) check(kind == AiPlanType.ADD_EXERCISE, AiPlanIssue.IDENTITY)
            else {
                check(kind == AiPlanType.UPDATE_PRESCRIPTION, AiPlanIssue.IDENTITY)
                check(before != null && !before.protected && before.sets.isNotEmpty(), AiPlanIssue.PROTECTED)
            }
        }
        if (data.needsRecommendation) {
            check(kind == AiPlanType.ADD_EXERCISE, AiPlanIssue.IDENTITY)
            check(original.values.none { it.entry.date == command.date }, AiPlanIssue.PROTECTED)
        }
        if (kind == AiPlanType.ADD_EXERCISE) {
            check(command.itemRef == null, AiPlanIssue.IDENTITY)
        } else {
            check(before != null && (before.entry.date == command.date || target?.let(original::get)?.entry?.date == command.date) &&
                before.entry.exerciseStableKey == catalog[command.stableKey]?.key, AiPlanIssue.IDENTITY)
            check(before?.protected == false, AiPlanIssue.PROTECTED)
        }
        val profile = catalog[command.newStableKey ?: command.stableKey] ?: throw Blocked(AiPlanIssue.IDENTITY)
        val creates = kind == AiPlanType.ADD_EXERCISE || kind == AiPlanType.REPLACE_EXERCISE
        val writesSets = creates || kind == AiPlanType.UPDATE_PRESCRIPTION
        check(!creates || profile.selectable, AiPlanIssue.IDENTITY)
        check((kind == AiPlanType.MOVE_ITEM) == (command.toDate != null) &&
            (kind == AiPlanType.REPLACE_EXERCISE) == (command.newStableKey != null) &&
            (kind != AiPlanType.REORDER_ITEM || command.newOrder != null) &&
            (kind !in setOf(AiPlanType.REMOVE_PLANNED_ITEM, AiPlanType.UPDATE_PRESCRIPTION) || command.newOrder == null) &&
            writesSets == command.sets.isNotEmpty(), AiPlanIssue.PRESCRIPTION)
        if (kind == AiPlanType.REPLACE_EXERCISE) check(profile.key != before?.entry?.exerciseStableKey, AiPlanIssue.IDENTITY)
        if (kind == AiPlanType.REMOVE_PLANNED_ITEM) {
            draft.remove(target)
            return null
        }
        val date = command.toDate ?: before?.entry?.date ?: command.date
        if (kind == AiPlanType.MOVE_ITEM) check(date != command.date, AiPlanIssue.NO_EFFECT)
        val row = if (creates) {
            val position = before?.entry?.displayOrder ?: appendOrder(draft, date)
            val entry = WorkoutEntry(id = newId, date = date, exerciseStableKey = profile.key,
                exerciseName = profile.localName, category = profile.category, displayOrder = position,
                restSeconds = profile.rest, createdAt = Long.MAX_VALUE + newId, sessionStableKey = "preview:$newId")
            val planned = applySets(entry.id, profile, null, command.sets, profile.key in data.knownLoads, data.window.isProgramDraft)
            before?.let { draft.remove(it.entry.id) }
            AiPlanRow(entry, planned, null, emptyList())
        } else {
            val old = checkNotNull(before)
            val sets = if (writesSets) applySets(old.entry.id, profile, old, command.sets,
                !data.window.isProgramDraft || profile.key in data.knownLoads || old.sets.any {
                    it.loadState == ProgramLoadState.EXPLICIT_LOAD && it.weightKg > 0.0
                }, data.window.isProgramDraft) else old.sets
            val link = old.link
            val changedLink = if (writesSets && link?.anchorSetIndex?.let { it > sets.size } == true) {
                link.copy(needsReview = true)
            } else link
            old.copy(entry = old.entry.copy(date = date, displayOrder =
                if (date == old.entry.date) old.entry.displayOrder else appendOrder(draft, date)),
                sets = sets, link = changedLink,
                prescriptions = if (writesSets && changedLink != null) currentPrescriptions(old, sets) else old.prescriptions)
        }
        draft[row.entry.id] = row
        return row.entry.id
    }

    private fun appendOrder(rows: Map<Long, AiPlanRow>, date: String): Int {
        val last = rows.values.filter { it.entry.date == date }.maxOfOrNull { it.entry.displayOrder } ?: 0
        check(last < Int.MAX_VALUE, AiPlanIssue.COLLISION)
        return last + 1
    }

    private fun reorder(rows: MutableMap<Long, AiPlanRow>, row: AiPlanRow, oneBased: Int) {
        val rowsOnDate = rows.values.filter { it.entry.date == row.entry.date }.associateBy { it.entry.id }
        val siblings = RecordEntryOrdering.ordered(rowsOnDate.values.map { WorkoutEntryWithSets(it.entry, it.sets) })
            .map { rowsOnDate.getValue(it.entry.id) }
        check(oneBased in 1..siblings.size, AiPlanIssue.COLLISION)
        val list = siblings.filter { it.entry.id != row.entry.id }.toMutableList()
        list.add(oneBased - 1, row)
        if (list == siblings) return
        // Rotate existing slots where possible, leaving every protected row and its order untouched.
        val existing = siblings.map { it.entry.displayOrder }
        val slots = if (existing.all { it > 0 } && existing.distinct().size == existing.size) existing else {
            check(siblings.none { it.protected }, AiPlanIssue.PROTECTED)
            (1..siblings.size).toList()
        }
        list.forEachIndexed { index, item ->
            val nextOrder = slots[index]
            check(!item.protected || item.entry.displayOrder == nextOrder, AiPlanIssue.PROTECTED)
            rows[item.entry.id] = item.copy(entry = item.entry.copy(displayOrder = nextOrder))
        }
    }

    private fun movedLink(old: AiPlanRow, newDate: String, chain: List<Pair<ProgramWorkoutLink, String>>): ProgramWorkoutLink? {
        val link = old.link ?: return null
        val orderConflict = chain.any { (other, date) ->
            other.entryId != link.entryId && other.applicationId == link.applicationId && other.trackId == link.trackId &&
                (other.sequence < link.sequence && date > newDate || other.sequence > link.sequence && date < newDate)
        }
        return if (orderConflict) link.copy(needsReview = true) else link
    }

    private fun applySets(
        entry: Long, profile: AiPlanExercise, old: AiPlanRow?, desired: List<AiPlanSet>, hasKnownLoad: Boolean,
        programDraft: Boolean
    ): List<WorkoutSet> {
        check(desired.size in 1..20, AiPlanIssue.PRESCRIPTION)
        if (programDraft) {
            // A saved program currently has one rest duration per exercise and no second load column.
            check(!profile.dual && desired.map { it.restSeconds }.distinct().size == 1 &&
                desired.all { it.targetRpe?.let { rpe -> rpe.isFinite() && rpe in 1.0..10.0 } != false },
                AiPlanIssue.PRESCRIPTION)
        }
        return desired.mapIndexed { i, set ->
            val current = old?.sets?.getOrNull(i)
            val repsAllowed = profile.repetitions || current?.reps?.let { it > 0 } == true
            val secondsAllowed = profile.seconds || current?.seconds?.let { it > 0 } == true
            check((set.reps != null || set.seconds != null) &&
                (set.reps == null || repsAllowed && set.reps in 1..1000) &&
                (set.seconds == null || secondsAllowed && set.seconds in 1..86_400) &&
                set.restSeconds in 0..1800, AiPlanIssue.PRESCRIPTION)
            check(set.loadKg?.let { it.isFinite() && it in 0.0..1500.0 } != false &&
                set.secondaryKg?.let { profile.dual && it.isFinite() && it in 0.0..1500.0 } != false,
                AiPlanIssue.PRESCRIPTION)
            val validLoad = when (set.loadState) {
                ProgramLoadState.EXPLICIT_LOAD -> set.loadKg?.let { it > 0 || profile.dual } == true &&
                    (hasKnownLoad || current?.weightKg == set.loadKg) &&
                    (profile.load != "NO_NUMERIC_LOAD_DECLARED" || current?.weightKg == set.loadKg) &&
                    (!profile.dual || set.secondaryKg != null)
                ProgramLoadState.REAL_ZERO_LOAD -> set.loadKg == 0.0 && (!profile.dual || set.secondaryKg == 0.0)
                ProgramLoadState.USER_CALIBRATION_REQUIRED -> set.loadKg == null && set.secondaryKg == null &&
                    (profile.load != "NO_NUMERIC_LOAD_DECLARED" || current?.weightKg?.let { it > 0 } == true)
                ProgramLoadState.NOT_APPLICABLE -> set.loadKg == null && set.secondaryKg == null &&
                    (!profile.dual || current?.loadState == ProgramLoadState.NOT_APPLICABLE)
            }
            check(validLoad, AiPlanIssue.PRESCRIPTION)
            val base = current ?: WorkoutSet(entryId = entry, setIndex = i + 1)
            val changed = base.copy(reps = set.reps ?: 0, seconds = set.seconds ?: 0, weightKg = set.loadKg ?: 0.0,
                secondaryWeightKg = set.secondaryKg, loadState = set.loadState, restSecondsOverride = set.restSeconds,
                targetRpeMin = if (programDraft) set.targetRpe else base.targetRpeMin)
            val loadWasChanged = current == null || base.weightKg != changed.weightKg ||
                base.secondaryWeightKg != changed.secondaryWeightKg || base.loadState != changed.loadState
            val prescriptionChanged = loadWasChanged || base.reps != changed.reps || base.seconds != changed.seconds ||
                programDraft && (base.restSecondsOverride != changed.restSecondsOverride || base.targetRpeMin != changed.targetRpeMin)
            if (!prescriptionChanged) changed else changed.copy(
                manualWeight = if (loadWasChanged) set.loadState == ProgramLoadState.EXPLICIT_LOAD else base.manualWeight,
                loadSource = if (!loadWasChanged) base.loadSource else when (set.loadState) {
                    ProgramLoadState.EXPLICIT_LOAD -> ProgramLoadSource.USER_FIXED
                    ProgramLoadState.USER_CALIBRATION_REQUIRED -> ProgramLoadSource.CALIBRATION_REQUIRED
                    else -> ProgramLoadSource.NON_LOAD_METRIC
                }, estimatedLoadKg = null, freshRir = null, expectedRir = null, relativeIntensity = null, evidenceVersion = null)
        }
    }

    private fun currentPrescriptions(old: AiPlanRow, sets: List<WorkoutSet>): List<ProgramPrescriptionSet> {
        val existing = old.prescriptions.map { row ->
            val set = row.plannedSetIndex?.let { i -> sets.getOrNull(i - 1) }
            if (set == null) row.copy(plannedSetIndex = null) else row.copy(
                plannedReps = set.reps, plannedKg = set.weightKg, plannedSeconds = set.seconds,
                plannedTargetRpeMin = set.targetRpeMin, plannedLoadState = set.loadState)
        }
        val recorded = existing.mapNotNull { it.plannedSetIndex }.toSet()
        val lastIndex = existing.maxOfOrNull { it.setIndex } ?: 0
        return existing + sets.filter { it.setIndex !in recorded }.mapIndexed { index, set ->
            ProgramPrescriptionSet(old.entry.id, lastIndex + index + 1, 0, 0.0, 0,
                plannedReps = set.reps, plannedKg = set.weightKg, plannedSeconds = set.seconds,
                plannedSetIndex = set.setIndex, originalExists = false, plannedTargetRpeMin = set.targetRpeMin,
                plannedLoadState = set.loadState)
        }
    }
}
