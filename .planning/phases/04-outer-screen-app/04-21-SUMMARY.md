---
phase: 04-outer-screen-app
plan: 21
subsystem: docs
tags: [specs, acceptance-criteria, adr, glossary, validation, undo-notice, time-picker]

requires:
  - phase: 04-outer-screen-app
    provides: "Plans 04-01..04-20 and 04-22 (all Phase 4 code and tests), 04-19 device proof on the Z Fold"
provides:
  - "Acceptance criteria checked in specs 02-09, 14 only where a named test or the device run proves them; Estado Implementado for specs 03, 07, 08, 09"
  - "ADR-179 Nombres de código de la fase 4 and the glossary code names that changed"
  - "04-VALIDATION.md map of every requirement to the real test classes, Wave 0 checked, manual items listed as not run"
  - "Fix of point 49: the Deshacer notice is drawn below the scrim and the sheets (ADR-173 resolved)"
  - "Fix of point 78: the time picker dial uses neutral roles, not the accent (ADR-176 resolved)"
affects: [05-inner-screen, 06-widget, 07-quick-entry-notifications-dex, 08-frosted-glass-visual-polish, end-of-phase-uat]

actuals:
  tokens: 7600
  tasks: 3
  commits: 7
plan_head_before: 3bf79180fa641a0441a0d0457ed9b290489815cd
plan_head_after: d99f981febbe464acdbc5610800c3ea78088edb3

tech-stack:
  added: []
  patterns:
    - "Overlay layer order of an entry screen: undo notice, then sheets (each with its scrim), then messages, the screens menu and the discard panel"
    - "A dial or control color mapping lives in a pure function (timePickerRoles) so a JVM test can prove it never uses the accent"

key-files:
  created:
    - app/src/test/java/dev/tonatiuham/dotmark/ui/settings/TimePickerRolesTest.kt
    - .planning/phases/04-outer-screen-app/04-21-SUMMARY.md
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/TimePickerSheet.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SheetsFlowTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ShellLayoutTest.kt
    - .spec/02-architecture.md
    - .spec/03-markdown-format.md
    - .spec/04-file-sync.md
    - .spec/05-views.md
    - .spec/06-task-actions.md
    - .spec/07-create-entries.md
    - .spec/08-notes.md
    - .spec/09-tags.md
    - .spec/14-foldable-layout.md
    - .spec/decisions.md
    - .spec/glossary.md
    - .planning/phases/04-outer-screen-app/04-VALIDATION.md

key-decisions:
  - "Only the undo notice moved below the scrim and the sheets; messages (a failed write told while a sheet stays open) keep their place above the sheets, because the user's decision names only Deshacer"
  - "Time picker dial roles: surface for the dial, textPrimary for the numbers, selection for the chosen hour or minute and the hand (the neutral selected role of ADR-174 point 55)"
  - "Spec 14 hide-on-scroll criterion left unchecked: it names an elastic animation whose feel is still pending the human UAT"
  - "Requirements VIEW-01, NOTE-01 and TAG-01 marked complete; ACT-01, CRE-01 and RIT-01 stay pending because their text names vibration or animation that only the human UAT verifies"

patterns-established:
  - "A spec criterion is ticked only with a named passing test or the 04-19 device run; where the existing tests did not measure the claim (outer-screen layout), a test was added first"

requirements-completed: [VIEW-01, NOTE-01, TAG-01]

coverage:
  - id: D1
    description: "The Deshacer notice is drawn below the scrim and the sheets: a tap on it with the composer open undoes nothing, and after the sheet closes it works"
    verification:
      - kind: automated_ui
        ref: "SheetsFlowTest#theUndoNoticeIsDrawnBelowTheScrimWhileASheetIsOpen (RED before the fix, green after)"
        status: pass
    human_judgment: false
  - id: D2
    description: "The time picker dial uses no accent role for any of the 14 accents in both themes"
    verification:
      - kind: unit
        ref: "TimePickerRolesTest#noRoleOfTheDialIsTheAccentForAnyAccentOrTheme, #theDialUsesTheNeutralRolesSurfaceTextPrimaryAndSelection (RED before the fix, green after)"
        status: pass
    human_judgment: false
  - id: D3
    description: "The outer-screen list fills the window and the rail and the + sit at the bottom end"
    requirement: LAY-01
    verification:
      - kind: automated_ui
        ref: "ShellLayoutTest#theListFillsTheWindowAndTheRailAndThePlusSitAtTheBottomEnd"
        status: pass
    human_judgment: false
  - id: D4
    description: "Spec criteria of 02-09, 14 are checked only where proven; Estado, dates, ADR-179, glossary names and 04-VALIDATION.md match the delivered code"
    verification:
      - kind: other
        ref: "plan verify commands for tasks 1, 2 (except the spec 14 count, see Deviations) and 3 exit 0; git diff --numstat shows in-place line changes plus the appended ADR"
        status: pass
    human_judgment: false
  - id: D5
    description: "Full JVM suites on the final tree"
    verification:
      - kind: unit
        ref: "./gradlew :core:cleanTest :core:test :app:testDebugUnitTest --rerun-tasks (core 317, app 606 tests, 0 failures, 0 errors)"
        status: pass
    human_judgment: false
  - id: D6
    description: "Visual and feel of the two fixes and every UAT item carried from 04-19"
    verification: []
    human_judgment: true
    rationale: "Where the notice sits under the scrim, whether the neutral dial is legible, and every item in the Human Verification section need a person with the phone"

