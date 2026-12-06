"""Temporary CI transport of the public dependency lock, not credentials."""
import base64, gzip, sys
from pathlib import Path
encoded = base64.b64encode(gzip.compress(Path('Cargo.lock').read_bytes(), compresslevel=9)).decode()
chunks = [encoded[i:i+3500] for i in range(0, len(encoded), 3500)]
part = int(sys.argv[1]) if len(sys.argv) > 1 else 0
for i in range(part * 9, min((part + 1) * 9, len(chunks))):
    print(f"::notice title=NovaLock-{i:03d}::{chunks[i]}")
