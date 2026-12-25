package com.training.trackplanner.analysis.coach

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.training.trackplanner.analysis.badminton.BadmintonObjective
import com.training.trackplanner.analysis.insight.insightDate
import com.training.trackplanner.data.AiCustomExerciseEvidence
import com.training.trackplanner.data.AiPlanAnswer
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** The reviewed provider receives a workout-only projection. Local snapshots and planning dates stay intact. */
internal object AiWorkoutTransfer {
    const val VERSION = "workout-relative-v1"
    const val INSTRUCTIONS = """
The request uses a fictional calendar anchored to the weekday of the local cutoff. Dates, intervals and weekdays
are consistent within the request. In the visible explanation use relative phrases such as "last week" or write
an exact date as YYYY-MM-DD so the app can restore it. Copy exact dates from future.days into date and toDate.
When present, customMetadata and customExerciseMetadata are user-entered exercise classifications. Resolve
them by the supplied alias. Use history.customExerciseCatalogRefs to match history and catalog aliases. They do not certify canonical sport transfer, core classification, or performance.
This projection contains exercise and training workload data. It omits health check-ins, fatigue and tissue scores,
and bodyweight-derived indices. Use observed training load and RPE and leave those omitted measures unassessed.
"""
    private val historyFields = setOf(
        "schemaVersion", "summaryEngineVersion", "metricDefinitionVersion", "cutoff", "level", "scope",
        "context", "periods", "exposure", "metricDictionary", "metricQuality", "weekly", "daily",
        "personalBaseline", "evidence", "availability", "strengthEstimates", "badminton", "plan", "omissions",
        "customExerciseCatalogRefs"
    )
    private val planFields = setOf(
        "contractVersion", "requestId", "goal", "secondaryGoals", "focus", "asOfLocalDate", "referenceWindow",
        "applyWindow", "intent", "history", "catalog", "future"
    )
    private val collectedMetrics = setOf(
        "workoutDays", "completedSets", "strengthDays", "strengthFirstSetRpe",
        "badmintonMinutes", "badmintonLoad", "linkedConfirmedSets", "linkedPlannedSets",
        "squatEstimated1Rm", "benchEstimated1Rm", "deadliftEstimated1Rm",
        "SMASH_SPEED_TOP3_AVG", "SMASH_SPEED_BEST", "SMASH_SPEED_AVG", "SMASH_ATTEMPT_COUNT"
    ) + BadmintonObjective.entries.map { "badmintonObjective_" + it.name }
    private val roleDays = Regex("muscleDays_(PRIMARY|SECONDARY)_[A-Z0-9_]{1,40}")
    private val externalLoad = setOf("EXTERNAL_LOAD", "IMPLEMENT_TOTAL_LOAD", "MACHINE_STACK_LOAD")
    private fun trainingMetric(id: String) = id in collectedMetrics || roleDays.matches(id)
    private val privateFields = setOf(
        "name", "email", "phone", "accountid", "userid", "deviceid", "backupid", "apikey", "authorization",
        "token", "verifier", "memo", "notes", "note", "description", "location", "timezone", "zoneid",
        "latitude", "longitude", "sleep", "sleephours", "bodyweightkg", "weightcheckin", "checkin",
        "dailycheckin", "localobservations", "healthconnect", "symptoms", "injury", "medicalhistory", "diagnosis"
    )

    fun coach(json: String, custom: Map<String, AiCustomExerciseEvidence> = emptyMap()): Request {
        val root = jsonObject(json) ?: rejected()
        val axis = Axis(root.text("cutoff")?.let(::insightDate) ?: rejected())
        val projection = axis.encode(history(root)).asJsonObject
        if (custom.isNotEmpty()) {
            val references = exerciseReferences(projection)
            val metadata = JsonObject()
            val gson = Gson()
            for ((alias, details) in custom) {
                if (alias !in references) continue
                metadata.add(alias, gson.toJsonTree(details))
                projection.add("customExerciseMetadata", metadata)
                if (projection.toString().toByteArray(Charsets.UTF_8).size > 48_000) metadata.remove(alias)
            }
            if (metadata.size() == 0) projection.remove("customExerciseMetadata")
        }
        return Request(projection.toString(), axis)
    }

