package net.spectre.client.module.impl.misc;

import imgui.ImDrawList;
import imgui.ImGui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.phys.AABB;
import net.spectre.client.chat.ModuleChat;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.PacketAppliedEvent;
import net.spectre.client.event.impl.Render3DEvent;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.SpectreDraw;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.ModuleRegistry;
import net.spectre.client.module.impl.misc.sound.*;

/** Donut incident/rules/runtime integration using Spectre's lifecycle, settings and HUD surfaces. */
@Environment(EnvType.CLIENT)
public final class SoundDetectorModule extends ClientModule {
    private static SoundDetectorModule instance;
    private final SoundDetectorSettings settings=new SoundDetectorSettings();
    private final SoundControls controls;
    private final SoundMonitor monitor;
    private final SoundPolicyEditor editor;

    public SoundDetectorModule() {
        super("sound-detector","Sound Detector","Groups received activity evidence; unknown actors remain unknown. No extra server requests.",ModuleCategory.MISC);
        instance=this;
        settings.hideNames=true;settings.hideCoordinates=true;
        settings.topColor=0x251A35;settings.bottomColor=0x15101F;settings.borderColor=0x73539C;
        controls=new SoundControls(settings,(id,setting)->addSetting(id,setting));
        monitor=new SoundMonitor(settings,this::externalNamePrivacy,this::profileLoaded);
        editor=new SoundPolicyEditor(settings,controls,monitor::policyChanged,this::message,this::playerZone);
        controls.action("mute-minute","Mute For One Minute","Evidence",()->monitor.mute(60));
        controls.action("clear","Clear Incidents","Evidence",monitor::policyChanged);
        controls.action("clear-history","Clear History Only","Evidence",monitor::clearHistory);
        controls.action("acknowledge","Acknowledge Newest Alert","Evidence",monitor::acknowledge);
        controls.action("mute-source","Mute Newest Source For One Minute","Evidence",()->monitor.history().stream().findFirst().ifPresent(i->monitor.muteSource(i.id(),60)));
        controls.action("copy-history","Copy Redacted History JSON","Evidence",()->{Minecraft.getInstance().keyboardHandler.setClipboard(SoundPolicy.history(monitor.history(),monitor.hiddenNames(),settings.hideCoordinates,monitor.droppedObservations()));message("Redacted history copied.");});
        controls.action("export-history","Export Redacted History File","Evidence",()->{try{message("History exported to "+monitor.exportHistory().getFileName());}catch(java.io.IOException e){message("Could not export history.");}});
        controls.action("export-catalog","Export Registered Block Sound Coverage","Evidence",()->{try{monitor.exportCatalog();message("Block sound coverage exported.");}catch(java.io.IOException e){message("Could not export coverage.");}});
        controls.action("save-profile","Save Current Server Profile","Profiles",()->editor.mutate(()->{controls.push();String key=monitor.serverKey();if(settings.profiles.size()>=32&&!settings.profiles.containsKey(key))throw new IllegalArgumentException("32 profile limit reached.");monitor.saveProfile();}));
        controls.action("load-profile","Load Current Server Profile","Profiles",()->editor.mutate(()->{if(!monitor.loadProfile())throw new IllegalArgumentException("No profile saved for this server.");}));
        controls.action("delete-profile","Delete Current Server Profile","Profiles",()->editor.mutate(()->settings.profiles.remove(monitor.serverKey())));
        controls.action("copy-policy","Copy Private Policy JSON","Profiles",()->{Minecraft.getInstance().keyboardHandler.setClipboard(SoundPolicy.snapshot(settings).toString());message("Private policy copied (may contain UUIDs, server names and coordinates).");});
        controls.action("paste-policy","Replace Policy From Clipboard JSON","Profiles",()->editor.mutate(()->SoundPolicy.restore(settings,Minecraft.getInstance().keyboardHandler.getClipboard())));
    }
    public static SoundDetectorModule get(){return instance;}
    public static boolean enabled(){return instance!=null&&instance.isEnabled();}
    public SoundDetectorSettings detectorSettings(){return settings;}
    public static void observe(SoundObservation observation){SoundMonitor.observe(observation);}
    private void profileLoaded(){controls.pull();editor.touch();}
    private void message(String text){ModuleChat.send(this,text);}
    private boolean externalNamePrivacy(){var names=ModuleRegistry.get(NameProtectModule.class);return names!=null&&names.isEnabled()||net.spectre.client.gui.DonutNamePrivacy.enabled();}
    private SoundDetectorSettings.Zone playerZone(){var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return null;var zone=new SoundDetectorSettings.Zone();zone.x=mc.player.getX();zone.y=mc.player.getY();zone.z=mc.player.getZ();zone.dimension=mc.level.dimension().identifier().toString();return zone;}
    @Override protected void onEnable(){controls.push();settings.enabled=true;SoundCatalog.rebuild();monitor.disconnect();on(PacketAppliedEvent.TYPE,Stage.PRE,this::packet);on(TickEvent.TYPE,Stage.POST,this::tick);on(Render3DEvent.TYPE,this::markers);}
    @Override protected void onDisable(){settings.enabled=false;monitor.disconnect();}
    private void tick(TickEvent event){controls.flush();settings.enabled=isEnabled();monitor.tick(Minecraft.getInstance());}
    private void packet(PacketAppliedEvent event){
        if(event.packet instanceof ClientboundSoundPacket p)SoundCapture.sound(p);
        else if(event.packet instanceof ClientboundSoundEntityPacket p)SoundCapture.sound(p);
        else if(event.packet instanceof ClientboundBlockEventPacket p)SoundCapture.block(p);
        else if(event.packet instanceof ClientboundLevelEventPacket p)SoundCapture.level(p);
        else if(event.packet instanceof ClientboundBlockDestructionPacket p)SoundCapture.mining(p);
        else if(event.packet instanceof ClientboundEntityEventPacket p)SoundCapture.entityEvent(p);
        else if(event.packet instanceof ClientboundDamageEventPacket p)SoundCapture.damage(p);
        else if(event.packet instanceof ClientboundExplodePacket p)SoundCapture.explosion(p);
        else if(event.packet instanceof ClientboundStopSoundPacket p)SoundCapture.stop(p);
        else if(event.packet instanceof ClientboundForgetLevelChunkPacket p)SoundCapture.forgetChunk(p.pos().x(),p.pos().z());
        else if(event.packet instanceof ClientboundLevelChunkWithLightPacket p)SoundCapture.forgetChunk(p.getX(),p.getZ());
    }
    public static boolean hasAlerts(){return enabled()&&!instance.monitor.alerts().isEmpty();}
    public static void renderAlerts(){if(hasAlerts())instance.renderCards(ImGui.getForegroundDrawList(),ImGui.getIO().getDisplaySizeX(),ImGui.getIO().getDisplaySizeY());}
    private void renderCards(ImDrawList dl,float screenW,float screenH){
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        var alerts=monitor.alerts();float scale=(float)settings.scale,pad=settings.padding*scale;
        float w=Math.min(screenW,(float)settings.width*scale),h=(settings.compact?44:60)*scale;
        float x=Math.max(0,(screenW-w)*(float)settings.x),y=Math.max(0,(screenH-Math.min(screenH,alerts.size()*(h+6*scale)))*(float)settings.y);
        long now=System.nanoTime();
        for(var incident:alerts){
            float alpha=(float)settings.opacity;
            if(settings.animation){long age=now-monitor.shownAt(incident.id()),left=monitor.expiresAt(incident.id())-now;if(settings.fadeInMillis>0)alpha*=Math.clamp(age/(settings.fadeInMillis*1e6f),0,1);if(settings.fadeOutMillis>0)alpha*=Math.clamp(left/(settings.fadeOutMillis*1e6f),0,1);}
            float top=y-(settings.animation?(1-alpha)*settings.slidePixels*scale:0),r=settings.radius*scale;
            if(settings.shadow)dl.addRectFilled(x+3,top+3,x+w+3,top+h+3,SpectreDraw.col(0xff000000,alpha*.4f),r);
            if(!settings.material.equals("Minimal")){int a=SpectreDraw.col(0xff000000|settings.topColor,alpha),b=SpectreDraw.col(0xff000000|settings.bottomColor,alpha);if(settings.material.equals("Glass"))dl.addRectFilledMultiColor(x,top,x+w,top+h,a,a,b,b);else dl.addRectFilled(x,top,x+w,top+h,b,r);}
            int border=incident.priority()==SoundIncident.Priority.CRITICAL?settings.criticalColor:incident.priority()==SoundIncident.Priority.WARNING?settings.warningColor:settings.borderColor;
            if(settings.borderThickness>0)dl.addRect(x,top,x+w,top+h,SpectreDraw.col(0xff000000|border,alpha*(float)settings.borderOpacity),r,0,settings.borderThickness*scale);
            var lines=SoundPresentation.lines(settings,incident,monitor.hiddenNames(),mc.player.getX(),mc.player.getY(),mc.player.getZ(),now);
            dl.pushClipRect(x,top,x+w,top+h,true);
            try{int font=Math.max(1,Math.round(ImGui.getFont().getFontSize()*(float)settings.fontScale*scale));int color=SpectreDraw.col(0xff000000|settings.textColor,alpha*(float)settings.textOpacity);dl.addText(ImGui.getFont(),font,x+pad,top+pad,color,lines[0]);dl.addText(ImGui.getFont(),font,x+pad,top+pad+font+4*scale,color,lines[1]);}finally{dl.popClipRect();}
            y+=h+6*scale;if(y>=screenH)break;
        }
    }
    private void markers(Render3DEvent event){
        var mc=Minecraft.getInstance();if(mc.level==null||!monitor.visible(mc)||settings.hideCoordinates)return;
        for(var incident:monitor.markers()){
            if(!mc.level.hasChunkAt(net.minecraft.core.BlockPos.containing(incident.x(),incident.y(),incident.z())))continue;
            int color=incident.priority()==SoundIncident.Priority.CRITICAL?settings.criticalColor:settings.warningColor;
            Gizmos.cuboid(new AABB(incident.x()-.3,incident.y()-.3,incident.z()-.3,incident.x()+.3,incident.y()+.3,incident.z()+.3),GizmoStyle.strokeAndFill(0xff000000|color,1.5f,0x30000000|color));
        }
    }
}
