# Gemma 계정 경로 진단 APK

## 휴대폰에서 확인하는 순서

1. 기존 앱 위에 진단용 Debug APK를 설치한다. 패키지와 기존 CI 배포 인증서가 같아야 기존 운동 기록과 OpenRouter 키가 유지된다.
2. **분석 → AI 운동 평가받기 → OpenRouter 계정 연결**에서 기존 OpenRouter 계정에 연결된 Google 로그인을 선택한다. 이미 연결돼 있으면 저장된 키를 먼저 확인할 수 있다. 앱의 Google 로그인과 브라우저의 OpenRouter 로그인은 별개다.
3. 분석 탭 AI 코치 카드 아래에서 **OpenRouter 합성 진단 → 연결·무료 잔여량 확인**을 누른다. OpenRouter 인증, Free 플랜, 계정의 잔여 횟수 및 개발용 키와의 대조가 표시된다.
4. **짧은 합성 요청**과 **압축된 28일 합성 계획 요청**을 차례대로 누른다. 분당 한도와 구분하려면 요청 사이에 적어도 1분을 두고, 서버가 재시도 시각을 제공하면 그 시각을 따른다.
5. 각각 **진단 결과 복사**로 결과를 가져올 수 있다. 화면에는 HTTP 상태와 오류 발생 경로, 제공자, 제한 코드와 재시도 정보, 반환된 모델·토큰·비용이 표시된다. HTTP 오류 JSON에서는 인증정보와 식별자, 요청 본문을 가린다.

## 계정 확인 근거

이전 실제 사용자 검증에서 OpenRouter 브라우저 승인 후 앱 복귀, 콜백 수신·검증, HTTP 200 키 교환, Keystore 저장 후 재조회 및 연결 표시를 사용자가 확인했다. 이번 APK는 그 인증과 저장 경로를 사용한다. Worktree에서 접근 가능한 기기는 에뮬레이터이므로 사용자 휴대폰의 저장 키를 조회할 수 없다. [기존 앱 OAuth 흐름](../protocols/insight/AI_COACH_OPENROUTER.md) · [OpenRouter OAuth PKCE](https://openrouter.ai/docs/guides/overview/auth/oauth)

기존 개발용 키는 OpenRouter Free 플랜이며, 초기 조회에서 50회 중 49회가 남았다. `GET /key`가 제공하는 `creator_user_id`를 일회성 빌드 비교값으로 만들어 사용한다. APK에는 비교용 해시와 임의 값만 들어간다. 키나 발급 계정 ID는 출력하지 않는다. 휴대폰에 저장된 OAuth 키의 발급 계정과 일치하는지는 사용자가 연결한 기기의 진단 결과로 확인할 수 있다. 개인 키도 워크스페이스에 속할 수 있다. 발급자 일치 여부와 실제 할당량은 각각 확인하며, 조직 키는 개인 할당량과 비교하지 않는다. [OpenRouter 현재 키 계약](https://openrouter.ai/docs/api/api-reference/api-keys/get-current-api-key)

## 경로별 차이

| 경로 | 인증 및 확인 범위 |
|---|---|
| OpenRouter 개발 실험 키 | 사용자 키 파일을 로컬 프로세스에서 읽는다. 같은 두 합성 요청에 Free 플랜과 모델·제공자·가격을 확인한다. |
| 사용자 Google 로그인 + OpenRouter OAuth | 휴대폰이 저장한 OpenRouter 키를 사용한다. 실제 운동 기록과 앱 데이터베이스를 읽지 않고, Debug APK의 두 고정 합성 자료만 전송한다. SHA-256이 일치할 때만 고정 자료를 사용한다. |
| Google AI Studio 직접 | Google Cloud 프로젝트의 Gemini API 키로 `gemma-4-31b-it`을 호출하는 별도 경로다. 공식 가격표의 Gemma 4 무료 계층 입출력은 무료이며 할당량은 키별이 아닌 프로젝트별로 적용된다. 별도의 무료 프로젝트와 키가 필요하다. 제품 연결 방식은 그대로이며 직접 호출은 조사까지만 진행했다. [Gemma 직접 API](https://gemma.ai/deployment/gemini-api/) · [가격표](https://ai.google.dev/gemini-api/docs/pricing#gemma-4) · [프로젝트 할당량](https://ai.google.dev/gemini-api/docs/rate-limits) |

인증 확인은 `GET /key` 단계에서 수행한다. 그 단계가 성공한 뒤 생성 요청에서 HTTP 429와 `upstream_provider_shared_pool`이 나오면 제공자 공유 한도로 기록한다. `openrouter_free_tier_daily`와 `openrouter_free_tier_per_minute`는 OpenRouter 계정 한도다. 제공자 이름이나 청구 정보가 실패 응답에 없으면 화면에서 미확인으로 남는다. [OpenRouter 429 분류](https://openrouter.ai/blog/llm-api-rate-limits/)

기존 Gemma 무료 모델·Google AI Studio 단일 경로, Free 계정·가격 0 사전 확인과 비용·BYOK 검증을 공유한다. 진단은 제품의 개인 데이터 승인 경계를 바꾸지 않는다. 유료 경로 전환과 자동 재시도를 사용하지 않는다. [기존 압축 실험](AI_PLAN_COMPRESSION_GEMMA_REPORT.md)
