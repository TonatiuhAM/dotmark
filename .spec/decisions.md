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
- **Matizada por ADR-119** (el fixture real del repositorio es una copia despersonalizada del diario del usuario, con la misma estructura línea a línea, no versionada en `core/src/test/resources/fixtures/private/`).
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

### ADR-050 — Menú de pantallas en el riel
- **Decisión:** un botón del riel abre a un lado un panel de vidrio con Pendientes, Terminadas, Migradas, Canceladas, Notas y el ritual.
- **Descartadas:** pestañas; estados dentro del filtro.

### ADR-051 — Listas planas con la fecha bajo cada tarea
- **Descartadas:** encabezados por día.

### ADR-052 — Los hijos siempre bajo su padre
- **Decisión:** un hijo pendiente aparece bajo su padre aunque el padre tenga otro estado (el padre se muestra como contexto).

### ADR-053 — Notas del día en Pendientes y pantalla propia de notas
- **Decisión:** la pantalla Notas muestra todas; las notas del día se muestran junto a las tareas (ajuste "Mostrar notas en las listas").

### ADR-054 — Compositor con interruptor y campo de tags
- **Decisión:** un interruptor elige tarea o nota; debajo, un campo de tags con desplegable y escritura libre.

### ADR-055 — Reglas de texto al crear (agente)
- **Decisión:** los saltos de línea se reemplazan por espacios (una entrada = una línea); un `$TAG: ` inicial escrito en el texto se trata como tag; el resto de texto que parece sintaxis se deja tal cual; no se permite el texto vacío.
- **Motivo:** proteger la estructura del archivo sin sorprender al usuario.

### ADR-056 — Fecha al confirmar
- **Decisión:** la entrada nueva usa la fecha del momento de confirmar.

### ADR-057 — Notas: edición completa y no vacías
- **Decisión:** se puede editar el texto y los tags, convertir en tarea (conserva la fecha original) y borrar; no se puede guardar una nota vacía.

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

### ADR-065 — El riel se oculta al hacer scroll
- **Decisión:** se oculta y reaparece con un spring bouncy y estética de vidrio.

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
- **Matizada por ADR-119** (el fixture real del repositorio es una copia despersonalizada del diario del usuario, con la misma estructura línea a línea, no versionada en `core/src/test/resources/fixtures/private/`).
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

### ADR-089 — Completar o cancelar un padre arrastra a sus hijos pendientes
- **Decisión:** los hijos pendientes toman el mismo estado; al revertir el padre, solo cambia el padre.

### ADR-090 — Migradas y notas en las listas
- **Decisión:** las `[>]` aparecen en el home solo mientras su copia siga pendiente. Las notas de cada día aparecen junto a las tareas de ese día. Que solo se muestren las de los días con tareas visibles es criterio del agente.

### ADR-091 — Paneles con proporción fija; reaparición del riel (agente en los valores)
- **Decisión:** los paneles de la pantalla interior tienen proporción fija (1/3 – 2/3, valor del agente). El riel reaparece al subir y al detener el scroll (criterio del agente).

### ADR-092 — Filtro y agrupación
- **Decisión:** tags incluidos (Y u O) y excluidos (NO), sin anidación; el filtro aplica solo a la pantalla actual. En el modo agrupar, una entrada aparece en todos sus grupos. El color del tag se deriva del nombre (siempre el mismo).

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

### ADR-104 — Tokens de espaciado y radios aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de espaciado y radios» de [01](01-design.md) §6 (2026-12-02): `space.xs` 4, `space.sm` 8, `space.md` 12, `space.lg` 16, `space.xl` 24 y `space.xxl` 32 dp; `radius.chip` 8, `radius.row` 12, `radius.surface` 16 y `radius.sheet` 28 dp; `radius.pill` la mitad de la altura del control. Es la misma escala en las dos pantallas.
- **Descartadas:** `radius.chip` en píldora; `radius.row` 16 dp; `radius.surface` 20 dp; `radius.sheet` 24 dp.
- **Motivo:** los cuatro radios son elecciones del usuario en el Z Fold 8. La escala de espaciado y `radius.pill` son propuestas del agente (cuadrícula de 4 dp) que el usuario aprobó sin comentarios.

