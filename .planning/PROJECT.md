# dotmark

## What This Is

dotmark is a native Android app (Kotlin + Jetpack Compose, Glance widget, WindowManager) that reads a user-chosen markdown file — a bullet journal ("BuJo") kept in sync with Syncthing and also edited on the PC with nvim — and shows its tasks and notes as a list in the style of iPhone Reminders or Todoist. From the app the user can view, create, edit, delete and change the state of entries, and every change is written back into the same markdown file in the correct format. The file is the single source of truth: no database, no backend, no accounts.

Built for one person (the author) on a Samsung Galaxy Z Fold (outer and inner screen), also usable in Samsung DeX. Frosted-glass look (inspired by Liquid Glass) with Catppuccin Mocha colors, haptics and spring animations.

Governing spec: `.spec/00-overview.md` §1–§2 (see also `.spec/README.md` for the reading order).

## Core Value

**The user's markdown file is never corrupted and never altered outside the lines of each action.** Every other goal (fast capture, foldable ergonomics, glass aesthetics) is subordinate to this invariant. Nothing is "corrected" unless the user presses "corregir".

Governing specs: `.spec/00-overview.md` §4–§5, `.spec/03-markdown-format.md` §3.1, `.spec/04-file-sync.md`, `.spec/testing.md` §1.

## Success Metric

The product success criteria of `.spec/00-overview.md` §5 (tracked as requirements SC-01 to SC-07 in `.planning/REQUIREMENTS.md`):

1. Round trip byte-for-byte identical with the user's real fixture. (SC-01)
2. Every action modifies exactly the expected lines (diff tests). (SC-02)
3. An nvim edit synced by Syncthing appears in the app on open, or immediately if the app is open. (SC-03)
4. No `.sync-conflict` attributable to the app; if any appear, the app warns. (SC-04)
5. Creating from the widget, tile or "Compartir" inserts under today with the correct format. (SC-05)
6. On opening or closing the Z Fold, screen, scroll and selection are kept. (SC-06)
7. The main outer-screen actions are within thumb reach, right- or left-handed. (SC-07)

## Requirements

Full list, spec references and phase traceability: `.planning/REQUIREMENTS.md` (77 v1 requirements). The raw synthesized intel is in `.planning/intel/` (entry point `.planning/intel/SYNTHESIS.md`).

### Validated

- ✓ Glass and motion research documented and its tokens approved (RSRCH) — Phase 1 (`.spec/research/glass-motion.md`; ADR-103 to ADR-107, 2026-12-02)
- ✓ Parser and line-based writer proven by byte-for-byte round trip (PARSE, EDIT, SC-01, TEST-01) — Phase 2 (pure-JVM `:core` module; real-journal sweep: every action touches only its own lines and undoes exactly; ADR-108 to ADR-118, 2026-12-04)

### Active

- [ ] Insertion under the correct date and atomic, conflict-aware file I/O (INS, SYNC, ARCH-01) — `.spec/03-markdown-format.md` §3.8, `.spec/04-file-sync.md`, `.spec/testing.md` §4.4–§4.5
- [ ] Outer-screen app: Pendientes, Terminadas, Migradas, Canceladas, Notas, actions, creation, tags, migration ritual, settings (VIEW, ACT, CRE, NOTE, TAG, RIT, LAY-01..03, SET, STATE) — specs 05–10, 14 §3.1–§3.3, 15
- [ ] Inner screen: two panels, fold/unfold continuity, left-handed mode (LAY-04..06) — `.spec/14-foldable-layout.md` §3.4–§3.6
- [ ] Glance widget (WID) — `.spec/12-widget.md`
- [ ] Quick Settings tile, "Compartir", notifications, DeX (QE, NOT, DEX) — specs 11, 13, 16
- [ ] Frosted glass and visual polish (DSGN) — `.spec/01-design.md`

### Out of Scope

