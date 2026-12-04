# Phase 3: Insertion and Atomic File I/O - Context

**Gathered:** 2026-12-04
**Status:** Ready for planning

<domain>
## Phase Boundary

Two parts, on top of the Phase 2 `core`:

1. **`core` (pure Kotlin/JVM):** insertion of new entries, child entries and migration copies under the correct date with the exact format (`.spec/03-markdown-format.md` §3.8), and the compound migrate / un-migrate edits (§3.8.1, §3.9.1; `.spec/06-task-actions.md` §3.2). Includes the migrate/un-migrate writer cases deferred from Phase 2 (Phase 2 D-06) and D-14 re-parse validation applied to note creation.
2. **`app/data` (Android):** the single file repository (`.spec/04-file-sync.md`): active file + recents + permission state, read with fingerprint off the main thread, serialized write pipeline (re-read → conflict policy → apply → hidden temp → atomic rename), conflict policy by action type with the data for "Ver qué pasó", `FileObserver` on file and directory, reload on resume, own-write recognition, `.sync-conflict` detection, orphan temp cleanup.

Requirements: INS-01..05, SYNC-01..06, ARCH-01, SC-02.

**Not in this phase:** any screen (first-use screen, banners, "Ver qué pasó" UI → Phase 4, STATE-01), use cases / `AppContainer` / undo stack (ARCH-02, Phase 4), widget refresh wiring (Phase 6 — this phase only exposes the notification hook), settings UI.

**Dependency:** Phase 2 (parser and writer) is planned but not executed. Phase 3 planning/execution builds on its line model and edit API; execute Phase 2 first.

</domain>

<decisions>
## Implementation Decisions

### Carried forward from Phase 2 (still binding)
- Phase 2 D-06: migrate and un-migrate are entirely in this phase.
- Phase 2 D-07..D-10: delete keeps opaque lines; valid headings cut the hierarchy; drag reaches all `PENDING`/`UNKNOWN` descendants; `MalformedEntry` is outside the hierarchy.
- Phase 2 D-12/D-16: one shared text normalization (line breaks → spaces, leading `$NOMBRE: ` → tag, trim, empty rejected).
- Phase 2 D-14: every new line is re-parsed and must yield the intended type/state/text/tags — applies to note and task creation here.
- Phase 2 D-17: the copy of a migrated task is the first-level task with identical text (tags included) on the earliest later date.
- Phase 2 D-18: indentation unit = dominant of tab / 4 spaces among valid indented entries; tie or none → tab.

### Migrate with hierarchy (clarifies §3.8.1, ADR-042)
- **D-01:** **Pending descendants at any depth are migrated and copied**, even when an intermediate ancestor is done or cancelled (consistent with Phase 2 D-09). Example: parent `[ ]` > subtask `[x]` > grandchild `[ ]` → grandchild becomes `[>]` and is copied. In the copy it hangs from its nearest **copied** ancestor, so its indentation is re-computed relative to that ancestor (no orphan levels); the `[x]`/`[-]`/`[/]` intermediate is not copied and stays as is.
- **D-02:** **Notes copied = notes of copied branches.** Child notes of the migrated task and notes hanging from copied subtasks (with their sub-notes) are copied unchanged in text; the original notes are not modified. Notes under a done or cancelled subtask are not copied.
- **D-03:** **Copy "unmodified" = identical block.** On un-migrate, the copy (found per Phase 2 D-17, on any later day, not only "tomorrow") is deleted together with its descendants only if the copy block is exactly what migrate would have inserted from the original (same text with tags, all copied tasks still `[ ]`, same child notes, same relative structure, **no added or removed children**). Any difference → the copy is kept, only the original side is reverted, and the user is warned (ADR-087).
- **D-04:** **Migrating a subtask on its own is allowed.** The subtask (and its pending descendants) become `[>]`; the copy (with its copied branches and notes per D-01/D-02) is inserted as a **first-level** entry under tomorrow, so §3.9.1 (first-level copy) finds it for un-migrate.

