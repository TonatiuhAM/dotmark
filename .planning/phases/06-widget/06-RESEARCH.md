# Phase 6: Widget - Research

**Researched:** 2026-12-13
**Domain:** Jetpack Glance app widget (Android, Kotlin, Compose) over the existing single-repository, verified-write pipeline
**Confidence:** MEDIUM-HIGH (the stack, the Glance API and every in-repo seam are verified; widget behaviour on the Z Fold launcher, the "instant" check feedback and the intent hand-off are device checks, listed in the Assumptions Log)

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

All are recorded in `.spec/12-widget.md` and ADR-258 (approved by the user on 2026-12-13).

#### Look
- **D-01:** Solid background in the app's panel colour, rounded corners, light or dark per the app setting. This replaces the spec's former "translucent without blur" (ADR-022) for the widget.
- **D-02:** No header. Only an accent-filled circle with "+" at the top.
- **D-03:** Each task shows the app's empty circle, its text and its tag pills; no date.
- **D-04:** A task with pending subtasks shows a small counter under the text ("2 subtareas"). Subtasks themselves are never listed.

#### Which tasks
- **D-05:** The same tasks, in the same order, as the home's Pendientes block (`.spec/05-views.md` §3.1.1, `domain/projection/HomeBlocks.kt`), future-dated ones included. Only the first 5 first-level tasks.
- **D-06:** With more than 5, a final "+N más" line opens the app on Pendientes.

#### Sizes
- **D-07:** At 2x2, each task is one line cut with "…", with no tags and no counter. At larger sizes, text wraps up to 2 lines, with tags and counter.

#### Interactions
- **D-08:** Ticking: the circle fills with the check at once and the task is removed right after. It is the same use case as the circle in the app (`TaskUseCases.toggleDone`, verified pipeline). If the write is discarded, the task reappears.
- **D-09:** "+" opens the app on the "Crear" panel (`.spec/07-create-entries.md` §4.1) in task mode, keyboard open.
- **D-10:** Tapping a task (outside the circle) opens Pendientes scrolled to it, with the brief `selection` highlight (`.spec/01-design.md`, `motion.fade`). This also ticks `.spec/05-views.md` §7's open criterion.

### Claude's Discretion
- Exact spacing, sizes and colours, from the app's tokens.
- Glance component structure and how the widget gets state, within ADR-062 (no background service).

### Deferred Ideas (OUT OF SCOPE)
None.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| WID-01 | Glance widget, min 2x2, resizable; first-level pending tasks, at most 5, scroll if they do not fit; solid panel-colour background (ADR-258 supersedes the "translucent" wording of REQUIREMENTS/ROADMAP), rounded corners, theme per app setting; layout adapts from 2x2; no configuration | Standard Stack (Glance 1.2.0), `SizeMode.Responsive`, `LazyColumn`, provider XML, `WidgetTasks` projection reusing `homeBlocks`, palette from `dotmarkColors`, Pitfalls 1, 5, 9 |
| WID-02 | Checkbox marks done without opening the app (same use case), task disappears, reappears if discarded; "+" opens the composer; tapping a task opens Pendientes scrolled and highlighted; no permission/file message opens initial setup; empty state with "+" | Pattern 2 (tick callback on the cold process, anchor re-check, separate undo stack), Pattern 3 (intent contract, `singleTop` hand-off, scroll + highlight), Pitfalls 2, 3, 4, 6, 7 |
| WID-03 | Widget refreshes after any write, on open/return, on file switch, on external changes while the app is open; with the app closed it may show last known state | Pattern 4 (state-driven `WidgetRefresher` in `AppContainer`, explicit ON_RESUME call), Pitfall 8 |
</phase_requirements>

## Summary

Glance 1.2.0 is the current stable line (released 2026-08-26) and fits the project: it needs Compose with `compileSdk 37` only from the 1.3.0 alphas, and this project is already on AGP 9.5.3 / `compileSdk 37` / `minSdk 31`, so every Glance API used here (including `cornerRadius`, day/night colours and `targetCellWidth`) is available without compat branches. The widget is a **passive renderer**: it reads `FileRepository.state` (and the stored settings) from the process-wide `AppContainer`, projects the first five first-level `[ ]` tasks with the same code the home uses, and sends every write through the existing `TaskUseCases.toggleDone` and the verified pipeline. No new data path, no background service, no widget DataStore of its own.

The three non-obvious findings that shape the plans are: (1) **the checkbox callback runs in a cold process and the widget's picture may be stale**, so the tap must carry an *anchor* (date, ordinal, identical count, block lines) from render time and the callback must re-find that anchor in the freshly started repository model with `Anchors.find` before it calls `toggleDone`; ticking by line index or by a bare key would let a stale widget complete another line or other subtasks; (2) **the widget must not push onto the app's shared `UndoStack`** (a widget tick would become the newest undo entry and a later "Deshacer" tap in the app would undo the wrong action), so `AppContainer` gets a second `TaskUseCases` over its own empty `UndoStack`; (3) **the app side of WID-02 does not exist yet**: `MainActivity` is `standard`-launch with no `onNewIntent` and no deep-link, and Pendientes has no "scroll to row and highlight" mechanism, so this phase builds both in `AppViewModel`/`Shell`, and the new animation must be registered in `ArchitectureGuardTest.motions`.

**Primary recommendation:** add `androidx.glance:glance-appwidget:1.2.0` (plus `glance-testing` and `glance-appwidget-testing` 1.2.0 for tests), build a pure `domain/projection/WidgetTasks` + `WidgetTaskRef` (JVM-testable, reusing `Projections.pendientes` + `homeBlocks` and `Anchors`), a `widget/` package with a `SizeMode.Responsive` `TasksWidget`, and drive refreshes from a `WidgetRefresher` that collects `repository.state` inside `AppContainer`; keep Glance state default and read data inside the composition.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Which tasks the widget shows, order, "+N más", subtask counter | Domain (`domain/projection`, pure Kotlin) | — | D-05: must be literally the home's projection; `ArchitectureGuardTest.domainIsPure` forbids Android in `domain/` |
| Rendering (RemoteViews via Glance) | `widget/` (Glance composables) | Launcher process (host) | Glance translates to RemoteViews; the host draws and clips |
| Ticking a task | Domain use case (`TaskUseCases.toggleDone`) via `FileRepository.write` | `widget/` callback as thin adapter | ARCH-01/02: all writes through the repository; widget reuses the use case |
| Verifying the stale-widget tap | `core.action.Anchors` + repository pipeline | `widget/` callback | Spec 04 §3.5: the target must still be what the user saw |
| Optimistic check + disappearance | `widget/` (in-process marker + two `update()` calls) | Repository result decides | The host only holds the last RemoteViews; no client-side toggle exists for a custom glyph |
| Refresh triggers (write, resume, switch, external) | `di/AppContainer` + `widget/WidgetRefresher` collecting `repository.state` | `ui/AppRoot` ON_RESUME call | One observer for every writer (app, widget, later tile and Compartir) |
| Opening the composer / a task | Activity + `AppViewModel` (one request object) | `ui` list (scroll + highlight) | The app owns navigation, sheets and the list |
| Theme (light/dark/auto + accent) | `widget/WidgetPalette` from `dotmarkColors` | `ColorProvider` day/night for AUTOMATIC | App setting, not the system, decides; AUTOMATIC must follow the system without a process |
| Widget placement/size metadata | Android resources (`res/xml`) + manifest | Launcher | Min 2x2, resizable, no periodic update (ADR-062) |

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `androidx.glance:glance-appwidget` | 1.2.0 | App widget with Compose-style API (`GlanceAppWidget`, `GlanceAppWidgetReceiver`, `LazyColumn`, `ActionCallback`, `SizeMode`) | ADR-002 chose Glance; 1.2.0 is the latest stable `[VERIFIED: dl.google.com/dl/android/maven2/androidx/glance/glance-appwidget/maven-metadata.xml: <release>1.3.0-alpha02</release>, versions list includes <version>1.2.0</version> and no 1.3 stable]`, released 2026-08-26 `[CITED: developer.android.com/jetpack/androidx/releases/glance]` |

