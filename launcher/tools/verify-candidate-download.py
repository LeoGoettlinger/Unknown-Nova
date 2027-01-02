#!/usr/bin/env python3
"""Rehash same-run downloaded unsigned candidate containers on a fresh CI runner.

This checks artifact transport/report consistency, not publisher authenticity,
reproducible builds, installer execution, or a second payload extraction.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re

TARGETS = {'linux-x86_64': {'deb': '.deb', 'appimage': '.AppImage'},
           'windows-x86_64': {'nsis': '-setup.exe'}, 'macos-aarch64': {'dmg': '.dmg'}}
MAX_PACKAGE = 2 * 1024**3


def regular(path, limit):
    if path.is_symlink() or not path.is_file() or not 0 < path.stat().st_size <= limit:
        raise ValueError('Require bounded regular downloaded file: ' + path.name)
    return path.stat().st_size


def unique(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError('Duplicate metadata key')
        result[key] = value
    return result


def constant(value):
    raise ValueError('Nonfinite metadata')


def metadata(path):
    regular(path, 1024**2)
    result = json.loads(path.read_text(encoding='utf-8'), object_pairs_hook=unique, parse_constant=constant)
    if not isinstance(result, dict):
        raise ValueError('Require object metadata')
    return result


def digest(value):
    if not isinstance(value, str) or not re.fullmatch('[0-9a-f]{64}', value):
        raise ValueError('Invalid SHA256 metadata')
    return value


def binary(value):
    if (not isinstance(value, dict) or set(value) != {'size', 'sha256'}
            or type(value['size']) is not int or not 0 < value['size'] <= 256 * 1024**2):
        raise ValueError('Invalid binary digest/size')
    digest(value['sha256'])


def verify(download, source, version, report):
    if not re.fullmatch('[0-9a-f]{40}', source) or not re.fullmatch(r'\d+\.\d+\.\d+-(?:beta|preview)\.\d+', version):
        raise ValueError('Require explicit candidate source and prerelease version')
    if download.is_symlink() or not download.is_dir() or report.exists() or report.is_symlink() or not report.parent.is_dir():
        raise ValueError('Require downloaded directory and fresh report')
    names = {f'launcher-current-{target}-UNSIGNED-NOT-A-RELEASE' for target in TARGETS}
    if {p.name for p in download.iterdir()} != names:
        raise ValueError('Missing or extra platform artifacts')
    verified = []
    for target, formats in TARGETS.items():
        folder = download / f'launcher-current-{target}-UNSIGNED-NOT-A-RELEASE'
        if folder.is_symlink() or not folder.is_dir():
            raise ValueError('Require actual platform artifact directory')
        assets = {f'unknown-nova-launcher-{version}-{target}{suffix}': kind for kind, suffix in formats.items()}
        sums_name = f'SHA256SUMS-{target}.txt'
        if {p.name for p in folder.iterdir()} != set(assets) | {sums_name, 'CANDIDATE-INFO.json', 'INSTALLER-PAYLOADS.json'}:
            raise ValueError('Unexpected downloaded candidate inventory')
        candidate = metadata(folder / 'CANDIDATE-INFO.json')
        payload = metadata(folder / 'INSTALLER-PAYLOADS.json')
        for data in (candidate, payload):
            if (type(data.get('schema')) is not int or data['schema'] != 1 or data.get('source_commit') != source
                    or data.get('version') != version or data.get('target') != target
                    or data.get('signing_accepted') is not False or data.get('publish_ready') is not False):
                raise ValueError('Downloaded source/version/target/acceptance mismatch')
        if (candidate.get('scope') != 'internal-production-package-candidate-NOT-A-RELEASE'
                or candidate.get('architecture_checked') is not True or candidate.get('release_build') is not True
                or candidate.get('managed_current_spectre_distribution_accepted') is not False
                or candidate.get('install_game_account_restart_accepted') is not False
                or payload.get('scope') != 'internal-unsigned-installer-payload-inspection-NOT-A-RELEASE'
                or payload.get('payload_identity_verified') is not True
                or payload.get('installer_execution_accepted') is not False):
            raise ValueError('Missing scoped candidate/payload verification')
        reference = payload.get('reference_binary'); binary(reference)
        if reference['sha256'] != digest(candidate.get('binary_sha256')):
            raise ValueError('Downloaded reference-binary metadata disagrees')
        packages = payload.get('packages')
        if not isinstance(packages, list) or len(packages) != len(assets):
            raise ValueError('Invalid package list')
        regular(folder / sums_name, 4096)
        sums = {}
        for line in (folder / sums_name).read_text(encoding='utf-8').splitlines():
            match = re.fullmatch(r'([0-9a-f]{64})  ([A-Za-z0-9._-]+)', line)
            if not match or match[2] in sums:
                raise ValueError('Malformed or duplicate container checksum')
            sums[match[2]] = match[1]
        if set(sums) != set(assets):
            raise ValueError('Container checksum inventory mismatch')
        seen = set()
        for package in packages:
            if not isinstance(package, dict):
                raise ValueError('Invalid package metadata')
            name = package.get('file')
            if not isinstance(name, str) or name not in assets or name in seen or package.get('format') != assets[name]:
                raise ValueError('Ambiguous or foreign package metadata')
            seen.add(name)
            size = regular(folder / name, MAX_PACKAGE)
            with (folder / name).open('rb') as stream:
                sha = hashlib.file_digest(stream, 'sha256').hexdigest()
            if type(package.get('size')) is not int or package['size'] != size or package.get('sha256') != sha or sums[name] != sha:
                raise ValueError('Downloaded container differs from payload report/checksums')
            if package.get('exact_predicted_binary_match') is not True:
                raise ValueError('Missing producer exact predicted payload check')
            binary(package.get('payload'))
            transform = package.get('expected_transformation')
            if not isinstance(transform, dict) or transform.get('raw_binary') != reference:
                raise ValueError('Reference transformation provenance mismatch')
            if assets[name] == 'dmg':
                if transform.get('type') != 'none' or package['payload'] != reference:
                    raise ValueError('Unexpected macOS transformation')
            else:
                code = {'deb': 'DEB', 'appimage': 'APP', 'nsis': 'NSS'}[assets[name]]
                if (transform.get('type') != 'tauri-cli-2.13.0-first-bundle-marker'
                        or transform.get('from') != '__TAURI_BUNDLE_TYPE_VAR_UNK'
                        or transform.get('to') != '__TAURI_BUNDLE_TYPE_VAR_' + code
                        or type(transform.get('offset')) is not int
                        or not 0 <= transform['offset'] <= reference['size'] - len(transform['from'])
                        or (assets[name] != 'appimage' and package['payload']['size'] != reference['size'])):
                    raise ValueError('Unexpected bundle marker transformation')
                if assets[name] == 'appimage':
                    rpath = transform.get('elf_rpath')
                    if (not isinstance(rpath, dict) or rpath.get('linuxdeploy_commit') != '07333c6e942c7d71782b66be924c5d867f9dfdfc'
                            or rpath.get('value') != '$ORIGIN/../lib' or rpath.get('no_redundant_strip') is not True
                            or not isinstance(rpath.get('tool_version'), str) or not rpath['tool_version'].startswith('patchelf ')):
                        raise ValueError('Unexpected AppImage RPATH transformation')
                    digest(rpath.get('tool_sha256'))
            verified.append({'target': target, 'file': name, 'size': size, 'sha256': sha})
    result = {'schema': 1, 'source_commit': source, 'version': version,
              'scope': 'same-run-artifact-download-rehash-NOT-A-RELEASE', 'containers': verified,
              'downloaded_container_hashes_match': True, 'producer_reports_consistent': True,
              'payload_reinspected': False, 'reproducible_build_accepted': False,
              'installer_execution_accepted': False, 'signing_accepted': False, 'publish_ready': False}
    with report.open('x', encoding='utf-8') as stream:
        stream.write(json.dumps(result, indent=2) + '\n')
    print('::notice::NOVA_CANDIDATE_DOWNLOAD=' + json.dumps(result, separators=(',', ':')))
    return result


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['download', 'report']:
        parser.add_argument('--' + name, required=True, type=Path)
    for name in ['source', 'version']:
        parser.add_argument('--' + name, required=True)
    args = parser.parse_args()
    try:
        verify(args.download, args.source, args.version, args.report)
    except Exception as error:
        message = str(error)[:4000].replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')
        print('::error::Candidate download verification failed: ' + message, flush=True)
        raise SystemExit(1)
