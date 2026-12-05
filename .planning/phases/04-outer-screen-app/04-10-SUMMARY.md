---
phase: 04-outer-screen-app
plan: 10
subsystem: ui
tags: [compose, rows, swipe, anchored-draggable, haptics, accessibility, robolectric]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-03 theme tokens (DotmarkColors, Spacing, Radii, typography); 04-04 Springs, motionSpring, LocalHaptics, HapticMoment
provides:
  - StateIndicator (five task states in a 48 dp target, CHECK haptic), ArrowForwardIcon and CancelIcon
  - TagChip and TagChipRow (uppercase chips, wrapping FlowRow)
  - MalformedBadge (Formato incorrecto plus a 48 dp Corregir action)
  - TaskRow and NoteRow (shared EntryRowContainer and EntryBody, rowIndent cap at 3 levels)
  - SwipeAction, SwipeDirections, swipeDirectionsFor, SwipeRow, SwipeBackground
affects: [04-11, 04-12, 04-13, 04-14, 04-15, 04-16]

actuals:
  tokens: 13500
  tasks: 3
  commits: 6
plan_head_before: 34c2f6b43ce3a90b3692f21c28169d3a01d10c85
plan_head_after: 3b9caaf237e7cf7161a17206afb94b4aa329e2ca

tech-stack:
  added: []
  patterns:
    - "Swipe rules live in anchors: DraggableAnchors holds Settled plus a Right or Left anchor only for the directions swipeDirectionsFor lists, so an unlisted direction cannot move the row, draw a background, vibrate or call back"
    - "A custom FlingBehavior settles by position only (offset >= 40% of the anchor), ignoring release velocity, and applies spring positions absolutely because scrollBy clamps to the anchors"
    - "SwipeRow keeps one composable structure for every kind (the draggable modifier is toggled in the chain), so a row that changes state keeps its content composition and the circle transition still animates"
    - "Icons are drawn with Canvas inside the project; no icon dependency was added"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/StateIndicators.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/TagChip.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/MalformedBadge.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/TaskRow.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/NoteRow.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/SwipeRow.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/RowsTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SwipeRowTest.kt
  modified: []

key-decisions:
  - "The 40% threshold is decided by position only; a fast flick released below 40% springs back (the plan's truth says below 40% calls nothing)"
  - "haptic.migrate plays only when the committed action is MIGRATE (as the plan states); UNMIGRATE, CANCEL and UNCANCEL play only haptic.swipeThreshold; TalkBack custom actions play no haptic"
  - "Rows draw their indentation inside the row surface (the fill spans the full width, content shifts 24 dp per level, capped at 72 dp), so the swipe background lines up with the row"

requirements-completed: []

