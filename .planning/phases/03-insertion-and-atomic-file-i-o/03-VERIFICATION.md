---
phase: 03-insertion-and-atomic-file-i-o
verified: 2026-12-04T00:00:00Z
status: passed
score: 5/5 must-haves verified
covered_files:
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-01-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-01-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-02-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-02-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-03-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-03-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-04-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-04-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-05-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-05-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-06-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-06-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-07-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-07-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-08-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-08-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-09-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-09-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-10-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-10-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-11-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-11-SUMMARY.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-12-PLAN.md"
  - ".planning/phases/03-insertion-and-atomic-file-i-o/03-12-SUMMARY.md"
  - "README.md"
  - "app/build.gradle.kts"
  - "app/src/main/AndroidManifest.xml"
  - "app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/AndroidFileWatcher.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/AndroidPermissionChecker.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/AtomicWriter.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/FileOps.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/FileWatcher.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/Fingerprint.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/PermissionChecker.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/Recents.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/RepositoryState.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/SyncConflictMatcher.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Color.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Theme.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Type.kt"
  - "app/src/main/keepRules/rules.keep"
  - "build.gradle.kts"
  - "core/build.gradle.kts"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/EditAction.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/LineAnchor.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/MigrationActions.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/Edit.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditApplier.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/LineOp.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/DaySection.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/InsertionPlanner.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/Insertions.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/LineEnding.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/CopyBlock.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/MigrationEdits.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/IndentUnit.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/LineKind.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/TaskState.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/EntryScanner.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/Hierarchy.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt"
  - "settings.gradle.kts"
covered_digest: "v4:sha256:2ea4234b08e37d8a1fdb5f5753e2be72b7cdba92a66f3e093c31b2fc81ff3709"
behavior_unverified: 0
overrides_applied: 0
---

# Fase 3: Informe de verificación (inserción y E/S atómica de archivos)

**Objetivo de la fase:** las entradas nuevas, las hijas y las copias de migración se insertan bajo la fecha correcta con el formato exacto, y toda escritura llega al archivo del usuario a través de un único repositorio que relee, verifica, escribe de forma atómica y maneja los conflictos de Syncthing, de modo que el archivo no puede corromperse ni quedar a medio escribir.
**Verificado:** 2026-12-04
**Estado:** passed
**Reverificación:** No, verificación inicial

Posición adversarial: se partió de la hipótesis de que las tareas estaban hechas y el objetivo no. Se leyó el código real (`InsertionPlanner`, `Insertions`, `MigrationEdits`, `CopyBlock`, `ConflictResolver`, `LineAnchor`, `AtomicWriter`, `FileOps`, `FileRepository`, adaptadores Android) y se ejecutó de nuevo la suite JVM completa; no se tomó ninguna afirmación de los SUMMARY como evidencia.

## Logro del objetivo

### Verdades observables (contrato del ROADMAP)

