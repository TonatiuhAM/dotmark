---
phase: 04-outer-screen-app
plan: 16
subsystem: ui
tags: [compose, ritual, migration-card, screens-menu, viewmodel, adr-149, adr-150, adr-152, adr-159]

requires:
  - phase: 04-outer-screen-app
    provides: "ritualQueue and RitualCard (04-08), setLastRitualDate and AppSettings.lastRitualDate (04-07), SwipeRow, StateIndicator, TagChipRow (04-10), ScreensMenu and the shell (04-11), notices, banners and the result mapping (04-13), AppViewModel.views (04-15)"
provides:
  - "RitualViewModel: queue, phase (Inactive, Empty, Active, Completed), busy, start, exit, decide, results, events, factory; Decision and RitualEvent"
  - "MigrationCard: glass sheet card with the circle (Hecha), text, tag chips, date and the direct children read-only in their own state style, wrapped in a SwipeRow (right Migrar, left Cancelar)"
  - "RitualScreen: full-screen ritual with no rail and no +, Salir at the top, Migrar, Cancelar and Hecha at the bottom end, spring.smooth card change, empty state with its own Salir"
  - "Screen.Ritual, AppViewModel.previousScreen, openRitual, handle (public), showMessage (public), ritualDoneToday, ritualViewModelFactory"
  - "ScreensMenu sixth entry Ritual de migracion with the hecho hoy mark; AppRoot RitualHost"
  - "StateMark: read-only state glyph"
affects: [04-17 settings, 04-19 device run, 04-21 quick entry, 06 notifications (NOT-01 opens this screen)]

actuals:
  tokens: 16600
  tasks: 3
  commits: 5

tech-stack:
  added: []
  patterns:
    - "The ritual queue is never stored: RitualViewModel maps repository.state to ritualQueue(model, today) on Dispatchers.Default, so decisions, undo and external changes all arrive as a new queue"
    - "The ritual lives exactly as long as RitualHost is composed (DisposableEffect: start on enter, exit on dispose), so Salir, back and completion all leave the same way and write nothing"
    - "One merged collector of results and events keeps the result of the last decision before the completion event; the ViewModel also waits for busy to clear before it ends the ritual"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/MigrationCard.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualScreen.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/RitualViewModelTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/RitualScreenTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/StateIndicators.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ShellLayoutTest.kt
    - .spec/10-migration-ritual.md
    - .spec/14-foldable-layout.md

key-decisions:
  - "The ritual date is stored (preferences only) when the ritual ends empty or completed and by nothing else; exit, back and a configuration change store nothing and write nothing"
  - "Completed is decided by the ViewModel only after the decision in flight finished (busy false), so the result of the last decision always reaches the notice mapping before the closing message"
  - "After completion the message Ritual completado replaces the undo notice of the last decision (open question 1)"
  - "Back from the ritual returns to the screen it was opened from; Salir returns to Pendientes (UI-SPEC Back behavior, plan Task 3)"

patterns-established:
  - "A read-only entry (the children of the card) uses StateMark, not StateIndicator, so it has no action, no haptic and no semantics"
  - "Notices render through one Notices composable that takes its position, so the list screens and the ritual share it"

requirements-completed: [RIT-02]

