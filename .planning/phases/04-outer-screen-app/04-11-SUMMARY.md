---
phase: 04-outer-screen-app
plan: 11
subsystem: ui
tags: [compose, shell, navigation, glass, hide-on-scroll, back-handler, viewmodel, robolectric]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-01 AppViewModel and AppRoot tracer; 04-03 theme tokens; 04-04 springs, press feedback, reduce motion, rubber band; 04-06 Projections.forScreen; 04-22 RepositoryLifecycleEffect
provides:
  - Screen (sealed interface, Entries, Home) and ListScreen.displayName()
  - HideOnScrollState and rememberHideOnScroll (NestedScrollConnection, 8 dp threshold)
  - ActionRail, AddButton and the in-project icons (menu, filter_list, settings, add)
  - Shell (GlassScreen, rubber-band list with the title first, banner slot, rail above "+", overlay slot)
  - ScreensMenu (in-window glass side panel, five entries)
  - AppViewModel screen, menuOpen, openMenu, closeMenu, navigate, onBack, current
affects: [04-12, 04-13, 04-14, 04-15, 04-16, 04-17]

actuals:
  tokens: 12200
  tasks: 3
  commits: 4
plan_head_before: d3e3c6860f0f8a2fecb3dfd3c2fbf70305ae8494
plan_head_after: 84526e9e9a4cc6bf7ff15b1b526e89eb451acf57

tech-stack:
  added: []
  patterns:
    - "Glass siblings (banners, rail, '+', menu) live in the GlassScreen overlays slot, never inside the list or its rubber-band node"
    - "The rail and '+' share one AnimatedVisibility whose content carries the padding, so a slide of its own height takes the whole stack off the bottom edge"
    - "Visibility is HideOnScrollState.shown = visible || !canScroll(), so a list that shrinks while the rail is hidden shows it again without a scroll event"
    - "ScreensMenu is always composed with a visible flag (not removed by an if) so it can play its exit spring"
    - "No navigation library: the screen is one StateFlow value in AppViewModel and back is a Boolean-returning onBack consumed by a BackHandler"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/HideOnScroll.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ActionRail.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AddButton.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/HideOnScrollTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ShellLayoutTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt

key-decisions:
  - "The scroll-stop reveal is implemented as the spec says (ADR-091): onPostFling shows the rail and '+' after any drag release, so the plan's Task 3 sentence 'not displayed after idle' is tested as 'hidden while the finger is still scrolling down' instead"
  - "ScreensMenu takes visible and is always composed by AppRoot, instead of AppRoot composing it only when menuOpen, so the exit animation can run"
  - "Interim rows show the completing circle only on Pendientes task rows; other lists and notes show text only until plan 04-12 wires the real rows"

requirements-completed: []

coverage:
  - id: D1
    description: "Each entry screen is a full-screen list with no bottom bar and no top app bar, opens on Pendientes, and shows its Spanish name in the screen-title style as the first list item; the rail and '+' show on every entry screen including an empty list"
    requirement: "LAY-01"
    verification:
      - kind: unit
        ref: "ShellLayoutTest#opensOnPendientesWithTheRailAboveTheAddButtonInOrder, #theRailAndTheAddButtonShowOnAnEmptyList"
        status: pass
    human_judgment: true
    rationale: "The bottom padding (56 dp + 16 dp + navigation-bar inset) and the glass look are verified on the device in plan 04-19; Robolectric has zero insets"
  - id: D2
    description: "The rail holds Pantallas, Filtrar and Configuracion top to bottom with the '+' below it, as 48 dp buttons and a 56 dp accent-tinted '+' described 'Agregar'"
    requirement: "LAY-01"
    verification:
      - kind: unit
        ref: "ShellLayoutTest#opensOnPendientesWithTheRailAboveTheAddButtonInOrder"
        status: pass
    human_judgment: true
    rationale: "Sizes and the 8 dp gap are set in code but not asserted; icon drawing is judged on the device"
  - id: D3
    description: "Pantallas opens an in-window glass menu with the five screens (48 dp minimum entries, current one marked); choosing one closes the menu and shows that screen"
    requirement: "LAY-02"
    verification:
      - kind: unit
        ref: "ShellLayoutTest#theMenuListsTheFiveScreensAndChoosingOneClosesItAndShowsThatScreen, #everyMenuEntryIsAtLeast48dpTall"
        status: pass
    human_judgment: true
    rationale: "The Ritual de migracion entry joins in plan 04-16, so LAY-02 is not complete; panel position, 80% width, 320 dp cap and large-font scrolling are not asserted"
  - id: D4
    description: "Scrolling down 8 dp hides the rail and '+', scrolling up 8 dp or the scroll stopping shows them, and a list that fits the viewport keeps them visible"
    requirement: "LAY-03"
    verification:
      - kind: unit
        ref: "HideOnScrollTest (9 cases); ShellLayoutTest#scrollingDownHidesTheRailAndThePlusAndTheScrollStoppingRevealsThem, #scrollingBackUpRevealsThemWhileTheFingerIsStillDown, #aListThatFitsTheViewportKeepsTheRailAndThePlusVisible"
        status: pass
    human_judgment: true
    rationale: "The bouncy slide feel and the reduced-motion fade are judged on the device in plan 04-19"
  - id: D5
    description: "Back closes an open menu first, then returns to Pendientes from any other screen, then is not consumed (the app leaves); the screen and the menu state live in AppViewModel"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ShellLayoutTest#backClosesTheMenuFirstAndThenReturnsToPendientes, #backAtPendientesWithTheMenuClosedIsNotConsumed, #theScreenAndTheMenuLiveInTheViewModel"
        status: pass
    human_judgment: true
    rationale: "Surviving a real configuration change (fold/unfold) is by construction (ViewModel state) and is not exercised by a recreate test; VIEW-01 also needs the list content and empty states of plan 04-12"

