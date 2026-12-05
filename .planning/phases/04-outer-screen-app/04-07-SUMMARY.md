---
phase: 04-outer-screen-app
plan: 07
subsystem: data
tags: [settings, datastore, preferences, picker, resolver, kotlin, spec-15, spec-13, spec-04]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-03 ThemeMode and Accent enums
  - phase: 03-file-sync
    provides: PreferencesStore, DataStorePreferencesStore, recentsAfterUse/recentsAfterRemove
provides:
  - AppSettings, NotificationKind, NotificationSetting, RECENT_DONE_RANGE (domain/settings)
  - PreferencesStore.settings() Flow and setThemeMode, setAccent, setLeftHanded, setNotificationEnabled, setNotificationTime, setShowNotes, setRecentDoneCount, setLastRitualDate
  - DataStore keys theme_mode, accent, left_handed, show_notes, recent_done_count, notif_{ritual,afternoon,night}_{enabled,time}, last_ritual_date
  - FilePathResolver.resolve / isMarkdownName / check and PickResult (Accepted, NotMarkdown, NotLocal)
affects: [04-12, 04-16, 04-17, 04-18, 04-19]

actuals:
  tokens: 8200
  tasks: 2
  commits: 2
plan_head_before: c582645afdc764e94e8448e7d873905a491c36eb
plan_head_after: 8d69a81152a84e6128658b1ac34e43f74d7dd984

tech-stack:
  added: []
  patterns:
    - "Contract cases written once as private suspend functions and run against both DataStorePreferencesStore and InMemoryPreferencesStore"
    - "Settings Flow reads one Preferences snapshot and maps every key to its default when absent, unknown or out of range"
    - "Pure resolver over strings (authority, document id); the Android Uri is split by the caller"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/settings/AppSettings.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/FilePathResolver.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/FilePathResolverTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/InMemoryPreferencesStore.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/PreferencesStoreTest.kt

key-decisions:
  - "Notification times are stored as minutes of the day (int) and read back only when 0..1439; the ritual date is stored as the ISO string of LocalDate and read back with LocalDate.parse"
  - "A raw: document id is accepted only when its path is absolute (starts with /); this is added hardening, see Deviations"

patterns-established:
  - "New DataStore keys are documented as an on-device format: renaming one silently resets that setting"

requirements-completed: []

coverage:
  - id: D1
    description: "An empty store reads every spec default: Automatico, Mauve, right-handed, 9:00/14:00/19:00 enabled, notes shown, 5 recent done, no ritual date"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/PreferencesStoreTest.kt#dataStoreSettingsDefaults, #inMemorySettingsDefaults"
        status: pass
    human_judgment: false
  - id: D2
    description: "Every setting and the ritual date persist, emit through the Flow at once and are read back by a second store instance over the same file"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "PreferencesStoreTest#dataStoreSettersEmitNewValues, #dataStoreSettingsAreReadBackByASecondInstanceOverTheSameFile, #inMemorySettersEmitNewValues"
        status: pass
    human_judgment: false
  - id: D3
    description: "The recent-done count is clamped to 0..20 on write and on read"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "PreferencesStoreTest#dataStoreRecentDoneCountIsClamped, #inMemoryRecentDoneCountIsClamped, #dataStoreUnparseableStoredValuesReadAsDefaults"
        status: pass
    human_judgment: false
  - id: D4
    description: "Seven concurrent setting changes are all persisted and the Flow emits the stored values"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "PreferencesStoreTest#dataStoreConcurrentSettingChangesBothPersist, #inMemoryConcurrentSettingChangesBothPersist"
        status: pass
    human_judgment: false
  - id: D5
    description: "The last ritual date is ISO-8601 under its own key, round-trips, clears with null, and an unparseable stored value reads as no date"
    requirement: "RIT-02"
    verification:
      - kind: unit
        ref: "PreferencesStoreTest#dataStoreRitualDateIsStoredAsIsoUnderItsOwnKey, #dataStoreRitualDateRoundTripsAndClears, #dataStoreUnparseableStoredValuesReadAsDefaults, #inMemoryRitualDateRoundTripsAndClears"
        status: pass
    human_judgment: false
  - id: D6
    description: "Settings never touch the active file or the recents, and nothing is written to the .md"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "PreferencesStoreTest#dataStoreSettingsDoNotTouchFileState, #inMemorySettingsDoNotTouchFileState"
        status: pass
    human_judgment: false
  - id: D7
    description: "FilePathResolver maps primary, VOLUME and raw ids to real paths, refuses foreign authorities, .. segments, ids without a colon, and accepts only .md names case-insensitively (a.md, a.MD, a.Md yes; a.md.txt, a.markdown, amd no)"
    requirement: "SET-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/FilePathResolverTest.kt (14 tests); ArchitectureGuardTest (9 tests, resolver has no android imports)"
        status: pass
    human_judgment: false
  - id: D8
    description: "On the Z Fold, a file picked in the shared Syncthing folder resolves to the exact path FileRepository can open and rename in (assumption A5)"
    requirement: "SET-02"
    verification: []
    human_judgment: true
    rationale: "The document-id mapping follows the ExternalStorageProvider convention but is not provable on the JVM; it is confirmed with the real picker on the device in plan 04-19."

