# Roadmap: dotmark

## Overview

dotmark is built in the order fixed by `.spec/roadmap.md` (ADR-080, ADR-098, ADR-100): the integrity of the user's markdown file comes first, the interface grows on top of it, and visual polish comes last. We start with the mandatory glass and motion research (it gates only the visual tokens), then prove the pure-Kotlin core — a parser and line-based writer whose round trip is byte-for-byte identical on the user's real file — then add insertion under the correct date and atomic, conflict-aware file I/O. With that safe foundation the outer-screen app delivers the whole daily BuJo workflow (views, actions, creation, notes, tags, migration ritual, settings); the inner screen, the widget, and the extras (Quick Settings tile, "Compartir", notifications, DeX) follow, and the frosted-glass finish closes the project. The overriding invariant in every phase: nothing outside the action's own lines is ever altered in the user's file.

Governing specs: `.spec/00-overview.md`, `.spec/roadmap.md`, and the section spec cited in each phase. All specs are Aprobado (2026-12-01, ADR-102). Requirements and traceability: `.planning/REQUIREMENTS.md`. Project context, decisions and pending spec corrections: `.planning/PROJECT.md`.

## Spec Mapping and Boundary Notes

**Phase numbering map (explicit).** `.spec/roadmap.md` numbers its phases 0–7 ("Fase N"). This roadmap numbers the same eight phases 1–8: **Phase N = Fase N-1**. Reason: GSD tooling treats a bare `Phase 0` as a pre-milestone sentinel (excluded from progress, stats and milestone-completion counts), so a literal Phase 0 would be invisible to tracking. Terminology rule used everywhere in `.planning/`: "Fase N" = spec roadmap, "Phase N" = this roadmap. Spec text that says "fases 1 y 2" (`.spec/testing.md` §6) means Phases 2 and 3.

- Phase 1 = Fase 0 — Glass and Motion Research
- Phase 2 = Fase 1 — Parser and Writer
- Phase 3 = Fase 2 — Insertion and Atomic File I/O
- Phase 4 = Fase 3 — Outer-Screen App
- Phase 5 = Fase 4 — Inner Screen
- Phase 6 = Fase 5 — Widget
- Phase 7 = Fase 6 — Quick Entry, Notifications and DeX
- Phase 8 = Fase 7 — Frosted Glass and Visual Polish

**Granularity.** There is no `config.json` in `.planning/` yet, so the default (standard, 4–6 phases) would apply; the 8 phases here are an explicit exception because the user-approved spec roadmap fixes this exact order and content. No phase was split or merged.

**Boundary notes — judgments the roadmapper made where the spec roadmap is coarse. Confirm with the user at planning time (`CLAUDE.md` rule 3); none was resolved by inventing behavior.**

1. **Migrate: writer tests vs insertion.** `.spec/testing.md` §4.3 lists migrate among the writer tests (Fase 1), but the migration copy (`.spec/03-markdown-format.md` §3.8.1) is part of §3.8, which the spec roadmap assigns to Fase 2. Phase 2 therefore covers single-line edits (EDIT-01 to EDIT-05) and Phase 3 covers migrate/un-migrate (INS-05).
2. **Spec 01 is assigned to Fase 7 as a whole**, but Phase 4 cannot run without the functional app states of `.spec/01-design.md` §9 (first use, loading, errors, banners) or the theme and accent choice that `.spec/15-settings.md` puts in Fase 3. Phase 4 delivers them (STATE-01, SET-01). **Updated 2026-12-04 (Phase 4 discussion, 04-CONTEXT D-01..D-04):** Phase 4 also builds the real frosted glass (`GlassBackend` with both native and Haze implementations), the approved tokens and the full `.spec/01-design.md` §8 motion and haptics catalogue, including the rubber-band overscroll, for every surface it creates. Phase 8 keeps DSGN-01..04 as verification and fixes of the `.spec/01-design.md` §11 criteria across all surfaces, including the ones Phases 5–7 add on the same `GlassBackend`.
3. **First-use screen vs repository.** `.spec/04-file-sync.md` §3.1 (explain, grant, choose file) is in Fase 2, but its screen is UI. The repository side (active file, recents, permission state) is Phase 3 (SYNC-01); the screen is Phase 4 (STATE-01).
4. **Cross-phase behaviors.** Left-handed mode is a setting stored in Phase 4 but its effect on the layout lands in Phase 5 (LAY-06). Notification times and activation are settings in Phase 4; rescheduling and the 9:00 ritual entry point land in Phase 7 (NOT-01, NOT-02). The widget highlight of a tapped task is delivered with the widget in Phase 6 (WID-02); a widget refresh after a file switch is WID-03. Overview success criteria SC-01 to SC-07 are assigned to the phase that completes each one.
5. **Phase 1 modifies `.spec/`** (it writes `.spec/research/glass-motion.md` and proposes tokens in spec 01 §3.1, §5, §6, §8). Per `CLAUDE.md` those changes need the user's approval. Phase 1 has no technical dependency on Phase 2 or 3, so code work is not blocked while the user reviews the tokens; Phase 4 and Phase 8 do depend on the approved tokens.
6. **Real fixture.** Closing Phase 2 (SC-01) needs the user's real fixture in `core/src/test/resources/fixtures/private/` (not versioned, ADR-079). It is not in the repository as of 2026-12-01. ADR-043 (line endings and encoding, agent-chosen) is to be reviewed against it.

**Pending spec corrections** (stale glossary/PRD wording vs later ADRs) are listed in `.planning/PROJECT.md` and need user approval; planning follows the ADRs.

## Phases

**Phase Numbering:**
- Integer phases (1, 2, 3): Planned milestone work (Phase N = spec roadmap Fase N-1)
- Decimal phases (2.1, 2.2): Urgent insertions (marked with INSERTED)

Decimal phases appear between their surrounding integers in numeric order.

