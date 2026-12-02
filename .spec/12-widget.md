# 12 — Widget de pantalla de inicio

## 1. Propósito
Ver las tareas pendientes y marcarlas desde la pantalla de inicio sin abrir la app, y crear una entrada rápida.

## 2. Alcance
### Incluye
- Widget con Jetpack Glance (ADR-002). **Tamaño mínimo 2x2, redimensionable** a tamaños mayores (ADR-061).
- Lista de **tareas pendientes de primer nivel** (sin subtareas), las más recientes primero, **como máximo 5**, con **scroll** cuando no caben en el tamaño del widget (ADR-095).
- **Checkbox interactivo:** al marcar, la tarea **desaparece al momento**.
- **Botón** para crear una entrada rápida.
- Tocar una tarea abre Pendientes con esa tarea resaltada.
- Fondo **translúcido sin blur** (ADR-022).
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
- Tocar una tarea (fuera del checkbox) abre la app en **Pendientes**, hace scroll hasta esa tarea y la **resalta** (ADR-095).

### Actualización (ADR-062)
- Se actualiza tras cualquier escritura de la app, del widget, del tile o de "Compartir", al abrir o volver a la app, y ante cambios externos detectados con la app abierta ([04](04-file-sync.md) §3.7).
- Con la app cerrada no se vigila el archivo: el widget puede mostrar datos atrasados hasta que se abra la app.

## 4. UI e interacción
- Tokens de [01-design.md](01-design.md); fondo translúcido sin blur, esquinas redondeadas, tema claro u oscuro según la configuración de la app.
- El layout se adapta al tamaño (desde 2x2).

## 5. Datos y dependencias
- Modelo de [03](03-markdown-format.md) vía el repositorio de [04](04-file-sync.md).
- Acciones: [06](06-task-actions.md) y [07](07-create-entries.md)/[11](11-quick-entry.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Sin permiso o archivo | Mensaje; al tocarlo, abre la configuración inicial. |
| Sin pendientes | Estado vacío con el botón de agregar. |
| Checkbox con el archivo modificado por fuera | Pipeline verificado ([04](04-file-sync.md) §3.5); si se descarta, la tarea reaparece. |
| El archivo cambió con la app cerrada | El widget muestra lo último conocido hasta abrir la app (o hasta que el widget escriba y relea). |

## 7. Criterios de aceptación
- [ ] Widget de mínimo 2x2, redimensionable.
- [ ] Muestra como máximo 5 tareas pendientes de primer nivel, con scroll si no caben.
- [ ] El checkbox marca sin abrir la app y la tarea desaparece al momento.
- [ ] Botón de entrada rápida que abre el compositor.
- [ ] Tocar una tarea abre Pendientes con esa tarea resaltada.
- [ ] Fondo translúcido sin blur con los colores del tema.
- [ ] Se actualiza tras las escrituras y al abrir la app.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-01
