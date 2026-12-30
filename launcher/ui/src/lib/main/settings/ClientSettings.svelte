<!-- LiquidLauncher client settings: Nova release channel replaces LiquidBounce branch/build API. -->
<script>
    import {createEventDispatcher} from 'svelte';
    import ButtonSetting from '../../settings/ButtonSetting.svelte';
    export let launcher;
    const snapshot=launcher.state;
    const dispatch=createEventDispatcher();
</script>
<h2>Unknown Nova</h2>
<p>Installiert: {$snapshot.status?.installed?.manifest.version || 'Noch kein Client installiert'}</p>
<p>Releasekanal: {$snapshot.status?.preview_channel?'Beta/Preview':'Stabil'} · Minecraft {$snapshot.status?.minecraft || 'zielgebunden'}</p>
<p>Zuletzt geprüft: {$snapshot.latest?.version || 'Keine Online-Releaseabfrage in dieser Sitzung'}</p>
<ButtonSetting text="Nova-Releases prüfen" disabled={!$snapshot.native || $snapshot.busy || $snapshot.status?.settings.offline_mode} on:click={()=>launcher.check()}/>
<ButtonSetting text="Nova installieren / aktualisieren" disabled={!$snapshot.native || $snapshot.busy || $snapshot.status?.settings.offline_mode} on:click={()=>launcher.install()}/>
<ButtonSetting text="Lokale Dateien prüfen (offline)" disabled={!$snapshot.native || $snapshot.busy || !$snapshot.status?.installed} on:click={()=>launcher.verify()}/>
<ButtonSetting text="Installierte Version reparieren" disabled={!$snapshot.native || $snapshot.busy || !$snapshot.status?.installed || $snapshot.status?.settings.offline_mode} on:click={()=>launcher.repair()}/>
<ButtonSetting text="Zusatzmods und Modpacks verwalten" disabled={$snapshot.busy || $snapshot.status?.modpacks_supported===false} on:click={()=>dispatch('manageMods')}/>
<p>Keine LiquidBounce-Installation, kein fremder Build-/Premiumdienst. Der Nova-Installer prüft Zielversion, Manifest und Datei-Hashes vor dem Start.</p>
<style>h2 {color:#f0dfff;font-size:18px;}p {color:#bdabc9;font-size:12px;line-height:1.6;}</style>
