# DU Camera 109.1 · Scanner

Open **Video → Scanner** in DU Camera. Use **Tools** in the viewfinder to choose a tool for the next photo, or open **Tools** on an existing page preview. The [109.0 guide](Camera109.0-30024.md) covers cropping, alignment, zoom and the other recognition options.

## Read handwritten English

1. Take or import a clear picture of one column. Keep every line in the frame. For faint pencil, try **Natural** or **Paper Pro** before recognition.
2. Choose **Tools → Handwriting**. A bundled English recognition model reads up to 100 separated lines on the phone. There is no key, account or network requirement for this option.
3. Compare the picture with the editable transcript. **Layout** switches the arrangement. **Review** takes you through amber marks, including numbers, low recognition scores and differences between readings. Check unmarked words too. Correct mistakes in the editor and tap **Use text** to continue to document preparation.
4. For a saved scan, open **Scans**, pick the scan and select **Scripts → Handwriting · English offline**. Review and save the transcript. Cloud recognition remains a separate optional choice.

Separated lines and clear letters work best. Connected cursive, tightly spaced writing, crossing-out, rules and mixed columns can confuse recognition. The model can omit an entire line. Crop smaller regions if needed. In a seven-line test set in the Caveat handwriting font, the first pass read “14 May” as “74 May”. When a day is outside the range for a written month, the reader now tries another scale. It accepted “14 May” after a second reading supported that one-digit change. Plausible but wrong dates can still pass this check. A font sample cannot establish real handwriting accuracy.

## Repair a deeply folded page

**Magic Pro** now compensates for deep paper shadows in both directions. If folds remain, use **Tools → Fold repair**. It starts again from the original crop, brightens shadow troughs and looks for repeated print lines that bend together across a crease. Where three or more table rules agree, their curves guide the correction. It keeps a copy for inspection. Tap **Before** and **Repaired** to compare, then choose **Cancel** or **Keep repair**. Check thin rules, stamps and handwriting. Save the result before switching filters or applying another correction.

The stronger pass can affect illustrations and unevenly spaced text. A fold hiding part of a letter has removed evidence from the photo. Flatten the sheet and recapture when important detail is obscured. Text recognition is separate and never supplies replacement pixels.

## Office to PDF

Open **Tools → Office to PDF** from the viewfinder and choose a file.

* **DOCX** preserves supported headings, direct text styles, alignment, page breaks, inline pictures and wrapped table rows.
* **XLSX** reads column widths, cell alignment, bold type, direct colours, fills, common number formats, percentages and currency labels including UGX. Supported dates use ISO order. Check cached formula results in the original workbook first.
* **PPTX** uses the slide proportions and explicit picture and text box positions when available. Check the PDF for text overflow.

The converter uses Android fonts. It approximates layout and has limits on file size, decompressed data and page count. Check complex templates, merged cells, charts, embedded objects, master slides and floating objects in the source application. It does not execute macros or recalculate formulas.

## Implementation and verification

The [model notice](../app/src/main/assets/Pen1091-Notice.txt) identifies the packaged PaddleOCR English PP-OCRv5 weights, source and checksum. The model runs with ONNX Runtime on demand. The app checks recording priority between inference passes, during fold processing and during Office conversion. An in-flight native inference can finish before the next check. The capture and recording modes are unchanged.

Regression coverage includes blank-separated letters, ruled paper, spreadsheet epochs and numeric formats, ink preservation under a synthetic fold and interruption of repair. Android instrumentation exercises the bundled recognition model in the existing Scanner camera test. The supplied preview images use generated test pages and Android views on simulated layouts.
