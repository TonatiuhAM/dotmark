# Requirements: dotmark

**Defined:** 2026-12-01
**Core Value:** The user's markdown file is never corrupted and never altered outside the lines of each action.

Source of truth: `.spec/` (all specs Aprobado, 2026-12-01). Every requirement below cites its governing spec section(s); executors read the spec before coding (`CLAUDE.md` rule 1). Requirement text is a faithful condensation of the spec — the verbatim acceptance wording is in the spec's own section 7 ("Criterios de aceptación") and in `.planning/intel/requirements.md` / `.planning/intel/constraints.md`. Nothing here is invented; anything that seems missing is an open question for the user.

Phase numbers are `.planning/ROADMAP.md` phases (Phase N = spec roadmap Fase N-1). `ADR-nnn` refers to `.spec/decisions.md`.

## v1 Requirements

All requirements are v1 (the specs define a single release scope). Each maps to exactly one phase (see Traceability).

### Design Research

- [x] **RSRCH-01**: The glass and motion research is written in `.spec/research/glass-motion.md` and covers Liquid Glass behavior (refraction/lens, specular highlights, control morphing, background adaptation, touch interaction), frosted glass in Compose (Haze vs `RenderEffect`, performance on both Z Fold screens, blur radii, tint, noise, borders, behavior over scrolling lists), motion (iOS spring response/damping and Compose `spring(dampingRatio, stiffness)` equivalents, Android overscroll, transition durations) and haptics (`HapticFeedbackConstants` per moment and per-API alternatives). — `.spec/01-design.md` §8.1 items 1–4, §11; ADR-068, ADR-098
- [x] **RSRCH-02**: The resulting tokens (spacing, radii, type scale, opacities, springs) are written into spec 01 (§3.1, §5, §6, §8) and approved by the user; no glass, spacing, typography, spring or haptic value is fixed in code before that approval. — `.spec/01-design.md` §8.1 item 5, §12, §13; ADR-102

### Core Module and Test Infrastructure

- [x] **TEST-01**: `core` exists as a pure Kotlin/JVM Gradle module (parser, model, edits, insertion, dates; no Android) whose JUnit tests run on the JVM without an emulator. Synthetic fixtures are versioned under `core/src/test/resources/fixtures/` (empty, year only, content before first year, `==SECCION==`, emojis, tabs, trailing spaces, CRLF, no final newline, malformed headings, states `[/]` `[X]` `[?]`, tab and 4-space indentation, invalid indentation, children of tasks and notes, several tags, lowercase tags, `- [ ]` with no text, non-UTF-8). The real fixture lives in `fixtures/private/`, excluded by `.gitignore`; tests using it are skipped (not failed) when absent. "Today" is injected through a fake clock. Every parser or writer bug is reproduced first with a test. — `.spec/02-architecture.md` §5, §9; `.spec/testing.md` §3, §6, §7; ADR-077, ADR-079

### Parser (`core`)

- [x] **PARSE-01**: Every line is classified into exactly one type, in this order: `YearHeading`, `DayHeading`, `MalformedDayHeading`, `Task`, `Note`, `MalformedEntry`, `OpaqueLine`. Opaque lines (blank, `==SECCION==`, prose, other `##`, other bullets, content before the first `# AAAA`) are never shown and always preserved. — `.spec/03-markdown-format.md` §3.2, §6; ADR-013
- [x] **PARSE-02**: Dates follow `# AAAA` and `## DD.Mmm.Ddd` with the fixed accent-free abbreviations (days `Lun Mar Mie Jue Vie Sab Dom`, months `Ene … Dic`), two-digit `DD`, a weekday that matches the date and a date that exists; otherwise the heading is `MalformedDayHeading`. An entry's original date is the nearest valid `DayHeading` above; entries under a malformed heading belong to the last valid heading above, and with none they are not shown; duplicate valid headings are both read. — `.spec/03-markdown-format.md` §3.3, §6; ADR-015, ADR-033, ADR-034
- [x] **PARSE-03**: Task states: `[ ]` pending, `[x]` done, `[>]` migrated, `[-]` and `[/]` cancelled, any other character (including `[X]` and `[?]`) `UNKNOWN`, which behaves as pending for actions. `- [ ]` with no text and `- [ ]texto` are tasks. Notes are `- text` lines without checkbox. — `.spec/03-markdown-format.md` §3.4, §3.6; ADR-012, ADR-030, ADR-035, ADR-081
- [x] **PARSE-04**: Indentation and hierarchy: a valid level is one tab or 4 spaces (all levels of the same type); anything else (one space, non-multiples, tab/space mix) is `MalformedEntry`. An indented entry (task or note) is a child of the nearest previous entry with lower indentation. The parser reads any depth. — `.spec/03-markdown-format.md` §3.5; ADR-031, ADR-036, ADR-037, ADR-082
- [x] **PARSE-05**: Tags are one or several `$NAME: ` prefixes at the start of the text with a mandatory space; names admit only `A-Z`, digits and `_`; read case-insensitively; `$PSICO:texto`, `$CAFÉ:` and a mid-text `$` are not tags. A child's effective tags are the union of its own and its parent's; nothing is written to the file for inheritance. — `.spec/03-markdown-format.md` §3.7; ADR-032, ADR-085
- [x] **PARSE-06**: The copy of a `[>]` task of day d is the first first-level task with the exact same text (tags included) on a later day than d; it is deduced from the file, never stored, and handles chains of migrations and the "no copy" case (e.g. migrated by hand in nvim). — `.spec/03-markdown-format.md` §3.9.1; ADR-086
- [x] **PARSE-07**: Line endings and encoding: existing lines keep their exact separator (LF, CRLF or mixed) and the presence or absence of a final newline; new lines use the file's dominant separator (LF if none); a UTF-8 BOM is preserved; a non-UTF-8 file opens read-only, shows an error and is never written. — `.spec/03-markdown-format.md` §3.10; ADR-043 (agent-chosen: review with the real fixture)
- [x] **SC-01**: Reading the file and writing it back unchanged gives a byte-for-byte identical file, with the user's real fixture and with every synthetic fixture; malformed lines are not modified on read or write. — `.spec/00-overview.md` §5; `.spec/03-markdown-format.md` §3.1, §7; `.spec/testing.md` §4.1

### Writer: Single-Line Edits (`core`)

