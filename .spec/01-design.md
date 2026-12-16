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
- **Widgets:** sin blur; fondo sólido del color del panel (ADR-258; antes translúcido, ADR-022).
- Inspiración funcional: Reminders de iPhone y Todoist.

### 3.1 Superficies de vidrio (`GlassSurface`)
- Se usan en el riel, el "+", el menú de pantallas, las hojas (compositor, edición, filtro), los menús contextuales, los avisos y el panel izquierdo de la pantalla interior.
- Composición: fondo difuminado + tinte translúcido del color de superficie del tema + borde o brillo sutil + esquinas redondeadas.
- El contenido debe mantener contraste legible sobre lo que pase por debajo.
- Valores concretos: tabla «Tokens de vidrio» de abajo, salida de la investigación de §8.1 ([research/glass-motion.md](research/glass-motion.md)).

**Tokens de vidrio**

- **Estado del grupo:** Aprobado (ADR-103, 2026-12-02; `glass.shadow` en ADR-229, 2026-12-08, y su valor en ADR-253, 2026-12-10)

| Token | Valor | Se aplica a | Motivo y fuente |
|---|---|---|---|
| `glass.blur.rail` | 12 dp | Riel, "+", avisos y menús contextuales | Elegido por el usuario; este radio no se midió (las mediciones usan 20/28 dp y 40/40 dp). [research](research/glass-motion.md) §7, §8.1 |
| `glass.blur.sheet` | 28 dp | Hojas, menú de pantallas y panel izquierdo de la pantalla interior | Elegido por el usuario; coincide con el radio de hoja medido por defecto. [research](research/glass-motion.md) §6.5, §7 |
| `glass.tint.dark` | 0,72 sobre `Surface0` | Tema oscuro (`Surface0`) | Elegido por el usuario; cumple la legibilidad del caso realista. [research](research/glass-motion.md) §3.6, §7 |
| `glass.tint.light` | 0,80 sobre `Base` de Latte | Tema claro (`Base` de Latte) | Elegido por el usuario; el tema claro necesita más alfa para leerse. [research](research/glass-motion.md) §3.6, §7 |
| `glass.tint.accent` | El alfa del tinte del tema activo (`glass.tint.dark` o `glass.tint.light`), aplicado sobre el color `accent` | El "+" | Propuesta del agente: solo el elemento primario lleva tinte. [research](research/glass-motion.md) §2.7 |
| `glass.noise` | 0,00 (sin ruido) | Todas las superficies de vidrio | Elegido por el usuario al comparar 0,00, 0,05 y 0,15. [research](research/glass-motion.md) §7 |
| `glass.rim.style` | Degradado vertical | Todas las superficies de vidrio | Elegido por el usuario; borde especular estático, más intenso arriba. [research](research/glass-motion.md) §2.2, §7 |
| `glass.rim.top` | Alfa 0,35 | Todas las superficies de vidrio | Elegido por el usuario; brillo especular más intenso arriba. [research](research/glass-motion.md) §7 |
| `glass.rim.side` | Alfa 0,10 | Todas las superficies de vidrio | Elegido por el usuario; los laterales se desvanecen. [research](research/glass-motion.md) §7 |
| `glass.rim.width` | 1 dp | Todas las superficies de vidrio | Elegido por el usuario; trazo fino. [research](research/glass-motion.md) §7 |
| `glass.backend.default` | nativo (`RenderEffect`) | Todas las superficies de vidrio (`GlassBackend`, ADR-076) | Menor p90 medible en las dos pantallas; la paridad visual con Haze la confirmó el usuario. [research](research/glass-motion.md) §6.5, §7 |
| `glass.shadow` | Sombra negra y difusa de 12 dp de radio, con alfa 0,25 en el tema oscuro y 0,12 en el claro | Sombra suave y difusa de la cápsula, los círculos, el «+», el menú «Más» y la barra lateral ([17](17-navigation.md) §4.2), y de los botones del panel de crear y editar (§7.2, ADR-242 (d)) | Elegido por el usuario el 2026-12-08 (ADR-229); el radio, 12 dp, lo eligió en el Z Fold el 2026-12-10 entre 4 y 12 dp (antes, 8 dp) (ADR-253). |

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
| `accent` (por defecto; "+", selección activa, interruptores, y el círculo de los días con entradas de los calendarios: «Fechas» y el filtro por día, ADR-264 Q-5 b) | **Mauve**, configurable ([15](15-settings.md)) | — (elección del agente) |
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
  - **Excepción (ADR-251 (e)):** el contador de la tarjeta de notas del inicio va en un ámbar más oscuro que se lee sobre su fondo claro ([05](05-views.md) §3.1.1).
- El tema se elige en configuración: claro, oscuro o automático ([15](15-settings.md)).
- **Pantalla de arranque** (ADR-263): la que Android muestra al abrir dotmark lleva de fondo el `background` del tema elegido en configuración: oscuro con Oscuro y claro con Claro, aunque el sistema esté en el otro modo, y el del sistema con Automático (límites de Android, en ADR-263). Muestra el icono de la app (§4.4) y conserva la duración de Android, sin animación propia.