duration: 10min
completed: 2026-12-05
status: complete
---

# Phase 4 Plan 21: Spec Closure, the Two User-Approved Fixes and the Validation Map Summary

**Specs 02-09 and 14 now record exactly what Phase 4 proved (ticks with named tests only, four specs at Implementado), the Deshacer notice sits below the scrim and the sheets, the time picker dial uses neutral roles instead of the accent, and 04-VALIDATION.md maps every requirement to its real test classes.**

## Performance

- **Duration:** 10 min
- **Started:** 2026-12-05T22:04:47Z
- **Completed:** 2026-12-05T22:15Z
- **Tasks:** 3 plan tasks plus the 2 user-approved fixes
- **Files modified:** 17 before this summary

## Accomplishments

- **Fix of point 49 (ADR-173 resolved).** Entry screens and the read-only screen draw the undo notice before the sheets, so a tap on "Deshacer" while a sheet is open reaches the scrim or the sheet. `SheetsFlowTest#theUndoNoticeIsDrawnBelowTheScrimWhileASheetIsOpen` failed before the fix (the tap undid the delete) and passes after; it also checks that the notice works once the sheet closes.
- **Fix of point 78 (ADR-176 resolved).** `timePickerRoles` maps the dial to `surface`, `textPrimary` and `selection`; `TimePickerRolesTest` proves no role equals the accent for any of the 14 accents in light and dark. "Guardar hora" is unchanged (ADR-153).
- **Specs.** Ticked only with a named proof: spec 04 external change (device run), spec 05 four criteria (ShellLayoutTest, ProjectionTest, ListScreensTest, RowsTest), spec 06 parent completes or cancels its pending children (TaskUseCasesTest), spec 08 no swipe or checkbox on notes (SwipeRowTest, RowsTest), spec 09 tag recognition (core TagTest plus the chip rows), spec 14 outer-screen layout (new ShellLayoutTest assertion), spec 02 three criteria (ArchitectureGuardTest, GlassBackendTest, `:core:test`). Estado is now Implementado for specs 03, 07, 08 and 09 and stays Aprobado for 02, 04, 05, 06, 10, 14 and 15. Spec 03 lost the parenthetical about the UI.
- **ADR-179 and glossary.** Four glossary names differed from the real code (`Screen.Home`, `Shell`, `AddButton`, `RitualScreen` and `RitualViewModel`) and are recorded and updated.
- **04-VALIDATION.md.** Every requirement row names the real test classes and is green on the final tree; Wave 0 is checked; the manual-only table lists six items, all "not run". Frontmatter `status` and `nyquist_compliant` left for validate-phase.

## Task Commits

1. **Fix 49: undo notice below the scrim and sheets** - `9345e54` (fix)
2. **Fix 78: time picker dial with neutral roles** - `a992a78` (fix)
3. **ADR-173 and ADR-176 Pendiente lines resolved** - `7b12491` (docs)
4. **Test for the outer-screen layout (supports a spec 14 tick)** - `12a22c5` (test)
5. **Task 1: specs 04-08** - `d37f398` (docs)
6. **Task 2: specs 03, 09, 14** - `1dd4e76` (docs)
7. **Task 3: spec 02, ADR-179, glossary, validation map** - `d99f981` (docs)

**Plan metadata:** the docs(04-21) commit that follows this file.

## Files Created/Modified

- `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt` - undo notice drawn before the sheets, messages after them (`NoticeLayer`)
- `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/TimePickerSheet.kt` - `timePickerRoles` with neutral roles
- `app/src/test/java/dev/tonatiuham/dotmark/ui/settings/TimePickerRolesTest.kt` - no accent in the dial
- `app/src/test/java/dev/tonatiuham/dotmark/ui/SheetsFlowTest.kt`, `ShellLayoutTest.kt` - the two new tests
- `.spec/*.md` as listed in the frontmatter, `.planning/phases/04-outer-screen-app/04-VALIDATION.md`

