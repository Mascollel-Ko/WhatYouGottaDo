package com.training.trackplanner.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.training.trackplanner.analysis.coach.AiCoachFailure
import com.training.trackplanner.analysis.coach.AiPlanWire
import com.training.trackplanner.analysis.coach.AiPlanStage
import com.training.trackplanner.analysis.coach.AiPlanViewState
import com.training.trackplanner.analysis.coach.AiCoachScope
import com.training.trackplanner.analysis.coach.AiWorkoutTransfer
import com.training.trackplanner.analysis.coach.jsonObject
import com.training.trackplanner.analysis.coach.toCoachInput
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class AiPlanStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.parse("2026-12-06")
    private val zone = ZoneId.of("Asia/Seoul")
    private val squat = "barbell_back_squat"
    private val bench = "barbell_bench_press"
    private val curl = "ex_2822ec2e"

    @Test fun realProgramApplicationKeepsExecutionGraphAndSupportsAllSixCommands() = runBlocking {
        fixture { db, repository, program ->
            val window = AiPlanWindow(today, zone, 4)
            val capture = repository.aiPlan.capture(window, Instant.parse("2026-12-06T13:00:00Z"))
            val source = capture.data
            val confirmed = db.workoutDao().entriesWithSets("2026-12-04").single()
            assertEquals(140.0, confirmed.sets.first().weightKg, 0.0)
            assertEquals(28, aiPlanWeeks(window, source.rows, source.exercises).sumOf { it.days + it.emptyDays })
            val before = source.rows
            val week1Squats = before.filter { it.entry.exerciseStableKey == squat }.take(3)
            val week1Bench = before.first { it.entry.exerciseStableKey == bench }
            val lastInWeek2 = before.last { it.entry.exerciseStableKey == bench && it.entry.date <= "2026-12-20" }
            val retainedSetIds = week1Squats[0].sets.map { it.id }
            val applyCommands = listOf(
                command(source, week1Squats[0], AiPlanType.UPDATE_PRESCRIPTION, sets = List(4) {
                    AiPlanSet(6, null, 142.5, null, 105, ProgramLoadState.EXPLICIT_LOAD)
                }),
                command(source, week1Bench, AiPlanType.REORDER_ITEM, order = 1),
                command(source, week1Squats[1], AiPlanType.MOVE_ITEM, to = "2026-12-10"),
                command(source, week1Squats[2], AiPlanType.REMOVE_PLANNED_ITEM),
                command(source, lastInWeek2, AiPlanType.REPLACE_EXERCISE, replacement = curl, sets = calibrationSets()),
                AiPlanCommand("add", AiPlanType.ADD_EXERCISE, "2026-12-12", null, curl, null, null, null, calibrationSets())
            )
            val originalProgram = db.programDao().findProgram(program)
            val originalTemplate = db.programDao().itemsForProgram(program)
            val untouched = db.workoutDao().entriesWithSets("2027-02-08")
            val beforeRecord = db.workoutDao().allEntriesWithSets()
            val beforeLinks = db.programProgressionDao().links().sortedBy { it.entryId }
            val beforePrescriptions = db.programProgressionDao().prescriptions().sortedWith(compareBy({ it.entryId }, { it.setIndex }))
            val pending = db.programProgressionDao().suggestions().single { it.targetEntryId == week1Squats[0].entry.id }
            val preview = preview(source, applyCommands)
            val shown = AiPlanViewState(window = window).completed(preview, "synthetic", "example")
            val editing = shown.editing(window.copy(weeks = 1))
            assertNull(editing.preview)
            val running = editing.copy(stage = AiPlanStage.Requesting)
            assertSame(running, running.reopen(window))
            val resumed = editing.copy(stage = AiPlanStage.Error).reopen(window)
            assertSame(preview, resumed.preview)
            assertEquals(window, resumed.window)
            assertEquals("synthetic", resumed.modelUsed)
            assertEquals("example", resumed.providerUsed)
            assertNull(editing.reopen(window.copy(today = today.plusDays(1))).recent)
            assertNull(shown.editing(window.copy(zone = ZoneId.of("UTC"))).recent)
            assertTrue(preview.excluded.toString(), preview.excluded.isEmpty())
            val byDate = preview.calendarComparison()
            val timeline = byDate.values.flatten()
            assertTrue(timeline.any { it.kind == AiPlanCalendarKind.Existing })
            assertTrue(timeline.any { it.kind == AiPlanCalendarKind.Added })
            assertTrue(timeline.any { it.kind == AiPlanCalendarKind.Changed })
            assertTrue(timeline.any { it.kind == AiPlanCalendarKind.Removed })
            assertTrue(byDate.getValue(week1Squats[1].entry.date).any {
                it.row.entry.id == week1Squats[1].entry.id && it.kind == AiPlanCalendarKind.MovedOut
            })
            assertTrue(byDate.getValue("2026-12-10").any {
                it.row.entry.id == week1Squats[1].entry.id && it.kind == AiPlanCalendarKind.MovedIn
            })
            assertTrue(pending in preview.pending)
            assertEquals(beforeRecord, db.workoutDao().allEntriesWithSets())
            repository.aiPlan.apply(preview, today, zone)
            assertThrows(AiPlanConflict::class.java) { runBlocking { repository.aiPlan.apply(preview, today, zone) } }

            val adjusted = db.workoutDao().setsForEntry(week1Squats[0].entry.id)
            assertEquals(retainedSetIds, adjusted.take(3).map { it.id })
            assertTrue(adjusted.all { !it.confirmed && it.weightKg == 142.5 && it.reps == 6 && it.restSecondsOverride == 105 })
            val link = db.programProgressionDao().link(week1Squats[0].entry.id)
            assertEquals(week1Squats[0].link, link)
            assertTrue(db.programProgressionDao().prescriptions(week1Squats[0].entry.id).take(3).all {
                it.originalKg == 145.0 && it.originalReps == 5 && it.plannedKg == 142.5 && it.plannedReps == 6
            })
            assertFalse(db.programProgressionDao().prescriptions(week1Squats[0].entry.id).last().originalExists)
            val moved = db.workoutDao().findEntryById(week1Squats[1].entry.id)
            assertEquals("2026-12-10", moved?.date)
            assertEquals(week1Squats[1].entry.sessionStableKey, moved?.sessionStableKey)
            assertEquals(week1Squats[1].link, db.programProgressionDao().link(week1Squats[1].entry.id))
            assertNull(db.workoutDao().findEntryById(week1Squats[2].entry.id))
            assertNull(db.workoutDao().findEntryById(lastInWeek2.entry.id))
            assertEquals(week1Bench.link, db.programProgressionDao().link(week1Bench.entry.id))
            assertEquals(week1Bench.entry.id, RecordEntryOrdering.ordered(db.workoutDao().entriesWithSets(week1Bench.entry.date)).first().entry.id)
            val added = db.workoutDao().allEntriesWithSets().filter { it.entry.exerciseStableKey == curl }
            assertEquals(2, added.size)
            for (entry in added) {
                assertNull(db.programProgressionDao().link(entry.entry.id))
                assertTrue(entry.sets.all { it.loadState == ProgramLoadState.USER_CALIBRATION_REQUIRED && !it.confirmed })
            }
            assertEquals(confirmed, db.workoutDao().entriesWithSets("2026-12-04").single())
            assertEquals(untouched, db.workoutDao().entriesWithSets("2027-02-08"))
            assertEquals(originalProgram, db.programDao().findProgram(program))
            assertEquals(originalTemplate, db.programDao().itemsForProgram(program))
            assertEquals(ProgressionResolution.STALE, db.programProgressionDao().suggestions().single { it.id == pending.id }.resolution)
            assertFalse(ProgramProgressionService(db).resolve(pending.id, ProgressionResolution.ACCEPTED))
            val reviewer = TrainingRepository(db, context).aiPlan
            reviewer.undo()
            assertEquals(beforeRecord, db.workoutDao().allEntriesWithSets())
            assertEquals(beforeLinks, db.programProgressionDao().links().sortedBy { it.entryId })
            assertEquals(beforePrescriptions, db.programProgressionDao().prescriptions().sortedWith(compareBy({ it.entryId }, { it.setIndex })))
            assertEquals(pending, db.programProgressionDao().suggestions().single { it.id == pending.id })
            assertFalse(reviewer.hasUndo())
        }
    }

    @Test fun rejectsDependentConflictsAndPreservesProtectedEntriesWhileKeepingIndependentChanges() = runBlocking {
        fixture { db, repository, _ ->
            val window = AiPlanWindow(today, zone, 1)
            val initial = repository.aiPlan.read(window)
            val protected = initial.rows.first { it.entry.exerciseStableKey == squat }
            db.workoutDao().updateSet(protected.sets.first().copy(confirmed = true, rpe = 8.0))
            val captured = repository.aiPlan.read(window)
            val other = captured.rows.first { it.entry.exerciseStableKey == bench }
            val unrelated = captured.rows.first { it.entry.date == "2026-12-09" }
            val valid = command(captured, other, AiPlanType.UPDATE_PRESCRIPTION, sets = List(3) {
                AiPlanSet(5, null, 145.0, null, 110, ProgramLoadState.EXPLICIT_LOAD)
            })
            val blocked = command(captured, protected, AiPlanType.REMOVE_PLANNED_ITEM).copy(batch = "dependent")
            val dependent = command(captured, unrelated, AiPlanType.REMOVE_PLANNED_ITEM).copy(batch = "dependent")
            val outOfRange = command(captured, captured.rows.last(), AiPlanType.REMOVE_PLANNED_ITEM)
            val preview = preview(captured, listOf(valid, blocked, dependent, outOfRange))
            assertEquals(listOf(AiPlanIssue.PROTECTED, AiPlanIssue.PROTECTED, AiPlanIssue.RANGE), preview.excluded.map { it.issue })
            assertEquals(listOf(other.entry.id), preview.changes.map { it.before?.entry?.id })
            repository.aiPlan.apply(preview, today, zone)
            assertEquals(captured.rows.first { it.entry.id == protected.entry.id }.sets, db.workoutDao().setsForEntry(protected.entry.id))
            assertNotNull(db.workoutDao().findEntryById(unrelated.entry.id))
            val set = db.workoutDao().setsForEntry(other.entry.id).first()
            db.workoutDao().updateSet(set.copy(confirmed = true))
            assertThrows(AiPlanConflict::class.java) { runBlocking { repository.aiPlan.undo() } }
            assertTrue(db.workoutDao().findSetById(set.id)?.confirmed == true)
        }
    }

    @Test fun approvalRechecksRestoreEpochAndRelatedDataButAllowsAnOutsidePlanEdit() = runBlocking {
        fixture { db, repository, _ ->
            val window = AiPlanWindow(today, zone, 1)
            val input = repository.aiPlan.read(window)
            val target = input.rows.first { it.entry.exerciseStableKey == bench }
            val remove = command(input, target, AiPlanType.REMOVE_PLANNED_ITEM)
            val proposal = preview(input, listOf(remove))
            val unrelated = db.workoutDao().entriesWithSets("2027-02-08").first().sets.first()
            db.workoutDao().updateSet(unrelated.copy(reps = 11))
            repository.aiPlan.apply(proposal, today, zone)
            repository.aiPlan.undo()
            val newInput = repository.aiPlan.read(window)
            val retry = preview(newInput, listOf(command(newInput, target, AiPlanType.REMOVE_PLANNED_ITEM)))
            db.appMetaDao().upsert(AppMeta(AI_PLAN_RESTORE_EPOCH, "new-restore"))
            assertThrows(AiPlanConflict::class.java) { runBlocking { repository.aiPlan.apply(retry, today, zone) } }
            assertNotNull(db.workoutDao().findEntryById(target.entry.id))
            assertFalse(BackupAppMetaPolicy.isSourceOverwriteAllowed("local.ai-plan.journal.v1.any"))
        }
    }


    @Test fun transactionFailureRollsBackAnEarlierCommandWithoutConsumingApproval() = runBlocking {
        fixture { db, repository, _ ->
            val window = AiPlanWindow(today, zone, 1)
            val input = repository.aiPlan.read(window)
            val first = input.rows.first()
            val target = input.rows.first { it.entry.exerciseStableKey == bench }
            val source = db.workoutDao().allEntriesWithSets()
            val commands = listOf(
                command(input, first, AiPlanType.UPDATE_PRESCRIPTION, sets = List(3) {
                    AiPlanSet(6, null, 142.5, null, 120, ProgramLoadState.EXPLICIT_LOAD)
                }),
                command(input, target, AiPlanType.REMOVE_PLANNED_ITEM)
            )
            val proposed = preview(input, commands)
            assertEquals(2, proposed.changes.size)
            val sql = db.openHelper.writableDatabase
            sql.execSQL("CREATE TRIGGER reject_test_removal BEFORE DELETE ON workout_entries WHEN OLD.id = " +
                target.entry.id + " BEGIN SELECT RAISE(ABORT, 'synthetic store failure'); END")
            try {
                assertThrows(android.database.sqlite.SQLiteConstraintException::class.java) {
                    runBlocking { repository.aiPlan.apply(proposed, today, zone) }
                }
                assertEquals(source, db.workoutDao().allEntriesWithSets())
                assertFalse(repository.aiPlan.hasUndo())
            } finally {
                sql.execSQL("DROP TRIGGER reject_test_removal")
            }
            repository.aiPlan.apply(proposed, today, zone)
            assertTrue(repository.aiPlan.hasUndo())
            repository.aiPlan.undo()
            assertEquals(source, db.workoutDao().allEntriesWithSets())
        }
    }



    @Test fun latestUndoRestoresParentsPrunedAfterLastLinkedCalendarItemWasDeleted() = runBlocking {
        fixture { db, repository, _ ->
            val child = db.workoutDao().entriesWithSets("2026-12-09").single()
            val graph = db.programProgressionDao()
            val original = checkNotNull(graph.link(child.entry.id))
            val detachedTrack = graph.tracks().single { it.id == original.trackId }
                .copy(id = "test-single-remaining-track", programStableKey = "test-deleted-template")
            val detachedApplication = ProgramApplication(id = "test-single-remaining-app",
                programStableKey = "test-deleted-template", programName = "Synthetic old program", startDate = "2026-12-09")
            graph.putTrack(detachedTrack)
            graph.putApplication(detachedApplication)
            val onlyLink = original.copy(applicationId = detachedApplication.id,
                sourceProgramStableKey = detachedApplication.programStableKey, trackId = detachedTrack.id)
            graph.putLink(onlyLink)
            val window = AiPlanWindow(today, zone, 1)
            val input = repository.aiPlan.read(window)
            val target = input.rows.single { it.entry.id == child.entry.id }
            val approval = preview(input, listOf(command(input, target, AiPlanType.REMOVE_PLANNED_ITEM)))
            repository.aiPlan.apply(approval, today, zone)
            repository.reconcileProgressionOrphans()
            assertTrue(graph.tracks().none { it.id == detachedTrack.id })
            assertTrue(graph.applications().none { it.id == detachedApplication.id })
            TrainingRepository(db, context).aiPlan.undo()
            assertEquals(child, db.workoutDao().entriesWithSets("2026-12-09").single())
            assertEquals(onlyLink, graph.link(child.entry.id))
            assertEquals(detachedTrack, graph.tracks().single { it.id == detachedTrack.id })
            assertEquals(detachedApplication, graph.applications().single { it.id == detachedApplication.id })
            assertEquals(target.prescriptions, graph.prescriptions(child.entry.id))
        }
    }



    @Test fun completedAdjustedWorkoutBecomesTheNextRealProgressionEvidence() = runBlocking {
        fixture { db, repository, _ ->
            val window = AiPlanWindow(today, zone, 1)
            val input = repository.aiPlan.read(window)
            val target = input.rows.first { it.entry.exerciseStableKey == squat }
            val link = checkNotNull(target.link)
            val past = db.workoutDao().entriesWithSets("2026-12-04").single()
            val next = input.rows.first {
                it.link?.trackId == link.trackId && it.entry.date > target.entry.date
            }
            val dao = db.programProgressionDao()
            val chain = dao.links().filter { it.applicationId == link.applicationId && it.trackId == link.trackId }
            for (member in chain) {
                dao.putLink(member.copy(mode = ProgressionMode.CUSTOM, basePolicy = ProgressionBase.UNIFORM,
                    needsReview = false, rule = ProgressionRule(incrementKg = 2.5)))
                if (member.sequence < link.sequence) {
                    db.workoutDao().setsForEntry(member.entryId).forEach {
                        if (!it.confirmed) db.workoutDao().updateSet(it.copy(confirmed = true, rpe = 7.0))
                    }
                }
            }
            val current = repository.aiPlan.read(window)
            val planRow = current.rows.single { it.entry.id == target.entry.id }
            val edit = command(current, planRow,
                AiPlanType.UPDATE_PRESCRIPTION, sets = List(4) {
                    AiPlanSet(6, null, 142.5, null, 120, ProgramLoadState.EXPLICIT_LOAD)
                })
            val destination = "2026-12-08"
            val move = command(current, planRow, AiPlanType.MOVE_ITEM, to = destination).copy(batch = "move")
            val reorder = command(current, planRow, AiPlanType.REORDER_ITEM, order = 1).copy(date = destination)
            val combined = preview(current, listOf(edit, reorder, move))
            assertTrue(combined.excluded.toString(), combined.excluded.isEmpty())
            assertEquals(1, combined.changes.size)
            assertEquals(142.5 * 6 * 4, aiPlanDoses(combined.rows, current.exercises.associateBy { it.key },
                destination, destination).getValue(squat).volumeKgReps)
            repository.aiPlan.apply(combined, today, zone)
            assertEquals(destination, db.workoutDao().findEntryById(target.entry.id)?.date)
            assertEquals(planRow.link, dao.link(target.entry.id))
            assertEquals(planRow.entry.sessionStableKey, db.workoutDao().findEntryById(target.entry.id)?.sessionStableKey)
            assertTrue(db.workoutDao().setsForEntry(target.entry.id).none { it.confirmed })
            for (set in db.workoutDao().setsForEntry(target.entry.id)) {
                repository.updateSet(set.copy(confirmed = true, rpe = 7.0)
                    .edit(RecordSetField.CONFIRMATION, RecordSetField.RPE))
            }
            ProgramProgressionService(db).refresh()
            val suggestion = dao.suggestions().single {
                it.targetEntryId == next.entry.id && it.resolution == ProgressionResolution.PENDING
            }
            assertEquals(target.entry.id, suggestion.sourceEntryId)
            assertEquals(142.5, checkNotNull(suggestion.previousActualKg), 0.0)
            assertEquals(145.0, checkNotNull(suggestion.suggestedKg), 0.0)
            assertEquals(past, db.workoutDao().entriesWithSets("2026-12-04").single())
            assertFalse(repository.aiPlan.hasUndo())
            assertThrows(AiPlanConflict::class.java) { runBlocking { repository.aiPlan.undo() } }
        }
    }

    @Test fun duplicateKeysOnOneDateAndConflictingCommandsUseIndividualIdentities() = runBlocking {
        fixture { db, repository, _ ->
            val input = repository.aiPlan.read(AiPlanWindow(today, zone, 1))
            val source = input.rows.first { it.entry.exerciseStableKey == squat }
            val neighbor = input.rows.first { it.entry.exerciseStableKey == bench && it.entry.date == source.entry.date }
            val remove = command(input, neighbor, AiPlanType.REMOVE_PLANNED_ITEM)
            val conflict = command(input, neighbor, AiPlanType.UPDATE_PRESCRIPTION, sets = calibrationSets()).copy(batch = "edit")
            val replacement = command(input, source, AiPlanType.REPLACE_EXERCISE, replacement = bench, sets = calibrationSets())
            val add = AiPlanCommand("independent", AiPlanType.ADD_EXERCISE, source.entry.date, null,
                bench, null, null, null, calibrationSets().take(1))
            val original = db.workoutDao().entriesWithSets(source.entry.date)
            val proposal = preview(input, listOf(remove, replacement, conflict, add))
            assertEquals(listOf(AiPlanIssue.COLLISION, AiPlanIssue.COLLISION), proposal.excluded.map { it.issue })
            assertEquals(3, proposal.changes.size)
            assertTrue(proposal.repeatedPrescriptions().isEmpty())
            val identical = preview(input, listOf(replacement, add.copy(sets = replacement.sets)))
            assertEquals(2, identical.repeatedPrescriptions().single().count)
            repository.aiPlan.apply(proposal, today, zone)
            val rows = db.workoutDao().entriesWithSets(source.entry.date).filter { it.entry.exerciseStableKey == bench }
            assertEquals(3, rows.size)
            assertEquals(3, rows.map { it.entry.id }.distinct().size)
            assertEquals(listOf(1, 2, neighbor.sets.size).sorted(), rows.map { it.sets.size }.sorted())
            assertEquals(neighbor.link, db.programProgressionDao().link(neighbor.entry.id))
            for (new in rows.filterNot { it.entry.id == neighbor.entry.id }) {
                assertNull(db.programProgressionDao().link(new.entry.id))
            }
            assertTrue(repository.aiPlan.hasUndo())
            repository.aiPlan.undo()
            assertEquals(original, db.workoutDao().entriesWithSets(source.entry.date))
        }
    }


    @Test fun recommendsAcrossOneTwoOrFourEmptyWeeksAndKeepsPreviewApplyUndo() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val workouts = db.workoutDao()
            val recorded = workouts.insertEntry(WorkoutEntry(date = "2026-12-16", exerciseStableKey = squat,
                exerciseName = "스쿼트", category = "근력운동"))
            workouts.insertSet(WorkoutSet(entryId = recorded, setIndex = 1, reps = 5, weightKg = 140.0, confirmed = true))
            val later = workouts.insertEntry(WorkoutEntry(date = "2027-01-28", exerciseStableKey = bench,
                exerciseName = "벤치프레스", category = "근력운동"))
            workouts.insertSet(WorkoutSet(entryId = later, setIndex = 1, reps = 6, weightKg = 90.0))
            val store = TrainingRepository(db, context).aiPlan
            val now = Instant.parse("2026-12-18T10:05:00Z")
            val original = workouts.allEntriesWithSets()
            for (weeks in listOf(1, 2, 4)) {
                val window = AiPlanWindow(now.atZone(zone).toLocalDate(), zone, weeks)
                assertTrue(store.needsRecommendation(window))
                val capture = store.capture(window, now)
                assertTrue(AiPlanWire.input(capture, "req").contains("RECOMMEND_NEW_PLAN"))
                val noChange = AiPlanAnswer(UUID.randomUUID().toString(), AiPlanDecision.INSUFFICIENT_DATA, "none", "none", emptyList())
                val draft = AiPlanRecommendation.preview(capture.data, noChange, true)
                assertTrue(draft.answer.fromRecentHistory)
                assertEquals(weeks, draft.changes.size)
                assertEquals(setOf(AiPlanCalendarKind.Added), draft.calendarComparison().values.flatten().map { it.kind }.toSet())
                assertTrue(draft.changes.all { it.before == null && window.allows(checkNotNull(it.after).entry.date) })
                assertTrue(draft.changes.all {
                    val set = checkNotNull(it.after).sets.single()
                    !set.confirmed && set.loadState == ProgramLoadState.USER_CALIBRATION_REQUIRED
                })
                assertEquals(original, workouts.allEntriesWithSets())
                store.apply(draft, window.today, zone)
                assertFalse(store.needsRecommendation(window))
                assertEquals(weeks, workouts.allEntriesWithSets().size - original.size)
                store.undo()
                assertEquals(original, workouts.allEntriesWithSets())
            }
        } finally {
            db.close()
        }
    }

    @Test fun onlySelectedDatesDecideRecommendationAndModelAddsToUnoccupiedDates() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val workouts = db.workoutDao()
            val protected = workouts.insertEntry(WorkoutEntry(date = "2026-12-20", exerciseStableKey = squat,
                exerciseName = "스쿼트", category = "근력운동", completedAt = 1L))
            workouts.insertSet(WorkoutSet(entryId = protected, setIndex = 1, reps = 4, confirmed = true))
            val future = workouts.insertEntry(WorkoutEntry(date = "2026-12-28", exerciseStableKey = bench,
                exerciseName = "벤치프레스", category = "근력운동"))
            workouts.insertSet(WorkoutSet(entryId = future, setIndex = 1, reps = 6))
            val store = TrainingRepository(db, context).aiPlan
            val now = Instant.parse("2026-12-18T10:05:00Z")
            val oneWeek = AiPlanWindow(now.atZone(zone).toLocalDate(), zone, 1)
            assertTrue(store.needsRecommendation(oneWeek))
            assertFalse(store.needsRecommendation(oneWeek.copy(weeks = 2)))
            val capture = store.capture(oneWeek, now)
            assertNull(capture.history)
            assertTrue(capture.data.rows.any { it.entry.id == future })
            fun add(date: String) = AiPlanCommand(date, AiPlanType.ADD_EXERCISE, date,
                null, squat, null, null, null, calibrationSets())
            val answer = AiPlanAnswer("request", AiPlanDecision.CHANGE, "assessment", "proposal",
                listOf(add("2026-12-20"), add("2026-12-21"), add("2026-12-28")))
            val draft = AiPlanRecommendation.preview(capture.data, answer, true)
            assertFalse(draft.answer.fromRecentHistory)
            assertEquals("2026-12-21", draft.changes.single().after?.entry?.date)
            assertEquals(setOf(AiPlanIssue.PROTECTED, AiPlanIssue.RANGE), draft.excluded.map { it.issue }.toSet())
            val twoWeek = store.capture(oneWeek.copy(weeks = 2), now)
            assertTrue(AiPlanWire.input(twoWeek, "req").contains("ADJUST_EXISTING_PLAN"))
        } finally {
            db.close()
        }
    }

    @Test fun customExerciseEditorMetadataReachesPlanProgramAndCoachUnderLocalAliases() = runBlocking {
        fixture { db, repository, _ ->
            val draft = repository.exerciseEditorData(null)
            val privateName = "Private example title"
            val privateNote = "private free text should stay local"
            val key = repository.saveExerciseEditor(draft.copy(
                exercise = draft.exercise.copy(name = privateName, description = privateNote,
                    movementPattern = MovementPattern.HINGE.name),
                metadata = draft.metadata.copy(progressMetricType = "LOAD_REPS",
                    badmintonTransferLevel = "SUPPORTIVE",
                    badmintonTransferType = MetadataTokenField.parse("DECELERATION|$privateNote"),
                    badmintonSkillTargets = MetadataTokenField.parse("DECELERATION_CONTROL"),
                    badmintonPhysicalQualities = MetadataTokenField.parse("LOWER_PULL")),
                muscleRoles = listOf(UserMuscleRoleCodec.entry("", "HAMSTRINGS", CanonicalMuscleRole.PRIMARY))
            ))
            val entry = db.workoutDao().insertEntry(WorkoutEntry(date = today.minusDays(1).toString(),
                exerciseStableKey = key, exerciseName = privateName, category = draft.exercise.category, completedAt = 1L))
            db.workoutDao().insertSet(WorkoutSet(entryId = entry, setIndex = 1,
                reps = 10, weightKg = 20.0, rpe = 7.0, confirmed = true))
            val now = Instant.parse("2026-12-06T13:00:00Z")
            val window = AiPlanWindow(today, zone, 4)
            val capture = repository.aiPlan.capture(window, now)
            val profile = capture.data.exercises.single { it.key == key }
            assertTrue(profile.selectable)
            assertTrue(profile.repetitions)
            assertEquals("RECORDED_KG_UNSPECIFIED", profile.load)
            assertEquals(listOf("HAMSTRINGS"), profile.muscle.map { it[0] })
            assertTrue(profile.badminton.isEmpty())
            assertEquals(listOf("DECELERATION"), profile.custom?.badmintonTransferRoles)

            val planJson = AiWorkoutTransfer.plan(AiPlanWire.input(capture, "custom-fixture")).json
            val body = requireNotNull(jsonObject(planJson))
            val metadata = body.getAsJsonObject("catalog").getAsJsonObject("customMetadata").getAsJsonObject(profile.ref)
            assertEquals("LOAD_REPS", metadata.get("recordingMetric").asString)
            val links = body.getAsJsonObject("history").getAsJsonObject("customExerciseCatalogRefs")
            assertTrue(links.entrySet().any { it.value.asString == profile.ref })

            val commands = listOf(AiPlanCommand("custom", AiPlanType.ADD_EXERCISE, window.start.toString(),
                null, profile.ref, null, null, null,
                List(2) { AiPlanSet(10, null, 20.0, null, 60, ProgramLoadState.EXPLICIT_LOAD) }))
            val preview = preview(capture.data, commands)
            assertTrue(preview.excluded.toString(), preview.excluded.isEmpty())
            assertEquals(key, preview.changes.single().after?.entry?.exerciseStableKey)

            val programCapture = repository.aiPlan.captureProgram(window.copy(draftStart = window.start, draftDays = 28),
                now, emptySet())
            assertTrue(programCapture.data.rows.isEmpty())
            assertEquals(profile.custom, programCapture.data.exercises.single { it.key == key }.custom)

            val request = AiCoachScope.OVERALL.request(now, zone)
            val input = repository.aiInsightSnapshot(request).toCoachInput(request)
            val coachJson = AiWorkoutTransfer.coach(input.payload.json, input.customExerciseMetadata).json
            assertTrue(requireNotNull(jsonObject(coachJson)).has("customExerciseMetadata"))
            for (payload in listOf(planJson, coachJson)) {
                assertTrue("Saved custom classification missing", "DECELERATION_CONTROL" in payload)
                assertFalse("Private custom identity was sent", key in payload || privateName in payload || privateNote in payload)
            }
        }
    }

    @Test fun todayOnlyUsesLocalDateAndProtectsEveryStartedEntry() = runBlocking {
        fixture { db, repository, _ ->
            val store = repository.aiPlan
            val date = today.plusDays(1)
            val window = AiPlanWindow(date, zone, 1, todayOnly = true)
            assertEquals(date, window.start)
            assertEquals(date, window.end)
            assertEquals(date, window.referenceEnd)
            assertFalse(window.allows(today.toString()))
            assertFalse(window.allows(date.plusDays(1).toString()))
            val source = store.read(window)
            val row = source.rows.first { it.entry.exerciseStableKey == squat }
            val edit = command(source, row, AiPlanType.UPDATE_PRESCRIPTION, sets = List(4) {
                AiPlanSet(6, null, 142.5, null, 105, ProgramLoadState.EXPLICIT_LOAD)
            })
            val proposal = preview(source, listOf(edit))
            assertEquals(proposal.excluded.toString(), 1, proposal.changes.size)
            val transfer = AiWorkoutTransfer.plan("""{"asOfLocalDate":"2026-12-07","applyWindow":["2026-12-07","2026-12-07"]}""")
            val shifted = proposal.answer.copy(commands = listOf(edit.copy(date = "2000-01-03"), edit.copy(date = "2000-01-04")))
            assertEquals(listOf(date.toString(), ""), transfer.axis.restore(shifted).commands.map { it.date })
            assertEquals("", AiWorkoutTransfer.Axis(date).restore(shifted).commands.first().date)
            assertTrue(preview(source, listOf(edit.copy(date = "2026-12-08"))).changes.isEmpty())
            assertTrue(preview(source, listOf(command(source, row, AiPlanType.REMOVE_PLANNED_ITEM))).changes.isEmpty())
            val future = db.workoutDao().entriesWithSets("2026-12-09")
            store.apply(proposal, date, zone)
            assertTrue(store.hasUndo(date))
            assertFalse(store.hasUndo(today))
            assertEquals(future, db.workoutDao().entriesWithSets("2026-12-09"))
            store.undo(date)
            val refreshed = store.read(window)
            val waiting = preview(refreshed, listOf(edit))
            assertEquals(1, waiting.changes.size)
            db.workoutDao().updateSet(row.sets.first().copy(confirmed = true))
            assertTrue(runCatching { store.apply(waiting, date, zone) }.exceptionOrNull() is AiPlanConflict)
            assertTrue(preview(store.read(window), listOf(edit)).changes.isEmpty())
            assertTrue(db.workoutDao().setsForEntry(row.entry.id).any { it.confirmed })
        }
    }

    @Test fun boundaryAndUntrustedWireValidation() {
        for (weeks in listOf(1, 2, 4)) {
            val window = AiPlanWindow(LocalDate.parse("2026-12-30"), zone, weeks)
            assertEquals("2026-12-31", window.start.toString())
            assertEquals("2027-01-27", window.referenceEnd.toString())
            assertTrue(window.allows(window.end.toString()))
            assertFalse(window.allows(window.end.plusDays(1).toString()))
        }
        val response = """{"requestId":"req","status":"NO_CHANGE","assessment":"1","proposal":"2","commands":[]}"""
        assertEquals(AiPlanDecision.NO_CHANGE, AiPlanWire.answer(response, "req").status)
        for (wrong in listOf(response.dropLast(1), response.replace("\"proposal\"", "\"assessment\""),
            response.replace("NO_CHANGE", "CHANGE"), response.replace("\"req\"", "\"wrong\""))
        ) assertThrows(AiCoachFailure::class.java) { AiPlanWire.answer(wrong, "req") }
    }

    private suspend fun fixture(block: suspend (TrainingDatabase, TrainingRepository, Long) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val template = manualSessionDraft(145.0)
            val items = (1..12).flatMap { week ->
                template.items.map { item ->
                    val key = if (item.exerciseStableKey == "squat") squat else bench
                    item.copy(localId = item.localId + "-" + week, weekNumber = week, exerciseStableKey = key,
                        progressionBinding = null)
                }
            }
            val generated = template.copy(durationDays = 84, items = items, progressionSessions = emptyList())
                .reconcileProgression(setOf(squat, bench))
            val workout = db.workoutDao()
            val source = WorkoutSourceIdentityProvider(db, db.appMetaDao(), workout)
            val plan = ProgramPlanService(db, db.exerciseDao(), workout, db.programDao(), { it }, { emptySet() },
                workoutSourceIdentityProvider = source)
            val program = plan.saveGeneratedProgram(null, generated)
            // Apply the full 12-week template through the normal program pipeline.
            plan.applyProgramToDates(program, "2026-11-30", ProgramApplyMode.Append)
            val confirmed = workout.entriesWithSets("2026-12-04").single()
            val links = db.programProgressionDao().links()
            val target = workout.entriesWithSets("2026-12-07").first { it.entry.exerciseStableKey == squat }
            assertTrue(links.size >= 40)
            val targetLink = links.single { it.entryId == target.entry.id }
            confirmed.sets.forEach { workout.updateSet(it.copy(confirmed = true, weightKg = 140.0, rpe = 7.0)) }
            val completed = workout.entriesWithSets("2026-12-04").single()
            val sourceLink = links.single { it.entryId == completed.entry.id }
            assertEquals(targetLink.trackId, sourceLink.trackId)
            db.programProgressionDao().putSuggestion(ProgressionSuggestion(applicationId = targetLink.applicationId,
                trackId = targetLink.trackId, sourceEntryId = completed.entry.id, targetEntryId = target.entry.id,
                previousActualKg = 140.0, currentPlanKg = 145.0, suggestedKg = 142.5, judgmentRpe = 7.0,
                direction = ProgressionDirection.INCREASE, reasons = "test", evidenceHash = "test", rule = targetLink.rule))
            block(db, TrainingRepository(db, context), program)
        } finally {
            db.close()
        }
    }

    private fun calibrationSets() = List(2) { AiPlanSet(10, null, null, null, 80, ProgramLoadState.USER_CALIBRATION_REQUIRED) }

    private fun preview(data: AiPlanData, commands: List<AiPlanCommand>) = AiPlanSimulation.build(data,
        AiPlanAnswer(UUID.randomUUID().toString(), AiPlanDecision.CHANGE, "Synthetic", "Synthetic", commands))

    private fun command(
        data: AiPlanData, target: AiPlanRow, type: AiPlanType, to: String? = null, order: Int? = null,
        replacement: String? = null, sets: List<AiPlanSet> = emptyList()
    ) = AiPlanCommand("change-" + target.entry.id, type, target.entry.date,
        data.aliases.entries.single { it.value == target.entry.id }.key, target.entry.exerciseStableKey, replacement, to, order, sets)
}
