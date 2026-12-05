---
phase: 04-outer-screen-app
slug: outer-screen-app
status: secured
asvs_level: 2
block_on: high
threats_total: 42
threats_closed: 42
threats_open: 0
open_non_blocking: 0
audited: 2026-12-05
---

# Phase 04 - Outer-screen app: Security Verification

Verifies every threat in the `<threat_model>` blocks of plans 04-01..04-22 against the implemented code. Code
evidence is `file:line`; proof is the named test. Paths are shortened:
`APP` = `app/src/main/java/dev/tonatiuham/dotmark`, `T` = `app/src/test/java/dev/tonatiuham/dotmark`,
`CORE` = `core/src/main/kotlin/dev/tonatiuham/dotmark/core`.

## 1. Verdict

SECURED. 42 of 42 register entries are CLOSED (36 mitigate, 6 accept). None is open, blocking or non-blocking.
Severity mix: 9 high, 14 medium, 19 low.

## 2. Trust boundaries

| Boundary | Where it is enforced |
|----------|----------------------|
| UI gesture -> the user's only copy of the journal | Anchored actions retargeted or discarded in `FileRepository.write` (T-04-01, 09, 10, 16, 24) |
| System picker -> app (untrusted document id) | `FilePathResolver.check` (T-04-13, 30) |
| App process -> shared storage (Syncthing and nvim also write) | Fresh re-read before every write; lifecycle-bound watcher (T-04-39, 40) |
| DataStore file -> app | Value-level fallbacks (T-04-14) |
| Launcher -> app | One exported activity, MAIN/LAUNCHER only (T-04-03) |

## 3. Threat register

