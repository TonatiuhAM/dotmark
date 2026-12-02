# Phase 2: Parser and Writer - Context

**Gathered:** 2026-12-02
**Status:** Ready for planning

<domain>
## Phase Boundary

A pure Kotlin/JVM Gradle module `core` (no Android) that:
- reads the user's journal into a line model, classifying every line (`.spec/03-markdown-format.md` §3.2–§3.7, §3.9.1, §3.10);
- computes every **single-line-family** edit as line operations (`ReplaceStateChar`, `ReplaceLine`, `InsertLines`, `DeleteLines`) with a recorded inverse: toggle done, cancel/un-cancel, circle on `[>]`/`[-]`/`[/]`/UNKNOWN, parent completion/cancellation dragging pending descendants, edit (normalize), convert note to task, delete with children, fix a `MalformedEntry` or `MalformedDayHeading`;
- proves a byte-for-byte round trip on the user's real fixture and on every synthetic fixture.

Requirements: TEST-01, PARSE-01..07, SC-01, EDIT-01..05.

**Not in this phase:** insertion (§3.8), migrate and un-migrate (§3.8.1, §3.9.1 un-migrate side), any file I/O, repository, UI. Those are Phase 3+.

</domain>

<decisions>
## Implementation Decisions

### Real fixture and phase closure
- **D-01:** The real fixture now lives at `core/src/test/resources/fixtures/private/bullet-journal.md` (moved during this discussion from a wrong location under `app/src/test/resources/`; the empty `app/src/test/resources/` tree was deleted). It is byte-identical to the user's notes file. Tests that use it are skipped, not failed, when it is absent (TEST-01).
- **D-02:** `.gitignore` already has `**/fixtures/private/` (added during this discussion, **not yet committed**). The first plan must commit that `.gitignore` change and must never `git add` anything under `fixtures/private/`. The repo is public (ADR-079). — **Reversibility:** one-way — once the private journal is pushed to the public GitHub repo it cannot be unpublished.
- **D-03:** Real fixture profile (measured without printing contents): 894 lines, 28,302 bytes, LF only, no BOM, ends with a final newline, valid UTF-8, 1 `# AAAA`, 105 `## ` lines. Space-indented entries: 42 with 4 spaces, 4 with 8, **20 with 2, 7 with 1**; 24 tab-indented lines; no line mixes tabs and spaces. Dominant indentation unit is therefore 4 spaces.
- **D-04:** **ADR-043 confirmed** against the real fixture (LF, no BOM, final newline): no change to the line-ending/encoding rules. The planner should record this confirmation in `.spec/decisions.md` (ADR-043 was agent-chosen "review with the real fixture") and update `.spec/03-markdown-format.md` §3.10's "se revisará con el fixture real" line.
- **D-05:** **ADR-082 kept**: the 27 entries indented with 1 or 2 spaces are `MalformedEntry`. The user accepts seeing "Hay 27 problemas de formato" on day one. The parser corrects nothing on its own (§3.1).

### Migrate boundary
- **D-06:** Migrate and un-migrate (INS-05) are **entirely in Phase 3**, as ROADMAP boundary note 1 says. Phase 2 does not implement marking `[>]` as part of migration, nor its tests; the migrate/un-migrate cases of `.spec/testing.md` §4.3 are ticked in Phase 3. PARSE-06 (deducing the original–copy relation, read-only) **stays in Phase 2**. Note: the plain "circle on a `[>]` → `[x]`" state edit (EDIT-01) is still Phase 2; only the compound migrate action moves.

### Hierarchy boundaries (clarifies `.spec/03-markdown-format.md` §3.5, ADR-036, ADR-084, ADR-089)
- **D-07:** **Delete keeps opaque lines.** Deleting an entry removes only the lines of the entry and its descendant entries. Opaque lines (blank, `==SECCION==`, prose…) between them are never deleted. The edit may therefore be several non-contiguous `DeleteLines` with a single combined inverse.
- **D-08:** **Valid headings cut the hierarchy.** A `# AAAA` or a valid `## DD.Mmm.Ddd` ends every open parent: an indented entry right after such a heading has no parent and is treated as a first-level entry of its day (its indentation in the file is untouched). A `MalformedDayHeading` does **not** cut the hierarchy, consistent with ADR-034 (it does not change the date either). Other opaque `##` lines do not cut it.
- **D-09:** **Drag on complete/cancel reaches all descendants** (children, grandchildren, any depth) whose state is `PENDING` or `UNKNOWN` (ADR-081). `[x]`, `[>]`, `[-]`, `[/]` descendants and all notes are untouched. Reverting the parent changes only the parent (ADR-089). Delete likewise reaches all descendants.
- **D-10:** **`MalformedEntry` is outside the hierarchy:** it is neither a parent nor a child, and it does not cut the hierarchy of the entries around it (treated like an opaque line for hierarchy purposes). Deleting or completing a parent never touches a malformed line below it; the line keeps its warning until the user fixes it ("pasar a nivel superior" / "hacer subtarea de la anterior").
- **D-11:** D-07..D-10 are clarifications the user approved in this discussion. The planner must record them as new ADRs in `.spec/decisions.md` (next number after ADR-107) and add the wording to `.spec/03-markdown-format.md` §3.5 / §3.11 when the phase is implemented (CLAUDE.md rule 5).

