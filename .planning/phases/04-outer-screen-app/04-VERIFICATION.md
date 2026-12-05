---
phase: 04-outer-screen-app
verified: 2026-12-05T12:00:00Z
status: human_needed
score: 5/5 must-haves verified
covered_files:
  - ".planning/phases/04-outer-screen-app/04-01-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-01-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-02-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-02-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-03-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-03-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-04-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-04-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-05-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-05-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-06-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-06-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-07-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-07-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-08-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-08-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-09-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-09-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-10-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-10-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-11-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-11-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-12-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-12-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-13-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-13-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-14-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-14-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-15-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-15-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-16-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-16-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-17-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-17-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-18-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-18-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-19-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-19-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-20-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-20-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-21-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-21-SUMMARY.md"
  - ".planning/phases/04-outer-screen-app/04-22-PLAN.md"
  - ".planning/phases/04-outer-screen-app/04-22-SUMMARY.md"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/ui/OuterScreenInstrumentedTest.kt"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/ui/PickerPathInstrumentedTest.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/ritual/RitualQueue.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/RepositoryLifecycle.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/components/SwipeRow.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualViewModel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt"
covered_digest: "v4:sha256:4e21b59b579b91e572d64f0318d5fffa7afb34f47081348cbf3de0b2d2674f78"
behavior_unverified: 0
overrides_applied: 0
re_verification: false
human_verification:
  - test: "Tacto y scroll sobre una copia real de ~1.000 líneas (cristal, muelles, hápticos, rubber-band)"
    expected: "El cristal desenfoca la lista bajo riel, «+», menú, sheets y aviso; los hápticos de marcar, umbral de swipe y migrar suenan una vez cada uno; el scroll es fluido; las filas no saltan tras escribir."
    why_human: "El desenfoque y la sensación de movimiento/háptica no se pueden juzgar en la JVM ni con Robolectric."
  - test: "Temas claro/oscuro/automático, fallback sin blur y fuente al 200 %"
    expected: "Texto legible en cada superficie de cristal; con 200 % el riel, «+» y el aviso conservan destinos de 48 dp y nada se solapa con el círculo de la fila."
    why_human: "Legibilidad y tamaño de destinos son visuales."
  - test: "«Quitar animaciones» de Samsung"
    expected: "Menú, swipe y sheet pasan a fundidos cortos sin rebote; si el ajuste de Samsung no cambia el animator scale, reportarlo."
    why_human: "Depende de cómo One UI expone la preferencia (pregunta abierta de la investigación)."
  - test: "Primer uso y picker tras desinstalar"
    expected: "«Conceder acceso» habilita el paso 2 solo tras conceder; un .md abre en Pendientes; .txt y Drive muestran sus mensajes; cancelar conserva el archivo; revocar y volver muestra «Falta el acceso a los archivos»."
    why_human: "El selector y la pantalla de permiso del sistema están fuera de la app (la ruta del picker sí está probada en dispositivo: PickerPathInstrumentedTest, 3 tests)."
  - test: "Syncthing real y nombres de conflicto"
    expected: "Una edición hecha en nvim y sincronizada aparece con la app abierta sin reiniciar y conserva pantalla/scroll; el banner lista dos nombres `.sync-conflict` largos en varias líneas sin tapar la primera fila."
    why_human: "Requiere el Syncthing real (el dispositivo prueba otro escritor, no Syncthing)."
  - test: "SC-04: una semana de uso normal"
    expected: "Ningún archivo `.sync-conflict` atribuible a dotmark tras una semana de uso."
    why_human: "Es una observación temporal; no se puede verificar en una sola corrida."
  - test: "Aviso (notice) bajo el scrim de un sheet y dial de hora neutro"
    expected: "El aviso de «Deshacer» queda por debajo del scrim mientras hay un sheet abierto y el selector de hora es legible con los roles neutros."
    why_human: "Apariencia y orden de capas percibido (decisión de usuario, UI-SPEC)."
  - test: "Requisitos cuyo texto nombra vibración/animación: ACT-01, CRE-01, RIT-01"
    expected: "Vibración + animación de marcar (ACT-01); la entrada nueva aparece con animación (CRE-01); la tarjeta siguiente del ritual entra con animación y háptico (RIT-01)."
    why_human: "El código existe y está cableado (ver tabla), pero la sensación solo la juzga una persona; 04-21 los dejó Pending a propósito."
---

# Fase 4: Outer-Screen App — Informe de verificación

