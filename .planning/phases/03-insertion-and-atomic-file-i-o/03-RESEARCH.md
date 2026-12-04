# Phase 3: Insertion and Atomic File I/O - Research

**Researched:** 2026-12-04
**Domain:** (a) pure Kotlin/JVM `core`: date-aware line insertion, migrate/un-migrate compound edits, replayable conflict-aware actions; (b) Android `app/data`: single file repository with a serialized re-read -> conflict policy -> hidden temp -> atomic rename pipeline, `FileObserver`, recents, `.sync-conflict` detection
**Confidence:** HIGH on build wiring, JVM-testable repository design and insertion algorithm (verified by building in a scratch copy and by reading the specs); MEDIUM on Android runtime behavior (inotify on FUSE shared storage, `ATOMIC_MOVE` on shared storage), which only the instrumented tests on the Z Fold can prove; several spec gaps are listed as Open Questions (CLAUDE.md rules 3 and 4).

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Carried forward from Phase 2 (still binding)
- Phase 2 D-06: migrate and un-migrate are entirely in this phase.
- Phase 2 D-07..D-10: delete keeps opaque lines; valid headings cut the hierarchy; drag reaches all `PENDING`/`UNKNOWN` descendants; `MalformedEntry` is outside the hierarchy.
- Phase 2 D-12/D-16: one shared text normalization (line breaks → spaces, leading `$NOMBRE: ` → tag, trim, empty rejected).
- Phase 2 D-14: every new line is re-parsed and must yield the intended type/state/text/tags — applies to note and task creation here.
- Phase 2 D-17: the copy of a migrated task is the first-level task with identical text (tags included) on the earliest later date.
- Phase 2 D-18: indentation unit = dominant of tab / 4 spaces among valid indented entries; tie or none → tab.

#### Migrate with hierarchy (clarifies §3.8.1, ADR-042)
- **D-01:** **Pending descendants at any depth are migrated and copied**, even when an intermediate ancestor is done or cancelled (consistent with Phase 2 D-09). Example: parent `[ ]` > subtask `[x]` > grandchild `[ ]` → grandchild becomes `[>]` and is copied. In the copy it hangs from its nearest **copied** ancestor, so its indentation is re-computed relative to that ancestor (no orphan levels); the `[x]`/`[-]`/`[/]` intermediate is not copied and stays as is.
- **D-02:** **Notes copied = notes of copied branches.** Child notes of the migrated task and notes hanging from copied subtasks (with their sub-notes) are copied unchanged in text; the original notes are not modified. Notes under a done or cancelled subtask are not copied.
- **D-03:** **Copy "unmodified" = identical block.** On un-migrate, the copy (found per Phase 2 D-17, on any later day, not only "tomorrow") is deleted together with its descendants only if the copy block is exactly what migrate would have inserted from the original (same text with tags, all copied tasks still `[ ]`, same child notes, same relative structure, **no added or removed children**). Any difference → the copy is kept, only the original side is reverted, and the user is warned (ADR-087).
- **D-04:** **Migrating a subtask on its own is allowed.** The subtask (and its pending descendants) become `[>]`; the copy (with its copied branches and notes per D-01/D-02) is inserted as a **first-level** entry under tomorrow, so §3.9.1 (first-level copy) finds it for un-migrate.

#### Retry and line matching (clarifies §3.5 "se buscan de nuevo en el contenido nuevo", ADR-070)
- **D-05:** **Re-find by content within the same day.** When the file changed since the last read, a line-targeted edit looks for a line with exactly the expected content inside the same date section (same valid `DayHeading`; for undated top content / year level, the same region). A unique match → retry there, regardless of index shift.
- **D-06:** **Duplicates: ordinal among identical lines.** The edit records the target's ordinal among identical lines of its day (e.g. 2nd of two `- [ ] llamar`). On retry, if the day still has the same number of identical lines, the same ordinal is used; if the count changed, the action is discarded with the "Ver qué pasó" data.
- **D-07:** **Multi-line actions require the whole block unchanged.** Completing/cancelling a parent that drags descendants, delete with descendants, and the line part of migrate / un-migrate: the target line and **every line the action touches, plus the parent's descendant block**, must be identical (re-found per D-05/D-06). If any differs, the whole action is discarded (nothing written) with "Ver qué pasó". The app never marks or deletes a child the user added on the PC without seeing it. The insertion part of migrate is re-computed on the new content (insertions are retried, §3.5).
- **D-08:** Undo is just another edit (its recorded inverse) and goes through the same rules D-05..D-07 (`.spec/06-task-actions.md` §3.5, `.spec/02-architecture.md` §4).

#### Insertion position (clarifies §3.8)
- **D-09:** **New child goes right after the parent's last descendant entry line** (child or grandchild, at any depth). Opaque or blank lines after that last descendant stay below the new child. With no descendants, right after the parent line. One more unit of indentation than the parent (D-18 from Phase 2).
- **D-10:** **New day position = before the first older valid heading.** Scanning the year `# AAAA` top to bottom, the new `## DD.Mmm.Ddd` block is placed right before the first **valid** `DayHeading` whose date is earlier than D; if none, at the end of that year. `MalformedDayHeading` lines (≈90 in the real file, Phase 2 D-15) are skipped for ordering, like opaque lines, even when their date is readable. Block format per ADR-039 (blank lines reused, never duplicated or deleted).

#### Testing, performance and repository details
- **D-11:** **JVM + instrumented on the Z Fold.** Repository logic (pipeline, conflict policy, temp naming, rename, `.sync-conflict` matching, recents, orphan cleanup) is written against `java.nio` behind small interfaces and tested as JVM unit tests in `app/src/test`. A few **instrumented tests on the Z Fold** cover the real `FileObserver` (file + directory, replacement by rename as Syncthing does), the rename on shared storage, and the `MANAGE_EXTERNAL_STORAGE` permission state. Phase closure requires running them on the device. — **Reversibility:** reversible.
- **D-12:** **Performance target: read + parse a synthetic 10,000-line file in ≤100 ms on the Z Fold** (instrumented test, median of several runs). On the JVM only a generous smoke check, to avoid flaky tests. This is the concrete meaning of "sin retraso perceptible" (ADR-100); record it in `.spec/04-file-sync.md` §3.3 / `.spec/testing.md` §4.5.
- **D-13:** **Recents: last 5, most recent first.** At most 5 paths ordered by last use; the active file on top; using one again moves it to the top; a sixth drops the oldest. Unavailable recents stay (marked) until the user removes them. New decision: record as an ADR and add to `.spec/04-file-sync.md` §3.2.
- **D-14:** **Orphan temp cleanup only for the active file.** At app start and when the active file changes, delete `.<active-name>.dotmark-tmp` in the active file's directory if it exists. Nothing with another name is ever touched.

#### Spec bookkeeping (CLAUDE.md rule 5)
- **D-15:** D-01..D-07, D-09, D-10, D-12, D-13, D-14 are clarifications/new decisions approved by the user in this discussion. The planner must record them as new ADRs in `.spec/decisions.md` (next number after the last ADR at that time; Phase 2 will add some after ADR-107) and add the wording to `.spec/03-markdown-format.md` §3.8 / §3.8.1 / §3.9.1, `.spec/06-task-actions.md` §3.2, and `.spec/04-file-sync.md` §3.2 / §3.3 / §3.5 / §3.6 when the phase is implemented.

