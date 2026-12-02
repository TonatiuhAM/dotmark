# Phase 1: Glass and Motion Research - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-12-01
**Phase:** 1-Glass and Motion Research
**Areas discussed:** Evidence: desk vs device, Motion personality, Glass look & Liquid Glass fidelity, Proposal format & approval

---

## Evidence: desk vs device

| Option | Description | Selected |
|--------|-------------|----------|
| Spike on my Z Fold | Throwaway spike, frame times on both screens | ✓ |
| Desk research only | Docs/benchmarks, secondhand perf claims | |
| Desk first, spike if unclear | Spike only if sources are inconclusive | |

**Device:** Free text: "Samsung Galaxy Z Fold 8 (El wide, no el ultra)". Options offered were Fold 7 / Fold 6 / older.

| Spike scope (multi) | Selected |
|---|---|
| Blur perf (Haze vs native) | ✓ |
| Spring feel test | ✓ |
| Haptics test | ✓ |
| Glass look variants | ✓ |

| Measuring | Selected |
|---|---|
| I run adb, you read output | ✓ |
| I report by hand | |
| You decide | |

| Spike home | Selected |
|---|---|
| Separate `spike-glass/` module, deleted after | ✓ |
| Separate module, kept in repo | |
| Outside the repo | |

---

## Motion personality

| Spring basis | Selected |
|---|---|
| iOS-mapped springs | ✓ |
| Material 3 Expressive MotionScheme | |
| Hybrid | |

| Bounciness | Selected |
|---|---|
| Subtle overshoot (iOS .snappy) | ✓ |
| Playful (iOS .bouncy) | |
| Decide in the spike | |

| Overscroll | Selected |
|---|---|
| Research both, I pick in spike | ✓ |
| Android stretch | |
| iOS rubber-band | |

| Reduce motion | Selected |
|---|---|
| Critically damped, shorter | ✓ |
| Crossfade only | |
| You decide | |

| Haptics | Selected |
|---|---|
| Crisp and light | ✓ |
| Differentiated per moment | |
| Pick in spike | |

---

## Glass look & Liquid Glass fidelity

| Glass edge | Selected |
|---|---|
| Specular rim | ✓ |
| Flat hairline border | |
| Compare both in spike | |

| Noise | Selected |
|---|---|
| Compare in spike | ✓ |
| Yes, subtle | |
| No | |

| Refraction | Selected |
|---|---|
| Document only | ✓ |
| Also prototype in spike | |

| Legibility | Selected |
|---|---|
| Legibility first | ✓ |
| Transparency first | |
| Adaptive | |

| Press feedback | Selected |
|---|---|
| Scale + rim brighten | ✓ |
| Material ripple | |
| Compare in spike | |

---

## Proposal format & approval

| Proposal | Selected |
|---|---|
| One recommended value + rationale | ✓ |
| 2–3 options per group | |

| Approval | Selected |
|---|---|
| Per group, after a spike session | ✓ |
| All at once | |

| Token form | Selected |
|---|---|
| Tables in spec 01 only | ✓ |
| Spec tables + Kotlin token file | |

| Scale per screen | Selected |
|---|---|
| One scale for both | ✓ |
| Per window size class | |

---

## Claude's Discretion

- Profiling tool choice, spike UI structure, candidate spring/haptic sets, research doc structure.

## Deferred Ideas

None.
