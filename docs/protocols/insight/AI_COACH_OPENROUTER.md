# AI 코치 계정 연결 및 평가 요청

| 항목 | 값 |
|---|---|
| Protocol ID | `AI-COACH-OPENROUTER` |
| Protocol version | `1.0.0` |
| Status | `ACTIVE` |
| Implementation status | `PARTIALLY_IMPLEMENTED` |
| Implemented from app version | `v0.5.1.5` |
| Last audited commit | `b491f815b6792c1b52d821e83b4a36d28ecc951d` |
| Evidence profile | `PRODUCT_POLICY`, `ENGINEERING_HEURISTIC` |
| Supersedes | 없음 |

## 1. 일반 사용자용 요약

분석 탭에서 운동 기록에 대한 코칭을 요청하거나 지난 평가를 확인할 수 있다. 연결에는 개인 OpenRouter 계정이 필요하다. 승인된 무료 제공 경로가 확인돼야 운동 기록을 보낼 수 있다.

## 2. 목적

운동 기록과 분석 지표를 바탕으로 현재 훈련의 효과와 다음 훈련의 적용 조건을 설명한다.

## 3. 적용 범위

분석 탭의 종합, 근력, 배드민턴, 피로도, 연결조직, 계획 수행을 지원한다. 각 평가의 날짜와 시간대는 요청 시 기기 설정을 따른다.

## 4. 비적용 범위

기존 Google 로그인, 운동 분석, 운동 기록, B-Coach 및 운동 처방 저장에는 코칭 결과를 적용하지 않는다.

## 5. 용어

PKCE는 OAuth 인증 코드와 연결을 시작한 기기를 묶는다. ZDR은 모델 제공자에 대한 보존 제한이다. OpenRouter 자체의 처리 정책은 서비스 개인정보 문서에서 확인한다.

## 6. 입력 데이터

[AI Insight 데이터 계약](AI_INSIGHT_DATA_CONTRACT.md)의 Schema 3.0.0 외부 전송용 요약만 사용한다. Compact를 만들 수 없을 때만 Standard를 시도한다. 확정 기록이 없으면 입력을 전송하지 않는다. 추가로 허용된 최상위 필드, 개인정보 키, 인증정보 패턴, UTF-8 크기와 fingerprint를 검사한다.

## 7. 계산 또는 분류 계약

사용자가 요청 버튼을 누르고 동의한 뒤, 무료·보존 조건을 점검한다. 통과하면 취합을 시작하고 한 번만 전송한다. 심사한 경로만 허용하며, 모델 리비전과 단일 제공자를 고정한다. 현재 목록에서 입력·출력·요청 가격, 정확한 ZDR 행, 안전 목적 보존 제외, 제공자 상태와 응답 형식을 확인한다. 요청은 `zdr=true`, `data_collection=deny`, `allow_fallbacks=false`와 모든 지원 가격 상한 0을 지정한다. 응답의 비용 0, BYOK 여부, 모델, 제공자와 종료 이유도 확인한다.

계정은 시스템 브라우저의 OpenRouter OAuth 화면에서 연결한다. S256 verifier와 일회용 state는 기기 메모리에서만 유지한다. 앱이 10분 동안 임시 IPv4 루프백 포트에서 callback을 받으며 HTTP Host, 경로, 매개변수, state를 검사한다. 허용한 콜백을 한 번만 소비해 키로 교환한다. 브라우저의 앱 복귀 링크에는 인증정보를 넣지 않는다.

## 8. 집계 방식

현지 날짜별로 앱에서 2회까지 허용한다. 전송 시작 직전에 원자적으로 예약한다. 전송 여부가 불확실해진 경우 예약을 유지한다. 연결 취소, 사전 검증 실패, 단순 조회, 취합 중 취소에는 차감하지 않는다. 앱 재실행과 계정 재연결 후에도 제한을 유지한다.

## 9. 출력과 UI 해석

분석 탭 상단 카드에 남은 횟수, 계정 연결과 평가 결과를 표시한다. 실제 취합과 생성 요청의 두 단계에서 원본 6프레임 GIF를 반복한다. 시스템 애니메이션 비활성화 설정에서는 접근성 대체 표시를 제공한다. 결과는 기존 데이터 변경 신호를 사용해 과거 기록 기준임을 표시한다.

