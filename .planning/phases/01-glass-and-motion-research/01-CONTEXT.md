# Phase 1: Glass and Motion Research - Context

**Gathered:** 2026-12-01
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 1 = spec Fase 0 (`.spec/roadmap.md`, ADR-068, ADR-098). Deliver:

1. `.spec/research/glass-motion.md` covering the four research areas of `.spec/01-design.md` §8.1: Liquid Glass behavior, frosted glass in Compose (Haze vs `RenderEffect`), motion (iOS springs → Compose `spring(dampingRatio, stiffness)`, overscroll, durations), and haptics (`HapticFeedbackConstants` per moment, per-API alternatives).
2. Concrete proposed tokens (spacing, radii, type scale, opacities, springs, haptics) written into `.spec/01-design.md` §3.1, §5, §6, §8.
3. User approval of those tokens. Then spec 01's Estado/date are updated and the decision is registered in `.spec/decisions.md` (CLAUDE.md rule 5).

Evidence comes from desk research plus a throwaway on-device spike (see D-01..D-05). **No product code** is written in this phase. No glass, spacing, typography, spring or haptic value is fixed in `app/` (RSRCH-02).

Language: the research doc and the spec 01 edits are written in **Spanish**, like the rest of `.spec/`.

</domain>

<decisions>
## Implementation Decisions

