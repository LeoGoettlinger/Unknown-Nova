package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.timers.ProgressStyle;
import dev.unknownnova.core.features.combined.HudPlacement;
import dev.unknownnova.core.features.combined.HudRules;
import dev.unknownnova.core.features.combined.AdventureHudRules;
import dev.unknownnova.core.features.combined.AdventureTools;
import dev.unknownnova.core.features.combined.FieldHudRules;
import dev.unknownnova.core.features.combined.ItemHudRules;
import dev.unknownnova.core.features.combined.SurvivalHudRules;
import dev.unknownnova.core.features.combined.UtilityHudPreview;
import dev.unknownnova.core.features.combined.HudLayoutTools;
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
    static final List<String> IDS=java.util.stream.Stream.concat(List.of("world-info","status-hud","tnt-timer","break-progress","progress-timers","sound-detector").stream(),java.util.stream.Stream.concat(UtilityHudPreview.IDS.stream(),java.util.stream.Stream.concat(AdventureHudModules.IDS.stream(),java.util.stream.Stream.concat(FieldHudModules.IDS.stream(),java.util.stream.Stream.concat(ItemHudModules.IDS.stream(),SurvivalHudModules.IDS.stream()))))).toList();
    private final Screen back;
    private final List<Card> cards;
    private final ModuleRegistry modules;
    private final HudLayoutTools tools;
    private boolean selectedOnly;
    private int selected;
    private String notice="Musterwerte · keine Aktivierung · Profile separat speichern";
    private record Card(String id,String title,Setting<Double> x,Setting<Double> y,List<String> sample,Setting<Integer> scale,Setting<Integer> palette,Setting<Integer> opacity,List<Setting<?>> presentation){}
    private Button selector;
    private HudPlacement drag;
    private int grid; // Local editor preferences only, never profile settings.
    private boolean cardSnap;
    private List<HudRules.Panel> anchors=List.of();
    private List<HudRules.Panel> otherBounds(){var result=new ArrayList<HudRules.Panel>();for(var c:cards)if(c!=card() && visible(c))result.add(placement(c).layout(width,height));return List.copyOf(result);}
    private List<Long> anchorScaleRevisions=List.of();
    private List<Long> scaleRevisions(){return cards.stream().map(c->c.scale==null?-1L:c.scale.revision()).toList();}
    private List<Long> selectedPresentation=List.of();
    private List<List<Long>> anchorRevisions=List.of();
    private static List<Long> revisions(Card c){return c.presentation.stream().map(Setting::revision).toList();}
    private List<List<Long>> geometryRevisions(){return cards.stream().map(c->{var r=new ArrayList<Long>();r.add(c.x.revision());r.add(c.y.revision());r.addAll(revisions(c));return List.copyOf(r);}).toList();}
    private long dragScaleRevision=-1;
    private boolean stableTargets(){
        if(drag!=null && !selectedPresentation.equals(revisions(card()))){cancel();notice="Karteneinstellungen verändert · Bewegung verworfen";return false;}
        if(cardSnap && drag!=null && !anchorRevisions.equals(geometryRevisions())){cancel();notice="Kartenrevision verändert · Bewegung verworfen";return false;}
        if(drag!=null && card().scale!=null && card().scale.revision()!=dragScaleRevision){cancel();notice="HUD-Größe verändert · Bewegung verworfen";return false;}if(cardSnap && (!anchors.equals(otherBounds()) || !anchorScaleRevisions.equals(scaleRevisions()))){cancel();notice="Andere Karte verändert · Bewegung verworfen";return false;}return true;}
    Double guideX(){return drag==null?null:drag.guideX();}Double guideY(){return drag==null?null:drag.guideY();}
    @SuppressWarnings("unchecked")
    private static Setting<Double> position(ModuleDefinition definition,String id){
        var setting=definition.settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow();
        if(!(setting.value() instanceof Double))throw new IllegalArgumentException("HUD position type");
        return (Setting<Double>)setting;
    }
    @SuppressWarnings("unchecked") private static Setting<Integer> appearance(ModuleDefinition definition,String id){
        var setting=definition.settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow();if(!(setting.value() instanceof Integer))throw new IllegalArgumentException("HUD appearance type");return (Setting<Integer>)setting;
    }
    private static ProgressStyle.Style style(Card c){return new ProgressStyle.Style(c.scale.value(),c.palette.value(),c.opacity.value());}
    HudLayoutScreen(Screen back,ModuleRegistry modules){
        super(Component.literal("Unknown Nova · HUD Layout"));this.back=back;this.modules=modules;
        var result=new ArrayList<Card>();
        for(String id:IDS){
            var d=modules.definitions().stream().filter(def->def.id().equals(id)).findFirst().orElseThrow();
            var sample=switch(id){
                case "world-info"->List.of("NOVA / WORLD INFO · MUSTER","XYZ 128 / 64 / -32","Blick: Norden · 180°","Biom: minecraft:plains");
                case "status-hud"->List.of("NOVA / STATUS · MUSTER","Leben 20.0 / 20.0 · Abs. 0.0","Hunger 20 / 20 · Sättigung 5.0","Rüstung: 0","Haupthand: 85 % Haltbarkeit","Effekt II · 1:30");
                case "tnt-timer"->List.of("NOVA / TNT · MUSTER","12 m · 80 Ticks (~4.0 s)","Keine echte Zündzeit in Vorschau");
                case "progress-timers"->List.of("NOVA / PROGRESS · MUSTER");
                case "sound-detector"->List.of("NOVA / SOUND · MUSTER","minecraft:block.chest.open","12 m · rechts · 128 64 -32");
                default->List.of("NOVA / ABBAU · MUSTER","40–49 % · lokal");
            };
            result.add(new Card(id,d.title(),position(d,id.equals("sound-detector")?"x-percent":"hud-x"),position(d,id.equals("sound-detector")?"y-percent":"hud-y"),sample,id.equals("progress-timers")?appearance(d,"hud-scale"):null,id.equals("progress-timers")?appearance(d,"hud-palette"):null,id.equals("progress-timers")?appearance(d,"hud-opacity"):null,d.settings().stream().filter(v->!v.id().equals("hud-x") && !v.id().equals("hud-y") && !v.id().equals("x-percent") && !v.id().equals("y-percent")).toList()));
        }
        cards=List.copyOf(result);tools=new HudLayoutTools(cards.stream().map(c->new HudLayoutTools.Point(c.id,c.title,c.x,c.y)).toList());
    }
    HudLayoutTools tools(){return tools;}
    ModuleRegistry modules(){return modules;}
    ModuleDefinition selectedDefinition(){return modules.definitions().stream().filter(d->d.id().equals(selectedId())).findFirst().orElseThrow();}
    void select(String id){cancel();for(int i=0;i<cards.size();i++)if(cards.get(i).id.equals(id)){selected=i;return;}throw new IllegalArgumentException("Unknown card");}
    boolean selectedOnly(){return selectedOnly;}
    void toggleFocus(){cancel();selectedOnly=!selectedOnly;notice=selectedOnly?"Nur Auswahl · versteckte Muster sind keine Snapziele":"Alle "+cards.size()+" Muster · keine Kollisionsvermeidung";}
    private boolean visible(Card c){return !selectedOnly || c==card();}
    List<String> visibleIds(){return cards.stream().filter(this::visible).map(Card::id).toList();}
    boolean redoEdit(){cancel();boolean changed=tools.redo();notice=changed?"Positionsänderung wiederhergestellt":"Keine gültige Wiederholung";return changed;}
    private Card card(){return cards.get(selected);}
    private static boolean flag(Card c,String id,boolean fallback){return c.presentation.stream().filter(s->s.id().equals(id)).map(s->(Boolean)s.value()).findFirst().orElse(fallback);}
    private static int number(Card c,String id,int fallback){return c.presentation.stream().filter(s->s.id().equals(id)).map(s->(Integer)s.value()).findFirst().orElse(fallback);}
    private static boolean utility(Card c){return UtilityHudPreview.IDS.contains(c.id);}
    private static List<String> sample(Card c){
        if(SurvivalHudModules.IDS.contains(c.id)){
            var lines=new ArrayList<String>();lines.add("NOVA / "+c.title.toUpperCase(Locale.ROOT)+" · MUSTER");
            String option=switch(c.id){case "armor-condition"->"warning-percent";case "air-supply"->"bubbles";case "effect-timers"->"rows";case "heading-hud"->"vector";case "recovery-position"->"horizontal";default->"threshold-percent";};
            lines.addAll(SurvivalHudRules.sample(c.id,(c.id.equals("air-supply")||c.id.equals("heading-hud")||c.id.equals("recovery-position")) && flag(c,option,false),c.id.equals("armor-condition")||c.id.equals("effect-timers")||c.id.equals("attack-cooldown")?number(c,option,3):3));return List.copyOf(lines);
        }
        if(ItemHudModules.IDS.contains(c.id)){
            var lines=new ArrayList<String>();lines.add("NOVA / "+c.title.toUpperCase(Locale.ROOT)+" · MUSTER");
            String option=switch(c.id){case "food-info"->"saturation";case "container-summary"->"show-types";case "ammo-reserve"->"offhand";case "item-use-hud"->"remaining";case "chunk-position"->"region";default->"unused";};
            lines.addAll(ItemHudRules.sample(c.id,flag(c,option,false),number(c,"rows",3)));return List.copyOf(lines);
        }
        if(FieldHudModules.IDS.contains(c.id)){
            var lines=new ArrayList<String>();lines.add("NOVA / "+c.title.toUpperCase(Locale.ROOT)+" · MUSTER");
            switch(c.id){
                case "target-hud"->lines.addAll(FieldHudRules.target("minecraft:pig",2.5,10d,10d,flag(c,"health",true)));
                case "held-cooldowns"->{lines.add(FieldHudRules.cooldown("Haupthand",.5));if(flag(c,"offhand",false))lines.add(FieldHudRules.cooldown("Nebenhand",.2));lines.add("Nur Clientsignal · keine Serverbereitschaft");}
                case "fall-monitor"->lines.addAll(FieldHudRules.fall(5,-.3,false,false,false,number(c,"warning-blocks",0)));
                case "glide-hud"->lines.addAll(FieldHudRules.glide(.4,-.1,.2,10,flag(c,"ratio",false)));
                case "inventory-delta"->{lines.add("1 beobachtetes Änderungsintervall · "+(flag(c,"hotbar",true)?"36 Slots":"27 Slots"));lines.add("+4 minecraft:stone");lines.add("Keine Pickup-/Verbrauchszuordnung");}
                case "fishing-hud"->lines.addAll(FieldHudRules.fishing(5,40,true,flag(c,"details",false)));
                default->throw new IllegalStateException("Unknown field preview");
            }
            if(flag(c,"session-summary",false))lines.add("Sitzung: MUSTER · keine Live-Beobachtung");
            return List.copyOf(lines);
        }
        if(AdventureHudModules.IDS.contains(c.id)){
            var lines=new ArrayList<String>();lines.add("NOVA / "+c.title.toUpperCase(Locale.ROOT)+" · MUSTER");
            switch(c.id){
                case "item-counter"->{lines.add("Item-Auswahl "+number(c,"item-index",0)+" · fiktiv");lines.add("Gesamt "+(flag(c,"include-offhand",true)?97:96)+" · Hotbar 64");lines.add("Hauptteil 32 · Nebenhand "+(flag(c,"include-offhand",true)?1:0));lines.add("Nur Itemtyp · keine Komponentenprüfung");}
                case "experience-hud"->lines.addAll(AdventureHudRules.experience(12,.5,31,flag(c,"approximate-points",false)));
                case "weather-hud"->lines.addAll(AdventureHudRules.weather(.5,.2,true));
                case "mount-hud"->{lines.add(AdventureHudRules.mountType("minecraft:horse"));lines.add(AdventureHudRules.mountHealth(20,30));if(flag(c,"motion",true))lines.add(AdventureHudRules.mountMotion(.1,0));lines.add("Eigenes aktuelles Fahrzeug · keine Steuerung");}
                case "bow-charge"->lines.addAll(AdventureHudRules.bow(12,number(c,"warning-percent",0)));
                case "movement-odometer"->{lines.addAll(new AdventureHudRules.Odometer().lines());lines.add("Sprünge > "+c.presentation.stream().filter(v->v.id().equals("max-step")).findFirst().orElseThrow().value()+" B verworfen");}
                default->throw new IllegalStateException("Unknown adventure preview");
            }
            switch(c.id){
                case "item-counter"->{if(flag(c,"all-items",false))for(int i=0;i<6;i++){long count=i==0?97:8;lines.add("MUSTER Itemtyp "+i+": "+count+" · "+AdventureTools.reserve(count,number(c,"reserve-minimum",0)));}else if(number(c,"reserve-minimum",0)>0)lines.add(AdventureTools.reserve(97,number(c,"reserve-minimum",0)));}
                case "experience-hud"->{if(number(c,"goal-levels",0)>0)lines.add(AdventureTools.xpPlan(12,.5,number(c,"goal-levels",0)));}
                case "weather-hud"->{if(flag(c,"signal-history",false))lines.add("MUSTER Signalwechsel2 · Beobachtungsticks80 · Lücken1");}
                case "mount-hud"->{if(flag(c,"trip-meter",false))lines.add("MUSTER Fahrweg XZ 24.0 B ·2 Beobachtungsfenster");}
                case "bow-charge"->{if(flag(c,"draw-guide",false))lines.add(AdventureTools.bowGuide(12,number(c,"guide-percent",100)));}
                default->{}
            }
            return List.copyOf(lines);
        }
        if(!utility(c))return c.sample;
        return UtilityHudPreview.lines(c.id,new UtilityHudPreview.Options(flag(c,"slot-breakdown",false),flag(c,"movement-state",false),flag(c,"count-menus",true),flag(c,"only-focused",false),flag(c,"cycle-details",false),flag(c,"statistics",false),number(c,"warning-ms",0)));
    }
    List<String> sampleLines(String id){return sample(cards.stream().filter(c->c.id.equals(id)).findFirst().orElseThrow());}
    String selectedId(){return card().id;}
    private static boolean wide(Card c){return SurvivalHudModules.IDS.contains(c.id) || c.id.equals("world-info") || utility(c) || AdventureHudModules.IDS.contains(c.id) || FieldHudModules.IDS.contains(c.id) || ItemHudModules.IDS.contains(c.id);}
    private HudPlacement placement(Card c){
        int w=c.id.equals("progress-timers")?style(c).width():c.id.equals("sound-detector")?320:HudCards.width(font,sample(c),wide(c));
        int h=c.id.equals("progress-timers")?style(c).height():HudCards.height(sample(c));
        return new HudPlacement(c.x,c.y,w,h);
    }
    private void draw(GuiGraphicsExtractor g,Card c,HudRules.Panel b){
        if(c.id.equals("progress-timers"))TimerHud.drawSample(g,new dev.unknownnova.core.features.timers.ProgressMilestones.Bounds(b.x(),b.y(),b.width(),b.height()),style(c));
        else HudCards.draw(g,font,b,sample(c),wide(c));
    }
    private HudRules.Panel bounds(Card c){return c==card() && drag!=null?drag.layout(width,height):placement(c).layout(width,height);}
    HudRules.Panel selectedBounds(){return bounds(card());}
    HudRules.Panel cardBounds(String id){return bounds(cards.stream().filter(c->c.id.equals(id)).findFirst().orElseThrow());}
    private void cancel(){if(drag!=null)drag.cancel();drag=null;dragScaleRevision=-1;anchors=List.of();anchorScaleRevisions=List.of();selectedPresentation=List.of();anchorRevisions=List.of();}
    @Override protected void init(){
        cancel();int buttonWidth=Math.max(1,Math.min(148,(width-116)/2));
        selector=addRenderableWidget(Button.builder(Component.literal("Anzeige: "+card().title),b->{cancel();selected=(selected+1)%cards.size();rebuildWidgets();}).bounds(6,6,buttonWidth,20).build());
        addRenderableWidget(Button.builder(Component.literal("Werkzeuge"),b->{cancel();minecraft.gui.setScreen(new HudLayoutToolsScreen(this));}).bounds(Math.max(6,(width-92)/2),6,92,20).build());
        addRenderableWidget(Button.builder(Component.literal("Rückgängig"),b->undo()).bounds(width-buttonWidth-6,6,buttonWidth,20).build());
        int cell=Math.max(1,(width-24)/4);
        addRenderableWidget(Button.builder(Component.literal("Zentrieren"),b->{cancel();var c=card();tools.move(c.id,50d,50d);notice="Position zentriert · Profil ausdrücklich speichern";}).bounds(6,30,cell,20).build());
        addRenderableWidget(Button.builder(Component.literal(grid==0?"Raster: AUS":"Raster: "+grid),b->{cancel();grid=grid==0?8:grid==8?16:grid==16?32:0;b.setMessage(Component.literal(grid==0?"Raster: AUS":"Raster: "+grid));notice="Raster nur in dieser Ansicht · Schrittraster für linke obere Ecke · Shift übersteuert";}).bounds(10+cell,30,cell,20).build());
        addRenderableWidget(Button.builder(Component.literal(cardSnap?"Karten: AN":"Karten: AUS"),b->{cancel();cardSnap=!cardSnap;b.setMessage(Component.literal(cardSnap?"Karten: AN":"Karten: AUS"));notice="Kartenränder/Mitten bis 6 GUI-Pixel · Mustergrößen · keine Kollisionsvermeidung";}).bounds(14+2*cell,30,cell,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(18+3*cell,30,cell,20).build());
    }
    private void undo(){cancel();notice=tools.undo()?"Letzte Positionsänderung zurückgenommen":"Keine gültige Rücknahme · externe Änderungen bleiben";}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){
        if(!minecraft.isWindowActive()){cancel();return false;}
        if(super.mouseClicked(event,doubled))return true; // toolbar wins over overlapping cards
        if(event.button()!=0 || event.y()<54 || event.y()>=height-28)return false;
        cancel();
        // Selected card is drawn last, then remaining cards in reverse draw order.
        var order=new ArrayList<Integer>();order.add(selected);for(int i=cards.size()-1;i>=0;i--)if(i!=selected && visible(cards.get(i)))order.add(i);
        for(int index:order){
            var c=cards.get(index);var candidate=placement(c);
            if(candidate.begin(width,height,event.x(),event.y())){selected=index;selector.setMessage(Component.literal("Anzeige: "+c.title));tools.sync();drag=candidate;selectedPresentation=revisions(c);anchorRevisions=cardSnap?geometryRevisions():List.of();dragScaleRevision=c.scale==null?-1:c.scale.revision();anchors=cardSnap?otherBounds():List.of();anchorScaleRevisions=cardSnap?scaleRevisions():List.of();return true;}
        }
        return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(!minecraft.isWindowActive()){cancel();return false;}
        if(event.button()==0 && drag!=null){if(!stableTargets())return false;boolean handled=drag.move(width,height,event.x(),event.y(),event.hasShiftDown(),grid,anchors);if(!handled)cancel();return handled;}
        return super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(!minecraft.isWindowActive()){cancel();return false;}
        if(event.button()==0 && drag!=null){if(!stableTargets())return false;var c=card();boolean handled=drag.move(width,height,event.x(),event.y(),event.hasShiftDown(),grid,anchors);double x=drag.x(),y=drag.y();cancel();if(handled){tools.move(c.id,x,y);notice="Position übernommen · Profil ausdrücklich speichern";}return handled;}
        return super.mouseReleased(event);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(!minecraft.isWindowActive()){cancel();return false;}
        if(!event.hasControlDown() && !event.hasAltDown() && (event.isLeft()||event.isRight()||event.isUp()||event.isDown())){
            if(drag==null){var c=card();int step=event.hasShiftDown()?10:1;var target=placement(c).nudgeTarget(width,height,event.isLeft()?-step:event.isRight()?step:0,event.isUp()?-step:event.isDown()?step:0);tools.move(c.id,target.x(),target.y());notice="Position angepasst · Profil ausdrücklich speichern";}return true;
        }
        return super.keyPressed(event);
    }
    @Override public void tick(){tools.sync();if(!minecraft.isWindowActive())cancel();super.tick();}
    @Override public void removed(){cancel();super.removed();}
    @Override public void onClose(){cancel();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!minecraft.isWindowActive())cancel();
        g.fill(0,0,width,height,0xe00e0d15);
        if(drag!=null)stableTargets();
        // At most 256 lines per axis, even on unusually large logical viewports.
        if(grid!=0){
            int sx=Math.max(grid,(int)(Math.ceil(width/(256d*grid))*grid)),sy=Math.max(grid,(int)(Math.ceil(height/(256d*grid))*grid));
            for(int x=sx;x<width;x+=sx)g.fill(x,54,x+1,Math.max(54,height-28),0x303e3150);
            for(int y=((54+sy-1)/sy)*sy;y<height-28;y+=sy)g.fill(0,y,width,y+1,0x303e3150);
        }
        for(var c:cards)if(c!=card() && visible(c))draw(g,c,bounds(c));
        var b=bounds(card());draw(g,card(),b);
        if(guideX()!=null){int gx=(int)Math.round(guideX());g.fill(gx,54,gx+1,Math.max(54,height-28),0xfff5c678);}
        if(guideY()!=null){int gy=(int)Math.round(guideY());if(gy>=54 && gy<height-28)g.fill(0,gy,width,gy+1,0xfff5c678);}
        int color=drag==null?NovaTheme.ACCENT:NovaTheme.TEXT;
        g.fill(b.x(),b.y(),b.x()+b.width(),b.y()+1,color);g.fill(b.x(),b.y()+b.height()-1,b.x()+b.width(),b.y()+b.height(),color);
        g.fill(b.x(),b.y(),b.x()+1,b.y()+b.height(),color);g.fill(b.x()+b.width()-1,b.y(),b.x()+b.width(),b.y()+b.height(),color);
        g.fill(0,0,width,54,0xf21f162b);g.fill(0,height-28,width,height,0xf21f162b);
        g.text(font,font.plainSubstrByWidth("NOVA / "+card().title+" · MUSTER · Pfeile 1px / Shift 10px · Shift: Rand/Mitte statt Raster/Karten",Math.max(1,width-12)),6,height-24,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(notice,Math.max(1,width-12)),6,height-12,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
