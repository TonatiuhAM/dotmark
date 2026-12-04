---
phase: 02-parser-and-writer
reviewed: 2026-12-03T00:00:00Z
depth: standard
files_reviewed: 48
files_reviewed_list:
  - .gitattributes
  - build.gradle.kts
  - core/.gitignore
  - core/build.gradle.kts
  - settings.gradle.kts
  - gradle/libs.versions.toml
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
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ClassificationTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/DayHeadingTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EditInverseTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EffectiveTagTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EntryEditTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixtureIntegrityTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/HierarchyTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/OriginalDateTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ParentDragTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/StateEditTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TagTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TaskStateTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TextNormalizerTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Docs.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fixtures.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fuzz.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/LineDiff.kt
findings:
  critical: 0
  warning: 2
  info: 3
  total: 5
status: issues_found
---

# Phase 2: Code Review Report

**Reviewed:** 2026-12-03
**Depth:** standard
**Files Reviewed:** 48
**Status:** issues_found

## Summary

Reviewed the Phase 2 core (lossless codec, classifier, hierarchy, edit applier, state/entry/fix writers, text normalizer) against `.spec/03-markdown-format.md` and ADR-108..ADR-120, plus the test suite and its support code. The main code is carefully built: line bytes are never regenerated, every writer re-parses the line it produces, `EditApplier` is all-or-nothing and verifies expected content, inverses are exact, and the regexes and scanners are linear. I traced the byte-level edge cases (BOM, lone CR, CR before CRLF, final line without eol, unpaired surrogates, non-ASCII month tokens, tag scanner against normalizer) and found no integrity bug. Nothing under `core/src/test/resources/fixtures/private/` was opened.

The Gradle suite was not run: `JAVA_HOME` is not set and no `java` is on PATH in this environment, so the review is by reading only.

No Critical issues. Two Warnings: one writer behaviour that the spec wording does not guarantee (and that no test covers), and one sweep-test tolerance that can mask a regression in the central guarantee. Three Info items cover hollow assertions and an undocumented decision.

No `<structural_findings>` or `<external_reviewer_evidence>` block was provided.

## Warnings

