package com.training.trackplanner.analysis.coach

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.google.gson.Strictness
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.training.trackplanner.analysis.badminton.BadmintonObjective
import com.training.trackplanner.analysis.badminton.BadmintonObjectiveTransferLevel
import com.training.trackplanner.data.AiPlanAnswer
import com.training.trackplanner.data.AiPlanCapture
import com.training.trackplanner.data.AiPlanCommand
import com.training.trackplanner.data.AiPlanDecision
import com.training.trackplanner.data.AiPlanSet
import com.training.trackplanner.data.AiPlanType
import com.training.trackplanner.data.ProgramLoadState
import com.training.trackplanner.data.aiPlanWeeks
import java.io.StringReader

internal object AiPlanWire {
    private val gson = GsonBuilder().serializeNulls().disableHtmlEscaping().create()
    private val sensitive = Regex("(?i)sk-or-v1-[a-z0-9_-]{16,}|[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}")

    fun input(capture: AiPlanCapture, id: String): String {
        val data = capture.data
        val window = data.window
        val aliases = data.aliases.entries.associate { (ref, real) -> real to ref }
        val catalog = data.exercises.associateBy { it.key }
        val rowsByDate = data.rows.groupBy { it.entry.date }
        val days = (0L..27L).map { offset ->
            val date = window.start.plusDays(offset).toString()
            val items = rowsByDate[date].orEmpty()
            listOf(date, if (items.isEmpty()) "NO_SCHEDULE" else "SCHEDULED", items.mapIndexed { position, row ->
                val profile = catalog.getValue(row.entry.exerciseStableKey)
                listOf(aliases.getValue(row.entry.id), profile.ref, position + 1,
                    if (row.protected) "LOCKED_ACTUAL_OR_MIXED" else "PLANNED", row.link != null,
                    row.sets.map { set ->
                        listOf(set.setIndex, set.reps.takeIf { it > 0 }, set.seconds.takeIf { it > 0 },
                            set.weightKg.takeIf { set.loadState in setOf(ProgramLoadState.EXPLICIT_LOAD, ProgramLoadState.REAL_ZERO_LOAD) },
                            set.secondaryWeightKg, set.restSecondsOverride ?: row.entry.restSeconds,
                            set.loadState.name, set.confirmed)
                    })
            })
        }
        val value = mapOf(
            "contractVersion" to "1.0.0", "requestId" to id, "goal" to capture.goals.primary,
            "secondaryGoals" to capture.goals.secondary,
            "focus" to capture.focus.name,
            "asOfLocalDate" to window.today.toString(), "zoneId" to window.zone.id,
            "referenceWindow" to listOf(window.start.toString(), window.referenceEnd.toString()),
            "applyWindow" to listOf(window.start.toString(), window.end.toString()),
            "intent" to if (data.needsRecommendation) "RECOMMEND_NEW_PLAN" else "ADJUST_EXISTING_PLAN",
            "history" to capture.history?.let { com.google.gson.JsonParser.parseString(it) },
            "catalog" to mapOf(
                "columns" to listOf("stableKey", "exerciseName", "selectable", "muscle", "badminton", "physicalQuality", "core", "recording"),
                "muscleColumns" to listOf("muscleGroup", "role", "coefficient", "status"),
                "badmintonColumns" to listOf("objective", "transferLevel"),
                "badmintonObjectives" to BadmintonObjective.entries.map { it.name },
                "badmintonTransferCoefficients" to BadmintonObjectiveTransferLevel.entries.associate { it.name to it.coefficient },
                "physicalQualityColumns" to listOf("quality", "relationLevel", "region", "mode"),
                "coreColumns" to listOf("classification", "directTargetIfAny"),
                "recordingColumns" to listOf("acceptsReps", "acceptsSeconds", "loadMeaning"),
                "rows" to data.exercises.map {
                    listOf(it.ref, it.publicName, it.selectable, it.muscle, it.badminton, it.quality, it.core,
                        listOf(it.repetitions, it.seconds, it.load))
                }
            ),
            "future" to mapOf(
                "dayColumns" to listOf("date", "state", "items"),
                "itemColumns" to listOf("itemRef", "stableKey", "order", "state", "progressionLinked", "sets"),
                "setColumns" to listOf("setIndex", "reps", "seconds", "recordedKg", "secondaryKg", "restSeconds", "loadState", "confirmed"),
                "days" to days,
                "weeklyPlanExposure" to aiPlanWeeks(window, data.rows, data.exercises)
            )
        )
        return gson.toJson(value).also {
            if (it.toByteArray(Charsets.UTF_8).size > 240_000 || sensitive.containsMatchIn(it)) {
                throw AiCoachFailure(AiCoachError.InputRejected)
            }
        }
    }

