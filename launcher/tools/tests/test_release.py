import copy
import hashlib
import importlib.util
import io
import json
import os
import subprocess
import sys
import urllib.error
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

FILE = Path(__file__).resolve().parents[1] / 'build-release.py'
spec = importlib.util.spec_from_file_location('release', FILE)
release = importlib.util.module_from_spec(spec)
spec.loader.exec_module(release)


def temurin_release(tag='jdk-25.0.1+8'):
    catalog = release.temurin
    version = catalog.version_for_tag(tag)
    source = catalog.release_urls(tag, 42)
    assets = []
    for i, (_, arch, asset_os, archive) in enumerate(catalog.PLATFORMS):
        name = catalog.filename(version, arch, asset_os, archive)
        assets.append({'name': name, 'id': 100+i, 'size': 1000+i, 'state': 'uploaded',
                       'browser_download_url': catalog.download_url(tag, name), 'digest': 'sha256:'+str(i+1)*64})
    return {'id': 42, 'tag_name': tag, 'draft': False, 'prerelease': False,
            'url': source['api_url'], 'html_url': source['html_url'], 'assets': assets}


def java_reply(url):
    if url == release.temurin.API+'/latest' or url.startswith(release.temurin.API+'/tags/'):
        return json.dumps(temurin_release()).encode()
    raise AssertionError('Unexpected Java catalog request: '+url)


def client_entries(target, api_requirement=None):
    """Synthetic ZIP fixtures, not compiled bytecode or runtime acceptance."""
    boundary = release.client_verifier()
    meta = json.loads((boundary.RESOURCES/'fabric.mod.json').read_text())
    loader, api = release.TARGETS[target]
    meta['depends'].update(minecraft='='+target, fabricloader='>='+loader)
    meta['depends']['fabric-api'] = api_requirement if api_requirement is not None else '>='+api
    meta['custom']['unknownnova:target'] = target
    meta['version'] = '0.9.3-fixture+mc'+target
    browser = 'META-INF/jars/mcef-modern-nova-source-'+target+'-fixture.jar'
    vault = 'META-INF/jars/credential-secure-storage-1.0.0.jar'
    jna = 'META-INF/jars/jna-platform-5.17.0.jar'
    meta['jars'] = [{'file':n} for n in (browser, vault, jna)]
    entries = {'fabric.mod.json': json.dumps(meta),
               'spectre.accesswidener': (boundary.RESOURCES/'spectre.accesswidener').read_bytes(),
               meta['icon']: b'\x89PNG\r\n\x1a\nfixture'}
    bytecode = b'\xca\xfe\xba\xbe\x00\x00\x00\x45fixture-not-bytecode'
    for name in boundary.REQUIRED_FILES:
        entries[name] = bytecode
    for name in boundary.LICENSES:
        entries[name] = b'fixture license, not production attribution evidence'
    for config in ('spectre.mixins.json', 'spectre.indigo.mixins.json'):
        mixins = json.loads((boundary.RESOURCES/config).read_text())
        if target == '26.3' and config == 'spectre.mixins.json':
            mixins['client'].extend(['MixinSdlEvents', 'MixinTimeChangerClockInstance'])
        entries[config] = json.dumps(mixins)
        for name in mixins['client']:
            entries[(mixins['package']+'.'+name).replace('.', '/')+'.class'] = bytecode
        if 'plugin' in mixins:
            entries[mixins['plugin'].replace('.', '/')+'.class'] = bytecode
    if target == '26.3':
        for name in boundary.PORT_FILES:
            entries[name] = bytecode
    def archive(values):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, 'w') as nested:
            for name, data in values.items(): nested.writestr(name, data)
        return buffer.getvalue()
    for name in (vault, jna):
        entries[name] = archive({'fixture.txt': b'synthetic dependency'})
    jcef = 'META-INF/jars/jcef-api-fixture.jar'
    entries[browser] = archive({'fabric.mod.json': json.dumps({'depends': {'minecraft':'='+target}, 'jars':[{'file':jcef}]}),
                                'LICENSE_mcef-modern': b'fixture license', jcef: archive({'fixture.txt':b'JCEF fixture'})})
    return entries


