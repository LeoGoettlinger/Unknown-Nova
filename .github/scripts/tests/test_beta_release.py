"""Offline beta safety regressions. Fixtures are not signed installers or live publication proof."""
import copy
import importlib.util
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import yaml

ROOT = Path(__file__).resolve().parents[3]
spec = importlib.util.spec_from_file_location('beta_release', ROOT/'.github/scripts/beta_release.py')
beta = importlib.util.module_from_spec(spec)
spec.loader.exec_module(beta)


def workflow(name):
    return yaml.load((ROOT/'.github/workflows'/name).read_text(), Loader=yaml.BaseLoader)


class BetaContracts(unittest.TestCase):
    def test_synchronized_version_and_target_release_identity(self):
        data = beta.config()
        beta.synchronized(data['version'])
        self.assertEqual(data['targets'], ['26.2', '26.3'])
        self.assertEqual(len(set(beta.tags(data['version']))), 3)
        self.assertIn('.mc26.2', beta.tags(data['version'])[0])
        self.assertIn('.mc26.3', beta.tags(data['version'])[1])
        self.assertEqual(len(beta.installer_names(data['version'], 'linux-x86_64')), 2)
        self.assertEqual(sum(len(beta.installer_names(data['version'], p)) for p in beta.PLATFORMS), 5)

    def test_only_explicit_beta_versions_and_exact_inventory(self):
        data = beta.config()
        for changes in [{'version': '0.2.0'}, {'version': '../0.2.0-beta.1'}, {'version': '0.2.0-beta.0'},
                        {'version': '0.2.0-beta.01'}, {'version': '0.2.0-beta.1;exit'}, {'prerelease': False},
                        {'targets': ['26.2']}, {'schema': True}, {'extra': 1}]:
            with patch.object(Path, 'read_text', return_value=json.dumps({**data, **changes})):
                with self.assertRaises(ValueError): beta.config()
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            (folder/'a').write_bytes(b'asset')
            beta.exact(folder, {'a'})
            self.assertEqual(beta.checksum_text(folder, {'a'}), beta.digest(folder/'a')+'  a\n')
            with self.assertRaises(ValueError): beta.exact(folder, {'a', 'b'})
            (folder/'b').write_bytes(b'foreign')
            with self.assertRaises(ValueError): beta.exact(folder, {'a'})
            (folder/'b').unlink()
            (folder/'a').write_bytes(b'')
            with self.assertRaises(ValueError): beta.exact(folder, {'a'})
            (folder/'a').unlink()
            try: (folder/'a').symlink_to(folder/'missing')
            except OSError: return  # Windows without Developer Mode cannot create symlinks.
            with self.assertRaises(ValueError): beta.exact(folder, {'a'})

    def test_releases_and_tags_are_never_treated_as_absent_on_api_failure(self):
        version = beta.config()['version']
        with patch.object(beta, 'release_catalog', return_value=[]), patch.object(beta, 'api', return_value=[]):
            beta.absent(version)
        with patch.object(beta, 'release_catalog', return_value=[{'tag_name': beta.tags(version)[0]}]), patch.object(beta, 'api', return_value=[]):
            with self.assertRaises(ValueError): beta.absent(version)
        with patch.object(beta, 'release_catalog', return_value=[]), patch.object(beta, 'api', return_value=[{'ref': 'refs/tags/'+beta.tags(version)[0]}]):
            with self.assertRaises(ValueError): beta.absent(version)
        with patch.object(beta, 'release_catalog', side_effect=RuntimeError('HTTP403')):
            with self.assertRaises(RuntimeError): beta.absent(version)

    def test_remote_verification_requires_exact_local_bytes_not_just_digest_shape(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            (folder/'asset.jar').write_bytes(b'tested')
            sha, tag = 'a'*40, 'client-v0.2.0-beta.1.mc26.2'
            asset = {'name': 'asset.jar', 'size': 6, 'state': 'uploaded', 'digest': 'sha256:'+beta.digest(folder/'asset.jar'),
                     'browser_download_url': f'https://github.com/{beta.REPO}/releases/download/{tag}/asset.jar'}
            release = {'tag_name': tag, 'target_commitish': sha, 'draft': True, 'prerelease': True, 'assets': [asset]}
            beta.validate_remote(release, tag, sha, folder, True)
            for changes in [{'size': 7}, {'digest': 'sha256:'+'b'*64}, {'state': 'new'}, {'digest': None}]:
                wrong = {**release, 'assets': [{**asset, **changes}]}
                with self.assertRaises(ValueError): beta.validate_remote(wrong, tag, sha, folder, True)
            extra = {**asset, 'name': 'extra.jar', 'browser_download_url': f'https://github.com/{beta.REPO}/releases/download/{tag}/extra.jar'}
            with self.assertRaises(ValueError): beta.validate_remote({**release, 'assets': [asset, extra]}, tag, sha, folder, True)
            for changes in [{'prerelease': False}, {'target_commitish': 'main'}, {'draft': False}]:
                with self.assertRaises(ValueError): beta.validate_remote({**release, **changes}, tag, sha, folder, True)

    def test_pipeline_gates_publication_with_all_current_commit_consumers(self):
        w = workflow('preview-release.yml')
        self.assertEqual(w['permissions'], {'contents': 'read'})
        self.assertEqual(w['on']['workflow_dispatch']['inputs']['publish']['default'], 'false')
        jobs = w['jobs']
        for name in ['client-acceptance', 'launcher-acceptance']:
            self.assertEqual(jobs[name]['with']['full'], 'true')
        publish = jobs['publish']
        self.assertEqual(set(publish['needs']), {'preflight', 'client-acceptance', 'launcher-acceptance', 'launcher-packages', 'client-packages'})
        self.assertEqual(publish['permissions'], {'contents': 'write'})
        self.assertEqual(publish['steps'][-1]['if'], "needs.preflight.outputs.publish == 'true'")
        self.assertNotIn('if', jobs['client-packages'])
        self.assertEqual(jobs['client-packages']['strategy']['matrix']['target'], ['26.2', '26.3'])
        self.assertEqual(jobs['launcher-packages']['env']['NOVA_RELEASE_CHANNEL'], 'preview')
        self.assertEqual(set(jobs['launcher-packages']['needs']), {'preflight', 'launcher-acceptance'})
        platforms = jobs['launcher-packages']['strategy']['matrix']['include']
        self.assertEqual({p['platform'] for p in platforms}, set(beta.PLATFORMS))
        self.assertEqual(next(p for p in platforms if p['platform'] == 'macos-aarch64')['os'], 'macos-15-intel')
        self.assertEqual(next(p for p in platforms if p['platform'] == 'macos-aarch64')['build_target'], 'aarch64-apple-darwin')
        self.assertIn('beta_release.py arm-package', str(jobs['launcher-packages']))
        command = '\n'.join(s.get('run', '') for s in jobs['launcher-packages']['steps'])
        self.assertIn('ci-production.py node', command)
        self.assertNotIn('--debug', command)
        self.assertIn('--locked', command)
        self.assertIn('--no-sign', command)
        self.assertIn('createUpdaterArtifacts":false', command)
        self.assertNotIn('continue-on-error', str(w))
        for name in ['client-release.yml', 'launcher-release.yml']:
            stable = workflow(name)
            self.assertEqual(stable['permissions'], {'contents': 'read'})
            self.assertIn('exit 1', str(stable))
        launcher = workflow('launcher.yml')
        self.assertEqual(launcher['on']['workflow_call']['inputs']['full']['default'], 'true')
        self.assertEqual(launcher['on']['workflow_call']['inputs']['macos_runner']['default'], 'macos-latest')
        self.assertEqual(jobs['launcher-acceptance']['with']['macos_runner'], 'macos-15-intel')
        self.assertIn("inputs.macos_runner || 'macos-latest'", launcher['jobs']['launcher']['strategy']['matrix']['os'][2])
        self.assertEqual(launcher['jobs']['impact']['steps'][1]['env']['NOVA_CI_FULL'], '${{ inputs.full }}')

    def test_publish_has_no_local_execution_or_stable_latest_path(self):
        with patch.dict(os.environ, {'GITHUB_ACTIONS': 'false'}):
            with self.assertRaises(ValueError): beta.publish('0.2.0-beta.1', 'a'*40)
        source = (ROOT/'.github/scripts/beta_release.py').read_text()
        self.assertIn("'--draft', '--prerelease'", source)
        self.assertIn("'--latest=false'", source)
        self.assertNotIn('--clobber', source)
        self.assertNotIn('release delete', source)
        self.assertLess(source.index('validate_remote(release, tag, sha, folder, True)'), source.index("'--draft=false'"))

    def test_documentation_navigation_does_not_rewrite_pinned_donors(self):
        import subprocess
        names = subprocess.check_output(['git', 'ls-files', '*.md'], cwd=ROOT, text=True).splitlines()
        for name in names:
            if name.startswith('upstream/') or name in {'BETA-RELEASE.md', 'BETA-CHANGELOG.md', 'BETA-REVIEW.md'}: continue
            text = (ROOT/name).read_text()
            self.assertTrue(text.startswith('> **Current beta guidance:**'), name)
            self.assertIn('BETA-RELEASE.md)', text.split('\n\n')[0], name)
        guide = (ROOT/'BETA-RELEASE.md').read_text()
        self.assertIn('Verified publication and downloads', guide)
        self.assertIn('52803497820', guide)
        self.assertIn('a8e2e30a3300fbe493f9bfacdf60959e1a0e920b', guide)
        for tag in beta.tags(beta.config()['version']):
            self.assertIn('/releases/tag/'+tag, guide)

    def test_all_workflow_dependencies_and_declared_outputs_exist(self):
        for filename in ['preview-release.yml', 'launcher.yml', 'build.yml']:
            jobs = workflow(filename)['jobs']
            for name, job in jobs.items():
                needs = job.get('needs', [])
                if isinstance(needs, str): needs = [needs]
                for dep in needs: self.assertIn(dep, jobs, (filename, name))
                import re
                for dep, output in re.findall(r'needs\.([\w-]+)\.outputs\.([\w-]+)', str(job)):
                    self.assertIn(dep, needs)
                    self.assertIn(output, jobs[dep]['outputs'])

    def test_native_package_architecture_is_never_guessed(self):
        for system, arch, expected in [('Linux', 'x86_64', 'linux-x86_64'), ('Windows', 'AMD64', 'windows-x86_64'),
                                       ('Darwin', 'arm64', 'macos-aarch64'), ('Darwin', 'x86_64', 'macos-x86_64')]:
            with patch.object(beta.platform, 'system', return_value=system), patch.object(beta.platform, 'machine', return_value=arch):
                beta.platform_check(expected)
                with self.assertRaises(ValueError): beta.platform_check('wrong-platform')

    def test_real_descriptor_validator_rejects_cross_target_and_byte_report_tampering(self):
        import hashlib
        import zipfile
        # Reuse net-free metadata fixtures only; these are deliberately NOT bytecode/installer acceptance.
        fixtures = beta.load('launcher/tools/tests/test_release.py', 'beta_descriptor_fixtures')
        builder = fixtures.release
        version = beta.config()['version']
        for target in ['26.2', '26.3']:
            parent = json.dumps({'id': target, 'mainClass': 'net.minecraft.client.main.Main'}).encode()
            loader = builder.TARGETS[target][0]
            def fetch(url, **kwargs):
                if '/fabric-api/' in url: return b'fixture-api'
                if url.endswith('/profile/json'):
                    return json.dumps({'id': f'fabric-loader-{loader}-{target}', 'inheritsFrom': target,
                                       'mainClass': 'net.fabricmc.loader.impl.launch.knot.KnotClient', 'libraries': []}).encode()
                if url.endswith('version_manifest_v2.json'):
                    return json.dumps({'versions': [{'id': target, 'url': 'https://piston-meta.mojang.com/fixture.json', 'sha1': hashlib.sha1(parent).hexdigest()}]}).encode()
                if url == 'https://piston-meta.mojang.com/fixture.json': return parent
                return fixtures.java_reply(url)
            with tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                source, folder = root/'client.jar', root/'release'
                with zipfile.ZipFile(source, 'w') as jar:
                    config = json.loads((ROOT/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
                    jar.writestr('nova-client.mixins.json', json.dumps(config))
                    jar.writestr('fabric.mod.json', json.dumps({'id': 'unknown-nova', 'version': version+'+mc'+target,
                        'environment': 'client', 'license': ['AGPL-3.0-only', 'GPL-3.0-only', 'GPL-3.0-or-later', 'MIT'],
                        'depends': {'minecraft': '='+target, 'fabric-api': '='+builder.TARGETS[target][1]}, 'entrypoints': {'client': ['dev.unknownnova.fabric.NovaClient']},
                        'mixins': ['nova-client.mixins.json'], 'custom': {'novaFoundation': 1, 'novaTarget': target, 'portedModules': 54}}))
                    for name in builder.client_verifier().REQUIRED_FILES: jar.writestr(name, b'fixture-not-bytecode')
                with patch.object(builder, 'get', side_effect=fetch):
                    builder.build(source, folder, version+'.mc'+target, 42, target)
                beta.verify_client(folder, target, version)
                original = (folder/'unknown-nova-release.json').read_bytes()
                manifest = json.loads(original)
                variants = [{**manifest, 'schema': 1}, {**manifest, 'minecraft': 'wrong'},
                            {**manifest, 'version': version}, {**manifest, 'sequence': True},
                            {**manifest, 'files': manifest['files']+manifest['files'][:1]}]
                for bad in variants:
                    (folder/'unknown-nova-release.json').write_text(json.dumps(bad))
                    with self.assertRaises(ValueError): beta.verify_client(folder, target, version)
                (folder/'unknown-nova-release.json').write_bytes(original)
                api = folder/'fabric-api.jar'
                api.write_bytes(api.read_bytes()+b'tamper')
                with self.assertRaises(ValueError): beta.verify_client(folder, target, version)

    def test_commit_binding_rejects_changed_or_mismatched_source(self):
        with patch.object(beta.subprocess, 'check_output', side_effect=['a'*40+'\n', '']), patch.dict(os.environ, {'GITHUB_SHA': 'b'*40}):
            with self.assertRaises(ValueError): beta.commit()
        with patch.object(beta.subprocess, 'check_output', side_effect=['a'*40+'\n', ' M source.java']), patch.dict(os.environ, {'GITHUB_SHA': 'a'*40}):
            with self.assertRaises(ValueError): beta.commit()

    def test_bounded_explicit_release_pagination_supports_older_gh_clients(self):
        page = [{'tag_name': 'old-'+str(i)} for i in range(100)]
        with patch.object(beta, 'api', side_effect=[page, [{'tag_name': 'last'}]]) as call:
            self.assertEqual(len(beta.release_catalog()), 101)
            self.assertTrue(call.call_args_list[-1].args[0].endswith('page=2'))
        with patch.object(beta, 'api', return_value=page):
            with self.assertRaises(ValueError): beta.release_catalog()
        with patch.object(beta, 'api', return_value={'message': 'denied'}):
            with self.assertRaises(ValueError): beta.release_catalog()

    def test_push_publication_requires_exact_committed_request_and_fixed_branch(self):
        version = beta.config()['version']
        request = json.loads((ROOT/'.github/beta-release-request.json').read_text())
        environment = {'GITHUB_EVENT_NAME': 'push', 'GITHUB_REF': 'refs/heads/arena/3456389a-unknown-nova'}
        with patch.dict(os.environ, environment):
            self.assertTrue(beta.publication_authorized(version))
            for change in [{'publish': False}, {'publish': 1}, {'schema': True}, {'version': '0.2.0'},
                           {'branch': 'main'}, {'request_id': ''}, {'extra': 'not allowed'}]:
                with patch.object(Path, 'read_text', return_value=json.dumps({**request, **change})):
                    with self.assertRaises(ValueError): beta.publication_authorized(version)
        for event, ref in [('pull_request', environment['GITHUB_REF']), ('push', 'refs/heads/main'), ('push', 'refs/tags/beta')]:
            with patch.dict(os.environ, {'GITHUB_EVENT_NAME': event, 'GITHUB_REF': ref}):
                with self.assertRaises(ValueError): beta.publication_authorized(version)
        with patch.dict(os.environ, {'GITHUB_EVENT_NAME': 'workflow_dispatch', 'NOVA_BETA_PUBLISH': 'false'}):
            self.assertFalse(beta.publication_authorized(version))
        with patch.dict(os.environ, {'GITHUB_EVENT_NAME': 'workflow_dispatch', 'NOVA_BETA_PUBLISH': 'true'}):
            self.assertTrue(beta.publication_authorized(version))
        w = workflow('preview-release.yml')
        self.assertEqual(w['on']['push'], {'branches': ['arena/3456389a-unknown-nova'], 'paths': ['.github/beta-release-request.json']})

    def test_arm64_cross_build_is_explicit_and_macho_must_be_arm64_executable(self):
        import struct
        with patch.object(beta.platform, 'system', return_value='Darwin'), patch.object(beta.platform, 'machine', return_value='x86_64'):
            beta.platform_check('macos-aarch64', 'aarch64-apple-darwin')
            for wrong in [None, 'x86_64-apple-darwin', 'aarch64-linux-gnu']:
                with self.assertRaises(ValueError): beta.platform_check('macos-aarch64', wrong)
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/'app'
            header = b'\xcf\xfa\xed\xfe'+struct.pack('<IIIIIII', 0x0100000c, 0, 2, 0, 0, 0, 0)
            path.write_bytes(header+b'fixture-not-real-bytecode')
            self.assertEqual(beta.arm64_executable(path), beta.digest(path))
            for bad in [b'not macho', b'\xca\xfe\xba\xbe'+header[4:], header[:4]+struct.pack('<I', 0x01000007)+header[8:], header[:12]+struct.pack('<I', 6)+header[16:]]:
                path.write_bytes(bad)
                with self.assertRaises(ValueError): beta.arm64_executable(path)

    def test_actual_staged_dmg_is_readonly_checked_and_detached_even_on_mismatch(self):
        import struct
        import shutil
        data = b'\xcf\xfa\xed\xfe'+struct.pack('<IIIIIII', 0x0100000c, 0, 2, 0, 0, 0, 0)+b'fixture-not-real-bytecode'
        for mismatch in [False, True]:
            with tempfile.TemporaryDirectory() as tmp:
                root = Path(tmp)
                binary = root/'launcher/target/aarch64-apple-darwin/release/unknown-nova-launcher'
                binary.parent.mkdir(parents=True)
                binary.write_bytes(data)
                folder = root/'beta-launcher'; folder.mkdir(); (folder/'arm.dmg').write_bytes(b'fixture-not-real-dmg')
                def command(args, **kwargs):
                    if args[1] == 'attach':
                        self.assertIn('-readonly', args)
                        self.assertEqual(kwargs.get('input'), 'Y\n')
                        self.assertIs(kwargs.get('text'), True)
                        self.assertEqual(kwargs.get('timeout'), 120)
                        mount = Path(args[args.index('-mountpoint')+1])
                        copied = mount/'Nova.app/Contents/MacOS/unknown-nova-launcher'
                        copied.parent.mkdir(parents=True)
                        copied.write_bytes(data+(b'mismatch' if mismatch else b''))
                with patch.object(beta, 'ROOT', root), patch.object(beta, 'platform_check'), patch.object(beta, 'installer_names', return_value={'arm.dmg'}), patch.object(beta.subprocess, 'run', side_effect=command) as run:
                    if mismatch:
                        with self.assertRaises(ValueError): beta.verify_arm_package('0.2.0-beta.1', 'a'*40)
                        self.assertFalse((folder/'ARM64-VERIFICATION.json').exists())
                    else:
                        beta.verify_arm_package('0.2.0-beta.1', 'a'*40)
                        beta.verify_arm_proof(folder, '0.2.0-beta.1', 'a'*40)
                        with self.assertRaises(ValueError): beta.verify_arm_proof(folder, '0.2.0-beta.1', 'b'*40)
                        (folder/'arm.dmg').write_bytes(b'changed')
                        with self.assertRaises(ValueError): beta.verify_arm_proof(folder, '0.2.0-beta.1', 'a'*40)
                    self.assertEqual(run.call_args_list[-1].args[0][1], 'detach')

    def test_targeted_arm_diagnostic_can_build_but_never_publish_a_release(self):
        w = workflow('beta-build-diagnostic.yml')
        self.assertEqual(w['permissions'], {'contents': 'read'})
        source = (ROOT/'.github/workflows/beta-build-diagnostic.yml').read_text()
        self.assertIn('--target aarch64-apple-darwin', source)
        self.assertIn('ci-production.py node', source)
        self.assertIn('ci-run.py python3 .github/scripts/beta_release.py arm-package', source)
        self.assertIn('if: always()', source)
        self.assertIn('NOT-A-RELEASE', source)
        self.assertEqual(w['jobs']['inspect-arm-package']['env']['BETA_BUILD_TARGET'], 'aarch64-apple-darwin')
        self.assertNotIn('gh release', source)
        self.assertNotIn('beta_release.py publish', source)
        self.assertNotIn('contents: write', source)
        commands = [s.get('run', '') for s in w['jobs']['inspect-arm-package']['steps']]
        platform_index = next(i for i, c in enumerate(commands) if c.endswith('beta_release.py platform'))
        npm_index = next(i for i, c in enumerate(commands) if 'npm ci' in c)
        build_index = next(i for i, c in enumerate(commands) if 'tauri.js build' in c)
        source_index = next(i for i, c in enumerate(commands) if c.endswith('beta_release.py source-check'))
        stage_index = next(i for i, c in enumerate(commands) if 'stage-preview.py' in c)
        self.assertLess(platform_index, npm_index)
        self.assertLess(npm_index, build_index)
        self.assertLess(build_index, source_index)
        self.assertLess(source_index, stage_index)

    def test_only_unused_yarn_export_can_be_restored_never_actual_build_inputs(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp); path = root/'launcher/ui/yarn.lock'; path.parent.mkdir(parents=True)
            path.write_bytes(b'platform-generated export')
            with patch.object(beta, 'ROOT', root), patch.object(beta.subprocess, 'check_output', side_effect=[b'launcher/ui/yarn.lock\0', b'original compatibility mirror']):
                beta.restore_unused_yarn_mirror()
                self.assertEqual(path.read_bytes(), b'original compatibility mirror')
            for names in [b'launcher/ui/package-lock.json\0', b'launcher/Cargo.lock\0',
                          b'launcher/ui/yarn.lock\0launcher/crates/launcher/src/main.rs\0']:
                path.write_bytes(b'do not touch')
                with patch.object(beta, 'ROOT', root), patch.object(beta.subprocess, 'check_output', side_effect=[names, ' M unexpected tracked change']):
                    with self.assertRaises(ValueError): beta.restore_unused_yarn_mirror()
                    self.assertEqual(path.read_bytes(), b'do not touch')
            with patch.object(beta.subprocess, 'check_output', return_value=b''):
                beta.restore_unused_yarn_mirror()
        job = workflow('preview-release.yml')['jobs']['launcher-packages']
        commands = [s.get('run','') for s in job['steps']]
        source_index = next(i for i,c in enumerate(commands) if c.endswith('beta_release.py source-check'))
        stage_index = next(i for i,c in enumerate(commands) if 'stage-preview.py' in c)
        self.assertLess(source_index, stage_index)

    def test_compatibility_restore_obeys_checkout_crlf_filters_without_weakening_guard(self):
        import subprocess
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            def git(*args):
                return subprocess.check_output(['git', *args], cwd=root, stderr=subprocess.PIPE)
            git('init', '-q'); git('config', 'user.name', 'Fixture'); git('config', 'user.email', 'fixture@example.invalid')
            git('config', 'core.autocrlf', 'true')
            path = root/'launcher/ui/yarn.lock'; path.parent.mkdir(parents=True)
            path.write_bytes(b'original compatibility export\r\n')
            git('add', '.'); git('commit', '-qm', 'test fixture')
            path.write_bytes(b'platform-generated export\r\n')
            self.assertTrue(git('status', '--porcelain'))
            with patch.object(beta, 'ROOT', root):
                beta.restore_unused_yarn_mirror()
            self.assertEqual(path.read_bytes(), b'original compatibility export\r\n')
            self.assertEqual(git('status', '--porcelain'), b'')
            self.assertEqual(git('diff', 'HEAD'), b'')

    def test_complete_beta_assembly_offline_and_final_bytes_cannot_be_changed(self):
        import hashlib
        import io
        import shutil
        import subprocess
        import tarfile
        import zipfile
        fixtures = beta.load('launcher/tools/tests/test_release.py', 'beta_assembly_fixtures')
        builder = fixtures.release
        data = beta.config(); version = data['version']
        def real_tool(path, name):
            spec = importlib.util.spec_from_file_location(name, ROOT/path)
            module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
            return module
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name in ['beta-release.json', 'BETA-RELEASE.md', 'BETA-CHANGELOG.md', 'launcher/LICENSE', 'unknown-nova/LICENSE', 'unknown-nova/NOTICE_clients']:
                path = root/name; path.parent.mkdir(parents=True, exist_ok=True); shutil.copyfile(ROOT/name, path)
            def git(*args):
                return subprocess.check_output(['git', *args], cwd=root, stderr=subprocess.PIPE)
            git('init','-q'); git('config','user.name','Fixture'); git('config','user.email','fixture@example.invalid')
            git('add','.'); git('commit','-qm','offline assembly fixture')
            sha = git('rev-parse','HEAD').decode().strip()
            incoming = root/'beta-input'; incoming.mkdir()
            for target in data['targets']:
                parent = json.dumps({'id': target, 'mainClass': 'net.minecraft.client.main.Main'}).encode()
                loader = builder.TARGETS[target][0]
                def fetch(url, **kwargs):
                    if '/fabric-api/' in url: return b'fixture-not-fabric-api'
                    if url.endswith('/profile/json'):
                        return json.dumps({'id': f'fabric-loader-{loader}-{target}', 'inheritsFrom': target,
                                           'mainClass': 'net.fabricmc.loader.impl.launch.knot.KnotClient', 'libraries': []}).encode()
                    if url.endswith('version_manifest_v2.json'):
                        return json.dumps({'versions': [{'id': target, 'url': 'https://piston-meta.mojang.com/fixture.json', 'sha1': hashlib.sha1(parent).hexdigest()}]}).encode()
                    if url == 'https://piston-meta.mojang.com/fixture.json': return parent
                    return fixtures.java_reply(url)
                raw = io.BytesIO()
                with zipfile.ZipFile(raw, 'w') as jar: fixtures.write_client(jar, target)
                client = root/('client-'+target+'.jar')
                with zipfile.ZipFile(raw) as source, zipfile.ZipFile(client, 'w') as out:
                    for name in source.namelist():
                        content = source.read(name)
                        if name == 'fabric.mod.json':
                            metadata = json.loads(content); metadata['version'] = version+'+mc'+target; content = json.dumps(metadata).encode()
                        out.writestr(name, content)
                folder = incoming/('beta-client-'+target)
                with patch.object(builder, 'get', side_effect=fetch): builder.build(client, folder, version+'.mc'+target, 42, target)
                (folder/'BETA-COMMIT.txt').write_text(sha+'\n')
            for platform in beta.PLATFORMS:
                folder = incoming/('beta-launcher-'+platform); folder.mkdir()
                names = beta.installer_names(version, platform)
                for name in names: (folder/name).write_bytes(b'fixture-not-a-real-installer-'+platform.encode())
                (folder/f'SHA256SUMS-{platform}.txt').write_text(beta.checksum_text(folder, names))
                (folder/'BETA-COMMIT.txt').write_text(sha+'\n')
                if platform == 'macos-aarch64':
                    proof = {'schema': 1, 'source_commit': sha, 'kind': 'cross-built-on-intel-macos',
                             'target': 'aarch64-apple-darwin', 'executable_sha256': 'c'*64,
                             'dmg_sha256': beta.digest(folder/next(iter(names))), 'dmg_executable_matches': True}
                    (folder/'ARM64-VERIFICATION.json').write_text(json.dumps(proof))
            with patch.object(beta, 'ROOT', root), patch.object(beta, 'load', side_effect=real_tool):
                beta.assemble(version, sha)
                beta.verify_output(version, sha)
                self.assertEqual({p.name for p in (root/'beta-output').iterdir()}, set(beta.tags(version)))
                for tag in beta.tags(version):
                    folder = root/'beta-output'/tag
                    with tarfile.open(folder/'unknown-nova-source.tar.gz') as archive:
                        self.assertIn('unknown-nova/beta-release.json', archive.getnames())
                    self.assertEqual((folder/'BETA-COMMIT.txt').read_text(), sha+'\n')
                launcher = root/'beta-output'/beta.tags(version)[-1]
                self.assertTrue((launcher/'ARM64-VERIFICATION.json').is_file())
                path = launcher/next(iter(beta.installer_names(version, 'macos-aarch64')))
                path.write_bytes(b'tampered fixture')
                with self.assertRaises(ValueError): beta.verify_output(version, sha)
                shutil.rmtree(root/'beta-output')
                (incoming/'unapproved-artifact').mkdir()
                with self.assertRaises(ValueError): beta.assemble(version, sha)
                self.assertFalse((root/'beta-output').exists())
