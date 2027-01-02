<div class="wrapper">
    <slot />
</div>

<style>
    .wrapper {
        background-color: rgba(11, 6, 18, 0.6);
        border-radius: 12px;
        flex: 1;
        display: grid;
        grid-template-columns: 300px minmax(0, 1fr);
        padding: 24px;
        column-gap: 24px;
        overflow: hidden;
        min-height: 0;
        border: 1px solid #48315c;
    }
    @media(max-width:850px) { .wrapper {grid-template-columns:260px minmax(0,1fr);padding:16px;column-gap:16px;} }
</style>
