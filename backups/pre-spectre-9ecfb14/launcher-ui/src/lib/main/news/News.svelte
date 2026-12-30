<!-- LiquidLauncher news card, populated with actual Nova release/status actions rather than donor blog posts. -->
<script>
    import {createEventDispatcher} from 'svelte';
    export let title;
    export let bannerText;
    export let description;
    export let buttonText='Öffnen';
    export let disabled=false;
    export let page=undefined;
    const dispatch=createEventDispatcher();
</script>
<div class="news">
    <div class="banner"><div class="banner-text">{bannerText}</div></div>
    <div class="content">
        <div class="title-date"><div class="title">{title}</div></div>
        <div class="description">{description}</div>
        <button class="button-show-news" type="button" data-page={page} {disabled} on:click={()=>dispatch('action')}>{buttonText}</button>
    </div>
</div>

<style>
    .news {
        min-height: 170px;
        height: auto;
        border:1px solid #49305b;
        display: grid;
        grid-template-columns: 1fr;
        border-radius: 12px;
        overflow: hidden;
    }

    .banner {
        min-height:54px;
        background:linear-gradient(130deg,#49305e,#281a37);
        background-size: cover;
        display: flex;
        align-items: center;
        justify-content: center;
        position: relative;
        overflow: hidden;
    }

.banner-text {
        color: white;
        font-weight: 600;
        font-size: 20px;
        text-align: center;
    }

    .content {
        background-color: rgba(0, 0, 0, .26);
        padding: 10px;
        display: flex;
        flex-direction: column;
        row-gap: 5px;
        flex: 1;
        column-gap: 5px;
        overflow: hidden;
    }

    .content .title {
        color: white;
        font-weight: 600;
        font-size: 12px;
        margin-right: 5px;
    }

.content .description {
        font-size: 12px;
        color: rgba(255, 255, 255, .5);
        overflow: auto;
        flex: 1;
    }

    .content .button-show-news {
        border: none;
        background-color: #b18ae3;
        color: white;
        font-size: 12px;
        border-radius: 4px;
        height: 30px;
        transition: background-color ease .2s;
        padding: 0 10px;
        font-family: "Inter", sans-serif;
        cursor: pointer;
    }

    .content .button-show-news:hover {
        background-color: #9d74d0;
    }

    .content .title-date {
        display: grid;
        grid-template-columns: 1fr max-content;
    }
</style>