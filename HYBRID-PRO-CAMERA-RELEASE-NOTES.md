# develop.uganda 287.10 • Main Camera Console

- Adds a live mirrorless-style operator console behind the single `Q • MAIN` control: record state, requested/delivered format, look, shutter angle, measured aperture availability, ISO, white balance, autofocus, zoom, exposure compensation and stabilization.
- Adds an active-lens truth page reporting only Camera2 focal lengths, available apertures, physical sensor size, CameraX zoom range and measured near-focus limit.
- Moves real recording-format and picture-look selection into the first Quick Control section, reducing the need to search through the cumulative settings pages.

- MAIN CAM keeps the clean viewfinder: LUT, one outlined `Q • MAIN` control, record tally and mode navigator.
- The Q control applies the strongest shared operating ideas from the Sony α7 V and Canon EOS R5 Mark II without claiming that a phone has either camera's sensor, processor, lens mount or codec hardware.
- Sony-style controls: continuous video AF, primary-face tracking, touch tracking, tracking response and three complete camera-memory recall slots.
- Canon-style controls: one Quick Control surface for manual exposure, monitor assist, stabilization and shooting profiles.
- Zebra, focus peaking, waveform and false colour are explicitly screen-only; CLEAN Master pixels remain untouched.
- Manual shutter, ISO, white balance, focus and stabilization use Camera2/CameraX only when the active phone exposes the required capability.
- The capability panel reports the real Camera2 hardware level, manual-sensor support, continuous AF, manual focus, stabilization, recording qualities and HDR support.
- Subject recognition is honestly labelled HUMAN FACE ONLY. Pre-record is honestly labelled unavailable because CameraX Recorder exposes no supported pre-record buffer API in this app.
- Camera memories M1, M2 and M3 save and recall scene, look, quality, capture mode, shutter, ISO, white balance, bitrate, timecode, tracking and stabilization; recall is blocked during recording.
- LIVE, TIK, STAT and INTV surfaces, capture profiles, CLEAN-master policy, telemetry, exposure policy, raw-fragment preservation and the 850 ms mode handoff are unchanged.

Verification is gated by `ci/verify_source_contracts.py`, compilation, unit tests and all 30 bounded API 35 device tests. The MAIN CAM test asserts exactly one Q/settings owner, checks the live exposure/focus console, validates the active-phone-lens truth, checks the honest pre-record state and verifies M3 save/recall.
