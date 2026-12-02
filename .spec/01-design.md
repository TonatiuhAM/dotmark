# 01 — Sistema de diseño

## 1. Propósito
Define el lenguaje visual y de interacción de dotmark: frosted glass inspirado en Liquid Glass, paleta Catppuccin Mocha, tipografía del sistema, componentes, animaciones, hápticos, estados vacío/carga/error y comportamiento en la pantalla exterior e interior. Los specs de sección **referencian** este archivo y no duplican sus valores.

## 2. Alcance
### Incluye
- Estilo visual, color (roles semánticos), tipografía, espaciado, formas, componentes, animaciones, hápticos, estados y comportamiento en el plegable.
- La **investigación obligatoria** para fijar los valores de vidrio y movimiento (§8.1).

### No incluye
- Layout de cada pantalla (cada spec de sección).
- Lógica de ventanas y continuidad: [14-foldable-layout.md](14-foldable-layout.md).
- Limitaciones de Glance: [12-widget.md](12-widget.md).

## 3. Lenguaje visual
- **Referencia:** estilo y comportamiento de **Liquid Glass** (Apple), pero con **frosted glass**: superficies translúcidas con **blur**, **esquinas redondeadas** y **animaciones fluidas y elásticas**.
- **Blur real** en la app (Android 12+, ADR-004), detrás de una **abstracción intercambiable** (`GlassBackend`) con dos implementaciones: **Haze** y **nativa** (`Modifier.blur`/`RenderEffect`). Se cambia de una a otra en un solo punto del código, sin tocar las pantallas (ADR-076).
- **Widgets:** sin blur, solo fondo translúcido (ADR-022).
- Inspiración funcional: Reminders de iPhone y Todoist.

### 3.1 Superficies de vidrio (`GlassSurface`)
- Se usan en el riel, el "+", el menú de pantallas, las hojas (compositor, edición, filtro), los menús contextuales, los avisos y el panel izquierdo de la pantalla interior.
- Composición: fondo difuminado + tinte translúcido del color de superficie del tema + borde o brillo sutil + esquinas redondeadas.
- El contenido debe mantener contraste legible sobre lo que pase por debajo.
- Valores concretos: salen de la investigación de §8.1.

## 4. Color (ADR-066, ADR-067)
Paleta base: **Catppuccin Mocha**. Asignación de roles según la **guía de estilo oficial de Catppuccin** (ver [references.md](references.md)).

### 4.1 Paleta Catppuccin Mocha
| Token | Hex | | Token | Hex |
|---|---|---|---|---|
| Rosewater | `#f5e0dc` | | Text | `#cdd6f4` |
| Flamingo | `#f2cdcd` | | Subtext1 | `#bac2de` |
| Pink | `#f5c2e7` | | Subtext0 | `#a6adc8` |
| Mauve | `#cba6f7` | | Overlay2 | `#9399b2` |
| Red | `#f38ba8` | | Overlay1 | `#7f849c` |
| Maroon | `#eba0ac` | | Overlay0 | `#6c7086` |
| Peach | `#fab387` | | Surface2 | `#585b70` |
| Yellow | `#f9e2af` | | Surface1 | `#45475a` |
| Green | `#a6e3a1` | | Surface0 | `#313244` |
| Teal | `#94e2d5` | | Base | `#1e1e2e` |
| Sky | `#89dceb` | | Mantle | `#181825` |
| Sapphire | `#74c7ec` | | Crust | `#11111b` |
| Blue | `#89b4fa` | | Lavender | `#b4befe` |

