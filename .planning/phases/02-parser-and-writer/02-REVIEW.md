---
phase: 02-parser-and-writer
reviewed: 2026-12-04T00:00:00Z
depth: standard
files_reviewed: 26
files_reviewed_list:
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
  - core/build.gradle.kts
  - core/.gitignore
  - build.gradle.kts
  - settings.gradle.kts
  - gradle/libs.versions.toml
findings:
  critical: 0
  warning: 2
  info: 5
  total: 7
  necessity: 1
status: issues_found
---

# Phase 2: Code Review Report

**Reviewed:** 2026-12-04
**Depth:** standard
**Files Reviewed:** 26 (the list above; the config named 26 files, the required_reading block lists 25 distinct source/build entries plus CLAUDE.md)
**Status:** issues_found

## Summary

I read every listed file and traced the read, classify, edit and write paths. I was looking for ways the user's markdown could change outside the action's own line. I found none that corrupts data. The following hold:

- **Codec round trip:** `LosslessCodec` read and write round-trip LF, CRLF, mixed endings, BOM, lone CR, and a missing final newline.
- **Edit inverses:** `EditApplier` checks every op against the working copy. Each op's `inverse()` matches its application, including the descending delete runs.
- **Writer checks:** All three writers re-parse their output with `EntryScanner` before returning `Ready`.
- **Scanner and normalizer:** `TagScanner` and `TextNormalizer` agree on the tag grammar. Edge cases such as `- []] x`, `- [x]` typed into a note, and `$A: ` with no text behave correctly.
- **Regexes:** The regexes are anchored. No injection, path, or secret issues exist in this scope.

The findings below are robustness and maintainability gaps. None is a data-loss or correctness blocker, so there are no Critical items.

No structural findings (fallow) were provided. The necessity reference was not read. The one necessity item is Info only and rests on judgment.

## Warnings

### WR-01: `Document` invariants permit a last line that cannot round-trip

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt:26-31`
**Issue:** `isWellFormed()` only requires that non-last lines have an eol and that each text is valid UTF-16. A trailing `RawLine("", "")` (empty text, empty eol) passes both `RawLine.init` and `isWellFormed()`. `LosslessCodec.write` emits nothing for it. Re-reading gives a document with one line fewer, so `read(write(d)) != d`. That breaks the lossless identity that `EditApplier` is meant to guarantee for any `ReplaceLine` or `InsertLines`. No writer in this phase produces such a line today, because all replacement texts are non-empty. `EditApplier` is a generic gate that advertises "InvalidResult if the edited document would not be well-formed", so it should enforce the invariant itself. A future writer, for example one for the Phase 3 create flow, could reach it silently.
**Fix:**
```kotlin
fun isWellFormed(): Boolean {
    for (i in 0 until lines.size - 1) {
        if (lines[i].eol.isEmpty()) return false
    }
    // A last line with neither text nor separator vanishes on write.
    if (lines.isNotEmpty() && lines.last().let { it.text.isEmpty() && it.eol.isEmpty() }) return false
    return lines.all { isWellFormedUtf16(it.text) }
}
```

### WR-02: `Document` has no way to hold "no trailing newline" state independent of the last line, so deleting the last line changes the file's EOF convention silently

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt:83-104`
**Issue:** If the last line of a file has `eol = ""` and is an entry that `deleteEntry` removes, the new last line keeps its own `"\n"` or `"\r\n"`. The file goes from "no final newline" to "final newline". Every byte removed belongs to the deleted line, and the inverse restores it exactly, so integrity is not violated. But the preceding line's separator, which is outside the action's line, now becomes the file terminator. No spec criterion or test is cited for this case. It is the only place where a byte-level EOF property changes as a side effect.
**Fix:** Decide the behaviour explicitly and record it as an ADR or test. Either accept it and document it in `deleteEntry`'s KDoc, or when deleting a run that ends at the last line with `eol == ""`, also emit a `ReplaceLine` that strips the previous line's eol. The second option is only valid if the previous line is not itself a deleted line.

