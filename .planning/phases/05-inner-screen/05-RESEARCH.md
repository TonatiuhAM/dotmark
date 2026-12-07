# Phase 5: Inner Screen - Research

**Researched:** 2026-12-06
**Domain:** Android / Jetpack Compose adaptive layout (two panes), UI state continuity across fold/unfold, left-handed mirroring, on top of the Phase 4 outer-screen app
**Confidence:** HIGH on the code seams and Compose mechanics (read in source this session); MEDIUM on device behavior (no device attached; derived from recorded measurements); one BLOCKING open question (D-15, see Open Questions #1)

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Spec-first gate (CLAUDE.md rules 3, 5, 6):** D-01..D-13 clarify points that spec 14 leaves open. The user approved them in this discussion (2026-12-06). Before or alongside the code, record each one as a new ADR in `.spec/decisions.md`, starting at ADR-181 (the last is ADR-180), and add the wording to `.spec/14-foldable-layout.md` §3.4–§3.6 (and to `.spec/10-migration-ritual.md` §4 for D-10 and `.spec/09-tags.md` for D-05..D-07). Anything else the planner finds unspecified is a question for the user, not a free choice.

### Fechas (left panel, "Fechas")
- **D-01:** **Tapping a day opens a day view** in the right panel. It shows all of that day's valid entries in file order, as in the `.md`: pending, done, migrated, cancelled, unknown and notes, each row styled by its own state and with children under their parent. Its title is the day label in the ADR-147 format (`01.Dic.Mar`, plus ` · AAAA` when the year is not the current one). It is a new `Screen` value (for example `Screen.Day(date)`), not a filter on one of the five lists.
- **D-02:** **The day view is fully interactive:** the same `TaskRow`/`NoteRow`, circle tap, swipes, edit sheet, delete and undo as the lists (spec 06, spec 08). The rail's tag filter also applies to it, per screen like any list (spec 09). "+" still creates under **today**, not under the selected day (`.spec/00-overview.md` excludes other dates).
- **D-03:** **The Fechas section lists every day with at least one valid entry, grouped by month.** It has month headers (for example "Diciembre 2026") with that month's days beneath, newest month and newest day first. Future days that are migration targets are included. Months are **always expanded**: they cannot be collapsed and have no state to save. The section scrolls with the panel. Days come from valid `DayHeading`s with valid entries (the same rule as the lists: no undated or malformed-only days).
- **D-04:** **Leaving the day view:** back, or tapping any other item in the left panel (a screen, a tag, another day, a recent file). There is no extra close control. When the phone is folded with a day view open, the outer screen keeps showing that day view ("closing returns to the content of the right panel", §3.5); back or the screens menu leave it. If the day disappears from the file (removed externally), go to Pendientes without a filter (spec 14 §6).

### Tags (left panel, "Tags")
- **D-05:** **Tapping a tag replaces the filter** of the screen shown in the right panel with "includes that tag" only. Any previous AND/OR/NOT combination and any exclusions are dropped. Complex filters remain the job of the rail's "Filtrar" sheet. The per-screen filter and grouping state (`ScreenView`) is reused; group-by-tag mode is not changed by a tag tap.
- **D-06:** **The tag list uses `TagChip`s with the stable per-tag colors** of group-by-tag (spec 09), sorted alphabetically, taken from the available tags (`AvailableTags`, ADR-158). The tags included in the active filter of the right-panel screen are highlighted. Tapping a tag that is currently the only included tag clears the filter; tapping any other tag replaces the filter as in D-05.
- **D-07:** **When the right panel shows the ritual or settings,** which have no filter, a tag tap opens **Pendientes filtered by that tag**. Leaving the ritual midway is allowed (spec 10) and writes nothing.

### Left-handed mode
- **D-08:** **Inner screen, left-handed: the panes mirror.** Content (2/3) goes on the left and navigation (1/3) on the right. The rail and "+" sit at the bottom left over the content pane, the mirror of the right-handed layout. — **Reversibility:** costly — it changes the pane order spec 14 §3.4 describes ("Izquierda"/"Derecha"), so it needs an ADR and spec wording; reverting means re-anchoring the rail and re-wording the spec.
- **D-09:** **Outer screen, left-handed:** "+" and the rail at the bottom left, and the screens menu opens from the left edge, anchored at the bottom start (the mirror of ADR-167).
- **D-10:** **Ritual, left-handed: full mirror.** Migrar, Cancelar and Hecha move to the bottom start in reversed order, so Migrar is nearest the left thumb. "Salir" moves to the top end, away from the thumb as in the right-handed layout. This applies on both screens.
- **D-11:** **Nothing else changes side.** Sheets (composer, edit, filter, "Ver qué pasó"), the undo notice and the banners keep their position. **Swipe directions are not mirrored:** right still means migrate and left still means cancel (spec 06).

### Rail, ritual, settings and sheets on the inner screen
- **D-12:** **The rail is the same as on the outer screen:** Pantallas, Filtrar, Configuración with the same behavior, including "Pantallas" opening the screens menu even though the left panel also lists the screens, and hide-on-scroll of the right-panel list (ADR-065, ADR-091, ADR-166, ADR-170, ADR-171). In right-handed mode the rail and "+" sit at the bottom right of the right pane.
- **D-13:** **Settings and the ritual open in the right panel**, and the left panel stays visible and usable. Tapping anything in the left panel during the ritual is the same as "Salir": nothing is written. The ritual keeps hiding the rail and "+", as on the outer screen. Settings keep their Phase 4 behavior: back returns to where they were opened.
- **D-14:** **Sheets open over the right pane** and are anchored to its width (2/3); the navigation pane stays visible. When the phone is folded with a sheet open, the sheet keeps its content (`rememberSaveable` state, ViewModel targets) and becomes full width.
- **D-15:** **Two panes only at WindowSizeClass width Expanded (≥ 840 dp)** (ADR-003; spec 14 §6: layout follows the window, not the device). Compact and Medium widths, including half of a split screen, use the one-pane outer layout. Research must confirm on the Z Fold that the inner screen reports Expanded in **both** portrait and landscape at the user's display size. If it does not, stop and ask: do not lower the threshold silently.
- **D-16:** **"Archivos recientes" in the left panel follows the Settings list exactly** (spec 04 §3.2, spec 15): the active file is marked, and unavailable files are shown dimmed with their message. Tapping one switches the active file immediately, without confirmation, which clears the undo stack (ADR-141) and resets selections and filters as a file switch does today. "Elegir otro" stays only in Settings.

### Claude's Discretion
- How the left panel is built: one scrolling column with the four sections and section headers in the spec order (Pantallas, Tags, Fechas, Archivos recientes), on `GlassSurface` with `glass.blur.sheet` and `backgroundSecondary` (spec 01 §3.1, §4). Planning should still raise it if it needs anything the spec does not give.
- How continuity is implemented: per-screen `LazyListState` hoisted or saved so it survives the layout swap; the right-panel content keeps the same keys across one- and two-pane layouts; swipe cancellation on a window-size change (ADR-163).
- `WindowSizeClass` source (`material3-window-size-class` or `androidx.window`) and the new dependency choice.
- Ordering of ties in Fechas within a day (file order), and the month header format (Spanish month name + year).
- Test strategy: JVM/Robolectric with forced window sizes first, then a Z Fold device run for real fold/unfold (Phase 3 D-11 pattern).
- Glass cost on the inner screen: the left panel adds a large blurred surface while the inner screen already exceeds the 120 Hz budget (ADR-103, p90 8.8 ms). Measure it; if the frame budget is missed, raise it with the user rather than dropping glass.

### Deferred Ideas (OUT OF SCOPE)
- Per-tag entry counts in the left panel: offered and declined (not in spec).
- Collapsible month groups in Fechas: declined (always expanded).
- Mirroring the undo notice's "Deshacer" for left-handed users: declined (only what spec 14 §3.6 lists moves).
- Hiding or repurposing the rail's "Pantallas" button on the inner screen: declined (same rail, same behavior).
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| LAY-04 | Two panels 1/3 – 2/3, left panel (Screens + "✓ hecho hoy", Tags, Dates, Recent files), right panel content and Settings, same rail, vanished selection returns to Pendientes without filter | `Row` with a stable `key("content")` slot and weights 1f/2f (Pattern 1); `Projections.day` + `daysIndex` (Pattern 3); `onTagTap` / vanish rule in `AppViewModel` (Pattern 4); reuse of `MenuEntry`, `TagChip`, a shared `RecentRow`; Open Questions #1, #3, #4, #6 |
| LAY-05 | Fold/unfold keeps screen, scroll, selection, filter, open sheets; mid-swipe cancelled; layout follows window size; state survives configuration changes | Pitfall 1 (composite-key stability of `rememberSaveable`), Pattern 1 (content slot never moves), existing ADR-163 `WindowSignature` in `SwipeRow.kt`, `StateRestorationTester` tests (Validation Architecture) |
| LAY-06 | Left-handed mode: "+", rail, screens-menu side and the ritual's thumb buttons move to the left on both screens | `ThumbSide` parameter through `Shell`, `ScreensMenu`, `RitualScreen`, pane order (Pattern 2); Open Question #2 (undo notice vs "+" overlap) |
| SC-06 | On opening or closing the Z Fold, screen, scroll and selection are kept | Same as LAY-05; device UAT checkpoint |
| SC-07 | Main actions within thumb reach for both thumbs | Same as LAY-06; geometry assertions in Robolectric, thumb-reach check on device |
</phase_requirements>

## Project Constraints (from CLAUDE.md)

Source: `/home/tona/repos/dotmark/.claude/worktrees/phase-03-context/CLAUDE.md` [VERIFIED: read this session]. No `.claude/skills/` or `.agents/skills/` directory exists in the worktree [VERIFIED: `ls` returned nothing].

1. Read `.spec/README.md`, `00-overview.md`, `01-design.md`, then the section spec (`14-foldable-layout.md`) and the specs it links, before touching a section.
2. No spec, no code: a section without a spec gets a Borrador spec first and needs user approval.
3. A contradiction or ambiguity in a spec: stop and ask the user; do not pick "the most reasonable" option. (Applies directly to Open Questions #1 to #8 below.)
4. Open questions in a spec block implementation of that point. Spec 14 §8 says "Ninguna por ahora."
5. After implementing: update the spec Estado and date, tick the acceptance criteria, record new decisions in `.spec/decisions.md` (next ADR is **ADR-181**), move resolved questions into the spec.
6. Never invent requirements; propose anything missing as an open question.
7. Markdown integrity is critical (spec 03, spec 04): no change may alter lines other than the action's. This phase adds no new write path; the day view reuses the existing use cases (D-02).

## Summary

Phase 5 is almost entirely UI/ViewModel work on top of seams that already exist: the single `AppViewModel` holds `screen`, per-screen `ScreenView`s, sheet targets, settings (including `leftHanded`), notices and the undo stack lives in `AppContainer`, so all of that already survives Activity recreation. `AppRoot.kt` currently picks one full-window host (`SettingsHost`, `RitualHost`, `EntriesScreen`, state cards) and each host is a full-window composable (`Shell`, `RitualScreen`, `SettingsScreen`). The work is (a) a new `Screen.Day`, a day projection and a months index (pure domain, TDD), (b) a navigation pane composable, (c) a root `Row` that hosts the existing content host in a pane, (d) a `ThumbSide` parameter that mirrors `Shell`, `ScreensMenu` and `RitualScreen`, and (e) spec/ADR work (ADR-181 onward).

The most important technical finding is about **continuity**: `rememberSaveable` without an explicit key is keyed by `currentCompositeKeyHashCode`, which mixes the group key and the sibling index of every enclosing group [VERIFIED: runtime-saveable 1.10.4 `RememberSaveable.kt:81-90`, runtime 1.10.4 `ComposerImpl.kt:3091-3108`], and the explicit `key` parameter of `rememberSaveable` is **deprecated** in this version [VERIFIED: `RememberSaveable.kt:66-72`]. Fold and unfold recreate the Activity (no `configChanges` in the manifest [VERIFIED: `AndroidManifest.xml`]), so any composable whose ancestors change between the one-pane and two-pane layout loses its saved scroll position, composer text, filter-sheet selection and settings time-sheet. The prescriptive fix is to give the right-hand content a single, structurally fixed slot (`Row { navPane?; key("content") { Box(weight) { existing host } }; navPane? }`) so the content's composite key is identical in both layouts, and to prove it with `StateRestorationTester` before building anything on top.

The most important **blocker** is D-15: the recorded inner-screen size of the user's Z Fold 8 (SM-F971B) is 2448 × 1848 px at 420 dpi = 932.6 × 704.0 dp [VERIFIED: `.spec/research/glass-motion.md:244`]. In the orientation where the window is taller than wide its width is **704.0 dp, which is Medium (600 to 839 dp), not Expanded** [VERIFIED: breakpoints `WindowSizeClass.kt:146,149` in window-core 1.5.0]. The condition "Expanded in both portrait and landscape" in D-15 is therefore false, and D-15 says to stop and ask. The cover screen in landscape is 751.2 × 475.4 dp, which is also Medium width, so simply lowering the threshold to 600 dp would put two panes on the cover screen in landscape (see Open Question #1 for options and numbers). Do not plan the layout classifier until the user answers.

**Primary recommendation:** Resolve Open Question #1 first; then plan in this order: (1) spec/ADR-181+ and a `StateRestorationTester` spike proving a fixed content slot keeps `rememberSaveable` state across a one-pane/two-pane flip, (2) pure domain (`Projections.day`, `daysIndex`, layout classifier), (3) ViewModel (`Screen.Day`, generalized view key, `onTagTap`, vanish rule, `activePath`), (4) `ThumbSide` mirroring of Shell/menu/ritual, (5) navigation pane + root `Row`, (6) Z Fold UAT with a frame-budget measurement of the new glass panel.

## Architectural Responsibility Map

This is a single-process Android app (no backend). Tiers here are the app layers of spec 02.

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| One-pane vs two-pane decision | UI (`ui/layout`, root composable) | Platform (WindowMetrics) | Layout follows window size, never the device (spec 14 §6); pure classifier unit-tested, window metrics read in UI only (`domain/` must not import `androidx.*`, `ArchitectureGuardTest.domainIsPure`) |
| Day projection (entries of one date, file order, hierarchy) | Domain (`domain/projection/Projections.kt`) | — | Pure function over `JournalModel`, same style as the five lists |
| Months/days index for Fechas | Domain (new pure function) | ViewModel (`StateFlow` on `Dispatchers.Default`, like `suggestions`) | Derived from the model, never stored |
| Current screen incl. `Screen.Day`, per-screen filter, tag tap, vanished-selection rule | ViewModel (`AppViewModel`) | — | Screen/filter state already lives there and survives recreation (spec 02 §8) |
| Left-handed side | ViewModel exposes `settings.leftHanded`; UI applies a `ThumbSide` | Preferences (already stored) | Setting exists in `AppSettings.leftHanded`; no layout reads it yet |
| Scroll position / sheet text across fold | UI saved state (`rememberSaveable`) + ViewModel | — | Needs stable composite keys (Pitfall 1) |
| Recent files list and file switch | Repository (`recentFiles`) + `EntryUseCases.switchFile` | UI (shared row) | Already implemented; the panel only calls `onRecent` |
| Writes from the day view | Existing use cases through `FileRepository` | — | No new write path (ARCH-01); `ArchitectureGuardTest` enforces it |

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Jetpack Compose BOM | 2026.02.01 (material3 1.4.0, ui/foundation 1.10.4) | UI | Already in the build [VERIFIED: `gradle/libs.versions.toml`, `gradle dependencies`] |
| `androidx.window:window` | **1.5.0** | `WindowMetricsCalculator` + `WindowSizeClass` (window-core) for the pane decision | ADR-003 names "Jetpack WindowManager"; it is already resolved transitively on `debugRuntimeClasspath` [VERIFIED: `./gradlew --offline :app:dependencies --configuration debugRuntimeClasspath` shows `androidx.window:window:1.5.0`] and its sources are in the Gradle cache, so declaring it explicitly needs no network |
| AndroidX Lifecycle ViewModel / StateFlow | 2.9.4 / coroutines 1.11.0 | State holders | Already used by `AppViewModel` |

Installation (one catalog entry, one `implementation`):
```kotlin
// gradle/libs.versions.toml
// [versions]  androidxWindow = "1.5.0"
// [libraries] androidx-window = { group = "androidx.window", name = "window", version.ref = "androidxWindow" }
// app/build.gradle.kts
implementation(libs.androidx.window)
```

**Version verification:** `androidx.window:window` and `window-core` 1.5.0 exist in `~/.gradle/caches/modules-2/files-2.1/androidx.window/` [VERIFIED: directory listing]. The `npm view` / `pip index` / `cargo search` commands do not apply (Maven ecosystem).

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Robolectric + `ui-test-junit4` (incl. `StateRestorationTester`) | 4.18.1 / 1.10.4 | JVM UI tests with forced window sizes and simulated recreation | `StateRestorationTester.android.kt` is in the cached `ui-test-junit4-android-1.10.4-sources.jar` [VERIFIED: `unzip -l`] |
| Haze / native `GlassBackend` | Haze 1.7.2, native default | Glass of the new panel | Reuse `GlassSurface`; do not touch the backend switch point |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `androidx.window:window` + own classifier | `androidx.compose.material3.adaptive:adaptive` (`currentWindowAdaptiveInfo()`) | The official Compose helper [CITED: developer.android.com/develop/adaptive-apps/guides/use-window-size-classes], but it is a new artifact with its own version train, not in the Gradle cache (needs network), and returns the same `WindowSizeClass` |
| `androidx.window:window` | `material3-window-size-class` (`calculateWindowSizeClass(activity)`) | Not in the cache either; same underlying metrics |
| `androidx.window:window` | `LocalConfiguration.screenWidthDp` | Zero dependency and matches the existing ADR-163 `WindowSignature` and the `LocalConfiguration` override used by `ActionsUiTest`/`SwipeRowTest`, but `screenWidthDp` is not the window bounds; ADR-003 asks for WindowManager. If the user prefers no new dependency this is acceptable (the 840/600 thresholds are far enough from 704/932 dp that the inset difference does not matter), but record it in an ADR |
| `rememberSaveable` for scroll | Scroll positions as plain ints in `AppViewModel` | Survives recreation regardless of composite keys, but adds state to the ViewModel; keep as the fallback if the `StateRestorationTester` spike fails |

## Package Legitimacy Audit

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| `androidx.window:window:1.5.0` | Google Maven (AndroidX) | years (AndroidX library, already a transitive dependency of the project's `material3 1.4.0`) | n/a | android.googlesource.com / `androidx/androidx` | Not checkable by the seam (`gsd-tools package-legitimacy check` supports only npm, pypi, crates: `Usage: gsd-tools package-legitimacy check --ecosystem <npm|pypi|crates>`) | Approved: it is already resolved in this project's dependency graph, not newly discovered. [VERIFIED: gradle dependencies output] |

**Packages removed due to [SLOP] verdict:** none.
**Packages flagged as suspicious [SUS]:** none. No new third-party package is recommended; only a version-catalog entry for a library already on the runtime classpath.

## Architecture Patterns

### System Architecture Diagram

```
                      Activity (recreated on fold/unfold; ViewModel survives)
                                      |
                  MainActivity.setContent -> DotmarkTheme -> AppRoot(viewModel)
                                      |
      settings.leftHanded ----------> ThumbSide (Start|End)          window metrics --> PaneLayout (ONE|TWO)
                                      |                                   |
                                      v                                   v
        +------------------ AdaptiveRoot: Row { ... } ------------------------------------+
        |  [NavPane]*      key("content") { Box(weight 2f or 1f) { ContentHost } }  [NavPane]* |
        |   * one of the two slots, only when PaneLayout==TWO and the state has a file:       |
        |     right-handed: nav LEFT (1f), content RIGHT (2f)                                 |
        |     left-handed : content LEFT (2f), nav RIGHT (1f)  (D-08)                         |
        +------------------------------------------------------------------------------------+
              |                                              |
   NavPane (GlassScreen + GlassSurface SHEET, backgroundSecondary)      ContentHost = today's AppRoot routing
     LazyColumn:                                                         Settings -> SettingsHost
      1 Pantallas (5 lists + Ritual "✓ hecho hoy")                       Ritual   -> RitualHost
      2 Tags     (TagChip, replace filter)                               Entries/Day -> Shell(list, rail, "+", sheets, notices, menu)
      3 Fechas   (months -> days)                                        state cards (no file) -> full width, no NavPane
      4 Archivos recientes (shared RecentRow)
              |  taps                                                         |  gestures / sheets
              v                                                               v
   AppViewModel: navigate(Screen) | onTagTap(tag) | onRecent(path)    TaskUseCases / EntryUseCases -> FileRepository
              |                                                               |
              +--> _screen, _views(ViewKey->ScreenView), daysIndex <----- repository.state (Loaded.model)
```

Entry points: the repository state (file model) and the user's taps. Fold/unfold only changes `PaneLayout`; no ViewModel state changes, which is what keeps the screen, filter, sheet targets and undo stack.

### Recommended Project Structure
```
app/src/main/java/dev/tonatiuham/dotmark/
├── domain/projection/
│   ├── Projections.kt        # + Projections.day(model, date, options)
│   └── DaysIndex.kt          # NEW pure: daysWithEntries(model) -> List<MonthGroup(yearMonth, days)>
├── ui/
│   ├── Screen.kt             # + data class Day(val date: LocalDate) : Screen
│   ├── AppViewModel.kt       # + leftHanded, daysIndex, activePath, onTagTap, vanish rule, generalized view key
│   ├── AppRoot.kt            # routing moves into ContentHost; AdaptiveRoot hosts it
│   ├── layout/
│   │   ├── PaneLayout.kt     # NEW: enum + pure classifier + rememberPaneLayout()
│   │   ├── AdaptiveRoot.kt   # NEW: Row with the fixed content slot
│   │   ├── NavPane.kt        # NEW: the left panel
│   │   ├── ThumbSide.kt      # NEW: enum Start/End + helpers
│   │   ├── Shell.kt          # + thumbSide
│   │   ├── ScreensMenu.kt    # + thumbSide; MenuEntry made internal and tag-parameterized
│   │   └── (HideOnScroll.kt unchanged)
│   ├── ritual/RitualScreen.kt  # + thumbSide
│   └── settings/SettingsScreen.kt  # RecentRow extracted to ui/components/RecentFileRow.kt
```

### Pattern 1: A structurally fixed content slot (continuity)
**What:** One `Row` used in both layouts; the existing host is composed in exactly one call site wrapped in `key("content")`, so its composite key hash does not depend on whether a nav pane exists or on which side it is.
**When to use:** Always, for LAY-05/SC-06. This is what makes `rememberLazyListState()` (which is `rememberSaveable` inside), the composer/edit/filter sheet fields and `SettingsScreen.editing` restore after the recreation that a fold causes.
**Why (verified):** without an explicit key the saved-state key is `currentCompositeKeyHashCode.toString(MaxSupportedRadix)` [VERIFIED: `RememberSaveable.kt:81-90`]; entering a group mixes the group key with the sibling index, except for groups that have an object key (`key(x)`), which mix `dataKey.hashCode()` and index 0 [VERIFIED: `ComposerImpl.kt:3091-3108`]. The `key` parameter of `rememberSaveable` is deprecated ("bypasses positional scoping") [VERIFIED: `RememberSaveable.kt:66-72`], so do not use it.
**Example:**
```kotlin
// Source: pattern derived from the verified composite-key rule above; names are proposals.
@Composable
fun AdaptiveRoot(
    layout: PaneLayout,            // ONE or TWO, already combined with "state has a file"
    thumbSide: ThumbSide,          // Start (left-handed) or End
    nav: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val twoPane = layout == PaneLayout.TWO
    Row(Modifier.fillMaxSize()) {
        // Right-handed: navigation on the left. Left-handed: navigation on the right (D-08).
        if (twoPane && thumbSide == ThumbSide.End) Box(Modifier.weight(1f).fillMaxHeight().testTag(NAV_PANE_TAG)) { nav() }
        key("content") {
            Box(Modifier.weight(if (twoPane) 2f else 1f).fillMaxHeight().testTag(CONTENT_PANE_TAG)) { content() }
        }
        if (twoPane && thumbSide == ThumbSide.Start) Box(Modifier.weight(1f).fillMaxHeight().testTag(NAV_PANE_TAG)) { nav() }
    }
}
```
`Row` weights 1f/2f give an exact, non-resizable 1/3 – 2/3 (ADR-091). Keep everything that is a "host" (Shell, RitualHost, SettingsHost, `Sheets`) inside `content`, so sheets are automatically anchored to the right pane's width (D-14): `GlassSheet` uses `Box(modifier.fillMaxSize())` of its parent [VERIFIED: `GlassSheet.kt`], and `Shell` puts `overlays` inside its own box.

### Pattern 2: `ThumbSide` instead of hard-coded `BottomEnd`
**What:** One enum computed once from `settings.leftHanded`, passed explicitly to `Shell`, `ScreensMenu` and `RitualScreen` (explicit parameter, not a `CompositionLocal`, so tests set it directly).
**Where it changes (all verified in this session):**
- `Shell.kt`: `AnimatedVisibility(... Modifier.align(Alignment.BottomEnd))` and the inner `Column(horizontalAlignment = Alignment.End)` become `BottomStart`/`Start` for left-handed. `railEnter/railExit` slide vertically, so they need no change.
- `ScreensMenu.kt`: `Modifier.align(Alignment.BottomEnd)`, `TransformOrigin(1f, 1f)` and `slideInHorizontally { fullWidth -> fullWidth / 4 }` mirror to `BottomStart`, `TransformOrigin(0f, 1f)` and `{ -fullWidth / 4 }` (D-09).
- `RitualScreen.kt`: `ExitButton(... Alignment.TopStart)` becomes `TopEnd`; `DecisionButtons(... Alignment.BottomEnd)` becomes `BottomStart`, and the `Row` order is reversed so the left-to-right order is Migrar, Cancelar, Hecha (D-10). Right-handed order stays Hecha, Cancelar, Migrar (ADR-175 point 61).
- Pane order in `AdaptiveRoot` (D-08).
- Swipe directions: **do not touch** `SwipeRow` / `swipeDirectionsFor` (D-11).
Use absolute `Start`/`End` for the `Alignment`; the app is Spanish (LTR). RTL locales would flip `Start`/`End` again; not a goal of this phase [ASSUMED].

### Pattern 3: Day projection and months index (pure domain)
**What:** `Projections.day(model, date, options)` returns a `ProjectedList` with every first-level entry whose `dateOf` equals `date` in file order and, recursively, its children (`model.childrenOf`), all with `isContext = false`; rows are built with the existing `RowFactory` so keys stay `epochDay|depth|rawText|occurrence`. `daysWithEntries(model)` collects `model.dateOf(i)` for lines whose kind is `LineKind.Entry` (so undated entries and malformed-only days never count: `dateOf` is null for headings, opaque lines and undated entries [VERIFIED: `JournalModel.kt` doc of `dateOf`]) and groups by `YearMonth`, newest month and newest day first (D-03).
**Example:**
```kotlin
// Source: modeled on Projections.recentDone / buildList (Projections.kt, read this session).
fun day(model: JournalModel, date: LocalDate): ProjectedList {
    val factory = RowFactory(model)
    val rows = ArrayList<EntryRow>()
    fun emit(i: Int, depth: Int) {
        rows += factory.row(i, depth, isContext = false)
        for (c in model.childrenOf(i)) emit(c, depth + 1)   // childrenOf never contains a MalformedEntry
    }
    for (i in 0 until model.size) {
        if (model.dateOf(i) == date && model.kindAt(i) is LineKind.Entry && model.isFirstLevel(i)) emit(i, 0)
    }
    return ProjectedList(model, rows)
}
```
Month headers need Spanish **full** month names ("Diciembre 2026"). `SpanishDates.MONTHS` holds the three-letter forms used in file headings, and `DateLabel.kt` deliberately avoids JDK formatters and locale; add a small constant array of the twelve full names next to it (D-03 leaves the format to Claude's discretion). Row label in the nav list: reuse `originalDateLabel(date, today)` (ADR-147).
`staysOn` in `RowOverrides.kt` must accept the day view: every kind stays (like `ListScreen.NOTAS -> { _ -> true }`).

### Pattern 4: ViewModel changes
- `Screen.Day(val date: LocalDate) : Screen` (data class, so `key(screen)` in `EntriesScreen` and the scroll state work as for lists).
- Generalize the per-screen view store: `_views` is `Map<ListScreen, ScreenView>` today and `views.getValue(...)` is called in `AppViewModel.content`, `AppViewModel.recentDone`, `AppRoot.EntriesScreen` and `AppRoot.Sheets`; `FilterSheetState(id, screen: ListScreen)` carries the same key. Introduce a `ViewKey` (the five lists plus the day view) and keep `ScreenView(filter, grouped)` unchanged (D-05).
- `onTagTap(tag)`: if the right pane shows an entry screen or the day view, replace that key's filter by `TagFilter(included = setOf(tag))`, or clear it if it is already the only included tag (D-06), keep `grouped`; if it shows the ritual or settings, `navigate(Screen.Home)` then set Pendientes' filter (D-07).
- Vanished selection (spec 14 §6): collect `repository.state`; when `_screen` is `Screen.Day(d)` and `d` is no longer in `daysWithEntries(model)`, set `_screen` to Home and clear Pendientes' filter. For tags see Open Question #4.
- `activePath: StateFlow<String?>`: the same mapping `SettingsViewModel.activePath` already has (Loaded/NotFound/ReadOnly/ReadFailed path); extract one shared function instead of duplicating it.
- `leftHanded: StateFlow<Boolean>` = `settings.map { it.leftHanded }`.
- `navigate(screen)` already records `previousScreen` only for Ritual/Settings; a `Screen.Day` stored as `previousScreen` works because it is just a value.

### Anti-Patterns to Avoid
- **Two separate composition branches for the content** (`if (twoPane) TwoPaneContent() else OnePaneContent()`): moves the host to a different composite key and silently loses saved scroll/sheet text on the recreation that every fold causes (Pitfall 1).
- **`rememberSaveable(key = ...)`**: deprecated in the shipped runtime-saveable; use the fixed-slot structure.
- **Holding a `LazyListState` instance in the ViewModel**: it references the old composition's remeasurement; if a fallback is needed, store plain `index` + `offset` ints and rebuild with `rememberLazyListState(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset)`.
- **Importing `androidx.*` in `domain/`**: `ArchitectureGuardTest.domainIsPure` fails the build; keep the classifier thresholds in `ui/layout` and the projections in `domain`.
- **Using `Dialog`/`Popup`/`DropdownMenu`** for anything new: `noSeparateWindowsInUi` forbids them (they break the native glass).
- **Mirroring swipe directions** with left-handed mode (D-11).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Window size class | Own dp comparison against magic numbers copied from docs | `androidx.window` `WindowSizeClass` constants (`WIDTH_DP_MEDIUM_LOWER_BOUND = 600`, `WIDTH_DP_EXPANDED_LOWER_BOUND = 840`) and `isWidthAtLeastBreakpoint` [VERIFIED: `WindowSizeClass.kt:98,146,149`] | One source of the breakpoints |
| Fold posture / hinge handling | `WindowInfoTracker`/`FoldingFeature` | Nothing: spec 14 §6 and ADR-025 say window size only, no tabletop | Posture is out of scope |
| State restoration test of fold | Manual `Activity` recreation scripts | `StateRestorationTester` (ui-test-junit4) and `ActivityScenario.recreate()` | Already on the test classpath |
| Tag chips, colors, sort | New chip/color code | `TagChip`, `tagAccent(name).color()`, `availableTags(model)` (alphabetical, ADR-151) | Stable colors are a spec 09 requirement |
| Screen entries row | A second copy of the menu entry | Make `MenuEntry` (private in `ScreensMenu.kt`) internal with a `testTag` parameter; reuse `RITUAL_MENU_ENTRY` and `RITUAL_DONE_TODAY_MARK` | Keeps `"✓ hecho hoy"` and the selected style identical |
| Recent files row | New row in the nav panel | Extract the private `RecentRow` of `SettingsScreen.kt` to a shared component | D-16 says "follows the Settings list exactly" |
| Day list rows | New row composables | `entryRows(...)`, `TaskRow`, `NoteRow`, `SwipeRow` through the existing `EntriesScreen` body | D-02: same rows, gestures, undo |
| File switch | New switching code | `AppViewModel.onRecent(path)` -> `EntryUseCases.switchFile` (clears the undo stack, no-op when it is already the active file) | ADR-141 |
| Glass panel | New blur code | `GlassScreen` + `GlassSurface(GlassLevel.SHEET, RectangleShape)` exactly as `SettingsScreen` does | Precedent ADR-176 point 69; backend switch stays at `DEFAULT_GLASS_BACKEND` |

**Key insight:** every behavior of the day view and of the pane content already exists; the phase is about re-hosting and mirroring, so any new bespoke list/row/blur code is a smell.

## Common Pitfalls

### Pitfall 1: Saved state lost across the layout flip
**What goes wrong:** After unfolding, the list is back at the top, the composer text/tags are gone, the settings time sheet closes. SC-06 and D-14 fail even though the ViewModel state is intact.
**Why it happens:** Activity recreation restores `rememberSaveable` by composite key; the key depends on every enclosing group (`ComposerImpl.kt:3091-3108`). A host that sits under `Row > Box > ...` in one layout and directly under the root in another gets a different key.
**How to avoid:** Pattern 1 (single fixed slot, `key("content")`); make the *only* structural difference between layouts the presence of the nav pane slots. Add the `StateRestorationTester` test below to the first plan, before the nav pane exists, with a fake nav slot.
**Warning signs:** a test that sets scroll/text, flips the layout flag, calls `emulateSavedInstanceStateRestore()` and finds the defaults.

### Pitfall 2: D-15 assumption is false on this device
**What goes wrong:** Inner screen in portrait (704.0 dp) stays one pane; or lowering the threshold silently makes the cover screen in landscape (751.2 x 475.4 dp) two-pane.
**Why it happens:** The wide Fold's inner display is 4:3-ish: 932.6 x 704.0 dp [VERIFIED: glass-motion.md:244]; the cover is 475.4 x 751.2 dp [VERIFIED: glass-motion.md:243]. Medium = 600 to 839 dp.
**How to avoid:** Open Question #1 before any classifier code. Keep the classifier a pure function with the thresholds as named constants so the answer is a one-line change plus an ADR.
**Warning signs:** a plan that hard-codes `>= 840` or `>= 600` without the user's answer.

### Pitfall 3: Left-handed notice collides with "+" and the rail
**What goes wrong:** The undo notice is anchored `BottomStart` with end padding that clears the "+" on the right (`AppRoot.kt`, `noticePosition`); with the rail and "+" at the bottom start, "Deshacer" sits on top of them. D-11 says the notice keeps its position.
**How to avoid:** Open Question #2; do not decide silently.

### Pitfall 4: Day view needs more than a new `Screen` value
**What goes wrong:** Filter sheet, active-filter row, `content`, `recentDone`, overrides and `ReadOnlyScreen` all assume `Screen.Entries`/`ListScreen`. Adding `Screen.Day` without generalizing them compiles in some places and silently drops the filter or shows the wrong title in others.
**How to avoid:** Grep list of call sites (all read this session): `AppViewModel.kt` (`projection`, `content`, `recentDone`, `currentListScreen`, `openFilter`, `applyView`, `clearFilter`, `FilterSheetState`), `AppRoot.kt` (`EntriesScreen`, `Sheets`, `ReadOnlyScreen`, the `shown is Screen.Entries` branches), `RowOverrides.kt` (`staysOn`), `EmptyStates.kt` (`emptyStateItem(ListScreen)`).

### Pitfall 5: Duplicate semantics in tests and TalkBack
**What goes wrong:** In two-pane there are two lists of screens (panel + menu) and "Pantallas" appears as a header and as the rail's content description; `SCREENS_MENU_ENTRY_TAG` would be shared by both.
**How to avoid:** Give panel entries their own test tag; keep the rail's `contentDescription` as the only "Pantallas" description; give the panel `heading()` semantics for section headers and a `paneTitle` consistent with ADR-180.

### Pitfall 6: The ritual restarts on recreation
**What goes wrong:** `RitualHost` calls `ritual.start()` on enter and `ritual.exit()` on dispose; a fold during the ritual disposes and recreates it, resetting `sawCards` and possibly turning a would-be "Completado" into "Empty" in a narrow window. The queue itself is derived from the file, so no decision is lost.
**How to avoid:** Accept (ADR-175 point 68 already accepts a similar edge) and test that a fold mid-ritual returns to the same first card; note it in the SUMMARY rather than redesigning the ritual.

### Pitfall 7: Chips are too small to tap
**What goes wrong:** `TagChip` is a `Text` with 4 dp vertical padding (about 24 dp tall), below the 48 dp minimum target (UI-SPEC: "chips that act" are at least 48 dp).
**How to avoid:** Wrap each chip in a 48 dp-high clickable box in the panel; do not change `TagChip` itself.

### Pitfall 8: The left panel's glass cost
**What goes wrong:** The panel is a second full-height blurred surface on a screen that already misses the 120 Hz budget (p90 8.8 ms native, 11.8 % of frames over) [CITED: .spec/research/glass-motion.md §6.5 as recorded in CONTEXT/01-05-SUMMARY].
**How to avoid:** Build it like `SettingsScreen` (flat background as glass source, content scrolls inside the surface), then measure on the Fold with the Phase 1 method (framestats deduplicated by `IntendedVsync`, p50/p90/p95, 120 Hz = 8.33 ms). If p90 exceeds the one-pane inner baseline by enough to cross the budget, raise it with the user (CONTEXT); do not remove the glass or switch backends silently.

## Code Examples

### Pure pane classifier (shape depends on Open Question #1)
```kotlin
// ui/layout/PaneLayout.kt  (no androidx import needed in the pure part; thresholds from window-core constants)
enum class PaneLayout { ONE, TWO }

/** D-15 as written. If the user picks another rule (Open Question #1) only this function changes. */
internal fun paneLayoutFor(widthDp: Float, heightDp: Float): PaneLayout =
    if (widthDp >= WIDTH_EXPANDED_DP) PaneLayout.TWO else PaneLayout.ONE

internal const val WIDTH_EXPANDED_DP = 840f   // = WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND

@Composable
fun rememberPaneLayout(): PaneLayout {
    val activity = LocalContext.current.findActivity()
    val configuration = LocalConfiguration.current          // re-read whenever the configuration changes
    return remember(configuration) {
        val metrics = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(activity)
        paneLayoutFor(metrics.widthDp, metrics.heightDp)   // bounds include system decorations [VERIFIED: WindowMetrics.kt doc]
    }
}
```
`AppRoot` should take `paneLayout: PaneLayout = rememberPaneLayout()` so tests force either layout without touching Robolectric's display (Phase 4 tests that call `AppRoot(viewModel)` then keep their one-pane behavior because Robolectric's default window is narrow [ASSUMED, confirm in the Wave 0 smoke test]).

### Fixed-slot restoration test (first test of the phase)
```kotlin
// app/src/test/.../ui/ContinuityTest.kt  (sketch)
@RunWith(RobolectricTestRunner::class) @Config(sdk = [36])
class ContinuityTest {
    @get:Rule val rule = createComposeRule()
    @Test fun scrollAndTextSurviveALayoutFlipAcrossRecreation() {
        val restoration = StateRestorationTester(rule)
        var layout by mutableStateOf(PaneLayout.ONE)
        restoration.setContent { AdaptiveRoot(layout, ThumbSide.End, nav = { Text("nav") }) { SaveableProbe() } }
        // type into the probe's rememberSaveable field and rememberLazyListState scroll, then:
        layout = PaneLayout.TWO
        restoration.emulateSavedInstanceStateRestore()
        // assert the same text and first visible item index
    }
}
```
[CITED: `StateRestorationTester` is the API the Android docs name for verifying `rememberSaveable` restoration, developer.android.com/develop/ui/compose/state-saving]

### Left-handed mirror assertions (Robolectric)
```kotlin
val plus = rule.onNodeWithContentDescription("Agregar").fetchSemanticsNode().boundsInRoot
assertTrue(plus.center.x < rootWidth / 2)                         // left-handed
val migrar = rule.onNodeWithText("Migrar").fetchSemanticsNode().boundsInRoot.left
val cancelar = rule.onNodeWithText("Cancelar").fetchSemanticsNode().boundsInRoot.left
val hecha = rule.onNodeWithText("Hecha").fetchSemanticsNode().boundsInRoot.left
assertTrue(migrar < cancelar && cancelar < hecha)                 // D-10 order
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `WindowSizeClass.compute(dpWidth, dpHeight)` | `BREAKPOINTS_V1.computeWindowSizeClass(widthDp, heightDp)` and `isWidthAtLeastBreakpoint(...)` (the old `compute` is `@Deprecated`) [VERIFIED: `WindowSizeClass.kt:210-222`] | window-core 1.4+/1.5 | Use the new API if the `WindowSizeClass` object is built at all; plain comparison against the constants is enough here |
| `rememberSaveable(key = ...)` | Positional scoping only; `key` parameter deprecated [VERIFIED: runtime-saveable 1.10.4] | recent runtime-saveable | Do not use explicit keys for continuity |
| Large/XL width breakpoints | Added 1200/1600 dp classes (`BREAKPOINTS_V2`) [CITED: developer.android.com/develop/adaptive-apps/guides/use-window-size-classes] | window-core 1.5 | Irrelevant here (inner screen max 932.6 dp) |
| Apps may lock orientation | For apps targeting API 36+, orientation/aspect/resizability restrictions are ignored on windows with smallest width >= 600 dp [CITED: developer.android.com/develop/ui/compose/layouts/adaptive/support-different-display-sizes] | Android 16 | The inner screen (smallest 704 dp) can be used in both orientations whatever the app wants; this app (targetSdk 37, no restrictions) must handle both |

**Deprecated/outdated:** Phase 4 D-05 (single list stretched across the inner screen) is replaced by this phase for the layouts that become two-pane.

## Runtime State Inventory

Not applicable (not a rename/refactor/migration phase). New persistent state: none. All new state is in memory (ViewModel) or saved instance state; the left-handed setting already exists in the preferences store (`AppSettings.leftHanded`, `PreferencesStore.setLeftHanded`).

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A physical fold/unfold on SM-F971B recreates `MainActivity` (the manifest declares no `configChanges`; platform doc says configuration changes recreate the activity unless handled) | Summary, Pitfall 1 | If the Activity is not recreated the fixed-slot design is still correct and simply unnecessary; low risk |
| A2 | Robolectric's default window is narrow enough that existing Phase 4 tests stay one-pane when `AppRoot` gains a default `paneLayout` | Code Examples | A few Phase 4 tests could start rendering a nav pane; mitigated by the Wave 0 smoke run of the whole suite |
| A3 | RTL locales are not a goal; absolute `Start`/`End` mirroring is enough | Pattern 2 | A user with an RTL system language would get double flipping; the app is Spanish-only (spec) |
| A4 | `adb shell cmd device_state state <n>` may allow scripted fold/unfold on the Fold for UAT | Environment Availability | If unsupported the UAT is a manual physical fold (already the plan) |
| A5 | The glass cost of the left panel is acceptable | Pitfall 8 | Unknown until measured; Plan includes a measurement and a raise-to-user rule |
| A6 | Landscape inner screen with a side 3-button navigation bar still yields a window >= 840 dp (932.6 dp minus about 48 dp) | Open Question #1 | Only matters if option A is chosen |

## Open Questions

1. **BLOCKING - D-15: the inner screen is Medium width in portrait.**
   - What we know: inner 2448 x 1848 px at 420 dpi = 932.6 x 704.0 dp; outer 1248 x 1972 px = 475.4 x 751.2 dp [VERIFIED: glass-motion.md:243-244]. Breakpoints: Compact < 600, Medium 600 to 839, Expanded >= 840 [VERIFIED: window-core `WindowSizeClass.kt:146,149`]. So inner landscape (932.6) is Expanded, inner portrait (704.0) is Medium, outer portrait (475.4) is Compact and outer landscape (751.2 wide x 475.4 high) is Medium. No device is attached now, so this is computed from the recorded measurements, not re-measured (`adb devices -l` lists nothing).
   - What's unclear: whether the user wants two panes on the inner screen in portrait too, and how to keep the cover screen in landscape one-pane.
   - Options for the user (CLAUDE.md rule 3; do not choose silently):
     - **A.** Keep D-15 as written (width >= 840 dp): two panes only on the inner screen in landscape; inner portrait keeps the Phase 4 single list (LAY-04 "Inner screen: two panels" would not hold in portrait).
     - **B.** Two panes when both window width and window height are >= 600 dp (the platform's own large-screen test, smallest width >= 600): inner portrait (704 x 933) and landscape (933 x 704) are two-pane; cover (475 x 751 and 751 x 475) and split-screen halves (about 466 wide) stay one-pane. This is not a pure `WindowSizeClass` rule, so it needs an ADR that amends D-15/ADR-003. In portrait the panes are 234.7 dp / 469.3 dp; "Ritual de migración" plus "✓ hecho hoy" will not fit on one line in the 235 dp panel, so a wrap or ellipsis rule is also needed (item #8).
     - **C.** Width >= 600 dp only: simplest, but the cover screen in landscape (751 dp) becomes two-pane in a 475 dp high window, which contradicts LAY-01 "passport mode" and the Compose guidance that two panes are impractical in compact height [CITED: developer.android.com/develop/adaptive-apps/guides/use-window-size-classes].
   - Recommendation: B, pending the user's answer.

2. **Left-handed undo notice vs "+" and rail (D-11 vs geometry).** The notice is `BottomStart` with end padding of `AddButtonSize + Spacing.lg * 2` to clear the right-hand stack (`AppRoot.kt` `noticePosition`). With the stack at the bottom start the notice overlaps it. Recommended resolution: keep the notice anchored at the bottom start but swap the clearing padding to the start side in left-handed mode (it then sits right of the "+", same anchor). Needs the user's confirmation because D-11 says the notice "keeps its position" and the deferred idea about mirroring "Deshacer" was declined.

3. **Day-view filter slot.** "Per screen like any list" is ambiguous for `Screen.Day(date)`: one shared filter slot for all days, or one per date. Recommendation: one shared slot (a tag tapped in the panel then follows the user from day to day; no unbounded map). Needs confirmation (it decides the `ViewKey` shape).

4. **Scope of the vanished-tag rule (spec 14 §6 vs spec 09 §6).** Spec 09 says a vanished filtered tag is removed from the filter (implemented: `prunedTo`). Spec 14 says if the **left-panel selection** (tag or day) disappears, return to Pendientes without filter. For a day this is clear. For a tag the app does not remember that the filter came from the panel. Recommendation: keep a `leftTag: String?` in the ViewModel set by `onTagTap`, cleared by any other filter change or navigation; when that tag vanishes, go to Pendientes and clear its filter; otherwise keep today's prune behavior. Needs the user's confirmation and an ADR.

5. **What the day view lists.** D-01 lists pending, done, migrated, cancelled, unknown and notes ("valid entries"). Malformed entries (`MalformedEntry`) are not named. Recommendation: exclude them (the day index also ignores malformed-only days); they stay reachable from the format-problems banner. The date line under each row (`originalDateLabel`) is redundant inside a day view; recommend keeping the shared rows unchanged (D-02 says same rows). Confirm.

6. **States without a file.** D-13/D-15 do not say what the two-pane layout does for first use, no permission, file not found and read error (no rail today) or for Settings reached in those states. Recommendation: nav pane only when the repository state is Loaded, Loading (with previous content) or ReadOnly; the state cards stay full width. In ReadOnly the panel shows Screens (the ritual entry only closes, ADR-177 point 88) and recents, with empty Tags and Fechas.

7. **D-16 wording vs code.** D-16 says a file switch "resets selections and filters as a file switch does today". In the code a switch only clears the undo stack and the filters are pruned to the tags of the new file; the current screen, per-screen filter and scroll positions are not reset (`EntryUseCases.switchFile`, `AppViewModel.init`). A `Screen.Day` of the old file would hit the vanish rule and go to Pendientes. Confirm that "as today" (prune, no reset) is intended, and that "dimmed with their message" means "dimmed with the Quitar button" since ADR-176 point 73 says there is no "No disponible" text.

8. **Panel text fit at 235 dp (only if #1 = B).** Wrap or ellipsize rule for long entries in the 1/3 pane.

9. **UI contract.** The roadmap marks this phase "UI hint: yes". The Phase 4 UI-SPEC closes the accent list (`04-UI-SPEC.md` lines 123-130: "no other element uses accent"), so highlighting the selected tag, day or file in the panel needs either the `selection` role (as ADR-174 point 55 did) or an amendment. Panel padding, section header style, month header style and dividers are also unspecified. Recommendation: run `/gsd-ui-phase 5` and produce `05-UI-SPEC.md` before `/gsd-plan-phase`.

10. **Glass frame budget with the panel** is unknown until measured on the device (A5).

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK (Android Studio JBR) | Gradle | yes | `/usr/local/android-studio/jbr` (used by the proven command) | - |
| Android SDK | build | yes | `/home/tona/Android/Sdk` | - |
| Gradle offline build and unit tests | all JVM work | yes | `./gradlew --offline :app:testDebugUnitTest --tests '*HideOnScrollTest'` finished `BUILD SUCCESSFUL in 3s` this session | - |
| `androidx.window:window` 1.5.0 | classifier | yes (cached, on runtime classpath) | 1.5.0 | `LocalConfiguration` (see Alternatives) |
| `material3-adaptive`, `material3-window-size-class` | not recommended | no (not in the Gradle cache) | - | not needed |
| `adb` | device runs | yes | `/home/tona/Android/Sdk/platform-tools/adb` | - |
| Z Fold device | UAT, frame measurement | **no device attached now** (`adb devices -l` empty) | SM-F971B recorded in Phase 1/4 | Human checkpoint: ask the user to connect and unfold |

**Missing dependencies with no fallback:** none for coding. The device checkpoint needs the user to attach the Fold (`am instrument` exits 0 even on failure: success is a final `OK (N tests)` with N > 0, `04-VALIDATION.md`).
**Missing dependencies with fallback:** none.

Build/test commands proven (Phase 4, re-run this session): `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest --tests '<pattern>'`. Do not pipe Gradle through `tail` in plans (hides the exit status). `.planning/config.json` does not exist, so Nyquist validation is treated as enabled.

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2, Robolectric 4.18.1 (`sdk=36`, `app/src/test/resources/robolectric.properties`), Compose `ui-test-junit4` 1.10.4, kotlinx-coroutines-test 1.11.0 |
| Config file | `app/build.gradle.kts` (`unitTests.isIncludeAndroidResources = true`), `app/src/test/resources/robolectric.properties` |
| Quick run command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests '<pattern>'` |
| Full suite command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| Device | `./gradlew :app:connectedDebugAndroidTest` or `am instrument`; success = `OK (N tests)` with N > 0 |

### Phase Requirements -> Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| LAY-04 | Classifier: width/height to ONE/TWO at 704.0, 932.6, 751.2x475.4, 475.4x751.2 and the threshold edges (per #1) | unit | `--tests '*PaneLayoutTest'` | Wave 0 |
| LAY-04 | Panes are 1/3 and 2/3 of the width (+-1 px), content pane hosts the entries, settings and ritual, nav pane stays composed | Robolectric UI | `--tests '*TwoPaneLayoutTest'` | Wave 0 |
| LAY-04 | Panel sections in order Pantallas, Tags, Fechas, Archivos recientes; ritual shows "✓ hecho hoy" when due; taps navigate, filter, open a day, switch file | Robolectric UI | `--tests '*NavPaneTest'` | Wave 0 |
| LAY-04 | `Projections.day`: all states and notes in file order, children under parents, duplicate headings, undated and malformed-only days excluded | unit | `--tests '*DayProjectionTest'` | Wave 0 |
| LAY-04 | `daysWithEntries`: grouped by month, newest first, future migration days included, full Spanish month names | unit | `--tests '*DaysIndexTest'` | Wave 0 |
| LAY-04 | `onTagTap` D-05..D-07 (replace, toggle off, grouped unchanged, ritual/settings opens Pendientes filtered); day filter slot; day vanishes -> Pendientes without filter; tag vanish per #4 | unit (ViewModel) | `--tests '*LeftPanelSelectionTest'` | Wave 0 |
| LAY-04 | Recents row: active file marked, unavailable dimmed and not clickable, tap calls `switchFile` and clears the undo stack | Robolectric UI + existing `EntryUseCasesTest` | `--tests '*NavPaneTest' --tests '*EntryUseCasesTest'` | partly (UseCases test exists) |
| LAY-05 | `rememberSaveable` state (scroll index, composer text/tags, filter-sheet selection, settings time sheet) survives a one-pane/two-pane flip with simulated recreation | Robolectric UI (`StateRestorationTester`) | `--tests '*ContinuityTest'` | Wave 0 |
| LAY-05 | ViewModel state (screen, filter, day view, edit/composer targets, undo stack) unchanged by a layout flip | Robolectric UI | `--tests '*ContinuityTest'` | Wave 0 |
| LAY-05 | Swipe in progress is cancelled by a window-size change and writes nothing (ADR-163) in the content pane | Robolectric UI | `--tests '*SwipeRowTest' --tests '*ActionsUiTest'` (exist) + a content-pane case in `*ContinuityTest` | partly exists |
| LAY-05 | Window size, not device: split-screen half stays one-pane | unit/UI | `--tests '*PaneLayoutTest'` | Wave 0 |
| LAY-06 | Left-handed: "+" and the three rail buttons in the left half; menu panel opens from the left edge; panes mirrored on two-pane; one-pane and two-pane | Robolectric UI | `--tests '*LeftHandedTest'` | Wave 0 |
| LAY-06 | Ritual left-handed: order Migrar, Cancelar, Hecha at the bottom start; "Salir" at the top end; right-handed unchanged | Robolectric UI | `--tests '*LeftHandedTest' --tests '*RitualScreenTest'` (exists) | partly |
| LAY-06 | Swipe directions are not mirrored | Robolectric UI | `--tests '*SwipeRowTest'` | exists (add a left-handed case) |
| SC-06 | On the Fold: fold/unfold with scroll mid-list, filter, day view, open sheet, ritual mid-queue keeps screen/scroll/selection | device + manual UAT | `InnerScreenInstrumentedTest` + `05-UAT.md` | Wave 0 / human |
| SC-07 | Thumb reach with both thumbs (outer and inner) | manual UAT on the device | `05-UAT.md` | human |
| (guard) | No `androidx.*` in `domain/`, no new file-mutating API, no separate windows | unit | `--tests '*ArchitectureGuardTest'` | exists |

### Sampling Rate
- **Per task commit:** the narrow `--tests` pattern of the touched area (~30 s each).
- **Per wave merge:** `:core:test :app:testDebugUnitTest` (core 317 + app 606 tests were green at the end of Phase 4, `04-VALIDATION.md`).
- **Phase gate:** full suite green, the Z Fold instrumented run `OK (N tests)`, and the human UAT of fold/unfold, left-handed and the frame-budget measurement before `/gsd-verify-work`.

### Wave 0 Gaps
- [ ] `ContinuityTest.kt` with the `StateRestorationTester` spike (proves Pattern 1 before building on it)
- [ ] `PaneLayoutTest.kt` (after Open Question #1)
- [ ] `DayProjectionTest.kt`, `DaysIndexTest.kt` (domain, no Android)
- [ ] `LeftPanelSelectionTest.kt`, `NavPaneTest.kt`, `TwoPaneLayoutTest.kt`, `LeftHandedTest.kt`
- [ ] `InnerScreenInstrumentedTest.kt` (androidTest; uses its own `dotmark-instrumented-<UUID>` directory like `OuterScreenInstrumentedTest`, never the live journal)
- [ ] Catalog entry and `implementation(libs.androidx.window)` (offline-resolvable)
- [ ] Frame-budget measurement procedure reused from `.spec/research/glass-motion.md` §6.2 (framestats via `dumpsys gfxinfo`, deduplicated by `IntendedVsync`, 120 Hz = 8.33 ms), compared against the one-pane inner baseline
- [ ] Tests never read or write `~/documents/notas/bullet-journal.md` or `fixtures/private/`

## Security Domain

`security_enforcement` is not set to false (no `.planning/config.json`), so this section applies. The phase adds no network, no accounts and no new file write path.

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | - |
| V3 Session Management | no | - |
| V4 Access Control | no | Single-user local app; all-files access already handled in Phase 3/4 |
| V5 Input Validation | yes (light) | Day and tag arguments come from the parsed model (`LocalDate`, uppercase tag names), never from free text; `onRecent(path)` only receives paths from `repository.recentFiles`; `switchFile` already rejects non-existing paths (`FILE_NOT_FOUND`) |
| V6 Cryptography | no | - |
| V12 Files and resources | yes | No new write path: the day view writes only through `TaskUseCases`/`EntryUseCases` and `FileRepository` (`ArchitectureGuardTest.onlyFileOpsMutatesFiles`); tests use temp directories only |

### Known Threat Patterns for this stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Write built from a stale model after a layout flip or an externally removed day | Tampering | Row actions already carry `list.model` and go through the verified pipeline that re-reads and discards when the line changed (spec 04 §3.5); the vanish rule only changes the screen |
| Leaking journal text through logs while debugging the new panel | Information disclosure | `noLoggingInUiOrDomain` guard; no logging in `ui/`/`domain/` |
| Dropping the user into a stale file after switching from the panel | Tampering | Use `switchFile` (clears the undo stack first, generation guard in `UndoStack`) |

## Sources

### Primary (HIGH confidence)
- In-repo source read this session: `AppRoot.kt`, `AppViewModel.kt`, `Screen.kt`, `Shell.kt`, `ScreensMenu.kt`, `ActionRail.kt`, `AddButton.kt`, `HideOnScroll.kt`, `RitualScreen.kt`, `RitualViewModel.kt`, `SettingsScreen.kt`, `SettingsViewModel.kt`, `GlassSurface.kt`, `GlassBackend.kt`, `NativeGlassBackend.kt`, `GlassSheet.kt`, `Projections.kt`, `EntryRow.kt`, `DateLabel.kt`, `RowOverrides.kt`, `AvailableTags.kt`, `TagFilter.kt`, `TagChip.kt`, `EntryList.kt`, `AppContainer.kt`, `RepositoryState.kt`, `AppSettings.kt`, `Recents.kt`, `AndroidManifest.xml`, `ArchitectureGuardTest.kt`, `libs.versions.toml`, `app/build.gradle.kts`
- Specs: `.spec/14-foldable-layout.md`, `.spec/09-tags.md`, `.spec/10-migration-ritual.md` (grep), `.spec/15-settings.md` (grep), `.spec/01-design.md` (grep), `.spec/decisions.md` ADR-003, 024, 025, 064, 091, 163, 167, 175-180, `.spec/research/glass-motion.md` lines 236-247
- Library sources from the Gradle cache: `androidx.compose.runtime:runtime-saveable-android-1.10.4-sources.jar` (`RememberSaveable.kt`), `runtime-android-1.10.4-sources.jar` (`ComposerImpl.kt:3091-3108`), `androidx.window:window-core-android-1.5.0-sources.jar` (`WindowSizeClass.kt`, `WindowSizeClassSelectors.kt`), `androidx.window:window-1.5.0-sources.jar` (`WindowMetrics.kt`, `WindowMetricsCalculator.kt`), `ui-test-junit4-android-1.10.4-sources.jar` (`StateRestorationTester`)
- `./gradlew --offline :app:dependencies --configuration debugRuntimeClasspath` and `:app:testDebugUnitTest --tests '*HideOnScrollTest'` (BUILD SUCCESSFUL)

### Secondary (MEDIUM confidence)
- [Use window size classes](https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes): breakpoints 600/840/1200/1600, `currentWindowAdaptiveInfo()`
- [Support different display sizes](https://developer.android.com/develop/ui/compose/layouts/adaptive/support-different-display-sizes): decide layout from window metrics, hoist state so it survives size changes, Android 16 orientation/resizability note
- [Save UI state in Compose](https://developer.android.com/develop/ui/compose/state-saving): configuration changes recreate the activity; `rememberSaveable`/ViewModel split; `StateRestorationTester`

### Tertiary (LOW confidence)
- None used for recommendations. The Z Fold orientation behavior is derived from recorded measurements, not from a device run in this session.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - one already-resolved dependency, versions read from the dependency graph
- Architecture: HIGH for the fixed-slot continuity pattern (composite-key rule read in the runtime source); MEDIUM for how many existing call sites the `ViewKey` generalization touches (listed, not compiled)
- Pitfalls: HIGH for 1, 3, 4, 7; MEDIUM for 8 (cost unmeasured)
- Device facts (D-15): MEDIUM - recorded measurements of this exact device, computed not re-measured

**Research date:** 2026-12-06
**Valid until:** 2027-01-05 (30 days; stack is stable; re-check only if the Compose BOM is bumped)
