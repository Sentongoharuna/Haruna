# DU Stage 10H · Oracle relay pilot for Camera 91 and Server 6.0

This package prepares configuration files. It creates no accounts, opens no ports, and starts no paid services. The Android Server APK is optional and does not create cloud relays.

## 1. Check eligibility before creating resources

Use https://www.oracle.com/cloud/free/ and review https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm . For Uganda, consider Johannesburg if available. Check home region availability before signing up. All three VMs share the region. There is no free-tier uptime guarantee. Oracle can reclaim idle instances. Check the remaining allowance after existing resources, public IPv4 eligibility and the estimated bill. Stop if any component requires a paid upgrade or temporary trial credits. Stay on a free account.

| Relay | Always Free candidate | Boot disk | Host setting | Secret setting |
| --- | --- | --- | --- | --- |
| Primary | A1 Flex, 2 OCPUs, 12 GB | 50 GB | DU_RELAY_HOSTS | DU_RELAY_SECRET |
| Backup | E2.1.Micro, 1 GB | 50 GB | DU_ALT_HOST | DU_ALT_SECRET |
| Emergency | E2.1.Micro, 1 GB | 50 GB | DU_THIRD_HOST | DU_THIRD_SECRET |

Start with one Ubuntu LTS VM. Record the public IPv4 and VNIC private IPv4. Use a public subnet and internet gateway. Separate fault domains where available. Restrict SSH to your administrator address. Permit TCP and UDP 3478, TCP 5349 and UDP 49160–50159 through the cloud and OS firewalls. Keep port mappings one to one. Restrict peer access to prevent relaying to internal systems. Inspect egress in OCI Monitoring and sum the three VNIC outbound byte counts for the calendar month. Include other tenancy usage. Alert at 70% and 90% of the shared free allowance. A warning does not cap charges.

## 2. Prepare each node

Install coturn and Python 3 from Ubuntu packages. Keep the TURN ports closed until authentication is installed. Obtain a trusted certificate for the actual hostname or public IP, with automatic renewal. Use a separate 32-byte random hex secret per machine. Store it in a private secret manager. Never publish generated configs. In an administrator shell on the VM, set HOST, PUBLIC_IP, PRIVATE_IP, CERT and KEY to your actual addresses and absolute certificate and key paths. Run from the extracted directory.

    python3 -m unittest -v test_setup.py
    read -rsp 'Secret for this relay: ' DU_RELAY_SECRET
    export DU_RELAY_SECRET
    python3 configure.py "$HOST" "$PUBLIC_IP" "$CERT" "$KEY" /etc/turnserver.conf.new --private-ip "$PRIVATE_IP"
    unset DU_RELAY_SECRET

Use the variable DU_RELAY_SECRET locally on every machine. On the worker use the corresponding different name from the table. The generator sets listening-ip and relay-ip to the local VNIC and external-ip to public/private. It does not verify certificate trust, secret randomness or ownership of the IPs. Omit --private-ip only for servers with the public address directly on the interface.

Check the generated settings privately. Back up existing configuration securely. Install the reviewed file at the path read by the coturn service, normally /etc/turnserver.conf. Keep it readable only by root and, if necessary, the coturn service group. Confirm the service can read the certificate and private key. Enable startup with systemctl enable --now coturn and restart if already running. Check systemctl is-active coturn. Configure Restart=on-failure and RestartSec=5s in the service override. Test certificate renewal and reload or restart the service on renewal. Verify the address mapping after a reboot. Test this node before repeating on the other two.

## 3. Connect and verify

Configure the live DU worker's private runtime settings. Use exactly one hostname per row, without a scheme or port. Add each row only after testing its node. Retain earlier settings for rollback. The worker issues one-hour TURN credentials. Check https://du-call-network.haruna52.chatgpt.site/health for version 5.6, ready true, turn true and relays87 equal to 3 after all nodes are configured. Configuration does not prove delivery.

On a separate monitoring machine use an isolated Python environment with aioice==0.10.1. Set DU_WATCH_HOSTS to the three hostnames in order, comma-separated. Supply two fresh, authorized DU plus85/services responses as a JSON array on standard input to python3 watch88.py. Use test identities and keep credentials out of logs. Check bidirectional UDP, TCP and TLS. Repeat with one relay deliberately unavailable in a maintenance window. Verify two-way calls between Wi-Fi and mobile data, including an active network switch. Record interruption time separately. A successful new call after failure does not prove seamless handover.

Run python3 health90.py /path/to/health.sqlite once per minute from an independent operator host. It records a rolling 24-hour summary and exits 2 on failed signalling, missing dedicated routes or missing push configuration. Connect failed and missed runs to an operator alert destination. No schedule is installed by this kit.

## 4. Firebase and real phones

At https://console.firebase.google.com/ use a Spark project and register com.sentongoharuna.pulse.camera90. Enable FCM HTTP v1 and use a service identity with permission to send messages. Configure FB_PROJECT, FB_EMAIL, FB_PRIVATE_KEY, FB_ANDROID_KEY, FB_APP_ID and FB_SENDER in protected worker settings. Never put the service account private key in an APK, repository or chat. Check wake true, then enable alerts on the receiving phone. Confirm registration, notification permission, lock-screen access and actual sound. Keep the listener fallback enabled during normal use.

Use Camera91-trials.csv on a separate copy per phone pair and direction. Record elapsed milliseconds from dial to receipt, post and audible ring. Use rang, missed or blocked. Isolate push-only in a test build that retains token registration. Pause disables registration. Run python3 trials90.py Camera91-trials.csv to summarize. Repeat after 10 minutes, 1 hour, 6 hours and overnight. Leave untested rows blank. Verify calls and monitoring before promoting any build to 6.0.
