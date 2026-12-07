# Phase 5: Inner Screen - Pattern Map

**Mapped:** 2026-12-06
**Files analyzed:** 17 (7 new, 10 modified)
**Analogs found:** 16 / 17

All analog paths are git-tracked under `app/src/main/java/dev/tonatiuham/dotmark/` (abbreviated `…/` below) and `app/src/test/java/dev/tonatiuham/dotmark/`. Line numbers refer to the worktree at mapping time.

**Blocking input for the planner:** RESEARCH Open Question #1 (D-15: inner screen is 704 dp wide in portrait, which is Medium) must be answered by the user before `PaneLayout.kt` is planned. The classifier is a pure function so the answer is a one-line change.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `…/ui/layout/PaneLayout.kt` (new) | utility + hook | transform | `…/ui/layout/HideOnScroll.kt` (pure logic + `remember…` composable) | role-match |
| `…/ui/layout/AdaptiveRoot.kt` (new) | component (layout) | request-response | `…/ui/layout/Shell.kt` (`GlassScreen` slots) + RESEARCH Pattern 1 | partial |
| `…/ui/layout/NavPane.kt` (new) | component | event-driven (taps) | `…/ui/settings/SettingsScreen.kt` (glass column) + `…/ui/layout/ScreensMenu.kt` (`MenuEntry`) | role-match |
| `…/ui/layout/ThumbSide.kt` (new) | utility | transform | `…/ui/Screen.kt` (small enum/sealed + helper) | partial |
| `…/ui/components/RecentFileRow.kt` (new, extracted) | component | request-response | `…/ui/settings/SettingsScreen.kt` `RecentRow` (369-397) | exact (move) |
| `…/domain/projection/DaysIndex.kt` (new) | utility (pure domain) | transform | `…/domain/tags/AvailableTags.kt` | exact |
| `…/domain/projection/Projections.kt` (mod: `day`) | service (projection) | transform | same file `buildList` + `RowFactory` (100-213) | exact |
| `…/ui/Screen.kt` (mod: `Day`) | model | n/a | same file `Entries` (207) | exact |
| `…/ui/AppViewModel.kt` (mod) | store/viewmodel | CRUD (state flows) | same file `applyView`/`clearFilter`/`init` (160-180, 324-336) | exact |
| `…/ui/AppRoot.kt` (mod: ContentHost, AdaptiveRoot) | component (routing) | request-response | same file `AppRoot` (109-158) | exact |
| `…/ui/layout/Shell.kt` (mod: thumbSide) | component | request-response | same file (154-173) | exact |
| `…/ui/layout/ScreensMenu.kt` (mod: thumbSide, `MenuEntry` internal) | component | request-response | same file (120-130, 161-197) | exact |
| `…/ui/ritual/RitualScreen.kt` (mod: thumbSide) | component | request-response | same file (101-117, 194-203) | exact |
| `…/ui/RowOverrides.kt` (mod: `staysOn`) | utility | transform | same file | exact |
| `…/ui/lists/EmptyStates.kt` (mod: day empty state) | component | request-response | same file `emptyStateItem(ListScreen)` | exact |
| `gradle/libs.versions.toml` + `app/build.gradle.kts` (mod) | config | n/a | existing catalog entries | exact |
| Tests: `ContinuityTest`, `DaysIndexTest`, `TwoPaneLayoutTest`, `LeftHandedTest`, `PaneLayoutTest` (new) | test | request-response | `app/src/test/.../ui/ShellLayoutTest.kt`, `RitualScreenTest.kt`, `HideOnScrollTest.kt` | role-match |

## Pattern Assignments

### `…/domain/projection/Projections.kt` : add `Projections.day` (projection, transform)

**Analog:** same file, `buildList` + `RowFactory` (lines 100-213 as read).

