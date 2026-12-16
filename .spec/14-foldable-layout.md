# 14 — Layout para plegable (pantalla exterior e interior) y navegación

> **Sustituido en parte por [17-navigation.md](17-navigation.md)** (fase 5.1, **Implementado** el 2026-12-12, ADR-222 a ADR-229 y ADR-250): la navegación (la cápsula de secciones, los círculos, el menú «Más» y la barra lateral) la define 17; el riel y el menú de pantallas ya no existen. Lo que se abre nace de su origen ([18](18-morph-transitions.md)). El resto de este spec sigue rigiendo.

## 1. Propósito
Adaptar la app al Galaxy Z Fold, un plegable tipo pasaporte: en la pantalla exterior estrecha todo debe quedar al alcance del pulgar sin perder espacio; en la pantalla interior se aprovecha el ancho con dos paneles. Al abrir o cerrar el teléfono, la transición debe ser continua. Este spec también define cómo se navega entre pantallas.

## 2. Alcance
### Incluye
- Detección del layout por tamaño de ventana con WindowManager (`WindowSizeClass`, ADR-003).
- Pantalla exterior: botón "+"; la cápsula de secciones y los círculos de Filtros y Configuración, en [17](17-navigation.md) §3.2.
- Navegación entre pantallas: [17](17-navigation.md) (sustituye el menú de pantallas de ADR-050).
- Pantalla interior: dos paneles.
- **Continuidad** de posición y selección al abrir o cerrar.
- **Ocultar los controles al hacer scroll** (ADR-065, [17](17-navigation.md) §3.4).
- **Modo zurdo**.

### No incluye
- **Modo tabletop** (ADR-025).
- DeX y teclado: [16](16-dex-keyboard.md).
- Estilos visuales: [01-design.md](01-design.md).

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Pantalla exterior (cerrado, "modo pasaporte")
- Lista a **pantalla completa**, **sin barra inferior**.
- Los controles flotan en el lado de la mano, a la derecha en modo diestro ([17](17-navigation.md) §3.2):
  - Arriba del todo, a la altura del título, los círculos de **Configuración** ([15](15-settings.md); el cambio de archivo está aquí) y **Filtros** ([09](09-tags.md)) (ADR-250).
  - En la mitad inferior, la **cápsula de secciones** (Pendientes, Notas, Terminadas y «Más») y, debajo, el botón **"+"** (agregar), separado de ella.

### 3.2 Navegación entre pantallas (sustituye el menú de pantallas de ADR-050)
- En un panel, la cápsula cambia entre Pendientes, Notas y Terminadas con un toque o un arrastre; «Más» abre un menú emergente de vidrio, nacido de su segmento, con Migradas, Canceladas y Ritual de migración ([17](17-navigation.md) §3.2, [18](18-morph-transitions.md)).
- En dos paneles, las filas de «Pantallas» de la barra lateral (Pendientes, Terminadas, Migradas, Canceladas, Notas y Ritual de migración) cambian la sección ([17](17-navigation.md) §3.3).
- El menú de pantallas (`ScreensMenu`) y el riel (`ActionRail`) ya no existen ([17](17-navigation.md) §3.1).

### 3.3 Ocultar los controles al hacer scroll (ADR-065)
- En la pantalla exterior, al hacer scroll hacia abajo en una lista, la cápsula, los círculos, el "+" y, si está abierto, el menú «Más» **se ocultan** con una animación elástica (bouncy, tipo spring de Android), con la estética de vidrio. **Reaparecen** al hacer scroll hacia arriba **y** cuando el scroll se detiene (ADR-091); no se quedan ocultos tras un tiempo sin actividad (ADR-166). En la pantalla interior el «+» se oculta y reaparece con la lista de contenido y la barra lateral nunca se oculta ([17](17-navigation.md) §3.4).
- El margen inferior de la lista forma parte del contenido desplazable (ADR-170), así que una lista corta puede necesitar scroll solo por ese margen; entonces los controles se ocultan al desplazarse hacia abajo como en cualquier lista (ADR-171).

