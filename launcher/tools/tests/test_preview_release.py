"""Net-free staging and publication guards; fixtures are not real binaries/signatures."""
import importlib.util
from pathlib import Path
import tempfile
import unittest

TOOLS = Path(__file__).resolve().parents[1]
ROOT = TOOLS.parents[1]


def load(name, filename):
    spec = importlib.util.spec_from_file_location(name, TOOLS/filename)
    result = importlib.util.module_from_spec(spec); spec.loader.exec_module(result)
    return result


stage = load('stage_preview', 'stage-preview.py')
publication = load('verify_preview', 'verify-preview-publication.py')


class PreviewReleaseTests(unittest.TestCase):
    def test_each_advertised_platform_has_unique_nonempty_checked_outputs(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for platform, formats in stage.TARGETS.items():
                bundle = root/platform
                for directory, suffix in formats:
                    (bundle/directory).mkdir(parents=True)
                    (bundle/directory/('fixture'+suffix)).write_bytes(b'not a real installer')
                out = root/(platform+'-out')
                stage.stage(bundle, platform, '0.1.0-preview.1', out)
                files = list(out.iterdir())
                self.assertEqual(len(files), len(formats)+1)
                self.assertTrue(all(platform in file.name for file in files))
                self.assertIn('  unknown-nova-launcher-', (out/f'SHA256SUMS-{platform}.txt').read_text())
                with self.assertRaises(ValueError): stage.stage(bundle, platform, '0.1.0-preview.1', out)

    def test_missing_or_ambiguous_installers_never_stage_partial_output(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root/'dmg').mkdir()
            for filename in (None, 'a.dmg', 'b.dmg'):
                if filename: (root/'dmg'/filename).touch()
                with self.assertRaises(ValueError): stage.stage(root, 'macos-x86_64', '0.1.0-preview.1', root/'out')
                self.assertFalse((root/'out').exists())
            for version in ['0.1.0', '../bad', '0.1.0-preview.1;echo']:
                with self.assertRaises(ValueError): stage.stage(root, 'macos-x86_64', version, root/'out')

    def test_publication_requires_exact_commit_prerelease_uploaded_hashes_and_origin(self):
        commit, tag = 'a'*40, 'client-v0.1.0-preview.1'
        asset = {'name': 'unknown-nova-release.json', 'size': 10, 'state': 'uploaded', 'digest': 'sha256:'+'a'*64,
                 'browser_download_url': f'https://github.com/{publication.REPO}/releases/download/{tag}/unknown-nova-release.json'}
        release = {'tag_name': tag, 'target_commitish': commit, 'draft': True, 'prerelease': True, 'assets': [asset]}
        publication.validate(release, tag, commit, True, [asset['name']])
        for change in [{'prerelease': False}, {'draft': False}, {'target_commitish': 'main'}, {'assets': []}]:
            with self.assertRaises(ValueError): publication.validate({**release, **change}, tag, commit, True, [asset['name']])
        for change in [{'digest': None}, {'state': 'new'}, {'size': 0}, {'browser_download_url': 'https://example.org/file'}]:
            with self.assertRaises(ValueError): publication.validate({**release, 'assets': [{**asset, **change}]}, tag, commit, True, [asset['name']])

    def test_temporary_github_draft_urls_are_allowed_only_before_publication(self):
        commit, tag = 'a'*40, 'client-v0.1.0-preview.1'
        asset = {'name': 'file.jar', 'size': 10, 'state': 'uploaded', 'digest': 'sha256:'+'a'*64,
                 'browser_download_url': f'https://github.com/{publication.REPO}/releases/download/untagged-123abc/file.jar'}
        release = {'tag_name': tag, 'target_commitish': commit, 'draft': True, 'prerelease': True, 'assets': [asset]}
        publication.validate(release, tag, commit, True, ['file.jar'])
        with self.assertRaises(ValueError): publication.validate({**release, 'draft': False}, tag, commit, False, ['file.jar'])
        for url in ['https://example.org/file.jar', f'https://github.com/{publication.REPO}/releases/download/another-tag/file.jar',
                    f'https://github.com/{publication.REPO}/releases/download/untagged-123abc/wrong.jar']:
            with self.assertRaises(ValueError): publication.validate({**release, 'assets': [{**asset, 'browser_download_url': url}]}, tag, commit, True, ['file.jar'])

    def test_preview_channel_is_explicit_and_release_builds_never_use_debug(self):
        nova = (TOOLS.parent/'crates/launcher/src/nova.rs').read_text()
        self.assertIn('option_env!("NOVA_RELEASE_CHANNEL") == Some("preview")', nova)
        self.assertEqual(nova.count('core::latest('), 0)
        workflow = (ROOT/'.github/workflows/preview-release.yml').read_text()
        self.assertIn('Publish verified Nova beta', workflow)
        self.assertIn('NOVA_RELEASE_CHANNEL: preview', workflow)
        self.assertIn("if: needs.preflight.outputs.publish == 'true'", workflow)
        self.assertNotIn('build --debug', workflow)
        for name in ['client-release.yml','launcher-release.yml']:
            self.assertIn('reset-publication-block',(ROOT/'.github/workflows'/name).read_text())

    def test_launcher_versions_are_synchronized(self):
        import json
        import tomllib
        workspace = tomllib.loads((TOOLS.parent/'Cargo.toml').read_text())['workspace']['package']['version']
        request = json.loads((ROOT/'migration/LAUNCHER-RELEASE-REQUEST.json').read_text())
        self.assertEqual(request['scope'], 'launcher-testing-prerelease-request')
        self.assertTrue(request['authorized'])
        self.assertFalse(request['publish_ready'])
        self.assertTrue(request['candidate_only_until_accepted'])
        self.assertEqual(workspace, request['version'])
        # Historical published preview metadata is not the current candidate's version source.
        self.assertEqual(json.loads((ROOT/'beta-release.json').read_text())['version'], '0.2.0-beta.1')
        for filename in ('crates/launcher/tauri.conf.json', 'ui/package.json', 'ui/package-lock.json'):
            self.assertEqual(json.loads((TOOLS.parent/filename).read_text())['version'], workspace)
        lock = tomllib.loads((TOOLS.parent/'Cargo.lock').read_text())
        for package in lock['package']:
            if package['name'] in ['liquidbounce', 'liquidlauncher-gui', 'liquidlauncher-minecraft', 'unknown-nova-launcher']:
                self.assertEqual(package['version'], workspace)
