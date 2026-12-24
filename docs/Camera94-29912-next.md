# After DU Camera 94.1 · Items 31–60

Proposals for the next build. Resolve capture and colour checks on the target phones first.

## Focus, optics and camera movement

31. **Calibrated focus marks** — Store focus positions for each lens. Show metres only when the camera supplies reliable distance calibration.
32. **Repeatable focus pulls** — Save A and B marks and set the duration and acceleration of a rack focus. Confirm support before recording.
33. **Subject handover** — Tap a second subject to shift focus deliberately. Provide a hold option when one face briefly passes behind another.
34. **Focus inspection** — Combine selectable peaking colours with a temporary magnified crop. Verify that the recording remains full-frame.
35. **Lens lock** — Keep the selected physical camera during a shot where possible. Warn if the system substitutes a different lens.
36. **Breathing correction** — Measure framing drift during a focus pull and offer calibrated crop compensation with a visible field-of-view cost.
37. **Stabilisation profiles** — Test tripod, handheld, walking and gimbal settings. Report crop and any restrictions on Log, HDR or frame rate.
38. **Rolling-shutter guide** — Measure skew using repeatable pans. Offer a safe panning-speed guide for the current sensor readout.
39. **Cinema composition guides** — Offer 1.85:1, 2.39:1, 16:9 and 9:16 guides with action-safe markings. Preserve uncropped masters by default.
40. **Anamorphic support** — Preview common 1.33×, 1.5× and 2× squeeze factors and carry the setting into editing and export.

## Monitoring and exposure tools

41. **Source and display scopes** — Let the operator select the actual source signal or transformed image. Label preview-derived readings clearly when direct access is unavailable.
42. **Calibrated waveform** — Add code-value and IRE scales, full and limited range handling and a reference marker for the selected grey level.
43. **RGB parade** — Display the three channels separately to reveal colour casts and channel clipping in highlights.
44. **Vectorscope** — Provide colour targets, adjustable gain and an optional skin-hue reference line without enforcing a single skin colour.
45. **Dual zebras** — Set separate bands for a chosen exposure reference and near-clipping highlights. Save settings per profile.
46. **Profile-aware false colour** — Map exposure zones relative to tested middle grey, with a legend for shadows, highlights and clipping.
47. **Spot metering** — Tap a movable region to read averaged exposure, RGB values and changes between takes. Reject unreliable readings.
48. **Monitor transform** — Apply the approved input and viewing transforms to the live image with an instant bypass. Preserve the clean master.
49. **Preview and render agreement** — Replace the approximate preview path where hardware allows. Compare the same chart pixels through live, editor and export pipelines.
50. **Fold monitoring layout** — Use the cover screen for essential controls. On the unfolded screen place the image beside scopes, lens controls and a reference still.

## Colour science and the grading engine

51. **Input profile inspector** — Read primaries, transfer, matrix and range. Ask the user before interpreting missing or contradictory metadata.
52. **Input transform library** — Provide versioned transforms for each validated camera curve and gamut. Include a reference chart and expected output values.
53. **Scene-referred working space** — Convert supported input to a documented wide-gamut working space such as ACEScg. Handle white-point adaptation explicitly.
54. **High-precision processing** — Use 16-bit floating-point or better for intermediate colour calculations. Test ramps, negative values and highlights above reference white.
55. **HLG interpretation** — Handle HLG reference white, scene-to-display rendering and target brightness explicitly. Prevent interpreting HLG as camera Log.
56. **Range and matrix validation** — Check full versus limited code ranges, chroma siting and BT.709 versus BT.2020 matrices before applying any creative grade.
57. **Gamut compression** — Bring highly saturated values toward the output gamut while retaining hue and natural detail in bright colours.
58. **Highlight rendering** — Give the user a controllable shoulder for recoverable highlight detail. Mark clipped source values clearly.
59. **Transform order** — Separate input conversion, shot balance, creative work and output rendering. Stop accidental double application of technical LUTs.
60. **Display profiles** — Preview Rec.709 SDR and supported HDR outputs independently. Warn about eye-comfort filters, vivid modes and uncalibrated displays.