| ID | Category | Component | Sev | Disp | Status | Evidence in code | Proof |
|----|----------|-----------|-----|------|--------|------------------|-------|
| T-04-01 | Tampering | TaskUseCases.toggleDone | high | mitigate | CLOSED | `APP/domain/TaskUseCases.kt:29-31,80-96`; `CORE/action/Actions.kt:26-29`; `CORE/action/ConflictResolver.kt:46-55`; `APP/data/FileRepository.kt:148-179` (fresh re-read, resolve on fresh model, atomic rename) | `T/ui/TracerEndToEndTest.kt:35`; `T/domain/TaskUseCasesTest.kt:202` |
| T-04-02 | Info disclosure | ui/, domain/ | medium | mitigate | CLOSED | `T/data/ArchitectureGuardTest.kt:113-119`; grep of app/core main for Log/println/Timber/printStackTrace/System.out\|err = 0; no INTERNET permission | ArchitectureGuardTest 9/9 |
| T-04-03 | Elevation of privilege | AndroidManifest.xml | low | mitigate | CLOSED | Commit 186ed9e adds only `android:name=".DotmarkApp"`; one `exported="true"` (launcher); `MainActivity.kt:19-29` reads no extras | `exported="true"` count = 1 (see §5.1) |
| T-04-04 | Repudiation | .spec/decisions.md | low | mitigate | CLOSED | ADR-137..154 each cite their source; map at `04-02-SUMMARY.md:70` | document gate |
| T-04-05 | Tampering | .spec open questions | medium | mitigate | CLOSED | `.spec/04-file-sync.md` keeps OQ9/OQ10; `.spec/03-markdown-format.md` §8 intact; only answered OQ7/OQ8 removed | document gate |
| T-04-06 | Denial of service | NativeGlassBackend on API 31/32 | medium | mitigate | CLOSED | `APP/ui/glass/GlassBackend.kt:92,98-102` | `T/ui/glass/GlassBackendTest.kt:73,79` |
| T-04-07 | Tampering | HazeGlassBackend (3rd party) | low | accept | CLOSED | Pinned 1.7.2 (`gradle/libs.versions.toml:13`); draw APIs only | §4 |
| T-04-08 | Denial of service | rememberSystemReduceMotion | low | mitigate | CLOSED | `APP/ui/motion/ReduceMotion.kt:18-27` (failure → motion on) | `T/ui/motion/MotionTokensTest.kt:35` |
| T-04-09 | Tampering | TaskUseCases.undo | high | mitigate | CLOSED | `APP/domain/TaskUseCases.kt:61-71`; `CORE/action/EditAction.kt:40-101` (re-anchoring, Discarded on missing/broken) | `T/domain/UndoChainTest.kt:55` |
| T-04-10 | Tampering | stale tap | high | mitigate | CLOSED | Same anchored path as T-04-01; `Discarded` → `UseCaseResult.Warn` (`TaskUseCases.kt:91`) | `T/domain/TaskUseCasesTest.kt:202`; `T/ui/RitualViewModelTest.kt:234` |
| T-04-11 | Denial of service | Projections on a large file | medium | mitigate | CLOSED | `APP/domain/projection/Projections.kt:157,170-173`; `flowOn(Dispatchers.Default)` (`AppViewModel.kt:191,216`) | `T/domain/ProjectionTest.kt:388-398` (10,000 lines < 1000 ms) |
| T-04-12 | Info disclosure | Projections | low | accept | CLOSED | No java.io/nio in projection/tags/ritual; domain purity guarded | §4 |
| T-04-13 | Tampering | FilePathResolver.resolve | high | mitigate | CLOSED | `APP/domain/FilePathResolver.kt:42-67` (authority allow-list, colon, `..`, absolute `raw:`, `.md` gate) | `T/domain/FilePathResolverTest.kt:16-112`; device `PickerPathInstrumentedTest` OK (3) |
| T-04-14 | Denial of service | DataStorePreferencesStore.settings | low | mitigate | CLOSED | `APP/data/PreferencesStore.kt:122-149` (value fallbacks) | `T/data/PreferencesStoreTest.kt:271` (see §5.4) |
| T-04-15 | Info disclosure | TagFilter | low | mitigate | CLOSED | Filter only in `AppViewModel._views`; no filter key persisted | `T/ui/FilterUiTest.kt:201-213` |
| T-04-16 | Tampering | EntryUseCases.createEntry/editEntry | high | mitigate | CLOSED | `APP/domain/EntryUseCases.kt:42-73`; `CORE/writer/TextNormalizer.kt:37`; `CORE/writer/EntryEdits.kt:28`; `CORE/insertion/Insertions.kt:34,76` | `T/domain/CreateEntryTest.kt:100-158`; `T/domain/EntryUseCasesTest.kt:93` |
| T-04-17 | Tampering | EntryUseCases.switchFile | medium | mitigate | CLOSED | `EntryUseCases.kt:115-120`; `UndoStack.kt:41-61` (generation guard) | `T/domain/EntryUseCasesTest.kt:327,357,387` |
| T-04-18 | Tampering | SwipeRow | medium | mitigate | CLOSED | `APP/ui/components/SwipeRow.kt:108-116,147-154,259-264` | `T/ui/SwipeRowTest.kt:123,134,150,344` |
| T-04-19 | Denial of service | AppViewModel.current | low | mitigate | CLOSED | `AppViewModel.kt:172-192,216,232,274` (`flowOn(Dispatchers.Default)`) | `ListScreensTest`, `TracerEndToEndTest`, `ProjectionTest.kt:388` |
| T-04-20 | Spoofing | SyncConflictBanner | low | mitigate | CLOSED | `APP/data/SyncConflictMatcher.kt:13-33` (escaped name, strict pattern); `Banner.kt:84-101` plain Text | `T/ui/ConflictBannerTest.kt:77,116` |
| T-04-21 | Info disclosure | Lists | low | accept | CLOSED | — | §4 |
| T-04-22 | Repudiation | Optimistic overrides | medium | mitigate | CLOSED | `AppViewModel.kt:588-595`; `RowOverrides.kt:16,38` | `T/ui/ActionsUiTest.kt:252,268` |
| T-04-23 | Info disclosure | DiscardPanel | low | accept | CLOSED | — | §4 |
| T-04-24 | Tampering | EntryComposer/EditSheet | high | mitigate | CLOSED | `flattenLineBreaks` (`EntryComposer.kt:74,121`, `EditSheet.kt:91`); `TextNormalizer.kt:33,59-60` tag charset; ADR-160 block (`EntryComposer.kt:109-110`, `EditSheet.kt:76-77`, `TagField.kt`, `EntryInput.kt:23-34`, `AppViewModel.kt:384,398`) | `T/ui/SheetsFlowTest.kt:139,156`; `T/ui/ComposerTest.kt:131,191,207`; `T/domain/CreateEntryTest.kt:129` |
| T-04-25 | Tampering | Format fixes | medium | mitigate | CLOSED | `AppViewModel.kt:370,447-451`; `EntryUseCases.kt:83-91` (preview pure; only confirm writes) | `T/ui/SheetsFlowTest.kt:362` |
| T-04-26 | Denial of service | Double confirm | low | mitigate | CLOSED | `AppViewModel.kt:137-139,459-460` (`_busy.compareAndSet`); buttons disabled while busy | `T/ui/ComposerTest.kt:153`; `T/ui/SheetsFlowTest.kt:193` |
| T-04-27 | Denial of service | Filter pipeline | low | mitigate | CLOSED | `AppViewModel.kt:186-191,754-766` (off main thread) | `T/domain/TagFilterTest.kt`; `T/ui/FilterUiTest.kt` |
| T-04-28 | Tampering | RitualViewModel.decide | medium | mitigate | CLOSED | `APP/ui/ritual/RitualViewModel.kt:137-152` (busy guard, anchored use cases) | `T/ui/RitualViewModelTest.kt:234,269,287` |
| T-04-29 | Tampering | Ritual date | low | mitigate | CLOSED | `RitualViewModel.kt:170` → `PreferencesStore.kt:116-120` only | `T/ui/RitualScreenTest.kt:243,324` |
| T-04-30 | Spoofing | MarkdownPicker / onPicked | medium | mitigate | CLOSED | `SettingsViewModel.kt:48-63,166-170`; `AppViewModel.kt:95-99`; `MarkdownPicker.kt:27-38` | `T/ui/SettingsViewModelTest.kt:178,191,204,216,226` |
| T-04-31 | Elevation of privilege | AndroidManifest.xml | low | mitigate | CLOSED | Commit 4208e84 adds only POST_NOTIFICATIONS; single launch site `SettingsScreen.kt:221-227` | `T/ui/SettingsScreenTest.kt:369` |
| T-04-32 | Info disclosure | Settings path display | low | accept | CLOSED | — | §4 |
| T-04-33 | Tampering | ReadOnly state | high | mitigate | CLOSED | `FileRepository.kt:150-153,312-316`; `AppRoot.kt:196-212` | `T/ui/StatesTest.kt` (`aFileThatIsNotUtf8…`: writes 0, bytes unchanged) |
| T-04-34 | Spoofing | allFilesAccessIntent | low | mitigate | CLOSED | `APP/ui/permissions/SystemSettings.kt:14-15,29-34` | `T/ui/SettingsScreenTest.kt:410-425` |
| T-04-35 | Tampering | Instrumented tests | high | mitigate | CLOSED | `OuterScreenInstrumentedTest.kt:63-73`, `PickerPathInstrumentedTest.kt:46-56`, `InstrumentedFiles.kt:25-35` (UUID temp dirs, deleted in @After) | 04-19 device run OK (5), OK (3) |
| T-04-36 | Info disclosure | Test output | low | mitigate | CLOSED | Assertions use bytes/line counts on synthetic files (`OuterScreenInstrumentedTest.kt:143-196`) | sources print no journal content (§5.7) |
| T-04-37 | Tampering | .spec edits | medium | mitigate | CLOSED | `git show --numstat ce09ca5` within bounds; ab365d5 only decisions.md and PROJECT.md | diff gate |
| T-04-38 | Repudiation | Spec checkmarks | medium | mitigate | CLOSED | `04-21-SUMMARY.md` (each tick names its proof; withheld ticks listed); commit 12a22c5; `04-VALIDATION.md` | document gate |
| T-04-39 | Denial of service | RepositoryLifecycle.observeWhileStarted | medium | mitigate | CLOSED | `APP/ui/RepositoryLifecycle.kt:19-29` (NonCancellable stop); `AppRoot.kt:110` | `T/ui/LifecycleObserveTest.kt:142,160` |
| T-04-40 | Tampering | Resume after an external change | medium | mitigate | CLOSED | `RepositoryLifecycle.kt:21-22` (refresh before observe) | `T/ui/LifecycleObserveTest.kt:174` |
| T-04-SC (04-01) | Tampering | Gradle Maven dependencies | high | mitigate | CLOSED | Literal versions (`libs.versions.toml:12-14`); `FAIL_ON_PROJECT_REPOS`; all additions approved in `04-RESEARCH.md:163-176` | commit 97bac84 |
| T-04-SC (04-02..04-22) | Tampering | package installs | low | accept | CLOSED | Only catalog edits in phase: 97bac84 and 0c04863 (espresso, test-only) | §4 |

