<script>
    import { createEventDispatcher } from "svelte";
    import { _ } from "svelte-i18n";

    export let username;
    export let accountType;
    export let disabled = false;

    const dispatch = createEventDispatcher();
</script>

<div class="account">
    <span class="avatar" aria-hidden="true">{username?.[0]?.toUpperCase() || "N"}</span>
    <div class="details">
        <div class="username">{username || "Nicht angemeldet"}</div>
        <div class="type">{accountType === "Offline" ? $_("account.offline") : accountType === "Premium" ? "Microsoft" : accountType}</div>
    </div>
    <button class="button-settings" type="button" on:click={() => dispatch("showSettings")} {disabled} aria-label="Konten und Einstellungen" >
        <img class="icon" src="img/icon/icon-cog.svg" alt={$_("common.settings")}>
    </button>
</div>

<style>
    .account {
        display: grid;
        grid-template-columns: max-content auto max-content;
        background-color: rgba(0, 0, 0, .36);
        height: 50px;
        border-radius: 6px;
        padding: 8px 12px;
        gap: 8px;
        align-items: center;
        min-width: 200px;
    }

    .avatar {
        border-radius: 50%;
        height: 35px;
        width: 35px;
        overflow: hidden;
        display: grid;
        place-items: center;
        background: #493057;
        color: #ecd8ff;
    }

    .details {
        font-size: 11px;
    }

    .details .username {
        color: white;
        font-weight: 600;
    }

    .details .type {
        color: rgba(255, 255, 255, .5);
        font-weight: 600;
    }

    .button-settings {
        background-color: transparent;
        border: none;
        display: flex;
        align-items: center;
        cursor: pointer;
    }
</style>