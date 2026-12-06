import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

FILE = Path(__file__).resolve().parents[1] / 'build-release.py'
spec = importlib.util.spec_from_file_location('release', FILE)
release = importlib.util.module_from_spec(spec)
spec.loader.exec_module(release)


class ReleaseBuilderChecks(unittest.TestCase):
    def test_maven_paths_and_rejections(self):
        self.assertEqual(release.maven_path('net.fabricmc:fabric-loader:0.19.3'), 'net/fabricmc/fabric-loader/0.19.3/fabric-loader-0.19.3.jar')
        for name in ('../g:a:b', 'g:../a:b', 'g:a:b:c:d', 'g:a:/b'):
            with self.assertRaises(ValueError): release.maven_path(name)

    def test_artifact_is_repository_bound_and_hashed(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'unknown-nova.jar'; path.write_bytes(b'abc')
            a = release.artifact('0.1.0', path)
            self.assertEqual(a['sha256'], 'ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad')
            self.assertEqual(a['size'], 3)
            self.assertTrue(a['url'].startswith('https://github.com/LeoGoettlinger/Unknown-Nova/releases/download/client-v0.1.0/'))

    def test_untrusted_or_incomplete_inputs_fail_before_download(self):
        with tempfile.TemporaryDirectory() as d:
            client = Path(d)/'client.jar'; out = Path(d)/'release'
            with zipfile.ZipFile(client, 'w') as jar:
                jar.writestr('fabric.mod.json', json.dumps({'id': 'liquidbounce', 'environment': 'client', 'depends': {'minecraft': '~26.2'}}))
            with patch.object(release, 'get', side_effect=AssertionError('No network expected')):
                with self.assertRaises(ValueError): release.build(client, out, '0.1.0', 1)
                with self.assertRaises(ValueError): release.build(client, out, '../x', 1)
            out.mkdir(exist_ok=True); (out/'foreign.txt').write_text('keep')
            with self.assertRaises(ValueError): release.build(client, out, '0.1.0', 1)
            self.assertEqual((out/'foreign.txt').read_text(), 'keep')


if __name__ == '__main__': unittest.main()
