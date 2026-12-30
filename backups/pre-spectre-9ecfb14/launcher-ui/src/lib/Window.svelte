<!-- Adapted from the supplied LiquidLauncher Window.svelte, CCBlueX, GPL-3.0-or-later.
     Nova replaces the LiquidBounce client/API, not the inherited Minecraft/Java launcher. -->
<script>
    import {onMount} from 'svelte';
    import MainScreen from './main/MainScreen.svelte';
    import LoginScreen from './login/LoginScreen.svelte';
    import LoadingScreen from './main/LoadingScreen.svelte';
    import {createNovaLauncher} from './nova-launcher.js';
    import '../i18n.js';

    const launcher=createNovaLauncher();
    const snapshot=launcher.state;
    let loginShown=false;
    onMount(()=>{launcher.start();return ()=>launcher.dispose();});
</script>

<svelte:head><title>Unknown Nova Launcher</title></svelte:head>
<div class="window shell" data-launcher-base="LiquidLauncher" data-ready={$snapshot.ready} data-busy={$snapshot.busy || $snapshot.modalBusy}>
    {#if !$snapshot.native}
        <div class="preview-note" role="note">Design-Vorschau im Browser · hier werden keine Aktionen simuliert.</div>
    {/if}
    {#if $snapshot.native && !$snapshot.ready}
        <LoadingScreen progressState={$snapshot.progress}/>
    {:else if loginShown && !$snapshot.status?.account}
        <LoginScreen {launcher} on:dismiss={()=>loginShown=false}/>
    {:else}
        <MainScreen {launcher} on:showLogin={()=>loginShown=true}/>
    {/if}
</div>

<style>
    .window { background:radial-gradient(ellipse at 70% 0,#43235760,transparent 65%),#120e1b; width:100vw; height:100vh; padding:28px; overflow:hidden; }
    .preview-note { color:#cbb6e6; font-size:11px; margin:-12px 0 14px; text-align:center; }
    @media(max-width:850px) { .window {padding:18px;} }
</style>
