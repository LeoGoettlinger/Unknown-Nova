package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.SoundRoutes;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit local session routing. Stable captured rule IDs, no listener or module activation here. */
final class SoundRulesScreen extends Screen {
    private static final int[] COOLDOWNS={0,250,1000,5000,30000};
    private final Screen back;private final SoundDetectorModule sounds;
    private String draft="",notice="RAM · Weltwechsel leert Regeln · erste passende Regel gewinnt";
    private int page,routeIndex,cooldownIndex;
    private List<SoundRoutes.Rule> shown=List.of();
    private final List<Button> removals=new ArrayList<>();
    private Button add,previous,next,removeConfirm;
    private EditBox input;
    private SoundRoutes.Removal pendingRemoval;
    private net.minecraft.client.multiplayer.ClientLevel removalLevel,testLevel;
    private SoundRoutes.Inspection inspection;
    private long testRevision=-1,shownRevision=-1;
    private List<SoundRoutes.Shadow> shadows=List.of();
    List<SoundRoutes.Shadow> shadowRows(){return shadows;}
    SoundRoutes.Inspection inspection(){guard();return inspection;}
    private void discardRemoval(){pendingRemoval=null;removalLevel=null;if(removeConfirm!=null)removeConfirm.active=false;}
    private void discardTest(){inspection=null;testLevel=null;testRevision=-1;}
    private void guard(){
        if(pendingRemoval!=null && (!minecraft.isWindowActive() || minecraft.level!=removalLevel || !pendingRemoval.current())){discardRemoval();notice="Löschvorschau verworfen · erneut wählen";}
        if(inspection!=null && (minecraft.level!=testLevel || sounds.routes().revision()!=testRevision))discardTest();
    }
    SoundRulesScreen(Screen back,SoundDetectorModule sounds){super(Component.literal("Unknown Nova · Sound-Regeln"));this.back=back;this.sounds=sounds;}
    private int rows(){return Math.max(1,Math.min(6,(height-214)/26));}
    @Override protected void init(){
        discardRemoval();discardTest();removals.clear();int third=Math.max(1,(width-36)/4);
        input=addRenderableWidget(new EditBox(font,12,52,width-24,20,Component.literal("Sound-Regelmuster")));
        input.setMaxLength(160);input.setValue(draft);input.setHint(Component.literal("minecraft:block.chest.* oder exakte Sound-ID"));input.setResponder(value->{draft=value;discardRemoval();discardTest();});
        addRenderableWidget(Button.builder(Component.literal(SoundRoutes.Route.values()[routeIndex].label()),b->{routeIndex=(routeIndex+1)%SoundRoutes.Route.values().length;b.setMessage(Component.literal(SoundRoutes.Route.values()[routeIndex].label()));}).bounds(12,78,third,20).build());
        addRenderableWidget(Button.builder(Component.literal("Abstand: "+COOLDOWNS[cooldownIndex]+" ms"),b->{cooldownIndex=(cooldownIndex+1)%COOLDOWNS.length;b.setMessage(Component.literal("Abstand: "+COOLDOWNS[cooldownIndex]+" ms"));}).bounds(16+third,78,third,20).build());
        add=addRenderableWidget(Button.builder(Component.literal("Regel hinzufügen"),b->{
            if(minecraft.level==null){notice="Erst einer Welt beitreten";return;}
            try{sounds.routes().add(draft,SoundRoutes.Route.values()[routeIndex],COOLDOWNS[cooldownIndex]);input.setValue("");notice="Neue Regel am Ende; frühere passende Regeln haben Vorrang";}catch(IllegalArgumentException invalid){notice=invalid.getMessage();}refresh();
        }).bounds(20+2*third,78,third,20).build());
        addRenderableWidget(Button.builder(Component.literal("Sound prüfen"),b->{
            discardRemoval();discardTest();if(!minecraft.isWindowActive())return;
            try{inspection=sounds.routes().inspect(draft);testRevision=sounds.routes().revision();testLevel=minecraft.level;notice="Nur Definition geprüft · keine Wiedergabe, kein Cooldownverbrauch";}
            catch(IllegalArgumentException invalid){notice="Exakte Sound-ID ohne * eingeben · max. 160 Zeichen";}
        }).bounds(24+3*third,78,third,20).build());
        removeConfirm=addRenderableWidget(Button.builder(Component.literal("Entfernen bestätigen"),b->{
            var captured=pendingRemoval;boolean valid=captured!=null && minecraft.isWindowActive() && minecraft.level!=null && minecraft.level==removalLevel && captured.current();discardRemoval();
            if(!valid){notice="Regel/Welt geändert · nichts entfernt";return;}
            notice=sounds.routes().remove(captured)?"Erfasste Regel entfernt · andere Abstände unverändert":"Löschvorschau veraltet · nichts entfernt";refresh();
        }).bounds(width-196,height-80,184,20).build());removeConfirm.active=false;
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-52,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-52,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Transfer"),b->minecraft.gui.setScreen(SessionTransferScreen.sounds(this,sounds))).bounds(100,height-52,Math.max(1,Math.min(112,width-204)),20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-52,80,20).build());
        refresh();setInitialFocus(input);
    }
    private void refresh(){
        for(var button:removals)removeWidget(button);removals.clear();shown=sounds.routes().rules();shownRevision=sounds.routes().revision();shadows=sounds.routes().shadows();guard();
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/rows())));
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            final var rule=shown.get(i);final long id=rule.id();
            var level=minecraft.level;long revision=sounds.routes().revision();
            removals.add(addRenderableWidget(Button.builder(Component.literal("Bearbeiten"),b->{
                if(level==null || minecraft.level!=level || sounds.routes().revision()!=revision){notice="Regel/Welt geändert · erneut wählen";return;}
                minecraft.gui.setScreen(new SoundRuleEditScreen(this,sounds.routes(),rule));
            }).bounds(width-188,138+(i%rows())*26,88,20).build()));
            removals.add(addRenderableWidget(Button.builder(Component.literal("Entfernen"),b->{
                discardRemoval();if(level==null || minecraft.level!=level || sounds.routes().revision()!=revision || !minecraft.isWindowActive()){notice="Regel/Welt geändert · erneut wählen";return;}
                input.setValue(rule.pattern()); // full captured pattern remains inspectable in the scrollable field; edits cancel approval
                pendingRemoval=sounds.routes().prepareRemoval(id);removalLevel=level;removeConfirm.active=true;notice="Entfernen prüfen: #"+id+" · "+rule.pattern()+" · separat bestätigen";
            }).bounds(width-96,138+(i%rows())*26,84,20).build()));
        }
        add.active=minecraft.level!=null && shown.size()<SoundRoutes.LIMIT;previous.active=page>0;next.active=(page+1)*rows()<shown.size();
    }
    @Override public void tick(){guard();if(shownRevision!=sounds.routes().revision())refresh();super.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();if(shownRevision!=sounds.routes().revision())refresh();
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / SOUND-REGELN",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Erste passende Regel · Abstand gilt für alle Treffer dieser Regel",width-24),12,34,NovaTheme.MUTED);
        String test=inspection==null?"Ohne Treffer: HUD + Verlauf · Sound prüfen benötigt exakte ID":inspection.rule()==null?"Test: keine Regel · HUD + Verlauf":"Test: Priorität "+inspection.priority()+" · #"+inspection.rule().id()+" · "+inspection.configuredRoute().label();
        if(pendingRemoval!=null)test="ENTFERNEN #"+pendingRemoval.rule().id()+" · "+pendingRemoval.rule().route().label()+" · "+pendingRemoval.rule().cooldownMillis()+" ms";
        g.text(font,font.plainSubstrByWidth(test,width-24),12,106,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(inspection==null?shadows.size()+" vollständig überdeckte Regeln · nur Mustervergleich":"Nur Definition · Abstand "+(inspection.rule()==null?0:inspection.rule().cooldownMillis())+" ms · kein Live-Cooldown",width-24),12,118,NovaTheme.MUTED);
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            var rule=shown.get(i);var shadow=shadows.stream().filter(s->s.rule().id()==rule.id()).findFirst();
            String text=(i+1)+". "+(pendingRemoval!=null && pendingRemoval.rule().id()==rule.id()?"[ENTFERNEN] ":"")+shadow.map(s->"[überdeckt #"+s.covering().id()+"] ").orElse("")+rule.pattern()+" · "+rule.route().label()+" · "+rule.cooldownMillis()+" ms";
            g.text(font,font.plainSubstrByWidth(text,Math.max(1,width-212)),12,144+(i%rows())*26,NovaTheme.TEXT);
        }
        g.text(font,font.plainSubstrByWidth(shown.size()+" / 16 · Seite "+(page+1),Math.max(1,width-220)),12,height-72,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void removed(){discardRemoval();discardTest();super.removed();}
    @Override public void onClose(){discardRemoval();discardTest();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