    fun answer(content: String, id: String): AiPlanAnswer {
        try {
            require(content.length <= 100_000 && !sensitive.containsMatchIn(content))
            val root = JsonReader(StringReader(content)).use { reader ->
                reader.strictness = Strictness.STRICT
                val parsed = read(reader, 0).asJsonObject
                require(reader.peek() == JsonToken.END_DOCUMENT)
                parsed
            }
            root.shape("requestId", "status", "assessment", "proposal", "commands")
            require(root.string("requestId") == id)
            val commands = root.getAsJsonArray("commands").also { require(it.size() <= 32) }.map { command(it.asJsonObject) }
            val status = AiPlanDecision.valueOf(root.string("status"))
            require(commands.isNotEmpty() == (status == AiPlanDecision.CHANGE))
            return AiPlanAnswer(id, status, root.string("assessment", 4800), root.string("proposal", 6200), commands)
        } catch (_: Exception) {
            throw AiCoachFailure(AiCoachError.AnswerInvalid)
        }
    }

    private fun command(c: JsonObject): AiPlanCommand {
        c.shape("batch", "type", "date", "itemRef", "stableKey", "newStableKey", "toDate", "newOrder", "sets")
        val sets = c.getAsJsonArray("sets").also { require(it.size() <= 20) }.map { part ->
            val s = part.asJsonObject
            s.shape("reps", "seconds", "loadKg", "secondaryKg", "restSeconds", "loadState")
            AiPlanSet(s.integer("reps"), s.integer("seconds"), s.number("loadKg"), s.number("secondaryKg"),
                requireNotNull(s.integer("restSeconds")), ProgramLoadState.valueOf(s.string("loadState")))
        }
        val batch = c.string("batch", 45)
        require(batch.matches(Regex("[A-Za-z0-9_-]+")))
        return AiPlanCommand(batch, AiPlanType.valueOf(c.string("type")), c.string("date", 10),
            c.nullableString("itemRef"), c.string("stableKey", 150), c.nullableString("newStableKey"),
            c.nullableString("toDate"), c.integer("newOrder"), sets)
    }

    private fun read(reader: JsonReader, depth: Int): JsonElement {
        require(depth <= 11)
        return when (reader.peek()) {
            JsonToken.BEGIN_OBJECT -> JsonObject().also { out ->
                reader.beginObject()
                while (reader.hasNext()) {
                    val name = reader.nextName()
                    require(!out.has(name))
                    out.add(name, read(reader, depth + 1))
                }
                reader.endObject()
            }
            JsonToken.BEGIN_ARRAY -> JsonArray().also { out ->
                reader.beginArray()
                while (reader.hasNext()) {
                    require(out.size() < 64)
                    out.add(read(reader, depth + 1))
                }
                reader.endArray()
            }
            JsonToken.STRING -> JsonPrimitive(reader.nextString())
            JsonToken.NUMBER -> JsonPrimitive(reader.nextString().toBigDecimal())
            JsonToken.BOOLEAN -> JsonPrimitive(reader.nextBoolean())
            JsonToken.NULL -> { reader.nextNull(); JsonNull.INSTANCE }
            else -> error("Unexpected JSON type")
        }
    }

    private fun JsonObject.shape(vararg names: String) { require(keySet() == names.toSet()) }

    private fun JsonObject.string(name: String, limit: Int = 150): String = get(name).also {
        require(it.isJsonPrimitive && it.asJsonPrimitive.isString)
    }.asString.also { require(it.isNotBlank() && it.length <= limit) }

    private fun JsonObject.nullableString(name: String) = if (get(name).isJsonNull) null else string(name)

    private fun JsonObject.number(name: String): Double? = get(name).takeUnless { it.isJsonNull }?.also {
        require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber)
    }?.asDouble?.also { require(it.isFinite()) }

    private fun JsonObject.integer(name: String): Int? = get(name).takeUnless { it.isJsonNull }?.also {
        require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber)
    }?.asBigDecimal?.intValueExact()
}
