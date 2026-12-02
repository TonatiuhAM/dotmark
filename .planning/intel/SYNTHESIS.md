# Synthesis Summary

Entry point for `gsd-roadmapper`. Mode: new. Precedence: ADR > SPEC > PRD > DOC. Synthesized 2026-12-01 from 23 classified docs in `/home/tona/repos/dotmark/.spec/` (all specs Aprobado per ADR-102; `_template.md` excluded). Intel is in English; domain terms, IDs and section refs are verbatim.

## Doc counts by type
- ADR: 1 (`decisions.md`, a log of ADR-001 to ADR-102)
- SPEC: 6 (`01-design`, `02-architecture`, `03-markdown-format`, `04-file-sync`, `08-notes`, `testing`)
- PRD: 12 (`00-overview`, `05-views`, `06-task-actions`, `07-create-entries`, `09-tags`, `10-migration-ritual`, `11-quick-entry`, `12-widget`, `13-notifications`, `14-foldable-layout`, `15-settings`, `16-dex-keyboard`)
- DOC: 4 (`README`, `glossary`, `references`, `roadmap` (low confidence))
- UNKNOWN: 0
- Total: 23

## Decisions
- 102 decisions (ADR-001 to ADR-102) in `/home/tona/repos/dotmark/.planning/intel/decisions.md`.
- Locked: 0. The classification marks the ADR log `locked: false` (no per-ADR "Accepted" field); ADR-102 records the user's approval of all specs on 2026-12-01. Treat non-superseded entries as current.
- Superseded or amended chains resolved in favor of the later entry: ADR-009 -> 062, ADR-012 -> 030 -> 081, ADR-016 -> 031, ADR-018 -> 041, ADR-024 -> 050/065/091, ADR-032 -> 085, ADR-049/053 -> 090, ADR-058 -> 092, ADR-059 -> 093, ADR-060 -> 094, ADR-061 -> 095, ADR-011 -> 070.
- Agent-chosen ("agente"): ADR-043, 055, 064, 067, 077, 078, 086, 101 plus parts of 049, 082, 085, 090, 091, 095, 096, 100.

## Requirements
- 39 requirements in `/home/tona/repos/dotmark/.planning/intel/requirements.md`, derived only from PRD scope, behavior and acceptance criteria.
- IDs: REQ-overview-purpose, -in-scope, -non-goals, -general-behavior, -objectives, -success-criteria; REQ-views-pending-home, -state-screens, -edge-cases; REQ-actions-tap-circle, -swipe-migrate, -swipe-cancel, -edit-delete, -undo-feedback; REQ-create-composer, -children, -text-rules; REQ-tags-syntax-display, -filter, -group-colors; REQ-ritual-queue-actions, -exit-memory; REQ-quick-tile-share, -no-file; REQ-widget-list, -interactions, -refresh; REQ-notif-schedule, -scheduling-permissions; REQ-layout-outer, -screens-menu, -rail-scroll, -inner, -continuity-lefty; REQ-settings-options, -behavior; REQ-dex-mouse, -keyboard, -multiwindow.
- The Notes screen (spec 08) was classified SPEC, so its behavior is in `constraints.md` ("Notes screen: behavior and data"); the roadmapper should treat it as a Phase 3 feature (roadmap lists spec 08 in phase 3).

## Constraints
- 20 entries in `/home/tona/repos/dotmark/.planning/intel/constraints.md`: 6 nfr, 6 schema, 6 protocol, 2 api-contract.
- Sources: 01-design (5 entries), 02-architecture (3), 03-markdown-format (6), 04-file-sync (3), 08-notes (1), testing (2).

## Context topics
- 6 topics in `/home/tona/repos/dotmark/.planning/intel/context.md`: roadmap (phases 0-7, preserved), spec index and working rules, glossary, references, open questions carried, referenced-but-absent files.
- Open questions: none formal in any spec. Provisional items carried: spec 01 glass/spacing/typography/motion tokens pending phase 0 research; ADR-043 to be reviewed with the real fixture; agent-chosen values revisable.

## Conflicts
- 0 blockers, 1 competing-variants/warning (cross-reference cycles not treated as blockers; needs your confirmation), 18 auto-resolved/info.
- Detail: `/home/tona/repos/dotmark/.planning/INGEST-CONFLICTS.md`.

## Pointers
- Decisions: `/home/tona/repos/dotmark/.planning/intel/decisions.md`
- Requirements: `/home/tona/repos/dotmark/.planning/intel/requirements.md`
- Constraints: `/home/tona/repos/dotmark/.planning/intel/constraints.md`
- Context: `/home/tona/repos/dotmark/.planning/intel/context.md`
- Conflicts report: `/home/tona/repos/dotmark/.planning/INGEST-CONFLICTS.md`
- Classifications: `/home/tona/repos/dotmark/.planning/intel/classifications/`
