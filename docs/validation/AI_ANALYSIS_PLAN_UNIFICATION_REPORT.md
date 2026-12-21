# AI 분석과 운동 계획 제안 통합 결과

- 브랜치 `feat/ai-plan-adjustment`
- 시작 SHA `8e8f197d88481f0df572635b6a6cc1c961ebddd0`
- 이전 수정 보고서 커밋 `cf0ca0f4`
- 앱 코드 SHA `1f657e800e267d39237bbd8027c5ac5445b8ff14`
- [이전 수정 결과보고서](AI_PLAN_DATE_AND_RECOMMENDATION_REPORT.md)
- [GitHub CI](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50282598345)

## 사용 흐름

분석 탭에서 AI 코치 평가를 받은 후 **AI 계획 제안**을 열고 1·2·4주를 선택한다. 계획 제안은 평가에서 선택한 관점과 현재 운동 기록 및 일정을 사용한다. 평가 결과가 쌓이기 전에도 같은 카드에서 계획 제안을 열 수 있다. 평가와 계획 제안은 각각 요청 버튼을 눌렀을 때 실행하며 같은 모델 선택과 OpenRouter 연결을 사용한다.

날짜별 비교에는 기존 일정과 추가·삭제·변경 예정 운동을 함께 표시한다. 색상과 문구로 상태를 표시하며 이동은 이전 날짜와 다음 날짜에 각각 나타난다. 빈 기간은 추가할 운동을 보여준다. 승인한 제안은 기록 달력에 반영하고 기존 되돌리기 기능을 사용할 수 있다.

## 검증

- 관련 단위 및 Room 테스트 68건 성공, 실패·오류·건너뜀 0건. 기존 일정, 추가·삭제, 처방 변경과 이동을 비교 목록에 투영하고 승인 및 되돌리기를 검증했다.
- 320dp 및 글자 크기 130% Android 에뮬레이터에서 화면 테스트 8건 성공. 저장된 근력 평가에서 제안 화면을 열고 기존 일정과 제안을 구분해 표시했다. 빈 4주 추천, 승인·반영·되돌리기도 확인했다.
- 에뮬레이터 시험에는 합성 운동 기록과 테스트 서버 응답을 사용했다. 이 버전의 사용자 실기기와 실제 기록은 별도 확인 범위다.
- 관련 프로토콜 문서 검사 39건 통과.

## CI 및 APK

앱 코드 SHA에서 GitHub CI가 성공했다. 전체 단위 테스트 2,995건 중 2,970건 성공, 25건 건너뜀, 실패·오류 0건이다. Release Kotlin 컴파일, Debug·Performance APK 생성 및 서명 검증을 통과했다.

[CI Debug APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50282598345/artifacts/17221750064) · [CI Performance APK](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/50282598345/artifacts/17221453304)

로컬 서명 Debug APK SHA-256 `A3345368A6E948F7A713DEE432929B094B885F7C05A8BBB6B80F74AE1EFD7A2B`

로컬 서명 Performance APK SHA-256 `BF97360C26A6A4F6BC59A37AD203F62CEFFEA395023AD1AF4B64A9F4B04A60B9`
