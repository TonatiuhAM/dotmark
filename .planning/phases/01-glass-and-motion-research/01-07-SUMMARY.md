---
phase: 01-glass-and-motion-research
plan: 07
subsystem: design-tokens
tags: [approval, adr, spec-01, spike-removal, galaxy-z-fold-8]

requires:
  - phase: 01-glass-and-motion-research
    provides: "five Propuesto token groups in spec 01 and glass-motion.md section 8 (01-06)"
provides:
  - "ADR-103 to ADR-107 in .spec/decisions.md, one per approved token group (D-19)"
  - "spec 01: five groups 'Aprobado (ADR-NNN, 2026-12-02)', section 11 research box ticked, section 12 closed, section 13 Estado and date updated"
  - "glass-motion.md Aprobado; README index row for research/glass-motion.md and nothing pending"
  - "spike-glass/ deleted, settings.gradle.kts and gradle/libs.versions.toml back to pre-phase hashes, :app:assembleDebug green"
  - "open question on R8 packageScope in the app release build (spec 02 section 10)"
affects: [Phase 4 and Phase 8 token code, spec 02 release build, Fase 0 closure]

actuals:
  tokens: 9000
  tasks: 3
  commits: 3
plan_head_before: 9d6f7b81fd6a04eed54fa87172cec8fce5907b18
plan_head_after: b0083abb10dd00825796cdc6e74ec7bfbc2e6c14

tech-stack:
  added: []
  patterns: ["one ADR per token group, numbered from the highest existing ADR plus one", "spec 01 integrity hash 778b36d4... and decisions.md prefix hash checked before and after every edit"]

key-files:
  created: []
  modified: [.spec/decisions.md, .spec/01-design.md, .spec/research/glass-motion.md, .spec/README.md, .spec/02-architecture.md, settings.gradle.kts, gradle/libs.versions.toml]

key-decisions:
  - "The user approved all five token groups with 'aprobar todo' (2026-12-02): ADR-103 vidrio, ADR-104 espaciado y radios, ADR-105 tipografia, ADR-106 springs y movimiento, ADR-107 hapticos."
  - "spring.reflow stays mapped to spring.bouncy (no sixth token) and spring.snappy stays with no moment, both approved as written."
  - "Open question added to spec 02 section 10: the app release build has the same R8 packageScope block that crashed the spike at startup; app/ untouched."

requirements-completed: [RSRCH-02]

coverage:
  - id: D1
    description: "Five token groups approved by the user, each with its ADR (103 to 107) and an 'Aprobado (ADR-NNN, 2026-12-02)' status line in spec 01; decisions.md lines 1 to 384 unchanged; spec 01 integrity hash unchanged"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "plan 01-07 Task 2 verify command (rc 0)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Spec bookkeeping closed (section 11 box, section 12, section 13, research Estado, README row and pending note) and spike removed from repo and build files; app builds"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "plan 01-07 Task 3 verify command (all tests, then JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :app:assembleDebug BUILD SUCCESSFUL)"
        status: pass
    human_judgment: false
  - id: D3
    description: "Spike app uninstalled from the phone"
    requirement: RSRCH-02
    verification: []
    human_judgment: true
    rationale: "adb reported no device and the orchestrator said not to uninstall; the user must remove the app 'dotmark spike' by hand."

duration: 3min
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 07: Token approval, spec closure and spike removal Summary

**The user approved all five token groups ("aprobar todo"), each recorded as ADR-103 to ADR-107; spec 01, glass-motion.md and the README are closed for Fase 0, the spike-glass module and its Haze catalog lines are gone (build files back to pre-phase hashes) and `:app:assembleDebug` still builds with no design values in `app/`.**

## Performance

- **Duration:** about 3 min of active execution (the Task 1 decision happened with the orchestrator before this run)
- **Started:** 2026-12-02T16:59:39Z
- **Completed:** 2026-12-02T17:01:49Z (SUMMARY write time)
- **Tasks:** 3 (Task 1 decision checkpoint resolved by the orchestrator; Tasks 2 and 3 auto)
- **Files modified:** 7 edited, 13 deleted

## User verdict (Task 1, T-01-11)

Reply verbatim, 2026-12-02: **"aprobar todo"**.

