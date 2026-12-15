---
phase: 06-widget
plan: 09
subsystem: specs
tags: [spec-closeout, adr-261, adr-262, widget, requirements, validation]

# Dependency graph
requires:
  - phase: 06-08
    provides: "The user's device review of the widget, verbatim, and the list of checks not run"
  - phase: 06-01
    provides: "Task 2, the widget placed on the Fold in debug and release"
provides:
  - "Spec 12 Implementado except one criterion (tags, counter and «+N más» not seen on the Fold), with the approved copy, TalkBack, readings and the ADR-062 reading in its text"
  - "The widget criteria of specs 05, 04 and testing.md ticked; spec 05 Implementado with no salvo"
  - "Spec 01 §8: the highlight's 600 ms hold and 60 dp offset"
  - "Spec 02 §10: a note on the packageScope crash seen again; the question stays open"
  - "ADR-261 (implementation decisions, code names, readings, release fixes, WidgetDraw) and ADR-262 (values seen on the Fold)"
  - "WID-02 and WID-03 complete; WID-01 Pending with its reason"
  - "06-VALIDATION statuses and manual results"
affects: [06-verify, 07]

plan_head_before: 80213a6406388dfed9a959f57d3a4fdc9cd30eb3
actuals:
  tokens: 14000   # chars/4 over the realized diff 80213a6..HEAD (44,625 changed chars) plus this SUMMARY
  tasks: 2
  commits: 3      # git rev-list --count 80213a6..HEAD after this SUMMARY's commit: 63c16c3, 8bd0021 and this SUMMARY's

tech-stack:
  added: []
  patterns:
    - "A spec closes as «Implementado, salvo …» when a criterion was built and tested but not seen on the device (05.1 precedent, ADR-257 (g))"

key-files:
  created:
    - .planning/phases/06-widget/06-09-SUMMARY.md
  modified:
    - .spec/12-widget.md
    - .spec/05-views.md
    - .spec/04-file-sync.md
    - .spec/testing.md
    - .spec/01-design.md
    - .spec/02-architecture.md
    - .spec/README.md
    - .spec/decisions.md
    - .planning/REQUIREMENTS.md
    - .planning/ROADMAP.md
    - .planning/PROJECT.md
    - .planning/phases/06-widget/06-VALIDATION.md

key-decisions:
  - "06-09: the phase's ADRs are ADR-261 (implementation) and ADR-262 (values on the Fold); ADR-259 and ADR-260 were already taken by the Fold review's own decisions"
  - "06-09: spec 12 is «Implementado, salvo» its row-content criterion (tags, counter, «+N más»), built and JVM-tested but not looked at on the Fold"
  - "06-09: WID-01 stays Pending because that criterion is its row content; WID-02 and WID-03 complete (their spec 12 criteria confirmed on the Fold)"
  - "06-09: spec 02 §10's packageScope question stays open, with a note that the same IllegalAccessError was seen again (kotlin.sequences, Glance's SessionWorker)"

requirements-completed: [WID-01, WID-02, WID-03]  # WID-01 completed after the summary: the user accepted the row-content criterion on the JVM tests (ADR-262)

coverage:
  - id: D1
    description: "Spec 12 Implementado (salvo one criterion), 8 of 9 criteria ticked from the Fold review, the Estado naming the open one"
    requirement: WID-01
    verification:
      - kind: other
        ref: "grep -c '^- \\[x\\]' .spec/12-widget.md = 8; grep -c '^- \\[ \\]' .spec/12-widget.md = 1; Estado starts with Implementado"
        status: pass
    human_judgment: true
    rationale: "Whether a criterion counts as confirmed rests on the user's verbatim answers in 06-08-SUMMARY"
  - id: D2
    description: "The widget criteria of specs 05, 04 and testing.md ticked; spec 02 §9 and spec 00 §5 Phase 7 items untouched"
    verification:
      - kind: other
        ref: "Task 1 greps (05, 04, testing ticked; 02 guard = 1; 600 ms in spec 01 = 2)"
        status: pass
    human_judgment: false
  - id: D3
    description: "ADR-261 and ADR-262 recorded; WID-02 and WID-03 complete; no translucent widget wording left; no code changed"
    requirement: WID-03
    verification:
      - kind: other
        ref: "Task 2 greps; git diff --quiet HEAD -- app core gradle; gate 2546/0"
        status: pass
    human_judgment: false

