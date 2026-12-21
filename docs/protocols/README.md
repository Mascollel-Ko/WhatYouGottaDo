# WhatYouGottaDo Protocol Library

이 디렉터리는 현재 공식 product protocol의 canonical human-readable authority입니다. 기계 판독 registry는 [`protocol_registry.json`](protocol_registry.json)이며 source code, tests, authority assets와 database contract가 실제 runtime authority입니다. 문서와 runtime이 다르면 mismatch를 `implementationStatus`와 `knownGaps`에 공개합니다.

Protocol version과 application version은 독립적입니다. protocol `1.0.0`은 첫 governed documentation contract라는 뜻이며 과학적 확실성, 임상 타당성, 부상 예측 정확도 또는 model completeness를 뜻하지 않습니다.

기록 기반 프로그램 생성의 현재 volume contract는 저항운동량을 별도 demonstrated-history authority로 계산합니다. 절대 배드민턴 부하는 저항운동량의 감점 통화가 아니며, 평소 코트 기준에서 벗어난 증가와 실제 하체 음성 수행 근거가 함께 있을 때만 관련 local dose를 조정합니다. 구조화 배드민턴과 경기력 드릴은 별도 domain target으로 허가하고, 최종 주간 배치에서만 canonical OFI·조직/RCV·시간 검증을 함께 적용합니다. demonstrated workload는 MRV, 최적량 또는 의학적 안전 인증이 아닙니다. Shadow target comparison은 주간 dose, exposure-week dose, frequency를 별도 차원으로 비교하며, 주간 Q25가 0이라는 사실만으로 개인의 양성 노출 빈도를 0으로 만들지 않습니다.

## Authority order

1. 현재 runtime source, tests, authority assets와 database contract
2. 이 library의 canonical documents와 registry
3. supporting research, evidence table, audit와 implementation note
4. release note, worklog, handoff와 superseded design

## Family index

| Family | 제목 | 설명 | Index |
|---|---|---|---|
| `OFI` | 종합 피로도 지수 | 다섯 피로 축의 종합 지수와 표시 계약 | [열기](ofi/OFI_CORE.md) |
| `OFI_AXES` | OFI 다섯 피로 축 | 고중량·힘 신경계, 전신 근육, 국소 근육, 고속, 반응 | [열기](ofi/axes/HIGH_FORCE_NEURAL.md) |
| `CONNECTIVE_TISSUE` | 연결조직 부하와 회복 | 조직별 상대 노출, 잔여 노출, 개인 보정과 표시 | [열기](connective_tissue/CONNECTIVE_TISSUE_OVERVIEW.md) |
| `BADMINTON` | 배드민턴 분류와 부하 | 훈련 방법, 전이 분류, 부하와 catalogue | [열기](badminton/BADMINTON_TRAINING_TAXONOMY.md) |
| `STRENGTH` | 근력훈련 분류와 부하 | taxonomy, volume, 체중·시간 유지 운동과 주요 리프트 proxy 수행 추정 | [열기](strength/STRENGTH_TRAINING_TAXONOMY.md) |
| `PROGRAM_BUILDER` | 자동 프로그램 생성 | 기록 기반·12주 균형형 생성과 과거 자동 골자 설계 기록 | [열기](program_builder/PROGRAM_BUILDER_OVERVIEW.md) |
| `DATA_PORTABILITY` | 백업과 복원 | legacy 호환성과 authoritative program snapshot | [열기](data_portability/BACKUP_AND_RESTORE.md) |
| `COMMUNITY` | 커뮤니티 공유 | 인증된 공개 프로그램·주간 요약·친구 활동 공유 계약 | [열기](community/COMMUNITY_SHARING.md) |
| `UI_PRESENTATION` | 제품 UI 표시 | 조용한 표면 계층, 내비게이션, locale 선택과 한국어/영어 표시 계약 | [열기](presentation/QUIET_UI_PRESENTATION.md) |
| `AI_INSIGHT` | AI 평가용 데이터 | 로컬 분석 요약과 외부 전달 후보 계약 | [열기](insight/AI_INSIGHT_DATA_CONTRACT.md) |

## Protocol status

