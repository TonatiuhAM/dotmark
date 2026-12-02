# Decisions (synthesized from .spec/decisions.md)

Source for all entries: `/home/tona/repos/dotmark/.spec/decisions.md` (classified ADR, confidence medium, `locked: false`, no per-ADR "Accepted" status field).

Notes for consumers:
- No ADR carries `locked: true` in its classification, so no LOCKED-vs-LOCKED contradiction is possible. ADR-102 records that the user approved all specs on 2026-12-01; the `status` field below reports `proposed` because the classifier did not mark any entry locked. Treat every non-superseded entry as the current, user-approved decision.
- Supersession and amendment chains are resolved in favour of the later entry (see INGEST-CONFLICTS.md, INFO section). A superseded or amended entry is kept for traceability and marked in `status`.
- `(agent-chosen)` in `status` means the source tags the decision "(agente)" (user answered "tu criterio" or equivalent); these may be revisited.
- Absent field = the source does not state it (for example, alternatives or rationale are not repeated here).

---

## ADR-001: Native app in Kotlin + Jetpack Compose
- source: .spec/decisions.md
- status: proposed
- decision: Kotlin with Jetpack Compose for the UI. Rejected: Flutter, React Native, Capacitor. Rationale: Android widgets are native (RemoteViews); another framework would need them written separately in Kotlin (two stacks); Kotlin/Compose are well documented, which helps AI-assisted coding.
- scope: language, UI framework

## ADR-002: Widgets with Jetpack Glance
- source: .spec/decisions.md
- status: proposed
- decision: Jetpack Glance. Rejected: hand-written RemoteViews. Rationale: interactive widgets (mark a task without opening the app) with Compose-like syntax.
- scope: widgets

## ADR-003: Foldable adaptation with Jetpack WindowManager
- source: .spec/decisions.md
- status: proposed
- decision: `WindowSizeClass` and device posture via WindowManager. Rationale: standard API to detect outer/inner display and adapt layout.
- scope: foldable layout detection

## ADR-004: Android 12 (API 31) minimum
- source: .spec/decisions.md
- status: proposed
- decision: minSdk 31. Rejected: older versions with simulated blur. Rationale: native blur (`RenderEffect`/`Modifier.blur`) needs Android 12+.
- scope: minimum platform version

## ADR-005: Android only, Galaxy Z Fold target
- source: .spec/decisions.md
- status: proposed
- decision: Android only, optimized for the Galaxy Z Fold (outer and inner display). Rejected: iOS, web, desktop. Rationale: user's device; focus on the passport-style foldable.
- scope: target platform

## ADR-006: No backend or accounts; the file is the only data source
- source: .spec/decisions.md
- status: proposed
- decision: No task database, server or login. The app reads and writes only the `.md`. Rationale: the file is also edited on the PC with nvim and synced with Syncthing.
- scope: data storage, architecture

## ADR-007: No relation to mdroid
- source: .spec/decisions.md
- status: proposed
- decision: dotmark shares no parser or library with mdroid. Rejected: a common Kotlin parser library. Rationale: mdroid is a different app (nvim-style markdown editing) with a different purpose.
- scope: code sharing, project boundaries

## ADR-008: Full storage access (not SAF)
- source: .spec/decisions.md
- status: proposed
- decision: Request full storage access (`MANAGE_EXTERNAL_STORAGE`). Rejected: Storage Access Framework (limited permissions). Rationale: enables atomic write via temp file + `rename` in the same directory, which SAF does not guarantee.
- scope: file access, permissions

## ADR-009: Change detection via FileObserver and reload on return to the app
- source: .spec/decisions.md
- status: proposed (amended by ADR-062: no watching with the app closed)
- decision: Use both mechanisms (FileObserver and reload when returning to the app). Rejected: only one of them. Rationale: external changes should show as soon as possible, including in the widget, near real time.
- scope: external change detection

## ADR-010: Line-based editing; never regenerate the file
- source: .spec/decisions.md
- status: proposed
- decision: The file is a list of lines. Only the action's lines are modified or inserted; everything else is copied byte for byte. Rejected: serializing the file from a data model. Rationale: regeneration deletes or alters non-task content (`==highlights==`, notes, emojis, tabs, leading/trailing spaces) and causes conflicts with nvim and Syncthing `.sync-conflict` files.
- scope: writer, file integrity