### Retry and line matching (clarifies §3.5 "se buscan de nuevo en el contenido nuevo", ADR-070)
- **D-05:** **Re-find by content within the same day.** When the file changed since the last read, a line-targeted edit looks for a line with exactly the expected content inside the same date section (same valid `DayHeading`; for undated top content / year level, the same region). A unique match → retry there, regardless of index shift.
- **D-06:** **Duplicates: ordinal among identical lines.** The edit records the target's ordinal among identical lines of its day (e.g. 2nd of two `- [ ] llamar`). On retry, if the day still has the same number of identical lines, the same ordinal is used; if the count changed, the action is discarded with the "Ver qué pasó" data.
- **D-07:** **Multi-line actions require the whole block unchanged.** Completing/cancelling a parent that drags descendants, delete with descendants, and the line part of migrate / un-migrate: the target line and **every line the action touches, plus the parent's descendant block**, must be identical (re-found per D-05/D-06). If any differs, the whole action is discarded (nothing written) with "Ver qué pasó". The app never marks or deletes a child the user added on the PC without seeing it. The insertion part of migrate is re-computed on the new content (insertions are retried, §3.5).
- **D-08:** Undo is just another edit (its recorded inverse) and goes through the same rules D-05..D-07 (`.spec/06-task-actions.md` §3.5, `.spec/02-architecture.md` §4).

### Insertion position (clarifies §3.8)
- **D-09:** **New child goes right after the parent's last descendant entry line** (child or grandchild, at any depth). Opaque or blank lines after that last descendant stay below the new child. With no descendants, right after the parent line. One more unit of indentation than the parent (D-18 from Phase 2).
- **D-10:** **New day position = before the first older valid heading.** Scanning the year `# AAAA` top to bottom, the new `## DD.Mmm.Ddd` block is placed right before the first **valid** `DayHeading` whose date is earlier than D; if none, at the end of that year. `MalformedDayHeading` lines (≈90 in the real file, Phase 2 D-15) are skipped for ordering, like opaque lines, even when their date is readable. Block format per ADR-039 (blank lines reused, never duplicated or deleted).

### Testing, performance and repository details
- **D-11:** **JVM + instrumented on the Z Fold.** Repository logic (pipeline, conflict policy, temp naming, rename, `.sync-conflict` matching, recents, orphan cleanup) is written against `java.nio` behind small interfaces and tested as JVM unit tests in `app/src/test`. A few **instrumented tests on the Z Fold** cover the real `FileObserver` (file + directory, replacement by rename as Syncthing does), the rename on shared storage, and the `MANAGE_EXTERNAL_STORAGE` permission state. Phase closure requires running them on the device. — **Reversibility:** reversible.
- **D-12:** **Performance target: read + parse a synthetic 10,000-line file in ≤100 ms on the Z Fold** (instrumented test, median of several runs). On the JVM only a generous smoke check, to avoid flaky tests. This is the concrete meaning of "sin retraso perceptible" (ADR-100); record it in `.spec/04-file-sync.md` §3.3 / `.spec/testing.md` §4.5.
- **D-13:** **Recents: last 5, most recent first.** At most 5 paths ordered by last use; the active file on top; using one again moves it to the top; a sixth drops the oldest. Unavailable recents stay (marked) until the user removes them. New decision: record as an ADR and add to `.spec/04-file-sync.md` §3.2.
- **D-14:** **Orphan temp cleanup only for the active file.** At app start and when the active file changes, delete `.<active-name>.dotmark-tmp` in the active file's directory if it exists. Nothing with another name is ever touched.

### Spec bookkeeping (CLAUDE.md rule 5)
- **D-15:** D-01..D-07, D-09, D-10, D-12, D-13, D-14 are clarifications/new decisions approved by the user in this discussion. The planner must record them as new ADRs in `.spec/decisions.md` (next number after the last ADR at that time; Phase 2 will add some after ADR-107) and add the wording to `.spec/03-markdown-format.md` §3.8 / §3.8.1 / §3.9.1, `.spec/06-task-actions.md` §3.2, and `.spec/04-file-sync.md` §3.2 / §3.3 / §3.5 / §3.6 when the phase is implemented.

