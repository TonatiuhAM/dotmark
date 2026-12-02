# Roadmap de desarrollo

Spec-driven: la spec se completa (estado **Aprobado**) antes de generar código, y cada fase se implementa contra su spec.

| Fase | Contenido | Specs | Condición de terminado |
|---|---|---|---|
| 0 | **Investigación de vidrio y movimiento** (al comenzar el proyecto, ADR-098) | [01](01-design.md) §8.1 | `.spec/research/glass-motion.md` escrito y tokens aprobados. |
| 1 | **Parser + writer** con tests de ida y vuelta | [03](03-markdown-format.md), [testing](testing.md) §4.1–§4.3 | Ida y vuelta byte a byte con el fixture real; writer en verde. |
| 2 | **Inserción** bajo la fecha correcta + E/S atómica | [03](03-markdown-format.md) §3.8, [04](04-file-sync.md), [testing](testing.md) §4.4–§4.5 | Tests de inserción y del repositorio en verde. |
| 3 | **UI básica en la pantalla exterior** | [05](05-views.md), [06](06-task-actions.md), [07](07-create-entries.md), [08](08-notes.md), [09](09-tags.md), [10](10-migration-ritual.md), [14](14-foldable-layout.md) §3.1–§3.3, [15](15-settings.md) | Criterios de aceptación de cada spec. |
| 4 | **Pantalla interior** | [14](14-foldable-layout.md) §3.4–§3.6 | Dos paneles, continuidad y modo zurdo. |
| 5 | **Widget** | [12](12-widget.md) | Criterios de aceptación. |
| 6 | **Extras, con la app ya funcional** (ADR-080) | [11](11-quick-entry.md) (tile y "Compartir"), [13](13-notifications.md) (notificaciones), [16](16-dex-keyboard.md) (DeX) | Criterios de aceptación. |
| 7 | **Frosted glass y pulido visual** | [01-design.md](01-design.md) | Criterios de aceptación de diseño. |

## Preguntas abiertas
- Ninguna por ahora.

## Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-01
