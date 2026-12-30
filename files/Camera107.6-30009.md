# DU Camera 107.6 · V300.09

ARM64 Android test build for the DU Camera package. Back up projects before installing. The Android signing identity and permission set carry forward from 107.5.

## Home screen

- Open **Explore map** in a supported World widget. Pan, change scale, focus on a position, cycle through reports, or return home. Each copy keeps its own view. The aircraft and ISS watches request updates for ten minutes. Android power restrictions, the screen state, network conditions and provider limits can delay updates. Coverage varies by feed. The ISS orbit derived from orbital elements is an estimate.
- Use the hour ticker to open weather details. Launcher animation support varies.
- In Fruit Rush, choose a timed round, press Start and tap neighbouring fruit. Use Pause, the effects and sound switches, and the guide and personal score pages. Frame buffers are smaller and the sprite cache is reclaimable.
- Directory navigation, scrolling, Back and Home stay in the widget. Actions marked ↗ explicitly open a tool. Android handles system approvals.

## VPN

The VPN widget offers route diagnostics, traffic samples and server selection. With permission and a provisioned profile, Connect starts WireGuard. Automatic recovery is optional per profile. A new handshake is required for verification. The managed DU gateway still requires a dedicated server, worker configuration and enrollment. Installing this APK alone does not provision a gateway. The source includes an Oracle deployment package and a read-only readiness check.

## Performance and test scope

Optional work yields to recording. Network graph updates are coalesced and back off while the screen is off or power saving is enabled. Camera routes and recording controls are unchanged. Tests exercise Android 15 emulator widgets, phone and unfolded layouts, activity launches, camera retention, privacy controls and an isolated WireGuard gateway. They do not certify physical Samsung hardware, real call delivery, provider uptime or battery life.
