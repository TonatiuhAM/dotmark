---
phase: 02-parser-and-writer
plan: 01
subsystem: core
tags: [kotlin-jvm, junit4, utf-8, lossless-roundtrip, fixtures, gradle]

requires:
  - phase: 01-research-spikes
    provides: Gradle/Kotlin 2.2.10 catalog, JUnit 4.13.2 pin, JDK 25 toolchain constraints
provides:
  - pure Kotlin/JVM `:core` module (JVM 11 target, JUnit 4) wired into the build next to `:app`
  - RawLine / Document / ParseResult immutable line model (exact eol per line, BOM flag, final-newline presence)
  - LosslessCodec.read (strict UTF-8, non-UTF-8 -> ParseResult.ReadOnly) and LosslessCodec.write (byte-exact)
  - 23 byte-exact synthetic fixtures, Fixtures/Fuzz test support, RoundTripTest, FixtureIntegrityTest
  - .gitattributes `-text` for fixtures; core/.gitignore for core/build
affects: [02-02, 02-03, 02-04, 02-05, 02-06, 02-07, 02-08, 02-09, phase-03]

actuals:
  tokens: 5800
  tasks: 2
  commits: 3
plan_head_before: cab69327acf076dcb5625db9fb800464d7a3102a
plan_head_after: 042e64d8abdfb9b232effc3824122377f2fba21d

tech-stack:
  added: [org.jetbrains.kotlin.jvm 2.2.10 plugin (catalog alias kotlin-jvm), junit 4.13.2 for core tests (already in catalog)]
  patterns:
    - "Document is BOM + list of RawLine(text, eol); write concatenates raw lines, never regenerates from a model"
    - "Split on LF only; CR before LF belongs to the CRLF eol, any other CR stays in text"
    - "Strict CharsetDecoder/Encoder with REPORT; invalid UTF-8 becomes ReadOnly with no Document"
    - "Private real fixture loaded via Assume (skipped when absent); failure messages carry only byte offset and line number"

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
    - core/src/test/resources/fixtures/ (23 synthetic .md fixtures)
  modified:
    - settings.gradle.kts
    - gradle/libs.versions.toml
    - build.gradle.kts

key-decisions:
  - "Document is a regular class (not a data class) so it can keep an immutable defensive copy of the lines list; it still has value equals/hashCode and a copy(bom, lines) helper"
  - "ReadOnly stores a copy on construction and returns a fresh copy on every bytes access"
  - "core/src/main imports only java.nio ByteBuffer/CharBuffer/charset types (no file-system or Android API)"

patterns-established:
  - "Fixtures are created with printf and verified on raw bytes; Fixtures.SYNTHETIC is an explicit sorted list guarded by FixtureIntegrityTest"
  - "Stage explicit paths only; never touch fixtures/private in git"

requirements-completed: [TEST-01, SC-01, PARSE-07]

coverage:
  - id: D1
    description: "core module builds and runs the JUnit 4 suite on the JVM with no emulator; :app still configures"
    requirement: TEST-01
    verification:
      - kind: other
        ref: "JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help"
        status: pass
    human_judgment: false
  - id: D2
    description: "Real fixture and every synthetic fixture round-trip byte-identical; non-UTF-8 input is ReadOnly with no Document"
    requirement: SC-01
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt#realFixtureRoundTrip,syntheticFixturesRoundTrip,nonUtf8IsReadOnly,fuzzRoundTrip"
        status: pass
    human_judgment: false
  - id: D3
    description: "CRLF, mixed EOL, lone CR, no final newline, BOM, tabs, trailing spaces, emojis and highlights preserved byte for byte; BOM stripped from the first line and re-emitted"
    requirement: PARSE-07
    verification:
      - kind: unit
        ref: "RoundTripTest#mixedEolPreserved,bomFlagAndFirstLine,emptyAndBomOnly; FixtureIntegrityTest"
        status: pass
    human_judgment: false
  - id: D4
    description: "Private journal and core/build are git-ignored and nothing under fixtures/private is tracked"
    requirement: TEST-01
    verification:
      - kind: other
        ref: "git check-ignore (private fixture path and core/build/tmp); git ls-files core/src/test/resources/fixtures/private prints nothing"
        status: pass
    human_judgment: false

duration: 3 min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 01: Lossless Byte Layer and Fixtures Summary

