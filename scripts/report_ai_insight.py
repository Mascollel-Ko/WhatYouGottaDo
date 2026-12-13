"""Validate and render the synthetic Phase 1 repository output."""

import argparse
import csv
import json
from pathlib import Path
from datetime import date

from jsonschema import Draft202012Validator, FormatChecker


ROOT = Path(__file__).resolve().parents[1]
SCHEMA = ROOT / "docs/protocols/insight/ai_insight_v1.schema.json"
FIXTURES = {
    "empty": "신규·기록 없음",
    "sparse": "기록 매우 적음",
    "strength": "근력만",
    "badminton": "배드민턴만",
    "mixed": "근력·배드민턴 병행",
    "long_progress": "규칙적 훈련과 중량 증가",
    "recent_spike": "최근 운동량 급증",
    "irregular_missing": "불규칙·결측",
    "long_break": "장기 휴식 구간",
    "declining": "기록 중량 감소",
    "manual_plan": "수동 프로그램 수정",
    "moved_plan": "기록 날짜 이동",
    "unconfirmed": "미확정 및 보정 세트 포함",
    "load_semantics": "덤벨·체중·보조중량 의미",
    "custom_text": "개인 식별 문구가 있는 사용자 정의 운동",
    "large_history": "1년 이상 장기 기록",
}
LEVELS = {"COMPACT": 16_000, "STANDARD": 48_000, "EXTENDED": 160_000}
QUALITY = {
    "AVAILABLE": "사용 가능",
    "NO_RECORD": "기록 없음",
    "INSUFFICIENT_BASELINE": "비교 기준 부족",
    "INSUFFICIENT_DATA": "근거 부족",
    "INCOMPLETE_PERIOD": "진행 중 기간",
    "MODEL_UNAVAILABLE": "모델 이용 불가",
    "CALCULATION_FAILED": "계산 실패",
    "ZERO_BASELINE": "이전 값 0",
}


def tsv(path):
    with path.open(encoding="utf-8", newline="") as file:
        return list(csv.DictReader(file, delimiter="\t"))


def number(value):
    return "—" if value is None else str(value)


def table(columns, rows):
    return "\n".join(
        ["| " + " | ".join(columns) + " |", "| " + " | ".join("---" for _ in columns) + " |"]
        + ["| " + " | ".join(number(value).replace("|", "\\|") for value in row) + " |" for row in rows]
    )


def invalid_number(value):
    raise ValueError(f"Non-finite JSON number {value}")


def period_days(row):
    return (date.fromisoformat(row["end"]) - date.fromisoformat(row["start"])).days + 1


def read_samples(folder):
    schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    measurements = {(row["fixture"], row["level"]): row for row in tsv(folder / "measurements.tsv")}
    expected = {(fixture, level) for fixture in FIXTURES for level in LEVELS}
    if set(measurements) != expected:
        raise ValueError("Expected measurements for exactly 16 fixtures and 3 detail levels")
    samples = {}
    for (fixture, level), measurement in measurements.items():
        source = folder / f"{fixture}-{level.lower()}.json"
        payload = source.read_bytes()
        if len(payload) > LEVELS[level] or len(payload) != int(measurement["utf8Bytes"]):
            raise ValueError(f"{source.name} has inconsistent payload size")
        document = json.loads(payload, parse_constant=invalid_number)
        validator.validate(document)
        if document["level"] != level:
            raise ValueError(f"{source.name} declares the wrong level")
        definitions = set(document["metricDictionary"])
        if definitions != set(document["metricQuality"]):
            raise ValueError(f"{source.name} has mismatched metric definitions")
        for grain in ("weekly", "daily"):
            if grain not in document:
                continue
            series = document[grain]
            if len(set(series["columns"])) != len(series["columns"]) or not set(series["columns"]) <= definitions:
                raise ValueError(f"{source.name} has inconsistent {grain} columns")
            for row in series["rows"]:
                if len(row["values"]) != len(series["columns"]):
                    raise ValueError(f"{source.name} has a misaligned {grain} row")
        for period in document["periods"]:
            cur, prev = period["current"], period["previous"]
            if period_days(cur) != period["days"] or period_days(cur) != period_days(prev):
                raise ValueError(f"{source.name} has invalid comparison spans")
            if (date.fromisoformat(cur["start"]) - date.fromisoformat(prev["end"])).days != 1:
                raise ValueError(f"{source.name} has nonadjacent comparison spans")
        samples[fixture, level] = document
    return samples, measurements


