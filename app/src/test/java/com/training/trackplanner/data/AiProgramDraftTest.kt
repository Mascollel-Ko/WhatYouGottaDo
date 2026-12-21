package com.training.trackplanner.data

import com.training.trackplanner.analysis.coach.AiCoachScope
import com.training.trackplanner.data.v22.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AiProgramDraftTest {
    @Test fun sixCommandsInMultipleBlocksPreserveItemIdentityAndRejectRecoveryDays() {
        val cutoff = LocalDate.parse("2026-12-20")
        val keys = listOf("a", "b", "c", "d", "e")
        val exercises = keys.associateWith { Exercise(it, "Exercise $it", "근력운동", mode = "중량/횟수",
            equipment = "BODYWEIGHT", metadataConfidence = "HIGH", planningEligibility = "PROGRAM") }
        val runtime = RuntimeExerciseMetadataCatalog.of(exercises.values.map(RuntimeExerciseMetadataDefaults::forExercise))
        val block = BBlockProgramDefinition(listOf(BBlockDefinition(weeks = 3), BBlockDefinition(weeks = 2)), listOf(2))
        val request = newBBalancedGenerationRequest("Synthetic", 3, cutoff, 60, false,
            BBalancedGoalImportance(4,3,2,1), block, availableEquipment = setOf("BODYWEIGHT"))
        val draftRequest = ProgramSkeletonRequest("Synthetic", ProgramGoal.STRENGTH, 3, 60,
            setOf("BODYWEIGHT"), "", 0.0, "AUTO", ProgramPeriodizationType.AUTO, 6)
        val template = emptyProgramSkeleton(draftRequest, emptyMap()).copy(durationDays = block.durationDays)
        val track = ProgramProgressionTrack("track", "draft", "a", "A")
        val binding = DraftProgressionBinding(track.id, "logical-a", ProgressionLinkMode.EXISTING,
            ProgressionSignature("a", 2, "5,5", 50.0, null, null))
        fun item(key: String, week: Int, day: Int, order: Int) = draftItemForExercise(exercises.getValue(key),
            runtime.resolveByStableKey(key)!!, week, day, order).copy(localId = key, setCount = 2, reps = 5, weightKg = 50.0,
            setPrescriptions = List(2) { ProgramSetPrescription(it + 1, 5, 50.0, 0, 7.0) })
        val original = template.copy(items = listOf(item("a",1,1,1).copy(progressionBinding = binding),
            item("b",1,1,2), item("c",1,3,1), item("d",6,2,1)),
            progressionSessions = listOf(DraftProgressionSession(track, ProgressionAuthority.USER_EXPLICIT)))
        val window = AiProgramDraft.window(original, request, ZoneId.of("Asia/Seoul"))
        val profiles = keys.map { AiPlanExercise(it,it,"Exercise $it","Exercise $it",true,"근력운동",60,true,false,
            "EXTERNAL_LOAD",false,emptyList(),emptyList(),emptyList(),emptyList()) }
        val capture = AiPlanCapture(AiPlanData(window, emptyList(), profiles, emptyMap(), keys.toSet(), "fixture", null,
            emptyList(), emptyList()), null, AiPlanGoals(null,emptyList()), AiCoachScope.OVERALL)
        val adapter = AiProgramDraft(original, request, capture, exercises, runtime, setOf("a"))
        val data = adapter.capture.data
        assertEquals(37, window.referenceDays)
        assertEquals(2, adapter.recoveryDates().size)
        fun ref(k: String) = data.rows.first { it.entry.exerciseStableKey == k }.entry.id.let { "p$it" }
        fun date(k: String) = data.rows.first { it.entry.exerciseStableKey == k }.entry.date
        val sets = listOf(AiPlanSet(6,null,50.0,null,90,ProgramLoadState.EXPLICIT_LOAD,7.5),
            AiPlanSet(6,null,50.0,null,90,ProgramLoadState.EXPLICIT_LOAD,7.5))
        fun cmd(k: String, type: AiPlanType, to: String? = null, replacement: String? = null, order: Int? = null,
            rx: List<AiPlanSet> = emptyList()) = AiPlanCommand(k,type,date(k),ref(k),k,replacement,to,order,rx)
        val destination = window.start.plusDays(4).toString()
        val commands = listOf(cmd("a",AiPlanType.MOVE_ITEM,to = destination),
            cmd("a",AiPlanType.UPDATE_PRESCRIPTION,rx = sets),
            cmd("c",AiPlanType.REMOVE_PLANNED_ITEM),
            cmd("d",AiPlanType.REPLACE_EXERCISE,replacement = "e",rx = sets),
            AiPlanCommand("add",AiPlanType.ADD_EXERCISE,destination,null,"b",null,null,null,sets),
            cmd("a",AiPlanType.REORDER_ITEM,order = 2))
        // Keep the existing target's dependent move/update/reorder together with its new sibling.
        val answer = AiPlanAnswer("fixture",AiPlanDecision.CHANGE,"Assessment","Proposal",commands.map { it.copy(batch = "together") })
        val revised = adapter.apply(answer)
        val a = revised.items.single { it.localId == "a" }
        assertEquals(binding,a.progressionBinding)
        assertEquals(5,a.dayOfWeek)
        assertEquals(2,a.orderIndex)
        assertEquals(7.5,a.setPrescriptions.first().targetRpeMin!!,0.0)
        assertTrue(revised.items.none { it.localId == "c" || it.localId == "d" })
        assertTrue(revised.items.single { it.exerciseStableKey == "e" }.progressionBinding == null)
        assertEquals(original.progressionSessions,revised.progressionSessions)
        assertEquals(4,original.items.size)
        assertEquals(1,original.items.first().dayOfWeek)
        val bad = answer.copy(commands = listOf(cmd("a",AiPlanType.MOVE_ITEM,to = adapter.recoveryDates().first())))
        assertThrows(IllegalArgumentException::class.java) { adapter.apply(bad) }
    }
}
