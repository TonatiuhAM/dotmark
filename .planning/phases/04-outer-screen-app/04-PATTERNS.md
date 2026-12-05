# Phase 4: Outer-Screen App - Pattern Map

**Mapped:** 2026-12-04
**Files analyzed:** 34 new/modified (grouped where they share a pattern)
**Analogs found:** 21 with a real in-tree or git-history analog / 34

All analog paths were checked as git-tracked (`app/src/...`, `core/src/...`) or as git history (`git show 9f650c0^:spike-glass/...`). No gitignored mirror paths are used. The deleted spike is not on disk; read it with `git show 9f650c0^:<path>` from the worktree.

The data layer (Phase 3) and `core` (Phases 1-2) are finished. Phase 4 is nearly all new UI over them. There is no existing UI, ViewModel, use case, projection or DI code to copy, so several files have no analog and rely on RESEARCH.md patterns.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|-------------------|------|-----------|----------------|---------------|
| `app/build.gradle.kts` (modify) | config | n/a | itself (lines 33-60) | exact |
| `gradle/libs.versions.toml` (modify) | config | n/a | itself | exact |
| `app/.../MainActivity.kt` (modify) | component (entry) | request-response | itself (template) | partial |
| `app/.../di/AppContainer.kt` | provider | request-response | `data/FileRepository.kt` constructor and `data/TestRepository.kt` | role-match |
| `app/.../domain/UndoStack.kt` | model/service | CRUD (in-memory) | `data/Recents.kt` (pure list helpers) | role-match |
| `app/.../domain/*UseCase.kt` (complete, migrate, cancel, delete, edit, create, child, convert, fix, undo, switchFile) | service | request-response | `core/.../action/Actions.kt` + `FileRepository.write` | role-match |
| `app/.../domain/projection/*.kt` (views, filter, group, ritual queue, malformed list) | utility | transform | `core/.../model/JournalModel.kt` accessors | partial |
| `app/.../domain/FilePathResolver.kt` (URI doc id to path, `.md` gate) | utility | transform | `data/SyncConflictMatcher.kt` (pure string matcher) | role-match |
| `app/.../data/PreferencesStore.kt` (modify: theme, accent, left-handed, notifications, show-notes, recent-done, last ritual) | store | CRUD | itself (lines 15-62) | exact |
| `app/src/test/.../data/InMemoryPreferencesStore.kt` (modify) | test double | CRUD | itself | exact |
| `app/.../ui/theme/{Color,Theme,Type}.kt` (replace) | config | n/a | itself (template) | partial |
| `app/.../ui/glass/{GlassBackend,NativeGlassBackend,HazeGlassBackend,NoBlur,GlassSurface}.kt` | component | transform (draw) | spike `Backend.kt` (git history) | exact |
| `app/.../ui/motion/{Springs,Haptics,ReduceMotion}.kt` | utility | event-driven | spike `Picks.kt` (history), RESEARCH Pattern 6 | role-match |
| `app/.../ui/motion/RubberBandOverscrollEffect.kt` | component | event-driven | spike `Overscroll.kt` (git history) | exact |
| `app/.../ui/components/SwipeRow.kt`, `TaskRow`, `NoteRow`, `SwipeBackground` | component | event-driven | none in tree; RESEARCH Pattern 4 | no analog |
| `app/.../ui/components/{TagChip,Banner,UndoSnackbar,MigrationCard,SectionHeader,ShowAllButton,AddButton}.kt` | component | request-response | none; build on `GlassSurface` | no analog |
| `app/.../ui/layout/{Shell,ActionRail,ScreensMenu}.kt`, hide-on-scroll connection | component | event-driven | none; RESEARCH "Rail hide on scroll" | no analog |
| `app/.../ui/{pending,done,migrated,cancelled,notes,migration,settings}/*Screen.kt` | component | request-response | none | no analog |
| `app/.../ui/*/*ViewModel.kt` | store | request-response | `FileRepository` StateFlow exposure (lines 55-71) | role-match |
| `app/.../ui/components/{EditSheet,EntryComposer,TagFilterSheet}.kt` | component | request-response | none; in-window overlays only | no analog |
| `app/.../ui/state/*` (first use, no permission, not found, read-only, read failed, conflict banner, Ver qué pasó) | component | request-response | `data/RepositoryState.kt` | exact (state source) |
| Picker + permission launch glue (`ui/settings` or `ui/state`) | component | event-driven | `data/AndroidPermissionChecker.kt` | role-match |
| `app/src/test/.../ArchitectureGuardTest.kt` (extend for `domain/`) | test | batch | itself | exact |
| `app/src/test/.../domain/*Test.kt` (use cases, undo, projection, resolver) | test | request-response | `data/ConflictPolicyRepositoryTest.kt`, `data/TestRepository.kt` | exact |
| `app/src/test/.../ui/*Test.kt` (Robolectric Compose, SDK 36) | test | request-response | none in tree; RESEARCH "Compose UI test (proven)" | no analog |
| `.spec/06-task-actions.md`, `02-architecture.md`, `decisions.md`, glossary and 09/00/08 drift edits | doc | n/a | existing `.spec` files | exact |

