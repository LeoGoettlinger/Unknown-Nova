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
    private WaypointBook.Edit pendingEdit;
    private final WaypointBook.Point editing;
    private final WaypointService.Context editContext;
    private final long editRevision;
    private final WaypointService.Observation observation;
    private boolean sourceValid=true,finished;
    private Button confirm,prepare;
    private String notice="Absolut ±30000000 · kein Teleport · Anhängen ohne Zielwechsel";
    WaypointEntryScreen(Screen back,WaypointService service){
        this(back,service,null);
    }
    static WaypointEntryScreen edit(Screen back,WaypointService service,WaypointBook.Point point){return new WaypointEntryScreen(back,service,null,point);}
    WaypointEntryScreen(Screen back,WaypointService service,WaypointService.Observation observation){this(back,service,observation,null);}
    private WaypointEntryScreen(Screen back,WaypointService service,WaypointService.Observation observation,WaypointBook.Point editing){
        super(Component.literal("Unknown Nova · Koordinaten"));this.back=back;this.service=service;this.observation=observation;
        this.editing=editing;editRevision=service.book().revision();editContext=editing==null?null:service.context();
        if(editing!=null){
            values[0]=editing.name();values[1]=editing.dimension();values[2]=Integer.toString(editing.x());values[3]=Integer.toString(editing.y());values[4]=Integer.toString(editing.z());
            notice="Bestehenden Punkt ändern · gleiche ID und Zielwahl · prüfen, dann bestätigen";
        }
        if(observation!=null){
            var point=observation.point();values[0]=point.name();values[1]=point.dimension();values[2]=Integer.toString(point.x());values[3]=Integer.toString(point.y());values[4]=Integer.toString(point.z());
            notice="Erfasster Fund · Blockkoordinaten abgerundet · prüfen, dann bestätigen";
        }else if(editing==null && service.ready())values[1]=service.dimension();
    }
    private boolean sourceReady(){
        if(observation!=null && !service.accepts(observation))sourceValid=false;
        if(editing!=null && (!service.accepts(editContext) || editRevision!=service.book().revision()))sourceValid=false;
        return sourceValid;
    }
    private void discard(){pending=null;pendingEdit=null;if(confirm!=null)confirm.active=false;}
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
                if(editing==null)pending=service.book().prepareImport(List.of(point));else pendingEdit=service.book().prepareEdit(editing.id(),point);
                confirm.active=true;notice=editing==null?"Geprüft: "+point.name()+" · neue Koordinaten bestätigen":"Änderung geprüft · gleiche ID "+editing.id()+" · Ersetzen separat bestätigen";
            }catch(IllegalArgumentException invalid){notice="Name/Dimension/Koordinaten ungültig, doppelt oder Liste voll";}
        }).bounds(12,height-54,cell,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            var captured=pending;var changed=pendingEdit;boolean allowed=ready();discard();if((captured==null && changed==null) || !allowed)return;
            try{if(changed!=null){finished=service.book().apply(changed);notice=finished?"Punkt geändert · gleiche ID/Zielwahl · nur Sitzung":"Vorschau veraltet · nichts geändert";}
                else notice=service.book().append(captured)?"Punkt angehängt · Ziel unverändert · nur Sitzung":"Sitzung/Liste geändert · erneut prüfen";}
            catch(IllegalArgumentException invalid){notice="Liste inzwischen unpassend · nichts angehängt";}
        }).bounds(16+cell,height-54,cell,20).build());confirm.active=false;
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(20+2*cell,height-54,cell,20).build());prepare.active=service.ready() && sourceReady();
    }
    private void guard(){if(!sourceReady()){discard();notice=editing==null?"Fundwelt/Sitzung verlassen · Fundliste neu öffnen":finished?"Änderung übernommen · Bearbeitung neu öffnen":"Liste/Welt geändert · Bearbeitung neu öffnen";}if((pending!=null || pendingEdit!=null) && (!ready() || pending!=null && !pending.current() || pendingEdit!=null && !pendingEdit.current())){discard();notice="Vorschau verworfen · erneut prüfen";}if(prepare!=null)prepare.active=service.ready() && sourceReady();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();if(editing!=null)sourceValid=false;super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,editing==null?"UNKNOWN NOVA / KOORDINATEN":"UNKNOWN NOVA / WEGPUNKT ÄNDERN",12,16,NovaTheme.TEXT);
        if(editing!=null)g.text(font,font.plainSubstrByWidth("Bisher #"+editing.id()+": "+editing.name()+" · "+editing.dimension()+" · "+editing.x()+" "+editing.y()+" "+editing.z(),width-24),12,height-68,NovaTheme.MUTED);
        int top=height<260?36:48,step=Math.max(22,Math.min(30,(height-top-74)/5));
        for(int i=0;i<labels.length;i++)g.text(font,i==0?"Name":i==1?"Dimension":"Block "+"XYZ".charAt(i-2),12,top+i*step+6,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
