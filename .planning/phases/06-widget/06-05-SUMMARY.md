---
phase: 06-widget
plan: 05
subsystem: widget
tags: [glance, glance-appwidget, remoteviews, robolectric, kotlin, vector-drawable]

# Dependency graph
requires:
  - phase: 06-widget
    provides: "06-01: TasksWidget, WidgetContent (panel + LazyColumn), stableId; 06-02: WidgetRow tags, pendingSubtasks, overflow; 06-03: WidgetRequest (Create, Task, Pending, Open) and toIntent"
provides:
  - "widget/WidgetSizes: Compact 110x110, RegularWide 180x110, RegularTall 110x180, Responsive (TasksWidget.sizeMode), isCompact"
  - "widget/WidgetPalette: panel, textPrimary, textSecondary, overlay, accent, onAccent as Glance ColorProviders; of(settings), of(themeMode, accent)"
  - "widget/WidgetContent(snapshot, palette): top strip with the +, rows (ring target + open-task text column), pills, counter, «+N más», Loading, empty and message states; copy constants and helpers (subtaskCounter, moreLine, moreDescription, messageOf, NO_FILE_MESSAGE, READ_FAILED_MESSAGE, READ_ONLY_MESSAGE, OPEN_APP_ACTION)"
  - "res/drawable/widget_circle_outline.xml (24 dp ring), widget_plus.xml (20 dp +)"
affects: [06-06, 06-07, 06-08, 06-09]

# Actuals (#2632) — chars/4 over the realized diff (36,933 added chars)
actuals:
  tokens: 9230
  tasks: 2
  commits: 6
plan_head_before: 0d4d0ae002d922f766557f1b053ad1453a2d4725
plan_head_after: b161c2b0a4ca329899769df99cc286bd9a37cfcb

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Widget taps tested by reading the node's ActionModifier: a StartActivityIntentAction whose intent parses back through toWidgetRequest (hasStartActivityClickAction compares with filterEquals, which ignores the extras)"
    - "Widget layout tested as a launcher draws it: GlanceRemoteViews.compose, RemoteViews.apply under an AppWidgetHostView (the list adapter is only set under one), measure and layout"
    - "A minimum 48 dp target in Glance: a Box holding a 48 dp Spacer and the content, never fillMaxHeight inside a wrap-height Row"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetSizes.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetPalette.kt
    - app/src/main/res/drawable/widget_circle_outline.xml
    - app/src/main/res/drawable/widget_plus.xml
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetPaletteTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetContent.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidget.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt

key-decisions:
  - "The open-task target is the text column, not the whole row, so a tap on the ring opens nothing until plan 06-07 gives it the tick (spec 12 §3 'fuera del checkbox')"
  - "«Marcar como hecha» is on the 48 dp ring target (the Box), the glyph Image has no description; 06-07 puts the tick action on the same Box"
  - "«+N más» is the last item of the LazyColumn (it scrolls with the rows), so a 2x2 widget does not lose a row to it"
  - "isCompact follows Glance's bucket choice: Compact unless the size reaches 180x110 or 110x180"
  - "WID-01 and WID-02 are not marked complete (phase rule: WID-01..03 flip only at plan 06-09)"

patterns-established:
  - "Copy of the widget as Kotlin constants in WidgetContent.kt, reusing the app's (DESCRIPTION_ADD, DESCRIPTION_MARK_DONE, stateName, emptyHeading/emptyBody, NO_PERMISSION_HEADING, NOT_FOUND_HEADING)"

