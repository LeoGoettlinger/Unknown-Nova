package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.ObservationRules;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Own shared passive-observation UI. No background enable, saves, chat commands or server queries. */
final class ObservationScreen extends Screen {
    private final Screen back;
    private final ObservationModules observations;
    private int tab,page;
    private EditBox input;
    private Button add,previous,next;
    private final List<Button> actions=new ArrayList<>();
    private String draft="",notice="RAM-Liste · Weltwechsel leert alles · keine Staff-/Vanish-Garantie.";
    ObservationScreen(Screen back,ObservationModules observations,int tab){
        super(Component.literal("Unknown Nova · Beobachtungen"));this.back=back;this.observations=observations;this.tab=Math.max(0,Math.min(2,tab));
    }
    private int rows(){return Math.max(1,Math.min(8,(height-156)/26));}
    private int total(){return tab==0?observations.watch().members().size():tab==1?(observations.result()==null?0:observations.result().hits().size()):observations.watch().history().size();}
    @Override protected void init(){
        actions.clear();
        int buttonWidth=Math.max(40,(width-32)/3);
        String[] titles={"Beobachtungsliste","Amethyst-Funde","Profil-Verlauf"};
        for(int i=0;i<3;i++){final int target=i;addRenderableWidget(Button.builder(Component.literal(titles[i]),b->{tab=target;page=0;rebuildWidgets();}).bounds(12+i*(buttonWidth+4),34,buttonWidth,20).build());}
        input=addRenderableWidget(new EditBox(font,12,60,Math.max(40,width-116),20,Component.literal("Minecraft-Name oder UUID")));
        input.setMaxLength(36);input.setValue(draft);input.setHint(Component.literal("Name oder UUID · nur für diese Welt"));input.setResponder(value->draft=value);input.visible=tab==0;
        add=addRenderableWidget(Button.builder(Component.literal("Hinzufügen"),b->{
            if(minecraft.level==null){notice="Welt beitreten; keine weltübergreifende Liste.";return;}
            try{notice=observations.watch().add(draft)?"Hinzugefügt · Erkennung erst nach empfangenem Profil.":"Bereits in der Liste.";input.setValue("");}
            catch(IllegalArgumentException invalid){notice=invalid.getMessage();}
        }).bounds(width-96,60,84,20).build());add.visible=tab==0;add.active=minecraft.level!=null;
        for(int i=0;i<rows();i++){
            final int row=i;
            actions.add(addRenderableWidget(Button.builder(Component.literal(tab==0?"Entfernen":"Kopieren"),b->{
                int index=page*rows()+row;
                if(tab==0){var members=observations.watch().members();if(index<members.size())observations.watch().remove(members.get(index).input());}
                else if(tab==1){var result=observations.result();if(result!=null && index<result.hits().size()){var hit=result.hits().get(index);minecraft.keyboardHandler.setClipboard(hit.x()+" "+hit.y()+" "+hit.z());notice="Koordinaten lokal kopiert; nicht als Chat gesendet.";}}
            }).bounds(width-96,100+i*26,84,20).build()));
        }
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->page=Math.max(0,page-1)).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->page++).bounds(52,height-54,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Verlauf leeren"),b->observations.watch().clearHistory()).bounds(96,height-54,116,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());
        if(tab==0)setInitialFocus(input);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / BEOBACHTUNGEN",12,16,NovaTheme.TEXT);
        int total=total();page=Math.max(0,Math.min(page,Math.max(0,(total-1)/rows())));
        add.active=minecraft.level!=null && tab==0;
        previous.active=page>0;next.active=(page+1)*rows()<total;
        String status;
        if(tab==0)status="Staff Detector: "+observations.state("staff-detector")+" · keine Rangprüfung";
        else if(tab==1){var r=observations.result();status="Amethyst: "+observations.state("amethyst-scanner")+" · "+(r==null?(observations.collecting()?"Scan läuft: "+observations.progress():"noch kein Ergebnis"):r.matches()+" Treffer · "+r.checked()+" gelesen · "+r.unavailable()+" unbekannt");}
        else status="Nur Profiländerungen · Abwesend bedeutet nicht offline oder vanished";
        g.text(font,font.plainSubstrByWidth(status,width-24),12,tab==0?86:64,NovaTheme.MUTED);
        if(tab==1)g.text(font,font.plainSubstrByWidth("Koordinaten sichtbar! Max. 32 nächste Funde; zeitversetzte Stichprobe.",width-24),12,80,0xffffca80);
        for(int row=0;row<rows();row++){
            int index=page*rows()+row;var button=actions.get(row);button.visible=tab!=2 && index<total;
            if(index>=total)continue;
            String label;
            if(tab==0){var m=observations.watch().members().get(index);label=(m.name().isEmpty()?m.input():m.name())+" · "+(!m.sampled()?"unbekannt":!m.present()?"nicht im Profilbestand":m.spectator()?"Profil: Spectator":"Profil empfangen");}
            else if(tab==1){var hit=observations.result().hits().get(index);label=(hit.budding()?"Knospend":"Cluster")+" · "+hit.x()+" "+hit.y()+" "+hit.z();}
            else {var event=observations.watch().history().get(index);label=event.name()+" · "+(!event.present()?"Profil nicht mehr empfangen":event.spectator()?"Profil: Spectator":"Profil empfangen");}
            g.text(font,font.plainSubstrByWidth(label,Math.max(1,width-(tab==2?24:120))),12,106+row*26,NovaTheme.TEXT);
        }
        if(total==0)g.text(font,tab==1?"Keine abgeschlossenen Funde; Modul separat einschalten.":"Noch keine Einträge.",12,106,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice+" · Seite "+(page+1),width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
