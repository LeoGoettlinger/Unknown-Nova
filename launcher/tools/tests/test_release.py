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


def write_client(jar,target):
    jar.writestr('fabric.mod.json',json.dumps({'id':'unknown-nova','environment':'client','license':['AGPL-3.0-only','GPL-3.0-only','GPL-3.0-or-later','MIT'],'depends':{'minecraft':'='+target},'custom':{'novaFoundation':1,'novaTarget':target,'portedModules':13},'entrypoints':{'client':['dev.unknownnova.fabric.NovaClient']},'mixins':['nova-client.mixins.json']}))
    config=json.loads((FILE.parents[2]/'unknown-nova/fabric/src/main/resources/nova-client.mixins.json').read_text())
    jar.writestr('nova-client.mixins.json',json.dumps(config))
    for name in release.client_verifier().REQUIRED_FILES:jar.writestr(name,b'fixture-not-real-bytecode')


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
                jar.writestr('fabric.mod.json', json.dumps({'id': 'liquidbounce', 'environment': 'client', 'depends': {'minecraft': '=26.2'}, 'custom': {'novaFoundation': 1}, 'entrypoints': {'client':['dev.unknownnova.fabric.NovaClient']}}))
            with patch.object(release, 'get', side_effect=AssertionError('No network expected')):
                with self.assertRaises(ValueError): release.build(client, out, '0.1.0', 1)
                with self.assertRaises(ValueError): release.build(client, out, '../x', 1)
            out.mkdir(exist_ok=True); (out/'foreign.txt').write_text('keep')
            with self.assertRaises(ValueError): release.build(client, out, '0.1.0', 1)
            self.assertEqual((out/'foreign.txt').read_text(), 'keep')

    def test_complete_descriptor_and_upstream_integrity_failures(self):
        import hashlib
        parent = json.dumps({'id': '26.2', 'mainClass': 'net.minecraft.client.main.Main'}).encode()
        def fetch(url):
            if '/fabric-api/' in url: return b'fabric-api'
            if url.endswith('/profile/json'):
                return json.dumps({'id': 'fabric-loader-0.19.3-26.2', 'inheritsFrom': '26.2', 'mainClass': 'net.fabricmc.loader.impl.launch.knot.KnotClient',
                                   'libraries': [{'name': 'net.fabricmc:fabric-loader:0.19.3', 'url': 'https://maven.fabricmc.net/'}]}).encode()
            if url.endswith('fabric-loader-0.19.3.jar'): return b'loader'
            if url.endswith('version_manifest_v2.json'):
                return json.dumps({'versions': [{'id': '26.2', 'url': 'https://piston-meta.mojang.com/test.json', 'sha1': hashlib.sha1(parent).hexdigest()}]}).encode()
            if url == 'https://piston-meta.mojang.com/test.json': return parent
            if 'api.adoptium.net/' in url:
                return json.dumps([{'version': {'openjdk_version': '25.0.1+8'}, 'binary': {'package': {
                    'link': 'https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.1%2B8/jre.tar.gz', 'checksum': 'a' * 64}}}]).encode()
            raise AssertionError(url)
        with tempfile.TemporaryDirectory() as d:
            client = Path(d)/'client.jar'; out = Path(d)/'release'
            with zipfile.ZipFile(client, 'w') as jar:
                write_client(jar,'26.2')
            with patch.object(release, 'get', side_effect=fetch): release.build(client, out, '0.1.0', 7)
            manifest = json.loads((out/'unknown-nova-release.json').read_text())
            self.assertEqual(manifest['sequence'], 7)
            self.assertEqual(manifest['schema'], 2)
            self.assertEqual(len(manifest['java_packages']), 5)
            for file in manifest['files']:
                self.assertEqual(hashlib.sha256((out/file['name']).read_bytes()).hexdigest(), file['sha256'])
            fabric = json.loads((out/'fabric-profile.json').read_text())
            self.assertEqual(fabric['libraries'][0]['downloads']['artifact']['sha1'], hashlib.sha1(b'loader').hexdigest())
            def tamper(url):
                if url == 'https://piston-meta.mojang.com/test.json': return b'{"id":"26.3"}'
                return fetch(url)
            with patch.object(release, 'get', side_effect=tamper):
                with self.assertRaisesRegex(ValueError, 'Mojang metadata integrity'): release.build(client, Path(d)/'tampered', '0.1.0', 8)
            self.assertFalse((Path(d)/'tampered'/'unknown-nova-release.json').exists())


class TwoTargetBuilderChecks(unittest.TestCase):
    def test_exact_target_boundary_rejects_mixed_or_smoke_jars_without_network(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d)
            for target in ['26.2','26.3']:
                client=root/(target+'.jar')
                with zipfile.ZipFile(client,'w') as jar:write_client(jar,target)
                with patch.object(release,'get',side_effect=AssertionError('No network on wrong target')):
                    with self.assertRaises(ValueError):release.build(client,root/('wrong-'+target),'0.2.0-test',1,'26.3' if target=='26.2' else '26.2')
                with zipfile.ZipFile(client,'a') as jar:jar.writestr('dev/unknownnova/fabric/FoundationSmoke.class',b'not shippable')
                with patch.object(release,'get',side_effect=AssertionError('No network on smoke client')):
                    with self.assertRaises(ValueError):release.build(client,root/('smoke-'+target),'0.2.0-test',1,target)
            with self.assertRaises(ValueError):release.build(root/'missing',root/'unsupported','0.2.0',1,'26.4')

    def test_26_3_descriptor_exact_loader_api_and_parent(self):
        import hashlib
        parent=json.dumps({'id':'26.3','mainClass':'net.minecraft.client.main.Main'}).encode();requests=[]
        def fetch(url):
            requests.append(url)
            if '/fabric-api/' in url:
                self.assertIn('0.169.0+26.3',url);return b'api-26.3'
            if url.endswith('/profile/json'):
                self.assertIn('/26.3/0.20.1/',url)
                return json.dumps({'id':'fabric-loader-0.20.1-26.3','inheritsFrom':'26.3','mainClass':'net.fabricmc.loader.impl.launch.knot.KnotClient','libraries':[{'name':'net.fabricmc:fabric-loader:0.20.1','url':'https://maven.fabricmc.net/'}]}).encode()
            if url.endswith('fabric-loader-0.20.1.jar'):return b'loader-26.3'
            if url.endswith('version_manifest_v2.json'):return json.dumps({'versions':[{'id':'26.3','url':'https://piston-meta.mojang.com/26.3.json','sha1':hashlib.sha1(parent).hexdigest()}]}).encode()
            if url.endswith('/26.3.json'):return parent
            if 'api.adoptium.net/' in url:return json.dumps([{'version':{'openjdk_version':'25.0.1+8'},'binary':{'package':{'link':'https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.1%2B8/jre.tar.gz','checksum':'a'*64}}}]).encode()
            raise AssertionError(url)
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);client=root/'client.jar'
            with zipfile.ZipFile(client,'w') as jar:write_client(jar,'26.3')
            with patch.object(release,'get',side_effect=fetch):release.build(client,root/'out','0.2.0-test.mc26.3',1,'26.3')
            value=json.loads((root/'out/unknown-nova-release.json').read_text())
            self.assertEqual((value['schema'],value['minecraft'],value['fabric_loader'],value['java_major']),(2,'26.3','0.20.1',25))
            self.assertTrue(all('/client-v0.2.0-test.mc26.3/' in x['url'] for x in value['files']))
            self.assertFalse(any('/26.2/' in url for url in requests))

if __name__ == '__main__': unittest.main()
