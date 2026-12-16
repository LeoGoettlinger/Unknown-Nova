#!/usr/bin/env bash
# CI-only: namespace starts as root; the native launcher and game MUST run as the original user.
set -euo pipefail
test "$#" -eq 4
test "$(id -u)" -eq 0
[[ "$1" =~ ^[0-9]+$ ]] && test "$1" -gt 0
[[ "$2" =~ ^[0-9]+$ ]]
[[ "$4" == 26.2 || "$4" == 26.3 ]]
ip link set lo up
test "$(ip -o link show | wc -l)" -eq 1
test -z "$(ip route show)"
echo 'NOVA_DISTRIBUTION_OFFLINE: loopback only, no external interface/route; dropping root before native launcher'
exec setpriv --reuid="$1" --regid="$2" --init-groups \
  python3 launcher/tools/distribution-game-smoke.py --binary launcher/target/debug/unknown-nova-launcher --data "$3" --target "$4" --phase restart
