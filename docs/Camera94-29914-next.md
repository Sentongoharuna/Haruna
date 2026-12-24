# Camera 94 · Next work

Start by checking 94.3 on both physical Samsungs. Use the [worksheet](Camera94-29914-trials.csv) and record actual results before choosing defaults. Keep the same source, lighting and display mode where possible.

## Complete and verify the current studio

- **62 · Post white balance** — Use Warmth, Tint or a neutral sample to estimate RGB gains. This does not reconstruct raw white balance. Check colour on a reference monitor.
- **66 · Precision curves** — Use a smooth adjustable knot with master and per-channel offsets. Tap the image to sample a knot. Additional independent points require more layers.
- **67 · Selective curves** — Set a hue centre and width. Change hue rotation, chroma and brightness independently. Luma sat adjusts midtones. Multi-point hue curves remain open.
- **70 · Skin-tone protection** — Sample an actual person, then set Protect. Nearby colours can also be protected. Validate in mixed light and on different complexions.
- **72 · Power windows** — Ellipse, rectangle and vertical gradient support inversion, size and feather. Freehand masks are still open.
- **73 · Tracking and repair** — Track a textured patch at ten intervals from the current point. Low confidence ends tracking. Inspect and manually repin. Fast movement and occlusion need care.
- **74 · Face relighting** — Face light starts a feathered ellipse with +0.35 EV. Position manually and track per person. Automatic face segmentation remains open.
- **75 · Sky and window correction** — Try a soft sky gradient or a rectangular window. Adjust exposure and edges. The tool cannot reconstruct clipped highlights or isolate hair automatically.
- **76 · Grade keyframes** — Animate a layer between two strengths with a smooth transition. Pin up to 12 mask positions. Arbitrary independent parameter curves remain open.
- **78 · Shot matching** — Review suggested exposure, warmth and tint adjustments before adding a layer. The estimate uses image averages and can be biased by subject colour.
- **79 · Lens and phone matching** — Use identically aligned 6 × 4 charts. Estimate RGB gains from corresponding patches and save a named lens grade. A calibrated colour matrix remains open.
- **81 · Technical LUT validation** — Confirm the profile and video range. Check cube dimensions, domain, finite numbers and row count. A file cannot prove the intended transfer function.
- **83 · Neutral Film** — Light contrast with a gentle highlight shoulder. Check whites and neutrals on a chart and adjust Mix.
- **84 · Kampala Night** — A stronger palette for mixed lighting. Adjust Deep sat to control dark colours. Check signs and skin under practical lights.
- **85 · Lake Victoria** — Cool daylight shadows and warmer highlights. Compare reflections, bright skies and neutral patches before delivery.
- **86 · Pearl of Africa** — A restrained warm documentary palette. Compare greens, earth tones and faces in strong daylight.
- **87 · Moving film grain** — Add temporal grain after resizing and denoising. Control strength. Grain size and brightness-dependent texture remain open.
- **89 · Temporal noise reduction** — A five-frame adaptive filter runs on export and rejects large inter-frame differences. No optical-flow compensation. Check motion on a saved copy.
- **90 · Output sharpening** — Adjust unsharp masking after scaling. Check edges at full size. Automatic halo suppression and edge protection remain open.

## Planned upgrades 91–100

91. **Rec.709 cinema master** — Export a correctly tagged SDR master with a reference viewing target and an explicit video range.
92. **HDR delivery** — Offer verified 10-bit HLG and, where validated, PQ output. Check brightness, metadata and playback on compatible displays.
93. **Editing proxies** — Generate lightweight files linked to the original by clip identity and timestamps. Relink the full-resolution source before final rendering.
94. **Desktop handoff** — Export originals, edit decisions, reference stills and compatible grade metadata. Document masks and effects that need a rendered reference.
95. **Grade version history** — Save named revisions, restore an earlier grade and compare two versions without changing source media.
96. **Export verification** — Reopen the rendered file and check resolution, cadence, codec, colour metadata, audio sync and sample frames.
97. **Latitude and banding test** — Film a grey ramp and exposure chart at several stops. Measure usable detail, noise and banding for each profile.
98. **Real-scene testing** — Repeat identical shots in daylight, backlight, low light and mixed LEDs. Compare native Log, HLG and SDR through matched display transforms.
99. **Long-take reliability** — Run 10, 30 and 60 minute trials on both phones. Record temperature, battery, free space, frame loss and audio drift.
100. **Release qualification** — Compare final renders on both Samsungs and a calibrated reference display. Publish verified combinations, known limits and test footage with permission.
