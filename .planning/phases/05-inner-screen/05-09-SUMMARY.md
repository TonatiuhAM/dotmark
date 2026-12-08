---
phase: 05-inner-screen
plan: 09
subsystem: device-verification
tags: [instrumented-test, z-fold, framestats, frame-budget, r8, glass, two-pane, human-check]

requires:
  - phase: 05-inner-screen
    provides: "Two-pane inner screen, left panel with the calendar (05-15), rail inside the panel (05-17), continuity (05-08), ADR-103 glass tokens"
provides:
  - "InnerScreenInstrumentedTest: 5 device tests of the inner screen, passing on the final build (portrait)"
  - "measure-frames.sh: the glass-motion 6.2 framestats procedure, driven by adb input swipe"
  - "12 measured runs of the final two-pane screen (release build, R8 over the whole APK) with the comparison against ADR-103"
  - "Three human-check blocks (fold/unfold continuity, thumb reach, frame-budget decision) for the end-of-phase UAT"
affects: [05-10 close-out of the specs (criteria, validation map), end-of-phase UAT]

plan_head_before: 5c2b8ec859c5d3b69bd62aa156d1fbec49ae711d
plan_head_after: 6b6f343b579b95202b1636cda595d176cf6ad866
actuals:
  tokens: 3800
  tasks: 2
  commits: 2

tech-stack:
  added: []
  patterns:
    - "Device frame measurement without touching the repo build: a Gradle init script outside the repo drops the release packageScope for one assembleRelease"
    - "The panel rail corner is excluded from adb swipe regions; the display rate is proven per run through the median FrameInterval"

key-files:
  created:
    - .planning/phases/05-inner-screen/measure-frames.sh
  modified:
    - app/src/androidTest/java/dev/tonatiuham/dotmark/ui/InnerScreenInstrumentedTest.kt

key-decisions:
  - "The release APK built with the repo's packageScope closes at start (IllegalAccessError, glass-motion 6.2). The user chose A1: a measurement-only init script outside the repo removes the package scope (R8 over the whole APK, the same build the ADR-103 baseline was measured on). app/build.gradle.kts is untouched; the spec 02 R8 item stays open"
  - "No glass change, no blur change, no backend switch because of the numbers (A5): they are put in front of the user"

requirements-completed: [LAY-04, LAY-05, LAY-06, SC-06, SC-07]

coverage:
  - id: D1
    description: "Device end-to-end test of the inner screen: the unfolded window is two panes (window at least 600 dp both ways), a panel tap on Terminadas, a day from the calendar and the circle of its first task changing only that line, a tag chip filter, and the mirrored left-handed layout, all inside a private dotmark-instrumented directory"
    requirement: "LAY-04"
    verification:
      - kind: automated_ui
        ref: "adb shell am instrument -w -e class dev.tonatiuham.dotmark.ui.InnerScreenInstrumentedTest (OK (5 tests), portrait, final build)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Frame cost of the two-pane glass on the real file (12 runs, content list and left panel, portrait and landscape) against the ADR-103 baseline of 8.8 ms"
    requirement: "LAY-04"
    verification:
      - kind: other
        ref: "bash .planning/phases/05-inner-screen/measure-frames.sh (frames at least 2358 per run, p90 8.9 to 10.9 ms)"
        status: pass
    human_judgment: true
    rationale: "Every p90 is above the recorded baseline (by 0.1 to 2.1 ms); whether that is acceptable is the user's decision (CONTEXT A5)"
  - id: D3
    description: "Fold and unfold keep the screen, scroll, selection, filter and open sheet; a swipe held while folding writes nothing"
    requirement: "SC-06"
    verification: []
    human_judgment: true
    rationale: "The physical hinge and Activity recreation cannot be driven from the JVM tests"
  - id: D4
    description: "+, the rail, and the ritual's Migrar and Cancelar are reachable with the thumb of the holding hand in both handednesses on both screens"
    requirement: "SC-07"
    verification: []
    human_judgment: true
    rationale: "Thumb reach is an ergonomic judgment on the real device"

duration: not measured (resumed across several runs; device checkpoints for the user in between)
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 09: Z Fold device run Summary

**The inner screen passes its 5 device tests on the final build, and the release build (R8 over the whole APK through an init script outside the repo) measured at p90 8.9 to 10.9 ms across 12 runs: above the ADR-103 baseline of 8.8 ms in all 12 runs, which is put in front of the user (A5) with the glass untouched.**