### ADR-105 — Tokens de tipografía aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de tipografía» de [01](01-design.md) §5 (2026-12-02), sobre la escala de Material 3 (ADR-023): `type.screenTitle` `titleLarge` 22/28 sp peso 400, `type.entry` `bodyLarge` 16/24 sp peso 400, `type.secondary` `bodySmall` 12/16 sp peso 400, `type.tag` `labelMedium` 12/16 sp peso 500 en mayúsculas y `type.label` `labelLarge` 14/20 sp peso 500.
- **Descartadas:** otros estilos de la escala de Material 3 impresa en el dispositivo (`displayLarge` a `labelSmall`, §8.3).
- **Motivo:** las cinco son propuestas del agente sobre la línea base de Material 3 1.4.0; el usuario no dejó comentarios sobre tipografía en la sesión y las aprobó tal cual.

### ADR-106 — Tokens de springs y movimiento aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de springs y movimiento» y el mapa de springs por momento de [01](01-design.md) §8 (2026-12-02): `spring.smooth` ζ 1,00 · rigidez 157,9; `spring.snappy` ζ 0,85 · 157,9; `spring.bouncy` ζ 0,70 · 157,9; `spring.press` ζ 0,90 · 987,0; `spring.reduced` ζ 1,00 · 322,3; `motion.fade` 180 ms; `motion.fade.reduced` 150 ms; `motion.overscroll` banda elástica de iOS con `OverscrollEffect` propio (c 0,55); `press.scale` 0,96; `press.brighten` +0,10. Dos puntos de la propuesta quedan aprobados tal como estaban escritos: la recolocación de filas usa `spring.bouncy` (el usuario eligió ζ 0,75 · rigidez 246,7 para ese momento, que no se convierte en token), y `spring.snappy` se conserva aunque ningún momento lo use hoy.
- **Descartadas:** un sexto token con ζ 0,75 · 246,7 para la recolocación; quitar `spring.snappy`; `smooth`, `snappy`, `sutil-0.80` y `sutil-0.75` para riel y hojas; `press-0.15` y `press-0.25`; `reducido-0.30` (rigidez 438,6); escala al pulsar 0,94 y 0,97; brillo +0,06; estiramiento de Android como overscroll.
- **Motivo:** riel, hojas, pulsación, movimiento reducido, overscroll, `press.scale` y `press.brighten` son elecciones del usuario; `spring.smooth`, `spring.snappy` y los dos fundidos son propuestas del agente. Aclaración de «bouncy» (D-07): `spring.bouncy` tiene ζ 0,70, por debajo de 0,85, así que «bouncy» de [01](01-design.md) §8 y ADR-065 conserva su sentido literal; el rebase (4,6 %) es mayor que el «sutil, como `.snappy`» que pedía D-07, y el usuario lo aceptó al aprobar. El overscroll elástico exige un `OverscrollEffect` propio en la Fase 8, con el vidrio fuera del nodo que lo recibe.

### ADR-107 — Tokens de hápticos aprobados
- **Decisión:** el usuario aprueba la tabla «Tokens de hápticos» de [01](01-design.md) §8 (2026-12-02): `haptic.check` `KEYBOARD_TAP`, `haptic.swipeThreshold` `GESTURE_THRESHOLD_ACTIVATE` (en API 31 a 33, `CONTEXT_CLICK`), `haptic.migrate` `CONTEXT_CLICK` y `haptic.ritualDecision` `SEGMENT_TICK` (en API 31 a 33, `CONTEXT_CLICK`). Los momentos son los de ADR-069.
- **Descartadas:** para marcar, `CONFIRM`, `TOGGLE_ON`, `CONTEXT_CLICK` y `CLOCK_TICK`; para el umbral, `SEGMENT_TICK`, `CLOCK_TICK` y `CONTEXT_CLICK`; para migrar, `CONFIRM` y `GESTURE_END`; para el ritual, `CONFIRM`, `CONTEXT_CLICK` y `REJECT`.
- **Motivo:** las cuatro constantes son elecciones del usuario en el Z Fold 8 (`haptic.check` y `haptic.ritualDecision` confirmadas el 2026-12-02). Ninguna quedó marcada como «no vibra», así que no hay conflicto. En API 31 a 33, el umbral del swipe y el ritual caen en `CONTEXT_CLICK`, la misma constante que usa migrar.

## Parser y writer (fase 1 del roadmap, 2026-12-03)

Decisiones tomadas por el usuario al planificar y ejecutar el parser y el writer del núcleo `core` (D-04, D-07 a D-18 de la fase 2 de `.planning/`), y los nombres de código que difieren del glosario. Ningún ADR de esta sección incluye contenido, conteos ni medidas del fixture real (ADR-079).

