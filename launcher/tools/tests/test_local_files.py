"""Wiring contracts, not substitutes for native Rust/special-file execution."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class BoundedStartupReads(unittest.TestCase):
    def test_all_three_startup_readers_use_their_original_limits(self):
        core = (ROOT / 'crates/nova-core/src/lib.rs').read_text()
        pointer = core.split('pub fn read_installed(', 1)[1].split('pub fn release_dir(', 1)[0]
        profile = (ROOT / 'crates/nova-core/src/profiles.rs').read_text().split('pub fn read(', 1)[1].split('pub fn select(', 1)[0]
        shell = (ROOT / 'crates/launcher/src/nova.rs').read_text()
        settings = shell.split('fn read_settings(', 1)[1].split('// Adapted LiquidLauncher', 1)[0]
        for reader, limit in [(pointer, 'MAX_MANIFEST as u64'), (profile, '4096'), (settings, '16383')]:
            self.assertIn('read_regular_limited(', reader)
            self.assertIn(limit, reader)
            self.assertNotIn('fs::read(', reader)
            self.assertIn('try_exists()?', reader)
            self.assertIn('serde_json::from_slice(&bytes)?', reader)
            self.assertNotIn('unwrap_or_default', reader)
        self.assertIn('fn settings() -> Result<Settings> {\n    read_settings(&root()?.join("settings.json"))', shell)

    def test_file_kind_is_checked_before_open_and_handle_and_input_are_both_bounded(self):
        source = (ROOT / 'crates/nova-core/src/local_files.rs').read_text().split('#[cfg(test)]', 1)[0]
        self.assertLess(source.index('crate::regular_path(path)?'), source.index('fs::File::open(path)?'))
        self.assertLess(source.index('before.is_file()'), source.index('fs::File::open(path)?'))
        self.assertLess(source.index('before.len() <= max'), source.index('fs::File::open(path)?'))
        self.assertIn('opened.is_file()', source)
        self.assertIn('opened.len() <= max', source)
        self.assertIn('max.checked_add(1)', source)
        self.assertIn('reader.take(probe).read_to_end', source)
        self.assertIn('bytes.len() as u64 <= max', source)
        for forbidden in ['fs::write', 'create(', 'remove_file', 'rename(', 'reqwest', 'unsafe {']:
            self.assertNotIn(forbidden, source)

    def test_platform_limits_and_no_sandbox_claim_are_explicit(self):
        source = (ROOT / 'crates/nova-core/src/local_files.rs').read_text()
        self.assertIn('Not an adversarial filesystem/TOCTOU sandbox', source)
        self.assertIn('#[cfg(unix)]', source)
        self.assertIn('mkfifo', source)
        self.assertIn('UnixListener::bind', source)
        self.assertIn('recv_timeout', source)
        self.assertIn('Infinite reader models a file growing after metadata', source)
        settings = (ROOT / 'crates/launcher/src/nova/local_files_tests.rs').read_text()
        self.assertIn('read_settings(&path)', settings)
        self.assertNotIn('set_var', settings)
        self.assertNotIn('root().join', settings)


if __name__ == '__main__':
    unittest.main()