## Performance

- **Tasks:** 2 (both device tasks, plan not autonomous)
- **Files:** 1 created (measure-frames.sh), 1 from the earlier Task 1 run (InnerScreenInstrumentedTest.kt)
- **Device:** SM-F971B (Z Fold), Android 17, unfolded, battery saver off (`low_power` 0), Thermal Status 0, display 120 Hz while scrolling (median `FrameInterval` 8.33 ms in all 12 runs)

## Accomplishments

### Task 1: InnerScreenInstrumentedTest on the final build

- The test was committed earlier (d1e8fce) and passed on the old build. After plans 05-11..05-17 (calendar, rail inside the panel, hide on scroll) it was re-run unchanged on the final build: the full verify command exited 0 (unit suite 1166 tests up to date, `:app:assembleDebug`, `:app:installDebug`, `:app:installDebugAndroidTest`) and `am instrument` printed `OK (5 tests)` in portrait (window 1848x2448 px, two panes).
- No fix was needed: the `navDay:` tags of the calendar cells and the panel reveal worked as is.
- Data safety: the tests build their own preferences store (a unique file in the cache directory) and write only inside `InstrumentedFiles.newDir()`. Before and after the run the app's active file and recents were identical and the journal copy on the phone was unchanged (28874 bytes, mtime 2026-12-07 23:19). No `dotmark-instrumented-*` directory was left behind.
- Not run: the same tests in landscape. Two panes in both orientations of the inner screen follow from the same window classification and are covered by the human check below.

### Task 2: frame budget of the two-pane glass (assumption A5)

**Script.** `measure-frames.sh <package> <label> <x> <top-y> <bottom-y>` swipes up and down inside the region with `adb shell input swipe` (an on-device loop), resets gfxinfo after a 3 s warm-up, reads `dumpsys gfxinfo <pkg> framestats` about every 0.5 s for 20 s, parses the PROFILEDATA blocks by header name, keeps `Flags` 0, deduplicates by `IntendedVsync`, and prints `frames`, `p50`, `p90`, `p95`, `over_8_33` (percent of frames above one 120 Hz vsync) and `interval_ms` (median `FrameInterval`). Frame time is `FrameCompleted - IntendedVsync`. **Difference from glass-motion 6.2:** the scroll is driven by `adb input`, not by the spike's in-app scroll, and the app measured is the real app, not the spike, so the numbers are comparable with ADR-103 as an order of magnitude and by the same frame-time definition, not as an arm-for-arm replication.

**Build.** `:app:assembleRelease` with the repo's `packageScope` produces an APK that closes at start with the glass-motion 6.2 `IllegalAccessError` (`Class kotlin.sequences.d extended by class ca1 is inaccessible`), as the plan anticipated, and the plan said to stop. The user decided on A1: a Gradle init script outside the repo (not committed, not in `~/.gradle/init.d`) that removes the package scope for this one build, which gives R8 over the whole APK, the same build the ADR-103 baseline numbers come from. Spec 02's release R8 criterion stays open and `app/build.gradle.kts` was not changed.

Init script, `/home/tona/.config/claude/jobs/89ef0cbb/tmp/no-package-scope.init.gradle`:

```groovy
// Measurement-only (plan 05-09 Task 2): R8 over the whole APK, as in glass-motion 6.2. Not part of the repo.
allprojects {
    afterEvaluate { p ->
        def android = p.extensions.findByName("android")
        if (android != null && android.metaClass.respondsTo(android, "getBuildTypes")) {
            def opt = android.buildTypes.getByName("release").optimization
            opt.packageScope.unset()
            println "init script: release optimization.packageScope cleared in " + p.path
        }
    }
}
```

A first version that set the scope to an empty set failed in AGP ("optimization.packageScope is an empty set, at least one package must be specified"); `unset()` is what works. Command line:

```
JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew -I /home/tona/.config/claude/jobs/89ef0cbb/tmp/no-package-scope.init.gradle :app:assembleRelease -Pandroid.injected.signing.store.file=$HOME/.android/debug.keystore -Pandroid.injected.signing.store.password=android -Pandroid.injected.signing.key.alias=androiddebugkey -Pandroid.injected.signing.key.password=android
adb install -r app/build/outputs/apk/release/app-release.apk
```

The release APK is signed with the local debug keystore, so `adb install -r` kept the app's data (active file, recents). The app launched on Pendientes with the journal copy. After the runs the debug build was reinstalled with `:app:installDebug` (same key, data kept).

