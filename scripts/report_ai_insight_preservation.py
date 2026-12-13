"""Measure and compare AI Insight payloads from the synthetic repository harness."""

import argparse
import csv
import json
import re
from collections import Counter, defaultdict
from datetime import date, timedelta
from importlib.metadata import version
from pathlib import Path

import tiktoken
from jsonschema import Draft202012Validator, FormatChecker


SCHEMAS = Path(__file__).resolve().parents[1] / "docs/protocols/insight"
ENCODINGS = ("o200k_harmony", "cl100k_base")
VARIANTS = ("compact", "compact_24kb", "compact_32kb", "standard", "extended")
LIMITS = dict(zip(VARIANTS, (16_000, 24_000, 32_000, 48_000, 160_000), strict=True))
CROSS_DOMAIN_PAIRS = (
    ("badmintonMinutes", "squatEstimated1Rm"),
    ("badmintonMinutes", "strengthFirstSetRpe"),
    ("badmintonMinutes", "ofi"),
    ("strengthDays", "squatEstimated1Rm"),
    ("ofi", "squatEstimated1Rm"),
    ("linkedPlannedSets", "linkedConfirmedSets"),
)
KEYS = re.compile(r'"(?:[^"\\]|\\.)*"\s*:')
STRUCTURE = re.compile(r'"(?:[^"\\]|\\.)*"|[{}\[\],:]')
NULL = re.compile(r'"(?:[^"\\]|\\.)*"|\bnull\b')
CLAIMS = {
    "sport_up": "최근 28일 배드민턴 시간 증가",
    "days_equal": "동일 28일 운동일수 유지",
    "direct_distinct": "스쿼트 실측 1RM과 posterior 값이 다름",
    "squat_week_change": "스쿼트 추정치가 달라진 주를 식별",
    "sport_rpe_aligned": "배드민턴 시간과 근력 첫 세트 RPE의 동시 변화 주를 식별",
    "missing_week": "기록이 비는 주의 위치를 식별",
    "same_load_reps_up": "동일 중량의 실제 반복수 증가",
    "moved_plan_basis": "이동된 날짜의 연결 확정 세트를 주간 관측에서 확인",
}


def strict_constant(text):
    raise ValueError(f"Invalid JSON constant {text}")


DECODER = json.JSONDecoder(parse_constant=strict_constant)


def raw_members(text):
    """Yield exact top-level member text excluding only separating commas and braces."""
    cursor = 1
    while text[cursor:].lstrip()[0] != "}":
        cursor += len(text[cursor:]) - len(text[cursor:].lstrip())
        name, separator = DECODER.raw_decode(text, cursor)
        if text[separator] != ":":
            raise ValueError("Expected minified harness output")
        _, end = DECODER.raw_decode(text, separator + 1)
        yield name, text[cursor:end]
        cursor = end + (text[end] == ",")


def put_tsv(path, rows):
    if not rows:
        return
    with path.open("w", encoding="utf-8", newline="") as output:
        writer = csv.DictWriter(output, list(rows[0]), delimiter="\t")
        writer.writeheader()
        writer.writerows(rows)


def read_tsv(path):
    with path.open(encoding="utf-8", newline="") as file:
        return list(csv.DictReader(file, delimiter="\t"))


def measured(text, encoders):
    return {key: len(enc.encode_ordinary(text)) for key, enc in encoders.items()}


def weekly_columns(document, old):
    weeks = document["weekly"]
    if old:
        days = [date.fromisoformat(row["start"]) for row in weeks["rows"]]
        return days, {key: [row["values"][i] for row in weeks["rows"]]
                      for i, key in enumerate(weeks["columns"])}
    days = [date.fromisoformat(weeks["start"]) + timedelta(days=i * 7) for i in range(weeks["count"])]
    return days, weeks["values"]


def metric_definitions(document, old):
    dictionary = document["metricDictionary"]
    if old:
        return dictionary
    groups=[{key:value for key,value in zip(dictionary["groupColumns"],group,strict=True) if value is not None}
            for group in dictionary["groups"]]
    return {key:groups[entry["uses"]] | entry for key,entry in dictionary["metrics"].items()}


