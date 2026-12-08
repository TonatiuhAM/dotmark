---
phase: 05-inner-screen
plan: 10
subsystem: spec-close-out
tags: [spec-close-out, adr, glossary, validation-map, criteria, change-requests]

requires:
  - phase: 05-inner-screen
    provides: "Plans 05-01..05-09 and 05-11..05-17: the code, the tests and the Z Fold device run this plan ticks against"
provides:
  - "Spec 14 Estado Implementado with its eight criteria ticked; spec 01 section 11 rail criterion, spec 03 section 7 and testing.md 4.3 Corregir todo, spec 15 section 7 recents, testing.md 4.6 fold and left-handed lines"
  - "ADR-213 (code names of Phase 5) and ADR-214 to ADR-218 (execution decisions), glossary code-name cells"
  - "05-VALIDATION.md filled with the real test classes and commands, Wave 0 checked, SC-06/SC-07 manual rows and the frame budget left pending"
affects: [end-of-phase UAT, /gsd-verify-work, /gsd-validate-phase, ship]

plan_head_before: cc85d89ce984378e23808a9ca92edaf10b7d6b46
plan_head_after: 410b780f25572c7425a98d0dac351efe0f57cbeb
actuals:
  tokens: 8600
  tasks: 2
  commits: 2

tech-stack:
  added: []
  patterns:
    - "A criterion is ticked only with a named passing test or device run; a physical-device or human-judgment proof stays open and is listed for the UAT"

key-files:
  created: []
  modified:
    - .spec/14-foldable-layout.md
    - .spec/01-design.md
    - .spec/03-markdown-format.md
    - .spec/04-file-sync.md
    - .spec/15-settings.md
    - .spec/testing.md
    - .spec/decisions.md
    - .spec/glossary.md
    - .planning/phases/05-inner-screen/05-VALIDATION.md

key-decisions:
  - "ADR-213 records the Phase 5 code names (glossary rule); ADR-214 to ADR-218 record the execution decisions of the SUMMARY files that change what the user sees or how continuity is built; the frame-budget outcome is recorded as measured and NOT decided (ADR-218)"
  - "ADR-207 and ADR-212 are not edited: no reading has been confirmed since the 2026-12-08 answers, so their 'Pendientes de confirmación del usuario' marks stay"
  - "LAY-04, LAY-05 and LAY-06 are marked complete (proven by the named tests); SC-06 and SC-07 stay Pending because their proof is the physical hinge and the thumb reach (HC-1, HC-2)"

requirements-completed: [LAY-04, LAY-05, LAY-06, EDIT-04, SET-02]

coverage:
  - id: D1
    description: "Spec 14 section 7: the six open criteria ticked (rail hide, 1/3-2/3, interior panel with calendar and rail, Fechas calendar, continuity, left-handed) and Estado set to Implementado"
    requirement: "LAY-04"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt, PaneLayoutTest.kt, NavPaneTest.kt, DayViewTest.kt, domain/MonthCalendarTest.kt, ContinuityTest.kt, LeftHandedTest.kt, HideOnScrollTest.kt (full suite 1166 tests, 0 failures)"
        status: pass
      - kind: automated_ui
        ref: "adb shell am instrument -w -e class dev.tonatiuham.dotmark.ui.InnerScreenInstrumentedTest (OK (5 tests), plan 05-09)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Corregir todo, recents by name and the spec 01 rail line ticked in specs 03, 15, testing.md and 01 with their named tests"
    requirement: "EDIT-04"
    verification:
      - kind: unit
        ref: "core FixAllTest, FixAllActionTest; app EntryUseCasesTest, FormatFixAllTest, RecentNamesTest, SettingsScreenTest, NavPaneTest, HideOnScrollTest, ShellLayoutTest"
        status: pass
    human_judgment: false
  - id: D3
    description: "ADR-213 to ADR-218, glossary cells and 05-VALIDATION.md recorded"
    verification:
      - kind: other
        ref: "plan 05-10 Task 2 automated verify (grep checks) exit 0; git diff --numstat of decisions.md 30 added, 0 deleted"
        status: pass
    human_judgment: true
    rationale: "Whether the execution ADRs restate the SUMMARY decisions faithfully, and whether the frame-budget outcome is described without deciding it, needs a human read"
  - id: D4
    description: "Criteria that wait for the physical phone: fold/unfold with the hinge, thumb reach, the frame-budget decision, the real look at 234 dp"
    requirement: "SC-06"
    verification: []
    human_judgment: true
    rationale: "Physical hinge, ergonomics and acceptable frame cost are the end-of-phase UAT (HC-1, HC-2, HC-3 of 05-09)"

