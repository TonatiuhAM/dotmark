---
phase: 03-insertion-and-atomic-file-i-o
reviewed: 2026-12-04T00:00:00Z
depth: standard
files_reviewed: 50
files_reviewed_list:
  - app/build.gradle.kts
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/dev/tonatiuham/dotmark/data/AndroidFileWatcher.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/AndroidPermissionChecker.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/AtomicWriter.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/FileOps.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/FileWatcher.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/Fingerprint.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/PermissionChecker.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/Recents.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/RepositoryState.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/SyncConflictMatcher.kt
  - build.gradle.kts
  - core/build.gradle.kts
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/EditAction.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/LineAnchor.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/MigrationActions.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/Edit.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditApplier.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/LineOp.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/DaySection.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/InsertionPlanner.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/Insertions.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/LineEnding.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/CopyBlock.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/MigrationEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/Document.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/IndentUnit.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/LineKind.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/TaskState.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/EntryScanner.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/Hierarchy.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/LosslessCodec.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/EntryEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/TextNormalizer.kt
  - settings.gradle.kts
findings:
  critical: 0
  warning: 5
  info: 6
  total: 11
  necessity: 0
status: issues_found
---

# Phase 3: Reporte de revisión de código

**Revisado:** 2026-12-04
**Profundidad:** standard
**Archivos revisados:** 50
**Estado:** issues_found

## Resumen

Se revisaron los 50 archivos de producción y de build de la fase 03 contra el contrato de `.spec/03-markdown-format.md` y `.spec/04-file-sync.md`. No hay bloqueantes: no se encontró ningún camino que altere líneas fuera de las de la acción en un uso de un solo repositorio por proceso. El códec sin pérdida, `EditApplier` (verificación de texto y separador de cada operación, resultado bien formado, todo o nada), el planificador de inserciones (separador dominante, última línea sin salto final, líneas en blanco reutilizadas) y el pipeline de escritura (releer, resolver conflictos sobre el modelo fresco, temporal oculto con `CREATE_NEW`, `force`, `ATOMIC_MOVE`, borrado del temporal ante cualquier fallo) cumplen lo especificado.

Los hallazgos se concentran en la robustez de `FileRepository` y del observador: una corrutina consumidora sin manejo de excepciones, una ventana en la que se pierden eventos al re-armar el `FileObserver`, una serialización que solo vale por instancia, y la ventana de lectura a rename que la propia spec deja abierta (OQ9). No se evaluó la necesidad (`necessity: 0`): la lectura de `necessity-review.md` se hizo y ningún hallazgo cumple la regla de evidencia.

## Warnings

### WR-01: El consumidor del observador no captura excepciones; un fallo mata la vigilancia o tumba el proceso

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:256-268`
**Issue:** `consume()` corre en `scope.launch` y llama a `refreshForEventsLocked` -> `loadLocked()` -> `readLocked()`, que solo captura `NoSuchFileException` e `IOException`. Cualquier otra excepción (`InvalidPathException` de `Paths.get` con una ruta guardada rara, `SecurityException`, `OutOfMemoryError` por el archivo sin tope de OQ10, o un `require`/`checkNotNull` del parser) sale de la corrutina. `SupervisorJob` no instala un `CoroutineExceptionHandler`, así que en Android llega al manejador de excepciones no capturadas del hilo y cierra la app. Si el entorno la absorbe, `observing` sigue en `true` y la vigilancia queda muerta en silencio hasta el siguiente `startObserving`. `write()`, en cambio, propaga la excepción al llamador, por lo que el comportamiento es asimétrico.
**Fix:** Envolver el cuerpo del bucle y publicar un estado de error en vez de dejar morir la corrutina:
```kotlin
mutex.withLock {
    try {
        refreshForEventsLocked(batch)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        _state.value = RepositoryState.ReadFailed(activePath.orEmpty())
    }
}
```
Opcionalmente, añadir un `CoroutineExceptionHandler` al scope por defecto.

### WR-02: Al re-armar el `FileObserver` se descarta también la vigilancia del directorio y se pierden eventos entre la lectura y el re-armado

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:249-253, 276-285`; `app/src/main/java/dev/tonatiuham/dotmark/data/AndroidFileWatcher.kt:19-37`
**Issue:** `refreshForEventsLocked` primero lee (`loadLocked()`) y después llama a `restartWatcherLocked()`. `AndroidFileWatcher.start()` hace `stop()` y crea un `FileObserver` nuevo que cubre archivo y directorio a la vez. Entre el fin de la lectura y el `startWatching()` no hay ningún observador activo. Si Syncthing reemplaza el archivo en esa ventana, el cambio no genera evento y no se vuelve a leer hasta que llegue otro evento o el resume (la spec exige que un cambio externo se refleje sin intervención, §7). Además el reinicio es innecesario para la vigilancia del directorio, que sobrevive al reemplazo del inodo; solo hace falta rehacer el watch del archivo. Como cada escritura propia termina en `MOVED_TO` con el nombre del activo, este reinicio ocurre en cada escritura.
**Fix:** Re-armar primero y leer después, de modo que cualquier cambio posterior quede cubierto por el nuevo observador:
```kotlin
if (namesActiveFile) restartWatcherLocked()
loadLocked()
```
Y, si la plataforma lo permite, mantener el observador del directorio y reemplazar solo el del archivo.

