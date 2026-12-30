package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Frozen bounded point picker; choosing a reference never changes the book's active target. */
final class WaypointReferenceScreen extends Screen {
    private final WaypointGeometryScreen parent;
    private final List<WaypointBook.Point> captured;
    private int page;
    private long generation;
    WaypointReferenceScreen(WaypointGeometryScreen parent){
        super(Component.literal("Nova · Geometriereferenz"));this.parent=parent;captured=List.copyOf(parent.service().book().points());
    }
    WaypointGeometryScreen parent(){return parent;}
    private int rows(){return Math.max(1,Math.min(8,(height-114)/24));}
    private boolean callback(long stamp){return generation==stamp && minecraft.gui.screen()==this && minecraft.isWindowActive() && parent.sourceReady();}
    @Override protected void init(){
        long stamp=++generation;page=Math.max(0,Math.min(page,Math.max(0,(captured.size()-1)/rows())));
        for(int index=page*rows();index<Math.min(captured.size(),(page+1)*rows());index++){
            var point=captured.get(index);
            var row=addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth("#"+point.id()+" "+point.name()+" · "+point.dimension(),width-40)),b->{
                if(callback(stamp) && parent.acceptReference(this,point))minecraft.gui.setScreen(parent);
            }).bounds(12,54+(index%rows())*24,width-24,20).build());row.active=parent.sourceReady();
        }
        var previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(callback(stamp)){page--;rebuildWidgets();}}).bounds(12,height-46,36,20).build());previous.active=page>0 && parent.sourceReady();
        var next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if(callback(stamp)){page++;rebuildWidgets();}}).bounds(52,height-46,36,20).build());next.active=(page+1)*rows()<captured.size() && parent.sourceReady();
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->{if(generation==stamp && minecraft.gui.screen()==this)onClose();}).bounds(width-92,height-46,80,20).build());
    }
    @Override public void tick(){if(!parent.sourceReady())for(var child:children())if(child instanceof Button button && !button.getMessage().getString().equals("Zurück"))button.active=false;super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / REFERENZ WÄHLEN",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(parent.sourceReady()?"Erfasste Punkte · keine Zielwahländerung · Seite "+(page+1):"Quelle/Liste/Welt geändert · Geometrie neu öffnen",width-24),12,34,NovaTheme.MUTED);
        g.text(font,"Koordinaten/Welten nur aus eigener Sitzungsliste",12,height-62,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
