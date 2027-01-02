package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import dev.unknownnova.core.features.combined.WaypointGeometry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Manual coordinate arithmetic. Captured source/book/world, generation-guarded native callbacks. */
final class WaypointGeometryScreen extends Screen {
    private final Screen back;
    private final WaypointService service;
    private final WaypointBook.Point source;
    private final WaypointService.Context context;
    private final long revision;
    private WaypointGeometry.Kind kind;
    private WaypointBook.Point reference;
    private String name="",yaw="0",distance="16",spacing="16",notice="Koordinaten sichtbar · reine Arithmetik · keine Weltabfrage";
    private boolean valid=true;
    private long generation;
    private Button prepare,pick;
    WaypointGeometryScreen(Screen back,WaypointService service,WaypointBook.Point source){this(back,service,source,WaypointGeometry.Kind.MEASURE);}
    WaypointGeometryScreen(Screen back,WaypointService service,WaypointBook.Point source,WaypointGeometry.Kind kind){
        super(Component.literal("Nova · Wegpunktgeometrie"));
        if(kind==null||!service.book().point(source.id()).equals(source))throw new IllegalArgumentException("Geometriequelle geändert");
        this.back=back;this.service=service;this.source=source;this.kind=kind;revision=service.book().revision();context=service.ready()?service.context():null;
    }
    boolean sourceReady(){if(!service.accepts(context)||revision!=service.book().revision())valid=false;return valid;}
    WaypointService service(){return service;}
    boolean acceptReference(WaypointReferenceScreen picker,WaypointBook.Point point){
        if(minecraft.gui.screen()!=picker || picker.parent()!=this || !sourceReady() || !service.book().point(point.id()).equals(point))return false;
        reference=point;return true;
    }
    private boolean local(long captured){return captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    private boolean callback(long captured){return local(captured) && sourceReady();}
    private String[] labels(){return new String[]{"Neuer Name",kind==WaypointGeometry.Kind.GRID?"Raster1..512":"Gier0..359","Distanz0..4096"};}
    @Override protected void init(){
        long captured=++generation;int half=Math.max(1,(width-28)/2);
        addRenderableWidget(Button.builder(Component.literal("Modus: "+kind.title()),b->{if(!local(captured))return;kind=WaypointGeometry.Kind.values()[(kind.ordinal()+1)%WaypointGeometry.Kind.values().length];notice="Koordinaten sichtbar · reine Arithmetik · keine Weltabfrage";rebuildWidgets();}).bounds(12,54,half,20).build());
        pick=addRenderableWidget(Button.builder(Component.literal("Referenz wählen"),b->{if(callback(captured) && pick==b)minecraft.gui.setScreen(new WaypointReferenceScreen(this));}).bounds(16+half,54,half,20).build());
        var labels=labels();String[] values={name,kind==WaypointGeometry.Kind.GRID?spacing:yaw,distance};
        for(int i=0;i<3;i++){
            final int index=i;var box=addRenderableWidget(new EditBox(font,110,104+i*26,Math.max(1,width-122),20,Component.literal(labels[i])));
            box.setMaxLength(i==0?32:5);box.setValue(values[i]);box.setResponder(value->{if(!local(captured))return;if(index==0)name=value;else if(index==1){if(kind==WaypointGeometry.Kind.GRID)spacing=value;else yaw=value;}else distance=value;});
            boolean editable=i==0?kind.creating():i==1?kind==WaypointGeometry.Kind.RADIAL||kind==WaypointGeometry.Kind.GRID:kind==WaypointGeometry.Kind.RADIAL;box.active=editable;box.setEditable(editable);
        }
        prepare=addRenderableWidget(Button.builder(Component.literal("Geometrie prüfen"),b->{
            if(!callback(captured)||prepare!=b)return;
            try{
                WaypointBook.Origin origin=null;
                if(kind==WaypointGeometry.Kind.PROJECTION){var p=minecraft.player;origin=new WaypointBook.Origin(service.dimension(),p.getX(),p.getY(),p.getZ());}
                var plan=WaypointGeometry.prepare(service.book(),kind,source.id(),reference==null?null:reference.id(),name,kind==WaypointGeometry.Kind.RADIAL?integer(yaw):0,kind==WaypointGeometry.Kind.RADIAL?integer(distance):0,kind==WaypointGeometry.Kind.GRID?integer(spacing):1,origin);
                minecraft.gui.setScreen(ValueReviewScreen.waypointGeometry(this,service,context,plan));
            }catch(IllegalArgumentException invalid){notice="Name/Zahlen/Referenz ungültig, Dimension verschieden oder Liste voll";}
        }).bounds(12,height-50,half,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->{if(local(captured))onClose();}).bounds(16+half,height-50,half,20).build());guard();
    }
    private static int integer(String value){if(!value.matches("[0-9]{1,4}"))throw new IllegalArgumentException("Ganzzahl erforderlich");return Integer.parseInt(value);}
    private void guard(){boolean ready=sourceReady();if(!ready)notice="Quelle/Liste/Welt geändert · Geometrie neu öffnen";if(prepare!=null)prepare.active=ready && minecraft.isWindowActive() && (!kind.reference()||reference!=null);if(pick!=null)pick.active=ready && kind.reference() && minecraft.isWindowActive();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / WEGPUNKTGEOMETRIE",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Quelle #"+source.id()+": "+WaypointBook.clipboard(source),width-24),12,34,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(reference==null?"Referenz: noch keine (nur bei Paarwerkzeugen nötig)":"Referenz #"+reference.id()+": "+WaypointBook.clipboard(reference),width-24),12,82,NovaTheme.MUTED);
        var labels=labels();for(int i=0;i<3;i++)g.text(font,font.plainSubstrByWidth(labels[i],94),12,110+i*26,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
