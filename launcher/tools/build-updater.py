#!/usr/bin/env python3
"""Prepare Tauri's updater metadata from already signed native bundles. Never signs/publishes."""
import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import re


def build(version, platforms, out):
    if not re.fullmatch(r'\d+\.\d+\.\d+', version):
        raise ValueError('Release version must be x.y.z')
    result = {}
    for pair in platforms:
        target, value = pair.split('=', 1)
        if target not in ('linux-x86_64', 'windows-x86_64', 'darwin-aarch64', 'darwin-x86_64') or target in result:
            raise ValueError('Unknown/duplicate updater target')
        path = Path(value)
        signature = Path(str(path) + '.sig').read_text().strip()
        if not path.is_file() or path.stat().st_size == 0 or not signature or not re.fullmatch(r'[\w.\-+ ()]+', path.name):
            raise ValueError('Missing/invalid signed bundle')
        from urllib.parse import quote
        result[target] = {'url': f'https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/launcher-v{version}/{quote(path.name)}', 'signature': signature}
    if not result:
        raise ValueError('No signed platforms')
    output = {'version': version, 'notes': 'Unknown Nova Launcher update. See repository release notes.',
              'pub_date': datetime.now(timezone.utc).isoformat().replace('+00:00', 'Z'), 'platforms': result}
    if out.exists(): raise ValueError('Refusing to overwrite existing updater metadata')
    out.write_text(json.dumps(output, indent=2) + '\n', encoding='utf-8')


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--version', required=True)
    p.add_argument('--platform', action='append', required=True, help='target=/path/to/bundle (with adjacent .sig)')
    p.add_argument('--out', type=Path, required=True)
    a = p.parse_args(); build(a.version, a.platform, a.out)