requirements-completed: []  # WID-01, WID-02 continued (look, sizes, taps); flipped only by plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "Regular rows show the text, the uppercase tag pills and «1 subtarea» / «N subtareas» (none for 0); Compact shows the text only; 110x180 is Regular; TalkBack «{texto}, Pendiente[, TAGS][, contador]»"
    requirement: WID-01
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt#inRegularARowShowsItsTextItsTagsAndItsOpenSubtaskCounter, inCompactARowShowsItsTextOnly, aTallWidgetHasTheRegularLayout"
        status: pass
    human_judgment: false
  - id: D2
    description: "8 tasks: 5 rows and «+3 más» («Ver 3 pendientes más»); 6: «+1 más» («Ver 1 pendiente más»); 5: no «más» line"
    requirement: WID-01
    verification:
      - kind: automated_ui
        ref: "TasksWidgetContentTest#withEightTasksFiveRowsShowAndThenPlusThreeMore, withSixTasksTheLastLineIsPlusOneMore, withFiveTasksThereIsNoMoreLine"
        status: pass
    human_judgment: false
  - id: D3
    description: "The + («Agregar») opens WidgetRequest.Create, each row's target opens Task(key) and does not contain the ring, «+N más» opens Pending, the ring («Marcar como hecha») opens nothing; in Regular and Compact"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "TasksWidgetContentTest#thePlusOpensCreateEachRowOpensItsTaskAndTheRingOpensNothing"
        status: pass
    human_judgment: false
  - id: D4
    description: "WidgetSizes.isCompact true for 110x110, false for 180x110, 110x180 and larger; TasksWidget.sizeMode is the three-bucket Responsive set"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "TasksWidgetContentTest#compactIsTwoByTwoAndAnyLargerSizeIsRegular"
        status: pass
    human_judgment: false
  - id: D5
    description: "Loading: the + and no text; no open task: the +, «No tienes tareas pendientes» and «Toca + para agregar una.» with no click; NoFile, NoPermission, NotFound, ReadFailed, ReadOnly: the approved message and «Abrir dotmark», no +, «{mensaje}. Abrir dotmark» on the one target, which opens WidgetRequest.Open"
    requirement: WID-01
    verification:
      - kind: automated_ui
        ref: "TasksWidgetContentTest#loadingShowsThePlusAndNoText, withNoOpenTaskThePlusAndTheEmptyStateShow, eachMessageShowsItsTextAndAbrirDotmarkWithNoPlusAndTheWholeWidgetOpensTheApp"
        status: pass
    human_judgment: false
  - id: D6
    description: "Palette: LIGHT and DARK fixed by day and by night, AUTOMATIC light by day and dark under night, panel glassUnderlay, another accent changes only the accent"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetPaletteTest.kt (5 tests)"
        status: pass
    human_judgment: false
  - id: D7
    description: "In Regular the pills and the counter are laid out at full height in the row (RemoteViews applied under an AppWidgetHostView)"
    requirement: WID-01
    verification:
      - kind: automated_ui
        ref: "TasksWidgetContentTest#inRegularThePillsAndTheCounterGetTheirFullHeightInTheRow"
        status: pass
    human_judgment: false
  - id: D8
    description: "On the Z Fold: the look per size and display, the Compact/Regular thresholds (P-6), AUTOMATIC text and tint colours with the app closed (A10), the proposed values P-1 to P-16"
    requirement: WID-01
    verification: []
    human_judgment: true
    rationale: "Launcher cell sizes, day/night resolution of text and image tints and visual judgment exist only on the device; plan 06-08"

# Metrics
duration: 17min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 05: Widget Look, States and Taps Summary

**The widget is drawn as the UI-SPEC describes. A 48 dp strip holds only the accent "+" disc, which opens Create. The rows sit flat on the `glassUnderlay` panel: the app's ring in a 48 dp target, then a text column that opens Pendientes on the task. In Regular the column also holds the uppercase tag pills and «N subtareas». «+N más» opens Pendientes. Compact (2x2) shows one line per task and Regular up to two. Loading shows the "+" only. With no open task, the app's empty heading and body show. The five file states each show their message and «Abrir dotmark», and the whole panel opens the app. Every colour comes from a `WidgetPalette` of the stored theme and accent, with day/night pairs for Automático.**

## Performance

