# 04 — Acceso al archivo y sincronización

## 1. Propósito
Garantizar que la app lea y escriba el archivo markdown del usuario sin perder ni corromper datos, aunque el mismo archivo se edite en el PC con nvim y llegue al teléfono por Syncthing, y que los cambios externos se vean en la app (y en el widget al abrirla).

## 2. Alcance
### Incluye
- Permiso de acceso total al almacenamiento, selección del archivo activo y **lista de archivos recientes**.
- Lectura del archivo.
- Escritura atómica (temporal oculto + rename) con verificación previa.
- Política de conflictos al escribir (según el tipo de acción).
- Detección de cambios externos con `FileObserver` (app abierta) y recarga al volver a primer plano.
- Actualización del widget.
- Aviso de archivos `.sync-conflict`.

### No incluye
- Formato y reglas de edición: [03-markdown-format.md](03-markdown-format.md).
- La sincronización en sí (la hace Syncthing).
- UI de configuración: [15-settings.md](15-settings.md).
- Servicio en segundo plano para detectar cambios con la app cerrada (descartado, ADR-062).

## 3. Comportamiento detallado

### 3.1 Permiso y selección del archivo (primer uso)
1. Al abrir la app por primera vez, se explica por qué hace falta acceso total al almacenamiento: para escribir de forma atómica con `rename` en la carpeta de Syncthing (ADR-008).
2. Se abre la pantalla del sistema para conceder "Acceso a todos los archivos" (`MANAGE_EXTERNAL_STORAGE`).
3. Con el permiso concedido, el usuario elige **un** archivo `.md`.
4. La ruta se guarda como archivo activo y se añade a la lista de **recientes** (ADR-073).
5. Si el permiso se revoca, la app muestra el error correspondiente con acceso para concederlo de nuevo.
- **Selección del archivo:** el primer uso y «Elegir otro» abren el selector de documentos del sistema. La URI devuelta se convierte en una ruta real (proveedor de almacenamiento externo); una URI que no se puede convertir se rechaza con un mensaje corto. Solo se acepta `.md`, sin distinguir mayúsculas; otro nombre recibe un mensaje corto. En ambos rechazos, y al cancelar el selector, se conserva el archivo actual (ADR-143). Un archivo llamado exactamente `.md` se acepta; un identificador `primary:` con el resto vacío se rechaza como «no es Markdown» y no como «no es una ruta local» (ADR-156). Un URI sin identificador de documento o sin autoridad se cuenta como «no local» y solo ambos nulos es cancelar. El selector ofrece sus tipos, pero la única compuerta posterior es el nombre `.md`: un proveedor que informa otro tipo para un `.md` real se acepta (ADR-176). Los identificadores de documento con un prefijo distinto de `primary` (como `home:`) se convierten como están, sin soporte de perfiles secundarios, y una ruta convertida que no existe se rechaza como «no local» sin cambiar el archivo activo, los recientes ni la pila de deshacer (ADR-180).
- **Primer uso y tarjetas de error (ADR-177):** en el primer uso, el paso 1 queda desactivado, no oculto, al conceder el acceso; no hay rótulos «Paso 1» y «Paso 2» ni pista bajo el paso 2. Sin permiso, la tarjeta solo tiene «Conceder acceso» (al volver de la pantalla del sistema se vuelve a comprobar solo); con el archivo no encontrado, «Elegir otro» más los recientes disponibles, cada uno en una fila de 48 dp con la ruta completa y elipsis en el medio, sin «Quitar» y sin más tope que los 5 recientes; con un error de lectura o escritura, solo «Reintentar». Una selección rechazada deja la tarjeta como está y muestra el mensaje abajo al inicio. El repositorio decide `NoPermission` en cada arranque o refresco, pero la copia de la UI se refresca al reanudar, así que un permiso concedido sin salir de primer plano se ve en la siguiente reanudación; elegir un archivo válido con el permiso revocado entretanto muestra la tarjeta de sin permiso, sin mensaje específico.

