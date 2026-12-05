---
phase: 04-outer-screen-app
plan: 17
subsystem: ui
tags: [compose, settings, datastore, document-picker, time-picker, permissions, adr-143, adr-153, adr-156, adr-157]

requires:
  - phase: 04-outer-screen-app
    provides: "PreferencesStore setters and AppSettings (04-07), FilePathResolver.check and PickResult (04-07), EntryUseCases.switchFile (04-09), AppViewModel, Shell rail and screen navigation (04-11), notices (04-13), GlassSheet and ConfirmButton (04-14), Screen.Ritual and previousScreen (04-16), DotmarkTheme(themeMode, accent) (04-03), MainActivity over DotmarkApp (04-22)"
provides:
  - "SettingsViewModel: settings, activePath, recentFiles, message, storageGranted, setters, stepRecent (0..20), onRecent, onPicked, removeRecent, refreshPermission, factory; top-level applyPickedFile reused by plan 04-18"
  - "SettingsScreen: glass full screen with the eight spec 15 sections in order, SettingsCallbacks, test tags"
  - "TimePickerSheet: Material 3 TimePicker (24 h) in a GlassSheet confirmed with Guardar hora (ADR-153)"
  - "rememberMarkdownPicker: OpenDocument over the four markdown types, handing only authority and document id on"
  - "ui/permissions/SystemSettings: allFilesAccessIntent, appNotificationSettingsIntent, notificationsBlocked, startSystemSettings"
  - "Screen.Settings, AppViewModel.openSettings and settingsViewModelFactory, back returns to previousScreen; MainActivity passes the stored theme mode and accent to DotmarkTheme"
affects: [04-18 first use and state screens (applyPickedFile), 04-19 device run, 05 left-handed layout (LAY-06), 07 notification rescheduling (NOT-02)]

actuals:
  tokens: 21100
  tasks: 3
  commits: 5

tech-stack:
  added: []
  patterns:
    - "Every setter is one launch into a PreferencesStore setter; the screen collects the stored settings, so a change is live everywhere with no event wiring and never touches the .md"
    - "The picker hands only (authority, documentId) to the ViewModel; applyPickedFile maps FilePathResolver.check exhaustively and is the single gate for both the settings and the first-use screen"
    - "SettingsScreen is stateless over SettingsCallbacks (all defaults no-op), so a test sets only what it observes; SettingsHost in AppRoot owns the permission re-read on ON_RESUME"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/TimePickerSheet.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/MarkdownPicker.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/permissions/SystemSettings.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsViewModelTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt
  modified:
    - app/src/main/AndroidManifest.xml
    - app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt
    - .spec/15-settings.md

key-decisions:
  - "No ADR is written: every behavior the specs, ADRs and plan do not settle is an open question below (CLAUDE.md rules 3, 4 and 6), implemented in its most conservative form"
  - "A URI without a document id (or without an authority) is told as not local, with the D-13 message; only both null is a cancel"
  - "The notification switch is stored whatever the system answers to POST_NOTIFICATIONS; a refusal shows the blocked line (the plan says: request, then store)"
  - "The settings show in every repository state and stay composed through a file switch (Loading), so scroll and the open time sheet survive it and a missing file can be replaced from them"

patterns-established:
  - "A stock Material 3 control (Switch, SegmentedButton, TimePicker) is drawn with LocalDotmarkColors, never a Material default"
  - "Back closes a local sheet first (BackHandler in the screen), then the root's BackHandler leaves the screen"

requirements-completed: [SET-01, SET-02, ARCH-02]