coverage:
  - id: D1
    description: "The screens menu lists Ritual de migracion as its sixth entry and shows the hecho hoy mark only when the stored ritual date is today"
    requirement: "LAY-02"
    verification:
      - kind: unit
        ref: "RitualScreenTest#theMenuEndsWithTheRitualEntryAndMarksItDoneOnlyWhenTheStoredDateIsToday, ShellLayoutTest (six entries, 48 dp each)"
        status: pass
    human_judgment: false
  - id: D2
    description: "The ritual is full screen with Migrar, Cancelar, Hecha and Salir, with no Agregar, Pantallas, Filtrar or Configuracion and no skip control"
    requirement: "RIT-01"
    verification:
      - kind: unit
        ref: "RitualScreenTest#theRitualIsFullScreenWithTheDecisionsAndNoRailPlusOrSkipControl"
        status: pass
    human_judgment: false
  - id: D3
    description: "Migrar, Cancelar and Hecha (button, swipe right, swipe left, circle tap) each write only their lines at once and the next card enters; the queue is newest first and ends before today"
    requirement: "RIT-01"
    verification:
      - kind: unit
        ref: "RitualViewModelTest (queue order, MIGRATE then DONE, CANCEL), RitualScreenTest#migrarThenHechaWriteBothDecisions..., #circleTapMarksTheTaskDone, #swipingTheCardRightPastTheThresholdMigratesIt, #swipingTheCardLeftPastTheThresholdCancelsIt"
        status: pass
    human_judgment: false
  - id: D4
    description: "Salir and back leave at any time with what was decided still written, the file bytes of an untouched ritual unchanged and no ritual date stored; the next entry rebuilds the queue"
    requirement: "RIT-02"
    verification:
      - kind: unit
        ref: "RitualViewModelTest#exitingBeforeAnyDecision..., #exitingAfterADecision..., RitualScreenTest#salirReturnsToPendientes..., #salirAfterADecision..., #backFromTheRitualReturnsToTheScreenItWasOpenedFrom"
        status: pass
    human_judgment: false
  - id: D5
    description: "When the queue runs out the date is stored in the preferences only, the app returns to Pendientes with Ritual completado and the menu shows hecho hoy; an empty ritual shows No hay pendientes anteriores, stores today and writes nothing"
    requirement: "RIT-02"
    verification:
      - kind: unit
        ref: "RitualViewModelTest#migratingThenFinishingTheQueue..., #startingWithNoEarlierPendingTask..., RitualScreenTest#migrarThenHecha..., #withNoEarlierPendingTaskTheRitualShowsTheEmptyState..."
        status: pass
    human_judgment: false
  - id: D6
    description: "Undo notices appear in the ritual (ADR-149); Deshacer restores the bytes and the cancelled task is the first card again because the queue is re-projected from the file"
    requirement: "RIT-01"
    verification:
      - kind: unit
        ref: "RitualScreenTest#cancelarOffersUndoAndUndoRestoresTheBytesAndBringsTheCardBack"
        status: pass
    human_judgment: false
  - id: D7
    description: "An external change re-projects the queue (resolved tasks leave); a decision on a line that changed is discarded and reported, the task shows again with its current state, and the discard banner draws over the ritual"
    requirement: "RIT-02"
    verification:
      - kind: unit
        ref: "RitualViewModelTest#anExternalChangeThatResolves..., #aDecisionOnALineThatChangedOutside..., #theQueueRunningOutBecauseOfAnExternalChange..., RitualScreenTest#aDiscardedDecisionShowsTheBannerOverTheRitual"
        status: pass
    human_judgment: false
  - id: D8
    description: "The card shows the direct children only, each read-only in its own state style (ADR-150, ADR-159); a second decision while a write runs is ignored"
    requirement: "RIT-01"
    verification:
      - kind: unit
        ref: "RitualScreenTest#theCardShowsTheDirectChildrenReadOnlyAndNotTheGrandchildren, RitualViewModelTest#aSecondDecisionWhileTheFirstWriteRunsIsIgnored"
        status: pass
    human_judgment: false
  - id: D9
    description: "The card, the thumb-zone buttons, the card change with spring.smooth and haptic.ritualDecision look and feel right on the cover screen, in light, dark and the no-blur fallback"
    verification: []
    human_judgment: true
    rationale: "Robolectric has no real blur, no spring feel, no haptic motor and no thumb reach; this is the device run (04-19)"

duration: 12min
completed: 2026-12-05
status: complete
plan_head_before: 1cf4e12ba2dd7ce593ce949b57fecc3300be0711
plan_head_after: 0c65fa83a82dd3a65df88181200b078fa4088979
---

# Phase 4 Plan 16: Migration Ritual Summary

**A full-screen migration ritual over the file-derived queue: MigrationCard with button, swipe and circle decisions written at once, "Salir" at any time, empty and completed endings that store the date in the preferences, undo notices (ADR-149), and the sixth screens-menu entry with "✓ hecho hoy".**

## Performance