### 3.2 Archivos recientes
- La app recuerda los archivos usados recientemente para alternar rápido entre ellos ([15](15-settings.md); en la pantalla interior, [14](14-foldable-layout.md)). Es útil porque el usuario podría usar **un archivo por año**.
- Solo hay **un archivo activo** a la vez (ADR-021).
- Elegir otra vez la ruta del archivo activo solo hace algo si ese archivo no está cargado (no encontrado, solo lectura o fallo de lectura): se vacía la pila de deshacer y se vuelve a leer. Un archivo cargado cuenta como «ya activo» y no hace nada. La comparación de rutas es exacta, sin canonicalizar (ADR-157).
- Se guardan como máximo **5** recientes, ordenados por último uso: el más reciente primero, con el archivo activo arriba. Usar uno otra vez lo sube al primer lugar y un sexto quita el más antiguo (ADR-134).
- Un reciente que ya no existe se marca como no disponible, se queda en la lista y se puede quitar.
- En la configuración y en el panel de navegación cada reciente muestra el nombre del archivo; si dos o más de los recientes listados tienen el mismo nombre, cada uno muestra su carpeta antes del nombre, y más carpetas cuando una no basta. TalkBack y «Quitar» nombran la ruta completa (ADR-209).

### 3.3 Lectura
- Se leen los **bytes** y se pasan al parser ([03](03-markdown-format.md)), que permite reconstruir el archivo byte a byte.
- Se guarda una **huella** de la versión leída (hash del contenido) para detectar cambios.
- El parseo se hace **fuera del hilo principal**. Volumen de referencia: **~1.000 líneas** hoy, con margen para crecer (posible archivo por año). Objetivo: leer, parsear y mostrar un archivo de 10.000 líneas sin retraso perceptible (ADR-100); en concreto, leer, calcular la huella y parsear un archivo sintético de 10.000 líneas en **100 ms o menos** (mediana) en el Z Fold (ADR-133).
- Si el archivo no es UTF-8 válido: **solo lectura** con error ([03](03-markdown-format.md) §3.10). La app muestra el aviso permanente de solo lectura ([01](01-design.md) §9), la lista vacía y todos los controles de escritura desactivados (ADR-148).

### 3.4 Escritura
1. La acción produce una edición concreta: línea objetivo y su **contenido esperado**, o punto de inserción.
2. **Se relee el archivo** justo antes de escribir.
3. **Se verifica** según la política de conflictos (§3.5).
4. Se aplica la edición sobre el contenido **recién leído** y se escribe a un **temporal oculto en el mismo directorio** (§3.6).
5. **Rename** atómico del temporal sobre el original.
6. Se actualiza la huella y se notifica a la UI y al **widget**.

Las escrituras se **serializan** (una a la vez).

### 3.5 Política de conflictos (ADR-070)
Si el archivo cambió desde la última lectura:
- **Inserciones** (crear entrada, copia de migrar): se **reintentan** sobre el contenido nuevo, aplicando de nuevo el algoritmo de inserción ([03](03-markdown-format.md) §3.8).
- **Cambios sobre una línea concreta** (marcar, cancelar, migrar la original, editar, borrar, corregir): se buscan de nuevo en el contenido nuevo.
  - La búsqueda es por **contenido exacto dentro del mismo día** (la misma sección de un `DayHeading` válido; para el contenido sin fecha, la misma región): una coincidencia única se reintenta aunque su posición haya cambiado (ADR-124).
  - Si el día tiene líneas idénticas, se usa el **ordinal** del objetivo entre ellas; si cambió el número de idénticas, la acción se descarta (ADR-125).
  - Las acciones de **varias líneas** (completar o cancelar un padre con descendientes, borrar con descendientes, la parte de líneas de migrar y des-migrar, «Corregir todo») exigen que la línea objetivo, las líneas que toca y el bloque de descendientes del padre sigan idénticos; si alguna difiere, se descarta la acción entera sin escribir nada (ADR-126). En «Corregir todo» (ADR-210) cada línea que se iba a corregir debe encontrarse igual y sin ambigüedad; si no, no se escribe nada y «Ver qué pasó» explica lo ocurrido. Si las líneas se encuentran igual pero lo que las rodea cambió la corrección, «Ver qué pasó» lo dice con una frase propia debajo de las líneas (ADR-219, confirmado por el usuario el 2026-12-08).
  - Si la línea **sigue exactamente igual**, se reintenta.
  - Si **cambió o desapareció**, la acción **se descarta**, la UI se recarga y se **avisa** al usuario con un `Banner` que tiene la acción **"Ver qué pasó"**. Esa acción muestra qué se intentó hacer, la línea tal como estaba y cómo está ahora (o que ya no existe) (ADR-100).