`androidx.glance:glance` comes transitively. The project already has the Compose compiler plugin (`alias(libs.plugins.kotlin.compose)`) and `compileSdk 37`, `minSdk 31` `[VERIFIED: app/build.gradle.kts, read this session]`, and AGP `agp = "9.5.3"` `[VERIFIED: gradle/libs.versions.toml:2]`.

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `androidx.glance:glance-testing` | 1.2.0 | Glance unit-test core | `testImplementation`, with the next one |
| `androidx.glance:glance-appwidget-testing` | 1.2.0 | `runGlanceAppWidgetUnitTest`, `provideComposable`, `onNode`, `hasText`, click-action assertions | Unit tests of the widget composables (no inflated views) `[CITED: developer.android.com/develop/ui/compose/glance/testing]` |
| `androidx.work:work-runtime-ktx` | 2.11.2 (optional pin) | Glance's session worker runs on WorkManager; Glance 1.2.0 itself requests `2.7.1` `[VERIFIED: glance-appwidget-1.2.0.pom: <artifactId>work-runtime-ktx</artifactId><version>2.7.1</version>]` | Pin only if the first on-device run misbehaves (see A2). Latest stable on Google Maven is 2.11.2 `[VERIFIED: work-runtime-ktx maven-metadata.xml]` |

Not needed: `glance-material3` (the app has its own `dotmarkColors`; an own palette object avoids a second theme system and a dependency), `androidx.lifecycle:lifecycle-process`.

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Glance `Image` circle + two-step update | Glance `CheckBox`/`RadioButton` (compound button, toggles on the host instantly on API 31+) | Would give a true instant toggle but draws the system square check / radio dot, not the app's circle with check (D-03/D-08). Only if the user prefers instant feedback over the glyph (Open Question 4). |
| `SizeMode.Responsive` (two buckets) | `SizeMode.Exact` | Exact recomposes the whole widget on every resize step and launcher sizes vary; Responsive lets the host pick the bucket without calling the app (`[CITED: developer.android.com/develop/ui/compose/glance/build-ui]`) |
| Pass the tap target in `ActionParameters` | Glance state / DataStore snapshot per widget | Parameters live in the PendingIntent the host already holds, so they survive process death and need no extra store |
| `WidgetRefresher` on `repository.state` | A collector on `repository.events` (`Written`) | `events` has no replay and no consumer today (the ViewModel deliberately ignores it, `AppViewModel.kt:1328`); `state` also covers external reloads, file switch and permission changes |

**Installation:**
```kotlin
// gradle/libs.versions.toml
glance = "1.2.0"
androidx-glance-appwidget = { group = "androidx.glance", name = "glance-appwidget", version.ref = "glance" }
androidx-glance-testing = { group = "androidx.glance", name = "glance-testing", version.ref = "glance" }
androidx-glance-appwidget-testing = { group = "androidx.glance", name = "glance-appwidget-testing", version.ref = "glance" }
// app/build.gradle.kts
implementation(libs.androidx.glance.appwidget)
testImplementation(libs.androidx.glance.testing)
testImplementation(libs.androidx.glance.appwidget.testing)
```

**Version verification:** `maven-metadata.xml` of `glance-appwidget` lists `…1.2.0, 1.3.0-alpha01, 1.3.0-alpha02` with `lastUpdated 20260826170724` `[VERIFIED: dl.google.com maven-metadata.xml]`. 1.3.0-alpha01 raised Compose `compileSdk` to 37 and "a minimum AGP version of 9.2.0" `[CITED: developer.android.com/jetpack/androidx/releases/glance]`; both are already met here, but alphas are not recommended. Glance 1.2.0 requests `compose runtime 1.7.8` and `kotlin-stdlib 2.0.21` `[VERIFIED: glance-appwidget-1.2.0.pom]`; the project's BOM and Kotlin 2.2.10 are higher and win. No incompatibility report was found, but "no report found" is absence, not evidence (A1): the first Wave-0 task must be "add Glance, build, run an empty widget on the Fold".

## Package Legitimacy Audit

The `package-legitimacy` seam only supports `npm|pypi|crates` (`gsd-tools package-legitimacy check --ecosystem <npm|pypi|crates>` returns a usage error for `maven`), so it could not be run. These are first-party AndroidX artifacts: the coordinates and versions were read directly from Google's Maven repository metadata and POMs this session.

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| `androidx.glance:glance-appwidget:1.2.0` | Google Maven | stable since 1.0.0 (2023-09-06) | n/a (seam unsupported) | android.googlesource.com/platform/frameworks/support | n/a - first-party, seam unsupported for Maven | Approved (named in ADR-002 and in the official docs) |
| `androidx.glance:glance-testing:1.2.0`, `glance-appwidget-testing:1.2.0` | Google Maven | same release train | n/a | same | n/a | Approved (named in the official testing guide) |
| `androidx.work:work-runtime-ktx` | Google Maven | long-lived | n/a | same | n/a | Optional pin; already a transitive dependency of Glance |

**Packages removed due to [SLOP] verdict:** none
**Packages flagged as suspicious [SUS]:** none

## Architecture Patterns

### System Architecture Diagram

```
 ENTRY POINTS                                   PROCESS (one per app, cold or warm)
 ------------                                   ------------------------------------
 launcher adds / resizes / boots  --APPWIDGET_UPDATE--> TasksWidgetReceiver (GlanceAppWidgetReceiver)
                                                              |
                                                              v
                                              TasksWidget.provideGlance(context, id)
                                                 1. container = (applicationContext as DotmarkApp).container
                                                 2. container.ensureStarted()   (cold: repository.start(): prefs -> file)
                                                 3. provideContent { collect repository.state + settings + ticking set }
                                                              |
                          RepositoryState --------------------+--> WidgetTasks.from(model, showNotes)   (pure, domain)
                          NoFile/NoPermission/NotFound/ReadOnly/ReadFailed -> message (tap: open app)
                          Loaded, 0 rows -> empty state (+ "+")
                          Loaded, n rows -> header "+" , LazyColumn(rows[<=5], "+N más")
                                                              |
                                          RemoteViews pushed to the host (cached by the launcher)

 user taps circle  -> host PendingIntent (params = TaskRef) -> ActionCallbackBroadcastReceiver (not exported)
                           -> TickCallback.onAction:
                                 mark key "ticking"; widget.update()        [optimistic: filled circle + check]
                                 ensureStarted(); repository.refresh()
                                 Anchors.find(freshModel, refFromRender)    -- Missing -> discarded (nothing written)
                                 widgetTaskUseCases.toggleDone(freshModel, found)  -> FileRepository.write
                                       relee -> ConflictResolver -> EditApplier -> hidden temp + rename
                                 finally: clear marker; widget.updateAll()  [task gone, or back if discarded]

 user taps task / "+" / "+N más" / message -> actionStartActivity(MainActivity, flags CLEAR_TOP|SINGLE_TOP, WidgetRequest extras)
                           -> MainActivity.onCreate / onNewIntent -> AppViewModel.onWidgetRequest(req)
                                 waits for RepositoryState.Loaded, then:
                                   Create     -> navigate(Home), openComposer()
                                   Task(key)  -> navigate(Home), (clear Pendientes filter), scrollTarget = key
                                   Pending    -> navigate(Home)
                                   Open       -> nothing (the app shows its own state screen)

 REFRESH TRIGGERS (WID-03)
 repository.state changes (own write, external reload, file switch, permission)  \
 settings theme/accent/showNotes change                                           } WidgetRefresher (in AppContainer scope)
 AppRoot ON_RESUME                                                               /     -> TasksWidget().updateAll(context)
 (distinctUntilChanged on the pure widget content, so a write to a note or a done task pushes nothing)
```