## 10. 예외 및 fallback

오류 원인을 인증, 개인정보 조건 미충족, 무료 경로 미사용, 요청 제한, 네트워크, 입력·응답·저장 오류로 구분한다. 자동 재시도나 유료 전환은 없다. 실패 후에도 이전 평가를 열 수 있다.

## 11. 개인화 또는 보정

앱의 분석 범위 및 응답 언어를 프롬프트에 적용한다. 운동 목표와 기존 앱 분석 결과는 외부 전송용 요약에 있는 값만 참조한다.

## 12. 연구 근거

기존 지표 정의와 해석 범위는 [데이터 계약](AI_INSIGHT_DATA_CONTRACT.md)을 따른다. 코칭 출력은 훈련에 대한 참고 의견이다.

## 13. 제품 정책 및 휴리스틱

키는 Android Keystore AES-GCM으로 보호하여 Android 백업 대상에서 제외된 앱 전용 경로에 둔다. 동의, 횟수와 마지막 결과도 이 경로에 로컬 저장한다. 연결을 해제하면 로컬 키와 동의를 삭제한다. 계정에서 발급한 키를 폐기하려면 OpenRouter 키 관리 화면을 사용한다. 동의를 철회하거나 저장된 평가를 삭제할 수 있다.

결과에는 본문, 생성 일시, 범위, 기준 날짜, 모델·제공자, 프롬프트·엔진 버전, 입력 fingerprint 및 응답 검증 버전을 저장한다. 응답 검증 `json-pointer-literals-v1`은 주요 근거 위치, 인용 숫자와 일부 기간 증감 방향을 검사한다. 미래 훈련 제안의 숫자는 이 근거 검사에서 제외한다.

## 14. 알려진 한계

이번 확인 시점에는 비용 0, 비-BYOK, 안전 목적 보존 제외를 모두 입증한 경로가 없다. 허용 목록이 비어 있는 동안 본문 생성 전송은 차단된다. 실험에서 쓴 Meta 무료 제공 경로는 합성 데이터 전용이다. 외부 도메인과 검증된 Android App Links는 등록되어 있지 않다. 인증 중 앱 프로세스가 종료되면 새 연결을 시작해야 한다. 응답 검증은 문장 전체의 사실관계나 코칭 품질을 증명하지 않는다.

## 15. 현재 구현 상태

계정 연결, 안전한 저장, 동의, 요청 차단, 횟수 제한, 취합 및 생성 단계, 응답 및 결과 처리 흐름이 앱에 구현되어 있다. 공개된 실제 사용자 전송 경로와 실제 계정 승인 확인은 14절을 따른다.

## 16. 구현 위치

`app/src/main/java/com/training/trackplanner/analysis/coach/`에 UI, 상태, OAuth, 전송 및 저장을 둔다. 분석 탭은 `AnalysisScreen.kt`, 앱 복귀는 `AiCoachReturnActivity.kt`와 `MainActivity.kt`에 연결된다.

## 17. 검증 테스트

`AiCoachPolicyTest`, `AiCoachControllerTest`에서 콜백·전송 계약·개인정보·사실 근거·로컬 횟수·상태를 검증한다. `AiCoachUiTest`는 큰 글자에서 카드와 단계 표시, 애니메이션 및 Android Keystore 저장을 검증한다.

## 18. 권위 자산

`app/src/main/assets/ai-coach/`에 프롬프트 `ai-coach-active-staged-1.0`의 활성 코칭 실험 모듈을 고정한다. `app/src/main/res/raw/ai_coach_gorilla_loading.gif`는 사용자 제공 원본이다.

## 19. 관련 문서

[OpenRouter OAuth PKCE](https://openrouter.ai/docs/guides/overview/auth/oauth), [라우팅 정책](https://openrouter.ai/docs/guides/routing/provider-selection), [ZDR 정책](https://openrouter.ai/docs/guides/features/zdr), [BYOK 정책](https://openrouter.ai/docs/guides/overview/auth/byok), [개인정보 처리 정책](https://openrouter.ai/privacy), [서비스 약관](https://openrouter.ai/terms).

## 20. 변경 이력

`1.0.0` Phase 4·5 계정 연결, 분석 탭 카드 및 무료 전송 조건을 추가했다.