- **Duration:** 12 min
- **Started:** 2026-12-05T21:03:00Z
- **Completed:** 2026-12-05T21:15:00Z
- **Tasks:** 3
- **Files modified:** 13 (5 created, 8 modified)

## Accomplishments

- `RitualViewModel` holds no queue of its own. `queue` is `ritualQueue(model, today)` over each loaded model, so every decision, every undo and every external change shows up as a new queue; `phase` is Active with the first card, Empty, Completed or Inactive. Decisions go through the same anchored `TaskUseCases` as the lists behind a busy guard, and every result goes to `results`.
- The ritual date is written only through `PreferencesStore.setLastRitualDate`, only when the ritual ends empty or completed. The ViewModel waits for the decision in flight before it ends, so the result (and its undo notice) always precedes the `Completed` event.
- `MigrationCard` (glass sheet, `radius.sheet`) shows the circle, text, tag chips, the date label and the direct children read-only, each with its own state mark. A `SwipeRow` makes right = Migrar and left = Cancelar; the circle is Hecha. `RitualScreen` has no rail and no "+", a "Salir" at the top and Hecha, Cancelar and Migrar at the bottom end, with a `spring.smooth` slide and fade (fade only under reduce motion) and `haptic.ritualDecision` before each decision.
- `AppRoot` shows `RitualHost` for `Screen.Ritual`: it enters on composition and exits on dispose, maps the results through `AppViewModel.handle` (undo notice, discard banner, rollback message) and, on completion, returns to Pendientes with the message "Ritual completado". The notice and the discard banner draw above the ritual, the notice lifted above the decision buttons.
- 561 tests pass (`:core:test :app:testDebugUnitTest`); this plan added 11 (RitualViewModelTest) and 13 (RitualScreenTest) and changed 3 assertions of ShellLayoutTest from five to six menu entries.

## Task Commits

1. **Task 1 RED: ritual ViewModel tests with an API skeleton** - `5c4b421` (test)
2. **Task 1 GREEN: RitualViewModel** - `3c865cb` (feat)
3. **Task 2: MigrationCard and RitualScreen** - `73708bf` (feat)
4. **Task 3: navigation, sixth menu entry, completion message and screen tests** - `fe43ad5` (feat)
5. **Spec acceptance ticks (10 and 14)** - `0c65fa8` (docs)

**Plan metadata:** added by the docs commit that carries this summary.

_Note: Task 1 followed RED and GREEN as separate commits (all 11 tests failed against the skeleton: the fixture could not reach an Active phase). Task 3 is tests over code written in the same task, so its tests were written after the implementation (no RED commit); they drive the real file, so they are not vacuous, but no mutation run was made._

## Files Created/Modified

See `key-files` above. Outside the plan's `files_modified`: `ui/components/StateIndicators.kt` (the `StateMark` composable), `ui/ShellLayoutTest.kt` (five entries became six) and the two spec files (acceptance ticks).

## Decisions Made

- No ADR is written: every behavior the specs do not settle is an open question below (CLAUDE.md rules 3, 4 and 6), implemented in its most conservative form.
- Spec 10 stays Aprobado, not Implementado: its criterion "La notificación de las 9:00 abre el ritual" belongs to NOT-01 (a later phase). The seven other criteria are ticked, and one in spec 14 ("El menú ... incluye las 5 pantallas y el ritual").
- `RitualViewModel.start()` does nothing when already entered and `exit()` clears the ritual; the ViewModel is activity-scoped, so the same instance serves every entry and a configuration change re-enters idempotently (an empty ritual stores today again, which is harmless).
- RIT-02 is marked complete in REQUIREMENTS.md through `requirements.ready-ids` (its plans 04-07 and 04-16 both have a SUMMARY). RIT-01 (04-21 pending), LAY-02 (04-19, the device run, pending) stay as they are even though the tool's ready-ids lists LAY-02: the device run still declares it. ARCH-02 was already Complete.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] RitualViewModel is built from the AppViewModel's container, not from the application context**
- **Found during:** Task 3
- **Issue:** the plan builds the factory from `(applicationContext as DotmarkApp).container`. Under test the application would give a different (real DataStore, real file) container than the one the test built, so the screen tests could not see their own file.
- **Fix:** `AppViewModel.ritualViewModelFactory()` returns `RitualViewModel.factory(container)` with the container the AppViewModel already holds; `RitualHost` uses it. Production behavior is the same (`MainActivity` builds the AppViewModel from the same `DotmarkApp` container), and there is a single wiring path (ARCH-02).
- **Files modified:** `AppViewModel.kt`, `AppRoot.kt`
- **Commit:** `fe43ad5`

