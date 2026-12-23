# DU Camera 92 · Samsung installation and test guide

V299.06 is an ARM64 Android debug build for testing. DU Call Server 6.1 is running at [DU Cloud](https://du-call-network.haruna52.chatgpt.site). Its [health check](https://du-call-network.haruna52.chatgpt.site/health) reports configured services. The Android companion is optional for private groups. Installing it does not add an internet relay.

## Update both Samsung phones

1. Save the DU recovery key privately. In Messages → Phone tools → Move account, make an encrypted backup and keep its password separately. Save originals separately.
2. Download the Camera 92 APK from the [Haruna test release](https://github.com/Sentongoharuna/Haruna/releases/tag/du-92-29906). Open Samsung My Files → Downloads, select the APK and tap **Update**. The old .camera90 application ID keeps the existing Firebase registration and app storage. The optional companion keeps its .callserver56 ID. If Android reports an incompatible signature, stop and keep the installed app.
3. Launch Camera 92 and check that your own DU number is still correct. Open the camera preview and tap the Dynamic Island. Select **Call check**. On Android 14 or later, tap **Lock screen** and permit full-screen calls. Android or device policy can restrict this.
4. In Call check, choose **Alerts** and enable notifications. Open **Incoming DU calls · pop-up and sound** if available. Choose Alert, allow pop-ups and enable lock-screen notifications in Samsung settings. If the channel is missing, enable alerts in DU calls, then reopen Call check.
5. The caller identity setting controls what appears on this device while it is locked. Keep caller identity hidden for privacy or enable **Show caller name, number and photo while locked** while unlocked. Android may separately hide notification content.
6. Open DU calls → Service status and check Android push. Close and reopen the status after a few seconds if needed. Leave the listener enabled. Do not force-stop the app.

## Test the visible call

In DU calls → Connection lab press Start test. Put one phone on Wi-Fi and the other on mobile data. Lock the receiving phone with its display off. Call it after ten minutes. Repeat in both directions and with the Fold closed and unfolded. Repeat after one hour, six hours and overnight. Test answered, silenced, declined, timed-out and caller-cancelled calls. Verify that no stale screen remains. Check that answering a video invitation leaves the local camera off. Reply requires unlocking.

- **Call push received · locked** means the Firebase handler saw the incoming-call signal while locked.
- **Alert posted · locked** means Android accepted a notification request.
- **Call screen focused · locked** means the dedicated activity obtained focus. Only the person at the phone can confirm actual visibility and sound.
- In the caller's UI the screen acknowledgement omits the lock state. Server 6.1 uses the existing signed signalling path and checks that the sender is the recipient of a pending call. Older clients can ignore unfamiliar stages.

For reproducible tests, copy Camera92-trials.csv for each direction. Fill in only observed trials. Use milliseconds from dial for push, receipt, posted alert, focus, visibility and sound. Measure answer-to-audio from tapping Answer. Record network switching interruptions separately. Use rang, missed or blocked for audible results. Leave unavailable measurements blank. Use both for the ordinary combined delivery path. Isolating the listener or push requires a controlled diagnostic setup. Summarise with python3 ci/trials91.py path/to/sheet.csv.

## What to try first in V299.06

1. Open **Messages → Connect → Privacy and speed**. Activity starts hidden. Select **Who can see my activity** only if you want to share it. **Messages lock** requires Android 11 or above and device security. Reopen Messages and verify authentication. Protect exports, saved files, widgets and other screens separately.
2. Leave **Persistent signalling** and **Paired uploads** on for normal use. To compare an unreliable connection, switch one off and repeat the same test. **Restore connection defaults** resets both switches.
3. In a direct chat choose **+ → Compare keys**. Compare the displayed keys with the other person using a separate trusted channel before marking them compared. A changed key requires comparison again.
4. Type a message, exit and reopen the chat to check the draft. Under Conversation choose **Format text** or **Schedule message**. Check **View scheduled messages** to cancel a pending send. Keep the sending phone online. This uses the phone's clock and background scheduler.
5. Choose **+ → Video · make smaller MP4**, choose a size and review the output before sharing. Keep the app open and allow free space for a copy. The file limit is 256 MiB.
6. Open **Connect → Managed groups → Create group**. Share an invitation privately. On the second phone select **Scan invitation** or **Paste invitation**. Each invitation works once within 15 minutes. After a membership change everyone should reopen the group from Managed groups. **Old threads still address old members.** Never send confidential updates to the old thread. Removal cannot erase past messages.
7. On Wi-Fi open DU calls and choose a speech model from the call setup options. Test captions in the selected language. Recognition quality varies by room, accent and phone. Audio decoded timing measures the software stage. Record when you actually hear the first word separately.

See the [39-item checklist](Camera92-upgrades.md) for limits and outstanding work.

## Additional messaging and phone controls

- In chat tap **+ → Scan pages to PDF**. Take a page photo or select an image, review it and keep it. Add up to eight pages in order. Tap **Create PDF** and confirm the size and page count. Scan pages are temporary. Avoid switching chats or closing the app until finished.
- Choose **+ → Photo · smaller copy** to preview the size and appearance before sending a JPEG. The original option still sends the original file, including metadata.
- Choose **+ → Create a poll** and enter a question and choices separated by vertical bars, for example `When should we meet? | Monday | Tuesday`. Tap the poll and select **Vote and view results**. Votes are visible and replace reactions. Use V299.06 on all participating phones.
- Swipe right or hold a message and select **Reply**. Tap a quote sent by V299.06 to read the original if available on this phone.
- In the phone dialler hold **0** for + or hold **⌫** to clear. In Contacts, search for an email or a linked DU handle. Tap an email address to open a draft. Under **Duplicate review**, pick one name for an exact shared number. Select **Show all separately** to undo. This changes DU search results only.

## Other controls

- **Connect** → View or Find chat. Hold a conversation for pin, archive, restore, voice and video actions. New and Queued filter the latest message. Text drafts are stored locally when leaving the chat. Search and member views are bounded to the most recent 10,000 messages.
- **Conversation options** → Voice notes, Shared links or Messages by member. Use Attach → Voice note for pause, resume and preview. Open an audio attachment for playback speed.
- **DU log** → select a call → Schedule a callback. The calendar opens with an editable event. Save to confirm. Send document opens the file picker for that DU conversation.
- **Connection lab** shows actual configured relay count. Zero means some carrier combinations may fail. See cloud84/relay/Oracle.md for optional infrastructure. The service does not make paid subscriptions or provision external servers.

## Build and verification

Use JDK 17, Gradle 8.13, Android platform 36, NDK 28.2.13676358 and CMake 3.22.1. Run python3 ci/studio-sdk.py, then python3 ci/verify_source_contracts.py. Use the following Gradle command.

    gradle -PduFieldStudio19=true -PduAbi40=arm64-v8a :app:testDebugUnitTest :app:assembleDebug :callserver:testDebugUnitTest :callserver:assembleDebug

Run node check.mjs inside cloud84 with DU_SERVER unset and Node 24. This exercises disposable SQLite and mock Firebase responses. Run python3 -m unittest test_setup in cloud84/relay. Test-signing keys are excluded from source. A fresh GitHub runner signs with a different key. Use release assets to update the previous local test build.

The worker uses the existing /v5 API and database schema. Rollback requires redeploying the prior saved version with the same environment variables. Recheck health and DU receipt after any rollback. Never commit service-account private keys, tokens or relay secrets.
