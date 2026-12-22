# Registro de decisiones (ADR)

Formato corto: **Decisión**, **Alternativas descartadas**, **Motivo**. Origen: respuestas ya resueltas en `dotmark-idea-spec.md` (2026-12-01). Las decisiones nuevas se añaden al final con número correlativo y fecha.

---

### ADR-001 — App nativa en Kotlin + Jetpack Compose
- **Decisión:** Kotlin con Jetpack Compose para la UI.
- **Descartadas:** Flutter, React Native, Capacitor.
- **Motivo:** los widgets de Android son nativos (RemoteViews); con otro framework habría que escribirlos aparte en Kotlin y mantener dos stacks. Además, Kotlin y Compose tienen mucha documentación, lo que da mejores resultados al programar con IA.

### ADR-002 — Widgets con Jetpack Glance
- **Decisión:** Jetpack Glance.
- **Descartadas:** RemoteViews a mano.
- **Motivo:** permite widgets interactivos (marcar una tarea sin abrir la app) con sintaxis parecida a Compose.

### ADR-003 — Adaptación al plegable con Jetpack WindowManager
- **Decisión:** `WindowSizeClass` y postura del dispositivo vía WindowManager.
- **Motivo:** es la API estándar para detectar pantalla exterior/interior y adaptar el layout.

### ADR-004 — Android 12 (API 31) como versión mínima
- **Decisión:** minSdk 31.
- **Descartadas:** versiones anteriores con blur simulado.
- **Motivo:** el blur nativo (`RenderEffect`/`Modifier.blur`) requiere Android 12+.

### ADR-005 — Solo Android, target Galaxy Z Fold
- **Decisión:** solo Android, optimizado para el Galaxy Z Fold (pantalla exterior e interior).
- **Descartadas:** iOS, web, escritorio.
- **Motivo:** dispositivo del usuario; foco en el formato plegable tipo pasaporte.

### ADR-006 — Sin backend ni cuentas: el archivo es la única fuente de datos
- **Decisión:** no hay base de datos de tareas, servidor ni login. La app lee y escribe solo el `.md`.
- **Motivo:** el archivo se edita también en el PC con nvim y se sincroniza con Syncthing.

### ADR-007 — Sin relación con mdroid
- **Decisión:** dotmark no comparte parser ni librería con mdroid.
- **Descartadas:** librería común de parser en Kotlin.
- **Motivo:** mdroid es otra app (edición de markdown al estilo nvim) con otro propósito.

### ADR-008 — Acceso total al almacenamiento (no SAF)
- **Decisión:** pedir acceso total al almacenamiento (`MANAGE_EXTERNAL_STORAGE`).
- **Descartadas:** Storage Access Framework (permisos limitados).
- **Motivo:** permite escritura atómica con archivo temporal + `rename` en el mismo directorio, que SAF no garantiza.

### ADR-009 — Detección de cambios: FileObserver y recarga al volver a la app
- **Modificada por ADR-062** (sin vigilancia con la app cerrada).
- **Decisión:** usar ambos mecanismos.
- **Descartadas:** solo uno de ellos.
- **Motivo:** los cambios externos deben reflejarse lo antes posible, también en el widget, casi en tiempo real.

### ADR-010 — Edición por línea; nunca regenerar el archivo
- **Decisión:** el archivo es una lista de líneas. Solo se modifican o insertan las líneas de la acción; todo lo demás se copia byte a byte.
- **Descartadas:** serializar el archivo desde un modelo de datos.
- **Motivo:** regenerar borra o altera lo que no es tarea (`==resaltados==`, notas, emojis, tabs, espacios iniciales/finales) y provoca conflictos con nvim y archivos `.sync-conflict` de Syncthing.

### ADR-011 — Escritura atómica con verificación previa
- **Decisión:** toda escritura va a un temporal + rename. Antes de escribir se relee el archivo y se verifica que la línea objetivo no cambió.
- **Motivo:** evitar pérdida de datos y archivos a medio escribir mientras Syncthing sincroniza.
- **Nota:** queda abierto qué hacer si cambió ("no escribir" o "reintentar"); ver [04-file-sync.md](04-file-sync.md).

### ADR-012 — Estados estilo bullet journal
- **Ampliada por ADR-030** (`[/]` = cancelada; desconocidos con icono genérico).
- **Decisión:** `[ ]` pendiente, `[x]` hecha, `[>]` migrada, `[-]` cancelada.
- **Motivo:** coinciden con el BuJo que el usuario ya lleva en el archivo.

### ADR-013 — Tags `$TAG:` en lugar de `==SECCION==`
- **Decisión:** las etiquetas se escriben como prefijo del texto (`- [ ] $PSICO: …`, `- $NAVIDAD: …`). Las líneas `==SECCION==` ya no se muestran ni se usan como agrupador (pero se preservan en el archivo).
- **Descartadas:** usar `==SECCION==` como agrupador; tags `#tag` estilo Obsidian.
- **Motivo:** decisión del usuario; un prefijo simple es fácil de escribir en nvim y de parsear.

### ADR-014 — Sin fechas ni metadatos en línea (por ahora)
- **Decisión:** no se implementan fechas tipo `📅 2026-12-01` en la línea.
- **Motivo:** no hace falta por ahora; se puede reconsiderar en el futuro.

### ADR-015 — Formato de fechas: `# AAAA` y `## DD.Mmm.Ddd`, sin acentos
- **Decisión:** días `Lun Mar Mie Jue Vie Sab Dom`; meses `Ene Feb Mar Abr May Jun Jul Ago Sep Oct Nov Dic`; fechas más recientes arriba.
- **Descartadas:** abreviaturas con acentos (`Mié`, `Sáb`).
- **Motivo:** escritura más simple.

### ADR-016 — Sin indentación con espacio inicial ambiguo
- **Reemplazada por ADR-031.**
- **Decisión:** no aceptar tareas con un espacio inicial (` - [ ]`) como tareas normales.
- **Motivo:** el parser debe distinguir sin errores entre tareas, subtareas y notas.
- **Nota:** convive de forma ambigua con "espacios/tabs opcionales = subtarea"; ver preguntas abiertas en [03](03-markdown-format.md).

### ADR-017 — Solo se crean entradas con fecha de hoy
- **Decisión:** las tareas y notas nuevas siempre se insertan bajo el heading de hoy.
- **Descartadas:** selector de fecha al crear.
- **Motivo:** para llevar algo a otro día se usa migrar (forward).

### ADR-018 — Migrar copia la tarea a hoy
- **Reemplazada por ADR-041** (migrar al siguiente día).
- **Decisión:** al migrar, la original pasa a `[>]` y se inserta una copia `[ ]` bajo el heading de hoy.
- **Motivo:** así funciona el BuJo físico.

### ADR-019 — Swipe derecha = migrar, swipe izquierda = cancelar
- **Decisión:** como en el título.
- **Motivo:** preferencia del usuario.

### ADR-020 — Ritual de migración sugerido, no obligatorio
- **Decisión:** se sugiere cada mañana (notificación); el usuario puede ignorarlo.

### ADR-021 — Un solo archivo activo, intercambiable
- **Decisión:** una vista por archivo; un archivo activo a la vez; el cambio de archivo está en configuración.
- **Descartadas:** vista combinada de varios archivos.
- **Motivo:** el usuario lleva todo en un solo archivo.

### ADR-022 — Frosted glass inspirado en Liquid Glass
- **Decisión:** lenguaje y comportamiento de Liquid Glass (Apple), pero con vidrio esmerilado (blur). En widgets no hay blur real, solo fondo translúcido.
- **Motivo:** preferencia estética; Glance/RemoteViews no admite blur.

### ADR-023 — Catppuccin Mocha, temas claro y oscuro, tipografía del sistema
- **Decisión:** temas claro y oscuro con acentos de la paleta Catppuccin Mocha; fuente del sistema.
- **Descartadas:** fuente propia.

### ADR-024 — Riel de acciones a la derecha, sin barra inferior
- **Ampliada por ADR-050 y ADR-065** (botón de pantallas; el riel se oculta al hacer scroll).
- **Decisión:** "+" separado; debajo o junto a él, un riel con filtrar y configuración. Abajo a la derecha, en la zona del pulgar (estilo Surface Duo). Configurable para zurdos. Cambiar de archivo va en configuración.
- **Descartadas:** barra inferior de navegación.
- **Motivo:** no perder espacio vertical en la pantalla exterior estrecha.

### ADR-025 — Continuidad al plegar/desplegar; sin modo tabletop
- **Decisión:** mantener posición y selección al abrir o cerrar. No hay modo tabletop.
- **Motivo:** experiencia seamless; el dispositivo no soporta tabletop.

### ADR-026 — Soporte completo para Samsung DeX
- **Decisión:** la app debe funcionar completa en DeX (ventanas redimensionables, teclado y ratón).

### ADR-027 — Desarrollo spec-driven con fixture real
- **Decisión:** la spec se completa antes del código. Repositorio en GitHub (ya asignado). Los tests usan una copia del archivo real que entrega el usuario antes de usar el verdadero.

### ADR-028 — Specs en `.spec/` como fuente de verdad (2026-12-01)
- **Decisión:** `dotmark-idea-spec.md` se divide en specs autocontenidos en `.spec/`, que pasan a ser la fuente de verdad; el original queda como referencia histórica. Reglas de agentes en `CLAUDE.md`, y `AGENTS.md` remite a él.
- **Motivo:** cada sección se puede implementar leyendo solo su spec y los specs base.

---

## Ronda de respuestas del 2026-12-01 (`../PREGUNTAS.md`)
Las decisiones marcadas como **(agente)** las tomó el agente porque el usuario respondió "tu criterio" o equivalente; se pueden revisar.

### ADR-029 — Agendar queda fuera de alcance
- **Decisión:** no existe la acción ni el estado "agendada". Se mantienen migrar, cancelar y hecha.
- **Motivo:** no hace falta por ahora; quizá se añadan más opciones en el futuro.

### ADR-030 — `[/]` = cancelada; los estados desconocidos se muestran con icono genérico
- **Modificada por ADR-081** (las `UNKNOWN` sí admiten acciones).
- **Decisión:** `[-]` y `[/]` son canceladas (la app escribe `-`). Cualquier otro carácter (incluido `[X]`) es `UNKNOWN`: icono genérico y sin acciones de estado.
- **Descartadas:** ignorarlos; tratar `[X]` como hecha.

### ADR-031 — Indentación: un tab o N espacios por nivel; las mal indentadas se muestran con aviso
- **Decisión:** se aceptan ambos tipos de unidad. Una línea con indentación no válida se muestra con aviso de "formato incorrecto" y una acción para corregirla.
- **Reemplaza:** ADR-016.

### ADR-032 — Tags: varios por línea, espacio obligatorio, mayúsculas y herencia
- **Decisión:** `$A: $B: texto`; espacio obligatorio tras `:`; sin distinguir mayúsculas al leer; se muestran y escriben en MAYÚSCULAS; las hijas sin tags heredan los del padre.

### ADR-033 — Headings: dos dígitos y día de la semana validado
- **Decisión:** `DD` siempre con dos dígitos; un día de la semana que no corresponde a la fecha invalida el heading. Los headings inválidos se muestran con aviso y corrección (con confirmación).

### ADR-034 — Entradas sin heading válido
- **Decisión:** las entradas bajo un heading mal formado pertenecen al último heading válido de arriba; sin ninguno, no se muestran.

### ADR-035 — Líneas de tarea incompletas
- **Decisión:** `- [ ]` sin texto y `- [ ]texto` son tareas y se pueden editar.

### ADR-036 — Jerarquía también para notas
- **Decisión:** las notas indentadas son hijas de la tarea o nota anterior con menor indentación, y se muestran.

### ADR-037 — Un solo nivel de hijos desde la app
- **Decisión:** desde la app solo se crean hijos de entradas de primer nivel. El parser lee cualquier profundidad.

### ADR-038 — Inserción tras la última línea no vacía de la sección
- **Decisión:** las líneas en blanco en medio de la sección no cortan la sección.

### ADR-039 — Formato del bloque de un heading nuevo
- **Decisión:** una línea en blanco antes del heading, la entrada justo debajo y una línea en blanco después del bloque.

### ADR-040 — Año nuevo antes del primer `# AAAA` existente
- **Decisión:** el contenido sin fecha al inicio (`TAGS:`) se queda arriba. Confirmado en la ronda 2.

### ADR-041 — Migrar al siguiente día
- **Decisión:** la copia de una tarea migrada va al "siguiente día" (no a hoy).
- **Reemplaza:** ADR-018. "Siguiente día" = **mañana** (el día siguiente a hoy), confirmado en la ronda 2.

### ADR-042 — Migrar arrastra las subtareas pendientes
- **Decisión:** las subtareas no completadas se migran y copian junto con el padre; las hechas y canceladas se quedan.

### ADR-043 — Finales de línea y codificación (agente)
- **Decisión:** las líneas nuevas usan el separador dominante del archivo (LF si no hay ninguno); UTF-8 con BOM preservado; un archivo no UTF-8 se abre en solo lectura.
- **Motivo:** no altera el estilo del archivo y nunca corrompe una codificación desconocida. Se revisará con el fixture real.

### ADR-044 — Tap en el círculo = hecha; tap en la tarea o el texto = editar
- **Descartadas:** pulsación larga para el menú.

### ADR-045 — Los estados vuelven atrás con el mismo gesto
- **Decisión:** el swipe a la derecha sobre una migrada y el swipe a la izquierda sobre una cancelada la devuelven a pendiente.

### ADR-046 — Deshacer
- **Decisión:** aviso con "Deshacer" tras completar, migrar o cancelar; revierte exactamente lo escrito, con verificación.

### ADR-047 — Editar y borrar tareas
- **Decisión:** las tareas (y notas) se pueden editar por completo y borrar con un botón específico en la edición.

### ADR-048 — Terminadas recientes por fecha de heading
- **Decisión:** el home muestra las N terminadas de los días más nuevos (N = 5 por defecto, configurable). El botón "ver todas" se oculta si no hay ninguna.
- **Descartadas:** "más frecuentes"; orden de marcado en la sesión.

### ADR-049 — Las migradas originales aparecen en Pendientes con icono
- **Decisión:** las `[>]` se muestran en el home con una flecha `→` (icono elegido por el agente); la copia aparece aparte como pendiente.
- **Modificada por ADR-264** (la original `[>]` ya no aparece en Pendientes: se ve solo en Migradas y como fila de contexto de un hijo pendiente; su copia sigue apareciendo como una tarea pendiente (D-06; [05](05-views.md) §3.1).)

### ADR-050 — Menú de pantallas en el riel
- **Decisión:** un botón del riel abre a un lado un panel de vidrio con Pendientes, Terminadas, Migradas, Canceladas, Notas y el ritual.
- **Descartadas:** pestañas; estados dentro del filtro.
- **Sustituida por ADR-222** (la cápsula de secciones con «Más» sustituye el botón de pantallas del riel; [17](17-navigation.md)).

### ADR-051 — Listas planas con la fecha bajo cada tarea
- **Descartadas:** encabezados por día.
- **Modificada por ADR-248** (2026-12-11: bloques en el inicio y filas en tarjetas, [05](05-views.md) §3.1.1).
- **Modificada por ADR-264** (Terminadas, Migradas, Canceladas y Notas llevan un encabezado por día y ya no la fecha bajo cada tarea; Pendientes, «Terminadas recientes» y «Agrupar por tag» conservan la fecha (D-03, D-09, D-14; [05](05-views.md) §3.2 a §3.5).)

### ADR-052 — Los hijos siempre bajo su padre
- **Decisión:** un hijo pendiente aparece bajo su padre aunque el padre tenga otro estado (el padre se muestra como contexto).

### ADR-053 — Notas del día en Pendientes y pantalla propia de notas
- **Decisión:** la pantalla Notas muestra todas; las notas del día se muestran junto a las tareas (ajuste "Mostrar notas en las listas").
- **Modificada por ADR-248** (2026-12-11: bloques en el inicio y filas en tarjetas, [05](05-views.md) §3.1.1).
- **Modificada por ADR-264** (el ajuste pasa a gobernar solo las notas de hoy en Pendientes y se llama «Mostrar las notas de hoy en Pendientes»; la pantalla Notas se lee por días (D-01, D-08, D-11; [05](05-views.md) §3.1, [15](15-settings.md)).)

### ADR-054 — Compositor con interruptor y campo de tags
- **Decisión:** un interruptor elige tarea o nota; debajo, un campo de tags con desplegable y escritura libre.

### ADR-055 — Reglas de texto al crear (agente)
- **Decisión:** los saltos de línea se reemplazan por espacios (una entrada = una línea); un `$TAG: ` inicial escrito en el texto se trata como tag; el resto de texto que parece sintaxis se deja tal cual; no se permite el texto vacío.
- **Motivo:** proteger la estructura del archivo sin sorprender al usuario.

### ADR-056 — Fecha al confirmar
- **Decisión:** la entrada nueva usa la fecha del momento de confirmar.

### ADR-057 — Notas: edición completa y no vacías
- **Decisión:** se puede editar el texto y los tags, convertir en tarea (conserva la fecha original) y borrar; no se puede guardar una nota vacía.
- **Ampliada por ADR-240** (también una tarea pendiente se convierte en nota; la conversión guarda lo no guardado y se deshace).

### ADR-058 — Tags: filtro booleano, agrupación activable y colores automáticos
- **Decisión:** el filtro combina tags con lógica booleana y no se recuerda al cerrar la app; los tags salen del archivo; agrupar por tag es un modo que se activa; a cada tag se le asigna un acento de Mocha (se pueden repetir).

### ADR-059 — Ritual: todas las anteriores, de la más reciente a la más antigua, sin saltar
- **Decisión:** se recorren todas las pendientes anteriores a hoy, de la más reciente a la más antigua; no hay "saltar"; la app recuerda si el ritual ya se hizo.

### ADR-060 — Tile y "Compartir" abren el compositor; requieren archivo
- **Decisión:** "Compartir" siempre abre el compositor prellenado; el tile abre la app en el compositor; sin archivo configurado no se escribe ni se guarda el texto.

### ADR-061 — Widget: pendientes, máximo 5 con scroll, mínimo 2x2
- **Decisión:** muestra tareas pendientes (máximo 5, con scroll); al marcar, la tarea desaparece al momento; tocar una tarea abre la app; redimensionable desde 2x2; sin configuración por ahora.

### ADR-062 — El widget se actualiza al abrir la app (sin servicio en segundo plano)
- **Decisión:** no se vigila el archivo con la app cerrada. El widget se actualiza al abrir la app, tras cualquier escritura y con la app abierta (`FileObserver`).
- **Descartadas:** servicio en segundo plano; actualización periódica.
- **Modifica:** ADR-009.

### ADR-063 — Notificaciones a las 9:00, 14:00 y 19:00
- **Decisión:** las horas son configurables y cada una se puede desactivar; se envían siempre; texto genérico.
- **Nota:** reemplaza "después de las 6 pm" del documento original por las 19:00.

### ADR-064 — Panel izquierdo de la pantalla interior (agente)
- **Decisión:** pantallas, tags, fechas y archivos recientes. Pendiente de aprobación ([14](14-foldable-layout.md)).
- **Ampliada por ADR-224** (la barra lateral: «Pantallas» como selector con la píldora, el engrane en el encabezado y los Filtros en línea; [17](17-navigation.md)).

### ADR-065 — El riel se oculta al hacer scroll
- **Decisión:** se oculta y reaparece con un spring bouncy y estética de vidrio.
- **Ampliada por ADR-225** (la regla se aplica a la cápsula, los círculos, el «+» y el menú «Más»; la barra lateral nunca se oculta).

### ADR-066 — Tema claro con acentos de Mocha; tema elegido en configuración
- **Decisión:** fondos claros con los acentos de Mocha (no Latte completo). En configuración se elige claro, oscuro o automático.

### ADR-067 — Roles de color según la guía oficial de Catppuccin (agente)
- **Decisión:** la tabla de [01](01-design.md) §4.2. El acento por defecto es Mauve (configurable); migrada, Blue; cancelada, Maroon.

### ADR-068 — Investigación obligatoria de vidrio y movimiento
- **Decisión:** antes de fijar los tokens de vidrio, espaciado, tipografía, springs y hápticos se hace una investigación a fondo (`.spec/research/glass-motion.md`) para reproducir el comportamiento de Liquid Glass.

### ADR-069 — Feedback háptico
- **Decisión:** al marcar, al pasar el umbral del swipe, al migrar y en las decisiones del ritual.

### ADR-070 — Política de conflictos según el tipo de acción
- **Decisión:** las inserciones se reintentan; los cambios sobre una línea se reintentan solo si la línea sigue igual (si no, se descartan y se avisa); las acciones compuestas son todo o nada.
- **Resuelve:** la contradicción entre "no escribir" y "reintentar".

### ADR-071 — Temporal oculto y regla en `.stignore`
- **Decisión:** `.<nombre>.dotmark-tmp` en el mismo directorio; el usuario añade `.*.dotmark-tmp` al `.stignore`.

### ADR-072 — Avisar de `.sync-conflict`
- **Decisión:** la app avisa si existe un `.sync-conflict` del archivo activo; no lo toca.

### ADR-073 — Archivos recientes
- **Decisión:** la app recuerda los archivos recientes para alternar entre ellos (útil si el usuario usa un archivo por año).

### ADR-074 — Opciones de configuración
- **Decisión:** archivo y recientes, modo zurdo, tema, color de acento, notificaciones (activar y hora), mostrar notas en las listas, número de terminadas recientes y permiso de almacenamiento.

### ADR-075 — DeX completo
- **Decisión:** atajos estilo vim y convencionales, clic derecho = menú contextual, arrastre = swipe y varias ventanas.

### ADR-076 — Blur intercambiable
- **Decisión:** la abstracción `GlassBackend` tiene implementaciones Haze y nativa, y se cambia en un solo punto del código.
- **Motivo:** el usuario quiere poder probar una y pasar a la otra fácilmente.

### ADR-077 — Módulos `core` (JVM puro) y `app` (agente)
- **Descartadas:** un solo módulo; cuatro módulos (`core`, `data`, `app`, `widget`).
- **Motivo:** aísla y testea lo crítico sin añadir complejidad innecesaria.

### ADR-078 — Inyección de dependencias manual (agente)
- **Descartadas:** Hilt, Koin.
- **Motivo:** app pequeña; menos dependencias y magia; fácil de migrar después si hace falta.

### ADR-079 — Fixture fuera de git, repositorio público, sin CI
- **Decisión:** el fixture real se entrega al iniciar el proyecto y va en una carpeta incluida en `.gitignore`; el repositorio es público; no hay GitHub Actions por ahora (los tests locales siguen siendo obligatorios).

### ADR-080 — Tile, "Compartir", notificaciones y DeX, después de que la app sea funcional
- **Decisión:** van en la fase 6 del [roadmap](roadmap.md), **antes** del pulido visual (fase 7), según la ronda 2.

---

## Ronda de respuestas 2 (2026-12-01, `../PREGUNTAS-2.md`)

### ADR-081 — Las tareas `UNKNOWN` admiten todas las acciones
- **Decisión:** aparecen en Pendientes con icono genérico, se pueden editar y cambiar de estado como una pendiente.
- **Modifica:** ADR-030.

### ADR-082 — Un nivel = un tab o 4 espacios
- **Decisión:** las hijas creadas desde la app usan la unidad dominante del archivo; tab si el archivo no tiene indentación (esto último es propuesta del agente, no objetada).

### ADR-083 — Corrección de formato
- **Decisión:** una entrada mal indentada ofrece "pasar a nivel superior" o "hacer subtarea de la anterior". Los headings mal formados se avisan en un `Banner` ("Hay N problemas de formato") con una lista y un botón corregir; la corrección recalcula el día de la semana y pide confirmación.

### ADR-084 — Borrar elimina también los hijos
- **Decisión:** borrar una tarea o nota elimina también sus hijos.

### ADR-085 — Tags: solo caracteres en inglés; herencia por unión
- **Decisión:** el nombre del tag solo admite `A–Z`, dígitos y `_` (sin acentos ni `Ñ`). Los tags efectivos de una hija son la unión de los suyos y los de su padre (la unión es criterio del agente; la herencia la pidió el usuario).

### ADR-086 — Relación original–copia (agente)
- **Decisión:** la copia de una `[>]` es la primera tarea de primer nivel con el mismo texto exacto en un día posterior. Se deduce del archivo; no se guarda.
- **Motivo:** la necesitan el home (C1) y des-migrar (B1) sin añadir metadatos al archivo.

### ADR-087 — Des-migrar y tap en estados no pendientes
- **Decisión:** des-migrar borra la copia si no se modificó (si cambió, se conserva y se avisa). El tap en el círculo de una migrada o cancelada la marca como hecha.

### ADR-088 — Borrar sin confirmación, con "Deshacer"
- **Decisión:** como dice el título.
- **Sustituida en parte por ADR-241** (borrar pide confirmación; "Deshacer" se mantiene).

### ADR-089 — Completar o cancelar un padre arrastra a sus hijos pendientes
- **Decisión:** los hijos pendientes toman el mismo estado; al revertir el padre, solo cambia el padre.

### ADR-090 — Migradas y notas en las listas
- **Decisión:** las `[>]` aparecen en el home solo mientras su copia siga pendiente. Las notas de cada día aparecen junto a las tareas de ese día. Que solo se muestren las de los días con tareas visibles es criterio del agente.
- **Modificada por ADR-264** (la `[>]` original no se muestra en Pendientes aunque su copia siga pendiente (D-06), y las notas del día son solo las de hoy, también cuando hoy no tiene ninguna tarea (D-01).)

### ADR-091 — Paneles con proporción fija; reaparición del riel (agente en los valores)
- **Decisión:** los paneles de la pantalla interior tienen proporción fija (1/3 – 2/3, valor del agente). El riel reaparece al subir y al detener el scroll (criterio del agente).
- **Ampliada por ADR-225** (la reaparición al subir o al detenerse vale para los controles de [17](17-navigation.md)).

### ADR-092 — Filtro y agrupación
- **Decisión:** tags incluidos (Y u O) y excluidos (NO), sin anidación; el filtro aplica solo a la pantalla actual. En el modo agrupar, una entrada aparece en todos sus grupos. El color del tag se deriva del nombre (siempre el mismo).
- **Modificada por ADR-264** (el filtro de una lista tiene dos partes que se combinan, tags y día; el alcance sigue siendo la pantalla actual y el filtro por día tampoco se recuerda al cerrar la app (D-05, D-16; [09](09-tags.md) §3.3).)

### ADR-093 — Ritual: salir a medias, marca "✓ hecho hoy" y marcar como hecha
- **Decisión:** como dice el título.

### ADR-094 — El compositor siempre empieza en tarea; el título lo escribe el usuario
- **Decisión:** el tile y "Compartir" abren el compositor en tarea. "Compartir" prellena solo el texto o el enlace; el título lo escribe el usuario.

### ADR-095 — Widget: como máximo 5 tareas de primer nivel; tocar una la resalta
- **Decisión:** como máximo 5 pendientes de primer nivel, con scroll si no caben; tocar una abre Pendientes con esa tarea resaltada. La interpretación de "5 con scroll" como "como máximo 5" es del agente.

### ADR-096 — Notificaciones inexactas; textos del agente
- **Decisión:** se acepta un margen de minutos (sin permiso de alarmas exactas). Los textos los propone el agente ([13](13-notifications.md)).

### ADR-097 — Configuración: rango de terminadas, tema y `.stignore`
- **Decisión:** terminadas de 0 a 20 (0 oculta el bloque); tema automático por defecto; la regla de `.stignore` solo se documenta.

### ADR-098 — La investigación de vidrio y movimiento se hace al comenzar el proyecto
- **Decisión:** fase 0 del roadmap.

### ADR-099 — Atajos aprobados; las ventanas de DeX comparten archivo
- **Decisión:** se aprueba la tabla de atajos de [16](16-dex-keyboard.md). Todas las ventanas usan el mismo archivo activo.

### ADR-100 — Tests, orden de fases, rendimiento y avisos de conflicto
- **Decisión:** los tests locales son obligatorios y exhaustivos (sin CI). Las fases extra van antes del pulido. Rendimiento: referencia de ~1.000 líneas y objetivo de 10.000 sin retraso perceptible (el objetivo es del agente). El aviso de una acción descartada ofrece "Ver qué pasó".

### ADR-101 — Las notas no tienen swipe (agente)
- **Decisión:** todas las acciones sobre notas se hacen desde la edición.
- **Motivo:** quedaba una pregunta abierta en [08](08-notes.md) que no entró en la ronda 2; los swipes de tareas (migrar y cancelar) no tienen sentido en notas.

### ADR-102 — Todos los specs aprobados
- **Decisión:** el usuario aprueba todos los specs de `.spec/` (2026-12-01). Pasan de Borrador a Aprobado. Los tokens de vidrio, espaciado y movimiento de [01](01-design.md) siguen pendientes de la investigación de §8.1.

## Tokens de diseño de la fase 0 (2026-12-02, [research/glass-motion.md](research/glass-motion.md))

El usuario vio los cinco grupos de tokens de [01](01-design.md) (con su origen: elección suya, medición o propuesta del agente) y respondió «aprobar todo» (2026-12-02). Cada grupo tiene su ADR (D-19). Ningún valor cambió respecto a la propuesta.

### ADR-103 — Tokens de vidrio aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de vidrio» de [01](01-design.md) §3.1 (2026-12-02): `glass.blur.rail` 12 dp, `glass.blur.sheet` 28 dp, `glass.tint.dark` 0,72 sobre `Surface0`, `glass.tint.light` 0,80 sobre `Base` de Latte, `glass.tint.accent` (el alfa del tema activo sobre `accent`, solo el "+"), `glass.noise` 0,00, borde `glass.rim.style` degradado vertical con `glass.rim.top` 0,35, `glass.rim.side` 0,10 y `glass.rim.width` 1 dp, y `glass.backend.default` = nativo (`RenderEffect`). Las dos implementaciones siguen detrás de `GlassBackend` (ADR-076); Haze se conserva como segunda.
- **Descartadas:** radio del riel de 20, 28 y 40 dp; radio de hoja de 20 y 40 dp; tinte oscuro 0,55, 0,65 y 0,80; tinte claro 0,65, 0,72 y 0,88; ruido 0,05 y 0,15; borde de barrido; alfa superior 0,25 y 0,50; alfa lateral 0,06 y 0,15; trazo de 0,5 dp; Haze como backend por defecto.
- **Motivo:** los valores del vidrio son elecciones del usuario en el Z Fold 8, salvo `glass.tint.accent` (propuesta del agente, aceptada) y `glass.backend.default`, que sale de las mediciones de la §6.5: el nativo tiene menor p90 de forma medible en las dos pantallas y en los dos ajustes, y el usuario confirmó que Haze y nativo se ven iguales. Quedan dos límites registrados: el radio de 12 dp del riel no se midió, y aun el nativo supera el presupuesto de 8,33 ms a 120 Hz en la pantalla interior (p90 8,8 ms); no se midieron 60 Hz ni API 31/32.
- **Ampliada por ADR-229** (token nuevo `glass.shadow`, con valor por elegir en el dispositivo en la fase 5.1).

### ADR-104 — Tokens de espaciado y radios aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de espaciado y radios» de [01](01-design.md) §6 (2026-12-02): `space.xs` 4, `space.sm` 8, `space.md` 12, `space.lg` 16, `space.xl` 24 y `space.xxl` 32 dp; `radius.chip` 8, `radius.row` 12, `radius.surface` 16 y `radius.sheet` 28 dp; `radius.pill` la mitad de la altura del control. Es la misma escala en las dos pantallas.
- **Descartadas:** `radius.chip` en píldora; `radius.row` 16 dp; `radius.surface` 20 dp; `radius.sheet` 24 dp.
- **Motivo:** los cuatro radios son elecciones del usuario en el Z Fold 8. La escala de espaciado y `radius.pill` son propuestas del agente (cuadrícula de 4 dp) que el usuario aprobó sin comentarios.
- **Modificada por ADR-239** (en el panel de crear y editar los tags son píldoras, `radius.pill`; `radius.chip` sigue en 8 dp en las filas y el filtro).

### ADR-105 — Tokens de tipografía aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de tipografía» de [01](01-design.md) §5 (2026-12-02), sobre la escala de Material 3 (ADR-023): `type.screenTitle` `titleLarge` 22/28 sp peso 400, `type.entry` `bodyLarge` 16/24 sp peso 400, `type.secondary` `bodySmall` 12/16 sp peso 400, `type.tag` `labelMedium` 12/16 sp peso 500 en mayúsculas y `type.label` `labelLarge` 14/20 sp peso 500.
- **Descartadas:** otros estilos de la escala de Material 3 impresa en el dispositivo (`displayLarge` a `labelSmall`, §8.3).
- **Motivo:** las cinco son propuestas del agente sobre la línea base de Material 3 1.4.0; el usuario no dejó comentarios sobre tipografía en la sesión y las aprobó tal cual.

### ADR-106 — Tokens de springs y movimiento aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de springs y movimiento» y el mapa de springs por momento de [01](01-design.md) §8 (2026-12-02): `spring.smooth` ζ 1,00 · rigidez 157,9; `spring.snappy` ζ 0,85 · 157,9; `spring.bouncy` ζ 0,70 · 157,9; `spring.press` ζ 0,90 · 987,0; `spring.reduced` ζ 1,00 · 322,3; `motion.fade` 180 ms; `motion.fade.reduced` 150 ms; `motion.overscroll` banda elástica de iOS con `OverscrollEffect` propio (c 0,55); `press.scale` 0,96; `press.brighten` +0,10. Dos puntos de la propuesta quedan aprobados tal como estaban escritos: la recolocación de filas usa `spring.bouncy` (el usuario eligió ζ 0,75 · rigidez 246,7 para ese momento, que no se convierte en token), y `spring.snappy` se conserva aunque ningún momento lo use hoy.
- **Descartadas:** un sexto token con ζ 0,75 · 246,7 para la recolocación; quitar `spring.snappy`; `smooth`, `snappy`, `sutil-0.80` y `sutil-0.75` para riel y hojas; `press-0.15` y `press-0.25`; `reducido-0.30` (rigidez 438,6); escala al pulsar 0,94 y 0,97; brillo +0,06; estiramiento de Android como overscroll.
- **Motivo:** riel, hojas, pulsación, movimiento reducido, overscroll, `press.scale` y `press.brighten` son elecciones del usuario; `spring.smooth`, `spring.snappy` y los dos fundidos son propuestas del agente. Aclaración de «bouncy» (D-07): `spring.bouncy` tiene ζ 0,70, por debajo de 0,85, así que «bouncy» de [01](01-design.md) §8 y ADR-065 conserva su sentido literal; el rebase (4,6 %) es mayor que el «sutil, como `.snappy`» que pedía D-07, y el usuario lo aceptó al aprobar. El overscroll elástico exige un `OverscrollEffect` propio en la Fase 8, con el vidrio fuera del nodo que lo recibe.
- **Ampliada por ADR-229** (token nuevo `press.scale.control` 0,92 solo para los controles de navegación; `press.scale` sigue en 0,96; `spring.snappy` pasa a usarse en la píldora y la lista).
- **Ampliada por ADR-236** (dos tokens nuevos: `spring.morph.open` y `spring.morph.close`).

### ADR-107 — Tokens de hápticos aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de hápticos» de [01](01-design.md) §8 (2026-12-02): `haptic.check` `KEYBOARD_TAP`, `haptic.swipeThreshold` `GESTURE_THRESHOLD_ACTIVATE` (en API 31 a 33, `CONTEXT_CLICK`), `haptic.migrate` `CONTEXT_CLICK` y `haptic.ritualDecision` `SEGMENT_TICK` (en API 31 a 33, `CONTEXT_CLICK`). Los momentos son los de ADR-069.
- **Descartadas:** para marcar, `CONFIRM`, `TOGGLE_ON`, `CONTEXT_CLICK` y `CLOCK_TICK`; para el umbral, `SEGMENT_TICK`, `CLOCK_TICK` y `CONTEXT_CLICK`; para migrar, `CONFIRM` y `GESTURE_END`; para el ritual, `CONFIRM`, `CONTEXT_CLICK` y `REJECT`.
- **Motivo:** las cuatro constantes son elecciones del usuario en el Z Fold 8 (`haptic.check` y `haptic.ritualDecision` confirmadas el 2026-12-02). Ninguna quedó marcada como «no vibra», así que no hay conflicto. En API 31 a 33, el umbral del swipe y el ritual caen en `CONTEXT_CLICK`, la misma constante que usa migrar.

## Parser y writer (fase 1 del roadmap, 2026-12-04)

El núcleo `core` (parser, modelo de líneas y writer de una sola línea o de una familia de líneas) se implementó en la fase 2 de GSD, que es la fase 1 del [roadmap](roadmap.md). Estas ADR registran las decisiones que el usuario aprobó en la discusión de la fase (D-04, D-07 a D-18) y los nombres de código que difieren del glosario. Ninguna cifra ni contenido del fixture real aparece aquí.

### ADR-108 — Finales de línea y codificación revisados con el fixture real
- **Decisión:** ADR-043 se mantiene sin cambios (D-04): las líneas nuevas usan el separador dominante del archivo, UTF-8 con BOM preservado y archivo no UTF-8 en solo lectura.
- **Motivo:** el fixture real usa LF, no tiene BOM, termina con salto de línea final, es UTF-8 válido y hace ida y vuelta byte a byte. Con eso queda cumplido el «se revisará con el fixture real» de ADR-043.

