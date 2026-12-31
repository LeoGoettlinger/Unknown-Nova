#!/usr/bin/env python3
"""Scoped 26.2 testing-beta packaging. Legacy/stable/launcher release locks stay in force."""
import argparse
import hashlib
import io
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tarfile
import zipfile

ROOT = Path(__file__).resolve().parents[2]
REPO = 'LeoGoettlinger/Unknown-Nova'
BRANCH = 'arena/3456389a-unknown-nova'
BASELINE = '59b54a1d3946b3bdd57502a3b368f941729d460d'
REVIEWED = {'0.9.1-nova-beta.1+mc26.2': BASELINE,
            '0.9.2-nova-beta.1+mc26.2': 'c2435e4d922b30009b0db845e681d3950412572e'}
REQUESTS = {'migration/BETA-26.2.json', 'migration/BETA-26.2-0.9.2.json'}


def request_path():
    path = os.environ.get('NOVA_MOD_BETA_REQUEST', 'migration/BETA-26.2.json')
    require(path in REQUESTS, 'Unreviewed beta request path')
    return path


CHECKS = ['source-policy', 'fresh-26.2-build', 'security-and-atlas-fixtures', 'native-vault-three-os',
          'exact-target-package-integrity', 'complete-corresponding-source', 'remote-asset-digests']


def require(condition, message):
    if not condition:
        raise ValueError(message)


def request():
    data = json.loads((ROOT/request_path()).read_text())
    require(data['schema'] == 1 and data['authorized'] is True, 'Missing beta authorization')
    require(data['branch'] == BRANCH and data['target'] == '26.2', 'Wrong branch/target')
    require(data['scope'] == 'mod-only-testing-prerelease', 'Not a testing-mod beta request')
    require(data['prerelease'] is True and data['latest'] is False, 'Never stable/latest')
    for flag in ['launcher', 'newer_targets', 'stable_release_accepted', 'native_gameplay_accepted']:
        require(data[flag] is False, 'Unsupported scope or false runtime claim')
    require(data['version'] in REVIEWED, 'Invalid or unreviewed beta version')
    expected = 'migration/BETA-26.2.json' if data['version'].startswith('0.9.1-') else 'migration/BETA-26.2-0.9.2.json'
    require(request_path() == expected, 'Version/request mismatch')
    require(data['tag'] == 'client-v'+data['version'].replace('+mc', '.mc'), 'Tag/version mismatch')
    require(data['required_checks'] == CHECKS, 'Required checks cannot be dropped')
    require(len(data['limitations']) >= 3 and 'Unsigned' in data['signing_claim'], 'Missing limitations')
    return data


def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT, text=True).strip()


