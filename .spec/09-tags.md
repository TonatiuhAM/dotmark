# 09 — Etiquetas (tags)

## 1. Propósito
Permitir separar tareas y notas por secciones o temas (p. ej. `PSICO`, `NAVIDAD`) mediante prefijos en el texto, filtrarlas con expresiones booleanas y agruparlas cuando haga falta. Desde la fase 06.1 el filtro de una lista tiene además una parte por **día**, que se combina con la de tags (§3.3.1; ADR-264).

## 2. Alcance
### Incluye
- Sintaxis en el archivo: uno o varios `$NOMBRE: ` al inicio del texto ([03](03-markdown-format.md) §3.7).
- Mostrar los tags en **MAYÚSCULAS** como chips de color.
- **Filtro booleano** por tags en todas las pantallas de entradas (ADR-058), y **filtro por día** que se combina con él (§3.3.1; D-05, ADR-264).
- **Modo "agrupar por tag"**, que se activa a mano (ADR-058).
- Tags al crear y editar ([07](07-create-entries.md)).
- Lista de tags en el panel izquierdo de la pantalla interior ([14](14-foldable-layout.md)).

### No incluye
- Tags estilo Obsidian (`#tag`) ni metadatos en línea.
- `==SECCION==` como agrupador (ADR-013).
- Gestión masiva de tags (renombrar o borrar en todo el archivo).
- Recordar el filtro (de tags ni de día) al cerrar la app.

## 3. Comportamiento detallado y flujos de usuario
### 3.1 Sintaxis (resumen de [03](03-markdown-format.md) §3.7)
- `- [ ] $PSICO: Tarea 1 de psico`; `- $NAVIDAD: Posibles regalos son...`; `- [ ] $CASA: $URGENTE: Pagar luz`.
- Espacio obligatorio tras `:`. Al leer no se distinguen mayúsculas; se muestran y escriben en MAYÚSCULAS.
- Los tags efectivos de una hija son los suyos **unidos** a los de su padre (ADR-085, [03](03-markdown-format.md) §3.7).

### 3.2 Origen de los tags
- La lista de tags disponibles se **extrae de las entradas del archivo** (no se guarda en otro sitio). Un tag que ya no está en ninguna entrada **desaparece** de la lista y de cualquier filtro activo. Solo cuentan las entradas `Task` y `Note`: un tag que solo está en una entrada con formato incorrecto o sin fecha no se lista (ADR-158).

### 3.3 Filtro booleano [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
El filtro de una lista tiene **dos partes que se combinan** (D-05): los **tags** (los puntos 2 a 4 y lo que sigue, sin cambios) y el **día** (§3.3.1). Una entrada se ve si cumple las dos.
1. El usuario pulsa **filtrar** en el riel ([14](14-foldable-layout.md)).
2. Construye la condición (ADR-092): elige tags **incluidos**, que se combinan con **Y** (todos) u **O** (alguno), y tags **excluidos** (**NO**). Sin paréntesis ni anidación.
3. La pantalla muestra solo las entradas (con tags propios o heredados) que cumplen la condición. Cada fila se evalúa con sus tags efectivos (propios más los del padre); un hijo que cumple cuyo padre no cumple trae a su padre como fila de contexto, igual que en [05](05-views.md) §3.1 (ADR-146). Las filas de contexto no se evalúan contra el filtro: se conservan solo cuando un descendiente conservado las necesita. Esto rige también en Notas, donde una nota hija que cumple trae a su padre como fila de contexto (ADR-158).
4. La lista de tags disponibles en la hoja del filtro (y las sugerencias al crear) se ordena alfabéticamente por el nombre en MAYÚSCULAS, con comparación independiente del idioma del dispositivo (`Locale.ROOT`) (ADR-151).
5. El filtro activo (de tags, de día o de los dos) se ve claramente y se puede quitar.
6. El filtro (la parte de tags y la de día) aplica **solo a la pantalla actual** (cada pantalla tiene el suyo) y **no se recuerda** al cerrar la app (ADR-092; D-16 para el día).

