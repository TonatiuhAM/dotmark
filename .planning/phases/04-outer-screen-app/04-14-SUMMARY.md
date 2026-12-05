---
phase: 04-outer-screen-app
plan: 14
subsystem: ui
tags: [compose, glass-sheets, composer, edit-sheet, tag-field, format-fixes, adr-160]

requires:
  - phase: 04-outer-screen-app
    provides: "EntryUseCases and TaskUseCases (04-05, 04-09), GlassSurface and springs (04-03, 04-04), rows and shell (04-10..04-13), availableTags (04-08)"
provides:
  - "GlassSheet: in-window bottom sheet with scrim sibling, imePadding and a spring from its origin"
  - "TagField with removable chips and an in-window suggestion list; EntryComposer with the Tarea/Nota switch"
  - "EditSheet with child, convert, fix and delete actions; MalformedFixChoice, HeadingFixConfirm, FormatProblemsList"
  - "AppViewModel sheet state and writes (editTarget, composer, busy, suggestions, fix choice, heading preview)"
  - "ADR-160: tags core rejects block the composer and the edit sheet with an inline error"
affects: [04-15 tag filter sheet, 04-16 ritual, 04-17 settings, 04-19 device run, 04-21 quick entry]

actuals:
  tokens: 28500
  tasks: 3
  commits: 6

tech-stack:
  added: []
  patterns:
    - "Sheets are in-window siblings (scrim plus surface) kept composed through their exit by Held(value) and keyed by a per-opening id"
    - "One busy flag claimed with compareAndSet guards every sheet write; Done and Warn close the sheets, a rollback keeps them open with the typed text"
    - "Tag validity is asked from core's TextNormalizer (entryInputProblem, isValidTagName), never repeated in the UI"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/GlassSheet.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/TagField.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/EntryComposer.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/EditSheet.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/FormatFixes.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/EntryInput.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/OwnTags.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ComposerTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/EditSheetTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SheetsFlowTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/EntryInputTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - .spec/03-markdown-format.md
    - .spec/06-task-actions.md
    - .spec/07-create-entries.md
    - .spec/08-notes.md

key-decisions:
  - "The edit sheet is prefilled with the entry's own tags, not the effective ones (a child would otherwise write its parent's tags into its own line on save)"
  - "A malformed entry's sheet offers only the fixes: core rejects edit and delete of it with NOT_AN_ENTRY"
  - "ADR-160 is implemented as a live inline error plus a disabled confirm, with a second guard in the view model; typed characters are never stripped"

patterns-established:
  - "GlassSheet swallows taps with pointerInput, not clickable, so the sheet content keeps its own accessibility nodes"
  - "Held(value) keeps the last non-null sheet state so the exit spring can play"

requirements-completed: [CRE-01, CRE-02, CRE-03, ACT-04, ACT-05, NOTE-02, STATE-01, ARCH-02]

