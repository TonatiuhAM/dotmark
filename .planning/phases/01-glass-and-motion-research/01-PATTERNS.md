# Phase 1: Glass and Motion Research - Pattern Map

**Mapped:** 2026-12-01
**Files analyzed:** 12 (4 spec edits, 1 new doc, 7 spike files incl. build/manifest/scripts)
**Analogs found:** 10 / 12 (spike scenes and host scripts have no analog)

**Tracked-source note (#3645):** `git status` shows `.spec/`, `app/`, `gradle/`, `settings.gradle.kts` as untracked (`??`). Nothing in the repo is a gitignored mirror, they are simply not yet committed. All analog paths below are real source files, not install mirrors. Planner: do not treat "untracked" as "mirror".

Project rules (CLAUDE.md) that bind every file here: docs in Spanish; Estado/date changes only after approval; new ADRs numbered from ADR-103; no value fixed in `app/`; spike is throwaway (D-05).

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `.spec/research/glass-motion.md` (new) | doc (research) | batch / transform | `.spec/_template.md` (structure) + `.spec/01-design.md` (table style) | role-match |
| `.spec/01-design.md` §3.1, §5, §6, §8 (modify) | doc (token tables) | transform | `.spec/01-design.md` §4.2 table (`Rol / Color / Base`) and §8 table | exact |
| `.spec/01-design.md` §11, §13 (modify) | doc (acceptance/Estado) | transform | same file §11/§13 (current text) | exact |
| `.spec/decisions.md` ADR-103+ (modify, append) | doc (ADR) | transform | ADR-098 / ADR-102 entries | exact |
| `.spec/README.md` "Pendiente de crear" (modify) | doc (index) | transform | same file lines 54-55 | exact |
| `settings.gradle.kts` (modify, temp) | config | n/a | same file `include(":app")` | exact |
| `gradle/libs.versions.toml` (modify, temp) | config | n/a | same file `[versions]`/`[libraries]` | exact |
| `spike-glass/build.gradle.kts` (new, temp) | config | n/a | `app/build.gradle.kts` | exact |
| `spike-glass/src/main/AndroidManifest.xml` (new, temp) | config | n/a | `app/src/main/AndroidManifest.xml` | role-match |
| `spike-glass/.gitignore` (new, temp) | config | n/a | `app/.gitignore` (`/build`) | exact |
| `spike-glass/src/main/java/.../SpikeActivity.kt` (new, temp) | component (entry) | request-response (intent extras) | `app/.../MainActivity.kt` | exact |
| `spike-glass/.../Scene{Blur,Springs,Haptics,Look}.kt`, `Backend.kt`, `Overscroll.kt`, `scripts/measure.sh`, `summarize.py` (new, temp) | component / utility | event-driven / batch | none in repo; use RESEARCH.md Patterns 1-6 | no analog |

## Pattern Assignments

### `.spec/research/glass-motion.md` (doc, batch)

**Analog:** `.spec/_template.md` for skeleton conventions, `.spec/01-design.md` for table style. The template is for sections, so adapt: keep the numbered H2 style, "Estado" footer, "Preguntas abiertas", and Spanish. Required H2s (the Validation Architecture greps key on them): Liquid Glass, Frosted glass (Haze/nativo), Movimiento, Hapticos, Tokens resultantes, plus measurement tables with "exterior"/"interior" rows and p50/p90/p95/p99.

**Skeleton to copy** (`.spec/_template.md`):
```markdown
## 1. Propósito
## 8. Preguntas abiertas
- [ ] …
## 9. Estado
- **Estado:** Borrador | Aprobado | Implementado
- **Última actualización:** AAAA-MM-DD
```

**Table style** (`.spec/01-design.md` §8, lines 113-126):
```markdown
| Momento | Animación | Háptico (ADR-069) |
|---|---|---|
| Marcar o desmarcar | Transición del círculo, tachado y atenuado; la fila se recoloca. | Sí (confirmación) |
```
Content sources: RESEARCH.md "Findings to Feed glass-motion.md" sections 1-5 (Liquid Glass table, spring conversion `stiffness=(2π/duration)²`, `dampingRatio=1-bounce`, haptic API-level table, fallback table, contrast maths, overscroll trade-offs, Haze 2.x as background). Record device props (Open Question 4) and "API 31/32 not measured" (Pitfall 4).

---

### `.spec/01-design.md` token edits (doc, transform)

**Analog:** the same file's existing tables. Add named-token tables (D-18) inside the existing sections without changing neighbouring text.

Anchors to edit (current text):
- §3.1 line 26: `- Valores concretos: salen de la investigación de §8.1.` -> replace with a table of `glass.blur.rail`, `glass.blur.sheet`, `glass.tint.dark`, `glass.tint.light`, `glass.noise`, `glass.rim.top`, `glass.rim.side`.
- §5 line 78: `- La escala concreta sale de la investigación de §8.1...` -> type-role table.
- §6 line 83: `- Escala de espaciado y radios: salen de la investigación de §8.1.` -> `space.*` and `radius.*` tables.
- §8 after the table (before "Se respeta la preferencia del sistema de reducir animaciones", line 128): add `spring.*` and `haptic.*` tables plus press-feedback proposal (D-15), reduce-motion rule (D-09).

**Token table pattern** (match §4.2, lines 49-52):
```markdown
| Rol | Color | Base en la guía oficial |
|---|---|---|
| `background` | Base | Background pane |
| `surface` (filas, chips neutros, tinte del vidrio) | Surface0–2 | Surface elements |
```
Use: `| Token | Valor | Motivo y fuente |` with backticked token names.

**Last-task-only edits** (D-19, Pitfall 8):
- §11 line 170: `- [ ] Existe `.spec/research/glass-motion.md` y sus tokens están aprobados.` -> `- [x]` only after all five groups approved.
- §12 lines 175: move/resolve the sentence once approved.
- §13 lines 178-179: `- **Estado:** Aprobado (los tokens ... se aprobarán aparte ...)` and `- **Última actualización:** 2026-12-01` -> update both only when all groups approved.

---

### `.spec/decisions.md` (doc, append)

**Analog:** ADR-098 and ADR-102 (lines ~370, ~383), the tail of the file. New entries go at the end, numbered from ADR-103, one per approved group (glass, spacing+radii, type, springs, haptics).

**Entry pattern** (ADR-102 and ADR-101):
```markdown
### ADR-102 — Todos los specs aprobados
- **Decisión:** el usuario aprueba todos los specs de `.spec/` (2026-12-01). Pasan de Borrador a Aprobado. Los tokens de vidrio, espaciado y movimiento de [01](01-design.md) siguen pendientes de la investigación de §8.1.

### ADR-101 — Las notas no tienen swipe (agente)
- **Decisión:** ...
- **Motivo:** ...
```
Header of the file says "Formato corto: Decisión, Alternativas descartadas, Motivo" and "decisiones nuevas se añaden al final con número correlativo y fecha". Include date, values chosen, alternatives dropped (e.g. native vs Haze, rubber band vs stretch), and tag agent-proposed values with "(agente)" as ADR-101 does. If the user's spring pick lands at ζ 0.85, state that "bouncy" in §8 means this value (RESEARCH Open Question 1).

---

### `.spec/README.md` (doc, index)

**Analog:** its own lines 54-55:
```markdown
## Pendiente de crear
- `research/glass-motion.md`: investigación de vidrio y movimiento ([01-design.md](01-design.md) §8.1, fase 0 del [roadmap](roadmap.md)).
```
Remove from "Pendiente de crear" and add to the index table (row style at README line ~25: `| [05-views.md](05-views.md) | Pantallas ... |`) when the doc is created. Check whether the index table is the right place before editing.

---

### `settings.gradle.kts` (config, temporary)

**Analog:** itself, last line. Add `include(":spike-glass")` after it; remove with the module. Do NOT add repositories (`RepositoriesMode.FAIL_ON_PROJECT_REPOS`, lines 17-22).
```kotlin
rootProject.name = "dotmark"
include(":app")
include(":spike-glass")   // temporary, D-05
```

### `gradle/libs.versions.toml` (config, temporary)

**Analog:** itself. Follow the kebab-case alias + `version.ref` style.
```toml
[versions]
haze = "1.7.2"            # never 2.x (Kotlin 2.4 required)
[libraries]
haze = { group = "dev.chrisbanes.haze", name = "haze", version.ref = "haze" }
androidx-compose-foundation = { group = "androidx.compose.foundation", name = "foundation" }  # version from BOM
```
Existing BOM-managed entries have no `version` (e.g. `androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }`). Remove `haze` entries with the module (check `! grep -q "^haze"`).

---

### `spike-glass/build.gradle.kts` (config, temporary)

**Analog:** `app/build.gradle.kts` (whole file, lines 1-60).

**Plugins/android block** (lines 1-18) - copy, change namespace/applicationId to `dev.tonatiuham.dotmark.spike`, keep `minSdk = 31`, `targetSdk = 37`, `compileSdk { version = release(37) }`:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "dev.tonatiuham.dotmark.spike"
    compileSdk { version = release(37) }
    defaultConfig { applicationId = "dev.tonatiuham.dotmark.spike"; minSdk = 31; targetSdk = 37; versionCode = 1; versionName = "1.0" }
```
**buildTypes** (app lines 22-29, plus the verified `perf` type from RESEARCH Pattern 3):
```kotlin
buildTypes {
    release { optimization { enable = true; packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") } }
    create("perf") {
        initWith(getByName("release"))
        signingConfig = signingConfigs.getByName("debug")
        matchingFallbacks += listOf("release")
    }
}
compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
buildFeatures { compose = true }
```
**Dependencies** (app lines 38-43, subset): `implementation(platform(libs.androidx.compose.bom))`, `activity.compose`, `compose.material3`, `compose.ui`, `compose.ui.graphics`, plus `libs.androidx.compose.foundation` and `libs.haze`. Omit test deps.

### `spike-glass/src/main/AndroidManifest.xml` (config, temporary)

**Analog:** `app/src/main/AndroidManifest.xml` lines 1-26 (application + launcher intent-filter). Differences: add `<profileable android:shell="true"/>` inside `<application>`, no icon/backup attributes needed, no permissions, activity `.SpikeActivity` `exported="true"` (needed for `adb am start`), extras only select a scene (unknown values fall back to a default).
```xml
<activity android:name=".SpikeActivity" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

### `spike-glass/.gitignore`
**Analog:** `app/.gitignore`, a single line `/build`.

---

### `spike-glass/.../SpikeActivity.kt` (component, request-response)

**Analog:** `app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt` lines 1-27.

**Imports + structure:**
```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { DotmarkTheme { Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding -> ... } } }
    }
}
```
Adapt: read `intent.getStringExtra("scene")`, `"backend"`, `getIntExtra("seconds", 20)` and route to a scene composable with a `when` that defaults to blur. Do not import `DotmarkTheme` from `:app` (modules cannot); use a spike-local `MaterialTheme` with Mocha/Latte colors from `.spec/01-design.md` §4.1 (hex values: Base `#1e1e2e`, Mantle `#181825`, Crust `#11111b`, Surface0 `#313244`, Text `#cdd6f4`, Subtext0 `#a6adc8`; Latte Base/Text per §4.3). Theme analog: `app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Theme.kt` and `Type.kt` (stock template; `Type.kt` lines 1-25 show the `Typography(bodyLarge = TextStyle(...))` shape, useful as the M3 baseline to print per A6).

---

## Shared Patterns

### Spec-first documentation rules
**Source:** `/home/tona/repos/dotmark/CLAUDE.md` rules 2-6.
**Apply to:** every `.spec/` edit. Spanish text; Estado Borrador -> Aprobado only after user approval; ADR per approved group; no invented requirements; `app/` untouched (verify `git diff --stat -- app/` empty, grep `dampingRatio|blurRadius|HapticFeedbackConstants` in `app/src` empty).

### Spike code lives only in `spike-glass/`
**Source:** CONTEXT D-05, RESEARCH anti-patterns.
**Apply to:** all spike files and the two temp config edits. Removal check: `! test -d spike-glass && ! grep -q "spike-glass" settings.gradle.kts && ! grep -q "^haze" gradle/libs.versions.toml`. Numbers go into `glass-motion.md` before deletion.

### Code excerpts for the spike (no repo analog; copy from RESEARCH.md)
- Haze backend: RESEARCH Pattern 1 (`rememberHazeState`, `hazeSource`, `hazeEffect(HazeStyle(...))`, Haze 1.7.2 only).
- Native backend: RESEARCH Pattern 2 (`rememberGraphicsLayer`, `renderEffect = BlurEffect`, same draw order as Haze: blur, tint, noise, rim).
- Spring conversion: Pattern 4 (`springFromIos`); candidates in "Motion" section (ζ 0.70/0.75/0.80/0.85, press spring).
- Press feedback: Pattern 5 (`IndicationNodeFactory`); rubber band: Pattern 6.
- Haptics: "Haptic call with the androidx fallback table" (`ViewCompat.performHapticFeedback`).
- Build env: `export JAVA_HOME=/usr/local/android-studio/jbr` before any gradle call.

### Validation commands
**Source:** RESEARCH "Validation Architecture" map. Apply per task: `test -f .spec/research/glass-motion.md`, grep for `157[.,]9`, `CONFIRM`, `GESTURE_THRESHOLD_ACTIVATE`, `grep -nE "glass\.blur\.|glass\.tint\.|space\.|radius\.|spring\.|haptic\." .spec/01-design.md`, `./gradlew :spike-glass:assemblePerf :app:assembleDebug`.

### Human gates
**Source:** D-19, Pitfall 8. Five `checkpoint:human-verify` gates (glass, spacing+radii, type, springs, haptics), each followed by its ADR; one `checkpoint:human-action` for the device connected over adb before any measurement.

## No Analog Found

| File | Role | Data Flow | Reason |
|---|---|---|---|
| `spike-glass/.../SceneBlur.kt`, `SceneSprings.kt`, `SceneHaptics.kt`, `SceneLook.kt`, `Backend.kt`, `Overscroll.kt` | component / utility | event-driven | Codebase is the stock template (one `Greeting`); use RESEARCH.md Patterns 1-6 |
| `spike-glass/scripts/measure.sh`, `summarize.py` | utility | batch | No scripts in repo; use RESEARCH "gfxinfo harness" and parse framestats by header name; run python with `-I` |

## Metadata

**Analog search scope:** `.spec/`, `app/`, `gradle/`, `settings.gradle.kts`, `.planning/phases/01-*`
**Files scanned:** ~25 (spec files grepped; 8 read in part)
**Pattern extraction date:** 2026-12-01
