"""Offline source/inventory contracts; not a substitute for game/UI execution."""
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
import zipfile
ROOT=Path(__file__).resolve().parents[3]
FABRIC=ROOT/'unknown-nova/fabric/src'
spec=importlib.util.spec_from_file_location('raven_audit',ROOT/'unknown-nova/tools/audit-raven.py')
audit=importlib.util.module_from_spec(spec);spec.loader.exec_module(audit)

class RavenDisplayContracts(unittest.TestCase):
    def test_historical_inventory_survives_explicit_archive_retirement(self):
        result=json.loads((ROOT/'provenance/raven-audit.json').read_text())
        self.assertFalse((ROOT/'raven-bS-master.zip').exists())
        retired=json.loads((ROOT/'provenance/raven-retirement.json').read_text())
        self.assertEqual(retired['archive_sha256'],result['archive_sha256'])
        self.assertEqual(retired['status'],'removed from current tree; historical audit only')
        self.assertEqual(len(result['modules']),120)
        self.assertEqual(result['license_files'],[])
        self.assertTrue(all(len(m['sha256'])==64 for m in result['modules']))
        self.assertTrue(any(m['status']=='pending; not ported' for m in result['modules']))
        shader=next(m for m in result['modules'] if m['path'].endswith('/render/Saturation.java'))
        self.assertIsNone(shader['nova_id'])
        self.assertEqual(set(m['nova_id'] for m in result['modules'] if m['nova_id']),{'sprint','auto-tool','player-esp','status-hud','tnt-timer','break-progress'})
    def test_unsafe_archive_paths_are_rejected_without_extraction(self):
        with tempfile.TemporaryDirectory() as directory:
            path=Path(directory)/'input.zip'
            for name in ('../escape.java','/absolute.java','a/../../escape.java','a\\escape.java'):
                with zipfile.ZipFile(path,'w') as archive:archive.writestr(name,'untrusted archive content')
                with self.assertRaises(ValueError):audit.inventory(path)
            self.assertEqual(list(Path(directory).iterdir()),[path])
    def test_passive_bounded_lifecycle_and_shared_render_path_are_explicit(self):
        source=(FABRIC/'main/java/dev/unknownnova/fabric/TelemetryModules.java').read_text()
        for snippet in ('reads<ENTITY_BUDGET','reads++','entity.level()!=mc.level','HudRules.near','iterator.hasNext()','Suchlimit 256','finally{g.disableScissor();}','VanillaHudElements.CHAT','getFuse()','getDestroyStage()','isDestroying()','isCreative()','isSpectator()'):
            self.assertIn(snippet,source)
        for forbidden in ('setHealth(','setSprinting(','setDamageValue(','destroyBlock(','sendCommand(','sendUnsignedCommand(','getChunk(','setRemainingFireTicks(','Thread(','new Socket','http://','https://'):
            self.assertNotIn(forbidden,source)
        bootstrap=(FABRIC/'main/java/dev/unknownnova/fabric/NovaClient.java').read_text()
        self.assertIn('telemetry.worldChanged()',bootstrap)
        adapter=(FABRIC/'main/java/dev/unknownnova/fabric/UtilityModules.java').read_text()
        self.assertIn('FeatureRules.entityTarget',adapter)
        self.assertNotIn('setGlowingTag',adapter)
        self.assertNotIn('setSharedFlag',adapter)
    def test_actual_world_and_native_probes_cover_adapters_not_just_policy(self):
        world=(FABRIC/'worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        native=(FABRIC/'smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        for marker in ('UNKNOWN_NOVA_RAVEN_WORLD_PASS','options.keyAttack','minecraft:tnt','minecraft:cow','minecraft:item','isCurrentlyGlowing()','getFuse()','getActiveEffects()','actual disconnect clears telemetry data','both telemetry cards inherit vanilla F1 hide conditions'):
            self.assertIn(marker,world)
        for marker in ('UNKNOWN_NOVA_RAVEN_SCREEN_PASS','TelemetryModules.IDS','raven-combined-display-settings','twenty-seven themed screens'):
            self.assertIn(marker,native)

if __name__=='__main__':unittest.main()
