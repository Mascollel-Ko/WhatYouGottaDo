# AI Insight Phase 3 코칭 프롬프트 실험

## 현재 코칭 정책

구체적인 증량폭, 반복·세트, 목표 RPE, 빈도, 운동 구성과 세션 조정은 실제 기록을 바탕으로 제안할 수 있다. 과거 기록의 사실 판단과 다음 훈련의 처방 제안을 각각 평가한다. [정책 변경과 기존 24건 재평가](active-coaching-policy.md), [현재 보강 프롬프트](prompts-v3/calibration.txt), [추가 실제 응답 5건](active-coaching-responses.md).

아래 초기 실험의 측정치와 실제 원문은 기존 호출을 설명한다. 답변별 코칭 판단에는 [현재 평가 기준](rubric.md)과 [새 채점표](active-coaching-review.tsv)를 적용한다.

## 사용한 입력과 실행 조건

- 시작 main은 `216c85e5a8cfc49fd691807e041fbe524fab0ced`다. 미병합 v2 결과의 `432fcecad9c5a85fe5d5be5613c465fbf889309f` 위에 이 실험을 추가했다. 결과 디렉터리와 원문은 [기존 v2 결과](../ai-insight-phase2/prompts-v2/README.md)에서 유지한다.
- 동일 Schema 3.0.0 합성 입력 9개를 해시로 확인했다. E는 Extended, 나머지는 16KB Compact다. G는 근비대 관점을 명시적으로 요청하는 실험 조건으로 사용했고, 근비대 데이터 scope를 추가하지 않았다.
- `meta/muse-ember-1.1:free`의 Meta 제공 경로, temperature 0.2, 추론 minimal, 출력 상한 4,096으로 실행했다. 각 호출 전에 같은 모델 버전·제공자·가격을 확인했다. OpenRouter에 제공자 고정, 무료 가격 상한, fallback 해제와 학습 거부를 요청했고 합성 입력만 전송했다. 실제 사용자용 제공자 데이터 보존 조건은 별도 확인이 필요하다. [공식 모델 페이지](https://openrouter.ai/meta/muse-ember-1.1:free), [제공자 정책](https://openrouter.ai/providers).
- 초기 12회는 v3 기본 9회, v3 짧은 길이 2회, 기존 v2 결과가 없는 C의 v2 대조 요청 1회였다. 초기 과도한 조언을 확인한 후 B·C·D·E·J에 공통 보강 지시만 추가해 5회 호출했다. **실제 17회, 성공 17회, API 실패 0회, 응답 비용 $0.00**이다. 기존 v2 응답 7건도 같은 입력·모델·제공자·설정으로 재사용했다. G는 v2 동조건 답변이 없다.

## 실제 측정

| 조건 | 같은 사례 수 | API 입력 토큰 | API 출력 토큰 | 추론 토큰 | 응답 시간 중앙값 | 길이 준수 | 직접 조회 가능한 ref |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| v2 대조 | 8 | 36,821 | 3,876 | 1,416 | 4.97초 | 8/8 | 7/24 |
| v3 기본 200–400자 | 8 | 37,761 | 3,912 | 1,073 | 5.03초 | 8/8 | 9/24 |
| v3 기본, 보강 비교 대상 | 5 | 25,870 | 2,591 | 711 | 5.34초 | 5/5 | 3/15 |
| v3 공통 지시 보강, 200–400자 | 5 | 26,450 | 2,875 | 1,105 | 5.63초 | 5/5 | 4/15 |

출력 토큰은 추론 토큰을 포함한다. v2와 v3의 실제 API 입력은 같은 사례에서 940토큰 증가했다. 지연 시간은 한 사례당 한 응답과 별도 실행 시점에서 측정한 값이다. 공통·영역·결합 프롬프트의 길이와 오프라인 토큰은 별도로 기록했다. ref를 해석할 수 없는 사례는 복수 경로와 축약 경로를 포함하며 곧바로 수치 오류로 계산하지 않았다.

A와 F의 단독 길이 비교에서는 v3 두 조건의 입력이 각각 합계 8,760토큰으로 같고, 실제 문자 중앙값은 216자에서 280.5자로 늘었다. 긴 답변은 맥락을 덧붙였지만 기록이 부족한 F의 볼륨·빈도 조정이 그만큼 근거에 가까워지지는 않았다. 짧은 F에도 3세트와 2.5kg 증량이 등장했다. 조언의 안전성과 적합성은 출력 글자 수만으로 확보할 수 없다. **200–400자는 추가 검증용 상한으로 유지**하며 최적 길이 확정은 보류한다.

## 초기 Phase 3에서 사용한 평가

이 절의 판단은 당시 채점의 기록이다. 새로운 숫자를 제안했다는 이유로 낮춘 판정은 현재 평가에 적용하지 않는다.

| 사례 | 당시 관찰과 평가 |
| --- | --- |
| A 병행 | 병행 유지와 스쿼트·벤치의 다른 방향을 설명했다. 배드민턴 다음 날 고강도 하체를 피하라는 지시는 특정 세션 간섭을 확인한 근거보다 강했다. |
| B 근력 | 같은 92kg에서 5→7회와 RPE 8.5를 다음 중량 유지 방향과 연결했다. 기본 v3의 92kg 3세트·95kg·주 2회는 기록 두 번으로 정할 수 없다. 보강 뒤 95kg와 주 2회는 빠졌으나 2~3세트·RPE 8~9는 남았다. |
| C 수행 감소 | 91→85kg, 반복·RPE 유지라는 사실은 맞았다. 기본 v3는 기록상 주 1세트를 주 6~8세트로 확대했다. 보강 뒤 주 1회 유지는 제안했지만 1→3세트를 권했고, 총량이 원인이라는 해석은 여전히 충분한 근거가 없다. C의 새 v2 응답은 동일 조건 재확인 후 필요한 경우 세트 증가를 제안했다. |
| D 배드민턴 | 목적 모델 자극과 60분 연습을 활용했다. 보강 뒤 주 2회 30~45분 추가 처방은 빠졌지만, 두 v3 응답 모두 스매시 실측 160km/h를 누락했다. |
| E 장기 | 기본 v3는 2025년의 109kg 실제 세트를 검증란에 넣었다. 사용자용 판단과 다음 방향은 여전히 최근 기록에 집중했다. 보강 답변은 실제로 15,245→15,240인 둔근·대퇴사두 모델 자극을 동일하다고 표현했고, 매일 운동을 OFI 변화의 원인처럼 연결했다. |
| F 기록 부족 | 1→3일과 85kg×5 유지 사실을 사용했다. 짧고 긴 v3 모두 세트 RPE의 미관측을 충분히 반영하기보다 기록 수를 실제 훈련량 부족으로 넓혀 해석했다. |
| G 근육 구성 | 벤치 유지와 스쿼트의 동일 조건 부담 상승을 구분했다. 근육별 주·보조 역할을 코칭에 활용하지 않고 여러 운동의 세트 증가를 제안했다. |
| J 피로·당일 | 기본 v3도 당일 105kg×5를 사용했으나 OFI 0을 실제 피로가 거의 없는 상태처럼 서술했다. 보강 뒤 날짜와 모델 한계를 분명히 했지만 2.5kg 증량은 여전히 제안했다. |
| K 이동 계획 | 원처방 95kg와 실제 100kg을 구분하고 100kg 재현을 제안했다. 한 번의 실수행과 OFI 0만으로 자극을 충분히 소화했다고 판단하거나 곧바로 세트를 늘릴 근거는 부족했다. |

JSON 형식은 신규 17건이 모두 준수했다. 수치·기간·추정 분류와 조언의 타당성은 동일한 문제가 아니다. 자동 출력 검증은 실제 배열을 조회할 수 있는 경로 또는 입력에서 부여한 고정 ID와, 그 근거의 시간 범위·값·방향을 대조해야 한다. 유지와 변경의 조건이 실제 근거에 비례하는지도 별도 평가가 필요하다. 비교당 한 응답이고 보강 사례는 처음에 관찰된 문제를 기준으로 선택했다.

## 파일과 재현

- [실제 응답 원문과 사례별 비교](responses.md)
- [현재 평가 기준](rubric.md) · [초기 코칭 채점](coaching-review.tsv) · [수정 정책 채점](active-coaching-review.tsv)
- [API 사용량·비용·지연](api-metrics.tsv) · [프롬프트 길이·토큰](prompt-tokens.tsv) · [호출·입력 해시](plan.json)
- [공통](prompts-v3/common.txt) · [초기 공통 보강](prompts-v3/calibration-phase3.txt) · [현재 공통 보강](prompts-v3/calibration.txt) · [출력 형식](prompts-v3/output_format.txt) 및 같은 폴더의 영역별 모듈

새 실험 도구의 로컬 단위 테스트 7건과 12개 초기 입력·5개 추가 입력을 원본 해시로 점검했다. 기존 Android·B-Coach·요약 엔진 검증은 반복 실행하지 않았다. GitHub 기본 CI 정책은 유지한다.

```text
python -m unittest discover -s scripts -p test_ai_insight_coaching_eval.py
python scripts/ai_insight_coaching_eval.py --fixtures PATH_TO_PHASE2_PAYLOADS --output PATH_TO_ARTIFACTS --dry-run
python scripts/ai_insight_coaching_eval.py --fixtures PATH_TO_PHASE2_PAYLOADS --output PATH_TO_ARTIFACTS
python scripts/ai_insight_coaching_eval.py --fixtures PATH_TO_PHASE2_PAYLOADS --output PATH_TO_ARTIFACTS --stage calibration
python scripts/ai_insight_coaching_eval.py --fixtures PATH_TO_PHASE2_PAYLOADS --output PATH_TO_ARTIFACTS --stage active-coaching
python scripts/ai_insight_coaching_eval.py --fixtures PATH_TO_PHASE2_PAYLOADS --output PATH_TO_ARTIFACTS --stage staged-coaching
```

실제 호출에는 기존 Phase 2와 같은 외부 파일 또는 환경변수의 사용자 실험용 API 키가 필요하다. 원본 기록 대신 Phase 2 manifest와 해시가 일치하는 합성 입력만 사용할 수 있다.
