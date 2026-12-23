# DU Camera 92 V299.07 and DU Call Server 6.2

This maintenance release covers the [28 unfinished entries from V299.06](Camera92-upgrades.md). The numbers match the original 100-item list. [Update and test both phones](Camera92-29907.md).

**Implemented** describes a working code path available for testing. **Partial** means further implementation or measurement remains. **Device** requires physical hardware. **External** requires infrastructure or an independent reviewer. These are engineering statuses. The build does not establish performance against competing apps.

| # | Status | Work and limits |
|---:|---|---|
8 | Device | Exercise locked-screen answer, mute and hang-up from a paired watch, car and headset. Existing Telecom support remains in place.
11 | Partial | The server can wait for a new event during a signed foreground socket request and return it before the next client poll. Connections are recycled on network changes. The wait is bounded and the app renews it. Background delivery still relies on Firebase and HTTPS.
12 | Partial | Timing now starts at answer before audio preparation. Decode and network stages can be compared to sound on the handset. Audible delay and the two-second target require handset measurements.
14 | Device | Network callbacks invalidate a stale socket and accelerate resynchronisation. Test Wi-Fi and 5G in both directions, including Wi-Fi-only mode. No interruption target certified.
16 | Implemented | Existing incremental mail cursors now combine with negotiated gzip for larger HTTPS mail pages. Small replies stay uncompressed. Tests compare decompressed rows with the uncompressed page.
17 | Partial | Server-Timing reports action duration and Connect can show the latest value. This excludes network and signature processing. Production load and query timing still need measurement.
19 | External | No dedicated TURN hosts are configured. The Sites worker operates over HTTP and cannot serve the UDP relay ports. Three reachable hosts and individual credentials are still needed.
20 | Partial | ICE and historical route scores remain available. Temporary TURN tests cannot rank routes from Uganda without real regional endpoints.
22 | Device | Validate speech intelligibility in actual traffic, wind and office noise.
23 | Device | Test speakerphone echo with two people talking at once in a room and a vehicle.
28 | Device | Verify Galaxy Buds connection changes during calls and when the lock screen is active.
35 | Partial | Display available send and receive codec names and an efficiency signal when the encoder reports one. Physical hardware acceleration cannot be inferred from a codec name.
36 | Partial | Backlit portrait applies a bounded gradual luma correction to a dark centre with a brighter surround. Chroma stays untouched. This uses framing, without face detection or skin retouching. Real skin tone and texture comparison is pending.
38 | Device | Optionally request 30 fps with effects on capable cameras with memory and power headroom. Verify actual output on both cameras under sustained load.
39 | Partial | Optional digital stabilisation estimates short movements, limits the crop and rejects ambiguous or large shifts. Backlight compensation and native Camera2 controls complement the crop. Test walking, rapid pans and exposure changes in person.
46 | Partial | Favourite indicators respect hidden availability, can show both status and unread counts, and suppress protected message details. Physical launcher sizing and refresh behaviour remain to be checked.
64 | Implemented | An optional 4K detection path prepares a Full HD MP4, respecting portrait orientation. Users confirm delivery. The original sharing path stays available. Local codecs and free space are required.
74 | Implemented | A managed group keeps its voice-room entry across sessions. Members join muted. A membership change closes the session. A new session opens on demand. Empty rooms do not keep a microphone or a server running.
75 | Partial | Separate 12-person voice conferences use peer connections, a lower per-peer cap and no video tracks. Server tests verify 12 seats and rejection of a thirteenth. Live concurrent audio under load remains unverified. Video meetings still have eight seats.
80 | Device | Recognition model files are available for US and Indian English, French and Spanish. Check real speech and accents independently of translation.
81 | Partial | Web status now has a responsive Island header, touch targets and separate voice/video limits. Communication status includes server timing when available. Full visual consistency still needs review.
83 | Implemented | Direct message notification replies use the local outbox and require previews, an unlocked device, the correct account and an unprotected direct chat. Group replies require opening the conversation.
87 | Device | Phone and unfolded emulator checks include draft restoration. Physical hinge transitions, keyboard and multi-window behaviour still require an actual Fold.
88 | Partial | Reduced-motion settings now cover more Island effects, waveforms, scrolling and touch feedback. Check touch exploration on the intended phones.
91 | External | Local tests exercise access control, revocation and compression. An independent security audit remains outstanding.
93 | Implemented | Optional local Locked folder and chat-level protection with strong biometric or device credential on Android 11+. Suppresses previews, replies, file listings and chat counts. This gates the app UI. It cannot revoke existing exports or lock another phone.
98 | Partial | Monitor checks server availability, configured Firebase and public certificate expiry. GitHub scheduling can be delayed. Certificate replacement, operator alert receipt and independent production relays have not been verified.
99 | Device | Device battery and thermal readings at the beginning and end of supported direct calls give a comparison point. Power saver limits presence refresh and image processing. Battery readings include other apps and charging.

## Evidence and boundaries

- Server 6.2 has compatibility paths for prior clients. Use updated installations at both ends of the new voice modes.
- Run the disposable worker tests with Node 24 from cloud84 using `env -u DU_SERVER node check.mjs`. They exercise room membership changes, access denial, voice capacity, compression, file replay, and mocked Firebase handling.
- The local image tests exercise bounded tone mapping, gradual changes, flat scenes and moving patterns. The earlier [lab measurements](https://github.com/Sentongoharuna/Haruna/blob/cf0d4af36cb1e580e973d76e90400af3435de8ec/docs/Camera92-lab.md) describe V299.06 only.
- Production health reports configuration. Call signalling can work without TURN, though restrictive networks may prevent audio or video. No paid resources were created.
