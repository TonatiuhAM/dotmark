# 15 — Configuración

## 1. Propósito
Reunir las opciones de la app, accesibles desde el círculo de Configuración o, con dos paneles, desde el engrane de la barra lateral ([17](17-navigation.md)).

## 2. Alcance
### Incluye (ADR-074) [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
| Opción | Valores | Spec relacionado |
|---|---|---|
| **Archivo activo** y **recientes** | Ruta actual, cambiar, lista de recientes | [04](04-file-sync.md) |
| **Modo zurdo** | Sí / No | [14](14-foldable-layout.md) |
| **Tema** | Claro / Oscuro / Automático (sistema); **por defecto, Automático** | [01](01-design.md) |
| **Color de acento** | Acentos de Catppuccin Mocha (por defecto, Mauve) | [01](01-design.md) |
| **Notificaciones** | Activar o desactivar cada una y elegir su hora (por defecto 9:00, 14:00 y 19:00) | [13](13-notifications.md) |
| **Mostrar las notas de hoy en Pendientes** | Sí / No (activa o desactiva el bloque «Notas de hoy» de Pendientes; no afecta a las demás listas; por defecto, Sí) | [05](05-views.md) |
| **Terminadas recientes en el home** | Número de **0 a 20** (por defecto, 5); **0 oculta** el bloque y el botón | [05](05-views.md) |
| **Permiso de almacenamiento** | Estado y acceso para concederlo | [04](04-file-sync.md) |

### No incluye
- Cuentas, sincronización o backups (ADR-006).
- Opciones que no estén en esta tabla.

## 3. Comportamiento detallado y flujos de usuario [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
### Flujo: cambiar de archivo
1. Configuración → "Archivo".
2. Se ven la ruta activa y la lista de recientes.
3. Se toca un reciente, o "Elegir otro" abre el selector de `.md`.
4. La app lee y vigila el archivo nuevo; el anterior deja de vigilarse; el widget se actualiza.
5. Volver a elegir la ruta del archivo activo solo lo vuelve a leer si no estaba cargado; la comparación de rutas es exacta ([04](04-file-sync.md) §3.2, ADR-157).
6. Cada reciente muestra el nombre del archivo en una línea, con elipsis en el medio solo si es muy largo; si dos recientes se llaman igual, cada uno muestra además su carpeta, y TalkBack y «Quitar» nombran la ruta completa (ADR-209). La línea «Archivo activo» conserva la ruta completa. El archivo activo figura también el primero de los recientes y tocarlo no hace nada (ADR-176).

### Flujo: otras opciones
- Cada cambio se aplica **al momento** (tema, acento, zurdo, número de terminadas, mostrar las notas de hoy) y se guarda en las preferencias locales.
- Al cambiar la hora o la activación de una notificación, se reprograma ([13](13-notifications.md)).
- Hasta que el almacén de preferencias emite su primer valor se usan los valores por defecto de la tabla: durante un fotograma el home puede mostrar 5 terminadas y las notas de hoy activadas, y la app puede verse en Automático y Mauve, aunque lo guardado sea otra cosa; no se espera al valor guardado (ADR-171, ADR-176).

## 4. UI e interacción [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
- Pantalla de vidrio con los componentes de [01-design.md](01-design.md).
- En la pantalla interior se abre en el panel derecho ([14](14-foldable-layout.md)).
- Se vuelve con el atrás del sistema, o con la flecha atrás de la barra superior, que hace lo mismo (§4.1, ADR-245, que sustituye esa parte de ADR-176); no hay texto «Cerrar».
- «Modo zurdo» y «Mostrar las notas de hoy en Pendientes» son una fila con interruptor cuya etiqueta es el nombre de la sección; las secciones con varios controles llevan un subtítulo.
- Nombres hablados (ADR-180, que sustituye aquí a ADR-176): los botones del selector de terminadas recientes se leen «Reducir terminadas recientes» y «Aumentar terminadas recientes»; los muestrarios del acento se leen con su nombre de Catppuccin en inglés (01 §4.1); el botón de hora de cada notificación se lee «{rótulo del tipo} {hora}», por ejemplo «Revisión de la noche 19:00».
- La configuración se muestra en cualquier estado del repositorio, también con el archivo ausente o sin permiso, para poder reemplazarlo desde ella (ADR-176).

