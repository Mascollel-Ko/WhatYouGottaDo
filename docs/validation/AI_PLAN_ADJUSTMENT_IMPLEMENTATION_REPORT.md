# AI 운동 계획 조율 구현 결과보고서

2026-12-16 KST · WhatYouGottaDo · `feat/ai-plan-adjustment`

## 결과

기록 탭에서 1·2·4주를 선택하면 실제 달력의 다음 28일과 기존 AI Insight 요약을 이용해 조율안을 생성한다. 앱에서 검증하고 계산한 전후 비교를 본 뒤 승인하면 선택 기간에 반영한다. 가장 최근 승인 건을 되돌릴 수 있다. 시작 main은 `9829033d3ca1ad28de32d4108950199bce1c165a`다.

## 기존 코드와 구현 구조

| 구성 | 정본과 구현 |
|---|---|
| 입력 | `AiPlanStore`가 `TrainingRepository.aiInsightSnapshot`의 외부 요약과 `WorkoutDao.entriesWithSetsBetween`의 실제 달력을 읽는다. 프로그램 원본을 기준으로 달력을 재구성하지 않는다. |
| 메타데이터 | 현재 선택 가능 운동 전체, 기존 계획에 필요한 비활성 운동 및 사용자 운동 별칭을 `AiPlanWire`가 정리한다. 근육 역할, 배드민턴 목적·정본 계수, 신체능력, 코어 및 단위만 제공한다. 장비, 관절, 내부 OFI·회복 계수를 제외한다. 자동 캐시 유무와 관계없이 전체를 직접 보내며 파일 저장은 보류했다. |
| 네트워크 | `OpenRouterAiCoach`의 기존 Free 계정·Meta 고정·가격 0·BYOK false·완료 검증을 공유한다. `AiCoachLocalStore`의 Keystore와 별개 전송 동의를 이용한다. 실제 운동 요약과 미래 계획의 처리 제공자 및 목적을 고지한다. |
| 가상 반영 | `AiPlanWire`가 스키마, 완전한 응답 및 요청 ID를 확인한다. `AiPlanSimulation`이 식별자·날짜·확정·단위·의존 묶음을 검증한다. 한 명령의 실패로 같은 묶음은 제외되며 독립 묶음의 실제 변경 비교를 다시 계산한다. 모델의 문장은 실행 명령으로 쓰지 않는다. |
| 승인 | 같은 명령을 최신 계획·진행·권위에서 다시 계산한다. 오래된 미리보기와 중복 승인을 거부하고, 검증한 묶음을 Room의 단일 트랜잭션으로 반영한다. AppMeta의 로컬 이력과 Cloud 리비전도 해당 트랜잭션에 포함한다. |
| Undo | 최신 승인 묶음만 대상으로 삼는다. 변경 당시 행·세트·링크·처방·진행 제안을 저장하고 후속 확정·편집·진행 규칙과 충돌하는지 검사한다. CSV·클라우드·로컬 복원은 이전 Undo를 무효화한다. 이력은 기존 백업 허용 목록에서 제외한다. |
| UI와 계약 | `RecordScreen`의 진입과 `AiPlanDialog`의 동의·기간·비교·승인·되돌리기 UI를 연결했다. `ai-plan/prompt.txt`와 `ai-plan/response.json`, `docs/protocols/insight/AI_PLAN_ADJUSTMENT.md`, registry와 작업 로그에 계약을 기록했다. |

## 기록 단위와 진행 무결성

| 작업 | 저장과 관계 처리 |
|---|---|
| 동일 운동 세트 수 | 유지 세트 ID를 사용한다. 새 세트에는 원처방이 없음을 표시하고 제거한 예정 세트는 원처방을 보존한 상태로 현재 계획에서 제외한다. |
| 중량·반복·시간·휴식 | 현재 처방을 갱신하고 원처방·트랙·사용자 진행 규칙을 유지한다. 실제 확정 수행은 보호한다. 원래 기록의 시·분은 저장 단위인 초로 해석한다. 두 중량 운동은 두 수치를 구분하며, 확신할 수 없는 신규 중량은 교정 필요 상태를 사용한다. |
| 순서 변경 | 기존 달력 표시 정렬을 따르고, 보호 행의 기존 순서값을 바꾸지 않는 범위에서 적용한다. |
| 날짜 이동 | 항목·세션 ID 및 프로그램 연결을 유지하고 승인한 항목만 이동한다. 달력 날짜와 기존 진행 순서가 교차하면 진행에 검토 표시를 붙인다. |
| 삭제 | 대상 미확정 항목과 그 관계를 정리한다. 해당 항목의 링크·원처방·연관 제안은 로컬 조율 이력으로 확인할 수 있다. |
| 교체·추가 | 새 운동은 정확한 stableKey나 요청 별칭으로 식별한다. 별도 항목과 처방으로 저장하고 이전 운동의 증량 이력을 물려주지 않는다. |
| 기존 제안 | 영향받은 대기 제안만 오래된 상태로 갱신하고, 제거한 항목에서 참조가 끊긴 제안은 조율 이력에 보관한다. 승인 전 제안 영향을 알려 준다. |

