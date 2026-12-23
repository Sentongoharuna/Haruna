# DU Camera 93 · release verification

[Download V299.08](https://github.com/Sentongoharuna/Haruna/releases/tag/du-93-29908) · [Coverage and limits](Camera93-upgrades.md) · [Samsung setup](Camera93.md)

The release tag points to 541f231. The subsequent changes in this branch cover Android test instrumentation, the test runner and this record. The camera, companion and cloud runtime code is identical.

- Local builds passed 54 camera and 45 server unit tests, source contract checks and 28 ARM64 library checks. Both debug APKs use the Camera 92 V299.07 test signer. Public downloads of all seven assets matched the release files byte for byte.
- The [main Android run](https://github.com/Sentongoharuna/Haruna/actions/runs/51453939334) passed 16 of 17 jobs, including locked incoming calls, voice, isolated relay, camera, touch, grid and field monitoring. The Fold chat test exhausted the shared 90-second test limit.
- The [focused Android run](https://github.com/Sentongoharuna/Haruna/actions/runs/51456611653) passed all three jobs. The expanded chat test now has 175 seconds for the full sequence, with individual network checks unchanged. The phone sequence completed in 98.694 seconds and the Fold sequence in 97.432 seconds. The runs checked message and file delivery, receipts, draft restoration, widgets, archive handling, and switching Glass → Classic → Glass while preserving the account, prior appearance and test conversation. These durations include screenshot capture and deliberate waits.
- [Cloud service](https://github.com/Sentongoharuna/Haruna/actions/runs/51452221390), [server build](https://github.com/Sentongoharuna/Haruna/actions/runs/51452221296) and [isolated TURN checks](https://github.com/Sentongoharuna/Haruna/actions/runs/51452221322) passed. [Live health](https://du-call-network.haruna52.chatgpt.site/health) reported 6.3, readiness and configured wake support, with zero dedicated TURN relays.
- Physical Samsung testing is still needed for overnight visibility, actual Firebase delivery on each phone, fold posture, image quality, battery and heat. The automated results do not establish a reliability guarantee.