### 4.2 Roles semánticos (tema oscuro)
| Rol | Color | Base en la guía oficial |
|---|---|---|
| `background` | Base | Background pane |
| `backgroundSecondary` (panel izquierdo, hojas) | Mantle / Crust | Secondary panes |
| `surface` (filas, chips neutros, tinte del vidrio) | Surface0–2 | Surface elements |
| `overlay` (bordes, divisores) | Overlay0–2 | Overlays |
| `textPrimary` (texto de la entrada) | Text | Body copy |
| `textSecondary` (fecha original: pequeña y menos viva) | Subtext0 | Sub-headlines, labels |
| `textDim` (terminadas recientes, tachadas) | Overlay1 | Subtle |
| `accent` (por defecto; "+", selección activa, interruptores) | **Mauve**, configurable ([15](15-settings.md)) | — (elección del agente) |
| `onAccent` (texto o icono sobre el acento) | Base | On accent |
| `stateDone` | Green | Success |
| `stateMigrated` (icono de migrada) | Blue | — (elección del agente) |
| `stateCancelled` | Maroon | — (elección del agente; se evita Red para no confundir con error) |
| `stateUnknown` (icono genérico) | Overlay1 | Subtle |
| `warning` (formato incorrecto, `.sync-conflict`) | Yellow | Warnings |
| `error` | Red | Errors |
| `selection` | Overlay2 al 20–30 % de opacidad | Selection background |
| `focus` (foco de teclado en DeX) | Lavender | Active border |
| `tagColors` | Rotación automática de los acentos (Rosewater, Flamingo, Pink, Mauve, Red, Maroon, Peach, Yellow, Green, Teal, Sky, Sapphire, Blue, Lavender); se repiten si hay más tags | Tags/pills (la guía usa Blue; el usuario pidió colores distintos por tag) |

### 4.3 Tema claro (ADR-066)
- **Fondos claros con los acentos de Mocha** (no Catppuccin Latte completo).
- Neutros claros (fondos, superficies y texto oscuro) tomados de **Latte** (Base `#eff1f5`, Mantle `#e6e9ef`, Crust `#dce0e8`, Text `#4c4f69`, Subtext0 `#6c6f85`, Overlay1 `#8c8fa1`) y **acentos de Mocha**.
- Contraste: los acentos de Mocha son pastel. En el tema claro se usan como **relleno** (chips, fondos de iconos, botón "+") con el contenido encima en color oscuro, nunca como color de texto fino sobre fondo claro (aprobado en la ronda 2).
- El tema se elige en configuración: claro, oscuro o automático ([15](15-settings.md)).

## 5. Tipografía
- **Tipografía del sistema** (ADR-023).
- Jerarquía: título de pantalla, texto de entrada, texto secundario (fecha original, más pequeño), chip de tag (mayúsculas), botones y avisos.
- La escala concreta sale de la investigación de §8.1, partiendo de la escala de Material 3.

## 6. Espaciado y forma
- Esquinas redondeadas en superficies, chips, filas, botones y hojas.
- Objetivos táctiles de al menos 48dp.
- Escala de espaciado y radios: salen de la investigación de §8.1.

