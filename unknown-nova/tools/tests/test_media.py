"""Source wiring only; mediaChecks executes the real Java authorization gate."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / "unknown-nova/Spectre-26.2"
MEDIA = MODULE / "src/main/java/net/spectre/client/media"


class MediaContracts(unittest.TestCase):
    def test_passive_screen_does_not_authorize_network(self):
        source = (MEDIA / "MediaPlayer.java").read_text()
        resume = source.split("static void resume()", 1)[1].split("public static void draw", 1)[0]
        self.assertNotIn("ensure()", resume)
        self.assertNotIn("allowOnline", resume)
        self.assertLess(source.index("String normalized=normalize(input)"), source.index("session.allowOnline()"))
        self.assertEqual(source.count("session.allowOnline()"), 1)
        self.assertEqual(source.count("MediaRuntime.initialize()"), 1)
        self.assertIn("var token=session.begin()", source)
        self.assertIn("if(token.isEmpty())return", source)
        self.assertIn("if(!session.complete(token.getAsLong()))return", source)
        self.assertIn("may download it", source)

    def test_stop_and_shutdown_invalidate_requests(self):
        source = (MEDIA / "MediaPlayer.java").read_text()
        self.assertIn("public static void stop(){session.stop()", source)
        self.assertIn("session.shutdown();stop();MediaRuntime.shutdown()", source)
        runtime = (MEDIA / "MediaRuntime.java").read_text()
        self.assertIn("static synchronized void shutdown()", runtime)
        self.assertIn("if(stopped)return CompletableFuture.failedFuture", runtime)
        self.assertIn("synchronized(MediaRuntime.class)", runtime)
        self.assertNotIn("--disable-web-security", runtime)

    def test_gate_is_game_and_network_independent_and_checked(self):
        gate = (MEDIA / "MediaSessionGate.java").read_text()
        for forbidden in ("net.minecraft", "org.cef", "java.net", "Files.", "Thread"):
            self.assertNotIn(forbidden, gate)
        build = (MODULE / "build.gradle").read_text()
        self.assertIn("tasks.named('check') { dependsOn 'mediaChecks' }", build)
        self.assertIn("src/mediaTest/java", build)

    def test_smoke_is_opt_in_and_packaging_rejects_harness(self):
        build = (MODULE / "build.gradle").read_text()
        self.assertIn("if (project.hasProperty('offlineSmokeTest'))", build)
        self.assertIn("onlyIf { !project.hasProperty('prepareOfflineSmoke') }", build)
        verifier = (ROOT / "unknown-nova/tools/verify-release.py").read_text()
        self.assertIn('"OfflineSmokeClient"', verifier)
        self.assertIn('dependency["entrypoints"] == {"client": ["net.dimaskama.mcef.impl.MCEFModern"]}', verifier)
        self.assertIn('assert len(mcef_jars) == 1', verifier)


if __name__ == "__main__":
    unittest.main()
