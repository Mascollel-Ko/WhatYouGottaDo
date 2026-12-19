package com.training.trackplanner.analysis.coach

import com.google.gson.JsonObject
import com.training.trackplanner.analysis.insight.AiInsightPayload
import com.training.trackplanner.data.AiPlanDecision
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiWorkoutTransferTest {
    private val selection = AiCoachPrivacyPolicy.liquidRoute
    private val route = AiCoachRoute(selection.model, selection.revision, selection.providerTag, selection.providerName,
        completionLimit = 8192, strictJson = true)

    @Test fun coachSharesTrainingOnlyWithConsistentDatesAndDictionaryReferences() {
        val request = AiWorkoutTransfer.coach(history)
        val sent = checkNotNull(jsonObject(request.json))
        assertEquals("2000-01-05", sent.text("cutoff"))
        assertEquals(null, sent.obj("context")?.text("name"))
        assertEquals("2000-01-04", sent.obj("periods")?.text("comparisonEnd"))
        assertEquals("2000-01-03", sent.obj("weekly")?.text("start"))
        assertTrue(request.json.contains("[5,110,8]"))
        for (privateValue in listOf("2026-", "ofi", "tissue", "sleepHours", "bodyWeightKg",
            "MUSCLE_QUADS_LOAD_DAILY", "STRENGTH_PERFORMANCE", "weightedPullUpEstimated1Rm", "secret contact")) {
            assertFalse(privateValue, request.json.contains(privateValue))
        }
        val dictionary = checkNotNull(sent.obj("metricDictionary"))
        assertEquals(1, dictionary.array("groups")?.size())
        assertEquals(0, dictionary.obj("metrics")?.obj("workoutDays")?.get("uses")?.asInt)
        assertEquals(1, sent.obj("weekly")?.obj("values")?.array("workoutDays")?.size())
        assertEquals("2026-12-14", (request.axis.restore(AiCoachAssessment.Paragraph("2000-01-03"))
            as AiCoachAssessment.Paragraph).text)
    }

    @Test fun restoresLocalizedDatesAndPartialMonthsAcrossTheYearBoundary() {
        val axis = AiWorkoutTransfer.Axis(java.time.LocalDate.parse("2026-12-18"))
        val result = axis.restore(AiCoachAssessment.Sections(
            listOf("1999년 6월 21일부터 1999년 12월 29일까지", "1999년 12월", "2026년 12월 7일 기록"),
            listOf("1999-12-27 기준, 최근 28일 동안 24세트")
        )) as AiCoachAssessment.Sections
        assertEquals(listOf("2026년 6월 1일부터 2026년 12월 9일까지", "2026년 11월 11일~2026년 12월 11일",
            "2026년 12월 7일 기록"), result.diagnosis)
        assertEquals(listOf("2026-12-07 기준, 최근 28일 동안 24세트"), result.improvement)
    }

    @Test fun planReturnsShiftedDatesToLocalSimulationAndInvalidatesDatesFromOutsideTheRequest() = runBlocking {
        val raw = """{"asOfLocalDate":"2026-12-16","zoneId":"Asia/Seoul","requestId":"req","contractVersion":"1.0.0",
            "history":$history,"email":"secret@example.test","referenceWindow":["2026-12-17","2027-01-13"],
            "applyWindow":["2026-12-17","2026-12-23"],"catalog":{"rows":[["barbell_back_squat","Squat"]]},
            "future":{"days":[["2026-12-17","SCHEDULED",[["p1","barbell_back_squat",1,"PLANNED",true,[[1,5,null,110,null,120,"EXPLICIT_LOAD",false]]]]]]}}"""
        val answer = """{"requestId":"req","status":"CHANGE","assessment":"On 2000-01-06","proposal":"Move the session",
            "commands":[
            {"batch":"move","type":"MOVE_ITEM","date":"2000-01-06","itemRef":"p1","stableKey":"barbell_back_squat",
              "toDate":"2000-01-08","newStableKey":null,"newOrder":null,"sets":[]},
            {"batch":"invalid","type":"MOVE_ITEM","date":"2026-12-17","itemRef":"p1","stableKey":"barbell_back_squat",
              "toDate":"2000-02-04","newStableKey":null,"newOrder":null,"sets":[]}]}"""
        val transport = Reply(answer)
        val remote = OpenRouterAiCoach(transport, selected = { selection })
        val result = remote.plan("fixture", route, raw, "req", "system",
            checkNotNull(jsonObject("""{"json_schema":{"schema":{"type":"object"}}}"""))) {}
        assertEquals(AiPlanDecision.CHANGE, result.status)
        assertEquals("On 2026-12-17", result.assessment)
        assertEquals("2026-12-17", result.commands[0].date)
        assertEquals("2026-12-19", result.commands[0].toDate)
        assertEquals("p1", result.commands[0].itemRef)
        assertEquals("barbell_back_squat", result.commands[0].stableKey)
        assertEquals("", result.commands[1].date)
        assertEquals("", result.commands[1].toDate)
        val sent = transport.sent()
        assertTrue(sent.contains("[\"2000-01-06\",\"2000-01-12\"]"))
        assertTrue(sent.contains("110"))
        assertFalse(sent.contains("2026-"))
        assertFalse(sent.contains("2027-"))
        assertFalse(sent.contains("Asia/Seoul"))
        assertFalse(sent.contains("secret"))
    }

    @Test fun addsExplicitWorkoutGuidanceAsItsOwnUserMessageForBothRequests() = runBlocking {
        val note = checkNotNull(AiRequestConsideration.fromDraft("  2026년 12월 19일과 2026-12-20엔 운동을 쉬고 싶어요.  "))
        val expected = "2000-01-08과 2000-01-09엔 운동을 쉬고 싶어요."
        val input = AiCoachVerifiedInput(AiInsightPayload(history, history.length, 1, "fixture"), false, note)
        val evaluation = Reply("""{"diagnosis":["기록 확인"],"improvement":["휴식일 반영"]}""")
        OpenRouterAiCoach(evaluation, selected = { selection }).evaluate("fixture", route, input, "system", {}) {}
        evaluation.assertConsideration(expected)

        val plan = Reply("""{"requestId":"req","status":"NO_CHANGE","assessment":"운동 기록","proposal":"휴식 유지","commands":[]}""")
        OpenRouterAiCoach(plan, selected = { selection }).plan("fixture", route, """{"asOfLocalDate":"2026-12-16"}""",
            "req", "system", checkNotNull(jsonObject("""{"json_schema":{"schema":{"type":"object"}}}""")), note) {}
        plan.assertConsideration(expected)

        assertEquals(null, AiRequestConsideration.fromDraft(" \n "))
        for (rejected in listOf("coach@example.test", "010-1234-5678", "sk-or-v1-" + "x".repeat(32),
            "x".repeat(AiRequestConsideration.MAX_LENGTH + 1))) {
            val error = runCatching { AiRequestConsideration.fromDraft(rejected) }.exceptionOrNull()
            assertEquals(AiCoachError.RequestConsiderationRejected, (error as AiCoachFailure).error)
        }
    }

    @Test fun approvalIsSpecificToTheCostFreeModelRevisionAndTermsBinding() {
        val policy = AiCoachPrivacyPolicy.forRoute(selection)
        assertTrue(policy.allows(selection))
        assertEquals(AiModelPrivacy.Training.MayTrain, policy.training)
        val other = listOf(
            selection.copy(model = "liquid/alternative:free"),
            selection.copy(revision = "liquid/lfm-3-1.7b-20261201"),
            selection.copy(providerTag = "other"), AiCoachModelPolicy.route.selection
        )
        for (unapproved in other) {
            assertFalse(AiCoachPrivacyPolicy.forRoute(unapproved).allows(unapproved))
            assertTrue(AiCoachPrivacyPolicy.consentBinding(unapproved) != AiCoachPrivacyPolicy.consentBinding(selection))
        }
        assertTrue(AiCoachPrivacyPolicy.consentBinding(selection).endsWith(AiWorkoutTransfer.VERSION))
    }

    @Test fun providerBoundaryChecksRoutedModelConsentCallbackAndMinimizesCoachBody() = runBlocking {
        var selected = selection
        val transport = Reply("""{"diagnosis":["Training on 2000-01-04"],"improvement":["Keep workload steady"]}""")
        val remote = OpenRouterAiCoach(transport, selected = { selected })
        val input = AiCoachVerifiedInput(AiInsightPayload(history, history.length, 1, "fixture"), false)
        val blocked = runCatching {
            remote.evaluate("fixture", route, input, "prompt", {}) { throw AiCoachFailure(AiCoachError.InputRejected) }
        }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.InputRejected, blocked.error)
        assertEquals(null, transport.body)
        val result = remote.evaluate("fixture", route, input, "system", {}) {}
        assertEquals(2, transport.body?.array("messages")?.size())
        assertEquals(listOf("Training on 2026-12-15"), (result.assessment as AiCoachAssessment.Sections).diagnosis)
        assertFalse(transport.sent().contains("2026"))
        assertFalse(transport.sent().contains("tissue"))
        val routing = checkNotNull(transport.body?.obj("provider"))
        assertEquals("liquid", routing.array("only")?.get(0)?.asString)
        assertFalse(checkNotNull(routing.bool("allow_fallbacks")))
        assertTrue(routing.obj("max_price")!!.entrySet().all { it.value.asInt == 0 })

        selected = selection.copy(revision = "liquid/different")
        val failure = runCatching {
            remote.evaluate("fixture", route, input, "system", {}) { error("route must not post") }
        }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.ProviderPrivacyPending, failure.error)
    }

    private inner class Reply(private val content: String) : AiCoachTransport {
        var body: JsonObject? = null
        fun sent() = checkNotNull(body?.array("messages")?.get(1)?.asJsonObject?.text("content"))

        fun assertConsideration(expected: String) {
            val messages = checkNotNull(body?.array("messages"))
            assertEquals(listOf("system", "user", "user"), messages.map { it.asJsonObject.text("role") })
            val typed = checkNotNull(messages[2].asJsonObject.text("content"))
            assertEquals(expected, jsonObject(typed)?.text("trainingConsideration"))
            assertFalse(body.toString().contains("2026"))
            assertFalse(messages[0].toString().contains(expected))
            assertFalse(sent().contains(expected))
        }

        override suspend fun request(
            path: String, key: String?, body: JsonObject?, onStatus: (Int) -> Unit, beforePost: () -> Unit
        ): JsonObject {
            assertEquals("chat/completions", path)
            assertNotNull(body)
            beforePost()
            this.body = body
            return checkNotNull(jsonObject("""{"provider":"${route.providerName}","model":"${route.model}",
                "usage":{"cost":0,"is_byok":false},"choices":[{"finish_reason":"stop","message":{}}]}""")).apply {
                array("choices")!![0].asJsonObject.obj("message")!!.addProperty("content", content)
            }
        }
    }

    private val history = """{
        "schemaVersion":"3.0.0","cutoff":"2026-12-16","scope":["STRENGTH","FATIGUE","TISSUE","PLAN"],
        "context":{"firstWorkoutDate":"2026-12-14","strengthIndexInputStart":"2026-12-14","sleepHours":8,"name":"canonical"},
        "periods":{"comparisonEnd":"2026-12-15","windows":[{"current":["2026-12-10","2026-12-16",5]}]},
        "metricDictionary":{"groups":[["fatigue"],["sets"],["bodyweight"]],"metrics":{
            "ofi":{"uses":0},"workoutDays":{"uses":1},"weightedPullUpEstimated1Rm":{"uses":2}}},
        "weekly":{"start":"2026-12-14","values":{"workoutDays":[1],"ofi":[4],"STRENGTH_PERFORMANCE":[100]}},
        "daily":{"values":{"ofi":[4]}},"metricQuality":{"available":{"ofi":[1],"workoutDays":[1]}},
        "personalBaseline":{"metrics":{"ofi":{"mean":4}}},"ofiAtCutoff":{"ofi":4},"ofi28d":{"ofi":4},
        "tissue":{"referenceTime":"2026-12-16T08:00:00Z","symptoms":"secret contact"},
        "availability":{"fatigue":"AVAILABLE","tissue":"AVAILABLE","badminton":"NO_RECORD"},
        "exposure":{"rows":[["MUSCLE_QUADS_LOAD_DAILY",5],["muscleDays_PRIMARY_QUADS",3]]},
        "strengthEstimates":{"targets":[{"loadBasis":"BODYWEIGHT_PLUS_ADDED_LOAD","medianKg":100},
            {"loadBasis":"EXTERNAL_LOAD","latestDate":"2026-12-14","medianKg":130}]},
        "evidence":{"exercises":[{"approvedName":"Squat","sessions":[{"date":"2026-12-14","sets":[[5,110,8]]}]}]},
        "bodyWeightKg":78,"localObservations":{"note":"secret contact"}
    }"""
}
