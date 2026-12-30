async function (phase) {
  if (window.__novaSmokeStarted || document.querySelector('.shell')?.dataset.ready !== 'true' || !document.body.innerText.includes('DEIN CLIENT. DEINE INSTANZ.') ||
      document.body.innerText.includes('Design-Vorschau im Browser') || document.body.innerText.includes('Vorgang läuft')) return;
  window.__novaSmokeStarted = true;
  const invoke = window.__TAURI_INTERNALS__.invoke;
  const assert = (test, message) => { if (!test) throw new Error(message); };
  const report = payload => invoke('plugin:event|emit', {event: 'nova-native-smoke', payload: {phase, ...payload}});
  try {
    const initial = await invoke('nova_status');
    assert(!document.querySelector('[data-page="inject"]'), 'Removed Inject navigation is still present');
    let removedProcessScan = false;
    try { await invoke('nova_minecraft_processes'); }
    catch (e) { removedProcessScan = /command.*nova_minecraft_processes.*not found/i.test(String(e)); }
    assert(removedProcessScan, 'Removed process scanner IPC is still available or not rejected as an unknown command');
    assert(!initial.installed, 'Expected isolated test data without a game installation');
    const restoredName = phase === 'restore' ? 'Local_Nova' : null;
    assert((initial.account?.name ?? null) === restoredName && (!initial.account || initial.account.microsoft === false), 'Unexpected restored local profile');
    const expected = {fresh: [4096, false], restore: [6144, true], cli: [7168, true]}[phase];
    assert(initial.settings.memory_mb === expected[0] && initial.settings.offline_mode === expected[1], 'Initial persisted/CLI settings mismatch');
    if (phase === 'fresh') {
      await invoke('nova_settings', {value: {...initial.settings, memory_mb: 6144, auto_update: false, offline_mode: true}});
    }
    const localOrigins = await invoke('nova_modrinth_local');
    assert(Array.isArray(localOrigins), 'Local provenance inventory must be usable offline');
    const offline = await invoke('nova_status');
    assert(offline.settings.offline_mode, 'Offline setting not effective');
    for (const [command, args] of [['nova_modrinth_updates', {files: ['Unknown.jar'], consent: true}], ['nova_modrinth_prepare_set', {selections: [], consent: true}], ['nova_modrinth_search', {query: 'sodium', consent: true}], ['nova_modrinth_versions', {projectId: 'AANobbMI', consent: true}], ['nova_modrinth_prepare', {projectId: 'AANobbMI', versionId: 'Version1', sourceSha256: '0'.repeat(64), acknowledgeDependencies: true, consent: true}], ['nova_latest', {}], ['nova_login', {remember: false}], ['nova_install', {}], ['nova_repair', {}], ['nova_update_launcher', {}], ['nova_pack_instance_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: ['Blocked.jar'], consent: true}], ['nova_mrpack_download', {archivePath: 'blocked.mrpack', sourceSha256: '0'.repeat(64), files: ['Blocked.jar'], consent: true}]]) {
      let blocked = false;
      try { await invoke(command, args); } catch (e) { blocked = String(e).includes('Offline-Modus aktiv'); }
      assert(blocked, `Online command not rejected by native offline gate: ${command}`);
    }
    if (phase === 'fresh') {
      for (const invalid of [{memory_mb: 1024}, {java_path: 'invalid\npath'}]) {
        let rejected = false;
        try { await invoke('nova_settings', {value: {...offline.settings, ...invalid}}); } catch { rejected = true; }
        assert(rejected, 'Invalid settings accepted');
      }
      const after = await invoke('nova_status');
      assert(after.settings.memory_mb === 6144 && after.settings.java_path === '', 'Rejected settings changed persisted values');
    }
    if (phase === 'restore') {
      await invoke('nova_settings', {value: {...offline.settings, memory_mb: 7168, offline_mode: false}});
    }
    const recoveryBefore=await invoke('nova_pack_instances');
    assert(recoveryBefore.issues.length===1 && recoveryBefore.issues[0].id==='0'.repeat(64),'Incomplete instance hidden or healthy catalog unavailable');
    const expectedRecoveryError=phase!=='cli';
    assert(Boolean(recoveryBefore.selection_error)===expectedRecoveryError,'Corrupt/missing selection silently treated as default');
    for (const id of ['0'.repeat(64),'../default']) {
      let rejected=false;try {await invoke('nova_pack_instance_select',{id});} catch {rejected=true;}
      assert(rejected,'Damaged/unsafe instance selected during recovery');
    }
    const unchangedRecovery=await invoke('nova_pack_instances');
    assert(JSON.stringify(unchangedRecovery)===JSON.stringify(recoveryBefore),'Read/rejected selection changed damaged catalog');
    if (phase==='fresh') await invoke('nova_pack_instance_select',{id:null});
    if (phase==='restore') {
      const healthy=recoveryBefore.entries.find(e=>e.name==='Native Smoke Pack');
      assert(healthy,'Damaged selection hid healthy packs');await invoke('nova_pack_instance_select',{id:healthy.id});
    }
    const recoveryAfter=await invoke('nova_pack_instances');
    assert(!recoveryAfter.selection_error && recoveryAfter.issues.length===1 && recoveryAfter.entries.length===recoveryBefore.entries.length,'Explicit recovery repaired/deleted data or left selection blocked');
    const archiveStart=await invoke('nova_pack_instances');
    assert(archiveStart.archive_issues.length===0 && archiveStart.archived.length===(phase==='restore' ? 1 : 0),'Archive state did not persist across restart');
    if (phase==='restore') {
      const saved=archiveStart.archived[0];assert(saved.name==='Native Optional Pack','Wrong persisted archived pack');
      let denied=false;try {await invoke('nova_pack_instance_restore',{id:saved.id,confirmed:false});} catch {denied=true;}
      assert(denied,'Restore without confirmation accepted');
      await invoke('nova_pack_instance_restore',{id:saved.id,confirmed:true});
      const restored=await invoke('nova_pack_instances');
      assert(restored.archived.length===0 && restored.entries.length===3 && restored.selected===archiveStart.selected,'Restore selected/overwrote an instance or lost archived pack');
    }
    const overridePath = `${initial.data_path}/import-overrides.mrpack`;
    const overridePreview = await invoke('nova_mrpack_overrides_preview', {archivePath: overridePath});
    assert(overridePreview.files.length === 1 && overridePreview.files[0].source === 'client-overrides/config/test.json' && overridePreview.client_replacements === 1 && overridePreview.server_files === 1, 'Override precedence/omission preview invalid');
    const overrideArgs = {archivePath: overridePath, sourceSha256: overridePreview.source_sha256, confirmed: true};
    for (const args of [{...overrideArgs, confirmed: false}, {...overrideArgs, sourceSha256: '0'.repeat(64)}]) {
      let rejected = false; try { await invoke('nova_mrpack_overrides_prepare', args); } catch { rejected = true; }
      assert(rejected, 'Override preparation accepted missing consent/stale pin');
    }
    for (const suffix of ['traversal', 'override-unsupported', 'override-alias', 'override-symlink']) {
      let rejected = false; try { await invoke('nova_mrpack_overrides_preview', {archivePath: `${initial.data_path}/import-${suffix}.mrpack`}); } catch { rejected = true; }
      assert(rejected, 'Unsafe override archive accepted');
    }
    const overridePrepared = await invoke('nova_mrpack_overrides_prepare', overrideArgs);
    const overrideRepeated = await invoke('nova_mrpack_overrides_prepare', overrideArgs);
    assert(overrideRepeated.directory === overridePrepared.directory && JSON.stringify(overrideRepeated.preview) === JSON.stringify(overridePreview), 'Immutable override preparation changed after repeat/restart');
    const inspectedSources = await invoke('nova_pack_instance_sources', {archivePath: overridePath});
    assert(inspectedSources.overrides.source_sha256 === overridePreview.source_sha256 && inspectedSources.mods.has_overrides && inspectedSources.mods.files.length === 2, 'Offline full-content pack sources mismatch');
    const instancePlan = await invoke('nova_pack_instance_preview', {archivePath: overridePath});
    assert(instancePlan.pack.mods.length === 1 && instancePlan.pack.mods[0].file === 'Smoke-Extra.jar' && instancePlan.overrides.source_sha256 === overridePreview.source_sha256, 'Instance preview omitted required local mod');
    const instanceBefore = await invoke('nova_pack_instances');
    let installedInstance;
    if (phase === 'fresh') {
      assert(instanceBefore.selected === null && instanceBefore.entries.length === 0, 'Unexpected existing instance');
      for (const args of [{...overrideArgs, confirmed: false}, {...overrideArgs, sourceSha256: '0'.repeat(64)}]) {
        let rejected = false; try { await invoke('nova_pack_instance_install', args); } catch { rejected = true; }
        assert(rejected, 'Instance installation accepted missing consent/stale pin');
      }
      installedInstance = await invoke('nova_pack_instance_install', overrideArgs);
      assert((await invoke('nova_pack_instances')).selected === null, 'Instance installation implicitly selected');
      await invoke('nova_pack_instance_select', {id: installedInstance.id});
    } else {
      const restored = instanceBefore.entries.find(e => e.name === instancePlan.pack.name);
      assert(instanceBefore.entries.length === 3 && restored && instanceBefore.selected === restored.id, 'Instance selection/copies did not survive restart');
      installedInstance = restored;
    }
    let repeatRejected = false; try { await invoke('nova_pack_instance_install', overrideArgs); } catch { repeatRejected = true; }
    assert(repeatRejected, 'Existing instance overwritten');
    let unsafeRejected = false; try { await invoke('nova_pack_instance_select', {id: '../default'}); } catch { unsafeRejected = true; }
    assert(unsafeRejected && (await invoke('nova_pack_instances')).selected === installedInstance.id, 'Unsafe instance selection changed pointer');
    if (phase === 'cli') await invoke('nova_pack_instance_select', {id: null});
    const optionsArgs = {archivePath: `${initial.data_path}/import-options.mrpack`, optionalFiles: []};
    const defaults = await invoke('nova_pack_instance_options_preview', optionsArgs);
    assert(defaults.optional_files.length === 0 && defaults.plan.pack.mods.length === 1 && defaults.plan.data_files.length===1, 'Optional client mods implicitly selected');
    for (const names of [['Optional.jar'], ['Server.jar'], ['Smoke-Extra.jar'], ['Unknown.jar'], ['optional-local.jar'], ['../escape.jar'], ['Optional-Local.jar','Optional-Local.jar']]) {
      let rejected=false;try {await invoke('nova_pack_instance_options_preview', {...optionsArgs,optionalFiles:names});} catch {rejected=true;}
      assert(rejected, 'Invalid/missing optional selection accepted');
    }
    const optionalChoice = await invoke('nova_pack_instance_options_preview', {...optionsArgs, optionalFiles: ['Optional-Local.jar','shaderpacks/Native-Shaders.zip']});
    assert(optionalChoice.plan.data_files.length===2 && optionalChoice.optional_files.length===2 && optionalChoice.plan.pack.mods.length === 2 && optionalChoice.plan.pack.mods.some(m => m.file === 'Optional-Local.jar') && optionalChoice.plan_sha256 !== defaults.plan_sha256, 'Optional choice not bound into plan');
    const optionalInstallArgs = {...optionsArgs,optionalFiles:optionalChoice.optional_files,sourceSha256:optionalChoice.plan.overrides.source_sha256,planSha256:optionalChoice.plan_sha256,confirmed:true};
    for (const change of [{confirmed:false},{sourceSha256:'0'.repeat(64)},{planSha256:defaults.plan_sha256},{optionalFiles:[]}]) {
      let rejected=false;try {await invoke('nova_pack_instance_options_install', {...optionalInstallArgs,...change});} catch {rejected=true;}
      assert(rejected,'Optional installation accepted missing consent/stale content/changed selection');
    }
    const protectedChoice = await invoke('nova_pack_instance_options_preview', {...optionsArgs,optionalFiles:['Protected.jar']});
    let protectedRejected=false;
    try {await invoke('nova_pack_instance_options_install', {...optionalInstallArgs,optionalFiles:['Protected.jar'],planSha256:protectedChoice.plan_sha256});} catch {protectedRejected=true;}
    assert(protectedRejected,'Optional protected Fabric identity accepted');
    let optionalInstance;
    if (phase === 'fresh') {
      optionalInstance = await invoke('nova_pack_instance_options_install', optionalInstallArgs);
    } else {
      optionalInstance = (await invoke('nova_pack_instances')).entries.find(e => e.name === optionalChoice.plan.pack.name);
    }
    assert(optionalInstance?.id === optionalChoice.plan_sha256, 'Optional instance did not survive restart with exact choice');
    const originalSelection = phase === 'cli' ? null : installedInstance.id;
    assert((await invoke('nova_pack_instances')).selected === originalSelection,'Optional installation implicitly selected');
    let optionalRepeatRejected=false;try {await invoke('nova_pack_instance_options_install',optionalInstallArgs);} catch {optionalRepeatRejected=true;}
    assert(optionalRepeatRejected,'Optional instance overwritten');
    await invoke('nova_pack_instance_select',{id:optionalInstance.id});
    assert((await invoke('nova_pack_instances')).selected === optionalInstance.id,'Optional instance could not be selected');
    await invoke('nova_pack_instance_select',{id:originalSelection});
    const plainArgs={archivePath:`${initial.data_path}/import-plain.mrpack`,optionalFiles:[]};
    const plainSources=await invoke('nova_pack_instance_sources',plainArgs);
    assert(plainSources.overrides.files.length===0 && !plainSources.mods.has_overrides,'Plain source inspection failed');
    const plainChoice=await invoke('nova_pack_instance_options_preview',plainArgs);
    assert(plainChoice.plan.overrides.files.length===0 && plainChoice.plan.pack.mods.length===1 && plainChoice.optional_files.length===0,'Plain plan omitted required mod/introduced seeds');
    const plainInstall={...plainArgs,sourceSha256:plainChoice.plan.overrides.source_sha256,planSha256:plainChoice.plan_sha256,confirmed:true};
    for (const change of [{confirmed:false},{sourceSha256:plainSources.mods.source_sha256},{planSha256:'0'.repeat(64)}]) {
      let rejected=false;try {await invoke('nova_pack_instance_options_install',{...plainInstall,...change});} catch {rejected=true;}
      assert(rejected,'Plain installation accepted missing consent/index-only pin/stale plan');
    }
    let quarantineRejected=false;try {await invoke('nova_mrpack_overrides_prepare',{archivePath:plainArgs.archivePath,sourceSha256:plainInstall.sourceSha256,confirmed:true});} catch {quarantineRejected=true;}
    assert(quarantineRejected,'Data quarantine accepted an empty client-data preparation');
    const plainInstance=phase==='fresh' ? await invoke('nova_pack_instance_options_install',plainInstall) : (await invoke('nova_pack_instances')).entries.find(e=>e.name===plainChoice.plan.pack.name);
    assert(plainInstance?.id===plainChoice.plan_sha256 && (await invoke('nova_pack_instances')).selected===originalSelection,'Plain installation auto-selected or failed restart');
    let plainRepeatRejected=false;try {await invoke('nova_pack_instance_options_install',plainInstall);} catch {plainRepeatRejected=true;}
    assert(plainRepeatRejected,'Plain instance overwritten');
    await invoke('nova_pack_instance_select',{id:plainInstance.id});
    assert((await invoke('nova_pack_instances')).selected===plainInstance.id,'Plain instance selection failed');
    await invoke('nova_pack_instance_select',{id:originalSelection});
    const mods = await invoke('nova_modpack_status');
    const extra = mods.files.find(row => row.artifact.file === 'Smoke-Extra.jar');
    const protectedMod = mods.files.find(row => row.artifact.file === 'Protected.jar');
    assert(extra && protectedMod && extra.present && !extra.changed, 'Missing disposable mod fixtures');
    const archivePath = suffix => `${initial.data_path}/import-${suffix}.mrpack`;
    const preview = await invoke('nova_mrpack_preview', {archivePath: archivePath('valid')});
    assert(!preview.blocked && preview.server_only === 1 && preview.files.length === 2, 'Invalid mrpack local preview');
    const matched = preview.files.find(row => row.file === 'Smoke-Extra.jar');
    const optional = preview.files.find(row => row.file === 'Optional.jar');
    assert(matched?.required && matched.artifact?.sha256 === extra.artifact.sha256 && optional && !optional.required && !optional.artifact, 'mrpack hash/environment mapping incorrect');
    assert((await invoke('nova_mrpack_preview', {archivePath: archivePath('overrides')})).blocked, 'mrpack overrides silently ignored');
    for (const archive of [archivePath('traversal'), archivePath('missing-index'), archivePath('oversized-index'), 'relative.mrpack']) {
      let rejected = false;
      try { await invoke('nova_mrpack_preview', {archivePath: archive}); } catch { rejected = true; }
      assert(rejected, 'Invalid mrpack archive accepted');
    }
    assert(JSON.stringify((await invoke('nova_modpack_status')).pack) === JSON.stringify(mods.pack), 'mrpack preview changed active selection');
    if (phase === 'restore') {
      const args = {archivePath: archivePath('valid'), sourceSha256: preview.source_sha256, files: ['Optional.jar'], consent: true};
      for (const [invalid, expected] of [
        [{...args, consent: false}, 'Zustimmung'],
        [{...args, sourceSha256: '0'.repeat(64)}, 'verändert'],
        [{...args, files: ['Smoke-Extra.jar']}, 'Datei'],
        [{...args, files: ['../Escape.jar']}, 'Moddateiname'],
      ]) {
        let rejected = false;
        try { await invoke('nova_mrpack_download', invalid); } catch (e) { rejected = String(e).includes(expected); }
        assert(rejected, 'mrpack download consent/stale/overwrite/path preflight failed');
      }
      assert(JSON.stringify((await invoke('nova_modpack_status')).pack) === JSON.stringify(mods.pack), 'Rejected download changed active selection');
    }

    if (phase === 'fresh') {
      assert(mods.pack.mods.length === 0 && !extra.enabled, 'New JAR automatically enabled');
      const emptySaved = await invoke('nova_modpack_library_save');
      assert(emptySaved.library.length === 1 && emptySaved.library[0].mod_count === 0, 'Empty selection not archived');
      const pack = {...mods.pack, name: preview.name, mods: [matched.artifact]};
      await invoke('nova_modpack_apply', {manifest: JSON.stringify(pack)});
      for (const artifact of [{...extra.artifact, sha256: '0'.repeat(64)}, {...extra.artifact, file: '../escape.jar'}, protectedMod.artifact]) {
        let rejected = false;
        try { await invoke('nova_modpack_apply', {manifest: JSON.stringify({...pack, mods: [artifact]})}); } catch { rejected = true; }
        assert(rejected, 'Invalid hash/path/protected Fabric identity accepted');
      }
      assert(JSON.stringify((await invoke('nova_modpack_status')).pack) === JSON.stringify(pack), 'Rejected modpack changed active selection');
      const saved = await invoke('nova_modpack_library_save');
      assert(saved.library.length === 2 && saved.library.filter(p => p.active).length === 1, 'Named library selections not archived');
      assert((await invoke('nova_modpack_library_save')).library.length === 2, 'Same selection archived more than once');
      for (const [command, args] of [
        ['nova_modpack_library_load', {id: '../active-modpack'}],
        ['nova_modpack_library_export', {id: '../active-modpack'}],
        ['nova_modpack_library_remove', {id: '../active-modpack', confirmed: true}],
        ['nova_modpack_library_remove', {id: saved.library[0].id, confirmed: false}],
      ]) {
        let rejected = false;
        try { await invoke(command, args); } catch { rejected = true; }
        assert(rejected, `Unsafe library operation accepted: ${command}`);
      }
    } else {
      assert(mods.pack.mods.length === 1 && extra.enabled, 'Modpack did not survive process restart');
      assert(mods.library.length === 2, 'Library did not survive process restart');
      const empty = mods.library.find(p => p.mod_count === 0);
      const full = mods.library.find(p => p.mod_count === 1);
      assert(empty && full && full.active, 'Restored library content mismatch');
      const exported = await invoke('nova_modpack_library_export', {id: full.id});
      assert(JSON.stringify(JSON.parse(exported)) === JSON.stringify(mods.pack), 'Library export changed saved selection');
      assert((await invoke('nova_modpack_library_load', {id: empty.id})).pack.mods.length === 0, 'Empty library activation failed');
      assert((await invoke('nova_modpack_library_load', {id: full.id})).pack.mods.length === 1, 'Saved mod activation failed');
      if (phase === 'cli') {
        for (const entry of mods.library) await invoke('nova_modpack_library_remove', {id: entry.id, confirmed: true});
        const after = await invoke('nova_modpack_status');
        assert(after.library.length === 0 && after.pack.mods.length === 1, 'Library removal changed active selection or failed');
        await invoke('nova_modpack_apply', {manifest: JSON.stringify({...mods.pack, mods: []})});
      }
    }
    const dependenciesBefore=await invoke('nova_modpack_status');
    const dependencies=await invoke('nova_modpack_dependencies');
    const nonempty=phase!=='cli';
    assert(dependencies.scope==='saved_standard_selection' && dependencies.mods.length===(nonempty ? 1 : 0) && dependencies.relations.length===(nonempty ? 12 : 0),'Dependency diagnostic scope/content differs');
    assert(dependencies.version_mismatches===(nonempty ? 1 : 0) && dependencies.declared_breaks===(nonempty ? 1 : 0) && dependencies.conflict_hints===(nonempty ? 1 : 0) && dependencies.unresolved===(nonempty ? 2 : 0),'Dependency diagnosis invented compatibility or omitted unknown providers');
    assert(JSON.stringify((await invoke('nova_modpack_status')).pack)===JSON.stringify(dependenciesBefore.pack),'Dependency diagnosis changed active selection');
    const selectedBeforeDependencies=(await invoke('nova_pack_instances')).selected;
    const selectedDependencies=await invoke('nova_instance_dependencies',{expectedInstanceId:selectedBeforeDependencies});
    assert(selectedDependencies.instance_id===selectedBeforeDependencies && selectedDependencies.report.scope==='selected_game_selection' && selectedDependencies.report.mods.length===(nonempty ? 1 : 0),'Selected dependency report fell back or lost context');
    await invoke('nova_pack_instance_select',{id:optionalInstance.id});
    for(const expectedInstanceId of [null,'../default',installedInstance.id]) {
      let denied=false;try {await invoke('nova_instance_dependencies',{expectedInstanceId});}catch{denied=true;}assert(denied,'Stale/unsafe selected dependency expectation accepted');
    }
    const optionalDependencies=await invoke('nova_instance_dependencies',{expectedInstanceId:optionalInstance.id});
    assert(optionalDependencies.instance_id===optionalInstance.id && optionalDependencies.report.scope==='selected_game_selection' && optionalDependencies.report.mods.length===2 && optionalDependencies.report.pack_name==='Native Optional Pack','Selected diagnosis ignored isolated optional copies');
    assert(/^[a-f0-9]{64}$/.test(optionalDependencies.context_sha256) && optionalDependencies.context_sha256!==selectedDependencies.context_sha256,'Instance context not pinned separately');
    assert((await invoke('nova_pack_instances')).selected===optionalInstance.id && JSON.stringify((await invoke('nova_modpack_status')).pack)===JSON.stringify(dependenciesBefore.pack),'Instance diagnosis changed selection or standard mods');
    await invoke('nova_pack_instance_select',{id:selectedBeforeDependencies});
    if (phase === 'fresh') {
      const local = await invoke('nova_offline_profile', {name: 'Local_Nova', remember: true});
      assert(local.name === 'Local_Nova' && local.microsoft === false, 'Local profile misrepresented as Microsoft');
      for (const name of ['../bad', 'ab', 'bad\nname']) {
        let rejected = false;
        try { await invoke('nova_offline_profile', {name, remember: true}); } catch { rejected = true; }
        assert(rejected, 'Invalid local profile accepted');
      }
      assert((await invoke('nova_status')).account.name === 'Local_Nova', 'Rejected name changed active profile');
    }
    if (phase === 'restore') {
      await invoke('nova_offline_profile', {name: 'SessionOnly', remember: false});
      assert((await invoke('nova_status')).account.name === 'SessionOnly', 'Ephemeral profile not active');
    }
    if (phase === 'cli') {
      await invoke('nova_logout');
    }
    const archiveBefore=await invoke('nova_pack_instances');
    for (const [command,id,confirmed] of [['nova_pack_instance_archive',optionalInstance.id,false],['nova_pack_instance_archive','0'.repeat(64),true],['nova_pack_instance_restore','../default',true]]) {
      let denied=false;try {await invoke(command,{id,confirmed});} catch {denied=true;}
      assert(denied,'Archival accepted unconfirmed/damaged/unsafe request');
    }
    await invoke('nova_pack_instance_select',{id:optionalInstance.id});
    let selectedArchiveRejected=false;try {await invoke('nova_pack_instance_archive',{id:optionalInstance.id,confirmed:true});} catch {selectedArchiveRejected=true;}
    assert(selectedArchiveRejected,'Selected instance archived');await invoke('nova_pack_instance_select',{id:archiveBefore.selected});
    const archiveEntry=await invoke('nova_pack_instance_archive',{id:optionalInstance.id,confirmed:true});
    const archiveMoved=await invoke('nova_pack_instances');
    assert(archiveEntry.id===optionalInstance.id && archiveMoved.archived.length===1 && archiveMoved.entries.length===2 && archiveMoved.selected===archiveBefore.selected,'Archive changed identity/selection or lost healthy packs');
    let archivedSelectRejected=false;try {await invoke('nova_pack_instance_select',{id:optionalInstance.id});} catch {archivedSelectRejected=true;}
    assert(archivedSelectRejected,'Archived instance selectable for launch');
    if (phase!=='fresh') await invoke('nova_pack_instance_restore',{id:optionalInstance.id,confirmed:true});
    const archiveFinal=await invoke('nova_pack_instances');
    assert(archiveFinal.selected===archiveBefore.selected && archiveFinal.archived.length===(phase==='fresh' ? 1 : 0),'Archival round trip changed selected instance');
    await report({removed_process_scan_checked:true,instance_dependencies_checked:true,selected_dependencies:selectedDependencies,optional_dependencies:optionalDependencies,dependencies_checked:true,dependencies,archive_checked:true,archive_start:archiveStart,archive_before:archiveBefore,archive_moved:archiveMoved,archive_final:archiveFinal,archive_entry:archiveEntry,recovery_checked: true, recovery_before: recoveryBefore, recovery_after: recoveryAfter, recovery_final: await invoke('nova_pack_instances'), initial, status: await invoke('nova_status'), offline_commands_blocked: 12, local_profile_checked: true, modpack_checked: true, library_checked: true, mrpack_checked: true, download_guards_checked: true, plain_checked: true, plain_instance: plainInstance, plain_choice: plainChoice, optional_checked: true, optional_instance: optionalInstance, optional_choice: optionalChoice, instances_checked: true, installed_instance: installedInstance, instance_plan: instancePlan, overrides_checked: true, override_prepared: overridePrepared, invalid_settings_rejected: phase === 'fresh' ? 2 : 0});
  } catch (e) {
    await report({error: String(e)});
  }
}
