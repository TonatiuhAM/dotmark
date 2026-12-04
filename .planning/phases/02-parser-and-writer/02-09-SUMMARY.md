---
phase: 02-parser-and-writer
plan: 09
subsystem: testing
tags: [kotlin-jvm, junit4, exhaustive-sweep, real-fixture, adr, spec-03, testing-spec]

requires:
  - phase: 02-parser-and-writer
    provides: StateEdits, EntryEdits, FixEdits, EditApplier, LineOp, EditOutcome, LineDiff, Fixtures (plans 02-02 to 02-08)
provides:
  - RealFixtureSweepTest (syntheticFixturesSweep, realFixtureSweep) covering every action on every line of every fixture
  - ADR-108 to ADR-118 in .spec/decisions.md recording the phase 2 decisions
  - Spec 03 wording, ticked criteria and Estado updated; testing.md ticks and Estado updated
  - 02-VALIDATION.md fully green map
affects: [phase-03, phase-04]

actuals:
  tokens: 9800
  tasks: 3
  commits: 2
plan_head_before: 3488285bc7041e7cab7a6582a29c404e956479c4
plan_head_after: 517bcce2fabf3edba3575a0b4bbea468a4bd7374

tech-stack:
  added: []
  patterns:
    - "One sweep(document, label, redact) function shared by the synthetic and real fixture tests; failure messages carry label, action, index, kind and op types only"
    - "Redacted comparison through LineDiff.assertLines(redact = true) for the private fixture"

key-files:
  created:
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt
  modified:
    - .spec/decisions.md
    - .spec/03-markdown-format.md
    - .spec/testing.md
    - .planning/phases/02-parser-and-writer/02-VALIDATION.md

key-decisions:
  - "ADR-108 to ADR-118 record D-04, D-07 to D-18, the user's trailing-characters answer for malformed headings and the code names that differ from the glossary"
  - "The user approved, in their own words, the ADRs, the corrected 03 section 3.12.2 example and literal readings (a) to (k) exactly as the code and spec stand"

patterns-established:
  - "Exhaustive sweep: parse once, try every action at every index, check Ready edits for locality (changed indices equal op indices, other lines byte-identical with same LineKind) and exact inverse"
  - "Non-vacuity guard on the real fixture: total Ready count greater than 0, with no specific number asserted"

requirements-completed: [SC-01, EDIT-05, TEST-01]

coverage:
  - id: D1
    description: "Every action the core offers, applied to every line of the real fixture and of every synthetic fixture, edits only its own lines and its inverse restores the original bytes"
    requirement: "EDIT-05"
    verification:
      - kind: integration
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt#realFixtureSweep"
        status: pass
      - kind: integration
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt#syntheticFixturesSweep"
        status: pass
    human_judgment: false
  - id: D2
    description: "Full :core:test suite green on this machine with the real fixture present and nothing skipped"
    requirement: "TEST-01"
    verification:
      - kind: other
        ref: "JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help; every core/build/test-results/test/TEST-*.xml has failures=0, errors=0, skipped=0"
        status: pass
    human_judgment: false
  - id: D3
    description: "Phase decisions recorded as ADR-108..118, spec 03 and testing.md updated to what is implemented, only the listed lines changed"
    requirement: "SC-01"
    verification:
      - kind: other
        ref: "plan 02-09 Task 2 verify (decisions prefix hash, five spec 03 region hashes, testing.md body hash, 09-tags and glossary hashes, ADR existence loop)"
        status: pass
    human_judgment: true
    rationale: "Spec text is the project's source of truth; the user reviewed and approved it (reply: aprobado)"

duration: n/a
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 09: Exhaustive sweep, ADRs and spec closure Summary

**Exhaustive action sweep proving every core action on every line of the real and synthetic journals touches only its own lines and inverts byte-exact, with ADR-108..118 and the spec 03 and testing.md updates approved by the user.**

## Performance

- **Duration:** not measured (execution spanned a human-verify checkpoint and a continuation)
- **Completed:** 2026-12-04
- **Tasks:** 3
- **Files modified:** 5

## Accomplishments