| Family | Protocol ID | Korean title | Protocol version | Status | Runtime implementation | Evidence profile | First app version | Last audited commit | Canonical doc |
|---|---|---|---|---|---|---|---|---|---|
| `OFI` | `OFI-CORE` | 종합 피로도 지수(OFI) | `1.2.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.15`; exact axis authority `v0.5.0.37` | `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` | [문서](ofi/OFI_CORE.md) |
| `OFI` | `OFI-CLASSIFICATION` | OFI 분류와 표시 | `1.4.0` | `ACTIVE` | `IMPLEMENTED` | USER_APPROVED_POLICY, PRODUCT_POLICY | `v0.4.2.15`; chart dates `v0.4.2.16`; quiet summary `v0.5.0.0`; calendar presentation `v0.5.0.10` | `d7ee94a5e35fbd76a4d756245aa48f62dd29ccfd` | [문서](ofi/OFI_CLASSIFICATION_AND_PRESENTATION.md) |
| `OFI_AXES` | `OFI-AXIS-HIGH-FORCE-NEURAL` | 고중량·힘 신경계 피로 축 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.15` | `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` | [문서](ofi/axes/HIGH_FORCE_NEURAL.md) |
| `OFI_AXES` | `OFI-AXIS-WHOLE-BODY` | 전신 근육 피로 축 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.15` | `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` | [문서](ofi/axes/WHOLE_BODY.md) |
| `OFI_AXES` | `OFI-AXIS-LOCAL-MUSCLE` | 국소 근육 피로 축 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.15` | `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` | [문서](ofi/axes/LOCAL_MUSCLE.md) |
| `OFI_AXES` | `OFI-AXIS-HIGH-SPEED` | 고속 피로 축 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.15` | `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` | [문서](ofi/axes/HIGH_SPEED.md) |
| `OFI_AXES` | `OFI-AXIS-REACTIVE` | 반응 피로 축 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.15` | `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` | [문서](ofi/axes/REACTIVE.md) |
| `CONNECTIVE_TISSUE` | `CT-OVERVIEW` | 연결조직 부하·회복 개요 | `2.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, RESEARCH_TRANSFER, PRODUCT_POLICY, LOW_CONFIDENCE_PROXY | `v0.4.2.7`; EDU-2 `v0.4.2.13` | `f2479c8cbf89649469495966d3e8cc09ff49ad8d` | [문서](connective_tissue/CONNECTIVE_TISSUE_OVERVIEW.md) |
| `CONNECTIVE_TISSUE` | `CT-MSCP-DI-EXPOSURE` | MSCP-DI 노출 모델 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, RESEARCH_TRANSFER, MECHANISTIC_SUPPORT, PRODUCT_POLICY | `v0.4.2.7`; exact split profile/dose `v0.5.0.37` | `22e51779bbd173e554c3ba1dbeec0fcf13a6ba20` | [문서](connective_tissue/MSCP_DI_EXPOSURE_MODEL.md) |
| `CONNECTIVE_TISSUE` | `CT-LOAD-UNIT-CATALOGUE` | 연결조직 load unit catalogue | `1.3.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, RESEARCH_TRANSFER | `v0.4.2.7`; canonical identities `v0.5.0.6`; exact 257-key handling `v0.5.0.37` | `401ece4ca451b5303b3607bf8b3462b95f25a581` | [문서](connective_tissue/LOAD_UNIT_CATALOGUE.md) |
| `CONNECTIVE_TISSUE` | `CT-RECOVERY-CURVES` | 연결조직 회복 곡선 | `1.0.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, RESEARCH_TRANSFER, LOW_CONFIDENCE_PROXY, PRODUCT_POLICY | `v0.4.2.7` | `06b65f6cdb243780e97a7464f659219b50010c7c` | [문서](connective_tissue/RECOVERY_CURVES.md) |
| `CONNECTIVE_TISSUE` | `CT-PERSONAL-CALIBRATION` | 연결조직 개인 기준과 상대 상태 | `2.0.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.12` | `b95a1684ad8bc0ba82cd5eae52ccb3147eae4d61` | [문서](connective_tissue/PERSONAL_CALIBRATION.md) |
| `CONNECTIVE_TISSUE` | `CT-COD-CONTEXT` | 방향전환 context modifier | `1.0.0` | `ACTIVE` | `IMPLEMENTED` | USER_APPROVED_POLICY, PRODUCT_POLICY | `v0.4.2.10` | `06b65f6cdb243780e97a7464f659219b50010c7c` | [문서](connective_tissue/COD_CONTEXT_MODIFIER.md) |
| `CONNECTIVE_TISSUE` | `CT-RANKING-PRESENTATION` | 연결조직 순위와 표시 | `2.1.1` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, USER_APPROVED_POLICY | `v0.4.2.8`; EDU-2 `v0.4.2.13`; diagnostics internal-only `v0.4.2.14` | `9b9124d1d9cd5b6fcdd42a7578d2295f991bbe1b` | [문서](connective_tissue/RANKING_AND_PRESENTATION.md) |
| `BADMINTON` | `BADMINTON-TAXONOMY` | 배드민턴 훈련 taxonomy | `1.6.0` | `ACTIVE` | `IMPLEMENTED`; identity closeout `ARTIFACT_ONLY` | MIXED, PRODUCT_POLICY, RESEARCH_TRANSFER | `UNKNOWN_PENDING_AUDIT`; objective authority `v0.5.0.33`; legacy seven-axis retired `v0.5.0.35`; canonical practice owner `v0.5.0.37` | `8604ecf` | [문서](badminton/BADMINTON_TRAINING_TAXONOMY.md) |
| `BADMINTON` | `BADMINTON-VOLUME` | 배드민턴 연습 훈련량 계산 | `1.4.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNKNOWN_PENDING_AUDIT`; practice/objective boundary `v0.5.0.33`; canonical practice provider `v0.5.0.37` | `8604ecf` | [문서](badminton/BADMINTON_VOLUME_CALCULATION.md) |
| `BADMINTON` | `BADMINTON-TRANSFER` | 배드민턴 전이 분류 | `2.3.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, RESEARCH_TRANSFER, PRODUCT_POLICY | `UNKNOWN_PENDING_AUDIT`; objective stimulus `v0.5.0.33`; legacy seven-axis retired `v0.5.0.35`; explicit V2 authority `v0.5.0.37` | `e2fb51f` | [문서](badminton/BADMINTON_TRANSFER_CATEGORIES.md) |
| `BADMINTON` | `BADMINTON-CATALOGUE` | 배드민턴 운동 catalogue | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, RESEARCH_TRANSFER, PRODUCT_POLICY | `v0.3.5.0`; canonical identities `v0.5.0.6` | `401ece4ca451b5303b3607bf8b3462b95f25a581` | [문서](badminton/BADMINTON_EXERCISE_CATALOGUE.md) |
| `STRENGTH` | `STRENGTH-TAXONOMY` | 근력훈련 taxonomy | `1.2.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, RESEARCH_TRANSFER | `v0.3.5.0`; canonical CoreClass authority `v0.5.0.33` | `532d2343cafd9e54924dc52350c6e108893b4b07` | [문서](strength/STRENGTH_TRAINING_TAXONOMY.md) |
| `STRENGTH` | `STRENGTH-VOLUME` | 근력훈련 volume 계산 | `1.7.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNKNOWN_PENDING_AUDIT`; CoreStimulus V1 `v0.5.0.33`; Lab unification `v0.5.0.35`; exact load/muscle authority `v0.5.0.36`; cumulative compatibility retired `v0.5.0.37`; Record-Based domain-separated authorization `3.18.0` | `79998bf` | [문서](strength/STRENGTH_VOLUME_CALCULATION.md) |
| `STRENGTH` | `STRENGTH-PROXY-PERFORMANCE` | 지속형 근력 수행능력 사후분포 | `3.2.0` | `EXPERIMENTAL` | `IMPLEMENTED` | DIRECT_RESEARCH_SUPPORT, PRODUCT_POLICY, ENGINEERING_HEURISTIC, LOW_CONFIDENCE_PROXY | `v0.5.0.3`; exact reviewed proxy-only resolution `v0.5.0.37` | `79998bf` | [문서](strength/PROXY_PERFORMANCE_ESTIMATION.md) |
| `STRENGTH` | `STRENGTH-BODYWEIGHT-LOAD` | 체중 운동 유효 부하 | `1.2.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNKNOWN_PENDING_AUDIT`; weighted pull-up posterior boundary `v0.5.0.2`; exact stableKey profiles `v0.5.0.36`; tissue split dose `v0.5.0.37` | `bb045da` | [문서](strength/BODYWEIGHT_EFFECTIVE_LOAD.md) |
| `STRENGTH` | `STRENGTH-DURATION-HOLD` | 시간 유지 운동 부하 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNKNOWN_PENDING_AUDIT`; exact stableKey profiles `v0.5.0.36` | `bb045da` | [문서](strength/DURATION_HOLD_LOAD.md) |
| `STRENGTH` | `STRENGTH-CATALOGUE` | 근력 운동 catalogue | `1.2.0` | `ACTIVE` | `IMPLEMENTED` | MIXED, RESEARCH_TRANSFER, PRODUCT_POLICY | `v0.3.5.0`; canonical identities `v0.5.0.6`; localized presentation `v0.5.0.14` | `8f78c99b11af14c2715a36532d83256e7ebfe4bf` | [문서](strength/STRENGTH_EXERCISE_CATALOGUE.md) |
| `PROGRAM_BUILDER` | `PROGRAM-BUILDER-OVERVIEW` | 자동·기록 기반 프로그램 생성 개요 | `3.50.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.0`; independent record-based builder `v0.5.1.4`; v0.14.0 execution layer `2026-09-06`; AthleteNeedsProfile shadow semantics; prescription-aware weekly/exposure-week target history; frequency-aware shadow comparison `3.21.0`; hardened regional diagnosis and experimental A/B target authority `3.23.0`; pre-feasibility regional prescription authorization `3.25.0`; regional frequency prescription provenance `3.26.0`; bounded regional authority and recovery gate `3.27.0`; bounded experimental material demand and valid unused capacity `3.28.0`; Phase A canonical stimulus-exposure ledger `3.29.0`; candidate gate ordering and ledger-backed shadow stimulus needs `3.30.0`; B1 task precedence, unavailable-ledger semantics, trace-reconstructed reflow audit, confidence ownership and incompatibility reason separation `3.31.0`; final CI metric/model cleanup, real reflow integration and canonical B1 evidence path `3.32.0`; B2 ledger-backed quality-dose shadow history, completed-week ledger horizon and weekly frequency evidence `3.33.0`; B3 canonical ledger-backed training decision portfolio shadow and observation-only legacy comparison `3.34.0`; B4 canonical ledger-backed stimulus target plan shadow, exact personal baseline envelopes, reference-only distribution audit and legacy target comparison `3.35.0`; B5 canonical target-aware direct-identity selection shadow, deterministic ranking and explicit CONTROL/CANONICAL_SELECTION comparison `3.36.0`; B5 service-level verification, CONTROL fingerprint parity, and final candidate materialization reconciliation with B6 compatibility separation `3.37.0`; A–B5 observability and evidence-authority closeout `3.39.0`; B6.0 reviewed realization classifier and B6.1 typed shadow prescription resolution `3.40.0`; B6 semantic correction audit `3.40.1`; B6 quality observability and end-to-end closeout `3.40.2`; B6.1 raw-load fail-closed and typed B1/B2 disposition correction `3.40.3`; B6.2 experimental pre-feasibility exact prescription materialization, two-build CONTROL/EXPERIMENTAL isolation and final typed authorization audit `3.41.0`; B6.2 all-week materialization audit, missing-week shortfall and conservative horizon aggregation `3.41.1`; B7 shadow experimental cutover-readiness adjudication with independent numeric dimensions, direct-presence semantics, provenance/integrity/collateral gates and no production authority `3.42.0`; exact funded-slice authorization, weekly multiset-subset validation, explicit B6 integrity reasons, governed removal provenance and fail-closed mixed-dimension B7 correction `3.42.1`; owner-local exact removed-identity provenance, role-preserving traces, unrelated-trace leakage rejection and fail-closed displacement outcomes `3.42.2`; B8.0 bounded Strength-v1 production cutover authority gate with exact B5/B6 provenance, full-week materialization, schedule parity, deterministic typed decision and no production mutation `3.43.0`; B8.1 pre-activation closeout with real Room/service authorization, empty-material fail-closed handling, and NONE/UNRESOLVED Strength numeric-authority rejection `3.43.1`; B9.0 bounded Strength production routing activation with `B8_STRENGTH_V1_ACTIVE`, `CONTROL_ONLY` rollback, exact existing-skeleton routing, fail-closed CONTROL fallback and no third build `3.44.0`; B9.1 monotonic two-build production progress mapping, original-CONTROL persistence purity, and narrow cancellation-safe canonical evaluation fallback `3.44.1`; B9.2 typed canonical failure boundary with message-independent fallback, cancellation/unexpected-error propagation and focused production-orchestration coverage `3.44.2`; B10.0 executable Hypertrophy B6 shadow authority with exact owner-local load/rep repair, full-horizon funded materialization, provisional 8/0 rejection and unchanged Strength-only B8/B9 production scope `3.45.0`; B10.1 multi-quality exact authority identity, lossless owner-plus-quality arbitration, conflict fail-closed behavior, mixed-quality B7/B8 provenance, real Hypertrophy safe-repair shadow verification and conditional effort execution authority `3.45.1`; B10.2 owner-local conflict dispositions preserving exact CONTROL owners, excluding conflicting additions, retaining lossless diagnostics, and keeping independent Strength B8/B9 cutover eligible `3.45.2`; B11.0 executable nullable minimum-RPE prescription contract, Room v35 migration, B6 Hypertrophy 7.0 authority, progression/backup/community/wire persistence, target-aware fingerprints and planned-RPE display `3.46.0`; B11.1 executable effort-threshold sufficiency, inclusive Hypertrophy 7.0 boundary, exact-preservation separation and conservative below-threshold diagnostics `3.46.1`; B12.0 bounded `HYPERTROPHY_V1` B8 authority scope with exact B4/B5/B6/B7 gates, full-horizon RPE-bearing materialization and inactive H routing `3.47.0`; B12.1 cutover scope isolation closeout with quality-specific B6 effort diagnostics and scope-specific added-owner B5 reasons `3.47.1`; B13.0 bounded combined Strength-Hypertrophy B8 authority with lossless owner-quality identities, attribution-derived material quality requirements, fail-closed cross-quality validation, and inactive combined B9 routing `3.48.0`; B13.1 production-boundary integrity ordering, typed invocation accounting, and fail-closed offset slices `3.48.1`; B14.0 bounded single-quality Strength/Hypertrophy production routing; B14.1 real Room/service production-quality audit corpus and fail-closed negative corpus; B15.0 bounded combined Strength/Hypertrophy production routing with exact upstream authority identities, active combined mode, rollback preservation and two-build routing `3.50.0`; Phase C2 independent resolved request for B5/B6/EXPERIMENTAL, typed parity fallback, and explicit/inferred request parity `3.50.0`; Phase C3-C5 finalized builder identity seed and prescription baseline; Phase C6 B6 post-build realization now consumes the C4/C5 typed artifacts plus EXPERIMENTAL rows, preserving exact owner/map order and incumbent-over-experimental precedence with no routing or build-count change 3.50.0 | [문서](program_builder/PROGRAM_BUILDER_OVERVIEW.md) |
| `PROGRAM_BUILDER` | `PROGRAM-BUILDER-SLOTS` | 프로그램 slot과 role 모델 | `1.3.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.0`; workbook authority `v0.5.0.22`; public slot path only `v0.5.0.37` | `233d0fe84e85a9a4e44f9b9ed4c88a6dc77ee3ec` | [문서](program_builder/SLOT_AND_ROLE_MODEL.md) |
| `PROGRAM_BUILDER` | `PROGRAM-BUILDER-SCORING` | 운동 선택과 우선순위 | `1.2.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.0`; exact stableKey candidate authority `v0.5.0.35`; dead scoring removed `v0.5.0.37` | `f1c993929a2a0712c2cab899264f113af6d7d050` | [문서](program_builder/EXERCISE_SELECTION_AND_SCORING.md) |
| `PROGRAM_BUILDER` | `PROGRAM-BUILDER-CONSTRAINTS` | 대체와 제약 규칙 | `1.1.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.4.2.0`; dead advanced constraints removed `v0.5.0.37` | `06b65f6cdb243780e97a7464f659219b50010c7c` | [문서](program_builder/REPLACEMENT_AND_CONSTRAINT_RULES.md) |
| `PROGRAM_BUILDER` | `PROGRAM-BUILDER-EVALUATION` | 프로그램 평가 계약 | `1.1.0` | `DRAFT` | `SPECIFICATION_ONLY` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `—` | `2369d91aaa80351193b20ccc2714d2be11edd3a2` | [문서](program_builder/PROGRAM_EVALUATION.md) |
| `DATA_PORTABILITY` | `DATA-EXERCISE-IDENTITY` | 운동 identity와 정본화 | `1.6.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.5.0.6`; workbook authority `v0.5.0.22`; self-contained restore `v0.5.0.24`; explicit ownership `v0.5.0.25`; relation normalization `v0.5.0.32`; fail-closed blank identity `v0.5.0.37` | `acf1d3f` | [문서](data_portability/EXERCISE_IDENTITY_AND_CANONICALIZATION.md) |
| `DATA_PORTABILITY` | `DATA-CLOUD-BACKUP` | 클라우드 백업 | `1.1.0` | `DRAFT` | `PARTIALLY_IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNRELEASED_PHASE_2_SUPABASE_TRANSPORT` | `c6e001ee3271f9086e679beb18199e171242ac67` | [문서](data_portability/CLOUD_BACKUP.md) |
| `COMMUNITY` | `COMMUNITY-SHARING` | 커뮤니티 공유 | `1.0.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNRELEASED_COMMUNITY_V1` | `77569334` | [문서](community/COMMUNITY_SHARING.md) |
| `DATA_PORTABILITY` | `DATA-BACKUP-RESTORE` | 백업과 복원 | `1.7.0` | `ACTIVE` | `IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.5.0.5`; canonical authority compatibility `v0.5.0.22`; metadata snapshot `v0.5.0.24`; selectable safe restore `v0.5.0.25`; blank identity hardening `v0.5.0.37` | `d7ee94a5e35fbd76a4d756245aa48f62dd29ccfd` | [문서](data_portability/BACKUP_AND_RESTORE.md) |
| `DATA_PORTABILITY` | `DATA-METADATA-ANALYSIS-CONTRACT` | 메타데이터 분석 계약 | `2.9.0` | `ACTIVE` | `PARTIALLY_IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.5.0.16` shadow baseline; canonical core/objective cutover `v0.5.0.33`; explicit semantic-authority closeout `v0.5.0.37`; physical-quality shadow; weekly/exposure-week and prescription-aware target history; frequency-aware shadow comparison `2.7.0`; hardened regional diagnosis and experimental A/B target authority `2.9.0` | `532d2343cafd9e54924dc52350c6e108893b4b07` | [문서](data_portability/METADATA_ANALYSIS_CONTRACT_PHASE_0_1.md) |
| `UI_PRESENTATION` | `UI-QUIET-PRESENTATION` | 조용한 UI 표시 원칙 | `1.5.0` | `ACTIVE` | `IMPLEMENTED` | USER_APPROVED_POLICY, PRODUCT_POLICY | `v0.5.0.0`; metadata/program results `v0.5.0.14`; fieldKey metadata routing `v0.5.0.26`; localized surfaces `v0.5.0.27`; adaptive controls/axes `v0.5.0.30` | `45fc91f` | [문서](presentation/QUIET_UI_PRESENTATION.md) |
| `UI_PRESENTATION` | `UI-LOCALIZATION` | 한국어/영어 localization 계약 | `1.4.0` | `ACTIVE` | `IMPLEMENTED` | USER_APPROVED_POLICY, PRODUCT_POLICY | `v0.5.0.27`; correctness hardening `v0.5.0.28`; runtime composition `v0.5.0.30`; persistent-strength identity hardening `v0.5.1` | `f1c993929a2a0712c2cab899264f113af6d7d050` | [문서](presentation/LOCALIZATION.md) |
| `AI_INSIGHT` | `AI-INSIGHT-DATA-CONTRACT` | AI Insight 데이터 요약 계약 | `3.0.0` | `ACTIVE` | `PARTIALLY_IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.5.1.5` | `e5e8d71c` | [문서](insight/AI_INSIGHT_DATA_CONTRACT.md) |
| `AI_INSIGHT` | `AI-PLAN-ADJUSTMENT` | AI 운동 계획 조율 | `1.0.0` | `DRAFT` | `PARTIALLY_IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `UNRELEASED_AI_PLAN_ADJUSTMENT` | `9829033d` | [문서](insight/AI_PLAN_ADJUSTMENT.md) |
| `AI_INSIGHT` | `AI-COACH-OPENROUTER` | AI 코치 계정 연결 및 평가 요청 | `1.5.0` | `ACTIVE` | `PARTIALLY_IMPLEMENTED` | PRODUCT_POLICY, ENGINEERING_HEURISTIC | `v0.5.1.5` | `b877f224` | [문서](insight/AI_COACH_OPENROUTER.md) |

