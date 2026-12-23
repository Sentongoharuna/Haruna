# DU Camera 90 · Stage 10G engineering build

Camera 89 V299.02 at 81c1824 is the baseline. Its callserver directory matched the Server 5.5 branch at 651a641. Camera 90 V299.03 and the optional Android Server 5.6 companion use separate debug application IDs so the previous apps can stay installed. Their private data stays separate too. Save the recovery key and use the existing protected archive and device approval flow before moving a real account. Use test accounts first.

## What to try

* Open DU calls from the Island. Enable incoming alerts on the receiving phone. The call check shows Android background restrictions and links to battery, notification and full-screen settings. Samsung phones also have sleeping-app instructions. Android does not expose every vendor restriction.
* The 5.6 cloud worker adds call progress for pending invitations. Only the recipient can report a step. The caller ignores older steps and other call IDs. An alert posted to Android can be silent. Ringing means the receiving app observed ringtone playback. Answering precedes media connection. Old workers cannot forward these new events. The normal offer and answer path remains available.
* For one-to-one calls, open audio preferences and choose Presets before starting a call. The eight presets combine echo, noise and gain preferences with bitrate ceilings of 18–96 kb/s. Restore defaults returns to speech processing and 48 kb/s. Hardware support, WebRTC negotiation and the selected route determine actual processing. Check Music with headphones. Echo control and noise suppression are disabled for that preset.
* During a video call, tap the figures at the top of the picture. Auto starts the encoder at 360p and requests up to 1920 × 1080 capture on capable devices. Three consecutive good samples raise the encoder one level. Loss or congestion lowers it immediately. Full HD requires at least 8 Mb/s estimated outgoing capacity, under 150 ms round trip and under 1% loss for promotion. The encoder limit is 6 Mb/s. A measured FHD marker requires advancing counters and a frame at least 1920 × 1080 in either orientation. Arrows show sent and received dimensions, average fps and payload kb/s over each sampling interval. A dash means insufficient evidence. The setting alone proves no stream quality.
* Background effects operate at up to 15 fps. The mask can be computed at 640 × 360 and applied to the original planes. Power saving, thermal state and memory class limit capture at startup. The self-preview can also be smaller than the transmitted picture. Video recovery only changes the encoder limit. It does not unmute or reopen a paused camera.
* In DU Phone widget tools, save up to three favourites. Tap each action to choose Voice, Video, Chat, File, Email or Voice note. Voice is the default. Video starts with your camera off. File and email open composers. A voice note uses the recorder and its normal permission checks. Resize the widget for one, two or four compact tiles or a dashboard. Cell dimensions depend on the launcher. The larger active-call dashboard includes audio routing and end-call controls. Bluetooth device selection requires Android 12 or later.

## Deployment boundary

Installing the companion APK does not update the internet service. The public service was upgraded in place to 5.6 (Sites version 8). The public health check returned ready true, zero dedicated routes, turn false and wake false. GitHub Actions tested three temporary coturn instances on one disposable runner, including UDP, TCP, TLS and an outage alarm. Those instances expire after the job. The worker changes require no new database migration. Keep the previous release available for rollback.

Register com.sentongoharuna.pulse.camera90 in Firebase. Configure FB_PROJECT, FB_EMAIL, FB_PRIVATE_KEY, FB_ANDROID_KEY, FB_SENDER and FB_APP_ID through the service's private runtime settings. Never put the service account key in the APK, logs or source. Verify token registration with the new package. A successful Firebase send only confirms acceptance by Firebase. The background listener remains available as a fallback. Opting in schedules daily registration renewal with a network constraint. Pausing alerts cancels renewal. While the service is unreachable, the app can reuse valid one-hour TURN credentials from the same account for up to 50 minutes from issue. Android force-stop, channel settings, Doze and lack of connectivity can prevent delivery.

Use the existing cloud84/relay templates and watch88.py probes with three independent hosts and distinct secrets. Measure East Africa, Southern Africa and Europe from Uganda using two actual networks. Record UDP, TCP and TLS allocation, media delay and failures. Choose the primary from the results. Test with each route isolated. A configured route count does not measure connectivity. The companion page's checks run while visible. Continuous monitoring, alert delivery and a 99.99% availability claim require external infrastructure and a month of measurements.

## Verification

