# 05 — Pantallas de tareas (Pendientes, Terminadas, Migradas, Canceladas)

## 1. Propósito
Mostrar las tareas del archivo como una lista bonita al estilo Reminders o Todoist, separadas por estado, con Pendientes como pantalla principal (home) al abrir la app.

## 2. Alcance
### Incluye
- **Pendientes (home):** pantalla de inicio.
- **Terminadas:** todas las `[x]`.
- **Migradas:** todas las `[>]`.
- **Canceladas:** todas las `[-]` y `[/]`.
- Listas **planas** con la fecha original debajo de cada tarea.
- Terminadas recientes al final del home y botón "ver todas".
- Notas del día dentro de Pendientes (si el ajuste está activo).
- Avisos de formato incorrecto y tareas con estado desconocido.
- Filtrado y agrupación por tag (mecánica en [09](09-tags.md)).

### No incluye
- Pantalla de todas las notas: [08](08-notes.md).
- Acciones sobre tareas: [06](06-task-actions.md).
- Navegación entre pantallas y layout: [14](14-foldable-layout.md).
- Estado "agendada" (fuera de alcance, ADR-029).

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Pendientes (home)
- Es la pantalla que se ve **siempre al abrir la app**.
- Contenido:
  - **Todas las tareas pendientes** `[ ]` del archivo, de **todos los días** (incluidos días futuros creados al migrar).
  - **Las tareas migradas originales** `[>]` **cuya copia sigue pendiente**, cada una con el **icono de migrada** ([01](01-design.md) §7). La copia aparece aparte como una tarea normal. Cuando la copia se completa, se cancela o se vuelve a migrar, la original deja de mostrarse en el home (sigue en Migradas). Una copia `UNKNOWN` no mantiene la original en el home: solo la mantiene una copia en `[ ]` (ADR-155). Relación original–copia: [03](03-markdown-format.md) §3.9.1 (ADR-049, ADR-090).
  - **Notas de cada día**, junto a las tareas de ese día y en su orden del archivo, si el ajuste "Mostrar notas en las listas" está activo ([15](15-settings.md), ADR-053, ADR-090). Solo se muestran las notas de los días que tienen al menos una tarea visible en esa lista; una entrada con formato incorrecto no cuenta como tarea visible (ADR-155).
  - Tareas con **estado desconocido** (`UNKNOWN`) con icono genérico; admiten las mismas acciones que una pendiente (ADR-081).
  - Entradas con **formato incorrecto** (`MalformedEntry`) con aviso y acción corregir ([03](03-markdown-format.md) §3.9).
- **Orden:** por fecha original descendente (las más nuevas arriba); dentro del mismo día, en el orden del archivo.
- Cada tarea muestra **debajo, en más pequeño y con un color menos vivo**, su **fecha original**: el texto del heading sin `## ` (p. ej. `01.Dic.Mar`), seguido de ` · 2025` solo cuando el año no es el actual (ADR-147). Las tareas viejas **no se arrastran a hoy**.
- **Sin encabezados por día** (ADR-051); desde ADR-248, dividida en los bloques de §3.1.1.
- **Jerarquía:** los hijos (subtareas y subnotas) aparecen **siempre bajo su padre**, indentados. Si un hijo está pendiente y el padre no (p. ej. está hecho), el padre se muestra igualmente en Pendientes, con su estilo de estado, para dar contexto al hijo (ADR-052). Esto se generaliza a todas las listas (ADR-144): cada lista muestra las entradas que le corresponden por su estado; un hijo que cumple la lista va precedido por sus ancestros como filas de contexto, cada una con el estilo de su propio estado; bajo una entrada mostrada solo se muestran los hijos tarea que cumplen la lista y las notas hijas se muestran siempre, también bajo una fila de contexto (ADR-155).
- **Al final:** las **terminadas más recientes**, por fecha de heading (las de días más nuevos), atenuadas y **tachadas**. El bloque cuenta solo las tareas `[x]` de **primer nivel**, cada una con sus hijas hechas debajo (ADR-145). Por defecto son **5**, configurable de 0 a 20 en [15](15-settings.md); con 0 no se muestra el bloque (ADR-048, ADR-097). Debajo, un **botón "ver todas"** que abre Terminadas; **se oculta si no hay terminadas**.
- Al marcar una tarea como hecha, sale de la lista y, si corresponde, entra al bloque de terminadas recientes con animación.

