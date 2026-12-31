#!/usr/bin/env python3
"""Prepare a complete experimental source tree using explicit namespace moves, never excluding modules/GUI."""
import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def transform(data, replacements):
    # Longest first protects specific call-site contracts from generic namespace rules.
    for before in sorted(replacements, key=len, reverse=True):
        data = data.replace(before, replacements[before])
    return data


def replacements_for(target, config):
    if target not in config['targets']:
        raise ValueError('No experimental API migration for target')
    return {**config['replacements'], **config.get('target_replacements', {}).get(target, {})}


def prepare(target):
    config = json.loads((ROOT/'ports/namespace-migrations.json').read_text())
    if target not in config['targets']:
        raise ValueError('No experimental namespace migration for target')
    replacements = replacements_for(target, config)
    source = ROOT/'Spectre-26.2/src/main/java'
    destination = ROOT/'ports'/('Spectre-'+target)/'build/generated/nova-source-port'
    destination.mkdir(parents=True, exist_ok=True)
    overlay = ROOT/'ports/shared/src/main/java'
    expected = set()
    additions = {Path(name) for name in config.get('additional_sources', [])}
    if any(p.is_absolute() or '..' in p.parts or p.suffix != '.java' for p in additions):
        raise ValueError('Unsafe additional port source path')
    available = {p.relative_to(overlay) for p in overlay.rglob('*.java')}
    if not additions <= available:
        raise ValueError('Missing explicitly declared port helper')
    unknown = {p.relative_to(overlay) for p in overlay.rglob('*.java')} - {p.relative_to(source) for p in source.rglob('*.java')} - additions
    if unknown:
        raise ValueError('Port overrides must replace an existing source: ' + str(unknown))
    for path in sorted(source.rglob('*.java')):
        relative = path.relative_to(source)
        expected.add(relative)
        result = destination/relative
        result.parent.mkdir(parents=True, exist_ok=True)
        origin = overlay/relative if (overlay/relative).is_file() else path
        data = transform(origin.read_bytes().decode('utf-8'), replacements).encode('utf-8')
        if not result.is_file() or result.read_bytes() != data:
            result.write_bytes(data)
    for relative in sorted(additions):
        expected.add(relative)
        result = destination/relative
        result.parent.mkdir(parents=True, exist_ok=True)
        data = transform((overlay/relative).read_text(), replacements).encode('utf-8')
        if not result.is_file() or result.read_bytes() != data:
            result.write_bytes(data)
    # Only discard stale GENERATED Java files in this fixed build directory. Never touch source/repository roots.
    for path in destination.rglob('*.java'):
        if path.relative_to(destination) not in expected:
            path.unlink()
    return destination, len(expected)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--target', required=True, choices=['26.3', '26.4.1'])
    args = parser.parse_args()
    directory, count = prepare(args.target)
    print(json.dumps({'target': args.target, 'source_files': count, 'generated_directory': str(directory),
                      'excluded_modules_or_gui': 0, 'runtime_accepted': False}))


if __name__ == '__main__':
    main()