메타데이터의 physical-quality relation은 운동의 **stimulus capability**를
표현하며 실제 처방으로 발생한 **realized training stimulus**와 다릅니다.
General Quality, Core Quality, Sport Performance Task, Recovery/Prehab,
Mechanical Context는 서로 다른 canonical layer입니다. 현재 catalog는 ProgramBuilder 결정 경로가 아닌 AthleteNeedsProfile shadow/audit 경로에서만 읽힙니다. qualifier는
atomic vocabulary 조합을 사용합니다. `PROGRAM_SELECTABLE` audit는 general/core/sport/recovery
멤버십을 독립적으로 기록하며, unresolved 사유는 `docs/audits/physical_quality_review_queue.csv`에 있습니다. AthleteNeedsProfile은
shadow-only이며 처방 권한이 없습니다. Exposure is not response; 반복 노출만으로
`POSITIVE_RESPONSE`를 만들 수 없습니다. 일반 배드민턴 참여는 context/load이며 structured
developmental stimulus가 아닙니다. 세부 task 우선순위가 없는 배드민턴 의도는 보편적 HIGH가
아닌 MODERATE relevance를 만듭니다. Court reduction은 개인 baseline 대비 deviation,
lower-domain negative evidence, recovery constraint를 모두 요구합니다. Underrepresentation != Need,
High workload != Overload, Need != Execution feasibility 입니다. Need is not dose,
Dose is not schedule, and quality target envelopes are overlapping semantic views,
not additive workload budgets. Weekly baseline distributions preserve zero-quality
exposure in eligible active normal weeks; exposure-week dose and frequency are
separate concepts. Intermittent stimulus is not automatically an every-week
target. Exercise capability is not realized stimulus. STRENGTH/HYPERTROPHY
history is prescription-aware where supported, while POWER/RFD/SSC are not
filtered by those rep heuristics.