**2. [Rule 3 - Blocking] StateMark added to StateIndicators.kt**
- **Found during:** Task 2
- **Issue:** the children of the card must show their own state style read-only (ADR-150), but `StateGlyph` is private and `StateIndicator` is a button.
- **Fix:** a public `StateMark(kind)` next to the glyph (no tap, no haptic, no semantics).
- **Files modified:** `StateIndicators.kt`
- **Commit:** `73708bf`

**3. [Rule 1 - Bug] ShellLayoutTest counted five menu entries**
- **Found during:** Task 3
- **Issue:** the menu now has six entries (the point of the plan), so four assertions of ShellLayoutTest were wrong.
- **Fix:** counts changed to six; the test name says "and the ritual".
- **Files modified:** `ShellLayoutTest.kt`
- **Commit:** `fe43ad5`

**Total deviations:** 3 auto-fixed (two Rule 3, one Rule 1).

## Issues Encountered

None.

## Open questions for the user

None of these is decided by the specs, the ADRs or the plan text. Each has the conservative behavior noted, which is what is implemented.

1. **Does the undo notice of the last decision still show after the ritual closes and returns to Pendientes?** (Flagged by 04-02's SUMMARY.) Implemented: no. The message "Ritual completado" replaces the notice, so the last decision of a completed ritual cannot be undone from the UI afterwards (its entry stays on the undo stack but nothing offers it). The undo notices of all earlier decisions show during the ritual as ADR-149 says. If the closing message and "Deshacer" should coexist, or the undo should be offered on Pendientes, say so.
2. **A notice still showing when the user leaves with "Salir" or back.** Implemented: nothing is done; it stays on Pendientes until its normal timeout, since the notice belongs to the AppViewModel.
3. **Order of the three buttons.** Implemented, left to right: Hecha, Cancelar, Migrar (Migrar and Cancelar adjacent at the bottom end, Hecha beside them). The UI-SPEC says only "Hecha beside them" and "left in Phase 5" for left-handed mode.
4. **Haptics on swipe and circle.** Implemented: the circle plays only `haptic.ritualDecision` (the check haptic is silenced on the card), the buttons play it, and a swipe plays the swipe haptics of the row (threshold, and `haptic.migrate` for Migrar) in addition to it. The specs say the decision fires `haptic.ritualDecision`, not what happens to the swipe haptics.
5. **What the children show.** Implemented: the state mark and the text only, struck through and dimmed for done and cancelled, and no tag chips or dates (a child's effective tags equal its parent's and would repeat). Notes and malformed children show as plain text.
6. **The swipe background behind the card.** It is the row's (`radius.row`) background, drawn behind a `radius.sheet` card, so the corners may not match. Visual, for the device run.
7. **Where the discard banner and the notice sit over the ritual.** Implemented: the banner under "Salir" at the top, the notice at the bottom start above the buttons. What dismisses the banner is still the open question of 04-13.
8. **While the file is loading.** The ritual shows only "Salir" (no card) until the queue arrives; no loading indicator is specified for it.
9. **The ritual date and midnight.** `ritualDoneToday` is re-evaluated each time the menu opens or the stored date changes, so a day change with the app open shows the right mark on the next opening. No spec says whether the mark should also flip while the menu stays open.
10. **Results are delivered through a buffered shared flow without replay.** A decision result emitted at the very instant the ritual is not composed (a configuration change in the middle of a write) is not shown as a notice or banner; the write itself and the queue are unaffected.

## Self-Check: PASSED

- Created files exist: RitualViewModel.kt, MigrationCard.kt, RitualScreen.kt, RitualViewModelTest.kt, RitualScreenTest.kt.
- Commits exist on the branch: 5c4b421, 3c865cb, 73708bf, fe43ad5, 0c65fa8.
