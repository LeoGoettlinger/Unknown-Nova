package dev.unknownnova.fabric;

import dev.unknownnova.core.features.timers.CountdownTimers;
import dev.unknownnova.core.features.timers.ProgressMilestones;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Own Nova HUD, not the donor shader/artwork. Inherits vanilla F1 condition. */
final class TimerHud {
    private TimerHud() {}
    private static int frames;
    private static ProgressMilestones.Bounds lastBounds;
    static ProgressMilestones.Bounds lastBounds(){return lastBounds;}
    static int frames(){return frames;}
    static void register(ProgressTimerModule module) {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("unknown-nova", "progress-timers"), VisualModules.novaHud((graphics, delta) -> {
            var client = Minecraft.getInstance();
            if (!module.active() || client.level == null || client.player == null) return;
            frames++;
            lastBounds=module.milestones().layout(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());
            draw(graphics,module,lastBounds);
        }));
    }
    static void draw(GuiGraphicsExtractor g,ProgressTimerModule module,ProgressMilestones.Bounds bounds){
        String[] times=new String[CountdownTimers.COUNT];double[] fractions=new double[CountdownTimers.COUNT];
        for(int i=0;i<CountdownTimers.COUNT;i++){times[i]=module.timers().formatted(i);fractions[i]=module.timers().fraction(i);}
        draw(g,bounds,module.milestones().completed(),module.milestones().bases(),times,fractions,false);
    }
    /** Representative fixed data, never observes/starts live timers or manual counters. */
    static void drawSample(GuiGraphicsExtractor g,ProgressMilestones.Bounds bounds){
        draw(g,bounds,1,7,new String[]{"45:00","30:00","15:00"},new double[]{.75,.5,.25},true);
    }
    private static void draw(GuiGraphicsExtractor g,ProgressMilestones.Bounds bounds,int completed,int bases,String[] times,double[] fractions,boolean sample){
        var client=Minecraft.getInstance();int x=bounds.x(),y=bounds.y();
        g.enableScissor(x,y,x+bounds.width(),y+bounds.height());
        try{
            NovaTheme.rounded(g,x,y,bounds.width(),bounds.height(),6,NovaTheme.PANEL);
            g.text(client.font,sample?"NOVA / PROGRESS · MUSTER":"UNKNOWN NOVA / PROGRESS",x+8,y+7,NovaTheme.TEXT);
            String[] labels={"Overworld","Nether","End"};
            for(int i=0;i<ProgressMilestones.STAGES;i++){
                int left=x+8+i*67;
                int color=i<completed?0xffb694ec:0xff393447;
                NovaTheme.rounded(g,left,y+23,62,19,4,color);
                g.text(client.font,labels[i],left+3,y+29,i<completed?0xff17131f:NovaTheme.MUTED);
            }
            for(int i=0;i<CountdownTimers.COUNT;i++){
                int top=y+48+i*19;
                g.text(client.font,"T"+(i+1)+"  "+times[i],x+8,top,NovaTheme.TEXT);
                g.fill(x+111,top+2,x+207,top+7,0xff37394b);
                g.fill(x+111,top+2,x+111+(int)(96*fractions[i]),top+7,0xffe879b9);
            }
            g.text(client.font,"Funde: "+bases+" (manuell)",x+8,y+109,NovaTheme.MUTED);
        }finally{g.disableScissor();}
    }
}