coverage:
  - id: D1
    description: "'+' opens the EntryComposer in-window with focus in the text; the switch starts on Tarea; the confirm label follows it; creating writes exactly one line under today's heading (created if missing) and no other line changes"
    requirement: "CRE-01"
    verification:
      - kind: unit
        ref: "ComposerTest, SheetsFlowTest#plusThenTextAndATagWritesTheLineUnderTodaysHeadingAndClosesTheSheet, #theComposerCreatesTodaysHeadingWhenTheFileHasNoneForToday"
        status: pass
    human_judgment: false
  - id: D2
    description: "Text rules and idempotency: line breaks become spaces, blank text and busy disable confirm, two quick confirms write one entry, an external change keeps the typed text"
    requirement: "CRE-03"
    verification:
      - kind: unit
        ref: "ComposerTest, SheetsFlowTest#twoQuickTapsOnAgregarTareaWriteExactlyOneEntry, #anExternalChangeWhileTheComposerIsOpenKeepsTheTextAndTheInsertionKeepsTheOtherLines"
        status: pass
    human_judgment: false
  - id: D3
    description: "EditSheet: text and tags, child actions on first-level entries only, convert for notes, delete with no confirmation and Deshacer, save keeps indentation and checkbox"
    requirement: "ACT-04"
    verification:
      - kind: unit
        ref: "EditSheetTest, SheetsFlowTest (edit, child, convert, delete, note delete)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Format fixes: the format list scrolls, the heading fix writes only after Corregir encabezado, malformed entries offer Pasar a nivel superior and Hacer subtarea de la anterior"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "EditSheetTest#theFormatListScrollsOverAHundredAndTwentyProblemsEachWithCorregir, SheetsFlowTest#theFormatListFixesAHeadingOnlyAfterTheConfirmation, #corregirOnAMalformedEntryOffersBothFixesAndHoistingRewritesOnlyThatLine"
        status: pass
    human_judgment: false
  - id: D5
    description: "A discarded write on a note shows La nota cambió por fuera; se recargó la lista. and the save writes nothing"
    requirement: "NOTE-02"
    verification:
      - kind: unit
        ref: "SheetsFlowTest#aNoteChangedOutsideIsDiscardedWithItsOwnBannerAndTheSaveWritesNothing"
        status: pass
    human_judgment: false
  - id: D6
    description: "ADR-160: a tag outside A-Z, a-z, digits and _ (año), or a text that is only a tag prefix, blocks the composer and the edit sheet with an inline error and writes nothing"
    requirement: "CRE-03"
    verification:
      - kind: unit
        ref: "EntryInputTest, ComposerTest, EditSheetTest, SheetsFlowTest#aTagCoreRejectsKeepsTheSheetOpenShowsTheErrorAndWritesNothing"
        status: pass
    human_judgment: true
    rationale: "The wording of the error is a placeholder the user has not approved"
  - id: D7
    description: "Sheets look right: glass legible in light, dark and the no-blur fallback, the spring from the plus, the keyboard lifting the sheet"
    verification: []
    human_judgment: true
    rationale: "Visual and motion quality needs the device run (04-19); Robolectric has no real blur, IME or spring feel"

duration: 17min
completed: 2026-12-05
status: complete
plan_head_before: 639cea342d0644353ad48a3e7ac1c3361aff418a
plan_head_after: 8ea7385ee770726709afe9c6d23a8cdfdb34c303
---

# Phase 4 Plan 14: Glass Sheets for Creating, Editing and Fixing Summary

**In-window glass sheets (composer with tag field, edit sheet, malformed fix choice, heading confirmation, format list) wired through one busy-guarded write path, with ADR-160's inline block for tags core rejects.**

## Performance

- **Duration:** 17 min
- **Started:** 2026-12-05T20:27:52Z
- **Completed:** 2026-12-05T20:44:57Z
- **Tasks:** 3 plus the user-approved ADR-160 addition
- **Files modified:** 17 (11 created, 6 modified)

## Accomplishments

- Every write that is not a state gesture is reachable from the UI: create (CRE-01), child (CRE-02), edit (ACT-04), convert and note delete (NOTE-02), delete with Deshacer, and the three format fixes, all from `Dialog`-free overlays (the architecture guard still passes).
- One write path for all sheets: `sheetWrite` claims `busy` atomically, maps the result with the plan 04-13 exhaustive mapping, closes the sheets on Done or Warn and keeps them open with the typed text on a rollback.
- The heading fix is two-step: the preview comes from `fixHeadingPreview` and nothing is written until "Corregir encabezado"; "Dejar como está" and back write nothing (proved with byte comparisons).
- 828 tests pass (`:core:test :app:testDebugUnitTest`), 0 failures; this plan added 19 + 16 + 19 + 9 tests (ComposerTest, EditSheetTest, SheetsFlowTest, EntryInputTest).

## Task Commits