Run python3 ci/verify_source_contracts.py and run node check.mjs inside cloud84 with DU_SERVER unset. This uses an in-memory database and simulated Firebase and relay configuration. Run python3 ci/studio-sdk.py to retrieve the pinned Android library. With JDK 17, Gradle 8.13, Android SDK 36, CMake 3.22.1 and NDK 28.2.13676358, build with the following command.

    gradle -PduFieldStudio19=true -PduAbi40=arm64-v8a :callserver:testDebugUnitTest :callserver:assembleDebug :app:testDebugUnitTest :app:assembleDebug

Generate an empty worksheet with python3 ci/trials90.py trials.csv --create 3. Summarise it with python3 ci/trials90.py trials.csv. Use one sheet per handset pair and direction. Never enter names, numbers or keys. For push-only isolation use a controlled test build with polling suspended and token registration retained. The normal Pause action unregisters push. Leave inaccessible scenarios blank.

For each row, lock the receiver for the stated uninterrupted interval. Use a common clock or a single external recording. Measure received, posted and audible offsets from the caller's tap. Enter rang only for observed sound, missed for no ring, or blocked for a known restriction. Include blocked trials in the denominator. Record answer-to-two-way-audio and any network-switch gap separately. Repeat both directions over Wi-Fi and mobile data. Check reboot, network recovery, cancellation, linked devices, disabled alerts, blocked callers and duplicate delivery. Three repetitions are a smoke test. They cannot establish 99.9% reliability.

Compare WhatsApp, FaceTime on supported devices, Google Meet, Telegram, Signal and Zoom with the same measured network, lighting, distance, speech, fan, speakerphone and motion sequence. Record handset and platform differences, battery drain, video stats, delay, loss and blinded listening scores. No comparative ranking has been established.

## Operator checks

Run python3 cloud84/relay/health90.py /path/to/health90.sqlite once per minute from an independent monitoring host. It reports the last 24 hours of observed checks as JSON, counts unobserved minutes separately and exits 2 on unreachable service or missing configuration. Route nonzero exits and missed executions to the operator's existing alert system. The script measures signalling response and configuration only. Use watch88.py for actual relay connectivity and the handset trials for call delivery. No schedule or external alert destination was created by this build.

## Coverage of the proposal

| Items | Engineering scope and remaining work |
| --- | --- |
| 1–5 | Existing opt-in listener, boot recovery, Telecom and call notifications retained. Added registration diagnostics, notification retry, reconnect refresh and decline-to-chat. Independent push still needs Firebase and device tests. No new Telecom implementation. |
| 6–8 | Added background restriction detection, Samsung guidance, progress events and trial worksheet. Sleeping-app membership requires manual checking. Offline cannot be inferred from silence. Trials pending. |
| 9–15 | Added 48 kHz device request, adaptive sender limits, processing profiles and WebRTC jitter buffer acceleration. Opus negotiation, packet concealment and FEC remain WebRTC defaults. No custom separation of competing speakers. |
| 16 | Meter uses microphone statistics when available, otherwise received level. Loss, delay and estimated quality are displayed. No calibrated background noise measurement. |
| 17–20 | Five direct-call tiers, supported format selection and 6 Mb/s top limit. Peer decode capacity, sustained frame rate and actual bitrate need testing. No 60 fps mode. |
| 21–26 | Retained WebRTC default codec factories, existing shadow lift and camera autofocus. Added higher-resolution effects path and reduced segmentation input. Codec comparisons, face tuning, automatic lighting correction and stabilization remain open. |
| 27–28 | Interval statistics and recovery logic tested with synthetic samples. Both directions need live verification. |
| 29–34 | Existing three-route credentials and ICE controls, voice priority hints, health sampling and configuration change warnings. Large chat file transfers now yield at chunk boundaries for six seconds after congestion, renewed while congestion persists. Hosting, regional route measurements, live handover testing, call analytics and continuous alerts remain open. |
| 35–37 | Configurable favourite shortcuts and resizable layouts. Opt in with Show names and Photos and activity. Tap Refresh Home screen contacts for a snapshot of portraits, availability at the time checked and unread counts within the last 100 direct messages. Missed counts use the local call history. Photos stay in process memory. Layouts need launcher and Fold verification. |
| 38–39 | Session-checked audio and end controls, existing timer, return and mute, new direct chat, file, email and recorder shortcuts. The large widget shows connection quality. Video, Camera and Flip bring the active call onscreen. Video requests start with the camera off. Camera sharing requires a visible unlocked call. |
| 40 | Extended existing call and widget styling. A full visual and haptic pass across the other screens remains open. |