### ADR-109 — Borrar conserva las líneas opacas y mal formadas entre la entrada y sus descendientes
- **Decisión:** borrar una entrada elimina solo la línea de la entrada y las de sus entradas descendientes. Las líneas opacas (en blanco, `==SECCION==`, prosa…) y las `MalformedEntry` que haya entre ellas no se borran nunca. La edición puede ser varios `DeleteLines` no contiguos con un único inverso (D-07, precisa ADR-084).
- **Motivo:** las líneas que la app no entiende no son de la acción: [03](03-markdown-format.md) §3.1 solo permite tocar las líneas afectadas.

### ADR-110 — Los headings válidos cortan la jerarquía
- **Decisión:** un `# AAAA` o un `## DD.Mmm.Ddd` válido cierra todos los padres abiertos: una entrada indentada justo después queda sin padre y cuenta como de primer nivel de su día (su indentación en el archivo no se toca). Una `MalformedDayHeading` no corta la jerarquía, igual que no cambia la fecha (ADR-034). Las líneas opacas, incluidos otros `##`, tampoco la cortan (D-08).
- **Motivo:** coherencia con ADR-034: un heading mal formado no existe para las fechas ni para la jerarquía, y uno válido sí abre un día nuevo.

### ADR-111 — El arrastre al completar o cancelar llega a todos los descendientes pendientes o desconocidos
- **Decisión:** completar o cancelar un padre escribe el mismo estado en todos sus descendientes tarea (hijas, nietas, a cualquier profundidad, también bajo una nota) cuyo estado sea `PENDING` o `UNKNOWN`; las `[x]`, `[>]`, `[-]`, `[/]` y las notas no cambian. Lo mismo vale cuando el tap en el círculo marca como hecha una `[>]`, `[-]` o `[/]` (ADR-087). Revertir el padre (`[x]` a `[ ]`, o des-cancelar) cambia solo el padre (D-09, amplía ADR-089).
- **Motivo:** la jerarquía no tiene límite de profundidad (ADR-036); arrastrar solo a las hijas directas dejaría pendientes bajo un padre terminado.

### ADR-112 — `MalformedEntry` queda fuera de la jerarquía
- **Decisión:** una `MalformedEntry` no es padre ni hija y no corta la jerarquía de las entradas que la rodean: para la jerarquía se trata como una línea opaca. Borrar o completar un padre nunca toca una línea mal formada que haya debajo; conserva su aviso hasta que el usuario la corrija (D-10).
- **Motivo:** su indentación no es válida, así que no hay una relación padre-hija que respetar; la app no corrige nada por su cuenta (03 §3.1).

### ADR-113 — Normalización del texto compartida entre crear y editar
- **Decisión:** una sola función de normalización sirve a crear y a editar (amplía ADR-055): los saltos de línea pasan a espacio; se recortan los espacios de los extremos; uno o varios `$NOMBRE: ` iniciales del texto pasan a tags en mayúsculas; los tags del campo van primero y luego los del texto, sin duplicados exactos (sin distinguir mayúsculas); el texto vacío o solo espacios se rechaza, también cuando el texto es solo tags. Una edición sin cambios reales (texto recortado y tags iguales a los actuales, sin distinguir mayúsculas) no escribe nada; solo si el usuario cambia algo se normalizan `- [ ]texto` y los tags en minúsculas (D-12, D-13, D-16).
- **Motivo:** una única regla evita que crear y editar produzcan líneas distintas; y no reescribir una línea sin cambio real respeta 03 §3.1.

### ADR-114 — Se rechaza toda línea que al releerla dé otra cosa
- **Decisión:** el núcleo vuelve a leer cada línea nueva o reescrita y la rechaza si el resultado no tiene el mismo tipo, estado, nivel, tags y texto que se pretendía. Ejemplo: una nota cuyo texto nuevo empieza por `[x] ` pasaría a ser tarea, así que se rechaza con error de validación. Esto supera «el resto de texto que parece sintaxis se deja tal cual» de ADR-055 solo en ese caso, y también se aplicará al crear notas (fase 2 del roadmap) (D-14).
- **Motivo:** es la validación previa a escribir de [03](03-markdown-format.md) §3.11 y de EDIT-05: ninguna edición puede cambiar el tipo de una línea sin que el usuario lo haya pedido.

### ADR-115 — Headings con mes numérico y caracteres finales
- **Decisión:** una línea `## ` con día de 1 o 2 dígitos y dos partes no vacías separadas por puntos, que no es un `## DD.Mmm.Ddd` válido, es `MalformedDayHeading`, incluido el mes numérico (`## 17.09.Mie`) (D-15). La corrección convierte un mes de 1 a 12 en su abreviatura (`09` a `Sep`) y recalcula el día de la semana a partir de la fecha; el día de la semana escrito no impide la corrección porque se recalcula (03 §3.9). No se ofrece corrección si el mes no se lee (palabra desconocida como `Oc`, o número fuera de 1 a 12) o si la fecha no existe; el heading sigue avisado. Caracteres finales: el usuario eligió la opción A en el plan 02-03 («A: whitespace=malformed (Recommended)»): un `## DD.Mmm.Ddd` seguido solo de espacios o tabs es `MalformedDayHeading` y la corrección los quita; cualquier otro texto final (`## 30.Nov.Lun nota`) es una línea opaca (heading de texto libre).
- **Descartadas:** cualquier texto final es `MalformedDayHeading` (la corrección borraría las palabras); cualquier texto tras el día de la semana, incluidos los espacios, es línea opaca (un espacio final cambiaría en silencio la fecha de las entradas del día sin avisar).
- **Motivo:** el usuario acepta ver estos avisos desde el primer día; la app no corrige nada por su cuenta (03 §3.1). Un mes que no se puede leer no permite adivinar la fecha sin inventar un dato.

### ADR-116 — Copia de migración: la fecha posterior más temprana
- **Decisión:** la copia de una `[>]` es la tarea de primer nivel con exactamente el mismo texto (tags incluidos) en la fecha más temprana posterior a la de la original, con empate por orden del archivo, en cualquier estado y bajo un heading válido (D-17, precisa ADR-086). El texto es lo que hay después de `]` sin el único espacio opcional, igual que se lee en 03 §3.4.
- **Motivo:** una cadena de migraciones (`[>]` a `[>]` a `[ ]`) mantiene la relación en cada eslabón, que necesitan las vistas.

### ADR-117 — «Hacer subtarea de la anterior» = exactamente una unidad
- **Decisión:** la corrección indenta la entrada mal formada con exactamente una unidad (nivel 1). La unidad es la de las líneas de entradas indentadas válidas: tab o 4 espacios, la que tenga más; con empate o sin ninguna, tab. No se ofrece si la entrada no tiene una tarea o nota anterior en su día (un heading válido corta ese alcance; una `MalformedDayHeading` y las `MalformedEntry` no) (D-18, precisa ADR-082 y ADR-083).
- **Motivo:** una entrada con indentación no válida no dice a qué nivel pertenece; un solo nivel es la única lectura que no inventa profundidad.

### ADR-118 — Nombres de código del núcleo que difieren del glosario
- **Decisión:** el glosario ([glossary.md](glossary.md)) declara sus nombres como propuestas. En `core` quedaron así: `RawLine` (texto sin separador más separador exacto) y `Document` (BOM más lista de `RawLine`) en lugar de `lines: List<String>`; `LineKind` (`YearHeading`, `DayHeading`, `MalformedDayHeading`, `OpaqueLine`, `Task`, `Note`, `MalformedEntry`) con `LineKind.Entry` como interfaz común de `Task` y `Note`, y `MalformedEntry` fuera de `Entry` (ADR-112); `JournalModel` con las consultas `parentOf`, `childrenOf`, `descendantsOf`, `depthOf`, `dateOf` y `effectiveTagsOf` en lugar de `Entry.parent`, `children`, `depth`, `date` y `effectiveTags`; `LineOp`, `Edit`, `EditApplier`, `EditOutcome` y `RejectReason` para las ediciones; `StateEdits`, `EntryEdits` y `FixEdits` (`fixDayHeading`, `hoistMalformedEntry`, `makeChildOfPrevious`) en lugar de `fixMalformed()`. `TaskState`, `IndentUnit`, `OpaqueLine`, `YearHeading`, `DayHeading` y `findMigrationCopy()` conservan el nombre del glosario.
- **Motivo:** el modelo no guarda texto propio, para que el `Document` siga siendo la única fuente de los bytes (03 §3.1); una clase `Entry` con padre e hijos mutables lo contradiría.

## Inserción y E/S atómica (fase 2 del roadmap, 2026-12-04)

La inserción de entradas, la copia al migrar, el repositorio de archivo y la escritura atómica se implementaron en la fase 3 de GSD, que es la fase 2 del [roadmap](roadmap.md). Estas ADR registran las decisiones que el usuario aprobó en la discusión de esa fase (`D-01` a `D-14`; no son las `D-NN` de la fase de parser y writer) y sus respuestas del 2026-12-04 a las preguntas abiertas OQ1 a OQ5.

### ADR-119 — Migrar arrastra los descendientes pendientes a cualquier profundidad
- **Decisión:** al migrar, los descendientes pendientes o desconocidos de la tarea pasan a `[>]` y se copian a cualquier profundidad, aunque un ancestro intermedio esté hecho o cancelado (D-01 de la discusión de esta fase; amplía ADR-042). En la copia cuelgan de su ancestro copiado más cercano, con la indentación recalculada respecto a él y con la misma unidad (tab o 4 espacios) que tenía cada línea original. El ancestro intermedio hecho o cancelado no se copia y queda como está.
- **Motivo:** coherente con el arrastre a cualquier profundidad de ADR-111; copiar solo las hijas directas dejaría pendientes sin migrar bajo una tarea migrada.

### ADR-120 — Notas copiadas al migrar: las de las ramas copiadas
- **Decisión:** se copian sin cambiar su texto las notas hijas de la tarea migrada y las notas (con sus subnotas) que cuelgan de las subtareas copiadas; las notas originales no se modifican. Las notas bajo una subtarea hecha o cancelada no se copian (D-02).
- **Motivo:** la copia lleva el contexto de lo que sigue pendiente y nada de lo que ya se cerró.

### ADR-121 — Copia «sin modificar» = bloque idéntico al que insertaría migrar
- **Decisión:** al des-migrar, la copia (encontrada según 03 §3.9.1, en cualquier día posterior) se borra con sus descendientes solo si su bloque es exactamente el que migrar insertaría desde la original: mismo texto con tags, todas las tareas copiadas aún en `[ ]`, las mismas notas hijas y la misma estructura relativa, sin hijos añadidos ni quitados. Si hay cualquier diferencia, la copia se conserva, solo se revierte el lado de la original y se avisa (D-03; precisa ADR-087).
- **Motivo:** nunca borrar trabajo que el usuario añadió a la copia, y la comparación debe ser mecánica, no una impresión de «parecida».

### ADR-122 — Migrar una subtarea sola: la copia va como entrada de primer nivel
- **Decisión:** una subtarea se puede migrar por sí sola. Ella y sus descendientes pendientes pasan a `[>]` y la copia, con sus ramas y notas según ADR-119 y ADR-120, se inserta como entrada de **primer nivel** bajo mañana (D-04).
- **Motivo:** así la copia cumple la relación de 03 §3.9.1 (tarea de primer nivel) y des-migrar puede encontrarla.

### ADR-123 — La copia de migración también puede estar el mismo día, después de la original
- **Decisión:** `findMigrationCopy` acepta también una tarea de primer nivel idéntica situada en el **mismo día que la original y después de ella**, no solo en un día posterior. Entre varias candidatas gana la de fecha más temprana y, con la misma fecha, la primera del archivo (OQ1, respuesta del 2026-12-04; amplía ADR-086 y ADR-116). Esto permite des-migrar una tarea ya fechada mañana, cuya copia va al mismo día (03 §3.8.1 punto 5).
- **Descartadas:** no ofrecer migrar una tarea de mañana; dejarlo como estaba y aceptar «sin copia».
- **Motivo:** sin esto, una migración al mismo día dejaba la `[>]` sin copia para las vistas y para des-migrar.

### ADR-124 — Reintento de acciones sobre una línea: se busca la línea por contenido dentro del mismo día
- **Decisión:** si el archivo cambió desde la última lectura, una acción sobre una línea concreta busca una línea con exactamente el contenido esperado dentro de la misma sección de fecha (el mismo `DayHeading` válido; para el contenido sin fecha o a nivel de año, la misma región). Una coincidencia única se reintenta ahí, aunque su índice se haya desplazado (D-05; precisa ADR-070).
- **Motivo:** Syncthing y nvim insertan o borran líneas por encima sin que la línea objetivo haya cambiado; descartar por un simple desplazamiento perdería acciones válidas.

### ADR-125 — Líneas idénticas: ordinal entre iguales
- **Decisión:** la acción registra el ordinal de su objetivo entre las líneas idénticas de su día (p. ej. la segunda de dos `- [ ] llamar`). Al reintentar, si el día sigue teniendo el mismo número de líneas idénticas se usa el mismo ordinal; si el número cambió, la acción se descarta con los datos para «Ver qué pasó» (D-06).
- **Motivo:** con líneas repetidas no hay forma segura de saber a cuál se refería el usuario si el número de iguales cambió.

### ADR-126 — Las acciones de varias líneas exigen el bloque entero sin cambios
- **Decisión:** completar o cancelar un padre que arrastra descendientes, borrar con descendientes y la parte de líneas de migrar y des-migrar exigen que la línea objetivo, cada línea que la acción toca y el bloque de descendientes del padre sean idénticos (re-encontrados según ADR-124 y ADR-125). Si alguna difiere, se descarta la acción entera sin escribir nada y se avisa con «Ver qué pasó». La parte de inserción de migrar se recalcula sobre el contenido nuevo, porque las inserciones se reintentan (D-07). Deshacer es una edición más, con su inverso registrado, y sigue las mismas reglas (D-08).
- **Motivo:** la app nunca marca ni borra un hijo que el usuario añadió en el PC sin que lo haya visto.

### ADR-127 — Hija nueva tras la última línea de entrada de los descendientes del padre
- **Decisión:** una hija nueva se inserta justo después de la última línea de entrada descendiente del padre (hija o nieta, a cualquier profundidad). Las líneas opacas o en blanco posteriores a ese último descendiente quedan debajo de la hija nueva. Sin descendientes, va justo después de la línea del padre. Lleva una unidad de indentación más que el padre (D-09; precisa ADR-082).
- **Motivo:** 03 §3.8 decía «después de sus hijos existentes» sin cubrir nietos ni líneas opacas entre ellos.

### ADR-128 — Día nuevo antes del primer heading válido más antiguo del año
- **Decisión:** al crear un `## DD.Mmm.Ddd` que no existe, se recorre el `# AAAA` de arriba abajo y el bloque nuevo va justo antes del primer `DayHeading` **válido** con fecha anterior a D; si no hay ninguno, al final de ese año. Los `MalformedDayHeading` se saltan para ordenar, igual que las líneas opacas, aunque su fecha se pueda leer (D-10; precisa ADR-039). Las líneas en blanco se reutilizan, nunca se duplican ni se borran.
- **Motivo:** el archivo real tiene muchos headings mal formados y la posición no puede depender de ellos.

### ADR-129 — Cualquier línea que empieza por `# ` o `## ` termina la sección de un día
- **Decisión:** la sección de un día termina en la siguiente línea que empiece por `# ` o `## `, sea un heading válido, uno mal formado u otro `##` opaco como `## Notas` (OQ2, respuesta del 2026-12-04; precisa ADR-038).
- **Motivo:** una entrada nueva nunca debe caer dentro del bloque de un heading mal formado.

### ADR-130 — Líneas en blanco y final de archivo al insertar
- **Decisión:** (a) con dos o más líneas en blanco sobre el punto de inserción, se inserta justo antes del siguiente heading (después de todas las líneas en blanco), y se añade una en blanco delante solo si la línea de arriba no lo está; (b) un bloque que termina al final del archivo no lleva línea en blanco detrás; (c) una línea con solo espacios cuenta como en blanco; (d) un archivo vacío da `# AAAA`, línea en blanco, `## DD.Mmm.Ddd` y la entrada, con separadores LF y salto final; (e) las líneas en blanco finales del archivo se reutilizan antes de un año o día nuevo creado al final (OQ3, respuesta del 2026-12-04; precisa ADR-039).
- **Motivo:** el spec solo cubría el caso de un hueco normal; estos son los bordes reales.

### ADR-131 — Empate de separador dominante: LF
- **Decisión:** si el archivo tiene tantos saltos LF como CRLF, las líneas nuevas usan LF (OQ4, respuesta del 2026-12-04; precisa ADR-043).
- **Motivo:** 03 §3.10 no definía el empate; LF es el valor por defecto sin saltos.

### ADR-132 — Año nuevo sin año más antiguo: al final del contenido existente
- **Decisión:** un año nuevo va justo antes del primer `# AAAA` con año menor; si no hay ninguno menor, al final del contenido existente, reutilizando o añadiendo la línea en blanco previa (OQ5, respuesta del 2026-12-04; precisa ADR-040).
- **Motivo:** mantiene el orden descendente sin mover el contenido sin fecha del principio.

### ADR-133 — Rendimiento: 10.000 líneas en 100 ms o menos
- **Decisión:** leer, calcular la huella, decodificar y parsear un archivo sintético de 10.000 líneas debe tardar 100 ms o menos (mediana de varias ejecuciones) en el Z Fold. Se prueba con tests JVM de la lógica del repositorio y tests instrumentados en el dispositivo para el `FileObserver`, el rename en almacenamiento compartido, el permiso y el tiempo; en la JVM el rendimiento solo tiene una prueba de humo generosa (D-12, D-11; concreta ADR-100).
- **Motivo:** es el significado concreto de «sin retraso perceptible». Medido en el Z Fold con datos sintéticos: mediana de 95,8 ms (repeticiones de 94,4 y 92,4 ms), con margen estrecho.

### ADR-134 — Recientes: los últimos 5, el más reciente primero
- **Decisión:** la lista de recientes guarda como máximo 5 rutas ordenadas por último uso, con el archivo activo arriba; usar una de nuevo la sube al primer lugar; una sexta quita la más antigua. Un reciente no disponible se queda, marcado, hasta que el usuario lo quita (D-13).
- **Motivo:** el usuario podría usar un archivo por año; 5 cubre el cambio rápido sin crecer sin límite.

### ADR-135 — Limpieza de temporales huérfanos solo del archivo activo
- **Decisión:** al arrancar la app y al cambiar de archivo activo se borra `.<nombre-del-activo>.dotmark-tmp` en el directorio del archivo activo si existe. Nunca se toca nada con otro nombre (D-14; precisa ADR-071).
- **Motivo:** la app solo escribe un temporal a la vez y de un único nombre; borrar otros archivos del directorio compartido sería peligroso.

### ADR-136 — Nombres de código y elecciones de implementación de la fase
- **Decisión:** el glosario ([glossary.md](glossary.md)) declara sus nombres como propuestas. En `core`: `InsertionPlanner` e `Insertions` (inserción), `CopyBlock` y `MigrationEdits` (migrar y des-migrar), `Action` con `InsertAction`, `AnchoredAction` y `EditAction`, `LineAnchor` (línea objetivo con contenido esperado y ordinal), `ConflictResolver` y `DiscardInfo` (los datos de «Ver qué pasó»). En `app/data`: `FileRepository` (único punto de lectura y escritura, con un `Mutex` que serializa y un `StateFlow` de estado), `FileOps` (interfaz sobre `java.nio`), `AtomicWriter`, `Fingerprint` (huella = SHA-256 en hexadecimal), `FileWatcher` y `AndroidFileWatcher`, y `PreferencesStore` (DataStore, claves `active_file` y `recent_0` a `recent_4`). Los eventos del observer se agrupan durante 250 ms; el valor se mantuvo tras probarlo en el Z Fold (plan 03-09). Decisiones de implementación a discreción de la fase (D-15).
- **Motivo:** dejar por escrito cómo se llaman las piezas para que las fases siguientes (casos de uso, UI, widget) usen los mismos nombres.

### ADR-137 — Un swipe en una dirección no listada no hace nada
- **Decisión:** el swipe a la derecha sobre `[x]`, `[-]` y `[/]` y el swipe a la izquierda sobre `[x]` y `[>]` no hacen nada: la fila no se mueve en esa dirección, no se muestra fondo de swipe, no hay vibración y no se escribe nada. Las notas nunca hacen swipe. Los swipes definidos no cambian: derecha sobre `[ ]`/`UNKNOWN` migra, derecha sobre `[>]` des-migra, izquierda sobre `[ ]`/`UNKNOWN` cancela, izquierda sobre `[-]`/`[/]` des-cancela (D-06 de la fase 4; aclara 06 §3.2 y §3.3).
- **Motivo:** 06 solo lista los swipes con efecto; sin esta regla cada pantalla decidiría por su cuenta qué hace un gesto no listado.

### ADR-138 — «Deshacer» solo tras completar, migrar, cancelar y borrar
- **Decisión:** el aviso «Deshacer» aparece únicamente tras completar, migrar, cancelar y borrar (incluida una nota, [08](08-notes.md)). No aparece tras desmarcar, des-migrar, des-cancelar, editar, crear, convertir una nota en tarea ni corregir formato (D-07 de la fase 4; precisa ADR-046 y ADR-088; la respuesta Q9 de la UI-SPEC retira la promesa de deshacer tras corregir formato en 03 §3.9).
- **Motivo:** es exactamente el alcance de 06 §3.5; las acciones inversas ya se deshacen con el gesto contrario.
- **Sustituida en parte por ADR-240** (convertir, en los dos sentidos, también ofrece «Deshacer»).

### ADR-139 — La pila de deshacer es de varios niveles
- **Decisión:** cada acción deshacible apunta su inverso en una pila. Deshacer toma la entrada más nueva y la aplica por el pipeline verificado ([04](04-file-sync.md)). Si las líneas de esa entrada cambiaron por fuera, la entrada se descarta con un aviso y sale de la pila (D-08 de la fase 4; precisa ADR-046 y ADR-126).
- **Descartadas:** un único nivel de deshacer.
- **Motivo:** permite deshacer varias acciones seguidas sin dejar de proteger el archivo.

### ADR-140 — El aviso de deshacer dura unos 5 s y ofrece la siguiente entrada
- **Decisión:** el aviso dura unos 5 s (más si el servicio de accesibilidad lo pide). Al tocar «Deshacer», si la pila aún tiene entradas, un aviso nuevo ofrece la siguiente, hasta vaciarla o hasta que el usuario deje de tocar. Un aviso que vence no quita su entrada de la pila (D-09 de la fase 4; precisa ADR-088).
- **Motivo:** la entrada sigue disponible para otras vías (p. ej. teclado en DeX) aunque el aviso desaparezca.

### ADR-141 — Vida de la pila de deshacer
- **Decisión:** la pila vive en la capa de ViewModels y sobrevive a plegar y desplegar, a cambiar de pantalla y a los cambios de configuración. Se vacía al cambiar de archivo activo o al morir el proceso. Guarda como máximo unas 20 entradas y descarta la más antigua. Un cambio externo (nvim, Syncthing) no la vacía: cada entrada se valida al aplicarla (ADR-139) (D-10 de la fase 4).
- **Motivo:** las líneas de una entrada pertenecen a un archivo concreto; un tope evita crecer sin límite y la validación evita deshacer sobre líneas ajenas.

### ADR-142 — «Ver qué pasó» muestra los datos del repositorio tal cual
- **Decisión:** el panel muestra la acción intentada, la línea como estaba y la línea que está ahora en la misma posición de la misma región, o «Ya no existe» si esa posición no tiene línea. No hay búsqueda adicional cuando la línea se movió y además cambió (Q8 de la UI-SPEC de la fase 4; responde la pregunta abierta OQ7 de 04 §8; precisa ADR-100).
- **Descartadas:** buscar la línea movida por contenido parecido para mostrarla.
- **Motivo:** mostrar solo lo que el repositorio sabe evita presentar como «ahora» una línea que no es la misma.

### ADR-143 — Selección del archivo con el selector del sistema y ruta real
- **Decisión:** el primer uso y «Elegir otro» abren el selector de documentos del sistema. La URI devuelta se convierte en una ruta real (proveedor de almacenamiento externo, p. ej. `/storage/emulated/0/...`), que es lo que recibe el repositorio. Una URI que no se puede convertir se rechaza con un mensaje corto y el archivo actual se conserva. Solo se acepta un nombre `.md`, sin distinguir mayúsculas; cualquier otro recibe un mensaje corto y se conserva el archivo actual. Cancelar el selector conserva el archivo actual (D-13 y D-14 de la fase 4; responde la pregunta abierta OQ8 de 04 §8; precisa ADR-008 y ADR-073).
- **Descartadas:** un explorador de archivos propio con vidrio; aceptar también `.markdown`.
- **Motivo:** el repositorio trabaja con rutas y el selector del sistema devuelve `content://`; con el permiso de todos los archivos ya concedido la conversión a ruta es posible.

### ADR-144 — Jerarquía en Pendientes, Terminadas, Migradas y Canceladas (pregunta a)
- **Decisión:** cada lista muestra las entradas que le corresponden por su estado. Un hijo que cumple la lista va precedido por sus ancestros como filas de contexto, cada una con el estilo de su propio estado. Bajo una entrada mostrada solo se muestran los hijos tarea que cumplen la lista; las notas hijas se muestran siempre (generaliza ADR-052; aclara 05 §3.1 y §3.5).
- **Descartadas:** mostrar el subárbol completo de toda entrada de primer nivel que cumple la lista, cada hijo con su estilo de estado.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.
- **Modificada por ADR-264** (en Pendientes, una subtarea `[>]` no se muestra bajo su padre pendiente y un padre `[>]` con un hijo pendiente sigue como fila de contexto (D-06); Terminadas, Migradas y Canceladas muestran solo tareas, con las notas que cuelgan de ellas (D-07).)

### ADR-145 — Terminadas recientes cuenta solo las de primer nivel (pregunta a2)
- **Decisión:** el bloque de terminadas recientes del home cuenta únicamente las tareas `[x]` de primer nivel; cada una lleva debajo sus hijas hechas. El límite de 5 por defecto (ADR-048, ADR-097) se aplica a esas tareas de primer nivel (aclara 05 §3.1).
- **Descartadas:** contar toda tarea `[x]` a cualquier profundidad.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-146 — El filtro por tag y el agrupar por tag evalúan los tags efectivos de cada fila (pregunta b)
- **Decisión:** el filtro y el agrupar por tag evalúan cada fila con sus tags efectivos (propios más los del padre, ADR-085). Un hijo que cumple el filtro cuyo padre no lo cumple trae a su padre como fila de contexto, igual que en ADR-144 (aclara 09 §3.3 y §3.4).
- **Descartadas:** evaluar solo las entradas de primer nivel y mostrar el bloque completo (entrada e hijos) cuando la de primer nivel cumple.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-147 — Formato de la fecha original bajo cada entrada (pregunta c)
- **Decisión:** la fecha original es el texto del heading sin `## ` (por ejemplo `01.Dic.Mar`), seguido de ` · 2025` únicamente cuando el año no es el actual (aclara 05 §3.1 y §3.5).
- **Descartadas:** mostrar siempre el año completo (`01.Dic.Mar.2026`); no mostrar nunca el año.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-148 — Archivo de solo lectura: aviso permanente, lista vacía y escritura desactivada (pregunta d)
- **Decisión:** con un archivo que no es UTF-8 válido se muestra el aviso permanente de solo lectura ([01](01-design.md) §9), la lista vacía y todos los controles de escritura desactivados. `core` no cambia (aclara 04 §3.3).
- **Descartadas:** decodificar de forma tolerante en `core` para mostrar las entradas en solo lectura.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-149 — «Deshacer» en el ritual (pregunta e)
- **Decisión:** el aviso «Deshacer» aparece en el ritual tras migrar, cancelar y marcar como hecha. Deshacer devuelve la tarea a la cola porque la cola se vuelve a proyectar desde el archivo (aclara 06 §3.6 y 10 §3; precisa ADR-046 y ADR-138).
- **Descartadas:** no mostrar el aviso en el ritual.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-150 — Subtareas en la `MigrationCard` (pregunta f)
- **Decisión:** la `MigrationCard` muestra todas las entradas hijas de la tarea, cada una con el estilo de su propio estado y solo de lectura (aclara 10 §3).
- **Descartadas:** mostrar solo las subtareas pendientes (las que viajan al migrar).
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-151 — Orden de la lista de tags y de las secciones de agrupar (pregunta g)
- **Decisión:** la lista de tags disponibles (hoja del filtro y sugerencias del compositor) y las secciones de agrupar por tag se ordenan alfabéticamente por el nombre en MAYÚSCULAS, con comparación independiente del idioma del dispositivo (`Locale.ROOT`). El grupo «sin tag» va siempre al final (aclara 09 §3.3 y §3.4).
- **Descartadas:** orden de primera aparición en el archivo, el más nuevo primero, con «sin tag» al final.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-152 — Las tareas `UNKNOWN` entran en la cola del ritual (pregunta h)
- **Decisión:** la cola del ritual incluye también las tareas `UNKNOWN` de primer nivel con fecha anterior a hoy (aclara 10 §3; aplica ADR-081).
- **Descartadas:** excluir las `UNKNOWN` de la cola.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-153 — Rótulos de tres controles sin texto aprobado (pregunta i)
- **Decisión:** «Aplicar filtro» confirma la hoja del filtro, «Guardar hora» confirma el selector de hora y «Cerrar» cierra el panel de «Ver qué pasó». Se añaden a la tabla de textos de la UI-SPEC de la fase 4.
- **Descartadas:** sin botón de confirmar en el filtro (se aplica al tocar los tags), la hora aplicada al cerrar el selector y el panel cerrado solo con atrás o tocando el velo; rótulos propios del usuario.
- **Motivo:** respuesta del usuario, fase 4 del roadmap.

### ADR-154 — Corrección de seis textos desfasados en `.spec/` (D-12)
- **Decisión:** se corrigen seis textos que contradecían ADRs vigentes, sin cambiar ningún comportamiento: (1) `glossary.md`, fila «Migrar»: la copia va bajo **mañana** (ADR-041); (2) `09-tags.md` §3.1 y §6: los tags efectivos de una hija son los suyos **unidos** a los de su padre (ADR-085); (3) `00-overview.md` §3 y `08-notes.md` §2: las notas de cada día se muestran junto a las tareas visibles de ese día (ADR-090); (4) `glossary.md`, fila «Ritual de migración»: migrar, cancelar o marcar como hecha, salir a medias y «✓ hecho hoy» (ADR-093); (5) `glossary.md`, fila «Widget»: 2x2 como mínimo y redimensionable (ADR-061); (6) `glossary.md`, fila «Copia de migración»: en un día posterior o en el mismo día después de la original (ADR-123).
- **Descartadas:** dejar los textos y seguir solo los ADR.
- **Motivo:** aprobación del usuario, fase 4 del roadmap, 04-CONTEXT D-12.

### ADR-155 — Detalles de la proyección de las listas (planes 04-06)
- **Decisión:** (a) una fila de contexto (p. ej. un padre hecho que se muestra por un hijo pendiente) muestra también sus notas hijas, como cualquier entrada mostrada (aclara ADR-144); (b) las notas de un día solo aparecen en una lista cuando ese día tiene al menos una fila de tarea visible en ella; una entrada con formato incorrecto no cuenta como tarea visible (aclara ADR-090); (c) una `[>]` original se queda en Pendientes solo mientras su copia está en `[ ]`; una copia `UNKNOWN` no la mantiene (aclara ADR-049 y ADR-086); (d) en Notas, una nota que cuelga de una tarea se lista en profundidad 0, porque la profundidad cuenta solo ancestros que son notas (aclara 08 §3); (e) la tabla de [05](05-views.md) §6 es la lista completa de casos límite de las pantallas de tareas (VIEW-03) y ninguna otra clase de caso se implementa.
- **Descartadas:** ocultar las notas hijas de las filas de contexto; que una copia `UNKNOWN` mantenga la original en Pendientes.
- **Motivo:** respuesta del usuario del 2026-12-05 a los puntos abiertos del SUMMARY del plan 04-06; confirma el comportamiento ya implementado.
- **Modificada por ADR-264** (puntos (b) y (c): las notas de un día solo aparecen en Pendientes, y solo las de hoy, también sin tarea ese día (D-01, D-07); la `[>]` original ya no se queda en Pendientes mientras su copia está en `[ ]` (D-06).)

### ADR-156 — Selector de archivo: nombre `.md` exacto y `primary:` vacío
- **Decisión:** (a) un archivo cuyo nombre es exactamente `.md` pasa la puerta del selector, porque «termina en `.md`»; (b) un identificador `primary:` con el resto vacío se rechaza como «no es Markdown» (`NotMarkdown`) y no como «no es una ruta local» (`NotLocal`): resuelve a la raíz del almacenamiento, que no es un archivo `.md`, y el usuario ve el mensaje «Elige un archivo .md.» (precisa ADR-143).
- **Descartadas:** rechazar un archivo llamado solo `.md`; tratar `primary:` vacío como `NotLocal`.
- **Motivo:** respuesta del usuario del 2026-12-05 a las preguntas del SUMMARY del plan 04-07; confirma el comportamiento ya implementado.

### ADR-157 — `switchFile`: mismo archivo sin estado cargado y comparación de rutas
- **Decisión:** (a) elegir la ruta del archivo activo cuando el repositorio no está en estado cargado (`NotFound`, `ReadOnly` o `ReadFailed`) vacía la pila de deshacer y vuelve a leer el archivo, para que el usuario pueda recuperarse volviendo a elegirlo; solo un archivo cargado cuenta como «ya es el activo» y no hace nada; (b) la comparación entre la ruta nueva y la activa es exacta, carácter a carácter, sin canonicalizar: dos escrituras de la misma ruta (barra final, enlace simbólico, mayúsculas distintas) cuentan como archivos distintos y provocan el cambio (precisa ADR-141 y ADR-143).
- **Descartadas:** tratar como «ya activo» cualquier estado con la misma ruta; canonicalizar las rutas antes de compararlas.
- **Motivo:** respuesta del usuario del 2026-12-05 a las preguntas 1 y 2 del SUMMARY del plan 04-09; confirma el comportamiento ya implementado.

### ADR-158 — Tags disponibles y filtro: qué entradas cuentan y qué filas son contexto
- **Decisión:** (a) la lista de tags disponibles cuenta solo las entradas `Task` y `Note`; un tag que solo aparece en una `MalformedEntry` o en entradas sin fecha no se lista (precisa 09 §3.2); (b) al filtrar Notas, una nota hija que cumple el filtro cuyo padre no lo cumple trae a su padre como fila de contexto (aplica ADR-146 a Notas); (c) las filas de contexto de la lista de origen nunca cumplen el filtro por sí mismas: se conservan solo cuando un descendiente conservado las necesita (precisa ADR-146).
- **Descartadas:** listar los tags de entradas mal formadas o sin fecha.
- **Motivo:** respuesta del usuario del 2026-12-05 a las preguntas 2 a 4 del SUMMARY del plan 04-08. Implementado en el plan 04-12: `availableTags` ignora las entradas sin fecha.

### ADR-159 — «Entradas hijas» de la `MigrationCard` son solo las directas
- **Decisión:** la `MigrationCard` muestra las hijas directas de la tarea (un nivel); las nietas no aparecen en la tarjeta, aunque viajen con su padre al migrar (precisa ADR-150).
- **Descartadas:** mostrar todo el subárbol de la tarea.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 1 de «Judgment calls» del SUMMARY del plan 04-08; 03 distingue «hija» de «nieta».

### ADR-160 — El compositor bloquea los tags que `core` no acepta
- **Decisión:** si el campo de tags tiene un nombre con caracteres fuera de `[A-Za-z0-9_]` (p. ej. `año`), o el texto es solo un prefijo de tag (`$A: `), el compositor bloquea la confirmación con un error en línea en el campo de tags que nombra los caracteres permitidos; no se escribe nada y la hoja sigue abierta. El texto exacto del mensaje se fija en el plan 04-14 (implementa 03 §3.7 y ADR-085 en la UI; precisa ADR-055).
- **Descartadas:** quitar en silencio los caracteres no admitidos; solo desactivar el botón de confirmar sin explicar; dejar que `core` rechace con un `Rejected` indistinguible.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 3 del SUMMARY del plan 04-09; implementado en el plan 04-14.
- **Modificada por ADR-243** (un tag no válido sin confirmar ya no bloquea la confirmación: el error aparece al intentar crearlo; el del texto que es solo un prefijo de tag sigue igual).

### ADR-161 — `createChild` fuera del modelo o sobre una línea que no es entrada
- **Decisión:** `createChild` con un índice fuera del modelo o que no apunta a una entrada devuelve `RolledBack("NOT_FIRST_LEVEL")` sin escribir, en lugar de lanzar una excepción (aclara 07 §6, «Hija de una subtarea»). Los demás casos de uso (`editEntry`, `convertNoteToTask`, las correcciones de formato) mantienen la precondición de `core`: quien llama pasa índices del modelo mostrado.
- **Descartadas:** lanzar la excepción de precondición de las fábricas de `Actions` de `core`.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 4 del SUMMARY del plan 04-09; confirma el comportamiento ya implementado.

### ADR-162 — Acciones de TalkBack «Desmigrar» y «Descancelar»
- **Decisión:** una fila `[>]` expone la acción personalizada de TalkBack «Desmigrar» (equivale al swipe a la derecha que des-migra) y una fila `[-]` o `[/]` expone «Descancelar» (equivale al swipe a la izquierda que des-cancela). Se suman a «Migrar» y «Cancelar» de las filas pendientes y `UNKNOWN` (aclara 06 §3.2 y §3.3; las demás filas no tienen acción personalizada, ADR-137).
- **Descartadas:** dejar sin alternativa accesible los toggles inversos.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 1 del SUMMARY del plan 04-10; implementado en el plan 04-13.
- **Rótulos:** «Desmigrar» y «Descancelar» se añaden a la tabla de textos de la UI-SPEC de la fase 4.