## Pattern Assignments

### `app/build.gradle.kts` and `gradle/libs.versions.toml` (config)

**Analog:** `app/build.gradle.kts` (same file). The current dependency block (lines 33-60) uses `libs.*` aliases only and `platform(libs.androidx.compose.bom)`.

Add, matching the existing alias style (do not use bare coordinates): `lifecycle-viewmodel-compose` and `lifecycle-runtime-compose` 2.9.4, `haze` 1.7.2 (not 2.x), `robolectric` 4.18.1 (test), `androidx.compose.ui.test.junit4` as `testImplementation` (it is only `androidTestImplementation` today), and `testOptions { unitTests { isIncludeAndroidResources = true } }`. `debugImplementation(libs.androidx.compose.ui.test.manifest)` already exists (line 58). `compileSdk` 37, `minSdk` 31, Kotlin 2.2.10. Every Compose UI test needs `@Config(sdk = [36])`.

---

### `app/.../di/AppContainer.kt` (provider, request-response)

**Analog:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt` constructor (lines 38-46) and `app/src/test/.../data/TestRepository.kt` (the one factory showing the full dependency list).

**Wiring to copy** (TestRepository.kt lines 8-16, with production values):
```kotlin
fun testRepository(
    ops: FileOps = NioFileOps(),
    prefs: PreferencesStore = InMemoryPreferencesStore(),
    permission: PermissionChecker = PermissionChecker { true },
    watcher: FileWatcher = FakeFileWatcher(),
    debounceMillis: Long = 250,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher),
): FileRepository = FileRepository(ops, prefs, permission, watcher, dispatcher, scope, debounceMillis)
```
Production container uses `NioFileOps`, `DataStorePreferencesStore.create(file, scope)`, `AndroidPermissionChecker`, `AndroidFileWatcher`, `Dispatchers.IO`. Build it once in an `Application` subclass (new) so the `UndoStack` and repository outlive Activity recreation (D-10, ARCH-02). It also owns the use cases and the `GlassBackend` choice (single switch point, D-02).

Read `AndroidPermissionChecker.kt` and `AndroidFileWatcher.kt` for their constructors before writing the production wiring (not read here).

---

### `app/.../domain/UndoStack.kt` (service, in-memory CRUD)

**Analog:** `app/src/main/java/dev/tonatiuham/dotmark/data/Recents.kt` (pure functions over an ordered, capped list: `recentsAfterUse`, `recentsAfterRemove`, `MAX_RECENTS`). Read it before writing; copy its style of pure, JVM-testable cap and drop-oldest helpers. Test shape: `data/RecentsTest.kt`.

**Entry shape** (RESEARCH Pattern 3, verified against `core/.../action/EditAction.kt` lines 12-16):
```kotlin
class EditAction(
    override val attempted: AttemptedAction,
    val base: JournalModel,   // model AFTER the write being undone
    val edit: Edit,           // WriteOutcome.Written.inverse
) : Action
```
Build from a successful write: `EditAction(AttemptedAction(ActionKind.UNDO, text), out.model, out.inverse)`. Cap 20, drop oldest, `clear()` on file switch. Push only for complete (transition to done), migrate, cancel, delete (D-07). A timed-out notice never pops (D-09); a `Discarded` result pops and the next entry is offered (D-08).

---

### `app/.../domain/*UseCase.kt` (service, request-response)

**Analog:** `core/.../action/Actions.kt` (factories) plus `FileRepository.write` (lines 143-182).

**Core factory signatures** (Actions.kt lines 21-52):
```kotlin
Actions.createEntry(targetDate, kind, rawText, fieldTags)
Actions.tapCircle(model, index)       // anchored, withDescendants = true
Actions.cancel(model, index)
Actions.deleteEntry(model, index)
Actions.uncancel(model, index)        // withDescendants = false
Actions.editEntry(model, index, newText, fieldTags)
Actions.convertNoteToTask(model, index)
Actions.fixDayHeading(model, index)   // also hoistMalformedEntry, makeChildOfPrevious
MigrationActions.migrate(model, index, targetDate) / unmigrate / createChild
```
**Write and outcome handling** (RESEARCH Code Examples, to copy; exhaustive `when` without `else`):
```kotlin
val loaded = repo.state.value as? RepositoryState.Loaded ?: return UseCaseResult.NotReady
val action = Actions.tapCircle(loaded.model, index)   // model read at call time, never captured
return when (val out = repo.write(action)) {
    is WriteOutcome.Written -> { /* push undo only on transition to done */ UseCaseResult.Done }
    WriteOutcome.NoChange -> UseCaseResult.Done
    is WriteOutcome.Discarded -> UseCaseResult.Warn(out.info)
    is WriteOutcome.Rejected, is WriteOutcome.NotWritable, is WriteOutcome.Failed -> UseCaseResult.RollBack
}
```
`WriteOutcome` variants (RepositoryState.kt lines 52-74): `Written(fingerprint, model, inverse, warnings)`, `NoChange`, `Rejected(reason)`, `Discarded(info)`, `NotWritable(reason)`, `Failed(cause)`.

**Rules:** use cases hold no `android.*` imports. They never edit text or tags themselves (core `TextNormalizer`/`EntryEdits` own the text rules). The switch-file use case calls `undo.clear()` then `repo.setActiveFile(path)`. Use cases must stay reusable by widget, tile, "Compartir" (Phases 6-7).

---

### `app/.../domain/projection/*.kt` (utility, transform)

**Analog:** `core/.../model/JournalModel.kt` accessors (`kindAt`, `dateOf`, `childrenOf`, `findMigrationCopy`; read the file for exact names before writing) and `core/.../model/TaskState.kt`, `LineKind.kt`. No view projection exists anywhere. Core already computes effective tags (union, ADR-085): reuse, do not recompute.

Pure function over `JournalModel` returning rows that carry the line `index`, date, children, effective tags and kind. Compute once per `Loaded` model on `Dispatchers.Default` and expose as `StateFlow`; never in composition; avoid calling `findMigrationCopy` per row (O(n)). Row keys must not be the raw line index (it shifts after any write). Test with models built from strings, no Robolectric.

Rules come from `.spec/05-views.md` §3 and §6, `08-notes.md`, `09-tags.md`, `10-migration-ritual.md`. RESEARCH open questions 1-2 (child of a different-state parent, Notas children and tags) must be settled by reading those specs; if ambiguous, stop and ask (CLAUDE.md rule 3).

Date text: use `core/.../dates/SpanishDates.kt` (`DAYS`, `MONTHS` tables), never `DateTimeFormatter`.

---

### `app/.../domain/FilePathResolver.kt` (utility, transform)

**Analog:** `app/.../data/SyncConflictMatcher.kt` with its test `data/SyncConflictMatcherTest.kt` (a pure string matcher with a dedicated JVM test). Read both before writing.

Pure `resolve(authority: String, documentId: String): String?` taking no `Uri`, so it needs no Android classes. Unit test cases from RESEARCH "URI resolver unit test shape": `primary:` to `/storage/emulated/0/`, `<VOLUME>:` to `/storage/<VOLUME>/`, `raw:` passthrough, any other authority returns null, `..` segment returns null. `.md` gate case-insensitive on the final segment (D-14). Mapping is an assumption (A5): confirm on the Z Fold.

---

### `app/.../data/PreferencesStore.kt` (modify) and `InMemoryPreferencesStore.kt` (modify) (store, CRUD)

**Analog:** the same files. Follow the interface-plus-two-implementations pattern.

**Interface style** (PreferencesStore.kt lines 15-27): `suspend fun` accessors, KDoc stating what is never stored.
```kotlin
interface PreferencesStore {
    suspend fun activeFile(): String?
    suspend fun recents(): List<String>
    suspend fun useFile(path: String)
    suspend fun removeRecent(path: String)
}
```
**DataStore keys and edit** (lines 29-72):
```kotlin
override suspend fun useFile(path: String) {
    dataStore.edit { prefs -> prefs[ACTIVE_FILE] = path; writeRecents(prefs, recentsAfterUse(readRecents(prefs), path)) }
}
companion object { private val ACTIVE_FILE = stringPreferencesKey("active_file") ... }
```
Add theme, accent, left-handed, notifications, show-notes, recent-done count and last-ritual date with the matching typed keys (`stringPreferencesKey`, `booleanPreferencesKey`, `intPreferencesKey`) and expose them as `Flow` for the UI (the current API is one-shot `suspend` reads, which is not enough for live theming; this is a deliberate extension). Mirror every method in `InMemoryPreferencesStore` (a `Mutex`-guarded in-memory double, lines 11-31) and extend `PreferencesStoreTest`. Last-ritual date lives here, never in the `.md`. Defaults per `.spec/15-settings.md`.

---

### `app/.../ui/glass/*` (component, draw transform)

**Analog:** spike `spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/Backend.kt` at `9f650c0^` (`git show 9f650c0^:spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/Backend.kt`). Read it in full when implementing. The spike says "NOT the real GlassBackend"; promote its shape to production, renaming `SpikeGlassBackend` to `GlassBackend`.

**Interface and params** (Backend.kt lines 43-71):
```kotlin
data class GlassParams(val blur: Dp, val tint: Color, val underlay: Color, val noise: Float, val shape: Shape, val rim: RimParams = RimParams())
class GlassSource(val hazeState: HazeState? = null, val layer: GraphicsLayer? = null)
interface GlassBackend {
    @Composable fun rememberSource(): GlassSource
    fun Modifier.glassSource(source: GlassSource): Modifier
    fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier
}
```
**Native arm core** (lines 173-206): `rememberGraphicsLayer()` source recorded in `glassSource`; each surface records a translated copy through `BlurEffect(radius, radius, TileMode.Clamp)`. Draw order is fixed: underlay, blur, tint, noise, rim.
```kotlin
blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
blurLayer.record { translate(-pos.x, -pos.y) { drawLayer(sourceLayer) } }
drawRect(params.underlay); drawLayer(blurLayer); drawRect(params.tint)
```
**Haze arm** (lines 141-163): `hazeSource(state)` / `hazeEffect(state, HazeStyle(backgroundColor = underlay, tint = HazeTint(tint), blurRadius, noiseFactor))`.
**No-blur arm** (lines 119-139): tint over opaque underlay; this is the legible fallback (D-02).
**Rim** (lines 77-100): `Modifier.glassRim` is the outermost modifier so it draws over the blur.

Changes for production: set `noise` to 0 (`glass.noise` 0,00 approved), so the noise tile may be dropped or kept dormant; handle API 31/32 invalidation for the native arm or fall back to no-blur (spike caveat 2, lines 169-170); the surface position is read in draw through state (caveat 1), revisit for animated surfaces. Token values (RESEARCH Pattern 5, re-verify against `.spec/01-design.md` §3.1, §5, §6): blur rail 12 dp, sheet 28 dp; tint dark 0,72, light 0,80; rim vertical top 0,35 side 0,10, 1 dp; radii chip 8, row 12, surface 16, sheet 28. Backend choice at a single point (`backendFor`, lines 253-258 pattern) inside `AppContainer`.

Rule: every glass surface is an in-window sibling of the list, never `Dialog`, `Popup`, `ModalBottomSheet`, `DropdownMenu` or Material `Snackbar` (Pitfall 1, UI-SPEC "Do not use").

---

### `app/.../ui/motion/RubberBandOverscrollEffect.kt` (component, event-driven)

**Analog:** spike `Overscroll.kt` at `9f650c0^` (`git show 9f650c0^:spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/Overscroll.kt`), nearly copy-ready.

**Core** (lines 31-99): `class RubberBandOverscrollEffect : OverscrollEffect` with `applyToScroll`, `applyToFling`, `isInProgress` and a `LayoutModifierNode` `node` that applies `translationY = displayOffset()`.
```kotlin
private fun displayOffset(): Float {
    val x = abs(pull); val d = viewportHeight
    return sign(pull) * (1f - 1f / (x * RESISTANCE / d + 1f)) * d   // RESISTANCE = 0.55f
}
override val node: DelegatableNode = object : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        viewportHeight = placeable.height.coerceAtLeast(1).toFloat()
        return layout(placeable.width, placeable.height) { placeable.placeRelativeWithLayer(0, 0) { translationY = displayOffset() } }
    }
}
```
Provide it through `LocalOverscrollFactory` (not the deprecated `LocalOverscrollConfiguration`) and apply `Modifier.overscroll` to the list node only, so glass siblings stay still (ADR-106). Fling spring in the spike (damping 0,8, stiffness 200) is a spike value; align with the approved `motion.overscroll` token.

---

### `app/.../ui/motion/{Springs,Haptics,ReduceMotion}.kt` (utility)

**Analog:** spike `Picks.kt` at `9f650c0^` (not read here; read it for the spike constants) and RESEARCH Pattern 6. Named constants with the approved values: `spring.rail`/`spring.sheet` ζ 0,70 k 157,9; `spring.reflow` ζ 0,75 k 246,7; `spring.press` ζ 0,90 k 987,0; `spring.reduced` ζ 1,00 k 322,3; press scale 0,96, brighten +0,10. Use `spring(dampingRatio = ζ, stiffness = k)` directly, plus one unit test asserting the numbers equal the spec (§8). Haptics through `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.KeyboardTap | GestureThresholdActivate | ContextClick | SegmentTick)`. Reduce motion through one `LocalReduceMotion` composition local (testable); `ANIMATOR_DURATION_SCALE == 0` is best effort (A6).

---

### `app/.../ui/layout/*`, `ui/components/*`, `ui/<screen>/*Screen.kt` (components)

**No analog in the tree** (the only UI is the template `MainActivity`/`Greeting`). Use RESEARCH patterns:
- Swipe row: foundation `AnchoredDraggableState`; anchors built from `TaskState`, with no anchor in an unlisted direction (D-06), so no movement, background or haptic. Notes never get the modifier (NOTE-03). Pattern 4.
- Rail hide: `NestedScrollConnection.onPreScroll` toggling a hidden flag; never hide when the list is shorter than the viewport (LAY-03). RESEARCH "Rail hide on scroll".
- Snackbar: custom `UndoSnackbar` with `delay(5_000)` (lengthened via `AccessibilityManager.getRecommendedTimeoutMillis`, A7).
- Sheets and menus: in-window overlays, `imePadding()` for the keyboard, scrim as sibling.
- Material components allowed per UI-SPEC Component Inventory (`Switch`, `SegmentedButton`, `TimePicker` inside a glass sheet, `LinearProgressIndicator`). Dynamic color is off (fixed Catppuccin palette).
- Spanish strings from `04-UI-SPEC.md` Copywriting Contract (lines 149-216), verbatim.

---

### `app/.../ui/*/*ViewModel.kt` and state mapping (store, request-response)

**Analog:** `FileRepository.kt` lines 55-71 (private `MutableStateFlow` with public `asStateFlow()`, `SharedFlow` events) and `data/RepositoryState.kt` for the state sealed hierarchy.

**State source to map one-to-one to the §9 states** (RepositoryState.kt lines 10-30): `Loading`, `NoFile`, `NoPermission`, `NotFound(path)`, `ReadOnly(path)`, `ReadFailed(path)`, `Loaded(path, fingerprint, model)`. Events: `Written`, `ExternalChange`, `ActionDiscarded(DiscardInfo)` drive "Ver qué pasó" and reload. `conflictFiles: StateFlow<List<String>>` drives the `.sync-conflict` banner (SC-04).

Create ViewModels with `viewModelFactory { initializer { ... } }` from `AppContainer` (lifecycle 2.9.4). A single `AppViewModel` holds `Screen` (hand-rolled `sealed interface`, no navigation library), filter, group mode, open sheet and snackbar queue. Use `when` with no `else` on `RepositoryState` and `WriteOutcome`. Optimistic UI rolls back on anything except `Written`/`NoChange` (spec 06 §6).

---

### Lifecycle binding (SC-03) (component, event-driven)

**Analog:** `FileRepository` API (lines 78-134: `start`, `setActiveFile`, `refresh`, `startObserving`, `stopObserving`). RESEARCH Pattern 8:
```kotlin
LaunchedEffect(Unit) { repo.start() }
LaunchedEffect(lifecycle) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        repo.refresh(); repo.startObserving()
        try { awaitCancellation() } finally { withContext(NonCancellable) { repo.stopObserving() } }
    }
}
```
`stopObserving` is `suspend`, so it needs `NonCancellable`. On resume, run the permission re-check before `refresh()` (Pitfall 5). Permission intent: `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` with `package:` URI, re-checked through the existing `PermissionChecker` (`fun interface`, `hasAllFilesAccess()`).

---

### `app/src/test/.../ArchitectureGuardTest.kt` (modify) (test, batch)

**Analog:** itself. It scans sources as text with comments stripped (`scan`, `stripComments`, `offenders`, `assertNone`, lines 17-40) and currently asserts only `data/FileOps.kt` mutates files, `data/` Android code is limited, and `core` is pure.
```kotlin
private fun offenders(sources: List<Source>, tokens: List<String>): List<String> =
    sources.flatMap { s -> tokens.filter { s.code.contains(it) }.map { "${s.relativePath}: $it" } }.sorted()
