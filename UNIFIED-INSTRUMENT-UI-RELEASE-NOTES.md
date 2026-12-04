# develop.uganda 287.30 • Instrument Detail Pass

- Extends the flat dark-blue instrument language from Camera and Workflow Settings to every ordinary app page.
- Gives ordinary-page actions one compact 11sp outlined control style: dark/transparent surfaces, thin rules, small radius, mode accent for selected/primary state, and red only for destructive state.
- Keeps button behavior and touch targets intact while removing Android elevation, shadow and raised consumer-button treatment.
- Normalizes page titles, section labels, prose and telemetry through the existing compact type steps; numeric values remain tabular/monospace.
- Moves the hub field-status owner into a dedicated footer row. It no longer floats over or hides workflow content on phones, wide windows or Fold panes.
- Keeps the compact CAMERA, WORKFLOW and DISPLAY routes, adaptive two-pane pages, dialog typography and shared mode accent system.
- Leaves CameraX, RootEncoder, capture profiles, exposure, telemetry acquisition, preview surfaces, CLEAN masters and camera transport unchanged.

Detail upgrades in V287.30:

- Adds explicit pressed, keyboard-focus, selected and disabled states to the shared outlined controls without adding elevation or consumer-style fills.
- Reduces the drawn height of ordinary actions and search fields while preserving the full 48dp touch target around them.
- Re-applies compact typography and tabular figures when ordinary-page telemetry changes after launch, instead of styling only the first frame.
- Gives measured critical state text the record colour, degraded/warning states the warning colour, and genuinely unknown state text the dim colour.
- Routes styled dialogs through the same thin-outline action language, 13/11/11 type scale, two-pixel radius and zero-elevation surface.
- Keeps every native fallback dialog on the shared dark instrument surface through the application theme.

Verification is gated by source contracts, compilation, unit tests and all 32 bounded API 35 device tests. The added detail test checks state colours, compact dynamic telemetry, outlined dialog actions and the 13/11/11 dialog scale.
