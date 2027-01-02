#!/usr/bin/env bash
# Called only by the hosted runtime harness through sudo unshare --net.
set -euo pipefail
[[ ( $# == 7 || $# == 8 ) && $(id -u) == 0 && $1 =~ ^[1-9][0-9]*$ && $2 =~ ^[0-9]+$ ]]
uid=$1 gid=$2 home=$3 python=$4 repo=$5 work=$6 sha=$7 mode=${8:-published}
case "$mode" in
  published) script=production-runtime-smoke.py ;;
  candidate) script=candidate-runtime-smoke.py ;;
  *) exit 1 ;;
esac
[[ $home == /home/runner && $repo == /home/runner/work/Unknown-Nova/Unknown-Nova && $sha =~ ^[0-9a-f]{40}$ ]]
[[ $work == /home/runner/work/_temp/nova-production-runtime && ! -L $work && -d $work ]]
[[ $(stat -c %u "$work") == "$uid" && $(stat -c %u "$home") == "$uid" ]]
ip link set lo up
# No network device except loopback exists in this namespace. Never run the app as root.
exec setpriv --reuid="$uid" --regid="$gid" --init-groups env -i \
  HOME="$home" USER=runner LOGNAME=runner PATH=/usr/local/bin:/usr/bin:/bin \
  GITHUB_ACTIONS=true RUNNER_ENVIRONMENT=github-hosted \
  GITHUB_REF=refs/heads/arena/3456389a-unknown-nova GITHUB_SHA="$sha" \
  LANG=en_US.UTF-8 LC_ALL=en_US.UTF-8 \
  dbus-run-session -- xvfb-run --auto-servernum --server-args='-screen 0 1280x900x24 -nolisten tcp' \
  "$python" "$repo/launcher/tools/$script" --inside --work "$work"