## ADR-011: Atomic write with prior verification
- source: .spec/decisions.md
- status: proposed
- decision: Every write goes to a temp file + rename. Before writing, the file is re-read and the target line verified unchanged. Rationale: avoid data loss and half-written files while Syncthing syncs. The source notes the open point of what to do if it changed ("do not write" vs "retry"); resolved by ADR-070.
- scope: write pipeline

## ADR-012: Bullet-journal states
- source: .spec/decisions.md
- status: proposed (extended by ADR-030, then ADR-081)
- decision: `[ ]` pending, `[x]` done, `[>]` migrated, `[-]` cancelled. Rationale: matches the BuJo the user already keeps in the file.
- scope: task states

## ADR-013: `$TAG:` tags instead of `==SECCION==`
- source: .spec/decisions.md
- status: proposed
- decision: Tags are written as a text prefix (`- [ ] $PSICO: …`, `- $NAVIDAD: …`). `==SECCION==` lines are no longer displayed or used as a grouper (but are preserved in the file). Rejected: `==SECCION==` as grouper; Obsidian-style `#tag`. Rationale: user decision; a simple prefix is easy to type in nvim and to parse.
- scope: tags, sections

## ADR-014: No in-line dates or metadata (for now)
- source: .spec/decisions.md
- status: proposed
- decision: Dates like `📅 2026-12-01` are not implemented in the line. Rationale: not needed now; may be reconsidered.
- scope: line format

## ADR-015: Date format `# AAAA` and `## DD.Mmm.Ddd`, no accents
- source: .spec/decisions.md
- status: proposed
- decision: Days `Lun Mar Mie Jue Vie Sab Dom`; months `Ene Feb Mar Abr May Jun Jul Ago Sep Oct Nov Dic`; most recent dates on top. Rejected: accented abbreviations (`Mié`, `Sáb`). Rationale: simpler typing.
- scope: date headings

## ADR-016: No ambiguous leading-space indentation
- source: .spec/decisions.md
- status: proposed (superseded by ADR-031)
- decision: Do not accept tasks with a single leading space (` - [ ]`) as normal tasks. Rationale: the parser must distinguish tasks, subtasks and notes without errors. Source note: coexisted ambiguously with "optional spaces/tabs = subtask".
- scope: indentation

## ADR-017: Only entries dated today are created
- source: .spec/decisions.md
- status: proposed
- decision: New tasks and notes are always inserted under today's heading. Rejected: date picker on creation. Rationale: to move something to another day, use migrate (forward).
- scope: entry creation

## ADR-018: Migrate copies the task to today
- source: .spec/decisions.md
- status: proposed (superseded by ADR-041: migrate to the next day)
- decision: On migrate, the original becomes `[>]` and a `[ ]` copy is inserted under today's heading. Rationale: how the physical BuJo works.
- scope: migration

## ADR-019: Swipe right = migrate, swipe left = cancel
- source: .spec/decisions.md
- status: proposed
- decision: Swipe right migrates; swipe left cancels. Rationale: user preference.
- scope: gestures

## ADR-020: Migration ritual suggested, not mandatory
- source: .spec/decisions.md
- status: proposed
- decision: Suggested each morning (notification); the user may ignore it.
- scope: migration ritual

## ADR-021: One active file, switchable
- source: .spec/decisions.md
- status: proposed
- decision: One view per file; one active file at a time; file switching lives in settings. Rejected: combined multi-file view. Rationale: the user keeps everything in one file.
- scope: file selection

## ADR-022: Frosted glass inspired by Liquid Glass
- source: .spec/decisions.md
- status: proposed
- decision: Liquid Glass (Apple) language and behavior, but with frosted glass (blur). Widgets have no real blur, only a translucent background. Rationale: aesthetic preference; Glance/RemoteViews does not support blur.
- scope: visual style

## ADR-023: Catppuccin Mocha, light and dark themes, system typography
- source: .spec/decisions.md
- status: proposed
- decision: Light and dark themes with accents from the Catppuccin Mocha palette; system font. Rejected: custom font.
- scope: theme, typography

