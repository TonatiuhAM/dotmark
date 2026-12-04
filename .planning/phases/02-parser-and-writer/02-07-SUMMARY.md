---
phase: 02-parser-and-writer
plan: 07
subsystem: core
tags: [kotlin-jvm, junit4, entry-edits, text-normalizer, edit-03]

requires:
  - phase: 02-parser-and-writer
    provides: EditApplier, LineOp, EditOutcome, RejectReason, LineDiff (plan 02-02); EntryScanner, TagScanner, JournalModel.descendantsOf (plans 02-04, 02-05)
provides:
  - TextNormalizer.normalize and NormalizedText (Ok, Rejected), the normalization shared by edit and Phase 3 create
  - EntryEdits.editEntry, convertNoteToTask and deleteEntry returning EditOutcome
  - TextNormalizerTest and EntryEditTest
affects: [02-09, phase-03, phase-04]

actuals:
  tokens: 7000
  tasks: 3
  commits: 4
plan_head_before: 144880d86406eb20c09baf1af76c45a46f024299
plan_head_after: ea442e6486105d889647bbb1e5a85909d3a36445

tech-stack:
  added: []
  patterns:
    - "Every rewritten line is re-scanned with EntryScanner and must be the same entry class, level, state character, tags and text before Ready is returned"
    - "The no-op check (D-13) compares normalized text with the current trimmed text and tags case-insensitively in order, before any line is built"
    - "deleteEntry groups the entry plus descendantsOf into maximal runs of consecutive indices, one DeleteLines per run, emitted in descending start index"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TextNormalizerTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EntryEditTest.kt
  modified: []

key-decisions:
  - "TextNormalizer reads leading `$NAME: ` prefixes after trimStart but before trimming the end, so a text that is only `$A: ` is a tag with no text and gives EMPTY_TEXT, as the behavior list requires; trimming first would have left `$A:` as ordinary text"
  - "Unknown or emoji state characters are kept by writing entry.stateChar back verbatim and checking it again in the re-parse"

patterns-established:
  - "Edit tests use assertOnlyLineBecomes: one op, only that index differs (LineDiff), inverse restores bytes"

requirements-completed: [EDIT-03]

coverage:
  - id: D1
    description: "editEntry rewrites only the target line as indent + state + uppercase tags + text, keeping indentation, state character (including ?, / and emoji) and the line's own eol (LF and CRLF)"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "EntryEditTest#editTaskKeepsStateAndSeparator,crlfEolKept,tagsFromTheFieldAreWrittenUppercaseInOrder,indentationStringIsKeptVerbatim,stateCharIsKeptIncludingUnknownAndEmoji"
        status: pass
    human_judgment: false
  - id: D2
    description: "TextNormalizer: CR/LF/CRLF become one space, trim, leading tag prefixes uppercased, field tags first, duplicates dropped, EMPTY_TEXT and INVALID_TAG rejected, locale independent"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "TextNormalizerTest#everyLineBreakKindBecomesOneSpace,resultNeverContainsALineBreak,leadingTagPrefixesBecomeUppercaseTagsAndTextIsTrimmed,fieldTagsComeFirstAndDuplicatesAreDroppedKeepingTheFirst,onlyTheGrammarOfAdr085IsATagPrefix,emptyOrOnlyTagPrefixTextIsRejected,invalidFieldTagIsRejectedBeforeTheText,uppercasingIsLocaleIndependent"
        status: pass
    human_judgment: false
  - id: D3
    description: "An edit with the same normalized text and tags returns NoChange (trailing spaces, lowercase tag, `- [ ]texto`); a real change normalizes the whole line"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "EntryEditTest#unchangedTextAndTagsWriteNothing,realChangeNormalizesTheWholeLine"
        status: pass
    human_judgment: false
  - id: D4
    description: "Re-parse rejection: a note whose text would become a task is REPARSE_MISMATCH, a task with text `[x] algo` stays valid; empty text, invalid tags, non-entries and bad indices are rejected"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "EntryEditTest#noteWhoseNewTextWouldBecomeATaskIsRejectedButATaskKeepsIt,emptyTextAndInvalidTagsAreRejected,onlyTasksAndNotesCanBeEdited,lineBreaksInTheNewTextNeverReachTheFile"
        status: pass
    human_judgment: false
  - id: D5
    description: "convertNoteToTask inserts only `[ ] ` after indent + `- `, keeps eol, and rejects tasks, malformed entries and non-entries with NOT_A_NOTE"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "EntryEditTest#convertNoteInsertsOnlyTheCheckbox,convertNoteKeepsEolAndEmptyText,convertRejectsEverythingButANote"
        status: pass
    human_judgment: false
  - id: D6
    description: "deleteEntry on children.md line 3 removes exactly lines 3-7, 9 and 11, keeps the section marker and the malformed line, emits ops in descending order, and the combined inverse restores the bytes"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "EntryEditTest#deleteRemovesDescendantsAcrossOpaqueAndMalformedLines"
        status: pass
    human_judgment: false
  - id: D7
    description: "Adjacency, empty and ordering edges: next sibling, a following heading and lower-level entries are never deleted; the last line without final newline loses only its bytes and the inverse restores them; non-entries and bad indices are rejected; a stale delete is rejected by the applier"
    requirement: EDIT-03
    verification:
      - kind: unit
        ref: "EntryEditTest#deleteNeverTouchesSiblingsOrLowerLevelEntries,deleteLastLineWithoutFinalNewlineRemovesOnlyItsBytes,deleteRejectsNonEntriesAndBadIndices,staleDeleteIsRejectedByTheApplierAndLeavesTheDocument"
        status: pass
    human_judgment: false

