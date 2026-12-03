# develop.uganda 286.20 — adaptive phone + Fold workspace

## One real window model

- Replaced the dimension-only Fold shortcut with Jetpack WindowManager 1.5.1.
- The app observes the current app window, a real `FoldingFeature`, hinge bounds,
  occlusion, separation and `FLAT` / `BOOK` / `TABLETOP` posture while the screen
  remains open.
- Window classes are explicit: compact below 600 dp, medium from 600 dp,
  expanded from 840 dp, large from 1200 dp and extra-large from 1600 dp.
- `AUTO`, `ORDINARY PHONE` and `FOLD / WIDE` remain user-selectable. A physical
  hinge always remains a no-content safety boundary, even with a manual choice.

## Camera and LIVE workspaces

- All five primary camera modes keep the existing capture surface and move only
  the existing control/status views.
- Book posture keeps the status owner and operator deck inside usable panes.
- Tabletop posture keeps active controls below the fold.
- The dedicated RTMPS screen keeps its existing phone stack, uses preview-left /
  console-right on a wide/book window and preview-above / console-below in
  tabletop posture.
- The status strip remains the one owner of camera identity, format, codec,
  timecode, battery, storage and audio.

## App-wide adaptive pages

- Hub and Field Console keep their critical summary full-width, then balance
  workflow sections into two hinge-safe columns when space genuinely permits.
- Camera Settings, Workflow Settings, Recovery and Lighting use the same
  adaptive page system and the same global display selector.
- Media Vault, Story Packages, Story Desk, Delivery Queue and Seal Verification
  render card grids on wide windows and return to one ordered column on phones.
- Editor is now a real workspace: viewer and assembly tools stack on a phone,
  split across book/wide panes, and separate above/below a tabletop fold.
- Dialogs routed through the shared dialog path are width-limited and positioned
  wholly inside one usable pane.
- Workflow activities are resizable and react to rotation, split-screen,
  fold/unfold and posture changes without forcing portrait.

## Density and testing

- Touched legacy 20–22 sp page headers were reduced to the 13 sp instrument
  title step; existing telemetry remains monospace.
- The device suite now contains 22 tests, including size-class boundaries,
  physical-fold precedence, shared display controls and the existing phone/Fold
  camera selection test.
- Source contracts require WindowManager, hinge/posture handling, all adaptive
  attachment points and resizable manifests.

## Protected behavior

CameraX, RootEncoder profiles, exposure, telemetry acquisition, the 850 ms mode
handoff, all five identities, CLEAN bytes, caption review gates and saved-media
contracts are unchanged. No new preview scrim, tint, backing plate or renderer
was added.