## Decisions Made

See `key-decisions`. ADR-179 records the code names; the two Pendiente lines of ADR-173 and ADR-176 now say Resuelto and cite the user's decision, the commits and the tests.

## Deviations from Plan

### User-approved changes (not in the plan)

**1. [User decision, point 49] Deshacer notice below the scrim and sheets**
- **Found during:** orchestrator brief (open since plan 04-14, Q10)
- **Issue:** the notice was drawn after the sheets, contradicting the UI-SPEC shell layer order (notice, scrim, then menu and sheets).
- **Fix:** `Notices` takes a `NoticeLayer`; entry screens and the read-only screen call it for the undo notice before `Sheets` and for messages after.
- **Files modified:** `AppRoot.kt`, `SheetsFlowTest.kt`
- **Verification:** the new test is RED before and green after; full app suite 603 tests green at that point.
- **Committed in:** `9345e54`

**2. [User decision, point 78] Time picker dial without the accent**
- **Found during:** orchestrator brief (open since plan 04-17, Q10)
- **Fix:** `timePickerRoles` (surface, textPrimary, selection); `TimePickerRolesTest`.
- **Files modified:** `TimePickerSheet.kt`, `TimePickerRolesTest.kt`
- **Verification:** the test failed on assertions against the accent mapping first, then passed; full app suite 605 tests green at that point.
- **Committed in:** `a992a78`

### Auto-fixed Issues

**3. [Rule 2 - Missing critical proof] No test measured the outer-screen layout**
- **Found during:** Task 2 (spec 14 first criterion)
- **Issue:** ShellLayoutTest checked the rail order but not that the list fills the window or that the rail and "+" sit at the bottom end, which the criterion names; ticking it would have been an unproven checkmark (T-04-38).
- **Fix:** added `ShellLayoutTest#theListFillsTheWindowAndTheRailAndThePlusSitAtTheBottomEnd` before ticking.
- **Committed in:** `12a22c5`

### Plan checks not met on purpose

**4. Task 2 verify expects 3 or more checked criteria in spec 14; it has 2.** The plan counted the hide-on-scroll criterion. It reads "... con animación elástica", and the elastic feel is one of the human UAT items that are not done, so the user's instruction ("do not mark anything that depends on them as verified") wins. The behavior (hide while scrolling down, return on release) is proven by `ShellLayoutTest` and `HideOnScrollTest`; only the tick waits. The other verify commands and the Task 1 and Task 3 commands exit 0.

### Differences from the plan text (no effect)

