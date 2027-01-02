#!/usr/bin/env python3
"""Select a real Spectre target project. No metadata-only compatibility or implicit fallback."""
import argparse
import json
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]


def project_for(target, experimental=False):
    config = json.loads((ROOT / 'nova-targets.json').read_text())
    entry = config['targets'].get(target)
    if not entry:
        raise ValueError('Unknown Minecraft target: ' + target)
    if not entry.get('project') or (entry.get('state') == 'port-in-progress' and not experimental):
        raise ValueError(target + ': Spectre source port required; refusing a 26.2 fallback. ' + entry['blocker'])
    return entry['project']


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', required=True, choices=['26.2', '26.3', '26.4.1'])
    parser.add_argument('--gradle', default='gradle')
    parser.add_argument('--experimental', action='store_true', help='Explicitly attempt an unaccepted source port; never treat it as supported')
    parser.add_argument('--plan', action='store_true', help='Print task only, do not claim compilation')
    args = parser.parse_args()
    try:
        project = project_for(args.target, experimental=args.experimental)
    except ValueError as error:
        print(str(error), file=sys.stderr)
        return 2
    entry = json.loads((ROOT / 'nova-targets.json').read_text())['targets'][args.target]
    working = ROOT / entry.get('build_root', '.')
    command = [args.gradle, '--no-daemon', ':' + project + ':build']
    if args.plan:
        print(json.dumps({'target': args.target, 'command': command, 'executed': False, 'experimental': entry.get('state') == 'port-in-progress', 'build_root': str(working.relative_to(ROOT))}))
        return 0
    try:
        return subprocess.run(command, cwd=working).returncode
    except FileNotFoundError:
        print('Gradle is not installed; no build executed.', file=sys.stderr)
        return 2


if __name__ == '__main__':
    raise SystemExit(main())
