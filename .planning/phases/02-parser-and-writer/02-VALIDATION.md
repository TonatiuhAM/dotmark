---
phase: "02"
slug: "parser-and-writer"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-12-02"
---

# Phase 02 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2 (`libs.junit`), `Assume` for skips, `Parameterized` for per-fixture tests |
| **Config file** | `core/build.gradle.kts` (none yet — Wave 0 installs) |
| **Quick run command** | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test --tests '*<ClassName>*'` |
| **Full suite command** | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` |
| **Estimated runtime** | ~30 seconds (warm Gradle daemon) |

---

## Sampling Rate

- **After every task commit:** Run the class-scoped `--tests` command for the code touched
- **After every plan wave:** Run `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test`
- **Before `/gsd-verify-work`:** Full suite must be green with the real fixture present (its tests ran, not skipped: `skipped="0"` in `core/build/test-results/test/*.xml`), `git check-ignore` succeeds on the private fixture path, and `git status --porcelain core/src/test/resources/fixtures/private` prints nothing
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

Requirement → test class map (from RESEARCH.md, adjusted to the plans):

| Requirement | Behavior | Test Type | Automated Command | File Exists | Status |
|-------------|----------|-----------|-------------------|-------------|--------|
| TEST-01 | Module builds, synthetic fixtures byte-correct, real fixture skipped when absent, `.gitignore` excludes private | unit + shell | `./gradlew :core:test --tests '*FixtureIntegrityTest*'`; `git check-ignore -v core/src/test/resources/fixtures/private/bullet-journal.md` | ❌ W0 | ⬜ pending |
| SC-01 / PARSE-07 | Byte-exact round trip (synthetic, real, fuzz); BOM/CRLF/mixed/no final newline; non-UTF-8 → read-only | unit | `--tests '*RoundTripTest*'` | ❌ W0 | ⬜ pending |
| PARSE-01 | Exactly one kind per line, spec precedence order | unit | `--tests '*ClassificationTest*'` | ❌ W0 | ⬜ pending |
| PARSE-02 | Heading validation, numeric-month Malformed (D-15); original date, duplicates | unit | `--tests '*DayHeadingTest*' --tests '*OriginalDateTest*'` | ❌ W0 | ⬜ pending |
| PARSE-03 | States incl. `[X]` `[?]` `[/]`, empty text, no-space text, notes | unit | `--tests '*TaskStateTest*'` | ❌ W0 | ⬜ pending |
| PARSE-04 | Indentation validity, hierarchy, D-08/D-10 boundaries | unit | `--tests '*TaskStateTest*' --tests '*HierarchyTest*'` | ❌ W0 | ⬜ pending |
| PARSE-05 | Own tags; union inheritance (transitive, D-19) | unit | `--tests '*TagTest*'` (runs `TagTest` and `EffectiveTagTest`) | ❌ W0 | ⬜ pending |
| PARSE-06 | Copy found / not found / chains, earliest later date (D-17) | unit | `--tests '*MigrationCopyTest*'` | ❌ W0 | ⬜ pending |
| EDIT-01 | State char edits only change the state char | unit + diff | `--tests '*StateEditTest*'` | ❌ W0 | ⬜ pending |
| EDIT-02 | Parent drag of PENDING/UNKNOWN descendants (D-09); revert parent only | unit + diff | `--tests '*ParentDragTest*'` | ❌ W0 | ⬜ pending |
| EDIT-03 | Edit (D-12/D-13/D-14/D-16), convert, delete with descendants (D-07) | unit + diff | `--tests '*TextNormalizerTest*' --tests '*EntryEditTest*'` | ❌ W0 | ⬜ pending |
| EDIT-04 | Fix entry (D-18) and heading (D-15) rewrite only that line | unit + diff | `--tests '*FixTest*'` | ❌ W0 | ⬜ pending |
| EDIT-05 | Inverse restores bytes; apply rejects mismatched expected content | unit + sweep | `--tests '*EditInverseTest*' --tests '*RealFixtureSweepTest*'` | ❌ W0 | ⬜ pending |

Per-task map (commands are prefixed with `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` unless shown in full):

