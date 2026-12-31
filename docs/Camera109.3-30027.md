# DU Camera 109.3 · Signing and stamps

Open **Video → Scanner** in DU Camera. Finalise the crop, rotation and filter before signing. From a scan preview, a saved scan or an imported PDF page, tap **Sign & stamp**. The [109.2 guide](Camera109.2-30026.md) covers the drawing pad and individual placement. The limits below replace the older PDF mark limit.

## Scanner controls

Go to **Options → Button appearance** or **Sign & stamp → More → Button appearance**. Tap any setting to cycle through the available values. The choices cover ring colour and thickness, label colour, height, corner radius, type size and text outline. The controls have transparent backgrounds and no shadows. Choose **Text outline → Off** for plain lettering, or **Bold** for bright scenes. **Reset** restores the original sizes and colours. Touch areas stay larger than the visible buttons. Android file pickers, keyboards, and authentication prompts use system settings.

## Identify and place authorised marks

1. For an existing sample on paper, open **Detect → Signature** or **Detect → Stamp**. The detector ranks groups of ink strokes by shape, colour, density and position. Check the yellow selection carefully. Tap **Next** to review candidates or drag a replacement rectangle. **Scan ink** gives you manual selection from the start. Text, logos or overlapping marks can be mistaken for a signature. Never reuse another person's signature without permission.
2. Tap **Extract ink**. For reuse on a different document, choose **Save mark** before placing. Then open the target page and choose **Saved**. The mark library can hold 30 names and images on the phone.
3. **Find line** moves a mark above a likely blank line. Repeat to cycle candidates. Table rules may also match. Drag, pinch, rotate or change the opacity, then tap **Place**.
4. Choose **Layers** to edit, duplicate, bring forward or remove a placed mark. The list shows approximate coordinates. Reopen **Sign & stamp** on a marked PDF page to change its layers during the current session.
5. **Draft → Save draft** stores the placed marks locally in encrypted form. Reopen the same source page at the same size with the same filter, then use **Draft → Resume**. The key is based on page pixels. Identical pages share a draft. Changing the crop or filter may hide a draft. Save the underlying scan separately. **Draft → Delete** removes that page’s draft.
6. **Apply** makes a visual copy. For a scan use **Save** or **PDF / Share** before changing filters. A saved scan creates a new copy. For a PDF, use **Repeat…** to copy all current marks across an inclusive page range. Review the exact target pages before confirming. Pages already containing marks are skipped. Check the placement on each page, especially for different paper sizes. Use **Export… → A4 PDF** to keep the result. You can place 24 marks per page and stage up to 256 across the PDF. Leaving clears the staged copies. Exported marks are flattened. Retain the original signed file and any drafts.

## Company seals

Choose **Ink** for colour and **Seal** for a circular stamp. Supply the company, centre wording and lower text. You can import a logo, clear it and vary the ring width. A transparent PNG works best. Toggle today's date and the serial number separately. The starting number can be changed. Preview advances the counter even if you cancel placement. Repeating a stamp copies the same number. Use the number only as a visual reference. A logo is kept for this editing session. Save the finished mark to reuse it.

## Security and backup

Open **Options → Signing · Security & requests** or **Sign & stamp → More**. Turn on **Biometric lock** and confirm an enrolled fingerprint or compatible biometric. The lock is opt-in. Android 9 or later is required. Android 11 and later request a strong biometric. To disable it, authenticate again. Saved-mark access, signing drafts, backup and restore, requests and local history use this app-level gate. It does not lock an already displayed document, exported copies, or the whole app.

Use **Back up saved marks** to create an encrypted file with a password of at least 12 characters. **Restore marks** reads that file and skips names already on this phone. The transfer file uses PBKDF2-HMAC-SHA256 and AES-GCM. Android 8 or later is required. The limit is 32 MiB of mark data. Keep the password separately. There is no recovery service. The file includes only saved names and marks. Drafts, originals, private keys, request details and history stay out of it.

## Requests and audit

From a saved scan select **Documents → Review → Request**. Enter up to 20 comma-separated addresses. A shared email exposes each address to all recipients. Prepare separate requests for privacy. Verify the attached PDF and send from your email app. **Signing requests** groups the prepared entries by reference. Update each recipient’s status manually. **Calendar reminder** opens a calendar entry to save. **Email reminder** opens a draft for review. The list retains the last 250 entries. No email is sent automatically. Delivery, replies, identity and signing order are not verified by a server.

**History & audit report** shows up to 500 locally recorded events with the device time. Export a plain text report only to a trusted location. It records actions such as mark placement, draft use, PDF checks and request updates. It cannot prove receipt, consent or signer identity.

## Certificate checks

**Documents → Review → Certificate** can sign using an Android certificate or check another PDF. A visible signature or stamp alone is not a digital certificate. The offline checker inspects up to 16 supported detached CMS signature dictionaries, one signer per dictionary, in PDFs up to 250 MB. SHA-256, SHA-384 and SHA-512 are supported. It reports signed revision coverage, identity fields, current validity dates, key usage, device chain status and a SHA-256 fingerprint. A valid signature on an earlier revision does not cover later changes. Check the fingerprint through a trusted channel. Revocation, trusted timestamps, change permissions and full PAdES policy validation are outside this check.
