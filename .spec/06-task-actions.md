# 06 — Acciones sobre tareas

## 1. Propósito
Permitir cambiar el estado de una tarea con gestos rápidos al estilo BuJo, editarla o borrarla, y que cada cambio quede escrito en el archivo markdown modificando solo las líneas afectadas, con posibilidad de deshacer.

## 2. Alcance
### Incluye
- **Tap en el círculo** (checkbox): alternar pendiente ↔ hecha.
- **Tap en la tarea o su texto:** abrir la **edición** de la tarea (ADR-044).
- **Swipe a la derecha:** **migrar** (y des-migrar, en toggle).
- **Swipe a la izquierda:** **cancelar** (y des-cancelar, en toggle).
- **Edición:** texto, tags, crear subtarea o subnota, **convertir en nota** (ADR-240) y **borrar** con un botón específico (ADR-047) y confirmación (ADR-241).
- **Deshacer** tras completar, migrar, cancelar, borrar o convertir (ADR-046, ADR-240).
- Feedback háptico ([01](01-design.md) §8).
- Menú contextual con clic derecho (DeX, [16](16-dex-keyboard.md)).

### No incluye
- **Agendar** (fuera de alcance, ADR-029).
- Ritual guiado: [10](10-migration-ritual.md).
- Crear entradas nuevas desde "+": [07](07-create-entries.md).

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Tap en el círculo: hecha ↔ pendiente
- `[ ]` → `[x]` y `[x]` → `[ ]`. Solo cambia el carácter de estado ([03](03-markdown-format.md) §3.4).
- Vibración y animación de marcado. Aparece "Deshacer" (al completar).
- Sobre una **migrada** o **cancelada**: la marca como **hecha** `[x]` (ADR-087).
- Sobre una `UNKNOWN`: la marca como hecha `[x]`, igual que una pendiente (ADR-081).
- **Padre con hijos:** al completar un padre, sus hijos **pendientes** también pasan a `[x]`; al desmarcarlo, solo cambia el padre (ADR-089).
- Una fila que sale de una lista se lleva durante un fotograma las filas anidadas bajo ella, antes de que llegue la proyección: un padre completado oculta de inmediato a sus hijas pendientes (ADR-172).

### 3.2 Swipe derecha: migrar ↔ pendiente (toggle) [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
- Sobre una pendiente: **migrar** ([03](03-markdown-format.md) §3.8.1):
  - La original y sus subtareas pendientes pasan a `[>]`; la original **sale de Pendientes al momento** y se ve en Migradas (D-06, ADR-264).
  - Se insertan copias `[ ]` (padre + subtareas pendientes + notas hijas) bajo **mañana**, el día siguiente a hoy (ADR-041).
  - Los descendientes pendientes se migran y se copian **a cualquier profundidad**, aunque un ancestro intermedio esté hecho o cancelado; en la copia cuelgan de su ancestro copiado más cercano (ADR-119).
  - Se copian las notas de las ramas copiadas, sin modificar las originales (ADR-120).
  - Una subtarea se puede migrar por sí sola; su copia va como entrada de primer nivel bajo mañana (ADR-122).
- Sobre una migrada `[>]` (que se ve en **Migradas** y, como fila de contexto de un hijo pendiente, en Pendientes: la original ya no sale en Pendientes aunque su copia siga pendiente, [05](05-views.md) §3.1; D-06, ADR-264): **la devuelve a pendiente** `[ ]` con el mismo gesto (ADR-045), y también a sus subtareas que se migraron con ella. Además **se borra la copia** (con sus hijos), siempre que no se haya modificado. Si la copia cambió (texto, estado o hijos), se deja como está y se avisa (ADR-087). Relación original–copia: [03](03-markdown-format.md) §3.9.1; la copia se busca en cualquier día posterior o en el mismo día después de la original (ADR-123), y solo se borra si su bloque es idéntico al que insertaría migrar (ADR-121).
- Vibración al superar el umbral. Aparece "Deshacer".
- Sobre `[x]`, `[-]` y `[/]` el swipe a la derecha no hace nada: la fila no se mueve, no hay fondo, vibración ni escritura. Las notas nunca hacen swipe (ADR-137).
- **Háptico de confirmación:** solo migrar reproduce `haptic.migrate` al confirmar; des-migrar, cancelar y des-cancelar no tienen háptico de confirmación (el de umbral al arrastrar no cambia) y las acciones de TalkBack no vibran (ADR-164).
- **TalkBack:** las filas pendientes y `UNKNOWN` ofrecen la acción «Migrar» y las `[>]`, «Desmigrar» (ADR-162).