### Edit: new text
- **D-12:** **ADR-055 applies to editing too**: one normalization function shared by create and edit. Line breaks become spaces; a leading `$NOMBRE: ` typed in the text becomes a tag (uppercased); empty or whitespace-only text is rejected (already in 06 §3.4, 08, ADR-057). Record this as an extension of ADR-055.
- **D-13:** **An edit with no real change writes nothing.** If the new text and the tags (compared case-insensitively) equal the line's current ones, the edit is a no-op and no line is rewritten. Normalization (`- [ ]texto` → `- [ ] texto`, lowercase tag → uppercase) happens only when the user really changes something.
- **D-14:** **Reject lines that would re-parse as another type.** The core validates every new or rewritten line by re-parsing it and checking it yields the intended type, state, text and tags. Example: a note whose new text starts with `[x] algo` would become a task, so the edit is rejected with a validation error (the UI shows it in a later phase). This is the "every modification is validated before writing" of EDIT-05. It overrides ADR-055's "other syntax-looking text is left as is" for this case. The same rule applies to note creation in Phase 3. Record it as a new ADR.

### Decisions from plan-phase research questions (2026-12-02, approved by the user)
- **D-15:** **Numeric-month headings are `MalformedDayHeading`.** A `##` line whose date part is a day of 1–2 digits followed by two dot-separated non-empty tokens (e.g. `## 17.09.Mie`, `## 3.Dic.Jue`, `## 12.Oc.Lun`) is `MalformedDayHeading` when it is not a valid `## DD.Mmm.Ddd`. The "fix heading" action rewrites it to `## DD.Mmm.Ddd` with the weekday recomputed, and **maps a numeric month 1–12 to its abbreviation** (`09` → `Sep`). When a token cannot be read (unknown month word such as `Oc`, or a month number outside 1–12), the heading is still flagged but the core offers no fix. The user accepts roughly 117 format problems on day one (27 indentation, D-05, plus about 90 headings). Record as a new ADR and add the wording to `.spec/03-markdown-format.md` §3.2 / §3.9.
- **D-16:** **Edited text is trimmed.** The shared normalization (D-12) also trims leading and trailing whitespace of the new text. The D-13 no-op check compares against the **trimmed** current text, so saving a line that only has trailing spaces writes nothing. When the tag field and a leading `$NOMBRE: ` in the text both give tags, field tags come first, then text tags, and exact duplicates (case-insensitive) are dropped. Record as part of the ADR-055 extension (D-12).
- **D-17:** **Migration copy = earliest later date.** For PARSE-06, the copy of a migrated `[>]` task is the first-level task with exactly the same text after the checkbox (tags included) on the **earliest date later than the original's** (ties: first in file order), any state, dated under a valid heading. This keeps migration chains working (VIEW-03). Record as a new ADR and clarify `.spec/03-markdown-format.md` §3.8 wording.
- **D-18:** **"Hacer subtarea de la anterior" = exactly one unit.** The fix indents the malformed entry by exactly one indentation unit (level 1). The file's unit is whichever of tab or 4 spaces is used by more valid indented entry lines; a tie or none means tab (ADR-082). The fix is not offered when the malformed entry has no previous entry in its day. Record as a new ADR and add the wording to §3.9.
- **D-19:** **Tag inheritance is union** (ADR-085, `.spec/03-markdown-format.md` §3.7), transitive through ancestors; the stale "hereda si no tiene" wording in `09-tags.md` is the pending spec correction #2 in PROJECT.md and is not changed by this phase without the user's approval.
- **D-20:** **No core API for transitions the spec does not list** (e.g. swipe-left on a `DONE` task, text edit of a `MalformedEntry`); those are left to Phase 4 (CLAUDE.md rule 6).

