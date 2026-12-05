---
phase: 04-outer-screen-app
plan: 12
subsystem: ui
tags: [compose, lists, banners, recent-done, empty-states, settings, robolectric, availableTags]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-06 Projections, FormatProblems, originalDateLabel; 04-07 PreferencesStore.settings(); 04-08 tagAccent, availableTags; 04-10 TaskRow, NoteRow, TagChip; 04-11 Shell, Screen, AppViewModel screen state
provides:
  - entryRows and recentDoneBlock (LazyListScope extensions, animateItem with spring.bouncy) and emptyStateItem
  - EmptyState per ListScreen, ShowAllButton, Banner, SyncConflictBanner, FormatBanner
  - AppViewModel settings, current (settings-driven ListOptions), recentDone, lastContent, conflictFiles, formatProblems, formatListOpen, openFormatList, closeFormatList, editRow, openEdit, dateLabel, showAll
  - AppRoot rendering the five real lists, the banners and the 2 dp loading bar over the previous rows
  - listBottomPadding and ActionRailHeight (list bottom padding that clears the rail stack)
  - availableTags without tags that appear only on undated entries
affects: [04-13, 04-14, 04-15, 04-16, 04-17, 04-19]

actuals:
  tokens: 11100
  tasks: 3
  commits: 6
plan_head_before: 856333f98e2e38c8236a3fd278c1134fabd1712f
plan_head_after: 306a3cf5fbde52af8989bc2ed0253f3064de3f7b

tech-stack:
  added: []
  patterns:
    - "List content is built by LazyListScope extensions (entryRows, recentDoneBlock, emptyStateItem) so the Shell keeps owning the single LazyColumn"
    - "The banner stack is an overlay measured with onSizeChanged; the list's top content padding is the banner bottom plus space.sm, never less than the status-bar inset"
    - "The root screen is split into AppRoot (state to screen) and the internal EntriesScreen(viewModel, screen, list, recentDone, menuOpen, loading) so the loading-over-previous-rows case is composable without staging a Loading state"
    - "Pure copy helpers (syncConflictBannerText, formatBannerText, emptyHeading, emptyBody) hold the singular/plural and per-screen copy"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EntryList.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EmptyStates.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/ShowAllButton.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/Banner.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ListScreensTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ConflictBannerTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ActionRail.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/AvailableTags.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ShellLayoutTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/TracerEndToEndTest.kt
    - .spec/decisions.md
    - .planning/phases/04-outer-screen-app/04-UI-SPEC.md

key-decisions:
  - "availableTags counts only dated Task and Note entries (ADR-158 a); user-approved fix, own commit"
  - "The list's bottom content padding is rail height + space.sm gap + '+' height + space.lg + navigation-bar inset (ADR-170); user-approved fix, own commit"
  - "The banner stack is an overlay and the list's top padding clears it, so a banner never covers the title or the first row"
  - "Rows are laid out flush (no gap between rows, none before the recent-done block): no spec gives one"

requirements-completed: [VIEW-02, VIEW-03]