coverage:
  - id: D1
    description: "Every task state has its spec 01 section 7 indicator in a 48 dp target with the accessible description (Marcar como hecha, Marcar como pendiente on done); tapping calls back once and plays one CHECK haptic; notes and malformed entries draw no indicator"
    requirement: "ACT-01"
    verification:
      - kind: unit
        ref: "RowsTest#pendingIndicatorIsDescribedTappableAndVibratesOnce, #doneIndicatorOffersToMarkPending, #migratedCancelledAndUnknownIndicatorsOfferToMarkDone, #unknownIndicatorShowsAQuestionMark, #noteAndMalformedKindsDrawNoIndicator"
        status: pass
    human_judgment: true
    rationale: "Glyph appearance (circle, check, arrow, stripe, question mark) is drawn with Canvas and judged on the device in plan 04-19; tests prove description, target size, callback and haptic only"
  - id: D2
    description: "TaskRow and NoteRow: body tap opens edit and never the circle, done and cancelled text is dim and struck through, malformed shows the badge instead of the indicator, an empty row keeps 48 dp with no placeholder, chips then date sit below the text, indent is 24 dp per level capped at 72 dp, long text is not truncated"
    requirement: "VIEW-03"
    verification:
      - kind: unit
        ref: "RowsTest#pendingRowTextOpensEditAndNotTheCircle, #donePendingAndCancelledRowsDifferInStrikethrough, #contextRowKeepsItsOwnStateStyle, #malformedRowShowsTheBadgeInsteadOfTheIndicator, #noteRowHasNoIndicatorAndItsTextOpensEdit, #emptyTextTaskRowKeeps48dpAndShowsNoPlaceholder, #chipsSitBelowTheTextAndTheDateBelowTheChips, #childrenIndent24dpPerLevelCappedAtThreeLevels, #longTextWrapsAndIsNeverTruncated"
        status: pass
    human_judgment: true
    rationale: "Robolectric measures glyphs with no width, so real wrapping of a 300-character entry is only proven structurally (soft wrap on, no line limit, no ellipsis); the visual wrap is checked on the device in plan 04-19"
  - id: D3
    description: "Tag chips render uppercase on radius.chip with the tag color and wrap under the text"
    requirement: "TAG-01"
    verification:
      - kind: unit
        ref: "RowsTest#tagChipsAreUppercase, #chipsSitBelowTheTextAndTheDateBelowTheChips"
        status: pass
    human_judgment: true
    rationale: "TAG-01 also covers tag extraction and union (other plans); this plan delivers only the chip display"
  - id: D4
    description: "swipeDirectionsFor follows D-06 for every kind; anchors exist only for listed directions so unlisted swipes do not move the row, vibrate or call back (ADR-137, T-04-18)"
    requirement: "ACT-02"
    verification:
      - kind: unit
        ref: "SwipeRowTest#directionsFollowD06ForEveryKind, #aDirectionWithoutAnchorNeverSettlesThere, #doneRowHasNoAnchorsSoNothingMovesVibratesOrCallsBack, #migratedRowOnlyUnmigratesToTheRight, #cancelledRowOnlyUncancelsToTheLeft"
        status: pass
    human_judgment: false
  - id: D5
    description: "Threshold at 40% of the row width: below it the row springs back and calls nothing, at or past it onSwipe is called once (MIGRATE, UNMIGRATE, CANCEL or UNCANCEL by state); swipeThreshold haptic once per crossing and migrate haptic on MIGRATE"
    requirement: "ACT-03"
    verification:
      - kind: unit
        ref: "SwipeRowTest#thresholdIsFortyPercentOfTheRowWidth, #rightSwipePastTheThresholdMigratesOnceWithHaptics, #rightSwipeBelowTheThresholdSpringsBackAndCallsNothing, #leftSwipeCancelsOnlyPastTheThreshold, #unknownRowSwipesLikeAPendingOne, #pendingRowFollowsTheFingerAndReturnsWhenReleasedEarly, #thresholdHapticFiresOncePerCrossing"
        status: pass
    human_judgment: true
    rationale: "40% is the UI-SPEC default and is tuned on the device in plan 04-19; the feel of the spring and the background are not asserted by tests"
  - id: D6
    description: "A note or malformed row between two swipeable rows has no anchors: a horizontal drag moves nothing and calls nothing; pending and unknown rows expose Migrar and Cancelar as TalkBack custom actions, other rows none"
    requirement: "NOTE-03"
    verification:
      - kind: unit
        ref: "SwipeRowTest#noteAndMalformedRowsBetweenSwipeableRowsAreNotDraggable, #pendingRowExposesMigrarAndCancelarAsCustomActions, #rowsThatDoNotMigrateOrCancelExposeNoCustomActions"
        status: pass
    human_judgment: false

duration: 33 min
completed: 2026-12-05
---

# Phase 4 Plan 10: Row components and D-06 swipe Summary

**Row components for every entry state plus a SwipeRow on foundation AnchoredDraggableState whose anchors exist only for the D-06 directions, with a position-only 40% settle, threshold and migrate haptics, a revealed background and TalkBack custom actions.**

## Performance