### 4.4 Icono de la app (ADR-266)
- **Dibujo:** una libreta cerrada vista de frente, con su banda elástica a la derecha y, en la portada, una lista de tres filas: una marca, un punto lleno y un círculo vacío, cada uno con su línea.
- **Colores**, iguales en el tema claro y en el oscuro: libreta Mauve (`#cba6f7`) con un brillo diagonal suave, dibujo en Base (`#1e1e2e`) y fondo liso Surface0 (`#313244`).
- **Tamaño:** el dibujo cabe entero en el círculo de 66 dp que ninguna forma de icono de Android recorta.
- **Iconos temáticos de Android:** una versión de un solo color, con la banda y la lista como huecos; el color lo pone Android.

## 5. Tipografía
- **Tipografía del sistema** (ADR-023).
- Jerarquía: título de pantalla, texto de entrada, texto secundario (fecha original, más pequeño), chip de tag (mayúsculas), botones y avisos.
- La escala concreta es la tabla «Tokens de tipografía» de abajo, salida de la investigación de §8.1 a partir de la escala de Material 3.

**Tokens de tipografía**

- **Estado del grupo:** Aprobado (ADR-105, 2026-12-02)

| Token | Valor | Se aplica a | Motivo y fuente |
|---|---|---|---|
| `type.screenTitle` | `titleLarge` 22/28 sp, peso 400 | Título de pantalla | Propuesta del agente sobre la línea base de Material 3 impresa en el dispositivo. [research](research/glass-motion.md) §8.3 |
| `type.entry` | `bodyLarge` 16/24 sp, peso 400 | Texto de la entrada | Propuesta del agente; lectura cómoda. [research](research/glass-motion.md) §8.3 |
| `type.secondary` | `bodySmall` 12/16 sp, peso 400 | Texto secundario (fecha original) | Propuesta del agente; más pequeño que el texto. [research](research/glass-motion.md) §8.3 |
| `type.tag` | `labelMedium` 12/16 sp, peso 500, en mayúsculas | Chip de tag | Propuesta del agente; chip en mayúsculas. [research](research/glass-motion.md) §8.3 |
| `type.label` | `labelLarge` 14/20 sp, peso 500 | Botones y avisos | Propuesta del agente; etiquetas de control. [research](research/glass-motion.md) §8.3 |

## 6. Espaciado y forma [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Esquinas redondeadas en superficies, chips, filas, botones y hojas.
- Objetivos táctiles de al menos 48dp. Excepción: las celdas del calendario de «Fechas», cuadradas y tan anchas como permite el panel de navegación (unos 29 dp en vertical y unos 39 dp en horizontal, con el margen de 8 dp de la barra lateral flotante); la celda entera de un día resaltado es su área táctil (ADR-208). **El calendario del filtro por día comparte esta excepción** (celdas cuadradas de unos 29 a 41 dp según el ancho que tenga: la hoja del filtro o la barra lateral; la celda entera es su área táctil), y solo ese calendario (ADR-264, Q-5 a).
- Escala de espaciado y radios: tabla «Tokens de espaciado y radios» de abajo, salida de la investigación de §8.1. Es la misma escala en las dos pantallas; la interior gana espacio con los dos paneles.

**Tokens de espaciado y radios**

- **Estado del grupo:** Aprobado (ADR-104, 2026-12-02)

| Token | Valor | Se aplica a | Motivo y fuente |
|---|---|---|---|
| `space.xs` | 4 dp | Separaciones mínimas, entre icono y texto | Propuesta del agente; cuadrícula de 4 dp. [research](research/glass-motion.md) §8.2 |
| `space.sm` | 8 dp | Entre chips, relleno interno de controles pequeños | Propuesta del agente; cuadrícula de 4 dp. [research](research/glass-motion.md) §8.2 |
| `space.md` | 12 dp | Relleno de filas | Propuesta del agente; cuadrícula de 4 dp. [research](research/glass-motion.md) §8.2 |
| `space.lg` | 16 dp | Márgenes de pantalla y de hojas | Propuesta del agente; cuadrícula de 4 dp. [research](research/glass-motion.md) §8.2 |
| `space.xl` | 24 dp | Separación entre grupos | Propuesta del agente; cuadrícula de 4 dp. [research](research/glass-motion.md) §8.2 |
| `space.xxl` | 32 dp | Separación entre bloques grandes | Propuesta del agente; cuadrícula de 4 dp. [research](research/glass-motion.md) §8.2 |
| `radius.chip` | 8 dp | `TagChip` (las píldoras del panel de crear y editar usan `radius.pill`, ADR-239) | Elegido por el usuario frente a la píldora. [research](research/glass-motion.md) §7, §8.2 |
| `radius.row` | 12 dp | Filas (`TaskRow`, `NoteRow`) | Elegido por el usuario frente a 16 dp. [research](research/glass-motion.md) §7, §8.2 |
| `radius.surface` | 16 dp | Menú «Más» y demás menús, avisos | Elegido por el usuario frente a 20 dp. [research](research/glass-motion.md) §7, §8.2 |
| `radius.sheet` | 28 dp | Hojas | Elegido por el usuario frente a 24 dp. [research](research/glass-motion.md) §7, §8.2 |
| `radius.pill` | La mitad de la altura (o del ancho) del control | Cápsula de secciones, círculos de Filtros y Configuración y "+"; píldoras de tag, botones de acción y pie del panel de crear y editar (ADR-239) | Propuesta del agente; forma de píldora. [research](research/glass-motion.md) §8.2 |

