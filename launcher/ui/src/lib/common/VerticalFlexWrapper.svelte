<script>
    export let blur;
</script>

<div class="wrapper" class:blur inert={blur ? true : undefined}>
    <slot />
</div>

<style>
    .wrapper {
        display: flex;
        height: 100%;
        min-height: 0;
        flex-direction: column;
        will-change: filter;
        transition: ease blur .2s;
    }

    .blur {
        pointer-events: none;
        user-select: none;
        filter: blur(5px);
    }
</style>
