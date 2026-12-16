# `.spec/` — Índice de specs de dotmark

Fuente de verdad del proyecto desde 2026-12-01. El documento original (`../dotmark-idea-spec.md`) queda solo como referencia histórica. Reglas de trabajo para agentes: [`../CLAUDE.md`](../CLAUDE.md).

## Orden recomendado de lectura
1. [00-overview.md](00-overview.md): qué es la app, objetivos, no-objetivos y criterios de éxito.
2. [glossary.md](glossary.md): vocabulario del dominio y nombres en el código.
3. [01-design.md](01-design.md): sistema de diseño.
4. [02-architecture.md](02-architecture.md): stack, capas y flujo de datos.
5. [03-markdown-format.md](03-markdown-format.md): formato del archivo, parser e inserción.
6. [04-file-sync.md](04-file-sync.md): acceso, escritura atómica, cambios externos y conflictos.
7. El spec de la sección que vayas a tocar (05–18).
8. [testing.md](testing.md), [decisions.md](decisions.md) y [roadmap.md](roadmap.md).

## Archivos
| Archivo | Contenido |
|---|---|
| [README.md](README.md) | Este índice. |
| [_template.md](_template.md) | Plantilla para specs nuevos. |
| [00-overview.md](00-overview.md) | Visión general: problema, funcionamiento, objetivos, no-objetivos y criterios de éxito. |
| [01-design.md](01-design.md) | Sistema de diseño: frosted glass, Catppuccin, tipografía, componentes, animaciones, estados y comportamiento en el plegable. |
| [02-architecture.md](02-architecture.md) | Stack, capas, módulos, flujo de datos y dependencias. |
| [03-markdown-format.md](03-markdown-format.md) | Gramática de tareas, notas, tags y headings; reglas del parser, la reescritura y la inserción. |
| [04-file-sync.md](04-file-sync.md) | Permisos, selección de archivo, lectura, escritura atómica, detección de cambios externos y conflictos. |
| [05-views.md](05-views.md) | Pantallas Pendientes (home), Terminadas, Migradas y Canceladas; desde la fase 06.1 (ADR-264, implementada el 2026-12-16), las tres últimas y Notas por días. |
| [06-task-actions.md](06-task-actions.md) | Acciones: círculo = hecha, texto = editar, swipes migrar/cancelar (toggle), borrar y deshacer. |
| [07-create-entries.md](07-create-entries.md) | Compositor (selector Tarea / Nota, tags) e hijos de un nivel; siempre con fecha de hoy. |
| [08-notes.md](08-notes.md) | Pantalla de notas: ver, editar y convertir en tarea. |
| [09-tags.md](09-tags.md) | Etiquetas `$TAG:`: parseo, agrupación y filtrado. |
| [10-migration-ritual.md](10-migration-ritual.md) | Ritual de migración BuJo: todas las pendientes anteriores, una a una, sin saltar. |
| [11-quick-entry.md](11-quick-entry.md) | Tile de Quick Settings y destino de "Compartir". |
| [12-widget.md](12-widget.md) | Widget de pantalla de inicio (Glance), redimensionable desde 2x2 (fase 6, **Implementado**, salvo un criterio). |
| [13-notifications.md](13-notifications.md) | Recordatorios de mañana, tarde y noche. |
| [14-foldable-layout.md](14-foldable-layout.md) | Layout exterior/interior, continuidad y modo zurdo; la navegación es ahora [17](17-navigation.md). |
| [15-settings.md](15-settings.md) | Pantalla de configuración. |
| [16-dex-keyboard.md](16-dex-keyboard.md) | Samsung DeX: varias ventanas, ratón, menú contextual y atajos vim/convencionales. |
| [17-navigation.md](17-navigation.md) | Navegación Liquid Glass (fase 5.1, **Implementado**; sustituye la parte del riel y del menú de pantallas de 14): cápsula de secciones con píldora, «Más», círculos de Filtros y Configuración, y la barra lateral como su forma ancha. |
| [18-morph-transitions.md](18-morph-transitions.md) | Transiciones morph (fase 5.1, **Implementado**): todo lo que se abre nace del elemento que lo abrió y vuelve a él al cerrar. |
| [testing.md](testing.md) | Estrategia de pruebas y casos críticos (parser, writer, inserción, sync). |
| [decisions.md](decisions.md) | Registro de decisiones (ADR cortos). |
| [glossary.md](glossary.md) | Términos del dominio y su nombre en el código. |
| [roadmap.md](roadmap.md) | Fases de desarrollo en orden, con enlaces a los specs. |
| [references.md](references.md) | Enlaces a documentación oficial (Kotlin, Compose, Glance, WindowManager, Haze, Catppuccin). |
| [research/glass-motion.md](research/glass-motion.md) | Investigación de vidrio y movimiento (fase 0): Liquid Glass, Haze frente a nativo medido en el Z Fold 8, springs y hápticos; origen de los tokens de [01](01-design.md) (ADR-103 a ADR-107). |

