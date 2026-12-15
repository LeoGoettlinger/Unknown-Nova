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
    # Escape workflow control sequences in tool output; emit only our bounded annotation.
    print('::stop-commands::nova-build-output')
    print(result.stdout)
    print('::nova-build-output::')
    level='error' if result.returncode else 'notice'
    print('::'+level+'::'+escape(result.stdout[-24000:]))
    raise SystemExit(result.returncode)
