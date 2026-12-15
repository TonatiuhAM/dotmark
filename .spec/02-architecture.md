# 02 — Arquitectura

## 1. Propósito
Define el stack, las capas, los módulos y el flujo de datos de dotmark, con un principio rector: **el archivo markdown es la única fuente de verdad** y toda escritura pasa por un único pipeline que preserva el archivo byte a byte.

## 2. Alcance
### Incluye
- Stack y versiones mínimas.
- Capas y responsabilidades.
- Módulos Gradle y paquetes.
- Inyección de dependencias.
- Abstracción del blur.
- Flujo de datos de lectura, escritura, cambios externos y deshacer.

### No incluye
- Reglas del formato: [03](03-markdown-format.md). E/S: [04](04-file-sync.md).

## 3. Stack
| Pieza | Elección | Origen |
|---|---|---|
| Lenguaje | Kotlin | ADR-001 |
| UI | Jetpack Compose | ADR-001 |
| Widgets | Jetpack Glance | ADR-002 |
| Plegable | Jetpack WindowManager (`WindowSizeClass`) | ADR-003 |
| Blur | `GlassBackend` con implementaciones **Haze** y **nativa** (intercambiables) | ADR-076 |
| minSdk | 31 (Android 12) | ADR-004 |
| Plataforma | Solo Android; Galaxy Z Fold y Samsung DeX | ADR-005, ADR-026 |
| Backend | Ninguno | ADR-006 |
| Inyección de dependencias | **Manual** (un `AppContainer`) | ADR-078 |
| Notificaciones | `AlarmManager` (o equivalente) más `BOOT_COMPLETED` | [13](13-notifications.md) |
| Preferencias | Almacén local de preferencias (p. ej. DataStore) | [15](15-settings.md) |
| Repositorio | GitHub, **público** | ADR-027, ADR-079 |

## 4. Capas
```
┌─────────────────────────────────────────────────────────────┐
│ Entradas: App (Compose) · Widget (Glance) · QS Tile · Share │
│           · Notificaciones · Atajos de teclado              │
├─────────────────────────────────────────────────────────────┤
│ Estado / presentación: ViewModels, filtro booleano de tags, │
│ selección (sobrevive al plegar/desplegar), pila de deshacer │
├─────────────────────────────────────────────────────────────┤
│ Casos de uso: toggleDone, migrate/unmigrate, cancel/        │
│ uncancel, editEntry, deleteEntry, createEntry, createChild, │
│ convertNoteToTask, fixMalformed, undo                       │
├─────────────────────────────────────────────────────────────┤
│ Repositorio del archivo: lectura, huella, escritura atómica │
│ serializada, política de conflictos, FileObserver (app      │
│ abierta), recarga en resume, recientes, .sync-conflict      │
├─────────────────────────────────────────────────────────────┤
│ Núcleo puro `core` (Kotlin/JVM, sin Android): parser,       │
│ modelo de líneas, ediciones, inserción, fechas en español   │
└─────────────────────────────────────────────────────────────┘
```

Reglas:
- **El núcleo es puro** (sin dependencias de Android) y se testea con JUnit y fixtures.
- **Un único repositorio** por proceso es dueño del archivo activo. La app (todas sus ventanas), el widget, el tile, "Compartir" y las notificaciones escriben **solo** a través de él.
- **Sin base de datos de tareas.** Solo se persisten preferencias (archivo activo, recientes, ajustes y fecha del último ritual).
- Las ediciones son operaciones sobre líneas (`ReplaceStateChar`, `ReplaceLine`, `InsertLines`, `DeleteLines`), nunca "reescribir el modelo".
- **Deshacer** = aplicar la edición inversa registrada, que pasa por la misma verificación. La pila de deshacer es de varios niveles y aplica primero la entrada más nueva (ADR-139); vive en la capa de ViewModels, sobrevive a plegar, a cambiar de pantalla y a los cambios de configuración, y se vacía al cambiar de archivo activo o al morir el proceso (ADR-141).
- **Sin servicio en segundo plano** para vigilar el archivo (ADR-062).

