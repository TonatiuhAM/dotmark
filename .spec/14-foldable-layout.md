# 14 — Layout para plegable (pantalla exterior e interior) y navegación

> **Sustituido en parte por [17-navigation.md](17-navigation.md)** (fase 5.1, **Aprobado** el 2026-12-08, ADR-222 a ADR-229): el riel, el menú de pantallas y la parte del riel de §3.3 y §3.6 los define ahora 17. El resto de este spec sigue rigiendo.

## 1. Propósito
Adaptar la app al Galaxy Z Fold, un plegable tipo pasaporte: en la pantalla exterior estrecha todo debe quedar al alcance del pulgar sin perder espacio; en la pantalla interior se aprovecha el ancho con dos paneles. Al abrir o cerrar el teléfono, la transición debe ser continua. Este spec también define cómo se navega entre pantallas.

## 2. Alcance
### Incluye
- Detección del layout por tamaño de ventana con WindowManager (`WindowSizeClass`, ADR-003).
- Pantalla exterior: botón "+" y riel de acciones.
- **Menú de pantallas** (ADR-050).
- Pantalla interior: dos paneles.
- **Continuidad** de posición y selección al abrir o cerrar.
- **Ocultar el riel al hacer scroll** (ADR-065).
- **Modo zurdo**.

### No incluye
- **Modo tabletop** (ADR-025).
- DeX y teclado: [16](16-dex-keyboard.md).
- Estilos visuales: [01-design.md](01-design.md).

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Pantalla exterior (cerrado, "modo pasaporte")
- Lista a **pantalla completa**, **sin barra inferior**.
- Abajo a la derecha (zona del pulgar), al estilo Surface Duo:
  - Botón **"+"** (agregar), **separado** del riel.
  - **Riel vertical** flotante con:
    1. **Pantallas:** abre el menú de pantallas (§3.2).
    2. **Filtrar** ([09](09-tags.md)).
    3. **Configuración** ([15](15-settings.md)). El cambio de archivo está aquí.

### 3.2 Menú de pantallas (ADR-050)
- Se abre **a un lado** (desde el borde del riel) como un panel de vidrio, con el mismo lenguaje visual y las mismas animaciones que el resto de la app ([01](01-design.md) §8).
- Entradas:
  - Pendientes (home)
  - Terminadas
  - Migradas
  - Canceladas
  - Notas
  - Ritual de migración
- Al elegir una, el menú se cierra con animación y se muestra la pantalla.
- No hay gesto de deslizar para cerrar el panel. En la pantalla exterior se ancla en el borde final inferior y puede solapar el riel en una pantalla estrecha (ADR-167). En la pantalla interior el riel va en el panel de navegación, así que el menú se abre desde la esquina inferior de ese panel que da al borde de la pantalla, sobre el panel de navegación y el borde del panel de contenido, con el tamaño de hoy (ADR-211).

### 3.3 Ocultar el riel al hacer scroll (ADR-065)
- Al hacer scroll hacia abajo en una lista, el "+" y el riel **se ocultan** con una animación elástica (bouncy, tipo spring de Android), con la estética de vidrio. **Reaparecen** al hacer scroll hacia arriba **y** cuando el scroll se detiene (ADR-091); no se quedan ocultos tras un tiempo sin actividad (ADR-166). En la pantalla interior el riel del panel de navegación se oculta y reaparece con el desplazamiento de la lista de ese panel, y el «+» con el de la lista de contenido (ADR-211).
- El margen inferior de la lista forma parte del contenido desplazable (ADR-170), así que una lista corta puede necesitar scroll solo por ese margen; entonces el riel y el «+» se ocultan al desplazarse hacia abajo como en cualquier lista (ADR-171).