duration: 5 min
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 10: Spec close-out Summary

**Spec 14 is Implementado (eight criteria ticked with named tests), the criteria of the 2026-12-07 change requests are ticked in specs 01, 03, 15 and testing.md, the Phase 5 code names and five execution decisions are ADR-213 to ADR-218, and 05-VALIDATION.md maps every requirement to the real test classes while the physical-device checks (fold, thumb reach, frame-budget decision) stay open for the UAT.**

## Performance

- **Duration:** 5 min (documentation only, no Gradle source change)
- **Started:** 2026-12-08T15:43:49Z
- **Completed:** 2026-12-08T15:48:30Z (the SUMMARY and tracking commit follow)
- **Tasks:** 2
- **Files modified:** 9 (8 under `.spec/` and 05-VALIDATION.md; no file created besides this SUMMARY)

## Accomplishments

### Task 1: criteria ticked (commit 33e4d93)

| Spec line | Proof (named, passing) |
|---|---|
| 14 §7 rail and "+" hide on scroll, reappear on scroll up or stop, spring | `HideOnScrollTest` (9), `ShellLayoutTest`, the panel-rail hide tests of `NavPaneTest` (05-17 `scrollingThePanelDownHidesItsRailAndScrollingUpOrStoppingBringsItBack`), and 04-UAT item 1 (touch, springs, scroll) recorded `pass` |
| 14 §7 panes 1/3 - 2/3 | `TwoPaneLayoutTest` (exact thirds within 1 px), `PaneLayoutTest` |
| 14 §7 interior: panel with pantallas, tags, month calendar, recents and rail; content and "+" right | `TwoPaneLayoutTest`, `NavPaneTest`, `DayViewTest`, `InnerScreenInstrumentedTest` (OK 5 tests on the final build) |
| 14 §7 «Fechas» is a month calendar | `MonthCalendarTest` (12), `NavPaneTest`, `DayViewTest` |
| 14 §7 fold/unfold keeps screen, scroll, selection, filter, open sheets | `ContinuityTest` (21 tests, every row of the UI-SPEC continuity table, rail and menu included), `InnerScreenInstrumentedTest` |
| 14 §7 left-handed (outer; inner with the rail following the panel) | `LeftHandedTest` (20) |
| 01 §11 no bottom bar; "+" and rail floating in the thumb zone, hide on scroll with bouncy spring | `HideOnScrollTest`, `ShellLayoutTest`, `LeftHandedTest`, `TwoPaneLayoutTest`, 04-UAT item 1 |
| 03 §7 and testing.md 4.3 "Corregir todo" | `FixAllTest` (12, byte integrity and one-by-one oracle), `FixAllActionTest` (9), `EntryUseCasesTest`, `FormatFixAllTest` (9, end to end on temporary files) |
| 15 §7 recents show the file name | `RecentNamesTest` (12), `SettingsScreenTest`, `NavPaneTest` |
| testing.md 4.6 state survives fold; left-handed and rail hide | `ContinuityTest`, `InnerScreenInstrumentedTest`; `LeftHandedTest`, `HideOnScrollTest`, `NavPaneTest` |

Counts after the task: spec 14 has 8 ticked of 8 (was 2), testing.md 52 (was 49), spec 03 20 (was 19), spec 15 4 (was 3), spec 01 2 (was 1). Spec 14 Estado is Implementado; spec 03 stays Implementado; specs 01, 15 and testing.md keep Aprobado (other criteria are open for later phases). "Última actualización" is 2026-12-08 in specs 14, 01, 03, 15, 04 and testing.md. `git diff --numstat` shows equal added and deleted lines in every spec file of the task.

### Task 2: ADRs, glossary, validation map (commit 410b780)