- `RealFixtureSweepTest` with `syntheticFixturesSweep` (every synthetic fixture except `non-utf8.md`, never skipped) and `realFixtureSweep` (private fixture, skipped via `Assume` when absent). Both run one `sweep` that, for every index and every action (tapCircle, cancel, uncancel, editEntry with own text and tags, editEntry with a new text, convertNoteToTask, deleteEntry, hoistMalformedEntry, makeChildOfPrevious, fixDayHeading), applies each Ready edit, checks locality and re-parsed LineKind of untouched lines, delete sets equal to target plus descendants, state edits confined to the state character, and exact restoration by the inverse.
- The real-fixture sweep asserts a non-zero total of Ready outcomes (non-vacuous) without pinning any number, and its failure messages never include line text.
- Full `:core:test` is green on this machine with the real fixture present: 17 result XMLs, every one with `failures="0"`, `errors="0"` and `skipped="0"`; `:app:help` configures. The private fixture is not tracked by git.
- `.spec/decisions.md` gained ADR-108 to ADR-118 (existing 413 lines unchanged). `.spec/03-markdown-format.md` carries the agreed wording in §3.2, §3.5, §3.9, §3.9.1, §3.10, §3.11, the corrected §3.12.2 example, 11 ticked §7 criteria and the updated §9. `.spec/testing.md` has 26 ticked boxes and updated §9.
- `02-VALIDATION.md` is fully green, `nyquist_compliant: true` and `wave_0_complete: true` (`status: draft` left for validate-phase).
- Task 3 resolved: the user replied "aprobado" (their own words), approving ADR-108..118, the §3.12.2 example correction and literal readings (a) to (k) as the code and spec stand. No spec or code changes requested and no gap-closure items.

## Task Commits

1. **Task 1: Exhaustive action sweep over the real fixture and every synthetic fixture** - `368c2c5` (test)
2. **Task 2: ADRs and spec updates (CLAUDE.md rule 5)** - `517bcce` (docs)
3. **Task 3: User review of spec, ADRs and literal readings** - checkpoint, no commit; approved with "aprobado"

**Plan metadata:** recorded in the docs commit that adds this SUMMARY (docs: complete plan).

## Files Created/Modified

- `core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt` - exhaustive sweep over real and synthetic fixtures
- `.spec/decisions.md` - ADR-108 to ADR-118 under the phase 2 dated section
- `.spec/03-markdown-format.md` - clarified wording, §3.12.2 example, ticked criteria, Estado and date
- `.spec/testing.md` - ticked §4.1 to §4.3 (except migrate and un-migrate), §7 criteria, Estado and date
- `.planning/phases/02-parser-and-writer/02-VALIDATION.md` - per-task statuses green, Wave 0 and sign-off ticked

## Decisions Made

- ADR-108 to ADR-118 as listed above; the user confirmed them verbatim at the checkpoint.
- Migrate and un-migrate test cases in testing.md stay unticked (D-06, phase 3 scope), as do the insertion, migrate, dominant-unit-for-new-children, UI-confirmation and new-line-separator criteria in spec 03.

## Deviations from Plan

None in scope or behavior. Two execution notes:

- The plan's precondition (private fixture present, run in the main checkout) held in this linked worktree because the fixture file is present here; it was never copied or staged.
- The per-plan commit ledger file could not be written; `commits:` is measured from the recorded base hash with `git rev-list --count` and equals 2 (Tasks 1 and 2).

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Known Stubs

None.

## Threat Flags

None. T-02-22 mitigated (redacted sweep messages, no fixture-derived content or figures in tests, ADRs or this SUMMARY, fixtures/private untracked); T-02-23 mitigated (hash guards held); T-02-24 mitigated (blocking checkpoint, only the user's own reply counted).

## Next Phase Readiness

- Phase 2 criteria 1 to 4 hold together on the real fixture; the spec Fase 1 done-when (byte-exact round trip with the real fixture, writer green) is met and recorded in the specs.
- Phase 3 (migrate and un-migrate, insertion, new-line separator) can plan from ADR-108..118 and the updated spec 03.

## Self-Check: PASSED

- FOUND: core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt
- FOUND commits: 368c2c5, 517bcce (ancestors of HEAD)
- Measured commits since plan_head_before: 2

---
*Phase: 02-parser-and-writer*
*Completed: 2026-12-04*
