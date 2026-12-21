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
    private val selection = AiModelSelection("sample/coach:free", "sample/coach-20261216", "example/v2", "Example")

    private fun gateway(transport: Reply, selected: () -> AiModelSelection? = { selection }) =
        OpenRouterAiCoach(transport, selected = selected, catalog = AiModelCatalog(transport, setOf(selection)) { java.time.Instant.EPOCH })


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
        val remote = gateway(transport)
        val route = remote.preflight("fixture")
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
        val coach = gateway(evaluation) { null }
        coach.evaluate("fixture", coach.preflight("fixture"), input, "system", {}) {}
        evaluation.assertConsideration(expected)

        val plan = Reply("""{"requestId":"req","status":"NO_CHANGE","assessment":"운동 기록","proposal":"휴식 유지","commands":[]}""")
        val planner = gateway(plan) { null }
        planner.plan("fixture", planner.preflight("fixture"), """{"asOfLocalDate":"2026-12-16"}""",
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
        val selection = AiCoachPrivacyPolicy.liquidRoute
        val policy = AiCoachPrivacyPolicy.forRoute(selection)
        assertTrue(selection.allowsWorkoutData())
        assertTrue(AiCoachPrivacyPolicy.requiresTrainingConsent(selection))
        assertFalse(AiCoachPrivacyPolicy.requiresTrainingConsent(AiCoachPrivacyPolicy.decartRoute))
        assertFalse(policy.copy(trialOnly = true).allows(selection))
        assertFalse(policy.copy(training = AiModelPrivacy.Training.Unknown).allows(selection))
        assertFalse(policy.copy(retentionAsNeeded = false).allows(selection))
        assertFalse(policy.copy(terms = null).allows(selection))
        assertEquals(AiModelPrivacy.Training.MayTrain, policy.training)
        val other = listOf(
            selection.copy(model = "liquid/alternative:free"),
            selection.copy(revision = "liquid/lfm-3-1.7b-20261301"),
            selection.copy(providerTag = "other"), AiCoachModelPolicy.route.selection
        )
        for (unapproved in other) {
            assertFalse(AiCoachPrivacyPolicy.forRoute(unapproved).allows(unapproved))
            assertTrue(AiCoachPrivacyPolicy.consentBinding(unapproved) != AiCoachPrivacyPolicy.consentBinding(selection))
        }
        assertTrue(AiCoachPrivacyPolicy.consentBinding(selection).endsWith(AiWorkoutTransfer.VERSION + "|workout-consent-v4"))
    }

    @Test fun providerBoundaryChecksRoutedModelConsentCallbackAndMinimizesCoachBody() = runBlocking {
        var selected = selection
        val transport = Reply("""{"diagnosis":["Training on 2000-01-04"],"improvement":["Keep workload steady"]}""")
        val remote = gateway(transport) { selected }
        val route = remote.preflight("fixture")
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
        assertEquals(selection.providerTag, routing.array("only")?.get(0)?.asString)
        assertEquals(true, routing.bool("zdr"))
        assertEquals("deny", routing.text("data_collection"))
        assertFalse(checkNotNull(routing.bool("allow_fallbacks")))
        assertTrue(routing.obj("max_price")!!.entrySet().all { it.value.asInt == 0 })

        transport.safetyRetention = true
        transport.body = null
        val failure = runCatching {
            remote.evaluate("fixture", route, input, "system", {}) { error("route must not post") }
        }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.StrictFreeUnavailable, failure.error)
        assertEquals(null, transport.body)
    }

    @Test fun liquidTransferRequiresMatchingChoiceAndFinalConsentAndStaysPinnedAtZeroPrice() = runBlocking<Unit> {
        val liquid = AiCoachPrivacyPolicy.liquidRoute
        var manual: AiModelSelection? = liquid
        val transport = Reply("""{"diagnosis":["Consistent workload"],"improvement":["Keep workload steady"]}""", liquid)
        val remote = OpenRouterAiCoach(transport, selected = { manual })
        val route = remote.preflight("fixture")
        val input = AiCoachVerifiedInput(AiInsightPayload(history, history.length, 1, "fixture"), false)
        val blocked = runCatching {
            remote.evaluate("fixture", route, input, "system", {}) { throw AiCoachFailure(AiCoachError.InputRejected) }
        }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.InputRejected, blocked.error)
        assertEquals(null, transport.body)
        manual = null
        val changed = runCatching {
            remote.evaluate("fixture", route, input, "system", {}) {}
        }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.ModelSelectionRequired, changed.error)
        assertEquals(null, transport.body)
        val automatic = remote.preflight("fixture")
        assertTrue(automatic.automatic)
        assertEquals(liquid, automatic.selection)
        val withdrawn = runCatching {
            remote.evaluate("fixture", automatic, input, "system", {}) { throw AiCoachFailure(AiCoachError.InputRejected) }
        }.exceptionOrNull() as AiCoachFailure
        assertEquals(AiCoachError.InputRejected, withdrawn.error)
        assertEquals(null, transport.body)
        remote.evaluate("fixture", automatic, input, "system", {}) {}
        val routing = checkNotNull(transport.body?.obj("provider"))
        assertEquals("allow", routing.text("data_collection"))
        assertFalse(routing.has("zdr"))
        assertEquals(false, routing.bool("allow_fallbacks"))
        assertEquals(liquid.providerTag, routing.array("only")?.single()?.asString)
        assertTrue(routing.obj("max_price")!!.entrySet().all { it.value.asInt == 0 })
        assertFalse(transport.sent().contains("2026"))
        assertFalse(transport.sent().contains("secret contact"))
    }

    private inner class Reply(
        private val content: String, private val selection: AiModelSelection = this@AiWorkoutTransferTest.selection
    ) : AiCoachTransport {
        var body: JsonObject? = null
        var safetyRetention = false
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
            val model = selection.model
            val revision = selection.revision
            val endpoint = """{"model_id":"$model","tag":"${selection.providerTag}","provider_name":"${selection.providerName}",
                "name":"${selection.providerName} | $revision:free","status":0,"context_length":262144,
                "max_completion_tokens":8192,"pricing":{"prompt":0,"completion":0},
                "safety_retention":$safetyRetention,"supported_parameters":["max_tokens","structured_outputs"]}"""
            if (path != "chat/completions") return checkNotNull(jsonObject(when (path) {
                "key" -> """{"data":{"is_free_tier":true}}"""
                "endpoints/zdr" -> """{"data":[$endpoint]}"""
                "models", "models/user" -> """{"data":[{"id":"$model","canonical_slug":"$revision",
                    "pricing":{"prompt":0,"completion":0},
                    "architecture":{"input_modalities":["text"],"output_modalities":["text"]}}]}"""
                "models/$model/endpoints" -> """{"data":{"id":"$model","endpoints":[$endpoint]}}"""
                else -> error("Unexpected path")
            }))
            assertNotNull(body)
            beforePost()
            this.body = body
            return checkNotNull(jsonObject("""{"provider":"${selection.providerName}","model":"${selection.model}",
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
