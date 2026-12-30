<script>
    import VerticalFlexWrapper from "../common/VerticalFlexWrapper.svelte";
    import TitleBar from "../common/TitleBar.svelte";
    import Logo from "../common/Logo.svelte";
    import ButtonClose from "../common/ButtonClose.svelte";
    import StatusBar from "./statusbar/StatusBar.svelte";
    import ProgressStatus from "./statusbar/ProgressStatus.svelte";
    import RippleLoader from "../common/RippleLoader.svelte";

    export let progressState = null;
</script>

<VerticalFlexWrapper blur={false}>
    <TitleBar>
        <Logo />
        {#if progressState}
            <StatusBar>
                <ProgressStatus {...progressState} />
            </StatusBar>
        {/if}
        <ButtonClose />
    </TitleBar>

    <div class="loading-circle">
        <RippleLoader size={80}/>
    </div>
</VerticalFlexWrapper>

<style>
    .loading-circle {
        position: absolute;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -50%);
    }
</style>