Regional bottleneck diagnosis is a separate immutable index over the same
governed history. Requirement uses canonical/base importance evidence, not
representation deficit state; weekly dose, exposure-week dose, and frequency
remain separate; specificity is canonical stableKey-specific; systemic
recovery is distinct from localized tissue restriction; and strict sport-load
interference is limited to supported lower regions. Positive response suppresses
unsupported intervention. The collapsed UI emphasis describes actual final
set prescriptions, not causal authority. An internal/test-only regional target
mode can produce a real Program B beside unchanged CONTROL for A/B audit, but
does not persist or replace production behavior. Numeric regional targets are
authorized with one immutable target-compatible prescription before capacity,
OFI/tissue, session-time, placement, and reflow; all downstream consumers see
that same prescription. The post-reflow projector validates realized units and
shortfall only, and a target without a safe compatible prescription is deferred
before material scheduling demand. Typed ownership suppression is limited to
the exact owned MovementCoverage × TrainableQuality capability and prescription
shape, so HOLD/NO_CHANGE cannot block unrelated same-region demand. CONTROL
remains unchanged.

## Reading and publishing

- v0.5.0.37 Phase 2C-2H activates the exact two-key canonical practice
  catalog/calculator, cuts Coach/detail/Lab consumers to practice load and the
  separate nine-objective provider, safely resets retired selector state, and
  removes the legacy court/footwork/support composite. Recovery court exposure
  remains independently governed.

