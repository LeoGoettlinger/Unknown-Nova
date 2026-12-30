<!-- LiquidLauncher login modal, adapted to Nova's cancellable device-code auth and OS keyring. -->
<script>
    import ModalButton from './ModalButton.svelte';
    import ModalInput from './ModalInput.svelte';
    import RippleLoader from '../../common/RippleLoader.svelte';
    export let launcher;
    const snapshot=launcher.state;
    let offlineUsername='',remember=false;
</script>

<div class="modal">
    <div class="title">Unknown Nova</div>
    {#if $snapshot.error}<p role="alert" class="hint">{$snapshot.error}</p>{/if}
    {#if $snapshot.busy}
        <div aria-live="polite">
            {#if $snapshot.deviceCode}
                <p class="hint">Diesen Code nur auf der offiziellen Microsoft-Anmeldeseite eingeben:</p>
                <div class="code-box"><strong class="code-text">{$snapshot.deviceCode.code}</strong></div>
                <button class="inline-link" on:click={()=>launcher.openMicrosoft()}>Microsoft im Browser öffnen</button>
                <p class="hint">{$snapshot.deviceCode.url}</p>
            {:else}<RippleLoader size={60}/><p class="hint">Anmeldung wird vorbereitet …</p>{/if}
        </div>
        <ModalButton text="Anmeldung abbrechen" primary={false} on:click={()=>launcher.cancelLogin()}/>
    {:else}
        <p class="hint">Melde dich mit deinem Minecraft-Konto an. Kein LiquidBounce-Konto nötig; Nova fragt kein Microsoft-Passwort ab.</p>
        <label class="remember"><input type="checkbox" bind:checked={remember}/> Konto ausdrücklich auf diesem Gerät merken (OS-Kontospeicher)</label>
        <ModalButton text="Mit Microsoft anmelden" primary={true} disabled={!$snapshot.native || !$snapshot.ready || $snapshot.status?.settings.offline_mode} on:click={()=>launcher.login(remember)}/>
        <div class="divider">Lokales Profil</div>
        <ModalInput placeholder="Spielername (1–16 Zeichen)" bind:value={offlineUsername}/>
        <ModalButton text="Lokales Offline-Profil verwenden" primary={false} disabled={!$snapshot.native || !$snapshot.ready || !/^[a-zA-Z0-9_]{1,16}$/.test(offlineUsername)} on:click={()=>launcher.offline(offlineUsername,remember)}/>
        <p class="hint">Ein lokales Profil ist kein Premiumkonto und erlaubt keine Anmeldung an Online-Mode-Servern. Offline-Start benötigt bereits installierte Spieldateien.</p>
    {/if}
</div>

<style>
    .modal {
        background-color: rgba(0, 0, 0, 0.26);
        padding: 30px;
        border-radius: 12px;
        width: 320px;
        display: flex;
        flex-direction: column;
        row-gap: 15px;
    }

    .title {
        color: white;
        font-size: 22px;
        margin: 0 auto;
        position: relative;
        width: max-content;
        margin-bottom: 40px;
    }

    .title::after {
        content: "";
        position: absolute;
        height: 5px;
        width: calc(100% - 10px);
        left: 50%;
        bottom: -20px;
        transform: translateX(-50%);
        background-color: #b18ae3;
        border-radius: 5px;
    }

    .divider {
        display: flex;
        align-items: center;
        gap: 12px;
        margin: -5px 20px;
        color: rgba(255, 255, 255, .4);
        font-size: 12px;
        font-weight: 600;
        text-transform: uppercase;
        letter-spacing: 1px;
    }

    .divider::before,
    .divider::after {
        content: "";
        flex: 1;
        height: 1px;
        background: rgba(255, 255, 255, .15);
    }

    .hint {
        color: rgba(255, 255, 255, 0.5);
        font-size: 12px;
        text-align: center;
        line-height: 1.4;
        padding: 0 6px;
    }

    .inline-link {
        background: none;
        border: none;
        padding: 0;
        margin: 0;
        color: #b18ae3;
        font-weight: 600;
        font-size: inherit;
        font-family: inherit;
        cursor: pointer;
        text-decoration: underline;
    }

    .code-box {
        display: flex;
        align-items: center;
        column-gap: 8px;
        height: 54px;
        padding: 0 8px 0 16px;
        border-radius: 8px;
        background: rgba(0, 0, 0, .26);
    }

    .code-text {
        flex: 1;
        min-width: 0;
        color: white;
        font-size: 21px;
        font-weight: 700;
        letter-spacing: 3px;
        white-space: nowrap;
    }

    @keyframes pulse {
        0%, 100% { opacity: .35; transform: scale(.8); }
        50% { opacity: 1; transform: scale(1); }
    }

.remember {font-size:11px;color:#c7b4d9;line-height:1.6;}.remember input {appearance:auto;vertical-align:middle;} .code-text {user-select:all;} .inline-link {overflow-wrap:anywhere;}</style>
