# Phase 3: Insertion and Atomic File I/O - Pattern Map

**Mapped:** 2026-12-04
**Files analyzed:** ~45 (grouped; 5 modified, rest new)
**Analogs found:** 9 / ~45 (build/config/test-scaffold from real tracked files; core and data code from Phase 2 PLANNED files)

All analog paths below were verified git-tracked (`git ls-files`). Phase 2 source files are **planned, NOT existing**: the Kotlin code in `core/` does not exist until Phase 2 executes. They are cited as `02-0N-PLAN.md` (in `.planning/phases/02-parser-and-writer/`). Executors must re-check real type names after Phase 2 executes. No excerpt comes from `fixtures/private/`.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `gradle/libs.versions.toml` (modify) | config | n/a | itself, `[libraries]` lines | exact |
| `app/build.gradle.kts` (modify) | config | n/a | itself, `dependencies {}` | exact |
| `app/src/main/AndroidManifest.xml` (modify) | config | n/a | itself (`xmlns:tools` already declared) | exact |
| `.gitignore` (modify, add `.kotlin/`) | config | n/a | itself, "Real fixture" comment block | exact |
| `README.md` (modify, `.stignore` rule for `.dotmark-tmp`) | docs | n/a | existing README | doc-only |
| `core/.../insertion/*` (LineEnding, SectionFinder, InsertionPlanner, NewEntry) | service | transform | `02-06-PLAN.md` `writer/EntryEdits.kt` + `02-04/02-05` model queries (planned) | role-match (planned) |
| `core/.../model/MigrationCopy.kt` (modify: same-day copy, OQ1) | model | transform | itself in `02-05-PLAN.md` (planned) | exact (planned) |
| `core/.../migrate/*` (CopySet, CopyBlock, Migrate, Unmigrate, Warning) | service | transform | `02-06-PLAN.md` `StateEdits.kt` (planned) | role-match (planned) |
| `core/.../action/*` (Action, LineAnchor, ConflictResolver, DiscardInfo, EditAction) | service | transform | `02-02-PLAN.md` `Edit`/`EditApplier`/`EditOutcome` (planned) | partial (planned) |
| `core/src/test/.../Insertion*Test`, `Migrate*Test`, `Unmigrate*Test`, `ConflictResolverTest` | test | transform | `02-02-PLAN.md` `EditInverseTest` + `LineDiff` + `Docs` (planned); real: `ExampleUnitTest.kt` | role-match |
| `core/src/test/.../InsertionRealFixtureTest` | test | file-I/O | `02-02-PLAN.md` `realFixtureFirstPendingTaskToggle` + `RealFixtureSweepTest` (planned) | exact (planned) |
| `app/.../data/FileRepository.kt`, `RepositoryState.kt` | repository | request-response + event-driven | none in repo | no analog |
| `app/.../data/FileOps.kt`, `AtomicFileWriter.kt`, `Fingerprint.kt` | service | file-I/O | none (RESEARCH Pattern 4 is the source) | no analog |
| `app/.../data/ChangeWatcher.kt`, `AndroidChangeWatcher.kt` | adapter | event-driven | none (RESEARCH Pattern 6) | no analog |
| `app/.../data/PermissionChecker.kt`, `PreferencesStore.kt`, `Recents.kt`, `SyncConflictMatcher.kt` | service/utility | CRUD / transform | none (RESEARCH Patterns 6, 7) | no analog |
| `app/src/test/.../data/*Test.kt` (JVM) | test | file-I/O | `app/src/test/java/dev/tonatiuham/dotmark/ExampleUnitTest.kt` | partial (JUnit 4 style) |
| `app/src/androidTest/.../data/*InstrumentedTest.kt` | test | file-I/O, event-driven | `app/src/androidTest/java/dev/tonatiuham/dotmark/ExampleInstrumentedTest.kt` | role-match |
| `app/src/test/.../ArchitectureGuardTest.kt` | test | file-I/O (source scan) | none | no analog |

