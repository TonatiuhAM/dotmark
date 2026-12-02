# Phase 1: Glass and Motion Research - Research

**Researched:** 2026-12-01
**Domain:** Android / Jetpack Compose glass (backdrop blur), spring motion, haptics, on-device frame-timing spike, design-token proposal (docs + spec edits, no product code)
**Confidence:** HIGH on stack compatibility, API facts, spring maths and haptic fallbacks (all verified this session by source reads and two probe builds); MEDIUM on token starting values (proposals to be tuned in the spike); LOW on Z Fold 8 device specifics (no device attached during research)

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Evidence and spike**
- **D-01:** Back the Haze vs native (`Modifier.blur`/`RenderEffect`) comparison with a **throwaway spike measured on the real device**, not desk research alone.
- **D-02:** Target device: **Samsung Galaxy Z Fold 8, the wide model (not the Ultra)**. Measure on both the outer and the inner screen. The wide outer screen is the main outer-screen reference.
- **D-03:** The spike covers four tests: (a) blur performance, Haze vs native, with a glass rail/sheet over a long scrolling list, on both screens; (b) spring feel, with candidate springs side by side (rail hide/show, sheet open, row reflow); (c) haptics, a button per candidate `HapticFeedbackConstants` value for each ADR-069 moment; (d) glass-look variants: blur radius, tint opacity, rim variants and noise on/off, in dark and light themes.
- **D-04:** Measurements: the user connects the phone over adb. The agent installs the spike and reads the frame-timing data (gfxinfo / Macrobenchmark / Perfetto, agent's choice) directly. Feel-based choices (springs, haptics, overscroll, noise) are made by the user in a spike session.
- **D-05:** The spike lives in a **separate Gradle module `spike-glass/`** with its own applicationId (e.g. `dev.tonatiuham.dotmark.spike`), so it installs next to the real app. It is **deleted once the tokens are approved**. The findings and numbers persist in `glass-motion.md`. Spike code is not product code. — **Reversibility:** reversible — just a module removal; only the research doc must keep the data.

**Motion**
- **D-06:** Spring tokens are **iOS-mapped**: take the iOS/SwiftUI reference springs (response + dampingFraction for smooth/snappy/bouncy) and convert them to Compose `dampingRatio`/`stiffness`. Do not base them on M3 Expressive `MotionScheme`. The research must show the conversion.
- **D-07:** "Bouncy" (rail hide/show, sheet open) means a **subtle overshoot**, like iOS `.snappy`: a small, quick settle, never wobbly.
- **D-08:** Overscroll: **research both** Android stretch and an iOS-style rubber band (custom `OverscrollEffect`). Show both in the spike and let the user pick. The doc records the trade-offs.
- **D-09:** Reduce motion (system preference): springs become **critically damped and shorter** along the same paths. Scale/slide become crossfades wherever movement isn't needed to understand the change.
- **D-10:** Haptic character: **crisp and light** (short clicks/ticks, like iOS's light impact) for the four ADR-069 moments (check, swipe threshold, migrate, ritual decision). Map each to `HapticFeedbackConstants` with fallbacks per API level from minSdk 31.

**Glass look and Liquid Glass fidelity**
- **D-11:** Glass edge (spec 01 §3.1 "borde o brillo sutil"): **specular rim**, a thin gradient highlight that is stronger on the top edge and fades around the corners. No refraction.
- **D-12:** Noise/grain: **compare with and without in the spike**; the user decides visually.
- **D-13:** Refraction/lens: **document only**. Explain how Apple's lens works and what an AGSL `RuntimeShader` version would cost, as background. No prototype and no refraction tokens (ADR-022 fixes frosted glass).
- **D-14:** Over busy scrolling content, **legibility comes first**. Tint opacity must be high enough that text on the rail and sheets always keeps readable contrast (spec 01 §3.1), even at the cost of see-through.
- **D-15:** Touch feedback on glass controls (rail buttons, "+"): propose a **spring scale-down plus rim/tint brighten** on press (spec 01 §8.1 item 1, "interacción al tocar"). This is a proposal; it becomes part of spec 01 only through the user's approval of the motion group.

**Token proposal and approval**
- **D-16:** Each token gets **one recommended value with its rationale and source**. Values the user decides in the spike (overscroll, noise) are recorded from that session.
- **D-17:** **One spacing/type scale for both screens.** The inner screen gains space through two panes (spec 14), not through larger tokens. No per-window-size-class token sets.
- **D-18:** Tokens are written as **named tables in spec 01** (§3.1 glass, §5 type, §6 spacing and radii, §8 springs and haptics), e.g. `glass.blur.sheet`. No Kotlin token file in this phase; Phase 4/8 turn them into code.
- **D-19:** Approval is **per group, after a spike session**: glass, spacing + radii, type, springs, haptics. Spec 01 §13 Estado/date (and §11 "Existe `.spec/research/glass-motion.md` y sus tokens están aprobados") are updated only when **all** groups are approved. Each approval is recorded in `.spec/decisions.md` as a new ADR. — **Reversibility:** costly — once approved, Phase 4 and Phase 8 build on these values; changing them later means revisiting every glass/motion surface.

### Claude's Discretion
- Choice of profiling tool (gfxinfo vs Macrobenchmark vs Perfetto) and spike UI structure.
- Exact candidate spring set and candidate haptic constants per moment, within D-06/D-07/D-10.
- Structure and section order of `glass-motion.md`, as long as it covers §8.1 items 1–5.

### Deferred Ideas (OUT OF SCOPE)
None. The discussion stayed within phase scope. (Refraction via AGSL was explicitly kept as documentation only; adopting it would require revisiting ADR-022.)
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| RSRCH-01 | `.spec/research/glass-motion.md` written, covering Liquid Glass behavior, frosted glass in Compose (Haze vs `RenderEffect`, perf on both Z Fold screens, blur radii, tint, noise, borders, scrolling lists), motion (iOS spring response/damping to Compose `spring(dampingRatio, stiffness)`, Android overscroll, durations) and haptics (`HapticFeedbackConstants` per moment, per-API alternatives) | Liquid Glass facts (Apple WWDC25-219 quotes), Haze 1.7.2 API + defaults, native backdrop pattern (compiled), measurement recipe (gfxinfo), spring formula (Apple doc numbers + Compose `SpringSimulation` source), overscroll API, haptic API-level table + androidx fallback table |
| RSRCH-02 | Resulting tokens (spacing, radii, type scale, opacities, springs) written into spec 01 (§3.1, §5, §6, §8) and approved by the user; no value fixed in code before approval | Starting-value candidates with contrast maths for opacity, M3 baseline for type, 4dp grid for spacing, converted spring table; approval gate procedure (per group, ADR per group, Estado update only when all approved) |
</phase_requirements>

## Project Constraints (from CLAUDE.md)

Directives that bind this phase (treated as locked, same authority as CONTEXT.md):
- `.spec/` is the **single source of truth**. Read order before touching a section: `.spec/README.md`, `.spec/00-overview.md`, `.spec/01-design.md`, then the section's spec.
- **No spec, no code.** (Here the spec exists: spec 01. The spike is throwaway, not product code; D-05.)
- **Contradictions: stop and ask.** Do not choose "the most reasonable" on your own. Two tensions are flagged in Open Questions (D-07 vs ADR-065 "bouncy"; D-06 wording "response + dampingFraction" vs Apple's native `duration + bounce` presets).
- **Open questions block.** Spec 01 §12 says "Ninguna por ahora"; nothing blocks.
- **Update the spec on completion:** Estado + date, tick acceptance criteria (`- [x]`), new decisions in `.spec/decisions.md` (next free number is **ADR-103**; last is ADR-102), move resolved questions.
- **Never invent requirements.** Every spike scene and every token must trace to spec 01 §3.1/§5/§6/§8/§8.1 or a CONTEXT.md decision. Anything else is an open question.
- The deliverable and the spec 01 edits are written in **Spanish**; this research is English.
- Markdown integrity rules (03/04) are irrelevant to this phase (no file I/O code is written).

## Summary

The phase is a documentation-and-decision phase with one throwaway code artifact. The stack needed for the spike is fully compatible with the project's pinned toolchain: **Haze 1.7.2** compiles and resolves cleanly against Compose BOM 2026.02.01 (Compose 1.10.4), Kotlin 2.2.10 and AGP 9.5.3 (verified this session by building a scratch copy of the project, see Sources). Haze **2.0.x/2.1.0 must not be used**: their POMs depend on Kotlin stdlib 2.4.20/2.4.21 and Compose 1.12.x, which the pinned toolchain cannot read. The "native" alternative is also verified to compile on the same stack: `rememberGraphicsLayer()` + `GraphicsLayer.renderEffect = BlurEffect(...)` is the backdrop-blur recipe, because `Modifier.blur` only blurs the composable's own content and is a no-op below API 31.

The lightest viable measurement is **`adb shell dumpsys gfxinfo <pkg> framestats` driven by a scripted auto-scroll inside the spike**, run against a non-debuggable `perf` build type of the spike (verified: `initWith(release)` + debug signing + `<profileable android:shell="true"/>` assembles an installable APK on AGP 9.5.3). Macrobenchmark needs a second `com.android.test` module, a matching benchmark variant, UiAutomator scripting and a library dependency set; it adds weight with no benefit for a one-off A/B of two blur backends. Perfetto is the escape hatch when a frame-time number needs explaining.

The motion maths is settled and cheap to show in the doc: SwiftUI springs are defined by `duration` (0.5 s default) and `bounce` (`.smooth` 0, `.snappy` 0.15, `.bouncy` 0.3, all Apple-documented). With mass 1, Compose `stiffness = (2π/duration)²` = **157.9** and `dampingRatio = 1 − bounce` = **1.00 / 0.85 / 0.70**, which reproduces Apple's own documented example (duration 0.5, bounce 0.3 gives stiffness 157.9, damping 17.6). Compose's `SpringSimulation` is mass-1 (`naturalFreq = sqrt(stiffness)`), so the conversion is exact. Important finding for D-07: iOS `.snappy` overshoots only ~0.6 %, essentially invisible; iOS `.bouncy` overshoots ~4.6 %. The spike must offer intermediate candidates (ζ 0.75-0.80) so the user can pick the "subtle but visible" bounce ADR-065 and D-07 ask for.

**Primary recommendation:** Build `spike-glass/` with Haze 1.7.2 plus a ~60-line native `GraphicsLayer` backend behind one tiny interface, a scripted auto-scroll harness, and four scenes (blur perf, springs, haptics, look variants). Measure with `dumpsys gfxinfo ... framestats` on a `perf` build on both screens at a fixed refresh rate, then write `glass-motion.md` and the token tables in spec 01, and gate each token group on explicit user approval before touching Estado.

## Architectural Responsibility Map

This is a single-process Android client; "tiers" here are the layers that own each capability.

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Backdrop blur (glass) | Compose render layer (GraphicsLayer / RenderEffect, RenderThread) | Haze library (wraps the same primitives) | Blur runs in the GPU render pipeline, not in app logic; the backend sits behind the future `GlassBackend` seam (ADR-076) |
| Tint, rim, noise, radii | Compose UI (draw modifiers, `Brush`) | Tokens in spec 01 | Pure drawing; values live in spec tables (D-18), code only in Phase 4/8 |
| Spring motion | Compose animation (`spring()`, `Animatable`) | Spec 01 §8 token table | Animation specs are UI-layer; reduce-motion is read from system settings |
| Haptics | Android `View.performHapticFeedback` (via Compose `LocalHapticFeedback` or `ViewCompat`) | System haptic settings (user/OEM) | Platform service decides actual waveform; OEM (Samsung) may differ from AOSP |
| Overscroll | Compose foundation `OverscrollEffect` | Platform `EdgeEffect` (stretch on API 31+) | Effect is attached to the scrollable; custom effect is a Compose `Modifier.Node` |
| Frame-timing measurement | Host machine (adb + shell scripts) | Device `gfxinfo` / Perfetto services | No product code; data collected from the OS compositor stats |
| Token definition and approval | `.spec/` docs (human review) | `.spec/decisions.md` ADRs | D-18/D-19: tokens are documents until Phase 4/8 |
| Reduce-motion detection | Android Settings (`ANIMATOR_DURATION_SCALE`) | Compose `MotionDurationScale` | Compose already reads the setting; custom behavior (D-09) must read it too |

## Standard Stack

### Core (spike module only; nothing is added to `app/`)

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `dev.chrisbanes.haze:haze` | **1.7.2** (2026-02-10) | Backdrop blur (`hazeSource` / `hazeEffect`, `HazeStyle`, `HazeTint`, noise) | User-chosen in ADR-076 and `.spec/references.md`. Last 1.x release, built against Compose 1.10.0 and Kotlin stdlib 2.2.21; compiled and resolved on this repo's toolchain in a scratch build |
| Compose BOM `androidx.compose:compose-bom` | 2026.02.01 (= Compose ui/foundation/animation **1.10.4**, material3 **1.4.0**) | UI, `GraphicsLayer`, `BlurEffect`, springs, overscroll | Already pinned in `gradle/libs.versions.toml` (`composeBom = "2026.02.01"`) |
| AGP / Kotlin | 9.5.3 / 2.2.10 | Build | Already pinned (`agp = "9.5.3"`, `kotlin = "2.2.10"`); the spike reuses the same aliases |
| `androidx.compose.foundation:foundation` | 1.10.4 via BOM | `OverscrollEffect`, `overscroll`, `rememberOverscrollEffect`, `LazyColumn` | Needed explicitly by the spike (the app only has `ui`, `ui-graphics`, `material3`) |

Verified facts (each read or run this session):
- BOM mapping: `compose-bom-2026.02.01.pom` lists `ui`, `foundation`, `animation`, `runtime`, `ui-graphics` at `1.10.4` and `material3` at `1.4.0` [VERIFIED: dl.google.com/android/maven2/androidx/compose/compose-bom/2026.02.01/compose-bom-2026.02.01.pom].
- Haze 1.7.2 POM: depends on `org.jetbrains.compose.ui:ui:1.10.0` and `kotlin-stdlib:2.2.21` [VERIFIED: repo1.maven.org/maven2/dev/chrisbanes/haze/haze-android/1.7.2/haze-android-1.7.2.pom].
- Haze 2.0.0 POM: `ui-android:1.12.0`, `kotlin-stdlib:2.4.20`; Haze 2.1.0 POM: `ui-android:1.12.2`, `kotlin-stdlib:2.4.21` [VERIFIED: same host, `haze-android-2.0.0.pom`, `haze-android-2.1.0.pom`]. A Kotlin 2.2.10 compiler cannot read 2.4.x metadata, so 2.x requires a toolchain upgrade that is out of scope.
- Scratch-build proof: a copy of the repo with `implementation(libs.haze)` (`haze = "1.7.2"`) and a composable using `rememberHazeState()`, `Modifier.hazeSource(state)`, `Modifier.hazeEffect(state = state, style = HazeStyle(backgroundColor=..., tint=HazeTint(...), blurRadius=24.dp, noiseFactor=0.05f))` compiled with `:app:compileDebugKotlin` (exit 0, `ProbeKt.class` produced) [VERIFIED: probe build under the session scratchpad].

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Perfetto (on-device `perfetto` + ui.perfetto.dev) | system | Explain a bad frame-time number | Only if a gfxinfo number needs a cause; no code or dependency |
| `androidx.compose.material3:material3` | 1.4.0 via BOM | Baseline `Typography()` to start the type-scale proposal; `Text`, `Button` in spike UI | Spike UI and type baseline |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Haze 1.7.2 | Haze 2.1.0 (`haze-blur`, `haze-glass`) | 2.x brings a Glass module with real refraction/rim (Liquid-Glass-like) but needs Kotlin 2.4.21 + Compose 1.12.2 [VERIFIED POM]. Out of scope for this toolchain; record as background for D-13 and as a future ADR-076/ADR-022 revisit |
| gfxinfo framestats | Macrobenchmark `FrameTimingMetric` | Needs a `com.android.test` module, a `benchmark` variant on both modules, UiAutomator, `ProfilerInstaller`; repeatable and CI-friendly but heavy for a throwaway A/B [CITED: developer.android.com/topic/performance/benchmarking/macrobenchmark-overview] |
| gfxinfo framestats | JankStats (in-app) | In-app library, it would put measurement code in the spike; gfxinfo needs none |
| Haze | `skydoves/cloudy` and other community blur libs | Not in the spec or ADR-076; do not add (never invent requirements) |

**Installation (spike module):**
```kotlin
// gradle/libs.versions.toml additions (spike only, removed with the module)
// [versions]   haze = "1.7.2"
// [libraries]  haze = { group = "dev.chrisbanes.haze", name = "haze", version.ref = "haze" }
//              androidx-compose-foundation = { group = "androidx.compose.foundation", name = "foundation" }
```
`settings.gradle.kts` gets `include(":spike-glass")` (D-05, removed with the module). Do **not** declare repositories in the module: `settings.gradle.kts` sets `RepositoriesMode.FAIL_ON_PROJECT_REPOS` and already provides `google()` and `mavenCentral()` [VERIFIED: settings.gradle.kts:17-22].

**Version verification:** Maven Central metadata lists `1.7.3` as the last 1.x tag in the version list and `2.1.0` (2026-11-02) as latest; CHANGELOG shows 1.7.2 dated 2026-02-10 ("Update Compose Multiplatform to 1.10.0") [VERIFIED: repo1.maven.org/maven2/dev/chrisbanes/haze/haze/maven-metadata.xml, chrisbanes/haze CHANGELOG.md]. The probe compiled against **1.7.2**. `1.7.3` exists in the metadata but its dependency set was not inspected this session; stay on 1.7.2 unless the executor re-runs the compile check.

## Package Legitimacy Audit

| Package | Registry | Age | Downloads | Source Repo | Verdict | Disposition |
|---------|----------|-----|-----------|-------------|---------|-------------|
| `dev.chrisbanes.haze:haze` 1.7.2 | Maven Central | ~2 yrs (1.0.0 on 2024-11-07 per CHANGELOG) | n/a (Maven Central exposes no weekly counts) | github.com/chrisbanes/haze (Apache-2.0 SPDX headers in source) | Seam not applicable (see note) | Approved: named in `.spec/references.md` and ADR-076 (user decision), POM and source read, compiled in a scratch build |

**Note on the seam:** `gsd-tools query package-legitimacy check` only supports the `npm|pypi|crates` ecosystems. Running it for the Maven group returned `SLOP` ("does-not-exist") because it looked the name up on npm; that is a wrong-ecosystem false positive and is **not** a finding about Haze. Legitimacy evidence used instead: the package is in the project's own spec (a user-approved source), the Maven Central POM and metadata exist, the source repository matches, and the artifact compiled in this repo's toolchain.

**Packages removed due to SLOP verdict:** none
**Packages flagged as suspicious:** none. No other new external package is needed (Compose artifacts come through the already-pinned BOM).

## Architecture Patterns

### System Architecture Diagram

```
                    HOST (Linux, adb 37.0.0p1, JBR JDK 25 via JAVA_HOME)
 ┌──────────────────────────────────────────────────────────────────────────┐
 │ ./gradlew :spike-glass:assemblePerf  ->  spike-glass-perf.apk            │
 │ adb install ->  dev.tonatiuham.dotmark.spike (next to the real app)      │
 │ measure.sh:  adb shell dumpsys gfxinfo <pkg> reset                       │
 │              adb shell am start ... --es scene blur --es backend haze    │
 │              (scripted auto-scroll runs inside the spike, N seconds)     │
 │              adb shell dumpsys gfxinfo <pkg> framestats  -> *.txt        │
 │              python3 -I summarize.py  -> p50/p90/p95/p99 + janky %       │
 └───────────────┬──────────────────────────────────────────────────────────┘
                 │ numbers + user notes
                 v
 ┌─────────────────────────────────────┐        ┌───────────────────────────┐
 │ SPIKE APP (Z Fold 8 wide)            │        │ USER (hands-on session)   │
 │  Scene A  Blur perf: LongList        │<-------│ feel: springs, haptics,   │
 │    GlassBackend{Haze | Native}       │        │ overscroll, noise, rim    │
 │    over LazyColumn (scripted scroll) │        │ picks per token group     │
 │  Scene B  Springs side by side       │        └────────────┬──────────────┘
 │  Scene C  Haptic button grid         │                     │
 │  Scene D  Look variants (r, tint,    │                     v
 │           rim, noise; dark/light)    │        ┌───────────────────────────┐
 │  Overscroll toggle: stretch|rubber   │        │ glass-motion.md (Spanish) │
 └──────────────────────────────────────┘        │ + spec 01 token tables    │
        both screens: outer (wide) + inner       │ + ADR per approved group  │
                                                 └───────────────────────────┘
```

### Recommended Project Structure

```
spike-glass/                      # THROWAWAY, deleted after approval (D-05)
├── build.gradle.kts              # same plugin aliases as :app; applicationId ...dotmark.spike
├── .gitignore                    # /build  (mirror app/.gitignore)
├── src/main/AndroidManifest.xml  # <profileable android:shell="true"/>, launcher activity, no permissions
├── src/main/java/dev/tonatiuham/dotmark/spike/
│   ├── SpikeActivity.kt          # scene router from intent extras (adb-launchable)
│   ├── Backend.kt                # tiny interface: Haze impl + Native impl (spike-local, NOT the real GlassBackend)
│   ├── SceneBlur.kt              # long list + glass rail + glass sheet + auto-scroll harness
│   ├── SceneSprings.kt           # candidate springs side by side
│   ├── SceneHaptics.kt           # one button per candidate constant per ADR-069 moment
│   ├── SceneLook.kt              # radius/tint/rim/noise variants, dark + light
│   └── Overscroll.kt             # RubberBandOverscrollEffect (custom) vs platform stretch
└── scripts/                      # measure.sh, summarize.py (host side)
```

Deleting the module also means removing `include(":spike-glass")` from `settings.gradle.kts` and the `haze` catalog entries.

### Pattern 1: Haze 1.7.2 backdrop (spike "Haze" backend)

**What:** One `HazeState`; mark the scrolling content as `hazeSource`, put `hazeEffect` on the glass surface.
**When to use:** Backend A of Scene A and the look scene.
**Example:**
```kotlin
// Source: chrisbanes/haze 1.7.2 docs/usage.md + HazeStyle.kt (read this session); compiled in scratch build
val hazeState = rememberHazeState()
Box {
    LazyColumn(Modifier.fillMaxSize().hazeSource(hazeState)) { /* long list */ }
    Box(
        Modifier
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xFF1E1E2E),              // Base: opaque underlay
                    tint = HazeTint(Color(0xFF313244).copy(alpha = 0.72f)), // Surface0 tint
                    blurRadius = 24.dp,
                    noiseFactor = 0.0f,                                // compare 0.0 vs ~0.05 vs default 0.15
                ),
            )
            .clip(RoundedCornerShape(24.dp)),
    )
}
```
Defaults verified in `HazeDefaults`: `blurRadius = 20.dp`, `noiseFactor = 0.15f`, `tintAlpha = 0.7f` (tint is `color.copy(alpha = color.alpha * 0.7)`), `HazeTint.DefaultBlendMode = BlendMode.SrcOver` [VERIFIED: haze 1.7.2 `Haze.kt`, `HazeStyle.kt` read this session]. Style resolution precedence: `HazeEffectScope` lambda, then the `style` argument, then `LocalHazeStyle` [CITED: haze 1.7.2 docs/usage.md].

### Pattern 2: Native backdrop (spike "Native" backend)

**What:** `Modifier.blur` blurs the composable's own content, so it cannot produce a backdrop (it would blur the glass panel itself, not what lies behind it) [CITED: developer.android.com `blur.modifier`: "Draws content blurred with the specified radius", "Usage of this API renders the corresponding composable into a separate graphics layer"; "effect is only supported on Android 12 and above ... ignored on older"]. The native backdrop recipe records the scrolling content into a `GraphicsLayer`, then each glass surface draws a translated copy of that layer into its own `GraphicsLayer` that carries a `BlurEffect` render effect, clipped to the glass shape.
**Example (compiles on Kotlin 2.2.10 / Compose 1.10.4):**
```kotlin
// Source: scratch build NativeProbe.kt, compiled this session (androidx.compose.ui.graphics.layer.*, BlurEffect)
@Composable fun NativeBackdropHost(content: @Composable (GraphicsLayer) -> Unit) {
    val sourceLayer = rememberGraphicsLayer()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().drawWithContent {
            sourceLayer.record { this@drawWithContent.drawContent() }
            drawLayer(sourceLayer)
        }) { /* the scrolling list */ }
        content(sourceLayer)            // glass surfaces
    }
}

@Composable fun GlassNative(source: GraphicsLayer, modifier: Modifier = Modifier) {
    val blurLayer = rememberGraphicsLayer()
    var pos by remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(24.dp)
    Box(modifier
        .onGloballyPositioned { pos = it.positionInRoot() }
        .drawWithContent {
            blurLayer.renderEffect = BlurEffect(24.dp.toPx(), 24.dp.toPx(), TileMode.Clamp)
            blurLayer.record { translate(-pos.x, -pos.y) { drawLayer(source) } }
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = (outline as? Outline.Rounded)?.let { Path().apply { addRoundRect(it.roundRect) } }
            if (path != null) clipPath(path) { drawLayer(blurLayer); drawRect(Color(0xB8313244)) }
            drawContent()
        })
}
```
Caveats the doc must record: `positionInRoot` is read in a draw callback via a state, so a moving glass surface invalidates; Haze solves this and handles API 31/32 `RenderNode` invalidation quirks that this sketch does not (see Pitfall 4). The spike's native backend is for measuring only, not a production candidate yet.

### Pattern 3: Measurement recipe (lightest viable)

1. Build the spike `perf` variant (non-debuggable, release-like). Debug builds distort Compose timing; Macrobenchmark's own guidance is "non-debuggable and preferably with minification on ... a copy of the release variant ... signed locally with debug keys" [CITED: macrobenchmark-overview].
2. Pin the conditions: screen on and unlocked, battery saver off, same brightness, **fixed refresh rate** (Samsung: motion smoothness set to standard/adaptive consistently across runs), same thermal state (idle 2-3 min between runs), airplane mode optional.
3. For each (screen in {outer, inner}) x (backend in {none baseline, haze, native}) x (scenario): `adb shell dumpsys gfxinfo <pkg> reset`, launch scene (intent extras choose backend), scripted auto-scroll runs `N` seconds (an in-app `LaunchedEffect` looping `listState.animateScrollBy(...)`; no need for `adb shell input swipe`), then `adb shell dumpsys gfxinfo <pkg> framestats`. The framestats output prints its own header line of column names; parse by header, do not hard-code indices. Total frame time = `FRAME_COMPLETED - INTENDED_VSYNC`; drop the first ~1 s (warm-up) and frames with the legitimately-janky flag set [ASSUMED: column semantics per the AOSP gfxinfo docs; verify against the header the device prints].
4. Report p50/p90/p95/p99 frame time, count over one vsync period (8.3 ms at 120 Hz, 16.7 ms at 60 Hz), and janky %, per (screen, backend). Haze's own published P90 numbers are a sanity reference (Pixel 6, Scaffold 7.5 ms disabled vs 9.7 ms enabled) [CITED: haze 1.7.2 docs/performance.md]; do not treat them as device truth.
5. If a number needs explaining: `adb shell perfetto -o /data/misc/perfetto-traces/t.pftrace -t 10s gfx view sched freq` then open in ui.perfetto.dev. The spike manifest's `<profileable android:shell="true"/>` makes this possible on the non-debuggable build [CITED: macrobenchmark-overview on profileable].

Verified build recipe (AGP 9.5.3, scratch build `:app:assemblePerf` produced `app-perf.apk`):
```kotlin
buildTypes {
    release { optimization { enable = true; packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") } }
    create("perf") {
        initWith(getByName("release"))
        signingConfig = signingConfigs.getByName("debug")
        matchingFallbacks += listOf("release")
    }
}
```
(the `release { optimization {...} }` shape is copied from `app/build.gradle.kts:22-29`, which the executor read; the `perf` block is the part verified by the probe.)

### Pattern 4: iOS spring to Compose conversion

```kotlin
// Source: Apple SwiftUI Spring docs (duration 0.5, bounce 0.3 -> stiffness 157.9, damping 17.6, mass 1);
//         Compose SpringSimulation.kt (naturalFreq = sqrt(stiffness), c = 2*naturalFreq*dampingRatio)
fun springFromIos(duration: Float, bounce: Float): SpringSpec<Float> {
    val stiffness = (2f * PI.toFloat() / duration).let { it * it }   // mass = 1
    val dampingRatio = 1f - bounce                                    // bounce >= 0
    return spring(dampingRatio = dampingRatio, stiffness = stiffness)
}
// response/dampingFraction form (D-06 wording): response == duration, dampingFraction == dampingRatio.
```

### Pattern 5: Press feedback on glass controls (D-15)

A `Modifier.Node` or `Indication` that collects the `InteractionSource`, animates a scale (about 0.94-0.97) with a stiff spring on press and releases with the `.snappy`-like spring, and brightens the rim/tint alpha by a few points. Official pattern: custom `IndicationNodeFactory` + `Modifier.Node` (`DrawModifierNode`) using `Animatable(1f)` with `spring()`; always call `drawContent()` [CITED: developer.android.com handling-interactions, "Replace effect with an Indication"].

### Pattern 6: Rubber-band overscroll (D-08, custom)

Implement `OverscrollEffect` (`applyToScroll`, `applyToFling`, `isInProgress`, `node`). The official sample `OffsetOverscrollEffect` is a working base: it offsets content by `overscrollDelta.y * 0.1f` and springs back with `spring()` on fling [CITED: developer.android.com `OverscrollEffect` reference]. Attach with `Modifier.overscroll(effect)` and pass as `overscrollEffect` to `LazyColumn`. Replace the linear factor with the UIKit-style rubber band `offset = (1 - 1 / (x * c / d + 1)) * d` with `c = 0.55` [ASSUMED: widely cited UIScrollView approximation, not Apple-documented]. Compose's platform default on API 31+ is the platform stretch effect (`StretchOverscrollNode` is `@RequiresApi(Build.VERSION_CODES.S)`, glow on older) [VERIFIED: AndroidOverscroll.android.kt:69-70, 158]. Disabling or swapping is done with `LocalOverscrollFactory` (the old `LocalOverscrollConfiguration` is deprecated) [CITED: foundation package summary].

### Anti-Patterns to Avoid
- **`Modifier.blur` on the glass panel to get frosted glass:** blurs the panel's own content, not the backdrop; it is also silently ignored below API 31.
- **Measuring on a debug build or on the emulator:** Macrobenchmark refuses emulators and debuggable targets for this reason [CITED: macrobenchmark-overview].
- **Hard-coding a tint opacity without a contrast check:** spec 01 §3.1 requires legible contrast over whatever is below (D-14). Use the contrast method below.
- **Building one Haze `HazeState` per glass surface over the same list:** one shared state, one `hazeSource` on the list.
- **Fixing any value in `app/`:** RSRCH-02 forbids it until approval; spike code lives only in `spike-glass/`.
- **Importing the throwaway backend into `app/` later:** Phase 8 writes the real `GlassBackend` fresh; spike code is not product code.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Backdrop blur incl. positioning, source tracking, tint, noise, SDK 31 invalidation quirks | A full custom backdrop pipeline for the "Haze" arm | Haze 1.7.2 | Handles pre-draw invalidation on API 31/32, noise texture, edge treatment; the hand-written native pipeline in Pattern 2 is a deliberately minimal baseline for comparison only |
| Frame-time collection and percentile summary | Custom frame-callback instrumentation in the spike | `dumpsys gfxinfo framestats` plus a 30-line parser | OS already records per-frame timestamps; no code in the app |
| SwiftUI spring numbers | Eyeballing "feels like iOS" | The duration/bounce to stiffness/damping formula (Apple numbers, Compose mass-1 source) | Exact and reproducible; the doc can show the arithmetic |
| iOS-style haptic waveforms | `VibrationEffect.Composition` custom waveforms and a `VIBRATE` permission | `View.performHapticFeedback(HapticFeedbackConstants.*)` / Compose `LocalHapticFeedback` | Respects the user's system haptic settings, no permission, OEM-tuned; androidx already maps newer constants to older ones |
| Reduce-motion detection | Own settings plumbing | Read `Settings.Global.ANIMATOR_DURATION_SCALE` (Compose itself does, via `MotionDurationScale`) | Same source of truth the platform "Remove animations" toggle writes |
| Android edge stretch | Reimplementing stretch | Compose default `rememberOverscrollEffect()` | Platform effect on API 31+ |
| Contrast calculation | Eyeballing legibility | WCAG relative-luminance formula (script below) | Gives a defensible minimum tint opacity for D-14 |
| Refraction/lens | An AGSL `RuntimeShader` prototype | Nothing in this phase (D-13: document only) | Out of scope; ADR-022 fixes frosted glass |

**Key insight:** every "hard" piece here already has a platform or library primitive; the phase's real output is the numbers and the user's decisions, not new rendering code.

## Runtime State Inventory

Not applicable: this is not a rename/refactor/migration phase. No runtime state is touched. (The only persistent footprints are the spike APK installed on the user's phone, removed with `adb uninstall dev.tonatiuham.dotmark.spike`, and the temporary `include(":spike-glass")` in `settings.gradle.kts`.)

## Findings to Feed `glass-motion.md`

### 1. Liquid Glass behavior (RSRCH-01 item 1)

Sources: Apple "Meet Liquid Glass" (WWDC25 session 219) and "Applying Liquid Glass to custom views" [CITED: developer.apple.com/videos/play/wwdc2025/219/, developer.apple.com/documentation/swiftui/applying-liquid-glass-to-custom-views].

| Behavior | What Apple says (quoted) | dotmark decision |
|----------|--------------------------|------------------|
| Lensing / refraction | "this new set of materials dynamically bends, shapes, and concentrates light in real time" | Document only (D-13). AGSL `RuntimeShader` could displace backdrop samples near the shape edge; cost = an extra full-resolution shader pass per surface, API 33+ only for `RuntimeShader`, and it is what Haze 2.x `haze-glass` implements (needs the Kotlin 2.4 toolchain). No tokens. |
| Specular highlights | "Light sources inside of this environment shine on the material producing highlights that respond to geometry" | Specular rim (D-11): thin gradient stroke, brighter on the top edge, fading round corners; static (no motion/gyro response). |
| Adaptivity | "independently switch between light and dark"; shadow "increases the opacity of its shadow when it is over text" | Approximated by theme-specific tint opacity (dark vs light tables) plus a small shadow-over-text boost is NOT proposed (not in spec). |
| Morphing / materialization | "Liquid Glass dynamically morphs between the controls"; objects "materialize in and out by gradually modulating the light bending and lensing" | Not reproducible without lensing; approximated by spring scale + fade from the origin element (spec 01 §8: "Escala, opacidad y desplazamiento desde el elemento de origen"). |
| Touch interaction | "responds to interaction by instantly flexing and energizing with light"; "illuminates from within as a form of feedback" (the doc says `.interactive()` gives reactions like standard glass buttons) | D-15: spring scale-down plus rim/tint brighten on press. |
| Variants | "Regular is the most versatile"; "Clear ... is permanently more transparent" | dotmark uses Regular-like only; legibility first (D-14). |
| Tint | "Tinting should only be used to bring emphasis to primary elements" | Only the accent "+" is tinted with `accent`; others use the neutral surface tint. |
| Containers | `GlassEffectContainer`: "Creating too many Liquid Glass effect containers ... can degrade performance. Limit the use of Liquid Glass effects onscreen at the same time." | Supports measuring with 2-4 simultaneous glass surfaces (rail + "+" + one sheet), not dozens. |

### 2. Frosted glass in Compose (item 2), starting candidates

Haze defaults to start the sweeps from: 20 dp radius, 0.15 noise, 0.7 tint alpha [VERIFIED: HazeDefaults]. Candidate sweep for the spike (all `[ASSUMED]` ranges; the user picks; the doc records one value per token per D-16):

| Token candidate | Sweep | Starting recommendation | Rationale |
|-----------------|-------|------------------------|-----------|
| `glass.blur.rail` (rail, "+", notices) | 12, 20, 28, 40 dp | 20 dp | Haze default; small surfaces blur little backdrop |
| `glass.blur.sheet` (sheets, left panel, screens menu) | 20, 28, 40 dp | 28 dp | Larger surface, more backdrop to smooth under text |
| `glass.tint.dark` | 0.55, 0.65, 0.72, 0.80 | 0.72 on `Surface0` | Legibility-first (D-14), see contrast table |
| `glass.tint.light` | 0.65, 0.72, 0.80, 0.88 | 0.80 on Latte `Base` | Same |
| `glass.noise` | off, 0.05, 0.15 | recorded from the user's A/B (D-12) | Visual only |
| `glass.rim.top / glass.rim.side` | top alpha 0.25-0.5, sides 0.06-0.15, width 0.5/1 dp | top 0.35, sides 0.10, 1 dp | Gradient brush stroke: `Brush.verticalGradient` white at top fading to ~transparent at 40-60 % height, applied to a `border` with the same `RoundedCornerShape` |
| `glass.radius.*` | see spacing/radii | see below | Haze 2.x defaults to a continuous 16 dp corner for Glass [CITED: Haze CHANGELOG Unreleased] |

Rim implementation in Compose (D-11): `Modifier.border(width = 1.dp, brush = Brush.verticalGradient(0f to Color.White.copy(0.35f), 0.5f to Color.White.copy(0.08f), 1f to Color.White.copy(0.04f)), shape = shape)`; `border` accepts a `Brush` [ASSUMED: `Modifier.border(width, brush, shape)` overload; the spike must compile it]. For a "stronger on the top edge and fading around the corners" look, a vertical gradient is the cheapest correct approximation; a sweep gradient is a variant to compare.

**Legibility method (D-14), computed this session with the WCAG relative-luminance formula** (tint composited SrcOver on the blurred backdrop; text `Text` `#cdd6f4` in dark, `#4c4f69` in light; WCAG AA target 4.5:1). Two backdrop assumptions:
- *Pathological bound* (backdrop is uniformly the worst colour; cannot happen with Mocha Base but bounds the worst case): dark, `Surface0` tint needs alpha >= 0.80 to reach 4.6:1 over pure white, 0.70 gives 3.4:1 (white) / 4.1:1 (Text-coloured blob). `Mantle` tint reaches 4.5:1 at 0.70 over white. Light, Latte `Base` tint needs alpha >= 0.80 (4.6:1 over `Crust` `#11111b`), 0.70 gives 3.6:1.
- *Realistic busy backdrop* (blur averages text glyphs to 35-50 % coverage over the theme base): dark `Surface0` at 0.50 already gives 5.0-6.2:1 and at 0.70 gives 6.2-7.1:1; light Latte `Base` at 0.50 gives 4.8-5.4:1.
- Secondary text (`Subtext0` `#a6adc8`) does **not** reach 4.5:1 on glass even at 0.80 in the pathological case (3.0-3.4:1); the original-date text sits in list rows, not on glass, so no glass surface should carry `Subtext0`-only content below 14 sp without a higher tint.
- Conclusion: **start the sweep at 0.72 (dark) and 0.80 (light)**; those satisfy the realistic case with margin and approach the pathological bound. Final values come from the on-device look session.

### 3. Motion (item 3)

Apple reference presets, all Apple-documented defaults: `.smooth` = duration 0.5, base bounce 0; `.snappy` = duration 0.5, base bounce 0.15; `.bouncy` = duration 0.5, base bounce 0.3 [CITED: developer.apple.com/documentation/swiftui/animation/{smooth,snappy,bouncy}(duration:extrabounce:)]. `spring(response:dampingFraction:)` defaults are `response = 0.5, dampingFraction = 0.825` [CITED: apple docs `spring(response:dampingfraction:blendduration:)`]. Apple's `Spring` page gives a worked example: `Spring(duration: 0.5, bounce: 0.3)` -> mass 1.0, stiffness 157.9, damping 17.6 [CITED: developer.apple.com/documentation/swiftui/spring].

**Conversion (mass = 1; Compose `SpringSimulation` uses `k = naturalFreq^2`, `c = 2 * naturalFreq * dampingRatio`)** [VERIFIED: androidx SpringSimulation.kt:57-68, 88-89]:
- `stiffness = (2π / duration)²`
- `dampingRatio = c / (2·sqrt(k)) = 1 − bounce` (for bounce >= 0); check: `4π(0.7)/0.5 = 17.59` matches Apple's 17.6.
- `response` == `duration`; `dampingFraction` == `dampingRatio`.

| iOS preset | duration | bounce | Compose `dampingRatio` | Compose `stiffness` | Overshoot (computed) |
|------------|----------|--------|------------------------|---------------------|----------------------|
| `.smooth` | 0.5 s | 0 | 1.00 | 157.9 | 0 % |
| `.snappy` | 0.5 s | 0.15 | 0.85 | 157.9 | 0.6 % |
| `.bouncy` | 0.5 s | 0.30 | 0.70 | 157.9 | 4.6 % |
| `spring()` legacy default | 0.5 s | n/a | 0.825 | 157.9 | ~0.9 % |
| reduce-motion (D-09) | 0.30-0.35 s | 0 | 1.00 | 322-439 | 0 % |

For reference, Compose constants: `StiffnessMediumLow = 400`, `StiffnessLow = 200`, `StiffnessVeryLow = 50`, `StiffnessMedium = 1500`; `DampingRatioNoBouncy = 1.0`, `LowBouncy = 0.75`, `MediumBouncy = 0.5`, `HighBouncy = 0.2` [CITED: developer.android.com Spring reference]. The iOS-mapped stiffness 157.9 sits between `StiffnessLow` (200) and `StiffnessVeryLow` (50), so tokens are **explicit numbers**, not Compose presets. Spring behaviour is linear: the same `(ζ, k)` gives the same timing whatever the animated range, but `visibilityThreshold` (Compose default `Spring.DefaultDisplacementThreshold = 0.01f`) ends it earlier for small ranges.

Candidate spring set for Scene B (within D-06/D-07): `smooth` (screen/menu transitions), `snappy` (sheet open, row reflow), a **custom "subtle bounce" between snappy and bouncy** (ζ 0.75-0.80, duration 0.40-0.45 => k = 195-247) for rail hide/show and sheet open, `bouncy` (reference only), and a press spring (duration 0.15-0.25 => k = 630-1750, ζ 0.8-0.9). Include the tension in Open Question 1.

**Overscroll (D-08):** Android stretch is the Compose default on API 31+ [VERIFIED above]; the rubber-band is a custom `OverscrollEffect` (Pattern 6). Trade-offs to record: stretch = zero code, GPU-cheap, platform-consistent, deforms the content (a stretch also deforms glass layers drawn inside the scrollable); rubber band = iOS-like translation, you own correctness (nested scroll, fling hand-off, `isInProgress`), and it moves the whole list including anything inside the container, so the glass rail/"+" must be outside the overscrolled node.

**Transition durations** (Compose tween alternatives, `[ASSUMED]` starting values from M3/iOS practice): crossfade 150-200 ms, short fades 100 ms, reduce-motion crossfade 150 ms; everything spatial uses springs, so no duration tokens except fades.

**Reduce motion (D-09):** Compose reads `Settings.Global.ANIMATOR_DURATION_SCALE` and installs a `MotionDurationScale` [VERIFIED: WindowRecomposer.android.kt:95-118]. With the system "Remove animations" (scale 0) Compose animations complete instantly; D-09's "critically damped and shorter" behavior therefore needs the app to read the same setting (or the scale) itself. Samsung's "Remove animations" toggle should write the same global keys [ASSUMED: verify in the spike by toggling it and logging `ANIMATOR_DURATION_SCALE`].

### 4. Haptics (item 4)

`HapticFeedbackConstants` values and the API level that introduced each [VERIFIED: developer.android.com/reference/android/view/HapticFeedbackConstants, read this session; constant values from the same page]:

| Constant | Added | Value | Notes |
|----------|-------|-------|-------|
| `LONG_PRESS` | 3 | 0 | |
| `VIRTUAL_KEY` | 5 | 1 | |
| `KEYBOARD_TAP` | 8 | 3 | |
| `CLOCK_TICK` | 21 | 4 | light tick |
| `CONTEXT_CLICK` | 23 | 6 | |
| `KEYBOARD_PRESS` / `KEYBOARD_RELEASE` / `VIRTUAL_KEY_RELEASE` / `TEXT_HANDLE_MOVE` | 27 | 3 / 7 / 8 / 9 | |
| `CONFIRM` | **30** | 16 | "confirmation or successful completion" |
| `REJECT` | **30** | 17 | |
| `GESTURE_START` / `GESTURE_END` | 30 | 12 / 13 | |
| `TOGGLE_ON` / `TOGGLE_OFF` | **34** | 21 / 22 | |
| `GESTURE_THRESHOLD_ACTIVATE` / `_DEACTIVATE` | **34** | 23 / 24 | "eligible at a certain threshold", exact swipe-threshold semantics |
| `DRAG_START` | 34 | 25 | |
| `SEGMENT_TICK` / `SEGMENT_FREQUENT_TICK` | **34** | 26 / 27 | "SEGMENT_FREQUENT_TICK ... expected to be very soft"; device may not vibrate at all |
| `NO_HAPTICS` | 34 | -1 | |

Because minSdk is 31, `CONFIRM`/`REJECT`/`GESTURE_*` (30) exist everywhere; the 34-level constants need fallbacks on API 31-33. `androidx.core.view.HapticFeedbackConstantsCompat` encodes the platform-agnostic fallbacks, which `ViewCompat.performHapticFeedback` applies and which Compose's `PlatformHapticFeedback` uses [VERIFIED: androidx-main `HapticFeedbackConstantsCompat.java:321-366` and `PlatformHapticFeedback.android.kt`]:
- API < 34: `DRAG_START` -> `LONG_PRESS`; `TOGGLE_ON`, `SEGMENT_TICK`, `GESTURE_THRESHOLD_ACTIVATE` -> `CONTEXT_CLICK`; `TOGGLE_OFF`, `SEGMENT_FREQUENT_TICK`, `GESTURE_THRESHOLD_DEACTIVATE` -> `CLOCK_TICK`.
- API < 30 branches (`CONFIRM`/`REJECT`/`GESTURE_START/END`) are irrelevant at minSdk 31.

Compose exposes `HapticFeedbackType.Confirm`, `Reject`, `ToggleOn`, `ToggleOff`, `GestureThresholdActivate`, `SegmentTick`, `SegmentFrequentTick`, `ContextClick`, `GestureEnd`, `LongPress`, `TextHandleMove`, `VirtualKey` since Compose UI 1.8.0 (`KeyboardTap` 1.9.0); `GestureThresholdDeactivate` and `DragStart` have **no** Compose type (use the `HapticFeedbackType(Int)` constructor or `view.performHapticFeedback`) [CITED: HapticFeedbackType reference].

Candidate mapping to ADR-069 moments for Scene C (D-10, crisp/light first; the user chooses by feel, one winner per moment recorded):

| ADR-069 moment | Primary candidate | Alternates to compare | Fallback API 31-33 (androidx) |
|----------------|-------------------|-----------------------|-------------------------------|
| Marcar (check) | `CONFIRM` (30) | `TOGGLE_ON` (34), `CONTEXT_CLICK` (23), `CLOCK_TICK` (21), `KEYBOARD_TAP` | `CONFIRM` native; `TOGGLE_ON` -> `CONTEXT_CLICK` |
| Umbral del swipe | `GESTURE_THRESHOLD_ACTIVATE` (34) | `SEGMENT_TICK` (34), `CLOCK_TICK`, `CONTEXT_CLICK` | -> `CONTEXT_CLICK` |
| Migrar (confirmado) | `CONFIRM` | `GESTURE_END` (30), `CONTEXT_CLICK` | native |
| Decisión del ritual | `CONFIRM` (done) / `CONTEXT_CLICK` | `REJECT` for cancel (30, probably too heavy), `SEGMENT_TICK` | native / `CONTEXT_CLICK` |
| Cancel threshold back-over (optional) | `GESTURE_THRESHOLD_DEACTIVATE` (34) | none | -> `CLOCK_TICK` |

Caveat for the doc: actual waveform and strength are set by the OEM/vendor haptics HAL and the user's system vibration settings, so the **final choice must be the user's on the Z Fold 8**, and on Samsung "touch feedback"/haptic intensity may mute some constants. `[ASSUMED]` (Samsung behavior not tested this session). `VibrationEffect` predefined/composition primitives and the `VIBRATE` permission are the heavier alternative if no constant feels light enough; do not add them unless the user rejects all constants (it would add a permission to the product).

### 5. Spacing, radii, type (starting points for RSRCH-02)

- **Spacing:** 4 dp base grid; proposed scale `space.xs 4, sm 8, md 12, lg 16, xl 24, xxl 32` dp; minimum touch target 48 dp already in spec 01 §6 [VERIFIED: spec 01 §6 "Objetivos táctiles de al menos 48dp"]. One scale for both screens (D-17).
- **Radii:** candidates `radius.chip 8`, `radius.row 12`, `radius.surface 16` (matches Haze 2.x continuous default, a sane Liquid-Glass-like corner), `radius.sheet 24-28`, `radius.pill` = half height for rail buttons/"+" [ASSUMED: starting values; sweep in Scene D].
- **Type (spec 01 §5 says "partiendo de la escala de Material 3"):** start from the M3 baseline in `material3` 1.4.0 (`bodyLarge` 16/24, `bodyMedium` 14/20, `bodySmall` 12/16, `titleLarge` 22/28, `titleMedium` 16/24, `labelLarge` 14/20, `labelMedium` 12/16, `labelSmall` 11/16) [ASSUMED: M3 baseline values from memory; the spike should print `MaterialTheme.typography` from the compiled library to confirm before the doc quotes them]. Proposed roles: screen title = `titleLarge`; entry text = `bodyLarge`; original date = `bodySmall`; tag chip = `labelMedium` uppercase; buttons/notices = `labelLarge`. System font (ADR-023).

## Common Pitfalls

### Pitfall 1: Using Haze 2.x with the pinned toolchain
**What goes wrong:** Gradle resolves, then Kotlin fails on incompatible metadata (Haze 2.0.0/2.1.0 are compiled with Kotlin 2.4.20/2.4.21 and Compose 1.12.x).
**Why it happens:** `latest` on Maven Central is 2.1.0 (2026-11-02), and the docs site shows 2.x APIs (`hazeBlur`, `hazeGlass`, `HazeBlurStyle`) that do not exist in 1.7.2.
**How to avoid:** Pin `haze = "1.7.2"`; follow the 1.7.2 docs (tag `1.7.2`), not `latest`.
**Warning signs:** "Module was compiled with an incompatible version of Kotlin"; unresolved `hazeBlur`.

### Pitfall 2: Measuring a debug build, or the wrong refresh rate
**What goes wrong:** Frame times 2-3x worse and noisy; Haze-vs-native verdict is meaningless.
**How to avoid:** Use the `perf` build type; fix refresh rate/brightness; warm up; idle between runs; keep the screen on; record the Android/One UI version and refresh rate in the doc.
**Warning signs:** gfxinfo shows "Janky frames" > 30 % on both backends including the no-glass baseline.

### Pitfall 3: Forgetting the no-glass baseline
**What goes wrong:** A 9 ms P90 for Haze means nothing without the same scene at 6 ms with glass disabled (Haze's own benchmark: 7.5 ms vs 9.7 ms, +29 %) [CITED: haze performance.md].
**How to avoid:** Three arms per scenario: baseline (no glass), Haze, native. Report the delta, not just absolutes.

### Pitfall 4: API 31/32 blur invalidation
**What goes wrong:** `RenderNode` content invalidation is unreliable on Android 12/12L, so Haze historically disabled blur there. The KDoc of `HazeDefaults.blurEnabled()` still says "The key omission here is Android SDK Level 31", while `docs/platforms.md` says that as of Haze 1.6 blur is re-enabled on Android 12 via a manual pre-draw invalidation mechanism. The two statements are in tension [VERIFIED: both read this session].
**How to avoid:** The Z Fold 8 runs a newer Android, so the spike never exercises API 31/32. Record this as "not measured" in the doc; GlassBackend (Phase 8) should pass `blurEnabled` explicitly and the scrim fallback (tint over opaque background) must still be legible, which D-14 already requires. Do not claim API 31/32 behaviour in the doc beyond quoting the two statements.

### Pitfall 5: Noise/tint compositing assumptions
**What goes wrong:** Haze draws the opaque `backgroundColor`, then the blur, then tints (SrcOver) and noise; a tint alpha tuned against the Haze arm will look different in the native arm if the native arm's order differs.
**How to avoid:** Make the native arm draw: blurred layer, then `drawRect(tint)`, then optional noise, then rim, same order and same opaque underlay; compare screenshots side by side before comparing frame times.

### Pitfall 6: Overscroll deforms the glass
**What goes wrong:** The stretch/rubber-band transform applies to the scrollable's content and anything inside the overscroll node; glass attached inside shifts.
**How to avoid:** Glass rail, "+" and sheets are siblings of the scrolling container, not children (also required by the `hazeSource` / `hazeEffect` split).

### Pitfall 7: Build environment
**What goes wrong:** `java` is not on `PATH` on this machine; `./gradlew` fails without `JAVA_HOME`.
**How to avoid:** `export JAVA_HOME=/usr/local/android-studio/jbr` (JDK 25.0.4.1 in this environment) before any gradle command; verified that `:app:help --offline` and a full compile succeed this way.

### Pitfall 8: Writing the spec before approval, or approving all groups at once implicitly
**What goes wrong:** CLAUDE.md rule 5 and D-19 are violated if Estado flips to "Implementado/aprobado" before every group is explicitly approved, or if an ADR is not written per group.
**How to avoid:** The plan needs explicit `checkpoint:human-verify` gates, one per token group (glass, spacing+radii, type, springs, haptics), each followed by its ADR (ADR-103 onward); the Estado/date and §11 checkbox change only in the last task after all five.

## Code Examples

### Reduce motion read (D-09)
```kotlin
// Source: Compose WindowRecomposer reads Settings.Global.ANIMATOR_DURATION_SCALE (androidx-main, read this session)
fun Context.animationsDisabled(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
// In a composable: val reduce = LocalContext.current.animationsDisabled()
```

### Haptic call with the androidx fallback table
```kotlin
// Source: PlatformHapticFeedback.android.kt (Compose 1.10) + HapticFeedbackConstantsCompat fallbacks
val view = LocalView.current
fun perform(constant: Int) = ViewCompat.performHapticFeedback(view, constant) // applies the API<34 fallbacks
// Compose-typed: LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
// Types without a Compose value: HapticFeedbackType(HapticFeedbackConstantsCompat.GESTURE_THRESHOLD_DEACTIVATE)
```
Note: the catalog pins `coreKtx = "1.10.1"` [VERIFIED: libs.versions.toml:3], but Compose 1.10.4 transitively brings a newer `androidx.core`; the spike must print `androidx.core` version resolved (`./gradlew :spike-glass:dependencies`) before relying on `HapticFeedbackConstantsCompat`.

### Contrast check used for opacity tokens
```python
# python3 -I contrast.py   (WCAG 2.x relative luminance; composite = a*tint + (1-a)*backdrop)
def lin(c): c/=255; return c/12.92 if c<=0.04045 else ((c+0.055)/1.055)**2.4
def L(r,g,b): return 0.2126*lin(r)+0.7152*lin(g)+0.0722*lin(b)
def cr(a,b): la,lb=sorted((L(*a),L(*b)),reverse=True); return (la+0.05)/(lb+0.05)
```

### gfxinfo harness (host side)
```bash
# Source: scripts for the spike; column names come from the device's own header line
PKG=dev.tonatiuham.dotmark.spike
adb shell dumpsys gfxinfo $PKG reset
adb shell am start -n $PKG/.SpikeActivity --es scene blur --es backend haze --ei seconds 20
sleep 24   # (host script; the in-app harness scrolls for 20 s)
adb shell dumpsys gfxinfo $PKG framestats > out/outer-haze-run1.txt
```
(`gfxinfo` default output also prints an aggregated summary since API 23, with total/janky frames and percentiles, which is enough for a quick read [CITED: search summary of developer.android.com performance docs; ASSUMED for exact field names, confirm on device].)

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `Modifier.haze` / `hazeChild` | `Modifier.hazeSource` / `hazeEffect` | Haze 1.2.0 (2025-01-09 per CHANGELOG) | Use the new names in 1.7.2 |
| Haze 1.x `hazeEffect(style)` | Haze 2.x `hazeBlur` / `hazeGlass` (`HazeBlurStyle`, `GlassStyle`) | Haze 2.0.0 (2026-09-22) | Needs Kotlin 2.4.x + Compose 1.12.x; Glass adds refraction/rim; revisit when the toolchain moves |
| `LocalOverscrollConfiguration` | `LocalOverscrollFactory` + `rememberPlatformOverscrollFactory` | Foundation 1.8.0 | Use the new API; old one deprecated |
| `OverscrollEffect.effectModifier` | `OverscrollEffect.node` + `Modifier.overscroll()` | Foundation 1.8.0 | Custom effect must override `node` |
| `Modifier.blur(radius)` only | `Modifier.blur { blurRadiusSpec = ... }` (progressive) | Compose 1.13.0 | Not available at 1.10.4; do not use |
| Compose haptic `LongPress` / `TextHandleMove` only | `Confirm`, `Reject`, `ToggleOn/Off`, `GestureThresholdActivate`, `SegmentTick` | Compose UI 1.8.0 | Available on this stack |
| SwiftUI `spring(response:dampingFraction:)` | `.smooth/.snappy/.bouncy` (duration + bounce) | iOS 17 | Reference values are in duration/bounce; response == duration |

**Deprecated/outdated:**
- `FLAG_IGNORE_GLOBAL_SETTING`: deprecated in API 33; only privileged apps can override user touch-feedback settings. Do not rely on it to force haptics [CITED: HapticFeedbackConstants reference].
- RenderScript blur on API < 31: irrelevant (minSdk 31), RenderScript itself is deprecated.

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | Z Fold 8 (wide) runs Android 16 or newer, so API 31/32 blur paths are never exercised in the spike | Pitfall 4 | If it ran Android 12, the Haze blur-enabled default and invalidation quirks would affect measurements |
| A2 | gfxinfo framestats column semantics (`FRAME_COMPLETED - INTENDED_VSYNC`, header line printed by the device) and the "first frames/flag" filtering rule | Pattern 3 | Wrong percentile maths; mitigated because the device prints its own header and the executor parses by name |
| A3 | Samsung "Remove animations" toggles the same `ANIMATOR_DURATION_SCALE` global that Compose reads | Motion / reduce motion | D-09 detection might miss the Samsung-specific setting |
| A4 | Samsung's haptic HAL/UX may remap or mute some `HapticFeedbackConstants` (esp. the soft SEGMENT_* ticks) | Haptics | A chosen constant could feel different or silent on device; mitigated by the user's on-device pick |
| A5 | iOS rubber-band formula `(1 - 1/(x*c/d + 1))*d`, `c = 0.55` | Pattern 6 | Rubber band feels off; the user picks by feel anyway |
| A6 | Material 3 baseline type values (16/24, 14/20, 12/16, 22/28, ...) | Type section | Wrong starting scale; mitigated by printing the library's `Typography()` in the spike |
| A7 | `Modifier.border(width, brush, shape)` overload exists for gradient rims | Rim implementation | Needs `drawWithContent` + `drawRoundRect(brush, style = Stroke)` instead |
| A8 | Starting token sweeps (blur 12-40 dp, tint 0.55-0.88, radii 8-28, spacing 4 dp grid, fade 100-200 ms) | Sections 2 and 5 | Proposals only; the user decides in the spike (D-16/D-19) |
| A9 | `1.7.3` exists but was not inspected; 1.7.2 is the verified version | Standard Stack | If 1.7.3 is the fix release the executor should prefer it, but only after re-running the compile probe |
| A10 | Haze 1.7.2 `blurEnabled` default is false on SDK 31 (KDoc) vs enabled since 1.6 (docs) | Pitfall 4 | Irrelevant for the spike device; matters for Phase 8 |
| A11 | Android Perfetto command line (`perfetto -t 10s gfx view sched freq`) works on the device | Pattern 3 | Optional escape hatch only |

## Open Questions

1. **"Subtle bounce" (D-07) vs "bouncy" (ADR-065 / spec 01 §8) and what `.snappy` really is**
   - What we know: iOS `.snappy` (ζ 0.85) overshoots about 0.6 %, which is nearly invisible; iOS `.bouncy` (ζ 0.70) overshoots about 4.6 %. D-07 says "subtle overshoot, like iOS `.snappy`", ADR-065 and spec 01 §8 say the rail uses a spring **bouncy**.
   - What's unclear: whether "subtle, like `.snappy`" should be read literally (ζ 0.85) or as "visible but small" (about 2-3 %, ζ 0.75-0.80).
   - Recommendation: no contradiction to escalate, because the spike (Scene B) includes ζ 0.70, 0.75, 0.80, 0.85 side by side and the user picks; the doc must record the overshoot percentages so the choice is informed. If the user's pick lands at ζ 0.85, state in the ADR that "bouncy" in §8 means this value (a wording clarification of §8, to flag for approval per CLAUDE.md rule 3).

2. **D-06 wording vs Apple's native definitions**
   - What we know: D-06 says "response + dampingFraction for smooth/snappy/bouncy". Apple defines the three presets by `duration + bounce` (0.5 s with bounce 0/0.15/0.3). They map one to one: `response = duration`, `dampingFraction = 1 - bounce`.
   - Recommendation: the doc shows both parameterizations in one table (done above). No user action unless they object.

3. **Haze 2.x / `haze-glass`**
   - What we know: 2.x has a refraction-capable Glass effect close to Liquid Glass, but needs Kotlin 2.4.x and Compose 1.12.x; ADR-022 fixes frosted glass and D-13 says document only.
   - Recommendation: record it in the doc as "future option behind GlassBackend, requires a toolchain upgrade and an ADR-022 revisit". Do not prototype.

4. **Device state at planning time**
   - What we know: `adb devices` was empty during research; JBR JDK and SDK platform 37 are present; the Z Fold 8's Android/One UI version and refresh-rate behavior are unknown.
   - Recommendation: the first spike-session task should record `adb shell getprop ro.build.version.release`, `ro.build.version.sdk`, `ro.product.model`, `dumpsys display | grep -i refresh` and the foldable window sizes (outer and inner, in dp) into the doc.

5. **Which Haze 1.x patch**
   - What we know: 1.7.2 compiles and builds here; 1.7.3 exists in Maven metadata.
   - Recommendation: stay on 1.7.2 unless the user wants 1.7.3; if so, re-run the compile probe first.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK for Gradle | build spike | yes, off `PATH` | OpenJDK 25.0.4.1 at `/usr/local/android-studio/jbr` | none needed; set `JAVA_HOME` |
| Gradle wrapper | build | yes | 9.6.0 (distribution cached in `~/.gradle/wrapper/dists/gradle-9.6.0-bin`) | none |
| Android SDK | build, adb | yes, `~/Android/Sdk` (`local.properties` sets `sdk.dir`) | platform `android-37.0`, build-tools `36.0.0`, platform-tools incl. adb 37.0.0p1 | none |
| Network to Maven Central / Google Maven | resolve Haze and BOM | yes (resolved in scratch build) | Haze 1.7.2 downloaded | none |
| Physical device (Z Fold 8 wide) over adb | D-02/D-04 spike | **no device attached during research** (`adb devices` empty) | n/a | none: the user must connect it; D-01/D-02 forbid substituting an emulator for the perf numbers |
| `python3` | host-side summary script | yes | system python3 (use `python3 -I`) | awk |
| `node` | gsd tools | yes | v22.23.1 | n/a |
| Perfetto UI | optional trace analysis | web (ui.perfetto.dev) | n/a | skip |

**Missing dependencies with no fallback:**
- The physical Z Fold 8 wide connected over adb. The planner must make "device connected, `adb devices` lists it, USB debugging authorized" an explicit `checkpoint:human-action` before any measurement task and before the feel session.

**Missing dependencies with fallback:**
- `java` not on `PATH`: use `JAVA_HOME=/usr/local/android-studio/jbr`.

## Validation Architecture

> `.planning/config.json` does not exist, so `workflow.nyquist_validation` is absent and treated as enabled.

This phase has no product code, so there is no unit-test framework to extend. Validation is: structural checks on the documents, a build check on the throwaway module, an install check on the device, and the human approval gate.

### Test Framework
| Property | Value |
|----------|-------|
| Framework | none (docs + shell checks); `./gradlew` for the spike build |
| Config file | none |
| Quick run command | `grep`/`test` checks below (under 1 s each) |
| Full suite command | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :spike-glass:assemblePerf :app:assembleDebug` plus the grep checks |

### Phase Requirements to Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| RSRCH-01 | `.spec/research/glass-motion.md` exists | smoke | `test -f .spec/research/glass-motion.md` | Wave 0 gap (created by the phase) |
| RSRCH-01 | Doc covers the four areas | grep | `grep -ciE "liquid glass" ...`; check four H2 headings: Liquid Glass, Frosted glass/Haze, Movimiento, Hápticos (exact Spanish headings chosen by the executor; the check script keys on them) | Wave 0 |
| RSRCH-01 | Haze vs native perf numbers present for both screens | grep | `grep -E "exterior" glass-motion.md && grep -E "interior" glass-motion.md` plus a table with p50/p90/p95/p99 rows | Wave 0 |
| RSRCH-01 | Spring conversion shown | grep | `grep -E "157[.,]9" glass-motion.md && grep -E "stiffness|rigidez" glass-motion.md` | Wave 0 |
| RSRCH-01 | Haptic table covers the four ADR-069 moments with API levels | grep | `grep -E "CONFIRM" ... && grep -E "GESTURE_THRESHOLD_ACTIVATE" ...` and "API 34" | Wave 0 |
| RSRCH-02 | Token tables in spec 01 | grep | named tokens present: `grep -nE "glass\.blur\.|glass\.tint\.|space\.|radius\.|spring\.|haptic\." .spec/01-design.md` returns rows in §3.1, §5, §6, §8 | Wave 0 |
| RSRCH-02 | No product value fixed in code | grep | `git diff --stat main -- app/` shows no change; `grep -rE "dampingRatio|blurRadius|HapticFeedbackConstants" app/src` returns nothing new | n/a |
| RSRCH-02 | Approval recorded | grep | `.spec/decisions.md` contains ADR-103+ entries (one per token group); `.spec/01-design.md` §13 Estado changed and date updated; §11 box `- [x] Existe .spec/research/glass-motion.md y sus tokens están aprobados` | Wave 0 |
| D-05 | Spike builds | build | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :spike-glass:assemblePerf` | Wave 0 |
| D-05 | Spike installs next to the app | device | `adb install -r spike-glass/build/outputs/apk/perf/spike-glass-perf.apk && adb shell pm list packages | grep -E "dotmark(\.spike)?$"` shows both packages | Wave 0 |
| D-05 | Spike removed after approval | grep | `! test -d spike-glass && ! grep -q "spike-glass" settings.gradle.kts && ! grep -q "^haze" gradle/libs.versions.toml` | final task |
| D-04 | Frame data captured | file | `test -s out/<screen>-<backend>-run1.txt` and the summary table in the doc matches the files (kept in the doc, not git) | Wave 0 |
| D-19 | Per-group human approval | manual | `checkpoint:human-verify` per group (glass, spacing+radii, type, springs, haptics); no automatic proxy | manual-only (user taste) |

### Sampling Rate
- **Per task commit:** the relevant grep/test line above (docs tasks) or `./gradlew :spike-glass:assemblePerf` (spike tasks).
- **Per wave merge:** full suite command plus `git diff --stat -- app/` empty.
- **Phase gate:** all grep checks green, `:app:assembleDebug` still builds with the spike removed, all five approval checkpoints passed and recorded, Estado/date and §11 updated, spike module deleted.

### Wave 0 Gaps
- [ ] `.spec/research/glass-motion.md` (skeleton with the four area headings, in Spanish)
- [ ] `spike-glass/` module skeleton + `include(":spike-glass")` + catalog entries, buildable
- [ ] `spike-glass/scripts/measure.sh` and `summarize.py` (host side; kept out of the product tree, deleted with the module; numbers copied into the doc first)
- [ ] a one-line check script (in the plan, not a product file) that runs the grep checks above

## Security Domain

> `security_enforcement` is absent in config, so treated as enabled. The phase writes no product code and handles no user data; the surface is small.

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | no | no accounts anywhere in dotmark |
| V3 Session Management | no | n/a |
| V4 Access Control | no | the spike requests no permissions and reads no files |
| V5 Input Validation | no | the spike takes only `am start` extras (scene/backend/seconds) from the local developer; ignore unknown values |
| V6 Cryptography | no | none |
| V14 Configuration | yes | spike APK is debug-signed, separate applicationId, installed only on the developer's own device, uninstalled and the module deleted after approval; `<profileable android:shell="true"/>` only in the spike manifest, never in `app/` |

### Known Threat Patterns for this phase

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Spike APK left installed or committed as a product artifact | Tampering / Information disclosure | Separate applicationId, no permissions, no data, delete module (D-05), `adb uninstall dev.tonatiuham.dotmark.spike` at the end, keep `spike-glass/build/` ignored by its own `.gitignore` |
| Exported spike activity accepting arbitrary intent extras | Tampering | Extras only select a scene; unknown values fall back to a default; no file/URI handling |
| Supply chain: Haze coordinates | Tampering | Pinned exact version 1.7.2 from Maven Central; coordinates match the project's own references; no postinstall concept in Gradle; compiled in scratch build |
| Debug-key signed build mistaken for a release | Spoofing | Spike only; real release signing is out of scope for this phase |

## Sources

### Primary (HIGH confidence, read or executed this session)
- Project files: `.planning/phases/01-glass-and-motion-research/01-CONTEXT.md`, `.planning/REQUIREMENTS.md`, `.planning/STATE.md`, `CLAUDE.md`, `.spec/01-design.md` (§3.1, §5, §6, §8, §8.1, §11-§13), `.spec/decisions.md` (ADR-004/022/065/068/069/076/098/102), `.spec/references.md`, `.spec/roadmap.md`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `settings.gradle.kts`
- Maven Central / Google Maven POMs: Haze `haze-android` 1.7.2, 2.0.0, 2.1.0 POMs and `maven-metadata.xml`; `compose-bom-2026.02.01.pom` (`dl.google.com/android/maven2`)
- Haze source at tag 1.7.2: `HazeStyle.kt`, `Haze.kt` (`HazeDefaults`, `hazeSource`), `HazeChild.kt` (`hazeEffect`); `docs/usage.md`, `docs/platforms.md`, `docs/performance.md`; `CHANGELOG.md` (1.7.0-1.7.2, 2.0.0, 2.0.1, 2.1.0, Unreleased)
- AOSP androidx-main source: `SpringSimulation.kt` (mass-1 maths), `AnimationSpec.kt` (`spring` defaults), `WindowRecomposer.android.kt` (`ANIMATOR_DURATION_SCALE`), `HapticFeedbackConstantsCompat.java` (fallback table), `PlatformHapticFeedback.android.kt`, `AndroidOverscroll.android.kt` (stretch `@RequiresApi(S)`)
- Android reference pages: `HapticFeedbackConstants`, `HapticFeedbackType`, `Spring`, `OverscrollEffect`, `androidx.compose.foundation` package summary, `Modifier.blur`, `androidx.compose.ui.draw` package, `macrobenchmark-overview`, graphics modifiers page, handling-interactions page
- Apple: `Spring`, `Animation.smooth/snappy/bouncy(duration:extraBounce:)`, `Animation.spring(response:dampingFraction:blendDuration:)` (`.md` renderings), "Applying Liquid Glass to custom views", WWDC25 session 219 transcript
- Two scratch builds of a copy of this repo (session scratchpad, not committed): `:app:compileDebugKotlin` with Haze 1.7.2 usage and with the native `GraphicsLayer` + `BlurEffect` backdrop; `:app:assemblePerf` with `initWith(release)` + debug signing + `<profileable android:shell="true"/>`; `:app:help --offline` in the real repo with `JAVA_HOME=/usr/local/android-studio/jbr`

### Secondary (MEDIUM confidence)
- Web search summaries on gfxinfo/Macrobenchmark/JankStats roles and on the absence of an official Compose backdrop-blur API in 1.12/1.13 (confirmed only by reading the `blur.modifier` page, which lists no backdrop variant)
- WWDC23 spring conversion discussion (Apple forum thread questions the damping expression; our single-point check against Apple's documented example matches)

### Tertiary (LOW confidence)
- Samsung-specific haptic and "Remove animations" behavior; iOS rubber-band constant; M3 type values from memory (all in the Assumptions Log)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH, POMs read and two builds succeeded on the exact toolchain
- Architecture / spike structure: HIGH for the build and measurement path, MEDIUM for the native backend (compiles, behavior not yet seen)
- Spring and haptic maths: HIGH (Apple docs, Compose source, androidx fallback source)
- Token starting values: MEDIUM-LOW (proposals; the contrast maths is computed but backdrop assumptions are modelled)
- Device behavior (Samsung haptics, refresh rate, Android version): LOW until the device is connected
- Pitfalls: HIGH

**Research date:** 2026-12-01
**Valid until:** 2026-12-31 for the stack facts (Haze, BOM); the Haze 2.x situation may change as the project upgrades Kotlin; revalidate before Phase 8.
