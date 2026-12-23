# DU Camera 91 and Server 6.0 · 100-item tracker

This is a test release. **Changed** indicates implementation work in this branch. **Retained** identifies functionality already in Camera 90. **Partial** indicates a gap. **Open** needs implementation, hardware validation or external resources. None of these labels certify device performance. The [Samsung guide](Camera91.md) covers setup and the [worksheet](Camera91-trials.csv) separates visible and audible results.

| # | Status | Capability and remaining checks |
|---:|---|---|
1 | Changed | Incoming91 is a separate non-exported, secure incoming-call activity. Test a cold start.
2 | Changed | Android screen-on and show-when-locked requests with legacy flags on Android 7 and 8. Check One UI policy.
3 | Changed | Direct Call check, incoming channel and Android 14+ full-screen permission shortcuts.
4 | Changed | Bounded image decode, large portrait and optional identity visibility. No blurred backdrop.
5 | Partial | Saved alias and DU number with lock privacy. No identity verification badge.
6 | Changed | Answer, silence, volume key silence, decline and unlock to compose a reply.
7 | Retained | Video invitation can be answered with camera off. Verify first outbound frame requires consent.
8 | Partial | Existing Telecom service, earpiece and headset routing. Vehicle and watch interoperability unverified.
9 | Changed | Public call notification with redacted controls when permitted. Test denied full-screen access.
10 | Changed | Expiry, cancelled call and stale identity checks. Test linked devices and a second incoming call.
11 | Partial | Faster signed HTTP polling and adaptive background waits. Internet WebSocket migration remains open.
12 | Partial | Existing offer handling and preparation. No speculative capture. Measure pickup to first audio.
13 | Changed | Call-specific Firebase payload, deduplicated tokens, separate receipt and screen events.
14 | Partial | Existing network callbacks and retry, new bounded random backoff. Test 5G handover.
15 | Changed | Queued sends precede background downloads. Voice congestion suppresses file traffic.
16 | Partial | Compact call IDs and selected events. Compression and delta sync need measurement.
17 | Partial | Distinct device selection. Profile production query latency before further index changes.
18 | Changed | Single retry after expired OAuth response. Rejected-token cleanup and call polling backoff.
19 | Open | Authenticated NAT-aware coturn configuration and tests included. Three real hosts still required.
20 | Partial | WebRTC ICE and existing route history. No cross-region measurements yet.
21 | Retained | Adaptive speech caps with WebRTC processing. Verify microphone and actual codec rate on Samsung.
22 | Partial | Existing noise suppression and presets. Traffic and wind comparison outstanding.
23 | Partial | Existing echo cancellation. Speakerphone and vehicle tests outstanding.
24 | Retained | Configurable automatic gain control. Measure clipping on real microphones.
25 | Partial | WebRTC loss handling. Explicit FEC negotiation and impairment tests outstanding.
26 | Partial | Default adaptive WebRTC buffer. No new manual delay tuning.
27 | Retained | Eight voice profiles plus restore defaults in Audio setup.
28 | Partial | Existing Bluetooth device routing. Galaxy Buds switching tests outstanding.
29 | Changed | Video and audio congestion can defer transfers. Existing emergency tier and progressive recovery.
30 | Changed | Audio jitter joins measured loss, round trip, microphone activity and voice quality. No noise floor estimate.
31 | Changed | Prefer supported 30 fps direct formats within selected dimensions. Verify motion, both cameras and thermal state.
32 | Retained | Automatic quality policy includes Full HD. Requires supported capture and network.
33 | Retained | Five output tiers from 180p through 1080p. Unit tests cover downshift and recovery.
34 | Retained | Adaptive sender caps up to 6 Mbps. Sustained throughput not certified.
35 | Open | Hardware H.264, VP8, VP9 and AV1 pair matrix and ranking.
36 | Open | Facial detail and colour comparison with reference material.
37 | Partial | Existing optional luma lift. No new temporal denoising.
38 | Partial | Existing heat, power and memory limits for high-resolution effects. Validate output frame rate.
39 | Open | Additional optical stabilisation, exposure and walking-call tuning.
40 | Retained | WebRTC TX and RX frame, bitrate and resolution counters. FHD denotes measured dimensions, not 30 fps.
41 | Changed | Keypad letters, long-press zero for +, cursor and selection-aware editing, hold backspace to clear.
42 | Changed | Search contacts with phone numbers by email and linked DU handle. Tap an email address to open the mail app.
43 | Retained | Rules76 keypad matching. Check international names and number formats.
44 | Partial | Long-press direct chat for calling. Documents from call history and existing widget email actions.
45 | Retained | Local DU activity, video and missed filters, dates, search and CSV export.
46 | Partial | Existing favourites and widgets. Live presence across every entry pending.
47 | Partial | Existing availability indicators. Privacy-controlled global presence pending.
48 | Changed | Exact duplicate phone numbers can be reviewed and grouped under one result in DU search, with undo. Android contacts and unrelated numbers stay independent.
49 | Changed | Schedule a callback through an editable system calendar event. User chooses the reminder and saves.
50 | Changed | Direct service status, ring settings, call check and connection history.
51 | Changed | Pin, archive, restore, session draft preview and direct call shortcuts.
52 | Changed | Faster foreground thread sync. Compare data and battery costs.
53 | Retained | Existing queued state and encrypted acknowledgements. Check multi-device delivery.
54 | Retained | Local encrypted outbox and connected-work retries.
55 | Changed | Swipe a message right to quote it. Tap a new quote to read the original if it is still in the same local conversation.
56 | Retained | Existing edit and removal events. Test offline linked devices.
57 | Changed | Expanded emoji picker and per-member reaction removal.
58 | Changed | Search author, text, quoted content and MIME type. Member, voice and shared-link lists.
59 | Changed | On-device pins, archive and group, latest-new and queued filters. Custom folders pending.
60 | Partial | Session-only drafts. Scheduled send and rich formatting remain open.
61 | Partial | Priority-aware chunk processing. No new parallel upload protocol.
62 | Changed | Reject invalid lengths, recover oversized partials, preserve authenticated resumable chunks.
63 | Changed | Low data and detail JPEG previews with actual output size. Original sharing stays available.
64 | Partial | Original documents up to 256 MiB. No automatic 4K transcoding.
65 | Changed | Voice note pause, resume and elapsed recording time excluding pauses. Preview and discard retained.
66 | Changed | Audio play, pause and 0.5× through 2×. Continuous playlist pending.
67 | Retained | Existing supported file previews and save-copy workflow.
68 | Changed | Capture or pick up to eight page images, review and share as a PDF. No OCR or automatic perspective correction.
69 | Retained | Transfer centre with progress and retry tools.
70 | Changed | Defer transfers on high jitter, video congestion and urgent queued text.
71 | Retained | Persistent encrypted group histories for up to eight members.
72 | Partial | Existing meeting moderators. Dedicated chat administrator roles pending.
73 | Partial | Meeting invitations exist. Revocable, expiring chat QR links pending.
74 | Partial | Existing group calls and participant calling. Persistent voice rooms pending.
75 | Partial | Eight-seat meetings. Larger conferences require a separate media architecture.
76 | Retained | Explicit Android screen sharing consent. Check revocation and background transitions.
77 | Retained | Existing planner, calendar and meeting invitations.
78 | Changed | Public single-choice polls in direct and group chats with visible voters and withdrawal. Uses reactions, so update both phones.
79 | Changed | Group participant, voice, pinned and shared-link views with bounded local history.
80 | Partial | Existing caption controls. New language packs and accuracy checks pending.
81 | Partial | Existing Island design extended to ring and call navigation. Full visual redesign pending.
82 | Retained | Existing duration, call status and controls.
83 | Partial | Existing notifications and privacy. Expanded inline actions pending.
84 | Retained | Configurable favourite call, video, chat, email and document actions.
85 | Retained | Compact, standard and expanded widget variants. Physical launcher sizing unverified.
86 | Retained | Existing timed call controls and return actions. Verify Bluetooth and video on hardware.
87 | Partial | Existing wide two-column layouts and new chat controls. Hinge testing pending.
88 | Partial | Existing touch scaling and feedback. Further reduced-motion testing pending.
89 | Changed | Direct dialler, calls and Island shortcuts reduce dependence on Hub. Five-tab redesign pending.
90 | Changed | Call check includes channel importance, permission and direct correction actions.
91 | Partial | Existing encrypted mail and WebRTC. Independent protocol review outstanding.
92 | Retained | Existing linked-device approval and removal.
93 | Partial | Lock-screen identity opt-in and secure incoming window. Biometric chat folders pending.
94 | Retained | Blocking and server request limits. Additional abuse review pending.
95 | Retained | Protected chat archive and recovery. Save media separately.
96 | Changed | Push, notification, focus and answer stages. Lock state stays local. No automated proof of audibility.
97 | Partial | Live dashboard, recent median response time and rolling health script. Continuous external monitoring pending.
98 | Partial | Three-relay recovery tools. Independent hosting, certificate rotation and alert destinations pending.
99 | Partial | Short polling bursts, slower idle chat refresh and existing thermal controls. Measure battery use.
100 | Changed | Policy tests, simulated Firebase retry, TURN configuration tests and separate locked-screen visibility worksheet. Physical matrix pending.