def write_client(jar, target, api_requirement=None):
    for name, data in client_entries(target, api_requirement).items():
        jar.writestr(name, data)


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
        def fetch(url, **kwargs):
            if '/fabric-api/' in url: return b'fabric-api'
            if url.endswith('/profile/json'):
                return json.dumps({'id': 'fabric-loader-0.19.3-26.2', 'inheritsFrom': '26.2', 'mainClass': 'net.fabricmc.loader.impl.launch.knot.KnotClient',
                                   'libraries': [{'name': 'net.fabricmc:fabric-loader:0.19.3', 'url': 'https://maven.fabricmc.net/'}]}).encode()
            if url.endswith('fabric-loader-0.19.3.jar'): return b'loader'
            if url.endswith('version_manifest_v2.json'):
                return json.dumps({'versions': [{'id': '26.2', 'url': 'https://piston-meta.mojang.com/test.json', 'sha1': hashlib.sha1(parent).hexdigest()}]}).encode()
            if url == 'https://piston-meta.mojang.com/test.json': return parent
            if url.startswith(release.temurin.API): return java_reply(url)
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
            def tamper(url, **kwargs):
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

    def test_client_api_mismatch_is_rejected_before_network_or_output(self):
        for requirement in ['=0.169.0+26.3','*','>=0.169.0','=0.155.2+26.2']:
            with tempfile.TemporaryDirectory() as d:
                root=Path(d);client=root/'client.jar'
                with zipfile.ZipFile(client,'w') as jar:write_client(jar,'26.3',requirement)
                with patch.object(release,'get',side_effect=AssertionError('No network before API validation')):
                    with self.assertRaisesRegex(ValueError,'Fabric API requirement'):release.build(client,root/'out','0.2.0-test',1,'26.3')
                self.assertFalse((root/'out').exists())
        for target in release.TARGETS:
            release.validate_client_api({'depends':{'fabric-api':'='+release.TARGETS[target][1]}},target)
            for bad in [None,[],{},'*','>=0.169.0']:
                with self.assertRaises(ValueError):release.validate_client_api({'depends':{'fabric-api':bad}},target)
        release.validate_client_api({'depends':{'fabric-api':'>=0.170.0+26.3'}},'26.3')

    def test_26_3_descriptor_exact_loader_api_and_parent(self):
        import hashlib
        parent=json.dumps({'id':'26.3','mainClass':'net.minecraft.client.main.Main'}).encode();requests=[]
        def fetch(url, **kwargs):
            requests.append(url)
            if '/fabric-api/' in url:
                self.assertIn('0.170.0+26.3',url);return b'api-26.3'
            if url.endswith('/profile/json'):
                self.assertIn('/26.3/0.20.1/',url)
                return json.dumps({'id':'fabric-loader-0.20.1-26.3','inheritsFrom':'26.3','mainClass':'net.fabricmc.loader.impl.launch.knot.KnotClient','libraries':[{'name':'net.fabricmc:fabric-loader:0.20.1','url':'https://maven.fabricmc.net/'}]}).encode()
            if url.endswith('fabric-loader-0.20.1.jar'):return b'loader-26.3'
            if url.endswith('version_manifest_v2.json'):return json.dumps({'versions':[{'id':'26.3','url':'https://piston-meta.mojang.com/26.3.json','sha1':hashlib.sha1(parent).hexdigest()}]}).encode()
            if url.endswith('/26.3.json'):return parent
            if url.startswith(release.temurin.API):return java_reply(url)
            raise AssertionError(url)
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);client=root/'client.jar'
            with zipfile.ZipFile(client,'w') as jar:write_client(jar,'26.3')
            with patch.object(release,'get',side_effect=fetch):release.build(client,root/'out','0.2.0-test.mc26.3',1,'26.3')
            value=json.loads((root/'out/unknown-nova-release.json').read_text())
            self.assertEqual((value['schema'],value['minecraft'],value['fabric_loader'],value['java_major']),(2,'26.3','0.20.1',25))
            self.assertTrue(all('/client-v0.2.0-test.mc26.3/' in x['url'] for x in value['files']))
            self.assertFalse(any('/26.2/' in url for url in requests))