| # | Verdad | Estado | Evidencia |
|---|--------|--------|-----------|
| 1 | Una entrada insertada cae bajo el heading correcto en todos los casos de testing §4.4 (día existente tras la última línea no vacía y primero de duplicados; día faltante en su posición cronológica con bloque de líneas en blanco; año faltante antes del primer `# AAAA` con el contenido sin fecha arriba; 31 dic a 1 ene; archivo vacío; heading mal formado de hoy: se crea el correcto y el malformado queda intacto) y el diff no muestra otra línea cambiada | ✓ VERIFIED | `InsertionPlanner.underDate` (`core/.../insertion/InsertionPlanner.kt:68-102`) usa `DaySection.firstHeadingOf` (por fecha parseada, nunca por texto), `endOf` (termina en cualquier `# ` o `## `), `lastNonBlank`, `firstOlderDayIn` (ignora malformados), `firstOlderYear`; reutiliza línea en blanco previa y añade la posterior solo si sigue una línea. `Insertions.createEntry` re-parsea el documento editado y rechaza (`REPARSE_MISMATCH`) si fecha, tipo, tags, nivel o headings creados no se leen como se pretendía. Tests: `InsertionTest` (16), `InsertionYearTest` (9, incluye `dec31ToJan1`, `emptyFile`, `bomOnlyFile`), `InsertionHeadingFormatTest`, `InsertionEolTest` (13), `ChildInsertionTest` (10), `InsertionFuzzTest`, `InsertionRealFixtureTest` (ejecutado con el fixture real, 0 omitidos). `RepositoryDiffTest` mide por `ByteDiff` que solo cambian las líneas esperadas |
| 2 | Migrar convierte la original y sus subtareas pendientes en `[>]` e inserta la copia (padre, subtareas pendientes, notas hijas) bajo mañana; des-migrar restaura y borra la copia solo si no se modificó; todo o nada en una escritura | ✓ VERIFIED | `MigrationEdits.migrate` construye un único `Edit` (`stateOps + plan.edit.ops`), planifica la inserción sobre el documento ya cambiado y valida `readsBackAsIntended` antes de devolver `Ready`; `unmigrate` borra la copia solo si `actual == CopyBlock.copyLines(...)` línea a línea, si no devuelve `copyKept = true` (`ActionWarning.COPY_KEPT`) y revierte solo el lado original; `revertsOnlyItsOwnLines` comprueba cada línea. `MigrationActions` ancla la original con su bloque de descendientes. Tests: `MigrateTest` (21), `UnmigrateTest` (18, `modifiedCopyTextKept`, `copyChildAddedKept`, `copyNoteChangedKept`, `sameDayCopyDeleted`), `MigrationActionTest`, `RepositoryDiffTest.migrateRewritesTheOriginalAndAddsTheCopyBlock` y `unmigrateRevertsTheOriginalAndRemovesTheCopy` |
| 3 | Toda escritura pasa por relectura, política de conflictos, temporal oculto `.<nombre>.dotmark-tmp` y rename atómico; un fallo antes del rename deja el original intacto; un temporal huérfano se borra en el siguiente arranque; las escrituras concurrentes se serializan | ✓ VERIFIED | `FileRepository.writeLocked` (líneas 148-179): permiso, `loadLocked()` (relectura), `ConflictResolver.resolve` sobre el modelo fresco, `EditApplier.apply` sobre el documento fresco, `AtomicWriter.write` (`deleteIfExists(temp)`, `writeNew` con `CREATE_NEW` + `force(true)`, `replace` con `ATOMIC_MOVE`; cualquier `Throwable` borra el temporal y se relanza). Huella nueva guardada antes de soltar el mutex y evento `Written`. `serialized` = `scope.async { mutex.withLock {...} }.await()`. Orphan: `loadLocked(cleanOrphanTemp = true)` solo en `start()` y `setActiveFile()`, solo `.<activo>.dotmark-tmp`. Tests: `AtomicFileWriterTest` (fallo en temp, temp parcial, move, symlink plantado, bytes exactos), `WriteSerializationTest` (20 escrituras concurrentes, `maxActive == 1`, el llamador cancelado no abandona la escritura), `OrphanTempCleanupTest`. Dispositivo (aprobado por el usuario): rename atómico en almacenamiento compartido OK |
| 4 | Un archivo cambiado se maneja por tipo de acción (inserciones reintentadas; líneas concretas solo si siguen iguales, si no se descartan con los datos de "Ver qué pasó"; compuestas todo o nada); los cambios externos se detectan al abrir, al volver y con un observador de archivo y directorio sin recargar por escrituras propias; los `.sync-conflict` del activo se informan y no se tocan | ✓ VERIFIED | `ConflictResolver.resolve`: `InsertAction` re-planifica sobre el modelo fresco; `AnchoredAction` re-encuentra por contenido exacto en la misma región, con ordinal entre idénticas y comprobación de bloque de descendientes (`Anchors.find`), si no devuelve `Discarded(DiscardInfo(attempted, lineBefore, lineNow, reason))`; `EditAction` re-targetea. Observador: `startObserving`/`stopObserving`, consumidor con ventana de 250 ms, re-armado al ver el nombre del activo, escritura propia reconocida por huella (no publica). `refresh()` es el hook de resume. `conflictNamesOf` solo compara nombres (`SyncConflictMatcher`), nunca abre ni borra. Tests: `ConflictResolverTest` (17), `ConflictPolicyRepositoryTest` (8), `ExternalChangeReloadTest` (14: ráfaga agrupada, `ownWriteNoReload`, re-armado, conflictos que aparecen y desaparecen), `FileRepositoryReadTest.conflictNamesListedAndUntouched`, `SyncConflictMatcherTest`. Dispositivo: `FileObserver` real y ronda real con Syncthing (38,7 s, sin `.dotmark-tmp` ni `sync-conflict` en el PC) |
| 5 | Los tests del repositorio (testing §4.4 a §4.5) pasan en local, un archivo sintético de 10.000 líneas se parsea sin retraso perceptible, y no existe ruta de escritura fuera del repositorio | ✓ VERIFIED | Suite completa re-ejecutada ahora con `--rerun-tasks`: 444 tests, 0 fallos, 0 errores, 0 omitidos (XML de resultados sumados), con el fixture privado presente. `ArchitectureGuardTest` escanea `app/src/main` y falla ante cualquier API que mute archivos fuera de `data/FileOps.kt`; un grep independiente de `Files.`, `FileOutputStream`, `writeText`, `renameTo`, `.delete(` en `app` y `core` no encuentra nada fuera de `FileOps.kt`. `core` es puro (`coreIsPure`). 10.000 líneas: `ReadPerformanceSmokeTest` en JVM y mediana de 95,8 ms en el Z Fold (límite 100 ms, ADR-133), evidencia humana aprobada por el usuario |

