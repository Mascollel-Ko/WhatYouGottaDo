# Codex Worklog

## 2026-12-16 — Free OpenRouter model selection

- Starting SHA was `51e0804f4e5850d3167c54c71a4f835bdccf7f70` on `feat/ai-plan-adjustment`. Implementation `e4510584` and Debug manifest correction `fc747fe0` share a user-selected OpenRouter provider route across AI Coach and Plan Adjustment.
- Catalog lookups check the public model, eligible account, live endpoint, price, capability and revision. Inference remains explicit, Free-only, pinned to the selected route, and verifies zero cost and BYOK status. Personal-data consent is bound to the reviewed route and policy version.
- The 320dp Android account test and 38 script calls used synthetic histories and plans. Model-specific behavior, plan reference errors and the remaining physical-account validation are documented in the [free model selection report](validation/AI_FREE_MODEL_SELECTION_REPORT.md).

## 2026-12-16 — Gemma routing and workout-plan adjustment

- Started at the verified `feat/ai-plan-adjustment` head `2a7c3dbfbc774bcd27d1117085a484a92af5b3ab`. AI Coach and Plan Adjustment share the pinned Google AI Studio Gemma 4 31B free policy. The OpenRouter listing advertises JSON object mode without server schema enforcement. The app supplies the schema in the prompt and checks the response locally.
- Public descriptions do not establish whether this precise free endpoint may process personal exercise data. Personal exercise transmission remains blocked, and stored Meta consent does not transfer. OAuth, free-account verification, provider pinning, price ceilings, and cost/BYOK readback remain part of the route.
- Plan simulation supports compatible edits on the same row, preserves linked progression, accepts distinct prescriptions for the same exercise and date, and highlights newly duplicated prescriptions. Undo checks row and progression state rather than comparing calendar dates. The preview reports scheduled quantities calculated by the app and hides the original opinion when commands are excluded.
- The final validation report records actual HTTP outcomes and the separate synthetic Room and Android UI evidence. See [Gemma routing and plan adjustment validation](validation/AI_PLAN_GEMMA_STABILIZATION_REPORT.md).

## 2026-09-25 — B9.2 typed canonical failure-boundary closeout (protocol 3.44.2)

- Starting verified `main` was `23b3b6c78c26d4ea5732d39dece6ba0d4dfbc094`. Implementation commits were `64fd979b` (typed canonical failure model and producer adapters), `aee8ce90` (focused orchestration boundary coverage), `5d59b7dc` (internal seam/compiler correction), `ef7ba079` (Room exercise fixture seed), and `a76fb20e4662d72721590401e5822e2c48347e02` (suspend fixture correction). The final audited implementation/test SHA is `a76fb20e4662d72721590401e5822e2c48347e02`; protocol documentation is `3.44.2`.
- `StimulusCanonicalEvaluationFailure` carries an enumerated canonical reason and optional detail code. Known bounded producers now emit that typed failure for executable-demand absence, final canonical validation, and B6/regional/material authorization boundaries; the production adapter no longer parses `RuntimeException.message`, `substringBefore(':')`, or authorization string prefixes. Cancellation is rethrown first, unexpected programmer/data-system failures and CONTROL-generation failures propagate, and only the typed canonical boundary may return the already-valid original CONTROL object.
- `StimulusProductionFailureBoundaryTest` exercises injected typed expected failure, cancellation, unexpected `IllegalStateException`, unexpected `IllegalArgumentException`, and CONTROL failure. It verifies CONTROL identity, CONTROL routing and fallback reason, `1 / 0 / 0` pre-builder counts, monotonic completion only on expected fallback, no completion after cancellation, and persistence purity. Existing real authorized Strength routing, CONTROL_ONLY rollback, B8 authority flags, progress mapping, and one-CONTROL/one-EXPERIMENTAL/zero-third-build semantics remain unchanged.
- Local Windows pre-push compile and the required targeted test suite were attempted and stopped before task execution with `java.io.IOException: Unable to establish loopback connection`. Hosted implementation CI `36068580576` passed the complete workflow: 2,045 tests completed, 0 failed, 4 skipped; protocol validation reported 9 families and 36 protocols; Community/Cloud contracts, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10837656442`, uploaded zip digest `sha256:d109f1083239c1990d44f030b836ca1e269b1536e54bfe7eadb679db053cd994`, downloaded APK SHA-256 `7627B9FB9B778E5368D44C27435084DD7BF1BA02A437DAF11D43AA5BC4FC6BB4`. The documentation closeout follows as a separate commit and CI run.

## 2026-09-25 — B9.1 production operational hardening (protocol 3.44.1)

- Starting verified `main` was `891d04148f4f6c87b4981ee381a54dfa4f78bb34`. Implementation/test commit `54cd41d3da19224f243fbc8e5af67db208ea604b` adds a production-only progress mapper, preserves the original CONTROL object on every B9 CONTROL route, and narrows experimental fallback to known canonical materialization failures. B8 authority semantics, the active `B8_STRENGTH_V1` scope, and the pure B9 router are unchanged.
- The progress mapper maps the whole operation into CONTROL `5–45`, EXPERIMENTAL `46–92`, selection/validation `93–98`, and completion `100`; it never resets or regresses the downstream reporter. Comparison-only prescription realization evidence remains on `StimulusSelectionProgramComparison`; CONTROL fallback therefore carries no B9 shadow plan into preview/save persistence. The build counter now derives `thirdBuilds` from recorded top-level program-builder invocations.
- The expected-failure boundary recognizes only bounded canonical materialization reasons (`B6_AUTHORIZATION_*`, `REGIONAL_AUTHORIZATION_*`, `MATERIAL_AUTHORIZATION_*`, `NO_EXECUTABLE_PLANNING_DEMAND`, and `FINAL_CANONICAL_VALIDATION`). Cancellation is rethrown before state/argument handling; unknown programmer/data-system failures and CONTROL failures propagate. Real integration coverage asserts CONTROL object identity and persisted decision JSON purity; the progress mapper test proves visible forward movement after CONTROL and completion-only `100`.
- Local pre-push compile and targeted tests were attempted and stopped before task execution with `java.io.IOException: Unable to establish loopback connection`. Hosted implementation CI `36024648464` passed the complete workflow: 2,040 tests completed, 0 failed, 4 skipped; protocol validation reported 9 families and 36 protocols; Community/Cloud contracts, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10819153424`, uploaded zip digest `sha256:2c541fa9c3875416669c6d0034d9a7b8d3e8220d6e3d47e01bd41c83bc5beea2`, downloaded APK SHA-256 `F7730FF6A49D722A87F6EF5571A18BEE82DE6CD229FE07A0473ACF99432F4B52`. The documentation closeout follows as a separate commit.
- Final HEAD/docs CI `36026693674` on `eb811c382016883ac84ea79107b45143891e7174` also passed the complete workflow with the same 2,040/0/4 test result and 9-family/36-protocol validation. Its artifact id is `10820566477` with uploaded zip digest `sha256:9aed6800b50d7bd643925c9c3d6e422fd23a65b77fe91ed04ac162339aed39c2`.

## 2026-09-24 — B9.0 bounded Strength production routing activation (protocol 3.44.0)

- Starting verified `main` was `5b7b521bc5efe35d961f391cffdcce5716ba4a99`. Implementation commits were `59f4de8d` (distinct pure router and production orchestration), `fc86681f`/`679401ed` (router and real service/rollback coverage), and `ee21a91d` (B6 realization diagnostics retained while preserving the existing comparison contract). The final audited implementation/test SHA is `ee21a91d5de38dc2da4a8a122a30207612d88821`; the documentation closeout follows as a separate commit.
- B8 remains the authority oracle and was not changed into a router. B9 is a pure selection layer over the already-built `comparison.control` and `comparison.experimental`: the default internal policy is `B8_STRENGTH_V1_ACTIVE`, while `CONTROL_ONLY` is the explicit emergency rollback path. Only B8 `AUTHORIZED_FOR_BOUNDED_CUTOVER` in `STRENGTH_V1`, with non-empty authorized owners, B7 `ELIGIBLE_FOR_FUTURE_CUTOVER_REVIEW`, and both B8 contract flags false, returns the intact existing EXPERIMENTAL skeleton. All other B8 states, missing or malformed authority, wrong scope, and empty owners return the intact CONTROL skeleton with deterministic B9 reason codes.
- The real Room/service production entry point now runs one CONTROL build and one in-memory EXPERIMENTAL build, then performs zero builds for B9 selection. The authorized `barbell_back_squat` fixture proves routed fingerprint equals the existing EXPERIMENTAL fingerprint and differs from CONTROL; the removed-owner fixture returns CONTROL; the real authorized fixture under `CONTROL_ONLY` returns CONTROL while B8 remains authorized. `winner=null`, `routingActive=false`, and `productionMutationAuthority=false` remain unchanged. The selected skeleton continues through the existing preview/save/session-linking path; no saved programs are migrated or rewritten and no persistence, backup, Room schema, remote-config, user toggle or other-quality activation was added.
- Hosted implementation CI `36018646475` passed the complete workflow: 2,039 tests completed, 0 failed, 4 skipped; protocol validation reported 9 families and 36 protocols; Community/Cloud contracts, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10815394323`, uploaded zip digest `sha256:ca12885c41fa0e9a8480e6d839f23eddeccd150342c420c253eca98666c9ac6a2`. Local Windows compile and required targeted tests were attempted before each push and remain blocked before task execution by `java.io.IOException: Unable to establish loopback connection`.

## 2026-09-24 — B8.1 pre-activation closeout (protocol 3.43.1)

- Starting verified `main` was `86d67c334d6092864bb4b795bd201aba0de57b86`. The B8.1 implementation commits are `7b22b220` (empty material-owner fail-closed and Strength numeric-authority guard), `492b865e` (boundary coverage and material-owner validation), and `368b2dd4` (Strength-only real service fixture); the final assertion cleanup commit is `556868a608b97169032fcee27e237953ca3bfa86`. The protocol audit records that final implementation/test SHA and bumps `PROGRAM-BUILDER-OVERVIEW` to `3.43.1`.
- The real Room/service entry point now proves the complete bounded Strength chain without manual B5/B6/B7 overwrites in the positive fixture: B4 Strength target authority → exact B5 `barbell_back_squat` owner → exact executable B6 `AUTHORIZED_SAFE_REPAIR` → every expected week `FULLY_MATERIALIZED` with zero shortfall/overrun and preserved/subset prescriptions → B7 `ELIGIBLE_FOR_FUTURE_CUTOVER_REVIEW` → B8 `AUTHORIZED_FOR_BOUNDED_CUTOVER`. The decision remains scoped to `STRENGTH_V1`, has the exact owner role `STYLE_HEAVY_LOWER_KNEE`, and retains `routingActive=false` and `productionMutationAuthority=false`; the blocked removed-owner service case remains `CONTROL_REQUIRED`.
- B8.1 fails closed when B7 is eligible but no material owner exists, emits `B8_CUTOVER_V1_EMPTY_MATERIAL_AUTHORITY` plus upstream inconsistency evidence, and never authorizes an empty owner list. Added and shared Strength material-owner paths reject B4 numeric authority `NONE` and `UNRESOLVED` with `B8_CUTOVER_V1_STRENGTH_TARGET_HAS_NO_NUMERIC_AUTHORITY`; valid direction-only authority remains allowed. No production routing, activation flag, persistence, schema, or third build was introduced.
- Hosted implementation CI `36005056750` passed the complete workflow on `368b2dd4`: 2,030 tests completed, 0 failed, 4 skipped; protocol validation reported 9 families and 36 protocols; Community/Cloud contracts, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10809424260`, uploaded zip digest `sha256:1d87d2776e3eeac83810fb45b06dded1ccf697dddc26ebd2a6e175016d5d23fb`. Local Windows compile and targeted tests were attempted before the final push and remain blocked before task execution by `java.io.IOException: Unable to establish loopback connection`.

## 2026-09-24 — B8.0 bounded production cutover authority gate (protocol 3.43.0)

- Starting verified `main` was `44b5f659bd220654e6d0f63b25d8e6cb32c45169`. The B8 implementation commit is `0a2b33ca`; focused pure and service test commits are `a2de206b`, `543172c3`, `630897b2`, `994bdb4f`, and `4033d838`. The final audited implementation/test SHA is `4033d8381ef9cb16ba4e625123c9a9eb830ad34b`; canonical protocol documentation is `3.43.0`.
- B8 consumes the existing B7 audit and B6.2 comparison once and emits a typed `StimulusProductionCutoverAuthorityDecision` for `STRENGTH_V1`. `AUTHORIZED_FOR_BOUNDED_CUTOVER` requires B7 `ELIGIBLE`, exact `(stableKey, selectionRole)` B5 provenance, exact executable B6 Strength authorization, complete all-week materialization, preserved prescription fields, unchanged weekday schedule, and no collateral, unexplained, removed-owner, or inconclusive evidence. B7 `NOT_ELIGIBLE`, `INCONCLUSIVE`, and `NO_MATERIAL_CHANGE` map to `CONTROL_REQUIRED`, `INCONCLUSIVE`, and `NO_MATERIAL_CHANGE`; non-Strength material change remains outside the bounded scope. Owners and reason codes are deterministic and the compact JSON is diagnostic only.
- The service seam performs exactly one unchanged CONTROL and one in-memory EXPERIMENTAL build through the existing B6.2 path. Normal `generatePrepared` remains the CONTROL fingerprint; `routingActive=false`, `productionMutationAuthority=false`, `winner=null`, and no persistence, feature flag, user setting or production cutover were introduced. Pure coverage proves authorized Strength repair, additive Strength, removal blocking, partial/multi-week materialization, non-Strength scope boundaries, B7 mapping, B6 integrity, exact-role rejection and deterministic output. The real Room/service fixture proves the typed B8 decision and the blocked removed-owner fixture preserves `CONTROL_REQUIRED`.
- Hosted CI `35990604330` passed the complete debug workflow on `4033d838`: 2,026 tests completed, 0 failed, 4 skipped; protocol validation reported 9 families and 36 protocols; Community/Cloud contracts, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10804068497`, uploaded zip digest `sha256:89e3711f3b756c183e3fc4308b244cd4e275174b537c13e090151973f1955332`. Local Windows Gradle compile and targeted tests were attempted before the push and remain blocked before task execution by `java.io.IOException: Unable to establish loopback connection`.

## 2026-09-24 — B7 owner-local removed-identity provenance closeout (protocol 3.42.2)

- Starting verified `main` was `c7808015f9f972b833a60c99f960b57fd4b663dc`. Implementation commit: `41d50990` (`StimulusCandidateSelectionTrace`/materialization role identity and exact comparison owner sets plus owner-local B7 causal evidence); test commits: `a902c1c3`, `71d4ea83`, and `8b657be9`. The final audited implementation/test SHA is `8b657be90f89b370df70d04502f6a45057a1aa8b`.
- B7 now evaluates each removed CONTROL `(stableKey, selectionRole)` owner independently. Global B5/B6 material change is allowed only as existence evidence; capacity, placement, reflow and disappearance must come from the removed owner's selected/reused/rejected/materialization trace. Unrelated target trace codes cannot prove displacement. Owner-local proof yields `DOWNSTREAM_CONSTRAINT_DISPLACEMENT`; governed participation without local disappearance yields `INCONCLUSIVE_DISPLACEMENT` with `REMOVAL_CAUSALITY_UNPROVEN`; no governed causal path yields `UNEXPLAINED` with `UNEXPLAINED_REMOVED_IDENTITY` and `NOT_ELIGIBLE`. Added identities also require exact role-matched B5 authority.
- Hosted CI `35982579364` was the final successful run for this release: `2,018 tests completed, 0 failed, 4 skipped`; protocol validation reported `9 families, 36 protocols`; Community/Cloud contracts, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10801415571`; uploaded zip digest `sha256:b2a899fc3a36c4ab99b54bc22c9a16e47fc508988496a7f5d450040b32b43b10`; downloaded APK SHA-256 `15FFFA14D5619407C464F135EC4CB023F6B909B0632424988EE32E7F47BEE029`.
- Local Windows Gradle was attempted before each push and remained blocked before task execution by `Unable to establish loopback connection`. CONTROL fingerprint parity remains exact; build counts are one CONTROL and one in-memory EXPERIMENTAL, `winner=null`, `productionAuthority=false`, normal `generatePrepared` is unchanged, B6 exact-set and numeric semantics remain unchanged, and production cutover remains inactive.

## 2026-09-24 — B6/B7 authorization and provenance correction closeout (protocol 3.42.1)

- Starting verified `main` was `371dd04c13e83452d22f15200a574c2e5ccc01ee`. Implementation commits were `b0804b42` (exact authorized prescription slices), `aef8a953` (regional authority call shape), and `f7195c59` (readiness fixture alignment); focused test commits were `6f8e4bfe` (funded-offset/subset/readiness coverage) and `644f9771` (removal-provenance fixture completion). The final audited implementation/test SHA is `f7195c59e45c785d26065cf4f375f94716d161f3`.
- Frequency expansion now consumes only the remaining authorized funded offset. Weekly materialization and B7 use one shared validator for flattened per-week multiset subset semantics, preserving reps, weight/load, seconds, rest, weight source, stable identity and selection role. Reuse, multiplicity overflow and unauthorized content emit explicit `B6_AUTHORIZED_SET_REUSED`, `B6_AUTHORIZED_SET_MULTIPLICITY_EXCEEDED` and `B6_UNAUTHORIZED_SET_CONTENT` reasons. B7 now propagates those known violations, requires governed displacement evidence for removed identities, prioritizes regression over improvement for mixed numeric dimensions, and leaves deferred direction inconclusive.
- Hosted CI `35975002079` passed the complete debug workflow: `2,012 tests completed, 0 failed, 4 skipped`; Community/Cloud contracts, protocol validation, whitespace, debug APK assembly, signer verification and upload all passed. Artifact `WhatYouGottaDo-debug-apk` id `10798326078`; uploaded zip digest `sha256:98442cdf33c8f811422760feab21b1e73e39bc7cf0e5f74965afb3b8e9513465`. Local Windows Gradle remains blocked before task execution by `Unable to establish loopback connection`.
- CONTROL fingerprint parity remains intact, build count remains one CONTROL plus one in-memory EXPERIMENTAL build, `winner=null`, `productionAuthority=false`, and normal `generatePrepared` remains unchanged. No production cutover or routing flag was enabled.

## 2026-09-24 — B7 shadow experimental cutover-readiness closeout (Gate B)

- Gate B followed the green B6.2 Gate A. Starting main SHA was `ced4258ce7144a3fc32f6f0cbaf35bdadc9bc282`; B7 implementation/test commits are `9e78dd05`, `12394150`, `e948562e`, `dd500d54`, `4ea27fc4`, `6b8f83e9`, `a34f1f24` and `5b0c5cac`, with final audited implementation SHA `5b0c5caca5e6154e5c4cfa42bfbe7032844d5c76`.
- `StimulusExperimentalReadinessAuditEngine` consumes the existing B6.2 comparison once and attaches typed readiness outcomes and causal attributions. Numeric weekly-unit and session distances are evaluated independently against the B4 target range; direction-only targets use direct presence. B5 identity provenance, exact B6 authorization, materialization integrity, unresolved authority and collateral regression gates fail closed, while non-executable targets remain typed non-failures. The result is always shadow-only with `winner=null` and `productionAuthority=false`.
- Focused readiness tests cover improved, regressed, direction-only, invariant/provenance failure, unresolved and no-material-change outcomes. A real Room/service integration test verifies the audit is present on the prepared comparison. No third build or rerun is introduced.
- Hosted CI `35927317714` passed the full debug workflow: `2,006 tests completed, 0 failed, 4 skipped`; debug APK assembly and signer verification passed. Artifact `WhatYouGottaDo-debug-apk` id `10780022891`, zip digest `sha256:6d3ae4e2e7063add83d3ee12011d27d96ac2e37ee4fce862ffc45177dc2e818c`. Local Gradle remains blocked before task execution by Windows Java `Unable to establish loopback connection`; the documentation bump is protocol `3.42.0`.

## 2026-09-24 — B6.2 multi-week materialization audit closeout (Gate A)

- Starting verified main SHA: `ced4258ce7144a3fc32f6f0cbaf35bdadc9bc282`, protocol `3.41.0`. Gate A implementation/test commits are `26eca1b4`, `2cf9bf83`, and `02129023`; the final audited implementation SHA is `02129023dd309426a14d5aa86e326058102f617e`.
- The typed `StimulusPrescriptionWeekMaterializationAudit` now covers every expected request week. Executable owners report zero materialization and explicit shortfall when a week is absent; non-executable authorizations report zero weekly authorization without fake shortfall. Aggregate materialization uses conservative minimum weekly units/compatibility, maximum shortfall/overrun, full/partial/missing counts, and summed totals. Any overrun or prescription mutation is invariant failure; full status requires every week to be full, compatible and preserved.
- Focused coverage exercises all-full, partial, missing, all-absent, overrun, mutation and non-executable cases. Hosted CI `35917470932` passed the full debug workflow in 10m59s: `2,001 tests completed, 0 failed, 4 skipped`; debug APK assembly and signer verification passed. Artifact `WhatYouGottaDo-debug-apk` id `10775548798`, zip digest `sha256:0d32973ee0490b26b5600847ac4b20d20f98f6f595ae32849f55765dcc2c3292`. Local Gradle remains blocked before task execution by Windows Java `Unable to establish loopback connection`; the documentation bump is protocol `3.41.1`.

## 2026-09-23 — Phase B6.2 experimental pre-feasibility materialization closeout

- Starting verified main SHA: `9a3d32c61c6bc2cb1e4f534096d352d1b052717b`, with Gate A protocol `3.40.3`. B6.2 implementation commits are `938d4c976967968f382b4e983a22a3895accbe03`, `bc68b56107a4637b68adecab46fd8d2d1b4bd469`, `14659ad02065b8bf897a5d1482e4d74efb2d4c0a`, `6d3be94ce56af48aeb462e3017c0bd0716c67b13`, and `62874883c754752dbbfc9db9d3cfabffe3c7416c`; the protocol documentation/registry closeout is version `3.41.0`.
- B6.2 performs exactly one unchanged CONTROL `generatePrepared()` build and one in-memory EXPERIMENTAL builder build. A typed authorization plan consumes the B6.1 compatibility/proposal oracle, owns exact `(stableKey, selectionRole)` identities, and fails closed on ambiguity. Only Strength receives executable exact prescriptions; Hypertrophy and capability proxies remain typed non-executable authorizations. The generic seam accepts authorized prescriptions or downstream prefix subsets only, preserving sets, reps, load, rest and weight source.
- Experimental frequency expansion and residual completion are subset-only under a hard per-week maximum. Final typed audits report authorization, materialization, compatibility, shortfall, overrun, preserved/subset state and non-executable outcomes. The comparison remains shadow-only (`shadowOnly=true`, `productionAuthority=false`, `winner=null`), with no persistence, preview routing, post-feasibility rewrite or production mutation.
- Hosted CI `35892916329` passed the complete test/build workflow: 1,999 tests, 0 failures, 4 skips; debug APK assembly and signer verification passed. Artifact `WhatYouGottaDo-debug-apk` id `10765383936`, zip digest `sha256:27cf61a528f8d4405e9ff273263f68e93c20144da37dbb9a30721c6897d8dabd`; downloaded APK SHA-256 `F56C203161A65693A3D4BDAD4C1BFF11228EBFE77746A316F9D65F3091B8D8D8`. Local Gradle remains blocked before task execution by Windows Java `Unable to establish loopback connection`; `git diff --check` passed.

## 2026-09-23 — B6.1 realization-semantics correction (Gate A)

- Gate A started from verified `main` `9a3d32c61c6bc2cb1e4f534096d352d1b052717b`. The implementation/test commit is `da84601229ccee403900671188789a7a0c2cd7be`; a follow-up compatibility correction is `0dda7ebeb52468698f0af780bebed72b86f99c92`. The final audited implementation SHA recorded by the protocol is the Gate A implementation commit `da84601229ccee403900671188789a7a0c2cd7be`.
- `StimulusExposureLedger` now uses raw `weightKg` only when the governed semantics are `EXTERNAL_LOAD`, `MACHINE_STACK_LOAD`, or `IMPLEMENT_TOTAL_LOAD`. Bodyweight, weighted-bodyweight, assistance and fraction semantics remain unresolved when the canonical resolver cannot supply mechanical load, so the B6 classifier produces `UNCLASSIFIED` rather than a fabricated realization.
- B1 and B2 now consume the same typed `QualityObservationDisposition`: compatible realization credits exposure, reviewed non-realization increments the relevant prescription-exclusion counter, and `UNCLASSIFIED` leaves both exposure and exclusion counters unchanged. The existing direct/supportive precedence and capability-proxy source-authority rules remain intact.
- Hosted CI `35887039039` passed after the correction: `testDebugUnitTest` completed 1,997 tests with 0 failures and 4 skips; debug APK assembly and signer verification passed; artifact `WhatYouGottaDo-debug-apk` id `10763896974`. Local Gradle remains blocked before task execution by the Windows Java `Unable to establish loopback connection` failure. Protocol documentation is bumped to `3.40.3` in the following documentation commit.

## 2026-09-23 — Phase B6.0/B6.1 quality observability closeout

- Starting main SHA: `a6472b7658d2ae72a15784cdb9a8acc6dcf6fb1f`; protocol `3.40.1`. Implementation commits are `f5fb758c` (shared quality-specific B1/B2 classification and relation relevance), `f2962d40` (B6 owner and service regression coverage), `aea2e919` (planned-boundary correction), `6cc93d45` (reviewed baseline fixture), `a7bc2157` (canonical single-owner service fixture), `f4f8999c` (temporary diagnostics), `de14fb21` (reviewed effort fixture and diagnostic workflow revert), `190f9777` (reviewed baseline week span), `c6b05efa` (materialized safe-proposal assertion), and `fc554cdc` (final service fixture and normal CI workflow). The final protocol documentation bump is `3.40.2`.
- B1/B2 now share the typed `QualityObservationClassification` helper. Strength/Hypertrophy require reviewed source plus `REALIZED` or `REVIEWED_NON_REALIZATION`; realization `UNCLASSIFIED` is partial relevant evidence. POWER/RFD/SSC/endurance/cardio/mobility remain source-and-relation capability proxies. A source without a physical-quality relation is irrelevant to quality counters while independent task evidence remains intact.
- B6.1 keeps exact `(stableKey, selectionRole)` ownership, fails closed for ambiguous B5 identities, and covers the CONTROL matrix (one compatible owner, multiple compatible owners, and no compatible owner). The real service comparison now seeds a reviewed effort-backed Strength history and exercise-local posterior for one canonical squat owner, producing a safe shadow proposal with preserved set count and no load increase. The 69.9/70.0/80.0% planned Strength boundaries are explicit.
- Normal `generatePrepared` output and CONTROL fingerprint assertions remain unchanged; B6.1 is shadow-only with `mutationAuthority=false`, and B6.2 remains inactive. Local Gradle remains blocked before task execution by the Windows Java loopback error; hosted CI is authoritative. Normal hosted CI `35839307267` passed `testDebugUnitTest` (1,996 tests, 0 failures, 4 skipped), assembled and signer-verified the debug APK, and uploaded artifact `WhatYouGottaDo-debug-apk` (artifact id `10740752731`, digest `sha256:ab957912ae25509f6cd67c93e99aa629945f31c9ae7f3032fb059d9e1e2070a0`). APK SHA-256: `40a5fd126f2b84b95fd153fe53298da41c668af30c6f696de14b3efee230126d`.

## 2026-09-23 — Phase B6.0 reviewed realization and B6.1 shadow prescription resolution

- Baseline verified at `754b40d858c33aab60e7b798764ad7266051e36e`, with the A–B5 closeout clean and `origin/main` aligned before implementation. Implementation commits are `61ada6dab68c6b129afc858dd9c0c8b8938776cd`, `eb5831c8ccf8337a3937709dbf8d21f0a3f3f938`, `a366637ffc95a97ea11fa831c1b342d135b504c2`, `a9bfa4be5b40ab157595aadfc8cf2b1d1bbdd21e`, `be822c1fa5f7d2ca98e7f00c4c62bca1ff05917`, and `c385c1c2df81948bd04555d1f83fce8a51e0e76f`; the documentation registry is version `3.40.0`.
- B6.0 adds one typed `RealizedStimulusClassifier` for reviewed resistance identity, direct canonical Strength/Hypertrophy relation, rep band, independent reference 1RM, canonical load resolution and RPE/RIR effort gates. Same-session `priorLogMean` is used only with `baselineEstablishedBefore`; otherwise the reference index is strictly historical, with no future or same-set posterior leakage. Reviewed non-realization and realization `UNCLASSIFIED` remain distinct. POWER/RFD/SSC stay capability proxies.
- B1/B2 and historical regional shadow consumers now consume typed classifications. B6.1 adds `StimulusPrescriptionRealizationPlanEngine` with exact B5 owner `(stableKey, selectionRole)`, current/probe/proposed typed prescriptions, effort targets, separate shadow authority and explicit fail-closed statuses. It is attached only to the explicit B5 comparison shadow result; normal generation, program mutation, persistence, fingerprints, set counts, scheduling, progression and winner selection remain unchanged. The Hypertrophy `8 reps / 0 kg` path remains a typed proposal only.
- Added focused classifier coverage for six Strength cases, five Hypertrophy cases, temporal authority, non-realization/unclassified observability and proxy boundaries, plus B6.1 compatible, incompatible, unavailable-load, provisional, proxy and ambiguous-owner cases. Local Gradle remains blocked before task execution by the Windows Java loopback error; hosted CI is the authoritative build/test path. Hosted code run `35807081033` passed on `c385c1c2df81948bd04555d1f83fce8a51e0e76f`: 1,986 tests completed, 0 failed, 4 skipped; debug APK artifact digest `sha256:cad24cc5235f64be7f3ca5670ad827b979ba9f53b16379415da73961a0a944ea`, APK SHA-256 `B0FF4256CDFC90DB28B2CA79A9EF018B69D9D5AB47AD18335A6252B4211F8E35`.

## 2026-09-21 — Stage A candidate gates and Stage B shadow stimulus needs

- Starting SHA for the two-stage task: `adc9d232220a20de3ad39561336a4535575479cd`; `origin/main` was fetched and the working tree was clean. Stage A was committed separately as `648db25d` and reorders exact rebalancer gates before canonical day projection while preserving the comparator and winner. `ResidualCompletion` now returns early only after exact restoration when every residual is zero, while retaining final validation, trace and origins.
- Stage B adds `StimulusNeedEvidenceIndexBuilder`, `AthleteStimulusNeedEngine`, `AthleteStimulusNeedProfile`, and `FinalStimulusNeedAudit`. The index folds the existing 56-day ledger once for quality/task evidence and once for court context; DIRECT and SUPPORTIVE remain separate, strength/hypertrophy are prescription-compatible, and planned audit evidence reads actual `setPrescriptions` after all post-generation reflow. The profile is attached to `PersonalizedPlanningDecision` as shadow JSON only; legacy `athleteNeedsProfile` remains the sole downstream production authority.
- Focused source compilation and direct Stage B tests are recorded with the final commit. Gradle remains blocked in this Windows environment by the existing Java loopback failure before task execution; no app version, Room schema, backup/cloud contract or generated-program authority was changed.

## 2026-09-21 — Phase A closeout correction

- Added a canonical resolver-equivalence regression covering every runtime metadata entry. The snapshot overload still delegates to the explicit exercise/metadata/catalogue path, with no production branch or predicate changes; the freeze hash and explanatory comment were updated together.
- Recomputed the semantic metadata revision from the current canonical assets after the physical-quality repair: `253e407b1150b7c6938981f75c9e84044381d4dc2c4bab2f9447ad0e1b504724`. The display revision and semantic/display projection hashes remain unchanged.
- Replaced the synthetic ledger sentinel assumptions with a real Robolectric integration test over the canonical repository. It covers Bulgarian and single-leg press unilateral lower work, ordinary leg press bilateral identity, inverted-row horizontal pull, one-leg-curl hypertrophy without SSC, and generic badminton court separation; power/RFD identity remains covered by the existing tests.
- Official Gradle execution remains blocked in this Windows environment by the daemon loopback failure (`java.io.IOException: Unable to establish loopback connection`). A direct Robolectric revision calculation over the current source assets and `git diff --check` were completed; final test/build outcomes are recorded with the delivery.

## 2026-09-21 — Phase A canonical stimulus-exposure shadow ledger

- Start SHA: `c6b048bf724b81aa7728b1d1b9ff571e1a46d0e2`; fetched and verified clean `main` before implementation. The user explicitly authorized the requested `main` push.
- Added a transient `StimulusExposureLedger` built only during `generatePrepared()`. It bounds history to cutoff-relative days 0..55, resolves one canonical facet profile per stable key, stores one observation per confirmed set, keeps generic court entries in a separate entry-level channel, and preserves `(date, sessionStableKey)` session occurrences plus distinct training days. The ledger is not consumed by planner authorities and is not persisted or serialized.
- Canonical facets are sourced only from the existing physical-quality catalog, MOVEMENT_PATTERN/MOVEMENT_EVENT relations, intrinsic exercise laterality, the core catalog, and the badminton objective catalog. Integrity records CONSISTENT/PARTIAL/CONFLICT and laterality contradictions without repairing them. Existing badminton practice-load arithmetic is reused through lossless per-entry contributions.
- Added sentinel coverage for independent facet queries, bilateral/unilateral lower work, vertical/horizontal pull, posterior-chain hinge, trunk patterns, court separation, reactive SSC, leg-curl hypertrophy, source identity reuse, bounded history, profile reuse, sessions, and training days. Added a regression proving per-entry court contributions sum to the existing raw calculator.
- Verification: direct Kotlin compilation of all changed production/test sources passed; direct JUnit execution passed 12/12 tests; protocol documentation validator passed (9 families / 36 protocols); `git diff --check` passed. The focused Gradle test task and full planner suite could not start because this Windows environment's Gradle daemon failed with `java.io.IOException: Unable to establish loopback connection`. The unrelated metadata-authority Python suite is also blocked by the existing Windows CRLF/hash mismatch for the canonical badminton CSV; no metadata authority file was changed.
- Updated the metadata/planner protocol index, PROGRAM-BUILDER overview to 3.29.0, metadata-authority documentation, and this worklog. No app-version bump or planner-output authority was mixed into the implementation.

## 2026-09-21 — Canonical physical-quality and movement metadata repair

- Start SHA: `f76776c8189327acd427a10ffdd1768b0e08a674`; fetched `origin/main`, confirmed a clean current main, and kept this repair local without pushing.
- Scope is canonical metadata only: the workbook remains the authoring source for the Bulgarian bootstrap laterality/tag and the inverted-row movement relation; the separately reviewed physical-quality asset adds 14 PASS direct-capability rows for the eight lunge/split-squat variants, two unilateral step variants, and two leg-press variants. Core and badminton relation ownership remains unchanged, and the one-leg leg curl remains untouched.
- The exporter now carries the separately reviewed physical-quality asset through deterministic generation and manifests its row count/hash, preventing a canonical export from dropping that reviewed relation layer. Generated bootstrap, movement relations, display-resource manifest, and canonical manifest were regenerated together.
- Final verification: authority validator PASS; deterministic exporter `--check` PASS; Python metadata suite 12/12 PASS; focused Android suite 49/49 PASS across `CanonicalExerciseMetadataRepositoryTest`, `CanonicalAnalysisAuthorityTest`, `PostGenerationAuthorityFreezeTest`, `PersonalizedPlannerParityTest`, `RegionalAuthorityBoundsTest`, and `BoundedMaterialDemandTest`; protocol documentation validator PASS (9 families / 36 protocols); `git diff --check` PASS.
- `TrainingRepository` loads the repaired physical-quality catalog into `PersonalizedProgramPlanningService` for the existing shadow analysis path. No selector, scheduling, prescription, or production planner implementation changed; the parity and authority-freeze regressions remain green.

## 2026-09-20 — Experimental capacity permits work; bounded demand authorizes it

- Start SHA: `62078a92ff936e37e1705a85a8e3b61ec75dbc0f`; fresh fetch, local main equals origin/main, clean before adding regressions. Protocol at start: 3.27.0.
- Pre-edit path inspection: MaterialDemandResolver uses existing selector, equipment/exclusion/tissue/time gates and one legitimate candidate per owned gap (foundational gaps may select several). It creates candidate targetSets; typed merge separates exact regional owners while ordinary merge preserves existing max-of-request semantics. Material candidates sort resistance-first, descending priority, stableKey; at most one existing nonmaterial optional candidate follows funded continuity/material work.
- Frozen FiniteExecutionAllocator atomically admits full minimums inside capacity minus core reserve, then raises ONLY already-selected flexible candidates round-robin until max(spent, round(capacity * structure share)). Deferred indexes are never reconsidered in that loop. Regional indexes are excluded from flexibility; ordinary resistance indexes remain flexible. gapItems copy those enlarged integers into targetSets; capacityCandidateTrace then re-prescribes funded quantities. This is the exact candidate inflation path.
- No independent per-candidate expansion maximum was found: ResistanceVolumePlanner's normal-week baseline, day release, time/useful-demand ceilings are aggregate volume bounds, not authority to enlarge a particular material candidate. Canonical prescriptions normally use targetSets directly. Novel resistance prescriptions require at least two sets; reviewed performance prescriptions can be indivisible. Those are shape/atomicity constraints, not spare-capacity expansion authority.
- FrequencyDemandProvenance carries original prescriptions and capacity-rejected residuals. FrequencyExpansionPlanner considers these before independently authorized retained incumbents and uses subsets/compatible re-prescriptions; extra days bound executable release, not original demand. ResidualCompletion restores exact parents first, but its later semantic substitute loop has same-key rather than per-owner ceilings and may create alternatives. It needs a bounded experimental owner boundary. Placement/rebalance/reflow can move/drop/restore authorized shapes; they cannot authorize additional demand.
- Test-first fixtures call actual PersonalizedProgramBuilder.buildCore through its existing capacityOverride seam, exercising real prescription, placement, residual completion and balancing. The public real-builder regional hard-cap regression remains unchanged. Cases 19/(5,6,8) and 19/(5,4,4) without continuity already have correct numerical totals in the frozen kernel because its share ceiling is <=62%; they must not be falsely claimed as numerical inflation reproductions. New audit-contract assertions and separate selected-ordinary inflation/deferred fixtures distinguish those findings.

- Pre-production RED: five actual-builder tests, four failures and CONTROL pass. Deferred capacity19: regional A5, ordinary B5 (max4), C0 (max10), total13. Exhausted capacity40: A5/B9/C8, total25 (ordinary maxima4/4). Cases A/B already numerically19/13, but failed the missing maximum/unused-capacity audit contract. CONTROL fingerprint captured before editing production: `dee9d47df5990278160a076c6627c1cb16f7ffd7d2778505e0c15a7ab9d2fb7c`. Private red XML/log retained outside Git.

- Implementation: experimental `BoundedMaterialDemandAllocation` resolves exact regional max or original ordinary targetSets max, rejects canonical shapes above that max, invokes the unchanged atomic finite pass with no flexible expansion, and reconsiders deferred owners via existing canonical `frequencyPortion` rules. Equipment/exclusion/metadata/tissue gates and downstream feasibility remain active. Original bounded prescriptions travel through frequency provenance; experimental residual completion permits exact parent restoration only. Per-owner funded/materialized checks run after completion and final frequency/reflow. CONTROL returns through the original path without the bounded audit; frozen files/hashes are unchanged.
- Initial GREEN: all 12 new regressions plus all 12 existing RegionalAuthorityBoundsTest tests passed. Case A capacity19 -> A5/B6/C8, unused0; B -> A5/B4/C4, unused6; capacity10 -> A5/B4/C1; deferred -> A5/B4/C9 plus continuity1; exhausted capacity40 -> A5/B4/C4 plus continuity3, unused24. CONTROL's captured synthetic fingerprint remains exact. Supplemental coverage verifies public-builder explicit frequency, original ordinary subset release, exclusion, canonical minimum rejection, indivisible variant deferral and exact ordinary restoration without semantic filler.
- First required focused run: 112 tests / 13 classes, zero failures/errors/skips, including the actual private-backup comparison, exact restoration, CONTROL parity, isolation and freeze checks. The final observation-only refinement distinguishes total unfunded legitimate demand from the bounded-material remainder; the full run was deliberately interrupted to rerun final-source focused/real and full verification, not recorded as a successful run.
- Real backup: CONTROL exact rows/request/fingerprint match 62078a92 (`805c90244c1bac27218aad2f7003566c80b790d2b21417716b973bfdc2620c8f`). Experimental material bench owner now requests/maxes/funds/materializes2 instead of13, with identical canonical reps/load/rest/source. Capacity35, legitimate demand40 (= material2 + original continuity35 + optional3), funded/materialized35 (= material2 + continuity33), unused0, total unfunded5, bounded-material deferred0, capacity overrun0. Experimental fingerprint `8dbe76bb191eeb55b245f21d89321f3a562c2abe8ab69e530965bbae9124318f`; A has31 resistance +2 badminton +2 athletic; B has30 +2 +3. Differences follow bounded material demand and restored original continuity, not forced regional changes. All seven regional diagnoses retain recovery HOLD, authorization/materialization/overrun0.
- Separate diagnostics: strict final OFI days A=78/93/78/95/77 (five infeasible), B=84/96/95/94/76 (four infeasible, Sunday feasible). Numerical loads/cautions change with legitimate redistribution; this is not a claim of strict OFI feasibility. Tissue has no blocked units and the same unresolved dead-bug key `ex_d5bdffe1` (moves from Tuesday to Thursday); weekly tissue remains false. These pre-existing consistency issues are not repaired or hidden. Optional real-backup E2E rerun still fails the unchanged `Explicit anti-rotation assistance must actually execute` assertion; the test and authority are not weakened. Required focused verification is green; the optional diagnostic remains separately reported.


- FINAL verification on the final source: focused 112 tests / 13 classes, 112 passed, 0 failures/errors/skips, including the real private-backup A/B and exact prior CONTROL rows/request/fingerprint comparison. Full `testDebugUnitTest`: 1,899 tests / 307 classes, 1,895 passed, 0 failures/errors, 4 unchanged optional-private-artifact skips. `assembleDebug` PASS (combined full-test/build run successful). Protocol validator PASS (9 families / 36 protocols); Community/Cloud Node contract tests 9/9 PASS; `git diff --check` PASS. External Windows test JVM isolation (Temurin17, forkEvery1, two forks) is retained outside Git; no repository runtime or freeze manifest changes. All 12 new tests and all 12 regional-bound tests pass. Test results, per-owner synthetic/real audit and known optional anti-rotation failure are included in the delivery artifacts; private backup/raw logs remain outside the repository.


## 2026-09-20 — Regional hard maximum, owner attribution and recovery intervention gate

- Start SHA: `4dab3209d5bfec859ef1c2a8d6598426880c4719`, fetched/reset main matched origin/main with a clean tree before edits. Same private backup used for the preceding audit is retained outside Git; no backup, roundtrip, private JSON or TXT is part of this change.
- TEST FIRST: before any production edit, `RegionalAuthorityBoundsTest` ran 10 tests: 7 intentional assertion failures, 3 passes. Actual red XML/log retained privately. Real builder spare-capacity regression requested/authorized 5 but funded 19 (expected <=5, exactly 5 when feasible); merge ordinary 9 + regional 5 produced regional 9 (expected separate 9/5); prescription request 9 manufactured 9 from authorization 5 (expected rejection/subset); projector ordinary 2 + regional 5 reported 7 (expected 5). Stable, negative and insufficient response plus current recovery each returned RESTORE_STRENGTH_EXPOSURE (expected HOLD_FOR_RECOVERY). Positive response preserved, and non-recovery exposure/morphology decision controls passed before the fix.
- Prior exact-backup evidence identifies the actual 5 -> 9 -> 11 path: candidate trace still requested 5 and carried a 5-set regional prescription, but finite material funding was 9; `gapItems` adopted 9 and `authorizedPrescriptionFor` cycle-copied the 5-set source to 9. The final stableKey-wide projector then added 2 ordinary sets and reported 11. AUTO frequency was unchanged, so expansion did not cause that overrun. StableKey merge was a separate reproduced latent route to relabel ordinary quantity as regional.
- Fixed orchestration only: exact regional owners remain separate during merge and are excluded from the frozen allocator's flexible expansion index set. Authorized prescription lookup rejects requests above the original size; subset contents/rest/source remain exact. Capacity traces and frequency expansion retain the earlier typed, subset-only provenance fix. Exact residual restoration uses authorized parents; semantic completion cannot re-prescribe bounded regional owners. Post-split/reflow preserves parent identity and a per-week assertion checks the final untrimmed total against the original maximum. `ExecutionAllocationPlanner.kt` and finite allocator semantics are unchanged.
- Final projection follows canonical `authorizedDemandId` where available, otherwise exact `RegionalSelectionIdentity`, never stableKey alone or role substrings. It reports actual compatible regional units, ordinary same-key units, shortfall and overrun; invalid 6/5 audit reports 6 and REGIONAL_AUTHORIZATION_OVERRUN with overrun 1, without hiding the excess.
- Decision order preserves positive response first; otherwise current recovery constraint gates HOLD before sport/specificity/exposure/morphology. Causal diagnosis is unchanged. HOLD has NONE numeric authority and zero new residual/authorization/materialization. Added nonvacuous multi-region ADD/RESTORE invariant coverage, all-real-traces assertions, exact CONTROL baseline comparison, and 5-authorized/3-funded frequency subset regression.
- Focused final verification PASS: 101 tests across all 13 required/new classes, 100 passed, zero failures/errors, one existing optional private-Python parity skip. New bounds suite: 12/12 passed, including each original red assertion and the added global multi-region/subset checks. Initial added multi-region fixture produced NO_EXECUTABLE_PLANNING_DEMAND because its sparse history provided no scheduling capacity; supplied deterministic sustained history, leaving all assertions and production code unchanged, then reran all 13 classes successfully.
- Same-backup final audit PASS, including save/restore annotations and full CONTROL week-one row/request/fingerprint equality with the previous private audit. CONTROL fingerprint remains `805c90244c1bac27218aad2f7003566c80b790d2b21417716b973bfdc2620c8f`. All seven regional traces now HOLD under current recovery plus insufficient response, with residual/authorized/materialized/overrun all zero. Ordinary compatible strength work remains 2 units in each of LOWER_KNEE and POSTERIOR_CHAIN. Both A/B have 31 resistance sets, zero regional additions, 2 badminton and 2 athletic bouts; A/B final rows are identical. Quality capability views remain overlapping, not additive volume.
- Strict final feasibility remains a separate pre-existing follow-up: both A/B fail day OFI checks and tissue projection (unresolved exercise metadata); this task does not alter those authorities or claim production readiness for B. Detailed private A/B program, target/owner and feasibility reports are outside Git.
- Opt-in real-backup E2E rerun: FAIL at the unchanged `Explicit anti-rotation assistance must actually execute` assertion, matching the previously documented baseline. The 3-day program contains `cable_pallof_press`, selection role PERFORMANCE_CONTINUITY, candidate audit MATERIALIZED_CONTINUITY; band Pallof/landmine anti-rotation are FEASIBLE_ALTERNATIVE. `supportiveGapCodesByStableKey` is empty. Current gap is BADMINTON_DEVELOP_ANTI_ROTATION (LOW/nonmaterial), while the assertion requires BADMINTON_UNDERREPRESENTED_ANTI_ROTATION in executed support provenance. This is an existing gap/provenance expectation mismatch requiring separate follow-up, not absence of the exercise and not a reason to weaken the assertion. The opt-in diagnostic failure is distinct from the standard suite and required focused run.
- Final standard `testDebugUnitTest assembleDebug` PASS on the final production source: 1887 tests across 306 classes, 1883 passed, zero failures/errors, four unchanged opt-in/private-input skips; APK assembly succeeded. This includes historical CONTROL/Legacy parity, authority freeze, isolation and all 12 new bounds regressions. Local Windows execution uses an external JDK 17 per-class test-worker init script; repository build/test configuration is unchanged. The earlier incomplete full run was superseded after adding the new identity/overrun fields to audit JSON serialization.
- Final-source exact-backup audit rerun PASS (1 test, no skips), including unchanged CONTROL full fingerprint/representative rows, every regional trace invariant and recovery HOLD assertion. Protocol validator (9 families/36 protocols) and git diff --check passed. Local result logs/XML and private detailed reports remain outside Git; push-triggered final-SHA CI is verified separately.
- First post-edit compilation found a missing ProgramSkeletonItem import in the new owner helper; corrected before rerunning. This was a compile failure, not a regression green result.
- Protocol PROGRAM-BUILDER-OVERVIEW is 3.27.0; registry and index agree. Protocol validator passed (9 families, 36 protocols). Final test and real-audit outcomes are recorded above. Experimental B is not promoted; OFI/tissue and the pre-existing anti-rotation assertion remain separate diagnostics.


## 2026-09-14 — Record single-confirmation persistence

- Baseline: clean main == fetched origin/main at `5e578b019dcc6a7ca72fb6256d7044d7fd1b7df5`.
- Root cause: Record row input/focus-loss callbacks sent entire captured WorkoutSet copies. A late numeric edit could restore an old confirmed=false after the confirmation transaction had already persisted firstConfirmedAt and incremental displayOrder. Ordering did not lose its write; confirmation was overwritten independently.
- Record UI now sends explicit RecordSetEdit field intent, including bulk edits and suggested weight. RecordMutationService merges only those fields into the latest stored set inside the existing confirmation/order transaction. Confirmation changes only for explicit CONFIRMATION intent; bulk copy-values does not include it, copy-values-and-status does. No ID or source/binding field is copied from a UI snapshot.
- Current displayOrder remains presentation authority. Only the newly performed entry is inserted after the last other started entry (or first); manual drag and relative ordering remain unchanged. Explicit unconfirmation remains supported; timestamps do not become an ordering authority.
- Existing numeric normalization and focus-transition suppression remain intact; a fresh-storage no-op returns without DAO writes or derived refresh. No debounce, delayed reorder, optimistic confirmation, schema, backup, timer, planner, numerical analysis or progression-policy change.
- Reproduction: the lower-C regression using the former whole-set call passed its ordering assertion but failed confirmed=true (actual false); 9 tests / 1 intentional red failure. Switching that callback to REPS intent fixes the same sequence. Added all-field stale-callback, explicit-unconfirm, multiple-set identity, unchanged-order, Compose callback-intent and file-backed DB-close/reopen coverage.
- `./gradlew testDebugUnitTest --tests '*Record*' --no-daemon`: 117 passed, zero failures/errors/skips. Protocol validation: 8 families / 34 protocols passed. Localization authority passed; localization audit initially detected stale source-line references, then official `localization_audit.py --write` regenerated only the UI inventory and revalidation passed. No translated text changed.
- `./gradlew testDebugUnitTest assembleDebug --no-daemon --continue`: SUCCESS, 1,706 total / 1,702 passed / 0 failed / 0 errors / 4 optional-input skips (FrequencyExpansionRealBackupTest, TrainingStateParityTest Python-fixture case, RealBackupPersonalizedPlannerE2eTest, TrainingStateRealBackupComparisonTest). No optional inputs were enabled for this unrelated Record fix. Legacy frozen parity, planner isolation and existing personalized parity passed. Local Windows JBR test execution used JAVA_TOOL_OPTIONS=-XX:TieredStopAtLevel=1; no runtime/build policy changed in the repository.
- `git diff --check` passed. Excluded production authorities remain unchanged. The exact lower-entry / one confirmation / move / still confirmed / database reopen scenario passes in persistence tests; the actual row callbacks are covered by Robolectric Compose, not a physical-device claim. No standalone Record mutation/order canonical protocol exists; the existing ordering worklog is updated rather than creating a new protocol. No remote push requested or performed.

## 2026-09-13 — real progress through final reflow

- Fetched and fast-forward checked clean main == origin/main at e14fa47968f13d956eb33bbdee7ae3f34b9d26b2. Scope is generation progress only; previous summary/editor UI and planner numerical/search authorities remain unchanged.
- Compressed pre-reflow milestones below 65 (5/10/15/22/30/38/44/49/55/60/62/63/64), reserved 65–96 for applicable reflow, retained FINAL=98/COMPLETE=100. Small transient update overload preserves existing stage reporter callers and NONE. Runner applies the existing monotonic guard to both overloads; no persistent field or database change.
- Real events: applicable entry 65; representative ready 68; reference OFI/tissue validation 70; first round starts 72, completed row comparisons through 84; existing lazy tissue validation 84–89; accepted move 90; later rounds 90–92 and validations 93–94; mirroring/final checks 95; successfully returned result 96. Later unknown rounds saturate without going backward and may update phase messages. No fake timer, extra candidate/gate evaluation, changed ordering, altered cache, new search limit or simulated fast-path work. Optional candidate x/y display omitted.
- Added active/NONE full reflow result and operation-count equality test, real validation event and second-round assertions, monotonic update tests including virtual-time inactivity, stage-range/no-timer guard, and large-font progress rendering through 98/100. Existing exhaustive-reference, no-split and 29-persona tests remain unchanged except replacing the obsolete single-96-milestone expectation.
- Added eight Korean/English phase messages through the canonical localization exporter; summary hierarchy, Details behavior, editing scope and exercise rows are untouched. Protocol patch 3.16.2 documents transient execution milestones only.
- Focused run passed 40 tests: reflow 17, runner 6, progress UI 7, historical planner parity 10 (29 personas), zero failures/errors/skips. Active/NONE complete result and operation counts match; actual tissue callbacks occur below 96, a second round is observed after a move, and progress is monotonic through 98/100. Added a separate 320dp/fontScale 1.3 validation-message overflow test to the full run; 411dp/fontScale 1.3 milestones already passed. No candidate x/y UI was added.
- Localization regeneration shifts many generated-catalogue inventory line references and chunk boundaries. CSV comparison excluding sourceLineOrSymbol confirms zero old semantic rows removed/changed and only 26 added inventory rows; no unrelated translations were rewritten. Deterministic authority/audit and protocol validation passed.
- Full `testDebugUnitTest assembleDebug --no-daemon --continue` passed: 1701 total, 1697 passed, zero failures/errors, 4 unchanged optional private/Python input skips. Focused classes in the full run: reflow 17, runner 6, progress UI 8, historical parity 10; all passed, including new 320dp large-font message overflow test. Legacy 360 matrix, historical 29-persona fingerprints, source freeze/isolation and existing progression/Q/C/R tests passed unchanged. APK assembly, protocol validation (8 families/34 protocols), localization authority/audit and git diff --check passed. Local C1 JVM option retained to avoid the previously diagnosed Windows JBR C2 crash; no repository runtime workaround. No device timing/thermal claim, no golden updates, no release keys or tags.

## 2026-09-13 — Stage 3: structured and collapsible planning summary

- Started from clean main == origin/main 3f4ba4eab0e4443e2f4ff2659ebe140a72762dbb only after the Stage 2 push/fetch verification. Stage 2 hosted run: 34700986649.
- Replaced raw decision rendering with PlanningSummaryPresenter -> five-section PlanningSummaryUiModel -> PlanningSummaryCard. Observed classifications/confidence, identified needs, actual transition actions, numerical allocation and meaningful limitations have separate typed owners. The card defaults collapsed, supports Details/Collapse, and saves expansion state.
- Movement needs merge exact MovementCoverage keys across gap, representation and secondary sources; badminton needs merge exact canonical objective keys including drop/development/underrepresentation protocol tokens. Exercise transitions merge exact stableKey, retaining distinct structure/dose actions. Evidence-source sets are retained for tests. No fuzzy/name parsing or changes to the domain decision.
- Known GAP fallback tokens only fill missing needs; exact reviewed legacy constraints map to localized limitation categories. Unknown raw reasons/debug strings remain in audit data rather than leak into UI. Generic positive observations are excluded from limitations. Typed trace still exposes high-OFI split cautions, exact shortfall/rollback and session limits; minimal expansion does not invent an unavailable numerical amount.
- Allocation preserves existing numeric budget fields, including fractional baseline sets, structured badminton and athletic-performance bouts. No mutation of generated rows, prescriptions, Q/C/R, original fingerprint or planner math. Korean and English presentation records generated through the official authority; no hand-edited generated English resource.
- Initial focused build caught an invalid test import of the member getOrElseNullable, not a production compilation error; removed the import and reran. New tests cover semantic deduplication/section ownership, neutral unknowns, input immutability, saveable collapsed/expanded state and Korean/English 320/411dp at fontScale 1.0/1.3 with text-layout overflow checks.
- First executable focused run: presenter 7 passed, Compose 1 passed/1 failed. Diagnostic rerun measured title size 103x24 versus paragraph width 288 (width overflow, no height overflow). Summary text rows now explicitly fill the available width rather than use tight intrinsic width; no truncation, relaxed overflow assertion or narrower font workaround. The same layout test is rerun after this production presentation fix.
- Focused rerun passed all 9 tests (7 presenter, 2 Compose), zero failures/errors/skips. Layout test covers all 8 Korean/English x 320/411dp x 1.0/1.3 combinations with unchanged overflow and line-count assertions. Details state survives saved-instance restoration and exposes exactly five section tags before collapsing. Stage 2 hosted run 34700986649 completed successfully.
- Full `testDebugUnitTest assembleDebug --no-daemon --continue` passed: 1698 total, 1694 passed, zero failures/errors, the same 4 optional-input skips (FrequencyExpansionRealBackupTest, TrainingStateParityTest optional Python fixture, RealBackupPersonalizedPlannerE2eTest, TrainingStateRealBackupComparisonTest). Historical 29-persona and Legacy 360 parity, source freeze/isolation and progression persistence passed. Protocol validation (8 families/34 protocols), deterministic localization authority/audit and git diff --check passed. Stage 3 data/analysis production directories are byte-unchanged from its baseline; no goldens or source-freeze hashes were updated. UI evidence is Compose/Robolectric, not an actual-device screenshot or thermal benchmark.

## 2026-09-12 — Stage 2: generated Record-Based structural editing scope

- Started only after Stage 1 ca3b76983396348be8bf9c668c90b492f3752712 was pushed, fetched and matched clean main. Stage 1 hosted run 34700219350 subsequently completed successfully.
- Generated Record-Based preview defaults to Apply to all weeks and hides the week selector; individual-week mode restores it. Scope is saveable UI state. Non-isomorphic or ambiguous drafts force individual-week mode with a localized explanation, without overwriting data. Legacy and the existing generic saved-program editor retain their previous routing.
- Extended RepresentativeWeek with editor-only structural correspondence. Exact authorized parent/chunk plus canonical stableKey/variant/template slot own correspondence; unowned duplicate keys are rejected as ambiguous, not matched by name/order. Existing planner derive/mirror is unchanged. Structural edits map to each original row, never clone week-one prescriptions or bindings. New manual rows get distinct local IDs and use existing progression reconciliation.
- Apply-all add/delete/day move/order/day selection operates on relative weekdays. Set/rep/load edits remain current-week-only and are labeled as such. Moves/order retain each week's prescriptions, local IDs, bindings, session keys, split origin and original scheduling audit; explicit user deletion removes the requested rows without rewriting original authorization. Actual edited coverage is not falsely claimed unchanged after deletion.
- Focused tests: 20 passed, zero failures/errors/skips (scope model 5, narrow Compose/saveable scope 2, editor model 3, progression persistence 9, split-parent progression 1). Four/five-week fixtures cover structural actions and varying prescriptions; Room save/reload verifies moved rows retain week-local doses and progression session/logical IDs. Initial test compilation caught unsupported DpRect.width usage; corrected the test to right-minus-left and reran successfully.
- Korean/English scope, divergence and current-week prescription copy added through the localization authority; regenerated assets and localization audit passed. Protocol 3.16.0 documents the new editor semantics; registry audit SHA is the input Stage 1 commit. No schema, physiological formula, generated planner decision or Legacy source change.
- Full `testDebugUnitTest assembleDebug --no-daemon --continue` passed: 1689 tests, 1685 passed, zero failures/errors, the same 4 optional private-input skips; APK assembly passed. Historical 29-persona and Legacy 360 parity, source freeze, isolation, split/Q/C/R and progression suites passed unchanged. Protocol validation (8 families/34 protocols), localization authority/audit and git diff --check passed. No actual-device visual run claimed; narrow 288dp content / 320dp configuration at fontScale 1.3 was verified with Compose/Robolectric.

## 2026-09-12 — Stage 1: exact 96% post-split evaluation optimization

- Clean main fetched/fast-forward verified at 8642073da005ed1391f19e460f6990fd85526551. This stage must be verified, committed and pushed before starting editor scope or summary UI work.
- Audited PostSplitWeeklyReflow, PostSplitObjective, exact-five primary policy, cyclic same-key spacing, canonical day OFI and chronological tissue projection, lower-stress gate, RepresentativeWeek identity checks and Q/C/R. Old order: structural restrictions -> same-key/time/spacing/lower concentration -> destination OFI -> exact objective improvement -> whole-week tissue -> minimum feasible comparator. Objective was recalculated for an accepted candidate and repeated current states; baseline Q/C/R and lower-stress maximum were also repeated.
- Exact optimization: retain every candidate, unchanged comparator/tie breaks, objective and 128-step bound. Sort improving candidates stably, then evaluate the PASS/FAIL-only tissue gate until the first feasible candidate. This equals the old minimum over feasible candidates; score-affecting OFI stays before ranking. Existing day and tissue caches remain run-local. New full-row objective cache retains prescription, binding, chunk and local identity; baseline Q/C/R and current lower-stress maximum are reused. No approximate OFI/tissue delta, arbitrary top-K or move limit.
- Rejection counts intentionally describe gates actually executed; skipped losing candidates do not fabricate tissue status. Operation counters are invocation-local measurement sinks, not persisted decisions or comparator inputs.
- Test-only ExhaustivePostSplitReflowReference preserves baseline 8642073 algorithm plus counters, never enters production. Stress fixture has four days, fixed 9-set chunks, multiple exact primary rows and supportive rows. Tests compare entire skeleton, accepted moves, objective, Q/C/R and fixed identities, including first-winner pass, rejected-best fallback and no beneficial/legal move.
- Initial test run: 46 tests, one overly strict operation-count assertion failed in the single-beneficial-candidate fixture; exact output assertions passed. Removed only that fixture's unsupported strict reduction assumption; the multi-candidate stress fixture retains strict reduction assertions. No golden or source-freeze updates.
- Focused rerun passed all 46 tests (post-split 17, primary 8, spacing 5, Q/C/R pipeline 2, split allocation 14), zero failures/errors/skips.

| Fixture | Candidates old/new | Day projections old/new | Week tissue old/new | Objectives old/new | Actions old/new |
|---|---|---|---|---|---|
| Four-day multiple-primary/support stress | 18/18 | 20/20 | 8/2 | 29/17 | 1/1 |
| Best ranked candidate tissue-blocked | 27/27 | 22/22 | 9/4 | 39/23 | 2/2 |
| Single useful destination | 6/6 | 8/8 | 2/2 | 11/4 | 1/1 |
| No legal beneficial move | 3/3 | 8/8 | 2/2 | 6/4 | 0/0 |

- Full-skeleton equality includes week-local IDs, prescriptions, bindings and original decision/provenance; separate move sequence, final objective, fixed-chunk and Q/C/R comparisons pass. The test-only oracle copies the exact baseline algorithm, not an alternate production planner. No wall-clock target or claimed device-temperature measurement.
- Stage 1 full `testDebugUnitTest assembleDebug --no-daemon --continue` passed: 1681 tests, 1677 passed, zero failures/errors, 4 unchanged optional private-input skips; APK assembly passed. Historical 29 matrix, Legacy 360 matrix, source freeze and planner isolation passed unchanged. Protocol validation passed (8 families, 34 protocols), git diff --check passed; no localization changes. Local C1-only JVM option avoids the previously diagnosed Windows JBR C2 crash, with no repository configuration change.

## 2026-09-12 — Exact primary-strength scheduling and historical CI repair

- Initial worktree clean; fetched/fast-forward checked main == origin/main at 1f1a3942193ca5b17a7570aa75b69410c9549322. Latest hosted Android Debug Build run 34615103433 confirmed 1667 tests, 1 failure, 4 conditional skips; protocol/whitespace/compilation passed, APK steps skipped. Failure was the historical 29-persona fingerprint assertion, not Android compilation.
- Ran ALL 29 personas before modifying compatibility expectations. Only 28_explicit_madcow_incompatible_badminton differed: historical 0be57586d69b0c15743941c701eae0a14d41a36cbfe03713176988f119abf316 versus baseline d2bc5694f24c0f78d8d6d0691362d5707c8c4ab65fc40e4f91da9b6bfa779005. All empty-active-day audits matched. Independently reran passing historical commit 0f22c771664af50f246408bf5de75ec21e390655 in a detached diagnostic worktree: all 10 parity tests passed.
- Persona 28 has 36 rows over six weeks. Only badminton_drill moved Monday to Tuesday each week (orderIndex 2 unchanged); its placement-derived localId and originalGenerationFingerprint changed with it. The active Mon/Tue/Thu/Sat schedule, all row prescriptions/sets/reps/load/seconds/roles/styles/variants/bindings/selection data and every remaining serialized decision field matched. This is a broad-MAIN placement side effect outside the requested exact-five policy, not a reason to replace goldens. New initiation requires actual primary work; all original 29 exact fingerprints AND empty-day expectations now pass unchanged. Diagnostic snapshot extraction preserves the exact original fingerprint algorithm and exclusions; failures are collected across all personas instead of stopping at the first.
- StrengthPrimaryMainPolicy is the single scheduling owner of barbell_back_squat, barbell_bench_press, ex_a61f1e96 (incline dumbbell press), barbell_deadlift and ex_e41f4c2b (weighted pull-up). RDL, calf, Pallof, rows and overhead press are not members. No name/equipment/proxy/role inference. This does not change progression MAIN or strength ranking.
- Initial placement opts in after authorization, with canonical day/tissue projection and unchanged calendar-spacing checks. Existing bounded rebalance and post-split reflow prioritize primary overlap, then maximum primaries/day, before secondary balance. Mandatory fixed chunks and structured prescriptions remain protected. Existing same-key, time, OFI/axis, lower-stress, tissue and additional gates remain; primary-specific bounded search does not fix the unrelated absolute-OFI loop-entry gap. Rejections and primary before/after metrics are additive trace fields.
- Only reviewed frozen source ExecutionAllocationPlanner.kt changes: thread existing planningState into the post-authorization review; no score, dose, funding or formula edits. LF-normalized SHA-256 7bc2456c6bbfa7662bc27646d3bc51277730a299d72198d42eede412b778a0f0 -> cf89638b399e1997ddf89e790956fb316f09cc19ce9eb4d70322901c96317195. Other source hashes and builder authority prefix remain untouched.
- Private backup audit: cutoff 2026-09-02; same prior UNKNOWN/UNSURE interruption test assumptions (not new user confirmations). Algorithm 5, explicit 4, BASE=46, expansion=0, rollback=0, final=46 before and after. All 12 authorized prescriptions, exact parent shortfalls and weighted Q/C/R records compare identically. No bench or conventional deadlift was selected or invented.

| Actual selected exercise | Before day | After day | Weekly prescription |
|---|---|---|---|
| Weighted pull-up / ex_e41f4c2b | Tue | Mon | 4 sets, 0 kg × 6 |
| Incline DB press / ex_a61f1e96 | Tue | Thu | 3 sets, 56 kg × 6 |
| Squat / barbell_back_squat | Thu | Sat | 3 sets, 142.5 kg × 3 |
| RDL / barbell_romanian_deadlift (not primary) | Tue | Thu | 3 sets, 120 kg × 8 |
| Single-leg calf / ex_5ca7133f (not primary) | Mon/Thu/Sat | Mon/Thu/Sat | unchanged 3+3+3, Q=9/C=9/R=0 |

| Active day | Primary before -> after | Minutes before -> after | OFI before -> after | Tissue |
|---|---|---|---|---|
| Mon | 0 -> 1 | 19 -> 22 | 93 -> 85 | no blocked units |
| Tue | 2 -> 0 | 28.25 -> 25 | 51 -> 93 | no blocked units; existing unresolved shuttle key moved from Sat |
| Thu | 1 -> 1 | 24.25 -> 28.75 | 86 -> 98 | no blocked units |
| Sat | 0 -> 1 | 18.75 -> 14.5 | 94 -> 81 | no blocked units |

- Existing mandatory-split high-OFI warnings remain visible; this is not a claim that every final day is below the ordinary OFI gate. No exception was broadened. Private before/after programs and complete traces remain in ignored build/private-audit/frequency-expansion, not committed personal records.
- First implementation run: 89 focused tests passed (58 bounded, 13 post-split, 7 initial MAIN, 10 parity including all 29, 1 private E2E), zero failures/errors/skips. Additional new tests initially exposed four missing-key fixture errors, corrected without weakening assertions; final verification recorded below.
- Protocol advanced 3.14.0 -> 3.15.0; metadata/physiology, Legacy, records, UI, LOW_WEEK_RATIO and schema/backup unchanged. Audit SHA denotes the verified input baseline, not a self-referencing commit.
- Final focused scheduling run: 90 tests (primary 8, initial MAIN 7, bounded 60, post-split 15), zero failures/errors/skips. Full `./gradlew testDebugUnitTest assembleDebug --no-daemon --continue`: 1679 tests, 1675 passed, zero failures/errors, 4 established optional private-input skips; APK assembly passed. Legacy 360 matrix (2 test methods), isolation 5, source freeze 1, authorized-pipeline 2, frequency demand 3, frequency expansion 11, split allocation 14, residual completion 20, progression session persistence 8 all passed.
- First `testDebugUnitTest --rerun-tasks` attempt failed at the runtime level: JBR 21.0.10 C2 CompilerThread1 EXCEPTION_ACCESS_VIOLATION in jvm.dll while compiling Robolectric AbstractWindowedCursor.clearOrCreateWindow; no ordinary assertion failure was reported. Logs preserved under ignored build/primary-audit/jvm-crash. Retrying unchanged tests with process-local JAVA_TOOL_OPTIONS=-XX:TieredStopAtLevel=1; no Gradle/workflow/source workaround committed.
- Fresh full rerun with that local C1 option completed successfully (32/32 tasks executed, 7m23s): 1679 tests, 1675 passed, zero failures/errors, same 4 optional skips. Historical 29, Legacy 360, isolation and source freezes again passed. Optional skips are FrequencyExpansionRealBackupTest (separately passed with supplied CSV), TrainingStateParityTest Python input, RealBackupPersonalizedPlannerE2eTest optional input and TrainingStateRealBackupComparisonTest comparison input; no optional guard changed.
- `python scripts/validate_protocol_docs.py`: passed (8 families, 34 protocols). `python tools/localization/localization_audit.py`: passed with all generated artifacts unchanged. `git diff --check`: passed. Latest pre-commit fetch still origin/main=baseline. One focused commit follows; its final SHA and actual hosted workflow conclusion are reported in the task handoff rather than writing an impossible self-referencing commit SHA into this file.

## 2026-09-12 — Record incremental first-performance insertion correction

- Clean actual origin/main baseline: 2e2334e403019246414efefbe4e78295880478c8.
- Previous Stage 0 incorrectly treated firstConfirmedAt chronology as permanent presentation authority and could undo manual ordering of already-performed entries.
- Current displayOrder is authoritative. On first confirmation only, remove the newly started entry and insert it immediately after the last OTHER already-started entry in current display order (or at the beginning if none). Every other row retains its relative order; no timestamp reconstruction or performed/unperformed regrouping.
- firstConfirmedAt remains historical data and is used only as the started-state predicate. Later sets, edits and reconfirmation cannot restore chronology. The existing manual marker remains presentation bookkeeping; it neither vetoes insertion nor authorizes a full sort.
- Only the existing displayOrder persistence path changed. Manual drag, normal confirmation fields, raw-save/deferred-refresh, planner scheduling, 85% completed-week interpretation, deload exclusion and preflight UI remain untouched.
- Verification: 22 focused tests passed (ordering 5, mutation 8, presentation 6, drag 3), zero failures/errors/skips; compileDebugKotlin and git diff --check passed. Tests include reversed performed manual order plus a new Curl, interleaved unperformed rows, content immutability, C then B, and later-set/edit/unconfirm/reconfirm durability. No full suite or planner/analysis matrix run.

## 2026-09-11 — Stage 2: low-week interpretation and compact questions

- Stage 1 pushed and clean local/remote equality verified at 216039ea4c251c9555c7da94b4680736a6f0209a; 113 focused tests plus one authority-freeze guard passed, compile passed. Final 7-test MAIN rerun also passed.
- Unified strict LOW_WEEK_RATIO .625 -> .85. USER_CONFIRMED intentional deload joins external/event exclusions through the existing excludedFromTolerance authority used by tolerance and execution capacity. Fatigue/other/unknown stay included; raw physiological history is unchanged.
- One scrollable preflight dialog now uses typed short labels, single-line ellipsized collapsed rows and full-option dropdowns. Answers stay parent-owned; required validation, frozen submission, prepared retry and progress transitions are unchanged. Korean/English assets are generated through the localization authority.
- Initial focused run: 28 tests, two failures (new fixture incorrectly assumed one annotated week; independent Python golden retained the old threshold). Corrected the fixture and changed only the same threshold/cause rule in Python, then regenerated the two related goldens.
- Final focused run: 37 tests, 36 passed, zero failures/errors, one expected optional private Python-artifact skip (WGTD_COMPARISON_DIR unset). Includes 12 Compose question/progress tests, three prepared-retry tests, 13 correction tests, eight training-state tests and one freeze guard. Narrow Korean 320dp rows remain one line at fontScale 1.3; selections survive scrolling/recomposition. Python 24 raw-input + seven run-local cases passed; localization 10 tests and deterministic authority/audit passed.
- compileDebugKotlin and final assembleDebug passed. Protocol validation (8 families/34 protocols) and git diff --check passed. Full unit suite, 29-persona, Legacy 360 and full backup frequency matrix intentionally not run, as requested. No private backup, audit outputs or signing material committed.

## 2026-09-11 — Stage 1: MAIN scheduling responsibilities

- Stage 0 pushed and local/remote equality verified at 0f22c771664af50f246408bf5de75ec21e390655; its 18 focused tests and compile passed.
- Shared future/final MAIN role rule, MAIN-only bounded initial placement (overlap/max-count/cyclic 3-day streak),
  normal MAIN+CORE whole-item mobility in existing general rebalancer and split-specific reflow.
- Funded/deferred items and prescriptions are not changed by the initial placement review; non-MAIN layout stays fixed.
  Non-MAIN CORE, structural variants/bindings and mandatory chunks remain protected. Primary spacing authority unchanged.
- Focused scheduling/rebalancing/split tests and exactly one four-day private-backup audit; no full matrix.
- Verification: 113 focused tests passed, then the final search lower-bound refinement passed all 7 MAIN policy tests again; compileDebugKotlin, protocol validation and diff check passed.
- Four-day private audit: MAIN counts Mon/Tue/Thu/Sat = 3/3/4/3; squat Thu, weighted pull-up and incline dumbbell press Tue, calf Mon/Thu/Sat 3+3+3. The controlled overlap fixture improves excess 1 to 0. No private backup/report is committed.

## 2026-09-11 — Stage 0: actual first-performance ordering

- Clean actual remote baseline c3e43a1273c8b725589fc905ba0f1de35debf415, local/remote SHA equality verified.
- Manual drag remains persisted presentation order but its date marker no longer vetoes first-confirmation sorting.
- On the first confirmation only, timestamped entries sort by firstConfirmedAt before unstarted entries in prior display order.
  Later confirmations/edits/reconfirmation with an existing first timestamp do not introduce chronology events.
- Only displayOrder is written by the ordering operation; normal confirmation, raw durability and deferred derived refresh remain unchanged.
- Focused ordering/mutation/presentation/drag tests and compileDebugKotlin are the stage verification scope; no full matrix.

## 2026-09-10 — Post-split weekly reflow and primary-anchor calendar spacing

- Second focused change after prepared-retry commit 83d1bd31e70ccb8c33ad84a98edc4c6f3f50f11c.
- Verification history: sandbox-change KAPT cache-JAR access failure resolved when full access was restored.
  Initial full run exposed a stale compatibility inventory and inclusion of the new additive trace field in the historical
  reflection fingerprint. Regenerated the compatibility inventory and excluded only the additive trace (like existing traces);
  historical item/prescription/schedule comparisons and the original golden bytes remain unchanged.
- Focused final components: retry 3, spacing/restoration 5, reflow 13, independent AUTO/3/4/5 backup audit 1 passed.
  Production reflow now applies a legal whole supportive-item move in the five-day private fixture; other frequencies remain
  reviewed/no-beneficial-move. Fixed split chunks and Q/C/R remain unchanged. Private records/reports stay ignored, not published.
- Final verification (2026-09-11): testDebugUnitTest 1,651 total, 1,650 passed, zero failures/errors, one optional
  private Python-assessment comparison skipped because its separate artifact was not supplied. assembleDebug passed.
  Unmodified 29-persona golden and Legacy 360-case parity passed; frozen Legacy sources 10/10, protocol 8 families/34 entries,
  localization tests 10/10 and deterministic generation checks passed; git diff --check passed.
- Central observed continuity/resistance/major-coverage predicate enforces cyclic weekday distance >=2;
  no MAIN-only or exercise-name inference. Canonical high-set chunks remain exact with visible shortfall if spacing is impossible.
- Production post-split stage runs after restoration and existing rebalancing, once after expansion rollback completes.
  Fixed chunks are immutable. Whole ordinary MAIN rows may move, but prescription, provenance, Q/C/R and progression remain unchanged.
- Finite strict BalanceObjective/major-dispersion improvement with canonical destination OFI/time, chronological/current tissue,
  same-key/spacing/equipment/eligibility and lower-concentration gates. Missing authorities fail safe with explicit trace.
- Separate PostSplitReflowTrace retains before/after metrics and moves; no-split returns the original result.
  Real-backup audit now independently restores AUTO/3/4/5 cases using unchanged UNKNOWN/UNSURE test assumptions.
- Protocol 3.12.0 documents placement policy only. POST_SPLIT_REFLOW 96% Korean/English generated through localization authority.
  No Legacy, physiological formula, ranking/dose, progression calculation or persistence/backup schema changes.

## 2026-09-10 — Prepared-generation retry ownership

- Clean current origin/main baseline 5f78972d3f3bf3f9a2c91f925d26ab03218fb7ce, fetch/checkout/ff-only verified.
- Editor-owned transient retry payload retains exact preflight and copied confirmed answers after generation failure.
  Failure-card Retry routes to the prepared payload; preparation failures still rerun preparation. Success/new/cancel clears it.
- Production retry-state + actual single-flight runner tests cover failing generation, identical retry inputs, mutable UI answer
  isolation, duplicate Retry, prepare failure and cleanup. Actual PlanScreen wiring is source-guarded; no Room/backup changes.

## 2026-09-10 — Record-Based preflight-to-progress UX

- Clean origin/main baseline 75207414453386b46876135e31a1784cc9ec069d, fetched/checked out/fast-forward checked.
- Root cause: pending preflight was cleared only in success callback, covering both the progress and failure cards.
- Freeze answers, immediately exit questions, synchronously acquire single-flight Running state, and render a dedicated
  non-dismissible modal with the requested title/body, percentage, progress bar and actual execution-stage message.
- Add transient domain stage callback, ViewModel-owned monotonic state and owning-stage reporting for repeated expansion.
  No timer-derived percentage or planner-result mutation. Success preserves existing editable draft/request/reconciliation flow.
- Remove three Record-Based 15-second timeouts, retain exception handling and lifecycle cancellation; Legacy timeout unchanged.
- Add UI lifecycle/duplicate/rendering tests, virtual-time >15s/single-flight/cancellation tests and reporter-on/off 29-persona parity.
  Private 3/4/5-day audit now checks actual monotonic stage events; private baseline outputs retained under ignored build/.
- Numerical protocol remains 3.11.0; existing protocol overview documents presentation/orchestration only.
- First focused run 25/25 passed (UI/question 10, runner 5, personalized parity suite 10). First full run 1630 tests:
  1628 pass / 1 failure / 1 optional Python-actual skip. Added large-font UI check found Android resource whitespace
  collapsing the explanatory newline; preserve the two requested sentences as separate Text nodes and use native graphics
  for real text measurement. One diagnostic retry lacked ANDROID_HOME and did not execute tests; corrected environment.
- Baseline/private rerun comparisons: all 3/4/5-day program rows, set prescriptions, frequency demand/expansion, split audit
  and tissue projection JSON match exactly. Localization authority/audit generation and 10 Python tests passed with zero leaks.
- Final focused UI/orchestration rerun 16/16 passed (question 5, progress UI 6 including native 320dp/fontScale 1.3,
  coroutine runner 5). Final full testDebugUnitTest: 1630 tests / 1629 pass / 0 failures / 0 errors / 1 optional skip
  because v0131_python_actual.json was not supplied. Personalized package: 223 tests / 222 pass / that same one skip.
- Final assembleDebug PASS (same 4m05s full invocation); 29-persona reporter-on/off parity, Legacy 360 cases and
  10/10 frozen Legacy source validation PASS. Final private 3/4/5-day comparison repeated with all five output sections identical.
  Protocol validation (8 families/34 protocols), deterministic localization generation/audit and git diff --check PASS.
  Compose verification is Robolectric/native-graphics testing; no physical-device generation run is claimed.

## 2026-09-10 — High-set continuity distribution

- Separate stage after verified commit 09ead08af8ba5b76c8f951896a06ec5d3c97d8a4.
- Mandatory eligible straight continuity partitions: 6=3+3, 7=3+4, 8=4+4, 9=3+3+3; exactly two days 9=4+5.
  Existing 1–5 conditional behavior and structured/atomic exclusions remain. Upstream weekly authorization is unchanged.
- Distinct-day search retains exact parent/funding/ownership/rank, rejects time/tissue violations and leaves exact shortfall.
  Exact restoration cannot remerge mandatory partitions. Q/C/R and residual ordering remain unchanged.
- Explicit local parent provenance binds new split progression sessions without name/key-fragment inference, fake style,
  new schema, or regrouping persisted/user-authored session choices. Final generated fingerprint includes automated final placement.
- First focused run: 48/49 pass; real-backup unchanged-save assertion exposed stale initial fingerprint after automatic
  split/restoration. Corrected generation provenance; no user-edit or scheduling semantics broadened.
- User follow-up explicitly chose OFI-advisory complete 3+3+3 placement, not a whole-nine fallback. This override applies
  only to already-authorized mandatory high-set splitting/exact restoration; OFI formula/thresholds and expansion/move gates stay unchanged.
- User also requested reevaluation of moving other exercises with splits fixed. Added a read-only exact-source audit using
  existing MAIN/CORE/structure protection, time/OFI/tissue gates and the existing balance objective; no general loop change.
- Second focused run: 58/60 passed. Five-day fallback exposed save comparison against pre-expansion fingerprint;
  final expansion fingerprint now owns that comparison. The new backup fixture was missing source IDs assigned by the
  production wrapper; fixture now includes source-ID assignment and restores applied entries/sets before execution links.
- Final focused rerun: 73/73 passed. Independent private 3/4/5-day plans retain BASE 46 units; calf parent authorized_6
  materializes 3+3+3 with Q=9/C=9/R=0 on days 1/3/5, 1/4/6, and 1/4/6 respectively. Five-day expansion rolls back
  all 12 extra units under existing OFI constraints, including both conventional-deadlift sets; BASE remains intact.
- Fixed-split single-move review: no permitted beneficial destination in 3/4-day plans. Five-day Pallof press day 1 to 7
  improves the existing balance objective: day 1 minutes/OFI 24.5/91 to 20.75/85; day 7 18.25/39 to 22/49.
  This is an audit recommendation, not an applied production move; the whole-week expansion OFI gate is unchanged.
  High split OFI warnings remain visible, and the existing unresolved badminton event identity is not reported as tissue-safe.
- First full rerun: 1619 tests, 1617 pass, one failure and one optional skip. Existing source guard caught an unnecessary
  overwrite of the initial builder fingerprint. Removed that overwrite; initial provenance remains intact and saved-edit
  comparison uses the existing final expansion fingerprint when present, otherwise the final rebalancing/completion fingerprint.
- Final full verification: testDebugUnitTest 1619 tests / 1618 pass / 0 failures / 0 errors / 1 optional skip
  (private v0131_python_actual.json not supplied); assembleDebug PASS in the same successful 7m03s invocation.
  BoundedDayRebalancer 58/58, 29-persona matrix, Legacy 360 parity, private backup independent 3/4/5-day and lifecycle
  checks PASS. Protocol validation (8 families/34 protocols), frozen Legacy sources 10/10 and git diff --check PASS.

## 2026-09-10 — Full eligible incumbent ranking

- Clean main baseline: f7baebde2bbbe2a2c47a2dd240c29b820ef7d21e, fetched and fast-forward checked.
- Preserve every eligible incumbent before movement top2/global top9 BASE selection, with typed cut provenance.
- Canonical enabled direct strength targets receive +2.0 engineering ranking priority; proxy relations do not transfer it.
- Explicit higher-frequency supply remains tiered: original finite-capacity candidates, then retained cutoff incumbents.
  Own history/style/transition/local-dose/prescription and existing safety gates remain authoritative.
- Private backup artifacts remain under ignored build/private-audit; pre-change reports preserved separately.
- Only the explicitly authorized AthletePlanningStateBuilder ranking freeze is advanced; unrelated frozen authorities remain unchanged.
- Verification: full testDebugUnitTest 1612 tests / 1611 pass / 0 failures / 0 errors / 1 optional Python-actual parity skip;
  assembleDebug PASS; 29 personas, Legacy 360 parity, 10/10 Legacy source verification, protocol validation and diff check PASS.
- Cutoff 2026-09-02 private audit: deadlift 4 sessions/13 sets, UNKNOWN, base 10.95 +2 =12.95,
  movement rank 2/global rank 11, GLOBAL_ANCHOR_CUTOFF. RDL 5/16, POSITIVE, 15.4 +0, movement 1/global 4 BASE.
  Five-day expansion authorized deadlift 2 sets, then removed them under OFI_CONSTRAINT; no preferred output forced.

## 2026-09-10 — Frequency expansion stage 2: explicit useful-demand release

- Stage 1 commit `d6524e84630286cc3ebdf8b86cd907a53ce44faf` was tested and clean before stage 2.
- Only explicit D_user > WeeklyDosePlanner D_algorithm builds protected algorithm-day BASE, then releases
  original FINITE_CAPACITY demand in original rank order up to roundToInt(B * D_user / D_algorithm), user capacity
  and legitimate remainder. No per-exercise multiplier, filler, new candidate score or new Q/C/R unit.
- Typed per-set BASE/USER_FREQUENCY_EXPANSION origins retain exact approved parent IDs, owner and prescription.
  Existing timed placement and 4/5/6 split policy are reused; original prescription authority owns legal partials.
- Canonical standalone OFI plus chronological RCV projection gate fresh user-day placement. The tissue adapter
  captures immutable cutoff inputs, uses typed planned RPE upper bound, actual logical gaps and existing canonical
  ledger/recovery/baselines/Context C. Synthetic exposures never enter Room or personal calibration evidence.
- Expansion relocation precedes normal bounded balancing; every accepted move passes whole-week hard gates.
  Lowest retained expansion rank is reduced/removed on failure and placement is retried, with a strictly decreasing
  finite unit budget. BASE cannot shrink; independent BASE failure is explicitly reported. MAIN and loop-entry unchanged.
- Private production audit at 2026-09-02 with the prior UNKNOWN/UNSURE test answers: algorithm 4 days, BASE 46.
  Explicit 3/4 days remain 46. At 5 days target 58, capacity 49, legitimate queue 3: rank 13 landmine_anti_rotation,
  owner BADMINTON_DEVELOP_ANTI_ROTATION. All 3 were authorized, relocation tried, then removed for OFI_CONSTRAINT.
  Final BASE 46 remains; existing random shuttle drill retains HIGH_SPEED_CAUTION/REACTIVE_CAUTION even with OFI 86.
  The four-day BASE also has day 2 OFI 93 with relative OFI 1.16 (in-band); the general loop-entry issue stays out of scope.
  Actual programs and all traces stay ignored under build/private-audit/frequency-expansion; private CSV is untracked.
- Focused expansion fixture proves 18 < 21 <= 30 units for 3/4/5 days with safe useful demand, plus no-filler,
  partial/atomic, exclusion, OFI relocation/rollback, and missing-projection BASE-floor cases. Tissue integration
  proves unchanged canonical initial state, no writes, distinct classes, and close-vs-spaced recovery behavior.
  Initial test failures (empty fixture history and comparing severity-sorted tissue keys as ordered inventories)
  were corrected in fixtures/assertions; no canonical formula or historical golden was changed.
  Final inspection also caught the tissue UI's top-1/top-2 contributor truncation: projection now uses ALL canonical
  exposure events, never that display summary. A dedicated dominance/omission regression protects this boundary.
- Each 3/4/5-day audit now starts from a separate identical restored DB, with the same seven explicit test answers.
  Reusing a DB had exposed additional older interruption questions after earlier answers were persisted; isolating
  the runs fixes the comparison fixture, without changing production questions. The final raw-event projection
  resolves the triceps exposure correctly; only the shuttle drill remains missing its canonical exposure input.
- Protocol 3.9.0 in existing overview/index/registry. Final testDebugUnitTest + assembleDebug PASS (5m33s):
  269 suites / 1,607 tests, 1,606 passes, zero failures/errors, one existing optional Python actual-output parity
  skip because v0131_python_actual.json was not supplied. New expansion 10/10 and tissue projection 4/4 pass.
  Real-backup isolated 3/4/5 audit, existing save/edit/apply/restart/backup lifecycle E2E and training-state current
  private audit all pass with real input enabled. Includes 29-persona parity, Legacy 360-case parity, progression,
  allocation/ranking/split/residual/QCR/OFI/tissue/Context-C/rebalancing suites. Protocol 8 families/34 protocols,
  Legacy 10/10 frozen-source audit and staged git diff --check PASS. Numerical analysis, assets, app version,
  record mutation, MAIN classification and 7/8/9 split policy remain unchanged.

## 2026-09-10 — Frequency expansion stage 1: capacity provenance

- Clean main baseline `b4e4675b1da3d7f323734458b4f7bf52496a9c23`; prior record-input fix is committed/pushed.
- Retain the existing WeeklyDosePlanner recommendation before explicit override, original material/continuity
  prescriptions and owner/rank/partial-funding metadata. Only finite-capacity rejection enters the recoverable queue.
- Preserve BASE authorized identity and distinguish computed capacity from actual authorized/materialized counts.
- This commit does not enable volume expansion or change record persistence, planner formulas, Legacy or split templates.
- Protocol registry/index/canonical document 3.8.0. Full testDebugUnitTest + assembleDebug PASS (4m44s):
  1,592 tests, 1,589 passed, zero failures/errors, three existing private-input conditional skips.
  Includes new provenance tests and 29-persona historical parity; the old golden only normalizes the newly additive
  trace and restores its legacy mislabeled capacity display for comparison. No golden values or numerical authorities changed.
  Protocol validation 8 families/34 protocols, Legacy frozen-source 10/10 and git diff --check PASS.

## 2026-09-10 — Immediate record persistence, deferred derived refresh

- Clean main baseline: `b4a7cab53a35784da44972889011dda63a240359` (fetch + fast-forward pull).
- Removed full progression/analysis refresh from per-set raw save. Typed database before/after completion
  result preserves the whole-date detector; immediate transaction retains every WorkoutSet field and record integrity.
- ViewModel-owned single worker: incomplete dates only dirty; completion triggers one refresh; completed edits
  coalesce after 750ms of UI idle. An in-flight refresh never owns the next save; later edits schedule a trailing pass.
- PENDING posterior event remains transactional; immutable completion input protects delayed fingerprint checking;
  serialized processing prevents duplicate history. Existing startup revision recovery plus progression/analysis
  rebuild repairs interrupted derived work from durable Room records. No schema/backup/numerical/planner/Legacy change.
- Moved only the progression refresh's expensive tissue read outside its Room write transaction.
- Canonical backup lifecycle, strength event lifecycle and execution progression docs updated; registry adds test/source anchors.
- Focused suites PASS 48/48: record mutation 8, disk persistence/blocked dependencies/parity 5, virtual-time coalescing 5,
  posterior events 14, progression persistence 16. A first parity comparison exposed differing evaluation timestamps;
  fixed the test's exercise/evaluation time (not production recovery math), then reran green.
- Full `testDebugUnitTest` + `assembleDebug` PASS (2m42s): 265 suites / 1,589 tests, 1,586 passes,
  zero failures/errors, three existing conditional private-planner-input skips. Backup/restore, progression sessions,
  fatigue/readiness/tissue, posterior, Legacy parity/isolation suites pass. Protocol validation: 8 families/34 protocols;
  frozen Legacy source check: 10/10; `git diff --check` PASS. Planner, Legacy, analysis formula sources,
  authority assets, schema, backup format and app version are unchanged. No device latency benchmark is claimed.

## 2026-09-09 — Stage 3: Isolated TIME-underload fallback

- Started from clean, fully tested stage 2 `14d98b0b0e610948b6d36d3bb2f6e9161cbdbf8c`.
- Production change confined to BoundedDayRebalancer: after unsuccessful primary MOVE, some TIME<.70 and no TIME>1.30
  enables ascending-time destinations / descending-time movable donors / logical-day ties, first feasible pair's best atom.
  Existing overload route, primary predicates, SWAP predicates, frozen medians, numerical gates and comparison functions unchanged.
- Added explicit action route provenance and integrated exact-dose/QCR invariants for squat 4 and 5 plus gap-owned leg press 2.
- Protocol/index/registry 3.7.2. Private E2E will use current production backup authority and disclose UNKNOWN/UNSURE assumptions.
- Focused stage suite PASS: rebalancer 58/58 (12 new underload tests), integrated pipeline 2/2 and exact restoration 24/24.
  Full testDebugUnitTest + assembleDebug PASS (3m28s): 263 suites / 1,576 tests, 1,573 passes,
  zero failures/errors, three existing conditional private-input skips. Existing 29-persona, Legacy 360-case parity/isolation,
  frozen authority, progression/persistence/backup suites pass. Protocol eight families/34 protocols, frozen Legacy sources
  10/10 and git diff --check pass. Only BoundedDayRebalancer changed in this stage's production diff.
- Updated test harness only: production-supported backup format, independent current comparison audit mode (historical BEFORE
  still frozen), and private production replay with dose/owner/QCR assertions for AUTO/3/4/5-day actual programs.
  Audit output is ignored under build/private-audit/authorized-planner; unknown interruption answers remain test assumptions.
  Private actual-backup E2E is the remaining push gate after this commit; no remote push yet.

## 2026-09-09 — Stage 2: Ownership-aware exact restoration

- Started only after stage 1 commit `7ec418a768a61f4f7c10f5b74b9161e708b0586a` passed the full suite with a clean tree.
- Q now counts explicit demand owners, while C retains canonical semantic coefficients. Multiple owner gap codes
  merge without losing objective ownership; incidental continuity coverage cannot inflate gap Q.
- Added parent-identity exact restoration before semantic additions, original whole-session restoration/relocation,
  canonical 4/5/6 chunks and separate initial/current exact audit. A complete canonical chunk may remain deferred;
  no arbitrary fragment or weekly inflation is permitted. Semantic continuity cannot bypass atomic prescription rules.
- Kept all current hard gates and bounded +1-day eligibility. Representative mirroring retains local identity while
  copying the reviewed restored prescription into every isomorphic week. No persistence or manual-session code changed.
- Protocol/index/registry 3.7.1. Real private audit remains gated until all three production stages and normal tests pass;
  use the current production backup parser and UNKNOWN/UNSURE interruption test assumptions, never raw data in git.
- Full testDebugUnitTest + assembleDebug PASS (4m44s): 262 suites / 1,562 tests, 1,559 passes,
  zero failures/errors and three existing conditional private-input skips. Exact restoration 24/24, existing residual 20/20,
  unchanged rebalancer 46/46, split 11/11 and session persistence 7/7 pass. Existing 29-persona goldens and Legacy
  360-case parity/source isolation/frozen authority SHA guard pass. Protocol eight families/34 protocols, frozen Legacy
  sources 10/10 and git diff --check pass. Two initial fixture ownership/order errors and a +1 fixture ownership error
  were corrected without weakening production assertions. No stage 3 production file or excluded authority changed.

## 2026-09-08 — Stage 1: Split-aware authorized continuity

- Fetched and fast-forward checked main; clean baseline `197567f7c656c59e765d514325aa5fe200cfcfa0`.
  Three sequential behavioral commits requested; no next-stage work before this stage is tested/committed.
  Private backup path supplied externally and exists; never copy it into tracked source. Push gated on private E2E.
- Added an identity-aware wrapper around unchanged timed/finite/capacity authorities. Authorized prescriptions freeze
  before placement; eligible straight continuity can use only 4=2+2, 5=3+2, 6=3+3. Exact set contents preserved.
  Full unsplit wins ties; split requires full coverage advantage or strictly smaller maximum time with no larger lower/impact peak.
- Added parent/chunk provenance and initial-week audit without schema or manual-session authority changes.
  Existing stableKey maps audited: they remain display summaries; occurrence authority is the new atom-to-parent map.
  Repeated chunk instances are matched by identity, never overwritten by stableKey. No physiology or Legacy changes.
- Protocol/index/registry 3.7.0. Ponytail and subagents not used.
- Full testDebugUnitTest + assembleDebug PASS (3m54s): 261 suites / 1,538 tests, 1,535 passes,
  zero failures/errors, three existing conditional private-input skips. Split suite 11/11; session persistence 7/7
  includes generated 2+2 save, file-DB reopen, manual CUSTOM override and all six dated occurrences across three weeks.
  Existing 29-persona goldens unchanged, Legacy 360-case parity/isolation and frozen source SHA guard pass.
  Protocol validation eight families/34 protocols, Legacy source audit 10/10 and git diff --check pass.
  Excluded production files have no diff, including original ExecutionAllocationPlanner and residual/rebalancing stages.

## 2026-09-08 — Bounded TIME-overload destination fallback

- Fetched origin and fast-forward checked main: baseline `0c2d28f00a013cf06286a8f0b3084e5c0a8de9fa`, clean worktree.
  Prior residual-completion and bounded-rebalancing commits remain intact. One new patch commit; no tag or chat signing key.
- Production change is confined to BoundedDayRebalancer MOVE enumeration. No TIME <0.70 plus some TIME >1.30
  enables fallback: TIME-overloaded sources descending ratio/ascending day; other destinations ascending ratio/day.
  Evaluate every atom within one pair using the existing comparator, accept first feasible pair's best single move,
  then restart with recalculated metrics and frozen references. Existing primary enumeration and SWAP predicates stay intact.
- Unchanged evaluator enforces exact whole prescriptions, Q/C/R, non-worsening metrics, strict objective improvement,
  protected CORE/MAIN/session/style/anchor authority, collisions, time/OFI/tissue and lower-impact limits.
  No extra absolute-OFI trigger, Commit-1 change, new physiological formula, UI/persistence/schema or app-version change.
- Canonical Program Builder overview/registry/index updated to 3.6.1. Ponytail and subagents were not used.
- Verification: new fallback tests 15/15; complete BoundedDayRebalancer suite 46/46; ResidualCompletion 20/20.
  Full testDebugUnitTest + assembleDebug PASS (3m20s): 260 suites / 1,526 tests, 1,523 passed,
  zero failures/errors, three existing conditional private-input skips. Personalized parity 10/10 (29 personas),
  Legacy parity including all 360 historical cases and isolation architecture 5/5 passed.
- Controlled actual result (seconds): 140/105/95/90 -> 130/105/95/100, exact ten-second whole atom,
  fixed median 100; Q/C/R, full item and set-prescription invariants and deterministic repeated output passed.
  Additional fixtures cover next destination/source, source/destination ties, iteration with frozen medians,
  in-band and OFI-only non-activation, primary path, unchanged SWAP eligibility, and existing safety gates.
- Diff audit: only one production file changed. LF-normalized prefix through all equations/projection/evaluator/
  comparator and suffix from original SWAP onward match baseline exactly. All excluded production files unchanged.
  Protocol validation PASS (eight families/34 protocols), frozen Legacy source audit 10/10, git diff --check PASS.

## 2026-09-07 — Commit 2: Final bounded day rebalancing

- Started only after clean Commit 1: `295b326d9ba7cb0e9a103dbe747b3b80ffa7a8b0`.
  That commit is not amended/squashed. No push and no chat signing key.
- BoundedDayRebalancer runs after CompletedPlan, uses frozen post-completion TIME/OFI medians,
  independent same-cutoff+1 canonical projections, 70-130% dimensionless band distances,
  lexicographic objective and per-metric non-worsening constraints. It exhausts improving single
  moves before evaluating pair swaps; whole prescriptions only, protected CORE/MAIN/style slots fixed.
- Exact item/prescription content and summation order preserve weekly Q/C/R; stableKey collisions,
  lower/impact concentration, hard time/OFI/tissue gates prevent unsafe rearrangement. All horizon
  weeks share the same move map. No feasible improvement is an intentional constrained result.
- New trace preserves residualCompletion separately and uses CompletedPlan as the failure fallback.
  Canonical protocol/index/registry updated to 3.6.0, with the inspected Commit-1 audit SHA.
- Verification on 2026-09-08: protocol validation PASS (eight families/34 protocols), frozen Legacy
  source audit PASS (10/10), git diff --check PASS; excluded analysis/Legacy/progression/calendar/
  metadata/schema/app-version sources have no baseline diff. Commit-1 implementation files remain unchanged.
- Final verification after user-authorized environment update: normal testDebugUnitTest + assembleDebug
  PASS (2m46s), 260 suites / 1,511 tests: 1,508 passed, zero failures/errors, three existing conditional
  private-input skips. New bounded-rebalancing tests 31/31, residual completion 20/20, frozen authority
  guard 1/1, personalized parity 10/10 (including all 29 historical personas), Legacy 360-case parity,
  and isolation architecture 5/5 passed. Existing persistence/UI/analysis suites also passed.
- Earlier sandboxed runs failed before tests with cached Compose JAR AccessDeniedException, including
  a compiler-fork attempt and copied in-workspace cache. The permission update resolved the error with
  the original cache and standard build command; no build configuration change or task exclusion was needed.
  Temporary compiler init script removed; copied cache remains ignored under build/gradle-verification-home.
- First targeted execution exposed one incorrect test assumption: the FINAL median of 45/40/40/38 is
  coincidentally the original 40. The test now verifies that the median changes after the FIRST move while
  every subsequent ratio still uses frozen 40. Production algorithm did not change to satisfy this test.
- Representative controlled test: time minutes 65/60/20/18 -> 45/40/40/38, two whole-item MOVE actions,
  frozen time median 40 minutes. Controlled OFI oracle 65/60/20/18 -> 45/40/40/38, frozen OFI median 40;
  this oracle is test-only, not a production physiological formula. Actual canonical adapter on the minimal
  no-history/axes fixture at 2026-09-04 returns OFI 0/0/0/0 before and after, so only TIME balancing is active.
  Prescriptions/item content and exact Q/C/R remain equal. No real-user future OFI prediction is claimed.
- Commit 2 is a separate tested local commit; Commit 1 remains intact. No push, remote workflow,
  chat signing-key use, physiological engine changes, or physiological optimality claim.

## 2026-09-07 — Commit 1: Post-generation authorized residual completion

- Baseline: `3d3c01605a775217996c8a8695afa6aad7025f6b`; clean main. No push, no chat signing key,
  no Ponytail, no subagents. Commit 2 must not start before this separately tested local commit exists.
- Initial generation/repair/validation/fingerprint authority is unchanged. Explicit logical identities are
  recorded at horizon materialization. The post-pass uses only funded continuity + gapItems + optional.
- New typed residual units, exact Q/C/R, representative-week mirror, current-history session references,
  sparse AND rule, incremental exact prescriptions, canonical fixed-date OFI adapter and tissue gates.
  Existing calendar/progression/backup/schema/UI, Legacy and numerical analysis sources are unchanged.
- Canonical protocol/index/registry updated to 3.5.0; registry audit SHA identifies the inspected baseline.
  Per-run residual decision provenance identifies initial and completed generation fingerprints.
- Verification: testDebugUnitTest + assembleDebug PASS (4m43s), 259 suites / 1,480 tests:
  1,477 passed, zero failures/errors, three existing conditional private-input skips.
  Includes 20 residual tests, authority source-hash guard, unchanged 29-persona initial golden,
  360/360 Legacy parity, Legacy isolation and existing UI/persistence/analysis suites.
- Frozen Legacy source audit 10/10; historical/demand/capacity/prescription sources hash-identical;
  protocol validation eight families/34 protocols; git diff --check PASS. New test fixture was added
  to the official generated metadata compatibility-consumer inventory (no metadata values changed).
  Existing reflection golden excludes only the new residualCompletion provenance field; all old fields
  and old golden values remain unchanged. No final rebalancing code is present in this commit.

## 2026-09-06 — Restore Legacy pre-save manual progression sessions

- Baseline and fetched origin/main: `2e0a1979e5d967dbe55e2819047a7710c449c30f`, clean checkout.
- Audited implementation: `6efd7d0b52109495a3abdcfa120392e471a9f4c9`; overview and registry
  provenance updated together in the following docs-only commit. Protocol/app versions unchanged.
  Inspected pre-separation preview at a53f419 and explicit-session persistence at 17467a5.
  Ponytail was forbidden and not used. No subagents were used.
- Cause: isolation removed ProgressionDraftControl from LegacyAutoSkeletonPreview, reconciliation
  remained personalized-only, and Legacy save authored sessions only after persistence.
- Boundary: frozen builder returns LegacyAutoSkeleton unchanged → separate LegacyProgressionDraft
  overlay → generic ProgramExecutionDraft session authority/UI → exact Legacy rows plus restored
  explicit session bindings → persistence. No state flows back into the frozen builder.
- Overlay maps stable localId to DraftProgressionBinding; shared DraftProgressionSession.track owns
  role/mode/rule, membership and link mode remain binding properties. It projects prescriptions
  read-only and extracts only session state from editor actions. Replacement identity is exact-key checked.
- Existing reconcile/configure bodies moved to a planner-neutral receiver, with thin existing
  GeneratedProgramSkeleton wrappers. No progression calculation/comparison/resolution rule changes.
- Initialize only after generation returns; edits reconcile the overlay without overwriting explicit
  memberships, regeneration starts fresh, and saving waits for the existing eligibility context.
  Existing saveGeneratedProgram/apply/record code paths remain unchanged.
- Verification: full testDebugUnitTest completed successfully: 257 suites, 1,459 tests,
  zero failures/errors, three existing conditional private-input skips (1,456 executed passes).
  Legacy parity remains 360/360 against f5cc0ac; Record-Based 29-persona parity passes unchanged.
  New draft, real disk save/reopen/edit/resave/apply/confirmed-record, UI, and isolation guards pass.
- Preview verification: full 1,080-case layout matrix passes in JVM and native device tests;
  native Legacy session selection passes all four choices in Korean/English at 320dp/fontScale 1.3.
  Final localized modal captures were visually checked. Temporal renderer/resources are unchanged.
- compileDebugKotlin, compileDebugAndroidTestKotlin, assembleDebug, and assembleDebugAndroidTest pass.
  Following a sandbox debug-signature mismatch, host builds and native tests passed with matching
  debug signatures; no release key was accessed. Latest changes after the full unit run are androidTest-only.
- Localization tests: 10/10; localization audit: zero leaks/placeholder errors. Frozen source audit:
  10/10; protocol validation: eight families/34 protocols; git diff --check passes.
  Excluded planner/analysis/backup/calendar/progression-engine sources have no baseline diff.

## 2026-09-06 — Compact single-row Program week/day selectors

- Starting SHA: `e8492b86662b9c48d02a5ebc92ad7178e50104b7`; clean worktree. Ponytail was not used.
- Presentation only: replaced default Button/OutlinedButton in the temporal FlowRow with equal-width
  Row cells, 2dp gaps, maximum 40dp width (equal narrower cells when needed), 48dp height,
  zero default horizontal content padding/minimum width.
  Text remains 12sp with fontScale applied, without ellipsis, clipping or text-size auto-shrink.
- Added eight Program-only resource keys through the existing localization exporter. Visible
  labels are W1–W8 / 1주–8주 and Mo–Su / 월–일; typed long accessibility labels and headings remain.
  Creation dropdowns and the whole-field option FlowRow remain unchanged.
- Strengthened the full 1,080-case unit/native preview matrices to reject vertically fragmented
  rows, overlapping/out-of-bounds cells and clipped glyphs. Long accessibility labels are asserted.
- No planner/data source, scheduling, persistence, progression, calculation or generated program
  changes are permitted. No app/protocol semantic version or schema change.
- Final focused tests: 17/17 passed, including all 1,080 preview combinations and 72 creation
  duration/dropdown combinations. Native emulator-5556 instrumentation: 1 test, 1,080/1,080 cases,
  104.159 seconds. Captured 36 screenshots under ignored build/program-temporal-compact-captures;
  directly inspected KO/EN 320dp/fontScale 1.3. Owned emulator stopped; user emulator-5554 untouched.
- Full testDebugUnitTest: 254 suites, 1,452 tests, 0 failures/errors, 3 existing conditional
  private-input skips (1,449 executed). Legacy 360-case and Record-Based 29-case parity passed.
  compileDebugKotlin, compileDebugAndroidTestKotlin, assembleDebug and assembleDebugAndroidTest passed.
- Localization Python tests 10/10, official deterministic exporter/audit checks, zero unexplained
  English-mode Korean leaks/placeholder errors; protocol validation 8 families/34 protocols;
  git diff --check passed. Frozen source read-only audit remains 10/10.
- Initial validation caught a test DpRect API error and the centered label's measurement bounds;
  corrected the test API and made the text occupy the cell width. Kept glyph clipping assertions intact.
- Baseline diff check confirms all data/planner/analysis sources, assets, schemas, app version,
  PlanScreen and PlanEditorControls are unchanged. Production Kotlin changes are only the temporal
  renderer and its label arguments in the two preview surfaces. No remote push requested in this task.

## 2026-09-06 — Frozen Legacy isolation and typed Program editor

- Audited implementation commit: `f1c993929a2a0712c2cab899264f113af6d7d050`; the following docs-only commit records
  canonical anchors, verification and audit provenance without changing runtime behavior.
- Starting HEAD = fetched origin/main: `a53f419ed723945d30016419453afb292ac3fe44`; clean main, latest 20 commits inspected, no reset.
- Frozen reference: `f5cc0ac7e0ba58cf21be81ec83e90d1c619921f9`. Ponytail was explicitly forbidden and was not used; no subagents were used.
- Preflight confirmed all eight requested files byte-identical in HEAD and frozen Git objects:

| File | Identical Git blob |
|---|---|
| ProgramAutoBuilder.kt | 9c5bb993a1423bcc50f7d85c901fe6d95c7b20fb |
| ProgramRuleTables.kt | 000a439fdb86a586ff47666c1e6c3d2253253007 |
| ProgramSlotAllocator.kt | bf993992f52efb7e1720e9d5530827b89beabdc3 |
| ProgramDaySelector.kt | 8e36206048c10a22dcee98df20ffb70b38b94cf1 |
| ProgramDraftModel.kt | 63845ecaf2885c5df8a1441532d6d7c67ea16b11 |
| ProgramIntensityResolver.kt | d2abf649acd8e9ed0135b129782b850c5e870871 |
| ProgramExerciseSpec.kt | 383f28a5c2882c8baf153b58f3db540b70f3f663 |
| ProgramGenerationService.kt | 1e1723dcec57297b70870aa911f134ba6874dc1d |

- Pre-edit Legacy route: button → TrainingViewModel.generateProgramSkeleton → TrainingRepository →
  ProgramGenerationService → ProgramSkeletonGenerator → ProgramAutoBuilder.
  Record-Based: button → prepare/questions/generatePreparedPersonalizedProgram →
  PersonalizedProgramPlanningService → PersonalizedProgramBuilder.
  Shared components were GeneratedProgramSkeleton/ProgramSkeletonItem, PlanScreen.skeleton,
  withResolvedWeekDaySchedule, ProgramSkeletonPreview/ProgramDraftEditTab, reconcileProgression,
  saveGeneratedProgram and ProgramPlanService. Record-Based also consumed the old defaultSchedule,
  badmintonAccessories exact table and badminton intensity resolver.
- The historical/current model differences were only the personalized decision import/field and
  progression style/variant/anchor/role/binding/session fields. Historical models, not those additions,
  were copied into Legacy. Ten files (requested eight plus models and candidate authority) were
  mechanically isolated; read-only source audit verifies package/type/import changes and the
  sole DAO-service adaptation (direct invocation of the same builder, dropping unused history/date/fatigue arguments).
- Dedicated Legacy request/result/state/editor and exact persistence adapter finalize before
  generic saved-program progression authoring. Build-progress UI now carries notices only.
  Current manual/saved editor helpers remain unchanged. Record-Based owns its existing 16-key
  reviewed performance policy and schedule independently; no new shared planner helper exists.
- Historical worktree exported 360 goldens plus exact input TSV. All generated active days have
  materialized items; current Legacy matches 360/360. Manual empty days remain allowed.
  Another worktree at starting SHA exported 29 full Record-Based result trees; only random
  decision UUID and generation wall-clock are normalized. Existing sparse two-week persona leaves
  empty week-3 days 1/2/4/6; recorded, not repaired.
- Did not restore historical localization (already ambiguous), modern execution/progression,
  Record-Based algorithms or other app code. No-History V2 remains future work; Ponytail is retired/forbidden.
- Bounded presentation audit: typed DayOfWeek, dedicated week/day-count/minute resources and
  content-sized FlowRow controls; units/set summaries bypass retranslation, transition exercise
  identity uses stableKey localization. This creation/draft surface has no month/date input.
  Global atomic translations and other-app date presentation remain outside scope.
- Android 0.5.1.4/501004, planner runtime, Room 31, backup contracts and tags unchanged.
  Localization protocol only advances 1.3.0→1.4.0 because protocol change policy C requires a
  behavioral presentation update; structural Legacy protocol versions stay unchanged.
- Final verification: `testDebugUnitTest` SUCCESS, 254 suites / 1,452 tests / 0 failures / 0 errors /
  3 existing conditional private-backup skips (1,449 executed). Both Kotlin compilation targets and
  `assembleDebug` / `assembleDebugAndroidTest` passed. No source edits occurred during the final build.
- Frozen source audit 10/10; full historical parity 360/360; Record-Based baseline parity 29/29;
  four architecture guards and real database Legacy save/hydrate/resave/apply test passed.
- Full preview matrix passed all 1,080 cases in unit tests and all 1,080 cases on the owned
  emulator-5556 (native instrumentation: one test, 104.697 seconds). Korean/English, 320/360/411dp,
  font 1.0/1.3, 3–8 weeks, 3–7 days, Legacy/Record-Based/manual-empty all include actual screen
  and card insets. Creation duration field/popup additionally passed 72 combinations.
  Thirty-six final screenshots were pulled to ignored build/program-preview-isolation-final;
  Korean and English 320dp/1.3 captures were visually inspected. No physical-device or remote CI claim.
- Localization Python tests 10/10, deterministic generation/audit, zero reported English leaks and
  placeholder violations; protocol validator 8 families / 34 protocols; `git diff --check` all passed.
- Baseline diff exclusion check confirms no production changes to analysis, canonical metadata,
  Room schemas, backup/restore, progression engine/service/draft, record mutation or calendar services.
  Existing regression tests ran in the full suite. No numerical formulas, identity authority or
  progression suggestion/resolution rules changed. Program date application remains on the existing path.
- Final boundary answers: Legacy cannot reach personalized planning, TrainingState, AdaptationGap,
  ExecutionAllocation or reconcileProgression before finalization; no historical case changed;
  Ponytail was not used directly or indirectly. Generic progression authoring occurs only after save.

## 2026-09-06 - Manual progression-session correction v0.14.1

- Audited implementation commit: `17467a5ab18bc3f54f94e0c11afe67dfb2e0ac1e`. The subsequent docs-only commit records audit provenance without changing runtime behavior.

- Baseline main: `339baa919ceca5cb17aef50d23f26d61aa16e026`; fetched origin/main and verified it was already current before editing. Read the supplied correction prompt and current execution/progression authority. Reported the persisted/draft models, lossy hydration, replacement session identity and no-migration decision before editing. Ponytail was not used.
- `DraftProgressionSession` owns a shared `ProgramProgressionTrack` value plus typed source. Each `DraftProgressionBinding` owns the session UUID reference, logical item UUID, link mode, signature and draft-only persisted marker. Removed `targetLocalId` and hidden `oldBindings` recovery. No member is a session leader. Same exact exercise key is required; user explicit linking/separation outranks planner intent and automatic inference. Roles/modes/custom rules are shared; manual prescription drift may warn REVIEW but cannot silently unlink.
- `programEditorSnapshot` reads the complete graph in one transaction, and `skeletonFromProgram` hydrates it into the visible editor, including planner style/variant/anchor/role/slot/intensity. Unchanged save preserves durable logical IDs even when numeric item IDs change. Named native SQLite tests close/reopen the DB, recreate the repository and use the actual editor hydration function. Backup restores the same graph after item-ID remapping.
- Eligible canonical resistance items expose the compact progression-session row at 0kg. Activity/progress behavior/training-role authority replaces positive-load UI gating. Existing-session choices show prescription/role and deduplicated localized weekdays; role/mode/rule fields load the selected session's actual settings. New-session selection creates a new UUID. Disconnecting one member does not turn off other members' shared suggestion mode.
- Reused Room 31 and the existing six execution tables, backup format 13 / restore schema 12 / program schema 2; no schema, migration or backup-wire change. App `0.5.1.4` / code `501004` and release tags unchanged. Runtime `RECORD_BASED_PLANNER_0.14.1_KOTLIN_1`, PROGRAM-BUILDER-OVERVIEW `3.4.1`. Updated the existing spec §26, overview, registry/index and release note, without a duplicate canonical document.
- First network-enabled Gradle command was `--version` with Android Studio JBR and local `.gradle-user-home`. Focused progression/layout testing passed 57 tests before final regression additions. First full run passed 1,431 tests / 249 suites with 0 failures/errors and 3 conditional private-input skips. Final-source rerun results are recorded below.
- Initial test corrections were explicit: an old test constructed a lossy editor and relied on the removed hidden DB recovery; it now uses actual hydration. Named legacy SQLite hit a Windows WAL/path issue; reused the repository's native SQLite/short temporary context test procedure. A copy assertion used a date containing another legitimate program occurrence; its destination now has no pre-existing entry. No production move/copy policy was changed to satisfy the test.
- Android 17 emulator component instrumentation passed. Inspected all six actual manual-session sheet captures at 320/360/411dp × fontScale 1.0/1.3, including both prescription labels, weekdays, Main/App fields, short connection controls and save. Full-width vertical content has no one-character-per-line labels or clipped short controls. Robolectric tests additionally inspect actual line/glyph extents, role/mode popup choices and opening/saving a new session at 0kg. Captures remain ignored under `build/progression-v0141-verification`.
- Localization source/export determinism and audit passed; 10 Python localization tests passed; no unexplained English-mode Korean leaks or placeholder errors. Protocol validation passed for 8 families / 34 protocols. Generated localization inventories were refreshed with the official tooling. No compatibility inventory expansion was needed: the new code does not add a legacy `progressMetricType` consumer.
- Scope verification: `ProgramProgressionEngine`, all physiological `analysis/` sources, legacy `ProgramAutoBuilder`, `CalendarRecordService`, `RecordMutationService`, canonical metadata assets, Room schemas, backup implementation/wire and app version files are unchanged from baseline. No name/stableKey-fragment classifier was added. New AUTO draft comparisons are finalized with the existing canonical e1RM snapshot comparator at first save; explicit or already-persisted bindings remain authoritative. No threshold, generated-style drift, predecessor, RPE default or load-step redesign is included.
- The editor obtains eligibility and existing canonical e1RM snapshots together through `ProgressionDraftContext`; UI and save therefore use the same comparator inputs, including for AUTO with custom rules. The existing projection is shared, not recalculated by a new formula. Previously persisted null snapshots remain null. Headless/generated drafts without this context retain the existing first-save snapshot fallback.
- Final-source `testDebugUnitTest`, `assembleDebug` and `assembleDebugAndroidTest` PASS: **1,432 tests / 249 suites, 0 failures/errors, 3 conditional private-input skips**. The final suite includes **60 progression cases**: draft 9, engine 23, existing persistence 15, session persistence 6 and layout 7. Named DB restart, unchanged graph save, full custom rule, four modes, explicit same-key links, zero-load authoring, backup remapping, move/pure-plan push and detached copy passed. Final APK emulator rerun **1/1 PASS**, with screenshots pulled and inspected. Protocol/localization deterministic checks and `git diff --check` PASS. No physical-device or remote CI result is claimed.
- Intentional limits: applied rule snapshots still change only on the next application; mixed/zero-load prescriptions may require REVIEW. Partial-confirmation push remains its existing v0.14 policy. Private planner input cases, physical-device/full-app end-to-end interaction and remote CI were not run for this correction. No new migration was required; the pre-existing historical migration-suite discrepancy recorded under v0.14.0 was not reclassified as fixed.

## 2026-09-06 - Program execution and progression v0.14.0

- Audited implementation commit: `d7ee94a5e35fbd76a4d756245aa48f62dd29ccfd`; the following docs-only commit changes provenance, not runtime behavior.

- Clean main baseline: `ae2eb4388a00c23aa536c595d5e99e6d6ae0ed07`, fetched and fast-forward checked before edits. Used the supplied Korean execution/progression spec and implementation prompt; copied the spec into the requested repository path and documented actual decisions in §25. Ponytail was not used.
- Added six relational execution/progression entities, immutable logical/application/source identities, original/current/actual prescription separation and non-destructive Room 30→31. Tracks are authored before application using exact exercise keys and typed planner intent; role overrides persist through generated-program re-edit. RPE never determines author-time linkage or Main/Assistance role.
- Deterministic default/custom rules produce pending suggestions relative to the previous comparable actual, not the target plan. Explicit accept/keep/manual decisions are durable and authoritative; accept changes only the immediate target. Evidence changes invalidate pending suggestions. Related canonical tissue contributors can hold that track; no OFI-wide direction switch or future synthetic cascade was added.
- Added compact draft/saved-program track settings, record provenance chip and pending hint, scrollable suggestion/settings sheets and semantic calendar blue fills with selection borders. Added 54 Korean/English Android resource pairs through the existing localization authority source/exporter; refreshed localization and current compatibility-consumer inventories through their official generators.
- Backup format 13 / restore schema 12 / PROGRAM_EXECUTION_V1 transports six typed graph row kinds with UUID and immutable workout-source remapping. Legacy format 12/schema 11 remains readable. Source-program-deleted snapshots, current prescription edits, suggestion resolutions and source-ID remapping are covered. Unknown enum/rule versions, invalid quantities, duplicate identities/sequences and dangling or wrong-exercise references fail closed. Move/pure-plan push preserve linkage; generic copy detaches.
- App version `0.5.1.4` / code `501004` unchanged; runtime `RECORD_BASED_PLANNER_0.14.0_KOTLIN_1`. Canonical protocols: PROGRAM-BUILDER-OVERVIEW 3.4.0, OFI-CLASSIFICATION 1.4.0 (presentation only), DATA-BACKUP-RESTORE 1.7.0. Updated existing canonical documents, registry/index, spec and existing release note. Audit commit provenance is finalized by a subsequent docs-only commit.
- Build setup: network-enabled wrapper `--version` first, Android Studio JBR, local `.gradle-user-home`, ANDROID_HOME, `--no-daemon`, quoted `-Pkapt.incremental.apt=false`. Focused tests passed; final `testDebugUnitTest` and `assembleDebug` PASS: **1,415 tests / 247 suites, 0 failures/errors, 3 conditional private-input skips**. The 46 new cases comprise engine 23, persistence/backup 14, layout 6 and calendar 3.
- Then explicitly supplied the user's private CSV to `RealBackupPersonalizedPlannerE2eTest`: restore→generate→save/edit→apply→repository restart→export/restore→cutoff-safety PASS. Re-ran the regenerated compatibility audit in the same invocation: **11 tests passed, 0 skips**. Private CSV content was not committed. The other two conditional cases require the prior training-state comparison phase/artifact and were not rerun for this execution-only change.
- Android17 emulator: final focused `connectedDebugAndroidTest` **2/2 PASS**, including actual 30→31 schema/data preservation and native layout capture. Manually reran capture instrumentation **1/1 PASS**, pulled and inspected eight PNGs at 320/360/411dp × fontScale 1.0/1.3 plus custom settings top/bottom. Short Korean controls remain one line with no glyph clipping or horizontal overflow. Robolectric layout checks rendered line/glyph extents; comparing cached paragraph maximum width caused an initial false positive. Native first-frame capture was synchronized with compositor presentation. Captures remain ignored under `build/progression-verification`.
- Additional full historical migration run: **22 tests, 20 passed, 1 failed, 1 pre-existing skip**. `migrate24To25UsesCanonicalKeysAndPreservesUnresolvedHistoryForReview` fails at line 639: its old expectation is `single_leg_rdl`, while the unchanged exact migration map sends `ex_201f6426` to `dumbbell_single_leg_rdl`. The test, migration source and schemas 24/25 are unchanged from baseline; no baseline APK rerun is claimed. Migration 8→9 is explicitly ignored because its exported v8 schema is absent. These unrelated historical tests were not rewritten to hide their status.
- Localization generation/deterministic checks and audit PASS: zero unexplained English-mode Korean leaks, zero placeholder errors; Python localization **10/10 PASS**. Protocol validation PASS (8 families/34 protocols). `git diff --check` PASS. Scope diff confirms canonical metadata assets, all `analysis/` physiological calculations and legacy ProgramAutoBuilder are unchanged; personalized builder change is four final-output provenance fields only. No app-version bump, release tag, remote CI or physical-device validation is claimed.
- Intentional limits: arbitrary mixed-load structures require per-set manual editing; missing draft targets safely separate into DIRECT mode; rule edits affect the next application, not existing snapshots; old record provenance is not fabricated; SUPERSEDED remains reserved while current invalidation uses STALE. Native component captures and persistence tests do not claim a complete on-device Record→suggestion→accept user journey.

## 2026-09-05 - Record-based planner v0.13.1 semantic correction

- Audited implementation commit: `8a81fbdf6955713d4f15f3c04650edf1fcc3e817`; audit provenance is finalized in a separate docs-only commit.

- Actual clean main baseline: `fbaf65da9042d7d82c5481b79ee596a0621c3220`. Re-ran the supplied private backup on unchanged v0.13.0 production and froze `v0131_before.json/.txt` before editing. Original v0.12 BEFORE remains byte-identical. All private inputs, full programs, comparisons and round-trip exports stay ignored under `build/planner-comparison`.
- Removed the court-load three-day AUTO cap. Demonstrated HIGH-qualified run days, normal-week median and recent days own frequency, with a separately persisted state ceiling and temporary item-count placement floor.
- Added exact ISO-week cause/source/timestamp annotations in portable `personalized_planning_week_context_v1`, maximum three dated cause questions per generation, and frequency freshness. Legacy global cause is read-only compatibility and never classifies weeks. Frequency affects future robustness only.
- Confirmed external/event weeks exclude scheduling shortages, not performance/RPE or physiological history. One confirmed gap can bridge two immediately preceding normal weeks and a returning normal week, without fake workload or performance. Partial leading/current weeks cannot inflate complete-week tolerance.
- Split global versus local restriction provenance; local keys/modes do not replace productive global state, disable unrelated capacity, or hold unrelated progression.
- Sustainable HIGH requires run-local successful duration and performance coverage. HIGH workload comes only from qualified runs; no cross-run performance borrowing.
- Runtime `RECORD_BASED_PLANNER_0.13.1_KOTLIN_1`; canonical `PROGRAM-BUILDER-OVERVIEW 3.3.1`. Updated canonical overview/registry/index, implementation note and existing release note. Generated Korean/English dated-question presentation through the established localization authority.
- Verification: JBR/isolated Gradle home/network-enabled `--version` first; final `testDebugUnitTest` and `assembleDebug` PASS. 1,369 tests across 243 suites, zero failures/errors/skips, including 29-persona coverage, v0.11/v0.12, DIRECT/SUPPORTIVE regression, new frequency/context/restriction/run tests, actual-backup Python parity and portable annotation/decision/program round trip.
- Independent Python: 24 raw-input training-state cases plus 7 run-local cases and AUTO/release assertions; deterministic checks PASS. v0.11/v0.12 goldens PASS. Localization authority/audit and 10 localization tests PASS; protocol validation 8 families/34 protocols PASS; `git diff --check` PASS. No remote workflow or physical-device validation is claimed.
- Private acceptance report: `v0131_private_before_after_report.md` and `v0131_diff.txt`, with exact core-input equality, all requested before/after metrics, dated low weeks, run-quality decomposition, every prescription and candidate reasons. Unknown week/frequency answers are explicitly test assumptions, never confirmed private events.
- Intentional limits: existing top-nine/per-family anchor selection and proportional accessory allocation remain; calf inflation is flagged, not hidden with a name-specific cap. No stronger sustainable release without a qualified run. Canonical physiological engines, Objective V2/representation, finite allocator, legacy builder, Room, app version and tags remain unchanged.

## 2026-09-05 - Record-based planner v0.13 training state and sustainable workload

- Baseline `d299800438410f9022add04f3601d20a3ffd722e`, verified against `origin/main`. Captured and froze the supplied private backup's complete BEFORE request/state/program before any production edit; private artifacts remain ignored under `build/planner-comparison`.
- Implemented independent Python training-state reference first, with 16 synthetic raw-input cases (eight state and eight interruption scenarios). Kotlin compares every assessment field and its additive persisted JSON against these goldens, including the actual private numerical inputs.
- Added longitudinal strain/adaptation/tolerance, major-movement breadth, explicit hard/local restrictions, and a single global soft dose. Kept v0.11 representation thresholds, Objective V2, canonical OFI/readiness/tissue/posterior engines, performance prescriptions, finite allocation kernel, legacy builder, Room schema, app version and tags unchanged.
- Added up-to-12-week context classification, conservative low-week handling, demonstrated multi-week sustainable workload, conditional cause/frequency questions, portable preferences, and interruption-resilient CORE/IMPORTANT/OPTIONAL placement. Unknown context is not assumed fatigue failure or a private life event. Confirmed scheduling interruptions never remove physiological court history.
- Corrected SUPPORTIVE overlap so it cannot suppress a subsequent feasible DIRECT candidate. Retained assistance eligibility, separate direct/supportive provenance, and unchanged prescription authority.
- Generated Korean/English presentation resources through the existing localization authority; refreshed its audit and the current compatibility-consumer inventory without changing canonical metadata values.
- Real backup comparison uses equal original request/core answers/cutoff and separately labeled additional UNSURE context. Complete old/new programs, weekly context/runs, all numerical evidence, deadlift/RDL/squat/pull-up/calf/press audits, and save/backup/restore proof stay in the private report, not Git. Actual restrictions are not overridden merely to obtain a productive label or a target volume.
- Verification: full `testDebugUnitTest` 1,357 tests, 0 failures/errors/skips; 78 focused planner/UI/E2E tests included the unchanged 29-persona matrix, v0.11/v0.12 goldens, state parity, Korean/English scrolling questions and actual backup round-trip. `assembleDebug` passed. Python v0.13 16 cases and v0.12 14 cases passed; v0.11 deterministic check passed. Localization authority/audit and 10 Python tests passed with 0 unexplained English-mode Korean leaks. Protocol validation passed for 8 families/34 protocols; `git diff --check` passed. No connected device was available; no physical-device or remote GitHub Actions success is claimed.
- Intentional limits: missing evidence remains HOLD; sustainable evidence is not MRV/safety/optimality; unresolved low-week causes remain unresolved; top-nine/per-movement incumbent selection and proportional accessory allocation are unchanged and explicitly audited. All thresholds are planner engineering policies, not physiological effect sizes.

## 2026-09-05 - Record-based planner v0.12 execution allocation

- Baseline: `1c6e19343a9c2d091eaa38b061dfd93a1e05d4cb` on main. Runtime planner 0.12.0; PROGRAM-BUILDER-OVERVIEW 3.2.0.
- Replaced resistance-only allocation plus performance append/count-cap repair with shared finite execution demand, safe prescriptions, time-aware material-first placement and final returned-item trace.
- Added observed session density/time envelope, explicit availability, canonical multi-week seed prescription fallback, exact overlap/quality selection, independent Python execution golden and production regressions.
- User follow-up supersedes direct-only admission: exact SUPPORTIVE relations may fund assistance, including typed stability work; weighted coefficients/DIRECT exposure remain separate and unchanged.
- User follow-up also requires three proactive preflight preferences on every generation. Scrollable Compose dialog gates generation on complete valid answers; cancellation does not generate.
- Preserved legacy builder, physiology/OFI, exposure thresholds, posterior, tissue formula, Room schema and app version. Private backup remains outside source control.
- Initial full verification: 1,343 tests, one compatibility-inventory failure; added the new execution fixture to the existing audited consumer inventory. Final results are recorded below after rerun.
- Final verification: 1,345 unit tests passed, zero failures/errors/skips; focused planner/representation/preflight/real-backup classes contain 66 tests including all 29 historical personas. assembleDebug passed. Original Python v0.10 tests: 22 passed; v0.12 independent execution golden: 14 passed; v0.11 golden unchanged. Localization: 10 tests passed, deterministic generation/audit passed with zero unexplained leaks. Protocol validation and git diff --check passed.
- Real-backup E2E executes 26 resistance sets + 5 structured badminton bouts + 7 athletic/assistance bouts per week (38 scheduling units); three versus five requested days both exhaust current justified demand. Cable Pallof press contributes three explicitly SUPPORTIVE anti-rotation sets, held from recent personal execution, without claiming DIRECT exposure. The detailed private week/day report remains outside Git.
- Question dialog was exercised with Compose/Robolectric (answer gating, scrolling, cancellation). No physical-device/emulator execution or remote GitHub Actions result is claimed; no connected device or configured AVD was available.

## Tissue Load Foundation v1 - Commit 1

- Baseline: Phase A final commit `c5aaaa0a01b289d50e5d277ef4d0fcb7a0ea6a1f`, fast-forwarded to `origin/main`; the tissue commits were then reapplied on that base.
- Cause: the scalar joint/tendon/impact fatigue axis discards tissue class, anatomical structure, and load dimension.
- Changes: added a 61-structure catalog, tissue-specific dimensions and evaluation states, long-form profile/rubric schemas, a 14,579-row explicit scope manifest for all 239 canonical stable keys, deterministic audit hashes, typed parsers, exact-key repository lookup, offline validators, and focused tests.
- Result: metadata foundation stage is valid but remains `FOUNDATION_PARTIAL`; all scopes are `NOT_YET_EVALUATED`, all profile files are empty, and no production eligibility or human approval was created.
- Network: permission approved; NCBI parsed pass; Crossref 404 after bounded encoded/literal attempts; capability `PARTIAL_SOURCE_VERIFICATION_AVAILABLE`.
- Preserved: existing six fatigue axes, OFI, fatigue wording, readiness, backup, ProgramBuilder, Bayesian, and time-series behavior.
- Tests: `:app:testDebugUnitTest --tests "*TissueMetadataFoundationTest*"` and `:app:compileDebugKotlin` passed.

## Tissue Load Foundation v1 - Commit 2

- Cause: source existence, bibliographic identity, claim support, blind review, and human approval are distinct gates and must not collapse into one citation field.
- Changes: added evidence registry, draft/blind/final claim ledgers, source-verification artifact, empty human batch-approval schema, typed evidence parsers, fail-closed validators, and bounded NCBI/Crossref tooling.
- Result: one preflight identity is recorded as `UNVERIFIED`; verified-source count remains zero, and no claim, blind review, final claim, production row, or human approval exists.
- Network capability remains `PARTIAL_SOURCE_VERIFICATION_AVAILABLE`.
- Tests: metadata/evidence focused tests and `:app:compileDebugKotlin` passed; `verify_tissue_sources.ps1` returned NCBI pass, Crossref 404, and `PARTIAL_SOURCE_VERIFICATION_AVAILABLE`.

## Tissue Load Foundation v1 - Commit 3

- Cause: the legacy scalar/tag layer, current record fields, and exercise laterality metadata could otherwise be mistaken for production tissue bands, event counts, or performed-side observations.
- Changes: added one review-only migration decision for all 42 canonical legacy field/token identities; a 12-basis record capability audit; explicit missing-input, side, and calculation states; an empty evidence-gated modifier schema; typed parsers, validators, deterministic generators, and focused tests.
- Result: legacy tags can seed later review but cannot assign bands; unavailable event counts stay `MISSING_RECORD_INPUT`; performed side stays `UNSIDED` and unresolved; broad tags are not equally split; no modifier factor or interaction was invented.
- Preserved: existing bodyweight and duration-hold authorities, entities, DAO/schema, backup, six fatigue axes, OFI, readiness, ProgramBuilder, Bayesian, and time-series behavior.
- Status: `FOUNDATION_PARTIAL`; recovery and shadow exposure plumbing remain for Commit 4.
- Tests: `:app:testDebugUnitTest --tests "*TissueMetadataFoundationTest*" --tests "*TissueEvidenceValidatorTest*" --tests "*TissueRecordContractsTest*" :app:compileDebugKotlin` passed.

## Tissue Load Foundation v1 - Commit 4

- Cause: the metadata and record contracts needed deterministic calculation plumbing before later evidence batches can be tested, but connecting unreviewed rows to OFI/readiness would be unsafe.
- Changes: added confirmed-record dose resolution, fail-closed modifier composition, exact-key independent tissue exposure, side-preserving diagnostics, calendar 24-hour/72-hour/7-day windows, hierarchical snapshots, an empty recovery schema, and a standalone shadow pipeline.
- Scientific boundary: no numeric production profile, modifier, decay kernel, full backfill, or human approval was created. Explicit non-production fixture weights are opt-in and rejected by the default evidence gate.
- Result: the four-commit deterministic foundation is `FOUNDATION_COMPLETE`; production eligibility remains false and later rubric research, blind review, human approval, and canonical backfill remain separate work.
- Preserved: existing six fatigue axes, OFI, labels/warnings, readiness, ProgramBuilder, bodyweight coefficients, hold behavior, Bayesian/time-series code, Room schema, backup, and UI.
- Tests: focused shadow/tissue suite plus `compileDebugKotlin` passed; full `:app:testDebugUnitTest :app:assembleDebug` passed; deterministic asset generation and `git diff --check` passed.
- Source verification: NCBI PMID/title parsing passed, Crossref remained HTTP 404, capability remained `PARTIAL_SOURCE_VERIFICATION_AVAILABLE`, and the source stayed `UNVERIFIED`.
- Output hygiene: the six known generated `outputs/*` changes were left unstaged and are not part of this work.

## v0.4.0.8 Daily Service Extraction

- 작업 목표: `TrainingRepository`에 남아 있던 DailyMetric, DailyCheckIn, daily readiness input 책임 일부를 behavior-preserving service로 분리.
- 원인: v0.4.0.7까지 record mutation, backup, performance trend summary는 분리되었지만 daily condition/readiness 입력 조립은 repository에 남아 있었다.
- 수정 내용:
  - `DailyStatusService` 추가.
  - `DailyReadinessInputService` 추가.
  - `TrainingRepository`의 DailyMetric/DailyCheckIn public API는 유지하고 내부 구현을 service로 위임.
  - canonical `sleepHours` 병합 로직을 service로 이동.
  - today readiness input 조립을 service로 이동.
- 수정 이유: Home readiness, Daily Check-in, projected fatigue는 사용자 체감 기능이라 로직 변경 없이 책임만 줄이는 것이 가장 안전하다.
- 수정 결과:
  - `TrainingRepository`가 daily status/readiness input 작업을 직접 수행하지 않고 service에 위임한다.
  - ViewModel/UI call site는 변경하지 않았다.
  - backup/export/import, metadata, record mutation, analysis, plan, UI 경로는 변경하지 않았다.
- 수정한 파일 목록:
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/DailyStatusService.kt`
  - `app/src/main/java/com/training/trackplanner/data/DailyReadinessInputService.kt`
- 새 service/class/file:
  - `DailyStatusService`
  - `DailyReadinessInputService`
- 실행한 테스트:
  - Focused daily/check-in/readiness/backup regression tests: passed.
- 커밋 해시:
  - `ca2c8bca6e5d586811f312019612723f48f3bec2` `refactor(repository): extract daily metric services`
- main push 여부: final release verification 후 push 예정.
- tag push 여부: `v0.4.0.8` final release verification 후 push 예정.
- 다음 작업 후보:
  - `homeTodaySummary` 계산 조립을 별도 service로 분리할지 검토.
  - `coachingSignalsSummary` 입력 조립도 추후 별도 service 후보.
- 주의할 점:
  - `sleepHours` canonical source는 계속 `DailyMetric.sleepHours`다.
  - DailyCheckIn score/null/default 의미는 바꾸지 않았다.
  - backup import/export 내부 DailyMetric/DailyCheckIn 처리 로직은 이번 작업에서 건드리지 않았다.

## v0.4.0.8 Final Status Correction

- 확인 일시: 2026-07-03
- main push 여부: 완료.
- tag push 여부: `v0.4.0.8` 완료.
- 기준: `main`, `origin/main`, `v0.4.0.8`이 모두 `5387eb6401fd112e8e2f8827be7417efbfeeea60`을 가리킴을 확인.
- 비고: 이전 worklog의 "push 예정/tag 예정" 문구는 최종 release 후 상태로 보정함.

## v0.4.0.9 Home Summary Service Extraction

- 작업 목표: `TrainingRepository`의 Home summary, coaching signals, today status 조립 책임 일부를 behavior-preserving service로 분리.
- 원인: v0.4.0.8까지 daily status/readiness input service는 분리되었지만 Home summary, projected fatigue 조립, coaching signals 입력 조립은 repository에 남아 있었다.
- 수정 내용:
  - `HomeSummaryService` 추가.
  - `CoachingSignalsSummaryService` 추가.
  - `TodayStatusSummaryService` 추가.
  - `TrainingRepository`의 public API는 유지하고 내부 구현을 service로 위임.
- 수정 이유: Home 상태와 코칭 요약은 사용자 체감 화면이라 로직 변경 없이 read-only 조립 책임만 줄이는 것이 가장 안전하다.
- 수정 결과:
  - `TrainingRepository`가 Home/coaching/today status 조립을 직접 수행하지 않고 service에 위임한다.
  - ViewModel/UI call site는 변경하지 않았다.
  - readiness, projected fatigue, coaching signal priority/fallback/text, DailyMetric/DailyCheckIn, record, metadata, backup, analysis, plan, UI 동작은 변경하지 않았다.
- 수정한 파일 목록:
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/HomeSummaryService.kt`
  - `app/src/main/java/com/training/trackplanner/data/CoachingSignalsSummaryService.kt`
  - `app/src/main/java/com/training/trackplanner/data/TodayStatusSummaryService.kt`
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.0.9_release_notes.md`
- 새 service/class/file:
  - `HomeSummaryService`
  - `CoachingSignalsSummaryService`
  - `TodayStatusSummaryService`
- 실행한 테스트:
  - Focused Home/CoachingSignals/TodayReadiness/DailyCheckIn/RecordCsvBackupRestore tests: passed.
  - Full `testDebugUnitTest` / `assembleDebug`: passed.
- 커밋 해시:
  - `0af5e383bb31238f553817a77554ef58270d99aa` `refactor(repository): extract home summary services`
- main push 여부: final release verification 후 push 예정.
- tag push 여부: `v0.4.0.9` final release verification 후 push 예정.
- 다음 작업 후보:
  - `fatigueAnalysisHistory` 또는 badminton transfer read-only summary 조립 분리 검토.
- 주의할 점:
  - Home summary text, warning, confidence, projected fatigue 의미는 변경하지 않았다.
  - coaching signals source/priority/fallback은 변경하지 않았다.
  - backup/import/export 내부 경로는 이번 작업에서 건드리지 않았다.

## v0.4.0.9 Baseline Verification

- Checked at: 2026-07-03 08:44 +09:00
- CLI result: `HEAD`, `origin/main`, and `v0.4.0.9` all point to `038a97918ac8bceb194670915d304b33a0f2d114`.
- `TrainingRepository.kt` line count: 1826.
- GitHub web UI appeared stale/inconsistent in some views, but the local Git baseline is consistent.
- Next work proceeds as `v0.4.1.0` Program planning service extraction.

## v0.4.1.0 Program Planning Service Extraction

- Baseline: CLI confirmed `HEAD`, `origin/main`, and `v0.4.0.9` all pointed to `038a97918ac8bceb194670915d304b33a0f2d114` before v0.4.1.0 work.
- Baseline repair: not needed.
- Work target: reduce the remaining `TrainingRepository` god object responsibility by extracting program planning / persistence / apply orchestration.
- Cause: after v0.4.0.6-v0.4.0.9 service extractions, program save/apply/delete/read orchestration still lived directly in `TrainingRepository`.
- Changes:
  - Added `ProgramPlanService`.
  - Delegated program observation, item observation, create/save/delete, item mutation, conflict summary, and apply-to-dates calls from `TrainingRepository`.
  - Moved program apply transaction logic, generated-program persistence mapping, program-item reindexing, program date mapping, and program prescription note wiring into the service.
  - Left `generateProgramSkeleton`, `ProgramSkeletonGenerator`, ProgramBuilder validation, plan UI, record mutation, metadata, backup, analysis, readiness, and home paths unchanged.
- Reason: program persistence/apply orchestration is a bounded repository responsibility that can be extracted without changing caller-facing APIs or generation behavior.
- Result:
  - `TrainingRepository.kt` line count changed from 1826 to 1652 before release docs.
  - `ProgramPlanService.kt` contains the moved orchestration logic.
  - TrainingRepository public API and ViewModel/UI call sites remain stable.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/ProgramPlanService.kt`
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.1.0_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `ProgramPlanService`
- Tests run:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*Program*" --tests "*Plan*" --tests "*RecordCsvBackupRestoreTest" --tests "*RecordMutation*"`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `84a2416` `docs(worklog): record v0.4.0.9 baseline verification`
  - `aaa88dc` `refactor(repository): extract program planning service`
- main push status: pending final verification.
- tag push status: `v0.4.1.0` pending final verification.
- Next work candidates:
  - Continue repository read-only summary extraction only if another bounded responsibility remains clear.
  - Avoid ProgramBuilder algorithm refactors in repository extraction releases.
- Cautions:
  - ProgramBuilder / ProgramBuilderValidation behavior was not changed.
  - DAO call order and transaction boundaries inside moved program persistence/apply code were preserved.
  - record/metadata/backup/analysis/readiness/home/UI paths were not modified.

## v0.4.1.0 Final Status Correction

- 확인 일시: 2026-07-03 11:01 +09:00
- 기준 commit: `23e88bf41f9731470de715aa0951c84d2bba8093`
- `origin/main`: `23e88bf41f9731470de715aa0951c84d2bba8093`
- `v0.4.1.0`: `23e88bf41f9731470de715aa0951c84d2bba8093`
- main push status: completed.
- tag push status: `v0.4.1.0` completed.
- 비고: 이전 worklog의 pending 문구는 release/tag push 전 기록이며, 이 항목으로 최종 상태를 보정함.

## v0.4.1.1 Smash Speed Service Extraction

- Checked at: 2026-07-03 11:32 +09:00
- Baseline: latest `origin/main` at `c17a6ee939dad316d161afe7425cc7abdbfa8166`; `v0.4.1.0` tag remains at `23e88bf41f9731470de715aa0951c84d2bba8093`.
- Work target: extract smash speed read/write responsibility from `TrainingRepository`.
- Cause: v0.4.1.0 repository audit identified smash speed read/write as the smallest low-risk remaining repository responsibility.
- Changes:
  - Added `SmashSpeedService`.
  - Delegated `observeSmashSpeedsForDate`, `addSmashSpeed`, and `deleteSmashSpeed` from `TrainingRepository`.
  - Added `SmashSpeedServiceTest` for add attempt-index behavior and delete behavior.
  - Bumped app version to `v0.4.1.1` / `401001`.
  - Added `docs/v0.4.1.1_release_notes.md`.
- Reason: smash speed is a small DAO-only path, safer than calendar copy/delete or restore/import extraction.
- Result:
  - `TrainingRepository.kt` line count changed from 1652 to 1647 before release docs.
  - Public repository APIs and ViewModel/UI call sites remain stable.
  - Lab metric, backup/export/import, record, metadata, analysis, plan, home, readiness, and UI paths were not changed.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/SmashSpeedService.kt`
  - `app/src/test/java/com/training/trackplanner/data/SmashSpeedServiceTest.kt`
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.1.1_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `SmashSpeedService`
- Tests run:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*SmashSpeed*" --tests "*AnalysisMetricRegistryTest" --tests "*RecordCsvBackupRestoreTest"`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `b322637` `refactor(repository): extract smash speed service`
- main push status: pending final verification.
- tag push status: `v0.4.1.1` pending final verification.
- Next work candidate:
  - Re-check `TrainingRepository.kt` line count and audit before deciding whether `CalendarRecordService` is worth the risk.
- Cautions:
  - Calendar copy/delete remains intentionally untouched because confirmed/unconfirmed, overwrite, timestamp, and display-order behavior is riskier.
  - Backup/import/export and Lab metric calculation were not modified.

## v0.4.1.1 Calendar Record Extraction Audit

- Checked at: 2026-07-03 +09:00
- Baseline: `HEAD`, `origin/main`, and `v0.4.1.1` all pointed to `9e1bcafb3cfc19e5903b63cf5d89dec846c9def0`.
- Work target: document CalendarRecordService extraction risk before code changes.
- Cause: date-level record copy/delete touches confirmed/unconfirmed state, overwrite behavior, completed timestamps, display order, set order, ProgramPlanService boundaries, and backup/restore separation.
- Changes:
  - Audited date delete/range delete behavior.
  - Audited single-date copy, move, range copy, and preserve-state copy behavior.
  - Audited batch edit status-copy boundaries.
  - Audited RecordMutationService single entry/set mutation boundaries.
  - Audited ProgramPlanService apply-to-dates boundaries.
  - Audited backup/restore boundaries.
  - Added `docs/v0.4.1.1_calendar_record_extraction_audit.md`.
- Reason: a documentation-only audit is safer than immediately extracting CalendarRecordService after multiple repository refactors.
- Result:
  - production code changed: no.
  - test code changed: no.
  - version/tag changed: no.
  - Minimum future extraction candidate is limited to calendar conflict summary plus date copy/delete helpers.
- Modified files:
  - `docs/codex_worklog.md`
  - `docs/v0.4.1.1_calendar_record_extraction_audit.md`
- Next work candidate:
  - Possible `CalendarRecordService`, only if it keeps `TrainingRepository` public APIs stable and does not touch `RecordMutationService`, `ProgramPlanService`, backup/restore, DAO queries, UI, version, or schema.
- Cautions:
  - Keep ProgramPlanService planned-only overwrite separate from calendar overwrite.
  - Keep RecordMutationService single entry/set completion and display-order logic separate.
  - Do not reuse calendar copy/delete helpers in restore/import.

## v0.4.1.2 Calendar Record Service Extraction

- Checked at: 2026-07-03 +09:00
- Baseline: latest `origin/main` at `cb36b0fd2a3585167e43c2b13b71f7ed5ab83a11`; `v0.4.1.1` tag remains at `9e1bcafb3cfc19e5903b63cf5d89dec846c9def0`.
- Work target: extract only the audited low-risk calendar record delete/copy/move/range-copy responsibility from `TrainingRepository`.
- Cause: v0.4.1.1 calendar extraction audit identified a minimal service boundary for date-level record operations.
- Changes:
  - Added `CalendarRecordService`.
  - Delegated `calendarConflictSummary`, `deleteDate`, `deleteDateRange`, `copyDate`, `moveDate`, and `copyDateRangeAsPlan`.
  - Moved private `copyEntriesToDate`, `dateRange`, and `nextCreatedAt` helpers into the new service.
  - Bumped app version to `v0.4.1.2` / `401002`.
  - Added `docs/v0.4.1.2_release_notes.md`.
- Reason: this is the smallest useful repository extraction after the audit; higher-risk program apply, record mutation, backup/restore, DAO/schema, and UI paths stay untouched.
- Result:
  - `TrainingRepository.kt` line count changed from 1647 to 1510 before release docs.
  - Public repository APIs and ViewModel/UI call sites remain stable.
  - confirmed/unconfirmed handling preserved.
  - overwrite/append behavior preserved.
  - completedAt/firstConfirmedAt behavior preserved.
  - displayOrder/setIndex behavior preserved.
  - ProgramPlanService, RecordMutationService, backup/restore, DAO/schema, metadata, analysis, home, readiness, and UI paths were not changed.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/data/CalendarRecordService.kt`
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.1.2_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `CalendarRecordService`
- Tests run:
  - `.\\gradlew.bat --version`: passed after one quoting-only retry.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*RecordBulkEditTest" --tests "*RecordCsvBackupRestoreTest" --tests "*RecordMutation*" --tests "*ProgramPlan*"`: passed.
  - `.\\gradlew.bat :app:compileDebugAndroidTestKotlin`: passed.
- Commit hash:
  - `1c88ece` `refactor(repository): extract calendar record service`
- main push status: pending final verification.
- tag push status: `v0.4.1.2` pending final verification.
- Next work candidate:
  - Re-check `TrainingRepository.kt` after this extraction before choosing another responsibility. Do not assume program apply or restore/import is safe.
- Cautions:
  - ProgramPlanService planned-only overwrite remains separate.
  - RecordMutationService single entry/set completion and display-order rules remain separate.
  - Calendar helpers must not be reused for backup restore/import without a separate audit.

## v0.4.1.3 Analysis Summary Service Extraction

- Checked at: 2026-07-03 +09:00
- Baseline: latest `origin/main` at `39026404e4d6a9ee712421f486797a6630a50369`; `v0.4.1.2` tag points to the same commit.
- Existing audit map reused:
  - `docs/v0.4.1.0_repository_audit.md` lists `AnalysisSummaryService` as a medium-risk bounded extraction candidate.
  - `docs/v0.4.1.1_calendar_record_extraction_audit.md` confirmed calendar/backup boundaries remain separate.
- Current-code consistency check:
  - `fatigueAnalysisHistory`, `badmintonTransferSummary`, and `badmintonTransferCoverageSummary` still lived in `TrainingRepository`.
  - The three methods were read-only summary assembly.
  - They used the same runtime metadata catalog resolver path and clear `entriesWithSetsUntil(todayString)` date-window semantics.
  - No Lab/Bayesian/lagged analysis helper was shared with the moved code.
- Work target: extract only those read-only analysis summary methods into `AnalysisSummaryService`.
- Cause: `TrainingRepository` still owned bounded fatigue and badminton transfer summary assembly after prior repository extractions.
- Changes:
  - Added `AnalysisSummaryService`.
  - Delegated `fatigueAnalysisHistory`, `badmintonTransferSummary`, and `badmintonTransferCoverageSummary`.
  - Bumped app version to `v0.4.1.3` / `401003`.
  - Added `docs/v0.4.1.3_release_notes.md`.
- Reason: this is the smallest useful analysis extraction; calculation engines, metric registries, metadata resolver behavior, and UI paths stay untouched.
- Result:
  - `TrainingRepository.kt` line count changed from 1510 to 1489 before release docs.
  - Public repository APIs and ViewModel/UI call sites remain stable.
  - metadata resolver path preserved.
  - date-window/history range preserved.
  - empty/insufficient fallback behavior preserved by leaving calculators/analyzers unchanged.
  - fatigue/badminton transfer calculations were not changed.
  - Lab/Bayesian/lagged analysis, backup, record, calendar, program, home, readiness, and UI paths were not changed.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/data/AnalysisSummaryService.kt`
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.1.3_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `AnalysisSummaryService`
- Tests run:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*DailyFatigueCalculatorTest" --tests "*BadmintonTransferAnalysisEngineTest" --tests "*BadmintonTransferCoverageAnalyzerTest" --tests "*RuntimeExerciseMetadataResolverTest" --tests "*ExerciseSeedMetadataPolicyTest" --tests "*RecordCsvBackupRestoreTest" --tests "*AnalysisMetricRegistryTest" --tests "*PerformanceTrendSummaryServiceTest" --tests "*StrengthAndMuscleMetricSeriesBuilderTest"`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `cefe906` `refactor(repository): extract analysis summary service`
- main push status: pending final verification.
- tag push status: `v0.4.1.3` pending final verification.
- Next work candidate:
  - Re-check remaining repository responsibilities before choosing another extraction. Do not assume restore/import, metadata editor, or seed/bootstrap is safe.
- Cautions:
  - Do not move calculation engines into this service.
  - Do not merge this service with PerformanceTrendSummaryService unless metric ownership is re-audited.
  - Do not change metadata override priority or runtime catalog resolution in a repository extraction release.

## v0.4.1.4 Read Query and Program Generation Service Extraction

- Checked at: 2026-07-03 +09:00
- Baseline: latest `origin/main` at `cc92d8bc954d4dba6473b8dfabddc5e93dcdf7fe`; `v0.4.1.3` tag points to the same commit.
- Existing audit map reused:
  - `docs/v0.4.1.0_repository_audit.md` lists direct read-only DAO flows/counts as low-risk cleanup and program generation input assembly as a medium-risk bounded candidate.
  - `docs/v0.4.1.1_calendar_record_extraction_audit.md` confirmed calendar/program apply/backup boundaries remain separate.
- Current-code consistency check:
  - simple read-only query/observe/count functions still lived in `TrainingRepository`.
  - `generateProgramSkeleton` input assembly still lived in `TrainingRepository`.
  - read query responsibility and program generation responsibility were independent.
  - `ProgramSkeletonGenerator`, `ProgramBuilder`, and `ProgramBuilderValidation` did not need changes.
- Work target:
  - Commit 1: extract read query service.
  - Commit 2: extract program generation service.
- Cause: `TrainingRepository` still owned simple read query facade methods and program skeleton generation input assembly after prior extractions.
- Changes:
  - Added `RepositoryReadQueryService`.
  - Delegated simple exercise, analysis stats, profile, entries, set counts, and daily summary read queries.
  - Added `ProgramGenerationService`.
  - Delegated `generateProgramSkeleton` input assembly.
  - Bumped app version to `v0.4.1.4` / `401004`.
  - Added `docs/v0.4.1.4_release_notes.md`.
- Reason: these are bounded responsibilities; keeping them as separate services avoids coupling read queries to program generation.
- Result:
  - `TrainingRepository.kt` line count changed from 1489 to 1479 before release docs.
  - Commit 1 and Commit 2 were kept separate.
  - The two services do not reference each other.
  - Public repository APIs and ViewModel/UI call sites remain stable.
  - `ProgramSkeletonGenerator`, `ProgramBuilder`, and `ProgramBuilderValidation` were not changed.
  - generated program behavior meaning was not changed.
  - metadata resolver path preserved.
  - fatigue calculation input meaning preserved.
  - backup, record, calendar, program persistence, analysis, home, readiness, and UI paths were not changed.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/data/RepositoryReadQueryService.kt`
  - `app/src/main/java/com/training/trackplanner/data/ProgramGenerationService.kt`
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.1.4_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `RepositoryReadQueryService`
  - `ProgramGenerationService`
- Tests run:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed after Commit 1.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ProgramBuilder*" --tests "*ProgramBuilderValidation*" --tests "*ProgramSkeletonGeneratorTest*" --tests "*ProgramPlan*" --tests "*ProgramGeneratorUsesResolvedRuntimeMetadataTest*" --tests "*RecordCsvBackupRestoreTest*" --tests "*AnalysisMetricRegistryTest*"`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed after Commit 2.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `c2c7fcc` `refactor(repository): extract read query service`
  - `9662021` `refactor(repository): extract program generation service`
- main push status: pending final verification.
- tag push status: `v0.4.1.4` pending final verification.
- Next work candidate:
  - Re-check remaining repository responsibilities before choosing another extraction. Restore/import, seed/bootstrap, and metadata editor remain higher risk.
- Cautions:
  - Keep read query and program generation services independent.
  - Do not route program generation through read query service unless a future audit proves value.
  - Do not change ProgramBuilder or metadata resolver behavior in repository extraction releases.

## v0.4.1.5 Calendar/Analysis Service Test Hardening

- Checked at: 2026-07-03 +09:00
- Baseline: latest `origin/main` at `92475f56cab4d4ce18f4cf20a85ca84d50551e0d`; `v0.4.1.4` tag points to the same commit.
- Work target:
  - Add dedicated regression tests for `CalendarRecordService`.
  - Add dedicated regression tests for `AnalysisSummaryService`.
- Cause:
  - Recent repository extractions moved behavior-sensitive calendar record orchestration and read-only analysis summary assembly into separate services.
  - Those services needed focused regression tests before further repository cleanup.
- Reason for test-only work:
  - This is a stabilization release, not a feature or refactor release.
  - Production Kotlin code was intentionally left unchanged.
- Changes:
  - Added JVM unit-test Room/Robolectric support in `app/build.gradle.kts`.
  - Added `CalendarRecordServiceTest`.
  - Added `AnalysisSummaryServiceTest`.
  - Bumped app version to `v0.4.1.5` / `401005`.
  - Updated `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json` app version fields.
  - Added `docs/v0.4.1.5_release_notes.md`.
- Calendar test cases added:
  - `copyDateKeepConfirmedTruePreservesMixedSetState`
  - `copyDateKeepConfirmedFalseCopiesAsPlan`
  - `copyDateOverwriteClearsDestinationBeforeCopy`
  - `copyDateAppendKeepsDestinationAndAddsCopiedRecords`
  - `deleteDateRangeWithoutConfirmedKeepsConfirmedSetsAndReindexes`
  - `deleteDateRangeWithConfirmedDeletesAllRecordsInRange`
  - `copyDateRangeAsPlanCopiesOffsetsAsUnconfirmed`
  - `moveDateCopiesToTargetAndDeletesSource`
  - `calendarConflictSummaryCountsExistingDatesEntriesAndSets`
- Analysis test cases added:
  - `fatigueAnalysisHistoryReturnsRepresentativeSeriesForConfirmedRecords`
  - `fatigueAnalysisHistoryEmptyDataKeepsSafeFallbackSeries`
  - `badmintonTransferSummaryUsesWindowedConfirmedTransferRecords`
  - `badmintonTransferCoverageSummaryReturnsNormalPathForTransferRecords`
  - `persistedRuntimeMetadataOverrideEnablesBadmintonTransferSummary`
  - `analysisSummariesIgnoreFutureAndOutOfWindowRecords`
- Audit preservation coverage:
  - confirmed/unconfirmed copy behavior.
  - overwrite/append calendar copy behavior.
  - completedAt/firstConfirmedAt behavior for state-preserving copies.
  - display/set ordering behavior under existing calendar policy.
  - date/LocalDate offset handling.
  - fatigue empty fallback and representative series behavior.
  - badminton transfer metadata override and date-window behavior.
- Production code changed:
  - No production Kotlin code changed.
  - No Room entity/DAO/schema changed.
  - No service extraction or behavior change was made.
- Found gaps / TODO:
  - No production bug was identified.
  - The first `AnalysisSummaryServiceTest` run failed at compile time because the test referenced sample-count fields that are not exposed by `BadmintonTransferMetrics`; the test was corrected to assert public summary invariants instead.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `app/src/test/java/com/training/trackplanner/data/CalendarRecordServiceTest.kt`
  - `app/src/test/java/com/training/trackplanner/data/AnalysisSummaryServiceTest.kt`
  - `docs/v0.4.1.5_release_notes.md`
  - `docs/codex_worklog.md`
- Tests run:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*CalendarRecordServiceTest*"`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*AnalysisSummaryServiceTest*"`: passed after correcting the test-only compile error above.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*RecordBulkEditTest*" --tests "*RecordCsvBackupRestoreTest*" --tests "*RuntimeExerciseMetadataResolverTest*" --tests "*ExerciseSeedMetadataPolicyTest*" --tests "*AnalysisMetricRegistryTest*" --tests "*StrengthAndMuscleMetricSeriesBuilderTest*"`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `0cc1456` `test(repository): cover calendar record service behavior`
  - `b8d7c6e` `test(repository): cover analysis summary service behavior`
  - release commit pending.
- main push status: pending final release commit and push.
- tag push status: `v0.4.1.5` pending final release commit and push.
- Next work candidate:
  - Do not continue repository refactors until these new tests are observed in CI.
  - Re-audit any future restore/import, seed/bootstrap, or metadata editor extraction separately.
- Cautions:
  - Keep these tests behavior-focused; do not turn them into calculation-spec tests unless the calculation engine itself is being changed.
  - Calendar append ordering is covered through the existing visible-order policy without changing the audited copied-batch `displayOrder` behavior.

## v0.4.1.6 Exercise Metadata Editor Test-First Extraction

- Checked at: 2026-07-03 +09:00
- Baseline: latest `origin/main` at `b5734aff26e967a48ef8ea1e9fde256043d28411`; `v0.4.1.5` tag points to the same commit.
- Existing audit map reused:
  - `docs/v0.4.1.0_repository_audit.md` identified exercise metadata editor / runtime metadata override persistence as a higher-risk remaining repository responsibility.
- Current-code consistency check:
  - `exerciseEditorData`, `saveExerciseEditor`, `resetExerciseMetadataOverride`, runtime metadata resolution facade methods, `setExerciseActive`, and `deleteExerciseIfUnused` still lived in `TrainingRepository`.
  - Seed/bootstrap, backup/restore, resolver algorithm, analysis/fatigue/badminton transfer/Lab, UI/ViewModel, and Room schema changes were not required.
- Work target:
  - Phase 1: lock existing exercise metadata editor behavior with focused regression tests.
  - Phase 2: extract the locked behavior into `ExerciseMetadataEditorService`.
  - Phase 3: bump to `v0.4.1.6` and run focused + full verification.
- Cause:
  - `TrainingRepository` still owned metadata editor data assembly, editor save, override reset, runtime metadata facade resolution, active/archive toggling, and unused custom exercise deletion after prior repository extractions.
- Changes:
  - Added `ExerciseMetadataEditorBehaviorTest`.
  - Added `ExerciseMetadataEditorService`.
  - Delegated existing `TrainingRepository` public APIs to the new service.
  - Bumped app version to `v0.4.1.6` / `401006`.
  - Updated `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json` app version fields.
  - Added `docs/v0.4.1.6_release_notes.md`.
- Phase 1 test cases added:
  - `exerciseEditorDataForNewExerciseReturnsCustomDraftDefaultsAndSortedCopySources`
  - `exerciseEditorDataForExistingExerciseReturnsEffectiveMetadataAndExcludesSelfCopySource`
  - `saveExerciseEditorCreatesCustomExerciseWithUniqueStableKeyAndOverride`
  - `saveExerciseEditorUpdatesExistingExerciseWhilePreservingStableKey`
  - `saveExerciseEditorValidationFailsWithoutPartialWrites`
  - `resetExerciseMetadataOverrideForSeedExerciseDeletesOverrideAndRestoresSeedRow`
  - `resetExerciseMetadataOverrideForMissingExerciseReturnsFalse`
  - `resolveRuntimeMetadataAndByExerciseIdReflectOverridePriorityForAllExercises`
  - `setExerciseActivePreservesMetadataOverride`
  - `deleteExerciseIfUnusedDeletesOnlyUnusedCustomExerciseAndItsOverride`
- Phase 1 result:
  - Initial test run exposed a test-only assertion issue around localized validation message substrings.
  - Test was adjusted to assert the existing validation failure type and no partial writes.
  - No production bug was identified.
- Phase 2 extraction:
  - Moved editor data assembly, save validation/transaction, override reset transaction, runtime metadata resolution facade, active/archive update, unused custom exercise deletion, and user stable-key generation into `ExerciseMetadataEditorService`.
  - Kept `TrainingRepository` as the public facade.
  - Kept ViewModel/UI call sites unchanged.
  - Kept seed/bootstrap, backup/restore, metadata resolver semantics, analysis/fatigue/badminton transfer/Lab, home/readiness, and program behavior unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/ExerciseMetadataEditorService.kt`
  - `app/src/test/java/com/training/trackplanner/data/ExerciseMetadataEditorBehaviorTest.kt`
  - `docs/v0.4.1.6_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `ExerciseMetadataEditorService`
  - `app/src/main/java/com/training/trackplanner/data/ExerciseMetadataEditorService.kt`
- New test file:
  - `app/src/test/java/com/training/trackplanner/data/ExerciseMetadataEditorBehaviorTest.kt`
- `TrainingRepository.kt` line count:
  - Before: 1479
  - After: 1376
- Tests run:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ExerciseMetadataEditor*"`: failed once due test-only validation-message assertion; passed after test-only correction.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ExerciseMetadataEditor*"` after extraction: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*RuntimeExerciseMetadataResolverTest*" --tests "*ExerciseSeedMetadataPolicyTest*" --tests "*RecordCsvBackupRestoreTest*" --tests "*AnalysisSummaryServiceTest*"`: passed.
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `132c559` `test(repository): cover exercise metadata editor behavior`
  - `ceca98b` `refactor(repository): extract exercise metadata editor service`
  - release commit pending.
- main push status: pending final release commit and push.
- tag push status: `v0.4.1.6` pending final release commit and push.
- Remaining risk areas:
  - Seed/bootstrap repair and backup/restore internals remain out of scope.
  - Runtime metadata resolver algorithm and canonical metadata policy should stay separately audited before any future changes.
- Next work candidate:
  - Re-audit remaining `TrainingRepository` responsibilities after observing this metadata editor extraction in CI.

## v0.4.1.7 Backup Restore Importer Test-First Extraction

- Checked at: 2026-07-03 +09:00
- Baseline: latest `origin/main` at `946467e6590b5cbb3a795b73221552922f0df55a`; `v0.4.1.6` tag points to the same commit.
- Work target:
  - Phase 1: add focused restore import behavior tests before production changes.
  - Phase 2: move restore CSV import orchestration out of `TrainingRepository` into `BackupRestoreImportService`.
  - Phase 3: bump to `v0.4.1.7` and run focused + full verification.
- Cause:
  - `TrainingRepository` still owned the restore CSV import body after earlier backup import/export orchestration extraction.
  - Restore import is high risk because it restores exercises, runtime metadata overrides, daily metrics, check-ins, smash speed rows, workout entries, and sets.
- Current-code consistency check:
  - `TrainingRepository.importRecordsBackup(...)` still used `BackupImportService`.
  - `TrainingRepository.importRestoreCsv(...)` still contained restore body logic before this work.
  - Existing daily-timeseries import remained separate and was not moved.
- Phase 1 test coverage added:
  - `restoreBackupPreservesRuntimeMetadataOverridePrecedence`
  - `restoreBackupPreservesCustomExerciseStableKeyAndOverride`
  - `restoreBackupUsesDailyMetricSleepAsCanonicalCheckInSleep`
  - `restoreBackupPromotesCheckInSleepWhenDailyMetricMissing`
  - `restoreBackupSkipsDuplicateSmashSpeedRows`
  - `restoreBackupGroupsSetsPreservesStateAndSkipsDuplicateEntries`
- Phase 1 result:
  - Focused restore behavior tests passed before production extraction.
  - No production bug was identified.
- Phase 2 extraction:
  - Added `BackupRestoreImportService`.
  - Moved restore CSV import orchestration to the service.
  - Kept `TrainingRepository.importRecordsBackup(...)` public API unchanged.
  - Kept `BackupImportService` dispatch behavior unchanged.
  - Kept daily-timeseries import behavior unchanged.
  - Kept shared restore helper methods in `TrainingRepository` and injected them into the new service to avoid changing shared daily-timeseries helper behavior.
- Behavior preserved:
  - Runtime metadata override restore and `safeForSeedMutation = false`.
  - Custom exercise stableKey handling.
  - DailyMetric / DailyCheckIn sleep canonicalization and promotion.
  - Smash speed duplicate skip.
  - Workout entry/set grouping, confirmed/unconfirmed restore, duplicate skip, and result counts.
  - Backup format, export format, metadata resolver semantics, analysis, UI, Room schema, and ViewModel call sites.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/BackupRestoreImportService.kt`
  - `app/src/test/java/com/training/trackplanner/data/BackupRestoreImportBehaviorTest.kt`
  - `docs/v0.4.1.7_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `BackupRestoreImportService`
  - `app/src/main/java/com/training/trackplanner/data/BackupRestoreImportService.kt`
- New test file:
  - `app/src/test/java/com/training/trackplanner/data/BackupRestoreImportBehaviorTest.kt`
- `TrainingRepository.kt` line count:
  - Before: 1376
  - After: 1223
- Tests run:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*BackupRestoreImportBehaviorTest*"` before extraction: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*RecordCsvBackupRestoreTest*" --tests "*ExerciseMetadataEditorBehaviorTest*" --tests "*RuntimeExerciseMetadataResolverTest*" --tests "*ExerciseSeedMetadataPolicyTest*"`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin` after extraction: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*BackupRestoreImportBehaviorTest*"` after extraction: passed.
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `b2f0c87` `test(backup): cover restore import behavior`
  - `e9efd1a` `refactor(repository): extract backup restore import service`
  - release commit pending.
- main push status: pending final release commit and push.
- tag push status: `v0.4.1.7` pending final release commit and push.
- Remaining risk areas:
  - Restore helper internals remain sensitive and should not be reformatted or "improved" without dedicated tests.
  - Daily-timeseries import remains in `TrainingRepository`; do not merge it into restore service without a separate audit.
- Next work candidate:
  - Re-audit the remaining import/daily-timeseries helper boundary before another repository extraction.

## v0.4.1.8 Backup Restore Importer Extraction Completion

- Checked at: 2026-07-04 +09:00
- Baseline: latest `origin/main` at `9248ec2e55dd8615b8d409b9b770cde51b30640f`; `v0.4.1.7` tag points to the same commit.
- Work target:
  - Verify that the v0.4.1.7 backup restore importer extraction is fully wired into production flow.
  - Remove any remaining private `TrainingRepository.importRestoreCsv(...)` body only if it still exists.
  - Bump release metadata to `v0.4.1.8`.
- Current-code consistency check:
  - `TrainingRepository.importRecordsBackup(...)` already delegates `restoreImporter` to `backupRestoreImportService::importRestoreCsv`.
  - `BackupRestoreImportService.importRestoreCsv(...)` exists and is used by the production import flow.
  - Private `TrainingRepository.importRestoreCsv(...)` is already absent.
  - `importDailyTimeseriesCsv(...)` remains in `TrainingRepository`, unchanged.
- Cause:
  - The follow-up request assumed v0.4.1.7 had added the restore service/tests but had not completed wiring/removal.
  - CLI inspection showed the extraction completion was already present in the v0.4.1.7 baseline.
- Changes:
  - No production Kotlin refactor was needed.
  - Bumped `versionName` to `v0.4.1.8` and `versionCode` to `401008`.
  - Updated canonical metadata manifest app version fields to `v0.4.1.8`.
  - Added `docs/v0.4.1.8_release_notes.md`.
  - Appended this worklog entry.
- Behavior preserved:
  - Backup CSV format unchanged.
  - Restore semantics unchanged.
  - Import result counts and duplicate detection unchanged.
  - Runtime metadata override restore and `safeForSeedMutation = false` unchanged.
  - Custom exercise stableKey restore unchanged.
  - DailyMetric / DailyCheckIn sleep canonicalization unchanged.
  - Smash speed restore unchanged.
  - Workout entry/set restore and confirmed/unconfirmed handling unchanged.
  - Metadata resolver semantics, analysis, UI, Room schema, and ViewModel call sites unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `docs/v0.4.1.8_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - None.
- `TrainingRepository.kt` line count:
  - Before: 1223
  - After: 1223
- Tests run:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*BackupRestore*" --tests "*RecordCsvBackupRestoreTest*" --tests "*ExerciseMetadataEditorBehaviorTest*" --tests "*RuntimeExerciseMetadataResolverTest*" --tests "*ExerciseSeedMetadataPolicyTest*"`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - release commit pending.
- main push status: pending final release commit and push.
- tag push status: `v0.4.1.8` pending final release commit and push.
- Remaining risk areas:
  - Daily-timeseries import remains in `TrainingRepository` and should not be moved without a separate audit.
  - Restore helper callbacks remain behavior-sensitive; avoid cleanup-only rewrites without tests.
- Next work candidate:
  - Re-audit remaining daily-timeseries import and restore helper boundaries before any further backup import extraction.

## v0.4.1.9 Daily-Timeseries Import Test-First Extraction

- Checked at: 2026-07-04 +09:00
- Baseline: latest `origin/main` at `f6484def5831d12d71ad9ab01e697fd4b11be907`; `v0.4.1.8` tag points to the same commit.
- Work target:
  - Add focused daily-timeseries CSV import behavior tests first.
  - Move the daily-timeseries import body out of `TrainingRepository`.
  - Keep `TrainingRepository.importRecordsBackup(...)` public API unchanged.
  - Bump release metadata to `v0.4.1.9`.
- Current-code consistency check:
  - `TrainingRepository.importRecordsBackup(...)` already delegates restore import to `backupRestoreImportService::importRestoreCsv`.
  - `TrainingRepository.importRecordsBackup(...)` still delegated daily-timeseries import to private `::importDailyTimeseriesCsv` before this work.
  - `TrainingRepository.importDailyTimeseriesCsv(...)` still contained the daily-timeseries import body before this work.
- Phase 1 test coverage added:
  - `dailyTimeseriesImport_importsMetricsAndGeneratedEntries`
  - `dailyTimeseriesImport_skipsGeneratedEntriesWhenDateAlreadyImported`
  - `dailyTimeseriesImport_keepsExistingNullOverwritePolicyForPartialMetricRows`
  - `dailyTimeseriesImport_reportsWarningsAndSkipsInvalidDateRows`
- Phase 1 result:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*DailyTimeseriesImportBehaviorTest*"` passed before production extraction.
- Phase 2 extraction:
  - Added `DailyTimeseriesImportService`.
  - Moved the daily-timeseries import flow out of `TrainingRepository`.
  - Wired `BackupImportService` `dailyTimeseriesImporter` to `dailyTimeseriesImportService::importDailyTimeseriesCsv`.
  - Removed the private `TrainingRepository.importDailyTimeseriesCsv(...)` body.
  - Kept daily-timeseries category mapping and imported exercise creation as repository callbacks to avoid changing existing metadata/category helper behavior.
- Behavior preserved:
  - Daily-timeseries CSV format unchanged.
  - Date parsing and warning behavior unchanged.
  - DailyMetric upsert behavior unchanged.
  - sleepHours/bodyWeightKg null overwrite behavior unchanged.
  - Duplicate date entry skip behavior unchanged.
  - Import result counts unchanged.
  - Backup restore behavior unchanged.
  - Metadata resolution, analysis, UI, Room schema, and ViewModel call sites unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `app/src/main/java/com/training/trackplanner/data/TrainingRepository.kt`
  - `app/src/main/java/com/training/trackplanner/data/DailyTimeseriesImportService.kt`
  - `app/src/test/java/com/training/trackplanner/data/DailyTimeseriesImportBehaviorTest.kt`
  - `docs/v0.4.1.9_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `DailyTimeseriesImportService`
  - `app/src/main/java/com/training/trackplanner/data/DailyTimeseriesImportService.kt`
- New test file:
  - `app/src/test/java/com/training/trackplanner/data/DailyTimeseriesImportBehaviorTest.kt`
- `TrainingRepository.kt` line count:
  - Before: 1223
  - After: 1125
- Tests run:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*DailyTimeseriesImportBehaviorTest*"` before extraction: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed after extraction.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*DailyTimeseries*" --tests "*BackupRestore*" --tests "*RecordCsvBackupRestoreTest*" --tests "*AnalysisSummaryServiceTest*"`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*RuntimeExerciseMetadataResolverTest*" --tests "*ExerciseSeedMetadataPolicyTest*" --tests "*ExerciseMetadataEditorBehaviorTest*"`: passed.
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - `4328edf` `test(backup): cover daily timeseries import behavior`
  - `22bf844` `refactor(repository): extract daily timeseries import service`
  - release commit pending.
- main push status: pending final release commit and push.
- tag push status: `v0.4.1.9` pending final release commit and push.
- Remaining risk areas:
  - The daily-timeseries category mapping remains in `TrainingRepository` as a callback; move it only with a separate small test if needed.
  - Backup restore and daily-timeseries import should remain separate services unless a future audit shows a safe shared boundary.
- Next work candidate:
  - Re-audit remaining `TrainingRepository` callbacks/helpers after observing v0.4.1.9 in CI.

## v0.4.1.10 ProgramBuilder Policy Extraction

- Checked at: 2026-07-04 +09:00
- Baseline: latest `origin/main` at `c44c1537f3953375175e84ea2d7779372110a60f`; `v0.4.1.9` tag points to the same commit.
- Work target:
  - Add focused ProgramBuilder prescription/duration/session-fit behavior tests first.
  - Move only the tested prescription policy helpers out of `ProgramBuilder`.
  - Keep generated program behavior and ProgramBuilder public behavior unchanged.
  - Bump release metadata to `v0.4.1.10`.
- Current-code consistency check:
  - `ProgramBuilder.kt` still owned `prescribe`, `exerciseCount`, `warmupReserveSeconds`, `estimateItemDurationSeconds`, and `fitRequiredPrescription`.
  - Those helpers were separable without changing candidate selection, template selection, fatigue gate filtering, warnings, validation, repository, Room, metadata, backup, or analysis paths.
- Phase 1 test coverage added:
  - exercise count minute bands.
  - warmup reserve minute bands.
  - role-based sets/reps and volume/fatigue factors.
  - timed exercise seconds and label format.
  - fatigue gate RPE cap.
  - item duration estimate.
  - required-slot fit reduction.
- Phase 1 result:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ProgramPrescriptionPolicyBehaviorTest*"` passed before extraction.
- Phase 2 extraction:
  - Added `ProgramPrescriptionPolicy`.
  - Moved `prescribe`, `exerciseCount`, `warmupReserveSeconds`, `estimateItemDurationSeconds`, and `fitRequiredPrescription` out of `ProgramBuilder`.
  - Updated `ProgramBuilder` to delegate only those helpers to the new policy.
  - Updated the behavior test to call `ProgramPrescriptionPolicy` directly after extraction.
- Behavior preserved:
  - Candidate selection unchanged.
  - Template selection unchanged.
  - Fatigue gate semantics unchanged.
  - Generated program output shape, warnings, and validation unchanged.
  - Repository, ViewModel/UI, Room schema, metadata, backup, and analysis paths unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/assets/metadata/canonical_exercise_metadata_manifest.json`
  - `app/src/main/java/com/training/trackplanner/data/ProgramBuilder.kt`
  - `app/src/main/java/com/training/trackplanner/data/ProgramPrescriptionPolicy.kt`
  - `app/src/test/java/com/training/trackplanner/data/ProgramPrescriptionPolicyBehaviorTest.kt`
  - `docs/v0.4.1.10_release_notes.md`
  - `docs/codex_worklog.md`
- New service/class/file:
  - `ProgramPrescriptionPolicy`
  - `ProgramPrescription`
  - `docs/v0.4.1.10_release_notes.md`
- New test file:
  - `app/src/test/java/com/training/trackplanner/data/ProgramPrescriptionPolicyBehaviorTest.kt`
- `ProgramBuilder.kt` line count:
  - Before: 978
  - After: 898
- Tests run:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ProgramPrescriptionPolicyBehaviorTest*"` before extraction: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed after extraction.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ProgramPrescriptionPolicyBehaviorTest*"` after extraction: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*ProgramPrescription*" --tests "*ProgramBuilder*" --tests "*ProgramSkeletonGenerator*" --tests "*ProgramGeneratorUsesResolvedRuntimeMetadata*" --tests "*ProgramTemplateCatalog*" --tests "*ProgramGeneratedQuality*" --tests "*ProgramFallbackRolePolicy*" --tests "*ProgramCoveragePolicy*" --tests "*ProgramArchitectureFoundation*"`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*RecordMutation*" --tests "*BackupRestore*" --tests "*DailyTimeseries*"`: passed.
  - final `.\\gradlew.bat --version`, `compileDebugKotlin`, `testDebugUnitTest`, and `assembleDebug` pending release verification.
- Commit hash:
  - `01f2e18` `test(program): cover prescription and duration policies`
  - `0361f82` `refactor(program): extract prescription policy`
  - release commit pending.
- main push status: pending final release commit and push.
- tag push status: `v0.4.1.10` pending final release commit and push.
- Remaining risk areas:
  - `ProgramBuilder` still owns candidate scoring and slot selection; do not move those without separate tests.
  - `ProgramPrescriptionPolicy.fitRequiredPrescription` preserves the existing label behavior when reducing set count.
- Next work candidate:
  - Re-audit remaining `ProgramBuilder` scoring/selection helpers after observing v0.4.1.10 in CI.

## v0.4.2.4 Fatigue OFI Status / Axis Warning Separation

- Baseline:
  - Started from latest `main` at `495d27d` after the v0.4.2.3 fatigue/readiness wording hotfix.
- Work target:
  - Keep the Home "현재 피로도 상태" overall label based only on canonical OFI.
  - Move axis-specific high/very-high guidance into a separate current-axis message.
  - Keep projected/expected fatigue wording separate from current-axis warnings.
- Cause:
  - The Home card combined an OFI score with an axis-derived label, so one very-high axis could make a normal OFI day look like an overall deep fatigue state.
- Changes:
  - Added `TodayFatigueStatusLabeler.currentSummary(...)` for OFI label plus separate current-axis guidance.
  - Added `TodayFatigueStatusLabeler.axisSummary(...)` for analysis readiness UI axis guidance.
  - Added `axisMessage` and `levelCountMessage` to `HomeFatigueCardSummary`.
  - Updated Home and analysis readiness UI to show current-axis guidance below the overall status.
  - Updated focused tests for OFI/axis separation, very-high priority over high axes, high-only axes, all-good message, canonical axis order, and level-count totals.
  - Bumped version metadata to `v0.4.2.4` / `402004`.
- Behavior preserved:
  - OFI calculation unchanged.
  - Fatigue axis calculation unchanged.
  - Readiness thresholds unchanged.
  - Projected/expected fatigue calculation and wording path unchanged except for avoiding current-label coupling.
  - Plan, record, backup, metadata, and program logic unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/java/com/training/trackplanner/AnalysisCoachUi.kt`
  - `app/src/main/java/com/training/trackplanner/HomeScreen.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/DailyFatigueModels.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/HomeFatigueCardSummaryFactory.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabeler.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/fatigue/HomeFatigueCardSummaryFactoryTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabelerTest.kt`
  - `docs/v0.4.2.4_release_notes.md`
  - `docs/codex_worklog.md`
- Focused test result:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*TodayFatigueStatusLabelerTest*" --tests "*HomeFatigueCardSummaryFactoryTest*"`: passed.
- Final verification:
  - First `.\\gradlew.bat :app:testDebugUnitTest` attempt hit a transient Windows file-lock delete failure on `R.jar`.
  - Retried `.\\gradlew.bat :app:testDebugUnitTest`: passed.
- Final verification:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
  - `.\\gradlew.bat :app:assembleDebug`: passed.
- Commit hash:
  - pending.
- main push status:
  - pending.
- tag push status:
  - `v0.4.2.4` pending.

## v0.4.2.5 Fatigue Wording Hotfix

- Baseline:
  - Started from latest `origin/main` at `355f7b5` / `v0.4.2.4`.
- Work target:
  - Change only displayed strings for the separated OFI status and axis warning UI.
  - Preserve OFI classifier logic, fatigue calculations, readiness thresholds, and projected/expected fatigue logic.
- Cause:
  - v0.4.2.4 separated OFI status from axis warnings, but final Korean copy needed exact wording and canonical axis names.
- Changes:
  - Changed the Home current line from `현재 피로도: <score> · <label>` to `현재 상태: <score> · <OFI label>`.
  - Changed OFI display labels to include `피로도`, e.g. `피로도 보통`.
  - Restored axis names `관절/건/충격` and `회복 지속`.
  - Updated very-high, high, and all-good axis guidance strings.
  - Bumped version metadata to `v0.4.2.5` / `402005`.
- Behavior preserved:
  - OFI canonical classifier still owns the overall status label.
  - Axis warnings still do not overwrite the OFI label.
  - Count line remains `축별 상태: 매우 높음(n), 높음(m), 보통(l), 낮음(r)`.
  - Projected/expected fatigue logic unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/java/com/training/trackplanner/HomeScreen.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabeler.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/fatigue/HomeFatigueCardSummaryFactoryTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabelerTest.kt`
  - `docs/v0.4.2.5_release_notes.md`
  - `docs/codex_worklog.md`
- Focused test result:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*TodayFatigueStatusLabelerTest*" --tests "*HomeFatigueCardSummaryFactoryTest*"`: passed.
- Final verification:
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
- Commit hash:
  - pending.
- main push status:
  - pending.
- tag push status:
  - `v0.4.2.5` pending.

## v0.4.2.6 Fatigue Axis Warning Wording Follow-up

- Baseline:
  - Started from latest `origin/main` at `c27061c` / `v0.4.2.5`.
- Work target:
  - Keep axis names in warning copy without repeating them awkwardly.
  - Remove generic `해당 스트레스` wording from current-axis warning copy.
- Cause:
  - The previous wording either used generic wording or, during correction, repeated the axis list twice.
- Changes:
  - Very-high axis message now uses `<축 이름> 피로도가 높습니다. 주의하세요.`
  - High axis message now uses `<축 이름> 피로도가 높습니다. 스트레스를 줄이면 좋습니다.`
  - Bumped version metadata to `v0.4.2.6` / `402006`.
- Behavior preserved:
  - OFI canonical classifier still owns the overall status label.
  - Axis warnings still do not overwrite the OFI label.
  - Axis level count line unchanged.
  - Projected/expected fatigue logic unchanged.
- Modified files:
  - `app/build.gradle.kts`
  - `app/src/main/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabeler.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/fatigue/HomeFatigueCardSummaryFactoryTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabelerTest.kt`
  - `docs/v0.4.2.6_release_notes.md`
  - `docs/codex_worklog.md`
- Focused test result:
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*TodayFatigueStatusLabelerTest*" --tests "*HomeFatigueCardSummaryFactoryTest*"`: passed.
- Commit hash:
  - pending.
- main push status:
  - pending.
- tag push status:
  - `v0.4.2.6` pending.

## v0.4.2.6 Canonical OFI Fatigue Pipeline Cleanup

- Baseline:
  - Started from latest `origin/main` at `f7ab373` / `v0.4.2.6`.
- Work target:
  - Make the Analysis fatigue screen and Home fatigue card use canonical OFI as the single user-facing fatigue source.
  - Keep readiness safety guardrails, performance decrease, discomfort, and movement limitation signals separate from fatigue-axis judgement.
- Cause:
  - The fatigue UI still mixed canonical OFI, readiness presentation axes, readiness detail sections, and recovery residual wording.
  - This could expose `회복 지속` as a user-facing fatigue axis and blur the difference between fatigue load and safety/readiness signals.
- Changes:
  - Canonical OFI aggregation now uses only five displayed fatigue axes.
  - Displayed axes are limited to `신경계`, `전신 근육`, `국소 근육`, `관절·건·충격`, and `동작·집중`.
  - `회복 지속` is removed from fatigue-axis selector, graph series, current-axis summary, cause analyzer axes, and weekly burden display.
  - Analysis top card now shows canonical current state, judgement, axis warning, and count line from `DailyFatigueState`.
  - Removed the `세부 판단 보기` readiness detail UI from the fatigue screen.
  - Added `수행 감소 및 불편감 신호 정리` for performance/discomfort safety signals.
  - Kept `수면 보정 코칭 신호` as a separate coaching signal block.
  - Updated single-axis warning copy so the axis name appears once and `해당 스트레스` is not used.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/AnalysisCoachUi.kt`
  - `app/src/main/java/com/training/trackplanner/AnalysisDetailScreens.kt`
  - `app/src/main/java/com/training/trackplanner/TrainingViewModel.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/coach/CoachCheckInInterpreter.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/coach/CoachFatigueCauseAnalyzer.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/coach/JointTendonWarningAnalyzer.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/DailyFatigueCalculator.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/FatigueAnalysisMapper.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/FatigueAnalysisModels.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/HomeFatigueCardSummaryFactory.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/fatigue/ui/FatigueAnalysisControls.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/lab/AnalysisMetricRegistry.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabeler.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/trends/PerformanceTrendSentenceBuilder.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/coach/CoachFatigueCauseAnalyzerTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/fatigue/FatigueAnalysisMapperTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/fatigue/HomeFatigueCardSummaryFactoryTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/readiness/TodayFatigueStatusLabelerTest.kt`
  - `docs/v0.4.2.6_canonical_ofi_fatigue_pipeline.md`
  - `docs/codex_worklog.md`
- Behavior preserved:
  - Readiness safety guardrails remain available as separate coaching signals.
  - projected/expected fatigue calculation is not intentionally changed.
  - versionName/versionCode unchanged.
  - no tag created.
- Existing dirty files:
  - `outputs/*` dirty files were not touched or staged.
- Verification:
  - `.\\gradlew.bat --version`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest --tests "*TodayFatigueStatusLabelerTest*" --tests "*HomeFatigueCardSummaryFactoryTest*" --tests "*FatigueAnalysisMapperTest*" --tests "*CoachFatigueCauseAnalyzerTest*" --tests "*CoachCheckInIntegrationTest*"`: passed.
  - `.\\gradlew.bat :app:compileDebugKotlin`: passed.
  - `.\\gradlew.bat :app:testDebugUnitTest`: passed.
- Commit hash:
  - pending.
- main push status:
  - pending.
- tag push status:
  - no new tag for this cleanup.

## Canonical OFI Fatigue Detail UI Follow-up

- Baseline:
  - Started from latest `origin/main` at `fa9ea52` / `v0.4.2.6`.
- Work target:
  - Add an expandable five-axis detail view to `주의할 피로 축과 주요 기여 운동`.
  - Combine performance/discomfort and sleep coaching blocks into `인식 신호`.
- Cause:
  - The collapsed fatigue card did not let users compare all canonical axes or see axis-specific exercise contributors.
  - Recognition signals were split across two top-level cards.
- Changes:
  - Added canonical axis contribution scores to the existing fatigue-cause model without changing OFI calculation or thresholds.
  - Added `자세히 보기` / `접기` state; expanded content always shows 신경계, 전신 근육, 국소 근육, 관절·건·충격, and 동작·집중.
  - Shows contributors only for high or very-high axes, deduplicates equal display names, and applies the 1.5x top-contributor rule.
  - Replaced the two separate signal cards with one `인식 신호` card containing performance/discomfort and sleep subsections.
- Behavior preserved:
  - Canonical OFI remains the only fatigue-state source in the fatigue screen.
  - Raw scores, thresholds, z-scores, percentiles, stable keys, and fallback IDs are not displayed.
  - Performance/discomfort and sleep signals remain separate from OFI axis judgement.
  - versionName/versionCode and tags are unchanged.
- Modified files:
  - `app/src/main/java/com/training/trackplanner/AnalysisCoachUi.kt`
  - `app/src/main/java/com/training/trackplanner/AnalysisDetailScreens.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/coach/CoachAnalysisModels.kt`
  - `app/src/main/java/com/training/trackplanner/analysis/coach/CoachFatigueCauseAnalyzer.kt`
  - `app/src/test/java/com/training/trackplanner/FatigueAxisCauseCardTest.kt`
  - `app/src/test/java/com/training/trackplanner/analysis/coach/CoachFatigueCauseAnalyzerTest.kt`
  - `docs/v0.4.2.6_canonical_ofi_fatigue_pipeline.md`
  - `docs/codex_worklog.md`
- Verification:
  - `.\gradlew.bat --version`: passed.
  - Focused fatigue UI and cause tests: passed.
  - `.\gradlew.bat :app:testDebugUnitTest`: passed.
  - GitHub Actions: pending.
- Commit hash:
  - pending.
- main push status:
  - pending.
- tag push status:
  - no new tag requested.
## Bayesian Time-Series Lab Dynamic Analysis

- Baseline:
  - Started from latest `origin/main` at `4b7d4be323eb893f7ef15787e8d4d6f60706945e`.
  - Existing `outputs/*` changes were already dirty and were not modified or staged.
- Audit result:
  - The prior lab path was a weekly single-Y ridge-like lag regression. It did not implement a multivariate BVAR, Bayesian VECM, structural shock identification, or true IRF routing.
- Changes:
  - Added aligned weekly preprocessing, candidate screening, ADF/KPSS-style integration diagnostics, first-difference transformations for non-cointegrated I(1) series, Bayesian lag posterior selection, and horizon reduction from 8 down to 1.
  - Added X-one/Y-many/Z-zero-or-more request handling and UI disclosure for selected model, actual horizon, lag posterior, transformations, aligned period, automatic endogenous variables, and Cholesky ordering.
  - Added rolling-origin log-predictive-density endogenous-variable selection with a sample-based K cap and explicit selection diagnostics.
  - Added Cholesky one-standard-deviation structural shocks, canonical temporal ordering, adjacent-order sensitivity diagnostics, Minnesota-style BVAR empirical-Bayes shrinkage, rank-1 Bayesian VECM, and explicit BVAR fallback.
  - Preserved the old `LaggedTimeSeriesAnalyzer` public compatibility facade by delegating it to the new analyzer.
- New files:
  - `BayesianTimeSeriesModels.kt`
  - `BayesianTimeSeriesSupport.kt`
  - `BayesianLocalProjectionEstimator.kt`
  - `BayesianDynamicEstimators.kt`
  - `CointegrationAnalyzer.kt`
  - `CholeskyShockIdentifier.kt`
  - `EndogenousVariableSelector.kt`
  - `BayesianTimeSeriesAnalyzer.kt`
  - `docs/bayesian_time_series_lab_architecture.md`
- Focused verification:
  - `:app:compileDebugKotlin`: passed.
  - `:app:testDebugUnitTest --tests "*LaggedTimeSeriesAnalyzerTest*"`: passed.
- Version and release:
  - Version name/code unchanged as requested.
  - No release tag created or moved.
- Commit:
  - `feat(analysis): implement Bayesian time series lab`.
- Pending at this log point:
  - main push and GitHub Actions verification.

## Time-Series Analysis Phase A Numeric Foundation

Cause
- Started from latest `origin/main` at `25cb01448ea5926841a4b89d9738da135704059a` on branch `feat/time-series-phase-a`.
- The previous lab implementation included hand-coded matrix inverse, determinant, Cholesky decomposition, and power-iteration eigen logic in the analysis path.
- The alignment layer compressed the time axis to common observed weeks, which made lag, first-difference, and horizon rows depend on list positions rather than exact calendar weeks.
- Existing `outputs/*` files were dirty before this work and were intentionally ignored and not staged.

Pre-change numeric audit

| File | Function | Current algorithm | Problem | Replacement |
|---|---|---|---|---|
| `BayesianTimeSeriesSupport.kt` | `BayesianLinearRegression.invert` | Gauss-Jordan inverse | explicit inverse and pivot logic lived in app code | `StableLinearAlgebra.solveSpd` |
| `BayesianTimeSeriesSupport.kt` | `BayesianLinearRegression.logDeterminant` | custom elimination determinant | determinant path was not SPD-specific | `StableLinearAlgebra.logDetSpd` |
| `BayesianDynamicEstimators.kt` | `cholesky` | hand-coded Cholesky | custom SPD decomposition and positivity threshold | `StableLinearAlgebra.cholesky` adapter |
| `CointegrationAnalyzer.kt` | `analyze` | `S11^-1 S10 S00^-1 S01` via custom inverse | explicit inverse and asymmetric product | `StableLinearAlgebra.johansenFormEigen` |
| `CointegrationAnalyzer.kt` | `largestEigenvalue` | Rayleigh quotient over dominant vector | single eigenvalue only | full generalized eigen spectrum |
| `CointegrationAnalyzer.kt` | `dominantEigenvector` | power iteration | custom eigen solver and no residual validation | Commons Math `EigenDecomposition` through whitening |
| `BayesianTimeSeriesSupport.kt` | `TimeSeriesAlignmentService.align` | common observed weeks only | compressed time axis hid calendar gaps | continuous weekly calendar grid with cell states |

Changes
- Added `implementation("org.apache.commons:commons-math3:3.6.1")`.
- Added `StableLinearAlgebra` with SPD solves, least-squares solves, Cholesky, rank, condition number, singular values, symmetric eigen, generalized symmetric eigen, SPD log determinant, symmetry checks, positive-definite checks, and relative asymmetry.
- Replaced app-owned inverse/determinant/Cholesky/power-iteration calls in the time-series lab path.
- Added `TimeSeriesCalendarGrid`, `TimeSeriesCell`, `TimeSeriesCellState`, `TimeSeriesModelRow`, and row exclusion reasons.
- Changed alignment to keep continuous weekly calendar weeks and distinguish observed values, structural zero, and missing cells.
- Added exact lag, first-difference, horizon, and row-builder primitives.
- Added Python/SciPy fixture generator under `tools/time_series_reference/` plus deterministic generated JSON fixtures.
- Added `tools/check_time_series_numeric_sources.py` to block direct inverse, hand eigen, hand determinant, and direct decomposition usage outside the wrapper.

Reason
- Cholesky is the correct primitive for SPD systems and log determinants.
- RRQR/SVD avoids normal-equation inverse for least-squares fallback.
- Whitening `A v = lambda B v` through `B = L L'` avoids forming `B^-1 A` and preserves the symmetric-definite eigenproblem.
- Continuous calendar weeks make missing values explicit and prevent W04 from becoming a fake lag-1 successor of W02.

Result
- PHASE A now provides a verified numeric foundation and time-indexing foundation only.
- Kotlin tests compare Commons Math results to NumPy/SciPy golden fixtures for solves, SVD, symmetric eigen, generalized eigen, and Johansen-form primitive.
- PHASE B BVAR posterior, PHASE C Bayesian Local Projection rebuild, PHASE D full Johansen/VECM, PHASE E UI integration, version bump, and tags remain intentionally untouched.

Tests
- `python tools/time_series_reference/generate_phase_a_fixtures.py`: passed using bundled Python plus installed SciPy.
- `python tools/check_time_series_numeric_sources.py`: passed.
- `.\gradlew.bat --version`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StableLinearAlgebraTest*" --tests "*TimeSeriesCalendarGridTest*" --tests "*LaggedTimeSeriesAnalyzerTest*"`: passed.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.
- APK size: before 43,073,867 bytes; after 44,234,574 bytes; delta +1,160,707 bytes.

File/Feature Map
- `StableLinearAlgebra.kt`: Commons Math wrapper and bounded jitter policy.
- `BayesianTimeSeriesModels.kt`: calendar grid, cell states, model rows, and row exclusion contracts.
- `BayesianTimeSeriesSupport.kt`: continuous grid alignment, exact lag/difference/horizon helpers, and wrapper-backed posterior regression.
- `BayesianDynamicEstimators.kt`: wrapper-backed Cholesky and valid calendar row filtering.
- `BayesianLocalProjectionEstimator.kt`: exact horizon/difference/lag row construction.
- `CointegrationAnalyzer.kt`: wrapper-backed Johansen-form primitive.
- `StableLinearAlgebraTest.kt`: Kotlin golden fixture comparisons.
- `TimeSeriesCalendarGridTest.kt`: continuous weekly grid and exact row exclusion coverage.
- `tools/time_series_reference/*`: independent Python/SciPy reference generator and fixtures.
- `tools/check_time_series_numeric_sources.py`: forbidden numeric source scanner.

Remaining
- BVAR posterior sampling, Bayesian LP posterior rebuild, full Johansen trace/max-eigen testing, Bayesian VECM routing, and final UI changes are deferred until explicit Phase B-D/E approval.

## Time-Series Analysis Phase A Hardening Correction

Cause
- Started from `feat/time-series-phase-a` at `ef26caa79f25b059b10443a06a568ecbd527dbda`.
- Phase A needed a correction pass before review because the numeric wrapper still hid too much Cholesky regularization provenance, condition number handling needed to be the standard full-rank definition, generalized eigen handling needed all-or-fail validation, calendar cell states needed lifecycle provenance, and direct triangular substitution needed to be blocked by the static scanner.
- Existing dirty `outputs/*` files remained outside the work and were not staged.

Changes
- Reworked `StableLinearAlgebra` results to expose strict/regularized Cholesky provenance, jitter amount, jitter ratio, condition number, and diagnostics.
- Kept triangular solves inside the wrapper through Commons Math calls and removed app-owned triangular substitution from the shock path.
- Changed condition number behavior so rank-deficient matrices return infinity, while a separate effective condition number remains available when needed.
- Changed generalized symmetric eigen output to return the complete validated spectrum or fail the whole result.
- Added lifecycle-aware `TimeSeriesObservation`, `MetricLifecycleMetadata`, calendar cell source/version/missing metadata, and strict continuous-grid validation.
- Fixed exact row exclusion provenance so target/source/lag cells keep distinct roles and target horizon indexing cannot overwrite same-metric lag references.
- Isolated the current cointegration route as a legacy heuristic in diagnostics instead of presenting it as a Bayesian rank posterior.
- Expanded the static numeric source scan to detect direct triangular solver names and diagonal triangular division patterns.
- Regenerated Phase A fixtures with standard condition number and lifecycle cell-state cases.

Reason
- Phase A is the numerical and calendar foundation. It should fail loudly when foundational invariants are not met instead of silently dropping eigenpairs, compressing week gaps, or hiding regularization.
- Strict SPD and regularizable SPD are different contracts; callers need to know whether jitter affected a result.
- Calendar rows must be auditable by input/lifecycle metadata, not just an enum state.

Result
- PHASE A remains a foundation-only branch. No app version, tag, release, or Phase B implementation was added.
- Numeric, calendar, row exclusion, and source-scan invariants are now covered by focused tests and deterministic fixtures.
- GitHub Actions is intended to run on the feature branch after the correction commit is pushed.

Tests
- `python tools/time_series_reference/generate_phase_a_fixtures.py`: passed with bundled Python.
- `python tools/check_time_series_numeric_sources.py`: passed.
- `.\gradlew.bat --version`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StableLinearAlgebraTest*" --tests "*TimeSeriesCalendarGridTest*" --tests "*LaggedTimeSeriesAnalyzerTest*"`: passed after fixing RHS shape and bounded jitter margin.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.

Remaining
- GitHub Actions branch verification must be dispatched after push.
- BVAR posterior sampling, Bayesian LP posterior mixtures, full Johansen trace/max-eigen testing, Bayesian VECM replacement, and final UI changes remain deferred until explicit Phase B-D/E approval.

## Time-Series Analysis Phase A Second Hardening Correction

Cause
- Started from `feat/time-series-phase-a` at `f7e1046be1fbb718ba06fa97230173a635117438`.
- The follow-up PHASE A audit found remaining contract gaps: singular PSD matrices could still be regularized, Johansen-form provenance was not preserved enough, generalized eigen validation could mix original/effective `B`, calendar bounds could be influenced by unrequested metrics, structural zero activation was too broad, conflicts were resolved by arbitrary ordering, state/value contradictions were not rejected everywhere, stationarization collapsed lifecycle provenance, legacy cointegration still routed to VECM, and final/initial source weeks were not fully diagnosed.
- Existing dirty `outputs/*` files remained ignored and were not staged.

Changes
- Added explicit Cholesky failure codes and effective matrix/numerical-rank provenance.
- Rejected exact singular PSD and rank-deficient matrices before bounded jitter.
- Made Johansen-form eigen strict by default and preserved `S00` solve plus `S11` Cholesky provenance.
- Ensured generalized eigen regularized mode validates residuals, normalization, and orthogonality against the same effective `B` matrix.
- Canonicalized raw trend dates to ISO Monday and required explicit grid/cell week starts to be Mondays.
- Limited grid bounds to requested metrics and requested lifecycle metadata.
- Made structural-zero fill start only after explicit availability or first valid observation.
- Converted unresolvable duplicate observations into `CONFLICT` cells instead of selecting by source string.
- Enforced state/value invariants for observations and cells.
- Preserved lifecycle/source-cell provenance through stationarization and recalculated transformed missing rates.
- Disabled legacy heuristic cointegration from `BAYESIAN_VECM` routing and renamed the score away from posterior-probability wording.
- Changed exact-row diagnostics so every candidate source week is included or excluded with boundary reasons.

Reason
- PHASE A must be a trustworthy numeric/calendar foundation before later Bayesian phases use it.
- Regularization cannot hide rank deficiency, calendar gaps cannot be silently compressed, and a diagnostic-only cointegration heuristic cannot drive model routing.

Result
- PHASE A now fails explicit bad inputs earlier and records the provenance needed by later Johansen/rank-posterior work.
- PHASE B/C/D/E work remains unstarted.
- No version, tag, main merge, or release work was performed.

Tests
- `python tools/time_series_reference/generate_phase_a_fixtures.py`: passed with bundled Python.
- `python tools/check_time_series_numeric_sources.py`: passed.
- `.\gradlew.bat --version`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StableLinearAlgebraTest*" --tests "*TimeSeriesCalendarGridTest*" --tests "*LaggedTimeSeriesAnalyzerTest*"`: passed.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.
- GitHub Actions is pending until the correction commit is pushed.

File/Feature Map
- `StableLinearAlgebra.kt`: Cholesky failure codes, strict Johansen primitive, effective-B generalized eigen validation.
- `BayesianTimeSeriesModels.kt`: cell/observation invariants, conflict state, routing-safe cointegration diagnostic fields.
- `BayesianTimeSeriesSupport.kt`: canonical weeks, metric-bound filtering, structural-zero activation, conflict handling, transformed provenance, complete row exclusion diagnostics.
- `CointegrationAnalyzer.kt`: legacy heuristic remains diagnostic-only.
- `BayesianTimeSeriesAnalyzer.kt`: VECM routing requires explicit future routing support and rejects invalid requested horizons.
- `AnalysisLabUi.kt`: displays legacy heuristic score without Bayesian posterior wording.
- `StableLinearAlgebraTest.kt`, `TimeSeriesCalendarGridTest.kt`, `LaggedTimeSeriesAnalyzerTest.kt`: regression coverage for the corrected contracts.
- `tools/time_series_reference/*`: regenerated edge-case fixtures.
- `tools/check_time_series_numeric_sources.py`: scanner blocks legacy posterior naming and direct routing flags.

Remaining
- Dispatch GitHub Actions after commit push.
- PHASE B posterior work, PHASE C LP rebuild, PHASE D Johansen/Bayesian VECM, and PHASE E UI integration remain blocked until explicit approval.

## Time-Series Analysis Phase A Final Contract Hardening

Cause
- Started from `feat/time-series-phase-a` at `c462b3d36d19b3e415e1489eb54dd95a300abad4`.
- The final PHASE A audit found downstream-risk gaps that could leak into later phases: strict Cholesky success did not gate rank and condition number hard enough, generalized eigen validation needed explicit finite checks, lifecycle activation still allowed implicit first-observation creation, conflict provenance needed typed ordering, transformed calendars could be compressed, candidate screening could still bypass prepared cells, and legacy cointegration names still sounded too much like validated rank output.
- Existing dirty `outputs/*` files were preserved and not staged.

Changes
- Tightened strict SPD success to require full numerical rank, finite condition diagnostics, `MAX_CONDITION_NUMBER`, finite factors, and no regularization.
- Preserved regularized SPD provenance: strict failure code, attempt/success flags, effective matrix, jitter, jitter ratio, minimum eigenvalue, matrix scale, and bounded attempts.
- Added explicit generalized-eigen finite gates for transformed matrices, eigenvalues, eigenvectors, B-metric normalization, residuals, and B-orthogonality.
- Added `MetricActivationPolicy`, typed `ObservationRevision`, conflict provenance, `MetricDataQualitySummary`, and immutable `PreparedMetricSeries`.
- Changed structural-zero and pre-creation classification so first observation only establishes activation when explicitly enabled.
- Changed `stationarize()` to preserve the full weekly calendar; first-difference first cells become unavailable instead of dropping week 1.
- Unified automatic candidate screening on prepared series and deprecated the raw screening adapter.
- Renamed legacy cointegration fields to `legacySuggestedRank` and `legacyRankOneStatistic`, with method `LEGACY_RANK_ONE_HEURISTIC`.
- Extended the Python fixture generator and static source scan for the final Phase A contracts.

Reason
- Later Bayesian phases need one safe input boundary and one calendar contract. Rank-deficient or ill-conditioned covariance, hidden jitter, unresolved conflicts, compressed calendars, and misleading legacy rank diagnostics must fail before model fitting rather than contaminating posterior work.

Result
- PHASE A now guarantees strict SPD/regularized SPD provenance, finite generalized-eigen diagnostics, explicit lifecycle activation, typed conflict resolution, structured data-quality summaries, full-calendar transformations, prepared-series candidate screening, and legacy diagnostic isolation.
- PHASE A still deliberately does not implement NIW BVAR posterior sampling, Bayesian Local Projection posterior mixtures, Johansen trace/max-eigen tests, Bayesian rank posterior, Bayesian VECM, posterior IRFs, or final UI integration.

Tests
- `python tools/time_series_reference/generate_phase_a_fixtures.py`: passed with bundled Python.
- `python tools/check_time_series_numeric_sources.py`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StableLinearAlgebraTest*" --tests "*TimeSeriesCalendarGridTest*" --tests "*LaggedTimeSeriesAnalyzerTest*"`: passed.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.
- GitHub Actions: pending after push.

File/Feature Map
- `StableLinearAlgebra.kt`: final strict/regularized SPD gates and finite generalized-eigen validation.
- `BayesianTimeSeriesModels.kt`: activation policy, typed revisions, conflict provenance, data-quality summaries, prepared-series boundary, and legacy diagnostic names.
- `BayesianTimeSeriesSupport.kt`: explicit lifecycle activation, typed conflict resolution, prepared candidate screening, full-calendar stationarization, transformed quality summaries, and prepared series.
- `EndogenousVariableSelector.kt`: candidate screening now consumes prepared series instead of raw maps.
- `CointegrationAnalyzer.kt`: legacy rank-one heuristic stays diagnostic-only and routing-disabled.
- `BayesianTimeSeriesAnalyzer.kt`: legacy diagnostic routing checks use renamed diagnostic-only fields.
- `StableLinearAlgebraTest.kt`, `TimeSeriesCalendarGridTest.kt`, `LaggedTimeSeriesAnalyzerTest.kt`: regression coverage for the final PHASE A contracts.
- `tools/time_series_reference/*`: deterministic fixture coverage for numeric/calendar/prepared-series cases.
- `tools/check_time_series_numeric_sources.py`: scanner for rank/condition gates, old legacy names, missing-rate direct reads, and dropped-week transforms.

Downstream Contract Map
- PHASE B may rely on strict covariance rejection, regularization provenance, prepared-series inputs, and unusable-rate summaries.
- PHASE C may rely on uncompressed transformed calendars and source-cell provenance.
- PHASE D may rely on strict Johansen-form primitives and complete generalized-eigen diagnostics, while legacy rank-one heuristics cannot route.
- PHASE E may rely on legacy diagnostics being labeled diagnostic-only and not as posterior probabilities or validated rank results.

Remaining
- Final local verification, commit hash, branch push, and GitHub Actions run ID must be recorded after completion.
- All posterior/model-building work remains PHASE B or later and requires explicit approval.

## Time-Series Analysis Phase A Prepared-Data Pipeline Correction

Cause
- Started from `feat/time-series-phase-a` at `257df8d155cd45e134a120d2f3255be2e71d1776`.
- The follow-up PHASE A audit confirmed four prepared-data defects:
  - `EndogenousVariableSelector` still used raw `TrendDataPoint` maps for predictive ranking and stability checks.
  - `MetricDataQualitySummary.unusableRate` could double-count one cell when a state and transformation failure overlapped.
  - Lifecycle metadata could be replaced by empty/default metadata during restriction, stationarization, or fallback preparation.
  - Revision conflict resolution could compare incompatible ordering schemes or select arbitrarily among tied highest revisions.
- Existing dirty `outputs/*` files were preserved and were not staged or modified intentionally.

Changes
- Added explicit `RevisionOrderingScheme`, lifecycle metadata provenance/fingerprints, `PreparedTimeSeriesSystem`, deterministic row fingerprints, model-eligible/usable/unusable counts, and factory-only `MetricDataQualitySummary` / `PreparedMetricSeries` creation.
- Changed conflict resolution so identical duplicates merge, heterogeneous schemes conflict, partial revision metadata conflicts, tied highest revisions with different values conflict, ordinary observation time is not revision authority, and input order is not a tie-break.
- Changed quality summaries to compute `unusableCount` from unique model-eligible cells rather than summing overlapping diagnostic subsets.
- Preserved lifecycle metadata through `restrictToWeeks` and `stationarize`; missing prepared lifecycle metadata now fails instead of silently substituting defaults.
- Changed `EndogenousVariableSelector` to consume a prepared catalog and `PreparedTimeSeriesSystem` common rows for screening, rolling predictive scoring, and stability checks.
- Added optional common source-week filtering to rolling LP scoring and dynamic-system stability fitting.
- Extended the static scan to block selector raw-series bypasses, manual summary/series construction outside the model factory, input-order conflict tie-breaks, source-string revision ordering, and unsafe lifecycle default replacement.
- Added prepared-pipeline fixtures and contract tests for unique unusable counting, lifecycle fingerprints, revision scheme conflicts, permutation invariance, prepared-series validation, and prepared-system row identity.

Reason
- PHASE B must not compare BVAR candidates over different samples, inflate unusable rates, lose lifecycle metadata before lag selection, or let conflict values enter covariance estimation.
- PHASE C must be able to prove BVAR shock and BLP response calendar alignment and must not inherit compressed or stale transformed rows.
- PHASE D must not difference across lifecycle/version boundaries or let conflicting revisions enter Johansen matrices.

Result
- Selector candidate screening, ranking, and stability checks now use the same prepared calendar, transformed values, lifecycle states, conflict decisions, row policy, and common source-week identity.
- Each eligible cell is counted exactly once as usable or unusable; transformation-failure count remains a diagnostic subset.
- Lifecycle metadata fingerprints remain stable under valid slicing and stationarization.
- Revision conflict resolution is explicit, scheme-safe, tie-safe, and permutation-invariant.
- PHASE B/C/D estimator work was not started.

Tests
- `.\gradlew.bat --version`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*TimeSeries*"`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*TimeSeriesPreparedPipelineContractTest" --tests "*TimeSeriesCalendarGridTest" --tests "*LaggedTimeSeriesAnalyzerTest" --tests "*StableLinearAlgebraTest"`: passed.
- `python tools/time_series_reference/generate_phase_a_fixtures.py`: passed with bundled Python.
- `python tools/check_time_series_numeric_sources.py`: passed with bundled Python.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.
- GitHub Actions: pending until this correction commit is pushed.

File/Feature Map
- `BayesianTimeSeriesModels.kt`: lifecycle provenance/fingerprints, explicit revision schemes, unique-cell quality summaries, prepared-series factory, prepared-system row identity.
- `BayesianTimeSeriesSupport.kt`: conflict resolution rules, prepared alignment reconstruction, metadata-preserving restriction/stationarization, factory-based summaries.
- `EndogenousVariableSelector.kt`: prepared catalog input, prepared-system common rows, raw selector bypass removal.
- `BayesianTimeSeriesAnalyzer.kt`: one prepared catalog for automatic selection and final selected-system alignment.
- `BayesianLocalProjectionEstimator.kt`: rolling predictive scoring can use prepared common source-week rows.
- `BayesianDynamicEstimators.kt`: selector stability checks can use prepared common source-week rows.
- `TimeSeriesPreparedPipelineContractTest.kt`: regression coverage for the four confirmed defects and prepared-system contracts.
- `TimeSeriesCalendarGridTest.kt`: revision-ordering expectation updated to the explicit scheme rule.
- `tools/check_time_series_numeric_sources.py`: static source guards for selector/raw, construction, lifecycle, and conflict-resolution bypasses.
- `tools/time_series_reference/*`: prepared-pipeline contract fixture and README coverage update.
- `docs/bayesian_time_series_lab_architecture.md`: prepared boundary, row identity, downstream contract map, and file responsibility map update.

Downstream Contract Map
- PHASE B may rely on `PreparedTimeSeriesSystem`, common usable rows, deterministic row fingerprints, conflict-free included rows, preserved lifecycle metadata, and unique-cell unusable rates.
- PHASE C may rely on full-calendar transformed series, source-cell provenance, and row fingerprints for shock/response alignment.
- PHASE D may rely on preserved lifecycle/version-discontinuity metadata and unresolved conflicts being excluded from numeric prepared rows.

Call-Graph Audit
- Selector entry point: `BayesianTimeSeriesAnalyzer.analyze()` prepares the catalog and calls `EndogenousVariableSelector.select()` with prepared series.
- Raw-series overloads: `TimeSeriesAlignmentService.align()` remains the ingestion boundary; `usableCandidate()` remains deprecated compatibility only.
- Prepared entry points: `alignmentFromPrepared()`, `PreparedMetricSeries.createValidated()`, and `PreparedTimeSeriesSystem.createValidated()`.
- Metadata-copy points: `alignObservations()`, `restrictToWeeks()`, and `stationarize()`; restriction/stationarization now preserve lifecycle fingerprints.
- Quality-summary constructors: only `MetricDataQualitySummary.fromCells()` inside the model factory path.
- Revision-resolution callers: `alignObservations()` delegates grouped duplicate/conflict observations to `resolveObservationConflict()`.

Remaining
- Push the branch and dispatch GitHub Actions for `feat/time-series-phase-a`.
- PHASE B posterior sampling, PHASE C Bayesian Local Projection rebuild, PHASE D Johansen/Bayesian VECM, and final UI work remain explicitly out of scope.

## Time-Series Analysis Phase A End-to-End Preparation Contract Correction

Cause
- Started from `feat/time-series-phase-a` at `291e968aaae7883c38af4076487e31480131dc52`.
- The final end-to-end PHASE A audit confirmed four remaining contract gaps:
  - automatic variable selection still happened before the final transformation plan;
  - common-row identity treated every metric too much like an undifferentiated response and was not role/horizon explicit enough;
  - slicing and compatibility scaling could bypass the validated prepared-data sample;
  - `PreparedMetricSeries` did not fully validate lifecycle metadata semantics against cell states.
- Existing dirty `outputs/*` files were preserved and were not staged or modified intentionally.

Changes
- Added immutable transformation-plan and prepared-candidate-catalog contracts.
- Changed `BayesianTimeSeriesAnalyzer` to derive the transformation plan before selector invocation, build the transformed prepared catalog once, and use that same transformed catalog for selector ranking and final model preparation.
- Changed inconclusive transformation handling: optional automatic candidates are excluded; required user-selected X/Y/Z metrics can use a documented level fallback without being labeled confirmed stationary.
- Added variable roles, row requirements, requested-horizon policy, and row-specification fingerprints.
- Changed automatic selector candidate comparisons to use the requested horizon and role-aware common source rows for both baseline and expanded systems.
- Removed the local-projection shallow slicing fallback.
- Changed BVAR/VECM compatibility scaling to calculate standardization parameters from the validated estimation/training rows only.
- Strengthened lifecycle metadata validation for structural zeros, pre-creation, not-applicable, version-discontinuity, observed values, conflicts, metadata range order, and deterministic range fingerprints.
- Extended static checks for selector ordering, horizon hard-coding, selector diagnostic recomputation, shallow LP slicing, and full-series standardization.
- Extended reference fixtures and docs for transformation planning, role-aware rows, training-only scaling, restricted-view identity, and lifecycle semantic validation.

Reason
- PHASE B must not select variables on level data while fitting differences, compare candidates over different samples, let controls unnecessarily shrink response rows, or scale covariance inputs on excluded/future rows.
- PHASE C must not let BVAR shock and BLP response paths use different transformed samples, stale sliced alignments, or horizon-1 candidate assumptions.
- PHASE D must not let lifecycle-inconsistent cells, version-discontinuity crossings, or stale restricted views enter cointegration matrices.

Result
- PHASE A now guarantees transformation-before-selection, one transformed prepared catalog for selector/final preparation, explicit variable-role row identity, requested-horizon propagation, exact common-row comparison, exact slicing, training-sample scaling, lifecycle semantic validation, and static safeguards against the known bypasses.
- PHASE B/C/D estimator work remains unstarted.
- No app version, tag, main merge, or UI work was performed.

Tests
- `.\gradlew.bat --version`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `python tools/time_series_reference/generate_phase_a_fixtures.py`: passed with bundled Python.
- `python tools/check_time_series_numeric_sources.py`: passed with bundled Python.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*TimeSeriesPreparedPipelineContractTest"`: initially failed on derived lifecycle discontinuity strictness, then passed after allowing source-derived lifecycle states.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*TimeSeries*"`: initially failed because an old fixture used a version-discontinuity observation without metadata, then passed after adding explicit lifecycle metadata to the fixture.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*TimeSeriesPreparedPipelineContractTest" --tests "*TimeSeriesCalendarGridTest" --tests "*LaggedTimeSeriesAnalyzerTest" --tests "*StableLinearAlgebraTest"`: passed.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.
- GitHub Actions: pending until this correction commit is pushed.

File/Feature Map
- `BayesianTimeSeriesModels.kt`: transformation plan/catalog models, variable-role row requirements, row-specification fingerprints, lifecycle semantic validation, metadata range fingerprint normalization.
- `BayesianTimeSeriesSupport.kt`: transformation-plan creation, transformed prepared-catalog creation, metadata-preserving exact restriction, plan-backed stationarization.
- `BayesianTimeSeriesAnalyzer.kt`: transformation-before-selection orchestration and final preparation from the same transformed catalog.
- `EndogenousVariableSelector.kt`: requested-horizon candidate scoring and role-aware common-row requirements.
- `BayesianLocalProjectionEstimator.kt`: exact validated rolling-fold slicing only.
- `BayesianDynamicEstimators.kt`: allowed-row/training-row-only scaling for compatibility BVAR/VECM paths.
- `TimeSeriesPreparedPipelineContractTest.kt`: regression coverage for transformation plan, shared transformed catalog, role-aware controls, horizon/role fingerprints, training-only scaling, and lifecycle semantic validation.
- `TimeSeriesCalendarGridTest.kt`: lifecycle metadata fixture updated for explicit version-discontinuity semantics.
- `tools/check_time_series_numeric_sources.py`: static guards for the end-to-end PHASE A bypasses.
- `tools/time_series_reference/*`: deterministic contract fixtures and README coverage for the new prepared-data contracts.
- `docs/bayesian_time_series_lab_architecture.md`: architecture, call-graph, file map, and downstream contract map update.

Downstream Contract Map
- PHASE B dependencies: one transformation plan before selection, role-aware common rows, requested-horizon fingerprints, common baseline/candidate source weeks, training-only scaling, lifecycle-consistent covariance inputs.
- PHASE C dependencies: exact restricted views, no shallow sliced alignments, no future-target requirements for contemporaneous controls, BVAR/BLP sample identity through row fingerprints.
- PHASE D dependencies: lifecycle metadata/cell-state consistency, preserved discontinuity provenance through transformations, no stale restricted lifecycle definition, and no lifecycle-prohibited cells in prepared systems.
- Prohibited legacy/raw paths: selector raw `TrendDataPoint` ranking, selector stationarity recomputation, horizon-1 candidate hard-coding, shallow `alignment.copy(...)` slicing, full-calendar standardization before allowed-row restriction, and transformed-series fallback to levels.

Remaining risks
- Later PHASE B/C/D still need real posterior estimators, fold-specific transformation policy decisions, and final UI integration.
- GitHub Actions run ID must be recorded after branch push.

## Time-Series Analysis PHASE A Single-Authority Architecture Closure

Cause
- Started from exact `feat/time-series-phase-a` baseline `e716163ef22fb0116725251179657233f7577e6f`.
- Calendar construction, lifecycle interpretation, integration diagnostics, transformation, estimator representation, row eligibility, scaling, response interpretation, shock identity, and compatibility estimation were still distributed across generic alignment helpers.
- Local guards could not prevent a later estimator from rebuilding an earlier decision or using a legacy score in a strict path.
- The approved pre-existing dirty `outputs/*` files were preserved, never modified intentionally, never staged, and never committed.

Changes
- Commit A `deddfc366e1da6e4ea054f65e3f1a3e398320e5d` (`refactor(analysis): separate strict and legacy time-series paths`): added the isolated `analysis.lab.pipeline` package, immutable raw/calendar/lifecycle/level stages, the sole raw ingestion boundary, strict preparation result types, strict dependency checks, and the explicitly named `LegacyTimeSeriesAnalyzer` compatibility facade.
- Commit B `5d6ffadd426596ac960953ff8ae91d610bf44723` (`refactor(analysis): add segment-aware representation contracts`): added exact contiguous-segment diagnostics, conservative integration aggregation, separate required/optional inconclusive policies, one canonical transformation authority, exact-once transformed series, BVAR/BLP/Johansen/VECM representation decisions, response-scale plans, and the multi-draw future shock-posterior contract.
- Commit C `73c0dbd6f9940b98b202354c816e7799adcd1e37` (`refactor(analysis): centralize prepared context row and scaling authority`): added `PreparedAnalysisContext`, eligibility-only candidate catalog, purpose-specific estimator views, explicit variable roles and horizon policies, the sole `RowPlanner`, the sole training-row `ScalingPlanner`, and validated future PHASE B/C/D input bundles.
- Commit D `pending (this commit)` (`refactor(analysis): close strict time-series preparation architecture`): added the production strict entry point, end-to-end preparation test, availability-end and deterministic conflict closure, legacy result disclosure, semantic static scans, updated contract fixtures, and the complete strict/legacy architecture and downstream responsibility maps.

Reason
- PHASE B-D need types that make raw data, stale fingerprints, locally selected rows, unrestricted scaling, transformed-level confusion, implicit shock differencing, and UI-defined response scales impossible to pass accidentally.
- PHASE E owns statistical optional-variable ranking; PHASE A now exposes eligibility and exclusion diagnostics only.
- A single root context is smaller and safer than continuing to add compatibility checks to every future estimator.

Result
- `StrictTimeSeriesPreparationPipeline` is the strict production entry and returns preparation readiness only.
- Raw `TrendDataPoint` ends in `StrictTimeSeriesIngestion.kt`; no strict downstream helper receives raw observations.
- One continuous ISO-Monday calendar and one lifecycle authority feed exact, non-concatenated segments.
- Required inconclusive X/Y/Z fails; optional inconclusive metrics are excluded without level/difference fallback.
- I(1) transforms once, while level and transformed series remain together under one root identity.
- BVAR, BLP, Johansen, and VECM representations are distinct and factory-created from the root context.
- Rows are role/horizon/purpose aware; contemporaneous controls do not require future targets.
- Scaling uses only declared training rows.
- Future BLP must accept a draw-specific `IdentifiedShockPosterior` and draw-wise response-scale policy; one deterministic mean shock is invalid.
- Legacy compatibility analysis remains isolated and explicitly labeled; no PHASE B/C/D/E estimator or final UI integration was started.

Tests
- Baseline `git fetch --all --tags`, branch switch/pull, exact HEAD check, status, log, and `git diff --name-only -- outputs`: passed; only six approved `outputs/*` paths were dirty.
- First Gradle command with Android Studio JBR and repo-local Gradle home, `.\gradlew.bat --version`: passed (Gradle 9.3.0, Java 21.0.10).
- Commit A gate: bundled-Python `tools/check_time_series_numeric_sources.py` passed; `:app:compileDebugKotlin` passed; `*StrictTimeSeriesArchitectureTest` initially exposed a Kotlin synthetic-constructor test assumption, then passed after excluding synthetic constructors.
- Commit B gate: `:app:compileDebugKotlin` passed; strict representation/architecture tests initially exposed an over-specific I0 fixture expectation, then all 10 tests passed with the conservative disagreement invariant.
- Commit C gate: `:app:compileDebugKotlin` passed; context tests first found a nonexistent fixture enum and then an intentionally excessive outlier that correctly made integration inconclusive; both fixtures were corrected and all 17 strict tests passed.
- Commit D fixture generation: bundled-Python `tools/time_series_reference/generate_phase_a_fixtures.py` passed.
- Commit D static scan: bundled-Python `tools/check_time_series_numeric_sources.py` passed.
- Commit D focused gate: `.\gradlew.bat :app:testDebugUnitTest --tests "*StrictTimeSeries*" --tests "*PreparedAnalysisContextContractTest" --tests "*TimeSeriesPreparedPipelineContractTest" --tests "*TimeSeriesCalendarGridTest" --tests "*LaggedTimeSeriesAnalyzerTest" --tests "*StableLinearAlgebraTest"` passed.
- Final `.\gradlew.bat :app:testDebugUnitTest`: passed.
- Final `.\gradlew.bat :app:compileDebugKotlin`: passed.
- Final `.\gradlew.bat :app:assembleDebug`: passed.
- GitHub Actions: pending until Commit D is pushed; final run ID, SHA, and result belong in the completion report.

File/Feature Map
- `analysis/lab/pipeline/StrictTimeSeriesStages.kt`: immutable lifecycle, calendar, level-series, request/result, and fingerprint foundation.
- `analysis/lab/pipeline/StrictTimeSeriesIngestion.kt`: raw observation boundary, canonical week/calendar construction, conflict/lifecycle derivation, and strict production entry.
- `analysis/lab/pipeline/StrictTimeSeriesDiagnostics.kt`: contiguous segments and segment-aware integration assessment authority.
- `analysis/lab/pipeline/StrictTimeSeriesRepresentation.kt`: inconclusive policies, transformation, transformed catalog, estimator representation, response scale, and future shock posterior.
- `analysis/lab/pipeline/PreparedAnalysisContext.kt`: root context and candidate eligibility catalog.
- `analysis/lab/pipeline/PreparedEstimatorViews.kt`: BVAR/BLP/Johansen/VECM/candidate read-only views.
- `analysis/lab/pipeline/PreparedRowAndScalingPlans.kt`: variable roles, horizon identity, row authority, and scaling authority.
- `analysis/lab/pipeline/FutureEstimatorBoundaries.kt`: validated future BVAR/BLP/Johansen/VECM input bundles without estimator math.
- `BayesianTimeSeriesAnalyzer.kt`, `LaggedTimeSeriesAnalyzer.kt`, `AnalysisLabUi.kt`: explicitly named legacy compatibility routing and disclosure.
- `StrictTimeSeriesArchitectureTest.kt`: raw/calendar/conflict/identity/package-boundary contracts.
- `StrictTimeSeriesRepresentationContractTest.kt`: segment/inconclusive/transformation/representation/response/shock contracts.
- `PreparedAnalysisContextContractTest.kt`: context/view/row/horizon/scaling/candidate-deferral contracts.
- `StrictTimeSeriesEndToEndTest.kt`: production-like raw-to-context closure across lifecycle states, I(0), I(1), optional inconclusive, multiple Y/Z, and horizons.
- `tools/check_time_series_numeric_sources.py`: numeric and strict semantic architecture scan.
- `tools/time_series_reference/*`: independent numeric fixtures plus explicit single-authority contract tables.
- `docs/bayesian_time_series_lab_architecture.md`: strict/legacy graphs, phase ownership, stage map, authority audit, and downstream contracts.

Remaining
- PHASE B: real NIW/Minnesota BVAR posterior and draw-specific structural shock identification.
- PHASE C: real Bayesian Local Projection with draw-wise shock propagation and response reconstruction.
- PHASE D: validated Johansen diagnostics, rank posterior, and Bayesian VECM.
- PHASE E: automatic endogenous-variable ranking, model comparison, and final UI labels/integration.
- None of those estimators or UI stages were started in this task.

## PHASE A final shock/revision identity closure

Cause
- Continued only on `feat/time-series-phase-a` from exact baseline `2269947fb0c34c2cf52528f4d99ea97e78c2d370`.
- The remaining PHASE A gaps were narrow: BVAR shock weeks still allowed caller-supplied subsets, shock posterior fingerprints still depended on accepted draw input order, and strict ingestion could still manufacture conflict cells from unresolved duplicate raw observations.
- Approved dirty `outputs/*` files were left untouched and unstaged.

Changes
- Commit pending (`fix(analysis): close strict shock and revision identity gaps`): made `BvarPosteriorSourceIdentity` require eligible source weeks to exactly equal `input.rowPlan.rows.map { it.sourceWeek }`.
- Canonicalized `IdentifiedShockPosterior` accepted draw ordering and rejected-diagnostic ordering before storing and fingerprinting.
- Added accepted/rejected draw ID disjointness and duplicate rejected-draw validation.
- Routed `RawTimeSeriesInput.fromTrendSeries` through the existing `TimeSeriesAlignmentService` resolver and added `fromResolvedAlignment` as the strict adapter.
- Changed raw strict ingestion to reject duplicate metric/week observations and to consume one resolved observation or explicit conflict result per metric/week.
- Preserved conflict provenance in strict provenance fields without adding a second resolver, RowPlanner, ScalingPlanner, context, pipeline layer, or estimator implementation.

Reason
- PHASE B/C estimators must not infer shock domains, posterior draw identity, or revision precedence outside the PHASE A authorities.
- Exact row-plan equality blocks fake or partial shock domains.
- Canonical draw identity makes semantic posterior identity independent of caller list ordering.
- Existing typed revision/conflict resolution remains the sole revision authority; strict ingestion is now only a consumer.

Result
- Caller-controlled shock-week subset/superset inputs are rejected.
- Shock posterior fingerprints are stable across accepted draw and rejected diagnostic permutation.
- Raw duplicate revision bypass is rejected at the strict boundary; resolver output and explicit conflict provenance survive strict ingestion.
- PHASE B, C, D, and E estimator implementation remains unstarted.

Tests
- `.\gradlew.bat --version`: passed with Android Studio JBR and repo-local `.gradle-user-home`.
- Bundled Python `tools/check_time_series_numeric_sources.py`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StrictTimeSeriesRepresentationContractTest" --tests "*StrictTimeSeriesArchitectureTest" --tests "*StrictTimeSeriesIntegrationContractTest" --tests "*StrictTimeSeriesEndToEndTest"`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest`: passed.
- `.\gradlew.bat :app:assembleDebug`: passed.

Ponytail review
- Ponytail was available in `full` mode as an over-engineering guard.
- Review result: no new planner/resolver/context/pipeline abstraction was added; the fix reused existing PHASE A authorities.

Remaining
- PHASE B: actual BVAR posterior and structural shock estimation.
- PHASE C: actual BLP estimation using draw-by-draw shock posterior input.
- PHASE D: Johansen/VECM estimators.
- PHASE E: candidate ranking/model comparison/UI integration.

## PHASE A strict integration and input-contract stabilization

Cause
- Continued only on `feat/time-series-phase-a` from exact baseline `6fa92e3de21d8188ad33c8bc25b5e62ef7718878`.
- Segment diagnostics still used app-local ADF/KPSS thresholds and permissive short samples rather than the independent statsmodels reference contract.
- Required/optional inconclusive handling, explicit transformation mismatch, row horizon identity, and scaling edge cases needed fixed tests and source guards before posterior-boundary work.
- The approved dirty `outputs/*` files were left untouched and were not staged.

Changes
- Commit 1 pending (`fix(analysis): finalize strict integration and input contracts`): replaced legacy confirmed-status terminology with supported/inconclusive vocabulary, raised contiguous integration diagnostics to the 32-week minimum, and added statsmodels-compatible constant-only ADF/KPSS diagnostics with intermediate reference fields.
- Added OLS support to `StableLinearAlgebra` so the strict diagnostics can route numerical fitting through the approved wrapper.
- Made explicit transformation mismatches fail as `TRANSFORMATION_ASSESSMENT_CONFLICT` instead of falling through a documented fallback path.
- Restricted product horizons to 1..8, added explicit `HorizonPolicy.NOT_APPLICABLE` for no-horizon row plans, and removed zero/empty sentinel behavior.
- Replaced scaling clamping with declared failure modes for too-short, non-finite, indistinguishable, and near-constant training samples.
- Added `StrictTimeSeriesIntegrationContractTest`, updated strict context/representation/end-to-end tests, and added deterministic statsmodels reference fixtures plus `statsmodels==0.14.6` to the reference requirements.
- Updated `tools/check_time_series_numeric_sources.py`, `tools/time_series_reference/README.md`, and `docs/bayesian_time_series_lab_architecture.md` for the stricter PHASE A contracts.

Reason
- PHASE A must decide statistical support, transformation, rows, horizons, and scaling deterministically before PHASE B/C/D estimators exist.
- Required metrics should fail closed when inconclusive; optional metrics should be excluded without fallback modeling.
- No future estimator should be able to reintroduce fixed thresholds, horizon-zero sentinels, implicit transformation overrides, scaling clamps, or duplicate row/scaling authorities.

Result
- Strict integration support now matches deterministic statsmodels ADF/KPSS fixture statistics and preserves inconclusive/singular cases.
- Required and optional inconclusive behavior is fixed by contract tests.
- Row and scaling inputs have explicit strict identity and failure boundaries.
- PHASE B, C, D, and E estimator implementation remains unstarted.

Tests
- `.\gradlew.bat --version`: passed with Android Studio JBR and repo-local `.gradle-user-home`.
- Bundled Python `pip install statsmodels`: passed for reference tooling only.
- Bundled Python `tools/time_series_reference/generate_phase_a_fixtures.py`: passed; statsmodels emitted expected KPSS boundary warnings.
- Bundled Python `tools/check_time_series_numeric_sources.py`: passed.
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StrictTimeSeriesIntegrationContractTest" --tests "*StrictTimeSeriesRepresentationContractTest" --tests "*PreparedAnalysisContextContractTest" --tests "*StrictTimeSeriesEndToEndTest" --tests "*StrictTimeSeriesArchitectureTest"`: initially exposed outdated test fixtures and then passed after switching to deterministic integration fixtures.

## PHASE A posterior-boundary row-domain stabilization

Cause
- Continued on `feat/time-series-phase-a` after Commit 1 `83037b0`.
- `IdentifiedShockPosterior` still accepted shock series sized to the full canonical calendar rather than the prepared BVAR source-row domain.
- `FutureBlpInput` only checked same-root shock identity and did not verify source metric, response scale identity, BLP horizon policy, or shock-week coverage.
- The approved dirty `outputs/*` files remain untouched and unstaged.

Changes
- Commit 2 pending (`fix(analysis): bind shock posterior to prepared row identity`): added the single allowed production identity `BvarPosteriorSourceIdentity` in `FutureEstimatorBoundaries.kt`.
- Bound future BVAR posterior identity to source metric, BVAR view, BVAR row plan, scaling plan, prior fingerprint, BVAR input fingerprint, posterior fingerprint, and eligible source weeks.
- Changed `IdentifiedShockPosterior` to require draw-specific shock vectors over `BvarPosteriorSourceIdentity.eligibleSourceWeeks`, not the full calendar.
- Strengthened `FutureBlpInput.createValidated` to require BLP row/view identity, non-`NOT_APPLICABLE` horizon policy, matching shock source metric, matching response-scale fingerprints, and BLP source-week coverage by the shock posterior domain.
- Added focused posterior-boundary coverage to `StrictTimeSeriesRepresentationContractTest`.
- Updated architecture docs, README text, and static source guards for row-domain shock identity.

Reason
- PHASE C BLP must consume posterior shocks generated from the same strict root and eligible BVAR source rows.
- Full-calendar shock vectors allow fake zero/fallback shocks to line up visually while bypassing prepared row identity.
- Binding posterior shocks to the prepared row domain prevents future estimators from mixing BVAR and BLP samples silently.

Result
- Future shock posterior shape is now tied to prepared BVAR source rows and source identity.
- Future BLP input rejects wrong shock source metrics, incomplete shock-week coverage, response-scale identity drift, and invalid no-horizon policies.
- No PHASE B, C, D, or E estimator implementation was started.

Tests
- `.\gradlew.bat :app:compileDebugKotlin`: passed.
- `.\gradlew.bat :app:testDebugUnitTest --tests "*StrictTimeSeriesRepresentationContractTest" --tests "*PreparedAnalysisContextContractTest" --tests "*StrictTimeSeriesIntegrationContractTest" --tests "*StrictTimeSeriesEndToEndTest" --tests "*StrictTimeSeriesArchitectureTest"`: passed.
- Bundled Python `tools/check_time_series_numeric_sources.py`: passed.
## Phase B1 lower-limb tissue rubric research infrastructure

Cause
- The tissue foundation had no populated rubric research ledger, and its sole Achilles preflight row paired the correct PMID/title with an unrelated or unresolved DOI.

Changes
- Commit `41c6209` (`fix(fatigue): repair tissue source verification and add research log`): preserved `PREFLIGHT_32658037`, replaced the incorrect DOI with the DOI parsed from official PubMed metadata, and recorded a matched Crossref verification artifact.
- Generalized `verify_tissue_sources.ps1` to process every registry row with parsed NCBI/Crossref comparisons, bounded retries, deterministic timestamps/hashes, PMID-only/DOI-only handling, and duplicate bibliographic identity detection.
- Added typed Phase B1 research-decision and target-exercise review schemas, parsers, contracts, validators, and empty ledgers ready for evidence population.
- Kept publication integrity at `STATUS_UNKNOWN`; no blind review, final claim, human approval, production profile, scope promotion, runtime integration, version, or tag was added.

Reason
- Bibliographic identity must be repaired before draft biomechanical claims are attached, while immutable source IDs and fail-closed production gates preserve provenance.

Result
- The corrected Achilles source is identity-verified but remains explicitly non-production.
- The next commits can record exactly 31 tissue/dimension decisions and 15 canonical exercise outcomes without overloading final-claim or production-profile fields.

Tests
- Official NCBI/Crossref live verification: passed for PMID `32658037` and DOI `10.1249/MSS.0000000000002459`.
- Focused Kotlin and offline artifact validation: passed.
## Phase B1 lower-limb draft evidence batch

Cause
- The verified registry still had no lower-limb primary-study batch, explicit tissue/dimension decisions, canonical exercise review outcomes, or condition-bounded draft claims.

Changes
- Commit `ae09c39` (`data(fatigue): add lower-limb tissue rubric evidence drafts`): added 10 officially identity-verified source rows, 12 condition-bounded draft claims, 31 research decisions, and 15 target-exercise review rows for batch `TISSUE_RUBRIC_B1_LOWER_KNEE_ANKLE`.
- Added a deterministic Phase B1 draft-asset generator and focused contract tests.
- Kept only Achilles peak tensile load and patellofemoral compression open as draft-rubric candidates; force, strain, translation, contact, impulse, stability, and energy outcomes were not silently pooled.
- Recorded `KNEE_ACL × VALGUS` as `OUT_OF_SCOPE_AFTER_AUDIT` because the requested research question is not an allowed dimension in the current canonical ACL catalog.

Reason
- Condition-specific model results can support draft anchors, but incompatible metrics and protocols must remain blocked or non-comparable instead of being converted into convenient bands.

Result
- All 31 targets and all 15 canonical exercises now have explicit, machine-validated research outcomes.
- Blind review, final claims, human approval, production profiles, and scope promotion remain empty.

Tests
- Official NCBI/Crossref live verification: 10/10 `PMID_AND_DOI_VERIFIED` and `MATCHED`.
- Focused `TissuePhaseB1ResearchTest`, `TissueEvidenceValidatorTest`, and `TissueMetadataFoundationTest`: passed.

## Phase B1 lower-limb draft rubrics and blind-review handoff

Cause
- Commit 2 left the two defensible tissue/dimension questions as researched draft candidates but had not yet created typed rubric rows, a historical evidence-batch audit, or a technically blinded Phase C handoff.

Changes
- Commit 3 (this commit, `data(fatigue): add lower-limb tissue rubric anchors`) adds five draft-only rubric rows: three within-study Achilles peak-tensile-load anchors and two source-index patellofemoral compression anchors.
- Expanded the rubric model/parser with typed status, assignment method, confidence, research-decision, draft-claim, preparer, blind-review, and human-approval fields.
- Added Phase B1 rubric validation for source/claim/decision identity, tissue/dimension consistency, complete anchor conditions, duplicate identities, invalid bounds, final-column contamination, prohibited approval, and target-exercise links.
- Updated all 15 exercise review outcomes to 6 direct anchors, 7 transfer references, and 2 no-comparable-source outcomes.
- Preserved the historical foundation audit row and appended `tissue_rubric_b1_73bbb560046d` with `PRODUCTION_REVIEW_REQUIRED`, 29 warnings, 0 failed invariants, and input hash `73bbb560046d5ee8c2da1305a0305929cbf609be8815d93edaf3897c4472f851`.
- Added `export_tissue_blind_review_package.ps1`, the Phase B1 report, and the updated foundation responsibility map.

Reason
- A partial source-specific rubric is defensible; a forced complete matrix is not. Missing bands and 29 non-rubric target decisions remain explicit instead of being converted into invented thresholds.
- Phase C reviewers need source locators and conditions without the proposed bands, values, confidence, assignment method, rationale, or research-use conclusion.

Result
- Phase B1 status is `RUBRIC_DRAFT_COMPLETE_PENDING_BLIND_REVIEW`.
- Draft claims: 12; draft rubric rows: 5; decisions: 31; reviewed exercises: 15.
- Production profile rows, production-eligible profiles, blind reviews, final claims, and human approvals remain 0.
- The 14,579-row scope manifest and all existing fatigue, OFI, readiness, ProgramBuilder, Room, backup, and Bayesian/time-series behavior remain unchanged.
- App version and release tags remain unchanged.

Validation
- Live official NCBI/Crossref verification: 10/10 `PMID_AND_DOI_VERIFIED` and `MATCHED`; two fixed-time runs and the committed artifact are byte-identical at SHA-256 `d78d5e3cfbd26f5e153fda06cd3cf6555fe9af7e60ebce7747ebc0a0afd63c59`.
- Foundation/record/B1 generators in a temporary directory: 61 tissues, 14,579 scope rows, two historical audit rows, deterministic on repeated B1 generation.
- Blind package: 12 items, 13 required fields, 0 forbidden fields, deterministic SHA-256 `c9c9463a7882929494919ed3a4ce3aab52d3c7f743f95c0fcd608526957e52e0`; proposed bands, values, and original rationale are absent.
- Focused `*Tissue*` unit tests: passed, including rejection of `APPROVED`, human approval, and draft IDs in final-claim columns.
- `:app:compileDebugKotlin`: passed.
- `:app:testDebugUnitTest`: passed.
- `:app:assembleDebug`: passed.
- `git diff --check`: passed for intended files.

Phase C handoff
- Run `tools/export_tissue_blind_review_package.ps1` with an explicit temporary output path.
- Perform independent evidence assessment before creating blind-review rows, final claims, or human approval.
- Full 239-exercise profile backfill remains a later phase after Phase C approval.

## Phase C same-session lower-limb evidence re-audit

Cause
- Phase B1 had 12 condition-bounded draft claims and five draft rubric rows, but no second source-locator check, technical claim-candidate ledger, or machine-readable record of the two explicit user interpretation decisions.
- The same Codex session performed this work, so it could not honestly claim independent blind review.

Changes
- Commit `2cedc6b` (`feat(fatigue): add same-session tissue evidence reaudit`) added typed re-audit, claim-candidate, and user-adjudication schemas plus parsers, validators, deterministic IDs, contract tests, and the explicit `SAME_SESSION_EVIDENCE_REAUDIT` / `NOT_INDEPENDENT` boundary.
- Commit `4f62580` (`data(fatigue): reaudit lower-limb tissue evidence claims`) live-revalidated all 10 source identities, reopened every locator used by the 12 draft claims, and generated 12 non-production technical candidates without changing Phase B1 historical inputs.
- Commit 3 (`data(fatigue): adjudicate lower-limb tissue rubric candidates`) records exactly two user adjudications, re-audits all five current rubric rows, appends historical audit `tissue_reaudit_c_94c15f4d43e8`, and finalizes the Phase C report.
- The seated Achilles draft representation was corrected from a synthetic 0.6 BW point to the reported 0.5-0.7 BW range across bilateral and unilateral seated conditions with 15 kg on the thigh.
- The Achilles hop transfer remains `CLOSE_VARIANT` / `CLOSE_VARIANT_TRANSFER`; the PFJ bands explicitly use a 50% peak plus 50% impulse composite loading index as a compression proxy.

Result
- Completion state is `EVIDENCE_REAUDIT_COMPLETE_PENDING_BATCH_APPROVAL`.
- Claims: 12 re-audited, 12 candidates, 4 retained, 8 corrected, 0 blocked.
- Rubrics: 5 re-audited, 2 retained with limitations, 3 corrected, 0 blocked; `HIGH` remains intentionally undefined.
- User adjudications: 2 interpretation decisions, both `isBatchApproval=false` and `productionEligibilityEffect=NONE`.
- Blind reviews, formal final claims, human batch approvals, and production profile rows remain 0.
- Existing six-axis fatigue, OFI, readiness, ProgramBuilder, Room/backup, and Bayesian/time-series behavior remain unchanged.

Validation
- Live NCBI/Crossref source identity revalidation: 10/10 `PMID_AND_DOI_VERIFIED` and `MATCHED`; committed artifact remained byte-identical at SHA-256 `d78d5e3cfbd26f5e153fda06cd3cf6555fe9af7e60ebce7747ebc0a0afd63c59`.
- Focused `TissuePhaseCReauditTest`, `TissuePhaseB1ResearchTest`, and `TissueMetadataFoundationTest`: passed after Phase C adjudication/rubric generation.
- Combined Phase C input SHA-256: `94c15f4d43e843cd0238b1dd276d83e962bdf846a28a110330c5a970c0a64463`.
- Full compile, unit test, assemble, diff check, push, and GitHub Actions results are recorded in the completion report after they run.

## Phase C2A approval architecture and request package

Cause
- The formal validator supported only blind review, PFJ intervals were ambiguous at `0.333`, publication integrity was unknown, and no immutable human approval request bound the complete scientific scope.

Changes
- Commit `f13bdcd` adds explicit blind and same-session final-claim paths, expanded empty final/approval schemas, strict path validators, and focused regression tests.
- Commit `64af57a` adds decimal-safe rubric endpoint semantics, the 10-source publication-integrity artifact and live verifier, stricter future production gates, and focused boundary/integrity tests.
- Commit 3 (`data(fatigue): prepare lower-limb tissue approval package`) adds deterministic scope hashing and request/ingestion contracts, pending request `TISSUE_APPROVAL_REQUEST_C2A_9D916660488C6196`, audit `tissue_approval_c2a_cbc8f749c37d`, the complete human-readable package, documentation, and final tests.
- The request scope is 12 candidates, five rubrics, 10 sources, and two interpretation adjudications at SHA-256 `9d916660488c6196412cb956807bc2bf5adf8783957c6e646fa3eaca447b9b36`.
- Current source and publication snapshots are `03216998a8d5dd728ae538fdeb771431d0af69d710d321ed267e5b1cd82b37e8` and `bde38622731a2919141bbed967cffe7121d89cfac30ae87f8834badef006825f`.

Reason
- Approval must be a human decision over exact immutable scientific data. A same-session technical re-audit, user interpretation adjudication, automated audit, casual continuation instruction, or AI-prepared package cannot substitute for that decision.

Result
- Completion status is `APPROVAL_PACKAGE_READY`.
- The request generator is byte-for-byte reproducible and prints the exact required approval statement.
- PFJ LOW is `(-infinity, 0.333]`; MODERATE is `(0.333, 0.667]`, using `BigDecimal` comparisons.
- All 10 sources have checked integrity rows; 10 have no adverse notice found, with zero corrections, retractions, expressions of concern, or unable-to-verify rows.
- Human approvals, formal final claims, blind reviews, and production profiles remain 0.
- Existing six-axis fatigue, OFI, readiness, ProgramBuilder, Room/backup, and Bayesian/time-series behavior are unchanged.

Validation
- Focused approval-request, final-claim path, rubric boundary, publication-integrity, historical Phase C, and validator tests passed.
- Deterministic approval generator repeated with byte-identical request, audit, and report outputs.
- `:app:compileDebugKotlin` passed; full `:app:testDebugUnitTest --rerun-tasks` passed 696 tests with 0 failures/errors/skips; `:app:assembleDebug` passed. Final diff check, push, and GitHub Actions are recorded in the completion report.

Next
- Await an explicit decision containing the exact request ID, scope hash, review path, candidate count, rubric count, and same-session limitation statement.
- Then ingest only that decision, promote only approved rows, and defer Phase D1 profile backfill until the formal final-claim gate passes.

## Phase C2A-R1 approval supersession

Cause
- Human review did not approve C2A request `TISSUE_APPROVAL_REQUEST_C2A_9D916660488C6196` and identified condition-transfer, external-load, canonical-variant, and PFJ metric defects.

Changes
- Preserved the old request byte-for-byte and added append-only resolution `TISSUE_APPROVAL_RESOLUTION_C2A_R1_9D916660`.
- Added 12 explicit research directives, one per old claim candidate, without adding an approval row.
- Added explicit PFJ peak/impulse/loading-rate dimensions and a distinct patellar tendon strain dimension.
- Updated parsing, validation, ingestion rejection, tests, and the C2A-R1 research handoff.

Result
- The old request cannot be ingested when the resolution ledger is supplied.
- Human approvals, final claims, blind reviews, and production profiles remain zero.
- Revised evidence research is pending; no runtime or app-version behavior changed.

Validation
- `TissueApprovalSupersessionTest` and `TissueApprovalRequestTest`: passed.
- Full compile/test/assemble and CI: pending until the three-commit revision is complete.

## Phase C2A-R1 lower-limb evidence and rubric revision

Cause
- The superseded package merged PFJ peak and duration-sensitive metrics, overextended exact source tasks to generic app exercises, and lacked external-load evidence.

Changes
- Reworked 12 old candidates into 24 condition-bounded revised rows: six Achilles/patellar rows plus 18 PFJ peak, impulse, and loading-rate rows.
- Removed generic seated-calf LOW and both PFJ composite rubrics; retained only two narrow Achilles peak-load rubric candidates.
- Added 13 complete research-decision targets and explicit blocked statuses instead of inventing intervals or external-load multipliers.
- Generated an exact-stable-key audit of 49 canonical squat, lunge, calf, jump/hop/landing, and footwork exercises.
- Preserved the PFJ composite only as a non-production source-specific metric role.

Result
- Bodyweight evidence cannot populate weighted profiles; Bulgarian, RFESS, and split squat remain distinct; non-jumping lunge evidence cannot populate jump lunge.
- Human approvals, final claims, blind reviews, and production profiles remain zero.

Validation
- `TissueC2AR1EvidenceRevisionTest` and `TissueApprovalSupersessionTest`: passed.
- Canonical mapping audit regeneration was deterministic at SHA-256 `91C6EA3A4DBCCE3AF369F73C863906D04DAC374ABF298CF0B60EF8D1EF86D2AC`.
- Full Gradle validation and CI: pending until the revised approval package is complete.

## Phase C2A-R1 revised lower-limb approval package

Cause
- The corrected evidence, dispositions, and explicit blocks needed a new immutable scope; the superseded 12/5 request could not be reused.

Changes
- Added deterministic generator `generate_tissue_c2a_r1_approval_package.ps1`, revised request `TISSUE_APPROVAL_REQUEST_C2A_R1_74ECC66495637BDD`, scope hash `74ecc66495637bdd70720957970aac41537c4726c9060a5e781bfcfc1c96678f`, and append-only audit `tissue_research_c2a_r1_4b74d89f1410`.
- Added exact future approval wording, an explicit upper-limb B2 backlog, and package tests covering hashes, old-request immutability, empty promotion ledgers, partial status, and backlog scope.

Result
- Completion is `REVISED_APPROVAL_PACKAGE_PARTIAL`: 24 revised candidates and 2 rubrics are packaged, while 6 material research targets remain explicitly blocked.
- Human approvals, formal final claims, blind reviews, and production profiles remain zero; no version, runtime, or UI behavior changed.

Validation
- Generator second run: request byte-identical and audit idempotent.
- `TissueC2AR1ApprovalPackageTest`, `TissueC2AR1EvidenceRevisionTest`, and `TissueApprovalSupersessionTest`: passed.
- Live source verification: 10/10 identities verified; only the curated `verificationNotes` wording differed from the temporary live artifact.
- Live publication-integrity verification: 10/10 no adverse notice, 0 blockers; temporary artifact byte-matched the committed snapshot.
- `:app:compileDebugKotlin`: passed.
- `:app:testDebugUnitTest --rerun-tasks`: 713 tests, 0 failures/errors/skips.
- `:app:assembleDebug`: passed.
- Initial GitHub Actions run `29337225710` exposed two platform-only immutability-test failures: Windows checked out the historical CSV with BOM/CRLF while Linux used LF. The scientific CSV content was unchanged.
- The old-request test now hashes UTF-8 text after removing an optional BOM and normalizing CRLF to LF; any other payload change still fails.
- Corrected focused tests: passed. Full rerun, follow-up push, and replacement CI: pending.

## Phase C3 multidimensional tissue-load reconstruction

Baseline
- Started from `b307fbd69319cf5c7dded24baedd6719befba71a` on current `main`.
- Preserved the six pre-existing dirty `outputs/*` files without staging, rewriting, or using them as destinations.
- App version and all runtime fatigue, OFI, readiness, ProgramBuilder, Room, backup, time-series, and UI paths remain unchanged.

### Commit 1 - `fix(fatigue): supersede revised tissue approval package`

Cause
- The unapproved C2A-R1 package combined mechanical mode and temporal exposure too broadly for a defensible approval.

Changes and result
- Added append-only resolution `TISSUE_APPROVAL_RESOLUTION_C3_MD_R1_74ECC664` while preserving request
  `TISSUE_APPROVAL_REQUEST_C2A_R1_74ECC66495637BDD` and its normalized payload hash.
- Added ingestion rejection and immutable-request tests. Approval, final-claim, blind-review, and profile ledgers stayed empty.

### Commit 2 - `refactor(fatigue): add multidimensional tissue load ontology`

Cause
- A flat `loadDimension` could not distinguish peak, impulse, loading rate, strain, source-specific metrics, and cumulative dose.

Changes and result
- Added typed registries for 17 mechanical modes, 11 temporal metrics, 21 measurement metrics, 14 normalizations,
  42 valid tissue dimensions, and 33 legacy migrations.
- Added fail-closed parsing and validation without activating the model at runtime.

### Commit 3 - `data(fatigue): re-research multidimensional lower-limb tissue loads`

Cause
- Existing source measurements and all 24 revised candidates needed exact metric re-extraction and lower-limb gap research.

Changes and result
- Re-extracted all 10 existing sources, added 5 dual-verified primary sources, created 49 metric rows, 24 dispositions,
  30 condition-bounded candidates, 2 partial rubrics, 48 research decisions, and 49 transfer-correspondence rows.
- Added deterministic generation, compatibility checks, dose guards, and anomaly detection. Twenty-seven targets remain blocked.

### Commit 4 - `data(fatigue): prepare multidimensional tissue approval package`

Cause
- The rebuilt scientific scope needed a new immutable request rather than reuse of either superseded scope.

Changes and result
- Added deterministic generator `generate_tissue_c3_approval_package.ps1`, pending request
  `TISSUE_APPROVAL_REQUEST_C3_MD_48F86FEE6C39D28B`, scope hash
  `48f86fee6c39d28b18e8ab9fbacd748e52a606db30c9b4cbfd377be4193162b8`, and append-only audit
  `tissue_c3_md_a35cbac6c9d7`.
- Added a candidate-by-candidate human review table, metric-compatible rubric table, dimensional availability comparison,
  exact future statement, and upper-limb backlog `TISSUE_C3_MULTIDIMENSIONAL_UPPER_PRESS_PULL_R1`.
- Completion remains `MULTIDIMENSIONAL_C_APPROVAL_PACKAGE_PARTIAL`. The statement is a template, not an approval.

File and feature map
- `TissueMultidimensionalModels/Parser/Validator`: ontology ownership and invalid-combination rejection.
- `tissue_*_registry_v1.csv`, `tissue_load_dimension_registry_v2.csv`: typed vocabularies and valid combinations.
- `tissue_load_dimension_migration_v1.csv`: explicit legacy disposition.
- `TissueC3ResearchModels/Parser/Validator`: extraction, candidate, rubric, decision, transfer, dose, and anomaly contracts.
- `tissue_source_metric_extraction_v1.csv`: source-observed metric rows with exact conditions.
- `tissue_evidence_claim_candidates_multidimensional_v1.csv`: non-production multidimensional candidates.
- `tissue_load_rubric_v2.csv`: two narrow, compatible, partial Achilles peak anchors.
- `tissue_research_decision_c3_v1.csv`: researched, incomparable, and blocked lower-limb targets.
- `tissue_review_batch_approval_request_c3_v1.csv`: exact pending scope and future decision template.
- `TissueC3ApprovalPackageTest`: scope determinism, immutability, partial audit, presentation, and empty-ledger gates.
- `tissue_load_phase_c3_upper_backlog.md`: separate upper-limb batch boundary.

Validation
- Generator idempotence: passed with byte-identical request, audit, backlog, approval document, and upper-limb document.
- Focused C2A-R1/C3 approval tests and the complete `*Tissue*` test set: passed.
- Compile, full unit rerun, assemble, diff check, push, and CI are recorded in the final completion report after execution.

## Phase C3.1 tissue ontology correction

Baseline
- Started from `883acc20934df290f9cba60adb397033b043a0c8` on current `main` and preserved the six existing dirty `outputs/*` files.
- No runtime, UI, database, backup, fatigue, OFI, readiness, ProgramBuilder, time-series, version, or tag path changed.

### Commit 1 - `fix(fatigue): supersede c3 tissue approval request` (`f40be6c`)
- Preserved the old C3 request and scope hash, appended `TISSUE_APPROVAL_RESOLUTION_C3_1_48F86FEE`, blocked ingestion, and kept all promotion ledgers empty.

### Commit 2 - `refactor(fatigue): separate tissue mechanics from event context` (`aa797c9`)
- Added 14 physical modes, typed context/phase/position/demand/response registries, ligament tension support, 39 corrected dimensions, and complete 42-dimension migration accounting.

### Commit 3 - `data(fatigue): correct tissue evidence load semantics` (`36b7fb7`)
- Reclassified ACL strain to tension without inventing direction, corrected weighted heel-rise added/total load, added explicit evidence relations, and accounted for all 188 affected historical identities.

### Commit 4 - `data(fatigue): prepare corrected c3 tissue approval package` (pending)
- Added two exact-condition anchors, zero interval/ordering rubrics, a deterministic replacement request and audit row, exact future statement, full human-readable review tables, and scope/immutability/no-interpolation tests.
- Completion remains `C3_1_ONTOLOGY_CORRECTION_PACKAGE_PARTIAL` because 27 research targets remain blocked. Human approvals, final claims, blind reviews, and production profiles remain zero.
- Replacement request: `TISSUE_APPROVAL_REQUEST_C3_1_A00141AC34448C59`; scope hash: `a00141ac34448c5904db5aff2a514c599b8d47582e0d5bbac6bb752a85bb3b06`.

File and feature map
- `TissueC31Models/Parser/Validator`: corrected ontology, evidence, guidance parsing, and fail-closed condition-anchor matching.
- `tissue_*_c3_1_v1.csv` plus typed context registries: non-production corrected scientific snapshots and complete dispositions.
- `generate_tissue_c3_1_*`: deterministic ontology, research, guidance, request, audit, and approval-document generation.
- `TissueC31*Test`: supersession, ontology, source correction, external-load, proxy, anchor, hash, and production-boundary regression gates.

Validation
- C3.1/C3 focused approval, ontology, research, supersession, determinism, and historical-scope tests: passed.
- Generator idempotence: passed for guidance, request, audit, and approval document with byte-identical second output.
- Live source identity: 15/15 verified. Live publication integrity: 15/15 no adverse notice, 0 blockers.
- `:app:compileDebugKotlin`: passed. `:app:testDebugUnitTest --rerun-tasks`: 748 tests, 0 failures/errors/skips. `:app:assembleDebug`: passed.
- Push and CI: pending final execution.

## Phase C4A M/T/C metadata foundation and research catalog

Baseline
- Started from `3bf12db97af0ce414552b1aa475d5d3081fd9e8b` on current `main`.
- Preserved the six pre-existing dirty `outputs/*` files without restoring, staging, or using them as generated destinations.
- No app version, release tag, runtime session calculation, historical session, database, backup, or UI behavior changed.

### Commit 1 - `fix(fatigue): supersede invalid c3.1 tissue approval package` (`17f5333`)
- Preserved request `TISSUE_APPROVAL_REQUEST_C3_1_A00141AC34448C59` and scope hash, appended resolution `TISSUE_APPROVAL_RESOLUTION_C4A_A00141AC`, and prevented future approval ingestion.

### Commit 2 - `refactor(fatigue): add mtc tissue metadata foundation` (`4e9a3ca`)
- Added nine functional complexes, 46 components, 48 base M/T/C metric rules, and three separate dynamic-stabilization profiles without modifying historical C3/C3.1 enums or registries.

### Commit 3 - `feat(fatigue): add axis rubrics and versioned coefficient sets` (`e0d582a`)
- Added 48 scales, 96 operational-only fallback rubrics, 48 axis-specific provenance rows, a six-level fallback ladder, and non-production coefficient set `TISSUE_MTC_C4A_0_1_0`.

### Commit 4 - `feat(fatigue): bridge tissue metadata to exercise catalog` (`3a1402a`)
- Audited 239 canonical exercises and 64 movement families; mapped 87 lower-limb exercises to 378 complex relationships with 1,134 non-null M/T/C traces under superseding draft coefficient set `TISSUE_MTC_C4A_0_1_1`.

### Commit 5 - `data(fatigue): add lower-limb mtc research seed catalog`
- Added 130 structured research leads; NCBI verified 97 bibliography rows, and 3 linked seeds already have metric extraction. Thirty discovery/KCI leads remain unverified.
- Added 49 explicit source conditions, 49 versioned corrected extractions, 30 exact-condition parity candidates, and 27 complex-axis research-gap rows.
- Added immutable non-production research manifest `TISSUE_MTC_C4A_0_1_2`, superseding `0.1.1` with the corrected source hash while leaving existing operational traces on `0.1.1`.
- Corrected hop-load contamination, average-versus-peak semantics, PCL modeled-force semantics, tibiofemoral resultant semantics, and empty-load rendering without mutating C3.1 history.
- Added a research planning package only. Human approvals, formal final claims, blind reviews, and production profiles remain zero.

Validation
- `TissueC4AResearchCatalogTest`: passed after correcting the fixture's Korean-source count from 11 to the actual 12; no production defect was found.
- Focused C4A and historical tissue tests, full compile/test/assemble, push, and CI are recorded after final execution.

## Phase C4B-1 continuous axis scoring and first M/T/C research batch

Baseline
- Started from `a714bb936405fd022c050b24511b8684653a34c7` on current `main` and preserved the six pre-existing dirty `outputs/*` files.
- No app version, tag, runtime fatigue calculation, historical session, database, backup, ProgramBuilder, time-series, or UI path changed.
- Completion is `C4B1_CONTINUOUS_AXIS_SCORING_AND_FIRST_RESEARCH_BATCH_PARTIAL`.

### Commit 1 - `fix(fatigue): normalize c4a research catalog semantics` (`5d16f4a`)
- Added an immutable 43-row C4B1 correction overlay instead of rewriting the C4A seed catalog.
- Rejected contradictory extracted statuses, typed model-validation-pending evidence, corrected three metric-extracted evidence relations, and retained research-ineligible fail-closed behavior.

### Commit 2 - `refactor(fatigue): add continuous axis scoring contracts` (`f349c27`)
- Added generic M/T/C/D/R/P continuous-score, evidence-key, provenance, confidence, and axis-specific similarity contracts.
- Added six distinct versioned similarity weight sets with minimum similarity `0.60`, dominant threshold `0.85`, and margin `0.15`.

### Commit 3 - `feat(fatigue): add metric rubrics and aggregation policy` (`dbcb1ec`)
- Added transparent piecewise scoring, explicit unclamped/clamped status, exact/dominant/aggregate selection, dependency weighting, and heterogeneity gates.
- Confidence remains separate from magnitude; UNKNOWN stays null; cross-axis and vector-wide averaging remain impossible.

### Commit 4 - `data(fatigue): extract first mtc research batch` (`f8545a5`)
- Reviewed four full-text primary sources and recorded 25 conditions, 89 raw observations, 69 calibrated scores, 56 decisions, and 33 exclusions.
- Added nine metric-specific rubrics and 36 anchors for Achilles, patellar-tendon, and PFJ M/T evidence.
- Preserved scalar C as ordering-only; deferred talocrural, TFJ, and quadriceps-tendon axes; retained PMID 31193251 lunge measurements as raw-only where no defensible four-anchor rubric exists.

### Commit 5 - `feat(fatigue): publish draft c4b1 coefficient set` (this commit)
- Added draft set `TISSUE_MTC_C4B1_0_2_0` with 14 canonical condition-bounded axes: 10 exact and 4 narrow lunge variants.
- Added a machine-readable C4A diff and semantic source/rubric/scoring hashes. All 1,134 C4A operational traces remain unchanged and all C4B1 publication rows are runtime-ineligible.
- Added coefficient publication, semantic-hash, C4A immutability, fallback, exact/variant, and no-false-zero tests.
- Added `docs/tissue_load_phase_c4b1_continuous_axis_scoring.md` with research boundaries, counts, source links, coefficient identity, file map, and deferred work.

Validation
- Focused C4A/C4B1 catalog, contract, scoring, research-batch, and coefficient-set tests: passed.
- `:app:compileDebugKotlin`: passed.
- Full `:app:testDebugUnitTest --rerun-tasks`: 791 tests, 0 failures/errors/skips.
- `:app:assembleDebug`: passed; debug APK created.
- Diff check: passed. Push and CI: pending final execution.

Remaining work
- Achilles T and scalar C remain unresolved.
- Talocrural, TFJ, and quadriceps-tendon M/T/C remain deferred.
- Loaded exercise variants and additional independent cohorts require exact-condition research before any broader transfer.
- Human approvals, formal final claims, blind reviews, and production profiles remain zero; runtime activation and historical recalculation remain false.

## RCV-ALL-0.6 Phase 1 unsided tissue-state identity

Baseline and package audit
- Started from latest `origin/main` at `586e43140ec13863410bfbb5d6f7c6de6a51cba6`; it contains package baseline `d3be2a9af81bc42b8733fd953cc2cdc770be186b`.
- Preserved the six pre-existing dirty `outputs/*` files without restoring, staging, or using them as generated destinations.
- Verified the manifest-listed Markdown files and the attached authority workbook by byte count and SHA-256.
- Authority workbook `전체239개_연결조직_MSCP_D_권위본_REL-MSCP-D-INTEGRATED-0.3_UNSIDED.xlsx`: SHA-256 `efa3f0c47c4f5bf0ae634ed7e8656162ac6552b7a86659da28096cc257c50144`; 239 exercises, 3,507 authoritative score rows, 77 load units, and one unresolved generic exercise.
- Required workbook `전체239개_MSCP-DI_회복프로토콜_RCV-ALL-0.6_UNSIDED.xlsx` is absent. The available RCV-ALL-0.5 workbook is explicitly superseded and was not used.

Implemented Phase 1
- Removed execution side from `TissueLoadKey`; tissue-state equality, aggregation, ordering, and snapshots now use only tissue class, tissue/load-unit ID, and load dimension.
- Removed `SIDE_UNRESOLVED` as a calculation blocker and removed side-resolution fields/gaps from derived exposure and snapshot models.
- Retained `performedSide` and side-allocation resolution only as optional execution dose/context diagnostics. Missing, left, and right execution context all accumulate into the same unsided state without a 50:50 split.
- Marked `lateralityCoverageStatus` as `NOT_APPLICABLE` in the committed audit manifest and deterministic generators while preserving the existing audit schema.
- Updated foundation documentation and regression tests for the corrected unsided invariant.

Scope held back
- No reviewed exercise-load rows were imported, rescored, or activated.
- No DI profile, recovery curve, routing, exact timestamp, immutable event ledger, aggregation/ranking service, Analysis UI, OFI summary, readiness, ProgramBuilder, database, backup, app version, or release tag changed.
- Phase 2 and later remain blocked until the exact manifest-listed RCV-ALL-0.6 recovery workbook is supplied.

Validation
- Pre-change `:app:testDebugUnitTest --tests "*Tissue*"`: passed.
- Focused `TissueExposureShadowPipelineTest`, `TissueRecordContractsTest`, and `TissueMetadataFoundationTest`: passed after the unsided refactor.
- Post-change `:app:testDebugUnitTest --tests "*Tissue*"`: passed.
- `:app:testDebugUnitTest`: 791 tests, 0 failures, 0 errors, 0 skipped.
- `:app:assembleDebug`: passed; debug APK generated.
- PowerShell parser validation for the three modified tissue generators: passed.

## v0.4.2.7 - RCV-ALL-0.6 Phases 2 through 5

Baseline and scope
- Continued from verified Phase 1 commit
  `b23c6ed3dd36dc7d6e4fd0de3075a2c517c130de`; `origin/main` remained its
  ancestor throughout implementation.
- Reused the existing RCV-ALL-0.6 handoff rather than creating a new audit.
- Preserved all six pre-existing dirty `outputs/*` files untouched and
  uncommitted.
- Used only the two authoritative unsided workbooks:
  `efa3f0c47c4f5bf0ae634ed7e8656162ac6552b7a86659da28096cc257c50144`
  and
  `beb599e6a53fec92f999d1174bbb35ed31092aff56ad90ee0149e61dd4c615c9`.

Phase 2 - `6356224 feat(tissue): import reviewed rcv all assets`
- Added deterministic OpenXML generation of 16 production CSV assets.
- Imported and validated 239 exercise mappings, 3,507 authority rows,
  50 protocol classes, 13 DI profiles, 21 curves/114 knots, 7 routing rows,
  15 joints, and 77 unsided load units.
- Preserved exactly one unresolved generic mapping.

Phase 3 - `1f409b6 feat(tissue): add immutable recovery event engine`
- Added nullable `WorkoutEntry.performedAt`, Room schema 19, and migration
  18 to 19. First confirmation sets exact time; legacy rows remain null.
- Added deterministic derived events, independent clocks, conservative
  date-only ranges, and bounded shape-preserving PCHIP.
- Calendar copies clear `performedAt` and never invent an observation time.

Phase 4 - `98a7126 feat(tissue): aggregate and rank connective tissue state`
- Added unsided load-unit/dimension residual sums, deterministic ranking,
  exact 1.5 contributor selection, joint max/worst summaries, duplicate event
  collapse, 56-day calibration, and symptom override.
- Confirmed all 15 joints and 77 load units remain visible and unsided.

Phase 5 - `3fb7a09 feat(tissue): add connective tissue analysis surface`
- Added read-only Room assembly, ViewModel state, the fourth Analysis
  destination, all-joint drill-down, contributors, recovery range/history,
  evidence/timestamp/calibration/symptom diagnostics.
- Added a separate worst-status/top-three summary and deep link to the OFI
  card. No connective-tissue value enters legacy OFI arithmetic.

Behavior boundaries
- Legacy OFI calculations, five axes, canonical messages, projected fatigue,
  readiness, ProgramBuilder, record mutation, and analysis engines are
  unchanged.
- Tissue identity, recovery clocks, state, ranking, and UI are unsided.
- Values describe modeled recovery/load state, not injury probability or
  diagnosis.

Validation
- Focused tissue asset/import, DI, event ledger, PCHIP, aggregation, ranking,
  UI mapping, and unsided tests: passed.
- Legacy OFI wording regression tests: passed.
- `:app:compileDebugKotlin`: passed.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:testDebugUnitTest`: passed.
- `:app:assembleDebug`: passed; debug APK generated.
- Release target: `v0.4.2.7` / `402007`.
- Release commit, main push, and tag push: pending.

Remaining risks
- Legacy records remain date-only and use conservative residual ranges.
- The current symptom input is global rather than per tissue.
- Personal normalized status remains calibrating until 56 observation days.

## v0.4.2.8 - Connective-tissue UI separation and educational metadata

Baseline and scope
- Started from verified `origin/main` commit
  `9b2bb2bc257b44108f24a1208e6eb04b58a4684c` (`v0.4.2.7`).
- Preserved all six pre-existing user-owned `outputs/*` modifications without
  editing, staging, or committing them.
- Kept the RCV-ALL-0.6 numeric engine, OFI calculation, readiness,
  ProgramBuilder, record, backup, and import/export behavior out of scope.

### Commit 1 - `d6bf57e feat(tissue): add educational metadata catalog`
- Added deterministic educational metadata for exactly 15 joint complexes and
  77 unsided load units.
- Added typed parser/model support and fail-closed coverage validation for
  missing, blank, duplicate, unknown, or side-specific entries.
- Educational asset SHA-256:
  `8089265e3e436179f4bace5dbf7edd0e1ac4ace339e975fa7d3e41b5786d460e`.
- Deterministic regeneration and focused asset-import tests passed.

### Commit 2 - `2a71d71 fix(tissue): separate connective tissue from ofi card`
- Removed connective-tissue rows from the existing OFI state card.
- Added a separate connective-tissue summary/navigation card after the OFI
  cards, including the existing calibration state when data is insufficient.
- Preserved the five-axis OFI calculation, classifier, canonical Korean copy,
  axis distribution, and OFI contribution card.
- Focused OFI, Home summary, and tissue aggregation tests passed.

### Commit 3 - `55cf3cc feat(tissue): add ranked top three and info dialogs`
- Reused the immutable ranked result to show three complexes initially and all
  ranked complexes after expansion.
- Added saveable expansion and child-row state without duplicate sorting or
  recalculation in Compose.
- Added accessible information actions for every joint complex and child load
  unit. Dialog content comes from the generated metadata asset rather than
  composable hardcoding.
- Focused top-three, expansion, lookup, accessibility-description, and tissue
  aggregation tests passed.

### Release - `chore(release): bump version to v0.4.2.8`
- Updated `versionName` to `v0.4.2.8` and `versionCode` to `402008`.
- Added `docs/v0.4.2.8_release_notes.md`.
- Full `:app:testDebugUnitTest`: 816 tests, 0 failures, 0 errors, 0 skipped.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Main push, annotated tag, and GitHub Actions verification follow this release
  commit and are reported in the final task completion report.

Behavior boundaries
- Connective tissue is a separate analysis domain and is not an OFI axis.
- OFI still uses exactly five axes and unchanged calculations, thresholds,
  canonical labels, messages, and counts.
- RCV event derivation, PCHIP recovery, calibration, unsided aggregation, and
  ranking are unchanged.

Remaining limitations
- Educational descriptions are general, non-diagnostic information and do not
  define injury risk, safe limits, healing time, or treatment.
- Legacy date-only recovery ranges and the global symptom input retain their
  existing v0.4.2.7 limitations.

## v0.4.2.9 - Unified daily condition and LOCAL_MUSCLE presentation

Baseline and safety
- Started from `1090eb6a0d4beb144e7a3cefd369138c06b25fe9`, where local
  `main`, `origin/main`, and `v0.4.2.8` matched.
- Confirmed `origin/main` was an ancestor and there were no unfinished source
  changes from the preceding release.
- Left all six user-owned `outputs/*` modifications untouched and unstaged.

### Commit 1 - `c0da539 feat(condition): unify canonical daily condition data`
- Cause: Home wrote `DailyCheckIn`, while Record wrote `DailyMetric`, so the
  same local date could diverge.
- Made `DailyCheckIn` the canonical full daily-condition record and added
  nullable `bodyWeightKg: Double?`.
- Added Room schema 20 and migration 19 to 20. Later reliable `updatedAt`
  wins sleep conflicts; ties preserve the existing check-in and missing values
  are filled from the metric row. Historical weight is never fabricated.
- Kept `DailyMetric` as an atomic compatibility projection for established
  analysis and body-weight effective-load consumers.
- Routed restore and daily-timeseries writes through `DailyStatusService`.
- Backup round trips preserve decimal weight and older backups remain valid.
- Focused persistence/import/backup tests, Kotlin compile, and Android-test
  compile passed.

### Commit 2 - `a0810fe feat(condition): share daily condition editor across home and record`
- Reused one `DailyConditionEditorDialog` for both entry points.
- Home edits today; Record edits its selected `LocalDate`.
- Added `몸무게` with `kg`, comma/point decimal parsing, inline validation,
  accessible semantics, clearing, and `rememberSaveable` form state.
- Removed the Record-only `saveDailyMetric` ViewModel/repository API.
- Both screens observe the same canonical flow, so same-date changes propagate
  without restart and historical edits do not touch today.
- Shared-editor contract and focused storage tests passed.

### Commit 3 - `e2293cd fix(fatigue): show fatigued muscles for local axis`
- Reused readiness `highBodyParts` as the existing current muscle-fatigue
  authority; no UI-side fatigue algorithm was added.
- LOCAL_MUSCLE now shows `피로한 근육` and up to three canonical Korean muscle
  names ordered by score and stable key.
- Exact empty text: `두드러지게 피로한 근육이 없습니다.`
- Card title: `주의할 피로 축과 주요 내용`.
- Other OFI axes still show existing contributing exercises.
- OFI score/status, five-axis classifier, thresholds, canonical Korean
  messages, readiness, and recovery remain unchanged.

### Release - `chore(release): bump version to v0.4.2.9`
- Target: `versionName v0.4.2.9`, `versionCode 402009`.
- Full unit suite: 829 tests, 0 failures, 0 errors, 0 skipped.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Final release SHA is the commit referenced by `origin/main` and annotated
  tag `v0.4.2.9`; push/tag/CI status is reported in the completion report.

Behavior boundaries
- No new use of daily body weight was added to OFI, readiness, exercise volume,
  ProgramBuilder, calories, connective tissue, or recovery.
- Connective-tissue v0.4.2.8 calculation and UI contracts are unchanged.
- LOCAL_MUSCLE contribution data remains available to existing consumers even
  though its primary UI now shows muscles.

## v0.4.2.10 - Limited COD/deceleration context modifier C

Baseline and safety
- Started from `d5cebbaa6db2e1692c43f9ec7859f3571681ef0c`; local `main`,
  `origin/main`, and `v0.4.2.9` matched.
- Confirmed `origin/main` was an ancestor of HEAD and no unfinished source
  changes existed.
- Preserved all six user-owned `outputs/*` modifications without editing,
  staging, or committing them.

### Commit 1 - `6902ba5 feat(tissue): add bounded COD context authority`
- Added exact 22-exercise tiers: 9 at `1.09`, 6 at `1.06`, and 7 at `1.04`.
- Added a complete 77-row unsided load-unit eligibility authority with 35
  reviewed hip/knee/ankle/foot units eligible and 42 explicit neutral rows.
- Added 770 deterministic exercise/load-unit rules, a pure stable-key resolver,
  and strict count/factor/foreign-key/duplicate/provenance validation.
- The broad modifier schema remains empty and no display-name runtime matching
  was introduced.

### Commit 2 - `495546c fix(tissue): apply bounded COD context once per event`
- Changed event exposure from `(M / 10) x D x I` to
  `(M / 10) x D x I x C_resolved`.
- Resolves C once after the final exercise/load-unit event key is known.
- Exposes rule ID, resolution status, policy version, and neutral reason on
  each derived event.
- `mappingRoleWeight` remains `1.0`; S and P remain non-multiplicative.
- Exact fixture checks passed: `0.5232` at `1.09`, `0.5088` at `1.06`,
  `0.4992` at `1.04`, and `0.48` at `1.00`.
- Duplicate component-row coverage proved that C is multiplied only once.

### Commit 3 - `85e1252 docs(tissue): define bounded COD runtime contract`
- Updated the foundation contract with the 22-exercise whitelist, `1.09`
  approved maximum, `1.10` unused guardrail, tissue-specific scope, neutral
  mapping role, and product-policy evidence language.
- Documented that events and personal 56-day distributions are generated on
  read, so no Room migration or stale persisted tissue cache exists.

### Release - `chore(release): bump version to v0.4.2.10`
- Target: `versionName v0.4.2.10`, `versionCode 402010`.
- Added `docs/v0.4.2.10_release_notes.md`.
- Full `:app:testDebugUnitTest`: 841 tests, 0 failures, 0 errors, 0 skipped.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Push, annotated tag, and CI results are recorded in the final completion
  report after release verification.

Behavior boundaries
- No authority M/S/P value, dose normalization, effort selection, curve,
  recovery routing, calibration algorithm, OFI, readiness, ProgramBuilder,
  bodyweight volume, daily-condition, LOCAL_MUSCLE, UI, or backup behavior was
  changed.
- Upper-body, spinal, and pelvic load units always resolve C to `1.00`.
- Exact factors are bounded product policy, not literature effect sizes or
  injury predictions.

## Canonical Protocol Library - documentation governance

Baseline and safety
- Started from local and remote `main` SHA
  `06b65f6cdb243780e97a7464f659219b50010c7c` (`v0.4.2.10`).
- `origin/main` was an ancestor of HEAD and local main had no unfinished
  source changes.
- Application identity remains `versionName v0.4.2.10`,
  `versionCode 402010`; this documentation-only task does not create an app
  version bump or release tag.
- Preserved all six user-owned `outputs/*` modifications untouched, unstaged,
  and uncommitted.

Canonical library
- Added 6 protocol families and 28 registered canonical protocols.
- Added 28 canonical family documents, each with the required metadata table
  and 20 governed sections.
- Added one JSON registry, human indexes, a protocol template, evidence and
  implementation vocabularies, contribution guidance, change policy, and
  limitations/safety guidance.
- Added a 249-row legacy inventory covering 99 existing Markdown documents,
  149 existing metadata/seed assets, and one root ProgramBuilder specification.
- Historical handoffs, release notes, worklogs, research, evidence tables,
  authority assets, audits, and superseded designs remain in place and are not
  treated as current canonical authority.

Runtime audit results
- OFI documents record the active five-axis formula, classifier thresholds,
  exact Korean presentation messages, axis warning priority, decay behavior,
  and current LOCAL_MUSCLE detail.
- Connective-tissue documents record the active MSCP-DI exposure formula,
  exact current authority counts, independent event recovery, PCHIP curves,
  personal calibration, ranking, symptom overrides, and bounded COD modifier C.
- Badminton and strength documents record the current deterministic dose,
  transfer, bodyweight, duration-hold, taxonomy, and catalogue behavior.
- ProgramBuilder documents explicitly record that the public runtime is
  `ProgramGenerationService -> ProgramSkeletonGenerator -> ProgramAutoBuilder`.
  `PROGRAM-BUILDER-SCORING` and `PROGRAM-BUILDER-CONSTRAINTS` are
  `PARTIALLY_IMPLEMENTED`; `PROGRAM-BUILDER-EVALUATION` is
  `SPECIFICATION_ONLY` because the public result has `evaluation = null`.
- Six implemented protocols use `UNKNOWN_PENDING_AUDIT` for their exact first
  app version rather than fabricating a Git-history date.

Validation and governance
- Added `scripts/validate_protocol_docs.py` using only the Python standard
  library. It checks registry JSON, IDs, statuses, semantic versions,
  documents, headings, metadata, anchors, assets, links, gaps, placeholders,
  unregistered canonical files, and contradictory implementation claims.
- Added protocol issue and pull-request templates.
- Added protocol validation and `git diff --check` before Android setup in the
  existing Android Debug Build workflow; Gradle behavior is unchanged.

Commits
- `64aa404 docs(protocols): establish canonical registry and governance`
- `0376021 docs(protocols): document OFI fatigue contracts`
- `3bc96ee docs(protocols): document connective tissue contracts`
- `ed451d5 docs(protocols): document training and builder contracts`
- `chore(docs): validate and index protocol library` (pending at log write)

Verification
- Bundled Python `scripts/validate_protocol_docs.py`: passed,
  6 families and 28 protocols.
- Documentation-scope `git diff --check`: passed.
- Workflow structure inspected; no extra dependency or Gradle coupling added.
- Android build intentionally not run because no Kotlin, resource, authority
  data, database, UI, calculation, metadata value, or runtime file changed.

Known unresolved documentation gaps
- Exact first app versions for BADMINTON taxonomy/volume/transfer and
  STRENGTH volume/bodyweight/duration-hold require Git-history audit.
- Advanced ProgramBuilder scoring, constraints, evaluation, and optimization
  classes remain disconnected from the public generator path.
- Some connective-tissue recovery classes and metadata rows use class-level or
  low-confidence proxies; the per-asset provenance remains authoritative.

## v0.4.2.11 - In-app first-user explanation flow

Baseline and safety
- Started from local and remote `main` SHA
  `497e5a00f2bc7116fcb4664894ecd0d8182e6311`, containing annotated release
  `v0.4.2.10`.
- Confirmed `origin/main` was an ancestor of HEAD and no unfinished source
  work preceded this task.
- Preserved all six user-owned `outputs/*` modifications untouched, unstaged,
  and uncommitted.

### Commit 1 - `22cdb60 feat(info): add in-app product explanation screens`
- Added the `app_explanation`, `analysis_guide`, and
  `calculation_principles` screen content using the existing Compose
  architecture.
- Added all approved Korean titles and paragraphs as Android string resources.
- Added one named public protocol URL and a system-browser launcher that
  handles unavailable browser activities without crashing.
- No analytical or persistence behavior changed.

### Commit 2 - `fa0b72a feat(home): add clean explanation entry and navigation`
- Added exactly one compact transparent row directly below
  `프로그램으로 시작하기`.
- Kept the row outside the initial-profile card with no subtitle, explanatory
  paragraph, banner, badge, modal, or duplicated Home entry.
- Added parent-aware explanation navigation and system-back behavior without
  adding a second navigation framework.

### Commit 3 - `abd9404 test(info): cover explanation flow and responsive layout`
- Added exact resource-copy, route, public-URL, source-boundary, and
  missing-browser tests.
- Added Robolectric Compose checks for the Home row, all three screens,
  navigation callbacks, 360dp one-line titles, 320dp reachability, font scale
  1.3, and light/dark themes.
- Reused the existing Robolectric stack instead of introducing a screenshot
  framework solely for these screens.
- Focused AppExplanation suite: 12 tests passed.

### Release - `chore(release): bump version to v0.4.2.11`
- Target: `versionName v0.4.2.11`, `versionCode 402011`.
- Added `docs/v0.4.2.11_release_notes.md` and linked the in-app explanation
  entry from the public protocol library README.
- Full `:app:testDebugUnitTest`: 853 tests, 0 failures, 0 errors, 0 skipped.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed; debug APK generated.
- Final commit, push, tag, and CI status are recorded after remote
  verification.

Behavior boundaries
- OFI, five fatigue axes, connective-tissue exposure/recovery, C modifiers,
  calibration, exercise metadata, badminton and strength volume,
  ProgramBuilder, daily-condition persistence, backup, database schema, and
  exercise catalogue behavior are unchanged.
- The Home screen gained one compact row only; detailed explanation remains on
  separate scrollable screens.

## Connective-tissue relative-load baseline Phase 1

Baseline and safety
- Started from completed local `main` SHA
  `8130e5e27bdf0674f9f2483b8a660363968925de`; it matched `origin/main`, and
  `origin/main` was confirmed as an ancestor.
- Application identity remains `versionName v0.4.2.11`,
  `versionCode 402011`. This is not a runtime feature release and creates no
  release tag.
- Preserved all six user-owned `outputs/*` modifications untouched, unstaged,
  and uncommitted.

Discovery and design lock
- Production calculation authority is
  `TissueRcvEventLedgerBuilder`/`tissueRcvInitialExposure` for M/D/I/C
  exposure and `TissueResidualCalculator` with
  `TissueRecoveryCurveRepository` for PCHIP recovery and residual load.
- The production asset identity is
  `RCV-ALL-0.6 | RCV-EXPOSURE-1.1`.
- Current authority contains 77 unsided load-unit stable keys, 239 exercises,
  3,507 exercise/load-unit rows, 21 recovery curves, 114 knots, and 7
  recovery routes.
- Runtime current-state evaluation uses exact event timestamps when available
  and the device local timezone. The generator preserves timestamp-compatible
  output as 24 local-hour buckets and uses `Asia/Seoul` only as its fixed
  deterministic simulation reference.
- Double-counting boundaries were locked before implementation: current
  session RPE/bodyweight remain production `CurrentLoad` inputs; habitual
  profile intensity affects only AdjustedPrior; future history affects only
  PersonalBaseline and `w_perUnit`; experience never changes exposure or
  recovery.

### Commit 1 - `df081c3 feat(tissue): generate deterministic prior baselines`
- Added a Kotlin/JVM offline generator under
  `tools/connective-tissue-prior/` and Gradle generate/validate commands.
- The generator directly reuses production event-ledger and recovery classes;
  no second exposure, recovery, interpolation, or residual implementation was
  added.
- Added 8 explicit weighted scenarios covering 2/3/4-day patterns, 112-day
  simulation, 56-day burn-in, and local hours 0..23.
- Added 13 explicit prior profiles and complete exact-one assignment for all
  77 stable keys. Missing mappings, duplicate authority, display-name fallback,
  and sided duplication fail generation.
- Generated 312 profile/hour buckets and 936 ordered quantiles. Canonical and
  app-ready registry SHA-256 is
  `52afc97806cf5135fcc12e2e550b6d136bbdd05094e4912904f1c8a3c8ff7baf`.
- Recovery-engine fingerprint is
  `8ab9bc79ce452c6f80870cfb30973291bc85749e0d0538dacf4c6ccf9fbbbf6a`;
  deterministic output checksum is
  `5303516c1b972ce3bdf08eaffcd7c5fe6448bfa64c50abae9790d8d81af0c58e`.
- Added coverage, quantile, simulation, deterministic drift, non-consumption,
  and production parity tests.

### Commit 2 - `22e5177 feat(tissue): add bounded prior profile adjustment`
- Added the pure `TissuePriorAdjustment` evaluator with no repository, Android,
  UI, CurrentLoad, event-ledger, or recovery side effects.
- Uses one multiplier for Q30/Q80/Q95 and leaves `meaningfulFloor` unchanged.
- Missing input is neutral with provenance; invalid non-finite, negative
  bodyweight, and negative experience are rejected.
- Body-mass fitting over 50/65/75/90/105 kg found the current production
  normalization numerically neutral for all 13 profiles, so beta remains zero
  rather than forcing a false effect. Median/p95/max fit error is zero.
- Habitual intensity is simulation-fitted at LIGHT 0.96, NORMAL 1.00, HARD
  1.04; profile maximum fit error is at most 4%.
- Strength and racket experience use the exact five-band score and
  profile-specific 0..1 relevance with `POLICY_BOUNDED` domain effects of
  about +/-4%. Combined experience is limited to 0.94..1.06.
- Normal multiplier range is 0.85..1.15 and absolute hard boundary is
  0.80..1.20. Exhaustive supported profile/input-grid tests are finite,
  ordered, bounded, and deterministic.

### Commit 3 - protocol governance and Phase 1 boundary documentation
- Commit: `ec5afb9 docs(tissue): govern prior baseline phase one`.
- Expanded the existing `CT-PERSONAL-CALIBRATION` canonical document instead
  of creating a 29th canonical protocol document.
- Registered all nine Phase 1 and future downstream components with authority,
  inputs, outputs, provenance, policy status, schema/generator versions,
  checksum, limitations, dependency, and lifecycle.
- Updated `CT-MSCP-DI-EXPOSURE`, the protocol index, implementation status,
  safety limitations, machine registry, and documentation tests.
- Phase 1 lifecycle is explicitly
  `DESIGNED / GENERATED / VALIDATED / NOT_YET_RUNTIME_ACTIVE`.

### Commit 4 - generated artifact file-checksum correction
- Commit: `577e2db fix(tissue): checksum generated registry file bytes`.
- Final verification found that the manifest hashed canonical JSON content
  before the writer appended its standard newline. Numerical content and
  deterministic output were unchanged, but the reported artifact SHA did not
  equal the committed file bytes.
- The generator now hashes the exact bytes it writes. Manifest, report,
  canonical documentation and machine registry use actual file SHA-256
  `52afc97806cf5135fcc12e2e550b6d136bbdd05094e4912904f1c8a3c8ff7baf`.
- Added a regression test comparing manifest checksums with both committed
  canonical and app-ready file bytes.

### Commit 6 - cross-platform fingerprint normalization
- Commit: pending at worklog write.
- The first GitHub Actions run exposed a Windows/Linux drift false positive:
  production text inputs were fingerprinted as raw CRLF/LF bytes.
- Fingerprint inputs are now normalized to UTF-8 LF before hashing. Numerical
  baseline values are unchanged; source/mapping fingerprints and dependent
  checksums are now cross-platform deterministic.
- Added direct CRLF/LF parity coverage. The failed CI run was not accepted as
  completion and is superseded only after the follow-up run passes.

Runtime boundaries and remaining work
- Current `보정 중` UI and current classification are unchanged.
- The app-ready JSON is intentionally not read by any production caller.
- `PersonalBaseline`, seven-calendar-day exclusion, up-to-56-valid-day
  history, inactivity policy, `w_perUnit`, FinalBoundary mixing, and
  low/normal/high/very-high relative classification remain future work.
- OFI and its five axes were not changed.
- Scenario weights are product policy, not population prevalence. Experience
  is a bounded policy prior, not a measured biological capacity effect.
- Reference-zone simulation does not model DST transitions as separate
  scenarios.

Verification
- `.\gradlew.bat --version`: passed with Android Studio JBR and repository
  `.gradle-user-home`.
- `generateConnectiveTissuePriorBaselines`: passed repeatedly. Two final
  regenerations produced identical canonical, manifest, report, and app-ready
  file hashes.
- `validateConnectiveTissuePriorBaselines`: passed.
- Focused generator/parity/adjustment/documentation suite: 4 suites, all
  passed.
- Bundled Python `scripts/validate_protocol_docs.py`: passed with 6 families
  and the existing 28 protocols.
- Full `:app:testDebugUnitTest`: 876 tests, 0 failures, 0 errors, 0 skipped.
- `:app:compileDebugKotlin`: passed.
- `:app:assembleDebug`: passed; `app-debug.apk` generated.
- Final remote ancestry, push, and CI status are reported after remote
  verification.

## v0.4.2.12 connective-tissue relative baseline Phase 2

### Baseline and design lock
- Started from `main` at Phase 1 handoff commit
  `d83ae6441642fb5f8f7f41dc332d9c7ad9a225ad`; `HEAD` equals
  `origin/main`, and only the pre-existing user-owned `outputs/*` files are
  dirty.
- Re-ran `generateConnectiveTissuePriorBaselines` and
  `validateConnectiveTissuePriorBaselines`. Both passed and produced no
  tracked source or artifact diff. The handoff remains 77 load units, 13
  profiles, 24 local-hour buckets, 936 quantile values, registry file SHA-256
  `52afc97806cf5135fcc12e2e550b6d136bbdd05094e4912904f1c8a3c8ff7baf`,
  recovery fingerprint
  `8ab9bc79ce452c6f80870cfb30973291bc85749e0d0538dacf4c6ccf9fbbbf6a`,
  and deterministic output checksum
  `5303516c1b972ce3bdf08eaffcd7c5fe6448bfa64c50abae9790d8d81af0c58e`.
- Current `CurrentLoad` rows are dimension-level
  `TissueRcvLoadKey(loadUnitStableKey, loadProfileP)` residual sums. The Phase
  1 asset instead maps each load-unit stable key to one aggregate prior
  profile, whose simulation sums production residuals. Phase 2 therefore
  uses one aggregate current/personal baseline identity per
  `loadUnitStableKey`; dimensions share that unit's calibration weight.
- Current `normalizedScore`/joint `displayScore` is a personal-history
  percentile. It is shown as a numeric score and is not compatible with the
  new mixed prior/personal boundaries, so Phase 2 replaces it with internal
  `relativeBandPosition` ranking semantics and removes the numeric UI score.
- Current `observationDays` runs from the first confirmed workout date to
  wall-clock today. History is gated globally at 56 days and reconstructs 56
  prior end-of-day samples. It has no check-in anchor, no recent-seven
  calendar exclusion, no global/unit gap segmentation, and no local-hour
  parity with the Phase 1 bucket.
- Runtime analysis uses an injected `ZoneId` defaulting to
  `ZoneId.systemDefault()`. Confirmed sets are the workout authority;
  planned/unconfirmed-only entries are already excluded. `DailyCheckIn` is a
  Room row keyed by ISO local date and will be read only as an anchor; it will
  not become an exposure or break a workout gap.
- The canonical body-weight resolver is
  `BodyweightEffectiveLoadCalculator.bodyWeightFor(date, dailyMetrics,
  initialProfile)`. Connective-tissue analysis currently reads only initial
  profile weight; Phase 2 will reuse the canonical resolver without applying
  profile multipliers to `CurrentLoad`.
- Separate numeric `strengthTrainingYears` and `badmintonTrainingYears`
  already exist in `InitialUserProfile` and its editor/backup path. A stable
  habitual intensity field does not exist and must be added with a nullable
  neutral default, explicit Room migration, backup compatibility, and the
  existing profile editor. Recent/session RPE will not be used as a substitute.
- No production prior loader exists. The app-ready JSON schema is `1.0.0`,
  protocol `RCV-ALL-0.6|RCV-EXPOSURE-1.1`, generator
  `CT-PRIOR-GENERATOR-1.0.0`; it contains stable-key assignments, 13 profile
  coefficient records, and ordered floor/Q30/Q80/Q95 values for every local
  hour. Runtime lookup will be stable-key only, with no display-name fallback
  and no generator/simulation code in the APK.
- Room is currently version 20. Profile backups are generic key/value rows;
  adding the one missing enum requires export/import mapping while older
  backups remain valid. Existing navigation, top-three expansion,
  educational dialogs, OFI, exposure/recovery authorities, contributor ratio,
  ProgramBuilder, and user-owned `outputs/*` remain outside this change.

### Phase 2 implementation commits

#### `1a4b058 feat(tissue): add calendar history segmentation`
- Added explicit chronological segments using the later of the last confirmed
  workout date and persisted DailyCheckIn date as the anchor.
- Excludes exactly A-6 through A, keeps A-7 eligible, and treats check-ins as
  anchor-only data that neither creates exposure nor breaks a workout gap.
- Implements global 6/7/13/14/27/28 and unit 13/14/27/28 boundaries,
  same-boundary minimum retention, distinct-boundary cumulative retention,
  local-date/DST traversal, and 56 weighted-day traversal.

#### `a44b379 feat(tissue): add per-unit calibration weights`
- Computes one weight per `loadUnitStableKey` and shares it across dimensions.
- Uses `w_span = days / 56`,
  `w_exposure = clamp((distinctExposureDays - 3) / 9, 0, 1)`, and their
  minimum. Same-day exercises, sets, sessions, and dimensions count once.

#### `c619396 feat(tissue): derive weighted personal baselines`
- Reconstructs historical residuals with the production calculator at the
  current local hour and prevents future-event leakage.
- Uses deterministic cumulative weighted nearest-rank Q30/Q80/Q95 over
  samples strictly above the unscaled meaningful floor.
- Empty, non-finite, degenerate, or identity-incompatible personal baselines
  remain invalid and fall back to prior rather than fabricating quantiles.

#### `b95a168 feat(tissue): activate prior mixing and relative states`
- Added the production prior registry parser and exact stable-key/local-hour
  lookup for the validated app-ready asset.
- Reused `TissuePriorAdjustment`, mixed prior/personal boundaries linearly,
  replaced the old percentile with internal `relativeBandPosition`, and
  classified exact floor/Q30/Q80/Q95 boundaries.
- `CurrentLoad` remains the production residual sum and is never multiplied
  by profile adjustment or calibration weight. Symptom overrides remain
  separate and unchanged.

#### `36f2f40 feat(profile): add tissue prior profile inputs`
- Added nullable `habitualTrainingIntensity` to the existing initial-profile
  authority and profile dialog using `LIGHT/NORMAL/HARD` stable values and
  `가벼운 편/보통/강한 편` resources.
- Added Room 20→21 migration/schema and backup export/import compatibility.
  Missing and unknown old-backup values resolve to neutral null without an
  onboarding loop. Existing strength and badminton/racket years and canonical
  bodyweight resolver are reused rather than duplicated.

#### `0974433 feat(tissue-ui): show relative states and provenance footer`
- Shows exact relative labels, removes normal `보정 중`, old percentile and
  `56일 보정 후 표시`, and keeps expansion/dialog/contributor behavior.
- Adds one low-emphasis final footer for prior-only, personal-only, or mixed
  source. Untouched catalogue units do not force mixed provenance.
- Compose coverage verifies exact strings, one final footer, large font, dark
  theme, expansion and educational dialogs.

#### `63af300 test(tissue): measure relative baseline analysis paths`
- Added a production-service/in-memory Room measurement that includes asset
  loading, event ledger, recovery, history, prior/personal mixing and
  aggregation for all 77 units.
- Local measured build times: short 10-record history 159 ms; approximately
  56-valid-day 71-record history 228 ms; 107-record history with multiple
  excluded gaps 217 ms. Timing is reported rather than used as a flaky CI
  ceiling; complete 77-unit output is asserted.

### Protocol activation
- Rewrote the existing `CT-PERSONAL-CALIBRATION` canonical document as
  protocol 2.0.0, including all 43 CurrentLoad/prior/personal/date/gap/weight/
  quantile/mixing/profile/provenance/safety concepts.
- Updated `CT-OVERVIEW` and `CT-RANKING-PRESENTATION` to 2.0.0, the protocol
  index, machine registry, implementation lifecycle and common safety limits.
- Registry lifecycle is now
  `DESIGNED / GENERATED / VALIDATED / RUNTIME_ACTIVE / TESTED` with the first
  runtime-active commit recorded as
  `b95a1684ad8bc0ba82cd5eae52ccb3147eae4d61`.
- Kept the existing 28 registered protocols and did not add a duplicate
  personal-calibration document.
- The first documentation-validator run correctly rejected the rewritten
  documents for not using the library's exact 20-heading schema and for
  referencing a not-yet-created release note. The documents were restructured
  without weakening the validator; bundled-Python validation now passes for 6
  families and 28 protocols. The focused documentation test also passes.

### Preserved boundaries
- OFI and its five axes, exposure M/S/P/D/I/C, bounded COD context, recovery
  curves/PCHIP, mappings, unsided identities, contributors, ProgramBuilder,
  strength/badminton volume and DailyCheckIn meaning remain unchanged.
- The generator remains offline; no simulation code or manually invented
  threshold entered the APK.
- All six pre-existing `outputs/*` modifications remain untouched, unstaged,
  and outside every commit.

### Release verification and lifecycle-test correction
- Focused Phase 2 verification covered 11 suites and 74 tests across calendar
  segmentation, per-unit weights, personal baselines, prior mixing,
  classification/ranking, profile UI, backup restore, Compose UI,
  documentation and production-service performance; all passed.
- The first full unit run completed 916 tests with one failure in the obsolete
  Phase 1 assertion that required the generated prior to have no runtime
  consumers. Commit `bbc4658` kept the generated artifact lifecycle and
  checksums immutable while constraining runtime consumption to exactly
  `TissuePriorRegistry.kt` and `TissueEffectiveBaselinePolicy.kt`.
- The corrected full run passed 916 tests with 0 failures, 0 errors and 0
  skipped. `compileDebugKotlin`, `compileDebugAndroidTestKotlin` and
  `assembleDebug` passed.
- The explicit Room 20→21 migration test ran on a headless Android 17 emulator
  and passed. Existing bodyweight, strength years and badminton years remain
  intact; habitual intensity starts as neutral null.
- Repeated prior generation and validation passed with no generated tracked
  drift. Bundled-Python protocol validation passed for 6 families and all 28
  protocols. Publication integrity checked 10 sources, found all 10 required
  no-adverse notices and reported 0 blockers.
- Latest local production-service measurements were 78 ms for 10 records,
  159 ms for approximately 56 valid days/71 records and 168 ms for a
  107-record history with multiple excluded gaps. These are observations, not
  machine-independent performance thresholds.
- Release identity is `v0.4.2.12 / 402012`. The release commit, main push, CI
  result and annotated tag are intentionally completed only after this local
  verification; their remote results are recorded in the final task report.

## v0.4.2.13 connective-tissue educational copy rewrite

### Baseline and scope
- Started from latest `origin/main` commit
  `7e2431539aa257ed0b89bf79c836ea80ec9f9942`, tagged `v0.4.2.12`, with app
  identity `v0.4.2.12 / 402012`.
- Derived the real inventory from runtime assets: 15 `JOINT_COMPLEX`, 77
  `LOAD_UNIT`, 92 total unique educational entries, with complete parent-child
  mapping and no missing or extra key.
- Kept this change presentation-only. OFI, M/S/P/D/I/C, event exposure,
  recovery/PCHIP, prior registry, PersonalBaseline, `w_perUnit`, canonical
  state, contributor ranking, ProgramBuilder, stable keys and hierarchy were
  not edited.

### Child-first copy and parent synthesis
- Commit `879614f` rewrote every one of the 77 child load-unit entries
  individually. Locations begin with practical body landmarks; functions use
  tissue-appropriate verbs; movement contexts describe representative
  exercises and a structure-specific condition that can increase load.
- Commit `07edd83` then synthesized all 15 parent joint-complex entries from
  their actual completed child sets. Parent text describes the whole region
  and is neither a child list nor copied child prose.
- All 92 entries now use `RCV-ALL-0.6-EDU-2`. The educational CSV checksum is
  `c7b458ec4f84ef9cd6603d5ee786011358ebe4f535be7d9d91bccf56738f6d1b`.
  `shortDescriptionKo` remains schema-compatible and internal but is blank in
  the final authority.
- Explicit injury-mechanism wording is used in 0 entries. Every entry uses
  conservative relative-load wording and does not infer injury probability.

### Dialog and executable contract
- Commit `648b00c` kept one existing information dialog and exactly the three
  headings `위치`, `주요 기능`, `주로 사용되는 동작`, followed by the
  existing disclaimer. Duplicate display-name/description rows and middle-dot
  sentence joins were removed; long copy is vertically scrollable.
- Commit `f2479c8` preserved `metadataVersion` in the model/parser and extended
  the existing runtime validator for EDU-2 consistency, complete coverage,
  canonical names, natural sentence endings, a documented 1,000-character
  hard field limit, obsolete boilerplate and exact complete-entry duplicates.
- Added `TissueEducationalCopyContractTest` for 92-row coverage, hierarchy,
  report synchronization, validator rejection paths and exact numerical
  authority fingerprints. `ConnectiveTissueAnalysisUiTest` now covers the
  three-field dialog, parent/child buttons and large-font scrolling.
- Added the supporting review
  `docs/reviews/connective_tissue_educational_copy_review_v2.md`: all 77
  children appear before their mapped parent in 15 groups, and all 92 entries
  record provenance, injury-wording decision and semantic review result. It is
  supporting material, not a 29th canonical protocol.

### Verification so far
- `TissueRcvAssetImportTest`: passed after child and parent rewrites.
- `TissueEducationalCopyContractTest`, `TissueRcvAssetImportTest` and
  `ConnectiveTissueAnalysisUiTest`: 19 focused tests passed together.
- The expanded copy/UI focused run passed 16 tests after adding negative
  validator cases. One intermediate test compile used UI-model property names
  against the domain fixture, and one child-title assertion saw both the row
  and dialog title; both test-fixture issues were corrected without changing
  production behavior.
- Numerical authority SHA-256 values remain exactly:
  prior `52afc97806cf5135fcc12e2e550b6d136bbdd05094e4912904f1c8a3c8ff7baf`,
  exercise-load authority
  `7efd022c6b7b1ec3b927bfd81b61c6ac5195425da8b7f2e607b057f2ee529ac5`,
  recovery knots
  `0282bcf10426dfea744aa20aa3500cac960ad43950e4c057ab05dfa0b9311837`,
  and load units
  `36ace1900713e91301d67c5375db80a951c51dcd34d9476ee75eae0e5a2f371`.
- Baseline debug APK size was 46,172,499 bytes. Final APK size, full Gradle
  verification, push, CI and annotated tag are recorded after release
  verification.
- The six pre-existing user-owned `outputs/*` modifications remain untouched
  and unstaged.

### Final local verification and release identity
- Focused educational/parser/UI and numerical connective-tissue regression
  covered 75 tests across 11 suites; all passed.
- Full `:app:testDebugUnitTest` covered 923 tests in 156 suites with 0
  failures, 0 errors and 0 skipped.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin` and
  `:app:assembleDebug` passed with Android Studio JBR and the repository-local
  `.gradle-user-home`.
- `validateConnectiveTissuePriorBaselines` passed. Asset manifest/hash checks
  passed. Bundled-Python protocol validation passed for 6 families and the
  unchanged 28 protocols. Publication integrity checked 10 sources, found all
  10 required no-adverse notices and reported 0 blockers.
- Final debug APK size is 46,182,271 bytes, +9,772 bytes (+0.021%) from the
  46,172,499-byte v0.4.2.12 baseline. No image, SVG, audio, video, font,
  external library or other binary asset was added.
- Release identity is `v0.4.2.13 / 402013`. The release commit is the commit
  containing this final verification record; push, CI and annotated-tag
  results are recorded in the final task report.

## v0.4.2.14 connective-tissue diagnostics and imported badminton hotfix

### Baseline and cause
- Started from latest `origin/main` at
  `934c6cc85b3e9f8e3d807780687d4a329261ece7`, tagged `v0.4.2.13`, with app
  identity `v0.4.2.13 / 402013`.
- `TissueAnalysisUiMapper` copied domain diagnostics into user-facing state,
  and Compose rendered both child diagnostics and a gray diagnostic card.
- Restore rows with the explicit legacy key `imported_배드민턴` bypassed the
  existing reviewed `ex_ae9ecdbc` badminton authority.

### Hotfix
- Commit `9b9124d1d9cd5b6fcdd42a7578d2295f991bbe1b` removes diagnostics from the
  connective-tissue presentation model and rendering while retaining them in
  domain state for logs and tests. The baseline-source footer remains.
- `BackupRestoreImportService` now canonicalizes only
  `imported_배드민턴 -> ex_ae9ecdbc` for restored exercise, set and runtime
  metadata rows. It does not perform display-name matching and creates no new
  tissue mapping.
- The integrated Room regression proves the restored entry uses the canonical
  exercise, reaches the complete existing badminton authority-key set, keeps
  the 45-minute duration and RPE 8 effort, and leaves event repetitions at
  zero.

### Verification and release
- Focused `BackupRestoreImportBehaviorTest` and
  `ConnectiveTissueAnalysisUiTest` covered 18 tests with 0 failures.
- Full `:app:testDebugUnitTest` covered 924 tests across 156 suites with 0
  failures, errors or skipped tests. `:app:compileDebugKotlin` and
  `:app:assembleDebug` passed.
- `validateConnectiveTissuePriorBaselines` passed. Protocol documentation
  validation passed for 6 families and the unchanged 28 protocols.
- Push, GitHub Actions and final tag are completed before the release is
  reported.
- Release identity is `v0.4.2.14 / 402014`.
- The six pre-existing user-owned `outputs/*` modifications remain untouched
  and unstaged.

## v0.4.2.15 canonical OFI five-axis correction

### Baseline and cause
- Started from latest `origin/main` at
  `dbad9fe02d1a6e709c59c65149ba5ce7c9be7bf5`, app identity
  `v0.4.2.14 / 402014`.
- OFI had regressed to legacy `관절·건·충격` and `동작·집중` axes even though
  connective-tissue load/recovery is a separate 77-unit protocol.

### Calculation and presentation correction
- Commit `aa08b49ff183c60c45c9e8bf95a9542df1b592ce` restores exactly
  `고중량·힘 신경계`, `전신 근육`, `국소 근육`, `고속`, `반응` in the OFI state,
  aggregation, classifier, warnings, Home/Analysis summaries and UI targets.
- `HIGH_SPEED` derives from speed, sprint, plyometric/SSC, acceleration,
  first-step, court-movement and footwork metadata plus duration/RPE workload.
- `REACTIVE` independently derives from reaction, decision, visual tracking,
  direction change, random/beep, reactive agility, footwork, agility, shuttle
  and court-movement metadata.
- Canonical badminton metadata `ex_ae9ecdbc` now has regression coverage for
  non-zero systemic, high-speed and reactive contributions and independent
  variation of the two new axes.
- `JOINT_TENDON_CAUTION` is removed from OFI. Joint/tendon coaching remains
  discomfort-driven and separate from OFI.

### Preserved boundaries
- Connective-tissue mappings, exposure/recovery math, 77 load units, priors,
  `PersonalBaseline`, `w_perUnit`, classifications and educational copy are
  unchanged. The fixed tissue fixture remains raw `100.0`, adjusted `120.0`.
- Strength/badminton volume protocols, ProgramBuilder and exercise stable keys
  are unchanged.
- Existing OFI protocol documents were updated in place to `1.1.0`; no
  duplicate protocol document was added.

### Verification and release
- Focused OFI/Home/Analysis/readiness/tissue tests passed.
- Full `:app:testDebugUnitTest` produced 928 tests across 156 suites with zero
  failures, errors or skipped tests.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin` and
  `:app:assembleDebug` passed. The debug APK is 46,182,267 bytes.
- `:app:validateConnectiveTissuePriorBaselines` passed. Protocol documentation
  validation passed for 6 families and 28 protocols. Publication integrity
  checked 10 sources, found all 10 required no-adverse notices and reported 0
  blockers.
- Push, GitHub Actions and the final annotated tag are completed before the
  release is reported.
- Release identity is `v0.4.2.15 / 402015`.
- The six pre-existing user-owned `outputs/*` modifications remain untouched
  and unstaged.

## v0.4.2.16 analysis chart temporal context and e1RM domain correction

### Baseline and cause
- Started from latest `origin/main` at
  `5eac6594b97504a9cacc87f478d7921e8fbad599`, tagged `v0.4.2.15`, with app
  identity `v0.4.2.15 / 402015`.
- Daily and weekly analysis charts lacked enough date context. Weekly
  badminton volume and transfer views could format the same bucket
  independently.
- The card titled `이번 주 누적 부담` actually used the selected rolling
  fatigue-analysis window, so its title implied a different period.
- `AnalysisTrendChart` used the first e1RM series length for horizontal
  positions. One bench observation could therefore truncate longer squat and
  deadlift histories.

### Commits and implementation
- `e65722fba9c54fd8dba529ebf3d3c09ac3535e98` adds
  `AnalysisChartTemporalPolicy`, the single Monday-Sunday authority. Thursday's
  month owns a week, owned weeks are numbered chronologically, year boundaries
  stay unambiguous, and label thinning never removes data points.
- `c8ce0f9aeb40982e818c932e413a77024a453b5b` makes the e1RM X domain the
  complete union between the earliest and latest displayed exercise
  observations. Missing weeks remain absent, a one-point series remains one
  point, and the Y range uses every finite visible value.
- `9dced078349cea2c49658401d16bbf58f2d830bf` adds visible date/week axes,
  exact period subtitles and temporal accessibility descriptions. Badminton
  weekly volume and transfer stimulus share one `weekStart` formatter.
- The rolling fatigue card is now `누적 부담 흐름`; it displays the exact
  selected start/end dates and preserves every OFI date and value.
- `60e21c6b847f1dc2910ddbdc5ee2d4690631cb9e` adds focused daily, weekly,
  badminton, fatigue, strength and accessibility regression tests.
- `095a68f` updates the existing analysis and protocol documents in place. No
  canonical protocol was added; the library remains 6 families and 28
  protocols.

### Preserved boundaries
- Badminton volume/transfer values, taxonomy and colors are unchanged.
- OFI formulas, recovery, five-axis state and classification are unchanged.
- e1RM formula and weekly maximum selection are unchanged.
- Strength effective volume, muscle mappings, rep-range definitions and ratio
  calculations are unchanged.
- Connective-tissue analysis, ProgramBuilder, workout records and stable keys
  are unchanged.

### Verification and release
- Focused chart/date/e1RM/fatigue coverage: 65 tests, all passed.
- Full `:app:testDebugUnitTest`: 946 tests across 159 suites with zero
  failures, errors or skipped tests.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin` and
  `:app:assembleDebug` passed.
- `:app:validateConnectiveTissuePriorBaselines` passed.
- Protocol documentation validation passed for 6 families and the unchanged
  28 protocols. `git diff --check` passed.
- Release identity is `v0.4.2.16 / 402016`.
- Main push, GitHub Actions and annotated tag are completed before release is
  reported.
- The six pre-existing user-owned `outputs/*` modifications remain untouched
  and unstaged.

## v0.5.0.0 quiet UI refinement

### Baseline and intent
- Started from latest `origin/main` at
  `7105d96d2209d30e0c1bb8c6a97a5c8e3b318243`, tagged `v0.4.2.16`, with app
  identity `v0.4.2.16 / 402016`.
- The release is a product presentation milestone: quieter navigation,
  shallower surface hierarchy, a calmer OFI default summary and shared visual
  primitives. It does not change calculations or add product features.
- Baseline debug APK size was `46,198,651` bytes.

### Implementation commits
- `483d6b79600c27f7c3893429b6cd0aaf16374978` replaces `H/R/P/E/A` with
  outlined Material home, edit-note, event-note, fitness-center and analytics
  icons. Korean labels, one selected indicator and neutral unselected states
  remain visible.
- `034a1e51739aa76343ff7056675a73d97a0438ca` groups Analysis entries into
  row-based sections and removes nested filled surfaces from Home metrics,
  fatigue/recognition detail, connective-tissue child rows and expanded
  performance detail.
- `e08a46846c0f80982c4dbe2b58bd7e1d8c7ec912` places the canonical five OFI
  axes directly below the overall state. Ordinary states are neutral; only
  high and very-high states use strong warning emphasis. Contributor details
  remain behind the existing detail action.
- `7c29fa80b31fad642273e0a3ec5924109dafac21` centralizes the neutral
  light/dark palette, typography weights and shape scale, aligns major-screen
  spacing, converts helper cards to unframed text and unifies analysis/fatigue
  selectors on Material `FilterChip`.
- `b5e44116c4a456620b9bdeefd1962391c7aaef11` adds the canonical quiet UI
  presentation policy, updates the existing OFI presentation protocol in
  place and records this release without creating duplicate authorities.

### Files and responsibility
- `MainActivity.kt`: bottom navigation mapping, selected/unselected treatment.
- `CommonUi.kt`: helper text, compact metrics, shared choice chip and screen
  insets.
- `HomeScreen.kt`: primary/secondary action hierarchy and compact summary.
- `AnalysisScreen.kt`, `AnalysisHubUi.kt`, `AnalysisDetailScreens.kt`,
  `AnalysisCoachUi.kt`, `AnalysisChartUi.kt`: quieter analysis hierarchy,
  grouped entry rows and canonical OFI summary.
- `ConnectiveTissueAnalysisUi.kt`: row/divider child presentation; calculations,
  educational dialogs and baseline-source footer remain unchanged.
- `ui/theme/Theme.kt`: neutral palette, typography and shapes.
- New UI tests: `BottomNavigationUiTest`, `AnalysisHubUiTest` and
  `CurrentFatigueStatusCardUiTest`.

### Governance and preserved boundaries
- Added one canonical `UI-QUIET-PRESENTATION` product policy and registered it
  in the existing protocol library.
- Updated `OFI-CLASSIFICATION` in place to `1.2.0`; no duplicate OFI authority
  was created.
- No images, illustrations, anatomy diagrams, banners, photos or animation
  assets were added.
- OFI, connective-tissue, strength, badminton, ProgramBuilder, record,
  backup/restore and stable-key behavior are unchanged.

### Verification status
- Focused navigation, Home entry, Analysis hub, OFI label/summary,
  connective-tissue and dark/large-font Compose coverage passed.
- `:app:compileDebugKotlin` passed after each implementation stage.
- Full `:app:testDebugUnitTest` passed `953` tests across `162` suites with no
  failures, errors or skipped tests.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`,
  `:app:assembleDebug` and `:app:validateConnectiveTissuePriorBaselines`
  passed.
- Tissue publication integrity passed for `10` sources with `0` blockers.
- Protocol validation passed for `7` families, `29` protocols and no missing
  canonical document.
- The first main CI run detected that the new presentation authority lacked
  the repository's canonical 20-section headings. The policy content was
  retained, reorganized to the common schema and then passed the exact
  `scripts/validate_protocol_docs.py` CI validator and its focused unit test.
- Final debug APK size is `46,198,647` bytes, four bytes smaller than the
  baseline; no image asset was added.
- Release identity is `0.5.0.0 / 500000`; main push, CI and annotated
  `v0.5.0.0` tag are confirmed in the final release report.
- The six pre-existing user-owned `outputs/*` modifications remain untouched
  and unstaged.

## v0.5.0.1 metadata-constrained proxy performance model

### Baseline and goal
- Started from latest `origin/main` at
  `21226820509e6a45c70a02a5596b8ef4bd9e5d5d`, app identity
  `0.5.0.0 / 500000`.
- Goal: infer a separate bench-press, squat and deadlift performance state from
  confirmed related-exercise history without changing canonical actual e1RM.
- The model is experimental and is not a replacement for direct performance
  testing or a clinical/causal model.

### Implementation
- `18a281b0236c374fdc2eb0fb5f235cb042660bbf` added the fixed eight-factor
  observation, metadata loading, Joseph-form Kalman, rolling backtest,
  target-specific M1/M2/M3 selection and summary pipeline.
- `5e3d57095398a0da7f3d37200ef3bcdeece4302d` added separate actual,
  posterior interval, pre-session expectation, proxy evidence and experimental
  Lab presentation.
- `afcf891556b9178ca4e4453031b7184cca0d17af` added focused leakage,
  ordering, bodyweight, loading, fallback, numerical stability, determinism,
  UI separation and bounded-scale tests.
- `0cb786ac768ea997ec73b63a59be91d44daba7c8` added the canonical
  `STRENGTH-PROXY-PERFORMANCE` protocol and the strict time-series boundary.
- `1049c793e7c35cf21e73a9528bdef92ec3e43008` replaced a global registry
  count assertion with the intended connective-tissue canonical-document
  uniqueness assertion.

### Data and model boundaries
- Existing confirmed-set Epley e1RM remains unchanged and is never overwritten
  or forward-filled by posterior output.
- Posterior results are carried only by
  `PerformanceTrendSummary.proxyPerformanceSummary`; no metric-series entry is
  added.
- `LegacyTimeSeriesAnalyzer`, strict time-series ingestion, BVAR/BLP inputs,
  connective-tissue state, OFI, badminton, readiness and ProgramBuilder do not
  consume the proxy posterior.
- Runtime metadata resolver semantics and the canonical metadata CSV are
  reused unchanged. Custom exercises without resolved metadata provide no
  cross-loading.

### Files
- New runtime package:
  `app/src/main/java/com/training/trackplanner/analysis/proxyperformance/` with
  models, observation/loading builders, Kalman filter, estimator, backtester
  and summary builder.
- New UI: `AnalysisProxyPerformanceUi.kt`; existing analysis chart, strength
  detail and Lab files only route or render the separate summary.
- New tests: `ProxyPerformanceObservationAndLoadingTest`,
  `ProxyPerformanceEstimatorTest`, `ProxyPerformanceScaleTest` and
  `AnalysisProxyPerformanceUiTest`.
- New canonical document:
  `docs/protocols/strength/PROXY_PERFORMANCE_ESTIMATION.md`.
- Updated protocol registry, strength-volume boundary, Bayesian lab
  architecture, release notes and app version.

### Verification
- Focused proxy, e1RM, chart/UI and runtime metadata tests passed.
- Full `:app:testDebugUnitTest` passed 979 tests across 166 suites with zero
  failures, errors or skipped tests. The first full run exposed one unrelated
  hard-coded registry size assertion; the protocol-specific invariant was
  corrected and the full suite then passed.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`,
  `:app:validateConnectiveTissuePriorBaselines` and `:app:assembleDebug`
  passed.
- Protocol validation passed for 7 families and 30 protocols; the time-series
  numeric source guard and release-owned `git diff --check` passed.
- Debug APK size: 46,313,394 bytes.

### Release state and follow-up
- Release identity: `0.5.0.1 / 500001`.
- The release commit is the commit containing this worklog entry. Main push,
  annotated `v0.5.0.1` tag push and GitHub Actions are confirmed in the final
  report.
- Remaining risk: fixed loading and selection coefficients need real-world
  calibration before stronger accuracy claims. A future strict BVAR/BLP bridge
  requires posterior draws and lineage-preserving propagation; deterministic
  means must not be reused as observed cells or shocks.
- The six pre-existing user-owned `outputs/*` modifications remain untouched
  and unstaged.

## v0.5.0.2 persistent event-driven strength posterior: preliminary audit

### Baseline
- Latest `origin/main` and local `main` both resolve to
  `03a331569fcee82ab9796a115060f7e6a2f07820`, tagged `v0.5.0.1`.
- Actual app identity is `0.5.0.1 / 500001`; the preceding proxy-performance
  release is present. The Room baseline is version `21`, with explicit
  migrations through `MIGRATION_20_21` and exported schemas through `21.json`.
- The only pre-existing worktree changes are the six user-owned `outputs/*`
  files. They remain excluded from this release.

### Current-code audit
- `analysis/proxyperformance` currently builds observations from confirmed
  sets whenever `PerformanceTrendSummaryService.build()` is read. Its
  observation builder uses Epley for both canonical and effort-adjusted input,
  while M0/M1/M2/M3 are selected by rolling target-only/shared-factor
  backtesting. The result is not persisted.
- Legacy `StrengthAndMuscleMetricSeriesBuilder` also retains Epley weekly best
  e1RM. It remains a compatibility series and will not enter the new posterior
  likelihood.
- `RecordMutationService.updateSet()` is the primary confirmation mutation.
  `deleteSet()`, workout-entry deletion and unconfirmed-only range deletion can
  also create the required date transition. No event ledger currently exists.
- Workout entries expose `date`, `completedAt`, `firstConfirmedAt` and
  `performedAt`; sets expose confirmation, load, repetitions, duration and RPE.
  One ISO date is therefore the current session key boundary.
- Backups use a row-type CSV, currently exporting profile, exercise, runtime
  metadata, daily/check-in/smash and workout set rows. Posterior state is not
  included and the transfer result has no posterior counts.
- The canonical metadata asset contains 239 reviewed stable keys. Direct
  anchors are `barbell_bench_press`, `barbell_back_squat`,
  `barbell_deadlift` and `ex_e41f4c2b` (weighted pull-up). Reviewed nearby keys
  include `ex_27b3deb5` close-grip bench, `ex_3a7d3eda` dumbbell bench,
  `ex_32219f7a` overhead press, `ex_1dbee10e` machine chest press,
  `ex_ab468462` leg press, `pull_up`, `ex_6466fe77` chin-up,
  `ex_e41e8dcf` weighted chin-up and `ex_dc9e5953` lat pulldown.
- The protocol registry contains 30 protocols and already has one canonical
  `STRENGTH-PROXY-PERFORMANCE` authority, so that document will be revised in
  place rather than duplicated.

### Evidence audit
- The primary paper is Nuzzo et al., Sports Medicine, PMID `37792272`, DOI
  `10.1007/s40279-023-01937-7`. Its public OSF project `s94gf` provides the
  analysis code, source data and reviewed general/bench/leg-press tables.
- The public artifacts were recovered without inventing coefficients. SHA-256
  values are `37342ab2417fcf7b1e9f12182cab2fc7d0298e0876683090f7960d296cc74c99`
  for `Analysis.R`, `229dadd1f13bfe7b9f5dd5fd36bcfb6c710f8ac67b08f2be9ed423eb61b72fe5`
  for `Data.csv`, `da67c15cbca59d77cb037ae8c9a89ec223613233839924eb72047c31cafd9f9d`
  for the general table and
  `5c8f8a6cb719f064346e8f9cc910d196daa9c340b86626895e822daf930445aa`
  for the reviewed exercise table.

### Implementation plan
1. Generate checksum-validated monotonic general, bench and leg-press curve
   assets from the reviewed tables, with an exact identity anchor at one
   repetition and deterministic PCHIP/inversion.
2. Add stable string target/factor registries, explicit curve assignments,
   load semantics, conservative set/session likelihood and bounded personal
   curve calibration. Epley remains only in the labelled legacy series.
3. Add Room `21 -> 22` event, immutable history, current-state, curve-posterior
   and compact-evidence entities/DAOs, then integrate idempotent completion
   detection and one-time chronological bootstrap outside SQL migration.
4. Extend row-type backup/restore with deterministic vector encoding, exact
   immutable-history conflict checks and old-backup bootstrap scheduling.
5. Read persisted posterior state/history in analysis, use the registry-driven
   four-target UI, and retain strict separation from LegacyTimeSeriesAnalyzer,
   OFI, connective tissue, readiness and ProgramBuilder.
6. Add curve, assignment, likelihood, transition, immutability, weighted
   pull-up, registry, migration, backup, numerical and bounded performance
   tests before release `0.5.0.2 / 500002`.

### Persistent event ledger and immutable filtered history
- Added Room schema `21 -> 22` with an idempotent completion-event ledger,
  immutable per-target prior/posterior snapshots, current model state,
  personal curve posterior state and frozen compact evidence. The SQL
  migration only creates storage; it does not run the historical bootstrap.
- Added the generic log-capacity posterior state, deterministic little-endian
  vector encoding with dimensions and SHA-256 checksums, packed symmetric
  covariance storage, bounded process noise and Joseph-form covariance update.
- Integrated completion detection with repository mutation transactions. The
  only eligible transition is `unconfirmed > 0` to `unconfirmed == 0` while at
  least one confirmed set remains. Partial deletion may therefore complete a
  date; deleting every set cannot.
- PENDING event insertion occurs in the same transaction as the record
  mutation. Model calculation then runs on `Dispatchers.Default`, and frozen
  evidence, immutable history, current state, curve posteriors and PROCESSED
  status are committed atomically. Failed processing retains a retryable event
  without partial posterior rows.
- Completion fingerprints use stable exercise/content values rather than
  local Room entry or set IDs. An already processed date cannot create a
  second event, and later source edits or deletion do not rewrite its numeric
  history.
- Added resumable, chronological, one-time forward bootstrap outside Room SQL
  migration. The marker is written only after every eligible historical date
  is processed; existing processed events make interruption retry idempotent.

### Persistence verification
- `:app:compileDebugKotlin` passed and generated exported Room schema
  `22.json`.
- `StrengthPosteriorModelTest` passed deterministic vector/covariance encoding,
  direct one-repetition uncertainty reduction, conservative lower-bound and
  deterministic output checks.
- `StrengthPosteriorEventIntegrationTest` passed exact completion transition,
  partial-deletion inclusion, all-deleted exclusion, atomic failure, retry,
  one-time bootstrap, local-ID-independent fingerprint and post-processing
  history immutability checks.

### Posterior backup and restore
- Extended the existing row-type CSV rather than adding a parallel backup
  format. Schema version `5` adds a posterior manifest plus event, immutable
  history, model-state, personal-curve and frozen-evidence row types.
- Each posterior row exposes its stable event UUID, target key, completion
  fingerprint and model/curve/factor versions where applicable. The complete
  entity is also encoded in a deterministic versioned payload that preserves
  nulls and exact finite numeric text; current state vectors retain their own
  dimension/order/checksum encoding.
- New-format restore inserts events before dependent history/evidence and
  restores historical numbers exactly. Exact duplicates are skipped. A reused
  event UUID with different content, a reused completion fingerprint with a
  different UUID, or any mismatch in immutable history/evidence/current state
  or curve state fails closed and rolls back the import transaction.
- A posterior manifest restores bootstrap provenance and prevents replay.
  Older backups without the manifest remain accepted and immediately run the
  one-time chronological bootstrap with `LEGACY_BACKUP_BOOTSTRAP` provenance.
- Backup transfer results now report posterior event, history, state, curve and
  evidence counts. Unknown future string target keys survive CSV round-trip.

### Backup verification
- `StrengthPosteriorBackupRestoreTest` passed exact row-type round-trip,
  unknown-target preservation, duplicate idempotence, UUID/fingerprint
  conflict rollback and old-backup bootstrap checks.
- Existing `RecordCsvBackupRestoreTest` and
  `BackupRestoreImportBehaviorTest` passed unchanged alongside the new format.
- `:app:compileDebugKotlin` passed after the backup integration.

### Persistent analysis UI and authoritative read boundary
- `7a0b0e2` added `PersistentStrengthPerformanceSummary` and the registry-driven
  Strength/Lab UI. `PerformanceTrendSummaryService` now reads only persisted
  event, history, state, curve and evidence rows for the new posterior; it no
  longer invokes `ProxyPerformanceSummaryBuilder` on screen reads.
- Four targets are exposed from the registry. Weighted pull-up shows estimated
  total load, current-bodyweight added-load equivalent and immutable historical
  bodyweight/added/total/source snapshots.
- The old Epley chart remains available under `기존 공식 환산값` and is
  explicitly excluded from the new posterior likelihood.
- Restore provenance is stored separately from bootstrap provenance so the Lab
  can distinguish persisted-posterior restore from legacy forward bootstrap.
- Focused persisted-summary, Compose and source-deletion tests passed. A source
  workout can be deleted after processing without changing or hiding the
  frozen posterior history.

### Migration, numerical and immutability hardening
- `43f11ec` added the real Room `21 -> 22` instrumentation migration fixture.
  It checks five tables, eight explicit indexes, unchanged workout entry/set
  values and absence of a bootstrap marker immediately after SQL migration.
- Android-test Kotlin compilation passed. No device or emulator was attached,
  so runtime instrumentation execution is intentionally not claimed.
- Joseph-update covariance symmetry and positive-semidefinite tolerance,
  ordered 50/80/95 intervals, non-finite fail-closed behavior, normalized
  personal-curve weights, later-event immutability and restore provenance are
  covered by focused unit tests.

### Canonical documentation
- Revised the existing single `STRENGTH-PROXY-PERFORMANCE` authority in place
  to protocol `2.0.0`; no duplicate protocol was created and registry count
  remains `30`.
- Recorded Nuzzo/OSF source provenance, generated asset hashes, curve scope,
  generic target/factor/load semantics, completion/deletion behavior,
  immutable filtered history, Room/backup/bootstrap/version boundaries,
  numerical safeguards and Bayesian Lab isolation.
- Updated the strength-volume Epley boundary, bodyweight/weighted-pull-up
  boundary, Bayesian time-series architecture, human index and machine
  registry.

### Commit map and release state
- `a7a2787` `feat(strength): add nonlinear repetition curve registry`
- `d29b291` `feat(strength): generalize posterior targets and weighted pull-up`
- `01026f3` `feat(data): persist immutable strength posterior events`
- `47cc0ab` `feat(data): back up posterior history and curve state`
- `7a0b0e2` `feat(analysis-ui): show persistent strength posterior history`
- `43f11ec` `test(strength): validate curves events migration and backup`
- Protocol/release and final version commits: pending until their respective
  validation gates complete.
- Intended final identity is `0.5.0.2 / 500002`, Room `22`, tag `v0.5.0.2`.
- Main push, tag push and GitHub Actions remain pending at this point.
- The six user-owned `outputs/*` modifications remain untouched and unstaged.

### Relevant-session and failure-evidence correction
- User verification found more than seven squat-family sessions but only three
  visible direct observations. The primary card now separates all distinct
  target events (`관련 세션`) from direct, strong nRM, proxy and failure counts.
- `0a949d7` preserves reviewed stable-key rows and admits only reviewed
  `estimated1RmEligible && !needsReview` movement metadata as conservative
  squat, hinge, horizontal-press or vertical-pull proxy evidence. No display
  name matching was added.
- Confirmed `0 reps / RPE 10` is retained as `FAILURE_UPPER_BOUND`; it is not a
  direct 1RM and only lowers a posterior that exceeds the failed load.
- Model `2.1.0` retains checksum-verified read compatibility for saved `2.0.0`
  state. Eight weekly relevant RPE 10 squat sessions are tested to carry each
  posterior into the next event prior and move the eighth-week prior median.
- Focused likelihood, model, event integration, summary and Compose tests pass.
  The final focused run covered 37 tests with no failures.
- Initial release validation passed: 1,019 unit tests, debug Kotlin compilation,
  Android-test Kotlin compilation and debug APK assembly. The APK is
  46,531,891 bytes.
- Repetition-curve generation reproduced 3 profiles with SHA-256
  `29cfcc0013e6a997db199b09a94ba10cff9176a3d916641251c6986e01362b1c`.
  Protocol validation passed with 7 families and 30 protocols; the
  time-series numeric source scan and connective-tissue prior validator also
  passed.
- Publication integrity checked 10 sources, found 10 with no adverse notice
  and 0 blockers.
- Runtime Room migration instrumentation remains unexecuted because no device
  or emulator is attached; its Android-test source compiled successfully.
- Main fast-forward revalidation exposed a Windows-only runtime asset checksum
  mismatch: Git had checked canonical CSV text out as CRLF while the manifest
  records canonical LF hashes. `be0e848` now normalizes text line endings
  before hashing and adds an explicit CRLF asset regression.
- After that fix, the full suite passed with 1,020 tests, 0 failures/errors/
  skips, and `:app:assembleDebug` passed independently.
- Main push, `v0.5.0.2` tag and GitHub Actions remain pending. The six
  user-owned `outputs/*` files remain untouched and unstaged.

## v0.5.0.3 probabilistic strength-performance correction

### Baseline and protected data
- Started from latest `origin/main` at
  `3390197c74412f165b3555f984346c0fa11cab18`; `HEAD == origin/main` and the
  annotated `v0.5.0.2` tag peels to the same commit.
- Confirmed app `0.5.0.2 / 500002`, Room `22`, model
  `strength-performance-model-2.1.0`, factor schema `2.0.0`, target registry
  `1.0.0`, curve assets `1.0.0`, and protocol `2.1.0`.
- The six existing modified `outputs/*` audit artifacts are user-owned and
  remain untouched and unstaged.
- The design-referenced
  `whatyougottatrain_backup_2026-07-26 (1).csv` is not present in Downloads.
  Acceptance fixtures will therefore use only the anonymized numeric records
  stated in the canonical design document; no personal notes or full backup
  data will be committed.

### Canonical design interpretation
- Read the attached v0.5.0.3 DOCX and the concrete implementation prompt in
  full. The DOCX is authoritative for mathematical semantics; the prompt is
  authoritative for repository workflow, migration, tests, release, and
  reporting.
- Where they conflict, the DOCX wins mathematically. In particular, same-day
  sets use the documented common session random effect with deterministic
  Gauss-Hermite integration rather than the prompt's older fractional-power
  approximation.
- The corrected analytical implementation uses a major model boundary because
  it adds local exercise state and changes likelihood/proxy semantics. The
  ordered global factor keys and their meanings remain unchanged, so the
  factor-schema version does not need an artificial bump.

### Mandatory current-code audit
1. Known RPE below 10 is currently classified as
   `CONSERVATIVE_LOWER_BOUND`, not a two-sided probabilistic observation.
2. RPE currently changes a lower-bound variance term but does not move the
   capacity center through a RIR mixture.
3. `StrengthPosteriorModel.compute()` currently skips a lower-bound update when
   the predicted log median already exceeds the observed lower bound.
4. `predict()` keeps the mean fixed and adds process variance, so the skipped
   lower-bound branch can leave an over-high prior center unchanged.
5. `observationVector()` currently assigns coefficient `1.0` to the target-
   specific factor for every loading, including non-direct proxies.
6. Reviewed proxy CSV rows and metadata-generated rows currently include
   `strength.factor.target.*` loadings.
7. Non-direct exercises can therefore update target-specific factors directly.
8. Canonical runtime repetition curves are currently generated only for reps
   `1..12`, although the reviewed source table supports interpolation through
   at least rep 20 for all three profiles.
9. No persistent per-exercise local posterior state or immutable local history
   exists.
10. Target history is persisted through the immutable completion-event model
    introduced in Room 22.
11. Backup schema 5 contains target event/history/state/curve/evidence rows but
    no model revision, local exercise state/history, or proxy-transfer history.

### Existing-test gate and implementation plan
- Existing focused strength, posterior, and repetition-curve tests pass before
  edits.
- Implement in this order: versioned RPE/RIR policy and set likelihood;
  deterministic session/grid integration; local exercise posterior; shared-
  only proxy transfer; source-supported curve extension; Room 23 revision and
  one-time rebuild; backup/restore; active-revision summary/UI; protocol and
  release documentation.
- Preserve raw workout/profile/bodyweight values, dumbbell total-load
  semantics, direct-anchor authority, old v0.5.0.2 analytical rows, connective
  tissue, OFI, readiness, ProgramBuilder, and legacy time-series calculations.

### Shared-only proxy transfer
- Replaced reviewed proxy rows with explicit
  `LOCAL_INNOVATION_SHARED_ONLY` contracts. Non-direct rows contain shared
  factor loadings only; `CALIBRATED_ABSOLUTE_PROXY` remains fail-closed.
- Non-direct exercise sessions now update an exercise-local posterior first.
  The first proper session establishes only the local baseline. From the
  second proper observation onward, the local likelihood innovation is
  transferred through reviewed shared factors with the configured transfer
  coefficient and residual variance.
- Same-event proxy signals use one simultaneous Gaussian batch update, sorted
  by deterministic evidence fingerprint. This removes input-order dependence
  and leaves every `strength.factor.target.*` coordinate unchanged.
- Direct anchors remain on the scalar-grid absolute likelihood path and are
  processed after the shared proxy batch. Stored dumbbell loads retain
  `IMPLEMENT_TOTAL_LOAD`; no per-hand multiplication was introduced.
- Focused registry, local-posterior, proxy-transfer, and posterior-model tests
  pass. Coverage includes first-session no-transfer, second-session positive
  innovation, target-specific zero loading, common-scale invariance, and batch
  order invariance.

### Reviewed repetition-curve range
- Audited the checked-in Nuzzo source table before changing the runtime range.
  The maximum source-domain mean repetition values are `127.74` for bench,
  `87.85` for general resistance, and `100.26` for leg press, so repetitions
  `13..20` are interpolation inside every reviewed profile rather than
  extrapolation.
- Generator `strength-repetition-curve-generator-2.0.0` now emits monotone
  knots for `1..20`, and the runtime asset/manifest version is
  `repetition-curve-assets-2.0.0`. Repetitions above 20 remain unsupported.
- Generated `q(15)` is `0.682637196729` for bench, `0.696186722743` for general
  resistance, and `0.764581003307` for leg press. The canonical generated
  profile checksum is
  `5984112271b8abdc1870b59c786431f23547c6f4a97ab70b33134a1689706c0d`.
- Target registry `1.1.0` declares the same `1..20` boundary. The generator
  hashes canonical LF text so reproduction is independent of Windows checkout
  line endings.

### Room 23 model revision and correction rebuild
- Added immutable model-revision metadata plus revision-scoped exercise-local
  state/history and proxy-transfer history. Existing Room 22 posterior rows
  remain numerically unchanged and are assigned the legacy revision key by the
  `22 -> 23` migration; the migration does not run analytical code.
- The corrected model uses revision key `strength-revision-3.0.0` and model
  version `strength-performance-model-3.0.0`. The ordered global factor schema
  remains `2.0.0` because its dimensions, ordering, and interpretation did not
  change.
- Startup creates a `BUILDING` corrected revision, replays completed dates in
  chronological order using revision-scoped deterministic event identifiers,
  and atomically promotes it to `ACTIVE` only after every event is processed.
  The prior active revision is retained as `SUPERSEDED`.
- Active analysis reads are revision-scoped. Global posterior history,
  evidence, curve state, exercise-local state, and proxy-transfer history from
  another revision cannot leak into the corrected summary.
- Re-running the correction or resuming after processing completed but before
  activation reuses existing events and history rather than duplicating them.
- Focused event/revision tests and `compileDebugAndroidTestKotlin` pass. The
  Room `22 -> 23` migration source preserves a representative legacy event
  byte-for-byte while creating empty correction tables; runtime migration
  execution still requires an attached emulator or device.

### Backup schema 6
- Incremented the restore CSV schema from 5 to 6 without removing any existing
  posterior row type. Added `strength_model_revision`,
  `strength_exercise_performance_state`,
  `strength_exercise_performance_history`, and
  `strength_proxy_transfer_history`.
- The existing field codec now writes version 2 payloads while accepting
  version 1 payloads. A schema 5 event without `revisionKey` is assigned only
  to the legacy revision during decoding; parsing does not fabricate corrected
  rows.
- Restore preserves exact ACTIVE and SUPERSEDED revision metadata, immutable
  local history, proxy vectors/checksums, curve state, global state, and local
  current state. Exact duplicates are skipped and conflicting immutable rows
  fail closed.
- A complete compatible corrected revision is restored without recomputation.
  A backup without corrected revision rows schedules exactly one
  `MODEL_CORRECTION_REBUILD_0_5_0_3` through the normal background
  coordinator.
- Focused `StrengthPosteriorBackupRestoreTest` and
  `RecordCsvBackupRestoreTest` pass with tasks rerun. Coverage includes exact
  repository export/import, ACTIVE and SUPERSEDED metadata, schema 5 v1 event
  compatibility, old-backup correction scheduling, deterministic vector
  validation, duplicate idempotency, and conflict rejection.

### Active-revision analysis UI
- Strength analysis summaries now read only the ACTIVE compatible revision.
  Legacy and SUPERSEDED posterior rows remain stored for audit but do not leak
  into the current capability cards.
- The capability card distinguishes direct 1RM, known-RPE probabilistic
  observations, strong nRM, shared proxy innovations, and failures. It also
  identifies the active revision, RIR policy, model version, and curve version.
- Expanded session detail reports the exercise-local prior, session likelihood,
  local innovation, local posterior, and whether reviewed shared-factor proxy
  transfer was applied. The UI explicitly states that proxy absolute kilograms
  are never converted into target-exercise kilograms.
- The laboratory card exposes revision provenance, local-state and applied-
  proxy counts, target-specific proxy violations, numerical grid diagnostics,
  and unsupported-repetition evidence without changing the user-facing
  performance estimate.
- Focused `PersistentStrengthPerformanceSummaryTest`,
  `AnalysisPersistentStrengthPerformanceUiTest`, and
  `compileDebugKotlin` pass.

### Canonical protocol governance
- Updated the existing `STRENGTH-PROXY-PERFORMANCE` canonical document to
  protocol `3.0.0`; no duplicate strength-performance protocol was created.
- Documented the discrete RPE/RIR probability policy, lower/upper censoring,
  15-node same-session Gauss-Hermite integration, 1,025-point scalar grid,
  exercise-local posterior, and shared-only proxy innovation equations.
- Registered model/revision `3.0.0`, unchanged factor schema `2.0.0`, target
  registry `1.1.0`, proxy registry/metadata `2.0.0`, RIR policy `1.0.0`,
  scalar grid `1.0.0`, curve assets `2.0.0`, Room `23`, correction rebuild,
  and backup schema `6`.
- Kept the protocol status `EXPERIMENTAL`: RPE/RIR masses, sparse proxy
  loadings, transfer coefficients, and process noise remain reviewed product
  policies rather than user-calibrated research parameters.

### v0.5.0.3 final verification and release
- App identity changed from `0.5.0.2 / 500002` to
  `0.5.0.3 / 500003`; Room remains at the newly migrated version `23`.
- Focused RPE/RIR, session likelihood, scalar grid, exercise-local posterior,
  shared proxy, global posterior, revision integration, backup, summary, and
  Compose UI tests passed with tasks rerun.
- Full `:app:testDebugUnitTest` passed: 1,043 tests, 0 failures, 0 errors,
  0 skipped. `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`,
  and `:app:assembleDebug` passed.
- Curve generation reproduced 3 profiles with SHA-256
  `5984112271b8abdc1870b59c786431f23547c6f4a97ab70b33134a1689706c0d`.
  Protocol validation passed for 7 families and 30 protocols.
- Debug APK was generated at 46,647,944 bytes with SHA-256
  `8d1e173d71151d68785e0b97fb44abda7e5a21a98920312b7252c088cb814413`.
- No Android device or emulator was attached, so the Room `22 -> 23`
  instrumentation migration could not run; its Android-test source compiled.
- Implementation commits before the release commit:
  `47f0dae`, `ae2d5e4`, `69501c9`, `0115a29`, `c68faab`, `47ac7d3`,
  `3184084`, `d3f2a79`, `aedf260`, `46ebd5e`.
- Main push, annotated `v0.5.0.3` tag, and GitHub Actions are pending until the
  final release commit is verified. The six user-owned `outputs/*` files remain
  untouched and unstaged.

## v0.5.0.4 persistent strength derived-state correction

### Baseline
- Started from `origin/main` commit
  `0f8840a2f2eca9b40907d5f3f12f60b028b81145`, tagged `v0.5.0.3`.
- Confirmed app identity `0.5.0.3 / 500003`, Room version `23`, revision
  `strength-revision-3.0.0`, model `strength-performance-model-3.0.0`, RIR
  policy `strength-rpe-rir-policy-1.0.0`, and curve assets
  `repetition-curve-assets-2.0.0`.
- Work continues on `codex/strength-derived-reset-v05004`.
- Six existing user-owned `outputs/*` modifications are preserved and will
  remain untouched and unstaged.

### Scope
- Replace the legacy-active correction fallback with a one-time reset of only
  persistent strength derived tables followed by a chronological replay from
  raw completed workouts.
- Keep the v0.5.0.3 Bayesian model, RPE/RIR likelihood, repetition curves,
  exercise-local posterior, and shared-only proxy calculation unchanged.
- Make summary reads require the compatible current revision and expose
  rebuilding or rebuild-failed state instead of stale legacy values.

### Implemented lifecycle
- Added derived-state compatibility boundary
  `strength-derived-state-0.5.0.4`. A compatible current ACTIVE revision is
  reused without replay; if its completion marker is missing, only the marker
  is restored.
- An incompatible revision or explicit raw-input change clears only the nine
  persistent strength derived tables, inserts only current revision
  `strength-revision-3.0.0` as `BUILDING`, and replays completed workout dates
  chronologically.
- The current revision becomes `ACTIVE` and marker
  `strength_derived_reset_rebuild_0_5_0_4_complete` is written only after every
  generated event is `PROCESSED`.
- A failed rebuild leaves current revision `FAILED`, exposes a typed
  `REBUILD_FAILED` status, never restores legacy authority, and retries from a
  clean derived state on the next startup.
- Normal record mutation no longer depends on successful rebuild. After a
  compatible current revision is active, each newly completed session appends
  one event while previous same-revision history remains unchanged.
- Backup restore always restores raw rows first, marks the derived state for
  rebuild, discards restored strength-derived authority, and regenerates the
  current revision from the restored raw history.

### Strict summary and UI
- Active lookup now requires the exact current revision key and validates its
  model/registry/RIR/curve/derived-state fingerprint plus ACTIVE status.
- Rebuilding and rebuild-failed summaries contain no target values or history.
  The analysis and Lab cards display the required Korean status message and,
  on failure, a concise diagnostic code without rendering stale charts.
- `legacy()` now creates only a `SUPERSEDED` compatibility fixture. Production
  code has no path that creates or selects a legacy ACTIVE revision.

### Focused regression coverage
- A two-date incline-dumbbell fixture proves raw entries/sets remain byte/value
  equivalent while representative legacy derived rows are removed and rebuilt
  as 2 current events, 2 target-history rows, 1 local state with 2
  observations, and 1 applied shared-only proxy-transfer row.
- A compatible ACTIVE fixture with a missing completion marker proves only the
  marker is restored; event and history rows remain byte/value equivalent.
- A later completed workout appends one event and preserves prior history.
- A forced rebuild failure exposes no legacy target summary, preserves raw
  workout rows, leaves the completion marker absent, and succeeds on a later
  retry.
- Focused `StrengthPosteriorEventIntegrationTest` and
  `PersistentStrengthPerformanceSummaryTest`: 17 tests passed after correcting
  two fixture-only assumptions; no production model defect was found.

### Release
- App identity updated to `0.5.0.4 / 500004`; Room remains `23` with no schema
  change.
- Canonical protocol document updated in place; protocol registry count is
  unchanged. Added `docs/v0.5.0.4_release_notes.md`.
- `:app:testDebugUnitTest --tests "*StrengthPosteriorEventIntegrationTest*"
  --tests "*PersistentStrengthPerformanceSummaryTest*"` passed: 17 tests.
- `:app:compileDebugKotlin`, `:app:assembleDebug`, and `git diff --check`
  passed. No full unit suite, connected instrumentation, or CI inspection was
  performed, as required by this scoped correction.
- Debug APK:
  `app/build/outputs/apk/debug/app-debug.apk`, 46,647,956 bytes, SHA-256
  `0be668d51f2e62b39ffd1969bc87d5bcd5e5ce60f75e80db1eb13d62c432d0ae`.
- Commits, main push, and annotated tag are pending.

## v0.5.0.5 strength posterior comparison UI

### Baseline and scope
- Started from `origin/main` commit
  `bfbc694ce36165962db4258b03a09fba19434315` on
  `feature/strength-comparison-ui`.
- App identity was `0.5.0.4 / 500004`; Room was and remains `23`.
- Preserved all six user-owned `outputs/*` modifications unstaged.
- Scope is read-only strength presentation. Posterior, RPE/RIR, proxy,
  repetition-curve, persistence, rebuild and raw workout behavior are unchanged.

### Implementation
- Commit `68f1b7eedb07f890901dc4fe4ac5118c18217b3c`
  (`feat(strength-ui): add posterior comparison modes`) removes
  `MainLiftE1rmCard`, `mainLiftE1rmSpec` and the main-screen legacy Epley card.
- Added saveable `LEVEL`/`GROWTH_RATE`, ordered multi-target selection and a
  focused target for detailed rows.
- Added fixed target-key colors, multiple 80% interval bands, direct
  target-scale hollow observation markers, union date domains and a zero
  growth reference line.
- Growth uses adjacent persisted medians for the same target. The first point
  is null; proxy local kg is never plotted on a target axis.
- Removed Epley series generation from `StrengthAndMuscleMetricSeriesBuilder`.
  Lab compatibility metric IDs now receive the last persisted posterior median
  in each week and display posterior labels.
- Unrelated Epley calculations used by strength index, fatigue intensity,
  program weight suggestion, exercise analysis and the legacy proxy experiment
  were audited and intentionally left unchanged.

### Validation
- Focused comparison UI/chart tests: 8 passed.
- Focused Lab registry/builder and legacy proxy decoupling tests: passed.
- `:app:compileDebugKotlin`: passed.
- Final `:app:compileDebugKotlin` and `:app:assembleDebug` passed.
- Debug APK:
  `app/build/outputs/apk/debug/app-debug.apk`, 46,680,724 bytes, SHA-256
  `b2ba4dbd94b2f21b0b31c5f5c22f87e49182966dc491eef0fa8ae1257231aa63`.
- Protocol validation passed for 7 families and 30 protocols.
- Documentation commit and feature-branch push are pending.
- Full unit tests and the standard Android Debug Build workflow are explicitly
  out of scope and were not run or inspected.

## v0.5.0.5 restore strength rebuild retry

- 복원 후 근력 posterior 재구축 실패가 실제 event 오류 대신
  `IllegalStateException`으로만 표시되던 경로를 수정했다.
- revision 실패 요약에 실패한 운동일, event 오류 코드와 메시지를
  전달한다.
- 근력 분석 화면에 `처음부터 재시도`와 접을 수 있는 `자세히`를
  추가했다.
- 재시도는 원시 운동 기록을 보존하고 strength derived state만
  초기화한 뒤 완료 세션을 날짜순으로 다시 처리한다.
- Room schema, posterior 계산식, registry, RPE/RIR, proxy와 raw workout
  records는 변경하지 않았다.
- Focused lifecycle, summary, Compose UI tests와
  `:app:compileDebugKotlin`이 통과했다.

## v0.5.0.5 complete training-program backup and restore

### Baseline and cause
- Started from clean `origin/main`
  `bfbc694ce36165962db4258b03a09fba19434315`.
- Previous identity was `0.5.0.4 / 500004`, Room `23`, restore CSV schema
  `6`.
- Existing backups preserved workout and analysis inputs but omitted current
  training-program definitions and deleted built-in-program state.
- Work used a separate clean worktree. User-owned `outputs/*` changes in the
  original workspace were not read, changed, staged, or copied.

### Program identity and persistence
- Added unique nonblank `TrainingProgram.stableKey` and Room schema `24`.
- Built-in programs use seed `program_key`; user and generated programs use
  persistent UUID keys. Replacement and rename preserve identity.
- Added `training_program_tombstones`. Production built-in deletion writes a
  tombstone in the same transaction; user-program deletion does not.
- Seeding now uses stable key, preserves modified built-ins, skips tombstones,
  and still inserts genuinely new seed keys.
- `23 -> 24` migration preserves programs/items and assigns deterministic
  `legacy_program_<id>` keys. A transactionally marked one-time repair promotes
  only a unique exact seed-graph match to its canonical key.

### CSV snapshot and restore
- Restore CSV schema is `7`; program backup schema is `1`.
- Added `program_snapshot`, `program`, `program_item` and
  `program_tombstone` rows to the existing CSV.
- New exports are complete deterministic snapshots and use exercise/program
  stable keys instead of local Room IDs.
- Marker-free legacy files restore existing data without touching program,
  item or tombstone tables. An explicit empty marker is authoritative and
  clears the current program graph.
- Parser validation rejects conflicting/future markers, duplicate or blank
  keys, orphan/invalid items, ambiguous order and contradictory tombstones.
- Import resolves every exercise stable key before destructive changes, then
  replaces the graph inside the same Room transaction. Failure rolls back all
  import mutations. Repeated import is idempotent.
- Workout entries, confirmed/planned sets and historical analysis inputs remain
  independent of program definitions.

### Tests and documentation
- Implementation commit:
  `48b137d351cb75736f7fbb23ebff4dc027353466`.
- Added `ProgramBackupRestoreTest` for the July 26 v6 legacy structure,
  semantic round-trip across different local IDs, idempotence, built-in
  tombstones, future seeds, modified built-ins, empty snapshots, rollback,
  one-time migration repair and UUID identity.
- Added Room `23 -> 24` instrumentation migration coverage and generated
  schema `24.json`.
- Added canonical `DATA-BACKUP-RESTORE` protocol, registry/index entries and
  `docs/v0.5.0.5_release_notes.md`.
- Focused program/legacy backup tests passed: 31 tests, including the restore
  schema compatibility assertion affected by schema `7`.
- `:app:compileDebugKotlin` and `:app:compileDebugAndroidTestKotlin` passed.
- `scripts/validate_protocol_docs.py` passed for 8 families and 31 protocols.
- `:app:assembleDebug` passed. APK size is `46,680,752` bytes and SHA-256 is
  `851458235dd55c93260fcff1a930c6b8d2c65286bc7227f5de3ac0925b4edb66`.
- Full `:app:testDebugUnitTest` ran 1,053 tests. One new restore-schema
  expectation was corrected and passed on focused rerun. Twelve pre-existing
  Windows CRLF tissue authority/hash failures and five pre-existing
  strength-derived restore expectation failures remain; no production tissue
  or strength behavior and no unrelated expectation was changed.
- `:app:lintDebug` remains blocked by the pre-existing API 27
  `android:windowLightNavigationBar` item in `values/themes.xml` with minSdk
  26. This release does not alter theme or minSdk behavior.
- No device/emulator was attached. Room `23 -> 24` instrumentation source
  compiled but could not execute.
- Release commit, main push, tag and CI are pending.

## v0.5.0.6 exercise stableKey canonicalization

### Baseline and cause
- Started from clean `origin/main`
  `19686fb8a61b95a855013508b30a73ddde20377c` on
  `codex/exercise-stablekey-canonicalization`.
- Previous identity was `0.5.0.5 / 500005`, Room `24`, restore CSV schema `7`,
  active built-in catalog `239`.
- Numeric exercise IDs, duplicate seed identities and first-error backup
  validation prevented one canonical identity and complete diagnostics.

### Workbook and catalog
- Read all six workbook sheets and generated
  `outputs/exercise_canonicalization_preflight.md/.csv` before applying decisions.
- Applied 26 decision groups: 13 merge groups, 6 rename/redefine-only decisions,
  2 split groups (7 source identities to 4 targets), 2 delete decisions and one
  delete/recreate decision.
- Final built-in/runtime/tissue exercise key sets are identical at `224`.
- Program seed contains `753` explicit canonical stableKey references.
- Added `33` exact import-only legacy mappings.
- Added deterministic catalog tooling and generated a 224-row canonical catalog
  plus the remaining-reference audit under `outputs/`.

### Identity and migration
- `Exercise.stableKey` is the Room primary key and sole app-level exercise
  identity. Workout/program item references now store indexed nonblank
  `exerciseStableKey`.
- Added non-destructive Room `24 -> 25` migration. Valid references are
  backfilled; ID 0, dangling, blank, deleted and ambiguous split rows remain
  diagnosable instead of being guessed or silently deleted.
- User-created UUID stableKeys survive rename. Normal runtime has no legacy
  name/fuzzy/contains fallback.
- Strength derived identity boundary is `strength-derived-state-0.5.0.6`;
  incompatible derived rows rebuild once from preserved raw workouts, then live
  completion events append incrementally.

### Backup, restore and diagnostics
- Restore CSV schema is `8`; exercise references contain canonical stableKey
  only.
- Added all-error preflight before destination open, deterministic manifest,
  count/hash validation, canonical restore planning, transaction rollback and
  post-restore validation.
- Added persistent transfer reports with stage/count/warning/error details and a
  latest-20 retention policy. Report tables are not exported.
- Added `최근 작업 상세 보기`, copy and diagnostic-file actions.

### Metadata invariants
- Tissue canonical exercise index/protocol is `224/224`; authority is `3224`
  rows over `223` mapped exercises with one intentional unresolved generic
  stretch.
- Workbook tissue actions are KEEP family `11`, REBUILD family `11` and
  SPLIT_RECALIBRATE `4`.
- The 77 load units, exposure formulas, recovery curves, priors, personal
  calibration and bounded COD C modifier values are unchanged.

### Validation and release
- Canonicalization, exact legacy import, backup integrity, restore, report
  persistence, metadata and tissue focused tests passed.
- Program generation focused tests passed.
- Full `:app:testDebugUnitTest` passed with 1,060 tests and zero failures.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`,
  `:app:assembleDebug` and `:app:validateConnectiveTissuePriorBaselines`
  passed.
- Protocol validation passed for 8 families and 32 protocols. Tissue
  publication integrity passed for 10 sources with zero blocking notices.
- The canonicalizer was rerun from the supplied workbook and produced
  byte-identical outputs: 224 exercises, 753 program items, 224 runtime rows,
  224 tissue identities and 33 legacy mappings.
- Generated prior drift/hash validation now normalizes checkout line endings;
  the same committed LF content validates after a Windows CRLF checkout.
- Debug APK:
  `app/build/outputs/apk/debug/app-debug.apk`, 47,138,007 bytes,
  SHA-256 `42153a5ea367ef631d495255c5d427e2c208de88d434e5f90a96390ad6398dde`.
- `:app:lintDebug` remains blocked by the pre-existing minSdk 26/API 27
  `android:windowLightNavigationBar` issue in unchanged `values/themes.xml`.
- No device/emulator was attached, so the compiled Room `24 -> 25`
  instrumentation migration test could not execute.
- Commits:
  - `47c21e937ed08c60752ec82f0e07eb0215bff10f` stableKey-only runtime/schema
  - `401ece4ca451b5303b3607bf8b3462b95f25a581` canonical catalog/metadata
  - `a4ec7c4ec4b389db89851150965dc6854673822b` regression tests
  - `2456cb3` canonical protocol documentation
- Main push, annotated `v0.5.0.6` tag and GitHub Actions are pending final
  execution.

## v0.5.0.7 platform-independent tissue prior generation

### Baseline and release correction
- Continued from v0.5.0.6 main commit
  `c825a4b941032b62c81b0860780fb5e6f0968efa`.
- Main and tag GitHub Actions runs `30366515766` and `30366540557` failed
  `TissuePriorBaselineGenerationTest` because Windows CRLF and Linux LF
  scenario/profile inputs produced different deterministic input checksums.
- The published `v0.5.0.6` tag was not moved or rewritten. The correction is
  released as `0.5.0.7 / 500007`.

### Root fix
- Commit `9722c87` normalizes scenario and prior-profile bytes in the same
  checksum path used by the generator.
- Added a direct LF/CRLF regression assertion for
  `deterministicPriorInputChecksum`.
- Regenerated the canonical/app-ready prior registry, manifest, report, and
  current protocol checksum references.
- Tissue formulas, mappings, recovery, prior values, Room schema, restore
  format, exercise catalog, workouts, programs, strength, OFI, and UI behavior
  are unchanged.

### Validation
- Focused prior generation/runtime/protocol tests: passed.
- `:app:validateConnectiveTissuePriorBaselines`: passed.
- Protocol documentation validation: 8 families and 32 protocols passed.
- Full `:app:testDebugUnitTest`: 1,060 tests passed with zero failures.
- `:app:compileDebugAndroidTestKotlin` and `:app:assembleDebug`: passed.
- Debug APK is 46,675,975 bytes with SHA-256
  `ff806be32e531d19b78d7e1cf58e0f8cbf76601d18bd43c3b474d79495d1d6e1`.
- Main push, annotated `v0.5.0.7` tag push, and GitHub Actions: pending.

## v0.5.0.8 legacy restore direct-mapping hotfix

### Baseline and cause
- Started from clean latest `origin/main`
  `102086c631fac584614be94d5e35c841cd3c6e57` (`v0.5.0.7`).
- Legacy import still marked four reviewed generic keys as equipment-ambiguous,
  aborting restore when the old backup had no equipment text.
- The deleted generic `ex_e3487166 / 원암 로우` Exercise definition also
  blocked restore instead of remaining absent from the canonical catalog.

### Changes
- Mapped `ex_d2bb7946` directly to `barbell_romanian_deadlift`.
- Mapped `ex_8380d7fe`, `ex_8e1b313e`, and `ex_66e8c8c2` directly to
  `half_kneeling_single_arm_dumbbell_press`.
- Removed `REQUIRE_EQUIPMENT_DISAMBIGUATION` from those four keys in both
  `exercise_legacy_import_map.csv` and its canonical generator.
- Added `DROP_DELETED_EXERCISE_WITH_WARNING` for `ex_e3487166`; only its
  legacy Exercise definition is skipped, with `LEGACY_DELETED_EXERCISE`.
- Added regression coverage for Exercise, WorkoutEntry and
  TrainingProgramItem canonicalization and deleted-definition warning behavior.
- Bumped the app to `0.5.0.8 / 500008`.

### Validation
- Initial targeted Gradle invocation stopped before test execution because the
  new worktree lacked `local.properties`.
- After copying the existing local Android SDK setting, the same targeted
  invocation passed:
  - `LegacyExerciseImportMapperTest`: 5 tests, zero failures.
  - `BackupRestoreImportBehaviorTest`: 12 tests, zero failures.
- Full `testDebugUnitTest`, tissue tests, program-generation tests, prior
  generation, protocol-wide validation and APK build were intentionally not
  run.
- Commit, main push and `v0.5.0.8` tag push: pending.

## v0.5.0.9 debug-build pipeline recovery

### Cause
- GitHub Actions runs `30374538072` and `30374566171` for v0.5.0.8 failed
  before Gradle because `DATA-EXERCISE-IDENTITY` declared protocol version
  `1.0.1` while the canonical registry still declared `1.0.0`.
- The document's audit marker also did not match the registry. Unit tests,
  APK assembly and artifact upload were consequently skipped.

### Changes
- Aligned the exercise identity registry, canonical document and protocol
  index to version `1.0.1` and audited commit
  `65844c8670b12dc78c424bc5cf76bb97892adbd3`.
- Registered the focused backup/restore behavior test and v0.5.0.8 release
  note as protocol anchors.
- Bumped the corrective release to `0.5.0.9 / 500009`; the v0.5.0.8 tag was
  not moved or rewritten.

### Validation
- Protocol validation passed: 8 families and 32 protocols.
- Full `:app:testDebugUnitTest` passed: 1,064 tests, zero failures.
- `:app:assembleDebug` passed and produced a 46,676,079-byte APK with SHA-256
  `281d1fa8155726a2a5cb1542e85bea4ab9ae2ef3d517c8d6b610f6f3ded6d38c`.
- Main/tag push and GitHub artifact verification: pending.

## v0.5.0.10 calendar OFI tint and exercise search

### Baseline and implementation
- Started from latest `origin/main`
  `a7e3b44a88f76f50a59e75dfb88f8db0930523e1` (`0.5.0.9 / 500009`).
- Implementation commit:
  `c2f30971e12849fbc18b7cb3ab97e12499707e23`.
- Reused canonical
  `DailyFatigueResult.state.overallFatigueIndex` through
  `DailyFatigueCalculator.calculateSeries`; no OFI formula, baseline,
  threshold, label or projected-fatigue behavior changed.

### Changes
- Added one visible-month OFI map, including historical months and canonical
  rest-day residual fatigue while clamping future ranges to today.
- Added continuous interpolation from each existing calendar base color to
  Material `errorContainer`, plus contrast-safe small text.
- Added one visible-month confirmed-record exercise search query across
  canonical and historical snapshot names.
- Added a 3.dp search-match border with precedence over the existing 1.dp
  today border. Search highlighting remains independent from OFI tint.
- Added focused presentation, Room query and analysis-range regression tests.
- Bumped the app to `0.5.0.10 / 500010` and OFI presentation protocol to
  `1.3.0`.

### Validation
- `:app:compileDebugKotlin`: passed.
- Focused `CalendarDayPresentationTest`, `WorkoutCalendarSearchTest` and
  `AnalysisSummaryServiceTest`: passed.
- Full `:app:testDebugUnitTest`: 1,075 tests, zero failures.
- `:app:assembleDebug`: passed; generated a 46,676,079-byte APK with SHA-256
  `d6d9bbfa0df611722d34dacd12c1a32807056b627e81d51aecdd753b55e68aad`.
- Protocol documentation validation: passed, 8 families and 32 protocols.
- Instrumentation tests were not run because `adb devices` reported no
  attached emulator or device.
- Final documentation commit, main push and CI: pending.

## v0.5.0.11 restored metadata preservation and manual plan prefill

### Baseline and cause
- Started from latest `origin/main`
  `b57582ec5296b006b6de237fbbd5d3ae7316cd6d` (`0.5.0.10 / 500010`).
- During restore, WorkoutSet exercise resolution reapplied built-in seed
  metadata to an Exercise that had already been restored by stableKey. This
  erased user-edited Exercise fields even when a runtime metadata override
  was present.
- Manual Record-screen exercise insertion always created a zero-value planned
  set instead of reusing the user's latest confirmed prescription.

### Implementation commits
- `f27463841c60384a0779a60ea92ed82d4d0e2c85`
  (`fix(backup): preserve exercise metadata overrides`)
  - Existing exact-stableKey exercises are now reused without mutation during
    set-row restore.
  - Added an actual `barbell_deadlift` seed regression proving user-edited
    target muscles and runtime override survive import, seed refresh and
    repeated import while workout identity remains intact.
- `4138e99256ac609cb14df94f763cef662e81c7cf`
  (`feat(record): prefill plans from last confirmed set`)
  - Added one deterministic DAO query for the latest confirmed set of the same
    stableKey at or before the target date.
  - Manual `addWorkoutEntry` copies only reps, weight and manual-weight mode
    into one fresh unconfirmed planned set.
  - Program, copy/move, restore and add-set flows were not changed.

### Regression coverage
- Restore coverage protects exact stableKey identity, user-edited built-in
  Exercise metadata, runtime override, repeated import and seed refresh.
- Record mutation coverage protects ordering, future/unconfirmed exclusion,
  rename and same-name separation, custom UUID exercises, no-history defaults,
  unchanged add-set behavior and exclusion of planned sets from fatigue and
  strength posterior evidence.

### Release state
- Version updated to `0.5.0.11 / 500011`.
- Focused backup, metadata, record mutation and strength-event suites passed:
  56 tests, zero failures.
- `:app:compileDebugKotlin` passed.
- Full `:app:testDebugUnitTest` passed: 1,084 tests, zero failures and zero
  errors.
- `:app:assembleDebug` passed; generated a 46,676,079-byte APK with SHA-256
  `484b3df656d9a5f853ea32108fa280a0a9fd09d3bb214631829395c7b76848cc`.
- Protocol documentation validation passed: 8 families and 32 protocols.
- Instrumentation tests were not run because `adb devices` reported no
  attached emulator or device.
- Documentation commit, main push, `v0.5.0.11` tag and GitHub Actions:
  pending.

## v0.5.0.12 record range programs and exact set prescriptions

### Baseline and cause
- Started from latest `origin/main`
  `a7ac160a42695ca82c1ad19c2b89655093a0db84`
  (`0.5.0.11 / 500011`).
- Scalar-only `TrainingProgramItem` rows could not preserve top/backoff,
  mixed-repetition or timed sets when a calendar range became a reusable
  program.
- Program Open rendered summary text rather than the existing exercise detail
  experience.

### Implementation
- Implementation commit:
  `e7d9317cf2ba618b8fadfcdcb772763a32618c09`.
- Added Room 26 `TrainingProgramItemSet` and one
  `ProgramSetPrescriptionResolver`; child rows are authoritative and existing
  scalar items remain readable.
- Added transactional inclusive record-range conversion with week 1 Monday
  anchoring, blank-gap preservation, duplicate-row preservation and no source
  mutation.
- Program application creates exact new planned/unconfirmed sets. Editing,
  validation and repair use the same canonical resolver.
- Backup format 9/program schema 2 round-trips the child graph through the
  existing repository export/import path while preserving schema 1 fallback.
- Program Open now uses compact read-only cards and the existing
  `ExerciseInfoDialog`.

### Files and tests
- New production file:
  `app/src/main/java/com/training/trackplanner/data/ProgramSetPrescription.kt`.
- New tests:
  `RecordRangeProgramServiceTest` and `ProgramRecordUiContractTest`.
- Extended `ProgramBackupRestoreTest`,
  `ProgramPlanServiceMappingTest` and `TrainingDatabaseMigrationTest`.
- Focused record-range, backup, mapping and UI-contract tests passed.
- `:app:compileDebugKotlin` and
  `:app:compileDebugAndroidTestKotlin` passed.
- Full `:app:testDebugUnitTest`: 1,090 tests passed.
- Focused Room 25-to-26 instrumentation migration: passed on `emulator-5554`.
- `:app:assembleDebug`: passed; APK 46,725,231 bytes, SHA-256
  `8857f8ecf4627fdd4c7677c05720291e5d1a6b62eb69a77086470b8e95216022`.
- Protocol validation: passed, 8 families and 32 protocols.
- `:app:lintDebug`: ran and failed on the pre-existing unchanged
  `themes.xml` API 27/minSdk 26 issue.
- Full historical migration class: five pre-existing fixture/schema failures;
  the new 25-to-26 migration method passes independently.
- v0.5.0.12 commits were pushed to `origin/main`; final SHA
  `7eaeccdacb8014fd9e5019dbe557b9f40040da51`. GitHub Android Debug Build
  run `30475434076` completed successfully and uploaded the debug APK.

## v0.5.0.13 exact saved-program application

### Baseline and cause
- Started from latest `origin/main`
  `7eaeccdacb8014fd9e5019dbe557b9f40040da51`
  (`0.5.0.12 / 500012`).
- Legacy scalar programs could receive a current-day `TrainingGateSnapshot`
  during application and silently lose exercises or sets, while child-set
  programs bypassed the adjustment.

### Implementation
- Implementation commit:
  `2369d91aaa80351193b20ccc2714d2be11edd3a2`.
- Removed the gate parameter from ViewModel, repository and service application
  APIs instead of retaining a nullable compatibility parameter.
- Removed application-only metadata resolution and
  `TodayProgramGateContext`.
- All saved items now use `ProgramSetPrescriptionResolver` and materialize
  every set exactly as unconfirmed workout plans.
- Existing fatigue/readiness analysis, `FatigueSlotPolicy`, generation
  constraints and warnings remain intact outside saved-program application.

### Regression coverage
- Legacy heavy-lower, high-impact, COD, overhead and upper-push items preserve
  exact scalar prescriptions.
- Today and future application produce equivalent prescriptions.
- Heterogeneous and timed child sets, order and unconfirmed state are preserved.
- Append/overwrite and confirmed-history behavior remain unchanged.
- Reflection coverage verifies no application layer accepts
  `TrainingGateSnapshot`.
- Room 26 and all backup/schema versions are unchanged.

### Validation
- Focused `RecordRangeProgramServiceTest` and `FatigueSlotPolicyTest`: passed.
- Full `:app:testDebugUnitTest`: 1,093 tests across 188 suites, zero failures,
  errors or skips.
- `:app:compileDebugKotlin`: passed.
- `:app:assembleDebug`: passed; APK 46,708,847 bytes, SHA-256
  `CA3AA8E18EB81F21F4B7EACAE9BA7B73A07BB5300090CBFA73BE7FA4812DB131`.
- `scripts/validate_protocol_docs.py`: passed, 8 families and 32 protocols.
- `:app:lintDebug`: ran and failed only on the pre-existing unchanged
  `app/src/main/res/values/themes.xml:5` API 27/minSdk 26 `NewApi` issue.
- Main push: pending.

## v0.5.0.14 localized metadata and program-result quality

### Baseline and cause

- Started from latest `origin/main`
  `efb617567cbfea0a36882e06770409b3b1799dc8`
  (`0.5.0.13 / 500013`).
- A corrupted Korean optimization sentence and raw `PROGRAM_...` diagnostics
  could reach the normal program completion UI.
- Metadata editor and information surfaces mixed readable Korean values with
  persisted uppercase canonical codes and became dense on narrow screens.

### Implementation

- Implementation commit:
  `8f78c99b11af14c2715a36532d83256e7ebfe4bf`.
- Added typed program notices; stable diagnostic action codes remain available
  in internal trace/warning structures and Android resources resolve user text.
- Added one field-aware metadata display catalogue with 1,107 Korean and 1,107
  English labels, multilingual search aliases, canonical-code callbacks and
  unknown-value preservation.
- Reworked metadata selectors, wrapping multi-select summaries, grouped exercise
  information, metadata copy and program-result notices.
- Added focused completeness, code-exposure, presentation-boundary and
  responsive Compose regression coverage.

### Compatibility

- Canonical persisted metadata values are unchanged.
- Room remains version 26.
- Backup manifest remains 9, restore CSV schema remains 8 and program backup
  schema remains 2.
- `app/schemas/` is unchanged.
- No analysis classifier, exercise stable key, program application or
  backup/restore behavior changed.

### Validation

- Focused program notice, catalogue, UI, editor, persistence, backup/restore
  and ProgramBuilder suite: passed.
- Full `:app:testDebugUnitTest`: 1,106 tests across 191 suites, zero failures,
  errors or skips.
- `:app:compileDebugKotlin` and `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed; APK 46,921,619 bytes, SHA-256
  `1A9CD131A781FF43AF9E1E577BC0B0026D2431FFC489E00B48FD27BF4EDAAB2A`.
- Protocol validation: passed, 8 families and 32 protocols.
- `:app:lintDebug`: after the intentional Korean-only base-resource exemption,
  failed only on the pre-existing unchanged
  `app/src/main/res/values/themes.xml:5` API 27/minSdk 26 `NewApi` issue
  (1 error, 37 warnings).
- Release commit, main push and GitHub Actions: pending.

## v0.5.0.15 startup migration hotfix

### Baseline and cause

- Started from `df8bd4a7b222794146a10d66496dd01b23427458`
  (`0.5.0.14 / 500014`).
- A test database upgrading through Room 24-to-25 closed the app at startup
  because the unresolved-exercise INSERT supplied 69 values for 67 columns.

### Implementation

- Corrected only the placeholder value list in
  `ExerciseStableKeyMigration.insertUnresolvedExercise`.
- Added field-alignment assertions to the existing 24-to-25 migration
  instrumentation test.
- Room remains version 26; exported schemas, backup formats, exercise mappings
  and user records are unchanged.

### Verification

- `:app:testDebugUnitTest`: 1,106 tests across 191 suites, zero failures,
  errors or skips.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed; APK 46,921,615 bytes, SHA-256
  `B3D87A5DF773895B019F53676302DFF2E6EA8073A178721AF4EB72DE1CEF4747`.
- Protocol validation: passed, 8 families and 32 protocols.
- The focused migration instrumentation run now passes the corrected INSERT and
  reaches a separate pre-existing exported-schema fixture mismatch for
  `workout_entries`.
- A patched APK was installed over the original crashing emulator database
  without clearing app data. After launch, `MainActivity` stayed resumed for
  more than 20 seconds, the process stayed alive, and the crash log was empty.
- Release commit, main push and GitHub Actions: pending.

## v0.5.0.16 metadata analysis contract Phase 0 and Phase 1

### Baseline and objective

- Started from latest `origin/main`
  `47f93eadaff64a49f6dc886a9319191c7388029c`
  (`0.5.0.15 / 500015`).
- Read and adopted
  `metadata_analysis_contract_and_migration_plan_ko.md` as the canonical
  design.
- Scope is limited to current-behavior audit, typed stableKey relations,
  built-in baseline generation, and shadow parity. Production cutover is
  explicitly deferred.

### Phase 0

- Added `tools/generate_metadata_analysis_contract_audit.ps1`.
- Generated a 102-row metadata field usage/disposition matrix in CSV and
  Markdown.
- Generated a 292-row legacy parsing/inference inventory in CSV and Markdown.
- Documented the baseline fixture policy, program production-path distinction,
  rollback boundary, and known cutover gaps.

### Phase 1

- Added typed multi-membership models for analysis capability, canonical five
  OFI axes and purpose-specific groups, program slots/roles/groups, muscle
  contributions, badminton transfer/qualities, and support relations.
- Added `AnalysisContractRepository` and the immutable
  `ANALYSIS_CONTRACT_BASELINE_V1` asset: 9,781 relation rows for all 224
  built-in stableKeys.
- Added exact connective-tissue capability coverage from the existing reviewed
  224-key RCV catalog without copying or changing tissue coefficients.
- Added `UserExerciseAnalysisContractProjector`; no user row is migrated or
  persisted, and missing OFI/muscle/program/tissue relationships remain
  `INCOMPLETE`.
- Added structured shadow diffing, a 307-row program-generation golden,
  relation identity/cardinality guards, and a source gate that forbids semantic
  name/stableKey/delimiter inference in the new package.

### Compatibility

- Existing production calculators and UI remain on the old authoritative path.
- OFI, program, muscle, badminton, connective-tissue, protocol, threshold,
  label, and exercise identity behavior is unchanged.
- Room remains 26. Backup format remains 9, restore CSV schema remains 8, and
  program backup schema remains 2.
- No production Kotlin caller was switched to the contract repository.
- Existing unrelated `outputs/*` work remains untouched and uncommitted.

### Commits

- `639330b`: `docs(metadata): freeze analysis contracts and parity policy`
- `f73386e`: `feat(metadata): add typed stableKey analysis relationships`
- `0cf9784`: `test(metadata): add shadow parity and coverage gates`
- Release commit: pending.

### Validation

- Focused contract plus runtime metadata, OFI, program, muscle, badminton, and
  backup tests: passed.
- `:app:testDebugUnitTest`: 1,111 tests across 193 suites; zero failures,
  errors, or skips.
- `:app:compileDebugKotlin` and `:app:compileDebugAndroidTestKotlin`: passed.
- Current Room `25 -> 26` migration: passed on Pixel 8 API 35 emulator.
- Full historical migration suite: five pre-existing fixture failures remain;
  no Room migration or schema was changed by this release.
- Protocol validation: passed, 8 families and 33 protocols.
- `:app:assembleDebug`: passed; APK 47,036,306 bytes, SHA-256
  `22AF1D24AFA1F94297D68ED8544B7E55EDCCD2EFA80B898CB1435A6B397950C3`.
- `:app:lintDebug`: one pre-existing `themes.xml:5` API 27/minSdk 26 `NewApi`
  error and 37 warnings.
- Release commits, main push, tag, and GitHub Actions: pending.

## v0.5.0.17 metadata fixed-property strategy v2.1 audit

### Baseline and scope

- Started from latest `origin/main`
  `7b5423208e22525ec765002591052b4b4b3bfb87`
  (`0.5.0.16 / 500016`).
- Adopted the revised fixed-property strategy v2.1 as documentation and audit
  guardrails only. No production analyzer, service, UI, ProgramBuilder, Room,
  backup, restore, or schema behavior changed.
- Split current storage treatment from eventual replacement strategy and kept
  `progressMetricType` outside target canonical exercise metadata as
  `LEGACY_COMPATIBILITY_READONLY` with target relation `NONE`.

### Deterministic audit artifacts

- Field-usage/disposition matrix: 102 rows.
- Broader parsing/inference inventory: 499 rows.
- Consumer-specific legacy-to-target mapping matrix: 1,254 rows.
- `progressMetricType` compatibility inventory: 86 rows across 38 Kotlin files
  and 68 enclosing symbols: 41 production consumers, 27 test consumers, 6 UI
  consumers, 2 backup/restore consumers, 1 parser consumer, and 35 writers.
- Reviewed migration issue ledger: 20 issues: 14
  `CURRENT_BUG_PRESERVED`, 4 `STRUCTURAL_AMBIGUITY`, and 2
  `MISSING_AUTHORITY`; 16 high and 4 medium severity.
- The high-risk preserved paths include SeedData movement/family/muscle/role/
  transfer fallbacks, broad legacy OFI fatigue-category inference, name-based
  program slot and loaded-strength inference, muscle contribution fallback,
  badminton/balance relation inference, and strength proxy fallback. They were
  inventoried, not corrected.

### Immutable boundaries

- `analysis_contract_baseline_v1.csv` remains byte-for-byte unchanged:
  SHA-256
  `6B0CBDEC60A38FCAFA1AA957BD8335EF9D3930175CF6E723E1A9D8265F384E52`,
  1,092,904 bytes, 9,781 relation rows, and 224 stableKeys.
- `AnalysisContractAssetLoader.kt` remains SHA-256
  `7D6762652BADC3A240DD53719A63C873DCA1E50E84A47A3A58087CA10A05FC85`.
- `AnalysisContractModels.kt` remains SHA-256
  `835E15E87ECABA9B1FEDE4514F8E845584FF688AFCB8E76BF60B03A0BA01413E`.
- `AnalysisContractShadowParity.kt` remains SHA-256
  `672FF99DA41415E309E093DA19C6D175FA9D157A8349F10A18E33E2B55610BEB`.
- `UserExerciseAnalysisContractProjector.kt` remains SHA-256
  `82CD167EE83C74952AB8953B1BAFE82F74CF753AFA1007E455A0A28740318510`.
- Room remains 26, backup format 9, restore CSV schema 8, and program backup
  schema 2.

### Commits

- `67198df`: `docs(metadata): adopt fixed-property strategy v2.1`
- `d341b64`: `audit(metadata): add legacy mapping and issue ledger`
- `c6c7066`: `test(metadata): guard compatibility and heuristic provenance`
- Release commit and main push: pending.

### Verification

- Deterministic metadata audit gate: passed, including repeat-generation hash
  equality, mapping coverage, compatibility completeness, issue links, and
  immutable source hashes.
- Protocol validation: passed, 8 families and 33 protocols.
- Focused `*AnalysisContract*` unit tests: passed.
- Full `:app:testDebugUnitTest`: 1,116 tests across 194 suites; zero failures,
  errors, or skips.
- `:app:compileDebugKotlin` and `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed; APK 47,036,306 bytes, SHA-256
  `014741BA3C002B745987C068E2A43A54633C4BCD84AE7BFD67840CDFF099E88D`.
- `:app:lintDebug`: failed only on the pre-existing unchanged
  `app/src/main/res/values/themes.xml:5` API 27/minSdk 26 `NewApi` issue
  (1 error, 37 warnings).

### Follow-up

- The next recommended task is only the separately approved Kotlin provenance
  model extension. Production analyzer cutover and scientific or taxonomy
  correction remain outside this release.

## v0.5.0.18 metadata strategy v2.2 Phase 2A audit

### Baseline and scope

- Started from latest `origin/main`
  `bd6407c79f9854c6788bdca162d6b520d79e77cd`
  (`0.5.0.17 / 500017`).
- Adopted the supplied fixed-property strategy v2.2 and performed Phase 2A
  only: documentation, deterministic audit generation, generated evidence, and
  tests.
- No production Kotlin, immutable baseline, Room, backup/restore, analysis,
  ProgramBuilder, or UI behavior changed. Existing unrelated `outputs/*` files
  remained untouched and uncommitted.

### Semantic review

- Generated 3,632 exact consumer file/symbol mapping rows from 102 storage/field
  rows and 499 parsing/inference discovery rows.
- Corrected `defaultRestSeconds` to `ExerciseProgramTimingProfile`, retained
  `activityKind` and `progressMetricType` as non-metadata compatibility with
  target `NONE`, and split `analysisEligibility` into consumer-specific
  destinations.
- Mapping status counts: 44 `AUTO_CANDIDATE`, 105
  `SEMANTICALLY_REVIEWED`, 3,483 `UNRESOLVED`, and 0 `APPROVED`.
- The exact unresolved consumer decisions are retained in the mapping matrix
  and semantic-review CSV. They were not guessed or promoted.

### StableKey impact evidence

- Reclassified the former 20 issue rows as implementation risk paths.
- Evaluated all 20 paths against all 224 built-in stableKeys: 4,480 unique
  path/key rows.
- Results: 1,437 fallback-triggered, 224 valid heuristic, 224 structural
  ambiguity, 989 missing authority, 1,344 unobservable without production
  change, 1,699 not triggered, 0 user-exercise-only, and 0 confirmed errors.
- The confirmed-error report is separate and empty because no independent
  authority plus observable mismatch proved a classification error.

### Timing and immutable boundaries

- Added a test-only current-production timing oracle for minute bands,
  warm-up, setup, execution, fixed default rest, set reduction, current
  exclusion handling, candidate shortage, and 3-through-7-day schedules.
- Timing/schedule oracle SHA-256:
  `45601660EA8189A5ED39D6EB1786900E6205B9EA6B787A1FED2F5C100A1CBD77`.
- `analysis_contract_baseline_v1.csv` remains SHA-256
  `6B0CBDEC60A38FCAFA1AA957BD8335EF9D3930175CF6E723E1A9D8265F384E52`,
  1,092,904 bytes, 9,781 rows, and 224 stableKeys.
- Four production contract Kotlin hashes remain unchanged. Room remains 26,
  backup format 9, restore CSV schema 8, and program backup schema 2.

### Commits

- `3acf799`: `docs(metadata): adopt fixed-property strategy v2.2`
- `888850e`: `audit(metadata): review semantic mappings and stablekey impact`
- `8e21251`: `test(metadata): guard timing parity and confirmed-error evidence`
- Release commit and main push: pending.

### Verification

- Deterministic audit gate: passed across two generations of 16 artifacts.
- Focused AnalysisContract/timing/prescription tests: 21 passed.
- Protocol validation: passed, 8 families and 33 protocols.
- Full unit tests: 1,120 tests across 195 suites; zero failures, errors, or
  skips.
- `compileDebugKotlin`, `compileDebugAndroidTestKotlin`, and `assembleDebug`:
  passed.
- APK: 47,036,306 bytes; SHA-256
  `D4B0211242DCAC2E090BD8FCEFBA374427811E072594DD9584A00351A21EEAF5`.
- `lintDebug`: failed on the pre-existing unchanged `themes.xml:5` API
  27/minSdk 26 `NewApi` issue; 1 error and 37 warnings.

### Follow-up

- Recommended next task: separately approved evidence review for the 989
  missing-authority rows, prioritized by high-impact seed and strength-proxy
  paths. Do not automatically proceed to provenance-model expansion or
  production cutover.

## v0.5.0.19 metadata strategy v2.3 Phase 2A.1

### Baseline and protected state

- Started from latest `origin/main` `40615fab9c7ff892b0e48dd5a244eeb77e7cf2ee` (`0.5.0.18 / 500018`).
- Preserved six pre-existing modified `outputs/*` files exactly as found; they remain excluded from all task staging and commits.
- Kept `AnalysisContractModels.kt`, `AnalysisContractAssetLoader.kt`, `AnalysisContractShadowParity.kt`, and `UserExerciseAnalysisContractProjector.kt` byte-for-byte frozen.

### Approved semantic corrections

- Restored 26 explicit legacy `trainingRole` rows from the canonical seed by exact stableKey; unlisted exercises receive no role and name/category inference is not used.
- Marked `familyId` `DERIVED_NONCANONICAL`, `loadProfile` `LEGACY_COMPOSITE_TO_BE_DECOMPOSED`, and blank `sportTransferDirect` authoritative `NONE` in the target audit model.
- Preserved the current name-based direct-transfer fallback in `SeedData` because changing production sport-transfer results is outside Phase 2A.1. The closed-world rule is the approved target contract for a separately reviewed cutover.
- Added deterministic training-role, family, load-profile, taxonomy-decision, and corrected risk-impact artifacts.

### Strength-proxy prior and product decision

- Added isolated `StrengthProxyPriorRegistry` models and versioned assets for five targets and 24 exact stableKey relations. No production strength output consumes them.
- Non-direct rows are provisional temporary priors with broad uncertainty and mandatory later research review. Legacy coefficients seed specificity only and are not kilogram slopes.
- Product-owner decision: `MILITARY_PRESS` uses `ex_32219f7a` (`오버헤드 프레스`) as a standing strict barbell overhead press without intentional knee or hip drive. Push press and jerk variants require separate stableKeys. Existing records under this key are treated as the canonical movement.
- Future user state remains the separate, unimplemented `UserStrengthProxyPosterior`; shared observations must not be counted twice across targets.

### Taxonomy preflight and documentation

- Added a 94-concept decision matrix covering all 102 current field/storage rows and an 86-row explicit Level-1 Korean/English reference-registry draft.
- All reference rows are `DRAFT / REVIEW_REQUIRED`; no underscore auto-translation, production display change, Room change, or stableKey change occurred.
- Updated metadata strategy v2.3, metadata contract protocol 1.3.0, strength protocol 3.0.2, protocol registry/index, seed report, program parity report, and release notes.

### Verification

- Focused metadata, prior, audit, frozen-analysis, and program timing/builder parity tests: passed.
- Deterministic metadata audit passed with 102 field rows, 501 parsing/inference rows, 3,633 mapping rows, 20 risk paths, 4,480 stableKey impact rows, and 0 confirmed metadata errors.
- Protocol validation passed for 8 families and 33 protocols.
- Full unit tests passed: 1,130 tests across 196 suites; zero failures, errors, or skips.
- `compileDebugKotlin`, `compileDebugAndroidTestKotlin`, and `assembleDebug` passed.
- Debug APK: 47,055,663 bytes; SHA-256 `C6691066A1696579FF4186FE215A10371DCE19529EED89B9E3078D7D55D271F9`.

### Commits and publication

- `f41594f`: `fix(metadata): restore approved legacy semantic boundaries`.
- `bd832ed`: `feat(metadata): add isolated strength proxy prior registry`.
- `69a3624`: `docs(metadata): publish Phase 2A.1 taxonomy preflight`.
- Release commit: `chore(release): bump version to 0.5.0.19` (this release commit).
- Main push, `v0.5.0.19` tag, and CI verification follow the release commit; the final task report records their actual remote state.

### Follow-up

- Review and approve the Level-1 Korean registry, then decide purpose-specific Phase 2B program and analysis relations.
- Research and replace provisional strength-proxy priors without changing relation identity or connecting them to production until a separate approved task.

## v0.5.0.20 CI portability follow-up

- GitHub Actions run `30789606827` exposed a platform-dependent test hash: Windows checked out the frozen CSV assets with CRLF while Linux checked them out with LF.
- Production code and both frozen strength assets remain unchanged. `StrengthProxyPriorRegistryTest` now hashes canonical LF text so the same semantic asset content is guarded on both platforms.
- The focused `StrengthProxyPriorRegistryTest` passed locally after the correction.
- The already-pushed `v0.5.0.19` tag was not moved or rewritten. This follow-up uses `0.5.0.20 / 500020` and is tagged only after the corrected main HEAD passes GitHub Actions.

## v0.5.0.21 TrainingRole / ProgramSlotCapability split

### Baseline and protected files

- Started from `origin/main` `cc0f156451b35c26a68edffb8b4c2df8e4421e58` in an isolated worktree.
- The original workspace's six pre-existing modified `outputs/*` files were not
  reset, overwritten, staged, or committed.

### Semantic split

- Reused `docs/audits/training_role_whitelist_reconstruction.csv` as the exact
  26-row authority.
- Added independent typed `TrainingRole` and `ProgramSlotCapability` relation
  systems and exact stableKey loaders.
- Migrated all 26 placement rows mechanically. TrainingRole has 19
  evidence-supported rows; ACCESSORY 5 and SPEED_REACTIVE 2 remain absent and
  `REVIEW_REQUIRED` rather than inferred.
- Removed the mixed production Exercise/seed/editor/analysis field and
  `FatigueTrainingRole`.

### Runtime, Room, and backup

- Advanced ProgramBuilder candidate assembly and role checks consume
  ProgramSlotCapability; TrainingRole does not grant placement.
- Non-program consumers use existing movement category, movement pattern,
  compound type, and dedicated analysis metadata.
- Room 26 -> 27 adds normalized relation tables and preserves workout/program
  graph IDs and rows without destructive migration.
- Backup format 10 / restore schema 9 export normalized relation codes. Old
  `training_role` remains import-only and is decomposed before persistence.

### Artifacts and documentation

- Added the two canonical relation CSVs and the complete closeout package under
  `outputs/training_program_role_split_closeout/`, including the 10-sheet human
  review workbook.
- Updated the program slot, metadata contract, backup protocol, registry,
  protocol index, release notes, and translation-readiness registry.

### Verification

- Focused relation/backup tests: passed.
- Focused ProgramBuilder and directly affected analysis tests: passed.
- Frozen analysis contract baseline parity: passed without changing the frozen
  production contract or baseline asset.
- Full unit tests: 1,136 passed, 0 failed.
- `compileDebugKotlin`: passed.
- `compileDebugAndroidTestKotlin`: passed.
- Workbook reopen, required-sheet, formula-error, and visual render checks:
  passed.
- Deterministic closeout validation: PASS 50, REVIEW_REQUIRED 1, FAIL 0.
- Protocol validator: passed for 8 families and 33 protocols.
- Push, CI, and tag are recorded in the final task report after publication.

### Deferred sequence

1. Muscle consistency.
2. Joint/tendon/ligament consistency.
3. OFI/fatigue/recovery consistency.
4. Full Korean metadata registry.
5. Remaining badminton legacy dependency replacement.
6. Full ProgramBuilder metadata and policy review.

## v0.5.0.22 canonical metadata workbook authority cutover

### Baseline and isolation

- Started from `origin/main` commit
  `233d0fe84e85a9a4e44f9b9ed4c88a6dc77ee3ec` in an isolated worktree on
  `codex/metadata-workbook-authority`.
- Preserved the original workspace and its six modified `outputs/*` files;
  none is reset, overwritten, staged, or included in this task.
- Application version moves from `0.5.0.21 / 500021` to
  `0.5.0.22 / 500022`. Room remains schema 27.

### Workbook authority and deterministic export

- Added `docs/metadata_authority/WhatYouGottaDo_metadata_authority_v1.xlsx` as
  the sole human-editable bundled metadata source.
- Added pinned Python validation/export tooling and deterministic check mode.
  The generated `canonical_v1` manifest records workbook SHA-256, file hashes,
  row counts, primary keys, and export scopes without timestamps.
- The workbook has 257 identities: 241 selectable and 16 history-only. It adds
  explicit program timing and complete exercise bootstrap sheets.
- `21_CONFLICT_REPORT` records `NOT_ADJUDICATED`; this release does not claim
  full relationship correctness. Research drafts are not runtime assets.

### Approved decisions

- Separated `identityDecisionStatus` from `mappingConfidence` for
  `ex_bd072cd` and `single_leg_rdl` without inventing confidence.
- Kept all 16 history-only identities readable but inactive and non-selectable.
- Scoped generic single-leg RDL/calf slot relations to history and assigned
  active slots only to the approved concrete variants.
- Reclassified `ex_8824026f` from plyometric to `STRENGTH` plus
  `ACCESSORY_SLOT` with approved provenance.
- Materialized the exact old effective `defaultRestSeconds` for all 241
  selectable identities without changing generated prescription values.

### Runtime cutover and compatibility

- Added `CanonicalExerciseMetadataRepository` as the strict typed bundled
  metadata entry point. Invalid manifests, hashes, row counts, enums, joins, or
  history/selectability boundaries fail closed.
- `SeedData`, runtime metadata loading, role/capability loading, ProgramBuilder
  candidate identity, and repository bootstrap now delegate to canonical
  assets. `ExerciseMetadataMapper` remains only in explicit legacy/import and
  parity paths, never as a normal bundled fallback.
- Canonical lineage and protected scientific metadata cannot be replaced by
  an ordinary persisted override. Existing user-editable runtime fields such
  as program slot and custom exercise behavior remain preserved.
- Existing history-only workout/program references remain readable. New seed
  programs containing an unresolved or history-only item are skipped whole.
  No generic stableKey is inferred or rewritten to an equipment variant.
- Room schema 27, backup format 10, restore schema 9, workout history, custom
  exercises, saved programs, IDs, and reviewed tissue runtime assets remain.

### Parity and validation

- Whole-catalog parity covers the previous 224 identities. Allowed differences
  are limited to the approved history planning gate, role/slot transfers,
  `ex_8824026f` correction, and materialized timing.
- Program golden row count and structure are unchanged; 89 rows change only
  `exerciseStableKey` because approved concrete variants replace generic
  candidate identities. Slot order, prescription, sets, reps, load, duration,
  rest, and week structure are unchanged.
- Workbook schema/formula/reopen validation passed for all 30 sheets. The
  final authority SHA-256 is
  `892b23a1fd9220f18a005f893b32f1046ca15670eb6a2d0196b53d38c77ecadd`.
- Deterministic export and `--check` passed for 17 generated metadata files;
  all 5 Python exporter tests passed.
- Focused canonical loader/resolver, seed/restore, ProgramBuilder, analysis
  contract, and tissue parity suites passed after the final cutover fixes.
- Full `:app:testDebugUnitTest` passed: 1,144 tests, 0 failures.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug` passed. The debug APK is 47,384,543 bytes with SHA-256
  `53586ee2d4530854110101bdaa68ffa04ed6070e043ca6b45500262614843ee5`.
- Protocol validation passed: 8 families and 33 protocols.
- Commit and current-branch push are pending the final diff review; no release
  tag is created for this branch cutover.

### Deferred and rollback

- Full relationship correctness adjudication, research-draft activation, and
  deferred review rows remain out of production.
- Rollback is the previous application commit and asset path. No Room rollback
  or data rewrite is required because this release has no schema migration and
  no history stableKey rewrite.

## 2026-08-05 - v0.5.0.23 Korean metadata display authority

### Baseline and incident fix

- Baseline: `f0d18cf894c54e8a77c5912d39f08c658686c037` on
  `codex/metadata-workbook-authority`; app 0.5.0.22, Room 27.
- Android Studio cold launch exposed invalid foreign-key targets left by Room
  table-rebuild migrations. Commit
  `e81bfaa256c8c517b28500d04e09dfefda186eb4` points temporary child tables at
  the final parent names. Focused 24->25 and 26->27 migration tests passed, and
  the upgraded emulator database stayed running without `AndroidRuntime` crash.

### Display authority

- Added workbook sheet `30_METADATA_DISPLAY_LABELS` with 1,819 unique rows:
  1,683 `PRODUCTION` and 136 `SEARCH_ONLY` compatibility rows.
- Added independent production inventory
  `docs/metadata_authority/metadata_display_inventory.csv`.
- Added deterministic display CSV, Korean XML, English XML, and display-resource
  manifest generation. The old independently maintained XML generator was
  removed.
- Expanded `MetadataDisplayCatalogue` to all inventoried namespaces and to
  Korean/English aliases plus canonical-code search.
- Routed exercise list/detail/info, filters, metadata editor, plan item,
  connective-tissue, and OFI metadata display through typed lookups.
- The exact product-owner label `e1RM` is preserved. `REVIEW_REQUIRED=0`,
  unresolved=0, and raw UI exposure moved from 376 inventory rows to 0.

### Verification

- Python metadata-authority suite: 6 passed.
- Deterministic exporter `--check`: passed.
- `:app:compileDebugKotlin`: passed.
- `MetadataDisplayCatalogueTest`: passed, including every production row,
  official/common alias search, representative namespaces, and exact `e1RM`.
- Full `:app:testDebugUnitTest`: 1,149 passed after updating three connective-
  tissue UI expectations to the new typed display label path.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Protocol validation: 8 families and 33 protocols passed.
- Workbook SHA-256:
  `d5f1afb383506cdf6d2f8021002cd468eb122973e46bdc4f1e8837e0086cfbe0`.
- Debug APK: 47,700,912 bytes; SHA-256
  `f821f1652cfddcd06f1d6c54d1ba34f3c043dbe1d44da2705a28faff3a7b33a3`.
- Display-authority commit and current-branch push remain pending final diff
  review. No release tag is created for this branch task.
- Added path-scoped LF attributes for generated canonical CSV/JSON and display
  XML resources so byte-level authority hashes remain deterministic on Windows.

### Invariants and rollback

- No canonical code, relation, formula, calculation, backup value, user data,
  ProgramBuilder policy, or Room schema version changed.
- Revert workbook, generated display resources, catalogue/UI routing, and docs
  together. No persistence migration or user-data rewrite is required.

## 2026-08-06 - v0.5.0.24 self-contained exercise backup and restore

### Baseline

- Started from Korean metadata display commit
  `7fb03e06408091a00b68b2f1aea4026bb198f1df` on isolated branch
  `codex/self-contained-backup-restore`.
- Preserved its ancestors `e81bfaa256c8c517b28500d04e09dfefda186eb4`
  and `f0d18cf894c54e8a77c5912d39f08c658686c037`.
- Baseline app 0.5.0.23, backup format 10, restore schema 9, Room 27.

### Changes

- Added `ExerciseMetadataBackupContract` with a typed 109-field policy registry
  and explicit-empty snapshots.
- Export now reads effective persisted metadata and exact normalized relations.
- Restore preflight classifies current, history-only, custom, backup-historical,
  explicitly mapped legacy, and minimal-stub identities before one transaction.
- Current built-ins keep current canonical names; represented editable metadata
  wins. Unknown keys remain inactive history, and custom keys remain exact.
- Relation domains replace exactly. Runtime overrides remain durable through
  seed refresh and repository/database reopen.
- Added immutable optional workout-entry source identity and Room 27 -> 28
  migration so repeated imports are idempotent without collapsing legitimate
  identical-looking entries.
- Added format 11/schema 10 backward-compatible parsing and precise preflight
  contradiction diagnostics.

### Verification

- Focused backup/restore selection: 56 passed in the final full run, including six new self-contained
  round-trip, history, idempotence, explicit-empty, and rollback tests.
- Registry count contract: passed (2/4/95/4/4, total 109).
- First full unit run found two contract-boundary failures. Added the new
  compatibility consumer to its static inventory and classified
  `recoveryDecayProfile` as a current-canonical protected field while retaining
  it in historical snapshots. Focused regression tests then passed.
- Final `:app:testDebugUnitTest`: 1,157 tests across 200 suites, zero failures,
  errors, or skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Room 27 -> 28 migration instrumentation: 1 passed on the Pixel 8 AVD.
- Protocol validation: 8 families and 33 protocols passed.
- Authority workbook validation, deterministic asset check, and six Python
  metadata-authority tests passed.
- Debug APK: 47,766,440 bytes; SHA-256
  `A70C0E1E7276E98208F62E01FB42ECC5D0E4943EC5FD018488DFC8D210F5A366`.
- Commit, main integration, push, and remote verification: pending final closeout.

## 2026-08-09 - v0.5.0.25 explicit metadata overrides and safe restore

### Baseline and audit

- Started from `6e6f9fbedd1c121398afd3a92c9dd7217b6d4a6a` on the dedicated
  `codex/explicit-metadata-overrides-and-safe-restore` branch.
- Baseline was app 0.5.0.24 / 500024, Room 28, backup format 11, and restore
  schema 10. The audit is recorded in
  `docs/audits/explicit_metadata_override_and_safe_restore_baseline.md`.
- The audit covered metadata writes/restores, identity paths, numeric IDs,
  WorkoutEntry dependents, backup domains, `backupSourceId`, and `app_meta`.
- Six pre-existing modified `outputs/*` files were hash-recorded, preserved,
  and excluded from path-specific staging.

### Phase A - field and revision contracts

- Commit `8e63aa9` added the authoritative 109-field registry, display routing,
  deterministic CSV/JSON contracts, separate semantic/display projections,
  and a deterministic revision manifest.
- Current projection revisions are semantic
  `3d2b2c343f82463d00bf5d453e019526924e296402ce0e6f731a3cf3379b966d`
  and display
  `c9644919ecfdc6ff0a4dfcff3c59e7aaad2c39bd00226e7da8c91000684e2b4f`.

### Phase B - explicit authority and effective state

- Commit `518f184` added `exercise_metadata_user_overrides`, DAO/index/FK
  contracts, Room 28 -> 29 migration, semantic-revision reconciliation,
  explicit-empty persistence, dirty-field editor writes, and reset behavior.
- Current built-ins now resolve from current canonical seed plus explicit user
  overrides plus independent user state. Old runtime/snapshot differences do
  not create override authority.
- Workout source lineage and immutable source IDs are generated and enforced at
  persistence boundaries without changing workout semantics.

### Phase C - format 12 safe selectable restore

- Commit `b44088c` added backup format 12 / restore schema 11 capability and
  complete represented user-state and explicit-override rows.
- Restore asks exactly two new questions: workout overlap mode, then projected
  active exercise-list mode. The final dialog is confirmation, not another
  selectable restore domain.
- Preflight, reference projection, graph mapping, and fingerprint calculation
  are read-only. The fingerprint is revalidated at transaction start; failures
  roll back all user-domain writes.
- Backup-scoped numeric IDs only resolve graph edges. Parent-linked smash rows
  follow replaced workouts while independent same-date records remain.

### Phase D - release closeout

- Version is 0.5.0.25 / 500025. The generated
  `app_meta_portability_classification.csv` classifies 13 exact/pattern/default
  entries as `LOCAL_INFRASTRUCTURE_STATE`; no current `app_meta` key is portable
  user state.
- Canonical protocols, field/parsing audits, metadata authority README, protocol
  registry, and release notes were updated without changing calculations.
- Raw parser/identity exception messages are no longer rendered in the restore
  dialog. Malformed input and stale preflight use Android resources; stale
  fingerprint failure carries `RESTORE_PREFLIGHT_STALE` in the internal report.
- Final confirmation uses resource-backed metadata-reset, retained-reference,
  custom-definition, same-source divergence, and out-of-scope notes.
- Static production UI audit found five direct `Exercise.name` rendering
  expressions: three in `CommonUi.kt` and two in
  `RuntimeMetadataExerciseEditorDialog.kt`; all are intentional exercise names,
  not metadata code labels.

### Verification status

- Generated registry artifacts regenerated deterministically; stale check passed.
- `SafeBackupRestoreTest`: 12 passed.
- `BackupRestoreDialogUiTest`: 6 passed.
- `BackupAppMetaPolicyTest`: 2 passed.
- Focused Phase C backup selection: 58 passed before the Phase C checkpoint.
- Full `:app:testDebugUnitTest`: 1,193 passed, zero failures.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- The first connected run exposed four pre-existing migration fixture defects:
  Room 17/18/21/23 fixtures named the future `exerciseStableKey` column even
  though those historical schemas store numeric `exerciseId`. Only those test
  fixtures were corrected; no production migration changed.
- Final `connectedDebugAndroidTest`: passed on the Pixel 8 AVD. The connected
  XML reported 25 tests, one skipped, zero failures, and zero errors.
- Metadata-authority workbook validation and deterministic export/stale checks:
  passed. Python metadata-authority suite: 6 passed.
- Protocol validation: 8 families and 33 protocols passed.
- Field-display CSV SHA-256:
  `A930E68D631A5B161188228E4F447B48516641B5F62BB92915DF4270BA4BDCD9`.
- Field-display Android asset SHA-256:
  `FC6F86C067EDA052173A72B1F9D7005128441872B8E861713A215740478645C6`.
- Revision manifest SHA-256:
  `0CDBDA0D3AAE1C7CFC0939C2D3E6882CEDA23BC40E8E840293A8F0F91B99994C`.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 47,912,689 bytes,
  SHA-256
  `8DD208E1149F7FBB359B482B10D0FB3E63FDD87A6003D7E9E108D2AF17B3841C`.
- Phase D checkpoint, main fast-forward integration, and main push remain the
  final Git steps. No release tag is required by this task.

## 2026-08-09 - v0.5.0.26 metadata field routing localization Phase 1

### Baseline and cleanup

- Started from `dbe8c11f2d4b25e8f9dae50bf01d746896b27eb1`, app
  `0.5.0.25` / `500025`, Room 29, backup format 12, and restore schema 11.
- Used branch `codex/metadata-field-routing-localization-v05026`; no separate
  worktree was needed.
- Deleted only the six previously preserved generated quality outputs in
  cleanup commit `86c29c9`; no other `outputs/*` path was removed.

### Phase A - audit and contract repair

- Commit `3ff4bbe` repaired authoritative display domains and
  valueKind/localizationMode routing, added three explicit hybrid fields, kept
  `archivedAt` semantic but non-display, regenerated contracts, and added the
  deterministic source/coverage audit.
- Semantic revision remained
  `3d2b2c343f82463d00bf5d453e019526924e296402ce0e6f731a3cf3379b966d`;
  display revision became
  `f7248bd18f29a504cb44fada456f33481a5b1228942f0915d6a6043b846ab915`.

### Phase B - fieldKey routing boundary

- Commit `f5ad924` added `MetadataTranslator` as a thin registry-driven facade
  over the existing `MetadataDisplayCatalogue` content and alias authority.
- Token, token-set, exact hybrid/passthrough, ordinary text, typed numeric,
  elapsed duration, boolean, exercise-reference, and non-display routes are
  covered without persisting localized values.

### Phase C - production UI integration

- Commit `28f4034` migrated metadata editor/copy, exercise picker/list/detail,
  exercise filter, and program category UI to fieldKey routing without layout
  changes.
- Editor callbacks retain canonical single and token-set values. Arbitrary
  hybrid text remains unchanged and existing Korean/English search aliases are
  still supplied by the catalogue.
- Production raw-code-prone direct routing paths fell from 70 to 0. Reachable
  Korean production coverage is 1683/1683 with 136 expected search-only pairs.
- Focused translator/catalogue/registry/Compose tests passed (28 tests) and
  `:app:compileDebugKotlin` passed.

### Phase D - release closeout

- Added failing release gates for missing reachable Korean labels, invalid
  display domains, invalid localization modes, orphan production rows, stale
  coverage, and reintroduced direct UI routing.
- Updated the existing metadata-analysis and quiet-presentation protocols,
  metadata authority README, generated audit, registry, and release notes.
- Version target is `0.5.0.26` / `500026`; Room 29, backup 12, restore 11,
  semantic metadata, persistence, analysis, and ProgramBuilder remain unchanged.
- Safe unknown-token presentation exposed a tissue child-label boundary error:
  load-unit identifiers had been sent to the unrelated tissue-code catalogue.
  The UI now uses the mapper's reviewed load-unit name. Tissue calculations,
  state classification, recovery, and baselines were not changed.
- Focused translator/catalogue/registry/Compose coverage passed (29 tests), and
  the metadata authority/routing Python suite passed (8 tests).
- Final `:app:testDebugUnitTest` passed with 1,204 tests and zero failures.
  An earlier run's stale Robolectric window-pointer failures disappeared after
  a fresh no-daemon rerun of the affected classes; the final full suite passed.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug` passed.
- `:app:connectedDebugAndroidTest` passed on `emulator-5554`: 25 tests,
  one skipped, zero failures, and zero errors.
- Metadata authority, deterministic export/stale checks, coverage validation,
  and protocol validation passed. The protocol registry contains 8 families
  and 33 protocols.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 47,914,145 bytes,
  SHA-256
  `ead6817b83d802766d328d2b8e20eb284820146d81354b5d24718d6a077a4d42`.
- Final Phase D commit, main integration, tag, push, and CI confirmation remain
  the release Git steps.

## 2026-08-09 - Local outdated-document cleanup

- Started from `5eecdac1d3dc87fe5a8982221b891345a8794710` on
  `codex/remove-outdated-documents` after stopping the localization task.
- Removed 225 tracked Markdown documents that were historical release notes,
  superseded designs, handoffs, phase notes, or unused generated reports.
- Preserved the canonical protocol library, current metadata authority,
  current-version release/audit material, current contract-test inputs, and
  every supporting document registered by the current protocol registry.
- Removed the stale legacy-document inventory and its index link. Historical
  files remain recoverable from Git history.
- Protocol validation passed for 8 families and 33 protocols; no application,
  Room, asset, test, or version files changed.

## 2026-08-10 - v0.5.0.27 Korean/English runtime localization

### Preserved baseline

- Started from origin/main `5eecdac1d3dc87fe5a8982221b891345a8794710`
  and retained local cleanup commit
  `ad4fbf378cb4032b3d2291faeb0946a7ec2bd1b3` plus the earlier localization
  audit checkpoint. The 225 intentionally deleted obsolete Markdown files were
  not restored.
- Effective pre-release invariants are Room 29, backup format 12, restore
  schema 11, and unchanged semantic/display metadata revisions.

### Implementation checkpoints

- `9178bb1`: imported the approved workbook and deterministic runtime assets.
- `608ce49`: added AppCompat locale persistence, supported-locale config, and
  the Home `한국어` / `English` selector. Empty override still follows system.
- `6d0cd68`: routed built-in/history exercise names and connective-tissue
  education by stable identity; custom names remain unchanged.
- `ed3b265`: completed exact/dynamic UI routing, contextual units/plurals,
  active-locale dates and accessibility, and zero-leak deterministic audits.

### Coverage and boundaries

- Authority: 612 UI rows, 257 exercise names, 1,834 metadata rows, and 92
  tissue education entities. All 241 active plus 16 history-only exercise names
  have English presentation; current-baseline `CHECK_REQUIRED` and unexplained
  English-mode Korean leak counts are both zero.
- Runtime localization is presentation-only. No Room, backup, restore,
  stableKey, canonical metadata, ProgramBuilder, OFI, strength, badminton,
  tissue, or user-record behavior changed.

### Verification status

- Localization generation and audit deterministic checks: passed.
- Localization Python tests: 5 passed.
- Focused locale, presentation, chart temporal/accessibility, metadata, tissue,
  and daily check-in tests: passed.
- The initial full unit run exposed 28 stale test contracts after English became
  the default under an English Robolectric environment. Eight Korean-copy test
  classes now declare `qualifiers = "ko"`; the program source contract checks
  the resource identifier, and the tissue navigation assertion compares
  educational display names. No production behavior changed for these fixes.
- Final `:app:testDebugUnitTest`: 1,211 tests passed, zero failures.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- `:app:connectedDebugAndroidTest`: 25 tests, one skipped, zero failures, and
  zero errors on the Pixel 8 AVD.
- Localization authority and audit stale checks passed; five localization
  Python tests passed. The UI inventory was regenerated only for shifted source
  line positions.
- Metadata workbook validation, canonical export stale check, display-routing
  audit, and eight metadata-authority Python tests passed.
- Protocol validation passed for 8 families and 34 protocols.
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, 51,093,378 bytes,
  SHA-256
  `654140487A4C4C46BCCED6F586608934869901F3C4918504C46DB8EA5573FCA7`.
- The 225-document cleanup remains in branch ancestry and no deleted obsolete
  document was restored. Main integration, release tag, push, and CI
  confirmation remain the final Git steps.

## 2026-08-10 - v0.5.0.28 production localization correctness

### Baseline and scope

- Started from origin/main and `v0.5.0.27` at
  `b7fafda997ac5ae3d8b9e569cfd17a0d6e09e19a`.
- Kept Room 29, backup format 12, restore schema 11, stable identities,
  metadata, user data, ProgramBuilder, and every analysis calculation frozen.
- Preserved the untracked `app/outputs/` directory and did not restore deleted
  obsolete documents.

### Implementation

- Commit `793b2d7824260930866ecab05069b4d6b559d869` routes calendar labels by
  date semantics, all 257 built-in descriptions and 12 seeded names by stable
  identity, and reported coaching output by message code.
- Approved performance/fatigue terminology and UI-role casing replaced bad
  generic translations. Key-lift chips use intrinsic width in a horizontally
  scrollable row so `Barbell Deadlift` remains complete.
- Custom exercise descriptions and user-created program names remain exact
  passthrough content.
- The localization audit now covers runtime presentation origins and reports
  `APPROVED_LOCALIZED_PRESENTATION`, `CODEX_GENERATED_ENGLISH`,
  `USER_CONTENT_PASSTHROUGH`, `CANONICAL_NON_DISPLAY`, `INTERNAL_DEBUG`, and
  `UNEXPLAINED_PRODUCTION_LEAK` separately. Unexplained leaks remain zero.

### Failure classes recorded

1. Date semantics cannot use fragment translation.
2. Built-in asset prose is localization coverage.
3. Exercise descriptions require stable identity.
4. Seeded program names require stable identity.
5. Dynamic analysis messages require semantic codes.
6. Statistical labels require metric/model identity.
7. Exact source-text matching is insufficient for generated messages.
8. Generic translation cannot override approved contextual terms.
9. English casing depends on UI role.
10. Localization QA includes narrow-screen layout.
11. Leak audits must inspect runtime paths.

### Technical detail classification

- Persistent-strength lifecycle status, observation counts, rebuild/correction
  mode, provenance, and numerical diagnostics are
  `USER_FACING_TECHNICAL_DETAIL`; they remain available behind the existing
  expandable analysis detail with localized labels.
- Log and exception-only material remains `INTERNAL_DEBUG`; no reviewed
  user-facing technical field was removed.

### Verification

- Approved workbook hash remained
  `0CA2D8D01B603499D8509CC6E6E00BA027818B1F693D4B2978BF642C0F7DFE3A`.
- Localization generator/audit Python suite: 5 passed.
- Focused localization, Compose presentation, current-performance, and
  coaching analyzer suite: 30 passed.
- `:app:compileDebugKotlin`: passed.
- Metadata authority and display-routing Python suite: 8 passed.
- Protocol validation: 8 families and 34 protocols passed.
- Full `:app:testDebugUnitTest`: 1,218 tests, zero failures and zero skipped.
- `:app:compileDebugAndroidTestKotlin` and `:app:assembleDebug`: passed.
- `:app:connectedDebugAndroidTest`: passed on the Pixel 8 AVD; one migration
  case was skipped and no test failed.
- Debug APK: 51,303,390 bytes, SHA-256
  `12D8B8E632659F024431659647C0EF81504C9BCDEECF1CE9D34214CEF17EC6A9`.
- Main push, `v0.5.0.28` tag, and CI confirmation remain the release Git steps.

## 2026-08-10 - v0.5.0.29 time-series execution correction

### Baseline and audit

- Started from latest `origin/main` and `v0.5.0.28` at
  `06658924c1324323afdd0aaad603f019e8f81193`.
- Baseline identity: version `0.5.0.28` / `500028`, Room 29, backup format 12,
  restore schema 11, protocol registry 8 families / 34 protocols.
- The visible call graph was `AnalysisScreen -> LAGGED_LAB ->
  LaggedTimeSeriesAnalysisContent -> Compose onClick ->
  LegacyTimeSeriesAnalyzer -> alignment -> automatic variable selection ->
  lag/horizon selection -> compatibility estimator/shock -> result`.
- The analyzer ran synchronously on the Compose/main thread. There was no job
  owner, background dispatcher, cancellation, stale token, running state, or
  typed separation between statistical unavailability and runtime failure.
- Strict PHASE A was not consumed by the visible route. PHASE B-E remain future
  contracts; no strict estimator was implemented or weakened in this release.

### Implementation commits

- `13c30fd`: added typed preflight, execution states, failure taxonomy,
  background service, one-job coordinator, cancellation, duplicate suppression,
  stale-result protection, and deterministic performance diagnostics.
- `af43ab2`: moved visible execution ownership to `TrainingViewModel` and made
  Compose render preflight/running/success/unavailable/failed states. User copy
  now says `탐색적 시차 분석` and does not claim causal or strict Bayesian output.
- `e252f50`: added Compose lifecycle regression tests and source guards against
  heavy time-series execution or unmanaged concurrency in analysis UI files.
- `5f2540d`: localized all new states, regenerated canonical localization
  artifacts, and chunked the generated exact-text map to avoid the JVM
  initializer size limit while preserving one runtime lookup map.
- `48e74d4`: corrected static percentage resource generation so literal `80%`
  does not render as `80%%`, while formatted dynamic percentages keep their
  required escaping. The UI harness now fixes its locale and scroll context.

### Preserved scientific and persistence boundaries

- No missing week is filled and no missing value becomes zero.
- Compatibility transformation, estimator, lag/horizon, shock, and numeric
  outputs remain governed by the existing implementation and golden tests.
- Strict PHASE A keeps its 32-week contiguous diagnostic, fail-closed required
  series policy, lifecycle identity, row planning, scaling, and response-scale
  contracts. There is no strict-to-legacy fallback.
- Room 29, backup format 12, restore schema 11, metadata, fatigue, ProgramBuilder,
  tissue, strength posterior, stable keys, and user data are unchanged.

### Verification to date

- First Gradle command: `gradlew.bat --version`, Gradle 9.3.0 / Android Studio
  JBR 21.0.10.
- Focused time-series suite: 93 tests, zero failures, including strict PHASE A,
  legacy numeric regression, preflight, coordinator, stale/cancellation, and UI.
- `AnalysisTimeSeriesUiTest`: 7 tests passed for blocked, running, request click,
  success, unavailable, failure/retry, large text, and dark theme.
- Time-series numeric source scanner passed.
- Localization Python authority/audit suite: 7 tests passed; unexplained English
  and production leaks are both zero.
- Focused Kotlin localization tests and `:app:compileDebugKotlin` passed.
- Focused `*TimeSeries*`: 93 tests, zero failures. Focused `*Analysis*Ui*`: 34
  tests, zero failures.
- Full `:app:testDebugUnitTest`: 1,241 tests, zero failures and zero skipped.
- `:app:compileDebugAndroidTestKotlin` and `:app:assembleDebug` passed.
- Protocol validation passed for 8 families and 34 protocols.
- No connected device/emulator was available, so connected instrumentation was
  not run. JVM Compose UI coverage passed.
- Debug APK: 51,383,446 bytes, SHA-256
  `6FA80D0E1A319FE05709BDAECEF0EB765B16BE452FB8CF1AA1A7835119D1EC38`.
- Final push, release tag, and CI confirmation are pending the release commit.
- Untracked `app/outputs/` remains untouched and excluded from every commit.

## 2026-08-11 - v0.5.0.30 adaptive UI and English runtime localization hotfix

### Baseline and scope

- Started from latest `origin/main` / v0.5.0.29 at
  `705a37e625e86219e98ae7fcac82ee109b2dd6a6` on
  `codex/adaptive-ui-and-english-localization-hotfix`.
- Verified all seven v0.5.0.29 time-series commits in ancestry and preserved the
  ViewModel/coordinator/background-service execution boundary.
- Kept Room 29, backup format 12, restore schema 11, both metadata revisions,
  strict PHASE A/future PHASE B-E, and all scientific calculations unchanged.

### Commits and implementation

- `8ba392d` `fix(ui): wrap localized controls adaptively`: replaced fixed
  profile, exercise and record control rows with whole-item wrapping and added
  narrow/large-font Compose bounds coverage.
- `45fc91f` `fix(charts): thin temporal labels by measured width`: measured
  actual labels and thinned only visual ticks; all points, bars, dates, gaps and
  accessibility descriptions remain complete.
- `ee62896` `fix(localization): close remaining English runtime leaks`:
  localized nested semantic values and operation stages, corrected `초` and
  `휴${}` authority translations, added `Unhide`, regenerated canonical
  outputs, and restored cross-platform deterministic line endings.
- Release closeout updates protocol versions, app identity and this worklog.

### Validation

- Focused adaptive, temporal, localization, TimeSeries and Analysis UI suites:
  passed.
- Localization authority generation/stale checks and audit: passed; zero
  unexplained production and English-mode Hangul leaks; 8 Python tests passed.
- Full `:app:testDebugUnitTest`: 1,255 tests passed.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- `:app:connectedDebugAndroidTest`: passed on `emulator-5554`,
  `Medium_Phone(AVD)` Android 17, with one environment-gated migration skip and
  zero failures.
- Protocol validation passed for 8 families and 34 protocols; the time-series
  numeric source boundary scan passed.
- Final debug APK is 51,385,174 bytes with SHA-256
  `A3AD8183222E8B35321BDBDB12265A530374BE498DECB3DC22631A9F28A1972E`.
- `app/outputs/` was not staged, modified, or committed.

## 2026-08-11 - v0.5.0.31 English exercise and profile label hotfix

### Baseline and cause

- Started from latest `origin/main` at
  `2b0b183e2a1ac11015e3d566a1018620de90f623`, version `0.5.0.30 / 500030`.
- English exercise cards still rendered Korean legacy `category/detail/mode`
  values, and initial-profile slider titles were localized only after a number
  had been appended, so exact approved translations could not match.

### Changes

- Built-in exercise-list summaries use the localized canonical category,
  equipment, and a display-only recording-method label derived without
  changing stored mode data.
- Built-in exercise-detail summaries use localized canonical primary and
  secondary muscle codes.
- Custom exercise free text and Korean presentation remain unchanged.
- Recovery slider titles are localized before the current numeric value is
  appended.
- App identity moved to `0.5.0.31 / 500031`.

### Validation

- Focused `LocalizedPresentationUiTest` and `InitialProfileDialogTest`: passed.
- Focused `AnalysisContractAuditArtifactsTest`: passed after confirming the UI
  does not add a consumer of compatibility-only `progressMetricType`.
- `:app:compileDebugKotlin`: passed.
- `:app:compileDebugAndroidTestKotlin`: passed.
- Full `:app:testDebugUnitTest`: 1,255 tests passed with zero failures.
- `:app:assembleDebug`: passed.
- Debug APK: 51,389,238 bytes, SHA-256
  `FDAA7D5E6D2FF49B277C812B38DAAB319A4F90CB231183C2D105D0ECB7EA02A8`.
- Room 29, backup format 12, restore schema 11, scientific calculations,
  ProgramBuilder, metadata identity, and user data remain unchanged.
- `app/outputs/` was not staged, modified, or committed.

## 2026-08-12 - v0.5.0.32 canonical metadata normalization

### Baseline and scope

- Started from latest `origin/main` at
  `8c9849ee49b89692fa79929aee4d7572f72a7512`, version
  `0.5.0.31 / 500031`.
- Baseline contracts were Room 29, backup format 12, restore schema 11 and
  program backup 2.
- Audited 257 identities: 241 selectable canonical identities and 16
  history-only identities.
- Reused the existing metadata authority workbook, canonical relation model,
  analysis-contract audit pipeline and protocol registry. No duplicate owner,
  Room field, backup field or replacement scalar taxonomy was introduced.

### Existing-owner and forceType audit

- The existing-owner audit classified 26 reviewed concepts:
  `REUSE_EXISTING_EXACTLY` 11, `KEEP_AS_COMPATIBILITY_ONLY` 9,
  `KEEP_AS_CANONICAL_METADATA` 4 and `DECOMPOSE_EXISTING_OWNER` 2.
  `NEW_OWNER_REQUIRED` is zero.
- The complete 20-token forceType union contains 12 current canonical tokens
  (`PUSH`, `PULL`, `LOWER_BODY`, `MIXED`, `STRENGTH`, `HYPERTROPHY`, `POWER`,
  `PLYOMETRIC`, `DECELERATION_DIRECT`, `ANTI_ROTATION`, `MOTOR_CONTROL`,
  `LOW_LOAD`) and 8 current noncanonical runtime compatibility tokens
  (`ACCELERATE`, `BRACE`, `CARRY`, `DECELERATE`, `HINGE`, `LAND`, `ROTATE`,
  `SQUAT`). Dead/unknown tokens are zero.
- Plane, laterality, muscle relations and fatigue/load metadata remain valid
  intrinsic facts. They no longer independently create canonical badminton
  transfer meaning.

### Canonical normalization

- Decomposed all 11 former `TRUNK_BRACE` relations. Final relation counts are
  `AXIAL_BRACING` 10, `ANTI_ROTATION` 5, `ANTI_LATERAL_FLEXION` 2,
  `ANTI_EXTENSION` 4 and `DYNAMIC_TRUNK_STABILIZATION` 3; three reviewed
  exercises carry multiple trunk-control relations and canonical
  `TRUNK_BRACE` is zero.
- Canonical badminton transfer now derives only from explicit badminton
  type/target/physical-quality authority. Generic plane, laterality, muscle,
  fatigue and broad role/category inference was removed from the canonical
  path and retained only in the isolated historical/user-created audit path.
- `TRUNK_ROTATION`, `AXIAL_BRACING` and `ANTI_ROTATION` remain separate.
  Intrinsic anti-rotation is not sufficient by itself to create badminton
  anti-rotation transfer.
- Badminton `fatigueCost`, OFI, readiness, fatigue, connective tissue,
  ProgramBuilder, strength analysis, CRUD, stableKeys, Room and backup/restore
  contracts are unchanged.

### Audit and parity results

- Information preservation, 262 rows: `LOSSLESS` 5,
  `LOSSLESS_WITH_EXISTING_OWNER_EXTENSION` 21,
  `INTENTIONAL_OBSOLETE_INFORMATION_REMOVED` 236, `INFORMATION_LOSS` 0,
  `SEMANTIC_EXPANSION` 0 and `AMBIGUOUS` 0.
- Shadow parity, 241 rows: `PARITY_EXACT` 5,
  `PARITY_INTENTIONAL_CORRECTION` 236, `PARITY_STRUCTURAL_ONLY` 0,
  `CANONICAL_GAP` 0, `INFORMATION_LOSS` 0 and `AMBIGUOUS` 0.
- Every parity row preserves fatigue cost, OFI signals, ProgramBuilder
  classification and strength-analysis classification.
- Regenerated existing canonical authority exports, localization display
  resources, metadata field/compatibility audits and protocol indexes.

### Validation

- Metadata analysis-contract generation and deterministic two-run gate:
  passed with 101 fields, 4,494 mappings, 20 risk paths, 4,480 impact rows and
  zero confirmed errors.
- Initial focused canonical authority, badminton and analysis-contract group:
  23 tests passed. Focused `PerformanceTrendEngineTest` and
  `ExerciseRoleRelationsTest` also passed after the canonical/compatibility
  source boundary and frozen historical role baseline were verified.
- Full `:app:testDebugUnitTest`: 1,263 tests passed with zero failures or
  skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin` and
  `:app:assembleDebug`: passed.
- Debug APK: 51,392,214 bytes, SHA-256
  `4F4D05149E90408F894F2401301AB041C3235A03DA197B40B3DC0416767F15B7`.
- Protocol registry JSON and every registered repository path passed a local
  Node integrity check. The exact Python protocol validator is delegated to
  GitHub Actions because this Windows workspace has no usable Python runtime.
- `app/outputs/` and the pre-existing dirty files in the original worktree were
  not modified or staged.

## v0.5.0.33 canonical core and badminton objective cutover

### Pre-implementation authority and consumer audit

- Old core authority: `StrengthAndMuscleMetricSeriesBuilder` and
  `MuscleLoadInputBuilder` projected functional core through the legacy
  `ANTERIOR_CORE`, `LATERAL_CORE`, and `ROTATION_CORE` pseudo-buckets using
  general strength/muscle dose inputs. These buckets were rendered in the
  strength muscle-share cards and therefore competed with the requested
  direct-versus-indirect core interpretation.
- New core authority: the user-approved 241-row
  `core_training_classification_review_2026-08-13.csv` (SHA-256
  `3c819568012cd17726486e7f3e21cac972c95eec1736e8ab038e9edc1c3fa954`)
  will own exactly one `CoreClass` per selectable identity and one
  `CoreDirectTarget` for each of the 31 `DIRECT` identities. A canonical
  confirmed-set plus mild-RPE calculator will be the only functional core
  analysis authority shown in the strength UI.
- Old badminton-objective authority: `BadmintonTrainingLoadIndexCalculator`
  built `methodRaw` from duration, repetitions, load-based dose, and
  `BadmintonTransferMetadataMapper.objectiveKeys`; the UI then derived its
  available objective set from positive totals and emitted the legacy
  `ROTATION_POWER` key.
- New badminton-objective authority: an explicit canonical
  `stableKey + objective + transferLevel` relation asset will own the nine
  objectives. A confirmed-set plus mild-RPE calculator will replace only the
  objective `methodRaw` path and will emit `ROTATION_GENERATION`; the separate
  court-volume, footwork/reactive, support-load, transfer recommendation, and
  fatigue consumers remain on their existing authorities.
- Affected consumers: canonical metadata repository/manifest, trend summary
  engine, strength-analysis core card, chart model/renderer/accessibility,
  badminton objective series/labels/picker/charts/examples, protocol registry,
  and focused analysis tests.
- Preserved consumers: non-core anatomical muscle analysis, legitimate
  strength kg/repetition/tonnage/e1RM paths, badminton practice/court/support
  volume, OFI, readiness, fatigue, connective tissue, ProgramBuilder,
  exercise CRUD, Room, backup/restore, stableKeys, and raw workout history.
- Forbidden inference paths: display-name parsing, generic muscle/plane/
  laterality/stability facts, `CoreClass`, `CoreDirectTarget`, axial bracing,
  or legacy derived values may not create runtime badminton objectives. A zero
  result is authoritative and must never fall back to an old-scale value.

### Implemented authority and runtime cutover

- Copied the approved CSV byte-for-byte into
  `docs/metadata_authority/core_training_classification_review_2026-08-13.csv`;
  SHA-256 remains
  `3c819568012cd17726486e7f3e21cac972c95eec1736e8ab038e9edc1c3fa954`.
- Generated `core_relations.csv` with 272 facts: 241 `CORE_CLASS` and 31
  `DIRECT_TARGET`. Counts remain DIRECT 31, HIDDEN_HIGH 45,
  HIDDEN_MODERATE 82, HIDDEN_LOW 55, and NONE 28.
- Generated `badminton_objective_relations.csv` with 278 explicit
  objective-level relations across 104 exercises. All nine canonical
  objectives are present and each relation has its own transfer level.
- Rotation audit reviewed 19 candidates: 15 ROTATION_GENERATION relations were
  created. Of four approved core anti-rotation candidates, two explicit
  badminton ANTI_ROTATION relations were created and two were rejected; the
  final authority contains three ANTI_ROTATION relations including preserved
  explicit source authority.
- Added CoreStimulus V1 and Badminton Objective Stimulus V2. Both replay raw
  confirmed sets with the shared mild RPE policy and do not use kg, reps, or
  seconds as multipliers. Generic sport practice remains outside both
  supporting-training projections.
- Reused historical identity compatibility without rewriting stored keys. A
  history-only key resolves only when all selectable descendants share the
  same relevant semantic signature.
- Replaced visible legacy functional-core pseudo-buckets with one cumulative
  stacked-area CoreStimulus card: INDIRECT below DIRECT, with TOTAL as the top
  boundary. Non-core anatomical muscle analysis remains unchanged.
- Rewired the existing badminton analysis UI to the canonical nine-objective
  result. All nine labels remain available at zero, ROTATION_GENERATION replaces
  canonical ROTATION_POWER, colors remain distinct, and objective stimulus is
  explained as overlapping rather than total workload.
- Removed the old `methodRaw` model and runtime objective dependency on
  `BadmintonTransferMetadataMapper`. There is no core-to-badminton inference or
  old-scale fallback in the production trend path.

### Preserved systems

- No Room schema, backup payload, raw workout record, stableKey, exercise CRUD,
  OFI, readiness, fatigue, connective-tissue, ProgramBuilder, e1RM, tonnage,
  bodyweight effective-load, duration-hold, or practice-volume behavior was
  changed.
- The original dirty worktree and all user-owned `outputs/*` files remained
  untouched; implementation used the isolated
  `codex/core-objective-cutover-v050033` worktree.

### Validation

- Deterministic authority generation and audit check: passed. The checked
  outputs retain 272 core facts and 278 badminton-objective relations, and the
  approved source SHA-256 is unchanged.
- Focused core stimulus, badminton objective, authority, trend, canonical
  repository, color, label, and chart tests: passed.
- Localization authority generation/check and its Python suite: passed (8
  tests). Metadata authority generation/check and its Python suite: passed (9
  tests). Protocol validation: passed (8 families, 34 protocols).
- `:app:testDebugUnitTest`: passed 1,279 tests with 0 failures, 0 errors, and 0
  skipped tests.
- `:app:compileDebugKotlin`: passed.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed. The resulting `app-debug.apk` is 51,442,871
  bytes (49.06 MiB), SHA-256
  `1a4b965f0c62098d18308b54c8e509b11bced8a3a3e6338f6811d3f9daa942a2`.
- The first Linux CI run exposed Git LF normalization of the approved source
  CSV: Windows retained its reviewed BOM/CRLF bytes, while the Linux checkout
  did not. The file now has a narrow `-text` rule in `.gitattributes`, so every
  checkout preserves the approved SHA-256 without weakening the byte-identity
  regression.
- Main push, annotated release tag, and GitHub Actions status are recorded in
  the final task report after remote verification.

## v0.5.0.34 badminton defaults, weekly core chart, and Pallof correction (in progress)

### Phase 0 consumer and authority audit

- Baseline is `6e423e49a0062d6f9d687ad54a890724fde6c845`, exactly the
  expected `v0.5.0.33 / 500033` `origin/main`.
- `BadmintonTrainingMethodSeries.objectiveKeys` already returns all nine
  `BadmintonObjective.entries` in canonical order. Both the recent 7d versus
  28d comparison and weekly objective chart receive `selectedMethodSet` from
  `BadmintonTransferAnalysisContent`.
- The four-objective display is a transient UI-default defect:
  `defaultBadmintonMethodKeys()` sorts totals and calls `.take(4)`, with a
  four-key fallback. The canonical taxonomy and objective calculator are not
  four-valued.
- `BadmintonObjectiveStimulusCalculator` and
  `BadmintonTrainingMethodSeries.totals()` already preserve all nine objective
  identities, including authoritative zero values. The stacked-bar segment
  builders and legend currently drop zero-valued identities after calculation.
- The 7d/28d path currently uses inclusive recent windows of 7 and 28 days and
  normalizes the 28-day total by `value / 28 * 7`. No temporal change is needed.
- `CoreStimulusCalculator` already owns authoritative daily DIRECT and
  INDIRECT values independently of `cumulativeSeries()`. Only
  `CoreStimulusCard/coreStimulusChartSpec` consumes the cumulative projection
  for the main chart and footer.
- `AnalysisChartTemporalPolicy.weekStart()` and `weeklyDomain()` are the
  existing Monday-Sunday grouping and missing-week domain authorities and will
  be reused for the weekly core presentation.
- `badminton_objective_relations.csv` is generated by
  `analysis_cutover_authority.py` through both the focused generator and the
  canonical exporter. It starts with 278 relations. Pallof and Copenhagen each
  retain inherited DECELERATION/FOOTWORK SUPPORTIVE relations; none currently
  has a Pallof ANTI_ROTATION relation, and Copenhagen has no ANTI_ROTATION or
  LUNGE_REACH relation.
- CoreStimulus V1 and Badminton Objective Stimulus V2 arithmetic, coefficients,
  raw history, Room, backup, OFI, readiness, fatigue, connective tissue, and
  ProgramBuilder are outside this correction.

### Implementation commits

#### `6c09745` - show all badminton objectives by default

- Replaced the transient total-ranked top-four default with all nine canonical
  objectives in canonical order. A `v2-all-nine` saveable-state prefix resets
  historical raw top-four state once; selections saved by the new schema still
  preserve an intentional subset.
- Recent and weekly stacked objective models now retain selected zero-valued
  segments. Only badminton objective charts opt into wrapped multi-row legends
  and zero-category preservation; unrelated stacked charts keep their prior
  behavior.
- The inclusive recent 7-day window, inclusive overlapping recent 28-day
  window, and `28-day total / 28 * 7` normalization are numerically unchanged.
- Focused `BadmintonTrainingMethodSeriesTest`,
  `BadmintonObjectiveSelectionStateTest`, and
  `BadmintonTransferColorPaletteTest` passed.

#### `64b5c7f` - show weekly core stimulus

- Added `CoreStimulusWeeklySeries`, which aggregates authoritative daily DIRECT
  and INDIRECT values through `AnalysisChartTemporalPolicy.weekStart()` and
  `weeklyDomain()`.
- Missing weeks are explicit zeros; TOTAL is always DIRECT + INDIRECT. The main
  UI is a weekly `STACKED_AREA` with INDIRECT below DIRECT and TOTAL as the top
  boundary, and its footer reports the latest displayed week.
- `CoreStimulusCalculator`, coefficients, calculation version, cumulative
  compatibility fields, raw replay, and all protected analysis paths were not
  changed.
- Focused core calculator/weekly/chart tests, localization authority check, and
  `:app:compileDebugKotlin` passed.

#### `6498ab7` - approve Pallof anti-rotation objectives

- Added deterministic decision source
  `docs/metadata_authority/badminton_objective_review_decisions_2026-08-14.csv`.
  It approves `band_pallof_press` and `cable_pallof_press` as
  `ANTI_ROTATION / SUPPORTIVE` with provenance
  `USER_APPROVED_BADMINTON_OBJECTIVE_2026_08_14`.
- Generated relation count changed exactly from 278 to 280. The two reviewed
  rows intentionally have no fabricated legacy evidence key; runtime/model
  validation permits that only for the exact user-approved provenance with a
  PASS status and a nonblank reason. All inherited rows still require evidence.
- Both Pallof variants retain existing `DECELERATION / SUPPORTIVE` and
  `FOOTWORK / SUPPORTIVE`. Copenhagen plank (`ex_a8385c4a`) retains those two
  inherited relations and gains neither `ANTI_ROTATION` nor `LUNGE_REACH`.
- The focused generator, canonical exporter, their deterministic checks,
  targeted Python authority test, `CanonicalAnalysisAuthorityTest`,
  `BadmintonObjectiveAuthorityTest`, and
  `BadmintonObjectiveStimulusCalculatorTest` passed.

### Documentation and release closeout

- Protocol audit target: implementation commit `6498ab7`.
- Badminton taxonomy/transfer and strength volume protocols now name the
  current authority, calculator, weekly projection, UI, tests, decision source,
  generated objective asset, and rotation audit.
- Remaining semantic-review debt: the Copenhagen DECELERATION/FOOTWORK mapping
  is inherited from earlier CHANGE_OF_DIRECTION authority and was preserved,
  not scientifically revalidated, in this focused release.
- Full unit, Android-test compilation, assemble, release validator, main push,
  tag push, and CI results are recorded after final verification.

#### `95fdf20` - align objective authority relation count

- The first full unit run executed 1,288 tests and found one stale contract
  expectation in `CanonicalExerciseMetadataRepositoryTest`: it still expected
  278 objective relations after the two reviewed Pallof rows raised the
  deterministic authority to 280.
- Updated only the test expectation. No production code or calculation changed.
- The focused repository contract test passed after the correction.

### Final local validation

- `:app:testDebugUnitTest`: passed 1,288 tests with 0 failures, 0 errors, and 0
  skipped tests.
- `:app:compileDebugKotlin`: passed.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed. The resulting `app-debug.apk` is 51,445,703
  bytes, SHA-256
  `A32867A78AC2B11E7842A20973691787698A13850D449D51161999C9DEC7B0DE`.
- Localization authority generation/check passed; its Python suite passed 8
  tests. Metadata authority generation/check and deterministic canonical export
  passed; its Python suite passed 9 tests.
- Protocol validation passed for 8 families and 34 protocols.
- Version prepared as `0.5.0.34 / 500034`.
- Main push, annotated `v0.5.0.34` tag push, and GitHub Actions verification are
  pending the final release commit.

### Remaining review debt

- Copenhagen plank (`ex_a8385c4a`) retains inherited DECELERATION/FOOTWORK
  SUPPORTIVE relations. This focused release neither added ANTI_ROTATION nor
  LUNGE_REACH and did not claim a new semantic review of those inherited rows.

## 2026-08-15 - v0.5.0.35 legacy authority cleanup audit

Baseline: `8e5fcfd213fb7374647b4edcd91a999806492c67` (`origin/main`, v0.5.0.34).

This audit was completed before semantic implementation. It classifies the
overlapping authorities that must be removed or retained during the focused
cleanup.

### ACTIVE_RUNTIME_AUTHORITY

- The legacy badminton seven-axis chain is still callable through
  `AnalysisSummaryService`, `TrainingRepository`, `TrainingViewModel`, and the
  coach analysis UI. It owns `BadmintonTransferAxis`, the old score/analysis
  engine, coverage analyzer, recommendations, chart models, and coach transfer
  state. This chain is obsolete runtime authority and will be removed rather
  than translated into the canonical nine badminton objectives.
- The Lab registry and strength/muscle series still publish nine pseudo-core
  metric IDs for anterior, lateral, and rotation core daily/3-day/7-day loads.
  `MuscleLoadInputBuilder` and duration-hold fallbacks can still manufacture
  those buckets. These are obsolete analysis authority and will be replaced by
  projections of the existing CoreStimulus V1 result.
- Advanced ProgramBuilder candidate machinery can classify and rank broad
  metadata-derived candidates. Exact `ProgramRuleTables` stable keys are the
  approved public candidate authority, so a typed gate must precede advanced
  inventory, scoring, reranking, and beam selection.

### ACTIVE_COMPATIBILITY_ONLY

- Historical badminton metadata fields remain inputs to valid fatigue,
  readiness, backup, and compatibility contracts. Removing the old seven-axis
  summary does not authorize deleting those fields.
- Core cumulative compatibility fields and stored canonical metadata remain
  intact. The cleanup changes Lab projection ownership, not persisted records
  or replay compatibility.

### DEAD_RUNTIME

- `BadmintonTransferAnalysisContent` receives legacy summary/coach parameters
  that it does not render; the current screen already renders canonical V2
  series. These unused parameters and their state plumbing can be removed.
- The legacy coach transfer wrapper/cards have no active call site. Shared
  fatigue and check-in coach components in the same file remain valid and must
  be preserved.

### HISTORICAL_AUDIT_PROVENANCE

- Committed badminton relation CSVs, normalization reports, frozen contract
  artifacts, and documents that explicitly describe the retired seven-axis
  history remain provenance. They are not runtime authority and must not be
  rewritten as canonical nine-objective calculations.
- Test-only historical oracles may remain only where needed to verify frozen
  audit artifacts; production seven-axis classes must not remain to support
  them.

### KEEP_FOR_OTHER_VALID_DOMAIN

- `PerformanceTrendSummary.badmintonDailyLoads`, Badminton Objective Stimulus
  V2, its nine-objective authority, and V2 chart colors remain canonical.
- Generic runtime metadata used by fatigue/readiness and legitimate anatomical
  muscle analysis remain valid. Removing functional pseudo-core buckets must
  not remove ordinary anatomical muscle ownership.
- CoreStimulus V1 calculator, coefficients, daily values, weekly UI projection,
  and calculation version remain unchanged. Lab must project the same weekly
  values through three neutral metrics: total, direct, and indirect.
- `ProgramRuleTables` remains the single product-approved ProgramBuilder
  candidate list. The new typed authority view must derive from it and must not
  introduce a second stable-key list.

### Planned semantic phases

1. Remove the legacy badminton seven-axis runtime, coverage, recommendation,
   state, and UI paths while preserving canonical V2 behavior.
2. Remove pseudo-functional core muscle metrics and publish CoreStimulus V1
   weekly total/direct/indirect in Lab from the same aggregation used by the
   Strength UI.
3. Enforce exact stable-key ProgramBuilder eligibility through a typed view of
   `ProgramRuleTables`, with public auto-builder output parity.

### Phase A - legacy badminton runtime removal

Commit: `e2fb51f`

- Removed the production seven-axis analysis engine, score calculator,
  metadata mapper, conserved-share models, chart builder, recommendation
  builder, constants, and coach coverage analyzer.
- Removed the old summary/coverage facade from `AnalysisSummaryService` and
  `TrainingRepository`, then removed ViewModel state and refresh calls that
  computed those summaries during normal analysis refresh.
- Removed stale seven-axis coverage/recommendation cards and unused summary
  parameters. The current badminton screen continues to consume only
  `PerformanceTrendSummary.badmintonDailyLoads` and Badminton Objective
  Stimulus V2.
- Retained the canonical nine-objective palette and removed only legacy
  seven-axis/type color entries. Retained a test-only frozen contract oracle so
  the immutable v1 analysis-contract CSV remains historical provenance without
  keeping a production legacy mapper.
- Removed tests that asserted the retired runtime behavior. Canonical
  nine-objective authority, stimulus, chart-series, color, fatigue/calendar,
  and frozen contract tests remain active.
- Updated the metadata compatibility consumer inventory after the deleted
  legacy engine test ceased to be a Kotlin consumer.

Validation:

- Focused V2/summary/contract test set: passed.
- `AnalysisContractAuditArtifactsTest`: passed after inventory correction.
- `:app:testDebugUnitTest`: passed 1,259 tests with 0 failures.
- Production references to `BadmintonTransferScoreCalculator`,
  `BadmintonTransferCoverageAnalyzer`, and `BadmintonTransferAxis`: zero.
- The only remaining production `ROTATION_CONTROL` literals are in the
  ProgramBuilder string classifiers scheduled for the separate Phase C exact
  stable-key authority change; they are not current badminton analysis.

### Phase B - legacy pseudo-core metric retirement

Commit: `56df5ea`

- Removed the anterior-core, lateral-core, and rotation-core daily/3-day/7-day
  metric IDs and their `MuscleBucket` values from the active Lab and muscle-load
  runtime.
- Removed pseudo-core inference from canonical muscle tokens and exercise-name
  fallbacks, including Pallof, Russian-twist, and overhead-press guesses.
  Legitimate anatomical muscle contributions remain unchanged.
- Added neutral weekly CoreStimulus V1 Lab metrics for total, direct, and
  indirect stimulus. `CoreStimulusMetricSeriesBuilder` delegates to
  `CoreStimulusWeeklySeries.aggregate`, so the Lab and Strength UI use the same
  dates and values.
- Registered the new metrics as X variables and controls, not Y outcomes, with
  no higher-is-better direction.
- Added a test-only `LegacyMuscleLoadContractOracle` for the frozen v1 analysis
  contract CSV. The historical pseudo-core rows remain provenance; no retired
  pseudo-core authority was restored to production.

Validation:

- Focused CoreStimulus, Lab registry, muscle-series, input-builder, selection,
  backup/restore, and frozen-contract tests: passed.
- The first full unit run exposed only the expected frozen-contract parity
  mismatch after production pseudo-core removal. Test-only historical parity
  was isolated and the production implementation was left unchanged.
- Final `:app:testDebugUnitTest`: passed 1,263 tests with 0 failures.
- Production/test references to the nine retired `MUSCLE_*_CORE_LOAD_*` IDs:
  zero.
- Production/test references to the three retired `MuscleBucket` enum values:
  zero.

### Phase C - explicit ProgramBuilder stable-key authority

Commit: `ce93b32`

- Added `ProgramCandidateAuthority` as a typed view derived directly from the
  existing `ProgramRuleTables` maps. It contains 59 distinct approved stable
  keys; no second candidate list or metadata-derived expansion was added.
- Added exact-key admission before advanced inventory metadata resolution and
  added the same gate inside `ProgramCandidateReservoir`, so direct reservoir
  construction cannot bypass candidate authority.
- Added the exact authority check to `ProgramExerciseSpec.resolve`, preserving
  the public `ProgramAutoBuilder` failure behavior for undeclared or missing
  exercises.
- Replaced core-pattern string parsing with an exact mapping restricted to
  approved rule-table keys. Dead Bug maps to anti-extension, while the existing
  approved anti-rotation category maps to anti-rotation. The mapping cannot
  admit a new exercise.
- Removed `ROTATION_CONTROL` from the advanced candidate's legacy core identity
  tokens. Remaining movement/name classification runs only after exact-key
  admission and cannot grant candidate eligibility.
- Updated disconnected advanced-builder fixtures to use approved exact keys.
  Expectations that required unapproved Captain Chair or arbitrary `fixture_*`
  candidates were replaced with authority-bound contracts; no production
  bypass was introduced for tests.
- Added a deterministic public parity golden covering 192 combinations of
  duration, weekly days, session minutes, and badminton ratio. Stable-key
  sequence, placement, slot/role, prescription, sets, reps, seconds, and week
  plan data match the pre-hardening public output in every scenario.

Validation:

- Focused ProgramBuilder, authority, and public parity suite: passed 82 tests
  with 0 failures.
- `ExerciseRoleRelationsTest`: passed after its inventory fixture was changed
  from an unapproved synthetic key to an approved exact key.
- Final `:app:testDebugUnitTest`: passed 1,266 tests with 0 failures.
- Public parity matrix: passed 192 of 192 scenarios.
- Approved ProgramBuilder candidate count: 59 before and after; no candidate
  was added.
- Production Kotlin references to `BadmintonTransferScoreCalculator`,
  `BadmintonTransferCoverageAnalyzer`, legacy `ROTATION_CONTROL`, and retired
  `MUSCLE_*_CORE_LOAD_*` IDs: zero.
- Production ProgramBuilder source patterns that use `contains(...)` with
  Pallof/core/carry/dead-bug/side-plank/anti-rotation to grant admission: zero.

Remaining debt:

- The advanced reservoir/beam/evaluation implementation remains disconnected
  from the public generator path. It is retained for now because its models and
  historical policy tests still document prior experiments, but both inventory
  and reservoir boundaries now enforce the same exact-key authority.

### Release closeout

- Version: `0.5.0.35 / 500035`.
- Canonical badminton taxonomy/volume/transfer, strength volume, ProgramBuilder
  overview/scoring documents, protocol registry/index, and release notes were
  updated to the implemented authority boundaries.
- Deleted badminton and pseudo-core consumers were removed from generated
  localization and analysis-cutover inventories through their deterministic
  generators. Eight unique CoreStimulus Lab strings received exact English
  translations; localization reports zero unexplained production leaks.
- Protocol validator: passed, 8 families and 34 protocols.
- Canonical metadata workbook validation and deterministic asset/cutover
  checks: passed. Metadata authority tests: 9 passed.
- Localization authority/audit determinism: passed. Localization tests: 8
  passed.
- Final `:app:testDebugUnitTest`: 1,266 passed, zero failures, errors, or skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Debug APK: 51,400,451 bytes, SHA-256
  `654a066971018791f139a434f80f025eca23fb64d1729b1daaff27ca3673c332`.
- `git diff --check`: passed.
- Production source scan for retired badminton axes/calculators, legacy
  pseudo-core metrics, and name/token-based ProgramBuilder admission: zero
  matches.
- Six pre-existing untracked `outputs/*` files remained untouched and were not
  staged.

## 2026-08-15 - v0.5.0.36 exercise-name semantic authority cleanup

### Baseline and scope

- Baseline: `46ae449c039fb989309cc3de2ba4dc3c6dfdb6a8` (`v0.5.0.35`).
- Work branch: `codex/analysis-name-authority-v050036` in an isolated clean worktree.
- The six pre-existing untracked `outputs/*` files in the prior worktree were preserved unchanged and excluded from every staging operation.
- Goal: make exercise names presentation/search data only and make analysis semantics resolve through exact stableKey, typed authority, or explicit historical stableKey compatibility.

### Commit 1 - exact load policies

- Commit: `bb045da` (`refactor(analysis): replace name-derived load policies`).
- Added `BodyweightLoadProfileAuthority` and `DurationHoldProfileAuthority`.
- Removed name/family/movement/equipment/mode/category token inference from effective bodyweight and duration-hold policy selection.
- Updated all known consumers to pass record stableKey directly and preserved supported coefficients.
- Confirmed historical stableKey resolution can proceed without an Exercise DB row.
- Focused bodyweight, duration, strength/muscle series, daily fatigue, and analysis-contract tests passed.

### Commit 2 - muscle and identity fallbacks

- Commit: `79998bf` (`refactor(analysis): remove name-derived muscle and identity fallbacks`).
- Restricted anatomical muscle attribution to explicit canonical primary/secondary muscle metadata.
- Replaced Coach fatigue and RPE name grouping with exact stableKey or deterministic record identity.
- Removed exercise-name grouping from common strength volume.
- Deleted the disconnected `analysis/proxyperformance` experiment and UI while preserving active `analysis/strengthperformance`, `StrengthPerformanceRegistry`, posterior persistence, and reviewed proxy assets.
- No canonical built-in muscle metadata gap requiring repair was found. The old Hollow Body Hold row/back attribution was an invalid Korean substring match and was intentionally removed.
- Focused muscle, series, coach, RPE, persistent-strength integration, and contract tests passed.

### Commit 3 - guard and audit

- Commit: `acf1d3f` (`test(analysis): enforce name-independent semantics`).
- Added targeted source architecture guards, canonical rename invariance, adversarial fail-closed names, missing-Exercise-row stableKey coverage, and display-name search regression.
- Re-ran the exact ProgramBuilder 59-key candidate authority regression and persistent strength integration coverage.
- Added `docs/audits/v0.5.0.36_exercise_name_semantic_authority_audit.md`.
- Added `docs/audits/v0.5.0.36_calculator_internal_metadata_semantic_parsing_debt.md` so explicit metadata parsing is not confused with forbidden exercise-name inference.
- Focused suite passed after correcting one over-broad test assertion that treated an empty deleted-package directory as production code.

### Release closeout

- Version: `0.5.0.36 / 500036`.
- Updated the existing bodyweight, duration-hold, strength volume, persistent strength posterior, exercise identity, protocol index, and machine registry documents.
- Updated two tissue dose/recovery test fixtures from name-like `push_up` / `plank` identifiers to the exact canonical `ex_28902b13` / `ex_a44ae2ca` authority keys. Tissue production formulas, mappings, and numeric expectations remain unchanged.
- Full `:app:testDebugUnitTest`: 1,250 passed, zero failures, errors, or skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and `:app:assembleDebug`: passed.
- Debug APK: 51,285,704 bytes, SHA-256 `851F2B71F19FA0869BEB11D4ED577D572C0646270F68B829CFF2AA01FC5241B8`.
- Metadata workbook validation, deterministic canonical export/cutover checks, metadata display routing, localization authority/audit, protocol registry validation, semantic source audit, and `git diff --check`: passed.
- Release commit: final `chore(release): bump version to v0.5.0.36` commit containing this entry.
- Main push, tag push, and CI result are recorded in the final task report.

## 2026-08-15 - v0.5.0.37 final semantic-authority closeout

### Baseline and isolation

- Expected and actual baseline: `573e6e5c1204639b7c5a9adfa705fcf90168c5d7` (`v0.5.0.36`, `500036`).
- Work branch: `codex/final-semantic-authority-v050037` in the isolated worktree `C:\Users\pki08\Documents\Codex\whatyougottado-v050037`.
- The original workspace and every pre-existing `outputs/*` change were left untouched and excluded from path-specific staging.
- Goal: make explicit reviewed tables and exact stableKeys the only production authority for exercise semantics, repair the approved tissue split gap, and delete proven zero-consumer compatibility code.

### Commit 1 - residual semantic inference

- Commit: `b66ff02` (`refactor(metadata): remove residual semantic inference`).
- Deleted dead SeedData metadata generators and residual name/text-derived planning semantics.
- Changed blank-stableKey legacy restore from name-to-canonical promotion to deterministic imported custom identity.
- Changed DailyFatigue repeat identity from exercise name to exact stableKey.
- Removed legacy runtime semantic reconstruction while retaining name-based search, display, localization, accessibility, and diagnostics.
- Classification: `INVALID_INFERENCE_REMOVED`, `INTENTIONAL_FAIL_CLOSED`, and canonical parity where explicit authority already existed.

### Commit 2 - tissue equipment split

- Commit: `c3ced91` (`refactor(tissue): repair equipment split coverage`).
- Proved the exact 33-target gap against the approved equipment split plan and materialized each target from its explicit source stableKey.
- Added separate exact target dose authority: 26 weighted-repetition, five bodyweight-repetition, and two carry load-time targets.
- Kept the four inverted-row targets at factor `0.60`, set the standing bodyweight calf tissue-only proxy to `1.00`, and used recorded `weightKg * seconds` for both carries without distance or per-hand multiplication.
- Retained all 16 old generic identities for history and left `ex_dd16e07a` explicitly handled but numerically unresolved.
- Post-change tissue coverage: 257 handled identities, 256 scored identities, 3,637 authority rows.

### Commit 3 - exact strength proxy

- Commit: `041ad38` (`refactor(strength): remove metadata proxy fallback`).
- Removed metadata-derived proxy fallback and retained 21 reviewed exact relations across four strength targets.
- Added an audit of 36 selectable fallback-only identities; none were promoted to reviewed authority.
- Persistent posterior mathematics and reviewed coefficients were unchanged.

### Focused fixture alignment

- Commit: `ccf9444` (`test(metadata): align fail-closed neutral assertions`).
- Updated focused tests to assert the new neutral/fail-closed contract rather than deleted inference.
- No production behavior was added in this commit.

### Commit 4 - explicit Badminton Objective V2

- Commit: `8564a20` (`refactor(badminton): finalize explicit objective authority`).
- Materialized 280 current objective rows across exactly nine objectives.
- Preserved 278 inherited relations and two separately approved Pallof relations with their existing provenance.
- Removed current dependence on old semantic-token interpretation without changing V2 numerical output or expanding relation coverage.

### Commit 5 - disconnected advanced ProgramBuilder

- Commit: `0828a46` (`refactor(program): remove disconnected advanced builder`).
- Zero production consumers were proven before deletion.
- Removed 35 disconnected production files and 21 advanced-only tests.
- Preserved the public `ProgramGenerationService -> ProgramSkeletonGenerator -> ProgramAutoBuilder` path, exact 59-key authority, and golden output matrix.

### Commit 6 - dead Core cumulative compatibility

- Commit: `fea01ea` (`refactor(core): remove dead cumulative compatibility`).
- Removed zero-consumer cumulative Core points and summary series.
- Preserved CoreStimulus V1 daily arithmetic and the weekly chart derived from daily results.

### Commit 7 - architecture guards

- Commit: `cd4b428` (`test(architecture): enforce explicit semantic authority`).
- Added guards against dead generator return, metadata proxy fallback, name-based fatigue grouping, name-based canonical restore, tissue inference, deleted advanced ProgramBuilder source, and stableKey fragment semantics.
- Focused architecture, authority, backup, load-profile, fatigue, strength, tissue, Core, badminton, and public ProgramBuilder tests passed before release closeout.

### Release closeout

- Full-suite alignment commit: `f576b8d` (`test(metadata): align full-suite authority fixtures`).
- Updated fail-closed fixtures and current audit/localization inventories without restoring deleted inference.
- Preserved all 936 connective-tissue prior numeric boundaries by excluding the 33 provenance-marked equipment variants from reweighting the original 224 authority-distinct simulation identities; regenerated only current fingerprints/checksums and added a direct regression guard.
- Release commit: pending (`chore(release): bump version to v0.5.0.37`).
- Version: `0.5.0.37 / 500037`.
- Updated canonical metadata, identity, backup, tissue, bodyweight, strength, badminton, OFI, Core, ProgramBuilder, protocol registry/index, strategy, worklog, and release documents.
- Full `:app:testDebugUnitTest`: 1,119 tests across 202 suites; zero failures, errors, or skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, and `:app:validateConnectiveTissuePriorBaselines`: passed.
- Debug APK: 51,104,773 bytes; SHA-256 `B00A90162F718BEC1E2EA567FAF96068853BB3BE2BD172B16CC2ABD2E0BF852D`.
- Metadata workbook (257 total, 241 selectable, 16 history-only), deterministic export/cutover, display routing, tissue split, protocol registry (8 families, 34 protocols), localization authority/audit, metadata Python tests, and localization Python tests passed.
- `git diff --check` passed. The original workspace and all `outputs/*` files remained untouched and excluded from staging.
- Main push, `v0.5.0.37` tag push, and GitHub Actions results are recorded in the final task report after remote verification.

## 2026-08-16 - replacement-first analysis retirement Phase 1

### Baseline and scope

- Baseline: `88e40145be8caefb35794b9ff11c48b97c53929d` (`v0.5.0.37`, `500037`).
- Work branch: `codex/replacement-first-analysis-retirement`.
- The worktree was clean before the task; `outputs/*` remained untouched and unstaged.
- This run intentionally stopped at the coherent Phase 1 boundary. Later badminton, readiness/fatigue, strength, mapper, Room, and backup migrations were not started without verified replacements.

### Capability audit and frozen semantics

- Commit `f725d7f` (`test(audit): characterize legacy analysis capabilities`) added the A-R capability migration matrix and recorded row counts plus SHA-256 fingerprints for current core, badminton, movement, muscle, tissue, and strength-proxy authorities.
- `CanonicalAnalysisAuthorityTest` confirmed the two explicit Pallof `ANTI_ROTATION / SUPPORTIVE` sentinels and the baseline Copenhagen plank objective relations.
- No frozen exercise-level relation, coefficient, stableKey, canonical asset, Room schema, backup format, ProgramBuilder behavior, OFI calculation, tissue calculation, or persistent strength posterior changed.

### Proven dead-island retirement

- Commit `abe140a` (`refactor(analysis): retire dead v3 analysis island`) removed the debug-only `AnalysisEngineV3` dependency closure and the unreferenced `LegacyBadmintonContractOracle`.
- The removed V3 result was never returned, persisted, exported, restored, displayed, or registered in Analysis Lab. Its only production entry was a debuggable startup summary, and its strength/taxonomy results were discarded.
- `AnalysisDateProvider` was retained because current services still consume it.
- Live `BadmintonTrainingLoadIndexCalculator`, `DailyAnalysisLoadAggregator`, `TodayReadinessEngine`, `StrengthPerformanceIndexCalculator`, and `ExerciseAnalysisMapper` paths were retained and classified as replacement-required or blocked.
- Commit `fd3fe5a` (`test(architecture): prevent v3 analysis authority regression`) added a production-source architecture guard and verifies that the obsolete test oracle remains absent.

### Documentation and generated audit closeout

- Marked the old V3 design and full metadata audit references as historical rather than current runtime authority.
- Updated `STRENGTH_VOLUME_CALCULATION` to `1.6.0`, removed the dead `CommonStrengthMetrics` source anchor, and synchronized the protocol registry.
- Regenerated only the current `-CompatibilityOnly` inventory. It now contains 71 rows instead of 74 because the three deleted V3 `progressMetricType` references no longer exist.
- Historical full-audit artifacts were not regenerated or rewritten; their audit evidence remains intact with explicit historical notices.

### Validation

- Focused `AnalysisContractAuditArtifactsTest`: passed.
- Full `:app:testDebugUnitTest`: 1,121 tests across 203 suites; zero failures, errors, or skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, and `:app:validateConnectiveTissuePriorBaselines`: passed.
- Protocol validator: passed, 8 families and 34 protocols.
- Metadata authority workbook: valid with 257 identities (241 selectable, 16 history-only).
- Deterministic canonical export: current.
- Metadata authority Python tests: 9 passed.
- Frozen semantic authority fingerprints: unchanged from the baseline snapshot.
- Debug APK: 51,104,773 bytes; SHA-256 `A0BE28C011C060ABCF944DC897B29C2C1F3B91638EDD8D4B496EF096B7EB2BE0`.
- Version remains `0.5.0.37 / 500037`; no release tag is created for this architecture-only phase.

### Remaining replacement-first work

- Phase 2 must first resolve the governed badminton practice-load contract before introducing a replacement owner or cutting over composite consumers.
- Local body-part fatigue remains `BLOCKED` until an approved equivalent presentation calculation exists.
- Strength efficiency remains `REPLACEMENT_REQUIRED`; no replacement formula was invented.
- Exercise legacy columns, backup readers, and Room migrations remain compatibility boundaries until consumer-zero and information-preservation proof both pass.

## 2026-08-16 - replacement-first badminton practice contract Phase 2A/2B

### Baseline and scope

- Baseline: `664c670c8daf7a6118850626823ddf424bcb3808` on branch
  `codex/badminton-practice-contract-audit`.
- Version remains `0.5.0.37 / 500037`; no version bump or tag was created.
- Scope was audit, characterization, and protocol governance only. No production
  Kotlin, UI, Room, backup, readiness, strength, tissue, ProgramBuilder,
  exercise semantic authority, or current consumer changed.

### Commit 1 - practice admission characterization

- Commit: `2adc231` (`test(audit): characterize badminton practice admission`).
- Added `BadmintonPracticeLoadCharacterizationTest` covering empty history,
  both exact practice identities, non-badminton sport sessions, a synthetic
  recovery-only match boundary, confirmed/unconfirmed sets, several confirmed
  sets, set/entry RPE precedence, all modifier boundaries, zero/negative
  seconds, same-date aggregation, multiple dates, caller-supplied weeks, and
  nine-objective separation.
- Materialized A-F membership for all 257 canonical identities in
  `badminton_practice_admission_set_matrix.csv`: practice 2, recovery court
  exposure 2, legacy footwork/reactive 48, legacy support 222, canonical
  objective stimulus 102, and legacy readiness `BADMINTON_COURT` positive-dose
  membership 243.
- Determined `BADMINTON_PRACTICE` and recovery `BADMINTON_COURT_EXPOSURE` are
  `DISTINCT_CONCEPTS` whose current canonical stableKey sets happen to be
  identical: `ex_ae9ecdbc` and `ex_badminton_lesson`.
- Classified exact admission, confirmed duration, set-RPE/entry-RPE fallback,
  modifier boundaries, and date/week sums as governed practice semantics.
  Invalid-date dropping and negative-second collapse remain implementation
  details. Footwork/support/standardized composite arithmetic remains legacy.

### Commit 2 - canonical protocol boundary

- Commit: pending (`docs(protocol): govern badminton practice load boundary`).
- Updated `BADMINTON-VOLUME` in place from `1.2.0` to `1.3.0` without changing
  the app version. The protocol now describes only exact practice admission and
  confirmed duration x RPE arithmetic.
- Marked recovery court exposure, nine-objective stimulus, legacy
  footwork/support, readiness `BADMINTON_COURT`, and 0.60/0.25/0.15 composite
  standardization as separate concepts.
- Synchronized `protocol_registry.json` and the public protocol index.
- Recommended a future explicit two-key `BadmintonPracticeCatalog` and minimal
  `BadmintonPracticeLoadCalculator` input contract. No replacement class or
  consumer cutover was implemented.

### Frozen semantic authority

- `exercise_bootstrap.csv`: 257 rows, SHA-256
  `204e74ae94f038842d9887145edbfa173616cd19f914c99ded4fe0a0ba3d7e43`.
- `runtime_metadata.csv`: 257 rows, SHA-256
  `781a2b0acd2df110fe859e1306b0030d73017c10a3868fcf814127c6b5500bb0`.
- `badminton_objective_relations.csv`: 280 rows, SHA-256
  `bbd4277111e52fc37a09840ebe41ef0dbe91347b9d17bbff6b4dac9a4cf47a56`.
- Pallof `ANTI_ROTATION / SUPPORTIVE`, Copenhagen plank baseline relations, all
  coefficients, and all nine objectives remained unchanged.

### Validation

- Focused practice, recovery-court, objective, canonical-authority, and audit
  suites: passed.
- Full `:app:testDebugUnitTest`: 1,130 tests across 204 suites; zero failures,
  errors, or skips.
- `:app:compileDebugKotlin`, `:app:compileDebugAndroidTestKotlin`, and
  `:app:assembleDebug`: passed.
- Protocol validator: passed, 8 families and 34 protocols.
- Metadata authority workbook: valid with 257 identities (241 selectable,
  16 history-only); deterministic canonical export is current.
- Metadata authority Python tests: 9 passed.
- Debug APK: 51,104,773 bytes; SHA-256
  `a0be28c011c060abcf944dc897b29c2c1f3b91638edd8d4b496ef096b7eb2be0`,
  unchanged from the production-identical Phase 1 build.

### Next replacement-first gate

- Practice capability status: `READY_FOR_REPLACEMENT_IMPLEMENTATION`.
- Legacy `BadmintonTrainingLoadIndexCalculator` deletion status: `NOT_READY`.
- The next phase must implement exact practice parity, then migrate
  `PerformanceTrendEngine`, charts, Analysis detail UI, Analysis Lab, metric
  IDs, and saved selector compatibility before deleting any composite field.

## 2026-08-16 - replacement-first badminton practice Phase 2C-2H

### Baseline and scope

- Baseline: `a12cd045f230bb1f9715db1d49f3be534cb49e5b` on
  `codex/badminton-practice-cutover`, version `0.5.0.37 / 500037`.
- This phase implemented the already-governed practice replacement, migrated
  current consumers, retired the legacy composite only after parity and
  consumer-zero proof, and kept recovery court exposure independent.
- No version bump or tag was requested or created.

### Commit 1 - canonical practice authority

- Commit `1de0c28` (`feat(badminton): add canonical practice load provider`).
- Added `BadmintonPracticeCatalog` with only `ex_ae9ecdbc` and
  `ex_badminton_lesson`, both requiring resolved `SPORT_SESSION`.
- Added `BadmintonPracticeLoadCalculator` using confirmed seconds, confirmed
  set RPE average, and entry RPE fallback only. It does not consume names,
  transfer/context metadata, kg, reps, objective stimulus, or
  `ExerciseAnalysisMapper`.

### Commit 2 - exact parity gate

- Commit `71c36ab` (`test(badminton): prove practice load parity`).
- Compared OLD `courtRaw` and NEW practice load over 22 governed fixtures and
  two weekly buckets with exact numeric parity.
- Negative seconds were retained as fail-safe implementation-detail coverage,
  not promoted into canonical product semantics.

### Commit 3 - consumer cutover and canonical supersession

- Commit `992fc69` (`refactor(analysis): cut badminton consumers to canonical providers`).
- `PerformanceTrendEngine`, Coach/dashboard, badminton detail, and Analysis
  Lab now use `BADMINTON_PRACTICE_LOAD`.
- Added independent daily/weekly nine-objective aggregation and
  `BadmintonObjectiveExampleResolver`; fixed nine-category availability,
  zero categories, comparison, stacked presentation, examples, and colors are
  retained.
- Legacy footwork/support numbers were not copied. Their useful transfer
  capability is superseded by the canonical nine-objective provider.

### Commit 4 - saved selector compatibility

- Commit `20c7ee1` (`fix(analysis): reset retired badminton metric selections`).
- Old `BADMINTON_TRAINING`, `COURT_VOLUME`, `FOOTWORK_REACTIVE`, and
  `BADMINTON_SUPPORT` names reset to a deterministic supported metric without
  semantic remapping or crashes.

### Commit 5 - legacy deletion

- Commit `49bc42e` (`refactor(badminton): retire legacy composite analysis`).
- Deleted `BadmintonTrainingLoadIndexCalculator`, the mixed daily/weekly
  models, four legacy metric IDs, 0.60/0.25/0.15 weights, and old labels after
  focused consumer tests passed.
- `CourtDurationRecoveryAnalyzer` and all canonical objective code remain.

### Commit 6 - architecture guard

- Commit `8604ecf` (`test(architecture): prevent legacy badminton authority regression`).
- Added source-level guards against the retired calculator, metric/model/weight
  surface, practice admission via legacy feature inference, and loss of the
  independent recovery authority.

### Documentation and localization closeout

- Commit `67dc212` (`fix(analysis): align badminton practice wording`) removed
  the final current composite phrasing from UI/localization routes while
  preserving historical documentation and compatibility-only selector text.
- Documentation closeout is recorded in
  `docs(protocol): close badminton replacement migration`; its final SHA is
  reported after the commit is created.
- Updated BADMINTON-VOLUME to `1.4.0` and BADMINTON-TAXONOMY to `1.6.0`.
- Updated the protocol registry, public index, replacement-first migration
  audit, current metadata-audit generator owner references, and this worklog.
- Updated the two remaining current UI phrases to say badminton practice load.
  Retired composite wording is excluded from generated runtime localization;
  new Korean/English routes pass the localization audit.
- The full metadata audit generator still stops on the pre-existing stale
  `META-SEED-CSV-FALLBACK` evidence definition before its complete output
  phase. No partial generated audit was retained; this phase updates the
  generator's badminton owner definitions and the direct current audit.

### Frozen semantic authority

- `exercise_bootstrap.csv`: 257 rows,
  `204e74ae94f038842d9887145edbfa173616cd19f914c99ded4fe0a0ba3d7e43`.
- `runtime_metadata.csv`: 257 rows,
  `781a2b0acd2df110fe859e1306b0030d73017c10a3868fcf814127c6b5500bb0`.
- `badminton_objective_relations.csv`: 280 rows,
  `bbd4277111e52fc37a09840ebe41ef0dbe91347b9d17bbff6b4dac9a4cf47a56`.
- Core review: 241 rows,
  `3c819568012cd17726486e7f3e21cac972c95eec1736e8ab038e9edc1c3fa954`.
- Tissue authority: 7,824 rows,
  `f900e57fd1845a43d16a143d278067de9daa6c4921d77c0135b678fd8a149423`.
- Pallof and Copenhagen relations, objective coefficients, Core, OFI, tissue,
  strength posterior, ProgramBuilder, Room, and backup semantics are unchanged.

### Validation

- Focused practice, trend, registry, saved-state, architecture, and canonical
  authority tests: passed.
- Protocol validator: passed, 8 families and 34 protocols.
- Metadata authority workbook: valid, 257 identities; deterministic export
  current; metadata Python tests: 9 passed.
- Localization authority/audit: deterministic and current; Python tests pass
  with zero unexplained Korean leaks; localization Python tests: 9 passed.
- Full `:app:testDebugUnitTest`: passed in 3m 38s.
- `:app:compileDebugKotlin`: passed.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed; debug APK was produced locally.
- Final production-symbol audit found only the four explicitly permitted
  retired-selector reset strings. Other `BADMINTON_SUPPORT` matches are the
  independent ProgramBuilder/metadata taxonomy meaning, not the retired
  analysis metric.
- Frozen authority diff against baseline: empty; all recorded fingerprints
  remain unchanged.
- `git diff --check`: passed before the documentation closeout commit.

## 2026-08-21 - strict Bayesian group Horseshoe Lab v0.7 integration

### Baseline and authority

- Baseline: `67b965073f88c9eec3343e5ee26399cb94fb1149` on
  `codex/strict-bayesian-lab-v07`, app identity `0.5.0.37 / 500037`.
- Read the supplied group Horseshoe sampling specification v0.7 as Phase B
  mathematical authority and the supplied app integration specification v2.2
  as weekly/runtime authority. The execution prompt did not override either.
- Extended the existing Phase A authority instead of creating a parallel
  ingestion, transformation, row, or scaling pipeline.

### Weekly and Phase A

- Added full-history `WeeklyAnalysisFeatureSnapshot`, canonical dynamic feature
  descriptors, exercise aggregates, immutable fingerprints, and a conflated
  background snapshot store with stale-publication rejection.
- Generalized strict identities to `StrictSeriesKey`, separated 32-week
  diagnostic eligibility from model readiness, added approved short-history
  representations, and removed universal 8/12/24/32 availability conflation.
- Bound the deterministic candidate set into Phase B and preserved focal X and
  all Y targets. Added one common cross-lag row domain, one common scaling
  identity, deterministic Pmax degradation, and conditional RPE two-stage
  carrier/exposed-row centering.

### Phase B and UI

- Added the strict group Horseshoe v0.7 observation-space kernel, source-group
  scales, tau0 calibration, dynamic shrinkage, inverse-Wishart Sigma,
  matrix-normal B, Rao-Blackwellized lag posterior, functional diagnostics,
  draw-wise recursive response, and APP/VALIDATION policies.
- Added `StrictBayesianLabService`, coordinator, stable-key picker, named stage
  progress, cancellation and stale-result rejection, posterior median/80%
  interval presentation, typed failure details, and retry.
- The current LAGGED_LAB route no longer consumes dashboard history or the
  legacy analyzer. Legacy code remains reference/compatibility-only.

### Regression and validation

- Added threshold tests for T=12,16,18,24,31,32,40; source/view/row/scaling
  lineage tests; conditional carrier tests; kernel/reference tests; p0,
  lag-recovery, null, high-collinearity/leakage, regularized reference, and
  diagnostic-gate validation fixtures.
- Corrected a discovered lineage gap by storing and validating the source
  grouping's prepared-view fingerprint.
- Corrected one architecture test to route conflicts through the authoritative
  resolver before strict ingestion; unresolved raw duplicates remain rejected.
- Strict numeric/ownership source scan passed.
- Final package-scoped strict regression run: 13 suites, 63 tests, all passed.
- Focused boundary/availability/validation group: 17 tests passed.
- Strict pipeline group: 75 tests passed before one obsolete resolver-fixture
  assertion failed; corrected `StrictTimeSeriesArchitectureTest` then passed
  separately. No production behavior was loosened.
- Desktop JVM benchmark harness passed: weekly 21.5 ms, Phase A 66.7 ms,
  short validation Phase B 514.2 ms. This is not Android device evidence.
- Six strict Compose UI tests compile but runtime execution remains blocked by
  unavailable Robolectric Maven artifacts/network.
- Normal KAPT/full build remains blocked by the local JBR ZipFS
  `AccessDeniedException`; the failure reproduced after disabling KAPT
  compile-classpath/incremental caches and after copying the Gradle cache to a
  separate short path, with different AndroidX jars named by the same close-time
  failure. The test-only KAPT-disable init script and diagnostic Gradle homes
  are ignored/untracked and must not be committed. Full `testDebugUnitTest` and
  `assembleDebug` are therefore not reported as passing.

### Documentation and versioning

- Replaced outdated Phase-A-only/legacy-active statements in
  `docs/bayesian_time_series_lab_architecture.md`.
- Added `docs/strict_bayesian_lab_app_integration.md` as the repository
  canonical successor to the supplied app integration document.
- Added supplemental strict Lab integration notes. No app version bump or tag
  was requested. The protocol registry remains unchanged because time-series
  architecture is not currently registry-managed.

## 2026-08-21 - strict Bayesian failure diagnostics and relaxed retry

### Baseline and scope

- Baseline: `bb2c43525a5ac112fb91e2c93a107ff39baa75db`, latest `origin/main`.
- Scope is limited to failure diagnostics, deterministic retry identity, one
  optional RELAXED reliability profile, and the existing Lab failure/result UI.
- App identity remains `0.5.0.38 / 500038`; no version bump or tag is included.

### Implementation

- Replaced UI-bound free-form failure lists with structured
  `StrictFailureDiagnostics` while preserving every existing typed failure
  code.
- Added final stabilization-window and production reliability observations,
  thresholds, draw counts, row/lag context, fingerprints, diagnostic IDs, and
  bounded numerical operation details.
- Added retry attempt to deterministic sampling identity. STRICT retry keeps
  the prepared model and policy but changes the reproducible chain trajectory.
- Added a fixed user-triggered RELAXED policy only for convergence, lag mixing,
  and Monte Carlo precision failures. Numerical, Phase A, variation, metadata,
  representation, stale, and cancellation failures cannot request it.
- Added a second failure action and a small persistent RELAXED result notice;
  no separate result screen or general Lab layout redesign was introduced.

### Preserved behavior

- STRICT APP_RUNTIME values and policy fingerprint remain unchanged.
- Phase A, multi-lag BVAR, likelihood, priors, group-Horseshoe mathematics,
  tau0, observation-space kernel, Sigma/B order, and Rao-Blackwellized lag
  posterior are unchanged.
- Existing short-history behavior remains reason-aware; no universal
  8/12/24/32-week model gate was introduced.

### Verification

- `./gradlew.bat --version`: passed with Gradle 9.3.0 and Android Studio JBR.
- `:app:compileDebugKotlin`: passed.
- Focused Strict Bayesian and Compose UI group: 38 tests passed.
- `:app:testDebugUnitTest`: 1,181 tests passed; 0 failures, 0 errors, 0 skipped.
- `:app:assembleDebug`: passed and produced
  `app/build/outputs/apk/debug/app-debug.apk`.
- `scripts/validate_protocol_docs.py`: passed for 8 families and 34 protocols.
- `tools/check_time_series_numeric_sources.py`: passed.
- `tools/time_series_reference/generate_phase_a_fixtures.py`: completed with
  `statsmodels 0.14.6`; only environment/source-provenance and floating-point
  tail rewrites were produced, so those unrelated fixture changes were not
  retained.
- No Windows JBR/KAPT blocker reproduced in this run.

## 2026-08-22 - selectable relaxed Bayesian analysis and failure export

### Baseline and scope

- Baseline: `a792efc8438e9964593e4802728b05bcfac146fd`, latest `origin/main`.
- Task branch: `codex/selectable-relaxed-bayesian-mode-export`.
- App identity remains `0.5.0.38 / 500038`; no tag or version bump is part of
  this feature task.
- Audited the protocol registry. The Lab architecture remains a referenced
  evidence document rather than a registry-managed calculation family, so no
  new protocol family or registry entry was created.

### Implementation

- Added analysis-level STRICT/RELAXED mode across UI, ViewModel, coordinator,
  service, Phase A planning, sampler selection, results, failures, and
  fingerprints. Mode changes are explicit; retry preserves mode.
- Extended the existing canonical transformation authority for RELAXED
  `INCONCLUSIVE` fallback using the adapter's single family semantic map.
  Supported and unsupported diagnostic meanings remain unchanged.
- Added versioned deterministic prefit control reduction after canonical
  optional/Pmax degradation. Removed controls are excluded from rebuilt auto
  candidates. The canonical adapter/planner recomputes rows, scaling, source
  grouping, tau0, and materialized input identities for every attempt.
- Replaced global failure-code UI eligibility with typed relaxation routes.
  Added structured common-row attempts and actual failed-functional MCMC
  attribution.
- Added persistent RELAXED result disclosure, actual relaxation details, and a
  pure bounded failure TXT formatter wired to SAF `CreateDocument(text/plain)`.
  BuildConfig records `GITHUB_SHA`, local HEAD, or `unknown`; no storage
  permission or raw workout export was added.

### Preserved boundaries

- STRICT APP_RUNTIME constants and fingerprint
  `caad4a0b3a7f5336596c5a713173aa1cc79d7731b6715ccb1e44cd8eb7851199`
  are unchanged.
- No second Phase A pipeline, transformation table, Bayesian equation, prior,
  tau0 formula, scaling rule, common-row minimum, or numerical jitter was
  introduced. X, Y, support, and requested horizon are never removed.

### Verification

- Android Studio JBR / Gradle 9.3.0 wrapper check: passed.
- `:app:compileDebugKotlin`: passed.
- Focused representation, relaxed planning/control, coordinator/retry,
  sampling-policy, diagnostics, formatter, availability, and Compose UI group:
  52 tests passed with 0 failures, errors, or skipped tests.
- Full `:app:testDebugUnitTest`: 1,189 tests passed with 0 failures, errors, or
  skipped tests.
- `:app:assembleDebug`: passed and produced
  `app/build/outputs/apk/debug/app-debug.apk`.
- `scripts/validate_protocol_docs.py`: passed for 8 families and 34 protocols.
- `tools/check_time_series_numeric_sources.py`: passed.
- `tools/time_series_reference/generate_phase_a_fixtures.py`: passed with the
  independent NumPy/SciPy/statsmodels environment. Only environment/source
  provenance and floating-point tail rewrites were produced, so those
  unrelated fixture changes were not retained.
- Final commit and remote branch/main SHAs are recorded by the task closeout;
  app identity remains unchanged and no tag is created.

## 2026-08-22 - non-blocking automatic Strict Bayesian analysis

### Baseline and product decision

- Baseline local and `origin/main`:
  `db17651bf0537eb90f836d710a9e4de6ad829cc2`; the worktree was clean before
  this task.
- Task branch: `codex/bayesian-nonblocking-auto-adjust`.
- App identity remains `0.5.0.38 / 500038`; no version bump or tag is part of
  this redesign.
- Product semantics now separate result availability from sampling diagnostic
  quality. A mathematically finite interpretable posterior is Available even
  when strict or relaxed diagnostic targets are missed.

### Architecture and behavior

- Replaced the app-boundary Success/Failure result path with
  `Available`/`Unavailable`. Sampling assessment is independently `STRICT`,
  `RELAXED`, `LIMITED`, or `NOT_APPLICABLE`.
- Removed the pre-analysis STRICT/RELAXED selector and manual relaxed-result
  rescue. One Analyze action runs the strict policy first and continues the
  same model/chains within the approved relaxed budget when needed.
- Preserved STRICT criteria (4 chains, R-hat < 1.01, ESS >= 100, MCSE/SD <=
  0.10, two passes, stabilization cap 2,000) and RELAXED criteria (4 chains,
  R-hat < 1.05, ESS >= 50, MCSE/SD <= 0.20, one pass, cap 4,000). Production
  and precision maxima remain 5,000 and 10,000 draws per chain.
- Kept every v0.7 likelihood, prior, Horseshoe, tau0, lag, Sigma/B, and
  Rao-Blackwellized posterior equation unchanged. Automatic sampling extension
  preserves prepared-input, design, source grouping, row/scaling, and sampling
  identity.
- Automatic Phase A order is approved semantic representation fallback,
  canonical optional-candidate/Pmax degradation, then deterministic removable
  controls one at a time with full Phase A reconstruction. X, Y, horizon, and
  `minimumCommonRows=3` are never reduced. Conditional-RPE no-exposure
  `NOT_APPLICABLE` cells share canonical zero-carrier usability.
- Added immutable ordered adjustment provenance and bounded final-four sampling
  windows. Diagnostic misses annotate finite results; numerical SPD,
  non-finite posterior, missing/constant required X/Y, unsupported required
  representation, infeasible rows, cancellation, stale execution, and internal
  failures remain true unavailable blockers.
- Generalized the failure-only formatter into `BayesianAnalysisReport`. UI
  detail and SAF TXT export use the same report for STRICT, RELAXED, LIMITED,
  and unavailable outcomes. Raw workout history is not included.
- Compose now shows one Analyze action, compact diagnostic classification,
  adjustment count, posterior values for every Available result, scrollable
  detail at 360dp/fontScale 1.3, and `분석할 수 없음` only for true blockers.

### Documentation and protocol audit

- Updated `docs/bayesian_time_series_lab_architecture.md`,
  `docs/strict_bayesian_lab_app_integration.md`, `docs/README.md`, and appended
  a historical supersession to
  `docs/v0.5.0.38_strict_bayesian_reliability_retry_release_notes.md`.
- Repository-wide stale-term search covered STRICT, RELAXED, failure, retry,
  Korean relaxed/failure wording, R-hat, ESS, MCSE, lag mixing,
  `CreateDocument`, Success, source summaries, and reliability-gated wording.
  Remaining selectable-mode text is confined to explicitly historical
  worklog/release-note sections followed by the current supersession.
- `docs/analysis_algorithm_design.md` was audited and contains no current
  Strict Bayesian Lab runtime contract requiring amendment.
- `docs/protocols/README.md` and `protocol_registry.json` were audited. The Lab
  remains intentionally outside a separately registry-managed protocol family;
  its architecture document is only supporting evidence for the existing
  strength-performance family, so registry ownership/version metadata is
  unchanged.

### Verification

- First Gradle wrapper check used Android Studio JBR and repository-local
  `.gradle-user-home`: passed (Gradle 9.3.0).
- Focused Strict Bayesian/service/coordinator/report/Compose suite: 46 tests,
  0 failures.
- Full `:app:testDebugUnitTest`: 1,190 tests, 0 failures, 0 errors, 0 skipped.
- `:app:assembleDebug`: passed; produced
  `app/build/outputs/apk/debug/app-debug.apk`.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `scripts/validate_protocol_docs.py`: passed for 8 families and 34 protocols.
- `tools/check_time_series_numeric_sources.py`: passed.
- Independent Phase A NumPy/SciPy/statsmodels generator: passed. Its
  environment/provenance-only fixture rewrites were not retained because no
  Phase A numerical contract changed.
- Sandboxed KAPT initially failed while closing Gradle transform JARs with
  Windows `AccessDeniedException`; the same source compiled and all tests
  passed under the user-approved full-access execution.
- Final commit SHA is the commit containing this entry and is recorded in Git
  history and the task closeout. Final branch/main push state is verified after
  commit; no tag is created.

## 2026-08-22 - Bayesian response explanation and IRF presentation

### Baseline and scope

- Baseline local and `origin/main`:
  `a5b8fd71cfa4491a0cd480fdb7a35d37e3a940ad`; the worktree was clean.
- Task branch: `codex/bayesian-response-presentation`.
- This is a read-only presentation change. App identity remains
  `0.5.0.38 / 500038`; no version bump or tag is planned.

### Production shock audit and implementation

- `BvarDesignMatrixMaterializer` standardizes transformed focal X as
  `(value - mean) / sampleStandardDeviation` over canonical common source
  weeks. `StrictBayesianV07Kernel.focalResponse` applies a positive one-unit
  standardized focal-X change, recursively propagates the existing lagged Y
  dynamics, restores each Y scale, and applies the existing inverse
  transformation. The current path does not use the legacy Cholesky shock.
- Added read-only `StrictLabShockDefinition` and one result-owned
  `StrictLabResponsePresentation`. No original-unit shock is fabricated.
- Added a small pure deterministic factory for increasing, decreasing, and
  zero-crossing interval language, largest absolute median horizon,
  RELAXED/LIMITED cautions, and non-causal lag interpretation.
- Added one Compose Canvas per Y using only existing response points: median
  line/points, 80% interval, zero line, zero-inclusive range, and emitted
  horizon labels. No smoothing, horizon zero, or mixed Y scale was added.
- Extended `BayesianAnalysisReport` with `SHOCK DEFINITION`, `RESPONSE
  INTERPRETATION`, `HORIZON RESPONSE`, and `LAG INTERPRETATION`. UI detail and
  TXT consume the same result-owned presentation object and retain raw official
  lag probabilities and technical provenance.

### Frozen numerical boundary and governance

- No strict Bayesian kernel, estimator equation, prior, tau0, Phase A,
  common-row/scaling rule, response recursion, inverse transform, RNG,
  sampling policy, diagnostic threshold, or automatic adjustment behavior was
  changed.
- `docs/protocols/protocol_registry.json` and `docs/protocols/README.md` were
  audited and intentionally left unchanged. The Lab remains an architecture
  and app-integration contract rather than a separate registry-managed
  protocol family.

### Verification

- First Gradle wrapper check used Android Studio JBR and repository-local
  `.gradle-user-home`: passed (Gradle 9.3.0).
- Focused interpretation/report/360dp Compose and deterministic Bayesian
  regression suite: 31 tests, 0 failures.
- Full `:app:testDebugUnitTest`: 1,195 tests passed. The first sandboxed run
  failed 316 Robolectric tests while `MavenArtifactFetcher` could not access
  its remote artifacts; the same suite passed after rerunning with network
  access, confirming this was an environment failure rather than a product
  regression.
- `:app:assembleDebug`: passed; produced
  `app/build/outputs/apk/debug/app-debug.apk`.
- `scripts/validate_protocol_docs.py`: passed for 8 families and 34 protocols.
- `tools/check_time_series_numeric_sources.py`: passed.
- Independent Phase A NumPy/SciPy/statsmodels generator: passed. Generated
  numerical fixture content matched; source-commit-only fixture rewrites were
  intentionally not retained because this task did not change Phase A.
- Final commit, push, and main SHAs are recorded in the task closeout.

## 2026-08-22 - 0.5.1 UI/UX refinement release

### Baseline and invariant

- Baseline local and `origin/main`:
  `a64cdd831bb54ba5619e270008612c39572bb333`; the worktree was clean.
- Task branch: `codex/ui-ux-release-051`.
- Presentation/UI behavior changed. Analysis and canonical metadata semantics
  did not change.
- Protocol registry ownership is unchanged because this release adds no
  calculation, threshold, stableKey, or metadata semantic authority.

### Feature commits

- `013a337 feat(record): preserve exercise search across date editing`
  hoists saveable calendar search state, limits navigation to explicit active
  result taps, consumes the request once, and highlights the first confirmed
  matching entry. Focused search/calendar tests passed.
- `eb67123 fix(record): keep set field order stable after confirmation` keeps
  ordinary weighted rows in `reps -> kg -> RPE` order. Focused layout and set
  tests passed.
- `9260a1e feat(record): support drag reorder for daily exercises` adds
  header-only long-press drag, a `displayOrder`-only Room transaction, durable
  local manual-order protection, and no analysis refresh. Focused gesture,
  Room, ordering, and mutation tests passed.
- `59c6a74 feat(timer): add persistent bottom rest timer bar` adds the root
  bottom bar, shrinking progress, final-five-second emphasis, finished state,
  run-scoped dismissal, and explicit Record target navigation. Timer timing and
  completion semantics are unchanged. Focused timer/navigation tests passed.
- `c6af7ba feat(assets): replace exercise images with stable-key assets` adds
  250 deterministic 384px PNG replacements and retains six fallback images.
  One approved duplicate uses the user-selected `ex_f6703b06` source; longest
  exact canonical stableKey resolves nested suffixes. Mapping is applied only
  by the exercise-detail UI, so canonical objects/revisions remain unchanged.
  Focused image, repository, and metadata revision tests passed.
- `0c383f7 feat(analysis-ui): add vertical zoom to strength trend charts` adds
  bounded two-finger Y zoom and axis reset only for persistent strength history
  charts. Source series, posterior values, line width, and point radius are
  unchanged. Focused chart and 360dp/fontScale 1.3 tests passed.

### Asset and regression audit

- Images: 190 files / 24,232,100 bytes before; 256 files / 37,352,067 bytes
  after. Source set: 251 PNGs, 250 unique replacements, 0 unmatched source
  files, one approved duplicate, six retained fallbacks, and one unchanged
  no-image identity (`ex_eaea872c`).
- Debug APK: 51,380,465 bytes before; 64,560,764 bytes in the final 0.5.1
  build.
- Canonical metadata asset diff: none. StableKeys, semantic revision, display
  revision, and exercise seed revision remain at baseline values.
- Manual order changes only `displayOrder`; workout chronology, values,
  timestamps, source identity, posterior replay, and analysis invalidation are
  unchanged.
- Timer foreground state does not alter end time, countdown, notification,
  sound, vibration, or controller stop behavior.
- Vertical zoom changes only the viewport and never mutates chart data.

### Full verification before release commit

- Android Studio JBR and repository-local `.gradle-user-home`; Gradle 9.3.0.
- Final full `:app:testDebugUnitTest`: 1,217 tests, 0 failures, 0 errors, 0
  skipped.
- `:app:compileDebugAndroidTestKotlin`: passed.
- `:app:assembleDebug`: passed; debug APK produced.
- `scripts/validate_protocol_docs.py`: passed for 8 families and 34 protocols.
- `tools/check_time_series_numeric_sources.py`: passed.
- `git diff --check`: passed.
- The first full-test attempt detected image presentation paths entering the
  canonical metadata revision. The image commit was corrected to resolve paths
  only in the detail UI; metadata contract tests and the final full suite then
  passed with the canonical revision unchanged.
- Release identity is `0.5.1 / 501000`; final release commit and remote main
  SHA are recorded by the task closeout.

## 2026-08-22 - Rest timer foreground dismissal restore hotfix

- Cause: foreground dismissal used controller-local `runId`, which can be
  reused after Activity/controller restoration and hide a different active
  timer.
- Change: dismissal now stores a deterministic presentation identity composed
  of `endAtEpochMillis`, `targetRecordDate`, `targetEntryId`, and `targetSetId`.
  The X button still hides only the foreground bar and never stops the timer.
- Scope: `MainActivity`, `RestTimerForegroundBarPolicy`, its focused tests, and
  this release documentation. Timer timing, notifications, sound, vibration,
  workout semantics, analysis, and metadata are unchanged.
- Verification: focused timer tests 7/7, full unit tests 1,219/1,219,
  `:app:assembleDebug`, and `git diff --check` passed. Version remains
  `0.5.1 / 501000`.

## 2026-08-23 - Persistent-strength 2D plot-area zoom

- Replaced the persistent-strength Y-only viewport with bounded X/Y viewport
  mapping anchored to the two-finger centroid. The same gesture pans the plot;
  one-finger page scrolling remains unconsumed.
- Visible date labels follow the X viewport, out-of-range geometry is clipped,
  and reset restores the full date domain plus automatic Y range.
- Plot data, posterior calculations, interval values, source series, line
  width, and point radius are unchanged. Focused chart tests passed 26/26.

## 2026-08-23 - Persistent-strength presentation identity localization

- Baseline: `a56d636`, after the independently revertable 2D plot-area zoom
  commit. App identity remains `0.5.1 / 501000`.
- Cause: persistent-strength UI paths composed `displayNameKo` into selector,
  current-row, legend, chart, accessibility, Lab and weighted total-load text
  before localization, while local details rendered stored Korean names.
- Change: the existing localization generator now binds the four enabled
  strength targetKeys to approved exact resources. Presentation resolves those
  identities first, composes outer semantic labels second, and resolves
  built-in local exercise details by stableKey. Custom names pass through.
- Audit closure: a fresh current-baseline audit exposed 93 pre-existing
  presentation literals outside this screen. They were registered through the
  existing deterministic generated-English baseline route; Strict Bayesian
  source edits only separate surrounding spaces and preserve final Korean text
  and all numerical behavior.
- Invariants: persistent-strength chart points, intervals, observations,
  dates, seriesKey, colorKey, posterior values, registry semantics, evidence,
  stableKeys and targetKeys are unchanged.
- Verification: focused Kotlin tests and all 10 localization generator/audit
  tests passed. Full unit, Android-test compilation, assemble, protocol and
  numerical-authority results are recorded after final validation.

## 2026-08-24 - Exercise image remap and approved generic identity cleanup

- Remapped the complete canonical exercise inventory to 253 stable-key image
  assets and normalized every mapped PNG to 384 x 384. Added the supplied
  machine fly, dumbbell curl, inverted row, and one-arm inverted row images;
  existing assets remain the fallback when no replacement was supplied.
- Restored `ex_e159d15a` (inverted row) as a selectable BODYWEIGHT exercise
  without inventing ring or suspension equipment. Kept `ex_d9084b5e`
  (one-arm inverted row) as history-only and mapped its supplied image.
- Approved core semantics are explicit: weighted pull-up `ex_e41f4c2b`,
  inverted row `ex_e159d15a`, and historical one-arm inverted row
  `ex_d9084b5e` resolve to `HIDDEN_MODERATE`. Existing one-arm ring and
  suspension-row variants retain their reviewed `HIDDEN_HIGH` relations.
- Retired five superseded generic identities and routed program persistence to
  their approved concrete replacements: hip adduction to machine hip
  adduction, pull-up to weighted pull-up, one-leg Romanian deadlift to its
  dumbbell variant, reverse curl to barbell reverse curl, and preacher curl to
  dumbbell preacher curl. Historical workout rows remain available to analysis;
  startup migration changes only program-item references.
- Canonical inventories now contain 253 identities: 242 selectable and 11
  history-only. Every identity has exactly one image mapping. Metadata,
  localization, tissue-prior, and generated contract artifacts were regenerated
  from their canonical sources rather than patched only at runtime.
- ProgramBuilder parity remained stable: 307 golden rows matched exactly after
  applying only the approved stable-key replacement map. Week count, selected
  weekdays, daily time, badminton-to-strength ratio, and resulting schedule
  structure did not otherwise change.
- Verification: metadata authority tests 9/9, localization tests 10/10,
  focused image/identity/core/backup/program tests passed, full
  `:app:testDebugUnitTest` passed 1,229/1,229, and `:app:assembleDebug` passed.
  Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (67,856,885 bytes).
- This implementation phase does not change the app version; the release
  identity is updated separately after the verified feature commit.

### Release closeout

- Feature commit: `c4cbaee feat(metadata): reconcile exercise identities and image assets`.
- Final release identity: `0.5.1.1 / 501001`.
- Final release APK: `app/build/outputs/apk/debug/app-debug.apk`
  (64,933,567 bytes); `aapt` confirmed version `0.5.1.1 (501001)`.
- The version bump and release note are intentionally isolated in the final
  release commit. No tag is created unless separately requested.

## 2026-08-26 - Canonical strength posterior, scoped discomfort, and app identity

- Canonical bench press, back squat, conventional deadlift, and weighted
  pull-up strength-intensity weeks now consume the latest weekly
  `posteriorMedianKg` from the existing persistent Bayesian summary. These
  targets never mix in or fall back to Epley; other eligible exercises retain
  the existing Epley estimate.
- Daily check-ins now persist one canonical joint-complex stable key. Database
  version 30 adds the nullable field through `MIGRATION_29_30`; CSV backup and
  restore preserve it while older rows and backups remain valid with `NULL`.
- A discomfort score of 4 or 5 applies `CAUTION` or `BLOCK` only to load units
  belonging to the selected joint complex. Without a valid selection, no
  tissue score changes and connective-tissue analysis shows an informational
  global warning instead. A selected location without a discomfort score has
  no penalty.
- Connective-tissue safety copy now describes scores as relative training
  references, not tissue-damage estimates, injury probabilities, or medical
  diagnoses, and directs users to prioritize actual pain or instability.
- Project name and display name changed from `WhatYouGottaTrain` to
  `WhatYouGottaDo`; application ID changed from
  `com.whatyougottatrain.app` to `com.whatyougottado.app`. The Kotlin namespace
  remains `com.training.trackplanner`. This application-ID change creates a
  separate Android app identity and is not an in-place update of installations
  using the old ID.
- Version remains `0.5.1.2 / 501002`; this feature work does not bump it.
- Verification: final `:app:testDebugUnitTest` passed 1,244/1,244;
  `:app:assembleDebug` and Android-test compilation passed; the focused
  29-to-30 Room migration test passed 1/1 on `Medium_Phone` AVD; localization
  audit generation/check and its 10 tests passed; `git diff --check` passed.
  Running the complete historical migration class also reproduced its existing
  24-to-25 `single_leg_rdl` versus `dumbbell_single_leg_rdl` expectation
  mismatch (1 failed, 19 passed, 1 skipped), which is present on the starting
  main branch and is outside this change.

## 2026-08-26 - Same-day posterior source for daily OFI e1RM

- Daily OFI no longer calculates Epley e1RM for the four canonical strength
  anchors. A confirmed canonical exercise contributes its persistent
  `posteriorMedian` only when the posterior point has the same session date as
  that performed exercise.
- No previous-day or same-week posterior is carried into another date, and a
  missing same-day canonical posterior does not fall back to Epley. Other
  `ESTIMATED_1RM` exercises retain the existing Epley behavior.
- Verification: focused daily-fatigue, analysis-summary, and performance-trend
  tests passed; final `:app:testDebugUnitTest` passed 1,246/1,246;
  `:app:assembleDebug` and `git diff --check` passed. Version remains
  `0.5.1.2 / 501002`.

## 2026-08-26 - Weekly canonical posterior performance gate

- Weekly strength intensity now includes a canonical lift's posterior only
  when that exact stable key has at least one confirmed set in the same week.
  Proxy and accessory work can still update the Bayesian model, but cannot by
  itself create a weekly squat, bench press, deadlift, or weighted pull-up
  posterior entry.
- A direct canonical performance enables the week's posterior regardless of
  whether it occurred before or after proxy work. Noncanonical Epley behavior,
  canonical no-fallback behavior, and same-day daily OFI semantics are
  unchanged.
- Verification: the focused `PerformanceTrendEngineTest` suite passed 27/27,
  including proxy-only, direct-performance, week-ordering, and all four
  canonical-key gate cases; `:app:assembleDebug` and `git diff --check` passed.
  The full unit run executed 1,251 tests: 1,233 passed and 18 existing Room
  backup/restore tests could not link Robolectric's SQLite native DLL in the
  sandbox. Before the local Robolectric repository was selected, 335 tests
  also failed only because network access prevented its cached Android runtime
  artifact from being resolved.

## 2026-09-03 - Independent record-based personalized program builder

- Preserved the legacy `ProgramAutoBuilder` path and added an independently callable confirmed-history planner below it in Plan UI.
- Implemented cutoff-safe snapshot construction, observed-behavior versus explicit-intent separation, conditional questions, adaptation-gap analysis, reviewed stableKey selection, 2-6 week horizons, strength-style detection, exact set materialization, projection validation, and persisted decision provenance.
- Reused the existing editor/save/apply pipeline only after generation succeeds; failure keeps existing editor state and retry cannot fall back to the legacy path.
- Classified planner preferences and decisions as portable user state in CSV backup/restore while retaining conservative local ownership for infrastructure metadata.
- Version remains `0.5.1.4 / 501004`; this implementation does not bump it.
- Verification: 29 named reference personas plus focused invariants passed; the full unit suite passed 1,286/1,286; `assembleDebug`, localization generation/audit (10/10), and `git diff --check` passed. The APK was installed on `Medium_Phone` and the new button order plus explicit no-history failure were inspected on-device.

## 2026-09-04 - Record-based planner v0.10

- Started from audited baseline `4409a73eba2a970955071e9dd80ceb93443f99c4` and kept the legacy `ProgramAutoBuilder`, save/apply semantics, canonical metadata, OFI, readiness, tissue and Objective V2 authorities unchanged.
- Ported the supplied v0.10 reference semantics into the production Kotlin path: fixed 56-day style/feature/posterior windows, 28+28 badminton comparison, weekly court-load normalization, per-anchor adaptation transitions, separate structure/dose treatments, finite resistance allocation, separate structured-drill dose and strongest-latest-week load reference.
- Added the two-phase prepare/answer-all/generate contract, AUTO days/weeks, material intent execution, timestamp/profile-bound strength preference reuse, and no synthetic future-week progression.
- Preserved the 29 named regression personas and added 15 focused v0.10 unit tests. Updated the real-backup helper to use preflight once and prepared generation once.
- Regenerated Korean/English localization authority assets for all new user-visible planner strings and updated `PROGRAM-BUILDER-OVERVIEW` to protocol version `3.0.0`.
- Verification: supplied Python reference suite passed 22/22; Kotlin `testDebugUnitTest` passed 1,304/1,304 including the external format-12 real-backup E2E; localization tests passed 10/10 with zero unexplained leaks; protocol validation and `assembleDebug` passed.
- Verified implementation commit: `4112b599075008ea27a6671e27f0b20f0313e57d` (`feat(planner): implement record-based planner v0.10`).

## 2026-09-04 - Record-based planner v0.10.1 correctness closure

- Started from exact latest `origin/main` baseline `3a95f2d2ebd25850476cbb89f35173419b282bdb` and kept the legacy `ProgramAutoBuilder` untouched.
- Corrected per-anchor multi-day placement and two-day variant reduction, finalized budget/fingerprint after priority-aware projection repair, carried continuous 56-day canonical posterior change and observation count into transitions, and replaced Persona 28 with same-history comparative treatment assertions.
- Ordered gap truncation by the existing priority, removed the unexplained four-set floor, retained only feasible anchor minima, and limited documented expansion to favorable low-dose cases with a selected HIGH resistance gap.
- Added visible, reversible record-based AUTO/manual controls for 2..5 days and 2..6 weeks while preserving wider legacy controls and the non-authoritative record-based ratio contract.
- Intentionally preserved global gap pressure, active-week resistance baseline, the provisional two-bout structured badminton default, conservative `provenTwice` progression, and all existing style/dose thresholds. Android app version and Room schema were not changed.
- Planner runtime protocol is `RECORD_BASED_PLANNER_0.10.1_KOTLIN_2`; canonical protocol is `PROGRAM-BUILDER-OVERVIEW 3.0.1`.
- Completion-gate behavior covered ordinary straight sets, HLM, two concurrent HLM anchors, DUP, favorable/pressured Madcow, sparse no-gap and HIGH-gap plans, multiple gap priorities, short-session structured badminton, and exact tissue-restricted versus unrestricted anchors. Week-one distributions, set totals, variants and decision provenance were asserted from final skeletons rather than compilation alone.
- Verification: focused planner suites passed; full `testDebugUnitTest` ran 1,313 tests across 237 suites with 0 failures, 0 errors and one opt-in skip while the backup variable was unset. The skipped real-backup E2E then passed separately against the supplied 7.6 MB format-12 backup with `WGTD_REAL_BACKUP_PATH` configured. `assembleDebug` passed. Localization generation/audit passed with zero unexplained leaks and 10/10 Python tests; protocol validation passed for 8 families and 34 protocols; `git diff --check` passed.

## 2026-09-04 - Record-based planner v0.11 exposure representation

- Started from exact latest `origin/main` baseline `517f43d5743daccf431d87af31870a2bcf65bb53` and kept legacy `ProgramAutoBuilder`, global metadata, OFI, readiness, tissue, strength posterior and Objective V2 coefficient/RPE authorities unchanged.
- Replaced binary movement-presence gap detection with explicit `MovementExposureRepresentation` and `BadmintonObjectiveRepresentation` evidence over adjacent cutoff-anchored 28-day windows and four rolling seven-day confidence bins. Comparisons use normalized personal shares plus conservative peer medians; `.25` and `.50` remain centralized engineering outlier rules and do not claim physiological sufficiency or optimal dose.
- Added typed planner activity-domain resolution for resistance, structured badminton drills, athletic-performance drills, generic court sessions and other rows. Plyometric, ankle-SSC and deceleration work no longer inflates resistance working-set baselines, while loaded strength-authority exercises remain resistance where applicable.
- Preserved weighted Objective V2 evidence separately from exact DIRECT exposure. DIRECT drop remains factual evidence, never-direct exposure is an optional non-pressure developmental observation capped at one item, and automatic direct remediation requires both an exact DIRECT relation and a reviewed or legitimate recent prescription.
- Added separate athletic-performance and badminton-drill bout budgets, single resistance/badminton foundational on-ramps, richer gap/decision provenance and backward-compatible decision JSON. No Room migration or Android version change was required.
- Added the deterministic Python v0.11 reference and golden fixture, Kotlin/Python parity coverage, authority/classification/window/direct-prescription guards, and retained the 29-persona final-skeleton matrix plus all v0.10.1 correctness tests.
- Planner runtime protocol is `RECORD_BASED_PLANNER_0.11.0_KOTLIN_1`; canonical protocol is `PROGRAM-BUILDER-OVERVIEW 3.1.0`.
- Verification: focused v0.11/v0.10.1/29-persona suites passed 41/41; the full forced `testDebugUnitTest` run passed 1,320 tests with 0 failures and one expected opt-in real-backup skip across 238 suites. The supplied 7.6 MB format-12 real-backup E2E passed separately. `assembleDebug` passed. Localization generation/audit passed with zero unexplained leaks and 10/10 Python tests; protocol validation passed for 8 families and 34 protocols; Python golden validation and `git diff --check` passed.

## 2026-09-04 - Record-based planner v0.11.1 correctness patch

- Started from exact latest `origin/main` baseline `be70308a79dd1cc76cec55d04dce9d4852f054d1` and limited production changes to the requested planner correctness boundary.
- Locked transition-pressure behavior to gaps whose explicit `contributesTransitionPressure` flag is true; non-pressure developmental observations remain selectable evidence without altering transition structure or dose.
- Corrected tissue recovery mapping so `MODERATE` contributes `0.30`, retained `ELEVATED` as a compatibility alias for the same value, and left all other recovery logic and thresholds unchanged.
- Extended the deterministic Python fixture with raw-history badminton cases and verified Kotlin parity through the production `BadmintonObjectiveRepresentationAnalyzer`, including direct drops, never-direct evidence, sparse bins, peer-only evidence, supportive transfer and unrelated court activity.
- Planner runtime protocol is `RECORD_BASED_PLANNER_0.11.1_KOTLIN_1`; canonical protocol is `PROGRAM-BUILDER-OVERVIEW 3.1.1`. No Room schema, Android app version or user-visible localization changed.
- Verification: Python golden validation passed; focused v0.11/v0.10.1/29-persona suites passed 44/44; full `testDebugUnitTest` ran 1,324 tests with 0 failures and one expected opt-in real-backup skip across 238 suites. The supplied 7.6 MB format-12 real-backup E2E passed 1/1 separately. `assembleDebug`, localization authority/audit and 10/10 localization tests, protocol validation for 8 families and 34 protocols, and `git diff --check` passed.

## 2026-09-20 - Regional frequency prescription provenance verification

- Implementation commit: `44a952a5483694f05c21f1ef406a6e8fbec33aab` (`fix(planner): preserve regional prescriptions through frequency expansion`).
- Start SHA: `8f54c2ce709eab27d04448c4040f093d25c8e15a`.
- Protocol: `PROGRAM-BUILDER-OVERVIEW 3.26.0`. CONTROL remains the production default; frozen authority hashes and observation-only finalization were preserved.
- Exact `stableKey + selectionRole` prescription authority now survives finite-capacity tracing. Typed regional provenance permits only subsets of the carried prescription during frequency expansion and rollback; ordinary CONTROL demand retains its canonical prescription path.

### Core regression results

Both tests passed through actual frequency expansion with algorithm 3 days and explicit user 5 days:

| Target | Authorized prescription | Base funded | Remaining / expanded | Final compatible units | Shortfall |
|---|---|---|---|---:|---:|
| LOWER_KNEE HYPERTROPHY | 3 x 10 @ 70 kg | 1 x 10 | 2 x 10 @ 70 kg | 3 | 0 |
| POSTERIOR_CHAIN STRENGTH | 3 x 4 @ 120 kg | 1 x 4 | 2 x 4 @ 120 kg | 3 | 0 |

One-unit slices also preserve exact reps, load, rest and weight-source semantics. The tests check role identity, ordinary-demand fallback, canonical authorized scheduling and final regional projection.

### Required local test results

The focused run included the real-backup comparison with its external private input enabled. No backup contents or personal program output are included in this log.

| Test class | Tests | Failures | Skips |
|---|---:|---:|---:|
| AthleteNeedsProfileTest | 19 | 0 | 0 |
| AuthorizedPipelineInvariantTest | 2 | 0 | 0 |
| FrequencyDemandProvenanceTest | 3 | 0 | 0 |
| FrequencyExpansionPlannerTest | 11 | 0 | 0 |
| PersonalizedPlannerParityTest | 10 | 0 | 0 |
| PostGenerationAuthorityFreezeTest | 1 | 0 | 0 |
| RegionalAuthorityTest | 7 | 0 | 0 |
| RegionalFrequencyPrescriptionTest | 2 | 0 | 0 |
| TargetStimulusPlanTest | 17 | 0 | 0 |
| TrainingStateParityTest | 8 | 0 | 1 |
| PlannerIsolationArchitectureTest | 5 | 0 | 0 |
| TrainingStateRealBackupComparisonTest | 1 | 0 | 0 |

- Focused total: 86 tests, 0 failures, 1 expected optional private-Python-artifact skip.
- `TrainingStateRealBackupComparisonTest`: PASS with the supplied external backup. Production CONTROL and comparison CONTROL matched for all generated rows and the generation fingerprint. Backup save/restore checks passed, preserving imported week annotations.
- Standard complete `testDebugUnitTest`: PASS, 1,875 tests across 305 classes, 0 failures, 4 optional skips. The standard run omitted private backup input; the required comparison was executed separately with that input.
- Standard skips: `FrequencyExpansionRealBackupTest`, `RealBackupPersonalizedPlannerE2eTest`, `TrainingStateRealBackupComparisonTest`, and the optional private-artifact case in `TrainingStateParityTest`.
- `assembleDebug`: PASS.
- `python scripts/validate_protocol_docs.py`: PASS (9 families, 36 protocols).
- `node --test tests/community_sharing.test.mjs tests/cloud_backup_current.test.mjs`: 9 PASS, 0 failures.
- `git diff --check`: PASS.

### Failures and environment limitations retained for review

- An additional opt-in `RealBackupPersonalizedPlannerE2eTest` failed its assertion `Explicit anti-rotation assistance must actually execute` when the supplied backup was enabled in an initial broad run. This assertion was not weakened or changed. The passing standard suite skips that opt-in test, and does not erase this failure.
- Initial Windows runs encountered a CRLF-sensitive legacy-import architecture assertion and a crash in `robolectric-nativeruntime.dll`. Local legacy source line endings were normalized without a committed semantic/source diff. The successful full run used the installed JDK 17, one test class per JVM and two parallel forks through an external Gradle init script; repository build settings were unchanged.
- Gradle's initial Unix-domain loopback failure was resolved by using a short external socket temporary directory via `jdk.net.unixdomain.tmpdir`.
- Real-backup audit findings remain separate from the provenance fix: experimental regional base allocation overfunding and final feasibility concerns were observed. This verification does not endorse promotion of Program B.

### Final implementation CI

- [Android Debug Build #412](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/35485800652), push-triggered for `44a952a5483694f05c21f1ef406a6e8fbec33aab`.
- Validate canonical protocol documentation: SUCCESS.
- Run debug unit tests: SUCCESS.
- Assemble debug APK: SUCCESS.
- APK signer verification and upload: SUCCESS.
- Workflow conclusion: SUCCESS (completed 2026-09-20 UTC).
- Implementation push was non-force; working tree was clean and HEAD equaled origin/main after verification.
- 2026-09-21 — B1 ledger-backed stimulus-need correctness closeout: grouped one-source-one-task evidence with DIRECT precedence, kept GENERAL/LOW out of task credit, returned UNKNOWN for unavailable or mismatched ledgers while preserving valid-empty ABSENT, separated full final coverage from trace-reconstructed final-reflow distribution, and made task confidence evidence-owned. Direct/supportive prescription-incompatibility reasons are distinct; production planning consumers remain zero and no duplicate pre-final plan or extra DAO history query was added. Focused B1 tests pass 16/16; Stage A rebalancer regression passes 61/61 and ResidualCompletion passes 21/21. Protocol validation passes 9 families/36 protocols and `git diff --check` passes; Gradle `testDebugUnitTest` and `assembleDebug` remain blocked before task execution by the Windows Java loopback error.

## 2026-09-22 - Phase B1 final CI and correctness closeout

- Regenerated the compatibility-only metadata inventory with `tools/generate_metadata_analysis_contract_audit.ps1 -CompatibilityOnly`; the generated CSV/Markdown now include the current TEST references, including `AthleteStimulusNeedTest.kt`. A second generator run produced identical SHA-256 hashes.
- Preserved Stage A candidate-gate ordering and replaced the invalid total `dayProjectionCalls < candidates` assertion with the observation-only `candidateDayProjectionChecks` metric. The cheap-reject fixture records zero candidate projection checks, while the positive fixture records checks and preserves the exact selected action/skeleton.
- Removed mixed-scope top-level fields from `FinalStimulusNeedAuditResult`; full-program coverage is explicit, representative-week reflow evidence is nested under `finalReflowDistribution`, and compact JSON follows the same scope boundary. A real `PostSplitWeeklyReflow` test now attaches its production trace and compares reconstructed pre/post distributions with direct summaries.
- Added Robolectric B1 evidence coverage from `CanonicalExerciseMetadataRepository → StimulusExposureLedger → PlanningHistorySnapshot → StimulusNeedEvidenceIndexBuilder`, including canonical sentinels, generic-court separation, direct-strength response eligibility, and the one-source POWER/RFD multi-view contract.
- Focused direct verification: Stage A `BoundedDayRebalancerTest` 63/63 (cheap fixture: 2 candidates, 0 candidate projection checks, 0 accepted actions; positive fixture: 2 candidates, 1 candidate projection check, 1 accepted action); Stage B `AthleteStimulusNeedTest` 18/18; metadata audit 10/10; metadata generator deterministic; protocol validator 9 families/36 protocols; `git diff --check` passed. The Gradle focused test and `assembleDebug` commands remain blocked before task execution by the Windows Java loopback connection error, so GitHub Actions was not triggered by this unpushed closeout.

## 2026-09-22 - Phase B2 ledger-backed quality-dose shadow history

- Added a transient `historyStart` to the Phase A ledger builder. The actual generation path still performs one history DAO load and one ledger build, but starts the ledger at `min(cutoff - 55 days, oldest completed ISO-week start)` so the reviewed eight completed-week quality baseline is covered for Monday and midweek cutoffs. B1 queries retain their exact cutoff-relative `0..6`, `0..27`, `28..55`, and `0..55` windows.
- Added `LedgerBackedQualityDoseHistoryAnalyzer` as a shadow-only evidence source. It folds the same ledger set observations once per completed ISO week, applies the shared realized-prescription compatibility helper, resolves DIRECT before SUPPORTIVE, counts sessions by `(date, sessionStableKey)` and training days, records incompatible direct/supportive units, keeps court in its separate channel, and preserves the existing successful-dose fallback, quantile, frequency, and confidence mathematics.
- Attached the ledger-backed history and explicit legacy comparison reason codes to the existing `AthleteStimulusNeedProfile` audit payload with compact JSON. `QualityDoseHistory` remains the input to `TrainingDecisionPortfolioEngine` and `TargetStimulusPlanEngine`; no selection, prescription, placement, OFI, tissue, Room/schema, backup or cloud authority was changed. Added horizon, direct/supportive precedence, session/day identity, incompatible prescription, zero/unavailable, median/frequency and canonical integration coverage.
- Focused correction rerun and final CI: run `35670651771` for commit `4e9691ca` passed protocol validation, community/cloud contracts, whitespace, all `1,937` debug unit tests with `0` failures and `4` skips, debug APK assembly, CI signer verification and artifact upload. Local Gradle remains blocked before task execution by the Windows Java loopback error; the unrelated metadata audit still reports the pre-existing `META-SEED-CSV-FALLBACK` configuration gap.

## 2026-09-22 - Phase B3 canonical training decision portfolio shadow

- Added `StimulusTrainingDecisionPortfolioEngine` as an observation-only B3 layer over the existing B1 need decisions and B2 ledger-backed quality baseline summaries. Its quality matrix distinguishes personal direct baseline, valid completed-week history without direct baseline, and unavailable ledger evidence; supportive-only history is never promoted to direct baseline.
- Added separate quality/task strategy models, legacy-priority parity, need/baseline confidence separation, directional task semantics with no numeric task baseline authority, and a per-quality/per-task comparison against the unchanged legacy `TrainingDecisionPortfolio`. The compact B3 payload is attached under `AthleteStimulusNeedProfile.trainingDecisionPortfolioShadow` and does not duplicate B2 weekly evidence.
- Kept `QualityDoseHistory → TrainingDecisionPortfolio → TargetStimulusPlan` as the only target-plan input. No selection, prescription, regional, placement, frequency, OFI, tissue, reflow, production-output, Room/schema, backup or cloud authority changed; B4 target generation remains out of scope. Added focused matrix, confidence, supportive-only, task, comparison and compact-payload tests.
- Pushed implementation and compile correction to `main`: `c6c390d8` followed by `e8de3b95`. GitHub Actions run `35674582154` completed successfully for `e8de3b95`: protocol validation, community/cloud contracts, whitespace, full `testDebugUnitTest`, `assembleDebug`, CI signer verification and `WhatYouGottaDo-debug-apk` artifact upload all passed. The local Windows Gradle invocation remains blocked before task execution by the loopback connection error.

## 2026-09-22 - Phase B3 minimal verification closeout

- Corrected task comparison attribution: a task semantic difference caused by a changed Need now reports `ACTION_CHANGED_BY_CANONICAL_NEED`; a same-Need directional mismatch reports `ACTION_DIRECTIONAL_SEMANTICS_DIFFER`. `ACTION_CHANGED_BY_CANONICAL_BASELINE` remains quality-only because B3 has no canonical task baseline.
- Strengthened the task strategy matrix with exact assertions for every `TrainingNeedDecision`, added task semantic-match and Need-difference regression fixtures, and added real canonical B1 → B2 → B3 coverage using `CanonicalExerciseMetadataRepository`, `StimulusExposureLedgerBuilder`, `AthleteStimulusNeedEngine`, `LedgerBackedQualityDoseHistoryAnalyzer` and `StimulusTrainingDecisionPortfolioEngine`. Production planning behavior and authority flags remain unchanged.

## 2026-09-22 - Phase B4 canonical stimulus target plan shadow

- Added `StimulusTargetPlanEngine` as a separate B4 model family over the summarized B3 portfolio and B2 ledger-backed quality-dose bands. Personal baseline strategies copy the exact weekly Q25/median/Q75 direct-unit and direct-session envelopes; restore carries `PERSONAL_RESTORE_BASELINE`, hold/redistribute carry `PERSONAL_SUCCESSFUL_DOSE`, and no progression or reduction multiplier is introduced.
- Added explicit `StimulusTargetNumericAuthority` states, malformed/unavailable baseline fail-safe handling, reference-only exposure-week bands/frequency, non-additive quality envelopes, and directional/non-numeric task targets. Supportive-only evidence never becomes a direct target and B5 candidate coverage remains out of scope.
- Attached `stimulusTargetPlanShadow` with compact canonical targets, an observation-only comparison against the unchanged legacy target plan, and a current-program audit that reuses `FinalStimulusNeedAuditResult` and normalizes full-program coverage by planning horizon. The legacy target path, generated program, and all planner authorities remain unchanged.

## 2026-09-22 - Phase B5 canonical target-aware selection shadow

- Added `StimulusTargetCandidateSelector` over the canonical B4 `StimulusTargetPlan`. It orders targets deterministically, requires direct quality/task identity, excludes supportive-only and generic-court coverage, reuses multi-target identities, and declines new identity for reduction, redistribution-direction-only, no-minimum and unresolved strategies.
- Added lexicographic candidate ranking using the shared provisional Strength/Hypertrophy exposure classifier, personal history, free-weight compatibility, metadata confidence, redundancy and stable key. B5 records identity and existing-prescription set shape only; it does not authorize target-compatible reps/load/RPE/progression or placement. Existing `PersonalizedPrescriptionPlanner` supplies the probe set count and B6 owns compatibility realization.
- Added an explicit in-memory `generatePreparedStimulusSelectionComparison` that builds unchanged CONTROL and a separate `CANONICAL_SELECTION` pass through the existing material-demand, prescription, capacity, placement, OFI/tissue, completion and reflow machinery. It returns identity differences, B4/current-program and experimental final audits, compact traces and no winner; normal `generatePrepared` remains untouched and no regional experiment is mixed in.
- Added focused selector, comparison, direct-vs-supportive, history-ranking, control-presence, multi-target, fail-safe and compact-payload tests. Protocol documentation and registry are versioned to 3.36.0. Local Gradle remains blocked before task execution by the known Windows Java loopback error; CI is the authoritative validation path.
- CI closeout for `e13c7fbb`: run `35688865728` passed protocol validation, community/cloud contracts, whitespace checks, `testDebugUnitTest`, debug APK assembly, CI signer verification and artifact upload. The uploaded `app-debug.apk` is 64,726,039 bytes with SHA-256 `53D9678BC44140AE3E6386AD25FAE6B347DF9C56D1460FA3063057825095F713`. Local Windows Gradle remains blocked before task execution by the known Java loopback connection error.

## 2026-09-22 - Phase B5 minimal verification closeout

- Added a real Robolectric service-level A/B integration test. It seeds the in-memory Room repository, reads resolved canonical runtime metadata, invokes `PersonalizedProgramPlanningService.generatePreparedStimulusSelectionComparison`, and compares its CONTROL rows and `personalizedProgramFingerprint` with standalone repository `generatePreparedPersonalizedProgram` for the same preflight, cutoff, answers, and request. The fixture requires a non-empty B5 selection and validates target plan, selection plan, audits, experimental rows, authority flags, and no winner.
- Added `StimulusCandidateMaterializationTrace` to the existing in-memory comparison result and compact JSON. It records effective selected/reused identity, B5 selection, final presence, distinct `(week, day)` occurrences, final `setPrescriptions.size` units, existing experimental audit status, and explicit materialized/absent/control-direct/not-requested reasons. The trace is a read-only observation and preserves the original selection trace; no second build, DAO/history scan, audit, persistence, preview route, or regional experiment was added.
- Added focused unit coverage for present, absent, reused, direct-control/no-selection, no-winner, set-unit/occurrence accounting, compact output, and the explicit B6 compatibility-gap separation. B1-B5 ranking, set-count and normal `generatePrepared` semantics remain unchanged.
- Verification is pending the push-triggered CI run. The local Gradle command remains blocked before task execution by the known Windows Java loopback connection error.

## 2026-09-22 - A-B5 post-audit semantic hardening

- Added explicit reviewed-canonical versus unclassified source authority at the Phase A ledger boundary. Confirmed non-court source sets remain one observation each; generic court sessions remain separate. Production supplies the complete canonical repository identity set, including history-only identities.
- Added typed B1 coverage and source-unit counts. Reviewed canonical non-membership can remain a valid zero; unclassified relevant sources produce UNKNOWN or conservative partial evidence. B2 retains incomplete weeks in audit evidence but excludes them from exact numeric quantiles, B3 remains direction-only for partial baselines, and B4 numeric authority requires complete classification coverage.
- Propagated typed evidence basis through B1-B4 and B5. Strength/Hypertrophy use realized-prescription classification; other qualities use capability-proxy semantics; tasks use canonical task relations. B4 audits expose basis and prescription-realization authority, including the proxy-band caveat and B6 gate.
- Hardened B5 semantics: typed probe compatibility is separate from final skeleton materialization; direct identity verification derives from `StimulusSelectedCandidate.coveredTargetIds`; reused identities are checked per target; no-selection verification is nullable. Candidate ranking uses immutable history indexes and preserves the existing lexicographic order without additional DAO queries or production authority.

## 2026-09-22 - Final A–B5 observability and evidence-authority closeout

- Root causes closed: B2 now distinguishes a complete reviewed baseline, partial unclassified history, no eligible classified history, and an unavailable ledger. Empty weeks and excluded weeks remain visible for audit but cannot create valid zero evidence, contaminate completeness, or change aggregate evidence basis.
- B1 now withholds exact current/prior trend ratios when either decision-relevant window is incomplete and uses conservative current-window-only exposure state. B3 separates ledger availability, observed personal direct baseline, baseline observability, and numeric baseline usability; B4 consumes those facts and inherits B3 confidence rather than rebuilding authority from B2.
- Task evidence basis propagates B1 → B3 → B4, and `StimulusSetObservation` requires explicit classification authority. B4 diagnostics distinguish shadow weekly target authority from reference-only exposure-week distribution/frequency diagnostics.
- Added focused `StimulusEvidenceObservabilityTest` coverage for reviewed zero, no history, excluded and incomplete weeks, prior-window uncertainty, task basis propagation, and B3/B4 authority consistency. Production generation and goldens remain frozen; Phase B6 remains deferred.

## 2026-09-22 - Final A–B5 CI verification

- Follow-up correctness fixes were pushed as `dca7bff3` (B4 unavailable-ledger authority guard) and `0c697b50` (exclude cross-file `private` helpers from the record-based architecture dependency audit). The latter removes a false legacy edge caused by the test's package-wide symbol heuristic; it does not alter production planning behavior.
- Final GitHub Actions run [35741545417](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/35741545417) passed protocol validation, community/cloud contracts, whitespace checks, all 1,976 debug unit tests with 0 failures and 4 skips, debug APK assembly, CI signer verification, and artifact upload.
- Uploaded artifact `WhatYouGottaDo-debug-apk` digest: `sha256:1e8e88fba2a0a077a2326980322b0a18f2372d3285d40bf4c4d0afa4044c28d2`; downloaded `app-debug.apk` SHA-256: `8C19C2BDA193D7CA1F92E649B044ED108C482334758E84CE7BF06313931FED72`.
- The final CI-verified implementation remains observation-only through B5; no Phase B6 prescription realization or production-generation authority was enabled. Local Windows Gradle remains blocked before task execution by the known Java loopback connection error.
## 2026-09-23 — Phase B6 semantic correction audit (protocol 3.40.1)

- Starting main was `51828b73759c5756dad824a019ac349322123a2a`. The correction keeps `StimulusSetObservation.classificationAuthority` as reviewed canonical source authority and carries reviewed realization status separately. Strength/Hypertrophy realization gates no longer control POWER/RFD/SSC/endurance/cardio/mobility capability proxies or canonical task evidence.
- Reviewed gate failures now produce typed `REVIEWED_NON_REALIZATION` zeros; missing authority/input remains `UNCLASSIFIED`. Hypertrophy accepts valid reviewed RPE without an independent 1RM, uses an independent reference plus reviewed curve only when RPE is absent, and rejects unresolved external load. Exact current-session references use prior state; earlier-session fallback uses posterior state with temporal baseline guards.
- B6.1 now evaluates planned compatibility from the existing CONTROL/CANONICAL_SELECTION materialization using exact `(stableKey, selectionRole)` owners. It supports explicit CONTROL-existing provenance and ambiguity statuses, enforces the current exercise-local canonical Strength posterior ≥70% boundary without auto-increasing load, preserves set count, and removes the fabricated `currentRealizations` dependency and extra program build. The Hypertrophy `8 reps / 0 kg` path remains shadow-only.
- Implementation commits: `4c6c4165` (source/realization authority split), `db79c5ce` (planned compatibility and proxy wiring), `a1908053` (typed owner-table imports), and `63a404b8` (materialized B6 probes and service integration assertions), plus `bb325ef0` (reviewed-zero and proxy-uncertainty correction) and `7a8b5e39` (explicit compatibility-helper split). Hosted run `35814042150` on final HEAD `fd4cc95dfb8519ef027484bc20cb416b669ca33a` passed: 1,989 tests completed, 0 failed, 4 skipped; Community/Cloud contracts, protocol validation, whitespace, debug APK assembly, signer verification, and upload all passed. Artifact `10730439892` has uploaded-zip digest `sha256:3a3ee5c681d81bdca2bb4b15159484bd125c70042f07672da23dbde46f3257f7`; downloaded APK SHA-256 is `EA31FF6B74A6D154D2366977E1438E11D6F3389A3768B67504BB40E1203EEBFA`. Local Gradle remains blocked before task execution by the Windows Java loopback error.
## 2026-09-25 — B10.0 pre-change Hypertrophy semantic audit (protocol 3.45.0)

- Starting verified `main` is `bbaf23d65d27c167d6945bc83e7d4ad9ad2a45a1` (protocol `3.44.2`). This entry records the source audit before the B10 implementation change.
- `StimulusExposureLedger` already stores one reviewed realization per canonical set, including exact stableKey/date/set identity, resolved load, RPE/RIR-derived classification, and classification authority. `RealizedStimulusClassifier` classifies reviewed resistance sets with direct quality identity and positive resolved load: Strength is 1–6 reps with an independent 1RM and at least RPE 6 or RIR 4-or-less; Hypertrophy is 7–15 reps with at least RPE 7 or RIR 3-or-less. Missing effort/load is `UNCLASSIFIED`, and below-threshold effort is reviewed non-realization. Hypertrophy can use reviewed RPE without an independent 1RM; no Strength 70%/1–6 rule is reused for Hypertrophy.
- `AthleteStimulusNeed`, `LedgerBackedQualityDoseHistory`, `StimulusTrainingDecisionPortfolio`, `StimulusTargetPlan`, `StimulusTargetCandidateSelector`, and `StimulusExperimentalReadiness` already carry typed Hypertrophy evidence through the same B2–B7 shadow chain. Strength and Hypertrophy use `REALIZED_PRESCRIPTION_CLASSIFIED`; capability-proxy qualities remain separate.
- B4 already exposes `PERSONAL_SUCCESSFUL_DOSE` and `PERSONAL_RESTORE_BASELINE` numeric authority, with `NONE`, `DIRECTION_ONLY`, and `UNRESOLVED` fail-closed states. B5 preserves exact `(stableKey, selectionRole)` ownership. B6.1 already produces typed compatibility/resolution results and the canonical Hypertrophy effort target (RPE 7 / implied RIR 3), but B6.2 currently returns `NO_EXECUTABLE_AUTHORIZATION` for every Hypertrophy target. The Hypertrophy safe proposal currently emits a provisional 8-rep/0-kg shape, and the planned resolver treats provisional zero load as compatible; both are non-executable gaps to close.
- B6 materialization already audits the complete requested horizon with exact owner identity, funded-set multiset/subset validation, weekly shortfall/overrun, and prescription preservation. B8/B9 remain Strength-only (`STRENGTH_V1`) and must continue to reject material Hypertrophy changes to CONTROL. No Room/backup/schema field or additional build is required by the audited model.

## 2026-09-25 — B10.0 implementation/test closeout (protocol 3.45.0)

- Implementation/test commits: `b89f054d` (executable Hypertrophy B6 authority), `beecc511` (restore the existing regional provisional shadow fixture), `b075706d` (proposal-set validation correction), `db147766` (B8 Hypertrophy out-of-scope regression coverage), `55c7087f` (Strength service fixture isolation), `e3095e97` (preserve executable owner authorization targets across multi-quality readiness attribution), `5bd32e12` (B8 material attribution scope), `0936b8dd` and `1261f59c` (Strength-only exact authorization/materialization), and `df90072d` (service assertions scoped to Strength). Final implementation/test SHA: `df90072de50ddfcf8098154eddfac5662e7939db`.
- The B6.1 resolver now requires positive owner-local planned load for Hypertrophy, gates executable resolution on B4 numeric authority, and repairs only reps inside the existing 7–15 band while preserving the exact owner-local set multiset and prescription fields. B6.2 accepts exact existing-compatible and safe-repair Hypertrophy owners using the existing authorization statuses; provisional 8-rep/0-kg, unknown load, unavailable effort/realization evidence, nonnumeric targets, wrong roles and wrong exercises remain non-executable.
- Added pure coverage for reviewed Hypertrophy realization, too-easy and unknown effort, existing-compatible owners, safe repair, missing numeric authority, provisional 8/0 rejection, exact-role/load borrowing rejection, full-horizon materialization, funded multiset integrity, and the B8 `STRENGTH_V1` non-Strength boundary. Existing Strength tests and the real regional provisional shadow fixture remain unchanged.
- Pre-change audit is recorded above. The current production path remains one CONTROL plus one EXPERIMENTAL build, no third build, no schema/backup fields, no HYPERTROPHY_V1 scope, and no B9 routing change.

### B10.0 verification record

- Local `./gradlew :app:compileDebugUnitTestKotlin`: blocked before task execution by the known Windows `java.io.IOException: Unable to establish loopback connection`; hosted CI is the execution authority. Local `git diff --check` and protocol validation pass.
- Hosted implementation CI run [`36158576136`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36158576136) on `df90072de50ddfcf8098154eddfac5662e7939db` passed. The debug unit suite completed **2,053 tests, 0 failed, 4 skipped**; Community/Cloud contract tests, protocol validation (**9 families, 36 protocols**), whitespace checks, debug APK assembly, CI signer verification, and artifact upload all passed.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10875332149`, size `64,872,859` bytes, with uploaded ZIP digest `sha256:3367fada0ed0a594bc466e1fc92d1529d503787c74f6f8dbc3cbfa55b181a85b`. Downloaded `app-debug.apk` SHA-256: `EC35222F0A6420EDC936CA3BCBAB7B4B689E61FDD9E51E8091A0DECD05C4A1D6`.

## 2026-09-26 — B10.1 multi-quality exact authority closeout (protocol 3.45.1)

- Starting verified `main` was `4fcfeb0ae5c0f0e1a1a6f0615ae34df3048a0b1b`. The implementation is now on `1edd70063770fc2f38dd93b39e9551920f6435a0` and keeps the B10.0 schema, backup, rollout, and B9.2 boundaries unchanged.
- Added a lossless executable prescription authority keyed by `(stableKey, selectionRole, quality)` alongside the B5 owner key `(stableKey, selectionRole)`. Multi-quality rows are arbitrated deterministically: a single authority or semantically identical rows may project to one shared owner prescription; distinct Strength/Hypertrophy prescriptions resolve as `B6_MULTI_QUALITY_OWNER_PRESCRIPTION_CONFLICT`, with no priority or last-write-wins collapse. Quality-specific lookup and slicing remain direct and role/exercise exact, and unresolved owner-only lookup cannot fabricate a prescription.
- Strength remains `FULLY_ENCODED`; executable Hypertrophy remains `CONDITIONAL_ON_UNPERSISTED_EFFORT`. B8/B9 stay Strength-only: non-material Hypertrophy provenance does not poison Strength cutover, while material Hypertrophy attribution blocks with `B8_CUTOVER_V1_NON_STRENGTH_CHANGE_OUT_OF_SCOPE`. No `HYPERTROPHY_V1`, schema/backup migration, or third build was introduced.
- Added pure multi-quality authority tests, mixed B7/B8 provenance tests, and a real Room/service Hypertrophy fixture. The fixture uses an older positive-load 10-rep history plus recent 5-rep sessions to exercise B4 numeric authority, exact B5/B6 owner resolution, a safe Hypertrophy repair and full two-week materialization while remaining shadow-only; B8 routes the material change to CONTROL and B9 preserves CONTROL.

### B10.1 verification record

- Local `./gradlew :app:compileDebugUnitTestKotlin` remains blocked before task execution by the known Windows `java.io.IOException: Unable to establish loopback connection`; hosted CI is the execution authority. `git diff --check` and the protocol documentation validator pass for the final documentation change.
- Hosted implementation CI run [`36230959877`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36230959877) on `1edd70063770fc2f38dd93b39e9551920f6435a0` passed. The debug unit suite completed **2,060 tests, 0 failed, 4 skipped**; Community/Cloud contracts, protocol validation (**9 families, 36 protocols**), whitespace checks, debug APK assembly, CI signer verification, and artifact upload all passed.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10902274979`, size `64,877,992` bytes, with uploaded ZIP digest `sha256:0998c599beba42684d7330093d04069097c118d28ddf93e918dbd9dff24b0e40`. Downloaded `app-debug.apk` SHA-256: `3EAFB2DA0287303193EA9694A45ACA16300C662C2E73F397D87F1BF9E75BC9B4`.
- Production remains one CONTROL plus one EXPERIMENTAL build with a third-build count of zero; progress/fingerprint routing is unchanged and the B9.2 boundary remains intact.
- Final documentation-HEAD CI run [`36231761718`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36231761718) on `fad034fa79f21813bbd55cf90a32b871d5723f4d` passed the same **2,060 tests, 0 failed, 4 skipped**, 9-family/36-protocol validation, contracts, whitespace, APK assembly and signer checks. Its uploaded artifact is ID `10902289112`, size `64,878,293` bytes, with ZIP digest `sha256:b6b2a03592909a77bafe7650634179f874ab2fd70b0c3ce01415bd63337c9453`.

## 2026-09-26 — B10.2 owner-local multi-quality conflict localization (protocol 3.45.2)

- Starting verified `main` was `7facfe633958445089adc5ea58d44ab2a5fe7d27` (protocol `3.45.1`). Implementation commits are `baaeae6508cac50f9aa1d8ce279f1100008b0c8b` (typed owner-local disposition, planner/capacity/frequency guard, B7 diagnostic handling), `7a3d49cf781a2fb509b4ce0e3e929f64ae92604c` (pure, builder, mixed B8/B9 tests), and `88ed34c4460c5e3195aae3ceff9e393823daec39` (ordinary fallback compatibility correction). The docs update records protocol `3.45.2` against the implementation/test SHA `88ed34c4460c5e3195aae3ceff9e393823daec39`.
- Same-owner Strength/Hypertrophy conflicts retain lossless `(stableKey, selectionRole, quality)` authority rows and diagnostics while exposing typed `EXECUTABLE_EXACT_AUTHORITY`, `PRESERVE_CONTROL_OWNER`, `EXCLUDE_CONFLICTING_ADDITION`, and `NO_EXECUTABLE_AUTHORITY` dispositions. Existing CONTROL owners use the exact CONTROL prescription; new conflicted owners are excluded before placement, capacity tracing and frequency expansion. Conflict audits are `NOT_MATERIALIZED` with zero units and `B6_MULTI_QUALITY_OWNER_PRESCRIPTION_CONFLICT`; no quality priority or arbitration was introduced.
- B7 mixed provenance has no material attribution for the unchanged preserved conflict owner. A valid independent Strength owner remains eligible for B8 `AUTHORIZED_FOR_BOUNDED_CUTOVER` and B9 `B8_STRENGTH_V1`; a conflict-only comparison is B7/B8 `NO_MATERIAL_CHANGE` and routes CONTROL. Strength-only scope, B9.2 typed failure behavior, no `HYPERTROPHY_V1`, no persistence/schema migration and no third build remain unchanged.
- Local Gradle uses the user profile value `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc`; `C:\GradleIpc` exists and the Gradle JVM reports the same Unix-domain temporary directory property. Focused builder, materialization, B7/B8/B9 and real Room/service Strength/Hypertrophy fixtures pass with this environment. Full local suite and hosted CI results are recorded below after the final verification run.

### B10.2 verification record

- `git diff --check` passed before the documentation commit. The final local verification includes the focused conflict, materialization, readiness, cutover, builder and Room/service fixture suites; no schema or backup files changed.
- The user-profile Gradle environment was verified as `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\\GradleIpc` with `C:\\GradleIpc` present. Focused pure, builder, materialization, B7/B8/B9, and real Room/service Strength/Hypertrophy suites passed. The full local `:app:testDebugUnitTest` reached the test phase but the Windows Robolectric native runtime terminated the executor with `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll`; its partial report is not treated as a completed full-suite result.
- Hosted implementation CI run [`36243711720`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36243711720) on `20676643361d0a49702df4d84eba49e47e2aef1f` passed. The debug unit suite completed **2,065 tests, 0 failed, 4 skipped**; Community/Cloud contracts, protocol validation (**9 families, 36 protocols**), whitespace checks, debug APK assembly, CI signer verification, and artifact upload all passed.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10906018732`, size `64,888,382` bytes, with uploaded ZIP digest `sha256:856dcdafd3933b241c9fb8c2770020d16f4c9d8e4872cb3431ce3f51eb0cc939`. Downloaded `app-debug.apk` SHA-256: `7AA8B64BAF390F113CBEC08A6B750F0D23D6DEF90FBC0F76AE8235F6BA0BAAB7`.

## 2026-09-27 — B11.0 executable effort prescription contract (protocol 3.46.0)

- Starting verified `main` was `f499dc86d0db74b5c6606cf13dd82622ad7377f7` (protocol `3.45.2`). Final implementation and focused-test commit is `cf82d1a6`; the protocol registry and overview intentionally record that implementation/test SHA as `lastAuditedCommit`.
- Added nullable canonical `ProgramSetPrescription.targetRpeMin`, Room schema version 35 with explicit migration 34→35, persisted progression original/planned targets, target-aware program and personalized fingerprints, exact funded-subset semantics, CSV/community/progression wire and backup compatibility, and compact common/mixed planned-RPE display.
- B6 Hypertrophy authorized compatible/safe-repair funded sets now encode minimum RPE `7.0`; only complete valid target encoding is `FULLY_ENCODED`. Provisional `8 reps / 0 kg` remains non-executable. Actual `WorkoutSet.rpe` remains untouched and independent. Strength B8/B9 authority, owner identities/signatures, `HYPERTROPHY_V1`, and third-build boundaries remain unchanged.
- Local verification on the user-profile Gradle environment (`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc`): `:app:compileDebugUnitTestKotlin` passed; focused B6 materialization/integration, effort contract, Room migration, persistence/apply/edit/manual-set, and wire tests passed.
- Compatibility closeout preserved null-target legacy wire payloads and pre-B11 fingerprints, added v34→35 migration coverage to historical migration fixtures, and kept the existing 29-persona parity goldens unchanged; the focused compatibility set completed **28 tests, 0 failed**.
- Hosted implementation CI run [`36262306504`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36262306504) on `eb0a65b70526d0f00472475c43a25fae403f8bf1` passed in 10m51s. The debug unit suite completed **2,072 tests, 0 failed**; protocol validation (**9 families, 36 protocols**), Community/Cloud contracts, whitespace checks, debug APK assembly, CI signer verification, and artifact upload all passed.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10912674225`, size `64,894,569` bytes, with uploaded ZIP digest `sha256:31b1e04bb79d2da322637d845fa5f63250db40c2dec823bc3c221d1cb30c60df`.
## 2026-09-27 — B11.1 executable effort threshold semantic closeout (protocol 3.46.1)

- Starting verified `main` was `354ff2a098985bd232f67c2744cdda9b269f66a9` (protocol `3.46.0`). Implementation and focused-test commit is `032ae7cc`; the protocol docs record that implementation/test SHA as `lastAuditedCommit`.
- Centralized the canonical quality-specific effort mapping and sufficiency check in `StimulusEffortPolicy.kt`. Numeric validation remains in `validatedTargetRpeMin()` (`finite`, `1.0..10.0`); Hypertrophy executable authority additionally requires every funded set to satisfy the canonical minimum RPE `7.0`, inclusive. Null, invalid, `6.9`, and `6.0` are insufficient; `7.0` and `8.0` are sufficient; mixed `[7.0, 7.0, 6.0]` fails as a whole.
- Materialization now derives execution authority from threshold sufficiency while preserving exact prescription matching separately. Preserved RPE 6 remains exact in shape but is not fully executable and reports `B6_EFFORT_TARGET_BELOW_CANONICAL_MINIMUM`; an authorized RPE 7 versus experimental null still reports `B6_EFFORT_TARGET_NOT_PRESERVED`; authorized RPE 7 versus experimental RPE 8 remains exact-preservation failure despite sufficient effort. Normal B6 generation remains RPE 7 and safe repair remains fully encoded.
- No Room/schema/migration/backup/UI/manual-editor/actual-RPE changes were made; Room remains v35, `HYPERTROPHY_V1` is absent, Hypertrophy remains shadow-only, Strength/B8/B9, B9.2 and B10.2 boundaries remain unchanged, and the build count remains one CONTROL plus one EXPERIMENTAL with no third build.
- Local environment was verified as `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc` with `C:\GradleIpc` present. `:app:compileDebugUnitTestKotlin` passed. The focused threshold/materialization/regression set passed, including `StimulusEffortThresholdTest`, `StimulusPrescriptionMaterializationTest`, `StimulusSelectionServiceIntegrationTest`, `StimulusMultiQualityConflictLocalizationTest`, `StimulusProductionCutoverAuthorityTest`, `StimulusProductionRoutingTest`, `StimulusProductionFailureBoundaryTest`, and `ProgramEffortContractTest`.
- The full local `:app:testDebugUnitTest` reached the test phase but failed when the Windows Robolectric native runtime terminated the executor with `EXCEPTION_ACCESS_VIOLATION (0xc0000005)` in `robolectric-nativeruntime.dll+0x5c22` under JBR `21.0.11+1-1163.116-jcef`. This is the known JVM/native infrastructure crash; compile and all affected focused tests passed, so it is recorded separately from production regressions.

### B11.1 hosted verification record

- Hosted implementation CI run [`36269562508`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36269562508) on implementation/docs HEAD `684cab2ac7bb3bb0067e4960d3b733a662cc6133` passed protocol validation, Community/Cloud contracts, whitespace checks, the full debug unit-test task, debug APK assembly, CI signer verification and artifact upload. The suite contains **2,078 tests, 0 failures, 0 reported skips** (2,072 on the B11.0 baseline plus the six B11.1 regression tests).
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10915107072`, size `64,897,021` bytes, with uploaded ZIP digest `sha256:6dee8d39c9e3a96cacc09ad91030ee81651ceb0d26977a5364bb287bdf0f85dd`. Downloaded `app-debug.apk` SHA-256: `1EA2702704E876B7B5A998E33A97A8924D82458751B015DFA5148F0E835E2E71`.

## 2026-09-27 — B12.0 bounded Hypertrophy-v1 B8 authority scope (protocol 3.47.0)

- Starting verified `main` was `6022f07e37c242024be3dca493e5d9da1acefd42` (protocol `3.46.1`). Implementation commit is `f51dd863`; focused-test and real-service integration commit is `e735b984`. The canonical protocol docs record `e735b984` as `lastAuditedCommit`; the docs-only commit is intentionally not used for that field.
- A single policy-driven `StimulusProductionCutoverAuthorityAuditEngine` now evaluates both `STRENGTH_V1` and authority-only `HYPERTROPHY_V1`. H requires B4 numeric Hypertrophy authority (`PERSONAL_SUCCESSFUL_DOSE` or `PERSONAL_RESTORE_BASELINE`), exact B5 identity/target trace and added-owner attribution, one exact quality-specific B6 authorization, canonical positive-load 7–15-repetition `FULLY_ENCODED` effort, exact RPE-bearing full-horizon materialization and Hypertrophy-only material attribution. Common provenance, regression, removal, schedule, B6 integrity, material-authority and CONTROL-parity gates are reused. Non-material other-quality authority remains localized; material Strength/Power/RFD/other-quality changes block H with `B8_HYPERTROPHY_V1_NON_HYPERTROPHY_CHANGE_OUT_OF_SCOPE`.
- Added pure H coverage for valid shared RPE-only encoding, safe repair, exact added owner, NONE/DIRECTION_ONLY/UNRESOLVED B4 authority, RPE 6.9 and missing effort, exact 7→8 mutation, partial horizon, provisional 8/0, material other-quality changes, non-material Strength authority, localized conflict and material conflict. A valid H decision passed to the existing `B8_STRENGTH_V1_ACTIVE` router remains CONTROL with `B9_B8_SCOPE_MISMATCH`; no H routing mode or production source was introduced.
- The real `cable_rear_delt_fly` Room/service fixture now proves `HYPERTROPHY_V1` B8 `AUTHORIZED_FOR_BOUNDED_CUTOVER` while the production route remains CONTROL and CONTROL/EXPERIMENTAL fingerprints remain distinct. The existing Strength fixture and B9 production path remain unchanged. Build counts remain one CONTROL, one EXPERIMENTAL and zero third builds; Room remains v35 with no migration, DAO, backup, UI or schema change.
- Local verification used `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc` with `C:\GradleIpc` present. `:app:compileDebugUnitTestKotlin` passed. The focused B4–B9 regression set plus the new H suite and real service test passed. The full local `:app:testDebugUnitTest` reached execution but the Windows Robolectric native runtime terminated the executor with `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22` under JBR `21.0.11+1-1163.116-jcef`; this known infrastructure crash is recorded separately from production regressions.

### B12.0 hosted verification record

- Hosted implementation CI run [`36285478672`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36285478672) on `522706a50cd946d3441413b9bb0c978eb3addd87` passed in 10m43s. The debug unit suite contains **2,093 tests, 0 failures, 0 reported skips** (2,078 on the B11.1 baseline plus 15 B12.0 authority tests); protocol validation (**9 families, 36 protocols**), Community/Cloud contracts, whitespace checks, debug APK assembly, CI signer verification and artifact upload all passed.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10920194392`, size `64,901,909` bytes, with uploaded ZIP digest `sha256:b65f35ffd3c3c02c8d56b64b5d14b0f4bdbc381d72e7d19d61b1017442aac50a`. Downloaded `app-debug.apk` SHA-256: `3BCF693C7E9154AAFEF589B1FE925B13C7C503F6C1ED9AAB2C09830D3C83BFCA`.

## 2026-09-27 — B12.1 cutover scope isolation closeout (protocol 3.47.1)

- Starting verified `main` was `e6a405aaca4506c24cc9cafce1b0668b5a061f2b` (protocol `3.47.0`). Implementation commit is `354e97b7`; cross-quality isolation and reason-code regression commit is `59f91f7a`. The canonical protocol docs record the final implementation/test SHA `59f91f7a5a960565f16e6bcc55c09bce0fac2177` as `lastAuditedCommit`; the docs-only commit is intentionally not used for that field.
- B6 effort diagnostics are now quality-specific and material-owner-specific. The selected scope maps through `CutoverScopePolicy.quality`; the three effort diagnostic codes are included only for a material owner at that quality. Global B6 integrity failures remain global, including materialization invariant failure, authorization overrun/shortfall/missing-week, prescription preservation/mutation/authority mismatch and ownerless true invariants.
- Cross-quality isolation coverage proves unrelated non-material H effort errors do not poison Strength and unrelated non-material Strength effort errors do not poison H; same-owner dual-quality positive attribution remains authorized when the diagnostic is non-material for the selected scope; material cross-quality attribution and material same-quality diagnostics remain blocking. B10.2 localized conflict behavior and the B9.2 typed failure boundary remain unchanged.
- `validateAddedOwner()` now emits `policy.addedOwnerB5Reason`. Missing H candidates emit only `B8_HYPERTROPHY_V1_ADDED_OWNER_WITHOUT_EXACT_B5_AUTHORITY`; default `audit(comparison)` remains Strength with the existing Strength reason. No H B9 mode/source/default, Room v35, DAO, persistence, backup, UI, migration or third-build behavior changed.
- Local environment used `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc` with `C:\GradleIpc` present. Compile and focused authority suites passed; the additional B10.2/B6/B7/B9.2 regression group passed 42 tests with zero failures/errors. The full local `:app:testDebugUnitTest` reached execution for 12m22s and then failed in the known Windows Robolectric native runtime with `EXCEPTION_ACCESS_VIOLATION` at `robolectric-nativeruntime.dll+0x5c22` under JBR `21.0.11+1-1163.116-jcef`; Gradle reported the test executor connection reset, with no application assertion failure reported before the native crash.

### B12.1 hosted verification record

- Hosted Android Debug Build run [`36299275360`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36299275360) on `73e57a5d03d8ca6a04b19ff99945a862698743c5` passed in 11m00s. Protocol validation (**9 families, 36 protocols**), Community/Cloud contracts, whitespace checks, the full `:app:testDebugUnitTest` task, debug APK assembly, CI signer verification and artifact upload all passed. The debug unit suite contains **2,097 tests, 0 failures, 0 reported skips** (2,093 on the B12.0 baseline plus the four B12.1 regression tests).
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10925325768`, size `64,902,181` bytes, with uploaded ZIP digest `sha256:8e13a4e2cddff5c835ed61f3f103809a7c936dc9c8859783e54a337531ac6357`. Downloaded `app-debug.apk` SHA-256: `54C993A8DDD06A4F6EB0625B0F8E497B96308332CF11A5AF10CEF0DFED7A22DE`.

## 2026-09-27 — B13.0 combined Strength–Hypertrophy B8 authority (protocol 3.48.0)

- Starting verified `main` was `be6dc90e0525824947702a2acf3efac0e5267c97` (protocol `3.47.1`). Implementation commit is `1a6a8356`; combined authority pure-test commit is `9ddb8dfbf5f2ed1b54eafc0e9f7876431717be05`. The canonical protocol registry and overview record the test SHA as `lastAuditedCommit`; the documentation commit is intentionally separate.
- B13.0 adds only the B8 `STRENGTH_HYPERTROPHY_V1` scope. It requires material B7 attribution target IDs for both Strength and Hypertrophy, validates each owner-quality pair through the established single-quality B4/B5/B6/materialization policies, rejects any material third quality, and preserves B12.1 quality-local effort diagnostics plus global B6 integrity blockers.
- `StimulusProductionCutoverAuthorityDecision` now carries additive lossless `authorizedAuthorityIdentities` using `StimulusPrescriptionAuthorityIdentity`, while retaining the owner-only list and deterministic ordering. Failed decisions expose neither partial list. JSON diagnostics include the additive stableKey/selectionRole/quality objects.
- Current B9 remains Strength-only: no combined mode or source was added, the default remains `B8_STRENGTH_V1_ACTIVE`, and a valid combined authority is rejected with `B9_B8_SCOPE_MISMATCH`. No Room, DAO, migration, backup, wire, or UI changes were made.
- Pure combined coverage includes valid two-owner S+H authorization, one-quality requirement failures, fail-closed partial authority, material third-quality rejection, non-material diagnostic isolation, and current B9 scope mismatch. Existing real Strength and Hypertrophy service fixtures remain covered by their prior integration tests; no third program build is introduced.

### B13.0 hosted verification record

- Hosted Android Debug Build run [`36304759197`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36304759197) on `3c5590d20ed00d864662600aa3934f6baa3911b1` passed. Protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace, the full `:app:testDebugUnitTest` task, debug APK assembly, CI signer verification, and artifact upload all passed. The suite contains 2,102 tests (2,097 prior baseline plus five B13.0 combined-authority tests), 0 failures, and 0 reported skips.
- Hosted artifact `WhatYouGottaDo-debug-apk.zip`: ID `10926868121`, size `64,907,054` bytes, uploaded ZIP digest `sha256:3315499592ae28b24eb7bc4de298826418811be44c5322b72791434d99fac298`. Downloaded APK SHA-256: `EF23EBA5DBDF643240A19696DF4B0EFC80561E285F01FB932FA3E4C224BE6E6A`.
- Local compile and focused B8/B9/regression tests passed. The local full suite reproduced the known Windows JBR/Robolectric native crash (`EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll`) after 248 seconds without an application assertion; hosted CI is the authoritative full-suite result.

## 2026-09-27 — B13.1 production-boundary integrity and build-accounting hardening (protocol 3.48.1)

- Starting verified `main` was `cf3bdd650b510efd59e32fb536eeaa8dad7df1b2` (protocol `3.48.0`). Implementation commits are `220a71fa` (B7 integrity-before-no-change ordering), `51e15101` (typed non-tautological production build accounting), and `bd4f7eb9` (fail-closed owner offset slices). Focused regression coverage is `2313e4fe7b8f619fc15ead2645924cf7833eabdf`; the canonical protocol registry and overview record that implementation/test SHA as `lastAuditedCommit`, while the documentation commit is separate.
- B7 now evaluates B6 materialization invariants, authorization overrun, set reuse/multiplicity, unauthorized content/identity, prescription authority mismatch, preservation and mutation before the equal-program `NO_MATERIAL_CHANGE` shortcut. True integrity violations remain `NOT_ELIGIBLE` with `materializationIntegrityPassed=false` and their concrete reason codes; B8 maps them to `CONTROL_REQUIRED` and B9 routes CONTROL. Expected owner-local multi-quality conflict-only equality remains B7/B8 `NO_MATERIAL_CHANGE` and B9 CONTROL when no integrity corruption exists.
- Production build accounting records `StimulusProductionBuildKind.CONTROL`, `EXPERIMENTAL`, or `OTHER` immediately at the program-builder boundary. `StimulusProductionBuildCounts` exposes total, categorized and `thirdBuilds`/`otherBuilds` values. Normal production is exactly one CONTROL plus one EXPERIMENTAL invocation (`total=2`, `thirdBuilds=0`); the pure seam test deliberately records `OTHER` and observes `thirdBuilds=1` without running a third production build. B7/B8/B9 audits, routing, fingerprints, snapshots, DAO work and persistence are excluded.
- Owner-only offset slices now require a complete authorized owner map for `startOffset>0`; callback-only truncated prefixes fail closed. Offset zero retains prefix convenience, quality-specific lookup remains `(stableKey, selectionRole, quality)`, owner lookup remains `(stableKey, selectionRole)`, and offset bounds use overflow-safe subtraction. No cross-quality borrowing, regeneration, wrapping, restart, inference or clipping was introduced.
- Scope freeze is unchanged: Strength-v1 is the only active B9 source; Hypertrophy-v1 and combined Strength–Hypertrophy remain authority/shadow-only; `CONTROL_ONLY` rollback remains available; Room v35, DAO, backup, wire, UI, persistence schema and hybrid/third-build boundaries are unchanged.
- Local verification used `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc` with `C:\GradleIpc` present. `:app:compileDebugUnitTestKotlin` passed and the focused B13.1 readiness, materialization/provider and build-accounting group completed **40 tests, 0 failures**. The full local `:app:testDebugUnitTest` reached execution for 267.8s and reproduced the known Windows JBR/Robolectric native runtime `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22` (JBR `21.0.11+1-1163.116-jcef`), with no application assertion reported before the executor reset; the generated `hs_err` file was removed. The hosted run is the authoritative full-suite result.

### B13.1 hosted verification record

- Hosted Android Debug Build run [`36321029121`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36321029121) on implementation/test HEAD `2313e4fe7b8f619fc15ead2645924cf7833eabdf` passed in 11m08s. Protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, the full `:app:testDebugUnitTest` task, debug APK assembly, CI signer verification and artifact upload all passed with no reported test failures or skips.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10932523366`, size `64,906,955` bytes, with uploaded ZIP digest `sha256:3fb23f2c5dd29f6d34816756e08ce8d9b3553c27b1002084b2ce833a10261e1e`. Downloaded `app-debug.apk` SHA-256: `7EAB49C406A451B6099B32351CB3FB5659AD440C6553EBDFFC6A6B57C7756208`.
- Final documentation-HEAD hosted Android Debug Build run [`36322744715`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36322744715) on `9d91f43c1abe89d0d77c038cd83d818606277e2f` passed in 11m00s with the same protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, full debug unit-test task, APK assembly, CI signer verification and artifact upload. Artifact `WhatYouGottaDo-debug-apk` is ID `10932942549`, size `64,906,880` bytes, uploaded ZIP digest `sha256:6f2fb19925e4fa525cd36f580cea97bd72ac9d51d988aedbc015ef864cd6b1ca`; downloaded APK SHA-256: `458888946BC505EF4A65F19F143B2C0487D63BA1AD6C120812EFB0BB4D2DA13D`.

## 2026-09-28 — B14.0 bounded single-quality Hypertrophy production routing activation (protocol 3.49.0)

- Starting verified `main` was `7893bf8b5a846aea8cc7c29d058eb6eb3f3d8b11` (protocol `3.48.1`). Implementation/test commit is `2ed4af97e7fc315e04f0463a6f9ad8bf520b3434`; the canonical protocol registry and overview record this implementation/test SHA as `lastAuditedCommit`.
- Production scope now resolves from actual material B7 provenance only: Strength attribution maps to `STRENGTH_V1`, Hypertrophy attribution maps to `HYPERTROPHY_V1`, both map to authority-only `STRENGTH_HYPERTROPHY_V1`, and task/unknown/unsupported/ambiguous provenance fails closed. `B5_REUSED_IDENTITY` conflict-only rows are ignored for scope so a non-material conflict cannot manufacture a second quality.
- B9 adds the default `B8_SINGLE_QUALITY_STRENGTH_HYPERTROPHY_V1_ACTIVE` mode and `B8_HYPERTROPHY_V1` source. It routes only complete single-quality B8 authority, validates exact `(stableKey, selectionRole, quality)` identities against the authorized owner list, centralizes mode/source compatibility, and keeps `B8_STRENGTH_V1_ACTIVE` and `CONTROL_ONLY` as rollback layers. Combined S+H remains CONTROL with `B9_B8_COMBINED_SCOPE_NOT_ACTIVE`; unsupported quality remains CONTROL.
- The production service now audits the resolved scope on the already-built comparison. The real Strength and Hypertrophy paths retain exactly one CONTROL and one EXPERIMENTAL builder invocation (`total=2`, `third/other=0`); prebuilt test overrides no longer count as builder invocations. No third build, scope-probing build or B1–B8 rerun was added.
- Local verification used `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc` with `C:\GradleIpc` present. `:app:compileDebugUnitTestKotlin` passed. Focused routing, authority, B7 readiness, materialization, build-accounting, failure-boundary and real Strength/Hypertrophy service suites passed (**101 tests, 0 failures, 0 skips**).
- The full local `:app:testDebugUnitTest` remains the known Windows JBR/Robolectric native-runtime risk from B13.1 and must be distinguished from application assertions if reproduced; hosted CI is authoritative for the full suite.
- No Room/schema/DAO/migration/backup/wire/UI/physiological-policy changes were made; Room remains v35.

### B14.0 hosted verification record

- Hosted Android Debug Build run [`36402497218`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36402497218) on final implementation/docs HEAD `4cb6eaaa32fac63ed6c6858da7d55b242e58b83d` passed in 10m41s. Job `108863412265` passed canonical protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, the full `:app:testDebugUnitTest` task, debug APK assembly, CI signer verification and artifact upload. The workflow log does not expose a numeric unit-test count; no count is guessed here.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10961585884`, size `64,908,804` bytes, with API-reported ZIP digest `sha256:f9070502227e3e4250e2c23f8182e49eba297f8eeffcec63a7903208526db457`. Downloaded `app-debug.apk` SHA-256: `A206391E9EFA9AF442BBF3DA832711C78AB916EC46AF1F3F2E4D2FE984E9C288`.

### B14.0 final documentation-head hosted verification

- Final documentation-head run [`36403883459`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36403883459) on `4624dd8fdfe72b6d73e48c7b5a744b0c8b9bb3d0` passed in 9m20s; job `108867875402` passed protocol validation, Community/Cloud contracts, whitespace, full debug unit tests, APK assembly, signer verification and artifact upload.
- Final artifact `WhatYouGottaDo-debug-apk` is ID `10961991154`, size `64,909,507` bytes, API ZIP digest `sha256:bc65064c195aeaead74987b90b6f197d8c920a6b9600095ab9330f29b61bfdbb`; downloaded APK SHA-256 `B4CA9942406AC8231D267BF10BE55A2A17D10CC6A31739EBB33697AB91F8062C`.

## 2026-09-28 — B14.1 production-quality audit corpus (protocol 3.49.0 retained)

- Starting verified `main` was `17ced73ead16fe210963bbd659447c09e2378b8d`. Audit implementation/test commit is `257d36f33c73ee9826028705bdeb0d69702c3f28`; the protocol registry and overview record that commit as `lastAuditedCommit`.
- The real Room/service corpus exercises three Strength successes (lower main, upper push, upper pull) and four Hypertrophy successes (lower compound, upper compound, upper isolation, lower isolation). Every success reached the expected single-quality B8 scope and B9 source, preserved the existing EXPERIMENTAL skeleton, and recorded `CONTROL=1`, `EXPERIMENTAL=1`, `TOTAL=2`, `OTHER=0`.
- `StimulusProductionAuditReport` is a deterministic test-only diagnostic fixture. It prints sorted CONTROL/EXPERIMENTAL rows, material owner roles, B5/B6 attribution sources and target IDs, B7/B8/B9 statuses, and build counts. Assertions enforce duration/exclusion/duplicate sanity, exact authority identities and Hypertrophy 7..15-rep / RPE 7.0 prescriptions, full materialization, and unchanged unrelated owners.
- The negative corpus covers a real no-reviewed-history Strength fallback, no-material, unsupported/third quality, missing or partial provenance, combined S+H (`STRENGTH_HYPERTROPHY_V1` resolver and `B9_B8_COMBINED_SCOPE_NOT_ACTIVE`), malformed lossless authority identities, `CONTROL_ONLY`, and legacy Strength-only mode. No production defect was found; no production behavior, policy, schema, or protocol version changed. B15 combined production routing remains out of scope.
- Focused command: `:app:testDebugUnitTest --tests com.training.trackplanner.data.StimulusProductionQualityAuditTest` passed 2 tests; the renamed real-service Hypertrophy test is `realServiceHypertrophyChainRoutesAuthorizedProductionProgram`.
- Local validation also passed `:app:assembleDebug`; local APK SHA-256 is `06B0F835DCD6D0D97FA6EEC61ACD1B23978690C82863B0154D6EBD437D51CA98`. The full local `:app:testDebugUnitTest` reached 1,414 completed XML test cases with 0 assertion failures/errors and 3 skips before reproducing the known Windows JBR/Robolectric native crash in `robolectric-nativeruntime.dll+0x5c22` (JBR `21.0.11+1-1163.116-jcef`); no application assertion failure was reported and the generated `hs_err` file was removed.

### B14.1 hosted verification record

- Hosted Android Debug Build run [`36415923051`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36415923051) on `6432bfad944d2f31d35a498c9a2c101a252ee62e` passed in 9m23s. Protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, full debug unit tests, debug APK assembly, CI signer verification and artifact upload all passed.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10967651113`, size `64,908,917` bytes, API ZIP digest `sha256:f9da34f6374a4c8564fbe2fb7511462de5a167e3f9b839017cd763b97a2325a4`. Downloaded `app-debug.apk` SHA-256: `C9B7FE02E00E4B212D2C4329ED7318AF4F9D674BD320324E24EE5EB37078BC1E`.

## 2026-09-28 — B15.0 bounded combined Strength–Hypertrophy production routing (protocol 3.50.0)

- Starting verified `main` was `37998fb5170c18a3535d41e59ffb0b2ddbefbd8e` (B14.1 documentation head, protocol `3.49.0`). Implementation/test commit is `c7a92345b8126471ae572d145f5ad4802b2c9752`; the protocol registry and overview record that commit as `lastAuditedCommit`.
- B9 now exposes `B8_STRENGTH_HYPERTROPHY_V1_ACTIVE` and `B8_STRENGTH_HYPERTROPHY_V1`. The default mode permits Strength-only, Hypertrophy-only and combined routing; `B8_STRENGTH_V1_ACTIVE`, the prior single-quality mode and `CONTROL_ONLY` remain rollback modes. A valid combined decision returns the original existing EXPERIMENTAL skeleton by identity and emits `B9_B8_STRENGTH_HYPERTROPHY_V1_ROUTED`.
- Combined authority validation is lossless and upstream-derived: exact `(stableKey, selectionRole, quality)` identities come from material B7 attribution and B6 authorization/materialization. Routing requires unique owners and authority identities, both S and H, encoded H effort/load authority, full materialization, no unsupported/third quality, no partial authority and no B10/B13 owner conflict. Missing, reused, diagnostic, unresolved, unknown and malformed evidence remains CONTROL. Existing `B9_B8_COMBINED_SCOPE_NOT_ACTIVE` is retained for inactive modes.
- Real Room/service combined coverage includes lower Strength + upper Hypertrophy and upper Strength + lower Hypertrophy owner fixtures. Focused routing/authority/quality-audit coverage passed 19 tests with 0 failures, 0 errors and 0 skips. Canonical protocol validation passed 9 families / 36 protocols. The latest focused Gradle run also passed Kotlin compilation and test execution. Local `:app:assembleDebug` passed; `app-debug.apk` SHA-256 is `27306685E0EADB427B0DC3D20E37207BEE05B50D109477DA405400FE58B030BB`. The full local `:app:testDebugUnitTest` produced 1,414 completed XML test cases with 0 assertion failures, 0 errors and 3 skips before the known Windows JBR/Robolectric native crash (`EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22`, JBR `21.0.11+1-1163.116-jcef`); Gradle exited 1 because the test worker died, and the generated `hs_err` file was removed. Hosted CI remains authoritative for the full suite.
- Scope remains bounded to Strength/Hypertrophy production routing. No Power/RFD/SSC/endurance authority, candidate/split/frequency/threshold policy, UI, Room schema, DAO, persistence, backup, wire contract, merge, rebuild or third program was added.

## 2026-09-29 — post-B15 production coverage and fallback audit

- Audit implementation/test commit is `f4b4eac48840031d9512dfdad1848e2ec1f52311`; the program-builder overview and protocol registry now record it as `lastAuditedCommit` while retaining protocol `3.50.0`.
- Added internal typed diagnostics that retain scope resolution status, material qualities, exact material owners and authority identities, unknown targets, missing/partial provenance, removal-only changes, B6 execution/materialization failures, and one exclusive primary fallback stage. Existing nullable scope, B8 fallback, B9 routing and persistence behavior remain unchanged; protocol remains `3.50.0`.
- The code audit matrix covers all eight `TrainableQuality` values through B1–B9. B1/B2/B3/B4 preserve all quality rows; B5 can inspect catalog candidates for all targets under existing strategy/equipment gates; B6 executable prescription authority is S/H only; B8/B9 production scope is S, H or S+H only.
- Real Room/service coverage ran 27 cases across five intent/context settings, five history settings, weekly 2–5 days, 30/60/90 minute sessions and free-weight, machine/cable and unrestricted equipment. 22 cases generated a program; five were recorded separately as the existing no-confirmed-history preflight rejection. Generated output was CONTROL 18, Strength 3, Hypertrophy 1, combined 0. Primary fallback counts: no material 14, scope resolution 3, B6 execution authority 1. Unsupported material blockers: POWER 2 and SSC 2; RFD, endurance, cardio and mobility 0.
- Every generated case preserved `CONTROL=1`, `EXPERIMENTAL=1`, `TOTAL=2`, `THIRD=0`. Focused audit/routing/failure coverage passed 17 tests with 0 failures, errors or skips. Canonical protocol validation passed 9 families / 36 protocols. Full case records are emitted at `app/build/reports/stimulus-production-coverage.txt` and are uploaded by CI as `Stimulus-production-coverage`.
- Local `:app:assembleDebug` passed; current APK SHA-256 is `AB06D2EEABB4EF1A9D01C29946DFE07322EB0995F8FB357313020083EFC2DB3C`. The prior known full local suite remains a Windows JBR/Robolectric native-runtime risk; this audit's focused suite passed without assertion failures.
- Legacy dependency audit: CONTROL is an `INPUT_SEED_DEPENDENCY` and `CANONICAL_DATA_HOST_DEPENDENCY`; the experimental request is a `REQUEST_DEPENDENCY`; B5 identity selection is an `INPUT_SEED_DEPENDENCY`; B6 current prescriptions are a `PRESCRIPTION_BASELINE_DEPENDENCY`; B7/B8/B9 comparison and safety checks are `SAFETY_COMPARATOR_ONLY`. No dependency is labeled temporary migration without code evidence.

### B15.0 hosted verification record

- Hosted Android Debug Build run [`36424738309`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36424738309) on `bcc4ac442bf6d33e4a468bb4083ac56f4c541199` passed in 11m16s. Job `108935803666` passed canonical protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, the full debug unit-test task, debug APK assembly, CI signer verification and artifact upload.
- Uploaded artifact `WhatYouGottaDo-debug-apk` is artifact ID `10970608841`, size `64,913,810` bytes, API ZIP digest `sha256:9febb72264cbb86e33864247592969141b0d4c73f51866a63cbe7d3631f64470`. Downloaded `app-debug.apk` SHA-256: `2FBA50523BDDAAF572CE48FBA30453133F53A33C128F0DF2E6716E70F40F271E`.

### Post-B15 audit hosted verification

- Hosted Android Debug Build run [`36498709049`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36498709049) on implementation/docs head `bb430cadc6420d5c2acd0d9861d34fda26d9f726` passed in 12m11s. Canonical protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, the full `:app:testDebugUnitTest` task, production coverage upload, debug APK assembly, signer verification and artifact upload all passed.
- The uploaded JUnit corpus contains 336 XML files with 2,121 tests, 0 failures, 0 errors and 4 skips. The uploaded `Stimulus-production-coverage` report matches the local audit aggregate: 27 total cases, 22 generated, 5 existing no-confirmed-history preflight rejections; CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary fallback no material 14, scope resolution 3 and B6 execution authority 1.
- Coverage artifact `Stimulus-production-coverage` is ID `11004563577`, size `285,853` bytes, API ZIP digest `sha256:98f213cd9669a104fd09b2f29c2bccecc398a7bb58c0ad16113925fbe865fd6c`. APK artifact `WhatYouGottaDo-debug-apk` is ID `11004249452`, size `64,924,202` bytes, API ZIP digest `sha256:bc46afaf1e7f6bbff5eabe0082c333bae52f68696ee3c76f0c66ccdd13e24780`; downloaded `app-debug.apk` SHA-256 is `53BD149CB660BAACB62557832542AAE9FA48CF7795806BEB370CDA317689D9D9`.

## 2026-09-29 — Phase C1 canonical planning ownership (protocol 3.50.0 retained)

- C1 started from the post-B15 documentation head `4f670674ebcce3202081661f5d652f66131a0409` (the requested code baseline was `bb430cadc6420d5c2acd0d9861d34fda26d9f726`). Aggregate introduction was `43ce3e4efaa01cb263f91e7e7a6952fcc5d04470`; final implementation/test commit is `06edd22003d7ef36192c688e62ac936ec063a5ea`. The protocol registry and overview record the final implementation SHA as `lastAuditedCommit`.
- Before C1, B1/B2/B3/B4 were mirrored into `CONTROL.personalizedDecision.athleteStimulusNeedProfile`, and B5/B6 recovered the target plan from that mirror. C1 adds `CanonicalStimulusPlanningResult` with `athleteStimulusNeedProfile`, `qualityDoseHistory`, `decisionPortfolio` and `targetPlan`; the computation needs only prepared snapshot/state and shared legacy dose history. It runs once after CONTROL materializes so typed computation failures can return the existing CONTROL. CONTROL retains the mirror for compatibility; the independent result separately carries a read-only `controlProgramAudit`.
- B5 and B6 now receive the explicit canonical result. CONTROL request, B5 identity seed, B6 current-prescription baseline and B7/B8/B9 comparator/rollback dependencies remain unchanged. No routing, authority, persistence, schema, UI, physiological policy or build boundary changed.
- `CanonicalStimulusPlanningIndependenceTest` passed all 15 tests: six full-value B1–B4 parity contexts against the pre-C1 producer chain and mirror; removal of decision/need/target host fields; explicit H vs Strength-only mirror; once-only computation and completion; expected computation failure; cancellation and unexpected state/argument propagation. Removal tests compare B5 selections, B6 authorizations and final program fingerprints. The expected failure records one CONTROL build, no EXPERIMENTAL build, unchanged typed fallback diagnostics, and one completion.
- Focused C1/B5/B6/B14/B15/coverage/failure/routing/progress/build-accounting coverage passed 37 tests in 8 classes with 0 failures, errors or skips. The full 27-case report matches the pre-C1 hosted artifact from run `36498709049` exactly after newline normalization: 22 generated, 5 preflight rejects; CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary fallback 14 no-material, 3 scope, 1 B6 execution; every generated case has build counts 1/1/2/0. Routing behavior changed: NO.
- `:app:compileDebugKotlin`, canonical protocol validation (9 families, 36 protocols), whitespace checks and Community/Cloud contracts (9 tests) passed.
- The full local `:app:testDebugUnitTest --no-daemon` was attempted on the final implementation and failed after 4m38s because the Windows JBR test worker crashed with `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22` (JBR `21.0.11+1-1163.116-jcef`). Completed XML results: 259 files, 1,429 tests, 0 assertion failures, 0 errors, 3 skips. This is an incomplete full run, not a pass. The crash log was preserved outside Git; hosted Linux CI is required for the complete suite.
- Local `:app:assembleDebug --no-daemon` passed in 5m32s. APK SHA-256: `47518110DEE870B659A282EB5E0DADA218FFF083412D133D9461F627EA25E700`.

### C1 hosted verification

- Hosted Android Debug Build run [`36530905848`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36530905848) on `d8aac3fbfaa00f0f4c1a4a56cdc54941bcd6d917` passed in 8m56s (job `109284148932`). Protocol validation, Community/Cloud contracts, whitespace checks, the full debug unit-test task, coverage upload, APK assembly, CI signer verification and APK upload all passed.
- Downloaded JUnit results contain 337 XML files, 2,136 tests, 0 failures, 0 errors and 4 skips. All 15 C1 independence tests passed without skips. The hosted 27-case production coverage report matches the pre-C1 hosted report from run `36498709049` exactly after newline normalization; routing and diagnostics are unchanged.
- Coverage artifact `Stimulus-production-coverage`: ID `11016865670`, size `286,366` bytes, ZIP digest `sha256:d464536843e5287ca4a30519f64d37b45720d8e8884c612279267bb9f2606311`. APK artifact `WhatYouGottaDo-debug-apk`: ID `11016733314`, size `64,937,818` bytes, ZIP digest `sha256:903534dba5455a5dabd89240e4ecf4139835a6cfe7355d98d7ebf077aa003392`.
- Downloaded CI `app-debug.apk` SHA-256: `00B0FBDF3ED733C8740EAEEEB9347E2675F6E99712A4939BAC4598E582EAA4B8`. C1 stops here: request independence, B5 seed independence, B6 prescription-baseline independence and CONTROL prebuild removal remain future work.

## 2026-09-29 — Phase C2 canonical request independence (protocol 3.50.0 retained)

- Starting verified `main` was `83a0a4b5e11029a9a4e96a535ada8470c18f5631`. Implementation and focused regression commit is `f28e2748d7d58509b1ad7ff249aedb2a6996e36c`; protocol registry and overview identify that implementation/test commit as `lastAuditedCommit`.
- C2 removes CONTROL as the canonical request source for B5/B6/EXPERIMENTAL. `resolvePreparedProgramRequest` produces a separate orchestration value containing the complete resolved `ProgramSkeletonRequest` and `PlanningFrequencyProvenance`, based on preflight request/constraints, prepared state, gaps, intent, frequency evidence and horizon. `CanonicalStimulusPlanningResult` remains limited to B1–B4 data.
- B5 uses the prepared request for candidate selection and its experimental build. B6 receives required request and frequency provenance arguments for candidate selection, EXPERIMENTAL build and horizon audit; no nullable or CONTROL-request fallback remains. Normal CONTROL request drift emits typed `RESOLVED_REQUEST_PARITY` through the existing CONTROL fallback boundary. `GeneratedProgramSkeleton.request` remains for persistence and diagnostic/comparator fingerprints. CONTROL identities still seed B5, CONTROL items remain the B6 prescription baseline, and B7/B8/B9, routing and 1/1/2/0 build boundaries are unchanged.
- Added whole-request equality in the existing 27-case real Room/service corpus, explicit/inferred request coverage across Strength/H/mixed/badminton, and a conflicting CONTROL-request integration case asserting request-sensitive B5 selection and B6 request/frequency/horizon inputs.
- Local Node Community/Cloud contracts passed 9/9; protocol validation passed (9 families, 36 protocols); `git diff --check` passed. Local Gradle did not reach task configuration: Windows Java failed with `Unable to establish loopback connection` on `:app:compileDebugKotlin :app:compileDebugUnitTestKotlin` (also reproduced with the repository JBR 21), so local Android tests/build are not reported as passed.
- Initial hosted run `36544013885` reached Kotlin unit-test compilation and caught two nullable `StimulusTargetControlProgramAudit` test assertions; they were changed to explicit `requireNotNull` checks in follow-up test-fix commit `f28e2748d7d58509b1ad7ff249aedb2a6996e36c`.
- Hosted Android Debug Build run [`36544683613`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36544683613) on the final implementation/test commit passed. JUnit output contains 337 XML files, 2,138 tests, 0 failures, 0 errors and 4 skips. The new request-conflict B5/B6 test and explicit/inferred request-parity test both passed. The generated 27-case coverage report is byte-identical to the `main` baseline from run `36539189749` (SHA-256 `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`): 27 total, 22 generated, 5 preflight rejects; CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary fallback no material 14, scope 3, B6 execution 1; build counts and routes unchanged.
- Coverage artifact `Stimulus-production-coverage` is ID `11021379162`, size 286,822 bytes, ZIP digest `sha256:759045aadeeebe01d18df0f6cd6a4bfa2b5d8680e9b8059a04786da7bedd1a5c`. APK artifact `WhatYouGottaDo-debug-apk` is ID `11022915356`, size 64,938,930 bytes, ZIP digest `sha256:7431ce5c8465eeb649b5f5f3f662fd8a0f6d8c753510e19c8fdbab5d3690c1ee`. Downloaded `app-debug.apk` SHA-256: `B377A50A6E11EBFA7ED6A5CD5E0741A3FE0BC9BFE5924ACF1502BD97FD6F5BE7`.
- Final protocol/worklog documentation was pushed separately at `61a01310f0aaa9abde80157afe681ca44dd2e2b2`; docs-head Android Debug Build run `36546346797` completed successfully.

## 2026-09-29 — Phase C3 typed B5 incumbent identity seed (protocol 3.50.0 retained)

- Start: verified `main` HEAD `61a01310f0aaa9abde80157afe681ca44dd2e2b2`. Implementation/test commit: `58bda835ee8fbba4cda9e533ed3544d5ec5f4def`; the protocol overview and registry identify this commit as `lastAuditedCommit`. No protocol-version, schema, DAO, backup, UI or production-policy change.
- Before C3, `StimulusTargetCandidateSelector.build` received `GeneratedProgramSkeleton` and read the distinct `exerciseStableKey` set from CONTROL items. The selector now receives `StimulusIncumbentIdentitySeed`; `fromControl(control)` is the only one-way extraction boundary. The seed carries only owner pairs `(stableKey, selectionRole)`, with no request, prescription, decision, routing result, item or program object.
- B5 still sees the same unique stable-key set and emits the same `controlDirectCapabilityIdentities` trace. Repeated program rows for one exact owner pair deduplicate; the same stable key with distinct roles is retained. Blank stable keys and duplicate owner pairs are rejected. Empty selection roles are preserved because the existing `ProgramSkeletonItem` model permits them. With only identity fields present, conflicting duplicate identity metadata is unrepresentable.
- B5 no longer accepts a generated program or item. CONTROL remains the B5 seed source, so B5 seed source independence is **NO**. B6 current prescriptions remain built from CONTROL items and prescriptions; B7/B8/B9 comparators, rollback, fingerprints and routing remain unchanged. C1 `CanonicalStimulusPlanningResult` and C2 `ResolvedPreparedProgramRequest` ownership remain intact.
- Added tests for complete selection-plan/trace parity against the legacy CONTROL stable-key projection; selector execution after CONTROL is discarded; build signature independence from generated program/item types; malformed seed rejection; blank legacy role preservation; and owner-role losslessness.

### C3 local Gradle environment and verification

- Initial process `JAVA_TOOL_OPTIONS` was empty. User-level value was `-Djdk.net.unixdomain.tmpdir=C:\GradleIpc`; `C:\GradleIpc` exists and its ACL grants full access to SYSTEM, Administrators and the Administrator user. Gradle calls applied the workaround only in their current process; no repository Gradle file was changed.
- System Java and Gradle launcher: Temurin `17.0.20.1`. Actual Gradle daemon/test JVM: JetBrains JBR `21.0.11+1-1163.116-jcef`. A temporary Gradle settings hook verified `System.getProperty("jdk.net.unixdomain.tmpdir") == C:\GradleIpc` in the actual Gradle JVM.
- Initial `:app:compileDebugKotlin --no-daemon` smoke test succeeded (6m32s). After C3, `:app:compileDebugKotlin :app:compileDebugUnitTestKotlin --no-daemon` succeeded (7m20s). Local `:app:assembleDebug --no-daemon` succeeded (59s); local APK SHA-256 `3EACFE829320BCC0FB22E9A11308456B35379D2F9CD2170AF16DEC44C83B322B`.
- Focused B5/B6/B7/B8/B9, service integration, C1/C2 independence and production-coverage tests passed: 148 tests, 0 failures, 0 errors, 0 skips. The 27-case generated report is byte-identical to C2 (`67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`): 27 total, 22 generated, 5 no-history preflight rejects; CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary fallback no material 14, scope 3, B6 execution 1. Routes, fingerprints and `CONTROL=1`, `EXPERIMENTAL=1`, `TOTAL=2`, `THIRD=0` remain unchanged.
- `python scripts/validate_protocol_docs.py` passed (9 families, 36 protocols); Community/Cloud contract tests passed 9/9; `git diff --check` passed.
- Full local `:app:testDebugUnitTest --no-daemon` is **incomplete**, not a pass. The default-JIT attempt reached the Robolectric worker and crashed in `robolectric-nativeruntime.dll+0x5c22` (JBR `21.0.11+1-1163.116-jcef`). A retry used the previously successful process-only `-XX:TieredStopAtLevel=1`; Gradle reported 1,472 tests, 6 failures, 0 errors and 3 skips before the same native worker crash. The six reported failures were `RecordInputPersistenceTest` exceptions from Robolectric `ShadowLegacySQLiteConnection` (`Invalid window pointer`, `ShadowLegacyCursorWindow`); they were not application assertion failures. Crash reports were moved outside the repository to `%TEMP%\whatyougottado-c3-jvm-crash`.

### C3 boundary and remaining dependencies

- Before: CONTROL `GeneratedProgramSkeleton` → B5 selector.
- After: CONTROL → `StimulusIncumbentIdentitySeed(owners: List<StimulusIncumbentIdentity>)` → B5 selector. `StimulusIncumbentIdentity` fields are `stableKey` and `selectionRole`.
- B5 receives `GeneratedProgramSkeleton`: NO. CONTROL remains seed source: YES. B5 seed source fully independent: NO. B6 current-prescription baseline remains CONTROL-derived: YES. C1 canonical source independence: YES. C2 request independence: YES.
- Seed parity and role-losslessness tests passed; production coverage is exact-byte identical; routing changed: NO. Build accounting is CONTROL 1 / EXPERIMENTAL 1 / TOTAL 2 / THIRD 0.
- Remaining CONTROL dependencies: B5 typed incumbent seed source; B6 current-prescription baseline; B7/B8/B9 comparator, fingerprint and rollback program. Recommended next seam: B5 seed source independence, since C3 isolated that boundary to owner identity pairs while B6 still requires a full, exact prescription baseline.
- Hosted Android Debug Build run [`36560234974`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36560234974) passed on implementation/test commit `58bda835ee8fbba4cda9e533ed3544d5ec5f4def` in 9m51s. Protocol validation (9 families, 36 protocols), Community/Cloud contracts, whitespace checks, `:app:testDebugUnitTest`, production coverage upload, APK assembly, signer verification and APK upload all passed. Downloaded JUnit results contain 337 XML files, 2,143 tests, 0 failures, 0 errors and 4 skips. The hosted 27-case report matches the C2 baseline byte-for-byte (SHA-256 `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`). Coverage artifact `Stimulus-production-coverage` is ID `11028614936`, size 285,505 bytes, ZIP digest `sha256:782baee2a6256aac3b61db1c9353b2e8b62c0de975a392703bffdee3a15c87f9`. APK artifact `WhatYouGottaDo-debug-apk` is ID `11030400264`, size 64,939,706 bytes, ZIP digest `sha256:5862667e46c62f0184e4fa99d1368969c69e4c836d4dbc89c14ffa10715d3b2c`; downloaded `app-debug.apk` SHA-256 is `6E821134E31D516F33C07B046088E17F96C55655759AD3AED861064579FD6456`.

## 2026-09-29 — Phase C4 finalized builder seed source (protocol 3.50.0 retained)

- Starting verified `main` was `e5efeaef3b10d060d8d58772874f4824a9f00b32`; C3 implementation/test was `58bda835ee8fbba4cda9e533ed3544d5ec5f4def`. C4 implementation/test commit is `b2543ed0f1ab830273d099e3badf84676256421e`; an initial hosted regression caught and the follow-up restored the existing frozen builder-authority prefix. Protocol version remains `3.50.0`; no production policy, persistence, schema, DAO, backup, UI, or routing change.
- Before C4, CONTROL `GeneratedProgramSkeleton` → `StimulusIncumbentIdentitySeed.fromControl()` → B5. After C4, `PersonalizedProgramBuilder.buildWithArtifacts()` derives both the final skeleton and typed seed from the same finalized owner rows after completion, rebalancing, frequency expansion, post-split reflow and bounded-demand observation. The existing `build()` compatibility seam delegates once and returns `.program`. `CanonicalPreparedProgram` retains the seed for B5 and downstream explicit B6/B8/B9 arguments.
- Normal production `fromControl()` projections: **0**. The only service projection is the isolated injected-CONTROL test adapter. CONTROL remains built once. B6 `controlPrescriptions` still come from `control.items`; B7/B8/B9 comparison, fingerprints, rollback and routing are unchanged. Build counts remain CONTROL=1, EXPERIMENTAL=1, TOTAL=2, THIRD=0.
- C4 parity tests compare artifact seed against the exact final CONTROL projection across real personas, a frequency-expanded builder case, and prepared-service integration. Source-boundary tests verify the normal path uses builder artifacts and captures after the post-split reflow call. C1/C2/C3, B5-B9 routing/build-accounting and coverage regressions remain in the focused run.
- Local user `JAVA_TOOL_OPTIONS` was `-Djdk.net.unixdomain.tmpdir=C:\GradleIpc`; `C:\GradleIpc` exists. The Gradle launcher was Temurin `17.0.20.1`; actual Gradle/test JVM was JetBrains JBR `21.0.11+1-1163.116-jcef`. Initial compile smoke and post-change `:app:compileDebugKotlin :app:compileDebugUnitTestKotlin --no-daemon` passed (7m26s). The focused C4/C1/C2/C3/B5-B9/service/coverage suite passed: 129 tests, 0 failures, 0 errors, 0 skips.
- The local 27-case coverage report is byte-identical to the baseline SHA-256 `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`: 27 total, 22 generated, 5 preflight rejects; CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary fallback no material 14, scope resolution 3, B6 execution authority 1; all generated rows preserve build counts 1/1/2/0. Routing changed: NO.
- Full local `:app:testDebugUnitTest --no-daemon` is incomplete, not a pass. At 4m33s, the Windows JBR worker crashed with `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22`; Gradle observed a loopback worker connection reset. Partial JUnit output contained 259 suites, 1,430 tests, 0 assertion failures, 0 errors and 3 skips. This is a Robolectric native crash, not an application assertion failure. Hosted Linux CI is authoritative for the full suite.
- Initial hosted run [`36573835476`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36573835476) on the preceding C4 implementation commit completed 2,146 tests with 1 failure and 4 skips. Its only failure was `PostGenerationAuthorityFreezeTest`: the new artifact result type had changed the frozen pre-builder authority prefix SHA. The type was moved after the builder, restoring exact prefix SHA `e5485c32ad5d1c9ef342a4e405cff2eb8108234d232242e9a426000f6b0bc4e8`; local `PostGenerationAuthorityFreezeTest` then passed.
- `python scripts/validate_protocol_docs.py` passed (9 families, 36 protocols), Community/Cloud contracts passed 9/9, and `git diff --check` passed. Implementation/test commit was pushed to `main`.
- Final hosted Android Debug Build run [`36576447742`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36576447742) on `b2543ed0f1ab830273d099e3badf84676256421e` passed in 13m18s. All workflow steps passed: protocol validation, Community/Cloud contracts, whitespace, full debug unit tests, production coverage upload, APK assembly, signer verification and APK upload. The downloaded JUnit corpus contains 338 XML files, 2,146 tests, 0 failures, 0 errors and 4 skips. The hosted 27-case coverage report matches the expected C2 baseline SHA-256 `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63` exactly. Coverage artifact `Stimulus-production-coverage` is ID `11036944398`, 286,579 bytes, ZIP digest `sha256:ef6064eb9cd49b259c9f46e1f42b296b7223160e0371db7c5013de682ffc88be`. APK artifact `WhatYouGottaDo-debug-apk` is ID `11037894237`, 64,939,134 bytes, ZIP digest `sha256:a62b72e0bedc723bfacabaca511555c5ef85fde285fa0f33c2f69f2afc9c9e9f`; downloaded `app-debug.apk` SHA-256 is `5B7B65B9C98E98ED58654F37091F2239D056794B3DE24C0A493BE3D1C03407BD`.

## 2026-09-30 — Phase C5 B6 prescription-baseline source independence (protocol 3.50.0 retained)

- Starting verified `main` was `15da3b79bc33d912c1c6ca14a2293020e5a32c24`; C4 implementation/test commit was `b2543ed0f1ab830273d099e3badf84676256421e`. C5 implementation/test commit is `8d51e65bdc68960b86c46fa0b3f7829963085cfa`. Protocol remains `3.50.0`; no production prescription, authority, routing, persistence, schema, backup, or UI semantics changed.
- Before C5, B6 projected `(stableKey, selectionRole) -> PlannedPrescription` from `control.items`. After C5, the single builder artifact carries `StimulusIncumbentPrescriptionBaseline` alongside the final program and B5 seed. The baseline and seed are sibling projections from finalized builder prescription rows after completion, placement/rebalancing, frequency expansion, post-split reflow, authorization validation, and bounded-demand observation. `CanonicalPreparedProgram` carries the baseline, and normal B6 requires and consumes it explicitly. Normal-production B6 reads of `control.items` to construct its current-prescription baseline: **NO**. Baseline fallback to CONTROL: **NO**. The explicit `fromControl()` baseline projection is confined to the injected-CONTROL test adapter.
- `StimulusIncumbentPrescriptionBaseline` contains only `Map<StimulusPrescriptionOwnerIdentity, PlannedPrescription>`. Exact legacy `distinct().toList().toMap()` behavior and key iteration order are preserved: exact duplicate owner/prescription pairs collapse; roles remain distinct under one stable key; for different prescriptions under one owner, the last distinct prescription wins without changing the key's insertion position. Text, exact ordered sets (including RPE), rest seconds, and weight source remain lossless.
- Baseline parity passed across the 29-persona builder matrix, three representative builder fixtures, a prepared-service flow, and a real frequency-expansion case. B6 authorization/realization parity, multi-quality conflict parity, `PRESERVE_CONTROL_OWNER`, source-boundary and C1-C4 regressions passed. The focused local suite passed 68 tests with 0 failures, 0 errors and 0 skips. Local report SHA-256 remains `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`; totals remain 27 cases (22 generated, 5 preflight rejects), CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary no-material 14, scope 3, B6 execution 1; build accounting CONTROL=1 / EXPERIMENTAL=1 / TOTAL=2 / THIRD=0; routing changed: NO.
- Local environment on 2026-09-30 used user `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc`; the path exists. Gradle 9.3.0 launcher JVM was Temurin 17.0.20.1; actual Gradle/test JVM was JetBrains JBR 21.0.11+1-1163.116-jcef. Initial `:app:compileDebugKotlin --no-daemon` smoke and post-change main/unit-test compilation passed. Protocol validation passed (9 families, 36 protocols), Community/Cloud contracts passed 9/9, and `git diff --check` passed.
- Full local `:app:testDebugUnitTest --no-daemon` is incomplete, not a pass. After 4m51s, the Windows JBR test worker hit `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22`, followed by a Gradle worker connection reset. Partial XML output contained 259 suites, 1,430 completed tests, 0 assertion failures, 0 errors and 3 skips. This is the same external Robolectric native crash seen in the previous local run; hosted Linux CI is the complete result.
- Hosted Android Debug Build run [`36621916521`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36621916521) passed on `8d51e65bdc68960b86c46fa0b3f7829963085cfa` in 12m14s. All steps passed: protocol validation, Community/Cloud contracts, whitespace, full debug unit tests, coverage report upload, debug APK assembly, signer verification and APK upload. Downloaded JUnit output contains 339 XML files, 2,148 tests, 0 failures, 0 errors and 4 skips. Hosted coverage report SHA-256 is the exact expected baseline `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`.
- Hosted coverage artifact `Stimulus-production-coverage` is ID `11059107245`, size 288,443 bytes, archive SHA-256 `4d43bd4c9eef70b527b51e4a8d02d4d52cf79256528d67a07d2f74aa88c8773d`. APK artifact `WhatYouGottaDo-debug-apk` is ID `11059002504`, size 64,938,484 bytes, archive SHA-256 `83e2db8560d99e36c7af9213e77ee2f582500bfebd98b280ac4682fa24cb2401`; downloaded APK size is 68,526,771 bytes and SHA-256 is `D6E15A0AE44DAB25ED84F3417A2DB0621147977C4A989D31B0C4D560D9D1044A`.

## 2026-09-30 — Phase C6 B6 post-build realization source independence (protocol 3.50.0 retained)

- Starting verified `main` was `ed56b611ff939ad722d7a82b093ef977d1e32ac5`. C6 implementation/test commit is `783b94e628bcf1da5e949f3c8d8c3a0a55a000c0`; the overview and protocol registry identify it as `lastAuditedCommit`. Protocol remains `3.50.0` because realization semantics, routing, and production output are unchanged.
- Before C6, post-build B6 recovered direct-incumbent roles from `control.items` and formed its realization map from `(experimental.items + control.items).associateBy()`. After C6, `buildStimulusRealizationPrescriptionInputs` receives the selected candidates/traces, the C4 `StimulusIncumbentIdentitySeed`, the C5 `StimulusIncumbentPrescriptionBaseline`, and EXPERIMENTAL rows. Normal B6 realization reads `control.items`: **NO**; `control.request`: **NO**; `control.personalizedDecision`: **NO**. CONTROL remains in the B7/B8/B9 comparison, fingerprints, routing fallback and rollback boundary.
- Exact owner-set and map parity preserve roles and insertion order. Direct stable keys map through the seed to every exact role; the incumbent baseline is merged after experimental materializations, so it still wins on collisions. New experimental-only owners remain. The focused tests compare exact owner order, key order, all `PlannedPrescription` values, and deep Strength/Hypertrophy/combined/direct-incumbent realization-plan equality. B6 authorization is unchanged; build counts remain CONTROL=1 / EXPERIMENTAL=1 / TOTAL=2 / THIRD=0.
- Local verification used a process-scoped `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\GradleIpc`; the path exists. Gradle 9.3.0 used Temurin 17.0.20.1 to launch and JetBrains JBR 21.0.11+1-1163.116-jcef for the daemon/test JVM. The pre-change compile smoke and post-change main/unit-test compilation passed. Focused C1-C6, B6-B9, service and coverage tests passed 117 tests, 0 failures, 0 errors, 0 skips; 12 JUnit XML files. Protocol validation passed (9 families, 36 protocols), Community/Cloud contracts passed 9/9, and `git diff --check` passed.
- Local coverage report remains byte-identical to the 27-case expected baseline SHA-256 `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`: 22 generated, 5 preflight rejects; CONTROL 18, Strength 3, Hypertrophy 1, combined 0; primary no-material 14, scope 3, B6 execution 1; routing unchanged.
- Full local `:app:testDebugUnitTest --no-daemon` is incomplete, not a pass. At 4m31s the Windows JBR worker exited with `EXCEPTION_ACCESS_VIOLATION` in `robolectric-nativeruntime.dll+0x5c22`; Gradle then reported a worker connection reset. This was an external native test-worker crash, not an assertion failure. Hosted CI is the full-suite result.
- Hosted Android Debug Build run [`36632454346`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36632454346) passed on implementation/test commit `783b94e628bcf1da5e949f3c8d8c3a0a55a000c0` in 13m10s. Protocol validation, Community/Cloud contracts, whitespace, full debug tests, coverage upload, APK assembly, signer verification and APK upload passed. JUnit contains 340 XML files, 2,150 tests, 0 failures, 0 errors and 4 skips. Hosted report SHA-256 matches baseline `67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63`.
- Hosted coverage artifact `Stimulus-production-coverage` is ID `11062768027`, size 289,134 bytes, archive SHA-256 `61e73da9a13abcc1949217d12528c320c9fe41faa78d5351bc23eafb88dd9bc9`. APK artifact `WhatYouGottaDo-debug-apk` is ID `11063267784`, size 64,938,691 bytes, archive SHA-256 `09e995a10d627d9b9a736d2958d18b52c549521397cdb897533fb68be069f623`; downloaded APK is 68,526,771 bytes, SHA-256 `EF71EC80FC7CB18D84B909F41F405F39EF9F05CDF579DD999A0F0E05720870F0`.

## 2026-10-01 — Phase C7 canonical B5/B6 authority cutover

- The task named e7e63f0282f9f6071c4a653b8b0ed17ed69aea47 as its expected C6 starting point, but the fetched local and remote main already contained C7 commit 16b4770bf35e2ac9cbe51f9ad386a064205d5f41. Work proceeded as a C7 correctness closeout on that actual main, without rewriting history.
- Core implementation/test commit ac83b1ec02412ccceb15e23791a5cead82a075a6 removes CONTROL-derived incumbent identity and prescription inputs from normal B5/B6, adds exact compatible actual-history evidence, and retains B1–B4 targets plus B7/B8/B9 safety and rollback. Test follow-up commit fc010865ae637cd4d8b81b9ff53dee1f2e85655d updates the real reviewed Strength service case to expect the authorized existing B8/B9 route and refreshes C7 protocol/frozen-source regressions.
- B1–B4 logic and authority remain unchanged. The personalized planner runtime is now RECORD_BASED_PLANNER_0.14.3_KOTLIN_1; Program Builder protocol is 3.51.0. No app version was changed.
- C7 audit: 27 cases (22 generated, 5 preflight rejected); old C6 SHA-256 67f8feb8ca6f0a74b060ef234f0c710ac89550cced647bb5b4e0357bc2d61d63; C7 SHA-256 818e8fa6f67164eeaae0c938273a777d645874cf0eecd17f1e1795dc811434d9. Routes: C6 had 18 CONTROL, 3 B8_STRENGTH_V1, 1 B8_HYPERTROPHY_V1; C7 has 21 CONTROL and 1 B8_STRENGTH_V1. Three generated cases changed route; 19 and all five preflight cases retained it. All generated cases remained within CONTROL=1 / EXPERIMENTAL=1 / TOTAL=2 / THIRD=0.
- Local focused C7 suite passed: 94 tests, 0 failures, 0 errors, 0 skips. The three later service/fingerprint/frozen-source regressions passed across the affected-class runs. Full local Gradle unit testing completed 1,431 tests with 0 failures, 0 errors, and 3 skips before JBR 21 crashed in Robolectric nativePrepareStatement / robolectric-nativeruntime.dll; this was a native test-worker crash, not an assertion failure.
- The first Hosted CI run 36804386972 on ac83b1e exposed three test expectation failures: the newly authorized reviewed Strength route, the C7 runtime-version fingerprint, and the C7 allocator trace hash. These were corrected in fc01086. Follow-up Hosted CI run 36806675542 passed in 11m51s: 2,159 tests, 0 failures, 0 errors, 4 skips; protocol validation, contracts, coverage upload, debug APK assembly, signer validation, and artifact upload passed. The report SHA-256 matched the local C7 report 818e8fa6f67164eeaae0c938273a777d645874cf0eecd17f1e1795dc811434d9. APK artifact WhatYouGottaDo-debug-apk was 68,543,155 bytes with SHA-256 E86FB6916B1E4F9767E56751CB93F28F474B3D451F7D146E5381A35FE443B107. The documentation-only commit will receive its own Hosted CI run.

## 2026-10-02 — Phase C8 CONTROL-late production ordering (protocol 3.51.0 retained)

- Starting verified `main` was `f7fa7f209bc1c21d49b9601c9f879ffaa8fbd8d0`; C7 reference implementation/test commit was `fc010865ae637cd4d8b81b9ff53dee1f2e85655d`. C8 implementation/test commit is `8b79ceee7b5c7987daa621c43ab2a2734daa1203`; the overview and protocol registry set that SHA as `lastAuditedCommit`.
- Replaced normal CONTROL-first orchestration with a typed prepared context, canonical B1–B4, B5, B6 pre-authorization, one EXPERIMENTAL build, and B6 post-materialization before one late CONTROL build. CONTROL parity/audit/mirrors and comparison follow. The existing B7/B8/B9 policies remain unchanged. Protocol `3.51.0`, planner runtime `RECORD_BASED_PLANNER_0.14.3_KOTLIN_1`, and app version `0.5.1.5` are unchanged.
- Success order is canonical context/B1–B4 → B5 → B6 pre → EXPERIMENTAL → B6 post → CONTROL → late audit → comparison → B7 → B8 → B9. Shared snapshot/state/request identity, no CONTROL input to B1–B6, expected typed fallback counts, cancellation/unexpected propagation, selected-object identity, monotonic progress, and persistence purity are covered by tests. The 27-case report is byte-identical to C7 SHA-256 `818e8fa6f67164eeaae0c938273a777d645874cf0eecd17f1e1795dc811434d9`; route counts remain CONTROL 21, Strength 1, Hypertrophy 0, combined 0. All generated cases use CONTROL=1 / EXPERIMENTAL=1 / TOTAL=2 / THIRD=0.
- Local focused C8 suites passed 33 tests, 0 failures, 0 errors, 0 skips. Full local testing is incomplete: before the final typed B7/B8 wrapper adjustment, a Windows JBR 21 worker crashed after 1,433 tests (0 failures, 0 errors, 3 skips) in `robolectric-nativeruntime.dll`/SQLite native prepare with `EXCEPTION_ACCESS_VIOLATION` and a Gradle loopback reset. This is a native Robolectric crash, not a pass or application assertion failure. Protocol docs validation passed (9 families, 36 protocols).
- Hosted Android Debug Build run [`36887651269`](https://github.com/Mascollel-Ko/WhatYouGottaDo/actions/runs/36887651269) passed in 13m14s: 2,162 tests, 0 failures, 0 errors, 4 skips across 340 JUnit XML files; protocol validation, Community/Cloud contracts, whitespace, full unit tests, coverage upload, APK assembly, signer verification, and APK upload passed. Hosted report SHA-256 exactly matches C7. Coverage artifact ID `11175367970`, 292,228 bytes, archive SHA-256 `8c1bf958f6cd84745940ed65f4d5d0f09eacf6ca1f51c0d409a885fa9da1e9be`. APK artifact ID `11175811631`, 64,971,958 bytes, archive SHA-256 `7ff13a763cfd7a8edea0b6a3a3642e74234dc47bab90d1f8cec875cd5f552034`; downloaded APK SHA-256 `134888ABB57703D4D724C7E55719BAD0EA937A8D6EFAADC426F361A0AB581F0A`, signer validated. Detailed evidence is in `docs/c8_control_ordering_audit.md`. The docs-only commit receives its own Hosted CI run.

## 2026-10-02 — Phase C11 B5 non-selection provenance (protocol 3.51.0 retained)

- C10 PR #2 merged as `c6d648215d630c088bac1c10e9dd2e69870c8832`; merged-main CI run `36979078881` passed 2,175 tests (0 failures, 0 errors, 4 skips). C11 started on that verified main. Baseline routes: CONTROL 21 / Strength 1 / Hypertrophy 0 / Combined 0; coverage SHA-256 `818E8FA6F67164EEAAE0C938273A777D645874CF0EECD17F1E1795DC811434D9`.
- C11 implementation/test commit `a4e897077811b1f6cb953114912242ccc03fa3d7` adds transient, deterministic typed per-target B5 disposition and late exact CONTROL owner/role non-selection evidence. Existing B5 eligibility, lexicographic ranking, selected owners, material demand, B1–B6 authority, CONTROL-free B5 boundary, and generated programs remain unchanged. B7 consumes only exact canonical replacement evidence as one input while retaining B6, materialization, outcome, collateral, and B8 gates.
- The 27-case audit has 34 week-level removal rows / 17 exact owner-role pairs. Each pair has a same-key canonical replacement for at least one direct current B4 target; target-level no-demand, covered, and stable-key-tie states remain distinct. These explanations do not close any B7 blocker: counts remain unclosed 14 / unmet 9 / regressed 1 and routes remain CONTROL 21 / Strength 1 / H 0 / Combined 0.
- Hosted implementation CI run `36988506371` passed all workflow checks with 2,181 tests, 0 failures, 0 errors, 4 skips. Coverage artifact `11218249976` (467,433 bytes; archive SHA-256 `267dcdabfdbbe9e701c9328be2e0daeac52cf6b4b94e6c019e364d09ce09b216`) retains the baseline coverage SHA. APK artifact `11219415270` (65,039,332 bytes; archive SHA-256 `cf88d27883ddadba38d44ae53039e9ce8c808ebda3c6767efa430acd8c8387c3`); downloaded APK 68,625,075 bytes, SHA-256 `8259A46F1883D89EDA87BB62F016675DC2F3E8666F0E0196A64B8014C0155C09`; signer passed.
- Focused C11 tests passed; the full local run stopped after 1,434 tests when Windows JBR 21 crashed in Robolectric native SQLite, with no assertion failures/errors and 3 skips. Protocol validation (9 families / 36 protocols), Community/Cloud contracts (9/9), and whitespace passed locally. Detailed per-owner classifications and exact comparator evidence are in `docs/c11_b5_nonselection_provenance_audit.md`. The final documentation HEAD is validated by its own Hosted CI run.

## 2026-12-16 · AI 계획 조율

기록 탭의 28일 계획과 간소화 카탈로그를 결합했다. 진행 연결을 보존하는 전용 승인·저장 경로, 미리보기, 최신 묶음 복구를 추가했다. [AI 계획 조율 프로토콜](protocols/insight/AI_PLAN_ADJUSTMENT.md)
