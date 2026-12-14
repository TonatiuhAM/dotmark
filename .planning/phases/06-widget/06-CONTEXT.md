# Phase 6: Widget - Context

**Gathered:** 2026-12-13
**Status:** Ready for planning

<domain>
## Phase Boundary

A Jetpack Glance home-screen widget that shows the next pending tasks, lets the user tick them off without opening the app, and jumps into the app's "Crear" panel or into Pendientes with a task highlighted (WID-01, WID-02, WID-03; `.spec/12-widget.md`). No widget configuration, no background file watching with the app closed, no outer-screen-specific widget.

</domain>

<decisions>
## Implementation Decisions

All are recorded in `.spec/12-widget.md` and ADR-258 (approved by the user on 2026-12-13).

### Look
- **D-01:** Solid background in the app's panel colour, rounded corners, light or dark per the app setting. This replaces the spec's former "translucent without blur" (ADR-022) for the widget.
- **D-02:** No header. Only an accent-filled circle with "+" at the top.
- **D-03:** Each task shows the app's empty circle, its text and its tag pills; no date.
- **D-04:** A task with pending subtasks shows a small counter under the text ("2 subtareas"). Subtasks themselves are never listed.

### Which tasks
- **D-05:** The same tasks, in the same order, as the home's Pendientes block (`.spec/05-views.md` §3.1.1, `domain/projection/HomeBlocks.kt`), future-dated ones included. Only the first 5 first-level tasks.
- **D-06:** With more than 5, a final "+N más" line opens the app on Pendientes.

### Sizes
- **D-07:** At 2x2, each task is one line cut with "…", with no tags and no counter. At larger sizes, text wraps up to 2 lines, with tags and counter.

### Interactions
- **D-08:** Ticking: the circle fills with the check at once and the task is removed right after. It is the same use case as the circle in the app (`TaskUseCases.toggleDone`, verified pipeline). If the write is discarded, the task reappears.
- **D-09:** "+" opens the app on the "Crear" panel (`.spec/07-create-entries.md` §4.1) in task mode, keyboard open.
- **D-10:** Tapping a task (outside the circle) opens Pendientes scrolled to it, with the brief `selection` highlight (`.spec/01-design.md`, `motion.fade`). This also ticks `.spec/05-views.md` §7's open criterion.

### Claude's Discretion
- Exact spacing, sizes and colours, from the app's tokens.
- Glance component structure and how the widget gets state, within ADR-062 (no background service).

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Widget
- `.spec/12-widget.md` — the phase spec, with ADR-258's changes.
- `.spec/decisions.md` — ADR-002 (Glance), ADR-022, ADR-061, ADR-062 (refresh without a background service), ADR-095, and ADR-258.

### Data and actions
- `.spec/03-markdown-format.md` — the file format. Integrity is critical.
- `.spec/04-file-sync.md` §3.5 (verified pipeline), §3.7 (refresh: UI and widget).
- `.spec/06-task-actions.md` — ticking.
- `.spec/07-create-entries.md` §4.1 — the "Crear" panel the "+" opens.
- `.spec/05-views.md` §3.1, §3.1.1 — the Pendientes order and the home blocks; §7, the widget highlight criterion.

### Design
- `.spec/01-design.md` — tokens; widget highlight and motion rows.
- `.spec/17-navigation.md` — the sections (Pendientes is the home).
- `CLAUDE.md` — rules for specs and file integrity.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `domain/projection/HomeBlocks.kt` (`homeBlocks`, `HomeBlocks.pending`): the Pendientes block projection and its order.
- `domain/TaskUseCases.kt` (`toggleDone`): the tick use case, with the verified pipeline.
- `data/FileRepository.kt` and `di/AppContainer.kt`: the repository and wiring the widget must share.
- `ui/AppRoot.kt` ON_RESUME effects: where "on open or return" refreshes happen.

### Established Patterns
- Robolectric tests with byte comparisons for every write (`ByteDiff`).
- No new dependency without need; Glance is already chosen (ADR-002) but is not yet in the build. Adding it is part of this phase.

### Integration Points
- Refreshing the widget after every write, on resume, on switching file, and on external changes while the app is open (WID-03).
- Opening the app from the widget: the "Crear" panel, or Pendientes with a target task to scroll to and highlight.

</code_context>

<specifics>
## Specific Ideas

The look follows the app's design, without glass (the widget's background is solid).

</specifics>

<deferred>
## Deferred Ideas

None.

</deferred>
