package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.SoundHistory;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Ephemeral filtered history. Copy buttons capture entries, never a moving list index.
 * Expired/cleared entries cannot become a different row's clipboard target.
 */
final class SoundHistoryScreen extends Screen {
    private final Screen back;private final SoundDetectorModule sounds;
    private int page;private String query="",notice="Koordinaten sichtbar · Kopieren nur auf ausdrücklichen Klick";
    private List<SoundHistory.Entry> shown=List.of();
    private final List<Button> copies=new ArrayList<>();
    private Button previous,next;
    SoundHistoryScreen(Screen back,SoundDetectorModule sounds){super(Component.literal("Unknown Nova · Sound-Verlauf"));this.back=back;this.sounds=sounds;}
    private int pageSize(){return Math.max(1,Math.min(6,(height-152)/34));}
    private List<SoundHistory.Entry> filtered(){return sounds.observations().stream().filter(e->(e.id()+" "+SoundDetectorModule.coordinateText(e)).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();}
    @Override protected void init(){
        copies.clear();var filter=addRenderableWidget(new EditBox(font,12,50,width-24,20,Component.literal("Sound-Verlauf filtern")));
        filter.setMaxLength(64);filter.setValue(query);filter.setHint(Component.literal("Sound-ID oder Koordinaten filtern"));filter.setResponder(value->{query=value;page=0;refresh();});
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-54,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->{sounds.clearHistory();refresh();}).bounds(96,height-54,104,20).build());
        addRenderableWidget(Button.builder(Component.literal("Sound-Regeln"),b->minecraft.gui.setScreen(new SoundRulesScreen(this,sounds))).bounds(204,height-54,104,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-28,80,20).build());
        refresh();setInitialFocus(filter);
    }
    private void refresh(){
        if(next==null)return;
        for(var button:copies)removeWidget(button);copies.clear();shown=filtered();
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/pageSize())));
        for(int i=page*pageSize();i<Math.min(shown.size(),(page+1)*pageSize());i++){
            final var entry=shown.get(i);
            copies.add(addRenderableWidget(Button.builder(Component.literal("Kopieren"),b->{
                if(sounds.observations().contains(entry) && minecraft.level!=null){minecraft.keyboardHandler.setClipboard(entry.id()+" · "+SoundDetectorModule.coordinateText(entry));notice="Empfangene Wiedergabeposition lokal kopiert; kein Verursachernachweis";}
                else notice="Ereignis abgelaufen/verändert; nichts kopiert";
            }).bounds(width-92,78+(i%pageSize())*34,80,20).build()));
            final var sourceLevel=minecraft.level;
            var waypoint=Button.builder(Component.literal("Wegpunkt …"),b->{
                if(minecraft.level==null || minecraft.level!=sourceLevel || !sounds.observations().contains(entry)){notice="Ereignis/Welt geändert · nichts vorbereitet";return;}
                var service=WaypointService.current();
                try{minecraft.gui.setScreen(new WaypointEntryScreen(this,service,service.observe("Sound",entry.x(),entry.y(),entry.z())));}
                catch(IllegalArgumentException invalid){notice="Wiedergabeposition außerhalb Wegpunktgrenzen";}
            }).bounds(width-188,78+(i%pageSize())*34,92,20).build();
            waypoint.active=WaypointService.current().ready();copies.add(addRenderableWidget(waypoint));
        }
        previous.active=page>0;next.active=(page+1)*pageSize()<shown.size();
    }
    @Override public void tick(){if(!shown.equals(filtered()))refresh();super.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!shown.equals(filtered()))refresh();
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / SOUND-VERLAUF",12,15,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Lokale Wiedergabe ≠ Spieler-/Basisnachweis",width-24),12,33,0xffffca80);
        if(shown.isEmpty())g.text(font,"Keine passenden aktuellen Ereignisse.",12,82,NovaTheme.MUTED);
        for(int i=page*pageSize();i<Math.min(shown.size(),(page+1)*pageSize());i++){
            var entry=shown.get(i);int y=78+(i%pageSize())*34;
            g.text(font,font.plainSubstrByWidth(entry.id(),Math.max(1,width-212)),12,y,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth(sounds.details(entry)+" · "+SoundDetectorModule.coordinateText(entry),Math.max(1,width-212)),12,y+12,NovaTheme.MUTED);
        }
        g.text(font,font.plainSubstrByWidth(shown.size()+" / 32 · Seite "+(page+1)+" · "+notice,Math.max(1,width-112)),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
