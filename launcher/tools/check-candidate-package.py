#!/usr/bin/env python3
"""Check production candidate identity/architecture; never signs, publishes or waives integration gates."""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import tomllib

ROOT = Path(__file__).resolve().parents[2]
TARGETS = {'linux-x86_64', 'windows-x86_64', 'macos-aarch64'}


def architecture(data, target):
    if target not in TARGETS:
        raise ValueError('Unreviewed candidate target')
    if target == 'windows-x86_64':
        if len(data) < 64 or data[:2] != b'MZ':
            raise ValueError('Not a PE executable')
        offset = struct.unpack_from('<I', data, 60)[0]
        if offset > len(data)-6 or data[offset:offset+4] != b'PE\0\0' or struct.unpack_from('<H', data, offset+4)[0] != 0x8664:
            raise ValueError('Expected PE x86_64')
    elif target == 'linux-x86_64':
        if len(data) < 20 or data[:6] != b'\x7fELF\x02\x01' or struct.unpack_from('<H', data, 18)[0] != 62:
            raise ValueError('Expected ELF64 little-endian x86_64')
    else:
        if len(data) < 8 or struct.unpack_from('<II', data) != (0xfeedfacf, 0x0100000c):
            raise ValueError('Expected native Mach-O arm64')


def versions(root=ROOT):
    request = json.loads((root/'migration/LAUNCHER-RELEASE-REQUEST.json').read_text())
    if request.get('schema') != 1 or request.get('authorized') is not True or request.get('branch') != 'arena/3456389a-unknown-nova' or request.get('scope') != 'launcher-testing-prerelease-request':
        raise ValueError('Missing scoped candidate authorization')
    version = request['version']
    if request['publish_ready'] is not False or request['candidate_only_until_accepted'] is not True:
        raise ValueError('This tool cannot authorize publication')
    cargo = tomllib.loads((root/'launcher/Cargo.toml').read_text())
    tauri = json.loads((root/'launcher/crates/launcher/tauri.conf.json').read_text())
    ui = json.loads((root/'launcher/ui/package.json').read_text())
    lock = json.loads((root/'launcher/ui/package-lock.json').read_text())
    if not all(value == version for value in [cargo['workspace']['package']['version'], tauri['version'], ui['version'], lock['version'], lock['packages']['']['version']]):
        raise ValueError('Candidate versions disagree')
    packages = tomllib.loads((root/'launcher/Cargo.lock').read_text())['package']
    for name in ['unknown-nova-launcher','liquidlauncher-gui','liquidlauncher-minecraft','liquidbounce']:
        matches = [p for p in packages if p['name'] == name]
        if len(matches) != 1 or matches[0]['version'] != version:
            raise ValueError('Workspace lock version mismatch: '+name)
    return version


def check(binary, target, report):
    version = versions()
    if binary.is_symlink() or not binary.is_file() or report.exists():
        raise ValueError('Require a regular binary and a new report')
    # PE headers can reference an offset well past the DOS stub; bounded reads, never execute candidate code.
    with binary.open('rb') as stream:
        architecture(stream.read(4*1024*1024), target)
    sha = subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip()
    changed = subprocess.check_output(['git','status','--porcelain','--untracked-files=no'],cwd=ROOT,text=True)
    if changed:
        # Report only tracked path/status metadata, never file contents or credentials.
        # Keep rejecting the candidate; do not reset, normalize or allowlist changes.
        message = 'Build modified tracked inputs (candidate rejected; no reset): '+changed[:4000].replace('\n', '; ')
        # Unhandled Python stderr is not reliably exposed by GitHub's annotation API.
        print('::error::'+message.replace('%','%25').replace('\r','%0D').replace('\n','%0A'), flush=True)
        raise ValueError(message)
    with binary.open('rb') as stream:
        digest = hashlib.file_digest(stream,'sha256').hexdigest()
    result = {'schema':1,'scope':'internal-production-package-candidate-NOT-A-RELEASE','version':version,'source_commit':sha,'target':target,'binary_sha256':digest,'architecture_checked':True,'release_build':True,'signing_accepted':False,'managed_current_spectre_distribution_accepted':False,'install_game_account_restart_accepted':False,'publish_ready':False,'notice':'Unsigned internal candidate. Never disable OS security controls. UI/native tests and binary format checks are not installer/runtime/signature acceptance.'}
    report.write_text(json.dumps(result,indent=2)+'\n')
    print('::notice::LAUNCHER_CANDIDATE_PACKAGE='+target+'; architecture and tracked-input checks PASS; NOT A RELEASE')


if __name__ == '__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--binary',required=True,type=Path)
    parser.add_argument('--target',required=True,choices=sorted(TARGETS))
    parser.add_argument('--report',required=True,type=Path)
    args=parser.parse_args()
    check(args.binary,args.target,args.report)
