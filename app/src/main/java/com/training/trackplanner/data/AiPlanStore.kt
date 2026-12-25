package com.training.trackplanner.data

import androidx.room.withTransaction
import com.google.gson.Gson
import com.training.trackplanner.analysis.coach.AiCoachError
import com.training.trackplanner.analysis.coach.AiCoachFailure
import com.training.trackplanner.analysis.coach.AiCoachScope
import com.training.trackplanner.analysis.coach.toCoachInput
import com.training.trackplanner.analysis.insight.AiInsightRequest
import com.training.trackplanner.analysis.insight.AiInsightSnapshot
import com.training.trackplanner.analysis.strengthperformance.StrengthPerformanceRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal const val AI_PLAN_RESTORE_EPOCH = "local.ai-plan.restore-epoch.v1"
private const val LATEST = "local.ai-plan.latest.v2"
private const val JOURNAL = "local.ai-plan.journal.v2."

internal class AiPlanConflict : IllegalStateException()
internal data class AiPlanGoals(val primary: String?, val secondary: List<String>)
internal data class AiPlanCapture(
    val data: AiPlanData, val history: String?, val goals: AiPlanGoals, val focus: AiCoachScope,
    val customHistoryAliases: Map<String, String> = emptyMap()
)

private data class AiPlanJournal(
    val epoch: String?, val before: List<AiPlanRow>, val after: List<AiPlanRow>,
    val pending: List<ProgressionSuggestion>, val pendingAfter: List<ProgressionSuggestion>,
    val tracks: List<ProgramProgressionTrack>, val applications: List<ProgramApplication>,
    val templateBindings: List<ProgramProgressionItem>, val existingProgramKeys: Set<String>,
    val undone: Boolean = false
)

