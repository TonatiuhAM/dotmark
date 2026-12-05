---
phase: 04-outer-screen-app
plan: 15
subsystem: ui
tags: [compose, tag-filter, group-by-tag, filter-sheet, chip-row, empty-by-filter, adr-146, adr-151, adr-153, adr-158]

requires:
  - phase: 04-outer-screen-app
    provides: "TagFilter, applyFilter, groupByTag, availableTags (04-08), GlassSheet and ConfirmButton (04-14), Shell, ActionRail and the list screens (04-11, 04-12), AppViewModel (04-11..04-14)"
provides:
  - "TagFilterSheet: in-window glass sheet with Incluir and Excluir chip areas, a Y / O segmented control, the Agrupar por tag switch and the Aplicar filtro button (ADR-153)"
  - "ActiveFilterRow: removable chips under the screen title, the Y or O combiner between included tags, NO chips and Quitar filtro"
  - "SectionHeader and LazyListScope.groupedRows: a header per tag plus sin tag, an entry in every one of its sections"
  - "FilterEmptyState: Ninguna entrada cumple el filtro with Quitar filtro"
  - "AppViewModel: ScreenView per screen (in memory only), content (list, sections, filteredEmpty), openFilter, closeFilter, applyView, clearFilter, filterSheet"
  - "The rail Filtrar button exposes the state description Filtro activo while a filter is active"
affects: [04-16 ritual, 04-17 settings, 04-19 device run, 04-21 quick entry]

actuals:
  tokens: 15300
  tasks: 3
  commits: 5

tech-stack:
  added: []
  patterns:
    - "One combine over (projection, overrides, views) on Dispatchers.Default yields ScreenContent; current is derived from it, and AppRoot reads content so list, sections and filteredEmpty always agree"
    - "The stored filter of every screen is pruned to the tags of the file on each Loaded model, and the lists prune on their own too, so a vanished tag never filters the list even for a frame"
    - "groupedRows hands callbacks the row with its projection key (the SECTION/ prefix removed) so the optimistic overrides of a gesture still match"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/TagFilterSheet.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/ActiveFilterRow.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/SectionHeader.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/TagFilterSheetTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/FilterUiTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EntryList.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EmptyStates.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ActionRail.kt
    - .spec/09-tags.md
    - .spec/08-notes.md

key-decisions:
  - "Question (i) is settled by ADR-153: an accent Aplicar filtro button confirms the sheet; nothing is applied on tapping a tag"
  - "A tag is in one area of the sheet only; choosing it in the other area moves it, choosing it again unselects it (set semantics, no duplicates)"
  - "Quitar filtro clears the filter of the screen and leaves its group mode as it is (open question 1)"
  - "The selected Y / O segment uses the selection role, not the accent, because the accent list of the UI-SPEC is closed (open question 6)"

patterns-established:
  - "Filter and group state per screen is a Map of ListScreen to ScreenView in the ViewModel and is never handed to PreferencesStore"
  - "The empty-by-filter state is one more list item under the chip row, never a screen"

requirements-completed: [TAG-01, TAG-02, TAG-03, NOTE-03, STATE-01]