**Pure Kotlin/JVM `core` module with a strict-UTF-8 line model that keeps each line's exact separator, the BOM and the final-newline state, proven byte-identical on the real journal, 22 synthetic fixtures and 2000 seeded fuzz inputs; non-UTF-8 input becomes a read-only result with no Document.**

## Performance

- **Duration:** 3 min
- **Started:** 2026-12-04T18:11:25Z
- **Completed:** 2026-12-04T18:13:41Z
- **Tasks:** 2 (1 tracer, 1 TDD)
- **Files created/modified:** 3 modified, 33 created (23 fixtures)

## Accomplishments

- `:core` module added (kotlin-jvm catalog alias, `include(":core")`, JVM 11 target, JUnit 4); `:app:help` still configures.
- `RawLine`, `Document` (with `isWellFormed()`), `ParseResult.Ok` / `ParseResult.ReadOnly` and `LosslessCodec.read/write`.
- Tracer: end-to-end real-fixture round trip passed with `skipped="0"` before any expansion; the private path and `core/build` are git-ignored and untracked.
- 23 synthetic fixtures created with `printf`, protected by `.gitattributes` `-text` and checked on raw bytes by `FixtureIntegrityTest`.
- `RoundTripTest` (13 tests incl. mixed EOL, BOM, ReadOnly defensive copy, purity, 2000-seed fuzz, 1,000,000-char line) and `FixtureIntegrityTest` (9 tests) green.

## Task Commits

1. **Task 1 (tracer): core module + lossless codec + real-fixture round trip** - `b04ccd8` (feat)
2. **Task 2 RED: integrity, round-trip and fuzz tests** - `098e264` (test)
3. **Task 2 GREEN: 22 synthetic fixtures** - `042e64d` (feat)

No REFACTOR commit was needed.

## Deviations from Plan

### Auto-fixed Issues

None for bugs or blockers.

### Minor adaptations

**1. [Interpretation] Document is a regular class, not `data class`**
- **Found during:** Task 1
- **Issue:** The plan says `data class Document(val bom, val lines)` that stores an immutable copy of the list; a data class primary-constructor property cannot be replaced by a defensive copy.
- **Fix:** `class Document(val bom: Boolean, lines: List<RawLine>)` with `val lines = lines.toList()`, explicit `equals`/`hashCode`/`toString` and a `copy(bom, lines)` helper so later plans keep value semantics.
- **Files modified:** core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt

**2. [Environment] Real fixture copied into this worktree**
- **Found during:** Task 1
- **Issue:** The git-ignored `bullet-journal.md` lives in the main checkout, not in this linked worktree, so `realFixtureRoundTrip` would have been skipped and the tracer would not have run on real data.
- **Fix:** copied it (without printing it) from the main checkout's `fixtures/private/` into the same git-ignored path here. It is never staged. The user's live Syncthing file was not touched.

**Total deviations:** 0 auto-fixed, 2 minor adaptations. **Impact:** none on behavior or later plans.

Extra tests beyond the plan list (all within must_haves): `crBeforeCrlfIsTextAndLoneCrStaysInText`, `oneLineWithoutFinalNewline`, `documentCopiesItsLines`, `isWellFormed`, `syntheticListIsSorted`.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. Threat register items T-02-01 to T-02-04 and T-02-SC are mitigated as planned (ignore rule verified, offset-only failure messages, strict codec, `-text` and printf fixtures, linear split with a 1,000,000-char test, no new artifact).

## Spec bookkeeping

Spec status changes (testing.md, 03 section 3.10 and the ADR log) are left to the later Phase 2 plans that complete the section's acceptance criteria; this plan covers only the byte layer.

## Next Phase Readiness

Ready for 02-02: `RawLine`/`Document`, `LosslessCodec`, `Fixtures` and `Fuzz.text(seed, maxTokens)` are in place. First `:core` build needs network (plugin marker), later runs work offline.

## Self-Check: PASSED

- All created files exist (core build files, Document.kt, LosslessCodec.kt, tests, 23 fixtures).
- Commits `b04ccd8`, `098e264`, `042e64d` are ancestors of HEAD; `git rev-list --count` from `plan_head_before` is 3.
- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help` is green; `RoundTripTest` XML reports `skipped="0" failures="0"`.
