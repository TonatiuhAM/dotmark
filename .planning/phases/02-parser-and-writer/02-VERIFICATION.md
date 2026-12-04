---
phase: 02-parser-and-writer
verified: 2026-12-04T19:30:00Z
status: passed
score: 4/4 must-haves verified
covered_files:
  - .planning/phases/02-parser-and-writer/02-01-PLAN.md
  - .planning/phases/02-parser-and-writer/02-01-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-02-PLAN.md
  - .planning/phases/02-parser-and-writer/02-02-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-03-PLAN.md
  - .planning/phases/02-parser-and-writer/02-03-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-04-PLAN.md
  - .planning/phases/02-parser-and-writer/02-04-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-05-PLAN.md
  - .planning/phases/02-parser-and-writer/02-05-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-06-PLAN.md
  - .planning/phases/02-parser-and-writer/02-06-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-07-PLAN.md
  - .planning/phases/02-parser-and-writer/02-07-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-08-PLAN.md
  - .planning/phases/02-parser-and-writer/02-08-SUMMARY.md
  - .planning/phases/02-parser-and-writer/02-09-PLAN.md
  - .planning/phases/02-parser-and-writer/02-09-SUMMARY.md
  - core/build.gradle.kts
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/Edit.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditApplier.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/LineOp.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/IndentUnit.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/LineKind.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/TaskState.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/EntryScanner.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/Hierarchy.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EditInverseTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt
covered_digest: "v4:sha256:c4a61b6aab3f5670eb392502f9b81d4f074cb5667a2c0b7281b1c0ffa270e70a"
behavior_unverified: 0
overrides_applied: 0
---

# Phase 2: Parser and Writer Verification Report

**Phase Goal:** The user's real journal can be read into a line model and every single-line action can be computed as an edit that touches only its own lines, proven on a pure Kotlin/JVM `core` module, with no UI, before anything can write to the real file.
**Verified:** 2026-12-04T19:30:00Z
**Status:** passed
**Re-verification:** No, initial verification

## Goal Achievement