- **Fila del filtro y «Quitar filtro» (ADR-174, ADR-264):** los segmentos se rotulan «Y (todos)» y «O (alguno)». La fila de chips se ve cuando hay tags **o día** en el filtro. Si hay día, **su chip va el primero**, antes de los tags (D-17), y no lleva «Y» ni «O» entre él y los tags: los dos simplemente se combinan. Después van los tags incluidos en el orden del conjunto del filtro (el de la lista de tags disponibles cuando se aplica desde la hoja), con «Y» u «O» a secas entre ellos, después los NO y al final «Quitar filtro». Tocar un chip lo quita (el del día quita solo el día). «Quitar filtro» limpia el día **y** los tags y deja el modo agrupar como está (D-17).
- **Archivo sin tags (ADR-174):** la hoja muestra sus rótulos, las áreas Incluir y Excluir vacías, sin texto, y el interruptor.
- **Tocar un tag en el panel izquierdo de la pantalla interior ([14](14-foldable-layout.md) §3.4):**
  - Reemplaza la **parte de tags** del filtro de la pantalla mostrada en el panel derecho por «incluye ese tag» (se descartan las exclusiones y la combinación Y/O; el modo agrupar no cambia); tocar el único tag incluido quita solo los tags (ADR-185, ADR-186). **El filtro por día de esa lista se conserva** (D-21).
  - Desde el ritual o la configuración abre Pendientes filtrado por ese tag (ADR-187); el filtro por día de Pendientes, si lo hay, se conserva (D-21, lectura 9 de ADR-264).
  - La vista de un día tiene un solo filtro compartido por todos los días (ADR-198).
  - Un tag puesto desde el panel que desaparece del archivo devuelve a Pendientes sin filtro **de tags** (el filtro por día se conserva); cualquier otro filtro sigue la poda de §6 (ADR-199, ADR-264).