- **ADR-213 "Nombres de código de la fase 5":** `AdaptiveRoot`/`PaneLayout`, `NavPane`, `ThumbSide` (and `opposite()`), `Screen.Day`/`ViewKey.OfDay`, `RecentFileRow`/`recentLabels`, `DatesCalendar`/`MonthCalendar.kt`, `FixEdits.fixAll`/`FixBatch`/`BatchAction`/`ActionKind.FIX_ALL`/`DiscardReason.CONTEXT_CHANGED`/`FixAllConfirm`, `Shell.showRail`. The glossary code-name cells of "Pantalla interior", "Riel de acciones", "Archivos recientes", "Modo zurdo" and "Formato incorrecto" carry the real names and cite ADR-213 (`UnfoldedLayout` and `fixMalformed()` are gone).
- **ADR-214 to ADR-218**, each citing its SUMMARY: 214 AdaptiveRoot aligns the panes in one box instead of reordering a row (05-06); 215 tapping the only included tag clears the whole filter, one remembered panel tag (05-05); 216 a tap on the panel with the screens menu open only closes the menu (05-17); 217 empty path segments are not folders in recent labels (05-13); 218 the frame measurement build (user decision A1) and its result, explicitly NOT a decision on the cost (05-09).
- **05-VALIDATION.md:** 20 rows with the real classes and Gradle commands, the change-request rows (C-01, C-02, C-04, EDIT-04 and SET-02 amendments), File Exists real, Status green for the passing rows; pending rows: SC-06 hinge, SC-07 thumb reach, LAY-04 frame budget (each with its reason); Wave 0 checked. Frontmatter `status`, `nyquist_compliant` untouched for validate-phase.
- Spec 04: only "Última actualización".

## Task Commits

1. **Task 1: criteria ticked in specs 14, 01, 03, 15 and testing.md** - `33e4d93` (docs)
2. **Task 2: code-name ADR, glossary, execution ADRs, spec 04 date and the validation map** - `410b780` (docs)

**Plan metadata:** the docs(05-10) commit that carries this SUMMARY, STATE.md, ROADMAP.md and REQUIREMENTS.md.

## Decisions Made

See key-decisions and ADR-213 to ADR-218. ADR-214 to ADR-217 are decisions taken by earlier executors without asking the user; they are recorded as such ("sin consulta al usuario") and listed below for the UAT review.

## Still open after this plan (what closes each)

**Criteria and requirements**

