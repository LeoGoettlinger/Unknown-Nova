#!/usr/bin/env python3
"""Run one build command, preserving its failure and surfacing bounded diagnostic annotations in CI."""
import argparse
from pathlib import Path
import re
import subprocess
import sys


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--log', required=True)
    parser.add_argument('command', nargs=argparse.REMAINDER)
    args = parser.parse_args()
    command = args.command[1:] if args.command[:1] == ['--'] else args.command
    if not command:
        parser.error('build command required')
    path = Path(args.log)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('wb') as stream:
        result = subprocess.run(command, stdout=stream, stderr=subprocess.STDOUT)
    text = re.sub(r'\x1b\[[0-9;]*m', '', path.read_text(errors='replace'))
    print(text[-16000:])
    if result.returncode:
        lines = text.splitlines()
        indexes = {i for pos, line in enumerate(lines) if re.search(r'error:|FAILURE:|What went wrong|Could not|failed|Exception', line, re.I)
                   for i in range(max(0, pos-1), min(len(lines), pos+7))}
        diagnostic = '\n'.join(lines[i] for i in sorted(indexes)) or text
        # Keep at most 3 bounded annotations, not a truncated error after pages of downloads.
        diagnostic = diagnostic[:10500]
        for offset in range(0, len(diagnostic), 3500):
            part = diagnostic[offset:offset+3500].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')
            print('::error::Nova build check failed: '+part)
    else:
        for line in text.splitlines():
            if 'NOVA_' in line and 'PASS' in line:
                print('::notice::'+line[:1000].replace('%', '%25'))
    return result.returncode


if __name__ == '__main__':
    raise SystemExit(main())
