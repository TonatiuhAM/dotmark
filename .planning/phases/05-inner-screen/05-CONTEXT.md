# Phase 5: Inner Screen - Context

**Gathered:** 2026-12-06
**Status:** Ready for planning

<domain>
## Phase Boundary

On the unfolded Z Fold the app uses the width with two panels, folding or unfolding keeps the user exactly where they were, and left-handed mode mirrors the thumb-zone controls on both screens (Fase 4 — `.spec/14-foldable-layout.md` §3.4–§3.6, §6, §7).

- Two-pane layout with a fixed 1/3 (navigation) – 2/3 (content) split, not resizable (ADR-091). It replaces Phase 4 D-05, where the single list stretched across the inner screen.
- Left navigation panel with four sections: Pantallas (with "✓ hecho hoy" on the ritual), Tags, Fechas, Archivos recientes (ADR-064).
- The right panel shows the selection. Settings and the ritual open there. The same rail and "+" are used.
- Continuity on fold/unfold: screen, scroll, selection, filter and open sheets are kept; a swipe in progress is cancelled without writing (ADR-163); a vanished left-panel selection returns to Pendientes without filter.
- Left-handed mode's layout effect, which Phase 4 stored as a setting but did not apply (LAY-06, SC-07).

Requirements: LAY-04, LAY-05, LAY-06, SC-06, SC-07.

**Not in this phase:** widget (Phase 6); DeX mouse, keyboard, context menu and multi-window sync (Phase 7) — although the two-pane threshold (D-14) applies to any window; tabletop mode (ADR-025, excluded); glass/motion verification across surfaces (Phase 8); creating entries on dates other than today (excluded by `.spec/00-overview.md`).

</domain>

<decisions>
## Implementation Decisions

**Spec-first gate (CLAUDE.md rules 3, 5, 6):** D-01..D-13 clarify points that spec 14 leaves open. The user approved them in this discussion (2026-12-06). Before or alongside the code, record each one as a new ADR in `.spec/decisions.md`, starting at ADR-181 (the last is ADR-180), and add the wording to `.spec/14-foldable-layout.md` §3.4–§3.6 (and to `.spec/10-migration-ritual.md` §4 for D-10 and `.spec/09-tags.md` for D-05..D-07). Anything else the planner finds unspecified is a question for the user, not a free choice.

### Fechas (left panel, "Fechas")
- **D-01:** **Tapping a day opens a day view** in the right panel. It shows all of that day's valid entries in file order, as in the `.md`: pending, done, migrated, cancelled, unknown and notes, each row styled by its own state and with children under their parent. Its title is the day label in the ADR-147 format (`01.Dic.Mar`, plus ` · AAAA` when the year is not the current one). It is a new `Screen` value (for example `Screen.Day(date)`), not a filter on one of the five lists.
- **D-02:** **The day view is fully interactive:** the same `TaskRow`/`NoteRow`, circle tap, swipes, edit sheet, delete and undo as the lists (spec 06, spec 08). The rail's tag filter also applies to it, per screen like any list (spec 09). "+" still creates under **today**, not under the selected day (`.spec/00-overview.md` excludes other dates).
- **D-03:** **The Fechas section lists every day with at least one valid entry, grouped by month.** It has month headers (for example "Diciembre 2026") with that month's days beneath, newest month and newest day first. Future days that are migration targets are included. Months are **always expanded**: they cannot be collapsed and have no state to save. The section scrolls with the panel. Days come from valid `DayHeading`s with valid entries (the same rule as the lists: no undated or malformed-only days).
- **D-04:** **Leaving the day view:** back, or tapping any other item in the left panel (a screen, a tag, another day, a recent file). There is no extra close control. When the phone is folded with a day view open, the outer screen keeps showing that day view ("closing returns to the content of the right panel", §3.5); back or the screens menu leave it. If the day disappears from the file (removed externally), go to Pendientes without a filter (spec 14 §6).

### Tags (left panel, "Tags")
- **D-05:** **Tapping a tag replaces the filter** of the screen shown in the right panel with "includes that tag" only. Any previous AND/OR/NOT combination and any exclusions are dropped. Complex filters remain the job of the rail's "Filtrar" sheet. The per-screen filter and grouping state (`ScreenView`) is reused; group-by-tag mode is not changed by a tag tap.
- **D-06:** **The tag list uses `TagChip`s with the stable per-tag colors** of group-by-tag (spec 09), sorted alphabetically, taken from the available tags (`AvailableTags`, ADR-158). The tags included in the active filter of the right-panel screen are highlighted. Tapping a tag that is currently the only included tag clears the filter; tapping any other tag replaces the filter as in D-05.
- **D-07:** **When the right panel shows the ritual or settings,** which have no filter, a tag tap opens **Pendientes filtered by that tag**. Leaving the ritual midway is allowed (spec 10) and writes nothing.

