<!-- LiquidLauncher Minecraft settings, adapted to Nova's pinned Java 25 and isolated game directories. -->
<script>
    import ButtonSetting from '../../settings/ButtonSetting.svelte';
    export let launcher;
    const snapshot=launcher.state;
    let memory=4096,javaPath='',loaded=false;
    $: if(!loaded && $snapshot.status){memory=$snapshot.status.settings.memory_mb;javaPath=$snapshot.status.settings.java_path;loaded=true;}
</script>
<p>Minecraft {$snapshot.status?.minecraft || '26.2 / 26.3'} · Fabric {$snapshot.status?.fabric_loader || 'zielgebunden'} · Java 25</p>
<label>Arbeitsspeicher: {memory} MiB<input type="range" min="2048" max="32768" step="512" bind:value={memory} disabled={$snapshot.busy}/></label>
<label>Eigener Java-25-Pfad<input type="text" maxlength="4096" bind:value={javaPath} placeholder="Leer: geprüfte Temurin-Runtime verwenden" disabled={$snapshot.busy}/></label>
<ButtonSetting text="Startumgebung speichern" disabled={!$snapshot.native || $snapshot.busy || !loaded} on:click={()=>launcher.save({...$snapshot.status.settings,memory_mb:Number(memory),java_path:javaPath})}/>
<p class="note">Datenverzeichnis: <code>{$snapshot.status?.data_path || 'Nur in der nativen Anwendung verfügbar'}</code></p>
<p class="note" data-target-workspace>Spielverzeichnisse bleiben von deiner normalen Minecraft-Installation getrennt. Für das andere Minecraft-Ziel den Launcher separat mit <code>--minecraft-target=26.2</code> bzw. <code>--minecraft-target=26.3</code> starten. Keine Weltmigration oder Übernahme von Modpacks zwischen Versionen.</p>
<style>p,label {color:#d7c5e4;font-size:12px;line-height:1.6;} label {display:grid;gap:8px;} input[type=text] {background:#21152d;color:#eee1fa;border:1px solid #76508e;border-radius:6px;padding:10px;} .note {color:#b4a0c4;overflow-wrap:anywhere;} input[type=range] {accent-color:#b390e5;appearance:auto;}</style>