## Info

### IN-01: Literal invisible U+FEFF character in source

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt:16`
**Issue:** `private const val BOM_CHAR = '<U+FEFF>'` contains the raw byte-order-mark character (bytes EF BB BF) between the quotes. It is invisible in editors and diffs, and some tools strip it on save, which would turn the constant into `''` (a compile error) or a different value. This is the one constant the lossless layer depends on.
**Fix:** `private const val BOM_CHAR = '﻿'`

### IN-02: Date inheritance crosses year headings (spec-literal, flagged assumption)

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt:28-31,43`
**Issue:** `lastValidDay` is not reset when a `# AAAA` heading is read. In a descending file, an entry placed directly under `# 2025`, before any `##` day heading of that year, gets `dateOf` equal to the last valid day of 2026. At that point `yearOf(i)` is 2025. `JournalModel.dateOf` then returns a date whose year differs from `yearOf` for the same line. `findMigrationCopy` and any date-grouped UI would treat that entry as dated 2026. The code comment and spec 03 section 3.3 ("el DayHeading valido mas cercano por encima") make this a documented assumption, so I am not calling it a bug. It is the sharpest edge in the date model, so it needs an explicit decision before the Phase 3 UI relies on `dateOf`.
**Fix:** Either confirm and record the decision in `.spec/decisions.md`, or set `lastValidDay = null` on a year heading so those entries are undated, which matches "si no hay ninguno, la entrada no se muestra" (ADR-034). If it is changed, `JournalModel.dateOf` KDoc and the parser tests need updating.

### IN-03: `makeChildOfPrevious` KDoc over-promises the resulting hierarchy

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt:65-72`
**Issue:** The KDoc says the fix makes the line "a child of the previous entry". The writer sets level 1 (per D-18) and only checks `after.level == 1`. The parent is the nearest previous entry with a lower level. If the previous entry is already at level 1 or deeper, the fixed line becomes its sibling, or a child of the nearest level-0 ancestor, rather than a child of "the previous entry". The behaviour matches D-18. The documentation, and possibly the UI label "Hacer subtarea de la anterior", do not.
**Fix:** Reword the KDoc to say "one level below the nearest preceding entry with a lower level (a child of the previous entry only when that entry is first level)", and flag the label question for the Phase 3 UI.

### IN-04: Duplicated "same entry after re-parse" logic and tag grammar

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt:46-51`, `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt:89-94`; `core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt:14-26`, `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt:50-60`
**Issue:** The `sameEntry` `when` block is copied verbatim between `EntryEdits.editEntry` and `FixEdits.rewriteMalformedEntry`. The `$NAME: ` prefix grammar (`isNameChar` plus the `j + 1 >= length` / `':'` / `' '` check) is implemented twice, in `TagScanner` and in `TextNormalizer.prefixEnd`. The D-14 re-parse check catches any drift, but only by rejecting valid edits as `REPARSE_MISMATCH`. A future change to the tag grammar made in one place would show up as an unexplained rejection.
**Fix:** Extract a shared `sameKindAndState(before: LineKind.Entry, after: LineKind?)` helper. Expose the prefix reader once, for example `TagScanner.prefixEnd`, and have `TextNormalizer` call it.

### IN-05: Impossible-state guard in `fixDayHeading`

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt:43`
**Category:** necessity
**Issue:** `model.yearOf(index) ?: return Rejected(HEADING_NOT_FIXABLE)` guards a null year for a `MalformedDayHeading`. `JournalParser` only produces that kind in the branch where `currentYear != null` (`JournalParser.kt:32-38`), so the null cannot occur for parser-built models. `JournalModel`'s constructor is public, so a hand-built model could still reach it. This is judgment-based and harmless. Keeping it with a comment, or replacing it with `requireNotNull`, would state the intent.
**Fix:** Leave it with a one-line comment ("only reachable with a hand-built model"), or drop it.

---

_Reviewed: 2026-12-04_
_Reviewer: Claude (gsd-code-reviewer)_
_Depth: standard_