12주 합성 프로그램을 기존 프로그램 저장·적용 경로에 통과시킨 Room 시험에서는 48개 항목을 배치했다. 이후 28일에 들어온 것은 16개이며 해당 날짜의 항목은 프로그램 적용 링크를 갖는다. 대표 5개 연결 항목과 신규 1개에 대한 6가지 명령이 모두 검증과 저장을 통과했다. 확정한 앞 세션의 `140kg` 실제 세트와 `145kg` 원처방은 유지하고, 다음 계획에만 `142.5kg × 6회 × 4세트`를 반영했는지 검사한다. 같은 생성 계획에서 연결된 운동의 처방·순서·이동·삭제·교체와 독립 추가를 조합하고, 되돌리기 전후의 행·트랙·세트·처방·제안을 비교한다. 다른 시험은 부분 확정 행과 같은 날의 독립 변경, 의존 묶음, 범위 밖 명령, 저장 실패의 전체 취소와 재승인, 복원 경계를 다룬다.

기록 단위나 하중 의미가 정본에 없으면 선택 가능한 운동 목록에는 남겨 두되 확인할 수 없는 처방만 제한한다. 근육·배드민턴 목적·코어·신체능력 비교의 수치는 해당 정본 관계에 연결된 예정 세트 수다. 실제 생리 반응의 예측은 표시하지 않는다.

## 실제 합성 시험과 화면

에뮬레이터의 앱 생산 HTTP 경로에서 과거 요약 Schema 3.0.0, 선택 가능 운동 243개, 미래 28일을 직접 전송했다. 참고 범위는 2026-12-16~2027-01-12, 선택 범위는 2026-12-16~22였다. 과거에는 스쿼트 110kg×5회 RPE 7이 주 1회였고, 미래 첫 날짜에 동일 운동이 각각 4세트씩 겹쳐 있었다.

- 첫 푸시 커밋의 실제 응답은 12월 16일 두 번째 스쿼트 `p2` 삭제를 제안했다. 앱 검산은 예정일 1→1일, 운동 발생 2→1회, 세트 8→4였다. [초기 합성 요청](ai-plan-adjustment/ai-plan-synthetic-request.json) · [초기 실제 응답](ai-plan-adjustment/ai-plan-synthetic-response.json)
- 최종 커밋의 실제 응답은 같은 항목 `p2`를 12월 19일로 옮기는 `MOVE_ITEM`을 제안했다. 앱은 예정일 1→2일, 운동 발생 2→2회, 세트 8→8로 계산했다. 승인 전 DB 상태, 승인 후 날짜 이동, Undo 이후 원상복구를 같은 에뮬레이터 시험에서 비교했다. 320dp·글꼴 130% 화면에서 비교와 승인 버튼을 확인했다. [최종 합성 요청](ai-plan-adjustment/ai-plan-final-request.json) · [최종 실제 응답](ai-plan-adjustment/ai-plan-final-response.json) · [실제 검토 화면](ai-plan-adjustment/ai-plan-320dp-live-final.png)

| 실제 API 항목 | 초기 커밋 | 최종 커밋 |
|---|---:|---:|
| 모델 및 제공자 | Meta Muse Ember 1.1 무료 / Meta | 동일 |
| HTTP 본문 | 129,251바이트 | 129,273바이트 |
| 입력·출력 토큰 | 38,969 · 565 | 38,974 · 735 |
| 비용·BYOK·종료 | USD 0 · false · stop | USD 0 · false · stop |
| 캐시 적중 | 0 | 0 |
| 응답 시간 | 7.022초 | 16.896초 |