- v0.5.0.37 removes residual production semantic inference, materializes the
  approved tissue split and badminton objective authorities, retains exact
  reviewed strength proxies only, deletes the zero-consumer advanced builder
  and Core cumulative compatibility paths, and adds architecture gates. Names
  remain available to search and presentation only.

- v0.5.0.34 defaults badminton analysis to all nine canonical objectives while
  retaining manual subsets and zero-valued legend identities, presents core
  stimulus as weekly direct/indirect stacked area, and adds explicit reviewed
  Pallof anti-rotation authority. The implementation audit target is `6498ab7`.

- v0.5.0.30 localizes runtime semantic arguments before sentence formatting,
  wraps compact controls as whole items, and thins only measured temporal axis
  labels while preserving all chart data and accessibility descriptions.

- v0.5.0.27 adds the approved Korean/English localization authority, follows
  the system locale while the application override is empty, and offers only
  explicit `한국어` / `English` choices on Home. Built-in names use stableKey,
  custom names pass through unchanged, and metadata/tissue presentation keeps
  its existing identity catalogues. Deterministic parity, placeholder, and
  English-mode Korean-leak audits are release gates.

- v0.5.0.26 routes metadata presentation by authoritative fieldKey contracts.
  `MetadataDisplayCatalogue` remains the only label/alias content authority;
  hybrid user text and canonical editor values are preserved, and the audited
  Korean production raw-code-prone UI path count is zero.