def validate_projection(document):
    definition = metric_definitions(document, False)
    if set(definition) != set(document["metricQuality"]["available"]):
        raise ValueError("Every included descriptor must have dated evidence coverage")
    for name, desc in definition.items():
        if not all(desc.get(field) for field in ("definition", "unit", "limitations", "evidenceType")):
            raise ValueError(f"Missing interpretation fields for {name}")
    for axis_name, step in (("weekly", 7), ("daily", 1)):
        if axis_name not in document:
            continue
        axis = document[axis_name]
        if bool(axis["count"]) != ("start" in axis) or axis["stepDays"] != step:
            raise ValueError(f"Missing or spurious date on {axis_name} axis")
        if axis["count"]:
            start = date.fromisoformat(axis["start"])
            cutoff = date.fromisoformat(document["cutoff"])
            gap = (cutoff - start).days
            if gap // step + 1 != axis["count"] or (step == 7 and start.weekday() != 0):
                raise ValueError("Date axis must cover the slots up to cutoff")
            if axis["lastComplete"] != (gap % step == step - 1 and document["context"]["currentCutoffDayComplete"]):
                raise ValueError("Partial period marker disagrees with cutoff")
        for key, vals in axis["values"].items():
            if key not in definition or len(vals) != axis["count"] or all(v is None for v in vals):
                raise ValueError(f"Invalid aligned values for {key}")
    for lift in document["evidence"]["exercises"]:
        for session in lift["sessions"]:
            if len(session["sets"]) > session["setCount"]:
                raise ValueError("A representative set must be recorded, never padded")
        if lift["comparison"]["quality"] == "AVAILABLE" and not comparable_dates(lift):
            raise ValueError("A claimed matched comparison must contain both real sets")


def comparable_dates(lift):
    comparison = lift["comparison"]
    selected = {reason: item for item in lift["sessions"] for reason in item["reasons"]}
    earlier, later = selected.get("MATCHED_LOAD_EARLIER"), selected.get("MATCHED_LOAD_LATER")
    if not earlier or not later:
        return False
    a, b = earlier["sets"][0], later["sets"][0]
    return (earlier["date"] == comparison["earlier"] and later["date"] == comparison["latest"]
            and earlier["date"] < later["date"] and a[1] is not None and a[1:3] == b[1:3]
            and b[0] - a[0] == comparison["repsDelta"])


def evidence(document, old):
    data = document["evidence"]
    if not old:
        return data["exercises"]
    by_exercise = defaultdict(list)
    for session in data["sessions"]:
        by_exercise[session["exercise"]].append(session)
    return [lift | {"sessions": by_exercise[lift["exercise"]], "comparison":lift["comparableChange"]}
            for lift in data["exercises"]]


def longitudinal_sessions(lift, old):
    """Count retained endpoints of a recorded matched-load pair."""
    if not old:
        return 2 if comparable_dates(lift) else 0
    seen = {x["date"]: x["sets"][0] for x in lift["sessions"] if x["sets"]}
    comparison = lift["comparison"]
    a, b = seen.get(comparison.get("earlier")), seen.get(comparison.get("latest"))
    return 2 if (comparison["quality"] == "AVAILABLE" and a and b and a.get("recordedKg") is not None
                 and a.get("recordedKg") == b.get("recordedKg") and a.get("secondaryKg") == b.get("secondaryKg")
                 and b.get("reps", 0) - a.get("reps", 0) == comparison.get("repsDelta")) else 0


def overlap(values, left, right):
    return sum(a is not None and b is not None for a, b in zip(values.get(left, ()), values.get(right, ())))


def changes(values):
    return [i for i, (before, after) in enumerate(zip(values, values[1:]), start=1)
            if before is not None and after is not None and before != after]


