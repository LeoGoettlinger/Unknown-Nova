<!-- LiquidLauncher MainScreen: original header/launch/news/instance/settings/log composition.
     CCBlueX, GPL-3.0-or-later. Nova client adapter replaces LiquidBounce builds, premium and services. -->
<script>
    import {createEventDispatcher} from "svelte";
    import VerticalFlexWrapper from '../common/VerticalFlexWrapper.svelte';
    import MainHeader from './MainHeader.svelte';
    import ContentWrapper from './ContentWrapper.svelte';
    import LaunchArea from './LaunchArea.svelte';
    import NewsArea from './news/NewsArea.svelte';
    import ClientLog from './log/ClientLog.svelte';
    import Settings from './settings/Settings.svelte';
    import {instanceSelectionBlocked} from '../instances.js';

    export let launcher;
    const dispatch=createEventDispatcher();
    const snapshot=launcher.state;
    let logShown=false,settingsShown=false,settingsTab='General',instance=null;
    $: status=$snapshot.status;
    $: build=(status?.settings.offline_mode?null:$snapshot.latest) || status?.installed?.manifest;
    $: instances=$snapshot.running?[{id:$snapshot.pid,version:status?.minecraft,clientVersion:status?.installed?.manifest.version || '',username:status?.account?.name,state:'running',pid:$snapshot.pid}]:[];
    $: instance=instances[0] || null;
    $: starting=$snapshot.busy && !$snapshot.running;
    $: canLaunch=$snapshot.native && $snapshot.ready && !$snapshot.busy && !!status?.account && (status.modpacks_supported===false || !instanceSelectionBlocked($snapshot.instances));
    function showSettings(tab){settingsTab=tab;settingsShown=true;}
    async function runClient(){const ok=await launcher.play();if(ok===false)logShown=true;}
    async function closeSettings(){settingsShown=false;await launcher.action(async()=>{});}
</script>

{#if logShown}<ClientLog messages={$snapshot.logs} on:hideClientLog={()=>logShown=false}/>{/if}
{#if settingsShown}<Settings {launcher} bind:activeTab={settingsTab} on:hide={closeSettings}/>{/if}

<VerticalFlexWrapper blur={settingsShown || logShown}>
    <MainHeader account={status?.account} running={$snapshot.busy} progressState={$snapshot.progress} disabled={$snapshot.busy} on:showSettings={()=>status?.account?showSettings('General'):dispatch('showLogin')}/>
    <div class="feedback" aria-live="polite" data-target-scope>
        <p class="scope">Minecraft {status?.minecraft || '26.2 / 26.3'} · Unknown Nova · LiquidLauncher-Basis</p>
        {#if $snapshot.error}<p role="alert" class="error">{$snapshot.error}</p>{/if}
        {#if $snapshot.message}<p>{$snapshot.message}</p>{/if}
        {#if status?.modpacks_supported!==false && $snapshot.ready && instanceSelectionBlocked($snapshot.instances)}<p role="alert">Spielinstanzen benötigen Prüfung. Kein automatischer Standard-Fallback. <button on:click={()=>showSettings('Instances')} disabled={$snapshot.busy}>Auswahl prüfen</button></p>{/if}
    </div>
    <ContentWrapper>
        <LaunchArea
            versionInfo={{title:build?`Unknown Nova v${build.version}`:'Unknown Nova',date:status?.settings.offline_mode?'Offline':status?.preview_channel?'Beta-Kanal':'Releasekanal',description:build?`Minecraft ${build.minecraft} · Fabric ${build.fabric_loader} · Java ${build.java_major}\n\nNova-Client und Fabric API werden ausschließlich aus der geprüften Nova-Distribution installiert. Welten und Zusatzmods bleiben im gewählten Spielverzeichnis.\n\n${status?.settings.offline_mode?'Offline-Start: keine Releaseabfrage.':'Online-Start: die gespeicherte Update-Einstellung wird berücksichtigt.'}`:'Noch kein Release geladen. Online kannst du den Nova-Releasekanal prüfen. Ein vorhandener geprüfter Client bleibt offline startbar.'}}
            mcVersion={status?.minecraft || '26.2 / 26.3'} clientVersion={build?.version || '—'}
            {canLaunch} {instances} bind:instance
            pending={starting} native={$snapshot.native} selectedName={$snapshot.instances?.entries?.find(entry=>entry.id===$snapshot.instances?.selected)?.name || 'Nova Standardinstanz'}
            on:showVersionSelect={()=>showSettings('Client')} on:showClientLog={()=>logShown=true}
            on:launch={runClient} on:terminate={()=>launcher.stop()} on:cancel={()=>launcher.cancel()}
        />
        <NewsArea {launcher} on:showSettings={e=>showSettings(e.detail)} on:showClientLog={()=>logShown=true}/>
    </ContentWrapper>
</VerticalFlexWrapper>

<style>
    .feedback {color:#cbb4de;font-size:12px;overflow-wrap:anywhere;max-height:95px;overflow:auto;}
    .feedback p {padding:8px 0;}
    .error {color:#ffb3cd;}
    .feedback button {color:inherit;background:#392348;border:1px solid #795793;border-radius:5px;padding:4px;}
</style>
