package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import dev.unknownnova.core.features.combined.WaypointExchange;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Bounded captured clipboard exchange. A second click confirms append or clipboard overwrite.
 * Nothing persisted/shared remotely. Import/export retain existing points; dimension cleanup
 * deletes only a separately captured/revision-bound list after explicit destructive confirmation.
 */
final class WaypointTransferScreen extends Screen {
    private final Screen back;private final WaypointService service;
    private WaypointBook.Import pending;
    private WaypointBook.Removal removal;
    private WaypointService.Context context;
    private String export;
    private long revision=-1;
    private List<WaypointBook.Draft> preview=List.of();
    private int page;
    private Button confirm,previous,next,importButton,exportButton,clearButton;
    private String notice="Koordinaten privat · nur Nova-Text · Anhängen, nie ersetzen · nur Sitzung";
    WaypointTransferScreen(Screen back,WaypointService service){super(Component.literal("Unknown Nova · Wegpunkttransfer"));this.back=back;this.service=service;}
    private int rows(){return Math.max(1,Math.min(8,(height-158)/28));}
    private boolean ready(){return service.ready() && minecraft.isWindowActive();}
    private void discard(){pending=null;removal=null;context=null;export=null;revision=-1;preview=List.of();page=0;if(confirm!=null){confirm.active=false;confirm.setMessage(Component.literal("Bestätigen"));}}
    private void paging(){page=Math.max(0,Math.min(page,Math.max(0,(preview.size()-1)/rows())));previous.active=page>0;next.active=(page+1)*rows()<preview.size();}
    @Override protected void init(){
        discard();int half=Math.max(1,(width-32)/3);
        importButton=addRenderableWidget(Button.builder(Component.literal("Import prüfen"),b->{
            discard();if(!ready())return;
            try{var captured=WaypointExchange.decode(minecraft.keyboardHandler.getClipboard());pending=service.book().prepareImport(captured);context=service.context();preview=pending.points();revision=service.book().revision();confirm.active=true;notice=preview.size()+" Punkte geprüft · nur nach Bestätigung anhängen";}
            catch(IllegalArgumentException invalid){notice="Ungültig/doppelt/voll · 1–64 Nova-Punkte, max. 32 KiB UTF-8";}
            paging();
        }).bounds(12,36,half,20).build());
        exportButton=addRenderableWidget(Button.builder(Component.literal("Export prüfen"),b->{
            discard();if(!ready())return;
            try{export=WaypointExchange.encode(service.book().points());context=service.context();preview=WaypointExchange.decode(export);revision=service.book().revision();confirm.active=true;notice="Alle "+preview.size()+" Punkte inkl. anderer Dimensionen · Clipboard ersetzen bestätigen";}
            catch(IllegalArgumentException invalid){notice="Keine exportierbaren Sitzungspunkte";}paging();
        }).bounds(16+half,36,half,20).build());
        clearButton=addRenderableWidget(Button.builder(Component.literal("Dimension leeren"),b->{
            discard();if(!ready())return;
            try{removal=service.book().prepareRemoval(service.dimension());context=service.context();revision=service.book().revision();
                preview=removal.points().stream().map(p->new WaypointBook.Draft(p.name(),p.dimension(),p.x(),p.y(),p.z())).toList();
                confirm.setMessage(Component.literal("Löschen bestätigen"));confirm.active=true;notice="LÖSCHEN: "+preview.size()+" Punkte · "+removal.dimension()+" · auch ausgeblendete";
            }catch(IllegalArgumentException invalid){notice="Keine Punkte in dieser Dimension · nichts gelöscht";}paging();
        }).bounds(20+2*half,36,half,20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;paging();}).bounds(12,height-82,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;paging();}).bounds(52,height-82,36,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            if(!ready() || !service.accepts(context) || revision!=service.book().revision()){discard();notice="Sitzung/Liste geändert · erneut prüfen";paging();return;}
            var staged=pending;var deleting=removal;String text=export;discard(); // one-shot, before any mutation
            try{if(deleting!=null){notice=service.book().remove(deleting)?"Erfasste Dimensionspunkte gelöscht · andere bleiben unverändert":"Löschvorschau veraltet · nichts gelöscht";}
                else if(text!=null){minecraft.keyboardHandler.setClipboard(text);notice="Nova-Koordinaten lokal kopiert · nicht gespeichert/gesendet";}
                else if(staged!=null)notice=service.book().append(staged)?"Punkte angehängt · Ziel und bestehende Punkte unverändert":"Vorschau veraltet · nichts angehängt";
            }catch(IllegalArgumentException invalid){notice="Übernahme abgelehnt · nichts ersetzt";}paging();
        }).bounds(12,height-54,Math.max(1,width-116),20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());confirm.active=false;paging();guard();
    }
    private void guard(){if((pending!=null || removal!=null || export!=null) && (!ready() || !service.accepts(context) || revision!=service.book().revision())){discard();notice="Vorschau verworfen · erneut prüfen";paging();}if(importButton!=null){importButton.active=service.ready();exportButton.active=service.ready() && !service.book().points().isEmpty();clearButton.active=service.ready() && !service.book().filter("",service.dimension()).isEmpty();}}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,removal==null?"UNKNOWN NOVA / WEGPUNKTTRANSFER":"UNKNOWN NOVA / DIMENSION LÖSCHEN",12,16,NovaTheme.TEXT);
        for(int i=page*rows();i<Math.min(preview.size(),(page+1)*rows());i++){
            var p=preview.get(i);int y=68+(i%rows())*28;
            g.text(font,font.plainSubstrByWidth(p.name()+" · "+p.dimension(),width-24),12,y,NovaTheme.TEXT);
            g.text(font,p.x()+" "+p.y()+" "+p.z(),12,y+11,NovaTheme.MUTED);
        }
        g.text(font,preview.size()+" / 64 · Seite "+(page+1),100,height-76,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
