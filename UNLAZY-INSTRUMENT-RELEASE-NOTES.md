# develop.uganda 286.60 • Unlazy Instrument

- LIVE now opens as a clean instrument: one status strip, LUT, record transport and transparent navigator.
- The legacy LIVE control deck, side rail, Director overlay and default screen graphics no longer cover the preview.
- Existing phones are migrated once from saved `graphics=ON` and stacked Director defaults; every retired layer stays available through settings rather than being deleted.
- Camera audio and thermal state remain measured, but FIVEMODS 12 is their only visible owner; duplicate centre-screen warning pills are suppressed.
- Fold, phone, portrait and landscape reflow may resize the record transport but cannot revive retired rows.
- Camera Settings is denser, uses shorter instrument labels and exposes the complete LIVE settings route off the viewfinder.
- Capture, exposure, CameraX/RootEncoder profiles, telemetry, handoff timing, raw fragments and CLEAN-master policy are unchanged.

Verification is gated by `ci/verify_source_contracts.py`, unit/build compilation and all 29 bounded API 35 device tests. The device suite includes a wrong-saved-LIVE-graphics migration and asserts that the legacy LIVE rows, blue deck and side rail remain absent.
