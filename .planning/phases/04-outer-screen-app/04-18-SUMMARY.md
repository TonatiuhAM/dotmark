---
phase: 04-outer-screen-app
plan: 18
subsystem: ui
tags: [compose, states, first-use, permissions, read-only, adr-148, adr-156, adr-157]

requires:
  - phase: 04-outer-screen-app
    provides: "RepositoryState and FileRepository.refresh/recentFiles (data layer), Banner (04-12), notices and GlassNotice (04-13), GlassSurface and GlassScreen (04-03), Shell and AddButton (04-11), applyPickedFile and rememberMarkdownPicker and SystemSettings intents (04-17), RepositoryLifecycleEffect (04-22), EntryUseCases.switchFile (04-09)"
provides:
  - "ui/states/StateCard: StateCard, StateAction, NoPermissionCard, NotFoundCard, ReadFailedCard, ReadOnlyBanner with the approved copy"
  - "ui/states/FirstUseScreen: FirstUseScreen (step 1 above step 2) and rememberGrantAccess"
  - "AddButton(enabled) and Shell(writesEnabled)"
  - "AppViewModel: storageGranted, refreshPermission, retry, onPicked, onRecent, recentFiles"
  - "AppRoot: every RepositoryState has its screen; the read-only file shows the shell with the permanent banner, no rows and the plus disabled"
  - "Test support: FaultyFileOps.failRead/reads/writes and the NoAllFilesAccessEnvironment Robolectric shadow"
affects: [04-19 device run (real grant flow, picker, blur), 04-21, 05 layout, 08 verification of spec 01 section 11]

actuals:
  tokens: 9500
  tasks: 3
  commits: 4

tech-stack:
  added: []
  patterns:
    - "A state card is one GlassScreen with a centered GlassSurface and an overlays slot, so the notices of the root draw over it like over every other screen"
    - "The access is read in two places by design: the repository on every start/refresh (decides the state) and AppViewModel.refreshPermission on every ON_RESUME (feeds the first-use step 2)"
    - "applyPickedFile is the single gate of the picker for the settings and the state screens; a refused pick is told through the root notice"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/states/StateCard.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/states/FirstUseScreen.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/StatesTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/NoAllFilesAccessEnvironment.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AddButton.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/FaultyFileOps.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/MainActivitySmokeTest.kt
    - .spec/04-file-sync.md

key-decisions:
  - "No ADR is written: every behavior the specs, ADRs and plan text do not settle is an open question below (CLAUDE.md rules 3, 4 and 6), implemented in its most conservative form"
  - "ADR-148 (question d, option A) is implemented as decided: permanent banner, empty list, every write control disabled, core untouched"
  - "The state-card buttons are neutral, not accent: the approved UI-SPEC accent list is closed and does not name them (open question 1)"

patterns-established:
  - "Write controls take an enabled flag at the shared component (AddButton) and a single writesEnabled at the shell, so a read-only screen disables them in one place"

requirements-completed: []

coverage:
  - id: D1
    description: "With no active file the first-use screen shows Antes de empezar and the body about the atomic rename, step 1 Conceder acceso above step 2 Elegir archivo .md, step 2 disabled until access is granted, no rail and no plus; coming back from the system screen with access granted enables step 2 and a valid pick loads the file and shows Pendientes; a refused pick is told over the screen"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "StatesTest#firstUseShowsStepOneAboveStepTwoDisabledAndNoAddButton, #grantingAccessAndComingBackEnablesStepTwoAndAValidPickLoadsTheFile, #aRefusedPickIsToldOverTheFirstUseScreenAndTheStateStays; MainActivitySmokeTest#launchShowsNoFileAndRecreationKeepsTheContainer"
        status: pass
    human_judgment: false
  - id: D2
    description: "Revoking access while the app is away shows Falta el acceso a los archivos with Conceder acceso on return; granting it again and returning shows the list, with no restart"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "StatesTest#revokedAccessShowsTheNoPermissionCardAndGrantingItAgainShowsTheListWithoutARestart"
        status: pass
    human_judgment: false
  - id: D3
    description: "A deleted active file shows No se encontró el archivo with Elegir otro and the available recents only; tapping a recent loads it"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "StatesTest#aDeletedFileShowsNotFoundWithTheAvailableRecentsAndTappingOneLoadsIt"
        status: pass
    human_judgment: false
  - id: D4
    description: "An unreadable file shows the read/write error with Reintentar, which only re-reads (three taps, three reads, zero writes, bytes unchanged) and shows the list once when the fault is gone"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "StatesTest#anUnreadableFileShowsReintentarWhichOnlyRereadsAndRecoversOnceTheFaultIsGone"
        status: pass
    human_judgment: false
  - id: D5
    description: "A non-UTF-8 file shows the permanent read-only banner, no entry rows (nothing garbled), a disabled plus, and tapping it writes nothing (bytes and folder listing unchanged)"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "StatesTest#aFileThatIsNotUtf8ShowsTheBannerNoRowsAndADisabledPlusThatWritesNothing"
        status: pass
    human_judgment: false
  - id: D6
    description: "The cards look right on the cover screen (glass blur, centering, 48 dp buttons, light and dark) and the real system all-files screen and document picker complete the grant and pick flow"
    verification: []
    human_judgment: true
    rationale: "Robolectric has no real blur, window size or system settings screen; the real grant flow and picker are exercised in the device run (04-19)"

