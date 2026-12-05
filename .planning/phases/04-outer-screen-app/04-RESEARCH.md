# Phase 4: Outer-Screen App - Research

**Researched:** 2026-12-04
**Domain:** Jetpack Compose app shell on top of a pure-JVM markdown core: pure view projections, verified file writes with a multi-level undo stack, custom frosted glass (two backends), spring/haptic motion catalogue, rubber-band overscroll, system file picker to real path, all-files-access permission flow.
**Confidence:** MEDIUM-HIGH (stack, APIs and Phase 1/3 reuse verified in this session; Robolectric-on-SDK-37 limitation, picker resolver, snackbar duration and Haze 1.7.2 window behavior are not)

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Visual baseline and glass (boundary change vs ROADMAP boundary note 2)**
- **D-01:** **Full glass now.** Phase 4 builds the real frosted glass for every surface it creates (rail, "+", screens menu, `EditSheet`, `EntryComposer`, `TagFilterSheet`, `UndoSnackbar`, `Banner`, `MigrationCard`, settings screen) with the approved tokens of `.spec/01-design.md` §3.1, §5, §6 (ADR-103..105) and the color roles of §4 in light/dark/automatic with the configurable accent. No throwaway "baseline" styling. — **Reversibility:** costly — every Phase 4 surface is built on `GlassBackend`; reverting means restyling them all.
- **D-02:** **Both `GlassBackend` implementations now** (ADR-076): native `RenderEffect` as default (ADR-103 `glass.backend.default`) and Haze as the second, switchable at a single point in the code. The no-blur fallback (tint over opaque) must stay legible (research `.spec/research/glass-motion.md` §3, Phase 1 D-14).
- **D-03:** **Full `.spec/01-design.md` §8 motion and haptics catalogue now**, with the approved springs and haptics (ADR-106, ADR-107) and the reduce-motion variants (`spring.reduced`, `motion.fade.reduced`), **including the custom iOS rubber-band `OverscrollEffect`** (`motion.overscroll`, c 0.55; glass must sit outside the node that receives it, per ADR-106).
- **D-04:** **Roadmap updated:** boundary note 2 in `.planning/ROADMAP.md` and STATE-01's wording in `.planning/REQUIREMENTS.md` now say glass and the motion catalogue land in Phase 4. Phase 8 keeps DSGN-01..04 as **verification and fixes** of `.spec/01-design.md` §11 across all surfaces (including those added in Phases 5–7, which reuse the Phase 4 `GlassBackend`). No `.spec/` change is needed for this; `.spec/roadmap.md` already puts the outer-screen app in Fase 3 and Phase 8's verification still closes spec 01.
- **D-05:** **Inner screen before Phase 5:** when the Fold is opened, the same single-list layout (with "+" and rail) simply stretches to the window. No width cap, no two panes. UI state survives fold/unfold (ARCH-02). Phase 5 replaces it.

**Gestures not covered by spec 06 (Phase 2 D-20)**
- **D-06:** **Unlisted swipe directions do nothing.** Swipe right on `[x]`, `[-]`, `[/]` and swipe left on `[x]`, `[>]`: the row does not move in that direction, no `SwipeBackground` is revealed, no haptic, nothing is written. Defined swipes stay as spec 06: right on `[ ]`/`UNKNOWN` = migrate, right on `[>]` = un-migrate, left on `[ ]`/`UNKNOWN` = cancel, left on `[-]`/`[/]` = un-cancel. Notes never swipe (NOTE-03). Record as a new ADR (clarifies spec 06 §3.2–§3.3) and add the wording to spec 06.