def claim_checks(fixture, document, columns, lifts, old):
    checks = {}
    if fixture == "mixed":
        current, previous = [period_windows(document)[1][key] for key in ("current", "previous")]
        target = next((item for item in document.get("strengthEstimates", {}).get("targets", [])
                       if item["target"] == "strength.back_squat"), {})
        weeks = columns.get("squatEstimated1Rm", ())
        checks.update(sport_up=(current.get("badmintonMinutes"), previous.get("badmintonMinutes")) == (600, 440),
                      days_equal=current["workoutDays"] == previous["workoutDays"] == 16,
                      direct_distinct=target.get("directMeasuredMaxKg") == 145 and target.get("medianKg") == 145.35,
                      squat_week_change=any(i >= 1 and weeks[i] == 141.98 and weeks[i-1] == 140.82
                                            for i in changes(weeks)))
    if fixture == "dense_multi_domain":
        checks["sport_rpe_aligned"] = bool(set(changes(columns.get("badmintonMinutes", ()))) &
                                           set(changes(columns.get("strengthFirstSetRpe", ()))))
    if fixture in ("long_break", "irregular_missing", "old_inactive"):
        workouts = columns.get("workoutDays", ())
        checks["missing_week"] = bool(workouts and any(value is None for value in workouts))
    if fixture == "matched_progress":
        checks["same_load_reps_up"] = any(lift["comparison"].get("repsDelta") == 2 and
                                         longitudinal_sessions(lift, old) == 2 for lift in lifts)
    if fixture == "moved_plan":
        plan = document.get("plan", {})
        weekly = columns.get("linkedConfirmedSets", ())
        checks["moved_plan_basis"] = (plan.get("linkedConfirmedSets") == 1 and
                                     "Current linked entry dates" in plan.get("basis", "") and
                                     bool(weekly) and weekly[-1] == 1)
    return checks