### WR-01: `makeChildOfPrevious` does not guarantee the line becomes a child of the previous entry

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt:72-76` (precondition at 86-95, re-parse check at 97-118)
**Issue:** The action is "Hacer subtarea de la anterior", but it only sets the indentation to exactly one unit (level 1). The precondition `hasPreviousEntryInDay` only checks that some `Entry` exists above in the same day. The D-14 re-parse check compares kind, level, `rawText` and state char, and never checks which entry the rewritten line becomes a child of. `Hierarchy.parents` assigns the nearest previous entry with a strictly lower level, so for these inputs the result is not a subtask of the previous entry:
- `- [ ] A`, `\t- [ ] B`, ` - [ ] M`: M becomes level 1, so it is a sibling of B (child of A), not a subtask of B.
- `- [ ] A`, `\t\t- [ ] B`, ` - [ ] M`: M becomes a child of A, not of B.
- A day whose first entry is already indented (`\t- [ ] B`, valid and parentless because the heading cut it, ADR-110) followed by ` - [ ] M`: the action is offered, but M ends with no parent (first level), so nothing became a subtask.

ADR-117 does say "exactamente un nivel", so the level rule is literal. But the user-visible label and 03 §3.9 say "subtarea de la anterior", and the code offers the action in cases where that cannot be true. CLAUDE.md rule 3 asks to stop and ask when the spec is ambiguous. No test pins the resulting parent (`FixTest` asserts only text and level).
**Fix:** Either (a) after computing `candidate`, re-parse the neighbourhood and require the new line's parent to be the nearest previous `Entry`, returning a rejection (e.g. a new `RejectReason`, or reuse `NO_PREVIOUS_ENTRY`) otherwise, or (b) record the literal reading in an ADR next to ADR-117 and add tests that pin the behaviour above. Sketch of (a):
```kotlin
val previous = (index - 1 downTo 0).firstOrNull { model.kindAt(it) is LineKind.Entry } ?: return NO_PREVIOUS_ENTRY
val previousLevel = (model.kindAt(previous) as LineKind.Entry).level
if (previousLevel != 0) return EditOutcome.Rejected(RejectReason.NO_PREVIOUS_ENTRY) // would not nest under it
```
Option (b) is the safer default given the spec ambiguity. Needs the user's decision.

### WR-02: Sweep test unconditionally tolerates `REPARSE_MISMATCH` for own-text edits

**File:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt:112-118`
**Issue:** For `Family.OWN_TEXT` (re-submitting the entry's own text and tags) the sweep accepts any `Rejected` whose reason is `EMPTY_TEXT` or `REPARSE_MISMATCH`, and fails only for other reasons. `EMPTY_TEXT` is legitimate (a line that is only tag prefixes). `REPARSE_MISMATCH` is not expected: a line read from the file already re-scans as itself, and `TextNormalizer` + `EntryScanner` are consistent (same tag grammar, same one-space rule). So in practice this branch can only fire on a regression in the normalizer, scanner or writer. That is exactly the case the exhaustive sweep (EDIT-05, "no action alters unrelated lines") exists to catch, and it is silently allowed, on the real fixture too, where the message is redacted. The `kind=` in `where` is not logged for tolerated rejections either, so nothing shows up in test output.
**Fix:** Allow only `EMPTY_TEXT`, or count and assert `REPARSE_MISMATCH` own-text rejections equal zero:
```kotlin
if (action.family == Family.OWN_TEXT && out.reason != RejectReason.EMPTY_TEXT) {
    failures += "$where: own-text edit rejected with ${out.reason}"
}
```
If a real line legitimately triggers it, add that line as a synthetic fixture and assert it explicitly instead of excusing it blanket-wise.

## Info

### IN-01: Tautological assertions that do not test what their names claim

**File:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/ClassificationTest.kt:95-103` (`everySyntheticFixtureHasOneKindPerLine`), `core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt:79`
**Issue:** In `ClassificationTest`, `counts.values.sum()` of `groupingBy{...}.eachCount()` always equals `m.size`, so `assertEquals(name, m.size, counts.values.sum())` cannot fail. "Each line has exactly one kind" is guaranteed by the type system (`kindAt` returns a single `LineKind`); the only real check is the first `assertEquals` on sizes. In `RoundTripTest.mixedEolPreserved`, `assertEquals("a\r", RawLine("a\r", "\r\n").text)` only tests the data class constructor.
**Fix:** Drop the tautologies. If a "classification is exhaustive and order-correct" check is wanted, assert specific expected kinds per fixture line (as the other classification tests already do).

### IN-02: Fixture directory check depends on the process working directory

**File:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixtureIntegrityTest.kt:271`
**Issue:** `File("src/test/resources/fixtures")` is relative. It works because Gradle runs a module's tests with the module directory as cwd, but it throws `NullPointerException` (`listFiles()!!`) if the tests are run from the IDE with a different working directory or from the repo root.
**Fix:** Resolve the directory from the classpath, e.g. `File(Fixtures::class.java.getResource("/fixtures")!!.toURI())`, or set `workingDir` explicitly in `core/build.gradle.kts` (`tasks.test { workingDir = projectDir }`).

### IN-03: Deleting a last line without a final newline changes the file's final-newline state; the decision is not recorded

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt:74-94` (asserted by `EntryEditTest.deleteLastLineWithoutFinalNewline`)
**Issue:** For a file `...\nb` (no final newline), deleting `b` gives `...\n`, so the file now ends with a newline where it did not before. 03 §3.10 says existing lines keep "la presencia o ausencia de salto de línea final". The behaviour is defensible (the alternative would strip the eol of the preceding line, a byte change on a line outside the action, which is worse under §3.1), the inverse restores bytes exactly, and the test pins it. But no ADR or spec text records the choice, and CLAUDE.md rule 5 asks to register new decisions in `.spec/decisions.md`.
**Fix:** Add a short ADR (or a clause in 03 §3.10) stating that deleting the final line without eol leaves the previous line's eol untouched.

---

_Reviewed: 2026-12-03_
_Reviewer: Claude (gsd-code-reviewer)_
_Depth: standard_