## 7. Componentes [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
| Componente | Descripción | Usado en |
|---|---|---|
| `TaskRow` | **Círculo** de estado (tap = marcar) + texto (tap = editar) + chips de tag + fecha original debajo (salvo en las listas por día, donde la fecha es el encabezado, y en las notas de hoy, ADR-264). Indentación para hijos. Admite swipe. | [05](05-views.md), [06](06-task-actions.md) |
| `DoneTaskRow` | Variante atenuada (`textDim`) y tachada. | [05](05-views.md) |
| `MigratedIndicator` | El círculo se reemplaza por una **flecha hacia la derecha** (`→`, Material Symbols "arrow_forward") en `stateMigrated` (ADR-049). En las `[>]` de Migradas y en las filas de contexto de Pendientes (un padre `[>]` de un hijo pendiente); la `[>]` original ya no se muestra en Pendientes (D-06, ADR-264). | [05](05-views.md) |
| `CancelledIndicator` | Círculo con una raya horizontal (`stateCancelled`, ADR-165) y texto tachado. | [05](05-views.md) |
| `UnknownStateIcon` | Icono genérico (círculo con "?") en `stateUnknown`; admite las mismas acciones que el círculo de una pendiente. | [05](05-views.md) |
| `MalformedBadge` | Aviso "formato incorrecto" en `warning`, con acción **Corregir**. | [03](03-markdown-format.md), [05](05-views.md) |
| `NoteRow` | Texto de nota, sin círculo, con tags e hijas. | [05](05-views.md), [08](08-notes.md) |
| `TagChip` | Tag en MAYÚSCULAS con su color de `tagColors`. | [09](09-tags.md) |
| `TagFilterSheet` | Contenido del filtro de la lista, el día (`DayFilterBlock`, primero) y el booleano de tags: en un panel, un popover anclado que crece desde el círculo de Filtros ([18](18-morph-transitions.md) §3.4, fila 2); con dos paneles, sus opciones se despliegan en línea (`InlineFilter`). | [09](09-tags.md), [17](17-navigation.md) |
| `SectionHeader` | Encabezado de grupo en el modo agrupar por tag. | [09](09-tags.md) |
| `DayHeading` | **Encabezado de día** de Notas, Terminadas, Migradas y Canceladas (ADR-264): `type.label` (14 sp, peso 500) en `textSecondary`, con solo «Hoy» o «Ayer» en `textPrimary`; 16 dp arriba y 8 dp abajo, como `SectionHeader`; no se queda fijo; semántica de encabezado. **El día se oye solo desde el encabezado con TalkBack, ya no en cada entrada (C-3).** Lo dibuja `DayRows` con las secciones de `daySections` ([ADR-265](decisions.md)). | [05](05-views.md) §3.5 |
| `DayFilterBlock` | Bloque «Día» del filtro, el primero: rótulo «Día» con «Quitar día», los tres accesos (`DayChoiceChip`, chips neutros con relleno `selection` al estar elegidos y borde de 1 dp `overlay`), la fila «Otro día o rango» (con un icono de calendario sin marca) y el calendario (`DayRangeCalendar`); en la hoja y en el filtro en línea, y no en la vista de un día (ADR-264). Sus toques se deciden en `pickDay` (`DayRangePick`), y la barra lateral lo ofrece donde `ViewKey.offersDays` (ADR-265). | [09](09-tags.md) §3.3.1 |
| `DayRangeCalendar` | Calendario de mes del filtro por día: cualquier día se toca; los días con entradas llevan el círculo de acento de «Fechas»; hoy, un contorno de 1 dp; el rango, una banda `selection` con las puntas redondeadas. Comparte con `DatesCalendar` la excepción a los 48 dp (§6). | [09](09-tags.md) §3.3.1 |
| `AddButton` | Botón "+" de vidrio con acento, **separado** del riel. | [07](07-create-entries.md), [14](14-foldable-layout.md) |
| `SectionCapsule` | Cápsula de secciones de vidrio de la pantalla exterior, con Pendientes, Notas, Terminadas y «Más»; sustituye a `ActionRail`. | [17](17-navigation.md) |
| `LiquidPill` | Píldora de vidrio neutro que se desliza hasta la sección activa, compartida por la cápsula y la fila activa de «Pantallas» (y por el selector del tema, [15](15-settings.md) §4.1). | [17](17-navigation.md) |
| `GlassCircleButton` | Círculo de vidrio de Filtros y Configuración; el «+» usa la misma familia visual. | [17](17-navigation.md) |
| `MorePopover` | Menú emergente de «Más»: Migradas, Canceladas y el ritual; sustituye a `ScreensMenu`. | [17](17-navigation.md) |
| `InlineFilter` | «Filtros» en línea en el bloque de Tags de la barra lateral: despliega ahí mismo las opciones del filtro, con el día primero (ADR-264). | [17](17-navigation.md) |
| `NavPane` | Barra lateral de la pantalla interior: pantallas, tags, fechas (un calendario de mes, ADR-208) y archivos recientes (por nombre, ADR-209) sobre vidrio `glass.blur.sheet`, flotante, con el engrane en su encabezado y Filtros en línea ([17](17-navigation.md) §3.3); la fila seleccionada lleva el marcador de acento (ADR-203). | [14](14-foldable-layout.md), [17](17-navigation.md) |
| `DatesCalendar` (nombre propuesto) | Calendario de mes de «Fechas» (abre el día entero; no es el filtro por día, D-20): días atenuados, brillo de acento alrededor del número de los días con entradas, fondo `selection` en el día mostrado y flechas solo entre meses con entradas (ADR-208). | [14](14-foldable-layout.md), este spec |
| `FixAllConfirm` (nombre propuesto) | Confirmación de «Corregir todo»: la lista de cambios, «Corregir todo» y «Dejar como está» (ADR-210). | [03](03-markdown-format.md), [04](04-file-sync.md) |
| `SwipeBackground` | Fondo que se revela al deslizar: derecha = migrar (`stateMigrated`), izquierda = cancelar (`stateCancelled`). | [06](06-task-actions.md) |
| `EditSheet` | Panel de edición, que nace de la tarjeta con el morph ([18](18-morph-transitions.md) §3.3): texto, tags en una fila de píldoras, acciones en dos columnas (añadir hija, convertir), corregir y pie con **Borrar** y «Guardar cambios» (ADR-239, §7.2). | [06](06-task-actions.md), [08](08-notes.md) |
| `EntryComposer` | Panel «Crear», que nace del «+» con el morph: texto, `TagField` (escritura libre y fila de píldoras, ADR-239), selector segmentado Tarea / Nota y botón principal ([07](07-create-entries.md) §4.1, ADR-252). | [07](07-create-entries.md), [11](11-quick-entry.md) |
| `TagPill` | Píldora de tag del panel de crear y editar: asignada, disponible o «+ Crear» (§7.2). | [06](06-task-actions.md), [07](07-create-entries.md) |
| `ActionPill` | Botón de acción tonal, con icono a la izquierda; con variante de borrado y de acento para el pie (§7.2). | [06](06-task-actions.md), [07](07-create-entries.md) |
| `DeleteConfirm` | Confirmación de borrado, que nace de «Borrar» (ADR-241). | [06](06-task-actions.md), [08](08-notes.md) |
| `MorphHost` | El único mecanismo del morph: el origen se conecta con `Modifier.morphSource` y el destino es una `MorphSurface` (ADR-255). | [18](18-morph-transitions.md) §4.1 |
| `UndoSnackbar` | Aviso de vidrio con "Deshacer". | [06](06-task-actions.md) |
| `ContextMenu` | Menú de clic derecho (DeX). | [16](16-dex-keyboard.md) |
| `MigrationCard` | Tarjeta del ritual con migrar y cancelar. | [10](10-migration-ritual.md) |
| `ShowAllButton` | Botón "ver todas" al final del home (se oculta si no hay terminadas). | [05](05-views.md) |
| `Banner` | Aviso no bloqueante (conflicto con "Ver qué pasó", `.sync-conflict`, "Hay N problemas de formato"). | [04](04-file-sync.md), [03](03-markdown-format.md) |