### ADR-108 — Finales de línea y codificación revisados con el fixture real
- **Decisión:** ADR-043 se mantiene sin cambios (D-04): las líneas nuevas usan el separador dominante del archivo (LF si no hay ninguno), UTF-8 con BOM preservado, y un archivo que no es UTF-8 válido se abre en solo lectura.
- **Motivo:** el archivo real del usuario es LF, sin BOM, con salto final y UTF-8 válido, y hace ida y vuelta byte a byte, así que no hay nada que cambiar en las reglas de [03](03-markdown-format.md) §3.10.

### ADR-109 — Borrar conserva las líneas opacas y mal formadas entre la entrada y sus descendientes
- **Decisión:** borrar una entrada elimina solo las líneas de la entrada y las de sus descendientes (ADR-084). Las líneas opacas (en blanco, `==SECCION==`, prosa…) y las `MalformedEntry` que haya entre ellas se conservan (D-07). La edición puede ser varias eliminaciones no contiguas con un único inverso combinado.
- **Motivo:** el archivo solo cambia en las líneas de la acción ([03](03-markdown-format.md) §3.1); una línea que no es descendiente no es parte de la acción. Precisa ADR-084.

### ADR-110 — Los headings válidos cortan la jerarquía
- **Decisión:** un `# AAAA` o un `## DD.Mmm.Ddd` válido cierra todos los padres abiertos: una entrada indentada justo debajo no tiene padre y cuenta como de primer nivel de su día, sin tocar su indentación en el archivo (D-08). Un `MalformedDayHeading` y las demás líneas opacas no cortan la jerarquía.
- **Motivo:** una entrada no puede ser hija de otra de un día distinto. Es coherente con ADR-034: el heading mal formado tampoco cambia la fecha de las entradas. Precisa ADR-036.

### ADR-111 — El arrastre llega a todos los descendientes pendientes o desconocidos
- **Decisión:** al completar o cancelar un padre, todos sus descendientes con estado pendiente o desconocido, a cualquier profundidad (hijos, nietos…), toman el mismo estado (`x` o `-`). Vale también cuando el tap en el círculo marca como hecha una `[>]`, `[-]` o `[/]`. Los descendientes `[x]`, `[>]`, `[-]` y `[/]` y todas las notas no cambian. Revertir el padre solo cambia el padre (D-09).
- **Motivo:** amplía ADR-089, que hablaba de «hijos» sin fijar la profundidad, y mantiene ADR-081: una tarea desconocida se comporta como pendiente.

### ADR-112 — `MalformedEntry` queda fuera de la jerarquía
- **Decisión:** una `MalformedEntry` no es padre ni hija de nadie y no corta la jerarquía de las entradas que la rodean; a efectos de jerarquía se trata como una línea opaca. Completar, cancelar o borrar un padre nunca la toca; conserva su aviso hasta que el usuario la corrija con «pasar a nivel superior» o «hacer subtarea de la anterior» (D-10).
- **Motivo:** su indentación no es válida, así que no sirve para decidir de quién es hija (ADR-082, ADR-083).

### ADR-113 — Normalización del texto compartida entre crear y editar
- **Decisión:** una sola función normaliza el texto al crear y al editar (amplía ADR-055): los saltos de línea pasan a espacio, se recortan los espacios de los extremos, un `$NOMBRE: ` inicial se convierte en tag en mayúsculas, los tags del campo van primero y después los del texto, sin duplicados (sin distinguir mayúsculas), y el texto vacío se rechaza (D-12, D-16). Una edición que no cambia nada real (texto recortado y tags iguales, sin distinguir mayúsculas) no escribe ninguna línea (D-13). Un texto formado solo por prefijos de tag, como `$A:` o `$A: $B:`, cuenta como vacío y se rechaza (confirmado por el usuario el 2026-12-03).
- **Motivo:** una entrada es una línea y el usuario no debe ver cambios que no pidió: `- [ ]texto` o un tag en minúsculas solo se normalizan cuando el usuario cambia algo de verdad.