### ADR-163 — Plegar o desplegar a mitad de un swipe cancela el gesto
- **Decisión:** abrir o cerrar el plegable (o cambiar el tamaño de la ventana) con un swipe en curso cancela el gesto sin escribir nada, según 14 §6. La regla ya estaba en el spec; esta decisión confirma que rige para el swipe de las filas de la fase 4 (aclara 06 §6).
- **Descartadas:** dejar que las anclas sigan el ancho nuevo con el gesto aún activo.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 2 del SUMMARY del plan 04-10; implementado en el plan 04-13.

### ADR-164 — Solo migrar vibra al confirmar un swipe
- **Decisión:** de las acciones de swipe, solo MIGRATE reproduce un háptico de confirmación (`haptic.migrate`). Des-migrar, cancelar y des-cancelar no lo tienen, y las acciones de TalkBack tampoco vibran. El háptico de umbral (`haptic.swipeThreshold`) al arrastrar no cambia (aclara 01 §8 y 06 §7).
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 5 del SUMMARY del plan 04-10: la tabla de hápticos de 01 §8 solo lista migrar.

### ADR-165 — Raya horizontal del cancelado y nada de relleno en textos vacíos
- **Decisión:** (a) el círculo de una tarea cancelada (`[-]` y `[/]`) lleva una raya **horizontal**; el mismo trazo sirve de icono de cancelar en el fondo del swipe (aclara 01 §7, `CancelledIndicator`); (b) una fila con la etiqueta de fecha vacía no dibuja esa línea y una fila con el texto vacío no dibuja texto: no hay fecha ni texto de relleno.
- **Descartadas:** raya diagonal; un texto o una fecha de relleno.
- **Motivo:** respuesta del usuario del 2026-12-05 a las preguntas 3 y 6 del SUMMARY del plan 04-10.

### ADR-166 — El riel y el «+» reaparecen al detenerse el scroll
- **Decisión:** el riel y el «+» reaparecen cuando el scroll se detiene, como dicen 14 §3.3 y ADR-091; no se quedan ocultos tras un tiempo sin actividad.
- **Descartadas:** mantenerlos ocultos después de quedarse quieta la lista.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 1 del SUMMARY del plan 04-11; el texto del plan que decía lo contrario se resolvió a favor del spec.
- **Ampliada por ADR-225** (la cápsula, los círculos, el «+» y el menú «Más» también reaparecen al detenerse el scroll).

### ADR-167 — Menú de pantallas: solo los bordes definidos, anclaje y velo
- **Decisión:** (a) el menú de pantallas implementa únicamente los bordes de la UI-SPEC (entradas fijas, filas de 48 dp, desplazable con fuente grande y «atrás» lo cierra primero); no hay gesto de deslizar para cerrar el panel (LAY-02); (b) el panel se ancla en el borde final inferior de la pantalla y puede solapar el riel en una pantalla estrecha; el velo es negro con alfa 0,32 (precisa 14 §3.2).
- **Descartadas:** un swipe para cerrar el panel.
- **Motivo:** respuesta del usuario del 2026-12-05 a las preguntas 2 y 3 del SUMMARY del plan 04-11.
- **Sustituida por ADR-223** (el menú de pantallas se quita; el menú «Más» conserva el velo negro con alfa 0,32 y el toque de fuera solo lo cierra).

### ADR-168 — Feedback de pulsación en el riel
- **Decisión:** al pulsar un botón del riel, ese botón escala a `press.scale` (0,96) y el riel entero aumenta su brillo (`press.brighten`) (precisa 01 §8).
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 5 del SUMMARY del plan 04-11.
- **Modificada por ADR-222** (la pulsación pasa a cada segmento, círculo, «+» y opción de «Más», con `press.scale.control` 0,92; ADR-227 y ADR-229).

### ADR-169 — Un fotograma de título sobre filas previas al cambiar de pantalla
- **Decisión:** al cambiar de pantalla, que durante un fotograma el título nuevo se vea sobre las filas de la pantalla anterior es aceptable y no se corrige; la proyección sigue derivándose de forma asíncrona y no se obliga a que cada proyección lleve su pantalla.
- **Descartadas:** hacer que la proyección lleve su pantalla para evitar ese fotograma.
- **Motivo:** respuesta del usuario del 2026-12-05 a la pregunta 6 del SUMMARY del plan 04-11; la proyección es rápida.

### ADR-170 — El margen inferior de la lista cubre el «+» y el riel apilado encima
- **Decisión:** el margen inferior del contenido de la lista es la altura del riel, el hueco entre riel y «+» (`space.sm`), la altura del «+», `space.lg` y el inset de la barra de navegación, de modo que ni el «+» ni el riel tapan las últimas filas (precisa 14 §4 y la UI-SPEC, Spacing; la UI-SPEC solo contaba el «+»). Como ese margen forma parte del contenido desplazable, una lista corta puede necesitar scroll y entonces el riel y el «+» se ocultan al desplazarse hacia abajo (LAY-03).
- **Descartadas:** margen solo del «+», que dejaba el riel sobre las últimas filas.
- **Motivo:** corrección pedida por el usuario el 2026-12-05 para el plan 04-12; implementada con una prueba en `ShellLayoutTest`.
- **Modificada por ADR-225** (el margen inferior deja libre el «+», no un riel apilado; margen final de unos 64 dp en el texto de las filas).

### ADR-171 — Listas de la fase 4: carga, separación, avisos y ajustes iniciales (plan 04-12, puntos 27 a 31)
- **Decisión:** (27) el repositorio no vuelve a publicar `Loading` en una recarga posterior a la primera lectura: la barra de carga discreta de 01 §9 sale solo en el primer arranque y una recarga conserva las filas sin parpadeo (01 §8); (28) las filas no llevan hueco entre sí ni entre las pendientes y el bloque de terminadas recientes; (29) los `Banner` empujan la lista hacia abajo: el margen superior de la lista sigue a la pila de avisos, de modo que el título baja mientras hay un aviso y vuelve al quitarse; (30) hasta que el almacén de preferencias emite su primer valor, los ajustes valen los de `AppSettings()` y durante un fotograma el home puede mostrar 5 terminadas y las notas activadas aunque lo guardado sea otra cosa; no se espera al valor guardado; (31) confirma ADR-170: como el margen inferior forma parte del contenido desplazable, una lista corta puede necesitar scroll solo por ese margen y entonces el riel y el «+» se ocultan al desplazarse hacia abajo, igual que en cualquier lista.
- **Descartadas:** publicar `Loading` durante una recarga lenta (y fijar cuánto es «lenta»); un hueco `space.xs` entre filas y `space.lg` antes del bloque reciente; banners que se desplazan con la lista; esperar a los ajustes guardados antes del primer fotograma; mantener el riel visible cuando solo el margen hace desplazable la lista.
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las preguntas abiertas 1 a 5 del SUMMARY del plan 04-12; confirma lo implementado. (28) es provisional hasta la fase de pulido visual (ADR-178).
- **Modificada por ADR-248** (2026-12-11: bloques en el inicio y filas en tarjetas, [05](05-views.md) §3.1.1).

### ADR-172 — Avisos, deshacer descartado y panel «Ver qué pasó» (plan 04-13, puntos 32 a 39)
- **Decisión:** (32) el banner «No se aplicó el cambio» no tiene cierre propio: cerrar el panel «Ver qué pasó» (Cerrar, atrás o velo) cierra solo el panel y el banner se queda hasta que lo reemplaza una escritura descartada más nueva o muere el proceso; (33) un deshacer descartado (`UndoDiscarded`) muestra solo el mensaje «No se pudo deshacer: esas líneas cambiaron por fuera.» y el siguiente ofrecimiento, sin banner ni «Ver qué pasó»; (34) ese mensaje y el siguiente ofrecimiento de «Deshacer» se muestran uno tras otro, no a la vez; (35) hay un solo aviso a la vez y gana el más nuevo: un fallo o un «copia conservada» reemplaza un aviso de deshacer (su entrada sigue en la pila y solo desaparece el ofrecimiento) y un ofrecimiento nuevo reemplaza un mensaje; los mensajes duran lo mismo que el de deshacer, unos 5 s (más con el tiempo de accesibilidad); (36) el panel «Qué se intentó» nombra la acción con el texto que ya fija la UI-SPEC para cada tipo de acción (Agregar tarea o nota, Añadir subtarea o subnota, Marcar como hecha o pendiente, Cancelar, Descancelar, Guardar cambios, Convertir en tarea, Borrar, Corregir encabezado, Pasar a nivel superior, Hacer subtarea de la anterior, Migrar, Desmigrar, Deshacer), seguido de la línea objetivo tal cual; (37) el aviso va abajo al inicio, alineado por abajo con la pila del «+» y el riel y con margen final que lo deja libre del «+»: junto a la pila, no apilado encima (precisa el [DEFAULT] de la UI-SPEC); (38) el aviso, el banner y el panel aparecen y desaparecen sin animación de entrada ni salida; es provisional (ADR-178); (39) una fila que sale de una lista se lleva durante un fotograma las filas anidadas bajo ella, antes de que llegue la proyección (un padre completado oculta de inmediato a sus hijas pendientes).
- **Descartadas:** quitar el banner al cerrar el panel, por tiempo o con otro control; mostrar banner y «Ver qué pasó» en un deshacer descartado; mostrar advertencia y siguiente ofrecimiento a la vez; mostrar solo la línea objetivo en «Qué se intentó»; flotar el aviso encima de la pila del «+».
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las preguntas abiertas 1 a 8 del SUMMARY del plan 04-13; confirma lo implementado.

### ADR-173 — Compositor, hoja de edición y problemas de formato (plan 04-14, puntos 40 a 48)
- **Decisión:** (40) el texto del error de tags de ADR-160 es «Los tags solo admiten letras A-Z sin acentos, dígitos y _.» y es el definitivo; se muestra igual cuando el texto es solo un prefijo de tag (`$A: `); (41) la hoja de edición muestra y guarda los tags propios de la entrada: los heredados de su padre no se escriben en la línea de una hija (ADR-085); (42) una entrada mal formada solo ofrece las correcciones de 03 §3.9: no se edita ni se borra hasta corregirla; (43) tras la última corrección, la lista de problemas de formato sigue abierta y vacía (el banner desaparece) y no se cierra sola; (44) «Agregar tarea», «Agregar nota» y «Guardar cambios» incluyen como un tag más, en mayúsculas, el texto que sigue escrito en el campo de tags sin confirmar; (45) el compositor de hijas reutiliza «Agregar tarea» o «Agregar nota» según el tipo elegido y no lleva título; (46) cerrar una hoja con el velo o atrás descarta lo escrito sin pedir confirmación; (47) un Enter de teclado físico confirma en el campo de texto (07 §4) y confirma el tag escrito en el campo de tags, el «Listo» del teclado en pantalla solo oculta el teclado, y con el campo de tags vacío se sugieren todos los tags aún no elegidos; (48) la hoja de edición, las correcciones y la lista de formato crecen desde el centro inferior (el compositor, desde la esquina del «+»), con escala inicial 0,8 (valor del `ScreensMenu`), velo 0,32, sin ancho máximo con el teléfono desplegado (D-05; el panel «Ver qué pasó» se limita a 560 dp) y «Quitar» como etiqueta de clic de un chip elegido; estos valores de movimiento y geometría son provisionales (ADR-178).
- **Descartadas:** otra frase propia para el prefijo de tag; mostrar los tags efectivos en la hoja; editar o borrar entradas mal formadas antes de corregirlas (exigiría cambiar `core`); cerrar sola la lista de formato; pedir confirmación al descartar texto; que el «Listo» del teclado confirme.
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las preguntas abiertas 1 a 9 del SUMMARY del plan 04-14; confirma lo implementado y cierra la pregunta abierta de 07 §8 sobre el texto del error (ADR-160).
- **Resuelto (punto 49):** decisión del usuario del 2026-12-05, tomada al cerrar el plan 04-21: el aviso «Deshacer» sigue el orden de capas de la UI-SPEC (aviso, velo y, encima, menú y hojas) y se dibuja por debajo del velo y de las hojas mientras hay una hoja abierta, no encima. Implementado en el commit `9345e54`: las pantallas de entradas y la de solo lectura dibujan el aviso de deshacer antes que las hojas; los mensajes (por ejemplo un fallo de escritura que se cuenta con la hoja abierta) siguen dibujándose después de las hojas, porque la decisión solo nombra a «Deshacer». Prueba: `SheetsFlowTest.theUndoNoticeIsDrawnBelowTheScrimWhileASheetIsOpen`.
- **Sustituida en parte por ADR-235** (punto 48: el origen en el centro inferior o en la esquina del «+» y la escala inicial 0,8 de las hojas se cambian por el morph desde el elemento que las abre; el velo, los anchos y lo demás siguen; [18](18-morph-transitions.md)).
- **Modificada por ADR-239** (punto 47: las sugerencias y los chips del campo de tags pasan a una fila de píldoras).
- **Sustituida en parte por ADR-243** (punto 44: lo escrito en el campo de tags sin confirmar ya no es un tag; se descarta; y punto 47: el «Listo» del teclado en pantalla, en el campo de tags, también confirma el tag).

### ADR-174 — Filtro y agrupación por tag (plan 04-15, puntos 50 a 58)
- **Decisión:** (50) «Quitar filtro» limpia solo el filtro y deja el modo agrupar como está; (51) la única forma de salir del modo agrupar es el interruptor «Agrupar por tag» de la hoja del filtro, y el punto del riel y la fila de chips se refieren solo al filtro; (52) con un archivo sin tags, la hoja muestra sus rótulos, las áreas Incluir y Excluir vacías, sin texto, y el interruptor; (53) los segmentos se rotulan «Y (todos)» y «O (alguno)» y la fila de chips muestra «Y» u «O» a secas entre los tags incluidos; (54) tocar un chip de la fila lo quita (etiqueta de clic «Quitar», sin glifo de x), como los tags elegidos del campo de tags; (55) el segmento Y u O elegido usa el rol `selection`, no el acento, porque la lista del acento de la UI-SPEC sigue cerrada; (56) en la hoja, un tag sin elegir es el chip con contorno del color del tag y texto `textPrimary`, uno elegido es el `TagChip` relleno, y una cabecera de sección es texto `type.label` en el color del tag («sin tag» en `textSecondary`); la legibilidad del color del tag como texto en el tema claro se juzga en la prueba en dispositivo y es provisional (ADR-178); (57) la hoja crece desde el extremo inferior final (`PlusOrigin`), porque el riel y el «+» comparten esa esquina; (58) los chips de la fila van en este orden: los tags incluidos en el orden del conjunto del filtro (el de `availableTags` al aplicar desde la hoja), luego los NO y al final «Quitar filtro».
- **Descartadas:** que «Quitar filtro» apague también el modo agrupar; un indicador propio del modo agrupar; un glifo de x en los chips; el acento en el segmento del filtro; otro orden de chips.
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las preguntas abiertas 1 a 9 del SUMMARY del plan 04-15; confirma lo implementado.
- **Sustituida en parte por ADR-235** (punto 57: el filtro de un panel ya no crece desde la esquina del «+»: es un popover anclado a su círculo; [18](18-morph-transitions.md); decisión del usuario del 2026-12-09).
- **Modificada por ADR-264** (puntos (50), (54) y (58): «Quitar filtro» quita el día y los tags y deja la agrupación como está; el chip del día se quita tocándolo y va el primero de la fila, antes de los tags (D-17; [09](09-tags.md) §3.3).)

### ADR-175 — Ritual de migración: cierre, avisos, orden y hápticos (plan 04-16, puntos 59 a 68)
- **Decisión:** (59) el mensaje «Ritual completado» reemplaza al aviso vigente: la última decisión de un ritual completado no se puede deshacer desde la UI (su entrada queda en la pila, pero nada la ofrece); los avisos de las decisiones anteriores sí salen durante el ritual (precisa ADR-149 y 10 §3, paso 7; resuelve la duda que dejó el SUMMARY del plan 04-02); (60) un aviso que sigue visible cuando el usuario sale con «Salir» o atrás se queda en Pendientes hasta su fin normal, porque pertenece al `AppViewModel`; (61) los botones van, de izquierda a derecha, Hecha, Cancelar, Migrar (Migrar y Cancelar contiguos en el extremo final); (62) el círculo reproduce solo `haptic.ritualDecision` (el háptico de marcar se silencia en la tarjeta), los botones lo reproducen y un swipe reproduce además los hápticos del swipe de la fila (umbral y, en Migrar, `haptic.migrate`); (63) las hijas de la tarjeta muestran solo la marca de estado y el texto, tachado y atenuado si son hechas o canceladas, sin chips de tags ni fechas (sus tags efectivos repetirían los del padre); las notas y las hijas mal formadas se muestran como texto plano; (64) el fondo del swipe detrás de la tarjeta es el de la fila (`radius.row`) bajo una tarjeta de `radius.sheet`, así que las esquinas pueden no coincidir; es provisional (ADR-178); (65) sobre el ritual, el banner de descarte va bajo «Salir» arriba y el aviso abajo al inicio, sobre los botones; (66) mientras se carga el archivo, el ritual muestra solo «Salir», sin tarjeta ni indicador; (67) `ritualDoneToday` se reevalúa cada vez que se abre el menú o cambia la fecha guardada: un cambio de día con el menú abierto no cambia la marca hasta la siguiente apertura; (68) los resultados de las decisiones llegan por un flujo con búfer y sin repetición: un resultado emitido justo cuando el ritual no está compuesto (cambio de configuración a mitad de una escritura) no sale como aviso ni banner; la escritura y la cola no se ven afectadas (limitación aceptada de un caso extremo; no cambia 04 §3.5).
- **Descartadas:** que el mensaje de cierre y «Deshacer» convivan o que se ofrezca el deshacer en Pendientes; quitar el aviso al salir; otro orden de botones; repetir los resultados con un flujo con repetición.
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las preguntas abiertas 1 a 10 del SUMMARY del plan 04-16; confirma lo implementado.

### ADR-176 — Configuración y selector de archivo (plan 04-17, puntos 69 a 84)
- **Decisión:** (69) «vidrio a pantalla completa» es una superficie `glass.blur.sheet` de esquinas rectas que llena la ventana sobre el fondo liso, con el contenido desplazándose dentro y los insets de estado y navegación fuera del scroll; no hay nada detrás que desenfocar ni valor de forma en el spec, y es provisional (ADR-178); (70) no hay botón de volver ni texto «Cerrar»: solo atrás del sistema; (71) «Modo zurdo» y «Mostrar notas en las listas» son una fila con interruptor cuya etiqueta es el nombre de la sección (`type.entry`), y las secciones con varios controles llevan un subtítulo `type.label`; (72) los 14 muestrarios no tienen nombre hablado y los botones del selector de cantidad se leen «-» y «+»: no se inventa texto de accesibilidad; (73) un reciente no disponible se atenúa (`textDim`), no se puede pulsar y lleva «Quitar»; no hay texto «No disponible»; (74) un reciente muestra la ruta completa, con elipsis en el medio y en una línea, no el nombre del archivo; el archivo activo figura también el primero de los recientes y tocarlo no hace nada (ADR-157); (75) «Conceder acceso» se muestra siempre, también con el estado «Concedido»; (76) la línea de notificaciones bloqueadas sigue a `areNotificationsEnabled()`: en Android 13 y posteriores también aparece antes de la primera petición de `POST_NOTIFICATIONS`, con «Conceder»; (77) si se deniega el permiso, el interruptor se queda activado en lo guardado y aparece la línea de bloqueo; (79) `MainActivity` muestra Automático y Mauve hasta que el almacén emite su primer valor, así que un tema o acento guardado puede mostrar un fotograma de los valores por defecto; (80) en un teléfono sin la pantalla de «todos los archivos» por aplicación se traga `ActivityNotFoundException` y no se abre nada, sin alternativa; (81) la configuración se muestra en cualquier estado del repositorio, también con el archivo ausente o sin permiso, para poder reemplazarlo desde ella; (82) el aviso de una selección rechazada se borra solo tras el tiempo de los avisos, y salir y volver a entrar a la configuración dentro de ese tiempo lo vuelve a mostrar (el ViewModel es de la actividad); (83) un URI sin identificador de documento o sin autoridad se cuenta como «no local» (D-13) y solo ambos nulos es cancelar (ADR-143); (84) el selector ofrece sus tipos, pero la única compuerta posterior es el nombre `.md` (D-14): un proveedor que informa otro tipo para un `.md` real se acepta.
- **Descartadas:** un botón o texto de volver; nombres hablados inventados para muestrarios y botones; un texto «No disponible»; ocultar «Conceder acceso» cuando está concedido; apagar el interruptor tras una negativa; un fallback cuando falta la pantalla por aplicación.
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las preguntas abiertas 1 a 9 y 11 a 16 del SUMMARY del plan 04-17; confirma lo implementado.
- **Modificada por ADR-209** (punto 74: los recientes muestran el nombre del archivo y no la ruta completa).
- **Modificada por ADR-245** (2026-12-11: flecha atrás en la configuración; «Administrar» con el permiso de almacenamiento concedido).
- **Resuelto (punto 78):** decisión del usuario del 2026-12-05, tomada al cerrar el plan 04-21: el dial del selector de hora no usa el acento (la lista de usos del acento de la UI-SPEC es cerrada) y usa roles neutros. Implementado en el commit `a992a78`: el dial y la fila de hora y minuto usan `surface` y `textPrimary`, y la hora o el minuto elegidos y la aguja usan `selection`, el rol de los demás estados elegidos neutros (ADR-174 punto 55); el botón «Guardar hora» no cambia (ADR-153). Prueba: `TimePickerRolesTest`. Su aspecto es provisional hasta la fase de pulido visual (ADR-178).
- **Modificada por ADR-264** (punto (71): la etiqueta «Mostrar notas en las listas» pasa a «Mostrar las notas de hoy en Pendientes» (D-11; [15](15-settings.md) §4).)

### ADR-177 — Pantallas de estado y primer uso (plan 04-18, puntos 85 a 96)
- **Decisión:** (85) los botones de las tarjetas son neutros: el primario relleno con `surface` y contorno `overlay`, el secundario solo con contorno; no llevan acento, porque la lista de la UI-SPEC es cerrada; (86) el «+» desactivado (solo lectura) lleva el icono en `textDim`, sin clic ni feedback de pulsación, y el tinte de acento del círculo no cambia; es provisional (ADR-178); (87) la lista de solo lectura no tiene texto de vacío: solo el título, porque no existe texto aprobado y el de Pendientes invitaría a escribir en un archivo que no se puede escribir (precisa ADR-148); (88) el shell de solo lectura conserva el riel (Pantallas, Filtrar, Configuración) para poder abrir la configuración y cambiar de archivo; la hoja del filtro abre sobre una lista vacía y sin tags; el menú de pantallas funciona para las cinco listas y su entrada del ritual solo cierra el menú (el ritual necesita un archivo cargado); el título es el de la pantalla mostrada (Pendientes si lo último abierto fue el ritual o la configuración); no se muestran los banners de `.sync-conflict` ni de formato; (89) en el primer uso, el paso 1 queda desactivado, no oculto, al conceder el acceso; no hay rótulos «Paso 1» y «Paso 2» ni pista bajo el paso 2 desactivado, y el cuerpo es el texto de la UI-SPEC; (90) cada tarjeta tiene solo los botones que dice el plan: sin permiso, «Conceder acceso» (al volver de la pantalla del sistema se vuelve a comprobar solo); archivo no encontrado, «Elegir otro» más los recientes, sin «Reintentar»; error de lectura o escritura, «Reintentar», sin «Elegir otro»; una selección rechazada deja la tarjeta como está y muestra el mensaje del selector como aviso; (91) en «No se encontró el archivo» solo se ofrecen los recientes disponibles, cada uno en una fila de 48 dp con la ruta completa y elipsis en el medio, sin «Quitar» (eso es de la configuración) y sin más tope que los 5 que guarda el repositorio; (92) la tarjeta ocupa el ancho de la ventana menos `space.lg`, sin ancho máximo con el teléfono desplegado y sin scroll con una fuente muy grande; es provisional (ADR-178); (93) el mensaje de una selección rechazada en las pantallas de estado se muestra abajo al inicio, como en la configuración; (94) el acceso se lee en dos sitios: el repositorio decide `NoPermission` en cada arranque o refresco y la copia de la UI (`storageGranted`) se refresca solo en `ON_RESUME`, así que un permiso concedido sin que la app salga de primer plano (ventana de ajustes en pantalla dividida) se ve en la siguiente reanudación; (95) elegir un archivo válido cuando el permiso se revocó entretanto pasa por `switchFile` y muestra la tarjeta de sin permiso, sin mensaje específico; (96) el criterio «Existen todos los estados de §9» de 01 §11 se queda sin marcar: cada estado tiene pantalla y prueba, pero la verificación visual de §11 es de la fase de pulido visual y de la prueba en dispositivo (plan 04-19).
- **Descartadas:** el acento en el botón primario de las tarjetas; quitar también el tinte del «+» desactivado; copiar el vacío de Pendientes a la lista de solo lectura; «Reintentar» en el archivo no encontrado o «Elegir otro» en el error de lectura; «Quitar» en la tarjeta de archivo no encontrado; marcar ahora el criterio de 01 §11.
- **Motivo:** respuesta del usuario del 2026-12-05 («ok para mantener 27-92») a las 12 preguntas abiertas del SUMMARY del plan 04-18 (numeradas 85 a 96 por trazabilidad); confirma lo implementado.
- **Modificada por ADR-222** (punto 88: en solo lectura se conservan la cápsula, los círculos y la barra lateral en lugar del riel; la opción del ritual de «Más» solo cierra el menú).

### ADR-178 — Lo visual y de movimiento de la fase 4 es provisional hasta la fase de pulido visual
- **Decisión:** los puntos 28 (sin hueco entre filas), 38 (sin animación de entrada ni salida del aviso, el banner y el panel), 48 (movimiento y geometría de las hojas), 56 (legibilidad del color del tag como texto en tema claro), 64 (esquinas del fondo del swipe del ritual), 69 (aspecto del vidrio a pantalla completa de la configuración), 86 (aspecto del «+» desactivado) y 92 (tamaño de la tarjeta de estado) se quedan como están implementados y se revisarán en la fase de pulido visual (fase 8 del plan de GSD, fase 7 del roadmap de `.spec/`, «Frosted glass y pulido visual»), contra 01 §8 y §11. Es una nota de aplazamiento, no un requisito nuevo: no cambia la tabla de animaciones de 01 §8 ni marca ningún criterio de aceptación.
- **Descartadas:** completar ahora las animaciones y el pulido visual en la fase 4.
- **Motivo:** el usuario dijo el 2026-12-05 que el pulido visual y las animaciones corresponden a la fase de «Frosted Glass and Visual Polish».
- **Sustituida en parte por ADR-235** (puntos 38, solo el panel «Ver qué pasó», y 48: su movimiento deja de ser provisional y pasa al morph de [18](18-morph-transitions.md). El aviso y el banner siguen como están).
- **Modificada por ADR-248** (2026-12-11: bloques en el inicio y filas en tarjetas, [05](05-views.md) §3.1.1).

### ADR-179 — Nombres de código de la fase 4
- **Decisión:** el glosario ([glossary.md](glossary.md)) declara sus nombres como propuestas y pide registrar aquí cualquier cambio. En la fase 4 quedaron así: «Pendientes (home)», de `PendingScreen` / `HomeScreen` a `Screen.Home` (el valor `Screen.Entries(ListScreen.PENDIENTES)`, dibujado por `EntriesScreen`); «Pantalla exterior», de `CoverLayout` / `compact` a `Shell` (la estructura de lista a pantalla completa, riel y «+» de 14 §3.1; no hay un tipo `compact` porque la fase 4 construye un solo diseño); «Botón agregar», de `AddButton` / `AddFab` a `AddButton`; «Ritual de migración», de `MigrationRitual` y `MigrationScreen` a `RitualScreen` (la pantalla) y `RitualViewModel` (la cola y las decisiones). Los demás nombres de la fase coinciden con el glosario y no cambian: `ActionRail`, `ScreensMenu`, `GlassBackend`, `GlassSurface`, `UndoSnackbar`, `TagFilter`, `recentFiles` y `leftHanded`.
- **Descartadas:** renombrar las clases del código para que coincidan con las propuestas del glosario; cambiar ahora los nombres del glosario de «Pantalla interior», el widget, el tile y «Compartir», que se implementan en fases posteriores.
- **Motivo:** convención del glosario: los nombres se fijan al implementar.

### ADR-180 — Accesibilidad de la fase 4: ruta del selector, títulos hablados, controles de configuración y estados (revisión de código, WR-06, WR-08, WR-09, WR-10)
- **Decisión:** (97) WR-06: los identificadores de documento con un prefijo distinto de `primary` (por ejemplo `home:`) se siguen convirtiendo como hasta ahora, sin cambio; no se añade soporte de perfiles secundarios de usuario (`primary` sigue siendo `/storage/emulated/0`); la comprobación de existencia de `switchFile` se queda: una ruta convertida que no existe se rechaza con el mensaje de «no local» (D-13) y no cambia el archivo activo, los recientes ni la pila de deshacer; (98) WR-08: el título hablado (`paneTitle`) de cada superficie es su nombre visible que ya existe en la UI-SPEC: hoja de creación, el rótulo de su botón de confirmar, que sigue el interruptor («Agregar tarea» o «Agregar nota»); hoja de edición, «Guardar cambios» (con una entrada mal formada, «Corregir»); hoja de correcciones de una entrada mal formada, «Corregir»; confirmación de corregir encabezado, «Corregir encabezado»; lista de formato, «Problemas de formato»; hoja del filtro, «Aplicar filtro»; selector de hora, «Guardar hora»; menú de pantallas, «Pantallas» (el nombre de su botón del riel); panel «Ver qué pasó», «Ver qué pasó»; los velos de hojas, menú y panel son botones con la etiqueta «Cerrar»; (99) WR-09: los botones del selector de terminadas recientes se leen «Reducir terminadas recientes» y «Aumentar terminadas recientes»; los muestrarios del acento conservan sus nombres en inglés de Catppuccin (01 §4.1), sin traducir; el botón de hora de cada notificación se lee «{rótulo del tipo} {hora}» (por ejemplo «Revisión de la noche 19:00»); esto sustituye al punto 72 de ADR-176 (ya no es cierto que estos controles no tengan nombre hablado); (100) WR-10: el estado de una tarea se lee junto al texto de su fila con los nombres de 03 §3.2: Pendiente, Hecha, Migrada, Cancelada y Desconocido; el indicador conserva la etiqueta de su acción y las notas no tienen estado hablado.
- **Descartadas:** convertir `home:` en `Documents` del almacenamiento principal o rechazar los prefijos desconocidos; soporte de perfiles secundarios; títulos hablados inventados; otra etiqueta para los velos; traducir los nombres del acento; leer el número del selector de terminadas recientes como una frase.
- **Motivo:** respuesta del usuario del 2026-12-05 a las propuestas de la revisión de código de la fase 4 para WR-06, WR-08, WR-09 y WR-10 (`04-REVIEW-FIX.md`, «Needs user decision»); acepta las cuatro tal como se propusieron. No cambia qué líneas toca una escritura.
- **Modificada por ADR-223** (punto 98: el título hablado del menú pasa de «Pantallas» a «Más»).

### ADR-181 — Vista de un día
- **Decisión:** tocar un día de «Fechas» en el panel izquierdo abre una vista de un día en el panel derecho. Muestra todas las entradas válidas de ese día en el orden del archivo, como en el `.md` (pendientes, hechas, migradas, canceladas, desconocidas y notas), cada fila con el estilo de su propio estado y los hijos bajo su padre. Su título es la etiqueta del día en el formato de ADR-147 (`01.Dic.Mar`, más ` · AAAA` cuando el año no es el actual). Es un valor nuevo de `Screen` (por ejemplo `Screen.Day(date)`), no un filtro de una de las cinco listas.
- **Descartadas:** la pantalla actual limitada a ese día; Pendientes limitadas a ese día.
- **Motivo:** decisión D-01 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.

### ADR-182 — La vista de un día es interactiva y «+» crea bajo hoy
- **Decisión:** la vista de un día es totalmente interactiva: las mismas `TaskRow` y `NoteRow`, el toque del círculo, los swipes, la hoja de edición, borrar y deshacer que las listas ([06](06-task-actions.md), [08](08-notes.md)). El filtro de tags del riel también aplica a ella, por pantalla como cualquier lista ([09](09-tags.md)). El «+» sigue creando bajo **hoy**, no bajo el día elegido (`00-overview.md` excluye otras fechas).
- **Descartadas:** acciones sí y filtro no; solo lectura.
- **Motivo:** decisión D-02 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.

### ADR-183 — Sección «Fechas» agrupada por mes, siempre expandida
- **Decisión:** «Fechas» lista cada día con al menos una entrada válida, agrupado por mes, con encabezados de mes (por ejemplo «Diciembre 2026») y los días de ese mes debajo, el mes más reciente y el día más reciente primero. Los días futuros que son destino de migraciones se incluyen. Los meses están siempre expandidos: no se pueden plegar y no hay estado que guardar. La sección se desplaza con el panel. Los días salen de `DayHeading` válidos con entradas válidas (la misma regla que las listas: sin días sin fecha ni con solo entradas mal formadas).
- **Descartadas:** una lista plana de todos los días; solo los últimos N días con «ver más».
- **Motivo:** decisión D-03 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06. El formato del encabezado de mes (nombre largo del mes en español y año) está en 05-UI-SPEC.md, «Copywriting Contract».
- **Modificada por ADR-208** («Fechas» pasa a ser un solo calendario de mes; la regla de qué días cuentan se conserva).

### ADR-184 — Salir de la vista de un día y día eliminado por fuera
- **Decisión:** se sale de la vista de un día con atrás o tocando cualquier otro elemento del panel izquierdo (una pantalla, un tag, otro día, un archivo reciente); no hay un control de cerrar. Con el teléfono plegado y una vista de un día abierta, la pantalla exterior sigue mostrando esa vista («cerrar vuelve al contenido del panel derecho», 14 §3.5); atrás o el menú de pantallas la dejan. Si el día desaparece del archivo (eliminado por fuera), se va a Pendientes sin filtro (14 §6).
- **Descartadas:** un botón de cerrar en el título.
- **Motivo:** decisión D-04 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06. Sus lecturas de planificación están en ADR-207.
- **Modificada por ADR-264** (el «sin filtro» de Pendientes se lee «sin filtro de tags»: el filtro por día de Pendientes no se quita (D-21 y lectura (9) de ADR-264).)

### ADR-185 — Tocar un tag del panel reemplaza el filtro
- **Decisión:** tocar un tag del panel izquierdo reemplaza el filtro de la pantalla mostrada en el panel derecho por «incluye ese tag» solamente. Cualquier combinación Y/O/NO previa y las exclusiones se descartan; los filtros complejos siguen siendo cosa de la hoja «Filtrar» del riel. Se reutiliza el estado por pantalla (`ScreenView`: filtro y agrupación); el modo agrupar por tag no cambia con un toque de tag.
- **Descartadas:** sumar el tag al filtro; alternarlo; aplicarlo siempre a Pendientes.
- **Motivo:** decisión D-05 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.
- **Modificada por ADR-264** (tocar un tag del panel reemplaza solo la parte de tags del filtro; el filtro por día de esa lista se queda (D-21).)

### ADR-186 — Lista de tags del panel: chips, orden y resaltado
- **Decisión:** la lista de tags usa `TagChip` con los colores estables por tag del modo agrupar (09), ordenada alfabéticamente y tomada de los tags disponibles (`AvailableTags`, ADR-158). Los tags incluidos en el filtro activo de la pantalla del panel derecho se resaltan. Tocar un tag que es el único incluido quita el filtro; tocar cualquier otro reemplaza el filtro como en ADR-185.
- **Descartadas:** una lista simple sin estado.
- **Motivo:** decisión D-06 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06. Cómo se ve el resaltado (chip relleno el incluido, con contorno el resto, sin acento) está en 05-UI-SPEC.md, «Color».
- **Modificada por ADR-264** (tocar el único tag incluido quita solo los tags; el filtro por día de esa lista se queda (D-21).)

### ADR-187 — Un tag tocado desde el ritual o la configuración abre Pendientes filtrado
- **Decisión:** cuando el panel derecho muestra el ritual o la configuración, que no tienen filtro, tocar un tag abre Pendientes filtrado por ese tag. Salir del ritual a mitad está permitido ([10](10-migration-ritual.md)) y no escribe nada.
- **Descartadas:** volver a la última lista.
- **Motivo:** decisión D-07 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.
- **Modificada por ADR-264** (el filtro por día de Pendientes se conserva cuando se abre filtrado por un tag desde el ritual o la configuración (D-21 y lectura (9) de ADR-264).)

### ADR-188 — Modo zurdo en la pantalla interior: paneles en espejo
- **Decisión:** con el modo zurdo activo, la pantalla interior espeja los paneles: el contenido (2/3) va a la izquierda y la navegación (1/3) a la derecha. El riel y el «+» van abajo a la izquierda, sobre el panel de contenido, como espejo de la disposición diestra.
- **Descartadas:** el riel sobre el contenido con los paneles fijos; el riel sobre el panel de navegación.
- **Motivo:** decisión D-08 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06. **Reversibilidad:** costosa; cambia el orden de paneles que 14 §3.4 describe («Izquierda» y «Derecha») y revertirla exige reanclar el riel y reescribir el spec.
- **Modificada por ADR-211** (el riel va con el panel de navegación; el «+» sigue abajo a la izquierda del panel de contenido).
- **Ampliada por ADR-226** (en la pantalla interior la barra lateral va a la derecha y el «+» abajo a la izquierda del contenido).