**Puntuación:** 5/5 verdades verificadas (0 presentes con comportamiento sin verificar).

Las verdades dependientes de comportamiento (cancelación, serialización, limpieza ante fallo, observador) no se aceptaron por presencia de símbolos: cada una tiene un test que las ejercita (`cancelledCallerDoesNotAbandonWrite`, `concurrentWritesNeverOverlap`, `assertFailureLeavesOriginal`, `ownWriteNoReload`, `burstCoalesced`), todos pasaron en la ejecución de hoy.

### Artefactos requeridos

| Artefacto | Esperado | Estado | Detalle |
|-----------|----------|--------|---------|
| `core/.../insertion/InsertionPlanner.kt`, `Insertions.kt`, `DaySection.kt`, `LineEnding.kt` | Algoritmo de inserción §3.8 | ✓ VERIFIED | Sustantivo (133 y 136 líneas), cableado: `Actions.createEntry` y `MigrationEdits` los usan |
| `core/.../migrate/CopyBlock.kt`, `MigrationEdits.kt` | Migrar y des-migrar compuestos | ✓ VERIFIED | `MigrationActions.migrate/unmigrate` los invocan |
| `core/.../action/*` (`Action`, `Actions`, `ConflictResolver`, `EditAction`, `LineAnchor`, `MigrationActions`) | Intención reintentable y política de conflictos | ✓ VERIFIED | `FileRepository.write(action)` llama `ConflictResolver.resolve` |
| `app/.../data/AtomicWriter.kt`, `FileOps.kt` | Temporal oculto + rename atómico, único punto de mutación | ✓ VERIFIED | `FileRepository` es su único consumidor de producción |
| `app/.../data/FileRepository.kt` | Repositorio único: leer, escribir, observar, conflictos, recientes | ✓ VERIFIED | 330 líneas, sin `companion object`; todo bajo un `Mutex` |
| `app/.../data/Fingerprint.kt` | SHA-256 de los bytes exactos | ✓ VERIFIED | 64 hex minúsculas; `FingerprintTest` |
| `app/.../data/PreferencesStore.kt`, `Recents.kt` | Activo y últimos 5 en DataStore, nunca datos de tareas | ✓ VERIFIED | `RecentsTest`, `PreferencesStoreTest` |
| `app/.../data/AndroidPermissionChecker.kt`, `AndroidFileWatcher.kt`, manifiesto | `isExternalStorageManager()` en cada llamada; `FileObserver` sobre archivo y directorio | ✓ VERIFIED | Manifiesto declara `MANAGE_EXTERNAL_STORAGE`; instrumentados en `app/src/androidTest` (5 clases) ejecutados en el dispositivo |
| `app/.../data/SyncConflictMatcher.kt` | Reconocer nombres `*.sync-conflict-*` del activo | ✓ VERIFIED | Solo compara nombres |
| `README.md` | Regla `.*.dotmark-tmp` documentada | ✓ VERIFIED | Líneas 5-11 |

### Enlaces clave (cableado)

