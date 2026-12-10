# 09 — Etiquetas (tags)

## 1. Propósito
Permitir separar tareas y notas por secciones o temas (p. ej. `PSICO`, `NAVIDAD`) mediante prefijos en el texto, filtrarlas con expresiones booleanas y agruparlas cuando haga falta.

## 2. Alcance
### Incluye
- Sintaxis en el archivo: uno o varios `$NOMBRE: ` al inicio del texto ([03](03-markdown-format.md) §3.7).
- Mostrar los tags en **MAYÚSCULAS** como chips de color.
- **Filtro booleano** por tags en todas las pantallas de entradas (ADR-058).
- **Modo "agrupar por tag"**, que se activa a mano (ADR-058).
- Tags al crear y editar ([07](07-create-entries.md)).
- Lista de tags en el panel izquierdo de la pantalla interior ([14](14-foldable-layout.md)).

### No incluye
- Tags estilo Obsidian (`#tag`) ni metadatos en línea.
- `==SECCION==` como agrupador (ADR-013).
- Gestión masiva de tags (renombrar o borrar en todo el archivo).
- Recordar el filtro al cerrar la app.

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Sintaxis (resumen de [03](03-markdown-format.md) §3.7)
- `- [ ] $PSICO: Tarea 1 de psico`; `- $NAVIDAD: Posibles regalos son...`; `- [ ] $CASA: $URGENTE: Pagar luz`.
- Espacio obligatorio tras `:`. Al leer no se distinguen mayúsculas; se muestran y escriben en MAYÚSCULAS.
- Los tags efectivos de una hija son los suyos **unidos** a los de su padre (ADR-085, [03](03-markdown-format.md) §3.7).

### 3.2 Origen de los tags
- La lista de tags disponibles se **extrae de las entradas del archivo** (no se guarda en otro sitio). Un tag que ya no está en ninguna entrada **desaparece** de la lista y de cualquier filtro activo. Solo cuentan las entradas `Task` y `Note`: un tag que solo está en una entrada con formato incorrecto o sin fecha no se lista (ADR-158).

### 3.3 Filtro booleano
1. El usuario pulsa **filtrar** en el riel ([14](14-foldable-layout.md)).
2. Construye la condición (ADR-092): elige tags **incluidos**, que se combinan con **Y** (todos) u **O** (alguno), y tags **excluidos** (**NO**). Sin paréntesis ni anidación.
3. La pantalla muestra solo las entradas (con tags propios o heredados) que cumplen la condición. Cada fila se evalúa con sus tags efectivos (propios más los del padre); un hijo que cumple cuyo padre no cumple trae a su padre como fila de contexto, igual que en [05](05-views.md) §3.1 (ADR-146). Las filas de contexto no se evalúan contra el filtro: se conservan solo cuando un descendiente conservado las necesita. Esto rige también en Notas, donde una nota hija que cumple trae a su padre como fila de contexto (ADR-158).
4. La lista de tags disponibles en la hoja del filtro (y las sugerencias al crear) se ordena alfabéticamente por el nombre en MAYÚSCULAS, con comparación independiente del idioma del dispositivo (`Locale.ROOT`) (ADR-151).
5. El filtro activo se ve claramente y se puede quitar.
6. El filtro aplica **solo a la pantalla actual** (cada pantalla tiene el suyo) y **no se recuerda** al cerrar la app (ADR-092).