## Estados de un spec
- **Borrador**: escrito, pendiente de aprobación del usuario.
- **Aprobado**: el usuario lo aprobó; se puede implementar.
- **Implementado**: código hecho y criterios de aceptación cumplidos.

Todos los specs están en **Aprobado** (2026-12-01, ADR-102).

[17-navigation.md](17-navigation.md) está en **Implementado** (2026-12-12, fase 5.1; aprobado el 2026-12-08), con sus ADR-222 a ADR-229, ADR-247, ADR-249 y ADR-250; sustituye el riel, el menú de pantallas y la parte del riel de [14-foldable-layout.md](14-foldable-layout.md) §3.3 y §3.6.

[18-morph-transitions.md](18-morph-transitions.md) está en **Implementado** (2026-12-12, fase 5.1), con sus ADR-235 a ADR-238, ADR-244 y ADR-256.

[12-widget.md](12-widget.md) está en **Implementado** (2026-12-14, fase 6 de la planificación; aprobado el 2026-12-13), con sus ADR-258 a ADR-262. Los tags de las tareas no se vieron en el Fold: el usuario los dio por buenos con las pruebas de JVM (ADR-262).

**Cambios de la fase 06.1** (aprobados el 2026-12-15 en ADR-264; sus nombres de código y lo visto en el Fold, en ADR-265): cambios de la fase 06.1 (ADR-264), implementados el 2026-12-16, en [05](05-views.md) (Pendientes sin originales `[>]` y con solo las notas de hoy; Notas, Terminadas, Migradas y Canceladas por días), [08](08-notes.md), [09](09-tags.md) (filtro por día), [12](12-widget.md), [14](14-foldable-layout.md), [15](15-settings.md) («Mostrar las notas de hoy en Pendientes»), [17](17-navigation.md), [18](18-morph-transitions.md), [01](01-design.md), [00](00-overview.md), [03](03-markdown-format.md), [06](06-task-actions.md), [glosario](glossary.md) y [testing](testing.md). Los specs que no se tocan siguen en el estado de arriba. Quedan sin marcar, por falta de prueba, el criterio de [05](05-views.md) §7 sobre el día y un tag en las cinco listas, el criterio 17 de [18](18-morph-transitions.md) §7 (el calendario del filtro en línea) y el de [01](01-design.md) §11 sobre los 48 dp del calendario del filtro.

El **rediseño de la configuración en tarjetas de vidrio** (2026-12-11, fase 5.1) está implementado según [15](15-settings.md) §4.1, con ADR-245 y ADR-246, y el usuario lo vio en el Fold ese día (ADR-249).

El **rediseño del panel de crear y editar** (2026-12-09, fase 5.1) está construido según [06](06-task-actions.md) §3.4 y [01](01-design.md) §7.2, con sus ADR-239 a ADR-243 aprobadas (los valores visuales de ADR-242, en la revisión del Fold del 2026-12-09).

## Preguntas al usuario
- [`../PREGUNTAS.md`](../PREGUNTAS.md): primera ronda, **respondida e integrada** en los specs (decisiones ADR-029 a ADR-080).
- [`../PREGUNTAS-2.md`](../PREGUNTAS-2.md): segunda ronda, **respondida e integrada** (ADR-081 a ADR-101).

## Pendiente de crear
- Nada pendiente por ahora.
