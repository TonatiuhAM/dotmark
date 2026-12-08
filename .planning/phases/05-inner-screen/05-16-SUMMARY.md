---
phase: 05-inner-screen
plan: 16
subsystem: ui-format-fixes
tags: [kotlin, compose, tdd, fix-all, file-integrity, c-03, adr-210, adr-138]

requires:
  - phase: 05-inner-screen
    provides: "FixEdits.fixAll, FixBatch, Actions.fixAll, FIX_ALL and CONTEXT_CHANGED in core (05-14); ADR-210 wording (05-11, 05-12)"
provides:
  - "EntryUseCases.fixAllPreview and fixAll (one verified write, no undo)"
  - "AppViewModel fixAllPreview, fixAllConfirm, onFixAll, onConfirmFixAll, onCancelFixAll, back order and sheetOpen"
  - "The Corregir todo action of the format list and the FixAllConfirm sheet, wired in AppRoot"
  - "FormatFixAllTest: nine end-to-end proofs on temporary files"
affects: [05-10 ticking of spec 03 section 7 and testing.md 4.3 (named proofs: FixAllTest, FixAllActionTest, EntryUseCasesTest, FormatFixAllTest)]

plan_head_before: d5afd6c91d8f89225fca38fa23bf25d76825a562
plan_head_after: 0a26d3d62ed54a41649ffe2951d70a7c72a2f09f
actuals:
  tokens: 9000
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns:
    - "Confirmation sheet whose state holds the model and the batch it was planned on; the confirm writes that batch, never a recomputed one"
    - "Sheet action offered by passing a nullable callback (null hides it)"

key-files:
  created:
    - app/src/test/java/dev/tonatiuham/dotmark/ui/FormatFixAllTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/FormatFixes.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/EntryUseCasesTest.kt

key-decisions:
  - "An empty batch passed to EntryUseCases.fixAll returns RolledBack(NOTHING_TO_FIX) before the repository is touched, because Actions.fixAll requires a non-empty batch"
  - "The confirmation shows a visible title Corregir todo (heading semantics) above the rows, next to its spoken title; its list is capped at 360 dp and scrolls, so the sheet stays compact like the heading confirmation"
  - "Each entry row is one merged accessibility node (line plus the fix name); a heading row is one text, «antes» → «después»"

patterns-established:
  - "FixAll state (model plus batch) lives in the ViewModel, joins sheetOpen, is cleared by closeSheets and by back at the heading-confirmation level"

requirements-completed: [EDIT-04, STATE-01]

duration: 8 min
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 16: Corregir todo UI Summary

**The format-problems list now offers "Corregir todo" only when something is fixable; it opens one confirmation (FixAllConfirm) listing every change and, on confirm, writes the confirmed FixBatch once through the verified pipeline with no "Deshacer", leaving the list open with the unfixable problems.**

## Performance

- **Duration:** 8 min
- **Started:** 2026-12-08T06:39:18Z
- **Completed:** 2026-12-08T06:47:00Z
- **Tasks:** 2 (both TDD)
- **Files modified:** 6 (1 created, 5 modified)

## Accomplishments

- `EntryUseCases.fixAllPreview(model)` is pure; `fixAll(model, batch)` runs `Actions.fixAll` through the existing `run`, pushes nothing on the undo stack (ADR-138) and returns `Warn` (kind FIX_ALL) when a batch line or its context changed.
- `AppViewModel` holds the confirmation as `FixAll(model, batch)`: `onFixAll` opens it only when the preview has items, `onConfirmFixAll` writes that same batch inside `sheetWrite` (atomic busy flag), `onCancelFixAll` drops it. `closeSheets` clears it but not the format list; back closes it before the list; it joins `sheetOpen` (so the navigation pane is inert while it is open).
- `FormatProblemsList(onFixAll)` shows the "Corregir todo" action under its title; `FixAllConfirm` lists heading rows as «antes» → «después» and entry rows as the trimmed line plus "Pasar a nivel superior" or "Hacer subtarea de la anterior", then the accent confirm and "Dejar como está". AppRoot renders it next to HeadingFixConfirm, so it covers the content pane at its width (ADR-194).
- The per-problem "Corregir" and both single-fix flows are untouched.

## RED evidence and TDD gates

- Task 1 RED (`bbdd37b`): four tests in EntryUseCasesTest plus compiling stubs of `fixAllPreview` (empty batch) and `fixAll` (RolledBack "stub"). Three failed on the planned assertions (preview has no items, the file is not corrected, no Warn with FIX_ALL); the fourth (an unfixable heading alone has no items) passes by design. Semantic assessment: the targets ran and failed on assertions about the planned behavior, not on build or fixture faults. The `tdd-red-evidence` classifier was not run for this plan (Gradle JUnit XML report was inspected directly).
- Task 1 GREEN (`d7cd88e`): EntryUseCasesTest, UndoStackTest, UndoChainTest, SheetsFlowTest green.
- Task 2 RED (`7060334`): FormatFixAllTest with nine tests; the commit adds only the three test-tag constants so it compiles. Eight failed in `openFixAll` waiting for the "Corregir todo" action (planned: action missing); the ninth (only an unfixable heading has no action) passes by design.
- Task 2 GREEN (`0a26d3d`): FormatFixAllTest 9/9, SheetsFlowTest 22, ContinuityTest 17, EditSheetTest, StatesTest and ConflictBannerTest green; full suite green.
- Gate order: test, feat, test, feat. No REFACTOR commit.

## Task Commits

