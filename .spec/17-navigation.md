# 17 — Navegación Liquid Glass (cápsula de secciones y barra lateral)

> **Aprobado** por el usuario el 2026-12-08 (fase 5.1; respuesta «Approve with all recommendations» a las preguntas de §8). Sustituye en [14](14-foldable-layout.md) el riel (§3.1, §3.4), el menú de pantallas (§3.2) y la parte del riel de §3.3 y §3.6 (ADR-222 a ADR-229).
> Origen: petición del usuario del 2026-12-08 y decisiones D1–D14 (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST.md` y `05.1-CONTEXT.md`). Las imágenes de referencia que mencionó el usuario no llegaron; no bloquean este spec, pero hacen falta para la UI-SPEC (§8).

## 1. Propósito
Que la navegación siga el lenguaje de Liquid Glass y se use con el pulgar en el Z Fold: las secciones se ven siempre y se cambian con un toque o un arrastre, con una píldora de vidrio que se desliza hasta la activa, y Filtros, Configuración y «+» son botones aparte. En la pantalla interior esos mismos controles toman la forma de la barra lateral; nunca se muestran las dos formas a la vez. Es un cambio de presentación y de navegación: la lógica de filtros, configuración, creación y escritura no cambia.

## 2. Alcance
### Incluye
- Pantalla exterior (un panel): la **cápsula de secciones** vertical con la **píldora**, el botón **«Más»** con su menú emergente, los **círculos** de Filtros y Configuración y el «+».
- Pantalla interior (dos paneles): la **barra lateral** de vidrio flotante como forma ancha de los mismos controles: «Pantallas» con la píldora, Filtros en línea en el bloque de Tags y el engrane en el encabezado.
- Material de vidrio completo en todos esos controles (D10) y su movimiento (píldora, efecto «gota», deslizamiento de la lista, pulsación).
- Ocultar al desplazar (D4), modo zurdo (D3), accesibilidad y la transición al plegar o desplegar (D11).
- Lo que se arrastra de la fase 5: el hueco G-05-1 y ADR-221 (§3.9).

### No incluye [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- Pantallas, opciones de filtro o ajustes nuevos (la fase 06.1 añade al filtro la parte del día, [09](09-tags.md) §3.3.1, ADR-264).
- Un pager horizontal sobre la lista (descartado en D1): los swipes de fila siguen siendo migrar y cancelar ([06](06-task-actions.md)).
- Una transición que transforme la cápsula en la barra lateral (morph compartido): descartada por ahora (D11); puede volver en la fase de pulido. Es otra cosa que el morph de lo que se **abre** desde estos controles (menú, filtro, configuración, compositor), que sí se hace y define [18](18-morph-transitions.md) (ADR-235).
- Cambios en la lógica del filtro de tags ([09](09-tags.md); la parte del día es de la fase 06.1, ADR-264), la configuración ([15](15-settings.md)), la creación ([07](07-create-entries.md)) o la escritura del archivo ([03](03-markdown-format.md), [04](04-file-sync.md)).
- DeX y teclado ([16](16-dex-keyboard.md)), salvo que la píldora sigue a la pantalla también cuando cambia por teclado.

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Qué se quita
- El botón **≡ «Pantallas»** del riel y el **menú de pantallas** (`ScreensMenu`) desaparecen en las dos pantallas (D8).
- El **riel de acciones** (`ActionRail`) desaparece: ni en la pantalla exterior ni en el panel de navegación de la interior (ADR-222, ADR-224).
- En la barra lateral, la barrita fija de acento de la fila activa de «Pantallas» se cambia por la píldora (R-2, §8). Solo en esas filas: el día mostrado en «Fechas» y el archivo activo en «Archivos recientes» conservan su marcador de hoy (ADR-203).

### 3.2 Pantalla exterior (un panel)
Todo flota **encima** del fondo; en un panel la lista termina antes de la columna de los controles (§3.6, ADR-250). Las posiciones son las del modo diestro; en modo zurdo van en espejo (§3.7).

- **Arriba a la derecha**, arriba del todo, en la columna de los controles y a la altura del título de la pantalla (ADR-250; antes justo debajo del título), dos **círculos de vidrio** independientes de 52 dp, a 18 dp del borde (ADR-234), apilados en vertical con un hueco de unos 12 dp (D12):
  1. **Configuración** (arriba): abre la configuración ([15](15-settings.md)), que nace del círculo ([18](18-morph-transitions.md), ADR-235).
  2. **Filtros**: abre el filtro ([09](09-tags.md)) como un popover anclado al círculo, que crece hacia abajo y hacia el lado del contenido ([18](18-morph-transitions.md), ADR-235; antes, una hoja); el rótulo pasa de «Filtrar» a «Filtros» y el indicador de filtro activo del riel (ADR-174) pasa a este círculo.
  - **Ventana baja:** si la ventana es demasiado baja para que estos círculos y la pila de abajo (cápsula y «+») quepan sin solaparse, Configuración y Filtros pasan justo encima de la cápsula, en la misma columna, como círculos separados y con los mismos huecos (de arriba abajo: Configuración, Filtros, cápsula, «+»); con una altura normal siguen arriba (ADR-231).
  - **Ventana demasiado baja incluso para la columna apilada** (por debajo de unos 470 dp de alto, por ejemplo la mitad de la pantalla exterior en pantalla dividida): los círculos de Configuración y Filtros se ocultan y solo se muestran la cápsula y el «+»; vuelven a aparecer cuando la ventana crece (ADR-232, que modifica ADR-231 (a)).
- **En la mitad inferior**, al alcance del pulgar:
  - La **cápsula de secciones**: una sola cápsula vertical de vidrio, de 52 dp de ancho, con cuatro segmentos de 52 x 52 dp, en este orden de arriba abajo: **Pendientes**, **Notas**, **Terminadas** y **Más**; a **18 dp** del borde de la pantalla (antes 8 dp, ADR-234), centrada en vertical en la mitad inferior y encima del «+» con un hueco de 12 dp (D14).
  - **«Más» aparte:** entre Terminadas y «Más» hay un **divisor fino**, para que «Más» («···») no parezca una cuarta sección. Los segmentos conservan sus 52 x 52 dp: el divisor va en el borde entre los dos, sin cambiar la altura de la cápsula (ADR-247).
  - El **«+»** debajo, en su propio círculo, como hoy ([07](07-create-entries.md)): sigue a 16 dp del borde; con la cápsula y los círculos a 18 dp, **todos comparten el mismo eje**, a 44 dp del borde (ADR-234, que sustituye ADR-230 R-6).
- La cápsula, los círculos y el «+» se muestran sobre las pantallas de lista (las cinco listas y la vista de un día), donde hoy va el riel. La configuración y el ritual no los muestran, como hoy.

#### Flujo: cambiar de sección con un toque
1. El usuario toca un segmento.
2. La sección activa cambia a la del segmento.
3. La píldora se **desliza** desde el segmento anterior hasta el tocado con `spring.snappy`, sin desaparecer ni reaparecer (§4.3).
4. La lista sale y entra con un deslizamiento vertical con el mismo spring: al ir a una sección más abajo en la forma mostrada, la lista nueva entra desde abajo; al ir a una más arriba, entra desde arriba (D5, §4.3, ADR-230).
5. Junto a la píldora, del lado del contenido, se ve **un instante el nombre de la sección** nueva y luego se va (ADR-247, §4.3). Pasa con cualquier cambio de sección en un panel (toque, arrastre, una opción de «Más» o cualquier otra vía de §3.5), no al abrir la app ni al plegar o desplegar, y no con la vista de un día (no hay píldora).

#### Flujo: pulsación larga en un segmento (ADR-247)
1. El usuario mantiene el dedo quieto sobre un segmento.
2. Pasado el tiempo de pulsación larga del sistema, aparece junto al segmento, del lado del contenido, un **tooltip** con el nombre de la sección («Pendientes», «Notas», «Terminadas»; en «Más», «Más» o, si la sección activa está en «Más», su nombre).
3. La pulsación larga **no cambia la sección** ni abre el menú «Más»: al soltar, el tooltip se va al cabo de un instante.
4. Si, con el tooltip a la vista, el dedo se arrastra arriba o abajo, el tooltip se va y sigue el flujo de arrastre de abajo, igual que si el arrastre hubiera empezado sin esperar.

#### Flujo: cambiar de sección arrastrando sobre la cápsula (D1)
1. El usuario apoya el dedo en la cápsula y lo arrastra hacia arriba o hacia abajo.
2. La píldora **sigue al dedo** durante el arrastre (su posición se interpola con el desplazamiento, no solo al terminar).
3. Al soltar, la píldora se asienta con el spring en el segmento más cercano y la sección pasa a la de ese segmento, con el deslizamiento de la lista del flujo anterior.
4. El arrastre sobre la cápsula no desplaza la lista. Si se suelta sobre «Más», se abre el menú «Más» y la píldora vuelve a la sección activa hasta que se elija una opción.

#### Flujo: «Más» (D8, D9)
1. El usuario toca «Más», el último segmento.
2. Se abre a su lado, hacia el lado del contenido, un **menú emergente** pequeño de vidrio con **Migradas**, **Canceladas** y **Ritual de migración**, cada uno con icono y rótulo. El ritual muestra «✓ hecho hoy» cuando corresponde ([10](10-migration-ritual.md)), como hoy en el menú de pantallas.
3. Elegir una opción la abre y cierra el menú; «atrás» lo cierra primero. Con el menú abierto hay un velo (negro con alfa 0,32, como ADR-167) que cubre toda la ventana, también la cápsula, los círculos y el «+»: un toque fuera del menú solo lo cierra, sin cambiar nada y sin llegar a la lista ni a esos controles; los arrastres sobre el velo se consumen sin hacer nada (ADR-230).
4. Mientras la sección activa es Migradas, Canceladas o el ritual, la píldora está sobre «Más» y ese segmento muestra el icono de la sección activa (D9). Fuera de ese caso la píldora **nunca se posa** sobre «Más»: tocarlo, o soltar un arrastre sobre él, abre el menú y la píldora vuelve a la sección activa (ADR-247). En un panel esto se ve con Migradas y Canceladas: el ritual ocupa toda la pantalla sin controles flotantes (arriba), así que su caso se comprueba con una prueba unitaria del mapeo de la sección a su segmento; en dos paneles la fila del ritual de «Pantallas» lleva la píldora (ADR-232).
5. El menú se oculta con la cápsula al desplazar la lista (D8).

### 3.3 Pantalla interior (dos paneles) [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
La barra lateral es la forma ancha de los controles de §3.2: con dos paneles **no** se muestran la cápsula, los círculos de Filtros y Configuración ni el menú «Más» (D11). El layout se elige por el tamaño de la ventana (`PaneLayout`, 600 x 600 dp, ADR-195), no por el modelo del teléfono, así que funciona en pantalla dividida.

- **Barra lateral flotante:** el panel de navegación es un panel de vidrio con un margen de unos 8–12 dp a su alrededor, esquinas redondeadas y el material de §4.2. **Nada flota encima de ella**: ni burbujas, ni el «+», ni un menú. Conserva la proporción 1/3 – 2/3 (ADR-091) y sus secciones de hoy (Pantallas, Tags, Fechas y Archivos recientes, [14](14-foldable-layout.md) §3.4).
- **Pantallas es el selector de sección:** sus seis filas (las cinco listas y el ritual) cambian la sección con un toque y conservan su orden de hoy (Pendientes, Terminadas, Migradas, Canceladas, Notas, Ritual), distinto del de la cápsula. La fila activa lleva la **misma píldora** que la cápsula: el fondo de selección de la fila, metido dentro de la fila, redondeado, con el mismo componente y material, que se **desliza en vertical** entre filas con `spring.snappy` al cambiar de sección (R-2, §8). La píldora sustituye la barrita de acento solo en estas filas (§3.1).
- **Configuración:** un **engrane** en el encabezado de la barra lateral, a la derecha del título «Pantallas» (D6). El título y el engrane forman una sola fila de encabezado fija, arriba del panel: no se desplazan con la lista, que se desplaza debajo (las seis filas de «Pantallas», Tags, Fechas y Archivos recientes) (ADR-230). Abre la configuración en el panel derecho como hoy (ADR-193), naciendo del engrane ([18](18-morph-transitions.md)).
- **Filtros en línea (D7):** en el bloque de Tags, un encabezado «Filtros» con un icono que despliega ahí mismo, encima de los chips de tags, las mismas opciones que la hoja del filtro (el día, incluir y excluir, Y/O y agrupar por tag, [09](09-tags.md); la parte del día es de la fase 06.1, ADR-264, y no se ofrece en la vista de un día abierta). Nada flota; se despliega y se pliega con una animación corta ([18](18-morph-transitions.md), ADR-235). Cada cambio se aplica al momento, sin botón «Aplicar filtro». El indicador de filtro activo (ADR-174) va en el encabezado «Filtros». Con la configuración o el ritual en el panel de contenido (pantallas sin filtro), el encabezado «Filtros» queda atenuado, plegado e inerte (ADR-230). Tocar un chip de tag sigue haciendo lo de hoy (ADR-185, ADR-186), y conserva el filtro por día (D-21).
- **«+»:** se queda abajo a la derecha del panel de contenido, como hoy (ADR-211).
- Se conservan las reglas de la barra lateral que no son del riel: se muestra solo con el archivo cargado, recargando o en solo lectura (ADR-201), y está inerte bajo una hoja o «Ver qué pasó» (ADR-204, sin el menú, que ya no existe).

### 3.4 Ocultar al desplazar (D4, ADR-065, ADR-166)
- **Pantalla exterior:** la cápsula, los dos círculos, el «+» y, si está abierto, el menú «Más» se ocultan al desplazar la lista hacia abajo y reaparecen al desplazarla hacia arriba **y** cuando el desplazamiento se detiene; no se quedan ocultos tras un tiempo sin actividad. Usan la animación de ocultar y mostrar del riel de hoy.
- **Pantalla interior:** el «+» se oculta y reaparece con la lista de contenido; la barra lateral **nunca** se oculta (R-1, §8). La regla de ocultar con la lista del panel (ADR-211 Q4) deja de aplicar porque ya no hay riel en el panel.
- Una lista que solo es desplazable por su margen inferior se comporta como cualquier lista (ADR-171).

### 3.5 Sección activa y continuidad
- La sección activa es la pantalla mostrada (`AppViewModel.screen`, la única fuente de verdad). La píldora de la cápsula y la de la barra lateral leen la misma sección, cada una con su geometría.
- Cambiar de pantalla por otra vía (atajo de teclado de [16](16-dex-keyboard.md), salir del ritual, un tag desde la configuración, ADR-187) también mueve la píldora.
- Sin sección activa no hay píldora, ni en la cápsula ni en «Pantallas»: con la vista de un día y, en la pantalla interior, con la configuración abierta.
- Al abrir o cerrar el plegable se conserva la sección activa y la píldora ya está sobre ella en la forma nueva. La forma vieja se funde en la nueva con `motion.fade` (180 ms) (D11, ADR-228). Si plegar recrea la actividad y el fundido no es viable, el cambio se hace sin animación (ADR-206). Es el caso de hoy: la actividad se recrea al cambiar de tamaño (no declara `configChanges`), así que el cambio de forma es instantáneo (ADR-232). Al pasar de dos paneles a uno, el menú «Más» empieza cerrado. Se mantiene el contrato de continuidad de [14](14-foldable-layout.md) §3.5 (pantalla, scroll, selección, filtro y hojas abiertas) con un solo hueco `key("content")` (ADR-214).

### 3.6 Margen de la lista
- **Columna de los controles (ADR-250, sustituye los márgenes de ADR-234 y ADR-247 en un panel):** en un panel la lista entera (título, encabezados, tarjetas y la tarjeta de notas) termina antes de la columna de los controles: 52 dp de ancho, más sus 18 dp al borde, más 12 dp de hueco, 82 dp en total. Nada de la lista pasa bajo la cápsula, los círculos o el «+», y el texto de las filas usa todo el ancho de su tarjeta, sin margen propio. En modo zurdo es el espejo: los 82 dp van a la izquierda. Con dos paneles no cambia nada. El usuario la probó y la eligió en el Fold el 2026-12-12: «Me gusta esta version de la apliación, trabajemosla con este por ahora».
- **Margen superior (ADR-249):** la lista empieza justo bajo el título, sin reservar arriba el espacio de los círculos, que van en su columna (ADR-250).
- El margen inferior deja libre el «+» (y no el riel apilado, que ya no existe): modifica ADR-170 (ADR-225). Con la lista abajo del todo, el último elemento termina 16 dp por encima del «+» y se lee completo; la petición del 2026-12-11 ya se cumplía y este margen no cambia (ADR-247).

### 3.7 Modo zurdo (D3)
- **Pantalla exterior:** la cápsula, los dos círculos y el «+» pasan en espejo al lado izquierdo (como ADR-189), con las mismas distancias al borde (18 dp la cápsula y los círculos, 16 dp el «+»); el menú «Más» se abre hacia el lado del contenido, a la derecha. La columna de los controles (82 dp) pasa al inicio: la lista entera empieza después de ella (§3.6, ADR-250). El margen superior es el mismo que en modo diestro, y el nombre de la sección y el tooltip de la pulsación larga salen a la derecha de la cápsula, del lado del contenido (ADR-247).
- **Pantalla interior:** la barra lateral va a la derecha como hoy (ADR-188) y el «+» abajo a la izquierda del panel de contenido (ADR-211 Q2).
- Nada más cambia de lado (ADR-191). El lado se pasa como parámetro, nunca por `CompositionLocal` ni por dirección de layout.

### 3.8 Lo que no cambia [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- La lógica de los tags del filtro, la agrupación y la fila de chips con «Quitar filtro» ([09](09-tags.md), ADR-174); el filtro gana la **parte del día** en las dos formas, la hoja y el filtro en línea (D-04, ADR-264), y la fila de chips y «Quitar filtro» pasan a cubrir día y tags (C-1); la configuración y su contenido ([15](15-settings.md)); la creación desde «+» ([07](07-create-entries.md)).
- Los swipes de fila (migrar a la derecha, cancelar a la izquierda), el tap en el círculo y en el texto ([06](06-task-actions.md)).
- La integridad del archivo: ningún control de este spec escribe en el archivo; solo navegan o abren las superficies de siempre ([03](03-markdown-format.md), [04](04-file-sync.md)).
- **Solo lectura** (ADR-177): la cápsula, los círculos y la barra lateral se conservan para poder abrir la configuración y cambiar de archivo; el «+» queda desactivado; el filtro abre sobre una lista vacía y sin tags; la opción del ritual de «Más» solo cierra el menú y la fila del ritual de la barra lateral sigue inerte (ADR-201).

### 3.9 Lo que se arrastra de la fase 5
- **G-05-1:** en el Fold desplegado el riel del panel tapaba el calendario de «Fechas» y un toque en el día 1 abría la configuración. Como nada flota sobre la barra lateral (§3.3), la prueba del dispositivo `InnerScreenInstrumentedTest.aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` debe volver a pasar, y la suite `InnerScreenInstrumentedTest` debe pasar 5 de 5 (ADR-220).
- **ADR-221 (ampliada por ADR-232):** cuando cualquier corrección de la lista se descarta («Corregir todo», la corrección de un encabezado, «Pasar a nivel superior» o «Hacer subtarea de la anterior») y aparece el aviso con «Ver qué pasó», la lista «Problemas de formato» se cierra para que el aviso sea visible ([03](03-markdown-format.md) §3.9, [14](14-foldable-layout.md) §6), con una prueba. Al implementarlo se quita «aún no implementado» de esas dos secciones.

## 4. UI e interacción
Tokens y valores en [01-design.md](01-design.md); este spec no los duplica.

### 4.1 Componentes (nombres de ADR-255)
- `SectionCapsule`: la cápsula de secciones de la pantalla exterior; sustituye a `ActionRail`.
- `LiquidPill`: la píldora, compartida por la cápsula y la fila activa de «Pantallas».
- `GlassCircleButton`: el círculo de vidrio de Filtros y Configuración; el «+» (`AddButton`) usa la misma familia visual.
- `MorePopover`: el menú emergente de «Más»; sustituye a `ScreensMenu`.
- `SectionIndicatorState`: la posición animada de la píldora, compartida por las dos formas.
- `NavPane`: la barra lateral, con el engrane y los Filtros en línea (`InlineFilter`).
- Además: `SectionSlots` (el sitio de la píldora en cada forma), `PillMath` (el estiramiento «gota»), `ControlsPlacement` (los círculos arriba, encima de la cápsula u ocultos), `SectionName` (el nombre de la sección y el tooltip), `NavIcons` (los iconos), `ListFrame` (el marco de las listas) y `ListInset` (el margen de la lista) (ADR-255).

### 4.2 Material (D10)
- Vidrio completo en la cápsula, los círculos, el «+», el menú «Más» y la barra lateral: desenfoque real a través de `GlassBackend` con el respaldo translúcido sin blur; borde de 1 px con el brillo claro arriba que se desvanece hacia abajo (`glass.rim.*`); y una sombra suave y difusa (`glass.shadow`, ADR-229: 12 dp de radio, con alfa 0,25 en el tema oscuro y 0,12 en el claro, elegido por el usuario en el Z Fold el 2026-12-10, ADR-253).
- Radio de blur: `glass.blur.rail` en la cápsula, los círculos, el «+» y el menú «Más»; `glass.blur.sheet` en la barra lateral, como hoy el panel.
- La píldora es de vidrio neutro, con el rol de selección (`selection`), sin tinte de acento; el icono activo va en acento (§4.4).
- Las tarjetas de tareas y el calendario son contenido y no llevan vidrio.
- No se añade ninguna dependencia: los iconos se dibujan en el proyecto (Canvas o rutas `ImageVector`) imitando las formas de Material Symbols Rounded, sin `material-icons-extended` (D13).

### 4.3 Movimiento
- **Píldora:** al cambiar de sección se desliza con `spring.snappy`. Mientras viaja se estira un poco en la dirección del movimiento, en proporción a la velocidad y con un tope, y vuelve a su forma al llegar (efecto «gota»). El tope exacto lo fija la UI-SPEC.
- **Lista al cambiar de sección:** se desliza en vertical con `spring.snappy` (D5). Al ir a una sección más abajo en la forma mostrada, la lista nueva entra desde abajo; al ir a una más arriba, entra desde arriba. «Más abajo» se lee en el orden de la forma mostrada: en un panel, Pendientes, Notas, Terminadas y luego las opciones de «Más» (Migradas, Canceladas, Ritual); en dos paneles, el orden de las filas de «Pantallas»; el mismo cambio puede deslizarse al revés en la otra forma (ADR-230). Solo se desliza el contenido: en la pantalla interior la barra lateral no se mueve.
- **Cambio a una pantalla que no es sección o desde ella** (la vista de un día, la configuración o cualquier otra pantalla que no sea sección): no hay deslizamiento; el contenido se funde con `motion.fade` (180 ms). Solo el cambio entre secciones se desliza (ADR-231). Abrir la configuración o un día desde su control o, en un panel, el ritual desde «Más», y volver, pasa a ser un morph en lugar de este fundido ([18](18-morph-transitions.md), ADR-235).
- **Lo que se abre** desde estos controles («Más», Filtros, Configuración, «+») nace de su control y vuelve a él: [18](18-morph-transitions.md) (ADR-235).
- **Pulsación** de los segmentos de la cápsula, los círculos, el «+», las opciones de «Más» y, si llevan pulsación, las filas de la barra lateral: escala `press.scale.control` (0,92, ADR-229) con `spring.press` y un brillo sutil (`press.brighten`). El resto de la app sigue con `press.scale` (0,96, ADR-106).
- **Nombre de la sección y tooltip (ADR-247):** son la misma etiqueta pequeña de vidrio junto a la cápsula, del lado del contenido, centrada en la altura del segmento. Tras un cambio de sección se ve un instante y se va; con la pulsación larga se ve mientras el dedo sigue apoyado y un instante después de soltar. Aparece y se va con un fundido `motion.fade` y un desplazamiento corto desde la cápsula con `spring.snappy`; con reducir movimiento, **solo se funde** (`motion.fade.reduced`), sin desplazamiento. Se oculta con la cápsula al desplazar la lista. Su aspecto, cuánto dura el instante y la distancia del desplazamiento son propuesta del agente (ADR-247).
- **Ocultar al desplazar:** la animación del riel de hoy (`spring.bouncy`).
- **Plegar o desplegar:** fundido cruzado `motion.fade` (180 ms) entre la forma vieja y la nueva (D11); si la recreación de la actividad lo impide, sin animación (ADR-206). Hoy la actividad se recrea al cambiar de tamaño, así que el cambio es instantáneo (ADR-232).
- Con reducir movimiento: los springs pasan a `spring.reduced`, el estiramiento «gota» no se hace y el deslizamiento de la lista se cambia por `motion.fade.reduced` ([01](01-design.md) §8).

### 4.4 Iconos y estados (D13)
- Pendientes: un **círculo vacío**, como el círculo de una tarea; Notas: un icono de **nota o documento** (una hoja con la esquina doblada y renglones, el mismo dibujo que usa el panel de edición para «Añadir subnota»), **no** el de tres líneas, que se confunde con un menú; Terminadas: un **círculo con una marca** (check); Más: `more_horiz` («···»). En el menú «Más»: Migradas, una flecha; Canceladas, tachado o cancelar; Ritual, su propio icono (ADR-247, que modifica la lista de iconos de ADR-222 (e)).
- El icono activo va relleno en el color de acento; los inactivos, con contorno y atenuados. Excepción: Pendientes activo sigue **vacío**, como pidió el usuario: un anillo en acento, más grueso que el inactivo (ADR-247).

### 4.5 Accesibilidad
- Cada segmento, círculo y opción de «Más» tiene su etiqueta hablada: «Pendientes», «Notas», «Terminadas», «Más», «Configuración», «Filtros», «Agregar» y los nombres de las opciones.
- Área táctil de al menos 48 dp en todos ellos (los segmentos miden 52 x 52 dp).
- TalkBack lee el segmento o la fila de «Pantallas» activos como seleccionados; cuando la sección activa está en «Más», el segmento «Más» se lee seleccionado junto con el nombre de la sección.
- El menú «Más» tiene un título hablado («Más», el nombre de su botón) y se cierra con «atrás»; el engrane se lee «Configuración» y el icono de Filtros en línea dice si está desplegado o plegado.
- El nombre de la sección que se ve un instante y el tooltip de la pulsación larga (ADR-247) son solo visuales: el segmento ya dice su nombre y TalkBack ya lee el cambio de selección, así que no añaden anuncios ni acciones. La pulsación larga no es la única vía de nada.

## 5. Datos y dependencias
- Lee: la pantalla mostrada (`AppViewModel.screen`), el filtro y el modo agrupar de la pantalla ([09](09-tags.md)), «Modo zurdo» ([15](15-settings.md)), el estado del archivo ([04](04-file-sync.md)) y el tamaño de la ventana (`PaneLayout`).
- No escribe en el archivo.
- Depende de: [01-design.md](01-design.md) (vidrio, springs, pulsación), [14-foldable-layout.md](14-foldable-layout.md) (paneles, continuidad, modo zurdo), [09-tags.md](09-tags.md) (filtro), [15-settings.md](15-settings.md), [10-migration-ritual.md](10-migration-ritual.md) y [05-views.md](05-views.md) (las pantallas).
- La usan: todas las pantallas de lista en las dos disposiciones.
- Decisiones: ADR-222 a ADR-236 (ADR-234, alineación con el «+»; ADR-235 y ADR-236, morph de lo que se abre: [18](18-morph-transitions.md)) y ADR-247 (controles que no tapan contenido, iconos, nombre de la sección y «Más» aparte), ADR-249 y ADR-250 (la lista bajo el título, la columna de los controles y los círculos arriba del todo), ADR-253 (el valor de `glass.shadow`), ADR-254 (el costo de los fotogramas aceptado en el Fold) y ADR-255 (nombres de código).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Pantalla dividida o ventana menor de 600 x 600 dp | Forma de un panel (cápsula y círculos), aunque el teléfono esté abierto (ADR-195). |
| Plegar o desplegar con el menú «Más» abierto | Al pasar a dos paneles el menú deja de existir; la sección activa se conserva. Al volver a un panel, el menú empieza cerrado. |
| Plegar o desplegar con el filtro abierto | El filtro se conserva abierto con su contenido, como hoy (14 §3.5). |
| Plegar o desplegar a mitad de un arrastre en la cápsula | El arrastre se cancela y la sección no cambia, como el swipe de fila (ADR-163; propuesta del agente). |
| Lista corta sin scroll | Los controles siempre visibles. |
| Vista de un día (sin sección activa) | Sin píldora en la cápsula ni en «Pantallas» (§3.5). |
| Ventana de un panel demasiado baja para los círculos de arriba y la pila de abajo | Configuración y Filtros pasan justo encima de la cápsula, con los mismos huecos (§3.2, ADR-231). |
| Ventana de un panel tan baja que ni la columna apilada cabe sin solaparse (por debajo de unos 470 dp, p. ej. media pantalla exterior en pantalla dividida) | Los círculos de Configuración y Filtros se ocultan; solo se ven la cápsula y el «+»; vuelven al crecer la ventana (§3.2, ADR-232). |
| Ritual activo en un panel | Ocupa toda la pantalla sin controles flotantes; la píldora sobre «Más» no se ve y su caso se prueba con el mapeo de la sección a su segmento; en dos paneles la lleva la fila del ritual (§3.2, ADR-232). |
| Modo zurdo en un panel, con una fila junto a los círculos o la cápsula | La lista entera empieza después de la columna de 82 dp (ADR-250): ningún control flotante tapa el círculo «Marcar como hecha», y tocarlo marca solo esa línea (§3.6). |
| Plegar o desplegar (la actividad se recrea) | El cambio de forma es instantáneo, sin fundido (§3.5, ADR-206, ADR-232). |
| Pulsación larga en un segmento y después arrastre | El tooltip se va y el arrastre mueve la píldora como siempre; al soltar, la sección es la del segmento más cercano (§3.2, ADR-247). |
| Pulsación larga y soltar sin moverse | Solo el tooltip: la sección no cambia y «Más» no abre su menú (§3.2, ADR-247). |
| La lista se desplaza mientras se ve el nombre de la sección | El nombre se oculta con la cápsula (§3.4, ADR-247). |
| Toque junto al final de una fila (modo diestro) | Ya no hay franja: la lista termina antes de la columna de los controles y el cuerpo de la fila que se toca llega hasta el final de su tarjeta (§3.6, ADR-250; sustituye la franja de 76 dp de ADR-247). |
| Se descarta cualquier corrección de la lista «Problemas de formato» | La lista se cierra y el aviso con «Ver qué pasó» se ve y se puede tocar (§3.9, ADR-221, ADR-232). |
| Ir a una pantalla que no es sección o volver de ella (vista de un día, configuración) | Sin deslizamiento: abrir la configuración, un día o, en un panel, el ritual, morph desde su control ([18](18-morph-transitions.md)); el resto, fundido `motion.fade` (§4.3, ADR-231). |
| Configuración abierta en la pantalla interior | Sin píldora en «Pantallas» (§3.5). |
| Archivo de solo lectura | §3.8. |
| Primer uso, sin permiso, archivo no encontrado o error de lectura | Como hoy: la tarjeta de estado ocupa la pantalla (ADR-177, ADR-201). |

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar]
- [x] Pantalla exterior: una cápsula vertical con Pendientes, Notas, Terminadas y Más, con un divisor fino entre Terminadas y Más (ADR-247), sin el botón ≡; Filtros y Configuración en círculos separados de 52 dp arriba a la derecha, arriba del todo y a la altura del título (ADR-250), con un hueco visible; el «+» separado debajo de la cápsula; la cápsula y los círculos a 18 dp del borde, con su eje alineado con el del «+» (ADR-234). (ShellLayoutTest.theCirclesAre52dpTwelveDpApartEighteenDpFromTheEndEdgeAndStartLevelWithTheTitle, theCapsuleIsEighteenDpFromTheEndEdgeTwelveDpAboveThePlusAndThereIsNoPantallasButton y opensOnPendientesWithTheCirclesUnderTheTitleAndTheCapsuleAboveTheAddButton; NavCapsuleTest.theCapsuleIs52By208dpWithFourTabSegmentsOf52dpInOrder; CapsuleNameTest.aThinDividerPartsMasFromTheSectionsAndTheCapsuleKeepsItsSize; LeftHandedTest.rightHandedTheCapsuleTheCirclesAndThePlusShareTheirAxis; los círculos arriba del todo, vistos en el Fold el 2026-12-12 (ADR-250))
- [x] En una ventana de un panel demasiado baja para que quepan sin solaparse, los círculos de Configuración y Filtros van justo encima de la cápsula, en la misma columna y con los mismos huecos; con una altura normal siguen arriba; si ni la columna apilada cabe sin solaparse (por debajo de unos 470 dp), los círculos se ocultan, solo quedan la cápsula y el «+», y vuelven al crecer la ventana (ADR-232). (ControlsPlacementTest (10 casos); ShellLayoutTest.inAShortWindowTheCirclesSitJustAboveTheCapsuleEighteenDpFromTheEndEdge, inAShortWindowTheCirclesHideAndReturnWithTheBottomStack y inAWindowTooShortForTheStackedColumnTheCirclesHideAndTheCapsuleAndThePlusStay)
- [x] El botón del filtro se llama «Filtros» y el indicador de filtro activo está en el círculo Filtros (y, en la barra lateral, en el encabezado «Filtros»). (FilterUiTest.filteringPendientesByATagShowsItsRowsAndAChildInheritingItAndMarksTheFiltrosCircle; InlineFilterTest.includingATagInlineAppliesAtOnceMarksTheRowAndGivesTheFilterOfTheSheet; NavRemovalTest.noControlIsAnnouncedAsTheOldRailButtons)
- [x] Un toque en un segmento cambia la sección y la píldora se desliza hasta él con `spring.snappy`, sin desaparecer ni reaparecer. (ShellLayoutTest.tappingTheCapsuleSegmentsChangesTheSectionThePillFollowsAndNothingIsWritten; SectionIndicatorTest.aSectionChangeSlidesThePillAndItNeverDisappears y aNewTargetMidTravelContinuesFromTheCurrentPosition)
- [x] Arrastrar arriba o abajo sobre la cápsula mueve la píldora con el dedo y, al soltar, deja la sección del segmento más cercano; soltar sobre «Más» abre el menú «Más»; un swipe horizontal sobre una fila sigue migrando o cancelando. (SectionCapsuleDragTest (14 casos), entre ellos theDragMovesThePillWithTheFingerLightsTheNearestIconAndChangesNothingBeforeRelease, releasingNearTerminadasChangesTheSectionOnceAndThePillSettlesOnIt, aDragPastTheLastSegmentClampsAndReleasingOverMasOpensItAndThePillGoesBack, afterACapsuleDragARightSwipeStillMigratesARow y afterACapsuleDragALeftSwipeStillCancelsARowAndChangesOnlyItsLine)
- [x] La píldora se estira en la dirección del movimiento mientras viaja y vuelve a su forma al llegar; con reducir movimiento no se estira. (PillMathTest; SectionIndicatorTest.thePillStretchesOnlyWhileItTravels y withReduceMotionThePillSlidesButNeverStretches; SectionCapsuleDragTest.withoutReduceMotionAFastDragStretchesThePillAndItIsBackToShapeAfterSettling y withReduceMotionThePillNeverStretchesDuringTheDrag)
- [x] Al cambiar de sección la lista se desliza en vertical: hacia una sección más abajo, la lista nueva entra desde abajo, y al revés; en la pantalla interior la barra lateral no se mueve. (ListSlideTest.goingDownFromPendientesToNotasSlidesTheNewListInFromBelowAndKeepsOnePlus, goingUpFromNotasToPendientesSlidesTheNewListInFromAbove y onTheSidebarNotasToTerminadasEntersFromAboveAndThePanelDoesNotMove; SectionSlotsTest.goingLowerSlidesFromBelowAndGoingHigherFromAbove y theSameChangeSlidesTheOtherWayOnTheOtherForm)
- [x] Ir a una pantalla que no es sección o volver de ella (vista de un día, configuración u otra) no desliza la lista: el contenido se funde con `motion.fade` (180 ms), salvo abrir la configuración, un día o, en un panel, el ritual desde su control y volver, que es el morph de [18](18-morph-transitions.md) (ADR-235). (ListSlideTest.onOnePaneADayViewFadesInAndOutWithoutSliding, onTwoPanesADayViewFadesInAndOutWithoutSliding, onOnePaneTheSettingsOpenAndCloseWithoutSliding y onTwoPanesTheSettingsOpenAndCloseWithoutSliding; SectionSlotsTest.aChangeToOrFromANonSectionOrToTheSameScreenFades; MorphFullScreenTest.theSettingsAreTheirCircleGrownToTheWholeWindow y theRitualIsItsRowGrownAndBackTakesItToMas; MorphDayTest.aDayIsItsCellGrownToTheContentPane)
- [x] «Más» abre un menú de vidrio, nacido de su segmento ([18](18-morph-transitions.md)), con Migradas, Canceladas y Ritual de migración; elegir una opción la abre y cierra el menú; con el menú abierto hay velo y un toque fuera solo lo cierra, sin llegar a la lista; «atrás» lo cierra; con una de ellas activa, la píldora está sobre «Más» y el segmento muestra su icono (en un panel se comprueba con Migradas y Canceladas; el ritual, con una prueba unitaria del mapeo de la sección a su segmento; en dos paneles la fila del ritual lleva la píldora; ADR-232). (MorePopoverTest (20 casos), entre ellos tappingMasOpensThePopoverBesideItAndChoosingMigradasShowsItClosesItAndPutsThePillOnMas, aTapOnTheScrimOverARowOnlyClosesThePopover y backClosesThePopoverFirstAndASecondBackReturnsToPendientes; MorphAnchoredTest.masIsItsSegmentGrown; NavCapsuleTest.onCanceladasOnlyMasIsSelectedAndItsStateIsCanceladas; SectionSlotsTest.onOnePaneTheMasOptionsAndTheRitualPutThePillOnMas; NavPaneTest.withADayOrTheSettingsThereIsNoPillAndNoSelectedRowAndTheRitualRowCarriesIt)
- [x] Sin sección activa (vista de un día; configuración abierta en la pantalla interior) no se muestra la píldora. (SectionIndicatorTest.createdOnADayThereIsNoPill; NavCapsuleTest.onADayViewNoSegmentIsSelectedAndMasHasNoState; NavAccessibilityTest.twoPanesOnTheSettingsNoPantallasRowIsSelectedAndThePillIsNotVisible)
- [x] El menú de pantallas (`ScreensMenu`) y el riel (`ActionRail`) no existen en ninguna de las dos pantallas. (NavRemovalTest.noRailOrScreensMenuInTheApp y theRailAndMenuFilesAreGone)
- [x] Pantalla interior: no hay cápsula ni círculos de Filtros y Configuración; la barra lateral es un panel de vidrio flotante con margen y esquinas redondeadas y nada se dibuja encima de ella. (ShellLayoutTest.onTwoPanesThereAreNoCirclesAndNoCapsule; NavPaneTest.theSidebarFloatsInsideTheNavigationPaneWithAnEightDpMarginAndNothingOverIt; TwoPaneLayoutTest.inTwoPanesTheSidebarFloatsWithItsGearAndOnlyThePlusIsInTheContentPane)
- [x] En la barra lateral, la fila activa de «Pantallas» lleva la píldora (vidrio neutro de selección), que se desliza entre filas al cambiar de sección; no queda la barrita fija de acento en esas filas, las filas conservan su orden de hoy y el día mostrado en «Fechas» y el archivo activo en «Archivos recientes» conservan su marcador (ADR-203). (NavPaneTest.thePillIsOnTheShownSectionsRowAndFollowsANavigation, noPantallasRowHasTheAccentMarkerWhileTheActiveRecentFileKeepsIt y thePantallasRowsKeepTheirOrderWrapAreAtLeast48DpAndTheirTextStartsTwelveDpIn)
- [x] El engrane a la derecha del título «Pantallas», fijo en el encabezado (no se desplaza con la lista del panel), abre la configuración en el panel derecho. (NavPaneTest.theFixedHeaderHoldsPantallasAndTheGearAndTheListScrollsBelowIt; TwoPaneLayoutTest.theGearOpensTheSettingsAndTheSidebarKeepsItsHeader)
- [x] «Filtros» en el bloque de Tags despliega en línea el día (accesos y calendario), incluir y excluir, Y/O y agrupar por tag, encima de los chips; la parte del día no aparece en la vista de un día abierta (D-04, D-20, ADR-264; fase 06.1); cada cambio se aplica al momento y el filtro resultante es el mismo que daría el filtro de la pantalla exterior; se despliega y se pliega con una animación corta ([18](18-morph-transitions.md)). (InlineFilterTest.tappingFiltrosShowsTheSheetsOptionsInItsOrderAboveTheTagChips, includingATagInlineAppliesAtOnceMarksTheRowAndGivesTheFilterOfTheSheet theOptionsUnfoldAndFoldLittleByLittleAndWhatIsBelowFollows, aShortcutNarrowsTheListAtOnceLightsTheRowWithNoTagAndTheSameChipTakesTheDayOut y aDayAndATagCombineAndATagTapKeepsTheDay; DayFilterUiTest.inTheSidebarTheFirstTapNarrowsTheListAtOnceTheSecondCompletesTheRangeAndTheThirdStartsAgain y theCalendarOfTheFilterStartsAtTheSameEdgeAndIsAsWideAsTheOneOfFechas; DayViewTest.onTwoPanesTheSidebarFilterOfADayHasNoDayPartAndTheListHasItBackWithItsDay; FilterSelectionTest.twoHundredRandomSequencesGiveTheSameFilterAndGroupModeAsTheSheet)
- [x] Pantalla exterior: la cápsula, los círculos y el «+» se ocultan al desplazar hacia abajo y reaparecen al subir o al detenerse. Pantalla interior: el «+» lo hace con la lista de contenido y la barra lateral nunca se oculta. (ShellLayoutTest.scrollingDownHidesTheCirclesTheCapsuleAndThePlusAndTheScrollStoppingRevealsThem y scrollingBackUpRevealsThemWhileTheFingerIsStillDown; NavPaneTest.scrollingTheSidebarHidesNothing y scrollingTheContentListHidesOnlyThePlus)
- [x] Modo zurdo: en la pantalla exterior la cápsula, los círculos y el «+» van a la izquierda y «Más» se abre hacia la derecha; en la interior la barra lateral va a la derecha y el «+» abajo a la izquierda del contenido. (LeftHandedTest.leftHandedPlacesTheCirclesAtTheTopStartAndTheCapsuleAndThePlusAtTheBottomStartWithTargetsOf48dp y leftHandedInnerScreenPutsTheSidebarAtTheRightEdgeInsetEightDpAndThePlusAtTheBottomStartOfTheContentPane; MorePopoverTest.leftHandedThePopoverMirrorsToTheRightOfTheCapsule)
- [x] Al plegar o desplegar se conserva la sección activa, la píldora ya está sobre ella y la forma vieja se funde en la nueva con `motion.fade` (o sin animación si la recreación de la actividad lo impide, ADR-206; hoy el cambio es instantáneo, ADR-232); al pasar a un panel el menú «Más» está cerrado; se conservan scroll, selección, filtro y hojas abiertas (las pruebas de continuidad siguen en verde). (ContinuityTest (27 casos), entre ellos thePillIsAlreadyOnTheActiveSectionAfterUnfoldingAndFolding y theOpenPopoverIsRemovedOnUnfoldingAndStartsClosedOnFolding)
- [x] Cada segmento, círculo y opción tiene etiqueta hablada y área táctil de al menos 48 dp; TalkBack lee como seleccionado el segmento o la fila activos. (NavAccessibilityTest (8 casos); NavCapsuleTest.tappingASegmentCallsItsCallbackOnceAndMasCallsOnMore)
- [x] Iconos de la cápsula (ADR-247): Pendientes, un círculo vacío (también activo, un anillo en acento); Notas, una hoja de nota con la esquina doblada, no tres líneas; Terminadas, un círculo con check; «Más», «···». (SectionIconsTest (4 casos))
- [x] Una pulsación larga en un segmento muestra su nombre en un tooltip junto a la cápsula, del lado del contenido, sin cambiar la sección ni abrir el menú; un arrastre después de la pulsación larga sigue cambiando de sección (ADR-247). (CapsuleNameTest.aLongPressShowsTheSegmentsNameAndChangesNothing, aLongPressOnMasSaysMasAndDoesNotOpenIt y aDragAfterALongPressStillChangesTheSectionAndTheTooltipGoes)
- [x] Tras un cambio de sección en un panel, el nombre de la sección se ve un instante junto a la píldora, del lado del contenido, y se va; no al abrir la app ni sin píldora; con reducir movimiento solo se funde (ADR-247). (CapsuleNameTest.afterASectionChangeTheNameShowsBesideThePillAnInstantThenGoes, noNameShowsAtLaunch, aDayViewHasNoPillSoNoName y withReduceMotionTheNameOnlyFades)
- [x] La píldora nunca se posa sobre «Más» salvo con Migradas, Canceladas o el ritual activos (ADR-247). (CapsuleNameTest.thePillNeverRestsOnMasAfterATapOnIt y withASectionInMasThePillRestsOnMas)
- [x] Todas las burbujas, el menú «Más» y la barra lateral usan el vidrio de `GlassBackend` con su respaldo sin blur, el borde con brillo arriba y la sombra `glass.shadow`; `glass.blur.rail` en las burbujas y el menú «Más» y `glass.blur.sheet` en la barra lateral; tarjetas y calendario no llevan vidrio. (GlassBackendTest.shadowTokensAreWhatTheUserChoseOnTheFold, theShadowIsChainedBeforeTheBackendModifier, surfaceUsesRailBlurAndTheDarkTintOverSurface0 y defaultBackendIsNative; el aspecto, visto en el Fold: la sombra en el plan 05.1-13 (ADR-253) y la revisión del plan 05.1-14)
- [x] Pulsar un segmento, un círculo, el «+» o una opción de «Más» escala a `press.scale.control` (0,92) con `spring.press` y da un brillo sutil; el resto de la app sigue en `press.scale` (0,96). (MotionTokensTest.pressScaleControlIs092AndPressScaleStays096 y aControlPressSettlesAtPressScaleControl; ShellLayoutTest.pressingASegmentScalesItToPressScaleControl, pressingACircleScalesItToPressScaleControl y pressingThePlusScalesItToPressScaleControl)
- [x] No se añade ninguna dependencia nueva (los iconos son vectores del proyecto). (`git diff 7dca7fc -- gradle/libs.versions.toml app/build.gradle.kts core/build.gradle.kts` vacío; NavRemovalTest)
- [x] En un panel la lista termina antes de la columna de los controles (52 dp de ancho, más 18 dp al borde, más 12 dp de hueco: 82 dp, ADR-250): nada de la lista pasa bajo la cápsula, los círculos o el «+», y el texto de las filas usa todo el ancho de su tarjeta, sin margen propio; en modo zurdo los 82 dp van al inicio, así que ningún control flotante tapa el círculo «Marcar como hecha»; con dos paneles no cambia nada; la lista empieza justo bajo el título, sin reservar arriba el espacio de los círculos (ADR-249); el margen inferior deja libre el «+» y el último elemento termina por encima de él. (ListMarginTest.rightHandedTheWholeListEndsBeforeTheControlsColumnAndNothingInItIsInset, leftHandedTheWholeListStartsAfterTheControlsColumnAndNothingInItIsInset, leftHandedNoCheckCircleIsUnderAFloatingControlAndATouchOnOneMarksOnlyItsLine, twoPanesRightHandedNoItemIsInset y twoPanesLeftHandedNoItemIsInset; ControlsClearanceTest.rightHandedNothingOfARowIsUnderAFloatingControl, leftHandedNothingOfARowIsUnderAFloatingControl y rightHandedAtRestTheFirstItemFollowsTheTitleUnderTheCircles; ShellLayoutTest.theBottomPaddingClearsOnlyThePlus y theLastRowEndsAboveThePlusSoItIsNeverCovered; visto en el Fold el 2026-12-12 (ADR-250))
- [x] Filtros, configuración, creación y swipes funcionan como antes; ninguna acción de navegación escribe en el archivo (las pruebas de integridad siguen en verde). (NavIntegrityTest (5 casos); la suite completa sin fallos)
- [x] G-05-1: `InnerScreenInstrumentedTest` pasa 5 de 5 en el Fold, incluida `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine`. (dispositivo: plan 05.1-14, `OK (5 tests)` en el Fold desplegado el 2026-12-10)
- [x] ADR-221: tras descartarse cualquier corrección de la lista («Corregir todo», la de un encabezado, «Pasar a nivel superior» o «Hacer subtarea de la anterior»; ADR-232), la lista «Problemas de formato» está cerrada y el aviso con «Ver qué pasó» se puede tocar (con una prueba). (FormatFixAllTest.aBatchLineChangedMeanwhileWritesNothingAndVerQuePasoNamesCorregirTodo, aStaleHeadingFixClosesTheListAndVerQuePasoIsTappable, aStaleHoistFromTheListClosesTheListAndVerQuePasoIsTappable y aStaleChildOfPreviousFromTheListClosesTheListAndVerQuePasoIsTappable)
- [x] Los fotogramas se vuelven a medir en el Fold con el método de 05-09 (`measure-frames.sh`); un resultado más de 1 ms peor (media de p90) que la versión anterior al cambio, medida en la misma sesión (ADR-237), se informa al usuario y no se acepta en silencio. (dispositivo: planes 05.1-16, 05.1-21 y 05.1-14; cada resultado más de 1 ms peor se informó y el usuario lo aceptó o lo cambió (ADR-237, ADR-238, ADR-244 y ADR-254))

## 8. Preguntas abiertas
- [ ] **Imágenes de referencia (nota, no bloquea este spec):** las tres imágenes que mencionó el usuario no llegaron; siguen pendientes del usuario y hacen falta antes de escribir la UI-SPEC de la fase 5.1.

### Resueltas
- **Valores de ADR-247** (ADR-257 (f), 2026-12-12): el aspecto del tooltip y del nombre de la sección, cuánto dura el instante, el divisor de «Más», el icono de Notas activo y el anillo de Pendientes activo se aceptan como el usuario los vio en el Fold el 2026-12-12: «Todo se ve y funciona bien».
Puntos abiertos de la petición del 2026-12-11, cerrados por el usuario en el Fold:
- **Cuánto margen superior** (ADR-249 (a), 2026-12-11): la lista empieza justo bajo el título, sin reservar arriba el espacio de los círculos: «no importa si lo tapan debe de mostrarse sin ese espacio en blanco gigantesco» (§3.6).
- **Lo que tapaba la cápsula en Terminadas** (ADR-250 (a), 2026-12-12): en un panel la lista entera termina antes de la columna de los controles, así que nada pasa bajo ellos: «Me gusta esta version de la apliación, trabajemosla con este por ahora. Todo se ve y funciona bien» (§3.6).
- **Tocar la franja final de una fila** (ADR-250 (a), 2026-12-12): ya no hay franja; el texto de las filas no lleva margen propio y la lista termina antes de los controles (§3.6, §6).

Respondidas por el usuario el 2026-12-08 con «Approve with all recommendations»: se aceptan todas las recomendaciones del agente (ADR-222 a ADR-229).
- **Lectura R-1 (ocultar al desplazar):** sí. En la pantalla exterior se ocultan todos los controles flotantes (cápsula, círculos, «+» y «Más»); en la interior solo el «+», con la lista de contenido, y la barra lateral nunca se oculta (§3.4, ADR-225).
- **Lectura R-2 (píldora en la barra lateral):** sí. La píldora es el fondo de selección de la fila activa de «Pantallas» y sustituye su barrita de acento solo ahí; el día mostrado en «Fechas» y el archivo activo en «Archivos recientes» conservan su marcador (ADR-203 sin cambio para ellos) (§3.1, §3.3, ADR-224).
- **Escala al pulsar:** token nuevo `press.scale.control` de 0,92 solo para estos controles (segmentos de la cápsula, círculos, «+», opciones de «Más» y, si llevan pulsación, las filas de la barra lateral); `press.scale` sigue en 0,96 para el resto de la app (ADR-106 sin cambio) (§4.3, ADR-229).
- **Spring de la píldora y de la lista:** `spring.snappy`, sin token nuevo (§4.3, ADR-227).
- **Sombra:** token nuevo `glass.shadow`; su valor se elige en el dispositivo durante la fase 5.1 (§4.2, ADR-229).
- **Tinte de la píldora:** vidrio neutro con el rol de selección (`selection`); el icono activo va en acento (§4.2, ADR-227).
- **Fundido al plegar (D11):** `motion.fade` (180 ms), sin token nuevo de 250 ms; si la recreación de la actividad lo impide, se acepta seguir sin animación (ADR-206) (§3.5, ADR-228).
- **Sentido del deslizamiento de la lista (D5):** al ir a una sección más abajo en la cápsula, la lista nueva entra desde abajo, y al revés; solo se desliza el contenido, no la barra lateral (§4.3, ADR-227).
- **Soltar un arrastre sobre «Más»:** abre el menú «Más» (§3.2, ADR-222).
- **Tocar fuera del menú «Más»:** hay velo y el toque solo cierra el menú, como ADR-167 (§3.2, ADR-223).
- **Filtros en línea:** cada cambio se aplica al momento (§3.3, ADR-224).
- **Engrane:** fijo en el encabezado de la barra lateral; no se desplaza con la lista del panel (§3.3, ADR-224).
- **Sin sección activa:** con la vista de un día, o con la configuración abierta en la pantalla interior, no hay píldora (§3.5).
- **Propuestas del agente:** las siete aceptadas: (a) círculos de 52 dp; (b) el rótulo pasa de «Filtrar» a «Filtros»; (c) el indicador de filtro activo pasa al círculo Filtros y al encabezado «Filtros»; (d) «Pantallas» conserva su orden de hoy, distinto del de la cápsula; (e) `glass.blur.rail` en las burbujas y el menú «Más» y `glass.blur.sheet` en la barra lateral; (f) el margen final de unos 64 dp se aplica solo al texto de las filas, no a su fondo ni a su swipe; (g) al pasar de dos paneles a uno el menú «Más» empieza cerrado.

Lecturas R-3 a R-8 de la UI-SPEC de la fase 5.1, confirmadas por el usuario el 2026-12-08 tal como estaban escritas («Accept all 6 (Recommended)», ADR-230):
- **R-3 (encabezado de la barra lateral):** el título «Pantallas» y el engrane forman una fila de encabezado fija y la lista se desplaza debajo (§3.3).
- **R-4 (sentido del deslizamiento en dos paneles):** «más abajo» se lee en el orden de la forma mostrada (§3.2, §4.3).
- **R-5 (margen final uniforme):** el margen de unos 64 dp va en el texto de todas las filas de un panel, no solo donde quedaría tapado (§3.6; modifica D14 y ADR-225 (c)).
- **R-6 (ejes):** la cápsula y los círculos a 8 dp del borde y el «+» a 16 dp, sin alinear (§3.2). **Revertida el 2026-12-09 por ADR-234:** 18 dp y ejes alineados.
- **R-7 (Filtros sin filtro):** con la configuración o el ritual en el panel de contenido, el encabezado «Filtros» queda atenuado, plegado e inerte (§3.3).
- **R-8 (alcance del velo):** el velo de «Más» cubre también la cápsula, los círculos y el «+»; solo un toque lo cierra y los arrastres se consumen (§3.2).

Preguntas Q3 y Q4 de la UI-SPEC de la fase 5.1 (consideraciones que la sonda de UI dejó sin resolver), respondidas por el usuario el 2026-12-08 (ADR-231):
- **Ventana baja:** «Circles join the bottom stack»: Configuración y Filtros pasan justo encima de la cápsula cuando no caben arriba sin solaparse (§3.2).
- **Cambios que no son entre secciones:** «Crossfade, no slide»: fundido `motion.fade`, sin deslizamiento (§4.3).

Preguntas abiertas 1 a 4 de la investigación de la fase 5.1 (`05.1-RESEARCH.md`), respondidas por el usuario el 2026-12-08 (ADR-232):
- **Ventana demasiado baja incluso para la columna apilada (por debajo de unos 470 dp):** los círculos de Configuración y Filtros se ocultan; solo se ven la cápsula y el «+»; vuelven al crecer la ventana (§3.2, §6; modifica ADR-231 (a)).
- **Qué elementos llevan el margen final de unos 64 dp:** todos los de la lista de un panel salvo el título (filas, fila de chips con «Quitar filtro», encabezados de grupo, «Ver todas», estados vacíos); fondos y swipes llegan al borde (§3.6; modifica ADR-230 R-5).
- **Alcance de ADR-221:** cualquier corrección de la lista que se descarte la cierra: «Corregir todo», la de un encabezado, «Pasar a nivel superior» y «Hacer subtarea de la anterior» (§3.9).
- **Píldora sobre «Más» con el ritual:** lectura confirmada: en un panel el criterio se comprueba con Migradas y Canceladas; el ritual, con una prueba unitaria del mapeo; en dos paneles la fila del ritual lleva la píldora (§3.2).
- **Nota sin pregunta (ya admitida por ADR-206 y ADR-228):** el fundido al plegar no es viable porque la actividad se recrea al cambiar de tamaño; el cambio de forma es instantáneo (§3.5, §4.3).

Punto abierto del modo zurdo de la fase 5.1 (`deferred-items.md`, hallado en 05.1-07 y 05.1-08), respondido por el usuario el 2026-12-09 (ADR-233):
- **Margen en modo zurdo:** «option 1 — shift the whole row content»: el margen de unos 64 dp va en el inicio y desplaza todo el contenido de la fila (círculo «Marcar como hecha» y texto), para que nada tocable quede bajo los controles flotantes de la izquierda; en modo diestro no cambia (§3.6; modifica ADR-230 R-5 y ADR-232 (b)).

Petición del usuario del 2026-12-09 (`05.1-REQUEST-MORPH.md`):
- **Alineación con el «+»:** respuesta «1.A»: la cápsula y los círculos a 18 dp del borde y el margen de la lista a 76 dp, donde arriba se lee 64 dp (§3.2, §3.6, ADR-234).
- **Lo que se abre nace de su origen:** [18](18-morph-transitions.md) (Aprobado), ADR-235 y ADR-236.

Petición del usuario del 2026-12-11 («Ajustes a la vista principal», puntos 1 a 3; el 4, la tarjeta de notas, queda en espera porque esa tarjeta no existe en dotmark) (ADR-247):
- **Los controles flotantes no deben tapar contenido:** ningún texto, tag ni parte tocable de una fila bajo un control, en los dos lados; se conservan los 76 dp; margen superior bajo los círculos; el margen inferior sobre el «+» ya se cumplía (§3.6, §3.7).
- **Iconos más claros:** círculo vacío, nota y círculo con check, sin el de tres líneas; tooltip con pulsación larga y el nombre un instante junto a la píldora al cambiar de sección (§3.2, §4.3, §4.4, §4.5).
- **«Más» separado:** divisor fino antes de «···»; la píldora nunca se posa sobre él salvo con Migradas, Canceladas o el ritual (§3.2). El menú que nace del botón ya existía ([18](18-morph-transitions.md)).

## 9. Estado
- **Estado:** Implementado (fase 5.1, 2026-12-12; aprobado el 2026-12-08); los cambios de la fase 06.1 (ADR-264), aprobados el 2026-12-15, sin implementar
- **Última actualización:** 2026-12-15
