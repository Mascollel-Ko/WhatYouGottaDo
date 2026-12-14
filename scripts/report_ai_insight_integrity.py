"""Reuse the Phase 1.1 audit helpers to verify and compare Phase 1.2 projections."""

import argparse
import json
from datetime import date, timedelta
from pathlib import Path

import tiktoken
from jsonschema import Draft202012Validator, FormatChecker

from report_ai_insight_preservation import (
    DECODER, ENCODINGS, LIMITS, SCHEMAS, evidence, longitudinal_sessions, measured,
    metric_definitions, put_tsv, read_tsv, table, validate_projection, weekly_columns,
)

NORMALIZED = ("STRENGTH_PERFORMANCE", "STRENGTH_INTENSITY", "STRENGTH_VOLUME", "STRENGTH_EFFICIENCY")
FOCUS = ("mixed", "large_history", "dense_multi_domain", "focused_strength", "focused_badminton", "today_after",
         "focused_tissue")


def validate_integrity(doc):
    validate_projection(doc)
    periods = doc["periods"]
    cutoff = date.fromisoformat(doc["cutoff"])
    as_of = date.fromisoformat(periods["comparisonEnd"])
    partial = not doc["context"]["currentCutoffDayComplete"]
    assert as_of == cutoff - timedelta(days=int(partial))
    for period in periods["windows"]:
        for start_key, reference in (("current", cutoff), ("previous", cutoff - timedelta(days=period["days"]))):
            observed = dict(zip(periods["columns"], period[start_key], strict=True))
            closed = dict(zip(periods["columns"], period["comparison"].get(start_key, period[start_key]), strict=True))
            assert date.fromisoformat(observed["end"]) == reference
            assert date.fromisoformat(closed["end"]) == reference - timedelta(days=int(partial))
            assert (date.fromisoformat(closed["end"]) - date.fromisoformat(closed["start"])).days + 1 == period["days"]
            assert closed["complete"]
    for exercise in doc["evidence"]["exercises"]:
        roles = {reason: session for session in exercise["sessions"] for reason in session["reasons"]}
        rpe = exercise["comparison"].get("rpeMatch")
        if rpe:
            a = roles["MATCHED_RPE_EARLIER"]
            b = roles["MATCHED_RPE_LATER"]
            assert (a["date"], b["date"]) == (rpe["earlier"], rpe["latest"])
            row_a, row_b = a["sets"][0], b["sets"][0]
            assert row_a[:3] == row_b[:3]
            assert row_a[5] == row_b[5] == rpe["source"]
            assert abs(row_b[4] - row_a[4] - rpe["delta"]) <= 0.02
    if not partial and "plan" in doc:
        plan = doc["plan"]
        assert plan["prescriptionBasis"] == "ORIGINAL_APPLICATION_ONLY"
        assert "currentPlannedSets" not in plan
        assert all("targetKg" not in item and "actual" not in item for item in plan["examples"])


def weekly_audit(doc, phase, fixture, variant):
    axis, values = weekly_columns(doc, False)
    definitions = metric_definitions(doc, False)
    coverage = doc["metricQuality"]["available"]
    cutoff = date.fromisoformat(doc["cutoff"])
    strength_input = doc["context"].get("strengthIndexInputStart")
    for key, series in values.items():
        count, first, last = coverage[key]
        first_date, last_date = date.fromisoformat(first), date.fromisoformat(last)
        first_week = first_date - timedelta(days=first_date.weekday())
        last_week = last_date - timedelta(days=last_date.weekday())
        outside = sum(not (first_week <= week <= last_week) for week in axis)
        left = date.fromisoformat(strength_input) if key in NORMALIZED and strength_input else None
        if key.startswith("ofi"):
            left = cutoff - timedelta(days=195)
        out_of_engine = sum(week + timedelta(days=6) < left for week in axis) if left else None
        valid = sum(value is not None for value in series)
        yield {
            "phase": phase, "fixture": fixture, "variant": variant, "metric": key,
            "weekly_slots":len(axis), "valid_weeks":valid, "null_weeks":len(axis)-valid,
            "outside_observed_span":outside, "outside_bounded_engine":out_of_engine,
            "native_samples":count, "native_first":first, "native_last":last,
            "source":definitions[key]["dataSource"],
        }