### Recommended Project Structure
```
app/src/main/java/dev/tonatiuham/dotmark/
├── domain/projection/WidgetTasks.kt   # pure: first 5 first-level [ ] tasks, overflow N, pending-subtask count, TaskRef (+ codec)
├── widget/
│   ├── TasksWidget.kt                 # GlanceAppWidget: SizeMode.Responsive, provideGlance, provideContent
│   ├── TasksWidgetReceiver.kt         # GlanceAppWidgetReceiver (one line)
│   ├── WidgetContent.kt               # Glance composables, no AppContainer access (testable with provideComposable)
│   ├── WidgetPalette.kt               # DotmarkColors -> ColorProvider (fixed or day/night)
│   ├── TickCallback.kt                # ActionCallback: thin adapter
│   ├── WidgetTick.kt                  # suspend fun tick(...): the testable core of the callback
│   ├── WidgetRequest.kt               # the intent contract (extras names, build, parse)
│   └── WidgetRefresher.kt             # collects state/settings, calls a WidgetUpdater
├── di/AppContainer.kt                 # + widgetTaskUseCases, + ensureStarted(), + refresher start
├── MainActivity.kt                    # + onNewIntent, request hand-off
└── ui/ (AppViewModel, AppRoot, layout/Shell, lists/EntryList)   # request handling, scroll target, highlight
app/src/main/res/{xml/tasks_widget_info.xml, drawable/widget_*.xml, values/strings.xml}
```

### Pattern 1: Pure projection, reusing the home's code (D-05)

**What:** the widget's task list is computed in `domain/` from a `JournalModel` with the real functions, so a later change of the home order carries over by construction.

**In-repo values this relies on (read this session):**
- `Projections.pendientes(model, options)` and `RowFactory` keys: `val base = "$keyPrefix${date.toEpochDay()}|$depth|${entry.rawText}"` and `key = "$base|$occurrence"` (`domain/projection/Projections.kt`, `RowFactory.row`). The occurrence counter is shared by every row of the projection, **tasks and notes alike**, because the base has no kind in it. So the widget must project with the same `ListOptions(showNotes = settings.showNotes)` the app uses, or the keys of a task would differ when a same-text note exists the same day (Pitfall 6).
- `EntryRow(key, index, depth, kind, text, tags, date, isContext, firstLevel)` (`domain/projection/EntryRow.kt:19-29`), `RowKind.Task(val state: TaskState)`.
- `enum class TaskState { PENDING, DONE, MIGRATED, CANCELLED, UNKNOWN; ... }` (`core/model/TaskState.kt`).
- `fun homeBlocks(list: ProjectedList): HomeBlocks`, `HomeBlocks.pending: ProjectedList` (`domain/projection/HomeBlocks.kt`).