def context():
    data = request()
    require(os.environ.get('GITHUB_REPOSITORY') == REPO, 'Wrong repository')
    require(os.environ.get('GITHUB_REF') == 'refs/heads/'+BRANCH, 'Not the fixed working branch')
    require(os.environ.get('GITHUB_EVENT_NAME') in ['push', 'workflow_dispatch'], 'Untrusted publication event')
    sha = git('rev-parse', 'HEAD')
    require(sha == os.environ.get('GITHUB_SHA'), 'Checkout/CI revision mismatch')
    require(not git('status', '--porcelain', '--untracked-files=no'), 'Tracked source must be clean')
    # Newer-version work must not silently change the known baseline in this beta.
    for folder in ['src/main/java', 'src/main/resources']:
        path = 'unknown-nova/Spectre-26.2/'+folder
        require(git('rev-parse', sha+':'+path) == git('rev-parse', REVIEWED[data['version']]+':'+path), '26.2 production tree changed; beta needs new review')
    return data, sha


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def inspect_jar(path, version):
    with zipfile.ZipFile(path) as jar:
        names = jar.namelist()
        require(len(names) == len(set(names)), 'Duplicate JAR paths')
        meta = json.loads(jar.read('fabric.mod.json'))
        require(meta['version'] == version and meta['name'] == 'Unknown Nova' and meta['id'] == 'spectre', 'Wrong beta identity')
        require(meta['depends']['minecraft'] == '=26.2' and meta['depends']['java'] == '>=25', 'Not exact-target Java25 beta')
        require(meta['depends']['fabric-api'] == '>=0.155.2+26.2', 'Unexpected Fabric API')
        require(meta['entrypoints'] == {'client': ['net.spectre.client.SpectreClientMod']}, 'Unexpected runtime entrypoint')
        require(meta['custom']['unknownnova:testingBeta'] is True and meta['custom']['unknownnova:target'] == '26.2', 'Beta/target marker absent')
        require(meta['authors'] == ['cody-raves'] and meta['license'] == 'GPL-3.0-only', 'Lost upstream attribution')
        forbidden = ['SmokeClient', 'SmokeBrandingCapture', 'SmokeBuilderCamera', 'DemoClient', 'ShowcaseCapture', '/fixtures/',
                     'DiscordPresenceModule', '/webhook/', '/discord/', 'net/spectre/client/platform/NativeFileDialogs.class',
                     'net/spectre/client/input/LegacyKeys.class', 'net/spectre/client/imgui/SdlPlatform.class']
        require(not any(marker in name for name in names for marker in forbidden), 'Test/removed/newer-port class leaked into beta')
        require('spectre.mixins.json' in names and 'spectre.accesswidener' in names, 'Production mixins/access widener absent')
        mixins = json.loads(jar.read('spectre.mixins.json'))
        require(not any('Smoke' in x or 'MixinSdlEvents' in x for x in mixins['client']), 'Experimental/test mixin leaked')
        for cls in ['ProtectedCredentialFiles', 'OsCredentialKeys', 'PrivacyPolicy', 'LocalFiles']:
            require(f'net/spectre/client/security/{cls}.class' in names, 'Protected storage/privacy component missing')
        for license_name in ['LICENSE_spectre', 'GONUTS-LICENSE.txt']:
            require(license_name in names, 'Inherited license missing: '+license_name)
        for name in names:
            if name.endswith('.class'):
                content = jar.read(name).lower()
                require(b'discord.gg/' not in content and b'discordapp.com/api/webhooks/' not in content, 'Removed invite/webhook URL')
        nested = {item['file'] for item in meta['jars']}
        require(nested <= set(names), 'Missing nested dependency')
        require(any('credential-secure-storage' in x for x in nested), 'OS vault library not packaged')
        require(any('jna-platform' in x for x in nested), 'Native vault platform adapter not packaged')
        mcef = [x for x in nested if 'mcef-modern-nova-source-26.2' in x]
        require(len(mcef) == 1, 'Expected one source-built exact-target browser dependency')
        with zipfile.ZipFile(io.BytesIO(jar.read(mcef[0]))) as browser:
            browser_meta = json.loads(browser.read('fabric.mod.json'))
            require(browser_meta['depends']['minecraft'] == '=26.2', 'Foreign-target MCEF')
            require('LICENSE_mcef-modern' in browser.namelist(), 'Browser license absent')
            require(any('jcef-api' in x['file'] for x in browser_meta['jars']), 'JCEF API not packaged')
    if version.startswith('0.9.2-'):
        with zipfile.ZipFile(path) as jar:
            for cls in ['render/ProgressBarModule', 'misc/SoundDetectorModule', 'render/ore/VanillaOreGenerator', 'misc/staff/StaffRosterMonitor']:
                require('net/spectre/client/module/impl/'+cls+'.class' in jar.namelist(), 'Current integration missing: '+cls)
            require('LICENSE_donut-client.txt' in jar.namelist(), 'Donut MIT attribution missing')
    return {'identity': True, 'exact_target': True, 'production_only': True, 'protected_storage_packaged': True,
            'source_built_browser': True, 'attribution': True}


