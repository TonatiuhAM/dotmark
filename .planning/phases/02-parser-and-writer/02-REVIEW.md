---
phase: 02-parser-and-writer
reviewed: 2026-12-03T00:00:00Z
depth: standard
files_reviewed: 3
files_reviewed_list:
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt
findings:
  critical: 0
  warning: 0
  info: 4
  total: 4
  necessity: 0
status: issues_found
---

# Phase 2: Code Review Report (incremental re-review after gap-closure plans 02-10 / 02-11)

**Reviewed:** 2026-12-03
**Depth:** standard
**Files Reviewed:** 3 (changed since commit 3939543; the other 45 files of the first review are unchanged: `git diff 3939543 --stat -- core` lists only these three)
**Status:** issues_found (4 Info, all minor; both prior Warnings are resolved)

## Summary

This re-review covers the ADR-121 implementation ("Hacer subtarea de la anterior" leaves the line one level below the previous entry of its day, as its child) and the changes that address the prior WR-01 and WR-02. I read the three files in full and cross-checked them against `Hierarchy.kt`, `EntryScanner.kt`, `JournalModel.dominantIndentUnit`, `RejectReason`, 03 §3.9 and ADR-121. Nothing under `core/src/test/resources/fixtures/private/` was opened.

The Gradle suite was not run. `java` is not on PATH and `/usr/lib/jvm/java-25-openjdk` contains only `man`, so there is no usable JDK. The review is by reading only.

**Byte integrity of the fix (checked, no defect).** `rewriteEntry` builds `candidate = newIndent + old.text.substring(malformed.indent.length)`. `malformed.indent` is by construction the exact leading-whitespace prefix of `old.text` (`EntryScanner.scan` takes `lineText.substring(0, i)`), so every byte after the indentation is carried over unchanged. The replacement is `RawLine(candidate, old.eol)`, so the line's eol (LF, CRLF, lone CR or none on the last line) is preserved. The op is a single `ReplaceLine(index, old, ...)`, so no other line is touched. The BOM lives in `Document.bom`, not in line text. Entry-shaped lines before the first `# AAAA` are opaque (ADR-120), so `malformedEntryAt` never sees them. The final-newline state cannot change, since only the target's text changes. Tests pin this: `assertEntryFix` runs `LineDiff.assertLines` (only the target line differs) and `assertInverseRestores`, and the CRLF cases assert the eol. `EditApplier` still verifies the expected old line, and `makeChildEditAppliedTwiceIsRejectedWithMismatch` covers a stale second apply.

**Logic of ADR-121 (traced, no defect).** `previousEntryInDay` returns the nearest `Entry` above. It returns null on a `YearHeading` or `DayHeading`, and skips opaque lines, `MalformedDayHeading` and other `MalformedEntry`, as ADR-121 states. The level is `previous.level + 1`, written with the dominant unit repeated `level` times. The D-14 check requires the same entry class, level, rawText and state char. The new parent check runs `Hierarchy.parents` over the real classified kinds with the candidate substituted, and requires the parent to equal `previous`. The `after!!` in that block is safe because `sameEntry` has already returned for a null `after`. Because the nearest previous entry is the stack top when the candidate is reached, and its level is strictly lower, the parent is always `previous` for a valid input. That is the intent of the invariant, and the sweep now checks it on every MalformedEntry of every fixture.

## Status of prior findings

| ID | Prior finding | Status | Evidence |
|----|---------------|--------|----------|
| WR-01 | `makeChildOfPrevious` did not guarantee the line becomes a child of the previous entry | **Resolved** | `FixEdits.kt:77-84` uses `previous.level + 1` and passes `requiredParent`; `FixEdits.kt:126-132` re-reads the line through `Hierarchy.parents` and rejects when the parent differs. All three original counter-examples now give a child of the previous entry. The first two are pinned in `FixTest.childGoesOneLevelBelowThePreviousEntryAtLevelZeroOneAndTwo`; the third (an indented, parentless previous entry) is pinned in `childOfAnIndentedPreviousEntryThatHasNoParent`. `assertEntryFix` now asserts `parentOf` for every fix. The behaviour is recorded in ADR-121 and 03 §3.9, which supersedes ADR-117. |
| WR-02 | Sweep unconditionally tolerated `REPARSE_MISMATCH` for own-text edits | **Resolved** | `RealFixtureSweepTest.kt:120-122` now records a failure for any own-text rejection other than `EMPTY_TEXT`. The failure message carries only label, action, index, kind simple name and reason, so nothing content-derived is printed for the private fixture. The class doc was updated to say the same. |
| IN-01 | Tautological assertions in `ClassificationTest` / `RoundTripTest` | **Carried forward, unchanged** | Files outside this scope (not in the diff since 3939543). |
| IN-02 | `FixtureIntegrityTest` fixture directory depends on the working directory | **Carried forward, unchanged** | File outside this scope. |
| IN-03 | Deleting a last line without final newline changes the final-newline state; decision not in an ADR | **Carried forward, unchanged** | `EntryEdits.kt` outside this scope. |