### 4.1 Rediseño en tarjetas de vidrio (Implementado, 2026-12-11, fase 5.1, ADR-245; visto por el usuario en el Fold el 2026-12-11, ADR-249)
Pedido por el usuario el 2026-12-11 para esta fase, con una imagen de cómo se ve hoy y un mockup de referencia, que se respeta lo más fielmente posible en layout, agrupación, jerarquía y estilo (el mockup no se guarda en el repositorio: muestra rutas del usuario). **Es solo presentación:** no cambia cómo se guarda ninguna opción, ni los permisos, ni cómo se programan las notificaciones, salvo lo que se dice aquí: la lista de archivos tocable, los estados del permiso de almacenamiento y los límites del selector de terminadas.

- **Principio:** la configuración se organiza en tarjetas de vidrio que agrupan opciones relacionadas, con un encabezado de icono y título donde el mockup lo tiene (Archivo activo, Color de acento, Notificaciones y Permiso de almacenamiento); en las de Preferencias de uso y Listas cada fila lleva su icono y la tarjeta no tiene encabezado, como en el mockup. Todos los controles (interruptores, selector segmentado, selector numérico, botones) son del mismo vidrio que el resto de la app: nada de texto plano que parezca tocable, ni controles con el estilo Material por defecto.
- **Barra superior:** flecha atrás y título «Configuración» grande; la flecha se lee «Atrás» y hace lo mismo que el atrás del sistema (sustituye esa parte de ADR-176). Se sigue abriendo con el morph desde el engrane y cerrando hacia él, también con el atrás predictivo ([18](18-morph-transitions.md)).
- **Fondo:** degradado oscuro sutil, de azul marino a violeta muy tenue, para que se note el vidrio de las tarjetas; no es un fondo plano. En tema claro, un degradado de Latte igual de sutil, de azul claro a lavanda.
- **Tarjeta 1 · Archivo activo** (icono de carpeta):
  - Bajo el título, la ruta completa en texto secundario atenuado.
  - Debajo, los recientes, cada uno en su propia píldora de vidrio (un nivel más oscura que la tarjeta, borde fino, esquinas redondeadas), con un botón de opción a la izquierda y el nombre a la derecha (con la carpeta si dos se llaman igual, ADR-209).
  - El activo tiene la opción rellena con una marca, un borde de unos 2 dp del color de acento con un brillo exterior suave del mismo color y un tinte muy ligero de acento.
  - Los demás tienen la opción vacía, un borde fino neutro y no brillan.
  - Al tocar otro, ese pasa a ser el activo: el resaltado se desliza de una fila a otra con spring, como la píldora de las secciones, y la ruta de arriba cambia.
  - «Elegir otro» es un botón píldora con icono de carpeta que abre el selector del sistema; el elegido se añade a la lista y queda activo (§3, como hoy).
  - Un reciente no disponible es una píldora atenuada, sin botón de opción y sin poder elegirse, con un botón pequeño de quitar a la derecha que hace lo que hoy «Quitar» y se lee «Quitar {ruta}» (ADR-209).
- **Tarjeta 2 · Preferencias de uso:**
  - «Modo zurdo» (icono de mano) con interruptor; al cambiarlo, los controles flotantes pasan de lado sin animación, como hoy: desde la configuración no se ven (ADR-249).
  - Divisor fino.
  - «Tema» (rótulo sin icono, como en el mockup): selector segmentado de vidrio Claro / Oscuro / Automático, con la misma píldora deslizante de las secciones (`LiquidPill`, [17](17-navigation.md)), con spring.
- **Tarjeta 3 · Color de acento** (icono de paleta): los 14 círculos de los acentos (01 §4.1), en filas de hasta 8 que se ajustan al ancho. El elegido lleva un anillo exterior con un brillo de su color y un pequeño reflejo de cristal. El cambio se aplica en vivo en toda la app, como hoy, con una transición de color suave.
- **Tarjeta 4 · Notificaciones** (icono de campana):
  - Una fila por tipo, con un punto delante como en el mockup («Ritual de migración», «Revisión de la tarde», «Revisión de la noche»), con una píldora con la hora y un interruptor.
  - Tocar la hora abre el selector de hora que nace de la píldora (morph, como hoy desde su botón). Con el interruptor apagado, la píldora se ve atenuada.
  - Con las notificaciones desactivadas en el sistema, la tarjeta muestra un aviso ámbar translúcido con icono de advertencia, «Las notificaciones están desactivadas en el sistema» y un botón píldora «Conceder» que pide el permiso. Con el permiso concedido no aparece.
