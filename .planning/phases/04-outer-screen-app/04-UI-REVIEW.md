# Phase 4 — UI Review

**Audited:** 2026-12-05
**Baseline:** `04-UI-SPEC.md` (approved), `.spec/01-design.md`, `.spec/14-foldable-layout.md`; ADR-144..179 are authoritative.
**Screenshots:** not captured (native Android, no browser or dev server). The audit is code-only, over `app/src/main/java/dev/tonatiuham/dotmark/ui/` (52 files, about 7,700 lines).
**Interaction captures:** off (the web capture pipeline does not apply). Every interaction finding below is derived from code, not observed.

**Scope rule applied.** Per ADR-178, items 28, 38, 48, 56, 64, 69, 86 and 92 are provisional, and the full animation catalogue, polish and device-tuned values go to Phase 8. They are listed under "Phase 8 input" and are not scored as Phase 4 failures. Items decided in ADR-171..177 count as met even where they differ from the first UI-SPEC wording.

---

## Pillar Scores

| Pillar | Score | Key Finding |
|--------|-------|-------------|
| 1. Copywriting | 3/4 | Contract strings match verbatim; copy lives in scattered Kotlin constants, not `strings.xml` |
| 2. Visuals | 3/4 | Real blur, rim, press scale and single focal points are in place; the swatches and stepper have no spoken name (ADR-172) |
| 3. Color | 3/4 | Roles and accent list are respected, except one accent-colored "Salir" in the empty ritual card |
| 4. Typography | 3/4 | The 22/16/14/12 sp tokens are defined; two un-tokenized Material styles leak into the ritual |
| 5. Spacing | 4/4 | Every `dp` literal is on the 4 dp grid or a declared exception; radii come from tokens |
| 6. Experience Design | 3/4 | Hide-on-scroll, rubber band, undo stack, reduce motion, swipe rules and TalkBack actions exist; the device-only criteria are unproven |

**Overall: 19/24**

Nothing is a BLOCKER (no pillar at 1 and no task-breaking defect found). Every finding below is a WARNING.

---

## Top 3 Priority Fixes

1. **WARNING: "Salir" in the empty ritual card uses `colors.accent` as text** (`ritual/RitualScreen.kt:252`). This breaks the closed accent list in UI-SPEC Color ("no other element uses accent") and ADR-177 item 85. It also disagrees with the top-start "Salir" (`RitualScreen.kt:185`), which is `textSecondary`. The same action therefore has two colors. Fix: use `colors.textPrimary`, or the neutral outlined button of ADR-177, for the empty-card "Salir".
2. **WARNING: `titleMedium` and `bodyMedium` are not overridden in `DotmarkTypography`** (`theme/Type.kt`; used at `ritual/RitualScreen.kt:241` and `ritual/MigrationCard.kt:128`). They fall back to Material defaults: `titleMedium` is 16 sp at weight 500 with a 24 sp line, and `bodyMedium` is 14 sp at weight 400. Neither is in the approved 22/16/14/12 token table, so a ritual child row and the empty message render in styles the spec never approved. Fix: map the empty message to `bodyLarge` and the child text to `bodySmall` or `labelLarge`, or add them to the spec with an ADR.
3. **WARNING: stock Material components inherit `primary = accent`** (`theme/Theme.kt:61-72`, which also maps `secondary` and `tertiary` to the accent). Switches, `SegmentedButton` and `TimePicker` are overridden by hand (ADR-174 item 55, ADR-176 item 78). Any other Material3 component added later, such as a ripple, text selection handles, the cursor or a focus ring, will silently draw in accent and widen the closed accent list. Fix: set `primary` to a neutral role, or add a test that fails on unlisted accent consumers, as `TimePickerRolesTest` does for the time picker.

---

## Detailed Findings

