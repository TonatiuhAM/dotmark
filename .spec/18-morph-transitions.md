# 18 — Transiciones morph: todo lo que se abre nace de su origen

> **Borrador** (2026-12-09), pendiente de aprobación del usuario junto con ADR-235. Forma parte de la fase 5.1 (decisión 2 del usuario del 2026-12-09).
> Origen: petición del usuario del 2026-12-09, el inventario de puntos de apertura (paso 1a) y las cinco decisiones del usuario del mismo día (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-MORPH.md`). La alineación de la cápsula y los círculos con el «+», pedida en el mismo mensaje, está en [17](17-navigation.md) §3.2 y ADR-234, no aquí.

## 1. Propósito
Hoy los menús, hojas, paneles y pantallas aparecen deslizándose desde abajo o escalando desde un punto fijo, sin importar qué los abrió. En el lenguaje de Liquid Glass nada aparece de la nada: el elemento que se toca y lo que abre son **la misma superficie**, que crece y cambia de posición, tamaño y radio de esquinas hasta ser el destino, y al cerrar se encoge de vuelta hasta ser el elemento original. Este spec fija esa transición (morph o *container transform*) para todos los puntos de la app que abren algo. Es solo presentación y movimiento: la lógica de crear, editar, filtrar y configurar no cambia.

## 2. Alcance
### Incluye
- Los 14 puntos de apertura del inventario (§3.4), en un panel y en dos paneles, con su tipo de destino: **anclado**, **panel** o **pantalla completa** (§3.2).
- El caso especial de la tarjeta de tarea o nota que se convierte en el panel de edición, con elementos compartidos (§3.3).
- El «Filtros» en línea de la barra lateral: se queda como expansión en línea, con una animación corta de desplegar y plegar (decisión 3).
- El velo atenuado y algo desenfocado, el material durante el vuelo, el atrás predictivo, la interrupción, reducir movimiento y la accesibilidad (§4).
- **Un solo sistema reutilizable** para todas estas transiciones (§4.1).

### No incluye
- **Menú contextual de pulsación larga:** no existe en la app y no se agrega (no inventar requisitos). La regla de la petición para ese menú (la tarjeta se eleva y el menú nace de ella) solo aplicaría si un spec lo crea.
- El `ContextMenu` de clic derecho de [16](16-dex-keyboard.md): aún no está implementado; ver §8.
- **Cambios de sección:** la cápsula, las filas de «Pantallas», Migradas y Canceladas desde «Más» y «Ver todas» **conservan el deslizamiento vertical** de [17](17-navigation.md) §4.3 (decisión 4). La píldora tampoco cambia.
- **Selectores del sistema** (selector de archivos y ajustes del sistema): son otra ventana, fuera de la app.
- **Plegar o desplegar:** el cambio de forma sigue instantáneo (ADR-232 (e)); la transformación de la cápsula en la barra lateral sigue descartada (ADR-228).
- Elementos que no abren nada (inventario, «Sin cambio»): el círculo ✓, los swipes, los chips de tag, los archivos recientes, «Quitar filtro», el aviso de deshacer, los banners y el cambio de tarjeta del ritual.
- Cambios de lógica: crear ([07](07-create-entries.md)), editar ([06](06-task-actions.md), [08](08-notes.md)), corregir ([03](03-markdown-format.md) §3.9), filtrar ([09](09-tags.md)), configurar ([15](15-settings.md)) y la escritura del archivo ([04](04-file-sync.md)). El contenido de cada superficie, sus botones y sus títulos hablados no cambian.

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Regla general
1. El usuario toca un elemento que abre algo (el **origen**).
2. El origen y el destino son **la misma superficie**: crece y cambia de posición, tamaño y radio de esquinas hasta convertirse en el destino. No aparece una superficie nueva encima del origen.
3. Mientras el destino está abierto, el origen no se dibuja en su sitio (se convirtió en el destino) y lo que lo rodea no se mueve.
4. Al cerrar (velo, «atrás», Esc, botón de cerrar o la acción que lo cierra, como hoy), el destino se **encoge de vuelta hasta ser el origen, en su posición actual**.

### 3.2 Tipos de destino
| Tipo | Ejemplos | Cómo se abre | Cómo se cierra |
|---|---|---|---|
| **Anclado** (menú o popover) | «Más», Filtros en un panel | Queda **anclado** al origen. Crece desde él **hacia donde hay espacio**, con el pivote en el **centro del origen** (no en el centro de la pantalla). Las opciones aparecen **escalonadas**, unos 20–30 ms entre una y la siguiente. | Se encoge hasta el origen. |
| **Panel** (panel o diálogo) | «+», edición de una tarjeta, listas y confirmaciones de formato, «Ver qué pasó», selector de hora | El origen se expande hasta la forma y la posición del panel. El **contenido del panel aparece con un fundido ya avanzada la expansión**, no al inicio. | Se encoge hasta el origen. |
| **Pantalla completa** | Configuración, ritual, vista de un día | El origen se expande hasta ocupar la pantalla (en dos paneles, ver §3.4) y sus esquinas pasan a las de la pantalla. | Se encoge de regreso al origen. |

### 3.3 Caso especial: tarjeta de tarea o nota → panel de edición
1. Al tocar el texto de una tarjeta ([06](06-task-actions.md)), **esa tarjeta** se expande y se convierte en el panel de edición. No aparece un panel nuevo encima.
2. **Elementos compartidos:** el título (texto), el círculo de estado (✓), los chips de tag y la fecha viajan desde su lugar en la tarjeta a su lugar en el panel, en vez de desaparecer y reaparecer. Un elemento que la fila no dibuja (fecha o texto vacío, ADR-165) no viaja. La hoja de edición de hoy muestra el texto y los tags, pero **no** el círculo ni la fecha: su destino está en §8.
3. El panel de edición queda **acoplado abajo**, donde está hoy la hoja de edición, con el teclado debajo (decisión 5). En dos paneles, sobre el panel derecho y a su ancho (ADR-194).
4. Mientras está abierto, el **hueco de la tarjeta en la lista se conserva**: la lista no salta ni se reacomoda.
5. Al cerrar, el panel se encoge de vuelta a la tarjeta **en su posición actual**.
6. Si al cerrar la tarjeta **ya no está visible** (la lista se movió) o el cambio la **saca de la sección** (por ejemplo, se marcó como hecha), el panel cierra con un **fundido y una escala corta**, y después se anima la salida de la fila de la lista (la animación de salida de [01](01-design.md) §8).
7. Tocar el **círculo** de la tarjeta **no** abre el panel: sigue marcando o desmarcando como hoy ([06](06-task-actions.md)).

### 3.4 Superficies por origen
El tipo y el destino vienen del inventario del 2026-12-09 y de las decisiones del usuario. «Sin cambio» = el destino y su contenido son los de hoy; solo cambia cómo nace y cómo se va.

| # | Origen | Abre | Tipo | Un panel: origen y destino | Dos paneles: origen y destino |
|---|---|---|---|---|---|
| 1 | «+» (`AddButton`) | Compositor (`EntryComposer`) | Panel | Del «+» flotante al panel acoplado abajo. El icono «+» **rota unos 45° y se desvanece** durante la expansión; al cerrar el panel vuelve a ser el «+». | Del «+» abajo del panel de contenido (ADR-224 (d)) al panel sobre el panel derecho, a su ancho (ADR-194); el mismo giro del icono. |
| 2 | Círculo Filtros | Filtro (contenido de `TagFilterSheet`, con «Aplicar filtro») | Anclado | **Popover anclado** que crece desde el círculo **hacia abajo y hacia el lado del contenido** (a la izquierda en modo diestro, a la derecha en modo zurdo) (decisión 3). | No hay círculo: ver fila 14. |
| 3 | Círculo Configuración / engrane del encabezado de la barra lateral | Configuración (`SettingsScreen`) | Pantalla completa | Del círculo a toda la pantalla. | Del engrane al panel de contenido, donde se abre hoy (ADR-193); ver §8. |
| 4 | «Más» (toque, o soltar un arrastre sobre él) | Menú «Más» (`MorePopover`) | Anclado | Del segmento «Más» hacia el lado del contenido y hacia donde hay espacio; opciones escalonadas. | No existe (ADR-224). |
| 5 | «Ritual de migración» | Ritual (`RitualScreen`) | Pantalla completa | De la opción «Ritual de migración» del menú «Más» a toda la pantalla. | De la fila del ritual de «Pantallas» al panel de contenido (ADR-193); ver §8, porque las filas de «Pantallas» conservan el deslizamiento (decisión 4). |
| 6 | Tarjeta de tarea o nota (toque en el texto) | Edición (`EditSheet`) | Panel con elementos compartidos | §3.3. | §3.3, sobre el panel derecho. |
| 7 | Insignia «Corregir» de una fila mal formada | Edición con las correcciones | Panel (como 6) | Como la fila 6; el origen exacto (la tarjeta o la insignia), en §8. | Igual, sobre el panel derecho. |
| 8 | «Revisar» del banner de formato | Lista «Problemas de formato» | Panel (alto) | Del botón «Revisar» al panel alto de hoy. | Igual, sobre el panel derecho. |
| 9 | «Corregir» en la lista de formato | Correcciones o confirmación de encabezado | Panel | Del botón «Corregir» de esa entrada, **dentro de la lista**, al panel; queda encima de la lista (§3.6). | Igual. |
| 10 | «Corregir todo» | Confirmación de «Corregir todo» (ADR-210) | Panel | Del botón «Corregir todo» de la lista al panel; queda encima de la lista (§3.6). | Igual. |
| 11 | «Ver qué pasó» | Panel «Ver qué pasó» (`DiscardPanel`) | Panel | Del botón «Ver qué pasó»; el origen exacto, en §8. Pierde su aparición sin animación (ADR-178 punto 38). | Igual, sobre el panel derecho. |
| 12 | Botón de hora de una notificación (Configuración) | Selector de hora (`TimePickerSheet`) | Panel | Del botón de hora al panel. | Igual, dentro del panel de contenido. |
| 13 | Día del calendario de «Fechas» | Vista de un día | Pantalla completa | La vista de un día no se abre desde un panel (no hay calendario); ver §6. | Del día tocado al panel de contenido (decisión 4). |
| 14 | «Filtros» de la barra lateral | Opciones del filtro en línea | Expansión en línea | No existe. | Sigue siendo **expansión en línea** encima de los chips ([17](17-navigation.md) §3.3), con una **animación corta de desplegar y plegar**; no es un morph ni lleva velo (decisión 3). |

### 3.5 Cerrar, atrás predictivo e interrupción
- **Atrás predictivo de Android:** con el gesto atrás, lo abierto se va **encogiendo hacia su origen siguiendo el dedo**. Si se suelta pasado el punto de confirmación del sistema, el cierre se completa; si no, se **revierte** y lo abierto vuelve a su tamaño.
- En las versiones de Android sin atrás predictivo, «atrás» cierra con la transición normal.
- **Interrumpible:** si se toca (velo, origen u otro control que cierre) mientras algo se abre o se cierra, la transición **se revierte desde donde va**, sin saltos de posición, tamaño, radio ni opacidad.
- El orden de cierre con «atrás» no cambia: primero lo de más arriba (§3.6).

### 3.6 Superficies apiladas
- Cuando una superficie se abre desde otra que sigue abierta (por ejemplo, la lista «Problemas de formato» y encima las correcciones o la confirmación de «Corregir todo»), la de arriba **nace de su origen dentro de la de abajo** (el botón «Corregir» o «Corregir todo» de la lista) y se encoge de vuelta a él.
- El orden de «atrás» y de las capas no cambia: «atrás» cierra primero la de arriba.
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
- La petición sugiere basarlo en `SharedTransitionLayout` / `sharedBounds` de Compose «o lo equivalente del stack actual». Las superficies siguen dibujándose dentro de la ventana, sin `Dialog`, `ModalBottomSheet` ni `Popup` (UI-SPEC 05.1: una ventana aparte rompe el fondo del vidrio nativo).

### 4.2 Material y velo
- La superficie **conserva el material Liquid Glass** (`GlassSurface`, [01](01-design.md) §3.1) durante toda la transformación, salvo cuando el destino es **contenido**: el panel de edición nacido de una tarjeta puede terminar sólido como la tarjeta (ver §8).
- Mientras algo está abierto, el fondo lleva un **velo atenuado y algo desenfocado**, que se va junto con el cierre (con el mismo avance, también en el atrás predictivo). La atenuación es la de hoy (negro con alfa 0,32, ADR-167, ADR-223); el desenfoque es nuevo (radio en §8). Su alcance (qué cubre) es el de hoy para cada superficie, y sigue siendo un botón «Cerrar» (ADR-180).
- La expansión en línea de «Filtros» (fila 14) no lleva velo.

### 4.3 Movimiento
- **Spring en todo**, sin curvas lineales.
- **Abrir:** unos 350–450 ms con un **rebote ligero**. **Cerrar:** algo más rápido, unos 250–300 ms. Qué tokens de [01](01-design.md) §8 se usan, o si hace falta uno nuevo, está pendiente (§8); no se fija aquí ningún valor.
- **Anclado:** opciones escalonadas unos 20–30 ms; pivote en el centro del origen.
- **Panel:** el contenido aparece con un fundido ya avanzada la expansión.
- **Pantalla completa:** las esquinas pasan de las del origen a las de la pantalla (o del panel de contenido en dos paneles).
- **«+»:** el icono rota unos 45° y se desvanece al abrir; vuelve al cerrar.
- **«Filtros» en línea:** animación corta de desplegar y plegar (su spring, en §8).
- **Reducir movimiento:** con la preferencia del sistema activa, toda apertura y cierre de este spec es un **fundido corto** `motion.fade.reduced` (150 ms), sin cambio de posición, tamaño ni radio, sin viaje de elementos compartidos y sin escalonado. Qué hace el gesto atrás mientras se arrastra, en §8.

### 4.4 Accesibilidad
- Cada superficie conserva su título hablado (`paneTitle`) de ADR-180, ADR-210 y ADR-223 (por ejemplo «Guardar cambios», «Aplicar filtro», «Más», «Ver qué pasó»); el morph no añade ni cambia anuncios.
- El foco y lo que lee TalkBack al abrir y cerrar son los de hoy; durante el vuelo no se anuncia nada nuevo.
- La barra lateral sigue inerte y oculta a la accesibilidad mientras hay una hoja o «Ver qué pasó» abiertos (ADR-204); la lista detrás de un velo, igual que hoy.
- El icono de «Filtros» en línea sigue diciendo si está desplegado o plegado ([17](17-navigation.md) §4.5).

### 4.5 Rendimiento (riesgo a medir)
- Redimensionar una superficie de vidrio con blur en cada fotograma puede costar en el Z Fold. Se mide en el dispositivo con el método de 05-09 (`measure-frames.sh`). Si el resultado supera lo aceptado en ADR-220 (unos 10 ms de p90), **se pregunta al usuario antes** de usar tinte sin blur durante el vuelo; no se decide en silencio.

## 5. Datos y dependencias
- No lee ni escribe el archivo. Lee la preferencia de reducir animaciones del sistema, «Modo zurdo» ([15](15-settings.md)) y el tamaño de la ventana (`PaneLayout`).
- Depende de: [01-design.md](01-design.md) (vidrio §3.1, movimiento §8, títulos hablados §7.1), [17-navigation.md](17-navigation.md) (controles de origen, velo de «Más», deslizamiento de secciones), [14-foldable-layout.md](14-foldable-layout.md) (paneles, hojas sobre el panel derecho, continuidad), [06](06-task-actions.md), [07](07-create-entries.md), [09](09-tags.md), [03](03-markdown-format.md) §3.9, [04](04-file-sync.md) §3.5, [15](15-settings.md), [10](10-migration-ritual.md).
- La usan: todos los puntos de apertura de §3.4.
- Decisiones: ADR-235 (y ADR-234 para la alineación del mismo pedido).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Origen fuera de la vista al cerrar (la lista se desplazó) | Tarjeta: cierre con fundido y escala corta (§3.3). Otros orígenes: ver §8. |
| Origen oculto por ocultar al desplazar (cápsula, círculos o «+» ocultos) | El menú «Más» se cierra con la cápsula, como hoy ([17](17-navigation.md) §3.4). Para los demás, el cierre hacia un origen oculto está en §8. |
| Origen eliminado mientras el destino está abierto (la entrada se borró o cambió por fuera, recarga) | Como una tarjeta que ya no está: fundido y escala corta; lo que pasa con la edición es lo de hoy ([04](04-file-sync.md)). |
| La edición saca la tarjeta de la sección (marcada como hecha, migrada o cancelada) | Fundido y escala corta, y después la salida de la fila (§3.3). |
| Plegar o desplegar a mitad de una transición | La actividad se recrea (ADR-232 (e)): la transición se corta y la superficie queda en su estado final, abierta o cerrada (propuesta del agente); lo abierto se conserva con su contenido como hoy ([14](14-foldable-layout.md) §3.5, ADR-194). |
| Vista de un día abierta en dos paneles y cerrada tras plegar | En un panel no hay calendario: no hay origen visible; ver §8. |
| Archivo de solo lectura | El «+» desactivado no abre nada; el filtro abre su popover sobre una lista vacía; la opción del ritual de «Más» solo cierra el menú, sin morph de pantalla completa; la fila del ritual de la barra lateral sigue inerte (ADR-177, ADR-201). |
| Abrir algo mientras otro se está cerrando | Ver §8. |
| Teclado en pantalla (IME) | El panel de edición y el compositor acaban acoplados abajo con el teclado debajo (decisión 5); si el teclado aparece o se va durante el vuelo, el destino se mueve con él sin saltos (§3.5, interrumpible). |
| Dos superficies apiladas (lista de formato → «Corregir» o «Corregir todo») | La de arriba nace del botón dentro de la lista; «atrás» cierra primero la de arriba (§3.6). |
| Se descarta una corrección con la lista abierta | La lista se cierra (ADR-221); el aviso con «Ver qué pasó» se ve y su panel nace de él. |
| Reducir movimiento | Fundido `motion.fade.reduced` (150 ms) en todas (§4.3). |
| Ventana de un panel baja (círculos encima de la cápsula, ADR-231) | El popover de Filtros crece desde el círculo hacia donde hay espacio (§3.2): si abajo está la cápsula, hacia arriba y hacia el lado del contenido. |
| Ventana de menos de unos 470 dp (círculos ocultos, ADR-232) | No hay círculos que tocar; el filtro y la configuración solo se abren por otra vía (teclado, [16](16-dex-keyboard.md)); ver §8. |
| Atajo de teclado o DeX que abre algo ([16](16-dex-keyboard.md)) | Ver §8. |

## 7. Criterios de aceptación
- [ ] 1. Cada uno de los puntos 1 a 13 de §3.4 abre su destino con el morph de su tipo (el 14, en línea: criterio 17); ninguno conserva el deslizamiento desde abajo ni la aparición sin animación de hoy.
- [ ] 2. Al abrir, el origen y el destino son una sola superficie: no se ve el origen en su sitio mientras el destino está abierto, y nada a su alrededor se mueve.
- [ ] 3. Al cerrar, el destino se encoge hasta el origen en su posición actual.
- [ ] 4. Anclado: el menú «Más» y el popover de Filtros crecen desde su origen, con el pivote en el centro del origen, hacia donde hay espacio; sus opciones aparecen escalonadas unos 20–30 ms.
- [ ] 5. Filtros en un panel es un popover anclado al círculo que crece hacia abajo y hacia el lado del contenido, en espejo en modo zurdo; el filtro resultante es el mismo que daba la hoja.
- [ ] 6. Panel: el contenido del panel aparece con un fundido ya avanzada la expansión, no al inicio.
- [ ] 7. «+»: el botón se expande hasta el compositor y su icono rota unos 45° y se desvanece; al cerrar vuelve a ser el «+».
- [ ] 8. Pantalla completa: la configuración, el ritual (según lo que se responda en §8) y la vista de un día se expanden desde su origen hasta ocupar la pantalla (o el panel de contenido en dos paneles) y sus esquinas pasan a las de la pantalla; al volver se encogen hasta el origen.
- [ ] 9. Un día del calendario de «Fechas» abre la vista de ese día con el morph de pantalla completa desde ese día.
- [ ] 10. Tocar el texto de una tarjeta la convierte en el panel de edición; el título, el círculo, los chips de tag y la fecha viajan a su lugar en el panel (el círculo y la fecha, según lo que se responda en §8).
- [ ] 11. Con el panel de edición abierto el hueco de la tarjeta se conserva y la lista no se reacomoda.
- [ ] 12. El panel de edición queda acoplado abajo con el teclado debajo (en dos paneles, sobre el panel derecho y a su ancho).
- [ ] 13. Al cerrar la edición con la tarjeta visible, el panel se encoge hasta la tarjeta; si ya no está visible o salió de la sección, cierra con fundido y escala corta y después la fila sale de la lista.
- [ ] 14. Tocar el círculo de una tarjeta marca o desmarca y no abre el panel.
- [ ] 15. Las correcciones y la confirmación de «Corregir todo» nacen del botón que las abre dentro de la lista de formato; «atrás» cierra primero la de arriba.
- [ ] 16. Las secciones (cápsula, «Pantallas», Migradas y Canceladas desde «Más», «Ver todas») siguen cambiando con el deslizamiento vertical de [17](17-navigation.md) §4.3.
- [ ] 17. «Filtros» de la barra lateral sigue desplegándose en línea, con una animación corta al desplegar y plegar, sin velo.
- [ ] 18. Todas las transiciones usan springs, sin curvas lineales; abrir dura unos 350–450 ms con un rebote ligero y cerrar unos 250–300 ms.
- [ ] 19. Mientras algo está abierto hay un velo atenuado y algo desenfocado, que se va junto con el cierre.
- [ ] 20. La superficie conserva el vidrio durante todo el vuelo, salvo los destinos de contenido (§4.2).
- [ ] 21. Con el gesto atrás predictivo lo abierto se encoge hacia su origen siguiendo el dedo; al soltar se completa o se revierte.
- [ ] 22. Un toque a mitad de abrir o cerrar revierte la transición desde donde va, sin saltos.
- [ ] 23. Con reducir animaciones, toda apertura y cierre es un fundido `motion.fade.reduced` (150 ms).
- [ ] 24. Los títulos hablados, el foco y la lectura de TalkBack son los de hoy; la barra lateral sigue inerte bajo una hoja o «Ver qué pasó» (ADR-204).
- [ ] 25. Hay un solo componente o mecanismo para todas las transiciones; ninguna pantalla tiene su propia animación de apertura, y un origen nuevo se conecta con una línea.
- [ ] 26. Al plegar o desplegar a mitad de una transición, la superficie queda en su estado final y se conserva su contenido (las pruebas de continuidad siguen en verde).
- [ ] 27. Ninguna transición cambia la lógica ni escribe en el archivo (las pruebas de integridad siguen en verde).
- [ ] 28. Los fotogramas se miden en el Fold con `measure-frames.sh`; un resultado peor que lo aceptado en ADR-220 se informa al usuario antes de cambiar el material del vuelo.

## 8. Preguntas abiertas
- [ ] **Círculo y fecha en el panel de edición (contradicción):** la petición pide que el círculo ✓ y la fecha viajen de la tarjeta a su lugar en el panel, pero la hoja de edición de hoy no los muestra ([06](06-task-actions.md)) y la misma petición dice que es «solo presentación y animación». ¿Se añaden al panel (y en ese caso el círculo se puede tocar ahí o es solo visual), o viajan solo el texto y los tags y los demás se funden?
- [ ] **Springs y duraciones:** qué token de [01](01-design.md) §8 se usa para abrir (unos 350–450 ms con rebote ligero; la UI-SPEC 05.1 equipara `spring.snappy` a ese rango) y para cerrar (unos 250–300 ms, que ningún token actual cubre), o si hacen falta tokens nuevos. ADR-229 descartó un token de spring nuevo de 350–450 ms para la píldora; aquí se vuelve a preguntar para el morph.
- [ ] **Escalonado y fundido del contenido:** el valor exacto del escalonado (20, 25 o 30 ms), qué cuenta como «opción» en el popover de Filtros (filas de tags, bloques Incluir, Y/O, Excluir, «Agrupar por tag» y «Aplicar filtro») y en qué punto de la expansión empieza el fundido del contenido de un panel.
- [ ] **Animación corta de «Filtros» en línea:** qué spring usa al desplegar y plegar.
- [ ] **Popover de Filtros:** su ancho y su alto máximo, y si se desplaza por dentro cuando el filtro no cabe (muchos tags, fuente grande).
- [ ] **Reducir movimiento y atrás predictivo:** qué se ve mientras se arrastra el gesto atrás si la animación es solo un fundido.
- [ ] **Velo:** el radio del desenfoque y si se queda la atenuación negra con alfa 0,32 para todas las superficies.
- [ ] **Destino de contenido:** si el panel de edición nacido de una tarjeta termina sólido como la tarjeta o en vidrio como la hoja de hoy («puede terminar sólido»), y lo mismo para la fila 7.
- [ ] **«Ver qué pasó»:** cuál es el origen: el botón «Ver qué pasó» del banner o del aviso, o el banner entero.
- [ ] **Insignia «Corregir» (fila 7):** si el origen es la tarjeta entera (con los elementos compartidos de §3.3) o solo la insignia.
- [ ] **Selector de hora (fila 12):** confirmar que es un panel acoplado abajo como la hoja de hoy, nacido del botón de hora, y no un popover anclado a él.
- [ ] **Configuración, ritual y vista de un día en dos paneles:** se leen «pantalla completa» como el panel de contenido donde se abren hoy (ADR-193), con las esquinas del panel; confirmar.
- [ ] **Ritual desde la fila de «Pantallas» (dos paneles):** el inventario lo pone como pantalla completa con morph, y la decisión 4 dice que las filas de «Pantallas» conservan el deslizamiento. ¿Morph desde la fila o deslizamiento como las demás filas? En un panel, ¿el morph nace de la opción del menú «Más», que se cierra a la vez?
- [ ] **«Más» al soltar un arrastre:** el origen es el segmento «Más» (donde está la píldora al soltar) o la píldora misma.
- [ ] **Aperturas por teclado o DeX** ([16](16-dex-keyboard.md): `/` o Ctrl+F filtro, `,` o Ctrl+, configuración, `o` o Ctrl+N compositor, `O` hija, `i` o Enter edición de la fila seleccionada, `m` o Ctrl+M el antiguo menú de pantallas): de qué origen nace cada una, sobre todo cuando el control está oculto (ocultar al desplazar, ventana de menos de unos 470 dp) o no existe en esa forma.
- [ ] **Origen no visible para los que no son tarjeta:** al cerrar algo cuyo origen ya no se ve (oculto al desplazar, vista de un día cerrada tras plegar, control que desapareció), ¿se usa el mismo cierre de reserva de la tarjeta (fundido y escala corta)?
- [ ] **Abrir algo mientras otro se cierra:** ¿el cierre sigue hasta su origen y el nuevo nace del suyo a la vez, o el nuevo espera?
- [ ] **Fundido de las pantallas que no son sección:** con la configuración y la vista de un día como morph, ¿qué cambios siguen con el fundido `motion.fade` de ADR-231 (b)? Por ejemplo, un tag tocado desde la configuración que abre Pendientes filtrado (ADR-187) o salir del ritual.
- [ ] **Compositor de hijas:** «Añadir subtarea» y «Añadir subnota» del panel de edición cierran ese panel y abren el compositor de hijas; no están en el inventario. ¿Nace de ese botón, y a dónde vuelve al cerrar si el panel de edición ya no está?
- [ ] **`ContextMenu` de clic derecho de [16](16-dex-keyboard.md):** no está implementado; cuando se haga, ¿nace de la fila como pedía la regla de la pulsación larga (la fila se eleva unos 1,03 con sombra)?

## 9. Estado
- **Estado:** Borrador
- **Última actualización:** 2026-12-09
