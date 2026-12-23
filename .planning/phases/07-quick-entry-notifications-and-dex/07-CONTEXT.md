# Phase 7: Quick Entry, Notifications and DeX - Context

**Gathered:** 2026-12-22
**Status:** Ready for planning

<domain>
## Phase Boundary

With the app already functional, the user can capture from anywhere: a Quick Settings tile and the "Compartir" share target both open the `EntryComposer`. The user gets the three daily review notifications (9:00 ritual, 14:00 and 19:00 Pendientes) with inexact alarms that are rescheduled on settings changes, reboot and app update. The app works fully in Samsung DeX: hover, a right-click context menu, mouse drag as swipe, the approved vim and conventional shortcuts with visible focus and a help dialog, and several windows sharing one active file.

Requirements: QE-01, QE-02, NOT-01, NOT-02, DEX-01, DEX-02, DEX-03, SC-05. Specs `.spec/11-quick-entry.md`, `.spec/13-notifications.md` and `.spec/16-dex-keyboard.md` are **Aprobado** and have no open questions. This discussion only settles the seams where Phases 5.1 and 6 changed the app after those specs were written.

</domain>

<decisions>
## Implementation Decisions

**Spec impact (spec first, CLAUDE.md rules 2, 3 and 5).** D-01, D-04, D-05, D-06, D-07, D-09, D-11, D-12, D-13, D-15, D-16 and D-17 make concrete, or amend, points of specs 11, 13, 16 and 18. Spec 18 explicitly leaves the right-click menu and keyboard openings to spec 16. **The spec text and its ADRs are written first and approved by the user before any code**, as in 06.1. D-01 in particular changes a row of the approved shortcut table (ADR-099).

### Keyboard vs the 5.1 navigation
- **D-01:** `m` / Ctrl+M ("Menú de pantallas" in spec 16 §3.2) now targets the 5.1 navigation, because the screens menu no longer exists (ADR-223). On the closed screen (one pane) it opens the **"Más" popover**. On the open screen (two panes) it moves keyboard focus to the sidebar's **Pantallas** list.
- **D-02:** Between the panels of the open screen, focus moves with **Tab / Shift+Tab** (the conventional order: sidebar, list, "+"). `j`/`k` act only inside the list. No new single-letter shortcut is added.
- **D-03:** A surface opened by a shortcut **morphs from the control a tap would use** (spec 18): `o`/Ctrl+N grows from "+", `/`/Ctrl+F from the Filtros circle (or the inline Filtros of the sidebar), `,`/Ctrl+, from the gear, `m` from "Más", and `i`/Enter/F2 (edit) and `O`/Ctrl+Shift+N (new child) from the focused row. This settles spec 18 §2 and the "Atajo de teclado o DeX que abre algo" row of its §6.
- **D-04:** The `?` / Ctrl+/ help dialog is a **glass sheet** that lists the approved table from spec 16 §3.2 in columns: action | vim | conventional. Rows are grouped (for example Navegar, Acciones, Abrir), use the Spanish labels of the spec, and Esc closes the sheet.

### Right-click menu (DEX-01)
- **D-05:** The right-click `ContextMenu` is the **same anchored glass component as the long-press menu** (ADR-250, `TaskOptionsMenu`): the card lifts and the menu grows from it, with a veil, and a tap outside or back closes it. It carries spec 16's full item list. **Touch long press keeps its single item** ("Marcar como terminada", pending tasks only), as ADR-250 says.
- **D-06:** The menu grows from the **cursor position** inside the row, not from the card's edge.
- **D-07:** It shows **only the actions that apply** to the entry. Mark/unmark only applies to tasks. Migrate and cancel appear only where swipe allows them (`swipeDirectionsFor`). Add child appears only on first-level entries (ADR-037). Notes get edit, add child (first level) and delete. Malformed entries get only what the app already allows on them, and no menu if nothing applies. There are no greyed-out rows.
- **D-08:** "Borrar" from the menu, and `dd` / Supr, open the **same confirmation panel as ADR-241** (same texts, same child count). From the menu the panel grows from the "Borrar" row; from the keyboard it grows from the focused row.