### 3.4 Pantalla interior (abierto) [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- **Dos paneles:**
  - **Izquierda** (navegación, ADR-064):
    1. **Pantallas** (las cinco listas y el ritual; sus filas cambian la sección y la activa lleva la píldora, [17](17-navigation.md) §3.3).
    2. **Tags** (tocar uno aplica el filtro de ese tag; [09](09-tags.md)).
       - Tocar un tag reemplaza la **parte de tags** del filtro de la pantalla mostrada en el panel derecho por «incluye ese tag»; tocar el único tag incluido quita solo los tags (ADR-185, ADR-186). **El filtro por día de esa lista se conserva** (D-21, ADR-264). Desde el ritual o la configuración abre Pendientes filtrado (ADR-187), conservando su filtro por día. Un solo filtro compartido por todos los días de la vista de un día (ADR-198); si el tag puesto desde el panel desaparece, se vuelve a Pendientes sin filtro de tags (ADR-199).
       - **«Filtros»** (que se despliega en línea en este bloque, [17](17-navigation.md) §3.3) tiene también la **parte del día**: «Hoy», «Ayer», «Últimos 7 días» y un calendario para un día o un rango ([09](09-tags.md) §3.3.1; D-04). Cada elección se aplica al momento (ADR-224). No es «Fechas»: en una vista de un día abierta, «Filtros» ofrece solo tags (D-20).
    3. **Fechas** (días con entradas; tocar uno muestra solo las entradas de ese día).
       - Un solo calendario de mes, atenuado: el número de cada día con al menos una entrada válida (los días futuros de migración incluidos) va rodeado de un círculo del color de acento con un brillo suave. Las flechas llevan al mes anterior o al siguiente que tenga entradas y saltan los meses vacíos; abre en el mes del día mostrado o, si no hay un día mostrado, en el mes más reciente con entradas; el encabezado es la etiqueta del mes, por ejemplo «Diciembre 2026». Solo se pueden tocar los días resaltados (ADR-208; el calendario del filtro por día, en cambio, deja tocar cualquier día, C-2). **«Fechas» abre el día entero y no es el filtro por día** (D-20): son dos cosas, y el día abierto no se combina con el filtro por día.
       - Tocar un día abre la vista de un día en el panel derecho: sus entradas válidas en el orden del archivo, totalmente interactivas; el «+» sigue creando bajo hoy (ADR-181, ADR-182). No lista entradas mal formadas (ADR-200). Se sale con atrás o tocando otro elemento del panel (ADR-184).
    4. **Archivos recientes** (tocar uno cambia el archivo activo; [04](04-file-sync.md) §3.2).
       - Como en la configuración: el activo marcado, el no disponible atenuado con «Quitar» y sin mensaje; tocar uno disponible cambia el archivo sin confirmación (ADR-196).
       - Cada reciente muestra el nombre del archivo, con su carpeta cuando otro reciente listado tiene el mismo nombre (ADR-209).
  - **Derecha:** el contenido de lo seleccionado.
    - La configuración y el ritual se abren aquí, con el panel izquierdo visible y utilizable; tocar el panel durante el ritual equivale a «Salir» (ADR-193).
    - Las hojas se abren sobre este panel, a su ancho (ADR-194), naciendo de su origen ([18](18-morph-transitions.md)).
- **Proporción fija** de los paneles: izquierdo **1/3** y derecho **2/3** del ancho; no se redimensionan (ADR-091).
- **Regla de dos paneles:** dos paneles cuando el ancho y el alto de la ventana son ambos de al menos 600 dp, leídos con WindowManager; si no, el layout de un panel (ADR-195, que enmienda ADR-003).
- El panel izquierdo solo se muestra con el archivo cargado, recargando o en solo lectura (ADR-201), y está inerte mientras haya una hoja o «Ver qué pasó» abiertos (ADR-204; el menú ya no existe, [17](17-navigation.md) §3.3).
- La entrada "Ritual de migración" muestra "✓ hecho hoy" cuando corresponde ([10](10-migration-ritual.md)).
- En lugar del riel, el panel de navegación es una **barra lateral** de vidrio flotante, con un margen alrededor y esquinas redondeadas: el engrane de Configuración va en su encabezado, a la derecha del título «Pantallas», y Filtros se despliega en línea en el bloque de Tags; nada flota encima de ella. El «+» se queda abajo en el panel de contenido, del lado del pulgar ([17](17-navigation.md) §3.3, ADR-211).

