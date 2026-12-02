---
phase: "1"
slug: "glass-and-motion-research"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-12-01"
---

# Phase 1 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | none (docs + shell checks); `./gradlew` for the throwaway spike build |
| **Config file** | none — Wave 0 creates the doc skeleton and spike module |
| **Quick run command** | `grep`/`test` checks from the Per-Task map (under 1 s each) |
| **Full suite command** | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :spike-glass:assemblePerf :app:assembleDebug` plus the grep checks |
| **Estimated runtime** | ~120 seconds (Gradle), <1 s (grep) |

---

## Sampling Rate

- **After every task commit:** the relevant grep/test line (docs tasks) or `./gradlew :spike-glass:assemblePerf` (spike tasks)
- **After every plan wave:** full suite command plus `git diff --stat -- app/` empty
- **Before `/gsd-verify-work`:** all grep checks green, `:app:assembleDebug` builds with the spike removed, all five approval checkpoints recorded
- **Max feedback latency:** 120 seconds

---

## Per-Task Verification Map

Filled in by the planner/executor from the plans. Source checks (from 01-RESEARCH.md § Validation Architecture):

| Requirement | Behavior | Test Type | Automated Command | File Exists | Status |
|-------------|----------|-----------|-------------------|-------------|--------|
| RSRCH-01 | research doc exists | smoke | `test -f .spec/research/glass-motion.md` | ❌ W0 | ⬜ pending |
| RSRCH-01 | doc covers the four §8.1 areas | grep | four Spanish H2 headings present (Liquid Glass, vidrio esmerilado/Haze, Movimiento, Hápticos) | ❌ W0 | ⬜ pending |
| RSRCH-01 | Haze vs native numbers for both screens | grep | `grep -E "exterior"` and `grep -E "interior"` plus p50/p90/p95/p99 table | ❌ W0 | ⬜ pending |
| RSRCH-01 | spring conversion shown | grep | `grep -E "157[.,]9"` and `grep -E "stiffness\|rigidez"` | ❌ W0 | ⬜ pending |
| RSRCH-01 | haptic table with API levels | grep | `grep -E "CONFIRM"`, `grep -E "GESTURE_THRESHOLD_ACTIVATE"`, `grep -E "API 34"` | ❌ W0 | ⬜ pending |
| RSRCH-02 | token tables in spec 01 | grep | `grep -nE "glass\.blur\.\|glass\.tint\.\|space\.\|radius\.\|spring\.\|haptic\." .spec/01-design.md` | ✅ | ⬜ pending |
| RSRCH-02 | no product value fixed in code | grep | `git diff --stat -- app/` empty; no new `dampingRatio\|blurRadius\|HapticFeedbackConstants` in `app/src` | ✅ | ⬜ pending |
| RSRCH-02 | approvals recorded | grep | ADR-103+ in `.spec/decisions.md`; §13 Estado/date updated; §11 box checked | ✅ | ⬜ pending |
| D-05 | spike builds | build | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :spike-glass:assemblePerf` | ❌ W0 | ⬜ pending |
| D-05 | spike removed after approval | grep | `! test -d spike-glass && ! grep -q spike-glass settings.gradle.kts` | — | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `.spec/research/glass-motion.md` — skeleton with the four area headings, in Spanish
- [ ] `spike-glass/` module skeleton + `include(":spike-glass")` + catalog entries, buildable
- [ ] `spike-glass/scripts/measure.sh` (host side; deleted with the module, numbers copied into the doc first)

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Device connected over adb | D-04 | physical device | user connects the Z Fold 8 and confirms `adb devices` lists it |
| Spring / overscroll / haptic / noise feel | D-03, D-08, D-12 | user taste on device | spike session; user picks candidates; choices recorded in the doc |
| Per-group token approval | RSRCH-02, D-19 | user approval | one checkpoint per group: glass, spacing+radii, type, springs, haptics |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 120s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