class OfficialJavaCatalogChecks(unittest.TestCase):
    def resolve(self, metadata=None):
        metadata = temurin_release() if metadata is None else metadata
        with patch.object(release, 'get', return_value=json.dumps(metadata).encode()) as fetch:
            lock = release.temurin.resolve(fetch)
        return lock, fetch

    def test_one_release_exact_five_platforms_no_archives_or_adoptium_api(self):
        lock, fetch = self.resolve()
        self.assertEqual(fetch.call_count, 1)
        self.assertEqual(fetch.call_args.args[0], 'https://api.github.com/repos/adoptium/temurin25-binaries/releases/latest')
        self.assertEqual(fetch.call_args.kwargs, {'limit': 4*1024*1024})
        self.assertEqual([(p['os'], p['arch'], p['archive']) for p in lock['packages']],
                         [('linux', 'x64', 'tar.gz'), ('linux', 'aarch64', 'tar.gz'), ('windows', 'x64', 'zip'), ('osx', 'x64', 'tar.gz'), ('osx', 'aarch64', 'tar.gz')])
        self.assertEqual(len({p['version'] for p in lock['packages']}), 1)
        self.assertTrue(lock['packages'][0]['url'].endswith('jdk-25.0.1%2B8/OpenJDK25U-jre_x64_linux_hotspot_25.0.1_8.tar.gz'))
        self.assertEqual(len(release.temurin.manifest_packages(lock)[0]), 8)
        for p in release.temurin.manifest_packages(lock):
            self.assertNotIn('asset_id', p)
            self.assertRegex(p['sha256'], '^[0-9a-f]{64}$')

    def test_explicit_tag_and_ga_four_component_versions(self):
        for tag in ['jdk-25+36', 'jdk-25.0.1+8', 'jdk-25.0.5.1+2']:
            with self.subTest(tag=tag), patch.object(release, 'get', return_value=json.dumps(temurin_release(tag)).encode()) as fetch:
                lock = release.temurin.resolve(fetch, tag)
                self.assertEqual(lock['release']['tag'], tag)
                self.assertIn('/tags/'+tag.replace('+', '%2B'), fetch.call_args.args[0])
        for tag in ['', 'jdk-21.0.1+8', 'jdk-250+8', 'jdk-25.0.1+8-ea', 'jdk-25.0.1+08', 'jdk-25.00.1+8', '../latest', 'jdk-25+36?x=1', None, 25]:
            if tag is None: continue  # None explicitly means latest, not an explicit input
            with self.subTest(tag=tag), patch.object(release, 'get') as fetch:
                with self.assertRaises(ValueError):release.temurin.resolve(fetch, tag)
                fetch.assert_not_called()
        with patch.object(release, 'get', return_value=json.dumps(temurin_release()).encode()) as fetch:
            with self.assertRaisesRegex(ValueError, 'differs'):release.temurin.resolve(fetch, 'jdk-25.0.2+7')
            self.assertEqual(fetch.call_count, 1)

    def test_deterministic_selection_ignores_jdk_alpine_installers_and_order(self):
        original = temurin_release(); shuffled = copy.deepcopy(original)
        shuffled['assets'].reverse()
        for i, name in enumerate(['OpenJDK25U-jdk_x64_linux_hotspot_25.0.1_8.tar.gz',
                                  'OpenJDK25U-jre_x64_alpine-linux_hotspot_25.0.1_8.tar.gz',
                                  'OpenJDK25U-jre_aarch64_mac_hotspot_25.0.1_8.pkg']):
            shuffled['assets'].append({'name':name, 'id':300+i})
        self.assertEqual(self.resolve(original)[0], self.resolve(shuffled)[0])
        for platform in range(5):
            broken = copy.deepcopy(shuffled);name=original['assets'][platform]['name']
            broken['assets']=[a for a in broken['assets'] if a['name']!=name]
            with self.subTest(platform=platform), self.assertRaises(ValueError):self.resolve(broken)

    def test_release_and_asset_identity_origin_and_ambiguity_rejections(self):
        for key, value in [('draft',True), ('prerelease',True), ('draft',0), ('id',True), ('id',0), ('tag_name','jdk-26+10'),
                           ('url','https://api.github.com/repos/foreign/release/42'), ('html_url','https://github.com/adoptium/temurin25-binaries/releases/tag/jdk-25.0.1+8'), ('assets',[])]:
            data=temurin_release();data[key]=value
            with self.subTest(key=key,value=value), self.assertRaises(ValueError):self.resolve(data)
        for key, value in [('id',True), ('id',0), ('size',0), ('size',512*1024*1024+1), ('state','new'),
                           ('browser_download_url','https://github.com.evil.test/adoptium/temurin25-binaries/releases/download/a'),
                           ('browser_download_url','https://github.com/adoptium/temurin25-binaries/releases/download/other/jre.tar.gz'),
                           ('browser_download_url',None)]:
            data=temurin_release();data['assets'][0][key]=value
            with self.subTest(key=key,value=value), self.assertRaises(ValueError):self.resolve(data)
        for alteration in ['duplicate-name','duplicate-id','unknown-platform-only']:
            data=temurin_release()
            if alteration=='duplicate-name':data['assets'].append(copy.deepcopy(data['assets'][0]))
            elif alteration=='duplicate-id':data['assets'][1]['id']=data['assets'][0]['id']
            else:data['assets'][0]['name']='OpenJDK25U-jre_x64_linux_hotspot_OTHER.tar.gz'
            with self.subTest(alteration=alteration), self.assertRaises(ValueError):self.resolve(data)

    def test_missing_digest_uses_only_exact_official_bounded_sidecar(self):
        data=temurin_release();asset=data['assets'][0];asset.pop('digest');name=asset['name']
        content=('b'*64+'  '+name+'\n').encode()
        sidecar={'name':name+'.sha256.txt','state':'uploaded','id':400,'size':len(content),
                 'browser_download_url':release.temurin.download_url(data['tag_name'],name+'.sha256.txt'),
                 'digest':'sha256:'+hashlib.sha256(content).hexdigest()}
        data['assets'].append(sidecar)
        def fetch(url, *, limit):
            if url==release.temurin.API+'/latest':return json.dumps(data).encode()
            self.assertEqual(url, sidecar['browser_download_url']);self.assertEqual(limit,4096);return content
        lock=release.temurin.resolve(fetch)
        self.assertEqual(lock['packages'][0]['sha256'],'b'*64)
        self.assertEqual(lock['packages'][0]['hash_source'],'official-sha256-sidecar')
        for field, value in [('size',len(content)+1),('size',4097),('digest','sha256:'+'c'*64),('browser_download_url','https://evil.test/checksum')]:
            with self.subTest(field=field):
                old=sidecar[field];sidecar[field]=value
                with self.assertRaises(ValueError):release.temurin.resolve(fetch)
                sidecar[field]=old

    def test_malformed_digest_never_silently_falls_back(self):
        for digest in ['', 'sha512:'+'a'*64, 'sha256:'+'A'*64, 'sha256:'+'a'*63, 42, []]:
            data=temurin_release();data['assets'][0]['digest']=digest
            with self.subTest(digest=digest), patch.object(release,'get',return_value=json.dumps(data).encode()) as fetch:
                with self.assertRaises(ValueError):release.temurin.resolve(fetch)
                self.assertEqual(fetch.call_count,1)
        data=temurin_release();data['assets'][0].pop('digest')
        with self.assertRaises(ValueError):self.resolve(data)

    def test_sidecar_parser_single_exact_filename_and_valid_hash_only(self):
        name='OpenJDK25U-jre_x64_linux_hotspot_25.0.1_8.tar.gz'
        for text in ['a'*64, 'a'*64+'\n', 'a'*64+'  '+name+'\r\n', 'a'*64+' *'+name]:
            self.assertEqual(release.temurin.sidecar_pin(text.encode(),name),'a'*64)
        for data in [b'',b'x'*4097, ('A'*64).encode(), ('a'*64+'  other.tar.gz').encode(),
                     ('a'*64+'\n'+'b'*64).encode(), ('a'*64+'  ../'+name).encode(), b'\xff']:
            with self.subTest(data=data[:30]), self.assertRaises(ValueError):release.temurin.sidecar_pin(data,name)

    def test_lock_replay_closed_schema_order_normalization_and_detached_copy(self):
        lock,_=self.resolve();encoded=release.temurin.canonical(lock)
        replay=release.temurin.validate_lock(release.temurin.json_bytes(encoded))
        replay['packages'].reverse()
        self.assertEqual(release.temurin.canonical(replay),encoded)
        clean=release.temurin.validate_lock(lock);clean['packages'][0]['sha256']='b'*64
        self.assertNotEqual(clean,lock)
        for field,value in [('schema',True),('schema',2),('extra',0),('packages',[]),('packages',lock['packages']*2)]:
            altered=copy.deepcopy(lock);altered[field]=value
            with self.subTest(field=field),self.assertRaises(ValueError):release.temurin.validate_lock(altered)
        for field,value in [('repository','foreign/repo'),('id',0),('api_url',release.temurin.API+'/latest'),('tag','jdk-25.0.2+7')]:
            altered=copy.deepcopy(lock);altered['release'][field]=value
            with self.subTest(field=field),self.assertRaises(ValueError):release.temurin.validate_lock(altered)
        for field,value in [('os','windows'),('arch','x86'),('major',True),('major',21),('version','25.0.2+7'),('url',lock['packages'][0]['url']+'?x=1'),
                            ('url',lock['packages'][0]['url'].replace('https://','https://user:password@')),('archive','zip'),('size',True),('sha256','x'*64),('extra',1),('hash_source','manual')]:
            altered=copy.deepcopy(lock);altered['packages'][0][field]=value
            with self.subTest(field=field),self.assertRaises(ValueError):release.temurin.validate_lock(altered)
        duplicate=copy.deepcopy(lock);duplicate['packages'][1]['asset_id']=duplicate['packages'][0]['asset_id']
        with self.assertRaises(ValueError):release.temurin.validate_lock(duplicate)

    def test_explicit_depth_bound_is_interpreter_independent_and_ignores_quoted_brackets(self):
        valid=b'['*64+b'0'+b']'*64
        self.assertIsInstance(release.temurin.json_bytes(valid),list)
        for data in [b'['*65+b'0'+b']'*65,b'{"a":'*65+b'0'+b'}'*65]:
            with self.subTest(size=len(data)),self.assertRaisesRegex(ValueError,'nesting'):release.temurin.json_bytes(data)
        text='['*2000+'\\"{literal}\\'  # JSON encoder supplies the actual quoted/escaped representation
        self.assertEqual(release.temurin.json_bytes(json.dumps({'text':text}).encode()),{'text':text})

    def test_metadata_encoding_size_duplicate_keys_depth_and_nonfinite_rejected(self):
        for data in [b'',b'x'*(4*1024*1024+1),b'{"schema":1,"schema":1}',b'{"x":NaN}',b'{"x":Infinity}',b'\xff', b'['*1100+b']'*1100]:
            with self.subTest(data=data[:30]),self.assertRaises(ValueError):release.temurin.json_bytes(data)