### 3.3.1 Filtro por día [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
Pedido por el usuario el 2026-12-15. Las reglas con una marca D-nn son decisiones suyas; las marcadas R, P o «lectura» son lecturas o propuestas del agente que ADR-264 distingue de ellas y que el usuario aprobó con el texto completo el 2026-12-15 (no comentó ninguna por separado); las marcadas Q son respuestas suyas a preguntas del contrato de diseño. Nada de lo que sigue escribe en el archivo.
- **Qué es (D-04, D-05).** El filtro por día ofrece tres accesos, «Hoy», «Ayer» y «Últimos 7 días», y un calendario para elegir un día o un rango («Otro día o rango»). Se combina con el filtro de tags (D-05): el de tags no cambia, y el del día es un valor aparte.
- **Accesos (R-2, R-3, P-3, P-15).** «Últimos 7 días» es hoy y los seis días anteriores, sin días futuros. Los tres significan siempre la fecha actual: pasada la medianoche, «Hoy» es el día nuevo, y su chip conserva su texto. Los accesos y una elección del calendario son **excluyentes**: el filtro tiene un solo valor de día, y lo último que se elige sustituye a lo anterior. Tocar el acceso elegido quita el día.
- **Cómo se juzga un día (R-1).** Cada fila se evalúa por su fecha en el archivo; los hijos y las filas de contexto siguen el día de su padre, así que el filtro por día nunca los separa. Los tags conservan su regla por fila con padres de contexto (ADR-146).
- **Calendario (D-15).** El primer toque elige ese día; un segundo toque en otro día completa el rango; un tercero empieza de nuevo. Se puede tocar **cualquier día** (en «Fechas», en cambio, solo los resaltados, [14](14-foldable-layout.md) §3.4; C-2). Reglas (lectura 6 de ADR-264): si el segundo día es anterior al primero, el rango se da la vuelta; tocar dos veces el mismo día deja ese solo día y el siguiente toque empieza otra elección; al abrir de nuevo el filtro con un día ya aplicado no hay ningún toque pendiente; un rango puede incluir días futuros, y solo «Últimos 7 días» los excluye. Dos ayudas bajo el calendario: «Toca un día; toca otro para elegir un rango.» y «Toca otro día para completar el rango.» (P-7).
- **Días resaltados y meses (Q-3, P-6).** Se resaltan los días con **cualquier entrada** del archivo (`daysWithEntries`, como «Fechas», no los de la lista que se filtra; respuesta del usuario del 2026-12-15). El calendario avanza mes a mes, también por meses sin entradas, desde el mes más antiguo con entradas hasta el más nuevo entre el último mes con entradas y el mes de hoy, y siempre alcanza el mes de hoy y el del rango elegido (lectura al planificar); se abre en el mes del final del rango o, sin día, en el de hoy.
- **Quitar el día (Q-4).** Un botón «Quitar día», al final de la línea del rótulo «Día» y solo con un día elegido, lo quita sin salir del filtro (la fila de chips queda detrás de la cortina de la hoja).
- **Orden con «Terminadas recientes» (D-19).** Con un filtro por día, el bloque filtra primero por día y después toma las N más nuevas del ajuste; con día y tags a la vez, día, N y después tags (lectura 10); con solo tags sigue como hoy: toma N y luego filtra.
- **Notas de hoy (D-18).** En Pendientes, el bloque «Notas de hoy» se ve solo cuando los días elegidos incluyen hoy; las notas de otros días nunca se ven ahí. La excepción es la nota con algo pendiente debajo, que se queda en el bloque de pendientes sea de qué día sea y se filtra por el día de sus hijos ([05](05-views.md) §3.1; R-7, R-1).
- **Alcance (D-16).** Cada pantalla tiene el suyo y no se recuerda al cerrar la app (ADR-092); se conserva al plegar y desplegar el teléfono. El widget no sigue el filtro por día ([12](12-widget.md)).
- **Día abierto (D-20).** «Fechas» y el filtro por día son dos cosas: «Fechas» abre el día entero (vista de un día, ADR-181) y el filtro por día solo recorta la lista mostrada. Con una vista de un día abierta, el filtro ofrece **solo tags**: no muestra la parte del día y esa vista nunca guarda un filtro por día.
- **Con «agrupar por tag» (D-14, lectura 12).** No hay encabezados de día y la fecha vuelve bajo cada entrada; el filtro por día sigue recortando la lista y su chip se sigue viendo.
- **Dónde se elige.** En la hoja del filtro de la pantalla exterior y en «Filtros» de la barra lateral de la pantalla interior ([17](17-navigation.md) §3.3), con las mismas opciones ([01](01-design.md) §7): el bloque «Día» es el primero, encima de «Incluir» (P-2). La hoja aplica con «Aplicar filtro»; la barra lateral aplica cada elección al momento (ADR-224).
- **Chip del día (D-17; lectura 7 de ADR-264).** El texto de un acceso es el del acceso («Hoy», «Ayer», «Últimos 7 días»); el de un día del calendario es su fecha («13.Dic.Dom», aunque sea hoy), y el de un rango, «08.Dic.Mar – 12.Dic.Sab», con ` · AAAA` en cada lado solo si no es el año actual (ADR-147). Es un chip neutro, sin mayúsculas y sin «×» (P-9).
- **TalkBack (P-13).** El chip se lee «Filtro por día: Hoy», «Filtro por día: 13.Dic.Dom» o «Filtro por días: de 08.Dic.Mar a 12.Dic.Sab», con la acción «Quitar»; cada celda del calendario, su fecha seguida de «hoy», «con entradas» y «seleccionado», «inicio del rango», «fin del rango» o «dentro del rango».

### 3.4 Agrupar por tag
- Modo que se **activa a mano** (no es la vista por defecto).
- Con el modo activo, la lista se divide en secciones por tag, con un grupo "sin tag". Una entrada con varios tags (propios o heredados) **aparece en cada uno de sus grupos** (ADR-092). Cada fila se evalúa con sus tags efectivos y un hijo cuyo padre no pertenece al grupo trae a su padre como fila de contexto (ADR-146).
- Las secciones se ordenan alfabéticamente por el nombre del tag en MAYÚSCULAS (`Locale.ROOT`) y el grupo "sin tag" va siempre al final (ADR-151).
- La única forma de salir del modo agrupar es el interruptor «Agrupar por tag» de la hoja del filtro; el punto del riel y la fila de chips se refieren solo al filtro (ADR-174).
- Con el modo activo no hay encabezados de día en ninguna lista y la fecha vuelve bajo cada entrada; el filtro por día sigue aplicándose (D-14; [05](05-views.md) §3.5).

