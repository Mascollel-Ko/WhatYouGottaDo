# OpenRouter 무료 모델 조사

2026년 12월 14일(KST) 공개 모델 목록, 모델별 endpoint, ZDR/Safety Retention 목록을 확인했다. 네 후보 모두 목록과 고정 라우트의 입력·출력 가격이 $0이다. 아래의 추론 토큰 지원은 공개 메타데이터다. 호출 결과는 별도 결과보고서에서 확인할 수 있다. [공개 모델 목록](https://openrouter.ai/api/v1/models), [무료 모델 모음](https://openrouter.ai/collections/free-models), [제공자 정책](https://openrouter.ai/providers), [ZDR 및 Safety Retention](https://openrouter.ai/docs/guides/features/zdr).

| 모델 ID | 개발사 및 특성 | 컨텍스트 | 고정 제공자 및 처리 조건 | 추론 토큰 |
| --- | --- | ---: | --- | --- |
| `meta/muse-ember-1.1:free` | Meta의 장문·멀티모달 모델 | 1,048,576 | Google `google-vertex/global`. 공개 ZDR 목록의 Safety Retention 항목. `zdr:true`와 학습 거부를 요청한다. 계정이 Safety Retention을 제외하면 이 경로에서 추론할 수 없다. [모델·라우트](https://openrouter.ai/meta/muse-ember-1.1:free) | 지원 표시. 실제 사용량 미측정. |
| `google/gemma-4-31b-it:free` | Google DeepMind의 31B instruction 모델, 텍스트 출력 | 262,144 | Google AI Studio `google-ai-studio`. 공개 제공자 표에서 학습 미실시·55일 보존. 합성 데이터 실험에서만 검토한다. [모델·라우트](https://openrouter.ai/google/gemma-4-31b-it:free) | 지원 표시. 실제 사용량 미측정. |
| `recursive/flint-v1.1:free` | Recursive의 텍스트 추론 모델 | 262,144 | Recursive `recursive/bf16`. 공개 제공자 표에서 학습 미실시·프롬프트 보존, 기간 미표기. 합성 데이터 실험에서만 검토한다. [모델·라우트](https://openrouter.ai/recursive/flint-v1.1:free) | 지원 표시. 실제 사용량 미측정. |
| `google/gemma-4-26b-a4b-it:free` | Google DeepMind의 26B 모델. 31B가 제공자 용량 제한을 반환했을 때 별도 모델로 추가 검토. | 262,144 | Google AI Studio `google-ai-studio`. 31B와 같은 합성 입력 실험 조건. [모델·라우트](https://openrouter.ai/google/gemma-4-26b-a4b-it:free) | 지원 표시. |

Muse Ember의 Google Vertex 경로에서 429와 출력 잘림을 관측해 동일 모델의 Meta 제공 경로를 합성 입력에 대해 별도 검증했다. 공개 정책에서 Meta는 학습 미실시, 30일 보존으로 표시된다. `--model muse_meta`로 명시한 실험에만 그 공급자가 선택된다. [제공자 정책](https://openrouter.ai/providers).

- OpenAI GPT-OSS 20B/120B, Google Gemini, Qwen, DeepSeek는 확인 시점 공개 목록에서 입력·출력이 모두 0인 명시적 후보를 확인하지 못했다. Gemma는 별도 모델 계열이다.
- NVIDIA 후보의 공개 제공자 표에는 학습 및 프롬프트 보존이 표시된다. ScaleDown의 무료 라우트에는 이 실험의 공통 텍스트 생성 설정이 표시되지 않는다. Liquid의 1.7B와 Flint 별칭은 선별에 포함하지 않았다. [제공자 정책](https://openrouter.ai/providers), [무료 모델 모음](https://openrouter.ai/collections/free-models).
- 무료 `:free` 호출은 계정의 전체 무료 사용량과 공유된다. 공식 기본 한도는 분당 20회와 하루 50회이며 $10 이상 크레딧 구매 조건을 만족한 계정은 하루 1,000회까지 지원한다. 제공자 용량과 순간 속도 제한은 별도로 적용될 수 있다. 이 실험은 구매 없이 최대 40회로 제한한다. [공식 호출 한도](https://openrouter.ai/docs/api_reference/limits).
- `data_collection:deny`를 모든 요청에 적용한다. 합성 연구에서 Safety Retention 또는 공개 보존 조건이 있는 배정 경로를 평가할 수 있다. 실제 사용자 로그에서 무보존이 필요한 경우에는 별도의 정책 검증이 필요하다. 계정·제공자의 제한으로 경로가 거절되면 정책을 바꾸지 않고 제외를 기록한다. [라우팅 제한](https://openrouter.ai/docs/guides/routing/provider-selection), [데이터 정책](https://openrouter.ai/docs/guides/features/zdr).
- `openrouter/free`는 무료 자동 라우터다. 같은 데이터와 프롬프트여도 자동으로 고른 모델에 따라 답변이 달라질 수 있어 이 실험에서는 평가 후보가 아니다. [무료 자동 라우터](https://openrouter.ai/openrouter/free).
