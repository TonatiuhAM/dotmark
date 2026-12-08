---
phase: 05-inner-screen
plan: 13
subsystem: ui
tags: [compose, recents, accessibility, tdd, c-02, adr-209]

requires:
  - phase: 05-inner-screen
    provides: "RecentFileRow shared by the settings and the left panel (05-07); ADR-209 and the spec wording for recents by name (05-11, 05-12)"
provides:
  - "recentLabels(paths): pure display label of each listed recent (name, folders added only where names repeat)"
  - "RecentFileRow with a required label; TalkBack reads the full path, Quitar keeps it"
  - "Settings and left panel recents list shown by file name"
affects: [05-10 verification of the spec 15 section 7 recents criterion, 05-14, 05-15, 05-16, 05-17]

actuals:
  tokens: 14000
  tasks: 2
  commits: 4
plan_head_before: 707e85d737a4e20b9841efdb0705f88fd8b1d10b
plan_head_after: 066848642c1f9fbebf7b0f8f36f8ff620ddb0568

tech-stack:
  added: []
  patterns:
    - "Derived label, stored identity: the shown text comes from recentLabels, while tags, taps, Quitar and the content description keep the full stored path"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/RecentNames.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/RecentNamesTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/RecentFileRow.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt

key-decisions:
  - "Empty path segments (from //) are not counted as folders, so /a/j.md and /a//j.md tie at every folder depth and end up showing their full paths as stored"
  - "In NavPane the labels are computed inside the LazyListScope builder (no remember available there); the cost is a single pass over at most five paths"

patterns-established:
  - "Labels are computed over the listed recents only (take(MAX_LISTED_RECENTS)), so a sixth, unlisted recent never renames a listed one (R6)"

requirements-completed: [LAY-04, SET-02]

coverage:
  - id: D1
    description: "recentLabels gives the file name with extension, adds parent folders (same depth per group) only where listed names repeat, and falls back to the full stored path"
    requirement: SET-02
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/RecentNamesTest.kt (12 tests)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Settings recents show the name (folder only for repeated names); the active path line keeps the full path; TalkBack reads the full path; Quitar keeps the full path; the tap opens the exact stored path"
    requirement: SET-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt#theRecentsShowTheFileNameAndOnlyRepeatedNamesShowTheirFolderAndTheActivePathKeepsTheFullPath"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt#aRecentRowIsReadByTalkBackAsItsFullPathAndAnUnavailableOnesQuitarStaysQuitarWithTheFullPath"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt#tappingTheRowLabelledWithAFileNameOpensItsExactStoredPath"
        status: pass
    human_judgment: false
  - id: D3
    description: "Left panel recents show the name (folder for repeated names, computed over the five listed), long names stay one line with a middle ellipsis in a 48 dp row inside the 234 dp pane"
    requirement: LAY-04
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt (everyRecentShowsOnlyItsFileName..., listedRecentsWithTheSameName..., anUnavailableRecentShowsItsName..., theLabelsAreComputedOverTheFiveListedRecentsOnly, twoFilesWithTheSameNameAreToldApart..., theActiveFileRowShowsOnlyItsName, aRecentRowWithALongFileName...)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Real look of the shortened recents at 234 dp on the device (glyph widths, ellipsis position)"
    verification: []
    human_judgment: true
    rationale: "Robolectric measures glyphs about one pixel wide, so the real wrap and ellipsis are only checkable on the device (plan 05-10 and the visual polish phase)"

duration: 28min
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 13: Recents by file name Summary

**Recents in the settings and the left panel show only the file name (parent folder added only where listed names repeat) via a pure, JVM-tested `recentLabels`, while TalkBack, "Quitar" and the tap keep using the full stored path (C-02, ADR-209).**

## Performance

- **Duration:** about 28 min
- **Tasks:** 2 (both TDD, RED then GREEN)
- **Files modified:** 7 (2 created, 5 modified)

## Accomplishments

- `recentLabels(paths)` in `domain/RecentNames.kt`: name with extension; groups of equal names get one shared folder depth, the smallest at which all their labels differ; a path with too few folders, or a group that no depth separates, shows the full path as stored. Pure Kotlin, no Android imports, 12 JVM tests.
- `RecentFileRow` takes a required `label`; the visible text is the label (one line, middle ellipsis, colors unchanged) and carries `contentDescription = recent.path`; "Quitar" still reads "Quitar <full path>"; row tags, click target and selection are untouched.
- Settings `FileSection` and `NavPane.recentsSection` compute the labels over the listed (max five, unavailable included) recents. The settings "Archivo activo" path line and `StateCard.kt` keep the full path (unchanged, verified against `a6e1c1f`).

