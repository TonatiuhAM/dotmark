---
status: complete
phase: 05-inner-screen
source: [05-VERIFICATION.md]
started: 2026-12-08T16:50:17Z
updated: 2026-12-08T00:00:00Z
---

## Current Test

[testing complete]

Recording note: the user answered the whole UAT list with one sentence on 2026-12-08, verbatim: «Confirmo todo, ya puedes empezar con 5.1». The per-item results below are the orchestrator's reading of «Confirmo todo» against the six questions put to the user (the user did not break the answer down item by item). The decisions are in ADR-220 and ADR-221.

## Tests

### 1. Fold/unfold continuity on the physical hinge (HC-1, SC-06)
expected: Same screen, scroll position, panel selection, filter and open sheet (with its text) after each fold and unfold; folded, the day view and the sheet fill the width; the ritual shows the same card; a swipe held while folding is cancelled and the copy is byte-unchanged.
result: pass

### 2. Thumb reach, both hands, both screens (HC-2, SC-07)
expected: Every control reachable without changing grip, right hand with Modo zurdo off and left hand with it on, on the outer and the unfolded inner screen; inner screen mirrored in left-handed mode (content left, panel and rail right, + bottom-left of the content).
result: pass

### 3. Frame budget (HC-3, assumption A5, ADR-218)
expected: The user accepts the measured cost, asks for a Perfetto pass, or decides a change to the glass or the list.
result: pass
note: Accepted as measured (p90 8.9 to 10.9 ms against the ADR-103 baseline of 8.8 ms and the 8.33 ms budget at 120 Hz). No Perfetto pass; glass, blur and list unchanged. Recorded in ADR-220.

### 4. Device suite re-run on the post-review build
expected: `InnerScreenInstrumentedTest` reports OK (5 tests), unfolded portrait.
result: issue
reported: "4 of 5 pass (device re-run, 2026-12-08, Z Fold SM-F971B). `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` fails 3 of 3: the panel rail (C-04, ADR-211) sits over the Fechas calendar and the tap at the day-1 cell lands on Configuración."
severity: major
disposition: carried to phase 5.1 by user decision (gap G-05-1). Not fixed in Phase 5.

### 5. Pending planning readings and executor decisions
expected: Each reading confirmed or changed by the user; the pending marks are removed or the specs amended.
result: pass
note: ADR-207 (a)-(e), ADR-212 (R1-R8 and the parts of d, e, f not covered by Q1-Q9), ADR-215, ADR-216 and ADR-219 (the WR-04 sentence) confirmed on 2026-12-08 without changes. Their pending marks were replaced by a confirmation note (ADR-220).

### 6. Open question of spec 14 §8: close the «Problemas de formato» list when «Corregir todo» or a heading fix is discarded
expected: A user decision recorded as an ADR and in spec 14/03, or the question kept open.
result: pass
note: Answered yes (the list closes so «Ver qué pasó» is visible). Recorded in ADR-221, spec 14 §6/§8 and spec 03 §3.9. Not implemented in Phase 5; carried to phase 5.1 with a test.

## Summary

total: 6
passed: 5
issues: 1
pending: 0
skipped: 0
blocked: 0

## Gaps

- truth: "The device suite InnerScreenInstrumentedTest passes 5 of 5 on the post-review build (a day tapped in the Fechas calendar opens that day)"
  id: G-05-1
  status: carried
  reason: "The panel rail overlaps the Fechas calendar (C-04 placement, ADR-211 Q3); the tap on day 1 opens Configuración. Matches the user's own report for phase 5.1."
  severity: major
  test: 4
  carried_to: "phase 5.1 (.planning/phase-5.1-request.md, «Carried from Phase 5»); decision of the user 2026-12-08. Phase 5.1 must make this device test pass again: nothing may float over the sidebar."
