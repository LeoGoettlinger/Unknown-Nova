#!/usr/bin/env python3
"""Explicit, source-bound testing publication. Does not authorize stable/candidate promotion.

All network/package input is data, never executable configuration. Existing releases/tags
are refused, never overwritten. A failed remote check leaves an unpublished draft.
"""
import argparse
import base64
import hashlib
import importlib.util
import io
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tarfile
import tempfile
import tomllib
import traceback
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[2]
REPO = 'LeoGoettlinger/Unknown-Nova'
BRANCH = 'arena/3456389a-unknown-nova'
REQUEST = 'migration/TESTING-PRERELEASE.json'
LAUNCHER_SOURCE = '958aab16451d765a2c54c84146ce5c2d627241dd'
MOD_SOURCE = '9bb96d07f47b328d5e8e4d59f125eef5b08ae29b'
PLUGIN_SOURCE = '17eb91d8402ed0286ed0be6a086acad8e10e6c15'
TAURI_SOURCE = '9379ff12ec0d87b969bb3e845acc5e34f19f5b31'


def require(ok, message):
    if not ok:
        raise ValueError(message)


def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT, text=True).strip()


def api(path):
    return json.loads(subprocess.check_output(['gh', 'api', 'repos/'+REPO+'/'+path]))


def digest(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def load(path):
    spec = importlib.util.spec_from_file_location('testing_'+Path(path).stem.replace('-', '_'), ROOT/path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def request():
    data = json.loads((ROOT/REQUEST).read_text())
    require(data['schema'] == 1 and data['authorized'] is True and data['publish'] is True, 'No explicit testing authorization')
    require(data['branch'] == BRANCH and data['scope'] == 'existing-exact-tested-builds-testing-prerelease', 'Wrong scope/branch')
    require(data['prerelease'] is True and data['latest'] is False and data['stable_1_0_accepted'] is False
            and data['overwrite_existing'] is False, 'No stable/latest/overwrite authorization')
    require(data['launcher']['source'] == LAUNCHER_SOURCE and data['launcher']['run'] == 53169855877
            and data['launcher']['version'] == '0.3.0-beta.1' and data['launcher']['tag'] == 'launcher-v0.3.0-beta.1'
            and data['launcher']['formats'] == ['deb', 'nsis', 'dmg'], 'Unreviewed launcher scope')
    require(data['mods']['source'] == MOD_SOURCE and data['mods']['run'] == 53152201458
            and data['mods']['targets'] == ['26.2', '26.3'], 'Unreviewed mod scope')
    require(data['plugin_source'] == {'repository': 'tauri-apps/tauri-gstreamer-plugin', 'commit': PLUGIN_SOURCE,
                                     'tag': 'gst-plugin-tauri-v0.0.2'}, 'Unreviewed plugin source')
    require(len(data['limitations']) >= 6, 'Missing acceptance limits')
    return data


def context():
    data = request()
    require(os.environ.get('GITHUB_REPOSITORY') == REPO and os.environ.get('GITHUB_REF') == 'refs/heads/'+BRANCH,
            'Only the fixed branch in the original repository')
    require(os.environ.get('GITHUB_EVENT_NAME') in ('push', 'workflow_dispatch'), 'Not a trusted publication event')
    require(git('rev-parse', 'HEAD') == os.environ.get('GITHUB_SHA'), 'Policy checkout differs from CI source')
    require(git('branch', '--show-current') == BRANCH, 'Wrong local branch')
    require(not git('status', '--porcelain', '--untracked-files=no'), 'Dirty tracked policy checkout')
    for spec in (data['launcher'], data['mods']):
        run = api(f"actions/runs/{spec['run']}")
        require(run['head_sha'] == spec['source'] and run['head_branch'] == BRANCH and run['conclusion'] == 'success'
                and run['status'] == 'completed' and run['run_attempt'] == 1, 'Pinned producer run not successful/exact source')
        jobs = api(f"actions/runs/{spec['run']}/jobs?per_page=100")
        require(jobs['total_count'] == len(jobs['jobs']) and all(j['conclusion'] == 'success' for j in jobs['jobs']),
                'Producer has failed/skipped/paginated jobs')
    # No unreviewed product changes hidden in policy commits; historical source is stated separately.
    for path, source in [('launcher/crates', LAUNCHER_SOURCE), ('launcher/ui', LAUNCHER_SOURCE),
                         ('unknown-nova/Spectre-26.2', MOD_SOURCE), ('unknown-nova/ports', MOD_SOURCE)]:
        require(git('rev-parse', 'HEAD:'+path) == git('rev-parse', source+':'+path), 'Product changed since reviewed build: '+path)
    return data


def fresh(path):
    require(not path.exists() and not path.is_symlink(), 'Refuse existing output: '+str(path))
    path.mkdir(parents=True)


def archive_source(source, output):
    subprocess.run(['git', 'archive', '--format=tar.gz', '--prefix=unknown-nova/', '-o', str(output), source], cwd=ROOT, check=True)
    with tarfile.open(output) as tar:
        names = set(tar.getnames())
        for name in ('launcher/Cargo.lock', 'launcher/ui/package-lock.json', 'launcher/LICENSE',
                     'launcher/ui/src/font/OFL.txt', 'unknown-nova/tools/prepare-port-sources.py',
                     'unknown-nova/ports/vendor/mcef-26.2/LICENSE', 'unknown-nova/ports/vendor/mcef-26.3/LICENSE'):
            require('unknown-nova/'+name in names, 'Source archive missing '+name)


def fetch(url, limit=256*1024**2):
    require(url.startswith(('https://registry.npmjs.org/', 'https://codeload.github.com/')), 'Unreviewed source host')
    with urllib.request.urlopen(url, timeout=120) as response:
        content = response.read(limit+1)
    require(0 < len(content) <= limit, 'Source download outside size bound')
    return content


def check_sri(content, sri):
    require(isinstance(sri, str) and len(sri.split()) == 1, 'Ambiguous npm integrity')
    algorithm, encoded = sri.split('-', 1)
    require(algorithm in ('sha512', 'sha256', 'sha1'), 'Unsupported npm integrity')
    require(hashlib.new(algorithm, content).digest() == base64.b64decode(encoded, validate=True), 'npm source integrity mismatch')


def npm_metadata(content):
    # @types and some older npm publishers use the package name, not 'package',
    # as their tar root. Accept one unambiguous root/package.json; never extract.
    with tarfile.open(fileobj=io.BytesIO(content), mode='r:gz') as tar:
        candidates = [m for m in tar if len(m.name.split('/')) == 2
                      and m.name.split('/')[0] not in ('', '.', '..') and m.name.endswith('/package.json')]
        require(len(candidates) == 1, 'Missing/ambiguous npm package metadata')
        member = candidates[0]
        require(member.isfile() and member.size <= 1024**2, 'Invalid npm package metadata')
        result = json.load(tar.extractfile(member))
        require(isinstance(result, dict), 'Invalid npm package object')
        return result


def dependency_sources(output):
    """Vendor exact locked Rust sources; retain npm source tarballs, no package scripts."""
    context()
    fresh(output)
    source_root = output/'input'
    source_root.mkdir()
    # Only trusted tracked input, extracted by git archive/tar; no downloaded source execution.
    subprocess.run(['git', 'archive', '-o', str(output/'input.tar'), LAUNCHER_SOURCE, 'launcher'], cwd=ROOT, check=True)
    with tarfile.open(output/'input.tar') as tar:
        tar.extractall(source_root, filter='data')
    (output/'input.tar').unlink()
    vendor = output/'cargo-vendor'
    print('::notice::NOVA_TESTING_SOURCE_PHASE=cargo-vendor; exact locked inputs, no build scripts', flush=True)
    result = subprocess.run(['cargo', 'vendor', '--locked', '--versioned-dirs', '--manifest-path',
                             str(source_root/'launcher/Cargo.toml'), str(vendor)], text=True,
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    require(result.returncode == 0, 'Locked cargo vendor failed:\n'+result.stderr[-8000:])
    require('replace-with' in result.stdout, 'Cargo did not produce vendor configuration')
    (output/'cargo-config.toml').write_text(result.stdout.replace(str(vendor), 'vendor'))
    cargo = []
    for folder in sorted(vendor.iterdir()):
        require(folder.is_dir() and not folder.is_symlink(), 'Invalid vendor directory')
        manifest = tomllib.loads((folder/'Cargo.toml').read_text())['package']
        license_value = manifest.get('license') or manifest.get('license-file')
        require(isinstance(license_value, str) and license_value.strip(), 'No declared crate license: '+folder.name)
        cargo.append({'directory': folder.name, 'name': manifest['name'], 'version': manifest['version'], 'license': license_value})
    lock = tomllib.loads((source_root/'launcher/Cargo.lock').read_text())
    require({(p['name'], p['version']) for p in lock['package'] if p.get('source')} == {(p['name'], p['version']) for p in cargo},
            'Cargo vendor inventory differs from locked dependencies')
    print('::notice::NOVA_TESTING_SOURCE_PHASE=cargo-inventory-complete; crates='+str(len(cargo)), flush=True)
    npm_dir = output/'npm-sources'
    npm_dir.mkdir()
    packages = json.loads((source_root/'launcher/ui/package-lock.json').read_text())['packages']
    npm = []
    for index, (path, package) in enumerate(sorted(packages.items())):
        if not path:
            continue
        url = package['resolved']
        content = fetch(url)
        check_sri(content, package['integrity'])
        name = f'{index:04d}.tgz'
        (npm_dir/name).write_bytes(content)
        meta = npm_metadata(content)
        require(meta['version'] == package['version'] and meta['name'] == path.rsplit('node_modules/', 1)[-1], 'npm package identity/version mismatch')
        license_value = meta.get('license') or meta.get('licenses') or package.get('license')
        require(license_value, 'Missing npm license: '+path)
        npm.append({'path': path, 'file': name, 'name': meta['name'], 'version': meta['version'], 'license': license_value,
                    'url': url, 'integrity': package['integrity'], 'sha256': hashlib.sha256(content).hexdigest()})
    print('::notice::NOVA_TESTING_SOURCE_PHASE=npm-inventory-complete; packages='+str(len(npm)), flush=True)
    extras = []
    for repository, revision, name in [('tauri-apps/tauri-gstreamer-plugin', PLUGIN_SOURCE, 'tauri-gstreamer-plugin'),
                                       ('tauri-apps/tauri', TAURI_SOURCE, 'tauri-cli-bundler')]:
        url = f'https://codeload.github.com/{repository}/tar.gz/{revision}'
        content = fetch(url)
        (output/(name+'.tar.gz')).write_bytes(content)
        with tarfile.open(fileobj=io.BytesIO(content), mode='r:gz') as tar:
            names = [m.name for m in tar if m.isfile()]
        require(any(n.endswith('/LICENSE-MIT') for n in names) and any(n.endswith('/LICENSE-APACHE-2.0') for n in names), 'Missing upstream licenses')
        extras.append({'repository': repository, 'commit': revision, 'file': name+'.tar.gz',
                       'sha256': hashlib.sha256(content).hexdigest()})
    shutil.rmtree(source_root)  # private, freshly created copy only; original source is archived separately
    report = {'schema': 1, 'launcher_source': LAUNCHER_SOURCE, 'cargo': cargo, 'npm': npm, 'additional_sources': extras,
              'appimage_included': False, 'no_reproducibility_claim': True}
    (output/'DEPENDENCY-SOURCES.json').write_text(json.dumps(report, indent=2)+'\n')
    (output/'README.md').write_text('''# Launcher dependency sources and retained licenses

The matching complete Nova source archive contains original/adapted LiquidLauncher
sources, notices, Inter's OFL, lockfiles and build scripts. This companion includes
all Cargo.lock registry/git dependencies as cargo-vendor, every npm-lock package as
an integrity-checked original tarball (including its notices), pinned Tauri CLI /
bundler source, and the source of the separately bundled GStreamer asset plugin.
DEPENDENCY-SOURCES.json maps package names, versions, licenses and archive digests.
Dependencies keep their own licenses; no relicensing is asserted.

For a vendored Rust build, extract cargo-vendor into the Nova source's launcher/vendor
and copy cargo-config.toml to launcher/.cargo/config.toml. It retains both the crates.io
and pinned git-source replacements generated by cargo vendor, using directory = "vendor".
Then run Cargo with --locked from launcher/. Npm tarballs can populate an npm cache
with npm cache add, followed by npm ci --offline --ignore-scripts. Native toolchains,
SDKs and OS libraries remain prerequisites, not included operating-system sources.
Follow launcher/AGENTS.md and the exact launcher-candidate.yml from the source archive
for production build commands/targets. Do not substitute a newer lockfile.

The DEB uses OS-provided shared libraries. The bundled asset plugin is MIT OR Apache-2.0;
its source commit is recorded above. Windows WebView2 and macOS system frameworks
are separately supplied platform runtime components. No AppImage (which additionally
bundles many OS shared libraries) is distributed in this release. No claim of byte
reproducibility, signed publisher authenticity or complete stable acceptance.
''')
    return report


def resequence(folder, sequence):
    """New, unpublished metadata only; never edits a previously published descriptor."""
    manifest_path = folder/'unknown-nova-release.json'
    report_path = folder/'release-build.json'
    original = manifest_path.read_bytes()
    manifest = json.loads(original)
    report = json.loads(report_path.read_text())
    require(manifest['schema'] == 2 and type(sequence) is int and 53152201458 < sequence < 2**64
            and type(manifest['sequence']) is int and sequence > manifest['sequence'], 'New publication needs increasing run-ID sequence')
    require(report['manifest_sha256'] == hashlib.sha256(original).hexdigest(), 'Original build manifest hash mismatch')
    require(not (folder/'ORIGINAL-CANDIDATE-MANIFEST.json').exists()
            and not (folder/'ORIGINAL-CANDIDATE-RELEASE-BUILD.json').exists(), 'Refuse repeated metadata repackaging')
    shutil.copy2(manifest_path, folder/'ORIGINAL-CANDIDATE-MANIFEST.json')
    shutil.copy2(report_path, folder/'ORIGINAL-CANDIDATE-RELEASE-BUILD.json')
    manifest['sequence'] = sequence
    manifest_path.write_text(json.dumps(manifest, indent=2)+'\n')
    report['manifest_sha256'] = digest(manifest_path)
    report_path.write_text(json.dumps(report, indent=2, sort_keys=True)+'\n')


def checksums(folder):
    paths = sorted(folder.iterdir())
    require(all(p.is_file() and not p.is_symlink() and re.fullmatch(r'[A-Za-z0-9_.+-]+', p.name) for p in paths), 'Unsafe release inventory')
    return ''.join(digest(p)+'  '+p.name+'\n' for p in paths if p.name != 'SHA256SUMS.txt')


def verify_staged(folder, policy_source=None, publication_sequence=None):
    require(folder.is_dir() and not folder.is_symlink(), 'No staged directory')
    require((folder/'SHA256SUMS.txt').read_text() == checksums(folder), 'Release bytes/inventory changed')
    report = json.loads((folder/'TESTING-RELEASE.json').read_text())
    require(report['schema'] == 1 and report['prerelease'] is True and report['latest'] is False
            and report['stable_accepted'] is False and report['policy_source'] == (policy_source or git('rev-parse', 'HEAD')), 'Wrong staged channel/source')
    require(report['request'] == request(), 'Staged authorization differs')
    allowed = {'launcher-v0.3.0-beta.1': LAUNCHER_SOURCE}
    for target, version in report.get('mod_versions', {}).items():
        require(target in ('26.2', '26.3') and re.fullmatch(r'0\.9\.3-nova-dist-candidate\.\d+\.mc'+re.escape(target), version), 'Wrong mod version')
        allowed['client-v'+version] = MOD_SOURCE
    require(report['tag'] in allowed and report['source'] == allowed[report['tag']], 'Wrong tag/product source')
    common = {'TESTING-RELEASE.json', 'SHA256SUMS.txt', 'RELEASE-NOTES.md', 'unknown-nova-complete-source.tar.gz',
              'LICENSE-LiquidLauncher.txt', 'LICENSE-Nova.txt', 'LICENSE-Inter-OFL.txt'}
    if report['tag'].startswith('launcher-'):
        require(report['mod_versions'] == {}, 'Foreign mod versions in launcher release')
        expected = common | {'launcher-dependency-sources.tar.gz', 'DEPENDENCY-SOURCES.json', 'download-integrity.json'}
        evidence = json.loads((ROOT/'migration/LAUNCHER-PRODUCTION-INSTALL.json').read_text())['attempt11']['payload_proofs']
        for platform, proof in evidence.items():
            for name in ('INSTALLER-PAYLOADS.json', 'CANDIDATE-INFO.json'):
                expected.add(platform+'-'+name)
            require(json.loads((folder/(platform+'-INSTALLER-PAYLOADS.json')).read_text()) == proof, 'Payload proof differs from reviewed installed build')
            for package in proof['packages']:
                if package['format'] in ('deb', 'nsis', 'dmg'):
                    path = folder/package['file']
                    expected.add(path.name)
                    require(path.stat().st_size == package['size'] and digest(path) == package['sha256'], 'Installer differs from reviewed installed build')
    else:
        require(set(report['mod_versions']) == {'26.2', '26.3'}, 'Incomplete mod version set')
        expected = common | {'unknown-nova.jar', 'fabric-api.jar', 'fabric-profile.json', 'minecraft-profile.json',
            'unknown-nova-release.json', 'release-build.json', 'java-packages.lock.json', 'LICENSE_spectre',
            'LICENSE_donut-client.txt', 'GONUTS-LICENSE.txt', 'LICENSE_credential-secure-storage.txt',
            'NOTICE_credential-secure-storage.txt', 'EMBEDDED-NOTICES.json', 'ORIGINAL-CANDIDATE-MANIFEST.json',
            'ORIGINAL-CANDIDATE-RELEASE-BUILD.json'}
        manifest = json.loads((folder/'unknown-nova-release.json').read_text())
        original = json.loads((folder/'ORIGINAL-CANDIDATE-MANIFEST.json').read_text())
        require(type(manifest['sequence']) is int and manifest['sequence'] == (publication_sequence or int(os.environ['GITHUB_RUN_ID']))
                and manifest['sequence'] > max(original['sequence'], 53152201458), 'Wrong publication sequence')
        require({k: v for k, v in manifest.items() if k != 'sequence'} == {k: v for k, v in original.items() if k != 'sequence'}, 'Only publication sequence may change')
        build_report = json.loads((folder/'release-build.json').read_text())
        original_report = json.loads((folder/'ORIGINAL-CANDIDATE-RELEASE-BUILD.json').read_text())
        require(build_report['manifest_sha256'] == digest(folder/'unknown-nova-release.json')
                and original_report['manifest_sha256'] == digest(folder/'ORIGINAL-CANDIDATE-MANIFEST.json')
                and {k: v for k, v in build_report.items() if k != 'manifest_sha256'} == {k: v for k, v in original_report.items() if k != 'manifest_sha256'}, 'Only manifest digest may change in build report')
        target = manifest['minecraft']
        require(target in report['mod_versions'] and manifest['version'] == report['mod_versions'][target]
                and report['tag'] == 'client-v'+manifest['version'], 'Wrong staged target/tag')
        evidence = json.loads((ROOT/'migration/CURRENT-SPECTRE-NATIVE-ATTEMPT14.json').read_text())
        require(digest(folder/'unknown-nova.jar') in {p['client_sha256'] for p in evidence['proofs'][target]}, 'Mod differs from native-tested JAR')
        require({f['name'] for f in manifest['files']} == set(load('launcher/tools/build-release.py').FILES), 'Wrong staged descriptor inventory')
        for item in manifest['files']:
            path = folder/item['name']
            require(path.stat().st_size == item['size'] and digest(path) == item['sha256']
                    and item['url'] == f'https://github.com/{REPO}/releases/download/{report["tag"]}/{path.name}', 'Wrong staged descriptor bytes/URL')
    require({p.name for p in folder.iterdir()} == expected, 'Missing/extra staged release assets')
    return report


def add_common(folder, spec, sources, data, mod_versions):
    shutil.copy2(sources, folder/'unknown-nova-complete-source.tar.gz')
    (folder/'TESTING-RELEASE.json').write_text(json.dumps({'schema': 1, 'tag': spec['tag'], 'source': spec['source'],
        'run': spec['run'], 'policy_source': git('rev-parse', 'HEAD'), 'request': data, 'mod_versions': mod_versions,
        'prerelease': True, 'latest': False, 'stable_accepted': False}, indent=2)+'\n')
    for src, name in [('launcher/LICENSE', 'LICENSE-LiquidLauncher.txt'), ('unknown-nova/LICENSE', 'LICENSE-Nova.txt'),
                      ('launcher/ui/src/font/OFL.txt', 'LICENSE-Inter-OFL.txt')]:
        content = subprocess.check_output(['git', 'show', spec['source']+':'+src], cwd=ROOT)
        (folder/name).write_bytes(content)
    (folder/'SHA256SUMS.txt').write_text(checksums(folder))
    verify_staged(folder)


def prior_sequences():
    releases = api('releases?per_page=100')
    require(len(releases) < 100, 'Need paginated catalog review')
    result = {'26.2': 0, '26.3': 0}
    with tempfile.TemporaryDirectory(prefix='nova-prior-descriptors-') as temp:
        for release in releases:
            if release['draft'] or not release['tag_name'].startswith('client-v'):
                continue
            assets = [a for a in release['assets'] if a['name'] == 'unknown-nova-release.json']
            require(len(assets) <= 1, 'Ambiguous prior descriptor')
            if not assets:
                continue  # explicit historical mod-only releases have no managed descriptor
            asset = assets[0]
            require(type(asset['size']) is int and 0 < asset['size'] <= 1024**2, 'Unbounded prior descriptor')
            path = Path(temp)/'descriptor.json'
            with path.open('wb') as stream:
                subprocess.run(['gh', 'api', '-H', 'Accept: application/octet-stream',
                                f'repos/{REPO}/releases/assets/{asset["id"]}'], stdout=stream, check=True)
            require(path.stat().st_size == asset['size'] and asset.get('digest') == 'sha256:'+digest(path), 'Prior descriptor integrity failed')
            manifest = json.loads(path.read_text())
            if manifest['schema'] == 1:
                continue  # same historical-schema exclusion as the production core
            require(manifest['schema'] == 2 and manifest['minecraft'] in result
                    and type(manifest['sequence']) is int and manifest['sequence'] > 0, 'Invalid prior managed descriptor')
            result[manifest['minecraft']] = max(result[manifest['minecraft']], manifest['sequence'])
    return result


def stage(incoming, dependencies, output):
    data = context()
    prior = prior_sequences()
    require(all(int(os.environ['GITHUB_RUN_ID']) > n for n in prior.values()), 'Publication would be hidden by prior higher catalog sequence')
    print('::notice::NOVA_TESTING_PRIOR_CATALOG_SEQUENCES='+json.dumps(prior), flush=True)
    fresh(output)
    temp = output/'sources'
    temp.mkdir()
    source_files = {}
    for source in (LAUNCHER_SOURCE, MOD_SOURCE):
        source_files[source] = temp/(source+'.tar.gz')
        archive_source(source, source_files[source])
    dep_report = json.loads((dependencies/'DEPENDENCY-SOURCES.json').read_text())
    require(dep_report['launcher_source'] == LAUNCHER_SOURCE and dep_report['appimage_included'] is False
            and dep_report['cargo'] and dep_report['npm'], 'Wrong/missing dependency sources')
    dep_archive = temp/'launcher-dependency-sources.tar.gz'
    with tarfile.open(dep_archive, 'w:gz') as tar:
        tar.add(dependencies, arcname='launcher-dependency-sources', recursive=True)
    launcher_in = incoming/'launcher'
    download_report = temp/'download-integrity.json'
    load('launcher/tools/verify-candidate-download.py').verify(launcher_in, LAUNCHER_SOURCE, data['launcher']['version'], download_report)
    folder = output/data['launcher']['tag']
    folder.mkdir()
    proofs = {}
    for platform in ('linux-x86_64', 'windows-x86_64', 'macos-aarch64'):
        source_dir = launcher_in/f'launcher-current-{platform}-UNSIGNED-NOT-A-RELEASE'
        payload = json.loads((source_dir/'INSTALLER-PAYLOADS.json').read_text())
        proofs[platform] = payload
        for package in payload['packages']:
            if package['format'] in data['launcher']['formats']:
                shutil.copy2(source_dir/package['file'], folder/package['file'])
        for name in ('INSTALLER-PAYLOADS.json', 'CANDIDATE-INFO.json'):
            shutil.copy2(source_dir/name, folder/(platform+'-'+name))
    require(len(list(folder.glob('*.deb'))) == len(list(folder.glob('*.exe'))) == len(list(folder.glob('*.dmg'))) == 1
            and not list(folder.glob('*.AppImage')), 'Wrong launcher release inventory')
    shutil.copy2(dep_archive, folder/dep_archive.name)
    shutil.copy2(dependencies/'DEPENDENCY-SOURCES.json', folder/'DEPENDENCY-SOURCES.json')
    shutil.copy2(download_report, folder/'download-integrity.json')
    (folder/'RELEASE-NOTES.md').write_text(notes(data['launcher'], data, launcher=True))
    add_common(folder, data['launcher'], source_files[LAUNCHER_SOURCE], data, {})
    mod_versions = {}
    mod_folders = []
    for target in data['mods']['targets']:
        source_dir = incoming/'mods'/f'current-spectre-distribution-{target}-UNACCEPTED-NOT-A-RELEASE-{MOD_SOURCE}'
        candidates = list(source_dir.rglob('unknown-nova-release.json'))
        require(len(candidates) == 1, 'Missing/ambiguous exact-target distribution')
        bundle = candidates[0].parent
        manifest = json.loads(candidates[0].read_text())
        version = manifest['version']
        candidate_context = json.loads((source_dir/'candidate-context.json').read_text())
        require(candidate_context['source'] == MOD_SOURCE and str(candidate_context['run']) == str(data['mods']['run'])
                and candidate_context['target'] == target and candidate_context['version'] == version
                and candidate_context['manifest_sha256'] == digest(candidates[0])
                and candidate_context['client_sha256'] == digest(bundle/'unknown-nova.jar'), 'Distribution context/source/hash mismatch')
        require(re.fullmatch(r'0\.9\.3-nova-dist-candidate\.\d+\.mc'+re.escape(target), version)
                and manifest['schema'] == 2 and manifest['minecraft'] == target, 'Invalid exact-target descriptor')
        require({f['name'] for f in manifest['files']} == set(load('launcher/tools/build-release.py').FILES), 'Wrong descriptor files')
        tag = 'client-v'+version
        folder = output/tag
        folder.mkdir()
        for f in manifest['files']:
            name = f['name']
            path = bundle/name
            require(path.is_file() and not path.is_symlink() and path.stat().st_size == f['size'] and digest(path) == f['sha256']
                    and f['url'] == f'https://github.com/{REPO}/releases/download/{tag}/{name}', 'Descriptor integrity/tag/URL mismatch')
            shutil.copy2(path, folder/name)
        require(load('launcher/tools/verify-client.py').verify(bundle/'unknown-nova.jar', target), 'Production JAR boundary failed')
        for name in ('unknown-nova-release.json', 'release-build.json', 'java-packages.lock.json'):
            shutil.copy2(bundle/name, folder/name)
        resequence(folder, int(os.environ['GITHUB_RUN_ID']))
        spec = {'tag': tag, 'version': version, 'target': target, **{k: data['mods'][k] for k in ('source', 'run')}}
        (folder/'RELEASE-NOTES.md').write_text(notes(spec, data, launcher=False))
        # Preserve all original/adapted mod notices, including source-built MCEF.
        with zipfile.ZipFile(bundle/'unknown-nova.jar') as jar:
            names = jar.namelist()
            for name in ('LICENSE_spectre', 'LICENSE_donut-client.txt', 'GONUTS-LICENSE.txt',
                         'LICENSE_credential-secure-storage.txt', 'NOTICE_credential-secure-storage.txt'):
                (folder/name).write_bytes(jar.read(name))
            embedded = [n for n in names if n.endswith('.jar')]
            inventory = {}
            for name in embedded:
                with zipfile.ZipFile(io.BytesIO(jar.read(name))) as nested:
                    inventory[name] = [n for n in nested.namelist() if re.search(r'(^|/)(LICENSE|NOTICE|COPYING)', n, re.I)]
            (folder/'EMBEDDED-NOTICES.json').write_text(json.dumps(inventory, indent=2)+'\n')
        mod_versions[target] = version
        mod_folders.append((folder, spec))
    for folder, spec in mod_folders:
        add_common(folder, spec, source_files[MOD_SOURCE], data, mod_versions)
    shutil.rmtree(temp)
    print('::notice::NOVA_TESTING_STAGED='+json.dumps({'tags': sorted(p.name for p in output.iterdir()), 'stable_accepted': False}))


def notes(spec, data, launcher):
    heading = 'Launcher '+spec['version'] if launcher else 'Minecraft '+spec['target']+' / '+spec['version']
    common = f'''# Unknown Nova — {heading} testing prerelease

**Testing only. NOT stable 1.0, NOT latest, unsigned/unnotarized.**
Exact unchanged production build source: `{spec['source']}`.
Producer checks: https://github.com/{REPO}/actions/runs/{spec['run']} .
The later policy commit authorizes this scoped publication; it is not the binary build commit.
Original candidate reports remain unchanged, including their NOT-A-RELEASE scope and false
acceptance flags: they record what CI proved then, not this later publication decision.

'''
    if launcher:
        common += '''## Downloads and installation

- Windows x86_64: the `-setup.exe` installer (NSIS).
- Linux x86_64: the `.deb` package, on a compatible Debian/Ubuntu desktop with WebKitGTK4.1.
- macOS Apple Silicon: the `.dmg`; copy the application to an owned application location.
- No Intel-macOS, Windows/Linux ARM package or AppImage is included.

Use a separate test installation and back up worlds/config first. Do not install over a
valuable existing setup. Do not disable Smart App Control, Gatekeeper, antivirus or other
OS protections if an unsigned package is blocked. Without a trusted signature it may be
impossible to run on your system; the source archives remain available for inspection/builds.

All three packages passed hosted install/remove and exact installed-main-binary checks;
fixtures survived. These production-installed applications were NOT started in that check.
Separate Linux native managed-game/world/offline-restart evidence is not a substitute for
installed-production, physical hardware or real-provider acceptance. No self-updater catalog
is published. The retained LiquidLauncher frontend is adapted from CCBlueX (GPL-3.0-or-later),
with original notices retained. Inter is SIL OFL1.1. Dependency sources/licenses are in the
companion source archive; use both archives for rebuilding. They are not installer assets.

AppImage is deliberately withheld until the additionally bundled system-library source and
license inventory and portable runtime are accepted. Linux DEB uses OS-provided shared libs.

This preview-channel launcher only uses valid published exact-target distribution descriptors;
no guessed fallback or use of historical mod-only releases. Allow publication of the separate
26.2/26.3 distributions to finish before testing online installation. Preview support is compiled
in; this does not promote any stable updater or waive manifest/hash checks.
Default game target is26.2. For the separate26.3workspace, start the executable with
`--minecraft-target=26.3`; this is not an in-place26.2world/pack migration. Existing nonempty
26.3extra-mod/pack selections are refused rather than silently adopted or discarded.

'''
    else:
        target = spec['target']
        loader, fabric = {'26.2': ('0.19.3', '0.155.2+26.2'), '26.3': ('0.20.1', '0.170.0+26.3')}[target]
        common += f'''## Installation and scope

Exactly Minecraft **{target}**, Java **25**, Fabric Loader **{loader}**, Fabric API **{fabric}**.
For manual use, put `unknown-nova.jar` and `fabric-api.jar` in a fresh matching Fabric test
instance's mods directory. Do not install alongside Spectre: compatibility mod ID is `spectre`.
For managed use the schema2 descriptor pins these unchanged files and public profile metadata;
its exact version/tag URLs are retained. Only its publication sequence is raised to the current
publication workflow run ID (older internal run-number sequences would lose to historical releases).
The original candidate descriptor/build report are also included; only the sequence and matching
manifest digest in release-build.json change. Minecraft binaries/assets are not redistributed.
The version deliberately says dist-candidate; publishing it as a test is NOT stable acceptance.

Separate native Linux software-rendered launcher/game/disposable-world and offline new-process
restart passed for this source/target. No hardware GPU/input/full-generation/module-visual parity,
real account, production-installed runtime or signed-platform acceptance is claimed. The runtime
probe JAR is not shipped. Full tracked original and generated-source build inputs, source-built
MCEF26.2/26.3, transformations and license notices are in the source archive. Dependencies keep
their own licenses; the main Spectre foundation is Cody/cody-raves, GPL-3.0-only, with Donut MIT
and other retained notices. Embedded dependency notices remain in their original nested JARs.

Rebuild: Java25 + Gradle9.9.0, from the complete source archive:
`python3 unknown-nova/tools/build-target.py --target {target}{' --experimental' if target == '26.3' else ''}`.
The26.3 generated port remains explicitly experimental;26.4.1 is not distributed.

'''
    common += '## Known limitations (not passed gates)\n\n'+''.join('- '+s+'\n' for s in data['limitations'])
    common += '''
Settings/accounts/proxies: persistent secrets require the OS credential service; no plaintext
fallback. Real provider refresh/storage-size/native-browser behavior remains unaccepted. Never
share account/vault/config data. Source dependencies/native services may make network requests;
browser/addons are opt-in. This is not an independent security audit or regression-free promise.

SHA256SUMS checks integrity, not independent publisher authenticity. Uploaded assets are downloaded
and rehashed before and after publication. Original historical releases/tags/backups are untouched.
'''
    return common


def verify_remote(release, folder, report, draft):
    require(release['tag_name'] == report['tag'] and release['target_commitish'] == report['source']
            and release['draft'] is draft and release['prerelease'] is True, 'Remote release source/channel mismatch')
    assets = release['assets']
    local = {p.name: p for p in folder.iterdir()}
    require(len(assets) == len(local) and {a['name'] for a in assets} == set(local), 'Remote asset inventory mismatch')
    # Stream independently downloaded content to disk rather than buffering large sources.
    with tempfile.TemporaryDirectory(prefix='nova-remote-integrity-') as temp:
        for asset in assets:
            path = local[asset['name']]
            require(asset['size'] == path.stat().st_size, 'Remote asset size mismatch')
            if not draft:
                require(asset.get('browser_download_url') == f'https://github.com/{REPO}/releases/download/{report["tag"]}/{path.name}', 'Wrong public asset URL')
            remote = Path(temp)/'asset'
            with remote.open('wb') as stream:
                subprocess.run(['gh', 'api', '-H', 'Accept: application/octet-stream',
                                f'repos/{REPO}/releases/assets/{asset["id"]}'], stdout=stream, check=True)
            require(digest(remote) == digest(path), 'Independently downloaded remote asset hash differs')
            if asset.get('digest'):
                require(asset['digest'] == 'sha256:'+digest(path), 'GitHub asset digest mismatch')
            remote.unlink()


def recovery_request():
    data = json.loads((ROOT/'migration/TESTING-PRERELEASE-RECOVERY.json').read_text())
    require(data['schema'] == 1 and data['authorized'] is True
            and data['scope'] == 'finish-exact-unpublished-testing-draft-without-replacing-assets', 'No draft recovery authorization')
    require(data['policy_source'] == '7cc14d8143b63666370767de4804cec617c22e17' and data['staged_run'] == 53176724755
            and data['artifact_id'] == 18416857084
            and data['artifact_name'] == 'source-bound-testing-publication-'+data['policy_source']
            and data['artifact_digest'] == 'sha256:5a9587f538ac2668ee83d4de3d6e902ed585b3d6e2a07a489ffd1d754634ae69'
            and data['existing_drafts'] == {'launcher-v0.3.0-beta.1': 506745459}
            and data['empty_drafts'] == {'client-v0.9.3-nova-dist-candidate.23.mc26.2': 506752293,
                                         'client-v0.9.3-nova-dist-candidate.23.mc26.3': 506752302}, 'Unreviewed recovery identity')
    require(data['prerelease'] is True and data['latest'] is False and data['stable_accepted'] is False
            and data['allow_asset_replacement'] is False and data['allow_published_release'] is False
            and data['workflow_may_publish'] is False and data['publication_via'] == 'explicit-session-github-connection-after-hosted-byte-approval', 'No overwrite/published recovery')
    require(set(data['expected_tags']) == {'launcher-v0.3.0-beta.1', 'client-v0.9.3-nova-dist-candidate.23.mc26.2',
                                         'client-v0.9.3-nova-dist-candidate.23.mc26.3'}, 'Wrong recovery tag set')
    artifact = api('actions/artifacts/'+str(data['artifact_id']))
    require(artifact['name'] == data['artifact_name'] and artifact['digest'] == data['artifact_digest']
            and artifact['expired'] is False and artifact['workflow_run']['id'] == data['staged_run']
            and artifact['workflow_run']['head_sha'] == data['policy_source'], 'Recovery artifact provenance differs')
    run = api('actions/runs/'+str(data['staged_run']))
    require(run['head_sha'] == data['policy_source'] and run['status'] == 'completed' and run['conclusion'] == 'failure', 'Original recovery run differs')
    jobs = api('actions/runs/'+str(data['staged_run'])+'/jobs?per_page=100')['jobs']
    require({j['name']: j['conclusion'] for j in jobs} == {'regressions': 'success', 'prepare': 'success', 'publish': 'failure'},
            'Original regression/preparation was not accepted')
    require(git('show', data['policy_source']+':'+REQUEST) == (ROOT/REQUEST).read_text().strip(), 'Original testing authorization changed')
    return data


def release_command(command):
    try:
        subprocess.run(command, check=True, text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    except subprocess.CalledProcessError as error:
        raise ValueError('Release '+command[2]+' failed: '+(error.stderr or '')[-5000:]) from None


def draft_by_tag(tag):
    # A draft may have no tag ref and releases/tags/TAG can legitimately return404.
    # Resolve its immutable numeric ID from the authenticated list, never guess.
    releases = api('releases?per_page=100')
    require(len(releases) < 100, 'Need paginated draft lookup')
    matches = [r for r in releases if r['tag_name'] == tag]
    require(len(matches) == 1, 'Missing/ambiguous created draft')
    return matches[0]


def publish(output, recover=False, drafts_only=False):
    context()
    recovery = recovery_request() if recover else None
    require(not recover or drafts_only, 'Recovery workflow cannot publish; explicit session publication requires hosted byte approval')
    folders = sorted(output.iterdir(), key=lambda p: (not p.name.startswith('launcher-'), p.name))
    require(len(folders) == 3 and sum(p.name.startswith('launcher-') for p in folders) == 1, 'Require complete three-release set')
    if recovery:
        require({p.name for p in folders} == set(recovery['expected_tags']), 'Recovery staging tag set differs')
        reports = [verify_staged(folder, recovery['policy_source'], recovery['staged_run']) for folder in folders]
    else:
        reports = [verify_staged(folder) for folder in folders]
    # Check every target before any draft creation. Only explicit ID-bound draft
    # recovery can adopt an existing release; public releases/tags are never adopted.
    existing = api('releases?per_page=100')
    require(len(existing) < 100, 'Need paginated existing-release review')
    adopted = {}
    for report in reports:
        matches = [r for r in existing if r['tag_name'] == report['tag']]
        expected_id = (recovery['existing_drafts'] | recovery['empty_drafts']).get(report['tag']) if recovery else None
        if expected_id:
            require(len(matches) == 1 and matches[0]['id'] == expected_id and matches[0]['draft'] is True
                    and matches[0]['prerelease'] is True and matches[0]['target_commitish'] == report['source'], 'Recovery draft identity/state differs')
            if report['tag'] in recovery['empty_drafts']:
                require(matches[0]['assets'] == [], 'Only exactly empty named mod drafts may receive assets')
            adopted[report['tag']] = matches[0]
        else:
            require(not matches, 'Release already exists; no overwrite/resume')
        remote = subprocess.check_output(['git', 'ls-remote', '--tags', 'origin', 'refs/tags/'+report['tag']], cwd=ROOT)
        require(not remote.strip(), 'Tag already exists; no overwrite')
    drafts = []
    for folder, report in zip(folders, reports):
        if report['tag'] in adopted:
            release = adopted[report['tag']]
            if report['tag'] in recovery['empty_drafts']:
                current = api('releases/'+str(release['id']))
                require(current['draft'] is True and current['assets'] == [], 'Draft changed before first asset upload')
                require(current['body'] == (folder/'RELEASE-NOTES.md').read_text(), 'Empty draft notes differ from original staged notes')
                release_command(['gh', 'release', 'upload', report['tag'], '--repo', REPO,
                                 *[str(p) for p in sorted(folder.iterdir())]])
                release = api('releases/'+str(release['id']))
        else:
            release_command(['gh', 'release', 'create', report['tag'], '--repo', REPO, '--target', report['source'], '--draft',
                             '--prerelease', '--latest=false', '--title', 'Unknown Nova '+report['tag']+' — testing only',
                             '--notes-file', str(folder/'RELEASE-NOTES.md'), *[str(p) for p in sorted(folder.iterdir())]])
            release = draft_by_tag(report['tag'])
        verify_remote(release, folder, report, True)
        drafts.append(release)
    # Every draft must be remotely byte-verified before the first publication. Launcher first.
    if drafts_only:
        proof = byte_proof(folders, reports, drafts, public=False)
        emit_proof(proof, public=False)
        return proof
    results = []
    for folder, report, release in zip(folders, reports, drafts):
        if recovery:
            verify_staged(folder, recovery['policy_source'], recovery['staged_run'])
        else:
            verify_staged(folder)
        release_command(['gh', 'release', 'edit', report['tag'], '--repo', REPO, '--draft=false', '--prerelease', '--latest=false'])
        public = api('releases/'+str(release['id']))
        verify_remote(public, folder, report, False)
        results.append({'tag': public['tag_name'], 'id': public['id'], 'url': public['html_url'],
                        'source': report['source'], 'prerelease': True, 'assets': len(public['assets'])})
        print('::notice::NOVA_TESTING_PUBLISHED='+json.dumps(results[-1]), flush=True)
    return results


def byte_proof(folders, reports, releases, public):
    return {'schema': 1, 'scope': 'public-byte-roundtrip' if public else 'draft-byte-roundtrip-only-not-public',
            'workflow_source': git('rev-parse', 'HEAD'), 'run': int(os.environ['GITHUB_RUN_ID']),
            'staged_policy': '7cc14d8143b63666370767de4804cec617c22e17', 'staged_run': 53176724755,
            'all_assets_independently_downloaded_and_rehashed': True, 'stable_accepted': False,
            'releases': [{'id': release['id'], 'tag': report['tag'], 'source': report['source'],
                          'draft': not public, 'prerelease': True,
                          'assets': [{'id': asset['id'], 'name': asset['name'], 'size': asset['size'],
                                      'sha256': digest(folder/asset['name'])} for asset in release['assets']]}
                         for folder, report, release in zip(folders, reports, releases)]}


def emit_proof(proof, public):
    # GitHub truncates long annotation messages at4096characters. Transport the
    # complete proof in bounded chunks, then a short digest-bound completion notice.
    encoded = json.dumps(proof, sort_keys=True, separators=(',', ':'))
    sha = hashlib.sha256(encoded.encode()).hexdigest()
    chunks = [encoded[i:i+1800] for i in range(0, len(encoded), 1800)]
    for index, chunk in enumerate(chunks):
        record = {'index': index, 'total': len(chunks), 'sha256': sha, 'data': chunk}
        print('::notice::NOVA_TESTING_PROOF_CHUNK='+json.dumps(record, separators=(',', ':')), flush=True)
    summary = {key: value for key, value in proof.items() if key != 'releases'}
    summary.update({'proof_sha256': sha, 'proof_chunks': len(chunks),
                    'releases': [{'id': r['id'], 'tag': r['tag'], 'assets': len(r['assets'])} for r in proof['releases']]})
    marker = 'NOVA_TESTING_PUBLIC_VERIFIED=' if public else 'NOVA_TESTING_DRAFTS_VERIFIED='
    print('::notice::'+marker+json.dumps(summary, separators=(',', ':')), flush=True)


def verify_public(output, public=True):
    context()
    recovery = recovery_request()
    folders = sorted(output.iterdir(), key=lambda p: (not p.name.startswith('launcher-'), p.name))
    require({p.name for p in folders} == set(recovery['expected_tags']) and len(folders) == 3, 'Wrong public verification staging')
    ids = recovery['existing_drafts'] | recovery['empty_drafts']
    reports, releases = [], []
    for folder in folders:
        report = verify_staged(folder, recovery['policy_source'], recovery['staged_run'])
        release = api('releases/'+str(ids[folder.name]))
        verify_remote(release, folder, report, not public)
        reports.append(report)
        releases.append(release)
    proof = byte_proof(folders, reports, releases, public=public)
    emit_proof(proof, public=public)
    return proof


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('command', choices=['sources', 'stage', 'publish', 'recover', 'verify-public', 'verify-drafts'])
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--input', type=Path)
    parser.add_argument('--dependencies', type=Path)
    args = parser.parse_args()
    if args.command == 'sources':
        dependency_sources(args.output.resolve())
    elif args.command == 'stage':
        require(args.input and args.dependencies, 'Stage needs input and dependency sources')
        stage(args.input.resolve(), args.dependencies.resolve(), args.output.resolve())
    elif args.command in ('verify-public', 'verify-drafts'):
        verify_public(args.output.resolve(), public=args.command == 'verify-public')
    else:
        publish(args.output.resolve(), recover=args.command == 'recover', drafts_only=args.command == 'recover')


if __name__ == '__main__':
    try:
        main()
    except Exception:
        # Bounded traceback/commands only: never dump environment, auth headers or tokens.
        text = traceback.format_exc()[-12000:]
        escaped = text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')
        print('::error::Testing publication stopped: '+escaped, flush=True)
        raise
