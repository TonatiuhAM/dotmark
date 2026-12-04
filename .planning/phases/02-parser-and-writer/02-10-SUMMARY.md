---
phase: 02-parser-and-writer
plan: 10
subsystem: spec
tags: [spec, adr, gap-closure, markdown-format, fixture]

requires:
  - phase: 02-parser-and-writer
    provides: plan 02-09 UAT with gaps G-02-1 and G-02-2; ADR-117, ADR-119
provides:
  - ADR-121 (supersedes ADR-117) recording the user's decision for «hacer subtarea de la anterior»
  - spec 03 §3.9 rule that plan 02-11 implements
  - «fixture real» wording aligned with ADR-119 in testing.md, spec 03, glossary
affects: [02-11, phase-4-ui-correction-actions]

actuals:
  tokens: 627
  tasks: 2
  commits: 2
plan_head_before: 0a3580463cc98fa8b9bd3a6f01b2a94c7f046021
plan_head_after: 5e00706920ed44c3713a2a0da16de6ac53e7912f

tech-stack:
  added: []
  patterns: ["replaced ADR keeps its text with a first-line «Reemplazada por» mark", "derived rules labelled «derivado de ADR-NNN», only user decisions attributed to the user"]

key-files:
  created: []
  modified:
    - .spec/decisions.md
    - .spec/03-markdown-format.md
    - .spec/testing.md
    - .spec/glossary.md
    - .planning/REQUIREMENTS.md

key-decisions:
  - "ADR-121 supersedes ADR-117: «hacer subtarea de la anterior» leaves the malformed entry one level below the previous entry of its day, whatever that entry's level, in the file's dominant unit (4 spaces dominant + previous with a tab = 8 spaces)"
  - "ADR-027 and ADR-079 are qualified by ADR-119 with a first-line mark; their historical text is untouched"

requirements-completed: [EDIT-04, TEST-01]

coverage:
  - id: D1
    description: "ADR-121 supersedes ADR-117 and spec 03 §3.9 + EDIT-04 state the new «hacer subtarea de la anterior» rule"
    requirement: "EDIT-04"
    verification:
      - kind: other
        ref: "plan 02-10 Task 1 automated verify (hash guards + ADR-121 greps)"
        status: pass
    human_judgment: true
    rationale: "Spec wording of a user decision; the user re-checks G-02-1 at UAT re-verification and confirms the derived rules"
  - id: D2
    description: "«fixture real» wording in testing.md, spec 03 and glossary says de-personalised copy (ADR-119); ADR-027/079 carry a qualifying mark"
    requirement: "TEST-01"
    verification:
      - kind: other
        ref: "plan 02-10 Task 2 automated verify (hash guards + grep for despersonalizada)"
        status: pass
    human_judgment: true
    rationale: "Spec wording the user asked to update; the user re-checks G-02-2 at UAT re-verification"

duration: 2 min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 10: Spec first for gaps G-02-1 and G-02-2 Summary

**ADR-121 supersedes ADR-117 so «hacer subtarea de la anterior» makes the entry the child of the previous entry (dominant unit), and every «fixture real» line now says what ADR-119 records: a de-personalised, unversioned copy.**

## Performance

- **Duration:** 2 min
- **Started:** 2026-12-04T05:24:53Z
- **Completed:** 2026-12-04T05:26:10Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- ADR-121 added at the end of the 2026-12-03 section; ADR-117 marked «Reemplazada por ADR-121» with its text intact.
- Spec 03 §3.9 «Hacer subtarea de la anterior» bullet rewritten with the two-tabs and 8-spaces examples, citing ADR-121, with derived rules labelled «derivado de ADR-110 y ADR-112» and «derivado de ADR-082». EDIT-04 in REQUIREMENTS.md follows it.
- Fixture wording updated in testing.md (§3, §4.1, §6, §7), spec 03 (§3.10, §7) and the glossary «Fixture» row; ADR-027 and ADR-079 gain «Matizada por ADR-119».
- All integrity hash guards of the plan hold; no Kotlin file and no other `.spec/` file touched; the private fixture was never opened.

## Task Commits

1. **Task 1: G-02-1 spec first (ADR-121, spec 03 §3.9, EDIT-04)** - `4bb709f` (docs)
2. **Task 2: G-02-2 fixture wording and ADR-027/079 marks** - `5e00706` (docs)

**Plan metadata:** committed separately (docs: complete plan)

## Files Created/Modified
- `.spec/decisions.md` - ADR-121; marks on ADR-117, ADR-027, ADR-079
- `.spec/03-markdown-format.md` - §3.9 bullet, §3.10 bullet, §7 criterion
- `.spec/testing.md` - §3, §4.1, §6, §7 fixture lines
- `.spec/glossary.md` - «Fixture» row
- `.planning/REQUIREMENTS.md` - EDIT-04 wording and ADR-121 citation

## Decisions Made
- **STATE.md blocker resolved (G-02-2):** the item «spec wording "fixture real" (testing.md, spec 03, ADR-027, ADR-079) vs ADR-119 awaits the user's decision» is resolved by this plan: the user answered «Actualizarla» on 2026-12-03 and the wording now matches ADR-119.
- **G-02-1 user decisions (attributed to the user in ADR-121):** one level below the previous entry whatever its level, offered whenever the day has a previous entry; indentation in the file's dominant unit even if the previous entry uses the other unit (answer «Unidad dominante»).
- **G-02-1 open points, settled by derivation (labelled «derivado de» in ADR-121 and §3.9, not attributed to the user, so the verifier and the user can re-check them):**
  1. Which line is «la entrada anterior»: nearest Task or Note above without crossing a valid `# AAAA` or `## DD.Mmm.Ddd`, skipping opaque lines, `MalformedDayHeading` and other `MalformedEntry`. Derived from ADR-110 and ADR-112 (also the scope ADR-117 already used).
  2. What the dominant unit is: tab or 4 spaces by count of valid indented entries, tab on a tie or with none. Derived from ADR-082 (`JournalModel.dominantIndentUnit`, 02-05).
  - Also derived: the re-read check that the corrected line's parent is the previous entry (ADR-114).
- UAT note for plan 02-11: two spaces is not a valid unit (03 §3.5, ADR-082), so it only matters as the indentation of the malformed line itself, never as a dominant unit.

## Deviations from Plan

None - plan executed exactly as written. The §9 «Última actualización» lines of spec 03 and testing.md already read 2026-12-03 (today), so they did not change, as the plan allows.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- Plan 02-11 can now implement ADR-121 / §3.9 in `FixEdits.makeChildOfPrevious` (spec first satisfied).
- Pending, unchanged and needing their own approval: glossary corrections for «Migrar», the ritual and the widget.

## Self-Check: PASSED

- Commits `4bb709f` and `5e00706` are ancestors of HEAD.
- Both task verify commands passed; `.spec/` hash guards hold; EDIT-04 cites ADR-121.

---
*Phase: 02-parser-and-writer*
*Completed: 2026-12-03*