- **Duration:** about 17 min
- **Started:** 2026-12-14T04:49:46Z
- **Completed:** 2026-12-14T05:06:41Z
- **Tasks:** 2 of 2
- **Files modified:** 8 (5 created, 3 modified)

## Accomplishments
- `WidgetSizes`: Compact 110x110 dp, Regular 180x110 and 110x180 dp, the `SizeMode.Responsive` set used as `TasksWidget.sizeMode`, and `isCompact` (D-07, P-6, to tune on the Fold in 06-08).
- `WidgetContent(snapshot, palette)`:
  - Panel: 4 dp padding (P-5), system corner radius.
  - Strip: 48 dp, the 40 dp accent disc with the 20 dp `widget_plus` glyph tinted onAccent, in a 48 dp target at the end (P-3, P-4, not mirrored).
  - Rows: a `LazyColumn` with key-based ids. Each row has the 48 dp ring target (24 dp `widget_circle_outline` tinted overlay, no action yet), then the text column, which is the open-task target.
  - Text: 16 sp, 1 line in Compact, 2 in Regular. In Regular only: the pills (12 sp 500, onAccent on `tagAccent(name).color()`, 8/4 padding, 8 dp corners, one row with no wrapping, P-8) and the counter (12 sp textSecondary, 4 dp top, P-9).
  - «+N más»: a 48 dp row aligned with the task text, 14 sp 500 textPrimary (P-16).
- States (spec 12 §6, UI-SPEC "States"):
  - Loading: the panel and the "+" only (P-13).
  - Empty: `emptyHeading`/`emptyBody(PENDIENTES)`.
  - Messages: no strip; the message (16 sp) and «Abrir dotmark» (14 sp 500) start-aligned and centred, the panel one Open target (P-12, R-5).
  - Text limits: 2 lines in Compact, 3 in Regular.
- `WidgetPalette.of(settings)`: LIGHT and DARK are fixed `ColorProvider`s of `dotmarkColors(false/true, accent)`. AUTOMATIC is `androidx.glance.color.ColorProvider(day, night)`. TasksWidget builds it in the composition from the collected settings, replacing 06-01's night-mode read.
- The accent is used only for the "+" disc (grep: one `palette.accent` use).

## Task Commits

1. **Task 1: Rows, the "+", «+N más» and the two layouts, with their taps** (TDD)
   - `7662197` test (RED: 8 new content cases, signature-only `WidgetSizes` stub)
   - `6d45669` feat (GREEN)
2. **Task 2: Empty, loading and message states, and the palette in LIGHT, DARK and AUTOMATIC** (TDD)
   - `7383f3b` test (RED: 3 state cases, `WidgetPaletteTest`, signature-only `WidgetPalette` stub)
   - `8ba9ac8` feat (GREEN)
3. **Deviation (see below): the Regular row cut its pills and counter** (TDD)
   - `c37f61e` test (RED: layout test under an AppWidgetHostView)
   - `b161c2b` fix (GREEN)

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- **Task 1 RED** (run start 2026-12-14T04:52:18Z, `--tests TasksWidgetContentTest`): 9 tests ran and 8 failed, all on assertions. `gsd-tools check tdd-red-evidence` (JUnit XML) gave `RED_EVIDENCE_OK` / `target_test_failed` for three targets:
  - `inRegularARowShowsItsTextItsTagsAndItsOpenSubtaskCounter` ("text == 'TRABAJO' … found '0'");
  - `thePlusOpensCreateEachRowOpensItsTaskAndTheRingOpensNothing` ("ContentDescription == 'Agregar' … found '0'");
  - `withEightTasksFiveRowsShowAndThenPlusThreeMore` ("Expected '5' node(s) … 'Marcar como hecha' … found '0'").

  Semantic check: each target ran and failed on its planned assertion against the 06-01 content. The one test that passed is 06-01's own case.
