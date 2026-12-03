# Develop.Uganda 286.51 — Blank Camera Recovery

This build fixes the uniform grey camera page reported on a physical Fold 8.

- A camera launch shell is attached before the full instrument UI is assembled,
  so Android's default blank window can never be the only visible state.
- The CameraX preview stream is observed directly. A stalled preview restarts
  only its camera session, stops after two attempts, and then offers a visible
  tap-to-retry state.
- A denied camera permission now remains visible and actionable instead of
  leaving an empty page.
- The removed HUD restore chip can no longer trigger the old three-second
  auto-hide, so LUT, SETTINGS, REC and the mode navigator remain reachable.
- The protected capture profiles, exposure policy, telemetry, CLEAN output and
  850 ms mode handoff are unchanged.
- The API 35 gate now runs 27 device tests, including a camera launch held open
  beyond both historical failure windows.

Install artifact: `00-DOWNLOAD-DU28651-BLANK-CAMERA-RECOVERY-APK-*`.
