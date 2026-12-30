<script>
    import {fly} from "svelte/transition";
    import {onMount} from "svelte";
    import {_} from "svelte-i18n";

    const facts = [
        {title:'Dein Client. Dein Nova.',description:'Minecraft 26.2 und 26.3 in getrennten Spielverzeichnissen. Kein LiquidBounce-Client wird installiert.'},
        {title:'LiquidLauncher. Für Nova.',description:'Der bewährte Startkern und die ursprüngliche Launcher-Oberfläche — angepasst an Unknown Nova.'},
        {title:'Deine Welten bleiben deine.',description:'Geprüfte Downloads, getrennte Modpacks und bewusste Installationsschritte. Keine Übernahme deiner normalen Minecraft-Installation.'},
        {title:'Offen und nachvollziehbar.',description:'Quelloffen mit erhaltenen GPL- und CCBlueX-Hinweisen. Keine fremden Premiumdienste oder versteckten Log-Uploads.'}
    ];

    let currentFact = 0;

    function handlePrevClick(e) {
        if (currentFact <= 0) {
            currentFact = facts.length - 1;
        } else {
            currentFact--;
        }
    }

    function handleNextClick(e) {
        if (currentFact >= facts.length - 1) {
            currentFact = 0;
        } else {
            currentFact++;
        }
    }

    onMount(()=>{const interval=setInterval(handleNextClick,7000);return ()=>clearInterval(interval);});
</script>

<div class="wrapper">
    {#key currentFact}
        <div class="fact">
            <div class="title">{facts[currentFact].title}</div>
            <div class="description">{facts[currentFact].description}</div>
            <div class="buttons-wrapper">
                <button
                    type="button"
                    class="button-switch-fact"
                    on:click={handlePrevClick}
                >
                    <img src="img/icon/icon-prev.svg" alt={$_("common.previous")} />
                </button>
                <button
                    type="button"
                    class="button-switch-fact"
                    on:click={handleNextClick}
                >
                    <img src="img/icon/icon-next.svg" alt={$_("common.next")} />
                </button>
            </div>
        </div>
    {/key}
</div>

<style>
    .wrapper {
        position: relative;
    }

    .fact {
        position: absolute;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -50%);
        width: min(360px, 90%);
        display: flex;
        flex-direction: column;
        row-gap: 10px;
    }

    .title {
        font-size: 34px;
        color: white;
        font-weight: 600;
    }

    .description {
        font-size: 16px;
        color: rgba(255, 255, 255, 0.5);
    }

    .buttons-wrapper {
        display: flex;
        column-gap: 10px;
    }

    .button-switch-fact {
        height: 44px;
        width: 44px;
        border-radius: 50%;
        border: solid 2px rgba(255, 255, 255, 0.5);
        background-color: transparent;
        display: flex;
        align-items: center;
        justify-content: center;
        transition: ease background-color 0.2s;
        cursor: pointer;
    }

    .button-switch-fact:hover {
        background-color: rgba(255, 255, 255, 0.1);
    }
</style>