### Pillar 1: Copywriting (3/4)
- Spot-checked 23 contract strings against the code: all are present and verbatim. Examples are "Conceder acceso", "Antes de empezar", "No tienes tareas pendientes", "Aplicar filtro" (`filter/TagFilterSheet.kt`), "Guardar hora" (`settings/TimePickerSheet.kt`), "Ritual completado", "No se encontró el archivo", "Hay 1 problema" (`components/Banner.kt`), the ADR-173 tag error (`sheets/TagField.kt`) and the "Desmigrar" and "Descancelar" TalkBack actions (`components/SwipeRow.kt`).
- No generic "Submit", "OK" or "Click here" labels were found. CTAs are verb plus noun as the Rev 1 decision requires ("Agregar tarea", "Guardar cambios", "Corregir encabezado").
- WARNING: `res/values/strings.xml` holds only `app_name`. All Spanish copy is declared as `const val` strings spread across `AppViewModel.kt`, `DiscardPanel.kt`, `StateCard.kt`, `SettingsScreen.kt` and others (zero `stringResource` calls). The contract is Spanish-only, so this is not a defect today. It makes a copy audit and any later localization harder, and some strings sit in `AppViewModel.kt`, a non-UI file.
- Single-word labels (`Reintentar`, `Salir`, `Quitar`, `Revisar`) are accepted per Rev 1. The "Quitar" click label has no visible text (ADR-173 item 48, ADR-174 item 54). That is accepted but untestable without TalkBack.

### Pillar 2: Visuals (3/4)
- Strength: real blur exists in Phase 4. `glass/NativeGlassBackend.kt` records the list into a `GraphicsLayer` and draws it through `BlurEffect`. Draw order is underlay, blur, tint, noise, then rim, as in spec 01 §3.1. A single switch (`DEFAULT_GLASS_BACKEND`) selects Native, Haze or No-blur, and `glassBackendFor` drops to the no-blur tint below API 33. All three backends exist. No `Dialog`, `Popup`, `ModalBottomSheet` or `DropdownMenu` is used, so every glass surface is an in-window sibling as the contract requires.
- Shell layering follows UI-SPEC: list as the glass source, glass siblings outside the overscroll node, and a scrim at alpha 0.32 (ADR-167). Rail icons are drawn on `Canvas` with `contentDescription` set from the quoted copy. The filter dot sets `stateDescription`.
- Each state has a distinct glyph (circle, check, arrow, stripe, "?"), a `MalformedBadge`, and the ADR-165 stripe for cancelled, matching the row-anatomy table.
- WARNING: icons are `Canvas` drawings (`ActionRail.kt:109`, `StateIndicators.kt`), not the Material Symbols named in the Design System row. This is acceptable ([DEFAULT] was a planner choice), but Phase 8 should confirm the glyphs match Material Symbols proportions.
- WARNING: the 14 accent swatches and the stepper "-" and "+" have no spoken name (ADR-176 item 72). The user accepted this, but a TalkBack user cannot tell the swatches apart.
- WARNING (focal point): the ritual decision buttons are `RAIL`-level glass with a text-only label (`RitualScreen.kt:204-224`) and no accent or fill. The contract's focal point for the ritual is the centered card, which holds. The three buttons are low affordance, though, and ADR-177 item 85 only covered the state-card buttons. Judge this on device.
- Unproven without device capture: "text stays legible through every glass surface" (backstop item), the contrast of the 0.72 and 0.80 tints, and the light-theme `textDim` at 2.83:1 (Q5 accepted, with a Phase 8 revisit).