### Claude's Discretion
- Fingerprint algorithm (e.g. SHA-256 of the bytes) and how own writes are recognized.
- Concurrency primitive for serializing writes (e.g. a coroutine `Mutex` / single-thread dispatcher) and `StateFlow` shape of the emitted model.
- Preferences storage (DataStore is suggested by `.spec/02-architecture.md` §3) and the shape of the "Ver qué pasó" payload (attempted action, line before, line now / gone), as long as it carries what §3.5 lists.
- `.sync-conflict` name matching details for the active file (Syncthing's `<name>.sync-conflict-<date>-<time>-<id>.<ext>` pattern).
- Where the insertion code lives inside `core` and the shape of the compound-edit type, consistent with Phase 2's edit API.
- How the fake/real `FileObserver` abstraction is split for D-11.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project rules
- `CLAUDE.md` — spec-first rules (read order, stop on contradictions, update spec at the end, never invent requirements).
- `.spec/README.md`, `.spec/00-overview.md` — reading order, SC-02.

### Insertion and migrate (core)
- `.spec/03-markdown-format.md` §3.8 (insertion algorithm, child insertion), §3.8.1 (migration copy), §3.9.1 (original–copy relation), §3.10 (separators, final newline), §6 (edge cases).
- `.spec/06-task-actions.md` §3.2 (migrate ↔ un-migrate toggle), §3.5 (undo).
- `.spec/testing.md` §4.3 (migrate/un-migrate writer cases deferred from Phase 2), §4.4 (insertion), §6 (rules).
- `.spec/decisions.md` — ADR-037..042, 045, 070..073, 082, 086, 087, 089, 097, 100; plus the ADRs Phase 2 adds for its D-07..D-18.

### Repository and sync (app/data)
- `.spec/04-file-sync.md` — all of it (§3.1–§3.8, §6 edge cases, §7 acceptance).
- `.spec/02-architecture.md` §4 (layers, single repository, no write path outside it), §5 (module layout: `app/data/`), §6 (data flows).
- `.spec/testing.md` §4.5 (repository and sync tests).
- `.spec/15-settings.md` — active file and recents setting (UI in Phase 4).

### Prior phase context
- `.planning/phases/02-parser-and-writer/02-CONTEXT.md` — D-06..D-18 (hierarchy, normalization, validation, copy relation, indentation unit).
- `.planning/ROADMAP.md` — Phase 3 success criteria; boundary notes 1 and 3.
- `.planning/REQUIREMENTS.md` — INS-01..05, SYNC-01..06, ARCH-01, SC-02.
- `.planning/PROJECT.md` — Pending Spec Corrections #1 (glossary "Migrar" says today; ADR-041 tomorrow wins).

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `core` will exist after Phase 2 executes (line model, classifier, edit primitives with expected content and inverse, diff-assert helpers, Spanish date tables). Insertion and migrate build on these; reuse the Phase 2 diff-assert helper for SC-02.
- Real fixture: `core/src/test/resources/fixtures/private/bullet-journal.md` (git-ignored, never print or commit).

### Established Patterns
- `app/` is still the Android template (`MainActivity.kt`, `ui/theme/`, `ExampleUnitTest`, `ExampleInstrumentedTest`). `app/data/` does not exist yet.
- `settings.gradle.kts` includes only `:app` today (Phase 2 adds `:core`); repositories declared centrally (`FAIL_ON_PROJECT_REPOS`).
- Phase 1 already ran instrumented measurements on the Z Fold, so device test runs are an established workflow.

### Integration Points
- `app` depends on `core` (first time in this phase).
- Manifest: `MANAGE_EXTERNAL_STORAGE` permission declaration needed for the repository's permission state.
- The repository exposes a notification hook for UI and widget; the widget consumer arrives in Phase 6.

</code_context>

<specifics>
## Specific Ideas

- The user's live file is `~/documents/notas/bullet-journal.md` (synced by Syncthing). Tests must never read or write it (`.spec/testing.md` §6).
- The real file has ~90 malformed headings (Phase 2 D-15): insertion ordering (D-10) must be tested on it to make sure new days land in the right place.

</specifics>

<deferred>
## Deferred Ideas

- Migrating when tomorrow already has an identical copy, and un-migrating inside long migration chains — offered as extra gray areas, not discussed; the planner applies §3.9.1 / Phase 2 D-17 as written and raises an open question if a test case turns out ambiguous.
- "Ver qué pasó" notice, first-use screen, banners → Phase 4 (STATE-01).
- Widget refresh on writes → Phase 6 (WID-03).

</deferred>

---

*Phase: 03-insertion-and-atomic-file-i-o*
*Context gathered: 2026-12-04*