# Metrics
duration: 10min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 09: The widget's spec close-out Summary

**Spec 12 is closed as «Implementado, salvo» one criterion: the tags, the subtask counter and «+N más» are built and JVM-tested but were not looked at on the Fold. The other 8 criteria are ticked from the user's Fold review. The widget criteria of specs 05, 04 and testing.md are ticked, and spec 01 §8 states the highlight's 600 ms hold and 60 dp offset. The phase's decisions are ADR-261 (implementation, code names, readings, the release fixes, WidgetDraw) and ADR-262 (values seen on the Fold). WID-02 and WID-03 are complete; WID-01 stayed Pending for the unseen row content until the user accepted it the same day (see "Update after the summary").**

## Performance

- **Duration:** about 10 min (with plan 06-08's SUMMARY, 06-01's Task 2 record and the debug archive before it, the session took about 1 h)
- **Started:** 2026-12-15T03:13Z (2026-12-14 in Mexico City)
- **Completed:** 2026-12-15T03:22Z
- **Tasks:** 2 of 2
- **Files modified:** 12

## Accomplishments
- **Spec 12:**
  - §3: the ADR-062 reading.
  - §4: the approved copy, TalkBack descriptions and readings, citing ADR-258 and ADR-261.
  - §7: 8 of 9 criteria ticked. The ninth, «Cada tarea con círculo, texto y tags; contador de subtareas pendientes; «+N más» con más de 5», stays unticked with its reason.
  - §9: «Implementado, salvo un criterio de §7 …», dated 2026-12-14.
- **Spec 05:** the widget highlight criterion ticked; Estado Implementado with no salvo.
- **Spec 04:** the widget refresh criterion ticked; Estado still Aprobado (its 10,000-line criterion is open).
- **testing.md:** the widget item of §4.6 ticked.
- **Spec 01 §8:** the hold (600 ms) and the offset (60 dp, only when the row is not wholly in view).
- **Spec 02 §10:** the note asked for. The `packageScope` release crashed again at start with the same `IllegalAccessError`, on `kotlin.sequences`, in Glance's `SessionWorker`. The working release is still the full-R8 build made with the out-of-repo init script. The question stays open.
- **README:** spec 12's row and its paragraph.
- **ADR-261:**
  - The code names, including WidgetDraw.
  - The own undo stack, the re-found anchor, the request contract.
  - The ADR-062 reading of the in-process refresher.
  - WidgetDraw in place of `updateAll` (root cause in the debug file), and the 250 ms counted from the first drawn render.
  - The release fixes: WorkManager 2.11.2, the user's A2 answer, and the ActionCallback keep rule.
  - The counter and grouped-mode readings, with the user's verbatim answers.
  - R-6, and home_screen only.
- **ADR-262:** each proposed value seen, changed or not seen on the Fold; the 60 dp offset confirmed on both displays.
- **REQUIREMENTS:** WID-02 and WID-03 complete; WID-01 Pending, with a note on why (complete since the update at the end).
- **Stale wording:** the ROADMAP's Phase 8 criterion 1 and PROJECT.md line 138 no longer call the widget translucent.
- **06-VALIDATION:**
  - Every Status filled in, and every manual Result.
  - `wave_0_complete: true`.
  - `nyquist_compliant` left false: row 06-08-T2 is partial.

## Criteria: ticked and unticked

