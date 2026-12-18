package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.RespawnHistory;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Local attempts only, never acknowledgements. Explicit captured row actions, no auto-IO. */
final class RespawnHistoryScreen extends Screen {
    private final Screen back;private final RespawnHistory history;
    private List<RespawnHistory.Attempt> shown=List.of();
    private final List<Button> actions=new ArrayList<>();
    private Button previous,next;
    private int page;
    private String notice="RAM · max. 16 · Weltwechsel leert Verlauf · keine Serverbestätigung";
    RespawnHistoryScreen(Screen back,RespawnHistory history){super(Component.literal("Unknown Nova · Respawn-Verlauf"));this.back=back;this.history=history;}
    private int rows(){return Math.max(1,Math.min(6,(height-126)/38));}
    @Override protected void init(){
        actions.clear();
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-54,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->{history.clear();refresh();}).bounds(96,height-54,112,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-28,80,20).build());refresh();
    }
    private void refresh(){
        if(next==null)return;for(var action:actions)removeWidget(action);actions.clear();shown=history.entries();
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/rows())));
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            final var entry=shown.get(i);final var point=entry.point();final var level=minecraft.level;
            var copy=Button.builder(Component.literal("Kopieren"),b->{
                if(!current(entry,level))return;
                minecraft.keyboardHandler.setClipboard(point.dimension()+" "+point.x()+" "+point.y()+" "+point.z()+" · "+point.name());notice="Erfassten lokalen Versuch kopiert · kein Chatbefehl";
            }).bounds(width-92,66+(i%rows())*38,80,20).build();
            var waypoint=Button.builder(Component.literal("Wegpunkt …"),b->{
                if(!current(entry,level))return;var service=WaypointService.current();
                try{minecraft.gui.setScreen(new WaypointEntryScreen(this,service,service.observe(point.name(),point.x(),point.y(),point.z())));}
                catch(IllegalArgumentException unavailable){notice="Position kann nicht vorbereitet werden";}
            }).bounds(width-188,66+(i%rows())*38,92,20).build();
            copy.active=waypoint.active=point!=null && WaypointService.current().ready() && point.dimension().equals(WaypointService.current().dimension());
            actions.add(addRenderableWidget(copy));actions.add(addRenderableWidget(waypoint));
        }
        previous.active=page>0;next.active=(page+1)*rows()<shown.size();
    }
    private boolean current(RespawnHistory.Attempt entry,net.minecraft.client.multiplayer.ClientLevel level){
        var service=WaypointService.current();
        if(entry.point()!=null && history.contains(entry) && minecraft.level==level && service.ready() && entry.point().dimension().equals(service.dimension()))return true;
        notice="Eintrag/Welt geändert · nichts übertragen";return false;
    }
    private void sync(){if(!shown.equals(history.entries()))refresh();}
    @Override public void tick(){sync();super.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        sync();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / RESPAWN-VERLAUF",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Lokaler Versuch ≠ Servererfolg · Koordinaten sichtbar",width-24),12,36,0xffffca80);
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            var entry=shown.get(i);var p=entry.point();int y=66+(i%rows())*38;
            String outcome=switch(entry.waypoint()){case OFF->"Todpunkt aus";case CREATED->"Todpunkt angelegt";case UNAVAILABLE->"Todpunkt nicht angelegt";};
            g.text(font,font.plainSubstrByWidth("#"+entry.id()+" · "+outcome,Math.max(1,width-212)),12,y,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth(p==null?"Position nicht verfügbar":p.dimension()+" · "+p.x()+" "+p.y()+" "+p.z(),width-24),12,y+24,NovaTheme.MUTED);
        }
        if(shown.isEmpty())g.text(font,"Noch keine lokalen Auto-Respawn-Versuche.",12,66,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth("Seite "+(page+1)+" · "+notice,Math.max(1,width-112)),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(back);}
}
