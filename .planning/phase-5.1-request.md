# Phase 5.1 — Liquid Glass navigation redesign: user request and decisions

Received 2026-12-08 while the Phase 5 code-review fixes were running. To become an inserted phase 5.1 after Phase 5 closes (user decision). Spec first (CLAUDE.md rules 2, 3, 5, 6): this request amends ADR-065/091/166/170/171 (rail at the bottom, rail hide), ADR-192, ADR-211 and Q2–Q4 of 2026-12-08 (rail in the navigation panel corner, "Pantallas" kept), the screens menu (ScreensMenu/≡), and 14 §3.x; record new ADRs that supersede them.

The user mentioned 3 reference images (1: dark, separated bubbles + pill highlighting the active item in a group; 2: white, vertical segmented control + separate FAB below — do NOT copy the white strip that reserves space; 3: current app state). **The images were NOT received** in the session; ask the user to attach them before the UI-SPEC is written.

## Request (user's words, verbatim)

Cambio de UI: rediseño de los controles flotantes del lado derecho ($DOTMARK)

CONTEXTO
La app debe seguir el lenguaje visual y de animación de Liquid Glass (iOS 26), con los controles en el lado derecho como en el iPhone Duo / plegables, pensado para usarse con el pulgar en un Galaxy Z Fold. La implementación actual va por buen camino, pero hay dos problemas:
1. Las secciones no son un carrusel con indicador deslizante: hoy hay un botón (≡) que ABRE las vistas. Eso está mal.
2. Filtros y Configuración están dentro de la misma burbuja que el botón de vistas, así que parecen parte del mismo control. Deben ser botones aparte.

LAYOUT DESEADO (lado derecho, flotando sobre el contenido)
- Configuración: botón circular independiente (arriba)
- Filtros: botón circular independiente (arriba)
- Segmented control vertical (una sola cápsula): Pendientes, Notas, Terminadas, con una PILL de cristal sobre la sección activa
- ( + ) FAB agregar tarea (ya está bien, mantenerlo separado)
Filtros y Configuración van en la parte superior derecha, cada uno en su propia burbuja con un espacio visible entre ellos. Las secciones y el FAB van en la mitad inferior, al alcance del pulgar.

REQUISITOS DEL SEGMENTED CONTROL DE SECCIONES
- Una cápsula vertical con un ícono por sección: Pendientes, Notas, Terminadas.
- Eliminar el botón ≡ que abre un menú de vistas. Las secciones deben verse siempre y cambiarse con un solo toque.
- Una pill de Liquid Glass marca la sección activa.
- Al tocar otra sección, la pill se DESLIZA hasta ella con animación spring (rebote ligero, ~350–450 ms). No debe desaparecer y reaparecer.
- Mientras viaja, la pill se estira un poco en la dirección del movimiento y vuelve a su forma al llegar (efecto "gota", como en iOS 26).
- Las secciones deben ser un carrusel/pager: se puede cambiar de pantalla con swipe horizontal. Durante el swipe, la posición de la pill se interpola según el progreso del deslizamiento (sigue al dedo), no solo al terminar.  → AMENDED by decision D1 below (vertical drag on the capsule).
- El ícono activo cambia de color o de peso, y los inactivos quedan atenuados.
- Accesibilidad: cada ícono con su etiqueta (contentDescription o equivalente) y área táctil mínima de 48dp.

REQUISITOS DE LOS BOTONES INDEPENDIENTES (Filtros, Configuración, +)
- Cada uno en su propio círculo de cristal, sin compartir contenedor.
- Misma familia visual que el segmented control para que se lea como un sistema, pero claramente separados.
- Feedback al presionar: escala ~0.92 con spring y un brillo sutil.

MATERIAL LIQUID GLASS (aplicar a todas las burbujas)
- Fondo translúcido con desenfoque del contenido que pasa por detrás (usa blur real si la plataforma lo permite, con fallback a un fondo semitransparente).
- Borde de 1px con un highlight claro arriba que se desvanece hacia abajo.
- Sombra suave y difusa.
- Las burbujas flotan ENCIMA del contenido. La lista no debe reservar una columna vacía; basta con un padding derecho pequeño para que el texto importante no quede tapado.

PROCESO
1. Antes de escribir código, explícame en pocas líneas qué componentes vas a crear o modificar y cómo vas a sincronizar la pill con el pager/swipe.
2. Implementa usando el stack que ya usa el proyecto, sin añadir dependencias pesadas salvo que sea necesario (si lo es, dime cuál y por qué).
3. Mantén funcionando toda la lógica existente de filtros, configuración y creación de tareas; esto es solo un cambio de presentación y navegación.
4. Al terminar, dime cómo probar: tocar cada sección, hacer swipe entre pantallas y probar con la app abierta y cerrada en el Fold.

PARTE 2: MODO PANTALLA ABIERTA (Fold desplegado / pantalla ancha)

PROBLEMA ACTUAL
Al abrir el Fold se muestra la barra lateral izquierda (Pantallas, Tags, calendario), pero la cápsula flotante (≡, filtros, configuración) se movió tal cual al lado izquierdo, ENCIMA de la barra lateral. Esto está mal porque:
- El botón ≡ duplica la lista "Pantallas" que ya está en la barra lateral.
- La cápsula tapa el calendario (los días 1 y 7 quedan ocultos).
- Pone una superficie de cristal encima de otra, cosa que Liquid Glass evita.
- Pedí INTEGRAR las acciones en la barra lateral, no moverlas de lugar.

PRINCIPIO (igual que iPadOS 26 con Liquid Glass)
Los controles flotantes del modo plegado SE TRANSFORMAN en la barra lateral del modo abierto. Nunca se muestran los dos a la vez. Un mismo control, dos formas según el ancho de la pantalla.

