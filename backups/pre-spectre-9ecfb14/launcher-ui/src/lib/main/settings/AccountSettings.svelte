<!-- Nova account controls in LiquidLauncher's settings surface. Tokens stay in the native OS keyring. -->
<script>
    import LoginModal from '../../login/loginmodal/LoginModal.svelte';
    import ButtonSetting from '../../settings/ButtonSetting.svelte';
    export let launcher;
    const snapshot=launcher.state;
</script>
{#if $snapshot.status?.account}
    <h2>{$snapshot.status.account.name}</h2>
    <p>{$snapshot.status.account.microsoft?'Microsoft / Minecraft-Konto':'Lokales Offline-Profil'}</p>
    <p>Keine Passwörter oder Tokens im Frontend. Gemerkte Konten werden ausschließlich im OS-Kontospeicher verwaltet. Abmelden entfernt die gespeicherte Nova-Anmeldung.</p>
    <ButtonSetting text="Abmelden / Profil wechseln" disabled={!$snapshot.native || $snapshot.busy} on:click={()=>launcher.logout()}/>
{:else}<LoginModal {launcher}/>{/if}
<style>h2 {font-size:18px;color:#e5cdfc;}p {font-size:12px;line-height:1.6;color:#c2adce;}</style>