**Conditions.** Unfolded Z Fold, battery saver off, Thermal Status 0, display "Adaptable" at 120 Hz while moving (`interval_ms` 8.33 in every run), a copy of the journal outside Syncthing open on Pendientes (never the synced file, never `fixtures/private/`), 3 runs per surface and orientation, 30 s rest between runs. The user rotated the phone by hand between the portrait and the landscape runs.

**Swipe regions** (px, clear of the panel rail corner and of "+"): portrait (window 1848x2448): content list x 1200, y 500..2000; panel x 450, y 300..1700 (rail at x 63..189, y 1839..2217). Landscape (window 2448x1848, panel about 816 px wide): content list x 1600, y 450..1700; panel x 450, y 250..1150 (rail at x 63..189, y 1239..1617). "+" at about x 1659..1806, y 2091..2238 in portrait and x 2259..2406, y 1491..1638 in landscape.

**Results.** ADR-103 baseline: inner screen, native backend, defaults, p90 **8.8 ms** (budget 8.33 ms at 120 Hz).

| # | Surface | Orientation | frames | p50 ms | p90 ms | p95 ms | % over 8.33 ms |
|---|---|---|---|---|---|---|---|
| 1 | content list | portrait | 2386 | 9.4 | 10.9 | 11.3 | 71.9 |
| 2 | content list | portrait | 2358 | 9.3 | 10.7 | 11.1 | 72.2 |
| 3 | content list | portrait | 2359 | 9.3 | 10.6 | 11.0 | 71.4 |
| 4 | left panel | portrait | 2368 | 9.0 | 10.2 | 10.4 | 66.0 |
| 5 | left panel | portrait | 2396 | 9.0 | 10.1 | 10.4 | 67.2 |
| 6 | left panel | portrait | 2395 | 9.0 | 10.0 | 10.3 | 65.6 |
| 7 | content list | landscape | 2382 | 9.0 | 10.5 | 10.8 | 61.2 |
| 8 | content list | landscape | 2386 | 9.4 | 10.6 | 10.9 | 75.1 |
| 9 | content list | landscape | 2362 | 9.4 | 10.7 | 11.0 | 72.9 |
| 10 | left panel | landscape | 2384 | 5.8 | 8.9 | 9.4 | 12.8 |
| 11 | left panel | landscape | 2366 | 8.9 | 9.8 | 10.1 | 66.6 |
| 12 | left panel | landscape | 2392 | 9.0 | 9.9 | 10.2 | 70.4 |

Mean p90 by group: content portrait 10.7, content landscape 10.6, panel portrait 10.1, panel landscape 9.5 (run 10 is an outlier, 8.9 with only 12.8% over budget; runs 11 and 12 are 9.8 and 9.9). Every run kept at least 2358 deduplicated frames in 20 s (the 1000-frame gate holds, also with the shorter calendar panel), and `interval_ms` was 8.33 in all 12. Raw lines: `/home/tona/.config/claude/jobs/89ef0cbb/tmp/05-09-portrait-runs.txt` and `05-09-landscape-runs.txt` (not in the repo).

**Reading.** All 12 runs have a p90 above the 8.8 ms baseline (by 1.7 to 2.1 ms in the 6 content runs, 1.0 to 1.4 ms in 5 of the 6 panel runs, 0.1 ms in run 10), and 61% to 75% of frames are over the 8.33 ms budget in all runs but run 10. The content list costs about 0.6 ms more than the panel at p90. The glass was not removed or reduced, the blur radius was not changed and the backend was not switched (A5). The numbers are not a like-for-like replay of the spike: the content list and the real file are heavier than the spike's scroll list, the scroll is driven by adb input, and the baseline arm had no calendar, rail or hide spring. Where the extra cost comes from was not isolated (that needs Perfetto, which was not run).

**Question for the user (A5).** The two-pane inner screen at 120 Hz costs a p90 of about 10 ms in the content list and about 9.5 to 10 ms in the panel, above the 8.33 ms budget and above ADR-103's 8.8 ms inner baseline. Do you accept this as it is, ask for a profiling pass (Perfetto) before the visual polish phase, or decide on a change to the glass or to the content list cost? Nothing was changed meanwhile.

## Human checks (harvested into the end-of-phase UAT)