### 3.4 Pantalla interior (abierto)
- **Dos paneles:**
  - **Izquierda** (navegación, ADR-064):
    1. **Pantallas** (las mismas del menú de §3.2).
    2. **Tags** (tocar uno aplica el filtro de ese tag; [09](09-tags.md)).
       - Tocar un tag reemplaza el filtro de la pantalla mostrada en el panel derecho por «incluye ese tag»; tocar el único tag incluido quita el filtro (ADR-185, ADR-186). Desde el ritual o la configuración abre Pendientes filtrado (ADR-187). Un solo filtro compartido por todos los días de la vista de un día (ADR-198); si el tag puesto desde el panel desaparece, se vuelve a Pendientes sin filtro (ADR-199).
    3. **Fechas** (días con entradas; tocar uno muestra solo las entradas de ese día).
       - Un solo calendario de mes, atenuado: el número de cada día con al menos una entrada válida (los días futuros de migración incluidos) va rodeado de un círculo del color de acento con un brillo suave. Las flechas llevan al mes anterior o al siguiente que tenga entradas y saltan los meses vacíos; abre en el mes del día mostrado o, si no hay un día mostrado, en el mes más reciente con entradas; el encabezado es la etiqueta del mes, por ejemplo «Diciembre 2026». Solo se pueden tocar los días resaltados (ADR-208).
       - Tocar un día abre la vista de un día en el panel derecho: sus entradas válidas en el orden del archivo, totalmente interactivas; el «+» sigue creando bajo hoy (ADR-181, ADR-182). No lista entradas mal formadas (ADR-200). Se sale con atrás o tocando otro elemento del panel (ADR-184).
    4. **Archivos recientes** (tocar uno cambia el archivo activo; [04](04-file-sync.md) §3.2).
       - Como en la configuración: el activo marcado, el no disponible atenuado con «Quitar» y sin mensaje; tocar uno disponible cambia el archivo sin confirmación (ADR-196).
       - Cada reciente muestra el nombre del archivo, con su carpeta cuando otro reciente listado tiene el mismo nombre (ADR-209).
  - **Derecha:** el contenido de lo seleccionado.
    - La configuración y el ritual se abren aquí, con el panel izquierdo visible y utilizable; tocar el panel durante el ritual equivale a «Salir» (ADR-193).
    - Las hojas se abren sobre este panel, a su ancho (ADR-194).
- **Proporción fija** de los paneles: izquierdo **1/3** y derecho **2/3** del ancho; no se redimensionan (ADR-091).
- **Regla de dos paneles:** dos paneles cuando el ancho y el alto de la ventana son ambos de al menos 600 dp, leídos con WindowManager; si no, el layout de un panel (ADR-195, que enmienda ADR-003).
- El panel izquierdo solo se muestra con el archivo cargado, recargando o en solo lectura (ADR-201), y está inerte mientras haya una hoja, el menú o «Ver qué pasó» abiertos (ADR-204).
- La entrada "Ritual de migración" muestra "✓ hecho hoy" cuando corresponde ([10](10-migration-ritual.md)).
- El **riel** (Pantallas, Filtrar y Configuración), con el mismo comportamiento que en la pantalla exterior, va en el panel de navegación, en su esquina inferior del lado del borde de la pantalla: abajo a la izquierda, o abajo a la derecha en modo zurdo. El «+» se queda abajo en el panel de contenido, del lado del pulgar (ADR-211, que enmienda ADR-192).

### 3.5 Continuidad al abrir o cerrar
- Se **mantienen** la pantalla actual, la posición de scroll, la selección, el filtro activo y las hojas abiertas, para que el cambio sea lo más seamless posible.
- Al cerrar: se vuelve al layout de un panel con el contenido que estaba en el panel derecho.
  - Una hoja abierta conserva su contenido y pasa a ancho completo (ADR-194); una vista de un día abierta se sigue mostrando en la pantalla exterior (ADR-184).
  - El cambio de disposición no promete animación (ADR-206).

### 3.6 Modo zurdo
- Opción en [15](15-settings.md): el "+", el riel y el lado desde donde se abre el menú de pantallas pasan a la **izquierda**, en ambas pantallas.
  - Pantalla interior: los paneles se espejan, el contenido (2/3) a la izquierda y la navegación (1/3) a la derecha; el "+" abajo a la izquierda del contenido y el riel abajo a la derecha, con el panel de navegación (ADR-188, ADR-211).
  - Pantalla exterior: el "+", el riel y el menú de pantallas, que se abre desde el borde izquierdo anclado abajo al inicio (ADR-189).
  - Ritual: los botones Migrar, Cancelar y Hecha abajo al inicio en ese orden y «Salir» arriba al final ([10](10-migration-ritual.md) §4, ADR-190).
  - No cambia de lado nada más: hojas, aviso de deshacer y banners conservan su posición, y las direcciones de swipe no se espejan (ADR-191). El margen de despeje del aviso de deshacer pasa al lado inicial (ADR-197).