- **Task 2 RED** (run start in `.gsd/tdd-evidence/06-05/`, both classes): 17 tests ran and 8 failed, all on assertions. `RED_EVIDENCE_OK` / `target_test_failed` for three targets:
  - `eachMessageShowsItsTextAndAbrirDotmark…` (the NoFile text was not found);
  - `withNoOpenTaskThePlusAndTheEmptyStateShow` (the empty heading was not found);
  - `WidgetPaletteTest#automaticFollowsTheNightConfiguration` (expected the light palette, got the stub's black).

  The other failures are the rest of the palette tests and Loading. Task 1's cases pass, as built.
- **Layout RED**: the target `inRegularThePillsAndTheCounterGetTheirFullHeightInTheRow` failed with "TRABAJO is 0 px high, its line 14" (`RED_EVIDENCE_OK`). A first run without native graphics failed on the task text instead, because Robolectric's legacy font metrics are not real. Before the RED commit the test was set to `@GraphicsMode(NATIVE)`, and it then failed on the planned assertion.
- **GREEN**: every target passes. There is no refactor commit.

## Test count (the gate)
- `bash gate.sh 06-05`: `GRADLE_EXIT=0`, **tests 2503, failures 0, errors 0**. That is the baseline 2486 plus 17 new: 12 in TasksWidgetContentTest and 5 in WidgetPaletteTest.
- Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate are all `"block": false`.
- No morph flake appeared, so no rerun was needed.

## Acceptance criteria
| Criterion | Result |
|---|---|
| `grep -c 'SizeMode.Responsive' WidgetSizes.kt` >= 1 | PASS (1) |
| `grep -c 'WidgetRequest.Create' WidgetContent.kt` >= 1 | PASS (1) |
| `grep -c 'subtarea' WidgetContent.kt` >= 1 | PASS (2) |
| CheckBox/RadioButton/Switch/GlanceTheme in WidgetContent.kt (comments excluded) == 0 | PASS (0) |
| `grep -c 'ThemeMode.AUTOMATIC' WidgetPalette.kt` >= 1 | PASS (1) |
| `grep -c 'glassUnderlay' WidgetPalette.kt` >= 1 | PASS (2) |
| `grep -c 'Abrir dotmark' WidgetContent.kt` >= 1 | PASS (3) |
| `grep -c 'WidgetRequest.Open' WidgetContent.kt` >= 1 | PASS (1) |
| Task verify (`widget.*`, ArchitectureGuardTest, assembleDebug) exits 0, after each task and after the fix | PASS (widget 36 tests + guard 11) |

## Files Created/Modified
- `widget/WidgetSizes.kt`: the size buckets, the Responsive set and `isCompact`.
- `widget/WidgetPalette.kt`: the app palette as Glance colour providers.
- `widget/WidgetContent.kt`: every state and size, the taps and the copy.
- `widget/TasksWidget.kt`: `sizeMode` and the palette from the collected settings.
- `res/drawable/widget_circle_outline.xml` and `widget_plus.xml`: white vectors, tinted by the widget.
- `test/.../widget/TasksWidgetContentTest.kt`: 12 new cases. `test/.../widget/WidgetPaletteTest.kt`: 5 cases.

## Decisions Made
- **The open-task target.** Only the text column opens the task, and the ring target is a sibling of it. A tap on the ring opens nothing in this plan, and plan 06-07 adds the tick there. If the target were the whole row, a tap on the ring would open the app until 06-07.
- **Where «Marcar como hecha» goes.** It is on the 48 dp ring Box, not on the 24 dp Image, so 06-07 can put the callback on the same Box.
- **Where «+N más» goes.** It is the last item of the `LazyColumn`, so it scrolls with the rows, as the UI-SPEC drawing shows ("up to 5 rows … then +3 más").
- **The test of the taps.** It parses each node's `StartActivityIntentAction.intent` with `toWidgetRequest()`. The library's `hasStartActivityClickAction(intent)` uses `filterEquals`, which ignores extras, so it could not tell Create from Task (T-06-25).

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] The Regular row cut its pills and counter to 0 px**
- **Found during:** rendering the requested shots, after Task 2.
- **Issue:** The Regular text column had `fillMaxHeight()` inside a wrap-height `Row`. A horizontal `LinearLayout` then gives a match-parent child the height of its tallest other child, which is the 48 dp ring target. So on a launcher the pills and the counter would have been laid out 0 px high, and the second line of text cut. Glance's unit test API does not lay views out, so Task 1's tests could not see it.
- **Fix:** The column is now in a `Box` with a 48 dp `Spacer`. This keeps the open-task target at least 48 dp high (spec 01 §6) without filling the row.
- **Test:** `inRegularThePillsAndTheCounterGetTheirFullHeightInTheRow`. It lays out the `RemoteViews` that `GlanceRemoteViews.compose` makes, applied under an `AppWidgetHostView` as a launcher does, and checks that each text is at least one line high. It was committed RED, then fixed.
- **Files modified:** `widget/WidgetContent.kt`, `test/.../widget/TasksWidgetContentTest.kt`
- **Committed in:** `c37f61e` (test), `b161c2b` (fix)