coverage:
  - id: D1
    description: "Each entry screen renders its projection with TaskRow or NoteRow: original date under each entry, colored uppercase tag chips, struck-through done rows, keys from EntryRow.key and animateItem with spring.bouncy"
    requirement: "VIEW-02"
    verification:
      - kind: unit
        ref: "ListScreensTest#eachRowShowsItsOriginalDateAndATaggedRowShowsItsChip, #theDateLabelAddsTheYearOnlyWhenItIsNotTheCurrentOne, #aDoneParentWithAPendingChildShowsBothAndTheParentIsStruckThrough"
        status: pass
    human_judgment: true
    rationale: "The insert, delete and move animation and the chip colors are judged on the device in plan 04-19; no test asserts the spring"
  - id: D2
    description: "Pendientes ends with the recent-done block (N from the stored setting, dimmed and struck through) and 'Ver todas', which opens Terminadas; N = 0 or no done task hides both, live"
    requirement: "VIEW-03"
    verification:
      - kind: unit
        ref: "ListScreensTest#aFileWithOnlyDoneTasksShowsTheEmptyPendientesTheRecentBlockAndVerTodasOpensTerminadas, #settingTheRecentDoneCountToZeroHidesTheBlockAndVerTodasWithoutARestart, #theRecentBlockShowsOnlyAsManyDoneTasksAsTheSettingSays"
        status: pass
    human_judgment: false
  - id: D3
    description: "A loaded file with nothing to list shows each screen's empty copy; Pendientes keeps the '+' reachable and still shows the recent-done block"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "ListScreensTest#everyScreenShowsItsEmptyCopyWhenItHasNothingToList, #aFileWithOnlyDoneTasksShowsTheEmptyPendientesTheRecentBlockAndVerTodasOpensTerminadas"
        status: pass
    human_judgment: true
    rationale: "STATE-01 also covers the first-use, permission, not-found and read-error screens of plans 04-02, 04-03 and 04-18, and the write-failure notice of plan 04-13"
  - id: D4
    description: "List content follows 'Mostrar notas en las listas' from the stored settings, live; Notas is not affected by it"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ListScreensTest#notesFollowTheShowNotesSettingLive"
        status: pass
    human_judgment: false
  - id: D5
    description: "A [>] original whose copy is not found is absent from Pendientes and present in Migradas; a done parent with a pending child shows both; an empty-text task keeps a row of at least 48 dp"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ListScreensTest#aMigratedOriginalWithoutACopyIsAbsentFromPendientesAndPresentInMigradas, #aDoneParentWithAPendingChildShowsBothAndTheParentIsStruckThrough, #anEmptyTextTaskKeepsATappableRowOfAtLeast48dp"
        status: pass
    human_judgment: false
  - id: D6
    description: "A note rewritten outside the app updates the Notas list after the debounce, without a restart"
    requirement: "NOTE-01"
    verification:
      - kind: unit
        ref: "ListScreensTest#aNoteRewrittenOutsideTheAppUpdatesTheNotasListAfterTheDebounce"
        status: pass
    human_judgment: false
  - id: D7
    description: "Format banner 'Hay N problemas de formato' (singular for 1) with 'Revisar' that sets formatListOpen; no banner on a clean file"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "ListScreensTest#oneMalformedEntryShowsTheSingularFormatBannerAndRevisarOpensTheList, #threeMalformedEntriesShowThePluralFormatBanner, #aCleanFileShowsNoFormatBanner"
        status: pass
    human_judgment: true
    rationale: "The format-problem list that Revisar opens is rendered by plan 04-14; here only the target flag is set"
  - id: D8
    description: "A .sync-conflict file appearing or disappearing while the app is open updates the banner (singular, plural, removed), ignores another file's conflicts and never covers the title"
    requirement: "SC-04"
    verification:
      - kind: unit
        ref: "ConflictBannerTest (5 tests)"
        status: pass
    human_judgment: true
    rationale: "Long names wrapping inside the banner is a backstop item for the device run (UI-SPEC backstop); SC-04 is shared with plan 04-19"
  - id: D9
    description: "While the file loads, a 2 dp accent progress bar ('Cargando') shows over the previous rows"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "ListScreensTest#theLoadingIndicatorShowsOverThePreviousRows (composes the screen the root renders; see Open questions 1)"
        status: pass
    human_judgment: true
    rationale: "The repository never re-enters Loading after its first read, so the root path that renders the previous rows is unreachable at runtime today"
  - id: D10
    description: "availableTags ignores tags that appear only on undated entries or only on a MalformedEntry; a tag also on a dated entry stays"
    requirement: "TAG-01"
    verification:
      - kind: unit
        ref: "TagFilterTest#aTagOnlyOnUndatedEntriesIsNotListedButOneAlsoOnADatedEntryIs, #aTagOnlyOnAMalformedEntryIsNotListed"
        status: pass
    human_judgment: false
  - id: D11
    description: "The list's bottom padding clears the '+' and the rail above it: the last row ends above the rail"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ShellLayoutTest#theLastRowEndsAboveTheRailAndThePlusSoNeitherCoversIt"
        status: pass
    human_judgment: true
    rationale: "Robolectric has zero insets; the navigation-bar term is checked on the device in plan 04-19"