Una fila con la fecha o el texto vacíos no dibuja esa línea ni pone texto de relleno (ADR-165).

### 7.1 Accesibilidad: títulos hablados y estados (ADR-180)
- Cada hoja, el menú de pantallas y el panel «Ver qué pasó» llevan un título hablado, que es su nombre visible: hoja de creación, «Agregar tarea» o «Agregar nota» (como su botón de confirmar); hoja de edición, «Guardar cambios» («Corregir» si la entrada está mal formada); hoja de correcciones, «Corregir»; confirmación de encabezado, «Corregir encabezado»; confirmación de «Corregir todo», «Corregir todo» (ADR-210); lista de formato, «Problemas de formato»; hoja del filtro, «Aplicar filtro»; selector de hora, «Guardar hora»; menú de pantallas, «Pantallas»; panel, «Ver qué pasó».
- Los velos de esas superficies son botones con la etiqueta «Cerrar».
- Las flechas del calendario de «Fechas» se leen «Mes anterior» y «Mes siguiente» (ADR-208); también las del calendario del filtro por día. El chip del día se lee «Filtro por día: Hoy» y las celdas del calendario, su fecha con sus estados ([09](09-tags.md) §3.3.1, ADR-264).
- Una fila de tarea lee su estado junto al texto con los nombres de [03](03-markdown-format.md) §3.2: Pendiente, Hecha, Migrada, Cancelada y Desconocido.