1. **Task 1: GlassSheet, TagField and EntryComposer** - `6c25b60` (feat)
2. **Task 2: EditSheet, malformed fix choice, heading confirmation and the format list** - `b8b6583` (feat)
3. **Task 3: wire the sheets to the use cases and prove the flows** - `8183603` (feat)
4. **ADR-160 addition (own commit, with tests)** - `8ab8a67` (feat)
5. **Extra flow tests: today's heading creation, note delete, malformed fixes** - `a4f88dd` (test)
6. **Spec acceptance ticks and the open question of spec 07** - `8ea7385` (docs)

**Plan metadata:** added by the docs commit that carries this summary.

_Note: the three `tdd="true"` tasks were committed with their tests in one commit each (tests written before the implementation and run to green), not as separate RED and GREEN commits._

## Files Created/Modified

See `key-files` above. Outside the plan's `files_modified`: `domain/EntryInput.kt` and `EntryInputTest.kt` (ADR-160), `domain/tags/OwnTags.kt` (own tags for the edit sheet) and four spec files (acceptance ticks, one open question).

## Decisions Made

- CRE-01 is left Pending in REQUIREMENTS.md on purpose: plan 04-21 (quick entry) also declares it and is not done yet; the other seven IDs were marked complete.
- No new ADR is written: every choice below that the specs do not settle is an open question, not a decision (CLAUDE.md rules 3, 4 and 6).
- ADR-160 was implemented as a live inline error plus a disabled confirm button (explained, as the ADR requires), with the same check in the view model as a second guard. The check asks core's `TextNormalizer`, so the allowed characters are never written twice.

## Deviations from Plan

### User-approved addition

**ADR-160 (spec 07 sections 3 and 6)** - commit `8ab8a67`
- The plan's truth "[CRE-01/encoding] the tag input accepts only letters, digits and _" and the Task 1 behavior "typing `ca$a-1` keeps `caa1`" strip characters in silence. ADR-160 rejects silent stripping (listed under "Descartadas"), so they are superseded: `año` stays in the field, an inline error names the allowed characters, the confirm is disabled, nothing is written and the sheet stays open. A text that is only a tag prefix (`$A: `) gets the same error.
- The wording is not in the specs or the UI-SPEC copy table, so `TAG_ERROR_TEXT` is a placeholder constant (see Open questions). It is a Kotlin constant, not an XML string resource, because every other copy of the app is a constant tested by its text.
- Also applied to the edit sheet (orchestrator instruction) and as a guard in `onCompose` and `onSaveEdit`.

### Auto-fixed Issues