### WR-03: La serialización de escrituras es por instancia, pero el temporal tiene un nombre fijo por archivo

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:55, 329`; `app/src/main/java/dev/tonatiuham/dotmark/data/AtomicWriter.kt:12-31`
**Issue:** El `Mutex` es un campo de la instancia y el comentario final dice que no hay instancia global ("una por proceso, se cablea en la fase 4"). Si la fase 4 crea más de un `FileRepository` para el mismo archivo (por ejemplo el de la actividad y otro para el widget, el tile o "Compartir"; la spec 04 §6 exige "mismo pipeline" para ellos), o si algún componente corre en otro proceso, dos escrituras pueden mezclarse: `AtomicWriter.write` empieza con `deleteIfExists(temp)`, así que la escritura B borra el temporal de A y crea el suyo; A hace entonces `replace(temp, target)` sobre el temporal de B, a medio escribir, y el archivo del usuario queda truncado o con contenido de otra acción. Es la única ruta que encontré que viola "un fallo de escritura nunca deja el original truncado" (§7). Hoy no se alcanza porque no hay cableado, pero nada en el código lo impide.
**Fix:** Garantizar un único propietario por ruta: un registro de proceso (`ConcurrentHashMap<String, Mutex>` indexado por ruta canónica) que use el `Mutex` de la ruta en vez del de la instancia, o una fábrica singleton que lance si ya existe un repositorio. Si hay que soportar varios procesos, añadir un bloqueo de archivo (`FileChannel.tryLock`) sobre un archivo de candado propio. Cualquier variante que cambie el nombre del temporal requiere decisión de spec (ADR-135).

### WR-04: Ventana entre la relectura y el rename sin segunda verificación (pérdida de una edición externa)

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:150-169`; `app/src/main/java/dev/tonatiuham/dotmark/data/AtomicWriter.kt:16-31`
**Issue:** El archivo se lee, se planifica, se escribe el temporal completo con `fsync` y solo entonces se hace el rename. Si Syncthing o nvim reemplaza el archivo durante el `writeNew` (que incluye `force(true)` y en almacenamiento FUSE puede tardar decenas de milisegundos), el rename pisa esa versión sin verificar nada y la edición externa se pierde sin aviso, cuando la política de §3.5 prometía detectar el cambio. La spec lo deja explícitamente como pregunta abierta (04 §8, OQ9), por lo que aquí solo se señala el riesgo concreto; según CLAUDE.md corresponde preguntar al usuario antes de implementarlo.
**Fix:** Si se decide cubrirlo, comprobar justo antes del rename que el archivo sigue siendo el leído (por ejemplo tamaño y `lastModifiedTime` obtenidos al leer, o releer y comparar huella; el coste es una segunda lectura) y, si difiere, borrar el temporal y reintentar la resolución una vez. Registrar la decisión en `decisions.md` y cerrar OQ9.

### WR-05: `start()` no tolera una excepción de DataStore y el `DataStore` se crea sin manejador de corrupción

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt:35-37, 66-69`; `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:78-86`
**Issue:** `PreferenceDataStoreFactory.create(scope, produceFile)` no recibe `corruptionHandler`. Si el archivo de preferencias queda corrupto (muerte del proceso a mitad de escritura, restauración de backup), `dataStore.data.first()` lanza `CorruptionException` (una `IOException`). `FileRepository.start()` llama a `prefs.activeFile()` dentro de `serialized` sin capturar, por lo que la excepción llega al llamador en cada arranque: bucle de fallo permanente hasta borrar los datos de la app. Lo único que se pierde si se reinicia el almacén es la ruta activa y los recientes, que el usuario puede volver a elegir.
**Fix:**
```kotlin
PreferenceDataStoreFactory.create(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope,
    produceFile = { file },
)
```
Y en `start()` tratar un fallo de lectura de preferencias como `RepositoryState.NoFile`.

## Info

### IN-01: Los eventos del repositorio son de un solo uso, sin repetición, y se pierden si nadie los recoge o el búfer se llena

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:61, 156, 177, 310`
**Issue:** `MutableSharedFlow(extraBufferCapacity = 16)` sin `replay` y con `tryEmit`: un evento emitido sin suscriptores (el widget o una pantalla aún no recogiendo) o con el búfer lleno se descarta sin rastro. `ActionDiscarded` se emite además de devolverse en `WriteOutcome.Discarded`, de modo que una UI que atienda ambos mostraría el aviso dos veces. `ExternalChange` se emite antes de publicar el estado nuevo (línea 310 frente a 314/319), así que un colector en otro dispatcher puede ver todavía el estado anterior.
**Fix:** Decidir un único canal por aviso (el valor de retorno o el evento), publicar el estado antes de emitir el evento y documentar que los eventos son best effort.

