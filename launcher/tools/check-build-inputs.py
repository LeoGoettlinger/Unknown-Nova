#!/usr/bin/env python3
"""Fail-closed build phase checkpoints; emit only tracked metadata and fixed public lock hashes."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[2]
PHASES = ('checkout', 'npm-ci', 'frontend', 'native', 'production', 'installer-payloads', 'production-install', 'candidate-production-runtime', 'failure-observation')
LOCKS = ('launcher/ui/package-lock.json', 'launcher/packaging/legacy-locks/yarn.lock', 'launcher/ui/bun.lock', 'launcher/Cargo.lock')


def fingerprint(data):
    return {'bytes': len(data), 'sha256': hashlib.sha256(data).hexdigest(),
            'lf_normalized_sha256': hashlib.sha256(data.replace(b'\r\n', b'\n')).hexdigest(),
            'crlf': data.count(b'\r\n'), 'lf': data.count(b'\n')}


def inspect(phase, root=ROOT):
    if phase not in PHASES:
        raise ValueError('Unreviewed build phase')
    # No arbitrary file contents, environment values, patches or credentials in annotations.
    status = subprocess.check_output(['git', 'status', '--porcelain', '--untracked-files=no'], cwd=root, text=True)
    locks = {}
    for name in LOCKS:
        path = root/name
        if path.is_symlink() or not path.is_file():
            raise ValueError('Require regular tracked lock input: '+name)
        committed = subprocess.check_output(['git', 'cat-file', 'blob', 'HEAD:'+name], cwd=root)
        working = path.read_bytes()
        locks[name] = {'head': fingerprint(committed), 'working': fingerprint(working), 'byte_equal': working == committed}
    result = {'schema': 1, 'phase': phase, 'tracked_status': status[:4000], 'locks': locks,
              'tracked_inputs_clean': not status, 'scope': 'build mutation diagnosis, not package/runtime acceptance'}
    payload = json.dumps(result, separators=(',', ':'))
    # Keep each phase within one annotation; status is bounded and lock paths are fixed.
    print('::'+('error' if status else 'notice')+'::NOVA_BUILD_INPUTS='+payload.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'), flush=True)
    return not status


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--phase', required=True, choices=PHASES)
    args = parser.parse_args()
    raise SystemExit(0 if inspect(args.phase) else 1)