**Objetivo de la fase:** En el Z Fold cerrado el usuario puede hacer todo el flujo diario del bullet journal contra el archivo real (ver tareas y notas, crear, editar, completar, migrar, cancelar, borrar y deshacer, filtrar por tag, recorrer el ritual de migración y cambiar ajustes), con las acciones al alcance del pulgar.
**Verificado:** 2026-12-05
**Estado:** human_needed
**Re-verificación:** No, verificación inicial

## Resumen

El código existe, es sustancial, está cableado de extremo a extremo y las pruebas automáticas (923 tests, 0 fallos, build OK, según el orquestador; yo re-ejecuté un subconjunto de 124 tests y pasó sin fallos) y las dos suites en el Z Fold real (`OuterScreenInstrumentedTest` OK 5 tests, `PickerPathInstrumentedTest` OK 3 tests) respaldan los 5 criterios de éxito del ROADMAP. No encontré stubs, marcadores de deuda (`TBD`/`FIXME`/`XXX`) ni dominio con `import android.*`. El estado es `human_needed` y no `passed` porque quedan sin hacer los chequeos humanos que 04-19 y 04-21 dejaron abiertos (sensación, temas, Samsung, primer uso, Syncthing real, SC-04 de una semana). Ninguno de ellos se cuenta como verificado.

## Cumplimiento del objetivo

### Verdades observables (contrato del ROADMAP)

| # | Verdad | Estado | Evidencia |
|---|--------|--------|-----------|
| 1 | Primer arranque explica el permiso, lleva a concederlo y a elegir el `.md`; luego abre siempre en Pendientes; cada estado de spec 01 §9 se muestra; una edición externa aparece al abrir o en vivo | ✓ VERIFIED (parte real-Syncthing: humano) | `AppRoot.kt` enruta cada `RepositoryState` (`NoFile`→`FirstUseScreen`, `NoPermission`→`NoPermissionCard`, `NotFound`→`NotFoundCard`, `ReadFailed`→`ReadFailedCard`, `ReadOnly`→`ReadOnlyScreen`, `Loading`→barra de 2 dp con contenido previo). `_screen = MutableStateFlow<Screen>(Screen.Home)`. Banners: `SyncConflictBanner`, `FormatBanner`, banner de descarte con `ACTION_WHAT_HAPPENED`. `RepositoryLifecycle.kt` re-lee y observa solo en STARTED (`repeatOnLifecycle`, `stopObserving` bajo `NonCancellable`). Tests: `StatesTest`, `ConflictBannerTest`, `LifecycleObserveTest`; dispositivo: `aWriteByAnotherWriterAppearsWithoutRestartingTheApp` |
| 2 | El menú de pantallas lleva a Pendientes, Terminadas, Migradas, Canceladas y Notas, cada una con su proyección y estados vacíos | ✓ VERIFIED | `Screen.kt` (cinco `ListScreen`), `Projections.kt` (una proyección por lista, incluido el bloque de terminadas recientes y «ver todas» → `showAll()`), `ScreensMenu.kt` + `emptyStateItem(screen.list)`. Tests: `ProjectionTest`, `ListScreensTest`, `RowsTest`, `NotesTest`, `ShellLayoutTest` |
| 3 | Completar por el círculo, editar tocando el texto, migrar/des-migrar con swipe derecho, cancelar/des-cancelar con swipe izquierdo, borrar y deshacer, con háptico y solo las líneas esperadas; «+» crea tarea/nota bajo hoy; notas se editan/convierten/borran solo desde su sheet | ✓ VERIFIED (sensación háptica/animación: humano) | `TaskUseCases` (`toggleDone`, `migrate`, `unmigrate`, `cancel`, `uncancel`, `delete`, `undo` con pila y generación) pasan solo por `repository.write(Action)`; `SwipeRow.kt` fija `PENDING/UNKNOWN → MIGRATE|CANCEL`, `MIGRATED → UNMIGRATE`, `CANCELLED → UNCANCEL`; `AppViewModel.perform` hace actualización optimista y la revierte en `RolledBack`/`Warn` (`handle` exhaustivo). `Haptics`: `CHECK` (StateIndicators), `SWIPE_THRESHOLD`/`MIGRATE` (SwipeRow). `EntryUseCases` (`createEntry`, `createChild`, `editEntry`, `convertNoteToTask`, fixes). `NoteRow` sin swipe ni checkbox. Tests: `TaskUseCasesTest`, `UndoChainTest`, `UndoStackTest`, `SwipeRowTest`, `ActionsUiTest`, `UndoSnackbarTest`, `EditSheetTest`, `SheetsFlowTest`, `ComposerTest`, `CreateEntryTest`; dispositivo: `OuterScreenInstrumentedTest` (5 tests) |
| 4 | Filtro por tags (Y/O/NO, por pantalla, sin recordar), modo agrupar con colores estables, y ritual (anteriores de primer nivel, recientes primero, migrar/cancelar/hecho, sin saltar, salir a medias, «✓ hecho hoy»), cada decisión escrita al instante | ✓ VERIFIED (animación/háptico del ritual: humano) | `TagFilter`, `TagGrouping`, `tagAccent` (hash del nombre en mayúsculas), `TagFilterSheet`, `ActiveFilterRow`; `views` es un mapa por `ListScreen` en memoria. `ritualQueue` filtra `PENDING/UNKNOWN` de primer nivel con fecha < hoy, orden descendente; `RitualViewModel.decide` escribe por caso de uso, `advance` guarda `setLastRitualDate` solo al vaciarse la cola; `ScreensMenu` muestra `RITUAL_DONE_TODAY_MARK`; `RitualScreen` dispara `RITUAL_DECISION` y no tiene «saltar». Tests: `TagFilterTest`, `TagFilterSheetTest`, `FilterUiTest`, `RitualTest`, `RitualViewModelTest`, `RitualScreenTest` |
| 5 | Layout de pantalla cerrada: lista a pantalla completa sin barra inferior, «+» separado y riel (pantallas, filtro, ajustes) abajo a la derecha que se oculta al bajar y vuelve al subir o parar; ajustes con todas las opciones y defaults, cambios inmediatos y persistentes (incluido cambiar el archivo activo) | ✓ VERIFIED (pulgar/blur/tacto: humano) | `Shell.kt` + `ActionRail`/`AddButton` + `HideOnScroll.kt` (`NestedScrollConnection`, umbral 8 dp, siempre visible si la lista no se desplaza). `SettingsScreen.kt` tiene las 8 secciones del spec 15 (Archivo activo, Modo zurdo, Tema, Color de acento, Notificaciones, Mostrar notas, Terminadas recientes, Permiso de almacenamiento); `MainActivity` re-tematiza con `settings` en vivo; `SettingsViewModel`/`EntryUseCases.switchFile` y `MarkdownPicker` para el cambio de archivo. Tests: `ShellLayoutTest`, `HideOnScrollTest`, `RubberBandOverscrollTest`, `SettingsScreenTest`, `SettingsViewModelTest`, `PreferencesStoreTest`, `FilePathResolverTest`; dispositivo: `PickerPathInstrumentedTest` (3 tests) |