1. **Task 1 RED: failing fixAll use case tests** - `bbdd37b` (test)
2. **Task 1 GREEN: fixAll use case and ViewModel confirmation state** - `d7cd88e` (feat)
3. **Task 2 RED: failing Corregir todo UI tests** - `7060334` (test)
4. **Task 2 GREEN: action and FixAllConfirm sheet** - `0a26d3d` (feat)

**Plan metadata:** the docs(05-16) commit that carries this SUMMARY, STATE.md and ROADMAP.md.

## Files Created/Modified

- `app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt` - `fixAllPreview`, `fixAll`
- `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt` - `fixAllPreview`, `fixAllConfirm`, `onFixAll`, `onConfirmFixAll`, `onCancelFixAll`, `FixAll` holder, `sheetOpen`, `closeSheets`, `onBack`
- `app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/FormatFixes.kt` - constants and tags, `FixAllConfirm`, `onFixAll` of `FormatProblemsList`
- `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt` - action wiring and the sheet
- `app/src/test/java/dev/tonatiuham/dotmark/domain/EntryUseCasesTest.kt` - four fixAll cases
- `app/src/test/java/dev/tonatiuham/dotmark/ui/FormatFixAllTest.kt` - nine end-to-end cases (temporary files only)

## Proofs of the plan truths

- Action only when fixable, per-problem "Corregir" kept: `theListOffersCorregirTodo...`, `aFileWithOnlyAnUnfixableHeadingHasNoCorregirTodo`.
- Confirmation lists every change, writes nothing before confirm: `theListOffersCorregirTodo...`, `dejarComoEstaClosesTheSheetWritesNothingAndLeavesTheList`.
- One write, only the three lines (bytes equal the expected lines, three removed and three added lines in the byte diff), no "Deshacer", list stays with the unfixable heading: `confirmingWritesOnlyTheThreeLines...` and `EntryUseCasesTest.fixAllWritesExactlyTheThreeCorrectedLinesAndPushesNoUndo` (undo.size 0).
- File changed meanwhile: nothing written, "Ver qué pasó" panel carries "Corregir todo": `aBatchLineChangedMeanwhile...` and `EntryUseCasesTest.fixAllAfterAnOutsideChange...`.
- Back order, scrim button "Cerrar", content pane width, fold survival, 150 problems scroll: `backClosesTheSheetBeforeTheList...`, `theScrimIsACerrarButton...`, `theSheetCoversTheContentPane...`, `aHundredAndFifty...`.
- No test reads `~/documents/notas/bullet-journal.md` or `fixtures/private/` (grep count 0).

## Decisions Made

- See key-decisions. None needs a new ADR: the empty-batch refusal and the visible title are implementation details inside ADR-210 and spec 01 section 7.1.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Stubs and constants in the RED commits so the tests compile and fail on assertions**
- **Found during:** Task 1 and Task 2 (RED)
- **Issue:** tdd.md treats a compile failure as INVALID_RED, and the tests name symbols that do not exist yet.
- **Fix:** Task 1 RED carries stubs of `fixAllPreview` and `fixAll`; Task 2 RED carries the three test-tag constants; the GREEN commits replace the stubs and use the constants.
- **Files modified:** EntryUseCases.kt, FormatFixes.kt
- **Committed in:** `bbdd37b`, `7060334`

**2. [Rule 1 - Plan wording] Acceptance grep `grep -c 'fun fixAll' EntryUseCases.kt` expects 1 but gives 2**
- **Found during:** Task 1
- **Issue:** `fun fixAllPreview` also contains the string `fun fixAll`; both functions exist exactly once, which is what the criterion means.
- **Fix:** none needed; verified `grep -c 'fun fixAll '` is 1 and `grep -c 'fun fixAllPreview'` is 1. `undo.push` count is 0.

---

**Total deviations:** 2 (1 blocking process, 1 plan-grep wording)
**Impact on plan:** None on behavior.

## Issues Encountered

- After a discarded batch ("Ver qué pasó" case) the format list stays open as the plan and ADR-210 say, and the full-height list covers the banner that carries "Ver qué pasó". The user reaches it by closing the list first (the test does it with back). This is the same behavior the heading fix already has on a discard; it was not changed. If the user finds it awkward, closing the list on Warn is a one-line change to propose, not made here.

## Known Stubs

None. The RED-commit stubs are gone in the GREEN commits.

## Threat Flags

None. No new network, auth or file-access surface; the write uses the existing verified path (T-05-34 to T-05-36 mitigated as planned: the confirmed batch is written, the busy flag allows one write and the confirmation closes on Done or Warn, and the discard panel names "Corregir todo").

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 05-10 can tick spec 03 section 7 "Corregir todo corrige de una vez..." and testing.md 4.3 with FixAllTest, FixAllActionTest, EntryUseCasesTest and FormatFixAllTest as the named proofs, and drop "(nombre propuesto)" from `FixAllConfirm` in spec 01 section 7 when it updates the specs.
- No blockers.

## Self-Check: PASSED

- Files exist: FormatFixAllTest.kt (created); EntryUseCases.kt, AppViewModel.kt, FormatFixes.kt, AppRoot.kt, EntryUseCasesTest.kt (modified).
- Commits `bbdd37b`, `d7cd88e`, `7060334`, `0a26d3d` are in the branch history.
- Full suite `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` is green: 1150 tests (1137 baseline + 4 + 9), 0 failures, 0 skipped.

---
*Phase: 05-inner-screen*
*Completed: 2026-12-08*