### Pillar 3: Color (3/4)
- Strength: no hardcoded hex outside `theme/Color.kt`. The only literal colors are `Color.White` (glass rim default, `GlassBackend.kt:35`), `Color.Black` scrim at 0.32 (3 sites, via `SCRIM_ALPHA`) and `scrim = Color.Black` in `Theme.kt`. All of these are specified.
- Role usage across `ui/` (count of `colors.*` references): `textPrimary` 50, `textSecondary` 17, `overlay` 11, `onAccent` 10, `accent` 10, `textDim` 9, `surface` 8, `selection` 4, `error` 4, `background` 4. The 60/30/10 split holds: `accent` is under 10 references and the base is `background` and `surface`.
- `accent` consumers (code vs the closed list):
  - Allowed: "+" tint (`glass/GlassSurface.kt:93`), `ScreensMenu` marker (`ScreensMenu.kt:170`), switches (`EntryComposer.kt:185`, settings), `ConfirmButton` (`EntryComposer.kt:204`), filter dot (`ActionRail.kt:121`), loading bar (`AppRoot.kt:244`).
  - **Violation:** `RitualScreen.kt:252`, "Salir" text in accent (see Top 3 #1).
  - The swatch ring and the settings segment exist per `SettingsScreen.kt` (ring in the accent, selected segment uses `selection`, ADR-174 item 55).
- `error` has 4 uses, within "Borrar" and error indications. `warning` has 2 uses (`MalformedBadge`, banners).
- WARNING: see Top 3 #3 on the `primary`, `secondary` and `tertiary` mapping to accent.
- Phase 8 input: legibility of tag colors as text in the light theme (ADR-174 item 56) and the three sub-4.5:1 roles (Q5).

### Pillar 4: Typography (3/4)
- Strength: `Type.kt` matches spec 01 §5 exactly for `titleLarge` 22/28, `bodyLarge` 16/24, `labelLarge` 14/20 weight 500, `bodySmall` 12/16 and `labelMedium` 12/16 weight 500. `FontFamily.Default` is used (ADR-023). No `fontSize`, `FontWeight` or `.sp` literals are used outside `Type.kt`, so there is no ad hoc type.
- Usage counts: `bodyLarge` 25, `labelLarge` 27, `bodySmall` 5, `labelMedium` 4, `titleLarge` 4, `titleMedium` 1, `bodyMedium` 1.
- WARNING: the two stray styles (see Top 3 #2) make 6 distinct text styles where the spec approves 5. The sizes stay inside the 4-size set, and the weights stay at 400 and 500.
- Uppercase for tag chips is applied in the chip, as `Type.kt` documents. This is fine.

### Pillar 5: Spacing (4/4)
- Tokens match ADR-104 (`theme/Tokens.kt`): 4, 8, 12, 16, 24, 32 dp, with radii 8, 12, 16 and 28 dp. Row, sheet and surface shapes use `Radii.*` through `DotmarkShapes`.
- `dp` literals across `ui/`: 48 dp ×20 (targets), 8 dp ×5, 2 dp ×5, 24 dp ×5, 1 dp ×4, 12 dp ×3, 4 dp ×2, 32 dp ×2, 28 dp ×2, 16 dp ×2, 56 dp ×1 ("+"), 560 dp ×1 (the "Ver qué pasó" cap, ADR-173), 320 dp ×1 (menu cap), 36 dp ×1 (swatch inside a 48 dp target). All are multiples of 4, or declared exceptions, or 1 and 2 dp strokes. There are no arbitrary off-grid values.
- Touch targets: `heightIn(min = 48.dp)` is applied on rows, rail buttons, ritual buttons and "Salir". The empty-text task keeps 48 dp (ADR-165).
- Remaining check, device only: the bottom padding that keeps content clear of the "+" and rail (ADR-170), and the 200% font behavior (backstop item).

### Pillar 6: Experience Design (3/4)
- Strength, coverage found in code:
  - Hide on scroll: `HideOnScrollState` with the 8 dp threshold, direction reset, `onPostFling` reveal (ADR-166) and always visible when the list cannot scroll (`layout/HideOnScroll.kt`).
  - Rubber-band overscroll on the list node only (`motion/RubberBandOverscrollEffect.kt`).
  - Reduce motion: honored in `Springs.kt`, `Shell.kt` (fade), `GlassSheet.kt` and the overscroll effect.
  - Swipe: custom `AnchoredDraggable` row with TalkBack `customActions` (`SwipeRow.kt:227`), undefined directions without an anchor, and the ADR-163 cancel on fold.
  - Undo stack with `UndoSnackbar`, the discarded-undo message path, the "Ver qué pasó" panel and the permanent read-only banner.
  - Distinct state screens: first use, no permission, file not found, read/write error, loading as a 2 dp bar.
  - Optimistic rollback and a confirm button disabled while empty or writing.
- WARNING (spec 14 §7): the criteria for hide-on-scroll, 1/3-2/3 panes, the inner screen, continuity and left-handed mode are unchecked. The panes and left-handed mode are Phase 5 and are out of scope. The hide-on-scroll criterion is implemented and unit-tested, but unchecked pending device feel, so it is unproven here.
- WARNING: `ActionRail` and `AddButton` carry `Role.Button` and a description, but the 14 swatches and stepper have no spoken name (see Pillar 2). Both are accepted decisions.
- WARNING: the loading state in the ritual shows only "Salir" with no card or indicator (ADR-175 item 66). It is accepted, but the screen looks blank for the duration of the load.
- Unproven (the contract declares them backstop device checks): smooth scrolling on the ~1,000-line file, stable row keys across a write, long `.sync-conflict` names wrapping, and 48 dp targets at 200% font. No screenshot or on-device evidence exists, so these are not scored as met.
- No registry audit applies (no `components.json`, Tool: none). Haze 1.7.2 is the only third-party UI dependency and was approved in ADR-076.

---

## Phase 8 Input (deferred, not scored as Phase 4 failures)

| Item | ADR | Observation |
|------|-----|-------------|
| Rows flush, no gap between them or before the recent-done block | 171 (28) | Check row separation and density on device |
| No enter/exit motion for the notice, banner and "Ver qué pasó" panel | 172 (38) | They pop in and out; add spring transitions |
| Sheet motion (scale 0.8 from bottom center, composer from the "+" corner) | 173 (48) | Tune the origin, scale and the unfolded width |
| Tag legibility in the filter sheet on the light theme | 174 (56) | Outlined chip and `type.label` header in the tag color |
| Ritual swipe background corners (`radius.row` behind a `radius.sheet` card) | 175 (64) | Mismatched corners during a swipe |
| Settings "glass full screen" is one square-cornered surface with nothing behind it to blur | 176 (69) | Decide the real treatment |
| Disabled "+" keeps its accent tint with a `textDim` icon | 177 (86) | Consider a desaturated disabled tint |
| State card has no max width unfolded and no scroll at a very large font | 177 (92) | Add a cap and a scroll fallback |
| Material Symbols vs `Canvas` icons | UI-SPEC | Check glyph fidelity |
| Contrast: dark `textDim` 4.44:1, light `textSecondary` 4.37:1, light `textDim` 2.83:1 | Q5 | Revisit per the Phase 8 verification |
| Ritual decision buttons have no fill or accent | 175, 177 | Evaluate the affordance on device |
| Time picker dial look (neutral roles) | 176 (78) | Visual polish |
| Swipe threshold 40%, press 0.96 and the hide threshold 8 dp | UI-SPEC Q3 | Tune in the device feel run |

---

## Files Audited
`ui/theme/*` (Tokens, Type, Color, Theme); `ui/glass/*` (GlassBackend, GlassSurface, Native, Haze, NoBlur); `ui/motion/*`; `ui/layout/*` (Shell, ActionRail, AddButton, ScreensMenu, HideOnScroll); `ui/components/*` (TaskRow, NoteRow, SwipeRow, StateIndicators, TagChip, MalformedBadge, Banner, UndoSnackbar, DiscardPanel, SectionHeader, ShowAllButton); `ui/lists/*`; `ui/sheets/*`; `ui/filter/*`; `ui/ritual/*`; `ui/settings/*`; `ui/states/*`; `ui/AppRoot.kt`. Contract sources: `04-UI-SPEC.md`, `.spec/01-design.md`, `.spec/14-foldable-layout.md`, `.spec/decisions.md` (ADR-160..178).