class BoundedReleaseTransportChecks(unittest.TestCase):
    @staticmethod
    def response(data=b'ok', length=None):
        result=io.BytesIO(data);result.headers={} if length is None else {'Content-Length':str(length)}
        return result

    def test_ci_token_only_authenticates_exact_api_origin_and_is_never_redirected(self):
        with patch.dict(release.os.environ,{'GH_TOKEN':'test-only-token'}):
            for url in ['https://api.github.com/repos/adoptium/temurin25-binaries/releases/latest','https://github.com/public','https://example.test','https://api.github.com:8443/path','https://api.github.com.example.test/path']:
                with self.subTest(url=url),patch.object(release.opener,'open',return_value=self.response()) as opened:
                    self.assertEqual(release.get(url),b'ok');request=opened.call_args.args[0]
                    expected='Bearer test-only-token' if release.urlsplit(url).netloc=='api.github.com' else None
                    self.assertEqual(request.get_header('Authorization'),expected)
                    for target in ['https://api.github.com/other','https://example.test/other']:
                        redirected=release.HttpsOnlyRedirect().redirect_request(request,None,302,'Found',{},target)
                        self.assertIsNone(redirected.get_header('Authorization'))
        with patch.dict(release.os.environ,{},clear=True),patch.object(release.opener,'open',return_value=self.response()) as opened:
            release.get('https://api.github.com/public');self.assertIsNone(opened.call_args.args[0].get_header('Authorization'))

    def test_transient_status_and_timeout_retry_bounded_with_capped_delay(self):
        for error in [urllib.error.HTTPError('https://example.test',429,'rate',{'Retry-After':'999'},None),
                      urllib.error.HTTPError('https://example.test',503,'busy',{},None), TimeoutError(),urllib.error.URLError('temporary')]:
            with self.subTest(error=error),patch.object(release.opener,'open',side_effect=[error,self.response()]) as open_url,patch.object(release.time,'sleep') as sleep:
                self.assertEqual(release.get('https://api.github.com/example',limit=2),b'ok')
                self.assertEqual(open_url.call_count,2);self.assertLessEqual(sleep.call_args.args[0],5)
                self.assertEqual(open_url.call_args.kwargs['timeout'],120)
                self.assertEqual(open_url.call_args.args[0].get_header('Accept'),'application/vnd.github+json')
        with patch.object(release.opener,'open',side_effect=TimeoutError()) as open_url,patch.object(release.time,'sleep') as sleep:
            with self.assertRaises(TimeoutError):release.get('https://example.test')
            self.assertEqual(open_url.call_count,3);self.assertEqual(sleep.call_count,2)

    def test_denial_missing_and_integrity_failures_are_not_retried(self):
        for code in [400,401,403,404]:
            with self.subTest(code=code),patch.object(release.opener,'open',side_effect=urllib.error.HTTPError('https://example.test',code,'denied',{},None)) as open_url,patch.object(release.time,'sleep') as sleep:
                with self.assertRaises(urllib.error.HTTPError):release.get('https://example.test')
                self.assertEqual(open_url.call_count,1);sleep.assert_not_called()
        for data,length in [(b'',None),(b'abc',2),(b'ok','bad'),(b'o',2),(b'long',None)]:
            with self.subTest(data=data,length=length),patch.object(release.opener,'open',return_value=self.response(data,length)) as open_url,patch.object(release.time,'sleep') as sleep:
                with self.assertRaises(ValueError):release.get('https://example.test',limit=2)
                self.assertEqual(open_url.call_count,1);sleep.assert_not_called()
        with patch.object(release.opener,'open',return_value=self.response(b'ok',2)):
            self.assertEqual(release.get('https://example.test',limit=2),b'ok')

    def test_redirects_stay_https_credential_free_and_bounded(self):
        handler=release.HttpsOnlyRedirect();request=release.urllib.request.Request('https://github.com/public')
        self.assertEqual(handler.max_redirections,5)
        for url in ['http://example.test', 'https://user:secret@example.test', 'file:///local', 'https://example.test/x#fragment']:
            with self.subTest(url=url), self.assertRaises(ValueError):handler.redirect_request(request,None,302,'Found',{},url)
        redirected=handler.redirect_request(request,None,302,'Found',{},'https://release-assets.githubusercontent.com/public?signature=fixture')
        self.assertTrue(redirected.full_url.startswith('https://release-assets.githubusercontent.com/'))

    def test_unsafe_urls_and_bounds_never_make_request(self):
        for url in ['http://example.test','file:///etc/passwd','https://user:password@example.test','https://example.test/x#fragment','https:///missing']:
            with self.subTest(url=url),patch.object(release.opener,'open') as open_url:
                with self.assertRaises(ValueError):release.get(url)
                open_url.assert_not_called()
        for bound in [0,-1,True,release.MAX+1]:
            with self.subTest(bound=bound),patch.object(release.opener,'open') as open_url:
                with self.assertRaises(ValueError):release.get('https://example.test',limit=bound)
                open_url.assert_not_called()


