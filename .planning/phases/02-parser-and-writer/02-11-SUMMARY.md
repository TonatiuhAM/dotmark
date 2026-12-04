---
phase: 02-parser-and-writer
plan: 11
subsystem: writer
tags: [kotlin, writer, fix-edits, hierarchy, adr-121, gap-closure, sweep]

requires:
  - phase: 02-parser-and-writer
    provides: plan 02-10 ADR-121 and spec 03 3.9 (spec first); 02-08 FixEdits and FixTest; 02-REVIEW WR-01 and WR-02
provides:
  - FixEdits.makeChildOfPrevious at the previous entry's level + 1 in the dominant unit, with a Hierarchy.parents check
  - FixTest tests that pin the resulting parent (30 tests)
  - RealFixtureSweepTest strict own-text rule (EMPTY_TEXT only) and the make-child invariant on every fixture
affects: [phase-4-ui-correction-actions, 02-verification, 02-uat-re-verification]

actuals:
  tokens: 3580
  tasks: 3
  commits: 4
plan_head_before: b11b81237720de2c53ceefad36e8db8957680809
plan_head_after: ec6bf81401c6809d1ba29d5508e4f878f2edac0f

tech-stack:
  added: []
  patterns: ["required-parent parameter on rewriteEntry: hoist passes none, make-child passes the previous entry", "sweep invariants written independently of the code under test"]

key-files:
  created: []
  modified:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt

key-decisions:
  - "makeChildOfPrevious implements ADR-121 as written; no new RejectReason, hoistMalformedEntry and fixDayHeading unchanged"

requirements-completed: [EDIT-04, EDIT-05]

coverage:
  - id: D1
    description: "makeChildOfPrevious leaves the malformed line one level below the previous entry of its day, in the dominant unit, as its child, and rejects with NO_PREVIOUS_ENTRY without one"
    requirement: "EDIT-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt (30 tests, parent pinned through parentOf)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Exhaustive sweep fails on any own-text rejection other than EMPTY_TEXT and checks the ADR-121 parent and level on every MalformedEntry of every fixture, the real one included"
    requirement: "EDIT-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt#syntheticFixturesSweep and #realFixtureSweep"
        status: pass
    human_judgment: false

duration: 4 min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 11: Make-child at previous level + 1 (ADR-121) Summary

**«Hacer subtarea de la anterior» now leaves the malformed line one level below the previous entry of its day, in the file's dominant unit, and the core re-reads the result and requires that entry as its parent; the sweep no longer tolerates own-text rejections other than EMPTY_TEXT.**

## Performance

- **Duration:** 4 min
- **Started:** 2026-12-04T05:27:36Z
- **Completed:** 2026-12-04T05:31Z
- **Tasks:** 3
- **Files modified:** 3

## Accomplishments
- `FixEdits.makeChildOfPrevious`: `previousEntryInDay` returns the index of the nearest Task or Note (null at a valid year or day heading; opaque lines, MalformedDayHeading and other MalformedEntry are skipped). The new indentation is `dominantIndentUnit.prefix` repeated (previous level + 1) times. `rewriteEntry` gained an optional `requiredParent`; make-child passes the previous entry and `Hierarchy.parents` over the post-edit kinds must give it, otherwise REPARSE_MISMATCH (ADR-114, ADR-121). Hoist passes none and behaves as before.
- The user's example holds: `children.md` line 10 becomes two tabs + `- [ ] mal indentada`, a child of line 9, while line 11 keeps parent 3.
- FixTest grew from 17 to 30 tests: levels 0/1/2, a parentless previous entry (ADR-110), dominant tab and 4 spaces including the previous entry in the other unit, malformed indents of 1, 2, 3, 5 spaces and both tab/space mixes, skipped opaque lines, MalformedDayHeading and other MalformedEntry, Note and malformed Note, spec-example line 13, four NO_PREVIOUS_ENTRY cases, CRLF kept, and a second application rejected with Mismatch. Every Ready case goes through `assertEntryFix`, which now asserts the parent.
- RealFixtureSweepTest (WR-02): own-text rejection tolerance reduced to EMPTY_TEXT. New invariant, with its own `previousEntryInDay` independent of FixEdits: make-child on every MalformedEntry is Ready with parent = previous entry and level + 1, or Rejected(NO_PREVIOUS_ENTRY) when none exists. Messages carry label, action, index, kind, op types and reason only.
- Full run `:core:test :app:help` is green: 17 test-results XMLs, none with skipped, failures or errors above 0 (`grep -L` for each of the three attributes prints nothing), 170 tests in total, RealFixtureSweepTest ran with the private fixture present (2 tests, 0 skipped). No path under `fixtures/private` is tracked; `.spec/` is untouched.