### Evidence and spike
- **D-01:** Back the Haze vs native (`Modifier.blur`/`RenderEffect`) comparison with a **throwaway spike measured on the real device**, not desk research alone.
- **D-02:** Target device: **Samsung Galaxy Z Fold 8, the wide model (not the Ultra)**. Measure on both the outer and the inner screen. The wide outer screen is the main outer-screen reference.
- **D-03:** The spike covers four tests: (a) blur performance, Haze vs native, with a glass rail/sheet over a long scrolling list, on both screens; (b) spring feel, with candidate springs side by side (rail hide/show, sheet open, row reflow); (c) haptics, a button per candidate `HapticFeedbackConstants` value for each ADR-069 moment; (d) glass-look variants: blur radius, tint opacity, rim variants and noise on/off, in dark and light themes.
- **D-04:** Measurements: the user connects the phone over adb. The agent installs the spike and reads the frame-timing data (gfxinfo / Macrobenchmark / Perfetto, agent's choice) directly. Feel-based choices (springs, haptics, overscroll, noise) are made by the user in a spike session.
- **D-05:** The spike lives in a **separate Gradle module `spike-glass/`** with its own applicationId (e.g. `dev.tonatiuham.dotmark.spike`), so it installs next to the real app. It is **deleted once the tokens are approved**. The findings and numbers persist in `glass-motion.md`. Spike code is not product code. — **Reversibility:** reversible — just a module removal; only the research doc must keep the data.

### Motion
- **D-06:** Spring tokens are **iOS-mapped**: take the iOS/SwiftUI reference springs (response + dampingFraction for smooth/snappy/bouncy) and convert them to Compose `dampingRatio`/`stiffness`. Do not base them on M3 Expressive `MotionScheme`. The research must show the conversion.
- **D-07:** "Bouncy" (rail hide/show, sheet open) means a **subtle overshoot**, like iOS `.snappy`: a small, quick settle, never wobbly.
- **D-08:** Overscroll: **research both** Android stretch and an iOS-style rubber band (custom `OverscrollEffect`). Show both in the spike and let the user pick. The doc records the trade-offs.
- **D-09:** Reduce motion (system preference): springs become **critically damped and shorter** along the same paths. Scale/slide become crossfades wherever movement isn't needed to understand the change.
- **D-10:** Haptic character: **crisp and light** (short clicks/ticks, like iOS's light impact) for the four ADR-069 moments (check, swipe threshold, migrate, ritual decision). Map each to `HapticFeedbackConstants` with fallbacks per API level from minSdk 31.

### Glass look and Liquid Glass fidelity
- **D-11:** Glass edge (spec 01 §3.1 "borde o brillo sutil"): **specular rim**, a thin gradient highlight that is stronger on the top edge and fades around the corners. No refraction.
- **D-12:** Noise/grain: **compare with and without in the spike**; the user decides visually.
- **D-13:** Refraction/lens: **document only**. Explain how Apple's lens works and what an AGSL `RuntimeShader` version would cost, as background. No prototype and no refraction tokens (ADR-022 fixes frosted glass).
- **D-14:** Over busy scrolling content, **legibility comes first**. Tint opacity must be high enough that text on the rail and sheets always keeps readable contrast (spec 01 §3.1), even at the cost of see-through.
- **D-15:** Touch feedback on glass controls (rail buttons, "+"): propose a **spring scale-down plus rim/tint brighten** on press (spec 01 §8.1 item 1, "interacción al tocar"). This is a proposal; it becomes part of spec 01 only through the user's approval of the motion group.

### Token proposal and approval
- **D-16:** Each token gets **one recommended value with its rationale and source**. Values the user decides in the spike (overscroll, noise) are recorded from that session.
- **D-17:** **One spacing/type scale for both screens.** The inner screen gains space through two panes (spec 14), not through larger tokens. No per-window-size-class token sets.
- **D-18:** Tokens are written as **named tables in spec 01** (§3.1 glass, §5 type, §6 spacing and radii, §8 springs and haptics), e.g. `glass.blur.sheet`. No Kotlin token file in this phase; Phase 4/8 turn them into code.
- **D-19:** Approval is **per group, after a spike session**: glass, spacing + radii, type, springs, haptics. Spec 01 §13 Estado/date (and §11 "Existe `.spec/research/glass-motion.md` y sus tokens están aprobados") are updated only when **all** groups are approved. Each approval is recorded in `.spec/decisions.md` as a new ADR. — **Reversibility:** costly — once approved, Phase 4 and Phase 8 build on these values; changing them later means revisiting every glass/motion surface.

### Claude's Discretion
- Choice of profiling tool (gfxinfo vs Macrobenchmark vs Perfetto) and spike UI structure.
- Exact candidate spring set and candidate haptic constants per moment, within D-06/D-07/D-10.
- Structure and section order of `glass-motion.md`, as long as it covers §8.1 items 1–5.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project rules
- `CLAUDE.md` — spec-first rules: read order, no invented requirements, stop on contradictions, update spec Estado/ADR on completion.
- `.spec/README.md` — spec index; lists `research/glass-motion.md` as pending.
- `.spec/00-overview.md` — product goals (frosted glass, springs, haptics as an aesthetic goal).

### Phase scope
- `.spec/01-design.md` §3, §3.1, §5, §6, §8, §8.1, §11, §12, §13 — what the research must cover and where the tokens go.
- `.spec/roadmap.md` — Fase 0 definition and its done-when.
- `.planning/REQUIREMENTS.md` — RSRCH-01, RSRCH-02.
- `.planning/ROADMAP.md` — Phase 1 success criteria; Phase 8 consumes the approved tokens.

### Decisions
- `.spec/decisions.md` — ADR-004 (minSdk 31), ADR-022 (frosted, no blur on widgets), ADR-023 (Mocha, system font), ADR-066/067 (light theme, roles), ADR-068 (mandatory research), ADR-069 (haptic moments), ADR-076 (`GlassBackend` Haze + native), ADR-098 (research at project start), ADR-102 (tokens pending approval).

### Related specs
- `.spec/14-foldable-layout.md` — outer/inner layout, rail, screens menu; context for the spike scenes.
- `.spec/15-settings.md` — theme and accent selection (the spike shows dark and light).
- `.spec/references.md` — Haze and `Modifier.blur` documentation links.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- None for the research itself. `app/` is the stock Android Studio template (`MainActivity.kt`, `ui/theme/Color.kt`, `Theme.kt`, `Type.kt`).

### Established Patterns
- Gradle version catalog at `gradle/libs.versions.toml` (AGP 9.5.3, Kotlin 2.2.10, Compose BOM 2026.02.01). The spike module should use the same catalog; Haze is not a dependency yet.
- `app/build.gradle.kts`: minSdk 31, package `dev.tonatiuham.dotmark`.

### Integration Points
- `settings.gradle.kts` gets a temporary `include(":spike-glass")`, removed together with the module (D-05).
- Outputs touch only `.spec/research/glass-motion.md`, `.spec/01-design.md`, `.spec/decisions.md` (and `.spec/README.md` "Pendiente de crear").

</code_context>

<specifics>
## Specific Ideas

- Feel reference: iOS `.snappy` for "bouncy" moments; iOS light impact for haptics.
- Liquid Glass cues to keep: the specular rim and the touch response (scale + brighten). Cue to explain but not build: lens/refraction.
- The device is the Z Fold 8 **wide** model; the user called out specifically that it is not the Ultra.

</specifics>

<deferred>
## Deferred Ideas

None. The discussion stayed within phase scope. (Refraction via AGSL was explicitly kept as documentation only; adopting it would require revisiting ADR-022.)

</deferred>

---

*Phase: 01-glass-and-motion-research*
*Context gathered: 2026-12-01*
