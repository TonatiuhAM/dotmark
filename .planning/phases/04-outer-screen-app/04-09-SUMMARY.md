---
phase: 04-outer-screen-app
plan: 09
subsystem: domain
tags: [use-cases, entry-creation, format-fixes, file-switch, kotlin, file-integrity]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-05 UndoStack with clear generation, UseCaseResult, UseCaseFixture; 04-01 Clock and AppContainer
provides:
  - EntryUseCases createEntry, createChild, editEntry, convertNoteToTask, fixHeadingPreview, fixHeading, hoistMalformed, childOfPrevious, canMakeChildOfPrevious, switchFile
  - HeadingFixPreview (Ready(current, preview), CannotFix(reason))
  - AppContainer.entryUseCases
affects: [04-14, 04-17]

actuals:
  tokens: 8800
  tasks: 2
  commits: 4
plan_head_before: 9a46bc74016759a13bb64759fcddd0d29f2d080c
plan_head_after: a98f6d5b1579eba337d3ae79f2a8134f4402c1fa

tech-stack:
  added: []
  patterns:
    - "EntryUseCases passes raw text and field tags to core Actions; the only app-side text check is String.isBlank, so core TextNormalizer stays the single owner of every text rule"
    - "One private run(action) maps WriteOutcome exhaustively with no else and never pushes undo (D-07, ADR-138)"
    - "switchFile clears the undo stack before repository.setActiveFile and treats only a Loaded repository path as already active"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/CreateEntryTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/EntryUseCasesTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt

key-decisions:
  - "Core rejections (Rejected outcome) are reported as RolledBack(\"Rejected\"), the variant name, as plan 04-01 fixed for TaskUseCases; only the two app-side pre-checks use their own codes (EMPTY_TEXT, NOT_FIRST_LEVEL)"
  - "fixHeadingPreview reports an unfixable heading as CannotFix(core RejectReason name), for example HEADING_NOT_FIXABLE"

requirements-completed: []

