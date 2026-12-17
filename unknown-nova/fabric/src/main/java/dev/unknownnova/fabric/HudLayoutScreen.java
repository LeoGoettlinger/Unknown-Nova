package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.HudPlacement;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Original multi-card editor; only existing X/Y settings, no runtime samples, new module or auto-save.
 * Representative sample data are explicit. Completed edits remain in session; unfinished edits never
 * touch settings. Back/Escape/removal/resize/focus loss/selection change discard the pending gesture.
 */
final class HudLayoutScreen extends Screen {
    static final List<String> IDS=List.of("world-info","status-hud","tnt-timer","break-progress");
    private final Screen back;
    private final List<Card> cards;
    private final Deque<Change> undo=new ArrayDeque<>();
    private int selected;
    private String notice="Musterwerte · keine Aktivierung · Profile separat speichern";
    private record Card(String id,String title,Setting<Double> x,Setting<Double> y,List<String> sample){}
    private record Change(Card card,double beforeX,double beforeY,double afterX,double afterY){}
    private Button selector;
    private HudPlacement drag;
    private double beforeX,beforeY;
    @SuppressWarnings("unchecked")
    private static Setting<Double> position(ModuleDefinition definition,String id){
        var setting=definition.settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow();
        if(!(setting.value() instanceof Double))throw new IllegalArgumentException("HUD position type");
        return (Setting<Double>)setting;
    }
    HudLayoutScreen(Screen back,ModuleRegistry modules){
        super(Component.literal("Unknown Nova · HUD Layout"));this.back=back;
        var result=new ArrayList<Card>();
        for(String id:IDS){
            var d=modules.definitions().stream().filter(def->def.id().equals(id)).findFirst().orElseThrow();
            var sample=switch(id){
                case "world-info"->List.of("NOVA / WORLD INFO · MUSTER","XYZ 128 / 64 / -32","Blick: Norden · 180°","Biom: minecraft:plains");
                case "status-hud"->List.of("NOVA / STATUS · MUSTER","Leben 20.0 / 20.0 · Abs. 0.0","Hunger 20 / 20 · Sättigung 5.0","Rüstung: 0","Haupthand: 85 % Haltbarkeit","Effekt II · 1:30");
                case "tnt-timer"->List.of("NOVA / TNT · MUSTER","12 m · 80 Ticks (~4.0 s)","Keine echte Zündzeit in Vorschau");
                default->List.of("NOVA / ABBAU · MUSTER","40–49 % · lokal");
            };
            result.add(new Card(id,d.title(),position(d,"hud-x"),position(d,"hud-y"),sample));
        }
        cards=List.copyOf(result);
    }
    private Card card(){return cards.get(selected);}
    private HudPlacement placement(Card c){return new HudPlacement(c.x,c.y,HudCards.width(font,c.sample,c.id.equals("world-info")),HudCards.height(c.sample));}
    private HudRules.Panel bounds(Card c){return c==card() && drag!=null?drag.layout(width,height):placement(c).layout(width,height);}
    HudRules.Panel selectedBounds(){return bounds(card());}
    private void cancel(){if(drag!=null)drag.cancel();drag=null;}
    @Override protected void init(){
        cancel();int buttonWidth=Math.max(1,Math.min(148,(width-20)/2));
        selector=addRenderableWidget(Button.builder(Component.literal("Anzeige: "+card().title),b->{cancel();selected=(selected+1)%cards.size();rebuildWidgets();}).bounds(6,6,buttonWidth,20).build());
        addRenderableWidget(Button.builder(Component.literal("Rückgängig"),b->undo()).bounds(width-buttonWidth-6,6,buttonWidth,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zentrieren"),b->{cancel();var c=card();double x=c.x.value(),y=c.y.value();c.x.set(50d);c.y.set(50d);remember(c,x,y);}).bounds(6,30,buttonWidth,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-buttonWidth-6,30,buttonWidth,20).build());
    }
    private void remember(Card c,double x,double y){
        if(x==c.x.value() && y==c.y.value())return;
        if(undo.size()==64)undo.removeFirst();undo.addLast(new Change(c,x,y,c.x.value(),c.y.value()));
        notice="Position übernommen · nur Sitzung · Profil ausdrücklich speichern";
    }
    private void undo(){
        cancel();if(undo.isEmpty()){notice="Keine Layoutänderung dieser Ansicht vorhanden";return;}
        var change=undo.removeLast();
        // Do not overwrite settings modified elsewhere since our edit.
        if(change.card.x.value()!=change.afterX || change.card.y.value()!=change.afterY){notice="Zwischenzeitlich geändert · Rücknahme verworfen";return;}
        change.card.x.validate(change.beforeX);change.card.y.validate(change.beforeY);
        change.card.x.set(change.beforeX);change.card.y.set(change.beforeY);notice="Letzte abgeschlossene Positionsänderung zurückgenommen";
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){
        if(super.mouseClicked(event,doubled))return true; // toolbar wins over overlapping cards
        if(event.button()!=0 || event.y()<54 || event.y()>=height-28)return false;
        cancel();
        // Selected card is drawn last, then remaining cards in reverse draw order.
        var order=new ArrayList<Integer>();order.add(selected);for(int i=cards.size()-1;i>=0;i--)if(i!=selected)order.add(i);
        for(int index:order){
            var c=cards.get(index);var candidate=placement(c);
            if(candidate.begin(width,height,event.x(),event.y())){selected=index;selector.setMessage(Component.literal("Anzeige: "+c.title));beforeX=c.x.value();beforeY=c.y.value();drag=candidate;return true;}
        }
        return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(!minecraft.isWindowActive()){cancel();return false;}
        if(event.button()==0 && drag!=null)return drag.move(width,height,event.x(),event.y(),event.hasShiftDown());
        return super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(!minecraft.isWindowActive()){cancel();return false;}
        if(event.button()==0 && drag!=null){var c=card();boolean handled=drag.finish(width,height,event.x(),event.y(),event.hasShiftDown());drag=null;if(handled)remember(c,beforeX,beforeY);return handled;}
        return super.mouseReleased(event);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(!event.hasControlDown() && !event.hasAltDown() && (event.isLeft()||event.isRight()||event.isUp()||event.isDown())){
            if(drag==null){var c=card();double x=c.x.value(),y=c.y.value();int step=event.hasShiftDown()?10:1;placement(c).nudge(width,height,event.isLeft()?-step:event.isRight()?step:0,event.isUp()?-step:event.isDown()?step:0);remember(c,x,y);}return true;
        }
        return super.keyPressed(event);
    }
    @Override public void tick(){if(!minecraft.isWindowActive())cancel();super.tick();}
    @Override public void removed(){cancel();super.removed();}
    @Override public void onClose(){cancel();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!minecraft.isWindowActive())cancel();
        g.fill(0,0,width,height,0xe00e0d15);
        for(var c:cards)if(c!=card())HudCards.draw(g,font,bounds(c),c.sample,c.id.equals("world-info"));
        var b=bounds(card());HudCards.draw(g,font,b,card().sample,card().id.equals("world-info"));
        int color=drag==null?NovaTheme.ACCENT:NovaTheme.TEXT;
        g.fill(b.x(),b.y(),b.x()+b.width(),b.y()+1,color);g.fill(b.x(),b.y()+b.height()-1,b.x()+b.width(),b.y()+b.height(),color);
        g.fill(b.x(),b.y(),b.x()+1,b.y()+b.height(),color);g.fill(b.x()+b.width()-1,b.y(),b.x()+b.width(),b.y()+b.height(),color);
        g.fill(0,0,width,54,0xf21f162b);g.fill(0,height-28,width,height,0xf21f162b);
        g.text(font,font.plainSubstrByWidth("NOVA / "+card().title+" · MUSTER · Pfeile 1px / Shift 10px · Shift-Ziehen: Rand/Mitte",Math.max(1,width-12)),6,height-24,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(notice,Math.max(1,width-12)),6,height-12,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
