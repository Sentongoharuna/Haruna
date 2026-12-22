# App-owned calling protocol · implementation boundary

This protocol applies only to app-to-app calls. The existing Android SIM dialler remains a separate Telecom `InCallService`; it does not expose SIM audio to this protocol.

## Required service

The service authenticates each device and exchanges short-lived call invitations, SDP offers and answers, ICE candidates, hang-up events, device presence and handoff acknowledgements. Production signalling uses authenticated `wss://` transport. TURN credentials are short-lived and issued to an authenticated caller; neither long-lived TURN secrets nor signing keys belong in the APK.

The service must reject replayed invitations, expired credentials, unpaired handoff targets and events from non-participants. A new device may accept a handoff only after it has authenticated as the same user, joined the call and established media. The original device ends its media leg only after the target acknowledges an active connection. A lost acknowledgement leaves the original leg intact.

## On-device call states

`IDLE → INVITING → RINGING → CONNECTING → ACTIVE → ENDING → ENDED`

Only a successfully connected media leg becomes `ACTIVE`. A Telecom call and its foreground `CallStyle` notification must reflect the same state and remote Answer, End and audio actions must complete promptly. Wear OS and Android Auto can act on registered calls where the paired platform supports it. A call streaming capability is advertised only after it works on that device.

## Live text, identity and notes

Live text has its own authenticated message channel with ordered message IDs, delivery status and a user-visible retry state. Speech captions operate only on media belonging to this app, only after all current participants opt in. Each new participant invalidates that consent until they decide. Translation consumes consented captions and displays source text alongside a translated result; it never claims perfect accuracy.

A business identity claim includes an issuer, key ID, business name, purpose, issue and expiry times, nonce and call ID. Verify its signature against an independently registered business key, validate time and call binding, and label it **business-provided context**. Never call it network verified. A missing or invalid signature displays no verified badge.

Shared notes are private by default. The author previews the exact summary or action list; every recipient approves the share separately. Store the approval with content hash and participants. An edited summary requires new approval. The service must enforce recipient access and encrypt data in transit and at rest.

## Required acceptance tests before enabling calls

- Two real Android devices connect over mobile data with a TURN relay and can answer/end from the Island.
- Background and locked-screen calls carry correct foreground notifications; paired watch and car actions update media and Telecom state.
- A handoff succeeds only after the target media is active; timeout retains the original call.
- Text is delivered once after reconnect, invalid business signatures never show a verified badge, consent withdrawal stops captions, and unapproved notes never leave the device.
- SIM calls cannot trigger app-call captions, translation or shared-note capture.

The settings page currently exposes local preferences and an explicit disconnected status. No service or endpoint has been supplied or deployed, so none of these tests can yet pass as a real remote call.