coverage:
  - id: D1
    description: "Filtrar opens the in-window TagFilterSheet; Incluir with a Y / O control, Excluir, Agrupar por tag and Aplicar filtro build exactly the selected TagFilter; a tag is in one area only and tapping it again unselects it"
    requirement: "TAG-02"
    verification:
      - kind: unit
        ref: "TagFilterSheetTest (8 sheet tests), FilterUiTest#filteringPendientesByATagShowsItsRowsAndAChildInheritingItAndMarksTheRail"
        status: pass
    human_judgment: false
  - id: D2
    description: "An active filter shows as removable chips under the title and an accent dot (state Filtro activo) on the rail; removing the chips or Quitar filtro clears it"
    requirement: "TAG-02"
    verification:
      - kind: unit
        ref: "TagFilterSheetTest#theChipRowShowsTheIncludedTagsTheCombinerAndTheExcludedOnes, #removingAChipCallsOnChangeWithoutThatTag, FilterUiTest#removingTheChipsClearsTheFilterAndTheRowsComeBack, #excludingATagHidesItsRowsAndShowsANoChip"
        status: pass
    human_judgment: false
  - id: D3
    description: "Each screen keeps its own filter and group mode in the ViewModel; they are empty and off at every start and nothing is stored"
    requirement: "TAG-02"
    verification:
      - kind: unit
        ref: "FilterUiTest#theFilterBelongsToItsScreenAndComesBackWhenReturning, #aNewViewModelStartsWithNoFilterAndTheGroupModeOffAndNothingWasStored"
        status: pass
    human_judgment: false
  - id: D4
    description: "Group-by-tag shows a SectionHeader per tag in the ADR-151 order with sin tag last; an entry with several effective tags is in each of its sections; the Notas order is kept inside a section; a circle tap in a grouped list still writes"
    requirement: "TAG-03"
    verification:
      - kind: unit
        ref: "FilterUiTest#groupByTagOnNotasListsTheSectionsInOrderWithSinTagLastAndAMultiTagNoteInEachOfItsGroups, #groupByTagOnPendientesShowsHeadersAndACircleTapWritesTheTask, TagFilterSheetTest#theSectionHeaderNamesTheTagOrSinTag"
        status: pass
    human_judgment: false
  - id: D5
    description: "A tag that leaves the file disappears from the sheet and from the chip row on the next model, and the filter becomes inactive"
    requirement: "TAG-01"
    verification:
      - kind: unit
        ref: "FilterUiTest#aTagThatLeavesTheFileDisappearsFromTheChipRowAndTheFilterBecomesInactive, TagFilterSheetTest#aTagThatLeftTheFileIsNotOfferedAndNotKeptInTheAppliedFilter"
        status: pass
    human_judgment: false
  - id: D6
    description: "A filter with zero matches shows Ninguna entrada cumple el filtro with Quitar filtro, on Notas too (not Aún no hay notas); Pendientes keeps the + and the filtered recent-done block"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "FilterUiTest#filteringNotasByATagNoNoteHasShowsTheEmptyByFilterStateAndQuitarFiltroRestoresTheNotes, #pendientesWithNoMatchKeepsThePlusAndTheFilteredRecentDoneBlockBesideTheEmptyByFilterState"
        status: pass
    human_judgment: false
  - id: D7
    description: "Filtering and grouping on Notas apply the same rule as the task screens (NOTE-03)"
    requirement: "NOTE-03"
    verification:
      - kind: unit
        ref: "FilterUiTest (the two Notas tests above)"
        status: pass
    human_judgment: false
  - id: D8
    description: "The sheet, the chips, the segmented control and the section headers look right and are legible in light, dark and the no-blur fallback; the sheet springs from the bottom end"
    verification: []
    human_judgment: true
    rationale: "Visual and motion quality needs the device run (04-19); Robolectric has no real blur, no spring feel and no contrast judgment"

duration: 10min
completed: 2026-12-05
status: complete
plan_head_before: 06f9acea23b9ca7a3f256ef227eb58acccc98aac
plan_head_after: 2b90ec05fa38bab4eb0a2137d6c48e9d16bfa652
---

# Phase 4 Plan 15: Tag Filter and Group-by-Tag Summary

**A per-screen, never-persisted tag filter (Incluir with Y / O, Excluir, "Aplicar filtro" per ADR-153), a removable chip row and rail dot, group-by-tag sections with "sin tag" last, and the empty-by-filter state, on all five entry screens including Notas.**

## Performance

- **Duration:** 10 min
- **Started:** 2026-12-05T20:51:18Z
- **Completed:** 2026-12-05T21:01:00Z
- **Tasks:** 3
- **Files modified:** 12 (5 created, 7 modified)

## Accomplishments

- The filter is a value held per screen in `AppViewModel.views` (a `ScreenView` of `TagFilter` and group flag). It survives a configuration change with the ViewModel and is empty and off at every start; nothing writes it to the preferences (proved by a restart test that also compares the stored settings).
- `AppViewModel.content` is one `combine` over the projection, the optimistic overrides and the views, run on `Dispatchers.Default` (T-04-27). It applies `applyFilter`, then `groupByTag` with the `availableTags` order (ADR-151), prunes the filter to the tags of the file and computes `filteredEmpty`. Pendientes' recent-done block gets the same filter.
- The sheet builds the filter the user selected and confirms only with "Aplicar filtro"; the chip row edits or clears it; the rail dot is also exposed as the state description "Filtro activo".
- `groupedRows` draws a `SectionHeader` per tag and "sin tag" last; a note with two tags is in both sections; gestures in a grouped list still match their optimistic override.
- 537 app tests pass (`:core:test :app:testDebugUnitTest` is green); this plan added 14 (TagFilterSheetTest) and 12 (FilterUiTest). A mutation check (no `applyFilter`, no stored pruning) failed 9 of the 12 UI tests, so they are not vacuous.

## Task Commits

1. **Task 1 RED: failing tests and skeletons** - `5bf0bbf` (test)
2. **Task 1 GREEN: TagFilterSheet, ActiveFilterRow, SectionHeader** - `3c9a5fd` (feat)
3. **Task 2: per-screen filter and group state, grouped lists, empty-by-filter state** - `491b733` (feat)
4. **Task 3: filter and group end-to-end tests** - `01e7f9c` (test)
5. **Spec acceptance ticks (09 and 08)** - `2b90ec0` (docs)

**Plan metadata:** added by the docs commit that carries this summary.

