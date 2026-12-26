package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit utility tools; opening never activates a module or samples live game data. */
final class UtilityToolsScreen extends Screen {
    private final Screen back;
    private final ModuleRegistry registry;
    private final UtilityHudModules tools;
    private final String id;
    private final Object level,player,connection;
    private long generation;
    private Button details,record,clear;
    UtilityToolsScreen(Screen back,ModuleRegistry registry,UtilityHudModules tools,String id){
        super(Component.literal("Nova · Nutzwerkzeuge"));
        if(!UtilityHudModules.IDS.contains(id)||tools==null||UtilityHudModules.forRegistry(registry)!=tools)throw new IllegalArgumentException("Foreign utility tool");
        this.back=back;this.registry=registry;this.tools=tools;this.id=id;
        var mc=net.minecraft.client.Minecraft.getInstance();level=mc.level;player=mc.player;connection=mc.getConnection();
    }
    private boolean current(){return UtilityHudModules.forRegistry(registry)==tools && minecraft.level==level && minecraft.player==player && minecraft.getConnection()==connection;}
    private boolean local(long captured){return captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    private boolean callback(long captured){return local(captured) && current();}
    @Override protected void init(){
        long captured=++generation;int x=Math.max(12,(width-296)/2);
        details=addRenderableWidget(Button.builder(Component.literal("Erfasste Auswertung"),b->{if(callback(captured))minecraft.gui.setScreen(ValueReviewScreen.utilityDetails(this,tools.toolLines(id)));}).bounds(x,64,296,20).build());
        if(id.equals("session-timer")){
            record=addRenderableWidget(Button.builder(Component.literal("Runde prüfen"),b->{if(callback(captured) && tools.lapAllowed())minecraft.gui.setScreen(ValueReviewScreen.utilityLap(this,registry,tools,tools.laps().prepare(false)));}).bounds(x,92,296,20).build());
            clear=addRenderableWidget(Button.builder(Component.literal("Runden leeren …"),b->{if(callback(captured) && tools.lapAllowed() && !tools.laps().entries().isEmpty())minecraft.gui.setScreen(ValueReviewScreen.utilityLap(this,registry,tools,tools.laps().prepare(true)));}).bounds(x,120,296,20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->{if(local(captured))onClose();}).bounds(x,height-44,296,20).build());guard();
    }
    private void guard(){boolean current=current() && minecraft.isWindowActive();if(details!=null)details.active=current;if(record!=null)record.active=current && tools.lapAllowed();if(clear!=null)clear.active=current && tools.lapAllowed() && !tools.laps().entries().isEmpty();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / NUTZWERKZEUGE",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(id+" · nur Sitzung · keine Aktivierung",width-24),12,36,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth("Auswertung eingefroren · Runden separat bestätigen",width-24),12,height-66,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