def stage(output):
    data, sha = context()
    require(not output.exists(), 'Refusing to overwrite staged beta')
    libs = ROOT/'unknown-nova/Spectre-26.2/build/libs'
    binary = libs/('unknown-nova-'+data['version']+'.jar')
    sources = libs/('unknown-nova-'+data['version']+'-sources.jar')
    checks = inspect_jar(binary, data['version'])
    with zipfile.ZipFile(sources) as jar:
        require('net/spectre/client/security/ProtectedCredentialFiles.java' in jar.namelist(), 'Sources incomplete')
        require('net/spectre/client/platform/NativeFileDialogs.java' not in jar.namelist(), 'Foreign source overlay packaged')
    output.mkdir(parents=True)
    shutil.copy2(binary, output/binary.name)
    shutil.copy2(sources, output/sources.name)
    archive = output/('unknown-nova-'+data['version']+'-complete-source.tar.gz')
    subprocess.run(['git', 'archive', '--format=tar.gz', '--output='+str(archive.resolve()), sha,
                    'LICENSE', 'unknown-nova', 'migration/BETA-26.2.json', 'migration/SOURCE-IMPORT.json',
                    '.github/scripts/mod_beta_26_2.py', '.github/workflows/mod-beta-26.2.yml',
                    request_path(), '.github/workflows/mod-beta-26.2-current.yml', 'migration/ORE-PREDICTION-RESULT.json'], cwd=ROOT, check=True)
    with tarfile.open(archive) as tar:
        files = set(tar.getnames())
        for name in ['unknown-nova/settings.gradle', 'unknown-nova/Spectre-26.2/build.gradle',
                     'unknown-nova/tools/beta-26.2.init.gradle', 'unknown-nova/ports/mcef-candidate.gradle',
                     'unknown-nova/ports/vendor/mcef-26.2/LICENSE', 'migration/BETA-26.2.json']:
            require(name in files, 'Corresponding build source missing: '+name)
    report = {'schema': 1, 'scope': data['scope'], 'target': '26.2', 'version': data['version'], 'commit': sha,
              'run_id': os.environ['GITHUB_RUN_ID'], 'checks': checks, 'native_gameplay_accepted': False,
              'signing_claim': data['signing_claim'], 'limitations': data['limitations'],
              'production_source_tree': git('rev-parse', sha+':unknown-nova/Spectre-26.2/src/main')}
    (output/'BUILD-INFO.json').write_text(json.dumps(report, indent=2)+'\n')
    (output/'BETA-REQUEST.json').write_text(json.dumps(data, indent=2)+'\n')
    notes = f'''# Unknown Nova {data['version']} — Minecraft 26.2 testing beta

**Mod only, prerelease, not latest/stable.** No launcher or26.3/26.4.1 mod is included.
Built from `{sha}` in https://github.com/{REPO}/actions/runs/{os.environ['GITHUB_RUN_ID']} .

Requires Minecraft **26.2**, Java **25**, Fabric Loader **0.19.3+**, Fabric API **0.155.2+26.2**.
Install only the main `unknown-nova-*.jar` in a separate Fabric test instance's `mods` directory;
source JAR/tarball are for source inspection/rebuilding, not installation. Keep backups of worlds/config.
Do not install alongside the original Spectre mod: the compatibility mod ID remains `spectre`.

Fresh CI: full26.2 build, source/policy, Atlas and security/serialization/protected-storage fixtures;
real disposable OS-vault round-trips on Windows, macOS and Linux. Package identity, exact target,
source-built MCEF, dependency presence, production entrypoint/mixins and release checksums are verified.
These checks do not prove native graphics, real account/provider/proxy/browser or gameplay correctness.

{data['signing_claim']}

Accounts/tokens and authenticated proxies persist via OS-vault-backed encrypted files.
A desktop's locked/unavailable vault can prevent loading/saving: preserve the originals and unlock
its OS credential service; no plaintext/key-file fallback. Never share config/vault data.
Browser/addons are opt-in; network services/native Chromium and installed addons have their own risks.

Known limits:
'''+''.join('- '+x+'\n' for x in data['limitations'])+'''
The26.3/26.4.1 port changes are separate generated-source overlays, not this26.2 production tree.
No claim of regression-free operation, malware certification, OS signing or Smart App Control approval.
Do not disable OS security controls if an alert occurs. Stable/launcher/global migration release locks stay intact.

Spectre foundation: Cody / cody-raves, GPL-3.0-only. Nova integration contributors and inherited notices
remain in the JAR/source. Source-built MCEF and other dependencies retain their own licenses.
Complete corresponding source/build inputs are included in the `-complete-source.tar.gz` archive.
Rebuild with Java25, Gradle9.9.0, working dependency access:
`cd unknown-nova && NOVA_MOD_BETA_REQUEST='''+request_path()+''' gradle --no-daemon -I tools/beta-26.2.init.gradle :Spectre-26.2:build :Spectre-26.2:atlasChecks`.
`SHA256SUMS.txt` checks integrity, not publisher authenticity or an independent security audit.
'''
    (output/'BETA-NOTES.md').write_text(notes)
    sums = ''.join(digest(p)+'  '+p.name+'\n' for p in sorted(output.iterdir()))
    (output/'SHA256SUMS.txt').write_text(sums)
    print(json.dumps(report, indent=2))