- **Duration:** 33 min
- **Started:** 2026-12-05T17:44:00Z (approximate)
- **Completed:** 2026-12-05T18:17:17Z
- **Tasks:** 3 (each as a RED test commit then a GREEN feature commit)
- **Files created:** 8 (6 components, 2 test classes)

## Accomplishments

- `StateIndicator` draws pending (outlined `overlay` circle), done (filled `stateDone` circle with check, animated with `spring.bouncy`), migrated (`arrow_forward` in `stateMigrated`), cancelled (circle with a stripe in `stateCancelled`) and UNKNOWN (circle with "?") inside a 48 dp target, with "Marcar como hecha" or "Marcar como pendiente" (done) and one CHECK haptic per tap.
- `TagChip`/`TagChipRow` (uppercase with `Locale.ROOT`, `radius.chip`, `onAccent` content, FlowRow with `space.sm` gaps) and `MalformedBadge` ("Formato incorrecto" in `warning` plus a 48 dp "Corregir").
- `TaskRow` and `NoteRow` share one container and body: `radius.row` surface, wrapping text never truncated, chips then the date label below, 48 dp minimum height, indent 24 dp per level capped at 72 dp. Done and cancelled text is `textDim` with a line through it; malformed shows the badge instead of the indicator; notes have no indicator and no gesture besides the body tap.
- `SwipeRow` builds `DraggableAnchors` with `Settled = 0` plus `Right = width` only when `swipeDirectionsFor` gives a right action and `Left = -width` only for a left action. A custom `FlingBehavior` settles by position only (40% of the width) with `spring.bouncy`; the action runs once when the row settles away from rest, then the row animates back. `haptic.swipeThreshold` fires each time the drag reaches the threshold, `haptic.migrate` when the action is MIGRATE. `SwipeBackground` draws `stateMigrated` with the arrow or `stateCancelled` with the cancel icon, brightening and scaling the icon past the threshold, only for an anchored side.
- Pending and UNKNOWN rows expose "Migrar" and "Cancelar" as TalkBack custom actions that call `onSwipe(MIGRATE)` and `onSwipe(CANCEL)`.
- Mutation checks on SwipeRowTest: changing the threshold fraction to 0.2 fails 4 tests, and giving every row both anchors fails the migrated and cancelled tests.

## Task Commits

1. **Task 1: State indicators, tag chips, malformed badge**
   - RED `1dc548c` test(04-10): add failing RowsTest for indicators, tag chips and malformed badge
   - GREEN `eb77f98` feat(04-10): add state indicators, tag chips and malformed badge
2. **Task 2: TaskRow and NoteRow**
   - RED `23438ac` test(04-10): add failing TaskRow and NoteRow tests
   - GREEN `693b432` feat(04-10): add TaskRow and NoteRow
3. **Task 3: SwipeRow with D-06 anchors**
   - RED `a8a3abc` test(04-10): add failing SwipeRowTest for D-06 anchors and thresholds
   - GREEN `3b9caaf` feat(04-10): add SwipeRow with D-06 anchors, threshold haptic and background

RED commits contain tests only (the build fails on unresolved references), as in plans 04-09 and earlier.

## Verification

- `./gradlew :app:testDebugUnitTest --tests '*RowsTest*'`: 16 tests, 0 failures (acceptance needed 5 after Task 1 and 11 after Task 2).
- `./gradlew :app:testDebugUnitTest --tests '*SwipeRowTest*' --tests '*RowsTest*'`: 31 tests, 0 failures (SwipeRowTest 15, acceptance needed 6).
- `./gradlew :core:test :app:testDebugUnitTest`: exit 0.
- Acceptance greps: `Marcar como hecha` in StateIndicators.kt (1), `Formato incorrecto` in MalformedBadge.kt (2), `fun TaskRow` (1), `fun NoteRow` (1), `fun swipeDirectionsFor` (1), `AnchoredDraggableState` in SwipeRow.kt (4).

## Decisions Made