coverage:
  - id: D1
    description: "createEntry writes a task or note under today's heading with uppercase tags, creates the heading and the year when missing, turns pasted line breaks into spaces and a leading $name: into an uppercase tag, and leaves [x] algo as text, all through core"
    requirement: "CRE-01"
    verification:
      - kind: unit
        ref: "CreateEntryTest#aTaskWithATagIsAppendedUnderTodaysHeading, #aNoteIsWrittenWithoutACheckbox, #aMissingDayHeadingIsCreatedInOrderUnderTheExistingYear, #aMissingYearIsCreatedAboveTheOlderOne, #pastedLineBreaksBecomeSpacesAndASingleLine, #aLeadingNamePrefixBecomesAnUppercaseTag, #textThatLooksLikeStateSyntaxStaysAsText, #accentsEnyeAndEmojiRoundTripInUtf8"
        status: pass
    human_judgment: false
  - id: D2
    description: "Blank text returns RolledBack(EMPTY_TEXT) before the repository is touched (bytes and fingerprint unchanged); the date is read when the call is made so a confirm after midnight goes under the new day"
    requirement: "CRE-03"
    verification:
      - kind: unit
        ref: "CreateEntryTest#blankTextIsRolledBackBeforeTheRepositoryIsTouched, #textThatIsOnlyATagPrefixIsRejectedByCoreAndWritesNothing, #theDateIsReadWhenTheCallIsMadeNotWhenTheComposerOpened, #createdEntriesDoNotPushUndo"
        status: pass
    human_judgment: false
  - id: D3
    description: "createChild inserts after the parent's last descendant one dominant unit deeper, refuses a non-first-level parent before any write, and returns Warn without writing when the parent changed outside the app"
    requirement: "CRE-02"
    verification:
      - kind: unit
        ref: "CreateEntryTest#aChildGoesAfterTheLastExistingChildOneUnitDeeper, #aChildOfAParentWithoutChildrenGoesRightBelowIt, #theChildIndentUsesTheFilesDominantUnitNotAHardCodedWidth, #aParentThatIsNotFirstLevelIsRefusedBeforeAnyWrite, #aChildWithBlankTextIsRolledBackAsEmptyText, #aChildTextIsNormalizedByCoreToo, #aParentChangedOutsideTheAppDiscardsTheChildAndWritesNothing"
        status: pass
    human_judgment: false
  - id: D4
    description: "editEntry rewrites only its own line with the new text and uppercase tags, writes nothing for unchanged input, rejects blank text first, round-trips UTF-8, and returns Warn on an external change"
    requirement: "ACT-04"
    verification:
      - kind: unit
        ref: "EntryUseCasesTest#editRewritesOnlyTheEntryLineWithNewTextAndTags, #savingUnchangedTextAndTagsWritesNothing, #blankEditTextIsRolledBackBeforeTheRepositoryIsTouched, #editedTagsAreUppercaseAndUnicodeTextRoundTripsInUtf8, #editingAChildKeepsItsIndentAndStateAndTouchesNothingElse, #anEditWhoseLineChangedOutsideTheAppWarnsAndWritesNothing"
        status: pass
    human_judgment: false
  - id: D5
    description: "convertNoteToTask inserts only the checkbox after the bullet, keeps the note in its day and text bytes, and returns Warn when the note line changed outside the app; a note edit on a changed line also warns"
    requirement: "NOTE-02"
    verification:
      - kind: unit
        ref: "EntryUseCasesTest#convertInsertsTheCheckboxAfterTheBulletAndNothingElse, #convertKeepsTheNotesDayAndItsExactTextBytes, #convertOfANoteRewrittenOutsideTheAppWarnsAndWritesNothing, #aNoteEditWhoseLineChangedOutsideTheAppWarnsAndWritesNothing"
        status: pass
    human_judgment: false
  - id: D6
    description: "Heading preview returns the current and corrected heading without writing; fixHeading writes exactly that preview; hoistMalformed and childOfPrevious write the core fixes; none pushes undo; canMakeChildOfPrevious is false right after a day heading and true after a task, without writing"
    requirement: "ACT-04"
    verification:
      - kind: unit
        ref: "EntryUseCasesTest#headingPreviewShowsTheCurrentAndTheCorrectedHeadingWithoutWriting, #anUnfixableHeadingHasNoPreviewAndNoFix, #fixHeadingWritesTheExactPreviewAndPushesNoUndo, #hoistMalformedRemovesTheInvalidIndentAndPushesNoUndo, #childOfPreviousUsesTheDominantUnitAndPushesNoUndo, #childOfPreviousIsRefusedWhenNoEntryPrecedesInTheDay, #canMakeChildOfPreviousFollowsThePrecedingEntryInTheDay, #aFixOnALineThatChangedOutsideTheAppWarnsAndWritesNothing"
        status: pass
    human_judgment: false
  - id: D7
    description: "switchFile empties the undo stack before the repository and the watcher move to the new file, does nothing for the already loaded path, and a write that finishes after the clear does not push its entry"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "EntryUseCasesTest#switchingToAnotherFileEmptiesTheStackAndMovesTheRepositoryAndTheWatcher, #switchingToTheActiveFileDoesNothing, #theStackIsAlreadyEmptyWhenTheRepositoryMovesToTheNewFile, #aWriteThatCompletesAfterTheStackWasClearedDoesNotPushItsEntry"
        status: pass
    human_judgment: false

duration: 25 min
completed: 2026-12-05
---

# Phase 4 Plan 09: Entry creation, edit, format-fix and file-switch use cases Summary

**EntryUseCases, a thin layer over core Actions and FileRepository.write that creates, edits, converts and format-fixes entries and switches the active file, with raw text always normalized by core and no app-side text rewriting, proven on real temp files down to exact bytes.**

## Performance

- **Duration:** 25 min
- **Completed:** 2026-12-05
- **Tasks:** 2 (both TDD: a failing test commit, then the implementation commit)
- **Files:** 3 created, 1 modified

## Accomplishments

- `createEntry` and `createChild` write the spec 07 lines through core. The only check in the app is `String.isBlank` (EMPTY_TEXT) and the first-level check for children (NOT_FIRST_LEVEL); both return before any repository call.
- `editEntry` and `convertNoteToTask` rewrite only their own line; unchanged input is a no-op; an external change returns Warn and the file is untouched.
- `fixHeadingPreview` is pure and shows the current line and the exact corrected line; `fixHeading`, `hoistMalformed` and `childOfPrevious` write the core fixes; `canMakeChildOfPrevious` is the pure test that hides "Hacer subtarea de la anterior" (ADR-117). None of them pushes undo.
- `switchFile` clears the undo stack before `setActiveFile` and is a no-op for the loaded path. A test proves the stack is already empty when the watcher restarts, and another proves a write that finishes after the clear does not push its entry (generation guard from 04-05).
- `AppContainer.entryUseCases` is wired with the same repository, undo stack and clock as `taskUseCases`.