### 3.5 Continuidad al abrir o cerrar [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- Se **mantienen** la pantalla actual, la posición de scroll, la selección, el filtro activo (tags y día; el filtro por día se conserva al plegar y desplegar, D-16) y las hojas abiertas, para que el cambio sea lo más seamless posible. Un toque pendiente del calendario del filtro por día no se conserva.
- Al cerrar: se vuelve al layout de un panel con el contenido que estaba en el panel derecho.
  - Una hoja abierta conserva su contenido y pasa a ancho completo (ADR-194); una vista de un día abierta se sigue mostrando en la pantalla exterior (ADR-184).
  - El cambio de disposición no promete animación (ADR-206).
- La sección activa se conserva y la píldora ya está sobre ella en la forma nueva; al pasar de dos paneles a uno el menú «Más» empieza cerrado ([17](17-navigation.md) §3.5).

### 3.6 Modo zurdo
- Opción en [15](15-settings.md): el "+" y los controles de navegación pasan a la **izquierda**, en ambas pantallas ([17](17-navigation.md) §3.7).
  - Pantalla interior: los paneles se espejan, el contenido (2/3) a la izquierda y la navegación (1/3) a la derecha; el "+" abajo a la izquierda del contenido y la barra lateral a la derecha (ADR-188, ADR-211).
  - Pantalla exterior: la cápsula, los dos círculos y el "+" en espejo a la izquierda, con las mismas distancias al borde, y el menú «Más» se abre hacia la derecha ([17](17-navigation.md) §3.7, ADR-189).
  - Ritual: los botones Migrar, Cancelar y Hecha abajo al inicio en ese orden y «Salir» arriba al final ([10](10-migration-ritual.md) §4, ADR-190).
  - No cambia de lado nada más: hojas, aviso de deshacer y banners conservan su posición, y las direcciones de swipe no se espejan (ADR-191). El margen de despeje del aviso de deshacer pasa al lado inicial (ADR-197).

## 4. UI e interacción
- `AddButton`, `NavPane` y `GlassSurface` ([01-design.md](01-design.md) §7); los controles de navegación, en [17](17-navigation.md) §4.1; resumen visual en [01](01-design.md) §10.
- En un panel la lista termina antes de la columna de los controles y su margen inferior deja libre el "+" ([17](17-navigation.md) §3.6, ADR-250).

## 5. Datos y dependencias
- Contiene las pantallas: [05](05-views.md), [08](08-notes.md) y [10](10-migration-ritual.md).
- Filtro: [09](09-tags.md). Configuración: [15](15-settings.md). Archivos recientes: [04](04-file-sync.md).
- El estado de la UI sobrevive a los cambios de configuración ([02](02-architecture.md)).

