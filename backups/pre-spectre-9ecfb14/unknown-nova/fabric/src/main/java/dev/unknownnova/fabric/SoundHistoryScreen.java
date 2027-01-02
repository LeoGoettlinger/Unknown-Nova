package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.SoundHistory;
import dev.unknownnova.core.features.combined.SoundHistoryView;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit RAM history tools. Frozen identities, revisions and screen/world guards protect actions. */
final class SoundHistoryScreen extends Screen {
    private final Screen back;private final SoundDetectorModule sounds;
    private int page;private String query="",notice="Lokale Wiedergabe · Koordinaten sichtbar · kein Verursachernachweis";
    private SoundHistoryView.Order order=SoundHistoryView.Order.NEWEST;
    private SoundHistoryView.Origin origin;
    private Object originLevel,shownLevel;
    private long shownRevision=-1,shownLifetime=-1,generation,viewGeneration;
    private List<SoundHistory.Entry> shown=List.of();
    private final List<Button> copies=new ArrayList<>();
    private Button previous,next,export,clear,locate;
    SoundHistoryScreen(Screen back,SoundDetectorModule sounds){super(Component.literal("Unknown Nova · Sound-Verlauf"));this.back=back;this.sounds=sounds;}
    private int pageSize(){return Math.max(1,Math.min(6,(height-154)/54));}
    private String sortTitle(){return switch(order){case NEWEST->"Sort: neu";case ID->"Sort: ID";case NEAREST->"Sort: Distanz";};}
    private void captureOrigin(){
        origin=null;originLevel=minecraft.level;
        if(minecraft.player!=null && minecraft.level!=null)try{var p=minecraft.player;origin=new SoundHistoryView.Origin(p.getX(),p.getY(),p.getZ());}catch(IllegalArgumentException invalid){notice="Standort außerhalb Sortiergrenzen · ID-Reihenfolge";}
    }
    private List<SoundHistory.Entry> filtered(){
        if(originLevel!=minecraft.level){origin=null;originLevel=minecraft.level;}
        return SoundHistoryView.find(sounds.observations(),query,order==SoundHistoryView.Order.NEAREST && origin==null?SoundHistoryView.Order.ID:order,origin);
    }
    private boolean toolbar(long view){return viewGeneration==view && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    private boolean world(){return minecraft.level!=null && minecraft.player!=null;}
    private void sync(){sounds.observations();if(shownLevel!=minecraft.level || shownRevision!=sounds.historyModel().revision() || shownLifetime!=sounds.historyLifetimeRevision())refresh();}
    private boolean row(long captured,SoundHistory.Entry entry,Object sourceLevel,Object sourceConnection){
        sync();boolean present=sounds.historyModel().contains(entry,sounds.historyLifetime());
        if(shownRevision!=sounds.historyModel().revision()){refresh();return false;}
        return present && captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive() && minecraft.level==sourceLevel && minecraft.getConnection()==sourceConnection;
    }
    @Override protected void init(){
        long view=++viewGeneration;generation++;copies.clear();if(origin==null)captureOrigin();
        var filter=addRenderableWidget(new EditBox(font,12,50,Math.max(1,width-140),20,Component.literal("Sound-Verlauf filtern")));
        filter.setMaxLength(64);filter.setValue(query);filter.setHint(Component.literal("ID / Blockkoordinaten · mehrere Wörter"));
        filter.setResponder(value->{if(viewGeneration!=view)return;try{SoundHistoryView.find(List.of(),value,SoundHistoryView.Order.NEWEST,null);query=value;page=0;refresh();}catch(IllegalArgumentException invalid){notice="Ungültige Suche · bisherige Ansicht bleibt";}});
        addRenderableWidget(Button.builder(Component.literal(sortTitle()),b->{if(!toolbar(view))return;order=SoundHistoryView.Order.values()[(order.ordinal()+1)%3];if(order==SoundHistoryView.Order.NEAREST)captureOrigin();page=0;b.setMessage(Component.literal(sortTitle()));refresh();}).bounds(width-124,50,112,20).build());
        export=addRenderableWidget(Button.builder(Component.literal("Ansicht prüfen"),b->{
            if(!toolbar(view) || !world())return;sync();
            try{minecraft.gui.setScreen(ValueReviewScreen.soundHistory(this,sounds,sounds.historyModel().prepareExport(filtered(),sounds.historyLifetime(),minecraft.level.dimension().identifier().toString())));}catch(IllegalArgumentException stale){notice="Keine gültige erfasste Ansicht · erneut prüfen";}
        }).bounds(12,height-80,144,20).build());
        locate=addRenderableWidget(Button.builder(Component.literal("Standort neu"),b->{if(toolbar(view)){captureOrigin();refresh();notice="Distanzursprung ausdrücklich neu erfasst · keine Spielerbewegung";}}).bounds(160,height-80,Math.max(1,width-172),20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(toolbar(view)){page--;refresh();}}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if(toolbar(view)){page++;refresh();}}).bounds(52,height-54,36,20).build());
        clear=addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->{
            if(!toolbar(view) || !world())return;
            try{minecraft.gui.setScreen(ValueReviewScreen.soundHistory(this,sounds,sounds.historyModel().prepareClear(sounds.historyLifetime())));}catch(IllegalArgumentException empty){notice="Keine aktuellen Verlaufseinträge";}
        }).bounds(96,height-54,104,20).build());
        addRenderableWidget(Button.builder(Component.literal("Sound-Regeln"),b->{if(toolbar(view))minecraft.gui.setScreen(new SoundRulesScreen(this,sounds));}).bounds(204,height-54,104,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-28,80,20).build());
        refresh();setInitialFocus(filter);
    }
    private void refresh(){
        if(next==null)return;generation++;
        for(var button:copies)removeWidget(button);copies.clear();shown=filtered();shownLevel=minecraft.level;shownRevision=sounds.historyModel().revision();shownLifetime=sounds.historyLifetimeRevision();
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/pageSize())));long captured=generation;
        for(int i=page*pageSize();i<Math.min(shown.size(),(page+1)*pageSize());i++){
            final var entry=shown.get(i);final var sourceLevel=minecraft.level;final var connection=minecraft.getConnection();int y=78+(i%pageSize())*54;
            copies.add(addRenderableWidget(Button.builder(Component.literal("Details"),b->{if(row(captured,entry,sourceLevel,connection))minecraft.gui.setScreen(ValueReviewScreen.soundDetails(this,sounds,entry));}).bounds(12,y+26,64,20).build()));
            copies.add(addRenderableWidget(Button.builder(Component.literal("Kopieren"),b->{
                if(row(captured,entry,sourceLevel,connection) && sounds.observations().contains(entry) && minecraft.level!=null){minecraft.keyboardHandler.setClipboard(entry.id()+" · "+SoundDetectorModule.coordinateText(entry));notice="Empfangene Wiedergabeposition lokal kopiert; kein Verursachernachweis";}
                else notice="Ereignis abgelaufen/verändert; nichts kopiert";
            }).bounds(80,y+26,68,20).build()));
            var waypoint=Button.builder(Component.literal("Wegpunkt …"),b->{
                if(minecraft.level==null || minecraft.level!=sourceLevel || !row(captured,entry,sourceLevel,connection) || !sounds.observations().contains(entry)){notice="Ereignis/Welt geändert · nichts vorbereitet";return;}
                var service=WaypointService.current();
                try{minecraft.gui.setScreen(new WaypointEntryScreen(this,service,service.observe("Sound",entry.x(),entry.y(),entry.z())));}
                catch(IllegalArgumentException invalid){notice="Wiedergabeposition außerhalb Wegpunktgrenzen";}
            }).bounds(152,y+26,88,20).build();waypoint.active=WaypointService.current().ready();copies.add(addRenderableWidget(waypoint));
            var remove=Button.builder(Component.literal("Entfernen"),b->{
                if(!world() || !row(captured,entry,sourceLevel,connection))return;
                try{minecraft.gui.setScreen(ValueReviewScreen.soundHistory(this,sounds,sounds.historyModel().prepareRemoval(entry,sounds.historyLifetime())));}catch(IllegalArgumentException stale){notice="Ereignis abgelaufen · nichts vorbereitet";}
            }).bounds(244,y+26,Math.max(1,width-256),20).build();remove.active=world();copies.add(addRenderableWidget(remove));
        }
        previous.active=page>0;next.active=(page+1)*pageSize()<shown.size();export.active=world() && !shown.isEmpty();clear.active=world() && !sounds.observations().isEmpty();locate.active=order==SoundHistoryView.Order.NEAREST && world();
    }
    @Override public void tick(){sync();super.tick();}
    @Override public void removed(){generation++;viewGeneration++;super.removed();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        sync();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / SOUND-VERLAUF",12,15,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Lokale Wiedergabe ≠ Spieler-/Basisnachweis",width-24),12,33,0xffffca80);
        if(shown.isEmpty())g.text(font,"Keine passenden aktuellen Ereignisse.",12,82,NovaTheme.MUTED);
        for(int i=page*pageSize();i<Math.min(shown.size(),(page+1)*pageSize());i++){
            var entry=shown.get(i);int y=78+(i%pageSize())*54;
            g.text(font,font.plainSubstrByWidth(entry.id(),width-24),12,y,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth(sounds.details(entry)+" · "+SoundDetectorModule.coordinateText(entry),width-24),12,y+12,NovaTheme.MUTED);
        }
        String mode=order==SoundHistoryView.Order.NEAREST?(origin==null?" · kein Standort: ID":" · Distanz: eingefrorener Ursprung"):"";
        g.text(font,font.plainSubstrByWidth(shown.size()+" / 32 · Seite "+(page+1)+mode+" · "+notice,Math.max(1,width-112)),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){generation++;viewGeneration++;minecraft.gui.setScreen(back);}
    SoundHistoryView.Origin distanceOrigin(){return origin;}
    List<SoundHistory.Entry> visibleEntries(){return shown;}
}