### 3.3 Swipe izquierda: cancelar ↔ pendiente (toggle)
- Sobre una pendiente (o `UNKNOWN`): → `[-]`. Sus hijos **pendientes** también pasan a `[-]` (ADR-089).
- Sobre una cancelada (`[-]` o `[/]`): → `[ ]` (ADR-045). Solo cambia esa tarea.
- Vibración al superar el umbral. Aparece "Deshacer".
- Sobre `[x]` y `[>]` el swipe a la izquierda no hace nada: la fila no se mueve, no hay fondo, vibración ni escritura (ADR-137).
- **TalkBack:** las filas pendientes y `UNKNOWN` ofrecen la acción «Cancelar» y las `[-]` y `[/]`, «Descancelar» (ADR-162).

### 3.4 Edición (tap en la tarea o su texto)
1. Se abre el panel de edición de vidrio, que nace de la tarjeta ([18](18-morph-transitions.md) §3.3), con el texto y los tags.
2. El usuario puede:
   - Cambiar el texto (no puede quedar vacío) y los tags (en mayúsculas).
   - **Añadir subtarea o subnota** (solo si la tarea es de primer nivel: un nivel máximo, ADR-037).
   - **Borrar** la tarea **y sus hijos** con un botón específico. **Pide confirmación** (§3.4.3) y después aparece el aviso "Deshacer" (ADR-084, ADR-241).
   - **Convertir en nota**, si es una tarea pendiente (§3.4.2).
   - Corregir el formato, si la entrada está mal formada ([03](03-markdown-format.md) §3.9).
3. Al guardar, se reescribe la línea ([03](03-markdown-format.md) §3.11).
- **Tags propios (ADR-173):** la hoja muestra y guarda los tags propios de la entrada; los que hereda de su padre no se escriben en su línea (ADR-085).
- **Lo escrito se conserva (ADR-251 (b)):** si el archivo deja de poder leerse un momento con el panel abierto, al volver el panel sigue con su texto; no se escribe nada en el archivo sin que el usuario guarde ([04](04-file-sync.md) §6).
- **Entrada mal formada (ADR-173):** la hoja solo ofrece las correcciones de [03](03-markdown-format.md) §3.9; la entrada no se edita ni se borra hasta corregirla. Sus correcciones llevan el aspecto de los botones de acción (§3.4.1).
- **«Corregir» desde la lista (ADR-257 (a)):** «Corregir» de una entrada mal formada o de un encabezado en la lista «Problemas de formato» ([03](03-markdown-format.md) §3.9) toma la línea y el modelo de la misma lista que se tocó, como ya hace «Corregir todo». Si el archivo cambió entre que se dibujó la lista y el toque, la corrección se escribe en la línea tocada, encontrada de nuevo como dice [04](04-file-sync.md) §3.5, o se descarta con «Ver qué pasó»; nunca va a otra línea.
- **Guardado descartado (ADR-257 (c)):** si «Guardar cambios», «Convertir», «Añadir subtarea» o «Añadir subnota» se descartan porque la línea cambió por fuera, lo escrito no se pierde: si la entrada sigue existiendo, el panel queda abierto con lo escrito sobre la entrada actual, para volver a guardar; si ya no existe, el panel se cierra y «Ver qué pasó» muestra además lo escrito, para copiarlo. Nada se escribe sin que el usuario vuelva a guardar. Lo mismo para el panel de una hija nueva. Cuándo sigue existiendo la entrada: [04](04-file-sync.md) §3.5.
- **Cada escritura cierra solo su panel (ADR-257 (b)):** al terminar la escritura de un panel (guardar, convertir, añadir una hija, borrar o corregir), se cierra solo el panel que la pidió, con su confirmación si la tiene. Un panel que se abrió después sigue abierto con lo escrito: por ejemplo, el de crear abierto tras salir del de edición por el velo mientras este aún guardaba.

