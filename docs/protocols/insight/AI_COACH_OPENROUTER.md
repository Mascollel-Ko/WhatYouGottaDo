# AI 코치 계정 연결 및 평가 요청

| 항목 | 값 |
|---|---|
| Protocol ID | `AI-COACH-OPENROUTER` |
| Protocol version | `1.6.0` |
| Status | `ACTIVE` |
| Implementation status | `PARTIALLY_IMPLEMENTED` |
| Implemented from app version | `v0.5.1.5` |
| Last audited commit | `27f3a411902aaadaae850da915b1c376aac7d1ec` |
| Evidence profile | `PRODUCT_POLICY`, `ENGINEERING_HEURISTIC` |
| Supersedes | 없음 |

## 1. 일반 사용자용 요약

분석 탭에서 운동 기록에 대한 코칭을 요청하거나 지난 평가를 확인할 수 있다. 최초 요청에는 개인 OpenRouter 계정과 별도의 운동 요약 전송 동의가 필요하다. 현재 고정 경로는 Gemma 4 31B와 Google AI Studio다. 저장된 평가는 열 수 있으며 개인 기록 전송은 이 무료 경로의 적용 약관 확인 전까지 차단한다.

## 2. 목적

운동 기록과 분석 지표를 바탕으로 현재 훈련의 효과와 다음 훈련의 적용 조건을 설명한다.

## 3. 적용 범위

사용자 선택지는 종합, 배드민턴 중심, 근력운동 중심이다. 피로도·연결조직·계획 수행은 모든 선택지에서 함께 참고한다. 기존에 생성된 해당 범위 결과의 레이블과 본문은 읽을 수 있다.

## 4. 비적용 범위

기존 Google 로그인, 운동 분석, 운동 기록, B-Coach 및 운동 처방 저장에는 코칭 결과를 적용하지 않는다.

## 5. 용어

PKCE는 OAuth 인증 코드와 연결을 시작한 기기를 묶는다. ZDR은 모델 제공자에 대한 보존 제한이다. OpenRouter 자체의 처리 정책은 서비스 개인정보 문서에서 확인한다.

## 6. 입력 데이터

[AI Insight 데이터 계약](AI_INSIGHT_DATA_CONTRACT.md)의 Schema 3.0.0 외부 전송용 요약만 사용한다. 종합은 Compact를 우선하고 필요 시 Standard를 사용한다. 중심형은 기존 48KB 내에서 Standard 16주를 우선하고, 필요한 경우 같은 상한 내에서 Compact를 시도한다. 배드민턴 중심은 연습·레슨, 실측, 목적별 근거, 관련 근력 운동과 근력 부하 요약을 남긴다. 근력운동 중심은 실제 근력 세트와 근육별·강도·볼륨·효율 추세 및 추정 근력을 우선하고 배드민턴 시간과 가중 부하를 함께 보낸다. 중심형 모두 OFI·연결조직·계획 참고자료를 보낸다. 내부 분석 범위와 수치 계약은 유지한다. 확정 기록이 없으면 입력을 전송하지 않는다. 추가로 허용된 최상위 필드, 개인정보 키, 인증정보 패턴, UTF-8 크기와 fingerprint를 검사한다.

## 7. 계산 또는 분류 계약

