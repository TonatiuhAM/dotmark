# 16 — Samsung DeX, teclado y ratón

## 1. Propósito
Que dotmark funcione por completo en Samsung DeX (ventanas en monitor, ratón y teclado) y con teclado físico, con atajos al estilo vim y convencionales.

## 2. Alcance
### Incluye (ADR-075)
- **Soporte completo para Samsung DeX**, con **varias ventanas** de la app a la vez.
- Ventanas redimensionables: layout por tamaño de ventana ([14](14-foldable-layout.md)).
- **Ratón:** hover, **clic derecho = menú contextual** de acciones y **arrastre que imita el swipe**.
- **Teclado:** navegación con foco visible, **atajos estilo vim** y **atajos convencionales**.
- Fases: se implementa cuando la app ya es funcional, **antes del pulido visual** ([roadmap](roadmap.md), fase 6).

### No incluye
- Versión de escritorio independiente (ADR-005).

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Ratón
- Hover visible en filas y botones.
- **Clic derecho** en una entrada → `ContextMenu` con: marcar o desmarcar, migrar, cancelar, editar, añadir hija y borrar.
- **Arrastrar** una fila horizontalmente con el ratón = swipe (derecha migra, izquierda cancela), con el mismo umbral y la misma animación.
- Rueda del ratón: scroll (también oculta y muestra el riel, [14](14-foldable-layout.md) §3.3).

### 3.2 Atajos de teclado (aprobados, ADR-099)
| Acción | Vim | Convencional |
|---|---|---|
| Bajar / subir en la lista | `j` / `k` | ↓ / ↑ |
| Ir al inicio / al final | `gg` / `G` | Inicio / Fin |
| Marcar o desmarcar hecha | `x` | Espacio |
| Migrar | `>` | Ctrl+→ |
| Cancelar | `-` | Ctrl+← |
| Editar | `i` o Enter | Enter / F2 |
| Nueva entrada | `o` | Ctrl+N |
| Nueva hija de la seleccionada | `O` | Ctrl+Shift+N |
| Borrar | `dd` | Supr |
| Deshacer | `u` | Ctrl+Z |
| Filtrar | `/` | Ctrl+F |
| Menú de pantallas | `m` | Ctrl+M |
| Configuración | `,` | Ctrl+, |
| Cerrar hoja o menú | Esc | Esc |
| Ayuda de atajos | `?` | Ctrl+/ |

- Los atajos de una sola letra solo funcionan con el foco en la lista, nunca mientras se escribe en un campo de texto.
- En el compositor: Enter confirma y Esc cancela.

### 3.3 Varias ventanas
- Se pueden abrir varias ventanas de dotmark en DeX. **Todas comparten el mismo archivo activo** y el mismo repositorio: un cambio en una se refleja en las demás, y cambiar de archivo en una lo cambia en todas (ADR-099).

## 4. UI e interacción
- Estados de hover y foco sobre los componentes de [01-design.md](01-design.md). `ContextMenu` de vidrio. Diálogo de ayuda de atajos.

## 5. Datos y dependencias
- [14](14-foldable-layout.md) (layout), [06](06-task-actions.md) (acciones), [07](07-create-entries.md) (crear), [04](04-file-sync.md) (repositorio compartido entre ventanas).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Redimensionar con una hoja abierta | La hoja se conserva. |
| Atajo de una letra mientras se escribe | Se escribe la letra; no se ejecuta el atajo. |
| Dos ventanas editan la misma entrada | Pipeline verificado ([04](04-file-sync.md) §3.5). |

## 7. Criterios de aceptación
- [ ] Funciona en DeX con ventanas redimensionables y varias ventanas.
- [ ] El clic derecho abre el menú contextual con todas las acciones.
- [ ] El arrastre con el ratón imita el swipe.
- [ ] Atajos vim y convencionales de la tabla de §3.2.
- [ ] Toda la app es navegable con teclado y el foco es visible.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-01
