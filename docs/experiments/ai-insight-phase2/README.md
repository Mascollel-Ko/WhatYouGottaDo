# AI Insight Phase 2 실험 절차

기준은 main `1fa8c4881dd7c6a6f639b9e028c19c263aec9576`의 요약 엔진 1.2.0과 Schema 3.0.0이다. [Phase 1.2 PR](https://github.com/Mascollel-Ko/WhatYouGottaDo/pull/101), [기준 CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49214852005), [데이터 계약](../../protocols/insight/AI_INSIGHT_DATA_CONTRACT.md), [스키마](../../protocols/insight/ai_insight_v3.schema.json).

## 입력과 채점

- [manifest](manifest.json)에 쓸 수 있는 합성 JSON의 파일명, 크기, SHA-256을 고정했다. Phase 1.2 출력 또는 그 바이트가 보존된 Phase 2 ZIP의 `payloads` 디렉터리를 사용한다. 경로가 같아도 개인 백업, 원시 로그, 수정된 JSON은 허용하지 않는다.
- [공통 한국어 프롬프트 v0](prompt-v0.md)에 모델 식별자나 검증 정답은 들어가지 않는다. Format A는 근거를 포함한 JSON 한 객체를 요청하고 응답 형식 강제 옵션을 사용하지 않는다. Format B는 같은 시스템 프롬프트에 사용자용 한 문단 요청을 붙인다. 두 형식의 temperature는 0.2, 출력 상한은 추론 토큰을 포함해 4,096이다. 실제 추론 토큰 수는 API가 반환하는 값으로 기록한다.
- [사전 채점 기준](rubric.md)은 원본 합성 JSON에 맞춰 고정했다. 공통 지표 사전 참조, 기간 배열, 증감 열, 날짜축, 실제 세트 배열, null, 손실 상태, 역할일수와 지표 출처를 확인한다. `NeedsMoreRoom`은 전송할 payload가 없는 상태다. 해시 검증을 통과하는 전송 입력이 없다.
- 1차 `screen`은 A–D·F와 3개 모델을 사용해 최대 15요청이다. 후속 `depth`는 A·C·E에 16KB·Standard·Extended를 비교한다. 의미 있는 차이가 보인 사례에만 `--extra-level 24k` 또는 `32k`를 사용한다. 같은 모델·내용·형식의 기록은 SHA-256으로 재사용하므로 동일 바이트의 24/32KB와 D/H를 중복 호출하지 않는다.
- `stress`는 F·A·G·H·I·J·K에 기록 부족, 실측·추정, 근육 해석, 평균 RPE, 조직, 날짜, 이동 계획을 확인한다. `format`은 A·B의 한 문단 버전, `repeat`은 A의 구조화 응답을 2회 더 비교한다. 1차 결과를 기준으로 후속 모델을 지정한다. 모델 수행이 비슷하면 `--case`로 어려운 사례를 선별해 두 번째 모델을 비교한다.
- 출력이 잘린 뒤에는 같은 요청을 재시도하지 않는다. 별도 실험의 `--reasoning-profile`은 `default`, `minimal`, `bounded`(추론 1,024토큰 요청), `none`을 구분한다. 실제 추론 토큰과 지원 오류를 기록한다. 설정을 지원하지 않거나 같은 한도에서 잘린 조건의 결과는 별도 실패로 남긴다. [OpenRouter 추론 설정](https://openrouter.ai/docs/guides/best-practices/reasoning-tokens).

## 실행

Python 3.10 이상과 사용자의 [OpenRouter 실험용 키](https://openrouter.ai/settings/keys)를 사용한다. 키는 `OPENROUTER_API_KEY` 또는 checkout 외부 파일의 `OPENROUTER_API_KEY_FILE`에서만 읽는다. 키 값, 개인 백업, 실험 출력은 Git에 추가하지 않는다. 아래의 입력과 출력 경로는 환경에 맞게 지정한다.

```text
python -m unittest discover -s scripts -p test_ai_insight_eval.py
python scripts/ai_insight_eval.py routes
python scripts/ai_insight_eval.py prepare --fixtures PATH_TO_PHASE12_PAYLOADS --output PATH_TO_RESULTS
python scripts/ai_insight_eval.py run screen --fixtures PATH_TO_PHASE12_PAYLOADS --output PATH_TO_RESULTS
python scripts/ai_insight_eval.py run depth --model SHORTLIST_KEY --fixtures PATH_TO_PHASE12_PAYLOADS --output PATH_TO_RESULTS
python scripts/ai_insight_eval.py export --output PATH_TO_RESULTS
```

- [무료 후보와 제공자 조건](models.md)을 검토한 뒤 호출한다. 고정 모델과 제공자의 현재 공개 입력·출력 가격이 모두 0이어야 한다. 제공자별 허용 태그와 설정을 적용하고, 유료 가격 상한은 각 지원 항목에 0을 요청한다. 도구, 모델 및 제공자 fallback은 사용하지 않는다.
- ledger를 재사용하여 최대 40회의 inference 시도를 통제한다. HTTP 오류와 실패를 남긴다. DNS 일시 실패나 연결 거부처럼 POST 전 실패로 식별 가능한 경우 1회만 재시도한다. 출처가 제공자 용량 제한으로 표시된 429는 해당 모델·제공자 조합을 남은 실험에서 제외한다. 인증 실패, 그 밖의 429, 비용 확인 불가, 유료 비용, 경로 불일치는 중단한다. 연결 성공 여부가 모호한 네트워크 실패는 서버가 요청을 받았을 수 있어 같은 응답을 재요청하지 않는다. 중간에 프로세스를 종료했다면 ledger의 완료되지 않은 시도를 먼저 확인한다. [OpenRouter 429 출처](https://openrouter.ai/blog/llm-api-rate-limits/).
- 성공 응답의 `usage.cost`를 사용하며 누락 시 generation 메타데이터의 `total_cost`를 확인한다. 오류 응답이나 예외 뒤 비용이 반환되지 않으면 표에 미확인으로 남긴다. 공급자의 weight·가격·개인정보 정책과 계정의 실제 한도는 달라질 수 있다. [가격 제한과 라우팅](https://openrouter.ai/docs/guides/routing/provider-selection), [응답 usage](https://openrouter.ai/docs/api/api-reference/chat/create-a-chat-completion), [generation 메타데이터](https://openrouter.ai/docs/api/api-reference/generations/get-request-%26-usage-metadata-for-a-generation).
- `requests.jsonl`은 최초 시도·재시도·제외, 사용자에게 제공되는 모델 응답 원문과 메타데이터를 보존한다. 키로 보이는 문자열은 제거한다. 내부 추론 텍스트와 계정 메타데이터는 저장 대상에서 빠진다. `api-metrics.tsv`는 실제 사용량과 비용, 지연 시간, 종료와 오류 상태를 내보낸다. `blind-review.jsonl`은 모델명과 제공자를 담지 않는다. 요청한 모델과 실제 제공자를 검토 후 공개한다. 문장 내 값의 의미와 운동 관련 판단은 사전 채점 기준으로 사람이 확인한다.
