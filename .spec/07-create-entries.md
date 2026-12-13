# 07 — Crear tareas, notas y subtareas

## 1. Propósito
Capturar tareas y notas nuevas desde la app y añadirlas automáticamente al archivo, con el formato correcto, bajo la fecha de hoy.

## 2. Alcance
### Incluye
- **Compositor** (el panel «Crear», §4.1) con **selector Tarea / Nota**, campo de texto y **campo de tags** (fila con los tags existentes y escritura libre) (ADR-054, ADR-239, ADR-252).
- Siempre con fecha de **hoy, en el momento de confirmar** (ADR-017, ADR-056).
- Crear **hijos** (subtarea o subnota) de una entrada de primer nivel, **un nivel máximo** (ADR-037), desde la edición de la entrada ([06](06-task-actions.md) §3.4, [08](08-notes.md)).
- Punto de entrada principal: botón **"+"** ([14](14-foldable-layout.md)). También lo reutilizan el tile y "Compartir" ([11](11-quick-entry.md)) y el widget ([12](12-widget.md)).

### No incluye
- Elegir otra fecha (para otro día se usa migrar).
- Fechas en la línea (ADR-014).

## 3. Comportamiento detallado y flujos de usuario
### Flujo: crear tarea o nota
1. El usuario pulsa "+".
2. Se abre el `EntryComposer`, con el foco en el texto.
3. Con el **selector Tarea / Nota** (§4.1, ADR-252) elige **tarea** (el compositor **siempre empieza en tarea**, ADR-094) o **nota**.
4. Escribe el texto.
5. **Justo debajo**, el campo de tags: puede elegir uno o varios de la **fila de tags** (los existentes en el archivo; ADR-239, antes un desplegable) o **escribir** uno nuevo. Se convierten a **MAYÚSCULAS**.
6. Confirma. Se inserta bajo el heading de hoy ([03](03-markdown-format.md) §3.8):
   - Tarea: `- [ ] $TAG1: $TAG2: texto`.
   - Nota: `- $TAG1: texto`.
7. La entrada aparece en Pendientes (y en Notas, si es nota) con animación.

### Flujo: crear hija
1. En la edición de una tarea o nota **de primer nivel**, el usuario pulsa "añadir subtarea" o "añadir subnota".
2. Escribe el texto (y tags opcionales) y confirma.
3. Se inserta debajo del padre, después de sus hijos, con una unidad de indentación más ([03](03-markdown-format.md) §3.8).

### Reglas de texto (ADR-055)
- **Saltos de línea** en el texto (al pegar): se reemplazan por un espacio. Una entrada es siempre **una sola línea**, para que no se rompa la estructura del archivo.
- **Texto que empieza con `$NOMBRE: `:** se interpreta como tag (igual que si lo hubiera escrito en el archivo) y se pasa a mayúsculas. Así se acepta escribir los tags a mano en el propio texto.
- **Texto que parece sintaxis** (`[x] algo`): se deja tal cual como parte del texto (`- [ ] [x] algo`).
- No se permite confirmar con el texto vacío o solo con espacios.
- **Tag no admitido:** si un tag escrito en el campo de tags tiene caracteres fuera de `A–Z`, dígitos y `_` (p. ej. `año`; [03](03-markdown-format.md) §3.7), o el texto es solo un prefijo de tag, hay un error en línea en el campo de tags que nombra los caracteres permitidos (ADR-160). El tag escrito lo muestra **al intentar crearlo** con espacio, Enter o «Listo»: no se añade y se queda en el campo, pero ya no impide confirmar (ADR-243). El texto que es solo un prefijo de tag sí bloquea la confirmación: no se escribe nada y la hoja sigue abierta. El texto del error es «Los tags solo admiten letras A-Z sin acentos, dígitos y _.», el mismo para el texto que es solo un prefijo de tag (ADR-173).