**Puntuación:** 5/5 verdades del ROADMAP verificadas por código y pruebas automáticas; 0 verdades dependientes de comportamiento sin test; los chequeos de sensación/visuales siguen como `human_verification`.

### Artefactos requeridos (muestreo de nivel 1-4)

| Artefacto | Esperado | Estado | Detalle |
|-----------|----------|--------|---------|
| `di/AppContainer.kt` | Único punto de construcción de `FileRepository` | ✓ VERIFIED | `FileRepository(` solo aparece en `AppContainer.create`; `DotmarkApp` lo posee de forma lazy |
| `domain/TaskUseCases.kt` | Casos de uso de estado + deshacer | ✓ VERIFIED | Real; solo escribe por `repository.write`; la pila solo se llena tras `Written` |
| `domain/EntryUseCases.kt` | Crear/hija/editar/convertir/arreglar/cambiar archivo | ✓ VERIFIED | 8 funciones suspend, todas por `run(Action)` |
| `domain/ritual/RitualQueue.kt` | Cola derivada, nunca guardada | ✓ VERIFIED | Recalculada del modelo; salir a medias no deja estado |
| `ui/AppRoot.kt` / `AppViewModel.kt` | Raíz y estado de UI | ✓ VERIFIED | 652 y 766 líneas, sin stubs; `Sheets()` cablea filtro, formato, edición, composer y confirmaciones |
| `ui/layout/Shell.kt`, `HideOnScroll.kt` | Layout pantalla cerrada | ✓ VERIFIED | Cableado desde `EntriesScreen` y `ReadOnlyScreen` |
| `ui/ritual/*`, `ui/settings/*`, `ui/states/*` | Ritual, ajustes, estados | ✓ VERIFIED | Alojados en `RitualHost`, `SettingsHost`, `StateScreen` |
| `OuterScreenInstrumentedTest`, `PickerPathInstrumentedTest` | Pruebas en dispositivo | ✓ VERIFIED | 5 y 3 `@Test`; ejecutadas en el Z Fold según 04-19 y el orquestador |

