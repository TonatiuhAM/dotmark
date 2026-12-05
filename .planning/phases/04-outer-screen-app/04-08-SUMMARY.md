---
phase: 04-outer-screen-app
plan: 08
subsystem: domain
tags: [tags, filter, group-by-tag, tag-colors, ritual-queue, kotlin, spec-09, spec-10]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-02 ADR-146, ADR-150, ADR-151, ADR-152; 04-03 Accent; 04-06 EntryRow, ProjectedList and Projections
  - phase: 03-file-sync
    provides: JournalModel.effectiveTagsOf, childrenOf, dateOf, isFirstLevel
provides:
  - Combiner, TagFilter (isActive, matches, prunedTo), applyFilter (domain/tags)
  - availableTags(model) sorted alphabetically with plain String order over uppercase names
  - TagSection, groupByTag(list, order) with section-prefixed row keys
  - tagAccent(name) over Accent.entries with floorMod of the uppercase Locale.ROOT hash
  - RitualCard, ritualQueue(model, today) (domain/ritual)
affects: [04-12, 04-14, 04-15, 04-16]

actuals:
  tokens: 7460
  tasks: 2
  commits: 2
plan_head_before: c6ab98a79151a6b108142e917850dd7c40bc69d6
plan_head_after: cd31629f5ee1b1209884bdf6900244bf334ac939

tech-stack:
  added: []
  patterns:
    - "Filter and group-by-tag share one keepRows rule: seeds are the non-context rows that satisfy the predicate, their ancestors already in the list stay as isContext rows, everything else is dropped"
    - "Ritual cards are recomputed from the model on every call and share one RowFactory so keys are unique across cards and their children"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/TagFilter.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/TagGrouping.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/TagColors.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/AvailableTags.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/ritual/RitualQueue.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/RitualTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt

key-decisions:
  - "No new ADR: every behavior implements ADR-085, ADR-092, ADR-093, ADR-146, ADR-150, ADR-151 and ADR-152 as recorded by plan 04-02"

requirements-completed: []

coverage:
  - id: D1
    description: "TagFilter combines included tags with AND or OR and excluded tags, on effective tags, case-insensitively; an inactive filter keeps every row (TAG-02)"
    requirement: "TAG-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt#includedTagsCombineWithAndOrAndExcludedTagsRemoveRows"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt#aMatchingChildUnderANonMatchingParentBringsTheParentAsAContextRow"
        status: pass
    human_judgment: false
  - id: D2
    description: "availableTags is alphabetical and distinct, and a vanished tag leaves the list and is pruned from the filter (TAG-01)"
    requirement: "TAG-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt#aTagLeavesTheListAndTheFilterWhenTheLastEntryCarryingItDisappears"
        status: pass
    human_judgment: false
  - id: D3
    description: "groupByTag gives one section per tag plus sin tag last, an entry with several tags in each section, keys prefixed by section (TAG-03, NOTE-03)"
    requirement: "TAG-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt#groupByTagGivesOneSectionPerTagThenSinTagWithMultiTagRowsInEach"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt#groupingNotasKeepsTheNewestFirstOrderInsideEachSection"
        status: pass
    human_judgment: false
  - id: D4
    description: "tagAccent derives the same Accent from the uppercase name for every case variant (TAG-03)"
    requirement: "TAG-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt#aTagColorIsDerivedFromTheUppercaseNameSoCaseVariantsShareIt"
        status: pass
    human_judgment: false
  - id: D5
    description: "ritualQueue holds first-level PENDING and UNKNOWN tasks dated strictly before today, newest first then file order, with each card listing its child entries (RIT-01)"
    requirement: "RIT-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/RitualTest.kt#theQueueHoldsEarlierFirstLevelPendingTasksNewestDayFirstWithFileOrderInsideADay"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/RitualTest.kt#aSubtaskIsListedOnItsParentsCardWithItsStateAndNotAsACardOfItsOwn"
        status: pass
    human_judgment: false

duration: 3min
completed: 2026-12-05
---

# Phase 4 Plan 08: Tag and ritual logic Summary

**Pure tag filter (Y/O/NO over effective tags with ADR-146 context rows), alphabetical available-tag list with pruning, group-by-tag with sin tag last, hash-derived tag accents and the ritual queue of earlier first-level PENDING and UNKNOWN tasks, with 36 JVM tests.**

## Performance

- **Duration:** about 3 min of active work
- **Started:** 2026-12-05T17:57:00Z
- **Completed:** 2026-12-05T17:59:48Z (code commits; SUMMARY follows)
- **Tasks:** 2
- **Files:** 7 created, 1 modified

## Accomplishments

