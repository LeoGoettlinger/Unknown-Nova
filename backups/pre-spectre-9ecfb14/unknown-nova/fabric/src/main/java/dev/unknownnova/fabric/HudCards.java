package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.HudRules;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Single card geometry and renderer for live telemetry/world-info AND representative editor samples. */
final class HudCards {
    private HudCards(){}
    static int width(Font font,List<String> lines,boolean worldInfo){
        if(!worldInfo)return 228;
        int width=0;for(String line:lines)width=Math.max(width,font.width(line));
        return Math.min(320,width+16);
    }
    static int height(List<String> lines){return lines.size()*12+16;}
    static void draw(GuiGraphicsExtractor g,Font font,HudRules.Panel b,List<String> lines,boolean worldInfo){
        g.enableScissor(b.x(),b.y(),b.x()+b.width(),b.y()+b.height());
        try{
            NovaTheme.rounded(g,b.x(),b.y(),b.width(),b.height(),worldInfo?5:6,NovaTheme.PANEL);
            for(int i=0;i<lines.size();i++)g.text(font,font.plainSubstrByWidth(lines.get(i),Math.max(1,b.width()-16)),b.x()+8,b.y()+8+i*12,worldInfo || i==0?NovaTheme.TEXT:NovaTheme.MUTED);
        }finally{g.disableScissor();}
    }
}
