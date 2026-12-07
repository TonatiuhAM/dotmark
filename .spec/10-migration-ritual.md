# 10 — Ritual de migración (BuJo)

## 1. Propósito
Reproducir el ritual de migración del bullet journal: revisar una por una todas las tareas pendientes de días anteriores y decidir qué hacer con cada una.

## 2. Alcance
### Incluye
- Pantalla que recorre **todas** las pendientes anteriores a hoy, **de la más reciente a la más antigua** (ADR-059).
- Acciones por tarea: **migrar**, **cancelar** y **marcar como hecha** (agendar está fuera de alcance, ADR-029; ADR-093).
- **No se puede saltar** una tarea: hay que decidir cada una (ADR-059).
- Sugerencia diaria con la notificación de las 9:00 ([13](13-notifications.md)); el ritual no es obligatorio para usar la app (ADR-020).
- La app **recuerda** si el ritual ya se completó hoy.
- Entrada desde el menú de pantallas ([14](14-foldable-layout.md)).

### No incluye
- Lógica de las acciones: [06](06-task-actions.md) y [03](03-markdown-format.md).
- Programación de notificaciones: [13](13-notifications.md).

## 3. Comportamiento detallado y flujos de usuario
### Flujo: ritual
1. El usuario entra (desde la notificación o desde el menú de pantallas).
2. Se arma la cola: tareas `[ ]` de **primer nivel** con fecha **anterior a hoy**, ordenadas de la más reciente a la más antigua. También entran las tareas `UNKNOWN` de primer nivel con fecha anterior a hoy (ADR-152). Las subtareas viajan con su padre al migrar ([03](03-markdown-format.md) §3.8.1).
3. Se muestra la primera en una `MigrationCard` (texto, tags, fecha, subtareas). La tarjeta muestra todas las entradas hijas de la tarea, cada una con el estilo de su propio estado y solo de lectura (ADR-150). Son las hijas directas; las nietas viajan con su padre al migrar pero no se muestran en la tarjeta (ADR-159).
4. El usuario elige:
   - **Migrar** (botón o swipe a la derecha): original y subtareas pendientes a `[>]`, copia bajo mañana ([06](06-task-actions.md) §3.2).
   - **Cancelar** (botón o swipe a la izquierda): `[ ]` → `[-]`.
   - **Hecha** (botón o tap en el círculo): `[ ]` → `[x]`.
5. Pasa a la siguiente con animación. **No hay botón "saltar".** Tras migrar, cancelar y marcar como hecha aparece el aviso "Deshacer" ([06](06-task-actions.md) §3.5); deshacer devuelve la tarea a la cola, porque la cola se vuelve a proyectar desde el archivo (ADR-149).
6. El usuario puede **salir** en cualquier momento: lo decidido se queda escrito y el resto sigue pendiente. La próxima vez, la cola se arma de nuevo (ADR-093).
7. Al terminar la cola, mensaje de cierre; se guarda la fecha del ritual completado en las preferencias locales y se vuelve a Pendientes.

- **Cierre y avisos (ADR-175):** el mensaje «Ritual completado» reemplaza al aviso vigente, así que la última decisión de un ritual completado no se puede deshacer desde la UI (su entrada queda en la pila, pero nada la ofrece); los avisos de las decisiones anteriores sí salen durante el ritual (ADR-149). Un aviso que sigue visible cuando se sale con «Salir» o atrás se queda en Pendientes hasta su fin normal.

### Recordar el ritual
- Se guarda la **fecha del último ritual completado** (preferencia local, no en el `.md`).
- Se usa para mostrar una marca **"✓ hecho hoy"** junto a la entrada del ritual en el menú de pantallas (y en el panel izquierdo de la pantalla interior) (ADR-093). Las notificaciones se envían igual ([13](13-notifications.md)). La marca se reevalúa cada vez que se abre el menú o cambia la fecha guardada: un cambio de día con el menú abierto no la cambia hasta la siguiente apertura (ADR-175).

## 4. UI e interacción
- `MigrationCard` y transición entre tarjetas ([01-design.md](01-design.md) §7–§8), con hápticos.
- Botones migrar y cancelar en la zona del pulgar (izquierda en modo zurdo).
- Estado vacío: "no hay pendientes anteriores".
- **Detalles de la pantalla (ADR-175):**
  - Los botones van, de izquierda a derecha, Hecha, Cancelar, Migrar (Migrar y Cancelar contiguos en el extremo final).
  - En modo zurdo los botones van abajo al inicio, de izquierda a derecha, Migrar, Cancelar, Hecha (Migrar queda más cerca del pulgar izquierdo), y «Salir» pasa arriba al final, en ambas pantallas (ADR-190).
  - El círculo reproduce solo `haptic.ritualDecision` (el háptico de marcar se silencia en la tarjeta) y los botones también; un swipe reproduce además los hápticos del swipe de la fila (umbral y, en migrar, `haptic.migrate`).
  - Las hijas de la tarjeta muestran solo la marca de estado y el texto, tachado y atenuado si son hechas o canceladas, sin chips de tags ni fechas; las notas y las hijas mal formadas se muestran como texto plano.
  - El banner de descarte va bajo «Salir», arriba, y el aviso abajo al inicio, sobre los botones.
  - Mientras se carga el archivo solo se muestra «Salir», sin tarjeta ni indicador.
  - Si el ritual no está compuesto justo cuando llega el resultado de una decisión (p. ej. un cambio de configuración a mitad de una escritura), ese resultado no se muestra como aviso ni banner; la escritura y la cola no cambian.

## 5. Datos y dependencias
- Modelo de [03](03-markdown-format.md). Acciones: [06](06-task-actions.md). Escritura: [04](04-file-sync.md). Notificación: [13](13-notifications.md). Navegación: [14](14-foldable-layout.md).

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| No hay pendientes anteriores | Estado vacío; se considera completado. |
| El archivo cambia durante el ritual | Se recarga; las tareas ya resueltas por fuera salen de la cola. |
| Conflicto al escribir una decisión | Se avisa y esa tarea se vuelve a mostrar con su estado actual. |
| El usuario sale o cierra la app a medias | Lo decidido se queda; el ritual no cuenta como hecho; la próxima vez solo aparecen las que siguen pendientes. |

## 7. Criterios de aceptación
- [x] La cola contiene todas las `[ ]` y las `UNKNOWN` de primer nivel anteriores a hoy, de la más reciente a la más antigua.
- [x] Cada tarjeta permite migrar, cancelar y marcar como hecha; no hay opción de saltar.
- [x] Se puede salir a medias sin perder lo decidido.
- [x] El menú muestra "✓ hecho hoy" cuando el ritual se completó hoy.
- [x] Cada decisión se escribe al momento con el pipeline verificado.
- [x] Se recuerda la fecha del último ritual completado.
- [ ] La notificación de las 9:00 abre el ritual.
- [x] Se accede al ritual desde el menú de pantallas.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-07