## 5. Estructura de módulos (ADR-077)
Dos módulos Gradle:
```
core/                    Módulo Kotlin/JVM puro: parser, modelo, ediciones, inserción, fechas (03)
  src/test/              Tests JVM
  src/test/resources/fixtures/   Fixtures sintéticos (versionados)
                                 + fixture real (NO versionado, en .gitignore; ADR-079)
app/                     Aplicación Android
  data/                  Repositorio del archivo, escritura atómica, observer, recientes (04)
  domain/                Casos de uso
  ui/theme/              Tokens de 01-design, GlassBackend (Haze / nativo)
  ui/pending/ done/ migrated/ cancelled/ notes/ migration/ settings/
  ui/layout/             Exterior/interior, ActionRail, ScreensMenu (14)
  ui/input/              Atajos de teclado y ratón (16)
  widget/                Widget Glance (12)
  quickentry/            TileService y "Compartir" (11)
  notifications/         Recordatorios (13)
  di/                    AppContainer (inyección manual)
```
Motivo: lo crítico (parser y writer) queda aislado y testeable sin emulador. El resto en un solo módulo Android, sin complejidad innecesaria.

## 6. Flujo de datos
### 6.1 Lectura
Archivo (bytes) → repositorio (huella; parseo fuera del hilo principal) → `core.parse()` → `JournalModel` → `StateFlow` → ViewModels (pantalla, filtro) → UI y widget.

### 6.2 Escritura
UI, widget, tile, "Compartir" o atajo → caso de uso → `core` calcula la edición (línea objetivo + contenido esperado, o punto de inserción) → repositorio: **relee → política de conflictos → aplica sobre lo recién leído → temporal oculto + rename** → huella nueva → emite el modelo → UI y widget. La edición inversa se guarda en la pila de deshacer.

### 6.3 Cambio externo
nvim → Syncthing reemplaza el archivo → `FileObserver` (app abierta) o resume → relee y compara la huella → re-parsea → emite → UI y widget.

## 7. Dependencias entre specs
- [03](03-markdown-format.md) ← todo lo que lee o escribe.
- [04](04-file-sync.md) ← único punto de E/S.
- [01](01-design.md) ← todas las pantallas y el widget.
- [14](14-foldable-layout.md) ← contenedor y navegación.

## 8. Casos límite
| Caso | Comportamiento |
|---|---|
| El widget o el tile escriben con la app cerrada | Mismo repositorio (el proceso se crea bajo demanda). |
| Varias escrituras a la vez (app, widget, varias ventanas de DeX) | Serializadas en el repositorio. |
| Plegado o cambio de configuración | El estado vive en los ViewModels o en el estado guardado. |

## 9. Criterios de aceptación
- [x] `core` compila y se testea sin Android.
- [x] Ninguna ruta de escritura fuera del repositorio.
- [ ] Sin base de datos de tareas.
- [ ] Widget, tile, "Compartir" y atajos reutilizan los mismos casos de uso.
- [x] Cambiar entre Haze y blur nativo requiere tocar un solo punto.
- [ ] El fixture real no está versionado.

## 10. Preguntas abiertas
- [ ] La compilación `release` de `app/` (`app/build.gradle.kts`) activa R8 con `optimization { packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }`. En el spike de la fase 0, esa misma configuración hizo que el APK se cerrara al arrancar en el Z Fold 8 (Android 17) con `IllegalAccessError` en `ProcessLifecycleInitializer` (una clase de `kotlin.collections` reubicada dejó de ser accesible desde su subclase de la app); se resolvió quitando `packageScope` del spike ([research/glass-motion.md](research/glass-motion.md) §6.2). No se ha comprobado si la compilación `release` de la app real falla igual. ¿Se prueba la `release` en el dispositivo y se mantiene, se cambia o se quita `packageScope`? Descubierto al cerrar la fase 0; el agente no ha tocado `app/` (CLAUDE.md, regla 6).
  - **Nota (2026-12-14, revisión del widget en el Fold, plan 06-08):** la pregunta sigue abierta. En esa sesión, la compilación `release` con el `packageScope` del repositorio volvió a cerrarse al arrancar con el mismo `IllegalAccessError`, esta vez sobre una clase de `kotlin.sequences`, en el `SessionWorker` de Glance. La `release` que funciona sigue siendo la de R8 completo hecha con el script de inicio que está fuera del repositorio (sin `packageScope`). Ver ADR-218 y ADR-261.

## 11. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-14 (nota en §10)
