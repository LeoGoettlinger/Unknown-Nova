"""Source boundaries only; Java, native screen and integrated-world execution are separate."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]
CORE=ROOT/'core/src/main/java/dev/unknownnova/core/BindingCatalog.java'
FABRIC=ROOT/'fabric/src/main/java/dev/unknownnova/fabric'
class BindingToolsContracts(unittest.TestCase):
    def test_exact_metadata_conflicts_and_composed_search_are_immutable(self):
        source=CORE.read_text()
        for token in ['LIMIT=4096','List.copyOf(source)','e!=selected && e.bound() && e.token().equals(selected.token())','ALL, CONFLICTS, BOUND, UNBOUND','Normalizer.Form.NFKD','query.length()>128','Character::isISOControl','e.moduleId()!=null','counts.get(e.token())>1']:self.assertIn(token,source)
        for forbidden in ['Files.', 'KeyMapping', 'ClientModule', 'options.save', 'System.nanoTime']:self.assertNotIn(forbidden,source)
    def test_unbind_authorization_is_thread_owner_revision_bound_and_one_shot(self):
        source=CORE.read_text()
        for token in ['private Unbind(', 'plan.owner!=this','if(!plan.current())return false','plan.used=true;revision++','!used && owner.revision==revision','Wrong client thread','not unobservable rebind/restore between samples']:self.assertIn(token,source)
        adapter=(FABRIC/'ModuleBindings.java').read_text()
        clear=adapter.split('boolean unbind(')[1].split('ModuleBindings(ModuleRegistry')[0]
        for token in ['snapshot();if(!catalog.consume(captured))return false','mapping(captured.entry().moduleId())','selected.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN)','selected.setDown(false)','KeyMapping.resetMapping();worldChanged();snapshot();mc.options.save()']:self.assertIn(token,clear)
        for forbidden in ['modules.enable','modules.disable','profiles.', 'setClipboard']:self.assertNotIn(forbidden,clear)
        self.assertIn('key.equals(KeyMappingHelper.getBoundKeyOf(other))',adapter)
    def test_ui_uses_captured_full_wrapped_read_only_details_and_separate_clear_review(self):
        ui=(FABRIC/'ModuleBindingsScreen.java').read_text()
        for token in ['Modul-Tasten suchen','catalog.find(query,filter)','shownRevision!=bindings.snapshot().revision()','rowCurrent(capturedGeneration,revision,level,connection)','ValueReviewScreen.bindingConflicts','ValueReviewScreen.bindingClear','void removed(){generation++']:self.assertIn(token,ui)
        review=(FABRIC/'ValueReviewScreen.java').read_text()
        for token in ['peer.title()+" ["+peer.id()', '"Nova · Tastenkonflikte"', '"Belegung lösen"', 'bindings.snapshot();return plan.current() && lifecycle==registry.revision()', 'bindings.unbind(plan)']:self.assertIn(token,review)
        # Shared existing transaction screen supplies cancellation and full text pagination.
        for token in ['font.plainSubstrByWidth(rest','if(initialized && commit!=null)discard()','minecraft.level!=level','minecraft.getConnection()!=connection','!minecraft.isWindowActive()','void removed(){discard()']:self.assertIn(token,review)
        self.assertNotIn('.setKey(',ui)
    def test_executable_probes_cover_platform_persistence_stale_callbacks_and_non_replay(self):
        core=(ROOT/'core/src/test/java/dev/unknownnova/core/CoreContracts.java').read_text()
        for token in ['bindingCatalogContracts();','mask<4096','foreign.consume(plan)','!model.consume(aba)']:self.assertIn(token,core)
        native=(ROOT/'fabric/src/smoke/java/dev/unknownnova/fabric/FoundationSmoke.java').read_text()
        world=(ROOT/'fabric/src/worldSmoke/java/dev/unknownnova/fabric/WorldInventorySmoke.java').read_text()
        self.assertIn('UNKNOWN_NOVA_BINDING_TOOLS_SCREEN_PASS',native)
        for token in ['testBindingTools();','UNKNOWN_NOVA_BINDING_TOOLS_WORLD_PASS','explicit clear persists unbound mapping through Vanilla options save','observed rebind-and-restore ABA rejects captured unbind','actual dimension transition invalidates pending native binding clear','confirmed clear drains queued peer presses']:self.assertIn(token,world)
        self.assertNotIn('modules().tick()',world)
