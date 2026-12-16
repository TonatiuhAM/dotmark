# 05 — Pantallas de tareas (Pendientes, Terminadas, Migradas, Canceladas)

## 1. Propósito
Mostrar las tareas del archivo como una lista bonita al estilo Reminders o Todoist, separadas por estado, con Pendientes como pantalla principal (home) al abrir la app.

## 2. Alcance
### Incluye
- **Pendientes (home):** pantalla de inicio.
- **Terminadas:** todas las `[x]`.
- **Migradas:** todas las `[>]`.
- **Canceladas:** todas las `[-]` y `[/]`.
- Pendientes, las terminadas recientes del home y el modo «agrupar por tag» son listas **planas** con la fecha original debajo de cada tarea; Terminadas, Migradas y Canceladas se leen **por días**, con un encabezado por día y sin la fecha bajo cada tarea (§3.2 a §3.5; ADR-264, cambios de la fase 06.1).
- Terminadas recientes al final del home y botón "ver todas".
- Las **notas de hoy** dentro de Pendientes, en el bloque «Notas de hoy» (si el ajuste está activo; ADR-264).
- Avisos de formato incorrecto y tareas con estado desconocido.
- Filtrado por **día y por tag**, y agrupación por tag (mecánica en [09](09-tags.md); ADR-264).

