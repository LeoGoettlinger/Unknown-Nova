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
        for line in text.splitlines():
            if line.startswith('::notice::NOVA_NATIVE_STACK='):
                print(line[:3900])
        counts = {}
        for match in re.finditer(r'([^\s]+\.java):\d+: error:', text):
            name = match.group(1).split('/src/')[-1]
            counts[name] = counts.get(name, 0) + 1
        summary = 'Compiler errors by source file (not skipped): '+', '.join(name+'='+str(count) for name,count in sorted(counts.items()))
        error_counts = re.findall(r'(?m)^(\d+) errors?$', text)
        if error_counts:
            print('::notice::NOVA_COMPILER_ERROR_COUNT='+','.join(error_counts))
        for offset in range(0,min(len(summary),14000),3500):
            print('::notice::'+summary[offset:offset+3500].replace('%','%25'))
    else:
        for line in text.splitlines():
            if line.startswith(('::notice::NOVA_STARTUP_RUNTIME_API=', '::notice::NOVA_INTERACTION_HOOK_API=', '::notice::NOVA_RENDER_EFFECTS_HOOK_API=', '::notice::NOVA_POST_EFFECTS_RUNTIME_API=', '::notice::NOVA_ATMOSPHERE_HOOK_API=')):
                print(line)
            elif 'NOVA_' in line and 'PASS' in line:
                print('::notice::'+line[:1000].replace('%', '%25'))
    print(text[-16000:])
    return result.returncode


if __name__ == '__main__':
    raise SystemExit(main())
