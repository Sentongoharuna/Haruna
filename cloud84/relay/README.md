# DU relay for server 6.0

For one-to-one NAT and separate secrets on each relay see [Oracle setup](Oracle.md).
This optional deployment profile targets recent coturn versions on a dedicated machine with a public IPv4 address assigned to the host. The cloud application is the credential issuer. The Android app automatically uses the returned ICE configuration.

1. Assign a DNS name to each host. Install a maintained coturn package and a trusted certificate with automatic renewal. Permit client connections on UDP and TCP 3478 and TLS on TCP 5349. Allow UDP 49160–50159 for allocated relay ports and public media traffic. Apply outbound restrictions to keep private services and instance metadata unreachable.
2. Supply a shared 32-byte random hexadecimal value through the hosting secret manager as DU_RELAY_SECRET. Use the same secret on the credential issuer and each node. Never put the generated configuration or the secret in source control, a support ticket or a chat.
3. On each node, run the following with the real domain, public address and certificate paths. The example address is reserved and will be rejected.

    python3 configure.py relay.example.org 192.0.2.1 /path/fullchain.pem /path/privkey.pem /etc/turnserver.conf.new

4. Review the generated file, make it readable only by coturn and the administrator, and point the service at it. Configure certificate access for the service. Start the service and check its logs for option and binding failures.
5. Set DU_RELAY_HOSTS on the worker to a comma-separated list of up to three DNS names. Deploy both settings. Check health and request credentials with two test accounts. Confirm both call directions from different networks with audio, video and data passing through an allocated pair. Server health alone is insufficient. Monitor usage, renew certificates, rotate secrets and roll back by clearing DU_RELAY_HOSTS if allocations fail.

The Android workflow tests a separate temporary coturn instance. No public host is provisioned by this template.
