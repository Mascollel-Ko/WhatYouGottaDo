# Gemma 4 31B 전환 및 AI 계획 조율 안정화

시작 브랜치는 `feat/ai-plan-adjustment`, 시작 SHA는 `2a7c3dbfbc774bcd27d1117085a484a92af5b3ab`다. 구현과 검증의 코드 SHA는 `27f3a411902aaadaae850da915b1c376aac7d1ec`이다. 기존 구현과 Android 합성 검증은 [33747f04 결과보고서](AI_PLAN_ADJUSTMENT_IMPLEMENTATION_REPORT.md)에 기록되어 있다.

## 무료 경로와 개인정보

2026-12-16에 OpenRouter의 사용자별 목록과 endpoint에서 `google/gemma-4-31b-it:free`, 리비전 `google/gemma-4-31b-it-20260402`, 제공자 `Google AI Studio`, 라우팅 식별자 `google-ai-studio`를 확인했다. 입력·출력 가격은 0이고 공개된 종료일은 없었다. 문맥 한도는 262,144토큰, 제공자 출력 한도는 32,768토큰이다. 실험 계정은 Free 플랜에 해당하며 최초 조회 시 일일 총 50회, 사용 0회로 표시됐다. [endpoint 계약](https://openrouter.ai/api/v1/models/google/gemma-4-31b-it:free/endpoints) · [모델 상세](https://openrouter.ai/google/gemma-4-31b-it:free)

Google AI Studio 공개 경로는 OpenRouter 인증을 사용한 요청 및 응답을 모델 훈련에 쓰지 않는다고 안내한다. OpenRouter 제공자 표에는 55일 보존이 기재되어 있고, 제공자 상세는 Google Cloud의 일반 약관과 처리방침에 연결한다. Google 직접 무료 서비스 약관은 개인·민감·기밀 정보 제출을 제한한다. 공개 자료에서 정확히 이 Gemma 무료 경로가 개인 운동 요약과 미래 계획을 받을 수 있는지와 endpoint별 보존·처리 지역을 확인하지 못했다. 두 기능 모두 개인 운동 데이터 전송을 차단한다. Meta 동의는 Google 동의로 이전되지 않는다. 한국어와 영어로 새 경로와 보류 사유를 표시하고, 기존 OAuth·로컬 키·저장 결과는 계속 사용할 수 있다. [OpenRouter 제공자 정책](https://openrouter.ai/provider/google-ai-studio) · [OpenRouter 보존 목록](https://openrouter.ai/providers) · [Google Cloud 일반 약관](https://cloud.google.com/terms/) · [Google 직접 무료 서비스 약관](https://ai.google.dev/gemini-api/terms#data-use-unpaid)

공통 정책이 매 요청에서 Free 등급, endpoint의 경로·리비전·가격·종료 상태·응답 파라미터·용량을 확인한다. 응답에서도 실제 모델·제공자, 종료와 비용·BYOK를 확인한다. 단일 제공자, 가격 상한 0, fallback 차단을 적용한다. 계정의 개인정보 제한을 완화하지 않는다. Gemma의 JSON 객체 모드를 사용하며 스키마를 프롬프트와 앱 검증에 둔다. 엄격한 서버 스키마 모드는 시험에서 HTTP 404로 거절됐다. [OpenRouter 라우팅](https://openrouter.ai/docs/guides/routing/provider-selection)

## Meta와 Gemma 실제 측정

기존 Phase 0.1 운동 이력, 향후 28일 계획, 간소화 운동 243개를 그대로 사용했다. 비교용 Gemma 스크립트에는 JSON 객체 모드에 필요한 계약을 추가했다. 길이가 짧은 통신 확인용 코칭은 응답 모델과 제공자가 일치했고, 진단·개선 배열을 반환했다. 입력 40토큰, 출력 245토큰(추론 186), 비용 USD 0, BYOK false였다. 이 1건은 아래 전체 운동 자료의 품질을 대표하지 않는다.

| 합성 사례 | Meta 입력 / 출력 토큰 | Meta 응답 | Gemma 요청 용량 | Gemma 두 차례 HTTP |
|---|---:|---:|---:|---|
| 배드민턴 과부하 · 4주 | 41,574 / 2,669 | 13.16초 | 138,413 B | 429 / 429 |
| 변경 불필요 · 2주 | 43,112 / 977 | 8.07초 | 143,266 B | 429 / 429 |
| 근비대·부족한 운동 · 2주 | 42,289 / 1,761 | 9.53초 | 140,892 B | 429 / 429 |
| 병행·2주차 보완 예정 · 1주 | 43,179 / 725 | 5.69초 | 143,494 B | 429 / 429 |
| 병행·미보완 운동 · 1주 | 43,127 / 1,053 | 7.17초 | 143,334 B | 429 / 429 |
| 근력·중복 운동 · 1주 | 42,273 / 731 | 5.14초 | 141,129 B | 429 / 429 |

Meta 기준 6건은 모두 정상 종료, 비용 USD 0, BYOK false였다. Gemma의 두 번째 실행에서 여섯 사례 모두 `upstream_provider_shared_pool`로 분류됐다. 잠시 후 근력 사례를 한 차례 별도 요청했고, 계정에 무료 호출 49회가 남은 상태에서도 동일한 응답을 받았다. 반환된 평가나 토큰·생성 비용이 없어 Gemma의 훈련 판단, stableKey, 기간 준수, Meta 대비 성능을 채점할 수 없다. 429를 받은 시간은 모델 생성 속도로 해석하지 않는다. [요청별 비교 데이터](ai-plan-gemma/meta-gemma-plan-comparison.csv) · [실패 응답 기록](ai-plan-gemma/gemma-plan-attempts.json)

이전 Meta 실험은 동일 근비대 사례 반복까지 7건이었고, 26개 명령이 모두 당시 로컬 식별자·기간·단위 검사를 통과했다. 첫 주 기록이 같아도 2주차에 햄스트링 보완 운동이 있으면 첫 주 유지, 없으면 첫 주 레그 컬 2세트를 제안했다. 별도의 적절한 계획 사례에서는 무변경 판단을 했으나 2주간 스쿼트 2회를 주 2회라고 잘못 설명했다. 전후 수치를 앱에서 직접 계산하게 한 배경이다.

## 계획 조율의 다섯 가지 수정

| 항목 | 동작과 근거 |
|---|---|
| 복합 변경 | 같은 행에서 이동, 처방, 순서 변경을 결합한다. 서로 다른 묶음에서 같은 항목을 가리키면 함께 검증한다. 중복 편집과 삭제·교체 충돌은 묶음 단위로 차단한다. |
| 되돌리기 | 날짜 대신 승인 당시 행·세트·프로그램 연결·트랙·관련 증량 제안과 현재 상태를 대조한다. 안전한 미확정 행을 복구하고 이후 확정 및 수동 수정은 보존한다. |
| 자연어 검산 | 적용 날짜와 처방은 앱의 전후 비교가 기준이다. AI 설명은 참고용으로 펼쳐 보며, 명령을 제외한 결과에서는 원래 설명을 숨긴다. |
| 같은 날 동일 운동 | 개별 계획 ID가 다르면 추가·교체가 가능하다. 새로 늘어난 동일 처방은 검토 화면에 알려 준다. |
| 전후 비교 | 예정일, 발생 횟수, 세트 및 기존 운동 목적 지표를 유지하고 운동별 기록 중량 범위, 총 반복, 예정 시간, 계산 가능한 중량×반복 볼륨을 표시한다. 체중·보조·복합·미교정 하중은 볼륨에서 구분한다. |

12주 프로그램을 실제 저장·달력 적용 경로로 불러온 Room 검증에서 미확정 스쿼트 이동과 142.5kg×6회×4세트 처방의 동시 반영을 확인했다. 항목과 세션 ID, 원본 처방, 진행 연결을 보존했다. 승인 직후는 미확정이었고 실제 수행을 확정한 뒤에야 기존 증량 판단이 142.5kg을 근거로 145kg을 제안했다. 실제 확정 후 되돌리기가 차단됐고, 별도 테스트에서는 미확정 조율을 복원했다. 교체와 추가는 새 운동에 이전 운동의 진행 이력을 승계하지 않았다.

## Android 및 빌드

320dp·글꼴 130% Android 에뮬레이터에서 고정 응답으로 검토, 승인, 저장, 되돌리기와 코칭 UI를 확인했고 6건이 통과했다. 실제 Android 계획 요청과 34,782바이트 운동 요약을 사용한 진단 요청은 모두 HTTP 429(제공자 혼잡)로 종료됐다. 실제 Gemma 계획의 승인·확정·증량과 코칭 응답 저장·표시는 이 경로에서 아직 검증되지 않았다. [합성 고정 응답 화면](ai-plan-gemma/gemma-plan-fixture-320dp.png) · [고정 UI 계측](ai-plan-gemma/android-ui-final.log) · [실제 계획 요청 진단](ai-plan-gemma/android-live-plan.log) · [실제 코칭 요청 진단](ai-plan-gemma/android-live-coach.log)

- 로컬 Gradle `compileDebugKotlin`, `compileDebugAndroidTestKotlin`, `assembleDebug`, `assembleDebugAndroidTest`와 전체 `testDebugUnitTest`를 실행했다. 445개 스위트에 총 2,980건 중 2,955건 통과, 건너뜀 25건, 실패 0건, 오류 0건이었다. AI 계획 저장 8건과 AI 코치 정책 13건도 포함됐다. 프로토콜 검증은 10개 계열, 39개 계약을 통과했다.
- 별도 로컬 Debug APK는 구현 SHA를 내장한 상태에서 v2 서명 검증을 통과했다. APK를 다시 설치한 뒤 계획 조율 스모크 테스트 1건이 통과했다. 로컬 서명은 CI 서명과 다를 수 있다. [APK 해시](ai-plan-gemma/local-apk.json) · [APK 재설치 스모크 로그](ai-plan-gemma/android-stamped-apk-smoke.log)
- 구현 SHA의 GitHub CI가 성공했다. Debug 단위 테스트는 2,955건 통과, 25건 건너뜀, 실패·오류 0건이었다. Release Kotlin 및 CI Debug·Performance APK 조립과 서명 검사를 완료했다. 내려받은 CI Debug APK의 SHA-256은 `54BBEAC33CE95C4A33F6B7292BE147D8FCCE33009FF376A548C1BE3842A3C4CC`다. [브랜치 CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49758180547) · [CI 테스트 결과](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49758180547/artifacts/16979114780) · [CI Debug APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49758180547/artifacts/16978913934) · [CI Performance APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49758180547/artifacts/16981630577)

개인 기록 전송을 열려면 이 무료 경로의 개인 데이터 처리 조건과 전체 합성 요청의 성공을 추가로 확인해야 한다.