## Pattern Assignments

### `gradle/libs.versions.toml` (config, modify)

**Analog:** itself, `[libraries]` block. Keep the `name = { group, name, version }` form; there is no `[versions]` entry for these, RESEARCH pins literals (acceptable, `junit` uses `version.ref`; either is fine, prefer adding `[versions]` refs to match the file).
```toml
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version.ref = "junitVersion" }
```
Add: `kotlinx-coroutines-core` / `kotlinx-coroutines-test` 1.11.0, `androidx-datastore-preferences` 1.3.0 (RESEARCH "Installation").

### `app/build.gradle.kts` (config, modify)

**Analog:** itself, lines 41-58, `libs.*` aliases only, no literals.
```kotlin
dependencies {
    implementation(platform(libs.androidx.compose.bom))
    ...
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
```
Add `implementation(project(":core"))`, `implementation(libs.kotlinx.coroutines.core)`, `implementation(libs.androidx.datastore.preferences)`, `testImplementation(libs.kotlinx.coroutines.test)`. Requires Phase 2's `include(":core")` in `settings.gradle.kts`. `compileOptions` is already VERSION_11 (lines 29-32); `testInstrumentationRunner` already set (line 17). Do not declare `repositories {}` (`FAIL_ON_PROJECT_REPOS`, `settings.gradle.kts`).

### `app/src/main/AndroidManifest.xml` (config, modify)

**Analog:** itself. `xmlns:tools` is already declared on `<manifest>` (line 3); add before `<application>`:
```xml
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" tools:ignore="ScopedStorage" />
```

---

### `core/.../model/MigrationCopy.kt` (model, transform) , OQ1 amendment

**Analog (planned, not existing):** `02-05-PLAN.md` line 177, `fun JournalModel.findMigrationCopy(index: Int): Int?`. Current planned rule: first-level Task, dated, `date > original's date`, same `rawText`, smallest date, ties by smallest index.
**Change to carry (OQ1 option a):** also accept a first-level, same-`rawText` task on the **same date with index > original index**. Keep the "earliest date, then smallest index" ordering. Update `MigrationCopyTest` (planned in 02-05, `core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt`) and `.spec/03-markdown-format.md` §3.9.1. Still computed on every call, never stored (ADR-086).

---

### `core/.../insertion/*` (service, transform)

**Analog (planned):** `02-06-PLAN.md` / `02-07-PLAN.md` `writer/EntryEdits.kt` and `TextNormalizer` (create task/note, D-14 re-parse), returning `EditOutcome`. Model queries from `02-04`/`02-05`: `kindAt`, `dateOf`, `yearOf`, `parentOf`, `descendantsOf`, `dominantIndentUnit`; `SpanishDates.formatDayHeading` (`02-03`, `core/.../dates/SpanishDates.kt`).

**Type contracts to build on (02-02-PLAN.md lines 106-114, planned):**
```kotlin
sealed interface LineOp { val index: Int; fun inverse(): LineOp }
// ReplaceStateChar(index, expected: RawLine, offset, from, to)
// ReplaceLine(index, expected: RawLine, replacement: RawLine)
// InsertLines(index, lines: List<RawLine>)      // inverse = DeleteLines
// DeleteLines(index, expected: List<RawLine>)   // one contiguous run
data class Edit(val ops: List<LineOp>) { fun inverse(): Edit = Edit(ops.asReversed().map { it.inverse() }) }
object EditApplier { fun apply(document: Document, edit: Edit): ApplyResult }  // Applied(document, inverse) | Rejected(error)
```
Insertion returns `Edit` with `InsertLines` (plus a `ReplaceLine` of the last line to add its eol when the file lacks a final newline, §3.10). Compound edits order ops so that later ops' indices are valid in the working list (EditApplier applies ops sequentially on a working list; delete in descending index order, 02-RESEARCH Pitfall 7). Algorithm and resolved decisions: 03-RESEARCH Pattern 1 plus "Resolved Open Questions" (OQ2 any `# `/`## ` line ends a section; OQ3 a-e blanks; OQ4 LF tie; OQ5 new year at end of content if no older year). Use `IndentUnit.prefix` (`02-05-PLAN.md` line 146: `TAB("\t")`, `FOUR_SPACES("    ")`).
**Validation pattern:** apply, re-parse result with `JournalParser`, assert intended kind/state/text/tags/`dateOf`/`parentOf` (Phase 2 D-14), else `EditOutcome.Rejected(RejectReason...)`.

