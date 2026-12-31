# DU Camera 109.0 · Scanner

The Scanner remains on the **Video → Scanner** mode strip in DU Camera. Existing settings and scans stay in the app. The [108.9 function guide](Camera108.9-30023.md) describes the other tools.

## Get a straight, printable page

1. Show the whole sheet with a small strip of the table on all four sides. Capture or import a picture. Leave **Preview detected pages immediately** and **Clean and align new pages** enabled for automatic finishing.
2. Start with **Magic Pro**. It levels the page, reduces folds and evens out light paper. Try **Paper Pro** for faint writing or **Colour Pro** for coloured graphics. Swipe the second row for inspection and the two-angle glare tool.
3. Tap the paper for a full-screen view. Use **Width**, pinch to zoom or drag to pan. Tap **Done** and **Compare** to check the original. Look closely at names, totals, signatures and thin rules.
4. Use **Crop** if a corner is missing, the desk blends into the page or the wrong sheet was found. Move the corner handles, choose a paper size if needed, and tap **Preview**. Use **Adjust → Tilt** for a manual angle. **Natural** keeps the tones without the automatic cleanup. Original and finished versions are retained by **Save**.
5. **PDF / Share** exports the finished page even while comparing the photograph. **New document** offers editable text for reformatting. Check the transcript against the image first. For pages in an imported PDF, select cleanup when exporting the desired range.

## What changed

* Still images use an analysis copy up to 800 pixels along the long side. A second brightness estimate handles light desks. Straight lines are fitted to samples along each side, then intersected to find corners. Camera preview analysis stays small.
* After perspective correction, an independent search measures the orientation of ink over a ±40° range. A confidence check rejects sparse or ambiguous evidence. A rotation keeps the content inside the page, then local adjustments follow moderate curl. The scan uses the source strokes. OCR does not redraw letters or invent missing content.
* **Scans → choose a finished scan → Scripts** offers on-device Chinese, Devanagari, Japanese and Korean recognition in addition to the existing Latin option. Google Play services may need to download the chosen model before first use. Retry when installed. The existing Latin recognizer remains the default for automatic and batch recognition. The separate, optional cloud service still requires consent and can incur charges.
* **Tools → Remove answers → Blank form** can remove pencil or black marks on a matching printed exam. Pick a clear picture of the exact blank form at the same orientation and framing. The tool checks the printed pattern, protects marks close to the reference printing and offers a review before applying the result. It can miss overlapping answers or remove other added writing. Use **Discard** if anything important is affected. Keep the original. This is not a secure redaction tool.
* **Tools → Office to PDF** wraps spreadsheet values into ruled columns, carries long rows onto additional pages and places the searchable text at cell coordinates. Word and slide imports also respect supported direct bold, italic and size settings. Word supports paragraph alignment. Very wide sheets split across groups of columns. Exact fonts, charts, macros, recalculation, arbitrary layout and embedded object placement remain unsupported.

## Limits and sources

A clipped sheet, large glare spot, missing ink or severe fold may require another photo. A bright page without reliable edges can be processed as a full frame. Watch for residual borders or a mistaken crop. Geometry is estimated and is unsuitable for precision measurement. All expensive work runs away from the camera preview and checks for recording or cancellation.

The scoring method adapts Leptonica's [differential square sum](https://github.com/DanBloomberg/leptonica/blob/master/src/skew.c) to projected local transitions. Its [copyright and licence](../app/src/main/assets/Leptonica-Notice.txt) ship in the APK. Related references include [line dewarping](https://github.com/DanBloomberg/leptonica/blob/master/src/dewarp2.c), [background normalization](https://github.com/DanBloomberg/leptonica/blob/master/src/adaptmap.c) and [ML Kit recognition on Android](https://developers.google.com/ml-kit/vision/text-recognition/v2/android).