## ADR-024: Action rail on the right, no bottom bar
- source: .spec/decisions.md
- status: proposed (extended by ADR-050 and ADR-065)
- decision: Separate "+"; below or beside it, a rail with filter and settings. Bottom-right, in the thumb zone (Surface Duo style). Configurable for left-handed users. File switching goes in settings. Rejected: bottom navigation bar. Rationale: do not lose vertical space on the narrow outer display.
- scope: navigation layout

## ADR-025: Continuity on fold/unfold; no tabletop mode
- source: .spec/decisions.md
- status: proposed
- decision: Keep position and selection when opening or closing. No tabletop mode. Rationale: seamless experience; the device does not support tabletop.
- scope: foldable behavior

## ADR-026: Full Samsung DeX support
- source: .spec/decisions.md
- status: proposed
- decision: The app must work fully in DeX (resizable windows, keyboard and mouse).
- scope: DeX

## ADR-027: Spec-driven development with a real fixture
- source: .spec/decisions.md
- status: proposed
- decision: The spec is completed before code. GitHub repository (already assigned). Tests use a copy of the real file that the user delivers before the real one is used.
- scope: process, testing

## ADR-028: Specs in `.spec/` as source of truth (2026-12-01)
- source: .spec/decisions.md
- status: proposed
- decision: `dotmark-idea-spec.md` is split into self-contained specs in `.spec/`, which become the source of truth; the original stays as historical reference. Agent rules in `CLAUDE.md`; `AGENTS.md` points to it. Rationale: each section can be implemented from its spec plus the base specs.
- scope: process, documentation

## ADR-029: Scheduling ("agendar") is out of scope
- source: .spec/decisions.md
- status: proposed
- decision: No action or state "scheduled". Migrate, cancel and done remain. Rationale: not needed now; more options may be added later.
- scope: task states and actions

## ADR-030: `[/]` = cancelled; unknown states shown with a generic icon
- source: .spec/decisions.md
- status: proposed (amended by ADR-081: UNKNOWN tasks do admit actions)
- decision: `[-]` and `[/]` are cancelled (the app writes `-`). Any other character (including `[X]`) is `UNKNOWN`: generic icon and (originally) no state actions. Rejected: ignoring them; treating `[X]` as done.
- scope: task states

## ADR-031: Indentation: one tab or N spaces per level; badly indented lines shown with a warning
- source: .spec/decisions.md
- status: proposed (supersedes ADR-016)
- decision: Both unit types are accepted. A line with invalid indentation is shown with a "wrong format" warning and an action to fix it.
- scope: indentation, format correction

## ADR-032: Tags: several per line, mandatory space, case rules and inheritance
- source: .spec/decisions.md
- status: proposed (inheritance and character set refined by ADR-085)
- decision: `$A: $B: text`; mandatory space after `:`; case-insensitive on read; displayed and written in UPPERCASE; children without tags inherit the parent's.
- scope: tags

## ADR-033: Headings: two digits and validated weekday
- source: .spec/decisions.md
- status: proposed
- decision: `DD` always two digits; a weekday that does not match the date invalidates the heading. Invalid headings are shown with a warning and a correction (with confirmation).
- scope: date headings

## ADR-034: Entries without a valid heading
- source: .spec/decisions.md
- status: proposed
- decision: Entries under a malformed heading belong to the last valid heading above; with none, they are not shown.
- scope: date assignment

## ADR-035: Incomplete task lines
- source: .spec/decisions.md
- status: proposed
- decision: `- [ ]` with no text and `- [ ]text` are tasks and can be edited.
- scope: parser

## ADR-036: Hierarchy also for notes
- source: .spec/decisions.md
- status: proposed
- decision: Indented notes are children of the previous task or note with lower indentation, and are shown.
- scope: hierarchy

## ADR-037: One child level from the app
- source: .spec/decisions.md
- status: proposed
- decision: From the app, only children of first-level entries are created. The parser reads any depth.
- scope: entry creation, hierarchy