class TransactionalCatalogBuildChecks(unittest.TestCase):
    def fixture(self, root, target='26.2'):
        client=root/'client.jar'
        with zipfile.ZipFile(client,'w') as jar:write_client(jar,target)
        parent=json.dumps({'id':target,'mainClass':'net.minecraft.client.main.Main'}).encode()
        requests=[]
        def fetch(url, **kwargs):
            requests.append(url)
            if url.startswith(release.temurin.API):return java_reply(url)
            if '/fabric-api/' in url:return b'api'
            if url.endswith('/profile/json'):
                return json.dumps({'id':'fabric-loader','inheritsFrom':target,'mainClass':'net.fabricmc.loader.impl.launch.knot.KnotClient','libraries':[]}).encode()
            if url.endswith('version_manifest_v2.json'):
                return json.dumps({'versions':[{'id':target,'url':'https://piston-meta.mojang.com/test.json','sha1':hashlib.sha1(parent).hexdigest()}]}).encode()
            if url=='https://piston-meta.mojang.com/test.json':return parent
            raise AssertionError(url)
        return client,fetch,requests

    def test_both_targets_build_and_frozen_java_replay_are_byte_identical(self):
        for target in ['26.2','26.3']:
            with self.subTest(target=target),tempfile.TemporaryDirectory() as temp:
                root=Path(temp);client,fetch,requests=self.fixture(root,target)
                with patch.object(release,'get',side_effect=fetch):release.build(client,root/'first','0.2.0-test',1,target,java_release='jdk-25.0.1+8')
                requests.clear()
                with patch.object(release,'get',side_effect=fetch):release.build(client,root/'replayed','0.2.0-test',1,target,java_lock=root/'first/java-packages.lock.json')
                self.assertFalse(any('api.github.com' in u or '/adoptium/' in u for u in requests))
                self.assertEqual({p.name:p.read_bytes() for p in (root/'first').iterdir()},{p.name:p.read_bytes() for p in (root/'replayed').iterdir()})
                manifest=json.loads((root/'first/unknown-nova-release.json').read_bytes())
                report=json.loads((root/'first/release-build.json').read_bytes())
                self.assertEqual(manifest['schema'],2);self.assertEqual(len(manifest['files']),4);self.assertEqual(len(manifest['java_packages']),5)
                for p in manifest['java_packages']:self.assertEqual(set(p),{'vendor','os','arch','archive','major','version','url','sha256'})
                self.assertEqual(report['manifest_sha256'],hashlib.sha256((root/'first/unknown-nova-release.json').read_bytes()).hexdigest())
                self.assertEqual(report['java_lock_sha256'],hashlib.sha256((root/'first/java-packages.lock.json').read_bytes()).hexdigest())
                self.assertEqual(report['client_sha256'],hashlib.sha256(client.read_bytes()).hexdigest())
                self.assertEqual(list(root.glob('.nova-release-*')),[])

    def test_invalid_lock_conflicting_modes_and_existing_output_fail_before_network(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);client,_,_=self.fixture(root);lock=root/'bad-lock.json';lock.write_bytes(b'{}')
            with patch.object(release,'get',side_effect=AssertionError('No network expected')):
                for kwargs in [{'java_release':'jdk-21+8'},{'java_release':'jdk-25+36','java_lock':lock},{'java_lock':lock},{'java_lock':root/'missing'}]:
                    with self.subTest(kwargs=kwargs),self.assertRaises(ValueError):release.build(client,root/'out','0.2.0',1,**kwargs)
                for sequence in [False,0,-1,2**64]:
                    with self.subTest(sequence=sequence),self.assertRaises(ValueError):release.build(client,root/'out','0.2.0',sequence)
                (root/'empty').mkdir()
                with self.assertRaises(ValueError):release.build(client,root/'empty','0.2.0',1)
            self.assertFalse((root/'out').exists());self.assertTrue((root/'empty').is_dir())

    def test_each_upstream_failure_cleans_staging_and_does_not_publish(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);client,fetch,_=self.fixture(root)
            for failure in ['fabric-api','profile/json','version_manifest','test.json','api.github.com']:
                def failing(url, **kwargs):
                    if failure in url:raise RuntimeError('disposable failure')
                    return fetch(url,**kwargs)
                with self.subTest(failure=failure),patch.object(release,'get',side_effect=failing):
                    with self.assertRaisesRegex(RuntimeError,'disposable'):release.build(client,root/'out','0.2.0',1)
                self.assertFalse((root/'out').exists());self.assertEqual(list(root.glob('.nova-release-*')),[])

    def test_commit_marker_last_and_every_link_failure_rolls_back_only_owned_output(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);client,fetch,_=self.fixture(root);original=release.os.link
            for fail_at in [1,2,6,7,None]:
                linked=[];out=root/('out-'+str(fail_at))
                def link(source,destination):
                    self.assertFalse((out/'unknown-nova-release.json').exists())
                    if len(linked)+1==fail_at:raise OSError('simulated link failure')
                    if Path(destination).name=='unknown-nova-release.json':self.assertEqual(len(list(out.iterdir())),6)
                    original(source,destination);linked.append(Path(destination).name)
                with self.subTest(fail_at=fail_at),patch.object(release,'get',side_effect=fetch),patch.object(release.os,'link',side_effect=link):
                    if fail_at is None:release.build(client,out,'0.2.0',1);self.assertEqual(linked[-1],'unknown-nova-release.json')
                    else:
                        with self.assertRaises(OSError):release.build(client,out,'0.2.0',1)
                        self.assertFalse(out.exists())
                self.assertEqual(list(root.glob('.nova-release-*')),[])

    def test_foreign_collision_and_destination_race_are_never_overwritten_or_deleted(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);client,fetch,_=self.fixture(root);out=root/'out';original=release.os.link;calls=[]
            def colliding(source,destination):
                calls.append(source)
                if len(calls)==2:Path(destination).write_bytes(b'foreign')
                original(source,destination)
            with patch.object(release,'get',side_effect=fetch),patch.object(release.os,'link',side_effect=colliding):
                with self.assertRaises(FileExistsError):release.build(client,out,'0.2.0',1)
            self.assertEqual([p.read_bytes() for p in out.iterdir()],[b'foreign']);self.assertFalse((out/'unknown-nova-release.json').exists())
            publish=release.publish;raced=root/'raced'
            def race(stage,destination):
                destination.mkdir();(destination/'sentinel').write_text('keep');publish(stage,destination)
            with patch.object(release,'get',side_effect=fetch),patch.object(release,'publish',side_effect=race):
                with self.assertRaises(FileExistsError):release.build(client,raced,'0.2.0',1)
            self.assertEqual((raced/'sentinel').read_text(),'keep');self.assertEqual(list(root.glob('.nova-release-*')),[])

    def test_output_and_lock_symlinks_are_rejected_without_touching_target(self):
        with tempfile.TemporaryDirectory() as temp:
            root=Path(temp);client,_,_=self.fixture(root);target=root/'target';target.mkdir();(target/'sentinel').write_text('keep')
            output=root/'out';lock=root/'lock'
            try:output.symlink_to(target,target_is_directory=True);lock.symlink_to(target/'sentinel')
            except OSError:self.skipTest('Symlink privilege unavailable on this platform')
            with patch.object(release,'get',side_effect=AssertionError('No network expected')):
                with self.assertRaises(ValueError):release.build(client,output,'0.2.0',1)
                with self.assertRaises(ValueError):release.build(client,root/'fresh','0.2.0',1,java_lock=lock)
            self.assertEqual((target/'sentinel').read_text(),'keep');self.assertTrue(output.is_symlink())

    def test_cli_exposes_mutually_exclusive_replay_modes(self):
        result=subprocess.run([sys.executable,str(FILE),'--help'],capture_output=True,text=True)
        self.assertEqual(result.returncode,0);self.assertIn('--java-release',result.stdout);self.assertIn('--java-lock',result.stdout)
        result=subprocess.run([sys.executable,str(FILE),'--client','none','--out','none','--version','0.2.0','--sequence','1','--java-release','jdk-25+36','--java-lock','none'],capture_output=True,text=True)
        self.assertEqual(result.returncode,2);self.assertIn('not allowed with argument',result.stderr)

if __name__ == '__main__': unittest.main()