#### 3.4.1 El panel (ADR-239)
De arriba abajo:
1. **Título:** el campo de texto, como hoy.
2. **Campo «Tags»:** escribir, buscar o crear.
3. **Fila de tags:** justo debajo, una sola línea con desplazamiento horizontal que nunca salta de línea.
   - Cada tag es una **píldora rellena con su color** ([09](09-tags.md) §3.5), con el texto oscuro o claro que más contraste con ese color.
   - **Asignado:** color sólido y una «×» a la derecha; tocarla lo quita. **Disponible:** un «+» a la izquierda y algo más atenuada; tocarla lo asigna.
   - Primero los asignados y después los disponibles. Al asignar o quitar, la píldora cambia de aspecto con suavidad y la fila se reordena con animación.
   - **Escribir en el campo filtra la fila**, asignados y disponibles, con la regla de coincidencia de hoy (el tag empieza por lo escrito, sin distinguir mayúsculas). Si **ninguno** coincide y el nombre es válido, aparece la píldora **«+ Crear «texto»»**, que crea el tag y lo asigna. Espacio y Enter, y ahora el «Listo» del teclado en pantalla (ADR-243), lo crean, también cuando hay coincidencias. Con un nombre no válido no hay «+ Crear»; el error de siempre (ADR-160) aparece al intentar crearlo así.
   - Desaparecen los chips de encima del campo y la lista vertical de sugerencias.
   - La hoja sigue guardando solo los tags propios (ADR-085), y **lo escrito en el campo sin confirmar no es un tag**: al guardar o convertir se descarta sin aviso (ADR-243).
4. **Acciones:** botones en una cuadrícula de **dos columnas**: «Añadir subtarea» (icono de lista), «Añadir subnota» (icono de nota) y, en la segunda fila a la izquierda, «Convertir en nota» o «Convertir en tarea» (icono de flechas de intercambio). Los que no correspondan a la entrada no se muestran y los demás ocupan su sitio en el mismo orden.
5. **Pie**, con más espacio por encima: **«Borrar»** a la izquierda y **«Guardar cambios»** a la derecha.

Aspecto: [01](01-design.md) §7.2. Qué hace «Guardar cambios» y cuándo está desactivado cada botón no cambian. **«Añadir subtarea» o «Añadir subnota» guarda primero** los cambios del panel, como «Convertir» (§3.4.2), y luego abre el panel del hijo; sin cambios no se escribe nada (ADR-251 (c)). Ese guardado no ofrece «Deshacer», como cualquier otro guardado de la edición (§3.5), y con un texto que no se puede guardar (vacío o que es solo un prefijo de tag) los dos botones están desactivados, como «Convertir» (ADR-257 (e)). La hoja de crear, en [07](07-create-entries.md).

#### 3.4.2 Convertir (ADR-240) [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
- **«Convertir en nota»** en una tarea **pendiente** `[ ]`, de cualquier nivel: `- [ ] texto` → `- texto` ([03](03-markdown-format.md) §3.11). **No se ofrece** en una hecha, migrada o cancelada: perderían su estado. Tampoco en una `UNKNOWN`, que perdería su carácter.
- **«Convertir en tarea»** en una nota ([08](08-notes.md)).
- **Guarda lo que haya sin guardar:** si el texto o los tags cambiaron en el panel, se escriben **en la misma escritura** que la conversión, sobre la misma línea. Está desactivado cuando lo estaría «Guardar cambios»: texto vacío o que es solo un prefijo de tag, o una escritura en curso. Lo que quede escrito en el campo «Tags» se descarta (ADR-243).
- Se conservan el título, los tags, la fecha y las hijas: solo cambia la línea de la entrada.
- Al terminar, el panel se cierra ([18](18-morph-transitions.md) §3.3) y, si la entrada deja la lista, se anima su salida. Qué lista la muestra lo deciden las reglas de hoy: una nota recién convertida puede seguir en Pendientes si es una nota de hoy y el ajuste «Mostrar las notas de hoy en Pendientes» está activo, o si tiene subtareas pendientes ([05](05-views.md), [15](15-settings.md); ADR-264).
- Aparece «Convertida en nota» o «Convertida en tarea» con **«Deshacer»** (§3.5).
- Si la línea resultante se leería de otra manera (por ejemplo, un texto que empieza por `[x] `), no se escribe nada, se avisa como en cualquier escritura fallida y el panel sigue abierto con lo escrito. Si la línea cambió por fuera, se descarta con «Ver qué pasó», como las demás; la acción se llama como su botón. Lo escrito no se pierde (§3.4, ADR-257 (c)).

