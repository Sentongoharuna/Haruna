# DU Camera 93 on Samsung

[Download V299.08](https://github.com/Sentongoharuna/Haruna/releases/tag/du-93-29908) · [100 upgrades and checks](Camera93-upgrades.md) · [Test worksheet](Camera93-trials.csv) · [Cloud service](https://du-call-network.haruna52.chatgpt.site)

## Update without losing Camera 92

1. On each phone, save your DU recovery key privately. Open Messages → Phone tools → Move account and make an encrypted backup. Save its password separately and copy important original photos and videos to safe storage.
2. Download **DU-Camera-93-V299.08.apk** from the release. This is a signed ARM64 Android debug build for testing. Use the release file to get the same test signer as the Camera 92 V299.07 release.
3. In Samsung My Files → Downloads, tap the APK and choose **Update**. If installation is blocked by a signature conflict, keep Camera 92 installed. Uninstalling can erase private app data. The camera keeps its existing com.sentongoharuna.pulse.camera90 ID for local data and Firebase.
4. Check your DU number, a prior conversation, saved workflows, gallery and locked chats before updating your other phone. Camera 92 tools share the same data under both interfaces. An appearance file cannot restore messages.
5. **DU-Call-Server-6.3.apk** is optional. It hosts private sessions on a phone using the same companion package as 6.2. Ordinary DU calls already use the [internet service](https://du-call-network.haruna52.chatgpt.site). The companion and website each have their own Glass and Classic choice.

## Switch between the two interfaces

- On the **Workflow** screen tap **Glass** or **Classic**. Alternatively, finish recording, tap the camera Island → **Options and settings → Appearance and fold layout → Liquid Glass / Classic**.
- Choose **Liquid Glass** (default) or **Camera 92 Classic** and tap **Apply**. Reopen the screen to refresh its controls. **Back** discards a draft.
- In **Style** try Ocean Blue with Fine edges. **Access** includes text size, caption colours, contrast, feedback and Efficiency mode. The camera image and exported footage do not inherit the UI tint.
- In **Island** set Opening view to Console if you want search on every visit. Try Bottom and Right for one-handed use. On a Fold, test both displays.
- Under **Backup**, export an appearance draft, load a saved profile, restore defaults or open the original Interface Studio. Review a loaded draft before applying. Only 21 appearance settings transfer. Accounts, secret keys, messages and Android permissions stay separate.

## Use the Island

Open **DU Island · Activities and tools** from the camera when idle, tap the message list heading, or hold the DU logo in Phone. Tap the centre mode button to pick Micro, Compact, Standard, Expanded or Console. The arrows cycle live readings. The plus button changes size. Swipe the status strip sideways to cycle, vertically to resize, hold for Appearance or double-tap for your chosen shortcut.

In Console search **Production** for eight groups of tools. Try Record budget, Focus assistant and Review takes. On a camera adjustment with multiple values, tap **Dial** or **Precision dial**, turn the wheel or tap **Values**, then tap **Apply**. Cancel leaves the current value alone. Lens support varies.

Send a video copy in a conversation to compare size and a sample frame before sending. A failed sample may leave only file information. Keep the conversation open during conversion. History lists up to 48 anonymous session events and clears when the process exits.

## Check incoming calls on both phones

1. Open **Call check** on each phone. Allow notifications, sound, pop-ups and lock-screen alerts. On Android 14+ check full-screen access for DU. Review Samsung battery restrictions. Select whether caller details may appear when locked.
2. Check DU calls → Service status for Android push registration. Leave the listener enabled. Avoid force-stopping the app.
3. In Connection lab start a test. Use Wi-Fi on one phone and mobile data on the other. Lock the recipient and call after 10 minutes. Repeat at one hour, six hours and overnight, then switch directions.
4. Record push receipt, alert posting and screen focus separately. Check with your eyes and ears that the screen appears and the phone rings. Silence, decline and answer. Test caller cancellation and verify that the camera stays off when answering with voice.
5. Record observations in the [worksheet](Camera93-trials.csv). The earlier [timing sheet](Camera92-trials.csv) is available for detailed call timings. Keep numbers and private details out of bug reports.

## Limits of this test release

[Service health](https://du-call-network.haruna52.chatgpt.site/health) reports server readiness and configured wake support. Check delivery on each phone. Dedicated TURN relay count was zero at the release check. Restrictive networks may prevent media. The room limits of eight video and twelve voice participants are signalling limits. Test voice rooms with two phones first.

Glass uses Android drawing and optional system blur. Some older screens retain original dark controls and Samsung controls its lock screen and Now Bar. Physical Fold ergonomics, real overnight ringing, accessibility, battery, heat and sustained camera performance still need testing. See the implementation register for remaining work.