| Spec | Criterion | State | Source |
|---|---|---|---|
| 12 | Widget de mínimo 2x2, redimensionable | ticked | resize answers (debug, release, fold/unfold) |
| 12 | Como máximo 5 pendientes de primer nivel, con scroll | ticked | the user's answer to 06-01's checks a-c (check b expected at most 5 and scroll), plus WidgetTasksTest |
| 12 | El checkbox marca sin abrir la app y la tarea desaparece al momento | ticked | the release tick answers; final diff of the copy |
| 12 | Botón de entrada rápida que abre el compositor | ticked | «Toca el mas si abre el creador de tarea diectamente…»; two tasks created through it |
| 12 | Tocar una tarea abre Pendientes con esa tarea resaltada | ticked | «…al presionar saobre una tarea se abre la app y me resalta durante unos segundos la misma» |
| 12 | Fondo sólido del color del panel con los colores del tema | ticked | «El color del widget y todo en general me encanta»; «Al cambiar el tema se cambia tambien en el widget» (Automático with the app closed not recorded) |
| 12 | Cada tarea con círculo, texto y tags; contador; «+N más» | **unticked** | tags, the counter and «+N más» were not looked at on the Fold; only JVM tests (TasksWidgetContentTest, WidgetTasksTest) |
| 12 | En 2x2 una línea; en mayores hasta 2 líneas | ticked | 2x2 seen with one line cut (then ADR-259); «conforme se redimenciona los textos se alargan o se ocntraen…» |
| 12 | Se actualiza tras las escrituras y al abrir la app | ticked | the final release run («nada se retraso»); the user's app changes and theme change reached the widget |
| 05 | Al abrir desde el widget, la tarea indicada se resalta | ticked | the task-tap answer; offset on both displays |
| 04 | Al abrir o volver a la app, se recarga y se actualiza el widget | ticked | WidgetRefresherTest; the widget followed the app on the Fold |
| testing | Widget: el checkbox escribe y la tarea desaparece; se actualiza al abrir la app | ticked | WidgetTickTest, WidgetDrawTest, WidgetRefresherTest; the Fold run |
| 02 §9 / 00 §5 | the widget, tile and «Compartir» items | untouched | Phase 7 (guard: `grep -c` on spec 02 = 1) |

## Task Commits

1. **Task 1: Spec 12 Implementado, and the widget criteria of specs 05, 04, 01 and testing.md** - `63c16c3` (docs)
2. **Task 2: The phase's ADRs, requirements, stale planning text and the validation map** - `8bd0021` (docs)

**Plan metadata:** this SUMMARY's commit.

## Gate
`bash gate.sh 06-09`: run twice, once before the docs of this plan and once on the final tree. Both gave `GRADLE_EXIT=0`, **tests 2546, failures 0, errors 0**, with verify-schema-drift, verify-codebase-drift and ui-safety-gate `"block": false`. MorphMatrixTest did not fail, so no rerun was needed. No file under app/, core/ or gradle/ changed in this plan.

## Acceptance criteria

| Criterion | Result |
|---|---|
| `grep -c '^- \[x\]' .spec/12-widget.md` >= 9 | **8**: deviation 2, by the orchestrator's instruction |
| `grep -c '^- \[ \] Al abrir desde el widget' .spec/05-views.md` == 0 | PASS (0) |
| `grep -c '^- \[ \] Al abrir o volver a la app, se recarga y se actualiza el widget' .spec/04-file-sync.md` == 0 | PASS (0) |
| `grep -c '^- \[ \] Widget: el checkbox escribe' .spec/testing.md` == 0 | PASS (0) |
| `grep -c '600 ms' .spec/01-design.md` >= 1 | PASS (2) |
| spec 02 §9 guard == 1 | PASS (1) |
| `grep -c '^### ADR-259' .spec/decisions.md` == 1 | PASS (1, the floating "+"); the phase's ADRs are 261 and 262 (deviation 1), each 1 |
| `grep -c '^- \[x\] \*\*WID-0' .planning/REQUIREMENTS.md` >= 3 | **2**: deviation 3 |
| `grep -c 'the widget stays translucent without blur' .planning/ROADMAP.md` == 0 | PASS (0) |
| `grep -c 'widgets translucent without blur' .planning/PROJECT.md` == 0 | PASS (0) |
| `grep -c 'WidgetTaskRef' .spec/decisions.md` >= 1 | PASS (2) |
| `git diff --quiet HEAD -- app core gradle` | PASS |

