package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.WaypointBook;
import dev.unknownnova.core.features.combined.WaypointDerivations;
import dev.unknownnova.core.features.combined.WaypointExchange;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Original explicit coordinate tools. Immutable source; full separate review before append. */
final class WaypointToolsScreen extends Screen {
    private final Screen back;
    private final WaypointService service;
    private final WaypointBook.Point source;
    private final WaypointService.Context context;
    private final long revision;
    private WaypointDerivations.Kind kind=WaypointDerivations.Kind.COPY;
    private final String[] values={"","0","0","0"};
    private final String[] labels={"Name der neuen Kopie","Versatz X","Versatz Y","Versatz Z"};
    private boolean valid=true;
    private long generation;
    private Button prepare,geometry,sets;
    private String notice="Neue Kopie · Original und Ziel bleiben · nur Sitzung";
    WaypointToolsScreen(Screen back,WaypointService service,WaypointBook.Point source){
        super(Component.literal("Unknown Nova · Wegpunktwerkzeuge"));this.back=back;this.service=service;
        if(!service.book().point(source.id()).equals(source))throw new IllegalArgumentException("Quelle geändert");
        this.source=source;revision=service.book().revision();context=service.ready()?service.context():null;
    }
    private String mode(){return switch(kind){case COPY->"Aktion: Kopieren";case OFFSET->"Aktion: Versetzen";case DIMENSION->"Aktion: Dimension";};}
    private boolean sourceReady(){if(!service.accepts(context) || revision!=service.book().revision())valid=false;return valid;}
    private boolean callback(long captured){return captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive() && sourceReady();}
    @Override protected void init(){
        long captured=++generation;int top=height<260?48:60,step=Math.max(22,Math.min(28,(height-top-104)/3)),half=Math.max(1,(width-28)/2);
        addRenderableWidget(Button.builder(Component.literal(mode()),b->{
            if(captured!=generation || minecraft.gui.screen()!=this || !minecraft.isWindowActive())return;
            kind=WaypointDerivations.Kind.values()[(kind.ordinal()+1)%WaypointDerivations.Kind.values().length];notice=switch(kind){case COPY->"Neue Kopie · Original und Ziel bleiben · nur Sitzung";case OFFSET->"Ganzzahliger Versatz · Ergebnis muss in ±30000000 bleiben";case DIMENSION->"Nur Vanilla-X/Z 8:1 · Y bleibt · KEINE sichere Portalposition";};rebuildWidgets();
        }).bounds(12,top,half,20).build());
        geometry=addRenderableWidget(Button.builder(Component.literal("Geometrie …"),b->{if(callback(captured) && geometry==b)minecraft.gui.setScreen(new WaypointGeometryScreen(this,service,source));}).bounds(16+half,top,half,20).build());
        for(int i=0;i<values.length;i++){
            final int index=i;var box=addRenderableWidget(new EditBox(font,112,top+26+i*step,Math.max(1,width-124),20,Component.literal(labels[i])));
            box.setMaxLength(i==0?32:9);box.setValue(values[i]);box.setResponder(text->{if(captured==generation)values[index]=text;});
            box.setEditable(i==0 || kind==WaypointDerivations.Kind.OFFSET);box.active=i==0 || kind==WaypointDerivations.Kind.OFFSET;
        }
        prepare=addRenderableWidget(Button.builder(Component.literal("Ergebnis prüfen"),b->{
            if(!callback(captured) || prepare!=b)return;
            try{
                var book=service.book();var plan=switch(kind){
                    case COPY->WaypointDerivations.copy(book,source.id(),values[0]);
                    case OFFSET->WaypointDerivations.offset(book,source.id(),values[0],WaypointExchange.coordinateText(values[1]),WaypointExchange.coordinateText(values[2]),WaypointExchange.coordinateText(values[3]));
                    case DIMENSION->WaypointDerivations.dimension(book,source.id(),values[0]);
                };
                minecraft.gui.setScreen(ValueReviewScreen.waypointDerivation(this,service,context,plan));
            }catch(IllegalArgumentException invalid){notice="Name/Versatz/Dimension ungültig, doppelt oder Liste voll";}
        }).bounds(12,height-54,Math.max(1,(width-32)/3),20).build());
        int third=Math.max(1,(width-32)/3);
        sets=addRenderableWidget(Button.builder(Component.literal("Mengen …"),b->{if(callback(captured) && sets==b)minecraft.gui.setScreen(new WaypointSetScreen(this,service,source));}).bounds(16+third,height-54,third,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(20+2*third,height-54,third,20).build());guard();
    }
    private void guard(){if(!sourceReady())notice="Quelle/Liste/Welt geändert · Werkzeuge neu öffnen";if(prepare!=null)prepare.active=valid && minecraft.isWindowActive();if(geometry!=null)geometry.active=valid && minecraft.isWindowActive();if(sets!=null)sets.active=valid && minecraft.isWindowActive();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / WEGPUNKTWERKZEUGE",12,15,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Quelle #"+source.id()+": "+WaypointBook.clipboard(source),width-24),12,32,NovaTheme.MUTED);
        int top=height<260?48:60,step=Math.max(22,Math.min(28,(height-top-104)/3));
        for(int i=0;i<labels.length;i++)g.text(font,i==0?"Neuer Name":"Versatz "+"XYZ".charAt(i-1),12,top+32+i*step,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