internal class AiPlanStore(
    private val db: TrainingDatabase,
    private val canonical: CanonicalExerciseMetadataRepository,
    private val strength: StrengthPerformanceRegistry,
    private val sourceIdentity: WorkoutSourceIdentityProvider,
    private val runtimeMetadata: suspend (List<Exercise>) -> RuntimeExerciseMetadataCatalog,
    private val history: suspend (AiInsightRequest) -> AiInsightSnapshot
) {
    private val workout = db.workoutDao()
    private val progression = db.programProgressionDao()
    private val meta = db.appMetaDao()
    private val gson = Gson()
    private val objectives by lazy { canonical.badmintonObjectiveCatalog() }
    private val qualities by lazy { canonical.physicalQualityRelations().groupBy { it.exerciseStableKey } }
    private val core by lazy { canonical.coreCatalog() }

    suspend fun capture(
        window: AiPlanWindow, now: Instant, focus: AiCoachScope = AiCoachScope.OVERALL
    ): AiPlanCapture = withContext(Dispatchers.IO) {
        db.withTransaction {
            val data = read(window)
            val request = focus.request(now, window.zone)
            val snapshot = history(request)
            val summary = try {
                snapshot.toCoachInput(request).payload.json
            } catch (failure: AiCoachFailure) {
                if (failure.error != AiCoachError.NoRecords) throw failure
                null
            }
            AiPlanCapture(data, summary, goals(), focus, snapshot.customExerciseAliases())
        }
    }

    suspend fun captureProgram(window: AiPlanWindow, now: Instant, keys: Set<String>): AiPlanCapture =
        withContext(Dispatchers.IO) {
            db.withTransaction {
                val data = read(window, keys, includeFuture = false)
                val focus = AiCoachScope.OVERALL
                val request = focus.request(now, window.zone)
                val snapshot = history(request)
                val summary = try {
                    snapshot.toCoachInput(request).payload.json
                } catch (failure: AiCoachFailure) {
                    if (failure.error != AiCoachError.NoRecords) throw failure
                    null
                }
                AiPlanCapture(data, summary, goals(), focus, snapshot.customExerciseAliases())
            }
        }

    suspend fun needsRecommendation(window: AiPlanWindow): Boolean =
        workout.entriesWithSetsBetween(window.start.toString(), window.end.toString())
            .none { it.sets.isNotEmpty() && !it.entry.aiPlanProtected(it.sets) }

    private suspend fun goals(): AiPlanGoals {
        val profile = db.initialUserProfileDao().profile()
        val primary = profile?.primaryGoal?.takeIf { it in primaryGoalKeys }
        val secondary = profile?.secondaryGoalTags.orEmpty().split('|', ',', ';').map(String::trim)
            .filter { it in primaryGoalKeys && it != primary }.distinct()
        return AiPlanGoals(primary, secondary)
    }

    internal suspend fun read(
        window: AiPlanWindow, extraKeys: Set<String> = emptySet(), includeFuture: Boolean = true
    ): AiPlanData {
        val records = if (includeFuture) workout.entriesWithSetsBetween(window.start.toString(), window.referenceEnd.toString())
            .groupBy { it.entry.date }.values.flatMap(RecordEntryOrdering::ordered) else emptyList()
        val keys = records.map { it.entry.exerciseStableKey }.toSet() + extraKeys
        val resolver = canonical.muscleRoleResolver().withUserOverrides(db.exerciseMetadataUserOverrideDao().all())
        val eligible = canonical.selectableIdentities().map { it.stableKey }.toSet()
        val exercises = db.exerciseDao().allExercises()
        val customExercises = exercises.filter { it.isCustom && (it.isActive && it.archivedAt == null || it.stableKey in keys) }
        val runtime = if (customExercises.isEmpty()) RuntimeExerciseMetadataCatalog.EMPTY else runtimeMetadata(customExercises)
        val profiles = exercises.sortedBy { it.stableKey }.filter {
            it.stableKey in keys || it.isActive && it.archivedAt == null && (it.isCustom || it.stableKey in eligible)
        }.mapIndexed { index, item ->
            val key = item.stableKey
            val approved = if (item.isCustom) null else canonical.identity(key)?.exerciseName
            val dual = key == "split_stance_contralateral_cable_row_dumbbell_press"
            val custom = runtime.resolve(item)?.let { AiCustomExerciseDetails.from(item, it) }
            val metric = custom?.recordingMetric
            val loadedMetric = ExerciseMetadataAdapter.progressMetricBehavior(metric.orEmpty()) in setOf(
                ProgressMetricRuntimeBehavior.LOAD_REPS, ProgressMetricRuntimeBehavior.VOLUME_LOAD,
                ProgressMetricRuntimeBehavior.ESTIMATED_1RM
            ) || metric in setOf("DISTANCE_OR_TIME_LOAD", "QUALITY_LOAD_REPS")
            val mode = item.mode
            val byTime = item.category == "스포츠" || "시간" in mode || metric in setOf(
                "LOAD_REPS_OR_TIME", "REPS_OR_TIME", "TIME_OR_REPS", "TIME", "TIME_OR_COMPLETION",
                "TIME_DISTANCE", "TIME_OR_DISTANCE", "DISTANCE_OR_TIME_LOAD", "TIME_DISTANCE_PACE_OR_INTENSITY",
                "SESSION_DURATION"
            )
            val byReps = "횟수" in mode || "반복" in mode || "중량" in mode && !byTime ||
                loadedMetric && metric != "DISTANCE_OR_TIME_LOAD" ||
                metric in setOf("COUNT_ONLY", "REPS_OR_TIME", "TIME_OR_REPS")
            val meaning = strength.directTarget(key)?.loadSemantics
                ?: strength.proxyLoadings(key).map { it.loadSemantics }.distinct().singleOrNull()
            val load = when {
                dual -> "DUAL_INDEPENDENT_LOAD_KG"
                meaning != null -> meaning.name
                "무게" in mode || "중량" in mode || loadedMetric -> "RECORDED_KG_UNSPECIFIED"
                else -> "NO_NUMERIC_LOAD_DECLARED"
            }
            val coreProfile = core.resolve(key)
            AiPlanExercise(key, if (approved == null) "local-exercise-" + (index + 1) else key,
                item.name, approved ?: ("Exercise " + (index + 1)),
                item.isActive && item.archivedAt == null && (item.isCustom || key in eligible),
                item.category, item.defaultRestSeconds, byReps, byTime, load, dual,
                resolver.lookup(item).relations.map { listOf(it.muscleCode, it.role.name, it.coefficient, it.status.ifBlank { null }) },
                objectives.relations(key).map { listOf(it.objective.name, it.transferLevel.name) },
                qualities[key].orEmpty().map { listOf(it.qualityId.name, it.relationLevel.name, it.regionQualifier.name, it.modeQualifier.name) },
                listOfNotNull(coreProfile?.coreClass?.name, coreProfile?.directTarget?.name), custom)
        }
        val allLinks = progression.links()
        val links = allLinks.associateBy { it.entryId }
        val prescriptions = progression.prescriptions().groupBy { it.entryId }
        val rows = records.map {
            AiPlanRow(it.entry, it.sets.sortedBy { set -> set.setIndex }, links[it.entry.id],
                prescriptions[it.entry.id].orEmpty().sortedBy { rx -> rx.setIndex })
        }
        val chains = rows.mapNotNull { it.link?.let { link -> link.applicationId to link.trackId } }.toSet()
        val crossing = allLinks.filter { (it.applicationId to it.trackId) in chains }
            .sortedBy { it.entryId }.mapNotNull { link -> workout.findEntryById(link.entryId)?.let { link to it.date } }
        val affectedIds = crossing.map { it.first.entryId }.toSet() + rows.map { it.entry.id }
        val suggestions = progression.suggestions().filter { it.sourceEntryId in affectedIds || it.targetEntryId in affectedIds }.sortedBy { it.id }
        val settings = progression.tracks().filter { track -> chains.any { it.second == track.id } }.sortedBy { it.id }
        val actual = workout.entriesWithSetsBetween(window.today.minusDays(364).toString(), window.today.toString())
            .map { it.copy(sets = it.sets.filter(WorkoutSet::isAnalysisEligibleCompletedSet).sortedBy { set -> set.setIndex }) }
            .filter { it.sets.isNotEmpty() }
        val known = actual.filter { it.sets.any { set -> set.weightKg > 0 } }.map { it.entry.exerciseStableKey }.toSet()
        val epoch = meta.value(AI_PLAN_RESTORE_EPOCH)
        val stamp = MessageDigest.getInstance("SHA-256")
            .digest(gson.toJson(listOf(rows, profiles, settings, suggestions, crossing, actual, goals(), epoch)).toByteArray())
            .joinToString("") { "%02x".format(it) }
        return AiPlanData(window, rows, profiles, rows.mapIndexed { i, row -> ("p" + (i+1)) to row.entry.id }.toMap(),
            known, stamp, epoch, suggestions, crossing,
            recentActual = actual.filter { it.entry.date >= window.today.minusDays(27).toString() })
    }

    suspend fun apply(preview: AiPlanPreview, today: LocalDate, zone: ZoneId) = withContext(Dispatchers.IO) {
        val window = preview.data.window
        if (window.today != today || window.zone != zone || preview.changes.isEmpty()) throw AiPlanConflict()
        val dates = preview.changes.flatMap { listOfNotNull(it.before?.entry?.date, it.after?.entry?.date) }
        db.withCloudRevision(CloudMutationScope.aiPlan(dates)) {
            if (meta.value(JOURNAL + preview.requestId) != null) throw AiPlanConflict()
            val current = read(window)
            if (current.revision != preview.data.revision) throw AiPlanConflict()
            val verified = AiPlanSimulation.build(current, preview.answer)
            if (verified.changes != preview.changes || verified.pending != preview.pending) throw AiPlanConflict()
            val after = verified.changes.mapNotNull { change ->
                val replacement = change.after
                val before = change.before
                when {
                    replacement == null -> { remove(checkNotNull(before).entry.id); null }
                    before == null -> add(replacement)
                    else -> { update(before, replacement); checkNotNull(row(replacement.entry.id)) }
                }
            }
            val removed = verified.changes.filter { it.after == null }.map { checkNotNull(it.before).entry.id }.toSet()
            val pendingAfter = verified.pending.mapNotNull {
                if (it.sourceEntryId in removed || it.targetEntryId in removed) {
                    progression.deleteAiPlanSuggestion(it.id)
                    null
                } else it.copy(resolution = ProgressionResolution.STALE).also { stale -> progression.putSuggestion(stale) }
            }
            val before = verified.changes.mapNotNull { it.before }
            val links = before.mapNotNull { it.link }
            val trackKeys = links.map { it.trackId }.toSet()
            val applicationKeys = links.map { it.applicationId }.toSet()
            val programKeys = links.map { it.sourceProgramStableKey }.toSet()
            val tracks = progression.tracks().filter { it.id in trackKeys }
            val applications = progression.applications().filter { it.id in applicationKeys }
            val bindings = progression.items().filter { it.trackId in trackKeys }.sortedBy { it.programItemId }
            val existing = db.programDao().allPrograms().map { it.stableKey }.filter { it in programKeys }.toSet()
            val journal = AiPlanJournal(current.restoreEpoch, before, after, verified.pending, pendingAfter,
                tracks, applications, bindings, existing)
            meta.upsert(AppMeta(JOURNAL + preview.requestId, gson.toJson(journal)))
            meta.upsert(AppMeta(LATEST, preview.requestId))
        }
    }

    private fun AiPlanJournal.matchesDay(day: LocalDate?) =
        day == null || (before + after).all { it.entry.date == day.toString() }

    suspend fun hasUndo(day: LocalDate? = null): Boolean = withContext(Dispatchers.IO) {
        db.withTransaction {
            val journal = latest()?.second ?: return@withTransaction false
            if (!journal.matchesDay(day)) return@withTransaction false
            try {
                verifyUndo(journal)
                true
            } catch (_: AiPlanConflict) {
                false
            }
        }
    }

    suspend fun undo(day: LocalDate? = null) = withContext(Dispatchers.IO) {
        val (key, visible) = latest() ?: throw AiPlanConflict()
        if (!visible.matchesDay(day)) throw AiPlanConflict()
        val dates = (visible.before + visible.after).map { it.entry.date }
        db.withCloudRevision(CloudMutationScope.aiPlan(dates)) {
            val (currentKey, journal) = latest() ?: throw AiPlanConflict()
            if (key != currentKey || visible != journal) throw AiPlanConflict()
            val (missingTracks, missingApplications) = verifyUndo(journal)
            val before = journal.before.associateBy { it.entry.id }
            val after = journal.after.associateBy { it.entry.id }
            // Startup and export can prune a now-unused application or track.
            // Restore only the archived parents after checking template and rule changes.
            missingTracks.forEach { progression.putTrack(it) }
            missingApplications.forEach { progression.putApplication(it) }
            for (id in after.keys - before.keys) remove(id)
            for ((id, original) in before) {
                val changed = after[id]
                if (changed == null) {
                    workout.insertEntry(original.entry)
                    original.sets.forEach { workout.insertSet(it) }
                    original.link?.let { progression.putLink(it) }
                    original.prescriptions.forEach { progression.putPrescription(it) }
                } else update(changed, original)
                if (row(id) != original) throw AiPlanConflict()
            }
            journal.pending.forEach { progression.putSuggestion(it) }
            meta.upsert(AppMeta(JOURNAL + key, gson.toJson(journal.copy(undone = true))))
        }
    }

    private suspend fun verifyUndo(journal: AiPlanJournal): Pair<List<ProgramProgressionTrack>, List<ProgramApplication>> {
        if (journal.undone || journal.epoch != meta.value(AI_PLAN_RESTORE_EPOCH)) throw AiPlanConflict()
        val before = journal.before.associateBy { it.entry.id }
        val after = journal.after.associateBy { it.entry.id }
        for ((id, expected) in after) if (expected.protected || row(id) != expected) throw AiPlanConflict()
        for (id in before.keys - after.keys) if (workout.findEntryById(id) != null) throw AiPlanConflict()
        val suggestions = progression.suggestions()
        val audited = journal.pending.map { it.id }.toSet()
        val affected = before.keys + after.keys
        val tracks = progression.tracks().associateBy { it.id }
        val applications = progression.applications().associateBy { it.id }
        val relevantTracks = journal.tracks.map { it.id }.toSet()
        val affectedProgramKeys = before.values.mapNotNull { it.link?.sourceProgramStableKey }.toSet()
        val remainingProgramKeys = db.programDao().allPrograms().map { it.stableKey }.filter { it in affectedProgramKeys }.toSet()
        val bindings = progression.items().filter { it.trackId in relevantTracks }.sortedBy { it.programItemId }
        if (journal.tracks.any { tracks[it.id]?.let { live -> live != it } == true } ||
            journal.applications.any { applications[it.id]?.let { live -> live != it } == true } ||
            journal.existingProgramKeys != remainingProgramKeys || journal.templateBindings != bindings ||
            suggestions.filter { it.id in audited }.sortedBy { it.id } != journal.pendingAfter.sortedBy { it.id } ||
            suggestions.any {
                it.id !in audited && (it.sourceEntryId in affected || it.targetEntryId in affected ||
                    it.trackId in relevantTracks && it.resolution == ProgressionResolution.PENDING)
            }
        ) throw AiPlanConflict()

        for ((date, original) in before.values.groupBy { it.entry.date }) {
            val neighbors = workout.entriesWithSets(date).filter { it.entry.id !in affected }
            if (original.any { row ->
                val previous = after[row.entry.id]?.entry
                (previous?.date != date || previous.displayOrder != row.entry.displayOrder) &&
                    neighbors.any { it.entry.displayOrder == row.entry.displayOrder }
            }) throw AiPlanConflict()
        }
        return journal.tracks.filter { it.id !in tracks } to journal.applications.filter { it.id !in applications }
    }

    private suspend fun latest(): Pair<String, AiPlanJournal>? {
        val key = meta.value(LATEST) ?: return null
        return meta.value(JOURNAL + key)?.let { key to gson.fromJson(it, AiPlanJournal::class.java) }
    }

    private suspend fun row(id: Long): AiPlanRow? = workout.findEntryById(id)?.let {
        AiPlanRow(it, workout.setsForEntry(id), progression.link(id), progression.prescriptions(id))
    }

    private suspend fun remove(id: Long) {
        workout.deleteSetsForEntry(id)
        workout.deleteEntryById(id)
    }

    private suspend fun add(row: AiPlanRow): AiPlanRow {
        val id = workout.insertEntry(row.entry.copy(id = 0, createdAt = System.currentTimeMillis(),
            backupSourceId = sourceIdentity.newWorkoutSourceId(), sessionStableKey = UUID.randomUUID().toString()))
        row.sets.forEach { workout.insertSet(it.copy(id = 0, entryId = id)) }
        return checkNotNull(row(id))
    }

    private suspend fun update(before: AiPlanRow, after: AiPlanRow) {
        if (before.entry != after.entry) workout.updateEntry(after.entry)
        if (before.sets != after.sets) {
            val kept = after.sets.map { it.id }.filter { it > 0 }.toSet()
            before.sets.filter { it.id !in kept }.forEach { workout.deleteSet(it) }
            val prior = before.sets.associateBy { it.id }
            after.sets.forEach {
                if (it.id == 0L || it.id !in prior) workout.insertSet(it)
                else if (it != prior[it.id]) workout.updateSet(it)
            }
        }
        if (after.link != before.link) after.link?.let { progression.putLink(it) }
        if (before.prescriptions != after.prescriptions) {
            val onlyBefore = before.prescriptions.map { it.setIndex }.toSet() - after.prescriptions.map { it.setIndex }.toSet()
            onlyBefore.forEach { progression.deleteAiPlanPrescription(after.entry.id, it) }
            after.prescriptions.forEach { progression.putPrescription(it) }
        }
    }
}