## 4. UI e interacción
- `AddButton`, `ActionRail`, `ScreensMenu` y `GlassSurface` ([01-design.md](01-design.md) §7); resumen visual en §10.
- El contenido de la lista deja margen para no quedar tapado por el "+" y el riel.

## 5. Datos y dependencias
- Contiene las pantallas: [05](05-views.md), [08](08-notes.md) y [10](10-migration-ritual.md).
- Filtro: [09](09-tags.md). Configuración: [15](15-settings.md). Archivos recientes: [04](04-file-sync.md).
- El estado de la UI sobrevive a los cambios de configuración ([02](02-architecture.md)).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Abrir o cerrar con una hoja abierta | La hoja se conserva con su contenido. |
| Abrir o cerrar a mitad de un swipe | El gesto se cancela sin escribir (ADR-163). |
| Multiventana o pantalla dividida | El layout depende del tamaño de la ventana, no del dispositivo. |
| Ventana de al menos 600 x 600 dp | Dos paneles. Una ventana menor en ancho o en alto usa un solo panel (ADR-195). |
| La selección del panel izquierdo deja de existir (tag o día eliminados por fuera) | Se vuelve a Pendientes sin filtro (ADR-184 para el día, ADR-199 para el tag). |
| La lista es tan corta que no hay scroll | El riel siempre está visible. El margen inferior cuenta como contenido (§3.3). |
| Cualquier corrección de la lista «Problemas de formato» («Corregir todo», la de un encabezado, «Pasar a nivel superior» o «Hacer subtarea de la anterior») se descarta con la lista abierta | La lista se cierra para que se vea el aviso con «Ver qué pasó» (ADR-221, ampliada por ADR-232). **Aún no implementado**: hoy la lista sigue abierta a toda la altura del panel de contenido y cubre el aviso; se arrastra a la fase 5.1. |
| Archivo de solo lectura ([01](01-design.md) §9) | El riel se conserva (Pantallas, Filtrar, Configuración; en la pantalla interior, en el panel de navegación, ADR-211) para poder abrir la configuración y cambiar de archivo; el «+» queda desactivado; la hoja del filtro abre sobre una lista vacía y sin tags; el menú de pantallas funciona para las cinco listas y su entrada del ritual solo cierra el menú, porque el ritual necesita un archivo cargado; el título es el de la pantalla mostrada; no se muestran los banners de `.sync-conflict` ni de formato (ADR-177). |

## 7. Criterios de aceptación
- [x] Pantalla exterior: lista a pantalla completa, sin barra inferior, con el "+" separado y el riel (pantallas, filtrar, configuración) abajo a la derecha.
- [x] El menú de pantallas se abre a un lado con vidrio y animación, e incluye las 5 pantallas y el ritual.
- [x] El riel y el "+" se ocultan al hacer scroll hacia abajo y reaparecen al subir o al detenerse, con animación elástica.
- [x] Los paneles tienen proporción fija 1/3 – 2/3.
- [x] Pantalla interior: panel izquierdo con pantallas, tags, un calendario de mes en «Fechas», archivos recientes y el riel; contenido y «+» a la derecha (ADR-208, ADR-211).
- [x] «Fechas» es un calendario de mes que resalta los días con entradas y pasa solo entre meses con entradas (ADR-208).
- [x] Al abrir o cerrar se conservan la pantalla, el scroll, la selección, el filtro y las hojas abiertas.
- [x] El modo zurdo pasa el "+", el riel y el menú a la izquierda en la pantalla exterior; en la interior el "+" queda abajo a la izquierda del contenido y el riel va con el panel de navegación, que pasa a la derecha (ADR-211).

## 8. Preguntas abiertas
- Ninguna por ahora.

### Resueltas
- **Lista de formato abierta sobre el aviso tras descartar «Corregir todo» (o una corrección de heading):** resuelta el 2026-12-08 (ADR-221): la lista «Problemas de formato» **se cierra** al descartarse el lote o la corrección, para que el aviso con «Ver qué pasó» sea visible ([03](03-markdown-format.md) §3.9, ADR-210). El 2026-12-08 el usuario la amplió a cualquier corrección de la lista que se descarte, también «Pasar a nivel superior» y «Hacer subtarea de la anterior» (ADR-232). No está implementado: se hace en la fase 5.1, con una prueba (ver §6).

## 9. Estado
- **Estado:** Implementado
- **Última actualización:** 2026-12-08
