"""Source wiring only. Java clock/layout checks and external game driver are separate evidence."""
from pathlib import Path
import json
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / 'unknown-nova/Spectre-26.2'
JAVA = MODULE / 'src/main/java'


class ProgressHudContracts(unittest.TestCase):
    def test_single_registered_module_actions_and_mascot(self):
        source = (JAVA / 'net/spectre/client/module/impl/client/ProgressHudModule.java').read_text()
        self.assertIn('implements HudOverlayProvider', source)
        self.assertIn('ModuleCategory.DONUT', source)
        self.assertIn('LICENSE_donut', source)
        for i in range(1, 4):
            for action in ('start', 'pause', 'reset'):
                self.assertIn(f'addSetting("{action}-{i}", new ActionSetting(', source)
            self.assertIn(f'addSetting("duration-{i}"', source)
        provider = (JAVA / 'net/spectre/client/module/BuiltinModuleProvider.java').read_text()
        self.assertEqual(provider.count('new ProgressHudModule()'), 1)
        catalog = (JAVA / 'net/spectre/client/gui/ModuleMascotCatalog.java').read_text()
        self.assertIn('add("progress-hud",', catalog)
        data = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())
        entry = next(m for m in data['modules'] if m['id'] == 'progress-hud')
        self.assertEqual(len(entry['settings']), 20)
        self.assertIsNone(entry['key'])
        packaging = (ROOT / 'unknown-nova/tools/verify-release.py').read_text()
        self.assertIn('len(catalog["modules"]) == 120', packaging)
        self.assertIn('ProgressCountdown.class', packaging)
        self.assertIn('/gui/progress/ProgressChecks.class', packaging)

    def test_no_start_on_load_or_enable_no_network_or_automatic_discovery(self):
        source = (JAVA / 'net/spectre/client/module/impl/client/ProgressHudModule.java').read_text()
        self.assertIn('if (!isEnabled()) return;', source)
        self.assertIn('if (world != mc.level || player != mc.player) { pauseAll();', source)
        self.assertIn('protected void onDisable() { pauseAll(); world = null; player = null; }', source)
        for forbidden in ('Packet', 'sendCommand', 'sendChat', 'java.net', 'new Thread', 'Scheduled', 'Files.', 'getChunk'):
            self.assertNotIn(forbidden, source)
        enable = source.split('protected void onEnable()', 1)[1].split('protected void onDisable()', 1)[0]
        self.assertNotIn('.start()', enable)
        action = (JAVA / 'net/spectre/client/module/setting/ActionSetting.java').read_text()
        self.assertIn('protected void deserializeValue(JsonElement element) {\n   }', action)

    def test_pure_monotonic_timer_and_checks_task(self):
        source = (JAVA / 'net/spectre/client/gui/progress/ProgressCountdown.java').read_text()
        for text in ('LongSupplier clock', 'Math.max(1, Math.min(359999, value))', 'Math.min(remaining,',
                     'seconds * 1000L', 'remainingMillis(); running = false;', '(remainingMillis() + 999) / 1000'):
            self.assertIn(text, source)
        self.assertNotIn('net.minecraft', source)
        self.assertNotIn('System.currentTimeMillis', source)
        build = (MODULE / 'build.gradle').read_text()
        self.assertIn("tasks.named('check') { dependsOn 'progressChecks' }", build)
        self.assertIn("source fileTree('src/main/java/net/spectre/client/gui/progress')", build)

    def test_external_frame_probe_restores_callbacks_and_required_markers(self):
        source = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ProgressHudGameChecks.java').read_text()
        for text in ('ModuleRegistry.instancesOf(HudOverlayProvider.class).contains(module)',
                     'System.nanoTime() - started < 200_000_000L', 'getVtxCurrentIdx() != before',
                     'setOverlayRenderer(previousOverlay, previousWork)', 'if (previousOverlay != null) previousOverlay.run()',
                     'module.setEnabled(false)', 'entry.getKey().set(entry.getValue())'):
            self.assertIn(text, source)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'test -f Spectre-26.2/build/{directory}/progress-hud-game-pass.txt ||', workflow)
        harness = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/OfflineSmokeClient.java').read_text()
        self.assertLess(harness.index('if (!progressHud.tick()) return;'), harness.index('Path.of("offline-smoke-pass.txt")'))


    def test_editor_uses_vanilla_input_and_shared_preview_without_activation(self):
        screen = (JAVA / 'net/spectre/client/gui/ProgressHudEditorScreen.java').read_text()
        self.assertNotIn('ImGuiManager', screen)
        for forbidden in ('setEnabled(', '.start(', 'saveTimers(', 'restoreTimers('):
            self.assertNotIn(forbidden, screen)
        for text in ('super.mouseClicked(event, doubled)', 'event.modifiers() & 1',
                     'drag.cancel()', 'ModuleConfigStore.getInstance().save()',
                     'minecraft.gui.setScreen(parent)', 'module.renderEditorPreview(dl, w, h)',
                     'ProgressHudDrag.toPixels', 'addRenderableWidget(Button.builder'):
            self.assertIn(text, screen)
        renderer = (JAVA / 'net/spectre/client/gui/HudRenderer.java').read_text()
        self.assertIn('instanceof ProgressHudEditorScreen editor) { editor.renderPreview(); return; }', renderer)
        self.assertIn('instanceof ProgressHudEditorScreen) return true;', renderer)
        module = (JAVA / 'net/spectre/client/module/impl/client/ProgressHudModule.java').read_text()
        self.assertIn('addSetting("edit-position", new ActionSetting(', module)
        self.assertIn('new NumberSetting("X position", .5F, 0, 1));', module)
        self.assertIn('new NumberSetting("Y position", .12F, 0, 1));', module)

    def test_editor_pure_checks_and_game_fixture_are_required(self):
        checks = (MODULE / 'src/progressTest/java/net/spectre/client/gui/progress/ProgressChecks.java').read_text()
        self.assertIn('ProgressDragChecks.run();', checks)
        game = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ProgressHudGameChecks.java').read_text()
        for text in ('checkEditorInput()', 'HudRenderer.getInstance().hasWork()',
                     'HudRenderer.getInstance().render()', 'new KeyEvent(', 'new MouseButtonEvent('):
            self.assertIn(text, game)


    def test_editor_cancels_drag_on_observed_focus_loss_and_blocks_inactive_input(self):
        screen = (JAVA / 'net/spectre/client/gui/ProgressHudEditorScreen.java').read_text()
        self.assertIn('if (!minecraft.isWindowActive()) finishDrag();', screen)
        self.assertEqual(screen.count('if (!minecraft.isWindowActive()) { finishDrag(); return false; }'), 3)
        self.assertIn('drag.cancel(); setDragging(false);', screen)
        self.assertIn('if (wasDragging) save();', screen)
        self.assertIn('if (grabbed) setDragging(true);', screen)
        self.assertIn('if (!drag.dragging()) setDragging(false);', screen)

    def test_registered_glfw_route_and_native_resize_gate_existing_game_marker(self):
        game = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ProgressHudGameChecks.java').read_text()
        self.assertIn('new ProgressEditorGameChecks(mc, module)', game)
        self.assertLess(game.index('if (!editorInput.tick()) return false;'), game.index('System.out.println("PROGRESS_HUD_GAME: PASS'))
        self.assertIn('if (editorInput != null) editorInput.close();', game)
        helper = (MODULE / 'src/offlineSmokeTest/java/net/spectre/client/offline/ProgressEditorGameChecks.java').read_text()
        for text in ('GLFW.glfwSetKeyCallback(handle, null)', 'GLFW.glfwSetKeyCallback(handle, callback)',
                     'GLFW.GLFW_PRESS', 'GLFW.GLFW_RELEASE', 'GLFW.GLFW_MOD_SHIFT',
                     'GLFW.GLFW_KEY_TAB', 'GLFW.GLFW_KEY_ENTER', 'GLFW.GLFW_KEY_ESCAPE',
                     'GLFW.glfwSetWindowSize', 'focus(false)', 'focus(oldFocus)',
                     '!editor.isDragging()', 'module.remainingMillis(i) == paused[i]',
                     'editor.width == mc.getWindow().getGuiScaledWidth()', 'PROGRESS_EDITOR_INPUT: PASS'):
            self.assertIn(text, helper)
        self.assertNotIn('editor.keyPressed(', helper)
        self.assertNotIn('.free()', helper)
        workflow = (ROOT / '.github/workflows/build.yml').read_text()
        self.assertEqual(workflow.count('head -90 "$report"'), 2)
        for directory in ('offline-smoke-instance', 'production-offline-instance'):
            self.assertIn(f'{directory}/crash-reports/*-client.txt', workflow)
            self.assertIn(f'{directory}/crash-reports/*.txt', workflow)



    def test_all_catalogued_mascot_identities_have_executable_geometry_checks(self):
        import re
        catalog = (JAVA / 'net/spectre/client/gui/ModuleMascotCatalog.java').read_text()
        data = json.loads((ROOT / 'unknown-nova/docs/modules.json').read_text())
        catalog_ids = set(re.findall(r'add\("([^\"]+)"', catalog))
        self.assertTrue(catalog_ids <= {m['id'] for m in data['modules']})
        self.assertIn('progress-hud', catalog_ids)
        art = (JAVA / 'net/spectre/client/gui/ModuleMascotArt.java').read_text()
        self.assertIn('case "progress-hud"->', art)
        self.assertIn('default->throw new IllegalArgumentException', art)
        checks = (MODULE / 'src/workspaceTest/java/net/spectre/client/gui/workspace/MascotChecks.java').read_text()
        for text in ('ModuleMascotCatalog.all()', 'ModuleMascotArt.draw(canvas, entry.id()',
                     'rig.draw(canvas, entry.id()', 'Float.isFinite(value)', 'new boolean[]{false, true}'):
            self.assertIn(text, checks)
        entrypoint = (MODULE / 'src/workspaceTest/java/net/spectre/client/gui/workspace/WorkspaceChecks.java').read_text()
        self.assertIn('MascotChecks.run();', entrypoint)
        build = (MODULE / 'build.gradle').read_text()
        for name in ('GhostRig.java', 'GhostCloth.java', 'ModuleMascotCatalog.java', 'ModuleMascotArt.java'):
            self.assertIn("source files('src/main/java/net/spectre/client/gui/" + name if name == 'GhostRig.java'
                          else "'src/main/java/net/spectre/client/gui/" + name + "'", build)


if __name__ == '__main__':
    unittest.main()
