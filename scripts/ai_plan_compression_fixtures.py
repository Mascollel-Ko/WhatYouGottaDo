"""Offline plan-density fixtures for the AI Plan compression experiment."""

import argparse
from collections import Counter
from copy import deepcopy
from pathlib import Path

from ai_plan_gemma_experiment import GemmaTokens, build, load, measure, originals, write
from ai_plan_pack import TIMELINE, dumps, guide, require, transform_payload


STRENGTH = ("barbell_back_squat", "barbell_bench_press", "barbell_deadlift", "band_lift", "band_pallof_press",
            "band_woodchop", "ex_2822ec2e")
COURT = "ex_ae9ecdbc"
CUSTOM = "local-exercise-244"


def exposures(days, catalog):
    output = []
    for first in range(0, len(days), 7):
        week = days[first:first + 7]
        muscles, sport, core, qualities, exercise = {}, {}, {}, {}, {}
        visits = [item for _, _, items in week for item in items]
        for item in visits:
            key, sets = item[1], len(item[-1])
            count = exercise.setdefault(key, [0, 0])
            count[0] += 1
            count[1] += sets
            row = catalog[key]
            for into, names in (
                (muscles, [kind for kind, role, *_ in row[3] if role == "PRIMARY"]),
                (sport, [kind for kind, level in row[4] if level == "DIRECT"]),
                (qualities, [kind for kind, level, *_ in row[5] if level == "DIRECT_CAPABILITY"]),
                (core, row[6][1:2] if row[6][:1] == ["DIRECT"] else []),
            ):
                for name in set(names):
                    into[name] = into.get(name, 0) + sets
        scheduled = sum(bool(items) for _, _, items in week)
        output.append({
            "start": week[0][0], "end": week[-1][0], "days": scheduled, "emptyDays": len(week) - scheduled,
            "visits": len(visits), "sets": sum(len(item[-1]) for item in visits),
            "exercises": exercise, "primaryMuscleSets": muscles, "badmintonDirectSets": sport,
            "coreDirectSets": core, "qualityDirectCapabilitySets": qualities,
        })
    return output


def build_fixture(original, name, history, per_week, exercises, sets, sport=False, linked=False, custom=False, varied=False):
    payload = deepcopy(original)
    payload["requestId"] = "offline-density-" + name
    payload["history"] = history
    catalog = payload["catalog"]["rows"]
    if custom:
        catalog.append([CUSTOM, "Exercise 244", True, [["GLUTES", "PRIMARY", 0.0, None]],
                        [], [], [], [True, False, "RECORDED_KG_UNSPECIFIED"]])
    lookups = {row[0]: row for row in catalog}
    require(set(STRENGTH + (COURT,)) <= set(lookups), "synthetic exercise key missing")
    if sport:
        payload["goal"] = "BADMINTON_PERFORMANCE"
    counter = Counter()
    for offset, day in enumerate(payload["future"]["days"]):
        if offset % 7 >= per_week:
            day[1:] = ["NO_SCHEDULE", []]
            continue
        choices = [STRENGTH[(offset + n) % len(STRENGTH)] for n in range(exercises)]
        if linked:
            choices[:2] = [STRENGTH[0], STRENGTH[0]]
        if sport and offset % 3 == 0:
            choices[-1] = COURT
        if custom and offset % 7 == 0:
            choices[-1] = CUSTOM
        items = []
        for position, key in enumerate(choices, 1):
            by_reps, by_seconds, load = lookups[key][-1]
            require(by_reps or by_seconds, "synthetic exercise has no record unit")
            count = 1 if key == COURT else sets + (position % 2 if varied else 0)
            kg = 60.0 + offset * 1.25 + position * 2.5 if varied else 60.0
            has_load = load != "NO_NUMERIC_LOAD_DECLARED" and key != COURT and key != CUSTOM
            recipe = [[i + 1, (5 + (offset + i) % 4 if varied else 5) if by_reps else None,
                       (3600 if key == COURT else 30) if not by_reps else None, kg if has_load else None,
                       None, (120 + 15 * (position % 4)) if varied else 120,
                       "EXPLICIT_LOAD" if has_load else "USER_CALIBRATION_REQUIRED" if key == CUSTOM else "NOT_APPLICABLE", False]
                      for i in range(count)]
            counter["linkedItems"] += int(linked and key == STRENGTH[0])
            counter["items"] += 1
            counter["sets"] += count
            items.append([f"d{offset + 1}-{position}", key, position, "PLANNED", linked and key == STRENGTH[0], recipe])
        day[1:] = ["SCHEDULED", items]
    payload["future"]["weeklyPlanExposure"] = exposures(payload["future"]["days"], lookups)
    return payload, {"days": sum(bool(day[-1]) for day in payload["future"]["days"]),
                     "catalogueRows": len(catalog), **counter}


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--history-dir", type=Path, required=True)
    cli.add_argument("--tokenizer", type=Path, required=True)
    cli.add_argument("--out", type=Path, required=True)
    args = cli.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)
    counter = GemmaTokens(args.tokenizer)
    archived, prompt, schema = originals(None, "final")
    compact, standard, extended = [
        load(args.history_dir / f"dense_multi_domain-{level}.json") for level in ("compact", "standard", "extended")
    ]
    cases = {
        "new_user": (None, 1, 2, 2),
        "strength_3_per_week": (archived["history"], 3, 4, 3),
        "strength_6_per_week": (compact, 6, 4, 3),
        "mixed_badminton_strength": (standard, 5, 4, 3),
        "long_history_extended": (extended, 4, 3, 3),
        "dense_28_day_plan": (standard, 7, 6, 5),
        "same_exercise_linked": (archived["history"], 4, 4, 4),
        "custom_exercise": (compact, 3, 3, 2),
    }
    results = {}
    for label, spec in cases.items():
        original, counts = build_fixture(archived, label, *spec, sport=label.startswith("mixed"),
                                         linked="linked" in label, custom="custom" in label, varied="dense" in label)
        packed = transform_payload(original, version=TIMELINE)
        require(dumps(original, sort_keys=True) == dumps(transform_payload(packed, unpack=True), sort_keys=True),
                "density fixture round trip mismatch")
        packed_prompt = prompt + guide(packed["catalog"])
        before = measure(counter, build(prompt, original, schema), original, prompt, schema)
        after = measure(counter, build(packed_prompt, packed, schema), packed, packed_prompt, schema)
        results[label] = {**counts, "historyLevel": (original["history"] or {}).get("level"),
                          "historyCutoff": (original["history"] or {}).get("cutoff"), "original": before, "packed": after}
        write(args.out / f"{label}-original.json", original)
        write(args.out / f"{label}-packed.json", packed)
    write(args.out / "density-measurements.json", results)


if __name__ == "__main__":
    main()