def size_table(samples, measurements):
    rows = []
    for code, label in FIXTURES.items():
        standard = samples[code, "STANDARD"]["periods"][1]["current"]
        def size(level):
            row = measurements[code, level]
            return f'{int(row["utf8Bytes"]):,} / {int(row["estimatedTokens"]):,}'
        rows.append((label, code, standard["workoutDays"], standard["completedSets"], standard.get("badmintonMinutes"),
                     *(size(level) for level in LEVELS)))
    return table(["합성 사례", "파일 식별", "28일 운동일", "확정 세트", "배드민턴 분", "Compact", "Standard", "Extended"], rows)


def periods_table(snapshot):
    rows = []
    for period in snapshot["periods"]:
        cur, prev = period["current"], period["previous"]
        compare = period["comparison"]
        days = compare.get("workoutDays", {})
        minutes = compare.get("badmintonMinutes", {})
        cells = lambda key: f"{number(cur.get(key))} / {number(prev.get(key))}"
        state = compare["quality"]
        rows.append((period["days"], f'{cur["start"]} ~ {cur["end"]}', f'{prev["start"]} ~ {prev["end"]}',
                     cells("observableDays"), cells("workoutDays"), cells("completedSets"), cells("badmintonMinutes"),
                     days.get("absolute"), minutes.get("absolute"), QUALITY.get(state, state)))
    return table(["일수", "최근", "직전", "관측 가능 일수", "운동일", "확정 세트", "배드민턴 분", "운동일 차이", "분 차이", "비교 상태"], rows)


def weekly_table(snapshot):
    labels = {"workoutDays": "운동일", "completedSets": "확정 세트", "badmintonMinutes": "배드민턴 분",
              "badmintonLoad": "RPE 구간 가중 분", "squatEstimated1Rm": "스쿼트 추정 kg", "ofi": "OFI 평균",
              "MUSCLE_QUADS_LOAD_DAILY": "대퇴사두 자극"}
    weekly = snapshot["weekly"]
    metrics = [metric for metric in labels if metric in weekly["columns"]]
    positions = [weekly["columns"].index(metric) for metric in metrics]
    return table(["시작", "종료", "완료", *(labels[metric] for metric in metrics)],
                 [(row["start"], row["end"], "예" if row["complete"] else "진행 중",
                   *(row["values"][i] for i in positions)) for row in weekly["rows"][-6:]])


def strength_tables(snapshot):
    estimates = []
    for target in snapshot.get("strengthEstimates", {}).get("targets", []):
        change = target["changes"][0]
        interval = f'{number(target.get("low80Kg"))} ~ {number(target.get("high80Kg"))}'
        estimates.append((target["target"], target["n"], target.get("latestDate"), target.get("medianKg"), interval,
                          target.get("directMeasuredMaxKg"), change.get("absoluteKg"), QUALITY.get(target["quality"], target["quality"])))
    names = {row["exercise"]: row.get("approvedName", row["exercise"]) for row in snapshot["evidence"]["exercises"]}
    comparisons = []
    for entry in snapshot["evidence"]["exercises"]:
        change = entry["comparableChange"]
        comparisons.append((names[entry["exercise"]], entry["loadBasis"], entry["recordedSessions28d"],
                            entry["firstSetsAtSameRecordedLoad"], change.get("repsDelta"), change.get("sameRepsRpeDelta")))
    sessions = []
    for row in snapshot["evidence"]["sessions"]:
        sets = [f'{number(s.get("recordedKg"))}kg · {number(s.get("reps"))}회 · '
                f'{number(s.get("seconds"))}초 · RPE {number(s.get("rpe"))}' for s in row["sets"]]
        sessions.append((row["date"], names[row["exercise"]], ", ".join(row["selectionReasons"]),
                         " / ".join(sets), row["setsOmitted"]))
    return "\n\n".join([
        table(["canonical target", "모델 관측", "최신일", "추정 kg", "80% 범위 kg", "실측 1RM kg", "최근 28일 변화 kg", "근거"],
              estimates),
        table(["운동", "중량 기준", "28일 기록", "동일 중량 첫 세트", "반복수 변화", "동일 반복 RPE 변화"], comparisons),
        "#### 대표 확정 기록",
        table(["운동일", "운동", "선정 이유", "세트별 실제 입력", "생략 세트"], sessions),
    ])