| Desde | Hacia | Vía | Estado |
|-------|-------|-----|--------|
| `FileRepository.writeLocked` | `ConflictResolver.resolve` | llamada sobre el modelo recién leído | ✓ WIRED |
| `FileRepository.writeLocked` | `EditApplier.apply` + `LosslessCodec.write` | edición aplicada al documento fresco, bytes exactos | ✓ WIRED |
| `FileRepository.writeLocked` | `AtomicWriter.write` → `FileOps.writeNew/replace` | única ruta de mutación | ✓ WIRED |
| `Actions.createEntry`, `MigrationActions.*` | `Insertions`, `MigrationEdits` | `InsertAction`/`AnchoredAction.plan` | ✓ WIRED |
| `FileRepository.consume` | `refreshForEventsLocked` → `loadLocked` | canal de eventos con ventana de 250 ms, bajo el mismo mutex | ✓ WIRED |
| `AndroidFileWatcher` | `FileRepository.armWatcherLocked` | interfaz `FileWatcher` | ✓ WIRED |
| `FileRepository.loadLocked` | `SyncConflictMatcher.conflictsIn(ops.list(dir))` | `conflictFiles` StateFlow | ✓ WIRED |
| `MainActivity` / `AppContainer` | `FileRepository` | cableado de la instancia única | NO APLICA a esta fase: pertenece a ARCH-02 (Fase 4); el ROADMAP lo asigna ahí y `ArchitectureGuardTest.noGlobalRepositoryInstance` lo documenta |

### Trazado de flujo de datos (Nivel 4)

| Artefacto | Variable | Fuente | Produce datos reales | Estado |
|-----------|----------|--------|----------------------|--------|
| `RepositoryState.Loaded` | `model` | `ops.read` → `LosslessCodec.read` → `JournalParser.parse` | Sí (bytes del archivo) | ✓ FLOWING |
| `WriteOutcome.Written` | `model`, `inverse` | `EditApplier.apply` sobre el documento releído | Sí | ✓ FLOWING |
| `conflictFiles` | nombres | `ops.list(directorio)` filtrado por `SyncConflictMatcher` | Sí | ✓ FLOWING |
| `recentFiles` | lista | `prefs.recents()` + `ops.exists` | Sí | ✓ FLOWING |

### Comprobaciones de comportamiento

