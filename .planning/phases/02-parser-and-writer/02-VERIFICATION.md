---
phase: 02-parser-and-writer
verified: 2026-12-03T00:00:00Z
status: human_needed
score: 4/4 must-haves verified
covered_files: [".gitattributes", ".planning/phases/02-parser-and-writer/02-01-PLAN.md", ".planning/phases/02-parser-and-writer/02-01-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-02-PLAN.md", ".planning/phases/02-parser-and-writer/02-02-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-03-PLAN.md", ".planning/phases/02-parser-and-writer/02-03-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-04-PLAN.md", ".planning/phases/02-parser-and-writer/02-04-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-05-PLAN.md", ".planning/phases/02-parser-and-writer/02-05-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-06-PLAN.md", ".planning/phases/02-parser-and-writer/02-06-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-07-PLAN.md", ".planning/phases/02-parser-and-writer/02-07-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-08-PLAN.md", ".planning/phases/02-parser-and-writer/02-08-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-09-PLAN.md", ".planning/phases/02-parser-and-writer/02-09-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-10-PLAN.md", ".planning/phases/02-parser-and-writer/02-10-SUMMARY.md", ".planning/phases/02-parser-and-writer/02-11-PLAN.md", ".planning/phases/02-parser-and-writer/02-11-SUMMARY.md", ".spec/03-markdown-format.md", ".spec/decisions.md", ".spec/glossary.md", ".spec/testing.md", "build.gradle.kts", "core/.gitignore", "core/build.gradle.kts", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/Edit.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditApplier.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/LineOp.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/IndentUnit.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/LineKind.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/TaskState.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/EntryScanner.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/Hierarchy.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt", "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ClassificationTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/DayHeadingTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/EditInverseTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/EffectiveTagTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/EntryEditTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixtureIntegrityTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/HierarchyTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/OriginalDateTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ParentDragTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/RoundTripTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/StateEditTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/TagTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/TaskStateTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/TextNormalizerTest.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Docs.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fixtures.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Fuzz.kt", "core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/LineDiff.kt", "core/src/test/resources/fixtures/before-first-year.md", "core/src/test/resources/fixtures/bom-only.md", "core/src/test/resources/fixtures/bom.md", "core/src/test/resources/fixtures/children.md", "core/src/test/resources/fixtures/crlf.md", "core/src/test/resources/fixtures/emojis-highlights.md", "core/src/test/resources/fixtures/empty-task.md", "core/src/test/resources/fixtures/empty.md", "core/src/test/resources/fixtures/indent-invalid.md", "core/src/test/resources/fixtures/indent-valid.md", "core/src/test/resources/fixtures/malformed-headings.md", "core/src/test/resources/fixtures/migration-chain.md", "core/src/test/resources/fixtures/mixed-eol.md", "core/src/test/resources/fixtures/no-final-newline.md", "core/src/test/resources/fixtures/non-utf8.md", "core/src/test/resources/fixtures/section-marker.md", "core/src/test/resources/fixtures/spec-example.md", "core/src/test/resources/fixtures/states.md", "core/src/test/resources/fixtures/tabs.md", "core/src/test/resources/fixtures/tags.md", "core/src/test/resources/fixtures/trailing-spaces.md", "core/src/test/resources/fixtures/two-years.md", "core/src/test/resources/fixtures/year-only.md", "gradle/libs.versions.toml", "settings.gradle.kts"]
covered_digest: "v4:sha256:bb485ce6d047dc2f7d58ff7cae40f09423484a81775fe8ea9cf8a40b48432712"
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: human_needed
  previous_score: 4/4
  gaps_closed:
    - "G-02-1: 'Hacer subtarea de la anterior' deja la linea como hija real de la entrada anterior (ADR-121, FixEdits.kt, FixTest, barrido)"
    - "G-02-2: redaccion de 'fixture real' alineada con ADR-119 en testing.md, 03, glosario, ADR-027 y ADR-079"
    - "WR-02: el barrido solo tolera EMPTY_TEXT en ediciones con el propio texto"
  gaps_remaining: []
  regressions: []
human_verification:
  - test: "Reconfirmar G-02-1 en el UAT: leer ADR-121 y 03 §3.9 y confirmar que 'Hacer subtarea de la anterior' hace lo que el usuario decidio, incluidas las reglas derivadas"
    expected: "Con `- [ ] A`, `<tab>- [ ] B`, ` - [ ] M`, M queda con dos tabs y es hija de B; con unidad dominante de 4 espacios y B con un tab, M queda con 8 espacios; con una entrada anterior ya indentada y sin padre, M queda hija de ella; sin entrada anterior en el dia la accion se rechaza (NO_PREVIOUS_ENTRY). Se confirman tambien las reglas derivadas, marcadas como tales en ADR-121: entrada anterior = tarea o nota mas cercana sin cruzar un heading valido, saltando opacas, MalformedDayHeading y otras MalformedEntry (de ADR-110 y ADR-112); unidad dominante por conteo, tab en empate (de ADR-082); comprobacion del padre tras releer (de ADR-114)"
    why_human: "Solo la linea «Decision» de ADR-121 es del usuario (nivel +1 sea cual sea el nivel anterior; se ofrece siempre que haya entrada anterior; unidad dominante tambien con la entrada anterior en la otra unidad). Las demas reglas son derivadas de ADRs aprobados y estan etiquetadas como tales; CLAUDE.md regla 3 y la instruccion del usuario piden que las confirme el. El codigo y los tests ya implementan exactamente lo escrito, pero no pueden demostrar que el usuario las acepta."
---

# Fase 2: Parser y Writer, informe de verificacion

**Objetivo de la fase:** El diario real del usuario se puede leer a un modelo de lineas y toda accion de una sola linea se puede calcular como una edicion que solo toca sus propias lineas, probado en un modulo `core` Kotlin/JVM puro, sin UI, antes de que nada pueda escribir en el archivo real.
**Verificado:** 2026-12-03
**Estado:** human_needed
**Re-verificacion:** Si, tras los planes de cierre de brechas 02-10 y 02-11 (UAT con G-02-1 y G-02-2)

Nota de privacidad (ADR-079, D-02): no se abrio, cito, conto ni resumio a proposito el contenido de `core/src/test/resources/fixtures/private/bullet-journal.md`. Solo se comprobo que existe, que `git check-ignore` lo cubre y que `git ls-files | grep -c private` da 0. Una busqueda de anti-patrones con `grep -r` sobre `core/src` toco ese archivo de forma incidental (la salida incluyo una linea suya); no se usa ni se reproduce aqui, y no se hizo ninguna otra lectura.

## Logro del objetivo

### Verdades observables (criterios de exito de ROADMAP)

| # | Verdad | Estado | Evidencia |
|---|--------|--------|-----------|
| 1 | Leer y reescribir el fixture real y cada fixture sintetico da bytes identicos; un archivo no UTF-8 se rechaza como solo lectura y nunca se escribe | VERIFICADO | Sin cambios en `LosslessCodec`/`RoundTripTest` desde la verificacion anterior (`git diff 3939543 HEAD -- core` solo toca `FixEdits.kt`, `FixTest.kt`, `RealFixtureSweepTest.kt`). Ejecucion fresca (`--rerun-tasks`): `RoundTripTest` y el resto en verde, 0 omitidos, es decir, el fixture real se ejercio. |
| 2 | Cada linea se clasifica en exactamente un tipo; headings validados; estados y UNKNOWN; jerarquia; tags con herencia por union; relacion copia-original | VERIFICADO | Parser y modelo sin cambios; `ClassificationTest`, `DayHeadingTest`, `TaskStateTest`, `HierarchyTest`, `TagTest`, `EffectiveTagTest`, `OriginalDateTest`, `MigrationCopyTest` verdes en la ejecucion fresca. |
| 3 | Cada accion del writer cambia exactamente las lineas esperadas y su inverso restaura el contenido exacto | VERIFICADO | `FixEdits.kt` leido completo. `makeChildOfPrevious` calcula `previousEntryInDay` (indice de la tarea/nota mas cercana sin cruzar `YearHeading`/`DayHeading`), nivel = nivel previo + 1, indentacion = `dominantIndentUnit.prefix.repeat(level)`, y `rewriteEntry` emite un unico `ReplaceLine` conservando el `eol`; relee con `EntryScanner` (D-14) y con `Hierarchy.parents` exige padre == entrada anterior, si no `REPARSE_MISMATCH`. `hoistMalformedEntry` sin cambios de comportamiento (`requiredParent` nulo). `RealFixtureSweepTest` aplica cada accion en cada linea de cada fixture (real incluido), comprueba solo-propias-lineas con `LineDiff`, inverso exacto, y ahora `checkMakeChildOffer` y `checkMakeChildResult` (independientes de `FixEdits`) en cada `MalformedEntry`. |
| 4 | La suite `core` corre en verde en la JVM sin emulador; tests con fixture real omitidos si falta; `.gitignore` excluye `fixtures/private/` | VERIFICADO | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help --offline --rerun-tasks`: 17 XML, 170 tests, 0 skipped, 0 failures, 0 errors (suma de los atributos de los XML). Los tests con fixture real usan `assumeTrue` (omision, no fallo). `git check-ignore` cubre el archivo privado; `git ls-files | grep -c private` = 0. |

**Puntuacion:** 4/4 verdades verificadas (0 presentes con comportamiento sin verificar)

### Cierre de brechas del UAT

| Brecha | Estado | Evidencia |
|--------|--------|-----------|
| G-02-1 (make-child de la anterior) | CERRADA en codigo y spec; pendiente de reconfirmacion del usuario | Spec primero: `.spec/decisions.md` linea 483 `### ADR-121` con `**Reemplaza:** ADR-117`; ADR-117 conserva su texto y lleva `**Reemplazada por ADR-121**` (linea 458); solo la «Decision» se atribuye al usuario, las reglas derivadas llevan «derivado de ADR-110/112», «ADR-082», «ADR-114». `.spec/03-markdown-format.md` §3.9 (linea 134) refleja la regla con los ejemplos de dos tabs y 8 espacios y cita ADR-121. `.planning/REQUIREMENTS.md` EDIT-04 cita ADR-121. Codigo: ver verdad 3. Tests: `FixTest` (30 tests) fija el padre con `parentOf` en `assertEntryFix`; cubre niveles 0/1/2, anterior indentada sin padre, unidad dominante tab y 4 espacios con la anterior en la otra unidad, indentaciones malformadas, opacas/`MalformedDayHeading`/otra `MalformedEntry` intercaladas, nota, sin entrada anterior (`NO_PREVIOUS_ENTRY`), CRLF, inverso y reaplicacion rechazada. |
| G-02-2 (redaccion del fixture) | CERRADA | `grep despersonalizada` en `.spec/`: `testing.md` lineas 17, 24, 94, 97; `03-markdown-format.md` lineas 150 y 295; `glossary.md` linea 53; ADR-027 (linea 130) y ADR-079 (linea 309) con `**Matizada por ADR-119**` sin borrar su texto historico. ADR-119 sigue en la linea 473. Sin contenido ni medidas del fixture privado en esas lineas. |
| WR-01 de 02-REVIEW (primera revision) | CERRADO | Por G-02-1. 02-REVIEW.md (re-revision): Resuelto. |
| WR-02 de 02-REVIEW (primera revision) | CERRADO | `RealFixtureSweepTest.kt` solo tolera `EMPTY_TEXT` en la familia `OWN_TEXT` y registra fallo para cualquier otro rechazo; mensajes con etiqueta, accion, indice, tipo y razon (sin contenido). |

### Artefactos requeridos

| Artefacto | Esperado | Estado | Detalles |
|-----------|----------|--------|----------|
| `core/build.gradle.kts`, `settings.gradle.kts`, `build.gradle.kts` | Modulo JVM puro | VERIFICADO | Sin cambios; sin Android en `core` |
| `core/.../parse/*`, `model/*`, `dates/SpanishDates.kt`, `edit/*` | Parser, modelo, primitivas de edicion | VERIFICADO | Sin cambios desde la verificacion anterior; usados por parser y writer |
| `core/.../writer/FixEdits.kt` | `makeChildOfPrevious` con nivel previo + 1 y comprobacion de padre | VERIFICADO | Sustantivo, cableado a `Hierarchy.parents`, `JournalModel.dominantIndentUnit`, `EntryScanner`; ejercido por `FixTest` y por el barrido |
| `core/.../writer/{StateEdits,EntryEdits,TextNormalizer}.kt` | Acciones | VERIFICADO | Sin cambios; cubiertas por tests y barrido |
| `core/src/test/resources/fixtures/*.md` (23) | Fixtures sinteticos | VERIFICADO | Sin cambios |
| `core/src/test/resources/fixtures/private/bullet-journal.md` | Fixture real (git-ignorado) | VERIFICADO (existencia) | Presente, ignorado, contenido no inspeccionado a proposito |

### Verificacion de enlaces clave

| Desde | Hasta | Via | Estado | Detalles |
|-------|-------|-----|--------|----------|
| `FixEdits.makeChildOfPrevious` | `Hierarchy.parents` | comprobacion de `requiredParent` en `rewriteEntry` | CABLEADO | Linea con la comprobacion presente y ejercida por el barrido |
| `FixEdits.makeChildOfPrevious` | `JournalModel.dominantIndentUnit` | `prefix.repeat(level)` | CABLEADO | Probado con tab y 4 espacios dominantes |
| `RealFixtureSweepTest` | `FixEdits.makeChildOfPrevious` | tabla `actions` + `checkMakeChildOffer/Result` | CABLEADO | Invariante independiente sobre cada `MalformedEntry` |
| `.spec/03` §3.9 | `.spec/decisions.md` ADR-121 | cita explicita | CABLEADO | ADR-121 existe y nombra ADR-117 como reemplazada |
| Acciones del writer | `EditApplier` / `Edit` | `LineOp.*` con `expected` | CABLEADO | Sin cambios |

### Traza de flujo de datos (nivel 4)

No aplica (nucleo puro sin UI). Los datos fluyen de bytes a `Document`, `JournalModel` y `Edit`; el barrido los ejerce con el fixture real sin omitir.

### Spot-checks de comportamiento

| Comportamiento | Comando | Resultado | Estado |
|----------------|---------|-----------|--------|
| Suite `core` completa, fresca | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test :app:help --offline --rerun-tasks` | 17 XML; 170 tests, 0 omitidos, 0 fallos, 0 errores | PASS |
| `FixTest` presente y completo | recuento de `testcase` en el XML de `FixTest` | 30 | PASS |
| Sin rutas privadas versionadas | `git ls-files \| grep -c private` | 0 | PASS |

### Ejecucion de probes

Paso 7c: omitido; la fase no declara probes `scripts/*/tests/probe-*.sh`.

### Cobertura de requisitos

Los 14 IDs de la fase (TEST-01, PARSE-01..07, SC-01, EDIT-01..05) aparecen en el frontmatter `requirements:` de algun plan (02-10 declara EDIT-04 y TEST-01; 02-11 declara EDIT-04 y EDIT-05) y en REQUIREMENTS.md, todos `[x]` y `Complete` en la tabla de trazabilidad (lineas 190-203). No hay requisitos huerfanos.

| Requisito | Plan fuente | Estado | Evidencia |
|-----------|-------------|--------|-----------|
| TEST-01 | 02-01, 02-09, 02-10 | SATISFECHO | Modulo JVM, 23 fixtures sinteticos, real en `private/` ignorado y omitible; redaccion de specs alineada con ADR-119. La clausula del reloj falso no tiene uso en esta fase (nada en `core` lee «hoy»; insercion y `Clock` son de la fase 3) |
| PARSE-01 | 02-04 | SATISFECHO | `ClassificationTest` |
| PARSE-02 | 02-03, 02-04 | SATISFECHO | `DayHeadingTest`, `OriginalDateTest`, ADR-115, ADR-120 |
| PARSE-03 | 02-04 | SATISFECHO | `TaskStateTest` |
| PARSE-04 | 02-04, 02-05 | SATISFECHO | `HierarchyTest`, `ClassificationTest` |
| PARSE-05 | 02-04, 02-05 | SATISFECHO | `TagTest`, `EffectiveTagTest` |
| PARSE-06 | 02-05 | SATISFECHO | `MigrationCopyTest`, ADR-116 |
| PARSE-07 | 02-01 | SATISFECHO | `RoundTripTest` |
| SC-01 | 02-01, 02-09 | SATISFECHO | Ida y vuelta con fixture real y sinteticos, verde y no omitido |
| EDIT-01 | 02-06 | SATISFECHO | `StateEditTest` |
| EDIT-02 | 02-06 | SATISFECHO | `ParentDragTest`, ADR-111 |
| EDIT-03 | 02-07 | SATISFECHO | `EntryEditTest`, `TextNormalizerTest` |
| EDIT-04 | 02-08, 02-10, 02-11 | SATISFECHO (pendiente de reconfirmacion humana de G-02-1) | Codigo y tests conforme a ADR-121 y a la redaccion actual del requisito |
| EDIT-05 | 02-02, 02-09, 02-11 | SATISFECHO | `EditInverseTest`, barrido estricto |

### Anti-patrones encontrados

| Archivo | Linea | Patron | Severidad | Impacto |
|---------|-------|--------|-----------|---------|
| (ninguno) | | `TBD`/`FIXME`/`XXX`/`TODO`/`HACK` en codigo y specs de `core/src` | | Cero marcadores de deuda en codigo fuente y tests sinteticos (la unica coincidencia esta dentro del contenido del fixture privado, que es dato del usuario, no codigo) |
| `core/.../writer/FixEdits.kt` | 126-132 (en el fuente actual, comprobacion de `requiredParent`) | IN-04: guarda defensiva exigida por ADR-121 que hoy no puede dispararse; la doc de `REPARSE_MISMATCH` no la menciona | Info | Sin efecto en comportamiento; el barrido cubre la propiedad desde fuera |
| `ClassificationTest.kt`, `RoundTripTest.kt` | 95-103, 79 | IN-01 (arrastrado): aserciones tautologicas | Info | Sin impacto en cobertura real |
| `FixtureIntegrityTest.kt` | 271 | IN-02 (arrastrado): ruta relativa al directorio de trabajo | Info | Funciona bajo Gradle |
| `EntryEdits.kt` | 74-94 | IN-03 (arrastrado): borrar la ultima linea sin salto final; sin ADR | Info | Comportamiento fijado por test; falta ADR (CLAUDE.md regla 5) |

02-REVIEW.md (re-revision incremental): 0 criticos, 0 advertencias, 4 info; contrastado con el codigo leido. 02-REVIEW-DISPOSITION.md los deja en `open`.

### Verificacion humana requerida

#### 1. Reconfirmar G-02-1 en el UAT

**Prueba:** Leer ADR-121 y `.spec/03-markdown-format.md` §3.9 y confirmar que la accion «Hacer subtarea de la anterior» es lo que el usuario decidio, incluidas las reglas derivadas.
**Esperado:** Con `- [ ] A`, `<tab>- [ ] B`, ` - [ ] M`: M queda con dos tabs y es hija de B; con unidad dominante de 4 espacios y B con un tab, M queda con 8 espacios; con una entrada anterior indentada sin padre, M queda hija de ella; sin entrada anterior en el dia, la accion se rechaza. Y que acepta las reglas derivadas etiquetadas en ADR-121: alcance de «entrada anterior» (de ADR-110, ADR-112), definicion de unidad dominante (de ADR-082) y la comprobacion de padre (de ADR-114).
**Por que humano:** Solo la «Decision» de ADR-121 es del usuario; lo derivado esta etiquetado y debe confirmarlo el. El codigo y los tests implementan exactamente lo escrito, pero no demuestran la aceptacion del usuario (CLAUDE.md regla 3).

### Resumen de brechas

No hay brechas bloqueantes. Los cuatro criterios de exito se cumplen en codigo y en una ejecucion fresca (170 tests, 0 omitidos, fixture real ejercido). G-02-1 y G-02-2 estan cerradas en codigo y specs; el estado es `human_needed` unicamente porque el usuario debe reconfirmar G-02-1 (reglas derivadas de ADR-121) en el UAT.

Notas informativas, sin efecto en el estado:
- Los 4 hallazgos Info de 02-REVIEW.md siguen `open`; IN-03 (ADR pendiente por CLAUDE.md regla 5) es el unico con rastro de spec y conviene resolverlo antes de la fase 3.
- La casilla de 03 §7 sobre la confirmacion de «corregir» sigue sin marcar, coherente con que la confirmacion es de UI (fase 4).

---

_Verificado: 2026-12-03_
_Verificador: Claude (gsd-verifier)_