The orchestrator showed the five groups in Spanish with origin markers (user pick, measurement, agent proposal), the section 6.5 costs and the native recommendation, every "Para la aprobación" item from 01-06, the "bouncy" wording (spring.bouncy = ζ 0,70, not 0,85) and the RSRCH-02 assumption question. The options were "aprobar todo", "parar" or a verdict per group; none was pre-selected.

| Group | Verdict | ADR |
|---|---|---|
| Vidrio (01 section 3.1) | aprobado (via "aprobar todo") | ADR-103 |
| Espaciado y radios (01 section 6) | aprobado (via "aprobar todo") | ADR-104 |
| Tipografía (01 section 5) | aprobado (via "aprobar todo") | ADR-105 |
| Springs y movimiento (01 section 8) | aprobado (via "aprobar todo") | ADR-106 |
| Hápticos (01 section 8) | aprobado (via "aprobar todo") | ADR-107 |

Consequences of "aprobar todo", taken as written: `spring.reflow` maps to `spring.bouncy` (the user's ζ 0,75 · 246,7 pick does not become a token) and `spring.snappy` stays with no moment. The revise-and-repeat loop of Task 2 ran zero times.

**Flagged assumption (RSRCH-02 edge: partial or interrupted approval):** no respondido explícitamente; el usuario aprobó todo. It is not recorded as confirmed. In this run the approval was complete, so the per-group status lines and the interruption path were not exercised.

## Accomplishments

- ADR-103 to ADR-107 appended under `## Tokens de diseño de la fase 0 (2026-12-02, ...)`; lines 1 to 384 of decisions.md hash to `f13f0c61...` as before.
- Spec 01: five status lines `Aprobado (ADR-NNN, 2026-12-02)`; section 11 box `- [x]`; section 12 reads `- Ninguna por ahora.`; section 13 Estado lists the five approved groups with ADR-103 to ADR-107 (date 2026-12-02). Integrity hash still `778b36d4899c0ab0c94b7e3b7e9f4f29a046775726c4eca7a96f782ab92877e4`.
- Comparison of every token value in spec 01 and glass-motion.md section 8 (script over the first two table columns): 41 tokens each, 0 differences.
- glass-motion.md Estado `Aprobado`; README index row added after `references.md`, "Pendiente de crear" now `- Nada pendiente por ahora.`
- Spike removed: `git rm -r spike-glass` (13 tracked files), ignored `build/` and `out/` deleted, `include(":spike-glass")`, `haze`, `haze` library and `androidx-compose-foundation` lines removed (nothing under `app/` uses `libs.androidx.compose.foundation`).
- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :app:assembleDebug`: BUILD SUCCESSFUL. The grep for spike or token symbols under `app/src` and `app/build.gradle.kts` finds nothing (RSRCH-02).

## Task Commits

1. **Task 1: five-group verdict** - no commit (decision resolved by the orchestrator, reply quoted above)
2. **Task 2: ADRs and approved status lines** - `e3bbd10` (docs)
3. **Task 3: spec bookkeeping and spike deletion** - `9f650c0` (chore)
4. **Open question on R8 packageScope (orchestrator instruction)** - `b0083ab` (docs)

**Plan metadata:** committed after this SUMMARY (docs: complete plan)

## Files Created/Modified

- `.spec/decisions.md` - section and ADR-103 to ADR-107
- `.spec/01-design.md` - five Aprobado lines, spring.bouncy row, section 11/12/13
- `.spec/research/glass-motion.md` - spring.bouncy row wording, Estado Aprobado
- `.spec/README.md` - index row, pending note
- `.spec/02-architecture.md` - open question in section 10, date 2026-12-02
- `settings.gradle.kts`, `gradle/libs.versions.toml` - spike lines removed (hashes equal pre-phase)
- Deleted: all 13 files under `spike-glass/`

## Decisions Made

ADR-103 to ADR-107 (see table). No other decision; the ADRs record the "bouncy" clarification (ζ 0,70 below 0,85, overshoot larger than D-07's wording), the reflow mapping and the unused `spring.snappy`.

## Deviations from Plan

**1. [Rule 1 - Bug] Stale "decidir en la aprobación" wording in the spring.bouncy row**
- **Found during:** Task 2
- **Issue:** after the user approved the reflow mapping, the Motivo cell of `spring.bouncy` (spec 01 section 8 and research section 8.4) still said "decidir en la aprobación", which would leave a resolved open point written as open (CLAUDE.md rule 5).
- **Fix:** replaced with "el usuario aprobó (ADR-106) mantener esa recolocación en este token" (same idea in the research row). Token values untouched; the text lies in the hash-excluded token regions.
- **Files modified:** `.spec/01-design.md`, `.spec/research/glass-motion.md`
- **Committed in:** `e3bbd10`

**2. [Rule 3 - Blocking] settings.gradle.kts hash differed after removing the include line**
- **Found during:** Task 3 verify
- **Issue:** deleting the include line left a trailing blank line, so the hash was `62ca62a0...`, not `98332a39...`.
- **Fix:** restored the file from the baseline commit `3abccd1` (its hash is the plan's pre-phase value); `gradle/libs.versions.toml` matched without help.
- **Committed in:** `9f650c0`

**3. [Orchestrator instruction, CLAUDE.md rule 6] Open question for R8 `packageScope` in the app release build**
- **Found during:** pre-execution review by the orchestrator
- **Issue:** `app/build.gradle.kts` release has `optimization { packageScope = ... }`, the same block that crashed the spike at startup (`IllegalAccessError`, commit b0a47ea).
- **Fix:** `app/` not touched; added as an open question in `.spec/02-architecture.md` section 10 (spec for the stack and build) and moved its date to 2026-12-02. Committed separately.
- **Committed in:** `b0083ab`

**Total deviations:** 3 (1 bug, 1 blocking, 1 orchestrator-directed). **Impact:** none on token values or scope.

## Issues Encountered

- No phone was connected (`adb get-state`: no devices/emulators), so the spike app could not be uninstalled; the orchestrator also said not to do it. See "User Setup Required".
- The evidence copies `spike-glass/out/picks.txt` and `picks-logcat.txt` (gitignored) were deleted with the directory as the plan says; their content is in glass-motion.md section 7. The copy on the phone (`/sdcard/Android/data/dev.tonatiuham.dotmark.spike/files/picks.txt`) goes away when the app is uninstalled.

## User Setup Required

**One manual step.** The app "dotmark spike" (`dev.tonatiuham.dotmark.spike`) is still installed on the Z Fold 8. Uninstall it by hand, or with the phone connected run `adb uninstall dev.tonatiuham.dotmark.spike` (this also removes its picks file). Check with `adb shell pm path dev.tonatiuham.dotmark.spike`; it should print nothing.

## Open question for the user

Spec 02 section 10 now asks whether to test the app's `release` build on the device and keep, change or remove `packageScope`. Not blocking Fase 0; it blocks the first `release` of the app.

## Known Stubs

None.

## Threat Flags

None. T-01-11: ADRs only for the verdict "aprobar todo" quoted above. T-01-20: spec 01 and decisions.md hashes checked. T-01-07: spike gone from repo and build files; the phone copy is the manual step above.

## Next Phase Readiness

Phase 1 plans are complete (7 of 7). Fase 0 closes in the specs (box ticked, Estado and date updated); Phases 4 and 8 can use the approved tokens. Pending outside this plan: uninstall the spike from the phone and the R8 `packageScope` question.

## Self-Check: PASSED

- Plan 01-07 Task 2 verify rc 0 and Task 3 verify rc 0 (plus `:app:assembleDebug` BUILD SUCCESSFUL).
- `.spec/decisions.md` lines 1 to 384 hash `f13f0c61608f64fd7b4ff68f3979e159cbaaa35c32b94be68476b4ab02bdaf6d`; spec 01 hash `778b36d4899c0ab0c94b7e3b7e9f4f29a046775726c4eca7a96f782ab92877e4`; settings and catalog hashes equal pre-phase values; `spike-glass` does not exist.
- Commits `e3bbd10`, `9f650c0` and `b0083ab` are on HEAD's history (`git rev-list --count 9d6f7b8..HEAD` = 3).

---
*Phase: 01-glass-and-motion-research*
*Completed: 2026-12-02*