### Arriving from outside (tile, share, notifications)
- **D-09:** If the composer is already open with a draft, the **tile** just brings it forward, and **share** appends the shared text after the draft, separated by a space. Nothing typed is lost.
- **D-10:** If another panel is open (an edit panel, filter, settings, "Más") or the ritual is running, an outside entry behaves like the widget's request today (`AppViewModel.onWidgetRequest`): it closes the panels, navigates and opens the destination. Unsaved edits in an edit panel are discarded, as back does today. Leaving the ritual keeps what was decided written (RIT-02).
- **D-11:** From the tile or share, the composer ("Crear" panel, task mode, keyboard open) **grows from the screen's "+"**, as the widget's "+" does (ADR-258).
- **D-12:** Shared text or a link is prefilled **as is**: several lines are joined into one (spec 07 §3), a separate title from the source app is not included (ADR-094), and the **cursor sits at the start** so the user can type the title before the link.
- **D-13:** With no configured file or permission (QE-02), the tile and share open the **existing first-use screen** (STATE-01, spec 04 §3.1) with a short notice ("Configura un archivo para poder crear entradas."; the exact text goes in the spec for approval). The shared text is dropped (ADR-060), and nothing is written or stored.
- **D-14:** The 9:00 notification **always opens the ritual**, even after "✓ hecho hoy" (spec 13 as written). The ritual's existing empty or closing state handles that; there is no special case.

### Several windows (DEX-03)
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

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.** Per `CLAUDE.md`, read `.spec/README.md`, `.spec/00-overview.md` and `.spec/01-design.md` first.

### Phase specs
- `.spec/11-quick-entry.md`: tile, "Compartir", the no-file case (ADR-060, ADR-094)
- `.spec/13-notifications.md`: three notifications, texts, inexact scheduling, permission (ADR-063, ADR-096)
- `.spec/16-dex-keyboard.md`: mouse, approved shortcut table §3.2, several windows §3.3 (ADR-075, ADR-099)

### Specs this phase touches or depends on
- `.spec/07-create-entries.md` §3, §4.1: composer, the "Crear" panel, joining multi-line text, Enter/Esc in the composer (ADR-173, ADR-252)
- `.spec/06-task-actions.md` §3.4.3 (delete confirmation, ADR-241) and §3.4.4 (long-press menu, ADR-250)
- `.spec/17-navigation.md`: capsule, "Más", sidebar; the pill follows keyboard screen changes (§2, §4)
- `.spec/18-morph-transitions.md` §2, §6: right-click menu and keyboard openings left to spec 16
- `.spec/14-foldable-layout.md`: layout by window size (`PaneLayout`), scroll hiding the controls
- `.spec/15-settings.md` §3, §6: notification settings and the permission indicator
- `.spec/10-migration-ritual.md`: ritual destination, RIT-02 exit semantics
- `.spec/04-file-sync.md` §3.1 (first use), §3.5 (verified pipeline for two windows editing one entry)
- `.spec/12-widget.md` / ADR-258: the widget request path that outside entries mirror
- `.spec/decisions.md`: ADR-060, 063, 075, 080, 094, 096, 099, 223, 236, 241, 250, 258, 266
- `.spec/roadmap.md`: Fase 6

### Planning
- `.planning/REQUIREMENTS.md`: QE-01, QE-02, NOT-01, NOT-02, DEX-01, DEX-02, DEX-03, SC-05
- `.planning/ROADMAP.md`: Phase 7 success criteria

</canonical_refs>

<code_context>
## Existing Code Insights

Paths under `app/src/main/java/dev/tonatiuham/dotmark/` unless stated.

