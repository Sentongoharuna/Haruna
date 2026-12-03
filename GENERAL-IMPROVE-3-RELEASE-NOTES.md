# Develop.Uganda 286.40 — General Improve 3

## Camera interface

- The FIVEMODS 12 status strip remains the single owner of mode, format,
  codec, timecode, battery, storage and audio state.
- Removed the permanent LUT, format/satellite, cinema-status and readiness
  chips from the live viewfinder. Their controls remain available through
  **PRO**.
- Replaced the seven-item camera rail with four compact outline controls:
  **CLEAN**, **MARK**, **LOCK** and **MORE**.
- Moved guides, control side, night chrome and screen dim into **MORE**.
- Normal steady, light, audio and thermal cards no longer sit in the centre of
  the image. A card appears only for an actionable measured warning.
- Removed the dark-blue plate and selected-tile backing from the five-mode
  navigator. The icons now sit directly over the viewfinder with a thin rule
  and a small active-mode dot.

## Protected behavior

- CameraX and RootEncoder capture paths are unchanged.
- Camera profiles, exposure policy, telemetry collection, Interview FPS and
  the 850 ms camera handoff are unchanged.
- CLEAN masters, caption review rules, metadata and recovery behavior are
  unchanged.
- No new preview scrim, tint, fill, encoder overlay or camera was added.

## Regression gates

- Source contracts reject a filled bottom navigator, duplicate permanent
  chips, a returning cinema status strip, or always-on normal-state cards.
- The device suite now includes a General Improve 3 camera-surface test and
  contains 25 bounded tests in total.