### Observable Truths (ROADMAP Success Criteria)

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | Real fixture and every synthetic fixture round-trip byte-identical; non-UTF-8 is refused read-only and never written | VERIFIED | `LosslessCodec` splits on LF only and keeps each `eol` exactly. `write` is a plain concatenation of BOM and `text + eol`, so the file is never regenerated from the model. `ParseResult.ReadOnly` holds no `Document`, and `write` only accepts a `Document`, so a non-UTF-8 file cannot be written. `RoundTripTest.realFixtureRoundTrip` and `syntheticFixturesRoundTrip` passed. The private fixture exists locally (28401 bytes), so the real-file test ran, not skipped. A fresh `--rerun-tasks` run gave 182 tests, 0 skipped, 0 failures, 0 errors. All 23 synthetic fixtures are present: CRLF, mixed-eol, no-final-newline, BOM, tabs, emojis-highlights, malformed-headings, non-utf8 and the rest. |
| 2 | Each line is classified into exactly one type; headings validated; states, indentation, hierarchy, tags and migration copy resolved | VERIFIED | `LineKind` is a sealed interface, and `JournalParser` assigns one kind per line in one pass. `HeadingParser` requires two digits, a known month, a known weekday and an existing date, and the weekday must match `LocalDate.dayOfWeek`. `TaskState.fromStateChar` maps ` `, `x`, `>`, `-`/`/` and everything else to UNKNOWN. `EntryScanner.levelOf` accepts only tabs or multiples of 4 spaces, and anything else is `MalformedEntry`. `Hierarchy.parents` runs a stack pass. `TagScanner` requires the `$NAME: ` form. `findMigrationCopy` takes the earliest later first-level task with identical `rawText`. Backed by `ClassificationTest`, `DayHeadingTest`, `TaskStateTest`, `HierarchyTest`, `EffectiveTagTest`, `TagTest`, `OriginalDateTest` and `MigrationCopyTest`, all passing. |
| 3 | Every writer action changes exactly the expected lines and its recorded inverse restores the previous content exactly | VERIFIED | `StateEdits`, `EntryEdits` and `FixEdits` return `EditOutcome.Ready(Edit(ops))` and never rewrite the model. `EditApplier.apply` checks each op's expected `RawLine`, applies all-or-nothing, and returns `edit.inverse()`. Every writer re-parses its output (D-14). `RealFixtureSweepTest` applies every action at every line of the real and synthetic fixtures. It asserts the changed indices equal the op indices, every other line is byte-identical with the same `LineKind`, and the inverse restores the original bytes. The sweep passed on both. `StateEditTest`, `ParentDragTest`, `EntryEditTest`, `FixTest` and `EditInverseTest` (including random inverse tests) passed. Behavior-dependent truths (inverse and parent-only revert) have passing behavioral tests, so none is left PRESENT_BEHAVIOR_UNVERIFIED. |
| 4 | `core` suite runs green on the JVM with no emulator; real-fixture tests skip when absent; `.gitignore` excludes `fixtures/private/` | VERIFIED | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help --rerun-tasks` finished with 182 tests across 17 classes, 0 failed. `core/build.gradle.kts` applies only `kotlin.jvm` and JUnit, so it is pure JVM. The root `.gitignore` has `**/fixtures/private/`, which `git check-ignore` confirms, and `git ls-files` shows 0 tracked files under it. Every real-fixture test uses `Assume.assumeTrue(bytes != null)` (RoundTrip, EditInverse, RealFixtureSweep, Classification, Hierarchy). |

**Score:** 4/4 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `core/build.gradle.kts` | Pure JVM module | VERIFIED | `kotlin.jvm` only, JVM 11 target, JUnit test dependency; no Android plugin |
| `settings.gradle.kts` | `:core` included | VERIFIED | `include(":core")` |
| `parse/LosslessCodec.kt` | Byte-exact read/write | VERIFIED | 68 lines; strict UTF-8, BOM flag, per-line eol |
| `model/Document.kt`, `RawLine` | Lossless line store | VERIFIED | Invariants on eol and CR/LF; `isWellFormed` |
| `parse/JournalParser.kt`, `HeadingParser.kt`, `EntryScanner.kt`, `TagScanner.kt`, `Hierarchy.kt` | Classification and hierarchy | VERIFIED | Substantive and wired through `JournalParser.parse` |
| `model/JournalModel.kt`, `MigrationCopy.kt`, `IndentUnit.kt` | Derived queries | VERIFIED | Effective tags, descendants, dominant indent unit, copy deduction |
| `edit/LineOp.kt`, `Edit.kt`, `EditApplier.kt`, `EditOutcome.kt` | Line ops, verified apply, inverse | VERIFIED | The four ops of EDIT-05 exist, each with `inverse()` |
| `writer/StateEdits.kt`, `EntryEdits.kt`, `FixEdits.kt`, `TextNormalizer.kt` | All single-line actions | VERIFIED | Wired through `EditApplier` in tests and the sweep |
| `core/src/test/resources/fixtures/*.md` (23) | Synthetic fixtures | VERIFIED | `FixtureIntegrityTest` keeps the list and the directory in sync |
| `.spec/decisions.md` ADR-108..118 | Decisions recorded | VERIFIED | Present, including ADR-115 for the 02-03 option A |

### Key Link Verification

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| Writers | `EditApplier` | `Edit(ops)` + `apply` | WIRED | Used by every writer test and the sweep |
| Writers | `EntryScanner` | Re-parse oracle (D-14) | WIRED | `StateEdits`, `EntryEdits` and `FixEdits` all call `EntryScanner.scan` on the written line |
| `JournalParser` | `HeadingParser` / `EntryScanner` | Single pass | WIRED | |
| `JournalModel` | `Hierarchy.parents` | Constructor argument | WIRED | |
| `LosslessCodec.read` | `JournalParser.parse` | `ParseResult.Ok.document` | WIRED | Used in `RoundTripTest`, `RealFixtureSweepTest` and the classification tests |

### Data-Flow Trace (Level 4)

Not applicable: this phase has no rendering or UI. The data flow is bytes to `Document` to `JournalModel` to `Edit` to `Document` to bytes. The sweep exercises that whole chain on the real file.

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|----------|---------|--------|--------|
| Whole `core` suite | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help --rerun-tasks --offline` | 182 tests, 0 skipped, 0 failures, 0 errors (XML results inspected) | PASS |
| Real fixture ran, not skipped | Skipped count across `RoundTripTest`, `RealFixtureSweepTest` etc. | skipped=0; private fixture present | PASS |
| `:app:testDebugUnitTest` | Not run | No Android SDK in this worktree; out of scope for phase 2 | SKIP (environmental) |

The full suite was run once and the result files were read. Private fixture contents were not read or printed.

### Probe Execution

No probe scripts were declared in any PLAN or SUMMARY, and no `scripts/*/tests/probe-*.sh` exists. Step 7c: not applicable.

### Requirements Coverage

| Requirement | Source Plan(s) | Description | Status | Evidence |
|-------------|----------------|-------------|--------|----------|
| TEST-01 | 02-01, 02-09 | Pure JVM `core` module, synthetic fixtures, private fixture git-ignored and skipped when absent | SATISFIED | Module and fixtures verified above. Every fixture type listed in the requirement is present, including lowercase tags (`tags.md`), `empty-task.md` and `non-utf8.md`. Fake clock: see the note below. |
| PARSE-01 | 02-04 | One of 7 kinds per line, in order | SATISFIED | Sealed `LineKind`; `JournalParser` |
| PARSE-02 | 02-03, 02-04 | Heading grammar, original date, malformed headings | SATISFIED | `HeadingParser`; `dates` list in `JournalParser`; ADR-115 and the option A user decision are implemented as stated |
| PARSE-03 | 02-04 | Task states, UNKNOWN, empty text, `- [ ]texto` | SATISFIED | `TaskState`, `EntryScanner.scanBody` |
| PARSE-04 | 02-04, 02-05 | Indentation validity and hierarchy | SATISFIED | `levelOf`, `Hierarchy.parents` |
| PARSE-05 | 02-04, 02-05 | Tags and union inheritance | SATISFIED | `TagScanner`, `JournalModel.effectiveTagsOf` |
| PARSE-06 | 02-05 | Copy of a migrated task deduced from the file | SATISFIED | `findMigrationCopy`; ADR-116 |
| PARSE-07 | 02-01 | eol, final newline, BOM, non-UTF-8 read-only | SATISFIED | `LosslessCodec`, `ParseResult.ReadOnly` |
| SC-01 | 02-01, 02-09 | Byte-identical round trip, real and synthetic | SATISFIED | `RoundTripTest` and the sweep passed on the real file |
| EDIT-01 | 02-06 | State edits change only the state character | SATISFIED | `StateEdits` uses `ReplaceStateChar`; `StateEditTest` |
| EDIT-02 | 02-06 | Parent drag of pending children; revert changes only the parent | SATISFIED | `StateEdits.change` with `drag`; `ParentDragTest`; ADR-111 |
| EDIT-03 | 02-07 | Edit, convert note to task, delete with descendants | SATISFIED | `EntryEdits`; `EntryEditTest`; ADR-109 |
| EDIT-04 | 02-08 | Fix a malformed entry or heading on one line | SATISFIED | `FixEdits`; `FixTest`; ADR-117 |
| EDIT-05 | 02-02 and writers | Four line ops, recorded inverse, validation before writing | SATISFIED | `LineOp` has `ReplaceStateChar`, `ReplaceLine`, `InsertLines` and `DeleteLines`, each with `inverse()`. `EditApplier` validates all-or-nothing. `EditInverseTest` and the sweep passed. |

All 14 IDs in the roadmap and the PLAN frontmatter are accounted for in REQUIREMENTS.md, all marked Complete under Phase 2. No ORPHANED requirements: the traceability table maps nothing else to Phase 2.

**TEST-01 fake clock.** The requirement text says "Today is injected through a fake clock". `core` has no `Clock` and no use of `now()` or `currentTimeMillis`. Phase 2 has no operation that depends on today (insertion and migrate are Phase 3), and the RESEARCH recorded this explicitly ("Needed from Phase 3; Phase 2 only needs it in test utilities"). Nothing is hard-wired to the system clock, so the requirement can be met when Phase 3 introduces `Clock`. This is a carry-over note for Phase 3, not a gap.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|------|------|---------|----------|--------|
| `core/src/main` and tests | - | `TBD`, `FIXME`, `XXX`, `TODO`, `HACK` | none | No matches; no debt-marker blocker |
| `parse/LosslessCodec.kt` | 16 | Raw invisible U+FEFF character literal (IN-01) | Info | Compiles and works; fragile if an editor strips it |
| `model/Document.kt` | 26-31 | `isWellFormed` accepts a trailing `RawLine("", "")` that vanishes on write (WR-01) | Warning | No phase-2 writer can produce it, because all replacement texts are non-empty. Phase 3 insertion must not create one. |
| `writer/EntryEdits.kt` | 83-104 | Deleting a last line with no final newline leaves the file ending in a newline (WR-02) | Warning | Only the deleted line's bytes are removed and the inverse restores them exactly. The neighbouring line's own separator becomes the file terminator. Edge case, no data loss. |
| `parse/JournalParser.kt` | 28-31 | `lastValidDay` is not reset on a year heading (IN-02) | Info | Literal reading of spec 03 section 3.3, covered by the user-approved literal readings. Phase 3/4 should confirm before relying on `dateOf` across years. |
| `writer/FixEdits.kt` | 65-72 | KDoc wording on `makeChildOfPrevious` (IN-03) | Info | Behaviour matches D-18 and ADR-117 |
| various | - | Duplicated `sameEntry` and tag grammar (IN-04), impossible-state guard (IN-05) | Info | Maintainability only |

None of the review findings blocks a must-have. The 02-REVIEW-DISPOSITION.md still lists all seven as `open`, so the user should triage them. WR-01 and WR-02 are worth fixing or recording as decisions before Phase 3 builds insertion on `EditApplier`.

### Human Verification Required

None open. The two human gates of this phase were completed: the 02-03 trailing-whitespace decision (option A, implemented in `HeadingParser` and ADR-115), and the 02-09 checkpoint where the user typed "aprobado" for ADR-108..118, the corrected spec 03 section 3.12.2 and literal readings (a) to (k). No PLAN carries a `<human-check>` block.

### Gaps Summary

No gaps. The phase goal is achieved. The user's real journal reads into a lossless line model (round trip byte-identical, tested against the real file). Every single-line action (toggle, cancel, un-cancel, parent drag, edit, convert, delete, fix) is computed as line operations. Each is shown by the exhaustive sweep to touch only its own lines and to be reversed byte-exactly by its inverse. All of this lives in a pure JVM `core` module with no UI, and nothing in `core` writes to disk.

Bookkeeping notes, none blocking:
1. `.spec/03-markdown-format.md` section 7 still has the criterion "La acción corregir reescribe solo la línea afectada, previa confirmación..." unticked. The line rewrite is implemented and tested (EDIT-04), and the confirmation step belongs to the UI, so the box can legitimately stay open until Phase 4. Say so in the spec so it is not mistaken for an omission.
2. The remaining unticked 03 criteria (insertion, migrate, dominant separator for new lines, children created from the app) belong to Phase 3 (INS-01..05). `:app:testDebugUnitTest` was not run because of the environment.

---

_Verified: 2026-12-04T19:30:00Z_
_Verifier: Claude (gsd-verifier)_