---

### `core/.../migrate/*` (service, transform)

**Analog (planned):** `02-06-PLAN.md` line 106, `object StateEdits { fun tapCircle(model: JournalModel, index: Int): EditOutcome ... }`; same shape: pure object, takes `(model, index)`, returns `EditOutcome`, uses `ReplaceStateChar` for `[ ]`/`?` -> `>` and `>` -> ` `. Parent-drag descendant collection follows `descendantsOf` (D-09 of Phase 2). Copy block generation: deterministic from the original block only (03-RESEARCH Pattern 2: `unitKindOf(node.indent) * copyDepth`). Un-migrate: `findMigrationCopy(i)` then block equality (D-03), `DeleteLines` runs in descending index order.

---

### `core/.../action/*` (service, transform)

**Analog (planned):** `02-02-PLAN.md` `EditOutcome` / `RejectReason` / `ApplyResult` (line 114 above). Use the same sealed-result style:
```kotlin
sealed interface Resolution { Ready(edit, warnings); Discarded(info: DiscardInfo) }
```
Source for shapes: 03-RESEARCH Pattern 3 (`InsertAction`, `AnchoredAction`, `LineAnchor`, `ConflictResolver.resolve`). The resolver re-plans via the Phase 2 writers at the re-found index; do not shift indices. No existing code to copy.

---

### Core tests (test)

**Analogs (planned):** `testsupport/Docs.kt`, `LineDiff.kt`, `Fixtures.kt`, `Fuzz.kt` in `core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/` (02-01, 02-02).
```kotlin
// 02-02-PLAN.md line 118
LineDiff.expect(before).replace(index, text) / .delete(range) / .lines()
LineDiff.assertLines(expected, actual, redact = true)   // redact for real fixture: indices only
LineDiff.assertInverseRestores(before, edit)
// 02-01-PLAN.md line 176
Fixtures.synthetic("name.md"): ByteArray ; Fixtures.private("bullet-journal.md"): ByteArray?  // null when absent
```
Real-fixture tests: `Assume.assumeTrue(Fixtures.private(...) != null)`, `redact = true`, never print line text (02-02 task `realFixtureFirstPendingTaskToggle`, line 122). Real JUnit 4 style: `app/src/test/java/dev/tonatiuham/dotmark/ExampleUnitTest.kt` (`org.junit.Test`, `org.junit.Assert.*`, plain class). Packages extend `dev.tonatiuham.dotmark.core`. For `app` tests needing these helpers, either write a ~20-line `ByteDiff` in `app/src/test` (RESEARCH recommendation) or use `testFixtures(project(":core"))`.

---

### `app/.../data/*` JVM-testable repository code (repository, file-I/O)

**No analog in the repo** (`app/` is the Android template; `app/src/main/java/dev/tonatiuham/dotmark/` holds only `MainActivity.kt` and `ui/theme/`). Package: `dev.tonatiuham.dotmark.data` (namespace verified in `app/build.gradle.kts` line 6). Use 03-RESEARCH patterns directly:
- `AtomicFileWriter` + `FileOps`: Pattern 4 (temp `.<name>.dotmark-tmp`, `CREATE_NEW`, `force(true)`, `Files.move(..., ATOMIC_MOVE)`, delete tmp on failure).
- `FileRepository`: Pattern 5 (`Mutex` in repo-owned scope, `StateFlow<RepositoryState>`, `SharedFlow<RepositoryEvent>`, SHA-256 stored before releasing the mutex, injected dispatcher, accepts `Action` not `Edit`).
- `ChangeWatcher`/`AndroidChangeWatcher`: Pattern 6 (directory + file `FileObserver(List<File>, mask)`, strong reference, post to channel only, debounce, `ALL_EVENTS` masking). Only this file and `AndroidPermissionChecker` and DataStore wiring may import `android.*`.
- `SyncConflictMatcher`, `Recents`, `PreferencesStore`: Patterns 6, 7 (`recentsAfterUse`, `recent_0..recent_4` keys).
Serialization through `LosslessCodec.write(document)` only (never regenerate from the model).

