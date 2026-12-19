package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.SoundRoutes;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit local session routing. Stable captured rule IDs, no listener or module activation here. */
final class SoundRulesScreen extends Screen {
    private static final int[] COOLDOWNS={0,250,1000,5000,30000};
    private final Screen back;private final SoundDetectorModule sounds;
    private String draft="",notice="RAM · Weltwechsel leert Regeln · erste passende Regel gewinnt";
    private int page,routeIndex,cooldownIndex;
    private List<SoundRoutes.Rule> shown=List.of();
    private final List<Button> removals=new ArrayList<>();
    private Button add,previous,next;
    SoundRulesScreen(Screen back,SoundDetectorModule sounds){super(Component.literal("Unknown Nova · Sound-Regeln"));this.back=back;this.sounds=sounds;}
    private int rows(){return Math.max(1,Math.min(6,(height-188)/26));}
    @Override protected void init(){
        removals.clear();int third=Math.max(1,(width-32)/3);
        var input=addRenderableWidget(new EditBox(font,12,52,width-24,20,Component.literal("Sound-Regelmuster")));
        input.setMaxLength(160);input.setValue(draft);input.setHint(Component.literal("minecraft:block.chest.* oder exakte Sound-ID"));input.setResponder(value->draft=value);
        addRenderableWidget(Button.builder(Component.literal(SoundRoutes.Route.values()[routeIndex].label()),b->{routeIndex=(routeIndex+1)%SoundRoutes.Route.values().length;b.setMessage(Component.literal(SoundRoutes.Route.values()[routeIndex].label()));}).bounds(12,78,third,20).build());
        addRenderableWidget(Button.builder(Component.literal("Abstand: "+COOLDOWNS[cooldownIndex]+" ms"),b->{cooldownIndex=(cooldownIndex+1)%COOLDOWNS.length;b.setMessage(Component.literal("Abstand: "+COOLDOWNS[cooldownIndex]+" ms"));}).bounds(16+third,78,third,20).build());
        add=addRenderableWidget(Button.builder(Component.literal("Regel hinzufügen"),b->{
            if(minecraft.level==null){notice="Erst einer Welt beitreten";return;}
            try{sounds.routes().add(draft,SoundRoutes.Route.values()[routeIndex],COOLDOWNS[cooldownIndex]);input.setValue("");notice="Neue Regel am Ende; frühere passende Regeln haben Vorrang";}catch(IllegalArgumentException invalid){notice=invalid.getMessage();}refresh();
        }).bounds(20+2*third,78,third,20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-52,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-52,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Transfer"),b->minecraft.gui.setScreen(SessionTransferScreen.sounds(this,sounds))).bounds(100,height-52,112,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-52,80,20).build());
        refresh();setInitialFocus(input);
    }
    private void refresh(){
        for(var button:removals)removeWidget(button);removals.clear();shown=sounds.routes().rules();
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/rows())));
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            final var rule=shown.get(i);final long id=rule.id();
            var level=minecraft.level;long revision=sounds.routes().revision();
            removals.add(addRenderableWidget(Button.builder(Component.literal("Bearbeiten"),b->{
                if(level==null || minecraft.level!=level || sounds.routes().revision()!=revision){notice="Regel/Welt geändert · erneut wählen";return;}
                minecraft.gui.setScreen(new SoundRuleEditScreen(this,sounds.routes(),rule));
            }).bounds(width-188,126+(i%rows())*26,88,20).build()));
            removals.add(addRenderableWidget(Button.builder(Component.literal("Entfernen"),b->{sounds.routes().remove(id);refresh();}).bounds(width-96,126+(i%rows())*26,84,20).build()));
        }
        add.active=minecraft.level!=null && shown.size()<SoundRoutes.LIMIT;previous.active=page>0;next.active=(page+1)*rows()<shown.size();
    }
    @Override public void tick(){if(!shown.equals(sounds.routes().rules()))refresh();super.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(!shown.equals(sounds.routes().rules()))refresh();
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / SOUND-REGELN",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Erste passende Regel · Abstand gilt für alle Treffer dieser Regel",width-24),12,34,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth("Ohne Treffer: HUD + Verlauf · kein Einfluss auf Audiowiedergabe",width-24),12,108,NovaTheme.MUTED);
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            var rule=shown.get(i);String text=(i+1)+". "+rule.pattern()+" · "+rule.route().label()+" · "+rule.cooldownMillis()+" ms";
            g.text(font,font.plainSubstrByWidth(text,Math.max(1,width-212)),12,132+(i%rows())*26,NovaTheme.TEXT);
        }
        g.text(font,shown.size()+" / 16 · Seite "+(page+1),12,height-72,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-22,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
