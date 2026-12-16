#!/usr/bin/env python3
"""Run a debug CI command, preserve its exit code and expose bounded diagnostics as annotations."""
from collections import deque
import re
import subprocess
import sys


def run(args):
    lines = deque(maxlen=150)
    with subprocess.Popen(args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors='replace', bufsize=1) as process:
        for line in process.stdout:
            print(line, end='', flush=True)
            lines.append(re.sub(r'\x1b\[[0-?]*[ -/]*[@-~]', '', line)[-3000:])
        code = process.wait()
    if code:
        text = ''.join(lines)[-24000:]
        for i in range(0, len(text), 3000):
            print('::error::' + text[i:i+3000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
    return code


if __name__ == '__main__':
    if len(sys.argv) < 2: raise SystemExit('Command required')
    raise SystemExit(run(sys.argv[1:]))
