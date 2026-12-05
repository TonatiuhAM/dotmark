# Phase 4: Outer-Screen App - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-12-04
**Phase:** 04-outer-screen-app
**Areas discussed:** Visual baseline, Gestures & undo gaps, Spec drift fixes, File picker

---

## Visual baseline

| Option | Description | Selected |
|--------|-------------|----------|
| Tokens now, glass later | Approved tokens in code, opaque surfaces behind a `GlassSurface` wrapper; Phase 8 adds blur | |
| Full glass now | Build `GlassBackend` with blur in Phase 4 | ✓ |
| Plain Material 3 | Stock M3; Phase 8 applies all tokens | |

**User's choice:** Full glass now.

| Option | Description | Selected |
|--------|-------------|----------|
| Same layout, stretched | Single list fills the inner screen until Phase 5 | ✓ |
| Same layout, width-capped | Centered with max width | |

| Option | Description | Selected |
|--------|-------------|----------|
| Native only, interface ready | Haze in Phase 8 | |
| Both now | Native default + Haze per ADR-076 | ✓ |

| Option | Description | Selected |
|--------|-------------|----------|
| All of §8 except overscroll | Rubber band stays in Phase 8 | |
| Full §8 catalogue | Including the custom rubber-band overscroll | ✓ |
| Only what Phase 4 criteria name | Rest in Phase 8 | |

| Option | Description | Selected |
|--------|-------------|----------|
| Yes, update both | ROADMAP boundary note 2 + STATE-01 wording + CONTEXT | ✓ |
| CONTEXT.md only | | |

**Notes:** Phase 8 is left with spec 01 §11 verification and fixes.

---

## Gestures & undo gaps

| Option | Description | Selected |
|--------|-------------|----------|
| No swipe in that direction | Unlisted swipes do nothing | ✓ |
| Treat as pending first | e.g. swipe right on `[x]` migrates | |

| Option | Description | Selected |
|--------|-------------|----------|
| Exactly what the spec lists | complete, migrate, cancel, delete | ✓ |
| Every state action | Also reverse toggles | |
| Also edits and creation | Any write | |

| Option | Description | Selected |
|--------|-------------|----------|
| Last action only | One notice at a time | |
| Multi-level stack | Several actions undoable in reverse order | ✓ |

| Option | Description | Selected |
|--------|-------------|----------|
| ~5 s, longer with TalkBack | Material long snackbar | ✓ |
| Until the next action | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Notice re-offers next | After an undo, a new notice for the next entry | ✓ |
| Stack for Ctrl+Z only | Deeper stack reachable only in Phase 7 | |

| Option | Description | Selected |
|--------|-------------|----------|
| File switch or process death | Survives fold/screens, ~20 cap, external change keeps it | ✓ |
| Also on external change | | |

---

## Spec drift fixes

| Option | Description | Selected |
|--------|-------------|----------|
| #2 Tag inheritance = union | 09-tags §3.1/§6, glossary | ✓ |
| #3 Each day's notes | 00-overview §3, 08-notes §2 | ✓ |
| #4 Ritual: done + exit | glossary | ✓ |
| #1, #5, #6 glossary | Migrar → tomorrow; widget minimum 2x2; copy same day | ✓ |

**User's choice:** All six corrections approved.

---

## File picker

| Option | Description | Selected |
|--------|-------------|----------|
| System picker → path | Document picker, URI resolved to a real path | ✓ |
| In-app glass file browser | Custom browser over real paths | |
| System picker, opens near last | With EXTRA_INITIAL_URI | |

| Option | Description | Selected |
|--------|-------------|----------|
| Extension .md only | Case-insensitive | ✓ |
| .md or .markdown | | |

---

## Claude's Discretion

- Plan decomposition, UI test strategy, Spanish UI strings from the specs, optimistic UI/rollback shape, navigation approach, discarded undo entry mid-chain, picker MIME filter and URI→path details.

## Deferred Ideas

- Undo for reverse toggles/edits/creation (declined).
- `.markdown` support (declined).
- In-app file browser (declined).
- Ctrl+Z on the undo stack → Phase 7.
