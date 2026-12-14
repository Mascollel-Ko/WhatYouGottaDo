"""Compare Phase 3 coaching prompts using the frozen Phase 2 synthetic inputs."""

import argparse
import hashlib
import json
import re
import sys
import time
from pathlib import Path
from urllib.parse import urlencode

import ai_insight_eval as lab

EXPERIMENT = lab.REPO / "docs/experiments/ai-insight-phase3"
PROMPTS = EXPERIMENT / "prompts-v3"
V2 = lab.DOCS / "prompts-v2/prompts.md"
MODULES = {
    "TRAINING": "overall", "STRENGTH": "strength", "BADMINTON": "badminton",
    "FATIGUE": "fatigue", "TISSUE": "tissue", "PLAN": "plan",
}
# Run the length pair first so throttling cannot split the primary comparison.
TRIALS = (
    ("A", "v3-short", ("TRAINING", "STRENGTH", "BADMINTON"), False),
    ("A", "v3-long", ("TRAINING", "STRENGTH", "BADMINTON"), False),
    ("B", "v3-long", ("STRENGTH",), False),
    ("E", "v3-long", ("TRAINING",), False),
    ("C", "v3-long", ("STRENGTH",), False),
    ("C", "v2", ("STRENGTH",), False),
    ("D", "v3-long", ("BADMINTON",), False),
    ("F", "v3-long", ("TRAINING",), False),
    ("J", "v3-long", ("FATIGUE",), False),
    ("K", "v3-long", ("PLAN",), False),
    ("G", "v3-long", ("STRENGTH",), True),
    ("F", "v3-short", ("TRAINING",), False),
)
CALIBRATION = (
    ("B", "v3-calibrated", ("STRENGTH",), False),
    ("C", "v3-calibrated", ("STRENGTH",), False),
    ("D", "v3-calibrated", ("BADMINTON",), False),
    ("E", "v3-calibrated", ("TRAINING",), False),
    ("J", "v3-calibrated", ("FATIGUE",), False),
)
ACTIVE_COACHING = (
    ("B", "v3-active", ("STRENGTH",), False),
    ("C", "v3-active", ("STRENGTH",), False),
    ("J", "v3-active", ("FATIGUE",), False),
)
STAGED_COACHING = (
    ("B", "v3-active-staged", ("STRENGTH",), False),
    ("J", "v3-active-staged", ("FATIGUE",), False),
)
STAGES = {
    "initial": (TRIALS, 1, "plan.json"),
    "calibration": (CALIBRATION, len(TRIALS) + 1, "plan-calibration.json"),
    "active-coaching": (ACTIVE_COACHING, len(TRIALS) + len(CALIBRATION) + 1, "plan-active-coaching.json"),
    "staged-coaching": (STAGED_COACHING, len(TRIALS) + len(CALIBRATION) + len(ACTIVE_COACHING) + 1,
                        "plan-staged-coaching.json"),
}
SUPPLEMENTS = {
    "v3-calibrated": "calibration-phase3.txt", "v3-active": "active-coaching-initial.txt",
    "v3-active-staged": "calibration.txt",
}
STOP = lab.STOP | {"provider_rate_limit"}


def select_modules(domains, hypertrophy=False):
    if "TRAINING" in domains:
        return ("overall",)
    selected = tuple(module for domain, module in MODULES.items() if domain in domains)
    return selected + (("hypertrophy",) if hypertrophy else ())


def v2_modules(path=V2):
    return dict(re.findall(r"(?ms)^## (\w+)\.txt\n\n~~~text\n(.*?)\n~~~", path.read_text(encoding="utf-8")))


def system_prompt(arm, modules):
    parts = ("common", *modules, "output_format")
    if arm == "v2":
        files = v2_modules()
        return "\n\n".join(files[name].strip() for name in parts)
    texts = [(PROMPTS / f"{name}.txt").read_text(encoding="utf-8").strip() for name in parts]
    if arm == "v3-short":
        texts[-1] = texts[-1].replace("200~400자", "150~300자", 1)
    elif arm in SUPPLEMENTS:
        texts[0] += "\n\n" + (PROMPTS / SUPPLEMENTS[arm]).read_text(encoding="utf-8").strip()
    return "\n\n".join(texts)


