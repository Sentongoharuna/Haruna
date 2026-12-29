#!/usr/bin/env bash
# Install only verified certificate pairs. A renewal restarts the TURN service alone.
set -euo pipefail
umask 077
[[ "$#" == 4 ]] || { echo 'Expected check, first or renew, hostname, fullchain and private key'; exit 2; }
action=$1; host=$2; chain=$3; key=$4
[[ "$action" == check || "$action" == first || "$action" == renew ]] || exit 2
openssl x509 -in "$chain" -checkend 86400 -noout
openssl verify -purpose sslserver -verify_hostname "$host" -untrusted "$chain" "$chain"
openssl pkey -in "$key" -noout -check
cmp <(openssl x509 -in "$chain" -noout -pubkey) <(openssl pkey -in "$key" -pubout)
[[ "$action" != check ]] || exit 0
cd /etc/du-edge
exec 9>.cert.lock
flock -x 9
if [[ "$action" == renew ]]; then
    grep -Fxq "realm=${host,,}" turn.conf
    if cmp -s "$chain" chain.pem && cmp -s "$key" key.pem; then exit 0; fi
    cp -p chain.pem chain.prev
    cp -p key.pem key.prev
else
    [[ ! -e chain.pem && ! -e key.pem ]] || exit 1
fi
install -m 640 -g turnserver "$chain" chain.new
install -m 640 -g turnserver "$key" key.new
mv chain.new chain.pem
mv key.new key.pem
if [[ "$action" == renew ]]; then
    if ! systemctl restart du-turn || ! systemctl is-active --quiet du-turn; then
        mv chain.prev chain.pem
        mv key.prev key.pem
        systemctl restart du-turn
        exit 1
    fi
    unlink chain.prev
    unlink key.prev
fi
