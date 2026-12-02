# 11 — Entradas rápidas: Quick Settings y "Compartir"

## 1. Propósito
Capturar una entrada rápido desde el panel de ajustes rápidos o compartiendo texto o un enlace desde otra app.

## 2. Alcance
### Incluye
- **Tile de Quick Settings:** abre la app directamente en el **compositor** (ADR-060).
- **Destino en "Compartir"** de otras apps: **siempre abre el compositor** con el contenido prellenado (ADR-060).
- Requisito: debe haber un archivo configurado y permiso para escribir.

### No incluye
- Widget: [12](12-widget.md).
- Lógica de inserción: [07](07-create-entries.md) y [03](03-markdown-format.md).
- Guardar texto pendiente cuando no hay archivo configurado.
- Fases: se implementa cuando la app ya es funcional, **antes del pulido visual** ([roadmap](roadmap.md), fase 6).

## 3. Comportamiento detallado y flujos de usuario
### Flujo: tile de Quick Settings
1. El usuario baja el panel y pulsa el tile de dotmark.
2. Se abre la app con el `EntryComposer` ya abierto ([07](07-create-entries.md)), que empieza en **tarea** como siempre (ADR-094).
3. Escribe y confirma; se inserta bajo hoy.

### Flujo: Compartir
1. En otra app, el usuario comparte texto o un enlace y elige dotmark.
2. Se abre el compositor (en **tarea**) con el **contenido compartido prellenado**: el texto o el enlace tal cual. Si la app de origen manda un título aparte, no se incluye: **el título lo escribe el usuario** (ADR-094).
3. El usuario edita, elige tarea o nota y tags, y confirma.
4. Se inserta bajo hoy.

### Sin archivo configurado
- Si no hay archivo o permiso, no se abre el compositor. Se muestra un mensaje que lleva a la configuración inicial ([04](04-file-sync.md) §3.1). El texto compartido **no se guarda** (ADR-060).

## 4. UI e interacción
- `EntryComposer` sobre vidrio ([01-design.md](01-design.md) §7), igual que el de "+".
- Funciona en la pantalla exterior y en la interior.

## 5. Datos y dependencias
- Casos de uso de [07](07-create-entries.md) y pipeline de [04](04-file-sync.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Sin permiso o archivo | Mensaje y enlace a la configuración; no se escribe nada. |
| Texto compartido con varias líneas | Se une en una línea ([07](07-create-entries.md) §3). |
| Contenido que no es texto (imagen) | dotmark no aparece como destino. |
| Fallo de escritura | Error visible; el compositor conserva el texto para reintentar. |

## 7. Criterios de aceptación
- [ ] El tile abre la app directamente en el compositor.
- [ ] dotmark aparece en "Compartir" para texto y enlaces, y siempre abre el compositor prellenado.
- [ ] Sin archivo configurado, no se escribe y se dirige a la configuración.
- [ ] La entrada se inserta bajo hoy con el formato correcto.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-01
