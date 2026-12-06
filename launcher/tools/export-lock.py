"""Temporary CI transport of the public dependency lock, not credentials."""
import base64, gzip
from pathlib import Path
encoded = base64.b64encode(gzip.compress(Path('Cargo.lock').read_bytes())).decode()
for offset in range(0, len(encoded), 8000):
    print(f"::notice title=NovaLock-{offset // 8000:03d}::{encoded[offset:offset + 8000]}")
