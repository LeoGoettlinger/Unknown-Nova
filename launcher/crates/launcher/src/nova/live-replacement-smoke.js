async function (phase, pin) {
  if (window.__novaLiveReplacementStarted || document.querySelector('.shell')?.dataset.ready !== 'true' || document.body.innerText.includes('Design-Vorschau im Browser')) return;
  window.__novaLiveReplacementStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (v, m) => { if (!v) throw new Error(m); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-live-replacement-smoke', payload: {phase, ...payload}});
  const reject = async (name, args, message) => {
    let failed = false; try { await invoke(name, args); } catch (e) { failed = String(e).includes(message); }
    assert(failed, `Required rejection missing: ${name} ${message}`);
  };
  try {
    const initial = await invoke('nova_status'), forward = phase === 'live-replacement-forward';
    assert(!initial.account && !initial.installed && initial.settings.offline_mode === !forward, 'Wrong live replacement isolation/offline state');
    let downloads = null, updates = null;
    if (forward) {
      const baseline = await invoke('nova_modpack_status');
      assert(baseline.files.length === 1 && baseline.pack.mods.length === 1 && baseline.pack.mods[0].file === 'Other.jar', 'Test must start without downloaded jars/receipts');
      downloads = [];
      for (const entry of [pin.old, pin.new]) {
        await reject('nova_modrinth_versions', {projectId: pin.project_id, versionId: entry.version_id, consent: false}, 'Zustimmung');
        const catalog = await invoke('nova_modrinth_versions', {projectId: pin.project_id, versionId: entry.version_id, consent: true});
        const selected = catalog.versions[0];
        assert(catalog.project_id === pin.project_id && catalog.versions.length === 1 && catalog.title && catalog.license && selected.version.id === entry.version_id && selected.version.published === entry.published && selected.version.url === entry.url && selected.version.size === entry.size && selected.version.sha512 === entry.sha512, 'Exact API identity differs from independent pin');
        const draft = await invoke('nova_modrinth_prepare', {projectId: pin.project_id, versionId: entry.version_id, sourceSha256: selected.source_sha256, acknowledgeDependencies: true, consent: true});
        assert(draft.preview.files.length === 1 && draft.preview.files[0].file === entry.target && draft.preview.files[0].downloadable, 'Wrong draft/missing-file state');
        const request = {archivePath: draft.archive_path, sourceSha256: draft.preview.source_sha256, files: [entry.target], consent: true};
        await reject('nova_mrpack_download', {...request, consent: false}, 'Zustimmung');
        const completed = await invoke('nova_mrpack_download', request);
        assert(!completed.blocked && completed.files[0].artifact && !completed.files[0].downloadable, 'Real CDN download failed validation');
        await reject('nova_mrpack_download', request, 'Datei');
        assert(JSON.stringify((await invoke('nova_modpack_status')).pack) === JSON.stringify(baseline.pack), 'Download implicitly changed active selection');
        downloads.push({version_id: entry.version_id, metadata_sha256: selected.source_sha256, archive_path: draft.archive_path, source_sha256: draft.preview.source_sha256, artifact: completed.files[0].artifact});
      }
      updates = [];
      for (const entry of [pin.old, pin.new]) {
        await reject('nova_modrinth_updates', {files: [entry.target], consent: false}, 'Zustimmung');
        const checked = await invoke('nova_modrinth_updates', {files: [entry.target], consent: true});
        assert(checked.length === 1 && !checked[0].issue && checked[0].project_id === pin.project_id && checked[0].current_version_id === entry.version_id, 'API did not confirm original local file');
        updates.push(checked[0]);
      }
      assert(updates[0].candidates.some(c => c.version.id === pin.new.version_id), 'New independently pinned release missing from old-version candidates');
      await invoke('nova_settings', {value: {...initial.settings, offline_mode: true}});
      await invoke('nova_modpack_apply', {manifest: JSON.stringify({...baseline.pack, mods: [baseline.pack.mods[0], downloads[0].artifact]})});
    }
    const before = await invoke('nova_modpack_status');
    const expected = phase === 'live-replacement-rollback' ? pin.new.target : pin.old.target;
    assert(before.pack.name === 'Real replacement acceptance' && before.pack.mods.length === 2 && before.pack.mods[0].file === 'Other.jar' && before.pack.mods[1].file === expected, 'Persisted selection lost unrelated mod/order');
    let backup = null;
    if (phase !== 'live-replacement-restore') {
      const oldFile = forward ? pin.old.target : pin.new.target, newFile = forward ? pin.new.target : pin.old.target;
      const preview = await invoke('nova_modrinth_replacement_preview', {oldFile, newFile});
      assert(JSON.stringify((await invoke('nova_modpack_status')).pack) === JSON.stringify(before.pack), 'Preview mutated active selection');
      const args = {oldFile, newFile, sourceSha256: preview.source_sha256, confirmed: true};
      await reject('nova_modrinth_replacement_apply', {...args, confirmed: false}, 'bestätigen');
      await reject('nova_modrinth_replacement_apply', {...args, sourceSha256: '0'.repeat(64)}, 'Vorschau verändert');
      const result = await invoke('nova_modrinth_replacement_apply', args);
      backup = result.backup_id;
      assert(JSON.stringify(JSON.parse(await invoke('nova_modpack_library_export', {id: backup}))) === JSON.stringify(before.pack), 'Backup differs from original selection');
      await reject('nova_modrinth_replacement_apply', args, 'nicht exakt aktiv');
    }
    for (const [name, args] of [
      ['nova_modrinth_updates', {files: [pin.old.target], consent: true}], ['nova_modrinth_prepare_set', {selections: [], consent: true}],
      ['nova_modrinth_search', {query: 'sodium', consent: true}], ['nova_modrinth_versions', {projectId: pin.project_id, consent: true}],
      ['nova_modrinth_prepare', {projectId: pin.project_id, versionId: pin.old.version_id, sourceSha256: '0'.repeat(64), acknowledgeDependencies: true, consent: true}],
      ['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}], ['nova_update_launcher', {}],
      ['nova_pack_instance_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: ['Blocked.jar'], consent: true}], ['nova_mrpack_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: [pin.new.target], consent: true}],
    ]) await reject(name, args, 'Offline-Modus aktiv');
    const after = await invoke('nova_modpack_status'), origins = await invoke('nova_modrinth_local');
    assert(after.files.length === 3 && after.files.every(r => !r.changed) && after.files.filter(r => r.enabled).length === 2, 'JARs changed/deleted or wrong activation');
    for (const entry of [pin.old, pin.new]) assert(origins.some(r => r.artifact.file === entry.target && !r.issue && r.source?.version_id === entry.version_id && r.source?.project_id === pin.project_id), 'Local receipt missing after switch');
    await report({initial, status: await invoke('nova_status'), before: before.pack, after: after.pack, backup_id: backup, downloads, updates, live_downloads: true, replacement_checked: true, offline_commands_blocked: 12, mod_executed: false});
  } catch (e) { await report({error: String(e)}); }
}
