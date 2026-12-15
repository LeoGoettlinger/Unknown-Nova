"""Source/wiring contracts only; Rust execution and native IPC need CI separately."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
SHELL = (ROOT / 'crates/launcher/src/nova.rs').read_text()
CORE = (ROOT / 'crates/nova-core/src/launch_failure.rs').read_text()


class LaunchFailureContracts(unittest.TestCase):
    def test_game_streams_are_distinct_and_install_logs_cannot_feed_indicators(self):
        stdout = SHELL.split('on_stdout: |o: &Output, bytes|', 1)[1].split('on_stderr:', 1)[0]
        stderr = SHELL.split('on_stderr: |o: &Output, bytes|', 1)[1].split('on_log:', 1)[0]
        log = SHELL.split('on_log: |o: &Output, text|', 1)[1].split('on_progress:', 1)[0]
        self.assertIn('Stream::Stdout, bytes', stdout)
        self.assertIn('Stream::Stderr, bytes', stderr)
        self.assertNotIn('observe(', log)
        self.assertIn('on_start: |o: &Output, pid| { o.signals.lock().unwrap().started();', SHELL)

    def test_new_signals_per_launch_and_original_error_chain_is_kept(self):
        play = SHELL.split('async fn play(', 1)[1].split('#[tauri::command]', 1)[0]
        self.assertIn('Arc::new(Mutex::new(core::launch_failure::Signals::default()))', play)
        self.assertIn('message(result.is_err(), user_stopped)', play)
        self.assertIn('result.map_err(|error| error.context(hint))', play)
        self.assertIn('None => result', play)

    def test_explicit_stop_and_preparation_cancellation_are_not_new_crash_reports(self):
        self.assertIn('let user_stopped = state.stop.lock().unwrap().is_none();', SHELL)
        self.assertIn('if let Some(stop) = state.stop.lock().unwrap().take() { let _ = stop.send(()); }', SHELL)
        self.assertIn('if !self.started || !failed || user_stopped {return vec![];}', CORE)
        cancel = SHELL.split('async fn nova_play(', 1)[1].split('#[tauri::command]', 1)[0]
        self.assertIn('_ = cancelled => Err(', cancel)
        self.assertNotIn('launch_failure', cancel)

    def test_classifier_stores_no_raw_logs_and_has_no_external_side_effects(self):
        implementation = CORE.split('#[cfg(test)]', 1)[0]
        self.assertIn('positions:[usize;10], found:[bool;10]', implementation)
        self.assertIn('streams:[Scanner;2], started:bool', implementation)
        self.assertIn("pub code:&'static str,pub title:&'static str,pub advice:&'static str", implementation)
        for forbidden in ['std::fs', 'reqwest', 'Command::', 'PathBuf', 'Vec<u8>', 'read_to_string']:
            self.assertNotIn(forbidden, implementation)


if __name__ == '__main__':
    unittest.main()
