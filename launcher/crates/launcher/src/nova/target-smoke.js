async function(phase) {
  if(window.__novaTargetStarted || document.querySelector('.shell')?.dataset.ready !== 'true' || document.querySelector('.shell')?.dataset.busy !== 'false') return;
  window.__novaTargetStarted=true;
  const invoke=window.__TAURI_INTERNALS__.invoke;
  const report=payload=>invoke('plugin:event|emit',{event:'nova-target-smoke',payload:{phase,...payload}});
  const assert=(value,message)=>{if(!value)throw new Error(message);};
  try {
    const initial=await invoke('nova_status');
    assert(initial.minecraft==='26.3' && initial.fabric_loader==='0.20.1' && initial.modpacks_supported===false,'Wrong native target status');
    assert(document.querySelector('[data-page="mods"]').disabled && document.querySelector('[data-target-scope]'),'26.2 pack controls exposed');
    assert(initial.settings.offline_mode===true && !initial.installed,'Expected isolated uninstalled offline fixture');
    if(phase==='target-26.3-fresh') {
      assert(initial.settings.memory_mb===4096 && !initial.account,'Unexpected target settings/account import');
      await invoke('nova_settings',{value:{...initial.settings,memory_mb:6144,offline_mode:true,auto_update:false}});
      await invoke('nova_offline_profile',{name:'Nova_26_3',remember:true});
    } else assert(initial.settings.memory_mb===6144 && initial.account?.name==='Nova_26_3','26.3 settings/local profile not restored');
    let blocked=0;
    for(const [command,args] of [['nova_modpack_status',{}],['nova_pack_instances',{}],['nova_instance_dependencies',{expectedInstanceId:null}],['nova_modrinth_search',{query:'sodium',consent:true}]]) {
      try {await invoke(command,args);}catch(error){assert(String(error).includes('26.2-Launcherpfad'),'Pack gate must precede networking/decoding');blocked++;}
    }
    let offlineLaunchRejected=false;try{await invoke('nova_play',{offline:true});}catch(error){offlineLaunchRejected=String(error).includes('Noch keine Version installiert');}
    assert(offlineLaunchRejected,'Uninstalled 26.3 must not start or use 26.2 pointer');
    await report({initial,status:await invoke('nova_status'),blocked_packs:blocked,offline_launch_rejected:offlineLaunchRejected});
  }catch(error){await report({error:String(error)});}
}
