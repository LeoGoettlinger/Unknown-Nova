package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.ObservationRules;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Own shared passive-observation UI. Captured actions never follow a moving list index.
 * No background enable, saves, chat commands or server queries.
 */
final class ObservationScreen extends Screen {
    private final Screen back;private final ObservationModules observations;
    private int tab,page,kindFilter;
    private EditBox input;private Button add,previous,next,clear;
    private String watchQuery="";
    private ObservationRules.Watch.Presence presence=ObservationRules.Watch.Presence.ALL;
    private long generation,viewGeneration,shownDefinitions=-1,shownSamples=-1,shownEvents=-1;
    private Object viewLevel,viewConnection;
    List<ObservationRules.Member> shownWatch(){sync();return shownMembers;}
    private String presenceTitle(){return switch(presence){case ALL->"Profile: alle";case RECEIVED->"Empfangen";case ABSENT->"Nicht empfangen";case UNKNOWN->"Ungeprüft";};}
    private boolean viewCurrent(long token){return token==viewGeneration && minecraft.gui.screen()==this && minecraft.isWindowActive() && minecraft.level!=null && minecraft.level==viewLevel && minecraft.getConnection()==viewConnection;}
    private boolean rowsCurrent(long token,long definitions,long samples,long events,Object level,Object connection){var watch=observations.watch();return token==generation && minecraft.gui.screen()==this && minecraft.isWindowActive() && minecraft.level!=null && minecraft.level==level && minecraft.getConnection()==connection && watch.revision()==definitions && watch.sampleRevision()==samples && watch.historyRevision()==events;}
    private final List<Button> actions=new ArrayList<>();
    private String draft="",query="",notice="RAM-Liste · Weltwechsel leert alles · keine Staff-/Vanish-Garantie.",scanNotice="Koordinaten sichtbar · max. 32 nächste · zeitversetzte Stichprobe";
    private List<ObservationRules.Member> shownMembers=List.of();
    private List<ObservationRules.Change> shownHistory=List.of();
    private List<ObservationRules.Hit> shownHits=List.of();
    private ObservationRules.ScanResult shownResult;
    ObservationScreen(Screen back,ObservationModules observations,int tab){super(Component.literal("Unknown Nova · Beobachtungen"));this.back=back;this.observations=observations;this.tab=Math.max(0,Math.min(2,tab));}
    private int rows(){return Math.max(1,Math.min(8,(height-(tab==0?214:156))/26));}
    private int total(){return tab==0?shownMembers.size():tab==1?shownHits.size():shownHistory.size();}
    private String kindTitle(){return new String[]{"Art: alle","Art: knospend","Art: Cluster","Art: Knospen","Art: Lager","Art: Erze","Art: Spawner"}[kindFilter];}
    @Override protected void init(){
        actions.clear();viewGeneration++;long viewToken=viewGeneration;viewLevel=minecraft.level;viewConnection=minecraft.getConnection();int buttonWidth=Math.max(40,(width-32)/3);
        String[] titles={"Beobachtungsliste","Block-Funde","Profil-Verlauf"};
        for(int i=0;i<3;i++){final int target=i;addRenderableWidget(Button.builder(Component.literal(titles[i]),b->{tab=target;page=0;rebuildWidgets();}).bounds(12+i*(buttonWidth+4),34,buttonWidth,20).build());}
        input=addRenderableWidget(new EditBox(font,12,60,Math.max(40,width-116),20,Component.literal("Minecraft-Name oder UUID")));
        input.setMaxLength(36);input.setValue(draft);input.setHint(Component.literal("Name oder UUID · nur für diese Welt"));input.setResponder(value->draft=value);input.visible=tab==0;
        add=addRenderableWidget(Button.builder(Component.literal("Hinzufügen"),b->{
            if(minecraft.level==null){notice="Welt beitreten; keine weltübergreifende Liste.";return;}
            try{notice=observations.watch().add(draft)?"Hinzugefügt · Erkennung erst nach empfangenem Profil.":"Bereits in der Liste.";input.setValue("");}catch(IllegalArgumentException invalid){notice=invalid.getMessage();}refresh();
        }).bounds(width-96,60,84,20).build());add.visible=tab==0;
        var filter=addRenderableWidget(new EditBox(font,12,60,Math.max(1,width-152),20,Component.literal("Block-Funde filtern")));
        filter.setMaxLength(64);filter.setValue(query);filter.setHint(Component.literal("Fundart oder Koordinaten suchen"));filter.setResponder(value->{query=value;page=0;refresh();});filter.visible=tab==1;
        var kind=addRenderableWidget(Button.builder(Component.literal(kindTitle()),b->{kindFilter=(kindFilter+1)%7;page=0;b.setMessage(Component.literal(kindTitle()));refresh();}).bounds(width-136,60,124,20).build());kind.visible=tab==1;
        var watchSearch=addRenderableWidget(new EditBox(font,12,86,Math.max(1,width-152),20,Component.literal("Beobachtungsliste suchen")));
        watchSearch.setMaxLength(64);watchSearch.setValue(watchQuery);watchSearch.setHint(Component.literal("Eingabe, Name oder empfangene UUID"));watchSearch.setResponder(value->{watchQuery=value;page=0;refresh();});watchSearch.visible=tab==0;
        var watchFilter=addRenderableWidget(Button.builder(Component.literal(presenceTitle()),b->{presence=ObservationRules.Watch.Presence.values()[(presence.ordinal()+1)%ObservationRules.Watch.Presence.values().length];b.setMessage(Component.literal(presenceTitle()));page=0;refresh();}).bounds(width-136,86,124,20).build());watchFilter.visible=tab==0;
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-54,36,20).build());
        var transfer=addRenderableWidget(Button.builder(Component.literal("Liste transferieren"),b->minecraft.gui.setScreen(SessionTransferScreen.watch(this,observations))).bounds(12,height-80,152,20).build());transfer.visible=tab==0;
        clear=addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->{
            if(!viewCurrent(viewToken) || observations.watch().history().isEmpty())return;
            minecraft.gui.setScreen(ValueReviewScreen.watchHistory(this,observations.watch(),observations.watch().prepareHistoryClear()));
        }).bounds(96,height-54,116,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());
        refresh();if(tab==0)setInitialFocus(input);else if(tab==1)setInitialFocus(filter);
    }
    private void refresh(){
        if(next==null)return;
        for(var action:actions)removeWidget(action);actions.clear();generation++;
        var watch=observations.watch();shownDefinitions=watch.revision();shownSamples=watch.sampleRevision();shownEvents=watch.historyRevision();
        try{shownMembers=watch.find(watchQuery,presence);}catch(IllegalArgumentException invalid){shownMembers=List.of();notice="Ungültige Suche · Liste unverändert";}
        shownHistory=watch.history();shownResult=observations.result();
        long capturedGeneration=generation,definitions=shownDefinitions,samples=shownSamples,events=shownEvents;var watchLevel=minecraft.level;var sourceConnection=minecraft.getConnection();
        String needle=query.toLowerCase(Locale.ROOT);
        shownHits=shownResult==null?List.of():shownResult.hits().stream().filter(hit->hit.kind().matches(kindFilter)).filter(hit->(hit.kind().label()+" "+hit.x()+" "+hit.y()+" "+hit.z()).toLowerCase(Locale.ROOT).contains(needle)).toList();
        page=Math.max(0,Math.min(page,Math.max(0,(total()-1)/rows())));
        for(int index=page*rows();index<Math.min(total(),(page+1)*rows());index++){
            if(tab==2)break;
            final var member=tab==0?shownMembers.get(index):null;
            final var hit=tab==1?shownHits.get(index):null;
            final var captured=shownResult;final int actionTab=tab;
            actions.add(addRenderableWidget(Button.builder(Component.literal(tab==0?"Entfernen":"Kopieren"),b->{
                if(tab!=actionTab)return;
                if(actionTab==0){
                    if(!rowsCurrent(capturedGeneration,definitions,samples,events,watchLevel,sourceConnection))return;
                    minecraft.gui.setScreen(ValueReviewScreen.watchRemoval(this,observations.watch(),observations.watch().prepareRemoval(member.input())));
                }
                else if(minecraft.level!=null && observations.result()==captured){minecraft.keyboardHandler.setClipboard(hit.x()+" "+hit.y()+" "+hit.z());scanNotice="Erfasste Blockkoordinaten lokal kopiert; nicht als Chat gesendet.";}
                else scanNotice="Scan zwischenzeitlich ersetzt/gelöscht; nichts kopiert.";
            }).bounds(width-96,(tab==0?128:100)+(index%rows())*26,84,20).build()));
            if(tab==1){
                final var sourceLevel=minecraft.level;
                var waypoint=Button.builder(Component.literal("Wegpunkt …"),b->{
                    if(tab!=actionTab || minecraft.level==null || minecraft.level!=sourceLevel || observations.result()!=captured){scanNotice="Scan/Welt geändert · Fund erneut wählen";return;}
                    var service=WaypointService.current();
                    try{minecraft.gui.setScreen(new WaypointEntryScreen(this,service,service.observe(hit.kind().amethyst()?"Amethyst":hit.kind().label(),hit.x(),hit.y(),hit.z())));}
                    catch(IllegalArgumentException invalid){scanNotice="Fund kann nicht als Wegpunkt vorbereitet werden";}
                }).bounds(width-192,100+(index%rows())*26,92,20).build();
                waypoint.active=WaypointService.current().ready();actions.add(addRenderableWidget(waypoint));
            }
        }
        clear.active=minecraft.level!=null && !shownHistory.isEmpty();add.active=minecraft.level!=null && tab==0;previous.active=page>0;next.active=(page+1)*rows()<total();
    }
    private void sync(){var watch=observations.watch();if(shownResult!=observations.result() || shownDefinitions!=watch.revision() || shownSamples!=watch.sampleRevision() || shownEvents!=watch.historyRevision())refresh();add.active=minecraft.level!=null && tab==0;}
    @Override public void tick(){sync();super.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        sync();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / BEOBACHTUNGEN",12,16,NovaTheme.TEXT);
        String status;
        if(tab==0)status="Staff Detector: "+observations.state("staff-detector")+" · keine Rangprüfung";
        else if(tab==1){var r=shownResult;status="Block ESP / Amethyst: "+observations.state("amethyst-scanner")+" · "+(r==null?(observations.collecting()?"Scan läuft: "+observations.progress():"noch kein Ergebnis"):r.matches()+" Treffer · "+r.checked()+" gelesen · "+r.unavailable()+" unbekannt");}
        else status="Nur Profiländerungen · Abwesend bedeutet nicht offline oder vanished";
        g.text(font,font.plainSubstrByWidth(status,width-24),12,tab==2?64:tab==0?112:86,NovaTheme.MUTED);
        for(int index=page*rows();index<Math.min(total(),(page+1)*rows());index++){
            String label;
            if(tab==0){var m=shownMembers.get(index);label=(m.name().isEmpty()?m.input():m.name())+" · "+(!m.sampled()?"unbekannt":!m.present()?"nicht im Profilbestand":m.spectator()?"Profil: Spectator":"Profil empfangen");}
            else if(tab==1){var hit=shownHits.get(index);label=hit.kind().label()+" · "+hit.x()+" "+hit.y()+" "+hit.z();}
            else {var event=shownHistory.get(index);label=event.name()+" · "+(!event.present()?"Profil nicht mehr empfangen":event.spectator()?"Profil: Spectator":"Profil empfangen");}
            g.text(font,font.plainSubstrByWidth(label,Math.max(1,width-(tab==2?24:tab==1?208:120))),12,(tab==0?134:106)+(index%rows())*26,NovaTheme.TEXT);
        }
        if(total()==0)g.text(font,tab==1?"Keine passenden abgeschlossenen Funde.":"Noch keine Einträge.",12,tab==0?134:106,NovaTheme.MUTED);
        String footer=tab==1?scanNotice:notice;
        g.text(font,font.plainSubstrByWidth(footer+" · Seite "+(page+1),width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void removed(){generation++;viewGeneration++;super.removed();}
    @Override public void onClose(){generation++;viewGeneration++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
