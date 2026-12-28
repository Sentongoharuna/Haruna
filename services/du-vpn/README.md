# DU VPN · self-hosted WireGuard gateway

The Android DU VPN widget is the client. This package prepares the other end of the tunnel on a Linux VM you administer. Each device gets a separate encrypted WireGuard tunnel and a revocable profile. This release has no shared server key, preinstalled account or hosted exit. The server owner and hosting company can observe traffic metadata. Use HTTPS.

## Server requirements

Use a dedicated Ubuntu 24.04 VM with a public IPv4 address, a private administrator login and permission to forward traffic. A cloud VM may incur network and compute charges. The subnet 10.84.19.0/24 must be unused. Do not run on a camera relay, shared router or container host. The nftables forward chain is deliberately restrictive and blocks unrelated forwarding while the gateway is running. Keep administrative access limited to your address. Allow UDP 51820 through both cloud and host firewalls. Keep the normal inbound firewall in place. The VPN rules do not open the listener through an existing firewall.

The profile requests both default routes. The server forwards IPv4 only. IPv6 internet traffic routed to the tunnel is intentionally unavailable. DNS defaults to Cloudflare 1.1.1.1 and 1.0.0.1. Android Private DNS and apps with their own DNS may override this. Android may resume ordinary networking after a disconnect. This profile is not a kill switch.

## Initial setup

Use the directory containing du_vpn.py on the VM. Run from a private administrative terminal. Enter the server's public IPv4 and its actual outbound interface. The latter is usually indicated after dev in the route output. Do not enter a URL or password.

```sh
sudo apt-get update
sudo apt-get install --no-install-recommends wireguard-tools nftables python3
ip -4 route get 1.1.1.1
read -rp "Gateway public IPv4 address? " HOST
read -rp "Internet interface? " NIC
sudo python3 du_vpn.py init /root/du-vpn "$HOST" "$NIC"
sudo python3 du_vpn.py add /root/du-vpn 2
sudo install -d -m 700 /etc/wireguard
sudo nft -c -f /root/du-vpn/du0.nft
sudo install -m 600 /root/du-vpn/du0.nft /etc/wireguard/du0.nft
sudo install -m 600 /root/du-vpn/du0.conf /etc/wireguard/du0.conf
sudo systemctl enable --now wg-quick@du0
sudo wg show du0
```

Only enable forwarding when the gateway and firewall rules are active. On this dedicated VM, keep the host firewall's default forward policy restrictive on reboot or shutdown. Allow forwarding for du0 to the internet interface and established replies if an additional firewall blocks them. Do not disable other firewall rules.

```sh
sudo nft list table inet du_vpn
echo 'net.ipv4.ip_forward=1' | sudo tee /etc/sysctl.d/80-du-vpn.conf
sudo sysctl -p /etc/sysctl.d/80-du-vpn.conf
```

## Connect DU Camera

1. Transfer only /root/du-vpn/DU-2.conf to the intended phone through a trusted private channel such as SFTP from a protected computer and USB. Keep the server file du0.conf on the server. Never send either file through chat or upload keys to GitHub.
2. Add DU VPN to the home screen. Tap **Set up**, import DU-2.conf and allow Android VPN access. Use a separate profile per device. The app stores the imported profile with Android Keystore protection.
3. Tap the power switch. Confirm the authenticated handshake and byte counts in DU VPN and on the gateway with sudo wg show du0. Use the optional external IP check in DU with consent. The public address should now be the gateway's egress address. Check normal browsing and DNS before relying on it.
4. Delete temporary client profile copies securely after importing, including the generated DU-2.conf when safe. The tool uses the server configuration for future changes. Keep the private provisioning directory protected. Use the power switch again to disconnect.

## Add or revoke a device

Use a free slot from 2 through 254. Run one change at a time. For example, to issue a second phone profile, run sudo python3 du_vpn.py add /root/du-vpn 3. For a lost phone using slot 2, run sudo python3 du_vpn.py revoke /root/du-vpn 2. Then activate the updated peer list immediately.

```sh
sudo install -m 600 /root/du-vpn/du0.conf /etc/wireguard/du0.conf
sudo systemctl reload wg-quick@du0
sudo wg show du0 allowed-ips
```

Revocation takes effect when the peer is removed from the running server. Verify the old address is gone. To retire a dedicated server, first disable forwarding if it was enabled solely for DU, remove the DU sysctl setting and stop and disable wg-quick@du0. Close UDP 51820.

## Test scope

python3 -m unittest checks settings and device isolation. On a disposable Linux runner, sudo bash check.sh creates three network namespaces for the client, gateway and destination, with ephemeral keys and no external path. It checks WireGuard transport, forwarding, source NAT, protected destinations and per-device revocation. The Android emulator test uses a separate temporary WireGuard peer. A live hosted gateway still requires an administrator and an end-to-end phone check.

## Automatic installation on a new server

For a fresh dedicated Ubuntu 24.04 VM, generate the self-contained installer with `python3 bootstrap.py > DU-VPN-Install.sh`. Use the entire script as first-boot shell user data, or run it once with `sudo bash DU-VPN-Install.sh`. No GitHub credentials or pre-existing VPN account are needed. This is an alternative to the manual setup above. Use an SSH key, restrict SSH to your own administrator IP, and allow UDP 51820. Keep the server address stable.

The installer uses the public IPv4 assigned to the default interface. On a host behind NAT, forward UDP 51820 and run `sudo DU_PUBLIC_IPV4=YOUR_PUBLIC_IP bash DU-VPN-Install.sh` with the actual mapped IPv4. It refuses an existing DU installation, enabled forwarding, an active UFW policy or a conflicting route. It installs WireGuard and nftables, generates credentials locally, enables the service on boot and turns IPv4 forwarding on only after loading the tunnel firewall. Do not enable global forwarding separately with this method.

Check `sudo systemctl is-active wg-quick@du0`. Follow **Connect DU Camera** above, using the private file on the server. Use `sudo wg show du0 latest-handshakes` to verify a phone connection. Use `sudo /usr/local/sbin/du-vpn-admin` in place of `sudo python3 du_vpn.py` for device changes. To stop and disable, run `sudo systemctl disable --now wg-quick@du0` and close UDP 51820. The keys remain on the host. A running VM can incur charges even with the tunnel off.
