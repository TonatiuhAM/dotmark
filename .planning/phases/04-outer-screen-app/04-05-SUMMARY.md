---
phase: 04-outer-screen-app
plan: 05
subsystem: domain
tags: [use-cases, undo, kotlin, coroutines, file-integrity]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-01 TaskUseCases, UseCaseResult, Clock and AppContainer
provides:
  - UndoStack (cap 20, drop oldest, LIFO, clear generation, top StateFlow), UndoEntry, UndoKind
  - TaskUseCases toggleDone, migrate, unmigrate, cancel, uncancel, delete and undo
  - UseCaseResult.Done(offerUndo, warnings) and UseCaseResult.UndoDiscarded(info, next)
  - AppContainer.undoStack owned for the process lifetime
  - UseCaseFixture, a test helper that wires a real temp journal to the use cases
affects: [04-13, 04-16]

actuals:
  tokens: 8002
  tasks: 3
  commits: 6
plan_head_before: 91b6fec38136d3b7fc0f8daa73f5da6f08b99ef3
plan_head_after: e211985a7070a8777f6125ee27dda6fd33a1f27b

tech-stack:
  added: []
  patterns:
    - "Every task-state use case builds a core Action from the rendered model and goes through FileRepository.write; nothing in domain/ edits text"
    - "One private run(action, pushKind, targetLine) maps WriteOutcome with an exhaustive when and is the only place an undo entry is pushed"
    - "undo() pops before it writes, so an entry can never be applied twice; only a write that could not happen (NotWritable, Failed) puts it back"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/UndoStack.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/UndoStackTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/TaskUseCasesTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/UndoChainTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/UseCaseFixture.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/UseCaseResult.kt
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt

key-decisions:
  - "The use cases take the undo entry's targetLine from the rendered model line (model.document.lines[index].text), so the AttemptedAction(UNDO, line) shown in 'Ver que paso' names what the user saw"
  - "A repository Rejected during undo is reported as UndoDiscarded(info = null, next) and the entry is dropped; the core can reject a recorded edit only when it no longer applies, which is the same situation as a discard"

requirements-completed: []

coverage:
  - id: D1
    description: "UndoStack keeps at most 20 entries, drops the oldest, pops in exact push order, and its generation guard stops a stale write from pushing"
    requirement: "ARCH-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/UndoStackTest.kt (9 tests)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Complete, migrate, cancel and delete push an undo entry only after a Written outcome; uncheck, un-migrate and un-cancel push nothing (D-07, ADR-138)"
    requirement: "ACT-05"
    verification:
      - kind: unit
        ref: "TaskUseCasesTest#completingFromEveryNonDoneStateWritesDoneAndPushesCompleted, #uncheckingWritesPendingAndPushesNothing, #unmigratePushesNothingAndKeepsAnEditedCopyWithAWarning, #uncancelAcceptsDashAndSlashWritesPendingAndPushesNothing, #deleteRemovesTheEntryAndItsChildrenAndPushesDeleted"
        status: pass
    human_judgment: false
  - id: D3
    description: "Tap-circle edges: migrated, cancelled and UNKNOWN become done; completing a parent completes only its pending children; unchecking changes only the parent"
    requirement: "ACT-01"
    verification:
      - kind: unit
        ref: "TaskUseCasesTest#completingFromEveryNonDoneStateWritesDoneAndPushesCompleted, #completingAParentChangesTheParentAndItsPendingChildOnly, #uncheckingAParentLeavesItsChildren"
        status: pass
    human_judgment: false
  - id: D4
    description: "Migrate targets Clock.today().plusDays(1) including the year rollover; un-migrate returns COPY_KEPT for a modified copy"
    requirement: "ACT-02"
    verification:
      - kind: unit
        ref: "TaskUseCasesTest#migrateTargetsTomorrowAcrossTheYearBoundary, #unmigratePushesNothingAndKeepsAnEditedCopyWithAWarning, #unmigrateOfAnUntouchedCopyRemovesItAndPushesNothing"
        status: pass
    human_judgment: false
  - id: D5
    description: "Cancel writes [-] on the task and its pending children only, never [/]; un-cancel accepts [-] and [/]; an empty-text task and a childless task change one character of one line"
    requirement: "ACT-03"
    verification:
      - kind: unit
        ref: "TaskUseCasesTest#cancelWritesDashOnTheParentAndPendingChildrenOnly, #cancelOfAChildlessTaskChangesOneCharacterOfOneLine, #cancelNeverWritesSlash, #cancelOfATaskWithEmptyTextStillWorks; UndoChainTest#twoCancelsPushTwoEntriesAndUndoRestoresTheExactBytes"
        status: pass
    human_judgment: false
  - id: D6
    description: "Undo of complete, migrate, cancel and delete in reverse order restores the original bytes exactly; a discarded entry is dropped with its DiscardInfo and the next entry stays available; a failed or impossible write puts the entry back; an empty-stack undo writes nothing"
    requirement: "ACT-05"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/UndoChainTest.kt (9 tests)"
        status: pass
    human_judgment: false
  - id: D7
    description: "A tap on a row whose line was rewritten outside the app between render and tap returns Warn and writes nothing (T-04-10); an undo whose lines changed returns UndoDiscarded (T-04-09)"
    requirement: "ARCH-02"
    verification:
      - kind: unit
        ref: "TaskUseCasesTest#anExternalRewriteOfTheTargetBetweenRenderAndTapWarnsAndWritesNothing; UndoChainTest#anExternalChangeToTheCopyDiscardsOnlyThatEntry"
        status: pass
    human_judgment: false

