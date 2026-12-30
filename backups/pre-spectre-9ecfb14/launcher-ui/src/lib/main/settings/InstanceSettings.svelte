<!-- Explicit Nova game-directory selection in LiquidLauncher's instance/settings flow. -->
<script>
    import {invoke} from '@tauri-apps/api/core';
    import ButtonSetting from '../../settings/ButtonSetting.svelte';
    import {instanceSelectionBlocked} from '../../instances.js';
    export let launcher;
    const snapshot=launcher.state;
    $: catalog=$snapshot.instances;
    async function select(id){await launcher.action(()=>invoke('nova_pack_instance_select',{id}));}
</script>
<h2>Spielinstanzen · Minecraft {$snapshot.status?.minecraft || 'zielgebunden'}</h2>
{#if $snapshot.status?.modpacks_supported===false}
    <p>Für dieses Minecraft-Ziel wird nur das eigene getrennte Nova-Spielverzeichnis verwendet. Keine Übernahme von 26.2-Modpacks.</p>
{:else}
    {#if instanceSelectionBlocked(catalog)}<p role="alert">Spielinstanzauswahl benötigt Prüfung. Kein automatischer Standard-Fallback.</p>{/if}
    <ButtonSetting text="Instanzliste neu prüfen" disabled={!$snapshot.native || $snapshot.busy} on:click={()=>launcher.action(async()=>{})}/>
    <fieldset disabled={!$snapshot.native || $snapshot.busy}>
        <legend>Spielverzeichnis ausdrücklich auswählen</legend>
        <label><input type="radio" name="nova-pack" checked={!!catalog && catalog.selected===null && !catalog.selection_error} on:change={()=>select(null)}/> Nova Standardinstanz</label>
        {#each catalog?.entries || [] as entry (entry.id)}
            <label><input type="radio" name="nova-pack" checked={catalog.selected===entry.id} on:change={()=>select(entry.id)}/> {entry.name}</label>
        {/each}
    </fieldset>
    {#each catalog?.issues || [] as issue}<p role="alert">{typeof issue==='string'?issue:JSON.stringify(issue)}</p>{/each}
    <p>Vorhandene Instanzen bleiben erhalten. Kein Löschen, Archivieren, automatischer Wechsel oder gleichzeitiger Mehrfachstart. Die erweiterte Pack-Importoberfläche des verworfenen Launchers ist nicht mehr eingebettet.</p>
{/if}
<style>h2 {font-size:16px;color:#ebd7ff;}p,legend,label {font-size:12px;color:#c5b0d4;line-height:1.6;}fieldset {border:1px solid #62417a;padding:14px;border-radius:8px;}label {display:flex;gap:10px;padding:10px;align-items:center;}</style>