coverage:
  - id: D1
    description: "The rail's Configuración opens a glass full-screen settings with the eight spec 15 sections in the spec order; back returns to the screen it was opened from"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#theRailOpensTheSettingsWithTheEightSectionsInTheOrderOfSpec15, #backFromTheSettingsReturnsToTheScreenTheyWereOpenedFrom"
        status: pass
    human_judgment: false
  - id: D2
    description: "Theme and accent re-theme the app live and keep each other; changing one setting leaves every other stored setting unchanged; nothing reaches the .md"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#oscuroAndAnAccentSwatchReThemeTheAppAtOnceAndKeepEachOther, #changingOneSettingKeepsTheOtherStoredOnes; SettingsViewModelTest#changingTheThemeStoresItAndLeavesEveryOtherSettingUnchanged, #everyOtherSetterChangesOnlyItsOwnSetting, #settingsNeverTouchTheMarkdownFile"
        status: pass
    human_judgment: false
  - id: D3
    description: "Show-notes off removes notes from Pendientes and the stepper at 0 hides Ver todas; the stepper stays in 0..20 with each end disabled"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#showNotesOffHidesTheNotesAndTheStepperAtZeroHidesVerTodas, #theStepperDisablesItsPlusAtTwenty; SettingsViewModelTest#theStepperMovesOneAtATimeAndStaysBetweenZeroAndTwenty"
        status: pass
    human_judgment: false
  - id: D4
    description: "Archivo activo shows the path on one line (middle ellipsis), up to 5 recents; an available recent switches the file; an unavailable one is dimmed, not clickable and removable with Quitar"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#aTwoHundredCharacterPathShowsOnOneLine, #tappingAnAvailableRecentSwitchesTheActiveFile, #aDeletedRecentIsDimmedAndNotClickableAndQuitarRemovesIt; SettingsViewModelTest#tappingARecentSwitchesToThatFile, #anUnavailableRecentIsMarkedAndRemovingItDropsItFromTheRecents, #theRecentsNeverExceedFive"
        status: pass
    human_judgment: false
  - id: D5
    description: "Elegir otro opens the document picker for the four markdown types; Accepted switches (an empty .md shows the empty lists), NotMarkdown and NotLocal show their short message and keep the file, cancel keeps it with no message"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#elegirOtroOpensTheDocumentPickerForTheFourMarkdownTypes, #aPickedLocalMarkdownFileBecomesTheActiveOneAndAnEmptyOneShowsTheEmptyLists, #aPickedNonMarkdownOrNonLocalFileShowsItsShortMessageAndKeepsTheCurrentFile, #cancellingThePickerKeepsTheCurrentFileAndShowsNoMessage; SettingsViewModelTest (picker cases)"
        status: pass
    human_judgment: false
  - id: D6
    description: "The time of a notification applies only with Guardar hora in an in-window glass sheet (no TimePickerDialog); closing the sheet keeps the stored time"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#theTimeAppliesOnlyWithGuardarHoraAndBackKeepsTheStoredOne; ArchitectureGuardTest#noSeparateWindowsInUi"
        status: pass
    human_judgment: false
  - id: D7
    description: "Turning a notification on requests POST_NOTIFICATIONS and stores the switch; blocked notifications show the line with Conceder, which opens the app's notification settings; the storage state is re-read on resume and Conceder acceso opens the all-files-access screen of the package"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "SettingsScreenTest#turningANotificationOnRequestsTheNotificationPermissionAndStoresTheSwitch, #blockedNotificationsShowTheLineAndConcederOpensTheNotificationSettingsOfTheApp, #enabledNotificationsShowNoBlockLine, #theStoragePermissionIsReadAgainOnResumeAndConcederAccesoOpensTheAllFilesScreen"
        status: pass
    human_judgment: false
  - id: D8
    description: "The settings look and feel right on the cover screen (glass full screen, 48 dp controls, swatch grid and time dial on a real window, light and dark)"
    verification: []
    human_judgment: true
    rationale: "Robolectric has no real blur, no real window size and no thumb reach; the real system picker, permission dialogs and system settings screens are exercised in the device run (04-19)"

duration: 14min
completed: 2026-12-05
status: complete
plan_head_before: f6cc617c34263a90c1b7dbee596635d3b3c82f3c
plan_head_after: d3d0134f51d9b6ca2e5f0b55f6919623f47f3e1f
---

# Phase 4 Plan 17: Settings Summary

