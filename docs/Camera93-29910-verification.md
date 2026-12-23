# DU Camera 93 V299.10 · verification record

[Download](https://github.com/Sentongoharuna/Haruna/releases/tag/du-93-29910) · [Update on Samsung](Camera93-29910.md) · [All 22 items](Camera93-29910-upgrades.md) · [Physical test worksheet](Camera93-29910-trials.csv)

The signed ARM64 debug APKs are from commit `45f6b93`. It adds documentation to `e611107`, the Android code tested in the focused run. Both APKs use the same test signer as the preceding release. The seven public downloads matched the local files byte for byte.

## Checks and results

| Check | Result |
| --- | --- |
| Local Android builds | 59 camera tests and 45 companion tests passed. The source checks, 28 ARM64 library checks, APK signatures and source ZIP integrity check passed. |
| [Original Android run](https://github.com/Sentongoharuna/Haruna/actions/runs/51462959912) | 15 of 17 jobs passed including locked calls, voice, camera, recording, grid, touch and monitoring. Both chat tests caught a voice-note trimming issue in V299.09. Some AAC files start with negative timestamps. The corrected reader checks the track index for the end of a recording and skips preroll samples. |
| [V299.10 retest](https://github.com/Sentongoharuna/Haruna/actions/runs/51464875979) | All three jobs passed. Phone and Fold emulators rejected a reversed selection, trimmed a 200–950 ms AAC segment and verified its duration within 100 ms of the target. They also verified two-way messaging, read receipts, exact file contents, drafts, archive restoration and switching between Glass and Classic while keeping the account and test messages. |
| [Additional UI tests](https://github.com/Sentongoharuna/Haruna/actions/runs/51463376373) | Three jobs passed, covering the build and two display sizes. The UI tested here is unchanged by the audio fix. The tests check six widget layouts and exercise Appearance and Island controls. |
| [Cloud](https://github.com/Sentongoharuna/Haruna/actions/runs/51462959941), [server](https://github.com/Sentongoharuna/Haruna/actions/runs/51462959979) and [isolated TURN](https://github.com/Sentongoharuna/Haruna/actions/runs/51462959984) | Passed. The [live health response](https://du-call-network.haruna52.chatgpt.site/health) reported release 6.3.1, a numeric compatibility version of 6.3, wake support enabled and zero dedicated TURN relays. |

## Phone and unfolded layouts

Each image shows Liquid Black and Pure White in Appearance, then the Island in the same two finishes. The emulator uses simulated screen sizes. The images are scaled to fit.

![Phone appearance and Island](Camera93-29910-phone.jpg)

![Unfolded appearance and Island](Camera93-29910-fold.jpg)

## What still needs physical testing

Check the home-screen widgets in One UI, Now Bar visibility on compatible phones, TalkBack and large text, fold transitions, haptics and overnight ringing on both phones. Verify camera quality, real network transitions and battery use during a long call. The server health response cannot prove receipt of an individual Firebase notification. The TURN test uses an isolated relay. Direct calls may fail when a restrictive network requires a public relay.