## 7. Componentes
| Componente | Descripción | Usado en |
|---|---|---|
| `TaskRow` | **Círculo** de estado (tap = marcar) + texto (tap = editar) + chips de tag + fecha original debajo. Indentación para hijos. Admite swipe. | [05](05-views.md), [06](06-task-actions.md) |
| `DoneTaskRow` | Variante atenuada (`textDim`) y tachada. | [05](05-views.md) |
| `MigratedIndicator` | El círculo se reemplaza por una **flecha hacia la derecha** (`→`, Material Symbols "arrow_forward") en `stateMigrated` (ADR-049). Solo en las `[>]` cuya copia sigue pendiente. | [05](05-views.md) |
| `CancelledIndicator` | Círculo con una raya (`stateCancelled`) y texto tachado. | [05](05-views.md) |
| `UnknownStateIcon` | Icono genérico (círculo con "?") en `stateUnknown`; admite las mismas acciones que el círculo de una pendiente. | [05](05-views.md) |
| `MalformedBadge` | Aviso "formato incorrecto" en `warning`, con acción **Corregir**. | [03](03-markdown-format.md), [05](05-views.md) |
| `NoteRow` | Texto de nota, sin círculo, con tags e hijas. | [05](05-views.md), [08](08-notes.md) |
| `TagChip` | Tag en MAYÚSCULAS con su color de `tagColors`. | [09](09-tags.md) |
| `TagFilterSheet` | Hoja para construir el filtro booleano de tags. | [09](09-tags.md) |
| `SectionHeader` | Encabezado de grupo en el modo agrupar por tag. | [09](09-tags.md) |
| `AddButton` | Botón "+" de vidrio con acento, **separado** del riel. | [07](07-create-entries.md), [14](14-foldable-layout.md) |
| `ActionRail` | Riel vertical de vidrio: pantallas, filtrar y configuración. Se oculta al hacer scroll. | [14](14-foldable-layout.md) |
| `ScreensMenu` | Panel lateral de vidrio con las pantallas y el ritual. | [14](14-foldable-layout.md) |
| `SwipeBackground` | Fondo que se revela al deslizar: derecha = migrar (`stateMigrated`), izquierda = cancelar (`stateCancelled`). | [06](06-task-actions.md) |
| `EditSheet` | Hoja de edición: texto, tags, añadir hija, convertir en tarea (notas), corregir y botón **Borrar**. | [06](06-task-actions.md), [08](08-notes.md) |
| `EntryComposer` | Hoja de creación: **interruptor tarea/nota**, texto y `TagField` debajo (desplegable más escritura libre). | [07](07-create-entries.md), [11](11-quick-entry.md) |
| `UndoSnackbar` | Aviso de vidrio con "Deshacer". | [06](06-task-actions.md) |
| `ContextMenu` | Menú de clic derecho (DeX). | [16](16-dex-keyboard.md) |
| `MigrationCard` | Tarjeta del ritual con migrar y cancelar. | [10](10-migration-ritual.md) |
| `ShowAllButton` | Botón "ver todas" al final del home (se oculta si no hay terminadas). | [05](05-views.md) |
| `Banner` | Aviso no bloqueante (conflicto con "Ver qué pasó", `.sync-conflict`, "Hay N problemas de formato"). | [04](04-file-sync.md), [03](03-markdown-format.md) |

## 8. Animaciones, transiciones y hápticos
Principio: **fluidas y elásticas** (springs), en el estilo de Liquid Glass.

| Momento | Animación | Háptico (ADR-069) |
|---|---|---|
| Marcar o desmarcar | Transición del círculo, tachado y atenuado; la fila se recoloca. | Sí (confirmación) |
| Swipe migrar o cancelar | El fondo se revela con el arrastre; al pasar el umbral, cambio visual claro; al soltar, la fila sale y las demás se recolocan. | Sí, al pasar el umbral |
| Migrar (confirmado) | Salida de la fila más aparición de la copia. | Sí |
| Entrada nueva | La fila entra en su posición. | — |
| Hojas, menú de pantallas y menús | Escala, opacidad y desplazamiento desde el elemento de origen (botón "+", riel). | — |
| Riel al hacer scroll | Se oculta y reaparece con un spring **bouncy**. | — |
| Navegar entre pantallas | Transición compartida o de contenedor. | — |
| Abrir o cerrar el plegable | Cambio de layout sin saltos. | — |
| Recarga por cambio externo | Inserciones, eliminaciones y movimientos animados, sin parpadeo. | — |
| Ritual: siguiente tarjeta | Transición de tarjeta. | Sí, al decidir |
| Resaltar una tarea (abierta desde el widget) | Scroll hasta la tarea y destello breve del fondo en `selection`. | — |
| Deshacer | La fila vuelve a su sitio. | — |

- Se respeta la preferencia del sistema de reducir animaciones.

