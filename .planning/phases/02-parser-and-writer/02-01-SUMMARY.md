---
phase: 02-parser-and-writer
plan: 01
subsystem: core
tags: [kotlin-jvm, junit4, utf-8, lossless-roundtrip, fixtures, gradle]

requires:
  - phase: 01-design-spikes
    provides: Gradle catalog (Kotlin 2.2.10, JUnit 4.13.2) and FAIL_ON_PROJECT_REPOS settings
provides:
  - pure Kotlin/JVM `:core` module (JVM 11, JUnit 4) included in the build
  - RawLine / Document / ParseResult line model (exact eol per line, BOM flag)
  - LosslessCodec.read (strict UTF-8, non-UTF-8 -> ReadOnly) and LosslessCodec.write (byte-exact)
  - 23 versioned synthetic fixtures, Fixtures/Fuzz test support, RoundTripTest, FixtureIntegrityTest
affects: [02-02 parser, 02-03 edits, writer plans, phase 3 repository]

plan_head_before: 42c3d1b96041f75e8c060361af7f7de6e53a6cbe
plan_head_after: 71d49f3a4210d4883ec0ccef585d1d4f5a55e3a5

actuals:
  tokens: 7300
  tasks: 2
  commits: 3

tech-stack:
  added: [org.jetbrains.kotlin.jvm 2.2.10 plugin (catalog alias kotlin-jvm), no new libraries]
  patterns:
    - "Document = BOM flag + List<RawLine(text, eol)>; write concatenates raw lines, never regenerates from a model"
    - "Strict CharsetDecoder/Encoder with REPORT; invalid UTF-8 becomes ParseResult.ReadOnly with no Document"
    - "Private real fixture loaded from classpath, null when absent, tests use Assume (skipped, not failed)"
    - "Byte-sensitive fixtures created with printf and guarded by .gitattributes -text and FixtureIntegrityTest"

key-files:
  created:
    - core/build.gradle.kts
    - core/.gitignore
    - .gitattributes
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fixtures.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fuzz.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixtureIntegrityTest.kt
    - core/src/test/resources/fixtures/ (23 synthetic .md files)
  modified:
    - settings.gradle.kts
    - build.gradle.kts
    - gradle/libs.versions.toml

key-decisions:
  - "Document is a regular class (immutable defensive copy of the list, value equals/hashCode, copy()) instead of a data class, so the stored list cannot alias the caller's mutable list"
  - "ReadOnly stores and returns copies of the bytes; it exposes no Document, so nothing can edit or write a non-UTF-8 file"
  - "TDD for task 2 split into a test(02-01) RED commit (15 failing tests, fixtures absent) and a feat(02-01) GREEN commit"

patterns-established:
  - "Real-fixture assertions report only byte offset and 0-based line number, never content or content-derived counts"
  - "Stage explicit paths only; fixtures/private is git-ignored and never staged"

requirements-completed: [TEST-01, SC-01, PARSE-07]

duration: 15min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 01: Core module and lossless byte layer Summary

**Pure Kotlin/JVM `core` module with a strict-UTF-8 line model (exact eol per line, BOM, final-newline state) and a byte-exact writer, proven on the real journal, 23 synthetic fixtures and 2000 fuzz seeds.**

## Performance

- **Duration:** ~15 min
- **Tasks:** 2 of 2
- **Files:** 11 build/source files and 23 fixtures created or modified

## Accomplishments

- `:core` builds and tests on the JVM with no emulator; `:app:help` still configures with `:core` included.
- `LosslessCodec` reads strict UTF-8, splitting on LF only (a CR before the LF is part of the CRLF separator, any other CR stays in the text), strips and records one leading U+FEFF, and writes BOM + text + eol per line in order.
- Real fixture (28302 bytes locally, copied from the main checkout into this git-ignored worktree path) round-trips byte-identical: `RoundTripTest` XML shows `skipped="0" failures="0"`. The test is skipped, not failed, when the fixture is absent.
- All 23 synthetic fixtures round-trip, except `non-utf8.md`, which reads as `ParseResult.ReadOnly` with identical bytes and no Document. 2000 seeded fuzz inputs and a 1,000,000-char line (10 s timeout) round-trip.
- `FixtureIntegrityTest` checks raw defining bytes (CRLF-only, mixed eol with bare LF/CRLF/lone CR and no final LF, BOM, 0-byte, BOM-only, tabs, trailing spaces, strict decode of every ordinary fixture) and that the directory listing equals `Fixtures.SYNTHETIC`.
- `.gitattributes` marks `core/src/test/resources/fixtures/**` as `-text`; `core/.gitignore` ignores `/build`; `git check-ignore` matches the private fixture path and `core/build`; nothing under `fixtures/private` is tracked.

## Task Commits

1. **Task 1: core module and real-fixture round trip (tracer)** - `96203e9` (feat)
2. **Task 2 RED: failing integrity and round-trip tests** - `878a184` (test) - 15 of 19 tests failed because the fixtures did not exist (target tests ran and failed on `missing fixture` / assertion, not on build errors)
3. **Task 2 GREEN: 22 synthetic fixtures** - `71d49f3` (feat)

Tracer gate: `<verify>` re-run end to end passed (RoundTripTest `skipped="0"`, ignore checks, nothing private tracked); no `blocking-human` gate, so expansion continued.

## Deviations from Plan

### Auto-fixed / adjusted

**1. [Rule 3 - Blocking] Real fixture absent in the worktree**
- **Found during:** Task 1
- **Issue:** The git-ignored `core/src/test/resources/fixtures/private/bullet-journal.md` lives in the main checkout, not in this linked worktree, so the real-fixture test would have been skipped here and the plan's `skipped="0"` criterion unmet.
- **Fix:** Copied the file (cp, never printed) from the main checkout's fixture path into the same ignored path in the worktree. It is ignored (`.gitignore:18`) and was never staged.
- **Files modified:** none tracked.

**2. [Plan wording] `Document` is not a `data class`**
- The plan says `data class Document(val bom, val lines)` storing an immutable copy. A data class cannot copy its constructor list into the property, so `Document` is a plain class with `lines = lines.toList()`, value `equals`/`hashCode` and a `copy(bom, lines)` helper. The public shape later plans use (`bom`, `lines`, `isWellFormed()`, `copy`) is unchanged.

**3. [Ordering fix] `Fixtures.SYNTHETIC` order**
- The first draft listed `empty-task.md` before `emojis-highlights.md`; natural String order is `emojis-highlights.md`, `empty-task.md`, `empty.md`. Corrected before the RED commit; the integrity test enforces sorted order.

No other deviations. The plan did not touch `.spec/`; spec bookkeeping (ADR-043 confirmation per D-04, D-07..D-20 ADRs, acceptance ticks) is left to the plans that implement those behaviors.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. No network endpoint, auth path or file-system API was added; `core/src/main` has no `java.io.File`, `java.nio.file` or `android.*` reference.

## Issues Encountered

- A first test run was needed online for the Kotlin JVM plugin marker (Pitfall 2); it resolved without issue.

## Self-Check: PASSED

- Files exist: `core/build.gradle.kts`, `Document.kt`, `LosslessCodec.kt`, `Fixtures.kt`, `Fuzz.kt`, `RoundTripTest.kt`, `FixtureIntegrityTest.kt`, 23 fixtures (23 `*.md` counted).
- Commits `96203e9`, `878a184`, `71d49f3` are ancestors of HEAD; `git rev-list --count 42c3d1b..HEAD` = 3.
- `:core:test` green: RoundTripTest 10 tests, FixtureIntegrityTest 9 tests, 0 failures, 0 skipped.