duration: 20min
completed: 2026-12-05
status: complete
plan_head_before: f7e171d0692addebdc4b94b2450e2e3bbdb69f28
plan_head_after: 3d4ec9c493f0cfd00b71d4a151034cf52e6b16c5
---

# Phase 4 Plan 18: First-use and State Screens Summary

**Every remaining state of spec 01 section 9 now has its screen: the two-step first-use grant and pick, the no-permission, not-found and read/write-error glass cards, and the non-UTF-8 file shown as the shell with a permanent warning banner, no rows and a disabled "+" (ADR-148), all routed by one exhaustive `when` over `RepositoryState`.**

## Performance

- **Duration:** about 20 min
- **Completed:** 2026-12-05
- **Tasks:** 3
- **Files:** 11 (4 created, 7 modified)

## Accomplishments

- `StateCard` is one `GlassScreen` with a centered `GlassSurface` (`glass.blur.sheet`, `radius.sheet`), no rail and no "+": optional heading in `titleLarge` (the `type.screenTitle` size), body in `bodyLarge` (`type.entry`), an `extra` slot, a primary and an optional secondary 48 dp button, and an `overlays` slot for the root's notices. `NoPermissionCard`, `NotFoundCard` (available recents as 48 dp rows, middle-ellipsized path), `ReadFailedCard` (no heading) and `ReadOnlyBanner` carry the approved copy verbatim.
- `FirstUseScreen` shows "Antes de empezar", the approved body, then step 1 "Conceder acceso" above step 2 "Elegir archivo .md"; step 1 is enabled only while access is not granted and step 2 only once it is. `rememberGrantAccess` opens `allFilesAccessIntent(packageName)` (this package's URI only, T-04-34).
- `AppViewModel` gains `storageGranted` / `refreshPermission`, `retry` (a plain `repository.refresh()`), `onPicked` (through the shared `applyPickedFile`, a refusal goes to the notice) and `onRecent` (`switchFile`). `AppRoot` reads the access on every `ON_RESUME` and routes `NoFile`, `NoPermission`, `NotFound` and `ReadFailed` to their cards and `ReadOnly` to the shell (`writesEnabled = false`, `ReadOnlyBanner` in the banner slot, the title of the screen being shown, no rows). The `when` is still exhaustive with no `else`.
- `AddButton(enabled)` draws a disabled "+" with a `textDim` icon, no click and no press feedback; `Shell(writesEnabled)` passes it down. The "+" tap on a read-only file does nothing, and the repository would refuse the write anyway (`NotWritable READ_ONLY`).
- `StatesTest` (7 tests) drives the real `AppRoot` over a switchable access, a `FaultyFileOps` with an injectable read failure and read/write counters, and real temp files; the lifecycle moves (CREATED then RESUMED) are the ones the system makes when the user returns from its screen. Full `:core:test :app:testDebugUnitTest` passes.

## Task Commits

1. **Task 1: StateCard family and FirstUseScreen** - `a0c4655` (feat)
2. **Task 2: Route every RepositoryState to its screen; read-only disables writes** - `1090036` (feat)
3. **Task 3: State screens test** - `986c3bd` (test)
4. **Spec 04 acceptance tick** - `3d4ec9c` (docs)

**Plan metadata:** added by the docs commit that carries this summary.

_Note: Task 3 is marked `tdd="true"` but the code under test was written in Tasks 1 and 2 (the plan orders it last), so the tests were written after the implementation and were not first seen red. They drive the real composition and files. No mutation run was made._

## Files Created/Modified

See `key-files` above. Outside the plan's `files_modified`: `FaultyFileOps.kt` (the read-failure injection and counters the plan's test names), `MainActivitySmokeTest.kt` and `NoAllFilesAccessEnvironment.kt` (see deviation 1), and `.spec/04-file-sync.md` (acceptance tick).

