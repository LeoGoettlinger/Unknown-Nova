package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.SoundRoutes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit captured rule-ID/revision edit. Draft changes never affect live routing. */
final class SoundRuleEditScreen extends Screen {
    private final Screen back;private final SoundRoutes routes;private final long id,revision;
    private final net.minecraft.client.multiplayer.ClientLevel level;
    private final net.minecraft.client.multiplayer.ClientPacketListener connection;
    private String pattern,cooldown,priority;
    private int routeIndex;
    private SoundRoutes.Edit pending;
    private Button prepare,confirm;
    private String notice="Erste passende Regel gewinnt · Prüfen → Bestätigen · nur RAM";
    SoundRuleEditScreen(Screen back,SoundRoutes routes,SoundRoutes.Rule rule){
        super(Component.literal("Unknown Nova · Sound-Regel bearbeiten"));this.back=back;this.routes=routes;
        id=rule.id();revision=routes.revision();pattern=rule.pattern();cooldown=Integer.toString(rule.cooldownMillis());routeIndex=rule.route().ordinal();priority=Integer.toString(routes.rules().indexOf(rule)+1);
        var mc=Minecraft.getInstance();level=mc.level;connection=mc.getConnection();
    }
    private void discard(){pending=null;if(confirm!=null)confirm.active=false;}
    private boolean current(){return level!=null && minecraft.level==level && connection!=null && minecraft.getConnection()==connection && minecraft.player!=null && revision==routes.revision();}
    private boolean ready(){return current() && minecraft.isWindowActive();}
    @Override protected void init(){
        discard();int x=126,fieldWidth=Math.max(1,width-x-12);
        var patternField=addRenderableWidget(new EditBox(font,12,40,width-24,20,Component.literal("Soundmuster bearbeiten")));
        patternField.setMaxLength(160);patternField.setValue(pattern);patternField.setResponder(value->{pattern=value;discard();});
        addRenderableWidget(Button.builder(Component.literal(SoundRoutes.Route.values()[routeIndex].label()),b->{routeIndex=(routeIndex+1)%SoundRoutes.Route.values().length;b.setMessage(Component.literal(SoundRoutes.Route.values()[routeIndex].label()));discard();}).bounds(12,66,width-24,20).build());
        var delay=addRenderableWidget(new EditBox(font,x,92,fieldWidth,20,Component.literal("Regelabstand ms")));
        delay.setMaxLength(5);delay.setValue(cooldown);delay.setResponder(value->{cooldown=value;discard();});
        var order=addRenderableWidget(new EditBox(font,x,118,fieldWidth,20,Component.literal("Regelpriorität")));
        order.setMaxLength(2);order.setValue(priority);order.setResponder(value->{priority=value;discard();});
        addRenderableWidget(Button.builder(Component.literal("Höher"),b->move(order,-1)).bounds(12,144,92,20).build());
        addRenderableWidget(Button.builder(Component.literal("Tiefer"),b->move(order,1)).bounds(108,144,92,20).build());
        int cell=Math.max(1,(width-32)/3);
        prepare=addRenderableWidget(Button.builder(Component.literal("Prüfen"),b->{
            discard();if(!ready())return;
            try{
                if(!cooldown.matches("0|[1-9][0-9]{0,4}") || !priority.matches("[1-9][0-9]?"))throw new IllegalArgumentException("Nicht kanonische Zahl");
                pending=routes.prepareEdit(id,pattern,SoundRoutes.Route.values()[routeIndex],Integer.parseInt(cooldown),Integer.parseInt(priority)-1);confirm.active=true;
                notice="Geprüft: Priorität "+priority+" · "+cooldown+" ms · Bestätigen";
            }catch(IllegalArgumentException invalid){notice="Muster doppelt/ungültig, Abstand 0–30000, Priorität 1–"+routes.rules().size();}
        }).bounds(12,height-54,cell,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            var captured=pending;discard();if(captured==null || !ready())return;
            notice=routes.apply(captured)?"Änderung übernommen · Liste neu öffnen":"Liste geändert · nichts übernommen";
            guard();
        }).bounds(16+cell,height-54,cell,20).build());confirm.active=false;
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(20+2*cell,height-54,cell,20).build());guard();setInitialFocus(patternField);
    }
    private void move(EditBox field,int delta){
        discard();try{int value=Integer.parseInt(priority);field.setValue(Integer.toString(Math.max(1,Math.min(routes.rules().size(),value+delta))));}catch(NumberFormatException invalid){notice="Zuerst gültige Priorität eingeben";}
    }
    private void guard(){
        if(!current()){discard();notice="Regel/Liste/Welt geändert · Liste neu öffnen";}
        else if(!minecraft.isWindowActive()){discard();notice="Fokus verloren · erneut prüfen";}
        if(prepare!=null)prepare.active=ready();
    }
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / SOUNDREGEL #"+id,12,16,NovaTheme.TEXT);
        g.text(font,"Abstand ms",12,98,NovaTheme.MUTED);g.text(font,"Priorität (1 zuerst)",12,124,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
