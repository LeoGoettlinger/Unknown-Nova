import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile,access} from 'node:fs/promises';
const source=async name=>readFile(new URL('../src/'+name,import.meta.url),'utf8');
test('the production app actually mounts the supplied LiquidLauncher Window/MainScreen tree',async()=>{
 assert.match(await source('App.svelte'),/import Window from "\.\/lib\/Window.svelte"/);
 const window=await source('lib/Window.svelte');assert.match(window,/<MainScreen /);assert.match(window,/<LoginScreen /);assert.match(window,/createNovaLauncher/);
 const main=await source('lib/main/MainScreen.svelte');for(const name of ['VerticalFlexWrapper','MainHeader','ContentWrapper','LaunchArea','NewsArea','Settings','ClientLog'])assert.match(main,new RegExp('<'+name+'[\\s>]'));
 await assert.rejects(access(new URL('../src/NovaWorkspace.svelte',import.meta.url)));await assert.rejects(access(new URL('../src/workspace.css',import.meta.url)));
});
test('active client views have Nova branding and no donor API/premium/avatar/log-upload connections',async()=>{
 for(const name of ['lib/Window.svelte','lib/main/MainScreen.svelte','lib/main/LaunchArea.svelte','lib/main/Account.svelte','lib/main/news/NewsArea.svelte','lib/main/news/News.svelte','lib/main/settings/Settings.svelte','lib/login/loginmodal/LoginModal.svelte','lib/main/log/ClientLog.svelte','lib/nova-launcher.js']){
  const s=await source(name);assert.doesNotMatch(s,/https:\/\/(?:api|avatar|logs)\.liquidbounce\.net|request_build|run_client|client_account|fetch_blog_posts|login_microsoft_webview|PremiumSettings/);
 }
 assert.match(await source('lib/common/Logo.svelte'),/src="\/nova.png"/);
 assert.doesNotMatch(await source('lib/main/LaunchArea.svelte'),/@html/);
});
test('new client settings retain native install, repair and verification commands, not a Gradle or LiquidBounce launcher',async()=>{
 const adapter=await source('lib/nova-launcher.js');for(const command of ['nova_install','nova_play','nova_stop','nova_verify_files','nova_repair','nova_settings','nova_offline_profile','nova_login'])assert.ok(adapter.includes(command));
 assert.doesNotMatch(adapter,/fetch\(|runClient|run_client|request_build/);
 const mods=await source('lib/main/settings/ModsSettings.svelte');assert.match(mods,/nova_modrinth_search/);assert.match(mods,/nova_mrpack_preview/);assert.doesNotMatch(mods,/<aside|class="shell"|page === 'home'|<NovaWorkspace/);
});
test('keyboard and privacy protections are part of the active upstream adaptation',async()=>{
 assert.match(await source('lib/common/VerticalFlexWrapper.svelte'),/inert=/);
 assert.match(await source('lib/settings/SettingsContainer.svelte'),/aria-modal="true"/);
 assert.match(await source('lib/modal-focus.js'),/Escape/);
 assert.match(await source('lib/main/log/ClientLog.svelte'),/kein Log-Upload/);
 assert.match(await source('app.css'),/:focus-visible/);
 assert.doesNotMatch(await source('lib/settings/ToggleSetting.svelte'),/display: none/);
});
