import hashlib
import json
import unittest

import ai_insight_coaching_eval as coaching


class CoachingTest(unittest.TestCase):
    def test_training_overrides_explicit_modules(self):
        self.assertEqual(coaching.select_modules(("TRAINING", "STRENGTH", "TISSUE")), ("overall",))

    def test_explicit_domains_and_optional_hypertrophy(self):
        self.assertEqual(coaching.select_modules(("BADMINTON", "STRENGTH"), True),
                         ("strength", "badminton", "hypertrophy"))
        self.assertEqual(coaching.select_modules(("BADMINTON",)), ("badminton",))
        self.assertEqual(coaching.select_modules((), True), ("hypertrophy",))

    def test_length_pair_changes_only_character_range(self):
        long = coaching.system_prompt("v3-long", ("overall",))
        short = coaching.system_prompt("v3-short", ("overall",))
        self.assertEqual(short.replace("150~300자", "200~400자", 1), long)
        self.assertNotIn(coaching.system_prompt("v3-long", ("tissue",)).split("\n\n")[3], short)

    def test_historical_v2_prompt_hash(self):
        old_plan = coaching.lab.read_json(coaching.V2.parent / "plan.json")
        system = coaching.system_prompt("v2", ("overall",))
        sha = hashlib.sha256(system.encode()).hexdigest()
        self.assertEqual(sha, next(r["system_sha"] for r in old_plan["jobs"] if r["arm"] == "v2" and r["case"] == "A"))

    def test_json_format_and_each_length_window(self):
        data = json.dumps({"insight": "가" * 305, "evidence": [{"ref": "weekly.start", "fact": "확인"}]})
        self.assertTrue(coaching.response_fields(data, "v3-long")["length_ok"])
        self.assertTrue(coaching.response_fields(data, "v3-calibrated")["length_ok"])
        self.assertTrue(coaching.response_fields(data, "v3-active")["length_ok"])
        self.assertFalse(coaching.response_fields(data, "v3-short")["length_ok"])
        self.assertEqual(coaching.response_fields("[]", "v3-long")["status"], "format_error")
        self.assertEqual(coaching.response_fields('{"insight":"가","evidence":[]}', "v3-long")["status"], "format_error")

    def test_quota_reset_from_official_header(self):
        self.assertEqual(coaching.retry_at({"error": {"metadata": {"headers": {"X-RateLimit-Reset": "1234"}}}}), 1234)
        self.assertIsNone(coaching.retry_at({}))

    def test_calibration_only_adds_to_common_prompt(self):
        base = coaching.system_prompt("v3-long", ("fatigue",))
        for arm, file in coaching.SUPPLEMENTS.items():
            with self.subTest(arm=arm):
                supplement = (coaching.PROMPTS / file).read_text(encoding="utf-8").strip()
                calibrated = coaching.system_prompt(arm, ("fatigue",))
                self.assertEqual(calibrated.replace("\n\n" + supplement, "", 1), base)

    def test_original_phase3_prompts_still_match_published_hashes(self):
        original = coaching.lab.read_json(coaching.EXPERIMENT / "plan.json")
        for job in original["initial_trials"] + original["calibration_trials"]:
            system = coaching.system_prompt(job["arm"], job["modules"])
            self.assertEqual(hashlib.sha256(system.encode()).hexdigest(), job["prompt_sha"])

    def test_staged_coaching_keeps_original_active_directions(self):
        first = (coaching.PROMPTS / coaching.SUPPLEMENTS["v3-active"]).read_text(encoding="utf-8").strip()
        staged = (coaching.PROMPTS / coaching.SUPPLEMENTS["v3-active-staged"]).read_text(encoding="utf-8").strip()
        self.assertTrue(staged.startswith(first + "\n\n"))
        self.assertEqual([case for case, *_ in coaching.STAGED_COACHING], ["B", "J"])


if __name__ == "__main__":
    unittest.main()
