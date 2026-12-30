// LiquidLauncher 0.8.0 service adapter. Layout/components stay upstream.
// Closed dispatch: a donor command can never fall through to LiquidBounce's API/runtime.
export function createNovaBridge({native, command, subscribe, language = 'en'} = {}) {
    let status, busy = false, latest = null, running = null, starting = false, disposed = false;
    let options, initPromise, launchId = 0;
    const handlers = new Map(), releases = [];
    const emit = (name, payload) => { for (const fn of handlers.get(name) || []) fn({payload}); };
    const requireNative = () => { if (!native || disposed) throw new Error('Design preview only; native Nova launcher required.'); };
    const unsupported = name => { throw new Error(`Nova migration: ${name} is not connected. No changes were made.`); };
    const account = value => value ? {name:value.name, type:value.microsoft?'Microsoft':'Offline', id:null} : null;
    async function readStatus() { requireNative(); return status = await command('nova_status'); }
    async function mutate(work) {
        requireNative();
        if (busy) throw new Error('A Nova operation is already running.');
        busy = true;
        try { return await work(); } finally { busy = false; }
    }
    function defaults(s) {
        return {
            start:{account:account(s?.account), customDataPath:'', javaDistribution:{type:s?.settings.java_path?'custom':'automatic',value:s?.settings.java_path || ''},
                jvmArgs:null, memory:s?.settings.memory_mb || 4096, installation:{customPath:'',useVanillaSaves:false,useVanillaResourcePacks:false,useVanillaShaderPacks:false}, windowSize:null},
            version:{buildId:-1,options:{nextgen:{modStates:{},customModStates:{}}}},
            launcher:{firstRun:true,showNightlyBuilds:false,concurrentDownloads:4,keepLauncherOpen:true,sessionToken:null,language},
            premium:{skipAdvertisement:false},
        };
    }
    async function initialize() {
        if (initPromise) return initPromise;
        initPromise = (async () => {
            if (!native) return options = defaults(null);
            for (const [name, handler] of [
                ['nova-log', e => emit('process-output',{id:launchId,line:{kind:'launcher',level:'INFO',text:String(e.payload).slice(0,8192)}})],
                ['nova-device-code', e => emit('microsoft_device_code',{userCode:e.payload.code,verificationUri:e.payload.url,directVerificationUri:e.payload.url})],
                ['nova-progress', e => emit('progress-update',e.payload)],
                ['nova-running', e => {running={id:launchId,pid:e.payload,version:status.minecraft,lbVersion:status.installed?.manifest.version || '',username:status.account?.name,state:'running'}; emit('client-running',running);}]
            ]) {
                const unlisten=await subscribe(name,handler);
                if (disposed) {unlisten();throw new Error('Launcher closed');}
                releases.push(unlisten);
            }
            await readStatus();
            await mutate(() => command('nova_restore_account'));
            await readStatus();
            return options = defaults(status);
        })();
        return initPromise;
    }
    async function build() {
        if (!native) return null;
        await readStatus();
        latest = status.settings.offline_mode ? null : await command('nova_latest');
        const m = latest || status.installed?.manifest;
        if (!m) return null;
        // No synthetic version/date or implied multi-Minecraft support.
        return {buildId:-1,branch:'nextgen',lbVersion:m.version,mcVersion:m.minecraft,subsystem:'fabric',date:null,commit:'',release:true};
    }
    async function save(value) {
        const s = await readStatus();
        if (value.start.customDataPath || value.start.jvmArgs?.length || value.start.windowSize || value.start.installation.customPath ||
            value.start.installation.useVanillaSaves || value.start.installation.useVanillaResourcePacks || value.start.installation.useVanillaShaderPacks ||
            value.start.javaDistribution.type === 'manual') unsupported('custom paths, JVM arguments, window overrides or world linking');
        if (value.version.buildId !== -1) unsupported('historical build selection');
        if (value.launcher.concurrentDownloads !== 4 || value.launcher.keepLauncherOpen !== true || value.launcher.showNightlyBuilds)
            unsupported('download concurrency, launcher lifetime or nightly channel override');
        const mods=value.version.options.nextgen;
        if (mods && (Object.keys(mods.customModStates || {}).length || Object.values(mods.modrinthMods || {}).some(list=>list.length) ||
            Object.keys(mods.fabricLoaderVersions || {}).length)) unsupported('custom mod/loader selection');
        await mutate(() => command('nova_settings',{value:{...s.settings,memory_mb:value.start.memory,
            java_path:value.start.javaDistribution.type==='custom'?value.start.javaDistribution.value:'',auto_update:s.settings.auto_update}}));
        options=value; // Session-only donor preferences; never serialize account data or tokens.
    }
    async function run() {
        requireNative();
        if (busy || starting || running) throw new Error('A Nova operation is already running.');
        starting=true;
        try {
            const s=await readStatus();
            if (!s.account) throw new Error('Select a Minecraft account first.');
            if (s.modpacks_supported !== false) {
                const c=await command('nova_pack_instances');
                if (!c || !Array.isArray(c.entries) || c.selection_error || (c.selected != null && !c.entries.some(e=>e.id===c.selected)))
                    throw new Error('Game-instance selection requires review. No default fallback.');
            }
            launchId++;
            // nova_play resolves only on process exit. Return the actual running event, not a fake PID.
            return await new Promise((resolve,reject) => {
                let started=false;
                const onRunning=()=>{started=true;remove();resolve(launchId);};
                const remove=()=>handlers.get('client-running')?.delete(onRunning);
                if (!handlers.has('client-running')) handlers.set('client-running',new Set());
                handlers.get('client-running').add(onRunning);
                mutate(()=>command('nova_play',{offline:s.settings.offline_mode})).then(()=>{
                    if (!started) reject(new Error('Minecraft exited before a running process was reported.'));
                },error=>{
                    emit('process-output',{id:launchId,line:{kind:'launcher',level:'ERROR',text:String(error)}});
                    emit('client-error',{id:launchId});
                    if (!started) reject(error);
                }).finally(()=>{remove();running=null;emit('client-exited',{id:launchId});});
            });
        } finally { starting=false; }
    }
    async function invoke(name,args={}) {
        switch (name) {
            case 'get_options': return initialize();
            case 'sys_locale': return language;
            case 'setup_client': return {is_secure:true,nova:true};
            case 'check_system': case 'check_for_updates': return null; // No unsigned/fake updater.
            case 'get_languages': return []; // Bundled catalogs; no upstream translation service.
            case 'store_options': return save(args.options);
            case 'login_offline':
                await mutate(()=>command('nova_offline_profile',{name:args.username,remember:true}));
                return account((await readStatus()).account);
            case 'login_microsoft_device_code': case 'login_microsoft_webview':
                // Both original choices use the cancellable Nova device-code flow, never donor token serialization.
                await mutate(()=>command('nova_login',{remember:true}));
                return account((await readStatus()).account);
            case 'cancel_login': requireNative(); return command('nova_cancel_login');
            case 'logout': await mutate(()=>command('nova_logout')); return null;
            case 'refresh': {const s=await readStatus(); if (!s.account) throw new Error('Minecraft account unavailable'); return account(s.account);}
            case 'request_build': return build();
            case 'fetch_changelog': return {changelog:status?.installed ? 'Verified Nova distribution. Spectre migration is under development; this installed release may predate it.' : 'No Nova client installed. Only a published, verified distribution can be launched.'};
            case 'request_mods': return []; // Managed client/API are not optional donor Maven mods.
            case 'get_custom_mods':
                if (!native || status?.modpacks_supported===false) return [];
                {const catalog=await command('nova_modpack_status'); return catalog.files.map(row=>({name:row.artifact.file,title:row.artifact.file,enabled:row.enabled,
                    required:false,source:{type:'local',fileName:row.artifact.file},version:row.changed?'CHANGED — review required':null}));}
            case 'get_marketplace_library': return {liquidbounce:(latest || status?.installed?.manifest)?.version || null,minecraft:status?.minecraft || null,
                selection:null,notice:{kind:'offline',error:'LiquidBounce marketplace is not a Nova service.'},sections:[]};
            case 'get_fabric_versions': return {recommended:status?.fabric_loader,versions:status?[{version:status.fabric_loader}]:[]};
            case 'request_build_page': return {page:1,pages:1,total:0,latest:true,nightly:false,builds:[]};
            case 'client_account': return null;
            case 'client_account_authenticate': case 'client_account_logout': return unsupported('LiquidBounce premium accounts');
            case 'fetch_blog_posts': return {items:[]}; // Never invent dated release/news cards.
            case 'get_java_distributions': return [];
            case 'get_launcher_version': return status?.launcher_version || 'design preview';
            case 'default_data_folder_path': return status?.data_path || '';
            case 'sys_memory': requireNative(); return command('nova_system_memory');
            case 'get_minecraft_installation': return null; // No implicit vanilla-world linking.
            case 'list_instances': return running?[running]:[];
            case 'run_client': return run();
            case 'terminate': requireNative(); return command('nova_stop');
            default: return unsupported(name);
        }
    }
    function listen(name,handler) {
        if (!handlers.has(name)) handlers.set(name,new Set());
        handlers.get(name).add(handler);
        return Promise.resolve(()=>handlers.get(name)?.delete(handler));
    }
    function dispose() {disposed=true;releases.splice(0).forEach(fn=>fn());handlers.clear();}
    return {invoke,listen,dispose,isNative:()=>native};
}
