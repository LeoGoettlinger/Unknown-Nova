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
    static int frames(){return frames;}
    static void register(ProgressTimerModule module) {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("unknown-nova", "progress-timers"), (graphics, delta) -> {
            var client = Minecraft.getInstance();
            if (!module.active() || client.level == null || client.player == null) return;
            frames++;
            draw(graphics,module,module.milestones().layout(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight()));
        });
    }
    static void draw(GuiGraphicsExtractor g,ProgressTimerModule module,ProgressMilestones.Bounds bounds){
        var client=Minecraft.getInstance();var progress=module.milestones();int x=bounds.x(),y=bounds.y();
        g.enableScissor(x,y,x+bounds.width(),y+bounds.height());
        try{
            NovaTheme.rounded(g,x,y,bounds.width(),bounds.height(),6,NovaTheme.PANEL);
            g.text(client.font,"UNKNOWN NOVA / PROGRESS",x+8,y+7,NovaTheme.TEXT);
            String[] labels={"Overworld","Nether","End"};
            for(int i=0;i<ProgressMilestones.STAGES;i++){
                int left=x+8+i*67;
                int color=progress.completed(i)?0xffb694ec:0xff393447;
                NovaTheme.rounded(g,left,y+23,62,19,4,color);
                g.text(client.font,labels[i],left+3,y+29,progress.completed(i)?0xff17131f:NovaTheme.MUTED);
            }
            for(int i=0;i<CountdownTimers.COUNT;i++){
                int top=y+48+i*19;
                g.text(client.font,"T"+(i+1)+"  "+module.timers().formatted(i),x+8,top,NovaTheme.TEXT);
                g.fill(x+111,top+2,x+207,top+7,0xff37394b);
                g.fill(x+111,top+2,x+111+(int)(96*module.timers().fraction(i)),top+7,0xffe879b9);
            }
            g.text(client.font,"Funde: "+progress.bases()+" (manuell)",x+8,y+109,NovaTheme.MUTED);
        }finally{g.disableScissor();}
    }
}
