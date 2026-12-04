---
phase: 02-parser-and-writer
plan: 07
subsystem: core
tags: [kotlin-jvm, junit4, writer, entry-edits, text-normalization, edit-03]

requires:
  - phase: 02-parser-and-writer
    provides: Edit, LineOp, EditApplier, EditOutcome, RejectReason (02-02); JournalModel hierarchy, descendantsOf, EntryScanner (02-04, 02-05)
provides:
  - TextNormalizer.normalize and NormalizedText (shared by edit now and by create in Phase 3)
  - EntryEdits.editEntry, convertNoteToTask, deleteEntry (all return EditOutcome)
  - TextNormalizerTest and EntryEditTest
affects: [02-08 format fixes, 02-09 sweep and ADRs, phase 3 create and repository, phase 4 use cases]

plan_head_before: 4b2da4555731d90d883e2bee5aedfa45806b76e4
plan_head_after: ddfac693e89c6854835dbfd3d093b086abda9134

actuals:
  tokens: 5300
  tasks: 3
  commits: 5

tech-stack:
  added: []
  patterns:
    - "Every rewritten line is re-parsed with EntryScanner and must give the same entry kind, level, state, tags and text, else REPARSE_MISMATCH (D-14)"
    - "Delete emits one DeleteLines per run of consecutive target lines, in descending start order; the Edit inverse re-inserts ascending"
    - "Real no-op detection before any write (D-13, D-16): NoChange when normalized text and tags equal the current ones"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TextNormalizerTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EntryEditTest.kt
  modified: []

key-decisions:
  - "A trailing `$NAME:` in the trimmed text counts as a tag prefix in TextNormalizer, so text made only of tag prefixes (`$A: `, `$A: $B:`) is EMPTY_TEXT; the plan's literal algorithm (trim, then require a space after the colon) would have left `$A:` as text"
  - "convertNoteToTask re-parses to a PENDING Task with the same level and rawText; deleteEntry targets only index plus descendantsOf, so opaque and malformed lines between runs are never touched"

patterns-established:
  - "Edit tests assert with LineDiff that only the target index changed and that the inverse restores the bytes"

requirements-completed: [EDIT-03]

duration: 12min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 07: Edit, convert note to task and delete with descendants Summary

**Entry actions of 03 3.11 as verified edits: a shared text normalization, an edit that rewrites only the target line (no-op detected, every candidate re-parsed), note-to-task by inserting only `[ ] `, and delete of an entry with its descendants that leaves opaque and malformed lines alone.**

## Performance

- **Duration:** ~12 min
- **Tasks:** 3 of 3 (Task 1 tracer; Tasks 2 and 3 test-first with a RED and a GREEN commit each)
- **Files:** 4 created

## Accomplishments

- `TextNormalizer.normalize`: field tags validated (`[A-Za-z0-9_]+`, else INVALID_TAG) and uppercased; each CRLF, CR or LF becomes one space; trimmed; leading `$NAME: ` prefixes become uppercase tags; empty text is EMPTY_TEXT; field tags first, duplicates dropped keeping the first.
- `EntryEdits.editEntry` writes `indent + "- [c] " + tags + text` (task) or `indent + "- " + tags + text` (note), keeping indentation, the state character (including `?` and emoji) and the line's own eol (CRLF fixture tested). `NoChange` for `- [ ]texto`, lowercase tags and trailing spaces; a note edited to `[x] algo` is REPARSE_MISMATCH; a task edited to `[x] algo` becomes `- [x] [x] algo`.
- `convertNoteToTask` inserts exactly `[ ] `; children of the note keep their lines. Task, malformed, opaque targets are NOT_A_NOTE.
- `deleteEntry` on children.md line 3 emits `DeleteLines` at 11, 9, 3 (descending); `==SECCION==` and the malformed line stay and the inverse restores the bytes. Next sibling untouched; last line of a file without final newline deleted and restored.
- Full `:core:test`: 15 suites green, `failures="0" errors="0" skipped="0"` (EntryEditTest 24 tests, TextNormalizerTest 7).

## Task Commits

1. **Task 1 (tracer): edit one entry from bytes to bytes with shared normalization** - `a6e8004` (feat)
2. **Task 2 RED: normalization, no-op, re-parse and edit rejections** - `6ee1b43` (test)
3. **Task 2 GREEN: text made only of tag prefixes is empty** - `33f62cf` (feat)
4. **Task 3 RED: convert and delete tests** - `7a31074` (test)
5. **Task 3 GREEN: convertNoteToTask and deleteEntry** - `ddfac69` (feat)

Tracer gate: `<verify>` re-run end to end passed (2 tests, `failures="0"`), no `blocking-human` gate, expansion continued.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] `$A: ` was not recognised as only tag prefixes after trimming**
- **Found during:** Task 2 (RED run: `emptyOrOnlyTagPrefixesIsRejected`, `emptyTextIsRejected`)
- **Issue:** The plan's algorithm trims first and then requires a space after the colon, so `$A: ` became `$A:` (a non-empty text) while the plan's behavior and edge-case list require `$A: ` to be EMPTY_TEXT.
- **Fix:** A `$NAME:` that ends the trimmed text is also taken as a tag prefix, so only-prefix input ends up empty.
- **Files modified:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt`
- **Commit:** `33f62cf`

**Total deviations:** 1 auto-fixed. **Impact:** none on scope; consequence: a text that is exactly `$NAME:` (no following text) is rejected as empty instead of kept as literal text.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-17 (CR/LF to spaces, trim, D-14 re-parse, ADR-085 field tag check), T-02-18 (targets only from `descendantsOf`; per-run `DeleteLines` with expected content; children.md diff and inverse tests) and T-02-19 (NoChange tests on trailing spaces, lowercase tags, `- [ ]texto`) are implemented as planned. No dependency added.

## Issues Encountered

None.

## Notes for later plans

- Per CLAUDE.md rule 5, spec statuses, acceptance checkboxes and `.spec/decisions.md` entries are left to plan 02-09; `.spec/` was not edited here.
- The `$NAME:`-at-end rule above is a small behavior choice for plan 02-09 to record as an ADR candidate.
- Applying D-14 to note creation is deferred to Phase 3 as planned; `TextNormalizer` is ready to reuse.

## Self-Check: PASSED

- `TextNormalizer.kt`, `EntryEdits.kt`, `TextNormalizerTest.kt` and `EntryEditTest.kt` exist on disk.
- Commits `a6e8004`, `6ee1b43`, `33f62cf`, `7a31074`, `ddfac69` are ancestors of HEAD; `git rev-list --count 4b2da45..HEAD` = 5.
- Acceptance greps: 3 `fun editEntry|convertNoteToTask|deleteEntry`, `EntryScanner.scan` present, 7 `@Test` in TextNormalizerTest, 24 in EntryEditTest, `REPARSE_MISMATCH` in EntryEditTest.
