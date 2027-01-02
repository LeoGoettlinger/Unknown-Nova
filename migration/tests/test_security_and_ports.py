"""Wiring/provenance boundaries. Behavioral security fixtures run as actual Java in Gradle securityChecks."""
import hashlib
import importlib.util
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT/'unknown-nova/Spectre-26.2/src/main/java/net/spectre/client'


class SecurityAndPortContracts(unittest.TestCase):
    def test_credentials_reach_only_the_allowlisted_production_codec(self):
        for source,kind in [('account/Accounts.java','account'),('proxy/Proxies.java','proxy')]:
            code=(JAVA/source).read_text()
            save=code[code.index('   private void save()'):]
            self.assertIn('CredentialMetadata.'+kind+'(',save)
            self.assertIn('this.credentialFiles.write(',save)
            for secret in ['token','password','username']:
                self.assertNotIn('addProperty("'+secret+'"',save)
            self.assertIn('version < 1 || version > CONFIG_VERSION',code)
            self.assertIn('CONFIG_VERSION = 3',code)
            self.assertIn('this.credentialFiles.read(',code)
            self.assertNotIn('setAside(',code)  # Do not rename/erase a user's legacy credential file.
        self.assertIn('PrivacyPolicy.persistAccount(type.name()', (JAVA/'account/Accounts.java').read_text())
        self.assertIn('proxy.password = string(json, "password")', (JAVA/'proxy/Proxies.java').read_text())

    def test_old_spectre_writable_roots_are_not_used_or_auto_imported(self):
        for path in JAVA.rglob('*.java'):
            code=path.read_text()
            self.assertNotRegex(code,r'getConfigDir\(\)\.resolve\("spectre(?:/|"\))',str(path))
            self.assertNotIn('getGameDir().resolve("spectre/',code,str(path))
        self.assertIn('"unknown-nova"',(JAVA/'security/NovaPaths.java').read_text())
        self.assertIn('Proxies.get().storageStatus()',(JAVA/'gui/mainmenu/ConnectionsPanel.java').read_text())
        self.assertIn('PrivacyPolicy.ACCOUNT_NOTICE',(JAVA/'account/Accounts.java').read_text())

    def test_optional_services_honor_explicit_disable_before_initializing(self):
        addon=(JAVA/'addon/AddonManager.java').read_text()
        self.assertLess(addon.index('PrivacyPolicy.allowAddons()'),addon.index('List<SpectreAddon> loaded = create()'))
        browser=(JAVA/'media/MediaRuntime.java').read_text()
        self.assertLess(browser.index('PrivacyPolicy.allowBrowser()'),browser.index('new CefAppBuilder()'))
        self.assertIn('new BooleanSetting("Lyrics Online", false)',(JAVA/'module/impl/client/SpotifyHudModule.java').read_text())
        self.assertIn('private volatile boolean online = false',(JAVA/'util/spotify/LyricsService.java').read_text())

    def test_auth_body_and_destinations_are_restricted_and_errors_do_not_echo_provider_text(self):
        http=(JAVA/'account/AuthHttp.java').read_text()
        self.assertIn('followRedirects(Redirect.NEVER)',http)
        self.assertIn('new net.spectre.client.security.LimitedBody',http)
        self.assertNotIn('BodyHandlers.ofString',http)
        self.assertIn('AuthEndpoints.request(url)',http)
        microsoft=(JAVA/'account/MicrosoftLogin.java').read_text()
        self.assertIn('AuthEndpoints.devicePage(uri)',microsoft)
        self.assertIn('AuthEndpoints.userCode(userCode)',microsoft)
        self.assertNotIn('reply.text("error_description")',microsoft)
        self.assertNotIn('reply.text("errorMessage")',microsoft)
        self.assertIn('MsaToken[redacted]',microsoft)
        self.assertIn('Credentials[redacted]',(JAVA/'account/Credentials.java').read_text())

    def test_every_mcef_source_is_pinned_hardened_and_retains_license(self):
        vendor=ROOT/'unknown-nova/ports/vendor'
        record=json.loads((vendor/'SOURCE.json').read_text())
        self.assertEqual(set(record['sources']),{'26.2','26.3','26.4.1'})
        for target,entry in record['sources'].items():
            self.assertRegex(entry['revision'],r'^[a-f0-9]{40}$')
            base=vendor/('mcef-'+target)
            self.assertTrue((base/'LICENSE').is_file())
            self.assertGreaterEqual(len(entry['files']),10)
            for name,digest in entry['adapted_files'].items():
                self.assertEqual(hashlib.sha256((base/name).read_bytes()).hexdigest(),digest)
            impl=(base/'src/main/java/net/dimaskama/mcef/impl/MCEFApiImpl.java').read_text()
            self.assertNotIn('--disable-web-security',impl)
            self.assertIn('Boolean.getBoolean("unknownnova.disableBrowser")',impl)
            self.assertIn('resolve("unknown-nova")',(base/'src/main/java/net/dimaskama/mcef/impl/MCEFModern.java').read_text())
        baseline=(ROOT/'unknown-nova/Spectre-26.2/build.gradle').read_text()
        self.assertIn("include(project(':MCEF-26.2'))",baseline)
        self.assertNotIn('include(\'net.dimaskama:mcef-modern:',baseline)
        self.assertIn("'securityChecks', 'credentialMetadataChecks'",baseline)

    def test_newer_target_ports_require_explicit_experimental_flag_not_silent_fallback(self):
        path=ROOT/'unknown-nova/tools/build-target.py'
        spec=importlib.util.spec_from_file_location('build_target_security',path)
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        self.assertEqual(module.project_for('26.2'),'Spectre-26.2')
        for target in ['26.3','26.4.1']:
            with self.assertRaises(ValueError):module.project_for(target)
            self.assertEqual(module.project_for(target,experimental=True),'Spectre-'+target)
            result=subprocess.run([sys.executable,str(path),'--target',target,'--experimental','--plan'],capture_output=True,text=True)
            self.assertEqual(result.returncode,0)
            plan=json.loads(result.stdout);self.assertTrue(plan['experimental']);self.assertFalse(plan['executed'])
            self.assertEqual(plan['build_root'],'ports')
            self.assertEqual(plan['command'][-1],':Spectre-'+target+':build')
        with self.assertRaises(ValueError):module.project_for('../26.2',experimental=True)

    def test_target_specific_source_builds_do_not_embed_foreign_target_browser_jars(self):
        for target,api in [('26.3','0.170.0+26.3'),('26.4.1','0.170.1+26.4.1')]:
            path=ROOT/'unknown-nova/ports'/('Spectre-'+target)/'build.gradle'
            self.assertIn("minecraftTarget = '"+target+"'",path.read_text())
            self.assertIn("fabricApiTarget = '"+api+"'",path.read_text())
        spectre=(ROOT/'unknown-nova/ports/spectre-candidate.gradle').read_text()
        self.assertIn('minecraft "com.mojang:minecraft:${minecraftTarget}"',spectre)
        self.assertIn('include(project(":MCEF-${minecraftTarget}"))',spectre)
        self.assertIn('json.depends.minecraft = "=${minecraftTarget}"',spectre)
        mcef=(ROOT/'unknown-nova/ports/mcef-candidate.gradle').read_text()
        self.assertIn('json.depends.minecraft = "=${minecraftTarget}"',mcef)
        self.assertNotIn('maven-publish',mcef)
        config=json.loads((ROOT/'unknown-nova/nova-targets.json').read_text())
        self.assertFalse(config['release_accepted'])
        for target in ['26.3','26.4.1']:self.assertEqual(config['targets'][target]['state'],'port-in-progress')

    def test_render_pipeline_migrations_are_target_specific_not_assumed_from_donors(self):
        path=ROOT/'unknown-nova/tools/prepare-port-sources.py'
        spec=importlib.util.spec_from_file_location('port_api_rules',path)
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        config=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
        source='import com.mojang.blaze3d.pipeline.RenderPipeline; import net.minecraft.client.renderer.RenderPipelines;'
        old=module.transform(source,module.replacements_for('26.3',config))
        new=module.transform(source,module.replacements_for('26.4.1',config))
        self.assertIn('com.mojang.renderpearl.api.pipeline.RenderPipeline;',old)
        self.assertIn('com.mojang.blaze3d.pipeline.RenderPipeline;',new)
        self.assertIn('net.minecraft.client.renderer.pipeline.RenderPipelines;',new)
        key='InputConstants.isKeyDown(mc.getWindow(), key.getValue())'
        self.assertEqual(module.transform(key,module.replacements_for('26.3',config)),'InputConstants.isKeyDown(key.getValue())')
        self.assertIn('com.mojang.blaze3d.opengl.GlTexture',module.replacements_for('26.3',config))
        self.assertNotIn('com.mojang.blaze3d.opengl.GlTexture',module.replacements_for('26.4.1',config))
        call='MinecraftServicesDiscoveryService.create(mc.getProxy(), net.minecraft.SharedConstants.getCurrentVersion().id())'
        self.assertEqual(module.transform(call,module.replacements_for('26.3',config)),'MinecraftServicesDiscoveryService.create(mc.getProxy())')
        self.assertEqual(module.transform(call,module.replacements_for('26.4.1',config)),call)
        with self.assertRaises(ValueError):module.replacements_for('26.4',config)

    def test_sdl_port_routes_real_events_and_keeps_legacy_config_ids(self):
        base=ROOT/'unknown-nova/ports/shared/src/main/java'
        platform=(base/'net/spectre/client/imgui/SdlPlatform.java').read_text()
        manager=(base/'net/spectre/client/imgui/ImGuiManager.java').read_text()
        routing=(base/'com/example/client/mixin/MixinSdlEvents.java').read_text()
        for contract in ['windowID() != windowId','SDL_EVENT_TEXT_INPUT','SDL_EVENT_WINDOW_FOCUS_LOST',
                         'SDL_StartTextInput','SDL_StopTextInput','SDL_DestroyCursor',
                         'SDL_GetClipboardText','SDL_SetClipboardText','SDL_MOUSEWHEEL_FLIPPED',
                         'io.setKeyEventNativeData(imguiKey, legacy, scan)', 'capture.accept(scan, down, key.repeat()']:
            self.assertIn(contract,platform)
        self.assertIn('SDL_PollEvent(Lorg/lwjgl/sdl/SDL_Event;)Z',routing)
        self.assertIn('while (original.call(event))',routing)
        self.assertNotIn('org.lwjgl.glfw',platform+manager+routing)
        self.assertIn('Vulkan renderer port is not complete',manager)
        self.assertIn('this.platform.restoreOwnedState()',manager)
        # Every renderer layer and inherited font/layout path is retained, not replaced by an empty GUI.
        for layer in ['stream','hud','active','toast','alert','overlay']:
            self.assertIn('this.'+layer+'Renderer.run()',manager)
        for method in ['loadFonts','rebuildFontsIfScaleChanged','iniPath','computeScale','GuiPalette.refresh()']:
            self.assertIn(method,manager)
        config=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
        self.assertEqual(set(config['additional_sources']), {
            'net/spectre/client/input/LegacyKeys.java', 'net/spectre/client/input/SdlInput.java',
            'net/spectre/client/imgui/SdlPlatform.java', 'com/example/client/mixin/MixinSdlEvents.java',
            'net/spectre/client/platform/NativeFileDialogs.java', 'net/spectre/client/platform/DesktopLinks.java',
            'net/spectre/client/media/MediaPixels.java',
            'net/spectre/client/module/impl/render/DisplayedClock.java',
            'com/example/client/mixin/MixinTimeChangerClockInstance.java',
            'net/spectre/client/util/seedscan/OreTargetRules.java'})
        build=(ROOT/'unknown-nova/ports/spectre-candidate.gradle').read_text()
        self.assertIn("mixins.client.add('MixinSdlEvents')",build)
        self.assertNotIn('lwjgl-glfw',build)
        self.assertIn('MixinSdlEvents',routing)
        spec=importlib.util.spec_from_file_location('sdl_contract_rules',ROOT/'unknown-nova/tools/prepare-port-sources.py')
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        for target in ['26.3','26.4.1']:
            rules=module.replacements_for(target,config)
            native_mouse='GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == 1'
            legacy_mouse='GLFW.glfwGetMouseButton(mc.getWindow().handle(), key - 1000) == 1'
            self.assertIn('nativeMouseDown',module.transform(native_mouse,rules))
            self.assertNotIn('nativeMouseDown',module.transform(legacy_mouse,rules))
            event=module.transform('new KeyEvent(event.key, event.scancode, event.mods)',rules)
            self.assertIn('LegacyKeys.scancode(event.key)',event)
            self.assertIn('LegacyKeys.nativeModifiers(event.mods)',event)
            self.assertIn('LegacyKeys.legacyMouseButton',module.transform('MouseInputEvent.dispatch(window, buttonInfo.button(), action, buttonInfo.modifiers())',rules))

    def test_newer_borderless_mixin_delegates_sdl_transitions_instead_of_using_old_glfw_fields(self):
        base=ROOT/'unknown-nova/ports/shared/src/main/java'
        mixin=(base/'com/example/client/mixin/MixinBorderlessWindow.java').read_text()
        control=(base/'net/spectre/client/gui/BorderlessFullscreen.java').read_text()
        for member in ['useBorderlessFullscreenWindow','applyFullscreen','applyWindowed','fullscreenRequested','borderlessFullscreen','setMode()']:
            self.assertIn(member,mixin)
        self.assertNotIn('GLFW.',mixin)
        self.assertNotIn('actuallyFullscreen',mixin)
        self.assertNotIn('.isFullscreen()',control)
        self.assertIn('spectre$isFullscreenRequested()',control)
        self.assertIn('NoInvLeakModule.wantsBorderless()',control)
        self.assertIn('if (cir.getReturnValueZ())',mixin)
        # Do not remove the required original mixin or edit baseline26.2 window/GUI code.
        resources=json.loads((ROOT/'unknown-nova/Spectre-26.2/src/main/resources/spectre.mixins.json').read_text())
        self.assertIn('MixinBorderlessWindow',resources['client'])
        self.assertTrue(resources['required'])

    def test_credentials_use_protection_facade_and_no_plaintext_or_colocated_key_fallback(self):
        protection=(JAVA/'security/ProtectedCredentialFiles.java').read_text()
        vault=(JAVA/'security/OsCredentialKeys.java').read_text()
        self.assertIn('Cipher.getInstance("AES/GCM/NoPadding")',protection)
        self.assertIn('new GCMParameterSpec(128, nonce)',protection)
        self.assertIn('keys.load(alias(path), false)',protection)
        self.assertIn('StorageProvider.getCredentialStorage(true, StorageProvider.SecureOption.REQUIRED)',vault)
        self.assertNotIn('SecureOption.PREFERRED',vault)
        self.assertNotIn('Files.write',vault)
        for path in ['account/Accounts.java','proxy/Proxies.java']:
            code=(JAVA/path).read_text()
            self.assertIn('if (migrate && !this.readOnly) this.save()',code)
            self.assertNotIn('LocalFiles.write(',code)
        for project in ['Spectre-26.2/build.gradle','ports/spectre-candidate.gradle','vault-tests/build.gradle']:
            code=(ROOT/'unknown-nova'/project).read_text()
            self.assertIn('com.microsoft:credential-secure-storage:1.0.0',code)
            self.assertIn('net.java.dev.jna:jna-platform:5.17.0',code)

    def test_build_diagnostic_helper_preserves_nonzero_exit_status(self):
        with tempfile.TemporaryDirectory() as temp:
            result=subprocess.run([sys.executable,str(ROOT/'unknown-nova/tools/run-build-check.py'),'--log',str(Path(temp)/'fixture.log'),'--',sys.executable,'-c','print("fixture error: % marker"); raise SystemExit(7)'],capture_output=True,text=True)
            self.assertEqual(result.returncode,7)
            self.assertIn('::error::',result.stdout);self.assertIn('%25 marker',result.stdout)

    def test_interaction_api_notice_survives_large_build_output(self):
        for marker in ['NOVA_INTERACTION_HOOK_API','NOVA_RENDER_EFFECTS_HOOK_API','NOVA_POST_EFFECTS_RUNTIME_API','NOVA_ATMOSPHERE_HOOK_API']:
            with self.subTest(marker=marker),tempfile.TemporaryDirectory() as temp:
                notice='::notice::'+marker+'=fixture:0:exact descriptor'
                result=subprocess.run([sys.executable,str(ROOT/'unknown-nova/tools/run-build-check.py'),'--log',str(Path(temp)/'fixture.log'),'--',sys.executable,'-c',
                    'print('+repr(notice)+'); print("normal build output\\n" * 2000)'],capture_output=True,text=True)
                self.assertEqual(result.returncode,0)
                self.assertIn(notice,result.stdout)

    def test_namespace_port_keeps_every_module_gui_source_and_original_source_bytes(self):
        path=ROOT/'unknown-nova/tools/prepare-port-sources.py'
        spec=importlib.util.spec_from_file_location('prepare_source_port',path)
        module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
        source=ROOT/'unknown-nova/Spectre-26.2/src/main/java'
        before={p.relative_to(source):p.read_bytes() for p in source.rglob('*.java')}
        config=json.loads((ROOT/'unknown-nova/ports/namespace-migrations.json').read_text())
        self.assertGreater(len(before),600)
        for target in ['26.3','26.4.1']:
            directory,count=module.prepare(target)
            actual={p.relative_to(directory):p.read_bytes() for p in directory.rglob('*.java')}
            additions={Path(name) for name in config.get('additional_sources',[])}
            self.assertEqual(set(actual),set(before)|additions);self.assertEqual(count,len(before)+len(additions))
            for name,original in before.items():
                overlay=ROOT/'unknown-nova/ports/shared/src/main/java'/name
                origin=overlay.read_bytes() if overlay.is_file() else original
                expected=module.transform_for_file(origin.decode(),target,name,config).encode()
                self.assertEqual(actual[name],expected,name)
            self.assertIn(b'com.mojang.renderpearl.api.textures.GpuTexture',actual[Path('net/spectre/client/gui/ItemIcons.java')])
            self.assertIn(Path('net/spectre/client/imgui/ImGuiManager.java'),actual)
        self.assertEqual(before,{p.relative_to(source):p.read_bytes() for p in source.rglob('*.java')})
        with self.assertRaises(ValueError):module.prepare('../Spectre-26.2')
