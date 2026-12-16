# 12 — Widget de pantalla de inicio

## 1. Propósito
Ver las tareas pendientes y marcarlas desde la pantalla de inicio sin abrir la app, y crear una entrada rápida.

## 2. Alcance
### Incluye
- Widget con Jetpack Glance (ADR-002). **Tamaño mínimo 2x2, redimensionable** a tamaños mayores (ADR-061).
- Lista de **tareas pendientes de primer nivel** (sin subtareas), las más recientes primero, **como máximo 5**, con **scroll** cuando no caben en el tamaño del widget (ADR-095).
- **Checkbox interactivo:** al marcar, la tarea **desaparece al momento**.
- **Botón** para crear una entrada rápida: un círculo relleno del color de acento con «+», arriba, sin título (ADR-258).
- Cada tarea: el **círculo** de la app para marcar, el texto y sus **tags**, sin fecha. Si tiene subtareas pendientes, un **contador pequeño** («2 subtareas») bajo el texto (ADR-258).
- Si hay más de 5 pendientes, una línea final **«+N más»** que abre Pendientes (ADR-258).
- **Qué cuenta:** solo tareas abiertas `[ ]` de primer nivel; una tarea hecha con subtareas pendientes no aparece (ADR-258).
- Tocar una tarea abre Pendientes con esa tarea resaltada.
- Fondo **sólido** del color del panel de la app, con esquinas redondeadas (ADR-258; antes translúcido sin blur, ADR-022).
- Actualización tras las escrituras propias y **al abrir la app** (ADR-062).

### No incluye
- Configuración del widget (p. ej. filtrar por tag): no por ahora (ADR-061).
- Detección de cambios con la app cerrada (ADR-062).
- Widget específico para la pantalla exterior (no se pidió).

## 3. Comportamiento detallado y flujos de usuario [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
### Flujo: marcar desde el widget
1. El usuario toca el checkbox de una tarea.
2. Mismo caso de uso que el tap en el círculo: `[ ]` → `[x]` ([06](06-task-actions.md)).
3. La tarea **desaparece al momento** del widget.

### Flujo: entrada rápida
1. El usuario pulsa el botón de agregar.
2. Se abre la app en el compositor ([07](07-create-entries.md), [11](11-quick-entry.md)).
3. Al confirmar, se inserta bajo hoy y el widget se actualiza.

### Flujo: abrir una tarea
- Tocar una tarea (fuera del checkbox) abre la app en **Pendientes**, hace scroll hasta esa tarea y la **resalta** (ADR-095). Si un filtro la ocultaba, se quita **solo el que la oculta**: primero el filtro por día, si es el que la oculta, y el filtro de tags solo si también la oculta; la agrupación por tag se queda, y la tarea se ve resaltada (ADR-258; respuesta del usuario del 2026-12-15, Q-6, ADR-264).

### Actualización (ADR-062)
- Se actualiza tras cualquier escritura de la app, del widget, del tile o de "Compartir", al abrir o volver a la app, y ante cambios externos detectados con la app abierta ([04](04-file-sync.md) §3.7).
- Con la app cerrada no se vigila el archivo: el widget puede mostrar datos atrasados hasta que se abra la app.
- La actualización la hace la propia app mientras su proceso vive, sin servicio, alarma ni trabajo periódico; eso cuenta como «tras las escrituras» de ADR-062, no como vigilancia con la app cerrada (ADR-261).

## 4. UI e interacción [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- Tokens de [01-design.md](01-design.md); fondo sólido del color del panel, esquinas redondeadas, tema claro u oscuro según la configuración de la app (ADR-258).
- Sin encabezado: solo el «+» de acento arriba a la derecha, también en modo zurdo (ADR-258).
- En 2x2 el «+» no tiene una franja propia: **flota arriba a la derecha encima de la lista**, y la primera tarea deja libre esa esquina, para que quepan 2 tareas. Al desplazar la lista, las tareas pasan por debajo del «+». En tamaños mayores el «+» sigue en su franja, arriba de la lista (ADR-259).
- Las tareas son las mismas y en el mismo orden que el bloque Pendientes del inicio ([05](05-views.md) §3.1.1), futuras incluidas; se muestran las 5 primeras de primer nivel (ADR-258). La regla de la fase 06.1 de que Pendientes no muestre las originales `[>]` (D-06) **no cambia ninguna fila del widget**: una `[>]` original nunca fue una fila suya, porque solo cuenta las tareas `[ ]` de primer nivel (§2; R-6). Las notas de hoy tampoco son filas del widget.
- El layout se adapta al tamaño (desde 2x2). En 2x2, cada tarea en **una línea** cortada con «…», sin tags ni contador; en tamaños mayores, el texto en **hasta 2 líneas**, con tags y contador (ADR-258).
- Al marcar, el círculo de la app se rellena con el check y la tarea se quita enseguida. Un widget no puede cambiar un dibujo en el mismo instante del toque: el relleno llega una fracción de segundo después, y el usuario lo aceptó (ADR-258).
- El «+» abre la app con el panel «Crear» ([07](07-create-entries.md) §4.1) en modo Tarea y con el teclado abierto (ADR-258).
- **Textos** (aprobados por el usuario el 2026-12-13, ADR-258):
  - Sin archivo: «Elige tu archivo .md para ver tus pendientes». Sin acceso: «Falta el acceso a los archivos». Archivo no encontrado: «No se encontró el archivo». Error de lectura: «No se pudo leer el archivo». Archivo que no es UTF-8: «El archivo solo se puede leer». Bajo cada mensaje, «Abrir dotmark»; con un mensaje no hay «+».
  - Sin pendientes: «No tienes tareas pendientes» / «Toca + para agregar una.».
  - Contador: «1 subtarea» / «N subtareas». Más de 5: «+N más».
  - En la lista de widgets: nombre «Pendientes» y descripción «Marca tus pendientes y crea tareas desde la pantalla de inicio.».