- [x] **Phase 1: Glass and Motion Research** - Documented research and user-approved tokens before any glass, spacing, typography, spring or haptic value is fixed (Fase 0) (completed 2026-12-02)
- [x] **Phase 2: Parser and Writer** - Pure-JVM `core` that reads the journal and applies single-line edits, with a byte-for-byte round trip on the real file (Fase 1) (completed 2026-12-04)
- [x] **Phase 3: Insertion and Atomic File I/O** - Entries land under the right date; every write goes through one atomic, conflict-aware repository (Fase 2) (completed 2026-12-04)
- [x] **Phase 4: Outer-Screen App** - The full daily workflow on the closed Z Fold: views, actions, creation, notes, tags, ritual, settings (Fase 3) (completed 2026-12-05)
- [x] **Phase 5: Inner Screen** - Two-panel layout, fold/unfold continuity and left-handed mode (Fase 4) (completed 2026-12-08)
- [x] **Phase 05.1: Liquid Glass Navigation** (completed 2026-12-13)
- [x] **Phase 6: Widget** - Interactive Glance widget with pending tasks and quick entry (Fase 5) (completed 2026-12-15)
- [x] **Phase 06.1: Day sections and day filter** - Only today's notes in Pendientes, the other lists in sections by day, and a filter by day that combines with tags (INSERTED) (completed 2026-12-16)
- [ ] **Phase 7: Quick Entry, Notifications and DeX** - Quick Settings tile, "Compartir", daily notifications, DeX mouse, keyboard and multi-window (Fase 6)
- [ ] **Phase 8: Frosted Glass and Visual Polish** - Real blur behind `GlassBackend`, color roles, animation catalogue and design acceptance (Fase 7)

## Phase Details