**Undo (clarifies spec 06 §3.5, ARCH-02 "pila de deshacer")**
- **D-07:** **Undo scope is exactly spec 06 §3.5:** complete, migrate, cancel and delete (including note delete, spec 08). No "Deshacer" after unchecking `[x]→[ ]`, un-migrate, un-cancel, text edits, creation, convert-to-task or fix-malformed.
- **D-08:** **Multi-level undo stack.** Each undoable action pushes its recorded inverse. Undo pops the newest entry and applies it through the verified pipeline (Phase 3 D-05..D-08); if its lines changed externally it is discarded with a warning and dropped from the stack.
- **D-09:** **Notice ~5 s, re-offers the next entry.** The `UndoSnackbar` stays about 5 s (Material "long"; accessibility services lengthen it automatically). Tapping "Deshacer" undoes the newest entry; if the stack still has entries, a new notice offers the next one, until the stack is empty or the user stops. A notice that times out does not drop its entry from the stack (Phase 7's Ctrl+Z will reach the same stack).
- **D-10:** **Stack lifetime:** lives in the ViewModel layer, survives fold/unfold, screen changes and configuration changes; **cleared on active-file switch or process death**; capped at ~20 entries (oldest dropped). An external change (nvim/Syncthing reload) does **not** clear it.
- **D-11:** D-06..D-10 are new decisions approved by the user: record them as new ADRs in `.spec/decisions.md` (next number after ADR-136 at that time) and add the wording to `.spec/06-task-actions.md` §3.2, §3.3, §3.5 and `.spec/02-architecture.md` §4 (undo stack) when implemented.

**Spec drift corrections (PROJECT.md "Pending Spec Corrections", approved 2026-12-04)**
- **D-12:** The user approved correcting **all six** stale texts. Phase 4 edits `.spec/` to match the governing ADRs, records the approval in `.spec/decisions.md`, and removes the rows from PROJECT.md's table:
  - #1 `.spec/glossary.md` "Migrar": copy goes to **tomorrow** (ADR-041).
  - #2 `.spec/09-tags.md` §3.1 and §6, and `.spec/glossary.md`: effective tags = **union** of own and parent's (ADR-085, `03` §3.7).
  - #3 `.spec/00-overview.md` §3 and `.spec/08-notes.md` §2: **each day's notes** next to that day's visible tasks (ADR-090, `05` §3.1).
  - #4 `.spec/glossary.md` "Ritual de migración": migrate, cancel **or mark done**; exit midway; "✓ hecho hoy" (ADR-093, spec 10).
  - #5 `.spec/glossary.md` widget: **minimum** 2x2, resizable (ADR-061).
  - #6 `.spec/glossary.md` "Copia de migración": later day **or the same day after the original** (ADR-123, `03` §3.9.1).
  Only the stale wording changes; no behavior changes.

**File choice (spec 04 §3.1, spec 15 §3)**
- **D-13:** **System document picker → real path.** First use and Settings > "Elegir otro" open Android's document picker (filtered to markdown/text MIME types). The returned URI is converted to a real filesystem path (external-storage documents provider → `/storage/emulated/0/...`), which is what `FileRepository.setActiveFile(path)` takes. A URI that cannot be resolved to a local path is rejected with a short message and the current file stays.
- **D-14:** **Only `.md` (case-insensitive) is accepted.** Any other name gets a short message; the current file stays (spec 15 §6). Cancelling the picker keeps the current file.

### Claude's Discretion
- Plan decomposition (roadmap suggests: navigation shell and states, views, actions and undo, creation and notes, tags, ritual, settings; glass/motion foundation likely first).
- UI test strategy (Compose UI tests on JVM/Robolectric vs instrumented on the Z Fold) — following the Phase 3 D-11 pattern of JVM-first plus a few device runs.
- UI strings in Spanish, taken from the specs where they give them ("Deshacer", "ver todas", "Ver qué pasó", "Hay N problemas de formato", "✓ hecho hoy", "no hay pendientes anteriores", "Elegir otro").
- Optimistic UI and its rollback on write failure (spec 06 §6 "La UI vuelve al estado anterior"), ViewModel/`StateFlow` shapes, navigation library or hand-rolled screen state.
- How the undo chain handles a discarded entry mid-chain (drop it and offer the next, with the warning).
- Exact MIME filter for the picker and URI-to-path conversion details.

### Deferred Ideas (OUT OF SCOPE)
- Undo after reverse toggles (uncheck, un-migrate, un-cancel), edits and creation: offered and declined (D-07); stays out unless a future spec change adds it.
- `.markdown` extension support: declined (D-14).
- In-app glass file browser: declined in favor of the system picker (D-13).
- Ctrl+Z access to the undo stack → Phase 7 (DeX).
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| ARCH-02 | Manual DI via one `AppContainer`; use cases; ViewModels; undo stack; state survives fold/unfold | `AppContainer` owns repo + `UndoStack`; `viewModelFactory` + lifecycle-viewmodel-compose 2.9.4; `configChanges` open question (OQ-5) |
| VIEW-01..03 | Pendientes, Terminadas, Migradas, Canceladas lists, edge cases | New pure `ui/…/projection` layer over `JournalModel` (no code exists); Pattern 2; Pitfall 2 |
| ACT-01..05 | Circle, swipes, edit sheet, delete, undo | `Actions.tapCircle/cancel/uncancel/deleteEntry/editEntry`, `MigrationActions.migrate/unmigrate`; custom swipe on foundation `AnchoredDraggable`; `EditAction` undo; Patterns 3, 4 |
| CRE-01..03 | EntryComposer, child creation, text rules | `Actions.createEntry`, `MigrationActions.createChild`; text rules already live in core `TextNormalizer`/`EntryEdits` (reuse, never duplicate); inline tag dropdown |
| NOTE-01..03 | Notas screen, edit/convert/delete, no swipes | `Actions.convertNoteToTask`, `editEntry`, `deleteEntry`; Notas projection |
| TAG-01..03 | Chips, boolean filter, group-by-tag | Pure filter/grouping in projection layer; union of own+parent tags is already in core (ADR-085) |
| RIT-01..02 | Ritual queue and card | Queue = pure projection; `migrate`/`cancel`/`tapCircle` actions; last-ritual date in DataStore (not the `.md`) |
| LAY-01..03 | Rail, "+", screens menu, hide on scroll | In-window glass overlays; `NestedScrollConnection` hide; rubber-band outside glass; Pattern 5, 6 |
| SET-01..02 | Settings and file switch | Extend `PreferencesStore`; picker + pure resolver; Pattern 7 |
| STATE-01 | Every §9 state | Map `RepositoryState`/`WriteOutcome`/`RepositoryEvent`/`conflictFiles` to UI states; Pattern 1 |
| SC-03 | External edit appears | `repeatOnLifecycle(STARTED)` + `refresh/startObserving/stopObserving`; Pitfall 5 |
| SC-04 | `.sync-conflict` warning | `FileRepository.conflictFiles` StateFlow already exists; Banner only |
</phase_requirements>

## Summary

Phase 4 is almost entirely new UI code over a finished data layer. Everything below the UI (parser, writer, insertion, migration/un-migration, `ConflictResolver`, `FileRepository.write(Action)` with anchored retry, `EditAction` undo) already exists and is green: baseline measured this session is `:core` 317 tests and `:app` 127 tests, 0 skipped [VERIFIED: gradle run this session]. The plan must treat those APIs as the contract and write thin use cases that call `Actions.*` / `MigrationActions.*` and `FileRepository.write`. The three pieces of genuinely new logic are: (1) a **pure view-projection layer** (which entry shows in which list, with which children/dates/tags, group-by-tag, boolean filter, ritual queue, malformed list) that does not exist anywhere yet; (2) the **undo stack** (a list of `EditAction`s owned by `AppContainer`); (3) the **glass + motion foundation** (two `GlassBackend`s, springs, haptics, rubber-band overscroll), which was proven only in a throwaway spike that was deleted from the tree but is recoverable from git.

The riskiest technical findings: Material3 1.4.0 `SwipeToDismissBox` cannot express D-06 cleanly (deprecated `confirmValueChange`, no spring config), so use a custom swipe on foundation `AnchoredDraggable` [VERIFIED: javap of cached AARs]; `Dialog`/`Popup`/`ModalBottomSheet`/`DropdownMenu` are separate windows and the native backdrop cannot cross windows, so every glass surface must be an **in-window overlay** (including the tag dropdown); and Robolectric 4.18.1 runs Compose UI tests including both glass backends only at **SDK 36** (SDK 37 click injection fails with `NoSuchMethodException`), so UI tests pin `@Config(sdk = [36])`.

**Primary recommendation:** Build bottom-up in this order: spec edits and ADRs (D-06..D-12), then glass/motion foundation (`ui/glass`, `ui/motion`, theme tokens), then the pure projection layer + use cases + `UndoStack` + `AppContainer` (all JVM-testable), then screens and ViewModels, then Settings/picker/permission, then two or three device runs on the Z Fold. Never re-derive core logic in the UI; every write goes through `FileRepository.write`.

## Project Constraints (from CLAUDE.md)

Source: `./CLAUDE.md` [VERIFIED: read this session, spanish text]. Treated with the authority of locked decisions.
- `.spec/` is the sole source of truth. Read order before touching a section: `.spec/README.md`, `00-overview.md`, `01-design.md`, then the section spec and the specs it links.
- No spec, no code: a missing section spec is created from `.spec/_template.md` in state Borrador and the user approves it before code.
- Contradiction or ambiguity with a spec: stop and ask; do not pick "the most reasonable". Open questions in a spec block the work that depends on them.
- On finishing: update the spec's **Estado** and date, tick acceptance criteria `- [x]`, record new decisions in `.spec/decisions.md`, move resolved open questions.
- Never invent requirements; propose missing needs as open questions.
- File integrity is critical (`03-markdown-format.md`, `04-file-sync.md`): no change may alter lines other than the action's.
- Roadmap order lives in `.spec/roadmap.md`.
- UI strings are Spanish. The private fixture `core/src/test/resources/fixtures/private/` is never printed or committed and the live file `~/documents/notas/bullet-journal.md` is never touched (CONTEXT specifics).

Planner implication: D-06..D-12 are decisions the user approved but the **specs are not yet edited**. A first task must edit `.spec/06`, `.spec/02`, `.spec/decisions.md` (ADR numbers after ADR-136) and the six glossary/spec drift texts, because "no spec, no code" and "contradiction: stop" otherwise block the UI tasks.

## Architectural Responsibility Map

This is a single-process Android app (no browser/server tiers). Tiers used: UI (Compose), ViewModel/presentation, Domain (use cases, projection), Data (`FileRepository`, `PreferencesStore`), Core (pure JVM).

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Parse/edit/insert/migrate/undo-retarget markdown | Core (`:core`) | — | Already built; UI must never touch lines [CITED: .spec/03, 04] |
| Atomic verified write, conflict policy, observing | Data (`FileRepository`) | — | Phase 3; serialized `write(action)` |
| Which entries appear in which list, filters, groups, ritual queue | Domain (pure projection, `:app` JVM-testable or `:core`) | ViewModel | New; pure so it is unit-testable and reusable by widget (Phase 6) |
| Undo stack of `EditAction` | Domain object owned by `AppContainer` | ViewModel | D-10: survives screen/config changes; cleared on file switch |
| Screen state, optimistic UI and rollback | ViewModel (`StateFlow`) | UI | Spec 06 §6 |
| Glass, motion, haptics, overscroll | UI (`ui/glass`, `ui/motion`) | — | Pure rendering concern; in-window overlays only |
| Lifecycle refresh/observe | UI (lifecycle binding) | Data | `repeatOnLifecycle(STARTED)` calls repo |
| File choice (picker, URI to path, `.md` check) | UI (ActivityResult) + pure resolver | Data (`setActiveFile`) | Resolver is pure and unit-tested |
| Permission request | UI (Intent) | Data (`PermissionChecker`) | Re-check on resume |
| Theme/accent/left-handed/prefs | Data (`PreferencesStore`/DataStore) | UI | Persisted locally, never in the `.md` |

## Standard Stack

### Core (already in the project)
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Kotlin | 2.2.10 | Language | Pinned by toolchain [VERIFIED: gradle/libs.versions.toml read this session] |
| AGP / Gradle | 9.5.3 / 9.6.0 | Build | Pinned [VERIFIED: baseline build ran this session] |
| Compose BOM | 2026.02.01 (UI/foundation 1.10.4, Material3 1.4.0) | UI | Already in catalog [VERIFIED: javap of resolved AARs] |
| kotlinx-coroutines | 1.11.0 | Async | In catalog |
| DataStore Preferences | in catalog | Prefs | Phase 3 `DataStorePreferencesStore` |
| `:core` | project | Parser/actions/undo | Phases 1-2 |

### New dependencies this phase (all need version-catalog entries)
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.9.4 | `viewModel(factory=)` | Every screen ViewModel [VERIFIED: POM returns HTTP 200 on dl.google.com this session] |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.9.4 | `collectAsStateWithLifecycle`, `repeatOnLifecycle` | State collection [VERIFIED: POM HTTP 200] |
| `androidx.window:window` (brings window-core) | 1.5.0 | `computeWindowSizeClass`/BREAKPOINTS_V1 | Only if a size class is consulted; D-05 needs no width logic, so **optional** this phase [VERIFIED: POM HTTP 200] |
| `dev.chrisbanes.haze:haze` | **1.7.2** (not 2.x: 2.x needs Kotlin 2.4) | Second `GlassBackend` | D-02 [VERIFIED: POM HTTP 200, scm github.com/chrisbanes/haze; Kotlin constraint from Phase 1 spike] |
| `org.robolectric:robolectric` | 4.18.1 (test) | JVM Compose UI tests | UI tests [VERIFIED: POM HTTP 200; ran green in /tmp/probe at SDK 36] |
| `androidx.compose.ui:ui-test-junit4` + `ui-test-manifest` | 1.10.4 via BOM (test) | `createComposeRule` | UI tests [VERIFIED: POM HTTP 200; ran in probe] |

Not needed: Navigation library (hand-rolled, see Pattern 1), Hilt/Koin (manual DI, ARCH-02), Material3 `SwipeToDismissBox`, `ModalBottomSheet`, `Dialog`, `DropdownMenu`, `Snackbar` host (see Don't Hand-Roll / Pitfall 1).

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Hand-rolled screen state | navigation-compose | Adds a dep and back-stack/serialization surface for ~7 destinations; spec 14 §3.5 wants state kept across fold, which a ViewModel-held `Screen` gives for free |
| Custom swipe on `AnchoredDraggable` | M3 `SwipeToDismissBox` | M3 1.4.0 `confirmValueChange` is deprecated and there is no spring config; direction gating per row state (D-06) is awkward [VERIFIED: javap] |
| Native backdrop only | Haze only | D-02 requires both; native has lower p90 (6.9 vs 8.2 ms outer) [CITED: .spec/research/glass-motion.md §6.5] |

**Installation (version catalog edits, not npm):**
```kotlin
// gradle/libs.versions.toml additions (shape)
lifecycle = "2.9.4"; haze = "1.7.2"; robolectric = "4.18.1"; window = "1.5.0"
// app/build.gradle.kts
implementation(libs.androidx.lifecycle.viewmodel.compose)
implementation(libs.androidx.lifecycle.runtime.compose)
implementation(libs.haze)
testImplementation(libs.robolectric)
testImplementation(libs.androidx.compose.ui.test.junit4)
debugImplementation(libs.androidx.compose.ui.test.manifest)
```
`testOptions { unitTests { isIncludeAndroidResources = true } }` is required for Robolectric [ASSUMED: standard Robolectric requirement, was set in the /tmp/probe build and tests passed; confirm when wiring].

**Version verification:** the Phase 3 legitimacy seam only supports npm/pypi/crates, so Maven coordinates were verified by fetching each POM from Google Maven / Maven Central this session (all HTTP 200: lifecycle-viewmodel-compose 2.9.4, lifecycle-runtime-compose 2.9.4, window 1.5.0, robolectric 4.18.1, haze 1.7.2, ui-test-junit4 1.10.4).

## Package Legitimacy Audit

`gsd-tools query package-legitimacy check` supports npm/pypi/crates only; no verdict is available for Maven. Substitute evidence gathered this session:

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| androidx.lifecycle (2) | Google Maven | years | n/a | AOSP | OK (first-party AndroidX, same group already used) | Approved |
| androidx.window:window | Google Maven | years | n/a | AOSP | OK | Approved (optional) |
| androidx.compose.ui test artifacts | Google Maven | years | n/a | AOSP | OK | Approved |
| org.robolectric:robolectric 4.18.1 | Maven Central | years | n/a | robolectric.org POM url | OK | Approved |
| dev.chrisbanes.haze:haze 1.7.2 | Maven Central | years | n/a | github.com/chrisbanes/haze (POM `<url>`, developer id chrisbanes) | OK; **already approved by ADR-076** and used in the Phase 1 spike | Approved |

**Packages removed due to SLOP verdict:** none.
**Packages flagged SUS:** none. No `checkpoint:human-verify` install gate is required (Haze and Robolectric were chosen/validated in Phase 1 and by the throwaway probe). Maven has no postinstall scripts.

## Architecture Patterns

### System Architecture Diagram

```
 Syncthing / nvim ──(file replaced)──▶ [file on shared storage]
                                          │ FileObserver (dir+file)
                                          ▼
 ┌───────────────────────── :app data layer (Phase 3, reuse) ───────────────────────┐
 │ AndroidFileWatcher ─▶ FileRepository ◀── write(Action) (serialized, anchored,     │
 │                         │  state: StateFlow<RepositoryState>                       │
 │                         │  events: SharedFlow<RepositoryEvent>                     │
 │                         │  conflictFiles / recentFiles: StateFlow                  │
 │ PreferencesStore (DataStore) ── theme, accent, leftHanded, ritual date ...         │
 └───────────────┬───────────────────────────────────▲────────────────────────────┘
                 │ Loaded(model) / states            │ WriteOutcome(Written{model,inverse} | Discarded | Rejected | NotWritable | Failed)
                 ▼                                   │
 ┌──────────── NEW domain layer (pure, JVM-testable) ─┴──────────────────────────────┐
 │ Projection: model ─▶ {Pendientes, Terminadas, Migradas, Canceladas, Notas,        │
 │             ritual queue, malformed list} ─▶ filter(tags AND/OR/NOT) ─▶ group-by-tag│
 │ Use cases: toggleDone, migrate/unmigrate, cancel/uncancel, editEntry, deleteEntry, │
 │            createEntry, createChild, convertNoteToTask, fixMalformed, undo         │
 │ UndoStack (owned by AppContainer, cap ~20): push(EditAction) on complete/migrate/  │
 │            cancel/delete only (D-07); undo = repo.write(topEditAction)             │
 └───────────────┬──────────────────────────────────────────────────────────────────┘
                 ▼
 ┌──────────── ViewModels (viewModelFactory, StateFlow) ─────────────────────────────┐
 │ AppViewModel: Screen (Pendientes|Terminadas|…|Ritual|Settings), filter, group mode,│
 │   open sheet, snackbar queue; optimistic row state + rollback on non-Written      │
 └───────────────┬──────────────────────────────────────────────────────────────────┘
                 ▼
 ┌──────────── Compose UI (single Activity, one window) ─────────────────────────────┐
 │ GlassBackend (native | Haze) ─ rememberSource() ─ list = glassSource (OVERSCROLL   │
 │ node inside) ; rail, "+", ScreensMenu, EditSheet, EntryComposer, TagFilterSheet,  │
 │ UndoSnackbar, Banner = glassSurface SIBLINGS drawn after the list, same window    │
 │ Motion tokens (springs, haptics, reduce-motion) · lifecycle: repeatOnLifecycle     │
 │ (STARTED){refresh; startObserving} finally{ NonCancellable stopObserving }         │
 └──────────────────────────────────────────────────────────────────────────────────┘
 Picker: ActivityResult(OpenDocument) ─ URI ─▶ pure resolver ─▶ path ─▶ ".md"? ─▶ repo.setActiveFile(path) + undo.clear()
```

### Recommended Project Structure (spec 02 §5, CONTEXT integration points)
```
app/src/main/java/dev/tonatiuham/dotmark/
├── MainActivity.kt        # single Compose entry; builds AppContainer once (Application)
├── di/AppContainer.kt     # repo, prefs, UndoStack, use cases, GlassBackend choice
├── domain/                # use cases + UndoStack + projection (pure Kotlin, no android.*)
├── ui/
│   ├── theme/             # replace template: tokens §3.1/§4/§5/§6
│   ├── glass/             # GlassBackend, Native, Haze, GlassSurface, no-blur fallback
│   ├── motion/            # springs, haptics, reduce-motion, RubberBandOverscroll
│   ├── layout/            # shell, Rail, PlusButton, ScreensMenu, hide-on-scroll
│   ├── pending|done|migrated|cancelled|notes|migration|settings/
│   └── components/        # TaskRow, SwipeRow, Chip, Banner, UndoSnackbar, sheets
```
Keep `domain/` free of `android.*` so the `ArchitectureGuardTest` pattern (exists in `app/src/test/.../ArchitectureGuardTest.kt`) can be extended to guard it [VERIFIED: file exists, read this session; contents not quoted here].

### Pattern 1: Hand-rolled navigation held in a ViewModel; states mapped from the repository
**What:** `sealed interface Screen` (Pendientes, Terminadas, Migradas, Canceladas, Notas, Ritual, Settings) plus overlay state (open sheet, filter) live in a ViewModel built with `viewModelFactory { initializer { … AppContainer … } }` (lifecycle 2.9.4). `RepositoryState` maps one-to-one to §9 states.
**When:** always. State survives configuration change and fold/unfold without `rememberSaveable` gymnastics (ARCH-02, D-05, D-10).
**Repository states to render** [VERIFIED: app/.../data/RepositoryState.kt:10-30]:
```kotlin
data object Loading : RepositoryState
data object NoFile : RepositoryState
data object NoPermission : RepositoryState
data class NotFound(val path: String) : RepositoryState
data class ReadOnly(val path: String) : RepositoryState
data class ReadFailed(val path: String) : RepositoryState
data class Loaded(val path: String, val fingerprint: String, val model: JournalModel) : RepositoryState
```
**Write outcomes to handle exhaustively** [VERIFIED: app/.../data/RepositoryState.kt:52-74]: `Written(fingerprint, model, inverse, warnings)`, `NoChange`, `Rejected(reason)`, `Discarded(info)`, `NotWritable(reason)`, `Failed(cause)`. Optimistic UI rolls back on anything that is not `Written`/`NoChange` (spec 06 §6).
Use `when` without `else` so a new variant fails compilation.

### Pattern 2: Pure view-projection layer (no existing code)
**What:** `fun project(model: JournalModel, view: ViewKind, filter: TagFilter?, group: Boolean): ViewContent` where each row carries `index` (line index into the model), `date`, `children`, effective tags and a `kind`. Use the model accessors `kindAt`, `dateOf`, `childrenOf`; tags come from core's union logic (ADR-085), do not recompute.
**Rules to encode (from specs 05, 08, 09, 10, ADR-090/093):** Pendientes = all `[ ]` plus `UNKNOWN` tasks newest original date first, file order within a day; each day's notes appear next to that day's visible tasks (D-12 #3); done parent with pending child shows the child; "recent done" block of N; ritual queue = first-level `[ ]` before today, most recent to oldest, subtasks travel with parent.
**Performance:** `findMigrationCopy` is O(n) per call [ASSUMED: observed in code reading, not benchmarked]; do not call it per row. The real file has ~117 format problems and thousands of lines; compute projections once per `Loaded` model on `Dispatchers.Default` and expose as `StateFlow`, never in composition.
**Testing:** pure JVM tests with models built from strings; no Robolectric needed.

### Pattern 3: Use cases are thin; undo entry is built from `WriteOutcome.Written`
Use-case examples (names from ARCH-02) call core factories and then `repo.write`:
```kotlin
// Source: core/src/main/kotlin/.../action/Actions.kt:21-52, MigrationActions.kt:18-33 [VERIFIED: grep this session]
Actions.createEntry(targetDate, kind, rawText, fieldTags)   // (LocalDate, NewEntryKind, String, List<String>)
Actions.tapCircle(model, index)
Actions.cancel(model, index) ; Actions.uncancel(model, index)
Actions.deleteEntry(model, index)
Actions.editEntry(model, index, newText, fieldTags)
Actions.convertNoteToTask(model, index)
Actions.fixDayHeading(model, index) ; Actions.hoistMalformedEntry(model, index) ; Actions.makeChildOfPrevious(model, index)
MigrationActions.migrate(model, index, targetDate) ; MigrationActions.unmigrate(model, index) ; MigrationActions.createChild(...)
```
`Actions.*` take the **current** `JournalModel` from `RepositoryState.Loaded`, so each use case must read the latest model at call time, not a captured one.
Undo entry from a successful write (from the Phase 3 test pattern):
```kotlin
// Source: core UndoActionTest pattern, summarized from session reading [CITED: core/src/test/.../UndoActionTest.kt]
EditAction(AttemptedAction(ActionKind.UNDO, target), outcome.model, outcome.inverse)
```
`base` = `outcome.model` (the model after the write), `edit` = `outcome.inverse`; `ActionKind` has `UNDO` [VERIFIED: core/.../action/Action.kt:7-22, "UNDO,"]. Push **only** for toggle-to-done, migrate, cancel, delete (D-07). `FileRepository.write(EditAction)` re-targets the inverse by anchors (`Anchors.find`) and returns `Discarded` if lines changed; on `Discarded` the use case drops the entry and the VM shows the "Ver qué pasó" warning, then offers the next entry (D-08, D-09).
The stack is a plain class (`ArrayDeque<UndoEntry>`, cap 20 drop-oldest) owned by `AppContainer` (not by a ViewModel instance, so it outlives VM recreation; D-10 "layer"), cleared in the file-switch use case and on process death implicitly.

### Pattern 4: Custom swipe row on foundation `AnchoredDraggable` (D-06)
**What:** per-row `AnchoredDraggableState` whose anchors are built from the row's `TaskState`: right-anchor only for `[ ]`/`UNKNOWN`/`[>]`, left-anchor only for `[ ]`/`UNKNOWN`/`[-]`/`[/]`; no anchor in a disallowed direction means no movement, no background, no haptic (D-06 satisfied structurally). Settle with `springFromIos`-derived specs; fire `GESTURE_THRESHOLD_ACTIVATE` once when crossing the threshold; on release past threshold call the use case, then animate row out and let `Modifier.animateItem` reflow.
**Why not M3:** `SwipeToDismissBox` `confirmValueChange` is deprecated and it takes no spring spec [VERIFIED: javap of material3 1.4.0 AAR this session]. Foundation 1.10.4 has `AnchoredDraggableState`, `anchoredDraggable`, `animateItem`, `LocalOverscrollFactory` [VERIFIED: javap].
Notes (`LineKind` note) never get the modifier (NOTE-03).

### Pattern 5: Glass as sibling overlays inside one window
**Backend interface** (spike shape, recoverable with `git show 9f650c0^:spike-glass/...`):
```kotlin
interface GlassBackend {
    @Composable fun rememberSource(): GlassSource
    fun Modifier.glassSource(source: GlassSource): Modifier   // applied to the scrolling list's container
    fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier
}
```
Draw order inside every glass surface, identical in both arms: **opaque underlay, blur, tint, noise, border** [CITED: .spec/research/glass-motion.md §3, line 89]. Native arm records the source once into a `GraphicsLayer`; each surface draws a translated copy through a `BlurEffect` layer:
```kotlin
// Source: Phase 1 spike (git show 9f650c0^) [CITED: .spec/research/glass-motion.md §4]
blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
blurLayer.record { translate(-pos.x, -pos.y) { drawLayer(sourceLayer) } }
```
Glass surfaces must be **siblings** of the scrolling list, not children, so the rubber-band transform on the list does not deform them [CITED: .spec/research/glass-motion.md lines 90, 174].
Approved token values (read this session) [VERIFIED: .spec/research/glass-motion.md §7 table, lines ~366-396; copy to code only from the approved ADR-103..107 text in `.spec/01-design.md`, re-verify there]: `glass.blur.rail` 12 dp, `glass.blur.sheet` 28 dp, `glass.tint.dark` 0,72, `glass.tint.light` 0,80, `glass.rim.style` vertical, `glass.rim.top` 0,35, `glass.rim.side` 0,10, `glass.rim.width` 1 dp, `glass.noise` 0,00 (sin ruido), `radius.chip` 8 dp, `radius.row` 12 dp, `radius.surface` 16 dp, `radius.sheet` 28 dp.
Springs, quoting the table: `spring.rail` `bouncy` (ζ 0,70, k 157,9); `spring.sheet` `bouncy` (ζ 0,70, k 157,9); `spring.reflow` `sutil-0.75` (ζ 0,75, k 246,7); `spring.press` `press-0.20` (ζ 0,90, k 987,0); `spring.reduced` `reducido-0.35` (ζ 1,00, k 322,3); `press.scale` 0,96; `press.brighten` +0,10; `motion.overscroll` `rubber` (banda elástica de iOS).
Haptic picks quoted from the table: `haptic.check` `KEYBOARD_TAP`; `haptic.swipeThreshold` `GESTURE_THRESHOLD_ACTIVATE`; `haptic.migrate` `CONTEXT_CLICK`; `haptic.ritualDecision` `SEGMENT_TICK`.
Spring helper (spike, mass 1):
```kotlin
fun springFromIos(durationS: Float, bounce: Float): SpringSpec<Float> =
    spring(dampingRatio = 1f - bounce, stiffness = ((2.0 * PI / durationS).toFloat()).let { it * it })
```
Since the approved tokens already state ζ and k, prefer `spring(dampingRatio = ζ, stiffness = k)` directly with named constants and keep one unit test asserting those numbers equal the spec.
No-blur fallback (API 31/32 with blur off or low-power): tint over **opaque** underlay must stay legible (D-02, Phase 1 D-14).

### Pattern 6: Haptics, reduce-motion and rubber-band overscroll
- Haptic constants available in Compose UI 1.10.4 `PlatformHapticFeedbackType`: `Confirm`, `ContextClick`, `GestureEnd`, `GestureThresholdActivate`, `KeyboardTap`, `LongPress`, `Reject`, `SegmentFrequentTick`, `SegmentTick`, `TextHandleMove`, `ToggleOff`, `ToggleOn`, `VirtualKey` [VERIFIED: javap of ui 1.10.4 this session, static fields listed]. So all four chosen picks exist; call `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.KeyboardTap)` etc. Samsung may silence some constants by user setting (research §4, line 230, unproven); the user's session recorded no silent constant.
- Reduce motion: detect via `Settings.Global.ANIMATOR_DURATION_SCALE == 0` [ASSUMED: the Samsung "Quitar animaciones" switch writing this key is **unconfirmed** by the research session, glass-motion.md open question line 490]. Treat it as best effort and also honor `spring.reduced`/`motion.fade.reduced` through one `LocalReduceMotion` composition local so it can be tested.
- Rubber band: custom `OverscrollEffect` (`applyToScroll`, `applyToFling`, `isInProgress`, `node`) provided via `LocalOverscrollFactory` (not the deprecated `LocalOverscrollConfiguration`), c = 0,55, applied with `Modifier.overscroll` on the list node only [CITED: .spec/research/glass-motion.md lines 169-174].

### Pattern 7: File choice (picker, resolver, permission)
- Launch `ActivityResultContracts.OpenDocument` with MIME filter `arrayOf("text/markdown", "text/x-markdown", "text/plain", "application/octet-stream")` [ASSUMED: Android's MIME table for `.md` varies by version; search found no authoritative row for `md` (WebSearch this session), so keep the filter permissive and make the **extension check the real gate**, D-14].
- Pure resolver `resolve(authority: String, documentId: String): String?` (unit-tested): authority `com.android.externalstorage.documents`; docId `primary:rel/path` → `/storage/emulated/0/rel/path`; docId `<VOLUME>:rel/path` → `/storage/<VOLUME>/rel/path`; docId starting `raw:` → the remaining text as the path; any other authority (downloads, media, drive) → `null` → short message, current file stays (D-13) [ASSUMED: mapping from AOSP ExternalStorageProvider convention; verify on the Z Fold with the real picker in the device run]. Reject any resolved path containing `..` segments and require `Files.isRegularFile` before `setActiveFile`.
- `.md` check case-insensitive on the final path segment (D-14); cancel keeps the file.
- Permission: `Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))`; re-check `Environment.isExternalStorageManager()` (through the existing `PermissionChecker`) on every resume [CITED: developer.android.com storage permissions; behavior reviewed in session]. `AndroidPermissionChecker`/`PermissionChecker` exist from Phase 3 [VERIFIED: files listed under app/.../data/].
- Phase 3 instrumented test `StoragePermissionInstrumentedTest` already exercises permission revoke/grant on device [VERIFIED: read this session, head of file].

### Pattern 8: Lifecycle binding (SC-03)
```kotlin
// Source: pattern from Phase 3 FileRepository API [VERIFIED: FileRepository.kt:78-134 funs start/setActiveFile/refresh/startObserving/stopObserving]
LaunchedEffect(Unit) { repo.start() }
val lifecycle = LocalLifecycleOwner.current.lifecycle
LaunchedEffect(lifecycle) {
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        repo.refresh(); repo.startObserving()
        try { awaitCancellation() } finally { withContext(NonCancellable) { repo.stopObserving() } }
    }
}
```
`stopObserving()` is `suspend`, so it must run in `NonCancellable` or it is skipped when the block is cancelled (Pitfall 5).

### Anti-Patterns to Avoid
- **Using `Dialog`, `Popup`, `ModalBottomSheet`, `DropdownMenu`, `ExposedDropdownMenu`, or the Material `Snackbar`/`SnackbarHost` window behavior for glass surfaces.** They are separate windows; the native backdrop (a `GraphicsLayer` in the main window) cannot be sampled across windows, and Haze 1.7.2's cross-window behavior is unverified. Build in-window overlays with `imePadding()` for the keyboard.
- **Re-implementing text rules, tag union, anchors or migration relation in UI code.** All live in core; UI passes raw text and tags.
- **Calling `repo.write` with a captured stale model/index.** Always derive the action from the model in the latest `Loaded` state at tap time.
- **Putting glass inside the overscroll node.** The rubber band will deform it.
- **Reading the live file or the private fixture in tests.**

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Markdown line editing, tag union, text normalization, malformed fixes | UI-side string manipulation | `:core` `Actions`/`MigrationActions`/`EntryEdits`/`TextNormalizer` | File integrity (ADR rules); verified round-trip |
| Atomic write, conflict policy, retarget on external change | UI retry loops | `FileRepository.write` + `EditAction` + `Anchors` | Phase 3 verified pipeline, anchored retry/discard |
| File watching | Own `FileObserver` | `AndroidFileWatcher` via repo `startObserving` | Weak-reference and rename pitfalls already handled [CITED: AndroidFileWatcher.kt kdoc] |
| Date text | `DateTimeFormatter` | `SpanishDates` | Locale-independent tables: `DAYS = listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")`, `MONTHS = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")` [VERIFIED: core/.../dates/SpanishDates.kt:10-14] |
| Second glass blur arm | Own blur shader | Haze 1.7.2 (`HazeGlassBackend`) | ADR-076 |
| ViewModel factories/lifecycle collection | Custom lifecycle observers | lifecycle-viewmodel-compose / runtime-compose 2.9.4 | Standard |
| Swipe physics | Manual pointer math | foundation `anchoredDraggable` | Velocity, snap, nested-scroll integration |
| Content-uri→path for **non-external-storage** providers | Copying to cache or guessing | Reject (D-13) | The file must be a real shared-folder path for atomic `rename` |

**Key insight:** the only genuinely new algorithms are projection and the glass/overscroll rendering; everything else is wiring of verified parts. Resist adding "convenience" logic that duplicates core.

## Common Pitfalls

### Pitfall 1: Separate windows kill the native glass
**What goes wrong:** a tag dropdown, sheet or snackbar built with a framework window renders without blur or crashes the backdrop.
**Why:** `GraphicsLayer` source lives in the main window; `Dialog`/`Popup`/`ModalBottomSheet`/`DropdownMenu` create their own windows.
**Avoid:** in-window overlays for every surface, scrim as a sibling, `imePadding()` for the composer keyboard. TagFilterSheet, EditSheet, EntryComposer included.
**Warning sign:** a glass surface that is flat tint only in one screen.

### Pitfall 2: Projection cost and recomposition on a 1000+ line file
**What goes wrong:** rebuilding lists or calling O(n) lookups in composition drops frames on 120 Hz.
**Avoid:** project on `Dispatchers.Default` once per model; stable `key = index`-independent keys (line index shifts after any write; use a stable key such as `(date, ordinal, text)` or the model's identity for the row if available), `LazyColumn` with `animateItem`. [ASSUMED: row key strategy; validate with the reflow animation test]
**Warning sign:** rows animate wrongly after a write because keys changed.

### Pitfall 3: Stale model/index in a gesture
**What goes wrong:** action built from an old model after an external change targets the wrong line.
**Avoid:** build `Action`s from `repo.state.value` at gesture-end; the anchored pipeline then guards residual races. Unit test: external change between render and tap yields `Discarded`, not a wrong write.

### Pitfall 4: Undo chain edge cases
**What goes wrong:** timed-out snackbar drops the entry (D-09 forbids), a discarded entry blocks the chain, or file switch leaves entries pointing to another file.
**Avoid:** snackbar timeout never pops; `Discarded` pops and offers next; `clear()` inside the switch-file use case before `setActiveFile` completes; cap 20 drop-oldest. Unit-test all four.

### Pitfall 5: Lifecycle observe/stop leaks
**What goes wrong:** `stopObserving()` skipped on cancellation, or `refresh` before permission re-check shows stale `NoPermission`.
**Avoid:** `NonCancellable` stop (Pattern 8); on resume run permission check first then `refresh()`.

### Pitfall 6: Robolectric SDK
**What goes wrong:** `@Config(sdk=[37])` + `performClick` throws `NoSuchMethodException` in `InputManagerEventInjectionStrategy` (Espresso) [VERIFIED: reproduced in /tmp/probe this session]. 
**Avoid:** `@Config(sdk = [36])` on every Compose UI test (or a `robolectric.properties` with `sdk=36`). Both glass backends compose at 36 [VERIFIED: `GlassProbeTest` passed]. JVM tests cannot judge blur appearance; the device run must.

### Pitfall 7: Material3 1.4.0 gaps
`TimePickerDialog` does not exist (use an in-window glass sheet around `TimePicker`/`TimeInput` if the ritual or settings need time; check spec 15 first, this may not be needed this phase) [VERIFIED: javap]. `SnackbarDuration` has no documented ms values [the "~5 s" in D-09 is the user's decision: implement a custom `UndoSnackbar` with a coroutine `delay(5_000)` so the duration is explicit and testable, and lengthen it when accessibility timeout is enabled via `AccessibilityManager.getRecommendedTimeoutMillis`] [ASSUMED: API usage; verify in implementation].

### Pitfall 8: 117 format problems on day one
The "Hay N problemas de formato" banner and the malformed list must be lazy lists with per-item fix actions (core fixes are index-based). After each fix indices shift: refetch the list from the new `Loaded` model, do not keep indices.

### Pitfall 9: Fold/unfold
D-05 and ARCH-02 require state to survive. Activity recreation destroys composition state but not ViewModels; `rememberSaveable` for scroll and sheet text is a backup. Whether to add `android:configChanges` is an open question (OQ-5): the default (let the Activity recreate with ViewModel state) is the safer, documented route [CITED: developer.android.com foldables "App continuity": app stops and restarts on fold/unfold; preserve and restore state].

## Code Examples

### Edit/undo wiring (use case)
```kotlin
// Source: composed from verified signatures above (Actions.tapCircle, FileRepository.write, WriteOutcome.Written, EditAction, AttemptedAction)
suspend fun completeTask(index: Int): UseCaseResult {
    val loaded = repo.state.value as? RepositoryState.Loaded ?: return UseCaseResult.NotReady
    val action = Actions.tapCircle(loaded.model, index)
    return when (val out = repo.write(action)) {
        is WriteOutcome.Written -> {
            if (becameDone(loaded.model, index)) undo.push(
                UndoEntry(EditAction(AttemptedAction(ActionKind.UNDO, lineText), out.model, out.inverse)))
            UseCaseResult.Done
        }
        WriteOutcome.NoChange -> UseCaseResult.Done
        is WriteOutcome.Discarded -> UseCaseResult.Warn(out.info)
        is WriteOutcome.Rejected, is WriteOutcome.NotWritable, is WriteOutcome.Failed -> UseCaseResult.RollBack
    }
}
```
(`becameDone`, `UndoEntry`, `UseCaseResult`, `lineText` are new project types the plan defines. `tapCircle` also toggles `[x]` back to `[ ]`; push only on the transition to done, D-07.)

### Rail hide on scroll
```kotlin
// NestedScrollConnection on the list container (not on the overscroll node's children transform)
override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
    if (available.y < -threshold) hidden = true else if (available.y > threshold) hidden = false
    return Offset.Zero
}
// "scroll stops" => reveal; list shorter than viewport => never hide (LAY-03)
```

### Compose UI test under Robolectric (proven)
```kotlin
// Source: /tmp/probe ProbeTest.kt, GlassProbeTest.kt (passed) [VERIFIED]
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProbeTest {
    @get:Rule val rule = createComposeRule()
    @Test fun clickChangesText() {
        rule.setContent { var n by remember { mutableIntStateOf(0) }; Text("count $n", Modifier.clickable { n++ }) }
        rule.onNodeWithText("count 0").assertIsDisplayed().performClick()
        rule.onNodeWithText("count 1").assertIsDisplayed()
    }
}
```

### URI resolver unit test shape
```kotlin
@Test fun primary() = assertEquals("/storage/emulated/0/notas/a.md", resolve("com.android.externalstorage.documents", "primary:notas/a.md"))
@Test fun sd()      = assertEquals("/storage/1A2B-3C4D/a.md", resolve("com.android.externalstorage.documents", "1A2B-3C4D:a.md"))
@Test fun other()   = assertNull(resolve("com.android.providers.downloads.documents", "msf:12"))
@Test fun dotdot()  = assertNull(resolve("com.android.externalstorage.documents", "primary:../x.md"))
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `LocalOverscrollConfiguration` | `LocalOverscrollFactory` | Compose foundation 1.7+ | Use the factory for the rubber band [CITED: glass-motion.md line 174] |
| `SwipeToDismiss` / M3 `confirmValueChange` | `AnchoredDraggable` custom | M3 1.4.0 deprecates | Custom row |
| `rememberViewModel` ad hoc | `viewModelFactory { initializer }` | lifecycle 2.5+ | Manual DI without Hilt |
| Haze 2.x | Haze **1.7.2** | 2.x needs Kotlin 2.4 | Pin 1.7.2 |

**Deprecated/outdated:** `LocalOverscrollConfiguration`; M3 `SwipeToDismissBox.confirmValueChange`; no `TimePickerDialog` in M3 1.4.0.

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | `isIncludeAndroidResources = true` is needed for Robolectric and was set in the probe | Standard Stack | Tests fail to resolve resources; trivial fix |
| A2 | `findMigrationCopy` O(n) cost is significant at real file size | Pattern 2 | Premature optimization or, if worse, jank; benchmark early |
| A3 | Row key strategy (not raw line index) is needed for correct reflow animation | Pitfall 2 | Wrong animations after writes |
| A4 | Android MIME table maps `.md` inconsistently, so a permissive MIME filter plus extension gate is required | Pattern 7 | Picker may grey out `.md` files if filter too narrow; verify on device |
| A5 | docId mapping (`primary:`, `<vol>:`, `raw:`) matches ExternalStorageProvider | Pattern 7 | Wrong path for SD card or other volumes; device-verify |
| A6 | Samsung "Quitar animaciones" writes `ANIMATOR_DURATION_SCALE` | Pattern 6 | Reduce-motion not detected (glass-motion.md open question) |
| A7 | `AccessibilityManager.getRecommendedTimeoutMillis` is the right way to lengthen the 5 s notice | Pitfall 7 | Snackbar too short for accessibility users |
| A8 | Haze 1.7.2 behavior across windows is irrelevant because everything is in-window | Pitfall 1 | None if in-window rule is followed |
| A9 | Default Activity recreation (no `configChanges`) is acceptable for fold/unfold | Pitfall 9 | If user dislikes flicker on fold, add `configChanges`; spec 14 §3.5/§6 decides |
| A10 | Domain/projection can live in `:app` pure Kotlin (not `:core`) | Structure | If widget (Phase 6) needs it outside `:app`, move to `:core` later; core has no Android deps either way |

## Open Questions

1. **Parent/child display in lists.** Spec 05 says child hierarchy is shown; when a child is `[ ]` but its parent is `[x]` (VIEW-03 edge case) the projection must follow spec 05 §6 exactly.
   - Known: VIEW-03 text covers the done-parent/pending-child case.
   - Unclear: exact display of a child whose parent is not in the same list (e.g. Canceladas child under a pending parent).
   - Recommendation: planner reads `.spec/05-views.md` §3, §6 line by line when writing projection tests; if ambiguous, **stop and ask** (CLAUDE.md rule 3), do not guess.
2. **Notas children and tags.** Notes with indented children: which child kinds show, and does Notas filter by inherited tags? Recommendation: same projection rules as spec 08 §2/§7 and ADR-101; ask if ambiguous.
3. **Snackbar duration.** D-09 says ~5 s; Material long duration ms are unverified. Recommendation: explicit 5 000 ms delay in a custom `UndoSnackbar`.
4. **POST_NOTIFICATIONS timing.** Notifications are Phase 7; do not request the permission in Phase 4 unless spec 15 requires a toggle that needs it. Recommendation: Settings shows the notification option only per spec 15; ask if the toggle must request the permission now.
5. **`configChanges` vs recreation.** See Pitfall 9. Recommendation: rely on ViewModel-held state; decide on device run.
6. **Phase 3 review items still open:** WR-01, WR-05, IN-01, IN-06, IN-02 (see `03-REVIEW-DISPOSITION.md`). Recommendation: planner reads that file and decides per item whether any touches Phase 4 code paths (write retry, observing) before starting use cases.
7. **Reduce-motion detection on Samsung** is unconfirmed (glass-motion.md line 490). Treat as best-effort.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK (Android Studio jbr) | Gradle | ✓ | `/usr/local/android-studio/jbr` | — |
| Android SDK | build | ✓ | `/home/tona/Android/Sdk` (local.properties) | — |
| Gradle wrapper | build/tests | ✓ | 9.6.0 | — |
| Robolectric android-all SDK 36 jar | JVM UI tests | ✓ (cached/downloaded by probe run) | 36 | none for 37 |
| Maven Central / Google Maven (network) | new deps | ✓ | HTTP 200 on all POMs | — |
| Z Fold device via adb | final device runs | unknown at research time (not probed; Phase 3 plan requires manual precondition) | — | planner adds human checkpoint |

**Missing with no fallback:** none for JVM work. Device runs need the user to connect the phone (Phase 3 plan 09 precondition: authorized samsung device).

## Validation Architecture

Nyquist enabled: no `.planning/config.json` exists, so the key is absent and treated as enabled [VERIFIED: config absent this session, per orchestrator note].

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit4 + Kotlin test for `:core`/`:app` unit tests (baseline: core 317, app 127, 0 skipped); add Robolectric 4.18.1 + Compose `ui-test-junit4` 1.10.4 for UI |
| Config file | `app/build.gradle.kts`; add `robolectric.properties` (`sdk=36`) under `app/src/test/resources/` |
| Quick run command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests '<pattern>'` |
| Full suite command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| Device run | `./gradlew :app:installDebug :app:installDebugAndroidTest && adb shell am instrument -w -e class <FQCN> dev.tonatiuham.dotmark.test/androidx.test.runner.AndroidJUnitRunner`; success is a final `OK (N tests)` with N>0 because `am instrument` exits 0 even on failure [CITED: 03-09-PLAN.md lines 84-86, 118] |

The two Gradle commands were run green this session (baseline). Do not pipe gradle through `tail` (hides exit status, Phase 3 lesson).

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| ARCH-02 | AppContainer wires repo/usecases/UndoStack; domain has no `android.*` | unit + guard | `:app:testDebugUnitTest --tests '*ArchitectureGuardTest'` | ✅ extend |
| ARCH-02 | UndoStack cap 20, drop oldest, clear on switch | unit | `--tests '*UndoStackTest'` | ❌ Wave 0 |
| VIEW-01/02/03 | Projections per list, ordering, edge cases | unit (pure) | `--tests '*ProjectionTest'` | ❌ Wave 0 |
| ACT-01 | circle toggles; parent completes pending children; undo entry pushed on done | unit (TestRepository) | `--tests '*TaskUseCasesTest'` | ❌ Wave 0 |
| ACT-02/03 | migrate/unmigrate/cancel/uncancel; D-06 no-op directions | unit + UI (SDK 36) | `--tests '*SwipeRowTest'` | ❌ Wave 0 |
| ACT-04/05 | edit sheet, delete, undo chain, discarded mid-chain | unit + UI | `--tests '*UndoChainTest'` | ❌ Wave 0 |
| CRE-01..03 | composer text rules, child creation | unit via core + UI | `--tests '*CreateEntryTest'` | ❌ Wave 0 |
| NOTE-01..03 | Notas projection, no swipe | unit + UI | `--tests '*NotesTest'` | ❌ Wave 0 |
| TAG-01..03 | filter AND/OR/NOT, group-by-tag, disappearing tags | unit (pure) | `--tests '*TagFilterTest'` | ❌ Wave 0 |
| RIT-01/02 | queue order, exit midway, "✓ hecho hoy" date stored in prefs | unit | `--tests '*RitualTest'` | ❌ Wave 0 |
| LAY-01..03 | rail/plus present, menu opens, hide-on-scroll rules | UI (SDK 36) | `--tests '*ShellLayoutTest'` | ❌ Wave 0 |
| SET-01/02 | settings defaults; picker resolver; `.md` gate; switch clears undo | unit + UI | `--tests '*FilePickerResolverTest' '*SettingsTest'` | ❌ Wave 0 |
| STATE-01 | each RepositoryState renders its §9 screen; banners | UI (SDK 36) | `--tests '*StatesTest'` | ❌ Wave 0 |
| SC-03 | external change reloads with lifecycle observe | unit w/ `FakeFileWatcher` (exists) | `--tests '*LifecycleObserveTest'` | ❌ Wave 0 |
| SC-04 | `.sync-conflict` banner from `conflictFiles` | UI | `--tests '*ConflictBannerTest'` | ❌ Wave 0 |
| D-01..D-03 | glass appearance, motion feel, haptics on device | **manual-only** on Z Fold (blur cannot be judged on JVM) | device checkpoint | n/a |
| D-13 | real picker returns resolvable path on device | **manual/instrumented** | device checkpoint | n/a |

### Sampling Rate
- **Per task commit:** the narrow `--tests` pattern for the touched area (<30 s).
- **Per wave merge:** the full suite command.
- **Phase gate:** full suite green plus two or three Z Fold runs (permission/first use, picker, glass/overscroll/haptic feel) before `/gsd-verify-work`.

### Wave 0 Gaps
- [ ] Add Robolectric/Compose test deps and `robolectric.properties` (`sdk=36`); one `ProbeTest`-style smoke test proving the setup in the real repo.
- [ ] Test fixtures: small markdown strings builders (reuse `TestRepository.kt`, `InMemoryPreferencesStore.kt`, `FakeFileWatcher.kt` already in `app/src/test`) [VERIFIED: files exist].
- [ ] Spec edits for D-06..D-12 (not test, but gate for code).
- [ ] Never use the private fixture or live file in any test.

## Security Domain

`security_enforcement` is not disabled (no config.json): included.

### Applicable ASVS Categories
| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | single-user local app |
| V3 Session Management | no | — |
| V4 Access Control | partial | all-files-access permission is the only privilege; request via system settings screen, re-check on resume |
| V5 Input Validation | yes | picker URI/path validation (authority allow-list, reject `..`, require regular `.md` file); user text goes only through core `TextNormalizer` |
| V6 Cryptography | no | none |
| V8/V12 Data and files | yes | atomic temp+rename already in `AtomicWriter`; never log file content; tests never touch live file |

### Known Threat Patterns
| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Path traversal from picker URI | Tampering | pure resolver with allow-listed authority, reject `..`, verify regular file and `.md` |
| Writing outside the chosen file | Tampering | only `FileRepository.write`; ArchitectureGuardTest forbids direct file I/O in ui/domain |
| Content leakage via logs | Info disclosure | no `Log` of entry text; numbers/tags only (Phase 3 T-03-27 precedent) |
| Corrupting file on stale target | Tampering | anchored write, `Discarded` on mismatch |
| Exported components | Elevation | keep `MainActivity` the only exported component; no new intent filters this phase |

## Sources

### Primary (HIGH confidence)
- In-repo files read this session: `04-CONTEXT.md`, `.spec/*` set listed in session, `app/.../data/*` (FileRepository, RepositoryState, PreferencesStore, AndroidFileWatcher), `core/.../action/*`, `core/.../dates/SpanishDates.kt`, `gradle/libs.versions.toml`, `app/build.gradle.kts`.
- javap of cached AARs (material3 1.4.0, foundation 1.10.4, ui 1.10.4, core 1.16.0): SwipeToDismissBox, AnchoredDraggable, `PlatformHapticFeedbackType` constants, `HapticFeedbackConstantsCompat`.
- Maven POM fetches (HTTP 200) for all new coordinates.
- /tmp/probe Robolectric + Compose + both glass backends test runs (SDK 36 pass, SDK 37 fail).

### Secondary (MEDIUM confidence)
- developer.android.com foldables "learn about foldables": app stops and restarts on fold/unfold; preserve state.
- `.spec/research/glass-motion.md` §3-§7 (approved tokens, spike measurements).

### Tertiary (LOW confidence)
- WebSearch on Android MIME mapping for `.md`: no authoritative row found, marked [ASSUMED].
- `SnackbarDuration` millisecond values: not found.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH, every coordinate resolved and tests ran.
- Architecture: MEDIUM-HIGH, built on Phase 1-3 code read this session; projection layer is new design.
- Pitfalls: MEDIUM-HIGH; Robolectric and window pitfalls reproduced, picker/reduce-motion/snackbar timing unverified.

**Research date:** 2026-12-04
**Valid until:** 2026-12-18 for versions (toolchain pinned); spec-derived content valid until `.spec/` changes.
