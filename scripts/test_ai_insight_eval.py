import json
import os
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

import ai_insight_eval as lab


MODEL = {"id": "labs/test:free", "canonical_slug": "labs/test-v1", "tag": "labs/global",
         "provider": "Labs", "privacy": "safety_retention"}
PRICES = {"prompt": "0", "completion": "0"}
ENDPOINT = {
    "name": "Labs | labs/test-v1:free", "model_id": MODEL["id"], "tag": MODEL["tag"],
    "provider_name": MODEL["provider"], "status": 0, "pricing": PRICES, "context_length": 150000,
    "supported_parameters": ["temperature", "max_tokens", "reasoning"], "safety_retention": True,
}
KEY = "sk-or-v1-test-test-test-test-test"
GOOD = {
    "observations": [{"claim": "기록일은 같다.", "evidence": ["periods.windows"]}],
    "interpretation": "훈련 노출이 달라졌다.", "limitations": "경기 결과 기록 없음",
    "insight": "최근 운동일은 일정했고 배드민턴 시간이 늘었습니다.",
}


def public(path, **kwargs):
    responses = {
        "models": [{"id": MODEL["id"], "canonical_slug": MODEL["canonical_slug"], "pricing": PRICES}],
        "models/labs/test:free/endpoints": {"endpoints": [ENDPOINT]},
        "endpoints/zdr": [ENDPOINT],
    }
    return 200, {"data": responses[path]}


def response(**updates):
    return {
        "model": MODEL["id"], "provider": MODEL["provider"], "id": "generation",
        "choices": [{"finish_reason": "stop", "message": {"content": json.dumps(GOOD, ensure_ascii=False)}}],
        "usage": {"cost": 0, "prompt_tokens": 370, "completion_tokens": 40,
                  "completion_tokens_details": {"reasoning_tokens": 21}},
    } | updates


class RouteTests(unittest.TestCase):
    def test_pinned_free_and_privacy_controls(self):
        endpoint = lab.route(MODEL, public)
        body = lab.request_body(MODEL, endpoint, "prompt", b"{}", "A")
        self.assertEqual(body["model"], MODEL["id"])
        self.assertEqual(body["provider"], {
            "only": ["labs/global"], "allow_fallbacks": False, "data_collection": "deny",
            "require_parameters": True, "max_price": {"prompt": 0, "completion": 0, "request": 0, "image": 0},
            "zdr": True,
        })
        self.assertEqual(body["reasoning"], {"exclude": True})
        self.assertEqual(lab.request_body(MODEL, endpoint, "prompt", b"{}", "B", "none")["reasoning"],
                         {"exclude": True, "effort": "none"})
        self.assertNotIn("models", body)
        self.assertNotIn("tools", body)

    def test_all_published_monetary_prices_must_be_explicit_zero(self):
        for pricing in ({}, {"prompt": 0}, PRICES | {"request": "0.01"},
                        PRICES | {"prompt": False}, PRICES | {"internal_reasoning": "0.1"}):
            with self.subTest(pricing=pricing):
                self.assertFalse(lab.free(pricing))
        self.assertTrue(lab.free(PRICES | {"discount": 75}))

    def test_catalog_paid_fails_before_reading_providers(self):
        with self.assertRaisesRegex(lab.Blocked, "Catalog"):
            lab.route(MODEL, lambda path: (200, {"data": [{"id": MODEL["id"], "pricing": {"prompt": 1}}]}))

    def test_provider_price_change_or_second_matching_endpoint_blocks(self):
        for endpoints in ([ENDPOINT | {"pricing": PRICES | {"request": "0.01"}}],
                          [ENDPOINT, ENDPOINT | {"tag": "labs/global/fast"}]):
            with self.subTest(endpoints=endpoints), self.assertRaises(lab.Blocked):
                lab.route(MODEL, lambda path: (
                    (200, {"data": {"endpoints": endpoints}}) if path.endswith("/endpoints") else public(path)
                ))

    def test_safety_retention_route_requires_exact_public_entry(self):
        with self.assertRaisesRegex(lab.Blocked, "Safety Retention"):
            lab.route(MODEL, lambda path: (200, {"data": []}) if path == "endpoints/zdr" else public(path))

    def test_context_guard(self):
        with self.assertRaisesRegex(lab.Blocked, "context"):
            lab.request_body(MODEL, ENDPOINT | {"context_length": 512}, "prompt", b"{}", "A")


