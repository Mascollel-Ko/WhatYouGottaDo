# Shared exercise search and program editor scrolling (2026-12-08)

Base: 8f4ce97d. No training generator, metadata schema, approval, save or progression semantics changed.
- Shared exercise picker and management search: NAME (default), EXACT (case/whitespace insensitive full name), ALL (names and existing searchable metadata), result refinement with AND between primary and refine query. Name priority exact, prefix, contains, then metadata-only; stable original order within ties.
- Stored names and displayed localized names; custom names retained. Existing historic calendar search remains unchanged.
- Existing nine facets, contextual candidate counts under other selected facets, zero-count selected conditions removable. Same-muscle role constraints maintained. Program and Legacy pickers receive runtime metadata maps.
- Picker uses bounded full-height dialog with one lazy list and fixed close action. Generated program editor uses one lazy list with stable exercise row IDs and hoisted preview controls/dialog state. Fixed save/draft/cancel below list, IME padding and bottom spacing; scrollable individual set dialogs for generated and Legacy editors.
- Added matcher, UI and source contract regression tests. CI and physical device narrow screen/IME validation pending; local Gradle not available in this editing session.

## CI regression follow-up
First CI compiled but failed 13 layout tests (one shared review test and all twelve program preview layout matrix methods). The old fixtures wrapped the new vertically scrolling LazyColumn in a second unbounded vertical scroll. Updated the fixtures to provide a bounded viewport, and explicitly scroll to the keyed selector/exercise row before checking the existing assertions. Retained all assertions, all 12 matrix cases, and the complete CI suite. Device matrix uses the same bounded fixture and scrolls to the generated selector row. No production code or unrelated tests removed in this follow-up.