#### 3.1.1 Bloques del inicio (Implementado, 2026-12-11, fase 5.1, ADR-248; visto por el usuario en el Fold el 2026-12-11, ADR-249, y sus detalles respondidos el 2026-12-12, ADR-251; sustituye aquí la lista plana de ADR-051)
Pedido por el usuario el 2026-12-11 con un mockup y respondido con sus cuatro elecciones. Cambia la presentación del inicio, no qué tareas o notas se ven ni el orden dentro de cada bloque.
- El inicio se divide en hasta tres **bloques**, de arriba abajo. Cada uno tiene un **encabezado** con icono, título y contador (`· N`):
  1. **Pendientes** (icono de calendario con marca): todo lo que hoy muestra el inicio, menos las notas que pasan al bloque de notas, en el orden de §3.1. El contador cuenta las tareas de primer nivel.
  2. **Notas** (icono de nota): las **mismas notas** que hoy se ven en el inicio, con la misma regla: con «Mostrar notas en las listas» activo, solo las de días con al menos una tarea visible (ADR-053, ADR-155). Una nota de primer nivel que tiene alguna tarea pendiente debajo se queda en el bloque de pendientes, con todo lo que tiene debajo, porque lo pendiente se ve siempre en Pendientes (ADR-249). Van juntas, por fecha descendente y, dentro del día, en el orden del archivo. El contador cuenta las notas de primer nivel. Sin ninguna nota, el bloque no aparece.
  3. **Terminadas recientes** (círculo con marca): el bloque de terminadas de hoy, con su «ver todas»; con 0 no aparece (§3.1).
- **Bloque de notas:** es una tarjeta del mismo vidrio que las demás, con un **tinte ámbar sutil** (entre el 10 y el 15 %); el icono y el contador van en ámbar. **En el tema claro el contador también va en ámbar,** en un ámbar más oscuro que se lea sobre el fondo claro de la tarjeta (ADR-251 (e); excepción a [01](01-design.md) §4.3). No lleva el chip «Nota»: el título ya dice «Notas». Cada nota se abre y se edita como hoy.
- Una nota hija de una tarea pendiente sigue bajo su tarea, en el bloque de pendientes; solo las notas de primer nivel del día pasan al bloque de notas, con sus hijos debajo.
- **Tarjetas de las filas (todas las listas):** cada entrada de primer nivel, con sus hijos, es una tarjeta de vidrio con esquinas redondeadas, separada de la siguiente por un hueco pequeño. Sustituye a ADR-171 y ADR-178 en lo de las filas sin hueco. Los encabezados de bloque son solo del inicio; las demás listas no los llevan.
- Los gestos, el swipe, el toque en el círculo, la edición con morph, el filtro por tags, «agrupar por tag» y las animaciones de entrada y salida siguen como hoy. Con un filtro activo, los contadores cuentan lo que se ve. En el modo «agrupar por tag» el inicio se agrupa como hoy, sin los bloques (propuesta del agente, ADR-248, por confirmar en el Fold).

### 3.2 Terminadas
- Todas las tareas `[x]`, más recientes arriba (por fecha de heading), con su fecha.

### 3.3 Migradas
- Todas las tareas `[>]`, con su fecha original.

### 3.4 Canceladas
- Todas las tareas `[-]` y `[/]`, con su fecha original.

### 3.5 Común a todas
- Lista plana con la fecha bajo cada tarea (formato de §3.1, ADR-147), con jerarquía de hijos según la regla de §3.1 (ADR-144).
- Con el ajuste "Mostrar notas en las listas" activo, las notas de cada día aparecen junto a las tareas visibles de ese día (misma regla que en Pendientes).
- Si se llega a una pantalla desde el widget con una tarea concreta, la lista hace scroll hasta ella y la **resalta** brevemente ([12](12-widget.md)).
- Filtrado por tags (expresión booleana) y modo "agrupar por tag" ([09](09-tags.md)).
- Se actualizan cuando cambia el archivo ([04](04-file-sync.md)).
- Tap en el círculo = cambiar estado; tap en el texto = editar ([06](06-task-actions.md)).

