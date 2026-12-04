# Phase 3: Insertion and Atomic File I/O - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-12-04
**Phase:** 03-insertion-and-atomic-file-i-o
**Areas discussed:** Migrar con jerarquía, Reintento y coincidencia, Posición de inserción, Pruebas y recientes

---

## Migrar con jerarquía

| Option | Description | Selected |
|--------|-------------|----------|
| Se migra y se copia | Pending grandchild under a done subtask becomes `[>]` and is copied, re-hung under the copied parent (consistent with Phase 2 D-09) | ✓ |
| Se queda como está | Only branches whose intermediate ancestors are pending | |
| Solo un nivel | Only direct children | |

| Option | Description | Selected |
|--------|-------------|----------|
| Notas de ramas copiadas | Notes of the parent and of copied subtasks | ✓ |
| Todas las notas descendientes | Any note at any depth | |
| Solo notas hijas directas | First-level notes only | |

| Option | Description | Selected |
|--------|-------------|----------|
| Bloque idéntico al migrado | Copy and descendants exactly as migrate would insert, on any later day | ✓ |
| Solo la línea padre | Only the copy's parent line must be unchanged | |
| Idéntico y bajo mañana | Identical and on the day after the migration | |

| Option | Description | Selected |
|--------|-------------|----------|
| Copia de primer nivel | A migrated subtask's copy goes first-level under tomorrow | ✓ |
| No se ofrece | Core allows only first-level migration | |
| Pregunta abierta en el spec | Leave undecided | |

**User's choice:** all recommended options.

---

## Reintento y coincidencia

| Option | Description | Selected |
|--------|-------------|----------|
| Contenido + contexto | Same exact content within the same day section, unique match | ✓ |
| Contenido en todo el archivo | Same content anywhere | |
| Solo el mismo índice | Discard if not at the original index | |

| Option | Description | Selected |
|--------|-------------|----------|
| Ordinal entre iguales | Same ordinal among identical lines; count changed → discard | ✓ |
| Descartar siempre | Any duplicate + changed file → discard | |
| Mismo índice si coincide | Index first, then ordinal | |

| Option | Description | Selected |
|--------|-------------|----------|
| Todo el bloque igual | All touched lines and the descendant block must be unchanged | ✓ |
| Recalcular desde el padre | Recompute on new content if the parent line is unchanged | |

**User's choice:** all recommended options. Undo follows the same rules (noted in the "next area" prompt).

---

## Posición de inserción

| Option | Description | Selected |
|--------|-------------|----------|
| Tras el último descendiente | After the parent's last descendant entry line | ✓ |
| Tras el último hijo directo | After the last direct child and its contiguous descendants | |
| Al final del bloque | After the last non-empty line before the next entry at the parent's level or higher | |

| Option | Description | Selected |
|--------|-------------|----------|
| Antes del primer más antiguo | Before the first older valid heading; malformed skipped | ✓ |
| Mal formados con fecha legible cuentan | Readable malformed headings also used for ordering | |
| Siempre arriba del año | Ignore order | |

**User's choice:** recommended options.

---

## Pruebas y recientes

| Option | Description | Selected |
|--------|-------------|----------|
| JVM + instrumentados en el Fold | JVM tests for logic, a few instrumented tests on the Z Fold for FileObserver/rename/permission | ✓ |
| Solo JVM | Fake observer; manual check in Phase 4 | |
| Robolectric | Robolectric JVM tests | |

| Option | Description | Selected |
|--------|-------------|----------|
| ≤100 ms en el Fold | Read + parse 10,000 lines, median, instrumented | ✓ |
| ≤250 ms en el Fold | Wider margin | |
| Solo en JVM | JVM threshold only | |

| Option | Description | Selected |
|--------|-------------|----------|
| Últimos 5, más reciente arriba | Max 5, by last use | ✓ |
| Últimos 10 | Max 10 | |
| Sin límite | Manual removal only | |

| Option | Description | Selected |
|--------|-------------|----------|
| Solo el del archivo activo | Delete only `.<active>.dotmark-tmp` at start and on file switch | ✓ |
| Activo y recientes | Also recents' temps | |
| Cualquier .*.dotmark-tmp | All in the active directory | |

**User's choice:** all recommended options.

---

## Claude's Discretion

- Fingerprint algorithm, write serialization primitive, StateFlow shape, preferences storage, "Ver qué pasó" payload shape, `.sync-conflict` matching, insertion code layout in `core`, FileObserver abstraction split.

## Deferred Ideas

- Migrating when tomorrow already has an identical copy; un-migrating inside long chains (offered, not discussed).
- "Ver qué pasó" UI, first-use screen, banners → Phase 4.
- Widget refresh → Phase 6.