class CompletionTests(unittest.TestCase):
    def test_preserves_original_response_and_usage(self):
        data = response()
        row = lab.completion(200, data, MODEL, "A", self.fail)
        self.assertEqual(row["response"], data["choices"][0]["message"]["content"])
        self.assertEqual(row["insight"], GOOD["insight"])
        self.assertEqual((row["status"], row["cost_usd"], row["reasoning_tokens"]), ("ok", 0, 21))

    def test_unknown_nonzero_and_fallback_are_distinct(self):
        samples = (
            (response(usage={}), "cost_unverified"),
            (response(usage={"cost": "0.00001"}), "nonzero_cost"),
            (response(model="labs/other:free"), "route_mismatch"),
            (response(provider="Other"), "route_mismatch"),
            (response(usage={"cost": 0, "is_byok": True}), "route_mismatch"),
        )
        for data, expected in samples:
            with self.subTest(expected=expected):
                self.assertEqual(lab.completion(200, data, MODEL, "A", lambda _: {})["status"], expected)

    def test_generation_lookup_can_confirm_zero_cost_and_provider(self):
        row = lab.completion(200, response(usage={}, provider=None), MODEL, "A",
                             lambda _: {"total_cost": 0, "provider_name": "Labs"})
        self.assertEqual((row["status"], row["cost_source"]), ("ok", "generation.total_cost"))

    def test_pinned_version_can_be_returned_as_response_model(self):
        row = lab.completion(200, response(model="labs/test-v1:free"), MODEL, "A", self.fail)
        self.assertEqual(row["status"], "ok")

    def test_empty_invalid_and_truncated_response_fail_separately(self):
        for reason, content, expected in (
            ("stop", "", "empty_response"), ("stop", "plain text", "format_error"),
            ("stop", "[]", "format_error"), ("length", "partial", "truncated"),
        ):
            with self.subTest(expected=expected):
                data = response(choices=[{"finish_reason": reason, "message": {"content": content}}])
                self.assertEqual(lab.completion(200, data, MODEL, "A", self.fail)["status"], expected)

    def test_ordinary_failure_classification_does_not_invent_zero_billing(self):
        for status, expected in ((401, "authentication"), (429, "rate_limit"), (502, "provider_error")):
            with self.subTest(status=status):
                row = lab.completion(status, {"error": {"code": status}}, MODEL, "A", self.fail)
                self.assertEqual(row["status"], expected)
                self.assertIsNone(row["cost_usd"])

    def test_provider_rate_limit_distinguished_from_account_limit(self):
        row = lab.completion(429, {"error": {"code": 429, "message": "busy",
                             "metadata": {"limit_source": "upstream_provider_shared_pool"}}},
                             MODEL, "A", self.fail)
        self.assertEqual(row["status"], "provider_rate_limit")
        self.assertEqual(row["limit_source"], "upstream_provider_shared_pool")


class LocalRunTests(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        raw = b'{"schemaVersion":"3.0.0","summaryEngineVersion":"1.2.0","privacyPolicy":"EXTERNAL_DEFAULT_V1"}'
        (self.root / "fixture.json").write_bytes(raw)
        self.spec = {"file": "fixture.json", "sha256": lab.hashlib.sha256(raw).hexdigest(), "bytes": len(raw)}
        self.manifest = {"schema": "3.0.0", "engine": "1.2.0", "promptVersion": "v0",
                         "cases": {"A": {"inputs": {"16k": self.spec}}}, "models": {"labs": MODEL}}
        self.plan = lab.experiments
        self.args = SimpleNamespace(stage="screen", model=["labs"], extra_level=[], case=[],
                                    reasoning_profile="default", fixtures=self.root,
                                    output=self.root / "output")
        self.ledger = self.args.output / "requests.jsonl"
        plan = patch.object(lab, "experiments", return_value=[("labs", "A", "16k", "A", 0)])
        self.addCleanup(plan.stop)
        plan.start()

    def test_no_credential_and_unlisted_payload_never_send(self):
        with patch.dict(os.environ, {}, clear=True), self.assertRaisesRegex(lab.Blocked, "OPENROUTER_API_KEY"):
            lab.run(self.args, self.manifest, "", self.fail)
        (self.root / self.spec["file"]).write_bytes(b"private payload")
        with patch.dict(os.environ, {"OPENROUTER_API_KEY": KEY}), self.assertRaisesRegex(lab.Blocked, "fixture"):
            lab.run(self.args, self.manifest, "", self.fail)
        self.assertFalse(self.ledger.exists())

    def test_retries_preconnection_once_and_exports_without_secrets(self):
        attempts = []

        def transport(path, **kwargs):
            if path != "chat/completions":
                return public(path, **kwargs)
            self.assertEqual(kwargs["key"], KEY)
            attempts.append(path)
            if len(attempts) == 1:
                return 0, {"transport": "preconnect"}
            return 200, response(choices=[{"finish_reason": "stop", "message": {"content": json.dumps(
                GOOD | {"insight": "응답 " + KEY}, ensure_ascii=False)}}])

        with patch.dict(os.environ, {"OPENROUTER_API_KEY": KEY}), patch.object(lab.time, "sleep"):
            lab.run(self.args, self.manifest, "", transport)
            lab.run(self.args, self.manifest, "", self.fail)
        rows = [json.loads(line) for line in self.ledger.read_text(encoding="utf-8").splitlines()]
        self.assertEqual([r["status"] for r in rows if r["event"] == "result"], ["network_preconnect", "ok"])
        self.assertEqual(len(attempts), 2)
        self.assertNotIn(KEY, self.ledger.read_text(encoding="utf-8"))
        lab.export(self.args.output)
        review = (self.args.output / "blind-review.jsonl").read_text(encoding="utf-8")
        self.assertNotIn(KEY, review)
        self.assertNotIn(MODEL["provider"], review)
        self.assertIn("[REDACTED]", review)

    def test_daily_rate_limit_is_recorded_without_retry(self):
        attempts = []

        def transport(path, **kwargs):
            if path != "chat/completions":
                return public(path, **kwargs)
            attempts.append(path)
            return 429, {"error": {"code": 429}}

        with patch.dict(os.environ, {"OPENROUTER_API_KEY": KEY}), self.assertRaisesRegex(lab.Blocked, "rate_limit"):
            lab.run(self.args, self.manifest, "", transport)
        self.assertEqual(len(attempts), 1)
        self.assertIn('"status": "rate_limit"', self.ledger.read_text(encoding="utf-8"))

    def test_screen_budget_and_case_alias(self):
        manifest = lab.read_json(lab.DOCS / "manifest.json")
        self.assertEqual(len(self.plan("screen", manifest["screenModels"], [])), 15)
        cases = manifest["cases"]
        self.assertEqual(cases["D"]["inputs"]["16k"], cases["H"]["inputs"]["16k"])
        for case in "ACEG":
            self.assertEqual(cases[case]["inputs"]["24k"]["sha256"], cases[case]["inputs"]["32k"]["sha256"])


if __name__ == "__main__":
    unittest.main()
