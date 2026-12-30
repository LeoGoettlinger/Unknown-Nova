package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import dev.unknownnova.core.features.combined.WaypointSetAnalysis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** Six frozen, read-only book analyses. Captured source chooses dimension, never selection/order. */
final class WaypointSetScreen extends Screen {
    private final Screen back;
    private final WaypointService service;
    private final WaypointService.Context context;
    private final long revision;
    private final WaypointSetAnalysis.Snapshot snapshot;
    private final List<Button> actions=new ArrayList<>();
    private long generation;
    private boolean valid=true;
    WaypointSetScreen(Screen back,WaypointService service,WaypointBook.Point source){
        super(Component.literal("Nova · Wegpunktmengen"));this.back=back;this.service=service;
        if(!service.book().point(source.id()).equals(source))throw new IllegalArgumentException("Analysequelle geändert");
        revision=service.book().revision();context=service.ready()?service.context():null;
        snapshot=new WaypointSetAnalysis.Snapshot(service.book().points(),source.dimension());
    }
    private boolean ready(){if(!service.accepts(context)||revision!=service.book().revision())valid=false;return valid;}
    private boolean local(long captured){return captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    @Override protected void init(){
        long captured=++generation;actions.clear();int half=Math.max(1,(width-28)/2);
        for(var kind:WaypointSetAnalysis.Kind.values()){
            int index=kind.ordinal();actions.add(addRenderableWidget(Button.builder(Component.literal(kind.title()),b->{
                if(!local(captured))return;guard();if(ready())minecraft.gui.setScreen(ValueReviewScreen.waypointSet(this,snapshot,kind));
            }).bounds(12+(index%2)*(half+4),76+(index/2)*30,half,20).build()));
        }
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->{if(local(captured))onClose();}).bounds(12,height-32,width-24,20).build());guard();
    }
    private void guard(){boolean active=ready() && minecraft.isWindowActive();for(var button:actions)button.active=active;}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / WEGPUNKTMENGEN",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(snapshot.dimension()+" · "+snapshot.points().size()+" / "+snapshot.all().size()+" Punkte",width-24),12,36,NovaTheme.MUTED);
        g.text(font,"Nur lesen · kein Export oder Zielwechsel",12,54,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(valid?"Erfasste Speicherfolge · keine Route/Terrainprüfung":"Liste/Welt geändert · Mengen neu öffnen",width-24),12,height-52,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