- **Fila del filtro y «Quitar filtro» (ADR-174):** los segmentos se rotulan «Y (todos)» y «O (alguno)». La fila de chips muestra los tags incluidos en el orden del conjunto del filtro (el de la lista de tags disponibles cuando se aplica desde la hoja), con «Y» u «O» a secas entre ellos, después los NO y al final «Quitar filtro». Tocar un chip lo quita. «Quitar filtro» limpia solo el filtro y deja el modo agrupar como está.
- **Archivo sin tags (ADR-174):** la hoja muestra sus rótulos, las áreas Incluir y Excluir vacías, sin texto, y el interruptor.
- **Tocar un tag en el panel izquierdo de la pantalla interior ([14](14-foldable-layout.md) §3.4):**
  - Reemplaza el filtro de la pantalla mostrada en el panel derecho por «incluye ese tag» (se descartan las exclusiones y la combinación Y/O; el modo agrupar no cambia); tocar el único tag incluido quita el filtro (ADR-185, ADR-186).
  - Desde el ritual o la configuración abre Pendientes filtrado por ese tag (ADR-187).
  - La vista de un día tiene un solo filtro compartido por todos los días (ADR-198).
  - Un tag puesto desde el panel que desaparece del archivo devuelve a Pendientes sin filtro; cualquier otro filtro sigue la poda de §6 (ADR-199).

### 3.4 Agrupar por tag
- Modo que se **activa a mano** (no es la vista por defecto).
- Con el modo activo, la lista se divide en secciones por tag, con un grupo "sin tag". Una entrada con varios tags (propios o heredados) **aparece en cada uno de sus grupos** (ADR-092). Cada fila se evalúa con sus tags efectivos y un hijo cuyo padre no pertenece al grupo trae a su padre como fila de contexto (ADR-146).
- Las secciones se ordenan alfabéticamente por el nombre del tag en MAYÚSCULAS (`Locale.ROOT`) y el grupo "sin tag" va siempre al final (ADR-151).
- La única forma de salir del modo agrupar es el interruptor «Agrupar por tag» de la hoja del filtro; el punto del riel y la fila de chips se refieren solo al filtro (ADR-174).

### 3.5 Colores
- A cada tag se le **asigna automáticamente** un color de los acentos de **Catppuccin Mocha**. Los colores **se pueden repetir** si hay más tags que colores (ADR-058; detalle en [01](01-design.md) §4).
- La asignación es **estable**: el color se **deriva del nombre** (hash del nombre en mayúsculas → índice en la lista de acentos), así que el mismo tag tiene siempre el mismo color, en cualquier dispositivo y sesión (ADR-092).
- En el panel de crear y editar, los tags son **píldoras rellenas con ese mismo color** ([06](06-task-actions.md) §3.4.1, ADR-239). Los chips de las filas y del filtro no cambian.
- En ese panel un tag solo se añade tocando una píldora o con espacio, Enter o el «Listo» del teclado; lo que quede escrito sin confirmar no es un tag (ADR-243).

## 4. UI e interacción
- `TagChip`, `TagFilterSheet`, `SectionHeader` y el botón filtrar del `ActionRail` ([01-design.md](01-design.md) §7).
- Estado "vacío por filtro" ([01-design.md](01-design.md) §9).

## 5. Datos y dependencias
- Parseo: [03](03-markdown-format.md). Pantallas: [05](05-views.md) y [08](08-notes.md). Creación: [07](07-create-entries.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| `$` en medio del texto | No es tag. |
| `$PSICO:texto` sin espacio | No es tag. |
| `$psico: ` y `$PSICO: ` | Mismo tag, mostrado `PSICO`. |
| Tag filtrado que desaparece | Se quita del filtro. |
| Hija bajo un padre con tags | Sus tags efectivos son los suyos más los del padre, al filtrar y al agrupar (ADR-085). |

## 7. Criterios de aceptación
- [x] Reconoce uno o varios `$NOMBRE: ` al inicio, con espacio obligatorio.
- [x] Los tags se muestran en MAYÚSCULAS como chips de color.
- [x] Filtro con incluidos (Y u O) y excluidos (NO), disponible en todas las pantallas de entradas y aplicado solo a la pantalla actual.
- [x] El filtro no se recuerda al cerrar la app.
- [x] El modo agrupar se activa a mano.
- [x] Los tags se extraen del archivo; los que desaparecen salen del filtro.
- [x] Colores de Catppuccin Mocha derivados del nombre del tag (siempre el mismo).
- [x] En el modo agrupar, una entrada con varios tags aparece en todos sus grupos.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Implementado
- **Última actualización:** 2026-12-09
