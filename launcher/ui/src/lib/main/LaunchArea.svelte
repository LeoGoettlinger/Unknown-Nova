<script>
    import { createEventDispatcher } from "svelte";
    import ButtonLaunchArea from "./ButtonLaunchArea.svelte";
    import Instances from "./Instances.svelte";
    import { _ } from "svelte-i18n";

    export let versionInfo;
    export let mcVersion;
    export let clientVersion;
    export let instances = [];
    export let instance = null;
    export let canLaunch = true;

    const dispatch = createEventDispatcher();

    export let pending = false;
    export let native = false;
    export let selectedName = 'Nova Standardinstanz';
</script>

<div class="launch-area">
    <div class="version-info">
        <div class="banner" >
            <div class="title">{versionInfo.title}</div>
            <div class="date">{versionInfo.date}</div>
        </div>
    </div>

    <pre class="description">
        {versionInfo.description}
    </pre>

    <div class="instances">
        <Instances {instances} {clientVersion} {mcVersion} {selectedName} disabled={pending || !!instances.length} bind:instance on:showVersionSelect />
    </div>

    {#if instance}
        <div class="running-button-wrapper">
            <ButtonLaunchArea text={$_("launch.terminate")} active={true} on:click={() => dispatch("terminate")} /> 
            <ButtonLaunchArea text={$_("launch.log")} active={false} on:click={() => dispatch("showClientLog")} />  
        </div>
    {:else if pending}
        <ButtonLaunchArea text="Vorbereitung abbrechen" active={true} disabled={!native} on:click={() => dispatch("cancel")}/>
    {:else}
        <ButtonLaunchArea
                text="Nova spielen" launch={true}
                active={false}
                disabled={!canLaunch}
                on:click={() => dispatch("launch")}
        />
    {/if}
</div>

<style>
    .launch-area {
        flex-direction: column;
        display: flex;
        row-gap: 20px;
        max-height: 100%;
        overflow: hidden;
    }

    .version-info .banner {
        border-radius: 12px;
        height: 125px;
        background: linear-gradient(145deg,#51326b,#271831);
        border: 1px solid #70478d;
        background-size: cover;
        overflow: hidden;
        position: relative;
        display: flex;
        align-items: flex-end;
    }

    .version-info .banner .title {
        font-weight: 800;
        color: white;
        font-size: 18px;
        margin: 10px 20px;
    }

    .version-info .date {
        font-size: 12px;
        padding: 5px 12px;
        background-color: rgba(0, 0, 0, .58);
        color: white;
        border-radius: 4px;
        position: absolute;
        top: 8px;
        right: 8px;
    }

    .description {
        flex: 1;
        min-height: 64px;
        font-size: 12px;
        color: rgba(255, 255, 255, .5);
        overflow: auto;
        white-space: pre-line;
        font-family: "Inter", sans-serif;
        font-weight: 400;
        font-size: 12px;
        overflow-x: hidden;
    }

    .instances {
        max-height: 45vh;
        overflow-y: auto;
        padding-inline-end: 8px;
        scrollbar-gutter: stable;
    }

    .running-button-wrapper {
        display: grid;
        grid-template-columns: 1fr max-content;
        column-gap: 10px;
    }
</style>