### Left-handed mode
- **D-08:** **Inner screen, left-handed: the panes mirror.** Content (2/3) goes on the left and navigation (1/3) on the right. The rail and "+" sit at the bottom left over the content pane, the mirror of the right-handed layout. — **Reversibility:** costly — it changes the pane order spec 14 §3.4 describes ("Izquierda"/"Derecha"), so it needs an ADR and spec wording; reverting means re-anchoring the rail and re-wording the spec.
- **D-09:** **Outer screen, left-handed:** "+" and the rail at the bottom left, and the screens menu opens from the left edge, anchored at the bottom start (the mirror of ADR-167).
- **D-10:** **Ritual, left-handed: full mirror.** Migrar, Cancelar and Hecha move to the bottom start in reversed order, so Migrar is nearest the left thumb. "Salir" moves to the top end, away from the thumb as in the right-handed layout. This applies on both screens.
- **D-11:** **Nothing else changes side.** Sheets (composer, edit, filter, "Ver qué pasó"), the undo notice and the banners keep their position. **Swipe directions are not mirrored:** right still means migrate and left still means cancel (spec 06).

### Rail, ritual, settings and sheets on the inner screen
- **D-12:** **The rail is the same as on the outer screen:** Pantallas, Filtrar, Configuración with the same behavior, including "Pantallas" opening the screens menu even though the left panel also lists the screens, and hide-on-scroll of the right-panel list (ADR-065, ADR-091, ADR-166, ADR-170, ADR-171). In right-handed mode the rail and "+" sit at the bottom right of the right pane.
- **D-13:** **Settings and the ritual open in the right panel**, and the left panel stays visible and usable. Tapping anything in the left panel during the ritual is the same as "Salir": nothing is written. The ritual keeps hiding the rail and "+", as on the outer screen. Settings keep their Phase 4 behavior: back returns to where they were opened.
- **D-14:** **Sheets open over the right pane** and are anchored to its width (2/3); the navigation pane stays visible. When the phone is folded with a sheet open, the sheet keeps its content (`rememberSaveable` state, ViewModel targets) and becomes full width.
- **D-15:** **Two panes only at WindowSizeClass width Expanded (≥ 840 dp)** (ADR-003; spec 14 §6: layout follows the window, not the device). Compact and Medium widths, including half of a split screen, use the one-pane outer layout. Research must confirm on the Z Fold that the inner screen reports Expanded in **both** portrait and landscape at the user's display size. If it does not, stop and ask: do not lower the threshold silently.
- **D-16:** **"Archivos recientes" in the left panel follows the Settings list exactly** (spec 04 §3.2, spec 15): the active file is marked, and unavailable files are shown dimmed with their message. Tapping one switches the active file immediately, without confirmation, which clears the undo stack (ADR-141) and resets selections and filters as a file switch does today. "Elegir otro" stays only in Settings.

### Claude's Discretion
- How the left panel is built: one scrolling column with the four sections and section headers in the spec order (Pantallas, Tags, Fechas, Archivos recientes), on `GlassSurface` with `glass.blur.sheet` and `backgroundSecondary` (spec 01 §3.1, §4). Planning should still raise it if it needs anything the spec does not give.
- How continuity is implemented: per-screen `LazyListState` hoisted or saved so it survives the layout swap; the right-panel content keeps the same keys across one- and two-pane layouts; swipe cancellation on a window-size change (ADR-163).
- `WindowSizeClass` source (`material3-window-size-class` or `androidx.window`) and the new dependency choice.
- Ordering of ties in Fechas within a day (file order), and the month header format (Spanish month name + year).
- Test strategy: JVM/Robolectric with forced window sizes first, then a Z Fold device run for real fold/unfold (Phase 3 D-11 pattern).
- Glass cost on the inner screen: the left panel adds a large blurred surface while the inner screen already exceeds the 120 Hz budget (ADR-103, p90 8.8 ms). Measure it; if the frame budget is missed, raise it with the user rather than dropping glass.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project rules
- `CLAUDE.md`: spec-first rules (read order, stop on contradictions, update the spec at the end, never invent requirements).
- `.spec/README.md`, `.spec/00-overview.md` (§5 SC-06, SC-07; "No incluye": other dates), `.spec/roadmap.md` (Fase 4).

### Section spec of this phase
- `.spec/14-foldable-layout.md`: §3.4 inner two panes, §3.5 continuity, §3.6 left-handed, §6 edge cases (sheet open, mid-swipe, multi-window, vanished selection, read-only), §7 criteria.

