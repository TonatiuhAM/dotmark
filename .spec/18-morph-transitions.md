# 18 — Transiciones morph: todo lo que se abre nace de su origen

> **Aprobado** por el usuario el 2026-12-09, junto con ADR-235 y ADR-236 (respuestas «1.A , 2.Recommended, 3.Recommended, 4.recommended, 5.recommended»). Forma parte de la fase 5.1 (decisión 2 del usuario del 2026-12-09).
> Origen: petición del usuario del 2026-12-09, el inventario de puntos de apertura (paso 1a) y las cinco decisiones del usuario del mismo día (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-MORPH.md`). La alineación de la cápsula y los círculos con el «+», pedida en el mismo mensaje, está en [17](17-navigation.md) §3.2 y ADR-234, no aquí.

## 1. Propósito
Hoy los menús, hojas, paneles y pantallas aparecen deslizándose desde abajo o escalando desde un punto fijo, sin importar qué los abrió. En el lenguaje de Liquid Glass nada aparece de la nada: el elemento que se toca y lo que abre son **la misma superficie**, que crece y cambia de posición, tamaño y radio de esquinas hasta ser el destino, y al cerrar se encoge de vuelta hasta ser el elemento original. Este spec fija esa transición (morph o *container transform*) para todos los puntos de la app que abren algo. Es solo presentación y movimiento: la lógica de crear, editar, filtrar y configurar no cambia.

## 2. Alcance
### Incluye
- Los 14 puntos de apertura del inventario y el compositor de hijas (§3.4), en un panel y en dos paneles, con su tipo de destino: **anclado**, **panel** o **pantalla completa** (§3.2).
- El caso especial de la tarjeta de tarea o nota que se convierte en el panel de edición, con elementos compartidos (§3.3).
- El «Filtros» en línea de la barra lateral: se queda como expansión en línea, con una animación corta de desplegar y plegar (decisión 3).
- El velo atenuado, el material durante el vuelo, el atrás predictivo, la interrupción, reducir movimiento y la accesibilidad (§4).
- **Un solo sistema reutilizable** para todas estas transiciones (§4.1).

### No incluye [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- **Menú contextual de pulsación larga:** lo crea [06](06-task-actions.md) §3.4.4 (ADR-250): la tarjeta se eleva y el menú nace de ella, como un menú anclado.
- El `ContextMenu` de clic derecho de [16](16-dex-keyboard.md): aún no está implementado; si nace de la fila lo decidirá ese spec (ADR-236). Lo mismo las aperturas por teclado de [16](16-dex-keyboard.md).
- **Cambios de sección:** la cápsula, las filas de «Pantallas», Migradas y Canceladas desde «Más» y «Ver todas» **conservan el deslizamiento vertical** de [17](17-navigation.md) §4.3 (decisión 4). La píldora tampoco cambia.
- **Selectores del sistema** (selector de archivos y ajustes del sistema): son otra ventana, fuera de la app.
- **Plegar o desplegar:** el cambio de forma sigue instantáneo (ADR-232 (e)); la transformación de la cápsula en la barra lateral sigue descartada (ADR-228).
- Elementos que no abren nada (inventario, «Sin cambio»): el círculo ✓, los swipes, los chips de tag, los archivos recientes, «Quitar filtro», el aviso de deshacer, los banners y el cambio de tarjeta del ritual.
- Cambios de lógica: crear ([07](07-create-entries.md)), editar ([06](06-task-actions.md), [08](08-notes.md)), corregir ([03](03-markdown-format.md) §3.9), filtrar ([09](09-tags.md); la fase 06.1 añade al filtro la parte del día, ADR-264, que cambia el contenido y el número de opciones de la superficie, no cómo nace), configurar ([15](15-settings.md)) y la escritura del archivo ([04](04-file-sync.md)). El contenido de cada superficie, sus botones y sus títulos hablados no cambian.

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Regla general
1. El usuario toca un elemento que abre algo (el **origen**).
2. El origen y el destino son **la misma superficie**: crece y cambia de posición, tamaño y radio de esquinas hasta convertirse en el destino. No aparece una superficie nueva encima del origen.
3. Mientras el destino está abierto, el origen no se dibuja en su sitio (se convirtió en el destino) y lo que lo rodea no se mueve.
4. Al cerrar (velo, «atrás», Esc, botón de cerrar o la acción que lo cierra, como hoy), el destino se **encoge de vuelta hasta ser el origen, en su posición actual**.

### 3.2 Tipos de destino
| Tipo | Ejemplos | Cómo se abre | Cómo se cierra |
|---|---|---|---|
| **Anclado** (menú o popover) | «Más», Filtros en un panel | Queda **anclado** al origen. Crece desde él **hacia donde hay espacio**, con el pivote en el **centro del origen** (no en el centro de la pantalla). Las opciones aparecen **escalonadas**, 25 ms entre una y la siguiente. | Se encoge hasta el origen. |
| **Panel** (panel o diálogo) | «+», edición de una tarjeta, listas y confirmaciones de formato, «Ver qué pasó», selector de hora | El origen se expande hasta la forma y la posición del panel. El **contenido del panel aparece con un fundido que empieza al 50 % de la expansión**, no al inicio. | Se encoge hasta el origen. |
| **Pantalla completa** | Configuración, ritual, vista de un día | El origen se expande hasta ocupar la pantalla (en dos paneles, ver §3.4) y sus esquinas pasan a las de la pantalla. | Se encoge de regreso al origen. |

### 3.3 Caso especial: tarjeta de tarea o nota → panel de edición
1. Al tocar el texto de una tarjeta ([06](06-task-actions.md)), **esa tarjeta** se expande y se convierte en el panel de edición. No aparece un panel nuevo encima.
2. **Elementos compartidos:** el **título (texto) y los chips de tag** viajan desde su lugar en la tarjeta a su lugar en el panel, en vez de desaparecer y reaparecer. El **círculo de estado (✓) y la fecha se funden**: el panel de edición no los muestra y su contenido no cambia (ADR-236). Un elemento que la fila no dibuja (ADR-165) no viaja. Los chips de la tarjeta viajan a sus **píldoras asignadas** en la fila de tags del panel ([06](06-task-actions.md) §3.4.1), que empieza por ellas. El que quede **fuera de la parte visible** de esa fila, al abrir o al cerrar, se funde en su sitio en vez de viajar (ADR-239).
3. El panel de edición queda **acoplado abajo**, donde está hoy la hoja de edición, con el teclado debajo (decisión 5), y en reposo es de vidrio, como la hoja de hoy (ADR-236). En dos paneles, sobre el panel derecho y a su ancho (ADR-194).
4. Mientras está abierto, el **hueco de la tarjeta en la lista se conserva**: la lista no salta ni se reacomoda.
5. Al cerrar, el panel se encoge de vuelta a la tarjeta **en su posición actual**.
6. Si al cerrar la tarjeta **ya no está visible** (la lista se movió) o el cambio la **saca de la sección** (por ejemplo, se marcó como hecha), el panel cierra con un **fundido y una escala corta**, y después se anima la salida de la fila de la lista (la animación de salida de [01](01-design.md) §8).
7. Tocar el **círculo** de la tarjeta **no** abre el panel: sigue marcando o desmarcando como hoy ([06](06-task-actions.md)).

### 3.4 Superficies por origen [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
El tipo y el destino vienen del inventario del 2026-12-09 y de las decisiones del usuario. «Sin cambio» = el destino y su contenido son los de hoy; solo cambia cómo nace y cómo se va.

| # | Origen | Abre | Tipo | Un panel: origen y destino | Dos paneles: origen y destino |
|---|---|---|---|---|---|
| 1 | «+» (`AddButton`) | Compositor (`EntryComposer`) | Panel | Del «+» flotante al panel acoplado abajo. El icono «+» **rota unos 45° y se desvanece** durante la expansión; al cerrar el panel vuelve a ser el «+». | Del «+» abajo del panel de contenido (ADR-224 (d)) al panel sobre el panel derecho, a su ancho (ADR-194); el mismo giro del icono. |
| 2 | Círculo Filtros | Filtro (contenido de `TagFilterSheet`, con «Aplicar filtro») | Anclado | **Popover anclado** que crece desde el círculo **hacia abajo y hacia el lado del contenido** (a la izquierda en modo diestro, a la derecha en modo zurdo) (decisión 3), de 320 dp de ancho como máximo y con desplazamiento interior si no cabe en el alto disponible. Cada fila o bloque es una opción del escalonado: con la parte del día (todas las pantallas de entradas) son **cinco opciones**, el día, «Incluir», Y/O, «Excluir» y el interruptor de agrupar, y después su botón «Aplicar filtro»; sin ella (vista de un día abierta, [09](09-tags.md) §3.3.1), **cuatro** y su botón (ADR-264). El calendario del filtro se despliega **en línea** dentro del popover, sin morph ni velo. | No hay círculo: ver fila 14. |
| 3 | Círculo Configuración / engrane del encabezado de la barra lateral | Configuración (`SettingsScreen`) | Pantalla completa | Del círculo a toda la pantalla. | Del engrane al panel de contenido, donde se abre hoy (ADR-193): lo llena entero y la barra lateral sigue a la vista. |
| 4 | «Más» (toque, o soltar un arrastre sobre él; el origen es el **segmento** en los dos casos) | Menú «Más» (`MorePopover`) | Anclado | Del segmento «Más» hacia el lado del contenido y hacia donde hay espacio; opciones escalonadas. | No existe (ADR-224). |
| 5 | «Ritual de migración» | Ritual (`RitualScreen`) | Pantalla completa | De la opción «Ritual de migración» del menú «Más» a toda la pantalla; como el menú se cierra al abrirlo, **vuelve al segmento «Más»**. | **Sin morph:** la fila del ritual de «Pantallas» conserva el deslizamiento, como las demás (decisión 4). |
| 6 | Tarjeta de tarea o nota (toque en el texto) | Edición (`EditSheet`) | Panel con elementos compartidos | §3.3. | §3.3, sobre el panel derecho. |
| 7 | Insignia «Corregir» de una fila mal formada | Edición con las correcciones | Panel (como 6) | Como la fila 6: el origen es la **tarjeta entera**, no la insignia. | Igual, sobre el panel derecho. |
| 8 | «Revisar» del banner de formato | Lista «Problemas de formato» | Panel (alto) | Del botón «Revisar» al panel alto de hoy. | Igual, sobre el panel derecho. |
| 9 | «Corregir» en la lista de formato | Correcciones o confirmación de encabezado | Panel | Del botón «Corregir» de esa entrada, **dentro de la lista**, al panel; queda encima de la lista (§3.6). | Igual. |
| 10 | «Corregir todo» | Confirmación de «Corregir todo» (ADR-210) | Panel | Del botón «Corregir todo» de la lista al panel; queda encima de la lista (§3.6). | Igual. |
| 11 | «Ver qué pasó» | Panel «Ver qué pasó» (`DiscardPanel`) | Panel | Del **botón** «Ver qué pasó», no del banner entero. Pierde su aparición sin animación (ADR-178 punto 38). | Igual, sobre el panel derecho. |
| 12 | Botón de hora de una notificación (Configuración) | Selector de hora (`TimePickerSheet`) | Panel | Del botón de hora al panel acoplado abajo. | Igual, dentro del panel de contenido. |
| 13 | Día del calendario de «Fechas» | Vista de un día | Pantalla completa | La vista de un día no se abre desde un panel (no hay calendario); ver §6. | Del día tocado al panel de contenido, que llena entero; la barra lateral sigue a la vista (decisión 4). |
| 14 | «Filtros» de la barra lateral | Opciones del filtro en línea | Expansión en línea | No existe. | Sigue siendo **expansión en línea** encima de los chips ([17](17-navigation.md) §3.3), con una **animación corta de desplegar y plegar**; no es un morph ni lleva velo (decisión 3). Con la parte del día, el bloque «Día» va el primero y su calendario se despliega también en línea (ADR-264). |
| 15 | «Añadir subtarea» y «Añadir subnota» del panel de edición (fuera del inventario, ADR-236) | Compositor de hijas | Panel | Del botón al panel. El panel de edición se cierra al abrirlo, así que **se cierra con el fundido y la escala corta** (§3.5). | Igual, sobre el panel derecho. |
| 16 | «Borrar» del panel de edición (ADR-241) | Confirmación de borrado | Panel | Del botón «Borrar» al panel acoplado abajo; queda encima del de edición (§3.6). | Igual, sobre el panel derecho. |

### 3.5 Cerrar, atrás predictivo e interrupción
- **Atrás predictivo de Android:** con el gesto atrás, lo abierto se va **encogiendo hacia su origen siguiendo el dedo**. Si se suelta pasado el punto de confirmación del sistema, el cierre se completa; si no, se **revierte** y lo abierto vuelve a su tamaño.
- En las versiones de Android sin atrás predictivo, «atrás» cierra con la transición normal.
- **Interrumpible:** si se toca (velo, origen u otro control que cierre) mientras algo se abre o se cierra, la transición **se revierte desde donde va**, sin saltos de posición, tamaño, radio ni opacidad.
- **Origen no visible** al cerrar (o al abrir por una vía sin origen a la vista): en **todos** los casos, el mismo **fundido y escala corta** (0,92, ADR-238) que la tarjeta (§3.3).
- **Abrir algo mientras otro se cierra:** los dos se animan **a la vez**, cada uno hacia o desde su origen.
- **Reducir movimiento con el gesto atrás:** mientras se arrastra no se mueve nada; al soltar, el fundido de §4.3.
- El orden de cierre con «atrás» no cambia: primero lo de más arriba (§3.6).
- **Otros cambios de pantalla:** todo cambio a una pantalla que no es sección o desde ella que no esté en §3.4 (por ejemplo, un tag tocado desde la configuración, ADR-187) conserva el fundido `motion.fade` de ADR-231 (b).

### 3.6 Superficies apiladas
- Cuando una superficie se abre desde otra que sigue abierta (por ejemplo, la lista «Problemas de formato» y encima las correcciones o la confirmación de «Corregir todo»), la de arriba **nace de su origen dentro de la de abajo** (el botón «Corregir» o «Corregir todo» de la lista) y se encoge de vuelta a él.
- El orden de «atrás» y de las capas no cambia: «atrás» cierra primero la de arriba.
- Si dos superficies apiladas se cierran **a la vez** (por ejemplo, por ADR-221), solo la **de abajo** hace el morph a su origen; la de arriba se va con el fundido y la escala corta (su origen se va con la de abajo).
- **Confirmar el borrado** (fila 16) cierra las dos a la vez: la confirmación, con el fundido y la escala corta, y el panel de edición, como una tarjeta que sale de la lista (§3.3). Cancelar la encoge hasta «Borrar» y el panel de edición sigue abierto.
- ADR-221 no cambia: cuando una corrección se descarta, la lista se cierra para que se vea el aviso con «Ver qué pasó».

### 3.7 Lo que no cambia
- El contenido, los botones, los textos y los títulos hablados de cada superficie.
- El orden de capas: aviso de deshacer, velo y, encima, menús y hojas (ADR-173 punto 49).
- La posición final de cada panel: los paneles acoplados abajo siguen abajo; en dos paneles, sobre el panel derecho y a su ancho (ADR-194). El panel «Ver qué pasó» conserva su ancho máximo de 560 dp (ADR-173 punto 48).
- Solo lectura (ADR-177): lo que hoy está desactivado o solo cierra sigue igual y no hace morph (§6).
- La integridad del archivo: nada de este spec escribe en el archivo ([03](03-markdown-format.md), [04](04-file-sync.md)).

## 4. UI e interacción
Tokens y valores en [01-design.md](01-design.md); este spec no los duplica.

### 4.1 Un solo sistema reutilizable
- Hay **un solo componente o mecanismo** para esta transición, usado en todos los puntos de §3.4: recibe el elemento de origen y el contenido de destino, con el tipo de destino (anclado, panel o pantalla completa) y los elementos compartidos cuando los hay.
- **Nada de animaciones hechas a mano por pantalla:** todas las aperturas se sienten iguales. El menú «Más», el panel «Ver qué pasó» y la configuración pierden su animación propia, y las hojas de hoy pasan a ser destinos tipo panel de este sistema.
- Un botón o diálogo nuevo en el futuro debe poder usarlo **con una línea** en el origen y su destino.
- **Nombres (ADR-255):** el mecanismo es `MorphHost`; el origen se conecta con `Modifier.morphSource` y el destino es una `MorphSurface`; sus valores propios están en `MorphTokens`.
- La petición sugiere basarlo en `SharedTransitionLayout` / `sharedBounds` de Compose «o lo equivalente del stack actual». Las superficies siguen dibujándose dentro de la ventana, sin `Dialog`, `ModalBottomSheet` ni `Popup` (UI-SPEC 05.1: una ventana aparte rompe el fondo del vidrio nativo).

### 4.2 Material y velo
- La superficie **conserva el material Liquid Glass** (`GlassSurface`, [01](01-design.md) §3.1) durante toda la transformación. El panel de edición (filas 6 y 7) **termina en vidrio**, como la hoja de hoy; la petición permitía que terminara sólido y el usuario no lo usa (ADR-236). Los destinos a pantalla completa vuelan **sin desenfoque**, con el tinte y el borde del vidrio sobre un fondo opaco (ADR-244), y acaban con su aspecto de hoy.
- Mientras algo está abierto, el fondo lleva un **velo atenuado, sin desenfoque** (ADR-238), que se va junto con el cierre (con el mismo avance, también en el atrás predictivo). La atenuación es la de hoy (negro con alfa 0,32, ADR-167, ADR-223). Su alcance (qué cubre) es el de hoy para cada superficie, y sigue siendo un botón «Cerrar» (ADR-180).
- La expansión en línea de «Filtros» (fila 14) no lleva velo.

### 4.3 Movimiento [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- **Spring en todo**, sin curvas lineales.
- **Abrir:** unos 350–450 ms con un **rebote ligero**. **Cerrar:** algo más rápido, unos 250–300 ms. Tokens `spring.morph.open` y `spring.morph.close` de [01](01-design.md) §8 (ADR-236). Un vuelo se da por asentado cuando todos los fotogramas siguientes quedan a menos del 1 % del recorrido (ADR-256 (a)).
- **Anclado:** opciones escalonadas 25 ms; pivote en el centro del origen. El popover de Filtros tiene cinco opciones y después su botón cuando muestra la parte del día, cuatro y el botón cuando no (ADR-264).
- **Panel:** el contenido empieza a aparecer, con un fundido, al 50 % de la expansión.
- **Pantalla completa:** las esquinas pasan de las del origen a las de la pantalla (o del panel de contenido en dos paneles).
- **«+»:** el icono rota unos 45° y se desvanece al abrir; vuelve al cerrar.
- **«Filtros» en línea:** animación corta de desplegar y plegar con `spring.snappy`, el de la píldora de la cápsula. El calendario del filtro por día se despliega igual, en línea y sin morph ni velo; con «reducir movimiento», solo un fundido (ADR-264).
- **Reducir movimiento:** con la preferencia del sistema activa, toda apertura y cierre de este spec es un **fundido corto** `motion.fade.reduced` (150 ms), sin cambio de posición, tamaño ni radio, sin viaje de elementos compartidos y sin escalonado. El gesto atrás, en §3.5.

### 4.4 Accesibilidad
- Cada superficie conserva su título hablado (`paneTitle`) de ADR-180, ADR-210 y ADR-223 (por ejemplo «Guardar cambios», «Aplicar filtro», «Más», «Ver qué pasó»); el morph no añade ni cambia anuncios.
- El foco y lo que lee TalkBack al abrir y cerrar son los de hoy; durante el vuelo no se anuncia nada nuevo.
- La barra lateral sigue inerte y oculta a la accesibilidad mientras hay una hoja o «Ver qué pasó» abiertos (ADR-204); la lista detrás de un velo, igual que hoy.
- El icono de «Filtros» en línea sigue diciendo si está desplegado o plegado ([17](17-navigation.md) §4.5).

### 4.5 Rendimiento (riesgo a medir)
- **Antes de construir ningún morph** se mide en el Fold el costo del desplazamiento de la lista con el mecanismo puesto y sin él (ADR-236). Hecho el 2026-12-09: el mecanismo cuesta 0,1–0,2 ms de p90 y el usuario aceptó la velocidad medida (ADR-237).
- **Regla para lo que sigue (ADR-237):** cada cambio se mide contra la **versión anterior a él, en la misma sesión**; si la media de p90 es más de 1 ms peor, **se pregunta al usuario**. Una cifra fija de otro día no es el límite.
- Redimensionar una superficie de vidrio con blur en cada fotograma puede costar en el Z Fold. Se mide en el dispositivo con el método de 05-09 (`measure-frames.sh`). Si el resultado es peor según esa regla, **se pregunta al usuario antes** de usar tinte sin blur durante el vuelo; no se decide en silencio.
- **Pantalla completa (ADR-244):** Configuración plegada medía 27,9 ms de p90 con el desenfoque y 16,2 ms sin él ni la captura de lo de debajo. El usuario eligió lo segundo el 2026-12-11.
- **Medición final (plan 05.1-14, ADR-254):** plegados, los vuelos del «+», de «Más» y de Configuración quedan de 1 a 4 ms peores que en la app sin morph, y desplegada Configuración 1,5 ms peor; el usuario lo aceptó el 2026-12-11 y el 2026-12-12. La sombra de «Más» y Filtros se queda en vuelo (ADR-251 (d)).
- **La sombra en vuelo no guarda memoria (ADR-257 (h), CR-01):** se ve igual que antes, pero cada superficie guarda la sombra de su tamaño de ahora y ninguna más, y la suelta al cerrarse. Antes se guardaba una por cada tamaño de cada fotograma y no se soltaba: en el Fold plegado, diez aperturas de «Más» y diez de Filtros llevaban el *Native Heap* de 21 a 598 MB. Con el arreglo, medido en el Fold el 2026-12-13, sube a unos 143 MB y vuelve a 45–49 MB tras diez segundos, sin crecer de una ronda a otra.
- **La lista en su propia capa (ADR-257 (d)):** un fotograma de un vuelo o del velo no vuelve a grabar la lista que el vidrio desenfoca, porque la lista va en su propia capa. Se demostró con Robolectric y dibujo NATIVE que no cambia ni un píxel, en reposo ni en ningún fotograma de los vuelos. El oscurecimiento del velo sigue dibujándose como hoy, porque como propiedad de una capa cambiaba un nivel de color. En el Fold, el 2026-12-13, el p90 de «Más» plegado mejoró unos 2 ms con este cambio (12,6 y 12,5 ms frente a 11,5 y 9,7 ms; ADR-237).

## 5. Datos y dependencias
- No lee ni escribe el archivo. Lee la preferencia de reducir animaciones del sistema, «Modo zurdo» ([15](15-settings.md)) y el tamaño de la ventana (`PaneLayout`).
- Depende de: [01-design.md](01-design.md) (vidrio §3.1, movimiento §8, títulos hablados §7.1), [17-navigation.md](17-navigation.md) (controles de origen, velo de «Más», deslizamiento de secciones), [14-foldable-layout.md](14-foldable-layout.md) (paneles, hojas sobre el panel derecho, continuidad), [06](06-task-actions.md), [07](07-create-entries.md), [09](09-tags.md), [03](03-markdown-format.md) §3.9, [04](04-file-sync.md) §3.5, [15](15-settings.md), [10](10-migration-ritual.md).
- La usan: todos los puntos de apertura de §3.4.
- Decisiones: ADR-235 y ADR-236 (y ADR-234 para la alineación del mismo pedido); ADR-237 y ADR-238 (medición y valores elegidos en el Fold); ADR-244 (pantalla completa sin desenfoque en vuelo); ADR-251 (d) y ADR-257 (h) (la sombra en vuelo y su memoria); ADR-254 (costo de los vuelos aceptado); ADR-255 (nombres) y ADR-256 (decisiones de implementación).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Origen fuera de la vista al cerrar (la lista se desplazó) | Cierre con fundido y escala corta, sea cual sea el origen (§3.5). |
| Origen oculto por ocultar al desplazar (cápsula, círculos o «+» ocultos) | El menú «Más» se cierra con la cápsula, como hoy ([17](17-navigation.md) §3.4). Los demás cierran con el fundido y la escala corta (§3.5). |
| Origen eliminado mientras el destino está abierto (la entrada se borró o cambió por fuera, recarga) | Como una tarjeta que ya no está: fundido y escala corta; lo que pasa con la edición es lo de hoy ([04](04-file-sync.md)). |
| La edición saca la tarjeta de la sección (marcada como hecha, migrada o cancelada; convertida o borrada, ADR-240 y ADR-241) | Fundido y escala corta, y después la salida de la fila (§3.3). |
| Plegar o desplegar a mitad de una transición | La actividad se recrea (ADR-232 (e)): la transición se corta y la superficie queda en su estado final, abierta o cerrada; lo abierto se conserva con su contenido como hoy ([14](14-foldable-layout.md) §3.5, ADR-194). |
| Vista de un día abierta en dos paneles y cerrada tras plegar | En un panel no hay calendario: no hay origen visible: fundido y escala corta (§3.5). |
| Archivo de solo lectura | El «+» desactivado no abre nada; el filtro abre su popover sobre una lista vacía; la opción del ritual de «Más» solo cierra el menú, sin morph de pantalla completa; la fila del ritual de la barra lateral sigue inerte (ADR-177, ADR-201). |
| Abrir algo mientras otro se está cerrando | Los dos se animan a la vez (§3.5). |
| Dos superficies apiladas se cierran a la vez | Solo la de abajo hace el morph; la de arriba, fundido y escala corta (§3.6). |
| Teclado en pantalla (IME) | El panel de edición y el compositor acaban acoplados abajo con el teclado debajo (decisión 5); si el teclado aparece o se va durante el vuelo, el destino se mueve con él sin saltos (§3.5, interrumpible). |
| Dos superficies apiladas (lista de formato → «Corregir» o «Corregir todo») | La de arriba nace del botón dentro de la lista; «atrás» cierra primero la de arriba (§3.6). |
| Se descarta una corrección con la lista abierta | La lista se cierra (ADR-221); el aviso con «Ver qué pasó» se ve y su panel nace de él. |
| Reducir movimiento | Fundido `motion.fade.reduced` (150 ms) en todas (§4.3). |
| Ventana de un panel baja (círculos encima de la cápsula, ADR-231) | El popover de Filtros crece desde el círculo hacia donde hay espacio (§3.2): si abajo está la cápsula, hacia arriba y hacia el lado del contenido. |
| Ventana de menos de unos 470 dp (círculos ocultos, ADR-232) | No hay círculos que tocar; el filtro y la configuración no se abren desde ahí; si ya estaban abiertos, al cerrarlos usan el fundido y la escala corta (§3.5). |
| Atajo de teclado o DeX que abre algo ([16](16-dex-keyboard.md)) | Fuera de este spec: lo fija 16, aún sin implementar. |

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- [x] 1. Cada uno de los puntos 1 a 13 de §3.4 abre su destino con el morph de su tipo (el 14, en línea: criterio 17); ninguno conserva el deslizamiento desde abajo ni la aparición sin animación de hoy. (MorphMatrixTest.itComesOutOfItsOriginAndGoesBackToIt, una fila por cada punto de §3.4; ArchitectureGuardTest.openingsOnlyThroughMorph)
- [x] 2. Al abrir, el origen y el destino son una sola superficie: no se ve el origen en su sitio mientras el destino está abierto, y nada a su alrededor se mueve. (MorphHostTest.theSourceIsNotDrawnWhileItsSurfaceIsOpen y theSlotOfTheSourceKeepsItsBoundsInEveryFrame; MorphMatrixTest.itsOriginIsNotDrawnWhileItIsOpen)
- [x] 3. Al cerrar, el destino se encoge hasta el origen en su posición actual. (MorphHostTest.theSurfaceOpensFromItsSourceAndClosesOnIt; MorphComposerTest.thePlusBecomesTheComposerAndComesBackOnOnePane; MorphEditTest.theCardOfATaskBecomesThePanelAndComesBack; MorphInterruptTest.aSurfaceThatGrewClosesFromItsCurrentBounds)
- [x] 4. Anclado: el menú «Más» y el popover de Filtros crecen desde su origen, con el pivote en el centro del origen, hacia donde hay espacio; sus opciones aparecen escalonadas 25 ms: cinco opciones y el botón en el popover con la parte del día, cuatro y el botón sin ella (ADR-264; fase 06.1). (Las pruebas de la fase 5.1 `MorphAnchoredTest.masIsItsSegmentGrown`, `theFilterIsItsCircleGrown`, `theRowsAppearOneAfterAnother25MillisecondsApart` y `theBlocksOfTheFilterAppearOneAfterAnother25MillisecondsApart` se actualizan.)
- [x] 5. Filtros en un panel es un popover anclado al círculo que crece hacia abajo y hacia el lado del contenido, en espejo en modo zurdo, de 320 dp de ancho como máximo y desplazable por dentro; el filtro resultante es el mismo que daba la hoja, ahora con la parte del día (ADR-264; fase 06.1). (MorphAnchoredTest.theFilterIsItsCircleGrown, theFilterIsItsCircleGrownLeftHanded, overTheCapsuleTheFilterGrowsUp y aFilterThatDoesNotFitScrollsInside; FilterUiTest)
- [x] 6. Panel: el contenido del panel aparece con un fundido que empieza al 50 % de la expansión, no al inicio. (MorphComposerTest.theContentAppearsFromHalfTheExpansion y theComposersContentIsNotDrawnUnderHalfWay)
- [x] 7. «+»: el botón se expande hasta el compositor y su icono rota unos 45° y se desvanece; al cerrar vuelve a ser el «+». (MorphComposerTest.thePlusBecomesTheComposerAndComesBackOnOnePane y theIconTurnsAndFadesInsideTheSurfaceAndTheButtonIsBackAfter)
- [x] 8. Pantalla completa: la configuración, la vista de un día y, en un panel, el ritual se expanden desde su origen hasta ocupar la pantalla (o el panel de contenido en dos paneles, con la barra lateral a la vista) y sus esquinas pasan a las de la pantalla; al volver se encogen hasta el origen (el ritual, hasta el segmento «Más»). En dos paneles el ritual conserva el deslizamiento. (MorphFullScreenTest.theSettingsAreTheirCircleGrownToTheWholeWindow, onTwoPanesTheSettingsAreTheGearGrownToTheContentPane y theRitualIsItsRowGrownAndBackTakesItToMas; MorphDayTest.aDayIsItsCellGrownToTheContentPane; MorphInvariantsFileTest.theSectionsOfTheSidebarSlide)
- [x] 9. Un día del calendario de «Fechas» abre la vista de ese día con el morph de pantalla completa desde ese día. (MorphDayTest.aDayIsItsCellGrownToTheContentPane y aDayIsItsCellGrownToTheContentPaneLeftHanded)
- [x] 10. Tocar el texto de una tarjeta la convierte en el panel de edición; el título y los chips de tag viajan a su lugar en el panel, y el círculo y la fecha se funden; el contenido del panel es el de hoy. (MorphEditTest.theCardOfATaskBecomesThePanelAndComesBack, theTextTravelsToThePanelAndBack, theTagsOfTheEntryTravelToThePanelAndBack y theCircleAndTheDateFadeInTheFlight; EditSheetTest)
- [x] 11. Con el panel de edición abierto el hueco de la tarjeta se conserva y la lista no se reacomoda. (MorphEditTest.theCardIsNotDrawnWhileItsPanelIsOpen y aTapOnACardDoesNotComposeTheOtherRowsAgain; MorphHostTest.theSlotOfTheSourceKeepsItsBoundsInEveryFrame)
- [x] 12. El panel de edición queda acoplado abajo con el teclado debajo (en dos paneles, sobre el panel derecho y a su ancho). (MorphEditTest.thePanelSitsOnTheKeyboardInItsPane; MorphEditTest.theCardOfATaskBecomesThePanelAndComesBackOnTwoPanes)
- [x] 13. Al cerrar la edición con la tarjeta visible, el panel se encoge hasta la tarjeta; si ya no está visible o salió de la sección, cierra con fundido y escala corta y después la fila sale de la lista. (MorphEditTest.savingANewTextGoesBackToTheSameCard, aCardThatWasScrolledAwayFades, aTaskTurnedIntoANoteFadesAndThenLeavesWhereNotesAreNotShown y aDeletedEntryFadesAndThenLeaves)
- [x] 14. Tocar el círculo de una tarjeta marca o desmarca y no abre el panel. (MorphEditTest.theCircleAndTheSwipeOpenNothing)
- [x] 15. Las correcciones y la confirmación de «Corregir todo» nacen del botón que las abre dentro de la lista de formato; «atrás» cierra primero la de arriba. (MorphStackTest.aFixIsBornFromItsButtonOverTheList, theBackGestureMovesOnlyTheFixAndClosesItBeforeTheList y theListOfProblemsIsBornFromRevisar; FormatFixAllTest)
- [x] 16. Las secciones (cápsula, «Pantallas», Migradas y Canceladas desde «Más», «Ver todas») siguen cambiando con el deslizamiento vertical de [17](17-navigation.md) §4.3. (ListSlideTest; MorphInvariantsFileTest.theSectionsOfOnePaneSlide y theSectionsOfTheSidebarSlide; MorphAnchoredTest.choosingMigradasShrinksTheMenuWhileTheListSlides)
- [ ] 17. «Filtros» de la barra lateral sigue desplegándose en línea, con una animación corta al desplegar y plegar, sin velo; el calendario del filtro por día se despliega en línea, sin morph ni velo (ADR-264; fase 06.1). (InlineFilterTest.theOptionsUnfoldAndFoldLittleByLittleAndWhatIsBelowFollows)
- [x] 18. Todas las transiciones usan springs, sin curvas lineales: `spring.morph.open` al abrir (unos 350–450 ms, rebote ligero) y `spring.morph.close` al cerrar (unos 250–300 ms). (MorphHostTest.theOpeningSettlesInItsRange y theClosingSettlesInItsRange (asentado, ADR-256 (a)); MotionTokensTest.theMorphSpringsEqualSpecSection8AndGiveWayToReduceMotion)
- [x] 19. Mientras algo está abierto hay un velo atenuado, sin desenfoque (ADR-238), que se va junto con el cierre. (MorphScrimTest.theScrimDimsTheAppAndBlursNothing y theValuesTheUserChoseOnTheFold; MorphComposerTest.theScrimDarkensWithTheOpeningAndClearsWithTheClose; MorphMatrixTest.whatItCoversIsDimmedAndNothingElse; visto en el Fold en el plan 05.1-21 (ADR-238))
- [x] 20. La superficie conserva el vidrio durante todo el vuelo (a pantalla completa, sin desenfoque, ADR-244), y el panel de edición termina en vidrio (§4.2). (MorphComposerTest.theSurfaceIsSheetGlassInEveryFrame; MorphFullScreenTest.theSettingsFlyAsGlass; MorphDayTest.aDayFliesAsGlassWithNothingBehind; visto en el Fold en el plan 05.1-14 (ADR-244))
- [x] 21. Con el gesto atrás predictivo lo abierto se encoge hacia su origen siguiendo el dedo; al soltar se completa o se revierte; con reducir animaciones no se mueve nada hasta soltar. (MorphBackTest.theComposerFollowsTheFinger, aCancelledGestureLeavesTheComposerAsItWas, aCompletedGestureClosesItFromWhereItWas y withReduceMotionTheGestureMovesNothingUntilItIsCompleted; dispositivo: revisión del plan 05.1-14)
- [x] 22. Un toque a mitad de abrir o cerrar revierte la transición desde donde va, sin saltos. (MorphInterruptTest.aFlightTurnedRoundHalfWayHasNoJump, aTapOnTheScrimReopensASurfaceThatCloses y aTapOnTheOriginWhileItsSurfaceOpensClosesIt)
- [x] 23. Con reducir animaciones, toda apertura y cierre es un fundido `motion.fade.reduced` (150 ms). (MorphReduceMotionTest.aSurfaceOnlyFadesAndNothingMoves y theComposerOnlyFadesInTheApp; MorphMatrixTest.withReduceMotionNothingMoves)
- [x] 24. Los títulos hablados, el foco y la lectura de TalkBack son los de hoy; la barra lateral sigue inerte bajo una hoja o «Ver qué pasó» (ADR-204). (MorphInvariantsTest.talkBackReadsAndReachesWhatItDid; NavAccessibilityTest; PaneTitlesTest)
- [x] 25. Hay un solo componente o mecanismo para todas las transiciones; ninguna pantalla tiene su propia animación de apertura, y un origen nuevo se conecta con una línea. (ArchitectureGuardTest.openingsOnlyThroughMorph y theOnlyScrimIsTheOneOfTheMorph; MorphPanelsTest.noSheetIsLeftOutsideTheMechanism)
- [x] 26. Al plegar o desplegar a mitad de una transición, la superficie queda en su estado final y se conserva su contenido (las pruebas de continuidad siguen en verde). (MorphMatrixTest.foldedAsItOpensItIsOpen, foldedAsItClosesItIsClosed, recreatedAsItOpensItIsOpen y recreatedAsItClosesItIsClosed; ContinuityTest.aFoldMidOpeningLeavesTheComposerOpenAndSettled; dispositivo: revisión del plan 05.1-14)
- [x] 27. Ninguna transición cambia la lógica ni escribe en el archivo (las pruebas de integridad siguen en verde). (MorphInvariantsTest.openedAndClosedInAnyWayItWritesNothing; NavIntegrityTest)
- [x] 28. Antes de construir ningún morph se mide en el Fold el costo del desplazamiento de la lista, y después los fotogramas del vuelo, con `measure-frames.sh`; un resultado más de 1 ms peor (media de p90) que la versión anterior al cambio, medida en la misma sesión (ADR-237), se informa al usuario antes de cambiar el material del vuelo. (dispositivo: plan 05.1-16 (antes del morph, ADR-237), plan 05.1-21 (ADR-238) y plan 05.1-14 (ADR-244 y ADR-254))
- [x] 29. «Borrar» abre su confirmación con el morph desde el botón, encima del panel de edición; «atrás» la cierra primero; confirmar cierra las dos. (MorphStackTest.theConfirmationIsTheButtonGrownAndGoesBackToIt, theBackGestureMovesOnlyTheOneOnTopAndClosesItFirst y confirmedBothFadeAndThenTheRowLeaves; SheetsFlowTest.borrarRemovesTheEntryAndItsChildrenAndDeshacerRestoresTheBytes)
- [x] 30. Los chips de la tarjeta viajan a las píldoras asignadas del panel; los que quedan fuera de la parte visible de la fila se funden. (MorphEditTest.theTagsOfTheEntryTravelToThePanelAndBack y onlyTheTagsWhosePillsCanBeSeenTravelToThePanelAndBack)

## 8. Preguntas abiertas
Ninguna.

### Resueltas
Respondidas por el usuario el 2026-12-09 (ADR-236), ya integradas arriba: elementos que viajan (§3.3), springs (§4.3), escalonado y fundido del contenido (§3.2), «Filtros» en línea y su popover (§3.4, §4.3), reducir movimiento y gesto atrás (§3.5), velo y material (§4.2), orígenes de las filas 3 a 5, 7, 11 a 13 y 15 (§3.4), origen no visible, aperturas simultáneas y fundidos restantes (§3.5, §3.6). Las aperturas por teclado y el `ContextMenu` quedan para [16](16-dex-keyboard.md) (§2).

Los valores que se elegían en el Fold los fijó el usuario el 2026-12-09 (ADR-238): el velo no lleva desenfoque (§4.2) y la escala corta es 0,92 (§3.5).

## 9. Estado
- **Estado:** Implementado (fase 5.1, 2026-12-12); los cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16 (ADR-265), salvo el criterio 17 de §7, que queda sin marcar: la prueba que cita (`InlineFilterTest.theOptionsUnfoldAndFoldLittleByLittleAndWhatIsBelowFollows`) prueba el despliegue gradual de «Filtros», pero ninguna prueba cubre que el calendario del filtro por día se despliegue en línea en la barra lateral, y el usuario vio la barra lateral en el Fold con una respuesta general, sin hablar de la animación
- **Última actualización:** 2026-12-16