같은 기록에서 우발적 중복을 줄인다는 판단은 일치했으며, 두 응답은 삭제와 날짜 분산이라는 서로 다른 실행안을 골랐다. 4주 전체가 입력에 들어갔고 두 답변 모두 변경 대상 1주를 준수했다. 최종 APK의 메인 활동을 실행해 하단 기록 탭에서 AI 계획 조율을 열고 1·2·4주 선택지와 평가 버튼을 별도로 확인했다. [기록 탭 실제 진입](ai-plan-adjustment/ai-plan-product-entry.png) · [실제 Android 로그](ai-plan-adjustment/android-live-final.log) · [고정 응답 UI 회귀 로그](ai-plan-adjustment/android-ui-final.log) · [OpenRouter 제공자 계약](https://openrouter.ai/docs/guides/routing/provider-selection)

## 검증 기록

- 최종 커밋 `33747f0427d80e5aca45d36af03865e01ef2080d`을 `origin/feat/ai-plan-adjustment`에 푸시했다. 원격 `main`은 `9829033d3ca1ad28de32d4108950199bce1c165a`, 구현 검증 시점의 작업 트리는 깨끗했다. [새 브랜치](https://github.com/Mascollel-Ko/WhatYouGottaDo/tree/feat/ai-plan-adjustment) · [온라인 Android CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49658328651)
- 최종 관련 Gradle 47건 성공, 실패·오류·건너뜀 0. 새 Room/계약 7건과 기존 AI 정책 12건, 달력 17건, 진행 저장 11건이다. `compileDebugKotlin`, `compileDebugAndroidTestKotlin`, `assembleDebug` 및 프로토콜 39개 검사도 성공했다.
- 로컬 전체 스위트 첫 실행은 Windows Robolectric 네이티브 DLL 충돌로 중단됐다. 생성된 XML은 1,743건, 실패 1건, 건너뜀 3건이다. 실패 1건은 화면 표시 순서를 생성순 DAO 결과로 검증한 새 테스트였고, 실제 기록 화면 정렬을 사용하도록 수정한 후 관련 테스트를 통과했다. 프로세스를 분리해 첫 푸시 커밋에서 전체 스위트를 다시 실행했고, 2,976건 중 2,951건 성공·25건 건너뜀·실패 0건이었다.
- 최종 SHA에서도 분리된 로컬 전체 스위트 445개를 실행했다. 총 2,978건 중 2,953건이 통과했고, 25건을 건너뛰었으며 실패와 오류는 각각 0건이다. Gradle 실행은 8분 38초였다.
- 동일 SHA의 GitHub Android CI가 성공했다. 전체 Debug 단위 테스트, release Kotlin 컴파일, Debug와 최적화 Performance APK 조립 및 서명 검사를 통과했다. [GitHub CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49658328651) · [CI Debug APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49658328651/artifacts/16937845747) · [CI Performance APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49658328651/artifacts/16937502743) · [CI 테스트 결과](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49658328651/artifacts/16936729133)
- 에뮬레이터에서 고정 응답 UI와 초기·최종 실제 무료 HTTP 검증이 성공했다. 마지막 항목을 삭제한 후 정리된 진행 세션을 복구하고, 조율한 운동을 실제 확정했을 때 다음 증량 제안이 확정된 142.5kg을 기준으로 생성되는 것을 최종 Room 테스트에서 확인했다.
- 로컬 Debug APK SHA-256은 `BFA327A4016C6359326201F0BA9F87CF026E3D9F9A91BED19BFBC0567BF9B32A`다. 로컬 서명 산출물이며, 사용자 기기의 기존 설치 서명과 다를 수 있다.

## 제한

부분 확정 행의 남은 세트 수정은 보류했다. 운동 모드가 뒷받침하지 못하는 거리·층수 처방은 저장 경로에서 제한한다. 신규 운동을 기존 진행 세션에 자동으로 편입하지 않는다. 이번 실제 호출은 같은 1주 합성 사례의 초기·최종 검증 2회이고 2·4주와 복합 판단의 모델 시험은 Phase 0.1의 별도 결과다. 새 앱 OAuth의 실제 사용자 로그인, 실제 개인 기록 및 장기 증량 결과는 개발 시험에 포함되지 않았다.