- **Acciones compuestas** (migrar = cambiar la original + insertar la copia): se validan completas antes de escribir; si la parte de línea concreta falla, no se escribe ninguna parte. La parte de inserción de migrar se recalcula sobre el contenido nuevo (ADR-126).
- **Deshacer** es otra edición con su inverso registrado y sigue las mismas reglas (ADR-126).
- **«Ver qué pasó»** muestra los datos del repositorio tal cual: la acción intentada, la línea como estaba, la línea que está ahora en la misma posición de la misma región, o «Ya no existe». No hay búsqueda adicional (ADR-142).
- **Aviso de descarte (ADR-172):** el `Banner` «No se aplicó el cambio» no tiene cierre propio: cerrar el panel de «Ver qué pasó» solo cierra el panel, y el banner se queda hasta que lo reemplaza una escritura descartada más nueva o muere el proceso. El panel nombra la acción intentada con el texto que fija la UI-SPEC para cada tipo de acción, seguido de la línea objetivo tal cual. Un deshacer descartado no genera banner ni «Ver qué pasó»: solo su mensaje (06 §3.5).
- **Guardado descartado de un panel (ADR-257 (c)):** si se descarta un guardado de la edición, una conversión o una hija nueva (incluido el guardado previo de «Añadir subtarea» o «Añadir subnota»), lo escrito en el panel no se pierde:
  - **Si la entrada sigue existiendo**, el panel queda abierto con lo escrito, ahora sobre la entrada tal como está en el archivo, para volver a guardar. La entrada sigue existiendo cuando en su día (la misma región de §3.5) el archivo tiene las mismas líneas que tenía el panel salvo, como mucho, la de la entrada, y en esa línea sigue habiendo una tarea o una nota bien formada; para una hija nueva, la entrada es su padre, que además sigue siendo de primer nivel. Si cambió cualquier otra línea de ese día, la entrada cuenta como que ya no existe: así el panel nunca pasa a otra línea.
  - **Si ya no existe**, el panel se cierra como antes y «Ver qué pasó» muestra además lo que se escribió (los tags y el texto, como irían en la línea), en una sección «Lo que escribiste» (texto propuesto) que se puede seleccionar para copiar. Lo mismo si el panel ya se había cerrado cuando llegó el descarte.
  - **Aviso sobre el panel abierto (ADR-257 (c2)):** mientras el panel que quedó abierto por un descarte sigue abierto, el aviso «No se aplicó el cambio» (o «La nota cambió por fuera») se dibuja por encima del velo y del panel, arriba de la ventana, en el sitio de siempre de los avisos y sin tapar el campo de texto del panel: en una ventana baja, el panel termina debajo del aviso y se desplaza. TalkBack lo lee y lo alcanza, y su «Ver qué pasó» abre el panel de siempre por encima; «Atrás» cierra primero ese panel, que es el de encima, y el panel de la entrada sigue abierto con lo escrito. Cuando el panel de la entrada se cierra, el aviso vuelve a su sitio bajo el velo de cualquier otro panel, como antes.
  - En los dos casos el aviso «No se aplicó el cambio» y «Ver qué pasó» siguen como dicen los puntos anteriores, y **nada se escribe** hasta que el usuario vuelve a guardar. Ese segundo guardado es una escritura normal sobre el archivo actual: reescribe solo la línea de esa entrada, o inserta la hija bajo ella.

### 3.6 Archivo temporal y Syncthing (ADR-071)
- Nombre del temporal: **oculto**, en el mismo directorio del archivo: `.<nombre-del-archivo>.dotmark-tmp` (p. ej. `.bujo.md.dotmark-tmp`).
- El usuario añade al `.stignore` de su carpeta de Syncthing la regla:
  ```
  .*.dotmark-tmp
  ```