### ADR-114 — Se rechaza toda línea que al releerla sea otra cosa
- **Decisión:** el núcleo vuelve a leer cada línea nueva o reescrita antes de ofrecerla y la rechaza si no da el mismo tipo, estado, nivel, tags y texto que se pretendía. Ejemplo: una nota cuyo texto empieza por `[x] ` pasaría a ser tarea. Esto supera «el resto de texto que parece sintaxis se deja tal cual» de ADR-055 solo en ese caso, y también se aplicará al crear notas (fase 2 del roadmap) (D-14).
- **Motivo:** es la verificación de «toda modificación se valida antes de escribir» ([04](04-file-sync.md), [03](03-markdown-format.md) §3.11): una edición no puede cambiar el tipo de la línea sin que el usuario lo sepa.

### ADR-115 — Headings con mes numérico: formato incorrecto con corrección
- **Decisión:** un `##` con día de 1 o 2 dígitos y dos partes no vacías separadas por puntos que no es un `## DD.Mmm.Ddd` válido es `MalformedDayHeading`, incluido el mes numérico (`## 17.09.Mie`) (D-15). La corrección lo reescribe a `## DD.Mmm.Ddd`: convierte un mes de 1 a 12 en su abreviatura (`09` → `Sep`) y recalcula el día de la semana, así que un día de la semana mal escrito no impide la corrección ([03](03-markdown-format.md) §3.9). No se ofrece corrección si el mes no se lee (`Oc`, `13`) o si la fecha no existe (`29.Feb` en un año no bisiesto, día `00` o `32`). Regla de caracteres finales, elegida por el usuario en el plan 02-03 («Opción A»): un `## DD.Mmm.Ddd` seguido solo de espacios o tabs es `MalformedDayHeading` y la corrección los quita; seguido de cualquier otro texto es una línea opaca.
- **Motivo:** el archivo real mezcla estos headings y el usuario acepta verlos como problemas de formato desde el primer día. La app sigue sin corregir nada por su cuenta (§3.1).

### ADR-116 — Copia de migración: la fecha posterior más temprana
- **Decisión:** la copia de una `[>]` es la tarea de primer nivel con el mismo texto exacto tras el checkbox (tags incluidos) en la fecha más temprana posterior a la de la original, bajo un heading válido y en cualquier estado; si hay empate, la primera en el orden del archivo (D-17).
- **Motivo:** precisa ADR-086 («primera tarea… en un día posterior»): así las cadenas de migraciones siguen funcionando, porque cada copia apunta a la siguiente.

### ADR-117 — «Hacer subtarea de la anterior» es exactamente un nivel
- **Reemplazada por ADR-121** (la entrada queda un nivel más que la entrada anterior de su día, como su hija).
- **Decisión:** la corrección indenta la entrada mal formada exactamente una unidad (nivel 1) de la unidad dominante: tab o 4 espacios, según cuál use más líneas de entradas válidas con indentación; si hay empate o ninguna, tab. No se ofrece si la entrada no tiene una entrada anterior en su día (D-18).
- **Motivo:** precisa ADR-082 y ADR-083: la corrección solo reescribe esa línea y no puede decidir por su cuenta una profundidad mayor.

### ADR-118 — Nombres de código del núcleo que difieren del glosario
- **Decisión:** el glosario ([glossary.md](glossary.md)) dice que sus nombres son propuestas; el código usa estos:
  - `Line` y `lines: List<String>` → `RawLine(text, eol)` y `Document(bom, lines)`.
  - `Entry` (sealed: `Task`, `Note`) → `LineKind.Entry`, dentro de `LineKind` junto con `YearHeading`, `DayHeading`, `MalformedDayHeading`, `MalformedEntry` y `OpaqueLine`.
  - `Entry.parent`, `Entry.children`, `depth`, `Entry.date` y `Entry.effectiveTags` → consultas de `JournalModel`: `parentOf`, `childrenOf`, `depthOf`, `dateOf` y `effectiveTagsOf` (además de `kindAt`, `yearOf`, `descendantsOf` e `isFirstLevel`).
  - `fixMalformed()` → `FixEdits.fixDayHeading`, `FixEdits.hoistMalformedEntry` y `FixEdits.makeChildOfPrevious`.
  - `findMigrationCopy()` es una extensión de `JournalModel`.
  - Las ediciones son `Edit` (lista de `LineOp`: `ReplaceStateChar`, `ReplaceLine`, `InsertLines`, `DeleteLines`), `EditApplier`, `EditOutcome` (`Ready`, `NoChange`, `Rejected` con `RejectReason`) y `HeadingFixOutcome`; las acciones están en `StateEdits`, `EntryEdits` y `FixEdits`.
  - `Tag` no existe como tipo: los tags son `String` en mayúsculas. `DaySection` no existe en esta fase. `LegacySectionLine` no se usa: `==SECCION==` es `OpaqueLine`.
