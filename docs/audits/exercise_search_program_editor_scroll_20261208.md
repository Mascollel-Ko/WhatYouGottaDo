# Shared exercise search and program editor scrolling (2026-12-08)

Base: 8f4ce97d. No training generator, metadata schema, approval, save or progression semantics changed.
- Shared exercise picker and management search: NAME (default), EXACT (case/whitespace insensitive full name), ALL (names and existing searchable metadata), result refinement with AND between primary and refine query. Name priority exact, prefix, contains, then metadata-only; stable original order within ties.
- Stored names and displayed localized names; custom names retained. Existing historic calendar search remains unchanged.
- Existing nine facets, contextual candidate counts under other selected facets, zero-count selected conditions removable. Same-muscle role constraints maintained. Program and Legacy pickers receive runtime metadata maps.
- Picker uses bounded full-height dialog with one lazy list and fixed close action. Generated program editor uses one lazy list with stable exercise row IDs and hoisted preview controls/dialog state. Fixed save/draft/cancel below list, IME padding and bottom spacing; scrollable individual set dialogs for generated and Legacy editors.
- Added matcher, UI and source contract regression tests. CI and physical device narrow screen/IME validation pending; local Gradle not available in this editing session.