**Core pattern to copy** (emit recursion, `buildList` lines ~130-140):
```kotlin
val factory = RowFactory(model)
val rows = ArrayList<EntryRow>()
fun emit(i: Int, depth: Int, context: Boolean) {
    rows += factory.row(i, depth, context)
    for (c in model.childrenOf(i)) { ... emit(c, depth + 1, ...) }
}
return ProjectedList(model, rows)
```
**Row keys** come only from `RowFactory.row(i, depth, isContext)`: `"$keyPrefix${epochDay}|$depth|${rawText}|$occurrence"`. Never use the bare line index. `RowFactory` is `internal`, so `day` must live in `Projections` (or the same module).
**Filter for roots:** `model.dateOf(i) == date && model.kindAt(i) is LineKind.Entry && model.isFirstLevel(i)` (file order, so no sort; contrast with `newestFirst`). Use `LineKind.Entry` so `MalformedEntry` is excluded (RESEARCH Open Question #5).
**Validation:** `model.dateOf(i)` is null for headings, opaque lines and undated entries; guard with `?: continue` as `buildList` does.

---

### `…/domain/projection/DaysIndex.kt` (new, pure domain, transform)

**Analog:** `…/domain/tags/AvailableTags.kt`.

**Imports / purity** (`ArchitectureGuardTest.domainIsPure`: no `androidx.*` in `domain/`):
```kotlin
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
```
**Core pattern** (AvailableTags lines 12-19):
```kotlin
fun availableTags(model: JournalModel): List<String> {
    val names = HashSet<String>()
    for (i in 0 until model.size) {
        val kind = model.kindAt(i)
        if (kind is LineKind.Entry && model.dateOf(i) != null) kind.tags.mapTo(names) { it.normalized() }
    }
    return names.sortedWith(ROOT_ORDER)
}
```
Copy the loop shape: collect `model.dateOf(i)` into a `HashSet<LocalDate>` for `LineKind.Entry` lines, then group by `YearMonth`, sorted descending (months and days). KDoc cites the ADR/spec rule as AvailableTags does. Full Spanish month names ("Diciembre"): add a 12-name array next to `…/domain/projection/DateLabel.kt` (which uses 3-letter `SpanishDates.MONTHS`; no JDK formatters).

---

### `…/ui/Screen.kt` : add `Screen.Day`

**Analog:** same file line 207.
```kotlin
sealed interface Screen {
    data class Entries(val list: ListScreen) : Screen
    data object Ritual : Screen
    data object Settings : Screen
```
Add `data class Day(val date: LocalDate) : Screen` (data class so `key(screen)` for scroll state works). Title helper: reuse `originalDateLabel(date, today)` from `DateLabel.kt` (ADR-147), not a new formatter. `displayName()` extension (222-228) is the pattern for any new name helper.

---

### `…/ui/AppViewModel.kt` : `ViewKey`, `onTagTap`, vanish rule, `activePath`, `leftHanded`, `daysIndex`

**Analog:** same file.

**Per-screen view store to generalize** (lines 154-161):
```kotlin
private val _views = MutableStateFlow(ListScreen.entries.associateWith { ScreenView() })
val views: StateFlow<Map<ListScreen, ScreenView>> = _views.asStateFlow()
```
Call sites that use `views.getValue(list)`: `content` (193-195), `recentDone` (219-221), `applyView` (324-329), `clearFilter` (333-336), `AppRoot.EntriesScreen` (`views.getValue(screen.list)`), `AppRoot.Sheets`, `FilterSheetState`. Generalize all together (RESEARCH Pitfall 4); keep `data class ScreenView(val filter: TagFilter = TagFilter(), val grouped: Boolean = false)` (line 751) unchanged.

**Reducer pattern for `onTagTap`** (copy the `_views.update { it + (key to ...) }` idiom from `clearFilter`):
```kotlin
fun clearFilter() {
    val list = currentListScreen() ?: return
    _views.update { it + (list to it.getValue(list).copy(filter = TagFilter())) }
}
```
**Background collector pattern for the vanish rule and `daysIndex`** (init, lines 168-178):
```kotlin
viewModelScope.launch {
    container.repository.state
        .map { state -> if (state is RepositoryState.Loaded) availableTags(state.model).toSet() else null }
        .flowOn(Dispatchers.Default)
        .filterNotNull()
        .collect { available -> _views.update { ... prunedTo(available) } }
}
```
Add a similar collector: if `_screen.value is Screen.Day` and its date is not in `daysWithEntries(model)`, set `_screen` to `Screen.Home` and clear Pendientes' filter. Expose `daysIndex` like `suggestions` (line 279, `repository.state` mapped on `Dispatchers.Default`, `stateIn`).

**`navigate`** (line 495-496): `if ((screen == Screen.Ritual || screen == Screen.Settings) && _screen.value != screen) previousScreen = _screen.value`. `Screen.Day` works as a `previousScreen` value unchanged.

**`activePath`:** extract the `when(state)` mapping from `SettingsViewModel.kt` lines 84-95 into a shared function (do not duplicate):
```kotlin
is RepositoryState.Loaded -> state.path
is RepositoryState.NotFound -> state.path
is RepositoryState.ReadOnly -> state.path
is RepositoryState.ReadFailed -> state.path
RepositoryState.Loading, RepositoryState.NoFile, RepositoryState.NoPermission -> null
```
**`onRecent(path)`** exists (line 109) and reuses `EntryUseCases.switchFile`; the nav pane only calls it.

---

### `…/ui/AppRoot.kt` : extract `ContentHost`, add `AdaptiveRoot`

**Analog:** same file, `AppRoot` routing (lines 109-158, shown above).

Pattern to keep: the `when (state)` routing (`SettingsHost`, `RitualHost`, `EntriesScreen`, `LoadingBar`, `StateScreen`, `ReadOnlyScreen`) moves verbatim into a `ContentHost(...)` composable called from exactly one place inside `key("content")` (RESEARCH Pattern 1). Keep `BackHandler(enabled = sheetOpen || discardOpen || menuOpen || screen != Screen.Home)` at the root. Add `paneLayout: PaneLayout = rememberPaneLayout()` as a parameter of `AppRoot` so tests force a layout. Add `is Screen.Day` branches wherever `shown is Screen.Entries` appears (lines 137, 149, and `ReadOnlyScreen` 196-198).

**Scroll state** (line 271): `val listState = key(screen) { rememberLazyListState() }`. Keep it inside the fixed slot; it is `rememberSaveable`-based, so its composite key must be identical across layouts (RESEARCH Pitfall 1). Do not use `rememberSaveable(key=...)` (deprecated).

**Undo notice position** (lines 356-360):
```kotlin
val noticePosition = Modifier
    .align(Alignment.BottomStart)
    .imePadding().navigationBarsPadding()
    .padding(start = Spacing.lg, bottom = Spacing.lg, end = AddButtonSize + Spacing.lg * 2)
```
Left-handed collision: RESEARCH Open Question #2 (user must confirm swapping the clearing padding to `start`). The same block is repeated at lines ~214 (ReadOnly), 477 (Ritual) and 537 (Settings).

---

### `…/ui/layout/Shell.kt` : add `thumbSide`

**Analog:** same file lines 154-173.
```kotlin
AnimatedVisibility(
    visible = hide.shown,
    modifier = Modifier.align(Alignment.BottomEnd),
    enter = railEnter(), exit = railExit(),
) {
    Column(
        modifier = Modifier.navigationBarsPadding().padding(Spacing.lg).then(behind),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(RailStackGap),
    ) { ActionRail(...); AddButton(onClick = onAdd, enabled = writesEnabled) }
}
```
Change only `Alignment.BottomEnd` to `BottomStart` and `Alignment.End` to `Alignment.Start` when `thumbSide == Start`. `railEnter/railExit` slide vertically: unchanged. `listBottomPadding` unchanged. `Shell` takes an explicit `thumbSide: ThumbSide = ThumbSide.End` parameter (default keeps existing tests passing).

---

### `…/ui/layout/ScreensMenu.kt` : mirror + share `MenuEntry`

**Analog:** same file.
Mirroring points (lines 120-130):
```kotlin
val towardRail = TransformOrigin(1f, 1f)            // Start: TransformOrigin(0f, 1f)
modifier = Modifier.align(Alignment.BottomEnd),     // Start: Alignment.BottomStart
slideInHorizontally(...) { fullWidth -> fullWidth / 4 }   // Start: -fullWidth / 4
slideOutHorizontally(...) { fullWidth -> fullWidth / 4 }  // Start: -fullWidth / 4
```
**`MenuEntry`** (161-197, `private`): make `internal` and add a `tag: String = SCREENS_MENU_ENTRY_TAG` parameter so `NavPane` reuses the selected style (`colors.selection` background + 4x24 dp `colors.accent` marker), the 48 dp `heightIn(min = EntryMinHeight)`, `selectable(role = Role.Tab)` and the `trailing` slot. Reuse `RITUAL_MENU_ENTRY` and `RITUAL_DONE_TODAY_MARK` constants (60-63). Panel entries need their own test tag (RESEARCH Pitfall 5).

---

### `…/ui/ritual/RitualScreen.kt` : mirror (D-10)

**Analog:** same file, lines 101-117 and 194-203.
```kotlin
ExitButton(onExit, Modifier.align(Alignment.TopStart))          // left-handed: TopEnd
DecisionButtons(..., modifier = Modifier.align(Alignment.BottomEnd))  // left-handed: BottomStart
// DecisionButtons Row (right-handed order):
DecisionButton(RITUAL_ACTION_DONE, ...); DecisionButton(RITUAL_ACTION_CANCEL, ...); DecisionButton(RITUAL_ACTION_MIGRATE, ...)
```
Left-handed order left-to-right: Migrar, Cancelar, Hecha (reverse the three calls). `ExitButton` appears at lines 101 and 117 (two call sites; both must flip). Add `thumbSide: ThumbSide = ThumbSide.End` parameter after `onExit`.

---

### `…/ui/layout/NavPane.kt` (new, glass panel with four sections)

**Primary analog:** `…/ui/settings/SettingsScreen.kt` (glass screen/surface of a scrolling column; ADR-176 precedent) and `ScreensMenu.kt` for entries. Use `GlassScreen` + `GlassSurface(level = GlassLevel.SHEET, shape = RectangleShape)` with `backgroundSecondary`; see `Shell.kt` lines 110-112 for the `GlassScreen(modifier = modifier.fillMaxSize().background(colors.background), list = {...}, overlays = {...})` shape.

**Imports pattern** (ScreensMenu.kt lines 44-54):
```kotlin
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
```
**Section headers:** `…/ui/components/SectionHeader.kt` (use with `semantics { heading() }` as in `Shell.kt` 133).
**Tags:** `TagChip(name, color)` (`…/ui/components/TagChip.kt` 18-27) with `tagAccent(name).color()` (AppRoot line ~275 `val tagColor = { name: String -> tagAccent(name).color() }`); tags from `availableTags(model)`. `TagChip` is ~24 dp tall: wrap in a 48 dp clickable box (RESEARCH Pitfall 7), do not edit `TagChip`.
**Recents:** shared `RecentFileRow` (below), `recentFiles.take(MAX_LISTED_RECENTS)` as in SettingsScreen line 353.
**Dates:** `LazyColumn`/`Column` of month headers + day rows using `originalDateLabel`, always expanded (D-03).
**No `Dialog`/`Popup`/`DropdownMenu`** (`noSeparateWindowsInUi`).

---

### `…/ui/components/RecentFileRow.kt` (extracted)

**Analog:** `SettingsScreen.kt` `RecentRow` lines 364-397, verbatim:
```kotlin
Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = Target)
        .testTag(SETTINGS_RECENT_TAG_PREFIX + recent.path)
        .then(if (recent.available) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
) {
    Text(text = recent.path, style = MaterialTheme.typography.bodyLarge,
        color = if (recent.available) colors.textPrimary else colors.textDim,
        maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f))
    if (!recent.available) { SettingsButton(label = ACTION_REMOVE_RECENT, onClick = onRemove, ...) }
}
```
The active-file mark does not exist in this row: add an `active: Boolean` param (D-16 says "active file is marked"; check spec 04 3.2 / 15 wording for the mark; if absent in the spec it is a question for the user). `SettingsButton`, `Target` and the tag-prefix constants are in SettingsScreen.kt; moving them requires making them `internal`. Keep the Settings tag prefixes so `SettingsScreenTest` still passes.

---

### `…/ui/layout/PaneLayout.kt` and `AdaptiveRoot.kt` (new)

**Analog (PaneLayout):** `…/ui/layout/HideOnScroll.kt` (pure logic type + `rememberHideOnScroll` composable, covered by pure `HideOnScrollTest`). Use RESEARCH "Pure pane classifier" excerpt (lines 332-353): `paneLayoutFor(widthDp, heightDp)` pure, thresholds as named constants, `rememberPaneLayout()` reads `WindowMetricsCalculator` keyed on `LocalConfiguration.current`. **Rule not final: see Open Question #1.** The ADR-163 `WindowSignature` in `…/ui/components/SwipeRow.kt` already uses `LocalConfiguration`; reuse that source of truth so swipe cancellation and the layout flip on the same signal.
**AdaptiveRoot:** no real analog; use RESEARCH Pattern 1 excerpt (Row with `key("content") { Box(Modifier.weight(if (twoPane) 2f else 1f)) }`, nav slot before or after by `thumbSide`). Sheets live inside the content so `GlassSheet`'s `Box(modifier.fillMaxSize())` anchors to the pane (D-14).
**ThumbSide:** `enum class ThumbSide { Start, End }`, computed once from `settings.leftHanded` (`AppSettings.leftHanded`, `PreferencesStore.setLeftHanded` already exist), passed explicitly, not via `CompositionLocal`.

---

### Config: `gradle/libs.versions.toml`, `app/build.gradle.kts`

Add `androidxWindow = "1.5.0"` under `[versions]`, `androidx-window = { group = "androidx.window", name = "window", version.ref = "androidxWindow" }` under `[libraries]`, and `implementation(libs.androidx.window)`. Follow the existing entries' style in those files (already cached offline, RESEARCH Standard Stack). Alternative (`LocalConfiguration`, no dependency) needs an ADR if chosen.

---

### Tests (new)

**Analog:** `app/src/test/java/dev/tonatiuham/dotmark/ui/ShellLayoutTest.kt` (lines 1-60 read).
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShellLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()
    private fun launch(rows: Int = 3): AppViewModel {
        val file = folder.newFile("bujo.md")
        // builds AppContainer with FakeFileWatcher, InMemoryPreferencesStore, testRepository, Clock, PermissionChecker
```
Reuse its `launch` helper, `dayHeading`, `FakeFileWatcher`, `InMemoryPreferencesStore`, `testRepository` fixtures. Tests never read the user's live file. Existing tag constants: `SHELL_LIST_TAG`, `SHELL_TITLE_TAG`, `SCREENS_MENU_ENTRY_TAG`. Geometry assertions via `boundsInRoot` (RESEARCH "Left-handed mirror assertions"). Continuity: `StateRestorationTester` (RESEARCH sketch); this spike should be the first plan task. Pure domain tests (`DaysIndexTest`, `Projections.day`) follow the plain-JUnit style of `HideOnScrollTest.kt` and the existing domain tests under `app/src/test/.../domain/` (no `domain/projection` test dir exists; check where `Projections` tests live with `grep -rl Projections app/src/test`). Tests that pass `AppRoot(viewModel)` keep one pane by default (RESEARCH A2; confirm in a Wave 0 full-suite run).

## Shared Patterns

### Glass surface for new panels
**Source:** `…/ui/layout/Shell.kt` 110-112 (`GlassScreen`) and `…/ui/layout/ScreensMenu.kt` 131-140 (`GlassSurface(level = GlassLevel.SHEET, ...)`).
**Apply to:** `NavPane`. Never switch backend (`DEFAULT_GLASS_BACKEND`), no `Dialog`/`Popup`.

### Accessibility behind overlays
**Source:** `Shell.kt` 101: `val behind = if (backgroundHidden) Modifier.semantics { hideFromAccessibility() } else Modifier`.
**Apply to:** the nav pane while a sheet or menu is open (sheets cover the right pane only, D-14).

### Pane titles
**Source:** `ScreensMenu.kt` 139: `.semantics { paneTitle = DESCRIPTION_SCREENS }` (ADR-180); `PaneTitlesTest.kt` covers it. Give the nav pane a consistent `paneTitle` and keep the rail's "Pantallas" content description as the only duplicate.

### Entry dimensions and tokens
**Source:** `ScreensMenu.kt` 66 (`EntryMinHeight = 48.dp`), `Spacing.*`, `Radii.row`, `LocalDotmarkColors.current` (`selection`, `accent`, `textPrimary`, `textSecondary`, `textDim`). Accent is a closed list (04-UI-SPEC): selection highlight uses the `selection` role (Open Question #9; follow 05-UI-SPEC).

### State lives in the ViewModel; sheets keep fields in `rememberSaveable`
**Source:** `AppViewModel` (`_screen`, `_views`, `_editTarget`, `_composer`, `_filterSheet`). A fold only changes `PaneLayout`; do not add ViewModel state for layout.

### Domain purity and write paths
`ArchitectureGuardTest.domainIsPure` forbids `androidx.*` in `domain/`; the day view adds no write path (D-02: existing use cases only).

### Spec-first
Before or with the code: ADR-181+ in `.spec/decisions.md`, wording in `.spec/14-foldable-layout.md` 3.4-3.6, `.spec/10-migration-ritual.md` 4 (D-10), `.spec/09-tags.md` (D-05..D-07) (CLAUDE.md rules 2, 5).

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| `…/ui/layout/AdaptiveRoot.kt` | layout host | request-response | No multi-pane layout exists; use RESEARCH Pattern 1 (verified composite-key mechanics) |

## Metadata

**Analog search scope:** `app/src/main/java/dev/tonatiuham/dotmark/{ui,ui/layout,ui/ritual,ui/settings,ui/components,domain/projection,domain/tags}`, `app/src/test/.../ui`
**Files scanned:** ~35 listed, 12 read (several partially via targeted ranges)
**Tracked-source check:** all analogs come from `git ls-files` output (no `.gsd` capability mirrors in this repo)
**Pattern extraction date:** 2026-12-06
