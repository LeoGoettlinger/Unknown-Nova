#!/usr/bin/env python3
"""Run a fixed build command and surface bounded diagnostics in check annotations.
No environment dump, build scan or telemetry upload. Preserve the real exit code.
"""
import subprocess
import sys


def escape(text):
    return text.replace('%','%25').replace('\r','%0D').replace('\n','%0A')


if __name__=='__main__':
    if len(sys.argv)<2 or sys.argv[1] not in ('gradle','javac','java'): raise SystemExit('Only build tool invocations allowed')
    result=subprocess.run(sys.argv[1:],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
    # Emit our bounded diagnostic FIRST: automatic compiler matchers otherwise
    # consume GitHub's per-step annotation quota before the useful compiler text.
    level='error' if result.returncode else 'notice'
    text=result.stdout[-24000:]
    for start in range(0,len(text),3000):
        print('::'+level+'::'+escape(text[start:start+3000]),flush=True)
    print('::stop-commands::nova-build-output')
    print(result.stdout)
    print('::nova-build-output::')
    raise SystemExit(result.returncode)
