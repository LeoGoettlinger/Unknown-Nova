import copy
import hashlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

spec = importlib.util.spec_from_file_location('live_replacement', Path(__file__).resolve().parents[1]/'live-replacement-smoke.py')
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


class LiveReplacementDriverContracts(unittest.TestCase):
    def versions(self):
        rows, jars = [], []
        for i in (1, 2):
            buf = io.BytesIO()
            with zipfile.ZipFile(buf, 'w') as jar: jar.writestr('fabric.mod.json', json.dumps({'schemaVersion': 1, 'id': 'sodium', 'version': str(i)}))
            raw = buf.getvalue();jars.append(raw)
            rows.append({'project_id': smoke.cdn.PROJECT, 'id': f'Version{i}', 'date_published': f'2026-01-0{i}T00:00:00Z', 'version_number': str(i), 'version_type': 'release', 'game_versions': ['26.2'], 'loaders': ['fabric'], 'files': [{'primary': True, 'filename': f'sodium{i}.jar', 'url': f'https://cdn.modrinth.com/data/{smoke.cdn.PROJECT}/versions/Version{i}/sodium{i}.jar', 'size': len(raw), 'hashes': {'sha512': hashlib.sha512(raw).hexdigest()}}]})
        return rows, jars

    def test_pair_requires_two_distinct_real_stable_versions_and_real_time_order(self):
        rows, _ = self.versions();pin = smoke.select_pair(rows)
        self.assertEqual(pin['old']['version_id'], 'Version1');self.assertEqual(pin['new']['version_id'], 'Version2')
        rows[0]['date_published'] = '2026-01-02T01:00:00+02:00'
        self.assertEqual(smoke.select_pair(rows)['old']['version_id'], 'Version1')
        for alter in [lambda r: r.pop(), lambda r: r[0].update(version_type='beta'), lambda r: r[0].update(game_versions=['26.3']),
                      lambda r: r[0].update(date_published='invalid'), lambda r: r[0].update(date_published=r[1]['date_published']),
                      lambda r: r[0]['files'][0].update(url='https://evil.invalid/foreign.jar'),
                      lambda r: r[0]['files'][0]['hashes'].update(sha512=r[1]['files'][0]['hashes']['sha512'])]:
            bad, _ = self.versions();alter(bad)
            with self.assertRaises(ValueError): smoke.select_pair(bad)

    def fixture(self, data):
        rows, jars = self.versions();pin = smoke.select_pair(rows);other = smoke.seed(data, pin)
        receipts = data/'modrinth-receipts';receipts.mkdir();drafts = data/'modrinth-packs';drafts.mkdir()
        downloads, updates = [], []
        for entry, raw in zip((pin['old'], pin['new']), jars):
            jar = data/'custom-mods/26.2'/entry['target'];jar.write_bytes(raw);artifact = smoke.artifact(jar)
            receipt = {'schema': 1, 'artifact': artifact, 'project_id': pin['project_id'], 'version_id': entry['version_id'], 'url': entry['url'], 'sha512': entry['sha512']}
            (receipts/(hashlib.sha256(entry['target'].encode()).hexdigest()+'.json')).write_text(json.dumps(receipt))
            index = {'formatVersion': 1, 'game': 'minecraft', 'versionId': entry['version_id'], 'name': 'Modrinth '+pin['project_id'], 'dependencies': {'minecraft': '26.2', 'fabric-loader': '0.19.3'}, 'files': [{'path': 'mods/'+entry['target'], 'fileSize': entry['size'], 'hashes': {'sha512': entry['sha512']}, 'downloads': [entry['url']]}]}
            source = json.dumps(index).encode();fingerprint = 'd'*64;path = drafts/f"{pin['project_id']}-{entry['version_id']}-{fingerprint}.mrpack"
            with zipfile.ZipFile(path, 'w') as archive: archive.writestr('modrinth.index.json', source)
            downloads.append({'version_id': entry['version_id'], 'metadata_sha256': fingerprint, 'archive_path': str(path), 'source_sha256': hashlib.sha256(len(source).to_bytes(8, 'little')+source+b'["modrinth.index.json"]').hexdigest(), 'artifact': artifact})
            updates.append({'file': entry['target'], 'project_id': pin['project_id'], 'current_version_id': entry['version_id'], 'issue': None, 'title': 'Sodium', 'license': 'LGPL', 'candidates': [{'version': {'id': pin['new']['version_id']}}]})
        return pin, other, downloads, updates

    def test_real_driver_seeds_only_retained_fixture_not_downloaded_versions_or_receipts(self):
        rows, _ = self.versions();pin = smoke.select_pair(rows)
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()/'data';smoke.seed(data, pin)
            self.assertEqual([p.name for p in (data/'custom-mods/26.2').iterdir()], ['Other.jar'])
            self.assertFalse((data/'modrinth-receipts').exists());self.assertFalse((data/'modrinth-packs').exists())
            with self.assertRaises(FileExistsError): smoke.seed(data, pin)

    def test_independent_download_receipt_draft_and_api_identity_proofs_are_required(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()/'data';pin, _, downloads, updates = self.fixture(data)
            artifacts = smoke.verify_downloads(data, pin, downloads, updates);self.assertEqual(len(artifacts), 2)
            for alter in [lambda d,u: d.pop(), lambda d,u: d[0].update(artifact={}), lambda d,u: d[0].update(source_sha256='a'*64),
                          lambda d,u: d[0].update(archive_path='/foreign.mrpack'), lambda d,u: u[0].update(issue='API mismatch'),
                          lambda d,u: u[0].update(candidates=[]), lambda d,u: u[0].update(current_version_id='Other123')]:
                d,u = copy.deepcopy(downloads),copy.deepcopy(updates);alter(d,u)
                with self.assertRaises(ValueError): smoke.verify_downloads(data, pin, d, u)
            receipt = next((data/'modrinth-receipts').iterdir());value = json.loads(receipt.read_text());value['sha512'] = 'f'*128;receipt.write_text(json.dumps(value))
            with self.assertRaises(ValueError): smoke.verify_downloads(data, pin, downloads, updates)

    def test_offline_restart_cannot_invent_live_results_or_lose_backup_and_other_mod(self):
        with tempfile.TemporaryDirectory() as tmp:
            data = Path(tmp).resolve()/'data';pin,other,downloads,updates = self.fixture(data)
            artifacts = smoke.verify_downloads(data, pin, downloads, updates)
            for phase in smoke.PHASES:
                old,new = smoke.pack(other, artifacts['old']),smoke.pack(other, artifacts['new'])
                before,after = (old,new) if phase == smoke.PHASES[0] else (new,old) if phase == smoke.PHASES[1] else (old,old)
                (data/'active-modpack.json').write_text(json.dumps(after));backup = None
                if phase != smoke.PHASES[2]:
                    raw = json.dumps(before, separators=(',', ':')).encode();backup = hashlib.sha256(raw).hexdigest();(data/'modpacks').mkdir(exist_ok=True);(data/'modpacks'/f'{backup}.json').write_bytes(raw)
                status = {'data_path': str(data), 'account': None, 'installed': None, 'settings': {'offline_mode': True}}
                value = {'phase': phase, 'initial': copy.deepcopy(status), 'status': status, 'live_downloads': True, 'replacement_checked': True, 'mod_executed': False, 'offline_commands_blocked': 12, 'before': before, 'after': after, 'backup_id': backup, 'downloads': None, 'updates': None}
                value['initial']['settings']['offline_mode'] = phase != smoke.PHASES[0]
                smoke.validate(value, phase, data, other, artifacts)
                for alter in [lambda v: v.update(offline_commands_blocked=10), lambda v: v.update(backup_id='bad'), lambda v: v['after'].update(mods=[]), lambda v: v.update(mod_executed=True), lambda v: v['status'].update(account={'name':'wrong'})]:
                    bad = copy.deepcopy(value);alter(bad)
                    with self.assertRaises(ValueError): smoke.validate(bad, phase, data, other, artifacts)
                if phase != smoke.PHASES[0]:
                    with self.assertRaises(ValueError): smoke.validate(dict(value, downloads=downloads), phase, data, other, artifacts)

    def test_legacy_native_driver_is_optin_and_not_claimed_as_current_runtime_acceptance(self):
        root = Path(__file__).resolve().parents[3]
        code = (root/'launcher/crates/launcher/src/nova/live_replacement_smoke.rs').read_text()
        for text in ['NOVA_MODRINTH_REPLACEMENT_SMOKE', 'live-replacement-forward', 'live-replacement-owned.txt', 'regular_path']:
            self.assertIn(text, code)
        self.assertIn('fn ordinary_smoke_process_cannot_enable_live_replacement_implicitly', code)
        ci = (root/'.github/workflows/launcher.yml').read_text()
        self.assertNotIn('tools/live-replacement-smoke.py', ci)
        self.assertIn('cargo test --workspace --locked', ci)
        self.assertIn('not game/account acceptance', ci)
        # Keep the opt-in bridge compiled/tested, but do not run its retired UI driver.
        native = (root/'launcher/crates/launcher/src/nova.rs').read_text()
        self.assertIn('#[cfg(debug_assertions)]\nmod live_replacement_smoke;', native)
        entry = (root/'launcher/crates/launcher/src/nova/native_smoke.rs').read_text()
        self.assertIn('super::live_replacement_smoke::setup(app, &phase)', entry)
