# Context (synthesized from DOC-classified specs and project-level notes)

DOC-classified sources: `.spec/README.md`, `.spec/glossary.md`, `.spec/references.md` (confidence medium) and `.spec/roadmap.md` (confidence low). `.spec/_template.md` was intentionally excluded (blank template). Content is translated to English; identifiers, ADR numbers and section refs are verbatim.

---

## Roadmap (phases 0-7)
- source: .spec/roadmap.md
- note: classified DOC with low confidence. It is a development-order document, not a contradiction source; it is preserved here so `gsd-roadmapper` can mirror it. Spec-driven rule: a spec is completed (state **Aprobado**) before code is generated, and each phase is implemented against its spec.

Phase 0: Glass and motion research (at project start, ADR-098). Specs: 01-design §8.1. Done when: `.spec/research/glass-motion.md` is written and the tokens approved.
Phase 1: Parser + writer with round-trip tests. Specs: 03-markdown-format, testing §4.1-§4.3. Done when: byte-for-byte round trip with the real fixture; writer green.
Phase 2: Insertion under the correct date + atomic I/O. Specs: 03-markdown-format §3.8, 04-file-sync, testing §4.4-§4.5. Done when: insertion and repository tests green.
Phase 3: Basic UI on the outer screen. Specs: 05-views, 06-task-actions, 07-create-entries, 08-notes, 09-tags, 10-migration-ritual, 14-foldable-layout §3.1-§3.3, 15-settings. Done when: acceptance criteria of each spec met.
Phase 4: Inner screen. Specs: 14-foldable-layout §3.4-§3.6. Done when: two panels, continuity and left-handed mode.
Phase 5: Widget. Specs: 12-widget. Done when: acceptance criteria met.
Phase 6: Extras, with the app already functional (ADR-080). Specs: 11-quick-entry (tile and "Compartir"), 13-notifications, 16-dex-keyboard (DeX). Done when: acceptance criteria met.
Phase 7: Frosted glass and visual polish. Specs: 01-design. Done when: design acceptance criteria met.

Roadmap open questions: none. Status: Aprobado, last updated 2026-12-01.

Related rules from other specs: testing.md §6 says phases 1 and 2 are not done without testing §4.1-§4.4 green (locally). ADR-100 and ADR-080 confirm the extras (phase 6) go before visual polish (phase 7). The research of phase 0 is a hard prerequisite for glass, spacing, typography, spring and haptic tokens (ADR-068, ADR-102).

---

## Spec index and working rules
- source: .spec/README.md
- note: `.spec/` is the project's source of truth since 2026-12-01; the original `dotmark-idea-spec.md` is historical reference only. Agent rules live in the repository `CLAUDE.md` (and `AGENTS.md` points to it).

Recommended reading order: 00-overview, glossary, 01-design, 02-architecture, 03-markdown-format, 04-file-sync, then the spec of the section being touched (05-16), then testing, decisions and roadmap.

Spec states: Borrador (written, pending user approval), Aprobado (user approved; may be implemented), Implementado (code done and acceptance criteria met). All specs are Aprobado (2026-12-01, ADR-102).

Question rounds: `PREGUNTAS.md` (round 1, answered and integrated, ADR-029 to ADR-080) and `PREGUNTAS-2.md` (round 2, answered and integrated, ADR-081 to ADR-101).

Pending to create: `.spec/research/glass-motion.md` (glass and motion research, spec 01 §8.1, phase 0 of the roadmap). The directory `.spec/research/` does not exist yet.

Project rules in force (from the repository CLAUDE.md, as relayed by the orchestrator): read specs before touching a section; no spec, no code; on contradictions or ambiguity stop and ask; open questions block implementation; update spec state, acceptance checkboxes and decisions on finishing; never invent requirements. File integrity is critical (specs 03 and 04): no change may alter lines other than the action's.

---

## Glossary (domain terms and proposed code names)
- source: .spec/glossary.md
- note: code names are proposals (English, Kotlin) that may change at implementation, recording the change in decisions.md.

