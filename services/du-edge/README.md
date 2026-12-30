# DU VPN and DU Call on one Oracle VM

This package stages one WireGuard gateway and one authenticated coturn relay. DU Call signaling and account management remain on the existing DU worker. There is no automatic failover if the VM goes down. This is a deployment plan. It contains no live credentials or assigned addresses.

## Eligibility and access

Use an authorized OCI CLI session. Check the [Always Free allowance](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) in the tenancy home region. Account for existing resources across **all compartments**, boot and block volumes, compute hours, public IPv4, network charges, DNS and monthly outbound traffic. Proceed only if all resources qualify and the estimate is zero without trial credits. Stop if capacity is unavailable or a paid upgrade is required. Free resources may be reclaimed. Monitor actual network usage and set alerts. An alert does not cap spending.

Use an existing, dedicated public subnet with a route to an internet gateway, outbound internet access and no overlap with 10.84.19.0/24. Review every subnet security list. OCI rules are additive, so a restrictive NSG cannot undo a broad SSH or service rule. Allow admin SSH from one trusted IPv4 only. Use an existing controlled DNS name and a trusted TLS certificate.

Run from services/du-edge with the tenancy values in local shell variables.

```bash
plan=(--tenancy "$TENANCY" --region "$REGION" --compartment "$COMPARTMENT"
      --subnet "$SUBNET" --ad "$AD" --admin "$ADMIN_IPV4" --ssh-public-key "$SSH_PUB")
python3 provision.py "${plan[@]}"
```

The default plan reads OCI metadata. It cannot verify the account's bill or available credit. After the checks, `python3 provision.py "${plan[@]}" --confirm-free` requests a single VM.Standard.A1.Flex with 1 OCPU, 6 GB RAM, 50 GB boot volume, Ubuntu 24.04 ARM and an assigned IPv4. Record the instance and NSG IDs and both IPv4 addresses. On a partial failure inspect OCI before any retry. Remove only confirmed unused resources from this attempt. Check the SSH host fingerprint through OCI before connecting.

## Prepare the VM with service ports closed

Point the relay hostname's DNS A record directly at the public IPv4. Obtain a trusted full chain and key using DNS validation. Use a new VM without other workloads. Keep the services/du-edge and cloud84/relay paths together in a root-owned directory. Review scripts before running them as root. Do not use the separate standalone VPN firewall on this server.

```bash
sudo apt-get update
sudo apt-get install wireguard-tools coturn python3 iptables openssl ca-certificates
sudo systemctl disable --now coturn
sudo bash install.sh "$HOST" "$PUBLIC_IP" "$PRIVATE_IP" "$CHAIN" "$KEY"
sudo systemctl status du-network wg-quick@du0 du-turn --no-pager
openssl s_client -connect "$PRIVATE_IP:5349" -servername "$HOST" -verify_hostname "$HOST" -verify_return_error </dev/null
```

Disable only the stock coturn unit on the new VM. Use absolute certificate paths. The installer refuses an existing setup. It generates private server material locally. The firewall preserves existing OCI rules, restricts VPN access to the host, blocks private and metadata destinations and provides IPv4 NAT. The phone captures IPv6 in the tunnel but this gateway provides only IPv4 internet access. Never publish the configuration directory, keys, tokens or enrollment records.

Configure the certificate client's deploy hook to run `/opt/du-edge/certificate.sh renew "$HOST" "$CHAIN" "$KEY"` as root with the actual values after renewal. This restarts du-turn when the pair changes. Schedule it outside active calls. Verify the renewed TLS listener and the machine's startup sequence after reboot.

## Configure the DU worker

Back up the current deployment and preserve all existing bindings and environment values. Stage the patched cloud84/worker/index.js against the existing DU schema. No database migration is needed. Use the service's protected environment settings for the following values.

| Variable | Value |
| --- | --- |
| DU_VPN_PUBLIC_KEY | Contents of /etc/du-edge/server.pub |
| DU_VPN_IPV4 | Public IPv4 mapped to the VM |
| DU_VPN_SYNC | Private token from /etc/du-edge/sync |
| DU_VPN_SLOTS | JSON mapping approved primary DU numbers to unique slots 2–254, up to 32 accounts. For example DU-123456789 maps to `{"d123456789":2}`. Replace this example. |
| DU_RELAY_HOSTS | Actual relay DNS hostname |
| DU_RELAY_SECRET | Separate private secret from /etc/du-edge/relay |

Use a secure channel to transfer secrets directly to worker settings. Never send them through chat or embed them in APKs. The agent expects the existing DU origin in peers.py. Roll out VPN settings first. Verify an unauthenticated POST to /vpn-peers is denied. Start `sudo systemctl enable --now du-peers` and check the service log for sync errors. It pulls public keys about every 10 seconds. It clears peers on shutdown or after about two minutes of sustained sync failure. Removing an account from DU_VPN_SLOTS revokes its access on the next successful pull. Re-adding the slot before expiry may restore the prior key. For permanent revocation also remove that account's VPN record.

## Validate before announcing availability

1. Verify local TLS and TURN authentication with temporary credentials and check that anonymous relay allocations fail. Check that du0 is listening and no unapproved peers exist. Review `python3 open-ports.py --region "$REGION" --nsg "$NSG"` on the operator machine. Confirm only the DU instance uses the NSG. Append `--confirm-authenticated` once to allow UDP 51820, UDP and TCP 3478, TCP 5349 and UDP 49160–50159. Test from another network.
2. Verify the relay before enabling the two relay settings on the live worker. Confirm /health shows one relay. With Python aioice installed, pipe a JSON array containing two fresh DU call responses to `python3 verify-relay.py "$HOST"` through stdin. It requires relay-only traffic in both directions on UDP, TCP and TLS. Never record those credentials. Test actual audio and video calls across Wi-Fi and mobile data with VPN off and on.
3. Install a build with the Android patch and sign in on an approved primary DU device. With no imported profile, Connect selects DU automatically. An existing profile stays selected until the operator selects DU gateway. Allow Android's VPN prompt when required. Every connection generates a fresh local key. Only its public half goes to DU. Registration expires after 30 days at most. Reconnect to renew it.
4. Confirm a recent WireGuard handshake and test public IPv4, DNS, blocked IPv6 bypass, private network isolation and Disconnect. Recheck on phone and unfolded layouts. Verify attempts during calls or recording are deferred, then tap again when idle. Exercise recording under simulated thermal pressure on a disposable emulator and verify the resulting media. Do not end an active take for these checks.
5. Roll back by removing the newly added relay settings, setting DU_VPN_SLOTS to `{}` and checking the peer list is empty. Close only the DU service ingress rules. Stop du-peers, wg-quick@du0 and du-turn before stopping du-network. Restore the previous worker if needed. Preserve unrelated resources and confirm the existing call path still works.

## Local tests

Run `python3 -B -m unittest -v` here, then run `env -u DU_SERVER node check.mjs` in cloud84 with Node 24. OCI tests use mocks. TLS tests use temporary local certificates. They cannot establish live server reachability. The source bundle's Android.patch applies at the Camera90 repository root on dd05263.

### Check the gateway after connecting a test phone

Run `sudo python3 readiness.py` on the gateway after generating traffic from the phone. It checks the local services, IPv4 forwarding, WireGuard listening port, the worker's response to an unauthenticated enrollment sync request and a peer handshake in the last three minutes. The report contains booleans only. A worker response of 403 alone does not verify enrollment. The handshake could be from any connected phone. Confirm the intended device's connection, DNS and public exit address separately. Disconnect the test phone and verify routing is restored.