## 4. UI e interacción
- `AddButton`, `EntryComposer` (con interruptor y `TagField` con su fila de tags) ([01-design.md](01-design.md) §7). Animación de apertura desde el "+" (§8).
- Con teclado físico, Enter confirma ([16](16-dex-keyboard.md)).
- **Campo de tags y teclado (ADR-173):** un Enter de teclado físico confirma en el campo de texto y, en el campo de tags, confirma el tag escrito. El «Listo» del teclado en pantalla oculta el teclado y, en el campo de tags, confirma además el tag escrito, como Enter; si no es válido, muestra el error y lo deja escrito (ADR-243). Con el campo de tags vacío, la fila muestra los elegidos y después todos los demás (ADR-239). **Lo que siga escrito en el campo de tags sin confirmar no es un tag** (ADR-243): un tag solo se añade tocando una píldora («+ Crear» incluida) o con espacio, Enter o «Listo»; al confirmar, lo demás se descarta sin aviso, en el compositor y en el de hijas.
- **Tags y botones del panel nuevo (ADR-239):** el compositor, también el de hijas, usa la misma fila de tags que la edición ([06](06-task-actions.md) §3.4.1, puntos 2 y 3): sustituye al desplegable y a los chips. El botón de confirmar conserva su texto y su acción, con el relleno de acento. No hay «Borrar» ni acciones; el interruptor tarea/nota es el de hoy y hace de «Crear como nota» (desde ADR-252, el selector segmentado de §4.1).
- **Compositor de hijas (ADR-173):** reutiliza «Agregar tarea» o «Agregar nota» según el tipo elegido; desde ADR-252 lleva el diseño de §4.1 con el título «Crear».
- **Cerrar una hoja (ADR-173):** tocar el velo o atrás cierra la hoja y descarta lo escrito, sin pedir confirmación.

### 4.1 Rediseño del panel «Crear» (Implementado, 2026-12-12, fase 5.1, ADR-252; aprobado por el usuario en el Fold el mismo día)
Pedido por el usuario el 2026-12-12 con una imagen de cómo se ve hoy y un mockup, que se respeta lo más fielmente posible en layout, jerarquía y estilo (no se guarda en el repositorio). **Solo presentación:** no cambia cómo se crean tareas, notas ni tags. Sustituye aquí lo que ADR-239 decía del interruptor tarea/nota.
De arriba abajo:
1. **Barrita de arrastre** centrada arriba. Arrastrarla hacia abajo cierra el panel.
2. **Título «Crear»,** grande y alineado al inicio.
3. **Campo de texto** con icono a la izquierda:
   - En modo tarea, una lista con marcas y el texto de ayuda «Escribe una tarea».
   - En modo nota, el icono de nota y «Escribe una nota».
   - El icono y el texto de ayuda cambian con un fundido corto.
   - Al abrirse recibe el foco y abre el teclado, como hoy.
4. **Campo «Tags»** con un icono de etiqueta a la izquierda.
5. **La fila de tags** de hoy (ADR-239), igual que en editar.
6. **Selector Tarea / Nota,** alineado al final, justo encima del botón principal. Es un selector segmentado de vidrio con dos opciones, cada una con icono y texto, y la píldora deslizante del selector del tema y de las secciones. Sustituye al interruptor.
7. **Fila de abajo:**
   - **A la izquierda,** un botón de cerrar «×», de vidrio discreto, que se lee «Cerrar».
   - **A la derecha,** el **botón principal**: relleno del color de acento con brillo de vidrio, borde con brillo y sombra suave, icono «+» y «Agregar tarea» o «Agregar nota». El texto cambia con una transición suave. Es lo más destacado del panel.
- **Botón principal desactivado:** con el campo vacío se ve desactivado, pero conserva su forma y su acento (opacidad de alrededor del 40 %). Al escribir el primer carácter se activa con una transición suave.
- **Estilo:**
  - El panel es de vidrio, con esquinas superiores de unos 32 dp.
  - Los campos son de vidrio, un nivel más claro que el panel, con borde fino; el campo con el foco lleva el borde de acento.
  - El espaciado entre bloques es generoso, como en el mockup.
- **Cerrar:** la «×», atrás, tocar el velo o arrastrar la barrita cierran con el morph de vuelta al «+» y descartan lo escrito sin preguntar, como hoy (ADR-173).
- **Confirmado por el usuario (ADR-252):**
  - El velo sigue sin desenfoque (ADR-238), como en el mockup.
  - El compositor de hijas («Añadir subtarea» o «Añadir subnota» desde editar) usa el mismo diseño y el mismo título «Crear».