#### 3.4.3 Confirmar el borrado (ADR-241)
- «Borrar» abre un panel de confirmación que **nace del propio botón** ([18](18-morph-transitions.md) §3.4, fila 16). Dice que se borra la entrada y, si tiene hijas, **que se borran también y cuántas son** (todas las que se borrarían, ADR-084). Textos: ADR-242 (a).
- Al confirmar, se borra y se cierran los dos paneles; aparece «Deshacer». Al cancelar (su botón, «atrás» o el velo), se vuelve al panel de edición con lo escrito intacto.

### 3.4.4 Menú de pulsación larga (ADR-250)
Pedido por el usuario el 2026-12-12: con la mano derecha el círculo de marcar queda al otro lado, y no quiere que se mueva con el lado de la mano.
- Mantener pulsada una **tarea pendiente** abre un **mini menú** que nace de su tarjeta, como dice [18](18-morph-transitions.md) §1: la tarjeta se eleva y el menú crece desde ella. Es un menú anclado, como «Más», con velo y con «Cerrar» al tocar fuera o con atrás.
- Por ahora tiene una sola opción: **«Marcar como terminada»**. Hace exactamente lo que el toque en el círculo (§3.1): la misma escritura y el mismo aviso con «Deshacer». El menú se cierra al elegirla.
- Las notas, las tareas hechas, migradas, canceladas o de estado desconocido y las entradas con formato incorrecto no tienen menú: la pulsación larga no hace nada en ellas.
- El círculo no cambia de sitio. El swipe, el toque en el texto (editar) y el toque en el círculo siguen como hoy. Si el dedo se mueve antes del tiempo de pulsación larga del sistema, es un swipe o un desplazamiento y el menú no se abre.
- Accesibilidad: la opción se lee «Marcar como terminada» y el menú tiene el título hablado «Opciones». Con TalkBack la fila ya ofrece marcar como hecha con su círculo, así que no se añade otra acción.
- Pulsar y mantener da la respuesta háptica de pulsación larga del sistema ([01](01-design.md) §8).
- Funciona igual en uno y dos paneles, en las listas y en la vista de un día.

