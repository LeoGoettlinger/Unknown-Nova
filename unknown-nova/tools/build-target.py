#!/usr/bin/env python3
"""Select a real Spectre target project. No metadata-only compatibility or implicit fallback."""
import argparse
import json
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]


def project_for(target):
    config = json.loads((ROOT / 'nova-targets.json').read_text())
    entry = config['targets'].get(target)
    if not entry:
        raise ValueError('Unknown Minecraft target: ' + target)
    if not entry.get('project'):
        raise ValueError(target + ': Spectre source port required; refusing a 26.2 fallback. ' + entry['blocker'])
    return entry['project']


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', required=True, choices=['26.2', '26.3', '26.4.1'])
    parser.add_argument('--gradle', default='gradle')
    parser.add_argument('--plan', action='store_true', help='Print task only, do not claim compilation')
    args = parser.parse_args()
    try:
        project = project_for(args.target)
    except ValueError as error:
        print(str(error), file=sys.stderr)
        return 2
    command = [args.gradle, '--no-daemon', ':' + project + ':build']
    if args.plan:
        print(json.dumps({'target': args.target, 'command': command, 'executed': False}))
        return 0
    try:
        return subprocess.run(command, cwd=ROOT).returncode
    except FileNotFoundError:
        print('Gradle is not installed; no build executed.', file=sys.stderr)
        return 2


if __name__ == '__main__':
    raise SystemExit(main())