duration: 12 min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 07: Entry Edits Summary

**`EntryEdits.editEntry`, `convertNoteToTask` and `deleteEntry` turn the spec 03 section 3.11 actions into line ops: edit rewrites only the target line in normalized form (indentation, state and eol kept, NoChange when nothing really changes, rejected when the line would re-parse as another entry), convert inserts only `[ ] `, and delete removes the entry plus its descendant entries as one DeleteLines per run while opaque and malformed lines stay.**

## Performance

- **Duration:** 12 min
- **Completed:** 2026-12-04
- **Tasks:** 3 (1 tracer, 2 TDD)
- **Files created:** 4 (2 main, 2 test)

## Accomplishments

- `TextNormalizer.normalize` shared by edit and, in Phase 3, create: line breaks to one space, trim, leading `$NAME: ` prefixes to uppercase tags (field tags first, duplicates dropped), `EMPTY_TEXT` and `INVALID_TAG`.
- Tracer: from `spec-example.md` and `crlf.md` bytes, `editEntry` is one `ReplaceLine` that changes only that line and keeps LF or CRLF; the inverse restores the bytes.
- Re-parse oracle (D-14) on every candidate line, for edit and for convert.
- `deleteEntry(children.md, 3)` gives ops at 11, 9 and 3..7 and the original lines 0, 1, 2, 8, 10 and 12-16 remain, with the combined inverse restoring the file.
- Whole `:core:test` is green with no failures, errors or skips; `TextNormalizerTest` 8 tests, `EntryEditTest` 19 tests.

## Task Commits

1. **Task 1 (tracer): edit one entry from bytes to bytes** - `06e4041` (feat)
2. **Task 2: normalization, no-op, re-parse and rejection tests** - `a7bbd68` (test)
3. **Task 3 RED: failing tests for convert and delete** - `20861c8` (test)
4. **Task 3 GREEN: convertNoteToTask and deleteEntry** - `ea442e6` (feat)

No REFACTOR commit was needed.

## TDD Gate Compliance

Task 3 has a genuine RED (`20861c8`: the tests did not compile, `convertNoteToTask` and `deleteEntry` unresolved) followed by GREEN (`ea442e6`). The tracer commit held back convert and delete on purpose so this holds.

Task 2 is `tdd="true"` but its tests passed on first run: `TextNormalizer` and `editEntry` were already complete in the tracer (the plan puts them in Task 1), and the Task 2 action says to fix only what fails. No case failed, so there is no GREEN `feat` after `a7bbd68` and no genuine RED was observed, the same situation as plans 02-02 and 02-06. No test was weakened; each Ready case asserts one op, only the target index changed (via `LineDiff`, independent of production code) and the byte-exact inverse.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Tag prefix read before trimming the end**
- **Found during:** Task 1 (normalizer design, before any test run)
- **Issue:** The plan orders the steps as replace line breaks, `trim()`, then consume `$NAME: ` prefixes. After `trim()`, the text `$A: ` becomes `$A:`, which no longer has the space the prefix needs, so it would stay as ordinary text instead of giving `EMPTY_TEXT` (required by the behavior list and the must_haves "text that is only tag prefixes").
- **Fix:** `trimStart`, consume prefixes (each followed by `trimStart`), then `trim` the remainder. For every other input the result is identical to the plan's order.
- **Files modified:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt`
- **Commit:** `06e4041`

**Total deviations:** 1 auto-fixed (Rule 1). **Impact:** none on the contract; only the one input shape above differs from a literal reading of the step order.

### Notes

- Compound `git` shell lines and a heredoc script were refused by the worktree command checker and re-run as separate plain commands or with the Edit tool. No effect on results.
- Extra tests beyond the plan list, all inside must_haves: `resultNeverContainsALineBreak`, `uppercasingIsLocaleIndependent`, `staleDeleteIsRejectedByTheApplierAndLeavesTheDocument`, `convertNoteKeepsEolAndEmptyText`.

## Issues Encountered

None.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-17 (line breaks to spaces, trim, D-14 re-parse on edit and convert, field tags validated to `[A-Za-z0-9_]+`), T-02-18 (targets only from `descendantsOf`, per-run `DeleteLines` with expected content, kept opaque and malformed lines asserted on `children.md`, combined inverse) and T-02-19 (`NoChange` writes nothing; tests on trailing spaces, lowercase tag, `- [ ]texto`) are mitigated as planned; T-02-SC accepted, no dependency added.

## Spec bookkeeping

No spec Estado, acceptance checkbox or `.spec/decisions.md` entry was changed here. The ADR extending ADR-055 for D-12, D-14, D-16 and the spec status updates are owned by plan 02-09. Note creation (Phase 3) must reuse `TextNormalizer`; applying D-14 to creation is deferred to Phase 3.

## Next Phase Readiness

Ready for 02-08 and 02-09: `EntryEdits` and `TextNormalizer` are available in `dev.tonatiuham.dotmark.core.writer`.

## Self-Check: PASSED

- Created files exist: all four listed under key-files.
- Commits `06e4041`, `a7bbd68`, `20861c8`, `ea442e6` are ancestors of HEAD; `git rev-list --count` from `plan_head_before` is 4.
- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` is green with no skipped tests.
