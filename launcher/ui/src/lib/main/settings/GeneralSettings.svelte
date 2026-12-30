<!-- LiquidLauncher general settings, mapped only to Nova's actual persisted preferences. -->
<script>
    import ToggleSetting from '../../settings/ToggleSetting.svelte';
    import ButtonSetting from '../../settings/ButtonSetting.svelte';
    export let launcher;
    const snapshot=launcher.state;
    let offline=false,autoUpdate=false,loaded=false;
    $: if(!loaded && $snapshot.status){offline=$snapshot.status.settings.offline_mode;autoUpdate=$snapshot.status.settings.auto_update;loaded=true;}
</script>
<ToggleSetting title="Offline-Modus merken (auch nach Neustart keine Release-/Anmelde-/Updateaufrufe)" bind:value={offline} disabled={$snapshot.busy}/>
<ToggleSetting title="Client vor Online-Starts automatisch aktualisieren" bind:value={autoUpdate} disabled={$snapshot.busy}/>
<ButtonSetting text="Einstellungen speichern" disabled={!$snapshot.native || $snapshot.busy || !loaded} on:click={()=>launcher.save({...$snapshot.status.settings,offline_mode:offline,auto_update:autoUpdate})}/>
<ButtonSetting text="Signiertes Launcher-Update prüfen" disabled={!$snapshot.native || $snapshot.busy || offline || !$snapshot.status?.self_update_configured} on:click={()=>launcher.update()}/>
<p class="note">{$snapshot.status?.self_update_configured?'Eigener Nova-Updaterschlüssel konfiguriert.':'Kein signierter Nova-Selbstupdater in diesem Build konfiguriert. Kein fremder Updater.'}</p>
<p class="note">Launcher auf Basis von LiquidLauncher · © CCBlueX und Mitwirkende · GPL-3.0-or-later. Microsoft-Anmeldung und lokale Profile unter „Konto“. Keine LiquidBounce-Premiumdienste.</p>
<style>.note {font-size:12px;color:#c1acd0;line-height:1.6;}</style>