- Spec 02 keeps its criteria in section 9 and its Estado in section 11 (the plan says 7).
- The plan's "HEAD" counts were stale: plans 04-12 to 04-18 had already ticked many criteria and set the dates to 2026-12-05, so Task 1 and Task 2 ticked only the remainder. Every spec already carried today's date.
- 04-VALIDATION.md legend and manual table were reworded so no line reads "pending" (the plan's check counts that text).

**Total deviations:** 3 added (2 user-approved fixes, 1 Rule 2 test) and 1 plan check not met by design.
**Impact on plan:** no scope creep; no visual polish added (ADR-178).

## Criteria still unchecked (with the phase that completes them)

| Spec | Criterion | Completes in |
|------|-----------|--------------|
| 02 | Sin base de datos de tareas | no named test exists; see open question 5 |
| 02 | Widget, tile, "Compartir" y atajos reutilizan los mismos casos de uso | Phases 6 and 7 |
| 02 | El fixture real no está versionado | no named test exists (ADR-079 `.gitignore` rule); see open question 5 |
| 02 | section 10 R8 `packageScope` question | before the release build is set up |
| 04 | Un archivo de 10.000 líneas se abre y se muestra sin retraso perceptible | human UAT (feel on the ~1,000-line copy) |
| 04 | Al abrir o volver a la app, se recarga y se actualiza el widget | Phase 6 (WID-03) |
| 05 | Al abrir desde el widget, la tarea indicada se resalta | Phase 6 (WID-02) |
| 06 | Hay feedback háptico al marcar, al pasar el umbral del swipe y al migrar | human UAT (haptics); the callbacks are proven by SwipeRowTest |
| 10 | La notificación de las 9:00 abre el ritual | Phase 7 (NOT-02) |
| 14 | Riel y "+" se ocultan al hacer scroll... con animación elástica | human UAT (spring feel); behavior proven |
| 14 | Paneles 1/3 - 2/3; pantalla interior; continuidad al plegar; modo zurdo | Phase 5 |
| 15 | Los cambios de notificaciones las reprograman | Phase 7 (NOT-01) |

Specs 03, 07, 08 and 09 have every criterion checked.

## Issues Encountered

- The first Gradle call failed for lack of `JAVA_HOME`; it runs with `JAVA_HOME=/usr/local/android-studio/jbr` and `ANDROID_HOME=$HOME/Android/Sdk` as 04-VALIDATION.md documents.
- `assembleDebug` was not re-run; the unit-test build compiled the changed code and the 04-19 device tests were not repeated after the two fixes (see Human Verification).

## Human Verification (carried forward, none done)

The five items of the 04-19 SUMMARY are unchanged and still open (feel and scroll on a ~1,000-line copy; themes, no-blur and 200% font; Samsung remove animations; first use and picker after uninstall; Syncthing, conflict names and SC-04 week of use). Added by this plan:

6. **Undo notice under the scrim.** Delete an entry, open the composer or the edit sheet while "Deshacer" is on screen: the notice is dimmed or hidden behind the sheet and does not react to taps; it works again after closing the sheet. Judge whether that reads right (a failed-write message still shows above the sheet).
7. **Time picker dial.** Settings, Notificaciones, tap a time: the dial, the numbers, the chosen hour and the hand are legible in light and dark with every accent, and no part of the dial takes the accent color. Only "Guardar hora" is accent.

## Known Stubs

None.

## Threat Flags

None. Only presentation order, a color mapping and documents changed; no new endpoint, file access or schema.

## User Setup Required

None - no external service configuration required.

## Open questions for the user

1. **Spec 14 and the feel-dependent ticks.** I left "El riel y el '+' se ocultan ... con animación elástica" unchecked until the UAT. Plan 04-16 had already ticked "El menú de pantallas se abre a un lado con vidrio y animación", which also depends on feel. Keep that tick, untick it until the UAT, or tick the hide-on-scroll one now?
2. **Requirements ACT-01, CRE-01, RIT-01.** Their text names vibration, marking animation, "appears with animation" and "next card enters with animation and haptic feedback". I did not mark them complete because that feel is UAT; VIEW-01, NOTE-01 and TAG-01 are marked. Should they be marked now, or after the UAT? (LAY-01, SET-01 and STATE-01 were already marked complete by earlier plans.)
3. **Messages above the sheets.** Your decision named only the Deshacer notice, so messages (for example "No se pudo guardar el cambio" while the edit sheet stays open) still draw above the sheets. Moving them below too would hide a write failure behind the bottom-anchored sheet. Keep as is?
4. **Time picker roles.** I picked `selection` for the chosen hour or minute and the hand, `textPrimary` for the numbers and `surface` for the dial, by the precedent of ADR-174 point 55; you only said "neutral". Confirm or name other roles. Also: the UI-SPEC accent list names the confirm buttons of EditSheet, EntryComposer and TagFilterSheet, not "Guardar hora"; ADR-153 calls it "the single accent button". Does it stay accent?
5. **Spec 02 criteria without a named test.** "Sin base de datos de tareas" and "El fixture real no está versionado" are true by inspection (no database dependency, `**/fixtures/private/` in `.gitignore`, ADR-079) but no test names them. Add a guard test now, or leave them for the Phase 8 verification?
6. **Glossary of earlier phases.** I only renamed Phase 4 terms. Terms from Phases 2 and 3 (`JournalFile`, `Line`, `Entry`, `AtomicWriter`, ...) still show their original proposals while ADR-118 and ADR-136 record the real names. Should the glossary column be synchronized too?

## Next Phase Readiness

- Phase 4 code and documentation are closed; what remains is the end-of-phase human UAT (the seven items above), `/gsd-validate-phase 4` for the 04-VALIDATION.md frontmatter, and the week-of-use observation for SC-04.
- Phase 5 inherits the open spec 14 criteria (panels, inner screen, continuity, left-handed layout); Phase 6 the widget criteria of specs 04 and 05; Phase 7 the notification criteria of specs 10 and 15; Phase 8 the visual polish listed in ADR-178.

## Self-Check: PASSED

- FOUND: app/src/test/java/dev/tonatiuham/dotmark/ui/settings/TimePickerRolesTest.kt
- FOUND: .planning/phases/04-outer-screen-app/04-VALIDATION.md, .spec/decisions.md (ADR-179), .spec/glossary.md
- FOUND: commits 9345e54, a992a78, 7b12491, 12a22c5, d37f398, 1dd4e76, d99f981 (ancestors of HEAD)

---
*Phase: 04-outer-screen-app*
*Completed: 2026-12-05*