### ADR-189 — Modo zurdo en la pantalla exterior
- **Decisión:** en la pantalla exterior con el modo zurdo activo, el «+» y el riel van abajo a la izquierda y el menú de pantallas se abre desde el borde izquierdo, anclado abajo al inicio (espejo de ADR-167).
- **Descartadas:** ninguna registrada en 05-CONTEXT.md.
- **Motivo:** decisión D-09 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.
- **Modificada por ADR-223** (el menú de pantallas se quita; el menú «Más» se abre hacia el lado del contenido).
- **Ampliada por ADR-226** (la cápsula, los círculos y el «+» pasan en espejo a la izquierda).

### ADR-190 — Ritual en modo zurdo: espejo completo
- **Decisión:** con el modo zurdo activo, Migrar, Cancelar y Hecha pasan abajo al inicio en orden inverso, de modo que Migrar queda más cerca del pulgar izquierdo (de izquierda a derecha: Migrar, Cancelar, Hecha), y «Salir» pasa arriba al final, lejos del pulgar como en la disposición diestra. Rige en ambas pantallas. Precisa ADR-175 punto 61 (orden de los botones en modo diestro) para el modo zurdo.
- **Descartadas:** espejar solo los botones de acción.
- **Motivo:** decisión D-10 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.

### ADR-191 — Nada más cambia de lado y los swipes no se espejan
- **Decisión:** las hojas (creación, edición, filtro, «Ver qué pasó»), el aviso de deshacer y los banners conservan su posición en modo zurdo. Las direcciones de swipe no se espejan: derecha sigue siendo migrar e izquierda cancelar ([06](06-task-actions.md)). Solo se mueve de lado lo que 14 §3.6 y ADR-188 a ADR-190 enumeran.
- **Descartadas:** espejar las direcciones de swipe.
- **Motivo:** decisión D-11 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06. El detalle del margen del aviso de deshacer está en ADR-197.

### ADR-192 — El mismo riel en la pantalla interior
- **Decisión:** el riel de la pantalla interior es el de la exterior: Pantallas, Filtrar y Configuración con el mismo comportamiento, incluido que «Pantallas» abre el menú de pantallas aunque el panel izquierdo también las liste, y que se oculta al hacer scroll de la lista del panel derecho (ADR-065, ADR-091, ADR-166, ADR-170, ADR-171). En modo diestro, el riel y el «+» van abajo a la derecha del panel derecho.
- **Descartadas:** que «Pantallas» enfoque el panel izquierdo.
- **Motivo:** decisión D-12 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.
- **Modificada por ADR-211** (en la pantalla interior el riel va en el panel de navegación y se oculta con la lista del panel).
- **Sustituida por ADR-222 y ADR-224** (no hay riel: en la pantalla exterior la cápsula y los círculos; en la interior, la barra lateral).

### ADR-193 — Configuración y ritual en el panel derecho
- **Decisión:** la configuración y el ritual se abren en el panel derecho y el panel izquierdo sigue visible y utilizable. Tocar cualquier cosa del panel izquierdo durante el ritual equivale a «Salir»: no se escribe nada. El ritual sigue ocultando el riel y el «+», como en la pantalla exterior. La configuración conserva el comportamiento de la fase 4: atrás vuelve a donde se abrió.
- **Descartadas:** el ritual a pantalla completa.
- **Motivo:** decisión D-13 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06. Sus lecturas de planificación están en ADR-207.

### ADR-194 — Hojas sobre el panel derecho
- **Decisión:** las hojas se abren sobre el panel derecho y se anclan a su ancho (2/3); el panel de navegación sigue visible. Con el teléfono plegado y una hoja abierta, la hoja conserva su contenido (estado `rememberSaveable` y objetivos en el ViewModel) y pasa a ancho completo.
- **Descartadas:** hojas a todo el ancho de la ventana; centradas con ancho máximo.
- **Motivo:** decisión D-14 de 05-CONTEXT.md, aprobada por el usuario el 2026-12-06.

### ADR-195 — Regla de dos paneles: ancho y alto de la ventana de al menos 600 dp (enmienda D-15 y ADR-003)
- **Decisión:** la pantalla interior usa dos paneles cuando el ancho y el alto de la ventana son ambos de al menos 600 dp, leídos con Jetpack WindowManager (`androidx.window` 1.5.0, `WindowMetricsCalculator`). En cualquier otro caso se usa el layout de un panel de la pantalla exterior. Enmienda D-15 (dos paneles solo con ancho Expanded, ≥ 840 dp) y precisa ADR-003: el layout sigue a la ventana, no al dispositivo (14 §6).
- **Descartadas:** mantener D-15 tal como estaba escrito (la pantalla interior en vertical, 704,0 dp de ancho, quedaría en un panel y LAY-04 «pantalla interior: dos paneles» no valdría en vertical); solo ancho ≥ 600 dp (la pantalla exterior en horizontal, 751,2 x 475,4 dp, pasaría a dos paneles, lo que contradice LAY-01).
- **Motivo:** D-15 ordenaba detenerse y preguntar si la pantalla interior no era Expanded en vertical y en horizontal. Tamaños de `.spec/research/glass-motion.md:243-244`, calculados y no medidos en dispositivo: interior en horizontal 932,6 x 704,0 dp (dos paneles), interior en vertical 704,0 x 932,6 dp (dos paneles con la regla nueva; Medium en ancho), exterior en vertical 475,4 x 751,2 dp (un panel), exterior en horizontal 751,2 x 475,4 dp (un panel, alto menor de 600) y mitad de pantalla dividida de unos 466 dp de ancho (un panel). Respuesta del usuario del 2026-12-06 a la pregunta Q1 de 05-UI-SPEC.md: opción B. En vertical en la pantalla interior los paneles miden 234,7 y 469,3 dp, por eso el panel izquierdo debe leerse hasta 234 dp (ADR-202).

### ADR-196 — Archivos recientes en el panel, como en la configuración
- **Decisión:** «Archivos recientes» del panel izquierdo sigue la lista de la configuración ([04](04-file-sync.md) §3.2, [15](15-settings.md); ADR-176 puntos 73 y 74): el archivo activo va marcado, un archivo no disponible se muestra atenuado con el botón «Quitar» y sin texto de mensaje, y tocar el activo no hace nada. Tocar otro disponible cambia el archivo activo al instante, sin confirmación; vacía la pila de deshacer (ADR-141) y el cambio de archivo solo poda los filtros a los tags del archivo nuevo, como hace hoy. «Elegir otro» queda solo en la configuración.
- **Descartadas:** mostrar solo los archivos disponibles.
- **Motivo:** decisión D-16 de 05-CONTEXT.md con la respuesta Q7 de 05-UI-SPEC.md, ambas aprobadas por el usuario el 2026-12-06 (D-16 decía «con su mensaje» y «restablece selecciones y filtros»; ADR-176 punto 73 no tiene texto de mensaje y el código solo poda filtros).
- **Modificada por ADR-209** (los recientes muestran el nombre del archivo y no la ruta).
- **Modificada por ADR-209** (los recientes muestran el nombre del archivo y no la ruta).

### ADR-197 — Aviso de deshacer en modo zurdo
- **Decisión:** el aviso de deshacer conserva su anclaje abajo al inicio del panel de contenido (ADR-191) y, en modo zurdo, su margen de despeje pasa al lado inicial (`AddButtonSize + space.lg * 2`), de modo que queda a la derecha de la pila del «+» y el riel en lugar de solaparla.
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q2 de 05-UI-SPEC.md (recomendación aceptada).

### ADR-198 — Un solo filtro compartido por todos los días
- **Decisión:** la vista de un día usa un único filtro compartido por todos los días, no uno por fecha. Un tag elegido en el panel sigue al usuario de un día al otro y no hay un mapa sin límite.
- **Descartadas:** un filtro por fecha.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q3 de 05-UI-SPEC.md (recomendación aceptada).

### ADR-199 — Tag puesto desde el panel que desaparece
- **Decisión:** la app recuerda el tag puesto con un toque del panel; si ese tag desaparece del archivo (edición externa), se vuelve a Pendientes sin filtro (14 §6). Cualquier otro filtro sigue la regla de [09](09-tags.md) §6: el tag que desaparece se quita del filtro.
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q4 de 05-UI-SPEC.md (recomendación aceptada). Un día desaparecido no es ambiguo (ADR-184).
- **Modificada por ADR-264** (el «sin filtro» de Pendientes se lee «sin filtro de tags»: el filtro por día se conserva (lectura (9) de ADR-264).)

### ADR-200 — Contenido de la vista de un día: sin entradas mal formadas
- **Decisión:** la vista de un día excluye las entradas mal formadas (siguen alcanzables desde el banner de formato) y conserva la línea de fecha original de cada fila, porque las filas son las mismas de las listas (ADR-182).
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q5 de 05-UI-SPEC.md (recomendación aceptada).

### ADR-201 — El panel izquierdo según el estado del archivo
- **Decisión:** el panel izquierdo solo se muestra con el repositorio cargado, cargando con contenido previo o en solo lectura. En el primer uso, sin permiso, archivo no encontrado y error de lectura no hay panel: la tarjeta de estado de la fase 4 ocupa todo el ancho (ADR-177). En solo lectura el panel muestra «Pantallas» con la fila del ritual inerte (ADR-177 punto 88) y «Archivos recientes», y «Tags» y «Fechas» solo con su encabezado.
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q6 de 05-UI-SPEC.md (recomendación aceptada).

### ADR-202 — Panel de 234 dp: el nombre se parte y la marca queda al final
- **Decisión:** con un panel de 234 dp, «Ritual de migración» se parte en dos líneas y «✓ hecho hoy» queda al final de la fila; nada se recorta ni se oculta. Las rutas de los recientes siguen en una línea con elipsis en el medio (ADR-176 punto 74).
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q8 de 05-UI-SPEC.md (valor por defecto confirmado), consecuencia de ADR-195.
- **Modificada por ADR-208** («Fechas» como calendario: el ancho de 234 dp fija el tamaño de sus celdas).
- **Modificada por ADR-209** (los recientes muestran el nombre del archivo y no la ruta).

### ADR-203 — Acento en la fila seleccionada del panel
- **Decisión:** el punto 2 de la lista cerrada del acento (el estado activo o seleccionado de `ScreensMenu`) se extiende a la fila seleccionada del panel izquierdo: la pantalla actual en «Pantallas», el día mostrado en «Fechas» y el archivo activo en «Archivos recientes» llevan el mismo marcador de acento de 4 x 24 dp y el fondo `selection` que `ScreensMenu`. Los chips de tag nunca usan el acento.
- **Descartadas:** marcador de acento solo en las filas de pantallas y fondo `selection` en los días y el archivo activo.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q9 de 05-UI-SPEC.md (recomendación aceptada).
- **Modificada por ADR-208** (el día mostrado en «Fechas»).
- **Modificada por ADR-224** (en las filas de «Pantallas» la píldora sustituye el marcador de acento; el día de «Fechas» y el archivo activo lo conservan).

### ADR-204 — Panel inerte bajo una hoja, el menú o «Ver qué pasó»
- **Decisión:** mientras haya abiertos una hoja, el menú de pantallas o el panel «Ver qué pasó» sobre el panel de contenido, el panel izquierdo sigue visible pero inerte y oculto a la accesibilidad, como la lista tras ellos en la fase 4.
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q10 de 05-UI-SPEC.md (recomendación aceptada).
- **Modificada por ADR-223** (el menú de pantallas ya no existe; el panel sigue inerte bajo una hoja o «Ver qué pasó»).

### ADR-205 — Sección del panel sin elementos
- **Decisión:** una sección del panel sin elementos (un archivo sin tags, sin días) muestra solo su encabezado, sin texto de relleno (ADR-165, ADR-177). Los recientes nunca están vacíos porque el archivo activo figura en ellos.
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q11 de 05-UI-SPEC.md (valor por defecto confirmado).

### ADR-206 — Sin animación prometida en el cambio de disposición
- **Decisión:** el cambio entre uno y dos paneles no promete animación: plegar o desplegar recrea la actividad y el usuario ve la disposición nueva con el mismo contenido (14 §3.5). Es provisional hasta la fase de pulido visual (ADR-178).
- **Descartadas:** ninguna registrada en 05-UI-SPEC.md.
- **Motivo:** respuesta del usuario del 2026-12-06 a la pregunta Q12 de 05-UI-SPEC.md (valor por defecto provisional confirmado).
- **Modificada por ADR-228** (los controles se funden con `motion.fade` al cambiar de disposición cuando es viable; si la recreación de la actividad lo impide, sigue sin animación).

### ADR-207 — Lecturas de planificación de la fase 5
- **Decisión:** (a) tocar un archivo reciente desde la vista de un día deja la vista y muestra Pendientes con los filtros podados (D-04 junto a Q7, ADR-184 y ADR-196); (b) la vista de un día muestra las notas sin depender de «Mostrar notas en las listas», que aplica a las cinco listas (D-01 nombra las notas, ADR-181); (c) un día desaparecido guardado como pantalla de regreso de la configuración o del ritual se cambia por Pendientes sin filtro (14 §6); (d) tocar un archivo reciente durante el ritual equivale a «Salir» y luego cambia el archivo (D-13, ADR-193); (e) la regla del día o tag desaparecido aplica en las dos disposiciones, porque el estado vive en el ViewModel (D-04, ADR-184).
- **Descartadas:** ninguna; son lecturas de lo ya decidido, no opciones nuevas.
- **Motivo:** lecturas hechas al planificar la fase 5 sobre D-04, D-13, D-16 y Q7 (05-CONTEXT.md y 05-UI-SPEC.md, 2026-12-06). **Confirmadas por el usuario el 2026-12-08** en la UAT de la fase 5 (respuesta «Confirmo todo»; ADR-220): las lecturas (a) a (e) son decisiones aprobadas, sin cambios.
- **Modificada por ADR-264** (punto (b): «Mostrar notas en las listas» ya no aplica a las cinco listas, sino solo a las notas de hoy en Pendientes (D-08); la vista de un día sigue mostrando las notas sin depender del ajuste.)

### ADR-208 — «Fechas» como un solo calendario de mes (enmienda D-03 y ADR-183)
- **Decisión:** (C-01) la sección «Fechas» del panel izquierdo es un solo calendario de mes, no una lista agrupada por mes. El calendario es atenuado (tokens de texto atenuado y secundario ya existentes). El número de un día con al menos una entrada válida (la misma regla de `daysWithEntries`, con los días futuros destino de migraciones incluidos) va rodeado de un círculo del color de acento con un brillo suave. Las flechas de atrás y adelante mueven el calendario solo entre meses que tienen entradas y saltan los meses vacíos. Abre en el mes del día mostrado; si no hay un día mostrado, en el mes más reciente con entradas. Tocar un día resaltado abre su vista de un día (ADR-181 y ADR-182, sin cambio); los días sin entradas no se pueden tocar. El encabezado conserva la etiqueta «Diciembre 2026» (`monthLabel`). (Q5 = A) las celdas son cuadradas y tan anchas como permite el panel (unos 31 dp en vertical y unos 41 dp en horizontal con el panel de 234 dp de ADR-202): es una excepción a los 48 dp mínimos de [01](01-design.md) §6, solo para el calendario; la celda entera de un día resaltado es su área táctil. (Q6) las semanas empiezan en lunes; una fila de días con las abreviaturas de [03](03-markdown-format.md) «Lun Mar Mie Jue Vie Sab Dom»; las flechas se leen en TalkBack «Mes anterior» y «Mes siguiente»; en el primer o el último mes con entradas la flecha se muestra atenuada y no hace nada; las celdas fuera del mes quedan en blanco; un día sin entradas muestra su número atenuado, no se puede tocar y se lee como su número; un día resaltado se lee con la etiqueta de fecha que usaban las filas de día (`originalDateLabel`, ADR-147). (Q9) los círculos con brillo se suman a la lista cerrada del acento de 05-UI-SPEC.md, como hizo ADR-203; el día mostrado lleva el fondo `selection` en su celda (con el círculo con brillo encima) y se lee «seleccionado» en TalkBack, en lugar del marcador de acento de 4 x 24 dp de ADR-203, que no cabe en una celda de calendario. Cambia de ADR-183 todo lo que describe la lista agrupada por mes (encabezados de mes, días debajo, orden, meses siempre expandidos); conserva qué días cuentan (días con una entrada válida, los futuros destino de migraciones incluidos). Cambia de ADR-202 que, para «Fechas», el ancho de 234 dp fija el tamaño de las celdas del calendario; nada se recorta ni se oculta. Cambia de ADR-203 la marca del día mostrado en «Fechas» (la de la pantalla actual y la del archivo activo no cambian).
- **Descartadas:** mantener la lista agrupada por mes; recorrer también los meses sin entradas (el usuario pidió alternar entre los meses donde había notas); celdas de 48 dp de alto con el ancho de 31 a 41 dp (Q5 B); la flecha oculta en el extremo (se muestra atenuada); una letra por día de la semana («L M X J V S D»); el marcador de 4 x 24 dp de ADR-203 en el calendario.
- **Motivo:** petición del usuario del 2026-12-07 («Me gustaría que en vez de que se muestren en una lista las notas a la izquierda, a que se muestre como un solo calendario al que puede ir hacia adelante y atrás. El calendario es un poco dim y los días que tienen notas (el número) debe de estar rodeado de un círculo de un color que brille. Y se pueda alternar entre los meses donde había notas disponibles»), decisión C-01 de 05-CONTEXT-ADDENDUM.md; respuestas del usuario del 2026-12-08 (todas las recomendaciones aceptadas): Q5 = A, Q6 como se propuso y Q9 confirmada. Las lecturas (a) y (b) del adendo quedan confirmadas por la respuesta Q9; la excepción a 01 §6 es del calendario solamente.
- **Modificada por ADR-264** («Fechas» no cambia; el calendario del filtro por día es otro: deja tocar cualquier día y comparte la excepción a los 48 dp y el círculo de acento de los días con entradas (C-2, Q-5; [01](01-design.md) §6).)

### ADR-209 — Archivos recientes por nombre (enmienda ADR-176 puntos 73 y 74, ADR-196 y ADR-202)
- **Decisión:** (C-02) cada archivo reciente muestra solo el nombre del archivo, tanto en el panel izquierdo como en la configuración. (Q8) la etiqueta es el nombre tal como está guardado, con la extensión («bullet-journal.md»); si dos recientes de los listados tienen el mismo nombre, cada uno muestra «carpeta/bullet-journal.md», con más carpetas padre cuando una no basta para distinguirlos. Las etiquetas se calculan sobre los recientes listados (hasta cinco, los no disponibles incluidos). TalkBack y «Quitar» siguen usando la ruta completa. Un reciente no disponible conserva su estado atenuado y «Quitar» (ADR-176 punto 73, sin cambio). Conservan la ruta completa, por no ser la lista de recientes: la línea «Archivo activo» de la configuración y la tarjeta «No se encontró el archivo» (ADR-177 punto 91). Cambia de ADR-176 el punto 74 en lo que dice que un reciente muestra la ruta completa con elipsis en el medio; cambia de ADR-196 y de ADR-202 la ruta de los recientes del panel, que pasa a ser la etiqueta de este ADR (en una línea, con elipsis en el medio solo si no cabe).
- **Descartadas:** mostrar siempre la carpeta; mostrar la ruta completa cuando hay nombres iguales; quitar la ruta completa de la línea «Archivo activo» y de la tarjeta «No se encontró el archivo»; calcular las etiquetas sobre todos los archivos conocidos y no solo sobre los listados.
- **Motivo:** petición del usuario del 2026-12-07 («Los archivos recientes tanto aquí como en la configuración no deben de mostrar la ruta completa, muestran solo el nombre (si son iguales muestran un directorio antes para saber diferenciarlos), tanto a la izquierda como en la configuración»), decisión C-02 de 05-CONTEXT-ADDENDUM.md; respuesta del usuario del 2026-12-08 a la pregunta Q8 (recomendación aceptada). La lectura (c) del adendo (añadir carpetas hasta que difieran; TalkBack lee la ruta completa) queda confirmada por la respuesta Q8.

### ADR-210 — «Corregir todo» los problemas de formato (amplía ADR-083 y 03 §3.9)
- **Decisión:** (C-03) la lista «Problemas de formato» ofrece un botón de texto «Corregir todo», visible solo cuando al menos un problema tiene corrección. Corrige todos los problemas con corrección en una sola acción: una `MalformedEntry` recibe «Hacer subtarea de la anterior» cuando está disponible (condiciones de ADR-117) y si no «Pasar a nivel superior»; una `MalformedDayHeading` recibe su corrección por defecto (día de la semana recalculado y mes numérico convertido a abreviatura, ADR-115). (Q1 = B) la disponibilidad de «Hacer subtarea de la anterior» se juzga de arriba abajo del archivo, como si el usuario corrigiera los problemas uno por uno desde arriba: cada entrada se juzga después de las correcciones de las líneas que tiene encima. Solo difiere de juzgar sobre el archivo tal como está (Q1 A) en dos casos. Ejemplo 1: una entrada, luego un heading mal formado y luego una entrada mal formada: con A la última sería subtarea de una unidad bajo el heading que el lote corrige, sin padre en ese día; con B pasa a nivel superior, porque el heading corregido abre un día nuevo. Ejemplo 2: dos entradas mal formadas justo bajo un heading: con A las dos pasan a nivel superior; con B la primera pasa a nivel superior y la segunda es su subtarea. (Q7) el botón abre una confirmación titulada «Corregir todo» que lista cada cambio: una fila de heading muestra «antes» → «después»; una fila de entrada muestra la línea y la corrección que recibe («Pasar a nivel superior» o «Hacer subtarea de la anterior»), porque la corrección de una entrada solo cambia los espacios iniciales, que no se ven; el botón de confirmar «Corregir todo» (acento, como «Corregir encabezado») y «Dejar como está». La escritura es una sola, verificada y de todo o nada ([04](04-file-sync.md) §3.5, ADR-126): si alguna línea que se iba a corregir cambió o no se encuentra sin ambigüedad, no se escribe nada y «Ver qué pasó» nombra la acción «Corregir todo». Sin «Deshacer» (ADR-138, como las correcciones individuales). Tras la escritura la confirmación se cierra y la lista de problemas sigue abierta con los problemas sin corrección (mes ilegible o fecha inexistente, ADR-115), como tras una corrección individual. Solo cambian las líneas corregidas (ADR-010, ADR-011, ADR-070).
- **Descartadas:** juzgar «Hacer subtarea de la anterior» sobre el archivo tal como está antes del lote (Q1 A); mostrar «antes» → «después» también para las entradas (la corrección no se vería); ofrecer «Deshacer»; corregir sin confirmación; una escritura por línea; escribir parte del lote cuando alguna línea cambió.
- **Motivo:** petición del usuario del 2026-12-07 («Necesito que haya una forma de poder arreglar todos los problemas de formato que salgan, sin tener que ir uno por uno»), decisión C-03 de 05-CONTEXT-ADDENDUM.md con su respuesta sobre qué corrección recibe cada problema; respuestas del usuario del 2026-12-08: Q1 = B y Q7 como se propuso. La lectura (d) del adendo (entrada desde el banner, solo con problemas corregibles) queda confirmada; la parte de «antes → después para cada línea» se cambia por Q7, porque las entradas solo cambian los espacios iniciales.

### ADR-211 — El riel en el panel de navegación de la pantalla interior (enmienda D-12, ADR-192 y la colocación del plan 05-01)
- **Decisión:** (C-04) en la pantalla interior (dos paneles) el riel (Pantallas, Filtrar y Configuración) deja el panel de contenido y va en el panel de navegación; el «+» se queda en el panel de contenido. (Q2 = A) en modo zurdo el panel de navegación va a la derecha (ADR-188) y el riel va con él; el «+» queda abajo a la izquierda del panel de contenido. (Q3 = A) el riel va en la esquina inferior exterior del panel de navegación, la del borde de la pantalla (abajo a la izquierda en modo diestro, abajo a la derecha en modo zurdo), al alcance del pulgar que no usa el «+»; «Pantallas» se queda (ADR-192; el 2026-12-06 el usuario declinó ocultarlo) y su menú se abre desde esa esquina con el tamaño de hoy (el 80 % del ancho del panel de contenido, como máximo 320 dp, que son 320 dp en la pantalla interior), sobre el panel de navegación y el borde del panel de contenido. (Q4 = A) el riel del panel se oculta al desplazar hacia abajo la lista del panel y vuelve al desplazar hacia arriba o al detenerse el desplazamiento (la regla de ADR-065 y 14 §3.3, aplicada a la lista sobre la que va); el «+» sigue ocultándose con la lista de contenido. La pantalla exterior no cambia. Cambia de ADR-192 dónde va el riel y qué lista lo oculta (sus botones y su comportamiento no cambian); cambia de ADR-188 la frase «El riel y el «+» van abajo a la izquierda»; enmienda 14 §3.6 y su criterio «El modo zurdo pasa el «+», el riel y el menú a la izquierda», LAY-06 y el criterio 3 del roadmap solo para la pantalla interior (el texto de los specs se alinea en el plan 05-12).
- **Descartadas:** (Q2 B) que en modo zurdo el riel siga abajo a la izquierda del panel de contenido sobre el «+», de modo que C-04 aplique solo en modo diestro; (Q3 B) el riel en la esquina del panel junto al panel de contenido; (Q3 C) quitar «Pantallas» del riel de la pantalla interior; (Q4 B) el riel siempre visible en el panel; (Q4 C) que se oculte con la lista de contenido, como decía ADR-192.
- **Motivo:** petición del usuario del 2026-12-07 («Como los menús se muestran en la izquierda, lo ideal sería que todos los botones menos el de crear una nueva tarea pasen a la parte izquierda») y su aclaración («Que en pantalla cerrada muestre los menús de la forma que se tiene, pero cuando se abre estos se van y se muestran en la sección izquierda»), decisión C-04 de 05-CONTEXT-ADDENDUM.md; respuestas del usuario del 2026-12-08: Q2 = A, Q3 = A y Q4 = A. Las lecturas (e) y (f) del adendo quedan resueltas por Q2 y Q3. **Reversibilidad:** costosa, como ADR-188; reanclar el riel exige tocar el menú de pantallas y el ocultar al desplazar.
- **Sustituida por ADR-224 y ADR-225** (no hay riel en el panel de navegación; se conservan la colocación del «+» y, de Q2, el lado de cada panel en modo zurdo; Q4 la sustituye ADR-225).

### ADR-212 — Lecturas de planificación de los cambios del 2026-12-07
- **Decisión:** lecturas del adendo: (a) el color del brillo del calendario es el acento de la app con un brillo suave, y el calendario atenuado usa los tokens de texto atenuado y secundario existentes, sin un token de color nuevo; (b) el día mostrado queda marcado como seleccionado en el calendario; (c) si una carpeta no basta para distinguir dos recientes se añaden carpetas hasta que difieran, y TalkBack lee la ruta completa, mientras los no disponibles conservan el estado atenuado y «Quitar»; (d) «Corregir todo» se abre desde la lista abierta en el `Banner` «Hay N problemas de formato», solo con problemas corregibles, y la confirmación lista cada cambio; (e) en modo zurdo el panel va a la derecha y el riel con él, y el «+» queda en la esquina inferior del lado del pulgar del panel de contenido, y al plegar o desplegar el riel pasa entre el contenido y el panel sin perder su estado (contrato de continuidad del plan 05-08); (f) «Pantallas» en el panel sigue abriendo el menú de pantallas (ADR-192). Lecturas del planificador: R1: el riel del panel se muestra solo cuando el panel de contenido muestra una pantalla que lleva riel en la pantalla exterior (las listas, la vista de un día y la de solo lectura), no en la configuración ni durante el ritual (ADR-193: el ritual oculta el riel y el «+»); R2: con dos paneles, el margen inferior de la lista de contenido despeja solo el «+»; R3: la hoja del filtro conserva su lugar sobre el panel de contenido (ADR-194) y crece desde la esquina más cercana al riel que la abrió, y el compositor sigue creciendo desde el «+»; R4: el calendario conserva el mes mostrado mientras el panel está en pantalla, abre por la regla de C-01 cada vez que el panel aparece (al desplegar, otro archivo) y pasa a la regla de C-01 si el mes mostrado pierde su última entrada; R5: sin ningún día con entradas, «Fechas» muestra solo su encabezado (ADR-205); R6: las etiquetas de C-02 se calculan sobre los recientes listados (hasta cinco, los no disponibles incluidos); R7: el lote de «Corregir todo» es de todo o nada, de modo que si alguna línea que se iba a corregir cambió o no se encuentra sin ambigüedad no se escribe nada ([04](04-file-sync.md) §3.5); R8: «el mes más reciente con entradas» es el mes más nuevo del índice de días, que puede ser el próximo mes si hay tareas migradas a su primer día (la lista antigua de «Fechas» también ponía ese mes primero).
- **Descartadas:** ninguna; son lecturas de lo ya decidido, no opciones nuevas.
- **Motivo:** lecturas hechas al planificar los cambios del 2026-12-07 sobre C-01 a C-04 (05-CONTEXT-ADDENDUM.md). El usuario respondió el 2026-12-08 las preguntas Q1 a Q9, que confirman las lecturas (a), (b), (c), (e) y (f) en lo que cubren (Q9, Q8, Q2 y Q3) y cambian parte de la lectura (d) (Q7); el resto de las lecturas, las R1 a R8 y lo de (d), (e) y (f) que Q1 a Q9 no cubren, quedaron pendientes de confirmación en la revisión del plan y el usuario las **confirmó el 2026-12-08** en la UAT de la fase 5 (respuesta «Confirmo todo»; ADR-220), sin cambios: son decisiones aprobadas.

### ADR-213 — Nombres de código de la fase 5
- **Decisión:** el glosario ([glossary.md](glossary.md)) declara sus nombres como propuestas y pide registrar aquí cualquier cambio. En la fase 5 quedaron así: «Pantalla interior», de `UnfoldedLayout` / `expanded` a `AdaptiveRoot` con `PaneLayout` (`ONE`, `TWO`; `paneLayoutFor(anchoDp, altoDp)` y `rememberPaneLayout()`); el panel izquierdo (navegación), que el glosario no nombraba, es `NavPane` (con `NavPaneHost`); el lado del pulgar, derivado de `leftHanded`, es `ThumbSide` (`Start`, `End`; `thumbSideOf(leftHanded)`), y `ThumbSide.opposite()` da el lado del riel del panel; la vista de un día es `Screen.Day` (con `Projections.day` y `daysWithEntries`), y su filtro compartido por todos los días tiene la clave `ViewKey.OfDay`; la fila de un archivo reciente es `RecentFileRow` (la misma en la configuración y en el panel) y su etiqueta sale de `recentLabels` (`RecentNames.kt`); el calendario de «Fechas» es `DatesCalendar` (las reglas puras, en `MonthCalendar.kt`: `monthWeeks`, `previousMonthWithEntries`, `nextMonthWithEntries`, `initialMonth`, `daysIn`); «Corregir todo» es `FixEdits.fixAll` (con `FixBatch`, `FixItem` y `FixKind`), `BatchAction`, `ActionKind.FIX_ALL`, `DiscardReason.CONTEXT_CHANGED`, `EntryUseCases.fixAll` y `fixAllPreview`, y la hoja de confirmación `FixAllConfirm` (`ui/sheets/FormatFixes.kt`); la corrección de «Formato incorrecto» deja de ser `fixMalformed()` y son las funciones de `FixEdits` (`fixDayHeading`, `hoistMalformedEntry`, `makeChildOfPrevious`, `fixAll`); el riel dentro del panel es el parámetro `Shell.showRail` (el contenido de la pantalla exterior lo dibuja, el de la interior no) más el `ActionRail` que dibuja `NavPane`. Los demás nombres no cambian: `ActionRail`, `ScreensMenu`, `GlassSurface`, `recentFiles` y `leftHanded`. `DatesCalendar` y `FixAllConfirm` figuran en [01](01-design.md) §7 como «nombre propuesto»; este ADR los confirma tal como se implementaron y esa marca no se cambia en el spec.
- **Descartadas:** renombrar las clases del código para que coincidan con las propuestas del glosario; cambiar ahora el glosario de los términos de fases posteriores (el widget, el tile, «Compartir»).
- **Motivo:** convención del glosario: los nombres se fijan al implementar. Nombres tomados de los SUMMARY de los planes 05-01, 05-04, 05-06, 05-07, 05-13, 05-14, 05-15, 05-16 y 05-17 y comprobados en el código.

### ADR-214 — `AdaptiveRoot` alinea los paneles en una sola caja en lugar de reordenar una fila
- **Decisión:** `AdaptiveRoot` compone siempre en el mismo orden el panel de navegación y, después, el contenido dentro de `key("content")`, en una sola caja; cada panel se alinea a un borde opuesto con un ancho de 1/3 y de 2/3. El modo zurdo (ADR-188) solo cambia la alineación (contenido a la izquierda, navegación a la derecha), no el orden de composición. La disposición visible es la de ADR-188; lo que se fija es cómo se logra.
- **Descartadas:** una `Row` cuyos hijos cambian de orden según `ThumbSide`.
- **Motivo:** decisión tomada al implementar el plan 05-06 (05-06-SUMMARY.md, desviación 1), sin consulta al usuario: «Modo zurdo» se activa desde la configuración, que es el panel de contenido, y mover el lugar de la llamada del contenido en el código reiniciaría su estado guardado (scroll, hoja abierta) y rompería el contrato de continuidad (ADR-188, 14 §3.5). Lo comprueban `TwoPaneLayoutTest`, `ContinuityTest` y `LeftHandedTest`. **Reversibilidad:** costosa, porque toda la continuidad de la fase descansa en que la llamada del contenido no cambie de lugar.

### ADR-215 — Tocar el único tag incluido borra todo el filtro; el tag del panel se recuerda de uno en uno
- **Decisión:** al tocar en el panel izquierdo el único tag incluido del filtro de la pantalla mostrada, se borra todo el filtro, también las exclusiones, porque la regla de ADR-185 y ADR-186 es «el conjunto incluido es exactamente ese tag»; tocar un tag de un conjunto incluido mayor reemplaza el filtro por ese tag. El panel recuerda un solo par (vista, tag), el de su último toque, y lo olvida si el filtro se cambia o se borra de otra forma (por la hoja del filtro, por «Quitar filtro»); la regla del tag desaparecido de ADR-199 aplica solo a ese par. En el ritual y en la configuración no hay ningún chip seleccionado, porque esas pantallas no tienen filtro.
- **Descartadas:** borrar solo el tag tocado y conservar las exclusiones; recordar un tag por pantalla.
- **Motivo:** decisión tomada al implementar el plan 05-05 (05-05-SUMMARY.md, «key-decisions»), sin consulta al usuario, para dar una lectura única a ADR-185, ADR-186 y ADR-199. Lo comprueban `LeftPanelSelectionTest` y `NavPaneTest`. **Confirmada por el usuario el 2026-12-08** en la UAT de la fase 5 (respuesta «Confirmo todo»; ADR-220), sin cambios.

### ADR-216 — Con el menú de pantallas abierto, tocar el panel de navegación solo cierra el menú
- **Decisión:** en la pantalla interior el menú de pantallas se dibuja a nivel de ventana, sobre el panel de navegación y el borde del panel de contenido (ADR-211), así que su velo cubre el panel. Un toque en el panel con el menú abierto llega al velo y solo cierra el menú; el panel sigue inerte (ADR-204): no cambia ninguna fila, tag, filtro ni el archivo.
- **Descartadas:** que el toque no haga nada y el menú siga abierto (la lectura anterior de ADR-204 en los tests del plan 05-07).
- **Motivo:** consecuencia aceptada al implementar el plan 05-17 (05-17-SUMMARY.md, «Issues Encountered» y desviación 3), sin consulta al usuario: es el comportamiento del velo de `ScreensMenu` (que no cambió), y ADR-204 solo exige que el panel esté inerte. Lo comprueba `NavPaneTest#theOpenScreensMenuMakesThePanelInert`. **Confirmada por el usuario el 2026-12-08** en la UAT de la fase 5 (respuesta «Confirmo todo»; ADR-220), sin cambios.
- **Sustituida por ADR-223** (el menú de pantallas ya no existe; el toque fuera del menú «Más» solo lo cierra).

### ADR-217 — Las carpetas vacías de una ruta no cuentan al calcular la etiqueta de un reciente
- **Decisión:** al calcular las etiquetas de ADR-209, los segmentos vacíos de una ruta (por `//`) no cuentan como carpetas. Dos rutas como `/a/j.md` y `/a//j.md` empatan en cada profundidad de carpeta y muestran su ruta completa tal como está guardada; lo mismo vale para una ruta con menos carpetas de las necesarias o para un grupo que ninguna profundidad distingue.
- **Descartadas:** contar el segmento vacío como una carpeta de nombre vacío.
- **Motivo:** lectura tomada al implementar el plan 05-13 (05-13-SUMMARY.md, «key-decisions») de la regla «cuando una carpeta no basta se añaden carpetas hasta que difieran; si ninguna profundidad distingue, la ruta completa» de ADR-209 y ADR-212 (c), sin consulta al usuario. Lo comprueba `RecentNamesTest`.

