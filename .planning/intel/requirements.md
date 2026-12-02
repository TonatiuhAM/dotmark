# Requirements (synthesized from PRD-classified specs)

PRD-classified sources (all confidence medium, status Aprobado 2026-12-01): 00-overview, 05-views, 06-task-actions, 07-create-entries, 09-tags, 10-migration-ritual, 11-quick-entry, 12-widget, 13-notifications, 14-foldable-layout, 15-settings, 16-dex-keyboard (all under `.spec/`).

Notes:
- IDs are derived as `REQ-{slug}`. Requirements are taken only from each spec's scope, behavior sections and acceptance criteria; none are invented. Acceptance criteria are listed verbatim in meaning, translated to English, with unchecked state (`[ ]`) as in the sources (no implementation exists as of 2026-12-01).
- No two PRDs define divergent acceptance criteria for the same scope, so there are no competing variants. Where a later ADR clarified a PRD, the ADR wording is used (see INGEST-CONFLICTS.md, INFO).
- Roadmap phase mapping is in `context.md` (roadmap.md preserved there).
- Specs 08-notes and 04-file-sync, 01-design, 02-architecture, 03-markdown-format and testing were classified SPEC and live in `constraints.md`; the Notes screen feature requirements are therefore captured there, not here (see SYNTHESIS.md).

---

## REQ-overview-purpose
- source: .spec/00-overview.md
- description: Native Android app that reads a user-chosen markdown file (bullet journal synced by Syncthing, also edited on PC with nvim), extracts task and note lines and shows them as a list in the style of iPhone Reminders or Todoist. From the app the user can view, create, edit, delete and change the state of entries, and all changes are reflected in the same markdown file in the correct format. The file is the single source of truth: no database, backend or accounts.
- acceptance: (see REQ-overview-success-criteria)
- scope: product purpose, problem statement

## REQ-overview-in-scope
- source: .spec/00-overview.md
- description: Scope includes: read one active `.md` at a time (with a recents list); screens Pendientes (home), Terminadas, Migradas, Canceladas, Notas and the migration ritual from a screens menu; BuJo states `[ ]`, `[x]`, `[>]`, `[-]` (also `[/]`), other characters shown with a generic icon admitting the same actions; migrate copies the task (with pending subtasks and child notes) to tomorrow; create tasks and notes (always today) with one level of children; edit, delete, undo; `$TAG:` tags (several per line, uppercase) with boolean filter and group mode; detection and correction of wrong format (indentation, date headings); daily migration ritual suggested by notification; quick entry via Quick Settings tile, "Compartir" and widget (min 2x2); notifications at 9:00, 14:00, 19:00 (configurable); frosted-glass UI with Catppuccin Mocha (light, dark or automatic), haptics, designed for the Galaxy Z Fold (outer and inner screen, thumb-zone rail, left-handed mode); full Samsung DeX support (multiple windows, mouse, vim and conventional shortcuts).
- acceptance: (see REQ-overview-success-criteria)
- scope: product scope

## REQ-overview-non-goals
- source: .spec/00-overview.md
- description: Explicitly out of scope: iOS, web or desktop (Android only, minimum Android 12); backend, accounts or own sync; in-line dates or metadata (`📅 …`); scheduling ("agendar") tasks; per-task reminders; creating entries on dates other than today; tabletop mode; `==SECCION==` as a grouper; relation with mdroid; combined multi-file view; watching the file with the app closed (the widget updates when the app opens).
- acceptance: absent (non-goals; no acceptance criteria)
- scope: product boundaries

## REQ-overview-general-behavior
- source: .spec/00-overview.md
- description: General behavior: (1) first use: full storage access and choose the `.md`; (2) reading: line-based parse of years, days, tasks, notes, hierarchy and tags with wrong-format detection; (3) home (Pendientes): all pending tasks (newest on top, original date in small text), migrated tasks with their icon, notes and, at the end, recent done tasks; (4) actions: circle = done, text = edit, swipe right = migrate, swipe left = cancel, undo; (5) writing: only affected lines, atomic, with conflict policy; (6) external changes: `FileObserver` while open, reload on open (also the widget); (7) foldable: outer screen with rail and screens menu, inner screen with two panels, continuity on fold/unfold.
- acceptance: absent (behavior overview; detail in the section specs)
- scope: cross-cutting behavior

