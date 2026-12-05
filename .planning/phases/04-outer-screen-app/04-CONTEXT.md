# Phase 4: Outer-Screen App - Context

**Gathered:** 2026-12-04
**Status:** Ready for planning

<domain>
## Phase Boundary

On the closed Z Fold the user runs the whole daily bullet-journal workflow against the real file, on top of the Phase 2 `core` and the Phase 3 `FileRepository`:

- Navigation shell: full-screen list, separate "+", vertical `ActionRail` (screens, filter, settings) at the bottom right that hides on scroll, `ScreensMenu` (spec 14 §3.1–§3.3).
- Views: Pendientes (home), Terminadas, Migradas, Canceladas, Notas (specs 05, 08).
- Actions with haptics and undo: circle tap, swipe right/left, edit sheet, delete, add child, convert note, fix malformed (spec 06, 08).
- Creation: `EntryComposer` from "+" (spec 07).
- Tags: chips, boolean filter, group-by-tag (spec 09).
- Migration ritual (spec 10).
- Settings, including switching the active file (spec 15).
- Every app state of `.spec/01-design.md` §9, including the first-use screen (permission + file choice), "Ver qué pasó", `.sync-conflict` and format-problems banners.
- Use cases, `AppContainer`, ViewModels and the undo stack (ARCH-02).
- **Boundary change (D-01..D-04): real frosted glass and the full motion/haptic catalogue are built in this phase**, not in Phase 8.

Requirements: ARCH-02, VIEW-01..03, ACT-01..05, CRE-01..03, NOTE-01..03, TAG-01..03, RIT-01..02, LAY-01..03, SET-01..02, STATE-01, SC-03, SC-04.

**Not in this phase:** inner-screen two-pane layout, left panel, left-handed mode's layout effect (Phase 5, LAY-04..06); widget and its highlight (Phase 6); Quick Settings tile, "Compartir", notification scheduling and the 9:00 entry point, DeX keyboard/mouse and context menu (Phase 7); verification of `.spec/01-design.md` §11 across all surfaces (Phase 8).

</domain>

<decisions>
## Implementation Decisions

### Visual baseline and glass (boundary change vs ROADMAP boundary note 2)
- **D-01:** **Full glass now.** Phase 4 builds the real frosted glass for every surface it creates (rail, "+", screens menu, `EditSheet`, `EntryComposer`, `TagFilterSheet`, `UndoSnackbar`, `Banner`, `MigrationCard`, settings screen) with the approved tokens of `.spec/01-design.md` §3.1, §5, §6 (ADR-103..105) and the color roles of §4 in light/dark/automatic with the configurable accent. No throwaway "baseline" styling. — **Reversibility:** costly — every Phase 4 surface is built on `GlassBackend`; reverting means restyling them all.
- **D-02:** **Both `GlassBackend` implementations now** (ADR-076): native `RenderEffect` as default (ADR-103 `glass.backend.default`) and Haze as the second, switchable at a single point in the code. The no-blur fallback (tint over opaque) must stay legible (research `.spec/research/glass-motion.md` §3, Phase 1 D-14).
- **D-03:** **Full `.spec/01-design.md` §8 motion and haptics catalogue now**, with the approved springs and haptics (ADR-106, ADR-107) and the reduce-motion variants (`spring.reduced`, `motion.fade.reduced`), **including the custom iOS rubber-band `OverscrollEffect`** (`motion.overscroll`, c 0.55; glass must sit outside the node that receives it, per ADR-106).
- **D-04 [informational]:** **Roadmap updated:** boundary note 2 in `.planning/ROADMAP.md` and STATE-01's wording in `.planning/REQUIREMENTS.md` now say glass and the motion catalogue land in Phase 4. Phase 8 keeps DSGN-01..04 as **verification and fixes** of `.spec/01-design.md` §11 across all surfaces (including those added in Phases 5–7, which reuse the Phase 4 `GlassBackend`). No `.spec/` change is needed for this; `.spec/roadmap.md` already puts the outer-screen app in Fase 3 and Phase 8's verification still closes spec 01.
- **D-05:** **Inner screen before Phase 5:** when the Fold is opened, the same single-list layout (with "+" and rail) simply stretches to the window. No width cap, no two panes. UI state survives fold/unfold (ARCH-02). Phase 5 replaces it.

