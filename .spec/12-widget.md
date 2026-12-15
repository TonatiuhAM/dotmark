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

## 3. Comportamiento detallado y flujos de usuario
### Flujo: marcar desde el widget
1. El usuario toca el checkbox de una tarea.
2. Mismo caso de uso que el tap en el círculo: `[ ]` → `[x]` ([06](06-task-actions.md)).
3. La tarea **desaparece al momento** del widget.

### Flujo: entrada rápida
1. El usuario pulsa el botón de agregar.
2. Se abre la app en el compositor ([07](07-create-entries.md), [11](11-quick-entry.md)).
3. Al confirmar, se inserta bajo hoy y el widget se actualiza.

### Flujo: abrir una tarea
- Tocar una tarea (fuera del checkbox) abre la app en **Pendientes**, hace scroll hasta esa tarea y la **resalta** (ADR-095). Si un filtro de tag la ocultaba, el filtro se quita (ADR-258).

### Actualización (ADR-062)
- Se actualiza tras cualquier escritura de la app, del widget, del tile o de "Compartir", al abrir o volver a la app, y ante cambios externos detectados con la app abierta ([04](04-file-sync.md) §3.7).
- Con la app cerrada no se vigila el archivo: el widget puede mostrar datos atrasados hasta que se abra la app.

## 4. UI e interacción
- Tokens de [01-design.md](01-design.md); fondo sólido del color del panel, esquinas redondeadas, tema claro u oscuro según la configuración de la app (ADR-258).
- Sin encabezado: solo el «+» de acento arriba a la derecha, también en modo zurdo (ADR-258).
- En 2x2 el «+» no tiene una franja propia: **flota arriba a la derecha encima de la lista**, y la primera tarea deja libre esa esquina, para que quepan 2 tareas. Al desplazar la lista, las tareas pasan por debajo del «+». En tamaños mayores el «+» sigue en su franja, arriba de la lista (ADR-259).
- Las tareas son las mismas y en el mismo orden que el bloque Pendientes del inicio ([05](05-views.md) §3.1.1), futuras incluidas; se muestran las 5 primeras de primer nivel (ADR-258).
- El layout se adapta al tamaño (desde 2x2). En 2x2, cada tarea en **una línea** cortada con «…», sin tags ni contador; en tamaños mayores, el texto en **hasta 2 líneas**, con tags y contador (ADR-258).
- Al marcar, el círculo de la app se rellena con el check y la tarea se quita enseguida. Un widget no puede cambiar un dibujo en el mismo instante del toque: el relleno llega una fracción de segundo después, y el usuario lo aceptó (ADR-258).
- El «+» abre la app con el panel «Crear» ([07](07-create-entries.md) §4.1) en modo Tarea y con el teclado abierto (ADR-258).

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
- [ ] Widget de mínimo 2x2, redimensionable.
- [ ] Muestra como máximo 5 tareas pendientes de primer nivel, con scroll si no caben.
- [ ] El checkbox marca sin abrir la app y la tarea desaparece al momento.
- [ ] Botón de entrada rápida que abre el compositor.
- [ ] Tocar una tarea abre Pendientes con esa tarea resaltada.
- [ ] Fondo sólido del color del panel con los colores del tema (ADR-258).
- [ ] Cada tarea con círculo, texto y tags; contador de subtareas pendientes; «+N más» con más de 5 (ADR-258).
- [ ] En 2x2, una línea por tarea sin tags ni contador; en mayores, hasta 2 líneas (ADR-258).
- [ ] Se actualiza tras las escrituras y al abrir la app.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-13 (ADR-258, decisiones del usuario al discutir la fase)
