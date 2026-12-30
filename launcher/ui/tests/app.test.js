import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile, writeFile, unlink } from 'node:fs/promises';
import { compile } from 'svelte/compiler';
import { render } from 'svelte/server';
const source = await readFile(new URL('../src/App.svelte', import.meta.url), 'utf8');
const target = new URL('../src/.app-test.mjs', import.meta.url);
await writeFile(target, compile(source, { generate: 'server' }).js.code);
const App = (await import(target.href + '?test')).default;
await unlink(target);
test('browser preview is explicit and never simulates native actions', () => {
  const { body: html } = render(App);
  assert.match(html, /Design-Vorschau im Browser/);
  assert.match(html, /hier werden keine Aktionen simuliert/);
  assert.match(html, /disabled[^>]*>Spielen/);
  assert.doesNotMatch(html, /https:\/\/(?:api\.)?liquidbounce\.net/);
  assert.doesNotMatch(html, /type="password"/);
});
test('real native commands and minimal account scope are wired', () => {
  for (const name of ['nova_status','nova_login','nova_install','nova_play','nova_stop','nova_logout','nova_settings','nova_update_launcher']) assert.ok(source.includes(name));
  assert.ok(source.includes('remember = false'));
  assert.ok(source.includes('return () => { disposed = true;'));
  assert.ok(!source.includes('login_offline'));
});
test('remembered offline mode suppresses startup network and is exposed in settings', () => {
  assert.match(source, /bind:checked=\{preferences.offline_mode\}/);
  assert.match(source, /Offline-Modus merken/);
  assert.ok(source.includes('if (!preferences.offline_mode) try { await check(); }'));
  assert.ok(source.includes('!preferences.offline_mode && status.self_update_configured'));
  assert.ok(source.includes('play(preferences.offline_mode)'));
});
test('user actions wait for initialization while startup may acquire the action gate', () => {
  assert.ok(source.includes('if (!native || busy || (!initialized && !startup)) return;'));
  assert.ok(source.includes('}, true);'));
  assert.ok(source.includes('disabled={!native || !initialized || busy'));
  assert.ok(source.includes('data-ready={initialized}'));
});
test('local profiles remain available without the removed Inject workspace', () => {
  assert.match(source, /Konten & Profile/);
  assert.match(source, /nova_offline_profile/);
  assert.match(source, /Lokales Offline-Profil/);
  assert.match(source, /rememberLocal = false/);
  const { body: html } = render(App);
  assert.doesNotMatch(html, /Inject|data-page="inject"|Lokale Instanzen suchen/);
  assert.doesNotMatch(source, /nova_minecraft_processes|scanProcesses|selectedPid|page === 'inject'/);
  assert.doesNotMatch(source, /invoke\(['"](?:inject|attach_agent|kill_process)/);
});

test('navigation has accessible names, current page and a keyboard skip target', () => {
  const { body: html } = render(App);
  assert.match(html, /class="skip-link" href="#main-content"/);
  assert.match(html, /id="main-content" tabindex="-1"/);
  assert.match(html, /aria-current="page" aria-label="Spielen"/);
  assert.match(html, /aria-label="Konten und Profile: Nicht angemeldet"/);
  // Busy on the whole application defers live device codes/errors until after
  // login finishes, making the action impossible for some screenreader users.
  assert.doesNotMatch(html, /class="shell"[^>]*aria-busy/);
  assert.match(source, /catch \(e\) \{ failure = String\(e\); addLog\(failure\); \}/);
});

test('active UI exposes local modpacks, offline verification and distinct same-version repair', () => {
  for (const command of ['nova_modpack_status', 'nova_modpack_apply', 'nova_modpack_folder', 'nova_verify_files', 'nova_repair']) assert.ok(source.includes(command));
  assert.match(source, /Mods & Modpacks/);
  assert.match(source, /Kein vollständiger \.mrpack-Installer/);
  assert.match(source, /keine Kompatibilitätsgarantie/);
  assert.match(source, /keine Dateien heruntergeladen oder gelöscht/i);
  assert.doesNotMatch(source, /fetch\s*\(/); // Metadata requests use consent/offline-gated native commands.
});


test('library operations are explicit and removal has a separate confirmation step', () => {
  for (const command of ['nova_modpack_library_save', 'nova_modpack_library_load', 'nova_modpack_library_export', 'nova_modpack_library_remove']) assert.ok(source.includes(command));
  assert.match(source, /pendingPackRemoval = entry.id/);
  assert.match(source, /confirmed: true/);
  assert.match(source, /Entfernen bestätigen/);
  assert.match(source, /Ja, nur Bibliothekseintrag entfernen/);
  assert.match(source, /Kein[e]? JAR-Kopien/);
  assert.match(source, /pendingPackRemoval = null; modCatalog = value/);
});

test('mrpack preview is offline, separate from explicit activation and invalidated on path edits', () => {
  assert.match(source, /nova_mrpack_preview/);
  assert.match(source, /manifest: mrpackManifest\(mrPreview, mrOptional\)/);
  assert.match(source, /on:input=\{\(\) => \{ clearOverrides\(\); mrPreview = null; mrOptional = \{\}; mrDownloadSelection = \{\}; mrNetworkConsent = false; \}\}/);
  assert.match(source, /mrPreview.blocked/);
  assert.match(source, /keine Extraktion oder Konfigurationsübernahme/);
  assert.match(source, /Client-Overrides\/Index-ZIPs/);
});

test('CDN transfer is a separate consented action with cancellation, never automatic activation', () => {
  assert.match(source, /mrpackDownloadRequest\(mrPreview, mrDownloadSelection, mrNetworkConsent\)/);
  assert.match(source, /nova_mrpack_download/);
  assert.match(source, /Download abbrechen/);
  assert.match(source, /mrDownloading = false; mrNetworkConsent = false; mrDownloadSelection = \{\}; mrOptional = \{\}/);
  assert.match(source, /preferences.offline_mode \|\| !mrNetworkConsent/);
  const downloadAction = source.slice(source.indexOf('const downloadMrpack'), source.indexOf('const adoptMrpack'));
  assert.doesNotMatch(downloadAction, /nova_modpack_apply/);
});

test('override quarantine is an explicitly confirmed offline action, not pack download or activation', () => {
  const logic = source.slice(source.indexOf('function clearOverrides'), source.indexOf('const previewMrpack'));
  assert.match(logic, /nova_mrpack_overrides_preview/);
  assert.match(logic, /nova_mrpack_overrides_prepare/);
  assert.match(logic, /overrideRequest\(overridePreview, overrideConfirmed\)/);
  assert.doesNotMatch(logic, /nova_modpack_apply|nova_mrpack_download|require_network|fetch\(/);
  assert.match(source, /Keine Installation oder Aktivierung/);
});

test('isolated instances separate installation consent and persistent launch selection', () => {
  for (const command of ['nova_pack_instances', 'nova_pack_instance_options_preview', 'nova_pack_instance_options_install', 'nova_pack_instance_select']) assert.ok(source.includes(command));
  assert.match(source, /instanceConfirmed = false/);
  assert.match(source, /Isoliert installieren · nicht auswählen/);
  assert.match(source, /Optionale Clientmods sind standardmäßig abgewählt/);
  assert.match(source, /selectInstance\(null\)/);
});

test('full-content pack sources and transfers stay separate from install/selection with per-action consent', () => {
  for (const command of ['nova_pack_instance_sources', 'nova_pack_instance_download']) assert.ok(source.includes(command));
  assert.match(source, /instanceDownloadRequest\(instanceSources, instanceDownloads, instanceConsent\)/);
  assert.match(source, /instanceDownloads = \{\}; instanceConsent = false/);
  assert.match(source, /Packdownload abbrechen/);
  assert.match(source, /Ausgewählte Packdateien nur herunterladen & prüfen/);
});

test('optional selection clears plan and consent; install submits bound archive and exact plan pins', () => {
  assert.match(source, /instanceOptions = \{\}/);
  assert.match(source, /on:change=\{changeInstanceOptions\}/);
  assert.match(source, /function changeInstanceOptions\(\) \{ instancePlan = null; instanceConfirmed = false; instanceDownloads = \{\}; instanceConsent = false;/);
  assert.match(source, /instanceInstallRequest\(instancePlan, instanceSources, instanceOptions, instanceConfirmed\)/);
  assert.match(source, /instancePlan.plan_sha256/);
});

test('isolated pack UI explicitly accepts archives with or without client seed data', () => {
  assert.match(source,/mit oder ohne zulässige Client-Override-Daten/);
  assert.match(source,/Ohne Overrides ist ebenfalls eine eigene Instanz möglich/);
  assert.doesNotMatch(source,/mindestens eine zulässige Client-Override-Datei/);
});

test('catalog recovery is visible and start actions block unresolved selection without hiding default reset', () => {
  assert.match(source,/instances = null; instances = status.modpacks_supported === false/);
  assert.match(source,/: await invoke\('nova_pack_instances'\)/);
  assert.match(source,/instanceBlocked \? 'Auswahl prüfen'/);
  assert.match(source,/instances\.selection_error/);
  assert.match(source,/Instanzen benötigen Prüfung/);
  assert.match(source,/Keine Dateien werden gelöscht oder automatisch repariert/);
  assert.match(source,/Instanzliste neu prüfen/);
  assert.match(source,/instanceBlocked \|\| !status\?\.account/);
  assert.match(source,/selectInstance\(null\)/);
});

test('instance archival has explicit confirmation and cancellation, no default-instance archive or delete',()=>{
  for(const text of ['nova_pack_instance_archive','nova_pack_instance_restore','Archivierte Packinstanzen','Verschieben bestätigen','Abbrechen · nichts verschieben','Kein Backup auf einem anderen Datenträger']) assert.ok(source.includes(text));
  assert.match(source,/pendingInstanceArchive = null; instanceArchiveConfirmed = false; status =/);
  assert.match(source,/instanceBlocked \|\| instances\?\.selected === entry.id/);
  assert.ok(!source.includes('nova_pack_instance_delete'));
});

test('optional project suggestions reuse explicit metadata consent and leave download/activation separate',()=>{
  assert.match(source,/Optionale Projektvorschläge/);
  assert.match(source,/data-project-suggestion=\{suggestion.project_id\}/);
  assert.match(source,/on:click=\{\(\) => inspectSuggestion\(suggestion.project_id\)\}/);
  assert.match(source,/suggestionRequest\(projectId,modrinthConsent,preferences.offline_mode\)/);
  assert.match(source,/suggestionResult\(projectId,await invoke\('nova_modrinth_versions',request\)\)/);
  assert.match(source,/Keine Version vorausgewählt, keine JAR heruntergeladen oder aktiviert/);
});

test('saved collections are local, restored with explicit replacement confirmation and marked as unverified pins',()=>{
  for(const text of ['nova_modrinth_collection_list','nova_modrinth_collection_save','nova_modrinth_collection_load','nova_modrinth_collection_remove','Gespeicherte Sammlungen','Nur gespeicherte Pins geladen','Sammlungsaktion bestätigen','Abbrechen · Sammlung behalten']) assert.ok(source.includes(text));
  assert.match(source,/modrinthCollection=restoredCollection\(saved\)/);
  assert.match(source,/pendingSavedCollection = null; savedCollectionConfirmed = false/);
  assert.ok(!source.includes('Sitzungssammlung wird nicht dauerhaft gespeichert.'));
});


test('portable pin import/export keeps preview, edited text, confirmation and metadata-only storage separate',()=>{
  assert.match(source,/collectionImportPreview=null;collectionImportConfirmed=false;[\s\S]*?nova_modrinth_collection_import_preview/);
  assert.match(source,/on:input=\{\(\) => \{ collectionImportPreview=null;collectionImportConfirmed=false;/);
  assert.match(source,/collectionImportRequest\(collectionText,collectionImportPreview,collectionImportConfirmed\)/);
  const importer=source.slice(source.indexOf('  const importCollection ='),source.indexOf('  function chooseSavedCollection('));
  assert.match(importer,/nova_modrinth_collection_import/);
  assert.doesNotMatch(importer,/modrinthCollection=|modrinthConsent=|nova_mrpack_download|nova_modpack_apply/);
  assert.match(source,/JSON.stringify\(await invoke\('nova_modrinth_collection_load',\{id:entry.id\}\),null,2\)/);
});
