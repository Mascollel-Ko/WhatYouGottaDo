package com.training.trackplanner.data.v22

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.training.trackplanner.analysis.coach.AiPlanWire
import com.training.trackplanner.analysis.coach.AiProgramStage
import com.training.trackplanner.analysis.coach.AiProgramState
import com.training.trackplanner.analysis.coach.AiWorkoutTransfer
import com.training.trackplanner.analysis.coach.jsonObject
import com.training.trackplanner.data.*
import com.training.trackplanner.skeletonFromProgram
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class AiProgramIntegrationTest {
    @Test fun generatedDraftIsReevaluatedAndApprovedIndependentlyWithoutCalendarWrites() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repository = TrainingRepository(db, context)
            repository.seedIfNeeded()
            val asOf = LocalDate.now()
            val squat = "barbell_back_squat"
            val bench = "barbell_bench_press"
            val deadlift = "barbell_deadlift"
            listOf(squat to 110.0, bench to 72.5, deadlift to 140.0).forEachIndexed { index, (key, kg) ->
                repeat(4) { week ->
                    val date = asOf.minusWeeks(week + 1L).plusDays(index.toLong())
                    val exercise = requireNotNull(db.exerciseDao().allExercises().firstOrNull { it.stableKey == key })
                    val entry = db.workoutDao().insertEntry(WorkoutEntry(date = date.toString(),
                        exerciseStableKey = key, exerciseName = exercise.name, category = exercise.category,
                        completedAt = 1L))
                    repeat(3) { set ->
                        db.workoutDao().insertSet(WorkoutSet(entryId = entry, setIndex = set + 1,
                            reps = 5, weightKg = kg, rpe = 7.0, confirmed = true))
                    }
                }
            }
            val request = newBBalancedGenerationRequest("Synthetic four week B", 3, asOf, 60, false,
                BBalancedGoalImportance(4, 3, 2, 3), availableEquipment = setOf(
                    "BODYWEIGHT", "맨몸", "BARBELL", "바벨", "플레이트", "랙", "벤치",
                    "DUMBBELL", "덤벨", "KETTLEBELL", "케틀벨", "MACHINE", "머신",
                    "케이블", "케이블 머신", "PULL-UP BAR", "철봉"),
                shadowPlateOneSideKg = 1.25, shadowDumbbellIncrementKg = 1.0, shadowMachineIncrementKg = 2.5)
            val generated = repository.generateV22Program(request)
            val proposed = requireNotNull(generated.bCoachMultiobjectiveProposal) {
                generated.bCoachMultiobjectiveDecision?.fallbackReason.orEmpty()
            }
            val source = requireNotNull(proposed.accept(requireNotNull(proposed.decision.proposalFingerprint),
                generated.skeleton).skeleton)
            val before = db.workoutDao().allEntriesWithSets()
            val session = repository.prepareAiProgram(request, source, proposed.decision)
            val data = session.draft.capture.data
            assertEquals(source.items.size, data.rows.size)
            assertEquals(28, data.window.referenceDays)
            val item = data.rows.first { row -> row.sets.size >= 2 && row.sets.all { it.reps > 0 } &&
                !data.exercises.first { it.key == row.entry.exerciseStableKey }.dual }
            val profile = data.exercises.first { it.key == item.entry.exerciseStableKey }
            val ref = data.aliases.entries.single { it.value == item.entry.id }.key
            fun answer(target: Double) = AiPlanAnswer("synthetic-response", AiPlanDecision.CHANGE,
                "Synthetic correction", "Adjust only target effort", listOf(
                    AiPlanCommand("adjust", AiPlanType.UPDATE_PRESCRIPTION, item.entry.date, ref, profile.ref,
                        null, null, null, (item.sets + List(if (target < 7) 1 else 2) { item.sets.last() }).map { set ->
                            AiPlanSet(set.reps.takeIf { it > 0 }, set.seconds.takeIf { it > 0 },
                                set.weightKg.takeIf { set.loadState in setOf(ProgramLoadState.EXPLICIT_LOAD, ProgramLoadState.REAL_ZERO_LOAD) },
                                null, item.entry.restSeconds, set.loadState, target)
                        })
                ))
            val review = session.review(listOf(answer(6.25), answer(7.25), answer(6.25)), "example:free", "Example")
            assertEquals(review.excluded.toString(), 3, review.candidates.size)
            assertTrue(review.excluded.any { "동일" in it })
            val changed = review.candidates[1]
            val other = review.candidates[2]
            val running = AiProgramState(stage = AiProgramStage.Requesting, generation = request)
            assertSame(running, running.resume())
            assertSame(running, running.options())
            assertTrue(running.canResume)
            val ready = running.completed(review).copy(selectedId = other.id, week = 3, day = 2)
            val reopenedReview = ready.options().copy(stage = AiProgramStage.Error).resume()
            assertEquals(ready, reopenedReview)
            assertSame(review, reopenedReview.review)
            assertTrue(reopenedReview.canApply(source))
            assertFalse(reopenedReview.canApply(changed.skeleton))
            assertFalse(reopenedReview.canApply(source.copy(suggestedName = "different program")))
            assertFalse(ready.options().canApply(source))
            assertFalse(AiProgramState(generation = request).canResume)
            assertEquals("ORIGINAL", ready.completed(review).selectedId)
            assertNull(ready.completed(review).week)
            assertNotEquals(changed.skeleton.aiProgramPrescriptionSignature(), other.skeleton.aiProgramPrescriptionSignature())
            assertEquals(source.items.sumOf { it.setCount } + 1, changed.skeleton.items.sumOf { it.setCount })
            assertEquals(source.items.sumOf { it.setCount } + 2, other.skeleton.items.sumOf { it.setCount })
            assertNotEquals(review.candidates[0].evaluation.baseAxes, changed.evaluation.baseAxes)
            assertEquals(source.items.map { it.localId }.toSet(), changed.skeleton.items.map { it.localId }.toSet())
            val proposal = requireNotNull(changed.proposal)
            val approval = proposal.accept(requireNotNull(proposal.decision.proposalFingerprint), source)
            assertTrue(approval.accepted)
            assertFalse(proposal.accept(requireNotNull(proposal.decision.proposalFingerprint),
                source.copy(suggestedName = "changed")).accepted)
            val accepted = requireNotNull(approval.skeleton)
            val program = repository.saveGeneratedProgram(null, accepted)
            val reopened = skeletonFromProgram(repository.programEditorSnapshot(program))
            assertEquals(accepted.items.map { it.weekNumber to it.dayOfWeek }.sortedBy { it.toString() },
                reopened.items.map { it.weekNumber to it.dayOfWeek }.sortedBy { it.toString() })
            assertTrue(reopened.items.flatMap(ProgramSetPrescriptionResolver::resolve).any { it.targetRpeMin == 6.25 })
            assertEquals(before, db.workoutDao().allEntriesWithSets())
            val out = File("build/reports/ai-program-synthetic").apply { mkdirs() }
            val planFormat = context.assets.open("ai-plan/response.json").bufferedReader().use { checkNotNull(jsonObject(it.readText())) }
            val schema = AiPlanWire.programSchema(planFormat)
            for (mode in AiProgramMode.entries) {
                val payload = AiPlanWire.programInput(session, "fixture-" + mode.name, mode)
                val transfer = AiWorkoutTransfer.program(payload)
                assertFalse(transfer.json.contains(source.suggestedName))
                assertTrue(transfer.json.contains("\"targetRpe\""))
                assertFalse(transfer.json.contains(source.items.first().localId))
                out.resolve(mode.name.lowercase() + "-input.json").writeText(transfer.json)
            }
            out.resolve("schema.json").writeText(schema.toString())
            out.resolve("comparison.txt").writeText(review.candidates.joinToString("\n") {
                it.title + " sets=" + it.skeleton.items.sumOf { row -> row.setCount } +
                    " maxMinutes=" + it.evaluation.maximumDayMinutes + " losses=" + it.evaluation.baseAxes
            })
            // A locally replayed actual API answer can be validated using the same generated draft.
            val replay = out.resolve("responses")
            if (replay.isDirectory) {
                for (mode in AiProgramMode.entries) {
                    val path = replay.resolve(mode.name.lowercase() + ".json")
                    if (!path.isFile) continue
                    val rawInput = AiPlanWire.programInput(session, "fixture-" + mode.name, mode)
                    val transfer = AiWorkoutTransfer.program(rawInput)
                    val answers = AiPlanWire.programAnswers(path.readText(), "fixture-" + mode.name,
                        mode.maximumCandidates, session.draft.commandLimit).map(transfer.axis::restore)
                    val actual = session.review(answers, "verified-synthetic", "OpenRouter")
                    out.resolve(mode.name.lowercase() + "-replayed.txt").writeText(
                        actual.candidates.joinToString("\n") { it.title + " sets=" + it.skeleton.items.sumOf { row -> row.setCount } +
                            " maxMinutes=" + it.evaluation.maximumDayMinutes + " losses=" + it.evaluation.baseAxes } +
                            "\nRejected: " + actual.excluded.joinToString("\n"))
                }
            }
        } finally {
            db.close()
        }
    }
}
