# Phase 5: Inner Screen - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-12-06
**Phase:** 05-inner-screen
**Areas discussed:** Fechas del panel izq., Tags del panel izq., Modo zurdo en interior, Riel/ritual/hojas

---

## Fechas del panel izq.

| Option | Description | Selected |
|--------|-------------|----------|
| Día completo | Own view with all valid entries of the day, file order, title = day label | ✓ |
| Pantalla actual + día | Current screen limited to that day | |
| Pendientes del día | Always Pendientes limited to that day | |

| Option | Description | Selected |
|--------|-------------|----------|
| Todos, recientes arriba | Flat list of every day, newest first | |
| Solo los últimos N días | Short list with "ver más" | |
| Agrupados por mes | Month headers with days beneath | ✓ |

| Option | Description | Selected |
|--------|-------------|----------|
| Sí, igual que en las listas | Same rows, gestures, undo; tag filter applies | ✓ |
| Acciones sí, filtro no | | |
| Solo lectura | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Expandidos, recientes arriba | Always expanded, newest first | ✓ |
| Plegables, solo mes actual abierto | | |
| Plegables, todos abiertos | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Atrás o elegir otra cosa | Back or another left-panel item exits; day view survives folding | ✓ |
| Botón de cerrar en el título | Extra × control | |

**Notes:** "+" in the day view still creates under today (spec 00 excludes other dates).

---

## Tags del panel izq.

| Option | Description | Selected |
|--------|-------------|----------|
| Reemplaza el filtro | Filter becomes "includes that tag" | ✓ |
| Se suma al filtro | Adds to included tags | |
| Alterna (toggle) | | |

| Option | Description | Selected |
|--------|-------------|----------|
| La pantalla del panel derecho | Filter applies to what is shown | ✓ |
| Siempre Pendientes | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Chips con color y marca | TagChip, stable colors, active highlighted, tap again clears | ✓ |
| Lista simple sin estado | | |
| Chips con conteo | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Va a Pendientes filtrada | From ritual/settings, tag tap opens filtered Pendientes | ✓ |
| Vuelve a la última lista | | |

---

## Modo zurdo en interior

| Option | Description | Selected |
|--------|-------------|----------|
| Paneles en espejo | Content left, navigation right, rail bottom-left over content | ✓ |
| Riel sobre el contenido, paneles fijos | | |
| Riel sobre la navegación | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Todo en espejo | Ritual buttons bottom-left reversed, "Salir" top-right | ✓ |
| Solo los botones de acción | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Solo lo del spec | "+", rail, menu, ritual buttons; swipes not mirrored | ✓ |
| También el aviso de deshacer | | |

---

## Riel, ritual y hojas

| Option | Description | Selected |
|--------|-------------|----------|
| Igual que en exterior | "Pantallas" opens the same menu | ✓ |
| Se oculta en interior | | |
| Enfoca el panel izquierdo | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Ambos en el panel derecho | Settings and ritual in right pane; left panel usable | ✓ |
| Ritual a pantalla completa | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Sobre el panel derecho | Sheets anchored to the 2/3 pane | ✓ |
| A todo el ancho | | |
| Centrada con ancho máximo | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Solo ancho Expanded ≥840dp | Two panes only at Expanded | ✓ |
| Medium y Expanded ≥600dp | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Igual que en Configuración | Same recents list and rules, no "Elegir otro" | ✓ |
| Solo los disponibles | | |

---

## Claude's Discretion

- Left-panel construction (one scrolling column, spec order), continuity mechanics, WindowSizeClass dependency, month header format, test strategy, inner-screen glass cost measurement.

## Deferred Ideas

- Per-tag counts, collapsible months, mirrored undo notice, hiding the rail's "Pantallas" on inner — all declined.