def read_one(path, fixture, variant, phase, encoders, validator):
    raw = path.read_text(encoding="utf-8")
    document = DECODER.decode(raw)
    validator.validate(document)
    old = phase == "1.0"
    if not old:
        validate_projection(document)
    size = len(raw.encode())
    if size > LIMITS[variant]:
        raise ValueError(f"{path.name} is over limit")
    tokens = measured(raw, encoders)
    headers = {"phase":phase,"fixture":fixture,"variant":variant}
    sections = []
    for key, snippet in raw_members(raw):
        n = len(snippet.encode())
        sections.append(headers | {"area":key,"bytes":n,"byte_share_percent":round(n * 100 / size, 2)}
                        | measured(snippet, encoders))
    week_dates, columns = weekly_columns(document, old)
    defs = metric_definitions(document, old)
    lifts = evidence(document, old)
    metric_rows = [
        headers | {"metric":name,"valid_weekly_observations":sum(value is not None for value in cols),
                   "empty_slots":sum(value is None for value in cols),
                   "evidence":defs[name]["evidenceType"],"definition":defs[name]["definition"],
                   "limitations":defs[name]["limitations"]}
        for name, cols in columns.items()
    ]
    exercise_rows = [
        headers | {"exercise":lift.get("approvedName", lift["exercise"]),"recorded_load_basis":lift["loadBasis"],
                   "sessions":len(lift["sessions"]),"paired_sessions":longitudinal_sessions(lift, old),
                   "set_rows":sum(len(s["sets"]) for s in lift["sessions"]),
                   "set_rows_left_out":sum(s["setCount"]-len(s["sets"]) for s in lift["sessions"]),
                   "comparison_quality":lift["comparison"]["quality"]}
        for lift in lifts
    ]
    stage = ("STEP_" + str(max((int(m.group(1)) for line in document["omissions"]
             if (m := re.search(r"step (\d+)", line))), default=0))) if old else document["omissions"]["detail"]
    keys = KEYS.findall(raw)
    repeated_key_bytes = sum((n - 1) * len(key.encode()) for key, n in Counter(keys).items())
    nulls = sum(match.group() == "null" for match in NULL.finditer(raw))
    structure_bytes = sum(len(match.group()) for match in STRUCTURE.finditer(raw) if match.group()[0] != '"')
    observation_count = sum(r["valid_weekly_observations"] for r in metric_rows)
    coverage = document["metricQuality"] if old else document["metricQuality"]["available"]
    empty_definitions = [
        key for key in defs if (key not in coverage or old and coverage[key]["observations"] == 0)
    ]
    row = headers | {"bytes":size,"legacy_estimate":(size+3)//4} | tokens | {
        "harmony_minus_estimate":tokens["o200k_harmony"]-(size+3)//4,
        "sum_of_section_harmony_tokens":sum(section["o200k_harmony"] for section in sections),
        "weeks":len(week_dates),"strength_estimate_series":sum(name.endswith("Estimated1Rm") and any(v is not None for v in col)
            for name, col in columns.items()),"exercise_count":len(lifts),
        "paired_sessions":sum(r["paired_sessions"] for r in exercise_rows),
        "set_rows":sum(r["set_rows"] for r in exercise_rows),
        "observed_cells":observation_count,"observations_per_1000_harmony_tokens":round(observation_count * 1000 / tokens["o200k_harmony"], 2),
        "comparable_windows":sum(p["comparison"]["quality"] == "AVAILABLE" for p in period_windows(document)),
        "populated_baselines":sum(s["n"] > 0 for s in document["personalBaseline"]["metrics"].values()),
        "definitions":len(defs),"quality_entries":len(coverage),"null_slots":nulls,"repeated_key_bytes":repeated_key_bytes,
        "unobserved_definitions":len(empty_definitions),
        "normalized_unobserved_definition_value_bytes":sum(
            len(json.dumps(defs[key],ensure_ascii=False,separators=(",",":")).encode()) for key in empty_definitions),
        "structure_bytes":structure_bytes,"stage":stage,"omissions":json.dumps(document["omissions"],ensure_ascii=False)
    }
    alignment = [headers | {"left":a,"right":b,"paired_weeks":overlap(columns, a, b)} for a,b in CROSS_DOMAIN_PAIRS]
    claims = [headers | {"claim":claim,"description":CLAIMS[claim],"recoverable":int(ok)}
              for claim,ok in claim_checks(fixture,document,columns,lifts,old).items()]
    return document, week_dates, columns, row, sections, metric_rows, exercise_rows, alignment, claims


def validate_same_source(before, after):
    doc_a, dates_a, series_a = before[:3]
    doc_b, dates_b, series_b = after[:3]
    assert doc_a["cutoff"] == doc_b["cutoff"]
    for key in ("firstWorkoutDate", "lastWorkoutDate", "declaredPrimaryGoal"):
        assert doc_a["context"].get(key) == doc_b["context"].get(key)
    assert period_windows(doc_a) == period_windows(doc_b)
    for key in series_a.keys() & series_b.keys():
        a, b = dict(zip(dates_a,series_a[key])), dict(zip(dates_b,series_b[key]))
        assert all(a[day] == b[day] for day in a.keys() & b.keys()), key


def table(headers, rows):
    def line(items):
        return "| " + " | ".join(str(x).replace("|", "\\|") for x in items) + " |"
    return "\n".join([line(headers),line(["---"] * len(headers)),*(line(row) for row in rows)])
