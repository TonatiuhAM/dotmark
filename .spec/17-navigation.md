# 17 — Navegación Liquid Glass (cápsula de secciones y barra lateral)

> **Borrador** de la fase 5.1, pendiente de aprobación del usuario. Hasta que se apruebe, rige [14](14-foldable-layout.md) tal como está. Al aprobarse, sustituye en 14 el riel (§3.1, §3.4), el menú de pantallas (§3.2) y la parte del riel de §3.3 y §3.6 (ADR-222 a ADR-228, en Borrador).
> Origen: petición del usuario del 2026-12-08 y decisiones D1–D14 (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST.md` y `05.1-CONTEXT.md`). Las imágenes de referencia que mencionó el usuario no llegaron (§8).

## 1. Propósito
Que la navegación siga el lenguaje de Liquid Glass y se use con el pulgar en el Z Fold: las secciones se ven siempre y se cambian con un toque o un arrastre, con una píldora de vidrio que se desliza hasta la activa, y Filtros, Configuración y «+» son botones aparte. En la pantalla interior esos mismos controles toman la forma de la barra lateral; nunca se muestran las dos formas a la vez. Es un cambio de presentación y de navegación: la lógica de filtros, configuración, creación y escritura no cambia.

## 2. Alcance
### Incluye
- Pantalla exterior (un panel): la **cápsula de secciones** vertical con la **píldora**, el botón **«Más»** con su menú emergente, los **círculos** de Filtros y Configuración y el «+».
- Pantalla interior (dos paneles): la **barra lateral** de vidrio flotante como forma ancha de los mismos controles: «Pantallas» con la píldora, Filtros en línea en el bloque de Tags y el engrane en el encabezado.
- Material de vidrio completo en todos esos controles (D10) y su movimiento (píldora, efecto «gota», deslizamiento de la lista, pulsación).
- Ocultar al desplazar (D4), modo zurdo (D3), accesibilidad y la transición al plegar o desplegar (D11).
- Lo que se arrastra de la fase 5: el hueco G-05-1 y ADR-221 (§3.9).

### No incluye
- Pantallas, opciones de filtro o ajustes nuevos.
- Un pager horizontal sobre la lista (descartado en D1): los swipes de fila siguen siendo migrar y cancelar ([06](06-task-actions.md)).
- Una transición que transforme la cápsula en la barra lateral (morph compartido): descartada por ahora (D11); puede volver en la fase de pulido.
- Cambios en la lógica del filtro ([09](09-tags.md)), la configuración ([15](15-settings.md)), la creación ([07](07-create-entries.md)) o la escritura del archivo ([03](03-markdown-format.md), [04](04-file-sync.md)).
- DeX y teclado ([16](16-dex-keyboard.md)), salvo que la píldora sigue a la pantalla también cuando cambia por teclado.

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Qué se quita
- El botón **≡ «Pantallas»** del riel y el **menú de pantallas** (`ScreensMenu`) desaparecen en las dos pantallas (D8).
- El **riel de acciones** (`ActionRail`) desaparece: ni en la pantalla exterior ni en el panel de navegación de la interior (ADR-222, ADR-224).
- En la barra lateral, la barrita fija de acento de la fila activa de «Pantallas» se cambia por la píldora (lectura R-2, §8).

### 3.2 Pantalla exterior (un panel)
Todo flota **encima** de la lista; la lista no reserva una columna vacía (§3.6). Las posiciones son las del modo diestro; en modo zurdo van en espejo (§3.7).

- **Arriba a la derecha**, justo debajo del título de la pantalla, dos **círculos de vidrio** independientes, apilados en vertical con un hueco de unos 12 dp (D12):
  1. **Configuración** (arriba): abre la configuración ([15](15-settings.md)) como hoy.
  2. **Filtros**: abre la hoja del filtro ([09](09-tags.md)) como hoy el botón «Filtrar» del riel, con el mismo indicador de filtro activo (ADR-174).
- **En la mitad inferior**, al alcance del pulgar:
  - La **cápsula de secciones**: una sola cápsula vertical de vidrio, de 52 dp de ancho, con cuatro segmentos de 52 x 52 dp, en este orden de arriba abajo: **Pendientes**, **Notas**, **Terminadas** y **Más**; a 8 dp del borde de la pantalla, centrada en vertical en la mitad inferior y encima del «+» con un hueco de 12 dp (D14).
  - El **«+»** debajo, en su propio círculo, como hoy ([07](07-create-entries.md)).
- La cápsula, los círculos y el «+» se muestran sobre las pantallas de lista (las cinco listas y la vista de un día), donde hoy va el riel. La configuración y el ritual no los muestran, como hoy.

#### Flujo: cambiar de sección con un toque
1. El usuario toca un segmento.
2. La sección activa cambia a la del segmento.
3. La píldora se **desliza** desde el segmento anterior hasta el tocado con un spring de rebote ligero (unos 350–450 ms), sin desaparecer ni reaparecer (§4.3).
4. La lista sale y entra con un deslizamiento vertical en el sentido de la píldora, con el mismo spring (D5, §8).

#### Flujo: cambiar de sección arrastrando sobre la cápsula (D1)
1. El usuario apoya el dedo en la cápsula y lo arrastra hacia arriba o hacia abajo.
2. La píldora **sigue al dedo** durante el arrastre (su posición se interpola con el desplazamiento, no solo al terminar).
3. Al soltar, la píldora se asienta con el spring en el segmento más cercano y la sección pasa a la de ese segmento, con el deslizamiento de la lista del flujo anterior.
4. El arrastre sobre la cápsula no desplaza la lista. Soltar sobre «Más»: ver §8.

#### Flujo: «Más» (D8, D9)
1. El usuario toca «Más», el último segmento.
2. Se abre a su lado, hacia el lado del contenido, un **menú emergente** pequeño de vidrio con **Migradas**, **Canceladas** y **Ritual de migración**, cada uno con icono y rótulo. El ritual muestra «✓ hecho hoy» cuando corresponde ([10](10-migration-ritual.md)), como hoy en el menú de pantallas.
3. Elegir una opción la abre y cierra el menú; tocar fuera lo cierra sin cambiar nada; «atrás» lo cierra primero.
4. Mientras la sección activa es Migradas, Canceladas o el ritual, la píldora está sobre «Más» y ese segmento muestra el icono de la sección activa (D9).
5. El menú se oculta con la cápsula al desplazar la lista (D8).

### 3.3 Pantalla interior (dos paneles)
La barra lateral es la forma ancha de los controles de §3.2: con dos paneles **no** se muestran la cápsula, los círculos de Filtros y Configuración ni el menú «Más» (D11). El layout se elige por el tamaño de la ventana (`PaneLayout`, 600 x 600 dp, ADR-195), no por el modelo del teléfono, así que funciona en pantalla dividida.

- **Barra lateral flotante:** el panel de navegación es un panel de vidrio con un margen de unos 8–12 dp a su alrededor, esquinas redondeadas y el material de §4.2. **Nada flota encima de ella**: ni burbujas, ni el «+», ni un menú. Conserva la proporción 1/3 – 2/3 (ADR-091) y sus secciones de hoy (Pantallas, Tags, Fechas y Archivos recientes, [14](14-foldable-layout.md) §3.4).
- **Pantallas es el selector de sección:** sus seis filas (las cinco listas y el ritual) cambian la sección con un toque. La fila activa lleva la **misma píldora** que la cápsula: el fondo de selección de la fila, metido dentro de la fila, redondeado, con el mismo componente y material, que se **desliza en vertical** entre filas con el spring al cambiar de sección (lectura R-2, §8).
- **Configuración:** un **engrane** en el encabezado de la barra lateral, a la derecha del título «Pantallas» (D6). Abre la configuración en el panel derecho como hoy (ADR-193).
- **Filtros en línea (D7):** en el bloque de Tags, un encabezado «Filtros» con un icono que despliega ahí mismo, encima de los chips de tags, las mismas opciones que la hoja del filtro de hoy (incluir y excluir, Y/O y agrupar por tag, [09](09-tags.md)). Nada flota. Tocar un chip de tag sigue haciendo lo de hoy (ADR-185, ADR-186). Cómo se aplica: §8.
- **«+»:** se queda abajo a la derecha del panel de contenido, como hoy (ADR-211).
- Se conservan las reglas de la barra lateral que no son del riel: se muestra solo con el archivo cargado, recargando o en solo lectura (ADR-201), y está inerte bajo una hoja o «Ver qué pasó» (ADR-204, sin el menú, que ya no existe).

### 3.4 Ocultar al desplazar (D4, ADR-065, ADR-166)
- **Pantalla exterior:** la cápsula, los dos círculos, el «+» y, si está abierto, el menú «Más» se ocultan al desplazar la lista hacia abajo y reaparecen al desplazarla hacia arriba **y** cuando el desplazamiento se detiene; no se quedan ocultos tras un tiempo sin actividad. Usan la animación de ocultar y mostrar del riel de hoy.
- **Pantalla interior:** el «+» se oculta y reaparece con la lista de contenido; la barra lateral **nunca** se oculta (lectura R-1, §8). La regla de ocultar con la lista del panel (ADR-211 Q4) deja de aplicar porque ya no hay riel en el panel.
- Una lista que solo es desplazable por su margen inferior se comporta como cualquier lista (ADR-171).

### 3.5 Sección activa y continuidad
- La sección activa es la pantalla mostrada (`AppViewModel.screen`, la única fuente de verdad). La píldora de la cápsula y la de la barra lateral leen la misma sección, cada una con su geometría.
- Cambiar de pantalla por otra vía (atajo de teclado de [16](16-dex-keyboard.md), salir del ritual, un tag desde la configuración, ADR-187) también mueve la píldora.
- Al abrir o cerrar el plegable se conserva la sección activa y la píldora ya está sobre ella en la forma nueva. La forma vieja se funde en la nueva en unos 250 ms (D11, ADR-228). Se mantiene el contrato de continuidad de [14](14-foldable-layout.md) §3.5 (pantalla, scroll, selección, filtro y hojas abiertas) con un solo hueco `key("content")` (ADR-214).

### 3.6 Margen de la lista
- La lista ocupa todo el ancho y no reserva una columna para los controles. Solo lleva un margen final de unos 64 dp donde el texto importante quedaría tapado por la cápsula o los círculos (D14, §8).
- El margen inferior deja libre el «+» (y no el riel apilado, que ya no existe): modifica ADR-170 (ADR-225).

### 3.7 Modo zurdo (D3)
- **Pantalla exterior:** la cápsula, los dos círculos y el «+» pasan en espejo al lado izquierdo (como ADR-189); el menú «Más» se abre hacia el lado del contenido, a la derecha.
- **Pantalla interior:** la barra lateral va a la derecha como hoy (ADR-188) y el «+» abajo a la izquierda del panel de contenido (ADR-211 Q2).
- Nada más cambia de lado (ADR-191). El lado se pasa como parámetro, nunca por `CompositionLocal` ni por dirección de layout.

### 3.8 Lo que no cambia
- La lógica y las opciones del filtro, la agrupación y la fila de chips con «Quitar filtro» ([09](09-tags.md), ADR-174); la configuración y su contenido ([15](15-settings.md)); la creación desde «+» ([07](07-create-entries.md)).
- Los swipes de fila (migrar a la derecha, cancelar a la izquierda), el tap en el círculo y en el texto ([06](06-task-actions.md)).
- La integridad del archivo: ningún control de este spec escribe en el archivo; solo navegan o abren las superficies de siempre ([03](03-markdown-format.md), [04](04-file-sync.md)).
- **Solo lectura** (ADR-177): la cápsula, los círculos y la barra lateral se conservan para poder abrir la configuración y cambiar de archivo; el «+» queda desactivado; el filtro abre sobre una lista vacía y sin tags; la opción del ritual de «Más» solo cierra el menú y la fila del ritual de la barra lateral sigue inerte (ADR-201).

### 3.9 Lo que se arrastra de la fase 5
- **G-05-1:** en el Fold desplegado el riel del panel tapaba el calendario de «Fechas» y un toque en el día 1 abría la configuración. Como nada flota sobre la barra lateral (§3.3), la prueba del dispositivo `InnerScreenInstrumentedTest.aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` debe volver a pasar, y la suite `InnerScreenInstrumentedTest` debe pasar 5 de 5 (ADR-220).
- **ADR-221:** cuando «Corregir todo» o la corrección de un encabezado se descarta y aparece el aviso con «Ver qué pasó», la lista «Problemas de formato» se cierra para que el aviso sea visible ([03](03-markdown-format.md) §3.9, [14](14-foldable-layout.md) §6), con una prueba. Al implementarlo se quita «aún no implementado» de esas dos secciones.

## 4. UI e interacción
Tokens y valores en [01-design.md](01-design.md); este spec no los duplica.

### 4.1 Componentes (nombres propuestos)
- `SectionCapsule`: la cápsula de secciones de la pantalla exterior; sustituye a `ActionRail`.
- `LiquidPill`: la píldora, compartida por la cápsula y la fila activa de «Pantallas».
- `GlassCircleButton`: el círculo de vidrio de Filtros y Configuración; el «+» (`AddButton`) usa la misma familia visual.
- `MorePopover`: el menú emergente de «Más»; sustituye a `ScreensMenu`.
- `SectionIndicatorState`: la posición animada de la píldora, compartida por las dos formas.
- `NavPane`: la barra lateral, con el engrane y los Filtros en línea.

### 4.2 Material (D10)
- Vidrio completo en la cápsula, los círculos, el «+», el menú «Más» y la barra lateral: desenfoque real a través de `GlassBackend` con el respaldo translúcido sin blur; borde de 1 px con el brillo claro arriba que se desvanece hacia abajo (`glass.rim.*`); y una sombra suave y difusa (token nuevo, §8).
- Radio de blur: `glass.blur.rail` en la cápsula, los círculos, el «+» y el menú «Más»; `glass.blur.sheet` en la barra lateral, como hoy el panel (propuesta del agente).
- Las tarjetas de tareas y el calendario son contenido y no llevan vidrio.
- No se añade ninguna dependencia: los iconos se dibujan en el proyecto (Canvas o rutas `ImageVector`) imitando las formas de Material Symbols Rounded, sin `material-icons-extended` (D13).

### 4.3 Movimiento
- **Píldora:** al cambiar de sección se desliza con un spring de rebote ligero de unos 350–450 ms (token: §8). Mientras viaja se estira un poco en la dirección del movimiento, en proporción a la velocidad y con un tope, y vuelve a su forma al llegar (efecto «gota»). El tope exacto lo fija la UI-SPEC.
- **Lista al cambiar de sección:** se desliza en vertical en el sentido de la píldora, con el mismo spring (D5).
- **Pulsación** de cada segmento y círculo: escala de unos 0,92 con `spring.press` y un brillo sutil (`press.brighten`); valor de la escala en §8.
- **Ocultar al desplazar:** la animación del riel de hoy (`spring.bouncy`).
- **Plegar o desplegar:** fundido cruzado de unos 250 ms entre la forma vieja y la nueva (D11).
- Con reducir movimiento: los springs pasan a `spring.reduced`, el estiramiento «gota» no se hace y el deslizamiento de la lista se cambia por `motion.fade.reduced` ([01](01-design.md) §8).

### 4.4 Iconos y estados (D13)
- Pendientes: círculo tipo botón de radio; Notas: texto corto o notas; Terminadas: círculo con marca; Más: `more_horiz`. En el menú «Más»: Migradas, una flecha; Canceladas, tachado o cancelar; Ritual, su propio icono.
- El icono activo va relleno en el color de acento; los inactivos, con contorno y atenuados.

### 4.5 Accesibilidad
- Cada segmento, círculo y opción de «Más» tiene su etiqueta hablada: «Pendientes», «Notas», «Terminadas», «Más», «Configuración», «Filtros», «Agregar» y los nombres de las opciones (§8 sobre «Filtros»).
- Área táctil de al menos 48 dp en todos ellos (los segmentos miden 52 x 52 dp).
- TalkBack lee el segmento o la fila de «Pantallas» activos como seleccionados; cuando la sección activa está en «Más», el segmento «Más» se lee seleccionado junto con el nombre de la sección.
- El menú «Más» tiene un título hablado («Más», el nombre de su botón) y se cierra con «atrás»; el engrane se lee «Configuración» y el icono de Filtros en línea dice si está desplegado o plegado.

## 5. Datos y dependencias
- Lee: la pantalla mostrada (`AppViewModel.screen`), el filtro y el modo agrupar de la pantalla ([09](09-tags.md)), «Modo zurdo» ([15](15-settings.md)), el estado del archivo ([04](04-file-sync.md)) y el tamaño de la ventana (`PaneLayout`).
- No escribe en el archivo.
- Depende de: [01-design.md](01-design.md) (vidrio, springs, pulsación), [14-foldable-layout.md](14-foldable-layout.md) (paneles, continuidad, modo zurdo), [09-tags.md](09-tags.md) (filtro), [15-settings.md](15-settings.md), [10-migration-ritual.md](10-migration-ritual.md) y [05-views.md](05-views.md) (las pantallas).
- La usan: todas las pantallas de lista en las dos disposiciones.
- Decisiones: ADR-222 a ADR-228 (Borrador).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Pantalla dividida o ventana menor de 600 x 600 dp | Forma de un panel (cápsula y círculos), aunque el teléfono esté abierto (ADR-195). |
| Plegar o desplegar con el menú «Más» abierto | Al pasar a dos paneles el menú deja de existir; la sección activa se conserva. Al volver a un panel, el menú está cerrado (§8). |
| Plegar o desplegar con la hoja del filtro abierta | La hoja se conserva con su contenido, como hoy (14 §3.5). |
| Plegar o desplegar a mitad de un arrastre en la cápsula | El arrastre se cancela y la sección no cambia, como el swipe de fila (ADR-163; propuesta del agente). |
| Lista corta sin scroll | Los controles siempre visibles. |
| Vista de un día (sin sección activa) | Ver §8. |
| Archivo de solo lectura | §3.8. |
| Primer uso, sin permiso, archivo no encontrado o error de lectura | Como hoy: la tarjeta de estado ocupa la pantalla (ADR-177, ADR-201). |

## 7. Criterios de aceptación
- [ ] Pantalla exterior: una cápsula vertical con Pendientes, Notas, Terminadas y Más, sin el botón ≡; Filtros y Configuración en círculos separados arriba a la derecha, debajo del título, con un hueco visible; el «+» separado debajo de la cápsula.
- [ ] Un toque en un segmento cambia la sección y la píldora se desliza hasta él con spring, sin desaparecer ni reaparecer.
- [ ] Arrastrar arriba o abajo sobre la cápsula mueve la píldora con el dedo y, al soltar, deja la sección del segmento más cercano; un swipe horizontal sobre una fila sigue migrando o cancelando.
- [ ] La píldora se estira en la dirección del movimiento mientras viaja y vuelve a su forma al llegar; con reducir movimiento no se estira.
- [ ] Al cambiar de sección la lista se desliza en vertical en el sentido de la píldora.
- [ ] «Más» abre un menú de vidrio con Migradas, Canceladas y Ritual de migración; elegir una opción la abre y cierra el menú; tocar fuera o «atrás» lo cierra; con una de ellas activa, la píldora está sobre «Más» y el segmento muestra su icono.
- [ ] El menú de pantallas (`ScreensMenu`) y el riel (`ActionRail`) no existen en ninguna de las dos pantallas.
- [ ] Pantalla interior: no hay cápsula ni círculos de Filtros y Configuración; la barra lateral es un panel de vidrio flotante con margen y esquinas redondeadas y nada se dibuja encima de ella.
- [ ] En la barra lateral, la fila activa de «Pantallas» lleva la píldora, que se desliza entre filas al cambiar de sección; no queda la barrita fija de acento en esas filas.
- [ ] El engrane a la derecha del título «Pantallas» abre la configuración en el panel derecho.
- [ ] «Filtros» en el bloque de Tags despliega en línea incluir y excluir, Y/O y agrupar por tag, encima de los chips, y el filtro resultante es el mismo que daría la hoja.
- [ ] Pantalla exterior: la cápsula, los círculos y el «+» se ocultan al desplazar hacia abajo y reaparecen al subir o al detenerse. Pantalla interior: el «+» lo hace con la lista de contenido y la barra lateral nunca se oculta.
- [ ] Modo zurdo: en la pantalla exterior la cápsula, los círculos y el «+» van a la izquierda y «Más» se abre hacia la derecha; en la interior la barra lateral va a la derecha y el «+» abajo a la izquierda del contenido.
- [ ] Al plegar o desplegar se conserva la sección activa, la píldora ya está sobre ella y la forma vieja se funde en la nueva; se conservan scroll, selección, filtro y hojas abiertas (las pruebas de continuidad siguen en verde).
- [ ] Cada segmento, círculo y opción tiene etiqueta hablada y área táctil de al menos 48 dp; TalkBack lee como seleccionado el segmento o la fila activos.
- [ ] Todas las burbujas, el menú «Más» y la barra lateral usan el vidrio de `GlassBackend` con su respaldo sin blur, el borde con brillo arriba y la sombra; tarjetas y calendario no llevan vidrio.
- [ ] Pulsar un segmento o un círculo escala con spring y da un brillo sutil.
- [ ] No se añade ninguna dependencia nueva (los iconos son vectores del proyecto).
- [ ] La lista no reserva una columna vacía: solo un margen final donde el texto quedaría tapado, y un margen inferior que deja libre el «+».
- [ ] Filtros, configuración, creación y swipes funcionan como antes; ninguna acción de navegación escribe en el archivo (las pruebas de integridad siguen en verde).
- [ ] G-05-1: `InnerScreenInstrumentedTest` pasa 5 de 5 en el Fold, incluida `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine`.
- [ ] ADR-221: tras descartarse «Corregir todo» o la corrección de un encabezado, la lista «Problemas de formato» está cerrada y el aviso con «Ver qué pasó» se puede tocar (con una prueba).
- [ ] Los fotogramas se vuelven a medir en el Fold con el método de 05-09 (`measure-frames.sh`); un resultado claramente peor que el aceptado en ADR-220 (unos 10 ms de p90) se informa al usuario y no se acepta en silencio.

## 8. Preguntas abiertas
- [ ] **Lectura R-1 (ocultar al desplazar):** en la pantalla exterior se ocultan todos los controles flotantes (cápsula, círculos, «+» y «Más»); en la interior solo el «+», con la lista de contenido, y la barra lateral nunca se oculta. ¿Correcto?
- [ ] **Lectura R-2 (píldora en la barra lateral):** la píldora es el fondo de selección de la fila activa de «Pantallas» (dentro de la fila, redondeada, mismo componente y material que en la cápsula) y sustituye la barrita de acento. ¿Correcto? ¿Y el día mostrado en «Fechas» y el archivo activo en «Archivos recientes», que hoy llevan la misma barrita (ADR-203), la conservan o también la pierden?
- [ ] **Escala al pulsar:** la petición dice unos 0,92 y D10 dice usar los tokens de la fase 1, pero `press.scale` es 0,96 (ADR-106, elegido por el usuario). ¿0,92 solo para estos controles (token nuevo), cambiar el token para toda la app, o quedarse en 0,96?
- [ ] **Spring de la píldora y de la lista:** ningún token dura exactamente 350–450 ms. Propuesta del agente: `spring.snappy` (ζ 0,85, rebote 0,15, hoy sin uso). ¿Vale, o se quiere un token nuevo?
- [ ] **Sombra:** no hay token de sombra en [01](01-design.md). ¿Se crea un token nuevo (`glass.shadow`) cuyo valor se elige en el dispositivo, como los de la fase 0?
- [ ] **Tinte de la píldora:** ¿tinte de acento o neutro (`selection`)? El icono activo ya va en acento (D13).
- [ ] **Fundido al plegar (D11):** 250 ms no es un token (`motion.fade` es 180 ms). ¿Token nuevo de 250 ms o `motion.fade`? Y si plegar recrea la actividad y el fundido no es viable, ¿se acepta seguir sin animación (ADR-206)?
- [ ] **Sentido del deslizamiento de la lista (D5):** al ir a una sección de más abajo, ¿la lista nueva entra desde abajo (como avanzar en un carrusel) o el contenido se mueve hacia abajo, en el mismo sentido que la píldora? ¿Se aplica también al tocar una fila de la barra lateral?
- [ ] **Soltar un arrastre sobre «Más»:** ¿abre el menú «Más» (y la píldora vuelve a la sección activa hasta elegir), o la píldora vuelve sin abrir nada?
- [ ] **Tocar fuera del menú «Más»:** ¿lleva velo (hoy el del menú de pantallas es negro con alfa 0,32, ADR-167) y el toque solo cierra el menú, o el toque también llega a la lista?
- [ ] **Filtros en línea:** ¿cada cambio se aplica al momento, o con un botón «Aplicar filtro» como la hoja?
- [ ] **Engrane:** ¿fijo arriba de la barra lateral, o se desplaza con la lista del panel como el título «Pantallas»?
- [ ] **Sin sección activa:** con la vista de un día (y, en la pantalla interior, con la configuración abierta), ¿no hay píldora en la cápsula ni en «Pantallas», como hoy el menú abierto desde un día no marca ninguna lista?
- [ ] **Propuestas del agente a confirmar:** (a) los círculos de Filtros y Configuración miden 52 dp, como los segmentos; (b) la etiqueta del botón pasa de «Filtrar» a «Filtros», como en la petición; (c) el indicador de filtro activo del riel pasa al círculo Filtros y, en la barra lateral, al encabezado «Filtros»; (d) las seis filas de «Pantallas» conservan su orden de hoy (Pendientes, Terminadas, Migradas, Canceladas, Notas, Ritual), distinto del de la cápsula; (e) radio de blur `glass.blur.rail` en las burbujas y el menú «Más» y `glass.blur.sheet` en la barra lateral; (f) el margen final de unos 64 dp se aplica al texto de las filas, no a su fondo ni a su swipe; (g) al pasar de dos paneles a uno el menú «Más» empieza cerrado.
- [ ] **Imágenes de referencia:** las tres imágenes que mencionó el usuario no llegaron; hacen falta antes de escribir la UI-SPEC de la fase 5.1.

## 9. Estado
- **Estado:** Borrador
- **Última actualización:** 2026-12-08
