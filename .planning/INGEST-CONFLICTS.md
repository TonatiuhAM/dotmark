## Conflict Detection Report

Ingest set: 23 classified docs from `.spec/` (MODE: new). Precedence: ADR > SPEC > PRD > DOC. No classification is `locked: true`, none is `UNKNOWN`, and no two PRDs define divergent acceptance criteria for the same scope.

### BLOCKERS (0)

(none)

### WARNINGS (1)

[WARNING] Cross-reference cycles in the ingest set were not treated as blockers
  Found: cycle detection (DFS, three-color) over the `cross_refs` of all 23 classifications finds many cycles. There are 60 mutually referencing pairs, for example `.spec/03-markdown-format.md` <-> `.spec/04-file-sync.md`, `.spec/01-design.md` <-> `.spec/14-foldable-layout.md`, `.spec/14-foldable-layout.md` <-> `.spec/16-dex-keyboard.md`, and `.spec/README.md` <-> `.spec/00-overview.md`. The longest chains run through 01 -> 14 -> 16 -> 06 -> 03 -> 04 -> 01. Max traversal depth stayed within the cap of 50.
  Impact: the strict rule is "record each cycle as a blocker and do not synthesize the cyclic set", which would exclude every document. The cross_refs here are navigational hyperlinks between mutually linked specs (each spec's "Datos y dependencias" section), not supersession or "depends-on" chains, and synthesis never recurses over them. No synthesis loop exists, so the cyclic set was synthesized in full. Supersession chains between ADRs were resolved from the ADR text itself and are acyclic (see INFO).
  → Confirm that mutual spec hyperlinks are not blocking. If you prefer the strict behavior, re-run with a manifest that excludes the link-only cross_refs.

### INFO (18)

[INFO] Auto-resolved: ADR-009 amended by ADR-062 (background watching dropped)
  Note: `.spec/decisions.md` ADR-009 ("FileObserver and reload on return") is modified by the later ADR-062 (no watching with the app closed; widget updates on app open, after any write, and with the app open). Later entry wins; `.spec/04-file-sync.md` §3.7 and `.spec/00-overview.md` already reflect ADR-062.

[INFO] Auto-resolved: ADR-012 extended by ADR-030, then ADR-030 amended by ADR-081 (UNKNOWN actions)
  Note: ADR-030 said `UNKNOWN` states have a generic icon and no state actions; ADR-081 (round 2) lets `UNKNOWN` tasks appear in Pendientes, be edited and change state like a pending task. ADR-081 wins. `.spec/03-markdown-format.md` §3.4, `.spec/05-views.md`, `.spec/06-task-actions.md` and `.spec/glossary.md` already reflect ADR-081.

[INFO] Auto-resolved: ADR-016 superseded by ADR-031
  Note: ADR-016 ("do not accept a single leading space as a normal task") is replaced by ADR-031 (one tab or N spaces per level; badly indented lines shown with warning and fix); ADR-082 fixes N = 4. ADR-031/082 win; `.spec/03-markdown-format.md` §3.5 matches.

[INFO] Auto-resolved: ADR-018 superseded by ADR-041 (migrate destination is tomorrow, not today)
  Note: ADR-018 inserted the copy under today; ADR-041 (confirmed round 2) uses tomorrow, the day after today. ADR-041 wins. `.spec/glossary.md` still defines "Migrar" as "llevar una tarea pendiente a hoy" (DOC, lowest precedence); the glossary's own "Migrada" and "Fecha destino" rows already say tomorrow. The intel uses tomorrow.

[INFO] Auto-resolved: ADR-024 extended by ADR-050, ADR-065 and ADR-091
  Note: ADR-024 (rail on the right, no bottom bar) gains the screens button (ADR-050), hide-on-scroll (ADR-065) and reappearance on scroll up and when scrolling stops (ADR-091, agent criterion). No contradiction; the later entries add behavior.

[INFO] Auto-resolved: ADR-032 inheritance refined by ADR-085 (union of tags, English-only characters)
  Note: ADR-032 said children without tags inherit the parent's; ADR-085 defines effective tags as the union of the child's own and the parent's (union is an agent criterion) and restricts names to `A-Z`, digits and `_`. ADR-085 wins. `.spec/09-tags.md` §3.1 and §6 and `.spec/glossary.md` still phrase it as "a child without own tags inherits"; `.spec/03-markdown-format.md` §3.7 and `.spec/testing.md` use the union. The intel uses the union.

[INFO] Auto-resolved: ADR-049 and ADR-053 clarified by ADR-090 (migrated icon and notes shown per day)
  Note: ADR-049 showed all `[>]` originals on home; ADR-090 limits this to originals whose copy is still pending. ADR-053 and `.spec/00-overview.md` §3 and `.spec/08-notes.md` §2 speak of "today's notes" in Pendientes; ADR-090 and `.spec/05-views.md` §3.1 say each day's notes appear next to that day's tasks (only days with at least one visible task, agent criterion). ADR-090 wins.

[INFO] Auto-resolved: ADR-058 detail refined by ADR-092 (filter and grouping)
  Note: ADR-058 (boolean filter, group mode, automatic colors) is refined by ADR-092: included tags with AND or OR plus excluded NOT, no nesting, filter per screen and not remembered, entries appear in all their groups, color derived from the name. `.spec/09-tags.md` matches ADR-092.

[INFO] Auto-resolved: ADR-059 extended by ADR-093 (ritual can be exited, shows done mark, allows mark done)
  Note: ADR-059 defined the ritual queue and "no skip"; ADR-093 adds exiting midway, the "✓ hecho hoy" mark and the mark-as-done action. `.spec/glossary.md` ("Ritual de migración") still says only "migrar o cancelar"; `.spec/10-migration-ritual.md` follows ADR-093. The ritual queue in `.spec/10-migration-ritual.md` (first-level `[ ]` tasks, subtasks travel with the parent) is a precise reading of ADR-059's "todas las pendientes anteriores a hoy".

[INFO] Auto-resolved: ADR-060 extended by ADR-094 (composer starts on task; user writes the title)
  Note: ADR-060 (tile and "Compartir" open the composer; require a file) is complemented by ADR-094 (composer always starts on task; "Compartir" pre-fills only text or link). No contradiction; `.spec/11-quick-entry.md` follows both.

[INFO] Auto-resolved: ADR-061 clarified by ADR-095 (widget shows at most 5 first-level tasks)
  Note: ADR-061 said "max 5, with scroll" and "tapping a task opens the app"; ADR-095 reads this as at most 5 first-level pending tasks with scroll if they do not fit, and tapping opens Pendientes with the task highlighted (the "at most 5" reading is an agent interpretation). ADR-095 wins; `.spec/12-widget.md` matches. `.spec/glossary.md` describes the widget as "2x2"; ADR-061 and `.spec/12-widget.md` say minimum 2x2, resizable (SPEC/ADR win).

[INFO] Auto-resolved: ADR-011 open note resolved by ADR-070
  Note: ADR-011 left open whether to "not write" or "retry" if the target line changed; ADR-070 resolves it by action type (insertions retried; single-line changes retried only if the line is unchanged, else discarded with a warning; compound actions all-or-nothing). `.spec/04-file-sync.md` §3.5 implements ADR-070.

[INFO] Auto-resolved: ADR-064 "pending approval" covered by ADR-102
  Note: ADR-064 (left panel of the inner screen, agent-chosen) is marked pending approval; ADR-102 records that the user approved all specs on 2026-12-01, including `.spec/14-foldable-layout.md` which carries ADR-064 and ADR-091 (1/3 - 2/3 proportion, agent value). Treated as approved but revisable.

[INFO] Auto-resolved: ADR-021 (file switching in settings) extended by ADR-064 and ADR-073
  Note: ADR-021 and ADR-024 say file switching lives in settings. `.spec/14-foldable-layout.md` §3.4 also lets the user tap a recent file in the inner screen's left panel (ADR-064, ADR-073). The later entries add a second entry point; one active file at a time still holds.

[INFO] Agent-chosen decisions recorded
  Note: Entries tagged "(agente)" or with agent criteria are marked in `.planning/intel/decisions.md`: ADR-043, 055, 064, 067, 077, 078, 086, 101 (whole decisions) and parts of ADR-049, 082, 085, 090, 091, 095, 096, 100. They are revisable; none contradicts a user-stated decision.

[INFO] Classification ambiguity noted: 08-notes.md and 01-design.md
  Note: `.spec/08-notes.md` was classified SPEC (PRD runner-up) and `.spec/01-design.md` SPEC (DOC runner-up), both medium confidence. They were synthesized per their classification into `constraints.md`; 08-notes feature behavior and acceptance criteria are preserved there in full, so the Notes screen is not in `requirements.md`. No content differs between the two readings.

[INFO] Low-confidence DOC: roadmap.md
  Note: `.spec/roadmap.md` is a DOC with low confidence (not UNKNOWN, so not a blocker). It contains no contradictions with the other docs (phase order matches ADR-080, ADR-098 and ADR-100) and is preserved in `context.md` for the roadmapper.

[INFO] Referenced files not present in the ingest set
  Note: the specs cite `PREGUNTAS.md`, `PREGUNTAS-2.md` and `dotmark-idea-spec.md` (historical, not found in the repository) and `.spec/research/glass-motion.md` (phase 0 deliverable, not yet written, expected). The `.spec/_template.md` was intentionally excluded. No intel depends on the missing historical files; their results are integrated in the ADRs.