## ADR-038: Insertion after the last non-empty line of the section
- source: .spec/decisions.md
- status: proposed
- decision: Blank lines in the middle of a section do not end the section.
- scope: insertion

## ADR-039: Block format for a new heading
- source: .spec/decisions.md
- status: proposed
- decision: A blank line before the heading, the entry right below it, and a blank line after the block.
- scope: insertion

## ADR-040: New year before the first existing `# AAAA`
- source: .spec/decisions.md
- status: proposed
- decision: Undated content at the top (`TAGS:`) stays on top. Confirmed in round 2.
- scope: insertion

## ADR-041: Migrate to the next day
- source: .spec/decisions.md
- status: proposed (supersedes ADR-018)
- decision: The copy of a migrated task goes to the "next day" (not today). "Next day" = tomorrow (the day after today), confirmed in round 2.
- scope: migration

## ADR-042: Migrate carries pending subtasks
- source: .spec/decisions.md
- status: proposed
- decision: Uncompleted subtasks are migrated and copied with the parent; done and cancelled ones stay.
- scope: migration

## ADR-043: Line endings and encoding
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: New lines use the file's dominant separator (LF if none); UTF-8 with BOM preserved; a non-UTF-8 file opens read-only. Rationale: does not alter the file's style and never corrupts an unknown encoding. To be reviewed with the real fixture.
- scope: line endings, encoding

## ADR-044: Tap on the circle = done; tap on the task/text = edit
- source: .spec/decisions.md
- status: proposed
- decision: Tap on the circle marks done; tap on the task or its text opens edit. Rejected: long press for a menu.
- scope: gestures

## ADR-045: States revert with the same gesture
- source: .spec/decisions.md
- status: proposed
- decision: Swipe right on a migrated task and swipe left on a cancelled task return it to pending.
- scope: gestures, task states

## ADR-046: Undo
- source: .spec/decisions.md
- status: proposed
- decision: A notice with "Deshacer" after completing, migrating or cancelling; it reverts exactly what was written, with verification.
- scope: undo

## ADR-047: Edit and delete tasks
- source: .spec/decisions.md
- status: proposed
- decision: Tasks (and notes) can be fully edited and deleted with a dedicated button in the edit sheet.
- scope: edit, delete

## ADR-048: Recent done tasks by heading date
- source: .spec/decisions.md
- status: proposed
- decision: Home shows the N done tasks from the newest days (N = 5 by default, configurable). The "see all" button is hidden if there are none. Rejected: "most frequent"; session marking order.
- scope: home screen

## ADR-049: Original migrated tasks appear in Pendientes with an icon
- source: .spec/decisions.md
- status: proposed (narrowed by ADR-090)
- decision: `[>]` tasks are shown on home with an arrow `→` (icon chosen by the agent); the copy appears separately as pending.
- scope: home screen, migration indicator

## ADR-050: Screens menu on the rail
- source: .spec/decisions.md
- status: proposed
- decision: A rail button opens, to the side, a glass panel with Pendientes, Terminadas, Migradas, Canceladas, Notas and the ritual. Rejected: tabs; states inside the filter.
- scope: navigation

## ADR-051: Flat lists with the date under each task
- source: .spec/decisions.md
- status: proposed
- decision: Lists are flat with the original date under each task. Rejected: per-day headers.
- scope: list layout

## ADR-052: Children always under their parent
- source: .spec/decisions.md
- status: proposed
- decision: A pending child appears under its parent even if the parent has another state (the parent is shown as context).
- scope: list hierarchy

## ADR-053: Day notes in Pendientes and a dedicated notes screen
- source: .spec/decisions.md
- status: proposed (clarified by ADR-090)
- decision: The Notas screen shows all notes; the day's notes are shown next to tasks (setting "Mostrar notas en las listas").
- scope: notes display

## ADR-054: Composer with a switch and a tags field
- source: .spec/decisions.md
- status: proposed
- decision: A switch chooses task or note; below it, a tags field with a dropdown and free typing.
- scope: entry creation

## ADR-055: Text rules on creation
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: Line breaks are replaced by spaces (one entry = one line); a leading `$TAG: ` typed in the text is treated as a tag; other syntax-looking text is left as is; empty text is not allowed. Rationale: protect the file structure without surprising the user.
- scope: entry creation