- `applyFilter` evaluates every row by its effective tags (`EntryRow.tags` already holds them from core), keeps projection order, and re-adds the ancestors of a kept row as `isContext` rows. A projection context row with no kept descendant is dropped.
- `groupByTag` reuses the same rule per section, so a child whose parent is outside the section brings the parent as a context row. Sections follow the order passed in (the caller passes `availableTags`), "sin tag" (tag null) is last, empty sections are omitted, and keys become `TAG/key` (`sin tag/key`).
- `availableTags` takes the own tags of every Task and Note of the current model, uppercased, distinct, sorted with plain `String.compareTo` (locale-free, ADR-151). `TagFilter.prunedTo` removes included and excluded tags that no longer exist.
- `tagAccent` is `Accent.entries[floorMod(NAME.uppercase(Locale.ROOT).hashCode(), 14)]`; a test covers a negative hash.
- `ritualQueue` selects first-level tasks in state PENDING or UNKNOWN whose `dateOf` is strictly before `today`, orders by `LocalDate` descending then line index, and builds each `RitualCard` with its direct child entries (any kind, own state, depth from `depthOf`). Nothing is stored.

## Task Commits

1. **Task 1: Filter, available tags with pruning, group-by-tag and tag colors** - `f73c7ca` (feat)
2. **Task 2: Ritual queue with cards** - `cd31629` (feat)

**Plan metadata:** the commit that adds this SUMMARY, STATE.md and ROADMAP.md (docs: complete plan)

## Decisions Made

None new. The 04-02 answers were all option A and are encoded as recorded: ADR-146 (effective tags and parent context rows), ADR-151 (alphabetical, `Locale.ROOT`, "sin tag" last), ADR-152 (UNKNOWN joins the queue), ADR-150 (card shows its child entries in their own state). The plan's expectations needed no change.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] `Projections.RowFactory` made `internal`**
- **Found during:** Task 2
- **Issue:** A `RitualCard` needs a key and child `EntryRow`s built with the same key scheme as list rows; `RowFactory` was `private` to `Projections.kt`, which is not in this plan's `files_modified`.
- **Fix:** changed only its visibility (`private class` to `internal class`) and extended its doc comment. The alternative was copying the key and row-building code, which would drift from the projection.
- **Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt`
- **Verification:** `:core:test :app:testDebugUnitTest` exit 0; ProjectionTest unchanged and green.
- **Commit:** `cd31629`

**Total deviations:** 1 auto-fixed (1 blocking). **Impact:** none on behavior.

### Judgment calls to confirm

These are not decided word for word by the specs; each follows the nearest ADR and is a one-line change if the user prefers otherwise.

1. **"Entradas hijas" on the card = direct children (`childrenOf`).** ADR-150 and spec 10 §3 say "todas las entradas hijas". Spec 03 uses "hija" and "nieta" as different things (§3.2 "hija o nieta"), so grandchildren are not on the card. They still travel with the parent when migrated. Switching to the whole subtree is replacing `childrenOf(i)` with `descendantsOf(i)` in `RitualQueue.kt`; `EntryRow.depth` already carries the nesting. Plan 04-16 renders the card.
2. **`availableTags` counts Task and Note entries only.** A `MalformedEntry` (its own tags show as chips on its row) and entries with no date (never shown in any list) are treated as the plan words it: "own tags of every entry", where core's `Entry` is Task or Note. A tag present only on a malformed or undated entry is listed but filters to nothing or to the malformed row only through `EntryRow.tags`. Spec 09 §3.2 does not address either case.
3. **`applyFilter` on Notas adds context rows.** ADR-146 says a matching child whose parent does not match brings its parent as a context row, and spec 09 §3.3 states it without limiting it to the task lists. Notas has no context rows of its own (spec 08, `Projections.notas`), so a filtered Notas list can now show a parent note with `isContext = true`. Spec 08 does not mention the case.
4. **Context rows of the source list are never seeds.** A done parent shown only as context in Pendientes stays in a filtered list solely when a kept descendant needs it.

## Issues Encountered

None. One test expectation of mine was wrong on first run (queue order with a later `today`) and was corrected; no production code changed for it.

## Known Stubs

None.

## Threat Flags

None. T-04-15 is met by construction: `TagFilter` is a plain immutable value with no persistence call anywhere in this plan.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- 04-12 can color chips with `tagAccent`; 04-14 can offer `availableTags(model)` as suggestions; 04-15 can wire `applyFilter`, `prunedTo` and `groupByTag`; 04-16 can drive the ritual from `ritualQueue(model, clock.today())`.
- Requirements TAG-01, TAG-02, TAG-03, RIT-01 and NOTE-03 are advanced here (pure logic) but not marked complete in REQUIREMENTS.md: each also needs UI plans (04-12, 04-15, 04-16) that declare the same IDs.

## Self-Check: PASSED

- FOUND: app/src/main/java/dev/tonatiuham/dotmark/domain/tags/TagFilter.kt, TagGrouping.kt, TagColors.kt, AvailableTags.kt
- FOUND: app/src/main/java/dev/tonatiuham/dotmark/domain/ritual/RitualQueue.kt
- FOUND: app/src/test/java/dev/tonatiuham/dotmark/domain/TagFilterTest.kt (26 tests), RitualTest.kt (10 tests)
- FOUND commits f73c7ca and cd31629 on gsd/phase-03-context
- `./gradlew :core:test :app:testDebugUnitTest` passes
