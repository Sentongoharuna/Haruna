# Two DU relay sites

Use separate hosts in different regions with public IPs and valid TLS certificates. Configure the supplied coturn template on each using a different random shared secret. Check the realm and TLS hostname, deny private destinations, constrain allocation rates and keep secrets out of the repository and app. Open UDP and TCP 3478, TLS 5349 and the UDP allocation range in the template. Set DU_RELAY_HOSTS and DU_RELAY_SECRET on the DU service for the first host, DU_ALT_HOST and DU_ALT_SECRET for the second. The app receives only time-limited credentials. Confirm relays87 is 2, then verify real forced relay calls using the actual networks with each host disconnected in turn. Configuration alone cannot confirm reachability.

For independent Android alerts connect the Firebase project for com.sentongoharuna.pulse.camera87 to the existing Worker configuration FB_PROJECT, FB_EMAIL, FB_PRIVATE_KEY, FB_ANDROID_KEY, FB_SENDER and FB_APP_ID. Use the secure runtime settings. Test notification permission, listener loss, Doze, token rotation, disabling alerts, a restarted handset and overnight ringing. Push data signals the app to check the authenticated mailbox. It carries no call audio or caller ID. The listener is a separate fallback.

The CI relay job runs two disposable processes on one machine. It exercises the credentials and transports independently with the first process stopped before the second test. It does not provision either regional service or test a geographic handover.

## DU 5.4 / Camera 88

Use com.sentongoharuna.pulse.camera88 for an Android push registration.
Use DU_THIRD_HOST and DU_THIRD_SECRET on the signalling service for the third
site. Give each site a distinct secret. The three credentials expire after
an hour. A configured endpoint is not a connectivity test. Inspect the
candidate route and measure two-way media on real networks before sign-off.
The workflow stops the first relay and then the second, making fresh calls
through each fallback on one runner. Record a separate live handover test.
