"""Source contracts; disk and paused-restore behavior is tested by separate Java/game fixtures."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class ProgressSnapshotContracts(unittest.TestCase):
    def test_explicit_actions_only_no_autoload_or_autosave(self):
        source = (JAVA / 'net/spectre/client/module/impl/client/ProgressHudModule.java').read_text()
        for text in ('addSetting("save-timers", new ActionSetting(', 'addSetting("restore-timers", new ActionSetting(',
                     'NovaPaths.config().resolve("progress-timers.json")', 'ModuleChat.send(this, snapshotStatus)',
                     'timers[i].restoreRemaining(state.timers().get(i).remainingMillis())'):
            self.assertIn(text, source)
        lifecycle = source.split('protected void onEnable()', 1)[1].split('private ProgressSnapshotStore snapshotStore()', 1)[0]
        for forbidden in ('saveTimers()', 'restoreTimers()', 'snapshotStore()', '.load()', '.save('):
            self.assertNotIn(forbidden, lifecycle)
        restore = source.split('private void restoreTimers()', 1)[1].split('public String snapshotStatus()', 1)[0]
        self.assertLess(restore.index('if (loaded.isEmpty())'), restore.index('pauseAll()'))
        self.assertNotIn('setEnabled(', restore)
        self.assertNotIn('.start()', restore)

    def test_bounded_duplicate_aware_schema_and_guarded_atomic_writes(self):
        source = (JAVA / 'net/spectre/client/gui/progress/ProgressSnapshotStore.java').read_text()
        for text in ('MAX_BYTES = 8192', 'timers.size() != 3', 'durationSeconds > 359999',
                     'remainingMillis > durationSeconds * 1000L', 'if (object.has(key))', 'depth > 4',
                     'JsonToken.END_DOCUMENT', 'newDecoder().decode', 'Files.isSymbolicLink(path)',
                     'LinkOption.NOFOLLOW_LINKS', 'Arrays.equals(original, readBounded())',
                     'StandardCopyOption.ATOMIC_MOVE', 'Files.deleteIfExists(temporary)'):
            self.assertIn(text, source)
        self.assertEqual(source.count('requireUnchanged();'), 3)  # Restore, before save, immediately before move.
        for forbidden in ('addProperty("running"', 'addProperty("started"', 'net.minecraft', 'java.net', 'System.currentTimeMillis'):
            self.assertNotIn(forbidden, source)
        model = (JAVA / 'net/spectre/client/gui/progress/ProgressCountdown.java').read_text()
        self.assertIn('remaining = value; running = false;', model)

    def test_disk_checks_exercise_reconstruction_corruption_links_and_edits(self):
        source = (MODULE / 'src/progressTest/java/net/spectre/client/gui/progress/ProgressSnapshotChecks.java').read_text()
        for text in ('new ProgressSnapshotStore(file).load()', 'invalid data preserved byte-for-byte',
                     'concurrent creation', 'concurrent edit', 'external deletion', 'Files.createSymbolicLink',
                     'invalid UTF-8', 'restoration always paused', 'timer.restoreRemaining(30001)'):
            self.assertIn(text, source)
        checks = (MODULE / 'src/progressTest/java/net/spectre/client/gui/progress/ProgressChecks.java').read_text()
        self.assertIn('ProgressSnapshotChecks.run()', checks)
        verifier = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        self.assertIn('/gui/progress/ProgressSnapshotChecks.class', verifier)
        self.assertIn('gui/progress/ProgressSnapshotStore.class', verifier)

    def test_registered_actions_roundtrip_disk_and_refuse_out_of_band_edit(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ProgressHudGameChecks.java').read_text()
        for text in ('action("save-timers")', 'action("restore-timers")', 'new ProgressHudModule()',
                     'fresh.remainingMillis(i) == saved.timers().get(i).remainingMillis()',
                     '!fresh.isEnabled()', 'Files.readString(snapshotFile).equals(external)',
                     'Snapshot not saved'):
            self.assertIn(text, source)


if __name__ == '__main__':
    unittest.main()
