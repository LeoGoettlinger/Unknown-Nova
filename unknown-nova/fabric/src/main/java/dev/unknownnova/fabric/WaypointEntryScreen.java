package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import dev.unknownnova.core.features.combined.WaypointExchange;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit absolute coordinate entry; no world lookup, chunk loads or implicit route selection. */
final class WaypointEntryScreen extends Screen {
    private final Screen back;
    private final WaypointService service;
    private final String[] values={"","minecraft:overworld","0","64","0"};
    private final String[] labels={"Neuer Wegpunktname","Dimension-ID","Block X","Block Y","Block Z"};
    private WaypointBook.Import pending;
    private final WaypointService.Observation observation;
    private boolean sourceValid=true;
    private Button confirm,prepare;
    private String notice="Absolut ±30000000 · kein Teleport · Anhängen ohne Zielwechsel";
    WaypointEntryScreen(Screen back,WaypointService service){
        this(back,service,null);
    }
    WaypointEntryScreen(Screen back,WaypointService service,WaypointService.Observation observation){
        super(Component.literal("Unknown Nova · Koordinaten"));this.back=back;this.service=service;this.observation=observation;
        if(observation!=null){
            var point=observation.point();values[0]=point.name();values[1]=point.dimension();values[2]=Integer.toString(point.x());values[3]=Integer.toString(point.y());values[4]=Integer.toString(point.z());
            notice="Erfasster Fund · Blockkoordinaten abgerundet · prüfen, dann bestätigen";
        }else if(service.ready())values[1]=service.dimension();
    }
    private boolean sourceReady(){
        if(observation!=null && !service.accepts(observation))sourceValid=false;
        return sourceValid;
    }
    private void discard(){pending=null;if(confirm!=null)confirm.active=false;}
    private boolean ready(){return service.ready() && sourceReady() && minecraft.isWindowActive();}
    @Override protected void init(){
        discard();int top=height<260?36:48,step=Math.max(22,Math.min(30,(height-top-74)/5));
        for(int i=0;i<values.length;i++){
            final int index=i;var field=addRenderableWidget(new EditBox(font,112,top+i*step,Math.max(1,width-124),20,Component.literal(labels[i])));
            field.setMaxLength(i==0?32:i==1?128:9);field.setValue(values[i]);field.setResponder(value->{values[index]=value;discard();});
        }
        int cell=Math.max(1,(width-32)/3);
        prepare=addRenderableWidget(Button.builder(Component.literal("Prüfen"),b->{
            discard();if(!ready())return;
            try{
                var point=new WaypointBook.Draft(values[0],values[1],WaypointExchange.coordinateText(values[2]),WaypointExchange.coordinateText(values[3]),WaypointExchange.coordinateText(values[4]));
                pending=service.book().prepareImport(List.of(point));confirm.active=true;notice="Geprüft: "+point.name()+" · neue Koordinaten bestätigen";
            }catch(IllegalArgumentException invalid){notice="Name/Dimension/Koordinaten ungültig, doppelt oder Liste voll";}
        }).bounds(12,height-54,cell,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            var captured=pending;discard();if(captured==null || !ready())return;
            try{notice=service.book().append(captured)?"Punkt angehängt · Ziel unverändert · nur Sitzung":"Sitzung/Liste geändert · erneut prüfen";}
            catch(IllegalArgumentException invalid){notice="Liste inzwischen unpassend · nichts angehängt";}
        }).bounds(16+cell,height-54,cell,20).build());confirm.active=false;
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(20+2*cell,height-54,cell,20).build());prepare.active=service.ready() && sourceReady();
    }
    private void guard(){if(!sourceReady()){discard();notice="Fundwelt/Sitzung verlassen · Fundliste neu öffnen";}if(pending!=null && (!ready() || !pending.current())){discard();notice="Vorschau verworfen · erneut prüfen";}if(prepare!=null)prepare.active=service.ready() && sourceReady();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / KOORDINATEN",12,16,NovaTheme.TEXT);
        int top=height<260?36:48,step=Math.max(22,Math.min(30,(height-top-74)/5));
        for(int i=0;i<labels.length;i++)g.text(font,i==0?"Name":i==1?"Dimension":"Block "+"XYZ".charAt(i-2),12,top+i*step+6,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