- La regla **solo se documenta** (en este spec y en el README del proyecto); la app no la muestra (ADR-097).
- Un temporal huérfano (si la app murió a mitad) se borra al arrancar la app y al cambiar de archivo activo, y solo el del archivo activo: `.<nombre-del-activo>.dotmark-tmp` en su directorio. Nunca se toca nada con otro nombre (ADR-135).

### 3.7 Detección de cambios externos (ADR-009, ADR-062)
- **Con la app abierta:** `FileObserver` sobre el archivo **y su directorio** (Syncthing reemplaza con rename). Ante un cambio: relectura, comparación de huella y re-parseo si cambió. Se actualizan la UI y el widget.
- Los eventos del observer que llegan en ráfaga se agrupan durante **250 ms** en una sola relectura; el valor se confirmó en el Z Fold (ADR-136).
- **Al abrir o volver a la app** (resume): relectura y comparación de huella; se actualizan la UI y **el widget**.
- **Con la app cerrada:** no se vigila. El widget muestra lo último conocido hasta que se abra la app o hasta que el propio widget, el tile o "Compartir" escriban (ADR-062).
- Las escrituras propias se reconocen por la huella y no disparan recargas innecesarias.
- La pantalla y el scroll se mantienen tras una recarga en lo posible.

### 3.8 Archivos `.sync-conflict` (ADR-072)
- Al leer (y en cada cambio del directorio con la app abierta), la app busca en el directorio archivos `*.sync-conflict-*` que correspondan al archivo activo.
- Si hay alguno, muestra un **aviso** con el nombre o nombres. La app **no** los abre, ni los fusiona, ni los borra.

## 4. UI e interacción
- Pantalla de primer uso y estados de error: [01-design.md](01-design.md) §9.
- Aviso de acción descartada por conflicto y aviso de `.sync-conflict`: avisos no bloqueantes de vidrio ([01](01-design.md)).

## 5. Datos y dependencias
- Depende de [03](03-markdown-format.md) y [02](02-architecture.md).
- La usan todas las features que leen o escriben: [05](05-views.md)–[13](13-notifications.md).
- Preferencias locales: archivo activo, recientes y ajustes de [15](15-settings.md). Nunca datos de tareas.

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Permiso no concedido o revocado | Pantalla de error con botón para concederlo. |
| Archivo activo borrado o movido | Error "archivo no encontrado" con opción de elegir otro o un reciente. |
| La línea objetivo cambió entre leer y escribir | Se descarta la acción, se recarga y se avisa con "Ver qué pasó" (§3.5). |
| Inserción con el archivo cambiado | Se reintenta sobre el contenido nuevo. |
| Syncthing reemplaza el archivo durante la escritura | El rename deja una versión completa; la siguiente detección recarga. |
| Fallo de disco o espacio | Sin rename; original intacto; error visible; el temporal se borra. |
| La app muere antes del rename | Original intacto; el temporal huérfano se limpia al arrancar. |
| Varias acciones rápidas | Serializadas, cada una con su verificación. |
| Escritura desde el widget, el tile o "Compartir" | Mismo pipeline. |
| Aparece un `.sync-conflict` | Aviso; nada más. |
| Archivo no UTF-8 | Solo lectura y error. |
| Se descarta un guardado, una conversión o una hija nueva de un panel | Lo escrito no se pierde: el panel queda abierto sobre la entrada actual o, si ya no existe, se cierra y «Ver qué pasó» muestra lo escrito para copiarlo (§3.5, ADR-257 (c)). |
| El archivo deja de poder leerse un momento con un panel abierto | Lo escrito en el panel se conserva: al volver el archivo, el panel sigue con su texto. No se escribe nada sin que el usuario guarde (ADR-251 (b)). |