**1. [Rule 1 - Bug] Edit sheet would have written inherited tags into the line**
- **Found during:** Task 3 (reading `EntryRow.tags` = `effectiveTagsOf`, ADR-085 union with the parent)
- **Issue:** the plan prefills the tag field with `row.tags`. For a child under a tagged parent, saving only a text change would have written the parent's tags into the child's own line.
- **Fix:** `ownTagsOf(model, index)` (core's own view of the line) feeds `EditSheet.initialTags`; `EditTarget.ownTags` carries it. Proved by `theSheetOpensWithTheTagsItWasGiven`.
- **Files modified:** `domain/tags/OwnTags.kt`, `AppViewModel.kt`, `EditSheet.kt`
- **Commit:** `8183603`

**2. [Rule 1 - Bug] A malformed entry's sheet could only fail**
- **Found during:** Task 2 (core `editEntry` and `deleteEntry` return `NOT_AN_ENTRY` for a `MalformedEntry`)
- **Issue:** offering "Guardar cambios" and "Borrar" on a malformed entry would always roll back with the failure notice.
- **Fix:** its sheet shows the line as plain text, "Corregir" and the two choices (open at once), and neither text editing, "Guardar cambios" nor "Borrar".
- **Commit:** `b8b6583`

**3. [Rule 2 - Accessibility] The sheet's tap-swallowing `clickable` merged the whole sheet into one node**
- **Found during:** Task 2 (a `testTag` inside the sheet was not found in the merged tree)
- **Fix:** `pointerInput { detectTapGestures {} }` swallows taps without merging semantics, so every control keeps its own accessibility node.
- **Commit:** `b8b6583`

**4. [Rule 3 - Blocking] The undo and failure notice sat under the keyboard**
- **Found during:** Task 3 (a failed save keeps the sheet open; the notice at the bottom start would be behind the IME)
- **Fix:** the notice is drawn after the sheets and gets `imePadding()`.
- **Commit:** `8183603`

**Total deviations:** 1 user-approved addition, 4 auto-fixed (2 bug, 1 accessibility, 1 blocking). **Impact:** none on scope; all are needed for the plan's own truths (ACT-04 precision, file integrity, STATE-01).

## Open questions for the user

None of these is decided by the specs, ADRs or the plan; each shows the most conservative behavior.

1. **Wording of the ADR-160 tag error.** Placeholder: «Los tags solo admiten letras A-Z sin acentos, dígitos y _.» (`TAG_ERROR_TEXT`, also recorded in spec 07 section 8). Confirm or replace. The same text is shown for a text that is only a tag prefix, which ADR-160 groups with invalid tags; say if that case needs its own sentence.
2. **Edit sheet tags: own or effective.** The sheet shows and saves the entry's own tags (deviation 1). Confirm that a child's inherited tags are not written into its line.
3. **Malformed entries in the sheet.** Only the fixes are offered (deviation 2). Should a malformed entry be editable or deletable before it is fixed? Core would have to allow it.
4. **Format list after the last fix.** The list stays open and empty (the banner disappears); nothing says whether it should close by itself.
5. **A tag typed but not committed.** Confirm and Guardar cambios include the text still in the tag field as one more tag (uppercase), so a user who types a tag and taps the button does not lose it. Spec 07 only says "Confirma".
6. **Child composer copy.** It reuses "Agregar tarea" / "Agregar nota" by the chosen kind and has no title; the specs name no copy for it.
7. **Dismissing with unsaved text.** Tapping the scrim or Back closes a sheet and drops what was typed, with no confirmation (a confirmation would be new behavior).
8. **Enter handling.** A hardware Enter confirms in the text field (spec 07 section 4) and commits the typed tag in the tag field; the soft keyboard's Done only hides the keyboard. Suggestions show every tag not yet chosen when the input is empty.
9. **Sheet motion and geometry the specs do not give:** the edit sheet, fixes and format list grow from the bottom center (the composer from the "+" corner), starting scale 0.8 (the ScreensMenu value), scrim 0.32, no width cap when unfolded (D-05; the "Ver qué pasó" panel caps at 560 dp), and "Quitar" as the click label of a chosen chip.
10. **Where Deshacer sits while a sheet is open.** The notice is drawn above the sheets at the bottom start; say if it should wait until the sheet closes.

## Issues Encountered

None blocking. Compose's merged semantics hid the error text and the lazy list tag in tests; the tests read the unmerged tree for the error and the sheet no longer merges its content.

## Authentication Gates

None.

## Known Stubs

None. `Notice`/`discard` flows are real; no placeholder data reaches the UI.

## Threat Flags

None: no new endpoint, auth path, file access or schema change. T-04-24 (tag input) is mitigated by core-backed blocking instead of stripping (ADR-160); T-04-25 by the confirmation step; T-04-26 by the atomic `busy` claim.

## Self-Check: PASSED

- All 11 created files and the 6 modified files exist on disk.
- Commits `6c25b60`, `b8b6583`, `8183603`, `8ab8a67`, `a4f88dd`, `8ea7385` are ancestors of HEAD; `git rev-list --count 639cea3..HEAD` was 6.
- Acceptance greps: `imePadding` x3 in GlassSheet, `Agregar nota` x2 in EntryComposer, `Guardar cambios` in EditSheet, `Dejar como está` x3 in FormatFixes, `entryUseCases.` x10 in AppViewModel, `La nota cambió por fuera` in AppRoot.
- `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` exits 0 (828 tests, 0 failures).
