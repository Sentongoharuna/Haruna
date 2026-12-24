# DU Camera 93 V299.11 · eight targeted upgrades

[Downloads](https://github.com/Sentongoharuna/Haruna/releases/tag/du-93-29911) · [Two-phone walkthrough](Camera93-29911.md) · [Blank worksheet](Camera93-29911-trials.csv)

This maintenance release follows V299.10. It keeps the same Android package, user storage and Classic option. The numbers refer to the original Camera 93 register. The listed controls are available in Liquid Glass. The four remaining physical checks are 82, 85, 96 and 100.

| ID | Change | How to try it and what to expect |
| --- | --- | --- |
| 1 | Refracting Island edges | On Android 13 or later choose Frosted or Clear with edge reflections enabled. Open the Island over DU panels. A GPU shader bends a low-resolution map of visible DU panel shapes at its rim. It excludes text, photos and camera frames. Flat backgrounds have little visible detail. Opaque, high contrast, heat, recording and power saving can disable the effect. |
| 4 | Pure White | Select Appearance → Style → Colour → Pure White and Apply. Check Workflow buttons, shared menus, dialog actions and the voice-note editor. On the server page choose Pure White independently. The browser remembers its own choice when storage is allowed. Monitoring overlays, some specialist surfaces and third-party controls keep their own colours. |
| 6 | Typography | In Access, compare Normal, Large and Extra large. Check shared labels, workflow rows, search results, lists and titles. Enlarged workflow keys can wrap to two lines. Scaling a label again should keep the same size. System scaling and the available space still affect compact controls. |
| 7 | Illustrated controls | Change the icon size under Island. Compare workflow graphics and shared titled menus for sound, settings, gallery, phone and messaging. DU draws the symbols locally. Existing specialist icons and media previews remain intact. |
| 9 | Touch feedback | Try Light, Firm and Off on eligible shared dialog actions, titled menus and the trim sliders. Android touch vibration, app-level controls and hardware can suppress feedback. |
| 11 | Island access | Tap an illustrated heading in a supported DU menu or dialog. Hold it to open Appearance. Headings with their own actions retain them. Android system dialogs remain under Android control. |
| 66 | Voice-note editing | Open a chat, tap + → Voice note and stop recording. Adjust Start and End, fine-tune by 20 ms, undo, loop the selection, reset or send. The waveform has a playback cursor. Open a received DU AAC file and tap Edit copy. Review it and choose Save copy to save locally. It cannot send automatically or overwrite the chat attachment. |
| 78 | Editing document scans | Tap + → Scan pages to PDF. Keep a page, choose Edit and arrange pages, pick the page and select Read and edit text. Correct recognition errors. Replace page creates a plain-text page in the draft. Use Restore original to recover the initial scan before sending. Confirm every page, create the PDF and confirm separately before sending. |

## Media limits

- Received waveform editing supports a single AAC track up to 8 MB and about five minutes, with 8–96 kHz mono or stereo. Existing playback is available for other supported formats. The minimum selection is 350 ms for longer notes. The controls step by 20 ms. Saved cuts align to encoded packets, so exact sample timing varies.
- Text recognition runs on the phone using the bundled Latin-script model. Check names, numbers and punctuation. Replacing a page removes its photographs, signatures and formatting from that draft page. Keep the original page for forms. Each replacement must fit a single page and stay within 6,000 characters. A document can contain up to eight pages. Rotating, trimming or converting an edited page to greyscale makes it an image again. This editor works on DU scan drafts. It cannot edit arbitrary PDF files.
- Save local copies only to a trusted location. Selecting a cloud folder can upload the copy through your storage provider.

## Verification links

[Android suite](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911150) · [Layout and media checks](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911173) · [Final label and undo checks](https://github.com/Sentongoharuna/Haruna/actions/runs/51471710959) · [Server](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911179) · [Server APK](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911310) · [Isolated relay](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911202)

The live server is [DU Call Server 6.3.2](https://du-call-network.haruna52.chatgpt.site). It keeps 6.3 in the numeric version field for compatibility. Its [health page](https://du-call-network.haruna52.chatgpt.site/health) reports configured wake support. No dedicated TURN relay was active at release. The isolated relay test uses separate test infrastructure.