### No incluye
- Pantalla de todas las notas: [08](08-notes.md).
- Acciones sobre tareas: [06](06-task-actions.md).
- Navegación entre pantallas y layout: [14](14-foldable-layout.md).
- Estado "agendada" (fuera de alcance, ADR-029).

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Pendientes (home) [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Es la pantalla que se ve **siempre al abrir la app**.
- Contenido:
  - **Todas las tareas pendientes** `[ ]` del archivo, de **todos los días** (incluidos días futuros creados al migrar).
  - **Una tarea migrada se ve una sola vez en Pendientes, como su copia pendiente.** La original `[>]` **no** se muestra aquí, aunque su copia siga pendiente: se ve en Migradas (§3.3). La única vez que una `[>]` aparece en Pendientes es como **fila de contexto** de un hijo pendiente (ver Jerarquía), con el **icono de migrada** ([01](01-design.md) §7). Lo que escriben el ritual y el swipe de migrar no cambia (D-06; sustituye a ADR-049, ADR-090 y ADR-155 (c)). La relación original–copia ([03](03-markdown-format.md) §3.9.1) ya no decide qué se ve en Pendientes: sirve para des-migrar.
  - **Las notas de hoy:** las notas de primer nivel del día de hoy, si el ajuste «Mostrar las notas de hoy en Pendientes» está activo ([15](15-settings.md)), en su orden del archivo y **también cuando hoy no tiene ninguna tarea** (D-01, D-08, ADR-264; sustituye a ADR-053, ADR-090 y ADR-155 (b)). Las notas de otros días no se muestran en Pendientes, salvo la que tiene algo pendiente debajo (R-7, en Jerarquía). Una nota que **cuelga de una tarea** se queda bajo esa tarea (D-02). "Hoy" es la fecha actual y cambia a medianoche (R-3).
  - Tareas con **estado desconocido** (`UNKNOWN`) con icono genérico; admiten las mismas acciones que una pendiente (ADR-081).
  - Entradas con **formato incorrecto** (`MalformedEntry`) con aviso y acción corregir ([03](03-markdown-format.md) §3.9).
- **Orden:** por fecha original descendente (las más nuevas arriba); dentro del mismo día, en el orden del archivo.
- Cada tarea muestra **debajo, en más pequeño y con un color menos vivo**, su **fecha original**: el texto del heading sin `## ` (p. ej. `01.Dic.Mar`), seguido de ` · 2025` solo cuando el año no es el actual (ADR-147). Las tareas viejas **no se arrastran a hoy**. Las notas de hoy no llevan fecha bajo cada nota (D-10).
- **Sin encabezados por día** (ADR-051); desde ADR-248, dividida en los bloques de §3.1.1. Los encabezados por día son de Terminadas, Migradas, Canceladas y Notas (§3.5; ADR-264).
- **Jerarquía:** los hijos (subtareas y subnotas) aparecen **siempre bajo su padre**, indentados. Si un hijo está pendiente y el padre no (p. ej. está hecho), el padre se muestra igualmente en Pendientes, con su estilo de estado, para dar contexto al hijo (ADR-052). Esto se generaliza a todas las listas (ADR-144): cada lista muestra las entradas que le corresponden por su estado; un hijo que cumple la lista va precedido por sus ancestros como filas de contexto, cada una con el estilo de su propio estado; bajo una entrada mostrada solo se muestran los hijos tarea que cumplen la lista y las notas hijas se muestran siempre, también bajo una fila de contexto (ADR-155). Dos cláusulas de D-06 (ADR-264): una subtarea `[>]` **no** se muestra bajo su padre pendiente en Pendientes (se ve en Migradas); y un padre `[>]` que tiene un hijo pendiente se queda como fila de contexto de ese hijo, con el icono de migrada. Una nota que cuelga de una tarea se queda bajo ella (D-02). Una nota de primer nivel con algo pendiente debajo se queda en Pendientes sea de qué día sea, y una tarea `UNKNOWN` cuenta como pendiente para esta regla (R-7, ADR-249 (b)).
- **Al final:** las **terminadas más recientes**, por fecha de heading (las de días más nuevos), atenuadas y **tachadas**. El bloque cuenta solo las tareas `[x]` de **primer nivel**, cada una con sus hijas hechas debajo (ADR-145). Por defecto son **5**, configurable de 0 a 20 en [15](15-settings.md); con 0 no se muestra el bloque (ADR-048, ADR-097). Sigue siendo una lista plana, con la fecha bajo cada tarea (D-09). Con un filtro por día, el bloque **filtra primero por día y después toma las N**; con solo tags, toma las N y luego filtra, como hasta ahora (D-19; con día y tags a la vez: día, N, tags). Debajo, un **botón "ver todas"** que abre Terminadas; **se oculta si no hay terminadas**.
- Al marcar una tarea como hecha, sale de la lista y, si corresponde, entra al bloque de terminadas recientes con animación.

#### 3.1.1 Bloques del inicio (Implementado, 2026-12-11, fase 5.1, ADR-248; visto por el usuario en el Fold el 2026-12-11, ADR-249, y sus detalles respondidos el 2026-12-12, ADR-251; sustituye aquí la lista plana de ADR-051) [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
Pedido por el usuario el 2026-12-11 con un mockup y respondido con sus cuatro elecciones. Cambia la presentación del inicio, no qué tareas o notas se ven ni el orden dentro de cada bloque, salvo lo que cambia la fase 06.1: el bloque de notas pasa a ser el de las **notas de hoy** y no lleva fecha bajo cada nota, y la original `[>]` ya no se ve en el bloque de pendientes (§3.1).
- El inicio se divide en hasta tres **bloques**, de arriba abajo. Cada uno tiene un **encabezado** con icono, título y contador (`· N`):
  1. **Pendientes** (icono de calendario con marca): todo lo que hoy muestra el inicio, menos las notas que pasan al bloque de notas, en el orden de §3.1. El contador cuenta las tareas de primer nivel.
  2. **Notas de hoy** (icono de nota): las notas de primer nivel de hoy (D-01), si «Mostrar las notas de hoy en Pendientes» está activo ([15](15-settings.md); D-08, D-11), con el contador «Notas de hoy · N», que cuenta las notas de primer nivel. Una nota de primer nivel, de cualquier día, que tiene alguna tarea pendiente debajo se queda en el bloque de pendientes, con todo lo que tiene debajo, porque lo pendiente se ve siempre en Pendientes (ADR-249; R-7: una tarea `UNKNOWN` cuenta como pendiente para esto). Van juntas y en el orden del archivo, **sin fecha bajo cada nota** (D-10). Sin ninguna nota de hoy, el bloque no aparece. Con un filtro por día, el bloque solo se ve cuando los días elegidos incluyen hoy; las notas de otros días nunca se ven aquí (D-18).
  3. **Terminadas recientes** (círculo con marca): el bloque de terminadas de hoy, con su «ver todas»; con 0 no aparece (§3.1).
- **Bloque de notas de hoy:** es una tarjeta del mismo vidrio que las demás, con un **tinte ámbar sutil** (entre el 10 y el 15 %); el icono y el contador van en ámbar. **En el tema claro el contador también va en ámbar,** en un ámbar más oscuro que se lea sobre el fondo claro de la tarjeta (ADR-251 (e); excepción a [01](01-design.md) §4.3). No lleva el chip «Nota»: el título ya dice «Notas de hoy». Cada nota se abre y se edita como hoy.
- **Sin tareas pendientes pero con notas de hoy:** el estado vacío de Pendientes («No tienes tareas pendientes» / «Toca + para agregar una.», §6) se ve encima del bloque «Notas de hoy» (respuesta del usuario del 2026-12-15, Q-1). Con un filtro que oculta todas las tareas pendientes mientras se ven las notas de hoy, en su lugar se ve «Ninguna tarea cumple el filtro» con «Quitar filtro» (P-14); si no hay ninguna tarea pendiente que el filtro oculte, se ve el «No tienes tareas pendientes» de siempre.
- Una nota hija de una tarea pendiente sigue bajo su tarea, en el bloque de pendientes; solo las notas de primer nivel de hoy pasan al bloque de notas, con sus hijos debajo.
- **Tarjetas de las filas (todas las listas):** cada entrada de primer nivel, con sus hijos, es una tarjeta de vidrio con esquinas redondeadas, separada de la siguiente por un hueco pequeño. Sustituye a ADR-171 y ADR-178 en lo de las filas sin hueco. Los encabezados de bloque son solo del inicio; las demás listas no los llevan (llevan encabezados de día, §3.5).
- Los gestos, el swipe, el toque en el círculo, la edición con morph, el filtro por tags, «agrupar por tag» y las animaciones de entrada y salida siguen como hoy. Con un filtro activo (día o tags), los contadores cuentan lo que se ve. En el modo «agrupar por tag» el inicio se agrupa como hoy, sin los bloques y sin encabezados de día (propuesta del agente, ADR-248, por confirmar en el Fold); las notas de hoy aparecen dentro de sus secciones de tag y la fecha vuelve bajo cada entrada (D-14).

### 3.2 Terminadas [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Todas las tareas `[x]`, en **secciones por día**, el día más reciente arriba (por fecha de heading), con las reglas de §3.5 y **sin la fecha bajo cada tarea** (D-03). Solo tareas, con las notas que cuelgan de ellas (D-07).

### 3.3 Migradas [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Todas las tareas `[>]`, en **secciones por día**, con las reglas de §3.5. La sección de cada una es **el día de la original `[>]`** (R-5). Solo tareas, con las notas que cuelgan de ellas (D-07).
- Es el **único sitio donde se listan las originales `[>]`** (D-06): des-migrar con el swipe se hace desde aquí ([06](06-task-actions.md) §3.2). El aviso «Deshacer» justo después de migrar sigue donde estaba.

### 3.4 Canceladas [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Todas las tareas `[-]` y `[/]`, en **secciones por día**, con las reglas de §3.5 y sin la fecha bajo cada tarea (D-03). Solo tareas, con las notas que cuelgan de ellas (D-07).

### 3.5 Común a todas [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- **Secciones por día** (Notas [08](08-notes.md), Terminadas, Migradas y Canceladas; D-03): un **encabezado por cada día** que tiene al menos una entrada en esa lista, el día más nuevo arriba y, dentro del día, las entradas en el orden del archivo. Una sección nunca está vacía: un día sin entradas en la lista no tiene encabezado.
  - **Texto del encabezado** (D-12): «Hoy · 15.Dic.Mar» para hoy, «Ayer · 14.Dic.Lun» para ayer y solo la fecha («13.Dic.Dom») para cualquier otro día; otro año añade ` · 2025` (ADR-147), también a «Ayer» al cruzar el año: «Ayer · 31.Dic.Jue · 2026». Sin contador. Pasada la medianoche con la app abierta, «Hoy» y «Ayer» pasan a los días nuevos (R-3).
  - **No se queda fijo** (D-13): se va con la lista al desplazarla. TalkBack lo lee como encabezado, para saltar de día en día (P-1).
  - **Sin la fecha bajo cada entrada**: el encabezado es la fecha (D-03). Una persona con TalkBack oye el día solo en el encabezado (C-3).
  - **La sección de una entrada es su día en el archivo.** Los hijos y las filas de contexto están siempre bajo el mismo encabezado de día que su padre o su descendiente, así que nunca se separan (R-1). Dos encabezados de día con la misma fecha en el archivo forman una sola sección (R-4). En Migradas, el día de la original `[>]` (R-5).
  - **Sin encabezados** con el modo «agrupar por tag» activo, que muestra solo sus secciones de tag y devuelve la fecha bajo cada entrada (D-14); tampoco en la vista de un día abierta desde «Fechas» (D-20).
- **Solo tareas** en Terminadas, Migradas y Canceladas (D-07): las notas sueltas de cada día **no** se mezclan en ellas, se ven en Notas. Una nota que cuelga de una tarea se queda bajo ella (D-02), y una nota de primer nivel que es ancestro de una tarea de la lista se muestra como fila de contexto, en la sección de su día, sobre su tarea (ADR-144; lectura 3 de ADR-264).
- Jerarquía de hijos según la regla de §3.1 (ADR-144). Fecha con el formato de §3.1 (ADR-147) donde se muestra (Pendientes, terminadas recientes y modo «agrupar por tag»).
- Si se llega a una pantalla desde el widget con una tarea concreta, la lista hace scroll hasta ella y la **resalta** brevemente ([12](12-widget.md)).
- Filtrado por **día** y por **tags** (se combinan; el filtro de tags no cambia) y modo "agrupar por tag" ([09](09-tags.md)). Con un filtro por día solo hay encabezados de los días que se ven; un día elegido sin entradas deja la lista vacía por filtro (§6).
- Se actualizan cuando cambia el archivo ([04](04-file-sync.md)).
- Tap en el círculo = cambiar estado; tap en el texto = editar ([06](06-task-actions.md)).

### Flujo: revisar el día
1. El usuario abre la app y ve Pendientes.
2. Arriba están las tareas más nuevas; abajo, las de días anteriores, con su fecha.
3. Toca el círculo de una tarea: se marca, sale con animación y aparece en terminadas recientes.
4. Pulsa "ver todas" y entra en Terminadas.

## 4. UI e interacción
- `TaskRow`, `DoneTaskRow`, `MigratedIndicator`, `UnknownStateIcon`, `MalformedBadge`, `NoteRow`, `ShowAllButton` y `TagChip` ([01-design.md](01-design.md) §7). Nuevo con la fase 06.1 (ADR-264): `DayHeading`, el **encabezado de día** de §3.5 (el filtro por día tiene sus propios componentes en [09](09-tags.md) y [01](01-design.md) §7).
- Estados vacío, carga y error: [01-design.md](01-design.md) §9.
- Navegación entre pantallas: la cápsula de secciones y la barra lateral ([17](17-navigation.md)).
- Cada entrada de primer nivel con sus hijos es una tarjeta, separada de la siguiente por un hueco pequeño (§3.1.1, ADR-248; sustituye en esto a ADR-171 y ADR-178).
- Los `Banner` empujan la lista hacia abajo en lugar de tapar su primera fila: el margen superior de la lista sigue a la pila de avisos, así que el título baja mientras hay un aviso y vuelve al quitarse (ADR-171).
- Con la lista de problemas de formato abierta, tras la última corrección la lista queda abierta y vacía (el banner desaparece) y no se cierra sola (ADR-173).

## 5. Datos y dependencias
- Modelo de [03](03-markdown-format.md): estado, fecha, tags (con herencia), jerarquía y orden.
- Fuente y actualización: [04](04-file-sync.md). Acciones: [06](06-task-actions.md). Ajustes: [15](15-settings.md).

## 6. Casos límite y manejo de errores [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
| Caso | Comportamiento esperado |
|---|---|
| No hay pendientes | Estado vacío de Pendientes (con acceso a "+"); las terminadas recientes se muestran si existen. |
| Solo hay notas de hoy y ninguna tarea pendiente | El estado vacío («No tienes tareas pendientes» / «Toca + para agregar una.») se ve encima del bloque «Notas de hoy» (Q-1, respuesta del usuario del 2026-12-15). |
| El filtro por día (o por tags) no deja nada | Estado vacío por filtro: «Ninguna entrada cumple el filtro» con «Quitar filtro»; la fila de chips sigue arriba para editarlo. En Pendientes, si el filtro oculta todas las tareas pendientes pero se ven las notas de hoy, «Ninguna tarea cumple el filtro» con «Quitar filtro» encima del bloque (P-14); sin tareas que ocultar, el «No tienes tareas pendientes» de siempre. Un día sin entradas en la lista no tiene encabezado. |
| Pasa la medianoche con la app abierta | «Hoy», «Ayer» y «Últimos 7 días», los encabezados de día y «Notas de hoy» siguen la fecha nueva sin animación (R-3). |
| Dos encabezados de la misma fecha en el archivo | Forman una sola sección de día (R-4). |
| Menos terminadas que el máximo | Se muestran las que haya; sin terminadas, no se muestra el bloque ni el botón. |
| Padre hecho con hijo pendiente | El padre aparece en Pendientes (estilo hecho) con el hijo debajo. |
| Entrada sin fecha | No se muestra ([03](03-markdown-format.md) §3.3). |
| La misma tarea migrada varias veces | En Pendientes solo se ve la copia pendiente (D-06); todas las originales `[>]` se ven en Migradas, cada una en el día de la suya (R-5). |
| `[>]` sin copia encontrada (migrada a mano en nvim) | Nunca aparece en Pendientes como tarea propia; sí en Migradas. |
| Padre `[>]` con un hijo pendiente | El padre se muestra en Pendientes como fila de contexto, con el icono de migrada, y el hijo debajo (D-06, ADR-144). |
| Tarea con fecha futura (destino de una migración) | Aparece arriba en Pendientes por su fecha. |
| Hijo que cumple la lista y padre que no | El padre se muestra como fila de contexto, con el estilo de su estado, y el hijo debajo (ADR-144). |
| Entrada de un año distinto al actual | La fecha lleva ` · AAAA` al final, p. ej. `01.Dic.Mar · 2025` (ADR-147). |

Esta tabla es la lista completa de casos límite de las pantallas de tareas; no se implementa ninguna otra clase de caso (ADR-155).

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- [x] La app abre siempre en Pendientes.
- [x] Pendientes muestra todas las `[ ]` y las `UNKNOWN`, ordenadas por fecha descendente, y no muestra ninguna `[>]` original salvo como fila de contexto (con el icono de migrada) de un hijo pendiente: una tarea migrada se ve una sola vez (D-06; fase 06.1).
- [x] Pendientes, las terminadas recientes y el modo «agrupar por tag» llevan la fecha original debajo de cada tarea, más pequeña y menos viva; Terminadas, Migradas, Canceladas y Notas llevan un encabezado por día y ninguna fecha bajo cada entrada (D-03, D-09, D-14; fase 06.1).
- [x] Los hijos aparecen siempre bajo su padre, aunque el padre tenga otro estado.
- [x] Pendientes muestra solo las notas de primer nivel de hoy, también cuando hoy no tiene ninguna tarea, si el ajuste está activo; una nota que cuelga de una tarea se queda bajo ella (D-01, D-02, D-08; fase 06.1).
- [x] Al final del home aparecen las N terminadas más recientes por fecha de heading (N = 5 por defecto, configurable), atenuadas y tachadas.
- [x] El botón "ver todas" abre Terminadas y se oculta si no hay ninguna.
- [x] Existen Terminadas, Migradas y Canceladas (esta última incluye `[/]`).
- [x] Las entradas mal formadas se muestran con aviso y corregir; las de estado desconocido, con icono genérico.
- [x] Se muestra el `Banner` de problemas de formato cuando los hay ([03](03-markdown-format.md) §3.9).
- [x] Al abrir desde el widget, la tarea indicada se resalta.
- [x] Bloques del inicio (§3.1.1): Pendientes, Notas de hoy y Terminadas recientes, cada uno con icono, título y contador, y sin bloque cuando no tiene nada; las notas de hoy no llevan fecha; con nada pendiente y notas de hoy, el estado vacío se ve encima del bloque (D-10, Q-1; fase 06.1; las pruebas de la fase 6.1 en `HomeBlocksUiTest` y `HomeBlocksTest` sustituyen a las de la fase 5.1).
- [x] La tarjeta de notas es de vidrio con tinte ámbar sutil, con el icono y el contador en ámbar y sin chip «Nota». (`HomeBlocksUiTest.theNotesCardIsTheCardGlassWithASubtleAmberTintAndNoNotaChipInTheDarkTheme`, `…InTheLightTheme`, `theNotesCountIsAmberInTheDarkTheme`; en el claro el contador va en el ámbar oscuro de ADR-251 (e): `theNotesCountIsADarkerAmberInTheLightThemeThatReadsOnItsCard`.)
- [x] El bloque «Notas de hoy» tiene solo las notas de primer nivel de hoy con sus hijas; una nota con algo pendiente debajo (una `UNKNOWN` cuenta) se queda en el bloque de pendientes sea de qué día sea, y una nota hija de una tarea sigue bajo ella (D-01, D-02, R-7; fase 06.1).
- [x] En todas las listas, cada entrada de primer nivel con sus hijos es una tarjeta separada por un hueco pequeño. (`HomeBlocksUiTest.inPendientesEachFirstLevelEntryWithItsChildrenIsOneCardApartFromTheNextByASmallGap`, `inTheOtherListsEachFirstLevelEntryWithItsChildrenIsOneCardToo`, `aCardHasRoundedCornersOnlyAtItsOwnTopAndBottom`)
- [x] Los gestos, la edición, el filtro y las animaciones siguen como antes. (Suite completa sin fallos; `HomeBlocksUiTest.aTapOnTheCircleMovesTheTaskToTheRecentDoneBlockAndTheCountsFollow`, `aNoteOfTheNotesCardOpensItsEditPanel`, `theGroupByTagModeGroupsAsBeforeWithoutTheBlocks`, `theHeadersKeepTheControlsInsetRightHanded`, `theHeadersKeepTheControlsInsetLeftHanded`)
- [x] Terminadas, Migradas, Canceladas y Notas están en secciones con un encabezado por día, el más nuevo arriba, con el texto de D-12 y sin fecha bajo cada entrada; un día sin entradas no tiene encabezado, dos encabezados de la misma fecha son una sección y en Migradas la sección es el día de la original (D-03, D-12, R-4, R-5; criterio 2 de la fase 06.1).
- [x] Una tarea migrada se ve una sola vez en Pendientes, como su copia pendiente; la `[>]` original se ve solo en Migradas y lo que escribe migrar no cambia (D-06; criterio 4 de la fase 06.1).
- [x] Terminadas, Migradas y Canceladas muestran solo tareas, con las notas que cuelgan de ellas; el ajuste renombrado «Mostrar las notas de hoy en Pendientes» solo activa o desactiva las notas de hoy en Pendientes (D-07, D-08, D-11; criterio 5 de la fase 06.1).
- [x] Pendientes muestra las tareas pendientes de todos los días y solo las notas de hoy, también sin tarea hoy (D-01; criterio 1 de la fase 06.1).
- [x] Con «agrupar por tag» no hay encabezados de día ni bloques y la fecha vuelve bajo cada entrada; «Terminadas recientes» sigue plana y con fecha (D-09, D-14).
- [ ] Cualquier lista se puede recortar por día y por tag a la vez; el filtro por día no escribe nada en el archivo y las pruebas de integridad del archivo siguen en verde (criterios 3 y 6 de la fase 06.1; mecánica en [09](09-tags.md) §3.3 y §7).

## 8. Preguntas abiertas [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Ninguna abierta de los cambios de la fase 06.1: el usuario aprobó el texto completo el 2026-12-15 (ADR-264).

### Resueltas
- **Lecturas y propuestas de la fase 06.1** (2026-12-15, ADR-264): el usuario las aprobó «con el texto completo»; no comentó ninguna por separado, y ningún valor por defecto cambió. Son: el contador «Notas de hoy · N»; una nota suelta con una tarea hecha, migrada o cancelada debajo, como fila de contexto; una `UNKNOWN` bajo una nota como algo pendiente; «Ayer · 31.Dic.Jue · 2026» al cruzar el año; TalkBack dice el día solo en el encabezado (C-3); el texto «Ninguna tarea cumple el filtro» y los demás del filtro ([09](09-tags.md) §8).
- **Pedido de la fase 06.1** (2026-12-15, ADR-264): con notas de hoy y ninguna tarea se ven siempre («Si siempre de muestran»); la fecha bajo cada entrada se quita y queda el encabezado; también en Migradas y Canceladas; una tarea migrada no se muestra dos veces en Pendientes.
- **Estado vacío con solo notas de hoy** (Q-1, 2026-12-15): el mensaje del estado vacío se ve encima del bloque «Notas de hoy».
- **Contador de «Notas» en el tema claro** (ADR-251 (e), 2026-12-12): «Ámbar también en claro», en un ámbar más oscuro que se lea sobre la tarjeta.
- **Notas de primer nivel con tareas hijas pendientes** (ADR-249, 2026-12-11): el usuario respondió «Las notas de las pendientes se muestran siempre en la tarea mientras esta pendiente»; una nota con algo pendiente debajo se queda en Pendientes.
- **Título de las terminadas recientes** (ADR-249, 2026-12-11): «Quita lo de (ultimas N)»; el encabezado es «Terminadas recientes · N».

## 9. Estado
- **Estado:** Implementado (los bloques de §3.1.1 y las filas en tarjetas, el 2026-12-11; vistos en el Fold, ADR-249, y las preguntas de §8 respondidas, ADR-249 y ADR-251; el resaltado de una tarea abierta desde el widget, con el widget, visto por el usuario en el Fold el 2026-12-14, ADR-262); los cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16, con sus nombres de código y lo visto en el Fold en ADR-265, salvo un criterio de §7 que queda sin marcar: «Cualquier lista se puede recortar por día y por tag a la vez…». Su segunda mitad (nada se escribe en el archivo) está probada; de la primera, la combinación del día y un tag tiene una prueba de interfaz solo en Terminadas y en Pendientes (`DaySectionsUiTest.aDayAndATagKeepOnlyTheRowsThatMeetBothWithTheHeadingsOfTheirDaysOnly`, `FilterUiTest.withADayAndTwoTagsTheRowShowsTheDayFirstThenTheTagsWithTheirCombinerAndQuitarFiltro`), no en cada una de las cinco listas
- **Última actualización:** 2026-12-16
