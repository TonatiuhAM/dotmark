---
phase: 02-parser-and-writer
verified: 2026-12-03T00:00:00Z
status: human_needed
score: 4/4 must-haves verified
covered_files: [".gitattributes", ".planning/phases/02-parser-and-writer/02-01-PLAN.md", ".planning/phases/02-parser-and-writer/02-01-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-02-PLAN.md", ".planning/phases/02-parser-and-writer/02-02-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-03-PLAN.md", ".planning/phases/02-parser-and-writer/02-03-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-04-PLAN.md", ".planning/phases/02-parser-and-writer/02-04-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-05-PLAN.md", ".planning/phases/02-parser-and-writer/02-05-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-06-PLAN.md", ".planning/phases/02-parser-and-writer/02-06-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-07-PLAN.md", ".planning/phases/02-parser-and-writer/02-07-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-08-PLAN.md", ".planning/phases/02-parser-and-writer/02-08-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-09-PLAN.md", ".planning/phases/02-parser-and-writer/02-09-SUMMARY.md", ".spec/03-markdown-format.md", ".spec/decisions.md", ".spec/testing.md", "build.gradle.kts", "core/.gitignore", "core/build.gradle.kts", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/Edit.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditApplier.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/LineOp.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/IndentUnit.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/LineKind.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/TaskState.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/EntryScanner.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/Hierarchy.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ClassificationTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/DayHeadingTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/EditInverseTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/EffectiveTagTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/EntryEditTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixtureIntegrityTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/HierarchyTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/OriginalDateTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ParentDragTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/StateEditTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/TagTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/TaskStateTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/TextNormalizerTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Docs.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fixtures.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fuzz.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/LineDiff.kt", "core/src/test/resources/fixtures/before-first-year.md", "core/src/test/resources/fixtures/bom-only.md", "core/src/test/resources/fixtures/bom.md", "core/src/test/resources/fixtures/children.md", "core/src/test/resources/fixtures/crlf.md", "core/src/test/resources/fixtures/emojis-highlights.md", "core/src/test/resources/fixtures/empty-task.md", "core/src/test/resources/fixtures/empty.md", "core/src/test/resources/fixtures/indent-invalid.md", "core/src/test/resources/fixtures/indent-valid.md", "core/src/test/resources/fixtures/malformed-headings.md", "core/src/test/resources/fixtures/migration-chain.md", "core/src/test/resources/fixtures/mixed-eol.md", "core/src/test/resources/fixtures/no-final-newline.md", "core/src/test/resources/fixtures/non-utf8.md", "core/src/test/resources/fixtures/section-marker.md", "core/src/test/resources/fixtures/spec-example.md", "core/src/test/resources/fixtures/states.md", "core/src/test/resources/fixtures/tabs.md", "core/src/test/resources/fixtures/tags.md", "core/src/test/resources/fixtures/trailing-spaces.md", "core/src/test/resources/fixtures/two-years.md", "core/src/test/resources/fixtures/year-only.md", "gradle/libs.versions.toml", "settings.gradle.kts"]
covered_digest: "v4:sha256:3107a85658b0464af121397d92475623637495216a5d5a6648d64c954001e7a0"
behavior_unverified: 0
overrides_applied: 0
human_verification:
  - test: "Decidir la intencion de la accion 'Hacer subtarea de la anterior' (WR-01 de 02-REVIEW.md) cuando la entrada anterior no esta en el nivel 0, o cuando la entrada indentada anterior no tiene padre"
    expected: "O bien (a) se confirma la lectura literal de ADR-117 / 03 §3.9 ('exactamente un nivel', se ofrece si hay una entrada anterior en su dia) y se registra en un ADR junto con tests que fijen el padre resultante, o bien (b) se acuerda que la accion solo se ofrezca (o se rechace en el nucleo) cuando la linea reescrita realmente pase a ser hija de la entrada anterior inmediata"
    why_human: "El texto del spec ('subtarea de la anterior' en la etiqueta y en el criterio de aceptacion, 'exactamente un nivel' y 'entrada anterior en su dia' en el cuerpo) admite las dos lecturas. CLAUDE.md regla 3 manda parar y preguntar. Con `- [ ] A`, `<tab>- [ ] B`, ` - [ ] M`, el resultado `<tab>- [ ] M` queda como hermana de B (hija de A), no subtarea de B; con un primer entrada de dia ya indentada (sin padre, ADR-110) M queda sin padre. Ningun test fija el padre resultante (FixTest solo comprueba texto y nivel)."
  - test: "Resolver la redaccion pendiente de 'fixture real' en testing.md, 03 §3.1/§7 y ADR-027 / ADR-079 frente a ADR-119 (copia despersonalizada)"
    expected: "Los textos de spec describen el fixture real tal como es hoy (copia despersonalizada con estructura identica), o el usuario confirma que ADR-119 lo matiza suficientemente"
    why_human: "El usuario dejo este punto pendiente de forma deliberada; es una decision sobre redaccion de specs y CLAUDE.md prohibe improvisarla."
---

# Fase 2: Parser y Writer, informe de verificacion

**Objetivo de la fase:** El diario real del usuario se puede leer a un modelo de lineas y toda accion de una sola linea se puede calcular como una edicion que solo toca sus propias lineas, probado en un modulo `core` Kotlin/JVM puro, sin UI, antes de que nada pueda escribir en el archivo real.
**Verificado:** 2026-12-03
**Estado:** human_needed
**Re-verificacion:** No, verificacion inicial

Nota de privacidad (ADR-079, D-02): no se abrio, cito, conto ni resumio el contenido de `core/src/test/resources/fixtures/private/bullet-journal.md`. Solo se comprobo que existe, que `git check-ignore` lo cubre (regla `**/fixtures/private/` de `core/.gitignore`) y que `git ls-files` no contiene ninguna ruta `private`.

## Logro del objetivo

### Verdades observables (criterios de exito de ROADMAP)

| # | Verdad | Estado | Evidencia |
|---|--------|--------|-----------|
| 1 | Leer y reescribir el fixture real y cada fixture sintetico da bytes identicos; un archivo no UTF-8 se rechaza como solo lectura y nunca se escribe | VERIFICADO | `LosslessCodec.read` decodifica con `CodingErrorAction.REPORT` y devuelve `ParseResult.ReadOnly(bytes)` ante `CharacterCodingException`; `write` solo concatena BOM + `text` + `eol` de cada `RawLine` (nunca regenera desde el modelo). `RoundTripTest.realFixtureRoundTrip`, `syntheticFixturesRoundTrip`, `nonUtf8IsReadOnly`, `mixedEolPreserved`, `emptyAndBomOnly`, `fuzzRoundTrip`, `longLineRoundTrip` existen y pasan. Los tests con fixture real NO se omitieron (0 `skipped` en los 17 XML), es decir, corrieron de verdad contra el archivo git-ignorado. 23 fixtures sinteticos versionados, `.gitattributes` los marca `-text`. |
| 2 | Cada linea se clasifica en exactamente un tipo; headings validados; estados y UNKNOWN; jerarquia; tags con herencia por union; relacion copia-original deducida | VERIFICADO | `LineKind` sellado (una clasificacion por linea por tipo), `EntryScanner`, `HeadingParser`, `SpanishDates`, `Hierarchy.parents` (pila O(n), headings validos cortan, `MalformedEntry` fuera, ADR-110/112), `TagScanner`, `MigrationCopy`. Tests: `ClassificationTest`, `DayHeadingTest`, `TaskStateTest`, `HierarchyTest`, `TagTest`, `EffectiveTagTest`, `OriginalDateTest`, `MigrationCopyTest` (incluye cadenas y "sin copia") todos verdes. |
| 3 | Cada accion del writer cambia exactamente las lineas esperadas (diff tests) y su inverso restaura el contenido exacto | VERIFICADO | `StateEdits` (toggle, cancelar, des-cancelar, arrastre al padre), `EntryEdits` (editar, nota a tarea, borrar con descendientes), `FixEdits` (hoist, make-child, heading). Todas emiten `Edit` de `LineOp` con contenido esperado; `EditApplier` es todo-o-nada con verificacion de `expected` e inverso exacto (`EditInverseTest`, 14 tests). `RealFixtureSweepTest.checkReady` ejecuta cada accion en cada linea (sintetica y real) y verifica: tipo de op, indices fuera de la accion intactos (`LineDiff`), clase de las demas lineas sin cambio, borrado solo de objetivo + descendientes. Verdes. Matiz sobre una pregunta de intencion en `makeChildOfPrevious`: ver Verificacion humana (no afecta a "solo toca sus lineas"). |
| 4 | La suite `core` corre en verde en la JVM sin emulador; los tests con fixture real se omiten (no fallan) si falta; `.gitignore` excluye `fixtures/private/` | VERIFICADO | Reejecutado `./gradlew :core:test :app:help --offline` con `JAVA_HOME=/usr/local/android-studio/jbr`: exit 0; 17 XML, 157 tests, 0 skipped, 0 failures, 0 errors. `core/build.gradle.kts` usa solo `kotlin.jvm` + JUnit (sin Android). Los tests privados usan `Assume.assumeTrue(... != null)` (omision, no fallo). `core/.gitignore:18` contiene `**/fixtures/private/`; `git ls-files | grep -c private` = 0. |

**Puntuacion:** 4/4 verdades verificadas (0 presentes con comportamiento sin verificar)

### Artefactos requeridos

| Artefacto | Esperado | Estado | Detalles |
|-----------|----------|--------|----------|
| `core/build.gradle.kts`, `settings.gradle.kts`, `build.gradle.kts` | Modulo JVM puro | VERIFICADO | Plugin `kotlin.jvm`, JVM 11, sin dependencias Android |
| `core/.../parse/LosslessCodec.kt` | Codec byte a byte, UTF-8 estricto | VERIFICADO | Sustantivo y cableado (usado por tests y `JournalParser`) |
| `core/.../parse/{EntryScanner,HeadingParser,Hierarchy,JournalParser,TagScanner}.kt` | Clasificacion y jerarquia | VERIFICADO | Sustantivos, cableados desde `JournalParser.parse` |
| `core/.../model/*.kt`, `dates/SpanishDates.kt` | Modelo y fechas | VERIFICADO | Usados por parser y writer |
| `core/.../edit/{Edit,EditApplier,EditOutcome,LineOp}.kt` | Primitivas de edicion | VERIFICADO | Todas las acciones del writer las usan |
| `core/.../writer/{StateEdits,EntryEdits,FixEdits,TextNormalizer}.kt` | Acciones | VERIFICADO | Cubiertas por tests y por el barrido |
| `core/src/test/resources/fixtures/*.md` (23) | Fixtures sinteticos | VERIFICADO | Integridad por bytes en `FixtureIntegrityTest` |
| `core/src/test/resources/fixtures/private/bullet-journal.md` | Fixture real (git-ignorado) | VERIFICADO (existencia) | Presente en el worktree, ignorado por git, contenido no inspeccionado |

### Verificacion de enlaces clave

| Desde | Hasta | Via | Estado | Detalles |
|-------|-------|-----|--------|----------|
| Acciones del writer | `EditApplier` / `Edit` | `LineOp.*` con `expected` | CABLEADO | `RealFixtureSweepTest` aplica cada edicion y comprueba el resultado |
| Acciones del writer | Re-lectura (D-14) | `EntryScanner.scan` / `HeadingParser.classifyDay` sobre la linea candidata | CABLEADO | `REPARSE_MISMATCH` en `FixEdits`, `EntryEdits` |
| `JournalParser` | `Hierarchy`, `TagScanner`, `HeadingParser` | llamadas directas | CABLEADO | |
| `RealFixtureSweepTest` | `FixEdits`, `StateEdits`, `EntryEdits` | tabla `actions` | CABLEADO | Las 3 familias y las 11 acciones aparecen en la tabla |

### Traza de flujo de datos (nivel 4)

No aplica a UI; el nucleo es puro. Los datos fluyen de bytes reales a `Document`, a `JournalModel` y a `Edit`, y las pruebas los ejercen con el fixture real (no omitidos).

### Spot-checks de comportamiento

| Comportamiento | Comando | Resultado | Estado |
|----------------|---------|-----------|--------|
| Suite `core` completa | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help --offline` | exit 0; 157 tests, 0 omitidos/fallos/errores | PASS |
| Tests con fixture real no omitidos | revision de los XML de `RoundTripTest` y `RealFixtureSweepTest` | `realFixtureRoundTrip` y `realFixtureSweep` presentes sin `<skipped>` | PASS |

### Ejecucion de probes

Paso 7c: omitido; la fase no declara probes `scripts/*/tests/probe-*.sh`.

### Cobertura de requisitos

Los 14 IDs del encabezado de la fase aparecen en el frontmatter `requirements:` de algun plan y en REQUIREMENTS.md, todos marcados `Complete` en la tabla de trazabilidad. No hay requisitos huerfanos.

| Requisito | Plan fuente | Estado | Evidencia |
|-----------|-------------|--------|-----------|
| TEST-01 | 02-01, 02-09 | SATISFECHO | Modulo JVM, 23 fixtures sinteticos, fixture real en `private/` ignorado, tests privados omitibles. La clausula "hoy" por reloj falso no tiene uso en esta fase (ningun codigo de `core` lee la fecha de hoy; la insercion y `Clock` son de la fase 3), asi que no hay nada que inyectar todavia |
| PARSE-01 | 02-04 | SATISFECHO | `LineKind` + `ClassificationTest` |
| PARSE-02 | 02-03, 02-04 | SATISFECHO | `DayHeadingTest`, `OriginalDateTest`, ADR-115, ADR-120 |
| PARSE-03 | 02-04 | SATISFECHO | `TaskStateTest` |
| PARSE-04 | 02-04, 02-05 | SATISFECHO | `HierarchyTest`, `ClassificationTest` |
| PARSE-05 | 02-04, 02-05 | SATISFECHO | `TagTest`, `EffectiveTagTest` |
| PARSE-06 | 02-05 | SATISFECHO | `MigrationCopyTest`, ADR-116 |
| PARSE-07 | 02-01 | SATISFECHO | `RoundTripTest` (CRLF, mixto, BOM, sin salto final, no UTF-8) |
| SC-01 | 02-01, 02-09 | SATISFECHO | `realFixtureRoundTrip` + `syntheticFixturesRoundTrip` verdes y no omitidos |
| EDIT-01 | 02-06 | SATISFECHO | `StateEditTest` |
| EDIT-02 | 02-06 | SATISFECHO | `ParentDragTest`, ADR-111 |
| EDIT-03 | 02-07 | SATISFECHO | `EntryEditTest`, `TextNormalizerTest` |
| EDIT-04 | 02-08 | SATISFECHO con pregunta de intencion | `FixTest`; ver WR-01 en Verificacion humana. La redaccion del requisito ("one level of the file's unit") coincide literalmente con el codigo |
| EDIT-05 | 02-02, 02-09 | SATISFECHO | `EditInverseTest`, barrido exhaustivo |

### Anti-patrones encontrados

| Archivo | Linea | Patron | Severidad | Impacto |
|---------|-------|--------|-----------|---------|
| (ninguno) | | `TBD`/`FIXME`/`XXX`/`TODO`/`HACK` en `core/src` | | Cero marcadores de deuda |
| `core/src/test/.../RealFixtureSweepTest.kt` | 112-118 | WR-02: el barrido tolera `REPARSE_MISMATCH` en ediciones con el propio texto | Advertencia | Puede ocultar una regresion en normalizador, escaner o writer. No invalida la verdad 3: las demas ediciones y el resto de comprobaciones siguen exigentes. Arreglo propuesto en 02-REVIEW.md |
| `core/src/main/.../writer/FixEdits.kt` | 72-76 | WR-01: ver Verificacion humana | Advertencia | Pregunta de intencion del spec; no es un bug contra el texto literal |
| `core/src/test/.../ClassificationTest.kt`, `RoundTripTest.kt` | 95-103, 79 | IN-01: aserciones tautologicas | Info | Sin impacto en cobertura real |
| `core/src/test/.../FixtureIntegrityTest.kt` | 271 | IN-02: ruta relativa a `src/test/resources/fixtures` | Info | Funciona bajo Gradle |
| `EntryEdits.kt` | 74-94 | IN-03: borrar la ultima linea sin salto final deja el salto de la anterior; sin ADR | Info | Comportamiento defendible y fijado por test; falta ADR (CLAUDE.md regla 5) |

Los hallazgos de 02-REVIEW.md (0 criticos, 2 advertencias, 3 info) se contrastaron con el codigo: WR-01 se confirma leyendo `FixEdits.rewriteEntry` (siempre `expectedLevel = 1`) y `Hierarchy.parents` (el padre es la entrada previa con nivel estrictamente menor); WR-02 se confirma en las lineas 112-118 de `RealFixtureSweepTest.kt`.

### Verificacion humana requerida

#### 1. Intencion de "Hacer subtarea de la anterior" (WR-01)

**Prueba:** Revisar `.spec/03-markdown-format.md` §3.9, ADR-117 y el criterio de aceptacion de §7 ("subtarea de la anterior") y decidir cual lectura rige.
**Esperado:** Una de dos decisiones registradas: (a) lectura literal confirmada (exactamente un nivel, se ofrece con cualquier entrada anterior en el dia) con un ADR y tests que fijen el padre resultante; o (b) restringir la accion, en el nucleo, a los casos donde la linea resultante pase a ser hija de la entrada anterior inmediata (p. ej. nueva razon de rechazo o reuso de `NO_PREVIOUS_ENTRY`).
**Por que humano:** El texto admite ambas lecturas y CLAUDE.md regla 3 prohibe elegir "lo mas razonable". Con la lectura literal, para `- [ ] A` / `<tab>- [ ] B` / ` - [ ] M` el resultado es hermana de B; y con una primera entrada del dia ya indentada, M queda sin padre. En ambos casos la edicion toca solo su propia linea, de modo que el objetivo de la fase ("solo toca sus propias lineas") se cumple en cualquiera de las dos lecturas.

#### 2. Redaccion pendiente de "fixture real"

**Prueba:** Actualizar o confirmar la redaccion en `.spec/testing.md`, `.spec/03-markdown-format.md` y ADR-027 / ADR-079 frente a ADR-119 (copia despersonalizada con la misma estructura de lineas).
**Esperado:** Los specs reflejan la realidad actual del fixture real.
**Por que humano:** El usuario lo dejo pendiente de forma deliberada; es una decision de redaccion de specs.

### Resumen de brechas

No hay brechas bloqueantes. Los cuatro criterios de exito del ROADMAP se cumplen en el codigo y en una ejecucion fresca de la suite (157 tests en verde, fixture real ejercido y no omitido). El estado es `human_needed` unicamente por la pregunta de intencion del spec en WR-01 y por la redaccion de specs que el usuario dejo abierta.

Notas informativas, sin efecto en el estado:
- La casilla de 03 §7 "La accion corregir reescribe solo la linea afectada, previa confirmacion; ..." sigue sin marcar, coherente con que la confirmacion es de UI (el nucleo entrega `HeadingFixOutcome.Ready.preview`) y con que la intencion de WR-01 sigue abierta.
- WR-02 conviene corregirlo antes de la fase 3, para que el barrido siga siendo un detector real.

---

_Verificado: 2026-12-03_
_Verificador: Claude (gsd-verifier)_