### 8.1 Investigación obligatoria (ADR-068)
**Al comenzar el proyecto** (fase 0 del [roadmap](roadmap.md), ADR-098) hay que hacer una **investigación a fondo** y documentarla en `.spec/research/glass-motion.md` sobre:
1. **Comportamiento de Liquid Glass:** refracción y lente, brillos especulares, cómo se transforman los controles al pasar de uno a otro, adaptación al contenido de fondo, interacción al tocar.
2. **Frosted glass en Compose:** Haze frente a `RenderEffect`, rendimiento en el Z Fold (ambas pantallas), radios de blur, tinte, ruido, bordes y comportamiento sobre listas en scroll.
3. **Movimiento:** parámetros de los springs de iOS (response y damping) y su equivalencia en Compose (`spring(dampingRatio, stiffness)`), overscroll elástico de Android y duraciones de las transiciones.
4. **Hápticos:** constantes de Android (`HapticFeedbackConstants`) adecuadas para cada momento de la tabla y sus alternativas según la versión de API.
5. **Tokens resultantes:** espaciado, radios, escala tipográfica, opacidades y springs, que se escriben en este spec (§3.1, §5, §6, §8) para que el usuario los apruebe.

## 9. Estados vacío, carga y error
| Estado | Cuándo | Contenido mínimo |
|---|---|---|
| Primer uso | Sin permiso o sin archivo | Explicación y botón para conceder o elegir ([04](04-file-sync.md)). |
| Carga | Leyendo o parseando | Indicador discreto; se mantiene la versión anterior si la hay. |
| Vacío | Pantalla sin entradas | Mensaje propio de cada pantalla; en Pendientes, acceso al "+". |
| Vacío por filtro | El filtro no tiene resultados | Mensaje y acción para quitar el filtro. |
| Sin permiso | Permiso revocado | Botón para concederlo. |
| Archivo no encontrado | Movido o borrado | Elegir otro o un reciente. |
| Error de lectura o escritura | Fallo de E/S | Mensaje y reintento. |
| Solo lectura | Archivo no UTF-8 | Mensaje permanente; acciones de escritura desactivadas. |
| Conflicto al escribir | Acción descartada | `Banner` no bloqueante ([04](04-file-sync.md) §3.5). |
| `.sync-conflict` detectado | Existe un archivo de conflicto | `Banner` con el nombre ([04](04-file-sync.md) §3.8). |
| Formato incorrecto | Hay entradas o headings mal formados | `MalformedBadge` en la fila o `Banner` de problemas ([03](03-markdown-format.md) §3.9). |

## 10. Comportamiento en el plegable (resumen visual)
Detalle en [14-foldable-layout.md](14-foldable-layout.md).
- **Exterior:** lista a pantalla completa, sin barra inferior; "+" separado y riel (pantallas, filtrar, configuración) abajo a la derecha, que se ocultan al hacer scroll. Modo zurdo a la izquierda.
- **Interior:** dos paneles (navegación a la izquierda y contenido a la derecha) y el mismo riel.
- **Transición** sin saltos entre ambas.
- **DeX:** hover, foco en `focus` (Lavender) y menú contextual ([16](16-dex-keyboard.md)).

## 11. Criterios de aceptación
- [ ] Blur real en la app detrás de `GlassBackend` intercambiable (Haze o nativo); fondo translúcido en el widget.
- [ ] Temas claro, oscuro y automático, elegibles en configuración; acento configurable (Mauve por defecto).
- [ ] Roles de color según la tabla de §4.2.
- [ ] Tipografía del sistema.
- [ ] La fecha original va en Subtext0 y más pequeña; las terminadas recientes en Overlay1 y tachadas.
- [ ] Las migradas muestran la flecha; las desconocidas, el icono genérico.
- [ ] Sin barra inferior; "+" y riel flotantes en la zona del pulgar, que se ocultan al hacer scroll con spring bouncy.
- [ ] Objetivos táctiles de al menos 48dp.
- [ ] Animaciones y hápticos de la tabla de §8; se respeta la preferencia de reducir movimiento.
- [ ] Existe `.spec/research/glass-motion.md` y sus tokens están aprobados.
- [ ] Existen todos los estados de §9.

## 12. Preguntas abiertas
- Ninguna por ahora. Los valores de vidrio, espaciado, tipografía y movimiento saldrán de la investigación de §8.1, que se hace al empezar el proyecto, y se presentarán para aprobación.

## 13. Estado
- **Estado:** Aprobado (los tokens de vidrio, espaciado y movimiento se aprobarán aparte tras la investigación de §8.1)
- **Última actualización:** 2026-12-01