- [x] **EDIT-01**: State edits change only the state character at its exact position: toggle `[ ]` ↔ `[x]`; cancelling writes `[-]`; un-cancelling `[-]` or `[/]` writes `[ ]`; the circle on a `[>]`, `[-]`, `[/]` or `UNKNOWN` task writes `[x]`; changing an `UNKNOWN` task writes the new state's character. An existing `[/]` is respected until the user changes its state. — `.spec/03-markdown-format.md` §3.4; `.spec/06-task-actions.md` §3.1, §3.3; `.spec/testing.md` §4.3; ADR-030, ADR-081, ADR-087
- [x] **EDIT-02**: Completing or cancelling a parent also sets its pending children to the same state; reverting the parent changes only the parent. — `.spec/06-task-actions.md` §3.1, §3.3; `.spec/testing.md` §4.3; ADR-089
- [x] **EDIT-03**: Edit rewrites only that line, preserving indentation and state, in the normalized form `- [c] $TAG: texto` or `- $TAG: texto` with uppercase tags. Converting a note to a task only inserts `[ ] ` after `- `. Deleting removes the entry's line and all its children's lines and nothing else. Amended in Phase 05.1: a pending task can also become a note, by removing its checkbox, and either conversion also saves unsaved text and tags (PANEL-06, PANEL-07, ADR-240). — `.spec/03-markdown-format.md` §3.11; `.spec/testing.md` §4.3; ADR-057, ADR-084
- [x] **EDIT-04**: Format correction rewrites only the affected line: a `MalformedEntry` gets "pasar a nivel superior" or "hacer subtarea de la anterior" (one level of the file's unit); a `MalformedDayHeading` is rewritten as `## DD.Mmm.Ddd` with the weekday recalculated and the user's confirmation. Nothing is corrected unless the user asks. Amended in Phase 5: "Corregir todo" fixes every fixable problem in one confirmed, verified write (ADR-210). — `.spec/03-markdown-format.md` §3.9; `.spec/testing.md` §4.3; ADR-083
- [x] **EDIT-05**: Edits are line operations (`ReplaceStateChar`, `ReplaceLine`, `InsertLines`, `DeleteLines`), never "rewrite the model", and each produces its recorded inverse so that applying the inverse restores exactly the previous content (the basis of undo). Every modification is validated before writing. — `.spec/02-architecture.md` §4; `.spec/03-markdown-format.md` §3.11; `.spec/testing.md` §4.3

### Insertion (`core`)

- [x] **INS-01**: A new line for target date D (today at confirmation time when creating; tomorrow when migrating) is inserted into the first valid `DayHeading` for D, after the last non-empty line of that section; blank lines in the middle do not end the section. New lines are `- [ ] text`, `- text`, with optional tags `- [ ] $TAG: text`. — `.spec/03-markdown-format.md` §3.8 steps 1–2; ADR-038, ADR-056
- [x] **INS-02**: If D's heading is missing but its `# AAAA` exists, `## DD.Mmm.Ddd` is created at its descending chronological position with the block format (one blank line before, entry immediately below, one blank line after; existing blanks reused, none duplicated or deleted). A heading that looks like D's but is malformed is not used: the correct one is created and the malformed one stays untouched. — `.spec/03-markdown-format.md` §3.8 steps 3, 5; `.spec/testing.md` §4.4; ADR-039
- [x] **INS-03**: If D's year is missing, `# AAAA` is created right before the first existing `# AAAA` (or the first older year), keeping undated top content (e.g. `TAGS: #bujo`) on top; a file with no `# AAAA` gets the new year at the end of existing content; an empty file gets `# AAAA` and the day heading; 31 December to 1 January creates the new year. — `.spec/03-markdown-format.md` §3.8 step 4, §6; `.spec/testing.md` §4.4; ADR-040
- [x] **INS-04**: A subtask or subnote (one level, from the app) is inserted below its parent, after the parent's existing children, with one more indentation unit than the parent: the file's dominant unit (tab or 4 spaces), tab if the file has no indentation. A new line after a last line without final newline adds the separator first and keeps the absence of final newline. — `.spec/03-markdown-format.md` §3.8, §3.10; `.spec/testing.md` §4.4; ADR-037, ADR-082
- [x] **INS-05**: Migrate is a compound, all-or-nothing edit: the original `[ ]` becomes `[>]`; its non-completed subtasks (pending or unknown) also become `[>]`; the copy (`- [ ] ` + original text with tags, plus the copied subtasks and the child notes, keeping relative indentation) is inserted under tomorrow (the day after today, whatever the task's date); done and cancelled subtasks are not copied and stay. Un-migrating returns the original and its subtasks to `[ ]` and deletes the copy (with its children) only if it was not modified; a modified copy is kept and the user is warned. — `.spec/03-markdown-format.md` §3.8.1, §3.9.1; `.spec/06-task-actions.md` §3.2; `.spec/testing.md` §4.3–§4.4; ADR-041, ADR-042, ADR-087

### File Repository and Sync

- [x] **SYNC-01**: The repository stores the active file path and a recent-files list in local preferences (never task data), keeps one active file at a time, exposes the all-files-access permission state (`MANAGE_EXTERNAL_STORAGE`), detects revocation, and marks a recent that no longer exists as unavailable and removable. — `.spec/04-file-sync.md` §3.1–§3.2, §6; ADR-008, ADR-021, ADR-073
- [x] **SYNC-02**: Reading reads the bytes, passes them to the parser, stores a content-hash fingerprint of the version read and parses off the main thread; a 10,000-line file (synthetic) reads, parses and is available without perceptible delay (~1,000 lines is the real reference); a non-UTF-8 file is read-only with an error. — `.spec/04-file-sync.md` §3.3; `.spec/testing.md` §4.5; ADR-100
- [x] **SYNC-03**: Every write is serialized (one at a time) and follows: the action yields a concrete edit; the file is re-read right before writing; the conflict policy is applied; the edit is applied to the freshly read content and written to the hidden temp `.<name>.dotmark-tmp` in the same directory; atomic rename over the original; new fingerprint and notification to UI and widget. A failure before the rename leaves the original untouched and the temp deleted; an orphan temp is deleted at the next start. The `.stignore` rule `.*.dotmark-tmp` is documented in the spec and the project README (the app does not show it). — `.spec/04-file-sync.md` §3.4, §3.6, §6; `.spec/testing.md` §4.5; ADR-011, ADR-071, ADR-097
- [x] **SYNC-04**: Conflict policy by action type when the file changed since the last read: insertions are retried on the new content; single-line changes (mark, cancel, migrate original, edit, delete, fix) are retried only if the line is still exactly the same, otherwise the action is discarded and the repository exposes what was attempted, the line as it was and as it is now (or that it no longer exists) for the "Ver qué pasó" notice; compound actions are validated whole and write nothing if the line part fails. — `.spec/04-file-sync.md` §3.5; `.spec/testing.md` §4.5; ADR-070, ADR-100
- [x] **SYNC-05**: External changes: with the app open, a `FileObserver` on the file and its directory (Syncthing replaces via rename) triggers re-read, fingerprint comparison and re-parse; on open or return (resume) the file is re-read and compared; own writes are recognized by fingerprint and do not trigger needless reloads; with the app closed the file is not watched and no background service exists. — `.spec/04-file-sync.md` §3.7; `.spec/testing.md` §4.5; ADR-009, ADR-062
- [x] **SYNC-06**: When reading, and on each directory change with the app open, the repository looks for `*.sync-conflict-*` files that match the active file and reports their names; the app never opens, merges or deletes them. — `.spec/04-file-sync.md` §3.8; `.spec/testing.md` §4.5; ADR-072

### Architecture and Write Discipline

- [x] **ARCH-01**: A single repository per process owns the active file; the app (all windows), widget, tile, "Compartir" and notifications write only through it. There is no task database (only preferences: active file, recents, settings, last ritual date), and no write path exists outside the repository. — `.spec/02-architecture.md` §4, §9; ADR-006
- [x] **SC-02**: Every action modifies exactly the expected lines: each core write path (all EDIT and INS actions, through the repository) is covered by a diff test that asserts nothing else in the file changed. — `.spec/00-overview.md` §5; `.spec/03-markdown-format.md` §7; `.spec/testing.md` §4.3–§4.4, §6
- [x] **ARCH-02**: The app wires dependencies manually through one `AppContainer`; use cases (`toggleDone`, `migrate`/`unmigrate`, `cancel`/`uncancel`, `editEntry`, `deleteEntry`, `createEntry`, `createChild`, `convertNoteToTask`, `fixMalformed`, `undo`) sit between the UI and the repository; ViewModels keep UI state (screen, filter, selection, undo stack) across configuration changes; the widget, tile, "Compartir" and shortcuts reuse the same use cases. — `.spec/02-architecture.md` §3–§4, §6, §9; ADR-078

### Views

- [x] **VIEW-01**: Pendientes is the home screen and the app always opens on it. It lists, flat and newest original date first (file order within a day): all `[ ]` tasks of all days (including future days created by migrating), `UNKNOWN` tasks (generic icon, same actions as pending), `[>]` originals whose copy is still pending (migrated icon), `MalformedEntry` entries (warning and fix), and each day's notes next to that day's visible tasks when "Mostrar notas en las listas" is on (only days with at least one visible task). Each task shows its original date below, smaller and less vivid; children appear under their parent, indented, and a done parent with a pending child is shown in its state style for context. At the end: the N most recent done tasks by heading date (default 5, 0–20, 0 hides the block), dimmed and struck through, with a "ver todas" button that opens Terminadas and is hidden when there are none. A format-problems `Banner` shows when needed. — `.spec/05-views.md` §3.1, §6, §7; ADR-048, ADR-049, ADR-051, ADR-052, ADR-081, ADR-090
- [x] **VIEW-02**: Terminadas lists all `[x]` tasks (newest by heading date first), Migradas all `[>]` tasks, Canceladas all `[-]` and `[/]` tasks. Common to all: flat list with the original date under each task and the child hierarchy, notes of visible days when the setting is on, tag filter and group-by-tag mode, update on file change, tap on circle = change state, tap on text = edit. — `.spec/05-views.md` §3.2–§3.5, §7; ADR-050, ADR-053, ADR-090
- [x] **VIEW-03**: Edge cases: no pending tasks shows the Pendientes empty state with access to "+" (recent done still shown); fewer done tasks than N show what exists, none hides the block and the button; a done parent with a pending child is shown with the child below; an entry without a date is not shown; a task migrated several times shows only the last original whose copy is still pending; a `[>]` with no found copy is not on home but is in Migradas; a future-dated task appears on top by its date. — `.spec/05-views.md` §6

### Task Actions

- [x] **ACT-01**: Tap on the circle toggles `[ ]` ↔ `[x]` with vibration and a marking animation and offers "Deshacer"; on a migrated, cancelled or `UNKNOWN` task it marks done; completing a parent also completes its pending children, unchecking changes only the parent. — `.spec/06-task-actions.md` §3.1, §7; ADR-044, ADR-087, ADR-089
- [x] **ACT-02**: Swipe right on a pending task migrates it (original and pending subtasks to `[>]`, copies under tomorrow); swipe right on a `[>]` returns it to pending and deletes an unmodified copy (a modified copy is kept and the user warned); vibration on crossing the threshold; releasing before the threshold writes nothing; "Deshacer" appears. — `.spec/06-task-actions.md` §3.2, §7; ADR-019, ADR-041, ADR-042, ADR-045, ADR-087
- [x] **ACT-03**: Swipe left on a pending or `UNKNOWN` task sets it and its pending children to `[-]`; swipe left on a cancelled task (`[-]` or `[/]`) returns only that task to `[ ]`; vibration on crossing the threshold; "Deshacer" appears. — `.spec/06-task-actions.md` §3.3, §7; ADR-019, ADR-045, ADR-089
- [x] **ACT-04**: Tap on the task or its text opens a glass edit sheet: change text (cannot be empty) and tags (uppercase), add a subtask or subnote (only on first-level entries; one level maximum), fix the format if malformed, and delete the task with its children with a dedicated button and no confirmation. An `UNKNOWN` task admits all gestures and editing like a pending one. Amended in Phase 05.1: deleting asks for confirmation (PANEL-09, ADR-241) and a pending task can be converted into a note (PANEL-06, ADR-240). — `.spec/06-task-actions.md` §3.4, §7; ADR-044, ADR-047, ADR-084, ADR-088
- [x] **ACT-05**: After completing, migrating, cancelling or deleting, a notice with "Deshacer" appears; undo reverts exactly the lines that action wrote (including inserted copies) through the same verified pipeline, and is discarded with a warning if those lines changed externally. Haptic feedback on marking, on crossing the swipe threshold and on migrating. Actions apply on all task screens and in the ritual. A write failure reverts the UI to the previous state and shows the error. Amended in Phase 05.1: converting a task into a note, or a note into a task, also offers "Deshacer" (PANEL-08, ADR-240). — `.spec/06-task-actions.md` §3.5–§3.6, §6, §7; ADR-046, ADR-069

### Creating Entries

- [x] **CRE-01**: "+" opens the `EntryComposer` with focus on the text; a switch chooses task (it always starts on task) or note; below the text a tags field offers a dropdown (tags existing in the file) and free typing, tags become UPPERCASE. Confirming inserts `- [ ] $TAG1: $TAG2: text` or `- $TAG1: text` under today's heading (date at the moment of confirming; heading and year created if missing) and the entry appears in Pendientes (and Notas if a note) with animation. There is no date picker. With a physical keyboard Enter confirms. No other line changes. — `.spec/07-create-entries.md` §3 "Flujo: crear tarea o nota", §7; ADR-017, ADR-054, ADR-056, ADR-094
- [x] **CRE-02**: From the edit sheet of a first-level task or note, "add subtask" / "add subnote" lets the user write text (and optional tags) and inserts it below the parent, after its existing children, one indentation unit deeper. One level maximum; not offered for a child of a subtask. — `.spec/07-create-entries.md` §3 "Flujo: crear hija", §7; ADR-036, ADR-037
- [x] **CRE-03**: Text rules: line breaks (when pasting) become a space; text starting with `$NAME: ` is read as a tag and uppercased; syntax-looking text (`[x] algo`) is left as is (`- [ ] [x] algo`); empty or whitespace-only text cannot be confirmed; if the file changed while writing, the insertion is retried on the new content; confirming past midnight uses the date at that moment. — `.spec/07-create-entries.md` §3 "Reglas de texto", §6; ADR-055, ADR-056

### Notes Screen

Source: `.spec/08-notes.md` (classified SPEC in the ingest; its behavior is carried in `.planning/intel/constraints.md` "Notes screen: behavior and data" and is a Phase 4 deliverable per `.spec/roadmap.md` Fase 3).

- [x] **NOTE-01**: A Notas screen, reached from the screens menu, lists all notes of the file (`- text` lines without checkbox) as a flat list, newest on top, each with its small original date, tags and indented children; empty state when there are none. — `.spec/08-notes.md` §3 "Flujo: ver notas", §6, §7; ADR-053, ADR-090
- [x] **NOTE-02**: From the note's edit sheet the user can edit text (cannot be empty) and tags (uppercase); convert the note to a task (`- texto` → `- [ ] texto`, keeping its original date; it leaves Notas and appears in Pendientes with that date); delete the note with its children via a button, without confirmation and with "Deshacer"; add a subnote or subtask to a first-level note (one level). A note changed externally is discarded, the screen reloads and the user is warned. Amended in Phase 05.1: deleting asks for confirmation, keeping "Deshacer" (PANEL-09, ADR-241), and converting saves unsaved changes and offers "Deshacer" (PANEL-07, PANEL-08, ADR-240). — `.spec/08-notes.md` §3 "Flujo: editar / convertir / borrar", §6, §7; ADR-036, ADR-037, ADR-057, ADR-084, ADR-088
- [x] **NOTE-03**: Notes are not interactive like tasks: no checkbox, no state gestures, no swipe; every action is done from the edit sheet. Tag filter and group-by-tag work on Notas (spec 09). — `.spec/08-notes.md` §2, §7; ADR-101 (agent-chosen)

### Tags

- [x] **TAG-01**: Tags display in UPPERCASE as colored chips; the tag list is extracted from the entries of the file (not stored elsewhere) and a tag that is no longer in any entry disappears from the list and from any active filter. A child's effective tags (union with its parent's) are used for filtering and grouping. — `.spec/09-tags.md` §3.1–§3.2, §6, §7; `.spec/03-markdown-format.md` §3.7; ADR-032, ADR-085
- [x] **TAG-02**: The rail's filter lets the user build a condition: included tags combined with AND (all) or OR (any), plus excluded tags (NOT), no nesting. The screen shows only entries (own or inherited tags) that meet it; the active filter is clearly visible and removable; it applies only to the current screen, on all entry screens, and is not remembered when the app closes; an empty result shows a message and an action to remove the filter. — `.spec/09-tags.md` §3.3, §6, §7; ADR-058, ADR-092
- [x] **TAG-03**: Group-by-tag is a mode switched on manually (not the default): sections per tag plus a "no tag" group, an entry with several tags appearing in each of its groups. Each tag gets a Catppuccin Mocha accent derived from the hash of its uppercase name, so it is always the same color on any device and session (colors may repeat). — `.spec/09-tags.md` §3.4–§3.5, §7; ADR-058, ADR-092

### Migration Ritual

- [x] **RIT-01**: The ritual screen walks all first-level `[ ]` tasks dated before today, most recent to oldest (subtasks travel with the parent). Each is shown in a `MigrationCard` (text, tags, date, subtasks) and the user chooses Migrate (button or swipe right: original and pending subtasks to `[>]`, copy under tomorrow), Cancel (button or swipe left) or Done (button or tap on the circle); the next card enters with animation and haptic feedback on deciding. There is no "skip". Each decision is written immediately through the verified pipeline; migrate and cancel buttons sit in the thumb zone. Empty state "no hay pendientes anteriores" counts as completed. — `.spec/10-migration-ritual.md` §3 "Flujo: ritual", §7; ADR-059, ADR-069, ADR-093
- [x] **RIT-02**: The user may exit at any time (what was decided stays written, the queue is rebuilt next time). Finishing the queue shows a closing message, saves the completed-ritual date in local preferences (not in the `.md`) and returns to Pendientes; the screens menu shows "✓ hecho hoy" next to the ritual when it was completed today. If the file changes during the ritual it reloads and externally-resolved tasks leave the queue; on a write conflict the user is warned and the task is shown again with its current state. The ritual is optional and reachable from the screens menu (the 9:00 notification entry point is part of NOT-01). — `.spec/10-migration-ritual.md` §3 "Recordar el ritual", §6, §7; ADR-020, ADR-059, ADR-093

### Outer-Screen Layout and Navigation

- [x] **LAY-01**: Outer screen (closed, "passport mode"): the list fills the screen with no bottom bar; at the bottom right (thumb zone, Surface Duo style) a "+" button separate from a vertical floating rail with Screens, Filter and Settings. The layout is chosen by window size via WindowManager `WindowSizeClass`, not by device. The list leaves margin so "+" and rail do not cover content. — `.spec/14-foldable-layout.md` §3.1, §4, §6, §7; ADR-003, ADR-024
- [x] **LAY-02**: The screens menu opens to the side (from the rail's edge) as a glass panel with the same animations, listing Pendientes, Terminadas, Migradas, Canceladas, Notas and Ritual de migración; choosing one closes the menu with animation and shows the screen. — `.spec/14-foldable-layout.md` §3.2, §7; ADR-050
- [x] **LAY-03**: Scrolling down hides "+" and the rail with an elastic (bouncy spring) animation; they reappear on scrolling up and when scrolling stops; if the list is too short to scroll the rail is always visible. — `.spec/14-foldable-layout.md` §3.3, §6, §7; ADR-065, ADR-091

### Settings

- [x] **SET-01**: A settings screen reached from the rail's settings button offers, with these defaults and no other options: Active file and recents (current path, change, recents); Left-handed mode (no); Theme light/dark/automatic (automatic); Accent color from the Catppuccin Mocha accents (Mauve); Notifications (enable/disable each of the three and set its time: 9:00, 14:00, 19:00); Show notes in lists (yes); Recent done tasks on home (0–20, default 5; 0 hides the block and "ver todas"); Storage permission (status and access to grant). No accounts, sync or backups. — `.spec/15-settings.md` §2, §3, §7; ADR-066, ADR-074, ADR-097
- [x] **SET-02**: Switching file: Settings > "Archivo" shows the active path and recents; tapping a recent or "Elegir otro" (the `.md` picker) switches, the app reads and watches the new file and the previous one stops being watched. Each change (theme, accent, left-handed, number of done, show notes) applies immediately and is stored in local preferences, never in the `.md`. A non-`.md` file cannot be chosen; a file with no tasks is valid (empty states); an unavailable recent is marked and removable; cancelling the picker keeps the current file; a denied notification permission is indicated with an offer to grant it. Rescheduling on a notification change, and widget update on file switch, take effect in Phases 7 and 6 (NOT-02, WID-03). Amended in Phase 5: recents show the file name (ADR-209). — `.spec/15-settings.md` §3, §6, §7; ADR-021, ADR-073, ADR-097

### App States

- [x] **STATE-01**: The app has every state of `.spec/01-design.md` §9: first use (explains why full storage access is needed — atomic `rename` in the Syncthing folder — opens the system screen to grant it, lets the user choose the `.md`), loading (discreet indicator, previous version kept), empty (per screen; "+" access in Pendientes), empty by filter (message and remove-filter action), no permission (grant button), file not found (choose another or a recent), read/write error (message and retry), read-only (non-UTF-8: permanent message, write actions disabled), write conflict (non-blocking `Banner` with "Ver qué pasó"), `.sync-conflict` detected (`Banner` with the name), wrong format (`MalformedBadge` and "Hay N problemas de formato" `Banner`). Built in Phase 4, glass styling included (04-CONTEXT D-01); Phase 8 verifies it against `.spec/01-design.md` §11. — `.spec/01-design.md` §9; `.spec/04-file-sync.md` §3.1, §4, §6; `.spec/03-markdown-format.md` §3.9; ADR-083, ADR-100
- [x] **SC-03**: An edit made in nvim and synced by Syncthing appears in the app on opening it, or immediately if it is open (screen and scroll kept where possible). — `.spec/00-overview.md` §5; `.spec/04-file-sync.md` §3.7, §7
- [x] **SC-04**: The app generates no `.sync-conflict` files attributable to it (writes are atomic and verified); if any `.sync-conflict` of the active file appears, the app warns the user. — `.spec/00-overview.md` §5; `.spec/04-file-sync.md` §3.8, §7

### Inner Screen

- [x] **LAY-04**: Inner screen (open): two panels with a fixed 1/3 (left) and 2/3 (right) proportion, not resizable. Left panel: (1) Screens (same as the menu, with "✓ hecho hoy" on the ritual when due), (2) Tags (tapping one applies that tag's filter), (3) Dates (one dimmed month calendar; days with entries are ringed by a glowing circle, the arrows move only between months with entries, tapping a ringed day shows only that day's entries; ADR-208), (4) Recent files (shown by file name, with the parent folder when names repeat; tapping one switches the active file; ADR-209). Right panel: the content of the selection; Settings open in the right panel. The rail (Pantallas, Filtrar, Configuración) sits in the left panel at the screen-edge bottom corner and "+" stays in the right panel, with the same behavior (ADR-211). If the left-panel selection stops existing (tag or day removed externally) the app returns to Pendientes without filter. — `.spec/14-foldable-layout.md` §3.4, §6, §7; `.spec/15-settings.md` §3; `.spec/09-tags.md` §2; ADR-064, ADR-091
- [x] **LAY-05**: On opening or closing the Z Fold the current screen, scroll position, selection, active filter and open sheets are kept; closing returns to the one-panel layout with the content that was in the right panel; opening or closing mid-swipe cancels the gesture without writing; multi-window and split screen follow window size, not device; UI state survives configuration changes. — `.spec/14-foldable-layout.md` §3.5, §6, §7; `.spec/02-architecture.md` §8; ADR-025
- [x] **LAY-06**: Left-handed mode (a setting): on the outer screen "+", the rail and the side from which the screens menu opens move to the left; on the inner screen the panels mirror (navigation panel on the right) and the rail goes with the navigation panel to the right while "+" sits at the bottom left of the content pane (ADR-188, ADR-211); the ritual's migrate and cancel buttons move to the left thumb zone. — `.spec/14-foldable-layout.md` §3.6, §7; `.spec/15-settings.md`; `.spec/10-migration-ritual.md` §3 "Flujo: ritual"; ADR-024
- [x] **SC-06**: On opening or closing the Z Fold, screen, scroll and selection are kept. — `.spec/00-overview.md` §5; `.spec/14-foldable-layout.md` §3.5
- [x] **SC-07**: The main outer-screen actions ("+", rail with screens, filter and settings, ritual migrate/cancel) are within thumb reach for both the right and the left thumb. — `.spec/00-overview.md` §5; `.spec/14-foldable-layout.md` §3.1, §3.6

### Navigation (Phase 5.1)

One requirement per acceptance criterion of `.spec/17-navigation.md` §7, in the order they appear there (NAV-n = §7 bullet n). Since ADR-247 added four criteria (§7 bullets 20 to 23), NAV-20 to NAV-27 are §7 bullets 24 to 31. Proposed in `05.1-RESEARCH.md`; criteria 2, 9, 18, 23 and 26 carry the user's answers of 2026-12-08 (ADR-232). NAV-28 has no criterion of its own: it gathers ADR-234, which §7 states inside criteria 1 and 23.

- [x] **NAV-01**: Outer screen (one pane): one vertical glass capsule with Pendientes, Notas, Terminadas and Más, without the ≡ button; Filtros and Configuración are separate 52 dp glass circles at the top end, under the title, with a visible gap; the "+" is separate, below the capsule; the capsule and the circles are 18 dp from the edge, on the axis of the "+". — `.spec/17-navigation.md` §3.2, §7; ADR-222, ADR-234 — Changed by ADR-250 (b): the circles sit at the very top, level with the title, not under it (`.spec/17-navigation.md` §3.2, §7 criterion 1).
- [x] **NAV-02**: In a one-pane window too short for the top circles and the bottom stack to fit without overlapping, the Configuración and Filtros circles sit just above the capsule, in the same column with the same gaps; at a normal height they stay at the top; if even the stacked column cannot fit (below about 470 dp tall), the two circles hide, only the capsule and "+" show, and they reappear when the window grows. — `.spec/17-navigation.md` §3.2, §6, §7; ADR-231, ADR-232
- [x] **NAV-03**: The filter button is named "Filtros" and the active-filter indicator sits on the Filtros circle (and, on two panes, on the sidebar "Filtros" header). — `.spec/17-navigation.md` §3.2, §3.3, §7; ADR-174, ADR-222
- [x] **NAV-04**: A tap on a segment changes the section and the pill slides to it with `spring.snappy`, never disappearing and reappearing. — `.spec/17-navigation.md` §3.2, §4.3, §7; ADR-227
- [x] **NAV-05**: A vertical drag on the capsule moves the pill with the finger and, on release, selects the nearest segment's section; releasing over "Más" opens the "Más" popover; a horizontal swipe on a row still migrates or cancels. — `.spec/17-navigation.md` §3.2, §7; ADR-222
- [x] **NAV-06**: The pill stretches along its direction of travel while moving and returns to its shape on arrival; with reduce motion it does not stretch. — `.spec/17-navigation.md` §4.3, §7; ADR-227
- [x] **NAV-07**: On a section change the list slides vertically: going to a section lower in the form shown, the new list enters from below, and the reverse; on two panes the sidebar does not move. — `.spec/17-navigation.md` §3.2, §4.3, §7; ADR-227, ADR-230 (R-4)
- [x] **NAV-08**: Going to or from a non-section screen (day view, Settings or any other) does not slide the list: the content cross-fades with `motion.fade` (180 ms), except opening Settings, a day or (one pane) the ritual from its control and going back, which is the morph of spec 18. — `.spec/17-navigation.md` §4.3, §7; ADR-231, ADR-235, ADR-236
- [x] **NAV-09**: "Más" opens a glass popover, born from its segment (spec 18), with Migradas, Canceladas and Ritual de migración; choosing an option opens it and closes the popover; while open there is a scrim and a tap outside only closes it without reaching the list; back closes it; with one of those sections active the pill is on "Más" and the segment shows its icon (on one pane checked with Migradas and Canceladas; the Ritual case by a unit test of the section-to-slot mapping; on two panes the Ritual row carries the pill). — `.spec/17-navigation.md` §3.2, §7; ADR-223, ADR-230 (R-8), ADR-232
- [x] **NAV-10**: With no active section (day view; Settings open on two panes) no pill is shown. — `.spec/17-navigation.md` §3.5, §7
- [x] **NAV-11**: The screens menu (`ScreensMenu`) and the rail (`ActionRail`) exist in neither pane layout. — `.spec/17-navigation.md` §3.1, §7; ADR-222, ADR-223, ADR-224
- [x] **NAV-12**: Inner screen (two panes): no capsule and no Filtros/Configuración circles; the sidebar is a floating glass panel with a margin and rounded corners and nothing is drawn over it. — `.spec/17-navigation.md` §3.3, §7; ADR-224
- [x] **NAV-13**: In the sidebar the active "Pantallas" row carries the pill (neutral selection glass), which slides between rows on a section change; no fixed accent bar remains on those rows; the rows keep today's order; the shown day in "Fechas" and the active file in "Archivos recientes" keep their marker (ADR-203). — `.spec/17-navigation.md` §3.1, §3.3, §7; ADR-224
- [x] **NAV-14**: The gear to the right of the "Pantallas" title, fixed in the header (it does not scroll with the pane's list), opens Settings in the right pane. — `.spec/17-navigation.md` §3.3, §7; ADR-224, ADR-230 (R-3)
- [x] **NAV-15**: "Filtros" in the Tags block expands inline include/exclude, Y/O and group-by-tag above the chips; each change applies at once and the resulting filter is the same the outer screen's filter would give; it expands and collapses with a short animation (spec 18). — `.spec/17-navigation.md` §3.3, §7; ADR-224, ADR-230 (R-7), ADR-235
- [x] **NAV-16**: Outer screen: the capsule, the circles and the "+" hide on scrolling down and return on scrolling up or when scrolling stops. Inner screen: the "+" does so with the content list and the sidebar never hides. — `.spec/17-navigation.md` §3.4, §7; ADR-225
- [x] **NAV-17**: Left-handed mode: on the outer screen the capsule, the circles and the "+" go left and "Más" opens to the right; on the inner screen the sidebar goes right and the "+" bottom left of the content. — `.spec/17-navigation.md` §3.7, §7; ADR-226
- [x] **NAV-18**: Folding or unfolding keeps the active section with the pill already on it; the old form cross-fades into the new with `motion.fade`, or switches with no animation when the activity recreation prevents it (today the switch is instant, ADR-232); going to one pane the "Más" popover is closed; scroll, selection, filter and open sheets are kept (continuity tests stay green). — `.spec/17-navigation.md` §3.5, §6, §7; ADR-206, ADR-214, ADR-228, ADR-232
- [x] **NAV-19**: Every segment, circle and option has a spoken label and a touch target of at least 48 dp; TalkBack reads the active segment or row as selected. — `.spec/17-navigation.md` §4.5, §7; ADR-180
- [x] **NAV-20**: Every bubble, the "Más" popover and the sidebar use the `GlassBackend` glass with its no-blur fallback, the rim with the top highlight and the `glass.shadow`; `glass.blur.rail` on the bubbles and the popover and `glass.blur.sheet` on the sidebar; cards and calendar carry no glass. — `.spec/17-navigation.md` §4.2, §7; ADR-227, ADR-229 — The `glass.shadow` value is 12 dp, chosen on the Fold (ADR-253).
- [x] **NAV-21**: Pressing a segment, a circle, the "+" or a "Más" option scales to `press.scale.control` (0.92) with `spring.press` and a subtle brighten; the rest of the app stays at `press.scale` (0.96). — `.spec/17-navigation.md` §4.3, §7; ADR-229
- [x] **NAV-22**: No new dependency is added (the icons are project vectors). — `.spec/17-navigation.md` §4.2, §7; D13
- [x] **NAV-23**: The list reserves no empty column: only a uniform 76 dp end inset on the text of every one-pane row and on every other list item except the title (active-filter chip row with "Quitar filtro", group headers, "Ver todas", empty states), never on their background or swipe, plus a bottom padding that clears the "+"; left-handed, the inset goes on the start and shifts the whole row content, the "Marcar como hecha" circle included. — `.spec/17-navigation.md` §3.6, §7; ADR-225, ADR-230 (R-5), ADR-232, ADR-233, ADR-234 — Changed by ADR-249 (a) and ADR-250 (a): on one pane the whole list ends before the 82 dp column of the controls, nothing of it passes under them and the row text has no inset of its own; the list starts right under the title; left-handed the 82 dp go on the start (`.spec/17-navigation.md` §3.6, §7 criterion 27).
- [x] **NAV-24**: Filters, settings, creation and swipes work as before; no navigation action writes to the file (the integrity tests stay green). — `.spec/17-navigation.md` §3.8, §7; `.spec/03-markdown-format.md`; `.spec/04-file-sync.md`
- [x] **NAV-25**: G-05-1: `InnerScreenInstrumentedTest` passes 5 of 5 on the Fold, including `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine`. — `.spec/17-navigation.md` §3.9, §7; ADR-220
- [x] **NAV-26**: ADR-221: after any fix from the list is discarded ("Corregir todo", a heading fix, "Pasar a nivel superior" or "Hacer subtarea de la anterior"), the "Problemas de formato" list is closed and the notice with "Ver qué pasó" can be tapped (with a test); "aún no implementado" is then removed from specs 03 §3.9 and 14. — `.spec/17-navigation.md` §3.9, §7; `.spec/03-markdown-format.md` §3.9; `.spec/14-foldable-layout.md` §6; ADR-221, ADR-232
- [x] **NAV-27**: Frames are re-measured on the Fold with the 05-09 method (`measure-frames.sh`); a result more than 1 ms worse (mean p90) than the version before the change, measured in the same session (ADR-237), is reported to the user and not silently accepted. — `.spec/17-navigation.md` §7; ADR-218, ADR-220, ADR-227, ADR-237
- [x] **NAV-28**: One pane: the capsule and the Configuración and Filtros circles sit 18 dp from the thumb-side edge (mirrored when left-handed), so their axis matches the "+" one, 44 dp from the edge; the list inset is 76 dp, on the same items and side as NAV-23. — `.spec/17-navigation.md` §3.2, §3.6, §3.7, §7; ADR-234 — Changed by ADR-250 (a): the 76 dp list inset gives way to the 82 dp column of NAV-23; the 18 dp and the shared axis with the "+" stay (`.spec/17-navigation.md` §3.2, §3.6).

### Morph Transitions (Phase 5.1)

One requirement per acceptance criterion of `.spec/18-morph-transitions.md` §7, in the order they appear there (MORPH-n = §7 criterion n).

- [x] **MORPH-01**: Every opening of rows 1 to 13 of spec 18 §3.4 (row 14 is inline: MORPH-17) opens its destination with the morph of its kind; none keeps today's slide from the bottom or its appearance with no animation. — `.spec/18-morph-transitions.md` §3.4, §7; ADR-235
- [x] **MORPH-02**: On opening, origin and destination are one surface: the origin is not seen in its place while the destination is open, and nothing around it moves. — `.spec/18-morph-transitions.md` §3.1, §7; ADR-235
- [x] **MORPH-03**: On closing, the destination shrinks to the origin in its current position. — `.spec/18-morph-transitions.md` §3.1, §7; ADR-235
- [x] **MORPH-04**: Anchored: the "Más" popover and the Filtros popover grow from their origin, pivoting on its center, towards the free space; their options appear staggered by 25 ms. — `.spec/18-morph-transitions.md` §3.2, §4.3, §7; ADR-236
- [x] **MORPH-05**: On one pane Filtros is a popover anchored to its circle that grows down and towards the content side, mirrored when left-handed, at most 320 dp wide and scrolling inside; the resulting filter is the same the sheet gave. — `.spec/18-morph-transitions.md` §3.4, §7; ADR-235, ADR-236
- [x] **MORPH-06**: Panel: its content fades in starting at 50% of the expansion, not at the start. — `.spec/18-morph-transitions.md` §3.2, §4.3, §7; ADR-236
- [x] **MORPH-07**: "+": the button expands into the composer and its icon rotates about 45° and fades; on closing it is the "+" again. — `.spec/18-morph-transitions.md` §3.4, §7; ADR-235
- [x] **MORPH-08**: Full screen: Settings, the day view and, on one pane, the ritual expand from their origin to fill the screen (on two panes the content pane, with the sidebar in view) and their corners become the screen's; on going back they shrink to the origin (the ritual to the "Más" segment). On two panes the ritual keeps the slide. — `.spec/18-morph-transitions.md` §3.2, §3.4, §7; ADR-235, ADR-236
- [x] **MORPH-09**: A day of the "Fechas" calendar opens that day's view with the full-screen morph from that day. — `.spec/18-morph-transitions.md` §3.4, §7; ADR-235
- [x] **MORPH-10**: Tapping a card's text turns it into the edit panel; the title and the tag chips travel to their place in the panel, and the circle and the date fade; the panel's content is today's. — `.spec/18-morph-transitions.md` §3.3, §7; ADR-235, ADR-236
- [x] **MORPH-11**: While the edit panel is open the card's gap is kept and the list does not reflow. — `.spec/18-morph-transitions.md` §3.3, §7; ADR-235
- [x] **MORPH-12**: The edit panel is docked at the bottom with the keyboard below (on two panes, over the right pane and at its width). — `.spec/18-morph-transitions.md` §3.3, §7; ADR-194, ADR-235
- [x] **MORPH-13**: On closing the edit with the card visible the panel shrinks to the card; if it is no longer visible or left the section, it closes with a fade and short scale and then the row leaves the list. — `.spec/18-morph-transitions.md` §3.3, §7; ADR-235
- [x] **MORPH-14**: Tapping a card's circle marks or unmarks and does not open the panel. — `.spec/18-morph-transitions.md` §3.3, §7; ADR-235
- [x] **MORPH-15**: The fixes and the "Corregir todo" confirmation are born from the button that opens them inside the format list; back closes the upper one first. — `.spec/18-morph-transitions.md` §3.6, §7; ADR-235
- [x] **MORPH-16**: Sections (capsule, "Pantallas", Migradas and Canceladas from "Más", "Ver todas") still change with the vertical slide of spec 17 §4.3. — `.spec/18-morph-transitions.md` §2, §7; ADR-227, ADR-235
- [x] **MORPH-17**: The sidebar "Filtros" still expands inline, with a short animation on expanding and collapsing and no scrim. — `.spec/18-morph-transitions.md` §3.4, §4.3, §7; ADR-235, ADR-236
- [x] **MORPH-18**: Every transition uses springs, no linear curves: `spring.morph.open` on opening (about 350–450 ms, light bounce) and `spring.morph.close` on closing (about 250–300 ms). — `.spec/18-morph-transitions.md` §4.3, §7; `.spec/01-design.md` §8; ADR-236
- [x] **MORPH-19**: While something is open there is a dimmed scrim, with no blur, which leaves together with the close. — `.spec/18-morph-transitions.md` §4.2, §7; ADR-235, ADR-238
- [x] **MORPH-20**: The surface keeps the glass during the whole flight, and the edit panel ends as glass. — `.spec/18-morph-transitions.md` §4.2, §7; ADR-236 — Changed by ADR-244: a full-screen destination flies with no blur, with the glass tint and rim over an opaque backdrop (`.spec/18-morph-transitions.md` §4.2, §7 criterion 20).
- [x] **MORPH-21**: With the predictive back gesture the open surface shrinks towards its origin following the finger; on release it completes or reverts; with reduce motion nothing moves until release. — `.spec/18-morph-transitions.md` §3.5, §7; ADR-235, ADR-236
- [x] **MORPH-22**: A tap halfway through opening or closing reverses the transition from where it is, with no jumps. — `.spec/18-morph-transitions.md` §3.5, §7; ADR-235
- [x] **MORPH-23**: With reduce motion, every opening and closing is a `motion.fade.reduced` (150 ms) fade. — `.spec/18-morph-transitions.md` §4.3, §7; ADR-235
- [x] **MORPH-24**: Spoken titles, focus and TalkBack reading are today's; the sidebar stays inert under a sheet or "Ver qué pasó". — `.spec/18-morph-transitions.md` §4.4, §7; ADR-180, ADR-204
- [x] **MORPH-25**: There is a single component or mechanism for every transition; no screen has its own opening animation, and a new origin is connected with one line. — `.spec/18-morph-transitions.md` §4.1, §7; ADR-235
- [x] **MORPH-26**: Folding or unfolding halfway through a transition leaves the surface in its final state and keeps its content (continuity tests stay green). — `.spec/18-morph-transitions.md` §6, §7; ADR-232
- [x] **MORPH-27**: No transition changes the logic or writes to the file (the integrity tests stay green). — `.spec/18-morph-transitions.md` §3.7, §7; `.spec/03-markdown-format.md`; `.spec/04-file-sync.md`; ADR-235
- [x] **MORPH-28**: Before any morph is built the list-scroll cost is measured on the Fold, and afterwards the frames of the flight, with `measure-frames.sh`; a result more than 1 ms worse (mean p90) than the version before the change, measured in the same session (ADR-237), is reported to the user before the flight's material is changed. — `.spec/18-morph-transitions.md` §4.5, §7; ADR-236, ADR-237

### Edit Panel (Phase 5.1)

- [x] **PANEL-01**: Panel order: title, "Tags" field, one tag row, action buttons in two columns, footer with "Borrar" left and "Guardar cambios" right with extra space above; the loose chips and the vertical suggestion list are gone. Saving and adding children are unchanged. — `.spec/06-task-actions.md` §3.4.1; ADR-239 — Changed by ADR-251 (c): "Añadir subtarea" and "Añadir subnota" now save the panel's changes first, as "Convertir" does (`.spec/06-task-actions.md` §3.4.1).
- [x] **PANEL-02**: The tag row is one horizontally scrolling line that never wraps: assigned tags first (solid, "×" removes), then available ones (dimmer, "+" assigns), each filled with its tag color and with readable dark or light text; a change of state animates and the row reorders. — `.spec/06-task-actions.md` §3.4.1; `.spec/01-design.md` §7.2; ADR-239
- [x] **PANEL-03**: Typing in "Tags" filters the row; when nothing matches and the name is valid, "+ Crear «texto»" creates and assigns it. Space, Enter and the on-screen keyboard's "Listo" (which also hides the keyboard) create it too; an invalid name offers no "+ Crear" and shows the ADR-160 error when the user tries to commit it. Text left uncommitted in the field, valid or not, is not a tag: it is dropped without a warning and does not block saving, creating or converting. — `.spec/06-task-actions.md` §3.4.1; `.spec/07-create-entries.md` §3, §4; ADR-239, ADR-160, ADR-243
- [x] **PANEL-04**: Action buttons are tonal pills about 52 dp high, fully rounded, slightly lighter than the panel with the glass rim, icon on the left; they and the footer buttons press with `press.scale`. Icons are drawn in the project; no new dependency. — `.spec/01-design.md` §7.2; ADR-239
- [x] **PANEL-05**: The create composer and the child composer use the same tag row; the first keeps its Tarea/Nota switch; neither shows "Borrar" nor the actions. A malformed entry offers only its fixes, in the new button style. — `.spec/07-create-entries.md` §4; `.spec/06-task-actions.md` §3.4; ADR-239 — Changed by ADR-252: the create composer has the Tarea / Nota segmented selector instead of the switch; the child composer has none (`.spec/07-create-entries.md` §4.1).
- [x] **PANEL-06**: A pending task, at any level, offers "Convertir en nota"; done, migrated, cancelled, unknown-state and malformed ones do not. With nothing else changed it only removes the checkbox of that line; children, tags, date and every other line stay byte for byte. — `.spec/03-markdown-format.md` §3.11; `.spec/06-task-actions.md` §3.4.2; ADR-240
- [x] **PANEL-07**: Converting, both ways, also saves the unsaved text and tags in the same write; it is disabled whenever "Guardar cambios" would be; a result that would be read differently (text starting with `[x] `) writes nothing and the panel stays open with what was typed. — `.spec/03-markdown-format.md` §3.11; `.spec/06-task-actions.md` §3.4.2; ADR-240
- [x] **PANEL-08**: After converting, both ways, the panel closes, the row leaves the list with its exit animation if it no longer belongs there, and a notice offers "Deshacer", which restores exactly the previous line. — `.spec/06-task-actions.md` §3.4.2, §3.5; ADR-240
- [x] **PANEL-09**: "Borrar" asks for confirmation in a panel born from the button, stacked over the edit panel, that says how many children are deleted too; cancelling returns with nothing lost; confirming deletes and still offers "Deshacer". — `.spec/06-task-actions.md` §3.4.3; `.spec/18-morph-transitions.md` §3.4, §3.6; ADR-241
- [x] **PANEL-10**: The card's tag chips travel to the assigned pills of the panel; those outside the visible part of the row fade instead. — `.spec/18-morph-transitions.md` §3.3; ADR-239

### Widget

- [x] **WID-01**: A Jetpack Glance widget, minimum 2x2 and resizable to larger sizes, lists the first-level pending tasks (no subtasks), most recent first, at most 5, with scroll if they do not fit. Solid background in the app's panel colour (ADR-258; formerly translucent without blur), rounded corners, light or dark theme per the app setting; layout adapts to size from 2x2; no widget configuration for now. — `.spec/12-widget.md` §2, §3, §4, §7; ADR-002, ADR-022, ADR-061, ADR-095. Complete (2026-12-14): spec 12 §7's row-content criterion (tags, the subtask counter, «+N más») was accepted by the user on the JVM tests (ADR-262); the counter and «+N más» were then seen on the Fold on 2026-12-15, the tags not.
- [x] **WID-02**: The widget's checkbox marks the task done without opening the app (same use case as tap on the circle) and the task disappears immediately; if the verified pipeline discards the write the task reappears. A button creates a quick entry by opening the app on the composer. Tapping a task (outside the checkbox) opens Pendientes scrolled to it with a brief highlight. With no permission or file the widget shows a message and tapping opens initial setup; with no pending tasks it shows an empty state with the add button. — `.spec/12-widget.md` §3 "marcar / entrada rápida / abrir una tarea", §6, §7; `.spec/01-design.md` §8 (highlight); ADR-061, ADR-095
- [x] **WID-03**: The widget updates after any write by the app, widget, tile or "Compartir", on opening or returning to the app, on switching the active file, and on external changes detected while the app is open; with the app closed the file is not watched and the widget may show the last known state. — `.spec/12-widget.md` §3 "Actualización", §7; `.spec/04-file-sync.md` §3.7; ADR-062

### Quick Entry

- [ ] **QE-01**: A Quick Settings tile opens the app directly on the `EntryComposer` (on task). dotmark appears as a "Compartir" target for text and links (not images) and always opens the composer, on task, with the shared content pre-filled as is; a separate title sent by the source app is not included (the user writes the title). The user edits, chooses task or note and tags and confirms; the entry is inserted under today with the correct format; multi-line shared text is joined into one line; a write failure shows an error and the composer keeps the text. Works on the outer and inner screens. — `.spec/11-quick-entry.md` §3, §6, §7; ADR-060, ADR-094
- [ ] **QE-02**: With no configured file or permission the composer is not opened; a message leads to the initial setup and nothing is written or saved from the shared text. — `.spec/11-quick-entry.md` §3 "Sin archivo configurado", §7; ADR-060
- [ ] **SC-05**: Creating from the widget, the tile or "Compartir" inserts the entry under today with the correct format. — `.spec/00-overview.md` §5; `.spec/11-quick-entry.md` §7; `.spec/12-widget.md` §3

### Notifications

- [ ] **NOT-01**: Three daily notifications, always sent (even with no pending tasks or after the ritual) with generic text and without reading the file: morning "Ritual de migración" at 9:00 (opens the ritual), afternoon "Revisión de la tarde" at 14:00 (opens Pendientes), night "Revisión de la noche" at 19:00 (opens Pendientes). Times are configurable and each can be disabled. Standard Android notifications with the app icon and accent; texts as in the spec (agent-proposed, ADR-096). — `.spec/13-notifications.md` §2, §3, §7; ADR-020, ADR-063, ADR-096
- [ ] **NOT-02**: Notifications use inexact daily alarms (minutes of margin accepted, no exact-alarm permission), are rescheduled when the user changes a time or activation in settings, after a device reboot and after the app is updated. The `POST_NOTIFICATIONS` permission is requested on Android 13+; if denied the app still works and settings indicate they are off, with access to grant it. — `.spec/13-notifications.md` §3 "Programación", §6, §7; `.spec/15-settings.md` §3; ADR-096

### DeX, Mouse and Keyboard

- [ ] **DEX-01**: Full Samsung DeX support with resizable windows (layout by window size). Mouse: visible hover on rows and buttons; right-click on an entry opens a `ContextMenu` with mark/unmark, migrate, cancel, edit, add child and delete; dragging a row horizontally with the mouse imitates swipe (right migrates, left cancels) with the same threshold and animation; the mouse wheel scrolls (and hides/shows the rail). — `.spec/16-dex-keyboard.md` §3.1, §7; ADR-026, ADR-075
- [ ] **DEX-02**: Keyboard navigation with visible focus (`focus` role, Lavender) and the approved shortcut table: down/up `j`/`k` or arrows; start/end `gg`/`G` or Home/End; mark/unmark `x` or Space; migrate `>` or Ctrl+Right; cancel `-` or Ctrl+Left; edit `i` or Enter / Enter or F2; new entry `o` or Ctrl+N; new child of selected `O` or Ctrl+Shift+N; delete `dd` or Del; undo `u` or Ctrl+Z; filter `/` or Ctrl+F; screens menu `m` or Ctrl+M; settings `,` or Ctrl+,; close sheet or menu Esc; shortcut help `?` or Ctrl+/ (a help dialog exists). Single-letter shortcuts work only with focus on the list, never while typing in a text field; in the composer Enter confirms and Esc cancels. The whole app is navigable by keyboard. — `.spec/16-dex-keyboard.md` §3.2, §7; ADR-075, ADR-099
- [ ] **DEX-03**: Several dotmark windows can be open in DeX; all share the same active file and the same repository, so a change in one is reflected in the others and switching file in one switches it in all; two windows editing the same entry go through the verified pipeline; resizing with an open sheet keeps the sheet. — `.spec/16-dex-keyboard.md` §3.3, §6, §7; ADR-099

### Frosted Glass and Visual Polish

- [ ] **DSGN-01**: Real blur in the app (Android 12+) behind the interchangeable `GlassBackend` abstraction with Haze and native (`Modifier.blur`/`RenderEffect`) implementations; switching between them touches a single point in the code and no screen. The widget keeps a translucent background without blur (for the widget, replaced by a solid background in ADR-258). — `.spec/01-design.md` §3, §11; `.spec/02-architecture.md` §9; ADR-022, ADR-076
- [ ] **DSGN-02**: `GlassSurface` (blurred background + translucent tint of the theme surface + subtle border/highlight + rounded corners, with legible contrast) is applied to the rail, "+", screens menu, sheets (composer, edit, filter), context menus, notices and the inner screen's left panel, using the tokens approved in Phase 1. — `.spec/01-design.md` §3.1, §7, §11; ADR-022, ADR-068
- [ ] **DSGN-03**: Color roles follow the §4.2 table (dark) and §4.3 (light: light backgrounds, Mocha accents used as fills with dark content, never as thin text on light); accent configurable (Mauve default); system typography with the approved scale; original date in Subtext0 and smaller, recent done in Overlay1 and struck through; migrated shows the arrow, unknown the generic icon; touch targets of at least 48dp; spacing and radii from the approved tokens. — `.spec/01-design.md` §4–§6, §11; ADR-023, ADR-066, ADR-067
- [ ] **DSGN-04**: Animations and haptics follow the table of `.spec/01-design.md` §8 with the approved spring tokens (mark/unmark, swipe, migrate, new entry, sheets and menus from their origin, bouncy rail, screen transitions, fold/unfold without jumps, animated external reload without flicker, ritual card transition, highlight flash, undo), and the system's reduce-animations preference is respected. — `.spec/01-design.md` §8, §11; ADR-065, ADR-069

## v2 Requirements

None. The specs define a single release scope. Items that the specs mark as "may be reconsidered later" (in-line dates, ADR-014; more actions beyond migrate/cancel/done, ADR-029) are listed under Out of Scope rather than as v2 requirements, because no spec defines them.

## Out of Scope

Explicitly excluded (source: `.spec/00-overview.md` §2 "No incluye (no-objetivos)" and the ADRs cited). Carried in intel as `REQ-overview-non-goals`.

| Feature | Reason |
|---------|--------|
| iOS, web or desktop app | Android only, minimum Android 12 (ADR-004, ADR-005) |
| Backend, accounts, own sync | The file plus Syncthing is the data layer (ADR-006) |
| In-line dates or metadata (`📅 …`) | Not needed now; may be reconsidered (ADR-014) |
| Scheduling ("agendar") tasks | Migrate, cancel and done are enough (ADR-029) |
| Per-task reminders | Three generic daily notifications only (ADR-063) |
| Creating entries on dates other than today | Use migrate to move forward (ADR-017) |
| Tabletop mode | Device does not support it (ADR-025) |
| `==SECCION==` as a grouper | Replaced by `$TAG:` tags; lines preserved, not shown (ADR-013) |
| Relation with mdroid | Different app and purpose (ADR-007) |
| Combined multi-file view | One active file at a time (ADR-021) |
| Watching the file with the app closed | Widget updates on app open or after a write (ADR-062) |
| GitHub Actions CI | Local tests mandatory instead (ADR-079, ADR-100) |

## Traceability

Which phase delivers each requirement. Every requirement maps to exactly one phase. Phase N here = spec roadmap Fase N-1 (see `.planning/ROADMAP.md`).

| Requirement | Phase | Status |
|-------------|-------|--------|
| RSRCH-01 | Phase 1 | Complete |
| RSRCH-02 | Phase 1 | Complete |
| TEST-01 | Phase 2 | Complete |
| PARSE-01 | Phase 2 | Complete |
| PARSE-02 | Phase 2 | Complete |
| PARSE-03 | Phase 2 | Complete |
| PARSE-04 | Phase 2 | Complete |
| PARSE-05 | Phase 2 | Complete |
| PARSE-06 | Phase 2 | Complete |
| PARSE-07 | Phase 2 | Complete |
| SC-01 | Phase 2 | Complete |
| EDIT-01 | Phase 2 | Complete |
| EDIT-02 | Phase 2 | Complete |
| EDIT-03 | Phase 2 | Complete |
| EDIT-04 | Phase 2 | Complete |
| EDIT-05 | Phase 2 | Complete |
| INS-01 | Phase 3 | Complete |
| INS-02 | Phase 3 | Complete |
| INS-03 | Phase 3 | Complete |
| INS-04 | Phase 3 | Complete |
| INS-05 | Phase 3 | Complete |
| SYNC-01 | Phase 3 | Complete |
| SYNC-02 | Phase 3 | Complete |
| SYNC-03 | Phase 3 | Complete |
| SYNC-04 | Phase 3 | Complete |
| SYNC-05 | Phase 3 | Complete |
| SYNC-06 | Phase 3 | Complete |
| ARCH-01 | Phase 3 | Complete |
| SC-02 | Phase 3 | Complete |
| ARCH-02 | Phase 4 | Complete |
| VIEW-01 | Phase 4 | Complete |
| VIEW-02 | Phase 4 | Complete |
| VIEW-03 | Phase 4 | Complete |
| ACT-01 | Phase 4 | Complete |
| ACT-02 | Phase 4 | Complete |
| ACT-03 | Phase 4 | Complete |
| ACT-04 | Phase 4 | Complete |
| ACT-05 | Phase 4 | Complete |
| CRE-01 | Phase 4 | Complete |
| CRE-02 | Phase 4 | Complete |
| CRE-03 | Phase 4 | Complete |
| NOTE-01 | Phase 4 | Complete |
| NOTE-02 | Phase 4 | Complete |
| NOTE-03 | Phase 4 | Complete |
| TAG-01 | Phase 4 | Complete |
| TAG-02 | Phase 4 | Complete |
| TAG-03 | Phase 4 | Complete |
| RIT-01 | Phase 4 | Complete |
| RIT-02 | Phase 4 | Complete |
| LAY-01 | Phase 4 | Complete |
| LAY-02 | Phase 4 | Complete |
| LAY-03 | Phase 4 | Complete |
| SET-01 | Phase 4 | Complete |
| SET-02 | Phase 4 | Complete |
| STATE-01 | Phase 4 | Complete |
| SC-03 | Phase 4 | Complete |
| SC-04 | Phase 4 | Complete |
| LAY-04 | Phase 5 | Complete |
| LAY-05 | Phase 5 | Complete |
| LAY-06 | Phase 5 | Complete |
| SC-06 | Phase 5 | Complete |
| SC-07 | Phase 5 | Complete |
| NAV-01 | Phase 05.1 | Complete (ADR-250) |
| NAV-02 | Phase 05.1 | Complete |
| NAV-03 | Phase 05.1 | Complete |
| NAV-04 | Phase 05.1 | Complete |
| NAV-05 | Phase 05.1 | Complete |
| NAV-06 | Phase 05.1 | Complete |
| NAV-07 | Phase 05.1 | Complete |
| NAV-08 | Phase 05.1 | Complete |
| NAV-09 | Phase 05.1 | Complete |
| NAV-10 | Phase 05.1 | Complete |
| NAV-11 | Phase 05.1 | Complete |
| NAV-12 | Phase 05.1 | Complete |
| NAV-13 | Phase 05.1 | Complete |
| NAV-14 | Phase 05.1 | Complete |
| NAV-15 | Phase 05.1 | Complete |
| NAV-16 | Phase 05.1 | Complete |
| NAV-17 | Phase 05.1 | Complete |
| NAV-18 | Phase 05.1 | Complete |
| NAV-19 | Phase 05.1 | Complete |
| NAV-20 | Phase 05.1 | Complete |
| NAV-21 | Phase 05.1 | Complete |
| NAV-22 | Phase 05.1 | Complete |
| NAV-23 | Phase 05.1 | Complete (ADR-249 and ADR-250) |
| NAV-24 | Phase 05.1 | Complete |
| NAV-25 | Phase 05.1 | Complete |
| NAV-26 | Phase 05.1 | Complete |
| NAV-27 | Phase 05.1 | Complete |
| NAV-28 | Phase 05.1 | Complete (ADR-250) |
| MORPH-01 | Phase 05.1 | Complete |
| MORPH-02 | Phase 05.1 | Complete |
| MORPH-03 | Phase 05.1 | Complete |
| MORPH-04 | Phase 05.1 | Complete |
| MORPH-05 | Phase 05.1 | Complete |
| MORPH-06 | Phase 05.1 | Complete |
| MORPH-07 | Phase 05.1 | Complete |
| MORPH-08 | Phase 05.1 | Complete |
| MORPH-09 | Phase 05.1 | Complete |
| MORPH-10 | Phase 05.1 | Complete |
| MORPH-11 | Phase 05.1 | Complete |
| MORPH-12 | Phase 05.1 | Complete |
| MORPH-13 | Phase 05.1 | Complete |
| MORPH-14 | Phase 05.1 | Complete |
| MORPH-15 | Phase 05.1 | Complete |
| MORPH-16 | Phase 05.1 | Complete |
| MORPH-17 | Phase 05.1 | Complete |
| MORPH-18 | Phase 05.1 | Complete |
| MORPH-19 | Phase 05.1 | Complete |
| MORPH-20 | Phase 05.1 | Complete (ADR-244) |
| MORPH-21 | Phase 05.1 | Complete |
| MORPH-22 | Phase 05.1 | Complete |
| MORPH-23 | Phase 05.1 | Complete |
| MORPH-24 | Phase 05.1 | Complete |
| MORPH-25 | Phase 05.1 | Complete |
| MORPH-26 | Phase 05.1 | Complete |
| MORPH-27 | Phase 05.1 | Complete |
| MORPH-28 | Phase 05.1 | Complete |
| PANEL-01 | Phase 05.1 | Complete (ADR-251) |
| PANEL-02 | Phase 05.1 | Complete |
| PANEL-03 | Phase 05.1 | Complete |
| PANEL-04 | Phase 05.1 | Complete |
| PANEL-05 | Phase 05.1 | Complete (ADR-252) |
| PANEL-06 | Phase 05.1 | Complete |
| PANEL-07 | Phase 05.1 | Complete |
| PANEL-08 | Phase 05.1 | Complete |
| PANEL-09 | Phase 05.1 | Complete |
| PANEL-10 | Phase 05.1 | Complete |
| WID-01 | Phase 6 | Complete |
| WID-02 | Phase 6 | Complete |
| WID-03 | Phase 6 | Complete |
| QE-01 | Phase 7 | Pending |
| QE-02 | Phase 7 | Pending |
| NOT-01 | Phase 7 | Pending |
| NOT-02 | Phase 7 | Pending |
| DEX-01 | Phase 7 | Pending |
| DEX-02 | Phase 7 | Pending |
| DEX-03 | Phase 7 | Pending |
| SC-05 | Phase 7 | Pending |
| DSGN-01 | Phase 8 | Pending |
| DSGN-02 | Phase 8 | Pending |
| DSGN-03 | Phase 8 | Pending |
| DSGN-04 | Phase 8 | Pending |

**Coverage:**
- v1 requirements: 143 total
- Mapped to phases: 143
- Unmapped: 0 ✓
- Per phase: Phase 1 = 2, Phase 2 = 14, Phase 3 = 13, Phase 4 = 28, Phase 5 = 5, Phase 05.1 = 66, Phase 6 = 3, Phase 7 = 8, Phase 8 = 4

## Intel Crosswalk

Every requirement ID of `.planning/intel/requirements.md` (39) and the Notes screen of `.planning/intel/constraints.md` is accounted for. Spec-derived requirements with no PRD intel ID (RSRCH, TEST, PARSE, EDIT, INS, SYNC, ARCH, DSGN, STATE, NOTE) come from the SPEC-classified docs (01, 02, 03, 04, 08, testing) whose acceptance criteria are in `.planning/intel/constraints.md`.

| Intel ID | Realized as | Note |
|----------|-------------|------|
| REQ-overview-purpose | (context) | Product framing; lives in PROJECT.md "What This Is"; not a deliverable |
| REQ-overview-in-scope | (context) | Scope summary; decomposed into all requirements above |
| REQ-overview-non-goals | Out of Scope table | Non-goals have no acceptance criteria |
| REQ-overview-general-behavior | (context) | Seven-step behavior summary; detail is in the section requirements |
| REQ-overview-objectives | (context) | Objectives restated as PROJECT.md Core Value and Success Metric |
| REQ-overview-success-criteria | SC-01 to SC-07 | One requirement per acceptance bullet, each mapped to the phase that completes it |
| REQ-views-pending-home | VIEW-01 | Widget-origin highlight is WID-02 |
| REQ-views-state-screens | VIEW-02 | |
| REQ-views-edge-cases | VIEW-03 | |
| REQ-actions-tap-circle | ACT-01 | Writer side: EDIT-01, EDIT-02 |
| REQ-actions-swipe-migrate | ACT-02 | Writer side: INS-05 |
| REQ-actions-swipe-cancel | ACT-03 | Writer side: EDIT-01, EDIT-02 |
| REQ-actions-edit-delete | ACT-04 | Writer side: EDIT-03, EDIT-04 |
| REQ-actions-undo-feedback | ACT-05 | Writer side: EDIT-05; DeX context menu is DEX-01 |
| REQ-create-composer | CRE-01 | Insertion side: INS-01 to INS-03 |
| REQ-create-children | CRE-02 | Insertion side: INS-04 |
| REQ-create-text-rules | CRE-03 | |
| REQ-tags-syntax-display | TAG-01 | Parser side: PARSE-05 |
| REQ-tags-filter | TAG-02 | |
| REQ-tags-group-colors | TAG-03 | Inner-screen tag list is LAY-04 |
| REQ-ritual-queue-actions | RIT-01 | |
| REQ-ritual-exit-memory | RIT-02 | Notification entry point is NOT-01 |
| REQ-quick-tile-share | QE-01 | |
| REQ-quick-no-file | QE-02 | |
| REQ-widget-list | WID-01 | |
| REQ-widget-interactions | WID-02 | |
| REQ-widget-refresh | WID-03 | |
| REQ-notif-schedule | NOT-01 | |
| REQ-notif-scheduling-permissions | NOT-02 | |
| REQ-layout-outer | LAY-01 | |
| REQ-layout-screens-menu | LAY-02 | |
| REQ-layout-rail-scroll | LAY-03 | |
| REQ-layout-inner | LAY-04 | |
| REQ-layout-continuity-lefty | LAY-05 and LAY-06 | Split: continuity (§3.5) and left-handed mode (§3.6) |
| REQ-settings-options | SET-01 | |
| REQ-settings-behavior | SET-02 | |
| REQ-dex-mouse | DEX-01 | |
| REQ-dex-keyboard | DEX-02 | |
| REQ-dex-multiwindow | DEX-03 | |
| (constraints: Notes screen, spec 08) | NOTE-01 to NOTE-03 | Phase 4 per `.spec/roadmap.md` Fase 3 |

---
*Requirements defined: 2026-12-01*
*Last updated: 2026-12-14 — WID-01 complete (the row-content criterion accepted by the user on the JVM tests, ADR-262). Before, WID-02 and WID-03 complete (plan 06-09, the widget reviewed on the Fold, ADR-261 and ADR-262); WID-01 stays Pending until spec 12's row-content criterion is seen on the Fold. Before, 2026-12-12 — NAV-01..NAV-28, MORPH-01..MORPH-28 and PANEL-01..PANEL-10 complete (plan 05.1-15); the notes on NAV-01, NAV-23, NAV-28, MORPH-20, PANEL-01 and PANEL-05 cite the later ADRs that changed them. Before, 2026-12-09: NAV-28 (ADR-234) and MORPH-01..MORPH-28 (spec 18 §7, ADR-235, ADR-236) added for Phase 05.1; then PANEL-01..PANEL-10 (ADR-239 to ADR-241, ADR-243)*