## Decisions Made

- No ADR is written (see key-decisions); every undecided point is an open question.
- Spec 04 stays Aprobado, not Implementado; its first acceptance criterion ("La app pide acceso total al almacenamiento y explica por qué") is ticked. Spec 01 section 11 "Existen todos los estados de §9" is left unticked: the states exist and are proven under Robolectric, but the roadmap has Phase 8 verify section 11 on the device (open question 12).
- Requirements: this plan declares STATE-01, SET-02 and VIEW-01, but `requirements.ready-ids` blocks all three (04-19 and 04-21 also declare them and have no SUMMARY yet). STATE-01 already reads Complete in REQUIREMENTS.md; SET-02 and VIEW-01 stay Pending. Nothing was marked.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] The real access check crashes the Robolectric smoke test**
- **Found during:** Task 2 (verify run)
- **Issue:** `AppViewModel` now reads the access when it is built (like `SettingsViewModel` does). `MainActivitySmokeTest` launches the real activity with the real `AndroidPermissionChecker`, and `Environment.isExternalStorageManager()` throws `ArrayIndexOutOfBoundsException` in the Robolectric sandbox (Robolectric 4.18.1 has no model of it).
- **Fix:** a test-only shadow `NoAllFilesAccessEnvironment` (extends the stock `ShadowEnvironment`, answers `false`, as on a clean install) registered in that test's `@Config`. Production code is unchanged.
- **Files modified:** `MainActivitySmokeTest.kt`, new `NoAllFilesAccessEnvironment.kt`
- **Commit:** `1090036`

**2. [Rule 3 - Blocking] `FaultyFileOps` had no read failure and no counters**
- **Found during:** Task 3
- **Issue:** the plan's test says "FaultyFileOps read failure" and "count reads through the FaultyFileOps counters", neither of which existed.
- **Fix:** additive `failRead`, `reads` and `writes`; existing tests are unaffected (default no failure).
- **Files modified:** `FaultyFileOps.kt`
- **Commit:** `986c3bd`

