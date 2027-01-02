// DEBUG-only real IPC driver. Success also requires independent Rust/JVM/Python evidence.
async function(phase) {
  // Wait for the retained LiquidLauncher login/main composition, not retired shell-only datasets.
  const donor=document.querySelector('.window[data-launcher-base="LiquidLauncher-0.8.0"]');
  const ready=document.querySelector('.modal') || document.querySelector('.launch-area');
  if(window.__novaDistributionStarted || !donor || !ready || !window.__TAURI_INTERNALS__?.invoke)return;
  window.__novaDistributionStarted=true;
  const invoke=window.__TAURI_INTERNALS__.invoke;
  const assert=(value,message)=>{if(!value)throw new Error(message);};
  const report=payload=>invoke('plugin:event|emit',{event:'nova-distribution-game',payload:{phase,...payload}});
  try {
    const first=phase==='distribution-create';
    assert(first || phase==='distribution-restart','Unknown distribution phase');
    const initial=await invoke('nova_status');
    assert(initial.settings.java_path==='' && initial.settings.auto_update===false,'Require managed Java and explicit updates');
    assert(initial.settings.offline_mode===!first,'Wrong online/offline phase');
    if(first) {
      assert(!initial.installed && !initial.account,'Fresh native process must start uninstalled and signed out');
      await invoke('nova_install');
      await invoke('nova_offline_profile',{name:'Nova_World',remember:true});
    } else assert(initial.installed && initial.account?.name==='Nova_World' && initial.account.microsoft===false,'Updated installation/local profile not restored');
    const played=(await invoke('nova_status')).installed;
    assert(played?.manifest.minecraft===initial.minecraft,'Wrong installed target');
    const verified=await invoke('nova_verify_files');
    assert(verified.managed_files===4 && verified.additional_mods===0,'Test companion must not bypass normal managed/pack verification');
    if(!first) {
      for(const command of ['nova_install','nova_latest','nova_login']) {
        let blocked=false;try{await invoke(command,{remember:false});}catch(error){blocked=String(error).includes('Offline-Modus aktiv');}
        assert(blocked,`Offline gate failed: ${command}`);
      }
    }
    await invoke('nova_play',{offline:!first});
    // This update is an unpublished test descriptor with higher sequence and identical
    // real client bytes, NOT evidence of a published new version or feature migration.
    if(first) {
      const updated=await invoke('nova_install');
      assert(updated.manifest.sequence===played.manifest.sequence+1,'Explicit update not activated');
      await invoke('nova_settings',{value:{...initial.settings,auto_update:false,offline_mode:true}});
    }
    await report({launched:true,initial,played,status:await invoke('nova_status')});
  }catch(error){await report({error:String(error)});}
}
