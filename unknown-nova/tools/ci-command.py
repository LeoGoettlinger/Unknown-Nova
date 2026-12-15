#!/usr/bin/env python3
"""Run a fixed build command, preserve its exit code and retain timeout diagnostics.
No environment dump, build scan or telemetry upload. Only CI's disposable log is written.
"""
from pathlib import Path
import signal
import subprocess
import sys

LOG=Path('ci-command.log')


def escape(text):
    return text.replace('%','%25').replace('\r','%0D').replace('\n','%0A')


def report(failed):
    with LOG.open('rb') as stream:
        stream.seek(0,2)
        stream.seek(max(0,stream.tell()-24000))
        text=stream.read().decode('utf-8',errors='replace')
    # Emit diagnostics FIRST: automatic compiler matchers can exhaust the quota.
    level='error' if failed else 'notice'
    for start in range(0,len(text),3000):
        print('::'+level+'::'+escape(text[start:start+3000]),flush=True)
    print('::stop-commands::nova-build-output',flush=True)
    print(text,flush=True)
    print('::nova-build-output::',flush=True)


if __name__=='__main__':
    if len(sys.argv)<2 or sys.argv[1] not in ('gradle','javac','java'): raise SystemExit('Only build tool invocations allowed')
    # Write continuously, not to an in-memory PIPE lost when timeout terminates
    # the process group. CI uploads this file even after a failed/terminated run.
    with LOG.open('wb') as output:
        process=subprocess.Popen(sys.argv[1:],stdout=output,stderr=subprocess.STDOUT)
        def terminate(number,frame):
            report(True)
            print('::error::Build command terminated by signal '+str(number)+'; partial output retained in ci-command.log',flush=True)
            raise SystemExit(128+number)
        signal.signal(signal.SIGTERM,terminate)
        code=process.wait()
    report(code!=0)
    raise SystemExit(code)
