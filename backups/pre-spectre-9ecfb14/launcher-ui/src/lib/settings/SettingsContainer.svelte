<script>
    import { fly } from "svelte/transition";
    import {modalFocus} from "../modal-focus.js";
    import { createEventDispatcher } from "svelte";

    export let title;
    export let fill = false;
    export let wide = false;
    export let blocked = false;

    const dispatch = createEventDispatcher();

    function handleHideClick(e) {
        if(!blocked) dispatch("hideSettings");
    }
</script>

<div class="container" role="dialog" aria-modal="true" aria-label={title} tabindex="-1" use:modalFocus={{blocked,close:()=>dispatch("hideSettings")}} class:wide class:fill>
    <div class="header">
        <div class="title">{title}</div>
        <button class="button-hide" disabled={blocked} aria-label="Einstellungen schließen" on:click={handleHideClick}>
            <img class="icon" src="img/icon/icon-button-close.svg" alt="hide">
        </button>
    </div>

    <slot name="tabs" />

    <div class="settings" id="main-content" tabindex="-1">
        <slot />
    </div>
</div>

<style>
    .container {
        width: min(680px, calc(100vw - 48px));
        position: fixed;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -50%);
        background-color: rgba(22, 12, 31, 0.98);
        backdrop-filter: blur(10px);
        padding: 25px;
        border-radius: 6px;
        z-index: 1000;
        max-height: calc(100% - 48px);
        overflow: hidden;
        display: flex;
        flex-direction: column;
        box-shadow: 0 0 10px rgba(0, 0, 0, 0.5);
    }

    .container.wide {width:calc(100vw - 48px);}
    .container.fill {
        height: calc(100% - 48px);
    }

    .header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 20px;
    }

    .title {
        font-size: 16px;
        color: white;
    }

    .button-hide {
        background-color: transparent;
        border: none;
        cursor: pointer;
    }

    .settings {
        background-color: rgba(0, 0, 0, 0.26);
        padding: 10px;
        border-radius: 6px;
        display: flex;
        flex-direction: column;
        row-gap: 20px;
        min-height: 0;
        flex: 1;
        overflow: auto;
    }
</style>