duration: 12 min
completed: 2026-12-05
---

# Phase 4 Plan 12: Entry lists, banners and recent done Summary

**The five entry screens now render real TaskRow and NoteRow lists with dates and colored chips, per-screen empty states, the recent-done block with "Ver todas", settings-driven options, the format and `.sync-conflict` banners and a 2 dp loading bar over the previous rows, plus two user-approved fixes (undated tags, list padding that clears the rail).**

## Performance

- **Duration:** 12 min (started 2026-12-05T20:00:26Z)
- **Tasks:** 3 plus 2 user-approved fixes
- **Files created:** 6 (4 production, 2 test); 10 modified (see frontmatter)

## Accomplishments

- `AppViewModel` projects with `ListOptions(showNotes = settings.showNotes)` from `preferences.settings()` (live), derives `recentDone` for Pendientes only, keeps `lastContent`, forwards `conflictFiles`, computes `formatProblems` on `Dispatchers.Default`, and holds `formatListOpen` and the `editRow` that plan 04-14 renders.
- `entryRows` and `recentDoneBlock` emit keyed items (`EntryRow.key`, `animateItem` with `spring.bouncy`, reduced motion honoured by `motionSpring`); a note renders as `NoteRow`, everything else as `TaskRow` with `onFix = onBodyClick`. The recent block ends with `ShowAllButton` ("Ver todas", 48 dp) and emits nothing when its projection is empty.
- `EmptyState` carries the UI-SPEC copy per screen; Pendientes adds "Toca + para agregar una." and the recent block stays below it.
- `Banner` (glass `RAIL`, `radius.surface`, `warning` mark, wrapping text, optional 48 dp action), `SyncConflictBanner` (singular or plural, names joined with ", ") and `FormatBanner` ("Hay 1 problema de formato" / "Hay N problemas de formato", action "Revisar" opening the format-list target).
- `AppRoot` renders the Loaded branch through `EntriesScreen`; in Loading it renders `lastContent` under the 2 dp accent bar (without previous content only the bar). `Shell` now measures the banner stack and pads the list's top so banners never cover the title or first row.
- 15 `ListScreensTest` and 5 `ConflictBannerTest` tests; a mutation check (list top padding reverted to the status-bar inset) made the banner-overlap test fail, then the code was restored.

## Task Commits

1. **Fix (user-approved) availableTags undated** `4b49de8` fix(04-12): availableTags excludes tags found only on undated entries. RED first: only the new undated-tag test failed before the change.
2. **Fix (user-approved) list bottom padding** `d927192` fix(04-12): list bottom padding clears the rail stack and the plus button. RED first: last row bottom 392 px against rail top 238 px.
3. **Task 1: ViewModel list state** `3f7b359` feat(04-12): list state in AppViewModel from the stored settings
4. **Task 2: Lists, empty states, banners, loading bar** `681351d` feat(04-12): entry lists, empty states, recent-done block, banners and loading bar
5. **Task 3: List and conflict-banner tests** `d6457a6` test(04-12): add ListScreensTest and ConflictBannerTest
6. **Spec bookkeeping** `306a3cf` docs(04-12): tick delivered acceptance criteria, record ADR-170 and close ADR-158 note

## Verification

- `./gradlew :core:test :app:assembleDebug :app:testDebugUnitTest` (plan-level): exit 0, no failing result file.
- `./gradlew :app:testDebugUnitTest --tests '*ListScreensTest*'`: 15 tests, 0 failures; `--tests '*ConflictBannerTest*'`: 5 tests, 0 failures (plan asked for at least 8 and 3).
- Task 1 and 2 verify commands (`:app:assembleDebug` with ShellLayoutTest, TracerEndToEndTest, ArchitectureGuardTest): exit 0.
- Acceptance greps: `recentDoneCount` in AppViewModel.kt (1), `conflictFiles` (1), `FormatProblems.of` (1), `animateItem` in EntryList.kt (2), `No tienes tareas pendientes` in EmptyStates.kt (1), `Hay archivos de conflicto de Syncthing` in Banner.kt (1), `Hay 1 problema de formato` in Banner.kt (2), `class ConflictBannerTest` (1).

