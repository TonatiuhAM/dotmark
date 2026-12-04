---
phase: "02"
slug: "parser-and-writer"
status: verified
# threats_open = count of OPEN threats at or above workflow.security_block_on severity (the blocking gate)
threats_open: 0
asvs_level: 1
created: "2026-12-03"
---

# Phase 02 — Security

> Per-phase security contract: threat register, accepted risks, and audit trail.

---

## Trust Boundaries

| Boundary | Description | Data Crossing |
|----------|-------------|---------------|
| journal bytes -> core | untrusted file content (any bytes, any encoding) enters LosslessCodec.read | user journal (private) |
| local working tree -> public GitHub repo | the private journal fixture sits git-ignored in the same tree as committed code, docs and specs | private fixture (sensitive) |
| git/editors -> fixture bytes | tools may normalize CRLF, BOM and final newlines | test fixtures |
| computed edit -> document | an edit built from an older read may target lines that changed since | journal lines |
| edit content -> serialized bytes | a malformed RawLine could merge or split lines on write | journal lines |
| journal lines -> classifier / HeadingParser / hierarchy | hand-written text decides line kind, dating and which lines a delete or drag reaches | journal lines |
| user action / typed text -> journal line | gestures, pasted text and tags become byte changes in the user's file | user text |
| user-confirmed fix -> journal line | a correction rewrites a line the user wrote by hand | journal lines |
| agent edits -> .spec/ | ADRs and specs (the source of truth) are edited by the agent | spec text (public) |

---

## Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation | Status |
|-----------|----------|-----------|----------|-------------|------------|--------|
| T-02-01 | Information disclosure | private fixture / test output | high | mitigate | `.gitignore:18` `**/fixtures/private/` (git check-ignore confirmed); `git ls-files` has no `fixtures/private` entry; redacted real-fixture messages | closed |
| T-02-02 | Tampering | LosslessCodec.read/write | high | mitigate | `CodingErrorAction.REPORT` in `parse/LosslessCodec.kt`; RoundTripTest | closed |
| T-02-03 | Tampering | fixture bytes | medium | mitigate | `.gitattributes` `core/src/test/resources/fixtures/** -text`; FixtureIntegrityTest | closed |
| T-02-04 | Denial of service | very long lines | low | mitigate | RoundTripTest 1,000,000-char line | closed |
| T-02-05 | Tampering | EditApplier on stale/wrong lines | high | mitigate | Mismatch check in `edit/EditApplier.kt`; idempotency tests | closed |
| T-02-06 | Tampering | line structure on write | high | mitigate | `Document.isWellFormed()` -> `EditError.InvalidResult` (`EditApplier.kt:35`) | closed |
| T-02-07 | Information disclosure | real-fixture edit test output | medium | mitigate | redact mode used in EditInverseTest, ParentDragTest, RealFixtureSweepTest | closed |
| T-02-08 | Denial of service | HeadingParser regex | low | mitigate | anchored pattern; DayHeadingTest 200,000-char line | closed |
| T-02-09 | Tampering | entry dating | medium | mitigate | `LineKind.MalformedDayHeading`; strict validity in JournalParser order | closed |
| T-02-10 | Tampering | misclassification | medium | mitigate | `LineKind.MalformedEntry` kept out of Entry; ClassificationTest | closed |
| T-02-11 | Denial of service | scanners on adversarial lines | low | mitigate | hand-written linear scanners (02-04 SUMMARY) | closed |
| T-02-12 | Information disclosure | real-fixture classification output | medium | mitigate | index/kind-only messages (RealFixtureSweepTest) | closed |
| T-02-13 | Tampering | hierarchy feeding delete/drag | high | mitigate | `Hierarchy.parents`; HierarchyTest and real-fixture sweep | closed |
| T-02-14 | Tampering | wrong migration copy | medium | mitigate | `model/MigrationCopy.kt`; MigrationCopyTest chain tests | closed |
| T-02-15 | Tampering | StateEdits drag reach | high | mitigate | `JournalModel.descendantsOf`; ParentDragTest diff index sets | closed |
| T-02-16 | Tampering | stale edit after external change | high | mitigate | expected RawLine per op; Mismatch tests (StateEditTest) | closed |
| T-02-17 | Tampering | structure injection via text | high | mitigate | `writer/TextNormalizer.kt`; D-14 re-parse; TextNormalizerTest | closed |
| T-02-18 | Tampering | deleteEntry outside the entry | high | mitigate | targets from `descendantsOf`; EntryEditTest / EditInverseTest | closed |
| T-02-19 | Repudiation | silent rewrite without change | low | mitigate | `EditOutcome.NoChange` | closed |
| T-02-20 | Tampering | heading fix writing wrong date | medium | mitigate | `dates/SpanishDates.kt` weekday recomputed via java.time; FixTest | closed |
| T-02-21 | Tampering | entry fix touching other lines | medium | mitigate | single ReplaceLine with expected content; FixTest diff tests | closed |
| T-02-22 | Information disclosure | sweep output, SUMMARY, ADRs | high | mitigate | redacted sweep messages; no `fixtures/private` in `git ls-files` | closed |
| T-02-23 | Tampering | .spec/ edits beyond decided wording | high | mitigate | hash guards in 02-09 verify; user review checkpoint | closed |
| T-02-24 | Spoofing | user approval of spec changes | medium | mitigate | blocking human-verify checkpoint; user re-confirmed at UAT (02-UAT.md) | closed |
| T-02-25 | Tampering | .spec/ edits in 02-10 | high | mitigate | hash guards in 02-10 verify; user re-checked G-02-1/G-02-2 at UAT | closed |
| T-02-26 | Information disclosure | reworded fixture lines, ADR-121 | high | mitigate | no fixture content, counts or measurements in specs (02-10 acceptance) | closed |
| T-02-27 | Tampering | FixEdits.makeChildOfPrevious | high | mitigate | `NO_PREVIOUS_ENTRY` rejection and `Hierarchy.parents` parent check (`writer/FixEdits.kt:80,129`); FixTest | closed |
| T-02-28 | Information disclosure | RealFixtureSweepTest output | high | mitigate | redacted messages; `fixtures/private` untracked | closed |
| T-02-29 | Tampering | sweep strictness (WR-02) | medium | mitigate | own-text tolerance limited to `EMPTY_TEXT` (`RealFixtureSweepTest.kt:120`) | closed |
| T-02-SC | Tampering | Gradle plugin/library resolution | high | mitigate / accept | only `kotlin-jvm` plugin added, reusing the catalog's existing `kotlin` version ref; no new library artifact; plans 02-02..02-11 add no dependency | closed |

*Status: open · closed · open — below high threshold (non-blocking)*
*Severity: critical > high > medium > low — only open threats at or above workflow.security_block_on count toward threats_open*
*Disposition: mitigate (implementation required) · accept (documented risk) · transfer (third-party)*

---

## Accepted Risks Log

| Risk ID | Threat Ref | Rationale | Accepted By | Date |
|---------|------------|-----------|-------------|------|
| AR-02-01 | T-02-SC (plans 02-02..02-11) | Those plans add no dependency; nothing to install, so no supply-chain surface | plan-time threat model | 2026-12-03 |

*Accepted risks do not resurface in future audit runs.*

---

## Security Audit Trail

| Audit Date | Threats Total | Closed | Open | Run By |
|------------|---------------|--------|------|--------|
| 2026-12-03 | 30 | 30 | 0 | /gsd-secure-phase (L1 grep-depth, auditor skipped per short-circuit) |

---

## Sign-Off

- [x] All threats have a disposition (mitigate / accept / transfer)
- [x] Accepted risks documented in Accepted Risks Log
- [x] `threats_open: 0` confirmed
- [x] `status: verified` set in frontmatter

**Approval:** verified 2026-12-03