- `00-overview` §7 "Al abrir o cerrar el Z Fold se conservan la pantalla, el scroll y la selección": closed by HC-1 of 05-09 in the end-of-phase UAT (physical hinge). Requirement SC-06 stays Pending.
- `00-overview` §7 "Las acciones principales ... al alcance del pulgar (derecho o izquierdo)": HC-2 of 05-09 (thumb reach, both handednesses, outer and inner screens, the rail in the panel corner). Requirement SC-07 stays Pending.
- Frame budget (HC-3, assumption A5): 12 release runs gave p90 8.9 to 10.9 ms, above ADR-103's 8.8 ms in every run; the user decides at the UAT whether to accept, ask for a Perfetto pass, or change the glass or the list. Recorded as measured, not decided (ADR-218; validation row LAY-04 pending).
- Spec 01 §11 "Objetivos táctiles de al menos 48dp, salvo las celdas del calendario": left open (whole-app criterion; the calendar cells are the ADR-208 exception, ~31 dp portrait).
- Spec 15 §7 "Los cambios de notificaciones las reprograman": Phase 7. Spec 15 stays Aprobado.
- testing.md §4.6 remaining lines (home order, swipes and undo, widget, keyboard shortcuts and context menu): not Phase 5 items (home order and swipes are Phase 4 lines this plan did not touch; widget, notifications and DeX belong to Phases 6, 7 and the DeX phase). testing.md stays Aprobado.
- Spec 02 §10 R8 `packageScope` item: still open (the release APK with the repo's `packageScope` closes at launch; the measurement used a Gradle init script outside the repo).
- Spec 14 §8 gained one open question (not decided): after a discarded "Corregir todo" or heading fix the format list stays open and covers the banner with "Ver qué pasó" (from 05-16).
- Real look on the phone that no test can see (Robolectric glyphs ~1 px): "Ritual de migración" wrapping to two lines at 234 dp, recent labels and the middle ellipsis, calendar weekday row, glow and circle alphas (provisional, ADR-178), chip fill versus outline (05-04, 05-05, 05-07, 05-13, 05-15 human_judgment items).

**Pending user confirmations (not edited, marks kept)**

- ADR-207 (a) to (e): all still "Pendientes de confirmación del usuario".
- ADR-212: readings (a), (b), (c), (e), (f) are confirmed only as far as Q9, Q8, Q2 and Q3 cover them; pending: R1 to R8 (R1 rail only on screens that carry one and not in settings or the ritual, R2 list margin clears only "+", R3 filter sheet origin, R4 calendar month memory, R5 empty Fechas, R6 labels over listed recents, R7 all-or-nothing batch, R8 most recent month) and the part of (d), (e), (f) that Q1 to Q9 do not cover.
- ADR-215, ADR-216: executor decisions, for the UAT to confirm or amend.

## Deviations from Plan

### Auto-fixed Issues

None to code (documentation-only plan).

### Judgment calls (not auto-fixes)

**1. Spec 14 §8 line replaced (one in-place change beyond the plan's list)**
- The plan prohibits changing any spec line other than criteria, Estado, dates and glossary cells. The orchestrator asked for the discarded-"Corregir todo" banner coverage note to be recorded as an open question (CLAUDE.md rule 6). I replaced the single line "Ninguna por ahora." of spec 14 §8 with the question, which keeps the added and deleted counts equal (9 and 9 in spec 14). Spec 03 §8 would have needed an added line, so spec 14 was used and it cites 03 §3.9 and ADR-210.
- Commit: 33e4d93.

**2. `requirements-completed` lists five IDs, not the plan's seven**
- SC-06 and SC-07 are not proven (physical hinge, thumb reach), so they are left Pending in REQUIREMENTS.md and the traceability table, as the orchestrator instructed. LAY-04, LAY-05, LAY-06 are marked complete because the named tests prove what the requirement text states; if the user wants them kept open until the UAT, flip those three rows back.

**3. "(nombre propuesto)" kept in spec 01 §7**
- `DatesCalendar` and `FixAllConfirm` were implemented under the proposed names; 05-16 suggested dropping the mark. The plan forbids changing that line, so ADR-213 states it confirms them and the spec text is unchanged.

**4. Spec 14 §3.6 first bullet** ("... en ambas pantallas") was left as plan 05-12 left it; its sub-bullets, the §7 criterion and ADR-211 qualify it. Changing it is outside the plan's allowed lines.

**5. Test run reused Gradle's cache.** The final `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` reported every task up to date (no source changed since 05-17); the JUnit XML reports on disk count 1166 tests, 0 failures, 0 errors, 0 skipped.

---

**Total deviations:** 0 auto-fixed, 5 judgment calls documented above.
**Impact on plan:** none on the recorded proofs; the only spec text beyond the allowed lines is the one §8 question the orchestrator asked for.

## Issues Encountered

None.

## Known Stubs

None.

## Threat Flags

None. T-05-23 mitigated: every tick above names its passing test or device run, and the physical items are left open and listed. T-05-40 mitigated: no reading lost its "Pendientes de confirmación del usuario" mark (ADR-207 and ADR-212 untouched, `git diff --numstat` of decisions.md is 30 added, 0 deleted).

## Next Phase Readiness

- Ready for the end-of-phase UAT: HC-1 (fold and unfold), HC-2 (thumb reach), HC-3 (frame-budget decision) of 05-09, plus the real-look items above and the pending readings of ADR-207, ADR-212, ADR-215 and ADR-216.
- After the UAT: tick the two `00-overview` §7 lines, set SC-06 and SC-07 complete, then `/gsd-validate-phase 5` and `/gsd-verify-work 5`.

## Self-Check: PASSED

- Commits `33e4d93` and `410b780` are ancestors of HEAD; `git rev-list --count cc85d89..HEAD` was 2 before this SUMMARY.
- Task 1 verify: spec 14 8 ticked (>= 7), testing.md 52 (>= 51), spec 03 20 (>= 20), spec 15 4 (>= 4). Task 2 verify: ADR heading once, `UnfoldedLayout` 0, `fixMalformed()` 0, `ContinuityTest`, `FormatFixAllTest`, `RecentNamesTest` in the map, `W0 |` 0.
- `grep -c '^### ADR-' .spec/decisions.md` is 218; `git diff --numstat` of `.spec/decisions.md` is 30 added, 0 deleted.
- Full suite: 1166 tests, 0 failures, 0 skipped (JUnit XML of `:core:test` and `:app:testDebugUnitTest`); `:app:assembleDebug` up to date.

---
*Phase: 05-inner-screen*
*Completed: 2026-12-08*
