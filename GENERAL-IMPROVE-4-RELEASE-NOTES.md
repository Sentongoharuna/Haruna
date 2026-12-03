# Develop.Uganda 286.50 — General Improve 4

## Professional camera controls

- Restored a compact **LUT** control at the top-left and an explicit
  **SETTINGS** control at the top-right.
- Replaced the wide rectangular Record button with a dedicated circular tally:
  red circle for ready, red square for recording/stop, white photo state and an
  honest saving state.
- Added a 700 ms transport debounce and tactile acknowledgement so a fast
  accidental second tap cannot start/stop CameraX twice during a state change.
- Kept the real measured capacity ring around Record. Unknown capacity remains
  `CAP ?`; it is never filled with an estimate.
- Removed only the Lens and Light buttons beside Record. Their implementation
  remains intact and detailed camera controls stay available in Settings.

## Clean viewfinder

- Upgraded phones receive a one-time migration that switches old stacked guide
  preferences off for all five modes.
- The main optional framing guide is now the single guide owner. Legacy format
  safe-frame lines are retired; director frame guides, motion coach, horizon
  and broadcast safe guides start off and remain operator-selectable.
- Shooting presets no longer silently turn guides back on.
- The four-control CLEAN / MARK / LOCK / MORE rail and transparent five-mode
  navigator remain unchanged.

## Protected behavior

- CameraX and RootEncoder capture, codec profiles, exposure policy, Interview
  FPS, telemetry, five layouts and the 850 ms handoff are unchanged.
- CLEAN masters, caption review rules, recovery and sidecars are unchanged.
- No sensor capability, bitrate or image-quality claim was invented. This
  release improves operator control and readability, not the phone hardware.

## Regression gates

- Source contracts reject Lens/Light returning beside Record, duplicate
  always-on guide owners, a missing LUT/Settings route, or a non-debounced
  Record transport.
- The device suite contains 26 bounded tests, including an upgrade migration
  test that starts with the old guide preferences enabled.