## Task Commits

1. **Task 1 (tracer, RED):** `985a90b` test - FixTest pins the parent; children.md and dominant-unit cases failed against the old code (assertion on the corrected line)
2. **Task 1 (tracer, GREEN):** `f881b17` feat - FixEdits implements ADR-121; tracer verify re-run end to end passed before expanding
3. **Task 2:** `d8ff9de` test - parent-pinning matrix (no separate RED: the cases pass on the Task 1 implementation, as the plan allows)
4. **Task 3:** `ec6bf81` test - strict sweep and make-child invariant

**Plan metadata:** committed separately (docs: complete plan)

## TDD Gate Compliance

RED `985a90b` precedes GREEN `f881b17`. RED evidence: FixTest run with 17 tests, 2 failed (`childrenFixtureMakesTheLineAChildOfThePreviousEntryAtOneTab`, `dominantUnitIsFourSpacesWhenSpacesOutnumberTabs`), both on the line assertion for the planned indentation, not on a compile or load fault; the other 15 passed. Semantic assessment: the target tests executed and failed because the old code produced one unit at level 1 where ADR-121 expects level previous + 1. Mutation checks (temporary, reverted, not committed): forcing the old fixed level made 10 FixTest tests fail and both sweep tests fail (the real fixture one included), so the new tests and the sweep discriminate on the rule.

## Deviations from Plan

None - plan executed exactly as written.

## Spec criteria (CLAUDE.md rule 5)

No criterion needs ticking, as expected: testing.md 4.3 «Corregir una entrada o un heading mal formados reescribe solo esa línea» is already `[x]`, and the 03 §7 criterion «La acción corregir … previa confirmación …» stays unticked because the confirmation is UI (Phase 4). No new decision for `.spec/decisions.md`: ADR-121 already records the rule. `.spec/` was not modified by this plan.

## Known Stubs

None.

## Threat Flags

None. No new endpoints, auth paths or file access; mitigations T-02-27, T-02-28 and T-02-29 are in place (parent check, redacted sweep messages, EMPTY_TEXT-only tolerance).

## Issues Encountered

None. The sweep passed on the real fixture; nothing from that fixture was opened, printed or staged.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- G-02-1 is implemented as ADR-121 states; WR-01 and WR-02 of 02-REVIEW are closed. The user re-checks G-02-1 at UAT re-verification.
- Phase 4 UI will own the confirmation step of the correction actions.

## Self-Check: PASSED

- Commits `985a90b`, `f881b17`, `d8ff9de`, `ec6bf81` are ancestors of HEAD; `git rev-list --count` from the plan ledger base gives 4.
- Modified files exist; `git diff --name-only` over the plan range lists only FixEdits.kt, FixTest.kt and RealFixtureSweepTest.kt.
- All task `<verify>` and acceptance greps passed (no fixed `expectedLevel = 1` outside comments, `Hierarchy.parents` present, no `REPARSE_MISMATCH` in the sweep outside comments).

---
*Phase: 02-parser-and-writer*
*Completed: 2026-12-03*
