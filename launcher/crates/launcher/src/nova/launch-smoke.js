async function (phase, source = 'fixture') {
  if (window.__novaLaunchSmokeStarted || document.querySelector('.shell')?.dataset.ready !== 'true' ||
      document.body.innerText.includes('Design-Vorschau im Browser') || document.body.innerText.includes('Vorgang läuft')) return;
  window.__novaLaunchSmokeStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (test, message) => { if (!test) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-launch-smoke', payload: {phase, ...payload}});
  try {
    const initial = await invoke('nova_status');
    assert(['fixture', 'public'].includes(source), 'Unknown input source');
    if (phase === 'game-create' && source === 'public') {
      assert(initial.installed === null && initial.preview_channel, 'Public preview must start uninstalled in explicit preview channel');
      await invoke('nova_install');
    } else { assert(initial.installed, 'Missing real installed client'); }
    const installedBeforePlay = (await invoke('nova_status')).installed;
    assert(installedBeforePlay, 'Real client installation did not complete');
    assert(initial.settings.java_path === '', 'Managed Java must not use a custom/runner executable');
    if (phase === 'game-create') {
      assert(initial.account === null, 'Expected no profile before explicit local selection');
      const local = await invoke('nova_offline_profile', {name: 'Local_Nova', remember: true});
      assert(local.name === 'Local_Nova' && local.microsoft === false, 'Local profile creation failed');
    } else {
      assert(initial.account?.name === 'Local_Nova' && initial.account.microsoft === false, 'Local profile did not survive launcher restart');
    }
    assert(initial.settings.auto_update === false && initial.settings.offline_mode === (phase === 'game-restore'), 'Unexpected smoke settings');
    if (phase === 'game-restore') {
      for (const [command, args] of [['nova_modrinth_updates', {files: ['Unknown.jar'], consent: true}], ['nova_modrinth_prepare_set', {selections: [], consent: true}], ['nova_modrinth_search', {query: 'sodium', consent: true}], ['nova_modrinth_versions', {projectId: 'AANobbMI', consent: true}], ['nova_modrinth_prepare', {projectId: 'AANobbMI', versionId: 'Version1', sourceSha256: '0'.repeat(64), acknowledgeDependencies: true, consent: true}], ['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}], ['nova_update_launcher', {}], ['nova_pack_instance_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: ['Blocked.jar'], consent: true}], ['nova_mrpack_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: ['Blocked.jar'], consent: true}]]) {
        let blocked = false;
        try { await invoke(command, args); } catch (error) { blocked = String(error).includes('Offline-Modus aktiv'); }
        assert(blocked, `Native offline gate failed: ${command}`);
      }
    }
    if (source==='fixture' && phase==='game-restore') {
      const before=await invoke('nova_pack_instances');const id=before.selected;
      assert(id && before.entries.length===1 && before.archived.length===0,'Missing saved-world instance before archive round trip');
      let denied=false;try {await invoke('nova_pack_instance_archive',{id,confirmed:true});} catch {denied=true;}
      assert(denied,'Selected real-world instance could be archived');
      await invoke('nova_pack_instance_select',{id:null});
      await invoke('nova_pack_instance_archive',{id,confirmed:true});
      const moved=await invoke('nova_pack_instances');assert(moved.selected===null && moved.entries.length===0 && moved.archived.length===1,'Real-world archive changed selection/lost instance');
      await invoke('nova_pack_instance_restore',{id,confirmed:true});
      assert((await invoke('nova_pack_instances')).selected===null,'Real-world restore implicitly selected');
      await invoke('nova_pack_instance_select',{id});
    }
    const modCatalog = await invoke('nova_modpack_status');
    const harness = modCatalog.files.find(row => row.artifact.file === 'unknown-nova-launcher-harness.jar');
    assert(harness && harness.present && !harness.changed, 'Missing/changed custom harness JAR');
    let modpack, instanceId = null;
    if (source === 'fixture') {
      const args = {archivePath: `${initial.data_path}/world-harness.mrpack`};
      const defaults = await invoke('nova_pack_instance_options_preview', {...args, optionalFiles: []});
      assert(defaults.plan.pack.mods.length === 0 && defaults.optional_files.length === 0, 'Optional world harness implicitly selected');
      const choice = await invoke('nova_pack_instance_options_preview', {...args, optionalFiles: ['unknown-nova-launcher-harness.jar']});
      const plan = choice.plan;
      assert(plan.pack.mods.length === 1 && plan.pack.mods[0].sha256 === harness.artifact.sha256 && plan.overrides.files.length === 0 && plan.overrides.server_files === 0 && plan.overrides.client_replacements === 0, 'Isolated world harness preview failed');
      let instances = await invoke('nova_pack_instances');
      assert(modCatalog.pack.mods.length === 0 && !harness.enabled, 'Isolated pack changed standard mod selection');
      if (phase === 'game-create') {
        assert(instances.selected === null && instances.entries.length === 0, 'Stale isolated world instance');
        const entry = await invoke('nova_pack_instance_options_install', {...args, sourceSha256: plan.overrides.source_sha256, planSha256: choice.plan_sha256, optionalFiles: choice.optional_files, confirmed: true});
        assert((await invoke('nova_pack_instances')).selected === null, 'Isolated world installation implicitly selected');
        await invoke('nova_pack_instance_select', {id: entry.id});
        instances = await invoke('nova_pack_instances');
      }
      assert(instances.entries.length === 1 && instances.selected === instances.entries[0].id, 'Isolated world selection not persisted');
      instanceId = instances.selected; modpack = plan.pack;
    } else {
      const packPreview = await invoke('nova_mrpack_preview', {archivePath: `${initial.data_path}/world-harness.mrpack`});
      assert(!packPreview.blocked && packPreview.files.length === 1 && packPreview.files[0].required &&
        packPreview.files[0].artifact?.sha256 === harness.artifact.sha256, 'mrpack world harness preview failed');
      if (phase === 'game-create') {
        assert(modCatalog.pack.mods.length === 0 && !harness.enabled, 'Additional mod implicitly enabled');
        await invoke('nova_modpack_apply', {manifest: JSON.stringify({...modCatalog.pack, name: packPreview.name, mods: [packPreview.files[0].artifact]})});
      } else { assert(harness.enabled && modCatalog.pack.mods.length === 1, 'Additional mod selection not restored'); }
      modpack = (await invoke('nova_modpack_status')).pack;
    }
    const verified = await invoke('nova_verify_files');
    assert(verified.managed_files === 4 && verified.additional_mods === 1, 'File verification omitted managed/selected mods');
    await invoke('nova_play', {offline: phase === 'game-restore'});
    await report({launched: true, source, archive_checked:source==='fixture' && phase==='game-restore', instance_id: instanceId, optional_checked: source === 'fixture', plain_checked: source === 'fixture', modpack_checked: true, mrpack_checked: true, files_verified: true, modpack, offline_commands_blocked: phase === 'game-restore' ? 12 : 0, installed_before_play: installedBeforePlay, initial, status: await invoke('nova_status')});
  } catch (e) { await report({error: String(e)}); }
}