### Claude's Discretion
- Fingerprint algorithm (e.g. SHA-256 of the bytes) and how own writes are recognized.
- Concurrency primitive for serializing writes (e.g. a coroutine `Mutex` / single-thread dispatcher) and `StateFlow` shape of the emitted model.
- Preferences storage (DataStore is suggested by `.spec/02-architecture.md` §3) and the shape of the "Ver qué pasó" payload (attempted action, line before, line now / gone), as long as it carries what §3.5 lists.
- `.sync-conflict` name matching details for the active file (Syncthing's `<name>.sync-conflict-<date>-<time>-<id>.<ext>` pattern).
- Where the insertion code lives inside `core` and the shape of the compound-edit type, consistent with Phase 2's edit API.
- How the fake/real `FileObserver` abstraction is split for D-11.

### Deferred Ideas (OUT OF SCOPE)
- Migrating when tomorrow already has an identical copy, and un-migrating inside long migration chains — offered as extra gray areas, not discussed; the planner applies §3.9.1 / Phase 2 D-17 as written and raises an open question if a test case turns out ambiguous.
- "Ver qué pasó" notice, first-use screen, banners → Phase 4 (STATE-01).
- Widget refresh on writes → Phase 6 (WID-03).
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| INS-01 | Insert into the first valid heading of D after the last non-empty line of the section | Insertion Algorithm steps 1-2; section-end rule (Open Question 2); `InsertionPlanner` in `core` |
| INS-02 | Missing day created at descending chronological position with the blank-line block; malformed heading of D not used | Insertion Algorithm step 3 and the blank-line table; D-10 |
| INS-03 | Missing year before the first `# AAAA`/older year; empty file; 31 Dec -> 1 Jan; undated top kept | Insertion Algorithm step 4; real-fixture and synthetic sweeps |
| INS-04 | Child below parent after existing children, one unit more, dominant unit; absent-final-newline handling | D-09 rule, EOL handling, `dominantIndentUnit` from Phase 2 |
| INS-05 | Migrate / un-migrate compound edit, all-or-nothing | Migrate algorithm (copy set, copy indentation, identity check) and `Replannable` action |
| SYNC-01 | Active file, recents, permission state, revocation, unavailable recents | DataStore (verified on JVM), `PermissionChecker` interface, recents algorithm (D-13) |
| SYNC-02 | Read bytes, fingerprint, off-main parse, 10,000-line target, non-UTF-8 read-only | SHA-256 fingerprint, injectable dispatcher, `ParseResult.ReadOnly` handling, D-12 measurement |
| SYNC-03 | Serialized write pipeline, hidden temp, atomic rename, orphan cleanup, `.stignore` documented | `AtomicFileWriter` over `java.nio` + `FileOps` fault-injection seam; `Mutex` in repo-owned scope; README gap |
| SYNC-04 | Conflict policy by action type; "Ver qué pasó" data | `Action`/`ConflictResolver` in `core` (anchor re-find per D-05..D-07), `DiscardInfo` payload |
| SYNC-05 | Observer on file + directory, resume reload, own-write recognition | `ChangeWatcher` abstraction, `FileObserver` adapter, fingerprint compare, debounce |
| SYNC-06 | `.sync-conflict` detection for the active file, never touched | `SyncConflictMatcher` (pattern verified in Syncthing docs), directory listing only |
| ARCH-01 | Single repository, no write path outside it | `ArchitectureGuardTest` (source scan) + single `FileRepository` owned by `AppContainer` (Phase 4) |
| SC-02 | Every write path covered by a diff test | Core insertion sweep + repository-level byte-diff tests on temp-dir copies |
</phase_requirements>

## Project Constraints (from CLAUDE.md)

`CLAUDE.md` is in Spanish; translated directives, binding for the planner and executors:

1. **Read before touching:** `.spec/README.md`, `00-overview.md`, `01-design.md`, then the spec of the section and the specs it links.
2. **No spec, no code.** (All Phase 3 specs exist and are Aprobado: 03, 04, 06, testing.)
3. **Contradictions: stop and ask.** If a requested change contradicts a spec or the spec is ambiguous for what must be implemented, stop and ask; do not pick "the most reasonable". This drives the Open Questions below (blocking ones: OQ1, OQ2, OQ3).
4. **Open questions block.** Specs 03 §8, 04 §8 and testing §8 list none (`Ninguna por ahora`). `02-architecture.md` §10 lists one (R8 `packageScope` in the release build): not blocking for Phase 3 (debug builds only) but Phase 3 adds app dependencies, so release behavior stays untested.
5. **Update the spec when done:** Estado, date, `- [x]` criteria, new decisions in `.spec/decisions.md`, resolved questions moved into the spec (D-15 lists the ADRs and sections).
6. **Never invent requirements.** Anything not in the specs is raised as a question (see "Spec gaps" in Open Questions).
7. **File integrity is critical:** no change may alter lines other than the action's own (`03`, `04`).
8. Development order is in `.spec/roadmap.md`.

## Summary

Phase 3 has two halves with very different risk profiles. The `core` half (insertion, migrate, replayable actions) is deterministic and fully JVM-testable; its difficulty is spec precision, not technology: §3.8 leaves several cases open (what ends a section, what to do with 2+ blank lines, EOF handling, year ordering) and §3.8.1/§3.9.1 conflict in one case (migrating a task already dated tomorrow puts the copy on the *same* day, but Phase 2's `findMigrationCopy` only accepts a *strictly later* day). The `app/data` half is plain `java.nio` + coroutines logic that can be tested on the JVM behind small interfaces; the only things that need the Z Fold are the real `FileObserver`, the rename onto shared storage, the permission state and the 10,000-line timing. I verified the build wiring end to end in a scratch copy of the repo (`:app` depending on a `kotlin("jvm")` `:core`, coroutines 1.11.0 and DataStore 1.3.0 on the app JVM unit-test classpath, `ATOMIC_MOVE` replace semantics, `Mutex` serialization, `testFixtures(project(":core"))` consumed from `app`, and `:app:assembleDebugAndroidTest`).

The key design recommendation is to make **every action a replayable intent** rather than a pre-computed `Edit`: an `Action` carries a content anchor (day region, expected block, ordinal among identical lines, count) plus a planner function; the repository re-reads, re-parses, and calls `ConflictResolver.resolve(action, freshModel)`, which either re-finds the anchor (D-05..D-07), re-runs the planner on the fresh model (so insertions and the insertion half of migrate are recomputed, and un-migrate re-decides "copy modified?" on fresh content), or returns a `Discarded` payload for "Ver qué pasó". The same code path runs whether or not the file changed, so the retry logic is exercised by every normal write. An `EditAction` variant (anchors derived from an `Edit`'s expected lines) covers undo (D-08) without the repository changing in Phase 4.

For the pipeline, use a single `FileRepository` with a coroutine `Mutex` held inside a repository-owned scope (so a cancelled caller cannot abandon a half-done write), `java.nio` for all file I/O behind a `FileOps` seam that tests wrap with fault injection, SHA-256 of the bytes as the fingerprint (own writes are recognized because the fingerprint of the written bytes is stored before any observer event is processed), and a directory-level `FileObserver` (the per-file watch goes stale after a rename replacement) with debounce and a fingerprint comparison as the only reload trigger.

**Primary recommendation:** Add `implementation(project(":core"))`, `kotlinx-coroutines-core 1.11.0` and `androidx.datastore:datastore-preferences 1.3.0` to `app`; write the insertion/migrate/conflict code in `core` first (JVM, test-first, with the real-fixture sweep), then the repository in `app/data` behind `FileOps`/`ChangeWatcher`/`PermissionChecker`/`PreferencesStore` seams; keep `android.*` out of every class that JVM tests touch; and resolve OQ1-OQ3 with the user before planning the insertion and migrate tasks.

## Architectural Responsibility Map

Tiers are the layers of `.spec/02-architecture.md` §4 (this app has no browser/CDN tier).

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Insertion position and block format (§3.8) | `core` (pure) | — | Pure function of the parsed model; JVM-tested |
| Migrate / un-migrate edit (§3.8.1, §3.9.1) | `core` (pure) | Use case (Phase 4) picks the action | Needs hierarchy, `findMigrationCopy`, dominant unit |
| Replayable `Action` and `ConflictResolver` (D-05..D-08) | `core` (pure) | Repository calls it | Anchor re-find is pure text matching; keeps the repo thin |
| Re-read, fingerprint, parse off main thread | Repository (`app/data`) | `core` (`LosslessCodec`, `JournalParser`) | I/O and dispatching belong to the repository |
| Write serialization, temp file, atomic rename, orphan cleanup | Repository (`app/data`) | — | Spec 04 §3.4, §3.6 |
| Conflict policy decision (retry / discard) | `core` `ConflictResolver` | Repository applies the outcome | Decision is pure, effect is I/O |
| External change detection (`FileObserver`, resume) | Repository (`app/data`) | UI/lifecycle (Phase 4) calls `startObserving`/`refresh` | Android API in a thin adapter; lifecycle wiring is UI |
| `.sync-conflict` detection | Repository (`app/data`) | UI banner (Phase 4) | Directory listing + name matching |
| Active file, recents, permission state | Repository (`app/data`) + preferences | Settings UI (Phase 4) | Local preferences, never task data (04 §5) |
| "Ver qué pasó" payload | `core` (`DiscardInfo`) produced; repository exposes | UI (Phase 4) renders | Payload must carry attempted action, line before, line now/gone (04 §3.5) |
| Widget refresh notification | Repository exposes a hook | Widget (Phase 6) | CONTEXT: only the hook in this phase |

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `core` module (Phase 2) | n/a | `LosslessCodec`, `JournalParser`, `JournalModel`, `Edit`/`EditApplier`, `EditOutcome`, `StateEdits`, `TextNormalizer`, `SpanishDates`, `findMigrationCopy`, `dominantIndentUnit` | Planned in Phase 2 plans 02-01..02-09 `[CITED: .planning/phases/02-parser-and-writer/02-0{1,2,4,5,6,7}-PLAN.md]`; **planned, not existing** |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.11.0 (Maven Central, lastUpdated 2026-05-08) | `Mutex`, `StateFlow`, `SharedFlow`, `withContext` | Standard Kotlin concurrency; verified on the app JVM unit-test classpath and `compileDebugKotlin` `[VERIFIED: scratch build, 3 tests green]` |
| `androidx.datastore:datastore-preferences` | 1.3.0 (Google Maven, released 2026-10) | Active file path and recents | Suggested by `.spec/02-architecture.md` §3 (`p. ej. DataStore`); `PreferenceDataStoreFactory.create(scope) { file }` runs in JVM unit tests `[VERIFIED: scratch build]` |
| `java.nio.file` / `java.security.MessageDigest` (JDK, Android API 26+) | JDK 11 API | Read/write/move/list, SHA-256 fingerprint | No dependency; minSdk is 31 `[VERIFIED: app/build.gradle.kts `minSdk = 31`]` |
| `android.os.FileObserver` | API 29+ for the `File` constructors | Directory + file inotify watch | Platform API `[CITED: developer.android.com/reference/android/os/FileObserver]` |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | `runTest`, virtual time for debounce tests | `testImplementation` in `app` only |
| `junit:junit` | 4.13.2 (already in the catalog) | JVM tests, `TemporaryFolder` rule | All JVM tests |
| `androidx.test.ext:junit` 1.1.5 / `androidx.test.runner` | already declared (`androidx-junit`) | Instrumented tests (`AndroidJUnitRunner`) | `androidTest` only; no new dependency |
| `java-test-fixtures` Gradle plugin on `:core` | bundled with Gradle | Share `core` test helpers with `app` tests | Optional; verified to work, but a ~20-line byte-diff helper in `app/src/test` is simpler (see Don't Hand-Roll) |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `Mutex` in a repo scope | Single-thread `ExecutorCoroutineDispatcher` | Dispatcher serializes everything including reads and makes tests need real threads; `Mutex` is virtual-time testable. Use `Mutex`. |
| DataStore | `SharedPreferences` | No new dependency, but untestable on the JVM without a fake or Robolectric; DataStore is verified on the JVM and matches the spec's suggestion. |
| `FileObserver` alone | `WatchService` | `WatchService` is not available/reliable on Android shared storage; the spec names `FileObserver`. |
| `Files.move(..., ATOMIC_MOVE)` | `File.renameTo` | `renameTo` returns `false` with no reason; `Files.move` throws a typed exception (`AtomicMoveNotSupportedException`, `IOException`) that the pipeline can report. |
| Robolectric for the observer | Instrumented tests on the Z Fold | CONTEXT D-11 locks JVM + instrumented. Robolectric's `FileObserver` is not a real inotify and would give false confidence. |

**Installation (verified in a scratch copy of the repo, `JAVA_HOME=/usr/local/android-studio/jbr`):**

`gradle/libs.versions.toml` (versions pinned literally because the catalog has no coroutines/datastore entries yet):
```toml
kotlinx-coroutines-core = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-core", version = "1.11.0" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version = "1.11.0" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version = "1.3.0" }
```
`app/build.gradle.kts`:
```kotlin
implementation(project(":core"))            // requires Phase 2 to have created :core (settings.gradle.kts include)
implementation(libs.kotlinx.coroutines.core)
implementation(libs.androidx.datastore.preferences)
testImplementation(libs.kotlinx.coroutines.test)
```
`AndroidManifest.xml`: `<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" tools:ignore="ScopedStorage" />` (declaration required by `[CITED: developer.android.com/training/data-storage/manage-all-files]`; the lint warning about Play policy is expected, ADR-008 decided this).

**Version verification:** `maven-metadata.xml` read for each artifact this session (coroutines `<release>1.11.0</release>`, datastore `<release>1.3.0</release>`). Gradle resolved `kotlin-stdlib` 2.2.20 transitively (both libraries require it) while the project compiler is 2.2.10; the scratch build compiled and ran green with that combination.

## Package Legitimacy Audit

`gsd-tools query package-legitimacy check` supports only `npm|pypi|crates`; Phase 1 and Phase 2 research recorded that it returns a wrong-ecosystem false verdict for Maven coordinates, so it was not run. The three artifacts are first-party (JetBrains `kotlinx.coroutines`, Google `androidx.datastore`), named in official documentation, and were resolved and executed in the scratch build.

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| org.jetbrains.kotlinx:kotlinx-coroutines-core 1.11.0 | Maven Central | multi-year line (1.9.0, 1.10.x, 1.11.0 in metadata) | n/a | github.com/Kotlin/kotlinx.coroutines | n/a (seam does not support Maven) | Approved (official JetBrains artifact) |
| org.jetbrains.kotlinx:kotlinx-coroutines-test 1.11.0 | Maven Central | same | n/a | same | n/a | Approved |
| androidx.datastore:datastore-preferences 1.3.0 | Google Maven | 54 versions in `datastore-preferences-core` metadata | n/a | cs.android.com / AOSP androidx | n/a | Approved (official Google artifact) |

**Packages removed due to [SLOP] verdict:** none
**Packages flagged as suspicious [SUS]:** none
*Registry existence alone is not authoritative; the approvals rest on first-party ownership plus the resolved-and-run scratch build, not on the seam.*

## Architecture Patterns

### System Architecture Diagram

```
 UI / widget / tile / share (Phase 4+)                  Phase 3 scope starts below
          │  use case builds an Action (core)
          ▼
 ┌──────────────────────────────── FileRepository (app/data, one per process) ───────────────────────────────┐
 │  write(action) ──► writeMutex.withLock { (inside repo-owned scope, NonCancellable) }                       │
 │       1. permission/exists check ─────────────► NoPermission | FileNotFound  (nothing written)              │
 │       2. FileOps.read(path) ──► bytes ──► SHA-256 fingerprint                                              │
 │       3. LosslessCodec.read(bytes) ──► ReadOnly ──► Rejected(ReadOnly)  (non-UTF-8: never written)         │
 │          Ok ──► JournalParser.parse ──► freshModel                                                         │
 │       4. ConflictResolver.resolve(action, freshModel)   (core, pure; same path even if fp unchanged)       │
 │            ├─ Discarded(DiscardInfo) ──► publish freshModel + emit ActionDiscarded; write nothing          │
 │            └─ Ready(edit, warnings)                                                                        │
 │       5. EditApplier.apply(document, edit)  (verifies expected content; all-or-nothing)                    │
 │       6. LosslessCodec.write ──► newBytes                                                                  │
 │       7. AtomicFileWriter: delete stale tmp ─► CREATE_NEW .<name>.dotmark-tmp ─► write+force ─►            │
 │          Files.move(tmp, target, ATOMIC_MOVE)    (any throw before the move ⇒ delete tmp, original intact) │
 │       8. lastFingerprint = SHA-256(newBytes); publish new model; emit Written(fp) (hook for widget)        │
 │                                                                                                            │
 │  refresh()   (open / resume / observer) ──► same mutex ──► read ─► fp == lastFp ? no-op : parse+publish    │
 │  observer    FileObserver(dir [+file]) ─► filter by name ─► debounce ─► refresh()  (never does I/O itself) │
 │  conflicts   listing of dir on each read and each dir event ─► SyncConflictMatcher ─► StateFlow<List>      │
 │  start / activeFile change ─► delete only `.<activeName>.dotmark-tmp`  (D-14)                              │
 │  prefs       DataStore: active path + recent_0..recent_4 ;  permission via PermissionChecker               │
 └────────────────────────────────────────────────────────────────────────────────────────────────────────────┘
          │ StateFlow<RepositoryState> (Loaded(model, fp) | ReadOnly | NoFile | NoPermission | NotFound)
          ▼
        ViewModels (Phase 4)
```

### Recommended Project Structure
```
core/src/main/kotlin/dev/tonatiuham/dotmark/core/
├── insertion/   # LineEnding (dominant eol), SectionFinder, InsertionPlanner, NewEntry (creation + D-14 post-check)
├── migrate/     # CopySet, CopyBlock (copy lines + indentation), Migrate, Unmigrate, Warning
└── action/      # Action, LineAnchor, ConflictResolver, Resolution, DiscardInfo, EditAction
core/src/test/kotlin/.../  InsertionTest, InsertionRealFixtureTest, InsertionFuzzTest, MigrateTest, UnmigrateTest, ConflictResolverTest
app/src/main/java/dev/tonatiuham/dotmark/data/
├── FileRepository.kt          # the single owner (interface + implementation)
├── RepositoryState.kt         # state / event / outcome types
├── FileOps.kt                 # seam over java.nio (NioFileOps real; tests wrap it)
├── AtomicFileWriter.kt        # tmp naming, write+force, ATOMIC_MOVE, cleanup
├── Fingerprint.kt             # SHA-256 hex
├── SyncConflictMatcher.kt     # name matching for the active file
├── Recents.kt                 # pure ordering logic (D-13)
├── PreferencesStore.kt        # interface + DataStore implementation
├── ChangeWatcher.kt           # interface; AndroidChangeWatcher.kt = FileObserver adapter (only android.* file)
└── PermissionChecker.kt       # interface; AndroidPermissionChecker = Environment.isExternalStorageManager()
app/src/test/java/.../data/    # JVM tests (FakeChangeWatcher, FaultyFileOps, in-memory PreferencesStore)
app/src/androidTest/java/.../data/  # FileObserverInstrumentedTest, SharedStorageRenameInstrumentedTest, StoragePermissionInstrumentedTest, ReadPerformanceInstrumentedTest
```
Package root `dev.tonatiuham.dotmark.data` extends the app namespace `dev.tonatiuham.dotmark` `[VERIFIED: app/build.gradle.kts `namespace = "dev.tonatiuham.dotmark"`]`; `.spec/02-architecture.md` §5 places the repository in `app/data/` `[VERIFIED: 02-architecture.md:68 `data/                  Repositorio del archivo, escritura atómica, observer, recientes (04)`]`.

### Pattern 1: Insertion algorithm (core), a precise reading of §3.8

Spec text being implemented: `[VERIFIED: .spec/03-markdown-format.md:107-116]` "**Algoritmo general** para insertar bajo una **fecha destino** D … 1. Buscar el **primer** `DayHeading` válido de D. 2. **Si existe:** insertar la línea después de la **última línea no vacía** de esa sección (la sección termina en el siguiente heading `#` o `##`)… 3. **Si no existe, pero sí el `# AAAA` del año de D:** crear `## DD.Mmm.Ddd` en su **posición cronológica descendente**… 4. **Si no existe el año:** crear `# AAAA` **justo antes del primer `# AAAA` existente** (o del primer año más antiguo, para mantener el orden descendente)… 5. **Heading de D mal formado:** … no se usa; se crea el correcto".

Recommended deterministic form (the three marked **(OQ)** are spec gaps to confirm, see Open Questions):

```
planInsertion(model, D, entryLines): Edit
  eol         = dominant separator of the file (LF if none, tie -> LF (OQ4))
  finalEol    = size == 0 || lines.last.eol != ""        // file ends with a separator?
  1. first    = first index i with kind DayHeading(date == D)
  2. if first != null:
       end    = first index j > first whose text starts with "# " or "## " (any heading, valid or not) (OQ2), else size
       last   = max j in [first, end) with a non-blank line   // blank = only space/tab (OQ3)
       at     = last + 1;  block = entryLines
  3. else if a YearHeading(year == D.year) exists at y (the first one):
       P      = first valid DayHeading index > y, before the next YearHeading, with date < D
                else (next YearHeading index | size)       // D-10: malformed headings never count
       block  = [dayHeading(D)] + entryLines;  at = P
       lead   = P > 0 && line[P-1] is not blank            // reuse an existing blank above P
       trail  = P < size                                   // blank before the next heading; none at EOF (OQ3)
       insert = (lead ? [""] : []) + block + (trail ? [""] : [])
  4. else (no YearHeading for D.year):
       P      = first YearHeading index with year < D.year; if none -> size (end of existing content)
       insert = (lead) + ["# YYYY", "", dayHeading(D)] + entryLines + (trail ? [""] : [])   // OQ5
  5. EOL: all inserted lines get `eol`, except when at == size && !finalEol:
       ReplaceLine(size-1, same text, eol)  and the last inserted line gets eol "" (§3.10: "conserva la ausencia de salto final")
  6. Post-check (D-14, always): apply, re-parse the result, verify each inserted entry line has the intended kind/state/text/tags,
     dateOf == D, (child: parentOf == parent), inserted headings classify as YearHeading/DayHeading; otherwise Rejected.
```
`dayHeading(D)` = `SpanishDates.formatDayHeading(D)` (Phase 2 plan 02-03, fixed tables, no `Locale`) `[CITED: 02-03-PLAN.md truths]`.

Worked check against the spec examples: §3.12.3 (`# 2026`, blank, `## 30.Nov.Lun`; D = 01.Dic) gives `P` = the `## 30.Nov.Lun` line, `lead` false (blank above), `trail` true => `## 01.Dic.Mar`, entry, blank inserted right before P: identical to the spec output `[VERIFIED: .spec/03-markdown-format.md:199-207]`. §3.12.7 (`TAGS: #bujo`, blank, `# 2026`; D = 01.Ene.2027) gives `P` = the `# 2026` line, `lead` false, => `# 2027`, blank, `## 01.Ene.Vie`, entry, blank before `# 2026`: identical to `[VERIFIED: .spec/03-markdown-format.md:245-256]`.

**Child insertion (INS-04, D-09):** `at = max(descendantsOf(parent)) + 1`, or `parent + 1` with no descendants; indent = `parent.indent + unit` (`unit = model.dominantIndentUnit.prefix`; for the supported first-level parent this is `unit` alone); eol handling as step 5. Opaque/blank/`MalformedEntry` lines after the last descendant stay below. A parent whose indent is not a whole-unit prefix of the chosen unit yields a line that re-parses as `MalformedEntry`; the post-check rejects it (D-14) instead of writing it.

**Creation text:** `NewEntry.task/note(rawText, fieldTags)` reuses Phase 2's `TextNormalizer.normalize` (D-12/D-16) and builds `- [ ] ` + `$TAG: ` prefixes + text (`- ` for notes) `[CITED: 02-07-PLAN.md truths; 03-markdown-format.md:105]`. The re-parse check of D-14 applies here (a note whose text starts with `[x] ` is rejected, a task with that text becomes `- [ ] [x] algo` per 07 §3).

### Pattern 2: Migrate and un-migrate (core), D-01..D-04

**Copy set** for migrating task `t` (state `PENDING` or `UNKNOWN`; other states: `Rejected`, D-20 of Phase 2):
- `t` itself is copied as a first-level `- [ ] ` + `rawText` line (D-04 also for a subtask `t`).
- A **task descendant** is copied iff its state is `PENDING` or `UNKNOWN`, at any depth, regardless of intermediate ancestors' states (D-01); it becomes `[>]` in the original.
- A **note** is copied iff its parent entry is copied (recursively), so notes under done/cancelled subtasks are not (D-02). Original notes are untouched.
- Copy order = document order. Opaque and `MalformedEntry` lines are never copied (they are outside the hierarchy, Phase 2 D-10).
- **Copy indentation:** a copied node hangs from its nearest copied ancestor: `copyDepth(node) = copyDepth(nearestCopiedAncestor) + 1`, root = 0 (D-01 "no orphan levels"). Make the indent string a deterministic function of the **original block only**: `unitKindOf(node.indent) * copyDepth` (tab if the node's own original indent starts with a tab, else 4 spaces). Do **not** use the file's current dominant unit here: D-03 compares the copy to "what migrate would have inserted from the original", and a dominant unit that drifted after migrating (user edits in nvim) would make an untouched copy look modified. (Discretion; the property that matters is determinism from the original block.)
- **Original side:** `ReplaceStateChar` ` `/`?` -> `>` on `t` and on each copied task descendant (Phase 2 `LineOp.ReplaceStateChar`); the insertion half is one `InsertLines` block from Pattern 1 with D = `today + 1` (ADR-041; captured once at confirm time, never re-read at retry: 07 §6 "Se confirma pasada la medianoche … fecha del momento de confirmar" `[CITED: .spec/07-create-entries.md §6]`).

**Un-migrate** (task `t` with state `MIGRATED`): outcomes are `Ready(edit)` (original side reverted, copy deleted), `Ready(edit, Warning.CopyKept)` (original side reverted, copy left, ADR-087) or `Discarded` (the line part failed, D-07). Algorithm:
1. Original side: `t` and every `MIGRATED` descendant -> `[ ]` (OQ6 covers a descendant that was migrated on its own earlier).
2. `c = model.findMigrationCopy(t)` (Phase 2, strictly later day, earliest, first-level, same `rawText`) `[CITED: 02-05-PLAN.md truths]`. If `c == null`: only step 1.
3. Compute `expected = CopyBlock.from(originalBlock-as-if-pending)` (same generator as migrate, fed with the original block where copied tasks are treated as `[ ]`); compare line text (excluding eol) with the copy block (`c` + `descendantsOf(c)` entry lines) for exact equality, including "no added or removed children" and all copied tasks still `[ ]` (D-03). Equal -> add `DeleteLines` runs for the copy block (descendants may be non-contiguous; Phase 2 delete keeps opaque lines, D-07) in descending index order. Different -> keep it and attach `Warning.CopyKept`.

### Pattern 3: Replayable `Action` and `ConflictResolver` (core), D-05..D-08

The Phase 2 writers return `EditOutcome.Ready(edit)` computed against one model and carry no day/ordinal information `[CITED: 02-02-PLAN.md lines 158 and 106-114]`. For the repository to apply §3.5 on fresh content the use case should hand it an intent, not a fixed edit:

```kotlin
// Names are discretion (CONTEXT). Shapes are the recommendation.
sealed interface Action { val description: AttemptedAction }          // for "Ver qué pasó"

class InsertAction(                                                   // INS-01..04: always retried (04 §3.5)
    override val description: AttemptedAction,
    val plan: (JournalModel) -> EditOutcome,                          // recomputes position on the fresh model
) : Action

class AnchoredAction(                                                 // single-line, multi-line and compound edits
    override val description: AttemptedAction,
    val anchor: LineAnchor,                                           // where the target was and what must be unchanged
    val plan: (JournalModel, Int) -> EditOutcome,                     // re-runs the Phase 2/3 writer at the re-found index
) : Action

data class LineAnchor(
    val region: Region,            // (valid DayHeading date | null, year | null): D-05 "same date section / same region"
    val block: List<String>,       // text of target line + every line the action touches + parent's descendant block (D-07)
    val ordinal: Int,              // index among identical *target* lines of the region (D-06)
    val identicalCount: Int,       // how many identical target lines the region had when planned (D-06)
)

sealed interface Resolution {
    data class Ready(val edit: Edit, val warnings: List<Warning> = emptyList()) : Resolution
    data class Discarded(val info: DiscardInfo) : Resolution
}
data class DiscardInfo(val attempted: AttemptedAction, val lineBefore: List<String>, val lineNow: List<String>?, /* null = gone */ val reason: Reason)
object ConflictResolver { fun resolve(action: Action, fresh: JournalModel): Resolution }
```
Resolution rules: `InsertAction` -> `plan(fresh)`; `AnchoredAction` -> find the region lines equal to `block[0]`; require `count == identicalCount`, pick the `ordinal`-th (D-05/D-06); verify the following lines equal the rest of `block` exactly (D-07); then call `plan(fresh, newIndex)` so the edit and its expected content are recomputed from fresh text (no index shifting code at all); any failure -> `Discarded` with `lineBefore = anchor.block`, `lineNow` = the fresh line at the original index if it is in the same region, else `null` (OQ7). Compound migrate/un-migrate are `AnchoredAction`s whose `plan` returns the whole compound `Edit`, so they are all-or-nothing by construction (§3.5 "se validan completas antes de escribir").

**Undo (D-08):** add `EditAction(edit: Edit)` whose anchors are derived from each op's `expected` lines (Replace*/Delete*) and, for `InsertLines`, from the line above the insertion point; the repository only sees `Action`, so Phase 4's undo stack needs no repository change. If the planner prefers to leave `EditAction` to Phase 4, the repository API must still accept the `Action` interface (not `Edit`) so that the addition is non-breaking.

**Midnight and the clock:** `today` is captured when the user confirms and closed over by `plan`; retries reuse it. Inject `java.time.Clock` only in the use-case layer `[CITED: .spec/testing.md §3 'Hoy se inyecta (reloj falso)']`.

### Pattern 4: Atomic write (app/data)

```kotlin
// Seam so tests can inject failure at each step; real impl uses java.nio only.
interface FileOps {
    fun read(path: Path): ByteArray
    fun createTempAndWrite(tmp: Path, bytes: ByteArray)   // CREATE_NEW + write + force(true)
    fun atomicReplace(tmp: Path, target: Path)            // Files.move(tmp, target, ATOMIC_MOVE)
    fun deleteIfExists(path: Path): Boolean
    fun list(dir: Path): List<String>
    fun exists(path: Path): Boolean
}

class AtomicFileWriter(private val ops: FileOps) {
    fun tempFor(target: Path): Path = target.resolveSibling(".${target.fileName}.dotmark-tmp")   // 04 §3.6
    fun write(target: Path, bytes: ByteArray) {
        val tmp = tempFor(target)
        ops.deleteIfExists(tmp)                       // stale temp from a crash: remove, then CREATE_NEW
        try {
            ops.createTempAndWrite(tmp, bytes)
            ops.atomicReplace(tmp, target)            // the only step that touches the original
        } catch (t: Throwable) {
            runCatching { ops.deleteIfExists(tmp) }   // failure before/at rename: original untouched, temp removed
            throw t
        }
    }
}
```
Temp name `[VERIFIED: .spec/04-file-sync.md:61 "Nombre del temporal: **oculto**, en el mismo directorio del archivo: `.<nombre-del-archivo>.dotmark-tmp` (p. ej. `.bujo.md.dotmark-tmp`)."]`. `Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE)` replaced an existing target and removed the temp on this machine's JVM `[VERIFIED: scratch JUnit test `atomicMoveReplaces`, green]`. Behavior on Android shared storage is `[ASSUMED]` until the instrumented test passes (Pitfall 2).

### Pattern 5: Repository concurrency and state

- One `Mutex`; every public mutator (`write`, `refresh`, `setActiveFile`, orphan cleanup) takes it; internal helpers never re-lock (`Mutex` is not reentrant).
- Run the critical section in the repository's own `CoroutineScope(SupervisorJob() + ioDispatcher)` (`scope.async { mutex.withLock { … } }.await()`), so cancelling the caller (a ViewModel cleared, a widget process ending) does not abandon the pipeline between temp write and rename.
- Inject the dispatcher (`ioDispatcher`) so tests can assert reads/parses run off the caller's dispatcher (spec 04 §3.3 "El parseo se hace fuera del hilo principal").
- State: `StateFlow<RepositoryState>` (sealed: `NoFile`, `NoPermission`, `NotFound(path)`, `ReadOnlyInvalidEncoding(path)`, `Loaded(path, fingerprint, model)`) + `SharedFlow<RepositoryEvent>` (`Written(fingerprint)` = the widget/UI notification hook of 04 §3.4 step 6, `ActionDiscarded(DiscardInfo)`, `ExternalChange`) + `StateFlow<List<String>>` of `.sync-conflict` names. Publish a new `Loaded` only when the fingerprint changes.
- Fingerprint = SHA-256 of the exact bytes (`MessageDigest.getInstance("SHA-256")`); after a write store `Fingerprint.of(newBytes)` **before releasing the mutex**; observer events processed later run `refresh()` under the same mutex, read the bytes, compute the hash, find it equal and emit nothing (own-write recognition, 04 §3.7 "Las escrituras propias se reconocen por la huella").

### Pattern 6: Observer and `.sync-conflict`

```kotlin
interface ChangeWatcher { fun start(file: Path, onEvent: (name: String?, kinds: Int) -> Unit); fun stop() }
```
- Real adapter (`AndroidChangeWatcher`, the only class importing `android.os.FileObserver`): `FileObserver(listOf(dir.toFile(), file.toFile()), mask)` (the `List<File>` constructor is API 29+, minSdk is 31) with `mask = CLOSE_WRITE or MOVED_TO or MOVED_FROM or CREATE or DELETE or DELETE_SELF or MOVE_SELF`. Keep a strong reference in a field: `[CITED: developer.android.com FileObserver "If a FileObserver is garbage collected, it will stop sending events. … you must keep a reference to the FileObserver instance from some other live object."]`; the framework holds observers in a `WeakReference` `[CITED: android.googlesource.com FileObserver.java `new WeakReference<>(observer)`]`. Callbacks arrive on a dedicated "FileObserver" thread: only post to a conflated channel there, never do I/O.
- Watch the **directory** as the reliable source: Syncthing replaces by rename, which invalidates a watch on the old inode (`DELETE_SELF`: "monitoring effectively stops" `[CITED: developer.android.com DELETE_SELF]`); a directory watch reports `MOVED_TO` with the child name. Keep the file watch because the spec says "sobre el archivo y su directorio" (04 §3.7) and re-arm it after any event naming the active file.
- Filter by event name: `== activeName` -> debounced `refresh()`; a name accepted by `SyncConflictMatcher` -> recompute the conflict list; a name ending `.dotmark-tmp` (our own) or Syncthing temp names (`.syncthing.<name>.tmp`, `[CITED: docs.syncthing.net/users/syncing]`) -> ignore. Mask the event with `FileObserver.ALL_EVENTS` before comparing (inotify adds flag bits such as `IN_ISDIR`; the framework's Java code does not strip them `[CITED: FileObserver.java, no masking in ObserverThread.onEvent]`).
- Debounce (coalesce) events for ~200-300 ms [ASSUMED value, discretion] then `refresh()`; the fingerprint comparison makes duplicate or late events harmless.
- `SyncConflictMatcher` for active file `base.ext`: Syncthing renames to `"<filename>.sync-conflict-<date>-<time>-<modifiedBy>.<ext>"` `[CITED: docs.syncthing.net/users/syncing]`; observed names look like `audio_credits.sync-conflict-20260829-161614-TEQOE4Z.txt` (`<date>` = 8 digits, `<time>` = 6 digits, `<modifiedBy>` = 7-character short device ID) `[CITED: forum.syncthing.net examples via web search; format string itself not confirmed in source]`, and older versions omitted the device part. Match tolerantly: `^<Regex.escape(base)>\.sync-conflict-\d{8}-\d{6}(-[A-Za-z0-9]+)?(<Regex.escape(".ext")>)?$` (no extension -> no suffix). Never open, read, merge or delete such files (04 §3.8): only list names.

### Pattern 7: Recents and preferences (SYNC-01, D-13)

Pure ordering function `recentsAfterUse(current: List<String>, used: String): List<String> = (listOf(used) + current.filterNot { it == used }).take(5)`; removal is explicit; availability is computed by `FileOps.exists` at read time, never stored. DataStore keys: `active_file` (string) and `recent_0`..`recent_4` (strings, absent = none). Do **not** use `stringSetPreferencesKey` (unordered) or a joined string with a separator (paths may contain any character except NUL). One `DataStore` instance per file per process (a second instance on the same file throws); create it once in the future `AppContainer`. Permission state: `PermissionChecker.isAllFilesAccessGranted()` backed by `Environment.isExternalStorageManager()` `[CITED: developer.android.com/training/data-storage/manage-all-files]`, evaluated on every read/write attempt (revocation is detected by a failed check, not by a stored flag).

### Anti-Patterns to Avoid
- **Pre-computing an `Edit` in the UI layer and passing it to the repository:** it cannot be re-targeted after an external change; pass an `Action` (Pattern 3).
- **Shifting `Edit` indices by a delta for retries:** error-prone; re-plan on the fresh model at the re-found index.
- **Re-reading the clock in a retry:** crosses midnight into a different day than the user confirmed.
- **`android.*` in any class JVM tests touch:** AGP unit tests run against stub `android.jar` and throw "not mocked"; keep Android in the three adapters (`AndroidChangeWatcher`, `AndroidPermissionChecker`, DataStore context wiring). Do not turn on `unitTests.isReturnDefaultValues` to hide this.
- **Doing I/O or parsing in `FileObserver.onEvent`:** it runs on the framework's observer thread; post to a channel.
- **Locking inside nested calls:** `Mutex` deadlocks on re-entry; split public (locking) and private (non-locking) functions.
- **A write helper anywhere outside `app/data`:** ARCH-01; enforce with the architecture guard test.
- **Regenerating the file from the model** (03 §3.1): serialization is `LosslessCodec.write(document)` only.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Atomic replace | copy-then-delete, `renameTo` + retry loops | `Files.move(tmp, target, ATOMIC_MOVE)` | Typed failures; POSIX `rename` semantics; verified to replace the target on the JVM |
| Durable temp write | custom flush logic | `FileChannel.open(tmp, CREATE_NEW, WRITE)` + `force(true)` | Standard fsync of the temp before the rename |
| Fingerprint | custom hash/checksum | `MessageDigest` SHA-256 | JDK; never hand-roll hashing (ASVS V6) |
| Serialization of writes | locks, flags, queues of your own | `kotlinx.coroutines.sync.Mutex` | Verified: 20 concurrent coroutines never overlapped (`maxActive == 1`) |
| Preferences | files + parsing | DataStore `PreferenceDataStoreFactory` | Atomic, verified on JVM |
| Chronological position / weekday math | month tables | `java.time.LocalDate` + Phase 2 `SpanishDates` | Phase 2 already owns the fixed Spanish tables |
| Line splitting/joining, eol handling | `lines()`, `split("\n")`, `joinToString` | Phase 2 `LosslessCodec` + `RawLine(text, eol)` | Preserves CRLF/mixed/no-final-newline (§3.10) |
| Applying edits | in-place string surgery | Phase 2 `EditApplier.apply` (verifies expected content, all-or-nothing, returns the inverse) | Same guarantee for every action and for undo |
| Test diff for SC-02 | diff library | ~20-line "changed line indices" helper in `app/src/test` (or `testFixtures(project(":core"))`, verified to work) | Keeps the dependency set unchanged |
| Directory scanning for conflicts | recursive walk | one `Files.newDirectoryStream(dir)` on the active file's directory | Only siblings of the active file matter |

**Key insight:** correctness of this phase comes from three seams, not from clever code: re-plan on fresh content (one code path), apply through the verified `EditApplier`, and replace through one `ATOMIC_MOVE`. Everything else is filtering and bookkeeping.

## Common Pitfalls

### Pitfall 1: Spec gaps in §3.8 produce divergent but "plausible" insertions
**What goes wrong:** two executors implement "the section ends at the next heading", "reuse blank lines" and "end of year" differently (see Open Questions 2, 3, 5); tests written from the examples pass while real files (90 malformed headings, files with 2 blank lines, files ending in blank lines) diverge.
**How to avoid:** settle OQ2/OQ3/OQ5 with the user before coding; encode each decision as a named synthetic fixture test and as an ADR (D-15).
**Warning signs:** a real-fixture sweep where the inserted block lands after a malformed heading's entries, or a diff that adds two blank lines.

### Pitfall 2: Rename onto shared storage behaves differently from the JVM
**What goes wrong:** `ATOMIC_MOVE` works on a Linux temp dir but fails (or is non-atomic, or the FUSE daemon refuses the rename) on `/storage/emulated/0`. Android 11+ routes shared storage through FUSE where MediaProvider "gate[s] access to files" `[CITED: source.android.com/docs/core/storage/scoped]`; I found no source documenting rename semantics there.
**How to avoid:** the instrumented `SharedStorageRenameInstrumentedTest` on the Z Fold is the proof (D-11); the pipeline must treat any exception from the move as "original untouched, temp deleted, error visible" (04 §6 "Fallo de disco o espacio").
**Warning signs:** `AtomicMoveNotSupportedException`, `EACCES`, or a leftover `.dotmark-tmp` after a failed write.

### Pitfall 3: Single-file watch goes stale after a replacement
**What goes wrong:** the inotify watch follows the inode; after Syncthing's rename-replace it reports `DELETE_SELF` and then nothing. Relying on the file watch silently stops reloads.
**How to avoid:** directory watch is primary; re-arm the file watch after events naming the file; resume reload remains the safety net (04 §3.7).
**Warning signs:** the instrumented test passes the first replacement and misses the second.

### Pitfall 4: GC'd `FileObserver`
**What goes wrong:** an observer held only by a local variable stops delivering events `[CITED: developer.android.com FileObserver warning]`.
**How to avoid:** hold it in a repository field for the whole observing period; `stop()` calls `stopWatching()` and nulls it.

### Pitfall 5: Own writes trigger reloads (or are lost behind them)
**What goes wrong:** the tmp creation, the rename and a late event each fire `onEvent`; if reload logic compares timestamps or ignores events during a time window, either redundant reloads or missed external changes occur.
**How to avoid:** the only criterion is fingerprint equality under the mutex (Pattern 5); events for names ending `.dotmark-tmp` are dropped before they reach the debouncer.

### Pitfall 6: Cancelled caller abandons a write
**What goes wrong:** the ViewModel/widget coroutine is cancelled between temp write and rename; the temp survives and the UI never learns the outcome.
**How to avoid:** run the critical section in the repository's own scope and `await` it; cleanup in `catch`/`finally`; orphan cleanup at the next start is only the backstop (D-14).

### Pitfall 7: Window between re-read and rename
**What goes wrong:** Syncthing may replace the file after the pipeline re-read and before its rename; the rename then overwrites that newer version. The spec accepts this ("El rename deja una versión completa; la siguiente detección recarga", 04 §6) but a user's external edit is lost in that window.
**How to avoid:** keep the window tiny (re-read immediately before apply, no awaits between re-read and rename inside the critical section). A last-moment pre-rename fingerprint check would narrow it further but is not in the spec: raise it as OQ9 instead of adding it.

### Pitfall 8: AGP deletes the app after `connectedDebugAndroidTest`
**What goes wrong:** the all-files-access grant is per installed app; a Gradle `connected…` run that installs, tests and uninstalls cannot be pre-granted, so file tests skip or fail on first run.
**How to avoid:** use the install + grant + `am instrument` sequence in Validation Architecture; every file-touching instrumented test starts with `Assume.assumeTrue(Environment.isExternalStorageManager())` and uses a unique directory under shared storage that it deletes afterwards. **Never** point tests at the user's Syncthing folder (`.spec/testing.md` §6).

### Pitfall 9: Revocation cannot be tested automatically
**What goes wrong:** flipping the `MANAGE_EXTERNAL_STORAGE` app-op restarts the app process `[ASSUMED: Android kills the app when this special access changes]`, which would kill the instrumentation. Cover the logic with the `PermissionChecker` fake on the JVM and add revocation as a manual UAT step.

### Pitfall 10: Real-fixture output leaks the journal
Same rule as Phase 2 (Pitfall 5 there): real-fixture insertion/migrate sweeps report line indices and kinds only, never text, and are skipped (not failed) when `core/src/test/resources/fixtures/private/bullet-journal.md` is absent. Repository tests must use inline strings or generated data, never the private file.

### Pitfall 11: `.kotlin/` is not git-ignored
**What goes wrong:** the first Gradle run creates an untracked `.kotlin/` directory in the repo root `[VERIFIED: git status showed `?? .kotlin/` after `:app:testDebugUnitTest`]`. Add `.kotlin/` to the root `.gitignore` in the first plan; stage explicit paths only.

### Pitfall 12: `local.properties` is absent in a worktree
**What goes wrong:** the worktree has no `local.properties` (git-ignored; the main checkout has `sdk.dir=/home/tona/Android/Sdk`), so AGP tasks fail to find the SDK. **How to avoid:** `ANDROID_HOME=/home/tona/Android/Sdk` in the command (verified: `:app:testDebugUnitTest --offline` BUILD SUCCESSFUL in 13s).

### Pitfall 13: README rule is a deliverable
SYNC-03 requires the `.stignore` rule `.*.dotmark-tmp` to be documented "in the spec and the project README"; the README is currently a single line (`# dotmark`) `[VERIFIED: README.md content]`. Add the documentation task (Spanish, like the specs; the app must not show it, ADR-097).

## Code Examples

### Own-write recognition and refresh (sketch)
```kotlin
// Source: design derived from .spec/04-file-sync.md §3.4, §3.7 (this research)
private suspend fun refreshLocked() {
    val path = active ?: return
    val bytes = ops.read(path)
    val fp = Fingerprint.of(bytes)
    if (fp == lastFingerprint) return                // own write or duplicate event: nothing to do
    publishParsed(path, bytes, fp)                   // LosslessCodec.read -> JournalParser.parse -> StateFlow
    events.emit(RepositoryEvent.ExternalChange)
}
```

### Real-fixture insertion sweep (core test, skip when absent)
```kotlin
// For every D in a date range covering before-first-year, inside, after-last, 31 Dec -> 1 Jan:
// apply planInsertion; assert (a) only inserted/eol-fix lines differ (index diff, no text printed),
// (b) re-parse: inserted entry has dateOf == D, headings stay valid and the new heading sits before the first older valid heading (D-10),
// (c) EditApplier inverse restores the original bytes.
```

### Instrumented run shape (device required)
```bash
JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell appops set --uid dev.tonatiuham.dotmark MANAGE_EXTERNAL_STORAGE allow
adb shell am instrument -w -e class dev.tonatiuham.dotmark.data.SharedStorageRenameInstrumentedTest \
  dev.tonatiuham.dotmark.test/androidx.test.runner.AndroidJUnitRunner
```
`appops set --uid PACKAGE_NAME MANAGE_EXTERNAL_STORAGE allow` is the documented test command `[CITED: developer.android.com/training/data-storage/manage-all-files "Enable MANAGE_EXTERNAL_STORAGE for testing"]`; the instrumentation component `dev.tonatiuham.dotmark.test/androidx.test.runner.AndroidJUnitRunner` with target `dev.tonatiuham.dotmark` is in the built merged manifest `[VERIFIED: app/build/intermediates/merged_manifest/debugAndroidTest/mergeDebugAndroidTestManifest/AndroidManifest.xml lines 3, 10, 14: `package="dev.tonatiuham.dotmark.test"`, `android:name="androidx.test.runner.AndroidJUnitRunner"`, `android:targetPackage="dev.tonatiuham.dotmark"`]`. The command itself was not run here (no device attached in this session: `adb devices` listed none).

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `FileObserver(String path)` | `FileObserver(File)` / `FileObserver(List<File>, mask)` | API 29 (old constructors deprecated) | Use the `File`/`List<File>` constructors `[CITED: developer.android.com/reference/android/os/FileObserver]` |
| `READ/WRITE_EXTERNAL_STORAGE` | `MANAGE_EXTERNAL_STORAGE` + direct paths | Android 11 scoped storage | ADR-008 chose all-files access to get atomic rename in the Syncthing folder |
| `File.renameTo` | `Files.move(..., ATOMIC_MOVE)` (API 26+) | n/a | Typed failure reasons |
| `SharedPreferences` | DataStore | n/a | Verified to be JVM-testable |

**Deprecated/outdated:** SAF `content://` URIs as the write path (04 §3.1/ADR-008: a direct path is required for same-directory rename).

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | inotify events on `/storage/emulated/0` (FUSE) fire for rename-replacement made by another process (Syncthing) | Pattern 6, Pitfall 3 | Observer never reloads; only resume reload works. Proven or refuted by the device test and one manual Syncthing check |
| A2 | `Files.move(..., ATOMIC_MOVE)` on Android shared storage replaces an existing target atomically (works on the JVM, verified) | Pattern 4, Pitfall 2 | Every write fails on device; no fallback in the spec |
| A3 | `FileChannel.force(true)` is supported on Android FUSE files | Pattern 4 | Write fails or silently skips fsync; use `FileOutputStream.fd.sync()` if it throws |
| A4 | Debounce of ~200-300 ms is adequate for Syncthing/nvim bursts | Pattern 6 | Redundant refreshes (harmless: fingerprint-equal no-op) |
| A5 | Changing the `MANAGE_EXTERNAL_STORAGE` app-op kills the app process | Pitfall 9 | Revocation could be automated after all |
| A6 | Whitespace-only lines count as "empty" for "última línea no vacía" | Pattern 1 | Inserted line lands after a whitespace-only line instead of before it (OQ3) |
| A7 | A section ends at any line starting with `# ` or `## `, including malformed and opaque `##` headings | Pattern 1 | Entries land under a malformed heading's block (OQ2) |
| A8 | No trailing blank line is added when the new block ends at end of file; year created at end gets no trailing blank | Pattern 1 | Output differs from the user's expectation (OQ3) |
| A9 | A date with no older year heading anywhere goes after the last existing content; with an older year present, before the first year older than D | Pattern 1 | New year placed in the wrong spot (OQ5) |
| A10 | Dominant line ending tie (equal LF and CRLF counts) -> LF | Pattern 1 | New lines use the other separator (OQ4) |
| A11 | Copy indentation = original node's own unit kind x copy depth (not the file's current dominant unit) | Pattern 2 | Untouched copies look modified after the dominant unit drifts (D-03) |
| A12 | Un-migrate reverts every `[>]` descendant of the original | Pattern 2 | A subtask migrated on its own earlier is wrongly reverted (OQ6) |
| A13 | A child insertion whose parent anchor is not re-found is discarded with "Ver qué pasó" (spec only says insertions retry) | Pattern 3 | A child could be inserted under a different/changed parent |
| A14 | `lineNow` for "Ver qué pasó" = the fresh line at the original index when still in the same region, else gone | Pattern 3 | Notice shows a misleading "now" line (OQ7) |
| A15 | A symlink or pre-existing temp is handled by delete + `CREATE_NEW` | Pattern 4 | Rare shared-storage tricks could redirect the temp |

## Open Questions

1. **BLOCKING (CLAUDE.md rule 3): migrating a task already dated tomorrow.**
   - What we know: §3.8.1 point 5 says the copy goes to the same day (`[VERIFIED: .spec/03-markdown-format.md:126 "Si se migra una tarea que ya es de mañana, la copia va al mismo día (el siguiente a hoy)."]`); §3.9.1 and Phase 2 D-17/plan 02-05 define the copy as a first-level task on a **strictly later** day (`[VERIFIED: .spec/03-markdown-format.md:138 "…en un día **posterior** a d."]`).
   - What's unclear: with both rules, the copy is on the same day as the `[>]` original, so `findMigrationCopy` returns null: un-migrate would never delete that copy and VIEW-03 would treat the original as copy-less.
   - Recommendation: ask the user. Options: (a) `findMigrationCopy` also accepts a same-day match located after the original; (b) migrating a task dated tomorrow or later is not offered; (c) keep as written and accept "no copy". Until answered, implement migrate as §3.8.1 says and write a test that documents the current outcome. Link with the deferred idea "tomorrow already has an identical copy".
2. **BLOCKING: what ends the section of an existing day (INS-01).** §3.8 says it ends at "el siguiente heading `#` o `##`". Does a `MalformedDayHeading` or an opaque `## Notas` end it? Recommendation: yes, any line starting with `# ` or `## ` (textual), so a new entry never lands inside the visible block of a malformed heading. The real file has about 90 malformed headings, so this matters.
3. **BLOCKING: blank-line and EOF cases the spec does not cover (INS-02/03).** (a) 2+ blank lines above the insertion point: recommend insert right before the next heading (after all blanks), adding a leading blank only if the line above is not blank; (b) block at end of file: recommend no trailing blank; (c) whitespace-only lines count as blank; (d) empty file yields `# AAAA`, blank, `## DD.Mmm.Ddd`, entry, with LF separators and a final newline; (e) trailing blank lines at EOF are reused before a new year/day created at the end.
4. **Dominant line ending tie.** §3.10 says "separador dominante; si no hay saltos de línea, LF"; a tie is not defined. Recommend LF.
5. **Year ordering when no year is older than D.** Recommend: before the first `# AAAA` with year < D.year; if none, at the end of existing content (blank reused/added before it).
6. **Un-migrate when a descendant was migrated on its own earlier (D-04) and long chains** (CONTEXT deferred): recommend reverting all `[>]` descendants and treating this as a known limitation, or restricting reversion to descendants matching copied nodes. Needs the user if a test exposes it.
7. **"Ver qué pasó" `lineNow`:** what exactly is "como está ahora" when the line moved and changed (04 §3.5)? Recommend the same-index line within the same region, else "no longer exists". UI is Phase 4; the payload shape is Phase 3.
8. **File selection mechanism (Phase 4 but shapes the repository API).** 04 §3.1 says the user "elige un archivo `.md`" without a mechanism; SAF returns `content://` URIs, the repository needs a path (ADR-008). Not blocking Phase 3 (the repository takes a path/`Path`); flag for Phase 4 planning.
9. **Pre-rename fingerprint re-check (Pitfall 7):** not in the spec; do not add without approval.
10. **Read-size guard:** reading the whole file into memory has no cap; spec silent. Not blocking (real file 28 KB, target 10,000 lines).
11. **Device availability:** no device was attached during research (`adb devices` empty). Phase closure needs the Z Fold (D-11); the plan must contain a human checkpoint for the instrumented run, the revocation check and one real Syncthing round trip.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK (Android Studio JBR) | Gradle, Kotlin | ✓ at `/usr/local/android-studio/jbr` (not on `PATH`) | OpenJDK 25 (daemon toolchain 25 `[VERIFIED: gradle/gradle-daemon-jvm.properties toolchainVersion=25]`) | `/usr/lib/jvm/java-25-openjdk` |
| Gradle wrapper | build | ✓ | 9.6.0 (Phase 2 research) | — |
| Android SDK | `:app` unit/instrumented builds | ✓ at `/home/tona/Android/Sdk` (`platforms`, `build-tools`, `platform-tools`) | `:app:testDebugUnitTest --offline` OK | — |
| `local.properties` | AGP SDK lookup | ✗ in this worktree (✓ in `/home/tona/repos/dotmark`) | — | `ANDROID_HOME=/home/tona/Android/Sdk` env var (verified) |
| Phase 2 `core` module | everything in this phase | ✗ (planned, not executed; `settings.gradle.kts` includes only `:app`) | — | Execute Phase 2 first (CONTEXT dependency) |
| Network | first resolution of coroutines/DataStore | ✓ (resolved online in scratch) | — | `--offline` works only after one online build |
| `adb` + Z Fold 8 | instrumented tests, D-12 timing | `adb` ✓ (`platform-tools`); device ✗ not attached now | — | None; phase closure needs the device (D-11) |
| Real fixture | real-fixture sweeps | present locally per Phase 2 CONTEXT D-01 (path git-ignored); not inspected here | — | Tests skip when absent |

**Missing dependencies with no fallback:** Phase 2 `core` (blocks all `core` work), the attached Z Fold (blocks phase closure only).
**Missing dependencies with fallback:** `local.properties` (use `ANDROID_HOME`).

## Validation Architecture

Nyquist validation is enabled (`.planning/config.json` does not exist, so the key is absent and treated as enabled; the invocation also asks for it).

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 (JVM, `core` and `app/src/test`), `kotlinx-coroutines-test` 1.11.0 (`runTest`), AndroidX `AndroidJUnitRunner` for `app/src/androidTest` |
| Config file | `core/build.gradle.kts` (Phase 2), `app/build.gradle.kts` (this phase adds deps); no separate test config |
| Quick run command (core) | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test --tests '*InsertionTest*'` |
| Quick run command (app JVM) | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests '*AtomicFileWriterTest*'` (the `ANDROID_HOME` is only needed where `local.properties` is absent; `:app:testDebugUnitTest --offline` took 13 s in this worktree) |
| Full suite command | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| Device suite | `:app:installDebug :app:installDebugAndroidTest`, `adb shell appops set --uid dev.tonatiuham.dotmark MANAGE_EXTERNAL_STORAGE allow`, then `adb shell am instrument -w -e class <FQCN> dev.tonatiuham.dotmark.test/androidx.test.runner.AndroidJUnitRunner` (output must end `OK (N tests)`) |

### How the Android-side behaviors are covered locally

| Behavior | JVM (no device) | Instrumented (Z Fold) |
|----------|-----------------|------------------------|
| Atomic rename / temp naming / failure leaves original intact | `AtomicFileWriterTest` on a JUnit `TemporaryFolder` with real `NioFileOps` **and** a `FaultyFileOps` wrapper that throws (a) while writing the temp, (b) after the temp is complete but before the move, (c) in the move; assert original bytes unchanged and no `.dotmark-tmp` left | `SharedStorageRenameInstrumentedTest`: same sequence in a unique directory under shared storage (`Environment.getExternalStorageDirectory()` subfolder, deleted afterwards); asserts `ATOMIC_MOVE` replaces, temp gone, bytes equal (A2, A3) |
| Write serialization | `WriteSerializationTest`: N concurrent `write()` calls with a `FileOps` that records overlap; assert never >1 in the critical section, each write re-reads, results consistent | not needed |
| Orphan temp cleanup | `OrphanTempCleanupTest`: pre-create `.<active>.dotmark-tmp` (and an unrelated `.other.dotmark-tmp`), start repository / change active file; only the active file's temp is deleted (D-14) | optional smoke |
| Observer (file + directory, rename replacement, no reload on own write) | `ExternalChangeReloadTest` with `FakeChangeWatcher` (test emits `(name, kinds)`): event for active name -> single refresh; duplicate events -> one publish; own write followed by its events -> zero extra publishes; `.dotmark-tmp` events ignored; conflict-name events update the conflict list; debounce asserted with virtual time | `FileObserverInstrumentedTest`: real `AndroidChangeWatcher` on a unique shared-storage dir; replace the file twice via `Files.move(ATOMIC_MOVE)` from a `.syncthing.<name>.tmp` sibling; assert both replacements are observed within a timeout (Pitfall 3); assert the repository's own write causes no `ExternalChange` (A1) |
| Permission state | `PermissionChecker` fake: no permission -> `NoPermission`, revoked between calls -> detected on next call | `StoragePermissionInstrumentedTest`: `AndroidPermissionChecker` result equals `Environment.isExternalStorageManager()`; revocation is a manual UAT step (Pitfall 9) |
| Read + parse of 10,000 lines | `ReadPerformanceSmokeTest`: generous bound (e.g. 3 s, recorded as smoke only, D-12) on the JVM; also asserts reading runs on the injected IO dispatcher | `ReadPerformanceInstrumentedTest`: synthetic 10,000-line file (generated, never the private fixture), warm-up runs, median of >=5 of `read bytes + SHA-256 + LosslessCodec.read + JournalParser.parse` must be <= 100 ms (D-12) |
| ARCH-01 (no write path outside the repository) | `ArchitectureGuardTest`: scans `app/src/main/**/*.kt` (Gradle test working dir is the module dir) and fails when file-mutating APIs (`FileOutputStream`, `Files.write`, `Files.move`, `Files.delete`, `writeText`, `writeBytes`, `renameTo`, `.delete()`) appear outside `…/data/`; a twin test in `core` asserts `core/src/main` has no `java.io`/`java.nio.file` imports | — |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| INS-01 | Existing day: after last non-empty line; first of duplicates; blanks inside section; section end rule | unit + diff | `:core:test --tests '*InsertionTest*'` | ❌ Wave 0 |
| INS-02 | Missing day: chronological position, blank block, reuse blanks, malformed heading of D untouched, all months/weekdays | unit + diff | `--tests '*InsertionTest*' --tests '*InsertionHeadingFormatTest*'` | ❌ Wave 0 |
| INS-03 | Missing year, 31 Dec -> 1 Jan, empty file, no `# AAAA`, undated top kept | unit + diff | `--tests '*InsertionYearTest*'` | ❌ Wave 0 |
| INS-04 | Child after last descendant, unit tab/4 spaces/none, EOL dominant, no-final-newline, newline in text | unit + diff | `--tests '*ChildInsertionTest*' --tests '*InsertionEolTest*'` | ❌ Wave 0 |
| INS-01..04 / SC-02 | Real fixture: every D over a date range, only inserted lines differ, new heading before first older valid heading, inverse restores bytes, fuzz round trip | sweep (skip if absent) + fuzz | `--tests '*InsertionRealFixtureTest*' --tests '*InsertionFuzzTest*'` | ❌ Wave 0 |
| INS-05 | Migrate copy set (D-01/D-02), copy indentation, `[>]` on original + pending/unknown subtasks, copy under tomorrow, subtask alone (D-04), all-or-nothing | unit + diff | `--tests '*MigrateTest*'` | ❌ Wave 0 |
| INS-05 | Un-migrate: delete unmodified copy; modified copy kept + `Warning.CopyKept`; no copy; copy on later day; non-contiguous copy block | unit + diff | `--tests '*UnmigrateTest*'` | ❌ Wave 0 |
| SYNC-04 | `ConflictResolver`: insertion retried; line retried only if unchanged; shifted line re-found (D-05); duplicates ordinal/count (D-06); block changed -> discarded (D-07); compound all-or-nothing; `DiscardInfo` content | unit | `--tests '*ConflictResolverTest*'`; app-level `:app:testDebugUnitTest --tests '*ConflictPolicyRepositoryTest*'` | ❌ Wave 0 |
| SYNC-03 | Temp naming, write+move, failure injection, serialization, stale temp, orphan cleanup, README rule present | unit (JVM) + device | `:app:testDebugUnitTest --tests '*AtomicFileWriterTest*' --tests '*WriteSerializationTest*' --tests '*OrphanTempCleanupTest*'`; `grep -c 'dotmark-tmp' README.md` | ❌ Wave 0 |
| SYNC-02 | Fingerprint, off-main read, non-UTF-8 -> read-only and writes refused, 10,000 lines | unit + device | `--tests '*FileRepositoryReadTest*' --tests '*ReadPerformanceSmokeTest*'`; device `ReadPerformanceInstrumentedTest` | ❌ Wave 0 |
| SYNC-05 | Resume/open refresh, observer events, own-write no reload, replacement by rename | unit + device | `--tests '*ExternalChangeReloadTest*'`; device `FileObserverInstrumentedTest` | ❌ Wave 0 |
| SYNC-06 | Conflict-name matching (with/without extension, other files ignored, nested names), never touched | unit | `--tests '*SyncConflictMatcherTest*'` | ❌ Wave 0 |
| SYNC-01 | Active file + recents (5, order, move-to-top, drop oldest, unavailable stay), DataStore on JVM, permission state | unit + device | `--tests '*RecentsTest*' --tests '*PreferencesStoreTest*' --tests '*PermissionStateTest*'`; device `StoragePermissionInstrumentedTest` | ❌ Wave 0 |
| ARCH-01 | No write path outside the repository | unit (source scan) | `--tests '*ArchitectureGuardTest*'` | ❌ Wave 0 |
| SC-02 | Repository-level byte diff for every action type on temp-dir copies | unit | `--tests '*RepositoryDiffTest*'` | ❌ Wave 0 |

### Sampling Rate
- **Per task commit:** the class-scoped command for the code touched (seconds; `core` or `app` JVM).
- **Per wave merge:** `:core:test :app:testDebugUnitTest` (full JVM).
- **Phase gate:** full JVM suites green with the real fixture present (`skipped="0"` in `core/build/test-results/test/*.xml`), `ArchitectureGuardTest` green, **and** the instrumented suite run on the Z Fold (`OK (N tests)`, D-12 median <= 100 ms recorded), plus the manual items: permission revocation shows the error state, one real Syncthing change from the PC is reflected without intervention, `.stignore` rule in the README.

### Wave 0 Gaps
- [ ] Execute Phase 2 (`:core`, `LosslessCodec`, `JournalParser`, `Edit`, `EditApplier`, `StateEdits`, `TextNormalizer`, `findMigrationCopy`, `dominantIndentUnit`, test helpers `Docs`/`LineDiff`/`Fixtures`/`Fuzz`)
- [ ] Build wiring: `app` -> `:core` dependency, coroutines/DataStore catalog entries, manifest permission, `.kotlin/` in `.gitignore`
- [ ] `app/src/test` helpers: `FaultyFileOps`, `FakeChangeWatcher`, in-memory `PreferencesStore`, `ByteDiff` (changed line indices, redaction option)
- [ ] Synthetic insertion fixtures (inline strings in tests are fine): empty, no year, year only, duplicate headings, malformed heading of D, malformed headings between valid ones, blank gaps inside a section, 2 blanks before the next heading, trailing blanks at EOF, `TAGS:` on top, CRLF, mixed, no final newline, BOM, tab / 4-space / none indentation
- [ ] Device instrumented test classes (4) and the manual UAT list

## Security Domain

`security_enforcement` is not set to `false` anywhere (no `.planning/config.json`), so it is enabled. No network, accounts or crypto; the surface is hostile/malformed file content, file-system semantics and privacy.

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | no accounts (ADR-006) |
| V3 Session Management | no | — |
| V4 Access Control | partial | all-files-access state checked before every read/write (`PermissionChecker`); writes only through the repository (ARCH-01 guard test) |
| V5 Input Validation | yes | D-12/D-14/D-16: one normalizer, line breaks -> space, re-parse validation of every inserted line; filenames from `FileObserver` are matched with `Regex.escape`d patterns and never used to open files |
| V6 Cryptography | partial | SHA-256 via `MessageDigest` for the fingerprint (integrity/change detection, not secrecy); never hand-rolled |
| V8 Data Protection | yes | journal content is personal: never logged (no `Log.*` of lines or `DiscardInfo` text), private fixture never printed or committed (ADR-079) |
| V12 Files and Resources | yes | temp in the same directory, `CREATE_NEW` after deleting a stale temp, delete on every failure path, only the active file's temp is ever deleted (D-14), `.sync-conflict` files are listed only, tests never touch the real Syncthing file |

### Known Threat Patterns for this stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Newline/structure injection through entry text | Tampering | Normalizer + D-14 re-parse check in the creation path |
| Partial write / crash leaves a truncated journal | Tampering / DoS | write temp, `force`, `ATOMIC_MOVE`; failure before the move leaves the original; orphan cleanup at start |
| Stale edit applied to a changed file | Tampering | re-read + `ConflictResolver` + `EditApplier` expected-content verification |
| Overwrite of a newer external version in the re-read -> rename window | Tampering (data loss) | window kept minimal; residual risk accepted by spec 04 §6 (OQ9) |
| Pre-existing / planted temp file or symlink | Tampering | delete stale temp then `CREATE_NEW`; shared storage generally has no symlinks [ASSUMED] |
| Writing a non-UTF-8 file after lossy decode | Tampering | `ParseResult.ReadOnly` has no edit path; repository returns `Rejected(ReadOnly)` |
| Deleting the wrong temp or user file during cleanup | Tampering | exact name `.<active-name>.dotmark-tmp` in the active directory only (D-14) |
| Private journal leaked through logs or test output | Information disclosure | redacted diff helpers, no content logging, `fixtures/private/` ignored |
| Huge file chosen by mistake exhausts memory | DoS | not specified (OQ10); do not add a limit without approval |

## Sources

### Primary (HIGH confidence)
- `.spec/03-markdown-format.md` (read in full: §3.8, §3.8.1, §3.9.1, §3.10, §3.12.3, §3.12.5, §3.12.7, §6), `.spec/04-file-sync.md` (read in full), `.spec/testing.md` (read in full), `.spec/02-architecture.md` (read in full), `.spec/06-task-actions.md` (read in full), `.spec/07-create-entries.md` (read in full), `.spec/15-settings.md` (recents rows), `.spec/decisions.md` ADR-008/009/021/038-043/062/070-073/082/086/087/089/097/100/107
- `.planning/phases/03-insertion-and-atomic-file-i-o/03-CONTEXT.md`, `.planning/REQUIREMENTS.md` (INS/SYNC/ARCH/SC lines), `.planning/ROADMAP.md` (Phase 3), `.planning/STATE.md`, `.planning/PROJECT.md` (Pending Spec Corrections)
- Phase 2: `02-CONTEXT.md`, `02-RESEARCH.md`, `02-PATTERNS.md`, `02-01..02-09-PLAN.md` (planned type names and APIs; planned, not existing)
- Repo files read: `app/build.gradle.kts`, `gradle/libs.versions.toml`, `settings.gradle.kts`, `build.gradle.kts`, `AndroidManifest.xml`, `.gitignore`, `README.md`, `gradle/gradle-daemon-jvm.properties`
- [FileObserver reference](https://developer.android.com/reference/android/os/FileObserver) (constants, GC warning, `File`/`List<File>` constructors, API 29)
- [FileObserver.java source](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/os/FileObserver.java) (weak references, observer thread, single mask)
- [Manage all files on a storage device](https://developer.android.com/training/data-storage/manage-all-files) (permission, `isExternalStorageManager()`, test command)
- [Syncthing: Understanding Synchronization](https://docs.syncthing.net/users/syncing.html) (conflict file pattern, temp names)
- Scratch builds in `/tmp/p3scratch` (copy of the build files; no repo files changed): coroutines 1.11.0 + DataStore 1.3.0 + `ATOMIC_MOVE` + `Mutex` JVM tests (3/3 green), `:app` depending on a `kotlin("jvm")` `:core` with `java-test-fixtures` consumed via `testFixtures(project(":core"))` (BUILD SUCCESSFUL, `CoreLinkTest` green), `:app:assembleDebugAndroidTest`; in the worktree `:app:testDebugUnitTest --offline` and `:app:assembleDebugAndroidTest --offline` green
- Maven metadata: `repo1.maven.org` (coroutines-core/test 1.11.0, module metadata requires `kotlin-stdlib` 2.2.20), `dl.google.com/android/maven2` (datastore-preferences 1.3.0)

### Secondary (MEDIUM confidence)
- [Scoped storage (source.android.com)](https://source.android.com/docs/core/storage/scoped) (FUSE gating by MediaProvider; nothing on rename semantics)
- Web search results on Syncthing conflict file name examples (forum posts) for the 7-character device suffix

### Tertiary (LOW confidence)
- Search results on FUSE and inotify: the libfuse wiki statement that FUSE fsnotify support is limited is generic and not Android-specific (not relied on; A1 is `[ASSUMED]` and device-tested)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH, resolved and executed in scratch builds; versions read from registries
- Architecture (core insertion/migrate/action, repository pipeline): HIGH for the design (derived from the specs and Phase 2 plans) and MEDIUM for the three spec-gap readings (OQ2, OQ3, OQ5), which need user confirmation
- Pitfalls: HIGH for build/test/concurrency pitfalls (verified or documented), MEDIUM for Android runtime pitfalls (FUSE rename and inotify), proven only by the device tests

**Research date:** 2026-12-04
**Valid until:** 2026-12-31 for the build recipe and library versions; Phase 2 type names are valid until Phase 2 executes (re-check against the real code before planning if execution diverges); Android runtime assumptions are valid until the device tests run

## Resolved Open Questions (user decisions, 2026-12-04)

Answered by the user during `/gsd-plan-phase 3`, after research. These are binding for planning; the corresponding `.spec/` text and `.spec/decisions.md` entries must be updated when implemented (CLAUDE.md rule 5).

- **OQ1 → option (a): same-day migration copy is accepted.** When migrating a task already dated tomorrow (or later), the copy goes to that same day (§3.8.1 point 5, unchanged). `findMigrationCopy` must ALSO accept a matching copy located on the **same day, after the original** (not only a strictly later day). This amends `.spec/03-markdown-format.md` §3.9.1 ("en un día posterior a d") and Phase 2 decision D-17 / plan 02-05. Phase 2 is planned but not executed: Phase 3 must carry this amendment (adjust `findMigrationCopy` in `core` + tests + spec text), not leave un-migrate copy-less.
- **OQ2 → any textual `# ` or `## ` line ends a day's section** (INS-01), including `MalformedDayHeading` and opaque headings like `## Notas`. A new entry never lands inside the block of a malformed/opaque heading.
- **OQ3 → recommendation (a)–(e) adopted as written:** (a) with 2+ blank lines above the insertion point, insert right before the next heading (after all blanks), adding a leading blank only if the line above is not blank; (b) a block at end of file gets no trailing blank; (c) whitespace-only lines count as blank; (d) empty file yields `# AAAA`, blank, `## DD.Mmm.Ddd`, entry, LF separators and a final newline; (e) trailing blank lines at EOF are reused before a new year/day created at the end.
- **OQ4 → dominant line-ending tie resolves to LF.**
- **OQ5 → a new year with no older existing year goes at the end of existing content** (reusing/adding the blank line before it); otherwise before the first `# AAAA` with year < D.year.
- **OQ6, OQ7, OQ9, OQ10 remain open and non-blocking:** do not implement behavior beyond the spec for them (no pre-rename fingerprint re-check, no read-size cap); where a test exposes OQ6/OQ7, surface it rather than invent.
- **OQ8** is deferred to Phase 4 (repository API takes a path).
- **OQ11:** plans must include a human checkpoint for the Z Fold instrumented run (observer, shared-storage rename, permission state, 10,000-line timing, one real Syncthing round trip).
