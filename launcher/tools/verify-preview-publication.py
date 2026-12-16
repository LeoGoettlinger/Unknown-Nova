#!/usr/bin/env python3
"""Validate preview release metadata via gh, including GitHub's manifest SHA-256."""
import argparse
import json
import re
import subprocess

REPO = 'LeoGoettlinger/Unknown-Nova'


def api(path):
    return json.loads(subprocess.check_output(['gh', 'api', f'repos/{REPO}/{path}'], text=True))


def validate(release, tag, commit, draft, expected):
    if (release.get('tag_name') != tag or release.get('prerelease') is not True
            or release.get('draft') is not draft or release.get('target_commitish') != commit):
        raise ValueError('Wrong release tag, commit, draft or prerelease state')
    assets = release.get('assets', [])
    names = [asset['name'] for asset in assets]
    if len(set(names)) != len(names) or not set(expected).issubset(names):
        raise ValueError('Missing or duplicate release assets')
    for asset in assets:
        if asset.get('size', 0) <= 0 or asset.get('state') != 'uploaded':
            raise ValueError('Incomplete release asset')
        url = asset.get('browser_download_url', '')
        expected_url = f'https://github.com/{REPO}/releases/download/{tag}/{asset["name"]}'
        # GitHub gives an untagged-* URL to drafts whose real tag is not created yet.
        # Accept ONLY that repository-local temporary URL during draft validation;
        # the public check below still requires the exact final release tag.
        temporary = re.fullmatch(
            re.escape(f'https://github.com/{REPO}/releases/download/')
            + r'untagged-[0-9a-f]+/' + re.escape(asset['name']), url)
        if url != expected_url and not (draft and temporary):
            raise ValueError('Unexpected release asset origin')
        if not re.fullmatch(r'sha256:[0-9a-f]{64}', asset.get('digest') or ''):
            raise ValueError('Missing GitHub SHA-256 for release asset')


def verify(version, commit, draft=False):
    if not re.fullmatch(r'\d+\.\d+\.\d+-preview\.\d+', version) or not re.fullmatch(r'[0-9a-f]{40}', commit):
        raise ValueError('Invalid version or commit')
    common = ['SHA256SUMS.txt', 'INSTALLATION-DE.md', 'unknown-nova-source.tar.gz', 'LAUNCHER-LICENSE.txt']
    expected = {
        'client': ['unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json', 'unknown-nova-release.json'],
        'launcher': [f'unknown-nova-launcher-{version}-{suffix}' for suffix in [
            'linux-x86_64.deb', 'linux-x86_64.AppImage', 'windows-x86_64-setup.exe', 'macos-aarch64.dmg', 'macos-x86_64.dmg']],
    }
    for kind, files in expected.items():
        tag = f'{kind}-v{version}'
        if draft:
            matches = [r for r in api('releases?per_page=100') if r.get('tag_name') == tag]
            if len(matches) != 1: raise ValueError('Missing or duplicate release draft')
            release = matches[0]
        else:
            release = api(f'releases/tags/{tag}')
        validate(release, tag, commit, draft, files + common)
        if not draft:
            reference = api(f'git/ref/tags/{tag}')['object']
            if reference['type'] != 'commit' or reference['sha'] != commit:
                raise ValueError('Published release tag does not point at the verified commit')
        print(f'PASS {"draft" if draft else "public prerelease"}: {tag}, complete assets and GitHub SHA-256')


if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--version', required=True)
    p.add_argument('--commit', required=True)
    p.add_argument('--draft', action='store_true')
    a = p.parse_args()
    verify(a.version, a.commit, a.draft)