### 7.2 Panel de crear y editar (ADR-239)
- **Píldora de tag:** rellena con el color del tag, `radius.pill`, una línea. El texto, la «×» y el «+» van en oscuro o claro, lo que más contraste con el relleno que se ve. La disponible, algo más atenuada que la asignada.
- **Botón de acción:** píldora de unos **52 dp** de alto, totalmente redondeada, con relleno **tonal algo más claro que el panel** y el borde fino de vidrio (`glass.rim.*`, más intenso arriba). Icono a la izquierda y texto al lado. No lleva desenfoque propio: el panel ya es de vidrio. Como en la imagen de referencia, lleva además una **luz suave por dentro**, pegada al borde en la esquina de arriba a la izquierda y en la de abajo a la derecha, que se apaga hacia el centro, y la **sombra suave** `glass.shadow` por fuera, que no oscurece el relleno.
- **Pie:** «Borrar», píldora con fondo rojo o rosa tenue y translúcido a partir del rol `error`, icono de papelera y texto en rosa o rojo; «Guardar cambios», rellena de `accent` con `onAccent`, como hoy. «Borrar» lleva la luz (de su color) y la sombra del botón de acción donde es de vidrio, y solo la sombra donde su fondo es sólido; «Guardar cambios», solo la sombra. Un botón desactivado no lleva ninguna de las dos. Más espacio por encima que entre los demás grupos.
- **Valores** (ADR-242 (d), vistos por el usuario en el Fold el 2026-12-09): relleno del botón de acción, Surface1 con alfa 0,60 en el tema oscuro y blanco con alfa 0,60 en el claro; «Borrar», `error` con alfa 0,15 y borde `error` con alfa 0,35 en el oscuro, y `error` sólido con texto oscuro en el claro (§4.3); luz interior del color del borde, con 0,6 veces el alfa de arriba de ese borde (0,21) en lo más claro, en las dos esquinas opuestas y sin desenfoque (un degradado); píldora disponible, su color con alfa 0,70 sobre el panel; píldoras de 32 dp de alto visible; entre píldoras y entre filas de botones `space.sm` y `space.lg`; encima del pie, `space.xxl`.
- **Al pulsar** un botón de acción o del pie: `press.scale` (0,96) con `spring.press`. La petición decía «~0,95»: se reutiliza el token existente.
- **Reordenar la fila de tags:** con spring; con reducir movimiento, sin desplazamiento y con `motion.fade.reduced`.
- **Iconos** (lista, nota, flechas de intercambio y papelera): dibujados en el proyecto, sin dependencias nuevas.
- **Objetivo táctil** de 48 dp también en las píldoras, aunque se vean más bajas. TalkBack lee «Quitar» o «Añadir» y el nombre del tag.
- El título hablado de la hoja no cambia (§7.1); el de la confirmación de borrado es «Borrar».

## 8. Animaciones, transiciones y hápticos
Principio: **fluidas y elásticas** (springs), en el estilo de Liquid Glass.

| Momento | Animación | Háptico (ADR-069) |
|---|---|---|
| Marcar o desmarcar | Transición del círculo, tachado y atenuado; la fila se recoloca. | Sí (confirmación) |
| Swipe migrar o cancelar | El fondo se revela con el arrastre; al pasar el umbral, cambio visual claro; al soltar, la fila sale y las demás se recolocan. | Sí, al pasar el umbral |
| Migrar (confirmado) | Salida de la fila más aparición de la copia. | Sí |
| Entrada nueva | La fila entra en su posición. | — |
| Todo lo que se abre: hojas, paneles, menús y popovers | Morph desde el elemento que lo abrió y de vuelta a él ([18](18-morph-transitions.md), ADR-235). | — |
| Riel al hacer scroll | Se oculta y reaparece con un spring **bouncy**. | — |
| Navegar entre pantallas | Entre secciones, deslizamiento vertical ([17](17-navigation.md) §4.3). Las que se abren desde un control, morph ([18](18-morph-transitions.md) §3.4). Las demás, fundido (ADR-231). | — |
| Abrir o cerrar el plegable | Cambio de layout sin saltos. | — |
| Recarga por cambio externo | Inserciones, eliminaciones y movimientos animados, sin parpadeo. | — |
| Ritual: siguiente tarjeta | Transición de tarjeta. | Sí, al decidir |
| Resaltar una tarea (abierta desde el widget) | Scroll hasta la tarea (solo si no está entera a la vista; queda 60 dp bajo el borde de arriba de la lista) y un destello: el fondo pasa a `selection` en `motion.fade`, se mantiene **600 ms** y vuelve en `motion.fade`, una sola vez (ADR-262). | — |
| Deshacer | La fila vuelve a su sitio. | — |

- Se respeta la preferencia del sistema de reducir animaciones.
- Con reducir movimiento, los springs pasan a `spring.reduced` (amortiguamiento crítico y más cortos) y la escala o el desplazamiento se cambian por un fundido `motion.fade.reduced` donde el movimiento no hace falta.
- Al tocar una superficie de vidrio: escala `press.scale` con `spring.press` y brillo `press.brighten` en el borde y el tinte. En el riel, el botón pulsado escala y el riel entero aumenta su brillo (ADR-168).
- Del swipe, solo migrar reproduce un háptico de confirmación (`haptic.migrate`); des-migrar, cancelar, des-cancelar y las acciones de TalkBack no vibran (ADR-164).
- En la fase 4, el aviso, el banner y el panel «Ver qué pasó» aparecen y desaparecen sin la animación de la tabla, y las hojas usan los valores de movimiento y geometría de ADR-173; es provisional y la fase de pulido visual lo revisa contra esta tabla y §11 (ADR-178). Para las hojas y el panel «Ver qué pasó» lo sustituye [18](18-morph-transitions.md) (ADR-235).

