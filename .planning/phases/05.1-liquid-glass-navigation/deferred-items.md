## Deferred Items

- Flaky under load: `NavPaneTest#theWhatHappenedPanelMakesThePanelInert` timed out once in a `waitFor` (10 s) during 05.1-03; it passed 3 of 3 runs alone and in the next combined run
  status: open
  **What:** the test rewrites the journal from outside the app and waits for the discard notice; under a loaded JVM the 10 s poll can expire. Not caused by 05.1-03 (the inline filter does not touch that path).
- Flaky: `SettingsViewModelTest` (`pickingAValidEmptyMarkdownSwitchesToItAndLoadsAnEmptyModel`, `aResolvedPrimaryDocumentIdMapsToTheStorageRoot`) failed once with "Dispatchers.Main is used concurrently with setting it" in a full-suite run during 05.1-03; the clean rerun (`--rerun-tasks`) was 1237/1237 green
  status: open
  **What:** a coroutine from an earlier Robolectric test can still touch `Dispatchers.Main` when this class calls `Dispatchers.setMain`. Not caused by 05.1-03.
- Flaky once: `ListSlideTest#changingToAnEmptyCanceladasSlidesInItsEmptyState` read 1 title instead of 2 at 100 ms into the slide in one combined run during 05.1-07; it passed 3 of 3 runs alone (`--rerun-tasks`) and 2 of 2 combined runs, and in the full gate
  status: open
  **What:** the case counts both lists mid-slide on a paused clock after `runOnUiThread`; the timing of the first frame can vary under load. Nothing in 05.1-07 touches the list slot or its transition.
- Left-handed: the Configuración and Filtros circles float over the start of the rows under the title (8 to 60 dp from the left edge, 52 to 168 dp from the list top), where a task row has its "Marcar como hecha" circle, so a row scrolled under them cannot take that tap there
  status: open
  **What:** spec 17 §3.6 gives the row text a 64 dp inset on the thumb side (mirrored to the start when left-handed, UI-SPEC) but says nothing about the row's check circle, which sits at the row start. Found in 05.1-07 (`LeftHandedTest#leftHandedUndoNoticeSitsRightOfThePlusStack` now taps a task below the circles). For the list-margin plan (NAV-23) and the device review: decide whether the start inset should also clear the check circle when left-handed, or accept it as the floating-control trade-off (the row can be scrolled). Not decided here (CLAUDE.md rule 6).
  **Update 05.1-08:** the section capsule now does the same lower down: left-handed it covers 8 to 60 dp from the left edge over its 208 dp height, 12 dp above the "+" (on the 470 dp test window, 178 to 386 dp). On that window no task circle is left uncovered on the start side, so `LeftHandedTest#leftHandedUndoNoticeSitsRightOfThePlusStack` activates the first task's circle through its click action (as TalkBack does) instead of a touch. Still undecided, for 05.1-11 and the user.
