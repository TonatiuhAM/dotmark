# 00 — Visión general de dotmark

## 1. Propósito
dotmark es una app Android nativa que lee un archivo markdown elegido por el usuario (su bullet journal, sincronizado con Syncthing y editado también en el PC con nvim), extrae las líneas de tipo tarea y nota y las muestra como una lista bonita al estilo Reminders de iPhone o Todoist. Desde la app se pueden ver, crear, editar, borrar y cambiar de estado las entradas, y **todos los cambios se reflejan en el mismo archivo markdown** con el formato correcto.

### Problema que resuelve
- El bullet journal vive en un `.md` que se edita en el PC con nvim. En el móvil, ver y marcar tareas en un markdown crudo es incómodo.
- Las apps de tareas convencionales tienen su propio almacenamiento. dotmark usa **el archivo como única fuente de verdad**: sin base de datos, backend ni cuentas.

## 2. Alcance
### Incluye
- Leer un archivo `.md` (uno activo a la vez, con lista de **recientes** para alternar).
- Pantallas: Pendientes (home), Terminadas, Migradas, Canceladas, Notas y el ritual de migración, accesibles desde un menú de pantallas.
- Estados BuJo: pendiente `[ ]`, hecha `[x]`, migrada `[>]` y cancelada `[-]` (también `[/]`). Los demás caracteres se muestran con un icono genérico y admiten las mismas acciones.
- **Migrar** copia la tarea (y sus subtareas pendientes y notas hijas) a **mañana**.
- Crear tareas y notas (siempre en hoy), con **hijos** de un nivel; editar, borrar y deshacer.
- Tags `$TAG:` (varios por línea, en mayúsculas) con filtro booleano y modo agrupar.
- Detección y **corrección** de formato incorrecto (indentación, headings de fecha).
- Ritual de migración diario (sugerido con notificación).
- Entradas rápidas: tile de Quick Settings, "Compartir" y widget redimensionable (mínimo 2x2).
- Notificaciones a las 9:00, 14:00 y 19:00 (configurables).
- UI frosted glass con Catppuccin Mocha (claro, oscuro o automático), hápticos, diseñada para el Galaxy Z Fold: pantalla exterior e interior, riel en la zona del pulgar y modo zurdo.
- Soporte completo para Samsung DeX: varias ventanas, ratón y atajos vim y convencionales.

### No incluye (no-objetivos)
- iOS, web o escritorio: **solo Android** (mínimo Android 12).
- Backend, cuentas o sincronización propia.
- Fechas o metadatos en la línea (`📅 …`).
- **Agendar** tareas (fuera de alcance por ahora).
- Recordatorios por tarea.
- Crear entradas en fechas distintas de hoy.
- Modo tabletop.
- `==SECCION==` como agrupador.
- Relación con mdroid.
- Vista combinada de varios archivos.
- Vigilar el archivo con la app cerrada (el widget se actualiza al abrir la app).

## 3. Comportamiento general
1. **Primer uso:** acceso total al almacenamiento y elegir el `.md` ([04](04-file-sync.md)).
2. **Lectura:** parseo por líneas: años, días, tareas, notas, jerarquía y tags; detección de formato incorrecto ([03](03-markdown-format.md)).
3. **Home (Pendientes):** todas las pendientes de todos los días (más nuevas arriba, con su fecha en pequeño; una tarea migrada se ve una sola vez, como su copia pendiente), las notas de hoy en su bloque «Notas de hoy» y, al final, las terminadas recientes; Notas, Terminadas, Migradas y Canceladas se leen por días, y cualquier lista se puede recortar por día y por tag a la vez ([05](05-views.md), [09](09-tags.md); ADR-264, cambios de la fase 06.1, en Borrador hasta que el usuario los apruebe).
4. **Acciones:** círculo = hecha; texto = editar; swipe a la derecha = migrar; swipe a la izquierda = cancelar; deshacer ([06](06-task-actions.md)).
5. **Escritura:** solo las líneas afectadas; atómica; con política de conflictos ([04](04-file-sync.md)).
6. **Cambios externos:** con la app abierta, `FileObserver`; al abrirla, recarga (también del widget).
7. **Plegable:** exterior con riel y menú de pantallas; interior con dos paneles; continuidad al plegar ([14](14-foldable-layout.md)).

## 4. Objetivos
- **Integridad absoluta del archivo:** nunca se altera nada fuera de las líneas de la acción, y nada se corrige sin que el usuario lo pida.
- **Compatibilidad con nvim** y el formato BuJo del usuario.
- **Captura rápida** desde la app, el widget, el tile y "Compartir".
- **Ergonomía en el plegable** (pulgar, zurdos) y en DeX (teclado).
- **Estética cuidada:** frosted glass, springs y hápticos.

## 5. Criterios de éxito
- [ ] Ida y vuelta **idéntica byte a byte** con el fixture del usuario.
- [ ] Toda acción modifica exactamente las líneas esperadas (tests con diff).
- [ ] Una edición en nvim sincronizada aparece en la app al abrirla (o al momento, si está abierta).
- [ ] No se generan `.sync-conflict` atribuibles a la app; si aparecen, la app avisa.
- [ ] Crear desde el widget, el tile o "Compartir" inserta bajo hoy con el formato correcto.
- [x] Al abrir o cerrar el Z Fold se conservan la pantalla, el scroll y la selección. (UAT de la fase 5, 2026-12-08)
- [x] Las acciones principales de la pantalla exterior están al alcance del pulgar (derecho o izquierdo). (UAT de la fase 5, 2026-12-08)

## 6. Datos y dependencias
Todos los specs dependen de este. Orden de construcción: [roadmap.md](roadmap.md). Decisiones: [decisions.md](decisions.md).

## 7. Preguntas abiertas
- Ninguna por ahora. Las dos rondas de preguntas (`../PREGUNTAS.md` y `../PREGUNTAS-2.md`) están integradas.

## 8. Estado
- **Estado:** Aprobado; los cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe
- **Última actualización:** 2026-12-15
