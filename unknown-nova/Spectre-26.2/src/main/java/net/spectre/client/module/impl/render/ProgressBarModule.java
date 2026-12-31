package net.spectre.client.module.impl.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import imgui.ImDrawList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.spectre.client.event.Stage;
import net.spectre.client.event.impl.TickEvent;
import net.spectre.client.gui.SpectreDraw;
import net.spectre.client.module.ClientModule;
import net.spectre.client.module.HudOverlayProvider;
import net.spectre.client.module.ModuleCategory;
import net.spectre.client.module.setting.*;
import net.spectre.client.module.impl.render.progress.*;

/** Donut's independent monotonic countdowns, exposed in the existing Spectre settings/HUD. */
@Environment(EnvType.CLIENT)
public final class ProgressBarModule extends ClientModule implements HudOverlayProvider {
    private static final String[] DIMENSIONS={"Overworld", "Nether", "End"};
    private final ProgressBarSettings state=new ProgressBarSettings();
    private final NumberSetting stages=addSetting("stages",new NumberSetting("Completed Stages",0,0,3).step(1));
    private final NumberSetting bases=addSetting("bases",new NumberSetting("Bases Found",0,0,999999).step(1));
    private final NumberSetting x=addSetting("x",new NumberSetting("Horizontal Position",.5f,0,1));
    private final NumberSetting y=addSetting("y",new NumberSetting("Vertical Position",.12f,0,1));
    private final NumberSetting scale=addSetting("scale",new NumberSetting("Scale",1,.5f,2));
    private final NumberSetting[] durations=new NumberSetting[3];
    private boolean inWorld;
    private long checkpoint;
    private Setting timerCheckpoints;
    private final boolean[] wasRunning = new boolean[3];

    public ProgressBarModule() {
        super("progress-bar","Progress Bar","Three dimension stages, independent countdowns and a manual bases counter.",ModuleCategory.RENDER);
        for (int i=0;i<3;i++) {
            final int index=i;
            durations[i]=addSetting("duration-"+i,new NumberSetting(DIMENSIONS[i]+" Seconds",3600,1,359999).step(1));
            durations[i].onChange(() -> ProgressTimers.setDurationSeconds(state,index,durations[index].getInt()));
            addSetting("start-"+i,new ActionSetting("Start "+DIMENSIONS[i],() -> { syncDuration(index); ProgressTimers.start(state,index); changed(); }));
            addSetting("pause-"+i,new ActionSetting("Pause "+DIMENSIONS[i],() -> { ProgressTimers.pause(state,index); changed(); }));
            addSetting("reset-"+i,new ActionSetting("Reset "+DIMENSIONS[i],() -> { ProgressTimers.reset(state,index); changed(); }));
        }
        addSetting("base-found",new ActionSetting("Add Base Found",() -> bases.set(Math.min(999999,bases.getInt()+1))));
        addSetting("next-stage",new ActionSetting("Complete Next Stage",() -> stages.set(Math.min(3,stages.getInt()+1))));
        // Snapshot on the normal config save path; no per-tick filesystem writes or persisted wall clocks.
        timerCheckpoints=addSetting("remaining-millis",new Setting("Timer Checkpoints") {
            @Override public JsonElement serialize() {
                JsonArray result=new JsonArray();
                for(int i=0;i<3;i++) result.add(ProgressTimers.remainingMillis(state,i));
                return result;
            }
            @Override protected void deserializeValue(JsonElement element) {
                ProgressTimers.captureAndPause(state);
                if(element==null || !element.isJsonArray()) return;
                JsonArray values=element.getAsJsonArray();
                for(int i=0;i<Math.min(3,values.size());i++) {
                    syncDuration(i);
                    try { state.timers[i].remainingMillis=Math.clamp(values.get(i).getAsLong(),0,state.timers[i].durationSeconds*1000L); }
                    catch(RuntimeException ignored) { /* Keep this timer's valid default. */ }
                }
            }
        }).visibleWhen(() -> false);
    }
    private void changed() { if(timerCheckpoints!=null) timerCheckpoints.notifyChanged(); }
    private void syncDuration(int index) {
        if(state.timers[index].durationSeconds!=durations[index].getInt())
            ProgressTimers.setDurationSeconds(state,index,durations[index].getInt());
    }
    @Override protected void onEnable() {
        for(int i=0;i<3;i++) syncDuration(i);
        inWorld=Minecraft.getInstance().level!=null;
        on(TickEvent.TYPE,Stage.POST,event -> {
            boolean current=Minecraft.getInstance().level!=null;
            if(inWorld && !current) ProgressTimers.captureAndPause(state);
            inWorld=current;
            ProgressTimers.tick(state);
            for(int i=0;i<3;i++) {
                boolean running=ProgressTimers.isRunning(state,i);
                if(wasRunning[i]!=running) { wasRunning[i]=running; changed(); }
            }
            if(System.nanoTime()-checkpoint>30_000_000_000L) {
                checkpoint=System.nanoTime();
                for(int i=0;i<3;i++) if(ProgressTimers.isRunning(state,i)) { changed(); break; }
            }
        });
    }
    @Override protected void onDisable() { ProgressTimers.captureAndPause(state); }
    @Override public boolean isHudOverlayEnabled() { return isEnabled(); }
    @Override public void renderHudOverlay(ImDrawList dl,float screenW,float screenH) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.gui.hud.isHidden()) return;
        float s=scale.get(),w=Math.min(390*s,screenW),h=Math.min(76*s,screenH);
        float left=(screenW-w)*x.get(),top=(screenH-h)*y.get();
        dl.addRectFilled(left,top,left+w,top+h,SpectreDraw.col(0xff1b1429,.94f),8*s);
        for(int i=0;i<3;i++) {
            float a=left+i*w/3;
            String label=DIMENSIONS[i]+(i<stages.getInt()?"  done":"");
            dl.addRectFilled(a+6*s,top+5*s,a+w/3-6*s,top+8*s,SpectreDraw.col(i<stages.getInt()?0xffa478f2:0xff463459,1),2*s);
            dl.addText(a+8*s,top+15*s,SpectreDraw.col(0xfff2eafa,1),label);
            dl.addText(a+8*s,top+33*s,SpectreDraw.col(0xffc4a9ef,1),ProgressTimers.formattedTime(state,i));
        }
        dl.addText(left+8*s,top+56*s,SpectreDraw.col(0xffc4b5d6,1),"Bases found: "+bases.getInt());
    }
}