def response_fields(content, arm):
    low, high = (200, 400) if arm == "v3-long" or arm in SUPPLEMENTS else (150, 300)
    try:
        response = json.loads(content)
    except (TypeError, ValueError):
        return {"status": "format_error"}
    if not isinstance(response, dict) or set(response) != {"insight", "evidence"}:
        return {"status": "format_error"}
    insight, evidence = response["insight"], response["evidence"]
    if not isinstance(insight, str) or not insight.strip():
        return {"status": "format_error"}
    if not isinstance(evidence, list) or not 1 <= len(evidence) <= 3 or not all(
        isinstance(row, dict) and set(row) == {"ref", "fact"}
        and all(isinstance(value, str) and value.strip() for value in row.values())
        for row in evidence
    ):
        return {"status": "format_error"}
    size = len(insight.strip())
    return {
        "status": "ok", "insight": insight, "evidence": evidence, "insight_chars": size,
        "length_ok": low <= size <= high, "single_paragraph": len(insight.strip().splitlines()) == 1,
    }


def retry_at(data):
    if not isinstance(data, dict):
        return None
    metadata = (data.get("error") or {}).get("metadata") or {}
    headers = metadata.get("headers") or {}
    value = next((v for k, v in headers.items() if k.lower() == "x-ratelimit-reset"), "")
    return int(value) if str(value).isdigit() else None


def setup(fixtures, output, stage):
    manifest = lab.read_json(lab.DOCS / "manifest.json")
    model = manifest["models"]["muse_meta"]
    jobs = []
    trials, start, plan_name = STAGES[stage]
    for index, (case, arm, domains, hypertrophy) in enumerate(trials, start):
        level = "extended" if case == "E" else "16k"
        spec = manifest["cases"][case]["inputs"][level]
        raw, _ = lab.checked_payload(fixtures, spec, manifest)
        selected = select_modules(domains, hypertrophy)
        prompt = system_prompt(arm, selected)
        description = {
            "trial": index, "case": case, "arm": arm, "level": level, "modules": selected,
            "model": model["id"], "provider_tag": model["tag"],
            "payload_file": spec["file"], "payload_sha": spec["sha256"],
            "prompt_sha": hashlib.sha256(prompt.encode()).hexdigest(), "prompt_bytes": len(prompt.encode()),
        }
        jobs.append((description, prompt, raw))
    output.mkdir(parents=True, exist_ok=True)
    (output / plan_name).write_text(json.dumps({
        "temperature": 0.2, "reasoning": "minimal", "max_output": lab.MAX_OUTPUT,
        "trials": [m for m, _, _ in jobs],
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return jobs, model


def run(jobs, model, path):
    key = lab.load_key()
    events = [json.loads(line) for line in path.read_text(encoding="utf-8").splitlines()] if path.exists() else []
    started = {row["trial"] for row in events if row["event"] == "start"}
    completed = {row["trial"] for row in events if row["event"] == "result"}
    if started != completed or any(row.get("status") in STOP for row in events):
        raise lab.Blocked("Existing ledger has an unresolved or stop-condition request")
    for info, system, raw in jobs:
        if info["trial"] in completed:
            continue
        endpoint = lab.route(model)
        body = lab.request_body(model, endpoint, system, raw, "B", "minimal")
        body["messages"][0]["content"] = system
        info = info | {"at": lab.utc_now()}
        lab.append_record(path, info | {"event": "start"}, key)
        start = time.monotonic()
        status, data = lab.http("chat/completions", key=key, body=body)
        elapsed = round((time.monotonic() - start) * 1000)

        def lookup(generation_id):
            code, result = lab.http("generation?" + urlencode({"id": generation_id}), key=key)
            return result.get("data", {}) if code == 200 else {}

        result = lab.completion(status, data, model, "B", lookup)
        if result["status"] == "ok":
            result.pop("insight", None)
            result.pop("insight_chars", None)
            result.pop("insight_single_paragraph", None)
            result.update(response_fields(result["response"], info["arm"]))
        if status == 429:
            result["reset_ms"] = retry_at(data)
        lab.append_record(path, info | result | {"event": "result", "latency_ms": elapsed}, key)
        print(info["case"], info["arm"], result["status"], elapsed, flush=True)
        if result["status"] in STOP:
            raise lab.Blocked(f"Paused after {result['status']}")
        time.sleep(1)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--fixtures", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--stage", choices=STAGES, default="initial")
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()
    try:
        jobs, model = setup(args.fixtures, args.output, args.stage)
        if args.dry_run:
            print(f"{len(jobs)} requests prepared with verified fixture hashes")
        else:
            lock = args.output / ".running"
            try:
                lock.touch(exist_ok=False)
            except FileExistsError:
                raise lab.Blocked("This experiment output is already locked") from None
            try:
                run(jobs, model, args.output / "requests.jsonl")
            finally:
                lock.unlink()
    except lab.Blocked as error:
        parser.exit(2, str(error) + "\n")


if __name__ == "__main__":
    main()