BuJo (Bullet Journal): journaling method with bullets: tasks, notes and daily migration. Code: `bujo` prefix or package, e.g. `BujoFile`.
Archivo / archivo activo: the single selected `.md` the app reads and writes; source of truth. Code: `JournalFile`, `activeFilePath`.
Línea: minimal unit of the file; the file is a list of lines. Code: `Line`, `lines: List<String>`.
Entrada: a task or a note. Code: `Entry` (sealed: `Task`, `Note`).
Tarea: line `- [c] texto` with checkbox. Code: `Task`.
Hijo / subtarea / subnota: entry (task or note) indented under the previous entry with lower indentation; the app creates only one level. Code: `Entry.parent`, `Entry.children`, `depth`.
Unidad de indentación: one tab or 4 spaces per level. Code: `IndentUnit`.
Formato incorrecto: entry with invalid indentation or invalid date heading; shown with a warning and a fix action. Code: `MalformedEntry`, `MalformedDayHeading`, `fixMalformed()`.
Nota: line `- texto` without checkbox; not interactive like a task. Code: `Note`.
Estado: character inside `[ ]`. Code: `TaskState` enum.
Pendiente `[ ]`: `TaskState.PENDING`. Hecha / terminada `[x]`: `TaskState.DONE`. Migrada / forward `[>]`: `TaskState.MIGRATED` (on migrating, the original and its pending subtasks become `[>]` and a `[ ]` copy is created under tomorrow). Cancelada `[-]` or `[/]` (the app writes `-`): `TaskState.CANCELLED`. Desconocido (any other char: `[X]`, `[?]`…): generic icon; admits pending actions; `TaskState.UNKNOWN`.
Agendada: out of scope (ADR-029).
Migrar: BuJo action; code `migrate()`. (The glossary defines it as "move a pending task to today"; this is stale, see INGEST-CONFLICTS.md INFO: ADR-041 makes the destination tomorrow.)
Ritual de migración: screen that walks all pending tasks before today, most recent to oldest, to migrate or cancel each, with no skipping (the glossary omits "mark done", added by ADR-093). Code: `MigrationRitual`, `MigrationScreen`.
Tag / etiqueta: one or several `$NOMBRE: ` prefixes at the start of the text (`A-Z`, digits and `_`), always uppercase; effective tags of a child = own union parent's. Code: `Tag`, `Entry.tags`, `Entry.effectiveTags`.
Filtro booleano: condition of tags combined (AND/OR/NOT) that filters lists; not stored. Code: `TagFilter`.
Fecha destino: date under which insertion happens: today when creating; tomorrow when migrating. Code: `targetDate`.
Copia de migración: first first-level task with the same text as a `[>]` on a later day. Code: `findMigrationCopy()`.
Heading de año: `# AAAA`. Code: `YearHeading`. Heading de día: `## DD.Mmm.Ddd`. Code: `DayHeading`. Sección de día: lines between a day heading and the next heading. Code: `DaySection`. Fecha original: date of the day heading under which an entry sits. Code: `Entry.date`.
`==SECCION==`: old section marker (e.g. `==PSICOLOGA==`); no longer used: not shown, but preserved. Code: `LegacySectionLine` (or opaque line). Línea opaca: any line that is not a task, note or valid heading; preserved as is. Code: `OpaqueLine`.
Ida y vuelta (round-trip): read and write unchanged yields a byte-identical file. Code: test `roundTrip_*`.
Escritura atómica: write to a temp file and rename over the original. Code: `AtomicWriter`.
Cambio externo: modification made outside the app (nvim via Syncthing). Code: `ExternalChange`, `FileWatcher`.
Pendientes (home): main screen with unfinished tasks. Code: `PendingScreen` / `HomeScreen`.
Riel de acciones: floating column (screens, filter, settings) bottom right (left in left-handed mode); hides on scroll. Code: `ActionRail`.
Menú de pantallas: side glass panel for navigating between screens and the ritual. Code: `ScreensMenu`.
Deshacer: revert the last action with the "Deshacer" notice. Code: `undo()`, `UndoSnackbar`.
Archivos recientes: list of files used to switch quickly. Code: `recentFiles`.
Archivo temporal: `.<nombre>.dotmark-tmp` used for atomic writing. Code: `AtomicWriter`.
GlassBackend: blur abstraction (Haze or native). Code: `GlassBackend`.
Botón agregar: "+" button separate from the rail. Code: `AddButton` / `AddFab`.
Pantalla exterior: Z Fold cover screen with the phone closed ("modo pasaporte"). Code: `CoverLayout` / `compact`. Pantalla interior: large screen with the phone open: two panels. Code: `UnfoldedLayout` / `expanded`.
Modo zurdo: option that puts the rail and "+" on the left. Code: `leftHanded`.
Frosted glass: translucent surface with blur, inspired by Liquid Glass but frosted. Code: `GlassSurface`.
Quick Settings tile: Quick Settings panel button (the glossary says "to add a task"). Code: `AddTaskTileService`.
Compartir (share target): option in other apps' "Compartir" that creates a task. Code: `ShareReceiverActivity`.
Widget: home screen widget (the glossary says "2x2"; spec 12 says minimum 2x2, resizable). Code: `TasksWidget`.
Fixture: copy of the user's real file for tests (not versioned) and synthetic files. Code: `core/src/test/resources/fixtures/` (`private/` in `.gitignore`).