### IN-02: `ioDispatcher` se ignora cuando se pasa `scope`

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:51-52`
**Issue:** El KDoc dice que el trabajo bloqueante corre en `ioDispatcher`, pero solo se usa para construir el `scope` por defecto. Quien pase un `scope` propio con otro dispatcher (por ejemplo `Dispatchers.Main`) ejecuta lectura, `fsync` y rename en ese hilo sin ninguna señal.
**Fix:** Envolver `block()` en `withContext(ioDispatcher)` dentro de `serialized`, o eliminar el parámetro y documentar que el `scope` debe usar un dispatcher de E/S.

### IN-03: El heading de año no reinicia la fecha del último día válido

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt:28-31, 43`
**Issue:** `lastValidDay` se conserva al cruzar un `# AAAA` (el código lo marca como suposición). Una entrada entre `# 2026` y el primer `##` de ese año hereda la fecha del último día del año anterior en el archivo (es decir, de un año posterior en el orden descendente). Con ese valor se calculan `Region`, `findMigrationCopy` y el filtro de Pendientes. La spec 03 §3.3 dice "el `DayHeading` válido más cercano por encima (con su año)", que tomado al pie de la letra coincide con el código, pero §3.5 trata el `# AAAA` como corte de la jerarquía, por lo que la lectura es ambigua.
**Fix:** Confirmar con el usuario si las entradas bajo un `# AAAA` sin día propio deben quedar sin fecha, y reflejarlo en el spec y en `JournalParser` (`lastValidDay = null` al ver un año).

### IN-04: `allowBackup="true"` respalda en la nube rutas locales del dispositivo

**File:** `app/src/main/AndroidManifest.xml:10-12`; `app/src/main/res/xml/data_extraction_rules.xml`
**Issue:** Las reglas de extracción son la plantilla vacía, por lo que el DataStore con la ruta activa y los recientes entra en el respaldo automático y se restaura en otro dispositivo, donde esas rutas no existen (aparecerán como no disponibles o `NotFound`). La spec 04 §5 define las preferencias como locales.
**Fix:** `android:allowBackup="false"`, o excluir el archivo del DataStore en `data_extraction_rules.xml` y `backup_rules.xml`.

### IN-05: Las líneas que no son entradas se anclan por año, no por día

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/LineAnchor.kt:34-37`; `core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt:43`
**Issue:** `dateOf` es nulo para headings, líneas en blanco y opacas, así que su `Region` es el año completo. Al deshacer una creación que añadió un bloque nuevo (inverso: borrar línea en blanco, heading y entrada), los anclajes de las líneas en blanco cuentan todas las líneas en blanco del año; cualquier cambio externo que sume o quite una en ese año cambia `identicalCount` y descarta el deshacer con `DUPLICATES_CHANGED`. Es seguro (la comprobación de contigüidad en `EditRetargeter.retarget` impide borrar una línea ajena) pero produce descartes que §3.5 no pide.
**Fix:** Si se quiere acotar, para las líneas en blanco adyacentes a un bloque borrado anclarlas respecto al heading del día en lugar de la región del año; de lo contrario, documentar la limitación en spec 04 §3.5.

### IN-06: `refresh()` no vuelve a armar el observador

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:101-106, 241-247`
**Issue:** Si el directorio vigilado desaparece o se remonta (almacenamiento externo, carpeta recreada por Syncthing), el `FileObserver` queda con watches inválidos sin error. `refresh()` (el hook de resume) lee y publica pero no re-arma, así que mientras se está observando no hay recuperación hasta un `startObserving`, `start` o `setActiveFile`. Hoy la fase 4 llamaría a `startObserving` al entrar en primer plano, lo que cubre el caso común.
**Fix:** Llamar a `restartWatcherLocked()` en `refresh()` cuando `observing` sea verdadero.

---

_Revisado: 2026-12-04_
_Revisor: Claude (gsd-code-reviewer)_
_Profundidad: standard_