**Rule (recommended, see Open Question 1):** a widget row is `row.depth == 0 && row.kind == RowKind.Task(TaskState.PENDING) && !row.isContext`, taken from `homeBlocks(Projections.pendientes(model, ListOptions(showNotes))).pending.rows` in order; show `take(5)`; overflow = `total - 5` when positive. Pending subtasks of a row = `model.childrenOf(row.index).count { (model.kindAt(it) as? LineKind.Task)?.state == TaskState.PENDING }`. Tags = `row.tags` (already `effectiveTagsOf`, own + parent's), colour = `tagAccent(name).color()` (`domain/tags/TagColors.kt:12`, `ui/theme/Color.kt`), text uppercase `Locale.ROOT` as in `TagChip`.

**TaskRef (what a tap carries):** from `Anchors.anchor(model, row.index, withDescendants = true)` the fields `LineAnchor(index, region, withDescendants, block, ordinal, identicalCount)` and `Region(date: LocalDate?, year: Int?)` (`core/action/LineAnchor.kt:11-26`). Serialize `epochDay`, `index`, `ordinal`, `identicalCount` and `block.joinToString("\n")` (safe: `RawLine` requires `'\n' !in text`, `core/model/Document.kt`), plus the app `row.key` for the deep link. Test the codec with round trips and hostile text (emoji, `|`, tabs, trailing spaces, CR).

### Pattern 2: The tick callback on a cold process (D-08)

**What:** `ActionCallback.onAction` is a `suspend` function invoked from Glance's own non-exported `ActionCallbackBroadcastReceiver` with `goAsync`, in the app's process (the process is created on demand: spec 02 §"El widget o el tile escriben con la app cerrada | Mismo repositorio (el proceso se crea bajo demanda)"). Nothing updates the widget after the callback unless it calls `update` (`RunCallbackAction.run` is invoked and nothing more, bytecode of `ActionCallbackBroadcastReceiver$onReceive$4` `[VERIFIED: glance-appwidget-1.2.0.aar]`; docs: "To update the widget after the action is performed, create a new instance and call `update`" `[CITED: developer.android.com/develop/ui/compose/glance/user-interaction]`).

**Steps (put them in `WidgetTick.kt`, a plain suspend function taking the container pieces, so tests need no `GlanceId`):**
1. Decode `TaskRef` from `ActionParameters` (`ActionParameters.Key<String>`; parameters travel as a `Bundle` of the intent, keyed by `Key.name` `[VERIFIED: ActionCallbackBroadcastReceiver source, androidx-main]`).
2. Add the key to the in-process "ticking" set and `update()` once: the row renders the done glyph (optimistic, D-08 "círculo se rellena").
3. `container.ensureStarted()` (cold: `repository.start()`), then `repository.refresh()` so the model is the file as it is now.
4. `val state = repository.state.value as? RepositoryState.Loaded ?: return` (any other state: nothing written).
5. `when (val m = Anchors.find(state.model, ref.toLineAnchor())) { is AnchorMatch.Found -> widgetTaskUseCases.toggleDone(state.model, m.index); is AnchorMatch.Missing -> Unit }`. `Anchors.find` is the same re-find the pipeline uses (`core/action/LineAnchor.kt:55`): it compares the region date, the line text, the ordinal, the identical count and, because `withDescendants = true`, the whole descendant block (so a parent whose subtasks changed since the widget was drawn is discarded, ADR-126). `toggleDone` then builds its own anchor from the fresh model and the repository re-reads and re-verifies once more under the mutex.
6. `finally { ticking -= key; TasksWidget().updateAll(context) }`: if the write was `Written`, the new state no longer has the row (it disappears); on `Discarded`, `Rejected`, `NotWritable`, `Failed`, or a `Missing` anchor, the same re-render brings the task back (WID-02 "reappears").

**Why a separate use-case instance:** `AppContainer` has `val undoStack = UndoStack()` and `val taskUseCases = TaskUseCases(repository, undoStack, clock)` (`di/AppContainer.kt:33-34`). `TaskUseCases.run` pushes an `UndoKind.COMPLETED` entry after a write (`TaskUseCases.kt`, `run`), and `AppViewModel.onUndo` applies "the newest entry" (`undo()` pops the newest). Sharing the stack would let a widget tick sit above the entry the visible "Deshacer" notice is for. Add `val widgetTaskUseCases = TaskUseCases(repository, UndoStack(), clock)`. The use case, pipeline and bytes are identical; only the in-memory stack differs (A9: spec 12 offers no undo from the widget).

**Optimistic marker:** a process-level `MutableStateFlow<Set<String>>` (keys of rows being ticked) read inside the composition with `collectAsState`; keep a short `delay` (about 250 ms, discretion) between the optimistic update and the final one only if on-device the check is otherwise never seen.

### Pattern 3: Intent contract, hand-off and the missing app-side features (D-09, D-10)

Current facts (read this session): `MainActivity` has no `launchMode` attribute in the manifest and no `onNewIntent`; `AppViewModel` has `navigate(screen)`, `openComposer()` (planned on `(container.repository.state.value as? RepositoryState.Loaded)?.path`, so it **must wait for Loaded** after a cold start, otherwise `ComposerState.path` is null and `onCompose` returns without writing: `val path = state.path ?: return`), `clearFilter()`, and the "+" composer opens with `MorphKey.Plus`. There is no scroll-to-row or highlight anywhere: `.spec/05-views.md` line 63 and §7 mark it as arriving with the widget.

**Contract:** `widget/WidgetRequest.kt` defines `sealed interface WidgetRequest { Create; Task(key); Pending; Open }`, `fun WidgetRequest.toIntent(context)` and `fun Intent.toWidgetRequest(): WidgetRequest?`. Use an explicit component, a fixed action string, **extras only for the row key** (do not put task text in the `data` URI or the action: those appear in system logs; Glance derives its own unique data URI per click target `[ASSUMED]`, A12). Parse leniently: `MainActivity` is exported for the launcher, so any app can send these intents; they only navigate, never write (Security V5).

**Hand-off:** `actionStartActivity(intent)` with `Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP` on the intent, plus `MainActivity.onNewIntent(intent)` calling `setIntent(intent)` and the same `viewModel.onWidgetRequest(...)` that `onCreate` calls for `intent` on a fresh launch (guard against re-delivery on recreation: consume once, e.g. only when `savedInstanceState == null` and clear the extras after handing them over). Reason: with the default `standard` mode (A7) a widget launch while the app task exists creates a second `MainActivity` instance; Glance's `ActionTrampolineActivity` (a `Theme.NoDisplay` activity declared in the Glance manifest, `[VERIFIED: glance-appwidget-1.2.0 AndroidManifest.xml]`) sits on top when the target starts, so `singleTop` alone would not match: `CLEAR_TOP` is what removes the trampoline and reaches the existing instance. Flags on the intent keep multi-window DeX possible (an alternative `launchMode="singleTask"` would forbid it; spec 02 says the app may have several windows).

**`AppViewModel.onWidgetRequest`:** a pending-request holder consumed once the repository state is `Loaded` (`repository.state.filterIsInstance<RepositoryState.Loaded>().first()` in `viewModelScope`; if the state settles on `NoFile`/`NoPermission`/`NotFound`/`ReadOnly`/`ReadFailed` the app already shows its own screen, so the request is dropped). First close sheets and `navigate(Screen.Home)` (the "+" lives on listings, not on Ritual/Settings).
- `Create`: `openComposer()` (starts on Tarea, ADR-094; the text field takes focus and the keyboard, spec 07 §4.1 point 3).
- `Task(key)`: set `_scrollTarget` to `key`. The list scrolls to the item whose key equals it and flashes the `selection` colour. If the key is not in the current Pendientes projection (stale widget) nothing happens beyond opening Pendientes.
- With a tag filter or group-by-tag active on Pendientes the row may be hidden (filters are in memory per screen, `AppViewModel.kt` `_views`): recommended to clear the Pendientes filter and group first, as `leaveVanishedDay` already does for a vanished day (Open Question 3).

**Scroll and highlight:** the list state is `rememberLazyListState()` inside `ListFrame.entryList` (`ui/layout/Shell.kt:246`), and `activeList.state` publishes the active one. Item order in the LazyColumn is: `"screen-title"`, optional `"active-filter"`, then the home blocks (`"home-block|pending"` header, then `entryRows`). Compute the target index from the same data the list lambda is given (title + filter row + pending header + position of the row), and verify it by behaviour in a Robolectric Compose test (the row's `ENTRY_ROW_TAG_PREFIX + key` node is displayed after the request). The highlight is a `fill` on the row card: `EntryItem(..., fill: Color = Color.Unspecified, ...)` already forwards `fill` to `TaskRow`/`EntryRowContainer` (`ui/lists/EntryList.kt`, `ui/components/TaskRow.kt`), so animate it from `colors.surface` to `colors.selection` and back with `MotionTokens.FADE_MS` (180 ms; `FADE_REDUCED_MS` 150 ms with reduce motion, `LocalReduceMotion`), then clear `_scrollTarget`. **The animation call must be added to `ArchitectureGuardTest.motions`**: that test counts every animation call per `ui/` file (`"lists/EntryList.kt" to Motion("the rows as they change place", "animateItem" to 2)`, `ArchitectureGuardTest.kt:150`) and fails on any unlisted one (Pitfall 10).

### Pattern 4: Refresh (WID-03, ADR-062)

`FileRepository.state` is the one stream every writer, external reload, file switch and permission change goes through (`_state.value = ...` in `writeLocked`, `readLocked`, `loadLocked`, `FileRepository.kt`), so a `WidgetRefresher` started by `AppContainer.create` covers "after any write by the app, widget, tile or Compartir", "on external changes while the app is open" and "on switching the file" with one collector:
`combine(repository.state.map(WidgetTasks::contentOf), preferences.settings().map { Triple(it.themeMode, it.accent, it.showNotes) }).distinctUntilChanged().collect { updater.refresh() }`.
`contentOf` is the pure widget content (first 5 rows, overflow, counters, message kind), so writes that do not change what the widget shows push nothing. Inject a `fun interface WidgetUpdater { suspend fun refresh() }`; production = `TasksWidget().updateAll(context)` (`androidx.glance.appwidget.updateAll`), tests = a counting fake. The "resume" requirement: `AppRoot` already has `LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermission() }` (`AppRoot.kt:148`); add an explicit refresh call there (covers the case where nothing in the state changed but the widget is stale, e.g. after a failed update). This is in-process reaction to calls that already happen; it adds no service, no alarm, no `updatePeriodMillis` (set it to `0`), and no watch while the app is closed, so ADR-062 holds (A14).

Cold-start note: the first render of a cold process calls `ensureStarted()`, which publishes state, which makes the collector fire once more; harmless (idempotent) and bounded by `distinctUntilChanged`.

### Pattern 5: Data inside the composition, not before it

Glance runs the composition in a `SessionWorker` (WorkManager) session. `AppWidgetSession` keeps `glanceState`/`options` as Compose state and handles `UpdateGlanceState`/`UpdateAppWidgetOptions` events `[VERIFIED: javap of AppWidgetSession, glance-appwidget-1.2.0.aar]`, so code written between `provideGlance` start and `provideContent` is **not** re-run by `update()` on a live session (A11). The official sample reads app state inside the content with `collectAsState` ("Retrieve the cache data every time the content is refreshed" `[CITED: developer.android.com/develop/ui/compose/glance/glance-app-widget]`). Do the same: `val state by container.repository.state.collectAsState()`, `val settings by container.preferences.settings().collectAsState(initial = firstSettings)` (fetch `first()` once before `provideContent` for the initial value, to avoid a default-theme flash), `val ticking by WidgetTicks.keys.collectAsState()`.

### Pattern 6: Sizes, theme, shapes

- **Metadata** (`res/xml/tasks_widget_info.xml`): `targetCellWidth="2" targetCellHeight="2"`, `minWidth`/`minHeight` 110dp (2 cells by the 70n-30 rule, A16), `minResizeWidth`/`minResizeHeight` equal to those (never below 2x2, ADR-061), `resizeMode="horizontal|vertical"`, `updatePeriodMillis="0"`, `widgetCategory="home_screen"`, `initialLayout="@layout/glance_default_loading_layout"`, a `description` string `[CITED: developer.android.com/develop/ui/compose/glance/create-app-widget]`. Receiver: `<receiver android:name=".widget.TasksWidgetReceiver" android:exported="false">` with the `android.appwidget.action.APPWIDGET_UPDATE` filter and the `android.appwidget.provider` meta-data (the Glance docs show both `true` and `false`; A6).
- **SizeMode:** `SizeMode.Responsive(setOf(Compact, Regular))` with `LocalSize.current` selecting D-07: compact = one line, no tags, no counter (`maxLines = 1`); regular = `maxLines = 2`, tags, counter. Glance `Text` supports `maxLines` (`setTextViewMaxLines` in `TextTranslator`) and its style sets ellipsize end: `<style name="Glance.AppWidget.Text" parent=""><item name="android:ellipsize">end</item></style>` `[VERIFIED: glance-appwidget-1.2.0.aar res/values/values.xml:1053-1055]`. Responsive composes the content once per bucket, so the content must stay cheap. Thresholds are launcher-dependent: define them by constants and tune on the Fold's two displays (A5).
- **Background and corners:** `GlanceModifier.appWidgetBackground().background(<panel colour>).cornerRadius(android.R.dimen.system_app_widget_background_radius)` `[CITED: create-app-widget, "Implement rounded corners"]`. "Panel colour": the app's panels are glass over `glassUnderlay` (`DotmarkColors.glassUnderlay`: `MochaSurface0` in dark, `LatteBase` in light, `ui/theme/Color.kt:98,120`; `GlassSurface.kt:112-113` tints with it). Recommended solid fill: `glassUnderlay` (A3, Open Question 2).
- **Theme following the app setting, not the system:** `enum class ThemeMode { LIGHT, DARK, AUTOMATIC }` (`domain/settings/ThemeMode.kt:4`). In a `WidgetPalette`, for LIGHT/DARK use `ColorProvider(color)` of `dotmarkColors(dark, accent)`; for AUTOMATIC use `ColorProvider(day = dotmarkColors(false, accent).x, night = dotmarkColors(true, accent).x)` so the host resolves it when the system theme flips with the app closed. `ApplyModifiers` calls `RemoteViewsCompat.setViewBackgroundColor(RemoteViews, int, int, int)` and `DayNightColorProvider.getDay/getNight` `[VERIFIED: javap of ApplyModifiersKt]`; day/night for text and image tints is `[ASSUMED]` (A10). Skip `GlanceTheme`/`glance-material3`.
- **Drawn parts (Glance has no canvas):** the app's circle and check are `Canvas` code in `StateIndicators.kt`, so the widget needs resources: `widget_circle_outline.xml` (vector ring, tinted with `colors.overlay` via `ColorFilter.tint`), `widget_circle_done.xml` (green disc + check; `stateDone` and `onAccent` are the same in both themes, `Color.kt:99-101,121-123`, so it needs no tint) and `widget_plus.xml` (tinted `onAccent`). The "+" is a `Box` with `background(accent)` and `cornerRadius` of half its size.

### Anti-Patterns to Avoid
- **Ticking by line index** (or by `row.key` alone) in the callback: a stale widget would write another line or complete other subtasks. Always `Anchors.find` on the render-time anchor first.
- **Sharing `container.taskUseCases`** (and so the undo stack) with the widget.
- **Reading data before `provideContent`** and expecting `update()` to refresh it.
- **A second `FileRepository`, a Glance DataStore of journal data, or any file access in `widget/`**: the guard test `repositoryBuiltOnlyInContainer` and ARCH-01 forbid it; Glance's own default per-widget state (`PreferencesGlanceStateDefinition`) is left as is and unused.
- **Logging task text** from `widget/` (the guard test only scans `ui/` and `domain/` for `Log.`; keep the rule by hand and extend the test).
- **Putting task text in the intent `data` URI or `action`.**
- **`updatePeriodMillis` > 0, a foreground service or WorkManager periodic work** (ADR-062).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Which tasks and in what order | A second sort/filter | `Projections.pendientes` + `homeBlocks` | D-05 and spec 05 §3.1.1 |
| Re-finding a line after the file changed | Index math or text search in `widget/` | `core.action.Anchors.find` + the repository pipeline | Spec 04 §3.5 (ordinal, duplicates, block), already tested |
| The write | Any file or temp handling | `TaskUseCases.toggleDone` → `FileRepository.write` | ARCH-01; `ByteDiff` tests exist |
| Tag colours, ink, uppercase | New colour logic | `tagAccent(name).color()`, `DotmarkColors.onAccent`, `Locale.ROOT` | Same pills as the app (D-03) |
| Light/dark/accent | A second theme model | `dotmarkColors(dark, accent)` | One palette |
| Refresh plumbing | A broadcast or alarm scheme | `repository.state` collector + `GlanceAppWidget.updateAll` | Covers every writer |
| Scrolling a widget list | Own paging | Glance `LazyColumn` with `itemId` | Keeps scroll position across updates on Android 12+ `[CITED: build-ui]` |
| Fade timing | New durations for the fade | `MotionTokens.FADE_MS` / `FADE_REDUCED_MS` | Spec 01 §8 |

**Key insight:** the widget is a second *view* of the one repository, not a second app. Anything that touches the file, the order of tasks or the verification already exists and is tested; the new risk sits only at the two seams (a stale picture, and a cold process).

## Runtime State Inventory

Not a rename/refactor/migration phase: omitted.

## Common Pitfalls

### Pitfall 1: Calling Compose UI components in Glance
**What goes wrong:** `androidx.compose.material3.Text` or `Canvas` inside the widget does not compile as intended or crashes: Glance has its own composables ("Do not combine `androidx.compose` and `androidx.glance` composables" `[CITED: releases/glance, 1.0.0-alpha01 note]`).
**How to avoid:** all widget UI in `widget/` imports `androidx.glance.*`; no `TaskRow`/`TagChip` reuse; glyphs are drawables.
**Warning signs:** import of `androidx.compose.foundation` in `widget/`.

### Pitfall 2: Stale widget, wrong line
**What goes wrong:** the file changed while the app was closed (Syncthing); the widget still shows the old list; a tap resolves to a different line.
**How to avoid:** Pattern 2 step 5, and tests where the file is rewritten between render and tick (lines shifted, same text, parent's subtasks changed, line gone), asserting the bytes are untouched and the row is back.
**Warning signs:** a tick implemented with `row.index`.

### Pitfall 3: Cold process, repository not started
**What goes wrong:** `FileRepository` starts in `RepositoryState.Loading`; `activePath` is only set by `start()` (`FileRepository.kt:95-103`), and `writeLocked` returns `NotWritable(NO_FILE)` when it is null. The ViewModel's `start()` never ran in a widget-only process.
**How to avoid:** `AppContainer.ensureStarted()` (Mutex + flag) called by `provideGlance`, `TickCallback`. Calling `start()` again while the app is open is harmless: it resets `lastFingerprint`, re-reads, and republishes only if the fingerprint differs (`readLocked`), re-arming the watcher if observing.
**Warning signs:** the widget shows "no file" right after boot while the app works.

### Pitfall 4: Callback time and process lifetime
**What goes wrong:** work in the callback runs inside a `goAsync` receiver; long work risks the receiver limit ("strict 10-second background limits" `[CITED: create-app-widget]`; Glance: "extra execution time, but certain restrictions apply" `[CITED: user-interaction]`).
**How to avoid:** the tick is read + parse + atomic write (the 10,000-line median was 95.8 ms, `STATE.md` Phase 03 entry); no extra work, no waiting on UI.

### Pitfall 5: List-item click targets go through trampolines
**What goes wrong:** inside a `LazyColumn` the host can only set one PendingIntent template per collection, so Glance routes item clicks through `ActionTrampolineActivity` (start-activity) and `InvisibleActionTrampolineActivity` (callbacks; `singleInstance`, `noHistory`, own `taskAffinity`) declared in its manifest `[VERIFIED: AndroidManifest.xml of glance-appwidget-1.2.0.aar]`. Expect a brief invisible activity on each tick/tap.
**How to avoid:** accept it; verify on the Fold that a tick does not flash, bring the app task forward, or leave an entry in Recents. Controls outside the list (the "+" and the message) are normal PendingIntents.

### Pitfall 6: Row keys depend on the "show notes" setting
**What goes wrong:** the `occurrence` suffix of `EntryRow.key` is counted across all rows of the projection (notes and tasks share `date|depth|rawText`), so a projection with `showNotes = false` can number a task differently from the app's. A tapped row would then not be found.
**How to avoid:** project with the stored `showNotes`; add a test with a task and a note of equal text the same day; make the refresher react to `showNotes`.

### Pitfall 7: `MainActivity` re-delivery and double instances
**What goes wrong:** `standard` launch creates a second activity; a recreated activity re-reads the same `intent` and re-opens the composer or re-scrolls.
**How to avoid:** Pattern 3 (flags + `onNewIntent` + consume once). Test with `scenario.recreate()` after a request.

### Pitfall 8: Update loops and storms
**What goes wrong:** render → `ensureStarted` publishes state → collector → `updateAll` → render.
**How to avoid:** `distinctUntilChanged` on pure content; `ensureStarted` idempotent; the refresher never calls `refresh()`/`start()`.

### Pitfall 9: R8 and reflection
**What goes wrong:** the release build uses `optimization { enable = true; packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }` (`app/build.gradle.kts`) and `STATE.md` records that `packageScope` once crashed the spike at startup. Glance instantiates `ActionCallback` classes by name and parses protobuf by reflection.
**How to avoid:** Glance's consumer rules keep both (`-keep public class * extends androidx.glance.appwidget.action.ActionCallback` and the `GeneratedMessageLite` fields rule, `[VERIFIED: glance-appwidget-1.2.0.aar proguard.txt]`); still, tick, tap and resize **on the release APK** on the Fold (the release build was left on the phone in plan 05.1-14).

### Pitfall 10: Architecture guard tests
**What goes wrong:** `ArchitectureGuardTest.openingsOnlyThroughMorph` fails on any `animate*`/`Animatable`/`fadeIn` call in `ui/` not in its `motions` table, and `noLoggingInUiOrDomain` fails on `Log.`/`println(`.
**How to avoid:** update the table entry of the file that gets the highlight animation (and its `why`), and keep `domain/WidgetTasks.kt` free of `android.`/`androidx.` imports (`domainIsPure`).

### Pitfall 11: Spanish copy and spec text not decided
**What goes wrong:** the spec fixes only «2 subtareas» and «+N más»; the empty state, the no-permission/no-file message, singular «1 subtarea», the widget picker label/description and the content descriptions are not written anywhere. CLAUDE.md rule 6 forbids inventing; the project precedent (ADR-096) is "textos propuestos por el agente, por confirmar".
**How to avoid:** list them as proposals in `decisions.md` (Open Question 5) before the planner fixes them.

### Pitfall 12: Stale requirement text
**What goes wrong:** `REQUIREMENTS.md` WID-01 and `ROADMAP.md` success criterion 1 still say "translucent background without blur"; `.spec/01-design.md` line 19 ("Widgets: sin blur, solo fondo translúcido (ADR-022)") and its line 299 checklist item, and the glossary's widget row, predate ADR-258.
**How to avoid:** the plans follow spec 12/ADR-258; the closing task updates those texts (CLAUDE.md rule 5) and ticks the `.spec/05-views.md` §7 widget criterion.

## Code Examples

Sketches only; names are proposals. The in-repo values used below, quoted from the files read this session:

```
// domain/settings/ThemeMode.kt:4
enum class ThemeMode { LIGHT, DARK, AUTOMATIC }
// data/RepositoryState.kt:12-30
data object Loading : RepositoryState / data object NoFile : RepositoryState / data object NoPermission : RepositoryState
data class NotFound(val path: String) / data class ReadOnly(val path: String) / data class ReadFailed(val path: String)
data class Loaded(val path: String, val fingerprint: String, val model: JournalModel) : RepositoryState
// core/action/LineAnchor.kt:11,18-25
data class Region(val date: LocalDate?, val year: Int?)
data class LineAnchor(val index: Int, val region: Region, val withDescendants: Boolean, val block: List<String>, val ordinal: Int, val identicalCount: Int)
// core/action/LineAnchor.kt:55
fun find(fresh: JournalModel, anchor: LineAnchor): AnchorMatch   // AnchorMatch.Found(index) | AnchorMatch.Missing(reason, lineNow)
// domain/TaskUseCases.kt:29
suspend fun toggleDone(model: JournalModel, index: Int): UseCaseResult
// ui/motion/Springs.kt:37,40
const val FADE_MS: Int = 180 / const val FADE_REDUCED_MS: Int = 150
```

### The widget skeleton
```kotlin
// Source: developer.android.com/develop/ui/compose/glance/{create-app-widget,build-ui,glance-app-widget}
class TasksWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(WidgetSizes.Compact, WidgetSizes.Regular))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as DotmarkApp).container
        container.ensureStarted()                                  // cold process: loads prefs + file
        val firstSettings = container.preferences.settings().first()
        provideContent {
            val state by container.repository.state.collectAsState()
            val settings by container.preferences.settings().collectAsState(firstSettings)
            val ticking by WidgetTicks.keys.collectAsState()
            WidgetContent(WidgetModel.of(state, settings, ticking), WidgetPalette.of(settings, LocalContext.current))
        }
    }
}
class TasksWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = TasksWidget() }
```

### List and actions
```kotlin
// Source: developer.android.com/develop/ui/compose/glance/{build-ui,user-interaction}
LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
    items(model.rows, itemId = { it.key.hashCode().toLong() }) { row ->         // stable ids keep scroll position
        Row(GlanceModifier.fillMaxWidth().clickable(actionStartActivity(WidgetRequest.Task(row.key).toIntent(context)))) {
            Image(
                provider = ImageProvider(if (row.ticking) R.drawable.widget_circle_done else R.drawable.widget_circle_outline),
                contentDescription = DESCRIPTION_MARK_DONE_TEXT,
                colorFilter = if (row.ticking) null else ColorFilter.tint(palette.overlay),
                modifier = GlanceModifier.size(48.dp).clickable(actionRunCallback<TickCallback>(row.ref.toParameters())),
            )
            // Text(maxLines = if (compact) 1 else 2), tag pills and counter only when !compact
        }
    }
}
class TickCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetTick.run((context.applicationContext as DotmarkApp).container, TaskRef.from(parameters) ?: return) {
            TasksWidget().updateAll(context)
        }
    }
}
```

### Pure test of the stale-anchor rule (JVM, no Android)
```kotlin
// Same fixtures as domain/TaskUseCasesTest.kt (UseCaseFixture + ByteDiff)
val f = UseCaseFixture(folder, journal("- [ ] a", "- [ ] b"))
val ref = TaskRef.of(f.model, f.index("- [ ] b"))
f.externalRewrite(journal("- [ ] nueva", "- [ ] b"))        // line shifted, text unchanged -> still found
assertTrue(Anchors.find(f.model, ref.toLineAnchor()) is AnchorMatch.Found)
f.externalRewrite(journal("- [ ] a", "- [ ] b editada"))      // changed -> Missing, nothing written
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `GlanceAppWidget.Content` | `provideGlance` + `provideContent`, session based on WorkManager | Glance 1.0.0-beta01 (2023-05) | Data must be read inside the session; `update()` does not re-run `provideGlance` of a live session |
| Fixed size layouts | `SizeMode.Responsive` (Android 12 responsive RemoteViews) | Glance 1.0 | Host picks the bucket without waking the app |
| Manual unit tests with inflated views | `runGlanceAppWidgetUnitTest` | Glance 1.1.0 | Composable-level assertions incl. click-action matchers; `setAppWidgetSize` since 1.2.0-rc01 |
| `ColorProviders` via glance-material3 | Own `ColorProvider(day, night)` from the app palette | n/a | One theme source |

**Deprecated/outdated:** `GlanceAppWidget.Content`; `glance-wear-tiles` (not used). Glance 1.3 alphas add snap scrolling for Android 17 (not needed).

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | Glance 1.2.0 (built on Compose runtime 1.7.8) runs with the project's Compose BOM 2026.02.01 and Kotlin 2.2.10 (no incompatibility report was found, which is absence) | Standard Stack | Build/runtime crash; first task is a compile-and-run spike; fall back to 1.3.0-alpha02 |
| A2 | Transitive WorkManager 2.7.1 works with `targetSdk 37`; pin 2.11.2 only if it misbehaves | Standard Stack | Session worker failures (widget blank); pin the newer stable |
| A3 | "Color del panel" = `DotmarkColors.glassUnderlay` | Pattern 6 | Wrong shade; one-line change, but visible to the user |
| A4 | The widget's "pending tasks" are `[ ]` only (not UNKNOWN, not `[>]` originals, not done context rows) | Pattern 1 | User expects `?` tasks too |
| A5 | Compact/Regular thresholds (e.g. width and height under about 3 cells = compact) behave right on the Fold's launcher on both displays | Pattern 6 | 2x2 shows the wrong layout; tune constants |
| A6 | `android:exported="false"` on the widget receiver is enough for the system's `APPWIDGET_UPDATE` | Pattern 6 | Widget missing from the picker; switch to `true` |
| A7 | Default `launchMode` of `MainActivity` is `standard` (no attribute in the manifest) and a Glance-launched intent without flags opens a second instance | Pattern 3 | Flags may be unnecessary (harmless) |
| A8 | Two successive `update()` calls (done glyph, then removal) look "instant enough" to the user | Pattern 2 | Needs the CheckBox alternative or a different feel; user judgement on the Fold |
| A9 | No undo is offered for a widget tick (spec silent); separate empty `UndoStack` | Pattern 2 | User wanted undo from the widget (would be a new feature/decision) |
| A10 | `ColorProvider(day, night)` is resolved host-side on API 31+ for text colour and image tint, as verified for backgrounds | Pattern 6 | AUTOMATIC theme would need an `update()` on system theme change |
| A11 | Code before `provideContent` is not re-run by `update()` on a live session | Pattern 5 | If it is re-run, nothing breaks (reading inside the composition is correct either way) |
| A12 | Glance gives each click target a distinct PendingIntent so extras of two rows do not collide, and builds its data URI without parameters | Pattern 3 | Wrong task opened/ticked; caught by an on-device test of two different rows |
| A13 | Hold time of the highlight beyond the 180 ms fade tokens (about 600 ms) is the agent's choice | Pattern 3 | User finds it too long/short |
| A14 | A state collector inside the process counts as "refresh on writes", not a "background watcher" under ADR-062 | Pattern 4 | Spec reading disagrees; fallback: explicit calls after each write path |
| A15 | `InvisibleActionTrampolineActivity` does not visibly flash or disturb the app task on One UI | Pitfall 5 | Visual glitch on tick; consider `actionSendBroadcast` fallback |
| A16 | A 2x2 widget needs `minWidth/minHeight` 110dp (70n-30 rule) | Pattern 6 | Default size on the Fold is 3x2 or similar; rely on `targetCell*` |

## Open Questions

1. **Which rows are "pending tasks" for the widget?**
   - Known: spec 12 §2 "tareas pendientes de primer nivel"; ADR-258 "las del bloque Pendientes ... las 5 primeras de primer nivel". The home's Pendientes block also contains UNKNOWN tasks, `[>]` originals whose copy is pending, done parents shown as context, notes with pending children and malformed entries.
   - Unclear: whether any of those belong in the widget. Ticking a done context row would reopen it, and a `[>]` original would be marked done.
   - Recommendation: only `[ ]` first-level tasks, in home order (A4). Ask the user to confirm (CLAUDE.md rule 3).
2. **Which token is "el color del panel"?** Recommendation: `glassUnderlay` (A3); `surface` and `backgroundSecondary` are the alternatives. Confirm on the Fold.
3. **Tapping a task while Pendientes has a tag filter or group-by-tag active**: recommendation: clear the Pendientes filter and group so the row is there (as `leaveVanishedDay` does); the alternative is to open and not highlight.
4. **"El círculo se rellena al instante"** cannot be client-side for a custom glyph (only compound buttons toggle on the host). Recommendation: the two-step update (A8), checked by the user on the Fold; if not enough, the options are the system `CheckBox`/`RadioButton` look or a different feel; both change D-03/D-08 and need the user.
5. **Spanish texts** not in the spec: no-file/no-permission message, empty state, singular «1 subtarea», picker label and description, content descriptions (reuse `DESCRIPTION_MARK_DONE` = "Marcar como hecha", `ui/components/StateIndicators.kt`). Propose them as an ADR "propuesta del agente, por confirmar" (precedent ADR-096).
6. **Position of the "+"** (start or end of the top row) and whether the left-handed setting mirrors it: spec says only "arriba" (discretion; recommend end, not mirrored).
7. **Pin WorkManager?** Decide after the Wave-0 spike (A2).

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK for Gradle | build and tests | via Gradle toolchain | Temurin 25 in `~/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2`; `java` is **not on PATH** (Android Studio JBR at `/usr/local/android-studio/jbr`) | Set `JAVA_HOME` or rely on the wrapper's toolchain; I did not run Gradle in this research |
| Android SDK | build | yes | platform `android-37.0`, build-tools 36.0.0 and 37.0.0 | — |
| `adb` | on-device check | binary yes (`/usr/bin/adb`) | — | `adb devices` lists **no device now**: the Z Fold must be connected by the user |
| Google Maven access | add Glance | yes (fetched POMs/AARs this session) | 1.2.0 | — |
| Z Fold with a launcher that accepts widgets | final verification | user-owned | — | Robolectric/Glance unit tests cover logic only; the visual and launcher behaviour need the device |

**Missing dependencies with no fallback:** a connected Fold for the manual checks (Wave-end checkpoint, as in plans 05.1-14/-21).

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2, Robolectric 4.18.1 (`@Config(sdk = [36])`), Compose `ui-test-junit4` (BOM), `kotlinx-coroutines-test` 1.11.0, + Glance `glance-testing`/`glance-appwidget-testing` 1.2.0 (new) |
| Config file | `app/build.gradle.kts` (`testOptions { unitTests.isIncludeAndroidResources = true }`); no separate test config |
| Quick run command | `./gradlew :app:testDebugUnitTest --tests "dev.tonatiuham.dotmark.widget.*" --tests "dev.tonatiuham.dotmark.domain.Widget*"` |
| Full suite command | `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` (the phase gate; last recorded baseline 1763 tests in `05.1-26-SUMMARY.md`) |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| WID-01 | First 5 first-level `[ ]` tasks, same order as `homeBlocks(...).pending`, overflow N, subtask counter, strict filter, `showNotes` key parity | unit (JVM) | `--tests "*WidgetTasksTest"` | ❌ Wave 0 |
| WID-01 | Compact: 1 line, no tags/counter; Regular: 2 lines, tags, counter; empty state; message state; background/colour per ThemeMode (LIGHT/DARK/AUTOMATIC day/night) | Glance unit (Robolectric context) | `--tests "*TasksWidgetContentTest"` | ❌ Wave 0 |
| WID-01 | Provider XML min 2x2, resizable, `updatePeriodMillis=0`, receiver registered | unit (parse resources / manifest) | `--tests "*WidgetManifestTest"` | ❌ Wave 0 |
| WID-02 | Tick writes exactly one line (ByteDiff), CRLF/BOM preserved, subtasks of a parent per ADR-089 | unit with real temp file | `--tests "*WidgetTickTest"` | ❌ Wave 0 |
| WID-02 | Stale widget: file changed between render and tick (shifted, edited, gone, duplicates changed, children changed) → bytes untouched, row back | unit | `--tests "*WidgetTickTest"` | ❌ Wave 0 |
| WID-02 | Cold process: new `FileRepository` + `start()` then tick; no active file / no permission → nothing written | unit | `--tests "*WidgetTickTest"` | ❌ Wave 0 |
| WID-02 | Tick does not touch the app's `UndoStack` | unit | `--tests "*WidgetTickTest"` | ❌ Wave 0 |
| WID-02 | Click actions: circle → `actionRunCallback<TickCallback>` with params; row → start activity; "+" → Create; "+N más" → Pending; message → Open | Glance unit (`hasActionRunCallbackClickAction`, `hasStartActivityClickAction`) | `--tests "*TasksWidgetContentTest"` | ❌ Wave 0 |
| WID-02 | `TaskRef` codec round-trip, hostile text | unit | `--tests "*WidgetTaskRefTest"` | ❌ Wave 0 |
| WID-02 | Request → composer open on Tarea after `Loaded`; request on cold `Loading`; dropped on `NoFile` | Robolectric + Compose | `--tests "*WidgetRequestUiTest"` | ❌ Wave 0 |
| WID-02 | Task request → Pendientes shown, row scrolled into view, `selection` highlight set then cleared; stale key opens Pendientes only; filter cleared; reduce motion path; `recreate()` does not re-run it | Robolectric + Compose | `--tests "*WidgetRequestUiTest"` | ❌ Wave 0 |
| WID-03 | Refresh on own write, external change, file switch, theme/accent/showNotes change; none on a write that leaves the widget unchanged; resume call | unit with fake `WidgetUpdater`, `FakeFileWatcher` | `--tests "*WidgetRefresherTest"` | ❌ Wave 0 |
| (guard) | New files respect `ArchitectureGuardTest` (domain pure, motion table updated, no logging) | existing | `--tests "*ArchitectureGuardTest"` | ✅ exists, table update needed |

### Sampling Rate
- **Per task commit:** the quick command (widget + the touched test classes).
- **Per wave merge:** `./gradlew :core:test :app:testDebugUnitTest`.
- **Phase gate:** `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` green, then the manual Fold checklist below, before `/gsd-verify-work`.

### Wave 0 Gaps
- [ ] Glance dependencies in `gradle/libs.versions.toml` and `app/build.gradle.kts`; empty `TasksWidget` builds and renders on the Fold (spike for A1/A2/A6/A12/A15).
- [ ] `domain/WidgetTasksTest.kt`, `domain/WidgetTaskRefTest.kt` (reuse `UseCaseFixture`, `TestModels`, `ByteDiff`).
- [ ] `widget/WidgetTickTest.kt` (temp-file fixture with a cold `testRepository`), `widget/WidgetRefresherTest.kt` (`FakeFileWatcher`, counting `WidgetUpdater`).
- [ ] `widget/TasksWidgetContentTest.kt` (Glance unit test; `LocalContext` needs Robolectric; default test size is 349x455 dp, set `setAppWidgetSize`, available since 1.2.0-rc01 `[CITED: developer.android.com reference]`).
- [ ] `ui/WidgetRequestUiTest.kt` (Robolectric Compose, `NoAllFilesAccessEnvironment` for the permission seam as in `MainActivitySmokeTest`).
- [ ] `AppContainer` constructor keeps compiling for existing tests (new members with defaults).

### Manual verification on the Z Fold (after the gate)
adb has no widget-add verb, so the user adds the widget from the launcher (long-press the home). Use the **release** APK and the debug one. Checklist: add at 2x2 (one line, no tags/counter), 3x3 and larger (two lines, tags, counter), resize both ways, both displays; theme LIGHT/DARK/AUTOMATIC (flip the system theme with the app closed); tick (check seen, then gone; no flash of a trampoline); tick after editing the file from the PC with the app closed (discard → task back, bytes of the file unchanged); "+" cold (composer + keyboard); tap a task cold and warm (Pendientes, scrolled, flash; no second app instance in Recents); "+N más"; no file / permission revoked message → first-use screen; empty state; switch file in Settings and background the app (widget follows); `adb shell dumpsys appwidget` for the provider sizes the launcher reports; filter the log by tag for errors and confirm no journal text is logged.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | — (local app, no accounts) |
| V3 Session Management | no | — |
| V4 Access Control | yes | Callback receiver is Glance's non-exported `ActionCallbackBroadcastReceiver`; widget receiver `exported` only as the launcher needs; the activity request never writes |
| V5 Input Validation | yes | Parse intent extras and `ActionParameters` defensively (unknown request, bad `TaskRef` → ignore); the file write is validated by `Anchors.find` + `ConflictResolver` |
| V6 Cryptography | no | — |
| V7 Error handling and logging | yes | No journal text in logs, intents' `data`/`action`, or exception messages (`widget/` is not scanned by the existing guard: add it) |
| V8 Data protection | yes | Task text is shown on the home screen and cached by the launcher as RemoteViews: by design (home-screen category only); mention in the spec update |

### Known Threat Patterns for Android widget + file journal

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Stale widget ticks another line / completes unseen subtasks | Tampering | Render-time `LineAnchor` re-found with `Anchors.find` (block included) + repository re-verification; ByteDiff tests |
| Forged intent to the exported `MainActivity` (other app) | Spoofing / Tampering | Request only navigates; never writes; validated parse |
| Forged callback / template PendingIntent (mutable template for lists) | Tampering | Explicit non-exported component targets; parameters validated; the write is verified anyway |
| Task text leaking through intent data/action or logs | Information disclosure | Extras only; no logging in `widget/`; R8 left on |
| Widget write races the app's write | Tampering | Single repository mutex and atomic temp + rename (existing) |
| Permission revoked while the widget still shows tasks | Denial of service | `loadLocked` re-checks `permission.hasAllFilesAccess()` on every start/refresh/write; widget shows last known until the next render |

## Sources

### Primary (HIGH confidence)
- `dl.google.com/dl/android/maven2/androidx/glance/{glance,glance-appwidget,glance-appwidget-testing,glance-material3}/1.2.0/*.pom` and `glance-appwidget/maven-metadata.xml`, `work-runtime-ktx/maven-metadata.xml`: versions and dependency versions.
- `glance-appwidget-1.2.0.aar` and `glance-appwidget-testing-1.2.0.aar` (downloaded into `/tmp/glance-aar/*`, inspected with `javap`/`unzip`): manifest components, proguard consumer rules, `GlanceAppWidget`/`AppWidgetSession`/`SessionWorker` API, `ApplyModifiers` day/night calls, `Glance.AppWidget.Text` ellipsize style, `LazyList` API (`itemId`).
- In-repo files read this session (paths and line ranges quoted above): `.spec/12-widget.md`, `.spec/decisions.md` (ADR-002, 061, 062, 095, 258), `.spec/04-file-sync.md` §3.4-3.7, `.spec/05-views.md` §3.1-3.1.1 and §7, `.spec/06-task-actions.md` §3.1, `.spec/07-create-entries.md` §4.1, `.spec/01-design.md`, `.spec/02-architecture.md`, `app/.../data/FileRepository.kt`, `RepositoryState.kt`, `domain/TaskUseCases.kt`, `domain/projection/*`, `core/.../action/LineAnchor.kt`, `ConflictResolver.kt`, `Actions.kt`, `ui/AppViewModel.kt`, `ui/AppRoot.kt`, `ui/layout/Shell.kt`, `ui/lists/*`, `ui/theme/*`, `di/AppContainer.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `ArchitectureGuardTest.kt`.

### Secondary (MEDIUM confidence)
- developer.android.com Glance pages: `/jetpack/androidx/releases/glance`, `/develop/ui/compose/glance/{create-app-widget,build-ui,user-interaction,glance-app-widget,testing}` (fetched this session).
- androidx-main source of `ActionCallbackBroadcastReceiver.kt` and `RunCallbackAction.kt` on GitHub (main branch, possibly newer than 1.2.0; confirmed against the 1.2.0 bytecode for the points used).

### Tertiary (LOW confidence)
- Web search for Compose-runtime incompatibilities with Glance 1.2.0: found nothing (absence only, A1).

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - versions read from Google Maven; compatibility with Compose BOM 2026.02.01 is A1.
- Architecture: HIGH for the in-repo seams (all read this session); MEDIUM for Glance session/trampoline behaviour on the Fold launcher (A5, A7, A12, A15).
- Pitfalls: HIGH for 2, 3, 6, 10 (from code), MEDIUM for 5, 9 (device checks needed).

**Research date:** 2026-12-13
**Valid until:** 2027-01-12 (Glance 1.3 may reach beta; re-check the version then)