### 3.5 Deshacer (ADR-046)
- Tras completar, migrar, cancelar, **borrar** o **convertir**, aparece un aviso breve con **"Deshacer"** (ADR-088, ADR-240).
- Deshacer revierte **exactamente** las líneas que escribió esa acción (incluidas las copias insertadas al migrar), usando el mismo pipeline verificado ([04](04-file-sync.md)). Si esas líneas cambiaron por fuera, el deshacer se descarta y se avisa.
- **Alcance:** "Deshacer" se ofrece solo tras completar, migrar, cancelar, borrar (incluida una nota) y **convertir** una tarea en nota o una nota en tarea (ADR-240). No se ofrece tras desmarcar, des-migrar, des-cancelar, editar (incluido el guardado previo de «Añadir subtarea» o «Añadir subnota», ADR-257 (e)), crear ni corregir formato (ADR-138). Deshacer una conversión deja la línea **exactamente** como estaba antes, incluido el cambio de texto o de tags que se guardó con ella.
- **Pila de varios niveles:** cada acción deshacible apunta su inverso; deshacer aplica la entrada más nueva por el pipeline verificado y, si sus líneas cambiaron por fuera, la descarta con un aviso y la saca de la pila (ADR-139).
- **Aviso:** dura unos 5 s (más si accesibilidad lo pide). Al tocar "Deshacer", si quedan entradas, un aviso nuevo ofrece la siguiente. Un aviso que vence no quita su entrada de la pila (ADR-140).
- **Un toque, una acción (ADR-251 (a)):** un toque en «Deshacer» deshace una sola acción; un segundo toque rápido no deshace la siguiente. Para deshacer otra hay que esperar a que aparezca su aviso y tocarlo.
- **Un aviso a la vez (ADR-172):** hay un solo aviso y gana el más nuevo. Un fallo o un «copia conservada» reemplaza un aviso de deshacer (su entrada sigue en la pila, solo desaparece el ofrecimiento) y un ofrecimiento nuevo reemplaza un mensaje; los mensajes duran lo mismo que el de deshacer. Un deshacer descartado muestra solo «No se pudo deshacer: esas líneas cambiaron por fuera.», sin banner ni «Ver qué pasó», y después, en otro aviso, el siguiente ofrecimiento. El aviso va abajo al inicio, alineado con la pila del «+», junto a ella y no encima.
- **Vida de la pila:** vive en la capa de ViewModels y sobrevive a plegar y desplegar, a cambiar de pantalla y a los cambios de configuración. Se vacía al cambiar de archivo activo o al morir el proceso; guarda unas 20 entradas como máximo (se descarta la más antigua); un cambio externo no la vacía (ADR-141).

### 3.6 Dónde aplican
- En todas las pantallas de tareas ([05](05-views.md)), el ritual ([10](10-migration-ritual.md)) y, el tap en el círculo, en el widget ([12](12-widget.md)).
- En el ritual, el aviso "Deshacer" aparece tras migrar, cancelar y marcar como hecha; deshacer devuelve la tarea a la cola, que se vuelve a proyectar desde el archivo (ADR-149).

## 4. UI e interacción
- `TaskRow`, `SwipeBackground`, `EditSheet`, `UndoSnackbar` y `ContextMenu` ([01-design.md](01-design.md) §7).
- Animaciones y hápticos: [01-design.md](01-design.md) §8.
- Teclado y ratón: [16](16-dex-keyboard.md).

## 5. Datos y dependencias
- Ediciones: [03](03-markdown-format.md) §3.4, §3.8.1 y §3.11. Escritura y conflictos: [04](04-file-sync.md) §3.4–§3.5.
- Pantallas: [05](05-views.md). Widget: [12](12-widget.md).

## 6. Casos límite y manejo de errores [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
| Caso | Comportamiento esperado |
|---|---|
| La línea cambió por fuera | Se descarta y se avisa ([04](04-file-sync.md) §3.5). |
| Swipe soltado antes del umbral | Vuelve a su sitio; no se escribe nada. |
| Swipe en una dirección no listada | No se mueve ni se escribe nada (ADR-137). |
| Plegar o desplegar con un swipe en curso | El gesto se cancela sin escribir ([14](14-foldable-layout.md) §6, ADR-163). |
| Guardar la edición con texto vacío | No se permite. |
| Añadir hija a una subtarea | No se ofrece (un nivel máximo). |
| Fallo de escritura | La UI vuelve al estado anterior y se muestra el error. |
| Tarea `UNKNOWN` | Admite todos los gestos y la edición, como una pendiente, salvo «Convertir en nota» (ADR-240). |
| Convertir en nota la copia pendiente de una migrada | Deja de ser su copia: [03](03-markdown-format.md) §3.9.1 solo cuenta tareas. La original `[>]` queda como una migrada sin copia (en Pendientes no se ve de todos modos, [05](05-views.md) §3.1; ADR-264) y des-migrarla desde Migradas ya no borra la copia. Deshacer, o volver a convertirla con el mismo texto, recupera el vínculo. Es lo único que no se conserva (ADR-240). |
| Convertir con el texto vacío o que es solo un prefijo de tag | El botón está desactivado. |
| «Añadir subtarea» o «Añadir subnota» con el texto vacío o que es solo un prefijo de tag | Los dos botones están desactivados, como «Convertir» (ADR-257 (e)). |
| Texto sin confirmar en el campo «Tags», válido o no, al guardar o convertir | Se descarta sin aviso y no impide guardar (ADR-243). |
| La fila de tags no cabe | Se desplaza en horizontal; nunca salta de línea. |
| Archivo sin tags | No hay píldoras; se crean escribiendo. |
| Des-migrar con la copia modificada | Solo cambia la original; la copia se queda y se avisa. |
| Guardar o convertir con la línea cambiada por fuera | Se descarta con «Ver qué pasó» y lo escrito no se pierde: el panel sigue abierto sobre la entrada actual o, si ya no existe, «Ver qué pasó» lo muestra para copiarlo ([04](04-file-sync.md) §3.5, ADR-257 (c)). |