duration: 20 min
completed: 2026-12-05
---

# Phase 4 Plan 05: Task-state use cases and multi-level undo Summary

**An UndoStack (cap 20, LIFO, owned by AppContainer) and use cases for toggle, migrate, un-migrate, cancel, un-cancel, delete and undo, each a thin wrapper over a core Action and FileRepository.write, proven on real temp files down to exact bytes.**

## Performance

- **Duration:** 20 min
- **Completed:** 2026-12-05
- **Tasks:** 3 (all TDD)
- **Files:** 5 created (1 main, 4 test), 3 modified
- **Tests:** UndoStackTest 9, TaskUseCasesTest 14, UndoChainTest 9; `:core:test :app:testDebugUnitTest` exits 0

## Accomplishments

- `UndoStack` holds at most 20 entries and drops the oldest on overflow. Order is push order only. `clear()` bumps `generation`, and `pushIfGeneration` makes a write that finishes after a file switch push nothing. `top` is a `StateFlow` of the current head for the UI.
- `TaskUseCases(repository, undo, clock)` exposes `toggleDone`, `migrate` (target `clock.today().plusDays(1)`), `unmigrate`, `cancel`, `uncancel`, `delete` and `undo`. A single private `run` maps `WriteOutcome` exhaustively and is the only place an entry is pushed: after a `Written` complete (not uncheck), migrate, cancel or delete (D-07, ADR-138).
- `undo()` pops the newest entry before writing it as the recorded inverse `EditAction(AttemptedAction(UNDO, line), written model, inverse)` through `FileRepository.write`. Written offers the next kind; Discarded and Rejected drop the entry and return `UndoDiscarded`; NotWritable and Failed push it back and return `RolledBack` (D-08).
- `AppContainer` owns `undoStack`, so it lives for the process and survives fold, screen and configuration changes (D-10, ADR-141).
- `UseCaseResult.Done` is now `Done(offerUndo, warnings)`, so the un-migrate `COPY_KEPT` warning reaches the caller (spec 06 section 3.2, ADR-087).

## Task Commits

1. **Task 1 RED: failing test for the capped LIFO undo stack** - `3a1dfc1` (test)
2. **Task 1 GREEN: capped LIFO UndoStack** - `4599ca9` (feat)
3. **Task 2 RED: failing tests for the task-state use cases** - `6e27241` (test)
4. **Task 2 GREEN: use cases with the D-07 push rule** - `e5837a0` (feat)
5. **Task 3 RED: failing multi-level undo chain tests** - `b77126c` (test)
6. **Task 3 GREEN: undo() writes the inverse through the repository** - `e211985` (feat)

**Plan metadata:** the docs commit that adds this SUMMARY, STATE.md and ROADMAP.md.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Added a test helper, `UseCaseFixture.kt`, outside the plan's file list**
- **Found during:** Task 2
- **Issue:** TaskUseCasesTest and UndoChainTest both need the same wiring (a real temp journal, a repository, an UndoStack, a fixed Clock, helpers to find a line and to rewrite the file as an external editor would). Duplicating it in two test classes would drift.
- **Fix:** One shared test-only helper in `app/src/test/.../domain/UseCaseFixture.kt`. No production code depends on it.
- **Files modified:** `UseCaseFixture.kt`
- **Commit:** `6e27241`

**2. [Rule 1 - Test assumption] A "modified copy" for COPY_KEPT is a copy whose state changed, not one whose text changed**
- **Found during:** Task 2
- **Issue:** The first draft of the un-migrate test rewrote the copy's text. The core finds the copy by its text, so a text edit makes it not found (nothing kept, no warning); the core's own tests change the state or the children instead.
- **Fix:** The test marks the copy `[x]` outside the app, matching the core's `copyMarkedDoneKept` case, and asserts `COPY_KEPT`.
- **Files modified:** `TaskUseCasesTest.kt`
- **Commit:** `e5837a0`

**Total deviations:** 2 auto-fixed. **Impact:** none on behavior.

## Authentication Gates

None.

## Issues Encountered

None. The `undo()` function was drafted together with Task 2 and set aside until its tests existed, so Task 3 is a real RED then GREEN.

## Requirements

`requirements-completed` is empty on purpose. ARCH-02, ACT-01, ACT-02, ACT-03 and ACT-05 stay unchecked in REQUIREMENTS.md: this plan delivers their domain behavior, and the gestures, haptics, animation, notice and ViewModel state that finish them belong to the UI plans (04-13, 04-16 and siblings).

## Open assumption carried from the plan

The ACT-01 edge-probe row remained unclassified (flagged in the plan). It was treated as exactly spec 06 section 3.1 plus the stale-tap race, and both are covered by tests (D3, D7). Nothing in `.spec/` was edited by this plan.

## Known Stubs

None.

## Threat Flags

None. No new network, auth or file-access surface; all writes go through `FileRepository.write`.

## Next Phase Readiness

Plans 04-13 and 04-16 can call `container.taskUseCases.*` and observe `container.undoStack.top`. `UseCaseResult.Done.offerUndo` and `UseCaseResult.UndoDiscarded.next` carry what the notice needs to offer the next entry (ADR-140).

## Self-Check: PASSED

All created files exist, and commits `3a1dfc1`, `4599ca9`, `6e27241`, `e5837a0`, `b77126c`, `e211985` are ancestors of HEAD.
