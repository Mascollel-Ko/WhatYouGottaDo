# OpenRouter 무료 AI 모델 선택 검증

## 작업 기준

로컬 시작 SHA는 `51e0804f4e5850d3167c54c71a4f835bdccf7f70`이고, 시작 시점 원격 작업 브랜치는 `f1ef7dddf03b1484a250e31e57624642591f45ef`였다. 기준 main은 `9829033d3ca1ad28de32d4108950199bce1c165a`다. 작업 브랜치는 `feat/ai-plan-adjustment`다.

## 구현

- 분석과 기록에서 같은 OpenRouter 무료 모델 선택을 사용한다. 기존 개인 OpenRouter 키로 목록을 조회하며 사용자가 모델·제공자를 직접 선택한다. 선택 변경에 재로그인이 필요하지 않다.
- 목록을 여는 시점, 앱에 다시 돌아오는 시점 및 새로고침 버튼으로 메타데이터를 조회한다. 짧은 시험과 전체 합성 계획 시험은 각각 버튼을 눌렀을 때만 실행한다. 남은 호출 수는 OpenRouter 계정이 응답한 값으로 표시한다.
- 요청 직전에 공개 목록, 계정별 목록, 모델별 endpoint, 계정 무료 사용 상태를 확인한다. 특정 제공자와 일치하는 단일 경로에만 전송하고 가격 상한 0과 fallback 차단을 적용한다. 완료된 결과의 모델·제공자·비용·BYOK도 확인한다.
- 원본, 사전·프로파일, 열 단위, 최종 무손실 형식의 합성 시험을 제공한다. 실제 계획의 전송 형식은 기존 계약을 사용한다. 합성 시험은 운동 기록을 조회하거나 계획을 저장하지 않는다.
- 모델과 리비전, 제공자 경로, 개인정보 조건 버전에 동의를 묶는다. 기존 Meta와 Google의 동의는 새 경로에 승계하지 않는다. 이번 조사에서 개인 운동 기록 전송을 승인할 수 있는 경로는 확인되지 않았다. 계획 저장, 확정 운동, 진행 트랙과 증량 계산은 기존 계약의 적용을 받는다.

## 후보와 데이터 처리