def overview(doc, fixture, variant, raw, tokens):
    weeks, columns = weekly_columns(doc, False)
    lifts = evidence(doc, False)
    return {"fixture":fixture, "variant":variant, "bytes":len(raw.encode()), **tokens,
            "week_slots":len(weeks), "valid_week_values":sum(v is not None for col in columns.values() for v in col),
            "exercises":len(lifts), "paired_sessions":sum(longitudinal_sessions(x, False) for x in lifts),
            "sets":sum(len(s["sets"]) for lift in lifts for s in lift["sessions"]),
            "count_objectives":sum(key.startswith("badmintonObjective_") for key in columns),
            "baseline_series":sum(row["n"] > 0 for row in doc["personalBaseline"]["metrics"].values()),
            "compressed_weeks":doc["omissions"].get("olderWeeks"),
            "compressed_observations":doc["omissions"].get("weeklyObservationsRemoved")}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("phase11", type=Path, help="Previous result directory with improved/ and payload-metrics.tsv")
    parser.add_argument("phase12", type=Path, help="New harness output with scoped/ and measurements.tsv")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    encoders = {key:tiktoken.get_encoding(key) for key in ENCODINGS}
    schema = json.loads((SCHEMAS/"ai_insight_v3.schema.json").read_text(encoding="utf-8"))
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    prior = {(x["fixture"],x["variant"]):x for x in read_tsv(args.phase11/"payload-metrics.tsv") if x["phase"]=="1.1"}
    documents, summaries, audits, exercise_rows = {}, [], [], []
    files = sorted(args.phase12.glob("*.json")) + sorted((args.phase12/"scoped").glob("*.json"))
    for path in files:
        raw = path.read_text(encoding="utf-8")
        doc = DECODER.decode(raw)
        try:
            validator.validate(doc)
            validate_integrity(doc)
        except Exception as exc:
            raise ValueError(f"{path.name}: {exc}") from exc
        fixture, _, variant = path.stem.rpartition("-")
        if not fixture:
            fixture, variant = path.stem, "compact"
        assert len(raw.encode()) <= LIMITS[variant], path
        documents[fixture,variant] = doc
        row = overview(doc,fixture,variant,raw,measured(raw,encoders))
        row["phase"] = "1.2"
        summaries.append(row)
        audits.extend(weekly_audit(doc,"1.2",fixture,variant))
        for lift in evidence(doc,False):
            match = lift["comparison"].get("rpeMatch", {})
            exercise_rows.append({"phase":"1.2","fixture":fixture,"variant":variant,
                "exercise":lift.get("approvedName", lift["exercise"]),
                "sessions":len(lift["sessions"]),"paired_sessions":longitudinal_sessions(lift,False),
                "sets":sum(len(s["sets"]) for s in lift["sessions"]),"load_basis":lift["loadBasis"],
                "rpe_delta":match.get("delta"),"rpe_source":match.get("source")})
    assert len({k[0] for k in documents if k[0] not in FOCUS[3:]}) >= 20
    for variant in ("standard", "extended"):
        path = args.phase11/"improved"/f"large_history-{variant}.json"
        baseline_doc = DECODER.decode(path.read_text(encoding="utf-8"))
        audits.extend(weekly_audit(baseline_doc,"1.1","large_history",variant))
    old_inactive = documents["old_inactive","compact"]["periods"]["windows"][0]["comparison"]
    assert old_inactive["quality"] == "NO_RECORD" and old_inactive["completedSets"][0] is None
    for fixture in FOCUS[:3]:
        path = args.phase11/"improved"/f"{fixture}-compact.json"
        raw = path.read_text(encoding="utf-8")
        cached = prior[fixture,"compact"]
        assert len(raw.encode()) == int(cached["bytes"])
        doc = DECODER.decode(raw)
        row = overview(doc,fixture,"compact",raw,{key:int(cached[key]) for key in ENCODINGS})
        row["phase"] = "1.1"
        summaries.append(row)
        audits.extend(weekly_audit(doc,"1.1",fixture,"compact"))
        before = doc
        after = documents[fixture,"compact"]
        for a,b in zip(before["periods"]["windows"],after["periods"]["windows"],strict=True):
            assert a["current"] == b["current"] and a["previous"] == b["previous"], fixture
        axis1, old = weekly_columns(before,False)
        axis2, new = weekly_columns(after,False)
        for metric in ("badmintonMinutes","ofi","squatEstimated1Rm"):
            if metric in old and metric in new:
                prior_map, new_map = dict(zip(axis1,old[metric])),dict(zip(axis2,new[metric]))
                for week in prior_map.keys() & new_map.keys():
                    assert prior_map[week] == new_map[week], (fixture,metric,week)
    args.output.mkdir(parents=True,exist_ok=True)
    put_tsv(args.output/"payload-comparison.tsv",summaries)
    put_tsv(args.output/"weekly-coverage.tsv",audits)
    put_tsv(args.output/"exercise-evidence.tsv",exercise_rows)
    values_for_report = { (x["phase"],x["fixture"],x["variant"]):x for x in summaries }
    before = values_for_report["1.1","mixed","compact"]
    after = values_for_report["1.2","mixed","compact"]
    strong = [x for x in audits if x["fixture"]=="large_history" and x["metric"] in NORMALIZED]
    normalization = read_tsv(args.phase12/"normalization.tsv")[0]
    today = documents["today_after","compact"]
    comparisons = today["periods"]["windows"]
    badminton = documents["focused_badminton","compact"]
    movements = [x for x in exercise_rows if x["fixture"]=="focused_badminton"]
    selected_muscles = [key for key in documents["focused_strength","compact"]["weekly"]["values"]
                        if key.startswith("MUSCLE_")]
    baseline_perf = {(r["fixture"],r["level"]):r for r in read_tsv(args.phase11/"improved/measurements.tsv")}
    perf = {(r["fixture"],r["level"]):r for r in read_tsv(args.phase12/"measurements.tsv")}
    report = [
        "# AI Insight Phase 1.2 결과보고서",
        "Phase 1.1의 합성 기록과 실제 토큰 기준을 재사용했다. v3 변경의 공통 영향을 받는 20종과 범위별 예시를 검증했다.",
        "## 오늘 직후 평가",
        "현재 상황은 오늘까지의 확정 기록을 담는다. 직전 대비 증감은 완료일 비교 열을 사용한다. 두 집계의 종료일은 JSON에 함께 들어 있다.",
        table(["일수","현재 집계 종료","현재 확정 세트","완료 기간","직전 완료 기간","완료/직전 세트","세트 증감률","비교 상태"],
              [(p["days"],p["current"][1],p["current"][4],
                " ~ ".join(p["comparison"]["current"][:2])," ~ ".join(p["comparison"]["previous"][:2]),
                f'{p["comparison"]["current"][4]} / {p["comparison"]["previous"][4]}',
                f'{p["comparison"]["completedSets"][1]:.1f}%' if p["comparison"].get("completedSets", [None,None])[1] is not None else "—",
                p["comparison"]["quality"]) for p in comparisons]),
        "빈 기간은 기록 부재로 표시한다. 0건의 확정 로그는 실제 휴식이나 활동량 0으로 확정하지 않는다. 측정 근거가 있는 실제 0은 별도 비교 상태를 사용한다.",
        "## 병행 및 용량 후보",
        table(["사례","단계","후보","UTF-8 바이트","GPT-OSS","cl100k","주간 슬롯","유효 주간 값","비교 쌍 끝점","세트"],
              [(x["fixture"],x["phase"],x["variant"],x["bytes"],x["o200k_harmony"],x["cl100k_base"],
               x["week_slots"],x["valid_week_values"],x["paired_sessions"],x["sets"])
               for x in summaries if x["fixture"] in FOCUS[:3]]),
        f'병행 16KB는 {before["bytes"]:,} → {after["bytes"]:,}바이트, '
        f'{before["o200k_harmony"]:,} → {after["o200k_harmony"]:,} GPT-OSS 토큰이다. 토큰은 JSON 본문만 로컬에서 셌다.',
        "## 장기 원본과 유효 관측",
        table(["단계","후보","지표","슬롯","유효 주","빈 주","관측 범위 밖","엔진 범위 밖","원천 표본"],
              [(x["phase"],x["variant"],x["metric"],x["weekly_slots"],x["valid_weeks"],x["null_weeks"],x["outside_observed_span"],
                x["outside_bounded_engine"],x["native_samples"]) for x in strong]),
        f'같은 합성 기록과 정본 계산기에 입력 범위만 바꾸면 {normalization["weekStart"]} 주의 지수가 '
        f'{float(normalization["dashboardIndex"]):.2f}에서 {float(normalization["longIndex"]):.2f}로 달라졌다.',
        "근력 네 지표는 정본 계산기에 최근 최대 65주를 넣고 같은 시계열을 12·16·53주로 잘라 쓴다. "
        "정규화에 이전 주와 입력 분포가 쓰이므로 같은 날짜의 대시보드 값과 달라질 수 있다. 서로 이어 붙이지 않는다. "
        "작업세트가 없는 주의 기본 점수는 보내지 않는다. 기준이 부족한 효율 지수의 중립값은 정본 동작이다.",
        "근육·코어 자극은 전체 날짜 기반 정본에서 얻고 posterior는 종료일까지의 같은 모델·곡선 구간을 이용한다. "
        "배드민턴 시간·가중부하·목적 자극과 스매시는 일자 기반 정본에서 확보한다. OFI는 최대 196일이고, "
        "계획 링크는 현재 연결을 반영한다. 주간 전부가 비어도 수치를 채우지 않는다. "
        "관측 범위 밖과 엔진의 고정 기간 밖은 측정표에서 분리했고, 축소 단계의 제거 값은 payload 비교표에 기록했다.",
        "## 평가 목적별 확인",
        f'근력 사례의 상세 근육 시계열은 {", ".join(selected_muscles)}다. 부위 이름을 고정하지 않고 관측량과 감소·기록 중단 근거를 사용한다. '
        "다른 근육·직접 및 보조 역할은 요약 행에 남긴다. 이 값은 실측 근육량이 아니다.",
        f'배드민턴 사례에서 목적 열 {sum(k.startswith("badmintonObjective_") for k in badminton["weekly"]["values"])}개를 확인했다. '
        "직접 스매시 측정과 일반 연습·레슨, 정본 보조운동을 보호한다. 목적 자극으로 경기력을 단정하지 않는다.",
        table(["운동","보존 세션","비교 가능한 실제 세션","같은 중량·반복 RPE 차이","출처"],
              [(x["exercise"],x["sessions"],x["paired_sessions"],x["rpe_delta"],x["rpe_source"]) for x in movements]),
        "전체 첫 세트 RPE는 운동 구성에 따라 움직인다. 동일 운동·중량·반복의 비교는 보존된 실제 두 세트로 검증했다. "
        "세션 RPE 대체값은 출처를 표시한다. 휴식·운동 목적까지 같은 조건으로 가정하지 않는다.",
        "피로도 범위는 7일 일별 상태와 OFI 하위 축을 보호한다. 연결조직 범위는 유효 조직의 현재 요약과 주요 조직의 상세 이력을 제공한다. "
        "조직의 날짜별 과거 상대 상태, 삭제 전 계획, 과거 시점의 변경된 계획은 복원하지 않는다. "
        "현재 연결에서 확인된 공식 적용 시점과 원본 처방만 활용할 수 있으며, 과거 원본 예시를 현재의 세트 위치와 매칭하지 않는다.",
        "## Phase 2 비교 준비",
        "합성 자료로 범위·토큰·실측 근거를 평가할 준비가 됐다. 정보가 밀집한 경우 16KB에서 8주 보호 단계가 발동할 수 있으므로 "
        "24KB 후보와 함께 평가한다. 실기기 성능, 조직의 과거 상태, 편집 전 계획 이력은 여전히 확인 범위를 제한한다.",
        "## 실행시간과 메모리",
        table(["사례","운동 행","기존 캡처 ms","개선 캡처 ms","기존 직렬화 ms","개선 직렬화 ms","프로세스 힙 차이 bytes"],
              [(f,perf[f,"COMPACT"]["entries"],baseline_perf[f,"COMPACT"]["captureMs"],perf[f,"COMPACT"]["captureMs"],
                baseline_perf[f,"COMPACT"]["renderMs"],perf[f,"COMPACT"]["renderMs"],perf[f,"COMPACT"]["processHeapDeltaBytes"])
               for f in ("mixed","large_history")]),
        "단일 JVM 캡처 측정이며 힙 차이는 GC의 영향을 받는다. 최대 힙, 실기기 체감 속도와 AI 평가 결과는 별도로 검증해야 한다.",
        "[바이트·토큰 비교표](payload-comparison.tsv) · [지표별 원본 및 공백](weekly-coverage.tsv) · [대표 운동·RPE](exercise-evidence.tsv)",
    ]
    (args.output/"AI Insight Phase 1.2 결과보고서.md").write_text("\n\n".join(report)+"\n",encoding="utf-8")
    print(f"Validated and tokenized {len(documents)} v3 documents. Reused exact Phase 1.1 measurements.")


if __name__ == "__main__":
    main()
