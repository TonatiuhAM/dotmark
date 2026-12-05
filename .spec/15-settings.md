# 15 — Configuración

## 1. Propósito
Reunir las opciones de la app, accesibles desde el botón de configuración del riel.

## 2. Alcance
### Incluye (ADR-074)
| Opción | Valores | Spec relacionado |
|---|---|---|
| **Archivo activo** y **recientes** | Ruta actual, cambiar, lista de recientes | [04](04-file-sync.md) |
| **Modo zurdo** | Sí / No | [14](14-foldable-layout.md) |
| **Tema** | Claro / Oscuro / Automático (sistema); **por defecto, Automático** | [01](01-design.md) |
| **Color de acento** | Acentos de Catppuccin Mocha (por defecto, Mauve) | [01](01-design.md) |
| **Notificaciones** | Activar o desactivar cada una y elegir su hora (por defecto 9:00, 14:00 y 19:00) | [13](13-notifications.md) |
| **Mostrar notas en las listas** | Sí / No (las notas de cada día junto a sus tareas en las listas) | [05](05-views.md) |
| **Terminadas recientes en el home** | Número de **0 a 20** (por defecto, 5); **0 oculta** el bloque y el botón | [05](05-views.md) |
| **Permiso de almacenamiento** | Estado y acceso para concederlo | [04](04-file-sync.md) |

### No incluye
- Cuentas, sincronización o backups (ADR-006).
- Opciones que no estén en esta tabla.

## 3. Comportamiento detallado y flujos de usuario
### Flujo: cambiar de archivo
1. Configuración → "Archivo".
2. Se ven la ruta activa y la lista de recientes.
3. Se toca un reciente, o "Elegir otro" abre el selector de `.md`.
4. La app lee y vigila el archivo nuevo; el anterior deja de vigilarse; el widget se actualiza.
5. Volver a elegir la ruta del archivo activo solo lo vuelve a leer si no estaba cargado; la comparación de rutas es exacta ([04](04-file-sync.md) §3.2, ADR-157).

### Flujo: otras opciones
- Cada cambio se aplica **al momento** (tema, acento, zurdo, número de terminadas, mostrar notas) y se guarda en las preferencias locales.
- Al cambiar la hora o la activación de una notificación, se reprograma ([13](13-notifications.md)).

## 4. UI e interacción
- Pantalla de vidrio con los componentes de [01-design.md](01-design.md).
- En la pantalla interior se abre en el panel derecho ([14](14-foldable-layout.md)).

## 5. Datos y dependencias
- Preferencias locales (nunca en el `.md`).
- [04](04-file-sync.md), [14](14-foldable-layout.md), [13](13-notifications.md), [05](05-views.md), [01](01-design.md) y [12](12-widget.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Se elige un archivo que no es `.md` | No se permite. Un archivo llamado exactamente `.md` sí se acepta (ADR-156). |
| Archivo sin tareas | Válido; estados vacíos. |
| Un reciente ya no existe | Se marca como no disponible y se puede quitar. |
| Se cancela el selector | Se mantiene el archivo actual. |
| Número de terminadas = 0 | No se muestra el bloque de terminadas ni el botón "ver todas" en el home. |
| Permiso de notificaciones denegado | Se indica y se ofrece concederlo. |

## 7. Criterios de aceptación
- [x] Se accede desde el riel.
- [x] Están todas las opciones de la tabla, con sus valores por defecto.
- [x] Los cambios se aplican al momento y persisten entre sesiones.
- [ ] Los cambios de notificaciones las reprograman.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-05