## Task Commits

1. Task 1 RED: `1e64e3e` test(04-09): add failing CreateEntryTest
2. Task 1 GREEN: `7e54ad3` feat(04-09): add createEntry and createChild use cases
3. Task 2 RED: `740a310` test(04-09): add failing EntryUseCasesTest
4. Task 2 GREEN: `a98f6d5` feat(04-09): add edit, convert, format-fix and file-switch use cases

## Verification

- `:app:testDebugUnitTest --tests '*CreateEntryTest*' --tests '*EntryUseCasesTest*' --tests '*UndoChainTest*'`: CreateEntryTest 19, EntryUseCasesTest 22, UndoChainTest 9, all passing.
- `:core:test :app:testDebugUnitTest` (the plan-level verification): exit 0.
- Acceptance greps: `suspend fun createChild`, `suspend fun switchFile`, `fun fixHeadingPreview` and `entryUseCases` each found once.

## Deviations from Plan

None - plan executed exactly as written. The plan lists no change to `UseCaseFixture`, so the tests build `EntryUseCases` themselves over the fixture's repository and undo stack, and the file-switch tests wire their own repository with a watcher.

## Open questions for the user

The plan and specs do not decide these; each was implemented in the most conservative way and no ADR was written for them.

1. **"Already the active file" in `switchFile` when the repository is not Loaded.** The plan says "equals the active path of the current repository state". Implemented: only a `Loaded` state counts, so re-choosing the path of a `NotFound`, `ReadOnly` or `ReadFailed` file clears the (necessarily stale) stack and re-reads it, which lets the user recover by re-selecting. The alternative is to treat any state that carries the same path as "already active" and do nothing.
2. **Path comparison.** `switchFile` compares the two path strings exactly. Two spellings of the same file (trailing slash, symlink, different casing) count as different files and trigger a switch. Whether paths should be canonicalized first is not specified (spec 15 / spec 04).
3. **Tag-field input core cannot accept.** Core accepts field tags of `[A-Za-z0-9_]+` only. A tag typed with an accent or `ñ` (for example `año`) comes back as `RolledBack("Rejected")` and writes nothing, indistinguishable from other core rejections. Likewise text that is only a tag prefix (`$A: `) is not blank by `isBlank` but is rejected by core as empty. Spec 07 says the tags field accepts "escritura libre". How the composer should validate or report this (disable confirm, message, strip characters) is for plan 04-14 and needs a decision.
4. **`createChild` with an index outside the model or a non-entry line** returns `RolledBack("NOT_FIRST_LEVEL")` (refused before any write) rather than throwing as the core `Actions` factories do for an out-of-range index. The other use cases (`editEntry`, `convertNoteToTask`, the fixes) keep the core precondition: callers pass indices from the rendered model.

## Known Stubs

None.

## Threat Flags

None. T-04-16 (free text into the journal) is mitigated: raw text only reaches core TextNormalizer and CreateEntryTest asserts exact bytes. T-04-17 (file switch) is mitigated: the stack is cleared before the switch, pushes are generation-guarded, and EntryUseCasesTest covers both.

## Requirements

`requirements-completed` is empty on purpose. ARCH-02, CRE-01..03, ACT-04, NOTE-02 and SET-02 also depend on the composer, edit sheet, format list and settings UI (plans 04-14 and 04-17) and ARCH-02 on the remaining use cases and ViewModels, so none is delivered by this plan alone. REQUIREMENTS.md was not changed.

## Next Phase Readiness

Ready for the plans that call these use cases: 04-14 (composer, edit sheet, format list) and 04-17 (settings file switch). Open question 3 should be answered before 04-14.

## Self-Check: PASSED

- FOUND: app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt
- FOUND: app/src/test/java/dev/tonatiuham/dotmark/domain/CreateEntryTest.kt
- FOUND: app/src/test/java/dev/tonatiuham/dotmark/domain/EntryUseCasesTest.kt
- FOUND commits: 1e64e3e, 7e54ad3, 740a310, a98f6d5