### 3.5 Colores
- A cada tag se le **asigna automáticamente** un color de los acentos de **Catppuccin Mocha**. Los colores **se pueden repetir** si hay más tags que colores (ADR-058; detalle en [01](01-design.md) §4).
- La asignación es **estable**: el color se **deriva del nombre** (hash del nombre en mayúsculas → índice en la lista de acentos), así que el mismo tag tiene siempre el mismo color, en cualquier dispositivo y sesión (ADR-092).
- En el panel de crear y editar, los tags son **píldoras rellenas con ese mismo color** ([06](06-task-actions.md) §3.4.1, ADR-239). Los chips de las filas y del filtro no cambian.
- En ese panel un tag solo se añade tocando una píldora o con espacio, Enter o el «Listo» del teclado; lo que quede escrito sin confirmar no es un tag (ADR-243).

## 4. UI e interacción
- `TagChip`, `TagFilterSheet`, `SectionHeader` y el botón filtrar del `ActionRail` ([01-design.md](01-design.md) §7). Para el filtro por día (ADR-264): `DayFilterBlock`, `DayChoiceChip`, `DayRangeCalendar` y el chip neutro del día en la fila de chips.
- Estado "vacío por filtro" ([01-design.md](01-design.md) §9).

## 5. Datos y dependencias
- Parseo: [03](03-markdown-format.md). Pantallas: [05](05-views.md) y [08](08-notes.md). Creación: [07](07-create-entries.md).