COMPORTAMIENTO EN PANTALLA ABIERTA
- En este modo NO se muestra la cápsula flotante (ni ≡, ni filtros, ni configuración como burbujas sueltas).
- Secciones: la lista "Pantallas" de la barra lateral ES el selector de sección. La fila activa lleva la MISMA pill de Liquid Glass del modo plegado, y al cambiar de sección la pill se DESLIZA verticalmente entre filas con spring. Quitar la barrita morada fija y usar solo la pill.
- Filtros: integrarlos en la barra lateral, en el bloque de Tags (que ya funciona como filtro). Por ejemplo, un encabezado "Filtros" con un ícono que despliega las opciones de filtro ahí mismo, más los chips de tags.
- Configuración: un ícono de engrane en el encabezado de la barra lateral (a la derecha del título "Pantallas") o como última fila fija en el pie. Que no flote sobre nada.
- FAB (+): se queda abajo a la derecha del panel de tareas, como ahora.
- La barra lateral es un panel flotante de cristal: margen de ~8–12dp alrededor, esquinas redondeadas y material Liquid Glass. Nada debe quedar encima de ella.
- El cristal se usa solo en la capa de controles (barra lateral, FAB). Las tarjetas de tareas y el calendario son contenido y no llevan glass.

COHERENCIA ENTRE MODOS
- La sección activa se conserva al abrir o cerrar el Fold.
- Si es viable, anima la transición: la cápsula se expande hacia la barra lateral (o la barra se contrae hacia la cápsula) en lugar de cambiar de golpe.
- Modo plegado: la cápsula muestra Pendientes, Notas y Terminadas. Migradas, Canceladas y Ritual de migración van en un botón "Más" al final de la cápsula. Modo abierto: las 6 pantallas aparecen en la lista lateral.
- Usa el ancho de la ventana (no el modelo del teléfono) para decidir el layout, de modo que también funcione en pantalla dividida.

En el plan previo (paso 1 de PROCESO), explica también cómo vas a compartir el estado de la sección activa y de la pill entre la cápsula y la barra lateral.

## User decisions (2026-12-08, answers to the orchestrator's questions)

- **D1 Gesture (amends "carrusel/pager … swipe horizontal"):** "El carrusel se queda del lado derecho por lo que el swipe SOBRE el carrusel sería hacia arriba y hacia abajo." Sections change by tapping the capsule or by dragging up/down ON the capsule; the pill follows the finger during the drag. No horizontal pager swipe over the list: horizontal row swipes keep migrar/cancelar (spec 06) unchanged.
- **D2 Timing:** new inserted phase 5.1 "Liquid Glass navigation", after Phase 5 is closed (review fixes + verification + UAT), with its own spec, plans and device test. Material polish (highlight, shadow, glow) may be done here or left to Phase 8 — to decide in 5.1 discuss.
- **D3 Left-handed:** in Modo zurdo all floating controls (capsule, Filtros, Configuración, "+") mirror to the left (as ADR-189); in open mode the sidebar goes right as today (ADR-188).
- **D4 Scroll:** the capsule and the circle buttons hide on scroll down and come back on scroll up / when scrolling stops, as today (ADR-065/166); "+" too.
- **D5 Section transition:** when the section changes (tap or capsule drag) the list slides vertically, in the pill's direction, with the same spring.
- **D6 Settings in open mode:** a gear icon in the sidebar header, to the right of the "Pantallas" title.
- **D7 Filters in open mode:** inline in the Tags block: a "Filtros" header with an icon that expands the same options as today's filter sheet (include/exclude, grouping) inside the sidebar, above the tag chips; nothing floats.

## Orchestrator's step-1 plan (already shown to the user)

- `SectionCapsule` (vertical segmented control: Pendientes, Notas, Terminadas + "Más" for Migradas, Canceladas, Ritual) replaces ActionRail and ≡; ScreensMenu removed in both modes.
- `LiquidPill` shared by the capsule and the sidebar "Pantallas" list; `GlassCircleButton` for Filtros, Configuración, "+" (spring press 0.92 + glow).
- Source of truth for the section: AppViewModel `screen` (already preserved across fold/unfold). Pill position = an animated float hoisted in AppRoot (`SectionIndicatorState`), read by both forms with different geometry; during a capsule drag it follows the finger, on release it settles with a spring (~400 ms); "gota" stretch proportional to the velocity.
- Layout chosen by window width (existing PaneLayout), so split-screen works. Capsule ↔ sidebar transition animated if viable.
- No new dependencies (Compose foundation + Haze 1.7.2 GlassBackend).

## Carried from Phase 5 (user decision 2026-12-08)

- **Gap G-05-1 (must be fixed in 5.1):** on the unfolded Fold the panel rail (C-04, ADR-211 Q3) overlaps the "Fechas" calendar; a tap on day 1 opened Configuración. `InnerScreenInstrumentedTest.aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` fails 3/3 on device because of it (05-VERIFICATION.md, "Device re-run"). The user chose to fix it in 5.1 rather than patch Phase 5. Phase 5.1 must make this device test pass again (nothing may float over the sidebar).
- **Format list closes on a discarded fix (ADR-221, user decision 2026-12-08; NOT implemented in Phase 5):** when «Corregir todo» or a heading fix is discarded and the notice with «Ver qué pasó» appears, the «Problemas de formato» list must close so the notice is visible (today it stays open at full height of the content pane and covers the notice). Implement it in 5.1 with a test (the list is closed after the discard and the notice is reachable); update spec 14 §6 and spec 03 §3.9 (both already state the rule as «aún no implementado») when done.
