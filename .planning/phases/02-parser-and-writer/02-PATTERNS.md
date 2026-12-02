# Phase 2: Parser and Writer - Pattern Map

**Mapped:** 2026-12-02
**Files analyzed:** 22 (4 modified, 18 new)
**Analogs found:** 8 / 22 (build, config and test-scaffold files only; all Kotlin source in `core` has no analog)

All analog paths below were checked as git-tracked source. No content from `core/src/test/resources/fixtures/private/` was read or quoted.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `settings.gradle.kts` (modify) | config | n/a | itself (`include(":app")`) | exact |
| `gradle/libs.versions.toml` (modify) | config | n/a | itself (`kotlin-compose` plugin alias) | exact |
| `build.gradle.kts` (root, modify) | config | n/a | itself (`apply false` aliases) | exact |
| `core/build.gradle.kts` (new) | config | n/a | `app/build.gradle.kts` | role-match |
| `core/.gitignore` (new) | config | n/a | `app/.gitignore` | exact |
| `.gitattributes` (new) | config | n/a | none | no analog |
| `core/src/main/kotlin/.../model/*` (RawLine, Document, Line kinds, TaskState, Tag, JournalModel) | model | transform | none | no analog |
| `.../parse/*` (decode, splitLines, LineClassifier, HeadingParser, TagScanner, Hierarchy) | service | transform, file-I/O (bytes) | none | no analog |
| `.../dates/SpanishDates.kt` | utility | transform | none | no analog |
| `.../edit/*` (LineOp, Edit, apply, inverse, EditError) | model/service | transform | none | no analog |
| `.../writer/*` (StateEdits, EntryEdits, FixEdits, TextNormalizer) | service | transform | none | no analog |
| `core/src/test/kotlin/.../*Test.kt` (parser, writer, round-trip, fuzz, sweep) | test | transform | `app/src/test/java/dev/tonatiuham/dotmark/ExampleUnitTest.kt` | partial (JUnit 4 only) |
| `core/src/test/kotlin/.../testsupport/*` (Fixtures, diff helper, fuzz generator) | test utility | file-I/O | none | no analog |
| `core/src/test/resources/fixtures/*.md` (synthetic) | fixture | n/a | none | no analog |
| `.spec/decisions.md`, `.spec/03-markdown-format.md`, `.spec/testing.md` (modify) | docs | n/a | existing ADR entries | doc-only |

## Pattern Assignments

### `settings.gradle.kts` (config)

**Analog:** itself, last line. Add `include(":core")` directly after `include(":app")`.
```kotlin
rootProject.name = "dotmark"
include(":app")
```
Constraint: `repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)` means `core/build.gradle.kts` must NOT declare `repositories {}`. `google()` and `mavenCentral()` are already central.

### `gradle/libs.versions.toml` (config)

**Analog:** `[plugins]` block (final lines). Reuse the `kotlin` version ref. Add one line:
```toml
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
```
`junit = { group = "junit", name = "junit", version.ref = "junit" }` (libraries) already exists; reuse it, add nothing else.

### `build.gradle.kts` root (config)

**Analog:** itself. Add the alias beside the existing ones.
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
}
```

### `core/build.gradle.kts` (config)

**Analog:** `app/build.gradle.kts` (lines 1-4 plugins via `alias(libs...)`, `compileOptions` VERSION_11, `testImplementation(libs.junit)`).
```kotlin
// app/build.gradle.kts
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
...
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
...
    testImplementation(libs.junit)
```
Target for `core` (RESEARCH Installation block, verified in scratch): `alias(libs.plugins.kotlin.jvm)`, `java { source/targetCompatibility = VERSION_11 }` AND `kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } }` (mandatory: JDK 25 vs Kotlin 2.2.10 cap), `dependencies { testImplementation(libs.junit) }`. No `jvmToolchain`. Differences from `app`: no `android {}` block, no namespace, no compose.

### `core/.gitignore` (config)

**Analog:** `app/.gitignore`, whose first line is `/build`. Copy that single line (root `.gitignore` only ignores `/build` anchored to root, so `core/build` is not covered).

### Test files (test)

**Analog:** `app/src/test/java/dev/tonatiuham/dotmark/ExampleUnitTest.kt`. Only convention to copy: JUnit 4 style (`org.junit.Test`, `org.junit.Assert.*`, `@Test fun name()` on a plain class). Package root for `core` should extend `dev.tonatiuham.dotmark` (e.g. `dev.tonatiuham.dotmark.core`). Add for real-fixture tests `org.junit.Assume.assumeTrue` (skip, not fail, when absent; D-01). Use RESEARCH "Skip-when-absent" and "Diff-assert helper" snippets (RESEARCH lines 392-425) as the pattern source, since the codebase has none. Real-fixture tests must report line indices and kinds only, never line text.

## Shared Patterns

### Central version catalog
All plugin and library versions come from `gradle/libs.versions.toml` via `libs.*` aliases; never hard-code versions in a module build file.

### Repositories
Declared only in `settings.gradle.kts`; modules must not declare them (FAIL_ON_PROJECT_REPOS).

### Git hygiene
`.gitignore` already contains `**/fixtures/private/` and is committed (RESEARCH Pitfall 11 contradicts CONTEXT D-02: verify with `git check-ignore -v core/src/test/resources/fixtures/private/bullet-journal.md` rather than assuming a pending commit). Stage explicit paths only; never `git add -A`. There is no `.gitattributes` in the repo, so the new one (`core/src/test/resources/fixtures/** -text`) has no analog.

### Environment
Gradle needs `JAVA_HOME=/usr/local/android-studio/jbr`. First `:core:test` run needs network.

## No Analog Found

The repo contains only the Android template (`MainActivity.kt`, Compose theme files, one example test). There is no domain, parsing, model or sealed-type code to copy from. Planner should use RESEARCH.md patterns directly:

| File group | Role | Data Flow | Source for pattern |
|---|---|---|---|
| `model/*` (RawLine, Document, sealed line kinds) | model | transform | RESEARCH Pattern 1 and 2, `.spec/glossary.md` names |
| `parse/*` | service | transform / bytes | RESEARCH Pattern 1 (strict decode, split on `\n` only, BOM flag), Pattern 2 (single pass, hierarchy stack) |
| `dates/SpanishDates.kt` | utility | transform | RESEARCH "Fixed Spanish date tables" (no Locale, `Locale.ROOT`), D-15 numeric-month mapping |
| `edit/*` | model/service | transform | RESEARCH Pattern 3 (ops carry old+new, inverse derivable), descending-index deletes (Pitfall 7) |
| `writer/*` | service | transform | RESEARCH Pattern 4 (state table) and 5 (normalize, no-op D-13, re-parse D-14), D-07..D-10, D-16..D-18 |
| `testsupport/*`, synthetic fixtures | test utility | file-I/O | RESEARCH Pitfall 3 (printf-generated fixtures, integrity test), Pitfall 5 (redacted diff mode), seeded fuzz generator |

Note for the planner: the `Validation Architecture` section of RESEARCH (lines 486+) was not read by this mapper. Also note that RESEARCH Open Questions 1, 3, 4, 5, 6 are resolved by CONTEXT D-15..D-20, so follow CONTEXT where they differ.

## Metadata

**Analog search scope:** all git-tracked files outside `.planning/` and `.spec/` (`git ls-files`: build files, `app/` template sources and tests)
**Files scanned:** ~40 tracked files; 7 read in full
**Pattern extraction date:** 2026-12-02
