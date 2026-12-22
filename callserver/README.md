# DU Call Server APK · LAN preview

This standalone APK hosts a manually started WebSocket signalling relay on port 8765. Install it on a spare Android phone, connect it and the client phones to a trusted private Wi-Fi or hotspot, tap **Start private-network server**, and use the displayed `ws://` address and temporary pairing key. Tap **Test two local clients** to confirm that the relay pairs and delivers an event on that phone. The key changes on each restart and appears only while the server runs. The persistent notification has a Stop action. The app never starts after reboot.

Connect at `/v1/call` with `Authorization: Bearer <pairing key>`. Up to four paired WebSocket clients can send JSON `offer`, `answer`, `ice`, `hangup`, `text`, `consent`, `handoff_request`, and `handoff_ready` events. The server stamps `from` and `time` and relays to the other clients. It does not store messages or carry media.

This is **not** a VoIP call service. The camera APK still needs a WebRTC media client, paired account identity, TURN relay, foreground Telecom integration and consent flows. This server uses unencrypted `ws://` and is only appropriate on a trusted test network; do not forward port 8765 or share the key outside the paired devices. A production server requires TLS, distinct device credentials, call room authorisation and relay infrastructure.

Build with `gradle :callserver:assembleDebug`. Package: `com.sentongoharuna.callserver`; it installs alongside DU Camera.
