# Develop.Uganda 286.52 — Camera First Frame

This build fixes the uniform grey camera page reported on a physical Fold.

- CameraActivity installs and draws an application-owned launch frame before
  preferences, sensors, location or the full camera workspace are initialised.
- A startup failure now produces RETRY CAMERA and BACK controls; it can no
  longer leave Android's blank starting window on screen.
- The default camera keeps LUT, Settings, Record and the five-mode navigator.
  The optional analysis panels and side rail are available under Advanced HUD
  but no longer block preview startup or cover the image by default.
- Saved guide preferences receive a second one-time migration to the clean
  viewfinder default while every guide remains manually available.
- Fold deck geometry is applied after the real root view is measured.
- Capture profiles, exposure policy, telemetry, CLEAN output and the 850 ms
  mode handoff are unchanged.
- The API 35 gate runs 28 bounded device tests, including ownership of the
  first visible frame and a camera held open beyond both old failure windows.

Install artifact: `00-DOWNLOAD-DU28652-CAMERA-FIRST-FRAME-APK-*`.
