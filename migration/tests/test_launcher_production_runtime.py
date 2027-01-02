"""Archived production-runtime evidence invariants, not execution of a launcher."""
import hashlib
import json
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[2]


class InstalledProductionRuntimeEvidence(unittest.TestCase):
    def setUp(self):
        self.evidence=json.loads((ROOT/'migration/LAUNCHER-PRODUCTION-RUNTIME.json').read_text())
        self.report=self.evidence['report']

    def test_complete_report_exact_transport_digest_not_truncated_summary(self):
        raw=(json.dumps(self.report,sort_keys=True,separators=(',',':'))+'\n').encode()
        proof=self.evidence['full_report_transport']
        self.assertEqual(hashlib.sha256(raw).hexdigest(),proof['sha256'])
        self.assertEqual(len(raw),proof['size']);self.assertEqual(proof['chunks'],5)
        self.assertTrue(proof['roundtrip_verified'])

    def test_successful_source_bound_hosted_execution_is_not_binary_rebuild(self):
        self.assertEqual(self.evidence['run']['id'],53193172676)
        self.assertEqual(self.evidence['run']['conclusion'],'success')
        self.assertEqual(self.evidence['job']['id'],164723008947)
        self.assertEqual(self.evidence['job']['conclusion'],'success')
        self.assertEqual(self.report['workflow_source'],self.evidence['harness_source_commit'])
        self.assertEqual(self.report['source_commit'],self.evidence['binary_source_commit'])
        self.assertNotEqual(self.report['workflow_source'],self.report['source_commit'])
        self.assertEqual(self.report['asset'],985104438)
        self.assertEqual(self.report['release'],506745459)
        self.assertEqual(self.report['package_sha256'],'393804df12d47c4885d26b43b986054db5ec03d573332aabd0524fc053668966')
        self.assertEqual(self.report['installed_binary']['sha256'],'76335264ebfd47f4d41b5d1128fd8adff9187f805be929d0bcf9b207893a6f7e')

    def test_four_distinct_normal_production_processes_restored_independent_targets(self):
        phases=self.report['phases']
        self.assertEqual([(p['target'],p['phase']) for p in phases],[('26.2','create'),('26.2','restart'),('26.3','create'),('26.3','restart')])
        self.assertEqual(len({p['pid'] for p in phases}),4)
        for p in phases:
            self.assertEqual(p['exit_code'],0)
            self.assertEqual(p['installed_binary'],self.report['installed_binary'])
            self.assertTrue(p['production_gui_input']);self.assertTrue(p['native_profile_settings_persisted']);self.assertTrue(p['world_fixtures_preserved'])
            self.assertEqual(p['memory_mb'],4352 if p['target']=='26.2' else 5376)
            self.assertEqual(p['offline_profile'],'NovaPilotA' if p['target']=='26.2' else 'NovaPilotB')

    def test_twenty_rendered_ui_checkpoints_include_real_typed_profile_and_restored_ram(self):
        self.assertEqual(sum(len(p['screenshots']) for p in self.report['phases']),20)
        for phase in self.report['phases']:
            shots={s['checkpoint']:s for s in phase['screenshots']}
            self.assertIn(phase['offline_profile'],shots['main-visible']['labels'])
            self.assertIn('before-close',shots)
            if phase['phase']=='create':self.assertIn(phase['offline_profile'],shots['profile-entered']['labels'])
            else:self.assertEqual(shots['restored-memory']['labels'],[str(phase['memory_mb'])])
            for shot in shots.values():
                self.assertRegex(shot['sha256'],r'^[0-9a-f]{64}$')
                self.assertTrue(shot['file'].endswith('.png'))

    def test_unprivileged_offline_runtime_does_not_assert_game_provider_or_stable(self):
        self.assertGreater(self.report['unprivileged_uid'],0)
        for key in ['network_namespace_isolated','installed_and_removed','launcher_executed']:self.assertIs(self.report[key],True)
        for key in ['game_executed','real_microsoft_account_accepted','hardware_accepted','signing_accepted','stable_accepted']:self.assertIs(self.report[key],False)
        self.assertFalse(self.evidence['release_mutation_performed'])
        self.assertFalse(self.evidence['artifact_downloaded_locally'])
        self.assertEqual(self.evidence['artifact']['id'],18422827520)
        self.assertEqual([p['conclusion'] for p in self.evidence['prior_attempts']],['failure','failure','success'])
        self.assertIn('Loading...', ' '.join(self.evidence['limitations']))
        gates=json.loads((ROOT/'migration/RELEASE-GATES.json').read_text())
        self.assertFalse(gates['publish_ready'])
        self.assertIn('NOT game/real-provider',gates['gates']['launcher_production_linux_offline_ui_restart'])


if __name__=='__main__':unittest.main()