### Verificación de enlaces clave

| De | A | Vía | Estado |
|----|---|-----|--------|
| `MainActivity` | `AppRoot` / `AppViewModel` | `(application as DotmarkApp).container` → `AppViewModel.factory` | ✓ WIRED |
| `EntriesScreen` (tap círculo/swipe) | `TaskUseCases` → `FileRepository.write` | `onCircleTap`/`onSwipe` → `perform` → `toggleDone`/`migrate`/… | ✓ WIRED |
| `UndoSnackbar` «Deshacer» | `TaskUseCases.undo` | `Notices` → `viewModel::onUndo` | ✓ WIRED |
| `RitualHost` | `RitualViewModel` + `app.handle` | `merge(results, events)`; `Completed` → `navigate(Home)` | ✓ WIRED |
| `ScreensMenu` | `viewModel.openRitual` / `navigate` | `onRitual`/`onSelect` | ✓ WIRED |
| `RepositoryLifecycleEffect` | `FileRepository.start/refresh/startObserving` | `LaunchedEffect` + `repeatOnLifecycle(STARTED)` | ✓ WIRED |
| `SettingsHost` | `SettingsViewModel` + picker + permisos | `SettingsCallbacks` | ✓ WIRED |

### Traza de flujo de datos (nivel 4)

| Artefacto | Variable | Fuente | Datos reales | Estado |
|-----------|----------|--------|--------------|--------|
| `EntriesScreen` | `content` | `projection` (combina `repository.state` Loaded.model con overrides y vistas) | Sí, del modelo parseado del archivo | ✓ FLOWING |
| `ScreensMenu` | `ritualDoneToday` | `settings.lastRitualDate` (DataStore) vs `clock.today()` | Sí | ✓ FLOWING |
| `SettingsScreen` | `settings`, `recentFiles` | `container.preferences.settings()` | Sí, DataStore | ✓ FLOWING |

### Comprobaciones de comportamiento

| Comportamiento | Comando | Resultado | Estado |
|----------------|---------|-----------|--------|
| Guardas de arquitectura, casos de uso, deshacer, ritual, filtro, ciclo de vida, estados, conflicto, ajustes, shell, ocultar al desplazar | `./gradlew --offline :app:testDebugUnitTest --tests` (11 clases) | BUILD SUCCESSFUL; 124 tests, 0 fallos, 0 errores (XML de resultados) | ✓ PASS |
| Suite completa | `:core:test :app:testDebugUnitTest :app:assembleDebug --rerun-tasks` | 923 tests, 0 fallos (hecho establecido por el orquestador; no re-ejecutado por mí) | ✓ PASS (declarado) |
| Dispositivo | `am instrument` Z Fold SM-F971B | `OuterScreenInstrumentedTest` OK (5), `PickerPathInstrumentedTest` OK (3) (según 04-19; no re-ejecutado por mí) | ✓ PASS (declarado) |

### Cobertura de requisitos

Los 28 IDs de la fase aparecen en al menos un `requirements:` de los PLAN (cruzado uno a uno; ninguno huérfano en REQUIREMENTS.md): ARCH-02, VIEW-01/02/03, ACT-01..05, CRE-01..03, NOTE-01..03, TAG-01..03, RIT-01/02, LAY-01..03, SET-01/02, STATE-01, SC-03, SC-04. REQUIREMENTS.md asigna LAY-04..06, SC-06/07 a la Fase 5 y SC-05 a la Fase 7: correctamente fuera de esta fase.

