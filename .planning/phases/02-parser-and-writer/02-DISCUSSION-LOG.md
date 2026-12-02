# Phase 2: Parser and Writer - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-12-02
**Phase:** 02-parser-and-writer
**Areas discussed:** Fixture real y cierre, Frontera de migrar, Límites de la jerarquía, Editar: texto nuevo

---

## Fixture real y cierre

| Option | Description | Selected |
|--------|-------------|----------|
| Lo copio antes de ejecutar | User copies the file before execution | |
| Ejecutar sin él; bloquear el cierre | Build on synthetic fixtures; verification asks for it | |
| Ya lo tengo en otra ruta | Plan copies it into fixtures/private/ | |

**User's choice:** (free text) "Ya está ahí, se llama bullet-journal.md". It was found at `app/src/test/resources/fixtures/private/`, not in `core/`, and not git-ignored.

| Option | Description | Selected |
|--------|-------------|----------|
| Moverlo a core/ en el plan | First plan creates core/, moves it, adds .gitignore | |
| Ignorarlo ya y moverlo luego | Add .gitignore now, move in plan | |
| Dejarlo en app/ | Contradicts ADR-079 | |

**User's choice:** (free text) "Muévelo al lugar correcto y borra los subdirectorios que se crearon". Done during the discussion: moved to `core/src/test/resources/fixtures/private/`, removed empty `app/src/test/resources/`, added `**/fixtures/private/` to `.gitignore` (uncommitted).

| Option | Description | Selected |
|--------|-------------|----------|
| Sí, mantener ADR-082 | 27 entries with 1–2 spaces become MalformedEntry; ADR-043 confirmed | ✓ |
| Revisar ADR-082 | Propose 2 spaces as a valid unit (open question) | |

---

## Frontera de migrar

| Option | Description | Selected |
|--------|-------------|----------|
| Todo en Fase 3 | Phase 2 only single-line edits; migrate/un-migrate with insertion | ✓ |
| Dividir | `[>]` marking here, copy in Phase 3 | |
| Traer inserción a Fase 2 | Pull §3.8 forward | |

---

## Límites de la jerarquía

| Option | Description | Selected |
|--------|-------------|----------|
| Se quedan (opaque lines between parent and child on delete) | Delete only entry lines | ✓ |
| Se borra el bloque contiguo | Delete everything from parent to last child | |

| Option | Description | Selected |
|--------|-------------|----------|
| Los headings cortan | Valid `#`/`##` date headings cut; malformed headings do not | ✓ |
| Literal: cruza headings | Child can belong to another day | |
| Ningún heading corta | Same as literal | |

| Option | Description | Selected |
|--------|-------------|----------|
| Todos los descendientes `[ ]` y UNKNOWN | Drag any depth | ✓ |
| Solo hijos directos, `[ ]` y UNKNOWN | | |
| Todos los descendientes, solo `[ ]` | | |

| Option | Description | Selected |
|--------|-------------|----------|
| Fuera de la jerarquía (MalformedEntry) | Neither parent nor child; untouched by parent actions | ✓ |
| Cuenta como descendiente | Deleted/dragged with parent if more indented | |

---

## Editar: texto nuevo

| Option | Description | Selected |
|--------|-------------|----------|
| Sí, mismas reglas (ADR-055 on edit) | Shared normalization | ✓ |
| Solo saltos de línea | `$TAG: ` in text stays literal | |

| Option | Description | Selected |
|--------|-------------|----------|
| No: si no cambió, no se escribe | No-op edit | ✓ |
| Sí, normalizar al guardar | Always rewrite | |

| Option | Description | Selected |
|--------|-------------|----------|
| Rechazar con error de validación | Line that re-parses as another type is rejected | ✓ |
| Dejarlo tal cual (literal ADR-055) | Note becomes task | |
| Escaparlo | Alter the text | |

---

## Claude's Discretion

- Test tooling (JUnit 4/5, Kotest, property-based tests), line-model shape, edit API shape, diff-assert helper, package names.

## Deferred Ideas

- Migrate/un-migrate writer tests → Phase 3.
- D-14 on note creation → Phase 3; showing the validation error → Phase 4.