```
Add a test that nothing under `domain/` imports `android.` and that no UI or domain file contains the file-mutation tokens (the existing `onlyFileOpsMutatesFiles` already scans all of `src/main/java`, so new UI code is covered automatically; keep it green).

---

### `app/src/test/.../domain/*Test.kt` (test, request-response)

**Analog:** `data/ConflictPolicyRepositoryTest.kt` and `data/WriteSerializationTest.kt` with `testRepository()` (TestRepository.kt), `InMemoryPreferencesStore`, `FakeFileWatcher`, `SyntheticJournal.kt` and `FaultyFileOps.kt`. These were not read in full; read the one closest to the use case under test and copy its temp-file setup. Required cases: undo push only on complete/migrate/cancel/delete, cap 20, timeout never pops, `Discarded` pops and offers next, clear on file switch, stale-model race yields `Discarded` not a wrong write. Tests never read the live file or the private fixture.

**UI tests (no analog):** RESEARCH "Compose UI test under Robolectric (proven)":
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProbeTest { @get:Rule val rule = createComposeRule() ... }
```
`@Config(sdk = [36])` is mandatory (SDK 37 click injection fails).

## Shared Patterns

### Every write goes through `FileRepository.write`
**Source:** `FileRepository.kt` lines 143-182. **Apply to:** all use cases, undo, fix-malformed, ritual. UI never touches lines or the file; core owns text normalization, tag union, anchors and migration relations. Build `Action`s from `repo.state.value` at gesture end.

### Exhaustive state handling
**Source:** `RepositoryState.kt` (states and `WriteOutcome`, `NotWritableReason`). **Apply to:** ViewModels and screens. `when` without `else` so a new variant fails compilation.

### Glass as in-window sibling
**Source:** spike `Backend.kt`. **Apply to:** rail, "+", `ScreensMenu`, `EditSheet`, `EntryComposer`, `TagFilterSheet`, `UndoSnackbar`, `Banner`, `MigrationCard`, settings. The list is the `glassSource`; surfaces are drawn after it; the overscroll node is inside the list, not around the glass.

### Interface plus in-memory test double
**Source:** `PreferencesStore` with `DataStorePreferencesStore` and `InMemoryPreferencesStore`; `PermissionChecker`; `FileWatcher` with `FakeFileWatcher`. **Apply to:** any new Android seam (picker resolver, haptics, accessibility timeout, clock). Keep android types out of `domain/`.

### File integrity and privacy
**Source:** CLAUDE.md, CONTEXT specifics. **Apply to:** all tasks. Nothing logs journal content; tests use synthetic journals only; the live `~/documents/notas/bullet-journal.md` and `core/src/test/resources/fixtures/private/` are never read, printed or committed.

### Spec-first
**Source:** CLAUDE.md. **Apply to:** a first task must edit `.spec/06`, `.spec/02`, `.spec/decisions.md` (new ADRs after ADR-136 for D-06..D-10) and the six drift corrections (D-12) before UI tasks, then update spec Estado and acceptance checkboxes at the end.

## No Analog Found

| File | Role | Data Flow | Reason |
|------|------|-----------|--------|
| `ui/components/SwipeRow.kt`, `TaskRow`, `NoteRow`, `SwipeBackground` | component | event-driven | No UI exists; use RESEARCH Pattern 4 (`AnchoredDraggable`) |
| `ui/layout/Shell`, `ActionRail`, `ScreensMenu`, hide-on-scroll | component | event-driven | No UI exists; RESEARCH rail example |
| `ui/{pending,done,migrated,cancelled,notes,migration,settings}` screens | component | request-response | No UI exists |
| `EditSheet`, `EntryComposer`, `TagFilterSheet`, `UndoSnackbar`, `Banner`, `MigrationCard` | component | request-response | No UI exists; in-window glass overlays |
| `domain/projection/*` | utility | transform | No projection code exists; build from `JournalModel` accessors and specs 05, 08, 09, 10 |
| `ui/*Test.kt` Compose tests | test | request-response | No Compose tests exist; Robolectric probe shape in RESEARCH |
| `ui/motion/{Springs,Haptics,ReduceMotion}` | utility | event-driven | Only the deleted spike `Picks.kt`; values are in the approved spec |

## Open Items for the Planner

- Phase 3 review items WR-01, WR-05, IN-01, IN-02, IN-06 are still open: read `.planning/phases/03-insertion-and-atomic-file-i-o/03-REVIEW-DISPOSITION.md` before writing the use cases.
- RESEARCH open questions 1-2 (projection of mixed-state parent/child, Notas children and tags) block projection tests: resolve from `.spec/05-views.md` §3/§6 and `.spec/08-notes.md`, or ask.
- Files not read for this map and to be read at implementation time: `Recents.kt`, `SyncConflictMatcher.kt`, `AndroidPermissionChecker.kt`, `AndroidFileWatcher.kt`, `JournalModel.kt`, spike `Picks.kt`, `ConflictPolicyRepositoryTest.kt`.

## Metadata

**Analog search scope:** `app/src/main`, `app/src/test`, `app/src/androidTest`, `core/src/main`, git history of the deleted `spike-glass` module (commit `9f650c0^`).
**Files scanned:** about 45 listed, 12 read (`FileRepository`, `PreferencesStore`, `InMemoryPreferencesStore`, `MainActivity`, `Theme`, `ArchitectureGuardTest`, `TestRepository`, `PermissionChecker`, `Actions`, `EditAction`, spike `Backend` and `Overscroll`) plus CONTEXT, RESEARCH (lines 1-507) and UI-SPEC headings.
**Pattern extraction date:** 2026-12-04