**Tokens de springs y movimiento**

- **Estado del grupo:** Aprobado (ADR-106, 2026-12-02; `press.scale.control` en ADR-229, 2026-12-08; `spring.morph.open` y `spring.morph.close` en ADR-236, 2026-12-09)

| Token | Valor | Se aplica a | Motivo y fuente |
|---|---|---|---|
| `spring.smooth` | ζ 1,00 · rigidez 157,9 (iOS 0,50 s, bounce 0,00) | Transiciones de pantalla y de menú | Propuesta del agente: preset `.smooth` de Apple, sin rebase. [research](research/glass-motion.md) §4.2 |
| `spring.snappy` | ζ 0,85 · rigidez 157,9 (iOS 0,50 s, bounce 0,15) | Píldora y deslizamiento de la lista al cambiar de sección ([17](17-navigation.md) §4.3, ADR-227); desplegar y plegar «Filtros» en línea (ADR-236) | Propuesta del agente: preset `.snappy` de Apple; el usuario lo asignó a la píldora el 2026-12-08 (ADR-229). [research](research/glass-motion.md) §4.2 |
| `spring.bouncy` | ζ 0,70 · rigidez 157,9 (iOS 0,50 s, bounce 0,30) | Riel y "+" al ocultarse y reaparecer; recolocación de filas (las hojas y los menús pasan a `spring.morph.*`, ADR-236) | Elegido por el usuario para el riel y las hojas; para recolocar filas eligió ζ 0,75 y rigidez 246,7, que ningún token tiene; el usuario aprobó (ADR-106) mantener esa recolocación en este token. [research](research/glass-motion.md) §4.3, §7 |
| `spring.morph.open` | ζ 0,80 · rigidez 247 (unos 400 ms, rebote ligero) | Abrir con el morph ([18](18-morph-transitions.md) §4.3) | Elegido por el usuario el 2026-12-09 (ADR-236). |
| `spring.morph.close` | ζ 1,00 · rigidez 504 (unos 280 ms, sin rebote) | Cerrar con el morph ([18](18-morph-transitions.md) §4.3) | Elegido por el usuario el 2026-12-09 (ADR-236). |
| `spring.press` | ζ 0,90 · rigidez 987,0 (iOS 0,20 s, bounce 0,10) | Respuesta al pulsar | Elegido por el usuario; spring corto y rápido. [research](research/glass-motion.md) §4.8, §7 |
| `spring.reduced` | ζ 1,00 · rigidez 322,3 (iOS 0,35 s, bounce 0,00) | Todos los springs con movimiento reducido | Elegido por el usuario; críticamente amortiguado y más corto. [research](research/glass-motion.md) §4.6, §7 |
| `motion.fade` | 180 ms | Fundidos de opacidad | Propuesta del agente; rango de 150 a 200 ms. [research](research/glass-motion.md) §4.7 |
| `motion.fade.reduced` | 150 ms | Fundido cruzado con movimiento reducido | Propuesta del agente; sustituye escalas y desplazamientos. [research](research/glass-motion.md) §4.6, §4.7 |
| `motion.overscroll` | Banda elástica de iOS (`OverscrollEffect` propio, c 0,55) | Listas con scroll | Elegido por el usuario frente al estiramiento de Android; exige un `OverscrollEffect` propio. [research](research/glass-motion.md) §4.5, §7 |
| `press.scale` | 0,96 | Botones de vidrio | Elegido por el usuario entre 0,94, 0,96 y 0,97. [research](research/glass-motion.md) §4.8, §7 |
| `press.scale.control` | 0,92 | Solo los controles de navegación de [17](17-navigation.md): segmentos de la cápsula, círculos de Filtros y Configuración, «+», opciones de «Más» y, si llevan pulsación, las filas de la barra lateral | Elegido por el usuario el 2026-12-08 (ADR-229); el resto de la app sigue con `press.scale`. |
| `press.brighten` | +0,10 de alfa | Borde y tinte de los botones de vidrio | Elegido por el usuario frente a +0,06. [research](research/glass-motion.md) §4.8, §7 |

Valores propios del morph ([18](18-morph-transitions.md)): la **escala corta** del «fundido y escala corta» es **0,92**, y el velo detrás de lo que se abre es negro con alfa 0,32, **sin desenfoque**. Elegidos por el usuario en el Z Fold el 2026-12-09 (ADR-238).

Springs por momento:

| Momento | Token | Con reducir movimiento |
|---|---|---|
| Riel al hacer scroll | `spring.bouncy` | `spring.reduced` |
| Todo lo que se abre, morph desde su origen ([18](18-morph-transitions.md)) | `spring.morph.open` al abrir y `spring.morph.close` al cerrar | `motion.fade.reduced` |
| Marcar o desmarcar | `spring.bouncy` | `spring.reduced` |
| Swipe migrar o cancelar | `spring.bouncy` (al soltar; el arrastre sigue al dedo) | `spring.reduced` |
| Migrar (confirmado) | `spring.bouncy` | `spring.reduced` |
| Entrada nueva | `spring.bouncy` | `spring.reduced` |
| Recarga por cambio externo | `spring.bouncy` | `spring.reduced` |
| Deshacer (la fila vuelve a su sitio) | `spring.bouncy` | `spring.reduced` |
| Navegar entre pantallas | `spring.snappy` entre secciones ([17](17-navigation.md) §4.3); el morph de pantalla completa, `spring.morph.*`; los demás, `motion.fade` | `motion.fade.reduced` |
| Abrir o cerrar el plegable | `spring.smooth` (propuesta del agente) | `spring.reduced` |
| Ritual: siguiente tarjeta | `spring.smooth` (propuesta del agente) | `spring.reduced` |
| Resaltar una tarea (abierta desde el widget) | `motion.fade` | `motion.fade.reduced` |

**Tokens de hápticos**

- **Estado del grupo:** Aprobado (ADR-107, 2026-12-02)

| Token | Valor (API 34+) | Alternativa en API 31 a 33 | Momento (ADR-069) | Motivo y fuente |
|---|---|---|---|---|
| `haptic.check` | `KEYBOARD_TAP` | La misma (API 8) | Marcar | Elegida por el usuario entre cinco constantes. [research](research/glass-motion.md) §5.4, §7 |
| `haptic.swipeThreshold` | `GESTURE_THRESHOLD_ACTIVATE` | `CONTEXT_CLICK` | Umbral del swipe | Elegida por el usuario; semántica exacta de "umbral alcanzado". [research](research/glass-motion.md) §5.1, §7 |
| `haptic.migrate` | `CONTEXT_CLICK` | La misma (API 23) | Migrar (confirmado) | Elegida por el usuario frente a `CONFIRM` y `GESTURE_END`. [research](research/glass-motion.md) §5.4, §7 |
| `haptic.ritualDecision` | `SEGMENT_TICK` | `CONTEXT_CLICK` | Decisión del ritual | Elegida por el usuario; ligera porque se repite de tarjeta en tarjeta. [research](research/glass-motion.md) §5.4, §7 |

### 8.1 Investigación obligatoria (ADR-068)
**Al comenzar el proyecto** (fase 0 del [roadmap](roadmap.md), ADR-098) hay que hacer una **investigación a fondo** y documentarla en `.spec/research/glass-motion.md` sobre:
1. **Comportamiento de Liquid Glass:** refracción y lente, brillos especulares, cómo se transforman los controles al pasar de uno a otro, adaptación al contenido de fondo, interacción al tocar.
2. **Frosted glass en Compose:** Haze frente a `RenderEffect`, rendimiento en el Z Fold (ambas pantallas), radios de blur, tinte, ruido, bordes y comportamiento sobre listas en scroll.
3. **Movimiento:** parámetros de los springs de iOS (response y damping) y su equivalencia en Compose (`spring(dampingRatio, stiffness)`), overscroll elástico de Android y duraciones de las transiciones.
4. **Hápticos:** constantes de Android (`HapticFeedbackConstants`) adecuadas para cada momento de la tabla y sus alternativas según la versión de API.
5. **Tokens resultantes:** espaciado, radios, escala tipográfica, opacidades y springs, que se escriben en este spec (§3.1, §5, §6, §8) para que el usuario los apruebe.

## 9. Estados vacío, carga y error [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
| Estado | Cuándo | Contenido mínimo |
|---|---|---|
| Primer uso | Sin permiso o sin archivo | Explicación y botón para conceder o elegir ([04](04-file-sync.md)). |
| Carga | Leyendo o parseando | Indicador discreto; se mantiene la versión anterior si la hay. |
| Vacío | Pantalla sin entradas | Mensaje propio de cada pantalla; en Pendientes, acceso al "+". |
| Vacío por filtro | El filtro (de día, de tags o de los dos) no tiene resultados | Mensaje y acción para quitar el filtro. **Una sección de día nunca está vacía**: un día sin entradas en la lista no tiene encabezado (ADR-264). |
| Sin permiso | Permiso revocado | Botón para concederlo. |
| Archivo no encontrado | Movido o borrado | Elegir otro o un reciente. |
| Error de lectura o escritura | Fallo de E/S | Mensaje y reintento. |
| Solo lectura | Archivo no UTF-8 | Mensaje permanente; acciones de escritura desactivadas. |
| Conflicto al escribir | Acción descartada | `Banner` no bloqueante ([04](04-file-sync.md) §3.5). |
| `.sync-conflict` detectado | Existe un archivo de conflicto | `Banner` con el nombre ([04](04-file-sync.md) §3.8). |
| Formato incorrecto | Hay entradas o headings mal formados | `MalformedBadge` en la fila o `Banner` de problemas ([03](03-markdown-format.md) §3.9). |