def context_tables(snapshot):
    badminton = snapshot["badminton"]["types28d"]
    fatigue = snapshot["ofi28d"]
    tissue = snapshot["tissue"]["items"]
    baseline = snapshot["personalBaseline"]
    baseline_ids = ("workoutDays", "completedSets", "badmintonMinutes", "badmintonLoad", "ofi", "MUSCLE_QUADS_LOAD_DAILY")
    metrics = snapshot["metricDictionary"]
    return "\n\n".join([
        "#### 배드민턴 유형",
        table(["유형", "기록 건", "운동일", "분", "기록 RPE 수", "중앙값 RPE"],
              [(row["type"], row["n"], row["recordedDays"], row.get("minutes"), row["setRpe"]["n"],
                row["setRpe"].get("median")) for row in badminton]),
        "#### 28일 OFI 모형의 관측 분포",
        table(["지표", "관측일", "평균", "최대"],
              [(metrics[key]["displayName"], row["n"], row.get("mean"), row.get("max")) for key, row in fatigue.items()]),
        "#### 조직별 기준 시각의 상대 노출",
        table(["조직 단위", "보정 출처", "상대 위치", "잔여 하한", "잔여 상한", "과거 노출 표본"],
              [(row["unit"], row["baseline"], row.get("relativeBandPosition"), row.get("residualLower"),
                row.get("residualUpper"), row["historicalResidual"]["n"]) for row in tissue]),
        f'#### 개인 기준 {baseline["start"]} ~ {baseline["end"]}',
        table(["지표", "관측 주", "중앙값", "최소", "최대", "마지막 완료 주 백분위"],
              [(key, row["n"], row.get("median"), row.get("min"), row.get("max"), row.get("recentWeekPercentile"))
               for key, row in baseline["metrics"].items() if key in baseline_ids]),
    ])


