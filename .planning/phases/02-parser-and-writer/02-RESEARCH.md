# Phase 2: Parser and Writer - Research

**Researched:** 2026-12-02
**Domain:** Pure Kotlin/JVM `core` module: lossless line-based markdown parser, hierarchy/tag/date model, and a line-operation writer with recorded inverses (no UI, no file I/O)
**Confidence:** HIGH on build setup and parser/writer design (verified in a scratch copy of the repo and against the specs); MEDIUM on three spec-interpretation points; **one BLOCKING open question about the real fixture (Open Question 1)**

## Summary

This phase is almost entirely in-repo, spec-driven work; there is no third-party library to choose. The only dependency is JUnit 4.13.2, which is already in `gradle/libs.versions.toml`. The one real technical risk in the build is verified and has a fix: adding a `kotlin("jvm")` module `core` to this AGP 9.5.3 / Gradle 9.6.0 / Kotlin 2.2.10 project works, but **only if `jvmTarget` and the Java target are pinned** (JDK 25 is the Gradle JDK and Kotlin 2.2.10 caps at JVM 24, so the default build fails with "Inconsistent JVM Target Compatibility"). I reproduced the failure and the fix in a scratch copy; `:core:test`, `:app:help` and `:app:compileDebugKotlin` all pass with the fix, and a JUnit 4 `Assume` yields a *skipped* (not failed) test in the Gradle XML report.

The design that satisfies byte-exact round trip is simple: split the bytes on `\n` only (a preceding `\r` belongs to the separator), keep each line as an immutable `(text, eol)` pair plus a document-level BOM flag, and make `serialize` a plain concatenation that never consults the classification. Classification, hierarchy, tags and dates are a derived read-only layer. The writer produces `Edit`s made of the four spec operations; each operation carries both old and new content, so the inverse is derivable and `apply` can verify the expected content before touching anything.

**Critical finding from the real fixture (aggregates only, no contents printed):** of its 105 `## ` lines, only 15 are valid `## DD.Mmm.Ddd` headings. **87 use a numeric month (`## DD.MM.Ddd`)**, which the spec's wording ("forma de fecha `número.palabra.palabra`") does not clearly classify as `MalformedDayHeading` or as an opaque `##`. Either way those 87 are not `DayHeading`s, so the entries under them are dated to the last valid heading above, and the "Hay 27 problemas de formato" the user accepted in D-05 would become roughly 27 + 90. This needs the user's decision before the parser's heading classification and its tests are written (Open Question 1).

**Primary recommendation:** Add `:core` as a `kotlin("jvm")` module pinned to JVM 11 (same as `app`), JUnit 4 only, no other test libraries; model the file as immutable `(text, eol)` lines with a derived classification layer; implement edits as `Edit(ops)` where every op carries old and new content; prove correctness with fixture round trip, a fuzz round trip with a seeded generator, and an exhaustive "every action on every eligible entry of the real fixture" sweep that checks both the diff and the inverse. Resolve Open Question 1 with the user before planning the heading tasks.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- **D-01:** The real fixture now lives at `core/src/test/resources/fixtures/private/bullet-journal.md` (moved during this discussion from a wrong location under `app/src/test/resources/`; the empty `app/src/test/resources/` tree was deleted). It is byte-identical to the user's notes file. Tests that use it are skipped, not failed, when it is absent (TEST-01).
- **D-02:** `.gitignore` already has `**/fixtures/private/` (added during this discussion, **not yet committed**). The first plan must commit that `.gitignore` change and must never `git add` anything under `fixtures/private/`. The repo is public (ADR-079). — **Reversibility:** one-way — once the private journal is pushed to the public GitHub repo it cannot be unpublished.
- **D-03:** Real fixture profile (measured without printing contents): 894 lines, 28,302 bytes, LF only, no BOM, ends with a final newline, valid UTF-8, 1 `# AAAA`, 105 `## ` lines. Space-indented entries: 42 with 4 spaces, 4 with 8, **20 with 2, 7 with 1**; 24 tab-indented lines; no line mixes tabs and spaces. Dominant indentation unit is therefore 4 spaces.
- **D-04:** **ADR-043 confirmed** against the real fixture (LF, no BOM, final newline): no change to the line-ending/encoding rules. The planner should record this confirmation in `.spec/decisions.md` (ADR-043 was agent-chosen "review with the real fixture") and update `.spec/03-markdown-format.md` §3.10's "se revisará con el fixture real" line.
- **D-05:** **ADR-082 kept**: the 27 entries indented with 1 or 2 spaces are `MalformedEntry`. The user accepts seeing "Hay 27 problemas de formato" on day one. The parser corrects nothing on its own (§3.1).
- **D-06:** Migrate and un-migrate (INS-05) are **entirely in Phase 3**, as ROADMAP boundary note 1 says. Phase 2 does not implement marking `[>]` as part of migration, nor its tests; the migrate/un-migrate cases of `.spec/testing.md` §4.3 are ticked in Phase 3. PARSE-06 (deducing the original–copy relation, read-only) **stays in Phase 2**. Note: the plain "circle on a `[>]` → `[x]`" state edit (EDIT-01) is still Phase 2; only the compound migrate action moves.
- **D-07:** **Delete keeps opaque lines.** Deleting an entry removes only the lines of the entry and its descendant entries. Opaque lines (blank, `==SECCION==`, prose…) between them are never deleted. The edit may therefore be several non-contiguous `DeleteLines` with a single combined inverse.
- **D-08:** **Valid headings cut the hierarchy.** A `# AAAA` or a valid `## DD.Mmm.Ddd` ends every open parent: an indented entry right after such a heading has no parent and is treated as a first-level entry of its day (its indentation in the file is untouched). A `MalformedDayHeading` does **not** cut the hierarchy, consistent with ADR-034 (it does not change the date either). Other opaque `##` lines do not cut it.
- **D-09:** **Drag on complete/cancel reaches all descendants** (children, grandchildren, any depth) whose state is `PENDING` or `UNKNOWN` (ADR-081). `[x]`, `[>]`, `[-]`, `[/]` descendants and all notes are untouched. Reverting the parent changes only the parent (ADR-089). Delete likewise reaches all descendants.
- **D-10:** **`MalformedEntry` is outside the hierarchy:** it is neither a parent nor a child, and it does not cut the hierarchy of the entries around it (treated like an opaque line for hierarchy purposes). Deleting or completing a parent never touches a malformed line below it; the line keeps its warning until the user fixes it ("pasar a nivel superior" / "hacer subtarea de la anterior").
- **D-11:** D-07..D-10 are clarifications the user approved in this discussion. The planner must record them as new ADRs in `.spec/decisions.md` (next number after ADR-107) and add the wording to `.spec/03-markdown-format.md` §3.5 / §3.11 when the phase is implemented (CLAUDE.md rule 5).
- **D-12:** **ADR-055 applies to editing too**: one normalization function shared by create and edit. Line breaks become spaces; a leading `$NOMBRE: ` typed in the text becomes a tag (uppercased); empty or whitespace-only text is rejected (already in 06 §3.4, 08, ADR-057). Record this as an extension of ADR-055.
- **D-13:** **An edit with no real change writes nothing.** If the new text and the tags (compared case-insensitively) equal the line's current ones, the edit is a no-op and no line is rewritten. Normalization (`- [ ]texto` → `- [ ] texto`, lowercase tag → uppercase) happens only when the user really changes something.
- **D-14:** **Reject lines that would re-parse as another type.** The core validates every new or rewritten line by re-parsing it and checking it yields the intended type, state, text and tags. Example: a note whose new text starts with `[x] algo` would become a task, so the edit is rejected with a validation error (the UI shows it in a later phase). This is the "every modification is validated before writing" of EDIT-05. It overrides ADR-055's "other syntax-looking text is left as is" for this case. The same rule applies to note creation in Phase 3. Record it as a new ADR.