## 7. Criterios de aceptación
- [x] La app pide acceso total al almacenamiento y explica por qué.
- [x] Se recuerda el archivo activo y una lista de recientes.
- [x] Toda escritura usa el temporal oculto `.<nombre>.dotmark-tmp` + rename.
- [x] La política de conflictos se aplica según el tipo de acción (§3.5); cuando se descarta, el aviso permite ver qué pasó.
- [ ] Un archivo de 10.000 líneas se abre y se muestra sin retraso perceptible.
- [x] Con la app abierta, un cambio externo se refleja sin intervención.
- [x] Al abrir o volver a la app, se recarga y se actualiza el widget. (`WidgetRefresherTest`; visto en el Fold el 2026-12-14, ADR-262)
- [x] Se avisa si existen `.sync-conflict` del archivo activo.
- [x] Un fallo de escritura nunca deja el original truncado o modificado.
- [x] El parseo no bloquea la UI.
- [x] Lo escrito en un panel se conserva si el archivo deja de poder leerse un momento y vuelve; el archivo no se toca sin guardar (ADR-251 (b)).
- [x] Un guardado, una conversión o una hija nueva que se descartan no pierden lo escrito: el panel sigue abierto sobre la entrada actual y un segundo guardado reescribe solo su línea; si la entrada ya no existe, «Ver qué pasó» muestra lo escrito para copiarlo; nada se escribe sin volver a guardar (§3.5, ADR-257 (c)). (`VerificationAnswersTest.aSaveDiscardedBecauseItsLineChangedOutsideKeepsThePanelOpenAndASecondSaveWritesOnlyThatLine`, `aConversionDiscardedBecauseItsLineChangedOutsideKeepsThePanelOpenAndASecondOneWritesOnlyThatLine`, `aNewChildDiscardedBecauseItsParentChangedOutsideKeepsItsPanelOpenAndASecondConfirmInsertsOnlyIt`, `aSaveOfAnEntryThatIsGoneClosesThePanelAndVerQuePasoShowsWhatWasTypedToCopy`, `anEntryWhoseDayChangedElsewhereTooCountsAsGoneSoThePanelNeverMovesToAnotherLine` y `aSaveDiscardedAfterItsPanelWasLeftShowsWhatWasTypedInVerQuePaso`; `StillThereTest`)
- [x] Mientras el panel que un descarte dejó abierto sigue abierto, el aviso del descarte se ve por encima del velo, arriba de la ventana y sin tapar el campo de texto; TalkBack lo lee y lo alcanza, «Ver qué pasó» se abre por encima y «Atrás» lo cierra primero (§3.5, ADR-257 (c2)). (`VerificationAnswersTest.theNoticeOfASaveKeptOpenIsOverTheScrimReadByTalkBackAndVerQuePasoOpensOverThePanel`, `onTheOuterScreenTheNoticeOverTheKeptPanelLeavesItsTextFieldClear`, `onTheInnerScreenTheNoticeOverTheKeptPanelLeavesItsTextFieldClear`, `theNoticeOfANewChildKeptOpenIsOverTheScrimToo` y `theNoticeOfANoteKeptOpenIsOverTheScrimWithItsOwnText`)

## 8. Preguntas abiertas
- **Huella justo antes del rename:** la huella se comprueba al releer (§3.4 paso 2) pero no se vuelve a comprobar justo antes del rename (OQ9). ¿Hace falta?
- **Límite de tamaño al leer:** el archivo se lee entero en memoria sin tope (OQ10). ¿Hace falta un límite?
- **Hija nueva cuyo padre cambió por fuera:** se descarta con «Ver qué pasó» en lugar de reintentarse bajo otra línea, aunque §3.5 dice que las inserciones se reintentan. ¿Es la lectura correcta? (Desde ADR-257 (c) lo escrito no se pierde: el panel de la hija sigue abierto sobre el padre actual, o «Ver qué pasó» muestra lo escrito.)
- **Cuándo sigue existiendo la entrada (ADR-257 (c)):** la regla de §3.5 (el día tiene las mismas líneas salvo, como mucho, la de la entrada, y esa línea sigue siendo una tarea o una nota bien formada; para una hija, el padre sigue siendo de primer nivel) es una lectura del agente, la más estricta, para que el panel nunca pase a otra línea. Un cambio por fuera en otra línea del mismo día cierra el panel aunque la entrada siga ahí. ¿Es la regla que quiere el usuario?

### Resueltas
- **Panel que sigue abierto tras un descarte** (ADR-257 (c2), 2026-12-12, por delegación del usuario): el aviso «No se aplicó el cambio» quedaba bajo el velo del panel y TalkBack no lo leía. Ahora, mientras ese panel sigue abierto, el aviso se ve y se alcanza por encima del velo, arriba de la ventana, y su «Ver qué pasó» sigue funcionando (§3.5).

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-14