### ADR-218 — Medición de fotogramas de la fase 5: compilación `release` sin `packageScope` y resultado sin decidir
- **Decisión:** (A1, decisión del usuario durante el plan 05-09) la compilación `release` con el `packageScope` de `app/build.gradle.kts` cierra al arrancar con el `IllegalAccessError` de [research/glass-motion.md](research/glass-motion.md) §6.2, así que los fotogramas se midieron con una compilación `release` hecha con un script de init de Gradle fuera del repositorio (no versionado, fuera de `~/.gradle/init.d`) que quita el `packageScope` para esa sola compilación, lo que da R8 sobre todo el APK, la misma compilación del número de ADR-103. `app/build.gradle.kts` no se tocó y la pregunta abierta de [02](02-architecture.md) §10 sobre R8 sigue abierta. Resultado medido en el Z Fold, 12 pasadas del procedimiento de glass-motion §6.2 con el desplazamiento dado por `adb input` (la lista de contenido y el panel izquierdo, en vertical y en horizontal): p90 entre 8,9 y 10,9 ms, por encima de los 8,8 ms de la línea base de ADR-103 en las 12 y, salvo una pasada, con entre el 61 % y el 75 % de los fotogramas por encima de 8,33 ms (el contenido unos 10,5 a 10,9 ms y el panel unos 8,9 a 10,2 ms). **No se decidió nada sobre ese costo:** no se cambió el vidrio, el radio del blur ni el backend; si se acepta el costo, se pide un perfil con Perfetto o se cambia el vidrio o la lista es una decisión del usuario (supuesto A5) que queda para la UAT de fin de fase.
- **Descartadas:** cambiar `packageScope` en `app/build.gradle.kts` para poder medir; quitar o reducir el vidrio por los números; presentar el resultado como aceptado.
- **Motivo:** respuesta del usuario durante el plan 05-09 (opción A1) y los resultados de 05-09-SUMMARY.md. **Modificada por ADR-220** (el 2026-12-08 el usuario aceptó el costo medido; el vidrio no cambia). La medición no es una réplica brazo a brazo del spike (otra lista, otro archivo, el desplazamiento por `adb`, el calendario, el riel y el resorte de ocultar que la línea base no tenía) y no aísla de dónde viene el costo adicional.
- **Modificada por ADR-237** (las cifras de aquel día ya no son el límite con el que se juzga una medición nueva: cada cambio se compara con la versión anterior a él, en la misma sesión).

### ADR-219 — «Ver qué pasó» dice por qué se descartó «Corregir todo» cuando sus líneas siguen igual
- **Decisión:** cuando «Corregir todo» se descarta porque lo que rodea a sus líneas cambió (cada línea se encuentra igual, pero el lote vuelto a planificar sobre el archivo actual ya no da las mismas correcciones, o las líneas cambiaron de orden; `DiscardReason.CONTEXT_CHANGED`), «Como estaba» y «Como está ahora» listan las mismas líneas, y el panel «Ver qué pasó» añade debajo, en texto secundario, la frase «Las líneas siguen igual, pero lo que las rodea cambió, así que la corrección ya no sería la misma.». Los demás descartes no cambian. No se escribe nada, como en cualquier descarte ([04](04-file-sync.md) §3.5, ADR-210, R7 de ADR-212).
- **Descartadas:** poner en «Como está ahora» la corrección que daría el lote nuevo (mezcla una línea que no está en el archivo con las que sí); no decir nada (el usuario ve dos veces las mismas líneas y nada que explique el aviso).
- **Motivo:** hallazgo WR-04 de la revisión de código de la fase 5 (05-REVIEW.md): el panel mostraba N líneas repetidas sin ningún cambio entre ellas. La frase fue una lectura del corrector de la revisión, sin consulta al usuario en ese momento; el usuario la **confirmó el 2026-12-08** en la UAT de la fase 5 (respuesta «Confirmo todo»; ADR-220), sin cambios: es una decisión aprobada.

### ADR-220 — UAT de la fase 5: continuidad y alcance del pulgar superados, costo de fotogramas aceptado y lecturas confirmadas
- **Decisión:** el 2026-12-08 el usuario respondió «Confirmo todo, ya puedes empezar con 5.1» a la pregunta de cierre de la fase 5, que listaba: (1) la continuidad al plegar y desplegar sobre la bisagra (HC-1, SC-06), (2) el alcance del pulgar con las dos manos en las dos pantallas (HC-2, SC-07), (3) el presupuesto de fotogramas (HC-3, supuesto A5), (4) las lecturas pendientes de ADR-207, ADR-212, ADR-215, ADR-216 y ADR-219 y (5) la pregunta abierta de [14](14-foldable-layout.md) §8. Lectura del orquestador de «Confirmo todo» (el usuario no la desglosó punto por punto): (1) y (2) **superados**; (3) el costo medido en ADR-218 (p90 entre 8,9 y 10,9 ms frente a los 8,8 ms de ADR-103) queda **aceptado tal como se midió**, sin pasada de Perfetto y sin cambiar el vidrio, el radio del blur ni la lista (esto cierra el supuesto A5 y la parte «sin decidir» de ADR-218); (4) las lecturas de ADR-207 (a) a (e), ADR-212 (R1 a R8 y lo no cubierto de (d), (e) y (f)), ADR-215, ADR-216 y ADR-219 (la frase de WR-04) quedan **confirmadas sin cambios**, y su marca de «pendiente de confirmación» se sustituye por la nota de confirmación; (5) respondida **sí**, ver ADR-221. El hueco G-05-1 (el riel del panel tapa el calendario de «Fechas» en el Fold desplegado; `InnerScreenInstrumentedTest.aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` falla 3 de 3 veces en el dispositivo, 4 de 5 pruebas pasan) **no se da por corregido**: por decisión del usuario se arrastra a la fase 5.1 (`.planning/phase-5.1-request.md`), que debe volver a pasar esa prueba. El criterio de [02](02-architecture.md) sobre `packageScope` y R8 y el criterio de destinos táctiles de [01](01-design.md) no quedan cubiertos por esta confirmación y siguen como estaban.
- **Descartadas:** una pasada de Perfetto antes de aceptar; cambiar el vidrio o la lista por los números; corregir el hueco G-05-1 dentro de la fase 5.
- **Motivo:** respuesta del usuario del 2026-12-08 (UAT de la fase 5, `.planning/phases/05-inner-screen/05-UAT.md`). La lectura de «Confirmo todo» es del orquestador, no un desglose del usuario.
- **Modificada por ADR-237** (punto (3): el costo aceptado pasa a ser el medido el 2026-12-09, y una cifra fija de otro día deja de ser el límite; se compara cada cambio con la versión anterior a él, en la misma sesión).

### ADR-221 — La lista «Problemas de formato» se cierra al descartarse «Corregir todo» o la corrección de un encabezado
- **Decisión:** cuando un lote de «Corregir todo» (ADR-210) o la corrección de un encabezado se descarta y aparece el aviso con «Ver qué pasó», la lista «Problemas de formato» se cierra para que el aviso sea visible; hasta ahora la lista seguía abierta a toda la altura del panel de contenido y lo cubría. Respuesta del usuario del 2026-12-08 («Confirmo todo») a la pregunta abierta de [14](14-foldable-layout.md) §8 (nota de 05-16). **No está implementado en la fase 5:** se arrastra a la fase 5.1 (`.planning/phase-5.1-request.md`, «Carried from Phase 5») como elemento a implementar con una prueba.
- **Descartadas:** conservar la lista abierta como hasta ahora.
- **Motivo:** pregunta abierta de 14 §8 resuelta por el usuario en la UAT de la fase 5 (ADR-220); [03](03-markdown-format.md) §3.9 y 14 §6 la recogen. La lectura de la respuesta («Confirmo todo» = sí) es del orquestador.
- **Ampliada por ADR-232** (punto (c): cualquier corrección de la lista que se descarte la cierra, también «Pasar a nivel superior» y «Hacer subtarea de la anterior», no solo «Corregir todo» y la corrección de un encabezado; sigue sin implementar hasta la fase 5.1).

### ADR-222 — Cápsula de secciones y círculos en la pantalla exterior (sustituye ADR-050 y el riel de ADR-192)
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** en la pantalla exterior (un panel) el riel (Pantallas, Filtrar y Configuración) se sustituye por: (a) una cápsula vertical de vidrio con Pendientes, Notas, Terminadas y Más, de 52 dp de ancho con segmentos de 52 x 52 dp, a 8 dp del borde, centrada en la mitad inferior y encima del «+» con 12 dp de hueco, con una píldora de vidrio sobre la sección activa que se desliza al cambiar de sección (D14); sin sección activa (la vista de un día) no hay píldora; (b) las secciones se cambian con un toque o arrastrando arriba y abajo sobre la cápsula, y la píldora sigue al dedo y se asienta con un spring (D1); soltar el arrastre sobre «Más» abre el menú «Más» (ADR-223); (c) Filtros y Configuración en dos círculos de vidrio independientes de 52 dp arriba al final, justo debajo del título, apilados con unos 12 dp de hueco (D12); el rótulo del botón del filtro pasa de «Filtrar» a «Filtros» y el indicador de filtro activo del riel (ADR-174) pasa al círculo Filtros; (d) el «+» se queda como está; (e) los iconos son vectores del proyecto con las formas de Material Symbols Rounded, el activo relleno en acento y los inactivos con contorno y atenuados, sin añadir `material-icons-extended` (D13). Todo flota sobre la lista. Sustituye ADR-050 (menú de pantallas en el riel) y, en la pantalla exterior, el riel de ADR-192; modifica ADR-168 (la pulsación pasa a cada segmento y círculo, con `press.scale.control`, ADR-227 y ADR-229) y el punto 88 de ADR-177 (en solo lectura se conservan la cápsula, los círculos y la barra lateral en lugar del riel, y la opción del ritual de «Más» solo cierra el menú; [17](17-navigation.md) §3.8).
- **Descartadas:** el botón ≡ que abre un menú de vistas; Filtros y Configuración dentro de la misma burbuja que las secciones; un pager horizontal sobre la lista (D1); que soltar sobre «Más» devuelva la píldora sin abrir nada.
- **Motivo:** petición del usuario del 2026-12-08 («Cambio de UI: rediseño de los controles flotantes del lado derecho») y sus decisiones D1, D12, D13 y D14 (`.planning/phases/05.1-liquid-glass-navigation/05.1-CONTEXT.md`); respuestas del usuario del 2026-12-08 a las preguntas 9, 13 y 14 (a), (b) y (c) de [17](17-navigation.md) §8.
- **Ampliada por ADR-230** (puntos (a) y (d): la cápsula y los círculos van a 8 dp del borde y el «+» sigue a 16 dp, así que sus ejes no se alinean (unos 10 dp entre centros); lectura R-6 de la UI-SPEC 05.1).
- **Ampliada por ADR-231** (punto (c): en una ventana de un panel demasiado baja para que quepan sin solaparse los círculos de arriba y la pila de abajo, Configuración y Filtros pasan justo encima de la cápsula).
- **Modificada por ADR-234** (puntos (a) y (c): la cápsula y los círculos van a 18 dp del borde, con su eje en el del «+»; el punto (d) no cambia: el «+» sigue donde estaba).
- **Modificada por ADR-235** (punto (c): en un panel, Filtros se abre como popover anclado a su círculo y no como hoja; decisión del usuario del 2026-12-09).
- **Modificada por ADR-247** (punto (a): un divisor fino separa «Más» de las tres secciones, sin cambiar la altura de la cápsula; punto (e): Pendientes es un círculo vacío también activo, Notas una hoja de nota y no tres líneas, Terminadas un círculo con check; pulsación larga con tooltip y el nombre de la sección un instante al cambiar).

### ADR-223 — «Más» sustituye al menú de pantallas (sustituye ADR-167 y ADR-216)
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** «Más» es el último segmento de la cápsula. Abre a su lado, hacia el lado del contenido, un menú emergente pequeño de vidrio con Migradas, Canceladas y Ritual de migración (icono y rótulo); elegir una opción lo cierra, y se oculta con la cápsula al desplazar (D8). Con el menú abierto hay un velo negro con alfa 0,32, como el de ADR-167, y un toque fuera del menú solo lo cierra: no llega a la lista ni cambia nada. Soltar un arrastre de la cápsula sobre «Más» también lo abre. Al pasar de dos paneles a uno el menú empieza cerrado. Con una de esas secciones activa, la píldora está sobre «Más» y el segmento muestra el icono de la sección activa (D9). El menú de pantallas (`ScreensMenu`) se quita en las dos pantallas. Sustituye ADR-167 (el menú de pantallas y su anclaje; el velo negro con alfa 0,32 se conserva para «Más») y ADR-216 (menú abierto sobre el panel), quita la parte del menú de ADR-189 y de ADR-204 («el menú»), y cambia en el punto 98 de ADR-180 el título hablado «Pantallas» del menú por «Más» (el nombre de su botón).
- **Descartadas:** conservar el menú de pantallas junto a la cápsula; poner las seis pantallas en la cápsula; un menú sin velo en el que el toque de fuera llega a la lista.
- **Motivo:** petición del usuario del 2026-12-08 («Migradas, Canceladas y Ritual de migración van en un botón "Más" al final de la cápsula»), decisiones D8 y D9 y respuestas del usuario del 2026-12-08 a las preguntas 9, 10 y 14 (g) de [17](17-navigation.md) §8.
- **Ampliada por ADR-230** (el velo cubre también la cápsula, los círculos y el «+»; solo un toque cierra el menú y los arrastres sobre el velo se consumen sin hacer nada; lectura R-8 de la UI-SPEC 05.1).
- **Ampliada por ADR-232** (punto (d): en un panel la píldora sobre «Más» se ve con Migradas y Canceladas; el caso del ritual, que en un panel ocupa la pantalla sin controles, se prueba con una prueba unitaria del mapeo; en dos paneles la lleva la fila del ritual de «Pantallas»).
- **Sustituida en parte por ADR-235** (el movimiento de abrir y cerrar el menú «Más» pasa a ser el morph desde su segmento y su velo gana un ligero desenfoque; [18](18-morph-transitions.md)).
- **Aclarada por ADR-238** (el velo no lleva desenfoque: solo el negro con alfa 0,32).
- **Ampliada por ADR-247** (la píldora nunca se posa sobre «Más» salvo con Migradas, Canceladas o el ritual activos; un divisor fino separa «Más» de las secciones).

### ADR-224 — La barra lateral como forma ancha de los controles (sustituye ADR-192 y ADR-211)
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** con dos paneles no se muestran la cápsula, los círculos ni el menú «Más»: el panel de navegación es una barra lateral de vidrio flotante, con un margen de unos 8–12 dp, esquinas redondeadas, y nada encima. (a) La lista «Pantallas» es el selector de sección; sus seis filas conservan su orden de hoy (Pendientes, Terminadas, Migradas, Canceladas, Notas, Ritual), distinto del de la cápsula, y la fila activa lleva la misma píldora, que se desliza en vertical entre filas; la píldora sustituye la barrita fija de acento solo en esas filas (R-2): el día mostrado en «Fechas» y el archivo activo en «Archivos recientes» conservan su marcador (ADR-203 sin cambio para ellos); sin sección activa (la vista de un día o la configuración abierta) no hay píldora. (b) Un engrane a la derecha del título «Pantallas», fijo en el encabezado de la barra lateral (no se desplaza con la lista del panel), abre la configuración en el panel derecho (D6, ADR-193 sin cambio). (c) Un encabezado «Filtros» en el bloque de Tags despliega en línea las opciones de la hoja del filtro, encima de los chips (D7); cada cambio se aplica al momento, sin botón «Aplicar filtro», y el indicador de filtro activo va en ese encabezado. (d) El «+» se queda abajo en el panel de contenido, del lado del pulgar. Sustituye ADR-192 (el mismo riel en la pantalla interior) y ADR-211 (el riel en la esquina del panel, Q3 y Q4, y que «Pantallas» se queda); de ADR-211 se conservan la colocación del «+» y, de Q2, que en modo zurdo la navegación va a la derecha y el «+» abajo a la izquierda del contenido. Modifica ADR-203 para las filas de «Pantallas» y amplía ADR-064 con el engrane y los Filtros en línea. Corrige el hueco G-05-1 (ADR-220).
- **Descartadas:** mover la cápsula tal cual sobre la barra lateral (duplicaba «Pantallas», tapaba el calendario y ponía vidrio sobre vidrio); la configuración como última fila fija del pie (el usuario eligió el encabezado, D6); que el engrane se desplace con la lista del panel; Filtros en línea con un botón «Aplicar filtro»; quitar también el marcador de «Fechas» y «Archivos recientes».
- **Motivo:** petición del usuario del 2026-12-08, parte 2 («Pedí INTEGRAR las acciones en la barra lateral, no moverlas de lugar»), decisiones D6 y D7 y lectura R-2 de 05.1-CONTEXT.md; respuestas del usuario del 2026-12-08 a las preguntas 2, 11, 12, 13 y 14 (c) y (d) de [17](17-navigation.md) §8.
- **Ampliada por ADR-230** (punto (b): el título «Pantallas» y el engrane forman una fila de encabezado fija y la lista se desplaza debajo; punto (c): la fila «Filtros» queda atenuada e inerte con la configuración o el ritual en el panel de contenido; lecturas R-3 y R-7 de la UI-SPEC 05.1).

### ADR-225 — Ocultar al desplazar y márgenes de la lista con los controles nuevos (amplía ADR-065, ADR-091 y ADR-166; modifica ADR-170)
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** (a) en la pantalla exterior la cápsula, los círculos de Filtros y Configuración, el «+» y el menú «Más» se ocultan al desplazar la lista hacia abajo y reaparecen al subir o al detenerse el desplazamiento, con la animación del riel (D4; amplía ADR-065, ADR-091 y ADR-166 a los controles nuevos); (b) en la pantalla interior solo el «+» lo hace, con la lista de contenido, y la barra lateral nunca se oculta (R-1), lo que sustituye ADR-211 Q4; (c) la lista no reserva una columna: lleva un margen final de unos 64 dp solo donde el texto quedaría tapado, aplicado al texto de las filas y no a su fondo ni a su swipe, y su margen inferior deja libre el «+» y no un riel apilado (modifica ADR-170; ADR-171 punto 31 se conserva).
- **Descartadas:** reservar una columna vacía para los controles; mantener el margen inferior del riel apilado; aplicar el margen final al fondo o al swipe de las filas.
- **Motivo:** decisiones D4 y D14 y lectura R-1 de 05.1-CONTEXT.md; petición del usuario del 2026-12-08 («La lista no debe reservar una columna vacía; basta con un padding derecho pequeño»); respuestas del usuario del 2026-12-08 a las preguntas 1 y 14 (f) de [17](17-navigation.md) §8.
- **Modificada por ADR-230** (punto (c): el margen final de unos 64 dp se aplica por igual al texto de todas las filas de las listas de un panel, no solo donde quedaría tapado; lectura R-5 de la UI-SPEC 05.1).
- **Modificada por ADR-232** (punto (c): el margen final se aplica a todos los elementos de la lista de un panel salvo el título: filas, fila de chips con «Quitar filtro», encabezados de grupo, «Ver todas» y estados vacíos).
- **Modificada por ADR-234** (punto (c): el margen de la lista pasa de unos 64 dp a 76 dp).
- **Modificada por ADR-247** (punto (c): con los círculos arriba, la lista deja bajo el título el espacio de los círculos; en modo diestro el margen final queda también fuera de la zona que se toca de la fila; el margen inferior no cambia).

### ADR-226 — Modo zurdo con los controles nuevos (amplía ADR-188 y ADR-189)
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** en modo zurdo todos los controles flotantes de la pantalla exterior (cápsula, círculos de Filtros y Configuración y «+») pasan en espejo a la izquierda, y el menú «Más» se abre hacia el lado del contenido (amplía ADR-189). En la pantalla interior la barra lateral va a la derecha (ADR-188) y el «+» abajo a la izquierda del contenido. ADR-191 (nada más cambia de lado) no cambia.
- **Descartadas:** ninguna registrada.
- **Motivo:** decisión D3 del usuario del 2026-12-08.
- **Ampliada por ADR-233** (en un panel el margen de unos 64 dp de la lista pasa al inicio y desplaza todo el contenido de las filas, el círculo «Marcar como hecha» incluido).
- **Modificada por ADR-234** (en espejo, la cápsula y los círculos van a 18 dp del borde izquierdo y el margen de la lista es de 76 dp).

### ADR-227 — Material y movimiento de la navegación Liquid Glass
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** (a) el vidrio completo se hace en la fase 5.1 en todas las burbujas, el menú «Más» y la barra lateral: blur real con `GlassBackend` y el respaldo sin blur, borde de 1 dp con el brillo arriba (`glass.rim.*`) y una sombra suave (`glass.shadow`, ADR-229) (D10); radio `glass.blur.rail` en la cápsula, los círculos, el «+» y el menú «Más» y `glass.blur.sheet` en la barra lateral; tarjetas y calendario no llevan vidrio; (b) la píldora se desliza con `spring.snappy` y se estira en la dirección del movimiento, en proporción a la velocidad y con tope (efecto «gota»); es de vidrio neutro con el rol de selección (`selection`), sin tinte de acento, y el icono activo va en acento; (c) al cambiar de sección la lista se desliza en vertical con `spring.snappy` (D5): al ir a una sección más abajo en la cápsula la lista nueva entra desde abajo, y al revés; solo se desliza el contenido, nunca la barra lateral; (d) al pulsar un segmento, un círculo, el «+», una opción de «Más» o, si llevan pulsación, una fila de la barra lateral, el control escala a `press.scale.control` (0,92, ADR-229) con `spring.press` y un brillo sutil (`press.brighten`); `press.scale` (0,96, ADR-106) sigue para el resto de la app; (e) con reducir movimiento, `spring.reduced`, sin estiramiento y fundido `motion.fade.reduced`; (f) los fotogramas se vuelven a medir en el Fold con `measure-frames.sh` y un resultado claramente peor que el de ADR-220 se informa al usuario.
- **Descartadas:** dejar el pulido del material para la fase de pulido visual (D2 lo dejaba abierto; D10 lo hace ahora); un token de spring nuevo para la píldora; tinte de acento en la píldora; cambiar `press.scale` en toda la app o quedarse en 0,96 en estos controles; que la lista nueva entre en el sentido contrario.
- **Motivo:** petición del usuario del 2026-12-08 («MATERIAL LIQUID GLASS»), decisiones D5 y D10 y respuestas del usuario del 2026-12-08 a las preguntas 3, 4, 5, 6, 8 y 14 (e) de [17](17-navigation.md) §8.
- **Modificada por ADR-230** (punto (c): «más abajo» se lee en el orden de la forma mostrada, la cápsula con el menú «Más» en un panel y las filas de «Pantallas» en dos; lectura R-4 de la UI-SPEC 05.1).
- **Ampliada por ADR-231** (punto (c): el deslizamiento es solo entre secciones; ir a una pantalla que no es sección o volver de ella se hace con un fundido `motion.fade`).
- **Modificada por ADR-237** (punto (f): «claramente peor que el de ADR-220» pasa a ser más de 1 ms peor, en la media de p90, que la versión anterior al cambio, medida en la misma sesión).
- **Ampliada por ADR-247** (punto (b): el nombre de la sección se ve un instante junto a la píldora tras un cambio de sección; con reducir movimiento solo se funde).

### ADR-228 — Fundido entre la cápsula y la barra lateral al plegar o desplegar (modifica ADR-206)
- **Estado:** Aprobada por el usuario el 2026-12-08 ([17](17-navigation.md) §8, respuesta «Approve with all recommendations»).
- **Decisión:** cuando la ventana cambia de un panel a dos o al revés, la forma vieja de los controles se funde en la nueva con `motion.fade` (180 ms); la sección activa se conserva y la píldora ya está sobre ella; no hay morph compartido. Si plegar recrea la actividad y el fundido no es viable, se acepta el cambio sin animación, como hoy (ADR-206). Se mantiene un solo hueco `key("content")` en `AdaptiveRoot` (ADR-214) y el layout sigue al tamaño de la ventana (ADR-195). Modifica ADR-206 (sin animación prometida) para los controles: el fundido se promete cuando es viable. Sustituye los «unos 250 ms» de D11.
- **Descartadas:** un morph compartido de la cápsula a la barra lateral (podría volver en la fase de pulido); el cambio de golpe cuando el fundido es viable; un token nuevo de 250 ms.
- **Motivo:** decisión D11 del usuario del 2026-12-08, la petición («Si es viable, anima la transición») y la respuesta del usuario del 2026-12-08 a la pregunta 7 de [17](17-navigation.md) §8.
- **Ampliada por ADR-232** (punto (e): el fundido no es viable porque la actividad se recrea al cambiar de tamaño; el cambio de forma es instantáneo, como ya admitía esta ADR).

### ADR-229 — Tokens de la navegación Liquid Glass: `press.scale.control` y `glass.shadow` (amplía ADR-103 y ADR-106)
- **Decisión:** el usuario aprueba dos tokens nuevos de [01](01-design.md) (2026-12-08): (a) `press.scale.control` 0,92 en el grupo de springs y movimiento (§8): escala al pulsar de los controles de navegación de [17](17-navigation.md) (segmentos de la cápsula, círculos de Filtros y Configuración, «+», opciones de «Más» y, si llevan pulsación, las filas de la barra lateral), con `spring.press` y `press.brighten`; `press.scale` sigue en 0,96 para el resto de la app; (b) `glass.shadow` en el grupo de vidrio (§3.1): la sombra suave y difusa de la cápsula, los círculos, el «+», el menú «Más» y la barra lateral; su valor **se elige en el dispositivo durante la fase 5.1**, como los tokens de vidrio de la fase 0, y se anota en [01](01-design.md) y en esta ADR al fijarse. Además, `spring.snappy` pasa a tener momento (la píldora y el deslizamiento de la lista al cambiar de sección, ADR-227) y el fundido al plegar usa `motion.fade` (ADR-228): no se crean tokens de spring ni de fundido nuevos.
- **Descartadas:** cambiar `press.scale` a 0,92 en toda la app; quedarse en 0,96 en los controles de navegación; un token de spring nuevo de 350–450 ms; un token de fundido de 250 ms; sin sombra.
- **Motivo:** respuestas del usuario del 2026-12-08 a las preguntas 3, 4, 5 y 7 de [17](17-navigation.md) §8 («Approve with all recommendations»). El 0,92 viene de la petición del usuario; el valor de la sombra queda por medir en el Z Fold.
- **Ampliada por ADR-236** (el token de spring de 350–450 ms se descartó aquí solo para la píldora; el morph tiene los suyos, `spring.morph.open` y `spring.morph.close`).
- **Modificada por ADR-253** (el valor de `glass.shadow`: 12 dp, elegido por el usuario en el Z Fold el 2026-12-10).

### ADR-230 — Lecturas R-3 a R-8 de la UI-SPEC de la fase 5.1 (modifica ADR-225 y ADR-227; amplía ADR-222, ADR-223 y ADR-224)
- **Estado:** Aprobada por el usuario el 2026-12-08 (respuesta «Accept all 6 (Recommended)» a las lecturas R-3 a R-8 de `.planning/phases/05.1-liquid-glass-navigation/05.1-UI-SPEC.md`, aceptadas tal como están escritas).
- **Decisión:** (R-3) en la barra lateral el título «Pantallas» y el engrane forman **una sola fila de encabezado fija** de 48 dp, arriba del panel; la lista de secciones (las seis filas de «Pantallas», Tags, Fechas y Archivos recientes) se desplaza debajo y se recorta en el borde inferior del encabezado; el título deja de desplazarse con la lista (amplía ADR-224 (b)). (R-4) El sentido del deslizamiento de la lista al cambiar de sección se lee en el **orden de la forma mostrada**: en un panel, Pendientes, Notas, Terminadas y luego las opciones de «Más» (Migradas, Canceladas, Ritual); en dos paneles, el orden de las filas de «Pantallas»; como los dos órdenes difieren, el mismo cambio puede deslizarse al revés en la otra forma (modifica ADR-227 (c), que decía «en la cápsula»). (R-5) El margen final de unos 64 dp se aplica **por igual al texto de todas las filas** de las cinco listas y de la vista de un día en un panel, no solo a las que quedan detrás de un control: un margen que dependiera de la posición haría que el texto se reacomodara al desplazar la lista; sigue sin aplicarse al fondo ni al swipe de las filas (modifica ADR-225 (c) y la frase «solo donde el texto importante quedaría tapado» de D14 y de [17](17-navigation.md) §3.6). (R-6) La cápsula y los círculos van a 8 dp del borde y el «+» sigue a 16 dp: sus ejes **no se alinean** (unos 10 dp entre centros); D14 y ADR-222 (d) se aplican al pie de la letra (amplía ADR-222). (R-7) Con la configuración o el ritual en el panel de contenido, pantallas sin filtro (ADR-174), la fila «Filtros» de la barra lateral queda **atenuada (`textDim`), plegada e inerte** (amplía ADR-224 (c)). (R-8) El velo del menú «Más» cubre toda la ventana, **también la cápsula, los círculos y el «+»**; solo un toque sobre él (o «atrás») cierra el menú, sin cambiar la sección ni llegar a lo que hay debajo, y los arrastres sobre el velo se consumen sin hacer nada (amplía ADR-223).
- **Descartadas:** (R-3) fijar todo el bloque «Pantallas» (unos 330 dp, demasiado alto para la pantalla interior de 704 dp) o que el engrane se desplace con la lista (rechazado en la respuesta 12 de [17](17-navigation.md) §8); (R-4) usar siempre el orden de la cápsula también en dos paneles; (R-5) un margen solo en las filas que quedan detrás de un control; (R-6) alinear los ejes llevando el «+» a 6 dp o la cápsula a 18 dp (cambiaba un número fijado); (R-7) desplegar la fila sin nada a lo que aplicar el filtro; (R-8) un velo que deja libres la cápsula y los círculos.
- **Motivo:** lecturas R-3 a R-8 de la UI-SPEC de la fase 5.1, donde [17](17-navigation.md) admitía dos lecturas; el gsd-ui-checker aprobó la UI-SPEC (0 BLOCK) y señaló en un FLAG que R-5 estrechaba la frase de D14; el usuario las confirmó todas sin cambios el 2026-12-08. Los valores propuestos P-1 a P-17 de esa UI-SPEC **no** forman parte de esta decisión: siguen propuestos y se validan en la revisión en el dispositivo.
- **Ampliada por ADR-231** (las dos consideraciones de la UI-SPEC que quedaron sin resolver: ventana baja y cambios que no son entre secciones).
- **Modificada por ADR-232** (R-5: el margen final de unos 64 dp va en todos los elementos de la lista de un panel salvo el título, no solo en el texto de las filas; los fondos y los swipes siguen llegando al borde).
- **Modificada por ADR-233** (R-5 en modo zurdo: el margen de unos 64 dp va en el inicio y desplaza todo el contenido de la fila, el círculo «Marcar como hecha» incluido, no solo su texto).
- **Modificada por ADR-234** (R-6 deja de regir: la cápsula y los círculos pasan a 18 dp del borde y su eje coincide con el del «+»; R-5: el margen de la lista pasa de 64 dp a 76 dp).
- **Modificada por ADR-247** (R-5: en modo diestro el margen final de 76 dp se aplica al texto y también queda fuera de la zona que se toca de la fila; no depende de la posición, como antes).

### ADR-231 — Ventana baja y cambios a pantallas que no son sección (amplía ADR-222, ADR-227 y ADR-230)
- **Estado:** Aprobada por el usuario el 2026-12-08 (respuestas a las preguntas Q3 y Q4 de `.planning/phases/05.1-liquid-glass-navigation/05.1-UI-SPEC.md`, las dos consideraciones que la sonda de UI dejó sin resolver).
- **Decisión:** (a) **Ventana baja** (respuesta «Circles join the bottom stack»): cuando una ventana de un panel es demasiado baja para que los círculos de arriba y la pila de abajo (cápsula y «+») quepan sin solaparse, Configuración y Filtros pasan a ir **justo encima de la cápsula**, en la misma columna del lado del pulgar, como dos círculos separados de 52 dp y con los mismos huecos (12 dp entre ellos y 12 dp entre Filtros y la cápsula); de arriba abajo: Configuración, Filtros, cápsula, «+». Con una altura normal siguen arriba, debajo del título (amplía ADR-222 (c)). (b) **Cambios a pantallas que no son sección** (respuesta «Crossfade, no slide»): ir a una pantalla que no es una sección o volver de ella (la vista de un día, la configuración y cualquier otra pantalla que no sea sección) no desliza la lista: el contenido se funde con el `motion.fade` existente (180 ms). Solo el cambio de una sección a otra se desliza (amplía ADR-227 (c) y ADR-230 R-4). No se crea ningún token.
- **Descartadas:** dejar que los círculos y la pila se solapen en una ventana baja; deslizar también hacia o desde las pantallas que no son sección con un sentido inventado.
- **Motivo:** la sonda de consideraciones de UI de la fase 5.1 dejó sin resolver el desbordamiento de la cápsula en una ventana baja (E1) y el sentido del deslizamiento hacia pantallas sin posición en la forma (E12); el usuario respondió las dos el 2026-12-08.
- **Modificada por ADR-232** (punto (a): si la ventana es tan baja que ni la columna apilada cabe sin solaparse, por debajo de unos 470 dp, Configuración y Filtros se ocultan y solo quedan la cápsula y el «+»; vuelven al crecer la ventana).
- **Sustituida en parte por ADR-235** (punto (b): abrir la configuración o la vista de un día desde su control y, en un panel, el ritual, y volver, pasa al morph de pantalla completa; todos los demás cambios conservan el fundido, ADR-236).

### ADR-232 — Respuestas a las preguntas abiertas de la investigación de la fase 5.1 (modifica ADR-231 y ADR-230; amplía ADR-221, ADR-223 y ADR-228)
- **Estado:** Aprobada por el usuario el 2026-12-08 (respuestas a las preguntas abiertas 1 a 4 de `.planning/phases/05.1-liquid-glass-navigation/05.1-RESEARCH.md`).
- **Decisión:** (a) **Ventana demasiado baja incluso para la columna apilada:** cuando una ventana de un panel es tan baja que ni la columna apilada de ADR-231 (a) (Configuración, Filtros, cápsula y «+») cabe sin solaparse (por debajo de unos 470 dp de alto, por ejemplo la mitad de la pantalla exterior en pantalla dividida), los círculos de **Configuración y Filtros se ocultan**: solo se muestran la cápsula y el «+». Vuelven a aparecer, en el lugar que corresponda a la altura, cuando la ventana crece (modifica ADR-231 (a)). (b) **Margen final en todos los elementos de la lista:** en un panel, el margen final de unos 64 dp se aplica a todos los elementos de la lista salvo el título de la pantalla: las filas, la fila de chips del filtro activo con «Quitar filtro», los encabezados de grupo, «Ver todas» y los estados vacíos. Los fondos y los swipes siguen llegando al borde (modifica ADR-230 R-5 y [17](17-navigation.md) §3.6). (c) **ADR-221 en todas las correcciones de la lista:** cualquier corrección de la lista «Problemas de formato» que se descarte cierra la lista para que el aviso con «Ver qué pasó» sea visible: «Corregir todo» (`onConfirmFixAll`), la corrección de un encabezado (`onConfirmHeadingFix`), «Pasar a nivel superior» (`onFixHoist`) y «Hacer subtarea de la anterior» (`onFixChild`) (amplía ADR-221, que nombraba solo las dos primeras). (d) **Lectura confirmada de «la píldora sobre "Más"»:** el criterio «con Migradas, Canceladas o el ritual activos, la píldora está sobre "Más" y el segmento muestra su icono» se comprueba en un panel con Migradas y Canceladas; el ritual en un panel ocupa toda la pantalla sin controles flotantes ([17](17-navigation.md) §3.2), así que su caso se prueba con una prueba unitaria del mapeo de la sección a su segmento; en dos paneles la fila del ritual en «Pantallas» lleva la píldora (amplía ADR-223, punto D9). (e) **Nota sin decisión del usuario (ya permitida por ADR-206 y ADR-228):** el fundido al plegar o desplegar no es viable, porque la actividad se recrea al cambiar de tamaño (`MainActivity` no declara `configChanges`); el cambio de forma es instantáneo, sin animación.
- **Descartadas:** (a) aceptar que los círculos se solapen con la cápsula (recomendación por defecto de la investigación), encoger los huecos o desplazar la columna; (b) poner el margen solo en el texto de las filas y dejar que un círculo tape «Quitar filtro» u otro elemento; (c) cerrar la lista solo en «Corregir todo» y la corrección de un encabezado; (d) mostrar los controles flotantes sobre el ritual en un panel para poder ver la píldora; (e) declarar `configChanges` solo para conseguir el fundido.
- **Motivo:** preguntas abiertas 1 a 4 y trampa 7 («Pitfall 7») de la investigación de la fase 5.1 (05.1-RESEARCH.md); el usuario respondió las cuatro preguntas el 2026-12-08. La nota (e) recoge un hecho del código (AndroidManifest.xml) que ADR-206 y ADR-228 ya admitían.
- **Modificada por ADR-233** (punto (b) en modo zurdo: el margen de unos 64 dp va en el inicio y, en las filas, abarca todo su contenido, el círculo «Marcar como hecha» incluido; en modo diestro no cambia).
- **Modificada por ADR-234** (punto (b): el margen de la lista pasa de 64 dp a 76 dp, en los mismos elementos y del mismo lado).

