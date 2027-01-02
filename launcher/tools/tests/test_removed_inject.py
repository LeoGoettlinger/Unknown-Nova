"""Source/IPC boundary regressions; native rejection is checked by native-smoke.js."""
from pathlib import Path
import tomllib
import unittest

ROOT = Path(__file__).resolve().parents[3]


class RemovedInjectChecks(unittest.TestCase):
    def test_no_process_scan_command_implementation_or_handler(self):
        source = (ROOT/'launcher/crates/launcher/src/nova.rs').read_text(encoding='utf-8')
        self.assertNotIn('nova_minecraft_processes', source)
        self.assertNotIn('core::injection', source)
        self.assertNotIn('refresh_processes', source)
        handlers = source.split('tauri::generate_handler![', 1)[1].split(']', 1)[0]
        for command in ['nova_install', 'nova_play', 'nova_stop', 'nova_offline_profile', 'nova_login']:
            self.assertIn(command, [item.strip() for item in handlers.split(',')])

    def test_classifier_and_obsolete_scanner_styles_are_removed(self):
        self.assertFalse((ROOT/'launcher/crates/nova-core/src/injection.rs').exists())
        self.assertNotIn('mod injection', (ROOT/'launcher/crates/nova-core/src/lib.rs').read_text(encoding='utf-8'))
        css = (ROOT/'launcher/ui/src/app.css').read_text(encoding='utf-8')
        app = (ROOT/'launcher/ui/src/App.svelte').read_text(encoding='utf-8')
        for name in ['injection-policy', 'version-grid', 'process-list', 'process-card', 'process-icon']:
            self.assertNotIn(name, css)
            self.assertNotIn(name, app)
        for name in ['nova_minecraft_processes', 'scanProcesses', 'selectedPid', "'inject'"]:
            self.assertNotIn(name, app)

    def test_only_launcher_direct_sysinfo_dependency_is_removed(self):
        manifest = tomllib.loads((ROOT/'launcher/crates/launcher/Cargo.toml').read_text(encoding='utf-8'))
        self.assertNotIn('sysinfo', manifest['dependencies'])
        packages = {item['name']: item for item in tomllib.loads((ROOT/'launcher/Cargo.lock').read_text(encoding='utf-8'))['package']}
        self.assertNotIn('sysinfo', packages['unknown-nova-launcher']['dependencies'])
        # Minecraft still uses sysinfo for memory/architecture. Do not remove it
        # from shared dependencies or break normal installation/launch metrics.
        self.assertIn('sysinfo', packages['liquidlauncher-minecraft']['dependencies'])
        minecraft = tomllib.loads((ROOT/'launcher/crates/minecraft/Cargo.toml').read_text(encoding='utf-8'))
        self.assertIn('sysinfo', minecraft['dependencies'])
