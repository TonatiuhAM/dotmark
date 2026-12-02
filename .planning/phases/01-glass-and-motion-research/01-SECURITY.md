---
phase: "01"
slug: "glass-and-motion-research"
status: verified
# threats_open = count of OPEN threats at or above workflow.security_block_on severity (the blocking gate)
threats_open: 0
asvs_level: 1
created: "2026-12-02"
---

# Phase 01 — Security

> Per-phase security contract: threat register, accepted risks, and audit trail.

---

## Trust Boundaries

| Boundary | Description | Data Crossing |
|----------|-------------|---------------|
| host adb -> exported SpikeActivity | intent extras from the developer's own machine select scene/backend/numbers | numeric/enum extras, non-sensitive |
| Maven Central -> Gradle build | Haze 1.7.2 artifact downloaded into the build | third-party library binary |
| spike module -> app module | spike code must never reach product code | source code |
| agent (host) -> user's personal phone over adb | agent reads device state and runs commands on a phone holding personal data | device state, spike logs/files (personal data must not cross) |
| spike app -> device storage | picks.txt in the spike's app-specific external dir | spike choice keys/values, non-sensitive |
| research / device output / user picks -> .spec/ | findings, measurements and picks become source of truth | spec text and numbers (integrity-critical) |
| user verdict -> .spec/decisions.md | only the user's own reply may turn a proposal into an ADR | approval decisions (integrity-critical) |
| repo/phone -> spike leftovers | throwaway code and app must not survive the phase | code, installed APK |

---

## Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation | Status |
|-----------|----------|-----------|----------|-------------|------------|--------|
| T-01-01 | Tampering | SpikeActivity extras (exported activity) | low | mitigate | SpikeArgs clamped extras, no permissions (01-01 SUMMARY); module since deleted (`spike-glass/` absent) | closed |
| T-01-02 | Spoofing | perf build type (debug-signed, profileable) | low | mitigate | confined to `spike-glass/` with separate applicationId; module deleted, app guard grep = 0 | closed |
| T-01-03 | Tampering | app/ (product code) | medium | mitigate | app guard grep (`haze|BlurEffect|HapticFeedbackConstants|dampingRatio|profileable|SpikePick`) = 0 on 2026-12-02 | closed |
| T-01-04 | Repudiation | .spec/research/glass-motion.md numbers | low | mitigate | external figures labelled "referencia externa"; device figures trace to `summarize.py` rows | closed |
| T-01-05 | Information disclosure | measure.sh adb usage | medium | mitigate | 01-04 SUMMARY adb audit: spike gfxinfo/display/thermal only; script deleted with module | closed |
| T-01-06 | Tampering | user's phone settings | medium | mitigate | 01-04/01-05 SUMMARY: no `settings put`, `cmd device_state`, `logcat -c` | closed |
| T-01-07 | Tampering | spike left in repo, build or phone | medium | mitigate | `spike-glass/` absent, no spike include in settings, no Haze in catalog; phone uninstall confirmed in 01-UAT.md test 1 (pass) | closed |
| T-01-08 | Tampering | .spec/01-design.md outside token regions | high | mitigate | integrity hash `778b36d4…` checked before/after (01-06, 01-07 SUMMARY) | closed |
| T-01-09 | Information disclosure | picks.txt / SpikePick log lines | low | accept | see Accepted Risks Log | closed |
| T-01-10 | Repudiation | §7 picks attributed to the user | medium | mitigate | picks taken from latest picks.txt line per key, listed in 01-06 SUMMARY | closed |
| T-01-11 | Spoofing | approval of token groups | high | mitigate | blocking human checkpoint; verbatim verdict "aprobar todo" quoted in 01-07 SUMMARY; ADR-103..107 only | closed |
| T-01-12 | Tampering | app/ (product code) | medium | mitigate | app guard grep = 0 | closed |
| T-01-13 | Information disclosure | adb reads (logcat, dumpsys, getprop) | medium | mitigate | filtered logcat (`-s` tag, `-T`), limited dumpsys; commands listed in 01-04 SUMMARY | closed |
| T-01-14 | Tampering | user's phone settings and logs | medium | mitigate | 01-04 SUMMARY: no `settings put`/`logcat -c`/`cmd device_state` | closed |
| T-01-15 | Repudiation | measurement numbers in the doc | low | mitigate | glass-motion.md §6.3 states every line comes from `summarize.py` | closed |
| T-01-16 | Information disclosure | adb logcat / file reads | medium | mitigate | 01-05 SUMMARY: SpikePick-filtered logcat, own picks.txt only | closed |
| T-01-17 | Tampering | user's phone settings | medium | mitigate | user toggled "Reducir animaciones" by hand; 01-05 SUMMARY: no `settings put` | closed |
| T-01-18 | Repudiation | conclusions and backend recommendation | low | mitigate | glass-motion.md §6.5 states all figures come from §6.3 `summarize.py` rows | closed |
| T-01-19 | Information disclosure | adb logcat / file reads | medium | mitigate | tag + session-start filtered logcat, own picks.txt only (01-06) | closed |
| T-01-20 | Tampering | .spec/01-design.md and .spec/decisions.md | high | mitigate | spec 01 hash and decisions.md lines 1–384 prefix hash `f13f0c61…` unchanged (01-07 SUMMARY) | closed |
| T-01-SC | Tampering | Gradle dependency dev.chrisbanes.haze:haze | high | mitigate | exact pin 1.7.2 during the phase; removed from catalog in 01-07 (no Haze reference left in build files) | closed |

*Status: open · closed · open — below high threshold (non-blocking)*
*Severity: critical > high > medium > low — only open threats at or above workflow.security_block_on count toward threats_open*
*Disposition: mitigate (implementation required) · accept (documented risk) · transfer (third-party)*

---

## Accepted Risks Log

| Risk ID | Threat Ref | Rationale | Accepted By | Date |
|---------|------------|-----------|-------------|------|
| AR-01-01 | T-01-09 | picks.txt and SpikePick log lines hold only spike choice keys/values (no user data) in the spike's app-specific dir; removed with the uninstall in plan 01-07 | plan 01-03 threat model (disposition: accept) | 2026-12-02 |

*Accepted risks do not resurface in future audit runs.*

---

## Security Audit Trail

| Audit Date | Threats Total | Closed | Open | Run By |
|------------|---------------|--------|------|--------|
| 2026-12-02 | 21 | 21 | 0 | /gsd-secure-phase (orchestrator, L1 grep-depth; auditor skipped per short-circuit rule) |

---

## Sign-Off

- [x] All threats have a disposition (mitigate / accept / transfer)
- [x] Accepted risks documented in Accepted Risks Log
- [x] `threats_open: 0` confirmed
- [x] `status: verified` set in frontmatter

**Approval:** verified 2026-12-02
