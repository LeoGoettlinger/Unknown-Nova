"""Source-contract checks, not native renderer or world-execution evidence."""
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[3]


class WorldWorkflowContracts(unittest.TestCase):
    def setUp(self):
        self.workflow=(ROOT/'.github/workflows/build.yml').read_text()
        self.pack=self.workflow.split('  launcher-game-smoke:\n',1)[1].split('\n  published-client-game-smoke:',1)[0]
        self.public=self.workflow.split('  published-client-game-smoke:\n',1)[1]
        self.mesa=(ROOT/'.github/actions/setup-windows-mesa/action.yml').read_text()

    def test_pack_matrix_adds_windows_without_removing_original_linux_check_or_fixture_inputs(self):
        for value in ['os: ubuntu-24.04','check: launcher-game-smoke','os: windows-latest','check: launcher-pack-game-smoke (windows-latest)','fail-fast: false','--release launcher-game-release','--harness launcher-game-harness/unknown-nova-launcher-harness.jar']:
            self.assertIn(value,self.pack)
        self.assertNotIn('--source public',self.pack)
        self.assertNotIn('continue-on-error',self.pack)

    def test_linux_disconnected_restart_is_preserved_and_windows_claims_native_gates_only(self):
        self.assertRegex(self.pack,r"Restart launcher offline[^\n]*\n        if: runner.os == 'Linux'")
        self.assertIn('unshare --net -- bash launcher/tools/offline-launch-smoke.sh',self.pack)
        self.assertIn('Windows isolated pack world restart (native gates, NOT OS network isolation)',self.pack)
        self.assertIn('--binary launcher/target/debug/unknown-nova-launcher.exe',self.pack)
        self.assertIn('JAVA_HOME: /no-runner-java-allowed',self.pack)

    def test_both_windows_paths_share_same_hash_pinned_mesa_recipe(self):
        for job in [self.pack,self.public]:
            self.assertIn('uses: ./.github/actions/setup-windows-mesa',job)
            self.assertNotIn('Invoke-WebRequest',job)
        self.assertIn('64e84cf13d67dd354640bf443ed0445e6a83afd06a5729f0750b3744d633b3f1',self.mesa)
        self.assertIn('https://github.com/pal1000/mesa-dist-win/releases/download/26.3.1/mesa3d-26.3.1-release-msvc.7z',self.mesa)
        self.assertIn('NOVA_SMOKE_OPENGL=$dll',self.mesa)
        self.assertIn('GITHUB_PATH',self.mesa)
        self.assertIn('throw \'Mesa extraction failed\'',self.mesa)
        self.assertTrue(all(len(line)-len(line.lstrip())>=8 for line in self.mesa.split('      run: |\n',1)[1].splitlines() if line.strip()))

    def test_per_os_evidence_names_do_not_collide_and_include_restart_context(self):
        self.assertIn('nova-real-launcher-world-evidence-${{ runner.os }}-NOT-A-RELEASE',self.pack)
        for job in [self.pack,self.public]:
            for name in ['launcher-world-context.json','launcher-world-evidence.json','managed-java-proof.json','selected-pack-instance.json']:
                self.assertIn(name,job)