## 7. Criterios de aceptación
- [x] El tap en el círculo alterna `[ ]` ↔ `[x]`; sobre una migrada, cancelada o `UNKNOWN` la marca como hecha.
- [x] Completar o cancelar un padre aplica el mismo estado a sus hijos pendientes.
- [x] Des-migrar borra la copia si no se modificó.
- [x] El tap en la tarea o el texto abre la edición.
- [x] El swipe a la derecha migra (original y subtareas pendientes a `[>]`, copias bajo mañana); sobre una `[>]`, la devuelve a pendiente.
- [x] El swipe a la izquierda cancela; sobre una cancelada, la devuelve a pendiente.
- [x] La edición permite cambiar el texto y los tags, añadir una hija (un nivel) y borrar con un botón específico.
- [x] "Deshacer" aparece tras completar, migrar, cancelar o borrar, y revierte exactamente lo escrito.
- [x] Borrar elimina también los hijos. (Antes decía «no pide confirmación»; lo cambia ADR-241, abajo.)
- [x] Hay feedback háptico al marcar, al pasar el umbral del swipe y al migrar.
- [x] Soltar antes del umbral no escribe nada.

Panel de edición (ADR-239 a ADR-243, fase 5.1):
- [x] El panel muestra, en este orden, título, campo «Tags», fila de tags, acciones en dos columnas y pie con «Borrar» y «Guardar cambios»; no hay chips encima del campo ni lista vertical de sugerencias. (`EditSheetTest.aFirstLevelPendingTaskShowsTextTagsChildActionsAndBorrarInThatOrder` y `thereIsMoreSpaceOverTheFootThanBetweenAnyTwoOtherGroups`; `TagRowTest.theOldListAndTheChipsOverTheFieldAreGone`; revisión del Fold del plan 05.1-32, «esta bien y continua»)
- [x] La fila de tags es una sola línea con desplazamiento horizontal: asignados primero (sólidos, con «×»), después disponibles (atenuados, con «+»), cada uno con su color y texto legible. (`TagRowTest.theRowIsOneLineThatScrollsSidewaysAndIsNeverTaller`, `theAssignedTagsComeFirstAsTheyWereAssignedAndThenTheOthersOfTheFileEachOnce` y `theValuesTheUserChoseOnTheFold`; `ThemeTokensTest.whatIsWrittenOnAPillIsTheMoreReadableOfTheDarkAndTheLight`)
- [x] Tocar una «×» quita el tag y tocar un «+» lo asigna; la fila se reordena con animación. (`TagRowTest.tappingAnAssignedPillRemovesItAndItGoesToTheAvailableOnesIfTheFileHasIt`, `tappingAnAvailablePillAssignsItAndEmptiesTheField` y `aPillThatChangesSideMovesThere`)
- [x] Escribir filtra la fila; si nada coincide y el nombre es válido aparece «+ Crear «texto»»; espacio, Enter y «Listo» también lo crean; un nombre no válido no ofrece «+ Crear» y muestra el error de ADR-160 al intentar crearlo. (`TagRowTest.typingKeepsTheTagsThatStartWithItAssignedOrNotWhateverTheCapitals`, `whenNoTagStartsWithItAPillCreatesItAndAssignsItInCapitals`, `aSpaceStillCreatesATagWhenOthersMatch` y `aNameThatIsNotValidHasNoPillAtAll`; `ComposerTest.listoInTheTagFieldAddsWhatIsTypedAndHidesTheKeyboard`, `aHardwareEnterInTheTagFieldAddsWhatIsTypedOnceAndLeavesTheKeyboard` y `aTagWithAnAccentShowsTheInlineErrorNamingTheAllowedCharactersWhenItIsTriedAndBlocksNothing`)
- [x] Un texto que queda escrito en el campo «Tags» sin confirmar, válido o no, no se guarda como tag ni impide guardar o convertir (ADR-243). (`EditSheetTest.whatIsLeftTypedInTheTagFieldIsNotSavedNorConverted`; `ComposerTest.whatIsLeftTypedInTheTagFieldIsNotATagAndBlocksNothing`; `SheetsFlowTest.aSearchLeftInTheTagFieldIsWrittenNowhere`)
- [x] Una tarea pendiente ofrece «Convertir en nota» y una nota «Convertir en tarea»; una hecha, migrada, cancelada, `UNKNOWN` o mal formada no ofrece ninguna. (`EditSheetTest.onlyAPendingTaskOffersConvertirEnNota` y `aFirstLevelNoteAlsoOffersConvertirEnTareaBetweenTheChildActionsAndBorrar`; `EntryEditTest.onlyAPendingTaskConvertsToANote`)
- [x] Convertir una tarea en nota sin otros cambios solo quita el checkbox de su línea; hijas, tags, fecha y todas las demás líneas quedan byte a byte iguales. (`EntryEditTest.aPendingTaskBecomesANoteAndOnlyItsCheckboxGoes` y `convertTaskLeavesItsChildrenAndTheLinesAmongThem`; `RepositoryDiffTest.convertTaskToNoteChangesOnlyThatLine`; `TaskUseCasesTest.convertToNoteKeepsTheTasksDayAndItsExactTextBytes`)
- [x] Convertir con texto o tags sin guardar los escribe en la misma escritura; con texto vacío el botón está desactivado. (`SheetsFlowTest.anEditedTaskIsConvertedWithItsNewTextAndTagInOneWriteAndOneDeshacer` y `anEditedNoteIsConvertedWithItsNewTextAndTagInOneWriteAndOneDeshacer`; `EditSheetTest.convertirPassesTheTextAndTheTagsOfThePanel` y `convertirIsDisabledExactlyWhenGuardarCambiosIs`)
- [x] Tras convertir, en los dos sentidos, aparece «Deshacer», y un solo toque restaura la línea exacta de antes. (`SheetsFlowTest.convertirEnNotaTurnsThePendingTaskIntoANoteAndDeshacerRestoresTheBytes`; `TaskUseCasesTest.undoingAConversionThatAlsoChangedTheTextAndTheTagsRestoresTheLineInOneStep`; en el Fold, dos hashes iguales de la copia del diario tras convertir y deshacer (plan 05.1-14))
- [x] Una conversión cuya línea se leería de otra manera no escribe nada y el panel sigue abierto. (`EntryEditTest.aTaskThatWouldReadAsAnotherTaskIsNotConverted`; `SheetsFlowTest.aConversionThatWouldReadAsATaskWritesNothingAndKeepsTheSheetOpen`)
- [x] «Borrar» pide confirmación en un panel que nace del botón y dice cuántas hijas se borran; cancelar vuelve a la edición sin perder nada; confirmar borra y ofrece «Deshacer». (`SheetsFlowTest.borrarAsksAndSaysHowManyGoWithATaskAndTheyAreTheOnesThatGo`, `notDeletingWritesNothingAndLeavesThePanelAsItWasTyped` y `borrarRemovesTheEntryAndItsChildrenAndDeshacerRestoresTheBytes`; `MorphStackTest.theConfirmationIsTheButtonGrownAndGoesBackToIt`; revisión del Fold del plan 05.1-32)
- [x] La entrada mal formada sigue ofreciendo solo sus correcciones, con los botones nuevos. (`EditSheetTest.aMalformedEntryHasItsLineAndItsFixesAsButtonsAndNothingElse` y `theSheetOfAMalformedEntryOfTheFormatListHasTheSameButtons`)
- [x] Mantener pulsada una tarea pendiente abre un mini menú que nace de su tarjeta, con «Marcar como terminada», que hace lo mismo que el círculo, con su «Deshacer» (§3.4.4).
- [x] Las notas y las tareas en otro estado no abren menú; un swipe o un desplazamiento no lo abren.