def render(results, records, selected_before, selected_after, baseline_perf, final_perf):
    def record(phase, fixture, variant):
        return results[phase, fixture, variant][3]

    def facts(phase, fixture, variant):
        tests = results[phase, fixture, variant][8]
        return f'{sum(test["recoverable"] for test in tests)}/{len(tests)}'

    m0 = ("1.0", "mixed", "compact")
    m1 = ("1.1", "mixed", "compact")
    ms = ("1.1", "mixed", "standard")
    old, new, standard = (record(*key) for key in (m0,m1,ms))
    def sections(phase, fixture, variant):
        return {row["area"]:row for row in results[phase,fixture,variant][4]}

    def stage_count(phase, variant):
        return ", ".join(f"{stage} {n}건" for stage,n in sorted(
            Counter(r["stage"] for r in records if r["phase"]==phase and r["variant"]==variant).items()))
    rows = [("실제 UTF-8 바이트","bytes"),("GPT-OSS 실제 payload 토큰","o200k_harmony"),
            ("cl100k_base 대조 토큰","cl100k_base"),("정렬 주간 슬롯","weeks"),
            ("추정 근력 주간 시계열","strength_estimate_series"),("대표 운동 종류","exercise_count"),
            ("비교 가능한 실제 세션","paired_sessions"),("보존 세트","set_rows"),
            ("유효 주간 관측값","observed_cells"),("이전 기간과 비교 가능한 기간","comparable_windows"),
            ("유효 개인 기준 지표","populated_baselines")]
    text = [
        "# WhatYouGottaDo AI Insight Phase 1.1 결과보고서",
        "기존과 같은 합성 사용자 16종의 운동 기록으로 비교했고, 압축 검증용 합성 사례 4종을 추가했다. "
        "개인 운동 파일과 외부 AI 추론은 사용하지 않았다.",
        "## 16KB 병행 운동 사례",
        table(["비교 항목","Phase 1 Compact","Phase 1.1 Compact A","Phase 1.1 Standard"],
              [(label,*(r[key] for r in (old,new,standard))) for label,key in rows] +
              [("평가 근거 복원",facts(*m0),facts(*m1),facts(*ms))]),
        "[Phase 1 Compact](baseline/mixed-compact.json) · [Phase 1.1 Compact A](improved/mixed-compact.json) · "
        "[Compact B](improved/mixed-compact_24kb.json) · [Compact C](improved/mixed-compact_32kb.json) · "
        "[Standard](improved/mixed-standard.json) · [Extended](improved/mixed-extended.json)",
        "## 기존 데이터의 용량 비용",
        "바이트는 원본 JSON의 최상위 키와 값에 해당한다. 쉼표와 바깥 중괄호는 개별 영역에서 제외했다. "
        "영역을 하나씩 토큰화한 값의 합계는 경계에서 BPE 병합이 달라지므로 전체 토큰 수와 별도로 제시한다.",
    ]
    for fixture in ("mixed","large_history"):
        original = sections("1.0",fixture,"compact")
        upgraded = sections("1.1",fixture,"compact")
        text.extend([f"### {fixture}",
            table(["영역","기존 bytes","기존 비중 %","개선 bytes","기존 영역 토큰","개선 영역 토큰"],
                  [(key,original.get(key,{}).get("bytes",0),original.get(key,{}).get("byte_share_percent",0),
                    upgraded.get(key,{}).get("bytes",0),original.get(key,{}).get("o200k_harmony",0),
                    upgraded.get(key,{}).get("o200k_harmony",0))
                   for key in sorted(original.keys()|upgraded.keys(),
                                     key=lambda key:-original.get(key,{}).get("bytes",0))])])
    text.extend([
        f"기존 Compact 단계 분포는 {stage_count('1.0','compact')}이다. 단계 1은 일별 행·상세 추정 시계열을 줄이고 "
        "Compact의 주간 행을 4개로 제한한다. 단계 2는 핵심 사전만 남기고 원래 주간 상한을 다시 적용한다. "
        "단계 3은 대표 세션과 계획 예시를 줄이고, 단계 4는 주간 4행과 조직 3항목으로 제한한다. "
        "단계 5는 운동 2개와 기본 개인 기준만 남긴다. 단계 6은 추정 1RM 주간 열을 빼고 2주·1세션·조직 1항목만 남긴다.",
        f'기존 16개 Compact는 전체 이용 가능 관측이 없는 지표 정의를 총 '
        f'{sum(r["unobserved_definitions"] for r in records if r["phase"]=="1.0" and r["variant"]=="compact")}개 넣었다. '
        "개선본은 관측 근거가 있는 지표만 사전에 포함하고, 영역 상태와 이용 불가 추정은 별도 요약한다. "
        "주간 유효 관측은 직접 관측과 모델 출력을 모두 센다. 구분은 지표별 근거 유형 표에 있다.",
        f'병행 사례의 기존 Compact에는 반복 키 바이트 {old["repeated_key_bytes"]}, 구조 기호 바이트 {old["structure_bytes"]}, '
        f'null {old["null_slots"]}개가 있었다. 개선본은 각각 {new["repeated_key_bytes"]}, {new["structure_bytes"]}, '
        f'{new["null_slots"]}개다. null 개수가 늘어나는 경우에는 더 긴 날짜축에서 결측을 보존한 것이다.',
        "토큰은 tiktoken " + version("tiktoken") + "에서 합성 JSON 전체를 오프라인 인코딩해 셌다. "
        "GPT-OSS 20B·120B의 공개 인코딩 `o200k_harmony`와 대조용 `cl100k_base`를 사용했다. "
        "시스템 프롬프트, 메시지 포맷, 추론과 출력은 이 측정 범위 밖이다. "
        "[GPT-OSS Harmony 포맷](https://github.com/openai/harmony/blob/main/docs/format.md)",
        "## 후보별 실제 데이터 보존",
        table(["경우","후보","바이트","GPT-OSS 토큰","주간 슬롯","세션 쌍의 끝점 수","유효 관측","1,000토큰당 관측","축소 단계"],
              [(fixture,variant,r["bytes"],r["o200k_harmony"],r["weeks"],r["paired_sessions"],
                r["observed_cells"],r["observations_per_1000_harmony_tokens"],r["stage"])
               for fixture in ("mixed","large_history","dense_multi_domain") for variant in VARIANTS
               for r in (record("1.1",fixture,variant),)]),
        f'병행 Compact A의 GPT-OSS 토큰은 {new["o200k_harmony"]:,}개이며, 초기 4,000 목표보다 '
        f'{max(0,new["o200k_harmony"]-4000):,}개 많다. 주간 {new["weeks"]}개 슬롯의 유효 관측 '
        f'{new["observed_cells"]}개와 실제 세트 {new["set_rows"]}개를 보존했다.',
        "24KB·32KB는 같은 Compact 정책에 바이트 상한만 적용한 검증 후보이다. "
        "절감 방식은 공통 설명 공유, 희소한 관측 열, 날짜축 및 데이터 품질 구조 압축과 운동별 세트 배열이다. "
        "확정 기록의 중량과 RPE는 기존 두 자리 정밀도를 유지했다. 기본 16KB에서 12주를 시도하고, "
        "8주 보호선까지도 필수 데이터가 맞지 않으면 상위 상세 수준 또는 범위 조정 상태를 반환한다.",
        "## 병행 사례의 운동별 증거",
        table(["후보","운동","중량 기준","보존 세션","비교 끝점","실제 세트","생략 세트","비교 상태"],
              [(v,r["exercise"],r["recorded_load_basis"],r["sessions"],r["paired_sessions"],r["set_rows"],
                r["set_rows_left_out"],r["comparison_quality"]) for phase,v in
               (("1.0","compact"),("1.1","compact"),("1.1","standard"))
               for r in results[phase,"mixed",v][6]]),
        "비교 끝점은 동일 운동·동일 기록 중량 기준의 두 날짜에 대해 실제 세트가 둘 다 남은 경우다. "
        "최신 세션이 비교쌍 밖이면 최신과 비교쌍을 함께 남긴다. "
        "불명확한 중량과 체중 운동은 기록을 표시해도 동일 외부 부하 비교로 집계하지 않았다.",
        "## JSON만으로 확인한 근거",
        table(["합성 사례","사실","Phase 1 Compact","Phase 1.1 Compact A","Phase 1.1 Standard"],
              [(fixture,CLAIMS[claim],*[
                  next(("확인" if r["recoverable"] else "근거 부족" for r in results[phase,fixture,variant][8]
                        if r["claim"]==claim),"—") if (phase,fixture,variant) in results else "—"
                  for phase,variant in (("1.0","compact"),("1.1","compact"),("1.1","standard"))])
               for fixture in selected_after for claim in dict.fromkeys(
                   r["claim"] for r in results["1.1",fixture,"compact"][8])]),
        table(["병행 사례의 같은 주 관측","Phase 1 Compact","Phase 1.1 Compact A","Phase 1.1 Standard"],
              [(a+" + "+b,*[next(row["paired_weeks"] for row in results[key][7]
                if row["left"]==a and row["right"]==b) for key in (m0,m1,ms)]) for a,b in CROSS_DOMAIN_PAIRS]),
        "동일 기간의 증거가 늘어난 결과이며 인과관계나 AI 평가 품질 개선의 측정값은 아니다.",
        "## 전체 합성 사용자",
        table(["사례","기존 Compact 바이트 / 토큰","개선 Compact 바이트 / 토큰","주간 슬롯 전 → 후","비교 세션 전 → 후"],
              [(fixture, f'{a["bytes"]} / {a["o200k_harmony"]}' if a else "—",
                f'{b["bytes"]} / {b["o200k_harmony"]}',f'{a["weeks"] if a else "—"} → {b["weeks"]}',
                f'{a["paired_sessions"] if a else "—"} → {b["paired_sessions"]}')
               for fixture in selected_after for a,b in (
                 (record("1.0",fixture,"compact") if fixture in selected_before else None,
                  record("1.1",fixture,"compact")),)]),
        "## 성능",
        "아래 결과는 같은 Windows 호스트에서 저장소 캡처와 Compact 직렬화를 한 번씩 측정한 값이다. "
        "힙 차이에는 GC와 테스트 오버헤드가 포함된다.",
        table(["사례","운동 행","기존 캡처 ms","개선 캡처 ms","기존 직렬화 ms","개선 직렬화 ms","개선 힙 차이 바이트"],
              [(fixture,b["entries"],a["captureMs"],b["captureMs"],a["renderMs"],b["renderMs"],b["processHeapDeltaBytes"])
               for fixture in ("mixed","large_history") for a,b in
               [(baseline_perf[fixture,"COMPACT"],final_perf[fixture,"COMPACT"])]]),
        "## 개인정보·호환성·다음 단계",
        "v1 파일을 보존했고 v2는 새로운 스키마로 검증했다. 로컬 원본 지문과 직렬화된 평가 바이트의 지문을 따로 관리한다. "
        "이름·이메일·내부 식별자·메모·원시 건강정보·로컬 체크인은 전송 후보에 포함하지 않았다. "
        "비기록과 휴식은 구별할 수 없으며 조직의 날짜별 상대 추세와 삭제 전 계획은 제공하지 않는다. "
        "좁은 범위에서도 주간 근력·스포츠 문맥은 남기며, 해당 영역의 상세 정보만 고른다.",
        "Phase 2의 기본 비교 후보는 16KB Compact A다. 고밀도 사례에서는 B의 추가 지표와 "
        "대표 세트가 실제 평가에 기여하는지 비교한다. 이번 사례들에서 C는 B보다 정보를 더 보존하지 않았다. "
        "Standard는 상세 비교용 대조군이다. 모델별 입출력 예산, 동의와 프롬프트의 실제 영향은 별도 검증 범위다.",
        "[토큰 계측표](payload-metrics.tsv) · [영역별 크기와 토큰](payload-sections.tsv) · "
        "[핵심 지표별 관측·해석 계약](weekly-observations.tsv) · [운동별 세션](exercise-evidence.tsv) · "
        "[동일 주 관측](aligned-evidence.tsv) · [근거 복원 결과](recoverable-facts.tsv) · "
        "[Extended에만 남은 지표](omitted-series.tsv)",
    ])
    return "\n\n".join(text) + "\n"