### ADR-233 — Modo zurdo: el margen de la lista desplaza todo el contenido de la fila (modifica ADR-230 R-5 y ADR-232 (b); amplía ADR-226)
- **Estado:** Aprobada por el usuario el 2026-12-09 (respuesta «option 1 — shift the whole row content» al punto abierto del modo zurdo de `.planning/phases/05.1-liquid-glass-navigation/deferred-items.md`).
- **Decisión:** en modo zurdo, en un panel, el margen de unos 64 dp de [17](17-navigation.md) §3.6 va en el lado del inicio (la izquierda) y en las filas se aplica a **todo su contenido**, no solo al texto: el círculo «Marcar como hecha» y el texto se desplazan juntos, de modo que nada que se pueda tocar de la fila queda bajo los controles que flotan a la izquierda (los círculos de Configuración y Filtros, la cápsula y el «+»). Los demás elementos de la lista salvo el título (la fila de chips del filtro activo con «Quitar filtro», los encabezados de grupo, «Ver todas» y los estados vacíos) llevan el mismo margen en el inicio sobre todo su contenido, como ya hacía ADR-232 (b) en el final. Los fondos y los swipes de las filas siguen llegando al borde. En modo diestro no cambia nada: el margen va en el final, en el texto de las filas y en los demás elementos (ADR-230 R-5, ADR-232 (b)). Con dos paneles no hay margen. Amplía ADR-226 (lo que pasa al lado izquierdo en modo zurdo); ADR-191 no cambia.
- **Descartadas:** dejar el margen solo en el texto de las filas y aceptar que el círculo «Marcar como hecha» de una fila quede bajo los círculos o la cápsula hasta que se desplace la lista.
- **Motivo:** en 05.1-07 y 05.1-08 se vio que, en modo zurdo, los círculos (de 8 a 60 dp del borde izquierdo) y la cápsula flotan sobre el inicio de las filas, donde está su círculo «Marcar como hecha», y un toque ahí llegaba al control flotante; §3.6 solo apartaba el texto. El usuario eligió el 2026-12-09 desplazar todo el contenido de la fila.
- **Modificada por ADR-234** (el margen del inicio pasa de 64 dp a 76 dp; las reglas de lado no cambian).

### ADR-234 — Alineación de la cápsula y los círculos con el «+» (modifica ADR-222, ADR-225, ADR-226, ADR-230 R-5 y R-6, ADR-232 (b) y ADR-233)
- **Estado:** Aprobada por el usuario el 2026-12-09 (respuesta «1.A»; `.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-MORPH.md`).
- **Decisión:** (a) en un panel, la cápsula de secciones y los círculos de Configuración y Filtros van a **18 dp** del borde (antes 8 dp); el «+» no se mueve. Los ejes coinciden: 18 + 52/2 = 44 dp, igual que el «+» de 56 dp a 16 dp (16 + 56/2 = 44 dp). En modo zurdo, lo mismo en espejo (ADR-226). (b) El margen de la lista de un panel pasa de 64 dp a **76 dp**, en los mismos elementos y con las mismas reglas de lado (ADR-232 (b), ADR-233). De dónde salen los números: los 64 dp venían de la decisión D14 y dejaban 4 dp libres tras la cápsula (8 + 52 = 60 dp); con 76 dp quedan 4 dp libres tras el «+», que es ahora el control que más entra en la pantalla (16 + 56 = 72 dp), y 6 dp tras la cápsula y los círculos (18 + 52 = 70 dp). (c) Los umbrales de ventana baja de ADR-231 (a) y ADR-232 (a) se vuelven a comprobar con la geometría nueva y la misma fórmula; como solo suma medidas **verticales** (alto de los círculos, de la cápsula y del «+», huecos y márgenes de arriba y abajo), la distancia al borde no entra en ella y el umbral de unos 470 dp no cambia.
- **Descartadas:** la opción B (cápsula y círculos a 16 dp del borde, el mismo borde que el «+», y margen de 72 dp); conservar R-6 (ejes sin alinear, 8 dp y 16 dp).
- **Motivo:** petición del usuario del 2026-12-09 («El padding de el carrucel asi como los botones de config y lso filtros es menor al padding que tiene el boton de "+" por lo que no se ven alineados, debes de hacer más grande su padding para que se vea alineado»).
- **Modificada por ADR-250** (2026-12-12: la columna de los controles en un panel y los círculos arriba del todo).

### ADR-235 — Transiciones morph: todo lo que se abre nace de su origen (sustituye en parte ADR-173 punto 48, ADR-174 punto 57, ADR-178, ADR-223 y ADR-231 (b); amplía [01](01-design.md) §8)
- **Estado:** Aprobada por el usuario el 2026-12-09, junto con [18](18-morph-transitions.md) (respuesta «1.A , 2.Recommended, 3.Recommended, 4.recommended, 5.recommended»).
- **Decisión:** todo lo que se abre (menú, popover, panel o pantalla) nace del elemento que lo abrió y vuelve a él al cerrar, con un solo sistema reutilizable y tres tipos de destino (anclado, panel y pantalla completa), según [18](18-morph-transitions.md). Sustituye el movimiento de las hojas (ADR-173 punto 48), de la hoja del filtro (ADR-174 punto 57), del panel «Ver qué pasó» (ADR-178 punto 38), del menú «Más» (ADR-223 y la UI-SPEC de la fase 5.1) y el fundido de ADR-231 (b) al abrir la configuración o un día. Corrige la frase de [17](17-navigation.md) §2 «No incluye» solo en cuanto al movimiento de lo que se abre: el morph de la cápsula a la barra lateral al plegar sigue descartado (ADR-228, ADR-232 (e)). **Aprobado por el usuario el 2026-12-09:** (1) **alcance:** va dentro de la fase 5.1; (2) **Filtros:** en un panel es un popover anclado al círculo que crece hacia abajo y hacia el lado interior; en la barra lateral sigue en línea, con una animación corta de expandir y plegar; (3) **cambios de sección** (cápsula, «Pantallas», Migradas y Canceladas, «Ver todas»): conservan el deslizamiento vertical; (4) **día del calendario:** abre la vista de día como morph de pantalla completa desde ese día; (5) **panel de edición:** acoplado abajo, donde está hoy la hoja, con el teclado debajo.
- **Descartadas:** una fase 5.2 nueva; mantener las hojas que suben desde abajo; animaciones hechas a mano por pantalla; un diálogo de edición centrado; el morph en los cambios de sección.
- **Motivo:** petición del usuario del 2026-12-09 («TODO lo que se abre debe NACER del elemento que lo abrió (morph de Liquid Glass)»), el inventario de los puntos que abren algo y sus respuestas del mismo día (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-MORPH.md`).
- **Ampliada por ADR-236** (las respuestas a las preguntas de [18](18-morph-transitions.md) §8).

### ADR-236 — Respuestas a las preguntas abiertas de las transiciones morph (amplía ADR-235, ADR-106 y ADR-229)
- **Estado:** Aprobada por el usuario el 2026-12-09 (respuesta «1.A , 2.Recommended, 3.Recommended, 4.recommended, 5.recommended» al mensaje que pedía aprobar [18](18-morph-transitions.md) y ADR-235 con estas recomendaciones y daba los detalles menores por aceptados salvo objeción).
- **Decisión:** (a) **Springs:** dos tokens nuevos en [01](01-design.md) §8: `spring.morph.open` (ζ 0,80 · rigidez 247, unos 400 ms con un rebote ligero) y `spring.morph.close` (ζ 1,00 · rigidez 504, unos 280 ms). ADR-229 había descartado un token de 350–450 ms, pero solo para la píldora, que sigue con `spring.snappy`. (b) **Tarjeta → edición:** viajan el texto y los tags; el círculo y la fecha se funden; el contenido del panel no cambia y en reposo es de vidrio (también el de una fila mal formada). (c) **Tiempos:** escalonado de 25 ms; el contenido de un panel empieza a fundirse al 50 % de la expansión. (d) **Filtros:** el popover mide 320 dp de ancho como máximo y se desplaza por dentro; cada fila o bloque es una opción del escalonado; el «Filtros» en línea usa `spring.snappy`. (e) **Reducir movimiento:** durante el gesto atrás no se mueve nada hasta soltar. (f) **Velo:** negro con alfa 0,32 más el desenfoque pedido, cuyo radio elige el usuario en el Fold. (g) **Orígenes:** «Ver qué pasó», su botón; «Corregir» de una fila, la tarjeta entera; el selector de hora, panel acoplado abajo desde su botón; «Más» al soltar un arrastre, su segmento; el compositor de hijas, su botón, y se cierra con el fundido corto. (h) **Dos paneles:** la configuración y la vista de un día llenan el panel de contenido y la barra lateral sigue a la vista. (i) **Ritual:** en un panel, morph desde su fila de «Más», con vuelta al segmento «Más»; en dos, deslizamiento. (j) **Origen no visible:** siempre el mismo fundido y escala corta. (k) **A la vez:** una apertura y un cierre se animan a la vez; si dos superficies apiladas se cierran juntas, solo la de abajo hace el morph. (l) **Otros cambios** a una pantalla que no es sección o desde ella: conservan el fundido de ADR-231 (b). (m) **Medición previa:** antes de construir ningún morph se mide en el Fold el costo del desplazamiento de la lista y, si supera ADR-220, se pregunta al usuario. (n) Las aperturas por teclado y el `ContextMenu` quedan fuera, para [16](16-dex-keyboard.md).
- **Descartadas:** añadir el círculo y la fecha al panel de edición; un panel de edición sólido; reutilizar los springs existentes (ninguno cae en los dos rangos pedidos); el morph del ritual en dos paneles.
- **Motivo:** respuestas del usuario del 2026-12-09 a las preguntas de [18](18-morph-transitions.md) §8; las recomendaciones y las medidas de los springs vienen de `.planning/phases/05.1-liquid-glass-navigation/05.1-RESEARCH-MORPH.md`.
- **Modificada por ADR-237** (punto (m): la medición previa está hecha y el usuario la aceptó; en lo que sigue el límite no es ADR-220 sino la versión anterior al cambio, medida en la misma sesión).
- **Modificada por ADR-238** (punto (f): el velo solo atenúa, sin desenfoque; y la escala corta del punto (j) es 0,92).
- **Modificada por ADR-239** (punto (b), «el contenido del panel no cambia»: el panel de edición se rediseña; lo que viaja sigue igual, salvo los chips que quedan fuera de la vista).
- **Ampliada por ADR-256** (decisiones de implementación del morph: cuándo se asienta un vuelo, el teclado al cerrar, dar la vuelta a un vuelo, el gesto atrás a mitad de un vuelo).

### ADR-237 — Costo de fotogramas: se acepta el medido el 2026-12-09 y cada cambio se compara con la versión anterior (modifica ADR-218, ADR-220, ADR-227 (f) y ADR-236 (m))
- **Estado:** Aprobada por el usuario el 2026-12-09 (respuesta «Yes» a la pregunta «Shall I accept today's scrolling speed, use that new comparison rule, and continue with "+" and the task card?»).
- **Decisión:** (a) **Se acepta la velocidad de desplazamiento medida el 2026-12-09** en el Z Fold, en vez de la cifra de ADR-220 (p90 entre 8,9 y 10,9 ms). (b) **Regla nueva:** desde aquí cada cambio se mide contra la **versión anterior a él, en la misma sesión**; si la **media de p90** es **más de 1 ms peor**, se pregunta al usuario. Una cifra fija de otro día no es el límite. (c) **Se sigue con el morph** (el «+» y la tarjeta de tarea). El vidrio, el radio del blur y la compilación no cambian, y quitar el blur durante el vuelo sigue siendo una decisión del usuario ([18](18-morph-transitions.md) §4.5).
- **Medido:** p90 medio del desplazamiento de la lista sin y con el mecanismo del morph, en pasadas alternadas a 120 Hz: plegado 9,9 y 10,1 ms; desplegado en horizontal 11,4 y 11,5 ms. El mecanismo cuesta 0,1–0,2 ms, pero las tres pasadas desplegadas con él (de 11,4 a 11,5 ms) superan los 10,9 ms de ADR-220, igual que las tres sin él. En una segunda sesión del mismo día, en horizontal y con dos pasadas por versión, el final de la fase 5 dio 10,9 y 10,8 ms (10,6 ms de media el 2026-12-08), el código anterior a la barra lateral 10,8 y 11,0, el de la barra lateral 11,5 y 11,2, y el actual sin el mecanismo 11,0 y 11,1. La diferencia entre el final de la fase 5 y el código actual (unos 0,2 ms) cabe en lo que varía una misma versión de una sesión a otra (de 11,0 a 11,4 ms), así que no se aisló ninguna causa; la barra lateral dio lo más lento, pero dos pasadas no lo demuestran.
- **Descartadas:** mantener los 10,9 ms de ADR-220 como límite (la misma versión da cifras distintas cada día); buscar un mecanismo más barato antes de seguir; seguir buscando la causa (el usuario la pidió primero y la segunda sesión no la aisló).
- **Motivo:** la puerta A del plan 05.1-16 salió por encima de la cifra de ADR-220 sin que el mecanismo fuera la causa; una comparación con números de otro día no separa el costo de un cambio de la variación entre sesiones (`.planning/phases/05.1-liquid-glass-navigation/05.1-16-SUMMARY.md`).

### ADR-238 — Velo sin desenfoque y escala corta de 0,92: valores del morph elegidos en el Fold (modifica ADR-236 (f) y (j) y aclara ADR-223)
- **Estado:** Aprobada por el usuario el 2026-12-09 (respuesta «El 0 sin blur me gusta, el archivo actual es la copia, el fase de ve bien» a la revisión del plan 05.1-21, tras probar en el Z Fold las versiones con 8 dp, sin desenfoque y otra vez con 8 dp).
- **Decisión:** (a) **El velo solo atenúa:** negro con alfa 0,32, como hasta ahora, y **nada de lo que cubre se desenfoca**. Se quita el desenfoque del código, en vez de dejarlo a 0. Revierte el desenfoque de ADR-236 (f) y el «algo desenfocado» de la petición original del usuario. El vidrio de las superficies (`GlassSurface`) no cambia. (b) **La «escala corta»** del «fundido y escala corta» ([18](18-morph-transitions.md) §3.5) es **0,92**, la propuesta, confirmada.
- **Medido:** p90 medio de abrir y cerrar la edición de una tarjeta, plegado, en la misma sesión: 16,7 ms antes del morph; con el morph y sin desenfoque 14,9 ms (**una sola pasada**); con 4, 8 y 12 dp de desenfoque 23,4, 22,4 y 19,5 ms (tres pasadas cada uno), los tres más de 1 ms peores (ADR-237). Desplegado y con el compositor no se midió.
- **Descartadas:** un desenfoque de 4, 8 o 12 dp en el velo; dejar el desenfoque en el código con radio 0.
- **Motivo:** preferencia del usuario al verlo en el Fold. «El fase» se leyó como «el fade» (el fundido y escala corta). Las cifras están en `.planning/phases/05.1-liquid-glass-navigation/05.1-21-SUMMARY.md`.

### ADR-239 — Rediseño del panel de crear y editar (modifica ADR-104, ADR-173 y ADR-236 (b))
- **Estado:** Aprobada por el usuario el 2026-12-09 (petición con imagen de referencia y respuesta «1.A , 2.A , 3.A , 5.A»).
- **Decisión:** (a) **Orden:** título, campo «Tags», fila de tags, acciones en dos columnas y pie con «Borrar» y «Guardar cambios» ([06](06-task-actions.md) §3.4.1). (b) **Tags:** una fila horizontal que nunca salta de línea, de píldoras rellenas con el color del tag (el de su nombre, ADR-092): asignadas con «×» y después disponibles con «+», algo más atenuadas. Escribir filtra; sin coincidencias aparece «+ Crear «texto»». Se quitan los chips sueltos y la lista de sugerencias. (c) **Acciones** como píldoras tonales de unos 52 dp, con icono. (d) **Crear:** la misma fila de tags; conserva el interruptor tarea/nota, sin «Borrar». (e) **Mal formadas:** solo sus correcciones, con los botones nuevos. (f) **Tres componentes compartidos:** píldora de tag, botón de acción y confirmación; iconos propios, sin dependencias. (g) **Al pulsar** se reutiliza `press.scale` 0,96 en vez de «~0,95». (h) Se construye en la fase 5.1, antes de los planes 22 a 27. No cambia cómo se guarda ni cómo se añaden hijas.
- **Descartadas:** una fase aparte; tags en varias líneas; colores de tag elegidos a mano; un token nuevo de escala al pulsar; cambiar el interruptor de crear por un botón «Crear como nota».
- **Motivo:** petición del usuario del 2026-12-09 (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-EDIT-PANEL.md`). En la imagen los tags disponibles se ven tan vivos como los asignados; manda el texto, que los pide más atenuados.
- **Ampliada por ADR-243** (lo escrito en el campo «Tags» sin confirmar no se guarda).