### Reusable Assets
- `widget/WidgetRequest.kt` + `MainActivity.handOver(intent)` + `AppViewModel.onWidgetRequest` (:1161): a defensive intent → request path (waits for the repository to load; closePanels + navigate + openComposer; `showTask` with `scrollTarget`). Extend it with kinds for the tile, share (with text) and the ritual and Pendientes notifications.
- `AppViewModel.openComposer()` (:771), `ComposerState` (:1573), `ui/sheets/SheetDrafts.kt` / `ComposerDraft`: there is no initial-text field yet, so share needs a prefill (and an append-to-draft for D-09).
- `data/PreferencesStore.kt`: `notif_{ritual,afternoon,night}_enabled` and `notif_*_time` (minutes); `domain/settings/AppSettings.kt` `NotificationKind` with the defaults 9:00 / 14:00 / 19:00.
- `ui/settings/SettingsScreen.kt` :298-362: the POST_NOTIFICATIONS request, the "blocked" banner with "Conceder", and `TimePickerSheet`. `ui/permissions/SystemSettings.kt` `notificationsBlocked()`.
- `ui/lists/TaskOptionsMenu.kt` (state `_options` / `TaskOptions` in AppViewModel :567, :750): a morph-anchored glass menu to extend for D-05.
- `ui/components/SwipeRow.kt`: AnchoredDraggable, `SWIPE_THRESHOLD_FRACTION = 0.4f`, `swipeDirectionsFor(kind)`, a haptic at the threshold.
- `ui/components/LongPress.kt`: touch only; right-click needs a separate pointer path.
- `AppViewModel.navigate()` (:1129), `openRitual()` (:1230), `Screen` (`ui/Screen.kt`).

### Established Patterns
- Manual DI: `di/AppContainer.kt`, one per process (`DotmarkApp.container`), holds the FileRepository, PreferencesStore, UndoStack and use cases. `AppViewModel` is created per activity, so view state is already per window (D-16).
- Keyboard handling today is local: `EntryComposer.kt:213` (Enter confirms), `TagField.kt:173`, `morph/MorphTaps.kt:103`. There are no global shortcuts, hover or focus indication.
- Everything that opens morphs from its origin (spec 18, `ui/morph/`).
- `core` is pure JVM; all writes go through the verified pipeline in `FileRepository`.

### Integration Points
- `AndroidManifest.xml`: one `MainActivity` (standard launchMode, resizable by default, targetSdk 37, minSdk 31) and the Glance receiver. POST_NOTIFICATIONS is already declared. **Missing:** the tile service, the `ACTION_SEND` `text/plain` intent filter, `RECEIVE_BOOT_COMPLETED`, and the alarm or boot receivers.
- `ui/RepositoryLifecycle.kt` `observeWhileStarted` toggles `FileRepository.observing` (:82, `startObserving`/`stopObserving` :130/:144) per activity. With two windows, one stopping turns watching off for the other, so this must become ref-counted (D-15/D-16).
- `SettingsViewModel.kt` :149-156: stores notification values; the comment marks rescheduling as NOT-02 (Phase 7). The scheduler hooks in here.
- `work-runtime-ktx` is already a dependency (via Glance).

</code_context>

<specifics>
## Specific Ideas

- Shared links: the cursor at the start so the title can be typed in front of the URL (D-12).
- The help sheet shows the shortcuts as a table with vim and conventional side by side (D-04).
- The right-click menu feels like a desktop context menu (it grows at the cursor) but is the app's glass morph menu (D-05, D-06).

</specifics>

<deferred>
## Deferred Ideas

- Number shortcuts (1–6) to jump to each screen, and `h`/`l` to switch panels. Offered and not chosen; they would need a new ADR if they ever come back.
- Giving touch long press the full action list (would change ADR-250). Not chosen.

</deferred>

---

*Phase: 07-quick-entry-notifications-and-dex*
*Context gathered: 2026-12-22*
