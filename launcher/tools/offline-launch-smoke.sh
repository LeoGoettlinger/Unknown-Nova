#!/usr/bin/env bash
# CI only: called as root in a new network namespace; NEVER run the game as root.
set -euo pipefail
test "$#" -eq 3
test "$(id -u)" -eq 0
[[ "$1" =~ ^[0-9]+$ ]] && test "$1" -gt 0
[[ "$2" =~ ^[0-9]+$ ]]
ip link set lo up
test "$(ip -o link show | wc -l)" -eq 1
test -z "$(ip route show)"
echo 'LAUNCHER_WORLD_SMOKE: loopback only, no external interface or route; dropping root'
exec setpriv --reuid="$1" --regid="$2" --init-groups \
  python3 launcher/tools/launch-smoke.py --binary launcher/target/debug/unknown-nova-launcher --data "$3" --phase restore
