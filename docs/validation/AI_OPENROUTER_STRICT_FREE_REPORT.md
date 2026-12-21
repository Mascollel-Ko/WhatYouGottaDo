# AI 코치와 계획 조율의 무료·엄격한 ZDR 검증

2026-12-19 현재의 OpenRouter 공개 계약과 개인 Free 계정의 실제 응답을 기준으로 확인했다. 작업은 feat/ai-plan-adjustment에서 시작했으며 시작 SHA는 3ee50f1b9f2eb733c44612ba1b048f7410694a8d다. 원격 main의 시작 기준은 9829033d3ca1ad28de32d4108950199bce1c165a다.

## 실제 운동 데이터의 전송 기준

- 자동 선택을 기본으로 적용했다. 실제 기록을 보낼 때는 앱이 검토한 정확한 모델·리비전·제공자 경로 중 현재 정책을 충족한 하나를 선택한다. 수동 선택에도 같은 조건을 적용한다. Liquid는 엄격한 ZDR 목록과 일치하지 않아 제외했다. 기존 OAuth 키와 결과는 열 수 있다.
- OpenRouter의 무료 라우터는 입력 기능을 만족하는 무료 후보 중 모델을 선택한다. 공급자를 한 곳으로 제한해도 앱이 미리 검토한 정확한 모델 집합을 지정하는 제약은 공개 계약에서 확인하지 못했다. 또한 요청의 ZDR 플래그는 Safety Retention 경로를 일률적으로 제외하지 못한다. 두 조건 때문에 실제 운동 데이터에는 무료 별칭 대신 검증 후 정확한 모델과 제공자를 각각 지정한다. [무료 라우터](https://openrouter.ai/docs/guides/routing/routers/free-router) · [제공자 선택](https://openrouter.ai/docs/guides/routing/provider-selection) · [ZDR](https://openrouter.ai/docs/guides/features/zdr)
- 전송 전에 공개·계정 모델 목록, 제공자 목록과 엄격한 ZDR 목록을 함께 검사한다. 정확한 경로에 부울 값으로 Safety Retention이 꺼져 있어야 한다. 누락, 중복, 모델·리비전·경로 불일치, 가격 변경이나 종료는 차단한다. 전송은 제공자 하나, 데이터 수집 거부, ZDR, 필수 파라미터, 네 가지 가격 상한 0, fallback 금지 및 OpenRouter 응답 캐시 비활성화를 사용한다. 응답 모델·제공자·비용 및 BYOK는 결과를 사용하기 전에 별도로 검증한다. [ZDR endpoint 목록](https://openrouter.ai/api/v1/endpoints/zdr) · [응답 캐싱](https://openrouter.ai/docs/guides/features/response-caching)
- OpenRouter의 요청 메타데이터와 법적 보존 예외는 서비스 정책을 따른다. 글로벌 경로의 계정·워크스페이스 입력/출력 기록 옵트인과 Broadcast는 제공자 라우팅 옵션과 별개다. OAuth 키만으로 이 설정을 모든 사용자에 대해 확인하거나 해당 전송을 강제 차단할 공개 Free API 계약을 찾지 못했다. 별도의 지역 endpoint는 공개 요금표에 Business 이상으로 안내되며 이번 Free 계정에서 미국 지역 endpoint는 403을 반환했다. 앱은 개인정보를 요구하는 별도 설정 화면으로 보내거나 해당 정책을 추정해서 통과시키지 않는다. [데이터 수집](https://openrouter.ai/docs/guides/privacy/data-collection) · [입출력 로깅 및 Broadcast](https://learn.openrouter.ai/courses/what-is-openrouter/manage-your-data) · [요금제 및 지역 라우팅](https://openrouter.ai/pricing)
- 전달 후보였던 Decart GLM 5.3은 공개 목록에서 0 가격, 구조화 응답, 1,048,576 문맥 및 Safety Retention 제외로 표시됐다. 해당 경로의 약관 적용과 글로벌 중계의 기록 조건 및 코칭 성공을 함께 확인할 때까지 실사용 등록을 보류했다. ScaleDown은 도구 호출만 지원하고 Perplexity Decider 무료 모델은 해당 공개 경로에서 구조화 응답 파라미터를 광고하지 않았다. 현재 등록된 실사용 모델은 0개다. 분석과 계획 조율 화면에서 그 이유를 표시하고 실제 기록을 보내기 전에 중단한다. [Decart 제공자](https://openrouter.ai/provider/decart) · [Decart 공개 약관](https://cogito.decart.ai/legal/terms.pdf)

## 실제 무료 API 검증

이전 Android 계측에서 생성한 합성 요청을 재사용했다. 코칭에는 병행 운동의 최소화된 데이터와 제품 프롬프트를 사용했다. 계획에는 운동 카탈로그 243개와 28일 계획, 정본 프롬프트, 구조화 JSON 응답 설정을 사용했다. 실험은 OpenRouter 개인 Free 등급을 확인한 뒤 진행했다. 글로벌 API 생성 시도 11회 중 정상 종료 2회, 길이 제한 1회, HTTP 429 7회, HTTP 404 1회였다. 생성된 세 건의 관측 비용 합계는 USD 0이며 오류 응답에는 비용 정보가 제공되지 않았다. 지역 호스트 확인은 이 집계에서 제외했다. 원본 사용자 운동 기록과 인증 정보는 저장소에 포함하지 않았다.

| 경로와 합성 입력 | 전송 크기 | HTTP / 종료 | 초 | 실제 입력 / 출력 토큰 | 비용 |
|---|---:|---|---:|---:|---|
| 무료 라우터 + Liquid 제한, 짧은 JSON | 426 B | 404, ZDR 조건 불충족 | 0.078 | — | 생성 없음 |
| 무료 라우터, 짧은 JSON | 406 B | 429, 제공자 제한 | 0.469 | — | 응답에 비용 미제공 |
| 무료 라우터, Android 코칭 | 30,892 B | 429, Decart | 0.484 | — | 응답에 비용 미제공 |
| Decart 고정, Android 코칭 3회 | 30,916 B | 429, 제공자 공유 할당량, Retry-After 5초 | 0.469–0.953 | — | 응답에 비용 미제공 |
| Decart 고정, 이전 코칭 산출물 2회 | 42,539 B | 429, 제공자 제한 | 0.453–0.469 | — | 응답에 비용 미제공 |
| Decart 고정, 이전 전체 계획 및 출력 상한 4,096 | 129,847 B | 200, 길이 제한 종료 | 47.266 | 40,244 / 4,096 | USD 0, BYOK 미사용 |
| Decart 고정, Android 계획 v1 | 126,339 B | 200, 정상 JSON | 35.641 | 38,676 / 2,696 | USD 0, BYOK 미사용 |
| Decart 고정, Android 계획 v2 동일 입력 | 126,339 B | 200, 정상 JSON | 42.156 | 38,676 / 3,458 | USD 0, BYOK 미사용 |

계획 두 응답은 요청 ID, 운동 키와 적용 날짜가 입력과 일치했다. 두 응답 모두 주 1회 운동을 배치했으며 첫 응답은 주당 3종목, 두 번째는 가슴 지지 로우를 포함한 주당 4종목을 추천했다. 날짜는 각각 조율 시작일 기준 셋째 날과 첫째 날이었다. 두 응답 모두 확인된 스쿼트 110kg을 유지하고 5회 1세트 기록에 3세트를 제안했다. 나머지 운동의 미확인 중량은 교정 필요로 표시했다. 같은 입력에서 빈도는 일치했지만 요일과 전체 처방은 달랐다. 두 응답의 앱 반영과 사용자 실기기에서의 운동 코칭 성공은 확인하지 못했다. 실험에서만 8,192 출력 토큰을 사용했으며 제품 출력 예산이나 코칭·계획 프롬프트를 변경하지 않았다.

## 코드 위치

AI 코치와 계획 조율은 AiModelCatalog, AiCoachModelPolicy와 OpenRouterAiCoach를 공유한다. AiModelPicker가 기본 자동 선택과 조건을 통과한 수동 후보를 표시한다. AiCoachController·AiPlanController는 실제 지정될 경로에 동의를 연결한다. 분석 평가 상세의 모델·제공자 조회를 유지하고, 계획 미리보기에도 실제 응답 모델·제공자를 표시한다. 기존 로컬 결과, 입력 추가 고려사항, 개인정보 최소화, 계획 적용·되돌리기와 고릴라 애니메이션을 유지했다.

## 재현과 배포 기준

합성 경로를 실제 기록에 사용하려면 엄격한 ZDR과 무료 가격을 재확인하고 중계 기록 조건, 제공자 약관, 실제 코칭과 계획 요청의 성공을 함께 확인해야 한다. 조건을 갖추면 정확한 모델·리비전·제공자를 승인 목록에 등록한 뒤 앱에서 다시 검증한다. 사용자 실사용 확인 전에는 main에 병합하지 않는다.

## 로컬 빌드와 검증

앱 검증 SHA는 24a6e45d0272b76b996cfc01904751c25bf90538이다. 작업트리는 C:/Users/pki08/.codex/worktrees/ai-plan-integration/WhatYouGottaDo이며 APK와 합성 검증 기록은 C:/Users/pki08/Documents/Codex/2026-12-10/new-chat/outputs/ai-strict-free에 저장했다.

- AI 코치·경로·동의·데이터 축소·계획 저장 관련 로컬 Gradle 단위 테스트 70건을 통과했다. 실패·오류·건너뜀은 각각 0건이었다.
- API 37 Android 에뮬레이터의 320dp, 글꼴 130% 환경에서 계측 9건을 통과했다. 자동/수동 선택, 실사용 제외 및 경로 없음 표시, 동의, 진행 애니메이션과 결과, 계획의 색상 미리보기, 모델 표기, 승인·반영·되돌리기를 포함한다. 합성 모의 응답을 썼다. 첫 계측 실행에서 입력 직후 키보드가 열린 상태의 평가 범위 문구 가시성 검사가 실패했다. 입력 전 범위를 확인하도록 테스트 순서를 조정한 뒤 최종 검증에서 통과했다.
- Debug, AndroidTest, Performance 빌드와 프로토콜 검사 39개가 통과했다. Debug와 Performance는 이전 CI 설치 서명과 동일한 인증서 SHA-256을 확인했다. Performance는 디버그 불가다.

| 로컬 APK | SHA-256 |
|---|---|
| Debug | 55E8064A1F0B2CA80C0629DF93A34B24BA8878471BEDD5D5F00DAB6952E0727F |
| Performance | 241D560E561D01EAB1D0AF6D644676D505416AAD59C510F7FDF8A2B1783AE405 |

## GitHub CI 및 APK 산출물

앱 코드 SHA 24a6e45d0272b76b996cfc01904751c25bf90538에서 GitHub CI가 성공했다. 전체 Debug 단위 테스트 보고서는 2,997건 중 2,972건 성공, 25건 건너뜀, 실패·오류 0건을 기록했다. Release Kotlin 컴파일, 프로토콜 및 기존 CI 검사, Debug와 Performance 조립·서명 확인도 성공했다. [전체 CI 실행](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50496601157)

- [CI Debug APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50496601157/artifacts/17313473650)
- [CI Performance APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50496601157/artifacts/17314176282)
- [CI 단위 테스트 및 검증 산출물](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50496601157/artifacts/17313697951)

이 결과보고서와 registry의 감사 기준 및 알려진 한계만 후속 문서 커밋으로 반영한다. 검증한 앱 코드와 산출물은 위 SHA에 해당한다. 원격 feat/ai-plan-adjustment에만 반영하며 main은 병합하지 않았다. 엄격한 개인정보 보호 조건에서 실사용 가능 경로 확보와 실제 사용자 기기 평가가 남아 있다.