## Deviations from Plan

### User-approved code fixes (each in its own commit)

**1. [User-approved fix] `availableTags` also excludes tags found only on undated entries**
- **Found during:** pre-task instruction (ADR-158 a, spec 09 section 3.2)
- **Issue:** `availableTags` took the own tags of every `Task` and `Note` of the model, including those before the first valid day heading, which are never shown.
- **Fix:** only entries with `model.dateOf(i) != null` count; MalformedEntry was already excluded (it is not a `LineKind.Entry`).
- **Files modified:** `AvailableTags.kt`, `TagFilterTest.kt` (two tests: undated-only tag absent and shared tag kept; malformed-only tag absent)
- **Commit:** `4b49de8`

**2. [User-approved fix] List bottom padding clears the rail stack as well as the "+"**
- **Found during:** pre-task instruction (spec 14 section 4, UI-SPEC Spacing)
- **Issue:** the padding was "+" height + `space.lg` + navigation inset, so the rail stacked above the "+" covered the last rows (open question 4 of plan 04-11).
- **Fix:** `listBottomPadding` = `ActionRailHeight` + `RailStackGap` + `AddButtonSize` + `space.lg` + navigation inset, used by `Shell`; UI-SPEC sentence updated; ADR-170 recorded.
- **Files modified:** `Shell.kt`, `ActionRail.kt`, `ShellLayoutTest.kt`, `04-UI-SPEC.md`, `.spec/decisions.md`
- **Commit:** `d927192` (spec text in `306a3cf`)
- **Consequence:** the padding is part of the scrollable content, so a short list can now scroll and then hides the rail and "+" on scroll down. `ShellLayoutTest#aListThatFitsTheViewportKeepsTheRailAndThePlusVisible` uses 1 row instead of 2 on the small Robolectric screen.

### Auto-fixed Issues

**3. [Rule 1 - Bug] TracerEndToEndTest assumed a completed task leaves the screen**
- **Found during:** Task 2
- **Issue:** with the recent-done block (VIEW-01) the completed "a" now reappears below Pendientes, so the plan 04-01 assertions "no node with text a" failed.
- **Fix:** the test now waits for one remaining "Marcar como hecha" circle and asserts one "Marcar como pendiente" circle (the recent row); the byte-level assertions are unchanged.
- **Files modified:** `TracerEndToEndTest.kt`
- **Commit:** `681351d`

**4. [Rule 3 - Blocking] Shell banner slot overlaid the list**
- **Found during:** Task 2 (must-have: banners stack above the first row without covering it)
- **Issue:** the plan 04-11 `Shell` placed banners over a list whose top padding was only the status-bar inset, so a banner covered the title and first row.
- **Fix:** the banner column is measured with `onSizeChanged` and the list's top padding becomes its bottom edge plus `space.sm` (never less than the status-bar inset); banners are spaced `space.sm` apart. `Shell.kt` was not in the plan's `files_modified`.
- **Files modified:** `Shell.kt`
- **Commit:** `681351d`
- **Verification:** `ConflictBannerTest#theBannerStaysAboveTheTitleSoItNeverCoversTheFirstRow` (fails when the padding change is reverted).

### Plan inconsistency resolved toward what the code can do

**5. [Plan text conflict] Loading-over-previous-rows test cannot be staged through the repository**
- **Found during:** Task 3
- **Issue:** the plan stages it with "a FakeFileWatcher event before the debounce ends", but `FileRepository` publishes `Loading` only before its first read; a reload, a write or a file switch goes straight to `Loaded`, `NotFound` and so on.
- **Fix:** the test composes `EntriesScreen(..., loading = true)` with a previous projection and asserts the "Cargando" bar and the previous row together. `AppRoot` still renders `lastContent` in its `Loading` branch as the plan says.
- **Files modified:** `ListScreensTest.kt`
- **Commit:** `d6457a6`