### Gestures not covered by spec 06 (Phase 2 D-20)
- **D-06:** **Unlisted swipe directions do nothing.** Swipe right on `[x]`, `[-]`, `[/]` and swipe left on `[x]`, `[>]`: the row does not move in that direction, no `SwipeBackground` is revealed, no haptic, nothing is written. Defined swipes stay as spec 06: right on `[ ]`/`UNKNOWN` = migrate, right on `[>]` = un-migrate, left on `[ ]`/`UNKNOWN` = cancel, left on `[-]`/`[/]` = un-cancel. Notes never swipe (NOTE-03). Record as a new ADR (clarifies spec 06 §3.2–§3.3) and add the wording to spec 06.

### Undo (clarifies spec 06 §3.5, ARCH-02 "pila de deshacer")
- **D-07:** **Undo scope is exactly spec 06 §3.5:** complete, migrate, cancel and delete (including note delete, spec 08). No "Deshacer" after unchecking `[x]→[ ]`, un-migrate, un-cancel, text edits, creation, convert-to-task or fix-malformed.
- **D-08:** **Multi-level undo stack.** Each undoable action pushes its recorded inverse. Undo pops the newest entry and applies it through the verified pipeline (Phase 3 D-05..D-08); if its lines changed externally it is discarded with a warning and dropped from the stack.
- **D-09:** **Notice ~5 s, re-offers the next entry.** The `UndoSnackbar` stays about 5 s (Material "long"; accessibility services lengthen it automatically). Tapping "Deshacer" undoes the newest entry; if the stack still has entries, a new notice offers the next one, until the stack is empty or the user stops. A notice that times out does not drop its entry from the stack (Phase 7's Ctrl+Z will reach the same stack).
- **D-10:** **Stack lifetime:** lives in the ViewModel layer, survives fold/unfold, screen changes and configuration changes; **cleared on active-file switch or process death**; capped at ~20 entries (oldest dropped). An external change (nvim/Syncthing reload) does **not** clear it.
- **D-11:** D-06..D-10 are new decisions approved by the user: record them as new ADRs in `.spec/decisions.md` (next number after ADR-136 at that time) and add the wording to `.spec/06-task-actions.md` §3.2, §3.3, §3.5 and `.spec/02-architecture.md` §4 (undo stack) when implemented.

### Spec drift corrections (PROJECT.md "Pending Spec Corrections", approved 2026-12-04)
- **D-12:** The user approved correcting **all six** stale texts. Phase 4 edits `.spec/` to match the governing ADRs, records the approval in `.spec/decisions.md`, and removes the rows from PROJECT.md's table:
  - #1 `.spec/glossary.md` "Migrar": copy goes to **tomorrow** (ADR-041).
  - #2 `.spec/09-tags.md` §3.1 and §6, and `.spec/glossary.md`: effective tags = **union** of own and parent's (ADR-085, `03` §3.7).
  - #3 `.spec/00-overview.md` §3 and `.spec/08-notes.md` §2: **each day's notes** next to that day's visible tasks (ADR-090, `05` §3.1).
  - #4 `.spec/glossary.md` "Ritual de migración": migrate, cancel **or mark done**; exit midway; "✓ hecho hoy" (ADR-093, spec 10).
  - #5 `.spec/glossary.md` widget: **minimum** 2x2, resizable (ADR-061).
  - #6 `.spec/glossary.md` "Copia de migración": later day **or the same day after the original** (ADR-123, `03` §3.9.1).
  Only the stale wording changes; no behavior changes.

### File choice (spec 04 §3.1, spec 15 §3)
- **D-13:** **System document picker → real path.** First use and Settings > "Elegir otro" open Android's document picker (filtered to markdown/text MIME types). The returned URI is converted to a real filesystem path (external-storage documents provider → `/storage/emulated/0/...`), which is what `FileRepository.setActiveFile(path)` takes. A URI that cannot be resolved to a local path is rejected with a short message and the current file stays.
- **D-14:** **Only `.md` (case-insensitive) is accepted.** Any other name gets a short message; the current file stays (spec 15 §6). Cancelling the picker keeps the current file.

### Claude's Discretion
- Plan decomposition (roadmap suggests: navigation shell and states, views, actions and undo, creation and notes, tags, ritual, settings; glass/motion foundation likely first).
- UI test strategy (Compose UI tests on JVM/Robolectric vs instrumented on the Z Fold) — following the Phase 3 D-11 pattern of JVM-first plus a few device runs.
- UI strings in Spanish, taken from the specs where they give them ("Deshacer", "ver todas", "Ver qué pasó", "Hay N problemas de formato", "✓ hecho hoy", "no hay pendientes anteriores", "Elegir otro").
- Optimistic UI and its rollback on write failure (spec 06 §6 "La UI vuelve al estado anterior"), ViewModel/`StateFlow` shapes, navigation library or hand-rolled screen state.
- How the undo chain handles a discarded entry mid-chain (drop it and offer the next, with the warning).
- Exact MIME filter for the picker and URI-to-path conversion details.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project rules
- `CLAUDE.md` — spec-first rules (read order, stop on contradictions, update spec at the end, never invent requirements).
- `.spec/README.md`, `.spec/00-overview.md` (§5 SC-03, SC-04), `.spec/roadmap.md`.

### Section specs of this phase
- `.spec/05-views.md` — Pendientes, Terminadas, Migradas, Canceladas; edge cases §6.
- `.spec/06-task-actions.md` — circle, swipes, edit sheet, delete, undo, haptics.
- `.spec/07-create-entries.md` — `EntryComposer`, text rules, child creation.
- `.spec/08-notes.md` — Notas screen, edit / convert / delete.
- `.spec/09-tags.md` — chips, boolean filter, group-by-tag, stable colors.
- `.spec/10-migration-ritual.md` — ritual queue, decisions, "✓ hecho hoy".
- `.spec/14-foldable-layout.md` §3.1–§3.3, §3.5, §6 — outer layout, screens menu, rail hide on scroll, continuity.
- `.spec/15-settings.md` — all options and defaults, file switch.

### Design (now built in this phase, D-01..D-03)
- `.spec/01-design.md` — §3.1 glass tokens, §4 color roles, §5 type, §6 spacing/radii, §7 components, §8 animations/springs/haptics table, §9 states, §11 acceptance (verified in Phase 8).
- `.spec/research/glass-motion.md` — `GlassBackend` findings (native vs Haze measurements, no-blur fallback on API 31/32, overscroll notes).
- `.spec/decisions.md` — ADR-076 (two backends), ADR-103..107 (approved tokens), ADR-065/091 (rail hide), ADR-069 (haptic moments).

### Data, sync and architecture
- `.spec/02-architecture.md` §3–§6, §9 — layers, use cases, `AppContainer`, ViewModels, undo stack, data flows.
- `.spec/04-file-sync.md` §3.1–§3.2 (first use, recents), §3.5 (conflicts, "Ver qué pasó"), §3.7–§3.8 (external change, `.sync-conflict`), §6.
- `.spec/03-markdown-format.md` §3.7 (tags, union), §3.8–§3.9.1 (insertion, migration copy, relation), §3.9 (malformed + fixes), §3.11 (edits).
- `.spec/decisions.md` — ADR-044..059, 081, 084..094, 097, 101, 119..123, 134.

### Spec drift (D-12)
- `.planning/PROJECT.md` — "Pending Spec Corrections" table (#1..#6).
- `.spec/glossary.md`, `.spec/09-tags.md` §3.1/§6, `.spec/00-overview.md` §3, `.spec/08-notes.md` §2.

### Prior phase context
- `.planning/phases/03-insertion-and-atomic-file-i-o/03-CONTEXT.md` — D-05..D-08 (retry/discard/undo through pipeline), D-11 (testing pattern), D-13 (recents).
- `.planning/phases/02-parser-and-writer/02-CONTEXT.md` — D-12..D-14, D-16 (normalization, no-op edit, re-parse validation), D-15/D-18 (malformed fixes), D-19 (union), D-20 (unlisted transitions → this phase).
- `.planning/phases/01-glass-and-motion-research/01-CONTEXT.md` — D-14 (legibility first), D-15 (press feedback).
- `.planning/ROADMAP.md` — Phase 4 success criteria; boundary notes 2–4.
- `.planning/REQUIREMENTS.md` — Phase 4 requirement IDs.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt` — `start()`, `setActiveFile(path)`, `refresh()`, `startObserving()`/`stopObserving()`, `removeRecent(path)`, `write(action): WriteOutcome` (serialized). Use cases call `write`.
- `RepositoryState.kt` — `NotFound`, `ReadOnly`, `ReadFailed`, `Loaded(path, fingerprint, model)` map directly to the §9 states; `RepositoryEvent` (`Written`, `ExternalChange`, `ActionDiscarded(DiscardInfo)`) drives "Ver qué pasó" and reload; `WriteOutcome` (`Written`, `Rejected`, `Discarded`, `NotWritable(reason)`, `Failed`) drives rollback and messages; `RecentFile(path, available)`.
- `PreferencesStore.kt` (DataStore) — active file and recents; extend for theme, accent, left-handed, notifications, show-notes, recent-done count, last ritual date.
- `PermissionChecker` / `AndroidPermissionChecker`, `SyncConflictMatcher`, `Recents.kt`.
- `core` module — parser, `JournalModel`, edits with inverses, insertion, migrate/un-migrate, tag extraction, malformed fixes.

### Established Patterns
- Interfaces + JVM tests first, a few instrumented runs on the Z Fold to close the phase (Phase 3 D-11).
- `ui/theme/` is still the Android template (`Color.kt`, `Theme.kt`, `Type.kt`): replace it with the approved tokens.
- Version catalog has Compose BOM 2026.02.01, Material 3, coroutines, DataStore; no WindowManager, lifecycle-viewmodel-compose, navigation or Haze yet.

### Integration Points
- `MainActivity.kt` (template) becomes the single Compose entry; `AppContainer` in `di/`; use cases in `domain/`; screens under `ui/pending|done|migrated|cancelled|notes|migration|settings`, layout in `ui/layout/` (spec 02 §5).
- Use cases must be reusable by widget, tile, "Compartir" and shortcuts in Phases 6–7.

</code_context>

<specifics>
## Specific Ideas

- The user's live file is `~/documents/notas/bullet-journal.md` (Syncthing). Tests never read or write it; the real fixture under `core/src/test/resources/fixtures/private/` is git-ignored and never printed or committed.
- Day one shows roughly 117 format problems (27 indentation + ~90 headings, Phase 2 D-05/D-15): the "Hay N problemas de formato" banner and the fixes must be usable at that scale.
- Glass on the inner screen exceeds the 120 Hz budget even with native blur (p90 8.8 ms, ADR-103): acceptable for the stretched layout in Phase 4; Phase 5/8 revisit.

</specifics>

<deferred>
## Deferred Ideas

- Undo after reverse toggles (uncheck, un-migrate, un-cancel), edits and creation: offered and declined (D-07); stays out unless a future spec change adds it.
- `.markdown` extension support: declined (D-14).
- In-app glass file browser: declined in favor of the system picker (D-13).
- Ctrl+Z access to the undo stack → Phase 7 (DeX).

</deferred>

---

*Phase: 04-outer-screen-app*
*Context gathered: 2026-12-04*