- **Tarjeta 5 · Listas** [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]:
  - «Mostrar las notas de hoy en Pendientes» (icono de nota) con interruptor; el texto puede ocupar dos líneas y no se corta (D-11, ADR-264).
  - Divisor fino.
  - «Terminadas recientes en el home» con un selector numérico de vidrio: botón circular «−», el número y botón circular «+», de 0 a 20 como hoy. En cada límite su botón se ve desactivado; el número cambia con una animación corta.
- **Tarjeta 6 · Permiso de almacenamiento** (icono de disco): un chip de estado a la izquierda, «Concedido» en verde con marca o «No concedido» en ámbar con advertencia, y a la derecha «Conceder acceso» si no está concedido o «Administrar» si lo está; los dos abren la misma pantalla del sistema que hoy (sustituye esa parte de ADR-176).
- **Componentes** (reutilizables):
  - Tarjeta de vidrio: esquinas de unos 24 dp, borde fino con brillo arriba, desenfoque, relleno interior de unos 16 dp, 12 dp entre tarjetas.
  - Interruptor de vidrio: carril translúcido y una esfera clara con brillo que se desliza con spring; encendido, el carril es del color de acento.
  - Botón píldora secundario: vidrio tonal con borde fino.
  - Píldora de valor, selector numérico y chip de estado, del mismo material.
  - Los estados de cada control se distinguen con buen contraste.
- **Pantalla interior:** las tarjetas no se estiran a todo el ancho: una columna de 600 dp como máximo, centrada (el panel derecho mide unos 470 dp en vertical y 620 dp en horizontal: dos columnas quedarían estrechas).