### Claude's Discretion
- Test tooling: JUnit 4 (already in `gradle/libs.versions.toml`) vs JUnit 5 / Kotest, assertion library, and whether to add property-based round-trip tests. Must stay JVM-only and run without an emulator.
- Internal shape of the line model (raw bytes vs decoded text + separator per line, how BOM and final-newline state are carried), as long as round trip is byte-exact.
- Shape of the edit API (target line index + expected content, compound-edit type, inverse representation) and the diff-assert helper for writer tests.
- Package names inside `core` and the Kotlin JVM target. `core` is `kotlin("jvm")` and gets added to `settings.gradle.kts`.
- How the 10,000-line performance check is set up if touched here (formally Phase 3, §4.5).

### Deferred Ideas (OUT OF SCOPE)
- Migrate / un-migrate writer cases from `.spec/testing.md` §4.3 → Phase 3 (D-06).
- Applying D-14 (reject note text that re-parses as a task) to note **creation** → Phase 3 insertion.
- Showing the validation error from D-14 to the user → Phase 4 UI.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| TEST-01 | `core` pure Kotlin/JVM module, JUnit on JVM, synthetic fixtures versioned, real fixture in `fixtures/private/` skipped when absent, fake clock, bug-first tests | Gradle recipe verified in scratch (JVM 11 pin); `Assume` skip verified; fixture hygiene (`.gitattributes -text`, generation with `printf`, integrity test); `Clock` injection note |
| PARSE-01 | Exactly one type per line, in the spec order | Classification order and scanner design; invariants test (counts sum to line count) |
| PARSE-02 | Dates, weekday and existence validation, original date, duplicates | `java.time` with fixed Spanish tables (no `Locale`); **Open Question 1 (numeric month headings)** |
| PARSE-03 | States, empty text, no-space text, notes | State table quoted from spec; one-code-point state char; Note/Task grammar edge cases |
| PARSE-04 | Indentation validity and hierarchy | Level computation; single-pass stack algorithm; D-08/D-10 boundaries |
| PARSE-05 | Tags with union inheritance | Scanner for `$NAME: ` prefixes; transitive union; ADR-085 over stale 09-tags wording |
| PARSE-06 | Original–copy relation (found / not found / chains) | Resolution: earliest later date (needed for chains per VIEW-03); Open Question 4 |
| PARSE-07 | Line endings, BOM, non-UTF-8 read-only | `(text, eol)` model, BOM flag, strict `CharsetDecoder` with REPORT, `ParseResult` sealed type |
| SC-01 | Byte-for-byte round trip, real + synthetic | Concatenation serializer; fuzz and fixture tests; split on `\n` only |
| EDIT-01 | State char edits, circle semantics | `ReplaceStateChar` with expected line; tap-circle transition table |
| EDIT-02 | Parent drag to pending children | D-09 descendants algorithm; drag set = PENDING or UNKNOWN |
| EDIT-03 | Edit, convert, delete with children | Shared normalization (D-12), no-op rule (D-13), reparse validation (D-14), non-contiguous deletes (D-07) |
| EDIT-04 | Fix malformed entry / heading | `HoistToTop`, `MakeChildOfPrevious`, heading rewrite with recomputed weekday; fixability limits (Open Questions 1 and 5) |
| EDIT-05 | Four line ops, recorded inverse, validation | `Edit` with ops carrying old and new content; derivable inverse; post-apply invariant check |
</phase_requirements>

## Project Constraints (from CLAUDE.md)

The project instructions are in Spanish; the directives, translated, are binding for the planner and executors:

1. **Read before touching:** `.spec/README.md`, `.spec/00-overview.md`, `.spec/01-design.md`, then the spec of the section being touched and the specs it links.
2. **No spec, no code.** Missing section spec → create from `.spec/_template.md` as Borrador and ask for approval. (All Phase 2 specs exist and are Aprobado.)
3. **Contradictions: stop and ask.** If a requested change contradicts a spec or the spec is ambiguous for what is being implemented, stop and ask the user. Do not pick "the most reasonable". → drives Open Questions below.
4. **Open questions block.** If implementation depends on an item listed in a spec's "Preguntas abiertas", ask first. (`03-markdown-format.md` §8 and `testing.md` §8 list none.)
5. **Update the spec when done:** change **Estado** (Borrador → Aprobado → Implementado) and last-update date; tick met acceptance criteria (`- [x]`); record new decisions in `.spec/decisions.md`; move resolved open questions into their sections. Note: `03-markdown-format.md` also covers §3.8 insertion (Phase 3), so it cannot honestly become fully "Implementado" in this phase; the planner should tick only the Phase 2 criteria and ask or note how to represent a partially implemented spec.
6. **Never invent requirements.** Anything that seems needed and is missing is proposed as an open question.
7. **File integrity is critical:** no change may alter lines other than the action's own (`03` and `04`).
8. **Development order** is in `.spec/roadmap.md`.

## Architectural Responsibility Map

