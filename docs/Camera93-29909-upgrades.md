# DU Camera 93 V299.09 · maintenance register

[Setup](Camera93-29909.md) · [Samsung worksheet](Camera93-29909-trials.csv) · [Earlier register](Camera93-upgrades.md)

These are the 22 entries marked partial in V299.08. The numbering follows that release. All have changes in this update. The other 78 entries have no new scope.

- **Implemented** means the requested control or workflow is present. Real media and networks still require testing.
- **Bounded** describes a specific improvement with limits listed in the row.
- **Device** identifies work whose final result depends on the phone, operating system or launcher.

ID | Area | Scope | Code | How to check and remaining limits
---|---|---|---|---
1 | Glass surfaces | Bounded | Finish09 | Open the Island on Android 13 or later. Its curved edge refracts a generated colour field on supported hardware. It never samples the camera image or captures other apps. High contrast, opaque mode, heat, recording and power saving can suppress this effect.
4 | Six finishes | Bounded | Finish09 | Choose Pure White and reopen Phone, Messages and the Island. The theme now extends beyond the preview. Specialist monitoring surfaces, camera overlays and some legacy screens retain dark backgrounds.
6 | Typography | Bounded | Surface76 and Finish09 | Set Island text to Large. Check shared action buttons and production readings. Older fixed-height tools still need checks with system text at maximum size.
7 | Illustrated controls | Bounded | Finish09 | Change Island icon size and compare the editor timeline, live cut grid, grade wheels, broadcast waves and delivery tray. Original icons remain in other tools.
9 | Touch feedback | Bounded | Glass93 and WorkflowTouch | Compare Light, Firm and Off on workflow buttons, the dial and production actions. Individual haptic preferences and Android settings still take precedence. Test actual vibration on hardware.
11 | Island entry points | Bounded | Finish09 and GlassIsland93 | Tap the heading in the queue, editor, grading, live cut, RTMPS, gallery or meeting preflight. Hold it for Appearance. Older dialogs without a DU heading can still require returning to their parent.
14 | Alert priority | Implemented | GlassProfile93 and Order09 | Choose Appearance → Island → Activity priority. All 24 orders of Alerts, Calls, Camera and Transfers are available. Incoming calls always lead. Import a V299.08 profile and check the original order.
28 | Light scopes | Implemented | LightScopeDeck | Move the height slider in Surface, Trails, Field or A/B. Switch away and return. Each scope and Field submode remembers its own height from 218 to 506 dp. Reset height restores 338 dp for that view.
36 | Live cutting | Implemented | DevelopUgandaV264LiveCutDirector | Check source and mixer cards, action outlines, text sizing and Reduced motion. Confirm the selected source on a test recording. The underlying switching logic stays intact.
37 | Colour studio | Implemented | DevelopUgandaColorStudioActivity | Try a grading preset and change the selection. Check active borders, the illustrated heading, labels and touch response. UI colours leave source pixels and swatches unchanged.
38 | Editor | Implemented | DevelopUgandaEditorActivity | Select an indexed clip and tap the frame readout. Move one, ten or thirty frames in either direction. The editor pauses and clamps to the trim boundaries. Compare with the existing single-frame buttons.
39 | Live streaming | Implemented | DevelopUgandaRtmpsLiveActivity | Inspect the live state heading, metric panels and RTMPS controls. Test only against your own destination. No stream is started by this release.
40 | Delivery queue | Implemented | DevelopUgandaDeliveryQueue | Open Delivery queue through Console. Tap its heading to return to the Island. Check an empty queue and a delivery detail card with measured progress. Confirm destinations remain unchanged.
47 | Call records | Implemented | Routes76 and Order09 | Phone → Recent merges up to 100 recent SIM and DU records by time. Equal timestamps remain separate. Revoke SIM history permission and check DU entries. Hidden history suppresses DU identities and shortcuts.
63 | Message composer | Implemented | Chat86Activity | Type a multi-line draft, add a file, rotate and reopen the conversation. Check the larger attach and send targets and the 3500-character limit.
66 | Playback and voice-note editing | Bounded | VoiceCut09 and Share86 | Record a note and tap Stop. Use Start and End against the recorded amplitude trace. Play the selection or reset, then send or discard. Cuts align to AAC packets. Received audio has a seek bar and speed controls. Received files are never edited in place.
71 | Meeting entry | Implemented | Planner80 | Review muted entry and camera-off status, test the camera or microphone privately and exit. Verify that participants still join muted. Real microphone and camera behaviour needs device testing.
78 | Document scan | Bounded | Scan91 in Compose91 | Scan or choose images, keep a page, then choose Edit and arrange pages. Rotate, trim 5% margins, convert to greyscale, move earlier or later and remove a page. Review order before creating a PDF. The existing limit is eight pages. Text editing and OCR are outside this scan editor.
82 | Dashboard widgets | Device | DeskWidget86 | On Android 12 or later add a DU widget and resize through six compact and dashboard breakpoints. Check each tap on the actual launcher. Older Android versions and Classic use the previous sizing rules. Exact home screen cells depend on the launcher.
85 | Samsung Now Bar | Device | IslandAppTelecomService and Check88 | Open Call check on Android 16 or later and inspect Live Updates. During an active DU call verify the timer and promotion status. Android confirms notification promotion. Only Samsung controls Now Bar placement.
96 | Accessibility | Device | GlassStudio93, Surface76 and web dashboard | Use TalkBack to reach Apply, Island status and shared buttons. Test focus visibility and high contrast on the server dashboard. Test both displays at large text sizes. This release has no independent accessibility certification.
100 | Regression verification | Device | Maintenance09Test, MaintenanceProof09 and Proof86 | Review the linked test runs and repeat this sheet on both physical phones. Automated runs cannot establish overnight ringing, haptics, heat or battery life on your Samsung.
