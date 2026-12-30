<!-- LiquidLauncher NewsArea. Nova uses its own manifest/status, without LiquidBounce blog calls. -->
<script>
    import {createEventDispatcher} from 'svelte';
    import SocialBar from '../../common/social/SocialBar.svelte';
    import News from './News.svelte';
    export let launcher;
    const snapshot=launcher.state;
    const dispatch=createEventDispatcher();
</script>
<div class="news-area">
    <div class="news-wrapper">
        <News bannerText="NOVA RELEASES" title={$snapshot.latest?`Version ${$snapshot.latest.version}`:'Dein Nova-Client'} description={$snapshot.status?.installed?`Installiert: ${$snapshot.status.installed.manifest.version}`:'Noch kein Nova-Client installiert. Nur geprüfte Nova-Distributionen werden verwendet.'} buttonText="Client & Versionen" disabled={$snapshot.busy} on:action={()=>dispatch('showSettings','Client')}/>
        <News page="mods" bannerText="DEINE MODS" title="Zusatzmods & Modpacks" description={$snapshot.status?.modpacks_supported===false?'Für dieses Minecraft-Ziel noch nicht freigegeben. Keine Übernahme von 26.2-Packs.':'Lokale Mods, Modrinth und isolierte Packinstanzen mit separater Vorschau, Downloadzustimmung und Aktivierung.'} buttonText="Mods verwalten" disabled={$snapshot.busy || $snapshot.status?.modpacks_supported===false} on:action={()=>dispatch('showSettings','Mods')}/>
        <News bannerText="STARTPROTOKOLL" title={$snapshot.running?'Minecraft läuft':'Einblick statt Rätselraten'} description="Suchbare lokale Ausgabe mit Schweregradfiltern und automatischem Scrollen. Keine Logdaten werden an einen fremden Server hochgeladen." buttonText="Protokoll öffnen" on:action={()=>dispatch('showClientLog')}/>
        <News bannerText="DEINE UMGEBUNG" title="Java, RAM & Offline-Modus" description="Verwaltete Java-25-Runtime oder eigener Java-Pfad. Explizite Offline-Einstellung und getrennte Datenverzeichnisse." buttonText="Einstellungen" disabled={$snapshot.busy} on:action={()=>dispatch('showSettings','Minecraft')}/>
    </div>
    <div class="social-bar-wrapper"><SocialBar/></div>
</div>

<style>
    .social-bar-wrapper {
        display: flex;
        justify-content: flex-end;
    }

    .news-area {
        display: flex;
        flex-direction: column;
        overflow: hidden;
    }

    .news-wrapper {
        display: grid;
        grid-template-columns: repeat(auto-fit,minmax(190px,1fr));
        grid-auto-rows: max-content;
        overflow: auto;
        flex: 1;
        margin-bottom:16px;
        gap: 16px;
    }

</style>