2026-12-16 공개 목록과 실험 계정 목록을 조회했다. 아래 문맥 및 출력은 제공자 광고값이며 앱 출력 상한은 4,096토큰이다. 가격은 각 행의 endpoint 가격이다. 이외의 제공자나 계정에서는 결과가 달라질 수 있다. [모델 목록](https://openrouter.ai/api/v1/models) · [제공자 설정](https://openrouter.ai/docs/guides/routing/provider-selection) · [플랜과 BYOK](https://openrouter.ai/pricing)

| 모델 | 제공자 태그 | 입력·출력 | 문맥 / 최대 출력 | JSON·가용성 |
|---|---|---|---:|---|
| `google/gemma-4-31b-it:free` | `google-ai-studio` | $0 / $0 | 262,144 / 32,768 | 객체, 합성 요청 HTTP 429 |
| `google/gemma-4-26b-a4b-it:free` | `google-ai-studio` | $0 / $0 | 262,144 / 32,768 | 객체, 합성 요청 HTTP 429 |
| `z-ai/glm-5.3:free` | `decart/fp4` | $0 / $0 | 1,048,576 / 943,718 | Schema, 합성 요청 HTTP 429 |
| `nvidia/nemotron-3.5-super-vl:free` | `nvidia` | $0 / $0 | 1,000,000 / 131,072 | Schema, 짧은 연결 및 전체 합성 입력 응답 확보 |
| `liquid/lfm-3-1.7b:free` | `liquid` | $0 / $0 | 262,144 / 8,192 | Schema, 짧은 연결 및 일부 전체 합성 입력 응답 확보 |
| `recursive/flint-v1.1:free` | `recursive/bf16` | $0 / $0 | 262,144 / 235,929 | 객체, 활성 상태 미확인으로 제외 |
| `nvidia/nemotron-3-ultra-550b-a55b:free` | `nvidia` | $0 / $0 | 1,000,000 / 65,536 | 필요한 JSON 지원 미확인 |
| `nvidia/nemotron-3.5-lightning:free` | `nvidia/nvfp4` | $0 / $0 | 1,000,000 / 65,536 | 필요한 JSON 지원 미확인 |

자동 모델 선택 주소, 과금 항목이 있는 경로, 텍스트 생성이나 JSON을 지원하는지 확인할 수 없는 경로는 실행 후보에서 제외했다. Google은 OpenRouter를 통한 공개 경로를 학습에 쓰지 않는다고 명시하고 공급자 목록에 55일 보존을 안내한다. Google 직접 무료 약관과 특정 중개 경로의 실제 개인 운동 데이터 승인 조건은 별개다. [Google AI Studio 제공자](https://openrouter.ai/provider/google-ai-studio) · [보존 목록](https://openrouter.ai/providers) · [Google 직접 API 약관](https://ai.google.dev/gemini-api/terms)

NVIDIA 무료 모델 페이지가 연결한 평가판 약관은 제품 운영을 제한하고, 별도 허용이 없으면 개인·건강정보 입력을 제한한다. 이번 검증은 합성 시험이다. Liquid는 답변과 입력을 학습에 사용할 수 있다고 공개한다. Decart는 공개 경로의 비학습과 통상적인 무보존을 안내하지만, 이 앱의 개인 기록이 무료 endpoint에 허용되는 근거는 확보하지 못했다. [NVIDIA 모델과 시험 약관](https://openrouter.ai/nvidia/nemotron-3.5-super-vl:free) · [Liquid 모델](https://openrouter.ai/liquid/lfm-3-1.7b:free) · [Decart 제공자](https://openrouter.ai/provider/decart) · [OpenRouter 개인정보 정책](https://openrouter.ai/privacy)

## 실기기 시험 절차

1. APK를 기존 앱 위에 설치하고 분석 탭의 AI 코치 카드에서 **무료 AI 모델**을 연다. 이미 연결한 OpenRouter 계정을 사용한다. 처음 연결하는 경우 카드의 연결 절차에서 공식 OpenRouter 페이지의 Google 로그인을 사용한다.
2. 목록에서 모델과 제공자, 무료 잔여량을 확인하고 **이 경로 선택**을 누른다.
3. **간단한 연결 시험**을 누른다. 이어 **전체 합성 계획 시험**에서 입력 형식을 선택해 실행한다. 시험은 각각 무료 계정 호출량을 사용할 수 있다.
4. 실패한 경우 **요청 진단 보기**에서 HTTP 코드, 제공자, 제한 종류 및 서버가 반환한 초기화 시각을 확인한다. 모델 변경은 해당 모델의 전송 버튼을 직접 누른 뒤에만 새 요청에 적용된다.

개발 실험 키와 개인 OAuth 계정이 동일인에게 연결됐는지는 확인하지 않았다. 실기기 로그인 성공 여부와 개인 계정의 결과는 별도 확인 대상이다.

## 실제 무료 호출 및 압축 비교

실험 키로 호출했으며 사용자 개인 운동 기록은 입력에 없었다. 요청별 상태, API 토큰, 응답시간, 비용 및 모델이 반환한 내용은 [실제 응답 기록](ai-free-model-selection/responses.json)에 보관했다. [명령 대조표](ai-free-model-selection/command-audit.json)는 합성 원본의 적용 기간, 날짜, 계획 항목, 운동 키와 기록 단위를 비교한다. 적용 가능성을 확인하는 최종 권위는 Android의 기존 명령 파서와 계획 시뮬레이션이다.

- 두 Gemma와 Decart는 짧은 요청에서도 `upstream_provider_shared_pool` HTTP 429였다. 계정에는 당시 무료 요청이 49회 남아 있었다. 세 모델의 평가 품질에는 결론을 내릴 수 없다.
- NVIDIA에서 일반 `reasoning.effort=low`를 사용한 전체 계획 11건 모두 출력 4,096토큰을 소진하며 `length`로 끝났다. 고정 리비전에 공식 지원되는 1,024토큰 추론 예산을 적용했을 때 별도 전체 계획 11건이 정상 종료했다. 비용은 11건 모두 USD 0, BYOK false였다. 모델이 출력할 공간을 확보했지만, 날짜와 계획 식별자를 오인한 사례가 있어 자동 적용에 사용할 수 없다. 일반 코칭 프롬프트로도 합성 병행 운동 기록에 진단·개선 답변을 받았다. [모델의 추론 예산 지원](https://openrouter.ai/nvidia/nemotron-3.5-super-vl:free)
- Liquid는 짧은 구조화 답변과 전체 원본 및 2주 유지 사례에서 정상 종료했다. 원본은 근거 부족 판단을 반환했다. 전체 최종 무손실 및 사전 압축의 두 요청은 공유 한도 429였고, 열 단위·병행·복합 변경 세 요청은 출력이 잘렸다. 성공한 요청의 확인 비용은 USD 0, BYOK false였다.
- 이전 Meta 실험의 비교 가능한 계획 6건은 정상 종료했고, 반복을 포함한 7건의 명령 26개는 당시 검증 기준을 통과했다. 2주 스쿼트 빈도를 잘못 설명한 사례도 있었다. 동일한 목표 유형을 재사용했지만 현재 모델별 출력 예산, 입력 표현과 제공 환경이 다르므로 성능 순위를 확정하지 않는다. [이전 Meta 및 Gemma 결과](AI_PLAN_GEMMA_STABILIZATION_REPORT.md)

| 동일한 전체 합성 계획 | Gemma 공식 토크나이저의 이전 측정 | NVIDIA 실제 입력 / 출력 | NVIDIA 응답시간 | NVIDIA 비용 |
|---|---:|---:|---:|---:|
| 원본 | 42,616 | 48,632 / 1,674 | 14.99초 | $0 |
| 사전·프로파일 | 20,058 | 20,787 / 2,235 | 26.88초 | $0 |
| 열 단위 | 14,453 | 15,354 / 1,363 | 14.78초 | $0 |
| 최종 무손실 | 13,659 | 14,181 / 2,089 | 21.33초 | $0 |

이전 지시의 열 단위 15,724토큰은 중간 표현 측정이고, 위의 14,453토큰은 최종 비교에 포함된 알파벳 인덱스 표현의 측정값이다. 같은 NVIDIA 제공자의 API 기준으로 최종 무손실 표현은 원본 대비 입력 토큰을 약 70.8% 줄였다. 네 형태에서 해법의 구성은 달랐고, 가장 작은 형태가 가장 빨리 답하지도 않았다. 코드의 기존 무손실 복원과 Android 시험 입력을 검증했으며 제품 계획의 원본 전송 형식은 그대로 사용한다. [기존 압축 계측 및 포맷](AI_PLAN_COMPRESSION_GEMMA_REPORT.md)

실험 스크립트의 실제 POST는 38건이었다. 정상 종료 18건, 출력 잘림 15건, 제공자 공유 할당량 429가 5건이었다. 첫 준비 단계에서 스키마가 맞지 않아 전송하지 않은 3건은 호출에 포함하지 않았다. 정상 종료 18건에는 초기 짧은 시험의 별도 응답 형식 1건이 포함된다. Android 계측의 NVIDIA 합성 POST 2건은 이 숫자와 별도다.

실제 코칭 프롬프트에 합성 병행 운동 이력을 넣은 NVIDIA 응답은 7,232 입력·2,004 출력 토큰(추론 1,023), 27.89초, USD 0이었다. 같은 목적의 Liquid 호출은 6,271 입력 토큰과 출력 4,096토큰을 사용하고 잘렸다. 두 응답의 원문과 실제 사용량은 응답 기록에서 확인할 수 있다.

### 훈련 조율 판단에서 확인한 차이

- **복합 변경**의 NVIDIA 답변은 스쿼트 두 번째 항목 `p2`를 12월 16일에서 18일로 옮기면서 90kg·5회 처방을 같은 변경 묶음으로 제안했다. 기존 항목의 날짜·키·계획 참조가 일치했다.
- **유지 사례**에서는 NVIDIA와 Liquid 모두 `NO_CHANGE`를 반환했다. NVIDIA 설명에는 2주 범위와 주당 빈도가 섞인 대목이 있다. 확정 화면의 객관적인 수치는 앱 계산을 사용한다.
- **향후 보완 운동**이 있는 1주 사례에서 NVIDIA는 승인 범위 밖인 12월 14일에 운동을 추가하라고 응답했다. 근력 중복 사례의 제거 2명령과 배드민턴 4주 사례의 교체 4명령도 날짜·항목·운동 참조 대조를 통과하지 못했다. 모델이 응답 형식을 준수해도 앱의 기간 및 식별자 검증이 필요하다.
- **근비대와 부족한 운동**에서는 기존 운동 제거와 새 운동을 제안했다. 해당 제안의 식별자와 기간은 대조했으며 실제 사람의 효과나 안전성을 측정하지 않았다.

## Android와 검증 이력

- 제품 코드 구현 SHA `e45105841def42b772fe16779d54604b056e7181`. 전용 Debug manifest 등록을 분리한 빌드 SHA는 `fc747fe0161771bf1132a97a0918e3480849b95b`다. Android에 설치한 빌드의 선택창은 840×1,920 px, 420 dpi에 해당하는 320dp 화면과 글꼴 130%에서 검증했다. 화면 스크롤, 선택, 중복 터치 차단, 선택 경로 누락, 뒤로가기를 확인했다. [시험 화면](ai-free-model-selection/ai-free-model-picker-320dp.png)
- Android 계측 2건을 통과했다. 하나는 선택창이고, 하나는 개발용 Free 계정으로 Android의 모델 목록 → 선택 → NVIDIA 짧은 시험 → 최종 무손실 전체 계획 → 모델·제공자 및 비용 확인을 수행한 시험이다. 구글 로그인이나 사용자의 운동 기록은 계측에 사용하지 않았다. [Android 실행 로그](ai-free-model-selection/android-model-picker.log)
- 관련 로컬 Gradle 59건은 실패·오류·건너뜀이 모두 0이었다. `compileDebugKotlin`, `compileDebugAndroidTestKotlin`, `assembleDebug`, `assembleDebugAndroidTest`도 완료했다. 프로토콜 검증은 10개 계열과 39개 문서를 통과했다. 해당 테스트에는 기존 계획 저장, 승인 및 되돌리기, 진행 트랙과 확정 기록 보호 검사가 포함된다.
- 첫 GitHub CI는 이전 로컬 커밋의 Debug 진단 Activity가 일반 Debug manifest 파일을 만들면서 기존 단일 런처 정적 검사에서 실패했다. 전용 Debug manifest로 옮기고 기존 테스트를 그대로 유지했다. 후속 CI는 해당 계약 검사에 통과했다. [첫 CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49795795353) · [빌드 SHA CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49796021443)

## 최종 앱 빌드와 산출물

최종 앱 코드 SHA는 `4c4256101da6922cea7c75e9e8aa553b8fd206de`다. 모델 endpoint 상태를 확인할 수 없는 경우 제공자 혼잡으로 추정하지 않고 이용 가능 상태 미확인으로 표시한다. 이 SHA의 관련 로컬 테스트 59건이 통과했고 Kotlin·AndroidTest 컴파일, Debug 및 Performance APK 빌드도 성공했다.

전체 로컬 Gradle은 앞선 앱 코드 `fc747fe0`을 기준으로 447개 스위트의 2,986건을 실행했다. 통과 2,961건, 건너뜀 25건, 실패·오류 0건이었다. 최종 앱 SHA의 GitHub CI가 같은 전체 테스트 2,986건을 실행해 통과 2,961건, 건너뜀 25건, 실패·오류 0건을 기록했다. Release Kotlin도 컴파일했다. [최종 앱 SHA CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49797660307) · [CI 테스트 결과](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49797660307/artifacts/17001007865)

| 산출물 | 로컬 APK SHA-256 |
|---|---|
| Debug | `8A1C60AADB5E827539014E2D5A5BE3A015234DA1B30F67628B076A06FD30861B` |
| Performance | `28E931E1EA84D9B0CB88E9AF04BB871088F2FC3795E3BBF9AAE84034CD462709` |

로컬 Debug와 Performance 모두 기존 CI 서명 인증서 SHA-256 `a37b8a11810408005e8dc45bd83bec29769404ca8e3041d2c41af546b344d3e4`를 사용한다. Performance는 디버그 불가이고, 두 빌드 모두 시작 화면으로 연결되는 런처가 하나다. [CI Debug APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49797660307/artifacts/17001255300) · [CI Performance APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/49797660307/artifacts/17003960020)

최종 앱 SHA의 전체 GitHub CI가 성공했고 두 APK의 서명 및 업로드를 확인했다. 이후 결과보고서 갱신은 앱 코드를 변경하지 않는다. `feat/ai-plan-adjustment`에 기록했으며 병합과 릴리스는 별도 단계다.
