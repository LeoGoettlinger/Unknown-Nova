// Nova client adapter for the supplied LiquidLauncher Window/MainScreen flow.
// The inherited Rust Minecraft launcher still starts Java. This module never downloads or runs a jar.
import {writable, get} from 'svelte/store';
import {invoke, isTauri} from '@tauri-apps/api/core';
import {listen} from '@tauri-apps/api/event';
import {progressLabel} from './progress.js';
import {instanceSelectionBlocked} from './instances.js';

export function createNovaLauncher({native = isTauri(), command = invoke, subscribe = listen} = {}) {
    const initial = {native, ready:!native, busy:false, modalBusy:false, running:false, pid:null, status:null, latest:null, instances:null, error:'', message:'', deviceCode:null, logs:[], progress:{max:1,value:0,label:'Bereit',speed:0}};
    const state = writable(initial);
    const patch = value => state.update(current => ({...current,...value}));
    let disposed=false, started=false;
    const listeners=[];
    function log(text,level='INFO') {
        state.update(s=>({...s,logs:[...s.logs,{kind:'launcher',level,text:String(text).slice(0,8192)}].slice(-500)}));
    }
    async function refresh() {
        const status=await command('nova_status');
        if(disposed)return;
        patch({status});
        if(status.modpacks_supported!==false) {
            // A failed/corrupt catalog must block launch, never choose the default game implicitly.
            patch({instances:null});
            patch({instances:await command('nova_pack_instances')});
        }
    }
    async function action(work,{startup=false}={}) {
        const s=get(state);
        if(disposed || !native || s.busy || s.modalBusy || (!s.ready && !startup))return false;
        patch({busy:true,error:'',message:''});
        let ok=true;
        try { await work(); }
        catch(error){ok=false;patch({error:String(error)});log(String(error),'ERROR');}
        finally {
            try {if(!disposed)await refresh();}
            catch(error){ok=false;if(!get(state).error)patch({error:String(error)});log(String(error),'ERROR');}
            patch({busy:false,deviceCode:null});
        }
        return ok;
    }
    async function updateData() {
        if(get(state).status?.settings.offline_mode)throw new Error('Offline-Modus: keine Releaseabfrage');
        patch({latest:await command('nova_latest')});
    }
    async function start() {
        if(started || disposed || !native)return;
        started=true;
        try {
            for(const [name,handler] of [
                ['nova-log',e=>log(e.payload)],
                ['nova-device-code',e=>patch({deviceCode:e.payload})],
                ['nova-running',e=>patch({running:true,pid:e.payload,progress:{...get(state).progress,label:'Minecraft läuft'}})],
                ['nova-progress',e=>{
                    const {type,value}=e.payload;
                    state.update(s=>({...s,progress:{...s.progress,...(type==='label'?{label:progressLabel(value)}:type==='max'?{max:Math.max(1,Number(value)||1)}:type==='progress'?{value:Number(value)||0}:type==='speed'?{speed:Number(value)||0}:{})}}));
                }]
            ]) {
                const unlisten=await subscribe(name,handler);
                if(disposed){unlisten();return;}
                listeners.push(unlisten);
            }
            if(disposed)return;
            await refresh();if(disposed)return;
            await action(async()=>{
                try {await command('nova_restore_account');}catch(error){patch({error:String(error)});log(String(error),'WARN');}
                if(disposed)return;
                await refresh();if(disposed)return;
                if(!get(state).status.settings.offline_mode) {
                    try {await updateData();}catch(error){log(`Releaseprüfung: ${error}`,'WARN');patch({message:'Kein aktueller Release abrufbar. Ein installierter Client bleibt verfügbar.'});}
                }
            },{startup:true});
        } catch(error){patch({error:String(error)});}
        finally{if(!disposed)patch({ready:true});}
    }
    function dispose(){disposed=true;listeners.splice(0).forEach(unlisten=>unlisten());}
    const api={state,start,dispose,refresh,action,setModalBusy:value=>patch({modalBusy:value===true}),
        check:()=>action(updateData),
        install:()=>action(()=>command('nova_install')),
        repair:()=>action(()=>command('nova_repair')),
        verify:()=>action(async()=>{const result=await command('nova_verify_files');patch({message:`${result.managed_files} verwaltete Dateien und ${result.additional_mods} Zusatzmods geprüft. Keine Dateien verändert.`});}),
        save:value=>action(()=>command('nova_settings',{value})),
        login:remember=>action(()=>command('nova_login',{remember:remember===true})),
        offline:(name,remember)=>action(()=>command('nova_offline_profile',{name,remember:remember===true})),
        logout:()=>action(()=>command('nova_logout')),
        update:()=>action(()=>command('nova_update_launcher')),
        clearLog:()=>patch({logs:[]}),
        openMicrosoft:()=>{
            const s=get(state);if(!native || !s.deviceCode || disposed)return Promise.resolve();
            return command('nova_open_microsoft',{url:s.deviceCode.url}).catch(error=>patch({error:String(error)}));
        },
        cancelLogin:()=>native && !disposed ? command('nova_cancel_login').catch(error=>patch({error:String(error)})):Promise.resolve(),
        cancel:()=>native && !disposed ? command('nova_cancel_work').catch(error=>patch({error:String(error)})):Promise.resolve(),
        stop:()=>native && !disposed ? command('nova_stop').catch(error=>patch({error:String(error)})):Promise.resolve(),
        play:()=>action(async()=>{
            const s=get(state);
            if(!s.status?.account)throw new Error('Zuerst ein Minecraft-Konto oder lokales Profil auswählen');
            if(s.status.modpacks_supported!==false && instanceSelectionBlocked(s.instances))throw new Error('Spielinstanzauswahl benötigt Prüfung; kein Standard-Fallback');
            patch({running:false,pid:null,progress:{max:1,value:0,label:'Spiel wird vorbereitet',speed:0}});
            try {await command('nova_play',{offline:s.status.settings.offline_mode});}
            finally {patch({running:false,pid:null,progress:{...get(state).progress,label:'Spiel beendet'}});}
        })
    };
    return api;
}