### Flujo: revisar el día
1. El usuario abre la app y ve Pendientes.
2. Arriba están las tareas más nuevas; abajo, las de días anteriores, con su fecha.
3. Toca el círculo de una tarea: se marca, sale con animación y aparece en terminadas recientes.
4. Pulsa "ver todas" y entra en Terminadas.

## 4. UI e interacción
- `TaskRow`, `DoneTaskRow`, `MigratedIndicator`, `UnknownStateIcon`, `MalformedBadge`, `NoteRow`, `ShowAllButton` y `TagChip` ([01-design.md](01-design.md) §7).
- Estados vacío, carga y error: [01-design.md](01-design.md) §9.
- Navegación entre pantallas: la cápsula de secciones y la barra lateral ([17](17-navigation.md)).
- Cada entrada de primer nivel con sus hijos es una tarjeta, separada de la siguiente por un hueco pequeño (§3.1.1, ADR-248; sustituye en esto a ADR-171 y ADR-178).
- Los `Banner` empujan la lista hacia abajo en lugar de tapar su primera fila: el margen superior de la lista sigue a la pila de avisos, así que el título baja mientras hay un aviso y vuelve al quitarse (ADR-171).
- Con la lista de problemas de formato abierta, tras la última corrección la lista queda abierta y vacía (el banner desaparece) y no se cierra sola (ADR-173).