---

## References (official documentation)
- source: .spec/references.md
- note: references only; they add no requirements. The original document asked for links to Kotlin and Jetpack Compose documentation.

Language and UI: Kotlin docs (kotlinlang.org/docs/home.html); Jetpack Compose (developer.android.com/develop/ui/compose/documentation); Compose animation; Compose gestures (pointer input, swipe); `Modifier.blur`; Haze (github.com/chrisbanes/haze).
Foldables and windows: adaptive design / `WindowSizeClass`; Jetpack WindowManager; Samsung DeX developer overview.
Widgets and quick entry: Jetpack Glance; Quick Settings tiles; receiving "Compartir" content.
Files and notifications: all files access (`MANAGE_EXTERNAL_STORAGE`); `FileObserver`; notifications; exact vs inexact alarms.
Aesthetics: Catppuccin palette (Mocha and Latte); Catppuccin official style guide (color roles); Bullet Journal method.

---

## Open questions carried from specs
- source: all specs (section "Preguntas abiertas" of each)
- All specs 00 to 16, testing and roadmap state "Ninguna por ahora" (no open questions). Both question rounds (`PREGUNTAS.md`, `PREGUNTAS-2.md`) are integrated.
- Items that are not formal open questions but remain pending or provisional, taken from the specs and ADRs:
  - Glass, spacing, typography and motion tokens of spec 01 are pending the phase 0 research (`.spec/research/glass-motion.md`) and separate user approval (spec 01 §13, §12; ADR-068, ADR-098, ADR-102).
  - Line endings / encoding handling (ADR-043, agent-chosen) will be reviewed with the real fixture when it arrives (spec 03 §3.10, testing).
  - Agent-chosen values that may be revised: ADR-043, ADR-055, ADR-064, ADR-067, ADR-077, ADR-078, ADR-086, ADR-101; agent criteria inside ADR-082 (tab if no indentation), ADR-085 (union inheritance), ADR-090 (notes only for days with visible tasks), ADR-091 (1/3 - 2/3 values and rail reappearance), ADR-095 ("at most 5" interpretation), ADR-096 (notification texts), ADR-100 (10,000-line target); the arrow icon of ADR-049 and Blue/Maroon/Mauve roles of ADR-067 are also agent choices.
  - The real fixture file is delivered by the user at project start and is not versioned (ADR-079).

---

## Referenced but absent files
- `/home/tona/repos/dotmark/PREGUNTAS.md`, `/home/tona/repos/dotmark/PREGUNTAS-2.md` and `/home/tona/repos/dotmark/dotmark-idea-spec.md` are cited by the specs as historical sources; they do not exist in the repository as of this ingest (not part of the ingest set).
- `.spec/research/glass-motion.md` is cited by spec 01, README and roadmap as a phase 0 deliverable; it does not exist yet (expected).
