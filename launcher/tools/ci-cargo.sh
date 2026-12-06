#!/usr/bin/env bash
set -uo pipefail
export CARGO_TERM_COLOR=never
cargo "$@" 2>&1 | tee cargo-output.log
code=${PIPESTATUS[0]}
if [ "$code" -ne 0 ]; then
  python3 - <<'PY'
from pathlib import Path
lines = Path('cargo-output.log').read_text(errors='replace').splitlines()
interesting = []
for i, line in enumerate(lines):
    if line.startswith('error') or 'FAILED' in line or line.startswith('failures:'):
        interesting.extend(lines[max(0, i-1):i+16])
text = '\n'.join(interesting or lines[-80:])[-25000:]
print('::error::' + text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A'))
PY
fi
exit "$code"