def period_windows(document):
    periods = document["periods"]
    if isinstance(periods, list):
        return periods
    normalized = []
    for period in periods["windows"]:
        copy = dict(period)
        for key in ("current", "previous"):
            row = {k:v for k,v in zip(periods["columns"],period[key],strict=True) if v is not None}
            row["unrecordedOrRestDays"] = row["observableDays"] - row["workoutDays"]
            row["outsideObservedHistoryDays"] = period["days"] - row["observableDays"]
            row["quality"] = "AVAILABLE" if row["workoutDays"] else "NO_RECORD"
            copy[key] = row
        copy["comparison"] = {
            key: {col: val for col,val in zip(periods["deltaColumns"],value,strict=True) if val is not None}
            if isinstance(value,list) else value for key,value in period["comparison"].items()
        }
        normalized.append(copy)
    return normalized


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("baseline", type=Path)
    parser.add_argument("improved", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    encoders = {key:tiktoken.get_encoding(key) for key in ENCODINGS}
    results = {}
    for phase, folder, schema, variants in [
        ("1.0",args.baseline,"v1",("compact","standard","extended")),
        ("1.1",args.improved,"v2",VARIANTS),
    ]:
        definition = json.loads((SCHEMAS/f"ai_insight_{schema}.schema.json").read_text(encoding="utf-8"))
        Draft202012Validator.check_schema(definition)
        validator = Draft202012Validator(definition, format_checker=FormatChecker())
        fixtures = sorted(file.name.removesuffix("-compact.json") for file in folder.glob("*-compact.json"))
        for fixture in fixtures:
            for variant in variants:
                path = folder / f"{fixture}-{variant}.json"
                try:
                    results[phase,fixture,variant] = read_one(path,fixture,variant,phase,encoders,validator)
                except (KeyError,ValueError,IndexError) as exc:
                    raise ValueError(f"{path}: {exc}") from exc
    selected_before = sorted({k[1] for k in results if k[0]=="1.0"})
    selected_after = sorted({k[1] for k in results if k[0]=="1.1"})
    if len(selected_before)!=16 or len(selected_after)!=20 or not set(selected_before) <= set(selected_after):
        raise ValueError("Expected all 16 baseline fixtures and 4 stress fixtures")
    for fixture in selected_before:
        validate_same_source(results["1.0",fixture,"standard"], results["1.1",fixture,"standard"])
    for fixture in ("mixed","dense_multi_domain","large_history"):
        assert results["1.1",fixture,"compact"][3]["weeks"] >= 8
    for key,result in results.items():
        if key[0] == "1.1" and not all(row["recoverable"] for row in result[8]):
            raise ValueError(f"{key} cannot recover a required fixture fact")
    args.output.mkdir(parents=True,exist_ok=True)
    omitted = []
    for phase,fixture,variant in results:
        extended = results[phase,fixture,"extended"][0]
        available = metric_definitions(extended,phase=="1.0")
        projected = metric_definitions(results[phase,fixture,variant][0],phase=="1.0")
        omitted.extend({"phase":phase,"fixture":fixture,"variant":variant,"metric_in_extended_only":key}
                       for key in sorted(available.keys()-projected.keys()))
    put_tsv(args.output/"omitted-series.tsv",omitted)
    bundle = list(results.values())
    records=[x[3] for x in bundle]
    put_tsv(args.output/"payload-metrics.tsv",records)
    for idx,name in enumerate(("payload-sections","weekly-observations","exercise-evidence",
                               "aligned-evidence","recoverable-facts"),start=4):
        put_tsv(args.output/f"{name}.tsv",[row for result in bundle for row in result[idx]])
    def timings(path):
        return {(row["fixture"],row["level"]):row for row in read_tsv(path/"measurements.tsv")}
    report=render(results,records,selected_before,selected_after,timings(args.baseline),timings(args.improved))
    (args.output/"AI Insight Phase 1.1 결과보고서.md").write_text(report,encoding="utf-8")
    print(f"Validated {len(results)} payloads, 16 same-source comparisons, tiktoken {version('tiktoken')}")


if __name__=="__main__":
    main()
