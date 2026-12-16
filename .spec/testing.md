# Estrategia de pruebas

## 1. Propósito
Asegurar lo más crítico de dotmark: **que el archivo del usuario nunca se corrompe ni se altera fuera de las líneas de cada acción**. El resto (UI, widget, plegable) se prueba después, sobre esa base.

## 2. Alcance
### Incluye
- Tests unitarios del núcleo puro `core` (parser, ediciones, inserción y fechas): [03](03-markdown-format.md).
- Tests del repositorio (escritura atómica, política de conflictos, observer): [04](04-file-sync.md).
- Tests de casos de uso (incluido deshacer), UI y widget.

### No incluye
- Tests contra el archivo **real** de Syncthing: siempre sobre la copia fixture.
- **CI en GitHub Actions:** no por ahora (ADR-079). Los tests se ejecutan en local, pero son **obligatorios y deben ser exhaustivos**: protegen el archivo del usuario (ADR-100).

## 3. Fixtures (ADR-079)
- **Fixture real:** copia del archivo del usuario, entregada **al iniciar el proyecto**. Puede contener datos personales y el repositorio es **público**, así que **no se versiona**: va en `core/src/test/resources/fixtures/private/` y esa carpeta está en `.gitignore`. Los tests que lo usan se **omiten** (no fallan) si el archivo no existe.
- **Fixtures sintéticos** (versionados), mínimos y por caso: vacío, solo año, contenido antes del primer año, `==SECCION==`, emojis, tabs, espacios finales, CRLF, sin salto final, headings mal formados (un dígito, día de la semana incorrecto), estados `[/]`, `[X]`, `[?]`, indentación con tab y con 4 espacios, indentación no válida, hijos de tareas y notas, varios tags, tags en minúsculas, `- [ ]` sin texto, archivo no UTF-8.
- "Hoy" se **inyecta** (reloj falso) en todos los tests de fechas.

## 4. Casos críticos

### 4.1 Ida y vuelta (obligatorio)
- [x] Fixture real: `parse` → `serialize` sin cambios → **idéntico byte a byte**.
- [x] Cada fixture sintético: idéntico byte a byte.
- [x] Preserva CRLF, finales mezclados, ausencia de salto final, BOM, tabs y espacios, emojis y `==resaltados==`.
- [x] Las líneas mal formadas no se modifican al leer y escribir.

### 4.2 Parser
- [x] Clasificación de §3.2 de [03](03-markdown-format.md), incluidas `MalformedEntry` y `MalformedDayHeading`.
- [x] Estados: `[ ]`, `[x]`, `[>]`, `[-]`, `[/]` (cancelada); `[X]` y `[?]` como `UNKNOWN`.
- [x] Headings: dos dígitos obligatorios; día de la semana validado; abreviaturas sin acentos; fechas inexistentes inválidas.
- [x] Fecha original: último heading válido por encima; sin heading válido, la entrada no se muestra.
- [x] Indentación con tab y con 4 espacios; los demás casos (1–3 espacios, 5, mezclas), mal formados.
- [x] Jerarquía de tareas y notas; herencia de tags.
- [x] Varios tags; espacio obligatorio; sin distinguir mayúsculas; solo `A–Z`, dígitos y `_` (`$CAFÉ:` no es tag).
- [x] Tags efectivos = unión de los propios y los del padre.
- [x] Relación original–copia ([03](03-markdown-format.md) §3.9.1): copia encontrada, no encontrada y cadenas de migraciones.
- [x] `UNKNOWN` admite las acciones de una pendiente.
- [x] `- [ ]` sin texto y `- [ ]texto` son tareas.

### 4.3 Writer
Cada test comprueba con **diff** que solo cambian las líneas esperadas:
- [x] Alternar `[ ]` ↔ `[x]`; cancelar escribe `[-]`; des-cancelar `[/]` → `[ ]`.
- [x] Migrar: original y subtareas pendientes a `[>]`; copia (padre + subtareas pendientes + notas hijas) bajo **mañana**; las subtareas hechas no se copian.
- [x] Des-migrar: la original y sus subtareas vuelven a `[ ]` y se borra la copia sin modificar; si la copia cambió, se conserva.
- [x] Completar o cancelar un padre arrastra a sus hijos pendientes.
- [x] Tap en el círculo de una `[>]`, `[-]` o `[/]` → `[x]`.
- [x] Editar normaliza solo esa línea (tags en mayúsculas).
- [x] Borrar elimina la línea y todas las de sus hijos, y nada más.
- [x] Convertir nota en tarea solo inserta `[ ] `.
- [ ] Convertir tarea pendiente en nota solo quita `[ ] `; con texto o tags nuevos, una sola línea cambia; deshacer restaura el archivo byte a byte; un texto que empieza por `[x] ` se rechaza (ADR-240).
- [x] Corregir una entrada o un heading mal formados reescribe solo esa línea.
- [x] «Corregir todo» reescribe solo las líneas corregidas, cada una igual que su corrección individual, y deja con su aviso los problemas sin corrección (ADR-210).
- [x] Deshacer restaura exactamente el contenido anterior.

### 4.4 Inserción
- [x] Heading destino existente: tras la última línea no vacía de la sección (también con huecos en medio).
- [x] Headings duplicados: en el primero.
- [x] Heading inexistente: posición cronológica; una línea en blanco antes y después del bloque; entrada justo debajo; reutiliza las líneas en blanco existentes.
- [x] Fecha destino futura (migrar a mañana), incluido el 31 de diciembre → 1 de enero (año nuevo).
- [x] Año inexistente: antes del primer `# AAAA`; el contenido sin fecha se queda arriba.
- [x] Archivo vacío y archivo sin `# AAAA`.
- [x] Heading de hoy mal formado: se crea el correcto y el otro queda intacto.
- [x] Hijo (un nivel) con la unidad dominante del archivo (tab o 4 espacios); tab si no hay indentación.
- [x] Separador dominante en las líneas nuevas; sin salto final.
- [x] Texto con saltos de línea → una sola línea.
- [x] Formato del heading en todos los meses y días de la semana.