## ADR-056: Date at confirmation
- source: .spec/decisions.md
- status: proposed
- decision: The new entry uses the date at the moment of confirming.
- scope: entry creation

## ADR-057: Notes: full editing and non-empty
- source: .spec/decisions.md
- status: proposed
- decision: Text and tags can be edited, the note converted into a task (keeps original date) and deleted; an empty note cannot be saved.
- scope: notes

## ADR-058: Tags: boolean filter, optional grouping and automatic colors
- source: .spec/decisions.md
- status: proposed (detail refined by ADR-092)
- decision: The filter combines tags with boolean logic and is not remembered on app close; tags come from the file; grouping by tag is a mode that is switched on; each tag gets a Mocha accent (repeats allowed).
- scope: tags

## ADR-059: Ritual: all earlier tasks, most recent to oldest, no skipping
- source: .spec/decisions.md
- status: proposed (extended by ADR-093)
- decision: All pending tasks before today are walked, from most recent to oldest; there is no "skip"; the app remembers whether the ritual was done.
- scope: migration ritual

## ADR-060: Tile and "Compartir" open the composer; require a file
- source: .spec/decisions.md
- status: proposed (extended by ADR-094)
- decision: "Compartir" always opens the pre-filled composer; the tile opens the app on the composer; without a configured file nothing is written or saved.
- scope: quick entry

## ADR-061: Widget: pending tasks, max 5 with scroll, minimum 2x2
- source: .spec/decisions.md
- status: proposed (clarified by ADR-095)
- decision: Shows pending tasks (max 5, with scroll); on checking, the task disappears immediately; tapping a task opens the app; resizable from 2x2; no configuration for now.
- scope: widget

## ADR-062: Widget updates on app open (no background service)
- source: .spec/decisions.md
- status: proposed (amends ADR-009)
- decision: The file is not watched with the app closed. The widget updates when the app opens, after any write, and with the app open (`FileObserver`). Rejected: background service; periodic update.
- scope: widget, change detection

## ADR-063: Notifications at 9:00, 14:00 and 19:00
- source: .spec/decisions.md
- status: proposed
- decision: Times are configurable and each can be disabled; they are always sent; generic text. Note: replaces "after 6 pm" from the original document with 19:00.
- scope: notifications

## ADR-064: Left panel of the inner screen
- source: .spec/decisions.md
- status: proposed (agent-chosen; source says "pending approval"; later covered by ADR-102 approval of all specs)
- decision: Screens, tags, dates and recent files (spec 14).
- scope: foldable inner layout

## ADR-065: The rail hides on scroll
- source: .spec/decisions.md
- status: proposed
- decision: It hides and reappears with a bouncy spring and glass aesthetic.
- scope: action rail behavior

## ADR-066: Light theme with Mocha accents; theme chosen in settings
- source: .spec/decisions.md
- status: proposed
- decision: Light backgrounds with Mocha accents (not full Latte). In settings, choose light, dark or automatic.
- scope: theme

## ADR-067: Color roles per the official Catppuccin guide
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: The table in 01-design §4.2. Default accent is Mauve (configurable); migrated, Blue; cancelled, Maroon.
- scope: color roles

## ADR-068: Mandatory glass and motion research
- source: .spec/decisions.md
- status: proposed
- decision: Before fixing glass, spacing, typography, spring and haptic tokens, do in-depth research (`.spec/research/glass-motion.md`) to reproduce Liquid Glass behavior.
- scope: design research

## ADR-069: Haptic feedback
- source: .spec/decisions.md
- status: proposed
- decision: On marking, on crossing the swipe threshold, on migrating and on ritual decisions.
- scope: haptics

## ADR-070: Conflict policy by action type
- source: .spec/decisions.md
- status: proposed
- decision: Insertions are retried; single-line changes are retried only if the line is unchanged (otherwise discarded and the user warned); compound actions are all-or-nothing. Resolves the contradiction between "do not write" and "retry" left open in ADR-011.
- scope: write conflicts

