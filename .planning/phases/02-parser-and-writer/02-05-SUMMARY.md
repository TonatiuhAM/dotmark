---
phase: 02-parser-and-writer
plan: 05
subsystem: core
tags: [kotlin-jvm, junit4, hierarchy, effective-tags, indent-unit, migration-copy, parse-04, parse-05, parse-06]

requires:
  - phase: 02-parser-and-writer
    provides: LineKind, JournalModel, JournalParser, EntryScanner, TagScanner (02-04)
provides:
  - Hierarchy.parents (O(n) stack pass with D-08/D-10 boundaries)
  - JournalModel.parentOf, childrenOf, descendantsOf, depthOf, isFirstLevel, effectiveTagsOf, dominantIndentUnit
  - IndentUnit (TAB, FOUR_SPACES, prefix)
  - JournalModel.findMigrationCopy(index) (D-17)
  - HierarchyTest, EffectiveTagTest, MigrationCopyTest
affects: [02-06 to 02-08 writers (delete, parent drag, make-subtask), 02-09 ADR and review checkpoint, phase 4 use cases]

plan_head_before: 26fd78a6594101d4609db99e1d686cc24c3d7fd5
plan_head_after: 87b7a17b0593b02de137036a9d12d7f73e3238ec

actuals:
  tokens: 9500
  tasks: 3
  commits: 5

tech-stack:
  added: []
  patterns:
    - "Parent links are computed once per parse and stored in the immutable JournalModel; children lists built at construction"
    - "Effective tags and the migration copy are derived on query from the model and never stored or written"
    - "Real-fixture sweep reports line index and kind only (ADR-079)"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/Hierarchy.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/IndentUnit.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/HierarchyTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EffectiveTagTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt
  modified:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt

key-decisions:
  - "JournalModel takes the parent array as a fifth constructor argument (copied defensively); JournalParser.parse passes Hierarchy.parents(kinds)"
  - "dominantIndentUnit is a lazy val counting valid Task/Note lines with level >= 1 by whether the indent starts with a tab; MalformedEntry lines do not vote"
  - "findMigrationCopy is an extension in model/MigrationCopy.kt; scans all lines per call (O(n)), no cache"

requirements-completed: [PARSE-04, PARSE-05, PARSE-06]

duration: 12min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 05: Hierarchy, effective tags, indent unit and migration copy Summary

**Parent/child hierarchy cut by valid headings and blind to opaque and malformed lines, transitive tag union, the file's dominant indentation unit and the exact-rawText original-to-copy relation of migrated tasks, all derived read-only from the parsed model.**

## Performance

- **Duration:** ~12 min
- **Tasks:** 3 of 3 (Task 1 tracer, Tasks 2 and 3 test-driven with a RED and a GREEN commit each)
- **Files:** 6 created, 2 modified

## Accomplishments

- `Hierarchy.parents` uses one stack: `YearHeading`/`DayHeading` clear it (D-08); `MalformedDayHeading`, `OpaqueLine` and `MalformedEntry` are skipped (D-08, D-10); an entry pops while the top's level is `>=` its own. children.md gives `childrenOf(3) = [4,5,7,9,11]`, `descendantsOf(3) = [4,5,6,7,9,11]`, `parentOf(6) = 5`, `depthOf(6) = 2`, `parentOf(13) = 12`, `parentOf(16) = null`; the malformed line 10 appears in no children list.
- `realFixtureParentsAreConsistent` ran on the real fixture (`skipped="0"`): every parent precedes its child, is an Entry with a smaller level and has no valid heading between them. Messages carry index and kind only.
- `effectiveTagsOf`: own tags then the ancestors', duplicates dropped keeping the first (tags.md: `[NIETA, HIJA, A_1, B2]`); `MalformedEntry` returns its inner own tags only; headings and opaque lines return empty. `.spec/09-tags.md` untouched (D-19).
- `dominantIndentUnit`: FOUR_SPACES only when spaces outnumber tabs; tie or no indentation is TAB.
- `findMigrationCopy`: migration-chain.md gives 18 to 13 (not 4, the first in file order), 13 to 10 (indented line 9 is not first-level), 10 to 4 (tie with 5, file order), and null for 14, 15 (`$a:` vs `$A:`), 1 (undated) and 4 (not migrated).
- Full `:core:test`: 11 suites green, `failures="0" errors="0" skipped="0"` throughout. Document bytes unchanged after every query (tested on four fixtures).

## Task Commits

1. **Task 1 (tracer): parent links with D-08/D-10 boundaries** - `20cdf94` (feat)
2. **Task 2 RED: hierarchy edges, tag union, indent unit tests** - `3be2cdd` (test)
3. **Task 2 GREEN: transitive tag union and dominant indent unit** - `d0ee871` (feat)
4. **Task 3 RED: migration copy tests** - `c0a5bb8` (test)
5. **Task 3 GREEN: findMigrationCopy** - `87b7a17` (feat)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] RED commits carry compile-time stubs**
- **Found during:** Tasks 2 and 3
- **Issue:** The tests name symbols (`effectiveTagsOf`, `dominantIndentUnit`, `IndentUnit`, `findMigrationCopy`) that do not exist yet; a non-compiling test asserts nothing, so a valid RED needs them to resolve.
- **Fix:** The RED commits include `IndentUnit` and one-line stubs (empty list, TAB, null) marked `RED stub`, so the tests compile and fail on assertions (5 and 5 failures); the GREEN commits replace them.
- **Files modified:** `IndentUnit.kt`, `JournalModel.kt`, `MigrationCopy.kt`
- **Commits:** `3be2cdd`, `c0a5bb8`

None else: the hierarchy-edge tests added in Task 2 already passed with the Task 1 implementation (the tracer implements the full stack rule), as the plan describes.

**Total deviations:** 1 (process only). **Impact:** none on behavior or scope.

## Authentication Gates

None.

## Known Stubs

None (the `RED stub` bodies were replaced in the GREEN commits).

## Threat Flags

None. T-02-13 (headings cut, opaque and malformed lines never join the hierarchy; real-fixture sweep) and T-02-14 (exact rawText, first-level, dated, earliest later date, file-order tie break; chain tests) are implemented as planned. No write path was added; nothing derived is stored.

## Issues Encountered

None.

## Notes for later plans

- `JournalModel` now needs five constructor arguments; only `JournalParser` constructs it.
- `isFirstLevel(i)` is true only for Task/Note entries; a `MalformedEntry` is not first-level and has no parent.
- Per CLAUDE.md rule 5, spec statuses and `.spec/decisions.md` entries are left to plan 02-09 (ADR and review checkpoint); `.spec/` was not edited here.

## Self-Check: PASSED

- All eight files exist on disk (6 created, 2 modified).
- Commits `20cdf94`, `3be2cdd`, `d0ee871`, `c0a5bb8`, `87b7a17` are ancestors of HEAD; `git rev-list --count 26fd78a..HEAD` = 5.
- Acceptance greps: 1 `fun parents`, 5 hierarchy queries, 1 `enum class IndentUnit`, 2 `effectiveTagsOf`/`dominantIndentUnit`, 1 `fun JournalModel.findMigrationCopy`, 9 `@Test` in MigrationCopyTest; `git diff --quiet -- .spec/09-tags.md` exits 0.
