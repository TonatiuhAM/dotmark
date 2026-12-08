# Phase 5 — Context addendum (2026-12-07)

User change requests made during execution, after plans 05-01..05-08 were complete and 05-09 Task 1 had passed on the device. They amend approved decisions, so the specs and ADRs change first (CLAUDE.md rules 2, 3, 5, 6). Next free ADR number: ADR-208.

Timing (user answer, 2026-12-07): "Corrígelos en este momento" — the changes go into Phase 5 now, before the 05-09 Task 2 frame measurement (which must measure the final left panel) and before the 05-10 close-out.

## Requests (user's words, Spanish, verbatim)

1. "Me gustaría que en vez de que se muestren en una lista las notas a la izquierda, a que se muestre como un solo calendario al que puede ir hacia adelante y atrás. El calendario es un poco dim y los días que tienen notas (el número) debe de estar rodeado de un círculo de un color que brille. Y se pueda alternar entre los meses donde había notas disponibles."
2. "Los archivos recientes tanto aquí como en la configuración no deben de mostrar la ruta completa, muestran solo el nombre (si son iguales muestran un directorio antes para saber diferenciarlos), tanto a la izquierda como en la configuración."
3. "Necesito que haya una forma de poder arreglar todos los problemas de formato que salgan, sin tener que ir uno por uno."
4. "Como los menús se muestran en la izquierda, lo ideal sería que todos los botones menos el de crear una nueva tarea pasen a la parte izquierda."

## Decisions

- **C-01 Fechas as one calendar (amends D-03 / ADR-183, ADR-202 where it concerns Fechas).** The Fechas section of the left panel is a single month calendar, not a list. The calendar is visually dim; a day number that has at least one valid entry (same rule as `daysWithEntries`, future migration-target days included) is surrounded by a circle in a glowing color. Back/forward arrows move only between months that have entries, skipping empty months (user answer). It opens on the month of the day currently shown; if no day is shown, on the most recent month with entries (user answer). Tapping a highlighted day opens its day view (D-01/D-02 unchanged); days without entries are not tappable. Month header keeps the "Diciembre 2026" label (monthLabel).
- **C-02 Recent files by name (amends ADR-176 points 73/74, ADR-196, ADR-202 recents clause) — both the left panel and Settings.** Each recent shows only the file name. When two or more listed recents share the same name, each shows one parent directory before the name so they can be told apart.
- **C-03 Fix all format problems at once (extends spec 03 §3.9, ADR-083).** A way to fix every fixable format problem in one action. User answer: for a `MalformedEntry`, "Hacer subtarea de la anterior" when available (ADR-117 conditions), otherwise "Pasar a nivel superior"; for a `MalformedDayHeading`, the default correction (weekday recomputed, numeric month to abbreviation). The user sees the list of changes and confirms once; it is a single verified write (spec 04) with no "Deshacer" (ADR-138, consistent with single fixes). Problems with no correction (ADR-115: unreadable month, nonexistent date) stay and keep their warning. Only the fixed lines change (file integrity invariant, ADR-010/011/070).
- **C-04 Buttons in the left panel on the inner screen (amends D-12 / ADR-192, and the 05-01 placement "rail inside the content pane").** User answer: "Que en pantalla cerrada muestre los menús de la forma que se tiene, pero cuando se abre estos se van y se muestran en la sección izquierda." Outer screen (one pane): unchanged. Inner screen (two panes): the rail buttons (Pantallas, Filtrar, Configuración — everything except "+") leave the content pane and are shown in the left panel; "+" (create entry) stays in the content pane.

## Planning readings (not stated by the user — record as pending confirmation, like ADR-207)

- (a) C-01 glow color: the app's accent color with a soft glow; the dim calendar uses the existing dimmed/secondary text tokens. No new color token unless the design spec already has one.
- (b) C-01 the currently shown day is additionally marked as selected (consistent with the panel selection of 05-04).
- (c) C-02 if one parent directory is still not enough to tell two recents apart, add parent directories until they differ; TalkBack/content description still reads the full path. Unavailable recents keep their dimmed state and "Quitar".
- (d) C-03 entry point: a "Corregir todo" action in the format-problems list opened from the `Banner` ("Hay N problemas de formato"); shown only when at least one problem is fixable. The confirmation lists each line before → after.
- (e) C-04 in left-handed mode the panel is on the right (ADR-188), and the rail goes with the panel (it is "the left section" = the navigation panel); "+" stays at the thumb-side bottom corner of the content pane (ADR-189 mirror). On a fold/unfold the rail moves between content and panel without losing state (continuity contract, 05-08).
- (f) C-04 "Pantallas" in the panel still opens the screens menu (ADR-192 behaviour kept) unless the planner finds it redundant with the panel's Pantallas section — if so, raise it as an open question, do not decide.

## User answers to the planner's open questions (2026-12-08)

All nine recommendations accepted by the user (asked through the orchestrator before 05-11; 05-11 Task 1 checkpoint is satisfied by these answers):
- **Q1 = B** — "Corregir todo" judges "Hacer subtarea de la anterior" top to bottom, as if fixed one by one.
- **Q2 = A** — left-handed inner screen: the rail goes with the panel to the right; "+" at the bottom-left of the content (amends spec 14 §3.6, ADR-188, LAY-06, ROADMAP SC 3 for the inner screen).
- **Q3 = A** — rail at the panel's outer bottom corner (screen edge); "Pantallas" kept, its 320 dp menu opens from that corner.
- **Q4 = A** — the panel rail hides when the panel list scrolls.
- **Q5 = A** — square calendar cells, recorded as a calendar-only exception to the 48 dp target.
- **Q6** — weeks start Monday; weekday row "Lun Mar Mie Jue Vie Sab Dom"; arrows "Mes anterior"/"Mes siguiente" dimmed and inert at the ends; blank cells outside the month; highlighted day read with its date label.
- **Q7** — "Corregir todo" flow as recommended: action shown only when something is fixable; confirmation titled "Corregir todo" with headings «antes» → «después» and entries as line + fix name; buttons "Corregir todo" (accent) / "Dejar como está"; the list stays open with the unfixable problems; a changed file writes nothing and "Ver qué pasó" names "Corregir todo".
- **Q8** — label "carpeta/nombre.md" (more folders if needed) only on collisions; Settings «Archivo activo» and the «No se encontró el archivo» card keep the full path.
- **Q9** — glow circles join the closed accent list; the shown day uses the `selection` background in the calendar instead of the ADR-203 marker.

Planner readings R1–R8 and addendum readings (a)–(f) not covered above stay recorded as pending confirmation (ADR-212).

Ordering: 05-09 moved to wave 11 depending on 05-17 (Task 2 measures the final panel; Task 1 device suite re-run first); 05-10 moved to wave 12.
