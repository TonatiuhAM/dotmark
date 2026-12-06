# 06 — Acciones sobre tareas

## 1. Propósito
Permitir cambiar el estado de una tarea con gestos rápidos al estilo BuJo, editarla o borrarla, y que cada cambio quede escrito en el archivo markdown modificando solo las líneas afectadas, con posibilidad de deshacer.

## 2. Alcance
### Incluye
- **Tap en el círculo** (checkbox): alternar pendiente ↔ hecha.
- **Tap en la tarea o su texto:** abrir la **edición** de la tarea (ADR-044).
- **Swipe a la derecha:** **migrar** (y des-migrar, en toggle).
- **Swipe a la izquierda:** **cancelar** (y des-cancelar, en toggle).
- **Edición:** texto, tags, crear subtarea o subnota, y **borrar** con un botón específico (ADR-047).
- **Deshacer** tras completar, migrar o cancelar (ADR-046).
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

### 3.2 Swipe derecha: migrar ↔ pendiente (toggle)
- Sobre una pendiente: **migrar** ([03](03-markdown-format.md) §3.8.1):
  - La original y sus subtareas pendientes pasan a `[>]`.
  - Se insertan copias `[ ]` (padre + subtareas pendientes + notas hijas) bajo **mañana**, el día siguiente a hoy (ADR-041).
  - Los descendientes pendientes se migran y se copian **a cualquier profundidad**, aunque un ancestro intermedio esté hecho o cancelado; en la copia cuelgan de su ancestro copiado más cercano (ADR-119).
  - Se copian las notas de las ramas copiadas, sin modificar las originales (ADR-120).
  - Una subtarea se puede migrar por sí sola; su copia va como entrada de primer nivel bajo mañana (ADR-122).
- Sobre una migrada `[>]`: **la devuelve a pendiente** `[ ]` con el mismo gesto (ADR-045), y también a sus subtareas que se migraron con ella. Además **se borra la copia** (con sus hijos), siempre que no se haya modificado. Si la copia cambió (texto, estado o hijos), se deja como está y se avisa (ADR-087). Relación original–copia: [03](03-markdown-format.md) §3.9.1; la copia se busca en cualquier día posterior o en el mismo día después de la original (ADR-123), y solo se borra si su bloque es idéntico al que insertaría migrar (ADR-121).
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
1. Se abre la hoja de edición de vidrio con el texto y los tags.
2. El usuario puede:
   - Cambiar el texto (no puede quedar vacío) y los tags (en mayúsculas).
   - **Añadir subtarea o subnota** (solo si la tarea es de primer nivel: un nivel máximo, ADR-037).
   - **Borrar** la tarea **y sus hijos** con un botón específico. **Sin confirmación**: aparece el aviso "Deshacer" (ADR-084, ADR-088).
   - Corregir el formato, si la entrada está mal formada ([03](03-markdown-format.md) §3.9).
3. Al guardar, se reescribe la línea ([03](03-markdown-format.md) §3.11).
- **Tags propios (ADR-173):** la hoja muestra y guarda los tags propios de la entrada; los que hereda de su padre no se escriben en su línea (ADR-085).
- **Entrada mal formada (ADR-173):** la hoja solo ofrece las correcciones de [03](03-markdown-format.md) §3.9; la entrada no se edita ni se borra hasta corregirla.

### 3.5 Deshacer (ADR-046)
- Tras completar, migrar, cancelar o **borrar**, aparece un aviso breve con **"Deshacer"** (ADR-088).
- Deshacer revierte **exactamente** las líneas que escribió esa acción (incluidas las copias insertadas al migrar), usando el mismo pipeline verificado ([04](04-file-sync.md)). Si esas líneas cambiaron por fuera, el deshacer se descarta y se avisa.
- **Alcance:** "Deshacer" se ofrece solo tras completar, migrar, cancelar y borrar (incluida una nota). No se ofrece tras desmarcar, des-migrar, des-cancelar, editar, crear, convertir una nota en tarea ni corregir formato (ADR-138).
- **Pila de varios niveles:** cada acción deshacible apunta su inverso; deshacer aplica la entrada más nueva por el pipeline verificado y, si sus líneas cambiaron por fuera, la descarta con un aviso y la saca de la pila (ADR-139).
- **Aviso:** dura unos 5 s (más si accesibilidad lo pide). Al tocar "Deshacer", si quedan entradas, un aviso nuevo ofrece la siguiente. Un aviso que vence no quita su entrada de la pila (ADR-140).
- **Un aviso a la vez (ADR-172):** hay un solo aviso y gana el más nuevo. Un fallo o un «copia conservada» reemplaza un aviso de deshacer (su entrada sigue en la pila, solo desaparece el ofrecimiento) y un ofrecimiento nuevo reemplaza un mensaje; los mensajes duran lo mismo que el de deshacer. Un deshacer descartado muestra solo «No se pudo deshacer: esas líneas cambiaron por fuera.», sin banner ni «Ver qué pasó», y después, en otro aviso, el siguiente ofrecimiento. El aviso va abajo al inicio, alineado con la pila del «+» y el riel, junto a ella y no encima.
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

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| La línea cambió por fuera | Se descarta y se avisa ([04](04-file-sync.md) §3.5). |
| Swipe soltado antes del umbral | Vuelve a su sitio; no se escribe nada. |
| Swipe en una dirección no listada | No se mueve ni se escribe nada (ADR-137). |
| Plegar o desplegar con un swipe en curso | El gesto se cancela sin escribir ([14](14-foldable-layout.md) §6, ADR-163). |
| Guardar la edición con texto vacío | No se permite. |
| Añadir hija a una subtarea | No se ofrece (un nivel máximo). |
| Fallo de escritura | La UI vuelve al estado anterior y se muestra el error. |
| Tarea `UNKNOWN` | Admite todos los gestos y la edición, como una pendiente. |
| Des-migrar con la copia modificada | Solo cambia la original; la copia se queda y se avisa. |

## 7. Criterios de aceptación
- [x] El tap en el círculo alterna `[ ]` ↔ `[x]`; sobre una migrada, cancelada o `UNKNOWN` la marca como hecha.
- [x] Completar o cancelar un padre aplica el mismo estado a sus hijos pendientes.
- [x] Des-migrar borra la copia si no se modificó.
- [x] El tap en la tarea o el texto abre la edición.
- [x] El swipe a la derecha migra (original y subtareas pendientes a `[>]`, copias bajo mañana); sobre una `[>]`, la devuelve a pendiente.
- [x] El swipe a la izquierda cancela; sobre una cancelada, la devuelve a pendiente.
- [x] La edición permite cambiar el texto y los tags, añadir una hija (un nivel) y borrar con un botón específico.
- [x] "Deshacer" aparece tras completar, migrar, cancelar o borrar, y revierte exactamente lo escrito.
- [x] Borrar no pide confirmación y elimina también los hijos.
- [x] Hay feedback háptico al marcar, al pasar el umbral del swipe y al migrar.
- [x] Soltar antes del umbral no escribe nada.

## 8. Preguntas abiertas
- Ninguna por ahora.

## 9. Estado
- **Estado:** Implementado
- **Última actualización:** 2026-12-05
