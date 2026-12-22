# DU App Calls signalling relay

This source provides authenticated WebSocket signalling for an app-owned call. It does **not** provide audio, TURN, user registration, push invitations, durable text, key distribution or a deployed endpoint. The Android client must not label a call active until WebRTC media connects.

Set a random `DU_CALL_TOKEN_SECRET` of at least 32 characters in your secret manager and run `uvicorn server:app --host 127.0.0.1 --port 8080` behind a TLS reverse proxy. Never commit the secret. The separate identity service must issue a base64url JSON payload `{"call":"opaque room ID","user":"authenticated user ID","device":"device ID","exp":epoch_seconds}` and append a base64url HMAC-SHA256 signature over the encoded payload, separated by a dot. Keep expiry within one hour; both participants need authorised tokens for the same opaque room. The relay trusts the issuer to authorise those users; it cannot establish that itself.

Connect to `wss://<host>/v1/call` with `Authorization: Bearer <token>`. Accepted event types are `offer`, `answer`, `ice`, `hangup`, `text`, `handoff_request`, `handoff_ready`, and `consent`. The relay stamps sender and time. Each event is bounded to 16 KiB, each room to four simultaneous devices. Messages are ephemeral; reconnect requires a fresh state exchange. The `/health` route reports configuration, not media readiness.

Before production, add an authenticated account and invitation service, rate limits, TURN credential issuance, persistence for consent/text delivery, TLS deployment, abuse monitoring and end-to-end encryption for notes. Do not transmit shared summaries through this unencrypted-in-application relay.

## Public-host deployment preparation

`compose.example.yml` runs the Python relay behind Caddy HTTPS/WSS and coturn on a Linux host. Supply distinct 32+ character `DU_CALL_TOKEN_SECRET` and `DU_TURN_SHARED_SECRET`, a public `DU_SIGNAL_DOMAIN`, and a public `DU_TURN_HOST` through a protected `.env` on that host. Open 80/443 TCP for certificate management and signalling, 3478 UDP/TCP and 49160–49200 UDP/TCP for TURN; adjust the relay range to the host's firewall. `/v1/turn` issues five-minute credentials only after it verifies a short-lived device token. Do not put either shared secret in the APK.

This configuration is **not deployed**. The LAN Camera client still uses `ws://` and a shared pairing key. A production client must use `wss://`, verify the host certificate, obtain authenticated per-device credentials and retrieve TURN credentials before it can claim internet-wide calling. Account registration, notification delivery and call-room authorisation remain required.