    fun plan(json: String): Request {
        val root = jsonObject(json) ?: rejected()
        val cutoff = root.text("asOfLocalDate")?.let(::insightDate) ?: rejected()
        val bounds = root.array("applyWindow")
        val todayOnly = bounds != null && bounds.size() == 2 && bounds.all { it.asString == cutoff.toString() }
        val axis = Axis(cutoff, todayOnly = todayOnly)
        retain(root, planFields)
        root.obj("history")?.let { root.add("history", history(it)) }
        root.addProperty("transferProfile", VERSION)
        return Request(axis.encode(root).toString(), axis)
    }

    fun program(json: String): Request {
        val root = jsonObject(json) ?: rejected()
        val cutoff = root.text("asOfLocalDate")?.let(::insightDate) ?: rejected()
        val end = root.array("applyWindow")?.lastOrNull()?.asString?.let(::insightDate) ?: rejected()
        val days = ChronoUnit.DAYS.between(cutoff, end)
        if (days !in 1..196) rejected()
        val axis = Axis(cutoff, days)
        retain(root, planFields + "program")
        root.obj("history")?.let { root.add("history", history(it)) }
        root.addProperty("transferProfile", VERSION)
        return Request(axis.encode(root).toString(), axis)
    }

    internal fun exerciseReferences(root: JsonElement): Set<String> = buildSet {
        fun visit(node: JsonElement) {
            if (node.isJsonObject) {
                node.asJsonObject.text("exercise")?.let(::add)
                node.asJsonObject.entrySet().forEach { visit(it.value) }
            } else if (node.isJsonArray) node.asJsonArray.forEach(::visit)
        }
        visit(root)
    }

    private fun history(root: JsonObject): JsonObject {
        retain(root, historyFields)
        root.addProperty("privacyPolicy", "WORKOUT_RELATIVE_V1")
        root.array("scope")?.let { scope ->
            root.add("scope", array(scope.filter { it.asString !in setOf("FATIGUE", "TISSUE") }))
        }
        root.obj("availability")?.let { retain(it, setOf("badminton", "plan")) }
        for (series in listOf("weekly", "daily")) filterMetrics(root.obj(series)?.obj("values"))
        filterMetrics(root.obj("metricQuality")?.obj("available"))
        filterMetrics(root.obj("personalBaseline")?.obj("metrics"))
        root.obj("context")?.remove("strengthIndexInputStart")
        root.obj("omissions")?.apply {
            remove("datedTissueTrend")
            remove("weeklyObservationsRemoved")
            remove("olderOnlySeries")
            obj("optionalSeriesByKind")?.let {
                retain(it, setOf("muscleRoleDays", "badmintonObjectives", "smashMeasurements"))
            }
        }
        root.obj("exposure")?.let { exposure ->
            val rows = exposure.array("rows")?.filter { trainingMetric(it.asJsonArray[0].asString) }.orEmpty()
            if (rows.isEmpty()) root.remove("exposure")
            else {
                exposure.remove("muscleEnd")
                exposure.addProperty("units", "muscleDays canonical role-day count; badmintonObjective modeled stimulus")
                exposure.add("rows", array(rows))
            }
        }
        root.obj("strengthEstimates")?.let { estimates ->
            val targets = estimates.array("targets")?.filter { it.asJsonObject.text("loadBasis") in externalLoad }.orEmpty()
            estimates.add("targets", array(targets))
            estimates.remove("unavailableTargets")
        }
        root.obj("metricDictionary")?.let(::retainMetricDefinitions)
        return root
    }

    private fun retainMetricDefinitions(dictionary: JsonObject) {
        val metrics = dictionary.obj("metrics") ?: rejected()
        val groups = dictionary.array("groups") ?: rejected()
        filterMetrics(metrics)
        val indexes = linkedMapOf<Int, Int>()
        for ((_, value) in metrics.entrySet()) {
            val definition = value.asJsonObject
            val old = definition.get("uses").asInt
            if (old !in 0 until groups.size()) rejected()
            val current = indexes.getOrPut(old) { indexes.size }
            definition.addProperty("uses", current)
        }
        dictionary.add("groups", array(indexes.keys.map { groups[it] }))
    }

    private fun filterMetrics(metrics: JsonObject?) {
        metrics?.keySet()?.filterNot(::trainingMetric)?.forEach { metrics.remove(it) }
    }

    private fun retain(value: JsonObject, names: Set<String>) {
        value.keySet().filterNot { it in names }.forEach { value.remove(it) }
    }

    private fun array(values: Iterable<JsonElement>) = JsonArray().apply { values.forEach(::add) }

    private fun rejected(): Nothing = throw AiCoachFailure(AiCoachError.InputRejected)

