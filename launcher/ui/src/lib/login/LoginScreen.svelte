<script>
    import {createEventDispatcher} from "svelte";
    import ButtonClose from "../common/ButtonClose.svelte";
    import Logo from "../common/Logo.svelte";
    import SocialBar from "../common/social/SocialBar.svelte";
    import TitleBar from "../common/TitleBar.svelte";
    import VerticalFlexWrapper from "../common/VerticalFlexWrapper.svelte";
    import Facts from "./Facts.svelte";
    import LoginModal from "./loginmodal/LoginModal.svelte";

    export let launcher;
    const dispatch=createEventDispatcher();
</script>

<VerticalFlexWrapper blur={false}>
    <TitleBar>
        <Logo />
        <ButtonClose />
    </TitleBar>
    
    <div class="main-section-wrapper">
        <Facts />

        <LoginModal {launcher}/>
    </div>

    <button class="later" data-login-later on:click={()=>dispatch("dismiss")}>Launcher ohne Anmeldung öffnen</button>
    <SocialBar />
</VerticalFlexWrapper>

<style>
    .later {background:#39234b;color:#dec4f5;padding:10px;border:1px solid #77528f;border-radius:6px;align-self:flex-end;margin-bottom:10px;}
    .main-section-wrapper {
        display: grid;
        grid-template-columns: minmax(0,1fr) max-content;
        flex: 1;
        padding: 0 25px;
        margin-bottom: 20px;
    }
</style>