### Phase 1: Glass and Motion Research
**Goal**: The look-and-feel decisions of the app rest on documented, user-approved research instead of guesses: how Liquid Glass behaves, how to reproduce frosted glass in Compose on both Z Fold screens, which springs and haptics to use, and the resulting spacing, radius, type, opacity and spring tokens.
**Depends on**: Nothing (first phase)
**Spec phase**: Fase 0 — `.spec/01-design.md` §8.1 (ADR-068, ADR-098). Spec done-when: `.spec/research/glass-motion.md` written and tokens approved.
**Requirements**: RSRCH-01, RSRCH-02
**Success Criteria** (what must be TRUE):
  1. `.spec/research/glass-motion.md` exists and covers the four research areas of `.spec/01-design.md` §8.1: Liquid Glass behavior, frosted glass in Compose (Haze vs `RenderEffect`, performance on the Z Fold's outer and inner screens, blur radii, tint, noise, borders, behavior over scrolling lists), motion (iOS spring response/damping mapped to Compose `spring(dampingRatio, stiffness)`, overscroll, durations) and haptics (`HapticFeedbackConstants` per moment of the §8 table with per-API alternatives).
  2. The resulting spacing, radii, type scale, opacities and spring tokens are written into spec 01 (§3.1, §5, §6, §8) as concrete proposed values.
  3. The user has reviewed and approved those tokens, and spec 01's Estado and date reflect it; until then no code fixes a glass, spacing, typography, spring or haptic value.
**Plans**: 7/7 plans complete (throwaway spike `spike-glass/` for the Haze-vs-native comparison and the feel session; deleted in 01-07, spike code is not product code)

Plans:
**Wave 1**
- [x] 01-01-PLAN.md — Tracer: spike module, glass backends (none/Haze/native), blur scene and measurement scripts (wave 1)
- [x] 01-02-PLAN.md — Desk research written into `.spec/research/glass-motion.md` with the device/session tables (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 01-03-PLAN.md — Spike scenes for springs, overscroll, press, reduce motion, haptics, glass look and pick logging (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 01-04-PLAN.md — Device connect and outer-screen measurement, device conditions and type baseline (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 01-05-PLAN.md — Inner-screen measurement, conclusions and the user's feel session (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 01-06-PLAN.md — Picks into the research doc and proposed token tables into spec 01 §3.1, §5, §6, §8 (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 01-07-PLAN.md — Per-group approval with ADRs, spec bookkeeping and spike removal (wave 6)

### Phase 2: Parser and Writer
**Goal**: The user's real journal can be read into a line model and every single-line action can be computed as an edit that touches only its own lines — proven on a pure Kotlin/JVM `core` module, with no UI, before anything can write to the real file.
**Depends on**: Nothing
**Spec phase**: Fase 1 — `.spec/03-markdown-format.md` (all, except §3.8 insertion), `.spec/testing.md` §4.1–§4.3. Spec done-when: byte-for-byte round trip with the real fixture; writer green.
**Requirements**: TEST-01, PARSE-01, PARSE-02, PARSE-03, PARSE-04, PARSE-05, PARSE-06, PARSE-07, SC-01, EDIT-01, EDIT-02, EDIT-03, EDIT-04, EDIT-05
**Success Criteria** (what must be TRUE):
  1. Parsing the user's real fixture and writing it back unchanged produces a byte-identical file, and so does every synthetic fixture (CRLF, mixed separators, no final newline, BOM, tabs and spaces, emojis, `==highlights==`, malformed lines) — a non-UTF-8 file is refused as read-only and never written.
  2. Each line of the fixtures is classified into exactly one type, with headings validated (two digits, matching weekday, existing date), states `[ ]` `[x]` `[>]` `[-]` `[/]` plus UNKNOWN (`[X]`, `[?]`) recognized, indentation and note/task hierarchy resolved, tags parsed with union inheritance, and the original-copy relation of a migrated task deduced from the file (found, not found, chains).
  3. Every writer action — toggle done, cancel and un-cancel, completing or cancelling a parent with pending children, edit, convert note to task, delete with children, fix a malformed entry or heading — changes exactly the expected lines (diff tests show nothing else changed), and applying its recorded inverse restores the previous content exactly.
  4. The `core` test suite (testing §4.1–§4.3) runs green locally on the JVM with no emulator; tests that need the real fixture are skipped, not failed, when it is absent; `.gitignore` excludes `fixtures/private/`.
**Plans**: 9/9 plans complete (02-03 and 02-09 have blocking user checkpoints; 02-09 must run in the main checkout, where the git-ignored real fixture exists)

Plans:
**Wave 1**
- [x] 02-01-PLAN.md — Tracer: `core` JVM module, lossless line codec and byte-exact round trip; all synthetic fixtures, fixture integrity and fuzz (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 02-02-PLAN.md — Edit primitives: line ops with expected content, all-or-nothing apply, exact inverse, shared diff test helpers (wave 2)
- [x] 02-03-PLAN.md — Spanish date tables and day-heading validation; user decision on trailing characters after the weekday (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 02-04-PLAN.md — Line classification, task states, indentation validity, own tags and original date (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 02-05-PLAN.md — Hierarchy, effective tags, dominant indent unit and migration copy relation (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 02-06-PLAN.md — State edits (toggle, cancel, un-cancel) and parent drag of pending descendants (wave 5)
- [x] 02-07-PLAN.md — Edit, convert note to task and delete with descendants, with shared text normalization and re-parse check (wave 5)
- [x] 02-08-PLAN.md — Format fixes: malformed entry (top level / child of previous) and malformed day heading (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 02-09-PLAN.md — Exhaustive action sweep on the real journal, ADRs and spec bookkeeping, user review (wave 6)

### Phase 3: Insertion and Atomic File I/O
**Goal**: New entries, child entries and migration copies are inserted under the correct date with the exact format, and every write reaches the user's file through one repository that re-reads, verifies, writes atomically and handles Syncthing conflicts — so the file cannot be corrupted or left half-written.
**Depends on**: Phase 2
**Spec phase**: Fase 2 — `.spec/03-markdown-format.md` §3.8 (incl. §3.8.1), `.spec/04-file-sync.md`, `.spec/testing.md` §4.4–§4.5. Spec done-when: insertion and repository tests green.
**Requirements**: INS-01, INS-02, INS-03, INS-04, INS-05, SYNC-01, SYNC-02, SYNC-03, SYNC-04, SYNC-05, SYNC-06, ARCH-01, SC-02
**Success Criteria** (what must be TRUE):
  1. An inserted entry lands under the right heading in every case of testing §4.4 — existing day (after the last non-empty line, first of duplicate headings), missing day at its chronological position with the blank-line block format, missing year before the first `# AAAA` with undated top content kept, 31 December to 1 January, empty file, malformed heading for today (correct one created, malformed one untouched) — and a diff shows no other line changed.
  2. Migrating a task turns the original and its pending subtasks into `[>]` and inserts the copy (parent, pending subtasks, child notes) under tomorrow; un-migrating restores them and deletes the copy only if it was not modified — all-or-nothing in one write, per `.spec/03-markdown-format.md` §3.8.1 and §3.9.1.
  3. Every write goes through a re-read, the conflict policy, a hidden `.<name>.dotmark-tmp` file and an atomic rename; a failure before the rename leaves the original untouched, an orphan temp is deleted at next start, and concurrent writes are serialized.
  4. A changed file is handled by action type (insertions retried; single-line changes retried only if the line is unchanged, else discarded with the data for "Ver qué pasó"; compound actions all-or-nothing); external changes are detected on open, on resume and by a file-and-directory observer without reloading for the app's own writes; `.sync-conflict` files of the active file are reported and never touched.
  5. The repository tests (testing §4.4–§4.5) pass locally, a 10,000-line synthetic file parses without perceptible delay, and there is no write path outside the repository.
**Plans**: 12/12 plans complete (Phase 2 must be executed first; 03-09 and 03-10 have blocking user checkpoints; 03-09 needs the Z Fold over adb and one real Syncthing round trip; 03-10 must run in the main checkout, where the git-ignored real fixture exists; 03-11 and 03-12 were split out of 03-03 and 03-07 to keep each plan inside its budget and run in waves 2 and 4)

Plans:
**Wave 1**
- [x] 03-01-PLAN.md — Tracer: insertion under the target date (existing day, new day, new year, empty file, child entries, dominant line ending) with re-parse check (wave 1)
- [x] 03-02-PLAN.md — Tracer: app depends on core; `FileOps` seam, hidden temp + atomic rename writer, SHA-256 fingerprint, `.stignore` rule in README (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 03-03-PLAN.md — Recents (last 5) and active file in DataStore, in-memory store for repository tests (wave 2)
- [x] 03-11-PLAN.md — All files access declaration and checker, `.sync-conflict` name matcher (wave 2)
- [x] 03-04-PLAN.md — Migrate: original side to `[>]`, copy block under tomorrow as one compound edit (wave 2)
- [x] 03-05-PLAN.md — Actions and conflict resolver: re-find by content in the same day, ordinal among duplicates, whole-block check, undo re-targeting, "Ver qué pasó" data (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 03-06-PLAN.md — Un-migrate with identical-copy rule, same-day copy relation (OQ1), migrate/un-migrate/child actions, real-fixture and fuzz sweeps (wave 3)
- [x] 03-07-PLAN.md — `FileRepository`: tracer write pipeline, off-main read with fingerprint, read states, permission, recents, conflict names, 10,000-line JVM smoke (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 03-12-PLAN.md — `FileRepository` write side: conflict policy on changed files, serialization, cancellation, I/O failure, no-op writes, undo, orphan temp cleanup (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 03-08-PLAN.md — External-change observer (debounced, re-armed, own writes ignored), Android `FileObserver` adapter, ARCH-01 guard, repository diff test for every action (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 03-09-PLAN.md — Z Fold instrumented run: shared-storage rename, real observer, permission and revocation, 10,000-line timing, Syncthing round trip (wave 6)

**Wave 7** *(blocked on Wave 6 completion)*
- [x] 03-10-PLAN.md — Full gate on the real journal, ADRs and spec 03/04/06/testing bookkeeping, user review (wave 7)

### Phase 4: Outer-Screen App
**Goal**: On the closed Z Fold the user can run the whole daily bullet-journal workflow against the real file — see tasks and notes, create, edit, complete, migrate, cancel, delete and undo, filter by tag, walk the migration ritual and change settings — with the actions reachable by thumb.
**Depends on**: Phase 1, Phase 3
**Spec phase**: Fase 3 — `.spec/05-views.md`, `.spec/06-task-actions.md`, `.spec/07-create-entries.md`, `.spec/08-notes.md`, `.spec/09-tags.md`, `.spec/10-migration-ritual.md`, `.spec/14-foldable-layout.md` §3.1–§3.3, `.spec/15-settings.md`, plus the functional states of `.spec/01-design.md` §9 (see boundary notes 2 and 3). Spec done-when: acceptance criteria of each spec.
**Requirements**: ARCH-02, VIEW-01, VIEW-02, VIEW-03, ACT-01, ACT-02, ACT-03, ACT-04, ACT-05, CRE-01, CRE-02, CRE-03, NOTE-01, NOTE-02, NOTE-03, TAG-01, TAG-02, TAG-03, RIT-01, RIT-02, LAY-01, LAY-02, LAY-03, SET-01, SET-02, STATE-01, SC-03, SC-04
**Success Criteria** (what must be TRUE):
  1. First launch explains why full storage access is needed, takes the user to grant it and to choose the `.md`; afterwards the app always opens on Pendientes, shows each state of `.spec/01-design.md` §9 when it applies (loading, empty, empty by filter, no permission, file not found, read/write error, read-only, discarded-write notice with "Ver qué pasó", `.sync-conflict` warning, "Hay N problemas de formato" banner), and an edit made in nvim and synced by Syncthing appears on opening the app, or immediately if it is open.
  2. From the screens menu the user reaches Pendientes (all pending and unknown tasks plus migrated originals whose copy is still pending, newest first, original date under each task, children under their parent, each day's notes, N recent done tasks and a "ver todas" button), Terminadas, Migradas, Canceladas and Notas — each a flat list with the original dates and the empty states of the spec.
  3. The user can complete a task by its circle, edit it by tapping its text (change text and tags, add a one-level child, delete with children and no confirmation), migrate or un-migrate by swiping right, cancel or un-cancel by swiping left, and undo each of these with "Deshacer", with haptic feedback and with each action changing only its expected lines; "+" creates a task or note under today in the exact format (tags uppercased, line breaks turned into spaces, empty text not confirmable); notes are edited, converted to tasks (date kept) and deleted from their edit sheet only, with no swipe.
  4. The user can filter any entry screen by tags (included AND/OR, excluded NOT; per screen, not remembered), switch group-by-tag mode with stable per-tag colors, and walk the migration ritual (all earlier first-level pending tasks, most recent first, migrate / cancel / done, no skip, exit midway, "✓ hecho hoy" afterwards), each decision written immediately.
  5. The closed-fold layout is a full-screen list with no bottom bar, a separate "+" and a rail (screens, filter, settings) at the bottom right that hides on scrolling down and returns on scrolling up or stopping, and the settings screen offers every option with its default (including switching the active file), applying changes immediately and keeping them between sessions.
**Plans**: 22/22 plans complete (04-02 has a blocking user checkpoint with questions a–i that gate 04-06, 04-08, 04-13, 04-15, 04-16, 04-17 and 04-18; 04-19 is not autonomous: it needs the Z Fold over adb and a person for the device checks; 04-22 is numbered after 04-21 but runs in wave 2; waves 4–12 are sequential because AppViewModel and AppRoot are shared)
**UI hint**: yes

Plans:
**Wave 1**
- [x] 04-01-PLAN.md — Tracer: AppContainer, AppViewModel and AppRoot; one pending row tapped to `[x]` through the verified pipeline; Robolectric setup; architecture guards (wave 1)
- [x] 04-02-PLAN.md — Spec-first gate: ADR-137..143 for D-06..D-10, Q8, D-13/D-14; user checkpoint on questions a–i; answers recorded as ADRs and in specs (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 04-03-PLAN.md — Theme (Catppuccin roles, accents, type, tokens) and the swappable glass backends with GlassSurface (wave 2)
- [x] 04-04-PLAN.md — Motion: springs, reduce motion, haptics, press feedback, rubber-band overscroll (wave 2)
- [x] 04-05-PLAN.md — UndoStack and task-state use cases (complete, migrate, cancel and their inverses, delete, undo chain) (wave 2)
- [x] 04-06-PLAN.md — Projections for the five lists, date label, format problems (wave 2)
- [x] 04-20-PLAN.md — D-12 spec-drift corrections (glossary, 09, 00, 08), approval ADR, PROJECT.md table cleared (wave 2)
- [x] 04-22-PLAN.md — App entry and lifecycle: DotmarkApp owns the AppContainer, MainActivity hosts AppRoot, observe the file only while started (SC-03) (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 04-07-PLAN.md — Settings model and preferences, picker path resolver (wave 3)
- [x] 04-08-PLAN.md — Tag filter, grouping, colors, available tags and the ritual queue (wave 3)
- [x] 04-09-PLAN.md — Entry use cases: create, child, edit, convert, format fixes, file switch (wave 3)
- [x] 04-10-PLAN.md — Row components and the D-06 swipe row (wave 3)
- [x] 04-11-PLAN.md — Shell: glass rail and "+", hide on scroll, screens menu, navigation and back (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 04-12-PLAN.md — Entry lists, empty states, recent done, loading, `.sync-conflict` and format banners (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 04-13-PLAN.md — Optimistic gestures, undo notice chain, rollback and "Ver qué pasó" (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 04-14-PLAN.md — EntryComposer, TagField, EditSheet, format fixes and the "Problemas de formato" list (wave 6)

**Wave 7** *(blocked on Wave 6 completion)*
- [x] 04-15-PLAN.md — Tag filter sheet, active filter row, group-by-tag, empty by filter (wave 7)

**Wave 8** *(blocked on Wave 7 completion)*
- [x] 04-16-PLAN.md — Migration ritual screen, MigrationCard, sixth menu entry and "✓ hecho hoy" (wave 8)

**Wave 9** *(blocked on Wave 8 completion)*
- [x] 04-17-PLAN.md — Settings screen, live theme, file switch with recents and picker, notification permission (wave 9)

**Wave 10** *(blocked on Wave 9 completion)*
- [x] 04-18-PLAN.md — First use and the no-permission, not-found, read-error and read-only states (wave 10)

**Wave 11** *(blocked on Wave 10 completion)*
- [x] 04-19-PLAN.md — Z Fold device run: instrumented end-to-end and picker path tests, human checks (wave 11)

**Wave 12** *(blocked on Wave 11 completion)*
- [x] 04-21-PLAN.md — Spec bookkeeping: criteria, Estado, code-name ADR, validation map (wave 12)

### Phase 5: Inner Screen
**Goal**: On the unfolded Z Fold the app uses the width with two panels, and folding or unfolding the phone keeps the user exactly where they were; left-handed users get the mirrored layout.
**Depends on**: Phase 4
**Spec phase**: Fase 4 — `.spec/14-foldable-layout.md` §3.4–§3.6. Spec done-when: two panels, continuity and left-handed mode.
**Requirements**: LAY-04, LAY-05, LAY-06, SC-06, SC-07
**Success Criteria** (what must be TRUE):
  1. Unfolded, the app shows two panels with a fixed 1/3 – 2/3 proportion: the left panel lists Screens (the ritual showing "✓ hecho hoy" when due), Tags (tap applies that tag's filter), Dates (one dimmed month calendar: days with entries ringed by a glowing circle, arrows only between months with entries, tap shows only that day's entries; ADR-208) and Recent files (shown by file name, with the parent folder when names repeat; tap switches the active file; ADR-209); the right panel shows the selection and settings open there; the rail (Pantallas, Filtrar, Configuración) sits in the left panel and "+" in the right panel (ADR-211).
  2. Folding or unfolding keeps the current screen, scroll position, selection, active filter and any open sheet; closing returns to one panel with what was in the right panel; a swipe in progress is cancelled without writing; if the left-panel selection disappears from the file the app returns to Pendientes without filter.
  3. Left-handed mode moves "+", the rail, the screens-menu side and the ritual's thumb-zone buttons to the left on the outer screen; on the inner screen the panels mirror and the rail goes with the navigation panel to the right while "+" sits at the bottom left of the content pane (ADR-211), so the main actions are within reach of the right or the left thumb.
**Plans**: 17/17 plans complete (05-09 is not autonomous: it needs the Z Fold over adb and a person for the fold, thumb and frame-budget checks, and its Task 2 frame measurement waits for 05-17 so it measures the final left panel; 05-11 is not autonomous: it asks the user the open questions of the 2026-12-07 change requests in 05-CONTEXT-ADDENDUM.md; most waves are sequential because AppViewModel, AppRoot and NavPane are shared)
**UI hint**: yes

Plans:
**Wave 1**
- [x] 05-01-PLAN.md — Tracer: androidx.window pane classifier (600 x 600 dp, Q1 = B), AdaptiveRoot with the fixed content slot, glass NavPane with Pantallas; panel tap shows the screen; continuity proof (wave 1)
- [x] 05-02-PLAN.md — Spec-first gate: ADR-181..207 for D-01..D-16, the UI-SPEC answers and planning readings; wording in specs 14, 10, 09 and 01 (wave 1)
- [x] 05-03-PLAN.md — Domain: Projections.day, daysWithEntries by month and the month label (TDD) (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 05-04-PLAN.md — Day view: ViewKey refactor, Screen.Day, days index, vanished-day rule, Fechas section (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 05-05-PLAN.md — Tags section: onTagTap (D-05..D-07), remembered panel tag (Q4), filled and outlined chips (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 05-06-PLAN.md — Left-handed mode: ThumbSide; mirrored "+", rail, menu, ritual buttons, inner panes and sheet origins; Q2 notice padding (wave 4)
- [x] 05-07-PLAN.md — Recents section shared with Settings, panel around the ritual and settings (D-13), inert under overlays (Q10), ReadOnly and 234 dp layout (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 05-08-PLAN.md — Continuity: the full fold/unfold table (sheets, widths, day view, filters, menu, swipe, ritual, undo) as tests (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 05-09-PLAN.md — Z Fold device run: InnerScreenInstrumentedTest, frame budget of the two-pane glass (A5), fold/unfold and thumb-reach human checks (wave 6; Task 1 passed, Task 2 runs after 05-17 and before 05-10)
- [x] 05-11-PLAN.md — Change-request spec gate 1: user answers to Q1–Q9, ADR-208..212 for C-01..C-04 and readings, LAY-04/LAY-06 and SC wording (wave 6)

**Wave 7** *(blocked on Wave 6 completion)*
- [x] 05-12-PLAN.md — Change-request spec gate 2: wording in specs 14, 01, 03, 04, 15, testing, glossary and the 05-UI-SPEC amendments (wave 7)

**Wave 8** *(blocked on Wave 7 completion)*
- [x] 05-13-PLAN.md — C-02: recents by file name in the settings and the panel, folder when names repeat (recentLabels, TDD) (wave 8)
- [x] 05-14-PLAN.md — C-03 core: FixEdits.fixAll batch and the all-or-nothing BatchAction FIX_ALL (TDD, byte-integrity proofs) (wave 8)

**Wave 9** *(blocked on Wave 8 completion)*
- [x] 05-15-PLAN.md — C-01: Fechas as one month calendar (MonthCalendar TDD, DatesCalendar, panel tests moved) (wave 9)
- [x] 05-16-PLAN.md — C-03 UI: "Corregir todo" in the format list, one confirmation, one verified write without Deshacer (wave 9)

**Wave 10** *(blocked on Wave 9 completion)*
- [x] 05-17-PLAN.md — C-04: the rail in the navigation panel on the inner screen, "+" in the content pane, left-handed mirror, hide on panel scroll, continuity (wave 10)

**Wave 11** *(blocked on Wave 10 and the 05-09 Task 2 re-run)*
- [x] 05-10-PLAN.md — Close Phase 5 in the specs: ticked criteria (change requests included), code-name ADR, glossary, validation map (wave 11)

### Phase 05.1: Liquid Glass Navigation (INSERTED)

**Goal**: Navigation follows the Liquid Glass language on both Z Fold screens: on the closed screen the sections live in one floating vertical capsule with a glass pill that slides to the active section (tap or vertical drag on the capsule), Filtros, Configuración and "+" are separate glass circles, and nothing reserves a column over the list; on the open screen the same controls become the glass sidebar (the "Pantallas" list with the same pill, filters inline in Tags, a gear in the header) and nothing floats over it.
**Depends on:** Phase 5
**Spec phase**: request and user decisions D1–D7 in `.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST.md`; amends `.spec/14-foldable-layout.md`, `.spec/01-design.md` and ADR-065/166/170/188/189/192/211 (new ADRs supersede them, spec first and user-approved before code).
**Requirements**: NAV-01, NAV-02, NAV-03, NAV-04, NAV-05, NAV-06, NAV-07, NAV-08, NAV-09, NAV-10, NAV-11, NAV-12, NAV-13, NAV-14, NAV-15, NAV-16, NAV-17, NAV-18, NAV-19, NAV-20, NAV-21, NAV-22, NAV-23, NAV-24, NAV-25, NAV-26, NAV-27, NAV-28, MORPH-01, MORPH-02, MORPH-03, MORPH-04, MORPH-05, MORPH-06, MORPH-07, MORPH-08, MORPH-09, MORPH-10, MORPH-11, MORPH-12, MORPH-13, MORPH-14, MORPH-15, MORPH-16, MORPH-17, MORPH-18, MORPH-19, MORPH-20, MORPH-21, MORPH-22, MORPH-23, MORPH-24, MORPH-25, MORPH-26, MORPH-27, MORPH-28, PANEL-01, PANEL-02, PANEL-03, PANEL-04, PANEL-05, PANEL-06, PANEL-07, PANEL-08, PANEL-09, PANEL-10
**Success Criteria** (what must be TRUE):
  1. On the closed screen the sections Pendientes, Notas and Terminadas are always visible in one vertical capsule with a "Más" button for Migradas, Canceladas and Ritual; tapping or dragging vertically on the capsule changes section, the pill slides (spring, ~400 ms, slight stretch) and follows the finger during a drag, and the list slides vertically in the same direction; the ≡ screens menu is gone; row swipes still migrate and cancel.
  2. Filtros and Configuración are separate glass circles at the top, the capsule and "+" at the bottom within thumb reach, all floating over the list (only a small edge padding), all mirrored in left-handed mode, all hiding on scroll down and returning on scroll up or stop, every target 48 dp with a label.
  3. On the open screen (chosen by window width, so split screen works) no floating capsule is shown; the sidebar is a floating glass panel whose "Pantallas" list carries the same sliding pill (no fixed bar), filters expand inline in the Tags block, Configuración is a gear in the header, "+" stays at the content pane's bottom corner; nothing overlaps the sidebar, so the "Fechas" calendar is fully tappable (gap G-05-1: `InnerScreenInstrumentedTest` passes 5/5 on the device).
  4. The active section and the pill position survive folding and unfolding; all filter, settings and entry-creation behaviour is unchanged and the file-integrity tests stay green.
  5. Any discarded fix from the "Problemas de formato" list ("Corregir todo", a heading fix, "Pasar a nivel superior" or "Hacer subtarea de la anterior") closes the list so "Ver qué pasó" is visible (ADR-221, extended by ADR-232), with a test.
  6. Everything that opens is born from the control that opened it and shrinks back into it, as one glass surface and with one mechanism (spec 18): menus, panels and full screens, with the back gesture under the finger, reversible half way, a short fade with reduce motion; section changes keep the slide, no logic changes and nothing is written.
  7. The create and edit panel follows the user's mockup (spec 06 §3.4): the tags are one scrolling row of coloured pills that can be assigned, removed, searched and created, the actions are buttons in two columns, a pending task can become a note (and a note a task) with "Deshacer" and only its own line changed, and "Borrar" asks for confirmation in a panel born from the button.
**Plans:** 32/32 plans complete

Plans:
- [x] 05.1-01-PLAN.md — Tracer: ListFrame with the vertical section slide (SectionSlots, one list slot, non-section cross-fade)
- [x] 05.1-02-PLAN.md — ADR-221: any discarded fix closes the "Problemas de formato" list
- [x] 05.1-03-PLAN.md — Inline filter in the sidebar ("Filtros" with include/exclude, Y/O, group by tag)
- [x] 05.1-04-PLAN.md — Tokens: press.scale.control 0.92 and glass.shadow on GlassSurface
- [x] 05.1-05-PLAN.md — Floating glass sidebar with fixed header and gear; panel rail removed; G-05-1 JVM half
- [x] 05.1-06-PLAN.md — LiquidPill and SectionIndicatorState; sidebar "Pantallas" rows carry the pill
- [x] 05.1-07-PLAN.md — Filtros and Configuración glass circles with ControlsPlacement (top, above capsule, hidden)
- [x] 05.1-08-PLAN.md — SectionCapsule with project icons replaces the rail; "+" at 0.92 with shadow
- [x] 05.1-09-PLAN.md — "Más" popover replaces the screens menu
- [x] 05.1-10-PLAN.md — Capsule drag with nearest-segment release and the "gota" stretch
- [x] 05.1-11-PLAN.md — Uniform 64 dp list inset on one pane, mirrored left-handed
- [x] 05.1-12-PLAN.md — Cross-cutting proofs: removal, no new dependency, accessibility, integrity, continuity
- [x] 05.1-16-PLAN.md — Morph host with no users, and Gate A: list scroll with and without it on the Fold (over the ADR-220 figure; the user accepted it, ADR-237) (wave 8)
- [x] 05.1-17-PLAN.md — Tracer: the "+" becomes the composer and comes back; fade and short scale; reduce motion (wave 9)
- [x] 05.1-18-PLAN.md — Interruption, the predictive back gesture and a fold in the middle of a flight (wave 10)
- [x] 05.1-19-PLAN.md — A card becomes its edit panel, with its text and tags travelling (asks only if they cannot travel) (wave 11)
- [x] 05.1-20-PLAN.md — Scrim blur behind one token (removed in 05.1-21), and safe tap and hand modes for the frame script (wave 12)
- [x] 05.1-21-PLAN.md — Fold review of the first two morphs: the user chose no scrim blur and a short scale of 0.92 (ADR-238) (wave 13)
- [x] 05.1-28-PLAN.md — Panel: a pending task becomes a note and back, saving what was typed, with "Deshacer" (wave 14)
- [x] 05.1-29-PLAN.md — Panel: the tags as one row of pills; only what is committed is a tag (wave 15)
- [x] 05.1-30-PLAN.md — Panel: the buttons in two columns, their icons and the foot (wave 16)
- [x] 05.1-31-PLAN.md — Panel: "Borrar" asks for confirmation, the first stacked surface (wave 17)
- [x] 05.1-32-PLAN.md — Device: the user reviews the panel on the Fold against their mockup (needs the user) (wave 18)
- [x] 05.1-22-PLAN.md — "Más" and the Filtros popover, anchored; the inline Filtros unfolds (wave 19)
- [x] 05.1-23-PLAN.md — The format list and its confirmations, stacked (wave 20)
- [x] 05.1-24-PLAN.md — "Ver qué pasó", the time picker and the child composer (asks only if the last cannot be built) (wave 21)
- [x] 05.1-25-PLAN.md — Full screen: Configuración and, on one pane, the ritual (asks only if its row cannot be the origin) (wave 22)
- [x] 05.1-26-PLAN.md — Full screen: a day of "Fechas" (separable; asks only if it cannot be built) (wave 23)
- [x] 05.1-27-PLAN.md — Sweep: no opening keeps its old animation; accessibility, fold, integrity, reduce motion (wave 24)
- [x] 05.1-13-PLAN.md — Device: the user picks the glass.shadow value on the Fold, on rebuilt candidates (needs the user) (wave 25)
- [x] 05.1-14-PLAN.md — Device: G-05-1 5/5, device review of the navigation and the morph, frame re-measurement (needs the user) (wave 26)
- [x] 05.1-15-PLAN.md — Spec close-out: specs 17 and 18 Implementado, the panel in specs 03/06/07/08/09, ADRs, specs 01/14, validation map, requirements (wave 27)

### Phase 6: Widget
**Goal**: The user can see and tick off their next pending tasks from the home screen and jump into quick entry without opening the app.
**Depends on**: Phase 4
**Spec phase**: Fase 5 — `.spec/12-widget.md`. Spec done-when: acceptance criteria met.
**Requirements**: WID-01, WID-02, WID-03
**Success Criteria** (what must be TRUE):
  1. A Glance widget of at least 2x2, resizable, lists at most 5 first-level pending tasks, most recent first, with scroll when they do not fit, on a solid background in the app's panel colour that follows the app's light or dark theme (ADR-258).
  2. Ticking a task's checkbox marks it done without opening the app and the task disappears immediately; if the write is discarded by the verified pipeline the task reappears.
  3. The widget's add button opens the app on the composer; tapping a task opens Pendientes scrolled to that task with a brief highlight; with no permission or file the widget says so and opens initial setup; with no pending tasks it shows an empty state with the add button.
  4. The widget refreshes after any write, when the app opens or returns, when the active file is switched and on external changes detected while the app is open; with the app closed it may show the last known state.
**Plans**: 9/9 plans complete (06-01 and 06-08 are not autonomous: they need the Z Fold over adb and a person, on the journal copy only; 06-01 is the Glance spike and the phase's tracer; 06-09 closes the specs after the device review)
**UI hint**: yes

Plans:
**Wave 1**
- [x] 06-01-PLAN.md — Tracer and Glance spike: the journal's first-level pending tasks in a home-screen widget from a cold process; placed on the Fold, debug and release (needs the user) (wave 1)
- [x] 06-03-PLAN.md — The app side of the widget's taps: WidgetRequest intents, MainActivity hand-off once, "+" opens the composer, tasks and «+N más» open Pendientes (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 06-02-PLAN.md — Pure widget content: overflow, tags, pending subtasks, the app's keys, and the render-time tap reference with its codec (wave 2)
- [x] 06-04-PLAN.md — Pendientes scrolls to a task opened from the widget and flashes it once (fade 180 ms, hold 600 ms) (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 06-05-PLAN.md — The widget's look and states: rows, "+", «+N más», Compact and Regular, empty, loading and messages, palette in three themes, TalkBack (wave 3)
- [x] 06-06-PLAN.md — Refresh: one in-process collector on the repository state and settings, the refresh on resume, widget/ under the no-logging guard (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 06-07-PLAN.md — The tick: done glyph, fresh re-find of the drawn line, the app's use case on its own undo stack, byte-for-byte and stale-file tests (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 06-08-PLAN.md — Device review on the Z Fold: sizes, themes, ticks, taps, highlight, readings and proposed values (needs the user) (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 06-09-PLAN.md — Spec close-out: spec 12 Implementado, widget criteria of specs 05, 04 and testing.md, ADR-261 and ADR-262 (ADR-259 and ADR-260 went to the Fold review's own decisions), requirements, stale translucent text (wave 6)

### Phase 06.1: Day sections and day filter (INSERTED)

**Goal**: Pendientes shows every pending task but only today's notes, the other lists are read day by day, and any list can be narrowed by day and by tag at once.
**Depends on:** Phase 6
**Spec phase**: request and user answers A to F in `.planning/phases/06.1-day-sections-and-day-filter/06.1-REQUEST.md`; amends `.spec/05-views.md`, `.spec/08-notes.md`, `.spec/09-tags.md` and `.spec/14-foldable-layout.md` (new ADRs, spec first and user-approved before code).
**Requirements**: TBD
**Success Criteria** (what must be TRUE):
  1. Pendientes shows the pending tasks of every day and only today's first-level notes, also when today has no task; a note that hangs from a task stays under it.
  2. Notas, Terminadas, Migradas and Canceladas are split into sections with one heading per day, newest first, and their entries no longer repeat the date.
  3. The filter offers «Hoy», «Ayer», «Últimos 7 días» and a calendar for one day or a range, and combines with the tag filter; the tag filter itself does not change.
  4. A migrated task appears once in Pendientes, as its pending copy; the `[>]` original is seen only in Migradas, and what migrating writes to the file does not change.
  5. Terminadas, Migradas and Canceladas show only tasks, with the notes that hang from them; the renamed notes setting only turns today's notes in Pendientes on or off.
  6. Nothing is written to the file by these changes and the file-integrity tests stay green.
**Plans:** 10/10 plans complete

Plans:
**Wave 1**
- [x] 06.1-01-PLAN.md — Spec text of the phase: ADR-264 and the amended specs, as a draft, then the user's approval before any code (needs the user) (wave 1)

**Wave 2** *(blocked on Wave 1 completion)*
- [x] 06.1-02-PLAN.md — Tracer: «Ayer» from the popover narrows Terminadas to its day section; day headings in the four lists (wave 2)

**Wave 3** *(blocked on Wave 2 completion)*
- [x] 06.1-03-PLAN.md — "Today" follows the date: on every return to the app and at midnight (wave 3)

**Wave 4** *(blocked on Wave 3 completion)*
- [x] 06.1-04-PLAN.md — What each list holds: today's notes only and no migrated original in Pendientes, only tasks in the state lists, recent done by day (wave 4)

**Wave 5** *(blocked on Wave 4 completion)*
- [x] 06.1-05-PLAN.md — The calendar for one day or a range in the popover, and «Quitar día» (wave 5)

**Wave 6** *(blocked on Wave 5 completion)*
- [x] 06.1-06-PLAN.md — «Notas de hoy» without dates, the message when no task is left, and the new name of the setting (wave 6)

**Wave 7** *(blocked on Wave 6 completion)*
- [x] 06.1-07-PLAN.md — The day filter in the sidebar, applied at once; none in the view of a day (wave 7)

**Wave 8** *(blocked on Wave 7 completion)*
- [x] 06.1-08-PLAN.md — The day filter per screen, with the sidebar's tags, the fold and the widget's taps; proof that nothing is written (wave 8)

**Wave 9** *(blocked on Wave 8 completion)*
- [x] 06.1-09-PLAN.md — Review on the Z Fold, closed and open, and the values the user changes (needs the user) (wave 9)

**Wave 10** *(blocked on Wave 9 completion)*
- [x] 06.1-10-PLAN.md — Spec close-out: the specs Implementado, ADR-265, the validation map (wave 10)

### Phase 7: Quick Entry, Notifications and DeX
**Goal**: With the app already functional, the user can capture from anywhere (Quick Settings tile, "Compartir"), get the three daily reminders, and use the app fully with mouse, keyboard and several windows in Samsung DeX.
**Depends on**: Phase 4, Phase 5
**Spec phase**: Fase 6 (ADR-080) — `.spec/11-quick-entry.md`, `.spec/13-notifications.md`, `.spec/16-dex-keyboard.md`. Spec done-when: acceptance criteria met.
**Requirements**: QE-01, QE-02, NOT-01, NOT-02, DEX-01, DEX-02, DEX-03, SC-05
**Success Criteria** (what must be TRUE):
  1. Tapping the Quick Settings tile opens the app on the composer, and sharing text or a link from another app to dotmark opens the composer (on task) pre-filled with it; confirming inserts the entry under today in the correct format on the outer or inner screen; with no configured file the composer does not open, a message leads to setup and nothing is written.
  2. Three daily notifications arrive by default at 9:00, 14:00 and 19:00 with generic text, each can be disabled and retimed in settings (which reschedules it), the 9:00 one opens the migration ritual and the others open Pendientes, they keep working after a reboot or an app update, and a denied notification permission leaves the app working with settings indicating it.
  3. In DeX the app runs in resizable windows with visible hover; right-click on an entry opens a context menu with mark/unmark, migrate, cancel, edit, add child and delete; dragging a row with the mouse imitates swipe right (migrate) and left (cancel) with the same threshold.
  4. The whole app is navigable by keyboard with visible focus using the approved vim-style and conventional shortcuts (including `?` for the help dialog), and single-letter shortcuts never fire while typing in a text field.
  5. Several dotmark windows can be open in DeX sharing the same active file, a change in one shows in the others, and switching file in one switches it in all.
**Plans**: TBD
**UI hint**: yes

### Phase 8: Frosted Glass and Visual Polish
**Goal**: The app looks and moves as designed: real frosted glass over content, the Catppuccin Mocha color roles in light and dark, system typography, and the fluid, haptic-backed animations of the design table — using the tokens the user approved in Phase 1.
**Depends on**: Phase 1, Phase 7
**Spec phase**: Fase 7 — `.spec/01-design.md`. Spec done-when: design acceptance criteria (§11) met.
**Requirements**: DSGN-01, DSGN-02, DSGN-03, DSGN-04
**Success Criteria** (what must be TRUE):
  1. The rail, "+", screens menu, sheets (composer, edit, filter), context menus, notices and the inner screen's left panel show real blur behind a translucent tint with a subtle border and rounded corners, legible over scrolling content, and switching between the Haze and native `GlassBackend` implementations changes a single point in the code; the widget keeps its solid panel-colour background with rounded corners and no glass (ADR-258).
  2. Light, dark and automatic themes follow the color-role tables of `.spec/01-design.md` §4.2–§4.3 (light uses Mocha accents as fills with dark content), the accent is configurable with Mauve as default, text uses system typography at the approved scale, original dates are smaller in Subtext0, recent done tasks are Overlay1 and struck through, migrated tasks show the arrow, unknown ones the generic icon, and every touch target is at least 48dp.
  3. Animations and haptics follow the `.spec/01-design.md` §8 table with the approved spring tokens — marking, swipe thresholds, migrate, new entry, sheets and menus from their origin, the bouncy rail, screen transitions, fold/unfold without jumps, animated external reload without flicker, ritual cards, highlight flash and undo — and the system's reduce-animations preference is respected.
  4. Every acceptance criterion of `.spec/01-design.md` §11 is met and the implemented tokens are the ones approved in Phase 1.
**Plans**: TBD
**UI hint**: yes

## Progress

**Execution Order:**
Phases execute in numeric order: 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 (Phase 1 and Phases 2–3 have no technical dependency on each other; Phases 4 and 8 need the approved Phase 1 tokens)

| Phase | Plans Complete | Status | Completed |
|-------|----------------|--------|-----------|
| 1. Glass and Motion Research | 7/7 | Complete    | 2026-12-02 |
| 2. Parser and Writer | 9/9 | Complete    | 2026-12-04 |
| 3. Insertion and Atomic File I/O | 12/12 | Complete    | 2026-12-04 |
| 4. Outer-Screen App | 22/22 | Complete    | 2026-12-05 |
| 5. Inner Screen | 17/17 | Complete    | 2026-12-08 |
| 6. Widget | 9/9 | Complete    | 2026-12-15 |
| 7. Quick Entry, Notifications and DeX | 0/TBD | Not started | - |
| 8. Frosted Glass and Visual Polish | 0/TBD | Not started | - |
