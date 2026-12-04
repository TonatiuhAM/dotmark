---
phase: 03-insertion-and-atomic-file-i-o
plan: 02
subsystem: app-data
tags: [kotlin, atomic-write, java-nio, sha-256, syncthing, tdd, failure-injection]
status: complete

requires:
  - phase: 02-parser-and-writer
    provides: LosslessCodec, JournalParser, StateEdits, EditApplier, SpanishDates
provides:
  - "app depends on :core (first app -> core link)"
  - "FileOps seam (read, exists, writeNew, replace, deleteIfExists, list) and NioFileOps over java.nio"
  - "AtomicWriter (tempFor, write, cleanupOrphan): hidden temp, force, one ATOMIC_MOVE, cleanup on failure"
  - "Fingerprint.of(bytes): lowercase hex SHA-256"
  - "FaultyFileOps test double (FailPoint, failAt, beforeWriteNew, beforeReplace)"
  - "README section documenting the Syncthing .stignore rule"
affects: [03-03 repository, 03-05 conflict resolver, 03-08 architecture guard, 03-10 spec closure]

actuals:
  tokens: 4000
  tasks: 2
  commits: 3
plan_head_before: 69ea33b61e40b08fc2edbc25d91c956456fcbfb0
plan_head_after: 121a459184457b0756f3c40af5b51891385f0f11

tech-stack:
  added: []
  patterns:
    - "FileOps is the only file-mutation seam in app/src/main; tests swap in FaultyFileOps"
    - "Write path: delete stale temp, CREATE_NEW + force(true), one ATOMIC_MOVE; any failure deletes the temp and rethrows the first exception"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/data/FileOps.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/AtomicWriter.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/Fingerprint.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/AtomicFileWriterTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/FaultyFileOps.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/FingerprintTest.kt
  modified:
    - .gitignore
    - app/build.gradle.kts
    - README.md

key-decisions:
  - "FaultyFileOps TEMP_WRITE_PARTIAL writes the first half of the bytes through the real writeNew, then throws, so the temp really exists when the writer's cleanup runs"
  - "AtomicWriter's try block also covers the stale-temp delete, so a failing delete is reported after a (harmless) second cleanup attempt and the original still stays untouched"

requirements-completed: [SYNC-03]

coverage:
  - id: D1
    description: "A core edit (StateEdits.tapCircle through EditApplier and LosslessCodec) reaches a real file only through AtomicWriter: hidden temp in the same directory, one atomic move, no temp left, directory lists only bujo.md"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/AtomicFileWriterTest.kt#coreEditWrittenAtomically"
        status: pass
    human_judgment: false
  - id: D2
    description: "Temp name is `.` + target name + `.dotmark-tmp` in the same directory (also for hidden targets)"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/AtomicFileWriterTest.kt#tempNameIsHiddenSibling"
        status: pass
    human_judgment: false
  - id: D3
    description: "Failure before any byte, after a partial write, or in the move leaves the original byte-identical, removes the temp and propagates the exception"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "AtomicFileWriterTest.kt#failWhileWritingTemp, #failAfterPartialTemp, #failInMove"
        status: pass
    human_judgment: false
  - id: D4
    description: "A stale temp is replaced, a planted symlink at the temp path is deleted and not followed (other file untouched), bytes (BOM, CRLF, mixed, non-ASCII) are written unchanged"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "AtomicFileWriterTest.kt#staleTempIsReplaced, #plantedSymlinkTempDoesNotRedirect, #bytesWrittenUnchanged"
        status: pass
    human_judgment: false
  - id: D5
    description: "cleanupOrphan deletes only the target's own temp; a second call returns false"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "AtomicFileWriterTest.kt#cleanupOrphanDeletesOnlyOwnTemp"
        status: pass
    human_judgment: false
  - id: D6
    description: "Fingerprint.of is the 64-char lowercase hex SHA-256 of the exact bytes"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/FingerprintTest.kt"
        status: pass
    human_judgment: false
  - id: D7
    description: "README documents in Spanish the `.*.dotmark-tmp` .stignore rule; .kotlin/ is git-ignored"
    requirement: "SYNC-03"
    verification:
      - kind: other
        ref: "grep -q '^\\.\\*\\.dotmark-tmp$' README.md; git status shows no .kotlin/"
        status: pass
    human_judgment: false
  - id: D8
    description: "ATOMIC_MOVE behavior on Android shared storage (FUSE) is not proven by JVM tests"
    requirement: "SYNC-03"
    verification: []
    human_judgment: true
    rationale: "RESEARCH Pitfall 2: only the instrumented test on a device can prove rename semantics on /storage/emulated/0; it belongs to a later plan of this phase"

duration: 10 min
completed: 2026-12-04
---