| Requisito | Estado en código | Marca en REQUIREMENTS.md | Observación |
|-----------|------------------|--------------------------|-------------|
| ARCH-02 | ✓ SATISFIED | Complete | `AppContainer` único, dominio sin `android.*` (comprobado con grep), `UndoStack` en el contenedor |
| VIEW-01, VIEW-02, VIEW-03 | ✓ SATISFIED | Complete | Proyecciones y estados vacíos |
| ACT-01 | ✓ implementado y cableado; sensación pendiente | **Pending** | Háptico `CHECK`, animación `animateFloatAsState`, «Deshacer»; el texto exige vibración y animación → UAT |
| ACT-02, ACT-03, ACT-04, ACT-05 | ✓ SATISFIED | Complete | Ver verdad 3 |
| CRE-01 | ✓ implementado y cableado; animación pendiente | **Pending** | `EntryComposer`, `createEntry`; «aparece con animación» (`animateItem`) → UAT |
| CRE-02, CRE-03 | ✓ SATISFIED | Complete | `createChild`, `EntryInput`/`EntryInputTest` |
| NOTE-01, NOTE-02, NOTE-03 | ✓ SATISFIED | Complete | `NotesTest`, `EditSheetTest`, `SwipeRowTest`/`RowsTest` |
| TAG-01, TAG-02, TAG-03 | ✓ SATISFIED | Complete | Ver verdad 4 |
| RIT-01 | ✓ implementado y cableado; animación/háptico pendiente | **Pending** | `AnimatedContent` + `RITUAL_DECISION` presentes → UAT |
| RIT-02 | ✓ SATISFIED | Complete | `setLastRitualDate` solo al terminar; «✓ hecho hoy» |
| LAY-01, LAY-02, LAY-03 | ✓ SATISFIED (tacto/blur: humano) | Complete | Ver nota de seguimiento abajo |
| SET-01, SET-02 | ✓ SATISFIED | Complete | `SettingsScreen` con las 8 secciones |
| STATE-01 | ✓ SATISFIED | Complete | Cada estado de §9 tiene pantalla/banner |
| SC-03 | ✓ SATISFIED | Complete | Prueba en dispositivo con otro escritor; Syncthing real es humano |
| SC-04 | ◐ banner verificado; observación de una semana abierta | **Pending** | Correcto dejarlo Pending |

### Anti-patrones encontrados

| Archivo | Línea | Patrón | Severidad | Impacto |
|---------|-------|--------|-----------|---------|
| `app/src/main/res/xml/data_extraction_rules.xml` | 8 | `TODO` de la plantilla de Android Studio | ℹ️ Info | No es de la fase ni es `TBD/FIXME/XXX`; sin efecto |
| `ui/sheets/EntryComposer.kt`, `TagField.kt` | 53, 136, 167 | Coincidencias de «PLACEHOLDER» | ℹ️ Info | Son textos de marcador de posición del campo (copy de UI), no stubs |

Sin marcadores `TBD/FIXME/XXX` en `app/src/main` ni `app/src/androidTest`. Sin cuerpos vacíos ni datos fijos que lleguen a la UI.

### Verificación humana requerida

Ver el bloque `human_verification` del frontmatter (8 ítems). Ninguno se cuenta como verificado.

### Brechas, desvíos y notas de seguimiento (advertencias, no bloqueos)

1. **Marcas tempranas de 04-03.** LAY-01, STATE-01 y SET-01 constan como `[x]`/Complete desde 04-03, aunque sus ítems de sensación (cristal, 200 % de fuente, primer uso real) siguen abiertos en UAT. Esto es inconsistente con la política que 04-21 aplicó a ACT-01/CRE-01/RIT-01 (dejar Pending lo que depende de sensación). El código y las pruebas los respaldan, así que no es un fallo de objetivo; se recomienda al usuario decidir si los marca igual (política «código + pruebas») o los revierte hasta el UAT. Pregunta abierta ya registrada en 04-21 SUMMARY (punto 2).
2. **`STATE.md` desfasado.** El frontmatter dice 50/50 planes completados, pero el cuerpo aún muestra «Phase 04 — EXECUTING», «Last activity: Phase 04 execution started» y «Total plans completed: 28». La causa es la ejecución fuera de orden (04-20, 04-22 numerados al final pero en la ola 2). Se corrige al cerrar la fase.
3. **`04-VALIDATION.md`** sigue en `status: draft`, `nyquist_compliant: false`, sin firma de aprobación; 04-21 lo anticipó (`/gsd-validate-phase 4`).
4. **Decisión pendiente (sin implementar por diseño):** el aviso «Ritual completado» reemplaza al aviso de deshacer de la última decisión; el comentario de `AppRoot.RitualHost` lo marca como pregunta abierta para el usuario. Igual para 04-17 (¿una negativa de `POST_NOTIFICATIONS` apaga el interruptor?).
5. **Pulido visual** diferido a la Fase 8 por decisión del usuario (ADR-178); no se evalúa aquí.

## Resumen de brechas

No hay brechas bloqueantes: ningún criterio de éxito falla, ningún artefacto es stub ni está desconectado, y los 28 requisitos están contabilizados. La fase no puede declararse `passed` hasta que una persona haga los chequeos del Z Fold listados arriba; por eso el estado es `human_needed`.

---

_Verificado: 2026-12-05_
_Verificador: Claude (gsd-verifier)_