사용자가 요청 버튼을 누른 뒤 동의와 데이터 전송 허용 조건을 검사한다. 공통 모델 정책은 검토된 단일 리비전 `google/gemma-4-31b-it-20260402`와 모델 ID `google/gemma-4-31b-it:free`, 제공자 `google-ai-studio`를 지정한다. `/key`에서 Free 플랜과 남은 무료 한도를 확인한다. 현재 모델과 제공자 목록에서 리비전, 단일 확정 경로, 가격 0, 종료 시점, JSON 출력 지원과 토큰 한도를 확인한다. 입력에는 요약과 프롬프트 전체가 들어가며, UTF-8 요청 크기를 보수적 입력 한도로 검사하고 출력 4,096토큰을 확보한다. 경로가 감당할 수 없는 요청은 중단한다. [OpenRouter endpoint 목록](https://openrouter.ai/api/v1/models/google/gemma-4-31b-it:free/endpoints) · [모델 계약](https://openrouter.ai/google/gemma-4-31b-it:free)

요청은 `provider.only=["google-ai-studio"]`, `allow_fallbacks=false`, `require_parameters=true`와 가격 상한 0을 사용한다. 앱은 계정의 데이터 수집 제한과 ZDR을 완화하는 값을 추가하지 않는다. Gemma의 JSON 객체 모드에는 서버 스키마 강제가 없으므로 출력 구조를 프롬프트로 제공하고 앱에서 해석한다. 응답의 모델·제공자, 정상 종료, 비용 0과 BYOK 미사용을 확인한다. 비용 또는 BYOK가 누락되면 같은 생성 ID의 `/generation`에서 `total_cost=0` 및 `is_byok=false`를 확인한다. 응답에서 확인된 유료 또는 BYOK를 메타데이터로 덮어쓰지 않는다. [생성 메타데이터 계약](https://openrouter.ai/docs/api/api-reference/generations/get-generation) · [라우팅 정책](https://openrouter.ai/docs/guides/routing/provider-selection)


계정은 시스템 브라우저의 OpenRouter OAuth 화면에서 연결한다. S256 verifier와 일회용 state는 기기 메모리에서만 유지한다. 앱이 임시 IPv4 루프백 포트에서 콜백을 받으며 HTTP Host, 경로, 중복 매개변수와 별도로 전달한 state를 검사한다. 콜백 주소의 고정 `wygd=1` 표지는 쿼리 보존을 확인하는 진단값이다. 이 표지는 state 검증을 대신하지 않는다. 검증된 코드를 한 번 소비해 키로 교환한다. 앱 복귀 링크는 화면만 이동시킨다. 사용자가 먼저 돌아오면 키 발급 및 저장 진행을 표시하고, 암호화해 저장한 키를 다시 읽었을 때 연결을 완료한다.

## 8. 집계 방식

계정의 OpenRouter 무료 호출 한도를 적용한다. `GET /api/v1/key` 응답의 `free_model_daily_requests`에 있는 `limit`, `used`, `remaining`을 UTC 일자 기준으로 표시한다. 여러 앱이나 키에서 한 호출도 동일한 계정 집계에 반영될 수 있다. 연결 후, 화면 복귀 및 평가 후 이 메타데이터를 갱신하며 카운터가 없으면 무료 모델 사용 상태를 표시한다. 평가 직전 조회로 남은 무료 호출이 0임을 확인하면 전송 전에 중단한다. 업데이트 전의 로컬 횟수는 읽지 않는다. [OpenRouter 사용량과 한도](https://openrouter.ai/docs/api/reference/limits)

## 9. 출력과 UI 해석

분석 탭 상단 카드에 확인 가능한 무료 한도·사용·잔여 요청 수와 계정 연결, 평가 결과를 표시한다. 실제 취합과 생성 요청의 두 단계에서 원본 6프레임 GIF를 반복한다. 시스템 애니메이션 비활성화 설정에서는 접근성 대체 표시를 제공한다. 결과는 기존 데이터 변경 신호를 사용해 과거 기록 기준임을 표시한다. 새 응답은 진단과 개선의 글머리표 목록으로 그리며 기존 문단형 결과도 열 수 있다.

## 10. 예외 및 fallback

오류 원인을 인증, 개인정보 조건 미충족, 무료 경로 미사용, 요청 제한, 네트워크, 입력·응답·저장 오류로 구분한다. HTTP 429의 제한 출처를 일일 무료 한도, 분당 무료 한도, 제공자 혼잡으로 구분한다. 명시된 원인이 없으면 일반 요청 제한으로 표시한다. 서버가 제공한 `X-RateLimit-Reset` 및 `Retry-After`를 재시도 가능 시각으로 표시한다. 자동 재시도나 유료 전환은 없다. [OpenRouter 제한 응답](https://openrouter.ai/blog/tutorials/llm-api-rate-limits/) 실패 후에도 이전 평가를 열 수 있다.

별도의 평가 진단에는 취합 결과 및 UTF-8 크기, 전송 시작, HTTP 상태, 검증된 모델·제공자, 확인용 생성 ID, 종료 상태, 본문 추출, 저장 및 카드 표시를 기록한다. 진단은 최근 요청에 대해 앱 메모리에서만 유지하며 운동 요약, 코칭 본문, API 오류 본문 및 인증 정보를 포함하지 않는다.

계정 연결 진단에는 인증 단계, 확인된 HTTP 상태, 고정 오류 및 네트워크 분류만 표시한다. 원본 인증 URL, state, 코드, verifier, 키, 서버 오류 본문은 기록하지 않는다. 키 교환의 HTTP 거절은 인터넷 연결 실패로 분류하지 않는다. OpenRouter가 코드와 verifier를 구별하지 않는 거절을 보내면 앱에서도 둘을 구별하지 않는다. [OpenRouter 키 교환 오류](https://openrouter.ai/docs/guides/overview/auth/oauth#error-codes)

OpenRouter의 제공자 가격 상한은 사용자가 별도로 연동한 제공자 키(BYOK)의 외부 청구를 제한할 수 없다. OpenRouter 문서에서 BYOK를 지원하지 않는 Free 플랜이 확인된 경우에만 이 경로를 허용한다. [OpenRouter 플랜](https://openrouter.ai/pricing) · [BYOK 동작](https://openrouter.ai/docs/guides/overview/auth/byok)

## 11. 개인화 또는 보정

공통 프롬프트, 선택한 분석 영역, 출력 프롬프트를 결합하고 앱의 응답 언어를 적용한다. 사용자가 근비대를 주 목표로 명시한 종합·근력 평가에 근비대 보조 모듈을 추가한다. 운동 목표와 기존 앱 분석 결과는 외부 전송용 요약에 있는 값만 참조한다.

## 12. 연구 근거

기존 지표 정의와 해석 범위는 [데이터 계약](AI_INSIGHT_DATA_CONTRACT.md)을 따른다. 코칭 출력은 훈련에 대한 참고 의견이다.

## 13. 제품 정책 및 휴리스틱

키는 Android Keystore AES-GCM으로 보호하여 Android 백업 대상에서 제외된 앱 전용 경로에 둔다. 동의와 마지막 결과도 이 경로에 로컬 저장한다. 사용량은 앱 메모리에 표시용으로 유지한다. 연결을 해제하면 로컬 키와 동의를 삭제한다. 계정에서 발급한 키를 폐기하려면 OpenRouter 키 관리 화면을 사용한다. 동의를 철회하거나 저장된 평가를 삭제할 수 있다.

Google 동의 버전은 `openrouter-google-ai-studio-v1`이다. 이전 Meta 동의는 승계하지 않으며 분석과 계획 조율은 서로 별도로 동의한다. OpenRouter는 Google AI Studio에 55일 보존을 표시하고, OpenRouter 인증을 쓰는 활성 공개 endpoint가 입력과 출력을 학습에 쓰지 않는다고 안내한다. Google의 직접 무료 서비스는 개인·민감·기밀 정보 입력을 제한한다. 공개 자료만으로 정확히 이 Google AI Studio의 Gemma 무료 경로가 앱의 개인 운동 요약과 계획을 받도록 허용하는지, 보존·처리 지역이 해당 endpoint에 어떻게 적용되는지 확인할 수 없다. 개인 운동 데이터 전송 필수 조건을 미충족으로 두며 내부 Debug 기기의 합성 시험만 별도로 허용한다. OpenRouter의 본문 처리에는 계정 설정과 개인정보 처리방침이 적용된다. [제공자 정책](https://openrouter.ai/provider/google-ai-studio) · [공개 보존 목록](https://openrouter.ai/providers) · [Google 직접 이용 약관](https://ai.google.dev/gemini-api/terms#data-use-unpaid) · [OpenRouter 데이터 처리](https://openrouter.ai/privacy)


결과에는 `diagnosis`와 `improvement` 문자열 배열, 생성 일시, 범위, 기준 날짜, 모델·제공자, 프롬프트·엔진 버전, 입력 fingerprint 및 응답 검증 버전을 저장한다. 응답 검증 `completed-coaching-v3`는 정상 종료한 무료 응답에서 사용 가능한 항목을 읽는다. 각 영역의 3~6개 항목은 권장 범위다. 항목 순서와 줄바꿈을 유지하며 여분의 필드나 빈 항목을 허용한다. 문자열로만 온 영역은 하나의 항목으로 표시한다. 이전의 `insight` 문단은 원래 형태로 표시하고 저장 형식도 읽는다. 표시할 내용이 없거나 서비스 오류 및 출력 잘림이 발생하면 유형별 메시지를 표시한다.

## 14. 알려진 한계

Free 플랜 또는 검토한 리비전·가격이 확인되지 않으면 전송 전에 중단한다. 무료 경로 및 제공자의 정책은 바뀔 수 있다. 제공자나 보존 조건을 바꾸는 경우 동의 버전과 고지를 갱신한다. 인증 중 앱 프로세스가 종료되면 새 연결을 시작해야 한다. 외부 도메인과 검증된 Android App Links는 등록되어 있지 않다. 응답 검증은 문장 전체의 사실관계나 코칭 품질을 증명하지 않는다.

## 15. 현재 구현 상태

계정 연결과 결과 열람, 동의 버전 관리, 로컬 키 및 OpenRouter 계정 사용량을 지원한다. 개인 운동 기록의 생성 전송은 차단 상태다. Debug 합성 검증은 동일한 Gemma HTTP 및 응답 처리 경로를 사용한다.

## 16. 구현 위치

`app/src/main/java/com/training/trackplanner/analysis/coach/`에 UI, 상태, OAuth, 전송 및 저장을 둔다. 공통 허용 모델과 개인정보 승인 경계는 `AiCoachModelPolicy.kt`에 둔다. 분석 탭은 `AnalysisScreen.kt`, 앱 복귀는 `AiCoachReturnActivity.kt`와 `MainActivity.kt`에 연결된다.

## 17. 검증 테스트

`AiCoachPolicyTest`, `AiCoachControllerTest`에서 콜백·전송 계약·개인정보·동의 철회·비용·본문 추출·계정 사용량·429 분류·상태를 검증한다. `AiCoachUiTest`는 동의 고지, 카드와 단계 표시, 애니메이션 및 Android Keystore 저장을 검증한다. `AiCoachLiveDeviceTest`는 명시적으로 실행할 때 Android의 합성 기록, 정본 요약, 실제 OpenRouter 무료 호출, 저장 및 코칭 카드 표시를 검증한다. 실제 사용자 기기의 최종 표시 확인은 별도로 진행한다.

## 18. 권위 자산

`app/src/main/assets/ai-coach/`에 프롬프트 `ai-coach-focused-1.0`의 공통·세 평가 영역·출력 및 근비대 보조 모듈을 둔다. `app/src/main/res/raw/ai_coach_gorilla_loading.gif`는 사용자 제공 원본이다.

## 19. 관련 문서

[OpenRouter OAuth PKCE](https://openrouter.ai/docs/guides/overview/auth/oauth), [라우팅 정책](https://openrouter.ai/docs/guides/routing/provider-selection), [ZDR 정책](https://openrouter.ai/docs/guides/features/zdr), [BYOK 정책](https://openrouter.ai/docs/guides/overview/auth/byok), [개인정보 처리 정책](https://openrouter.ai/privacy), [서비스 약관](https://openrouter.ai/terms).

## 20. 변경 이력

`1.0.0` Phase 4·5 계정 연결, 분석 탭 카드 및 무료 전송 조건을 추가했다.

`1.1.0` 최초 동의 후 제한적 보존 조건의 Meta 무료 경로를 활성화했다.

앱 복귀 중 키 교환 진행 표시, 저장 후 키 재조회, 비밀정보를 제외한 연결 진단을 추가했다.

`1.2.0` 코칭 출력 계약을 간소화하고 무료 응답 검증, 평가 진단 및 전송 전 횟수 차감 조건을 명시했다.

`1.3.0` OpenRouter 계정 무료 사용량 표시로 전환하고 HTTP 429의 유형과 제공된 초기화 시각을 보여준다.

`1.4.0` 공통·영역 프롬프트를 정리하고 진단·개선 목록으로 응답을 구조화했다. 기존 문단형 결과를 계속 지원한다.

`1.5.0` UI 선택지를 세 가지로 줄이고 내부 데이터 요청과 초점 우선순위를 분리했다. 비교 창과 실제 관측일의 해석을 프롬프트에 명시했다.

`1.6.0` Gemma 무료 단일 경로로 전환하고 JSON 객체 모드, 종료일·용량 확인 및 Google 동의 격리를 적용했다. 개인 기록 전송은 약관 확인까지 차단한다.