| Task ID | Plan | Wave | Requirement | Threat Ref | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------|-------------------|-------------|--------|
| 02-01-01 | 01 | 1 | TEST-01, SC-01, PARSE-07 | T-02-01, T-02-02 | tracer | `--tests '*RoundTripTest*' :app:help` + `git check-ignore` on the private path and `core/build/tmp` | ❌ W0 | ⬜ pending |
| 02-01-02 | 01 | 1 | TEST-01, SC-01, PARSE-07 | T-02-02, T-02-03, T-02-04 | unit | `--tests '*RoundTripTest*' --tests '*FixtureIntegrityTest*'` + `od`/`git check-attr` | ❌ W0 | ⬜ pending |
| 02-02-01 | 02 | 2 | EDIT-05 | T-02-05, T-02-07 | tracer | `--tests '*EditInverseTest*'` | ❌ W0 | ⬜ pending |
| 02-02-02 | 02 | 2 | EDIT-05 | T-02-05, T-02-06 | unit | `--tests '*EditInverseTest*' --tests '*RoundTripTest*'` | ❌ W0 | ⬜ pending |
| 02-03-01 | 03 | 2 | PARSE-02 | T-02-09 | tracer | `--tests '*DayHeadingTest*'` | ❌ W0 | ⬜ pending |
| 02-03-02 | 03 | 2 | PARSE-02 | — | checkpoint:decision | n/a (user answer on trailing characters) | — | ⬜ pending |
| 02-03-03 | 03 | 2 | PARSE-02 | T-02-08 | unit | `--tests '*DayHeadingTest*'` | ❌ W0 | ⬜ pending |
| 02-04-01 | 04 | 3 | PARSE-01..05 | T-02-10, T-02-12 | tracer | `--tests '*ClassificationTest*'` | ❌ W0 | ⬜ pending |
| 02-04-02 | 04 | 3 | PARSE-01, PARSE-03, PARSE-04 | T-02-10, T-02-11 | unit | `--tests '*TaskStateTest*' --tests '*ClassificationTest*'` | ❌ W0 | ⬜ pending |
| 02-04-03 | 04 | 3 | PARSE-02, PARSE-05 | T-02-10 | unit | `--tests '*TagTest*' --tests '*OriginalDateTest*' --tests '*RoundTripTest*'` | ❌ W0 | ⬜ pending |
| 02-05-01 | 05 | 4 | PARSE-04 | T-02-13 | tracer | `--tests '*HierarchyTest*'` | ❌ W0 | ⬜ pending |
| 02-05-02 | 05 | 4 | PARSE-04, PARSE-05 | T-02-13 | unit | `--tests '*HierarchyTest*' --tests '*TagTest*'` | ❌ W0 | ⬜ pending |
| 02-05-03 | 05 | 4 | PARSE-06 | T-02-14 | unit | `--tests '*MigrationCopyTest*'` | ❌ W0 | ⬜ pending |
| 02-06-01 | 06 | 5 | EDIT-01, EDIT-02 | T-02-15 | tracer | `--tests '*StateEditTest*'` | ❌ W0 | ⬜ pending |
| 02-06-02 | 06 | 5 | EDIT-01 | T-02-16 | unit + diff | `--tests '*StateEditTest*'` | ❌ W0 | ⬜ pending |
| 02-06-03 | 06 | 5 | EDIT-02 | T-02-15 | unit + diff | `--tests '*ParentDragTest*' --tests '*StateEditTest*'` | ❌ W0 | ⬜ pending |
| 02-07-01 | 07 | 5 | EDIT-03 | T-02-17 | tracer | `--tests '*EntryEditTest*'` | ❌ W0 | ⬜ pending |
| 02-07-02 | 07 | 5 | EDIT-03 | T-02-17, T-02-19 | unit + diff | `--tests '*TextNormalizerTest*' --tests '*EntryEditTest*'` | ❌ W0 | ⬜ pending |
| 02-07-03 | 07 | 5 | EDIT-03 | T-02-18 | unit + diff | `--tests '*EntryEditTest*' --tests '*EditInverseTest*'` | ❌ W0 | ⬜ pending |
| 02-08-01 | 08 | 5 | EDIT-04 | T-02-20 | tracer | `--tests '*FixTest*'` | ❌ W0 | ⬜ pending |
| 02-08-02 | 08 | 5 | EDIT-04 | T-02-20 | unit + diff | `--tests '*FixTest*'` | ❌ W0 | ⬜ pending |
| 02-08-03 | 08 | 5 | EDIT-04 | T-02-21 | unit + diff | `--tests '*FixTest*'` | ❌ W0 | ⬜ pending |
| 02-09-01 | 09 | 6 | SC-01, EDIT-05, TEST-01 | T-02-22 | sweep + full suite | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help` + every XML `skipped="0"` and `failures="0"` | ❌ W0 | ⬜ pending |
| 02-09-02 | 09 | 6 | (CLAUDE.md rule 5) | T-02-23 | shell | spec hash guards + ADR existence loop (plan 02-09 Task 2 verify) | ✅ | ⬜ pending |
| 02-09-03 | 09 | 6 | — | T-02-24 | checkpoint:human-verify | n/a (user review) | — | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `core/build.gradle.kts`, `kotlin-jvm` plugin alias, root `apply false`, `settings.gradle.kts` include, JVM 11 pin, `core/build` ignored, `.gitattributes` for fixtures — module bootstrap
- [ ] `core/src/test/resources/fixtures/*.md` synthetic fixtures generated with `printf` and checked with `od`
- [ ] Test support helpers: fixture loader with skip-when-absent, line-diff assert with redaction, seeded fuzz generator
- [ ] `FixtureIntegrityTest` guarding fixture bytes

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Real-fixture tests actually ran | TEST-01, SC-01 | The real fixture is private and only on the user's machine | Run the full suite locally with `core/src/test/resources/fixtures/private/bullet-journal.md` present; confirm `skipped="0"` for real-fixture classes |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
