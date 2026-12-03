# develop.uganda 286.30 — General Improvement 2

## One adaptive source per screen

- Every activity now shares one Jetpack WindowManager collector instead of
  opening another physical-fold listener for each adaptive component.
- Window changes are de-duplicated and fanned out to the hub, page, dialog and
  camera presentation listeners together.
- Changing the saved layout or Fold HUD pane reflows the current screen
  immediately; a camera restart is not required.

## Operator-selectable Fold HUD pane

- Camera Settings and Workflow Settings now expose `AUTO`, `LEFT` and `RIGHT`
  Fold HUD placement.
- The same choice is reachable from every existing Display Layout dialog.
- Status, operator deck, recovery/status card and dialogs use the selected
  usable pane while the physical hinge remains empty.
- `AUTO` selects the safest/largest pane. If a manually selected pane is too
  narrow, the app falls back to the usable pane instead of clipping controls.
- Ordinary-phone layouts remain full width.

## Stable workspaces during fold and resize

- Adaptive pages preserve scroll position and focused controls while moving
  between phone, book, tabletop, split-screen and wide layouts.
- Wide-page balancing now uses the rendered amount of content rather than
  simply counting cards, reducing one long column beside one short column.
- Live window diagnostics report measured window size, width/height class,
  posture, hinge dimensions and the saved HUD pane. No device model or hinge
  value is guessed.

## Bars, cutouts and keyboard safety

- Ordinary pages now respect status bars, display cutouts, navigation bars and
  the on-screen keyboard.
- Shared dialogs use the same safe window area before choosing a Fold pane.
- Immersive camera preview behavior remains unchanged.

## Bounded verification

- The device suite now contains 24 tests.
- Every test has a 90-second measured limit and names the stalled test if
  Android stops responding.
- The emulator step has a 35-minute GitHub Actions limit, a 25-minute Gradle
  limit and always uploads available device-test evidence.

## Protected behavior

CameraX, RootEncoder, exposure policy, telemetry acquisition, the 850 ms mode
handoff, five camera identities, CLEAN bytes, caption review gates and saved
media contracts are unchanged. No preview scrim, tint, backing plate, camera,
encoder or renderer was added.
