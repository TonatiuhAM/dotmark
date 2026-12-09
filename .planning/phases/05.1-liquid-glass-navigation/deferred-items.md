## Deferred Items

- Flaky under load: `NavPaneTest#theWhatHappenedPanelMakesThePanelInert` timed out once in a `waitFor` (10 s) during 05.1-03; it passed 3 of 3 runs alone and in the next combined run
  status: open
  **What:** the test rewrites the journal from outside the app and waits for the discard notice; under a loaded JVM the 10 s poll can expire. Not caused by 05.1-03 (the inline filter does not touch that path).
- Flaky: `SettingsViewModelTest` (`pickingAValidEmptyMarkdownSwitchesToItAndLoadsAnEmptyModel`, `aResolvedPrimaryDocumentIdMapsToTheStorageRoot`) failed once with "Dispatchers.Main is used concurrently with setting it" in a full-suite run during 05.1-03; the clean rerun (`--rerun-tasks`) was 1237/1237 green
  status: open
  **What:** a coroutine from an earlier Robolectric test can still touch `Dispatchers.Main` when this class calls `Dispatchers.setMain`. Not caused by 05.1-03.