| Comportamiento | Comando | Resultado | Estado |
|----------------|---------|-----------|--------|
| Suite JVM completa | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest --rerun-tasks` (salida a archivo) | `BUILD SUCCESSFUL`, EXIT 0; XML sumados: 444 tests, 0 fallos, 0 errores, 0 omitidos | ✓ PASS |
| Ningún camino de escritura fuera de `FileOps.kt` | grep de APIs mutadoras en `app/src/main` y `core/src/main` | Sin coincidencias fuera de `FileOps.kt` (las coincidencias de `.delete(`/`Files.` en `FileRepository` son nombres de StateFlow como `_conflictFiles`, no llamadas) | ✓ PASS |
| Fixture privado no versionado | `git ls-files` filtrado por `private`; `git check-ignore` | 0 archivos rastreados; ignorado por `.gitignore:18` | ✓ PASS |
| Regla `.stignore` documentada | `grep dotmark-tmp README.md` | Presente | ✓ PASS |

El contenido de `core/src/test/resources/fixtures/private/bullet-journal.md` no se imprimió ni se copió.

### Evidencia humana ya aprobada (no se vuelve a solicitar)

Verificaciones solo de dispositivo del plan 03-09, ejecutadas en el Z Fold y aprobadas por el usuario, según `03-09-SUMMARY.md` y `03-VALIDATION.md`: rename atómico en almacenamiento compartido (`OK (2 tests)`), `FileObserver` real (paquete `OK (12 tests)`), revocación y re-concesión del permiso (`OK (2 tests)` cada una), mediana de 10.000 líneas de 95,8 ms (repeticiones 94,4 y 92,4 ms) y ronda real con Syncthing (38,7 s, sin temporales ni conflictos).

### Ejecución de sondas

No se declaran sondas `probe-*.sh` en los PLAN: Step 7c no aplica.

### Cobertura de requisitos

Los 13 IDs de la fase están declarados en los frontmatter de los PLAN (unión: 03-01 INS-01..04, SC-02; 03-02 SYNC-03; 03-03 SYNC-01; 03-04 INS-05, SC-02; 03-05 SYNC-04; 03-06 INS-05, INS-04, SC-02, SYNC-04; 03-07 SYNC-01..04, SYNC-06; 03-08 SYNC-05, SYNC-06, ARCH-01, SC-02; 03-09 SYNC-01, 02, 03, 05; 03-10 los 13; 03-11 SYNC-01, SYNC-06; 03-12 SYNC-03, SYNC-04). Ninguno huérfano: `REQUIREMENTS.md` asigna exactamente esos 13 a la Fase 3 y todos aparecen en algún PLAN.

| Requisito | Plan(es) fuente | Descripción | Estado | Evidencia |
|-----------|-----------------|-------------|--------|-----------|
| INS-01 | 03-01, 03-10 | Inserción bajo el primer heading válido de D, tras la última línea no vacía | ✓ SATISFIED | `DaySection` + `underDate`; `InsertionTest.existingDaySpecExample`, `blankLinesInsideSectionDoNotEndIt`, `firstOfDuplicateHeadings` |
| INS-02 | 03-01, 03-10 | Heading faltante con año existente, formato de bloque, malformado intacto | ✓ SATISFIED | `underDate` ramas con `yearIndex`; `newDaySpecExample`, `malformedHeadingWithDsDateIsNeitherSectionNorAnchor` |
| INS-03 | 03-01, 03-10 | Año faltante, 31 dic a 1 ene, archivo vacío | ✓ SATISFIED | `InsertionYearTest` completo |
| INS-04 | 03-01, 03-06, 03-10 | Hija tras los hijos existentes, una unidad más; separador y final sin salto | ✓ SATISFIED | `Insertions.createChild`; `ChildInsertionTest`, `InsertionEolTest` |
| INS-05 | 03-04, 03-06, 03-10 | Migrar/des-migrar compuesto todo o nada | ✓ SATISFIED | `MigrationEdits`; `MigrateTest`, `UnmigrateTest` |
| SYNC-01 | 03-03, 03-07, 03-09, 03-10, 03-11 | Activo y recientes en preferencias, permiso, revocación, recientes no disponibles | ✓ SATISFIED | `PreferencesStore`, `Recents`, `PermissionStateTest`, `RecentsTest`; revocación verificada en dispositivo |
| SYNC-02 | 03-07, 03-09, 03-10 | Lectura con huella, fuera del hilo principal, 10.000 líneas, no UTF-8 solo lectura | ✓ SATISFIED | `FileRepositoryReadTest`, `ReadPerformanceSmokeTest`; 95,8 ms en dispositivo |
| SYNC-03 | 03-02, 03-07, 03-09, 03-10, 03-12 | Pipeline serializado con temporal oculto y rename atómico, huérfano, `.stignore` documentado | ✓ SATISFIED | `AtomicWriter`, `WriteSerializationTest`, `OrphanTempCleanupTest`, README |
| SYNC-04 | 03-05, 03-06, 03-07, 03-10, 03-12 | Política de conflictos por tipo de acción y datos de "Ver qué pasó" | ✓ SATISFIED | `ConflictResolver`, `ConflictPolicyRepositoryTest`; ver advertencias sobre OQ de hija |
| SYNC-05 | 03-08, 03-09, 03-10 | Observador de archivo y directorio, huella para escrituras propias, sin servicio en segundo plano | ✓ SATISFIED | `ExternalChangeReloadTest`; dispositivo y Syncthing reales. Ver advertencia WR-02 |
| SYNC-06 | 03-07, 03-08, 03-10, 03-11 | Informar `*.sync-conflict-*` del activo sin tocarlos | ✓ SATISFIED | `SyncConflictMatcher`, `conflictNamesOf` |
| ARCH-01 | 03-08, 03-10 | Un repositorio dueño del archivo; sin ruta de escritura fuera de él | ✓ SATISFIED | `ArchitectureGuardTest` (5 tests) y grep independiente. La instancia única por proceso la cablea ARCH-02 (Fase 4); ver advertencia WR-03 |
| SC-02 | 03-01, 03-04, 03-06, 03-08, 03-10 | Cada acción modifica exactamente las líneas esperadas | ✓ SATISFIED | `RepositoryDiffTest` (14 acciones + deshacer + descartada + sin cambio + dos escrituras seguidas) con `ByteDiff` |

### Anti-patrones encontrados

| Archivo | Línea | Patrón | Severidad | Impacto |
|---------|-------|--------|-----------|---------|
| (todos los fuentes de `app/src` y `core/src`) | n/a | `TBD`, `FIXME`, `XXX`, `TODO`, `HACK`, "not yet implemented" | n/a | Ninguna coincidencia |
| `core/.../insertion/InsertionPlanner.kt` | 44 | Aviso del compilador "Condition is always 'true'" | ℹ️ Info | Condición redundante, sin efecto en el comportamiento |

Sin stubs ni valores vacíos fijos que lleguen a salida visible. Ningún marcador de deuda.

### Hallazgos de 03-REVIEW.md frente a las verdades (0 críticos, 5 advertencias, 6 info)

Se evaluó si alguna advertencia deja sin cumplir un must-have. Conclusión: ninguna lo hace, porque cada una describe un riesgo fuera del alcance probado de las verdades de la fase o una pregunta abierta de la spec; todas siguen `open` en `03-REVIEW-DISPOSITION.md`.

| ID | Veredicto sobre los must-have | Clasificación |
|----|-------------------------------|---------------|
| WR-04 (ventana entre relectura y rename; OQ9) | La spec 04 §3.4 define "verificar" como relectura más política de conflictos, y §8 deja explícitamente abierta la segunda comprobación de huella antes del rename (OQ9). La verdad 3 y 4 se cumplen tal como está especificado; no es un incumplimiento. Pero es un riesgo real de perder una edición externa sin aviso | ⚠️ WARNING: decisión del usuario solicitada sobre OQ9 (CLAUDE.md regla 4) |
| WR-03 (mutex por instancia, temporal de nombre fijo) | Con una sola instancia, la serialización queda demostrada (`concurrentWritesNeverOverlap`). Si la Fase 4 cableara dos repositorios para el mismo archivo se perdería la garantía y un rename podría tomar un temporal ajeno. Hoy nada lo impide en código, solo el diseño (ARCH-01/ARCH-02) | ⚠️ WARNING: obligar la instancia única al cablear ARCH-02, o decidir en spec un bloqueo por ruta (ADR-135 afectado) |
| WR-02 (re-armado del observador pierde eventos) | SYNC-05 se verificó en dispositivo con Syncthing real. Existe una ventana estrecha entre el fin de la lectura y el `startWatching()` del observador nuevo en la que un reemplazo externo no genera evento; el resume y el siguiente evento lo recuperan | ⚠️ WARNING: invertir el orden (re-armar y luego leer) es un cambio pequeño |
| WR-01 (el consumidor no captura excepciones) | Robustez ante entradas anómalas (ruta guardada inválida, OOM por OQ10); no afecta a los caminos probados | ⚠️ WARNING |
| WR-05 (DataStore sin manejador de corrupción) | Robustez; no afecta a las verdades | ⚠️ WARNING |
| IN-01..IN-06 | Calidad y bordes de casos de la Fase 4 (eventos best effort, dispatcher, heading de año, `allowBackup`, anclaje de blancos por año, `refresh()` sin re-armar) | ℹ️ Info |

Puntos de spec aún abiertos que acotan lo que se verificó (todos aprobados como lectura literal por el usuario en 03-10 y registrados en spec 03 §8 y spec 04 §8): OQ1 "(o más tarde)" lectura b, OQ6 al OQ10, y que una hija nueva cuyo padre cambió por fuera se descarta en lugar de reintentarse (spec 04 §8, última viñeta; el código la trata como `AnchoredAction` anclada al padre). No bloquean la fase, pero deben resolverse antes de que la UI de la Fase 4 dependa de ese comportamiento.

### Contabilidad de documentación (CLAUDE.md regla 5)

- Spec 03 `Implementado` (17 criterios marcados, queda "corregir" para la UI); ADR-119..ADR-136 añadidos sin tocar líneas existentes.
- Spec 04 y spec 06 permanecen `Aprobado` con fecha actualizada: el plan 03-10 lo dispuso así a propósito (los criterios restantes dependen de la UI de la Fase 4: avisos, pantalla y widget). `testing.md` marca §4.1 a §4.5 y deja §4.6 abierto. Se considera coherente y no es un hueco de la fase.
- `ROADMAP.md` aún muestra la casilla de la Fase 3 sin marcar en el índice; lo actualiza el orquestador.

### Resumen de brechas

No hay brechas bloqueantes. El objetivo de la fase se alcanza: la inserción produce el formato exacto y deja el diff limitado a las líneas de la acción (incluidos migrar, des-migrar y deshacer), y toda escritura pasa por `FileRepository`, que relee, aplica la política de conflictos sobre el contenido fresco, escribe a un temporal oculto y renombra de forma atómica; los fallos dejan el original intacto, hay un único punto de mutación vigilado por un test de arquitectura, y el rendimiento y el comportamiento en el dispositivo real fueron aprobados por el usuario.

Seguimiento recomendado (no bloquea el paso a la Fase 4): decidir OQ9 (WR-04), resolver la lectura de la hija con padre cambiado, tratar WR-01, WR-02 y WR-05 como correcciones menores, y fijar la instancia única del repositorio al cablear `AppContainer` (WR-03).

---

_Verificado: 2026-12-04_
_Verificador: Claude (gsd-verifier)_