**A glass full-screen settings reached from the rail with every spec 15 option at its default, live theme and accent through DotmarkTheme, file switching through recents and the gated system picker over EntryUseCases.switchFile, an in-window time picker confirmed with "Guardar hora", and the notification and all-files permission flows.**

## Performance

- **Duration:** 14 min
- **Started:** 2026-12-05T21:16:00Z
- **Completed:** 2026-12-05T21:30:00Z
- **Tasks:** 3
- **Files modified:** 13 (7 created, 6 modified)

## Accomplishments

- `SettingsViewModel` turns each option into one `PreferencesStore` setter, so a change reaches everything that collects `settings` at once and never reaches the `.md`. `stepRecent` runs under a mutex and clamps to 0..20. File switching is `EntryUseCases.switchFile` for both a tapped recent and a picked file; `applyPickedFile` (top-level, reused by 04-18) maps `FilePathResolver.check` exhaustively: Accepted switches, NotMarkdown gives "Elige un archivo .md.", NotLocal gives "No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono.", a cancel (both null) does nothing and says nothing.
- `SettingsScreen` is one glass `sheet`-level surface that scrolls as a whole, with the eight sections in the spec 15 §2 order: path in `type.secondary` on one line with `TextOverflow.MiddleEllipsis`, up to five 48 dp recents (unavailable ones dimmed, not clickable, with "Quitar"), "Elegir otro", the Modo zurdo switch, the Tema segmented row (selected segment in the accent), the 14 accent swatches (48 dp, 2 dp ring on the selected one), the three notification rows (name, "HH:mm" button, switch) with the blocked line and "Conceder", the Mostrar notas switch, the "-" N "+" stepper with each end disabled, and the storage state with "Conceder acceso". The picker message is a `GlassNotice` that clears itself.
- `TimePickerSheet` is the Material 3 `TimePicker` (24 h) inside `GlassSheet`, with the single accent button "Guardar hora" (ADR-153); closing it by back keeps the stored time. `rememberMarkdownPicker` launches `OpenDocument` with the four types and passes only the authority and document id on (the URI never leaves it). `SystemSettings.kt` holds the two intents and the blocked check. The manifest gains `POST_NOTIFICATIONS` only, which is requested when a notification switch is turned on (API 33 and later, only if not granted).
- Navigation: `Screen.Settings`, `AppViewModel.openSettings`, back returns to `previousScreen`; `AppRoot` renders `SettingsHost` for it (in every repository state, so it stays composed through a file switch) and re-reads the storage permission and the notification block on every `ON_RESUME`. `MainActivity` collects `AppViewModel.settings` and passes `themeMode` and `accent` to `DotmarkTheme`, so theme and accent apply live.
- Tests: 16 in `SettingsViewModelTest` (14 failed against the RED skeleton) and 18 in `SettingsScreenTest`; the full `:core:test :app:testDebugUnitTest :app:assembleDebug` run passes (912 tests, 0 failures). Spec 15 ticks its first three acceptance criteria.

## Task Commits

1. **Task 1 RED: settings ViewModel tests with an API skeleton** - `567bc47` (test)
2. **Task 1 GREEN: SettingsViewModel with setters, recents, file switch and picker results** - `c4fd896` (feat)
3. **Task 2: SettingsScreen, TimePickerSheet, MarkdownPicker, system-settings intents and the notification permission** - `4208e84` (feat)
4. **Task 3: settings navigation, live theme and the screen tests** - `8a808bb` (feat)
5. **Spec 15 acceptance ticks** - `d3d0134` (docs)

**Plan metadata:** added by the docs commit that carries this summary.

_Note: Task 1 followed RED and GREEN as separate commits. Tasks 2 and 3 are UI composed together with their tests (Task 3 is tests over code written in the same task), so their tests were written after the implementation and were not first seen red; they drive the real files and the real composition, but no mutation run was made._

## Files Created/Modified

