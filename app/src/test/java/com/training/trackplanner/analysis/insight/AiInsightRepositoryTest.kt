package com.training.trackplanner.analysis.insight

import com.training.trackplanner.analysis.coach.AiCoachScope
import com.training.trackplanner.analysis.coach.toCoachInput

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.training.trackplanner.analysis.badminton.BadmintonPracticeCatalog
import com.training.trackplanner.analysis.lab.AnalysisMetricRegistry
import com.training.trackplanner.analysis.trends.TrendMetricId
import com.training.trackplanner.analysis.trends.StrengthPerformanceIndexCalculator
import com.training.trackplanner.analysis.trends.WeeklyAnalysisAggregator
import com.training.trackplanner.analysis.trends.WeeklyAnalysisWindow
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
import com.training.trackplanner.data.SmashSpeedRecord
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

    @Test fun coachScopesKeepSharedContextAndPreserveDifferentPrimaryEvidence() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            populate(db, "mixed")
            populate(db, "manual_plan")
            lift(db, cutoff.minusDays(4), 20.0, "dumbbell_single_leg_rdl")
            db.smashSpeedDao().upsert(SmashSpeedRecord(date = cutoff.minusDays(5).toString(), speedKmh = 160.0))
            val repository = TrainingRepository(db, context)
            repository.rebuildStrengthAnalysisFromRawHistory()
            val results = AiCoachScope.entries.associateWith { scope ->
                val request = scope.request(now, zone)
                val payload = repository.aiInsightSnapshot(request).toCoachInput(request).payload
                assertTrue(payload.utf8Bytes <= 48_000)
                JsonParser.parseString(payload.json).asJsonObject
            }
            for (data in results.values) {
                assertTrue(data.has("ofiAtCutoff"))
                assertTrue(data.has("tissue"))
                assertTrue(data.has("plan"))
                assertTrue(data.getAsJsonObject("weekly").getAsJsonObject("values").has("badmintonLoad"))
            }
            val overall = results.getValue(AiCoachScope.OVERALL)
            assertTrue(overall.has("badminton") && overall.has("strengthEstimates"))
            val badminton = results.getValue(AiCoachScope.BADMINTON)
            assertTrue(badminton.has("badminton"))
            assertFalse(badminton.has("strengthEstimates"))
            val courtSeries = badminton.getAsJsonObject("weekly").getAsJsonObject("values")
            assertTrue(courtSeries.has("SMASH_SPEED_BEST"))
            assertTrue(courtSeries.keySet().any { it.startsWith("badmintonObjective_") })
            assertTrue(courtSeries.has("strengthDays"))
            assertTrue(courtSeries.has("STRENGTH_PERFORMANCE"))
            fun names(data: JsonObject): List<String> = data.getAsJsonObject("evidence").getAsJsonArray("exercises")
                .mapNotNull { it.asJsonObject.get("approvedName")?.asString }
            assertEquals(listOf("배드민턴", "배드민턴 레슨"), names(badminton).take(2))

            val strength = results.getValue(AiCoachScope.STRENGTH)
            assertFalse(strength.has("badminton"))
            assertTrue(strength.getAsJsonObject("strengthEstimates").getAsJsonArray("targets").size() > 0)
            val liftingSeries = strength.getAsJsonObject("weekly").getAsJsonObject("values")
            assertTrue(liftingSeries.keySet().any { it.startsWith("MUSCLE_") })
            assertTrue(liftingSeries.has("STRENGTH_INTENSITY"))
            assertTrue(names(strength).all { !it.startsWith("배드민턴") })
            for (focus in listOf(badminton, strength)) {
                assertEquals("STANDARD", focus.get("level").asString)
                assertEquals(16, focus.getAsJsonObject("weekly").get("count").asInt)
            }
            assertEquals(overall.get("periods"), strength.get("periods"))
            assertEquals(overall.get("periods"), badminton.get("periods"))
        } finally {
            db.close()
        }
    }

    @Test fun productionAuthoritiesProvideReviewableSyntheticPayloads() = runBlocking {
        val reportDir = File("build/reports/ai-insight-v3").apply { mkdirs() }
        val entries = mutableListOf<String>()
        val fixtures = listOf("empty", "sparse", "strength", "badminton", "mixed", "long_progress", "recent_spike",
            "irregular_missing", "long_break", "declining", "manual_plan", "moved_plan", "unconfirmed",
            "load_semantics", "custom_text", "large_history", "dense_multi_domain", "many_custom",
            "old_inactive", "matched_progress")
        for (name in fixtures) {
            val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
            try {
                db.exerciseDao().insertAll(SeedData.exercises(context))
                val repository = TrainingRepository(db, context)
                val expected = populate(db, name)
                if (name in setOf("mixed", "strength", "dense_multi_domain")) repository.rebuildStrengthAnalysisFromRawHistory()
                val before = db.workoutDao().allEntriesWithSets()
                val memoryBefore = usedMemory()
                val started = System.nanoTime()
                val snapshot = repository.aiInsightSnapshot(request)
                val captureMs = (System.nanoTime() - started) / 1_000_000
                assertEquals(before, db.workoutDao().allEntriesWithSets())
                val candidates: List<Triple<String, Int, () -> AiInsightProjection>> = listOf(
                    Triple("COMPACT", AiInsightLevel.COMPACT.maxBytes) { snapshot.project(AiInsightLevel.COMPACT) },
                    Triple("COMPACT_24KB", 24_000) { snapshot.compactExperiment(AiInsightCompactExperiment.B_24KB) },
                    Triple("COMPACT_32KB", 32_000) { snapshot.compactExperiment(AiInsightCompactExperiment.C_32KB) },
                    Triple("STANDARD", AiInsightLevel.STANDARD.maxBytes) { snapshot.project(AiInsightLevel.STANDARD) },
                    Triple("EXTENDED", AiInsightLevel.EXTENDED.maxBytes) { snapshot.project(AiInsightLevel.EXTENDED) }
                )
                for ((level, limit, project) in candidates) {
                    val renderStarted = System.nanoTime()
                    val result = project()
                    check(result is AiInsightProjection.Ready) { "$name $level $result" }
                    val payload = result.payload
                    val renderMs = (System.nanoTime() - renderStarted) / 1_000_000
                    val json = JsonParser.parseString(payload.json).asJsonObject
                    val current = periodWindow(json, 1, "current")
                    assertEquals("$name $level", expected, current.get("completedSets").asInt)
                    assertTrue(payload.utf8Bytes <= limit)
                    assertEquals(payload.utf8Bytes, payload.json.toByteArray(Charsets.UTF_8).size)
                    assertEquals(payload, ready(project()))
                    for (forbidden in listOf("fixture@example.invalid", "PRIVATE_SENTINEL", "\"backupSourceId\"",
                        "\"sessionStableKey\"", "\"entryId\"", "\"sleepHours\"", "\"bodyWeightKg\"",
                        "\"inputFingerprint\"", "\"payloadFingerprint\"", "NaN", "Infinity")) {
                        assertFalse(forbidden, payload.json.contains(forbidden))
                    }
                    val weekly = json.getAsJsonObject("weekly")
                    val count = weekly.get("count").asInt
                    weekly.getAsJsonObject("values").entrySet().forEach { (_, column) -> assertEquals(count, column.asJsonArray.size()) }
                    if (name == "empty") {
                        assertEquals(0, current.get("observableDays").asInt)
                        assertEquals(0, count)
                    }
                    if (name in setOf("mixed", "dense_multi_domain", "large_history") && level == "COMPACT") {
                        assertTrue("$name retained only $count weeks", count >= 8)
                    }
                    if (name == "dense_multi_domain" && level == "COMPACT") {
                        val values = weekly.getAsJsonObject("values")
                        for (metric in listOf("squatEstimated1Rm", "badmintonMinutes", "ofi", "ofiLocal", "strengthDays")) {
                            assertTrue(metric, values.has(metric))
                        }
                    }
                    if (name == "matched_progress") {
                        val lift = json.getAsJsonObject("evidence").getAsJsonArray("exercises").first().asJsonObject
                        assertEquals(2, lift.getAsJsonObject("comparison").get("repsDelta").asInt)
                        assertEquals(2, lift.getAsJsonArray("sessions").size())
                    }
                    if (name == "old_inactive") {
                        assertEquals(0, current.get("completedSets").asInt)
                        assertTrue(json.getAsJsonObject("evidence").getAsJsonArray("exercises").size() > 0)
                        val workouts = weekly.getAsJsonObject("values").getAsJsonArray("workoutDays")
                        assertTrue(workouts == null || workouts.last().isJsonNull)
                    }
                    if (name == "moved_plan" || name == "manual_plan") {
                        val plan = json.getAsJsonObject("plan")
                        assertEquals(1, plan.get("knownOriginalSets").asInt)
                        assertEquals("ORIGINAL_APPLICATION_ONLY", plan.get("prescriptionBasis").asString)
                        assertFalse(plan.has("changedTargetSets"))
                        assertFalse(plan.has("currentPlannedSets"))
                        assertEquals(1, plan.get("linkedConfirmedSets").asInt)
                        assertTrue(weekly.getAsJsonObject("values").has("linkedConfirmedSets"))
                        assertFalse(weekly.getAsJsonObject("values").has("linkedPlannedSets"))
                    }
                    if (name == "load_semantics" && level == "EXTENDED") verifyLoadSemantics(json)
                    if (name == "badminton") assertFalse(json.getAsJsonObject("metricDictionary")
                        .getAsJsonObject("metrics").has("STRENGTH_PERFORMANCE"))
                    File(reportDir, "$name-${level.lowercase()}.json").writeText(payload.json)
                    entries += listOf(name, level, before.size, payload.utf8Bytes, payload.estimatedTokens,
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
            val first = json.getAsJsonObject("periods").getAsJsonArray("windows")[0].asJsonObject
            assertEquals(2, periodWindow(json, 0, "current").get("completedSets").asInt)
            assertEquals(2, periodWindow(json, 0, "previous").get("completedSets").asInt)
            assertEquals(0.0, first.getAsJsonObject("comparison").getAsJsonArray("completedSets")[1].asDouble, 0.0)
            assertTrue(periodWindow(json, 0, "current").get("badmintonMinutes").isJsonNull)
            val today = AiInsightRequest(now = now, zone = zone, domains = setOf(AiInsightDomain.STRENGTH))
            val todaySnapshot = repository.aiInsightSnapshot(today)
            val todayJson = document(todaySnapshot)
            val coachInput = todaySnapshot.toCoachInput(today)
            assertEquals("EXTERNAL_DEFAULT_V1", JsonParser.parseString(coachInput.payload.json).asJsonObject.get("privacyPolicy").asString)
            assertFalse(coachInput.payload.json.contains("fixture@example.invalid"))
            val periods = todayJson.getAsJsonObject("periods").getAsJsonArray("windows")
            val comparison = periods[0].asJsonObject.getAsJsonObject("comparison")
            assertEquals("AVAILABLE", comparison.get("quality").asString)
            assertEquals(cutoff.toString(), todayJson.getAsJsonObject("periods").get("comparisonEnd").asString)
            assertEquals(2, comparison.getAsJsonArray("current")[4].asInt)
            assertEquals(2, comparison.getAsJsonArray("previous")[4].asInt)
            assertFalse(periodWindow(todayJson, 0, "current").get("complete").asBoolean)
            assertTrue(comparison.getAsJsonArray("current")[6].asBoolean)
            assertFalse(todayJson.getAsJsonObject("weekly").get("lastComplete").asBoolean)
            assertFalse(todayJson.has("tissue"))
            assertTrue(insightObject("missing" to Double.NaN).get("missing").isJsonNull)
        } finally { db.close() }
    }

    @Test fun todaySessionsAndCompletedComparisonsRemainIndependentAcrossMidnight() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val repository = TrainingRepository(db, context)
            for (offset in listOf(0L, 3L, 7L, 13L)) lift(db, cutoff.minusDays(offset), 100.0)
            val monday = cutoff.plusDays(1)
            val scope = setOf(AiInsightDomain.FATIGUE)
            suspend fun capture(day: LocalDate, hour: Int) = repository.aiInsightSnapshot(
                AiInsightRequest(now = day.atTime(hour, 30).atZone(zone).toInstant(), zone = zone, domains = scope))
            val sunday = document(capture(cutoff, 23))
            assertEquals(cutoff.minusDays(1).toString(), sunday.getAsJsonObject("periods").get("comparisonEnd").asString)
            assertFalse(sunday.getAsJsonObject("weekly").get("lastComplete").asBoolean)
            val before = document(capture(monday, 0))
            assertEquals(cutoff.toString(), before.getAsJsonObject("periods").get("comparisonEnd").asString)
            var after = before
            for (step in 1..2) {
                lift(db, monday, 105.0)
                after = document(capture(monday, 12))
                assertEquals(periodWindow(before, 0, "current").get("completedSets").asInt + step,
                    periodWindow(after, 0, "current").get("completedSets").asInt)
                assertEquals(comparison(before), comparison(after))
                assertTrue(after.getAsJsonObject("ofiAtCutoff").has("ofiLocal"))
                assertEquals(7, after.getAsJsonObject("daily").get("count").asInt)
            }
            val next = document(capture(monday.plusDays(1), 0))
            assertEquals(monday.toString(), next.getAsJsonObject("periods").get("comparisonEnd").asString)
            assertTrue(comparison(before) != comparison(next))
            writeExample("today_after", after)
        } finally { db.close() }
    }

    @Test fun longStrengthUsesOneBoundedBasisAndActualObservations() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val repository = TrainingRepository(db, context)
            populate(db, "large_history")
            val scope = setOf(AiInsightDomain.STRENGTH)
            val snapshot = repository.aiInsightSnapshot(AiInsightRequest(cutoff, scope, now, zone))
            val standard = JsonParser.parseString(ready(snapshot.project(AiInsightLevel.STANDARD)).json).asJsonObject
            val extended = JsonParser.parseString(ready(snapshot.project(AiInsightLevel.EXTENDED)).json).asJsonObject
            for (id in listOf("STRENGTH_PERFORMANCE", "STRENGTH_INTENSITY", "STRENGTH_VOLUME", "STRENGTH_EFFICIENCY")) {
                val short = standard.getAsJsonObject("weekly").getAsJsonObject("values").getAsJsonArray(id).toList()
                val long = extended.getAsJsonObject("weekly").getAsJsonObject("values").getAsJsonArray(id).toList()
                assertEquals(16, short.count { !it.isJsonNull })
                assertEquals(53, long.count { !it.isJsonNull })
                assertEquals(short, long.takeLast(short.size))
            }
            val dashboard = repository.performanceTrendSummary()
            assertTrue(dashboard.strengthWeeks.size <= 12)
            // Compare the same date and calculator with only the input window changed.
            val exerciseMap = SeedData.exercises(context).associateBy { it.stableKey }
            val workouts = db.workoutDao().entriesWithSetsUntil(cutoff.toString())
            val calculator = StrengthPerformanceIndexCalculator()
            val shortWeeks = calculator.calculate(WeeklyAnalysisAggregator().aggregate(cutoff, workouts, emptyList()),
                exerciseMap, emptyList())
            val longWeeks = calculator.calculate(WeeklyAnalysisAggregator(WeeklyAnalysisWindow.FULL_HISTORY, 65)
                .aggregate(cutoff, workouts, emptyList()), exerciseMap, emptyList()).associateBy { it.weekStart }
            val different = shortWeeks.first { row ->
                kotlin.math.abs(row.performanceIndex - longWeeks.getValue(row.weekStart).performanceIndex) > .01
            }
            val normalization = File("build/reports/ai-insight-v3").apply { mkdirs() }.resolve("normalization.tsv")
            normalization.writeText("weekStart\tdashboardIndex\tlongIndex\n" +
                "${different.weekStart}\t${different.performanceIndex}\t${longWeeks.getValue(different.weekStart).performanceIndex}\n")
            assertTrue(extended.getAsJsonObject("context").has("strengthIndexInputStart"))
            writeExample("focused_strength", document(snapshot))
        } finally { db.close() }
    }

    @Test fun badmintonMeasurementsAndCanonicalDrillsAndRpeMatchArePreserved() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val repository = TrainingRepository(db, context)
            val sport = AiInsightRequest(cutoff, setOf(AiInsightDomain.BADMINTON), now, zone)
            db.smashSpeedDao().upsert(SmashSpeedRecord(date = cutoff.minusDays(15).toString(), speedKmh = 160.0))
            val standalone = document(repository.aiInsightSnapshot(sport))
            assertEquals(160.0, standalone.getAsJsonObject("weekly").getAsJsonObject("values")
                .getAsJsonArray("SMASH_SPEED_BEST").first().asDouble, 0.0)
            for ((i, kg) in listOf(100.0, 100.0, 105.0).withIndex()) {
                lift(db, cutoff.minusWeeks((2 - i).toLong()), kg, rpe = listOf(8.0, 7.0, 9.0)[i])
            }
            lift(db, cutoff.minusDays(14), 60.0, "ex_a61f1e96", rpe = 4.0)
            lift(db, cutoff.minusDays(2), 20.0, "dumbbell_single_leg_rdl", rpe = null, sessionRpe = 5.0)
            lift(db, cutoff.minusDays(10), 10.0, "cable_hip_adduction", rpe = 6.0)
            lift(db, cutoff.minusDays(3), 0.0, BadmintonPracticeCatalog.BADMINTON_STABLE_KEY, duration = 3600, category = "스포츠")
            val json = document(repository.aiInsightSnapshot(sport))
            val values = json.getAsJsonObject("weekly").getAsJsonObject("values")
            assertTrue(values.has("badmintonObjective_ACCELERATION"))
            assertTrue(values.has("SMASH_SPEED_BEST"))
            assertTrue(values.has("ofi"))
            val lifts = json.getAsJsonObject("evidence").getAsJsonArray("exercises").map { it.asJsonObject }
            assertTrue(lifts.flatMap { it.getAsJsonArray("sessions").map { session -> session.asJsonObject } }
                .any { session -> session.getAsJsonArray("sets").any { set ->
                    set.asJsonArray[5].takeUnless { it.isJsonNull }?.asString == "SESSION"
                } })
            val squat = lifts.first { it.getAsJsonObject("comparison").has("rpeMatch") }
            val match = squat.getAsJsonObject("comparison").getAsJsonObject("rpeMatch")
            assertEquals(-1.0, match.get("delta").asDouble, 0.0)
            assertEquals(100.0, match.get("recordedKg").asDouble, 0.0)
            assertEquals("SET", match.get("source").asString)
            val rpe = values.getAsJsonArray("strengthFirstSetRpe").filterNot { it.isJsonNull }
            assertTrue(rpe.last().asDouble > rpe.first().asDouble)
            writeExample("focused_badminton", json)
            val tissueDoc = document(repository.aiInsightSnapshot(AiInsightRequest(cutoff, setOf(AiInsightDomain.TISSUE), now, zone)))
            val tissue = tissueDoc.getAsJsonObject("tissue")
            assertEquals(tissue.get("availableUnits").asInt, tissue.getAsJsonArray("current").size())
            assertTrue(tissue.getAsJsonArray("current").size() > tissue.getAsJsonArray("items").size())
            writeExample("focused_tissue", tissueDoc)
        } finally { db.close() }
    }

    @Test fun historicalPlanHidesMutableTargetsButTodayShowsTargetAndActual() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java).build()
        try {
            db.exerciseDao().insertAll(SeedData.exercises(context))
            val repository = TrainingRepository(db, context)
            populate(db, "moved_plan")
            val scope = setOf(AiInsightDomain.PLAN)
            val historical = document(repository.aiInsightSnapshot(AiInsightRequest(cutoff, scope, now, zone)))
                .getAsJsonObject("plan")
            val oldExample = historical.getAsJsonArray("examples").first().asJsonObject
            assertEquals(95.0, oldExample.get("originalKg").asDouble, 0.0)
            assertFalse(oldExample.has("targetKg"))
            assertFalse(oldExample.has("actual"))
            val today = document(repository.aiInsightSnapshot(AiInsightRequest(domains = scope, now = now, zone = zone)))
                .getAsJsonObject("plan")
            val current = today.getAsJsonArray("examples").first().asJsonObject
            assertEquals(1, today.get("changedTargetSets").asInt)
            assertEquals(100.0, current.get("targetKg").asDouble, 0.0)
            assertEquals(100.0, current.getAsJsonObject("actual").get("recordedKg").asDouble, 0.0)
        } finally { db.close() }
    }

    private fun comparison(doc: JsonObject) =
        doc.getAsJsonObject("periods").getAsJsonArray("windows")[0].asJsonObject.getAsJsonObject("comparison")

    private fun writeExample(name: String, doc: JsonObject) {
        val dir = File("build/reports/ai-insight-v3/scoped").apply { mkdirs() }
        File(dir, "$name.json").writeText(doc.toString())
    }

    private suspend fun verifyMixed(repository: TrainingRepository, db: TrainingDatabase, snapshot: AiInsightSnapshot) {
        val json = document(snapshot)
        val weekly = json.getAsJsonObject("weekly").getAsJsonObject("values")
        val ofi = repository.calendarOfiByDate(cutoff.minusDays(6).toString(), cutoff.toString())
        assertEquals(ofi.values.average(), weekly.getAsJsonArray("ofi").last().asDouble, .011)
        val canonical = repository.performanceTrendSummary().badmintonPracticeDailyLoads
            .filter { it.date in cutoff.minusDays(6)..cutoff }.sumOf { it.durationMinutes }
        assertEquals(canonical, weekly.getAsJsonArray("badmintonMinutes").last().asDouble, .011)
        assertTrue(weekly.getAsJsonArray("squatEstimated1Rm").count { !it.isJsonNull } >= 8)
        val strengthScope = repository.aiInsightSnapshot(AiInsightRequest(cutoff, setOf(AiInsightDomain.STRENGTH), now, zone))
        val strengthContext = document(strengthScope)
        assertTrue(strengthContext.getAsJsonObject("weekly").getAsJsonObject("values").has("badmintonMinutes"))
        assertFalse(strengthContext.has("badminton"))
        val badmintonScope = repository.aiInsightSnapshot(AiInsightRequest(cutoff, setOf(AiInsightDomain.BADMINTON), now, zone))
        assertTrue(document(badmintonScope).getAsJsonObject("weekly").getAsJsonObject("values").has("strengthDays"))
        val tooSmall = snapshot.project(AiInsightLevel.COMPACT, 128) as AiInsightProjection.NeedsMoreRoom
        assertEquals(AiInsightProjection.Reason.HIGHER_DETAIL_OR_NARROWER_SCOPE, tooSmall.reason)
        assertTrue(tooSmall.minimumProjectionBytes > 128)
        val standard = ready(snapshot.project(AiInsightLevel.STANDARD))
        assertNotEquals(standard.payloadFingerprint, ready(snapshot.project(AiInsightLevel.COMPACT)).payloadFingerprint)
        assertTrue(snapshot.localObservations.isNotEmpty())
        assertTrue(json.getAsJsonObject("tissue").getAsJsonArray("items").size() > 0)
        val squat = json.getAsJsonObject("strengthEstimates").getAsJsonArray("targets").map { it.asJsonObject }
            .first { it.get("target").asString == "strength.back_squat" }
        assertEquals(145.0, squat.get("directMeasuredMaxKg").asDouble, 0.0)
        assertNotEquals(squat.get("directMeasuredMaxKg").asDouble, squat.get("medianKg").asDouble, .01)
        assertEquals(snapshot.inputFingerprint, repository.aiInsightSnapshot(request).inputFingerprint)
        val actual = db.workoutDao().allEntriesWithSets().first { it.sets.isNotEmpty() }
        db.workoutDao().updateEntry(actual.entry.copy(notes = "PRIVATE_SENTINEL changed notes only"))
        assertEquals(snapshot.inputFingerprint, repository.aiInsightSnapshot(request).inputFingerprint)
        val pastSet = actual.sets.first()
        db.workoutDao().updateSet(pastSet.copy(reps = pastSet.reps + 2))
        assertNotEquals(snapshot.inputFingerprint, repository.aiInsightSnapshot(request).inputFingerprint)
    }

    private fun verifyLoadSemantics(json: JsonObject) {
        val evidence = json.getAsJsonObject("evidence")
        val kgColumn = evidence.getAsJsonArray("setColumns").map { it.asString }.indexOf("recordedKg")
        val samples = evidence.getAsJsonArray("exercises").map { item ->
            val exercise = item.asJsonObject
            val row = exercise.getAsJsonArray("sessions").first().asJsonObject.getAsJsonArray("sets").first().asJsonArray
            exercise.get("loadBasis").asString to row[kgColumn].asDouble
        }
        assertTrue(samples.any { it.first == "IMPLEMENT_TOTAL_LOAD" && it.second == 60.0 })
        assertTrue(samples.any { it.first.startsWith("BODYWEIGHT_") && it.second == 0.0 })
        assertTrue(samples.any { it.first == "RECORDED_KG_UNSPECIFIED" && it.second == 30.0 })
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
                    programName = "PRIVATE_SENTINEL", startDate = cutoff.minusDays(12).toString(),
                    appliedAt = cutoff.minusDays(13).atStartOfDay(zone).toInstant().toEpochMilli()))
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
            "dense_multi_domain" -> for (week in 0L..17L) {
                val monday = cutoff.minusWeeks(week).minusDays(6)
                lift(db, monday, 105.0 + 5 * (week % 3), reps = 5 + (week % 2).toInt(), rpe = if (week < 6) 8.5 else 7.0)
                lift(db, monday.plusDays(1), 70.0, "barbell_bench_press")
                lift(db, monday.plusDays(2), 140.0, "barbell_deadlift")
                lift(db, monday.plusDays(2), 60.0, "ex_a61f1e96")
                lift(db, monday.plusDays(4), 55.0, "ex_3a7d3eda")
                sport(monday.plusDays(3), if (week < 6) 100 else 65)
                sport(monday.plusDays(5), 50, lesson = true)
            }
            "many_custom" -> {
                val exercises = SeedData.exercises(context)
                for (index in 0..22) {
                    val custom = exercises.first().copy(stableKey = "fixture-custom-$index",
                        name = "PRIVATE_SENTINEL $index fixture@example.invalid", isCustom = true)
                    db.exerciseDao().insertAll(listOf(custom))
                    lift(db, cutoff.minusDays(index.toLong()), 25.0 + index, custom.stableKey)
                }
            }
            "old_inactive" -> for (week in 6L..35L) lift(db, cutoff.minusWeeks(week), 110.0)
            "matched_progress" -> {
                lift(db, cutoff.minusDays(35), 92.0, reps = 5, rpe = 8.5)
                lift(db, cutoff.minusDays(1), 92.0, reps = 7, rpe = 8.5)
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
        confirmed: Boolean = true, state: ProgramLoadState = ProgramLoadState.EXPLICIT_LOAD,
        sessionRpe: Double? = null): Long {
        val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val dao = db.workoutDao()
        val id = dao.insertEntry(WorkoutEntry(date = day.toString(), exerciseStableKey = key, exerciseName = "PRIVATE_SENTINEL",
            category = category, notes = "fixture@example.invalid", rpe = sessionRpe, createdAt = time, performedAt = time,
            firstConfirmedAt = time.takeIf { confirmed }, completedAt = time.takeIf { confirmed }))
        dao.insertSet(WorkoutSet(entryId = id, setIndex = 1, reps = if (duration > 0) 0 else reps, weightKg = kg,
            rpe = rpe, seconds = duration, confirmed = confirmed, loadState = state))
        return id
    }

    private fun periodWindow(document: JsonObject, index: Int, key: String): JsonObject {
        val periods = document.getAsJsonObject("periods")
        val columns = periods.getAsJsonArray("columns")
        val window = periods.getAsJsonArray("windows")[index].asJsonObject.getAsJsonArray(key)
        return JsonObject().apply { columns.forEachIndexed { i, name -> add(name.asString, window[i]) } }
    }

    private fun document(snapshot: AiInsightSnapshot): JsonObject =
        JsonParser.parseString(ready(snapshot.project(AiInsightLevel.COMPACT)).json).asJsonObject

    private fun ready(result: AiInsightProjection): AiInsightPayload = when (result) {
        is AiInsightProjection.Ready -> result.payload
        is AiInsightProjection.NeedsMoreRoom -> error("Unexpected projection limit: $result")
    }

    private fun usedMemory(): Long = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }
}