- v0.5.0.25 separates current canonical metadata from explicit user override
  rows and independent user state. Backup format 12 provides two restore choices,
  preserves references and local lineage, and applies only after final
  confirmation plus transaction-start fingerprint validation.

- v0.5.0.24 adds a self-contained exercise metadata backup contract. Backup
  format 11 writes typed metadata snapshots with explicit-empty semantics;
  current built-ins retain current canonical names, unknown stableKeys restore
  as inactive history, and custom identities restore exactly. Room 28 adds an
  immutable workout-entry source identity for idempotence without collapsing
  legitimate duplicate records.

- v0.5.0.23 adds `30_METADATA_DISPLAY_LABELS` as the Korean metadata display
  authority. Deterministic CSV/XML resources feed `MetadataDisplayCatalogue`;
  Korean rendering has no raw-code release fallback, aliases remain search-only,
  `e1RM` is preserved exactly, and Room remains schema 27.

- v0.5.0.22 makes the repository XLSX the human-editable bundled metadata
  authority. Deterministic generated assets feed one strict canonical
  repository; 16 history-only identities remain readable but inactive and
  non-selectable. Relationship correctness remains `NOT_ADJUDICATED`, research
  drafts are not runtime assets, and Room stays at schema 27.

- v0.5.0.21 separates intrinsic `TrainingRole` from placement-only
  `ProgramSlotCapability`. The latter has exactly 26 approved stableKey rows,
  is not an analysis input, and is backed by Room schema 27 and backup format 10.

