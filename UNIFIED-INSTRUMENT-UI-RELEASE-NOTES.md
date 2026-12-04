# develop.uganda 287.20 • Unified Instrument UI

- Extends the flat dark-blue instrument language from Camera and Workflow Settings to every ordinary app page.
- Gives ordinary-page actions one compact 11sp outlined control style: dark/transparent surfaces, thin rules, small radius, mode accent for selected/primary state, and red only for destructive state.
- Keeps button behavior and touch targets intact while removing Android elevation, shadow and raised consumer-button treatment.
- Normalizes page titles, section labels, prose and telemetry through the existing compact type steps; numeric values remain tabular/monospace.
- Moves the hub field-status owner into a dedicated footer row. It no longer floats over or hides workflow content on phones, wide windows or Fold panes.
- Keeps the compact CAMERA, WORKFLOW and DISPLAY routes, adaptive two-pane pages, dialog typography and shared mode accent system.
- Leaves CameraX, RootEncoder, capture profiles, exposure, telemetry acquisition, preview surfaces, CLEAN masters and camera transport unchanged.

Verification is gated by source contracts, compilation, unit tests and all 31 bounded API 35 device tests. The added test opens the Hub plus both Settings pages, checks shared outlined action chrome and confirms the hub footer cannot overlap page content.