### Conservative choices (not deviations from a decided behavior)

- The circle of every task row now calls the existing `toggleDone` path on all screens (done to pending, migrated or cancelled to done, spec 06 section 3.1 and ADR-087); before, the interim row showed it only on Pendientes.
- `openEdit(row)` stores the row only (`editRow`); plan 04-14 changes it to carry the list, as its own plan text says. A malformed row's "Corregir" also calls `openEdit` (the plan's `onFix = onBodyClick`).
- Rows are flush, with no gap between rows and none before the recent-done block (no spec gives one).

**Total deviations:** 2 user-approved fixes, 2 auto-fixed (1 bug, 1 blocking), 1 plan-text conflict. **Impact:** `Shell.kt` and one earlier test were touched beyond the plan's file list; no scope was added.

## Open questions for the user

Nothing blocks this plan; each point was implemented the most conservative way or left out.

1. **Loading after a first load.** `FileRepository` never goes back to `Loading` once a file was read, so the previous-rows-under-the-bar path of `AppRoot` is unreachable at runtime and only the first-launch bar can show. Should the repository publish `Loading` while a slow reload runs (which would also need a rule for how long counts as slow), or is the first-launch bar enough?
2. **Space between rows.** No spec gives a gap between rows or between the pending rows and the recent-done block, so rows (each a `surface` fill with `radius.row`) sit flush. Do you want a gap (for example `space.xs` between rows, `space.lg` before the recent block)?
3. **Banners push the list down.** To keep banners from covering the first row I made the list's top padding follow the banner stack, so the title moves down while a banner is shown and returns when it goes. Should banners instead scroll away with the list, or stay as they are?
4. **Settings before the first read.** `settings` starts at the `AppSettings()` defaults until the store emits, so for one frame the recent block can show 5 rows and notes can show on, even if you stored 0 and notes off. The plan asked for this initial value; confirm, or say if the first frame should wait for the stored settings.
5. **Shorter lists now scroll.** Fix 2 makes the rail stack part of the scrollable padding (ADR-170), so a list of only a few rows can need scroll and then hides the rail and "+" when you scroll down. Confirm that this is wanted, or say if the rail should stay shown when only the padding makes the list scroll.

## Requirements

`requirements-completed` is VIEW-02 and VIEW-03: `requirements.ready-ids` reported only those two as ready. VIEW-01, NOTE-01, TAG-01, STATE-01 and SC-04 are built here but stay blocked by the shared-ID gate because later plans in this phase declare them and have no SUMMARY yet (04-13, 04-14, 04-15, 04-18, 04-19, 04-20 and 04-21).

## Known Stubs

- `AppRoot.kt` `onFilter`, `onSettings` and `onAdd` are still empty lambdas (plans 04-15, 04-17 and 04-13 give them behavior); `filterActive` is always false until the filter exists.
- `AppViewModel.editRow` and `formatListOpen` are set but nothing renders the edit sheet or the format-problem list yet (plan 04-14).
- Rows have no swipe yet (plan 04-13 attaches `SwipeRow`).

## Threat Flags

None. T-04-20 is mitigated: only names from `repository.conflictFiles`, which `SyncConflictMatcher` matched against the active file's name, reach the banner, as plain `Text`. T-04-21: nothing is logged (`ArchitectureGuardTest` passes). No dependency was added.

## Self-Check: PASSED

- Created files exist: `EntryList.kt`, `EmptyStates.kt`, `ShowAllButton.kt`, `Banner.kt`, `ListScreensTest.kt` and `ConflictBannerTest.kt` under `app/src`.
- Commits `4b49de8`, `d927192`, `3f7b359`, `681351d`, `d6457a6`, `306a3cf` are ancestors of HEAD; `git rev-list --count 856333f..HEAD` was 6 before this SUMMARY commit.
- No file deletions in any task commit; `.planning/state.json` was not staged.