Source: `.spec/00-overview.md` §2 "No incluye", plus the ADRs cited.

- iOS, web or desktop versions — Android only, minimum Android 12 / API 31 (ADR-004, ADR-005)
- Backend, accounts or own sync — the `.md` plus Syncthing is the whole data layer (ADR-006)
- In-line dates or metadata such as `📅 2026-12-01` — not needed now; may be reconsidered (ADR-014)
- Scheduling ("agendar") tasks and a "scheduled" state — migrate, cancel and done are enough (ADR-029)
- Per-task reminders — notifications are three generic daily ones (ADR-063)
- Creating entries on dates other than today — to move something to another day, migrate it forward (ADR-017)
- Tabletop mode — the device does not support it (ADR-025)
- `==SECCION==` as a grouper — tags replace it; the lines are preserved but not shown (ADR-013)
- Any relation with mdroid, including a shared parser library (ADR-007)
- Combined multi-file view — one active file at a time, switchable (ADR-021)
- Watching the file with the app closed / background service — the widget updates when the app opens or after a write (ADR-062)
- GitHub Actions CI for now — local tests are mandatory instead (ADR-079, ADR-100)

## Context

**Technical environment.** The repository holds a stock Android Studio scaffold (single `:app` module, `dev.tonatiuham.dotmark`, minSdk 31, empty `MainActivity` and default Compose theme) and no feature code. The architecture specified in `.spec/02-architecture.md` §5 (two Gradle modules: pure-JVM `core` + Android `app`) does not exist yet; creating `core` is part of Phase 2.

**Data flow.** nvim on the PC edits the `.md`; Syncthing syncs it; dotmark reads and writes the same file. Hence the integrity rules: line-based edits only, atomic write via hidden temp file + rename, re-read and verify before writing, never regenerate the file from a model (ADR-010, ADR-011, ADR-070, ADR-071).

**Process.** Spec-driven: the specs in `.spec/` (all status Aprobado since 2026-12-01, ADR-102) are the only source of truth; each phase is implemented against its spec. Project rules for any agent are in `/home/tona/repos/dotmark/CLAUDE.md` (see Working Rules below).

**Provenance.** This planning set was bootstrapped from 23 ingested docs of `.spec/` (1 ADR log with 102 decisions, 6 SPEC, 12 PRD, 4 DOC). Conflict report approved by the user with 0 blockers: `.planning/INGEST-CONFLICTS.md`. Synthesized intel: `.planning/intel/` (`decisions.md`, `requirements.md`, `constraints.md`, `context.md`).