Full text of the carried-forward items is kept below so none is lost.

## Info

### IN-01: Tautological assertions that do not test what their names claim (carried)

**File:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/ClassificationTest.kt:95-103` (`everySyntheticFixtureHasOneKindPerLine`), `core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt:79`
**Issue:** In `ClassificationTest`, `counts.values.sum()` of `groupingBy{...}.eachCount()` always equals `m.size`, so `assertEquals(name, m.size, counts.values.sum())` cannot fail. "Each line has exactly one kind" is guaranteed by the type system (`kindAt` returns a single `LineKind`); the only real check is the first `assertEquals` on sizes. In `RoundTripTest.mixedEolPreserved`, `assertEquals("a\r", RawLine("a\r", "\r\n").text)` only tests the data class constructor.
**Fix:** Drop the tautologies. If a "classification is exhaustive and order-correct" check is wanted, assert specific expected kinds per fixture line.

### IN-02: Fixture directory check depends on the process working directory (carried)

**File:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixtureIntegrityTest.kt:271`
**Issue:** `File("src/test/resources/fixtures")` is relative. It works because Gradle runs a module's tests with the module directory as cwd, but it throws `NullPointerException` (`listFiles()!!`) when run from the IDE with a different working directory or from the repo root.
**Fix:** Resolve the directory from the classpath, e.g. `File(Fixtures::class.java.getResource("/fixtures")!!.toURI())`, or set `tasks.test { workingDir = projectDir }` in `core/build.gradle.kts`.

### IN-03: Deleting a last line without a final newline changes the file's final-newline state; the decision is not recorded (carried)

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt:74-94` (asserted by `EntryEditTest.deleteLastLineWithoutFinalNewline`)
**Issue:** For a file `...\nb` (no final newline), deleting `b` gives `...\n`, so the file now ends with a newline where it did not before. 03 §3.10 says existing lines keep "la presencia o ausencia de salto de línea final". The behaviour is defensible (the alternative strips the previous line's eol, a byte change outside the action), the inverse restores bytes exactly, and the test pins it. But no ADR or spec text records the choice (CLAUDE.md rule 5).
**Fix:** Add a short ADR (or a clause in 03 §3.10) stating that deleting the final line without eol leaves the previous line's eol untouched.

### IN-04: The ADR-121 parent check is a mandated guard that can never fire, and the `REPARSE_MISMATCH` doc no longer describes it (new)

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt:126-132` (doc of the reason at `core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt:43-44`)
**Issue:** As traced above, `previousEntryInDay` returns the nearest `Entry`, with no heading between. `Hierarchy.parents` therefore has that entry on top of its stack, and its level is strictly below the candidate's. So `parents[index] == previous` for every input that reaches the check, and the `Rejected(REPARSE_MISMATCH)` branch at lines 129-131 is unreachable today. It is not a necessity defect: ADR-121 explicitly requires the re-read ("Comprobación"), and the guard protects against a future change to `Hierarchy` or `previousEntryInDay` drifting apart. Two small quality points follow. (a) No test can exercise the branch, so it is untested; the sweep invariant `checkMakeChildResult` covers the same property from the outside. (b) `RejectReason.REPARSE_MISMATCH` is documented as "the line produced by the writer does not re-parse to the intended entry (D-14)"; it now also means "its parent is not the intended entry".
**Fix:** Extend the KDoc of `REPARSE_MISMATCH` to mention the parent check, and add a one-line comment at line 126 that the branch is a defensive invariant (ADR-121) kept in step with `Hierarchy`, so a later reader does not delete it as dead code. No behaviour change.

---

_Reviewed: 2026-12-03_
_Reviewer: Claude (gsd-code-reviewer)_
_Depth: standard_
