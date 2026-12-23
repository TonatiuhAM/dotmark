# Phase 7: Quick Entry, Notifications and DeX - Research

**Researched:** 2026-12-22
**Domain:** Android platform entry points (Quick Settings `TileService`, `ACTION_SEND` share target, `AlarmManager` + `BroadcastReceiver` + notifications) and Compose desktop-style input (mouse right-click, hover, hardware-keyboard shortcuts with focus, several windows over one process) on top of the existing dotmark app (Kotlin, Compose, manual DI, pure-JVM `core`).
**Confidence:** MEDIUM-HIGH. The in-repo seams are read and quoted (HIGH). Platform API contracts come from official Android docs (HIGH). The device-dependent behaviours (share routing into the sender's task, DeX "new window", mouse right-click vs Back, the user's keyboard layout) are `[ASSUMED]` and each has a device checkpoint below.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Spec impact (spec first, CLAUDE.md rules 2, 3 and 5).** D-01, D-04, D-05, D-06, D-07, D-09, D-11, D-12, D-13, D-15, D-16 and D-17 make concrete, or amend, points of specs 11, 13, 16 and 18. Spec 18 explicitly leaves the right-click menu and keyboard openings to spec 16. **The spec text and its ADRs are written first and approved by the user before any code**, as in 06.1. D-01 in particular changes a row of the approved shortcut table (ADR-099).

#### Keyboard vs the 5.1 navigation
- **D-01:** `m` / Ctrl+M ("Menú de pantallas" in spec 16 §3.2) now targets the 5.1 navigation, because the screens menu no longer exists (ADR-223). On the closed screen (one pane) it opens the **"Más" popover**. On the open screen (two panes) it moves keyboard focus to the sidebar's **Pantallas** list.
- **D-02:** Between the panels of the open screen, focus moves with **Tab / Shift+Tab** (the conventional order: sidebar, list, "+"). `j`/`k` act only inside the list. No new single-letter shortcut is added.
- **D-03:** A surface opened by a shortcut **morphs from the control a tap would use** (spec 18): `o`/Ctrl+N grows from "+", `/`/Ctrl+F from the Filtros circle (or the inline Filtros of the sidebar), `,`/Ctrl+, from the gear, `m` from "Más", and `i`/Enter/F2 (edit) and `O`/Ctrl+Shift+N (new child) from the focused row. This settles spec 18 §2 and the "Atajo de teclado o DeX que abre algo" row of its §6.
- **D-04:** The `?` / Ctrl+/ help dialog is a **glass sheet** that lists the approved table from spec 16 §3.2 in columns: action | vim | conventional. Rows are grouped (for example Navegar, Acciones, Abrir), use the Spanish labels of the spec, and Esc closes the sheet.

#### Right-click menu (DEX-01)
- **D-05:** The right-click `ContextMenu` is the **same anchored glass component as the long-press menu** (ADR-250, `TaskOptionsMenu`): the card lifts and the menu grows from it, with a veil, and a tap outside or back closes it. It carries spec 16's full item list. **Touch long press keeps its single item** ("Marcar como terminada", pending tasks only), as ADR-250 says.
- **D-06:** The menu grows from the **cursor position** inside the row, not from the card's edge.
- **D-07:** It shows **only the actions that apply** to the entry. Mark/unmark only applies to tasks. Migrate and cancel appear only where swipe allows them (`swipeDirectionsFor`). Add child appears only on first-level entries (ADR-037). Notes get edit, add child (first level) and delete. Malformed entries get only what the app already allows on them, and no menu if nothing applies. There are no greyed-out rows.
- **D-08:** "Borrar" from the menu, and `dd` / Supr, open the **same confirmation panel as ADR-241** (same texts, same child count). From the menu the panel grows from the "Borrar" row; from the keyboard it grows from the focused row.

#### Arriving from outside (tile, share, notifications)
- **D-09:** If the composer is already open with a draft, the **tile** just brings it forward, and **share** appends the shared text after the draft, separated by a space. Nothing typed is lost.
- **D-10:** If another panel is open (an edit panel, filter, settings, "Más") or the ritual is running, an outside entry behaves like the widget's request today (`AppViewModel.onWidgetRequest`): it closes the panels, navigates and opens the destination. Unsaved edits in an edit panel are discarded, as back does today. Leaving the ritual keeps what was decided written (RIT-02).
- **D-11:** From the tile or share, the composer ("Crear" panel, task mode, keyboard open) **grows from the screen's "+"**, as the widget's "+" does (ADR-258).
- **D-12:** Shared text or a link is prefilled **as is**: several lines are joined into one (spec 07 §3), a separate title from the source app is not included (ADR-094), and the **cursor sits at the start** so the user can type the title before the link.
- **D-13:** With no configured file or permission (QE-02), the tile and share open the **existing first-use screen** (STATE-01, spec 04 §3.1) with a short notice ("Configura un archivo para poder crear entradas."; the exact text goes in the spec for approval). The shared text is dropped (ADR-060), and nothing is written or stored.
- **D-14:** The 9:00 notification **always opens the ritual**, even after "✓ hecho hoy" (spec 13 as written). The ritual's existing empty or closing state handles that; there is no special case.

#### Several windows (DEX-03)
- **D-15:** **One shared undo history** for all windows (the process-wide `UndoStack`, as the code is today): undo reverts the newest action on the file, whichever window made it. The undo notice appears in the window that acted.
- **D-16:** **Shared:** active file, recents, settings (theme, accent and so on) and the repository. **Per window:** current screen, filters, scroll position, open sheets and drafts. One window can show Pendientes while another shows Terminadas.
- **D-17:** Second windows come from DeX or the launcher ("open in new window"); there is **no in-app "new window" control**. The tile, share, widget and notification entries go to the **most recently used dotmark window** and never create extra windows.