See `key-files` above. Outside the plan's `files_modified`: `.spec/15-settings.md` (acceptance ticks) and `ui/settings/SettingsScreen.kt` also holds `SettingsCallbacks`.

## Decisions Made

- No ADR is written (see key-decisions); every undecided point is an open question.
- Spec 15 stays Aprobado, not Implementado: its criterion "Los cambios de notificaciones las reprograman" belongs to NOT-02 (Phase 7). The other three criteria are ticked.
- Requirements: SET-01, SET-02 and ARCH-02 are declared by this plan, but `requirements.ready-ids` blocks all three (04-18, 04-19 and 04-21 also declare them and have no SUMMARY yet). SET-01 and ARCH-02 already read Complete in REQUIREMENTS.md from earlier plans; SET-02 stays Pending until 04-18 and 04-19 finish.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] SettingsViewModel is built from the AppViewModel's container, not from the application context**
- **Found during:** Task 3
- **Issue:** the plan builds the factory with `SettingsViewModel.factory(container)` inside `AppRoot`, which has no container; under test the application would give a different container than the one the test built (same cause as plan 04-16).
- **Fix:** `AppViewModel.settingsViewModelFactory()` returns `SettingsViewModel.factory(container)` with the container the AppViewModel holds; `SettingsHost` uses it. One wiring path (ARCH-02).
- **Files modified:** `AppViewModel.kt`, `AppRoot.kt`
- **Commit:** `8a808bb`

**2. [Rule 2 - Missing critical] Back closes the open time sheet before leaving the settings**
- **Found during:** Task 3 (the time-sheet test)
- **Issue:** the root's BackHandler would leave the settings while the time sheet was open, against the UI-SPEC "Back behavior" (a sheet closes first).
- **Fix:** a `BackHandler(enabled = a sheet is open)` in `SettingsScreen`.
- **Files modified:** `SettingsScreen.kt`
- **Commit:** `8a808bb`

**3. [Rule 2 - Missing critical] Starting a system settings screen never crashes**
- **Found during:** Task 2
- **Issue:** a phone without the per-app all-files-access screen throws `ActivityNotFoundException` on `startActivity`.
- **Fix:** `Context.startSystemSettings` catches it and does nothing (see open question 12).
- **Files modified:** `SystemSettings.kt`
- **Commit:** `4208e84`

**4. [Rule 3 - Blocking] SettingsScreen takes a `SettingsCallbacks` object and has no `onBack`**
- **Found during:** Task 2
- **Issue:** the plan lists `callbacks, onBack`; about fourteen separate lambdas made the signature unreadable, and `AppRoot`'s `BackHandler` already routes system back, so a screen-level `onBack` would only duplicate it.
- **Fix:** `SettingsCallbacks` (every default a no-op) and no `onBack` parameter. No behavior differs.
- **Files modified:** `SettingsScreen.kt`
- **Commit:** `4208e84`

**5. [Rule 3 - Blocking] Plan commit ledger not written**
- **Found during:** Task 1 commit
- **Issue:** the sandbox refuses a write to the shared git directory (`.git/worktrees/...`), where the per-plan ledger file lives.
- **Fix:** `plan_head_before` is `f6cc617`, the HEAD at the start of the plan (it is the `docs(04-16)` commit); `commits: 5` is `git rev-list --count f6cc617..HEAD` at SUMMARY time.
- **Files modified:** none
- **Commit:** n/a

**Total deviations:** 5 (two Rule 2, three Rule 3).
**Impact:** none on behavior beyond the stated safeguards.

## Issues Encountered

- The first run of the time-sheet test tried to close the sheet by tapping its scrim; on the small Robolectric window the sheet covers the scrim, so the test closes it with back instead (the real-window scrim tap is for the device run).
- `boundsInRoot` is clipped for nodes scrolled out of view (it returned zero for the lower sections), so the order test compares `positionInRoot`.

## Open questions for the user

None of these is decided by the specs, the ADRs or the plan text. Each has the conservative behavior noted, which is what is implemented.

