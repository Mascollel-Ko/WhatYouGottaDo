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
