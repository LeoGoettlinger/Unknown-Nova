package dev.unknownnova.fabric;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;

/** Original drawing code, Donut-inspired dark-purple panels/cards. No donor assets or widgets. */
final class NovaTheme {
    static final int PANEL=0xf21f162b, CARD=0xff292032, EDGE=0xff4a315d, TEXT=0xffeee6f5, MUTED=0xffb6a8c4, ACCENT=0xffc844f4;
    private NovaTheme() {}
    static void rounded(GuiGraphicsExtractor g,int x,int y,int w,int h,int radius,int color) {
        if (w<=0||h<=0) return;
        int r=Math.max(0,Math.min(radius,Math.min(w,h)/2));
        g.fill(x,y+r,x+w,y+h-r,color);
        for(int line=0;line<r;line++) {
            int inset=(int)Math.ceil(r-Math.sqrt(r*r-(r-line-.5)*(r-line-.5)));
            g.fill(x+inset,y+line,x+w-inset,y+line+1,color);
            g.fill(x+inset,y+h-line-1,x+w-inset,y+h-line,color);
        }
    }
    static void frame(GuiGraphicsExtractor g,int width,int height,int sidebar) {
        g.fill(0,0,width,height,0x88080a0f);
        rounded(g,5,5,width-10,height-10,8,0xff0f1016);
        rounded(g,8,8,sidebar-12,height-16,7,EDGE);
        rounded(g,9,9,sidebar-14,height-18,6,PANEL);
        rounded(g,sidebar+6,46,width-sidebar-14,height-82,7,0xee21172e);
    }
    static void prepare(List<? extends GuiEventListener> children) {
        for(var child:children) if(child instanceof Button button) button.setAlpha(0);
    }
    /** Native hit testing, focus, keyboard activation and narration remain owned by Button. */
    static void buttons(GuiGraphicsExtractor g, Font font, List<? extends GuiEventListener> children) {
        for(var child:children) if(child instanceof Button b && b.visible) {
            int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight();
            boolean focused=b.isHoveredOrFocused();
            rounded(g,x,y,w,h,5,focused?ACCENT:EDGE);
            rounded(g,x+1,y+1,w-2,h-2,4,b.active?(focused?0xff443052:CARD):0xff1c1a22);
            String label=font.plainSubstrByWidth(b.getMessage().getString(),Math.max(1,w-10));
            g.text(font,label,x+5,y+(h-8)/2,b.active?TEXT:MUTED);
        }
    }
}
