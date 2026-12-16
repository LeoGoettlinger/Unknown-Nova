async function (phase) {
  if (window.__novaReplacementStarted || document.querySelector('.shell')?.dataset.ready !== 'true' || document.body.innerText.includes('Design-Vorschau im Browser')) return;
  window.__novaReplacementStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (v, m) => { if (!v) throw new Error(m); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-replacement-smoke', payload: {phase, ...payload}});
  try {
    const status = await invoke('nova_status');
    assert(status.settings.offline_mode && !status.account && !status.installed, 'Must be offline isolated fixture, no account/game');
    const initial = await invoke('nova_modpack_status');
    const forward = phase === 'replacement-forward';
    const oldFile = forward ? 'Old.jar' : 'New.jar', newFile = forward ? 'New.jar' : 'Old.jar';
    const expected = phase === 'replacement-rollback' ? 'New.jar' : 'Old.jar';
    assert(initial.pack.name === 'Replacement fixture' && initial.pack.mods.length === 2 && initial.pack.mods[0].file === 'Other.jar' && initial.pack.mods[1].file === expected, 'Wrong persisted selection/order');
    let backup = null;
    if (phase !== 'replacement-restore') {
      const reject = async (name, args, message) => {
        let failed = false; try { await invoke(name, args); } catch (e) { failed = String(e).includes(message); }
        assert(failed, `Required rejection missing: ${name} ${message}`);
      };
      for (const target of ['Alias.jar', 'Duplicate.jar', 'OtherProject.jar', 'SameVersion.jar', 'Missing.jar']) {
        await reject('nova_modrinth_replacement_preview', {oldFile, newFile: target}, '');
      }
      const preview = await invoke('nova_modrinth_replacement_preview', {oldFile, newFile});
      assert(preview.before.mods[1].file === oldFile && preview.after.mods[1].file === newFile && preview.after.mods[0].file === 'Other.jar', 'Preview changed other mods');
      const unchanged = await invoke('nova_modpack_status');
      assert(JSON.stringify(unchanged.pack) === JSON.stringify(initial.pack), 'Preview activated selection');
      const args = {oldFile, newFile, sourceSha256: preview.source_sha256, confirmed: true};
      await reject('nova_modrinth_replacement_apply', {...args, confirmed: false}, 'bestätigen');
      await reject('nova_modrinth_replacement_apply', {...args, sourceSha256: '0'.repeat(64)}, 'Vorschau verändert');
      const changed = await invoke('nova_modrinth_replacement_apply', args);
      assert(changed.catalog.pack.mods[0].file === 'Other.jar' && changed.catalog.pack.mods[1].file === newFile && changed.catalog.pack.name === initial.pack.name, 'Explicit replacement lost other selection');
      backup = changed.backup_id;
      const exported = JSON.parse(await invoke('nova_modpack_library_export', {id: backup}));
      assert(JSON.stringify(exported) === JSON.stringify(initial.pack), 'Backup is not original selection');
      await reject('nova_modrinth_replacement_apply', args, 'nicht exakt aktiv');
    }
    const after = await invoke('nova_modpack_status');
    assert(after.files.length === 7 && after.files.filter(row => row.enabled).length === 2 && after.files.every(row => !row.changed), 'Files missing/changed or unwanted activation');
    await report({status, before: initial.pack, after: after.pack, backup_id: backup, fixture_only: true, replacement_checked: true, network_used: false, mod_executed: false});
  } catch (e) { await report({error: String(e)}); }
}
