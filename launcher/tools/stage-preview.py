#!/usr/bin/env python3
"""Stage uniquely named UNSIGNED preview/beta installers. Never signs or publishes."""
import argparse
import hashlib
from pathlib import Path
import re
import shutil

TARGETS = {
    'linux-x86_64': [('deb', '.deb'), ('appimage', '.AppImage')],
    'windows-x86_64': [('nsis', '-setup.exe')],
    'macos-aarch64': [('dmg', '.dmg')],
    'macos-x86_64': [('dmg', '.dmg')],
}


def stage(bundle, target, version, out):
    if target not in TARGETS or not re.fullmatch(r'\d+\.\d+\.\d+-(?:preview|beta)\.\d+', version):
        raise ValueError('Only explicit preview/beta versions and supported targets')
    if out.exists():
        raise ValueError('Refusing existing output')
    inputs = []
    for folder, suffix in TARGETS[target]:
        candidates = [p for p in (bundle/folder).glob('*'+suffix) if p.is_file() and not p.is_symlink()]
        if len(candidates) != 1 or candidates[0].stat().st_size == 0:
            raise ValueError(f'Expected exactly one nonempty {folder}/{suffix} installer')
        extension = '-setup.exe' if target.startswith('windows') else suffix
        inputs.append((candidates[0], f'unknown-nova-launcher-{version}-{target}{extension}'))
    out.mkdir(parents=True)
    for source, name in inputs:
        shutil.copyfile(source, out/name)
    checksums(out, f'SHA256SUMS-{target}.txt')


def checksums(folder, name='SHA256SUMS.txt'):
    target = folder/name
    if target.exists(): raise ValueError('Refusing existing checksum list')
    entries = sorted(p for p in folder.iterdir() if p.is_file() and p != target)
    if not entries: raise ValueError('No staged assets')
    lines = []
    for path in entries:
        with path.open('rb') as stream:
            lines.append(f'{hashlib.file_digest(stream, "sha256").hexdigest()}  {path.name}\n')
    target.write_text(''.join(lines), encoding='utf-8')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--bundle', type=Path, required=True)
    parser.add_argument('--target', choices=TARGETS, required=True)
    parser.add_argument('--version', required=True)
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    stage(args.bundle, args.target, args.version, args.out)
