#!/usr/bin/env python3
"""Expose compact javac diagnostics through bounded CI annotations; original build status is unchanged."""
import argparse
from collections import OrderedDict
from pathlib import Path
import re


def compact(text):
    text = re.sub(r'\x1b\[[0-9;]*m', '', text)
    errors = OrderedDict()
    matches = list(re.finditer(r'(?m)^([^\n]+?\.java):(\d+): error: ([^\n]+)', text))
    for index, match in enumerate(matches):
        name, line, message = match.groups()
        name = name.split('/nova-source-port/')[-1]
        if '/src/main/java/' in name:
            name = name.split('/src/main/java/')[-1]
        # A bounded per-error excerpt includes overload requirements and missing symbol details.
        end = matches[index+1].start() if index+1 < len(matches) else len(text)
        context = text[match.end():end].splitlines()[:9]
        detail = ' '.join(x.strip() for x in context if re.match(r'\s*(symbol:|location:|required:|found:|reason:|method )', x))
        entry = line + ': ' + message + (' | ' + detail if detail else '')
        bucket = errors.setdefault(name, [])
        if entry not in bucket:
            bucket.append(entry)
    return '\n'.join(name + '\n' + '\n'.join('  ' + entry for entry in entries) for name, entries in errors.items())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--log', required=True, type=Path)
    parser.add_argument('--part', type=int, choices=[0, 1, 2], required=True)
    args = parser.parse_args()
    if not args.log.is_file():
        print('No compiler log was produced; earlier workflow failures remain failures.')
        return
    report = compact(args.log.read_text(errors='replace'))
    if not report:
        print('No javac source diagnostics found; consult original failed build step/log.')
        return
    chunk_size, chunks_per_part = 3500, 8
    start = args.part * chunk_size * chunks_per_part
    for offset in range(start, min(len(report), start+chunk_size*chunks_per_part), chunk_size):
        chunk = report[offset:offset+chunk_size].replace('%','%25').replace('\r','%0D').replace('\n','%0A')
        print('::notice::NOVA_COMPILER_DETAIL_BLOCK=' + str(offset) + ':' + chunk)
    if len(report) > chunk_size * chunks_per_part * 3:
        print('Compiler details exceed annotation budget; full diagnostic log artifact remains authoritative.')


if __name__ == '__main__':
    main()