### `app/src/test/.../data/*Test.kt` (test)

**Analog:** `ExampleUnitTest.kt` for JUnit 4 conventions only. Use `org.junit.rules.TemporaryFolder`, `kotlinx.coroutines.test.runTest`, helpers `FaultyFileOps`, `FakeChangeWatcher`, in-memory `PreferencesStore` (03-RESEARCH validation table lines 572-582 specify each test class and its assertions).

### `app/src/androidTest/.../data/*InstrumentedTest.kt` (test)

**Analog:** `app/src/androidTest/java/dev/tonatiuham/dotmark/ExampleInstrumentedTest.kt` (full file):
```kotlin
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("dev.tonatiuham.dotmark", appContext.packageName)
    }
}
```
Imports: `androidx.test.platform.app.InstrumentationRegistry`, `androidx.test.ext.junit.runners.AndroidJUnit4`, `org.junit.Test`, `org.junit.runner.RunWith`. Device run command per 03-RESEARCH line 570 (`adb shell am instrument -w -e class <FQCN> dev.tonatiuham.dotmark.test/androidx.test.runner.AndroidJUnitRunner`). Use unique subdirectory under shared storage and delete afterwards; never touch `~/documents/notas/bullet-journal.md`.

## Shared Patterns

### Central version catalog and repositories
All versions via `gradle/libs.versions.toml` `libs.*`; repositories only in `settings.gradle.kts` (`FAIL_ON_PROJECT_REPOS`, `google()` + `mavenCentral()`).

### Git hygiene
`.gitignore` already has `**/fixtures/private/` (ADR-079). It lacks `.kotlin/` (add, per RESEARCH Wave 0). Stage explicit paths only.

### Privacy in tests and logs
Real-fixture assertions report indices only (`redact = true`); never log lines or `DiscardInfo` text; never read/write the user's live file.

### Result style (core)
Writers return a sealed outcome (`EditOutcome` / `ApplyResult` / `Resolution`), never throw for expected rejection; all-or-nothing through `EditApplier` (02-02-PLAN.md line 114).

### ARCH-01 guard
File-mutating APIs only under `app/.../data/`; `core/src/main` has no `java.io` / `java.nio.file` imports.

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| `FileRepository.kt`, `RepositoryState.kt` | repository | request-response, event-driven | `app/` has no data layer yet |
| `FileOps.kt`, `AtomicFileWriter.kt`, `Fingerprint.kt` | service | file-I/O | no file I/O code exists |
| `ChangeWatcher.kt`, `AndroidChangeWatcher.kt` | adapter | event-driven | no observers exist |
| `PermissionChecker.kt`, `PreferencesStore.kt`, `Recents.kt`, `SyncConflictMatcher.kt` | service | CRUD / transform | none |
| `ArchitectureGuardTest.kt` | test | source scan | none |

Planner: use 03-RESEARCH Patterns 4-7 and its validation table for these.

## Metadata

**Analog search scope:** all git-tracked files (`git ls-files`): `app/`, Gradle files, `.planning/phases/02-parser-and-writer/*-PLAN.md`
**Files scanned:** ~60 tracked; read in full: `app/build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml`, `libs.versions.toml`, `ExampleInstrumentedTest.kt`, `02-PATTERNS.md`; targeted reads of Phase 2 plans 02, 05
**Pattern extraction date:** 2026-12-04