- **TalkBack** (aprobado por el usuario el 2026-12-13, ADR-258): el «+», «Agregar»; el círculo, «Marcar como hecha», y mientras se marca, «Hecha»; la tarea, «{texto}, Pendiente», seguido en tamaños mayores de cada tag y del contador, separados por «, »; «+N más», «Ver N pendientes más» («Ver 1 pendiente más» con N = 1); un mensaje, «{mensaje}. Abrir dotmark»; los textos del estado vacío se leen como están.
- **Lecturas** (ADR-258, confirmadas en el Fold el 2026-12-14 donde se indica, ADR-261):
  - Al marcar no vibra, y solo cambia el círculo: el texto no se tacha ni se atenúa.
  - El widget no sigue el filtro de tag de la app ni el filtro por día: siempre muestra el bloque Pendientes sin filtrar (ADR-264).
  - Al abrir una tarea solo se quita el filtro que la ocultaba, el del día primero y el de tags solo si también la ocultaba; la agrupación por tag se queda (Q-6, ADR-264).
  - El contador cuenta solo las subtareas `[ ]` directas de la tarea; el usuario lo confirmó en el Fold: «Sí, solo directas (Recomendado)».
  - Con «Agrupar por tag», la tarea se busca y se resalta solo en su primer elemento de la lista; el usuario lo confirmó en el Fold.

## 5. Datos y dependencias
- Modelo de [03](03-markdown-format.md) vía el repositorio de [04](04-file-sync.md).
- Acciones: [06](06-task-actions.md) y [07](07-create-entries.md)/[11](11-quick-entry.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Sin permiso o archivo | Mensaje; al tocarlo, abre la configuración inicial. |
| Archivo no encontrado, error de lectura o archivo que no es UTF-8 | Su mensaje (los textos de la app); al tocarlo, abre la app (ADR-258). |
| Sin pendientes | Estado vacío con el botón de agregar. Al tocar el widget en cualquier parte fuera del «+», abre la app en **Pendientes**; el «+» sigue abriendo «Crear» (ADR-260). |
| Checkbox con el archivo modificado por fuera | Pipeline verificado ([04](04-file-sync.md) §3.5); si se descarta, la tarea reaparece. |
| El archivo cambió con la app cerrada | El widget muestra lo último conocido hasta abrir la app (o hasta que el widget escriba y relea). |

## 7. Criterios de aceptación
- [x] Widget de mínimo 2x2, redimensionable.
- [x] Muestra como máximo 5 tareas pendientes de primer nivel, con scroll si no caben.
- [x] El checkbox marca sin abrir la app y la tarea desaparece al momento.
- [x] Botón de entrada rápida que abre el compositor.
- [x] Tocar una tarea abre Pendientes con esa tarea resaltada.
- [x] Tocar una tarea que oculta un filtro quita solo el filtro que la oculta (el del día primero, el de tags solo si también la oculta), deja la agrupación y resalta la tarea; el widget no sigue el filtro por día (Q-6, ADR-264; fase 06.1). (WidgetRequestUiTest: las cinco combinaciones de día y tags, aKeyThatIsNotInPendientesChangesNoPartOfTheFilter, theDayFilterOfAnotherListNeverMovesWithTheWidget y las dos de la memoria del tag de la barra lateral; WidgetHighlightTest.aTaskTheDayFilterHidIsReachedInTheListWithNoDayAndNoFrameOfTheOldOne y aDayThatDoesNotHideTheTaskStaysAndTheRowBelowItsChipIsTheRightOne; el paquete `widget` no cambió y no nombra `DayFilter` ni `ScreenView`)
- [x] Fondo sólido del color del panel con los colores del tema (ADR-258).
- [x] Cada tarea con círculo, texto y tags; contador de subtareas pendientes; «+N más» con más de 5 (ADR-258). (Cubierto por las pruebas de JVM, `TasksWidgetContentTest` y `WidgetTasksTest`; el usuario lo dio por bueno con esas pruebas el 2026-12-14, ADR-262, y vio el contador y «+N más» en el Fold el 2026-12-15; los tags no se vieron.)
- [x] En 2x2, una línea por tarea sin tags ni contador; en mayores, hasta 2 líneas (ADR-258).
- [x] Se actualiza tras las escrituras y al abrir la app.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Implementado. El criterio de §7 «Cada tarea con círculo, texto y tags; contador de subtareas pendientes; «+N más» con más de 5» lo dio por bueno el usuario con las pruebas de JVM (ADR-262); el contador y «+N más» los vio en el Fold el 2026-12-15, los tags no. Los demás criterios los vio el usuario en el Fold el 2026-12-14, en debug y en release, con la copia del diario (ADR-259 a ADR-262). Los cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar: el widget no sigue el filtro por día y al abrir una tarea se quita solo el filtro que la oculta.
- **Última actualización:** 2026-12-15 (los cambios de la fase 06.1, ADR-264, aprobados por el usuario, sin implementar; el contador y «+N más» vistos en el Fold; antes, el 2026-12-14, cierre de la fase 6 de la planificación, ADR-259 a ADR-262)