### Claude's Discretion
- Test tooling: JUnit 4 (already in `gradle/libs.versions.toml`) vs JUnit 5 / Kotest, assertion library, and whether to add property-based round-trip tests. Must stay JVM-only and run without an emulator.
- Internal shape of the line model (raw bytes vs decoded text + separator per line, how BOM and final-newline state are carried), as long as round trip is byte-exact.
- Shape of the edit API (target line index + expected content, compound-edit type, inverse representation) and the diff-assert helper for writer tests.
- Package names inside `core` and the Kotlin JVM target. `core` is `kotlin("jvm")` and gets added to `settings.gradle.kts`.
- How the 10,000-line performance check is set up if touched here (formally Phase 3, §4.5).

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project rules
- `CLAUDE.md` — spec-first rules: read order, no code without an approved spec, stop on contradictions, update the spec at the end, never invent requirements.
- `.spec/README.md`, `.spec/00-overview.md` — required reading order and success criteria (SC-01).

### Format, parser and writer (core of this phase)
- `.spec/03-markdown-format.md` — all of it except §3.8/§3.8.1 (insertion, migrate copy): line classification §3.2, dates §3.3, states §3.4, indentation/hierarchy §3.5, notes §3.6, tags §3.7, malformed and fix §3.9, original–copy relation §3.9.1, line endings §3.10, other edits §3.11, worked examples §3.12, edge cases §6.
- `.spec/testing.md` §3 (fixtures), §4.1 (round trip), §4.2 (parser), §4.3 (writer; migrate cases deferred to Phase 3 per D-06), §6 rules.
- `.spec/02-architecture.md` §4 (line operations, inverse = undo), §5 (module layout, ADR-077), §6.2 (edit carries target line + expected content).
- `.spec/06-task-actions.md` §3.1, §3.3, §3.4 — state actions, parent drag, edit sheet rules.
- `.spec/07-create-entries.md` §3 edge rules — text normalization shared with edit (D-12).
- `.spec/08-notes.md` — note edit, convert, delete rules.
- `.spec/09-tags.md` — tags (note: its "inherits if no own tags" wording is stale; ADR-085 union wins, see `.planning/PROJECT.md` pending spec corrections #2).
- `.spec/glossary.md` — domain names used in code (`TaskState`, `Line` types).
- `.spec/decisions.md` — ADR-012, 013, 015, 030–037, 043, 055, 057, 079, 081–087, 089. Last ADR is ADR-107.

### Planning
- `.planning/ROADMAP.md` — Phase 2 success criteria and boundary notes 1 and 6.
- `.planning/REQUIREMENTS.md` — TEST-01, PARSE-01..07, SC-01, EDIT-01..05.
- `.planning/PROJECT.md` — pending spec corrections table (ADRs win over stale glossary/PRD wording).

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- None for `core`: the module does not exist yet (only `core/src/test/resources/fixtures/private/bullet-journal.md`, git-ignored).
- `gradle/libs.versions.toml` already pins Kotlin 2.2.10 and JUnit 4.13.2. A `kotlin-jvm` plugin alias needs adding.

### Established Patterns
- Single-module Android template in `app/` (AGP 9.5.3, Compose BOM 2026.02.01). `settings.gradle.kts` includes only `:app` and uses `FAIL_ON_PROJECT_REPOS` (repos declared centrally).
- Phase 1's throwaway `spike-glass/` module set the precedent of adding modules via `settings.gradle.kts` + catalog aliases.
- `app/build.gradle.kts` release R8 `packageScope` issue (`.spec/02-architecture.md` §10 open question) does not affect `core`.

### Integration Points
- `settings.gradle.kts`: `include(":core")`. `app` will depend on `core` later (Phase 3+), not required here.
- `.gitignore`: `**/fixtures/private/` (uncommitted, see D-02).

</code_context>

<specifics>
## Specific Ideas

- The real journal mixes tab and 4-space indentation in the same file and has 1- and 2-space entries. It is the best regression source for indentation, hierarchy (D-08..D-10) and the "dominant unit" rule. Use it, never print or commit its contents.
- The user's live file is `~/documents/notas/bullet-journal.md` (Syncthing). Tests must never read or write it (`.spec/testing.md` §6), only the fixture copy.

</specifics>

<deferred>
## Deferred Ideas

- Migrate / un-migrate writer cases from `.spec/testing.md` §4.3 → Phase 3 (D-06).
- Applying D-14 (reject note text that re-parses as a task) to note **creation** → Phase 3 insertion.
- Showing the validation error from D-14 to the user → Phase 4 UI.

</deferred>

---

*Phase: 02-parser-and-writer*
*Context gathered: 2026-12-02*
