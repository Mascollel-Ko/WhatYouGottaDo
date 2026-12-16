"""Regression tests for the experimental catalog codecs (no network)."""

from copy import deepcopy
import json
import unittest

from ai_plan_gemma_experiment import ROOT, originals
from ai_plan_pack import COLUMNS, TEXT, TIMELINE, VERSIONS, VERSION, dumps, transform_payload, transform_request


class AiPlanPackTest(unittest.TestCase):
    def assert_round_trip(self, payload, version):
        packed = transform_payload(payload, version=version)
        restored = transform_payload(packed, unpack=True)
        self.assertEqual(dumps(payload, sort_keys=True), dumps(restored, sort_keys=True))
        return packed

    def test_archived_requests_keep_catalog_authority_and_request_settings(self):
        directory = ROOT / "docs/validation/ai-plan-adjustment"
        for name in ("final", "initial"):
            original, _, _ = originals(directory, name)
            for version in VERSIONS:
                with self.subTest(name=name, version=version):
                    self.assert_round_trip(original, version)
                    request_path = directory / ("ai-plan-final-request.json" if name == "final" else "ai-plan-synthetic-request.json")
                    request = json.loads(request_path.read_bytes())
                    packed = transform_request(request, version=version)
                    self.assertEqual(request["model"], packed["model"])
                    self.assertEqual(request["provider"], packed["provider"])
                    restored = transform_request(packed, unpack=True)
                    for part in request["messages"]:
                        if part["role"] == "user":
                            part["content"] = dumps(json.loads(part["content"]))
                    self.assertEqual(dumps(request, sort_keys=True), dumps(restored, sort_keys=True))

    def test_dynamic_identities_profiles_flags_zero_and_missing(self):
        original, _, _ = originals(None, "final")
        catalog = original["catalog"]
        before = deepcopy(catalog["rows"][0])
        catalog["rows"][0][2] = False
        custom = deepcopy(before)
        custom[:3] = ["local-exercise-test", 'Exercise\t1\n\\상단 | "test"', True]
        custom[3] = [["GLUTES", "PRIMARY", 0.0, None], ["GLUTES", "SUPPORTIVE", 1.0, "SYNTHETIC_ONLY"]]
        custom[4] = []
        custom[-1] = [False, True, "NO_NUMERIC_LOAD_DECLARED"]
        catalog["rows"].append(custom)
        for version in VERSIONS:
            with self.subTest(version=version):
                self.assert_round_trip(original, version)

    def test_unknown_reference_and_bad_column_width_fail(self):
        original, _, _ = originals(None, "final")
        numeric = transform_payload(original, version=VERSION)
        numeric["catalog"]["rows"][0][3] = 9_999
        with self.assertRaises(ValueError):
            transform_payload(numeric, unpack=True)
        columnar = transform_payload(original, version=COLUMNS)
        columnar["catalog"]["refs"]["muscle"][0] = 0
        with self.assertRaises(ValueError):
            transform_payload(columnar, unpack=True)

    def test_repeat_dates_and_sets_are_lossless_including_empty_days(self):
        original, _, _ = originals(None, "final")
        for version in (TEXT, TIMELINE):
            with self.subTest(version=version):
                packed = self.assert_round_trip(original, version)
                self.assertLess(len(packed["future"]["setLists"]), 3)
                self.assertEqual(28, len(packed["future"]["days"]))
                self.assertEqual(original["applyWindow"], packed["applyWindow"])


if __name__ == "__main__":
    unittest.main()