## TDD record

- **RED (task 1):** `RecentNamesTest` with a stub `recentLabels` that returns the paths unchanged, so the planned assertions fail (8 of 12 failed on `assertEquals` of the expected labels; the 4 that pass are the cases the identity stub satisfies: empty list, unique-labels invariant, no-slash name, and the two-path full-path tie). Semantic assessment: the target tests executed and failed on the planned assertion for the intended reason, with no compile, load or fixture failure. The formal `gsd check tdd-red-evidence` classifier was not run (no JUnit-record tooling for this Gradle layout); the evidence is the Gradle console output of the run. Commit `e5ceb98`.
- **GREEN (task 1):** `recentLabels` implemented, 12 of 12 pass. Commit `16980e1`.
- **RED (task 2):** 9 new UI tests plus the edited long-name test; 10 failed on label, content-description and tap assertions. Commit `9580a50`.
- **GREEN (task 2):** `RecentFileRow`, `SettingsScreen`, `NavPane` wired; all pass. Commit `0668486`.
- No REFACTOR commit (nothing to clean up).

## Task Commits

1. **Task 1 RED:** `e5ceb98` (test)
2. **Task 1 GREEN:** `16980e1` (feat)
3. **Task 2 RED:** `9580a50` (test)
4. **Task 2 GREEN:** `0668486` (feat)

## Files Created/Modified

- `app/src/main/java/dev/tonatiuham/dotmark/domain/RecentNames.kt` - the naming rule
- `app/src/test/java/dev/tonatiuham/dotmark/domain/RecentNamesTest.kt` - JVM proof of the rule
- `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/RecentFileRow.kt` - label parameter, full-path content description, KDoc per ADR-209
- `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt` - FileSection computes and passes the labels
- `app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt` - recentsSection computes and passes the labels (`itemsIndexed`)
- `app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt` - three tests: labels, TalkBack/Quitar, tap by label
- `app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt` - `launch` gains `secondName`; seven new tests; the long-path test now uses a 120-character file name

## Decisions Made

- Empty path segments do not count as folders (so `/a/j.md` and `/a//j.md` show their full paths, as the plan's behavior list requires). No new ADR: this is an implementation reading of the "no depth tells them apart" rule already in the plan and ADR-209.
- Spec 15 section 7's recents criterion (added by plan 05-12) is left unticked: the plan says plan 05-10 ticks it, and its named tests are now green.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] RED commit carries a stub `RecentNames.kt`**
- **Found during:** Task 1
- **Issue:** a test that names a symbol that does not exist is a compile failure, which is not a valid RED (tdd.md, INVALID_RED `build_failure`).
- **Fix:** the RED commit includes an identity stub of `recentLabels`; the GREEN commit replaces it with the real rule.
- **Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/domain/RecentNames.kt`
- **Committed in:** `e5ceb98` (stub), `16980e1` (real)

**2. [Rule 1 - Bug in own test] First draft of the long-name test used a 115-character name**
- **Found during:** Task 2 RED
- **Fix:** replaced with `"n".repeat(117) + ".md"` (120 characters) before the RED commit.

---

**Total deviations:** 2 auto-fixed (1 blocking-process, 1 own-test slip). **Impact on plan:** none on behavior or scope.

## Issues Encountered

None.

## Known Stubs

None. (The RED stub of `recentLabels` was replaced in the GREEN commit.)

## Threat Flags

None. T-05-27 is mitigated: `recentLabels` never gives two listed recents the same label, row tags and taps stay keyed by the full path, and tests tap a labelled row and assert the exact path opened.

## Test results

`./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` is green: 1095 tests, 0 failures, 0 skipped (baseline 1074; 21 new).

## Next Phase Readiness

Plan 05-14 can proceed. Plan 05-10 can tick the spec 15 section 7 recents criterion with the named passing tests above; the real look at 234 dp still needs the on-device check.

---
*Phase: 05-inner-screen*
*Completed: 2026-12-08*

## Self-Check: PASSED

- FOUND: RecentNames.kt, RecentNamesTest.kt, 05-13-SUMMARY.md
- FOUND commits: e5ceb98, 16980e1, 9580a50, 0668486 (ancestors of HEAD)