- **Motivo:** el glosario pide registrar aquí cualquier nombre que cambie al implementar.

### ADR-119 — El fixture real del repositorio es una copia despersonalizada
- **Decisión:** el «fixture real» de [testing.md](testing.md) §3 (ADR-027, ADR-079) es ahora una copia despersonalizada del diario del usuario: conserva byte a byte la estructura línea por línea (los mismos headings, incluidos los mal formados, marcadores, indentación, espacios finales, tags, enlaces y énfasis) y cambia solo el contenido del texto. Sigue sin versionarse, en `core/src/test/resources/fixtures/private/` (`.gitignore`), y los tests que lo usan se omiten si no existe. El diario vivo del usuario sigue sin usarse en ningún test ([testing.md](testing.md) §6).
- **Motivo:** los tests necesitan la estructura del diario, no su contenido; así se mantiene toda la cobertura estructural (ADR-108 se cumple igual: LF, sin BOM, con salto final y UTF-8 válido) sin llevar datos personales al árbol de trabajo. Matiza ADR-027 y ADR-079, que hablan de una copia del archivo real.

### ADR-120 — Lecturas literales confirmadas de 03 §3.3 y §6
- **Decisión:** el usuario confirma el 2026-12-03 dos lecturas literales que sigue el código, sin cambiar el texto de [03](03-markdown-format.md) §3.3 ni §6:
  - Una línea `# AAAA` no reinicia la fecha de las entradas (§3.3): una entrada que está después de un heading de año y antes del primer `## DD.Mmm.Ddd` válido de ese año toma el día válido más cercano por encima, aunque sea de un año anterior. Queda fijado en el fixture `two-years.md`.
  - Toda línea anterior al primer `# AAAA` es opaca (§6), incluidas las que tienen forma de entrada: no se parsean como tarea o nota ni reciben fecha.
- **Motivo:** el spec es literal en ambos puntos y el usuario los revisó al cerrar la fase 2 de `.planning/` (plan 02-09). Quedan registradas aquí para que ninguna fase posterior las cambie sin un nuevo ADR. Precisa ADR-034 y ADR-110.

### ADR-121 — «Hacer subtarea de la anterior» deja la entrada como hija de la entrada anterior
- **Decisión:** el usuario decide el 2026-12-03, al verificar la fase 2 de `.planning/`, que la corrección «hacer subtarea de la anterior» deja la entrada mal formada como hija de la entrada anterior de su día: queda **un nivel más** que esa entrada, sea cual sea su nivel (si la anterior tiene un tab, la corregida queda con dos tabs y es su hija), y se ofrece siempre que haya una entrada anterior en su día. El mismo día confirma que la indentación nueva usa la unidad dominante del archivo también cuando la entrada anterior está escrita con la otra unidad (si la unidad dominante son 4 espacios y la anterior tiene un tab, la corregida queda con 8 espacios y es su hija).
  - **Entrada anterior (derivado de ADR-110 y ADR-112):** la tarea o nota más cercana por encima, sin cruzar un `# AAAA` ni un `## DD.Mmm.Ddd` válido, que cortan la jerarquía; las líneas opacas y los `MalformedDayHeading` no la cortan, y las demás `MalformedEntry` se saltan porque quedan fuera de la jerarquía. Si no hay ninguna, la acción no se ofrece (se mantiene de ADR-117, D-18).
  - **Unidad dominante (derivado de ADR-082):** tab o 4 espacios, según cuál usen más líneas de entradas válidas con indentación; con empate o sin ninguna, tab.
  - **Comprobación (derivado de ADR-114):** el núcleo vuelve a leer la línea corregida y comprueba que su padre es esa entrada antes de ofrecer la edición; si no lo es, la rechaza.
- **Reemplaza:** ADR-117.
- **Descartadas:** un nivel fijo para cualquier entrada anterior (ADR-117), que dejaba la línea como hermana de una entrada anterior indentada, o sin padre cuando esa entrada estaba indentada y no tenía padre.
- **Motivo:** la etiqueta de la acción y el criterio de [03](03-markdown-format.md) §7 dicen «subtarea de la anterior», y con un nivel fijo eso no se cumplía cuando la entrada anterior ya estaba indentada. Precisa ADR-083.
