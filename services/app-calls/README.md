# DU App Calls signalling relay

This source provides authenticated WebSocket signalling for an app-owned call. It does **not** provide audio, TURN, user registration, push invitations, durable text, key distribution or a deployed endpoint. The Android client must not label a call active until WebRTC media connects.

Set a random `DU_CALL_TOKEN_SECRET` of at least 32 characters in your secret manager and run `uvicorn server:app --host 127.0.0.1 --port 8080` behind a TLS reverse proxy. Never commit the secret. The separate identity service must issue a base64url JSON payload `{"call":"opaque room ID","user":"authenticated user ID","device":"device ID","exp":epoch_seconds}` and append a base64url HMAC-SHA256 signature over the encoded payload, separated by a dot. Keep expiry within one hour; both participants need authorised tokens for the same opaque room. The relay trusts the issuer to authorise those users; it cannot establish that itself.

Connect to `wss://<host>/v1/call` with `Authorization: Bearer <token>`. Accepted event types are `offer`, `answer`, `ice`, `hangup`, `text`, `handoff_request`, `handoff_ready`, and `consent`. The relay stamps sender and time. Each event is bounded to 16 KiB, each room to four simultaneous devices. Messages are ephemeral; reconnect requires a fresh state exchange. The `/health` route reports configuration, not media readiness.

Before production, add an authenticated account and invitation service, rate limits, TURN credential issuance, persistence for consent/text delivery, TLS deployment, abuse monitoring and end-to-end encryption for notes. Do not transmit shared summaries through this unencrypted-in-application relay.