- v0.5.0.18의 metadata strategy v2.2 audit은 program timing fixed property, legacy compatibility, consumer-specific eligibility를 분리하고 위험 경로와 확정 오류를 별도 산출물로 관리합니다. 현재 Phase 0/1 shadow baseline과 production 계산은 그대로이며 미래 provenance model은 아직 구현되지 않았습니다.
- v0.5.0.19의 metadata strategy v2.3 Phase 2A.1은 legacy role exact whitelist와 closed-world direct transfer를 복구하고 `familyId`/`loadProfile`을 비정본 호환으로 확정합니다. 다섯 target strength-proxy prior는 별도 package/asset에만 존재하며 production posterior에는 연결되지 않습니다.
- 2026-08-04 strength-proxy relation closeout은 5개 direct anchor와 12개 shared-factor proxy의 membership만 artifact로 확정합니다. 7개 provisional relation은 exclusion provenance로 남기며 population/personal alpha와 no-session 주간 latent-state 보간 구현은 `DEFERRED`입니다.
- 2026-08-04 badminton-transfer closeout은 224개 기존 source row를 최신 241개 canonical identity에 정합합니다. source metadata, current runtime mapper, 7개 derived display axis는 별도 층이며 runtime 계산은 변경하지 않습니다. Legacy consumer 대체와 승인된 한국어 정의는 `REVIEW_REQUIRED`입니다.
- v0.4.2.16부터 분석 주간 차트는 Monday-Sunday, Thursday month ownership, 월별 chronological ordinal을 한 shared authority로 사용하며 e1RM은 모든 표시 운동의 union domain을 보존합니다.
- v0.5.0.0부터 주요 화면은 한 섹션당 하나의 의미 있는 surface, 중립 배경, restrained state emphasis와 canonical 다섯 행 OFI 요약을 사용합니다. 이 릴리스에는 bitmap이나 장식 illustration을 추가하지 않습니다.
- v0.5.0.1부터 벤치프레스, 스쿼트, 데드리프트의 관련 운동 수행은 실제 e1RM과 분리된 실험적 proxy posterior로만 표시합니다. posterior는 `metricSeries`, legacy 시계열 분석 또는 strict BVAR/BLP 준비 입력에 들어가지 않습니다.
- v0.5.0.29부터 앱에 보이는 시계열 기능은 `탐색적 시차 분석`으로 명시하고, Compose가 아닌 ViewModel/coordinator/service가 preflight와 background 실행을 소유합니다. strict PHASE A의 32주·lifecycle·변환 경계는 유지하며 PHASE B-E는 여전히 future contract입니다.
- v0.5.0.5부터 새 기록 백업은 현재 program graph와 built-in 삭제 tombstone을 authoritative snapshot으로 포함합니다. Marker 없는 legacy 파일은 현재 program state를 변경하지 않습니다.
- v0.5.0.6부터 exercise stableKey가 유일한 운동 identity입니다. Room 25,
  backup format 8, 224개 canonical catalog와 import-only legacy mapping이 같은
  identity 경계를 사용합니다.