### 4.5 Repositorio y sincronización
- [x] Temporal `.<nombre>.dotmark-tmp` + rename; un fallo antes del rename deja el original intacto.
- [x] Política de conflictos: las inserciones se reintentan; los cambios de línea se reintentan solo si la línea sigue igual; si no, se descartan y se avisa; las acciones compuestas son todo o nada.
- [x] Escrituras concurrentes serializadas.
- [x] El observer detecta el reemplazo por rename y recarga.
- [x] Sin recargas por las escrituras propias.
- [x] Limpieza de temporales huérfanos.
- [x] Detección de `.sync-conflict`.
- [x] Archivo no UTF-8 → solo lectura.
- [x] Rendimiento: un archivo sintético de 10.000 líneas se parsea sin retraso perceptible (referencia real: ~1.000 líneas); objetivo: leer y parsear en 100 ms o menos (mediana) en el Z Fold (ADR-133).

### 4.6 UI, widget, plegable y DeX [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- [ ] Orden del home, terminadas recientes (N configurable) y botón oculto sin terminadas.
- [x] Fase 06.1 (ADR-264; cambios implementados el 2026-12-16): Pendientes sin originales `[>]` (solo como fila de contexto) y con solo las notas de hoy; encabezados de día en Notas, Terminadas, Migradas y Canceladas, sin fecha bajo cada entrada y sin encabezados con «agrupar por tag»; «Notas de hoy» sin fecha y con el estado vacío encima cuando no hay tareas. (`ProjectionTest.aMigratedOriginalIsNeverInPendientesOnlyItsPendingCopyIs` y `aMigratedParentWithAPendingChildStaysAsTheContextOfThatChild`; `HomeBlocksUiTest.theNotesBlockIsCalledNotasDeHoyIsAHeadingAndItsNotesHaveNoDateWhileThePendingTasksKeepTheirs` y `withTodaysNotesAndNoPendingTaskTheEmptyStateShowsAboveTheBlockWithNoPendingHeader`; `DaySectionsUiTest`: un encabezado por día en las cuatro listas, sin fecha bajo las filas, y `withAgruparPorTagThereIsNoDayHeadingAndTheDateIsBackUnderEachEntry`)
- [x] Fase 06.1: el filtro por día (accesos, calendario de un día o rango, chip, «Quitar día», «Quitar filtro»), combinado con tags, por pantalla, sin recordarse, conservado al tocar un tag de la barra lateral y ausente en la vista de un día; «Terminadas recientes» filtra por día antes de tomar N; el widget no sigue el filtro por día. (`DayFilterTest`, `DayRangePickTest`, `DayFilterUiTest` (la hoja y la barra lateral), `FilterUiTest` (cada pantalla la suya, el chip, «Quitar filtro»), `ProcessDeathTest.theDayThatWasAppliedIsGoneAfterTheProcessEndsAndNothingIsStored`, `LeftPanelSelectionTest.aTagTapOnAListWithADayKeepsTheDayAndReplacesOnlyTheTags`, `DayViewTest` (la vista de un día no ofrece día), `ProjectionTest.recentDoneKeepsOnlyTheChosenDaysBeforeItTakesTheNewestN`, `WidgetRequestUiTest`. La combinación del día con un tag tiene una prueba de interfaz solo en Terminadas y en Pendientes; las demás listas usan el mismo filtro, pero no tienen la suya, y por eso el criterio de [05](05-views.md) §7 sobre las cinco listas sigue sin marcar.)
- [x] Fase 06.1: ningún cambio de la fase escribe en el archivo; las pruebas de integridad del archivo siguen en verde. (NavIntegrityTest, una y dos pantallas, con el día, las secciones, el chip, «Quitar día», «Quitar filtro», los dos calendarios, el paso de la noche, el círculo y el swipe bajo un filtro por día; `core/` sin cambios; puerta completa de 06.1-08 en verde.)
- [ ] Swipes, toggles, deshacer y soltar antes del umbral.
- [x] El estado sobrevive al plegar y desplegar.
- [x] Modo zurdo; ocultar el riel con scroll.
- [x] Widget: el checkbox escribe y la tarea desaparece; se actualiza al abrir la app. (`WidgetTickTest`, `WidgetDrawTest`, `WidgetRefresherTest`; visto en el Fold el 2026-12-14, ADR-262)
- [ ] Atajos de teclado y menú contextual.

## 5. Datos y dependencias
[03](03-markdown-format.md), [04](04-file-sync.md), [02](02-architecture.md).

## 6. Reglas
- Las fases 1 y 2 del [roadmap](roadmap.md) no se dan por terminadas sin §4.1–§4.4 en verde (en local).
- Todo bug del parser o del writer se reproduce primero con un test.
- Nunca se prueba contra el archivo real de Syncthing.
- El fixture real nunca se sube al repositorio.

## 7. Criterios de aceptación
- [x] Suite de ida y vuelta en verde con el fixture real (en local).
- [x] Casos de §4.1–§4.5 implementados.
- [x] Los tests de `core` corren en JVM sin emulador.
- [x] `.gitignore` excluye `fixtures/private/`.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado (§4.1–§4.5 implementados; de §4.6, el widget hecho en la fase 6 de la planificación, el 2026-12-14; lo que queda de §4.6 sigue para las fases de UI, plegable y DeX); los cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16 (§4.6; ADR-265)
- **Última actualización:** 2026-12-16