## ADR-071: Hidden temp file and `.stignore` rule
- source: .spec/decisions.md
- status: proposed
- decision: `.<name>.dotmark-tmp` in the same directory; the user adds `.*.dotmark-tmp` to `.stignore`.
- scope: atomic write, Syncthing

## ADR-072: Warn about `.sync-conflict`
- source: .spec/decisions.md
- status: proposed
- decision: The app warns if a `.sync-conflict` of the active file exists; it does not touch it.
- scope: Syncthing conflicts

## ADR-073: Recent files
- source: .spec/decisions.md
- status: proposed
- decision: The app remembers recent files to switch between them (useful if the user uses one file per year).
- scope: file selection

## ADR-074: Settings options
- source: .spec/decisions.md
- status: proposed
- decision: File and recents, left-handed mode, theme, accent color, notifications (enable and time), show notes in lists, number of recent done tasks, and storage permission.
- scope: settings

## ADR-075: Full DeX
- source: .spec/decisions.md
- status: proposed
- decision: Vim-style and conventional shortcuts, right click = context menu, drag = swipe, and multiple windows.
- scope: DeX

## ADR-076: Interchangeable blur
- source: .spec/decisions.md
- status: proposed
- decision: The `GlassBackend` abstraction has Haze and native implementations and is switched at a single point in the code. Rationale: the user wants to try one and move to the other easily.
- scope: blur architecture

## ADR-077: Modules `core` (pure JVM) and `app`
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: Two Gradle modules. Rejected: a single module; four modules (`core`, `data`, `app`, `widget`). Rationale: isolates and tests the critical part without extra complexity.
- scope: module structure

## ADR-078: Manual dependency injection
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: Manual DI. Rejected: Hilt, Koin. Rationale: small app; fewer dependencies and less magic; easy to migrate later.
- scope: dependency injection

## ADR-079: Fixture outside git, public repository, no CI
- source: .spec/decisions.md
- status: proposed
- decision: The real fixture is delivered at project start and lives in a folder in `.gitignore`; the repository is public; no GitHub Actions for now (local tests remain mandatory).
- scope: testing, repository

## ADR-080: Tile, "Compartir", notifications and DeX after the app is functional
- source: .spec/decisions.md
- status: proposed
- decision: They go in phase 6 of the roadmap, before visual polish (phase 7), per round 2.
- scope: roadmap ordering

## ADR-081: `UNKNOWN` tasks admit all actions
- source: .spec/decisions.md
- status: proposed (amends ADR-030)
- decision: They appear in Pendientes with a generic icon, can be edited and change state like a pending task.
- scope: task states

## ADR-082: One level = one tab or 4 spaces
- source: .spec/decisions.md
- status: proposed (the "tab if the file has no indentation" part is an agent proposal, not objected)
- decision: Children created from the app use the file's dominant unit; tab if the file has no indentation.
- scope: indentation

## ADR-083: Format correction
- source: .spec/decisions.md
- status: proposed
- decision: A badly indented entry offers "move to top level" or "make subtask of previous". Malformed headings are reported in a `Banner` ("Hay N problemas de formato") with a list and a fix button; the correction recalculates the weekday and asks for confirmation.
- scope: format correction

## ADR-084: Delete also removes children
- source: .spec/decisions.md
- status: proposed
- decision: Deleting a task or note also deletes its children.
- scope: delete

## ADR-085: Tags: English characters only; inheritance by union
- source: .spec/decisions.md
- status: proposed (union is an agent criterion; inheritance was requested by the user; refines ADR-032)
- decision: A tag name admits only `A–Z`, digits and `_` (no accents or `Ñ`). A child's effective tags are the union of its own and its parent's.
- scope: tags

## ADR-086: Original-copy relation
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: The copy of a `[>]` is the first top-level task with the exact same text on a later day. Deduced from the file; not stored. Rationale: needed by home (C1) and un-migrate (B1) without adding metadata to the file.
- scope: migration

## ADR-087: Un-migrate and tap on non-pending states
- source: .spec/decisions.md
- status: proposed
- decision: Un-migrating deletes the copy if unmodified (if changed, it is kept and the user is warned). Tap on the circle of a migrated or cancelled task marks it done.
- scope: migration, gestures