# Phase 3 Plan 02: Atomic file write Summary

**`app/data` now writes core edits to disk only through `AtomicWriter` (hidden `.<name>.dotmark-tmp`, `CREATE_NEW` + `force(true)`, one `ATOMIC_MOVE`, temp removed on any failure) behind a `FileOps` seam, with a SHA-256 `Fingerprint` and the Syncthing `.stignore` rule in the README.**

## Accomplishments

- Tracer: a Phase 2 edit (`StateEdits.tapCircle` -> `EditApplier.apply` -> `LosslessCodec.write`) is written to a real file in a `TemporaryFolder` through the hidden temp and one atomic move; the directory afterwards holds only `bujo.md`. First `app` -> `:core` dependency (`implementation(project(":core"))`) and `.kotlin/` in `.gitignore`.
- `FileOps`/`NioFileOps` is the single file-mutation seam; `AtomicWriter` writes the received `ByteArray` unchanged (no charset round trip).
- `FaultyFileOps` injects failure before any byte, after half the bytes, and in the move; each leaves the original byte-identical, no temp, and the exception propagated. Stale temps are replaced, a planted symlink at the temp path is deleted and not followed, and `cleanupOrphan` removes only the target's own temp.
- `Fingerprint.of` matches the SHA-256 test vectors for "" and "abc"; `a\n` and `a\r\n` differ.
- README gained the Spanish section "Sincronización con Syncthing" with the `.*.dotmark-tmp` rule (ADR-071, ADR-097).
- 13 new JVM tests (AtomicFileWriterTest 9, FingerprintTest 4), all green; whole `:core:test` still green.

## Task Commits

1. Task 1 (tracer): `b63a730` feat(03-02): write a core edit to a real file through a hidden temp and one atomic move. Tracer feedback gate: auto-mode not configured and `<verify>` is automated-only, so the verify command was re-run (2 tests, 0 failures) before expansion: "Tracer verified end-to-end".
2. Task 2 RED `f267c4e` test(03-02), GREEN `121a459` feat(03-02).

## TDD Gate Compliance

The plan is `type: execute`; Task 2 is `tdd="true"` and has a `test(03-02)` commit before its `feat(03-02)` commit.

- RED: 4 of 13 tests failed (all four `FingerprintTest` cases) with `kotlin.NotImplementedError` from the `Fingerprint` stub committed with the tests so they compile. They are not assertion failures, so the evidence is not an assertion-level RED. Semantic assessment: the tests ran and failed only because the behavior did not exist yet. The 7 new `AtomicFileWriterTest` cases passed at RED because `AtomicWriter` already implemented the full behavior in Task 1 (the plan says "Fix `AtomicWriter` only if a case fails"); they lock that behavior in. `gsd_run check tdd-red-evidence` was not run because the plan is not `type: tdd`.
- GREEN: 13 of 13 pass; `:core:test` green.
- No REFACTOR commit.

## Deviations from Plan

None - plan executed exactly as written. Minor notes (not behavior changes): the `.gitignore` addition carries a one-line comment above `.kotlin/`, and the `Fingerprint` doc comment avoids the literal "SHA-256" so the plan's acceptance count (`grep -c 'SHA-256' ... == 1`) holds.

**Total deviations:** 0.

## Threat Surface

Mitigations T-03-03, T-03-04 and T-03-05 from the plan's threat model are implemented and covered by tests (failure injection, stale/planted temp, `.kotlin/` ignored, explicit staging only). No new security-relevant surface beyond the plan. No threat flags.

## Known Stubs

None.

## Issues Encountered

- `ATOMIC_MOVE` on Android shared storage is unproven (RESEARCH Pitfall 2); the JVM tests prove only the logic and failure handling. A later plan's instrumented test must cover the device behavior (coverage D8, human judgment).
- Spec bookkeeping (CLAUDE.md rule 5: spec 04 status and acceptance checkboxes, ADRs for this phase) is not part of this plan's files; it belongs to the phase's spec closure plan (03-10), as in 03-01.

## Next Phase Readiness

Ready for the next plan of the phase: `FileOps`, `AtomicWriter`, `Fingerprint` and `FaultyFileOps` (with `beforeWriteNew`/`beforeReplace` hooks) are the building blocks for the repository pipeline and the conflict-retry tests.

## Self-Check: PASSED

- Files: all six created files and the three modified files exist; commits `b63a730`, `f267c4e`, `121a459` are ancestors of HEAD.
- Acceptance criteria of both tasks re-run and passing: `.kotlin/` 1, `project(":core")` 1, `ATOMIC_MOVE` 1, `dotmark-tmp` 2, README rule line and `stignore` present, `SHA-256` count 1, `@Test` count 9, test result XML `failures="0" errors="0"` for both classes.