## REQ-overview-objectives
- source: .spec/00-overview.md
- description: Objectives: absolute file integrity (nothing outside the action's lines is ever altered, and nothing is corrected unless the user asks); compatibility with nvim and the user's BuJo format; fast capture from app, widget, tile and "Compartir"; ergonomics on the foldable (thumb, left-handed) and in DeX (keyboard); careful aesthetics (frosted glass, springs, haptics).
- acceptance: absent (objectives; success criteria below)
- scope: product objectives

## REQ-overview-success-criteria
- source: .spec/00-overview.md
- description: Product-level success criteria.
- acceptance:
  - Round trip byte-for-byte identical with the user's fixture.
  - Every action modifies exactly the expected lines (diff tests).
  - An nvim edit synced by Syncthing appears in the app on open (or immediately if open).
  - No `.sync-conflict` attributable to the app; if any appear, the app warns.
  - Creating from the widget, tile or "Compartir" inserts under today with the correct format.
  - On opening or closing the Z Fold, screen, scroll and selection are kept.
  - The main outer-screen actions are within thumb reach (right or left).
- scope: product success criteria

---

## REQ-views-pending-home
- source: .spec/05-views.md
- description: Pendientes is the home screen, always shown when the app opens. It shows all pending `[ ]` tasks of all days (including future days created by migrating); original migrated `[>]` tasks whose copy is still pending, each with the migrated icon (the copy appears separately as a normal task; when the copy is completed, cancelled or migrated again, the original stops showing on home but stays in Migradas); each day's notes next to that day's tasks in file order, if "Mostrar notas en las listas" is on (only days with at least one visible task); `UNKNOWN`-state tasks with generic icon and the same actions as pending; `MalformedEntry` entries with warning and fix action. Order: original date descending (newest first), file order within a day. Each task shows its original date below, smaller and less vivid; old tasks are not dragged to today. Flat list, no per-day headers. Children (subtasks and subnotes) always appear under their parent, indented; if a child is pending and the parent is not, the parent is still shown with its state style for context. At the end: the most recent done tasks by heading date (newest days), dimmed and struck through, default 5 (configurable 0 to 20; 0 hides the block), with a "ver todas" button that opens Terminadas and is hidden if there are none. Marking a task done removes it from the list and, if applicable, animates it into the recent-done block.
- acceptance:
  - The app always opens on Pendientes.
  - Pendientes shows all `[ ]`, `UNKNOWN` and `[>]` whose copy is still pending (with the migrated icon), sorted by date descending.
  - Flat lists with the original date under each task, smaller and less vivid.
  - Children always appear under their parent, even if the parent has another state.
  - Each day's notes appear next to that day's visible tasks if the setting is on.
  - At the end of home, the N most recent done tasks by heading date (N = 5 default, configurable), dimmed and struck through.
  - "ver todas" opens Terminadas and is hidden if there are none.
  - Malformed entries show a warning and fix; unknown-state ones show the generic icon.
  - The format-problems `Banner` is shown when there are problems.
  - When opened from the widget, the indicated task is highlighted.
- scope: Pendientes home screen

## REQ-views-state-screens
- source: .spec/05-views.md
- description: Terminadas shows all `[x]` tasks, newest on top (by heading date), with their date. Migradas shows all `[>]` tasks with original date. Canceladas shows all `[-]` and `[/]` tasks with original date. Common to all: flat list with the date under each task and child hierarchy; notes next to visible tasks of that day when the setting is on (same rule as Pendientes); when arriving from the widget with a specific task, scroll to it and highlight it briefly; tag filtering (boolean) and group-by-tag mode; updated when the file changes; tap on circle = change state, tap on text = edit.
- acceptance:
  - Terminadas, Migradas and Canceladas exist (Canceladas includes `[/]`).
- scope: Terminadas, Migradas, Canceladas screens

## REQ-views-edge-cases
- source: .spec/05-views.md
- description: Edge-case behavior. No pending tasks: empty state of Pendientes (with access to "+"); recent done tasks still shown if they exist. Fewer done tasks than the maximum: show what exists; with none, hide block and button. Done parent with pending child: parent shown in Pendientes (done style) with the child below. Entry without date: not shown. Same task migrated several times: only the last original whose copy is still pending is shown; earlier ones (whose copy is already `[>]`) do not appear on home. `[>]` without a found copy (migrated by hand in nvim): not on home, but in Migradas. Future-dated task (migration target): appears on top in Pendientes by its date.
- acceptance: absent (covered by the criteria of REQ-views-pending-home)
- scope: views edge cases

---

## REQ-actions-tap-circle
- source: .spec/06-task-actions.md
- description: Tap on the circle toggles `[ ]` <-> `[x]` (only the state character changes), with vibration and marking animation, and "Deshacer" on completing. On a migrated or cancelled task it marks it done `[x]`; on an `UNKNOWN` task it marks it done like a pending one. Completing a parent also sets its pending children to `[x]`; unchecking changes only the parent.
- acceptance:
  - Tap on the circle toggles `[ ]` <-> `[x]`; on a migrated, cancelled or `UNKNOWN` task it marks done.
  - Completing or cancelling a parent applies the same state to its pending children.
- scope: task completion

## REQ-actions-swipe-migrate
- source: .spec/06-task-actions.md
- description: Swipe right on a pending task migrates: the original and its pending subtasks become `[>]`, and `[ ]` copies (parent + pending subtasks + child notes) are inserted under tomorrow (the day after today). Swipe right on a `[>]` returns it to pending `[ ]` (and its subtasks that migrated with it) and deletes the copy (with its children) provided it was not modified; if the copy changed (text, state or children) it is left as is and the user is warned. Vibration on crossing the threshold; "Deshacer" appears.
- acceptance:
  - Swipe right migrates (original and pending subtasks to `[>]`, copies under tomorrow); on a `[>]` it returns it to pending.
  - Un-migrating deletes the copy if it was not modified.
  - Releasing before the threshold writes nothing.
- scope: migrate and un-migrate

## REQ-actions-swipe-cancel
- source: .spec/06-task-actions.md
- description: Swipe left on a pending (or `UNKNOWN`) task sets it to `[-]` and its pending children also to `[-]`. Swipe left on a cancelled task (`[-]` or `[/]`) returns it to `[ ]`, changing only that task. Vibration on crossing the threshold; "Deshacer" appears.
- acceptance:
  - Swipe left cancels; on a cancelled task it returns it to pending.
- scope: cancel and un-cancel

## REQ-actions-edit-delete
- source: .spec/06-task-actions.md
- description: Tap on the task or its text opens a glass edit sheet with text and tags. The user can change text (cannot be empty) and tags (uppercase); add a subtask or subnote (only if the task is first-level; one level maximum); delete the task and its children with a dedicated button, without confirmation (the "Deshacer" notice appears); fix the format if the entry is malformed. On save the line is rewritten. Adding a child to a subtask is not offered. An `UNKNOWN` task admits all gestures and editing like a pending one.
- acceptance:
  - Tap on the task or text opens edit.
  - Edit allows changing text and tags, adding a child (one level) and deleting with a dedicated button.
  - Deleting asks no confirmation and also removes the children.
- scope: edit and delete

## REQ-actions-undo-feedback
- source: .spec/06-task-actions.md
- description: After completing, migrating, cancelling or deleting, a brief notice with "Deshacer" appears. Undo reverts exactly the lines that action wrote (including copies inserted when migrating) through the same verified pipeline; if those lines changed externally, the undo is discarded and the user is warned. Haptic feedback on marking, on crossing the swipe threshold and on migrating. Actions apply on all task screens, in the ritual, and (tap on the circle) in the widget. A write failure reverts the UI to the previous state and shows the error. A right-click context menu exists in DeX (spec 16).
- acceptance:
  - "Deshacer" appears after completing, migrating, cancelling or deleting, and reverts exactly what was written.
  - Haptic feedback on marking, on crossing the swipe threshold and on migrating.
- scope: undo, haptics

---

## REQ-create-composer
- source: .spec/07-create-entries.md
- description: Pressing "+" opens the `EntryComposer` with focus on the text. A switch chooses task (the composer always starts on task) or note. Below the text, a tags field offers a dropdown (tags existing in the file) and free typing; tags become UPPERCASE. On confirming, the entry is inserted under today's heading (date at the moment of confirming): task `- [ ] $TAG1: $TAG2: text`, note `- $TAG1: text`. The entry appears in Pendientes (and Notas if a note) with animation. No date picker. With a physical keyboard, Enter confirms.
- acceptance:
  - "+" opens the composer with focus on the text.
  - A switch chooses between task and note.
  - The tags field below the text offers a dropdown and free typing; tags are saved uppercase.
  - The inserted line follows the exact format, under today's heading (created if missing).
  - There is no date selector; the date at confirmation is used.
  - No other line of the file changes.
- scope: entry creation

## REQ-create-children
- source: .spec/07-create-entries.md
- description: From the edit sheet of a first-level task or note, "add subtask" / "add subnote": the user writes the text (and optional tags) and confirms; it is inserted below the parent, after its existing children, with one more indentation unit. One level maximum; not offered for a child of a subtask.
- acceptance:
  - Children of a single level can be created from the edit sheet of a first-level entry.
- scope: child creation

## REQ-create-text-rules
- source: .spec/07-create-entries.md
- description: Line breaks in the text (when pasting) are replaced by a space (one entry = one line). Text starting with `$NAME: ` is interpreted as a tag and uppercased. Text that looks like syntax (`[x] algo`) is left as is (`- [ ] [x] algo`). Empty or whitespace-only text cannot be confirmed (confirm button disabled). Tag typed lowercase is saved uppercase. If today's heading or year is missing, they are created; if today's heading is malformed, the correct one is created. If the file changed while writing, the insertion is retried on the new content. Confirming past midnight uses the date at the moment of confirming.
- acceptance:
  - Line breaks are replaced by spaces.
- scope: input rules

---

## REQ-tags-syntax-display
- source: .spec/09-tags.md
- description: Tags are one or several `$NAME: ` prefixes at the start of the text (mandatory space after `:`), case-insensitive on read, displayed and written in UPPERCASE as colored chips. A child without own tags inherits its parent's (effective tags are the union per ADR-085). The tag list is extracted from the file entries (not stored elsewhere); a tag that is no longer in any entry disappears from the list and from any active filter. `$` in the middle of the text, and `$PSICO:text` without space, are not tags.
- acceptance:
  - Recognizes one or several `$NAME: ` at the start, with mandatory space.
  - Tags display in UPPERCASE as colored chips.
  - Tags are extracted from the file; those that disappear leave the filter.
- scope: tag parsing and display

## REQ-tags-filter
- source: .spec/09-tags.md
- description: The user presses filter on the rail and builds a condition: included tags combined with AND (all) or OR (any), and excluded tags (NOT); no parentheses or nesting. The screen shows only entries (with own or inherited tags) that meet the condition. The active filter is clearly visible and removable. The filter applies only to the current screen (each screen has its own) and is not remembered when the app closes. Empty-by-filter state shows a message and an action to remove the filter. Applies on all entry screens.
- acceptance:
  - Filter with included (AND or OR) and excluded (NOT), available on all entry screens and applied only to the current screen.
  - The filter is not remembered when the app closes.
- scope: boolean tag filter

## REQ-tags-group-colors
- source: .spec/09-tags.md
- description: Group-by-tag is a mode switched on manually (not default): the list is divided into sections per tag, with a "no tag" group; an entry with several tags (own or inherited) appears in each of its groups. Each tag gets an automatic Catppuccin Mocha accent derived from its name (hash of the uppercase name to an index in the accent list), so the same tag always has the same color on any device and session; colors can repeat if there are more tags than colors. The tag list also appears in the inner screen's left panel.
- acceptance:
  - Group mode is switched on manually.
  - In group mode, an entry with several tags appears in all its groups.
  - Catppuccin Mocha colors derived from the tag name (always the same).
- scope: group mode, tag colors

---

## REQ-ritual-queue-actions
- source: .spec/10-migration-ritual.md
- description: A screen walks all first-level `[ ]` tasks dated before today, from most recent to oldest (subtasks travel with the parent when migrating). Each is shown in a `MigrationCard` (text, tags, date, subtasks). The user chooses Migrate (button or swipe right: original and pending subtasks to `[>]`, copy under tomorrow), Cancel (button or swipe left: `[ ]` to `[-]`) or Done (button or tap on the circle: `[ ]` to `[x]`). Advances to the next with animation. There is no "skip" button. Each decision is written immediately through the verified pipeline. Migrate and cancel buttons sit in the thumb zone (left in left-handed mode). Empty state: "no hay pendientes anteriores" (counts as completed).
- acceptance:
  - The queue contains all first-level `[ ]` before today, most recent to oldest.
  - Each card allows migrate, cancel and mark done; there is no skip option.
  - Each decision is written immediately with the verified pipeline.
- scope: migration ritual flow

## REQ-ritual-exit-memory
- source: .spec/10-migration-ritual.md
- description: The user may exit at any time: what was decided stays written and the rest remains pending; next time the queue is rebuilt. On finishing the queue, a closing message is shown, the date of the completed ritual is saved in local preferences (not in the `.md`) and the app returns to Pendientes. The last-completed date drives a "✓ hecho hoy" mark next to the ritual entry in the screens menu (and in the inner screen's left panel). Notifications are sent regardless. If the file changes during the ritual, it reloads and tasks already resolved externally leave the queue; on a write conflict the user is warned and the task is shown again with its current state. The ritual is optional and reachable from the screens menu and from the 9:00 notification.
- acceptance:
  - One can exit midway without losing what was decided.
  - The menu shows "✓ hecho hoy" when the ritual was completed today.
  - The date of the last completed ritual is remembered.
  - The 9:00 notification opens the ritual.
  - The ritual is accessed from the screens menu.
- scope: ritual exit and memory

---

## REQ-quick-tile-share
- source: .spec/11-quick-entry.md
- description: A Quick Settings tile opens the app directly on the `EntryComposer` (starting on task). dotmark appears as a "Compartir" target for text and links and always opens the composer (on task) with the shared content pre-filled as is (text or link); a separate title sent by the source app is not included (the user writes the title). The user edits, chooses task or note and tags, and confirms; it is inserted under today. Multi-line shared text is joined into one line. Non-text content (image): dotmark does not appear as a target. A write failure shows an error and the composer keeps the text. Works on outer and inner screens.
- acceptance:
  - The tile opens the app directly on the composer.
  - dotmark appears in "Compartir" for text and links and always opens the pre-filled composer.
  - The entry is inserted under today with the correct format.
- scope: Quick Settings tile, share target

## REQ-quick-no-file
- source: .spec/11-quick-entry.md
- description: If there is no configured file or permission, the composer is not opened; a message leads to the initial setup. The shared text is not saved and nothing is written.
- acceptance:
  - Without a configured file, nothing is written and the user is directed to settings.
- scope: quick entry without file

---

## REQ-widget-list
- source: .spec/12-widget.md
- description: Jetpack Glance widget, minimum 2x2, resizable to larger sizes. Lists first-level pending tasks (no subtasks), most recent first, at most 5, with scroll when they do not fit. Translucent background without blur, rounded corners, light or dark theme per app setting; layout adapts to size from 2x2. No widget configuration for now.
- acceptance:
  - Widget of minimum 2x2, resizable.
  - Shows at most 5 first-level pending tasks, with scroll if they do not fit.
  - Translucent background without blur with the theme colors.
- scope: widget list and appearance

## REQ-widget-interactions
- source: .spec/12-widget.md
- description: Interactive checkbox: same use case as tap on the circle (`[ ]` to `[x]`); the task disappears immediately; if the verified pipeline discards the write, the task reappears. A button creates a quick entry by opening the app on the composer. Tapping a task (outside the checkbox) opens Pendientes, scrolls to it and highlights it. No permission or file: message; tapping opens initial setup. No pending: empty state with the add button.
- acceptance:
  - The checkbox marks without opening the app and the task disappears immediately.
  - Quick-entry button that opens the composer.
  - Tapping a task opens Pendientes with that task highlighted.
- scope: widget interactions

## REQ-widget-refresh
- source: .spec/12-widget.md
- description: The widget updates after any write by the app, widget, tile or "Compartir", on opening or returning to the app, and on external changes detected while the app is open. With the app closed the file is not watched: the widget may show stale data until the app opens (or the widget writes and re-reads).
- acceptance:
  - Updates after writes and when the app opens.
- scope: widget refresh

---

## REQ-notif-schedule
- source: .spec/13-notifications.md
- description: Three daily notifications: morning "Ritual de migración" at 9:00 (opens the ritual), afternoon "Revisión de la tarde" at 14:00 (opens Pendientes), night "Revisión de la noche" at 19:00 (opens Pendientes). Times are configurable and each can be enabled or disabled. Always sent, even with no pending tasks or after the ritual; generic text (does not read the file). Texts: morning "Revisa tus pendientes de días anteriores y decide qué sigue."; afternoon "Echa un vistazo a tus tareas de hoy."; night "Cierra el día: marca lo hecho y migra lo pendiente." (agent-proposed per ADR-096). Standard Android notifications with the app icon and accent.
- acceptance:
  - Three daily notifications at 9:00, 14:00 and 19:00 by default.
  - Configurable times and individual activation.
  - Always sent, with generic text.
  - The morning one opens the ritual; the others, Pendientes.
- scope: notification content and schedule

## REQ-notif-scheduling-permissions
- source: .spec/13-notifications.md
- description: Inexact daily alarms (a margin of minutes is acceptable; no exact-alarm permission). Rescheduled on changing the time, on device reboot and after the app is updated. `POST_NOTIFICATIONS` permission (Android 13+; the app supports from Android 12). If denied, the app works anyway; settings indicate they are off, with access to grant it. Battery saver or Doze may delay by minutes (accepted).
- acceptance:
  - They survive a reboot.
- scope: scheduling and permissions

---

## REQ-layout-outer
- source: .spec/14-foldable-layout.md
- description: Outer screen (closed, "passport mode"): list at full screen, no bottom bar. Bottom-right (thumb zone, Surface Duo style): a "+" button separate from a vertical floating rail with (1) Screens (opens the screens menu), (2) Filter, (3) Settings (file switching lives here). Layout is chosen by window size via WindowManager `WindowSizeClass`, not by device (multi-window and split screen follow window size). List content leaves margin so it is not covered by "+" and rail.
- acceptance:
  - Outer screen: full-screen list, no bottom bar, with the separate "+" and the rail (screens, filter, settings) at bottom right.
- scope: outer screen layout

## REQ-layout-screens-menu
- source: .spec/14-foldable-layout.md
- description: The screens menu opens to the side (from the rail's edge) as a glass panel with the same visual language and animations. Entries: Pendientes (home), Terminadas, Migradas, Canceladas, Notas, Ritual de migración. Choosing one closes the menu with animation and shows the screen.
- acceptance:
  - The screens menu opens to the side with glass and animation, and includes the 5 screens and the ritual.
- scope: navigation menu

## REQ-layout-rail-scroll
- source: .spec/14-foldable-layout.md
- description: Scrolling down hides "+" and the rail with an elastic (bouncy spring) animation with glass aesthetics; they reappear on scrolling up and when scrolling stops. If the list is too short to scroll, the rail is always visible.
- acceptance:
  - The rail and "+" hide on scrolling down and reappear on scrolling up or stopping, with elastic animation.
- scope: rail hide/show

## REQ-layout-inner
- source: .spec/14-foldable-layout.md
- description: Inner screen (open): two panels with fixed proportion 1/3 left and 2/3 right (not resizable). Left panel (navigation): (1) Screens (same as the menu), (2) Tags (tapping one applies that tag's filter), (3) Dates (days with entries; tapping one shows only that day's entries), (4) Recent files (tapping one switches the active file). Right panel: content of the selection. The "Ritual de migración" entry shows "✓ hecho hoy" when applicable. The same rail on the right (or left in left-handed mode) with the same behavior. If the left-panel selection stops existing (tag or day removed externally), return to Pendientes without filter.
- acceptance:
  - Panels have fixed 1/3 – 2/3 proportion.
  - Inner screen: left panel with screens, tags, dates and recent files; content on the right; same rail.
- scope: inner screen layout

## REQ-layout-continuity-lefty
- source: .spec/14-foldable-layout.md
- description: On opening or closing, the current screen, scroll position, selection, active filter and open sheets are kept; on closing, return to the one-panel layout with the content that was in the right panel. Opening or closing mid-swipe cancels the gesture without writing. Left-handed mode (option in settings): "+", rail and the side from which the screens menu opens move to the left, on both screens. UI state survives configuration changes.
- acceptance:
  - On opening or closing, screen, scroll, selection, filter and open sheets are kept.
  - Left-handed mode moves "+", rail and menu to the left.
- scope: fold continuity, left-handed mode

---

## REQ-settings-options
- source: .spec/15-settings.md
- description: Settings screen reached from the rail's settings button (in the inner screen it opens in the right panel; glass screen). Options: Active file and recents (current path, change, recents list); Left-handed mode (yes/no); Theme (light/dark/automatic, default Automatic); Accent color (Catppuccin Mocha accents, default Mauve); Notifications (enable/disable each and choose its time; defaults 9:00, 14:00, 19:00); Show notes in lists (yes/no); Recent done tasks on home (0 to 20, default 5; 0 hides the block and the "ver todas" button); Storage permission (status and access to grant it). No options outside this table; no accounts, sync or backups.
- acceptance:
  - Accessed from the rail.
  - All options in the table are present, with their default values.
- scope: settings options

## REQ-settings-behavior
- source: .spec/15-settings.md
- description: Switching file: Settings > "Archivo" shows the active path and recents; tap a recent, or "Elegir otro" opens the `.md` picker; the app reads and watches the new file, the previous one stops being watched and the widget updates. Each change (theme, accent, left-handed, number of done, show notes) applies immediately and is stored in local preferences (never in the `.md`). Changing a notification's time or activation reschedules it. A non-`.md` file cannot be chosen; a file with no tasks is valid (empty states); an unavailable recent is marked and removable; cancelling the picker keeps the current file; denied notification permission is indicated with an offer to grant it.
- acceptance:
  - Changes apply immediately and persist between sessions.
  - Notification changes reschedule them.
- scope: settings behavior

---

## REQ-dex-mouse
- source: .spec/16-dex-keyboard.md
- description: Full Samsung DeX support with resizable windows (layout by window size). Mouse: visible hover on rows and buttons; right-click on an entry opens a `ContextMenu` with mark/unmark, migrate, cancel, edit, add child and delete; dragging a row horizontally with the mouse imitates swipe (right migrates, left cancels) with the same threshold and animation; mouse wheel scrolls (and hides/shows the rail).
- acceptance:
  - Works in DeX with resizable windows and several windows.
  - Right-click opens the context menu with all actions.
  - Mouse drag imitates swipe.
- scope: DeX mouse

## REQ-dex-keyboard
- source: .spec/16-dex-keyboard.md
- description: Keyboard navigation with visible focus; vim-style and conventional shortcuts (approved, ADR-099): down/up `j`/`k` or arrows; start/end `gg`/`G` or Home/End; mark/unmark done `x` or Space; migrate `>` or Ctrl+Right; cancel `-` or Ctrl+Left; edit `i` or Enter / Enter or F2; new entry `o` or Ctrl+N; new child of selected `O` or Ctrl+Shift+N; delete `dd` or Del; undo `u` or Ctrl+Z; filter `/` or Ctrl+F; screens menu `m` or Ctrl+M; settings `,` or Ctrl+,; close sheet or menu Esc; shortcut help `?` or Ctrl+/. Single-letter shortcuts only work with focus on the list, never while typing in a text field. In the composer Enter confirms and Esc cancels. A shortcuts help dialog exists.
- acceptance:
  - Vim and conventional shortcuts from the table in §3.2.
  - The whole app is navigable by keyboard and focus is visible.
- scope: keyboard shortcuts

## REQ-dex-multiwindow
- source: .spec/16-dex-keyboard.md
- description: Several dotmark windows can be open in DeX; all share the same active file and the same repository: a change in one is reflected in the others, and switching file in one switches it in all. Two windows editing the same entry go through the verified pipeline. Resizing with an open sheet keeps the sheet.
- acceptance:
  - Works in DeX with several windows sharing the active file.
- scope: DeX multi-window
