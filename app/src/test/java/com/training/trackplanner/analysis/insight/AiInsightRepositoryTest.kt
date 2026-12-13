package com.training.trackplanner.analysis.insight

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.training.trackplanner.analysis.badminton.BadmintonPracticeCatalog
import com.training.trackplanner.analysis.lab.AnalysisMetricRegistry
import com.training.trackplanner.analysis.trends.TrendMetricId
import com.training.trackplanner.data.DailyCheckIn
import com.training.trackplanner.data.InitialUserProfile
import com.training.trackplanner.data.ProgramApplication
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.ProgramPrescriptionSet
import com.training.trackplanner.data.ProgramWorkoutLink
import com.training.trackplanner.data.ProgressionBase
import com.training.trackplanner.data.ProgressionMode
import com.training.trackplanner.data.ProgressionRole
import com.training.trackplanner.data.ProgressionRule
import com.training.trackplanner.data.SeedData
import com.training.trackplanner.data.TrainingDatabase
import com.training.trackplanner.data.TrainingRepository
import com.training.trackplanner.data.WorkoutEntry
import com.training.trackplanner.data.WorkoutSet
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertNotEquals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class AiInsightRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val zone = ZoneId.of("Asia/Seoul")
    private val cutoff = LocalDate.of(2026, 12, 6)
    private val now = Instant.parse("2026-12-07T03:00:00Z")
    private val request = AiInsightRequest(cutoff, now = now, zone = zone)

    @Test fun productionAuthoritiesProvideReviewableSyntheticPayloads() = runBlocking {
        val reportDir = File("build/reports/ai-insight").apply { mkdirs() }
        val entries = mutableListOf<String>()
        val fixtures = listOf("empty", "sparse", "strength", "badminton", "mixed", "long_progress", "recent_spike",
            "irregular_missing", "long_break", "declining", "manual_plan", "moved_plan", "unconfirmed",
            "load_semantics", "custom_text", "large_history")
        for (name in fixtures) {
            val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
            try {
                db.exerciseDao().insertAll(SeedData.exercises(context))
                val repository = TrainingRepository(db, context)
                val expected = populate(db, name)
                if (name == "mixed" || name == "strength") repository.rebuildStrengthAnalysisFromRawHistory()
                val before = db.workoutDao().allEntriesWithSets()
                val memoryBefore = usedMemory()
                val started = System.nanoTime()
                val snapshot = repository.aiInsightSnapshot(request)
                val captureMs = (System.nanoTime() - started) / 1_000_000
                assertEquals(before, db.workoutDao().allEntriesWithSets())
                for (level in AiInsightLevel.entries) {
                    val renderStarted = System.nanoTime()
                    val payload = snapshot.payload(level)
                    val renderMs = (System.nanoTime() - renderStarted) / 1_000_000
                    val json = JsonParser.parseString(payload.json).asJsonObject
                    val current = json.getAsJsonArray("periods")[1].asJsonObject.getAsJsonObject("current")
                    assertEquals(expected, current.get("completedSets").asInt)
                    assertTrue(payload.utf8Bytes <= level.maxBytes)
                    assertEquals(payload.utf8Bytes, payload.json.toByteArray(Charsets.UTF_8).size)
                    assertEquals(payload, snapshot.payload(level))
                    for (forbidden in listOf("fixture@example.invalid", "PRIVATE_SENTINEL", "\"backupSourceId\"",
                        "\"sessionStableKey\"", "\"entryId\"", "\"sleepHours\"", "\"bodyWeightKg\"", "NaN", "Infinity")) {
                        assertFalse(forbidden, payload.json.contains(forbidden))
                    }
                    val weekly = json.getAsJsonObject("weekly")
                    val columns = weekly.getAsJsonArray("columns").size()
                    weekly.getAsJsonArray("rows").forEach { row ->
                        assertEquals(columns, row.asJsonObject.getAsJsonArray("values").size())
                    }
                    if (name == "empty") assertEquals("NO_RECORD", current.get("quality").asString)
                    if (name == "moved_plan" || name == "manual_plan") {
                        val plan = json.getAsJsonObject("plan")
                        assertEquals(1, plan.get("knownOriginalSets").asInt)
                        assertEquals(1, plan.get("changedTargetSets").asInt)
                        assertEquals(1, plan.get("linkedConfirmedSets").asInt)
                    }
                    if (name == "load_semantics" && level == AiInsightLevel.EXTENDED) {
                        val evidence = json.getAsJsonObject("evidence")
                        val bases = evidence.getAsJsonArray("exercises").associate {
                            val exercise = it.asJsonObject
                            exercise.get("exercise").asString to exercise.get("loadBasis").asString
                        }
                        val samples = evidence.getAsJsonArray("sessions").map {
                            val session = it.asJsonObject
                            bases.getValue(session.get("exercise").asString) to
                                session.getAsJsonArray("sets").first().asJsonObject.get("recordedKg").asDouble
                        }
                        assertTrue(samples.any { it.first == "IMPLEMENT_TOTAL_LOAD" && it.second == 60.0 })
                        assertTrue(samples.any { it.first.startsWith("BODYWEIGHT_") && it.second == 0.0 })
                        assertTrue(samples.any { it.first == "RECORDED_KG_UNSPECIFIED" && it.second == 30.0 })
                    }
                    if (name == "badminton") assertFalse(json.getAsJsonObject("metricDictionary").has("STRENGTH_PERFORMANCE"))
                    File(reportDir, "$name-${level.name.lowercase()}.json").writeText(payload.json)
                    entries += listOf(name, level.name, before.size, payload.utf8Bytes, payload.estimatedTokens,
                        captureMs, renderMs, usedMemory() - memoryBefore).joinToString("\t")
                }
                if (name == "mixed") verifyMixed(repository, db, snapshot)
            } finally {
                db.close()
            }
        }
        File(reportDir, "measurements.tsv").writeText(
            "fixture\tlevel\tentries\tutf8Bytes\testimatedTokens\tcaptureMs\trenderMs\tprocessHeapDeltaBytes\n" +
                entries.joinToString("\n") + "\n"
        )
        File(reportDir, "runtime-metrics.tsv").writeText(
            "id\tlabel\tdefinition\tunit\tcategory\n" + AnalysisMetricRegistry.descriptors.joinToString("\n") {
                listOf(it.id.name, it.displayName, it.description, it.unit.orEmpty(), it.category.name).joinToString("\t")
            } + "\n"
        )
    }

    @Test fun periodBoundaryPartialWeekAndMissingNumbersRemainDistinguishable() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val repository = TrainingRepository(db, context)
            for (ago in listOf(0L, 6L, 7L, 13L)) lift(db, cutoff.minusDays(ago), 80.0)
            lift(db, cutoff.plusDays(1), 140.0)
            val json = document(repository.aiInsightSnapshot(request))
            val first = json.getAsJsonArray("periods")[0].asJsonObject
            assertEquals(2, first.getAsJsonObject("current").get("completedSets").asInt)
            assertEquals(2, first.getAsJsonObject("previous").get("completedSets").asInt)
            assertEquals(0.0, first.getAsJsonObject("comparison").getAsJsonObject("completedSets")
                .get("percent").asDouble, 0.0)
            assertFalse(first.getAsJsonObject("current").has("badmintonMinutes"))
            val today = AiInsightRequest(now = now, zone = zone, domains = setOf(AiInsightDomain.STRENGTH))
            val todayJson = document(repository.aiInsightSnapshot(today))
            val periods = todayJson.getAsJsonArray("periods")
            assertEquals("INCOMPLETE_PERIOD", periods[0].asJsonObject.getAsJsonObject("comparison").get("quality").asString)
            assertFalse(todayJson.getAsJsonObject("weekly").getAsJsonArray("rows").last().asJsonObject.get("complete").asBoolean)
            assertFalse(todayJson.has("tissue"))
            assertTrue(insightObject("missing" to Double.NaN).get("missing").isJsonNull)
        } finally { db.close() }
    }

    private suspend fun verifyMixed(repository: TrainingRepository, db: TrainingDatabase, snapshot: AiInsightSnapshot) {
        val json = document(snapshot)
        val latest = json.getAsJsonObject("weekly").getAsJsonArray("rows").last().asJsonObject
        val columns = json.getAsJsonObject("weekly").getAsJsonArray("columns").map { it.asString }
        val ofi = repository.calendarOfiByDate(cutoff.minusDays(6).toString(), cutoff.toString())
        assertEquals(ofi.values.average(), latest.getAsJsonArray("values")[columns.indexOf("ofi")].asDouble, .011)
        val canonical = repository.performanceTrendSummary().badmintonPracticeDailyLoads
            .filter { it.date in cutoff.minusDays(6)..cutoff }.sumOf { it.durationMinutes }
        assertEquals(canonical, latest.getAsJsonArray("values")[columns.indexOf("badmintonMinutes")].asDouble, .011)
        assertTrue(snapshot.localObservations.isNotEmpty())
        assertTrue(json.getAsJsonObject("tissue").getAsJsonArray("items").size() > 0)
        assertTrue(json.getAsJsonObject("strengthEstimates").getAsJsonArray("targets").any { it.asJsonObject.has("medianKg") })
        assertEquals(snapshot.inputFingerprint, repository.aiInsightSnapshot(request).inputFingerprint)
        val actual = db.workoutDao().allEntriesWithSets().first { it.sets.isNotEmpty() }
        db.workoutDao().updateEntry(actual.entry.copy(notes = "PRIVATE_SENTINEL changed notes only"))
        assertEquals(snapshot.inputFingerprint, repository.aiInsightSnapshot(request).inputFingerprint)
        val pastSet = actual.sets.first()
        db.workoutDao().updateSet(pastSet.copy(reps = pastSet.reps + 2))
        assertNotEquals(snapshot.inputFingerprint, repository.aiInsightSnapshot(request).inputFingerprint)
    }

    private suspend fun populate(db: TrainingDatabase, name: String): Int {
        val profile = InitialUserProfile(primaryGoal = "STRENGTH_GAIN", freeNote = "PRIVATE_SENTINEL")
        if (name != "empty") db.initialUserProfileDao().upsert(profile)
        suspend fun repeatLifts(weeks: Int, load: (Int) -> Double) {
            for (week in weeks - 1 downTo 0) lift(db, cutoff.minusWeeks(week.toLong()).minusDays(4), load(week))
        }
        suspend fun sport(day: LocalDate, minutes: Int, lesson: Boolean = false) {
            val key = if (lesson) BadmintonPracticeCatalog.BADMINTON_LESSON_STABLE_KEY else BadmintonPracticeCatalog.BADMINTON_STABLE_KEY
            lift(db, day, 0.0, key, rpe = 6.5, duration = minutes * 60, category = "스포츠")
        }
        when (name) {
            "empty" -> Unit
            "sparse" -> lift(db, cutoff.minusDays(1), 90.0, rpe = null)
            "strength" -> repeatLifts(8) { 110.0 }
            "badminton" -> for (week in 0L..7L) sport(cutoff.minusWeeks(week), 75)
            "mixed" -> {
                repeatLifts(20) { 125.0 - it }
                for (week in 0L..19L) {
                    sport(cutoff.minusWeeks(week).minusDays(2), if (week < 4) 110 else 70)
                    sport(cutoff.minusWeeks(week), 40, lesson = true)
                    lift(db, cutoff.minusWeeks(week).minusDays(1), 60.0, "ex_a61f1e96", rpe = 7.5)
                }
                db.dailyCheckInDao().upsert(DailyCheckIn(cutoff.toString(), sleepHours = 7.25, bodyWeightKg = 76.5,
                    overallFatigue = 2, note = "fixture@example.invalid"))
                lift(db, cutoff.minusDays(4), 145.0, rpe = 10.0, reps = 1)
            }
            "long_progress" -> repeatLifts(48) { 150.0 - it * 1.2 }
            "recent_spike" -> {
                repeatLifts(20) { 115.0 }
                for (day in 0L..6L) sport(cutoff.minusDays(day), 100)
            }
            "irregular_missing" -> for (days in listOf(1L, 11L, 24L, 52L, 143L)) lift(db, cutoff.minusDays(days), 85.0, rpe = null)
            "long_break" -> {
                for (weeks in 12L..31L) lift(db, cutoff.minusWeeks(weeks), 120.0)
                lift(db, cutoff, 100.0)
            }
            "declining" -> repeatLifts(12) { 85.0 + it * 2 }
            "manual_plan", "moved_plan" -> {
                val id = lift(db, cutoff.minusDays(10), 100.0)
                val dao = db.programProgressionDao()
                dao.putApplication(ProgramApplication(id = "fixture-app", programStableKey = "PRIVATE_SENTINEL_PROGRAM",
                    programName = "PRIVATE_SENTINEL", startDate = cutoff.minusDays(12).toString()))
                dao.putLink(ProgramWorkoutLink(id, "fixture-app", "PRIVATE_SENTINEL_PROGRAM", "PRIVATE_SENTINEL",
                    "PRIVATE_SENTINEL", 1, 1, "untracked", "PRIVATE_SENTINEL", 0, ProgressionRole.MAIN,
                    ProgressionMode.DIRECT, ProgressionBase.UNIFORM, null, false, ProgressionRule()))
                dao.putPrescription(ProgramPrescriptionSet(id, 1, originalReps = 5, originalKg = 95.0, originalSeconds = 0,
                    plannedKg = 100.0, originalTargetRpeMin = 7.0, plannedTargetRpeMin = 7.5))
                if (name == "moved_plan") {
                    val entry = checkNotNull(db.workoutDao().findEntryById(id))
                    db.workoutDao().updateEntry(entry.copy(date = cutoff.minusDays(2).toString()))
                }
            }
            "unconfirmed" -> {
                lift(db, cutoff, 105.0)
                lift(db, cutoff, 999.0, confirmed = false)
                lift(db, cutoff, 999.0, state = ProgramLoadState.USER_CALIBRATION_REQUIRED)
            }
            "load_semantics" -> {
                // The assistance exercise has no canonical load profile. Give it a real custom identity in Room.
                val assistance = SeedData.exercises(context).first().copy(stableKey = "fixture-assistance-unknown",
                    name = "PRIVATE_SENTINEL assistance", isCustom = true)
                db.exerciseDao().insertAll(listOf(assistance))
                lift(db, cutoff.minusDays(3), 60.0, "ex_a61f1e96")
                lift(db, cutoff.minusDays(2), 10.0, "ex_e41f4c2b")
                lift(db, cutoff.minusDays(1), 0.0, "ex_6466fe77", state = ProgramLoadState.REAL_ZERO_LOAD)
                lift(db, cutoff, 30.0, "fixture-assistance-unknown")
            }
            "custom_text" -> {
                val custom = SeedData.exercises(context).first().copy(stableKey = "custom fixture@example.invalid",
                    name = "PRIVATE_SENTINEL \"[]<>한글", isCustom = true)
                db.exerciseDao().insertAll(listOf(custom))
                lift(db, cutoff, 12.0, custom.stableKey)
                lift(db, cutoff.minusDays(5), 13.0, custom.stableKey)
            }
            "large_history" -> for (day in 0L..449L) {
                lift(db, cutoff.minusDays(day), 105.0 + (day % 9))
                if (day % 2 == 0L) sport(cutoff.minusDays(day), 45)
            }
        }
        return db.workoutDao().entriesWithSetsBetween(cutoff.minusDays(27).toString(), cutoff.toString())
            .sumOf { row -> row.sets.count { it.confirmed && it.loadState != ProgramLoadState.USER_CALIBRATION_REQUIRED } }
    }

    private suspend fun lift(db: TrainingDatabase, day: LocalDate, kg: Double, key: String = "barbell_back_squat",
        rpe: Double? = 7.0, duration: Int = 0, category: String = "근력운동", reps: Int = 5,
        confirmed: Boolean = true, state: ProgramLoadState = ProgramLoadState.EXPLICIT_LOAD): Long {
        val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val dao = db.workoutDao()
        val id = dao.insertEntry(WorkoutEntry(date = day.toString(), exerciseStableKey = key, exerciseName = "PRIVATE_SENTINEL",
            category = category, notes = "fixture@example.invalid", createdAt = time, performedAt = time,
            firstConfirmedAt = time.takeIf { confirmed }, completedAt = time.takeIf { confirmed }))
        dao.insertSet(WorkoutSet(entryId = id, setIndex = 1, reps = if (duration > 0) 0 else reps, weightKg = kg,
            rpe = rpe, seconds = duration, confirmed = confirmed, loadState = state))
        return id
    }

    private fun document(snapshot: AiInsightSnapshot): JsonObject =
        JsonParser.parseString(snapshot.payload(AiInsightLevel.COMPACT).json).asJsonObject

    private fun usedMemory(): Long = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }
}
