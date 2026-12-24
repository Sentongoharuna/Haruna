# DU Camera 93 V299.11 · test record

[Release files](https://github.com/Sentongoharuna/Haruna/releases/tag/du-93-29911) · [Guide](Camera93-29911.md) · [Eight changes](Camera93-29911-upgrades.md) · [Blank worksheet](Camera93-29911-trials.csv)

The release tag points to `eb14cef`. It contains the same Android sources as `d4f2a1e` and adds the setup guide and checks. Both APKs are debug test builds signed with the previous test certificate. The main app retains its original Camera 90 package identifier for updates.

| Test | Result |
| --- | --- |
| Build and installation files | 62 camera and 45 server unit tests passed. Source checks, 28 ARM64 libraries, the archive integrity check and both signing certificates passed. All seven public downloads matched the local files byte for byte. |
| [Android suite](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911150) | All 17 jobs passed on the first V299.11 revision, including locked alerts, voice, isolated relay, phone and Fold chat, camera, touch, grid and monitoring. |
| [First layout checks](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911173) | All three jobs passed. Visual review then caught undersized search result text under Extra large. |
| [Final focused checks](https://github.com/Sentongoharuna/Haruna/actions/runs/51471710959) | All three jobs passed on the final application code. These tests cover the revised label size, a 20 ms voice-note selection adjustment and undo, AAC peak detection, on-device text recognition of a generated Latin-script test page, two finishes, header actions, search, contrast and six widget layouts. |
| [Cloud service](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911179), [optional server APK](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911310) and [isolated TURN](https://github.com/Sentongoharuna/Haruna/actions/runs/51469911202) | Passed. The live service was upgraded to 6.3.2 with the existing audience and data bindings. [Health](https://du-call-network.haruna52.chatgpt.site/health) reported ready, wake enabled and zero dedicated TURN relays. |

## Phone and Fold screenshots

These are scaled Android emulator captures. Each row shows Appearance and the open Island in Liquid Black and Pure White. Static captures do not verify hardware refraction, vibration or real Fold posture changes.

![Phone emulator](Camera93-29911-phone.jpg)

![Unfolded layout](Camera93-29911-fold.jpg)

## Results still needed

Use the worksheet to record each physical Samsung's home-screen behaviour, Now Bar, accessibility and two-phone regression checks. Incoming call visibility and the ongoing call indicator are separate measurements. Neither device was available for overnight testing. Server readiness alone does not demonstrate Firebase delivery or connectivity through restrictive networks.