1. **What "glass full screen" looks like.** Implemented: one `glass.blur.sheet` surface with square corners filling the window over the plain background, the content scrolling inside it with the status and navigation insets outside the scroll. Nothing sits behind it to blur, and there is no spec value for the shape. Visual, for the device run.
2. **No on-screen way back.** Implemented: system back only (the UI-SPEC back behavior), no back button or "Cerrar" text, since no copy exists for one.
3. **Rows without a caption.** "Modo zurdo" and "Mostrar notas en las listas" are one switch row whose label is the section name (`type.entry`); the sections with several controls have a `type.label` caption. The UI-SPEC says captions use `type.label` and list text `type.entry` but not how a one-row section is built.
4. **Names for accessibility.** The 14 swatches have no spoken name and the stepper buttons read "-" and "+"; the copy contract has no text for them, so none was invented.
5. **How an unavailable recent is marked.** Implemented: dimmed (`textDim`), not clickable, with "Quitar"; no "No disponible" text (none in the copy contract).
6. **What a recent row shows.** Implemented: the whole path, ellipsized in the middle on one line, not the file name. The active file is also listed first among the recents; tapping it does nothing (it is already loaded, ADR-157).
7. **"Conceder acceso" is always shown**, also when the state reads "Concedido" (the plan names both texts without a condition). Hide it when granted if preferred.
8. **The blocked-notifications line also shows before the first request on Android 13 and later.** It follows `areNotificationsEnabled()`, which is false until `POST_NOTIFICATIONS` is granted, so a user who has not turned any notification on yet may already see "Las notificaciones están desactivadas en el sistema." with "Conceder". Spec 15 §6 says only "denegado" without saying whether a never-asked state counts.
9. **A denied permission leaves the switch on.** Implemented as the plan states (request, then store): the switch stays stored on and the blocked line appears. Whether the switch should turn itself off on a refusal is not decided.
10. **The accent on the time dial.** The selected hour, minute and the selector use the accent (the theme's `primary`); the UI-SPEC accent list is closed and names the time picker nowhere. Neutral colors are one line to change.
11. **The first frame of the theme.** `MainActivity` shows Automático and Mauve until the preferences store emits its first value, so a stored Claro or Oscuro (or another accent) may show one frame of the defaults at launch.
12. **A phone without the per-app all-files screen.** `ActivityNotFoundException` is swallowed and nothing opens; no fallback screen is specified (the research names only the per-package intent).
13. **The settings show in every repository state** (also with the file missing or without permission), so a missing file can be replaced from them. The rail only exists on loaded entry lists, so this matters only when the file disappears while the settings are open; the state screens with their own "Elegir otro" are plan 04-18.
14. **The picker message and leaving.** The refused-pick notice clears itself after the notice timeout; leaving and re-entering the settings within that time shows it again (the ViewModel is activity-scoped).
15. **A URI without a document id or without an authority** is told as "not local" (D-13); only both values null is a cancel. ADR-143 says a URI that cannot be converted is refused with a short message, which this follows.
16. **The picker types and the file name.** The four types are offered but the `.md` name check is the only gate afterwards (D-14); a provider that reports another type for a real `.md` is still accepted.

## Self-Check: PASSED

- Created files exist: SettingsViewModel.kt, SettingsScreen.kt, TimePickerSheet.kt, MarkdownPicker.kt, SystemSettings.kt, SettingsViewModelTest.kt, SettingsScreenTest.kt.
- Commits exist on the branch: 567bc47, c4fd896, 4208e84, 8a808bb, d3d0134.
- Acceptance greps: `fun onPicked` 1, `Elige un archivo .md.` 1, `POST_NOTIFICATIONS` 1, `MiddleEllipsis` 2, `OpenDocument` 1, `data object Settings` 1, `themeMode` in MainActivity 1.
- `:core:test :app:testDebugUnitTest :app:assembleDebug` exits 0 (912 tests, 0 failures); SettingsViewModelTest 16 and SettingsScreenTest 18 pass.