## ADR-088: Delete without confirmation, with "Deshacer"
- source: .spec/decisions.md
- status: proposed
- decision: Delete without confirmation, offering "Deshacer".
- scope: delete, undo

## ADR-089: Completing or cancelling a parent drags its pending children
- source: .spec/decisions.md
- status: proposed
- decision: Pending children take the same state; when reverting the parent, only the parent changes.
- scope: task actions

## ADR-090: Migrated tasks and notes in lists
- source: .spec/decisions.md
- status: proposed (the "only days with visible tasks" rule is an agent criterion)
- decision: `[>]` appear on home only while their copy is still pending. Each day's notes appear next to that day's tasks. Only notes of days with visible tasks are shown.
- scope: home screen, notes display

## ADR-091: Fixed-proportion panels; rail reappearance
- source: .spec/decisions.md
- status: proposed (values are agent-chosen)
- decision: Inner-screen panels have fixed proportion (1/3 – 2/3). The rail reappears on scroll up and when scrolling stops.
- scope: foldable layout, action rail

## ADR-092: Filter and grouping
- source: .spec/decisions.md
- status: proposed
- decision: Included tags (AND or OR) and excluded tags (NOT), no nesting; the filter applies only to the current screen. In group mode an entry appears in all its groups. The tag color is derived from the name (always the same).
- scope: tags

## ADR-093: Ritual: exit midway, "✓ hecho hoy" mark and mark as done
- source: .spec/decisions.md
- status: proposed
- decision: The ritual can be left midway, shows a "✓ hecho hoy" mark, and offers "mark as done" besides migrate and cancel.
- scope: migration ritual

## ADR-094: Composer always starts on task; the user writes the title
- source: .spec/decisions.md
- status: proposed
- decision: The tile and "Compartir" open the composer on task. "Compartir" pre-fills only the text or link; the user writes the title.
- scope: quick entry

## ADR-095: Widget: at most 5 first-level tasks; tapping one highlights it
- source: .spec/decisions.md
- status: proposed (reading "5 with scroll" as "at most 5" is an agent interpretation)
- decision: At most 5 first-level pending tasks, with scroll if they do not fit; tapping one opens Pendientes with that task highlighted.
- scope: widget

## ADR-096: Inexact notifications; agent-proposed texts
- source: .spec/decisions.md
- status: proposed (texts are agent-proposed)
- decision: A margin of minutes is accepted (no exact-alarm permission). Texts are proposed by the agent (spec 13).
- scope: notifications

## ADR-097: Settings: done range, theme and `.stignore`
- source: .spec/decisions.md
- status: proposed
- decision: Recent done tasks from 0 to 20 (0 hides the block); automatic theme by default; the `.stignore` rule is only documented.
- scope: settings

## ADR-098: Glass and motion research done at project start
- source: .spec/decisions.md
- status: proposed
- decision: Phase 0 of the roadmap.
- scope: roadmap, design research

## ADR-099: Shortcuts approved; DeX windows share the file
- source: .spec/decisions.md
- status: proposed
- decision: The shortcut table in spec 16 is approved. All windows use the same active file.
- scope: DeX, keyboard

## ADR-100: Tests, phase order, performance and conflict notices
- source: .spec/decisions.md
- status: proposed (the 10,000-line performance target is agent-chosen)
- decision: Local tests are mandatory and exhaustive (no CI). Extra phases go before polish. Performance: reference of ~1,000 lines and target of 10,000 without perceptible delay. The notice for a discarded action offers "Ver qué pasó".
- scope: testing, performance, conflict notices

## ADR-101: Notes have no swipe
- source: .spec/decisions.md
- status: proposed (agent-chosen)
- decision: All actions on notes are done from the edit sheet. Rationale: an open question in spec 08 had not entered round 2; migrate/cancel swipes make no sense for notes.
- scope: notes

## ADR-102: All specs approved
- source: .spec/decisions.md
- status: proposed (records a user approval event; see note at top)
- decision: The user approves all specs in `.spec/` (2026-12-01). They move from Borrador to Aprobado. The glass, spacing and motion tokens of spec 01 remain pending the research of §8.1.
- scope: process, spec status