Respuestas a la revisión (ADR-251):
- [x] Un toque en «Deshacer» deshace una sola acción; un segundo toque rápido no deshace la siguiente, y el «Deshacer» del aviso siguiente funciona una vez que ese aviso aparece (§3.5).
- [x] «Añadir subtarea» o «Añadir subnota» con cambios en el panel los escribe en la línea de la entrada, sin tocar ninguna otra, y abre el panel del hijo; sin cambios no escribe nada (§3.4.1).

Respuestas a la verificación (ADR-257):
- [x] «Corregir» de la lista de problemas corrige la línea que se tocó, aunque el archivo cambie entre que se dibujó la lista y el toque, o no escribe nada; nunca otra línea (§3.4). (`VerificationAnswersTest.corregirTappedBeforeTheListIsDrawnAgainFixesTheTappedLineAndOnlyIt` y `corregirOfALineThatWentMeanwhileWritesNothingEvenIfAnotherMalformedLineTookItsPlace`)
- [x] Al terminar una escritura se cierra solo el panel que la pidió; otro panel abierto después sigue abierto con lo escrito (§3.4). (`VerificationAnswersTest.aSaveThatEndsLeavesTheComposerOpenedMeanwhileOpenWithWhatIsTypedInIt`)
- [x] Un guardado, una conversión o una hija nueva que se descartan no pierden lo escrito: el panel sigue abierto sobre la entrada actual, o «Ver qué pasó» muestra lo escrito si ya no existe; nada se escribe sin volver a guardar (§3.4, [04](04-file-sync.md) §3.5). (`VerificationAnswersTest`, [04](04-file-sync.md) §7)
- [x] Con un texto que no se puede guardar, «Añadir subtarea» y «Añadir subnota» están desactivados, como «Convertir»; su guardado previo no ofrece «Deshacer» (§3.4.1, §3.5). (`VerificationAnswersTest.withATextThatCannotBeSavedTheChildButtonsAreDisabledLikeConvertir` y `theSaveOfAnadirSubtareaOffersNoDeshacer`)

