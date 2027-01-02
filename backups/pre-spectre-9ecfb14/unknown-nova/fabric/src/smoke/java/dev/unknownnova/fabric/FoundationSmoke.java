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
    private HudLayoutScreen workflowPreview;
    private Integer soundHistoryLifetime;
    private dev.unknownnova.core.features.combined.RespawnHistory nativeRespawns;
    private dev.unknownnova.core.features.combined.WaypointBook.Point geometrySource,geometryReference;
    private String stage="waiting-for-initial-screen";
    private static final List<String> IDS=List.of("progress-timers","sprint","auto-tool","auto-respawn","player-esp","fullbright","hud-privacy","auto-totem","auto-replenish","zoom","world-info","camera-comfort","sound-detector","time-changer","staff-detector","amethyst-scanner","status-hud","tnt-timer","break-progress","inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud","item-counter","experience-hud","weather-hud","mount-hud","bow-charge","movement-odometer","target-hud","held-cooldowns","fall-monitor","glide-hud","inventory-delta","fishing-hud","food-info","enchantment-hud","container-summary","ammo-reserve","item-use-hud","chunk-position","armor-condition","air-supply","effect-timers","heading-hud","recovery-position","attack-cooldown","freecam","aim-assist","fly","anchor-macro","triggerbot");
    @SuppressWarnings("unchecked") private <T> void setSetting(String module,String setting,T value) {
        var definition=modules.definitions().stream().filter(d->d.id().equals(module)).findFirst().orElseThrow();
        ((Setting<T>)definition.settings().stream().filter(s->s.id().equals(setting)).findFirst().orElseThrow()).set(value);
    }
    private void testNewClickGui(){
        int originalWidth=workspace.width,originalHeight=workspace.height;
        byte[] before=nova.profileFeatures().snapshot();
        for(int[] viewport:new int[][]{{320,240},{640,360},{1024,600}}){
            workspace.resize(viewport[0],viewport[1]);
            var field=workspace.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();field.setValue("Fullbright");
            if(!button(workspace,"Fullbright · DISABLED").active)throw new IllegalStateException("New ClickGUI lost searchable native module control");
            var widgets=workspace.children().stream().filter(net.minecraft.client.gui.components.AbstractWidget.class::isInstance).map(net.minecraft.client.gui.components.AbstractWidget.class::cast).toList();
            for(int i=0;i<widgets.size();i++){
                var first=widgets.get(i);
                if(first.getX()<0 || first.getY()<0 || first.getX()+first.getWidth()>workspace.width || first.getY()+first.getHeight()>workspace.height)throw new IllegalStateException("New ClickGUI widget outside viewport");
                for(int j=0;j<i;j++){
                    var second=widgets.get(j);
                    if(first.getX()<second.getX()+second.getWidth() && second.getX()<first.getX()+first.getWidth() && first.getY()<second.getY()+second.getHeight() && second.getY()<first.getY()+first.getHeight())throw new IllegalStateException("New ClickGUI native controls overlap");
                }
            }
            if(viewport[0]==1024){press(workspace,"Details");if(!button(workspace,"Alle Einstellungen").active)throw new IllegalStateException("Wide ClickGUI inspector is not connected");}
        }
        workspace.resize(originalWidth,originalHeight);
        workspace.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue("");
        if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("ClickGUI search/resize/selection mutated profile");
        System.out.println("UNKNOWN_NOVA_NEW_CLICKGUI_PASS: actual native controls at 320x240, 640x360 and1024x600; no overlap, searchable modules, wide inspector and unchanged profile; synthetic logical viewports, not physical DPI/pixel approval");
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
        if(!preview.mouseDragged(pointer(-100,-100,0),-100,-100) || preview.previewBounds().x()!=4 || preview.previewBounds().y()!=4 || progress.xPercent()!=37.7 || progress.yPercent()!=62.3)throw new IllegalStateException("Native drag must clamp preview without pending setting writes");
        if(!preview.mouseReleased(pointer(100000,100000,0)) || progress.xPercent()!=100 || progress.yPercent()!=100)throw new IllegalStateException("Native release must clamp/commit bottom/right");
        var end=progress.layout(screen.width,screen.height);preview.mouseClicked(pointer(end.x()+2,end.y()+2,0),false);
        preview.mouseDragged(pointer(0,0,0),-100,-100);preview.onClose();
        if(progress.xPercent()!=100 || progress.yPercent()!=100)throw new IllegalStateException("Close must cancel only unfinished drag");
        client.gui.setScreen(preview);
        end=progress.layout(screen.width,screen.height);preview.mouseClicked(pointer(end.x()+2,end.y()+2,0),false);preview.mouseDragged(pointer(0,0,0),-100,-100);
        preview.resize(screen.width+1,screen.height+1);
        if(progress.xPercent()!=100 || progress.yPercent()!=100 || preview.mouseReleased(pointer(0,0,0)))throw new IllegalStateException("Resize must cancel unfinished native gesture");
        end=progress.layout(preview.width,preview.height);preview.mouseClicked(pointer(end.x()+2,end.y()+2,0),false);preview.mouseDragged(pointer(0,0,0),-100,-100);
        progress.setXPercent(23d);progress.setYPercent(71d);preview.onClose();
        if(progress.xPercent()!=23d || progress.yPercent()!=71d)throw new IllegalStateException("Progress cancellation overwrote external position edits");
        if(timers.active() || timers.timers().running(0))throw new IllegalStateException("HUD editing enabled/started timers");
        progress.resetPosition();
        System.out.println("UNKNOWN_NOVA_PROGRESS_DRAG_SCREEN_PASS: actual native preview press/drag/release handlers, no-world/default-off, exact click-only percentages, bounded commit, close/resize rollback; synthetic calls, not physical mouse or pixel acceptance");
    }
    private void testProgressAppearance(net.minecraft.client.Minecraft client)throws Exception{
        stage="progress-appearance-controls-and-scale-transactions";byte[] initial=nova.profileFeatures().snapshot();var model=timers.milestones();
        try{
            var editor=new ProgressScreen(workspace,timers);client.gui.setScreen(editor);press(editor,"Darstellung");
            if(!(client.gui.screen() instanceof ProgressScreen.Appearance appearance))throw new IllegalStateException("Appearance navigation");
            appearance.resize(320,240);
            var boxes=appearance.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
            var setters=appearance.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().equals("Setzen")).toList();
            boxes.get(0).setValue("150");setters.get(0).onPress(pointer(0,0,0));boxes.get(1).setValue("0");setters.get(1).onPress(pointer(0,0,0));
            press(appearance,"Palette: Nova");
            if(!model.appearance().equals(new dev.unknownnova.core.features.timers.ProgressStyle.Style(150,1,0)))throw new IllegalStateException("Native appearance setters");
            for(String bad:List.of("49","201","NaN","1.5")){boxes.get(0).setValue(bad);setters.get(0).onPress(pointer(0,0,0));if(model.appearance().scalePercent()!=150)throw new IllegalStateException("Invalid native scale accepted");}
            boxes.get(1).setValue("101");setters.get(1).onPress(pointer(0,0,0));if(model.appearance().opacityPercent()!=0)throw new IllegalStateException("Invalid opacity accepted");
            press(appearance,"Palette: Ozean");press(appearance,"Palette: Abend");
            press(appearance,"Vorschau");if(!(client.gui.screen() instanceof ProgressScreen.Preview))throw new IllegalStateException("Appearance preview navigation");
            client.gui.screen().onClose();if(client.gui.screen()!=appearance)throw new IllegalStateException("Appearance preview return");
            for(int scale:new int[]{50,100,200}){
                model.setScalePercent(scale);model.setXPercent(37.7);model.setYPercent(62.3);
                var preview=new ProgressScreen.Preview(appearance,timers);client.gui.setScreen(preview);preview.resize(960,540);
                var b=model.layout(960,540);if(!b.equals(preview.previewBounds()))throw new IllegalStateException("Dedicated preview scaled bounds");
                if(preview.mouseClicked(pointer(b.x()+b.width(),b.y(),0),false))throw new IllegalStateException("Scaled hitbox right edge");
                if(!preview.mouseClicked(pointer(b.x()+5,b.y()+5,0),false))throw new IllegalStateException("Scaled preview press");
                preview.mouseDragged(pointer(600,400,0),30,30);model.setScalePercent(scale==200?50:200);model.setScalePercent(scale);
                if(preview.mouseReleased(pointer(600,400,0)) || model.xPercent()!=37.7 || model.yPercent()!=62.3)throw new IllegalStateException("Dedicated preview scale ABA must cancel");
                var shared=new HudLayoutScreen(workspace,modules);client.gui.setScreen(shared);shared.resize(960,540);
                for(int n=0;n<4;n++){var selector=shared.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(w->w.getMessage().getString().startsWith("Anzeige:")).findFirst().orElseThrow();selector.onPress(pointer(0,0,0));}
                var a=shared.selectedBounds();if(a.x()!=b.x() || a.y()!=b.y() || a.width()!=b.width() || a.height()!=b.height())throw new IllegalStateException("Shared scaled geometry mismatch");
                if(!shared.mouseClicked(pointer(a.x()+5,a.y()+5,0),false))throw new IllegalStateException("Shared scaled press");
                shared.mouseDragged(pointer(600,400,0),30,30);model.setScalePercent(scale==200?50:200);model.setScalePercent(scale);
                if(shared.mouseReleased(pointer(600,400,0)) || model.xPercent()!=37.7 || model.yPercent()!=62.3)throw new IllegalStateException("Shared preview scale ABA must cancel");
            }
            var anchors=new HudLayoutScreen(workspace,modules);client.gui.setScreen(anchors);anchors.resize(960,540);press(anchors,"Karten: AUS");
            setSetting("world-info","hud-x",0d);setSetting("world-info","hud-y",50d);var anchorBounds=anchors.selectedBounds();
            if(!anchors.mouseClicked(pointer(anchorBounds.x()+2,anchorBounds.y()+2,0),false))throw new IllegalStateException("Anchor fixture press");
            anchors.mouseDragged(pointer(100,200,0),20,20);int originalScale=model.appearance().scalePercent();model.setScalePercent(50);model.setScalePercent(originalScale);
            if(anchors.mouseReleased(pointer(100,200,0)))throw new IllegalStateException("Other card scale ABA must cancel snap anchors");
            if(timers.active() || timers.timers().running(0))throw new IllegalStateException("Appearance activated timer");
            System.out.println("UNKNOWN_NOVA_PROGRESS_APPEARANCE_SCREEN_PASS: native bounded numeric controls, named palette cycle, preview/return, shared live geometry at50/100/200 percent and both editor scale-ABA cancellation; synthetic input/software extraction, not physical input/DPI/pixel approval");
        }finally{client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    private void testSprintNoWorld(net.minecraft.client.Minecraft client){
        stage="sprint-union-native-controls";byte[] initial=nova.profileFeatures().snapshot();var definition=modules.definitions().stream().filter(d->d.id().equals("sprint")).findFirst().orElseThrow();var added=new java.util.HashSet<String>();
        if(definition.settings().size()!=12)throw new IllegalStateException("Missing sprint controls");
        try{
            for(var option:definition.settings()){
                var screen=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(screen);screen.resize(320,240);Object old=option.value();
                var button=screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                for(int n=0;n<(old instanceof Boolean?2:option.choices().size());n++)button.onPress(pointer(0,0,0));
                if(!old.equals(option.value()))throw new IllegalStateException("Sprint control did not restore");
                if(!List.of("omnidirectional","avoid-water").contains(option.id()))added.add("setting.sprint."+option.id());
            }
            var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));added.forEach(legacy::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
            try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit sprint profile upgrade");}catch(IllegalArgumentException expected){}
            if(added.size()!=10||nova.profileFeatures().prepareUpgrade(text).additions().size()!=10)throw new IllegalStateException("Sprint upgrade fields");
            for(int mode=0;mode<5;mode++){setSetting("sprint","sprint-model",mode);modules.enable("sprint");modules.tick();if(SprintModule.canStart(null)!=null||SprintModule.beforeAttack(null))throw new IllegalStateException("Sprint no-world action leaked");modules.disable("sprint");}
            System.out.println("UNKNOWN_NOVA_SPRINT_SCREEN_PASS: all12 actual native controls, five no-world model lifecycles and explicit10-field upgrade; no physical-input or world proof");
        }finally{modules.disable("sprint");nova.profileFeatures().apply(initial);}
    }
    private void testAutoToolNoWorld(net.minecraft.client.Minecraft client){
        stage="auto-tool-donor-controls";byte[] initial=nova.profileFeatures().snapshot();var extra=new java.util.HashSet<String>();
        var definition=modules.definitions().stream().filter(d->d.id().equals("auto-tool")).findFirst().orElseThrow();
        if(definition.settings().size()!=32)throw new IllegalStateException("Missing Auto Tool settings");
        try{
            for(var option:definition.settings()){
                var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object old=option.value();
                if(old instanceof Boolean || !option.choices().isEmpty()){
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                    for(int n=0;n<(old instanceof Boolean?2:option.choices().size());n++)button.onPress(pointer(0,0,0));
                }else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                    for(String bad:old instanceof String?List.of("stone","#minecraft:logs","minecraft:stone;kill"):List.of("NaN","-1","2000000")){field.setValue(bad);button.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Invalid tool setting accepted");}
                    String valid=old instanceof String?" minecraft:stone, minecraft:stone ":old instanceof Double?Double.toString(((Number)old).doubleValue()+1):Integer.toString(((Number)old).intValue()+1);
                    field.setValue(valid);button.onPress(pointer(0,0,0));
                    Object expected=old instanceof String?"minecraft:stone":old instanceof Double?(Object)Double.valueOf(valid):(Object)Integer.valueOf(valid);
                    if(!expected.equals(option.value()))throw new IllegalStateException("Auto Tool native setter ignored");
                    field.setValue(old.toString());button.onPress(pointer(0,0,0));
                }
                if(!old.equals(option.value()))throw new IllegalStateException("Auto Tool control did not restore");
                if(!List.of("switch-back","minimum-durability","creative").contains(option.id()))extra.add("setting.auto-tool."+option.id());
            }
            var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));extra.forEach(legacy::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
            try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit tool upgrade");}catch(IllegalArgumentException expected){}
            if(extra.size()!=29 || nova.profileFeatures().prepareUpgrade(text).additions().size()!=29 || !java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Tool upgrade changed live state");
            for(int model=0;model<4;model++){setSetting("auto-tool","selection-mode",model);modules.enable("auto-tool");modules.tick();if(NovaRendering.protectMining(net.minecraft.core.BlockPos.ZERO))throw new IllegalStateException("No-world mining protection leaked");modules.disable("auto-tool");}
            System.out.println("UNKNOWN_NOVA_AUTOTOOL_SCREEN_PASS: all32 actual native controls at320x240, canonical resource-ID lists, strict29-field upgrade and all four no-world model lifecycles; synthetic controls, not physical input proof");
        }finally{modules.disable("auto-tool");nova.profileFeatures().apply(initial);}
    }
    private void testZoomRespawnNoWorld(net.minecraft.client.Minecraft client){
        stage="zoom-respawn-union-controls";byte[] initial=nova.profileFeatures().snapshot();var extra=new java.util.HashSet<String>();
        for(String id:List.of("zoom","auto-respawn")){
            var d=modules.definitions().stream().filter(v->v.id().equals(id)).findFirst().orElseThrow();
            if(d.settings().size()!=(id.equals("zoom")?15:4))throw new IllegalStateException("Missing zoom/respawn setting");
            for(var option:d.settings()){
                var controls=ModuleSettingsScreen.reveal(workspace,modules,d,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object old=option.value();
                if(old instanceof Boolean || !option.choices().isEmpty()){
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                    for(int n=0;n<(old instanceof Boolean?2:option.choices().size());n++)button.onPress(pointer(0,0,0));
                }else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                    for(String bad:List.of("NaN","-1","2000000")){field.setValue(bad);button.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Unsafe zoom setting accepted");}
                    field.setValue(old.toString());button.onPress(pointer(0,0,0));
                }
                if(!old.equals(option.value()))throw new IllegalStateException("Zoom/respawn controls did not restore");
                if(id.equals("zoom")&&!List.of("factor","hold-key","transition-millis").contains(option.id())||id.equals("auto-respawn")&&option.id().equals("instant-screen"))extra.add("setting."+id+"."+option.id());
            }
            modules.enable(id);modules.tick();modules.disable(id);
        }
        var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));extra.forEach(legacy::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit zoom upgrade");}catch(IllegalArgumentException expected){}
        if(extra.size()!=13 || nova.profileFeatures().prepareUpgrade(text).additions().size()!=13 || !java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Zoom/respawn upgrade mutation");
        if(NovaRendering.fov(90)!=90 || NovaRendering.scrollZoom(1) || NovaRendering.scrollHotbarZoom(1) || NovaRendering.hideZoomHud() || NovaRendering.hideZoomHands() || NovaRendering.scopedZoom() || NovaRendering.zoomMouseScale()!=1 || NovaRendering.respawnScreen(null))throw new IllegalStateException("No-world zoom/respawn leaked");
        System.out.println("UNKNOWN_NOVA_ZOOM_RESPAWN_SCREEN_PASS: all15 Zoom and4 Respawn native controls at320x240, explicit13-key upgrade, no-world render/input gates and unchanged profile; synthetic controls, not physical input/pixel proof");
    }
    private void testPrivacyDetailsNoWorld(net.minecraft.client.Minecraft client){
        stage="six-hud-privacy-detail-native-controls";byte[] before=nova.profileFeatures().snapshot();
        var d=modules.definitions().stream().filter(v->v.id().equals("hud-privacy")).findFirst().orElseThrow();if(d.settings().size()!=13)throw new IllegalStateException("Missing13 privacy controls");
        for(var option:d.settings()){
            var controls=ModuleSettingsScreen.reveal(workspace,modules,d,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);
            var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(v->v.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
            if(button.getX()<0||button.getY()<0||button.getX()+button.getWidth()>320||button.getY()+button.getHeight()>240)throw new IllegalStateException("Clipped privacy native control");
            Object old=option.value();button.onPress(pointer(0,0,0));if(old.equals(option.value()))throw new IllegalStateException("Privacy toggle ignored");button.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Privacy toggle not reversible");
        }
        var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(before));for(var option:d.settings().subList(7,13))legacy.remove("setting.hud-privacy."+option.id());String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit privacy detail upgrade");}catch(IllegalArgumentException expected){}
        var upgrade=nova.profileFeatures().prepareUpgrade(text);if(upgrade.additions().size()!=6 || upgrade.additions().stream().anyMatch(v->!v.encodedDefault().equals("b:false")))throw new IllegalStateException("Unsafe privacy detail upgrade default");
        for(var option:d.settings().subList(7,13)){@SuppressWarnings("unchecked") var flag=(dev.unknownnova.core.Setting<Boolean>)option;flag.set(true);}
        modules.enable("hud-privacy");modules.tick();for(int i=0;i<6;i++)if(NovaRendering.hideHudDetail(i)||nova.visualFeatures().detailSuppressed(i)!=0||nova.visualFeatures().detailDelegated(i)!=0)throw new IllegalStateException("No-world detail callback mutated counters");modules.disable("hud-privacy");
        for(var option:d.settings().subList(7,13)){@SuppressWarnings("unchecked") var flag=(dev.unknownnova.core.Setting<Boolean>)option;flag.set(false);}
        if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Privacy native controls mutated profile");
        System.out.println("UNKNOWN_NOVA_PRIVACY_DETAIL_SCREEN_PASS: all13 actual controls at320x240, six default-off reversible detail switches, explicit6-key false-default upgrade and no-world exact delegation; synthetic input/software extraction, not physical/GPU/world proof");
    }
    private void testComfortEffectsNoWorld(net.minecraft.client.Minecraft client){
        stage="six-comfort-effect-native-controls";byte[] before=nova.profileFeatures().snapshot();
        var d=modules.definitions().stream().filter(v->v.id().equals("camera-comfort")).findFirst().orElseThrow();if(d.settings().size()!=14)throw new IllegalStateException("Missing14 comfort controls");
        for(var option:d.settings()){
            var controls=ModuleSettingsScreen.reveal(workspace,modules,d,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);
            var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(v->v.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
            if(button.getX()<0||button.getY()<0||button.getX()+button.getWidth()>320||button.getY()+button.getHeight()>240)throw new IllegalStateException("Clipped comfort native control");
            Object old=option.value();button.onPress(pointer(0,0,0));if(old.equals(option.value()))throw new IllegalStateException("Comfort toggle ignored");button.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Comfort toggle not reversible");
        }
        var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(before));for(var option:d.settings().subList(8,14))legacy.remove("setting.camera-comfort."+option.id());String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit render effect upgrade");}catch(IllegalArgumentException expected){}
        var upgrade=nova.profileFeatures().prepareUpgrade(text);if(upgrade.additions().size()!=6 || upgrade.additions().stream().anyMatch(v->!v.encodedDefault().equals("b:false")))throw new IllegalStateException("Unsafe comfort upgrade default");
        for(var option:d.settings().subList(8,14)){@SuppressWarnings("unchecked") var flag=(dev.unknownnova.core.Setting<Boolean>)option;flag.set(true);}
        modules.enable("camera-comfort");modules.tick();for(int i=0;i<6;i++)if(NovaRendering.suppressRenderEffect(i,true)||nova.viewFeatures().effectSuppressed(i)!=0||nova.viewFeatures().effectDelegated(i)!=0)throw new IllegalStateException("No-world render effect callback mutated counters");modules.disable("camera-comfort");
        for(var option:d.settings().subList(8,14)){@SuppressWarnings("unchecked") var flag=(dev.unknownnova.core.Setting<Boolean>)option;flag.set(false);}
        if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Comfort native controls mutated profile");
        System.out.println("UNKNOWN_NOVA_COMFORT_EFFECT_SCREEN_PASS: all14 actual controls at320x240, six default-off reversible render effect switches, explicit6-key built-in-false upgrade, no-world delegation/counters; synthetic input/software extraction, not physical/GPU/world proof");
    }
    private void testComfortOverlaysNoWorld(net.minecraft.client.Minecraft client){
        stage="six-comfort-overlay-native-controls";byte[] before=nova.profileFeatures().snapshot();
        var d=modules.definitions().stream().filter(v->v.id().equals("camera-comfort")).findFirst().orElseThrow();if(d.settings().size()!=14)throw new IllegalStateException("Missing14 comfort controls");
        for(var option:d.settings()){
            var controls=ModuleSettingsScreen.reveal(workspace,modules,d,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);
            var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(v->v.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
            if(button.getX()<0||button.getY()<0||button.getX()+button.getWidth()>320||button.getY()+button.getHeight()>240)throw new IllegalStateException("Clipped comfort native control");
            Object old=option.value();button.onPress(pointer(0,0,0));if(old.equals(option.value()))throw new IllegalStateException("Comfort toggle ignored");button.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Comfort toggle not reversible");
        }
        var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(before));for(var option:d.settings().subList(2,8))legacy.remove("setting.camera-comfort."+option.id());String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit overlay upgrade");}catch(IllegalArgumentException expected){}
        var upgrade=nova.profileFeatures().prepareUpgrade(text);if(upgrade.additions().size()!=6 || upgrade.additions().stream().anyMatch(v->!v.encodedDefault().equals("b:false")))throw new IllegalStateException("Unsafe comfort upgrade default");
        modules.enable("camera-comfort");modules.tick();for(int i=0;i<6;i++)if(NovaRendering.suppressOverlay(i)||nova.viewFeatures().overlaySuppressed(i)!=0||nova.viewFeatures().overlayDelegated(i)!=0)throw new IllegalStateException("No-world overlay callback mutated counters");modules.disable("camera-comfort");
        if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Comfort native controls mutated profile");
        System.out.println("UNKNOWN_NOVA_COMFORT_OVERLAY_SCREEN_PASS: all14 actual controls at320x240, six default-off reversible overlay switches, explicit6-key built-in-false upgrade, no-world delegation/counters; synthetic input/software extraction, not physical/GPU/world proof");
    }
    private void testEntityEspNoWorld(net.minecraft.client.Minecraft client){
        stage="entity-esp-six-area-native-controls";byte[] before=nova.profileFeatures().snapshot();var added=new java.util.HashSet<String>();
        var d=modules.definitions().stream().filter(v->v.id().equals("player-esp")).findFirst().orElseThrow();if(d.settings().size()!=31)throw new IllegalStateException("Missing31 ESP controls");
        for(var option:d.settings()){
            var controls=ModuleSettingsScreen.reveal(workspace,modules,d,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object old=option.value();
            if(old instanceof Boolean || !option.choices().isEmpty()){
                var b=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(v->v.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                for(int n=0;n<(old instanceof Boolean?2:option.choices().size());n++){Object prior=option.value();b.onPress(pointer(0,0,0));if(prior.equals(option.value()))throw new IllegalStateException("ESP toggle/choice ignored");}
            }else{
                var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(v->v.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                var b=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(v->v.getY()==field.getY()&&v.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                if(!option.id().equals("friends"))for(String invalid:old instanceof String?List.of("cow","#minecraft:cow","minecraft:cow;kill"):List.of("NaN","-1","10000000")){field.setValue(invalid);b.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Invalid ESP value accepted");}
                String valid=option.id().equals("friends")?"NovaEspFriend novaespfriend !":old instanceof String?" minecraft:cow minecraft:cow, minecraft:armor_stand ":"17";
                Object expected=option.id().equals("friends")?"NovaEspFriend":old instanceof String?"minecraft:cow, minecraft:armor_stand":old instanceof Double?(Object)17d:(Object)17;
                field.setValue(valid);b.onPress(pointer(0,0,0));if(!expected.equals(option.value()))throw new IllegalStateException("ESP numeric/list setter ignored");field.setValue(old.toString());b.onPress(pointer(0,0,0));
            }
            if(!old.equals(option.value()))throw new IllegalStateException("ESP control did not restore");if(!List.of("range","invisible","players","mobs","items","primed-tnt").contains(option.id()))added.add("setting.player-esp."+option.id());
        }
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(before));added.forEach(old::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit ESP upgrade");}catch(IllegalArgumentException expected){}
        if(added.size()!=25 || nova.profileFeatures().prepareUpgrade(text).additions().size()!=25 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("ESP upgrade mutated profile");
        modules.enable("player-esp");modules.tick();if(NovaRendering.outline(null)||NovaRendering.outlineColor(null,0x7f123456)!=0x7f123456||nova.utilityFeatures().outlineObservations()!=0)throw new IllegalStateException("No-world ESP override/cache");modules.disable("player-esp");
        System.out.println("UNKNOWN_NOVA_ENTITY_ESP_SCREEN_PASS: all31 actual controls at320x240, six color modes, canonical entity/friend lists, numeric bounds, explicit25-field upgrade and no-world exact delegation; no physical-input/pixel/entity-world proof");
    }
    private void testAmbienceNoWorld(net.minecraft.client.Minecraft client){
        stage="time-ambience-native-controls";byte[] initial=nova.profileFeatures().snapshot();var extra=new java.util.HashSet<String>();
        var d=modules.definitions().stream().filter(v->v.id().equals("time-changer")).findFirst().orElseThrow();
        if(d.settings().size()!=40)throw new IllegalStateException("Missing ambience controls");
        try{
            for(var option:d.settings()){
                var controls=ModuleSettingsScreen.reveal(workspace,modules,d,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object old=option.value();
                if(old instanceof Boolean || !option.choices().isEmpty()){
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                    for(int i=0;i<(old instanceof Boolean?2:option.choices().size());i++)button.onPress(pointer(0,0,0));
                }else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                    for(String invalid:option.id().equals("absolute-time")?List.of("NaN","-2000000001","2000000001"):List.of("NaN",option.id().startsWith("fog-environment-")?"-17":"-1","2000000001")){field.setValue(invalid);button.onPress(pointer(0,0,0));if(!option.value().equals(old))throw new IllegalStateException("Invalid ambience value accepted");}
                    String valid=option.id().equals("absolute-time")?"-24001":"2";field.setValue(valid);button.onPress(pointer(0,0,0));if(!(old instanceof Double?(Object)Double.valueOf(valid):(Object)Integer.valueOf(valid)).equals(option.value()))throw new IllegalStateException("Ambience setter ignored");field.setValue(old.toString());button.onPress(pointer(0,0,0));
                }
                if(!option.value().equals(old))throw new IllegalStateException("Ambience native controls did not restore");
                if(!option.id().equals("time"))extra.add("setting.time-changer."+option.id());
            }
            var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));extra.forEach(legacy::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
            try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit ambience profile upgrade");}catch(IllegalArgumentException expected){}
            if(extra.size()!=39 || nova.profileFeatures().prepareUpgrade(text).additions().size()!=39)throw new IllegalStateException("Ambience upgrade fields");
            var fogLegacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
            for(String key:List.of("fog-environment-range","fog-environment-near","fog-environment-far","fog-render-range","fog-render-near","fog-render-far","fog-sky-range","fog-sky-end","fog-cloud-range","fog-cloud-end","fog-final-color","fog-final-red","fog-final-green","fog-final-blue","fog-final-alpha","fog-background-color","fog-background-red","fog-background-green","fog-background-blue","fog-background-alpha"))fogLegacy.remove("setting.time-changer."+key);
            String fogText=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(fogLegacy),java.nio.charset.StandardCharsets.US_ASCII);
            try{nova.profileFeatures().prepareImport(fogText);throw new IllegalStateException("Implicit fog upgrade");}catch(IllegalArgumentException expected){}
            if(nova.profileFeatures().prepareUpgrade(fogText).additions().size()!=20)throw new IllegalStateException("Fog upgrade fields");
            var vector=new org.joml.Vector4f(.1f,.2f,.3f,.4f);
            if(TimeChangerModule.fogColor(vector)!=vector||TimeChangerModule.backgroundColor(vector)!=vector)throw new IllegalStateException("No-world fog delegation");
            modules.enable("time-changer");modules.tick();modules.disable("time-changer");if(nova.timeFeatures().cached())throw new IllegalStateException("No-world ambience cache leaked");
            System.out.println("UNKNOWN_NOVA_FOG_SCREEN_PASS: six default-off flags, bounded doubles/RGBA through all40 native controls, explicit20-field fog upgrade; no physical/GPU/world proof");
            System.out.println("UNKNOWN_NOVA_AMBIENCE_SCREEN_PASS: all40 native controls at320x240, signed absolute bounds, reversible four clock/seven preset choices and RGB toggles/channels, explicit39-field upgrade; no world or physical/pixel proof");
        }finally{modules.disable("time-changer");client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    private void testExpandedParityNoWorld(net.minecraft.client.Minecraft client){
        stage="totem-fullbright-complete-controls";byte[] initial=nova.profileFeatures().snapshot();
        var extra=new java.util.HashSet<String>();var offhandFields=new java.util.HashSet<String>();
        var offhandIds=List.of("offhand-policy","smart-health","smart-elytra","missing-armor","preferred-item","sword-gapple","restore-offhand","restore-delay");
        for(String id:List.of("auto-totem","fullbright")){
            var d=modules.definitions().stream().filter(v->v.id().equals(id)).findFirst().orElseThrow();
            if(d.settings().size()!=(id.equals("auto-totem")?19:5))throw new IllegalStateException("Missing parity setting");
            for(var s:d.settings()){
                var controls=ModuleSettingsScreen.reveal(workspace,modules,d,s.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object old=s.value();
                if(old instanceof Boolean||!s.choices().isEmpty()){
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(s.title()+": ")).findFirst().orElseThrow();
                    for(int i=0;i<(old instanceof Boolean?2:s.choices().size());i++)button.onPress(pointer(0,0,0));
                }else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(s.title())).findFirst().orElseThrow();
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                    for(String invalid:List.of("NaN","-1","999999")){field.setValue(invalid);button.onPress(pointer(0,0,0));if(!s.value().equals(old))throw new IllegalStateException("Invalid parity setting accepted");}
                    field.setValue("2");button.onPress(pointer(0,0,0));if(!s.value().equals(old instanceof Double?(Object)Double.valueOf(2):(Object)Integer.valueOf(2)))throw new IllegalStateException("Parity setting control ignored");
                    field.setValue(old.toString());button.onPress(pointer(0,0,0));
                }
                if(!old.equals(s.value()))throw new IllegalStateException("Parity native controls did not restore");
                if(id.equals("auto-totem")&&offhandIds.contains(s.id()))offhandFields.add("setting.auto-totem."+s.id());
                else if(id.equals("auto-totem")&&!List.of("delay-ticks","replace-offhand","include-hotbar").contains(s.id())||id.equals("fullbright")&&!s.id().equals("gamma"))extra.add("setting."+id+"."+s.id());
            }
            modules.enable(id);modules.tick();modules.disable(id);
        }
        var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));extra.forEach(legacy::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Silent parity upgrade");}catch(IllegalArgumentException expected){}
        if(extra.size()!=12||nova.profileFeatures().prepareUpgrade(text).additions().size()!=12||!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot())||nova.inventoryFeatures().totemSequence().ownsInventory())throw new IllegalStateException("Parity profile/lifecycle mutation");
        var oldOffhand=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));offhandFields.forEach(oldOffhand::remove);String offhandText=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(oldOffhand),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(offhandText);throw new IllegalStateException("Implicit offhand upgrade");}catch(IllegalArgumentException expected){}
        if(offhandFields.size()!=8 || nova.profileFeatures().prepareUpgrade(offhandText).additions().size()!=8)throw new IllegalStateException("Offhand upgrade fields");
        for(int policy=1;policy<=2;policy++){setSetting("auto-totem","offhand-policy",policy);modules.enable("auto-totem");modules.tick();modules.disable("auto-totem");}
        nova.profileFeatures().apply(initial);
        System.out.println("UNKNOWN_NOVA_OFFHAND_POLICY_SCREEN_PASS: all19 Totem controls at320x240, three policy/safe-item choices and eight-field explicit upgrade; no-world actions/leases suppressed, no physical-input or world proof");
        System.out.println("UNKNOWN_NOVA_TOTEM_FULLBRIGHT_SCREEN_PASS: all19 Totem and5 Fullbright controls, bounded modes/flags/numbers, exact restoration, explicit12-key upgrade without live mutation, no-world/default-off lifecycle; no physical-input claim");
    }
    private void testCombatNoWorld(net.minecraft.client.Minecraft client){
        stage="complete-reference-combat-settings";byte[] initial=nova.profileFeatures().snapshot();
        for(String id:List.of("anchor-macro","triggerbot")){
            if(modules.state(id)!=ModuleRegistry.State.DISABLED||nova.bindingFeatures().bound(id))throw new IllegalStateException("Combat default-off/unbound");
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();if(definition.settings().size()!=(id.equals("triggerbot")?15:14))throw new IllegalStateException("Incomplete combat settings");
            for(var option:definition.settings()){
                var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object original=option.value();
                if(!option.choices().isEmpty()||original instanceof Boolean){
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();int cycles=original instanceof Boolean?2:option.choices().size();
                    for(int n=0;n<cycles;n++)button.onPress(pointer(0,0,0));if(!option.value().equals(original))throw new IllegalStateException("Combat choice/flag failed roundtrip");
                }else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                    if(original instanceof String){field.setValue("Alice, alice BOB bad-name");button.onPress(pointer(0,0,0));if(!option.value().equals("Alice, BOB"))throw new IllegalStateException("Friend sanitizer/UI failed");}
                    else{for(String bad:List.of("NaN","-1","21","1.5")){field.setValue(bad);button.onPress(pointer(0,0,0));if(!option.value().equals(original))throw new IllegalStateException("Invalid combat numeric accepted");}field.setValue("2");button.onPress(pointer(0,0,0));if(!option.value().equals(2))throw new IllegalStateException("Combat numeric control ignored");}
                    field.setValue(original.toString());button.onPress(pointer(0,0,0));
                }
            }
            modules.enable(id);modules.tick();modules.disable(id);if(nova.anchorFeature().ownsInteraction())throw new IllegalStateException("No-world combat ownership leak");
        }
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));old.keySet().removeIf(k->k.equals("favorite.anchor-macro")||k.equals("favorite.triggerbot")||k.startsWith("setting.anchor-macro.")||k.startsWith("setting.triggerbot."));String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit combat migration");}catch(IllegalArgumentException expected){}
        if(nova.profileFeatures().prepareUpgrade(text).additions().size()!=31||!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Combat explicit31-key upgrade mutated live state");
        System.out.println("UNKNOWN_NOVA_COMBAT_SCREEN_PASS: all14 Anchor Macro and14 Triggerbot reference settings plus shared named friends, actual bounded/named/flag/text controls, strict explicit31-key profile upgrade and safe no-world lifecycle; no substitute HUD card, no in-world claim");
    }
    private void testAimFlyNoWorld(net.minecraft.client.Minecraft client){
        stage="aim-fly-reference-settings";byte[] initial=nova.profileFeatures().snapshot();
        for(String id:List.of("aim-assist","fly")){
            if(modules.state(id)!=ModuleRegistry.State.DISABLED||nova.bindingFeatures().bound(id))throw new IllegalStateException("Aim/Fly default-off/unbound");
            modules.enable(id);modules.tick();nova.aimAssistFeature().reconcile();nova.flyFeature().reconcile();
            if(modules.state(id)!=ModuleRegistry.State.DISABLED||FlyModule.active())throw new IllegalStateException("Aim/Fly no-world activation");
        }
        var definition=modules.definitions().stream().filter(d->d.id().equals("aim-assist")).findFirst().orElseThrow();
        if(definition.settings().size()!=11)throw new IllegalStateException("Incomplete Aim settings");
        for(var option:definition.settings()){
            var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object original=option.value();
            if(!option.choices().isEmpty()){
                var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                for(int n=1;n<=option.choices().size();n++){button.onPress(pointer(0,0,0));int expected=((Integer)original+n)%option.choices().size();if(!option.value().equals(expected)||!button.getMessage().getString().endsWith(option.choices().get(expected)))throw new IllegalStateException("Native named-choice cycling");}
            }else if(original instanceof Boolean){
                var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();button.onPress(pointer(0,0,0));if(option.value().equals(original))throw new IllegalStateException("Native Aim flag ignored");button.onPress(pointer(0,0,0));
            }else{
                var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                for(String bad:List.of("NaN","Infinity","-1","361")){field.setValue(bad);button.onPress(pointer(0,0,0));if(!option.value().equals(original))throw new IllegalStateException("Invalid Aim scalar accepted");}
                field.setValue("1");button.onPress(pointer(0,0,0));if(!option.value().equals(1d))throw new IllegalStateException("Native Aim scalar ignored");field.setValue(original.toString());button.onPress(pointer(0,0,0));
            }
        }
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));old.keySet().removeIf(k->k.equals("favorite.fly")||k.equals("favorite.aim-assist")||k.startsWith("setting.aim-assist."));String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit Aim/Fly migration");}catch(IllegalArgumentException expected){}
        if(nova.profileFeatures().prepareUpgrade(text).additions().size()!=13||!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Aim/Fly explicit13-key upgrade mutated state");
        System.out.println("UNKNOWN_NOVA_AIM_FLY_SCREEN_PASS: eleven real bounded/named settings and all flag controls, default torso, strict profiles plus explicit13-key upgrade; both modules default-off/unbound and no-world rejection; synthetic callbacks, not gameplay proof");
    }
    private void testFreecamNoWorld(net.minecraft.client.Minecraft client)throws Exception{
        stage="reference-freecam-full-settings-and-rejected-activation";byte[] initial=nova.profileFeatures().snapshot();
        if(modules.state("freecam")!=ModuleRegistry.State.DISABLED||nova.bindingFeatures().bound("freecam"))throw new IllegalStateException("Freecam default-off/unbound");
        modules.enable("freecam");modules.tick();nova.freecamFeature().reconcile();
        if(modules.state("freecam")!=ModuleRegistry.State.DISABLED||FreecamModule.active()||nova.freecamFeature().ownsInput())throw new IllegalStateException("Freecam no-world enable not rejected/cleaned");
        var definition=modules.definitions().stream().filter(d->d.id().equals("freecam")).findFirst().orElseThrow();
        if(definition.settings().size()!=17)throw new IllegalStateException("Missing seventeen Freecam controls");
        var extra=new java.util.HashSet<String>();
        for(var option:definition.settings()){
            var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object original=option.value();
            if(original instanceof Boolean || !option.choices().isEmpty()){
                var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                for(int i=0;i<(original instanceof Boolean?2:option.choices().size());i++){Object prior=option.value();button.onPress(pointer(0,0,0));if(prior.equals(option.value()))throw new IllegalStateException("Freecam choice/toggle ignored");}
            }else{
                var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                var apply=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                for(String invalid:List.of("-1",option.id().equals("camera-jump-range")?"129":"11","NaN","Infinity")){field.setValue(invalid);apply.onPress(pointer(0,0,0));if(!option.value().equals(original))throw new IllegalStateException("Freecam invalid scalar accepted");}
                String valid=option.id().equals("scroll-sensitivity")?"2":"5";field.setValue(valid);apply.onPress(pointer(0,0,0));if(!option.value().equals(Double.valueOf(valid)))throw new IllegalStateException("Freecam scalar UI ignored");field.setValue(original.toString());apply.onPress(pointer(0,0,0));
            }
            if(!option.value().equals(original))throw new IllegalStateException("Freecam control did not restore");
            if(!List.of("speed","boost").contains(option.id()))extra.add("setting.freecam."+option.id());
        }
        var prior=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));extra.forEach(prior::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(prior),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Freecam implicit expansion upgrade");}catch(IllegalArgumentException expected){}
        if(extra.size()!=15 || nova.profileFeatures().prepareUpgrade(text).additions().size()!=15 || FreecamModule.scroll(1) || nova.freecamFeature().sessionSpeed()!=0)throw new IllegalStateException("Freecam expansion upgrade/no-world isolation");
        var followup=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
        for(String id:List.of("stay-sneaking","static-view","exit-teleport","exit-requested-move","interpolate-rotation","middle-click-camera-jump","camera-jump-range"))followup.remove("setting.freecam."+id);
        String priorFollowup=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(followup),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(priorFollowup);throw new IllegalStateException("Implicit Freecam continuation upgrade");}catch(IllegalArgumentException expected){}
        var followupReview=nova.profileFeatures().prepareUpgrade(priorFollowup);
        if(followupReview.additions().size()!=7||followupReview.additions().stream().anyMatch(v->!v.encodedDefault().equals(v.key().endsWith("camera-jump-range")?"d:64.0":"b:false")))throw new IllegalStateException("Freecam continuation defaults/upgrade");
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));for(String key:List.of("favorite.freecam","setting.freecam.speed","setting.freecam.boost"))old.remove(key);
        String legacy=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);try{nova.profileFeatures().prepareImport(legacy);throw new IllegalStateException("Freecam implicit migration");}catch(IllegalArgumentException expected){}
        if(nova.profileFeatures().prepareUpgrade(legacy).additions().size()!=3||!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Freecam explicit3-key upgrade mutated defaults");
        System.out.println("UNKNOWN_NOVA_FREECAM_SCREEN_PASS: all17 actual native controls at320x240, three movement models, reversible flags and numeric bounds, explicit15-field expansion upgrade plus original3-key upgrade, default-off/unbound, rejected no-world activation and input lease cleanup, strict loading plus explicit3-key upgrade; no substitute HUD card, no physical-input/world claim");
    }
    private void testSurvivalModulesNoWorld(net.minecraft.client.Minecraft client)throws Exception{
        stage="six-new-survival-modules-no-world";byte[] initial=nova.profileFeatures().snapshot();var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
        for(String id:SurvivalHudModules.IDS){
            if(modules.state(id)!=ModuleRegistry.State.DISABLED || nova.bindingFeatures().bound(id))throw new IllegalStateException("Survival module default-off/unbound");
            modules.enable(id);modules.tick();if(!nova.survivalHudFeatures().lines(id).isEmpty() || nova.survivalHudFeatures().reads(id)!=0)throw new IllegalStateException("No-world item data");modules.disable(id);
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();old.remove("favorite."+id);for(var setting:definition.settings())old.remove("setting."+id+"."+setting.id());
            var option=definition.settings().getFirst();var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object original=option.value();
            if(original instanceof Boolean flag){press(controls,option.title()+": "+flag);if(option.value().equals(original))throw new IllegalStateException("Survival flag ignored");press(controls,option.title()+": "+!flag);}
            else{var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();for(String invalid:List.of("-1","101","NaN","999999")){field.setValue(invalid);press(controls,"Setzen");if(!option.value().equals(original))throw new IllegalStateException("Survival invalid row count");}field.setValue("5");press(controls,"Setzen");if(!option.value().equals(5))throw new IllegalStateException("Survival valid rows ignored");field.setValue(original.toString());press(controls,"Setzen");}
        }
        String legacy=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(legacy);throw new IllegalStateException("Legacy survival fields loaded implicitly");}catch(IllegalArgumentException expected){}
        var review=nova.profileFeatures().prepareUpgrade(legacy);if(review.additions().size()!=24 || review.additions().stream().filter(a->a.key().startsWith("favorite.")).anyMatch(a->!a.encodedDefault().equals("b:false")))throw new IllegalStateException("Survival explicit24-field upgrade");
        var editor=new HudLayoutScreen(workspace,modules);client.gui.setScreen(editor);
        for(int width:new int[]{320,640,960}){editor.resize(width,width*3/4);for(String id:SurvivalHudModules.IDS){editor.select(id);var b=editor.selectedBounds();if(!editor.sampleLines(id).getFirst().contains("MUSTER") || b.x()<0 || b.y()<0 || b.x()+b.width()>editor.width || b.y()+b.height()>editor.height)throw new IllegalStateException("Survival sample disclosure/bounds");}}
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Survival controls/profile preview mutated restored fields");
        System.out.println("UNKNOWN_NOVA_SURVIVAL_MODULES_SCREEN_PASS: six new default-off/unbound canonical modules, no-world suppression, explicit24-field additive review, six native option controls and36-card editor pure MUSTER samples at320/640/960; module settings each30 extracted frames, not physical-input/world proof");
    }
    private void testItemModulesNoWorld(net.minecraft.client.Minecraft client)throws Exception{
        stage="six-new-item-modules-no-world";byte[] initial=nova.profileFeatures().snapshot();var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
        for(String id:ItemHudModules.IDS){
            if(modules.state(id)!=ModuleRegistry.State.DISABLED || nova.bindingFeatures().bound(id))throw new IllegalStateException("Item module default-off/unbound");
            modules.enable(id);modules.tick();if(!nova.itemHudFeatures().lines(id).isEmpty() || nova.itemHudFeatures().reads(id)!=0)throw new IllegalStateException("No-world item data");modules.disable(id);
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();old.remove("favorite."+id);for(var setting:definition.settings())old.remove("setting."+id+"."+setting.id());
            var option=definition.settings().getFirst();var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object original=option.value();
            if(original instanceof Boolean flag){press(controls,option.title()+": "+flag);if(option.value().equals(original))throw new IllegalStateException("Item flag ignored");press(controls,option.title()+": "+!flag);}
            else{var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();for(String invalid:List.of("0","7","NaN","999999")){field.setValue(invalid);press(controls,"Setzen");if(!option.value().equals(original))throw new IllegalStateException("Item invalid row count");}field.setValue("6");press(controls,"Setzen");if(!option.value().equals(6))throw new IllegalStateException("Item valid rows ignored");field.setValue(original.toString());press(controls,"Setzen");}
        }
        String legacy=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        try{nova.profileFeatures().prepareImport(legacy);throw new IllegalStateException("Legacy item fields loaded implicitly");}catch(IllegalArgumentException expected){}
        var review=nova.profileFeatures().prepareUpgrade(legacy);if(review.additions().size()!=24 || review.additions().stream().filter(a->a.key().startsWith("favorite.")).anyMatch(a->!a.encodedDefault().equals("b:false")))throw new IllegalStateException("Item explicit24-field upgrade");
        var editor=new HudLayoutScreen(workspace,modules);client.gui.setScreen(editor);
        for(int width:new int[]{320,640,960}){editor.resize(width,width*3/4);for(String id:ItemHudModules.IDS){editor.select(id);var b=editor.selectedBounds();if(!editor.sampleLines(id).getFirst().contains("MUSTER") || b.x()<0 || b.y()<0 || b.x()+b.width()>editor.width || b.y()+b.height()>editor.height)throw new IllegalStateException("Item sample disclosure/bounds");}}
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Item controls/profile preview mutated restored fields");
        System.out.println("UNKNOWN_NOVA_ITEM_MODULES_SCREEN_PASS: six new default-off/unbound canonical modules, no-world suppression, explicit24-field additive review, six native option controls and36-card editor pure MUSTER samples at320/640/960; module settings each30 extracted frames, not physical-input/world proof");
    }
    private void testUtilityToolsNoWorld(net.minecraft.client.Minecraft client){
        stage="six-utility-tools-no-world";var tools=nova.utilityHudFeatures();byte[] profile=nova.profileFeatures().snapshot();
        for(String id:UtilityHudModules.IDS){
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
            var settings=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(settings);settings.resize(320,240);press(settings,"Nutzwerkzeuge");
            if(!(client.gui.screen() instanceof UtilityToolsScreen hub))throw new IllegalStateException("Missing utility tools settings entry");hub.resize(320,240);
            if(id.equals("session-timer")){
                var record=button(hub,"Runde prüfen");if(record.active || button(hub,"Runden leeren …").active)throw new IllegalStateException("No-world timer lap enabled");record.onPress(pointer(0,0,0));if(client.gui.screen()!=hub)throw new IllegalStateException("No-world direct lap callback navigated");
            }
            var stale=button(hub,"Erfasste Auswertung");hub.resize(320,240);stale.onPress(pointer(0,0,0));if(client.gui.screen()!=hub)throw new IllegalStateException("Resized utility detail callback navigated");
            for(var child:hub.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget w){
                if(w.getX()<0 || w.getY()<0 || w.getX()+w.getWidth()>hub.width || w.getY()+w.getHeight()>hub.height)throw new IllegalStateException("Utility hub bounds");
                for(var other:hub.children())if(other instanceof net.minecraft.client.gui.components.AbstractWidget v && w!=v && w.getX()<v.getX()+v.getWidth() && w.getX()+w.getWidth()>v.getX() && w.getY()<v.getY()+v.getHeight() && w.getY()+w.getHeight()>v.getY())throw new IllegalStateException("Utility hub overlap");
            }
            press(hub,"Erfasste Auswertung");if(!(client.gui.screen() instanceof ValueReviewScreen review) || review.children().stream().filter(Button.class::isInstance).count()!=3)throw new IllegalStateException("Utility details expose action");
            if(modules.state(id)!=ModuleRegistry.State.DISABLED || !java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()))throw new IllegalStateException("Utility details activated or changed profile");
        }
    }
    private Screen testWaypointSetsNoWorld(net.minecraft.client.Minecraft client){
        stage="six-waypoint-set-analyses-no-world";var service=nova.waypointFeatures();long revision=service.book().revision();byte[] profile=nova.profileFeatures().snapshot();
        var hub=new WaypointSetScreen(workspace,service,geometrySource);client.gui.setScreen(hub);hub.resize(320,240);
        for(var kind:dev.unknownnova.core.features.combined.WaypointSetAnalysis.Kind.values()){
            var action=button(hub,kind.title());if(action.active)throw new IllegalStateException("No-world set analysis enabled");action.onPress(pointer(0,0,0));if(client.gui.screen()!=hub)throw new IllegalStateException("Disabled set callback opened result");
        }
        var stale=button(hub,"Zurück");hub.resize(320,240);stale.onPress(pointer(0,0,0));if(client.gui.screen()!=hub)throw new IllegalStateException("Resized set Back callback navigated");
        for(var child:hub.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget w){
            if(w.getX()<0 || w.getY()<0 || w.getX()+w.getWidth()>hub.width || w.getY()+w.getHeight()>hub.height)throw new IllegalStateException("Set hub bounds");
            for(var other:hub.children())if(other instanceof net.minecraft.client.gui.components.AbstractWidget v && w!=v && w.getX()<v.getX()+v.getWidth() && w.getX()+w.getWidth()>v.getX() && w.getY()<v.getY()+v.getHeight() && w.getY()+w.getHeight()>v.getY())throw new IllegalStateException("Set hub widgets overlap");
        }
        if(service.book().revision()!=revision || !java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()))throw new IllegalStateException("Set hub changed book/profile");return hub;
    }
    private void testWaypointGeometryNoWorld(net.minecraft.client.Minecraft client){
        stage="six-waypoint-geometry-tools-no-world";var service=nova.waypointFeatures();var book=service.book();book.clear();
        geometrySource=book.add("Native Geometry","minecraft:overworld",-17,70,25);geometryReference=book.add("Native Reference","minecraft:overworld",18,75,-26);byte[] before=nova.profileFeatures().snapshot();long revision=book.revision();
        var form=new WaypointGeometryScreen(workspace,service,geometrySource);client.gui.setScreen(form);form.resize(320,240);var stale=button(form,"Modus: Messen");form.resize(320,240);stale.onPress(pointer(0,0,0));
        if(!button(form,"Modus: Messen").active)throw new IllegalStateException("Stale geometry mode callback changed resized form");
        for(var kind:dev.unknownnova.core.features.combined.WaypointGeometry.Kind.values()){
            if(button(form,"Geometrie prüfen").active || button(form,"Referenz wählen").active)throw new IllegalStateException("No-world geometry action enabled");
            long fields=form.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.active).count();long expected=kind==dev.unknownnova.core.features.combined.WaypointGeometry.Kind.RADIAL?3:kind==dev.unknownnova.core.features.combined.WaypointGeometry.Kind.GRID?2:kind.creating()?1:0;
            if(fields!=expected)throw new IllegalStateException("Wrong geometry field reachability: "+kind);press(form,"Modus: "+kind.title());
        }
        if(book.revision()!=revision || book.points().size()!=2 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Geometry controls mutated book/profile");
    }
    private Screen testWaypointToolsNoWorld(net.minecraft.client.Minecraft client){
        stage="waypoint-coordinate-tools-no-world-and-stale-widgets";var service=nova.waypointFeatures();var book=service.book();
        var source=book.add("Native Tools","minecraft:overworld",-17,70,25);byte[] before=nova.profileFeatures().snapshot();
        var tools=new WaypointToolsScreen(workspace,service,source);client.gui.setScreen(tools);tools.resize(320,240);
        if(button(tools,"Ergebnis prüfen").active)throw new IllegalStateException("No-world waypoint derivation enabled");
        press(tools,"Aktion: Kopieren");
        if(tools.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.active).count()!=4)throw new IllegalStateException("Offset fields inaccessible");
        var stale=button(tools,"Aktion: Versetzen");tools.resize(320,240);stale.onPress(pointer(0,0,0));
        if(!button(tools,"Aktion: Versetzen").active)throw new IllegalStateException("Stale resized mode widget changed tools");
        press(tools,"Aktion: Versetzen");
        if(tools.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.active).count()!=1)throw new IllegalStateException("Dimension mode must ignore offset fields");
        button(tools,"Ergebnis prüfen").onPress(pointer(0,0,0));
        if(book.points().size()!=1 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("No-world tools changed points/profiles");
        System.out.println("UNKNOWN_NOVA_WAYPOINT_TOOLS_SCREEN_PASS: actual no-world native tool modes/field reachability, disabled mutation and generation-bound resized callback rejection at320x240; synthetic source and handlers, executable world confirmation tested separately, not physical input approval");
        return tools;
    }
    private Screen testSettingsBrowser(net.minecraft.client.Minecraft client){
        stage="settings-search-changed-view-and-single-default";
        var local=new ModuleRegistry();var flag=Setting.flag("flag","Andere Option",false);var count=Setting.integer("count","Größe Wert",5,0,10);
        var def=new dev.unknownnova.core.ModuleDefinition("settings-probe","Settings probe","Isolated no-world controls",dev.unknownnova.core.Category.UTILITY,List.of(flag,count));
        local.register(new dev.unknownnova.core.ClientModule(){public dev.unknownnova.core.ModuleDefinition definition(){return def;}});flag.set(true);count.set(9);
        var editor=new ModuleSettingsScreen(workspace,local,def);client.gui.setScreen(editor);press(editor,"Werte finden");
        var browser=(SettingsBrowserScreen)client.gui.screen();browser.resize(320,240);
        browser.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue("GROSSE");press(browser,"Ansicht: alle");
        var entry=browser.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().contains("Größe")).findFirst().orElseThrow();entry.onPress(pointer(0,0,0));
        if(!(client.gui.screen() instanceof ModuleSettingsScreen) || client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).noneMatch(b->b.getMessage().getString().equals(count.title())))throw new IllegalStateException("Settings search must reveal existing shared editor page");
        client.gui.screen().onClose();browser=(SettingsBrowserScreen)client.gui.screen();press(browser,"Standard");press(client.gui.screen(),"Diesen Wert zurücksetzen");
        if(count.value()!=5 || !flag.value() || local.state("settings-probe")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Single reset touched unrelated value or activation");
        client.gui.screen().onClose();browser=(SettingsBrowserScreen)client.gui.screen();
        if(browser.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.getMessage().getString().equals("Standard")))throw new IllegalStateException("Changed-only browser retained reset value");
        count.set(9);browser.tick();var stale=button(browser,"Standard");count.set(8);count.set(9);stale.onPress(pointer(0,0,0));
        if(client.gui.screen()!=browser || count.value()!=9)throw new IllegalStateException("Settings browser old row callback survived ABA");
        press(browser,"Standard");var review=client.gui.screen();var confirm=button(review,"Diesen Wert zurücksetzen");review.resize(320,240);confirm.onPress(pointer(0,0,0));
        if(count.value()!=9 || button(review,"Diesen Wert zurücksetzen").active)throw new IllegalStateException("Single reset resize retained approval");
        var actual=modules.definitions().stream().filter(d->d.id().equals("world-info")).findFirst().orElseThrow();
        var display=new SettingsBrowserScreen(workspace,modules,actual,null,null);client.gui.setScreen(display);
        System.out.println("UNKNOWN_NOVA_SETTINGS_BROWSER_SCREEN_PASS: actual native normalized metadata search, changed-only composition, reveal existing editor, single-value reset preserving peer/activation, live changed membership, row-ABA and review-resize guards; isolated controls, synthetic input not physical acceptance");
        return display;
    }
    private Screen testSoundHistoryTools(net.minecraft.client.Minecraft client){
        stage="six-sound-history-tools-native-synthetic-records";soundHistoryLifetime=nova.soundFeatures().historyLifetime();
        setSetting("sound-detector","lifetime-seconds",30);var sounds=nova.soundFeatures();sounds.clearHistory();var model=sounds.historyModel();
        model.add("minecraft:block.nova_far",10.2,64,-17.2,30);model.add("minecraft:entity.nova_near",1,64,-1,30);model.add("minecraft:block.nova_far",10.4,64,-17.4,30);
        var history=new SoundHistoryScreen(workspace,sounds);client.gui.setScreen(history);history.resize(320,240);
        var query=history.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();query.setValue("NOVA_FAR -18");
        if(history.visibleEntries().size()!=1 || history.visibleEntries().getFirst().count()!=2)throw new IllegalStateException("Multiword sound ID/negative floor query");
        press(history,"Sort: neu");press(history,"Sort: ID");if(button(history,"Standort neu").active || button(history,"Ansicht prüfen").active || button(history,"Verlauf leeren").active)throw new IllegalStateException("No-world coordinate/export/destructive actions must stay unavailable");
        String clipboard=client.keyboardHandler.getClipboard();button(history,"Ansicht prüfen").onPress(pointer(0,0,0));button(history,"Entfernen").onPress(pointer(0,0,0));
        if(!clipboard.equals(client.keyboardHandler.getClipboard()) || model.snapshot(30).size()!=2)throw new IllegalStateException("No-world history tools mutated data/clipboard");
        query.setValue("");press(history,"Sort: Distanz");
        var stale=button(history,"Details");history.resize(320,240);stale.onPress(pointer(0,0,0));if(client.gui.screen()!=history)throw new IllegalStateException("Stale resized sound detail row revived");
        System.out.println("UNKNOWN_NOVA_SOUND_HISTORY_TOOLS_SCREEN_PASS: six-tool UI with synthetic model records, normalized multiword/floored coordinate search and sort cycle, no-world disabled mutation/export/origin, row-generation resize rejection at320x240; actual frozen detail screen extracted separately, not received playback or physical input proof");
        return history;
    }
    private Screen testRespawnHistoryTools(net.minecraft.client.Minecraft client){
        stage="six-respawn-history-tools-native-synthetic-records";
        nativeRespawns=new dev.unknownnova.core.features.combined.RespawnHistory();var book=new dev.unknownnova.core.features.combined.WaypointBook();
        var point=new dev.unknownnova.core.features.combined.WaypointBook.Draft("Input","minecraft:overworld",-1,64,-18);
        nativeRespawns.record(point,false,book);nativeRespawns.record(point,true,book);nativeRespawns.record(null,true,book);
        var screen=new RespawnHistoryScreen(workspace,nativeRespawns);client.gui.setScreen(screen);screen.resize(320,240);
        var query=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();query.setValue("TÓD OVERWORLD -18");
        if(screen.visibleEntries().size()!=2)throw new IllegalStateException("Normalized all-word attempt search");
        press(screen,"Todpunkt: alle");if(screen.visibleEntries().size()!=1 || screen.visibleEntries().getFirst().waypoint()!=dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.OFF)throw new IllegalStateException("Search and waypoint-outcome filter compose");
        press(screen,"Todpunkt: aus");press(screen,"Todpunkt: angelegt");query.setValue("");if(screen.visibleEntries().size()!=1 || screen.visibleEntries().getFirst().point()!=null)throw new IllegalStateException("Unavailable point remains explicitly unknown");
        press(screen,"Todpunkt: fehlt");if(screen.visibleEntries().size()!=1)throw new IllegalStateException("Missing-position filter");
        if(button(screen,"Ansicht prüfen").active || button(screen,"Verlauf leeren").active || button(screen,"Entfernen").active || button(screen,"Kopieren").active || button(screen,"Wegpunkt …").active)throw new IllegalStateException("No-world/missing-position actions disabled");
        String clipboard=client.keyboardHandler.getClipboard();button(screen,"Ansicht prüfen").onPress(pointer(0,0,0));button(screen,"Verlauf leeren").onPress(pointer(0,0,0));button(screen,"Entfernen").onPress(pointer(0,0,0));
        if(nativeRespawns.entries().size()!=3 || !clipboard.equals(client.keyboardHandler.getClipboard()))throw new IllegalStateException("No-world callbacks changed attempts/clipboard");
        var old=button(screen,"Details");screen.resize(320,240);old.onPress(pointer(0,0,0));if(client.gui.screen()!=screen)throw new IllegalStateException("Stale resized attempt row callback");
        System.out.println("UNKNOWN_NOVA_RESPAWN_HISTORY_TOOLS_SCREEN_PASS: six native tools on isolated explicitly synthetic attempt records, normalized multiword and outcome/missing-position composition, no-world disabled export/destruction/copy/handoff, stale resize callback and320x240 controls; frozen missing-position detail extraction follows, not real deaths or physical input proof");return screen;
    }
    private void testUtilityExtensionControls(net.minecraft.client.Minecraft client){
        stage="six-utility-module-extension-controls";byte[] initial=nova.profileFeatures().snapshot();var original=client.gui.screen();
        record Toggle(String module,String key,String title,boolean initial){}
        var controls=List.of(new Toggle("inventory-summary","slot-breakdown","Hotbar/Hauptinventar aufschlüsseln",false),new Toggle("keystrokes","movement-state","Lokalen Spielerzustand anzeigen",false),new Toggle("session-timer","count-menus","Unpausierte Menüs mitzählen",true),new Toggle("session-timer","only-focused","Zeit nur bei Fensterfokus zählen",false),new Toggle("world-clock","cycle-details","Nominalen Weltzyklus anzeigen",false),new Toggle("fps-hud","statistics","Letzte FPS-Tickreports auswerten",false));
        try{
            for(var control:controls){var definition=modules.definitions().stream().filter(d->d.id().equals(control.module())).findFirst().orElseThrow();var editor=ModuleSettingsScreen.reveal(workspace,modules,definition,control.key(),null,null);client.gui.setScreen(editor);editor.resize(320,240);
                press(editor,control.title()+": "+control.initial());press(editor,control.title()+": "+!control.initial());
                if(modules.state(control.module())!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Utility option edit activated module");
            }
            var definition=modules.definitions().stream().filter(d->d.id().equals("connection-hud")).findFirst().orElseThrow();var editor=ModuleSettingsScreen.reveal(workspace,modules,definition,"warning-ms",null,null);client.gui.setScreen(editor);editor.resize(320,240);
            var field=editor.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
            for(String invalid:List.of("-1","5001","NaN","1.5")){field.setValue(invalid);press(editor,"Setzen");if(!definition.settings().stream().filter(v->v.id().equals("warning-ms")).findFirst().orElseThrow().value().equals(0))throw new IllegalStateException("Invalid warning accepted");}
            field.setValue("150");press(editor,"Setzen");if(!definition.settings().stream().filter(v->v.id().equals("warning-ms")).findFirst().orElseThrow().value().equals(150))throw new IllegalStateException("Valid warning rejected");field.setValue("0");press(editor,"Setzen");
            if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()) || nova.utilityHudFeatures().fpsObservations()!=0 || nova.utilityHudFeatures().inventorySplit()!=null)throw new IllegalStateException("Utility extension controls changed restored profile/caches");
            System.out.println("UNKNOWN_NOVA_UTILITY_EXTENSIONS_SCREEN_PASS: six actual module enhancements through seven default-preserving native settings,320x240 reveal/pagination, all six booleans toggle/restore, bounded warning edit/invalid rejection; no activation/data sampling or synthetic gameplay claims");
        }finally{client.gui.setScreen(original);}
    }
    private void testAdventureModulesNoWorld(net.minecraft.client.Minecraft client)throws Exception{
        stage="six-adventure-modules-no-world-settings-layout-profile";byte[] initial=nova.profileFeatures().snapshot();
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
        for(String id:AdventureHudModules.IDS){
            if(modules.state(id)!=ModuleRegistry.State.DISABLED || nova.bindingFeatures().bound(id))throw new IllegalStateException("Adventure default-off/unbound: "+id);
            modules.enable(id);modules.tick();if(!nova.adventureHudFeatures().lines(id).isEmpty())throw new IllegalStateException("No-world adventure data");modules.disable(id);
            old.remove("favorite."+id);for(var setting:modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow().settings())old.remove("setting."+id+"."+setting.id());
        }
        String legacy=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);var upgrade=nova.profileFeatures().prepareUpgrade(legacy);
        if(upgrade.additions().size()!=31)throw new IllegalStateException("Adventure explicit31-field upgrade");
        for(var a:upgrade.additions())if(a.key().startsWith("favorite.") && !a.encodedDefault().equals("b:false"))throw new IllegalStateException("New favorite must be false");
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()) || nova.adventureHudFeatures().itemReads()!=0 || nova.adventureHudFeatures().odometer().accepted()!=0)throw new IllegalStateException("Adventure preview mutated runtime");
        // Exercise the generic controls at the narrow viewport, not merely metadata setters.
        for(String id:AdventureHudModules.IDS){
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
            for(var option:definition.settings()){
                if(option.id().startsWith("hud-"))continue;
                var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);
                Object original=option.value();
                if(original instanceof Boolean flag){press(controls,option.title()+": "+flag);if(option.value().equals(original))throw new IllegalStateException("Adventure boolean control ignored");press(controls,option.title()+": "+!flag);}
                else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                    for(String invalid:List.of("-1","NaN","Infinity","999999")){field.setValue(invalid);press(controls,"Setzen");if(!option.value().equals(original))throw new IllegalStateException("Adventure invalid setting accepted");}
                    Object candidate;if(option.id().equals("max-step"))candidate=Double.valueOf(4);else candidate=Integer.valueOf(2);
                    field.setValue(candidate.toString());press(controls,"Setzen");if(((Number)option.value()).doubleValue()!=((Number)candidate).doubleValue())throw new IllegalStateException("Adventure valid control rejected");
                    field.setValue(original.toString());press(controls,"Setzen");
                }
                if(!option.value().equals(original) || modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Adventure controls failed restore/activated module");
            }
        }
        var editor=new HudLayoutScreen(workspace,modules);client.gui.setScreen(editor);
        for(int width:new int[]{320,640,960}){
            editor.resize(width,width*3/4);
            for(String id:AdventureHudModules.IDS){editor.select(id);if(!editor.sampleLines(id).getFirst().contains("MUSTER"))throw new IllegalStateException("Adventure undisclosed sample");var b=editor.selectedBounds();if(b.x()<0 || b.y()<0 || b.x()+b.width()>editor.width || b.y()+b.height()>editor.height)throw new IllegalStateException("Adventure sample outside viewport");}
        }
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Adventure layout wrote settings");
        System.out.println("UNKNOWN_NOVA_ADVENTURE_SCREEN_PASS: six default-off/unbound instruments, no-world suppression, explicit31-field additive review without apply, six new HUD samples bounded320/640/960 and all thirteen option controls invalid/valid/restore at320x240; actual per-module settings extracted30 frames separately; no physical-input proof");
    }
    private void testFieldModulesNoWorld(net.minecraft.client.Minecraft client)throws Exception{
        stage="six-field-modules-no-world-settings-layout-profile";byte[] initial=nova.profileFeatures().snapshot();
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
        for(String id:FieldHudModules.IDS){
            if(modules.state(id)!=ModuleRegistry.State.DISABLED || nova.bindingFeatures().bound(id))throw new IllegalStateException("Field default-off/unbound: "+id);
            modules.enable(id);modules.tick();if(!nova.fieldHudFeatures().lines(id).isEmpty())throw new IllegalStateException("No-world field data");modules.disable(id);
            old.remove("favorite."+id);for(var setting:modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow().settings())old.remove("setting."+id+"."+setting.id());
        }
        String legacy=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);var upgrade=nova.profileFeatures().prepareUpgrade(legacy);
        if(upgrade.additions().size()!=31)throw new IllegalStateException("Field explicit31-field upgrade");
        for(var a:upgrade.additions())if(a.key().startsWith("favorite.") && !a.encodedDefault().equals("b:false"))throw new IllegalStateException("New favorite must be false");
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()) || nova.fieldHudFeatures().inventoryReads()!=0 || nova.fieldHudFeatures().changes().changes()!=0)throw new IllegalStateException("Field preview mutated runtime");
        // Exercise the generic controls at the narrow viewport, not merely metadata setters.
        for(String id:FieldHudModules.IDS){
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
            for(var option:definition.settings()){
                if(option.id().startsWith("hud-"))continue;
                var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);
                Object original=option.value();
                if(original instanceof Boolean flag){press(controls,option.title()+": "+flag);if(option.value().equals(original))throw new IllegalStateException("Field boolean control ignored");press(controls,option.title()+": "+!flag);}
                else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                    for(String invalid:List.of("-1","NaN","Infinity","999999")){field.setValue(invalid);press(controls,"Setzen");if(!option.value().equals(original))throw new IllegalStateException("Field invalid setting accepted");}
                    Object candidate;if(option.id().equals("max-step"))candidate=Double.valueOf(4);else candidate=Integer.valueOf(2);
                    field.setValue(candidate.toString());press(controls,"Setzen");if(((Number)option.value()).doubleValue()!=((Number)candidate).doubleValue())throw new IllegalStateException("Field valid control rejected");
                    field.setValue(original.toString());press(controls,"Setzen");
                }
                if(!option.value().equals(original) || modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Field controls failed restore/activated module");
            }
        }
        var editor=new HudLayoutScreen(workspace,modules);client.gui.setScreen(editor);
        for(int width:new int[]{320,640,960}){
            editor.resize(width,width*3/4);
            for(String id:FieldHudModules.IDS){editor.select(id);if(!editor.sampleLines(id).getFirst().contains("MUSTER"))throw new IllegalStateException("Field undisclosed sample");var b=editor.selectedBounds();if(b.x()<0 || b.y()<0 || b.x()+b.width()>editor.width || b.y()+b.height()>editor.height)throw new IllegalStateException("Field sample outside viewport");}
        }
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()))throw new IllegalStateException("Field layout wrote settings");
        System.out.println("UNKNOWN_NOVA_FIELD_SCREEN_PASS: six default-off/unbound instruments, no-world suppression, explicit31-field additive review without apply, six new HUD samples bounded320/640/960 and all thirteen option controls invalid/valid/restore at320x240; actual per-module settings extracted30 frames separately; no physical-input proof");
    }
    private void testUtilityModulesNoWorld(net.minecraft.client.Minecraft client){
        testUtilityExtensionControls(client);stage="six-new-utility-modules-no-world";byte[] initial=nova.profileFeatures().snapshot();
        for(String id:UtilityHudModules.IDS){modules.enable(id);modules.tick();if(!nova.utilityHudFeatures().lines(id).isEmpty() || modules.state(id)!=ModuleRegistry.State.ENABLED)throw new IllegalStateException("Utility no-world suppression: "+id);modules.disable(id);if(nova.bindingFeatures().bound(id))throw new IllegalStateException("New utility module toggle must start unbound");}
        var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
        for(String id:UtilityHudModules.IDS){old.remove("favorite."+id);for(var setting:modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow().settings())old.remove("setting."+id+"."+setting.id());}
        String legacy=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        var upgrade=nova.profileFeatures().prepareUpgrade(legacy);if(upgrade.additions().size()!=25)throw new IllegalStateException("Six-module explicit compatibility requires exactly25 new fields");
        for(var a:upgrade.additions())if(a.key().startsWith("favorite.") && !a.encodedDefault().equals("b:false"))throw new IllegalStateException("New favorites default false");
        if(!java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()) || nova.utilityHudFeatures().inventoryReads()!=0 || nova.utilityHudFeatures().keyMask()!=0 || nova.utilityHudFeatures().elapsedSeconds()!=0)throw new IllegalStateException("No-world utility modules/upgrade mutated observations or profile");
        System.out.println("UNKNOWN_NOVA_UTILITY_MODULES_SCREEN_PASS: six new distinct default-off/unbound registry modules, no-world data/action suppression, existing per-module settings screens extracted separately, explicit25-field old-profile upgrade preview with favorite false/no auto-apply; synthetic UI not physical input proof");
    }
    private void testTimerTools(net.minecraft.client.Minecraft client){
        var clock=new java.util.concurrent.atomic.AtomicLong();var clocks=new dev.unknownnova.core.features.timers.CountdownTimers(clock::get);
        var feature=new ProgressTimerModule(clocks);var registry=new ModuleRegistry();registry.register(feature);
        var tools=new TimerScreen(registry,feature,workspace);client.gui.setScreen(tools);tools.resize(320,240);
        press(tools,"Werkzeuge");press(tools,"−60 s Restzeit");
        if(clocks.remainingMillis(0)!=3540000 || clocks.durationSeconds(0)!=3600 || feature.active())throw new IllegalStateException("No-world correction starts/changes timer");
        clocks.setDurationSeconds(0,90);clocks.adjustRemainingSeconds(0,-10);
        press(tools,"Vorgabe auf andere prüfen");var stale=button(tools,"Kopie bestätigen");
        tools.resize(320,240);press(tools,"Vorgabe auf andere prüfen");stale.onPress(pointer(0,0,0));
        if(clocks.durationSeconds(1)!=3600 || !button(tools,"Kopie bestätigen").active)throw new IllegalStateException("Stale resized confirm touched a new plan");
        press(tools,"Kopie bestätigen");if(clocks.durationSeconds(1)!=90 || clocks.remainingMillis(0)!=80000 || clocks.running(0))throw new IllegalStateException("Confirmed timer copy");
        for(int n=0;n<18;n++){clocks.setDurationSeconds(0,1);clocks.start(0);clock.addAndGet(1_000_000_000);clocks.tick();}
        press(tools,"Verlauf");press(tools,">");
        for(var child:tools.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget w){
            if(w.getX()<0 || w.getY()<0 || w.getX()+w.getWidth()>320 || w.getY()+w.getHeight()>240)throw new IllegalStateException("Timer history out of viewport");
            for(var other:tools.children())if(other instanceof net.minecraft.client.gui.components.AbstractWidget v && w!=v && w.getX()<v.getX()+v.getWidth() && w.getX()+w.getWidth()>v.getX() && w.getY()<v.getY()+v.getHeight() && w.getY()+w.getHeight()>v.getY())throw new IllegalStateException("Timer widgets overlap");
        }
        press(tools,"Verlauf leeren");if(clocks.completions().size()!=16)throw new IllegalStateException("History clear without confirm");
        var oldClear=button(tools,"Leeren bestätigen");tools.resize(320,240);press(tools,"Verlauf leeren");oldClear.onPress(pointer(0,0,0));
        if(clocks.completions().size()!=16)throw new IllegalStateException("Stale history confirmation");
        press(tools,"Leeren bestätigen");if(!clocks.completions().isEmpty() || clocks.durationSeconds(1)!=90)throw new IllegalStateException("History clear altered timers");
        registry.close();client.gui.setScreen(screen);
        System.out.println("UNKNOWN_NOVA_TIMER_TOOLS_SCREEN_PASS: native timer correction/copy/16-entry history, independent fake clock, 320x240 pagination and nonoverlap, resize stale callbacks versus freshly prepared confirmations, no world or auto-activation; synthetic input only");
    }
    private void testBindingTools(net.minecraft.client.Minecraft client){
        var bindings=nova.bindingFeatures();var key=bindings.mapping("fullbright");var other=bindings.mapping("zoom");
        var saved=KeyMappingHelper.getBoundKeyOf(key);var savedOther=KeyMappingHelper.getBoundKeyOf(other);var external=KeyMappingHelper.getBoundKeyOf(nova.workspaceBinding());
        byte[] profile=nova.profileFeatures().snapshot();
        try{
            key.setKey(external);other.setKey(external);KeyMapping.resetMapping();
            var catalog=bindings.snapshot();var peers=catalog.conflicts("fullbright");
            if(peers.stream().noneMatch(e->"zoom".equals(e.moduleId())) || peers.stream().noneMatch(e->e.moduleId()==null) || !bindings.conflict("fullbright"))throw new IllegalStateException("Exact Vanilla/module conflict attribution");
            var overview=new ModuleBindingsScreen(workspace,modules);client.gui.setScreen(overview);overview.resize(320,240);
            var search=overview.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();search.setValue("FULLBRIGHT");
            press(overview,"Alle");if(overview.shownEntries().size()!=1)throw new IllegalStateException("Conflict/search composition");
            press(overview,"Konflikte …");var diagnostic=client.gui.screen();
            if(!(diagnostic instanceof ValueReviewScreen) || diagnostic.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.getMessage().getString().equals("Belegung lösen")))throw new IllegalStateException("Conflict details must remain read-only");
            press(diagnostic,"Zurück");press(overview,"Lösen …");var review=client.gui.screen();var obsolete=button(review,"Belegung lösen");review.resize(320,240);obsolete.onPress(pointer(0,0,0));
            if(!bindings.bound("fullbright") || button(review,"Belegung lösen").active)throw new IllegalStateException("Resize did not cancel binding confirmation");
            press(review,"Zurück");press(overview,"Lösen …");review=client.gui.screen();
            for(var child:review.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget w && (w.getX()<0 || w.getY()<0 || w.getX()+w.getWidth()>review.width || w.getY()+w.getHeight()>review.height))throw new IllegalStateException("Binding review bounds");
            press(review,"Belegung lösen");button(review,"Belegung lösen").onPress(pointer(0,0,0));
            if(bindings.bound("fullbright") || !KeyMappingHelper.getBoundKeyOf(other).equals(external) || !KeyMappingHelper.getBoundKeyOf(nova.workspaceBinding()).equals(external))throw new IllegalStateException("One-binding clear changed a peer");
            if(!java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) || modules.state("fullbright")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Binding tools activated/changed Nova profile");
        }finally{key.setKey(saved);other.setKey(savedOther);key.setDown(false);other.setDown(false);KeyMapping.resetMapping();bindings.worldChanged();bindings.snapshot();client.options.save();client.gui.setScreen(screen);}
        System.out.println("UNKNOWN_NOVA_BINDING_TOOLS_SCREEN_PASS: real exact Vanilla/module conflict metadata, composed case-insensitive search/filter, read-only wrapped diagnostics, 320x240 resize cancellation, one-shot reviewed single binding clear and peer/profile/state preservation; synthetic input only");
    }
    private void testWatchManagement(net.minecraft.client.Minecraft client){
        var watch=nova.observationFeatures().watch();if(!watch.members().isEmpty())throw new IllegalStateException("Expected isolated empty no-world watch fixture");
        try{
            watch.add("Alice");watch.add("Bob");watch.sample(List.of(new dev.unknownnova.core.features.combined.ObservationRules.Profile(new java.util.UUID(0,1),"Alice",false),new dev.unknownnova.core.features.combined.ObservationRules.Profile(new java.util.UUID(0,2),"Bob",false)));watch.add("Late");
            var overview=new ObservationScreen(workspace,nova.observationFeatures(),0);client.gui.setScreen(overview);overview.resize(320,240);
            var search=overview.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(b->b.getMessage().getString().equals("Beobachtungsliste suchen")).findFirst().orElseThrow();search.setValue("ALICE");press(overview,"Profile: alle");
            if(overview.shownWatch().size()!=1)throw new IllegalStateException("Received watch search/filter");
            button(overview,"Entfernen").onPress(pointer(0,0,0));if(client.gui.screen()!=overview || watch.members().size()!=3)throw new IllegalStateException("No-world removal entry should be blocked");
            press(overview,"Empfangen");if(!overview.shownWatch().isEmpty())throw new IllegalStateException("Absent view conflated with received");search.setValue("Late");press(overview,"Nicht empfangen");if(overview.shownWatch().size()!=1)throw new IllegalStateException("Unsampled is distinct from absent");
            for(var child:overview.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget w && w.visible){
                if(w.getX()<0 || w.getY()<0 || w.getX()+w.getWidth()>320 || w.getY()+w.getHeight()>240)throw new IllegalStateException("Watch tools viewport");
                for(var other:overview.children())if(other instanceof net.minecraft.client.gui.components.AbstractWidget v && v.visible && v!=w && w.getX()<v.getX()+v.getWidth() && w.getX()+w.getWidth()>v.getX() && w.getY()<v.getY()+v.getHeight() && w.getY()+w.getHeight()>v.getY())throw new IllegalStateException("Watch controls overlap");
            }
            // Independent synthetic samples exercise the shared native transaction, not live PlayerInfo.
            var review=ValueReviewScreen.watchRemoval(overview,watch,watch.prepareRemoval("Alice"));client.gui.setScreen(review);var old=button(review,"Eintrag entfernen");review.resize(320,240);old.onPress(pointer(0,0,0));if(watch.members().size()!=3 || old.active)throw new IllegalStateException("Watch removal resize cancellation");
            review=ValueReviewScreen.watchRemoval(overview,watch,watch.prepareRemoval("Alice"));client.gui.setScreen(review);press(review,"Eintrag entfernen");button(review,"Eintrag entfernen").onPress(pointer(0,0,0));
            if(watch.members().size()!=2 || watch.history().size()!=1 || !watch.history().getFirst().name().equals("Bob"))throw new IllegalStateException("Confirmed removal did not retain unrelated history");
            var clear=ValueReviewScreen.watchHistory(overview,watch,watch.prepareHistoryClear());client.gui.setScreen(clear);if(watch.history().size()!=1)throw new IllegalStateException("History preview deleted data");press(clear,"Profilverlauf leeren");
            if(!watch.history().isEmpty() || watch.members().size()!=2 || modules.state("staff-detector")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Confirmed history clear touched definitions/activation");
        }finally{watch.clear();client.gui.setScreen(screen);}
        System.out.println("UNKNOWN_NOVA_WATCH_MANAGEMENT_SCREEN_PASS: real native composed watch search/presence views and 320x240 nonoverlap, no-world entry guard, shared removal resize/one-shot/peer-history retention and history confirmation with independent synthetic profiles; no real PlayerInfo or physical input claim");
    }
    private void testGameplayOptions(net.minecraft.client.Minecraft client){
        int checkedControls=0;
        for(String id:List.of("zoom","status-hud","tnt-timer","world-info","break-progress")){
            var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();var options=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(options);
            var targets=definition.settings().stream().filter(s->List.of("transition-millis","equipment-durability","equipment-warning-percent","fuse-first","warning-ticks","target-block","light-extrema","survival-status","low-food-warning","health-warning-percent","effect-category","attack-cooldown","proximity-warning","target-details","chunk-details").contains(s.id())).toList();
            for(var setting:targets){
                // Reopen from page0 for each target, exercise native callbacks and all page boundaries.
                options=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(options);boolean found=false;
                for(int page=0;page<32 && !found;page++){
                    if(setting.value() instanceof Boolean){
                        String label=setting.title()+": "+setting.value();
                        if(options.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.getMessage().getString().equals(label))){press(options,label);press(options,setting.title()+": "+setting.value());found=true;}
                    }else{
                        var field=options.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(b->b.getMessage().getString().equals(setting.title())).findFirst();
                        if(field.isPresent()){
                            String before=setting.value().toString();field.get().setValue("-1");int row=field.get().getY();var apply=options.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().equals("Setzen") && b.getY()==row).findFirst().orElseThrow();apply.onPress(pointer(0,0,0));if(!setting.value().toString().equals(before))throw new IllegalStateException("New display setting accepted invalid value");field.get().setValue(before);apply.onPress(pointer(0,0,0));found=true;
                        }
                    }
                    if(!found){if(options.children().stream().filter(Button.class::isInstance).map(Button.class::cast).noneMatch(b->b.getMessage().getString().equals(">")))break;press(options,">");}
                }
                if(!found)throw new IllegalStateException("New gameplay setting inaccessible: "+setting.id());checkedControls++;
            }
            if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Settings activated module");
        }
        if(checkedControls!=15)throw new IllegalStateException("Expected exactly fifteen display controls");
        byte[] initial=nova.profileFeatures().snapshot();
        try{
            var source=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
            var keys=List.of("setting.status-hud.health-warning-percent","setting.status-hud.effect-category","setting.status-hud.attack-cooldown","setting.tnt-timer.proximity-warning","setting.break-progress.target-details","setting.world-info.chunk-details");
            for(String key:keys){source.remove(key);String[] parts=key.split("\\.",3);var setting=modules.definitions().stream().filter(d->d.id().equals(parts[1])).flatMap(d->d.settings().stream()).filter(value->value.id().equals(parts[2])).findFirst().orElseThrow();if(setting.value() instanceof Boolean){@SuppressWarnings("unchecked") var flag=(Setting<Boolean>)setting;flag.set(true);}else{@SuppressWarnings("unchecked") var number=(Setting<Integer>)setting;number.set(1);}}
            byte[] live=nova.profileFeatures().snapshot();var upgrade=nova.profileFeatures().prepareUpgrade(new String(dev.unknownnova.core.profiles.ProfileCodec.encode(source),java.nio.charset.StandardCharsets.US_ASCII));
            if(upgrade.additions().size()!=6 || !java.util.Arrays.equals(live,nova.profileFeatures().snapshot()))throw new IllegalStateException("Passive display preview must be six-field and read-only");
            for(var addition:upgrade.additions())if(!addition.encodedDefault().equals(addition.key().endsWith("attack-cooldown") || addition.key().endsWith("target-details") || addition.key().endsWith("chunk-details")?"b:false":"i:0"))throw new IllegalStateException("Passive display defaults must not use current values");
        }finally{nova.profileFeatures().apply(initial);client.gui.setScreen(workspace);}
        System.out.println("UNKNOWN_NOVA_PASSIVE_DISPLAY_OPTIONS_SCREEN_PASS: six new typed controls reached in existing pages, toggle/restore or numeric rejection, six-field built-in-default upgrade preview versus changed session values; no activation/file write/physical input proof");
        System.out.println("UNKNOWN_NOVA_GAMEPLAY_OPTIONS_SCREEN_PASS: all fifteen optional display controls reached through actual settings pages, boolean toggle/restore and numeric invalid-value rejection; default-off modules, synthetic callbacks not physical input proof");
    }
    private static Button button(Screen screen,String label){return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().equals(label)).findFirst().orElseThrow();}
    private static void press(Screen screen,String label){var b=button(screen,label);if(!b.active || !b.visible)throw new IllegalStateException("Inactive transfer fixture button: "+label);b.onPress(pointer(0,0,0));}
    private void testProfileTransfers(net.minecraft.client.Minecraft client)throws Exception{
        stage="profile-transfer-native-handlers-and-timer-navigation";
        var root=java.nio.file.Files.createTempDirectory("nova-profile-transfer-smoke-");
        String savedClipboard=client.keyboardHandler.getClipboard();
        try{
            var manager=new dev.unknownnova.core.profiles.ProfileManager(modules,timers,new java.util.HashSet<>(),new dev.unknownnova.core.profiles.ProfileStore(root.resolve("profiles")));
            byte[] initial=manager.snapshot();manager.save("source",false);
            var transfer=new ProfileTransferScreen(workspace,manager,"source");client.gui.setScreen(transfer);
            var fields=transfer.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
            if(fields.size()!=2 || button(transfer,"Bestätigen").active)throw new IllegalStateException("Transfer defaults must be unarmed");
            press(transfer,"Export kopieren");String exported=client.keyboardHandler.getClipboard();
            if(!exported.equals(manager.exportText("source")))throw new IllegalStateException("Native clipboard export mismatch");
            fields.get(1).setValue("imported");press(transfer,"Import prüfen");
            if(!button(transfer,"Bestätigen").active || manager.list().size()!=1)throw new IllegalStateException("Preview must not write a file");
            client.keyboardHandler.setClipboard("changed after preview");press(transfer,"Bestätigen");
            if(!manager.exportText("imported").equals(exported) || button(transfer,"Bestätigen").active)throw new IllegalStateException("Confirmation must use captured text exactly once");
            fields.get(1).setValue("edited");press(transfer,"Kopie prüfen");fields.get(1).setValue("changed");
            if(button(transfer,"Bestätigen").active)throw new IllegalStateException("Target edit must discard pending copy");
            press(transfer,"Kopie prüfen");fields.get(0).setValue("imported");
            if(button(transfer,"Bestätigen").active)throw new IllegalStateException("Source edit must discard pending copy");
            press(transfer,"Kopie prüfen");transfer.resize(transfer.width+1,transfer.height+1);
            if(button(transfer,"Bestätigen").active || manager.list().size()!=2)throw new IllegalStateException("Resize must discard preview without write");
            press(transfer,"Kopie prüfen");client.gui.setScreen(workspace);client.gui.setScreen(transfer);
            if(button(transfer,"Bestätigen").active)throw new IllegalStateException("Reopening must not revive captured profile");
            fields=transfer.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();fields.get(1).setValue("copy");
            press(transfer,"Kopie prüfen");press(transfer,"Bestätigen");
            if(!manager.exportText("copy").equals(exported))throw new IllegalStateException("Native saved-profile copy mismatch");
            fields.get(1).setValue("source");press(transfer,"Kopie prüfen");press(transfer,"Bestätigen");
            if(manager.list().size()!=3 || !manager.exportText("source").equals(exported))throw new IllegalStateException("Existing destination must never be replaced");
            fields.get(1).setValue("invalid");client.keyboardHandler.setClipboard("{}");press(transfer,"Import prüfen");
            if(button(transfer,"Bestätigen").active || manager.list().size()!=3 || !java.util.Arrays.equals(initial,manager.snapshot()))throw new IllegalStateException("Rejected import changed settings/files or retained preview");
            for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Transfer activated a module");
            var commandTimers=nova.timerScreen();client.gui.setScreen(commandTimers);commandTimers.onClose();
            if(!(client.gui.screen() instanceof NovaScreen) || !button(client.gui.screen(),"Profile").visible)throw new IllegalStateException("Timer command return lost complete workspace context");
            System.out.println("UNKNOWN_NOVA_PROFILE_TRANSFER_SCREEN_PASS: actual native buttons, clipboard export/captured import, create-only copy, invalid-input/edit/resize/removal cancellation and full timer-command workspace return; synthetic input, not physical clipboard/OS acceptance");
        }finally{
            client.gui.setScreen(workspace);client.keyboardHandler.setClipboard(savedClipboard);
            try(var paths=java.nio.file.Files.walk(root)){for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())java.nio.file.Files.deleteIfExists(path);}
        }
    }
    private void testProfileUpgrades(net.minecraft.client.Minecraft client)throws Exception{
        stage="profile-additive-upgrade-captured-preview-and-confirmation";
        var root=java.nio.file.Files.createTempDirectory("nova-profile-upgrade-smoke-");String clipboard=client.keyboardHandler.getClipboard();
        var manager=new dev.unknownnova.core.profiles.ProfileManager(modules,timers,new java.util.HashSet<>(),new dev.unknownnova.core.profiles.ProfileStore(root.resolve("profiles")));
        byte[] initial=manager.snapshot();
        try{
            manager.save("current",false);var old=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(initial));
            for(String key:List.of("setting.progress-timers.hud-scale","setting.progress-timers.hud-palette","setting.progress-timers.hud-opacity","setting.sound-detector.hud","setting.sound-detector.x-percent","setting.sound-detector.y-percent","setting.sound-detector.hud-rows","setting.sound-detector.direction","setting.sound-detector.coordinates","setting.amethyst-scanner.budding","setting.amethyst-scanner.clusters","setting.amethyst-scanner.buds","setting.amethyst-scanner.outlines","setting.amethyst-scanner.storage","setting.amethyst-scanner.ores","setting.amethyst-scanner.spawners","setting.auto-tool.creative","setting.auto-respawn.only-focused","setting.auto-respawn.death-waypoint","setting.auto-replenish.empty-hotbar","setting.auto-replenish.offhand-stacks","setting.hud-privacy.chat","setting.hud-privacy.boss-bars","setting.hud-privacy.messages","setting.hud-privacy.nova-hud","setting.zoom.transition-millis","setting.status-hud.equipment-durability","setting.status-hud.equipment-warning-percent","setting.tnt-timer.fuse-first","setting.tnt-timer.warning-ticks","setting.world-info.target-block","setting.world-info.light-extrema","setting.status-hud.survival-status","setting.status-hud.low-food-warning"))if(old.remove(key)==null)throw new IllegalStateException("Installed upgrade field missing");
            String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            java.nio.file.Files.writeString(root.resolve("profiles/legacy.nova-profile"),text);
            setSetting("progress-timers","hud-scale",180);setSetting("progress-timers","hud-palette",2);setSetting("progress-timers","hud-opacity",30);
            setSetting("world-info","target-block",true);setSetting("world-info","light-extrema",true);setSetting("status-hud","survival-status",true);setSetting("status-hud","low-food-warning",10);
            setSetting("zoom","transition-millis",500);setSetting("status-hud","equipment-durability",true);setSetting("status-hud","equipment-warning-percent",50);setSetting("tnt-timer","fuse-first",true);setSetting("tnt-timer","warning-ticks",200);
            setSetting("auto-respawn","death-waypoint",true);for(String key:List.of("empty-hotbar","offhand-stacks"))setSetting("auto-replenish",key,true);setSetting("sound-detector","x-percent",17d);for(String key:List.of("storage","ores","spawners"))setSetting("amethyst-scanner",key,true);byte[] current=manager.snapshot();
            var transfer=new ProfileTransferScreen(workspace,manager,"legacy");client.gui.setScreen(transfer);
            transfer.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.getMessage().getString().startsWith("Neues Zielprofil")).findFirst().orElseThrow().setValue("upgraded");
            client.keyboardHandler.setClipboard(text);press(transfer,"Import prüfen");
            if(button(transfer,"Bestätigen").active || manager.list().size()!=2)throw new IllegalStateException("Strict import must still reject missing fields");
            press(transfer,"Nova ergänzen: AUS");press(transfer,"Import prüfen");
            if(!(client.gui.screen() instanceof ProfileUpgradeScreen review) || !button(review,"Neu speichern").active || manager.list().size()!=2)throw new IllegalStateException("Upgrade stage must only open captured review");
            press(review,">");press(review,"<");client.keyboardHandler.setClipboard("changed after capture");press(review,"Neu speichern");
            var exported=dev.unknownnova.core.profiles.ProfileCodec.decode(manager.exportText("upgraded").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            if(!exported.get("setting.sound-detector.x-percent").equals("d:100.0") || !java.util.Arrays.equals(current,manager.snapshot()) || button(review,"Neu speichern").active)throw new IllegalStateException("Upgrade must use built-in defaults, not current settings or later clipboard, and never apply");
            if(!exported.get("setting.progress-timers.hud-scale").equals("i:100") || !exported.get("setting.progress-timers.hud-palette").equals("i:0") || !exported.get("setting.progress-timers.hud-opacity").equals("i:100"))throw new IllegalStateException("Appearance upgrade must use built-in defaults, not live styles");
            if(!exported.get("setting.auto-respawn.death-waypoint").equals("b:false"))throw new IllegalStateException("Death waypoint upgrade must use built-in false without applying");
            for(String key:List.of("empty-hotbar","offhand-stacks"))if(!exported.get("setting.auto-replenish."+key).equals("b:false"))throw new IllegalStateException("Replenish upgrade default must stay false, not current enabled mode");
            for(String key:List.of("storage","ores","spawners"))if(!exported.get("setting.amethyst-scanner."+key).equals("b:false"))throw new IllegalStateException("Scanner upgrade default must stay false, not current enabled selector");
            if(!exported.get("setting.zoom.transition-millis").equals("i:0") || !exported.get("setting.status-hud.equipment-durability").equals("b:false") || !exported.get("setting.status-hud.equipment-warning-percent").equals("i:10") || !exported.get("setting.tnt-timer.fuse-first").equals("b:false") || !exported.get("setting.tnt-timer.warning-ticks").equals("i:0"))throw new IllegalStateException("Gameplay display upgrade must use five built-in defaults, never active values");
            for(String key:List.of("setting.world-info.target-block","setting.world-info.light-extrema","setting.status-hud.survival-status","setting.status-hud.low-food-warning"))if(!exported.get(key).equals(key.endsWith("low-food-warning")?"i:0":"b:false"))throw new IllegalStateException("Diagnostic upgrade must use default-off, never current modes");
            if(!java.nio.file.Files.readString(root.resolve("profiles/legacy.nova-profile")).equals(text))throw new IllegalStateException("Upgrade modified source file");
            press(review,"Zurück");
            transfer.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.getMessage().getString().startsWith("Neues Zielprofil")).findFirst().orElseThrow().setValue("from-file");
            press(transfer,"Kopie prüfen");var resized=(ProfileUpgradeScreen)client.gui.screen();resized.resize(resized.width,resized.height);
            if(button(resized,"Neu speichern").active || manager.list().contains("from-file"))throw new IllegalStateException("Upgrade resize did not discard staged write");
            press(resized,"Zurück");press(transfer,"Kopie prüfen");var removed=(ProfileUpgradeScreen)client.gui.screen();client.gui.setScreen(workspace);client.gui.setScreen(removed);
            if(button(removed,"Neu speichern").active)throw new IllegalStateException("Reopened upgrade resurrected pending bytes");
            press(removed,"Zurück");
            transfer.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.getMessage().getString().startsWith("Neues Zielprofil")).findFirst().orElseThrow().setValue("upgraded");
            String saved=manager.exportText("upgraded");press(transfer,"Kopie prüfen");var exists=(ProfileUpgradeScreen)client.gui.screen();press(exists,"Neu speichern");
            if(!manager.exportText("upgraded").equals(saved) || button(exists,"Neu speichern").active)throw new IllegalStateException("Upgrade replaced existing file or retained failed confirmation");
            for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Upgrade activated module");
            System.out.println("UNKNOWN_NOVA_PROFILE_UPGRADE_SCREEN_PASS: strict path unchanged, explicit 34-field captured additive review/paging, built-in not current defaults, clipboard replacement ignored, create-only save/source unchanged, resize/removal/reopen/existing-target one-shot rejection; no activation, physical clipboard or OS proof");
        }finally{
            client.gui.setScreen(workspace);manager.apply(initial);client.keyboardHandler.setClipboard(clipboard);
            try(var paths=java.nio.file.Files.walk(root)){for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())java.nio.file.Files.deleteIfExists(path);}
        }
    }
    private void testReplenishSettings(net.minecraft.client.Minecraft client,dev.unknownnova.core.ModuleDefinition definition){
        byte[] before=nova.profileFeatures().snapshot();var found=new java.util.HashSet<String>();
        var settings=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(settings);
        for(int page=0;page<5;page++){
            for(var setting:definition.settings())if(List.of("empty-hotbar","offhand-stacks").contains(setting.id())){
                if(settings.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.visible && b.getMessage().getString().equals(setting.title()+": false"))){press(settings,setting.title()+": false");press(settings,setting.title()+": true");found.add(setting.id());}
            }
            if(found.size()==2)break;press(settings,">");
        }
        if(found.size()!=2 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()) || modules.state("auto-replenish")!=ModuleRegistry.State.DISABLED || nova.inventoryFeatures().rememberedSlots()!=0)throw new IllegalStateException("Replenish paged modes inaccessible, default-on or created no-world templates");
        var added=new java.util.HashSet<String>();
        if(definition.settings().size()!=13)throw new IllegalStateException("Missing replenish controls");
        try{
            for(var option:definition.settings()){
                var controls=ModuleSettingsScreen.reveal(workspace,modules,definition,option.id(),null,null);client.gui.setScreen(controls);controls.resize(320,240);Object old=option.value();
                if(old instanceof Boolean || !option.choices().isEmpty()){
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().startsWith(option.title()+": ")).findFirst().orElseThrow();
                    for(int n=0;n<(old instanceof Boolean?2:option.choices().size());n++)button.onPress(pointer(0,0,0));
                }else{
                    var field=controls.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(f->f.getMessage().getString().equals(option.title())).findFirst().orElseThrow();
                    var button=controls.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getY()==field.getY()&&b.getMessage().getString().equals("Setzen")).findFirst().orElseThrow();
                    for(String bad:old instanceof String?List.of("stone","#minecraft:logs","minecraft:stone;kill"):List.of("NaN","-1","2000000")){field.setValue(bad);button.onPress(pointer(0,0,0));if(!old.equals(option.value()))throw new IllegalStateException("Invalid refill setting accepted");}
                    String valid=old instanceof String?" minecraft:stone, minecraft:stone ":"0";
                    field.setValue(valid);button.onPress(pointer(0,0,0));
                    if(!(old instanceof String?"minecraft:stone":Integer.valueOf(0)).equals(option.value()))throw new IllegalStateException("Replenish native setter ignored");
                    field.setValue(old.toString());button.onPress(pointer(0,0,0));
                }
                if(!old.equals(option.value()))throw new IllegalStateException("Replenish control did not restore");
                if(!List.of("threshold","delay-ticks","skip-selected","empty-hotbar","offhand-stacks").contains(option.id()))added.add("setting.auto-replenish."+option.id());
            }
            var legacy=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(before));added.forEach(legacy::remove);String text=new String(dev.unknownnova.core.profiles.ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
            try{nova.profileFeatures().prepareImport(text);throw new IllegalStateException("Implicit replenish profile upgrade");}catch(IllegalArgumentException expected){}
            if(added.size()!=8 || nova.profileFeatures().prepareUpgrade(text).additions().size()!=8)throw new IllegalStateException("Replenish upgrade fields");
            System.out.println("UNKNOWN_NOVA_REPLENISH_UNION_SCREEN_PASS: all13 native controls at320x240, canonical exclusions/invalid input, zero bounds, reversible choices and explicit8-field upgrade; no world proof");
        }finally{client.gui.setScreen(workspace);nova.profileFeatures().apply(before);}
        System.out.println("UNKNOWN_NOVA_REPLENISH_MODES_SCREEN_PASS: two default-off modes reached through native settings paging, toggle/restore and warning; no-world zero templates/actions, same registry and guarded SWAP path");
    }
    private void testBlockScannerSettings(net.minecraft.client.Minecraft client,dev.unknownnova.core.ModuleDefinition definition){
        byte[] before=nova.profileFeatures().snapshot();var found=new java.util.HashSet<String>();
        var settings=new ModuleSettingsScreen(workspace,modules,definition,nova.soundFeatures(),nova.observationFeatures());client.gui.setScreen(settings);
        for(int page=0;page<9;page++){
            for(var setting:definition.settings())if(List.of("storage","ores","spawners").contains(setting.id())){
                var candidate=settings.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.visible && b.getMessage().getString().equals(setting.title()+": false")).findFirst();
                if(candidate.isPresent()){press(settings,setting.title()+": false");press(settings,setting.title()+": true");found.add(setting.id());}
            }
            if(found.size()==3)break;press(settings,">");
        }
        if(found.size()!=3 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()) || modules.state("amethyst-scanner")!=ModuleRegistry.State.DISABLED || nova.observationFeatures().result()!=null)throw new IllegalStateException("Paged Block ESP selectors inaccessible/default-on or activated scanner");
        System.out.println("UNKNOWN_NOVA_BLOCK_ESP_SCREEN_PASS: three default-off selectors reached through native settings paging, toggled and restored; seven list groups; original single scanner/renderer/registry identity, no-world no sampling or activation");
    }
    private void testHudWorkflow(net.minecraft.client.Minecraft client)throws Exception{
        stage="six-hud-workflow-tools-native";byte[] initial=nova.profileFeatures().snapshot();String clipboard=client.keyboardHandler.getClipboard();
        try{
            var layout=new HudLayoutScreen(workspace,modules);client.gui.setScreen(layout);layout.resize(960,540);press(layout,"Werkzeuge");var tools=client.gui.screen();tools.resize(320,240);
            press(tools,"Karte suchen");var picker=client.gui.screen();picker.resize(320,240);
            var query=picker.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();query.setValue("FPS HUD");var stale=button(picker,"FPS HUD [fps-hud]");query.setValue("session timer");stale.onPress(pointer(0,0,0));if(client.gui.screen()!=picker)throw new IllegalStateException("Stale card row navigated");
            press(picker,"Session Timer [session-timer]");if(client.gui.screen()!=layout || !layout.selectedId().equals("session-timer"))throw new IllegalStateException("Searchable direct selection");
            press(layout,"Werkzeuge");tools=client.gui.screen();tools.resize(320,240);press(tools,"Vorschau: alle Karten");press(tools,"Zurück");
            if(!layout.visibleIds().equals(List.of("session-timer")))throw new IllegalStateException("Selected-only visibility/hit/snapping view");
            press(layout,"Werkzeuge");tools=client.gui.screen();press(tools,"X bearbeiten");var editor=client.gui.screen();
            var fields=editor.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();fields.getFirst().setValue("22");press(editor,"Setzen");press(editor,"Zurück");tools=client.gui.screen();
            press(tools,"Y bearbeiten");editor=client.gui.screen();fields=editor.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();fields.getLast().setValue("33");editor.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getMessage().getString().equals("Setzen")).toList().getLast().onPress(pointer(0,0,0));press(editor,"Zurück");tools=client.gui.screen();
            if(!layout.tools().position("session-timer").equals(new dev.unknownnova.core.features.combined.HudLayoutTools.Position(22,33)))throw new IllegalStateException("Position axis reveal/editor mismatch");
            press(tools,"Quelle: world-info");picker=client.gui.screen();query=picker.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();query.setValue("fps hud");press(picker,"FPS HUD [fps-hud]");tools=client.gui.screen();
            setSetting("fps-hud","hud-x",11d);setSetting("fps-hud","hud-y",44d);byte[] before=nova.profileFeatures().snapshot();press(tools,"Kopie prüfen");var review=client.gui.screen();
            if(!(review instanceof ValueReviewScreen) || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Copy preview wrote settings");var oneShot=button(review,"Position übernehmen");oneShot.onPress(pointer(0,0,0));var once=nova.profileFeatures().snapshot();oneShot.onPress(pointer(0,0,0));if(!java.util.Arrays.equals(once,nova.profileFeatures().snapshot()) || !layout.tools().position("session-timer").equals(new dev.unknownnova.core.features.combined.HudLayoutTools.Position(11,44)))throw new IllegalStateException("Reviewed one-shot XY copy");press(review,"Zurück");tools=client.gui.screen();
            press(tools,"Kopie prüfen");review=client.gui.screen();setSetting("fps-hud","hud-x",12d);setSetting("fps-hud","hud-x",11d);before=nova.profileFeatures().snapshot();press(review,"Position übernehmen");if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()) || button(review,"Position übernehmen").active)throw new IllegalStateException("Copy source ABA not rejected");press(review,"Zurück");tools=client.gui.screen();
            press(tools,"Kopie prüfen");review=client.gui.screen();var capturedConfirm=button(review,"Position übernehmen");before=nova.profileFeatures().snapshot();review.resize(320,240);capturedConfirm.onPress(pointer(0,0,0));if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()) || button(review,"Position übernehmen").active)throw new IllegalStateException("Resized position review accepted stale confirmation");press(review,"Zurück");tools=client.gui.screen();
            press(tools,"Position-Standard prüfen");review=client.gui.screen();press(review,"Position übernehmen");press(review,"Zurück");tools=client.gui.screen();
            var defaults=new dev.unknownnova.core.features.combined.HudLayoutTools.Position(0,35);if(!layout.tools().position("session-timer").equals(defaults))throw new IllegalStateException("Position-only built-in reset");
            press(tools,"Rückgängig");if(!layout.tools().position("session-timer").equals(new dev.unknownnova.core.features.combined.HudLayoutTools.Position(11,44)))throw new IllegalStateException("Reset undo mismatch");press(tools,"Wiederholen");if(!layout.tools().position("session-timer").equals(defaults))throw new IllegalStateException("Reset redo mismatch");
            setSetting("session-timer","hud-x",50d);setSetting("session-timer","hud-x",0d);before=nova.profileFeatures().snapshot();press(tools,"Rückgängig");if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()) || layout.tools().redoSize()!=0)throw new IllegalStateException("Undo position ABA overwrote external edit");
            for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Workflow tools activated module");
            if(!clipboard.equals(client.keyboardHandler.getClipboard()) || nova.utilityHudFeatures().fpsObservations()!=0)throw new IllegalStateException("Workflow tools leaked IO/live sampling");
            System.out.println("UNKNOWN_NOVA_HUD_WORKFLOW_SCREEN_PASS: six tools via actual card/source choosers/stale row, selected-only view, both numeric axis editors, frozen one-shot XY copy/source ABA/resize rejection, position-only built-in reset and undo/redo/external ABA;320x240 controls, no activation/clipboard/sample or physical-input claim");
        }finally{client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    private void selectHud(HudLayoutScreen editor,String id){
        for(int i=0;i<HudLayoutScreen.IDS.size() && !editor.selectedId().equals(id);i++){
            var title=modules.definitions().stream().filter(d->d.id().equals(editor.selectedId())).findFirst().orElseThrow().title();press(editor,"Anzeige: "+title);
        }
        if(!editor.selectedId().equals(id))throw new IllegalStateException("Utility HUD selector unreachable");
    }
    private void testUtilityHudLayout(net.minecraft.client.Minecraft client)throws Exception{
        stage="six-utility-layout-native-geometry-and-revisions";byte[] initial=nova.profileFeatures().snapshot();
        String[] keys={"slot-breakdown","movement-state","count-menus","cycle-details","statistics","warning-ms"};
        try{
            var editor=new HudLayoutScreen(workspace,modules);client.gui.setScreen(editor);editor.resize(960,540);
            for(int i=0;i<UtilityHudModules.IDS.size();i++){
                String id=UtilityHudModules.IDS.get(i);selectHud(editor,id);setSetting(id,"hud-x",37.7d);setSetting(id,"hud-y",62.3d);
                var sample=editor.sampleLines(id);if(!sample.getFirst().contains("MUSTER"))throw new IllegalStateException("Utility preview lacks sample disclosure");
                var bounds=editor.selectedBounds();if(bounds.width()!=Math.min(960,HudCards.width(client.font,sample,true)) || bounds.height()!=HudCards.height(sample))throw new IllegalStateException("Utility preview shared geometry mismatch");
                var b=editor.selectedBounds();double x=b.x()+10,y=b.y()+10;
                if(!editor.mouseClicked(pointer(x,y,0),false) || !editor.mouseDragged(pointer(x+35,y+25,0),35,25))throw new IllegalStateException("Utility deferred gesture missing");
                if(i==5)setSetting(id,keys[i],150);else setSetting(id,keys[i],i!=2);
                if(editor.mouseReleased(pointer(x+35,y+25,0)))throw new IllegalStateException("Utility presentation change failed to cancel pending drag");
                var expanded=editor.sampleLines(id);if(expanded.equals(sample))throw new IllegalStateException("Utility option not reflected in sample");
                if(i==5)setSetting(id,keys[i],0);else setSetting(id,keys[i],i==2);
                // ABA changes are rejected even when dimensions and content return to the original.
                b=editor.selectedBounds();x=b.x()+10;y=b.y()+10;editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(x+35,y+25,0),35,25);
                if(i==5){setSetting(id,keys[i],150);setSetting(id,keys[i],0);}else{setSetting(id,keys[i],i!=2);setSetting(id,keys[i],i==2);}
                byte[] before=nova.profileFeatures().snapshot();if(editor.mouseReleased(pointer(x+35,y+25,0)) || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Utility presentation ABA overwrote profile");
                b=editor.selectedBounds();x=b.x()+10;y=b.y()+10;editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(x+35,y+25,0),35,25);setSetting(id,"hud-x",50d);setSetting(id,"hud-x",37.7d);
                if(editor.mouseReleased(pointer(x+35,y+25,0)) || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Utility position ABA overwrote pending drag");
            }
            // Snapping uses all registered representative cards; target option/position ABA cancels.
            selectHud(editor,"session-timer");press(editor,"Karten: AUS");
            for(boolean position:new boolean[]{false,true}){
                var b=editor.selectedBounds();double x=b.x()+10,y=b.y()+10;editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(x+25,y+25,0),25,25);
                if(position){setSetting("inventory-summary","hud-x",50d);setSetting("inventory-summary","hud-x",37.7d);}else{setSetting("inventory-summary","slot-breakdown",true);setSetting("inventory-summary","slot-breakdown",false);}
                byte[] before=nova.profileFeatures().snapshot();if(editor.mouseReleased(pointer(x+25,y+25,0)) || editor.guideX()!=null || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Other utility anchor ABA overwrote frozen gesture");
            }
            for(int width:new int[]{320,640,960}){editor.resize(width,width*3/4);for(String id:UtilityHudModules.IDS){var b=editor.cardBounds(id);if(b.x()<0 || b.y()<0 || b.x()+b.width()>editor.width || b.y()+b.height()>editor.height)throw new IllegalStateException("Utility sample bounds escape viewport");}}
            for(String id:UtilityHudModules.IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED || !nova.utilityHudFeatures().lines(id).isEmpty())throw new IllegalStateException("Utility layout sampled or activated runtime");
            if(nova.utilityHudFeatures().inventoryReads()!=0 || nova.utilityHudFeatures().fpsObservations()!=0)throw new IllegalStateException("Utility preview collected live data");
            System.out.println("UNKNOWN_NOVA_UTILITY_LAYOUT_SCREEN_PASS: all six utility cards in shared editor, option-aware immutable MUSTER content/shared clipped geometry, selected option and position ABA plus other-anchor geometry/position ABA cancellation,320/640/960 bounds; all registered cards have native click/drag/nudge/undo/Back/resize coverage, no runtime reads/activation or pixel/physical proof");
        }finally{client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    private void testHudLayout(net.minecraft.client.Minecraft client)throws Exception{
        stage="multi-hud-native-gesture-transactions";
        byte[] initial=nova.profileFeatures().snapshot();
        try{
            press(workspace,"HUD Layout");
            if(!(client.gui.screen() instanceof HudLayoutScreen))throw new IllegalStateException("Workspace HUD navigation");
            var editor=(HudLayoutScreen)client.gui.screen();
            for(String id:HudLayoutScreen.IDS){
                String title=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow().title();
                if(!button(editor,"Anzeige: "+title).visible)throw new IllegalStateException("HUD selector cycle");
                press(editor,"Zentrieren");setSetting(id,id.equals("sound-detector")?"x-percent":"hud-x",37.7d);setSetting(id,id.equals("sound-detector")?"y-percent":"hud-y",62.3d);
                var initialBounds=editor.selectedBounds();
                editor.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT,0,0));
                if(editor.width>initialBounds.width()+8 && editor.selectedBounds().x()!=initialBounds.x()+1)throw new IllegalStateException("HUD arrow pixel step");
                press(editor,"Rückgängig");
                byte[] before=nova.profileFeatures().snapshot();var b=editor.selectedBounds();
                double x=b.x()+b.width()/2d,y=Math.max(56,Math.min(editor.height-30,b.y()+b.height()/2d));
                if(!editor.mouseClicked(pointer(x,y,0),false) || !editor.mouseReleased(pointer(x,y,0)))throw new IllegalStateException("HUD native click handlers");
                if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("HUD click-only precision drift");
                editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(-100,-100,0),-100,-100);
                if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Unfinished HUD drag leaked to profile");
                editor.mouseReleased(pointer(-100,-100,0));
                var moved=editor.selectedBounds();
                if(moved.x()!=Math.min(4,(editor.width-moved.width())/2) || moved.y()!=Math.min(4,(editor.height-moved.height())/2))throw new IllegalStateException("HUD release not clamped");
                press(editor,"Rückgängig");if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("HUD undo didn't preserve profile bytes");
                b=editor.selectedBounds();x=b.x()+b.width()/2d;y=Math.max(56,Math.min(editor.height-30,b.y()+b.height()/2d));
                editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(100000,100000,0),1,1);
                editor.resize(editor.width,editor.height);
                if(editor.mouseReleased(pointer(100000,100000,0)) || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("HUD resize didn't cancel pending gesture");
                editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(100000,100000,0),1,1);editor.onClose();
                if(client.gui.screen()!=workspace || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("HUD Back lost parent or committed pending gesture");
                client.gui.setScreen(editor);
                b=editor.selectedBounds();x=b.x()+b.width()/2d;y=Math.max(56,Math.min(editor.height-30,b.y()+b.height()/2d));
                editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(-100,-100,0),-100,-100);
                press(editor,"Anzeige: "+title);
                if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("HUD selection switch committed pending gesture");
            }
            if(HudLayoutScreen.IDS.size()!=36 || !HudLayoutScreen.IDS.containsAll(List.of("progress-timers","sound-detector")))throw new IllegalStateException("Thirty-six-card integration missing");
            for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("HUD editor enabled module");
            System.out.println("UNKNOWN_NOVA_HUD_LAYOUT_SCREEN_PASS: "+HudLayoutScreen.IDS.size()+" sample cards, workspace navigation, actual native click/drag/release/buttons, no pending profile writes, bounded release/undo, resize and Back cancellation; no activation, synthetic input not physical/pixel acceptance");
        }finally{client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    private void testHudAlignment(net.minecraft.client.Minecraft client)throws Exception{
        stage="hud-grid-card-guides-transaction-and-mode-cancellation";
        byte[] initial=nova.profileFeatures().snapshot();
        try{
            setSetting("world-info","hud-x",37.7d);setSetting("world-info","hud-y",62.3d);
            var editor=new HudLayoutScreen(workspace,modules);client.gui.setScreen(editor);editor.resize(800,480);
            press(editor,"Raster: AUS"); // explicit 8px, card alignment remains default off
            byte[] before=nova.profileFeatures().snapshot();var b=editor.selectedBounds();double x=b.x()+10,y=b.y()+10;
            if(!editor.mouseClicked(pointer(x,y,0),false) || !editor.mouseReleased(pointer(x,y,0)))throw new IllegalStateException("Grid click handlers");
            if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Grid click-only quantized profile");
            editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(108,108,0),1,1); // raw top-left98 -> grid96
            if(editor.selectedBounds().x()!=96 || editor.selectedBounds().y()!=96 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Native raster preview not 8px or wrote pending settings");
            editor.mouseReleased(pointer(108,108,0));if(editor.selectedBounds().x()!=96 || editor.selectedBounds().y()!=96)throw new IllegalStateException("Native raster release mismatch");
            press(editor,"Rückgängig");if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Raster undo changed schema/values");
            press(editor,"Raster: 8");press(editor,"Raster: 16");press(editor,"Raster: 32");press(editor,"Karten: AUS");
            setSetting("status-hud","hud-x",0d);setSetting("status-hud","hud-y",50d);before=nova.profileFeatures().snapshot();
            // Exact edge target: +1 px was ambiguous when another card anchor was closer.
            var target=editor.cardBounds("status-hud");b=editor.selectedBounds();x=b.x()+10;y=b.y()+10;
            editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(target.x()+10,target.y()+10,0),1,1);
            if(editor.guideX()==null || editor.guideY()==null || editor.selectedBounds().x()!=target.x() || editor.selectedBounds().y()!=target.y())throw new IllegalStateException("Native card edge guides absent or not magnetic");
            if(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Card guides committed pending layout");
            setSetting("status-hud","hud-y",25d);byte[] externallyChanged=nova.profileFeatures().snapshot();
            if(editor.mouseReleased(pointer(target.x()+10,target.y()+10,0)) || editor.guideX()!=null || !java.util.Arrays.equals(externallyChanged,nova.profileFeatures().snapshot()))throw new IllegalStateException("Changed target must invalidate frozen card gesture without overwriting external edit");
            b=editor.selectedBounds();x=b.x()+10;y=b.y()+10;editor.mouseClicked(pointer(x,y,0),false);editor.mouseDragged(pointer(106,106,0),1,1);
            press(editor,"Karten: AN");if(editor.mouseReleased(pointer(106,106,0)) || !java.util.Arrays.equals(externallyChanged,nova.profileFeatures().snapshot()))throw new IllegalStateException("Mode switch must discard gesture");
            for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Alignment enabled a module");
            System.out.println("UNKNOWN_NOVA_HUD_ALIGNMENT_SCREEN_PASS: actual 8px raster preview/release/undo, click precision, mode cycle, other-card magnetic guides, frozen-target invalidation and mode-switch cancellation; unchanged schema/default-off modules, synthetic input not pixel/physical proof");
        }finally{client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    private void testPrivacySelectors(net.minecraft.client.Minecraft client)throws Exception{
        stage="privacy-seven-surface-published-mask-and-native-paging";
        byte[] initial=nova.profileFeatures().snapshot();
        var ids=List.of("hotbar","sidebar","player-list","chat","boss-bars","messages","nova-hud");
        try{
            var definition=modules.definitions().stream().filter(d->d.id().equals("hud-privacy")).findFirst().orElseThrow();
            if(definition.settings().size()!=13 || !definition.settings().subList(0,7).stream().map(dev.unknownnova.core.Setting::id).toList().equals(ids) || VisualModules.Surface.values().length!=7)throw new IllegalStateException("Privacy original surfaces/detail settings differ");
            var editor=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(editor);editor.resize(320,240);
            var seen=new java.util.HashSet<String>();
            for(int page=0;page<7;page++){
                for(var setting:definition.settings())if(editor.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.getMessage().getString().equals(setting.title()+": true")))seen.add(setting.id());
                press(editor,">");
            }
            if(!seen.containsAll(ids))throw new IllegalStateException("Privacy settings inaccessible via native paging");
            modules.enable("hud-privacy");
            for(int mask=0;mask<128;mask++){
                for(int i=0;i<ids.size();i++)setSetting("hud-privacy",ids.get(i),(mask&(1<<i))!=0);
                modules.tick();
                for(var surface:VisualModules.Surface.values()){
                    int[] calls={0};var layer=nova.visualFeatures().wrap(surface,(g,d)->calls[0]++);layer.extractRenderState(null,null);
                    if(calls[0]!=((mask&(1<<surface.ordinal()))==0?1:0))throw new IllegalStateException("Privacy selector mask mismatch "+mask+" "+surface);
                }
            }
            modules.disable("hud-privacy");
            int[] delegated={0};VisualModules.novaHud((g,d)->delegated[0]++).extractRenderState(null,null);
            if(delegated[0]!=1)throw new IllegalStateException("Disabled Nova HUD privacy did not delegate");
            System.out.println("UNKNOWN_NOVA_PRIVACY_SELECTORS_SCREEN_PASS: seven existing-module selectors, native paged reachability, all128 boolean masks over seven surfaces, disabled Nova delegation; synthetic callbacks not in-world render or anonymity proof");
        }finally{if(modules.state("hud-privacy")==ModuleRegistry.State.ENABLED)modules.disable("hud-privacy");client.gui.setScreen(workspace);nova.profileFeatures().apply(initial);}
    }
    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(done)return;
            try {
                // Each screen still requires 30 real extracted frames EACH. Software render speed
                // is not tied to client ticks; 140 screens need a bounded 360s tick budget plus the independent600s CI wall deadline.
                if(++ticks>7200)throw new IllegalStateException("Smoke tick deadline, screen="+(client.gui.screen()==null?"null":client.gui.screen().getClass().getSimpleName()));
                if(ticks<40)return;
                if(nova==null){
                    nova=FabricLoader.getInstance().getEntrypoints("client",ClientModInitializer.class).stream().filter(NovaClient.class::isInstance).map(NovaClient.class::cast).findFirst().orElseThrow();
                    modules=nova.registry();timers=nova.timerFeature();
                    if(!modules.definitions().stream().map(d->d.id()).toList().equals(IDS))throw new IllegalStateException("Wrong canonical registry: "+modules.definitions().stream().map(d->d.id()).toList());
                    for(String id:IDS)if(modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Automatic activation");
                }
                if(phase==-1){
                    if(client.gui.screen() instanceof NovaScreen opened){
                        workspace=opened;screen=opened;frames=0;phase=0;testNewClickGui();
                        var layoutButton=button(workspace,"Wegpunkte");
                        for(var category:dev.unknownnova.core.Category.values()){
                            var categoryButton=button(workspace,category.name());
                            if(categoryButton.getY()+categoryButton.getHeight()>layoutButton.getY())throw new IllegalStateException("HUD navigation overlaps sidebar category at actual viewport");
                        }
                        var search=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                        for(String name:List.of("Progress Timers","Sprint","Auto Tool","Auto Respawn","Entity ESP","Fullbright","HUD Privacy","Auto Totem","Auto Replenish","Zoom","World Info","Sound Detector","Time Changer","Staff Detector","Block ESP / Amethyst","Status HUD","TNT Timer","Break Progress","Camera Comfort")){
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
                if(screen instanceof SettingsBrowserScreen || screen instanceof WaypointToolsScreen || screen instanceof ProgressScreen.Appearance || screen instanceof ModuleSettingsScreen || screen instanceof ObservationScreen || screen instanceof ProfileTransferScreen || screen instanceof WaypointScreen || screen instanceof SoundRulesScreen || screen instanceof SoundHistoryScreen || screen instanceof ProfileUpgradeScreen || screen instanceof WaypointEntryScreen || screen instanceof WaypointTransferScreen || screen instanceof RespawnHistoryScreen || screen instanceof SessionTransferScreen || screen instanceof SoundRuleEditScreen || screen instanceof ModuleBindingsScreen || screen instanceof ProfileLoadScreen || screen instanceof ValueReviewScreen || screen instanceof ProfileCompareScreen){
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
                    testTimerTools(client);phase=1;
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
                    testPrivacySelectors(client);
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
                    if(phase==6)testReplenishSettings(client,definition);
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase++;
                }else if(phase==7 || phase==8){
                    stage="view-module-settings";
                    String id=phase==7?"zoom":"world-info";
                    var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase++;
                }else if(phase==9 || phase==10){
                    stage="progress-editor-and-preview";
                    screen=phase==9?new ProgressScreen(workspace,timers):new ProgressScreen.Preview(workspace,timers);
                    if(phase==10){timers.milestones().setScalePercent(150);timers.milestones().setPalette(1);timers.milestones().setOpacityPercent(40);}
                    client.gui.setScreen(screen);
                    if(phase==9 && screen.children().stream().filter(EditBox.class::isInstance).count()!=3)throw new IllegalStateException("Progress editor fields");
                    if(timers.active())throw new IllegalStateException("Editor/preview must not enable timers");
                    phase++;
                }else if(phase==11){
                    if(!new dev.unknownnova.core.features.timers.ProgressStyle.Style(150,1,40).equals(TimerHud.lastStyle()))throw new IllegalStateException("Actual preview extraction did not use selected appearance");
                    timers.milestones().setScalePercent(100);timers.milestones().setPalette(0);timers.milestones().setOpacityPercent(100);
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
                    if(phase==16)testBlockScannerSettings(client,definition);
                    screen=new ModuleSettingsScreen(workspace,modules,definition,nova.soundFeatures(),nova.observationFeatures());client.gui.setScreen(screen);phase++;
                }else if(phase>=17 && phase<=19){
                    stage="passive-observation-empty-screens";
                    screen=new ObservationScreen(workspace,nova.observationFeatures(),phase-17);client.gui.setScreen(screen);
                    if(phase==18){
                        var field=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).filter(box->box.getMessage().getString().equals("Block-Funde filtern")).findFirst().orElseThrow();
                        if(!field.visible)throw new IllegalStateException("Amethyst search must be visible");field.setValue("empty");
                        for(String label:List.of("Art: alle","Art: knospend","Art: Cluster","Art: Knospen","Art: Lager","Art: Erze","Art: Spawner"))press(screen,label);
                        if(modules.state("amethyst-scanner")!=ModuleRegistry.State.DISABLED || nova.observationFeatures().result()!=null || !nova.observationFeatures().markerLines().isEmpty())throw new IllegalStateException("No-world filter activated scanner or geometry");
                        System.out.println("UNKNOWN_NOVA_AMETHYST_SCREEN_PASS: actual bounded search and seven kind-filter buttons in empty observation screen; no module activation or world reads; not physical/pixel approval");
                    }
                    if(phase==19)testWatchManagement(client);phase++;
                }else if(phase==20){
                    testProfileTransfers(client);
                    stage="profile-transfer-screen-layout";
                    screen=new ProfileTransferScreen(workspace,nova.profileFeatures(),"");client.gui.setScreen(screen);phase++;
                }else if(phase>=21 && phase<=25){
                    stage="raven-combined-display-settings";
                    String id=phase==21?"player-esp":phase==25?"camera-comfort":TelemetryModules.IDS.get(phase-22);
                    var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);phase++;
                }else if(phase==26){
                    testHudLayout(client);testHudAlignment(client);testUtilityHudLayout(client);testHudWorkflow(client);
                    stage="multi-hud-layout-sample-render";screen=new HudLayoutScreen(workspace,modules);client.gui.setScreen(screen);phase++;
                }else if(phase==27){
                    stage="waypoint-no-world-navigation-and-screen";
                    press(workspace,"Wegpunkte");screen=client.gui.screen();
                    if(!(screen instanceof WaypointScreen) || button(screen,"Hier markieren").active || button(screen,"Bestätigen").active)throw new IllegalStateException("No-world waypoints must not mark/confirm");
                    if(screen.children().stream().filter(EditBox.class::isInstance).count()!=2 || !nova.waypointFeatures().book().points().isEmpty())throw new IllegalStateException("No-world waypoint state/fields");
                    if(button(screen,"Ziel bearbeiten").active)throw new IllegalStateException("No-world editor must stay disabled");
                    press(screen,"Sort: Erstellung");press(screen,"Sort: Name");press(screen,"Sort: Entfernung");
                    if(!nova.waypointFeatures().book().points().isEmpty())throw new IllegalStateException("Sorting mutated no-world book");
                    System.out.println("UNKNOWN_NOVA_WAYPOINT_MANAGEMENT_SCREEN_PASS: existing navigation sort cycle, no-world edit/cleanup disabled, same screens and RAM book; synthetic callbacks not physical-input acceptance");
                    System.out.println("UNKNOWN_NOVA_WAYPOINT_SCREEN_PASS: actual workspace navigation, empty world-bound book, two bounded fields and disabled mark/confirm without world; no module activation or physical/pixel approval");
                    phase++;
                }else if(phase==28){
                    stage="sound-rules-no-world-navigation";
                    client.gui.setScreen(new SoundHistoryScreen(workspace,nova.soundFeatures()));
                    press(client.gui.screen(),"Sound-Regeln");screen=client.gui.screen();
                    if(!(screen instanceof SoundRulesScreen) || button(screen,"Regel hinzufügen").active || screen.children().stream().filter(EditBox.class::isInstance).count()!=1)throw new IllegalStateException("No-world rule editor bounds/guard");
                    if(!nova.soundFeatures().routes().rules().isEmpty())throw new IllegalStateException("Rule editor must not silently add/enable");
                    var soundInput=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                    soundInput.setValue("minecraft:block.chest.open");press(screen,"Sound prüfen");
                    var inspected=((SoundRulesScreen)screen).inspection();
                    if(inspected==null || inspected.rule()!=null || inspected.configuredRoute()!=dev.unknownnova.core.features.combined.SoundRoutes.Route.BOTH || button(screen,"Entfernen bestätigen").active)throw new IllegalStateException("No-world definition test must stay passive and not enable removal");
                    soundInput.setValue("minecraft:block.chest.*");press(screen,"Sound prüfen");if(((SoundRulesScreen)screen).inspection()!=null)throw new IllegalStateException("Sound-ID test accepted wildcard");
                    System.out.println("UNKNOWN_NOVA_SOUND_DIAGNOSTICS_SCREEN_PASS: exact-ID definition test without a world/module activation, default route, wildcard rejection and no deletion approval; same native screen, synthetic callbacks not physical input proof");
                    System.out.println("UNKNOWN_NOVA_SOUND_RULES_SCREEN_PASS: actual history/editor navigation, bounded prefix field and no-world disabled add; no audio mutation/auto-activation or physical input proof");
                    phase++;
                }else if(phase==29){
                    stage="auto-respawn-settings-and-safe-utility-defaults";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("auto-respawn")).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);
                    if(!definition.settings().stream().filter(s->s.id().equals("only-focused")).findFirst().orElseThrow().value().equals(true))throw new IllegalStateException("Respawn focus guard default");
                    if(!modules.definitions().stream().filter(d->d.id().equals("auto-tool")).findFirst().orElseThrow().settings().stream().filter(s->s.id().equals("creative")).findFirst().orElseThrow().value().equals(false))throw new IllegalStateException("Auto Tool creative guard default");
                    if(nova.utilityFeatures().toolSwitches()!=0 || nova.utilityFeatures().respawnRequests()!=0)throw new IllegalStateException("No-world utility action leaked");
                    System.out.println("UNKNOWN_NOVA_UTILITY_SETTINGS_SCREEN_PASS: native Auto Tool and Auto Respawn controls, explicit creative/focus safe defaults, no-world action counters zero; synthetic UI not gameplay/focus approval");phase++;
                }else if(phase==30){
                    testProfileUpgrades(client);stage="profile-upgrade-review-render-bounds";
                    var values=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()));values.remove("setting.auto-tool.creative");
                    var staged=nova.profileFeatures().prepareUpgrade(new String(dev.unknownnova.core.profiles.ProfileCodec.encode(values),java.nio.charset.StandardCharsets.US_ASCII));
                    screen=new ProfileUpgradeScreen(workspace,nova.profileFeatures(),"not-saved-preview",staged);client.gui.setScreen(screen);phase++;
                }else if(phase==31){
                    stage="waypoint-coordinate-entry-no-world";
                    var navigation=new WaypointScreen(workspace,nova.waypointFeatures());client.gui.setScreen(navigation);press(navigation,"Koordinaten");screen=client.gui.screen();
                    if(!(screen instanceof WaypointEntryScreen) || screen.children().stream().filter(EditBox.class::isInstance).count()!=5 || button(screen,"Prüfen").active || button(screen,"Bestätigen").active)throw new IllegalStateException("Manual waypoint no-world guard/fields");
                    phase++;
                }else if(phase==32){
                    stage="waypoint-transfer-no-world";
                    var navigation=new WaypointScreen(workspace,nova.waypointFeatures());client.gui.setScreen(navigation);press(navigation,"Transfer");screen=client.gui.screen();
                    if(!(screen instanceof WaypointTransferScreen) || button(screen,"Import prüfen").active || button(screen,"Export prüfen").active || button(screen,"Dimension leeren").active || button(screen,"Bestätigen").active || !nova.waypointFeatures().book().points().isEmpty())throw new IllegalStateException("Waypoint transfer no-world suppression");
                    System.out.println("UNKNOWN_NOVA_WAYPOINT_EXCHANGE_SCREEN_PASS: actual navigation to five bounded coordinate fields and captured transfer preview, no-world preparation/confirmation disabled, no clipboard read or mutation on open; synthetic input not physical OS approval");phase++;
                }else if(phase==33){
                    stage="respawn-attempt-history-no-world";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("auto-respawn")).findFirst().orElseThrow();
                    var settings=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(settings);
                    // Reach option on its ordinary settings page, without enabling module.
                    boolean found=false;for(int page=0;page<3;page++){
                        if(settings.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.getMessage().getString().equals("Tod-Wegpunkt vor Auto-Respawn: false"))){press(settings,"Tod-Wegpunkt vor Auto-Respawn: false");press(settings,"Tod-Wegpunkt vor Auto-Respawn: true");found=true;break;}press(settings,">");
                    }
                    if(!found)throw new IllegalStateException("Death waypoint default-off control inaccessible");
                    press(settings,"Respawn-Verlauf");screen=client.gui.screen();
                    if(!(screen instanceof RespawnHistoryScreen) || !nova.utilityFeatures().respawns().entries().isEmpty() || nova.utilityFeatures().respawnRequests()!=0 || !nova.waypointFeatures().book().points().isEmpty())throw new IllegalStateException("No-world history must stay empty and passive");
                    System.out.println("UNKNOWN_NOVA_RESPAWN_HISTORY_SCREEN_PASS: native paged default-off death waypoint toggle/restore and history navigation, empty no-world log and no respawn/point mutation; local attempts not server acknowledgements");phase++;
                }else if(phase==34){
                    stage="sound-transfer-no-world";
                    var editor=new SoundRulesScreen(workspace,nova.soundFeatures());client.gui.setScreen(editor);press(editor,"Transfer");screen=client.gui.screen();
                    if(!(screen instanceof SessionTransferScreen) || button(screen,"Import prüfen").active || button(screen,"Export prüfen").active || button(screen,"Bestätigen").active || !nova.soundFeatures().routes().rules().isEmpty())throw new IllegalStateException("No-world sound transfer must remain passive");phase++;
                }else if(phase==35){
                    stage="watch-transfer-no-world";
                    var editor=new ObservationScreen(workspace,nova.observationFeatures(),0);client.gui.setScreen(editor);press(editor,"Liste transferieren");screen=client.gui.screen();
                    if(!(screen instanceof SessionTransferScreen) || button(screen,"Import prüfen").active || button(screen,"Export prüfen").active || button(screen,"Bestätigen").active || !nova.observationFeatures().watch().members().isEmpty())throw new IllegalStateException("No-world watch transfer must remain passive");phase++;
                }else if(phase==36){
                    stage="sound-rule-edit-no-world-bounds";
                    // Separate synthetic model, not live sound routes; actual row navigation is a world test.
                    var model=new dev.unknownnova.core.features.combined.SoundRoutes();var rule=model.add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.HISTORY,250);
                    screen=new SoundRuleEditScreen(workspace,model,rule);client.gui.setScreen(screen);
                    if(screen.children().stream().filter(EditBox.class::isInstance).count()!=3 || button(screen,"Prüfen").active || button(screen,"Bestätigen").active)throw new IllegalStateException("No-world edit controls/guards");
                    press(screen,"Höher");press(screen,"Tiefer");
                    if(!model.rules().equals(List.of(rule)) || !nova.soundFeatures().routes().rules().isEmpty())throw new IllegalStateException("No-world priority drafts changed routing");
                    System.out.println("UNKNOWN_NOVA_SESSION_TOOLS_SCREEN_PASS: actual no-world navigation to both definition-only transfers; separate synthetic edit model with three bounded fields and passive priority buttons; no-world import/export/confirm disabled, no auto-activation or physical clipboard proof");phase++;
                }else if(phase==37){
                    stage="workspace-state-sort-and-module-bindings";
                    client.gui.setScreen(workspace);
                    var search=workspace.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();search.setValue("Fullbright");
                    press(workspace,"Status: alle");
                    if(workspace.children().stream().filter(Button.class::isInstance).map(Button.class::cast).anyMatch(b->b.getMessage().getString().startsWith("Fullbright ·")))throw new IllegalStateException("Enabled-only view leaked disabled module");
                    press(workspace,"Status: an");
                    if(!button(workspace,"Fullbright · DISABLED").active)throw new IllegalStateException("Disabled state/search composition");
                    press(workspace,"Sort: Liste");press(workspace,"Sort: Name");press(workspace,"Sort: ★ zuerst");press(workspace,"Alle Module");search.setValue("");
                    var bindings=nova.bindingFeatures();for(String id:IDS)if(bindings.bound(id))throw new IllegalStateException("Module hotkey must default unbound");
                    var key=bindings.mapping("fullbright");var saved=KeyMappingHelper.getBoundKeyOf(key);
                    try{
                        key.setKey(KeyMappingHelper.getBoundKeyOf(nova.workspaceBinding()));KeyMapping.resetMapping();
                        if(!bindings.conflict("fullbright"))throw new IllegalStateException("Vanilla workspace key conflict not detected");
                        KeyMapping.click(KeyMappingHelper.getBoundKeyOf(key));bindings.tick();
                        if(key.consumeClick() || modules.state("fullbright")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("No-world press must drain, never toggle");
                    }finally{while(nova.workspaceBinding().consumeClick()){}key.setKey(saved);KeyMapping.resetMapping();bindings.worldChanged();}
                    press(workspace,"Modul-Tasten");screen=client.gui.screen();
                    if(!(screen instanceof ModuleBindingsScreen) || !button(screen,"Vanilla-Steuerung").active)throw new IllegalStateException("Bindings navigation missing");testBindingTools(client);phase++;
                }else if(phase==38){
                    stage="captured-profile-load-review";
                    var profiles=nova.profileFeatures();profiles.save("ci-native-load-review",false);
                    try{
                        screen=new ProfileLoadScreen(workspace,profiles,profiles.prepareLoad("ci-native-load-review"));client.gui.setScreen(screen);
                        if(!button(screen,"Erfasstes Profil laden").active)throw new IllegalStateException("Valid no-world local review should be available");
                        modules.enable("fullbright");screen.tick();if(button(screen,"Erfasstes Profil laden").active)throw new IllegalStateException("Busy review enabled");modules.disable("fullbright");
                        // Reopen after lifecycle change; resize/remove invalidates the old review.
                        screen=new ProfileLoadScreen(workspace,profiles,profiles.prepareLoad("ci-native-load-review"));client.gui.setScreen(screen);
                    }finally{profiles.delete("ci-native-load-review");}
                    System.out.println("UNKNOWN_NOVA_WORKSPACE_TOOLS_SCREEN_PASS: native status/search composition, stable sort controls, all module keys default unbound, Vanilla conflict/draining checks and frozen profile load review; synthetic callbacks not physical input/focus proof");phase++;
                }else if(phase==39){
                    testGameplayOptions(client);stage="defaults-review-no-world-and-bounds";
                    var definition=modules.definitions().stream().filter(d->d.id().equals("fullbright")).findFirst().orElseThrow();
                    var settings=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(settings);press(settings,"Standards prüfen");screen=client.gui.screen();
                    if(!(screen instanceof ValueReviewScreen) || !button(screen,"Standards übernehmen").active || modules.state("fullbright")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Defaults review unavailable or activated module");phase++;
                }else if(phase==40){
                    stage="saved-profile-comparison-entry";
                    var profiles=nova.profileFeatures();profiles.save("ci-native-compare-left",false);profiles.save("ci-native-compare-right",false);
                    var profileScreen=new ProfileScreen(workspace,profiles);client.gui.setScreen(profileScreen);press(profileScreen,"Vergleichen");screen=client.gui.screen();
                    if(!(screen instanceof ProfileCompareScreen))throw new IllegalStateException("Comparison entry not reachable");
                    var fields=screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();fields.get(0).setValue("ci-native-compare-left");fields.get(1).setValue("ci-native-compare-right");phase++;
                }else if(phase==41){
                    stage="saved-profile-comparison-wrapped-review";
                    byte[] before=nova.profileFeatures().snapshot();press(screen,"Vergleich erfassen");screen=client.gui.screen();
                    if(!(screen instanceof ValueReviewScreen) || screen.children().stream().filter(Button.class::isInstance).count()!=3 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Comparison applied or exposes confirm button");
                    nova.profileFeatures().delete("ci-native-compare-left");nova.profileFeatures().delete("ci-native-compare-right");phase++;
                }else if(phase==42){
                    stage="captured-profile-file-review-no-world";
                    var profiles=nova.profileFeatures();screen=ValueReviewScreen.file(workspace,profiles,profiles.prepareSave("ci-native-file-review"));client.gui.setScreen(screen);
                    if(!button(screen,"Speichern bestätigen").active || profiles.list().contains("ci-native-file-review"))throw new IllegalStateException("Save preview wrote before confirmation");
                    System.out.println("UNKNOWN_NOVA_VALUE_TOOLS_SCREEN_PASS: shared wrapped/paginated defaults and file reviews, native settings/profile navigation and read-only two-snapshot comparison; no automatic mutation, physical input/focus not proven");phase++;
                }else if(phase==43){
                    testProgressAppearance(client);stage="progress-appearance-native-controls-extraction";
                    screen=new ProgressScreen.Appearance(workspace,timers);client.gui.setScreen(screen);phase++;
                }else if(phase==44){
                    screen=testWaypointToolsNoWorld(client);phase++;
                }else if(phase==45){
                    screen=testSettingsBrowser(client);phase++;
                }else if(phase==46){
                    screen=testSoundHistoryTools(client);phase++;
                }else if(phase==47){
                    press(screen,"Details");screen=client.gui.screen();if(!(screen instanceof ValueReviewScreen))throw new IllegalStateException("Sound details must use full shared frozen review");phase++;
                }else if(phase==48){
                    screen=testRespawnHistoryTools(client);phase++;
                }else if(phase==49){
                    press(screen,"Details");screen=client.gui.screen();if(!(screen instanceof ValueReviewScreen details) || !details.capturedLines().contains("Position: nicht verfügbar (nicht 0 / 0 / 0)"))throw new IllegalStateException("Frozen full missing-position attempt details");
                    var frozen=details.capturedLines();nativeRespawns.clear();if(!details.capturedLines().equals(frozen))throw new IllegalStateException("Attempt details must survive history clearing unchanged");phase++;
                }else if(phase>=50 && phase<=55){
                    if(phase==50)testUtilityModulesNoWorld(client);String id=UtilityHudModules.IDS.get(phase-50);
                    screen=new ModuleSettingsScreen(workspace,modules,modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow());client.gui.setScreen(screen);phase++;
                }else if(phase==56){
                    workflowPreview=new HudLayoutScreen(workspace,modules);screen=new HudLayoutToolsScreen(workflowPreview);client.gui.setScreen(screen);phase++;
                }else if(phase==57){
                    press(screen,"Karte suchen");screen=client.gui.screen();if(!(screen instanceof HudCardPickerScreen))throw new IllegalStateException("Card picker extraction");phase++;
                }else if(phase==58){
                    screen=ValueReviewScreen.hudPosition(workflowPreview,modules,workflowPreview.tools(),workflowPreview.tools().reset("world-info"));client.gui.setScreen(screen);phase++;
                }else if(phase>=59 && phase<=64){
                    if(phase==59)testAdventureModulesNoWorld(client);String id=AdventureHudModules.IDS.get(phase-59);
                    screen=new ModuleSettingsScreen(workspace,modules,modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow());client.gui.setScreen(screen);phase++;
                }else if(phase>=65 && phase<=70){
                    if(phase==65)testFieldModulesNoWorld(client);String id=FieldHudModules.IDS.get(phase-65);
                    screen=new ModuleSettingsScreen(workspace,modules,modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow());client.gui.setScreen(screen);phase++;
                }else if(phase>=71 && phase<=76){
                    String id=FieldHudModules.IDS.get(phase-71);byte[] initial=nova.profileFeatures().snapshot();
                    var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();var settings=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(settings);settings.resize(320,240);press(settings,"Sitzungsdaten ansehen");screen=client.gui.screen();
                    if(!(screen instanceof ValueReviewScreen review))throw new IllegalStateException("Field session details not shared review");
                    var captured=review.capturedLines();nova.fieldHudFeatures().sessions().clear(id);review.resize(320,240);
                    if(!captured.equals(review.capturedLines()) || review.children().stream().filter(Button.class::isInstance).count()!=3 || !java.util.Arrays.equals(initial,nova.profileFeatures().snapshot()) || modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Read-only frozen field session screen mutated or activated");
                    if(phase==76)System.out.println("UNKNOWN_NOVA_FIELD_SESSIONS_SCREEN_PASS: six actual settings-to-frozen-paginated session reviews,320x240 controls/no action/export, no-world zero samples, default-off six flags restored through native controls; each extracted30 frames separately, not physical input proof");phase++;
                }else if(phase>=77 && phase<=82){
                    String id=AdventureHudModules.IDS.get(phase-77);byte[] before=nova.profileFeatures().snapshot();
                    var settings=new ModuleSettingsScreen(workspace,modules,modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow());client.gui.setScreen(settings);settings.resize(320,240);press(settings,"Abenteuerwerkzeuge");screen=client.gui.screen();screen.resize(320,240);
                    if(!(screen instanceof AdventureToolsScreen) || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()) || modules.state(id)!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Adventure tools activated or changed profile");
                    if(id.equals("movement-odometer") && (button(screen,"Kontrollpunkt prüfen").active || button(screen,"Kontrollpunkte leeren …").active))throw new IllegalStateException("No-world checkpoint action enabled");phase++;
                }else if(phase>=83 && phase<=88){
                    String id=AdventureHudModules.IDS.get(phase-83);byte[] before=nova.profileFeatures().snapshot();
                    screen=new AdventureToolsScreen(workspace,modules,nova.adventureHudFeatures(),id);client.gui.setScreen(screen);press(screen,"Erfasste Details");screen=client.gui.screen();
                    if(!(screen instanceof ValueReviewScreen review))throw new IllegalStateException("Adventure details not frozen review");var captured=review.capturedLines();review.resize(320,240);
                    if(!captured.equals(review.capturedLines()) || review.children().stream().filter(Button.class::isInstance).count()!=3 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Adventure details are not read-only");
                    if(phase==88)System.out.println("UNKNOWN_NOVA_ADVENTURE_TOOLS_SCREEN_PASS: six actual settings-to-tool hubs and six frozen detail reviews,320x240 no-world inactive checkpoint controls, thirteen typed options restore defaults, explicit31-field upgrade and bounded fabricated editor samples; no activation/export/physical-input proof");phase++;
                }else if(phase>=89 && phase<=94){
                    if(phase==89)testWaypointGeometryNoWorld(client);var kind=dev.unknownnova.core.features.combined.WaypointGeometry.Kind.values()[phase-89];
                    screen=new WaypointGeometryScreen(workspace,nova.waypointFeatures(),geometrySource,kind);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase==95){
                    var parent=new WaypointGeometryScreen(workspace,nova.waypointFeatures(),geometrySource);client.gui.setScreen(parent);screen=new WaypointReferenceScreen(parent);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase>=96 && phase<=101){
                    var kind=dev.unknownnova.core.features.combined.WaypointGeometry.Kind.values()[phase-96];byte[] before=nova.profileFeatures().snapshot();
                    var plan=dev.unknownnova.core.features.combined.WaypointGeometry.prepare(nova.waypointFeatures().book(),kind,geometrySource.id(),geometryReference.id(),"Native "+kind.name(),270,16,16,new dev.unknownnova.core.features.combined.WaypointBook.Origin("minecraft:overworld",0,70,0));
                    screen=ValueReviewScreen.waypointGeometry(workspace,nova.waypointFeatures(),null,plan);client.gui.setScreen(screen);screen.resize(320,240);
                    if(kind.creating() && button(screen,"Geometriepunkt anhängen").active)throw new IllegalStateException("No-world geometry append enabled");
                    if(!kind.creating() && screen.children().stream().filter(Button.class::isInstance).count()!=3)throw new IllegalStateException("Read-only geometry exposes action");
                    if(nova.waypointFeatures().book().points().size()!=2 || !java.util.Arrays.equals(before,nova.profileFeatures().snapshot()))throw new IllegalStateException("Geometry result mutated book/profile");
                    if(phase==101)System.out.println("UNKNOWN_NOVA_WAYPOINT_GEOMETRY_SCREEN_PASS: six actual mode forms, frozen bounded reference picker, six wrapped result screens,320x240 field reachability and resized stale-mode rejection; synthetic arithmetic sources only, no-world append disabled, read-only results no action/export; each extracted30 frames, not physical input proof");phase++;
                }else if(phase==102){
                    screen=testWaypointSetsNoWorld(client);phase++;
                }else if(phase>=103 && phase<=108){
                    var kind=dev.unknownnova.core.features.combined.WaypointSetAnalysis.Kind.values()[phase-103];var book=nova.waypointFeatures().book();long revision=book.revision();byte[] profile=nova.profileFeatures().snapshot();
                    var snapshot=new dev.unknownnova.core.features.combined.WaypointSetAnalysis.Snapshot(book.points(),geometrySource.dimension());
                    screen=ValueReviewScreen.waypointSet(workspace,snapshot,kind);client.gui.setScreen(screen);var captured=((ValueReviewScreen)screen).capturedLines();screen.resize(320,240);
                    if(!captured.equals(((ValueReviewScreen)screen).capturedLines()) || screen.children().stream().filter(Button.class::isInstance).count()!=3 || revision!=book.revision() || !java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()))throw new IllegalStateException("Set analysis review changed inputs or exposed action");
                    if(phase==108)System.out.println("UNKNOWN_NOVA_WAYPOINT_SET_SCREEN_PASS: six frozen set reviews and bounded320x240 hub, no-world direct-callback rejection, resize stale Back and nonoverlap, three read-only navigation controls and unchanged book/profile; synthetic inputs/software extraction, not physical input approval");phase++;
                }else if(phase>=109 && phase<=114){
                    if(phase==109)testUtilityToolsNoWorld(client);String id=UtilityHudModules.IDS.get(phase-109);
                    screen=new UtilityToolsScreen(workspace,modules,nova.utilityHudFeatures(),id);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase>=115 && phase<=120){
                    String id=UtilityHudModules.IDS.get(phase-115);byte[] profile=nova.profileFeatures().snapshot();
                    screen=ValueReviewScreen.utilityDetails(workspace,nova.utilityHudFeatures().toolLines(id));client.gui.setScreen(screen);var captured=((ValueReviewScreen)screen).capturedLines();screen.resize(320,240);
                    if(!captured.equals(((ValueReviewScreen)screen).capturedLines()) || screen.children().stream().filter(Button.class::isInstance).count()!=3 || !java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()))throw new IllegalStateException("Utility frozen review mutated state");phase++;
                }else if(phase==121){
                    var tools=nova.utilityHudFeatures();screen=ValueReviewScreen.utilityLap(workspace,modules,tools,tools.laps().prepare(false));client.gui.setScreen(screen);screen.resize(320,240);
                    if(button(screen,"Runde speichern").active || !tools.laps().entries().isEmpty())throw new IllegalStateException("No-world lap review action enabled");
                    System.out.println("UNKNOWN_NOVA_UTILITY_TOOLS_SCREEN_PASS: six actual settings-to-hub entries, six frozen numeric details, separate no-world-disabled lap review,320x240 nonoverlap and resized/stale direct callbacks, unchanged profile/module defaults; software extraction and synthetic handlers, not physical input proof");phase++;
                }else if(phase>=122 && phase<=127){
                    if(phase==122)testItemModulesNoWorld(client);String id=ItemHudModules.IDS.get(phase-122);var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase>=128 && phase<=133){
                    if(phase==128)testSurvivalModulesNoWorld(client);String id=SurvivalHudModules.IDS.get(phase-128);var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase==134){
                    testFreecamNoWorld(client);var definition=modules.definitions().stream().filter(d->d.id().equals("freecam")).findFirst().orElseThrow();screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase==135||phase==136){
                    if(phase==135)testAimFlyNoWorld(client);String id=phase==135?"aim-assist":"fly";var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else if(phase==137||phase==138){
                    if(phase==137){testAutoToolNoWorld(client);testSprintNoWorld(client);testAmbienceNoWorld(client);testEntityEspNoWorld(client);testComfortOverlaysNoWorld(client);testComfortEffectsNoWorld(client);testPrivacyDetailsNoWorld(client);testZoomRespawnNoWorld(client);testExpandedParityNoWorld(client);testCombatNoWorld(client);}String id=phase==137?"anchor-macro":"triggerbot";var definition=modules.definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();screen=new ModuleSettingsScreen(workspace,modules,definition);client.gui.setScreen(screen);screen.resize(320,240);phase++;
                }else{
                    if(soundHistoryLifetime!=null){nova.soundFeatures().clearHistory();setSetting("sound-detector","lifetime-seconds",soundHistoryLifetime);soundHistoryLifetime=null;}
                    nova.waypointFeatures().book().clear();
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
                    int surfaces=VisualModules.Surface.values().length;
                    if(calls[0]!=surfaces)throw new IllegalStateException("Disabled privacy delegation");
                    modules.enable("hud-privacy");
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=surfaces)throw new IllegalStateException("Enabled privacy suppression");
                    setSetting("hud-privacy","sidebar",false);modules.tick();
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=surfaces+1)throw new IllegalStateException("Selective privacy setting delegation");
                    nova.visualFeatures().worldChanged(); // Simulated cleanup, NOT an actual world change.
                    layers.forEach(layer->layer.extractRenderState(null,null));
                    if(calls[0]!=2*surfaces+1 || modules.state("hud-privacy")!=ModuleRegistry.State.DISABLED)throw new IllegalStateException("Privacy cleanup delegation");
                    stage="inventory-no-world-and-empty-stack-guards";
                    if(nova.inventoryFeatures().attempts()!=0)throw new IllegalStateException("Inventory click without a world");
                    // 26.2/26.3 item default components are bound by a world connection.
                    // Constructing ordinary STONE stacks here is NOT a valid no-world fixture.
                    // Do not fake registry binding: nonempty count/component tests need a world.
                    if(InventoryModules.compatible(net.minecraft.world.item.ItemStack.EMPTY,net.minecraft.world.item.ItemStack.EMPTY))throw new IllegalStateException("Empty component guard");
                    if(!InventoryModules.sameStack(net.minecraft.world.item.ItemStack.EMPTY,net.minecraft.world.item.ItemStack.EMPTY))throw new IllegalStateException("Empty stack guard");
                    if(nova.observationFeatures().result()!=null || nova.observationFeatures().collecting() || !nova.observationFeatures().watch().members().isEmpty())throw new IllegalStateException("No-world observation retained state");
                    if(!nova.telemetryFeatures().statusLines().isEmpty() || !nova.telemetryFeatures().tntSamples().isEmpty() || !nova.telemetryFeatures().breakLines().isEmpty() || NovaRendering.outline(null))throw new IllegalStateException("No-world telemetry/outline state leaked");
                    if(NovaRendering.suppressHurt() || NovaRendering.suppressBob())throw new IllegalStateException("No-world camera override leaked");
                    System.out.println("UNKNOWN_NOVA_COMFORT_SCREEN_PASS: camera settings, fifty-four entries, no-world/default-off render guards; not physical motion accessibility approval");
                    System.out.println("UNKNOWN_NOVA_RAVEN_SCREEN_PASS: fifty-four canonical entries, combined entity ESP and three telemetry settings screens, default-off and no-world guards; own code, not a Raven framework port or physical/pixel approval");
                    System.out.println("UNKNOWN_NOVA_OBSERVATION_SCREEN_PASS: fifty-four canonical searches; both passive module settings and shared empty observation screens; no-world reads suppressed; synthetic UI, not physical input acceptance");
                    done=true;
                    System.out.println("UNKNOWN_NOVA_FOUNDATION_SMOKE_PASS: actual fifty-four-feature bootstrap, synthetic minus KeyMapping open, all canonical searches, one hundred forty themed screens each 30 frames and no-world enable/disable, required lightmap hook load, visual gamma bridge and HUD wrapper delegation, no-world inventory action suppression and empty-stack guards only; NOT physical input/world/gameplay/render acceptance");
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