- v0.5.0.11부터 복원된 동일 stableKey Exercise와 runtime metadata override는
  후속 set-row import와 seed refresh에서 사용자 수정 metadata를 유지합니다.
- v0.5.0.12부터 수동 프로그램은 set별 처방을 authoritative child row로
  저장하며, 이전 scalar program과 program schema 1 backup은 fallback으로
  계속 읽습니다.
- v0.5.0.13부터 저장 프로그램 적용은 fatigue/readiness와 분리된 exact
  materialization입니다. 모든 운동과 set은 저장된 그대로 unconfirmed
  plan이 되며 분석 결과는 advisory로만 남습니다.
- v0.5.0.14부터 canonical metadata code는 저장·분석에 그대로 유지하고
  field-aware 한국어/영어 label은 presentation에서만 적용합니다. 정상
  사용자 화면은 program diagnostic 또는 enum code를 직접 표시하지 않으며
  unknown metadata 값도 원문을 보존합니다.
- v0.5.0.16은 224개 built-in stableKey의 현재 분석 출력을 typed relation
  baseline으로 동결합니다. 이 관계는 shadow 검증 전용이며 기존 OFI, 프로그램,
  근육, 배드민턴 및 연결조직 계산기가 계속 production authority입니다.
- `CT-PERSONAL-CALIBRATION`의 generated BasePrior, profile adjustment, per-unit PersonalBaseline와 relative-state UI는 v0.4.2.12부터 `DESIGNED / GENERATED / VALIDATED / RUNTIME_ACTIVE / TESTED`입니다. 짧은 history도 prior로 분류하며 `w_perUnit`은 비교 경계에만 적용됩니다.
- 연결조직 교육 설명은 v0.4.2.13부터 `RCV-ALL-0.6-EDU-2`의 77개 하위 조직과 15개 상위 관절군을 완전 커버하며, 한 대화상자에서 `위치`, `주요 기능`, `주로 사용되는 동작`만 보여 줍니다.
- 앱에서는 홈의 `이 앱이 분석하는 것 보기`에서 제품 설명을 거쳐 이 공개 프로토콜 인덱스를 열 수 있습니다.
- 일반 사용자는 각 문서의 `일반 사용자용 요약`, `출력과 UI 해석`, `알려진 한계`를 먼저 읽을 수 있습니다.
- 개발자는 계산 계약과 source/test/asset anchor를 함께 확인해야 합니다.
- 변경은 [`CONTRIBUTING_PROTOCOLS.md`](CONTRIBUTING_PROTOCOLS.md)와 [`PROTOCOL_CHANGE_POLICY.md`](PROTOCOL_CHANGE_POLICY.md)를 따릅니다.
- canonical Markdown은 향후 GitHub Pages, 앱의 `계산 방식` 화면, public review와 issue/PR contribution에 재사용할 수 있습니다.
- 별도 배포를 만들더라도 이 Markdown repository가 source of truth입니다.

B15.0 (`3.50.0`) activates bounded combined Strength+Hypertrophy production routing from exact upstream material provenance. Strength-only, Hypertrophy-only and combined routes select only the existing EXPERIMENTAL skeleton under their permitted modes; partial, conflicting, unsupported, unresolved and malformed authority remains CONTROL. The two-build invariant and rollback modes remain enforced.

Phase C3 (3.50.0) passes only `(stableKey, selectionRole)` incumbent identities into B5. Phase C4 derives that seed from finalized builder state inside the one CONTROL builder invocation. Phase C5 adds a typed B6 prescription baseline as a sibling projection from the same finalized rows, preserving the exact prior owner/prescription map semantics; normal B6 no longer constructs that baseline from `control.items`. CONTROL remains available to B7/B8/B9 comparison, fingerprint, and rollback paths. Protocol `3.50.0` and production routing/build behavior remain unchanged.