**3. [Rule 3 - Blocking] `StateAction` instead of a `Pair`; grant and pick are wired in the root**
- **Found during:** Task 1
- **Issue:** the plan types the buttons as "Pair of label and action", but the first-use steps need an `enabled` flag; and it lists `onGrant`/`onPick` as parameters of `FirstUseScreen` while also saying the screen launches the intent and the picker.
- **Fix:** a small `StateAction(label, onClick, enabled)` class; `FirstUseScreen(granted, onGrant, onPick)` stays stateless and `rememberGrantAccess()` (in `FirstUseScreen.kt`, where the plan's key link puts `allFilesAccessIntent`) is wired with `rememberMarkdownPicker` in `AppRoot`. No behavior differs from the plan.
- **Files modified:** `StateCard.kt`, `FirstUseScreen.kt`, `AppRoot.kt`
- **Commit:** `a0c4655`, `1090036`

**4. [Rule 2 - Missing critical] The read-only "+" is wired to a no-op, not to the composer**
- **Found during:** Task 2
- **Issue:** the disabled button already blocks the tap; a stray click path to `openComposer` on a file that cannot be written would still be wrong (T-04-33).
- **Fix:** `onAdd = {}` on the read-only shell, so the protection does not rest on the disabled flag alone.
- **Files modified:** `AppRoot.kt`
- **Commit:** `1090036`

**Total deviations:** 4 (three Rule 3, one Rule 2).
**Impact:** none on behavior beyond the stated safeguards; no production dependency or architecture change.

## Issues Encountered

None beyond deviation 1. The plan commit ledger worked this time (`plan_head_before` is read from it, `commits: 4` is measured).

## Threat Flags

None. T-04-33 (tampering, read-only): no model reaches the UI, the "+" is disabled and wired to a no-op, the repository refuses writes, and `StatesTest` checks bytes, folder listing and write counter are unchanged. T-04-34 (spoofing, grant intent): the intent targets only this package's URI and no exported component was added.

## Known Stubs

None.

## Open questions for the user

None of these is decided by the specs, the ADRs or the plan text. Each has the conservative behavior noted, which is what is implemented.

1. **Accent on the primary button of the cards.** The plan says "primary with accent fill", but the approved UI-SPEC accent list is closed ("no other element uses accent") and names neither the first-use steps nor the card buttons. Implemented: neutral buttons (primary filled with `surface` and outlined in `overlay`, secondary outline only). Giving the primary the accent is one place in `StateButton`.
2. **How the disabled "+" looks.** Implemented exactly as the plan says: `textDim` icon, no click, no press feedback; the accent tint of the circle is unchanged, so a dim icon sits on the accent glass. Whether the circle should also lose the tint is not specified.
3. **The read-only list has no empty-state text.** ADR-148 says "lista vacía". Implemented: the title and nothing else. The Pendientes empty copy ("No tienes tareas pendientes / Toca + para agregar una.") would invite writing on a file that cannot be written, and no copy exists for a read-only empty list.
4. **What the read-only shell keeps.** The rail stays (Pantallas, Filtrar, Configuración) so the user can open the settings and switch file; the filter sheet opens over an empty list with no tags; the screens menu works for the five lists. The ritual entry of the menu only closes the menu (the ritual needs a loaded file). The title is that of the screen being shown (Pendientes when the ritual or the settings were last open). The `.sync-conflict` and format banners are not shown in this state. None of this is specified.
5. **First-use details.** Step 1 becomes disabled (not hidden) once access is granted, so the system screen cannot be reopened from there; there are no "Paso 1 / Paso 2" captions and no hint under the disabled step 2 (no approved copy). The first-use body is the text of the UI-SPEC table.
6. **Which buttons exist per card.** Only the ones the plan names: no-permission has "Conceder acceso" only (the return from the system screen re-checks by itself), not-found has "Elegir otro" plus the recents (no "Reintentar"), read/write error has "Reintentar" only (no "Elegir otro"). A refused pick leaves the card as it is and shows the picker message as a notice.
7. **Recents on "No se encontró el archivo".** Only available recents are offered, each as a 48 dp row with its whole path ellipsized in the middle (as in the settings); there is no "Quitar" on this card (that is the settings' job) and no cap beyond the five the repository keeps.
8. **Card size.** The card is full width of the window minus `space.lg`, with no maximum width on a large unfolded screen and no scrolling under a very large font. The UI-SPEC gives neither.
9. **The notice position on the state screens.** The refused-pick message shows at the bottom start, like in the settings. No spec places it.
10. **The access is read in two places.** The repository decides `NoPermission` on every start/refresh; the UI's copy (`storageGranted`) is refreshed on `ON_RESUME` only. A grant that happens without the app leaving the foreground (a split-screen settings window) shows on the next resume.
11. **Tapping "Elegir archivo .md" with a valid pick on a permission that was revoked meanwhile** goes through `switchFile` and then shows the no-permission card; no specific message exists for that race.
12. **Spec 01 section 11 "Existen todos los estados de §9"** is not ticked here. Every state has a screen and a test, but the roadmap leaves the visual verification of section 11 to Phase 8 and the device run (04-19). Tick it now if you prefer.

## Self-Check: PASSED

- Created files exist: StateCard.kt, FirstUseScreen.kt, StatesTest.kt, NoAllFilesAccessEnvironment.kt.
- Commits exist on the branch: a0c4655, 1090036, 986c3bd, 3d4ec9c.
- Acceptance greps: `Antes de empezar` in FirstUseScreen.kt 1, `Falta el acceso a los archivos` in StateCard.kt 1, `FirstUseScreen` in AppRoot.kt 2, `writesEnabled` in Shell.kt 3, `fun retry` in AppViewModel.kt 1, `class StatesTest` 1.
- Task 1 verify (`assembleDebug` + `ArchitectureGuardTest`), Task 2 verify (`ListScreensTest`, `TracerEndToEndTest`, `ArchitectureGuardTest`) and Task 3 verify (`StatesTest` 7 tests, `LifecycleObserveTest`) exit 0.
- Plan verification `:core:test :app:testDebugUnitTest` exits 0.