## 5. Datos y dependencias
- Inserción: [03](03-markdown-format.md) §3.8. Escritura: [04](04-file-sync.md).
- Tags existentes: [09](09-tags.md).
- Reutilizado por [11](11-quick-entry.md) y [12](12-widget.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Texto vacío | El botón de confirmar está desactivado. |
| Texto pegado con saltos de línea | Se unen con espacios. |
| Tag escrito en minúsculas | Se guarda en mayúsculas. |
| No existe el heading de hoy o el año | Se crean ([03](03-markdown-format.md) §3.8). |
| Heading de hoy mal formado | Se crea el correcto. |
| El archivo cambió mientras se escribía | La inserción se reintenta sobre el contenido nuevo ([04](04-file-sync.md) §3.5). |
| Se confirma pasada la medianoche | Se usa la fecha del momento de confirmar. |
| Hija de una subtarea | No se ofrece. |
| Tag con caracteres no admitidos (p. ej. `año`), al crearlo con espacio, Enter o «Listo» | Error en línea en el campo de tags («Los tags solo admiten letras A-Z sin acentos, dígitos y _.»); no se añade (ADR-160, ADR-243). |
| Texto que es solo un prefijo de tag | El mismo error; no se escribe nada y la hoja sigue abierta (ADR-160, ADR-173). |
| Texto sin confirmar en el campo de tags, válido o no, al confirmar | Se descarta sin aviso; la entrada se crea sin él (ADR-243). |
| El padre de una hija nueva cambió por fuera | Se descarta con «Ver qué pasó» y lo escrito no se pierde: el panel de la hija sigue abierto sobre el padre actual o, si ya no existe, «Ver qué pasó» lo muestra para copiarlo ([04](04-file-sync.md) §3.5, ADR-257 (c)). |
| Crear una hija con un índice fuera del modelo o que no es una entrada de primer nivel | Se rechaza sin escribir (`NOT_FIRST_LEVEL`), sin lanzar excepción (ADR-161). |

## 7. Criterios de aceptación
- [x] "+" abre el compositor con el foco en el texto.
- [x] Un selector elige entre tarea y nota (antes un interruptor; ADR-252).
- [x] El campo de tags debajo del texto ofrece la fila de tags (antes un desplegable, ADR-239) y escritura libre; los tags se guardan en mayúsculas.
- [x] La línea insertada sigue el formato exacto, bajo el heading de hoy (creado si falta).
- [x] No hay selector de fecha; se usa la fecha al confirmar.
- [x] Se pueden crear hijos de un solo nivel desde la edición de una entrada de primer nivel.
- [x] Los saltos de línea se reemplazan por espacios.
- [x] No cambia ninguna otra línea del archivo.
- [x] El compositor y el de hijas usan la fila de tags nueva; el primero tiene el selector Tarea / Nota (antes el interruptor, ADR-252) y el de hijas no; ninguno muestra «Borrar» ni acciones (ADR-239, fase 5.1). (`ComposerTest.theComposerConfirmsWithAPillOfThePanelAndHasNoOtherButton` y `theChildComposerConfirmsWithAPillOfThePanelAndHasNeitherSwitchNorOtherButton`; `CreatePanelTest.theSelectorIsAPairOfOptionsThatSwitchesTheKindAndTheLabels` y `theChildComposerHasTheSameDesignWithTheTitleCrearAndNoSelector`)
- [x] Lo que queda escrito en el campo de tags sin confirmar no se añade como tag ni impide confirmar (ADR-243, fase 5.1). (`ComposerTest.whatIsLeftTypedInTheTagFieldIsNotATagAndBlocksNothing` y `whatIsLeftTypedInTheTagFieldOfTheChildComposerIsNotATagEither`; `SheetsFlowTest.aSearchLeftInTheTagFieldIsWrittenNowhere`)
- [x] Panel «Crear» (§4.1): barrita, título, campos con icono, fila de tags, selector Tarea / Nota con la píldora deslizante, «×» y botón principal, en el orden del mockup.
- [x] El icono y el texto de ayuda del campo, y el texto del botón, cambian con el tipo con una transición corta.
- [x] Con el campo vacío, el botón principal conserva forma y acento al 40 % y no se puede pulsar; se activa al escribir.
- [x] La «×», atrás, el velo y arrastrar la barrita cierran con el morph hacia el «+» sin escribir nada.
- [x] Lo que se escribe y se crea es exactamente lo de antes.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Implementado. La fila de tags de ADR-239 y la regla de ADR-243, en la fase 5.1; el panel «Crear» de §4.1, el 2026-12-12, visto y aprobado por el usuario en el Fold ese día (ADR-252: «Me gusta y se siente excelente»).
- **Última actualización:** 2026-12-12