## 6. Casos límite y manejo de errores [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
| Caso | Comportamiento esperado |
|---|---|
| `$` en medio del texto | No es tag. |
| `$PSICO:texto` sin espacio | No es tag. |
| `$psico: ` y `$PSICO: ` | Mismo tag, mostrado `PSICO`. |
| Tag filtrado que desaparece | Se quita del filtro; el filtro por día no cambia. |
| Día elegido sin entradas en la lista | Estado vacío por filtro («Ninguna entrada cumple el filtro» con «Quitar filtro», [01](01-design.md) §9); la lista nunca muestra un encabezado de día vacío. |
| Rango elegido de atrás hacia adelante | Se da la vuelta: del día más antiguo al más nuevo. |
| Pasa la medianoche con «Hoy», «Ayer» o «Últimos 7 días» elegido | El acceso sigue la fecha nueva y su chip no cambia de texto. |
| Hija bajo un padre con tags | Sus tags efectivos son los suyos más los del padre, al filtrar y al agrupar (ADR-085). |

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- [x] Reconoce uno o varios `$NOMBRE: ` al inicio, con espacio obligatorio.
- [x] Los tags se muestran en MAYÚSCULAS como chips de color.
- [x] Filtro con incluidos (Y u O) y excluidos (NO), disponible en todas las pantallas de entradas y aplicado solo a la pantalla actual.
- [x] El filtro no se recuerda al cerrar la app.
- [x] El modo agrupar se activa a mano.
- [x] Los tags se extraen del archivo; los que desaparecen salen del filtro.
- [x] Colores de Catppuccin Mocha derivados del nombre del tag (siempre el mismo).
- [x] En el modo agrupar, una entrada con varios tags aparece en todos sus grupos.
- [x] El filtro por día ofrece «Hoy», «Ayer», «Últimos 7 días» (hoy y los seis días anteriores, sin futuros) y un calendario para un día o un rango, y se combina con el filtro de tags sin cambiar el de tags (D-04, D-05, R-2; fase 06.1).
- [x] En el calendario, el primer toque elige un día, el segundo completa el rango (dándole la vuelta si es anterior), el tercero empieza de nuevo; se puede tocar cualquier día y los días con entradas se resaltan (D-15, Q-3; fase 06.1).
- [x] El chip del día va el primero en la fila de chips, tocarlo quita solo el día y «Quitar filtro» quita el día y los tags; con solo un día activo la fila se ve (D-17; fase 06.1).
- [x] Cada pantalla tiene su filtro por día, no se recuerda al cerrar la app, y tocar un tag de la barra lateral conserva el día de esa lista (D-16, D-21; fase 06.1). (FilterUiTest.aDayOnTerminadasDoesNotReachNotasAndIsThereOnReturn y aNewViewModelStartsWithNoDayAndNothingWasStored; ProcessDeathTest.theDayThatWasAppliedIsGoneAfterTheProcessEndsAndNothingIsStored; LeftPanelSelectionTest.aTagTapOnAListWithADayKeepsTheDayAndReplacesOnlyTheTags, theSecondTapOnTheOnlyTagRemovesOnlyTheTagsAndTheDayStays y las de «Ritual» y «Configuración»; DayFilterUiTest.aTapOnATagChipOfTheTagsBlockKeepsTheDayOfTheListAndTheSecondTapTakesOutOnlyTheTags)
- [x] La vista de un día abierta desde «Fechas» ofrece solo tags y nunca guarda un filtro por día (D-20; fase 06.1). (DayViewTest.onOnePaneTheFilterOfADayHasNoDayPartAndItsTagsStillWork, onTwoPanesTheSidebarFilterOfADayHasNoDayPartAndTheListHasItBackWithItsDay y aDayGivenToTheViewModelWhileADayIsOpenIsNeverKeptAndTheDayShowsAllItsEntries)
- [x] Con un filtro por día, «Notas de hoy» solo se ve si los días elegidos incluyen hoy y «Terminadas recientes» filtra por día antes de tomar las N (D-18, D-19; fase 06.1).
- [x] El filtro por día no escribe nada en el archivo y las pruebas de integridad del archivo siguen en verde (criterio 6 de la fase 06.1). (NavIntegrityTest.onePaneNoDayFilterChoiceOnAnyListChangesAByteOfTheJournal y twoPanesTheSidebarsDayFilterTheTagsAndBothCalendarsChangeNoByteAndGiveThePopoversResult, theNightPassingUnderADayFilterWritesNothing, underADayFilterACircleTapOnTheFirstRowOfASectionChangesOnlyThatTasksLine y underADayFilterARightSwipeChangesOnlyTheLinesThatMigratingChangesToday; `core/` sin cambios)

## 8. Preguntas abiertas [cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16]
- Ninguna abierta de los cambios de la fase 06.1: el usuario aprobó el texto completo el 2026-12-15 (ADR-264).

### Resueltas
- **Lecturas y propuestas del filtro por día** (2026-12-15, ADR-264): el usuario las aprobó «con el texto completo»; no comentó ninguna por separado, y ningún valor por defecto cambió. Son: las reglas del calendario (lectura 6); el texto de los chips; los meses del calendario; la fila «Otro día o rango», sus ayudas y su aspecto; que «Hoy» y los accesos sigan la fecha tras la medianoche; que el día se conserve al tocar un tag desde el ritual o la configuración; que se pueda tocar cualquier día en este calendario (C-2).
- **Filtro por día** (2026-12-15, ADR-264): se combina con el de tags («Se combinan los filtros»); los accesos son los que sugirió el agente («Los que sugieres»); el calendario resalta los días con cualquier entrada; el botón «Quitar día» existe.

## 9. Estado
- **Estado:** Implementado; los cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16 (§3.3.1, el filtro por día), con sus nombres de código y lo visto en el Fold en ADR-265. El usuario lo vio en el Fold el 2026-12-16 con una respuesta general («Asi esta bien») y no comentó ningún valor por separado; los textos con año y un rango de dos años a letra grande no los vio en el teléfono, y los cubren las pruebas. Los criterios de §7 están todos marcados
- **Última actualización:** 2026-12-16
