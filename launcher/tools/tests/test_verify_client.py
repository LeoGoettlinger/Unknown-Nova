"""Adversarial synthetic ZIPs, not real bytecode, installers or gameplay acceptance."""
import copy
import io
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch
import warnings
import zipfile

from test_release import release, client_entries

boundary = release.client_verifier()


def archive(entries):
    output = io.BytesIO()
    with zipfile.ZipFile(output, 'w') as jar:
        for name, data in entries.items():
            jar.writestr(name, data)
    return output.getvalue()


def change_json(entries, name, mutate):
    document = json.loads(entries[name])
    mutate(document)
    entries[name] = json.dumps(document)


class SpectreDistributionBoundary(unittest.TestCase):
    def verify(self, entries, target='26.2'):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/'client.jar'
            path.write_bytes(archive(entries))
            return boundary.verify(path, target)

    def reject(self, mutate, target='26.2', pattern=None):
        entries = client_entries(target)
        mutate(entries)
        with self.assertRaisesRegex(ValueError, pattern or '.'):
            self.verify(entries, target)

    def test_both_current_targets_preserve_author_gui_identity_and_no_acceptance_mutation(self):
        for target in boundary.TARGETS:
            metadata = self.verify(client_entries(target), target)
            self.assertEqual(metadata['id'], 'spectre')
            self.assertEqual(metadata['authors'], ['cody-raves'])
            self.assertEqual(metadata['entrypoints']['client'], ['net.spectre.client.SpectreClientMod'])
            self.assertNotIn('runtime_accepted', metadata)

    def test_wrong_target_identity_author_license_entrypoints_and_dependencies(self):
        mutations = [lambda m:m.update(id='unknown-nova'), lambda m:m.update(authors=['Nova']),
                     lambda m:m.update(license='MIT'), lambda m:m.update(environment='*'),
                     lambda m:m.update(entrypoints={'client':['dev.unknownnova.fabric.NovaClient']}),
                     lambda m:m['entrypoints']['client'].append('net.spectre.client.map.AtlasSmokeClient'),
                     lambda m:m['custom'].update({'unknownnova:target':'26.4.1'}),
                     lambda m:m['depends'].update(minecraft='>=26.2'),
                     lambda m:m['depends'].update(java='>=21'),
                     lambda m:m['depends'].update(fabricloader='>=0.1'),
                     lambda m:m['depends'].update({'fabric-api':'>=0.169.0 <=0.170.0'})]
        for mutate in mutations:
            with self.subTest(mutation=mutate):
                self.reject(lambda e:change_json(e, 'fabric.mod.json', mutate))
        with self.assertRaises(ValueError): self.verify(client_entries('26.2'), '26.3')
        with self.assertRaises(ValueError): self.verify(client_entries('26.2'), '26.4.1')

    def test_source_backed_mixins_cannot_be_removed_replaced_or_added(self):
        for config in ('spectre.mixins.json', 'spectre.indigo.mixins.json'):
            for mutate in (lambda m:m['client'].pop(), lambda m:m.update(required=False, package='foreign'),
                           lambda m:m['client'].append('SmokeBrandingCapture')):
                with self.subTest(config=config):
                    self.reject(lambda e:change_json(e, config, mutate))
        self.reject(lambda e:change_json(e, 'fabric.mod.json', lambda m:m.update(mixins=[])))
        self.reject(lambda e:e.pop('com/example/client/mixin/indigo/SpectreIndigoMixinPlugin.class'))

    def test_target_specific_sdl_adapters_cannot_leak_or_disappear(self):
        for name in boundary.PORT_FILES:
            self.reject(lambda e:e.update({name:b'\xca\xfe\xba\xbe fixture'}))
            self.reject(lambda e:e.pop(name), '26.3')
        self.reject(lambda e:change_json(e, 'spectre.mixins.json', lambda m:m['client'].remove('MixinSdlEvents')), '26.3')

    def test_display_clock_mixin_is_required_only_for_reviewed_target(self):
        for target in boundary.TARGETS:
            with self.subTest(target=target):
                self.reject(lambda e:change_json(e, 'spectre.mixins.json',
                    lambda m:m['client'].append('MixinTimeChangerClockInstance')), target,
                    'Production mixin configuration drift')
        self.reject(lambda e:change_json(e, 'spectre.mixins.json',
            lambda m:m['client'].remove('MixinTimeChangerClockInstance')), '26.3',
            'Production mixin configuration drift')

    def test_required_gui_security_modules_licenses_icon_and_access_widener(self):
        for name in boundary.REQUIRED_FILES + boundary.LICENSES + ('assets/unknownnova/icons/icon_128.png', 'spectre.accesswidener'):
            with self.subTest(name=name): self.reject(lambda e:e.pop(name))
        self.reject(lambda e:e.update({'spectre.accesswidener':b'accessWidener v2 named'}))
        self.reject(lambda e:e.update({'assets/unknownnova/icons/icon_128.png':b'wrong'}))

    def test_test_removed_and_retired_classes_and_urls_rejected(self):
        for name in ('some/AtlasSmokeClient.class', 'some/SmokeBrandingCapture.class', 'some/ShowcaseCapture.class',
                     'some/DemoClient.class', 'some/fixtures/Foo.class', 'some/DiscordPresenceModule.class',
                     'dev/unknownnova/fabric/NovaClient.class'):
            with self.subTest(name=name): self.reject(lambda e:e.update({name:b'\xca\xfe\xba\xbe fixture'}))
        for content in (b'not-bytecode', b'\xca\xfe\xba\xbe https://discord.gg/invite',
                        b'\xca\xfe\xba\xbe https://discordapp.com/api/webhooks/x'):
            self.reject(lambda e:e.update({boundary.REQUIRED_FILES[0]:content}))

    def test_metadata_duplicate_nonfinite_malformed_and_wrong_types(self):
        for value in (b'{"id":"spectre","id":"spectre"}', b'{"id":NaN}', b'[]', b'\xff', b'{', b'{'*1100):
            with self.subTest(value=value[:20]): self.reject(lambda e:e.update({'fabric.mod.json':value}))
        for key in ('depends', 'custom', 'entrypoints', 'jars'):
            for value in (None, [], 'foreign', 1):
                self.reject(lambda e:change_json(e, 'fabric.mod.json', lambda m:m.update({key:value})))

    def test_duplicate_unsafe_encrypted_symlink_and_oversized_entries(self):
        for name in ('../escape', '/absolute', 'C:/drive', 'dir\\file', 'dir//file', 'dir/./file', 'dir/\nfile'):
            self.reject(lambda e:e.update({name:b'unsafe'}))
        data = archive(client_entries('26.2'))
        output = io.BytesIO(data)
        with warnings.catch_warnings():
            warnings.simplefilter('ignore', UserWarning)
            with zipfile.ZipFile(output, 'a') as jar: jar.writestr('fabric.mod.json', '{}')
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/'duplicate.jar'; path.write_bytes(output.getvalue())
            with self.assertRaisesRegex(ValueError, 'Duplicate'): boundary.verify(path, '26.2')
        # Exercise archive bounds without allocating giant payloads.
        with zipfile.ZipFile(io.BytesIO(data)) as jar:
            info = jar.infolist()[0]
            original = copy.copy(info)
            for field, value in (('flag_bits',1), ('external_attr',0o120777 << 16), ('file_size',boundary.MAX_ENTRY+1)):
                setattr(info, field, value)
                with self.assertRaises(ValueError): boundary.archive_entries(jar)
                setattr(info, field, getattr(original, field))
            with patch.object(boundary, 'MAX_EXPANDED', 1):
                with self.assertRaises(ValueError): boundary.archive_entries(jar)
            with patch.object(boundary, 'MAX_ENTRIES', 1):
                with self.assertRaises(ValueError): boundary.archive_entries(jar)

    def test_missing_undeclared_ambiguous_or_invalid_nested_dependencies(self):
        for mutate in (lambda e:e.pop('META-INF/jars/jna-platform-5.17.0.jar'),
                       lambda e:e.update({'META-INF/jars/undeclared.jar':b'not-zip'}),
                       lambda e:e.update({'META-INF/jars/credential-secure-storage-1.0.0.jar':b'not-zip'}),
                       lambda e:change_json(e, 'fabric.mod.json', lambda m:m['jars'].append(m['jars'][0])),
                       lambda e:change_json(e, 'fabric.mod.json', lambda m:m.update(jars=[]))):
            self.reject(mutate)
        def ambiguous(entries):
            name = 'META-INF/jars/jna-platform-other.jar'
            entries[name] = archive({'fixture.txt':b'fixture'})
            change_json(entries, 'fabric.mod.json', lambda m:m['jars'].append({'file':name}))
        self.reject(ambiguous)

    def test_browser_actual_target_license_and_jcef_presence_not_filename_only(self):
        browser = 'META-INF/jars/mcef-modern-nova-source-26.2-fixture.jar'
        original = client_entries('26.2')
        with zipfile.ZipFile(io.BytesIO(original[browser])) as jar:
            values = {name:jar.read(name) for name in jar.namelist()}
        for mutate in (lambda e:change_json(e, 'fabric.mod.json', lambda m:m['depends'].update(minecraft='=26.3')),
                       lambda e:e.pop('LICENSE_mcef-modern'), lambda e:e.pop('META-INF/jars/jcef-api-fixture.jar'),
                       lambda e:change_json(e, 'fabric.mod.json', lambda m:m.update(jars=[]))):
            changed = copy.deepcopy(values); mutate(changed)
            self.reject(lambda e:e.update({browser:archive(changed)}))

    def test_nonregular_missing_symlink_and_invalid_archives_fail_without_writes(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp); client=root/'client.jar'; client.write_bytes(archive(client_entries('26.2')))
            link=root/'link.jar'; link.symlink_to(client)
            for path in (root, root/'missing', link):
                with self.assertRaises(ValueError): boundary.verify(path, '26.2')
            client.write_bytes(b'not a zip')
            with self.assertRaises(ValueError): boundary.verify(client, '26.2')
            self.assertEqual(set(p.name for p in root.iterdir()), {'client.jar', 'link.jar'})

    def test_staged_bytes_revalidated_before_any_network_and_rollback_preserved(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp); client=root/'client.jar'; client.write_bytes(archive(client_entries('26.2')))
            def corrupt_copy(source, destination): destination.write_bytes(b'changed source path')
            with patch.object(release.shutil, 'copyfile', side_effect=corrupt_copy), patch.object(release, 'get', side_effect=AssertionError('No network')):
                with self.assertRaises(ValueError): release.build(client, root/'out', '0.3.0-fixture', 1)
            self.assertEqual(list(root.iterdir()), [client])

    def test_cli_rejects_multiple_jars_and_source_only_directory(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            for names in (('client-sources.jar',), ('a.jar','b.jar')):
                for path in root.iterdir(): path.unlink()
                for name in names: (root/name).write_bytes(b'fixture')
                result=subprocess.run([sys.executable, str(Path(boundary.__file__)), '--target','26.2','--client-dir',tmp], capture_output=True, text=True)
                self.assertNotEqual(result.returncode, 0)
                self.assertIn('exactly one', result.stderr)


if __name__ == '__main__':
    unittest.main()
