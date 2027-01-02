"""Source wiring only. Rust/native/real-jar CI results are separate evidence."""
import re
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
class TargetRouting(unittest.TestCase):
    def test_all_pack_ipc_commands_reject_the_unsupported_target_before_any_work(self):
        source=(ROOT/'crates/launcher/src/nova.rs').read_text()
        commands=re.findall(r'#\[tauri::command\]\s*(?:async )?fn (nova_\w+)\([^\n]*\)[^\n]*\{\n([^\n]*)',source)
        guarded=[(name,line) for name,line in commands if name.startswith(('nova_modpack','nova_modrinth','nova_mrpack','nova_pack_instance','nova_instance_dependencies'))]
        self.assertEqual(len(guarded),37)
        for name,line in guarded:self.assertIn('require_pack_target()?;',line,name)
    def test_target_filters_and_profile_identity_check_precede_authentication(self):
        source=(ROOT/'crates/launcher/src/nova.rs').read_text()
        for token in ['latest_for_target(', 'selected_target()?', 'target.workspace(', 'checked_installed(', 'game_content(', 'targets::validate_profiles(', 'net.unknownnova.launcher.26.3']:self.assertIn(token,source)
        play=source[source.index('async fn play('):]
        self.assertLess(play.index('targets::validate_profiles('),play.index('let account: MinecraftAccount'))
        self.assertNotIn('Some("26.2")',play)
    def test_real_distribution_proof_never_publishes_or_calls_itself_game_acceptance(self):
        workflow=(ROOT.parent/'.github/workflows/distribution-candidate.yml').read_text()
        self.assertIn('distribution:',workflow)
        self.assertIn("target: ['26.2', '26.3']",workflow)
        self.assertIn('cargo run --locked -p unknown-nova-core --example distribution_smoke',workflow)
        self.assertIn('core install/update/repair/probe-process restart only; NOT Minecraft',workflow)
        self.assertIn('contents: read',workflow)
        for forbidden in ['contents: write', 'gh release create', 'gh release upload']:
            self.assertNotIn(forbidden,workflow)
        # Game evidence is a distinct job using actual IPC and two managed JVM launches.
        native=workflow.split('  native-world:',1)[1]
        self.assertIn('needs: distribution',native)
        self.assertIn('actions/download-artifact@v4',native)
        self.assertIn('launcher/tools/distribution-game-smoke.py',native)
        self.assertIn('--phase create',native)
        self.assertIn('--phase restart',native)
        example=(ROOT/'crates/nova-core/examples/distribution_smoke.rs').read_text()
        for token in ['install_ci_bundle','Command::new(std::env::current_exe()?)','simulated managed corruption','foreign-world','NOT actual launcher-to-game acceptance']:self.assertIn(token,example)
