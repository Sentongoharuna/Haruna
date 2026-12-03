# Develop.Uganda 286.55 — Clean Camera Verified

This build keeps the restored live camera preview and removes the floating
camera-control clutter reported on physical Fold and Galaxy phones.

- The camera preview now keeps only the LUT control, professional Record tally
  and five-mode navigator. Scene, look, format, capture, colour, lens, light,
  zoom, exposure and Settings controls no longer float over the image.
- Record remains a dedicated circular transport: red centre to start, red
  square to stop, and an explicit saving state. Lens and Light do not sit
  beside it.
- Ordinary app buttons share the flat, thin-outline workflow-page chrome while
  preserving their existing actions and selected states.
- Phone/Fold/rotation reflow cannot restore any retired floating camera row;
  only the Record transport may be resized or moved responsively.
- CameraX provider acquisition and binding are now single-flight and lifecycle
  guarded. A delayed bind cannot run after pause, the whole bind path is
  contained, and idle camera ownership is released before backgrounding.
- A camera fault now records its real failure and presents TAP TO RETRY instead
  of crashing the activity or retaining the device camera.
- Recording interruption still finalises the CLEAN take before camera ownership
  is released; raw fragments are never deleted or overwritten.
- Capture profiles, exposure policy, telemetry, CLEAN output, five camera
  layouts and the 850 ms mode handoff are unchanged.
- The API 35 gate runs 29 bounded device tests, including camera release on
  background and successful reopen.
- The single-owner status test now waits for the report camera's intentional
  launch-frame handoff before inspecting the HUD; it still fails on zero or
  duplicate status strips.

Install artifact: `00-DOWNLOAD-DU28655-CLEAN-CAMERA-VERIFIED-APK-*`.
