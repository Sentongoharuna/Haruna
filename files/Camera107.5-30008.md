# DU Camera 107.5 · V300.08

Signed ARM64 test build for installation over 107.4.

* Closed camera screens can be collected even when their custom button backgrounds refer back to the buttons. The shared layout cache now keeps only a weak reference to each background.
* Main, Interview, TikTok, Status and Live use the application thermal service. The listener refers weakly to its screen and ignores callbacks from old registrations. Recording priority, thermal protection, user stop controls and take finalization remain in place.
* CameraX callbacks can deliver exposure and lens measurements while the camera is active without keeping old camera windows alive.
* When an idle camera unbinds, DU detaches its preview surface provider so the last CameraX request can release the screen.
* All 41 widgets keep local scrolling, page navigation, Back, Home and per-copy privacy. The ⋯ menu stays in the widget. The labelled ↗ button explicitly opens a separate tool when needed.

## Verification

The Android 15 launch test runs all 259 destinations in one process with no app reset or forced collection between launches. It samples the Java heap before each launch and checks weak references to camera screens after the sequence. A second test cycles through the five camera shortcuts ten times on an unfolded emulator. Both require zero retained camera screens after cleanup. A sample excludes native allocations and may miss short peaks inside a launch.

Tests use disposable phone and unfolded emulators with no personal accounts. Opening a destination does not send messages, place calls, approve payments or connect a personal account. Real devices, launchers and services may behave differently.
