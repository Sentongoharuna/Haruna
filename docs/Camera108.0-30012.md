# DU Camera 108.0 · DU Scanner

Open **DU Scanner** from the Android app drawer. It has a separate launcher icon and its own camera, settings, crop editor and library. DU Camera continues to open the existing camera workspace. This ARM64 test build retains the DU Camera package and its signing identity.

## First scan

1. Allow camera access, or choose **Import** for a photograph. Use a darker, uncluttered surface with even lighting.
2. Check the yellow outline. Tap the page to focus. Press the round shutter or select **Auto** to capture when steady.
3. Drag the corners. Choose **Adjust** for mesh handles, page curve, fold, lens or text tilt. Use **Paper size** to set proportions.
4. **Preview** shows the corrected image. **Compare** switches between original and corrected. **Save** keeps both privately on this device.
5. Open **Scans** to view the originals or export individual corrected JPEGs through the Android file picker. Export before uninstalling or clearing app storage.

## Scanner functions 1–30

| Numbers | Controls and behaviour |
|---|---|
| 1–4 | Live page, edge and corner detection. Multiple separate sheets are outlined. Use Manual, then Sheet to choose and save each one. |
| 5–8 | On-device text and shape hints classify common printed pages and suggest orientation. Background masking and cropping isolate the sheet. Ratio hints include A-series, Letter, card and long formats. |
| 9–10 | Distance prompts and clipped-edge warnings when the detector can identify a boundary. |
| 11–15 | Auto shutter, frame stability, paper-centred focus and exposure, and optional automatic torch on supported cameras. |
| 16–18 | Timer with 2, 5 or 10 seconds, spoken scan/capture/shoot commands, and optional open-palm capture with a three-second delay. Voice uses the installed speech service, which may require internet. |
| 19–20 | Batch saves the largest detected page and continues. Lift the page between shots. Best of three selects by measured sharpness and preserves the winning source. |
| 21–25 | Automatic and manual cropping, perspective correction, text-angle estimation, fine tilt and quarter-turn rotation. |
| 26–30 | Manual radial lens correction, edge-based curve estimate with manual refinement, centre-fold adjustment, nine mesh handles and selectable output proportions. |

## Limits

- A3, A4 and A5 have nearly identical proportions. Their physical size cannot be inferred reliably from an uncalibrated photo. Select the desired format manually. The controls set pixel proportions, not print scale.
- Flat light-coloured pages on contrasting backgrounds work best. Overlapping sheets, reflective surfaces, heavy folds, handwriting and sparse or non-Latin text may require manual correction. The scanner cannot recover hidden content.
- Original files are preserved for saved pages. Corrected JPEGs are limited to 2,600 pixels on the long side. Text recognition is temporary for page classification and alignment. PDF production and editable OCR are later phases.
- The scanner releases its own camera when paused and defers optional processing during DU recording and calls. Existing recording routes and thermal controls are unchanged.
