"""Production launch wiring contracts, not a substitute for the CI game run."""
import json
from pathlib import Path
import shutil
import subprocess
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / "unknown-nova/Spectre-26.2"


class ProductionSmokeContracts(unittest.TestCase):
    def test_driver_is_a_separate_mod_with_dependency_on_nova(self):
        metadata = json.loads((MODULE / "src/productionSmoke/resources/fabric.mod.json").read_text())
        self.assertEqual(metadata["id"], "unknown-nova-offline-harness")
        self.assertEqual(metadata["depends"]["unknown-nova"], "0.1.0-dev+mc26.2")
        self.assertEqual(metadata["entrypoints"], {"client": ["net.spectre.client.offline.OfflineSmokeClient"]})
        production = json.loads((MODULE / "src/main/resources/fabric.mod.json").read_text())
        self.assertNotIn("OfflineSmoke", json.dumps(production))

    def test_production_launch_uses_downloaded_jar_not_main_output(self):
        build = (MODULE / "build.gradle").read_text().split("if (project.hasProperty('productionOfflineSmoke'))", 1)[1]
        self.assertIn("net.fabricmc.loom.task.prod.ClientProductionRunTask", build)
        self.assertIn("mods.setFrom(productionInput, harnessJar, configurations.productionSmokeMods)", build)
        self.assertIn("production-input/Spectre-26.2/build/libs/unknown-nova-${version}.jar", build)
        self.assertNotIn("sourceSets.main.java.srcDir", build)
        self.assertNotIn("sourceSets.main.output", build)
        self.assertIn("resources.setSrcDirs(['src/productionSmoke/resources'])", build)
        self.assertIn("-Dfabric.development=false", build)
        self.assertIn("outputs.upToDateWhen { false }", build)
        self.assertIn("doFirst {", build)
        self.assertIn("throw new StopExecutionException", build)

    def test_harness_asserts_mode_origin_and_digest_before_success(self):
        driver = (MODULE / "src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java").read_text()
        self.assertIn('if (Boolean.getBoolean("unknownnova.productionSmoke")) verifyProductionOrigin()', driver)
        for required in ('loader.isDevelopmentEnvironment()', 'nova.getOrigin().getPaths()',
                         'paths.getFirst().toRealPath().equals(expected)', 'unknownnova.expectedSha256',
                         'MessageDigest.getInstance("SHA-256")', ' + provenance + '):
            self.assertIn(required, driver)
        self.assertLess(driver.index("verifyProductionOrigin();"), driver.index("ClientTickEvents.END_CLIENT_TICK.register"))

    def test_workflow_consumes_and_verifies_build_job_artifact(self):
        workflow = (ROOT / ".github/workflows/build.yml").read_text().split("  production-offline-smoke:", 1)[1]
        self.assertIn("needs: build", workflow)
        self.assertIn("actions/download-artifact@v4", workflow)
        self.assertIn("name: unknown-nova-development-client", workflow)
        self.assertIn("sha256sum -c ../../../dist/SHA256SUMS.txt", workflow)
        self.assertIn("-PprepareProductionSmoke", workflow)
        self.assertIn("name: unknown-nova-production-offline-evidence", workflow)
        self.assertNotIn("-PofflineSmokeTest", workflow)

    def test_production_isolation_shell_and_marker_are_mandatory(self):
        workflow = (ROOT / ".github/workflows/build.yml").read_text().split("  production-offline-smoke:", 1)[1]
        script = "          # Fresh configuration:" + workflow.split("          # Fresh configuration:", 1)[1].split("      - uses:", 1)[0]
        if shutil.which("bash"):
            checked = subprocess.run(["bash", "-n"], input=script, text=True, capture_output=True)
            self.assertEqual(checked.returncode, 0, checked.stderr)
        for required in ("unshare --net", "ip -o link show", 'exec setpriv --reuid="$1"',
                         "--offline --no-daemon -PproductionOfflineSmoke", "Game exited without smoke pass marker",
                         "production-offline-instance/config/unknown-nova/media/runtime"):
            self.assertIn(required, script)


if __name__ == "__main__":
    unittest.main()