def api(endpoint):
    return json.loads(subprocess.check_output(['gh', 'api', 'repos/'+REPO+'/'+endpoint]))


def verify_remote(release, output, sha, draft):
    data = request()
    require(release['tag_name'] == data['tag'] and release['target_commitish'] == sha, 'Wrong remote source/tag')
    require(release['draft'] is draft and release['prerelease'] is True, 'Wrong remote release channel')
    local = {p.name: p for p in output.iterdir()}
    require(set(local) == {a['name'] for a in release['assets']} and len(local) == len(release['assets']), 'Remote asset set mismatch')
    for asset in release['assets']:
        path = local[asset['name']]
        require(asset['size'] == path.stat().st_size, 'Remote asset size mismatch')
        # Independently hash downloaded bytes; do not rely on optional GitHub digest metadata.
        content = subprocess.check_output(['gh', 'api', '-H', 'Accept: application/octet-stream',
                                           'repos/'+REPO+'/releases/assets/'+str(asset['id'])])
        require(hashlib.sha256(content).hexdigest() == digest(path), 'Remote asset digest mismatch')


def publish(output):
    data, sha = context()
    report = json.loads((output/'BUILD-INFO.json').read_text())
    require(report['commit'] == sha and report['version'] == data['version'], 'Stale staged beta')
    require(report['native_gameplay_accepted'] is False and all(report['checks'].values()), 'Missing packaging results')
    require(json.loads((output/'BETA-REQUEST.json').read_text()) == data, 'Staged request changed')
    rows = (output/'SHA256SUMS.txt').read_text().splitlines()
    checked = set()
    for row in rows:
        expected, name = row.split('  ', 1)
        require(Path(name).name == name and name not in checked, 'Unsafe/duplicate checksum entry')
        require(digest(output/name) == expected, 'Changed staged bytes')
        checked.add(name)
    require(checked == {p.name for p in output.iterdir()}-{'SHA256SUMS.txt'}, 'Unverified extra staged file')
    inspect_jar(output/('unknown-nova-'+data['version']+'.jar'), data['version'])
    # An existing tag/release is never overwritten. gh create also refuses existing releases.
    tags = subprocess.run(['git', 'ls-remote', '--tags', 'origin', 'refs/tags/'+data['tag']], cwd=ROOT, capture_output=True, text=True, check=True)
    require(not tags.stdout.strip(), 'Existing tag; choose a new reviewed beta version')
    for page in range(1, 101):
        releases = api('releases?per_page=100&page='+str(page))
        require(not any(r['tag_name'] == data['tag'] for r in releases), 'Existing release; never clobber')
        if len(releases) < 100:
            break
    else:
        raise ValueError('Release catalog exceeded verification budget')
    subprocess.run(['gh', 'release', 'create', data['tag'], '--repo', REPO, '--target', sha, '--draft', '--prerelease',
                    '--latest=false', '--title', 'Unknown Nova '+data['version']+' — 26.2 testing beta',
                    '--notes-file', str(output/'BETA-NOTES.md'), *[str(p) for p in sorted(output.iterdir())]], check=True)
    # GitHub's tag endpoint cannot resolve an auto-tagged draft until publication.
    drafts = [r for r in api('releases?per_page=100') if r['tag_name'] == data['tag']]
    require(len(drafts) == 1, 'Expected exactly one newly created draft')
    release = api('releases/'+str(drafts[0]['id']))
    verify_remote(release, output, sha, True)
    subprocess.run(['gh', 'release', 'edit', data['tag'], '--repo', REPO, '--draft=false', '--prerelease', '--latest=false'], check=True)
    verify_remote(api('releases/'+str(release['id'])), output, sha, False)
    print('BETA_PUBLISHED=https://github.com/'+REPO+'/releases/tag/'+data['tag'])