duration: approx 25 min
completed: 2026-12-05
---

# Phase 4 Plan 07: Settings state and picker resolver Summary

**Every spec 15 option plus the last ritual date persisted in DataStore as a live `Flow<AppSettings>` with spec defaults, and a pure `FilePathResolver` that turns a picked document into a real `.md` path or a precise rejection.**

## Performance

- **Duration:** approx 25 min (start time was not captured at launch)
- **Completed:** 2026-12-05
- **Tasks:** 2 (both `tdd="true"`, tests written alongside and run green before each commit)
- **Files:** 3 created (2 main, 1 test), 3 modified
- **Tests:** PreferencesStoreTest 28 (13 existing unchanged + 15 new), FilePathResolverTest 14, ArchitectureGuardTest 9; `:core:test :app:testDebugUnitTest` exits 0

## Accomplishments

- `AppSettings` holds the spec 15 section 2 options with their defaults (Automatico, Mauve, left-handed no, three notifications on at 9:00/14:00/19:00, show notes yes, 5 recent done, no ritual date). `NotificationKind` carries the default time of each notification.
- `PreferencesStore.settings()` maps one DataStore snapshot to `AppSettings`. An absent key, an unknown enum name, an out-of-range time or an unparseable date falls back to the default instead of throwing (T-04-14). The count is clamped to 0..20 both when it is written and when it is read.
- Each setter is a single `dataStore.edit`, so concurrent changes are serialized and all persist. The in-memory double holds a `MutableStateFlow<AppSettings>` and changes it under the same `Mutex` as the file state.
- `FilePathResolver` follows the allow-list of T-04-13: only the external-storage and downloads authorities, a colon in the id, no `..` segment, and the `.md` gate on the last path segment. `check` reports `NotLocal` before `NotMarkdown`.
- Existing `active_file` / `recent_0..4` behavior and all 13 earlier preferences tests are untouched.

## Task Commits

1. **Task 1: persist every spec 15 setting and the last ritual date as a Flow** - `e1c0252` (feat)
2. **Task 2: pure picker resolver with the .md gate** - `8d69a81` (feat)

## Decisions Made

- Times are stored as minutes of the day; a stored value outside 0..1439 reads as the default time of that notification.
- The in-memory double truncates a time to hour and minute so it reads back what the DataStore would.
- Requirements SET-01, SET-02 and RIT-02 are not marked complete: this plan delivers only their storage and resolver. The settings screen (04-17), first use (04-18) and the ritual (later plans) finish them. `requirements-completed` is empty.
- No spec status change and no new ADR: the plan stores the options spec 15 already approves, and the Estado updates belong to the plans that deliver the screens. Nothing in `.spec/` was edited.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical functionality] A relative `raw:` path would have passed through**
- **Found during:** Task 2
- **Issue:** The plan says `raw:` is a passthrough. A relative remainder (`raw:notas/a.md`) would become a path resolved against the process working directory, which is neither a shared-folder path nor safe input from the picker (T-04-13 asks for the allow-list to be tight).
- **Fix:** `resolve` returns null (NotLocal) for a `raw:` id whose path does not start with `/`. Covered by `malformedVolumeOrRelativeRawIsNotLocal`.
- **Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/domain/FilePathResolver.kt`
- **Commit:** `8d69a81`

**Total deviations:** 1 auto-fixed (1 missing critical). **Impact:** none on the plan's listed behaviors; real picker ids give absolute `raw:` paths.

## Questions for the user (not decided here, per CLAUDE.md rules 3 and 4)

- `isMarkdownName(".md")` is true: a file whose whole name is `.md` ends in `.md`, as the plan's rule reads. Spec 15 section 6 only says a non-`.md` file is not allowed. If a file named just `.md` should be refused, say so and it becomes one more test.
- An empty remainder (`primary:`) resolves to the storage root and is then refused by the `.md` gate as `NotMarkdown`, not `NotLocal`.

## Issues Encountered

- None. Both verify commands passed on the first run.

## Known Stubs

None.

## Threat Flags

None. No new endpoint or file access; the resolver only manipulates strings and the store only reads and writes the local preferences file.

## Self-Check: PASSED

- FOUND: app/src/main/java/dev/tonatiuham/dotmark/domain/settings/AppSettings.kt
- FOUND: app/src/main/java/dev/tonatiuham/dotmark/domain/FilePathResolver.kt
- FOUND: app/src/test/java/dev/tonatiuham/dotmark/domain/FilePathResolverTest.kt
- FOUND: commits e1c0252, 8d69a81