**HC-1 Fold and unfold continuity (Task 1).** *Test:* install the debug build. Copy your journal to a folder outside Syncthing (never the synced live file) and open the copy. Unfolded in landscape and then in portrait, look at the left panel (Pantallas, Tags, Fechas as a calendar, Archivos recientes) and the content. Then, with the phone unfolded: scroll Pendientes to the middle, filter it by a tag from the panel, fold, check, unfold; open a day from the calendar, fold, check, unfold; open the composer and type text, fold, check, unfold; start the ritual, fold, check, unfold; start a swipe on a row and fold while holding it. Optionally try `adb shell cmd device_state state <n>` to fold by command. *Expected:* two panes in both orientations of the inner screen and one pane on the outer screen; in portrait (about 234 dp panel) "Ritual de migración" wraps to two lines with the check at the end and paths keep one line with the middle ellipsis; after each fold or unfold the same screen, scroll position, panel selection, filter and open sheet (with its text) are there; folded, the day view and the sheet fill the width; the ritual shows the same card; the swipe is cancelled and nothing is written (the copy is unchanged). *Why human:* the physical hinge and Activity recreation cannot be driven from the JVM tests.

**HC-2 Thumb reach (Task 1).** *Test:* holding the phone in the right hand (Modo zurdo off) and then in the left hand (Modo zurdo on in Configuración), on the outer screen and on the unfolded inner screen, tap "+", the three rail buttons (on the inner screen they are at the panel's outer bottom corner), open the screens menu, and in the ritual tap Migrar and Cancelar, using only the thumb of the holding hand. *Expected:* every control is reachable without changing grip; in left-handed mode the menu opens from the left on the outer screen and from the rail's corner on the inner screen, the inner panes are mirrored (content left), the ritual buttons read Migrar, Cancelar, Hecha from the left and "Salir" is at the top right; sheets and the undo notice stay where they are and swipes keep their directions. *Why human:* thumb reach is an ergonomic judgment (SC-07).

**HC-3 Frame budget decision (Task 2).** *Test:* read the 12-run table above and compare each p90 with ADR-103's 8.8 ms. *Expected:* you decide whether the excess is acceptable or what to do about it; the glass of the panel is unchanged unless you decide otherwise. *Why human:* whether a frame cost above the recorded baseline is acceptable is the user's decision (CONTEXT A5).

## Task Commits

1. **Task 1: InnerScreenInstrumentedTest** - `d1e8fce` (test), compiled earlier; re-run on the final build with no change (this run)
2. **Task 2: measure-frames.sh** - `6b6f343` (chore)

**Plan metadata:** the docs commit that adds this SUMMARY, STATE.md and ROADMAP.md.

## Deviations from Plan

None to the plan's tasks. Notes:

- **Release build.** The plan expected the packageScope crash and said to stop and report; the user's decision (A1) was applied as described above, with no repo file touched. Not an auto-fix.
- **Plan head.** `plan_head_before` is the parent of the first plan commit (d1e8fce); plans 05-11 to 05-17 landed on the branch between Task 1 and Task 2, so `git rev-list ${plan_head_before}..HEAD` would count their commits too. The two commits of this plan are d1e8fce and 6b6f343.
- **Requirements.** `requirements-completed` copies the plan's list as the template requires, but `requirements.mark-complete` was not run: the dispatch rule keeps LAY-04/05/06 and SC-06/07 open until plan 05-10 ticks them.

## Issues Encountered

- The release APK with the repo's `packageScope` crashes at launch (see Task 2). Still open in spec 02, outside this plan.
- The landscape left-panel run 10 behaves differently from the other panel runs (p50 5.8 ms, 12.8% over budget). Not investigated; it is kept in the table.

## Known Stubs

None.

## Threat Flags

None. T-05-21 is mitigated: the tests wrote only inside their own directory and the human checks and the measurement used a copy of the journal outside Syncthing (the app's active file was `Documents/bullet-journal.md`, which was unchanged by every run). T-05-22: only status lines and timings were printed.

## Self-Check: PASSED

- `measure-frames.sh` exists and contains `IntendedVsync`; 6b6f343 and d1e8fce are on the branch.
- `grep -c '@Test'` of InnerScreenInstrumentedTest is 5 and it uses `InstrumentedFiles.newDir()`.
- `/tmp/inner.txt` ends with `OK (5 tests)`; the 12 runs list frames, p50, p90, p95 and percent over 8.33 ms.
- The debug build is installed again and the app's preferences and the journal copy are intact.