## 6. Casos límite y manejo de errores [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
| Caso | Comportamiento esperado |
|---|---|
| Abrir o cerrar con una hoja abierta | La hoja se conserva con su contenido. |
| Abrir o cerrar a mitad de un swipe | El gesto se cancela sin escribir (ADR-163). |
| Multiventana o pantalla dividida | El layout depende del tamaño de la ventana, no del dispositivo. |
| Ventana de al menos 600 x 600 dp | Dos paneles. Una ventana menor en ancho o en alto usa un solo panel (ADR-195). |
| La selección del panel izquierdo deja de existir (tag o día eliminados por fuera) | Se vuelve a Pendientes sin filtro de tags (ADR-184 para el día abierto, ADR-199 para el tag); el filtro por día de Pendientes no se quita (ADR-264). |
| La lista es tan corta que no hay scroll | Los controles siempre están visibles ([17](17-navigation.md) §6). El margen inferior cuenta como contenido (§3.3). |
| Cualquier corrección de la lista «Problemas de formato» («Corregir todo», la de un encabezado, «Pasar a nivel superior» o «Hacer subtarea de la anterior») se descarta con la lista abierta | La lista se cierra para que se vea el aviso con «Ver qué pasó» (ADR-221, ampliada por ADR-232; implementado en la fase 5.1, plan 05.1-02, `FormatFixAllTest`). |
| Archivo de solo lectura ([01](01-design.md) §9) | La cápsula, los círculos y la barra lateral se conservan para poder abrir la configuración y cambiar de archivo; el «+» queda desactivado; el filtro abre sobre una lista vacía y sin tags; la opción del ritual de «Más» solo cierra el menú y la fila del ritual de la barra lateral sigue inerte, porque el ritual necesita un archivo cargado ([17](17-navigation.md) §3.8, ADR-201); el título es el de la pantalla mostrada; no se muestran los banners de `.sync-conflict` ni de formato (ADR-177). |

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- [x] Pantalla exterior: lista a pantalla completa, sin barra inferior, con el "+" separado y el riel (pantallas, filtrar, configuración) abajo a la derecha. (sustituido por [17](17-navigation.md) §7, fase 5.1)
- [x] El menú de pantallas se abre a un lado con vidrio y animación, e incluye las 5 pantallas y el ritual. (sustituido por [17](17-navigation.md) §7, fase 5.1)
- [x] El riel y el "+" se ocultan al hacer scroll hacia abajo y reaparecen al subir o al detenerse, con animación elástica. (sustituido por [17](17-navigation.md) §7, fase 5.1)
- [x] Los paneles tienen proporción fija 1/3 – 2/3.
- [x] Pantalla interior: panel izquierdo con pantallas, tags, un calendario de mes en «Fechas», archivos recientes y el riel; contenido y «+» a la derecha (ADR-208, ADR-211). (sustituido por [17](17-navigation.md) §7, fase 5.1)
- [x] «Fechas» es un calendario de mes que resalta los días con entradas y pasa solo entre meses con entradas (ADR-208).
- [x] Al abrir o cerrar se conservan la pantalla, el scroll, la selección, el filtro y las hojas abiertas.
- [x] En «Filtros» de la barra lateral hay también la parte del día; «Fechas» sigue abriendo el día entero y no es el filtro por día; en una vista de un día abierta, «Filtros» ofrece solo tags (D-04, D-20; fase 06.1). (InlineFilterTest.tappingFiltrosShowsTheSheetsOptionsInItsOrderAboveTheTagChips; DayFilterUiTest.aTapInTheFiltersCalendarNeverOpensADayAndOneInFechasNeverChangesTheFilter; DayViewTest.onTwoPanesTheSidebarFilterOfADayHasNoDayPartAndTheListHasItBackWithItsDay)
- [x] Tocar un tag de la barra lateral conserva el filtro por día de esa lista y el filtro por día se conserva al plegar y desplegar (D-16, D-21; fase 06.1). (DayFilterUiTest.aTapOnATagChipOfTheTagsBlockKeepsTheDayOfTheListAndTheSecondTapTakesOutOnlyTheTags en dos paneles; ContinuityTest.theDayOfEachListSurvivesTheFlipWithItsChipAndNothingIsWritten y theDayChosenInTheOpenPopoverSurvivesTheFlipBothWaysButNotTheTapThatWasWaiting; LeftPanelSelectionTest.aTagTapOnAListWithADayKeepsTheDayAndReplacesOnlyTheTags)
- [x] El modo zurdo pasa el "+", el riel y el menú a la izquierda en la pantalla exterior; en la interior el "+" queda abajo a la izquierda del contenido y el riel va con el panel de navegación, que pasa a la derecha (ADR-211). (sustituido por [17](17-navigation.md) §7, fase 5.1)

## 8. Preguntas abiertas
- Ninguna por ahora.

### Resueltas
- **Lista de formato abierta sobre el aviso tras descartar «Corregir todo» (o una corrección de heading):** resuelta el 2026-12-08 (ADR-221): la lista «Problemas de formato» **se cierra** al descartarse el lote o la corrección, para que el aviso con «Ver qué pasó» sea visible ([03](03-markdown-format.md) §3.9, ADR-210). El 2026-12-08 el usuario la amplió a cualquier corrección de la lista que se descarte, también «Pasar a nivel superior» y «Hacer subtarea de la anterior» (ADR-232). Implementado en la fase 5.1 (plan 05.1-02), con pruebas en `FormatFixAllTest` (ver §6).

## 9. Estado
- **Estado:** Implementado; los cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar
- **Última actualización:** 2026-12-15