def resume_verified_draft(output, run_id, release_id):
    """Finish only a byte-identical draft whose original source/build/native jobs succeeded."""
    data, current_sha = context()
    require(run_id > 0 and release_id > 0, 'Explicit original run and draft IDs required')
    run = api('actions/runs/'+str(run_id))
    require(run['path'] == '.github/workflows/mod-beta-26.2.yml' and run['event'] == 'push', 'Wrong originating workflow/event')
    require(run['head_branch'] == BRANCH and run['status'] == 'completed', 'Unfinished/foreign source run')
    sha = run['head_sha']
    require(re.fullmatch(r'[0-9a-f]{40}', sha), 'Invalid source SHA')
    jobs = api('actions/runs/'+str(run_id)+'/jobs?per_page=100')['jobs']
    required = {'source-policy', 'build-candidate',
                'native-vault / native-vault (ubuntu-24.04)',
                'native-vault / native-vault (windows-latest)',
                'native-vault / native-vault (macos-latest)'}
    require({j['name'] for j in jobs if j['conclusion'] == 'success'} >= required, 'Original source/build/native jobs did not all succeed')
    for path in ['unknown-nova/Spectre-26.2', 'unknown-nova/MCEF-26.2', 'unknown-nova/settings.gradle',
                 'unknown-nova/ports/vendor/mcef-26.2', 'unknown-nova/ports/mcef-candidate.gradle',
                 'unknown-nova/tools/beta-26.2.init.gradle', 'migration/BETA-26.2.json']:
        require(git('rev-parse', sha+':'+path) == git('rev-parse', current_sha+':'+path), 'Candidate build inputs changed since verified run')
    report = json.loads((output/'BUILD-INFO.json').read_text())
    require(report['commit'] == sha and str(report['run_id']) == str(run_id), 'Artifact not from original verified build')
    require(report['version'] == data['version'] and report['native_gameplay_accepted'] is False, 'Artifact identity/runtime claim mismatch')
    require(all(report['checks'].values()) and json.loads((output/'BETA-REQUEST.json').read_text()) == data, 'Artifact request/check mismatch')
    checked = set()
    for row in (output/'SHA256SUMS.txt').read_text().splitlines():
        expected, name = row.split('  ', 1)
        require(Path(name).name == name and name not in checked, 'Unsafe/duplicate checksum entry')
        require(digest(output/name) == expected, 'Changed verified build artifact')
        checked.add(name)
    require(checked == {p.name for p in output.iterdir()}-{'SHA256SUMS.txt'}, 'Unverified additional file')
    inspect_jar(output/('unknown-nova-'+data['version']+'.jar'), data['version'])
    release = api('releases/'+str(release_id))
    verify_remote(release, output, sha, True)
    subprocess.run(['gh', 'release', 'edit', data['tag'], '--repo', REPO, '--draft=false', '--prerelease', '--latest=false'], check=True)
    verify_remote(api('releases/'+str(release_id)), output, sha, False)
    print('BETA_PUBLISHED=https://github.com/'+REPO+'/releases/tag/'+data['tag'])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=['preflight', 'stage', 'publish', 'resume-verified-draft'])
    parser.add_argument('--output', type=Path, default=ROOT/'beta-26.2-output')
    parser.add_argument('--verified-run', type=int, default=0)
    parser.add_argument('--draft-id', type=int, default=0)
    args = parser.parse_args()
    if args.command == 'preflight':
        print(json.dumps(context()[0], indent=2))
    elif args.command == 'stage':
        stage(args.output)
    elif args.command == 'publish':
        publish(args.output)
    else:
        resume_verified_draft(args.output, args.verified_run, args.draft_id)


if __name__ == '__main__':
    main()
