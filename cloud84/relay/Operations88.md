# DU 5.4 operator checks

The Android release can use the existing public signalling service directly. A relay requires separate infrastructure. A healthy signalling check does not guarantee relay service or wake-up delivery.

## Three independent sites

1. Use the supplied server template and a different issuer secret in each region. Open only the required media ports. Each site needs a publicly routable address, DNS and a matching certificate. The issued service URLs use UDP and TCP 3478 and TLS 5349.
2. Set a single primary name in DU_RELAY_HOSTS. Configure DU_RELAY_SECRET, DU_ALT_HOST, DU_ALT_SECRET, DU_THIRD_HOST and DU_THIRD_SECRET on the issuer through private settings. The template reads the local secret as DU_RELAY_SECRET on each host. Never write secrets to a workflow or client.
3. Confirm the service health page shows three dedicated routes. Place test calls between two consenting phones on separate networks and inspect the selected media path. Each region needs to be tested during a planned outage of the other two.
4. Run the monitor on an independent operator host with Python and aioice 0.10.1. Set DU_WATCH_HOSTS to the three expected DNS names in order, separated by commas. Supply two fresh, authorised DU service responses as a JSON array on standard input to python3 relay/watch88.py from the cloud84 directory. Use scoped monitoring identities and the normal signed plus85 services request. Never paste a user key into the monitor.
5. Each run checks both directions for each transport. It emits only indices, timing, outcome and error class. A nonzero exit and stderr indicate an alarm for the operator's monitoring system. Subscribe the on-call operator to failures and test recovery. A failing check is not authority to remove a route. The fastest measured route is advisory. ICE selects the path on each handset.
6. Repeat at an operator-approved interval, with fresh credentials before expiry. The disposable CI example exercises the monitor, then shuts down one route at a time on a single host. It does not enable real scheduled alerts.

## Independent incoming-call push

Configure Firebase for the Camera 88 Android package. Set the environment settings described in continuity.md in the private service account. Never share private keys in chat. Keep the app listener enabled until a locked, idle phone can wake by push alone. Verify cancellation on a linked device and the effect of disabling alerts.

## Real-device sign-off

Use non-production identities for testing. For each direction record network, handset, Android build, app version, alert channel and listener state. Record invitation, notification, audible ring and answer times separately. Test a short lock, overnight idle, outgoing and incoming handover, both network directions, video with the camera disabled, an open document and a draft. Record gaps, drops, reconnects, duplicate notifications and redials. Do not count a notification as an audible ring.