**Fixture.** The real fixture (a copy of the user's journal) is to be delivered by the user at project start and lives outside git in `core/src/test/resources/fixtures/private/` (ADR-079). The repository is public. As of 2026-12-01 no fixture is present in the repository, and `.gitignore` does not yet exclude `fixtures/private/` (Phase 2 adds it).

**Spec phases vs roadmap phases.** `.spec/roadmap.md` numbers its phases 0–7 ("Fase N"). `.planning/ROADMAP.md` numbers the same phases 1–8 ("Phase N = Fase N-1") because GSD tooling treats a bare `Phase 0` as a sentinel excluded from progress and milestone counts. Rule: "Fase N" always means the spec roadmap; "Phase N" always means `.planning/ROADMAP.md`. Spec text that says "fases 1 y 2" (`.spec/testing.md` §6) therefore means Phases 2 and 3.

## Constraints

- **Tech stack**: Kotlin + Jetpack Compose; Jetpack Glance for the widget; Jetpack WindowManager `WindowSizeClass` for layout; Haze or native blur behind a `GlassBackend` abstraction; manual DI with one `AppContainer`; preferences in a local store (e.g. DataStore). — `.spec/02-architecture.md` §3; ADR-001, 002, 003, 076, 078
- **Platform**: Android only, minSdk 31, optimized for Galaxy Z Fold (outer and inner display) and full Samsung DeX. — ADR-004, 005, 026
- **Structure**: two Gradle modules: `core` (pure Kotlin/JVM: parser, model, edits, insertion, dates; no Android) and `app`. — `.spec/02-architecture.md` §5; ADR-077
- **File integrity (overriding)**: only the action's lines change; everything else is copied byte for byte (separators, BOM, final newline, tabs, emojis, `==highlights==`, blank and unknown lines). A single repository per process owns the active file and is the only write path. — `.spec/03-markdown-format.md` §3.1, `.spec/04-file-sync.md` §3.4, `.spec/02-architecture.md` §4
- **Storage permission**: full storage access (`MANAGE_EXTERNAL_STORAGE`), not SAF, to allow atomic `rename` in the Syncthing folder. — ADR-008
- **Format**: file grammar, tags, indentation and insertion rules are fixed by `.spec/03-markdown-format.md`; the app creates only one child level; the parser reads any depth. — ADR-031, 036, 037, 082, 085
- **Performance**: ~1,000-line reference file with margin to grow; a 10,000-line file must read, parse (off the main thread) and show without perceptible delay. — `.spec/04-file-sync.md` §3.3; ADR-100 (target is agent-chosen)
- **Testing**: local tests are mandatory and exhaustive; no CI; the real fixture is never pushed; `core` tests run on the JVM without an emulator; Phases 2 and 3 are not done without `.spec/testing.md` §4.1–§4.4 green locally. — `.spec/testing.md` §3, §6; ADR-079, 100
- **Visual tokens**: glass, spacing, typography, spring and haptic tokens are approved (ADR-103 to ADR-107, 2026-12-02) and fixed in `.spec/01-design.md`; code uses those values only. — `.spec/01-design.md` §3.1, §5, §6, §8; ADR-068, 098, 102, 103–107
- **Process**: spec-driven; no spec, no code; open questions block implementation; contradictions stop work and go to the user. — `/home/tona/repos/dotmark/CLAUDE.md`; ADR-027, 028

## Working Rules (from CLAUDE.md, apply to every phase)

1. Before touching a section, read in order: `.spec/README.md`, `.spec/00-overview.md`, `.spec/01-design.md`, then the section's own spec and the specs it links under "Datos y dependencias".
2. No spec, no code: a missing spec is drafted from `.spec/_template.md` as Borrador and the user must approve it before code.
3. If a requested change contradicts a spec, or the spec is ambiguous for what must be built, stop and ask the user. Do not pick "the most reasonable" reading.
4. If the work depends on an item under a spec's "Preguntas abiertas", ask before implementing.
5. On finishing an implementation: update the spec's Estado (Borrador, Aprobado, Implementado) and date, tick the met acceptance criteria, log new decisions in `.spec/decisions.md`, move resolved open questions to their section.
6. Never invent requirements: anything that seems needed and is missing is raised as an open question.
7. `.planning/` artifacts reference specs; they never replace them. If a planning artifact and a spec disagree, the spec (and the later ADR) wins and the disagreement is reported.

## Key Decisions

Headline decisions that shape the roadmap. The complete current set is in the `<decisions>` blocks below; the verbatim text of all 102 ADRs is in `.spec/decisions.md` (synthesized in `.planning/intel/decisions.md`).

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Native Kotlin + Compose, widgets with Glance (ADR-001, 002) | Android widgets are native; avoids a second stack; well documented | — Pending |
| The `.md` is the only data store; no DB/backend/accounts (ADR-006) | File also edited with nvim and synced with Syncthing | — Pending |
| Line-based edits, never regenerate the file (ADR-010) | Regeneration would alter non-task content and cause `.sync-conflict` | — Pending |
| Atomic write: hidden temp + rename after re-read and verify (ADR-011, 070, 071) | No half-written file while Syncthing syncs | — Pending |
| Full storage access instead of SAF (ADR-008) | Atomic rename in the same directory is not guaranteed by SAF | — Pending |
| Migrate copies to tomorrow, carrying pending subtasks (ADR-041, 042) | Matches the physical BuJo forward migration; supersedes ADR-018 | — Pending |
| Pure-JVM `core` + `app` modules (ADR-077, agent-chosen) | Isolates and tests the critical part without an emulator | ✓ Good (Phase 2: 182 JVM tests, no emulator needed) |
| Line ops carry their own inverse; `EditApplier` verifies every op and applies all-or-nothing | Integrity of the user's file; exact undo | ✓ Good (Phase 2) |
| Day heading followed only by spaces/tabs → MalformedDayHeading (fixable); other trailing text → opaque (ADR-115, user chose option A) | A stray space must never silently re-date entries | ✓ Good (Phase 2) |
| Phase 2 literal readings (a)–(k) and ADR-108 to ADR-118 approved by the user ("aprobado", 2026-12-04) | Spec silent or ambiguous; CLAUDE.md rule 3 | ✓ Good (Phase 2) |
| Phase order: research, parser/writer, insertion/IO, outer UI, inner UI, widget, extras, polish (ADR-080, 098, 100) | Integrity first, polish last | — Pending |
| Frosted glass behind interchangeable `GlassBackend` (ADR-076) | User wants to try Haze and native and switch easily | — Pending (Phase 1 recommends native `RenderEffect` as default: lower p90 than Haze on both screens) |
| Design tokens approved: glass, spacing/radii, typography, springs/motion, haptics (ADR-103 to ADR-107) | Phase 1 research plus the user's on-device picks; "aprobar todo" 2026-12-02 | ✓ Good (Phase 1) |

## Decisions

<decisions>
<!-- Current decisions. No ADR carries a formal "locked" flag; ADR-102 records that the user approved all specs on 2026-12-01, so every non-superseded ADR is treated as current and user-approved. Text of record: .spec/decisions.md. Agent-chosen items are in the next block. -->

**Platform and stack** — ADR-001 Kotlin + Compose (not Flutter/RN/Capacitor). ADR-002 Glance widgets (not hand-written RemoteViews). ADR-003 WindowManager `WindowSizeClass` for layout; layout follows window size, not device. ADR-004 minSdk 31. ADR-005 Android only, Z Fold target. ADR-006 no backend or accounts; the `.md` is the only data. ADR-007 no relation to mdroid. ADR-076 `GlassBackend` abstraction with Haze and native implementations, switched at one point. ADR-079 real fixture outside git, public repo, no CI.

**File access and sync** — ADR-008 `MANAGE_EXTERNAL_STORAGE`, not SAF. ADR-009 as amended by ADR-062: `FileObserver` on file and directory only while the app is open, plus reload on open/resume. ADR-062 no background watching; widget updates on app open, after any write, and with the app open. ADR-010 line-based editing; the file is never regenerated. ADR-011 atomic write with prior verification, resolved by ADR-070. ADR-070 conflict policy by action type: insertions retried; single-line changes retried only if the line is unchanged, else discarded with a warning; compound actions all-or-nothing. ADR-071 temp file `.<name>.dotmark-tmp`; user adds `.*.dotmark-tmp` to `.stignore` (documented only). ADR-072 warn about `.sync-conflict` files, never touch them. ADR-021 one active file at a time. ADR-073 recent files. ADR-100 mandatory exhaustive local tests, extra phases before polish, 1,000-line reference and 10,000-line target, discarded-action notice offers "Ver qué pasó".

**File format** — ADR-012 states `[ ]` `[x]` `[>]` `[-]`. ADR-030 as amended by ADR-081: `[/]` is cancelled (app writes `-`); any other character is UNKNOWN and admits all actions like a pending task. ADR-013 `$TAG:` prefixes replace `==SECCION==` (lines preserved, not shown). ADR-014 no in-line dates. ADR-015 headings `# AAAA` and `## DD.Mmm.Ddd`, no accents, newest on top. ADR-033 two-digit day and validated weekday. ADR-034 entries under a malformed heading belong to the last valid heading above. ADR-035 `- [ ]` with no text and `- [ ]text` are tasks. ADR-031 supersedes ADR-016: one tab or N spaces per level, bad indentation shown with warning and fix. ADR-036 hierarchy also for notes. ADR-037 the app creates one child level only; the parser reads any depth. ADR-038 insert after the last non-empty line of the section. ADR-039 new heading block format (blank before, entry right under, blank after). ADR-040 new year goes before the first existing `# AAAA`; undated top content stays on top. ADR-083 format correction ("pasar a nivel superior" / "hacer subtarea de la anterior"; heading fix recalculates weekday and confirms; `Banner` "Hay N problemas de formato"). ADR-084 deleting removes children. ADR-032 as refined by ADR-085: several tags per line, mandatory space after `:`, case-insensitive read, UPPERCASE display and write, names `A-Z`/digits/`_` only.

**Task actions** — ADR-017 only today's date on creation. ADR-056 date taken at confirmation time. ADR-041 supersedes ADR-018: migrate copies to tomorrow. ADR-042 migrate carries pending subtasks (done and cancelled stay). ADR-019 swipe right migrates, swipe left cancels. ADR-044 tap on circle = done, tap on text = edit. ADR-045 same gesture reverts. ADR-087 un-migrate deletes the unmodified copy; tap on circle of a migrated or cancelled task marks done. ADR-089 completing or cancelling a parent drags its pending children. ADR-046 undo with "Deshacer". ADR-047 full edit and delete. ADR-088 delete without confirmation, with "Deshacer". ADR-069 haptics on marking, crossing the swipe threshold, migrating, ritual decisions. ADR-029 no "agendar". ADR-054 composer with task/note switch and tags field. ADR-057 notes: full edit, convert to task keeping date, non-empty. ADR-094 composer always starts on task; "Compartir" pre-fills only text or link.

**Views and navigation** — ADR-048 recent done tasks by heading date (N=5 default, 0–20 per ADR-097). ADR-090 (clarifies ADR-049 and ADR-053): `[>]` shows on home only while its copy is pending; each day's notes appear next to that day's tasks. ADR-051 flat lists with the date under each task. ADR-052 children always under their parent. ADR-050 screens menu on the rail. ADR-024 rail on the right, no bottom bar, left-handed option, extended by ADR-050 (screens button), ADR-065 (hides on scroll) and ADR-091 (reappears on scroll up and when scrolling stops). ADR-025 continuity on fold/unfold, no tabletop. ADR-092 (refines ADR-058) tag filter: included tags AND/OR, excluded NOT, no nesting, per screen, not remembered; group mode shows an entry in every one of its groups; tag colors derived from the name.

**Ritual, quick entry, widget, notifications, settings** — ADR-020 ritual suggested, not mandatory. ADR-059 as extended by ADR-093: all earlier pending tasks, most recent to oldest, no skip, exit midway allowed, "✓ hecho hoy" mark, "mark done" action. ADR-060 tile and "Compartir" open the composer and require a configured file. ADR-061 as clarified by ADR-095: widget lists at most 5 first-level pending tasks with scroll, resizable from 2x2, tapping a task opens Pendientes highlighting it. ADR-063 notifications at 9:00, 14:00, 19:00, configurable, always sent, generic text. ADR-096 inexact alarms (minutes of margin accepted). ADR-074 and ADR-097 settings options; done range 0–20; automatic theme by default; `.stignore` rule only documented.

**Design and DeX** — ADR-022 frosted glass inspired by Liquid Glass; widgets translucent without blur. ADR-023 Catppuccin Mocha, light and dark themes, system font. ADR-066 light theme uses light backgrounds with Mocha accents; theme chosen in settings. ADR-068 and ADR-098 mandatory glass and motion research at project start (Phase 1 here). ADR-026 and ADR-075 full DeX: vim-style and conventional shortcuts, right-click context menu, drag = swipe, multiple windows. ADR-099 shortcut table approved; all DeX windows share the same active file.

**Process** — ADR-027 spec-driven development with a real fixture. ADR-028 specs in `.spec/` are the source of truth; `CLAUDE.md` holds agent rules. ADR-080 extras (tile, "Compartir", notifications, DeX) come after the app is functional and before polish. ADR-102 user approved all specs on 2026-12-01; glass, spacing and motion tokens remain pending the research.
</decisions>

<decisions status="agent-chosen, revisable">
<!-- Tagged "(agente)" in .spec/decisions.md: the user answered "tu criterio" or did not object. Treated as approved (ADR-102) but may be revisited, ideally at the phase that implements them. -->

- ADR-043 line endings and encoding: new lines use the file's dominant separator (LF if none); UTF-8 with BOM preserved; non-UTF-8 opens read-only. **Review with the real fixture** (Phase 2).
- ADR-055 text rules on creation: line breaks become spaces; a leading `$TAG: ` is a tag; other syntax-looking text is left as is; empty text not allowed.
- ADR-064 left panel of the inner screen: screens, tags, dates, recent files (source marked it "pending approval"; covered by ADR-102).
- ADR-067 color roles per the official Catppuccin guide; default accent Mauve, migrated Blue, cancelled Maroon.
- ADR-077 two Gradle modules (`core` pure JVM and `app`).
- ADR-078 manual dependency injection (no Hilt or Koin).
- ADR-086 original-copy relation: the copy of a `[>]` is the first first-level task with the exact same text on a later day, deduced from the file and never stored.
- ADR-101 notes have no swipe; all note actions are in the edit sheet.
- Agent-chosen parts of other ADRs: ADR-049 (arrow icon for migrated), ADR-082 (children use the file's dominant unit; tab if the file has no indentation), ADR-085 (tag inheritance as a union), ADR-090 (notes shown only for days with at least one visible task), ADR-091 (1/3–2/3 panel proportion), ADR-095 (reading "max 5 with scroll" as "at most 5"), ADR-096 (notification texts), ADR-100 (10,000-line target).
</decisions>

<decisions status="superseded or amended, kept for traceability">
ADR-009 amended by ADR-062; ADR-011 open point resolved by ADR-070; ADR-012 extended by ADR-030, then ADR-081; ADR-016 superseded by ADR-031 (N=4 by ADR-082); ADR-018 superseded by ADR-041; ADR-024 extended by ADR-050, 065, 091; ADR-032 refined by ADR-085; ADR-049 and ADR-053 clarified by ADR-090; ADR-058 refined by ADR-092; ADR-059 extended by ADR-093; ADR-060 extended by ADR-094; ADR-061 clarified by ADR-095. When an older entry and a later one disagree, the later one wins.
</decisions>

## Pending Spec Corrections (spec drift — require user approval)

The ingest found places where the lower-precedence text in `.spec/` still says something an ADR has since replaced. Planning follows the ADR (later entry wins; ADR > SPEC > PRD > DOC). **Nothing in `.spec/` was edited.** Each item below is a pending spec correction that, per `CLAUDE.md` rule 3, must be put to the user for approval before the spec text is changed. If an executor meets the stale wording, the ADR reading governs and the executor reports the drift instead of choosing silently.

| # | Stale text (where) | Current rule (where) | Affects |
|---|--------------------|----------------------|---------|
| 1 | `.spec/glossary.md` defines "Migrar" as taking a pending task "a hoy" (today) | ADR-041: the copy goes to **tomorrow**; `.spec/03-markdown-format.md` §3.8.1 and the glossary's own "Migrada" and "Fecha destino" rows already say tomorrow | INS-05, ACT-02, RIT-01 |
| 2 | `.spec/09-tags.md` §3.1 and §6, and `.spec/glossary.md`, say a child "without own tags inherits" its parent's | ADR-085: effective tags are the **union** of the child's own and the parent's (`.spec/03-markdown-format.md` §3.7 and `.spec/testing.md` use the union) | PARSE-05, TAG-01..03 |
| 3 | `.spec/00-overview.md` §3 and `.spec/08-notes.md` §2 speak of "today's notes" in Pendientes | ADR-090 and `.spec/05-views.md` §3.1: **each day's notes** appear next to that day's tasks (only days with at least one visible task) | VIEW-01, VIEW-02, NOTE-01 |
| 4 | `.spec/glossary.md` "Ritual de migración" says only "migrar o cancelar" | ADR-093 and `.spec/10-migration-ritual.md`: migrate, cancel **or mark done**; can be exited midway; "✓ hecho hoy" mark | RIT-01, RIT-02 |
| 5 | `.spec/glossary.md` describes the widget as "2x2" | ADR-061 and `.spec/12-widget.md`: **minimum** 2x2, resizable | WID-01 |
| 6 | `.spec/glossary.md` "Copia de migración" says the copy is found "en un día posterior" | The user's OQ1 answer (2026-12-04) and `.spec/03-markdown-format.md` §3.9.1 (updated by plan 03-10) also accept a copy on the **same day** after the original | INS-05, ACT-02 |

## Provisional Items and Roadmap Questions to Confirm

No spec lists a formal open question. These are the items that are provisional or that the roadmapper had to judge; none was resolved silently:

- ~~Visual tokens are provisional~~ — resolved in Phase 1: all five token groups approved (ADR-103 to ADR-107, 2026-12-02).
- **R8 `packageScope` in the app release build**: crashed the spike at startup; open question in `.spec/02-architecture.md` §10 (raised in 01-07), to settle before the app's release build is configured.
- **Real fixture not yet present**: needed to close Phase 2 (SC-01) and to review ADR-043.
- **Migrate tests vs insertion boundary**: `.spec/testing.md` §4.3 lists migrate among writer tests (Fase 1) while the migration copy (`.spec/03-markdown-format.md` §3.8.1) belongs to §3.8, which the roadmap assigns to Fase 2. Mapped to Phase 3 (INS-05); confirm at planning time.
- **Spec 01 is assigned to Fase 7 as a whole**, but the outer-screen app (Fase 3) needs the functional states of `.spec/01-design.md` §9 and the theme/accent choice of `.spec/15-settings.md`. Mapped to Phase 4 (STATE-01, SET-01); glass, approved tokens and the animation catalogue stay in Phase 8. Confirm.
- **First-use screen vs repository**: `.spec/04-file-sync.md` §3.1 (permission explanation and file choice) is in Fase 2, but its screen belongs to the UI of Fase 3. Repository logic is in Phase 3 (SYNC-01); the first-use screen is in Phase 4 (STATE-01). Confirm.

Details of each boundary are in `.planning/ROADMAP.md` (Spec Mapping and Boundary Notes).

## Evolution

This document evolves at phase transitions and milestone boundaries.

**After each phase transition:**
1. Requirements invalidated? Move to Out of Scope with reason.
2. Requirements validated? Move to Validated with phase reference.
3. New requirements emerged? Add to Active (and raise them as spec questions first; never invent).
4. Decisions to log? Add to `.spec/decisions.md` first, then here.
5. "What This Is" still accurate? Update if drifted.
6. Spec drift items resolved? Remove from the Pending Spec Corrections table once the user approves and the spec is corrected.

**After each milestone:**
1. Full review of all sections.
2. Core Value check — still the right priority?
3. Audit Out of Scope — reasons still valid?
4. Update Context with current state.

---
*Last updated: 2026-12-04 after Phase 2*
