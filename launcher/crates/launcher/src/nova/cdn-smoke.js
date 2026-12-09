async function (phase) {
  if (window.__novaCdnStarted || document.querySelector('.shell')?.dataset.ready !== 'true' ||
      document.body.innerText.includes('Design-Vorschau im Browser')) return;
  window.__novaCdnStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (value, message) => { if (!value) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-cdn-smoke', payload: {phase, ...payload}});
  try {
    const initial = await invoke('nova_status');
    assert(!initial.installed && !initial.account, 'CDN test must not install/run a client or use an account');
    assert(initial.settings.offline_mode === (phase === 'cdn-restore'), 'CDN test offline settings mismatch');
    const archivePath = `${initial.data_path}/download.mrpack`;
    let preview = await invoke('nova_mrpack_preview', {archivePath});
    assert(!preview.has_overrides && preview.files.length === 1 && preview.files[0].file === 'Cdn-Sodium.jar', 'Unexpected live CDN fixture');
    const before = await invoke('nova_modpack_status');
    assert(before.pack.mods.length === 0 && before.files.every(row => !row.enabled), 'CDN fixture unexpectedly activated');
    if (phase === 'cdn-fetch') {
      assert(preview.blocked && preview.files[0].downloadable && !preview.files[0].artifact, 'CDN test must begin with a missing JAR');
      const request = {archivePath, sourceSha256: preview.source_sha256, files: ['Cdn-Sodium.jar'], consent: true};
      let rejected = false;
      try { await invoke('nova_mrpack_download', {...request, consent: false}); } catch (e) { rejected = String(e).includes('Zustimmung'); }
      assert(rejected, 'Live CDN request accepted without consent');
      preview = await invoke('nova_mrpack_download', request);
      assert(!preview.blocked && preview.files[0].artifact && !preview.files[0].downloadable, 'Real CDN download did not verify/publish');
      rejected = false;
      try { await invoke('nova_mrpack_download', request); } catch (e) { rejected = String(e).includes('Datei'); }
      assert(rejected, 'Repeated live download overwrote an existing JAR');
      await invoke('nova_settings', {value: {...initial.settings, offline_mode: true}});
    } else {
      assert(!preview.blocked && preview.files[0].artifact && !preview.files[0].downloadable, 'CDN JAR did not survive restart');
      for (const [name, args] of [
        ['nova_modrinth_search', {query: 'sodium', consent: true}], ['nova_modrinth_versions', {projectId: 'AANobbMI', consent: true}], ['nova_modrinth_prepare', {projectId: 'AANobbMI', versionId: 'Version1', sourceSha256: '0'.repeat(64), acknowledgeDependencies: true, consent: true}], ['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}],
        ['nova_update_launcher', {}], ['nova_mrpack_download', {archivePath, sourceSha256: preview.source_sha256, files: ['Cdn-Sodium.jar'], consent: true}],
      ]) {
        let blocked = false;
        try { await invoke(name, args); } catch (e) { blocked = String(e).includes('Offline-Modus aktiv'); }
        assert(blocked, `CDN offline restart gate failed: ${name}`);
      }
    }
    const after = await invoke('nova_modpack_status');
    assert(after.pack.mods.length === 0 && after.files.length === 1 && after.files[0].enabled === false && !after.files[0].changed, 'CDN download automatically activated or changed a JAR');
    await report({initial, status: await invoke('nova_status'), artifact: preview.files[0].artifact,
      source_sha256: preview.source_sha256, download_checked: true, inactive: true,
      offline_commands_blocked: phase === 'cdn-restore' ? 9 : 0});
  } catch (e) { await report({error: String(e)}); }
}