## 5. Datos y dependencias
- Preferencias locales (nunca en el `.md`).
- [04](04-file-sync.md), [14](14-foldable-layout.md), [13](13-notifications.md), [05](05-views.md), [01](01-design.md) y [12](12-widget.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Se elige un archivo que no es `.md` | No se permite. Un archivo llamado exactamente `.md` sí se acepta (ADR-156). El aviso del rechazo se borra solo tras el tiempo de los avisos; salir y volver a entrar a la configuración dentro de ese tiempo lo vuelve a mostrar (ADR-176). |
| Archivo sin tareas | Válido; estados vacíos. |
| Un reciente ya no existe | Se marca como no disponible (atenuado y sin poder pulsarse, sin texto «No disponible») y se puede quitar con «Quitar» (ADR-176). |
| Se cancela el selector | Se mantiene el archivo actual. |
| Número de terminadas = 0 | No se muestra el bloque de terminadas ni el botón "ver todas" en el home. |
| Permiso de notificaciones denegado | Se indica y se ofrece concederlo. El interruptor se queda activado en lo guardado. En Android 13 y posteriores la línea de bloqueo también aparece antes de la primera petición, porque sigue a `areNotificationsEnabled()` (ADR-176). |
| Permiso de almacenamiento | «Conceder acceso» sin el permiso y «Administrar» con él; los dos abren la misma pantalla del sistema (§4.1, ADR-245, que sustituye esa parte de ADR-176). |
| El teléfono no tiene la pantalla de «todos los archivos» por aplicación | No se abre nada y no hay alternativa (ADR-176). |

## 7. Criterios de aceptación [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
- [x] Se accede desde el círculo de Configuración o el engrane ([17](17-navigation.md); antes, el riel).
- [ ] Están todas las opciones de la tabla, con sus valores por defecto; la opción de notas se llama «Mostrar las notas de hoy en Pendientes» y solo activa o desactiva el bloque «Notas de hoy» de Pendientes; su valor guardado y su valor por defecto no cambian (D-08, D-11; fase 06.1).
- [x] Los cambios se aplican al momento y persisten entre sesiones.
- [ ] Los cambios de notificaciones las reprograman.
- [x] Los recientes muestran el nombre del archivo y, si dos se llaman igual, también su carpeta (ADR-209).
- [x] Rediseño (§4.1): las seis tarjetas de vidrio en el orden del mockup, con sus controles de vidrio, sin controles Material por defecto (SettingsRedesignTest.theSixCardsComeInTheOrderOfTheMockupAndEachHoldsItsOptions; la pantalla ya no usa `Switch` ni `SegmentedButton` de Material).
- [x] La flecha atrás cierra con el mismo morph hacia el engrane que el atrás del sistema (MorphFullScreenTest.theBackArrowTakesTheSettingsBackIntoTheirCircleAsBackDoes y onTwoPanesTheBackArrowTakesTheSettingsBackIntoTheGearAsBackDoes; SettingsRedesignTest.theBackArrowIsReadAtrasAndDoesWhatTheBackOfTheSystemDoes).
- [x] Al elegir otro reciente, el resaltado se desliza con spring y la ruta completa cambia. (Probado que el resaltado y la ruta siguen al archivo activo: SettingsRedesignTest.theActiveRecentIsTheSelectedOneAndTheHighlightFollowsTheActiveFile. El deslizamiento lo vio el usuario en el Fold el 2026-12-13: «Se desliza bien».)
- [x] El tema usa la píldora deslizante de las secciones (SettingsRedesignTest.theThemePillGoesToTheChosenThemeAndFollowsItsChange).
- [x] El acento elegido tiene anillo y brillo, y el cambio se ve en vivo con transición suave (SettingsRedesignTest.aNewAccentIsSeenWithASoftChangeOfColour; el anillo y el brillo, en capturas de Robolectric con gráficos nativos).
- [x] La hora con el interruptor apagado se ve atenuada; el selector de hora nace de su píldora (SettingsRedesignTest.theTimeOfANotificationThatIsOffLooksDimmed; MorphMatrixTest.itComesOutOfItsOriginAndGoesBackToIt, fila 12).
- [x] El aviso ámbar aparece solo con las notificaciones desactivadas en el sistema (SettingsRedesignTest.theAmberNoticeIsInTheNotificationsCardOnlyWhileTheyAreOffInTheSystem).
- [x] En el selector numérico, el botón del límite (0 o 20) se ve desactivado y el número cambia con una animación corta (SettingsRedesignTest.eachEndDisablesItsButtonAndTheNumberChangesWithAShortAnimation).
- [x] El permiso de almacenamiento muestra su chip y «Conceder acceso» o «Administrar» según el estado (SettingsRedesignTest.theStorageCardShowsItsChipAndConcederAccesoOrAdministrarByTheState; SettingsScreenTest.theStoragePermissionIsReadAgainOnResumeAndConcederAccesoOrAdministrarOpensTheAllFilesScreen).
- [x] Con dos paneles, una sola columna de 600 dp como máximo, centrada (SettingsRedesignTest.onAWideWindowTheCardsAreOneColumnOfAtMost600DpInTheMiddle).
- [x] Ninguna opción cambia cómo se guarda, ni los permisos, ni la programación de notificaciones (SettingsScreenTest y SettingsViewModelTest, sin tocar sus aserciones de guardado, permisos y programación).

## 8. Preguntas abiertas
- Ninguna por ahora.

### Resueltas
- Rediseño de §4.1 (2026-12-11, ADR-245): el usuario mandó el mockup y respondió «2.Si pongas , 3.Me gusta tu propuesta , 4.Tu propuesta esta bien , 5.Tu propuesta , 6.Me parece bien»: flecha atrás; recientes no disponibles atenuados con botón de quitar; degradado claro de Latte; «Administrar» con el permiso concedido; una columna de 600 dp como máximo.

## 9. Estado
- **Estado:** Implementado, salvo un criterio de §7: «Los cambios de notificaciones las reprograman», que llega con las notificaciones (fase 6 del [roadmap](roadmap.md); Phase 7 de la planificación) (ADR-257). El deslizamiento del resaltado del archivo reciente se vio en el Fold el 2026-12-13. (El rediseño de §4.1 se aprobó e implementó el 2026-12-11 y se vio en el Fold ese día, ADR-249.) Los cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe: la opción de notas se llama «Mostrar las notas de hoy en Pendientes» y solo gobierna las notas de hoy en Pendientes.
- **Última actualización:** 2026-12-15
