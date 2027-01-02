"""Port boundary/layout contracts. Native dialogs/GPU/gameplay acceptance is explicitly separate."""
import importlib.util
import json
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[2]
BASE=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
PORT=ROOT/'unknown-nova/ports/shared/src/main/java'


def without_method(text,start,end):
    begin=text.index(start); finish=text.index(end,begin)
    return text[:begin]+'/* native dialog method */\n'+text[finish:]


class MediaIntegrationContracts(unittest.TestCase):
    def test_existing_theme_proxy_gui_drawing_is_unchanged_outside_dialog_methods(self):
        for name,start,end in [
            ('net/spectre/client/gui/ThemeImages.java','   public void browseAsync()','   public Path takePendingImport()'),
            ('net/spectre/client/gui/mainmenu/ConnectionsPanel.java','   private void importFile()','   private void importFrom('),
        ]:
            original=without_method((BASE/name).read_text(),start,end)
            port=without_method((PORT/name).read_text(),start,end)
            for line in ['import org.lwjgl.util.tinyfd.TinyFileDialogs;\n','import org.lwjgl.PointerBuffer;\n']:
                original=original.replace(line,'');port=port.replace(line,'')
            self.assertEqual(original,port,name)
        theme=(PORT/'net/spectre/client/gui/ThemeImages.java').read_text()
        self.assertIn('"png;jpg;jpeg;gif"',theme)
        self.assertIn('if (path != null) this.pendingImport = path;',theme)
        proxy=(PORT/'net/spectre/client/gui/mainmenu/ConnectionsPanel.java').read_text()
        self.assertIn('if (path != null) this.importFrom(path)',proxy)

    def test_sdl_dialog_filter_and_callback_memory_live_until_native_completion(self):
        code=(PORT/'net/spectre/client/platform/NativeFileDialogs.java').read_text()
        for contract in ['SDL_ShowFileDialogWithProperties','SDL_FILEDIALOG_SAVEFILE','SDL_FILEDIALOG_OPENFILE',
                         'SDL_PROP_FILE_DIALOG_WINDOW_POINTER','SDL_PROP_FILE_DIALOG_TITLE_STRING',
                         'SDL_PROP_FILE_DIALOG_FILTERS_POINTER','SDL_PROP_FILE_DIALOG_LOCATION_STRING',
                         'private static final SDL_DialogFileCallback CALLBACK',
                         'ACTIVE.compareAndSet(request, null)','SDL_DestroyProperties(properties)',
                         'filters.free()','MemoryUtil.memGetAddress(files)',
                         'Minecraft.getInstance().execute(() -> launch','request.completed.accept(chosen)']:
            self.assertIn(contract,code)
        self.assertNotIn('MemoryStack',code)
        self.assertNotIn('new Thread(',code)
        self.assertNotIn('memFree(files)',code)
        self.assertNotIn('CALLBACK.free()',code)
        profile=(PORT/'net/spectre/client/gui/FileDialogs.java').read_text()
        self.assertIn('lastFolder = path.getParent()',profile)
        self.assertIn('if (!started) open = false',profile)
        self.assertIn('} catch (RuntimeException error) {\n            open = false;\n            return;',profile)

    def test_video_upload_uses_bounded_rgba_public_encoder_and_preserves_coalescing(self):
        code=(PORT/'net/spectre/client/media/VideoBrowser.java').read_text()
        self.assertNotIn('GlTexture',code)
        self.assertNotIn('GlStateManager',code)
        self.assertNotIn('org.lwjgl.opengl',code)
        for contract in ['MediaPixels.bgraToRgba','bytes.remaining()<size','pending.getAndSet(new Frame(',
                         'encoder.writeToTexture(texture,frame.bytes(),0,0,0,0,frame.width(),frame.height())',
                         'encoder.submit()','synchronized void upload()',
                         'synchronized void close()','MemoryUtil.memFree(frame.bytes())',
                         'if(view!=null){view.close()','if(texture!=null){texture.close()']:
            self.assertIn(contract,code)

    def test_pose_changes_are_only_quaternion_calls_not_matrix_transforms(self):
        spec=importlib.util.spec_from_file_location('media_port_rules',ROOT/'unknown-nova/tools/prepare-port-sources.py')
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        config=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
        for target in ['26.3','26.4.1']:
            rules=module.replacements_for(target,config)
            self.assertEqual(module.transform('pose.mulPose(Axis.YP.rotationDegrees(a))',rules),'pose.rotate(Axis.YP.rotationDegrees(a))')
            self.assertEqual(module.transform('stack.mulPose(ROTATION.rotationX(a))',rules),'stack.rotate(ROTATION.rotationX(a))')
            matrix='poses.mulPose(ChestRenderer.modelTransformation(facing))'
            self.assertEqual(module.transform(matrix,rules),matrix)
            self.assertIn('DesktopLinks.openUri(',module.transform('Util.getPlatform().openUri(code.directUri())',rules))
            self.assertEqual(module.transform('new OptionsScreen(this.screen, mc.options, false)',rules),'new OptionsScreen(this.screen, mc.options)')

    def test_platform_opener_uses_native_uri_not_shell_and_auth_provider_validation_is_retained(self):
        code=(PORT/'net/spectre/client/platform/DesktopLinks.java').read_text()
        self.assertIn('toAbsolutePath().normalize().toUri()',code)
        self.assertIn('uri.toASCIIString()',code)
        self.assertIn('SDL_OpenURL(encoded)',code)
        self.assertIn('Minecraft.getInstance().execute(',code)
        self.assertNotIn('ProcessBuilder',code)
        self.assertNotIn('Runtime.getRuntime()',code)
        self.assertIn('AuthEndpoints.devicePage(uri)',(BASE/'net/spectre/client/account/MicrosoftLogin.java').read_text())
        # Existing provider, token and credential-file code is not replaced by this integration port.
        self.assertFalse((PORT/'net/spectre/client/account/MicrosoftLogin.java').exists())