`core` has no UI or I/O tier; the "tiers" here are the layers of `.spec/02-architecture.md` §4.

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Byte decoding, BOM, line splitting, serialization | `core` (parser) | — | Spec 04 §3.3 hands bytes to the parser; the repository (Phase 3) does the I/O |
| Line classification, hierarchy, tags, dates | `core` (parser/model) | — | Pure functions of the lines; spec 03 §5 "Módulo puro `core`" |
| Original–copy deduction (§3.9.1) | `core` (model query) | Use cases (Phase 4) | Read-only, derived from the file, never stored (ADR-086) |
| State edits, drag, edit, convert, delete, fix | `core` (writer) | Use cases (Phase 4) call it | Edits are computed in `core`; use cases choose which action (02 §6.2) |
| Applying an edit and its inverse | `core` (writer `apply`) | Repository (Phase 3) | Phase 3 re-reads and re-applies the same `Edit` to fresh content (04 §3.4, §3.5) |
| Text normalization (shared by edit and create) | `core` | UI composer (Phase 4) | One function shared by create and edit (D-12) |
| Conflict policy, atomic write, fingerprint | Repository (Phase 3, `app`) | — | Not in this phase (04) |
| "Today" | Injected `java.time.Clock` | — | Needed from Phase 3 (insertion, migrate); Phase 2 only needs it in test utilities |

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Kotlin (JVM) Gradle plugin `org.jetbrains.kotlin.jvm` | 2.2.10 (same `kotlin` version already in the catalog) | Compile the pure `core` module | Already the project's Kotlin version `[VERIFIED: gradle/libs.versions.toml:9 `kotlin = "2.2.10"`]`; resolved and built in a scratch copy |
| `java.time` (JDK) | JDK 11 API | `LocalDate`, `DayOfWeek`, `YearMonth`, `Clock` | No dependency; the app's minSdk is 31 so the API exists on device too `[VERIFIED: app/build.gradle.kts `minSdk = 31`]` |
| `java.nio.charset.CharsetDecoder` (JDK) | JDK 11 | Strict UTF-8 validation (`REPORT`) | `String(bytes, UTF_8)` silently replaces bad bytes with U+FFFD and would break round trip |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `junit:junit` | 4.13.2 | Unit tests, `Assume` for skipping, `Parameterized` for fixtures | Already in the catalog (`junit = "4.13.2"`) and used by `app` `[VERIFIED: gradle/libs.versions.toml:3,17; scratch build resolved it and ran 2 tests, 1 skipped]` |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| JUnit 4 | JUnit 5 / Kotest | Needs `useJUnitPlatform()` and new catalog entries; no feature the phase needs. JUnit 4 `Assume` + `Parameterized` cover skip-when-absent and per-fixture tests. Stay on JUnit 4 (already pinned, same as `app`). |
| Property-based library (jqwik, kotest-property) | Hand-rolled seeded fuzz with `kotlin.random.Random(seed)` | A library adds a dependency and a JUnit-platform requirement. A ~40-line generator that emits random token sequences (`\n`, `\r\n`, `\r`, tab, spaces, `- [`, `]`, `$A: `, `# `, `## `, emoji, BOM) and asserts `serialize(parse(x)) == x` covers SC-01 and prints the seed on failure. |
| `kotlin-test` | JUnit `Assert` | Optional nicety (`assertFailsWith`); JUnit 4.13 has `assertThrows`. Do not add. |
| Diff library (java-diff-utils) | ~20-line test helper | Tests only need "which line indices changed"; keep dependency-free (see Don't Hand-Roll for the production-code counterpart). |

**Installation (verified in a scratch copy of the repo; `JAVA_HOME=/usr/local/android-studio/jbr`):**

`gradle/libs.versions.toml` — add one alias under `[plugins]`:
```toml
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
```

Root `build.gradle.kts` — add next to the existing `apply false` aliases:
```kotlin
alias(libs.plugins.kotlin.jvm) apply false
```

`settings.gradle.kts` — add `include(":core")` after `include(":app")`. Do **not** declare repositories in the module: `settings.gradle.kts` uses `RepositoriesMode.FAIL_ON_PROJECT_REPOS` and already provides `google()` and `mavenCentral()` `[VERIFIED: settings.gradle.kts dependencyResolutionManagement block]`.

`core/build.gradle.kts` (the JVM pin is mandatory, see Pitfall 1):
```kotlin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    testImplementation(libs.junit)
}
```
JVM 11 matches `app`'s `compileOptions` (`VERSION_11`) so `app` can depend on `core` in Phase 3+ without a class-version mismatch `[VERIFIED: app/build.gradle.kts compileOptions]`. Optionally `tasks.test { testLogging { events("skipped", "failed") } }` so skipped real-fixture tests are visible in the console.

**Version verification:** no new third-party artifacts. The scratch build resolved `org.jetbrains.kotlin.jvm:2.2.10` and `junit:junit:4.13.2` from the existing repositories and ran green. **The first resolution needs network:** `--offline` failed with "Plugin [id: 'org.jetbrains.kotlin.jvm', version: '2.2.10'] was not found" until the plugin marker was downloaded once (see Environment Availability).

## Package Legitimacy Audit

No new external package is introduced. The only dependency, `junit:junit:4.13.2`, is already declared in the project's catalog and used by `app`. `gsd-tools query package-legitimacy check` supports only `npm|pypi|crates` (it returned a wrong-ecosystem false `SLOP` for a Maven group in Phase 1 research), so it is not applicable to Maven coordinates and was not run.

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| junit:junit 4.13.2 | Maven Central | pre-existing in project catalog | n/a | github.com/junit-team/junit4 | n/a (ecosystem not supported by the seam; already vetted in the project) | Approved (already in use) |
| org.jetbrains.kotlin.jvm 2.2.10 | Gradle Plugin Portal / Maven Central | same version as the project's already-used Kotlin | n/a | github.com/JetBrains/kotlin | n/a | Approved (same Kotlin version as `kotlin-compose` plugin already in use) |

**Packages removed due to [SLOP] verdict:** none
**Packages flagged as suspicious [SUS]:** none

## Architecture Patterns

### System Architecture Diagram

```
 bytes (ByteArray)                                            (Phase 3: repository supplies/accepts bytes)
        │
        ▼
 ┌───────────────────────┐   invalid UTF-8   ┌──────────────────────────┐
 │ decode (strict, REPORT)├─────────────────►│ ParseResult.ReadOnly(bytes)│  never edited, never written
 └──────────┬────────────┘                   └──────────────────────────┘
            │ valid
            ▼
 strip BOM flag ─► split on '\n' only (CR before it belongs to eol)
            │
            ▼
 Document: bom:Boolean + List<RawLine(text, eol)>      ◄── serialize() = BOM + Σ(text+eol)   (SC-01, never regenerated from the model)
            │
            ▼  derived, read-only layer (single pass, O(n))
 classify each line ──► YearHeading | DayHeading | MalformedDayHeading | Task | Note | MalformedEntry | OpaqueLine
            │              (year context threaded top→bottom; valid heading ⇒ clears parent stack, D-08)
            ▼
 JournalModel: lines[i].kind, date (nearest valid DayHeading), parent/children, tags(own)/effectiveTags,
               findMigrationCopy(i), dominantIndentUnit
            │
            ▼
 Writer (pure functions: model + target → Edit | ValidationError)
   toggle/tapCircle · cancel · uncancel · completeWithDrag · edit(normalize) · convertNoteToTask
   · delete(withDescendants) · fixMalformedEntry · fixMalformedHeading
            │  Edit = [ReplaceStateChar | ReplaceLine | InsertLines | DeleteLines], each with old+new content
            ▼
 apply(document, edit)
   1. verify expected old content at every target line (else EditMismatch, nothing changes)
   2. apply ops in order → new Document
   3. post-check: re-parse changed lines (D-14) + lines outside ops identical
   4. return AppliedEdit(newDocument, inverse = edit.inverse())    (EDIT-05 / undo basis)
```

### Recommended Project Structure
```
core/
├── build.gradle.kts
└── src/
    ├── main/kotlin/dev/tonatiuham/dotmark/core/
    │   ├── model/       # RawLine, Document, Line kinds (sealed), TaskState, Tag, IndentUnit, JournalModel
    │   ├── parse/       # decode(bytes) → ParseResult, splitLines, LineClassifier, HeadingParser, TagScanner, Hierarchy
    │   ├── dates/       # SpanishDates (fixed month/day tables, format/parse), no Locale use
    │   ├── edit/        # LineOp, Edit, apply, inverse, EditError
    │   └── writer/      # StateEdits, EntryEdits (edit/convert/delete), FixEdits, TextNormalizer
    └── test/
        ├── kotlin/dev/tonatiuham/dotmark/core/   # tests mirroring the packages + testsupport/ (fixture loader, diff helper, fuzz generator)
        └── resources/fixtures/
            ├── *.md                              # synthetic, versioned (small, one case each)
            └── private/bullet-journal.md         # real, git-ignored (exists locally)
```
The package root `dev.tonatiuham.dotmark.core` extends the app namespace `dev.tonatiuham.dotmark` `[VERIFIED: app/build.gradle.kts namespace]`. Package split is discretion (CONTEXT); the glossary's names are proposals the spec allows changing, recording any rename in `decisions.md` `[CITED: .spec/glossary.md header]`.

### Pattern 1: Lossless line model (decode strict, split on `\n` only)

**What:** Document = BOM flag + list of immutable `RawLine(text, eol)` where `eol ∈ {"", "\n", "\r\n"}`. A file ending in `\n` has no phantom empty last line; `""` has zero lines; `"a"` has one line with `eol=""`. A lone `\r` not followed by `\n` stays inside `text` (the spec only knows LF/CRLF/mixed `[CITED: .spec/03-markdown-format.md §3.10]`).
**When to use:** Always; this is the only representation that makes SC-01 hold by construction.
```kotlin
// Source: design derived from .spec/03-markdown-format.md §3.1, §3.10 (this research)
sealed interface ParseResult {
    data class Ok(val document: Document) : ParseResult
    data class ReadOnly(val bytes: ByteArray) : ParseResult // not valid UTF-8; never edited, never written
}

fun decodeStrict(bytes: ByteArray): String? = try {
    Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes)).toString()
} catch (e: CharacterCodingException) { null }

fun splitLines(text: String): List<RawLine> {
    val out = ArrayList<RawLine>()
    var start = 0
    while (start < text.length) {
        val nl = text.indexOf('\n', start)
        if (nl < 0) { out += RawLine(text.substring(start), ""); break }
        if (nl > start && text[nl - 1] == '\r') out += RawLine(text.substring(start, nl - 1), "\r\n")
        else out += RawLine(text.substring(start, nl), "\n")
        start = nl + 1
    }
    return out
}
// BOM: if text starts with '\uFEFF', record bom = true and drop that one char BEFORE splitting,
// so a first line "# 2026" still classifies as YearHeading. serialize() re-emits EF BB BF first.
fun serialize(d: Document): ByteArray =
    ((if (d.bom) "\uFEFF" else "") + d.lines.joinToString("") { it.text + it.eol }).toByteArray(Charsets.UTF_8)
```
For every valid UTF-8 input, decode→encode is the identity, so no per-line byte retention is needed `[ASSUMED: standard UTF-8 property; the fuzz and fixture round-trip tests are what prove it]`.

### Pattern 2: Classification as a single top-to-bottom pass with context

**What:** One pass threads `(currentYear: Int?, lastValidDay: LocalDate?, parentStack)`. Order per spec: `YearHeading`, `DayHeading`, `MalformedDayHeading`, `Task`, `Note`, `MalformedEntry`, `OpaqueLine` `[CITED: .spec/03-markdown-format.md §3.2]`. Use small hand-written scanners (indent prefix, `- [`, `$NAME: `) and anchored, linear patterns for headings; no nested quantifiers (no ReDoS risk on adversarial files).
**Indentation:** `level` = number of tabs if the prefix is only tabs, or `spaces / 4` if only spaces and a multiple of 4; anything else (1–3 spaces, 5+, mixes) → `MalformedEntry` `[CITED: .spec/03-markdown-format.md §3.5]`. Levels are compared as integers even when parent uses tabs and child uses spaces (real fixture mixes the two across lines `[CITED: 02-CONTEXT D-03]`) `[ASSUMED]` (A4).
**Hierarchy (stack, O(n)):**
```kotlin
// Source: spec 03 §3.5 + CONTEXT D-08, D-10
val stack = ArrayDeque<Entry>()
for (line in lines) when {
    line is YearHeading || line is DayHeading -> stack.clear()            // D-08: valid headings cut
    line is MalformedDayHeading || line is OpaqueLine || line is MalformedEntry -> Unit // do not cut, not in hierarchy (D-08, D-10)
    line is Entry -> {
        while (stack.isNotEmpty() && stack.last().level >= line.level) stack.removeLast()
        line.parent = stack.lastOrNull()
        stack.addLast(line)
    }
}
```
Descendants of an entry are the entries that follow it until an entry with `level <= target.level` or a valid heading, skipping opaque/malformed lines. They are therefore non-contiguous in line indices (D-07).

### Pattern 3: Edit = list of line ops carrying old and new content

**What:** Each op records what it expects to find and what it writes, so the inverse is derivable without the document and `apply` can verify before mutating.
```kotlin
// Source: .spec/02-architecture.md §4, §6.2; .spec/04-file-sync.md §3.4 (shape is this research's recommendation; names are the spec's)
sealed interface LineOp {
    data class ReplaceStateChar(val index: Int, val expectedLine: String, val from: Char, val to: Char) : LineOp
    data class ReplaceLine(val index: Int, val expected: RawLine, val replacement: RawLine) : LineOp
    data class InsertLines(val index: Int, val lines: List<RawLine>) : LineOp           // Phase 3 uses it; inverse of DeleteLines
    data class DeleteLines(val index: Int, val expected: List<RawLine>) : LineOp         // contiguous run
}
data class Edit(val ops: List<LineOp>) {            // applied in order; each op's index refers to the document AT THAT POINT
    fun inverse(): Edit = Edit(ops.asReversed().map(LineOp::inverse))
}
```
`RawLine` (text + eol) rather than bare strings is deliberate: Phase 3 insertion after a last line without final newline must add that separator (`03` §3.10), which is a `ReplaceLine` of the previous line with a different `eol`. Writers emit multiple non-contiguous deletes **in descending index order** so earlier indices stay valid; the inverse (reverse order of inverses) then re-inserts them ascending.

### Pattern 4: State edits (tap on circle and cancel semantics)

| Current state | Tap on circle | Cancel (swipe left) | Un-cancel |
|---|---|---|---|
| `PENDING` | → `x` (drag pending/unknown descendants to `x`) | → `-` (drag pending/unknown descendants to `-`) | n/a |
| `DONE` | → ` ` (parent only) | (spec silent; do not expose in core without a decision) | n/a |
| `MIGRATED` `[>]` | → `x` | (spec silent) | n/a |
| `CANCELLED` `[-]`/`[/]` | → `x` | n/a | → ` ` (only that task) |
| `UNKNOWN` | → `x` | → `-` | n/a |
Sources: `[CITED: .spec/06-task-actions.md §3.1, §3.3]`, `[CITED: .spec/03-markdown-format.md §3.4]`, D-09. The `ReplaceStateChar` column is `indent.length + 3` (`- [` precedes the state character); a state character that is not a BMP character needs two UTF-16 units, so compute the index with `offsetByCodePoints`, not a fixed `+3`+1 `[ASSUMED]` (A3).

### Pattern 5: Edit, convert, delete, fix

- **Edit (`EDIT-03`, D-12/13/14):** `normalize(rawText, tagsFromField)` → `NormalizedText(tags, text)` or `Rejected(reason)`. Steps: line breaks → single space; consume leading `$NAME: ` prefixes (names `A-Z0-9_`, case-insensitive on read, uppercased); reject empty/whitespace-only. If `(text, tags case-insensitively)` equals the current ones → return an empty `Edit` (no-op, D-13). Otherwise build `indent + "- [" + stateChar + "] " + tagPrefixes + text` (or `indent + "- " + ...` for notes), **keep the line's own `eol` and indentation string verbatim**, then re-parse the candidate line and require same kind, state, text, tags and level (D-14). A note whose new text re-parses as a task is rejected.
- **Convert note → task:** `ReplaceLine` inserting `[ ] ` after `indent + "- "` `[CITED: .spec/03-markdown-format.md §3.11]`; only valid `Note`s (not `MalformedEntry`).
- **Delete:** `DeleteLines` for the entry and each descendant (D-07/D-09); opaque and malformed lines between them are not deleted; one combined inverse.
- **Fix `MalformedEntry`:** two actions per `[CITED: .spec/03-markdown-format.md §3.9]`: hoist to level 0 (strip the whole indentation prefix) or make child of the previous entry (indent = one file unit, see Open Question 5). Unavailable when there is no previous valid entry in the same day section (after a valid heading) — the real fixture has 4 such cases (aggregate measurement).
- **Fix `MalformedDayHeading`:** rewrite as `## DD.Mmm.Ddd` with weekday recomputed from `DD.Mmm` and the year of the nearest `# AAAA` above; a preview string is returned for the user's confirmation (the confirmation itself is UI). Not fixable when the year, month token or date is unreadable (Open Questions 1, 5).

### Anti-Patterns to Avoid
- **Regenerating the file from the model** (`03` §3.1 forbids it). Serialize concatenates raw lines only.
- **`String.lines()`, `readLines()`, `BufferedReader.readLine()`, `split(Regex("\r?\n"))`:** they split on lone `\r` and/or drop the separator, losing the eol information.
- **`String(bytes, UTF_8)` for decoding:** lossy; use the strict decoder.
- **`Locale("es")` / `DateTimeFormatter` for `Mie`, `Sab`, `Ene`:** the ICU/CLDR names differ by JDK and carry accents or trailing dots; use fixed arrays copied from the spec.
- **`trim()`/`strip()` on stored lines or heading text:** trailing whitespace is data to preserve (`03` §3.1, §6).
- **Letting an opaque or malformed line cut the hierarchy** (contradicts D-08/D-10).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Calendar validity and weekday | Month-length tables, Zeller | `java.time.LocalDate.of(year, month, day)` (throws on 31 Feb) + `DayOfWeek` | Leap years and weekday are exactly what this validation needs; only the **names** are hand-written (fixed tables from the spec) |
| UTF-8 validation | Byte-pattern checks | `CharsetDecoder` with `REPORT` | Overlongs, surrogates, truncated sequences are handled by the JDK |
| Clock | `System.currentTimeMillis()` / `LocalDate.now()` in core | Inject `java.time.Clock` | Spec requires a fake clock for date tests `[CITED: .spec/testing.md §3]` |
| Test runner / skip | Custom skip logic | JUnit 4 `Assume.assumeTrue` | Verified to report `skipped="1" failures="0"` in the Gradle XML |
| Test fixtures discovery | Absolute paths to the repo | `javaClass.getResourceAsStream("/fixtures/...")` | Works on any machine; null when the private fixture is absent |

**Key insight:** the dangerous complexity is not algorithmic. It is the number of tiny places where a convenient JDK/Kotlin helper (`lines()`, `trim()`, default charset, locale) silently destroys information. Every Phase 2 pitfall is of that kind, which is why the validation strategy leans on exhaustive and randomized byte-level tests rather than on example tests alone. (Test-only helpers such as the line-diff and the fuzz generator are fine to hand-write; they are tiny and keep the dependency set at JUnit only.)

## Runtime State Inventory

Not applicable: greenfield module, not a rename/refactor/migration phase. The only repository-level state touched is `settings.gradle.kts`, `gradle/libs.versions.toml`, root `build.gradle.kts`, `.gitignore`/`.gitattributes`, and `.spec/` bookkeeping.

## Common Pitfalls

### Pitfall 1: Default JVM targets fail on JDK 25 (VERIFIED failure and fix)
**What goes wrong:** `./gradlew :core:test` fails at `:core:compileKotlin` with "Inconsistent JVM-target compatibility detected for tasks 'compileJava' (25) and 'compileKotlin' (24)" and the log line "Kotlin does not yet support 25 JDK target, falling back to Kotlin JVM_24 JVM target".
**Why it happens:** Gradle runs on JDK 25 (`/usr/local/android-studio/jbr`, and `gradle/gradle-daemon-jvm.properties` says `toolchainVersion=25`); Java defaults to 25, Kotlin 2.2.10 caps at 24.
**How to avoid:** the `java { source/targetCompatibility = 11 }` + `kotlin { compilerOptions { jvmTarget.set(JVM_11) } }` pair in the Installation block. Do not use `jvmToolchain(...)`: that would make Gradle try to provision another JDK through the foojay resolver.
**Warning signs:** the "Inconsistent JVM Target" error; after the fix `BUILD SUCCESSFUL` with `compileKotlin`, `compileTestKotlin`, `test` executed.

### Pitfall 2: First build needs network
**What goes wrong:** `--offline` fails with "Plugin [id: 'org.jetbrains.kotlin.jvm', version: '2.2.10', apply: false] was not found".
**How to avoid:** run the first `:core:test` online; later runs (including `--offline`) work. `[VERIFIED: scratch run]`

### Pitfall 3: Git or editors alter fixture bytes
**What goes wrong:** CRLF, BOM, trailing-space and no-final-newline fixtures are silently normalized by `core.autocrlf`, `text=auto` attributes, editors that strip trailing whitespace or add a final newline, or by the file-writing tool used to create them; the round-trip test then passes on a corrupted fixture, or fails mysteriously on another machine.
**How to avoid:** add `.gitattributes` with `core/src/test/resources/fixtures/** -text` (none exists today `[VERIFIED: repo root listing, no .gitattributes; `core.autocrlf` unset]`); generate byte-sensitive fixtures with `printf` (this machine has `printf`, `od`, `iconv`; `xxd` is absent) and verify with `od -An -tx1`; add a `FixtureIntegrityTest` asserting each fixture's defining bytes (CRLF file contains `\r\n` and no bare `\n`; BOM file starts `EF BB BF`; no-final-newline file does not end in `\n`; non-UTF-8 file fails strict decode).
**Warning signs:** a "CRLF" fixture whose test still passes after `dos2unix`.

### Pitfall 4: `core/build` is not git-ignored
**What goes wrong:** the root `.gitignore` has only `/build` (anchored to root) and `app/.gitignore` has `/build`; `core/build/` will show as untracked and could be swept into a commit `[VERIFIED: `git check-ignore -v core/build` printed nothing, `app/build` matched app/.gitignore:1]`. Gradle also copies test resources, including the private fixture, into `core/build/resources/test/fixtures/private/`; that path *is* covered by `**/fixtures/private/` `[VERIFIED: git check-ignore matched .gitignore:18 for both the source path and a build-copy path]`, but the rest of `core/build` is not.
**How to avoid:** add `core/.gitignore` containing `/build` (mirrors `app/.gitignore`). Never `git add -A`/`git add .` in this phase; stage explicit paths.

### Pitfall 5: Private fixture leaking through test output
**What goes wrong:** assertion messages like `expected "<line text>"` print real journal lines to the console, to `core/build/reports/` and into pasted logs; also hard-coding counts or strings measured from the private file (894 lines, 105 headings) into committed tests couples a public test to private content that will change as the user keeps writing.
**How to avoid:** for the real fixture assert only structural invariants and report **line indices and kinds**, never line text (diff helper must have a "redact" mode used for private fixtures). Do not commit content-derived constants.

### Pitfall 6: BOM breaks the first line
A BOM glued to `# 2026` makes line 1 an `OpaqueLine` and silently dates every entry to nothing. Strip the BOM flag before splitting and re-emit it in `serialize`. Test: BOM + `# 2026` file classifies line 1 as `YearHeading` and round-trips.

### Pitfall 7: Index shifting in compound deletes and inverse order
Deleting an entry plus descendants as several `DeleteLines` ops: apply in descending index order (or define op indices as relative to the evolving document); the inverse is the reversed list of inverses. A test must apply forward then inverse on random hierarchies and compare bytes.

### Pitfall 8: Deleting or editing the last line when the file has no final newline
`a\nb` (no final newline): deleting `b` leaves `a\n` (the final newline of `a` was `a`'s own separator). That is byte-consistent (only `b`'s bytes disappear) and the inverse restores `a\nb` exactly because `b` is stored as `RawLine("b","")`. Make the test explicit so Phase 3's insertion code does not rediscover it.

### Pitfall 9: D-14 re-parse check vs whitespace in text
Candidate `- [ ]   foo` re-parses with text `  foo` under the "one optional space" grammar, so a UI-supplied text with leading spaces will be rejected unless normalization trims it. The spec says nothing about trimming (Open Question 3). Decide before coding the normalizer.

### Pitfall 10: Stale spec text
`.spec/09-tags.md` §3.1/§6 and `ADR-032` say a child "without own tags inherits"; `ADR-085`, `03` §3.7 and `testing.md` say **union**. ADR-085 governs (`PROJECT.md` Pending Spec Corrections #2). `ADR-030` says UNKNOWN has no state actions; `ADR-081` supersedes it. Do not follow the older wording.

### Pitfall 11: `.gitignore` commit already done
CONTEXT D-02 says the `.gitignore` change is uncommitted, but `git status` shows no modification of `.gitignore` and `git ls-files` lists it, so it is already committed `[VERIFIED: git status, git ls-files, git check-ignore on the fixture path]`. The first plan should verify (`git check-ignore -v core/src/test/resources/fixtures/private/bullet-journal.md`) rather than assume a pending commit.

## Code Examples

### Skip-when-absent for the real fixture
```kotlin
// Source: verified in scratch build (JUnit 4.13.2): tests="2" skipped="1" failures="0"
object Fixtures {
    fun private(name: String): ByteArray? =
        Fixtures::class.java.getResourceAsStream("/fixtures/private/$name")?.use { it.readBytes() }
    fun synthetic(name: String): ByteArray =
        checkNotNull(Fixtures::class.java.getResourceAsStream("/fixtures/$name")) { "missing fixture $name" }.use { it.readBytes() }
}

@Test fun realFixtureRoundTrip() {
    val bytes = Fixtures.private("bullet-journal.md")
    Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
    val doc = (parse(bytes!!) as ParseResult.Ok).document
    assertArrayEquals(bytes, serialize(doc))          // never print line text for this file
}
```

### Fixed Spanish date tables (no Locale)
```kotlin
// Tables quoted verbatim from .spec/03-markdown-format.md §3.3 lines 52-53:
//   Días: `Lun Mar Mie Jue Vie Sab Dom`   Meses: `Ene Feb Mar Abr May Jun Jul Ago Sep Oct Nov Dic`
val DAYS = listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")     // index = DayOfWeek.value - 1
val MONTHS = listOf("Ene","Feb","Mar","Abr","May","Jun","Jul","Ago","Sep","Oct","Nov","Dic")
fun formatDayHeading(d: LocalDate) = "## %02d.%s.%s".format(d.dayOfMonth, MONTHS[d.monthValue - 1], DAYS[d.dayOfWeek.value - 1])
```
(`String.format` with `%02d` is locale-sensitive only for digits in exotic locales; pass `Locale.ROOT` explicitly.)

### Diff-assert helper (test support)
Express the expectation independently of production code: build the expected line list from `before` with an explicit mini-DSL (`replace(idx, "...")`, `delete(idx..jdx)`, `insert(idx, ...)`), then `assertEquals(expected, after.lines)`; on failure print differing indices (and text only for synthetic fixtures). Additionally for every edit: `assertEquals(before bytes, serialize(apply(apply(before, e), e.inverse())))`.

### Exhaustive sweep over the real fixture (skip if absent)
For every `Task`/`Note`/`MalformedEntry`/heading in the fixture and every action the core offers on it: compute the edit, apply, assert (a) line count change matches the op kinds, (b) every line outside the op targets is byte-identical, (c) applying `inverse()` restores the original bytes exactly. This is the strongest available proof of SC-02's Phase 2 half and costs a few seconds (894 lines × ≤ 5 actions).

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `kotlin("android")` plugin everywhere | AGP 9 has built-in Kotlin; a pure-JVM sibling uses `org.jetbrains.kotlin.jvm` | AGP 9 (this repo: 9.5.3) | Verified that `org.jetbrains.kotlin.jvm` 2.2.10 coexists with AGP 9.5.3 + `kotlin-compose`: `:app:help` and `:app:compileDebugKotlin` pass with `:core` included |
| Kotlin default `jvmTarget` follows the Gradle JDK | Must pin when JDK > Kotlin's max | Kotlin 2.2.10 caps at JVM 24 | Pitfall 1 |

**Deprecated/outdated:** `Locale`-based Spanish date formatting for the heading format (platform dependent); the glossary's "Migrar = a hoy" (ADR-041 says tomorrow; Phase 3 concern).

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | `## ` lines whose date shape is `number.something.something` with a *numeric* middle token are either Malformed or opaque; chosen reading is pending the user (Open Question 1) | Summary, Q1 | Parser heading tests and the "problemas de formato" count are wrong; 87 of the real fixture's headings are affected |
| A2 | A heading line with trailing whitespace (`## 30.Nov.Lun `) does not match the heading pattern (strict match, not trimmed). Real fixture has 0 headings with trailing whitespace (aggregate check) | Pattern 2 | A user's heading with a trailing space would be Malformed/opaque instead of valid |
| A3 | The state character is one Unicode code point (so `[🎉]` is a valid `UNKNOWN` task) | Pattern 4 | Emoji state chars would be mis-indexed or fall to `Note` |
| A4 | Indentation levels compare as integers across tab and 4-space lines when resolving parents | Pattern 2 | Mixed-unit files (the real fixture) get wrong hierarchy |
| A5 | Tag inheritance is transitive (child's effective tags = own ∪ parent's *effective* tags) | Parser | Grandchildren miss grandparent tags (ADR-085 says "parent's") |
| A6 | `findMigrationCopy` returns the matching first-level task on the *earliest later date* (ties: first in file order), not the first in file order | Q4 | Chains of migrations break (VIEW-03 behavior in Phase 4) |
| A7 | Any transition of a parent to `DONE` (including circle on `[>]`, `[-]`, UNKNOWN) drags PENDING/UNKNOWN descendants, since ADR-089 speaks of "completar un padre" | Pattern 4 | Hidden pending children after a parent is completed from a migrated/cancelled state |
| A8 | Dominant indentation unit = the unit used by more valid indented entry lines; tie or none → tab | Q5 | Wrong unit for "hacer subtarea de la anterior" (and Phase 3 children) in unusual files |
| A9 | `\r\n`, `\r` and `\n` in edited text each collapse to one space; no trimming is applied unless the user decides it (Q3) | Pattern 5 | Edit rejections (D-14) or inconsistent text vs. D-13 no-op comparison |
| A10 | `- ` followed by nothing is a `Note` with empty text; `-` alone and `-[ ]x` are opaque | Parser | Edge lines classified differently than a future spec fix |
| A11 | `MalformedEntry` lines cannot be text-edited by the core (only fixed); `edit` on them returns a validation error | Pattern 5 | If the UI needs to edit a malformed entry before fixing it |
| A12 | An entry line before the first `# AAAA` is still classified `Task`/`Note` (by pattern) with date `null` ("no se muestra"), and a date-shaped `##` before any year is `MalformedDayHeading` (cannot be validated) | Parser | View-layer filtering differs from classification-layer opacity (PARSE-01 text lists "content before the first # AAAA" among opaque lines) |
| A13 | JVM target 11 for `core` | Stack | If `app` later moves to a higher target, `core` must follow |
| A14 | Decode→encode of valid UTF-8 is the identity, so no per-line byte retention is needed | Pattern 1 | None expected; the fixture and fuzz round-trip tests prove it |

## Open Questions

1. **BLOCKING — 87 of the real fixture's 105 `##` headings use a numeric month (`## DD.MM.Ddd`).**
   - What we know (aggregate measurement, no content printed): 105 `##` lines; 15 are valid `## DD.Mmm.Ddd`; 1 has a wrong weekday; 1 has a one-digit day; 1 has an unknown month token (`Oc`); 1 has an unknown weekday token (`Lum`); **87 have a two-digit numeric month** (67 of them have a weekday consistent with that date in 2026, 6 in 2024). The only `# 2026` year heading is on line 1 and every entry in the file sits below a valid heading, so under both readings entries under the 90 non-valid headings are dated to the last valid heading above (ADR-034). Spec 03 §3.2 defines `MalformedDayHeading` as "algo con forma de fecha (`número.palabra.palabra`) que no es válido"; `09` is a number, not a word. D-05 only counts the 27 indentation problems.
   - What's unclear: (a) is `## 17.09.Mie` a `MalformedDayHeading` (shows a warning, offers fix; with ~117 problems the "Hay N problemas de formato" banner day one) or an opaque `##` (silently ignored)? (b) if Malformed, may the fix map the numeric month `09` → `Sep` (the spec's fix only mentions recalculating the weekday from `DD.Mmm`), and what happens for `Oc`, `Lum`, which cannot be read? (c) does the user want the historic headings migrated at all (a one-off manual/nvim job) or accepted as dated to one day?
   - Recommendation: **ask the user before planning the heading tasks (CLAUDE.md rule 3).** Default to propose: shape = day of 1–2 digits, then two dot-separated non-empty tokens → `MalformedDayHeading`; fix available only when the month token maps to a known abbreviation (case/accents ignored) **or** is a number 1–12 *if the user approves that extension*; otherwise "not fixable by the core". Record the outcome as an ADR and update spec 03 §3.2/§3.9.

2. **Spec-vs-spec: tag inheritance wording.** `09-tags.md` ("hereda si no tiene") vs ADR-085/03 §3.7 (union). Recommendation: union, per `PROJECT.md` Pending Spec Corrections #2; the planner should not change spec text without the user's approval.

3. **Text normalization: trimming.** D-12 lists line-breaks→space, leading `$NOMBRE:`→tag, empty rejected. Not stated: trim leading/trailing whitespace of the new text? With D-14's re-parse check, a leading space cannot round-trip, and with D-13 a current text with trailing whitespace (19 entries in the real fixture have trailing whitespace) compared to the UI's text is ambiguous. Recommendation: ask; proposed default: trim both ends for the *new line* but compare the no-op check on the trimmed current text so merely opening and saving a line with trailing spaces writes nothing. Also unspecified: order and de-duplication when both the tag field and a leading `$NAME:` in the text name the same tag (default: field tags first, then text tags, drop exact duplicates).

4. **PARSE-06 "primera tarea ... en un día posterior".** In a descending file, "first in file order" would pick the *latest* day, which breaks chains (A `[>]` → B `[>]` → C pending: A's copy would be C, so A would also appear on the home screen, contradicting VIEW-03 "only the last original whose copy is still pending"). Reading it as the earliest later date satisfies VIEW-03 and §4.2 "cadenas de migraciones". Recommendation: implement the earliest-later-date reading (ties: first in file order), compare the raw text after the checkbox exactly (tags included), consider only first-level tasks, any state, dated under valid headings; confirm with the user and record in an ADR.

5. **Fix "hacer subtarea de la anterior".** §3.9 says "un nivel de indentación con la unidad del archivo". Literal reading: exactly one unit; alternative: previous entry's level + 1 (the real fixture has 1 malformed entry after a level-1 entry, 22 after level-0, 4 with no previous entry in the day). Also unspecified: dominant-unit definition and tie-break (real fixture: 46 valid space-indented lines vs 24 tab lines). Recommendation: literal one unit (level 1), dominant = more valid indented lines, tie/none → tab (ADR-082), action unavailable when no previous entry in scope; confirm.

6. **Where "no spec" exists.** (a) completing/cancelling transitions not covered by 06 (swipe left on a `DONE` task); (b) `edit` of a `MalformedEntry`; (c) uniform behavior for `[>]` subtasks when completing a parent. Recommendation: expose only the transitions the spec lists; leave the rest to Phase 4 (do not add core API for them).

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK (Android Studio JBR) | Gradle, Kotlin compile | ✓ at `/usr/local/android-studio/jbr` (not on `PATH`) | OpenJDK 25.0.4.1 | `/usr/lib/jvm/java-25-openjdk` also present |
| Gradle wrapper | Build | ✓ | 9.6.0 (cached in `~/.gradle/wrapper/dists/gradle-9.6.0-bin`) | — |
| Network (first online resolution of the Kotlin JVM plugin marker) | `:core` first build | ✓ (worked in scratch) | — | Cannot run `--offline` before one online build |
| Android SDK | `:app` compile (not needed for `:core:test`) | ✓ (`local.properties` `sdk.dir`) | `:app:compileDebugKotlin` passed in scratch | — |
| `git`, `python3`, `printf`, `od`, `iconv` | Fixture generation/verification | ✓ | — | `xxd` absent: use `od -An -tx1` |

`java` is not on `PATH`: every Gradle command must run with `export JAVA_HOME=/usr/local/android-studio/jbr` `[VERIFIED: scratch builds]`.

**Missing dependencies with no fallback:** none.
**Missing dependencies with fallback:** `xxd` (use `od`).

## Validation Architecture

Nyquist validation is enabled (`.planning/config.json` does not exist, so the key is absent and treated as enabled; the invocation also asks for it).

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 (`junit:junit`, catalog alias `libs.junit`), `Assume` for skips, `Parameterized` for per-fixture tests |
| Config file | `core/build.gradle.kts` (see Installation); no separate test config |
| Quick run command | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test --tests '*<ClassName>*'` |
| Full suite command | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` (and `:app:help` once to prove the root build still configures) |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| TEST-01 | Module builds, synthetic fixtures present and byte-correct, real fixture skipped when absent, `.gitignore` excludes private | unit + shell | `./gradlew :core:test --tests '*FixtureIntegrityTest*'`; `git check-ignore -v core/src/test/resources/fixtures/private/bullet-journal.md` | ❌ Wave 0 |
| SC-01 / PARSE-07 | Round trip byte-exact: every synthetic fixture, real fixture, fuzz; BOM/CRLF/mixed/no final newline preserved; non-UTF-8 → ReadOnly | unit | `./gradlew :core:test --tests '*RoundTripTest*'` | ❌ Wave 0 |
| PARSE-01 | Each line exactly one kind; counts sum to line count; order of precedence | unit | `--tests '*ClassificationTest*'` | ❌ Wave 0 |
| PARSE-02 | Two digits, weekday, nonexistent date, accent-free tables, original date, duplicates, entries before first valid heading | unit | `--tests '*DayHeadingTest*'` | ❌ Wave 0 |
| PARSE-03 | States incl. `[X]`, `[?]`, `[/]`; `- [ ]` no text; `- [ ]texto`; notes | unit | `--tests '*TaskStateTest*'` | ❌ Wave 0 |
| PARSE-04 | Tab / 4-space valid; 1–3, 5, mixes malformed; hierarchy of tasks and notes; D-08 and D-10 boundaries | unit | `--tests '*HierarchyTest*'` | ❌ Wave 0 |
| PARSE-05 | Multiple tags, mandatory space, case-insensitive, `$CAFÉ:`/`$PSICO:x`/mid-text `$`, union inheritance (transitive) | unit | `--tests '*TagTest*'` | ❌ Wave 0 |
| PARSE-06 | Copy found / not found / chain / same-day / later-day ordering / first-level only | unit | `--tests '*MigrationCopyTest*'` | ❌ Wave 0 |
| EDIT-01 | Toggle, cancel `-`, un-cancel `/`→` `, circle on `[>]`,`[-]`,`[/]`,UNKNOWN → `x`; only state char changes | unit + diff | `--tests '*StateEditTest*'` | ❌ Wave 0 |
| EDIT-02 | Parent complete/cancel drags PENDING/UNKNOWN descendants at any depth, leaves others; revert changes parent only | unit + diff | `--tests '*ParentDragTest*'` | ❌ Wave 0 |
| EDIT-03 | Edit normalizes only that line; no-op writes nothing; reparse rejection; convert inserts `[ ] `; delete with descendants non-contiguous, opaque kept | unit + diff | `--tests '*EntryEditTest*'` | ❌ Wave 0 |
| EDIT-04 | Fix entry (hoist / child of previous / unavailable) and heading (weekday recomputed, not fixable cases) rewrite only that line | unit + diff | `--tests '*FixTest*'` | ❌ Wave 0 |
| EDIT-05 | Each op's inverse restores bytes exactly; apply rejects mismatched expected content; post-apply invariant | unit + sweep | `--tests '*EditInverseTest*' --tests '*RealFixtureSweepTest*'` | ❌ Wave 0 |

### Sampling Rate
- **Per task commit:** the class-scoped `--tests` command for the code touched (seconds).
- **Per wave merge:** `./gradlew :core:test` full suite.
- **Phase gate:** full `:core:test` green locally with the real fixture present (so its tests ran, not skipped; check `skipped="0"` in `core/build/test-results/test/*.xml`), plus `git check-ignore` on the private path, plus `git status --porcelain core/src/test/resources/fixtures/private` printing nothing, before `/gsd-verify-work`.

### Wave 0 Gaps
- [ ] `core/build.gradle.kts`, catalog alias, root plugin alias, `settings.gradle.kts` include, `core/.gitignore`, `.gitattributes` — module bootstrap
- [ ] `core/src/test/resources/fixtures/*.md` synthetic fixtures (empty, year only, content before first year, `==SECCION==`, emojis, tabs, trailing spaces, CRLF, mixed separators, no final newline, BOM, malformed headings (1 digit, wrong weekday, nonexistent date, lowercase), states `[/]` `[X]` `[?]`, tab and 4-space indentation, invalid indentation, children of tasks and notes, several tags, lowercase tags, `- [ ]` without text, non-UTF-8) — generated with `printf`, verified with `od`
- [ ] `testsupport/` helpers: `Fixtures` loader, `LineDiff`/expected-lines DSL with redaction, seeded fuzz generator that prints its seed
- [ ] Test classes listed in the map above, written test-first ("every parser or writer bug is reproduced first with a test", `testing.md` §6)
- [ ] `FixtureIntegrityTest` to guard against fixtures being altered by git/editors

## Security Domain

`security_enforcement` is not set to `false` anywhere (no `.planning/config.json`), so it is treated as enabled. `core` has no network, auth, session or crypto; the relevant surface is hostile or malformed file content and repository hygiene.

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | no accounts or network (ADR-006) |
| V3 Session Management | no | — |
| V4 Access Control | no | — (file-system permission is Phase 3) |
| V5 Input Validation | yes | The whole phase is validation of untrusted input: strict UTF-8 decode, linear scanners (no catastrophic regex), reject entry text that would alter structure (line breaks → space; D-14 re-parse check), reject empty text |
| V6 Cryptography | no | content hashing for fingerprints is Phase 3 (use `MessageDigest`, never hand-rolled) |
| V12 Files and Resources | partial | Never read or write the live Syncthing file in tests (`testing.md` §6); the private fixture must never be committed (ADR-079) |

### Known Threat Patterns for this stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Newline/structure injection through entry text (pasted text with `\n`, or note text beginning `[x] `) | Tampering | Normalizer replaces line breaks; D-14 reparse validation rejects lines that change type |
| Regex denial of service on adversarial long lines | Denial of service | Hand-written linear scanners / anchored patterns without nested quantifiers; a fuzz test with a very long line |
| Lossy decoding of non-UTF-8 content then writing it back | Tampering / data loss | Strict `REPORT` decoder; `ParseResult.ReadOnly` has no edit API |
| Private journal published to the public repo (one-way, ADR-079) | Information disclosure | `**/fixtures/private/` already ignored; stage explicit paths only; no private-content constants or line text in tests, messages or committed docs; verify with `git status` before every commit |
| Edit applied to stale or wrong line | Tampering | `apply` verifies the expected old content of every target line and returns `EditMismatch` without mutating |
| Fixture bytes silently normalized by git/editors | Tampering (test integrity) | `.gitattributes -text` on fixtures + `FixtureIntegrityTest` |

## Sources

### Primary (HIGH confidence)
- `.spec/03-markdown-format.md` (read in full) — classification, dates, states, hierarchy, tags, fixes, line endings, edge cases
- `.spec/testing.md` (read in full) — §3 fixtures, §4.1–§4.3, §6, §7
- `.spec/02-architecture.md` (read in full) — §4 line operations, §5 module layout, §6 flows
- `.spec/04-file-sync.md` §3.3–§3.5 and `.spec/06-task-actions.md` §3.1–§3.5 — how the core output is consumed
- `.spec/decisions.md` ADR-012/013/030–043/055/057/077/079/081–090/100 and ADR-103..107 (read); `.spec/glossary.md` names
- `.planning/phases/02-parser-and-writer/02-CONTEXT.md`, `.planning/REQUIREMENTS.md`, `.planning/STATE.md`, `.planning/ROADMAP.md` (Phase 2 section and boundary notes), `.planning/PROJECT.md` (Pending Spec Corrections)
- Repo build files read this session: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `.gitignore`, `app/.gitignore`, `gradle/wrapper/gradle-wrapper.properties`, `gradle/gradle-daemon-jvm.properties`
- Scratch builds (copy of the repo at `/tmp/claude-1000/-home-tona-repos-dotmark/0e276d6f-1f73-47b2-8080-a36bb09bd5f2/scratchpad/proj`, real fixture excluded): failing default JVM target, passing pinned target, `:app:help`, `:app:compileDebugKotlin`, JUnit 4 skip reporting

### Secondary (MEDIUM confidence)
- Aggregate, content-free measurements of the real fixture (counts of heading shapes, entry levels, malformed entries' predecessors) computed with a throwaway script; consistent with D-03 where they overlap (27 malformed entries, 15 valid headings, 1 year heading)

### Tertiary (LOW confidence)
- None used (no web search was needed; no third-party library is recommended)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — only JUnit 4 and the JDK; Gradle config verified in a scratch build
- Architecture: HIGH for the lossless line model and edit/inverse design (derived directly from spec 03 §3.1/§3.10 and 02 §4); MEDIUM for names and package split (discretion)
- Pitfalls: HIGH for build, git hygiene and encoding pitfalls (reproduced or verified); MEDIUM for spec-interpretation points (Open Questions 1, 3, 4, 5)

**Research date:** 2026-12-02
**Valid until:** 2026-12-30 for the build recipe (stable pinned toolchain); the heading-format finding is valid until the real fixture changes
