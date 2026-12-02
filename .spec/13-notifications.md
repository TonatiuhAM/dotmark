# 13 — Notificaciones de revisión

## 1. Propósito
Recordar al usuario, tres veces al día, que revise sus tareas: por la mañana para el ritual de migración, y por la tarde y la noche para revisar.

## 2. Alcance
### Incluye (ADR-063)
| Notificación | Hora por defecto | Acción al tocarla |
|---|---|---|
| **Mañana:** migración | **9:00** | Abre el ritual ([10](10-migration-ritual.md)) |
| **Tarde:** revisar | **14:00** | Abre Pendientes ([05](05-views.md)) |
| **Noche:** revisar | **19:00** | Abre Pendientes ([05](05-views.md)) |

- Las horas son **configurables** y cada notificación se puede **activar o desactivar** ([15](15-settings.md)).
- Se envían **siempre**, aunque no haya pendientes o ya se haya hecho el ritual.
- **Texto genérico** (sin datos del archivo).

### No incluye
- Recordatorios por tarea o para tareas con fecha.
- Fases: se implementa cuando la app ya es funcional, **antes del pulido visual** ([roadmap](roadmap.md), fase 6).

## 3. Comportamiento detallado y flujos de usuario
### Flujo
1. A la hora configurada (con un **margen de unos minutos**, sin alarmas exactas; ADR-096) aparece la notificación con su texto genérico:

| Notificación | Título | Texto |
|---|---|---|
| Mañana | Ritual de migración | Revisa tus pendientes de días anteriores y decide qué sigue. |
| Tarde | Revisión de la tarde | Echa un vistazo a tus tareas de hoy. |
| Noche | Revisión de la noche | Cierra el día: marca lo hecho y migra lo pendiente. |
2. Al tocarla se abre el destino de la tabla.
3. Ignorarla no tiene consecuencias.

### Programación
- Alarmas diarias **inexactas** (margen de minutos aceptable; no hace falta el permiso de alarmas exactas). Se reprograman al cambiar la hora, al reiniciar el dispositivo y tras actualizar la app.

## 4. UI e interacción
- Notificaciones estándar de Android con el icono y el acento de la app ([01-design.md](01-design.md)).
- Ajustes en [15](15-settings.md).

## 5. Datos y dependencias
- Destinos: [10](10-migration-ritual.md) y [05](05-views.md).
- Permiso `POST_NOTIFICATIONS` (Android 13+); la app soporta desde Android 12.
- No leen el archivo (texto genérico).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Permiso de notificaciones denegado | La app funciona igual; en configuración se indica que están desactivadas, con acceso para concederlo. |
| Reinicio del dispositivo | Se reprograman. |
| Ahorro de batería o Doze | Puede haber un retraso de unos minutos; es aceptable. |
| Hora cambiada en configuración | Se reprograma al momento. |

## 7. Criterios de aceptación
- [ ] Tres notificaciones diarias a las 9:00, 14:00 y 19:00 por defecto.
- [ ] Horas configurables y activación individual.
- [ ] Se envían siempre, con texto genérico.
- [ ] La de la mañana abre el ritual; las otras, Pendientes.
- [ ] Sobreviven a un reinicio.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-01
