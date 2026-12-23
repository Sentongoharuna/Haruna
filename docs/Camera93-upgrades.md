# DU Camera 93 · implementation register

V299.08 · [Setup](Camera93.md) · [Test sheet](Camera93-trials.csv) · [Android checks](https://github.com/Sentongoharuna/Haruna/actions/runs/51453939334)

This register maps the 100 design areas to the Android and web projects. **37 new** identifies changes in this release, **41 retained** identifies Camera 92 functionality still used here, and **22 partial** identifies areas with remaining design, hardware or verification work. A code entry does not certify performance on a device. Each check below is a test to run.

Android classes are under app/src/main/java/com/sentongoharuna/pulse. Widget layouts are under app/src/main/res/layout. Glass is the default in this build. Classic reuses the prior interface and shares the same account and media. The external service and companion have independent theme switches.

## 1–10 · Appearance

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
1 | Glass surfaces | Partial | `Glass93` | Gradients, translucent panels and optional Android window blur. No optical refraction. Try a bright preview and a dark chat.
2 | Control outlines | New | `Glass93` | Compare Fine, Bright and High contrast on adjacent controls.
3 | Colour accents | New | `Glass93` | Try Adaptive on Android 12+ with two wallpapers. Earlier devices keep a fixed palette.
4 | Six finishes | Partial | `GlassStudio93` | Preview all six. Pure White uses dark backplates outside Appearance for light text and monitoring.
5 | Surface tuning | New | `GlassProfile93` | Change opacity, highlights and corners independently, then reopen a panel.
6 | Typography | Partial | `GlassStudio93` | Check tabular readings and enlarged text. Older labels retain their type settings.
7 | Illustrated controls | Partial | `GuideArt87` | Change Island illustration size. Existing icon sets remain in specialist screens.
8 | Control motion | New | `Surface76` | Check the soft rebound on release, faster Quick presses and Reduced motion on shared controls.
9 | Touch feedback | Partial | `WorkflowTouch` | Try the dial with light, firm and off. Some original controls retain system feedback.
10 | Two base interfaces | New | `GlassStudio93` | Select Classic, Apply, reopen, then return to Glass. Confirm the account and prior custom theme are intact.

## 11–20 · Dynamic Island

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
11 | Island entry points | Partial | `GlassIsland93` | Open from workflow, phone, messages, gallery and editor. Some older tools only expose a styled header.
12 | Five Island sizes | New | `GlassIsland93` | Tap the centre mode and try Micro, Compact, Standard, Expanded and Console.
13 | Concurrent activity | New | `GlassIsland93` | Cycle battery, calls, camera and export readings. Check the live values against the active tasks.
14 | Alert priority | Partial | `GlassIsland93` | Incoming call and device warnings lead the list. Arbitrary per-user ordering is unavailable.
15 | Live audio | Retained | `Wave76` | Compare an active call with a silent one. Confirm the wave disappears after hang-up.
16 | Progress strip | New | `GlassIsland93` | Cycle to a task reporting a percentage and confirm the strip advances.
17 | Reach and position | New | `GlassProfile93` | Try three anchors, widths and horizontal positions. Small windows limit width.
18 | Gestures | New | `GlassIsland93` | Swipe the status strip sideways and vertically, double-tap a shortcut and hold for Appearance.
19 | Camera alerts | Retained | `SignalLights` | Inspect low space and power warnings on compatible hardware.
20 | Activity history | New | `History93` | Filter, open and clear up to 48 generic session entries. Restarting the process clears the list.

## 21–30 · Camera

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
21 | Viewfinder | Retained | `CameraLayout21` | Check preview framing and unobstructed recording with each base.
22 | Quick controls | Retained | `ViewfinderControls` | Pin an adjustment and check that it survives switching interfaces.
23 | Precision adjustment | New | `Precision93` | Turn the wheel or select Values, Cancel and then Apply. Check the chosen value on a supported lens.
24 | Lens selector | Retained | `ViewfinderControls` | Change lens and inspect available zoom and adjustment ranges on the phone.
25 | Shooting mode selector | New | `ShootingDial` | Check selected and inactive edges while switching shooting modes.
26 | Capture telemetry | Retained | `DevelopUgandaLiveReadout` | Compare live readings with a recorded clip. Confirm unsupported metrics stay unavailable.
27 | Focus assistance | Retained | `FieldFocusAssistant` | Open from Console and test supported focus tools near and far.
28 | Light scopes | Partial | `Field58` | Inspect exposure tools. Independent resize handles for each scope remain open.
29 | Horizon | Retained | `CameraLayout21` | Rotate the device and check the level against a fixed horizontal line.
30 | Clear preview | Retained | `ViewfinderControls` | Hide controls and restore them without losing settings.

## 31–40 · Production

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
31 | Production navigation | New | `GlassIsland93` | In Console choose Production and try each of eight paired shortcut groups.
32 | Saved workflows | Retained | `WorkflowSetup` | Reopen a saved setup under each base and compare settings.
33 | Run sheet | Retained | `ProductionRunSheet` | Log a take and reopen its note and timestamp.
34 | Recording budget | New | `ProductionRunSheet` | Change bitrate, copies and reserve. Compare capacity, fill bar, heat and battery.
35 | Field monitor | New | `FieldMonitor58Activity` | Check the Island entry and monitor overlays with a live input.
36 | Live cutting | Partial | `DevelopUgandaV264LiveCutDirector` | Test switching sources. The control frame changed, while parts of the mixer retain their previous layout.
37 | Colour studio | Partial | `DevelopUgandaColorStudioActivity` | Test a saved look and compare exports. Some grading controls use their original layout.
38 | Editor | Partial | `DevelopUgandaEditorActivity` | Open the Island, trim and export. The underlying timeline interaction is unchanged.
39 | Live streaming | Partial | `DevelopUgandaRtmpsLiveActivity` | Check the header and existing stream controls on an authorized endpoint. No new streaming infrastructure.
40 | Delivery queue | Partial | `DevelopUgandaDeliveryQueueActivity` | Open via Console and compare queue progress. Some queue detail screens retain their layout.

## 41–50 · Dialler and contacts

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
41 | Dialler | New | `DuPhone76` | Enter digits and hold the DU logo to open the Island.
42 | SIM and internet routes | Retained | `DuPhone76` | Check which call type is selected before dialling. SIM availability depends on Android permissions.
43 | Adaptive caller artwork | New | `CallPortrait93` | Inspect the portrait tint and generic fallback. Check that a hidden portrait cannot affect the colour.
44 | Contact cards | Retained | `DuPhone76` | Open an address book entry with and without contact permission.
45 | Favourite actions | Retained | `DeskWidget86` | Use separate call, video and chat actions on a trusted favourite.
46 | Presence | Retained | `Chat86Activity` | Compare permitted presence with a contact hiding availability.
47 | Call records | Partial | `DuPhone76` | Check SIM and DU histories separately. A single merged timeline remains open.
48 | Contact search | Retained | `DuPhone76` | Find a name by keypad digits, then use text search.
49 | Missed calls | Retained | `Pulse87` | Miss a test call and call back from the log.
50 | Phone settings | New | `GlassIsland93` | Open Phone settings directly from Console and confirm the existing choices.

## 51–60 · Incoming and active calls

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
51 | Incoming call panel | New | `Incoming91` | Check the circular portrait and pulse. Silence or switch to Reduced to suppress the pulse. Verify anonymous mode on the lock screen.
52 | Lock-screen readiness | Retained | `Check88` | Review notification permission, full-screen access and Samsung battery limits on both devices.
53 | Incoming actions | Retained | `Incoming91` | Test Answer, Decline, Silence and a reply requiring unlock.
54 | Delivery stages | Retained | `IslandAppCallState` | Compare invitations with actual phone responses. Notification acceptance alone cannot establish visibility.
55 | Speech indicator | Retained | `Wave76` | Compare microphone activity and mute with an actual conversation.
56 | Video layout | Retained | `IslandLanCallActivity` | Return from picture-in-picture and check camera privacy and controls.
57 | Measured resolution | Retained | `VideoLink78` | Compare send and receive statistics with the displayed quality. The requested resolution may differ.
58 | Connection quality | Retained | `VideoLink78` | Inspect latency and loss before and after switching networks.
59 | Minimized controls | New | `GlassIsland93` | Toggle mute and return to a live DU call from Compact or larger.
60 | Call summary | Retained | `Cloud84` | Open DU log and inspect a missed and a completed call.

## 61–70 · Messages

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
61 | Conversation list | New | `Chat86Activity` | Check the new background and contrast in both interfaces.
62 | Message bubbles | New | `Chat86Activity` | Compare incoming and outgoing corners with the default rounded style.
63 | Message composer | Partial | `Chat86Activity` | Send text and an attachment using shared controls. Some input rows keep the prior design.
64 | Delivery indicators | Retained | `Mail86` | Send offline, reconnect and verify receipt on the other device.
65 | Voice notes | Retained | `Chat86Activity` | Record, cancel, record again and send a short voice note.
66 | Playback | Partial | `Chat86Activity` | Play a received note and check interruption handling. Advanced waveform editing remains open.
67 | Quoted messages | Retained | `Chat86Activity` | Reply to a message and confirm its quoted context on the second device.
68 | Message actions | Retained | `Chat86Activity` | Long-press a message and verify permitted actions.
69 | Locked chats | Retained | `Chat86Activity` | Reopen a protected chat and check that unlocking is required.
70 | Group conversations | Retained | `Chat86Activity` | Check membership, messaging and group call entry on two accounts.

## 71–80 · Meetings and transfers

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
71 | Meeting entry | Partial | `IslandLanCallActivity` | Inspect pre-join camera and microphone state. The lobby retains original controls.
72 | Meeting grid | Retained | `MeetingStage79` | Check tile layout during joins, leaves and rotation.
73 | Active speaker | Retained | `MeetingStage79` | Take turns speaking and inspect the active border.
74 | Saved rooms | Retained | `Planner80` | Reopen a scheduled room and check its saved details.
75 | Meeting controls | New | `IslandLanCallActivity` | Check glass surfaces and muted and active control states in a meeting.
76 | Live text | New | `DuLiveText` | Use Access to change caption colour and backing. Check legibility during a supported meeting.
77 | Attachments | Retained | `Chat86Activity` | Select a document, inspect the recipient and cancel before retrying.
78 | Document scan | Partial | `Chat86Activity` | Try a multi-page PDF up to eight pages. Full document editing remains open.
79 | Transfer speed | New | `Mail86` | Check speed and time remaining during a long transfer with enough progress samples.
80 | Review video copy | New | `VideoCopy92` | Compare file sizes and sample frames before sending. Samples need a compatible decoder, Android 8.1+ and at least 540 dp of screen height.

## 81–90 · Widgets and Fold

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
81 | Favourite widget | New | `du_compact93.xml` | Add a compact widget and check its actions under Glass and Classic.
82 | Dashboard widgets | Partial | `du_desk93.xml` | Resize on the Samsung launcher. Exact grid options depend on the launcher.
83 | Active-call widget | Retained | `DeskWidget86` | Try supported controls during a DU call. Check that they clear at hang-up.
84 | Android call surfaces | Retained | `Incoming91` | Check notification controls during a locked call. Android governs promotion.
85 | Samsung Now Bar | Partial | `Incoming91` | Check available system call indicators. No proprietary Now Bar integration is claimed.
86 | Locked privacy | Retained | `Check88` | Hide caller identity, lock the phone and check both the shade and full-screen UI.
87 | Fold layouts | Retained | `InterfaceStudio` | Switch cover and inner screens and inspect controls on each.
88 | Fold posture | Retained | `CameraLayout21` | Check hinge clearance and rotation on a real Fold.
89 | Adaptive width | New | `GlassIsland93` | Compare narrow portrait, landscape and large windows. Check the search keyboard.
90 | One-handed reach | New | `GlassStudio93` | Choose bottom left or bottom right and reopen the Island.

## 91–100 · Settings and verification

ID | Feature | Scope | Code | Test and limits
---|---|---|---|---
91 | Tool search | New | `GlassIsland93` | In Console search 32 routes including Production and Call check.
92 | Settings guidance | New | `GlassStudio93` | Read the guidance under each of the 20 Glass controls before applying.
93 | Permission overview | New | `GlassIsland93` | Open Permissions, compare with Android settings and launch Call check.
94 | Service dashboard | New | `cloud84/worker/index.js` | Toggle the web theme and inspect health, response time and session failures.
95 | Connection lab | Retained | `Check88` | Start a test and compare the push, alert and screen focus events on a locked phone.
96 | Accessibility | Partial | `GlassStudio93` | Try large text, contrast, reduced motion and TalkBack. A full accessibility audit remains open.
97 | Power modes | New | `Glass93` | Compare Balanced, Ultra and Efficiency on a device supporting blur.
98 | Heat protection | New | `Glass93` | Confirm saver, recording and high thermal status suppress supported Island blur.
99 | Profile transfer | New | `GlassProfile93` | Export and reload settings, inspect the draft and Apply. Only the appearance allowlist transfers.
100 | Regression verification | Partial | `GlassProfile93Test` | Check the automated results, then record physical tests in both interfaces. Overnight and sustained load trials remain open.