    data class Request(val json: String, val axis: Axis)

    class Axis(private val localCutoff: LocalDate, private val commandDays: Long = 28, private val todayOnly: Boolean = false) {
        private val publicCutoff = LocalDate.of(2000, 1, 3).plusDays(localCutoff.dayOfWeek.value.toLong() - 1)
        private val delta = ChronoUnit.DAYS.between(localCutoff, publicCutoff)
        private val isoDate = Regex("""\b\d{4}-\d{2}-\d{2}\b""")
        private val displayedDate = Regex(
            """(?<!\d)(\d{4})\s*년\s*(\d{1,2})\s*월(?:\s*(\d{1,2})\s*일)?|(?<!\d)\d{4}-\d{2}-\d{2}(?!\d)"""
        )
        private val dateTime = Regex("""^\d{4}-\d{2}-\d{2}T.*""")

        fun encode(node: JsonElement, insideMetricDictionary: Boolean = false): JsonElement = when {
            node.isJsonObject -> JsonObject().apply {
                for ((key, value) in node.asJsonObject.entrySet()) {
                    // Keep the canonical metric dictionary's display name, never user-profile fields.
                    val canonicalMetricName = insideMetricDictionary && key == "name"
                    if (!canonicalMetricName && key.lowercase().filter(Char::isLetterOrDigit) in privateFields) continue
                    if (isoDate.containsMatchIn(key)) rejected()
                    add(key, encode(value, insideMetricDictionary || key == "metricDictionary"))
                }
            }
            node.isJsonArray -> array(node.asJsonArray.map { encode(it, insideMetricDictionary) })
            node.isJsonPrimitive && node.asJsonPrimitive.isString -> {
                val value = node.asString
                if (dateTime.matches(value)) rejected()
                val local = insightDate(value)
                if (local != null) JsonPrimitive(local.plusDays(delta).toString()) else {
                    if (isoDate.containsMatchIn(value)) rejected()
                    node
                }
            }
            else -> node
        }

        fun shiftConsideration(text: String): String = displayedDate.replace(text) { match ->
            val year = match.groups[1]?.value?.toInt()
            val day = match.groups[3]?.value?.toInt()
            val date = when {
                year == null -> insightDate(match.value)
                day == null -> null
                else -> runCatching { LocalDate.of(year, match.groupValues[2].toInt(), day) }.getOrNull()
            }
            date?.plusDays(delta)?.toString() ?: match.value
        }

        fun restore(assessment: AiCoachAssessment): AiCoachAssessment = when (assessment) {
            is AiCoachAssessment.Paragraph -> assessment.copy(text = restoreText(assessment.text))
            is AiCoachAssessment.Sections -> assessment.copy(
                diagnosis = assessment.diagnosis.map(::restoreText),
                improvement = assessment.improvement.map(::restoreText)
            )
        }

        fun restore(answer: AiPlanAnswer): AiPlanAnswer = answer.copy(
            assessment = restoreText(answer.assessment), proposal = restoreText(answer.proposal),
            commands = answer.commands.map { command ->
                command.copy(date = commandDate(command.date), toDate = command.toDate?.let(::commandDate))
            }
        )

        // Keep invalid commands invalid for the existing plan simulation to exclude and report.
        private fun commandDate(value: String): String =
            value.let(::insightDate)?.takeIf { if (todayOnly) it == publicCutoff else it > publicCutoff && it <= publicCutoff.plusDays(commandDays) }
                ?.minusDays(delta)?.toString().orEmpty()

        private fun restoreText(text: String): String = displayedDate.replace(text) { match ->
            val year = match.groups[1]?.value?.toInt()
            if (year == null) {
                val date = insightDate(match.value)
                if (date != null && date.year in 1900..2001) date.minusDays(delta).toString() else match.value
            } else if (year !in 1900..2001) match.value else {
                val month = match.groupValues[2].toInt()
                val day = match.groups[3]?.value?.toInt()
                runCatching {
                    val period = YearMonth.of(year, month)
                    if (day != null) period.atDay(day).minusDays(delta).koreanDate()
                    else {
                        // A shifted calendar month may span two real months.
                        val start = period.atDay(1).minusDays(delta).koreanDate()
                        val end = period.atEndOfMonth().minusDays(delta).koreanDate()
                        "$start~$end"
                    }
                }.getOrDefault(match.value)
            }
        }

        private fun LocalDate.koreanDate() = "${year}년 ${monthValue}월 ${dayOfMonth}일"
    }
}
