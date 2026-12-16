# Glosario

Términos del dominio y su nombre en el código. Los nombres de código son **propuestas** de convención (inglés, Kotlin) y se pueden cambiar al implementar, registrándolo en [decisions.md](decisions.md).

Los nombres de la fase 4 que difieren de las propuestas están en la columna «Nombre en código» y se registran en [ADR-179](decisions.md#adr-179--nombres-de-código-de-la-fase-4) («Nombres de código de la fase 4»). Los de la fase 5.1 se registran en ADR-255 («Nombres de código de la fase 5.1»).

| Término (dominio) | Definición | Nombre en código |
|---|---|---|
| **BuJo** (Bullet Journal) | Método de diario con viñetas: tareas, notas y migración diaria. El archivo markdown del usuario sigue este método. | `bujo` (prefijo o paquete), p. ej. `BujoFile` |
| **Archivo / archivo activo** | El único `.md` seleccionado que la app lee y escribe. Es la fuente de verdad. | `JournalFile`, `activeFilePath` |
| **Línea** | Unidad mínima del archivo. El archivo se trata como lista de líneas. | `Line`, `lines: List<String>` |
| **Entrada** | Una tarea o una nota. | `Entry` (sealed: `Task`, `Note`) |
| **Tarea** | Línea `- [c] texto` con checkbox. | `Task` |
| **Hijo / subtarea / subnota** | Entrada (tarea o nota) indentada bajo la entrada anterior con menor indentación. Desde la app se crea un solo nivel. | `Entry.parent`, `Entry.children`, `depth` |
| **Unidad de indentación** | Un tab o 4 espacios por nivel. | `IndentUnit` |
| **Formato incorrecto** | Entrada con indentación no válida o heading de fecha inválido; se muestra con aviso y acción corregir; «Corregir todo» corrige todos los que tienen corrección (ADR-210). | `MalformedEntry`, `MalformedDayHeading`; las correcciones son `FixEdits` (`fixDayHeading`, `hoistMalformedEntry`, `makeChildOfPrevious` y `fixAll`, ADR-213) |
| **Nota** | Línea `- texto` sin checkbox. No es interactiva como tarea. | `Note` |
| **Estado** | Carácter dentro de `[ ]`. | `TaskState` (enum) |
| Pendiente | `[ ]`: por hacer. | `TaskState.PENDING` |
| Hecha / terminada | `[x]`: completada. | `TaskState.DONE` |
| Migrada / forward | `[>]`: movida a otro día. Al migrar, la original (y sus subtareas pendientes) queda `[>]` y se crea una copia `[ ]` bajo mañana. | `TaskState.MIGRATED` |
| Cancelada | `[-]` o `[/]`: ya no se hará (la app escribe `-`). | `TaskState.CANCELLED` |
| Desconocido | Cualquier otro carácter (`[X]`, `[?]`…): icono genérico; admite las acciones de una pendiente. | `TaskState.UNKNOWN` |
| Agendada | **Fuera de alcance** (ADR-029). | — |
| **Migrar** | Acción BuJo: llevar una tarea pendiente a mañana: la original queda `[>]` y su copia va bajo mañana (ADR-041). | `migrate()` |
| **Ritual de migración** | Pantalla que recorre todas las pendientes de primer nivel anteriores a hoy, de la más reciente a la más antigua, para migrar, cancelar o marcar como hecha cada una (sin saltar); se puede salir a medias y, al completarla, el menú muestra «✓ hecho hoy» (ADR-093). | `RitualScreen`, `RitualViewModel` |
| **Tag / etiqueta** | Uno o varios prefijos `$NOMBRE: ` al inicio del texto (`A–Z`, dígitos y `_`), siempre en MAYÚSCULAS. Tags efectivos de una hija = los suyos ∪ los del padre. | `Tag`, `Entry.tags`, `Entry.effectiveTags` |
| **Filtro booleano** | Condición de tags combinados (Y/O/NO) que filtra las listas. No se guarda. | `TagFilter` |
| **Filtro por día** | Parte del filtro de una lista que la recorta por día: «Hoy», «Ayer», «Últimos 7 días» o un día o rango del calendario. Se combina con el filtro de tags, es propio de cada pantalla y no se guarda (ADR-264, cambios de la fase 06.1, implementados el 2026-12-16). | `DayFilter` (`Today`, `Yesterday`, `LastSevenDays` y `Range`; `applyDayFilter`; se guarda en `ScreenView.days`; el bloque de UI es `DayFilterBlock`, el calendario `DayRangeCalendar` y las reglas de toque `pickDay` en `DayRangePick`; el filtro de tags sigue siendo `TagFilter`; ADR-265) |
| **Fecha destino** | Fecha bajo la que se inserta: hoy al crear; mañana al migrar. | `targetDate` |
| **Copia de migración** | Primera tarea de primer nivel con el mismo texto que una `[>]`, en un día posterior o en el mismo día después de la original (ADR-123, [03](03-markdown-format.md) §3.9.1). | `findMigrationCopy()` |
| **Heading de año** | Línea `# AAAA` (p. ej. `# 2026`). | `YearHeading` |
| **Heading de día** | Línea `## DD.Mmm.Ddd` (p. ej. `## 30.Nov.Lun`). | `DayHeading` |
| **Sección de día** | Líneas entre un heading de día y el siguiente heading. | `DaySection` |
| **Fecha original** | Fecha del heading de día bajo el que está una entrada. | `Entry.date` |
| **Encabezado de día** | Encabezado de la lista de Notas, Terminadas, Migradas y Canceladas con la fecha de cada día («Hoy · 15.Dic.Mar», «Ayer · 14.Dic.Lun», «13.Dic.Dom»); no es el heading `## DD.Mmm.Ddd` del archivo, aunque lo lee. ADR-264, cambios de la fase 06.1, implementados el 2026-12-16. | `DayHeading` (el componente de UI; las secciones salen de `daySections` y el rótulo de `dayHeadingLabel`, en `DaySections`; el usuario aprobó el nombre el 2026-12-15, ADR-264 (c); ADR-265. El mismo nombre es el tipo de línea de `core` de la fila «Heading de día»: no chocan porque están en paquetes distintos) |
| `==SECCION==` | Marcador antiguo de sección (p. ej. `==PSICOLOGA==`). Ya no se usa: no se muestra, pero se preserva. | `LegacySectionLine` *(o línea opaca)* |
| **Línea opaca** | Cualquier línea que no es tarea, nota ni heading válido. Se preserva tal cual. | `OpaqueLine` |
| **Ida y vuelta** (round-trip) | Leer y escribir sin cambios produce un archivo idéntico byte a byte. | test `roundTrip_*` |
| **Escritura atómica** | Escribir en un archivo temporal y renombrarlo sobre el original. | `AtomicWriter` |
| **Cambio externo** | Modificación del archivo hecha fuera de la app (nvim vía Syncthing). | `ExternalChange`, `FileWatcher` |
| **Pendientes (home)** | Pantalla principal con las tareas no terminadas. | `Screen.Home` (`Screen.Entries(ListScreen.PENDIENTES)`, dibujada por `EntriesScreen`) |
| **Cápsula de secciones** | Cápsula vertical de vidrio de la pantalla exterior, abajo en el lado de la mano, con Pendientes, Notas, Terminadas y «Más»; se oculta al hacer scroll. Sustituye al riel de acciones ([17](17-navigation.md), ADR-255). | `SectionCapsule` |
| **Píldora** | Píldora de vidrio neutro que se desliza hasta la sección activa, en la cápsula y en la fila activa de «Pantallas» de la barra lateral. | `LiquidPill` (posición: `SectionIndicatorState`) |
| **Menú «Más»** | Menú emergente que nace del segmento «Más» de la cápsula, con Migradas, Canceladas y el ritual. Sustituye al menú de pantallas. | `MorePopover` |
| **Círculos de vidrio** | Botones redondos de Filtros y Configuración, arriba en el lado de la mano y a la altura del título; el «+» es de la misma familia. | `GlassCircleButton` |
| **Deshacer** | Revertir la última acción con el aviso "Deshacer". | `undo()`, `UndoSnackbar` |
| **Archivos recientes** | Lista de archivos usados para alternar rápido; cada uno se muestra por su nombre de archivo, con su carpeta si otro reciente se llama igual (ADR-209). | `recentFiles`; la etiqueta mostrada sale de `recentLabels` (ADR-213) |
| **Archivo temporal** | `.<nombre>.dotmark-tmp`, usado para la escritura atómica. | `AtomicWriter` |
| **GlassBackend** | Abstracción del blur (Haze o nativo). | `GlassBackend` |
| **Botón agregar** | Botón "+" separado de la cápsula de secciones. | `AddButton` |
| **Pantalla exterior** | Pantalla de cubierta del Z Fold, con el teléfono cerrado ("modo pasaporte"). | `Shell` |
| **Pantalla interior** | Pantalla grande con el teléfono abierto: dos paneles. | `AdaptiveRoot` con `PaneLayout.TWO` (ADR-213, «Nombres de código de la fase 5») |
| **Modo zurdo** | Opción que pone el riel y el "+" del lado izquierdo. | `leftHanded`; el lado del pulgar derivado es `ThumbSide` (ADR-213) |
| **Frosted glass** | Superficie translúcida con blur, inspirada en Liquid Glass pero esmerilada. | `GlassSurface` |
| **Quick Settings tile** | Botón del panel de ajustes rápidos para agregar tarea. | `AddTaskTileService` |
| **Compartir (share target)** | Opción en "Compartir" de otras apps que crea una tarea. | `ShareReceiverActivity` |
| **Widget** | Widget de pantalla de inicio (Glance), de 2x2 como mínimo y redimensionable (ADR-061). | `TasksWidget` |
| **Fixture** | Copia del archivo real del usuario para tests (no versionada) y archivos sintéticos. | `core/src/test/resources/fixtures/` (`private/` en `.gitignore`) |