## 8. Preguntas abiertas
- Ninguna por ahora.

### Resueltas
- **Guardado de «Añadir subtarea» o «Añadir subnota» (ADR-251 (c))** (2026-12-12, ADR-257 (e)): no ofrece «Deshacer», como cualquier otro guardado de la edición (§3.5); con un texto que no se puede guardar (vacío o solo un prefijo de tag), los dos botones quedan desactivados, como «Convertir» (§3.4.1).
- **El texto «Convertida en tarea», la regla de coincidencia y los valores visuales de ADR-242 (b) a (d)** (2026-12-09, revisión del Fold del plan 05.1-32): el usuario vio el panel tal como estaba construido y respondió «esta bien y continua»; quedan como se propusieron (ADR-242, Aprobada; [01](01-design.md) §7.2).

## 9. Estado
- **Estado:** Implementado. El panel de edición de la fase 5.1 (§3.4.1 a §3.4.3) lo revisó el usuario en el Fold el 2026-12-09 (plan 05.1-32); el menú de pulsación larga (§3.4.4, ADR-250 (c)) se implementó el 2026-12-12 y el usuario lo aprobó en el Fold ese día; las respuestas de ADR-251 (§3.4, §3.4.1 y §3.5), el 2026-12-12; las de ADR-257 (a), (b), (c) y (e) (§3.4, §3.4.1, §3.4.2 y §3.5), el 2026-12-12, que responden también las dos preguntas de §8 sobre «Añadir subtarea»; los cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe (una migrada `[>]` original ya no sale en Pendientes, y des-migrar se hace desde Migradas).
- **Última actualización:** 2026-12-15
