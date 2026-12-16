package dev.unknownnova.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Read-only ephemeral sound list; clearing never stops playback or disables another feature. */
final class SoundHistoryScreen extends Screen {
    private final Screen back;
    private final SoundDetectorModule sounds;
    private int page;
    SoundHistoryScreen(Screen back,SoundDetectorModule sounds){super(Component.literal("Unknown Nova · Sound-Verlauf"));this.back=back;this.sounds=sounds;}
    private int pageSize(){return Math.max(1,Math.min(6,(height-110)/30));}
    @Override protected void init(){
        addRenderableWidget(Button.builder(Component.literal("<"),b->{page=Math.max(0,page-1);}).bounds(12,height-54,40,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->page++).bounds(56,height-54,40,20).build());
        addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->sounds.clearHistory()).bounds(100,height-54,120,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(12,height-28,90,20).build());
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / SOUND-VERLAUF",12,15,NovaTheme.TEXT);
        g.text(font,"Lokale Wiedergabe ≠ Spieler-/Basisnachweis",12,33,0xffffca80);
        var entries=sounds.observations();int size=pageSize();page=Math.max(0,Math.min(page,Math.max(0,(entries.size()-1)/size)));
        if(entries.isEmpty())g.text(font,"Keine aktuellen Ereignisse. Modul bewusst aktivieren.",12,65,NovaTheme.MUTED);
        for(int i=page*size;i<Math.min(entries.size(),(page+1)*size);i++){
            var entry=entries.get(i);int y=58+(i%size)*30;
            g.text(font,font.plainSubstrByWidth(entry.id(),width-24),12,y,NovaTheme.TEXT);
            g.text(font,sounds.summary(entry),12,y+12,NovaTheme.MUTED);
        }
        g.text(font,entries.size()+" / 32 · Seite "+(page+1),232,height-48,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