### Claude's Discretion
- Which row gets focus first, how a focused or selected row looks (the Lavender `focus` role of spec 16 §3.2 / spec 01), and what non-applicable keys do (for example `x` on a note does nothing).
- The hover look on rows and buttons, from the existing press/brighten tokens.
- Checking that a mouse drag reaches `SwipeRow` with the same 0.4 threshold, animation and haptic, and making it work if it doesn't.
- Notification channel(s), the small icon and colour (app icon and accent, spec 13 §4), and the tile's label and icon (the notebook icon, ADR-266).
- Multi-window plumbing: watching the file while **any** window is started (a ref-count or process-level owner instead of `FileRepository`'s single `observing` boolean), routing outside intents to the most recent window, and keeping an open sheet across a resize (spec 16 §6).
- The scheduling mechanism within NOT-02 (inexact daily alarms, no exact-alarm permission, reschedule on settings change, `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED`).

### Deferred Ideas (OUT OF SCOPE)
- Number shortcuts (1–6) to jump to each screen, and `h`/`l` to switch panels. Offered and not chosen; they would need a new ADR if they ever come back.
- Giving touch long press the full action list (would change ADR-250). Not chosen.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| QE-01 | Tile opens the composer (task); "Compartir" (text/links) opens it prefilled as is, cursor at start; confirm inserts under today; multi-line joined; write failure keeps text; outer and inner screens | `TileService` + `startActivityAndCollapse` (PendingIntent from API 34), a share trampoline activity, extended `WidgetRequest` kinds, `ComposerState` prefill, `flattenLineBreaks`, existing `createEntry` write path (Patterns 1, 2, 3) |
| QE-02 | No file or permission: composer not opened, message leads to setup, nothing written or stored | `onWidgetRequest`-style wait for the repository, `RepositoryState` check, existing `StateScreen`/`Notices` overlays, new notice text for approval (Pattern 3, Pitfall 7) |
| SC-05 | Widget, tile and "Compartir" insert under today with the correct format | All three end in the one `EntryUseCases.createEntry` + `FileRepository.write` pipeline; add an end-to-end byte-diff test for the share and tile paths (Validation Architecture) |
| NOT-01 | Three daily notifications 9:00/14:00/19:00, always sent, generic text, no file read, tap opens ritual or Pendientes | `NotificationKind`, spec 13 §3 texts, one channel, `PendingIntent.getActivity` into the outside-request path (Pattern 4) |
| NOT-02 | Inexact daily alarms, rescheduled on setting change, reboot, update; POST_NOTIFICATIONS requested; denied permission leaves app working | One-shot `setWindow`/inexact alarm re-armed daily, `BOOT_COMPLETED` + `MY_PACKAGE_REPLACED` receivers, container-level settings collector (Pattern 4, Pitfalls 4, 5) |
| DEX-01 | Resizable windows; hover; right-click `ContextMenu`; mouse drag = swipe; wheel scroll | `pointerInput` secondary-button path, `hoverable`, existing `anchoredDraggable`, `TaskOptionsMenu` generalisation (Pattern 5) |
| DEX-02 | Whole app keyboard-navigable with visible `focus`; approved shortcut table; single letters never while typing; `?` help | Pure `ShortcutResolver` + table, list-level focus target + cursor state, root `onKeyEvent` for Ctrl chords, focus ring modifier (Patterns 6, 7, Pitfalls 8-11) |
| DEX-03 | Several windows share file and repository; switching file switches all; two windows editing one entry use the verified pipeline; resize keeps sheet | Ref-counted observing, `ensureStarted` in every ViewModel, shared `UndoStack`, outside-request routing (Pattern 8, Pitfalls 1-3) |
</phase_requirements>

## Project Constraints (from CLAUDE.md)

Treat these with the authority of locked decisions. [VERIFIED: CLAUDE.md read this session]

- `.spec/` is the **only source of truth**. Read order before touching a section: `.spec/README.md`, `00-overview.md`, `01-design.md`, then the section spec and what it links.
- **No spec, no code.** A section without a spec gets one from `.spec/_template.md`, in **Borrador**, and the user approves it before code. Here specs 11, 13, 16 already exist (**Aprobado**) but D-01/D-04..D-07/D-09/D-11..D-13/D-15..D-17 amend them: the amendments and their ADRs go first and need user approval (CONTEXT, "Spec impact").
- **Contradictions and ambiguity: stop and ask.** Do not pick "the most reasonable". Open questions below are exactly that list.
- **Open questions in a spec block implementation** of what depends on them.
- **On finishing:** update spec Estado + date, tick acceptance criteria (`- [x]`), record new decisions in `.spec/decisions.md` (**the last ADR is ADR-267; new ones start at ADR-268**), move resolved questions.
- **Never invent requirements.** Anything that seems needed and is not in a spec is proposed as an open question.
- **File integrity is critical** (`.spec/03-markdown-format.md`, `.spec/04-file-sync.md`): no change may alter lines other than the action's. Nothing in Phase 7 adds a new writer: tile, share and shortcuts all end in the existing use cases.
- Build/test env: `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew ...` (from the task brief).
- Project memory (user): never ask for or mention the "permission off/on device test"; release build for the phone is a plain `assembleRelease` signed with the debug key and the app must be opened after installing (ADR-267).

## Summary

Phase 7 adds **no new library**. Everything is platform API (`TileService`, `AlarmManager`, `NotificationManager`, `BroadcastReceiver`, `ACTION_SEND`) plus Compose input APIs already in the BOM (`pointerInput` with `PointerButtons`, `hoverable`, `onKeyEvent`, focus). The work is mostly **integration into existing seams**, and the seams are good: a defensive intent to request path already exists (`widget/WidgetRequest.kt` → `MainActivity.handOver` → `AppViewModel.onWidgetRequest`), the settings already store the three notification times, `TaskOptionsMenu` is a morph-anchored glass menu, `SwipeRow` is an `anchoredDraggable`, and the repository and `UndoStack` are already process-wide while every `AppViewModel` is per activity (so D-16 is almost free).

The risk is concentrated in six places. (1) **Spec-first gate**: twelve decisions amend approved specs, so the first plan is spec text and ADR-268+ for the user to approve, including a changed shortcut row (D-01). (2) **Window routing (D-17)**: `MainActivity` is `standard` launchMode, and a share intent started from the sharesheet normally lands in the *sender's* task as a *new* `MainActivity` instance with a fresh `AppViewModel`; that breaks "never create extra windows" and D-09 (append to the open draft). A tiny trampoline activity that forwards to the existing NEW_TASK/CLEAR_TOP/SINGLE_TOP request path fixes it. (3) **Multi-window plumbing**: `FileRepository.observing` is a single boolean, and each `AppViewModel` calls `repository.start()` on its own; both need to become multi-window-safe. (4) **Keyboard**: no focus, hover or shortcut infrastructure exists, nothing shows focus (custom controls use `indication = null`), the `focus` colour role is not in the theme, and there is no "selected row" concept. This is the largest piece. (5) **Right-click** needs its own pointer path (a secondary-button press must be consumed so it neither taps, drags nor becomes Back) and an origin at the cursor. (6) **Notifications** need a re-armed one-shot inexact alarm (not a drifting repeating alarm), three small receivers, a pure next-trigger function, and one decision from the user about when `POST_NOTIFICATIONS` is requested on a fresh install.

**Primary recommendation:** Plan in this order: Wave 0 spec/ADR amendments (user approval) and shared test seams, then four independent tracks that touch different files (outside requests and quick entry; notifications; multi-window plumbing; DeX mouse and keyboard), then one integration plan with the spec closing work and a device checkpoint. Reuse `WidgetRequest` (extend its kinds) instead of a second intent path, reuse `MorphSurface`/`TaskOptionsMenu`/`DeleteConfirm` instead of new surfaces, and put the whole shortcut table in **one pure data table** that the resolver and the help sheet both read.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Tile entry | Android system (QS panel) → `TileService` | `MainActivity` request path | The tile only builds a `PendingIntent` and collapses the panel; behaviour lives in `AppViewModel` |
| Share target | Trampoline activity (manifest + intent filter) | `AppViewModel` request handler | Needs a task/instance decision the app cannot make from `MainActivity` (Pitfall 1) |
| Prefill and "append to draft" | `AppViewModel` + `SheetDrafts` (state) | `EntryComposer` (draft shape, cursor) | The draft lives in the ViewModel-owned `SheetDrafts`, so the ViewModel can seed or append to it |
| No-file handling (QE-02) | `AppViewModel` (reads `RepositoryState`) | `StateScreen` notices | Same wait-for-repository logic as the widget request |
| Notification scheduling | `notify/` scheduler over `AlarmManager` | `AppContainer` settings collector | Alarms outlive the process; the collector keeps them equal to the stored settings |
| Notification delivery | `BroadcastReceiver` (alarm) → `NotificationManager` | `PreferencesStore` (accent, enabled) | No file read, generic text |
| Notification tap | `PendingIntent.getActivity` → request path | `AppViewModel.navigate`/`openRitual` | Direct activity start (no trampoline) |
| Right-click menu | Compose UI (`pointerInput`, morph surface) | `AppViewModel` (menu state, actions) | Menu state per window; actions reuse existing view-model methods |
| Mouse drag = swipe | Compose UI (`SwipeRow`, existing) | — | Pointer-type agnostic; only needs tests and a right-button guard |
| Hover and focus look | Compose UI (shared modifier + `DotmarkColors.focus`) | `Press.kt` feedback | One modifier, applied where controls are built |
| Shortcut resolution | Pure Kotlin (`ShortcutResolver`, table) | Compose root and list `onKeyEvent` | Testable on the JVM; Compose only forwards key data |
| Keyboard cursor (selected row) | `AppViewModel` (per window, survives recreation) | list container (focus target) | The activity is recreated on every DeX resize (no `configChanges`), so Compose-only state would be lost |
| Several windows | `AppContainer` (process) shared; `AppViewModel` per activity | `FileRepository` ref-counted observing | D-16 split already matches the DI shape |
| Undo shared across windows | `AppContainer.undoStack` (existing) | per-window `Notice` | D-15 is today's behaviour |

## Standard Stack

### Core (all already in the project; no install)
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Android platform APIs: `TileService`, `AlarmManager`, `NotificationManager`, `BroadcastReceiver`, `PendingIntent` | compileSdk 37, minSdk 31 | Tile, alarms, notifications, boot/update receivers | The only supported way; minSdk 31 means channels, `FLAG_IMMUTABLE`, `<property>` manifest elements and notification runtime permission rules all apply uniformly [VERIFIED: app/build.gradle.kts `minSdk = 31`, `targetSdk = 37`] |
| `androidx.core:core-ktx` | 1.10.1 [VERIFIED: gradle/libs.versions.toml `coreKtx = "1.10.1"`] | `NotificationCompat`, `NotificationManagerCompat.areNotificationsEnabled()` (already used in `ui/permissions/SystemSettings.kt`) | Already a dependency and already the permission check of the settings screen |
| Compose BOM | 2026.02.01 [VERIFIED: libs.versions.toml `composeBom`] | `pointerInput`, `PointerButtons.isSecondaryPressed`, `hoverable`, `onKeyEvent`/`onPreviewKeyEvent`, focus APIs, `KeyEvent.utf16CodePoint` | The project's UI stack; the key and pointer APIs are documented [CITED: developer.android.com/reference/kotlin/androidx/compose/ui/input/key/package-summary] |
| `androidx.window:window` | 1.5.0 [VERIFIED: libs.versions.toml `androidxWindow`] | `PaneLayout` (`WindowMetricsCalculator`); `WindowInfoTracker` engagement modes are available if a "precise pointer" signal is wanted | Already used for the layout |
| Robolectric | 4.18.1 [VERIFIED: libs.versions.toml `robolectric`] + `compose-ui-test-junit4` | JVM tests of alarms, notifications, receivers, mouse and key injection | The project's whole UI test strategy; Compose test has `performMouseInput` (`MouseInjectionScope`, `press(MouseButton)`, `moveTo`, `scroll`, `click`) and `performKeyInput` [CITED: developer.android.com/reference/kotlin/androidx/compose/ui/test/MouseInjectionScope] |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `androidx.work:work-runtime-ktx` | 2.11.2 [VERIFIED: libs.versions.toml `work`] | Present only for Glance | **Do not use for the daily reminders.** Docs offer it for "scheduled background work", but its flex interval minimum is 15 minutes and it cannot be re-armed on a settings change as precisely as a one-shot alarm [CITED: developer.android.com/develop/background-work/services/alarms] |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| One-shot alarm re-armed each day (`setWindow`) | `setInexactRepeating(RTC_WAKEUP, …, INTERVAL_DAY)` | A repeating alarm uses a fixed 24 h interval, so it drifts at a DST change and the docs say later alarms "usually go off after the specified time window elapses" with variable spacing; a re-armed one-shot recomputes the wall-clock target each day [CITED: developer.android.com/develop/background-work/services/alarms] |
| `setWindow` (10 min window) | `setAndAllowWhileIdle` | `setWindow` is delivered within its window except under battery restrictions; `set`/`setAndAllowWhileIdle` on Android 12+ may be up to **one hour** late, but `setAndAllowWhileIdle` still fires in Doze. Spec 13 §6 accepts "unos minutos" of delay under Doze. See Open Question 4 |
| Trampoline activity for share | `launchMode="singleTask"` on `MainActivity` | `singleTask` would change how every other launch (and DeX second windows) behaves; the trampoline changes nothing else |
| A second intent contract for notifications/tile/share | Extend `WidgetRequest` | One defensive parser, one test file, one hand-over (`handOver`), already tested for hostile intents (T-06-11..13) |

**Installation:** none. `gradle/libs.versions.toml` and `app/build.gradle.kts` are unchanged by this phase.

**Version verification:** no package is added, so no registry lookup applies. Existing versions were read from `gradle/libs.versions.toml` this session.

## Package Legitimacy Audit

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| (none) | — | — | — | — | — | Phase 7 installs no external package |

**Packages removed due to [SLOP] verdict:** none
**Packages flagged as suspicious [SUS]:** none

*Every API above is part of the Android SDK or of libraries already in `gradle/libs.versions.toml`. If a plan wants to add one (for example a test helper), run the Package Legitimacy Gate first and add a `checkpoint:human-verify`.*

## Architecture Patterns

### System Architecture Diagram

```
OUTSIDE ENTRIES (all end in the same request path)
  Quick Settings tap ──► QuickEntryTileService.onClick ─┐ PendingIntent (API 34+) / Intent (31-33)
  Sharesheet "dotmark" ─► ShareReceiverActivity ────────┤ (translucent trampoline, finishes at once)
  Notification tap ─────► PendingIntent.getActivity ────┤ (kind = RITUAL | PENDING)
  Widget (existing) ────► Glance trampoline ────────────┘
                                   │ explicit intent, NEW_TASK | CLEAR_TOP | SINGLE_TOP,
                                   │ action + kind extras (+ shared text extra for SHARE only)
                                   ▼
                    Android picks the existing dotmark task (most recent one in DeX)
                                   ▼
        MainActivity.onNewIntent / onCreate(savedInstanceState == null)
              handOver(intent) ── toRequest() is total (unknown/malformed ⇒ null, never throws)
                                   ▼
        AppViewModel.onOutsideRequest(request)   (per window; was onWidgetRequest)
              wait for repository != Loading
              ├─ not Loaded ──► Tile/Share: showMessage("Configura un archivo para poder crear entradas.") [QE-02]
              │                  (state screen already shows first-use / no-permission / not-found)  nothing written
              └─ Loaded ─┬─ Create(tile)/Share: composer(NEW) open?  yes: tile = no-op, share = append " "+text to draft (D-09)
                         │                                          no : closePanels, navigate(Home), openComposer(prefill) (D-10)
                         ├─ Ritual : closePanels, navigate(Home), navigate(Ritual)  (back returns to Home)
                         ├─ Pending: closePanels, navigate(Home)                    (existing)
                         └─ Task   : existing showTask(...)
                                   ▼
             composer ─► onCompose ─► EntryUseCases.createEntry ─► FileRepository.write  (existing verified pipeline)

NOTIFICATIONS
  Settings change ──► SettingsViewModel stores prefs ──► AppContainer settings collector
  Process start / BOOT_COMPLETED / MY_PACKAGE_REPLACED ─► NotificationScheduler.sync(settings.notifications)
        sync = for each kind: enabled ? setWindow(RTC_WAKEUP, nextTrigger(now, time), 10 min, PI(kind)) : cancel(PI(kind))
  Alarm fires ─► NotificationAlarmReceiver(kind) ─► (goAsync) read accent+enabled ─► post notification ─► re-arm next day
  Notification tap ─► PendingIntent.getActivity ─► request path above

KEYBOARD / MOUSE (inside one window)
  KeyEvent ──► root Box.onKeyEvent (bubbling; Ctrl chords, Esc, F2, ?) ──► ShortcutResolver (pure) ──► AppViewModel / focus calls
            └► list container (focus target).onKeyEvent: single-letter vim keys, arrows, Space, Enter, gg/dd chords
               (text fields are never inside the list container's subtree, so a typed "j" is never intercepted)
  Mouse ──► row pointerInput(Initial): secondary press ⇒ consume + openRowMenu(cursor offset) ─► TaskOptionsMenu(actions by kind)
        └► row SwipeRow anchoredDraggable (pointer-type agnostic) = drag swipe;  hoverable() = hover look
```

### Recommended Project Structure
```
app/src/main/java/dev/tonatiuham/dotmark/
├── widget/WidgetRequest.kt          # extend: kinds CREATE(tile) SHARE(text) RITUAL; keep one parser
├── entry/                           # NEW: quick entry (outside Android entry points)
│   ├── QuickEntryTileService.kt     # TileService; builds the PendingIntent from WidgetRequest
│   └── ShareReceiverActivity.kt     # trampoline: ACTION_SEND text/plain -> request intent -> finish()
├── notify/                          # NEW: NOT-01/02 (Android only; pure parts live in domain/)
│   ├── NotificationScheduler.kt     # interface + AlarmManager implementation (sync(settings))
│   ├── NotificationAlarmReceiver.kt # posts, re-arms
│   ├── NotificationRestoreReceiver.kt # BOOT_COMPLETED + MY_PACKAGE_REPLACED -> sync
│   └── Notifier.kt                  # channel, builder, texts of spec 13 §3, content PendingIntents
├── domain/settings/NextTrigger.kt   # NEW pure: next wall-clock trigger (DST safe), unit-testable
├── ui/keys/                         # NEW: ShortcutTable.kt, ShortcutResolver.kt, chord state, KeyboardCursor
├── ui/lists/RowContextMenu.kt       # generalises TaskOptionsMenu (actions by kind, cursor anchor)
├── ui/help/ShortcutHelp.kt          # MorphSurface panel reading ShortcutTable
├── ui/components/FocusRing.kt       # NEW modifier: hover + keyboard focus look
├── data/FileRepository.kt           # observing -> reference count
└── di/AppContainer.kt               # scheduler (default None), settings collector, observe owner
```

### Pattern 1: One outside-request contract (extend `WidgetRequest`)
**What:** Keep `WidgetRequest` (parser total, explicit component, fixed action, extras only, no data URI, stripped after hand-over). Add `Create` for the tile (already exists and already means "Crear panel, Tarea, keyboard"), a `Share(text)` and a `Ritual` kind. The **notification** uses `Ritual` and the existing `Pending`. Verbatim values to keep:
```kotlin
const val WIDGET_REQUEST_ACTION = "dev.tonatiuham.dotmark.action.WIDGET_REQUEST"
private const val KIND_CREATE = "CREATE"
```
[VERIFIED: app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRequest.kt:23,29]
**When to use:** every entry from outside the window.
**Notes for the plan:**
- `WidgetRequestTest.onlyTheKeyTravelsAndItTravelsInTheExtras` asserts the extras of a `Task` are exactly `{EXTRA_REQUEST_KIND, EXTRA_ROW_KEY}`, and `theIntentNamesMainActivityWithTheFixedActionTheFlagsAndNoData` asserts flags and no data for every kind. A `Share` adds one extra (the text); give it its own test and keep the existing ones passing. [VERIFIED: app/src/test/.../widget/WidgetRequestTest.kt]
- The shared text is `EXTRA_TEXT` read as a `CharSequence`; cap its length (a few thousand characters is plenty for one journal line), catch `RuntimeException` like `toWidgetRequest` does, and never log it (ArchitectureGuardTest `noLoggingInUiOrDomain` scans `widget/` too; scan the new packages the same way).
- Rename is optional. If `WidgetRequest` is renamed (for example `OutsideRequest`), keep a `typealias`; the 20+ test references make a rename pure churn.

### Pattern 2: Share target through a trampoline (D-17)
**What:** `ShareReceiverActivity` (exported, `ACTION_SEND`, `DEFAULT`, `mimeType="text/plain"`, translucent theme, `excludeFromRecents`, `taskAffinity=""`, no UI) parses the share, starts `MainActivity` with the request intent (NEW_TASK | CLEAR_TOP | SINGLE_TOP, same as the widget) and finishes. Images are not offered because the filter is `text/plain` only (spec 11 §6).
**Why:** a standard-launchMode target started from the sharesheet normally lands in the **sender's task** as a **new** activity instance [ASSUMED: well-known share-target behaviour, confirm on the Fold]. A new `MainActivity` is a new `AppViewModel`: a second window with empty state that cannot append to the draft of the window the user is in (D-09) and violates "never create extra windows" (D-17).
**Example (shape, not final code):**
```kotlin
class ShareReceiverActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = intent.toShareRequest()          // total: null for anything unexpected
        if (request != null) startActivity(request.toIntent(this))   // NEW_TASK | CLEAR_TOP | SINGLE_TOP
        finish()
    }
}
```
**Task selection on the other side** (`NEW_TASK` without `MULTIPLE_TASK`): Android reuses an existing task of the same affinity; with several dotmark tasks (DeX windows) it should pick the most recent one, which is what D-17 asks [ASSUMED; device checkpoint DX-4].

### Pattern 3: ViewModel handler with D-09/D-10/D-13 branches
**What:** Generalise `AppViewModel.onWidgetRequest` (currently `AppViewModel.kt:1161`). Keep its structure: cancel the previous waiting job, `repository.state.first { it != Loading }`, act only when `Loaded`.
- **Not loaded** (tile and share only): `showMessage(...)` with the approved text (D-13); the screen behind is the existing state screen (`StateScreen` draws `Notices`). Drop the shared text; do not store it (ADR-060). Widget `Create` keeps its current silent behaviour unless the user wants the notice there too (Open Question 6).
- **Loaded, composer(NEW) already open** (D-09): tile does nothing visible (it is already forward); share appends `" " + flattened text` to that composer's draft (no leading space if the draft is blank).
- **Loaded otherwise** (D-10, D-11): `closePanels()`, `navigate(Screen.Home)`, `openComposer(prefill)`; the morph origin is the "+" (`MorphKey.Plus`), which is what `openComposer()` already produces.
- **Ritual:** `closePanels()`, `navigate(Screen.Home)` **then** `navigate(Screen.Ritual)`, so `previousScreen` is Pendientes and back leaves there (D-10, `navigate` only records `previousScreen` when opening the ritual or settings) [VERIFIED: AppViewModel.kt `navigate`].
**Prefill plumbing:** `ComposerState` today has `id, mode, parent, kind, path` and no text [VERIFIED: AppViewModel.kt:1573-1579]. The draft is `ComposerDraft` (private, in `EntryComposer.kt`) created lazily by `SheetDrafts.of(id) { ComposerDraft(startsAsNote) }`, with `text` a `MutableState<String>` [VERIFIED: EntryComposer.kt:347-364, SheetDrafts.kt]. Recommended: `ComposerState.prefill: String = ""` consumed when the draft is created, and a `SheetDrafts` method used by the ViewModel for "append". **Cursor at start (D-12) needs the text state to carry a selection**: change the draft text to `TextFieldValue` (or the `TextFieldState` API) so `selection = TextRange(0)` can be set; `onValueChange` must keep calling `flattenLineBreaks`. Existing `ComposerTest`/`CreatePanelTest` read the text; update them.
**Kind:** the composer starts on Tarea (ADR-094); never change the kind on share.

### Pattern 4: Notifications = pure trigger + thin Android shell
**What:**
1. `domain/settings/NextTrigger.kt` (pure, in `domain/` so it stays Android-free, which `ArchitectureGuardTest.domainIsPure` enforces): `nextTrigger(now: ZonedDateTime, time: LocalTime): ZonedDateTime`. Resolve through `LocalDateTime` + zone so a time inside a DST gap moves forward and an overlap picks one instant; if today's time is not strictly after `now`, use tomorrow.
2. `NotificationScheduler.sync(notifications: List<NotificationSetting>)`: for each `NotificationKind`, enabled: `alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerMillis, 10 * 60_000L, pendingIntent(kind))`; disabled: `cancel(pendingIntent(kind))`. `PendingIntent.getBroadcast(context, kind.ordinal, explicit intent, FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT)` so re-arming replaces. Idempotent by construction.
3. `AppContainer.create` collects `preferences.settings().map { it.notifications }.distinctUntilChanged()` and calls `scheduler.sync(...)`, exactly like `WidgetRefresher.start(scope)` is started there today. This covers **settings changes and every process start**, and leaves `SettingsViewModel.setNotificationEnabled/Time` as they are (their comments say "rescheduling … is NOT-02 (phase 7)"; they only store). The constructor gets a default no-op scheduler like `widgetUpdater` has, so existing tests that build `AppContainer(repository, preferences, permission, clock)` keep compiling. [VERIFIED: AppContainer.kt constructor, `widgetUpdater: WidgetUpdater = WidgetUpdater {}`]
4. `NotificationAlarmReceiver` (not exported): on receive, `goAsync()`, read the stored settings through the **container's** `PreferencesStore` (never a second DataStore on the same file: DataStore forbids two active instances per file in one process), post the notification if still enabled and `NotificationManagerCompat.areNotificationsEnabled()`, then **re-arm that kind for the next day**. Texts are spec 13 §3 verbatim (title and body per kind; Spanish). One channel is enough (importance default), created before the first post; small icon a monochrome vector (the app has `ic_launcher_monochrome` as the adaptive monochrome layer; a dedicated 24 dp status-bar vector is cleaner); colour from the stored `Accent.rgb`.
5. `NotificationRestoreReceiver`: `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` → `scheduler.sync(current settings)`. Manifest: `<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>`; the docs note boot delivery only works once the user has launched the app at least once [CITED: developer.android.com/develop/background-work/services/alarms]. `BOOT_COMPLETED` is delivered after unlock, so DataStore (credential-protected storage) is readable; do not use `LOCKED_BOOT_COMPLETED`.
6. Tap: `PendingIntent.getActivity` with the request intent for `Ritual` (9:00) or `Pending` (14:00, 19:00), `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`, distinct request codes. A direct activity start is not a "notification trampoline", so Android 12+ restrictions do not apply.
**Existing values to reuse verbatim:**
```kotlin
RITUAL(LocalTime.of(9, 0)),
AFTERNOON(LocalTime.of(14, 0)),
NIGHT(LocalTime.of(19, 0)),
```
[VERIFIED: domain/settings/AppSettings.kt:12,15,18]
```kotlin
NotificationKind.RITUAL to booleanPreferencesKey("notif_ritual_enabled"),
NotificationKind.AFTERNOON to booleanPreferencesKey("notif_afternoon_enabled"),
NotificationKind.NIGHT to booleanPreferencesKey("notif_night_enabled"),
```
[VERIFIED: data/PreferencesStore.kt:188-190; times are `notif_*_time` at :193-195]
**Guard to add:** an `ArchitectureGuardTest` scan that forbids `setExact`, `setExactAndAllowWhileIdle`, `setAlarmClock`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM` anywhere in `app/src/main` (NOT-02: "no exact-alarm permission").

### Pattern 5: Right-click menu and mouse (DEX-01)
**What:** In `EntryItem` (`ui/lists/EntryList.kt`, today `Box(...longPressOptions(canHold, hold)...)`) add a pointer path next to `longPressOptions`: `pointerInput` at `PointerEventPass.Initial`, `awaitFirstDown(requireUnconsumed = false, pass = Initial)`, and if `currentEvent.buttons.isSecondaryPressed` consume the change (so neither `clickable`, `anchoredDraggable` nor the long-press timer act on it), record the press position, and open the menu. `PointerButtons.isSecondaryPressed` is the Android API for the right button [CITED: composables.com/jetpack-compose/androidx.compose.ui/ui/properties/isSecondaryPressed]. `longPressOptions` must also ignore a press whose `buttons.isSecondaryPressed` is true, or a held right button would fire the touch menu too.
**Menu state:** generalise `TaskOptions(id, list, row)` (`AppViewModel.kt:1564`) to carry the cursor `Offset` (for D-06) and let `TaskOptionsMenu` take a list of actions instead of the one hard-coded `OPTION_MARK_DONE`. Which actions, by `RowKind` (D-07), come from one pure function (test it on the JVM):
| Row kind | Actions shown |
|---|---|
| Pending task | Marcar como hecha, Migrar, Cancelar, Editar, Añadir hija (first level only), Borrar |
| Done task | Desmarcar, Editar, Añadir hija (first level only), Borrar |
| Migrated task (`[>]`) | Marcar como hecha (circle path), Desmigrar (`swipeDirectionsFor` right), Editar, Añadir hija, Borrar |
| Cancelled task | Marcar como hecha, Descancelar (left), Editar, Añadir hija, Borrar |
| Note | Editar, Añadir hija (first level only), Borrar |
| Malformed | only what the app allows today (the "Corregir" path opens the edit panel); no menu if nothing applies |
(The migrated/cancelled rows follow `swipeDirectionsFor`, quoted below; the exact label wording belongs in the spec amendment for approval.)
```kotlin
TaskState.MIGRATED -> SwipeDirections(right = SwipeAction.UNMIGRATE, left = null)
TaskState.CANCELLED -> SwipeDirections(right = null, left = SwipeAction.UNCANCEL)
```
[VERIFIED: ui/components/SwipeRow.kt `swipeDirectionsFor`]
**Anchor at the cursor (D-06):** today `TaskOptionsMenu` places itself from `host.spotOf(MorphKey.Options(row.key))`, whose origin is a `Box(Modifier.matchParentSize().morphSource(MorphKey.Options(row.key), ...))` covering the whole card (`EntryItem`, last line). For the cursor, give the right-click menu an origin that is a small box positioned at the cursor offset (so `spotOf` returns that rect), while the card lift (`morphLift(MorphKey.Options(row.key))`) stays on the card. A separate key (for example `MorphKey.Context(itemKey)`) avoids disturbing the long-press tests (`LongPressOptionsTest`, `TaskOptionsMenuTest`).
**Actions reuse existing view-model methods:** mark = `onCircleTap(list,row)`; migrate/cancel/un-* = `onSwipe(list,row,action)` (same write, same notice, same haptic rules as the swipe); edit = `host.openFromCard(row.key)` + `openEdit(list,row)` (what `EntryItem.open` does); add child and delete need the new standalone entry points of Pitfall 6.
**Mouse drag = swipe:** `SwipeRow` uses `Modifier.anchoredDraggable(state, Orientation.Horizontal, flingBehavior = fling)` with the position-only `swipeSettleTarget` at `SWIPE_THRESHOLD_FRACTION = 0.4f` [VERIFIED: SwipeRow.kt:111 and `ThresholdFlingBehavior`]. Nothing in it reads the pointer type, so a mouse drag should already work. The plan must **prove it with a test** (`performMouseInput { press(); moveBy(...); release() }` over and under 40 %) and add the right-button guard above. `scrollable` ignores mouse dragging on purpose, so a mouse drag cannot also scroll the list [ASSUMED: Compose behaviour; covered by the same test].
**Hover:** add `Modifier.hoverable(interactionSource)` and read `collectIsHoveredAsState()`. The controls already create a `MutableInteractionSource` and call `rememberPressFeedback(source, scale)` (`ui/motion/Press.kt`), so hover belongs in that one function (a hovered state adds a fraction of `PRESS_BRIGHTEN = 0.10f`, no scale). Rows (`EntryRowContainer`) get the same through a shared modifier. Careful: `Press.kt` has exactly two `animateFloatAsState` in the `ArchitectureGuardTest.motions` table (`"motion/Press.kt" to Motion("a press", "animateFloatAsState" to 2)`); adding an animation call changes the expected count, so either reuse the existing two or update that table in the same plan.
**Wheel scroll hides/shows the rail:** `HideOnScrollState` is a `NestedScrollConnection.onPreScroll` that ignores the source [VERIFIED: ui/layout/HideOnScroll.kt], so wheel scrolling should already feed it. Test with `performMouseInput { scroll(...) }`.

### Pattern 6: Shortcuts as one pure table, resolved off the JVM (DEX-02)
**What:** `ui/keys/ShortcutTable.kt` holds every row of spec 16 §3.2 once (action id, group, Spanish label, vim keys, conventional keys). `ShortcutResolver.resolve(chord: Chord, state: KeyState): Action?` is pure (`Chord` = key code or code point + ctrl/shift/alt/meta); Compose forwards `KeyEvent` data to it. The **help sheet and the resolver read the same table**, and one test asserts that every row of the help resolves to its action for both columns (so the help can never drift from behaviour).
**Matching rule (layout safety):** symbols (`/ ? > - , O G`) must match on `KeyEvent.utf16CodePoint` (the character the key produced with Shift applied) [CITED: developer.android.com/reference/kotlin/androidx/compose/ui/input/key/package-summary: "The unicode character takes into account any meta keys that are pressed"], never on `Key.Slash` etc.: `Key` is the Android keycode of the produced character's key, and the user types in Spanish (`?` and `/` are Shift-layers of other keys on a Spanish layout) [ASSUMED about the user's layout; device checkpoint DX-7]. Navigation keys (Enter, Esc, F2, Home, End, arrows, Delete, Space, Tab) match on `event.key`. With Ctrl held the produced code point may be 0 or a control character on some layouts, so Ctrl chords fall back to `event.key`; keep the matcher a separate small function so layout fixes touch one place.
**Chords:** `gg` and `dd` need a pending-key state with a timeout; the spec gives none. Propose the vim default of 1000 ms and mark it a proposal in the spec amendment (Assumptions Log A8).
**Where handlers live (the "never while typing" rule, spec 16 §3.2 and §6):** key events go to the focused node and bubble to ancestors [CITED: developer.android.com/develop/ui/compose/touch-input/keyboard-input/commands]. So:
- **Single-letter keys, arrows, Space, Enter** are handled by `onKeyEvent` on the **list container only** (a `focusable()` ancestor of the `LazyColumn`). Sheets and their text fields are siblings in `MorphHost`, not descendants, so their events never reach it. No "is a text field focused?" query is needed, which is the robust way.
- **Ctrl chords, F2, Esc, `?`/Ctrl+/** go on a root `onKeyEvent` (bubbling, not `onPreviewKeyEvent`) so a focused text field keeps its own Ctrl+Z/Ctrl+C/Ctrl+A first. Note the spec lists Ctrl+Z as app undo; while a text field is focused the field's own undo wins, which is the sane reading of "never while typing" extended to editing chords. Flag in the amendment.
- Existing local handlers stay: Enter in the composer (`EntryComposer.kt:213`, `onPreviewKeyEvent`), `TagField.kt:173`.
- **Esc is not handled anywhere today** [VERIFIED: grep for `Escape` finds only `MorphTaps.kt:103`, which lets it pass while a surface closes]. Add a root handler that closes the topmost surface (a subset of `AppViewModel.onBack()`: surfaces and menus, not "leave the screen"), and give the composer Esc = cancel (spec 16 §3.2 last bullet).
- After a surface closes, focus must return to the list container (`FocusRequester`), or the next key goes nowhere (Compose has no focus when the focused node leaves composition) [ASSUMED; verify with `performKeyInput` tests].

### Pattern 7: Keyboard cursor and focus (DEX-02)
**What:** There is no "selected row" today. Add `keyboardCursor: String?` (a list item key) held in `AppViewModel` (per window, **survives the recreation that every DeX resize causes**, because `MainActivity` declares no `configChanges`; spec 17 §3.5 states the activity is recreated on size change). The list container is the Compose focus target; the cursor row draws the focus ring only while the container is focused and the input mode is keyboard (`LocalInputModeManager.current.inputMode == InputMode.Keyboard`), so touch use never shows it.
- `j`/`k`/↓/↑ move the cursor along a **pure ordered list of item keys** built from the same content the list shows: flat rows, home blocks (pending, notas de hoy, recent done), day sections, grouped sections. In grouped mode the same entry appears in several sections, and their list keys are section-prefixed (`SECTION/key`, see `groupedRows`), so the cursor must hold the **item key**, not the entry key. This ordering function is pure and unit-testable; scrolling to the cursor reuses the `ListScrollRequest` mechanism built for the widget target (`rememberWidgetScrollRequest`), and `gg`/`G`/Home/End jump to the ends.
- Row actions: `x`/Space → `onCircleTap`; `>`/Ctrl+→ and `-`/Ctrl+← → `onSwipe` with the action `swipeDirectionsFor(row.kind)` gives for that side, **and nothing when that side has none** (so `x` on a note and `>` on a done task are no-ops, as the Discretion item suggests); `i`/Enter/F2 → edit; `O`/Ctrl+Shift+N → new child (first-level rows only, ADR-037); `dd`/Supr → delete confirmation; `u`/Ctrl+Z → `onUndo`-equivalent through `taskUseCases.undo()` (shared stack, D-15).
- The row callbacks are passed through five row builders (`entryRows`, `groupedRows`, `dayRows`, `homeBlockRows`, `recentDoneBlock`) with identical lambdas, as seen in `AppRoot.EntriesScreen`. Adding right-click and cursor parameters to all five is the expensive route. Provide them through one `CompositionLocal` (`LocalRowInput`) read by `EntryItem`, so the five signatures do not change.
**Focus ring on every control (SC-4 "visible focus"):** the spec's `focus` role is **not in the theme yet** (`ui/theme/Color.kt` has no `focus`; spec 01 §4.2 lists `focus` = Lavender). Add the role to `DotmarkColors` (and `ThemeTokensTest`). Custom controls use `clickable(interactionSource, indication = null, ...)` (for example `NavPane.kt SidebarGear`, `GlassControls.kt`, `AddButton.kt`, `GlassCircleButton.kt`), so nothing shows focus today although `clickable` already makes them focusable and Enter/Space-clickable [CITED: developer.android.com/develop/ui/compose/touch-input/keyboard-input/commands: "The clickable modifier intercepts key events and calls onClick() when the Spacebar or Enter key is pressed"]. One shared `Modifier.keyboardFocus(shape)` (reads the control's `InteractionSource`/`onFocusChanged`, draws a border in `focus`, only in keyboard input mode) applied to the ~35 custom clickables (`grep "\.clickable("` lists them) is the job; budget it as its own plan.
**Contrast flag:** Lavender `#B4BEFE` [VERIFIED: domain/settings/Accent.kt `LAVENDER(0xB4BEFE)`] on the light theme base `#eff1f5` [VERIFIED: .spec/01-design.md §4.3] is about **1.6:1** (relative luminances 0.537 and 0.879, computed here), below the 3:1 usually wanted for a focus indicator; on dark Mocha it is fine. See Open Question 7.
**Tab order (D-02):** sidebar → list → "+". Compose's default traversal is layout order (top-to-bottom, start-to-end), which gives that order on the two-pane layout when the list container is a single stop. `m`/Ctrl+M on two panes moves focus to the Pantallas rows (`FocusRequester` on the active row); on one pane it opens the "Más" popover (`openMenu()`), from the "Más" segment (D-03).

### Pattern 8: Several windows (DEX-03)
What is already right [VERIFIED by reading `AppContainer`, `DotmarkApp`, `MainActivity`]: one container per process (`DotmarkApp.container by lazy`), `val undoStack = UndoStack()` in the container, `AppViewModel` created per activity via `viewModels { AppViewModel.factory(container) }`. So D-15 and D-16 hold with no change. What must change:
1. **Observing:** `FileRepository` has `private var observing = false`, set by `startObserving()` and cleared by `stopObserving()` [VERIFIED: FileRepository.kt:82,130-146]. `observeWhileStarted` pairs one start with one stop per `STARTED` cycle of **each** activity [VERIFIED: ui/RepositoryLifecycle.kt]. With two windows, the first to stop turns watching off for the other. **Fix inside the repository (smallest change):** a counter guarded by the existing mutex: `startObserving` increments and only the 0→1 transition builds the channel/consumer/watcher (later calls just re-read, preserving the "each START re-reads" rule of spec 04 §3.7); `stopObserving` decrements and only 1→0 tears down. Existing single-caller tests stay valid; add a two-caller test with `FakeFileWatcher`.
2. **Start:** `AppViewModel.repositoryStart` runs `container.repository.start()` per ViewModel [VERIFIED: AppViewModel.kt:94]. A second window re-runs `start()` (re-reads the active file path from prefs, clears the fingerprint, re-reads). Use `container.ensureStarted()` (idempotent, only when `Loading`; it already exists for the widget) so a new window never restarts a loaded repository.
3. **File switch in one window:** the state is process-wide, so every window sees it. Each ViewModel's `init` collector already closes its sheets planned on the previous file (`closeSheets()` on a path change) [VERIFIED: AppViewModel.kt `init`]. Check the windows that are not the one that switched: a `Screen.Day` or the ritual of the other window (`onPanelRecent` navigates Home only in the window that switched). The plan should add a test that window B on a day view/ritual ends in a coherent state after window A switches files.
4. **Routing (D-17):** see Patterns 1-2. Nothing creates a window except the system.
5. **Second windows from the system:** Android 15+ documents `<property android:name="android.window.PROPERTY_SUPPORTS_MULTI_INSTANCE_SYSTEM_UI" android:value="true"/>` inside `<application>` so System UI offers "New Window" [CITED: developer.android.com/develop/adaptive-apps/guides/support-desktop-windowing]. The `<property>` element exists from API 31 (minSdk), unknown names are ignored on older versions, and Samsung's own docs only describe the app-initiated route (`FLAG_ACTIVITY_NEW_TASK | MULTIPLE_TASK | LAUNCH_ADJACENT`) [CITED: developer.samsung.com/sdp/blog/en/2017/05/11/samsung-dex-multi-instance-application-on-samsung-dex]. Whether One UI on the user's Fold offers a second window for dotmark with or without that property is **not documented**; make it a device checkpoint (DX-5). Do not add an in-app control (D-17).
6. **Resize with a sheet open:** sheets live in `AppViewModel` StateFlows (`_composer`, `_editTarget`, …) and drafts in `SheetDrafts` (ViewModel), so a recreation keeps them; the existing fold continuity tests (`ContinuityTest`) already cover this path. Add a DeX-size recreation test (several `Configuration` widths) instead of a new mechanism. Do **not** add `android:configChanges` to avoid recreations: it would change the fold behaviour that ADR-232 fixed.

### Anti-Patterns to Avoid
- **A second intent contract or a second hand-over** for tile/share/notification. They are three more kinds of the one defensive parser.
- **`AlarmManager.setInexactRepeating(INTERVAL_DAY)` for the schedule:** drifts and bunches; use the re-armed one-shot.
- **A second `DataStore`** (in the receiver) over `datastore/dotmark.preferences_pb`: use the container's store.
- **Global key handler that checks "is a text field focused?":** fragile. Scope single-letter handling to the list container's subtree.
- **`Dialog(`, `Popup(`, `DropdownMenu(`, `ModalBottomSheet(`** for the menu or the help: `ArchitectureGuardTest.noSeparateWindowsInUi` fails the build, and the separate window would break the glass. [VERIFIED: ArchitectureGuardTest.kt:108: `"Dialog(", "ModalBottomSheet(", "DropdownMenu(", "ExposedDropdownMenu", "Popup(",`]
- **A new scrim or new animation call outside `ui/morph/`:** `theOnlyScrimIsTheOneOfTheMorph` and `openingsOnlyThroughMorph` fail. New surfaces are `MorphSurface`s with new `MorphKey`s.
- **Rows that each take Compose focus** (Space/Enter would then be eaten by their `clickable`): one list-level focus target plus a cursor state.
- **Compose-only state for the cursor or the open menu:** lost on every DeX resize.
- **Logging** shared text, shortcuts or notification content (`noLoggingInUiOrDomain`, and journal text must never be emitted).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Daily scheduling math | Custom `Calendar` arithmetic | `java.time` `ZonedDateTime` in a pure `nextTrigger` | DST gaps/overlaps, zone changes; testable on the JVM |
| Repeating reminders | `setInexactRepeating` or a `WorkManager` periodic job | Re-armed one-shot `setWindow` | Wall-clock exactness without the exact-alarm permission; documented guarantees |
| Notification compatibility | Raw `Notification.Builder` branching | `NotificationCompat` / `NotificationManagerCompat` (already in `core-ktx`) | Permission-aware `areNotificationsEnabled()` already used by settings |
| Right-click menu surface | A new popup | `MorphSurface` + `MorphKind.Anchored` + `TaskOptionsMenu`'s `MoreRow` rows | Spec 18 §4.1: one mechanism opens everything; guard tests enforce it |
| Delete confirmation | A second dialog | `DeleteConfirm` (ADR-241) with a standalone entry in the view model | Same texts and child count (D-08) |
| Swipe by mouse | A second gesture detector | Existing `anchoredDraggable` in `SwipeRow` | Pointer-type agnostic; the same threshold, animation and haptic come for free |
| Shortcut dispatch | Scattered `when (key)` blocks | `ShortcutTable` + pure `ShortcutResolver` | One table feeds behaviour and the help sheet; testable without Compose |
| Multi-line to one line | New normalisation | `flattenLineBreaks` (`EntryComposer.kt`) and core `TextNormalizer.normalize` | Core already flattens CR/LF and trims on write, so the composer cannot produce a line break in the file |
| File watching across windows | A process-level singleton watcher | A counter in `FileRepository` | One owner of the watcher already exists; keep ARCH-01 (no global instance, `noGlobalRepositoryInstance`) |
| Undo across windows | A per-window stack | The existing `container.undoStack` | D-15 |

**Key insight:** every behaviour in this phase ends in a path that already exists and is already verified (composer → `createEntry`, swipe → `onSwipe`, circle → `onCircleTap`, delete → `DeleteConfirm`, back → `onBack`). The phase adds **entries** to those paths, not new behaviour; any plan that adds a new write path is wrong.

## Common Pitfalls

### Pitfall 1: The share creates a second dotmark window (breaks D-09 and D-17)
**What goes wrong:** the share intent starts a fresh `MainActivity` (new `AppViewModel`) in the sender's task. The draft in the user's real window is untouched and unreachable.
**Why:** `MainActivity` is `standard` launchMode and exported for the launcher; sharesheet launches go into the caller's task unless the target says otherwise [ASSUMED].
**How to avoid:** the trampoline of Pattern 2; the manifest test asserts the filter lives on the trampoline and `MainActivity` has **no** `ACTION_SEND` filter.
**Warning signs:** after a share, Back returns to the sending app instead of dotmark's previous screen; two dotmark entries in Recents.

### Pitfall 2: Second window restarts or stops the repository
**What goes wrong:** window B's `AppViewModel` calls `repository.start()` (re-reads the path, clears the fingerprint); window A going to the background calls `stopObserving()` and B stops seeing external changes.
**How to avoid:** `container.ensureStarted()` in the ViewModel, and the observing counter (Pattern 8). Add tests with two ViewModels over one container and `FakeFileWatcher`.

### Pitfall 3: Cold-process receivers build the whole container
**What goes wrong:** the alarm receiver, the boot receiver and the tile all run in a process that may not exist yet; `DotmarkApp.container` then builds the repository, the DataStore and starts `WidgetRefresher`, which pushes one widget update for the `Loading` snapshot (`WidgetTasks.contentOf(Loading)` gives `WidgetSnapshot.Loading`). The widget's own draw calls `ensureStarted()` and reads the file, so a notification at 9:00 can cause a read-only file read and a widget redraw.
**How to avoid:** accept it (it only reads, and it self-heals), but say so in the plan; do not call `container.ensureStarted()` yourself in the receiver (spec 13 §5: notifications do not read the file). Do not create a second DataStore.

### Pitfall 4: Alarms that do not survive, or that fire late
**What goes wrong:** (a) alarms are cleared at reboot, on app update and on force-stop; (b) `set`/`setAndAllowWhileIdle` on Android 12+ can be delivered up to an hour late [CITED: developer.android.com/develop/background-work/services/alarms]; (c) `setWindow` below 10 minutes is clipped to 10 [CITED: same page]; (d) a re-armed alarm that is not re-armed on fire stops forever after day one.
**How to avoid:** the sync on every process start, boot and package replace; re-arm inside the receiver; one `PendingIntent` per kind with `FLAG_UPDATE_CURRENT`; unit tests with Robolectric's `ShadowAlarmManager` (verify its `setWindow` support; fall back to testing `nextTrigger` and the call arguments through a fake `AlarmManager` wrapper if it lacks it) [ASSUMED: shadow coverage].

### Pitfall 5: Default-on notifications that never show
**What goes wrong:** the three notifications are enabled by default but `POST_NOTIFICATIONS` is requested only when the user turns a switch **on** (`SettingsScreen.kt` `onEnabled`, comment "Asked when the user turns one on, never before (T-04-31)"). On a fresh Android 13+ install nothing arrives until the user grants it through the amber notice's "Conceder", which opens the system notification settings (`AppRoot.kt:1084`). Success criterion 2 says they "arrive by default".
**How to avoid:** do not decide this silently. It is Open Question 1. Whatever is chosen, `NotificationScheduler` still schedules (alarms need no permission) and the poster checks `areNotificationsEnabled()` at fire time.

### Pitfall 6: Standalone delete and child composer are not possible yet
**What goes wrong:** `onDelete()` reads `_editTarget`; `DeleteConfirm` is documented as "over the edit panel it is about; never without that panel" and `closeAsking` clears a confirmation tied to a written edit target. `openChildComposer(kind)` also starts from `_editTarget`. `sheetOpen` (which enables `BackHandler` and hides the background) does **not** include `_deleteConfirm` [VERIFIED: AppViewModel.kt:576-584], so a standalone confirmation would leave Back unhandled.
**How to avoid:** new entry points `requestDelete(list,row)` and `openChildComposerFor(list,row)` that build an `EditTarget` the way `openEdit` does (`EditTarget(++sheetSequence, list.model, row, ownTagsOf(...))`), add `_deleteConfirm` to `sheetOpen`, keep `onBack` ordering, and keep `Asker(_editTarget, target)` harmless when there is no edit panel (`Asker.close()` returns false when the state does not hold the value). The morph origins: for the menu path, the "Borrar" row of the menu; for the keyboard path, the focused row (D-08). `MorphKey.Delete` and `MorphKey.Child(kind)` are singletons whose origin is a button in the edit panel today; the menu rows register as those origins while the menu is open ("a surface that closes as another one comes out of a button in it … fades", `MorphHost.fly`).

### Pitfall 7: What counts as "no file" for the tile and share
**What goes wrong:** QE-02 and spec 11 §3 say "no archivo o permiso". `RepositoryState` also has `NotFound`, `ReadFailed` and `ReadOnly` (a configured file that cannot be used). The existing widget path acts only on `Loaded` and shows nothing otherwise.
**How to avoid:** message for `NoFile` and `NoPermission` (what the spec says); for the other three, open the app on its own state screen without the composer and without the message (what the widget does) unless the user says otherwise (Open Question 6).

### Pitfall 8: A right-click can arrive as Back
**What goes wrong:** Samsung has a mouse setting that switches the secondary button between "open context menu" and "back", and some Android devices send Back for a right-click that nothing handles [CITED: bugzilla.libsdl.org/show_bug.cgi?id=3227 report for Samsung/Huawei/Xiaomi, via search result; behaviour on the Fold unverified]. `BackHandler` in `AppRoot` would then run `viewModel.onBack()` (close a sheet, leave a screen).
**How to avoid:** consume secondary presses in the row path; device checkpoint DX-3 right-clicking on empty areas, the sidebar and a sheet; if Back does arrive, ignore a Back that immediately follows a secondary press (a short window) at the root. Do not ship without that check.

### Pitfall 9: Keyboard layout (Spanish)
**What goes wrong:** matching `Key.Slash`/`Key.Period` makes `?`, `/`, `>`, `-` fire on the wrong physical keys on a Spanish layout, or not at all.
**How to avoid:** Pattern 6 (code point for symbols, key for navigation). A test with synthesized chords for both US and ES produced characters; device checkpoint DX-7 with the user's real keyboard.

### Pitfall 10: Space/Enter fought over by `clickable`
**What goes wrong:** a focused `clickable` row turns Space and Enter into a click (edit), so `x`/Space "mark done" never gets Space.
**How to avoid:** rows are not focus targets (Pattern 7); the list container handles Space before anything else. Buttons keep native Enter/Space.

### Pitfall 11: Focus lost after a surface closes
**What goes wrong:** when the focused text field of the composer leaves composition, Compose has no focused node, and the next key press reaches nothing; the user must click before any shortcut works.
**How to avoid:** restore focus to the list container on every surface close (observe `sheetOpen`/`menuOpen` going false), and request it when a screen appears while a hardware keyboard is the active input mode [ASSUMED; covered by `performKeyInput` tests].

### Pitfall 12: Animation and scrim guard tests
**What goes wrong:** hover/focus animation (`animateColorAsState`), a help-sheet scrim or a new `AnimatedVisibility` fails `ArchitectureGuardTest.openingsOnlyThroughMorph` / `theOnlyScrimIsTheOneOfTheMorph`.
**How to avoid:** prefer non-animated hover/focus (a static alpha change) or update the `motions` table in the same plan with a one-line reason; new surfaces only through `MorphSurface`.

### Pitfall 13: `WidgetRequestTest` and prefill tests break silently
**What goes wrong:** the existing tests assert exact extras and the `Create` behaviour ("the app opens the composer on Tarea with the field focused, also on a cold start; without a file the request is…" in `WidgetRequestUiTest`). Changing `Create` to open "with the notice when no file" changes widget behaviour.
**How to avoid:** keep widget `Create` as is; the tile uses its own kind (for example `QUICK`), or the same kind with the no-file notice only if the user approves it for the widget too (Open Question 6).

## Code Examples

### Total request parsing for a share (shape)
```kotlin
// Source: pattern of widget/WidgetRequest.kt `toWidgetRequest` (VERIFIED in this repo); adapt for ACTION_SEND.
fun Intent.toShareRequest(): WidgetRequest.Share? {
    if (action != Intent.ACTION_SEND || type != "text/plain") return null
    return try {
        getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?.take(MAX_SHARED_CHARS)
            ?.takeIf { it.isNotBlank() }
            ?.let { WidgetRequest.Share(it) }
    } catch (_: RuntimeException) {
        null // a malformed parcel from another app is no request
    }
}
```

### Tile: PendingIntent from API 34, Intent before
```kotlin
// Source: developer.android.com/develop/ui/views/quicksettings-tiles and the API 34 behaviour-change page (CITED)
override fun onStartListening() {
    qsTile?.apply { state = Tile.STATE_ACTIVE; updateTile() }   // the system sets only the initial state
}

override fun onClick() {
    val launch = {
        val intent = WidgetRequest.Create.toIntent(this)         // already has FLAG_ACTIVITY_NEW_TASK
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION") startActivityAndCollapse(intent)
        }
    }
    if (isLocked) unlockAndRun(launch) else launch()              // writing to the journal is not a lock-screen action
}
```
Manifest (label at most 18 characters; icon a 24 dp solid-white vector) [CITED: developer.android.com/develop/ui/views/quicksettings-tiles]:
```xml
<service android:name=".entry.QuickEntryTileService" android:exported="true"
    android:label="@string/tile_label" android:icon="@drawable/ic_tile"
    android:permission="android.permission.BIND_QUICK_SETTINGS_TILE">
    <intent-filter><action android:name="android.service.quicksettings.action.QS_TILE" /></intent-filter>
</service>
```
On API 34+ the `Intent` overload of `startActivityAndCollapse` throws for apps targeting 34+ [CITED: developer.android.com/about/versions/14/behavior-changes-14]; minSdk 31 is why both branches exist. A tile does not appear in the panel until the user adds it; `StatusBarManager.requestAddTileService` (API 33) exists to prompt, but no spec asks for it (do not add).

### Share and notification manifest entries
```xml
<activity android:name=".entry.ShareReceiverActivity" android:exported="true"
    android:label="@string/app_name" android:excludeFromRecents="true" android:taskAffinity=""
    android:theme="@android:style/Theme.Translucent.NoTitleBar">
    <intent-filter>
        <action android:name="android.intent.action.SEND" />
        <category android:name="android.intent.category.DEFAULT" />
        <data android:mimeType="text/plain" />
    </intent-filter>
</activity>
<receiver android:name=".notify.NotificationAlarmReceiver" android:exported="false" />
<receiver android:name=".notify.NotificationRestoreReceiver" android:exported="false">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
        <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
    </intent-filter>
</receiver>
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
```
`exported="false"` for a receiver of system broadcasts is the pattern of the existing widget receiver (`APPWIDGET_UPDATE`, `android:exported="false"`, verified on the Fold in Phase 6) [VERIFIED: AndroidManifest.xml widget receiver]; for `BOOT_COMPLETED` specifically it is [ASSUMED]; test with `adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p dev.tonatiuham.dotmark` at the device checkpoint and switch to `exported="true"` only if it is not delivered.

### Scheduler core
```kotlin
// Source: developer.android.com/develop/background-work/services/alarms (CITED): setWindow never fires before the trigger
// time; targets Android 12+ clip windows under 10 minutes to 10 minutes.
fun sync(notifications: List<NotificationSetting>, now: ZonedDateTime = ZonedDateTime.now()) {
    for (setting in notifications) {
        val pending = pendingFor(setting.kind)
        if (setting.enabled) {
            val at = nextTrigger(now, setting.time).toInstant().toEpochMilli()
            alarms.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MILLIS, pending)   // WINDOW_MILLIS = 10 * 60_000
        } else {
            alarms.cancel(pending)
        }
    }
}
```

### Right-click detection (shape)
```kotlin
// Source: PointerButtons.isSecondaryPressed (CITED); consumption pattern of ui/components/LongPress.kt (VERIFIED in repo).
Modifier.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (currentEvent.buttons.isSecondaryPressed) {
            down.consume()                               // no tap, no drag, no long press, and no Back for this press
            onContext(down.position)
            // consume the rest of this gesture so a right-drag never swipes the row
        }
    }
}
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `TileService.startActivityAndCollapse(Intent)` | `startActivityAndCollapse(PendingIntent)`; the `Intent` overload throws for apps targeting 34+ | Android 14 (API 34) | Both branches needed because minSdk is 31 |
| Repeating alarms for reminders | One-shot inexact alarm re-armed each time | Android 4.4+ made repeating alarms inexact; Android 12 clipped windows to 10 min and delays `set` up to 1 h | Re-armed `setWindow` gives minutes-level margin |
| Exact alarms for user reminders | `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` only when precision is core | Android 12/13 | Spec forbids it; add a guard test |
| Share target as a standard activity | Sharesheet starts the target in the caller's task | long-standing | Trampoline keeps D-17 true |
| Multi-instance only via app-launched `MULTIPLE_TASK` | `PROPERTY_SUPPORTS_MULTI_INSTANCE_SYSTEM_UI` makes System UI offer "New Window" | Android 15 | Declare it; verify on One UI/DeX |
| Desktop windowing as a tablet-only idea | Desktop windowing, caption bar insets, `WindowInfoTracker` precise-pointer engagement | Android 15-16 | Optional: not required by DEX-01..03 |

**Deprecated/outdated:** the "Menú de pantallas" shortcut target (ADR-223); `startActivityAndCollapse(Intent)` for target 34+.

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | A standard-launchMode target started from the sharesheet lands in the sender's task as a new instance | Pattern 2, Pitfall 1 | If it actually reuses the dotmark task, the trampoline is redundant but harmless; the device check DX-4 decides |
| A2 | `NEW_TASK` without `MULTIPLE_TASK` selects the most recently used dotmark task when several exist | Pattern 2, D-17 | Outside entries could land in an older window; fallback: record the last-resumed window id in the container and route explicitly |
| A3 | One UI/DeX offers a second dotmark window (with or without the `PROPERTY_SUPPORTS_MULTI_INSTANCE_SYSTEM_UI` declaration) | Pattern 8 | DEX-03 untestable by the user; fallback: ask the user how they open second windows in DeX today |
| A4 | A right-click not consumed by the app can become Back on Samsung/Android | Pitfall 8 | Right-click on empty areas could close sheets or leave screens; mitigated by consuming and a post-press Back filter |
| A5 | The user's keyboard layout is Spanish, so `?`, `/`, `>` are Shift layers | Pattern 6, Pitfall 9 | Shortcuts miss on the real keyboard; code-point matching removes the dependency, the checkpoint confirms |
| A6 | `exported="false"` receives `BOOT_COMPLETED` and `MY_PACKAGE_REPLACED` | Code Examples | Notifications vanish after reboot; test with `adb shell am broadcast`, flip to exported if needed |
| A7 | Robolectric's `ShadowAlarmManager` supports `setWindow` | Pitfall 4 | Test through a fake wrapper instead |
| A8 | A 1000 ms timeout for the `gg` and `dd` chords | Pattern 6 | Not in any spec; vim's default, to be approved in the spec amendment |
| A9 | After a surface closes Compose leaves no focused node, and a root/list focus request restores key delivery | Pitfall 11 | Shortcuts silently dead after closing a sheet; `performKeyInput` tests catch it |
| A10 | `clickable` already makes controls focusable and Space/Enter-clickable in this Compose version | Pattern 7 | If not, controls need an explicit `focusable()`; the traversal audit catches it |
| A11 | `scrollable` ignores mouse dragging, so a mouse drag cannot scroll while it swipes | Pattern 5 | A drag could both swipe and scroll; the mouse swipe test covers it |
| A12 | Mouse wheel scroll reaches `HideOnScrollState.onPreScroll` | Pattern 5 | Rail would not hide with the wheel (DEX-01 says it should); `performMouseInput { scroll }` test |

## Open Questions

1. **When is `POST_NOTIFICATIONS` requested on a fresh install?**
   - What we know: the three notifications are on by default (`NotificationSetting.enabled = true`); the runtime request happens only when the user turns a switch on; the amber notice's "Conceder" opens the system notification settings; spec 13 §6 and spec 15 §6 describe the denied case but not the first request.
   - What's unclear: success criterion 2 says they "arrive by default", which cannot happen on Android 13+ without the grant.
   - Recommendation: ask the user. Options: (a) keep today's flow (the notice in settings is the way), (b) ask once, in context (for example the first time the app has a loaded file), (c) ask when settings opens. CLAUDE.md rule 3: do not choose silently.
2. **Where does the `?` help sheet grow from?** D-03 lists origins for the other openings but not this one. Spec 18 §3.5 already says an opening with no origin in view uses the fade and short scale (0.92). Recommendation: use that, and say so in the spec amendment.
3. **Is a child composer (CHILD mode) "the composer" or "another panel" for D-09/D-10?** Recommendation: only a NEW-mode composer is "the composer"; a child composer is closed like an edit panel (its draft is discarded). Put the wording in the spec.
4. **Alarm flavour and lateness.** `setWindow` (10 min, deferred under Doze) vs `setAndAllowWhileIdle` (fires in Doze but may be up to one hour late on Android 12+). Spec 13 §6 accepts "unos minutos". Recommendation: `setWindow` with a 10-minute window; confirm with the user that a phone in Doze at 9:00 may deliver at the next maintenance window.
5. **Time-zone and clock changes.** NOT-02 lists settings change, reboot and update only. A time-zone change or manual clock change leaves the next alarm at the old wall-clock target until it fires once. Adding `ACTION_TIMEZONE_CHANGED`/`ACTION_TIME_CHANGED` to the restore receiver is cheap but is not in the spec: propose as an amendment or leave it out.
6. **Which states show the "Configura un archivo…" notice?** Spec says "sin archivo o permiso" (`NoFile`, `NoPermission`). For `NotFound`, `ReadFailed` and `ReadOnly` recommend no composer and no message (as the widget). Also: should the widget's "+" get the same notice (today it is silent)? Recommendation: no, keep the widget as ADR-258/260 approved it.
7. **Focus ring contrast on the light theme.** Lavender on Latte base is about 1.6:1. The role itself is approved (spec 01 §4.2). Ask whether to keep it with a thicker ring and an inner darker edge, or use a darker Lavender for the light theme (a spec 01 change).
8. **A shared text with no usable `EXTRA_TEXT`** (a text/plain file share, empty text). Recommendation: no request (the app just opens as from the launcher); nothing is written.
9. **Tile and widget "+" when the composer is already open from the other window.** D-17 sends the tile to the most recent window; if the user's draft is in an older window, the tile goes to the recent one and opens a second composer. This follows D-17 as written; flag it in the spec so it is a conscious result.
10. **Tile label text.** Discretion item. Proposal for approval with the spec amendment (at most 18 characters): "Nueva entrada".

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK (Android Studio JBR) | Gradle build and tests | ✓ | OpenJDK 25.0.4.1 at `/usr/local/android-studio/jbr` | — |
| Android SDK platform | compile (compileSdk 37) | ✓ | `platforms/android-37.0`, build-tools 36.0.0 and 37.0.0 | — |
| `adb` | device checkpoints | ✓ (client) | `/usr/bin/adb` | — |
| Attached device | DX-1…DX-8 checkpoints | ✗ (`adb devices` lists none now) | — | The user's Fold with DeX, as in Phases 5.1 and 6; checkpoints are user-run |
| Android emulator | alternative checks | ✗ (no `emulator` directory) | — | Device only |
| Samsung DeX hardware (monitor + mouse + keyboard) | DEX-01..03 final acceptance | unknown | — | User checkpoint; JVM tests cover logic |
| Real fixture (`core/src/test/resources/fixtures/private/`) | `core` round-trip tests | not needed this phase | — | `core` is untouched |

**Missing dependencies with no fallback:** none for planning; final acceptance of tile, share routing, DeX windows and right-click needs the user's phone/DeX.
**Missing dependencies with fallback:** emulator (use the device).

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 + Robolectric 4.18.1 (`@Config(sdk = [36])`) + `compose-ui-test-junit4` (BOM 2026.02.01) + `kotlinx-coroutines-test`; `core` is plain JUnit [VERIFIED: libs.versions.toml, WidgetRequestTest.kt] |
| Config file | `app/build.gradle.kts` (`unitTests.isIncludeAndroidResources = true`); no separate config |
| Quick run command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests 'dev.tonatiuham.dotmark.<package>.<Class>'` |
| Full suite command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| QE-01 | Request parsing for tile/share (total, capped, no logging), intent flags | unit | `--tests '*WidgetRequestTest'` (extend) + new `ShareRequestTest` | ✅ extend / ❌ Wave 0 |
| QE-01 | Share opens "Crear" on Tarea with the text prefilled as is, cursor at 0, multi-line joined; confirm inserts under today | Robolectric UI | `--tests '*QuickEntryUiTest'` (model on `WidgetRequestUiTest`) | ❌ Wave 0 |
| QE-01 | Composer open + share: text appended after the draft with one space; tile: draft untouched | Robolectric UI | `--tests '*QuickEntryUiTest'` | ❌ Wave 0 |
| QE-01 | Manifest: tile service (permission, `QS_TILE`, label ≤ 18), trampoline filter `text/plain`, `MainActivity` has no SEND filter | unit (XML) | `--tests '*QuickEntryManifestTest'` (model on `WidgetManifestTest`) | ❌ Wave 0 |
| QE-02 | `NoFile`/`NoPermission`: no composer, notice shown, shared text not kept, repository `write` never called | Robolectric UI + `FaultyFileOps`/`ByteDiff` | `--tests '*QuickEntryNoFileTest'` | ❌ Wave 0 |
| SC-05 | Share, tile and widget inserts equal the composer's bytes (diff only the new lines) | Robolectric + `ByteDiff` | `--tests '*QuickEntryUiTest'` | ❌ Wave 0 |
| NOT-01 | Texts, channel, small icon, accent colour, content intent per kind; always posted (no file read) | Robolectric (`ShadowNotificationManager`) | `--tests '*NotifierTest'` | ❌ Wave 0 |
| NOT-02 | `nextTrigger` (today/tomorrow, DST gap and overlap, zone) | pure unit | `--tests '*NextTriggerTest'` | ❌ Wave 0 |
| NOT-02 | `sync` arms enabled kinds, cancels disabled, replaces on time change, idempotent | Robolectric (`ShadowAlarmManager`) | `--tests '*NotificationSchedulerTest'` | ❌ Wave 0 |
| NOT-02 | Receivers: alarm posts and re-arms; boot and package-replaced call `sync`; settings change reaches the scheduler | Robolectric | `--tests '*NotificationReceiversTest'`, extend `SettingsViewModelTest` | ❌ Wave 0 / ✅ extend |
| NOT-02 | No exact-alarm API or permission anywhere | source scan | `--tests '*ArchitectureGuardTest'` (extend) | ✅ extend |
| NOT-02 | Denied permission: app works, settings shows the notice | Robolectric | existing `SettingsRedesignTest` | ✅ |
| DEX-01 | Right-click on a row opens the menu with the actions of its kind only; no menu when none | Robolectric (`performMouseInput`) | `--tests '*RowContextMenuTest'` | ❌ Wave 0 |
| DEX-01 | Menu actions call the same view-model paths (mark, migrate, cancel, edit, child, delete) | Robolectric | `--tests '*RowContextMenuTest'` | ❌ Wave 0 |
| DEX-01 | Mouse drag swipes at ≥ 0.4 and springs back under it; right-button drag does nothing; long press unchanged | Robolectric | `--tests '*MouseSwipeTest'` + `*LongPressOptionsTest` | ❌ Wave 0 / ✅ |
| DEX-01 | Hover look; wheel hides/shows the controls | Robolectric | `--tests '*HoverTest'`, extend `HideOnScrollTest` | ❌ Wave 0 / ✅ |
| DEX-02 | Every row of the table resolves for both columns; chords `gg`/`dd`; US and ES code points | pure unit | `--tests '*ShortcutResolverTest'` | ❌ Wave 0 |
| DEX-02 | Single letters act only in the list; typing `j` in the composer inserts `j`; Ctrl chords work from the list; Esc closes the top surface; focus returns | Robolectric (`performKeyInput`) | `--tests '*KeyboardListTest'` | ❌ Wave 0 |
| DEX-02 | Cursor order = display order in every list mode (flat, home blocks, day sections, grouped) | pure unit | `--tests '*KeyboardOrderTest'` | ❌ Wave 0 |
| DEX-02 | Help sheet shows the table grouped, Esc closes; `focus` role in the theme | Robolectric + `ThemeTokensTest` | `--tests '*ShortcutHelpTest'`, `*ThemeTokensTest` | ❌ Wave 0 / ✅ extend |
| DEX-02 | Tab order sidebar → list → "+"; `m` per form | Robolectric | `--tests '*KeyboardNavigationTest'` | ❌ Wave 0 |
| DEX-03 | Two callers of `startObserving`: one `stopObserving` keeps watching; last stops | repository unit | `--tests '*ExternalChangeReloadTest'` (extend) | ✅ extend |
| DEX-03 | Two `AppViewModel`s, one container: change in A shows in B; switch file in A switches B and closes B's sheets; undo stack shared; per-window screen/filters independent | Robolectric | `--tests '*TwoWindowsTest'` | ❌ Wave 0 |
| DEX-03 | Resize (several widths) with a sheet open keeps the sheet and the cursor | Robolectric | extend `ContinuityTest` | ✅ extend |
| All | File integrity: none of the above writes outside the action's lines | `ByteDiff`/`NavIntegrityTest` pattern | `--tests '*NavIntegrityTest'` (extend) | ✅ extend |

### Sampling Rate
- **Per task commit:** the single test class of the touched area (`--tests`), plus `*ArchitectureGuardTest` whenever manifest, `ui/` or `notify/` files change.
- **Per wave merge:** `:app:testDebugUnitTest` for the touched packages; full suite at the end of each track.
- **Phase gate:** `:core:test :app:testDebugUnitTest` green before `/gsd-verify-work`, then the device checkpoints below.

### Wave 0 Gaps
- [ ] Test seams: a fake `AlarmManager` wrapper (or confirm `ShadowAlarmManager.setWindow`), a recording `NotificationScheduler`, a `TwoWindows` fixture (two `AppViewModel`s over one `AppContainer` built like `WidgetRequestUiTest` does), a keyboard/mouse input helper over `performKeyInput`/`performMouseInput`.
- [ ] `ArchitectureGuardTest` extensions: no exact-alarm APIs/permissions; `notify/` and `entry/` in the no-logging scan; `MainActivity` has no SEND filter (manifest test).
- [ ] Theme: add the `focus` role (`ui/theme/Color.kt`, `ThemeTokensTest`).
- [ ] Spec files and ADR-268+ drafted first (Plan 1), user approval before code.

### Device checkpoints (user-run; the project has no emulator and no connected device here)
| Id | Check | Why |
|----|-------|-----|
| DX-1 | Add the tile; tap it from the panel (also with the app open on another screen, and with a composer draft open) | Pattern 3, D-09 |
| DX-2 | 9:00 / 14:00 / 19:00 arrive; retime and see the change; reboot; install an update over the app | NOT-02 |
| DX-3 | Right-click on a row, on empty list space, in the sidebar and over a sheet: menu only on rows, no Back, no swipe | Pitfall 8, A4 |
| DX-4 | Share a link from Chrome: dotmark's existing window opens the composer, Back returns correctly, Recents shows one dotmark entry | Pitfall 1, A1, A2 |
| DX-5 | In DeX open a second dotmark window (launcher or system "new window"); change in one shows in the other; switch file in one | Pattern 8, A3 |
| DX-6 | Resize windows with a sheet open; mouse wheel hides/shows the controls; mouse drag swipes at the same threshold | Pattern 5 |
| DX-7 | Type the whole shortcut table on the user's physical keyboard (including `?`, `/`, `>`, `-`, `,`, `O`, `G`) | Pitfall 9, A5 |
| DX-8 | Tab through the whole app (all screens, sheets, settings, ritual) and see the focus ring in both themes | SC-4, Open Question 7 |

## Security Domain

`security_enforcement` is not set to `false` anywhere (`.planning/config.json` does not exist), so it is enabled.

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | No accounts or login |
| V3 Session Management | no | — |
| V4 Access Control | yes | Receivers `exported="false"`; the trampoline and the tile are the only new exported components; `BIND_QUICK_SETTINGS_TILE` permission on the tile; every `PendingIntent` `FLAG_IMMUTABLE` and explicit |
| V5 Input Validation | yes | Total intent parsing (unknown action/kind, malformed parcel ⇒ no request), length cap on the shared text, text goes through `TextNormalizer` and `entryInputProblem` before any write; a request **only navigates**, never writes (T-06-11) |
| V6 Cryptography | no | — |
| V7 Error Handling and Logging | yes | No logging of shared text, shortcuts or notification content (`noLoggingInUiOrDomain`, extended to `notify/` and `entry/`) |
| V8 Data Protection | yes | Shared text is dropped when there is no file (ADR-060) and never persisted; notifications carry generic text and never file content; nothing sensitive in intent data or action (T-06-12: extras only) |

### Known Threat Patterns for this stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Another app sends `MainActivity` or the trampoline a crafted intent (huge text, wrong type, malformed extras) | Tampering / DoS | Total parser, size cap, `RuntimeException` swallowed, strip the request after hand-over (T-06-13), only act on a fresh launch or `onNewIntent` |
| Another app triggers the tile service or the alarm receiver | Spoofing | Tile guarded by the system-only `BIND_QUICK_SETTINGS_TILE`; receivers not exported; explicit `PendingIntent` |
| Mutable `PendingIntent` hijack | Tampering | `FLAG_IMMUTABLE` on every one (required at targetSdk 37) |
| Lock-screen use of the tile to reach the journal | Elevation | `isLocked` ⇒ `unlockAndRun` (a recommendation; no spec requirement) |
| Shared text lands in the log or a notification | Information disclosure | No logging; notification text is the fixed generic strings of spec 13 §3 |
| Notification reveals task content | Information disclosure | Generic text only (spec 13: "No leen el archivo") |
| Right-click or key events trigger a destructive action unintentionally | Tampering | Delete always goes through the confirmation (ADR-241); keyboard `dd`/Supr and the menu both open it; Esc and Back leave nothing written |

## Suggested Plan Decomposition

Not binding; sized like the 06.1 plans (small, test-first, one concern each). Dependencies in brackets.

- **Wave 0 (blocking, user approval):** P01 spec amendments for 11, 13, 16, 18 (and 17 if the shortcut wording needs it), glossary, testing §4.6, ADR-268+ for D-01…D-17; open questions answered. P02 shared test seams (scheduler fake, two-window fixture, input helpers, guard-test extensions, `focus` colour role).
- **Track A, outside requests and quick entry** [P01, P02]: A1 request kinds + parser + trampoline + tile + manifest + manifest tests. A2 `AppViewModel` handler (D-09/D-10/D-13), composer prefill/append/cursor, notice text. A3 end-to-end insert tests (SC-05, QE-02).
- **Track B, notifications** [P01, P02]: B1 `nextTrigger` + scheduler + container collector. B2 receivers, notifier, channel, manifest, tap intents (ritual/Pendientes via A1's `Ritual` kind). B3 settings integration tests and the permission wording decision.
- **Track C, multi-window** [P02]: C1 observing counter + `ensureStarted` in every ViewModel + tests. C2 two-window tests (switch, undo, per-window state, resize), multi-instance property.
- **Track D, DeX input** [P01, P02; D3 after A2's request path is stable]: D1 hover and focus-ring modifier on all controls + `focus` role + audit. D2 right-click menu + standalone delete/child entry points + cursor anchor. D3 shortcut table/resolver + help sheet. D4 list focus target, cursor, row actions, Esc/Tab/`m` behaviour. D5 mouse swipe and wheel tests.
- **Close (blocking):** I1 spec states, ticked criteria, ADR records, `.spec/testing.md` §4.6, roadmap; I2 device checkpoint DX-1…DX-8.

Note the files shared between tracks: `AppViewModel.kt` (A2, D2, D4), `AppRoot.kt` (A2, D2, D3, D4), `AndroidManifest.xml` (A1, B2, C2), `AppContainer.kt` (B1, C1). Sequence those plans, or give each track its own section of the file, to avoid wave conflicts.

## Sources

### Primary (HIGH confidence)
- Repository, read this session: `.spec/README.md`, `11-quick-entry.md`, `13-notifications.md`, `16-dex-keyboard.md`, `18-morph-transitions.md` §2-§3, `17-navigation.md` §3.2-§3.5, `10-migration-ritual.md`, `15-settings.md`, `testing.md`, `decisions.md` (ADR-060/063/075/094/096/099/241/250/258/267), `01-design.md` §4; `CLAUDE.md`; `.planning/phases/07-.../07-CONTEXT.md`, `STATE.md`, `REQUIREMENTS.md`, `ROADMAP.md`.
- Repository code, read this session: `MainActivity.kt`, `DotmarkApp.kt`, `di/AppContainer.kt`, `widget/WidgetRequest.kt`, `ui/AppViewModel.kt` (state, `onWidgetRequest`, `openComposer`, delete, `sheetOpen`, `onBack`), `ui/AppRoot.kt`, `ui/RepositoryLifecycle.kt`, `data/FileRepository.kt`, `domain/UndoStack.kt`, `domain/settings/AppSettings.kt`, `Accent.kt`, `data/PreferencesStore.kt`, `ui/settings/SettingsViewModel.kt`, `SettingsScreen.kt`, `ui/permissions/SystemSettings.kt`, `ui/components/SwipeRow.kt`, `LongPress.kt`, `TaskRow.kt`, `ui/lists/EntryList.kt`, `TaskOptionsMenu.kt`, `ui/morph/*` (host, keys, taps, lift, anchor), `ui/sheets/EntryComposer.kt`, `SheetDrafts.kt`, `DeleteConfirm.kt`, `ui/motion/Press.kt`, `ui/layout/HideOnScroll.kt`, `PaneLayout.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `ArchitectureGuardTest.kt`, `WidgetManifestTest.kt`, `WidgetRequestTest.kt`, `WidgetRequestUiTest.kt`.
- developer.android.com/develop/background-work/services/alarms: inexact alarms, `setWindow` 10-minute minimum, one-hour bound for `set`/`setAndAllowWhileIdle`, boot receiver, exact-alarm permissions.
- developer.android.com/develop/ui/views/quicksettings-tiles: `TileService` manifest, lifecycle, states, `startActivityAndCollapse`, `isLocked`/`unlockAndRun`, 18-character label, 24 dp white vector icon.
- developer.android.com/about/versions/14/behavior-changes-14 (via search): `startActivityAndCollapse(Intent)` deprecated and throwing for target 34+, PendingIntent overload.
- developer.android.com/develop/ui/compose/touch-input/keyboard-input/commands: `onKeyEvent`/`onPreviewKeyEvent`, propagation to ancestors, Space/Enter on `clickable`, modifier keys.
- developer.android.com/reference/kotlin/androidx/compose/ui/input/key/package-summary: `KeyEvent.utf16CodePoint`, `isCtrlPressed`, `Key`.
- developer.android.com/reference/kotlin/androidx/compose/ui/test/MouseInjectionScope: mouse injection in Compose tests.
- developer.android.com/develop/adaptive-apps/guides/support-desktop-windowing: `PROPERTY_SUPPORTS_MULTI_INSTANCE_SYSTEM_UI` (Android 15), desktop windowing notes, `WindowInfoTracker` engagement modes.

### Secondary (MEDIUM confidence)
- developer.samsung.com/sdp/blog/en/2017/05/11/samsung-dex-multi-instance-application-on-samsung-dex: `resizeableActivity`, app-launched multi-instance flags (2017, app-initiated route only).
- composables.com `isSecondaryPressed` page and Kotlin Slack threads (search results): `PointerButtons.isSecondaryPressed` inside `pointerInput` is the Android route; `clickable` is primary-button only; Compose-desktop `onClick(matcher)` is not the Android route.

### Tertiary (LOW confidence)
- SDL bug report (bugzilla.libsdl.org/show_bug.cgi?id=3227) via search result: Samsung "Secondary button" mouse setting can map right-click to Back.
- General knowledge: share targets open in the sender's task; most-recent-task selection for `NEW_TASK`; `ShadowAlarmManager` coverage. All logged as assumptions above.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH. No new dependency; versions read from the version catalog; APIs from official docs.
- Architecture: MEDIUM-HIGH. The seams (request path, container, morph surfaces, row paths) are read and quoted; the routing and DeX behaviours depend on device behaviour (A1-A4).
- Pitfalls: MEDIUM-HIGH. Code-derived pitfalls (observing boolean, per-VM `start()`, `sheetOpen`, guard tests, extras assertions) are verified in the repository; platform ones are documented or marked assumed.

**Research date:** 2026-12-22
**Valid until:** 30 days for the platform facts; the repository facts hold until Phase 7 plans change `AppViewModel.kt`, `AppRoot.kt` or `FileRepository.kt`.
