# DU Camera 92 V299.06 and DU Call Server 6.1

This update follows the 39 rows marked Partial or Open in the [Camera 91 tracker](Camera91-upgrades.md). The numbers keep their original meaning. Use the [Samsung guide](Camera92.md) and [test sheet](Camera92-trials.csv). The release is for testing. No claim of superior quality or guaranteed delivery is supported.

**Built** means the scoped function is available in this build. **Field test** means the remaining work depends on device or network measurements. **Partial** means more engineering is needed. **Open** means the requested outcome is absent. **External** means independent resources or review are required. A test build can still contain defects.

| # | Status | What you can use and what remains |
|---:|---|---|
5 | Built | Compared device appears for an incoming signing key previously compared on this phone when caller details are allowed. It does not certify a person's identity.
8 | Field test | Test Android Telecom controls on a watch, car and headset including calls received while locked.
11 | Partial | Reuse a secure socket for signed polls with HTTPS fallback. Long waits and other operations still use HTTP. Server-initiated call signalling over the socket remains open.
12 | Partial | First decoded remote audio timing helps isolate answer delays. Measure audible speech and optimise the slow stages.
14 | Field test | Measure 5G to Wi-Fi and reverse handovers with current retries. Record speech gaps, dropped calls and video recovery.
16 | Partial | Existing cursors limit repeated data. Measure full and incremental traffic and implement compression where useful.
17 | Partial | Independent lookups can run together. Production query timings under load and index decisions remain open.
19 | External | No dedicated TURN hosts are configured at release. Three independent reachable hosts with authenticated relays, firewall rules and certificates are needed. A successful test relay does not provide this service.
20 | Partial | ICE and route history remain available. Compare direct and regional relay paths once hosts exist.
22 | Field test | Compare noise suppression and speech intelligibility in wind, traffic and a busy office.
23 | Field test | Check echo and double talk on speakerphone and in a vehicle.
25 | Built | Request in-band Opus forward error correction for reception. Actual use depends on both peers and loss. Test with controlled loss.
26 | Built | Bound the WebRTC adaptive buffer by the speech configuration and measure jitter-buffer delay. Test delay and dropouts together.
28 | Field test | Test Galaxy Buds connect, disconnect and switching during an active call.
35 | Partial | Rank locally advertised hardware codecs, negotiate with the peer and show outbound codec. Confirm hardware use and performance across phone pairs.
36 | Open | Reference comparisons and tuning of face colour and texture remain outstanding.
37 | Built | Optional shadow processing averages similar dark pixels across frames. Check for ghosting with moving faces.
38 | Field test | Measure transmitted resolution, frame rate and heat with effects on both cameras for sustained calls.
39 | Open | Additional walking stabilisation and backlight tuning need camera-specific work.
44 | Built | Hold a direct conversation for communication shortcuts including email, files and voice notes.
46 | Partial | Availability on supported favourites and chat surfaces depends on refresh and permission. Check consistency across launcher sizes and other entries.
47 | Built | Activity is hidden by default with opt-in online, busy and last-active sharing. Treat status as approximate.
60 | Built | Local encrypted drafts, basic text formatting and scheduled text delivery with cancellation before queuing. Android may defer background work.
61 | Built | Up to two file blocks can upload together where supported. The server acknowledges contiguous progress. Calls can suppress parallel work.
64 | Partial | Choose a smaller 720 or 1080 MP4 copy before sending. Conversion requires local codec support and user approval. No automatic 4K conversion.
72 | Built | Managed groups support an owner and administrators. Members must refresh the roster before using a changed group.
73 | Built | One-use invitations by QR or code expire after 15 minutes and support revocation.
74 | Open | Group calls are available. Persistent voice rooms have not been implemented.
75 | Open | Meetings retain the eight-person limit. Larger conferences need a separate media service and load tests.
80 | Partial | Optional US English, Indian English, French and Spanish recognition models. Validate accuracy with speakers. Translation coverage is separate.
81 | Partial | More communication controls use the Island. Consistency across all screens and the web dashboard remains open.
83 | Partial | Open and callback actions are available. Full inline replies and additional controls remain open.
87 | Field test | Check wide layouts on an actual Fold, including hinge posture, rotation and retained state.
88 | Partial | Appearance and motion controls are reachable from Messages. Remaining animations and reduced-motion behaviour need review.
91 | External | An independent security review of messaging, group membership, backups and calls remains outstanding.
93 | Partial | Optional Android authentication gates Messages on Android 11+. Individual protected folders and coverage of exports and other surfaces remain open.
97 | Built | Scheduled GitHub checks cover service readiness, Firebase configuration, signalling and certificate expiry. They cannot confirm a phone rang.
98 | Partial | Monitor warns of missing relays and fails near certificate expiry. Automated renewal, independent hosts and confirmed operator alerts remain outstanding.
99 | Field test | Compare idle and active battery use with the new refresh policy, with and without power saving.

The [health endpoint](https://du-call-network.haruna52.chatgpt.site/health) reports configuration. The [monitor](https://github.com/Sentongoharuna/Haruna/actions/workflows/du92-health.yml) is scheduled every 15 minutes. GitHub may delay or skip runs. Configure Actions notifications for failures. A relay warning alone does not fail the job.