### ADR-240 — Convertir una tarea en nota, y «Deshacer» al convertir en los dos sentidos (amplía ADR-057; sustituye en parte ADR-138)
- **Estado:** Aprobada por el usuario el 2026-12-09 (decisiones 1.A, 2.A y 3.A).
- **Decisión:** (a) **Solo las pendientes** `[ ]` ofrecen «Convertir en nota»: las hechas, migradas y canceladas perderían su estado. Tampoco las `[?]`: lectura del orquestador de esta decisión (perderían su carácter), comunicada al usuario sin objeción el 2026-12-09. (b) Cambia **una línea**, `- [ ] texto` → `- texto`; hijas, tags y fecha quedan igual. (c) **Se guarda también** el texto y los tags sin guardar, en la misma escritura y con un solo «Deshacer», en los dos sentidos. (d) **«Deshacer»** restaura la línea exacta. (e) **Sin regla nueva de visibilidad:** una tarea convertida puede seguir en Pendientes si se muestran notas o tiene subtareas pendientes. (f) Una conversión que se leería de otra manera se rechaza sin escribir (ADR-114).
- **No se conserva:** el vínculo con la original si la tarea es la **copia de una migrada** (ADR-086): la original deja de verse en Pendientes y des-migrarla ya no borra la copia. El usuario pidió saber antes de implementar qué no se puede conservar: se le dijo el 2026-12-09, antes de su respuesta «1.A , 2.Yes» («Converting a migrated task, or its copy, would also break the link between them»), y no objetó.
- **Descartadas:** convertir cualquier tarea perdiendo su estado; descartar lo no guardado; ocultar siempre de Pendientes la nota recién convertida.
- **Motivo:** petición y respuestas del usuario del 2026-12-09 (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-EDIT-PANEL.md`). Con (c), el gesto contrario ya no basta para volver atrás, que era el motivo de ADR-138.
- **Ampliada por ADR-243** (al convertir, lo escrito en el campo «Tags» sin confirmar se descarta).

### ADR-241 — Borrar pide confirmación y mantiene «Deshacer» (sustituye en parte ADR-088)
- **Estado:** Aprobada por el usuario el 2026-12-09 en cuanto a la confirmación, que está en su petición. **«Deshacer» se mantiene:** el usuario no respondió a la pregunta 4; se le comunicó que se mantendría y no objetó. Los textos, en ADR-242 (a).
- **Decisión:** «Borrar» abre una confirmación que nace del botón con el morph ([18](18-morph-transitions.md) §3.4, fila 16), encima del panel de edición. Dice que las hijas se borran también y cuántas son. Después de borrar sigue apareciendo «Deshacer».
- **Depende de** las superficies apiladas de [18](18-morph-transitions.md) §3.6, que iba a construir el plan 05.1-23.
- **Descartadas:** un diálogo del sistema; borrar sin confirmación.
- **Motivo:** petición del usuario del 2026-12-09 (`.planning/phases/05.1-liquid-glass-navigation/05.1-REQUEST-EDIT-PANEL.md`).

### ADR-242 — Detalles del panel de crear y editar que el usuario no ha fijado
- **Estado:** **Aprobada**. El punto (a), por el usuario el 2026-12-09 (respuesta «2.Yes») para el caso preguntado, una tarea con varias hijas; los textos de una nota y de una sola hija se deducen de él. Los puntos (b) a (d), en la revisión del Fold del plan 05.1-32, el 2026-12-09: el usuario vio el panel tal como estaba construido y respondió «esta bien y continua»; no cambió ningún valor, y `ActionPillTest` y `TagRowTest` (`theValuesTheUserChoseOnTheFold`) los fijan.
- **Decisión:** (a) **Confirmación:** «¿Borrar esta tarea?» o «¿Borrar esta nota?»; con hijas, debajo, «También se borrará su hija.» o «También se borrarán sus N hijas.»; botones «Dejar como está» (como ADR-210) y «Borrar». (b) **Avisos:** «Convertida en nota» (petición) y, por simetría, «Convertida en tarea». (c) **Coincidencia** al escribir: la de hoy (el tag empieza por lo escrito). (d) **Valores** (se confirman en el Fold): relleno del botón de acción, Surface1 con alfa 0,60 en el tema oscuro y blanco con alfa 0,60 en el claro; «Borrar», `error` con alfa 0,15 y borde `error` con alfa 0,35 en el oscuro, y `error` sólido con texto oscuro en el claro ([01](01-design.md) §4.3); luz interior de los botones de vidrio, del color de su borde y con 0,6 veces el alfa de arriba de ese borde (0,21) en lo más claro, en las dos esquinas opuestas y sin desenfoque (un degradado); sombra de los botones, `glass.shadow`; píldora disponible, su color con alfa 0,70 sobre el panel; píldoras de 32 dp de alto visible; entre píldoras y entre filas de botones `space.sm` y `space.lg`; encima del pie, `space.xxl`.
- **Motivo:** la petición los deja abiertos («ligeramente», «muy tenue», «espacio adicional») o no los menciona. La luz y la sombra de los botones salen de la imagen que acompaña a la petición, que pide seguirla «lo más fiel posible en layout, jerarquía y estilo».
- **La sombra de los botones** es `glass.shadow`, que ADR-253 fija en 12 dp: el usuario aprobó el panel con la de 8 dp, y la revisión del plan 05.1-14 se lo mostró con la de 12 dp.

### ADR-243 — Lo escrito en el campo «Tags» sin confirmar no es un tag (sustituye ADR-173 (44); modifica ADR-173 (47) y ADR-160)
- **Estado:** Aprobada por el usuario el 2026-12-09 (respuesta «1.A»).
- **Decisión:** (a) Un tag solo se añade **tocando una píldora** («+ Crear» incluida) o con **espacio, Enter o «Listo»** (d). Lo que quede escrito al guardar, crear o convertir **no es un tag**. Vale en el compositor, el de hijas y el panel de edición. (b) En consecuencia, ese texto **se descarta sin aviso** y, si no es un nombre válido, **ya no impide guardar**. (c) El error de ADR-160 aparece **al intentar crear** un tag no válido con espacio, Enter o «Listo», y sigue apareciendo, y bloqueando, cuando el texto de la entrada es solo un prefijo de tag. (d) El **«Listo»** del teclado en pantalla, **en el campo «Tags»**, crea el tag escrito como Enter y además oculta el teclado; con un nombre no válido muestra el error de ADR-160 y lo deja escrito; con el campo vacío solo oculta el teclado. En el campo de texto sigue como hoy (ADR-173 (47)). Aprobado por el usuario el 2026-12-09 (respuesta «Yes» a «Should Listo in the Tags field also add the tag?»).
- **Descartadas:** mantener ADR-173 (44).
- **Motivo:** respuesta del usuario del 2026-12-09. Con ADR-239 el campo también sirve para buscar, y una búsqueda abandonada («DOT») se guardaría como tag.

### ADR-244 — Las pantallas completas vuelan sin desenfoque (modifica ADR-235 y ADR-236)
- **Estado:** Aprobada por el usuario el 2026-12-11 («A» a probarlo, y «Se siente fluido, me gusta» tras verlo en el Fold en Configuración).
- **Decisión:** Mientras crece o se encoge, un destino a pantalla completa (Configuración, el ritual en un panel y un día de «Fechas») es vidrio **sin desenfoque**: fondo opaco, tinte y borde. Lo que hay debajo no se captura. En reposo no cambia. Los paneles, menús y popovers conservan el desenfoque también en vuelo.
- **Medido** (Fold plegado, p90, misma sesión, Configuración abierta y cerrada a mano, una toma de cada): antes del morph 14,6 ms; con desenfoque 27,9 ms; sin él 16,2 ms. En «Más» quitarlo solo bajó de 13,0 a 12,6 ms, así que lo conserva.
- **Alcance:** la propuesta nombraba Configuración y «Más»; el ritual y el día comparten el mecanismo con Configuración y van con ella. El usuario supo lo del ritual antes de probarlo; lo del día se le comunicó después.
- **Descartadas:** dejarlo como estaba; quitarlo también en «Más».
- **Motivo:** el usuario notó tirones al abrir Configuración.

### ADR-245 — Configuración en tarjetas de vidrio (modifica ADR-176)
- **Estado:** Aprobada por el usuario el 2026-12-11, con un mockup de referencia (no guardado en el repositorio) y sus respuestas a las seis preguntas.
- **Decisión:** la configuración se rediseña en seis tarjetas de vidrio, sobre un fondo degradado, con controles de vidrio propios, en esta fase ([15](15-settings.md) §4.1). Lleva flecha atrás, que hace lo mismo que el atrás del sistema; con el permiso de almacenamiento concedido, el botón es «Administrar» en lugar de «Conceder acceso»; un reciente no disponible se queda atenuado con un botón pequeño de quitar; en tema claro el degradado es de Latte; con dos paneles, una columna de 600 dp como máximo. La lógica de cada opción no cambia.
- **Modifica ADR-176:** ya no es cierto que no haya botón de volver, ni que «Conceder acceso» se muestre siempre.
- **Descartadas:** dos columnas en la pantalla interior (el panel es demasiado estrecho); ocultar el botón con el permiso concedido.
- **Motivo:** el usuario quiere la configuración en el mismo lenguaje Liquid Glass que la navegación.

### ADR-246 — Detalles de la configuración en tarjetas de vidrio que el usuario no ha fijado
- **Estado:** Propuesta del agente al implementar ADR-245 (2026-12-11); pendiente de que el usuario la vea en el Fold.
- **Decisión:** los valores visuales de [15](15-settings.md) §4.1 que el mockup no fija: todo lo tocable mide 48 dp aunque se dibuje más pequeño (píldoras de 40 dp), así que en la pantalla exterior caben 7 acentos por fila, no 8; la píldora del tema es la neutra de las secciones (`LiquidPill`), no azul como en el mockup; la transición suave del acento se ve dentro de la configuración, y el resto de la app cambia al soltarla; las tarjetas pierden el desenfoque mientras la configuración vuela (como ADR-244); el texto sigue la escala tipográfica de 01, más grande que la del mockup, por lo que algunos rótulos ocupan dos líneas; las tarjetas quedan a 8 dp de los bordes, como en el mockup.
- **No hecho:** que los controles flotantes «pasen de lado con animación» al cambiar «Modo zurdo» (§4.1, tarjeta 2) no tiene criterio en §7 y cambia la navegación, no la configuración; queda como pregunta.
- **Motivo:** el mockup no da medidas, y 01 §6 pide 48 dp para lo tocable.
- **Vista por el usuario en el Fold el 2026-12-11 y respondida en parte por ADR-249:** (d) la píldora del tema se queda neutra; (e) el modo zurdo cambia de lado sin animación, lo que cierra el punto «No hecho». Los demás valores de esta ADR no tuvieron una respuesta propia.

### ADR-247 — Los controles flotantes no tapan contenido, iconos más claros y «Más» aparte (modifica ADR-222 (a) y (e), ADR-225 (c) y ADR-230 R-5; amplía ADR-223 y ADR-227 (b))
- **Estado:** Aprobada por el usuario el 2026-12-11 en lo que pidió (petición «Ajustes a la vista principal», puntos 1 a 3; el punto 4, la tarjeta de notas, queda en espera porque esa tarjeta no existe en dotmark). Los valores que la petición no fija son propuesta del agente, pendiente de verse en el Fold, como en ADR-246.
- **Petición** (palabras del usuario): «LOS CONTROLES FLOTANTES NO DEBEN TAPAR CONTENIDO. Hoy el engrane y el filtro tapan la primera tarjeta, y la cápsula de secciones corta el texto de las tareas terminadas. Agrega a la lista un padding derecho igual al ancho de la columna de controles más un margen (~72dp en modo plegado), para que el texto y los tags nunca queden debajo de los botones. Las tarjetas pueden seguir pasando por debajo del cristal al hacer scroll, pero el TEXTO debe envolverse antes de llegar a esa zona. Agrega también padding superior y uno inferior suficiente para que el último elemento se pueda leer completo por encima del FAB. En modo zurdo, aplica el mismo padding del lado izquierdo.» — «ÍCONOS DE SECCIÓN MÁS CLAROS. Pendientes: círculo vacío (como el checkbox de una tarea). Notas: ícono de nota/documento (el mismo que usa la tarjeta de notas). Terminadas: círculo con check. No uses el ícono de tres líneas: se confunde con un menú. Muestra el nombre de la sección en un tooltip con pulsación larga, y al cambiar de sección muestra el nombre un instante junto a la pill.» — «"MÁS" SEPARADO DE LAS SECCIONES. Pon un divisor fino o un espacio extra entre las secciones y el botón "···", para que no parezca una cuarta sección. La pill de selección nunca se posa sobre "···". Al tocarlo, se abre un menú que nace del botón (morph) con Migradas, Canceladas y Ritual de migración. Si estás en una de esas pantallas, "···" muestra el ícono de esa sección y lleva la pill.»
- **Lo que había (render del código del 2026-12-11, pantalla exterior plegada, 411 x 891 dp, en los dos lados, Pendientes y Terminadas, con texto largo, tags, filas anidadas y notas):** ningún texto, tag ni fecha quedaba bajo un control: con 76 dp (ADR-234) más los 16 dp del borde de la lista y los 12 dp del cuerpo de la fila, el texto termina a 104 dp del borde, y los controles llegan a 72 dp. Pasaban bajo los controles: el fondo de la primera tarjeta, bajo el engrane y Filtros con la lista arriba del todo; los fondos de las tarjetas bajo la cápsula; y, en modo diestro, la zona que se toca del cuerpo de cada fila, que llegaba al final de la fila. El último elemento ya terminaba 16 dp por encima del «+». En Terminadas no hay bloque de terminadas recientes ni encabezados de fecha (cada fila lleva su fecha), y todo llevaba el margen. La captura del usuario muestra elementos que no existen en la app; se tomó como maqueta.
- **Decisión:** (a) **Margen:** en un panel, ningún texto, tag, fecha ni parte que se pueda tocar de una fila queda bajo un control flotante, en ningún lado. Se conservan los 76 dp, que ya cubren los ~72 dp pedidos; en modo diestro la franja final de 76 dp sale también de la zona que se toca del cuerpo de la fila (tocarla no abre la edición), y los fondos y el swipe siguen llegando al borde (modifica ADR-230 R-5). (b) **Margen superior:** con los círculos arriba (ADR-231), la lista deja bajo el título el espacio de los dos círculos, de modo que con la lista arriba del todo el primer elemento empieza 12 dp (`space.md`) por debajo del círculo Filtros; con los círculos junto a la cápsula u ocultos, o con dos paneles, no se añade (modifica ADR-225 (c)). (c) **Margen inferior:** sin cambio: el último elemento ya termina 16 dp por encima del «+». (d) **Iconos:** Pendientes, un círculo vacío; Notas, la hoja de nota con la esquina doblada y renglones que ya usa el panel de edición para «Añadir subnota» (dibujada en el proyecto, D13); Terminadas, un círculo con check (ya lo era); nunca tres líneas (modifica ADR-222 (e)). (e) **Pulsación larga:** muestra el nombre del segmento en un tooltip junto a la cápsula, del lado del contenido; no cambia la sección ni abre «Más»; un arrastre después sigue funcionando y quita el tooltip. En «Más», el tooltip dice «Más» o, con la sección activa en «Más», su nombre. (f) **Nombre al cambiar de sección:** tras cualquier cambio de sección en un panel se ve un instante junto a la píldora, del lado del contenido; no al abrir la app, al plegar o sin píldora; se oculta con la cápsula; con reducir movimiento solo se funde (amplía ADR-227 (b)). (g) **«Más» aparte:** un divisor fino entre Terminadas y «Más», en el borde entre los dos segmentos, sin cambiar sus 52 dp ni la altura de la cápsula; la píldora nunca se posa sobre «Más» salvo con Migradas, Canceladas o el ritual, como ya pasaba (amplía ADR-223). La barra lateral de dos paneles no cambia: no lleva iconos de sección.
- **Propuesta del agente, pendiente de verse en el Fold:** el tooltip y el nombre de la sección son la misma etiqueta: una píldora de vidrio (`GlassLevel.RAIL`, `radius.pill`) de 36 dp de alto con el nombre en `labelLarge` y `textPrimary`, a 8 dp (`space.sm`) de la cápsula, centrada en la altura del segmento; el «instante» dura 1 s y después se funde con `motion.fade` (180 ms); al aparecer se desplaza 8 dp desde la cápsula con `spring.snappy`, y con reducir movimiento solo se funde (`motion.fade.reduced`); tras soltar una pulsación larga sigue a la vista el mismo segundo. El divisor mide 1 dp de grueso y 28 dp de largo (12 dp libres a cada lado), en `textSecondary` con alfa 0,35. Pendientes activo es un anillo en acento de 3 dp (sigue vacío; ADR-222 (e) pedía el icono activo relleno); Notas activa es la hoja rellena de acento con los renglones en `onAccent`; inactiva, el contorno de 2 dp en `textSecondary`.
- **Descartadas:** subir el margen de 76 dp (ya cubría lo pedido); un espacio extra antes de «Más» (cambiaba la altura de la cápsula, los umbrales de ventana baja de ADR-231 y ADR-232 y la geometría del arrastre; el usuario aceptaba un divisor); dejar la zona que se toca de la fila bajo los controles; anunciar el nombre a TalkBack (el segmento ya dice su nombre y TalkBack ya lee la selección).
- **Motivo:** petición del usuario del 2026-12-11.
- **Modificada por ADR-250** (2026-12-12: la columna de los controles en un panel y los círculos arriba del todo).
- **Modificada por ADR-257** (2026-12-12: (f) los valores propuestos por el agente se aceptan como el usuario los vio en el Fold).

### ADR-248 — Bloques en el inicio y filas en tarjetas (modifica ADR-051, ADR-053, ADR-171 y ADR-178)
- **Estado:** Aprobada por el usuario el 2026-12-11 («Sí, quiero esos bloques en el inicio»), con un mockup, y sus cuatro elecciones: «Todas, título «Pendientes»», «Bloque aparte, mismas notas», «Sí, tarjetas separadas» y «Solo el inicio».
- **Decisión:** el inicio se divide en los bloques Pendientes, Notas y Terminadas recientes, cada uno con icono, título y contador ([05](05-views.md) §3.1.1). Las notas que hoy se ven en el inicio pasan a una tarjeta de vidrio con tinte ámbar sutil y sin chip «Nota». En todas las listas, cada entrada de primer nivel con sus hijos es una tarjeta separada por un hueco pequeño. Qué se ve y su orden dentro de cada bloque no cambian.
- **Propuestas del agente, por confirmar en el Fold:** con «agrupar por tag» el inicio se agrupa como hoy, sin bloques. Implementadas el 2026-12-11: hueco de 4 dp (`space.xs`) entre tarjetas y ninguno entre un padre y sus hijos, que forman una sola tarjeta; radio `radius.row` (12 dp), redondeado solo arriba de la primera fila y abajo de la última de cada tarjeta; tinte ámbar del 14 % sobre el relleno de las tarjetas (Yellow de Mocha en oscuro, Yellow de Latte en claro, como el azul y el lavanda de Latte en los controles de configuración); encabezado con icono de 24 dp y trazo de 2 dp en `textSecondary`, 12 dp hasta el título, título y `· N` en un solo texto `bodyLarge` de peso 500 (título en `textPrimary`, contador en `textSecondary`), con cortes de línea equilibrados, 8 dp por debajo y 16 dp entre bloques; el encabezado de «Notas» va dentro de su tarjeta, que reúne todas las notas sin separadores entre ellas; en tema claro el icono de nota va relleno de ámbar con las líneas en `textPrimary` y el contador en `textSecondary` ([01](01-design.md) §4.3; pregunta abierta en [05](05-views.md) §8).
- **Descartadas:** un bloque solo con las tareas de hoy; dos bloques, hoy y anteriores; todas las notas del archivo o solo las de hoy en el bloque; encabezados en las demás listas.
- **Motivo:** el usuario quiere el inicio ordenado por tipo y con el lenguaje de vidrio del resto.
- **Modificada por ADR-264** (el bloque «Notas» pasa a «Notas de hoy», con solo las notas de hoy y sin fecha bajo cada nota; la descartada «solo las de hoy en el bloque» queda adoptada (D-01, D-10; [05](05-views.md) §3.1.1).)

### ADR-249 — Respuestas del usuario en el Fold a ADR-245, ADR-247 y ADR-248 (modifica ADR-247 y ADR-248)
- **Estado:** Aprobada por el usuario el 2026-12-11, en el Fold.
- **Decisión:**
  - (a) La lista ya no reserva arriba el espacio de los círculos: empieza justo bajo el título, aunque los círculos queden sobre la primera tarjeta ([17](17-navigation.md) §3.6). Sus palabras: «Sobre A4. Justo te iba a decir que hay como un gap entre la primera nota y el titulo de la seccion […] eso hay que cambiarlo, no importa si lo tapan debe de mostrarse sin ese espacio en blanco gigantesco».
  - (b) Una nota de primer nivel con alguna tarea pendiente debajo se queda en el bloque de pendientes ([05](05-views.md) §3.1.1): «Las notas de las pendientes se muestran siempre en la tarea mientras esta pendiente».
  - (c) El encabezado de las terminadas recientes es «Terminadas recientes · N», sin «(últimas N)»: «Quita lo de (ultimas N)».
  - (d) La píldora del tema se queda neutra: «LA pildora de tema me gusta neutal».
  - (e) El modo zurdo cambia de lado sin animación: «no hace falta el cambio con animacion ya que no se notara porque estas en config».
- **Implementada** el 2026-12-11: (a), (b) y (c) en el código; (b) cuenta como pendiente una tarea `[ ]` en cualquier nivel bajo la nota. (d) y (e) no piden código: la píldora del tema ya es neutra y el lado de los controles cambia sin animación.
- **A prueba:** una versión aparte en la que las tarjetas terminan antes de la columna de los controles y estos quedan en su propio espacio, como en una imagen de referencia del usuario: «Crees que puedas crear una version que los botones sean como con las apps en el iPhone […] SObre todo para ver si me gusta». No entra en los specs hasta que el usuario la elija.
- **Modificada por ADR-250** (2026-12-12: la columna de los controles en un panel y los círculos arriba del todo).

### ADR-250 — La columna de los controles, los círculos arriba del todo y el menú de pulsación larga (modifica ADR-234, ADR-247 y ADR-249)
- **Estado:** Aprobada por el usuario el 2026-12-12, en el Fold.
- **Decisión:**
  - (a) La versión de prueba de ADR-249 pasa a ser la de la app. En un panel la lista termina 82 dp antes del borde del lado de los controles, nada pasa bajo ellos y el texto de las filas no lleva margen propio ([17](17-navigation.md) §3.6). Sus palabras: «Me gusta esta version de la apliación, trabajemosla con este por ahora. Todo se ve y funciona bien».
  - (b) Los círculos de Configuración y Filtros suben arriba del todo, a la altura del título: «Les falta estar mas arriba a los botones de config y de filtros, deben de estar hasta arriba».
  - (c) Mantener pulsada una tarea pendiente abre un mini menú que nace de su tarjeta, por ahora con «Marcar como terminada» ([06](06-task-actions.md) §3.4.4): «Me gustaria que al dejar presionado sobre una tarea saliera un mini menu de opciones, La que agregaremos por el momento es marcar como terminada […] no me gustaria que se moviera con los cambios de mano».
- **Detalles confirmados por el usuario el 2026-12-12** («Solo en tareas pendientes por ahora, lo anuncia como copnes, tambien con el fold abierto»): el menú solo en tareas pendientes (no en las de estado desconocido); su título hablado «Opciones»; también con dos paneles. Propuesta aún por ver en el Fold: que funcione en la vista de un día.
- **Descartadas:** la lista bajo los controles con margen de texto (ADR-234, ADR-247); mover el círculo de marcar con el lado de la mano.
- **Motivo:** con la mano derecha, el círculo de marcar queda lejos del pulgar.
- **Implementada el 2026-12-12:** (a), (b) y (c) en el código, con pruebas; vistas por el usuario en el Fold el mismo día: «Todo se ve y funciona excelente». Con eso quedan aceptadas también las propuestas del agente: el menú bajo la tarjeta (o encima si no cabe), alineado con su borde del lado del pulgar; la tarjeta elevada a 1,03 con una sombra de 8 dp; al elegir la opción, el menú se funde en lugar de volver a la tarjeta, que sale de la lista.


### ADR-251 — Respuestas del usuario a la revisión del código y a los detalles de ADR-248 (modifica ADR-248)
- **Estado:** Aprobada por el usuario el 2026-12-12, eligiendo entre opciones.
- **Decisión:**
  - (a) **Un toque en «Deshacer» deshace una sola acción:** un segundo toque rápido no deshace la siguiente; para deshacer otra hay que esperar a que aparezca su aviso y tocarlo ([06](06-task-actions.md) §3.5). Elección: «Un toque, una acción».
  - (b) **Lo escrito en un panel se conserva** aunque el archivo deje de poder leerse un momento; al volver, el panel sigue con su texto. No se escribe nada en el archivo sin que el usuario guarde ([04](04-file-sync.md), [06](06-task-actions.md) §3.4). Elección: «Conservar lo escrito».
  - (c) **«Añadir subtarea» o «Añadir subnota» guarda primero** los cambios del panel de edición, como «Convertir», y luego abre el panel del hijo ([06](06-task-actions.md) §3.4.1). Elección: «Guardarlos primero».
  - (d) **Sombra de los menús anclados en vuelo:** se prueba una versión sin la sombra mientras «Más» y Filtros se abren y cierran (quietos no cambian), se mide en el Fold cerrado y el usuario decide. Elección: «Probarlo y medir». **Resuelto el 2026-12-12:** «Más» abierto y cerrado midió 12,5 ms de p90 con la sombra y 11,3 ms sin ella en vuelo (tres tomas alternadas de cada una); el usuario lo miró y eligió «Deja la version con sombras»: la sombra se queda también en vuelo y la prueba no entra en la app.
  - (e) **El contador de la tarjeta de notas es ámbar también en el tema claro,** en un ámbar más oscuro que se lea sobre fondo claro ([05](05-views.md) §3.1.1; excepción a [01](01-design.md) §4.3). Elección: «Ámbar también en claro». Valor (2026-12-12): ningún color de Latte llega a 4,5:1 sobre el relleno claro de la tarjeta (`#CFC7C0`; el que más, Red `#D20F39`, 3,25:1; Yellow `#DF8E1D`, 1,57:1), así que es el Yellow de Latte con su tono y saturación, oscurecido hasta **`#764B0F`, 4,52:1**. El icono sigue relleno de Yellow de Latte.
  - (f) **Las tarjetas de las filas se quedan como están,** con el color sólido de las filas y sin vidrio. Elección: «Como están».
- **Descartadas:** cada toque deshace una acción; perder lo escrito; preguntar antes de añadir el hijo; descartar los cambios; contador gris en claro; tarjetas de vidrio.
- **Motivo:** los hallazgos WR-01, WR-02 e IN-01 de la revisión de datos y CR-01 de la de UI (05.1-REVIEW-*.md) y las preguntas abiertas de ADR-248.
- **Modificada por ADR-257** (2026-12-12: (c) con un texto que no se puede guardar, «Añadir subtarea» y «Añadir subnota» quedan desactivados, y su guardado no ofrece «Deshacer»; un guardado previo que se descarta no pierde lo escrito).

### ADR-252 — Rediseño del panel «Crear» (modifica ADR-239 (d) y ADR-173)
- **Estado:** Aprobada por el usuario el 2026-12-12, con su pedido detallado, una imagen de hoy y un mockup (no guardados en el repositorio).
- **Decisión:** el panel de crear tiene barrita de arrastre, título «Crear», campos con icono, la fila de tags de hoy, un selector segmentado Tarea / Nota con la píldora deslizante (en lugar del interruptor), un botón «×» y el botón principal de acento, que desactivado conserva forma y acento al 40 % ([07](07-create-entries.md) §4.1). La lógica de crear no cambia.
- **Confirmado por el usuario el 2026-12-12** («Manten el oscurecido, aplicale el mismo diseño de subtarea/subnota»): el velo sigue sin desenfoque (ADR-238), como en el mockup; el compositor de hijas usa el mismo diseño, con el título «Crear».
- **Descartadas:** el interruptor tarea/nota (ADR-239 (d)); el panel sin título; ningún botón visible para cerrar.
- **Motivo:** el interruptor parecía una opción de configuración, el botón principal parecía desactivado y no se veía cómo cerrar.
- **Implementación (2026-12-12), valores propuestos por el agente, por confirmar en el Fold:** esquinas superiores del panel de 32 dp y 8 dp sobre la barrita (36 × 4 dp, la tinta de las líneas finas al 28 % en oscuro y al 22 % en claro); título en `headlineSmall`; campos con relleno blanco al 7 % (oscuro) o al 55 % (claro), borde fino al 16-18 % y borde de acento con el foco, icono de 22 dp; selector segmentado de los ajustes con icono de 20 dp; «×» con el círculo de vidrio discreto del contador de los ajustes (42 dp en su objetivo de 48 dp, sin desenfoque propio, como los botones del panel); botón principal con el borde de vidrio más brillante (0,55 arriba, 0,18 a los lados) y su luz en dos esquinas, al 40 % desactivado, con fundido de `motion.fade`. Arrastrar la barrita usa el mismo seguimiento que el atrás predictivo (spec 18 §3.5): el panel sigue al dedo hacia el «+» y, al soltarlo pasados 96 dp o con un gesto rápido de más de 1000 dp/s, se cierra; si no, vuelve.
- **Visto en el Fold el 2026-12-12:** «Me gusta y se siente excelente». Quedan aceptados el diseño implementado y los valores propuestos (esquinas, barrita, campos, selector, «×», botón principal y arrastre).

## Cierre de la fase 5.1 (2026-12-12)

### ADR-253 — Valor de `glass.shadow`: 12 dp, elegido en el Fold (modifica ADR-229)
- **Estado:** Aprobada por el usuario el 2026-12-10, en el Z Fold (respuesta «Me quedo con el 12»).
- **Decisión:** `glass.shadow` es una sombra negra y difusa de **12 dp** de radio, con alfa 0,25 en el tema oscuro y 0,12 en el claro (`GlassTokens.shadowElevation`, `shadowAlphaDark` y `shadowAlphaLight`). Las alfas no cambian. Va donde la ponen ADR-229 y ADR-242 (d): la cápsula, los círculos, el «+», el menú «Más», la barra lateral y los botones del panel de crear y editar. En «Más» y Filtros se queda también mientras vuelan (ADR-251 (d)).
- **Cómo se eligió:** tres compilaciones de depuración que solo cambian el radio (4, 8 y 12 dp), instaladas sin borrar los datos. El usuario vio la de 4 y la de 12; la de 8 era la que usaba hasta entonces. Se le pidió mirarlo también desplegado y en tema claro, y no dijo si lo hizo.
- **Descartadas:** 4 dp; 8 dp, el valor de partida (P-9 de la UI-SPEC de la fase 5.1).
- **Motivo:** ADR-229 dejó el valor para elegirlo en el dispositivo (`.planning/phases/05.1-liquid-glass-navigation/05.1-13-SUMMARY.md`). Lo fija `GlassBackendTest.shadowTokensAreWhatTheUserChoseOnTheFold`.

### ADR-254 — Costo de los vuelos del morph aceptado en el Fold (aplica ADR-237)
- **Estado:** Aprobada por el usuario el 2026-12-11 («Acepto, por el momento no puedo conectar el fold…») y el 2026-12-12 («Si»).
- **Decisión:** (a) **plegado**, los vuelos del «+», de «Más» y de Configuración se quedan de 1 a 4 ms peores de p90 que en la app sin morph (3f2ff16) medida en la misma sesión; (b) **desplegado**, Configuración se queda 1,5 ms peor (una toma a mano de cada versión), ahora que vuela desde el engrane. Lo demás que se midió desplegado no llega a 1 ms peor: el desplazamiento de la lista, +0,6 ms en horizontal y +0,6 ms en vertical (en la repetición alternada, que es la que cuenta); el desplazamiento de la barra lateral y la tarjeta, mejor que antes.
- **Medido:** release, 120 Hz y estado térmico 0 en todas las tomas; las tablas están en `.planning/phases/05.1-liquid-glass-navigation/05.1-14-SUMMARY.md`.
- **Descartadas:** quitar el desenfoque también en «Más» (bajaba de 13,0 a 12,6 ms, ADR-244); quitar la sombra de «Más» en vuelo (12,5 frente a 11,3 ms; el usuario eligió la sombra, ADR-251 (d)).
- **Motivo:** la regla de ADR-237: un resultado más de 1 ms peor en la media de p90 que la versión anterior, medida en la misma sesión, se pregunta al usuario.

### ADR-255 — Nombres de código de la fase 5.1
- **Decisión:** como ADR-213 para la fase 5, los nombres quedan como se implementaron. **Navegación** ([17](17-navigation.md) §4.1, que los daba como propuestos): `SectionCapsule`, `LiquidPill`, `GlassCircleButton`, `MorePopover` y `SectionIndicatorState`, en `ui/nav`, como se propusieron; además `SectionSlots` (el segmento o la fila de cada pantalla, `pillSlot`), `PillMath` (el estiramiento «gota», `stretchFactor`), `ControlsPlacement` (`TOP`, `ABOVE_CAPSULE` y `HIDDEN`: los círculos arriba, encima de la cápsula u ocultos según el alto de la ventana) y `SectionName` (el nombre de la sección y el tooltip de la pulsación larga, ADR-247); los iconos de la navegación se dibujan en `ui/layout/NavIcons.kt`; el marco de las listas de un panel, con la lista que se desliza y los controles flotantes, es `ListFrame` (`ui/layout/Shell.kt`); el margen de la lista es `ListInset` (`ui/lists`); «Filtros» en línea es `InlineFilter`, con las reglas del filtro compartidas con la hoja en `FilterSelection` (`ui/filter`); `NavPane` conserva su nombre. `ActionRail` y `ScreensMenu` ya no existen (`NavRemovalTest`). **Panel de crear y editar** ([01](01-design.md) §7): la píldora de tag es `TagPill` (con el campo `TagField`), el botón de acción `ActionPill`, sus iconos `PanelIcons` y la confirmación de borrado `DeleteConfirm`. **Morph** ([18](18-morph-transitions.md) §4.1): el mecanismo es `MorphHost` (con `MorphHostState`), el origen se conecta con `Modifier.morphSource` (`MorphSource.kt`) y el destino es `MorphSurface`; sus valores propios están en `MorphTokens`. **Menú de pulsación larga** ([06](06-task-actions.md) §3.4.4): `TaskOptionsMenu` (`ui/lists`).
- **Descartadas:** renombrar las clases para que coincidan con otros nombres.
- **Motivo:** convención del glosario: los nombres se fijan al implementar. Tomados de los SUMMARY de los planes 05.1-01 a 05.1-32 y comprobados en el código.

### ADR-256 — Decisiones de implementación del morph (amplía ADR-236)
- **Estado:** decisiones del agente al construir el morph (planes 05.1-17 a 05.1-19), que el plan 05.1-21 dejó para el Fold. La revisión del plan 05.1-14 se las mostró al usuario, que dio una sola respuesta para todo («todo bien, quizá la animación se siente un poco lenta sobre todo cuando se presiona el botón  de "+" y el de configuración, si se pudiera hacer más smoorhbestaris perfecto. Porque si se siente laggeada»; en la compilación release, «ahora sí»), sin nombrar ninguna de ellas.
- **Decisión:** (a) **Cuándo se asienta un vuelo:** cuando todos los fotogramas siguientes quedan a menos del 1 % del recorrido; así se miden los «unos 350–450 ms» de abrir y los «unos 250–300 ms» de cerrar de [18](18-morph-transitions.md) §4.3 (`MorphHostTest.theOpeningSettlesInItsRange`, que pide de 350 a 450 ms, y `theClosingSettlesInItsRange`, de 250 a 320 ms). (b) **Teclado al cerrar:** el teclado no cuenta como algo que tapa el origen, y se oculta al empezar el cierre; si contara, casi todos los cierres del compositor serían un fundido. (c) **El «+» al abrir:** su icono y su acento se van a la mitad de la expansión, donde empieza el contenido, y el icono gira sus 45° en esa mitad. (d) **Dar la vuelta a un vuelo:** se rebobina por su propio recorrido con el spring de cerrar, así que lo que se vuelve a abrir llega sin rebote. (e) **Mientras algo se abre,** un toque en el sitio de su origen lo cierra, también donde un control de la superficie se dibuja encima de ese sitio. (f) **Un gesto atrás que empieza a mitad de un vuelo** no mueve nada hasta que acaba, para que nada salte; un gesto atrás entero recorre como mucho una cuarta parte del cierre (`MorphTokens.BACK_SEEK_MAX`, 0,25). (g) **Tras una escritura que saca la fila de la lista,** la fila se vuelve a dibujar un momento cuando el panel ya se fundió, y después sale de la lista.
- **Motivo:** decisiones registradas en `.planning/phases/05.1-liquid-glass-navigation/05.1-17-SUMMARY.md`, `05.1-18-SUMMARY.md` y `05.1-19-SUMMARY.md`; el plan 05.1-21 las dejó sin respuesta y el 05.1-14 las volvió a mostrar.

### ADR-257 — Cierre de la revisión y de la verificación de la fase 5.1 (modifica ADR-247, ADR-251 (c) y [04](04-file-sync.md) §3.5)
- **Estado:** Aprobada el 2026-12-12 por delegación del usuario: «Mejor arregla todos en esta fase […] dedicate a arreglar estas cosas como mejor recomiendes, tu recomienda y trabaja». Las decisiones las tomó el orquestador según esa delegación; el usuario las verá al volver.
- **Decisión:**
  - (a) **IN-04 (Corregir):** «Corregir» una entrada mal formada toma la línea y el modelo de la misma lista que se tocó, como ya hace «Corregir todo», de modo que nunca corrige otra línea.
  - (b) **IN-03 (cierre de paneles):** al terminar una escritura se cierra solo el panel que la pidió; otro panel abierto después sigue abierto.
  - (c) **IN-02 (guardado descartado):** si un guardado, una conversión o un hijo nuevo se descartan porque el archivo cambió por fuera, lo escrito no se pierde. Si la entrada sigue existiendo, el panel queda abierto con lo escrito sobre la entrada actual, para volver a guardar; si ya no existe, el panel se cierra como hoy y «Ver qué pasó» muestra además lo que se escribió, para copiarlo. Nada se escribe sin que el usuario vuelva a guardar.
  - (c2) **El aviso de un descarte que deja el panel abierto** (pregunta de [04](04-file-sync.md) §8, decidida por delegación del usuario el 2026-12-12): mientras ese panel sigue abierto, el aviso «No se aplicó el cambio» se ve y se alcanza por encima del velo, no se oculta a TalkBack y su «Ver qué pasó» sigue funcionando. Dónde va lo eligió el agente: arriba de la ventana, en el sitio de siempre de los avisos, por encima del panel y sin tapar su campo de texto.
  - (d) **IN-01 de la revisión de UI (redibujar la lista en cada fotograma de un vuelo):** se aísla la lista en su propia capa si se demuestra que no cambia ni un píxel; si no se puede demostrar sin el Fold, se queda como está, con el coste medido y aceptado en ADR-254.
    - **Resultado de (d) (2026-12-12):** la lista va en su propia capa, por delante de lo que la graba como fuente del vidrio (`NativeGlassBackend.glassSource`). Se demostró sin el Fold, con Robolectric y dibujo NATIVE, dibujando cada fotograma con un mismo renderizador de hardware, como en el teléfono. Se capturó la ventana en reposo y en cada fotograma de los vuelos del «+», de «Más», de Filtros y de una tarjeta, a uno y a dos paneles y con la lista desplazada. Las 1.625 capturas de cinco corridas con el cambio son idénticas byte a byte a las de alguna de las siete corridas sin él; en una primera serie, por hardware y por software, lo fueron 3.250 más. Solo varía de una corrida a otra el fotograma 5 de los vuelos del «+» y de Filtros, y sin el cambio varía igual. Con un panel, la lista ya no se vuelve a grabar en ningún fotograma de un vuelo; antes se grababa en 25 a 37 de cada 40 (`ListLayerTest`). Con dos paneles se graba una de las listas una sola vez, en el primer fotograma de cada vuelo; antes se grababan las dos en casi todos. El oscurecimiento del velo como propiedad de su capa (`graphicsLayer { alpha }` sobre un fondo negro fijo) **no se hace**: cambia hasta un nivel de color en 353 de 858 capturas (por hardware y por software), y con la lista en su capa ya no hace falta para no grabarla. El velo sigue dibujándose con `drawBehind`.
  - (e) **«Añadir subtarea» o «Añadir subnota» (las dos preguntas de ADR-251 (c)):** el guardado previo no ofrece «Deshacer», como cualquier otro guardado de la edición (§3.5); con un texto que no se puede guardar, los dos botones quedan desactivados, como «Convertir».
  - (f) **Valores de ADR-247** (nombre de la sección, tooltip, divisor antes de «Más» e iconos activos): se aceptan como el usuario los vio en el Fold el 2026-12-12 («Todo se ve y funciona bien»).
- (g) **Estado de [05](05-views.md) y [15](15-settings.md):** «Implementado, salvo …», nombrando cada criterio abierto y su motivo (el resaltado del widget, en la fase 6; reprogramar las notificaciones, en la fase 7; el deslizamiento del resaltado del archivo, por ver en el Fold).
  - (h) **CR-01, memoria de la sombra en vuelo** (decidida por delegación del usuario el 2026-12-13): la sombra de «Más» y Filtros se queda en vuelo como se ve hoy (ADR-229, ADR-251 (d), ADR-253: negra, 12 dp de radio, alfa 0,25 en oscuro y 0,12 en claro), pero deja de perder memoria. **Medido en el Z Fold plegado** el 2026-12-13, release, con `dumpsys meminfo` tras abrir y cerrar diez veces «Más» y luego diez Filtros: el *Native Heap* pasaba de 21 MB al empezar a 170 MB tras «Más» y a 598 MB tras Filtros, y *Graphics* de 55 a 187 y 178 MB; no se liberaba ni con `am send-trim-memory RUNNING_CRITICAL` ni con la app en segundo plano (549 MB). La versión de prueba sin la sombra en vuelo iba de 21 a 35 MB, y una sin la lista en su capa (d) perdía lo mismo. **Causa:** `Modifier.dropShadow` dibuja a través de la caché de sombras de la ventana, que guarda una sombra (un mapa de bits del tamaño de la superficie más el desenfoque) por cada forma y tamaño y no suelta ninguna; una superficie que crece o se encoge dejaba una por fotograma de cada vuelo. **Arreglo:** la sombra del vidrio se dibuja con `Modifier.glassShadow` (`ui/glass/GlassShadow.kt`), que usa el mismo pintor y el mismo renderizador de Compose que `dropShadow`, pero con una caché propia que guarda una sola sombra: la vacía cuando cambia el tamaño y al salir la superficie. **Comprobado** con Robolectric y dibujo NATIVE: tras 30 aperturas y cierres de «Más» y de Filtros, dibujando cada fotograma, las sombras guardadas vuelven a las 3 de antes (sin el arreglo, 2.553), y en vuelo hay como mucho una más (`MorphShadowLeakTest`); las 164 capturas de la ventana en reposo y en cada fotograma de abrir y cerrar «Más» y Filtros son idénticas byte a byte a las de antes del arreglo, y la sombra es idéntica píxel a píxel a la de `dropShadow` en seis tamaños, en oscuro, en claro y en círculo (`GlassShadowTest`). No se usó la alternativa de quitar la sombra en vuelo. La memoria se midió en el Fold el 2026-12-13 (abajo).
- **Visto en el Fold el 2026-12-13** (release, con la copia del diario activa; su hash no cambió en ninguna prueba):
  - `InnerScreenInstrumentedTest` con el código final, desplegado: OK (5 tests).
  - Fotogramas de abrir y cerrar «Más», plegado, alternando sin (d) y con (d): p90 de 12,6 y 12,5 ms frente a 11,5 y 9,7 ms. La media mejora unos 2 ms (ADR-237). La tarjeta no se midió: el toque del script cayó fuera de ella.
  - Memoria con el arreglo de (h), en dos rondas de diez aperturas de «Más» y diez de Filtros: el *Native Heap* sube a unos 143 MB en las dos y vuelve a 45 y 49 MB tras diez segundos de reposo (antes, 598 MB sin liberarse); en segundo plano, 45 MB y *Graphics* 8 MB. Ya no crece de una ronda a otra. Configuración no se repitió por script: no se hace en bucle (solo a mano).
  - El deslizamiento del resaltado del archivo reciente: «Se desliza bien».
- **Descartadas:** dejar los hallazgos para otra fase.
- **Motivo:** la verificación de la fase (05.1-VERIFICATION.md) encontró estos hallazgos sin arreglar ni decidir.

### ADR-258 — Aspecto y contenido del widget (modifica ADR-022 para el widget, ADR-061 y ADR-095)
- **Estado:** Aprobada por el usuario el 2026-12-13, al discutir la fase 6.
- **Decisión** ([12](12-widget.md) §2, §4):
  - **Fondo sólido** del color del panel de la app, con esquinas redondeadas (antes translúcido sin blur).
  - **Sin encabezado:** solo un círculo de acento con «+» arriba, que abre el panel «Crear» en modo Tarea con el teclado abierto.
  - **Cada tarea:** el círculo de la app, el texto y sus tags, sin fecha; con subtareas pendientes, un contador pequeño («2 subtareas»).
  - **Qué tareas:** las del bloque Pendientes del inicio, en su orden, futuras incluidas; las 5 primeras de primer nivel. Con más de 5, una línea «+N más» que abre Pendientes.
  - **Tamaños:** en 2x2, una línea por tarea con «…», sin tags ni contador; en mayores, hasta 2 líneas con tags y contador.
  - **Al marcar:** el círculo se rellena con el check al instante y la tarea se quita enseguida.
  - **Respuestas del usuario a la investigación** (2026-12-13): solo tareas abiertas `[ ]` de primer nivel (no la tarea hecha con subtareas pendientes); al abrir una tarea desde el widget se quita el filtro de tag de Pendientes si la ocultaba; el círculo es el de la app aunque su relleno llegue una fracción de segundo después del toque; el «+» va arriba a la derecha también en modo zurdo.
  - **Textos y lecturas aprobados por el usuario** (2026-12-13, contrato de diseño 06-UI-SPEC): sin archivo «Elige tu archivo .md para ver tus pendientes»; los avisos de la app («Falta el acceso a los archivos», «No se encontró el archivo», «No se pudo leer el archivo», «El archivo solo se puede leer») con la acción «Abrir dotmark»; vacío «No tienes tareas pendientes» / «Toca + para agregar una.»; contador «1 subtarea» / «N subtareas»; «+N más»; en la lista de widgets, nombre «Pendientes» y descripción «Marca tus pendientes y crea tareas desde la pantalla de inicio.». Al marcar solo cambia el círculo y no vibra; el widget no sigue el filtro de tag de la app; al abrir una tarea solo se quita el filtro que la ocultaba y la agrupación por tag se queda.
- **Descartadas:** fondo translúcido; encabezado «Pendientes · N»; la casilla cuadrada del sistema; el «+» según el modo zurdo; mantener el filtro al abrir desde el widget; botón al pie a lo ancho; mostrar la fecha; solo tareas hasta hoy; texto completo; quitar la tarea sin el check.
- **Motivo:** decisiones del usuario sobre el aspecto, el contenido y el tamaño pequeño.
- **Modificada por ADR-264** (el widget sigue sin seguir el filtro de tags y tampoco sigue el filtro por día; al abrir una tarea solo se quita el filtro que la ocultaba, el del día primero (Q-6); una `[>]` original nunca fue una fila del widget (R-6; [12](12-widget.md)).)

### ADR-259 — El «+» flota sobre la lista en el widget 2x2 (modifica ADR-258)
- **Estado:** Aprobada por el usuario el 2026-12-14, al revisar el widget en el Fold (plan 06-08).
- **Pregunta al usuario:** «En 2x2, el «+» ocupa su propia franja y solo cabe una tarea, cortada a pocas letras. ¿Qué hago?»
- **Respuesta del usuario:** «"+" flotando sobre la lista (Recomendado)», cuya descripción era «El «+» queda arriba a la derecha encima de la lista; la primera fila deja libre esa esquina. Caben 2 tareas en 2x2.»
- **Decisión** ([12](12-widget.md) §4; 06-UI-SPEC P-3):
  - **En 2x2, sin franja arriba:** el «+» (el mismo disco de 40 dp en un objetivo de 48 dp) flota arriba a la derecha encima de la lista; la primera tarea deja libre esa esquina (48 dp al final de la fila), y su círculo y su texto nunca quedan debajo del «+». Al desplazar la lista, las tareas pasan por debajo del «+».
  - Sigue arriba a la derecha también en modo zurdo (ADR-258).
  - **Sin cambios:** en tamaños mayores el «+» sigue en su franja de 48 dp arriba de la lista (el usuario aprobó esos tamaños como están); en 2x2, mientras se lee el archivo y sin pendientes, el «+» va arriba del estado vacío como antes; los mensajes no tienen «+».
- **Descartadas:** la franja propia del «+» en 2x2.
- **Motivo:** en el Fold, un widget 2x2 mostraba una sola tarea, cortada a pocas letras, porque la franja del «+» ocupaba una fila entera.

### ADR-260 — El widget sin pendientes abre Pendientes al tocarlo (modifica ADR-258)
- **Estado:** Aprobada por el usuario el 2026-12-14, al revisar el widget en el Fold (plan 06-08).
- **Petición del usuario:** «Solo que me gustaria que si no tiene ninguna tarea la app al presionar sobre el widget que no tieen ninguna tarea se abra la app en Pendientes»
- **Decisión** ([12](12-widget.md) §6; 06-UI-SPEC "States"):
  - **Sin pendientes**, tocar el widget en cualquier parte fuera del «+» abre la app en Pendientes, sin resaltar nada (como «+N más»).
  - El «+» sigue encima, con su propia acción: abre «Crear» en modo Tarea con el teclado (ADR-258).
  - **Sin cambios:** los textos del estado vacío («No tienes tareas pendientes» / «Toca + para agregar una.»), su lugar y su lectura con TalkBack; los mensajes siguen abriendo la app en su propia pantalla; mientras se lee el archivo solo el «+» es objetivo.
- **Descartadas:** que el texto del estado vacío no sea objetivo (lo que había).
- **Motivo:** en el Fold, tocar el widget vacío no hacía nada fuera del «+»; el usuario quiere llegar a Pendientes desde ahí.

### ADR-261 — Decisiones de implementación del widget, sus nombres de código y sus lecturas (amplía ADR-258; lectura de ADR-062)
- **Estado:** Aprobada el 2026-12-14, al cerrar la fase 6 de la planificación. Son decisiones del agente al construir el widget (planes 06-01 a 06-08). El usuario confirmó en el Fold, el 2026-12-14, las que llevan su respuesta citada, y eligió él WorkManager 2.11.2; las demás no se le preguntaron una por una.
- **Decisión:**
  - (a) **Nombres de código** (como ADR-213 y ADR-255, quedan como se implementaron). En `widget/`: `TasksWidget` (el `GlanceAppWidget`), `TasksWidgetReceiver` (su receptor, no exportado; el lanzador guarda este nombre, así que cambiarlo quita el widget de todas las pantallas), `WidgetContent` (el contenido, solo con componentes de Glance), `WidgetPalette` (los colores en los tres temas), `WidgetSizes` (los tamaños Compact y Regular), `TickCallback` (la acción del círculo), `WidgetTick` (la marca), `WidgetTicks` (las filas que se están marcando), `WidgetRequest` (lo que el widget pide a la app), `WidgetRefresher` y `WidgetUpdater` (la actualización) y `WidgetDraw` (el dibujo). En `domain/projection/`, puro: `WidgetTasks`, `WidgetSnapshot`, `WidgetRow` y `WidgetMessage` (qué muestra el widget) y `WidgetTaskRef` (la referencia de una fila tomada al dibujarla). En `ui/lists/`: `RowHighlight` (el resaltado al abrir una tarea).
  - (b) **Sin deshacer en el widget:** la marca usa el mismo caso de uso que el círculo de la app (`toggleDone`, por la tubería verificada de [04](04-file-sync.md) §3.5), pero con su propia pila de deshacer. El widget no ofrece deshacer, y el «Deshacer» de la app nunca deshace una marca hecha en el widget.
  - (c) **La marca vuelve a buscar la línea que se dibujó:** cada fila lleva una `WidgetTaskRef` con el anclaje de su línea al dibujarse. Al tocar el círculo se relee el archivo y se busca ese anclaje. Si la línea ya no está, cambió o ya no es una tarea pendiente, no se escribe nada y la tarea reaparece (spec 12 §6). La marca nunca desmarca.
  - (d) **Lo que el widget pide a la app** (`WidgetRequest`: Crear, una tarea, Pendientes o abrir la app): una acción propia de la app, solo con extras (el tipo y, para una tarea, la clave de la fila), con `FLAG_ACTIVITY_NEW_TASK`, `CLEAR_TOP` y `SINGLE_TOP`. La app la atiende una sola vez (borra los extras al usarla), y una petición nunca escribe en el archivo.
  - (e) **Lectura de ADR-062:** la app actualiza el widget con un recolector dentro de su propio proceso, sobre el estado del repositorio y la configuración, y al volver a la app. No añade servicio, alarma, trabajo periódico ni `updatePeriodMillis`, y no hace nada cuando el proceso ya no existe. Eso cuenta como «tras las escrituras» de ADR-062, no como vigilancia con la app cerrada. Solo empuja un dibujo cuando cambia algo que el widget muestra.
  - (f) **El widget lo dibuja la app** (`WidgetDraw`): para cada widget colocado, `GlanceAppWidget.compose` con su id real y después `AppWidgetManager.updateAppWidget`, uno a la vez, volviendo cuando el lanzador ya tiene las vistas. Así se dibujan la actualización, la vuelta a la app y los dos dibujos de la marca. Ya no se usa `updateAll` de Glance, que solo dibuja a través de una sesión de Glance y vuelve antes de dibujar. En el Fold, con la sesión detenida por el sistema y su trabajo de WorkManager en espera, una marca escribía pero el widget seguía mostrando la tarea hasta 28 s, y el check no se veía nunca. La causa y su comprobación están en `.planning/debug/resolved/widget-redraw-after-tick.md`. Mientras una fila se está marcando, el recolector deja los cambios al dibujo final de la marca, que siempre se hace.
  - (g) **Los 250 ms del check** (06-UI-SPEC P-7) se cuentan desde que el primer dibujo de la marca ya está en pantalla, no desde antes de dibujarlo.
  - (h) **Compilación `release`:**
    - Glance 1.2.0 trae WorkManager 2.7.1 (con Room 2.2.5), y con R8 la app se cerraba al arrancar (no podía crear `WorkDatabase`). Se fija WorkManager 2.11.2 (con Room 2.7.0). Lo eligió el usuario: «Fijar WorkManager 2.11.2 (Recomendado)». El comentario de `gradle/libs.versions.toml` cita esta ADR.
    - Glance crea cada `ActionCallback` por reflexión, y R8 completo quitaba el constructor sin argumentos de `TickCallback`, de modo que una marca no hacía nada. `app/proguard-rules.pro` lo conserva para toda implementación de `ActionCallback`.
    - La pregunta de `packageScope` de [02](02-architecture.md) §10 sigue abierta (ver su nota del 2026-12-14).
  - (i) **Lecturas del widget:**
    - El contador cuenta solo las subtareas `[ ]` directas de la tarea (ADR-037: un nivel desde la app). El usuario, en el Fold: «Sí, solo directas (Recomendado)».
    - Con «Agrupar por tag», una tarea abierta desde el widget se busca y se resalta solo en su primer elemento de la lista. El usuario, en el Fold: «me parece bien que solo la primer task salga remarcada ya que esa fue la que se toco en el widget (no se muestran las subtasks)».
    - **R-6 de 06-UI-SPEC:** en 2x2 con tareas (ADR-259), el margen final de 48 dp de la primera fila sustituye al margen de 12 dp de su texto, no se suma a él. Así la primera tarea conserva todo el texto que el «+» permite, y el texto acaba en el borde del objetivo del «+», a 4 dp del disco. El usuario lo vio en el Fold sin pedir cambios.
  - (j) **El texto de las tareas en la pantalla de inicio** es así por diseño. El widget es solo de pantalla de inicio (`widgetCategory="home_screen"`), no de pantalla de bloqueo.
- **Descartadas:** deshacer desde el widget; `updateAll` y las sesiones de Glance como forma de dibujar; contar también las subtareas de las subtareas; resaltar la tarea en todas sus secciones al agrupar por tag; sumar los 48 dp a los 12 dp en la primera fila de 2x2.
- **Motivo:** decisiones registradas en `.planning/phases/06-widget/06-01-SUMMARY.md` a `06-08-SUMMARY.md` y en la sesión de depuración del redibujado, comprobadas en el código.

### ADR-262 — Valores del widget vistos en el Fold (aplica ADR-258 y 06-UI-SPEC)
- **Estado:** Aprobada por el usuario el 2026-12-14, al revisar el widget en el Z Fold (plan 06-08), en debug y en release, con la copia del diario activa.
- **Criterio aceptado por el usuario sin verlo en el Fold:** en la revisión del 2026-12-14, los tags, el contador de subtareas y «+N más» (spec 12 §7) no se miraron en el teléfono. A la pregunta «Solo falta ver en el Fold las tags, el contador de subtareas y el «+N más» del widget (las pruebas automáticas ya los cubren). Tu copia ya no tiene pendientes. ¿Qué hago?» el usuario respondió «Darlo por bueno»: el criterio queda cumplido con las pruebas de JVM (`TasksWidgetContentTest`, `WidgetTasksTest`) y WID-01 se completa.
  - **Actualización del 2026-12-15** (segunda revisión en el Fold): el usuario vio el contador («Si se ve el subtask counter») y la línea «+N más» («Si muestra 5 tasks y sale el +2»). Por los tags se le preguntó dos veces y no los nombró en ninguna respuesta: siguen aceptados con las pruebas de JVM, no vistos.
- **Respuestas del usuario:**
  - Sobre el aspecto y el tamaño: «La verdad es que se ve bastante bien, aunque a mi gusto el texto es demasiado pequeño, pero comprendo porque es tan pequeño para que pueda verse un poco más ded texto, por lo que considero que asi esta bien dejarlo, en cuanto a la redimenación y todo lo demás funciona de maravilla, conforme se redimenciona los textos se alargan o se ocntraen sin quedarse atorados y la animación es bastante smooth. El color del widget y todo en general me encanta».
  - Sobre el «+» y el resaltado: «Toca el mas si abre el creador de tarea diectamente lo cual es excelemte y al presionar saobre una tarea se abre la app y me resalta durante unos segundos la misma».
  - Sobre el tema y la posición del resaltado: «Al cambiar el tema se cambia tambien en el widget. Sobre el highlight si se ve hasta arriba de la pantalla, funcioan igual unfolded».
  - Sobre la marca, en la release final: «Ahora si todo funciono bastante mejor, nada se retraso, se muestra la tarea unos segundos marcada y luego desparece. El redimensionamiento, fold unfold nada causo problemas».
- **Decisión** (los valores propuestos de 06-UI-SPEC, tal como quedan):
  - **Vistos y sin cambios:**
    - P-1: el panel en el color `glassUnderlay` del tema, sólido.
    - P-2: las esquinas con el radio de widget del sistema (su valor real en el Fold no se leyó).
    - P-3: en tamaños mayores, la franja de 48 dp con solo el «+».
    - P-4: el disco del «+» de 40 dp en un objetivo de 48 dp.
    - P-5: el margen interior de 4 dp.
    - P-14: filas planas, sin tarjeta ni divisor.
    - El tamaño del texto: el usuario lo ve pequeño, pero lo deja así.
  - **P-6, los tamaños de Glance** (Compact 110 × 110 dp; Regular 180 × 110 y 110 × 180 dp): sin cambios; el usuario aprobó el cambio de forma al redimensionar en las dos pantallas. Los tamaños que informa el lanzador (`dumpsys appwidget`) no se anotaron.
  - **P-7, el check:** al menos **250 ms** en pantalla, contados desde el primer dibujo (ADR-261 (g)). Visto en la release final: la tarea se ve marcada y luego desaparece.
  - **P-10, la espera del resaltado:** **600 ms** entre dos `motion.fade`, una sola vez. Visto, sin cambios ([01](01-design.md) §8).
  - **P-11, el desplazamiento:** solo si la fila no está entera a la vista, al instante, dejando la fila **60 dp** bajo el borde de arriba de la lista. El usuario lo confirmó en las dos pantallas.
  - **Cambiados en el Fold:**
    - P-3 en 2x2: de la franja propia del «+» (cabía una tarea) al «+» flotando sobre la lista (caben dos), por ADR-259.
    - El estado vacío: de solo el «+» como objetivo a todo el panel abriendo Pendientes, por ADR-260.
  - **Vistos el 2026-12-15, sin cambios:**
    - P-9: el contador (el usuario no habló de su lugar, bajo los tags).
    - P-15: el círculo sin acción mientras se marca. Con dos toques rápidos: «Al presionar 2 veces rapido se marca y desaparece»; en el archivo cambió una sola línea.
    - P-16: la línea «+N más».
  - **Sin ver en el Fold** (construidos y probados en JVM; quedan como propuestos):
    - P-8: los tags en una fila cortada al final.
    - P-12: los mensajes sin «+» y centrados.
    - P-13: mientras se lee el archivo, solo el panel y el «+».
- **Descartadas:** agrandar el texto (el usuario lo deja como está).
- **Motivo:** 06-UI-SPEC dejó estos valores para verlos en el Fold. Las respuestas son de las revisiones del 2026-12-14 y del 2026-12-15 (`.planning/phases/06-widget/06-08-SUMMARY.md`).

### ADR-263 — La pantalla de arranque, del color de la app según el tema elegido
- **Estado:** Aprobada por el usuario el 2026-12-15, en la segunda revisión del widget en el Fold.
- **Pregunta:** «El destello blanco es la pantalla de arranque de Android al abrir dotmark (desde el «+» o una tarea). Marcar un círculo no la muestra. Sale blanca aunque uses el tema oscuro. ¿La arreglo?»
- **Respuesta del usuario:** «Del color de la app (Recomendado)». El texto de esa opción: «La pantalla de arranque toma el fondo de dotmark según el tema elegido en Configuración: oscura con el tema oscuro, clara con el claro. Android la sigue mostrando, pero sin el golpe blanco. Se anota en el spec.»
- **Decisión** ([01](01-design.md) §4.3):
  - El fondo de la pantalla de arranque y el de la ventana de la app son el `background` de cada tema: Base de Mocha (`#1e1e2e`) en el oscuro y Base de Latte (`#eff1f5`) en el claro.
  - **Automático:** el tema del manifiesto, que sigue al sistema (`values` y `values-night`).
  - **Claro y Oscuro:** un tema de arranque propio (`Theme.Dotmark.Light` y `Theme.Dotmark.Dark`), igual en los dos modos del sistema, que la app le da a Android con `SplashScreen.setSplashScreenTheme`. Con Automático le da `Resources.ID_NULL`, que vuelve al del manifiesto.
  - La app se lo dice a Android cada vez que pasa a primer plano y cada vez que cambia el tema, con el tema guardado. Android guarda el **nombre** del tema, también al actualizar la app: esos dos nombres no se cambian.
  - Sin cambios: el icono, la duración y la ausencia de animación propia.
- **Límites de Android** (leídos en el código de AOSP 12 y 16; no comprobados en el Fold). Solo se notan con Claro u Oscuro mientras el sistema está en el otro modo:
  - El primer arranque después de actualizar a esta versión usa todavía el tema del manifiesto, que sigue al sistema: Android no conoce el tema elegido hasta que la app se abre una vez. También puede pasar tras reiniciar el teléfono, porque Android no guarda ese dato en el acto.
  - Android solo aplica el tema elegido cuando el arranque crea la pantalla de la app de nuevo. Si vuelve a una dotmark que sigue en Recientes y muestra la pantalla de arranque en vez de la última imagen, usa el tema del manifiesto.
  - El primer fotograma de la app puede verse en Automático hasta que se lee lo guardado ([15](15-settings.md) §3); esta decisión no lo cambia.
- **Descartadas:** dejarla blanca; `UiModeManager.setApplicationNightMode`, que Android guarda para la app y que probablemente cubriría los límites de arriba (no probado), pero cambia el modo de toda la app y vuelve a crear la pantalla al cambiar de tema (descartada por el agente; no se le preguntó al usuario).
- **Motivo:** `Theme.Dotmark` heredaba el fondo blanco de `android:Theme.Material.Light`, así que cada apertura desde fuera de la app daba un golpe blanco también con el tema oscuro.
- **Cierre por el usuario (2026-12-15):** con la versión `release` que lleva este cambio instalada en el Fold, se le pidió mirar el arranque y respondió «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase». No detalló cada caso; el hueco de Android descrito arriba queda aceptado como está.

### ADR-264 — Secciones por día, notas de hoy y filtro por día (modifica ADR-049, ADR-051, ADR-053, ADR-090, ADR-092, ADR-144, ADR-155, ADR-174, ADR-184, ADR-185, ADR-186, ADR-187, ADR-199, ADR-207, ADR-208, ADR-248 y ADR-258)
- **Estado:** Aprobada por el usuario el 2026-12-15 (fase 6.1), con su respuesta al texto completo, citada abajo en «Respuesta del usuario al texto». Implementada el 2026-12-16: ver ADR-265 (nombres de código, decisiones de implementación y lo visto en el Fold); ADR-265 no la modifica. Los specs que esta ADR cambia pasan de Borrador a «aprobados el 2026-12-15, sin implementar». Aprobar el texto completo no vuelve del usuario lo de (b) y (c): lo de (a) sigue siendo lo que el usuario dijo; lo de (b) y (c) siguen siendo lecturas y propuestas del agente, ahora aprobadas por él con el texto completo y sin ningún cambio.
- **Petición del usuario** (2026-12-15, `.planning/phases/06.1-day-sections-and-day-filter/06.1-REQUEST.md`): Pendientes con solo las notas de hoy y las tareas pendientes de todos los días; Notas y Terminadas separadas por días; filtro por día además del filtro por tag. Sus respuestas a las preguntas del agente: «Si siempre de muestran» (si hoy tiene notas pero ninguna tarea, se ven); «Lo mejor sería que la quitarás y quedara solo el encabezado» (la fecha bajo cada entrada); «También con migradas y canceladas»; «Los que sugieres» (los accesos «Hoy», «Ayer», «Últimos 7 días» y un calendario para un día o un rango); «Se combinan los filtros»; «No hay mejoras en filtros de tags». Sobre las tareas migradas: «mi idea principal y la que se debe respetar es que la mudanza como tal lo que hace es mover las tareas pendientes de otro días a el día de hoy en el documento, para no tener que estar bajando para buscar que tareas faltan. Lo que si funciona bien en el documento ya que se marcan con el símbolo de Migradas, pero en la app se muestra como te menciones dos veces y eso no debería de sucede, en la pantalla de pendientes no deben de haber tareas duplicadas porque se trajeron de otro días para acá». Sobre las notas sueltas de Migradas, Terminadas y Canceladas, el usuario respondió «Me parece» a la propuesta de que esas listas muestren solo tareas.
- **Decisión** ([05](05-views.md) §3.1 a §3.5, [08](08-notes.md), [09](09-tags.md) §3.3, [12](12-widget.md), [14](14-foldable-layout.md) §3.4, [15](15-settings.md), [17](17-navigation.md), [18](18-morph-transitions.md); el texto escrito de cada spec lo aprobó el usuario el 2026-12-15):
  - **(a) Decisiones del usuario** (2026-12-15; D-01 a D-08 de su petición y D-09 a D-21 de la conversación de la fase, en `06.1-CONTEXT.md`):
    - **D-01:** Pendientes conserva las tareas pendientes de todos los días. De las notas sueltas (de primer nivel) muestra solo las de hoy, también cuando hoy no tiene ninguna tarea.
    - **D-02:** Una nota que cuelga de una tarea se queda bajo esa tarea.
    - **D-03:** Notas, Terminadas, Migradas y Canceladas llevan un encabezado por día, el más nuevo arriba, y ninguna fecha bajo cada entrada.
    - **D-04:** El filtro por día ofrece «Hoy», «Ayer», «Últimos 7 días» y un calendario para un día o un rango.
    - **D-05:** Los filtros de día y de tag se combinan. El filtro de tags no cambia.
    - **D-06:** Una tarea migrada aparece una sola vez en Pendientes, como su copia pendiente. La original `[>]` se ve solo en Migradas. Una subtarea `[>]` no se muestra bajo su padre pendiente en Pendientes; un padre `[>]` con un hijo pendiente se queda como fila de contexto de ese hijo.
    - **D-07:** Terminadas, Migradas y Canceladas muestran solo tareas, con las notas que cuelgan de ellas.
    - **D-08:** El ajuste de notas solo activa o desactiva las notas de hoy en Pendientes.
    - **D-09:** «Terminadas recientes» sigue como hoy: lista plana, con la fecha bajo cada tarea.
    - **D-10:** El bloque de notas se titula «Notas de hoy» y no lleva fecha bajo cada nota.
    - **D-11:** El ajuste se llama «Mostrar las notas de hoy en Pendientes».
    - **D-12:** Texto del encabezado de un día: «Hoy · 15.Dic.Mar», «Ayer · 14.Dic.Lun» y, para cualquier otro día, solo la fecha («13.Dic.Dom»). Otro año añade « · 2025», como hasta ahora (ADR-147). Sin contador.
    - **D-13:** El encabezado se va con la lista al desplazarla; no se queda fijo.
    - **D-14:** Con «Agrupar por tag» activo solo se ven las secciones de tag, como hoy, sin encabezados de día, y la fecha vuelve bajo cada entrada.
    - **D-15:** Calendario: el primer toque elige ese día, un segundo toque en otro día completa el rango y un tercero empieza de nuevo. Se puede tocar cualquier día; los días con entradas se resaltan.
    - **D-16:** El filtro por día sigue el alcance del filtro de tags: cada pantalla tiene el suyo y no se recuerda al cerrar la app (ADR-092).
    - **D-17:** Bajo el título, el día es un chip más que se puede quitar («Ayer», «08.Dic.Mar – 12.Dic.Sab»), antes de los tags. Tocarlo quita solo el día; «Quitar filtro» quita el día y los tags.
    - **D-18:** En Pendientes, el bloque «Notas de hoy» se ve solo cuando los días elegidos incluyen hoy. Las notas de otros días nunca se ven ahí.
    - **D-19:** Con un filtro por día, «Terminadas recientes» filtra primero por día y luego toma las N más nuevas del ajuste. Con solo tags sigue como hoy (toma N y luego filtra).
    - **D-20:** «Fechas» y el filtro por día son dos cosas. «Fechas» sigue abriendo el día entero (vista de un día, ADR-181). El filtro por día vive dentro de «Filtros» y solo recorta la lista que se muestra. En un día abierto, el filtro ofrece solo tags.
    - **D-21:** Tocar un tag en la barra lateral conserva el filtro por día de esa lista: reemplaza solo la parte de tags, y tocar de nuevo el único tag incluido quita solo los tags. Modifica ADR-185 y ADR-186 en la parte del día.
    - **Cuatro respuestas del usuario del 2026-12-15** a preguntas del contrato de diseño (`06.1-UI-SPEC.md`), tal como las anotó el contrato (no se guardó la cita textual): **Q-1**, con Pendientes sin tareas pendientes pero con notas de hoy, el mensaje del estado vacío se ve encima del bloque «Notas de hoy»; **Q-3 (primera mitad)**, el calendario del filtro resalta los días con cualquier entrada (`daysWithEntries`, como «Fechas»), no los de la lista que se filtra; **Q-4 (el botón)**, se añade un botón «Quitar día» dentro del filtro; **Q-6**, al tocar en el widget una tarea que oculta un filtro, se quita solo lo que la oculta (primero el filtro por día y el de tags solo si también la oculta), la agrupación se queda y el widget nunca sigue el filtro por día.
  - **(b) Lecturas del agente** (no las dijo el usuario; las aprobó el 2026-12-15 con el texto completo, sin cambiarlas):
    - **R-1:** los hijos están siempre bajo el mismo encabezado de día que su padre en el archivo, así que el filtro por día nunca los separa. Los tags conservan su regla por fila con padres de contexto (ADR-146).
    - **R-2:** «Últimos 7 días» es hoy y los seis días anteriores; los días futuros quedan fuera.
    - **R-3:** «Hoy», «Ayer» y «Últimos 7 días» siguen la fecha actual: pasada la medianoche significan el día nuevo, y también los encabezados y «Notas de hoy».
    - **R-4:** dos encabezados con la misma fecha en el archivo forman una sola sección.
    - **R-5:** en Migradas, la sección de una entrada es el día de la original `[>]`.
    - **R-6:** la regla de las originales `[>]` en Pendientes llega también al widget, que dibuja el mismo bloque (ADR-258); en la práctica no cambia ninguna fila, porque una `[>]` original nunca fue una fila del widget (solo cuenta las tareas `[ ]` de primer nivel).
    - **R-7:** una nota de primer nivel con una tarea pendiente debajo se queda en el bloque de pendientes, sea de qué día sea (ADR-249 (b)). Una tarea `UNKNOWN` cuenta como pendiente para esta regla (lectura de la pregunta 4 de la investigación).
    - **Lecturas de las preguntas de la investigación** (`06.1-RESEARCH.md`, «Open Questions»), cada una con su respuesta recomendada:
      - (2) «Notas de hoy» conserva el contador, «Notas de hoy · N», como el encabezado de cada bloque del inicio.
      - (3) una nota de primer nivel que tiene debajo una tarea hecha, migrada o cancelada se muestra en esa lista, como fila de contexto sobre su tarea y en la sección de su día, para que la tarea no pierda a su padre (ADR-144).
      - (4) una tarea `UNKNOWN` bajo una nota cuenta como algo pendiente, así que la nota se queda con las tareas pendientes y no pasa a «Notas de hoy».
      - (6) reglas del calendario: si el segundo día es anterior al primero, el rango se da la vuelta; tocar dos veces el mismo día deja ese solo día; abrir de nuevo el filtro empieza una elección nueva, sin ningún toque pendiente; un rango puede incluir días futuros (Pendientes muestra los días destino de las migraciones), y solo «Últimos 7 días» los excluye.
      - (7) chip de un día elegido en el calendario: su fecha, aunque sea hoy (no se vuelve «Hoy»); de un rango, «A – B», y cada lado con ` · AAAA` solo cuando no es el año actual; los accesos se quedan «Hoy», «Ayer» y «Últimos 7 días» después de la medianoche.
      - (9) cuando un tag o un día desaparece del archivo, o se toca un tag desde el ritual o la configuración, cambian solo los tags: el filtro por día de Pendientes se conserva; el «sin filtro» de ADR-184 y ADR-199 se lee «sin filtro de tags».
      - (10) con día y tags a la vez, «Terminadas recientes» filtra por día, toma las N más nuevas y después filtra por tag.
      - (11) «Ayer» al cruzar el año se lee «Ayer · 31.Dic.Jue · 2026» (el año va después de la fecha).
      - (12) con «Agrupar por tag», el filtro por día sigue recortando la lista y su chip se sigue viendo; solo desaparecen los encabezados de día.
    - **C-1, C-2 y C-3** del contrato de diseño: [17](17-navigation.md) §3.8, [18](18-morph-transitions.md) §1 y [09](09-tags.md) §2 decían que las opciones y la lógica del filtro no cambian y que el filtro es solo de tags (C-1: ahora ganan la parte del día); en el calendario del filtro se puede tocar cualquier día, mientras que en «Fechas» siguen siendo tocables solo los resaltados (C-2, ADR-208); una persona que usa TalkBack oye el día solo en el encabezado, ya no en cada entrada de esas cuatro listas (C-3).
    - **Lo que no cambia:** lo que escribe el ritual y el swipe de migrar, y que ningún cambio de esta ADR escribe en el archivo; ADR-249 (b) sigue vigente (esta ADR lo cita, no lo modifica); la vista de un día de «Fechas» (D-20).
  - **(c) Propuestas visuales del agente** (de `06.1-UI-SPEC.md`; el usuario las aprobó el 2026-12-15 con el texto completo de los specs, sin cambiarlas; siguen siendo del agente):
    - **P-1:** encabezado de día en `type.label` (14/20, peso 500), `textSecondary`, con solo «Hoy» o «Ayer» en `textPrimary`; 16 dp arriba y 8 dp abajo como `SectionHeader`; semántica de encabezado; no se queda fijo.
    - **P-2:** la parte del día es el primer bloque del filtro, encima de «Incluir», en la hoja y en la barra lateral; rótulo «Día».
    - **P-3:** accesos «Hoy», «Ayer» y «Últimos 7 días» como chips neutros: relleno `selection` al estar elegidos, borde de 1 dp `overlay`, 32 dp de alto dentro de una caja táctil de 48 dp; excluyentes entre sí y con una elección del calendario; tocar el elegido quita el día.
    - **P-4:** el calendario se despliega bajo una fila «Otro día o rango» con un icono de calendario sin marca (el único icono dibujado nuevo), cerrado por defecto, con la línea de valor mientras hay una elección del calendario; despliegue en línea, sin morph ni cortina.
    - **P-5:** celdas del calendario: los días con entradas con el círculo de acento y el brillo de «Fechas»; hoy con un contorno de 1 dp en `textSecondary`; el rango como una banda `selection` de esquinas rectas; la primera y la última celda del rango redondeadas por fuera y con el número en peso 500; cualquier día se puede tocar; el rango nunca lleva acento. (La segunda capa de las puntas se corrige en «P-5 corregida».)
    - **P-6:** el calendario avanza mes a mes, también por meses sin entradas, desde el mes más antiguo con entradas hasta el más nuevo entre el último mes con entradas y el mes de hoy, ampliado para incluir el rango elegido; se abre en el mes del final del rango o, sin día, en el de hoy.
    - **P-7:** ayudas del calendario: «Toca un día; toca otro para elegir un rango.» y «Toca otro día para completar el rango.».
    - **P-8:** botón «Quitar día» al final de la línea del rótulo «Día», solo con un día elegido (el usuario añadió el botón, Q-4; su sitio y su aspecto son de esta propuesta).
    - **P-9:** chip del día en la fila de chips: relleno `selection`, `textPrimary`, sin mayúsculas, la misma geometría y caja de 48 dp que un chip de tag, sin «×»; un rango largo solo se parte después de la raya.
    - **P-10:** en la hoja, al terminar de desplegarse el calendario se trae a la vista; no se pliega solo al elegir un rango.
    - **P-11:** en la barra lateral el calendario ocupa el ancho interior del panel, sin el margen extra de las opciones en línea (celdas de unos 29 dp en vertical y 39 dp en horizontal).
    - **P-12:** sin escala al pulsar (solo la ondulación) en los chips y celdas; los rellenos cambian con `motion.fade`.
    - **P-13:** textos de TalkBack: «Filtro por día: Hoy», «Filtro por días: de 08.Dic.Mar a 12.Dic.Sab», las celdas con «hoy», «con entradas», «seleccionado», «inicio del rango», «fin del rango» y «dentro del rango», y las etiquetas de clic «Elegir» y «Quitar» de los accesos.
    - **P-14:** texto «Ninguna tarea cumple el filtro», con «Quitar filtro», encima de «Notas de hoy» cuando el filtro oculta todas las tareas pendientes pero se ven las notas de hoy.
    - **P-15:** los accesos se guardan como valor relativo y su chip no cambia de texto después de la medianoche; una elección de hoy en el calendario se queda como fecha.
    - **Extensiones de [01](01-design.md) (Q-5):** (a) el calendario del filtro comparte la excepción a los 48 dp mínimos de «Fechas» (ADR-208): celdas de unos 29 a 41 dp; (b) la lista cerrada del acento gana los días con entradas de ese calendario (el círculo de ADR-208).
    - **Dos lecturas al planificar:** (1) los meses del calendario del filtro incluyen siempre el mes de hoy y el del rango elegido; (2) «Ninguna tarea cumple el filtro» se ve solo cuando el filtro oculta alguna tarea del bloque de pendientes; sin tareas que ocultar, se ve el «No tienes tareas pendientes» de siempre.
    - **Nombre de código (aprobado):** el componente de UI del encabezado de día se llama `DayHeading`, aunque `core` usa ese nombre para el tipo de línea del heading `## DD.Mmm.Ddd` (glosario, «Heading de día»): no chocan porque están en paquetes distintos. Fue el punto 23 de la lista que se mostró al usuario y lo aprobó con el texto completo.
    - **P-5 corregida** (también propuesta): la primera y la última celda de un rango llevan una segunda capa de `selection` a la mitad de su fuerza y no a toda, porque a toda fuerza el número queda bajo los 4,5 a 1 que el propio contrato pide (de 4,19 a 4,36 en el tema claro; con media fuerza, de 4,66 a 4,87).
- **Respuesta del usuario al texto** (2026-12-15): se le mostraron los 22 puntos de lo que quedaba abierto (cada uno con su valor recomendado) y un punto 23, el nombre `DayHeading`. Respondió, textualmente: «Pense que ya habias terminado, entonces apruebo todo». Se registra como **aprobar todo con el texto completo**: ningún valor por defecto cambió, y ninguno de los 23 puntos se comentó por separado, así que cada uno consta como «aprobado con el texto completo», no como una respuesta individual. Esto incluye las lecturas R-1 a R-7 y las de la investigación, las propuestas P-1 a P-15 con la corrección de P-5, las dos lecturas al planificar, las dos extensiones de [01](01-design.md) (Q-5), las correcciones C-1 a C-3 y el nombre `DayHeading`. Ningún plan de código de la fase (06.1-02 a 06.1-08) necesita revisión.
- **Descartadas:** encabezados por día también en «Terminadas recientes»; el título «Notas» sin «de hoy», con o sin fecha; un encabezado de día con la cuenta de entradas; el encabezado fijo; que «Fechas» pase a ser el filtro; un interruptor de modo para elegir día o rango; que solo se puedan tocar los días con entradas; que Pendientes muestre las notas de los días elegidos; filtrar las últimas N y después el día; etiquetas de tag y luego de día con «Agrupar por tag»; el nombre «Notas de hoy en Pendientes» para el ajuste; un filtro por día compartido entre pantallas; filas y botones aparte en lugar de un chip; que el tag de la barra lateral reemplace también el día; que Pendientes siga mostrando la original `[>]` mientras su copia está pendiente; las notas sueltas de cada día en Migradas, Terminadas y Canceladas; un selector de fechas de Material (abre su propia superficie, rompe el vidrio y no da la regla de toques de D-15; descartado por el agente).
- **Motivo:** el usuario vio cada tarea migrada dos veces en Pendientes después del ritual, y quiere leer las listas por días y recortarlas por día: la mudanza trae lo pendiente a hoy para no tener que bajar a buscar lo que falta, así que Pendientes no debe mostrar una tarea dos veces. Cambian solo lo que se muestra: nada de esto escribe en el archivo, y lo que escriben el ritual y el swipe sigue igual ([03](03-markdown-format.md), [04](04-file-sync.md)).

### ADR-265 — Secciones por día y filtro por día: nombres de código, decisiones de implementación y lo visto en el Fold (aplica ADR-264)
- **Estado:** Aprobada el 2026-12-16, al cerrar la fase 6.1 (planes 06.1-01 a 06.1-10). Las decisiones del usuario siguen siendo D-01 a D-21 de ADR-264 (a), sin cambios. Lo de (b) son decisiones del agente al construir; lo de (c) es lo que el usuario vio en el Fold el 2026-12-16 (plan 06.1-09), con respuestas generales. Esta ADR no modifica ADR-264: el usuario no cambió ningún valor en la revisión.
- **Decisión:**
  - **(a) Nombres de código** (como ADR-213, ADR-255 y ADR-261, quedan como se implementaron). En `domain/projection/` (puro): `DayFilter` (`Today`, `Yesterday`, `LastSevenDays` y `Range`; `resolve`, `applyDayFilter`, su texto guardado y sus rótulos), `DaySections` (`daySections` y `dayHeadingLabel`; el tipo `DaySection`), `DayRangePick` (el archivo con `pickDay`, `DayPick` y `waitsForSecondTap`: las reglas de toque del calendario). En `ui/components/`: `DayHeading` (el encabezado de día; el usuario aprobó el nombre, ADR-264 (c)). En `ui/lists/`: `DayRows` (las filas de las listas por días). En `ui/filter/`: `DayFilterBlock` (el bloque «Día» con los accesos, «Quitar día» y la fila «Otro día o rango») y `DayRangeCalendar` (el calendario del filtro). En `ui/`: `DayChangeEffect` y `millisToNextDay` (`DayChange.kt`), `AppViewModel.today` y `AppViewModel.refreshToday` (el día de hoy del modelo de vista), `ScreenView.days` y `ScreenView.isActive` (el día de cada pantalla, junto a su filtro de tags) y `ViewKey.offersDays` (qué pantallas ofrecen el día). El rango de días de «Terminadas recientes» es el parámetro `days` de `Projections.recentDone`. `ListOptions` lleva `today` sin valor por defecto.
  - **(b) Decisiones del agente al construir** (no las dijo el usuario ni están en ADR-264; el usuario no las revisó una por una):
    - **Cómo se nota el cambio de día:** un único escritor, `refreshToday`, que lee la hora del reloj de la app y no toca el archivo ni las preferencias. Se llama en cada `ON_RESUME` y desde `DayChangeEffect`, un `LaunchedEffect` de la raíz que espera hasta la próxima medianoche local y vuelve a esperar. `millisToNextDay` mide sobre la línea de instantes (`atStartOfDay(zona)` y `Duration.between`), así que un día de 23 o 25 horas, o uno que empieza a la 01:00, termina en la medianoche local real; la espera nunca es menor de un segundo. El efecto lee su hora y su llamada con `rememberUpdatedState`, así que recomponer nunca reinicia la espera. Volver a la app sí la reinicia (`ON_START`): el reloj de la espera se para mientras el teléfono duerme, y sin eso «Hoy» podía quedarse en el día anterior si la app estaba abierta a medianoche (revisión del código de la fase, WR-01, 2026-12-16; `TodayRefreshTest.theMidnightIsNotMissedWhenThePhoneSleptSinceTheWaitBegan`). Un cambio de zona horaria con la app en primer plano se nota al volver a ella. Abrir una tarea desde el widget también lee la fecha (`showTask`).
    - **La suposición A1 se cumplió:** un `LaunchedEffect` con `delay` dentro de la composición no impide que las pruebas de Compose queden en reposo, y la espera se dispara con el reloj de prueba. No hizo falta el plan de reserva con `View.postDelayed`.
    - **El primer toque que espera nunca se guarda:** es un valor `remember` del calendario; no se guarda en el borrador de la hoja, ni sobrevive a plegar o desplegar el teléfono, ni lo lee nada del archivo. Cada pantalla abre su calendario plegado y un primer toque que esperaba en una lista nunca completa un rango en otra.
    - **Un rango se comprueba contra el día aplicado:** un primer toque cuenta solo mientras el filtro es exactamente ese día (`waitsForSecondTap`); tras un acceso, un día quitado u otro rango, un toque pendiente viejo se ignora.
    - **El rótulo y el filtro leen la fecha de la fila** (el encabezado bajo el que está), así que un hijo, una fila de contexto y la original `[>]` de Migradas caen en su propio día sin una regla más (R-1, R-5). El borrador de la hoja guarda el día como texto, y una selección guardada antes de que existiera el día (cuatro valores) se restaura sin día.
    - **Durante una recarga** la pantalla conserva el contenido anterior de la misma lista, así que los encabezados y los grupos de tag no parpadean (spec 01 §9). Una consecuencia: los grupos de tag también se conservan durante la recarga.
    - **Una original `[>]` nunca cumple para Pendientes:** la proyección ya no llama a `findMigrationCopy` (queda en `core` para des-migrar). Las listas de estado (Terminadas, Migradas, Canceladas) pierden el parámetro de opciones, porque el ajuste de notas ya no puede llegarles. «Terminadas recientes» recibe sus días de un flujo propio, resuelto contra el `today` recogido, de modo que se vuelve a proyectar a medianoche y al cambiar el filtro. El widget y la app dan las mismas claves de fila (`WidgetTasks.contentOf(today)` y `WidgetRefresher(today)`), y al widget nunca se le pasa el filtro por día.
    - **Meses del calendario:** siempre incluyen el mes de hoy y el del rango aplicado (lectura al planificar, punto 9 de la lista de 06.1-01). «Las primeras semanas» de P-10 son la cabecera, la fila de días de la semana y dos semanas. La P-5 corregida se construyó como `selection` al 12,5 % de opacidad como segunda capa de las puntas. Una celda dentro del rango lleva siempre `textPrimary`, para que el número sobre `selection` conserve su contraste.
    - **Estado vacío de Pendientes:** el mensaje se ve encima de «Notas de hoy» siempre que el bloque de pendientes está vacío y el de notas no; el indicador `pendingFilteredOut` solo elige su texto («Ninguna tarea cumple el filtro» o «No tienes tareas pendientes»). Las filas del bloque «Notas de hoy», también los hijos de una nota, no llevan línea de fecha.
    - **Al tocar una tarea en el widget** (Q-6): `showTask` pregunta al filtro por día y al de tags, cada uno por su cuenta y sobre Pendientes sin filtrar, si oculta la fila, y quita solo el que la oculta.
    - **La barra lateral:** el bloque de filtro aplica en el acto, sin borrador. Su calendario mide lo mismo que el de «Fechas» porque ninguno de los dos dibuja relleno propio y el bloque del día nunca le aplica el margen interior (P-11). El bloque lo ofrecen las pantallas con `ViewKey.offersDays`, la misma regla para la hoja y la barra.
    - **Ninguna animación nueva sin entrada en la guarda:** `ArchitectureGuardTest` tiene tres entradas nuevas, cada una con su motivo, para los relevos de color y el movimiento de los encabezados que pide el contrato de diseño (`DayFilterBlock.kt`, `DayRows.kt` y `DayRangeCalendar.kt`). No se debilitó ninguna aserción.
    - **Sin cambios en `core/` ni en `data/`:** ningún cambio de la fase escribe en el archivo (`NavIntegrityTest`, una y dos pantallas).
  - **(c) Lo visto en el Fold** (plan 06.1-09, 2026-12-16, en la copia del diario, con el teléfono en esa fecha; compilación debug en las comprobaciones 1 a 7, release instalada al final). El usuario contestó comprobación por comprobación, con respuestas **generales**: no comentó ningún valor de P-1 a P-12 por separado. Cada uno consta, por tanto, como **aceptado con la respuesta general** de su comprobación, no como una respuesta individual, y ningún valor cambió.
    - Comprobación 1 (encabezados en las cuatro listas; Pendientes con «Notas de hoy» y sin la original migrada; cerrado): «Asi esta bien». Cubre P-1.
    - Comprobación 2 (el filtro con su calendario, la ayuda, el rango y el chip; cerrado): «Asi esta bien». Cubre P-2 a P-10 y P-12.
    - Comprobación 3 (texto grande, con un rango de este año, y el rótulo del ajuste de notas; cerrado): «Asi esta bien, no agregues el dia de 2025». La copia solo tiene 2026 y el calendario no llega a ningún día de 2025; el agente ofreció añadir un día de 2025 a la copia y el usuario dijo que no. La escala de letra que probó no se midió.
    - Comprobación 4 (dos calendarios en la barra lateral; «Fechas» abre el día y solo hay tags en el filtro; abierto): «Asi esta bien». Cubre P-5 y P-11. No dijo por separado cómo se veía de pie y de lado.
    - Comprobación 5 (otro tag de la barra lateral conserva el día; plegar y desplegar): «Asi esta bien».
    - Comprobación 6 (tocar en el widget una tarea de otro día con «Hoy» elegido): «Asi esta bien».
    - Comprobación 7 (migrar con swipe y «Deshacer»): «Ya instala la version final funciona bien, ya no mas pruebas». No se repitió en la compilación release, por decisión del usuario; la copia quedó idéntica byte a byte (SHA-256 `357a1eb4…8853f9`) antes y después de la revisión.
    - **Valores aceptados con la respuesta general, sin cambios:** P-1 a P-12 de ADR-264 (c), con la P-5 corregida.
    - **No revisado por el usuario en el teléfono** (cubierto por las pruebas automáticas): los textos con año («· 2025», un rango de dos años) y la escala de letra grande con ellos (`DayFilterUiTest.aTwoYearRangeIsOneChipThatMayWrapOnlyAfterTheEnDashAndNeverOverlapsQuitarFiltroInA246DpRow`, `DaySectionsTest.anotherYearAddsItAfterTheDate`); los textos de TalkBack de P-13; el texto «Ninguna tarea cumple el filtro» de P-14 (no estaba entre las comprobaciones); y P-15, que los accesos se guardan relativos (`DayFilterTest.everyValueGoesToItsSavedTextAndBack`, `TodayRefreshTest.theFilterHoyKeepsItsChipAndListsTheNewDayAfterMidnight`). La comprobación de respaldo del contrato de diseño (48 dp de las celdas, [01](01-design.md) §11) tampoco tiene una confirmación propia en el dispositivo.
    - **El usuario no quiere más comprobaciones en el dispositivo** para esta fase: «Ya instala la version final funciona bien, ya no mas pruebas».
- **Descartadas:** añadir un día de 2025 a la copia del usuario para ver los textos con año (lo rechazó el usuario); el plan de reserva con `View.postDelayed` para la medianoche (no hizo falta); guardar el primer toque del calendario; que el widget siga el filtro por día.
- **Motivo:** los specs son la única fuente de verdad: quien lea las decisiones debe saber qué se construyó, con qué nombres, quién decidió cada cosa y qué vio el usuario. Fuentes: `.planning/phases/06.1-day-sections-and-day-filter/06.1-01-SUMMARY.md` a `06.1-09-SUMMARY.md`.

### ADR-266 — El icono de la app: una libreta con una lista de tareas
- **Estado:** Aprobada por el usuario el 2026-12-16.
- **Contexto:** la app llevaba el icono por defecto de Android Studio y ningún spec hablaba del icono. El usuario: «ahoirta tiene el por defecto de Android y no me gusta, quisiera ver si se le puede poner otro más bonito»; y sobre el dibujo: «Quiero que sea una combinación entre una libreta (por bullet journal) y una lista de tareas».
- **Respuesta del usuario:** «B», a la vista previa con dos versiones: (A) fiel a la imagen que el usuario generó con Gemini, con la libreta más pequeña para que quepa en un icono redondo, y (B) igual que la A con la lista un 28 % mayor. La pregunta incluía anotarlo en los specs, cambiar el icono con su versión temática y la pantalla de arranque, e instalar la app.
- **Decisión** ([01](01-design.md) §4.4):
  - El icono es la versión B, redibujada como vector: `ic_launcher_foreground`, `ic_launcher_monochrome` (un solo color) y el color `launcher_background`.
  - La pantalla de arranque muestra este icono (precisa ADR-263, que conservaba el que hubiera). Su fondo, su duración y la falta de animación propia no cambian.
  - Se borran los iconos por defecto en mapa de bits: desde Android 8 se usa el vector, y la app pide Android 12 (ADR-004).
- **Descartadas:** la versión A (la lista casi no se distingue a tamaño real); usar la imagen de Gemini tal cual (un icono redondo le corta las esquinas).
- **Motivo:** que la app se reconozca en el inicio del teléfono y diga qué es: un bullet journal con tareas.

### ADR-267 — La compilación `release` sin `packageScope` (resuelve la pregunta de [02](02-architecture.md) §10)
- **Estado:** Aprobada por el usuario el 2026-12-22.
- **Pregunta:** «¿Quito `packageScope` de `app/build.gradle.kts`, lo anoto en el spec y subo todo a la rama `gsd/phase-03-context` en GitHub antes de que empieces la fase 7?»
- **Respuesta del usuario:** «Si».
- **Decisión:** la compilación `release` de `app/` activa R8 sobre todo el APK, sin `packageScope`. Es la misma compilación que antes se hacía con un script de inicio fuera del repositorio, y la que el usuario usa a diario en el Fold desde el 2026-12-16.
- **Descartadas:** mantener `packageScope` (la app se cerraba al arrancar con `IllegalAccessError`: en el spike de la fase 0 y el 2026-12-14 y 2026-12-16 en el Fold); seguir compilando con el script de fuera del repositorio (una copia limpia del repositorio no podía dar una `release` que abriera).
- **Motivo:** que `:app:assembleRelease` del repositorio dé, sin pasos ocultos, una app que abre. Esto modifica la nota de ADR-218: ya no hace falta el script.
