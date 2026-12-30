# DU Camera 108.1 · DU Scanner

Open **DU Scanner** from the Android app drawer. The scanner stays in its own task. This ARM64 test build updates the existing DU Camera package. There are no new Android permissions. Scanner work checks the existing recording and call guard before starting and during image processing. The scanner owns only its own CameraX use cases.

## 31–40 · Image enhancement

1. Capture or import a page, adjust the crop and tap **Preview → Enhance**.
2. Select enhanced colour (31), adaptive black and white (32), grayscale (33) or Natural. **Auto clean** sets a balanced starting point.
3. Tap the **Contrast** selector for local contrast (34), paper whitening (35), denoising (36), text sharpening (37), mild deblurring (38) or upscaling (39). Release the slider to render. Enlargement uses filtered interpolation up to 2× and 2,000 pixels on the long edge for scans below 1,800 pixels. It cannot recreate missing details.
4. Use **Profiles** (40) to name, save, load or remove a set of adjustments. **Reset** clears the changes and the second angle for the current page. The default unenhanced processing is retained for batch capture.

## 41–50 · Lighting and obstructions

- **Enhance → Contrast ▾** also includes shadows (41), finger cleanup (44), spine shading (45), uneven lighting (46), stains (47), bleed-through (48) and creases (49). Finger cleanup is restricted to short edge-connected regions. Check coloured margins and faint annotations before saving.
- **Inspect** marks possible glare (42) in amber, margin obstructions in pink and dark regions in cyan (50). These are estimates. Review the content and retake any obscured portions. The overlay never becomes part of the saved page.
- For **Two angles** (43), supply an upright second photograph of the same page with different reflections. The scanner rectifies the image, checks registration against ink edges and replaces clipped pixels from the second image only in suspected glare regions. If the pages cannot be matched it keeps the first. It cannot recover details missing in both views.
- Choose **Compare** to check against the unmodified source photograph. Choose **Done → Save** to store the original and final JPEG privately.

## 51–60 · Text recognition

- Open **Scans → Offline OCR** for editable printed text (51). The bundled Latin model reads multiple Latin-script languages (53, 55, 56). On-device language identification checks the page and up to 24 longer lines (54). Short passages, names and numbers may be inconclusive.
- **Handwriting · Cloud** (52, 57) optionally sends one corrected page to Google Cloud Vision for supported handwriting and additional scripts. The user supplies a Vision-enabled key and confirms each page. The app does not store the key. Internet access is required and Google may charge the key owner. Only submit pages you have permission to share. There is no automatic upload or cloud fallback.
- **Review** (58) selects uncertain words or characters, highlighted in amber using recognition scores when supplied. Confidence is an estimate, not an accuracy guarantee. **Spelling** (59) suggests common English document terms from a small local vocabulary. Only a selected suggestion replaces text.
- Proofread alongside a pinch-zoomable page (60). **Layout** stacks the panes. Edit, select or copy the text and use **Save text** to store the transcript with the scan. Reopen it with **Saved text**. Saved text has no live recognition scores. Deleting the scan also deletes its private transcript. Export required copies before clearing app data.

## Verification

The test document is a generated receipt. Android instrumentation exercises capture priority, perspective correction, colour, binary output, grayscale, resetting adjustments, original preservation, offline OCR, proofreading and saving text on phone and unfolded layouts. Cloud response parsing is tested with a fixture without sending any pages.

[ML Kit text recognition](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) · [Cloud Vision handwriting](https://cloud.google.com/vision/docs/handwriting)