## 4. Accepted risks log

| ID | Risk accepted | Why it still holds |
|----|---------------|--------------------|
| T-04-07 | Third-party draw code (Haze 1.7.2) | Pinned; approved by ADR-076 and the 04-RESEARCH audit; draw-only; no INTERNET permission. |
| T-04-12 | In-memory projections expose nothing beyond returned rows | No file I/O in projection, tags or ritual packages; domain purity guarded. |
| T-04-21 | List content is shown on the device screen | No logging (guarded); no INTERNET permission or network code. |
| T-04-23 | DiscardPanel shows lines of the user's own file | Same as T-04-21. |
| T-04-32 | Settings shows the user's own file path | Same as T-04-21. |
| T-04-SC (04-02..04-22) | No new dependency | Verified by git history; only later edit is the espresso bump (§5.6). |

## 5. Non-blocking observations (none is an open threat)

1. **T-04-03 stale acceptance gate.** The 04-22 gate `grep -c uses-permission == 1` now returns 2 (MANAGE_EXTERNAL_STORAGE + POST_NOTIFICATIONS from 04-17, T-04-31). Expected counts from now on: 2 `uses-permission`, 1 `exported="true"`.
2. **T-04-13, `isRegularFile`.** `04-RESEARCH.md` suggested a regular-file check; the pure resolver omits it. Compensated: a directory/missing path becomes NotFound/ReadFailed and writes need a loaded model. Low impact.
3. **T-04-13, `raw:` ids.** Any absolute path passes for the two allowed authorities, with no `/storage` prefix check. Ids only come from the system picker. Optional defense in depth: require `/storage/`.
4. **T-04-14, DataStore corruption.** No `corruptionHandler` on `DataStorePreferencesStore.create`; a corrupted file would surface a CorruptionException. App-private, DataStore-only writes; low likelihood.
5. **Backup rules (not in the register).** `allowBackup="true"` with template rules makes the DataStore file (active path, recents, settings — no journal content) backup-eligible. Consider excluding it.
6. **Espresso bump.** 0c04863 raised `espressoCore` 3.5.1 → 3.7.0 (test-only, same first-party artifact) for Android 17.
7. **Evidence provenance.** The auditor did not re-run tests; the orchestrator's regression gate ran 923 tests, 0 failures. `/tmp/outer.txt` is gone; test sources print no journal content.
8. **Threat Flags.** 04-15, 04-16 and 04-17 SUMMARYs lack a `## Threat Flags` section; their surfaces are covered by T-04-27..32.

## 6. Unregistered flags

None.

**threats_open: 0**
