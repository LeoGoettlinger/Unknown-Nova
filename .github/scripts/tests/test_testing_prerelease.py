"""Testing-only publisher contracts. Fixtures are not actual release/runtime evidence."""
import base64
import copy
import hashlib
import importlib.util
import json
import io
import tarfile
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import yaml

ROOT = Path(__file__).resolve().parents[3]
spec = importlib.util.spec_from_file_location('testing_pub', ROOT/'.github/scripts/testing_prerelease.py')
pub = importlib.util.module_from_spec(spec)
spec.loader.exec_module(pub)


class TestingPublicationContracts(unittest.TestCase):
    def test_authorization_is_testing_only_and_exact_old_sources_not_1_0_relabel(self):
        request = pub.request()
        self.assertTrue(request['publish'])
        self.assertFalse(request['stable_1_0_accepted'])
        self.assertFalse(request['latest'])
        self.assertFalse(request['overwrite_existing'])
        self.assertEqual(request['launcher']['version'], '0.3.0-beta.1')
        self.assertNotIn('appimage', request['launcher']['formats'])
        self.assertEqual(request['mods']['targets'], ['26.2', '26.3'])

    def test_request_refuses_promotion_overwrite_wrong_source_formats_and_branch(self):
        original = pub.request()
        changes = [('latest', True), ('prerelease', False), ('stable_1_0_accepted', True), ('overwrite_existing', True),
                   ('authorized', False), ('publish', False), ('branch', 'main'), ('scope', 'stable')]
        for key, value in changes:
            altered = copy.deepcopy(original)
            altered[key] = value
            with self.subTest(key=key), patch.object(pub.json, 'loads', return_value=altered):
                with self.assertRaises(ValueError):
                    pub.request()
        for key, value in [('source', '0'*40), ('run', 1), ('version', '1.0.0'), ('formats', ['deb', 'nsis', 'dmg', 'appimage'])]:
            altered = copy.deepcopy(original)
            altered['launcher'][key] = value
            with self.subTest(key=key), patch.object(pub.json, 'loads', return_value=altered):
                with self.assertRaises(ValueError):
                    pub.request()

    def test_context_refuses_foreign_repo_branch_or_event_before_network(self):
        for env in [{}, {'GITHUB_REPOSITORY': pub.REPO, 'GITHUB_REF': 'refs/heads/main'},
                    {'GITHUB_REPOSITORY': pub.REPO, 'GITHUB_REF': 'refs/heads/'+pub.BRANCH, 'GITHUB_EVENT_NAME': 'pull_request'}]:
            with patch.dict(pub.os.environ, env, clear=True), patch.object(pub, 'api', side_effect=AssertionError('network')):
                with self.assertRaises(ValueError):
                    pub.context()

    def test_source_references_and_tracked_build_inputs_exist_without_needing_deep_test_checkout(self):
        for source, paths in [(pub.LAUNCHER_SOURCE, ['launcher/Cargo.lock', 'launcher/ui/package-lock.json', 'launcher/ui/src/font/OFL.txt']),
                              (pub.MOD_SOURCE, ['unknown-nova/tools/prepare-port-sources.py', 'unknown-nova/ports/vendor/mcef-26.3/LICENSE'])]:
            self.assertRegex(source, r'^[0-9a-f]{40}$')
            for path in paths:
                self.assertEqual(len(pub.git('rev-parse', 'HEAD:'+path)), 40)
        # Actual original-tree equality/archive creation belongs to context()/prepare
        # with fetch-depth=0, not generic shallow-checkout unit-test consumers.

    def test_integrity_accepts_exact_source_and_rejects_changed_ambiguous_invalid_values(self):
        content = b'package source fixture'
        for algorithm in ['sha512', 'sha256', 'sha1']:
            sri = algorithm+'-'+base64.b64encode(hashlib.new(algorithm, content).digest()).decode()
            pub.check_sri(content, sri)
            with self.assertRaises(ValueError):
                pub.check_sri(content+b'x', sri)
        for sri in ['md5-YWJj', 'sha512-!!!!', 'sha512-YWJj sha256-YWJj', None]:
            with self.subTest(sri=sri), self.assertRaises(ValueError):
                pub.check_sri(content, sri)

    def test_npm_metadata_accepts_standard_and_types_roots_without_extraction(self):
        for root in ['package', 'estree']:
            stream = io.BytesIO()
            with tarfile.open(fileobj=stream, mode='w:gz') as tar:
                content = b'{"name":"fixture","version":"1.0.0","license":"MIT"}'
                member = tarfile.TarInfo(root+'/package.json')
                member.size = len(content)
                tar.addfile(member, io.BytesIO(content))
            self.assertEqual(pub.npm_metadata(stream.getvalue())['name'], 'fixture')

    def test_npm_metadata_refuses_ambiguous_parent_root_and_link_metadata(self):
        for names, linked in [(['a/package.json', 'b/package.json'], False), (['../package.json'], False),
                              (['/package.json'], False), (['a/package.json'], True)]:
            stream = io.BytesIO()
            with tarfile.open(fileobj=stream, mode='w:gz') as tar:
                for name in names:
                    member = tarfile.TarInfo(name)
                    content = b'{}'
                    member.size = len(content)
                    if linked:
                        member.type = tarfile.SYMTYPE
                        member.linkname = '/etc/passwd'
                    tar.addfile(member, io.BytesIO(content))
            with self.subTest(names=names, linked=linked), self.assertRaises(ValueError):
                pub.npm_metadata(stream.getvalue())

    def test_source_fetch_rejects_unreviewed_schemes_hosts_before_network(self):
        for url in ['http://registry.npmjs.org/a', 'https://evil.invalid/a', 'file:///etc/passwd', 'https://registry.npmjs.org.evil.invalid/a']:
            with self.subTest(url=url), patch.object(pub.urllib.request, 'urlopen', side_effect=AssertionError('network')):
                with self.assertRaises(ValueError):
                    pub.fetch(url)

    def test_fresh_output_refuses_existing_directory_file_and_symlink(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            pub.fresh(root/'fresh')
            (root/'file').write_text('preserve')
            (root/'link').symlink_to(root/'absent')
            for path in [root/'fresh', root/'file', root/'link']:
                with self.subTest(path=path), self.assertRaises(ValueError):
                    pub.fresh(path)
            self.assertEqual((root/'file').read_text(), 'preserve')

    def test_resequence_changes_only_unpublished_sequence_and_matching_build_digest(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            manifest = {'schema': 2, 'sequence': 94, 'minecraft': '26.3', 'version': 'fixture', 'files': [{'name': 'unknown-nova.jar', 'sha256': 'unchanged'}]}
            (root/'unknown-nova-release.json').write_text(json.dumps(manifest)+'\n')
            original_bytes = (root/'unknown-nova-release.json').read_bytes()
            report = {'schema': 1, 'manifest_sha256': pub.digest(root/'unknown-nova-release.json'), 'client_sha256': 'unchanged'}
            (root/'release-build.json').write_text(json.dumps(report)+'\n')
            pub.resequence(root, 53176242405)
            changed = json.loads((root/'unknown-nova-release.json').read_text())
            self.assertEqual(changed, dict(manifest, sequence=53176242405))
            self.assertEqual((root/'ORIGINAL-CANDIDATE-MANIFEST.json').read_bytes(), original_bytes)
            self.assertEqual(json.loads((root/'ORIGINAL-CANDIDATE-RELEASE-BUILD.json').read_text()), report)
            self.assertEqual(json.loads((root/'release-build.json').read_text()), dict(report, manifest_sha256=pub.digest(root/'unknown-nova-release.json')))

    def test_resequence_refuses_nonincreasing_boolean_small_or_nonmatching_inputs(self):
        for sequence, schema, valid_digest in [(94, 2, True), (True, 2, True), (1, 2, True), (2**64, 2, True),
                                                (53176242405, 1, True), (53176242405, 2, False)]:
            with tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                manifest = {'schema': schema, 'sequence': 94}
                (root/'unknown-nova-release.json').write_text(json.dumps(manifest)+'\n')
                report = {'manifest_sha256': pub.digest(root/'unknown-nova-release.json') if valid_digest else 'changed'}
                (root/'release-build.json').write_text(json.dumps(report))
                with self.subTest(sequence=sequence, schema=schema, valid_digest=valid_digest), self.assertRaises(ValueError):
                    pub.resequence(root, sequence)
                self.assertFalse((root/'ORIGINAL-CANDIDATE-MANIFEST.json').exists())
                self.assertEqual(json.loads((root/'unknown-nova-release.json').read_text()), manifest)

    def test_checksums_bind_every_asset_and_refuse_links_directories_and_unsafe_names(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root/'asset.jar').write_bytes(b'first')
            first = pub.checksums(root)
            (root/'SHA256SUMS.txt').write_text(first)
            self.assertEqual(pub.checksums(root), first)
            (root/'asset.jar').write_bytes(b'changed')
            self.assertNotEqual(pub.checksums(root), first)
            (root/'link').symlink_to(root/'asset.jar')
            with self.assertRaises(ValueError):
                pub.checksums(root)
            (root/'link').unlink()
            (root/'bad name').write_text('x')
            with self.assertRaises(ValueError):
                pub.checksums(root)
            (root/'bad name').unlink()
            (root/'directory').mkdir()
            with self.assertRaises(ValueError):
                pub.checksums(root)

    def test_verify_staged_rejects_changed_bytes_before_any_source_network(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root/'SHA256SUMS.txt').write_text('not correct')
            with patch.object(pub, 'request', side_effect=AssertionError('request should not be reached')):
                with self.assertRaisesRegex(ValueError, 'bytes/inventory changed'):
                    pub.verify_staged(root)

    def test_remote_verification_refuses_channel_source_and_inventory_before_download(self):
        with tempfile.TemporaryDirectory() as temp:
            folder = Path(temp)
            (folder/'test.txt').write_bytes(b'fixture')
            report = {'tag': 'launcher-v0.3.0-beta.1', 'source': pub.LAUNCHER_SOURCE}
            release = {'tag_name': report['tag'], 'target_commitish': report['source'], 'draft': True,
                       'prerelease': True, 'assets': [{'name': 'test.txt', 'id': 42, 'size': 7}]}
            variants = [dict(release, draft=False), dict(release, prerelease=False), dict(release, target_commitish='main'),
                        dict(release, tag_name='launcher-v1.0.0'), dict(release, assets=[]),
                        dict(release, assets=release['assets']*2)]
            for altered in variants:
                with self.subTest(altered=altered), patch.object(pub.subprocess, 'run', side_effect=AssertionError('must not download')):
                    with self.assertRaises(ValueError):
                        pub.verify_remote(altered, folder, report, True)

    def test_remote_hash_mismatch_fails_even_with_matching_github_digest(self):
        with tempfile.TemporaryDirectory() as temp:
            folder = Path(temp)
            (folder/'test.txt').write_bytes(b'fixture')
            report = {'tag': 'launcher-v0.3.0-beta.1', 'source': pub.LAUNCHER_SOURCE}
            release = {'tag_name': report['tag'], 'target_commitish': report['source'], 'draft': True, 'prerelease': True,
                       'assets': [{'name': 'test.txt', 'id': 42, 'size': 7, 'digest': 'sha256:'+pub.digest(folder/'test.txt'), 'browser_download_url': 'https://github.com/'+pub.REPO+'/releases/download/'+report['tag']+'/test.txt'}]}
            def changed_download(*args, **kwargs):
                kwargs['stdout'].write(b'changed')
            with patch.object(pub.subprocess, 'run', side_effect=changed_download):
                with self.assertRaisesRegex(ValueError, 'remote asset hash differs'):
                    pub.verify_remote(release, folder, report, True)

    def test_remote_success_actually_rehashes_downloaded_bytes(self):
        with tempfile.TemporaryDirectory() as temp:
            folder = Path(temp)
            (folder/'test.txt').write_bytes(b'fixture')
            report = {'tag': 'launcher-v0.3.0-beta.1', 'source': pub.LAUNCHER_SOURCE}
            release = {'tag_name': report['tag'], 'target_commitish': report['source'], 'draft': False, 'prerelease': True,
                       'assets': [{'name': 'test.txt', 'id': 42, 'size': 7, 'digest': 'sha256:'+pub.digest(folder/'test.txt'), 'browser_download_url': 'https://github.com/'+pub.REPO+'/releases/download/'+report['tag']+'/test.txt'}]}
            def exact_download(*args, **kwargs):
                kwargs['stdout'].write(b'fixture')
            with patch.object(pub.subprocess, 'run', side_effect=exact_download) as run:
                pub.verify_remote(release, folder, report, False)
                self.assertEqual(run.call_count, 1)
                self.assertIn('Accept: application/octet-stream', run.call_args.args[0])

    def test_notes_are_explicit_about_unpassed_gates_and_no_security_bypasses(self):
        request = pub.request()
        for is_launcher in [True, False]:
            spec = request['launcher'] if is_launcher else {'version': 'candidate', 'target': '26.3', **request['mods']}
            text = pub.notes(spec, request, is_launcher)
            self.assertIn('NOT stable 1.0', text)
            self.assertIn('unsigned', text)
            self.assertIn('Do not disable', text if is_launcher else pub.notes(request['launcher'], request, True))
            self.assertIn('real', text)
            self.assertIn('not', text)
            self.assertIn(spec['source'], text)
        self.assertIn('--experimental', pub.notes({'version': 'candidate', 'target': '26.3', **request['mods']}, request, False))

    def test_workflow_read_only_preparation_and_gated_write_only_publisher(self):
        workflow = yaml.load((ROOT/'.github/workflows/testing-prerelease.yml').read_text(), Loader=yaml.BaseLoader)
        self.assertEqual(workflow['permissions']['contents'], 'read')
        self.assertEqual(workflow['concurrency']['cancel-in-progress'], 'false')
        jobs = workflow['jobs']
        self.assertEqual(jobs['prepare']['needs'], 'regressions')
        self.assertEqual(set(jobs['publish']['needs']), {'regressions', 'prepare'})
        self.assertEqual(jobs['publish']['permissions']['contents'], 'write')
        self.assertNotIn('continue-on-error', str(workflow))
        commands = '\n'.join(step.get('run', '') for step in jobs['prepare']['steps'])
        self.assertIn('53169855877', commands)
        self.assertIn('53152201458', commands)
        self.assertNotIn(' latest ', commands)
        self.assertNotIn('publish --output', commands)

    def test_publication_orders_all_verified_drafts_before_launcher_first_edit(self):
        text = (ROOT/'.github/scripts/testing_prerelease.py').read_text()
        publish = text.split('def publish(output, recover=False, drafts_only=False):', 1)[1].split('def main():', 1)[0]
        self.assertIn("not p.name.startswith('launcher-')", publish)
        self.assertLess(publish.index('verify_remote(release, folder, report, True)'), publish.index("'--draft=false'"))
        self.assertIn('verify_remote(public, folder, report, False)', publish)
        self.assertIn('Tag already exists; no overwrite', publish)
        self.assertNotIn('--clobber', publish)
        self.assertNotIn("'delete'", publish)

    def test_prior_catalog_sequence_uses_byte_verified_public_descriptors_only(self):
        payloads = {1: b'{"schema":2,"minecraft":"26.2","sequence":52803497820}',
                    2: b'{"schema":2,"minecraft":"26.3","sequence":52803497820}',
                    3: b'{"schema":1,"sequence":999999999999999}'}
        releases = []
        for asset_id, content in payloads.items():
            releases.append({'tag_name': 'client-vfixture'+str(asset_id), 'draft': False,
                             'assets': [{'id': asset_id, 'name': 'unknown-nova-release.json', 'size': len(content),
                                         'digest': 'sha256:'+hashlib.sha256(content).hexdigest()}]})
        releases += [{'tag_name': 'client-vdraft', 'draft': True, 'assets': []},
                     {'tag_name': 'launcher-vfixture', 'draft': False, 'assets': []},
                     {'tag_name': 'client-vmod-only', 'draft': False, 'assets': []}]
        def download(command, **kwargs):
            kwargs['stdout'].write(payloads[int(command[-1].rsplit('/', 1)[-1])])
        with patch.object(pub, 'api', return_value=releases), patch.object(pub.subprocess, 'run', side_effect=download):
            self.assertEqual(pub.prior_sequences(), {'26.2': 52803497820, '26.3': 52803497820})
        releases[0]['assets'][0]['digest'] = 'sha256:'+'0'*64
        with patch.object(pub, 'api', return_value=releases), patch.object(pub.subprocess, 'run', side_effect=download):
            with self.assertRaisesRegex(ValueError, 'integrity failed'):
                pub.prior_sequences()

    def test_existing_release_or_tag_is_refused_before_any_mutation(self):
        for existing_release in [True, False]:
            with tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                names = ['launcher-v0.3.0-beta.1', 'client-va', 'client-vb']
                for name in names:
                    (root/name).mkdir()
                with patch.object(pub, 'context'), \
                     patch.object(pub, 'verify_staged', side_effect=lambda p: {'tag': p.name, 'source': 'fixture'}), \
                     patch.object(pub, 'api', return_value=[{'tag_name': names[0]}] if existing_release else []), \
                     patch.object(pub.subprocess, 'check_output', return_value=b'existing tag' if not existing_release else b''), \
                     patch.object(pub.subprocess, 'run', side_effect=AssertionError('must not mutate')):
                    with self.assertRaisesRegex(ValueError, 'already exists'):
                        pub.publish(root)

    def test_failed_second_draft_check_never_publishes_any_draft(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for name in ['launcher-v0.3.0-beta.1', 'client-va', 'client-vb']:
                (root/name).mkdir()
                (root/name/'RELEASE-NOTES.md').write_text('fixture')
            verified = []
            def remote(release, folder, report, draft):
                self.assertTrue(draft)
                verified.append(folder.name)
                if len(verified) == 2:
                    raise ValueError('remote mismatch fixture')
            with patch.object(pub, 'context'), \
                 patch.object(pub, 'verify_staged', side_effect=lambda p: {'tag': p.name, 'source': 'fixture'}), \
                 patch.object(pub, 'api', return_value=[]), \
                 patch.object(pub, 'draft_by_tag', return_value={'id': 42}), \
                 patch.object(pub.subprocess, 'check_output', return_value=b''), \
                 patch.object(pub.subprocess, 'run') as commands, \
                 patch.object(pub, 'verify_remote', side_effect=remote):
                with self.assertRaisesRegex(ValueError, 'remote mismatch'):
                    pub.publish(root)
                self.assertEqual(verified[0], 'launcher-v0.3.0-beta.1')
                self.assertEqual(commands.call_count, 2)
                for call in commands.call_args_list:
                    self.assertIn('create', call.args[0])
                    self.assertIn('--draft', call.args[0])
                    self.assertIn('--latest=false', call.args[0])
                    self.assertNotIn('edit', call.args[0])

    def test_draft_lookup_uses_authenticated_list_not_missing_tag_endpoint(self):
        value = {'id': 42, 'tag_name': 'fixture', 'draft': True}
        with patch.object(pub, 'api', return_value=[value]) as api:
            self.assertEqual(pub.draft_by_tag('fixture'), value)
            self.assertEqual(api.call_args.args[0], 'releases?per_page=100')
        for values in [[], [value, value]]:
            with patch.object(pub, 'api', return_value=values), self.assertRaises(ValueError):
                pub.draft_by_tag('fixture')

    def test_recovery_authorization_is_bound_to_original_successful_preparation_and_artifact(self):
        request = json.loads((ROOT/'migration/TESTING-PRERELEASE-RECOVERY.json').read_text())
        def response(path):
            if path.startswith('actions/artifacts/'):
                return {'name': request['artifact_name'], 'digest': request['artifact_digest'], 'expired': False,
                        'workflow_run': {'id': request['staged_run'], 'head_sha': request['policy_source']}}
            if '/jobs?' in path:
                return {'jobs': [{'name': k, 'conclusion': v} for k, v in {'regressions': 'success', 'prepare': 'success', 'publish': 'failure'}.items()]}
            return {'head_sha': request['policy_source'], 'status': 'completed', 'conclusion': 'failure'}
        with patch.object(pub, 'api', side_effect=response), patch.object(pub, 'git', return_value=(ROOT/pub.REQUEST).read_text().strip()):
            self.assertEqual(pub.recovery_request(), request)
        def wrong_artifact(path):
            value = response(path)
            if path.startswith('actions/artifacts/'):
                value['digest'] = 'sha256:'+'0'*64
            return value
        with patch.object(pub, 'api', side_effect=wrong_artifact), self.assertRaisesRegex(ValueError, 'artifact provenance'):
            pub.recovery_request()

    def test_recovery_refuses_public_or_wrong_id_draft_before_any_write(self):
        recovery = json.loads((ROOT/'migration/TESTING-PRERELEASE-RECOVERY.json').read_text())
        for is_draft, asset_id in [(False, 506745459), (True, 42)]:
            with tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                for name in recovery['expected_tags']:
                    (root/name).mkdir()
                release = {'tag_name': 'launcher-v0.3.0-beta.1', 'id': asset_id, 'draft': is_draft,
                           'prerelease': True, 'target_commitish': pub.LAUNCHER_SOURCE}
                with patch.object(pub, 'context'), patch.object(pub, 'recovery_request', return_value=recovery), \
                     patch.object(pub, 'verify_staged', side_effect=lambda p, *args: {'tag': p.name, 'source': pub.LAUNCHER_SOURCE}), \
                     patch.object(pub, 'api', return_value=[release]), \
                     patch.object(pub.subprocess, 'run', side_effect=AssertionError('must not write')):
                    with self.assertRaisesRegex(ValueError, 'Recovery draft identity/state'):
                        pub.publish(root, recover=True, drafts_only=True)

    def test_recovery_workflow_reuses_only_the_explicit_immutable_original_artifact(self):
        workflow = yaml.load((ROOT/'.github/workflows/testing-prerelease-recovery.yml').read_text(), Loader=yaml.BaseLoader)
        self.assertEqual(workflow['permissions']['contents'], 'read')
        self.assertEqual(workflow['jobs']['recover']['needs'], 'regressions')
        self.assertEqual(workflow['jobs']['recover']['permissions']['contents'], 'write')
        download = next(s for s in workflow['jobs']['recover']['steps'] if s.get('uses') == 'actions/download-artifact@v4')
        self.assertEqual(download['with']['run-id'], '53176724755')
        self.assertEqual(download['with']['name'], 'source-bound-testing-publication-7cc14d8143b63666370767de4804cec617c22e17')
        self.assertNotIn('continue-on-error', str(workflow))

    def test_recovery_cannot_publish_and_no_reupload_into_nonempty_mod_draft(self):
        recovery = json.loads((ROOT/'migration/TESTING-PRERELEASE-RECOVERY.json').read_text())
        with patch.object(pub, 'context'), patch.object(pub, 'recovery_request', return_value=recovery):
            with self.assertRaisesRegex(ValueError, 'cannot publish'):
                pub.publish(Path('/not-used'), recover=True, drafts_only=False)
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for name in recovery['expected_tags']:
                (root/name).mkdir()
            ids = recovery['existing_drafts'] | recovery['empty_drafts']
            releases = [{'id': ids[name], 'tag_name': name, 'draft': True, 'prerelease': True,
                         'target_commitish': pub.LAUNCHER_SOURCE if name.startswith('launcher-') else pub.MOD_SOURCE,
                         'assets': [{'id': 42, 'name': 'existing-do-not-overwrite'}]} for name in ids]
            with patch.object(pub, 'context'), patch.object(pub, 'recovery_request', return_value=recovery), \
                 patch.object(pub, 'verify_staged', side_effect=lambda p, *args: {'tag': p.name, 'source': pub.LAUNCHER_SOURCE if p.name.startswith('launcher-') else pub.MOD_SOURCE}), \
                 patch.object(pub, 'api', return_value=releases), patch.object(pub.subprocess, 'check_output', return_value=b''), \
                 patch.object(pub.subprocess, 'run', side_effect=AssertionError('must not write')):
                with self.assertRaisesRegex(ValueError, 'exactly empty'):
                    pub.publish(root, recover=True, drafts_only=True)

    def test_public_verification_workflow_cannot_write_or_publish(self):
        workflow = yaml.load((ROOT/'.github/workflows/testing-prerelease-public-verify.yml').read_text(), Loader=yaml.BaseLoader)
        self.assertEqual(workflow['permissions'], {'contents': 'read', 'actions': 'read'})
        self.assertNotIn('write', str(workflow.get('permissions', {})))
        steps = workflow['jobs']['public-integrity']['steps']
        commands = '\n'.join(step.get('run', '') for step in steps)
        self.assertIn('verify-public --output', commands)
        self.assertNotIn('recover --output', commands)
        self.assertNotIn('publish --output', commands)
        self.assertNotIn('gh release', commands)

    def test_complete_large_proof_roundtrips_through_bounded_digest_bound_annotation_chunks(self):
        proof = {'schema': 1, 'run': 1, 'stable_accepted': False,
                 'releases': [{'id': n, 'tag': 'fixture-'+str(n), 'assets': [{'name': 'asset-'+str(a), 'size': a+1, 'sha256': 'a'*64} for a in range(30)]} for n in range(3)]}
        stream = io.StringIO()
        with patch('sys.stdout', stream):
            pub.emit_proof(proof, public=False)
        lines = stream.getvalue().splitlines()
        self.assertTrue(all(len(line.encode()) < 4096 for line in lines))
        chunks = [json.loads(line.split('NOVA_TESTING_PROOF_CHUNK=', 1)[1]) for line in lines if 'NOVA_TESTING_PROOF_CHUNK=' in line]
        self.assertGreater(len(chunks), 1)
        self.assertEqual([c['index'] for c in chunks], list(range(len(chunks))))
        encoded = ''.join(c['data'] for c in chunks)
        sha = hashlib.sha256(encoded.encode()).hexdigest()
        self.assertEqual(json.loads(encoded), proof)
        self.assertTrue(all(c['sha256'] == sha and c['total'] == len(chunks) for c in chunks))
        summary = json.loads(lines[-1].split('NOVA_TESTING_DRAFTS_VERIFIED=', 1)[1])
        self.assertEqual(summary['proof_sha256'], sha)
        self.assertEqual(summary['proof_chunks'], len(chunks))
        self.assertEqual([r['assets'] for r in summary['releases']], [30]*3)

    def test_candidate_flags_and_stable_workflow_locks_remain_unchanged(self):
        request = json.loads((ROOT/'migration/LAUNCHER-RELEASE-REQUEST.json').read_text())
        self.assertFalse(request['publish_ready'])
        self.assertTrue(request['candidate_only_until_accepted'])
        for filename in ['launcher-release.yml', 'client-release.yml', 'preview-release.yml']:
            self.assertIn('exit 1', (ROOT/'.github/workflows'/filename).read_text())


if __name__ == '__main__':
    unittest.main()