- Position-only settle: the plan's truths say a swipe released below 40% calls nothing, so the default foundation fling (which jumps to the next anchor above 125 dp/s regardless of position) was replaced by `ThresholdFlingBehavior`. Release velocity only seeds the spring when it points toward the target.
- Spring positions are applied absolutely (`scrollBy(value - state.offset)`): summing spring deltas let a spring overshoot against a missing anchor push a migrated or cancelled row 19 dp in the forbidden direction, which the SwipeRowTest cases for those states caught before the commit.
- Indentation is drawn inside the row surface so the swipe background matches the row.
- No new ADR was written: the 40% threshold, 48 dp targets, 24 dp indent and 3-level cap are the UI-SPEC defaults already recorded; the open questions below stay unrecorded until the user answers.

## Deviations from Plan

None - plan executed exactly as written. (Test-only adjustment, not a deviation: Robolectric measures glyphs with zero width, so `longTextWrapsAndIsNeverTruncated` asserts the layout input (soft wrap, no line limit, no ellipsis, no overflow) instead of `lineCount > 1`.)

## Open questions for the user

Nothing below blocks this plan; each was implemented in the most conservative way the plan names, or left out.

1. **Accessibility alternatives for un-migrate and un-cancel.** The plan and UI-SPEC expose "Migrar" and "Cancelar" only on pending/UNKNOWN rows. A `[>]` row (right swipe un-migrates) and a `[-]`/`[/]` row (left swipe un-cancels) therefore have no TalkBack custom action. Not added (no label text is specified). Should they get actions, and with which labels?
2. **Fold/unfold or window-size change during a swipe.** UI-SPEC says it "cancels the gesture without writing (spec 14 section 6)". This plan's tasks do not cover it; anchors do follow the new width, but an in-flight gesture is not explicitly cancelled. Which plan owns it (the screen layout plans 04-11 to 04-16, or the device run 04-19)?
3. **Cancelled indicator and cancel icon shape.** Specs say "circle with a stripe" without orientation. A horizontal stripe is drawn (matches `[-]`), also used as the swipe-background cancel icon; `[/]` is drawn the same. Keep, or use a diagonal stripe?
4. **Indentation and malformed layout.** Indentation shifts content inside a full-width surface rather than shifting the whole card; the malformed badge stacks above the text because it is too wide to sit beside the text in the indicator slot. Both are layout choices the specs leave open ("indentados", "en lugar del indicador"); to confirm in the 04-19 device run.
5. **Haptics beyond the table.** Spec 01 section 8 lists `haptic.migrate` for migrate only, so UNMIGRATE, CANCEL, UNCANCEL and the TalkBack custom actions give no commit haptic (the threshold haptic still fires on drags). Confirm.
6. **Empty date label and empty text.** An empty `dateLabel` draws nothing (no line, no placeholder); an empty-text row draws no `Text` node. Confirm no placeholder date or text is wanted.

## Requirements

`requirements-completed` is empty on purpose. ACT-01..ACT-04, NOTE-03, TAG-01 and VIEW-03 name behavior that needs the use cases, lists, edit sheet and undo notice (plans 04-11 to 04-17); this plan delivers only the row and swipe components they use, so none is fully delivered on its own and REQUIREMENTS.md was not changed.

## Known Stubs

None. The components take their data and callbacks from the caller; none renders mock or empty data by default.

## Threat Flags

None. T-04-18 (swipe tampering) is mitigated: no anchor for unlisted directions, a 40% position threshold, and SwipeRowTest proves no callback below the threshold or in unlisted directions.

## Self-Check: PASSED

- Created files exist: the six components under `app/src/main/java/dev/tonatiuham/dotmark/ui/components/` and `RowsTest.kt`, `SwipeRowTest.kt` under `app/src/test/java/dev/tonatiuham/dotmark/ui/`.
- Commits `1dc548c`, `eb77f98`, `23438ac`, `693b432`, `a8a3abc`, `3b9caaf` are ancestors of HEAD; `git rev-list --count 34c2f6b..HEAD` was 6 before this SUMMARY commit.
- No file deletions in any task commit; `.planning/state.json` was not staged.
