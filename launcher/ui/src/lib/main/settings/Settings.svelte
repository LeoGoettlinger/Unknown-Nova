<!-- LiquidLauncher settings container/tabs; Nova-specific data and controls replace donor services. -->
<script>
    import {createEventDispatcher} from 'svelte';
    import SettingsContainer from '../../settings/SettingsContainer.svelte';
    import Tabs from '../../settings/tab/Tabs.svelte';
    import GeneralSettings from './GeneralSettings.svelte';
    import MinecraftSettings from './MinecraftSettings.svelte';
    import ClientSettings from './ClientSettings.svelte';
    import AccountSettings from './AccountSettings.svelte';
    import ModsSettings from './ModsSettings.svelte';
    import InstanceSettings from './InstanceSettings.svelte';
    export let launcher;
    export let activeTab='General';
    const snapshot=launcher.state;
    const dispatch=createEventDispatcher();
    const labels={General:'Allgemein',Minecraft:'Minecraft',Client:'Nova-Client',Account:'Konto',Mods:'Mods & Modpacks',Instances:'Instanzen'};
    let workspaceBusy=false;
    $: advanced=activeTab==='Mods';
</script>
<SettingsContainer title="Nova-Einstellungen" fill={true} wide={advanced} blocked={$snapshot.busy || workspaceBusy} on:hideSettings={()=>dispatch('hide')}>
    <Tabs slot="tabs" tabs={Object.keys(labels)} label={tab=>labels[tab]} disabled={tab=>$snapshot.busy || workspaceBusy || (['Mods','Instances'].includes(tab) && $snapshot.status?.modpacks_supported===false)} bind:activeTab/>
    {#if activeTab==='General'}<GeneralSettings {launcher}/>
    {:else if activeTab==='Minecraft'}<MinecraftSettings {launcher}/>
    {:else if activeTab==='Client'}<ClientSettings {launcher} on:manageMods={()=>activeTab='Mods'}/>
    {:else if activeTab==='Account'}<AccountSettings {launcher}/>
    {:else if activeTab==='Instances'}<InstanceSettings {launcher}/>
    {:else if activeTab==='Mods'}<ModsSettings onBusyChange={value=>{workspaceBusy=value;launcher.setModalBusy(value);}}/>
    {/if}
</SettingsContainer>
