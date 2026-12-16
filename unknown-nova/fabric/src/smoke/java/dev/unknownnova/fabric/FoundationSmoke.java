package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.Setting;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

/** CI-only actual-bootstrap smoke. Synthetic KeyMapping click, no physical keyboard or world.
 * Tests canonical registrations/search, default-off and safe no-world lifecycle, timer and shared UI.
 * Does not prove movement, inventories, death/hardcore, HUD/ESP or world transitions.
 */
public final class FoundationSmoke implements ClientModInitializer {
    private int ticks,frames,phase=-1;
    private ModuleRegistry modules;
    private ProgressTimerModule timers;
    private NovaClient nova;
    private Screen screen;
    private NovaScreen workspace;
    private boolean done;
    private String stage="waiting-for-initial-screen";
    private static final List<String> IDS=List.of("progress-timers","sprint","auto-tool","auto-respawn","player-esp","fullbright","hud-privacy","auto-totem","auto-replenish","zoom","world-info","sound-detector","time-changer","staff-detector","amethyst-scanner");
    @SuppressWarnings("unchecked") private <T> void setSetting(String module,String setting,T value) {
        var definition=modules.definitions().stream().filter(d->d.id().equals(module)).findFirst().orElseThrow();
        ((Setting<T>)definition.settings().stream().filter(s->s.id().equals(setting)).findFirst().orElseThrow()).set(value);
    }
    private static net.minecraft.client.input.MouseButtonEvent pointer(double x,double y,int button){
        return pointer(x,y,button,false);
    }
    private static net.minecraft.client.input.MouseButtonEvent pointer(double x,double y,int button,boolean shift){
        return new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(button,shift?1:0));
    }
    private void testProgressPrecision(ProgressScreen.Preview preview){
        var progress=timers.milestones();var initial=progress.layout(preview.width,preview.height);
        if(!preview.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT,0,0))
            || progress.layout(preview.width,preview.height).x()!=initial.x()+1 || progress.yPercent()!=62.3)throw new IllegalStateException("Arrow must move one logical GUI pixel without other-axis drift");
        int before=progress.layout(preview.width,preview.height).x();
        preview.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_LEFT,0,1));
        if(progress.layout(preview.width,preview.height).x()!=before-10)throw new IllegalStateException("Shift arrow must move ten logical GUI pixels");
        progress.setXPercent(1);progress.setYPercent(1);var near=progress.layout(preview.width,preview.height);
        double x=near.x()+8,y=near.y()+8;
        if(!pointer(x,y,0,true).hasShiftDown())throw new IllegalStateException("Invalid synthetic Shift modifier fixture");
        preview.mouseClicked(pointer(x,y,0,true),false);preview.mouseReleased(pointer(x,y,0,true));
        if(progress.xPercent()!=1 || progress.yPercent()!=1)throw new IllegalStateException("Shift click must not snap without a drag");
        preview.mouseClicked(pointer(x,y,0),false);
        preview.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT,0,0));
        if(progress.xPercent()!=1 || progress.yPercent()!=1)throw new IllegalStateException("Arrow must not interleave with an active mouse gesture");
        double centerX=(preview.width-near.width())/2d,centerY=(preview.height-near.height())/2d;
        var destination=pointer(centerX+8+2,centerY+8+2,0,true);
        preview.mouseDragged(destination,20,20);preview.mouseReleased(destination);
        if(progress.xPercent()!=50 || progress.yPercent()!=50)throw new IllegalStateException("Shift drag/release must commit exact normalized centers");
        progress.setXPercent(37.7);progress.setYPercent(62.3);
        System.out.println("UNKNOWN_NOVA_PROGRESS_PRECISION_SCREEN_PASS: actual native KeyEvent/MouseButtonEvent handlers; one/ten logical GUI pixel steps, exact Shift-snapped center, no Shift-click drift or mixed mouse/key gesture; synthetic input, not physical keyboard/mouse/DPI approval");
    }
    private void testProgressDrag(net.minecraft.client.Minecraft client){
        stage="progress-preview-real-screen-mouse-dispatch";
        var progress=timers.milestones();progress.setXPercent(37.7);progress.setYPercent(62.3);
        var preview=(ProgressScreen.Preview)screen;testProgressPrecision(preview);var start=progress.layout(screen.width,screen.height);
        double x=start.x()+7.25,y=start.y()+9.5;
        if(preview.mouseClicked(pointer(x,y,1),false) || preview.mouseClicked(pointer(-1,-1,0),false))throw new IllegalStateException("Only left press inside HUD may begin dragging");
        if(!preview.mouseClicked(pointer(x,y,0),false) || !preview.mouseReleased(pointer(x,y,0)))throw new IllegalStateException("Preview did not handle left press/release");
        if(progress.xPercent()!=37.7 || progress.yPercent()!=62.3)throw new IllegalStateException("Click-only changed saved percentages");
        preview.mouseClicked(pointer(x,y,0),false);
        if(!preview.mouseDragged(pointer(-100,-100,0),-100,-100) || progress.xPercent()!=0 || progress.yPercent()!=0)throw new IllegalStateException("Native drag must clamp to top/left");
        if(!preview.mouseReleased(pointer(100000,100000,0)) || progress.xPercent()!=100 || progress.yPercent()!=100)throw new IllegalStateException("Native release must clamp/commit bottom/right");
        var end=progress.layout(screen.width,screen.height);preview.mouseClicked(pointer(end.x()+2,end.y()+2,0),false);
        preview.mouseDragged(pointer(0,0,0),-100,-100);preview.onClose();
        if(progress.xPercent()!=100 || progress.yPercent()!=100)throw new IllegalStateException("Close must cancel only unfinished drag");
        client.gui.setScreen(preview);
        end=progress.layout(screen.width,screen.height);preview.mouseClicked(pointer(end.x()+2,end.y()+2,0),false);preview.mouseDragged(pointer(0,0,0),-100,-100);
        preview.resize(screen.width+1,screen.height+1);
        if(progress.xPercent()!=100 || progress.yPercent()!=100 || preview.mouseReleased(pointer(0,0,0)))throw new IllegalStateException("Resize must cancel unfinished native gesture");
        if(timers.active() || timers.timers().running(0))throw new IllegalStateException("HUD editing enabled/started timers");
        progress.resetPosition();
        System.out.println("UNKNOWN_NOVA_PROGRESS_DRAG_SCREEN_PASS: actual native preview press/drag/release handlers, no-world/default-off, exact click-only percentages, bounded commit, close/resize rollback; synthetic calls, not physical mouse or pixel acceptance");
    }
    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(done)return;
            try {
                if(++ticks>1200)throw new IllegalStateException("Smoke tick deadline, screen="+(client.gui.screen()==null?"null":client.gui.screen().getClass().getSimpleName()));
                if(ticks<40)return;
                if(nova==null){
                    nova=FabricLoader.getInstance().getEntrypoints("client",ClientModInitializer.class).stream().filter(NovaClient.class::isInstance).map(NovaClient.class::cast).findFirst().orElseThrow();
                    modules=nova.registry();timers=nova.timerFeature();
                    if(!modules.definitions().stream().map(d->d.id()).toList().equals(IDS))throw new IllegalStateException("Wrong canonical registry");
                    for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Automatic activation");
                }
                if(phase==-1){
                    if(client.gui.screen() instanceof NovaScreen opened){
                        workspace=opened;screen=opened;frames=0;phase=0;
                        var search=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                        for(String name:List.of("Progress Timers","Sprint","Auto Tool","Auto Respawn","Player ESP","Fullbright","HUD Privacy","Auto Totem","Auto Replenish","Zoom","World Info","Sound Detector","Time Changer","Staff Detector","Amethyst Scanner")){
                            search.setValue(name);
                            if(screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).noneMatch(b->b.getMessage().getString().startsWith(name+" · DISABLED")))throw new IllegalStateException("Missing searchable feature");
                        }
                        search.setValue("");
                        ScreenEvents.afterExtract(screen).register((s,g,x,y,d)->frames++);
                    }else{
                        stage="synthetic-minus-binding-open";client.gui.setScreen(null); // Vanilla selects TitleScreen without a world.
                        KeyMapping.click(KeyMappingHelper.getBoundKeyOf(nova.workspaceBinding()));
                    }
                    return;
                }
                if(client.gui.screen()!=screen){
                    for(String id:IDS)if(modules.state(id)==ModuleRegistry.State.ENABLED)modules.disable(id);
                    phase=-1;screen=null;return; // Vanilla first-start onboarding may replace a screen.
                }
                if(frames<30)return;
                if(screen instanceof ModuleSettingsScreen || screen instanceof ObservationScreen){
                    var widgets=screen.children().stream().filter(net.minecraft.client.gui.components.AbstractWidget.class::isInstance).map(net.minecraft.client.gui.components.AbstractWidget.class::cast).toList();
                    for(int i=0;i<widgets.size();i++){
                        var a=widgets.get(i);if(!a.visible)continue;
                        if(a.getX()<0 || a.getY()<0 || a.getX()+a.getWidth()>screen.width || a.getY()+a.getHeight()>screen.height)throw new IllegalStateException("Settings widget outside viewport");
                        for(int j=0;j<i;j++){
                            var b=widgets.get(j);if(!b.visible)continue;
                            if(a.getX()<b.getX()+b.getWidth() && a.getX()+a.getWidth()>b.getX() && a.getY()<b.getY()+b.getHeight() && a.getY()+a.getHeight()>b.getY())throw new IllegalStateException("Settings widgets overlap");
                        }
                    }
                }
                if(phase==0){
                    stage="timer-settings-and-lifecycle";
                    modules.enable(ProgressTimerModule.ID);timers.timers().setDurationSeconds(0,2);timers.start(0);
                    if(!timers.timers().running(0))throw new IllegalStateException("Timer start");
                    timers.timers().pauseAll();if(timers.timers().running(0))throw new IllegalStateException("Timer pause");
                    screen=new TimerScreen(modules,timers,workspace);client.gui.setScreen(screen);
                    if(screen.children().stream().filter(EditBox.class::isInstance).count()!=3)throw new IllegalStateException("Timer duration controls");
                    phase=1;
                }else if(phase==1){
                    stage="shared-feature-settings";modules.disable(ProgressTimerModule.ID);
                    var definition=modules.definitions().stream().filter(d->d.id().equals("sprint")).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase=2;
                }else if(phase==2){
                    stage="numeric-feature-settings";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("auto-tool")).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);
                    if(screen.children().stream().noneMatch(EditBox.class::isInstance))throw new IllegalStateException("Missing numeric setting");
                    phase=3;
                }else if(phase==3){
                    stage="privacy-settings-warning";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("hud-privacy")).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase=4;
                }else if(phase==4){
                    stage="brightness-settings";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("fullbright")).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase=5;
                }else if(phase==5 || phase==6){
                    stage="inventory-module-settings";
                    String id=phase==5?"auto-totem":"auto-replenish";
                    var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase++;
                }else if(phase==7 || phase==8){
                    stage="view-module-settings";
                    String id=phase==7?"zoom":"world-info";
                    var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase++;
                }else if(phase==9 || phase==10){
                    stage="progress-editor-and-preview";
                    screen=phase==9?new ProgressScreen(workspace,timers):new ProgressScreen.Preview(workspace,timers);
                    client.gui.setScreen(screen);
                    if(phase==9 && screen.children().stream().filter(EditBox.class::isInstance).count()!=3)throw new IllegalStateException("Progress editor fields");
                    if(timers.active())throw new IllegalStateException("Editor/preview must not enable timers");
                    phase++;
                }else if(phase==11){
                    testProgressDrag(client);
                    stage="local-profile-screen";
                    screen=new ProfileScreen(workspace,nova.profileFeatures());client.gui.setScreen(screen);
                    if(screen.children().stream().filter(EditBox.class::isInstance).count()!=1)throw new IllegalStateException("Profile name field");
                    phase++;
                }else if(phase==12 || phase==13){
                    stage="sound-settings-and-empty-history";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("sound-detector")).findFirst().orElseThrow();
                    screen=phase==12?new ModuleSettingsScreen(workspace,modules,definition,nova.soundFeatures()):new SoundHistoryScreen(workspace,nova.soundFeatures());
                    client.gui.setScreen(screen);phase++;
                }else if(phase==14){
                    stage="time-changer-settings";
                    screen=new ModuleSettingsScreen(workspace,modules,modules.definitions().stream().filter(d->d.id().equals("time-changer")).findFirst().orElseThrow());client.gui.setScreen(screen);phase++;
                }else if(phase==15 || phase==16){
                    stage="passive-observation-settings";
                    var definition=modules.definitions().stream().filter(d->d.id().equals(phase==15?"staff-detector":"amethyst-scanner")).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition,nova.soundFeatures(),nova.observationFeatures());client.gui.setScreen(screen);phase++;
                }else if(phase>=17 && phase<=19){
                    stage="passive-observation-empty-screens";
                    screen=new ObservationScreen(workspace,nova.observationFeatures(),phase-17);client.gui.setScreen(screen);phase++;
                }else{
                    stage="no-world-feature-lifecycle";
                    for(String id:IDS){
                        modules.enable(id);modules.tick();
                        if(modules.state(id)!=ModuleRegistry.State.ENABLED)throw new IllegalStateException("Faulted no-world feature");
                        modules.disable(id);
                    }
                    if(nova.soundFeatures().registered() || !nova.soundFeatures().observations().isEmpty())throw new IllegalStateException("Sound listener/history leaked after no-world disable");
                    if(!modules.failures().isEmpty())throw new IllegalStateException("Feature failure history");
                    stage="visual-bridge-and-hud-delegation";
                    // Force transformation/required-hook validation even without entering a world.
                    Class.forName("net.minecraft.client.renderer.LightmapRenderStateExtractor");
                    Class.forName("net.minecraft.client.Camera");
                    if(NovaRendering.fov(90)!=90)throw new IllegalStateException("Disabled zoom bridge");
                    modules.enable("zoom");setSetting("zoom","hold-key",false);modules.tick();
                    if(NovaRendering.fov(90)!=90)throw new IllegalStateException("No-world zoom must delegate");
                    modules.disable("zoom");
                    if(NovaRendering.gamma(.5f)!=.5f)throw new IllegalStateException("Disabled gamma");
                    double savedGamma=client.options.gamma().get();
                    modules.enable("fullbright");
                    if(NovaRendering.gamma(.5f)!=16f)throw new IllegalStateException("Enabled gamma bridge");
                    setSetting("fullbright","gamma",1000d);modules.tick();
                    if(NovaRendering.gamma(.5f)!=1000f)throw new IllegalStateException("Published gamma setting");
                    nova.visualFeatures().worldChanged();
                    if(client.options.gamma().get()!=savedGamma)throw new IllegalStateException("Saved brightness modified");
                    if(NovaRendering.gamma(.5f)!=.5f)throw new IllegalStateException("Gamma restoration");
                    int[] calls={0};
                    var layers=java.util.Arrays.stream(VisualModules.Surface.values()).map(surface->nova.visualFeatures().wrap(surface,(g,d)->calls[0]++)).toList();
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=3)throw new IllegalStateException("Disabled privacy delegation");
                    modules.enable("hud-privacy");
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=3)throw new IllegalStateException("Enabled privacy suppression");
                    setSetting("hud-privacy","sidebar",false);modules.tick();
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=4)throw new IllegalStateException("Selective privacy setting delegation");
                    nova.visualFeatures().worldChanged(); // Simulated cleanup, NOT an actual world change.
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=7 || modules.state("hud-privacy")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Privacy cleanup delegation");
                    stage="inventory-no-world-and-empty-stack-guards";
                    if(nova.inventoryFeatures().attempts()!=0)throw new IllegalStateException("Inventory click without a world");
                    // 26.2/26.3 item default components are bound by a world connection.
                    // Constructing ordinary STONE stacks here is NOT a valid no-world fixture.
                    // Do not fake registry binding: nonempty count/component tests need a world.
                    if(InventoryModules.compatible(net.minecraft.world.item.ItemStack.EMPTY,net.minecraft.world.item.ItemStack.EMPTY))throw new IllegalStateException("Empty component guard");
                    if(!InventoryModules.sameStack(net.minecraft.world.item.ItemStack.EMPTY,net.minecraft.world.item.ItemStack.EMPTY))throw new IllegalStateException("Empty stack guard");
                    if(nova.observationFeatures().result()!=null || nova.observationFeatures().collecting() || !nova.observationFeatures().watch().members().isEmpty())throw new IllegalStateException("No-world observation retained state");
                    System.out.println("UNKNOWN_NOVA_OBSERVATION_SCREEN_PASS: fifteen canonical searches; both passive module settings and shared empty observation screens; no-world reads suppressed; synthetic UI, not physical input acceptance");
                    done=true;
                    System.out.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS: actual fifteen-feature bootstrap, synthetic minus KeyMapping open, all canonical searches, twenty-one themed screens each 30 frames and no-world enable/disable, required lightmap hook load, visual gamma bridge and HUD wrapper delegation, no-world inventory action suppression and empty-stack guards only; NOT physical input/world/gameplay/render acceptance");
                    client.stop();return;
                }
                frames=0;ScreenEvents.afterExtract(screen).register((s,g,x,y,d)->frames++);
            }catch(Exception error){
                done=true;
                System.err.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_FAIL: "+error.getClass().getSimpleName()+" detail="+error.getMessage()+" stage="+stage+" ticks="+ticks+" frames="+frames+" phase="+phase);
                error.printStackTrace();
                client.stop();
            }
        });
    }
}