### Test-side adaptation
- The plan replaces `WidgetContent(snapshot, settings)` with `WidgetContent(snapshot, palette)`. So the test helper (and 06-01's case in the same file) now passes `WidgetPalette.of(AppSettings())`. The values are unchanged, and no assertion was edited or weakened.

---

**Total deviations:** 1 auto-fixed (1 bug), plus 1 test-side adaptation.
**Impact on plan:** The fix was necessary for the Regular layout to show what the UI-SPEC asks for. There is no scope creep.

## Known Stubs
- `WidgetContent.kt` `Ring`: the ring target has no click action. That is intentional; the tick is plan 06-07 (UI-SPEC P-15, research Pattern 2).

## Issues Encountered
- **Shots of the widget** (requested by the orchestrator, never committed):
  - They were rendered by a temporary Robolectric test, deleted before the gate. A copy is at `widget-shots/WidgetShotsTmp.kt.txt`.
  - Two things were needed to render them: the RemoteViews had to be applied under an `AppWidgetHostView` (platform `setRemoteAdapter` only acts under one), and Robolectric's hardware screenshot had to be used (`robolectric.pixelCopyRenderMode=hardware`) so that the outline clipping (the rounded corners and the "+" disc) is drawn.
  - The ListView scrollbar shows in the shots because nothing has made it fade yet.
- **Observation for 06-08 (P-4, P-6), not changed here:** at exactly 110x110 dp the strip (48) and the panel padding (8) leave room for one full row only, and the Compact text column is about 42 dp wide ("tare…"). The UI-SPEC's P-4 says "so a 2x2 widget still shows two rows". This depends on the launcher's real 2x2 size on the Fold, which plan 06-08 measures.

## Threat model
- **T-06-25:** every start-activity action is built by `WidgetRequest.toIntent`. The tests parse each action back through `toWidgetRequest` (Create, Task(key), Pending, Open), and check that no other node opens anything.
- **T-06-16** (task text on the home screen) and **T-06-SC** (no dependency added) are accepted as planned.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- **Plan 06-06** (refresh) can call `TasksWidget().updateAll` with no change to the content.
- **Plan 06-07** puts `actionRunCallback` on the `Ring` Box and adds the done glyph (`widget_circle_done`) while ticking.
- **Plan 06-08** sets the size thresholds, checks AUTOMATIC text and tint colours with the app closed (A10), and judges P-1 to P-16 on the Fold.

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- All 5 created files exist on disk; commits 7662197, 6d45669, 7383f3b, 8ba9ac8, c37f61e and b161c2b are ancestors of HEAD; `git rev-list --count 0d4d0ae..HEAD` = 6; evaluation-scope resolves the plan's commits on this branch.