### Linked specs
- `.spec/09-tags.md`: filter model, per-screen filter, stable colors, available tags (ADR-158), and the left-panel tag list (§2).
- `.spec/05-views.md`: list rules, date label (ADR-147), hierarchy (ADR-144), recent-done block.
- `.spec/10-migration-ritual.md`: §3 thumb-zone buttons (left in left-handed mode), "✓ hecho hoy" in the left panel (ADR-093, ADR-175), exit midway.
- `.spec/15-settings.md`: left-handed option, settings open in the right panel (§3), recents.
- `.spec/04-file-sync.md` §3.2: recents and file switch.
- `.spec/06-task-actions.md`, `.spec/08-notes.md`: actions reused in the day view.
- `.spec/02-architecture.md` §4, §8: UI state survives configuration changes; the undo stack survives folding (ADR-141).
- `.spec/01-design.md`: §3.1 glass tokens (`glass.blur.sheet` for the left panel), §4 `backgroundSecondary`, §7 components, §8 motion (fold/unfold without jumps), §10 layout summary.
- `.spec/decisions.md`: ADR-003 (WindowSizeClass), ADR-024 (left-handed), ADR-025 (no tabletop), ADR-050 (screens menu), ADR-064 (left panel), ADR-065/091/166/170/171 (rail hide, fixed split), ADR-103 (inner-screen glass budget), ADR-141, ADR-147, ADR-158, ADR-163 (swipe cancel on fold), ADR-167 (menu anchoring), ADR-177 (read-only shell).

### Prior phase context
- `.planning/phases/04-outer-screen-app/04-CONTEXT.md`: D-05 (stretched layout, replaced here), D-08..D-10 (undo stack lifetime), D-13/D-14 (file choice).
- `.planning/phases/04-outer-screen-app/04-UI-SPEC.md`: outer shell geometry, rail and menu anchoring, and strings to mirror.
- `.planning/ROADMAP.md`: Phase 5 success criteria and boundary note 4 (left-handed effect lands here).
- `.planning/REQUIREMENTS.md`: LAY-04, LAY-05, LAY-06, SC-06, SC-07.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `ui/layout/Shell.kt`, `ActionRail.kt`, `AddButton.kt`, `ScreensMenu.kt`, `HideOnScroll.kt`: the outer shell. The rail and "+" are anchored `Alignment.BottomEnd` and the menu at the bottom end; these become side-aware for left-handed mode.
- `ui/ritual/RitualScreen.kt`: "Salir" at `TopStart`, and the action row (Migrar, Cancelar, Hecha) at `BottomEnd`. Both get mirrored (D-10).
- `ui/AppViewModel.kt`: `_screen: MutableStateFlow<Screen>`, per-screen `_views` (`ScreenView(filter, grouped)`), sheet targets (`_editTarget`, `_composer`, `_filterSheet`, …) already live in the ViewModel and survive configuration changes. `Screen` (`ui/Screen.kt`) is a sealed interface: add a day view.
- `domain/projection/Projections.kt`, `DateLabel.kt`, `EntryRow.kt`: list projections and the ADR-147 label; a day projection fits here.
- `domain/tags/AvailableTags.kt`, `TagColors.kt`, `TagFilter.kt`; `ui/components/TagChip.kt`.
- `ui/settings/SettingsScreen.kt` and `SettingsViewModel.kt`: the recents list and file switch to reuse in the left panel.
- `domain/settings/AppSettings.leftHanded` + `PreferencesStore.setLeftHanded` exist; the layout does not read them yet.
- `ui/glass/GlassSurface.kt` + `GlassBackend` (native, Haze, no-blur).

### Established Patterns
- No navigation library: the current screen is one value in `AppViewModel` (Phase 4 UI-SPEC).
- One `LazyListState` per screen via `key(screen) { rememberLazyListState() }` in `AppRoot.kt`. Continuity across the one-pane/two-pane swap needs it hoisted above the layout switch.
- Sheets keep their fields in `rememberSaveable`; their targets live in the ViewModel.
- JVM/Robolectric first, then a few instrumented runs on the Z Fold to close the phase.

### Integration Points
- `ui/AppRoot.kt` chooses between the outer shell and a new two-pane layout (`ui/layout/`, spec 02 §5) from the window size class.
- No WindowManager / window-size-class dependency in the version catalog yet.

</code_context>

<specifics>
## Specific Ideas

- The day view should read like the file itself: one day, everything that happened in it, in file order.
- Thumb reach drives every left-handed choice: Migrar nearest the left thumb, "Salir" away from it, and the navigation pane under the free hand.
- The user's live file is `~/documents/notas/bullet-journal.md` (Syncthing). Tests never read or write it.

</specifics>

<deferred>
## Deferred Ideas

- Per-tag entry counts in the left panel: offered and declined (not in spec).
- Collapsible month groups in Fechas: declined (always expanded).
- Mirroring the undo notice's "Deshacer" for left-handed users: declined (only what spec 14 §3.6 lists moves).
- Hiding or repurposing the rail's "Pantallas" button on the inner screen: declined (same rail, same behavior).

</deferred>

---

*Phase: 05-inner-screen*
*Context gathered: 2026-12-06*