def render(samples, measurements, catalog):
    mixed = samples["mixed", "STANDARD"]
    privacy = mixed["privacyPolicy"]
    data = [
        "# WhatYouGottaDo AI Insight Phase 1 결과보고서",
        "이 보고서는 16가지 합성 사용자로부터 Room 저장소와 앱 분석 경로를 거쳐 만든 JSON 48개를 검증하고 표시한다. "
        "사용자의 운동 기록이나 백업은 사용하지 않았다. 각 표의 수치는 사용자가 향후 평가 전에 검토할 수 있는 요약 JSON에서 읽었다.",
        "## 합성 결과와 전송 후보 크기",
        "크기 셀은 UTF-8 바이트와 토큰 근사치를 순서대로 표시한다. 토큰 수는 바이트를 4로 나누어 올림했으며 모델의 실제 토크나이저로 측정하지 않았다. "
        "Compact는 16,000바이트, Standard는 48,000바이트, Extended는 160,000바이트까지 허용한다.",
        size_table(samples, measurements),
        "## 근력과 배드민턴을 병행한 합성 사용자",
        f'종료일 **{mixed["cutoff"]}**, 기록 범위 **{mixed["context"]["firstWorkoutDate"]} ~ '
        f'{mixed["context"]["lastWorkoutDate"]}**, 외부 전달 후보 정책 **{privacy}**.',
        "[Compact](mixed-compact.json) · [Standard](mixed-standard.json) · [Extended](mixed-extended.json)",
        "### 기간별 실제 기록",
        "한 셀에 두 값이 있으면 최근 구간과 직전 구간 순서다. 빈 숫자는 비교 가능 근거가 없는 항목이다.",
        periods_table(mixed),
        "### 주간 변화와 날짜 정렬",
        weekly_table(mixed),
        "### 수행 근거와 추정 근력",
        "스쿼트 표에는 실측 최대와 posterior 추정치를 각각 표시했다. 벤치프레스 추정에는 간접 근거가 반영될 수 있으며, 실제 1RM이 확인되는 조건은 실측 열에서 판단한다.",
        strength_tables(mixed),
        "### 스포츠, 피로, 조직과 과거 개인 기준",
        context_tables(mixed),
        "### 평가에 남는 공백",
        "앞의 피로·잔여 값은 앱 모형의 점수다. 스매시·목적·세부 근육 노출은 해당 관측에만 근거한다. "
        "두 지표가 같은 주에 변해도 운동 간 인과관계나 부상 위험을 추론할 수 없다.",
        "\n".join(f'- {item}' for item in mixed["omissions"]),
        "## 실행 비용",
        "한 번의 저장소 캡처에는 DB 읽기, production 분석과 스냅샷 구성이 들어간다. "
        "직렬화는 캡처된 입력에서 재사용된다. 아래 값은 합성 JVM 1회 측정이다. "
        "힙 차이는 GC와 테스트 오버헤드를 포함하는 프로세스 차이로, 최대 메모리 또는 실기기 측정값으로 사용할 수 없다.",
        table(["사례", "저장 운동 행", "캡처 ms", "직렬화 ms C/S/E", "힙 차이 bytes C/S/E"],
              [(fixture, measurements[fixture, "COMPACT"]["entries"], measurements[fixture, "COMPACT"]["captureMs"],
                " / ".join(measurements[fixture, level]["renderMs"] for level in LEVELS),
                " / ".join(measurements[fixture, level]["processHeapDeltaBytes"] for level in LEVELS))
               for fixture in ("empty", "sparse", "mixed", "large_history")]),
        "## 정본, 포함 범위와 제외 근거",
        f"앱의 지표 registry {len(catalog)}개 전체는 [runtime-metrics.tsv](runtime-metrics.tsv)에 있다. "
        "저장소 프로토콜의 정본 출처 목록은 registry 밖의 당일 회복 상태, 조직, B-Coach, 실험 모델과 각 항목의 출처·단위·비교 조건을 다룬다.",
        "아래 표는 병행 합성 사용자의 세 수준 중 한 곳 이상에 실제 생성된 모든 사전 항목이다. "
        "시계열 밖의 세션, 조직, 프로그램과 quality 값은 JSON의 별도 영역에 있다.",
        table(["지표", "단위", "정본 경로", "출력 수준"],
              [(key, descriptor["unit"], descriptor["dataSource"], ", ".join(
                  level for level in LEVELS if key in samples["mixed", level]["metricDictionary"]))
               for key, descriptor in sorted({key: definition for level in LEVELS
                    for key, definition in samples["mixed", level]["metricDictionary"].items()}.items())]),
        "### 요약과 개인정보 계약",
        "- 기존 계산이 산출한 근력 posterior와 80% 범위, 앱 주간 강도·훈련량, 코어·근육 자극, 배드민턴 부하, OFI 및 조직 잔여값을 재사용한다.\n"
        "- 새 집계는 확정 세트 및 기록일 카운트, 같은 길이의 인접 비교, 월요일 정렬, 활성 완료 주의 평균·중앙값·범위 및 백분위다. "
        "기간 차이는 최근−직전, 비율은 차이÷양수인 직전 값×100이다. OFI는 일별 상태의 평균 또는 최대다.\n"
        "- 기본 후보는 개인정보·내부 키·자유입력 이름·회복 관측을 생략한다. 공식 이름이 확인되지 않은 운동은 요청 내부 별칭으로 표시한다. "
        "회복 숫자와 지문은 로컬 객체로만 접근할 수 있다.\n"
        "- 과거에 이미 변경된 계획과 당시 원래 날짜, 당시의 체력 모델을 완전히 재구성할 근거가 부족하다. "
        "조직에는 현재 상대 위치와 최근 잔여 노출 분포를 제공한다. 조직별 정렬 추세, 상세 회복 예측, 주관 평가의 개인 기준은 남은 범위다.",
        "## 검증 기록",
        "JSON Schema, 관측 시간 경계, 필드 정합성, 세 수준별 상한을 48개 모두 검증했다. [실행 측정 원본](measurements.tsv)",
        "저장소 SHA·Gradle·CI·APK·미검증 항목은 배포 검증 기록에 함께 첨부한다.",
    ]
    return "\n\n".join(data) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("samples", type=Path)
    parser.add_argument("report", type=Path)
    args = parser.parse_args()
    samples, measurements = read_samples(args.samples)
    catalog = tsv(args.samples / "runtime-metrics.tsv")
    args.report.write_text(render(samples, measurements, catalog), encoding="utf-8")
    print(f"Validated {len(samples)} payloads against {SCHEMA.name}")


if __name__ == "__main__":
    main()