## 5. Datos y dependencias
- Modelo de [03](03-markdown-format.md): estado, fecha, tags (con herencia), jerarquía y orden.
- Fuente y actualización: [04](04-file-sync.md). Acciones: [06](06-task-actions.md). Ajustes: [15](15-settings.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| No hay pendientes | Estado vacío de Pendientes (con acceso a "+"); las terminadas recientes se muestran si existen. |
| Menos terminadas que el máximo | Se muestran las que haya; sin terminadas, no se muestra el bloque ni el botón. |
| Padre hecho con hijo pendiente | El padre aparece en Pendientes (estilo hecho) con el hijo debajo. |
| Entrada sin fecha | No se muestra ([03](03-markdown-format.md) §3.3). |
| La misma tarea migrada varias veces | Solo se muestra la última original cuya copia sigue pendiente; las anteriores (cuya copia ya es `[>]`) no aparecen en el home. |
| `[>]` sin copia encontrada (migrada a mano en nvim) | No aparece en el home; sí en Migradas. |
| Tarea con fecha futura (destino de una migración) | Aparece arriba en Pendientes por su fecha. |
| Hijo que cumple la lista y padre que no | El padre se muestra como fila de contexto, con el estilo de su estado, y el hijo debajo (ADR-144). |
| Entrada de un año distinto al actual | La fecha lleva ` · AAAA` al final, p. ej. `01.Dic.Mar · 2025` (ADR-147). |

Esta tabla es la lista completa de casos límite de las pantallas de tareas; no se implementa ninguna otra clase de caso (ADR-155).

## 7. Criterios de aceptación
- [x] La app abre siempre en Pendientes.
- [x] Pendientes muestra todas las `[ ]`, las `UNKNOWN` y las `[>]` cuya copia sigue pendiente (con el icono de migrada), ordenadas por fecha descendente.
- [x] Listas planas con la fecha original debajo de cada tarea, más pequeña y menos viva.
- [x] Los hijos aparecen siempre bajo su padre, aunque el padre tenga otro estado.
- [x] Las notas de cada día aparecen junto a las tareas visibles de ese día si el ajuste está activo.
- [x] Al final del home aparecen las N terminadas más recientes por fecha de heading (N = 5 por defecto, configurable), atenuadas y tachadas.
- [x] El botón "ver todas" abre Terminadas y se oculta si no hay ninguna.
- [x] Existen Terminadas, Migradas y Canceladas (esta última incluye `[/]`).
- [x] Las entradas mal formadas se muestran con aviso y corregir; las de estado desconocido, con icono genérico.
- [x] Se muestra el `Banner` de problemas de formato cuando los hay ([03](03-markdown-format.md) §3.9).
- [ ] Al abrir desde el widget, la tarea indicada se resalta.
- [x] Bloques del inicio (§3.1.1): Pendientes, Notas y Terminadas recientes, cada uno con icono, título y contador, y sin bloque cuando no tiene nada. (`HomeBlocksUiTest.theHomeShowsItsThreeBlocksInOrderEachWithATitleAndTheCountOfItsFirstLevelEntriesReadAsAHeading`, `eachHeaderHasItsIcon`, `aBlockWithNothingIsNotShown`, `withTheDayNotesOffOrNoRecentDoneTheirBlocksAreNotShown`, `withNothingPendingTheEmptyStateStaysAndOnlyTheRecentDoneBlockIsShown`, `aFilterChangesTheCounts`, `theBlocksAreAlsoOnTwoPanes`; `HomeBlocksTest.theCountsAreTheVisibleFirstLevelEntries`, `aFilterChangesTheCounts`)
- [x] La tarjeta de notas es de vidrio con tinte ámbar sutil, con el icono y el contador en ámbar y sin chip «Nota». (`HomeBlocksUiTest.theNotesCardIsTheCardGlassWithASubtleAmberTintAndNoNotaChipInTheDarkTheme`, `…InTheLightTheme`, `theNotesCountIsAmberInTheDarkTheme`; en el claro el contador va en el ámbar oscuro de ADR-251 (e): `theNotesCountIsADarkerAmberInTheLightThemeThatReadsOnItsCard`.)
- [x] El bloque de notas tiene las mismas notas que antes, y una nota hija de una tarea sigue bajo ella. (`HomeBlocksTest.theFirstLevelNotesGoToTheNotesBlockWithTheirChildrenAndTheRestStaysInPendientes`, `theBlocksSplitThePendientesRowsWithoutLosingOrAddingAny`, `withTheDayNotesOffTheNotesBlockIsEmptyAndANoteChildOfATaskStaysUnderIt`)
- [x] En todas las listas, cada entrada de primer nivel con sus hijos es una tarjeta separada por un hueco pequeño. (`HomeBlocksUiTest.inPendientesEachFirstLevelEntryWithItsChildrenIsOneCardApartFromTheNextByASmallGap`, `inTheOtherListsEachFirstLevelEntryWithItsChildrenIsOneCardToo`, `aCardHasRoundedCornersOnlyAtItsOwnTopAndBottom`)
- [x] Los gestos, la edición, el filtro y las animaciones siguen como antes. (Suite completa sin fallos; `HomeBlocksUiTest.aTapOnTheCircleMovesTheTaskToTheRecentDoneBlockAndTheCountsFollow`, `aNoteOfTheNotesCardOpensItsEditPanel`, `theGroupByTagModeGroupsAsBeforeWithoutTheBlocks`, `theHeadersKeepTheControlsInsetRightHanded`, `theHeadersKeepTheControlsInsetLeftHanded`)

## 8. Preguntas abiertas

### Resueltas
- **Contador de «Notas» en el tema claro** (ADR-251 (e), 2026-12-12): «Ámbar también en claro», en un ámbar más oscuro que se lea sobre la tarjeta.
- **Notas de primer nivel con tareas hijas pendientes** (ADR-249, 2026-12-11): el usuario respondió «Las notas de las pendientes se muestran siempre en la tarea mientras esta pendiente»; una nota con algo pendiente debajo se queda en Pendientes.
- **Título de las terminadas recientes** (ADR-249, 2026-12-11): «Quita lo de (ultimas N)»; el encabezado es «Terminadas recientes · N».

## 9. Estado
- **Estado:** Implementado, salvo un criterio de §7: «Al abrir desde el widget, la tarea indicada se resalta», que llega con el widget (fase 5 del [roadmap](roadmap.md); Phase 6 de la planificación). (Los bloques de §3.1.1 y las filas en tarjetas, el 2026-12-11; vistos en el Fold, ADR-249, y las preguntas de §8 respondidas, ADR-249 y ADR-251)
- **Última actualización:** 2026-12-12