## Decisions Made
- The ADR numbers were moved to 261 and 262, as the orchestrator said.
- WID-01 stays Pending. That is a judgement on the orchestrator's rule, "complete only if their criteria are confirmed": the unconfirmed spec 12 criterion is about the content of the list's rows, which is WID-01's (traceability REQ-widget-list). WID-01's own text does not name tags, the counter or «+N más», so if the orchestrator reads the rule by the requirement's text, WID-01 can be flipped without any other change.
- WID-02 is complete on its spec 12 criteria (tick, "+", task tap with highlight). Two edge cases of spec 12 §6 were not run on the device: a discarded write making the task come back, and the no-permission message. JVM tests cover both (WidgetTickTest stale cases, TasksWidgetContentTest, WidgetRefresherTest). The plan's design left such states to those tests.
- `nyquist_compliant` is not set to true, because row 06-08-T2 is partial.
- ADR-261 says that the comment in `gradle/libs.versions.toml` cites "ADR-259" for the WorkManager pin, and that it means ADR-261. The comment itself is not changed, since this plan changes no file under gradle/.

## Deviations from Plan

**1. [Orchestrator instruction] ADR numbers**
- The plan reserved ADR-259 and ADR-260. Plan 06-08 used them for the user's own decisions, so the phase's ADRs are ADR-261 (implementation) and ADR-262 (values). Spec 12 §4 cites ADR-258 and ADR-261, and spec 01 §8 cites ADR-262. The plan's greps on `^### ADR-259`/`ADR-260` still pass, but they now find the Fold review's ADRs.

**2. [Orchestrator instruction] Spec 12 criterion left unticked**
- The plan's verify asks for 0 unticked criteria in spec 12. One is left unticked because the device session did not confirm it, as the orchestrator instructed; the Estado reads «Implementado, salvo …», as in phase 5.1. The plan's Task 1 automated verify therefore exits 1 on `grep -c '^- \[ \]' = 0`. Every other part of it passes.

**3. [Orchestrator instruction] WID-01 not marked complete**
- The plan's Task 2 verify asks for 3 complete WID rows; there are 2 (see Decisions Made).

**4. [Orchestrator instruction] Spec 02 §10 note**
- Added, and spec 02's date updated. The plan did not list spec 02 among its files; the orchestrator asked for the note. The question stays open.

**5. Plan line in the ROADMAP**
- The 06-09 plan line named "ADR-259 and ADR-260"; it now names ADR-261 and ADR-262, so the roadmap matches the ADRs.

---

**Total deviations:** 5, all from the orchestrator's instructions or following from them. **Impact:** spec 12 is not fully Implementado. One device look at a task with tags and pending subtasks, and at a copy with more than 5 open tasks, would close its last criterion and WID-01.

## Issues Encountered
None.

## Known Stubs
None.

## Threat Flags
None (documentation only).

## Next Phase Readiness
- Phase 6 has every plan summarized. Still open: spec 12's row-content criterion and WID-01 (needs one look on the Fold), the device checks that 06-08 did not run (listed in its SUMMARY), spec 02 §10's `packageScope` question, and the journal-copy comparison files left in `/data/local/tmp` on the phone.
- Ready for `/gsd-verify-work 6` and then Phase 7.

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- Commits 63c16c3 and 8bd0021 are ancestors of HEAD; every modified file exists; the acceptance greps give the values in the table above; the gate is 2546/0.


## Update after the summary (2026-12-14)

The user was asked whether to look at the tags, the subtask counter and «+N más» on the Fold or accept the JVM tests, and answered «Darlo por bueno». The criterion is ticked, spec 12 is Implementado (no «salvo»), the acceptance is recorded in ADR-262, and WID-01 is complete.
