package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.RespawnHistory;
import dev.unknownnova.core.features.combined.RespawnHistoryView;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Local attempts only, never acknowledgements. Captured identities/revisions; no auto-IO. */
final class RespawnHistoryScreen extends Screen {
    private final Screen back;private final RespawnHistory history;
    private List<RespawnHistory.Attempt> shown=List.of();
    private final List<Button> actions=new ArrayList<>();
    private Button previous,next,export,clear;
    private int page;private String query="";
    private RespawnHistoryView.Filter filter=RespawnHistoryView.Filter.ALL;
    private long shownRevision=-1,generation,viewGeneration;
    private Object shownLevel,shownConnection;
    private String notice="RAM · max. 16 · Weltwechsel leert Verlauf · keine Serverbestätigung";
    RespawnHistoryScreen(Screen back,RespawnHistory history){super(Component.literal("Unknown Nova · Respawn-Verlauf"));this.back=back;this.history=history;}
    private int rows(){return Math.max(1,Math.min(6,(height-154)/54));}
    private boolean world(){return minecraft.level!=null && minecraft.player!=null;}
    private boolean toolbar(long view){return viewGeneration==view && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    private String filterTitle(){return switch(filter){case ALL->"Todpunkt: alle";case OFF->"Todpunkt: aus";case CREATED->"Todpunkt: angelegt";case UNAVAILABLE->"Todpunkt: fehlt";case NO_POSITION->"Position: fehlt";};}
    @Override protected void init(){
        long view=++viewGeneration;generation++;actions.clear();
        var search=addRenderableWidget(new EditBox(font,12,50,Math.max(1,width-156),20,Component.literal("Respawn-Verlauf filtern")));
        search.setMaxLength(64);search.setValue(query);search.setHint(Component.literal("ID / Name / Dimension / Position"));
        search.setResponder(value->{if(viewGeneration!=view)return;try{RespawnHistoryView.find(List.of(),value,filter);query=value;page=0;refresh();}catch(IllegalArgumentException invalid){notice="Ungültige Suche · bisherige Ansicht bleibt";}});
        addRenderableWidget(Button.builder(Component.literal(filterTitle()),b->{if(!toolbar(view))return;filter=RespawnHistoryView.Filter.values()[(filter.ordinal()+1)%RespawnHistoryView.Filter.values().length];page=0;b.setMessage(Component.literal(filterTitle()));refresh();}).bounds(width-140,50,128,20).build());
        export=addRenderableWidget(Button.builder(Component.literal("Ansicht prüfen"),b->{
            if(!toolbar(view) || !world())return;sync();
            try{minecraft.gui.setScreen(ValueReviewScreen.respawnHistory(this,history,history.prepareExport(shown)));}catch(IllegalArgumentException empty){notice="Keine passenden aktuellen Versuche";}
        }).bounds(12,height-80,144,20).build());
        clear=addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->{
            if(!toolbar(view) || !world())return;
            try{minecraft.gui.setScreen(ValueReviewScreen.respawnHistory(this,history,history.prepareClear()));}catch(IllegalArgumentException empty){notice="Keine aktuellen Versuche";}
        }).bounds(160,height-80,Math.max(1,width-172),20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(toolbar(view)){page--;refresh();}}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if(toolbar(view)){page++;refresh();}}).bounds(52,height-54,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-28,80,20).build());refresh();setInitialFocus(search);
    }
    private void refresh(){
        if(next==null)return;generation++;for(var action:actions)removeWidget(action);actions.clear();
        shown=RespawnHistoryView.find(history.entries(),query,filter);shownRevision=history.revision();shownLevel=minecraft.level;shownConnection=minecraft.getConnection();
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/rows())));long captured=generation;
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            final var entry=shown.get(i);final var point=entry.point();final var level=minecraft.level;final var connection=minecraft.getConnection();int y=78+(i%rows())*54;
            actions.add(addRenderableWidget(Button.builder(Component.literal("Details"),b->{if(current(captured,entry,level,connection))minecraft.gui.setScreen(ValueReviewScreen.respawnDetails(this,entry));}).bounds(12,y+26,64,20).build()));
            var copy=Button.builder(Component.literal("Kopieren"),b->{
                if(!current(captured,entry,level,connection) || !positionCurrent(entry,level))return;
                minecraft.keyboardHandler.setClipboard(point.dimension()+" "+point.x()+" "+point.y()+" "+point.z()+" · "+point.name());notice="Erfassten lokalen Versuch kopiert · kein Chatbefehl";
            }).bounds(80,y+26,68,20).build();
            var waypoint=Button.builder(Component.literal("Wegpunkt …"),b->{
                if(!current(captured,entry,level,connection) || !positionCurrent(entry,level))return;var service=WaypointService.current();
                try{minecraft.gui.setScreen(new WaypointEntryScreen(this,service,service.observe(point.name(),point.x(),point.y(),point.z())));}
                catch(IllegalArgumentException unavailable){notice="Position kann nicht vorbereitet werden";}
            }).bounds(152,y+26,88,20).build();
            copy.active=waypoint.active=point!=null && WaypointService.current().ready() && point.dimension().equals(WaypointService.current().dimension());
            actions.add(addRenderableWidget(copy));actions.add(addRenderableWidget(waypoint));
            var remove=Button.builder(Component.literal("Entfernen"),b->{
                if(!world() || !current(captured,entry,level,connection))return;
                try{minecraft.gui.setScreen(ValueReviewScreen.respawnHistory(this,history,history.prepareRemoval(entry)));}catch(IllegalArgumentException stale){notice="Versuch geändert · nichts vorbereitet";}
            }).bounds(244,y+26,Math.max(1,width-256),20).build();remove.active=world();actions.add(addRenderableWidget(remove));
        }
        previous.active=page>0;next.active=(page+1)*rows()<shown.size();export.active=world() && !shown.isEmpty();clear.active=world() && !history.entries().isEmpty();
    }
    private boolean current(long captured,RespawnHistory.Attempt entry,Object level,Object connection){
        sync();return captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive() && history.contains(entry) && minecraft.level==level && minecraft.getConnection()==connection;
    }
    private boolean positionCurrent(RespawnHistory.Attempt entry,net.minecraft.client.multiplayer.ClientLevel level){
        var service=WaypointService.current();
        if(entry.point()!=null && history.contains(entry) && minecraft.level==level && service.ready() && entry.point().dimension().equals(service.dimension()))return true;
        notice="Eintrag/Welt geändert · nichts übertragen";return false;
    }
    private void sync(){if(shownRevision!=history.revision() || shownLevel!=minecraft.level || shownConnection!=minecraft.getConnection())refresh();}
    @Override public void tick(){sync();super.tick();}
    @Override public void removed(){generation++;viewGeneration++;super.removed();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        sync();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / RESPAWN-VERLAUF",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Lokaler Versuch ≠ Servererfolg · Koordinaten sichtbar",width-24),12,33,0xffffca80);
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            var entry=shown.get(i);var p=entry.point();int y=78+(i%rows())*54;
            g.text(font,font.plainSubstrByWidth("#"+entry.id()+" · "+RespawnHistoryView.outcome(entry),width-24),12,y,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth(p==null?"Position nicht verfügbar":p.dimension()+" · "+p.x()+" "+p.y()+" "+p.z(),width-24),12,y+12,NovaTheme.MUTED);
        }
        if(shown.isEmpty())g.text(font,"Keine passenden lokalen Versuche.",12,82,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(shown.size()+" / 16 · Seite "+(page+1)+" · "+notice,Math.max(1,width-112)),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){generation++;viewGeneration++;minecraft.gui.setScreen(back);}
    List<RespawnHistory.Attempt> visibleEntries(){return shown;}
}