- **Pendientes con solo notas de hoy:** sin tareas pendientes pero con notas de hoy, el mensaje de vacío de Pendientes («No tienes tareas pendientes» / «Toca + para agregar una.») se ve encima del bloque «Notas de hoy»; con un filtro que oculta todas las tareas pendientes, «Ninguna tarea cumple el filtro» con «Quitar filtro» (Q-1, P-14, ADR-264; [05](05-views.md) §3.1.1).
- **Carga:** el indicador sale solo en la primera lectura; una recarga posterior conserva las filas sin indicador y sin parpadeo (§8; ADR-171).
- **Solo lectura:** la lista vacía no lleva texto de vacío, solo el título (ADR-177, precisa ADR-148). El riel se conserva y qué ofrece cada parte del shell está en [14](14-foldable-layout.md) §6.
- **Tarjetas de estado:** los botones de cada tarjeta, el aviso de una selección rechazada y el tamaño de la tarjeta están en ADR-177; el detalle de primer uso y de los estados de acceso, en [04](04-file-sync.md) §3.1.

## 10. Comportamiento en el plegable (resumen visual)
Detalle en [14-foldable-layout.md](14-foldable-layout.md). La navegación la define [17-navigation.md](17-navigation.md) (fase 5.1, **Implementado** el 2026-12-12, ADR-222 a ADR-229 y ADR-250).
- **Exterior:** lista a pantalla completa, sin barra inferior; arriba, en el lado de la mano, los círculos de Configuración y Filtros, a la altura del título; abajo, la cápsula de secciones y, debajo, el «+». Se ocultan al hacer scroll. Modo zurdo a la izquierda ([17](17-navigation.md) §3.2, ADR-250).
- **Interior:** dos paneles; a la izquierda, la barra lateral de vidrio flotante, con el engrane, «Pantallas» con la píldora y Filtros en línea; el «+» en el de contenido ([17](17-navigation.md) §3.3).
- **Transición** sin saltos entre ambas.
- **DeX:** hover, foco en `focus` (Lavender) y menú contextual ([16](16-dex-keyboard.md)).

## 11. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- [ ] Blur real en la app detrás de `GlassBackend` intercambiable (Haze o nativo); fondo sólido en el widget (ADR-258).
- [ ] Temas claro, oscuro y automático, elegibles en configuración; acento configurable (Mauve por defecto).
- [ ] Roles de color según la tabla de §4.2.
- [ ] Tipografía del sistema.
- [x] La fecha original, donde se muestra (Pendientes, terminadas recientes y modo agrupar por tag), va en Subtext0 y más pequeña; las terminadas recientes en Overlay1 y tachadas; en Notas, Terminadas, Migradas y Canceladas el día va en el encabezado (ADR-264).
- [ ] Las migradas muestran la flecha (en Migradas y como fila de contexto en Pendientes); las desconocidas, el icono genérico.
- [x] Sin barra inferior; "+" y riel flotantes en la zona del pulgar, que se ocultan al hacer scroll con spring bouncy.
- [ ] Objetivos táctiles de al menos 48dp, salvo las celdas del calendario de «Fechas» (ADR-208) y las del calendario del filtro por día (ADR-264, Q-5 a).
- [ ] Animaciones y hápticos de la tabla de §8; se respeta la preferencia de reducir movimiento.
- [x] El panel de crear y editar sigue §7.2 en los dos temas: píldoras legibles, botones de acción tonales y pie con «Borrar» y «Guardar cambios» (ADR-239). (`ActionPillTest` y `TagRowTest`, `theValuesTheUserChoseOnTheFold`; visto en el Fold en la revisión del plan 05.1-32, 2026-12-09.)
- [x] Existe `.spec/research/glass-motion.md` y sus tokens están aprobados.
- [ ] Existen todos los estados de §9.
- [x] La app tiene su propio icono (§4.4), entero con cualquier forma, y su versión de un solo color (ADR-266). (`AppIconTest`)
- [x] El encabezado de día (`DayHeading`) tiene el aspecto y los tamaños de §7, y el círculo de acento marca los días con entradas de los dos calendarios (ADR-264; fase 06.1).

## 12. Preguntas abiertas
- Ninguna por ahora.

### Resueltas
- **Valores del panel de crear y editar (§7.2)** (ADR-242, 2026-12-09): el usuario vio en el Fold los valores de ADR-242 (d) y respondió «esta bien y continua»; quedan como se propusieron.
- **«Borrar» en el tema claro** (ADR-242, 2026-12-09): fondo `error` sólido con texto e icono oscuros; en el oscuro, como la petición. Aprobado en la misma revisión.

## 13. Estado
- **Estado:** Aprobado (tokens de vidrio, espaciado y radios, tipografía, springs y movimiento y hápticos aprobados en ADR-103 a ADR-107; `glass.shadow` y `press.scale.control` en ADR-229; el valor de `glass.shadow` en ADR-253; la espera de 600 ms del resaltado desde el widget en ADR-262; la pantalla de arranque en ADR-263; el icono de la app en ADR-266, implementado el 2026-12-16); los cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16, con sus nombres de código y lo visto en el Fold en ADR-265 (§4.2, §6, §7, §9 y §11); queda sin marcar el criterio de §11 de los objetivos de 48 dp (vale para toda la app; de la fase 06.1 está probado que los controles del filtro por día miden al menos 48 dp, `DayFilterUiTest.everyControlOfTheDayFilterButTheCellsOfItsCalendarIsATargetOf48Dp`, pero ninguna prueba recorre el resto de la app)
- **Última actualización:** 2026-12-16
