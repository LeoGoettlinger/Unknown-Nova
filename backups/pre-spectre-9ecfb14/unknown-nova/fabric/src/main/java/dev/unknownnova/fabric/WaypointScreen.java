package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Own session waypoint UI. Every mutation/clipboard action is an explicit button press.
 * Stable IDs captured per row, revision-bound delete preview; never index-based destructive actions.
 */
final class WaypointScreen extends Screen {
    private final Screen back;
    private final WaypointService service;
    private final WaypointBook book;
    private int page;
    private boolean onlyDimension;
    private WaypointBook.Order order=WaypointBook.Order.CREATED;
    private String name="",query="",notice="Nur Sitzung · Disconnect leert Punkte · Koordinaten sichtbar";
    private String shownDimension="";
    private long shownRevision=-1,pendingRevision=-1,pendingId=-1;
    private EditBox label,filter;
    private Button mark,rename,off,copy,remove,confirm,previous,next,dimension,sort,edit,tools;
    private final List<Button> rowButtons=new ArrayList<>();
    WaypointScreen(Screen back,WaypointService service){super(Component.literal("Unknown Nova · Wegpunkte"));this.back=back;this.service=service;this.book=service.book();}
    private int rows(){return Math.max(1,Math.min(8,(height-206)/28));}
    private void discard(){pendingId=-1;pendingRevision=-1;if(confirm!=null)confirm.active=false;}
    @Override protected void init(){
        discard();rowButtons.clear();int third=Math.max(1,(width-32)/3);
        label=addRenderableWidget(new EditBox(font,12,32,width-24,20,Component.literal("Wegpunktname")));
        label.setMaxLength(32);label.setValue(name);label.setHint(Component.literal("Name (max. 32) · dann Hier markieren"));label.setResponder(value->{name=value;discard();});
        mark=addRenderableWidget(Button.builder(Component.literal("Hier markieren"),b->{
            discard();try{service.mark(name);label.setValue("");notice="Aktueller Block markiert und als Ziel gewählt. World Info separat einschalten.";}catch(IllegalArgumentException invalid){notice=invalid.getMessage();}refresh();
        }).bounds(12,56,third,20).build());
        rename=addRenderableWidget(Button.builder(Component.literal("Umbenennen"),b->{
            discard();book.selected().ifPresent(point->{try{book.rename(point.id(),name);notice="Name geändert, Koordinaten unverändert";}catch(IllegalArgumentException invalid){notice=invalid.getMessage();}});refresh();
        }).bounds(16+third,56,third,20).build());
        off=addRenderableWidget(Button.builder(Component.literal("Ziel aus"),b->{discard();book.unselect();refresh();}).bounds(20+2*third,56,third,20).build());
        filter=addRenderableWidget(new EditBox(font,12,82,Math.max(1,width-284),20,Component.literal("Wegpunkte filtern")));
        filter.setMaxLength(64);filter.setValue(query);filter.setHint(Component.literal("Name / Dimension / Koordinaten"));filter.setResponder(value->{query=value;page=0;discard();refresh();});
        dimension=addRenderableWidget(Button.builder(Component.literal(onlyDimension?"Dimension: hier":"Dimension: alle"),b->{onlyDimension=!onlyDimension;page=0;discard();dimension.setMessage(Component.literal(onlyDimension?"Dimension: hier":"Dimension: alle"));refresh();}).bounds(width-268,82,124,20).build());
        sort=addRenderableWidget(Button.builder(Component.literal(sortLabel()),b->{order=WaypointBook.Order.values()[(order.ordinal()+1)%WaypointBook.Order.values().length];page=0;discard();refresh();}).bounds(width-140,82,128,20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{discard();page--;refresh();}).bounds(12,height-88,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{discard();page++;refresh();}).bounds(52,height-88,36,20).build());
        copy=addRenderableWidget(Button.builder(Component.literal("Ziel kopieren"),b->{discard();book.selected().ifPresent(point->{minecraft.keyboardHandler.setClipboard(WaypointBook.clipboard(point));notice="Ziel ausdrücklich lokal kopiert, kein Chat-/Teleportbefehl gesendet";});}).bounds(96,height-88,width-108,20).build());
        remove=addRenderableWidget(Button.builder(Component.literal("Ziel löschen …"),b->{book.selected().ifPresent(point->{pendingId=point.id();pendingRevision=book.revision();confirm.active=true;notice="Löschen separat bestätigen: "+point.name();});}).bounds(12,height-62,third,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            if(pendingId>=0 && service.ready() && minecraft.isWindowActive())notice=book.remove(pendingId,pendingRevision)?"Wegpunkt gelöscht":"Zwischenzeitlich geändert; nichts gelöscht";
            discard();refresh();
        }).bounds(16+third,height-62,third,20).build());confirm.active=false;
        tools=addRenderableWidget(Button.builder(Component.literal("Werkzeuge"),b->{
            if(tools!=b || minecraft.gui.screen()!=this || !minecraft.isWindowActive() || !service.ready())return;
            discard();book.selected().ifPresent(point->minecraft.gui.setScreen(new WaypointToolsScreen(this,service,point)));
        }).bounds(20+2*third,height-62,third,20).build());
        int nav=Math.max(1,(width-124)/3);
        addRenderableWidget(Button.builder(Component.literal("Koordinaten"),b->minecraft.gui.setScreen(new WaypointEntryScreen(this,service))).bounds(12,height-26,nav,20).build());
        addRenderableWidget(Button.builder(Component.literal("Transfer"),b->minecraft.gui.setScreen(new WaypointTransferScreen(this,service))).bounds(16+nav,height-26,nav,20).build());
        edit=addRenderableWidget(Button.builder(Component.literal("Ziel bearbeiten"),b->{discard();book.selected().ifPresent(point->minecraft.gui.setScreen(WaypointEntryScreen.edit(this,service,point)));}).bounds(20+2*nav,height-26,nav,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-26,80,20).build());
        refresh();setInitialFocus(label);
    }
    private String sortLabel(){return switch(order){case CREATED->"Sort: Erstellung";case NAME->"Sort: Name";case NEAREST->"Sort: Entfernung";};}
    private void refresh(){
        if(filter==null || next==null || confirm==null)return;
        for(var button:rowButtons)removeWidget(button);rowButtons.clear();
        boolean ready=service.ready();String dim=service.dimension();
        // Rebuild only on explicit list actions/book/dimension changes, not every player movement.
        // A moving origin must not silently move a row out from under a pending pointer click.
        WaypointBook.Origin origin=null;
        if(ready){var p=minecraft.player;try{origin=new WaypointBook.Origin(dim,p.getX(),p.getY(),p.getZ());}catch(IllegalArgumentException invalid){/* keep a deterministic name order */}}
        var effective=order==WaypointBook.Order.NEAREST && origin==null?WaypointBook.Order.NAME:order;
        List<WaypointBook.Point> entries=onlyDimension && !ready?List.of():book.view(query,onlyDimension?dim:null,effective,origin);
        sort.setMessage(Component.literal(sortLabel()));
        if(order==WaypointBook.Order.NEAREST)notice="Entfernung: XYZ in dieser Dimension · Stand beim Listenaufbau · fremde zuletzt";
        page=Math.max(0,Math.min(page,Math.max(0,(entries.size()-1)/rows())));
        for(int index=page*rows();index<Math.min(entries.size(),(page+1)*rows());index++){
            var point=entries.get(index);boolean selected=book.selected().map(p->p.id()==point.id()).orElse(false);
            String text=(selected?"▶ ":"")+point.name()+" · "+point.dimension()+" · "+point.x()+" "+point.y()+" "+point.z();
            var button=Button.builder(Component.literal(font.plainSubstrByWidth(text,Math.max(1,width-40))),b->{
                discard();try{book.select(point.id());notice="Ziel gewählt; World Info zeigt Richtung/Distanz nur bei bewusster Aktivierung";}catch(IllegalArgumentException invalid){notice=invalid.getMessage();}refresh();
            }).bounds(12,110+(index%rows())*28,width-24,24).build();button.active=ready;rowButtons.add(addRenderableWidget(button));
        }
        mark.active=ready;boolean selected=book.selected().isPresent() && ready;
        rename.active=selected;edit.active=selected;tools.active=selected;off.active=selected;copy.active=selected;remove.active=selected;
        previous.active=page>0;next.active=(page+1)*rows()<entries.size();
        shownRevision=book.revision();shownDimension=dim;
    }
    @Override public void tick(){
        if(pendingId>=0 && (!minecraft.isWindowActive() || pendingRevision!=book.revision() || !service.ready()))discard();
        if(shownRevision!=book.revision() || !shownDimension.equals(service.dimension())){discard();refresh();}
        super.tick();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(pendingId>=0 && (!minecraft.isWindowActive() || pendingRevision!=book.revision() || !service.ready()))discard();
        if(shownRevision!=book.revision() || !shownDimension.equals(service.dimension())){discard();refresh();}
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / WEGPUNKTE",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(book.points().size()+" / 64 · Seite "+(page+1)+" · "+(service.ready()?service.dimension():"keine Welt"),width-24),12,height-101,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-37,NovaTheme.MUTED);

        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