_Note: Task 1 followed RED and GREEN as separate commits (13 of 14 tests failed on assertions against render-nothing skeletons; the 14th, "an inactive filter shows no row", passes trivially by design). Task 3 is tests over code Task 2 already shipped, so its tests were written after the implementation and checked with a mutation run instead of a RED commit._

## Files Created/Modified

See `key-files` above. Outside the plan's `files_modified`: `ui/layout/ActionRail.kt` (the `Filtro activo` state description that Task 3 tells the executor to add if Task 2 has not) and the two spec files (acceptance ticks).

## Decisions Made

- TAG-02, TAG-03 and NOTE-03 are marked complete in REQUIREMENTS.md only through `requirements.ready-ids`, which holds back an ID while another plan that declares it has no SUMMARY. TAG-01 (declared again by 04-21) and STATE-01 (04-18, 04-19, 04-21) stay as they are.
- No ADR is written: everything below that the specs do not settle is an open question (CLAUDE.md rules 3, 4 and 6). Spec 09 stays Aprobado: its left-panel tag list is Phase 5 and "Reconoce uno o varios `$NOMBRE: `" belongs to the parser plans.
- `current` is kept (derived from `content`) so earlier consumers compile; `AppRoot` reads `content` so the list, the sections and `filteredEmpty` never disagree for a frame. `EntriesScreen` got two defaulted parameters (`sections`, `filteredEmpty`), so the direct call in `ListScreensTest` is unchanged.
- The sheet prunes its selection to the tags of the file on apply, and `applyView` prunes again against the current model, so a tag that vanished while the sheet was open is never stored.

## Deviations from Plan

None - plan executed as written. Two notes that are not deviations:

- `ActionRail.kt` is outside `files_modified`, but Task 3 explicitly instructs adding the state description when Task 2 has not; it was added in Task 2.
- `LazyListScope.filterEmptyStateItem` and `FILTER_EMPTY_*` test tags were added next to `FilterEmptyState` (the plan names only the composable).

## Issues Encountered

None. One construction-order trap was avoided on purpose: `_filterSheet` is declared before `sheetOpen`, because a property initializer reads it at construction.

## Open questions for the user

None of these is decided by the specs, the ADRs or the plan text. Each has the conservative behavior noted, which is what is implemented.

1. **Does Quitar filtro also turn the group mode off?** Implemented: it clears only the filter and leaves the group mode. (Spec 09 section 3.4 says the mode "se activa a mano" and says nothing about leaving it.)
2. **How does the user see, and leave, the group mode?** Implemented: the only way to turn it off is the "Agrupar por tag" switch in the sheet; the rail dot and the chip row refer to the filter only, as the plan says. Spec 09 only requires the filter to be visible and removable.
3. **A file with no tags.** Implemented: the sheet shows its labels, empty Incluir and Excluir areas (no copy) and the switch. No text is specified for it.
4. **Labels of the Y / O segments.** Implemented: "Y (todos)" and "O (alguno)" from the plan text. The UI-SPEC copy table lists only "Incluir / Excluir / Agrupar por tag" and "Aplicar filtro". The chip row shows the bare "Y" or "O" between included tags (also from the plan).
5. **How a chip says it can be removed.** Implemented: tapping a chip removes it (click label "Quitar", the same pattern as the chosen tags of the tag field), with no x glyph. A visible removal affordance is not specified.
6. **Accent on the selected Y / O segment.** Implemented: the `selection` role, because the UI-SPEC accent list is closed and names only the settings segments. If the filter segment should carry the accent, the list needs the extra item.
7. **Look of an unselected tag in the sheet and of the section headers.** Implemented: unselected = the chip outlined in the tag color with `textPrimary` text; selected = the normal filled `TagChip`; a header is `type.label` text in the tag color ("sin tag" in `textSecondary`). The legibility of the tag color as text on the light theme is a visual judgment for the device run (04-19).
8. **Where the sheet grows from.** Implemented: the bottom end (`PlusOrigin`), since the rail and the "+" share that corner. The UI-SPEC says "from the origin button" without naming the Filtrar button's point.
9. **Order of the chips in the row.** Implemented: included tags in the order of the filter set (the order of `availableTags` when applied from the sheet), then the NO chips, then "Quitar filtro". No order is specified.

## Self-Check: PASSED

- Created files exist: TagFilterSheet.kt, ActiveFilterRow.kt, SectionHeader.kt, TagFilterSheetTest.kt, FilterUiTest.kt.
- Commits exist on the branch: 5bf0bbf, 3c9a5fd, 491b733, 01e7f9c, 2b90ec0.
- Acceptance greps: SegmentedButton (7), Quitar filtro (3), sin tag (2), applyFilter in AppViewModel (3), Ninguna entrada cumple el filtro (1), `fun LazyListScope.groupedRows` (1), `class FilterUiTest` (1).
- `./gradlew :core:test :app:testDebugUnitTest` exits 0 (537 app tests, 0 failures); `:app:assembleDebug` exits 0.
