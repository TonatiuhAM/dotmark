# 08 — Pantalla de notas

## 1. Propósito
Ver todas las notas del archivo (líneas `- texto` sin checkbox) y poder modificarlas: cambiar el texto y los tags, convertirlas en tarea o borrarlas.

## 2. Alcance
### Incluye
- Pantalla con **todas** las notas del archivo, **en secciones por día** (un encabezado por día, el más nuevo arriba) y **sin fecha bajo cada nota**: el encabezado es la fecha ([05](05-views.md) §3.5; D-03, ADR-264).
- **Editar** el texto (no puede quedar vacío).
- **Cambiar los tags.**
- **Convertir en tarea** (`- texto` → `- [ ] texto`), conservando su fecha original.
- **Borrar** la nota.
- Añadir **subnota o subtarea** a una nota de primer nivel (un nivel máximo; ADR-036, ADR-037).
- Filtrado y agrupación por tag ([09](09-tags.md)).

### No incluye
- Crear notas desde "+": [07](07-create-entries.md).
- Marcar notas como hechas: las notas no son interactivas como tareas.
- Mostrar las **notas de hoy** dentro de Pendientes, en el bloque «Notas de hoy» (ADR-090, ADR-264): [05](05-views.md) (ajuste en [15](15-settings.md)). Las demás listas no mezclan notas sueltas: se ven aquí (D-07).

## 3. Comportamiento detallado y flujos de usuario [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
### Flujo: ver notas
1. El usuario abre "Notas" desde el menú de pantallas ([14](14-foldable-layout.md)).
2. Ve todas las notas, en secciones por día con las más recientes arriba y un encabezado por día con el texto de [05](05-views.md) §3.5 («Hoy · 15.Dic.Mar», «Ayer · 14.Dic.Lun», «13.Dic.Dom»), sin fecha bajo cada nota, con sus tags y sus hijas indentadas. Con el modo «agrupar por tag» no hay encabezados de día y la fecha vuelve bajo cada nota ([09](09-tags.md); D-14). Una nota que cuelga de una tarea se lista sin indentación (profundidad 0): la indentación cuenta solo los ancestros que son notas (ADR-155).

### Flujo: editar
1. Tap en la nota → hoja de edición.
2. Cambia el texto y/o los tags (en mayúsculas). No se puede guardar vacía.
3. Al guardar se reescribe la línea ([03](03-markdown-format.md) §3.11).

### Flujo: convertir en tarea
1. En la edición, "convertir en tarea".
2. La línea pasa a `- [ ] texto`; la entrada sale de Notas y aparece en Pendientes con su **fecha original** (ADR-057).
3. El texto y los tags sin guardar (no lo que siga escrito en el campo «Tags», ADR-243) se escriben a la vez, y aparece «Convertida en tarea» con "Deshacer" ([06](06-task-actions.md) §3.4.2, ADR-240). El camino inverso, «Convertir en nota», está en el mismo sitio.

### Flujo: borrar
1. En la edición, el botón "borrar".
2. Se pide **confirmación** ([06](06-task-actions.md) §3.4.3, ADR-241).
3. Se eliminan la línea **y sus hijas**; aparece "Deshacer" (ADR-084).

## 4. UI e interacción
- `NoteRow`, `TagChip` y `EditSheet` ([01-design.md](01-design.md) §7).
- Estados vacío y error: [01-design.md](01-design.md) §9.

## 5. Datos y dependencias
- Modelo `Note` (texto, tags, fecha, jerarquía): [03](03-markdown-format.md).
- Ediciones: [03](03-markdown-format.md) §3.11. Escritura: [04](04-file-sync.md).

## 6. Casos límite y manejo de errores [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
| Caso | Comportamiento esperado |
|---|---|
| Guardar vacía | No se permite. |
| La nota cambió por fuera | Se descarta, se recarga y se avisa ([04](04-file-sync.md) §3.5). |
| `==resaltado==` o emojis | Se muestran y editan como texto. |
| Nota con hijas | Las hijas se muestran bajo ella; al borrar la nota se borran también. |
| Sin notas | Estado vacío. |
| Filtro por tag y una nota hija que cumple cuyo padre no | El padre se muestra como fila de contexto, como en [09](09-tags.md) §3.3 (ADR-158). |
| Filtro por día | Solo se ven las secciones de los días elegidos, con sus notas; los hijos siguen el día de su padre ([05](05-views.md) §3.5, R-1). Sin notas esos días, estado vacío por filtro (ADR-264). |

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- [x] Existe una pantalla con todas las notas, en secciones por día con un encabezado por día y sin fecha bajo cada nota, y con sus hijas (D-03; fase 06.1). (`DaySectionsUiTest.notasHasOneHeadingPerDayWithANoteAndNoDateOnTheNotes` e `inNotasANoteUnderATaskStartsItsOwnCardInsideItsSection`, `DaySectionsTest.aNoteOfNotasIsInTheSectionOfItsDay`; los encabezados, vistos en el Fold el 2026-12-16 con «Asi esta bien»)
- [x] Se pueden editar el texto y los tags; no se puede guardar vacía.
- [x] Convertir en tarea sin otros cambios solo inserta `[ ] ` y conserva la fecha.
- [x] Convertir en tarea guarda también lo no guardado y ofrece "Deshacer" (ADR-240, fase 5.1). (`SheetsFlowTest.anEditedNoteIsConvertedWithItsNewTextAndTagInOneWriteAndOneDeshacer` y `convertirEnTareaTurnsTheNoteIntoATaskAndItLeavesNotas`)
- [x] Borrar una nota pide confirmación y mantiene "Deshacer" (ADR-241, fase 5.1). (`SheetsFlowTest.borrarAsksAboutANoteByItsName` y `borrarOnANoteRemovesItAndItsChildNotesAndDeshacerRestoresTheBytes`)
- [x] Se puede borrar una nota (con sus hijas), con "Deshacer". (La confirmación, arriba.)
- [x] Las notas no tienen gestos de swipe; todo se hace desde la edición.
- [x] Filtrado y agrupación por tag.
- [x] Las notas no tienen checkbox ni gestos de estado.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Implementado (ADR-240 y ADR-241, en la fase 5.1); los cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16 (ADR-265)
- **Última actualización:** 2026-12-16