duration: 6 min
completed: 2026-12-05
---

# Phase 4 Plan 11: Closed-fold shell and navigation Summary

**Glass rail and "+" at the bottom end that hide on scroll with spring.bouncy, an in-window ScreensMenu over five screens, and hand-rolled screen and menu state with back behavior in AppViewModel, all on a rubber-band list shell.**

## Performance

- **Duration:** 6 min (started 2026-12-05T18:21:16Z)
- **Tasks:** 3 (Task 1 as a RED test commit then a GREEN feature commit; Tasks 2 and 3 as single commits)
- **Files created:** 8 (6 production, 2 test); 2 modified

## Accomplishments

- `HideOnScrollState` is a `NestedScrollConnection` with an accumulator that restarts on every direction change: 8 dp down hides, 8 dp up shows, `onPostFling` shows, and `canScroll` false keeps it visible. `shown` also forces visibility when the list stops being scrollable.
- `ActionRail` (one `glass.blur.rail` surface, three 48 dp pill buttons, accent dot on an active filter) and `AddButton` (56 dp, accent tint, "Agregar") with the icons drawn in the project and press feedback (button scale, surface brighten).
- `Shell` builds `GlassScreen`: the list inside `ProvideRubberBandOverscroll` with the title as its first item, then banners at the top, rail above "+" (8 dp gap, `space.lg` from the edges) inside one `AnimatedVisibility` (bouncy slide off the bottom end, 150 ms fade under reduce motion), then the overlays slot.
- `ScreensMenu`: scrim plus a glass side panel (`glass.blur.sheet`, 80% of the width up to 320 dp), five 48 dp entries in a scrolling column, current screen with the selection background and accent marker, bouncy scale, opacity and offset from the bottom end.
- `AppViewModel` holds `screen`, `menuOpen`, `openMenu`, `closeMenu`, `navigate` and `onBack`; `current` replaces `pendientes` and is `combine(repository.state, screen)` through `Projections.forScreen` on `Dispatchers.Default` (T-04-19). `AppRoot` provides `LocalHaptics` and `LocalReduceMotion`, renders the shell and wires a `BackHandler`.

## Task Commits

1. **Task 1: Hide-on-scroll, rail, "+" and Shell**
   - RED `f22566d` test(04-11): add failing HideOnScrollTest for the 8 dp hide-on-scroll rule
   - GREEN `20f0aca` feat(04-11): add hide-on-scroll rule, action rail, add button and Shell
2. **Task 2: Screen state, ScreensMenu and back** `c4b3a5d` feat(04-11): add screen state, ScreensMenu and back behavior
3. **Task 3: Shell layout test** `84526e9` test(04-11): add ShellLayoutTest for rail order, menu, back and hide-on-scroll

RED contains the test only (the build fails on unresolved references), as in plans 04-09 and 04-10.

## Verification

- `./gradlew :app:testDebugUnitTest --tests '*HideOnScrollTest*'`: 9 tests, 0 failures.
- `./gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*TracerEndToEndTest*' --tests '*ArchitectureGuardTest*'`: exit 0 (the tracer tap still reaches the file through the new shell; no separate-window API in `ui/`).
- `./gradlew :app:testDebugUnitTest --tests '*ShellLayoutTest*' --tests '*HideOnScrollTest*'`: ShellLayoutTest 10 tests, HideOnScrollTest 9 tests, 0 failures.
- `./gradlew :core:test :app:testDebugUnitTest` (plan-level): exit 0, no failing result file.
- Acceptance greps: `NestedScrollConnection` in HideOnScroll.kt (2), `GlassScreen` in Shell.kt (2), `sealed interface Screen` (1), `fun onBack` (1), `BackHandler` in AppRoot.kt (2), `@Config(sdk = [36])` in ShellLayoutTest.kt (1).

## Deviations from Plan

### Plan inconsistency resolved toward the spec

**1. [Plan text conflict] Task 3 "swipeUp hides Agregar (not displayed after idle)" vs ADR-091**
- **Found during:** Task 3
- **Issue:** Task 1 (and spec 14 section 3.3, ADR-091) make the end of a scroll reveal the rail and "+". A released drag always dispatches `onPostFling`, so after the gesture is idle the rail is visible again; the Task 3 sentence cannot hold alongside it.
- **Fix:** Implemented the spec behavior. The tests hold the finger down: hidden while scrolling down, shown again when the finger reverses (still down), and shown after release.
- **Files modified:** `ShellLayoutTest.kt`
- **Commit:** 84526e9

### Auto-fixed Issues

None beyond compile fixes made before each commit.

### Conservative choices (not deviations from a decided behavior)

- `ScreensMenu` has a `visible` parameter and `AppRoot` always composes it (plan: "ScreensMenu in overlays when menuOpen"), so the menu can play its exit spring.
- The circle ("Marcar como hecha") appears only on Pendientes task rows. Terminadas, Migradas, Canceladas and Notas show text only until plan 04-12 swaps in the real rows; previously the tracer row also drew a circle on notes.
- Filtrar, Configuración and "+" are wired to empty lambdas with a comment naming the plan that gives them behavior (04-15, 04-17, 04-13).

**Total deviations:** 1 plan-text conflict resolved toward the spec. **Impact:** none on scope; one test asserts the intent differently from its description.

## Open questions for the user

Nothing blocks this plan; each point was implemented the most conservative way or left out.

1. **Task 3 hide-on-scroll test description.** The plan says a swipe up leaves "Agregar" not displayed after idle; the spec (ADR-091) says it returns when the scroll stops. Implemented the spec. Confirm that this is the intent.
2. **LAY-02 edge-probe row (unresolved in the plan).** Only the UI-SPEC menu edges are implemented (fixed entries, 48 dp rows, scrolls at large font, back closes it first). Is anything else wanted (for example a swipe-to-close gesture on the panel)?
3. **Menu panel placement and scrim.** Specs say the menu opens "a un lado, desde el borde del riel" and give no scrim opacity. The panel is anchored at the bottom end (it overlaps the rail on a narrow screen, where 80% of the width plus the rail does not fit side by side), wraps its content, and the scrim is black at 0.32 (the Material 3 default). Confirm or give values.
4. **Rail over the last rows.** List bottom padding is 56 dp + 16 dp + inset, as decided, which clears the "+" but not the full rail stack above it. After a scroll ends the rail reappears over the end of the last rows. Should the padding include the rail height?
5. **Press feedback on the rail.** The pressed button scales to 0.96 and the whole rail brightens; the spec does not say whether the rail or the button scales. Confirm.
6. **Screen change frame.** `current` is derived asynchronously, so for the frame after a screen change the new title can show over the previous screen's rows. Accepted because the projection is fast; say if it should be avoided (it needs the projection to carry its screen).
7. **Menu entry for the ritual.** Spec 14 lists six entries; this plan shows five (the plan's choice). The ritual entry and its "hecho hoy" mark join in plan 04-16.

## Requirements

`requirements-completed` is empty on purpose and REQUIREMENTS.md was not changed. LAY-03 is fully built here, but the shared-ID gate (`requirements.ready-ids`) blocks it because plan 04-19 (device run) also declares it and has no SUMMARY yet. LAY-01 was already marked Complete before this plan. LAY-02 stays pending (no ritual entry yet). VIEW-01, VIEW-02 and NOTE-01 stay pending: they need the real rows, empty states, settings-driven options and the filter from plans 04-12 to 04-15, which this plan only hosts.

## Known Stubs

- `AppRoot.kt` `onFilter`, `onSettings` and `onAdd` are empty lambdas (plans 04-15, 04-17 and 04-13 give them behavior); `filterActive` is always false until the filter exists (plan 04-15).
- `AppRoot.kt` `PlainEntryRow` is the interim text row from plan 04-01 (plan 04-12 replaces it with `TaskRow`, `NoteRow` and `SwipeRow`); the title banners slot is empty (plan 04-14 and later fill it).

## Threat Flags

None. T-04-19 is mitigated: the projection runs on `Dispatchers.Default` through `flowOn`, never in composition. No dependency was added (`BackHandler` comes from the existing activity-compose).

## Self-Check: PASSED

- Created files exist: Screen.kt, HideOnScroll.kt, ActionRail.kt, AddButton.kt, Shell.kt, ScreensMenu.kt, HideOnScrollTest.kt and ShellLayoutTest.kt under `app/src`.
- Commits `f22566d`, `20f0aca`, `c4b3a5d`, `84526e9` are ancestors of HEAD; `git rev-list --count d3e3c68..HEAD` was 4 before this SUMMARY commit.
- No file deletions in any task commit; `.planning/state.json` was not staged.
