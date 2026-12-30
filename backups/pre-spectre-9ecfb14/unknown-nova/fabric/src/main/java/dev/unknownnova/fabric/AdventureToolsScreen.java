package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Original explicit session tools. No collection/activation on opening; all numeric details frozen. */
final class AdventureToolsScreen extends Screen {
    private final Screen back;
    private final ModuleRegistry registry;
    private final AdventureHudModules tools;
    private final String id;
    private final Object level,player,connection;
    private long generation;
    private Button record,clear;
    AdventureToolsScreen(Screen back,ModuleRegistry registry,AdventureHudModules tools,String id){
        super(Component.literal("Nova · Abenteuerwerkzeuge"));
        if(!AdventureHudModules.IDS.contains(id)||AdventureHudModules.forRegistry(registry)!=tools)throw new IllegalArgumentException("Foreign adventure tool");
        this.back=back;this.registry=registry;this.tools=tools;this.id=id;
        var mc=net.minecraft.client.Minecraft.getInstance();level=mc.level;player=mc.player;connection=mc.getConnection();
    }
    private boolean current(){return AdventureHudModules.forRegistry(registry)==tools && minecraft.level==level && minecraft.player==player && minecraft.getConnection()==connection;}
    private boolean callback(long captured){return captured==generation && current() && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    @Override protected void init(){
        long captured=++generation;int x=Math.max(12,(width-296)/2);
        addRenderableWidget(Button.builder(Component.literal("Erfasste Details"),b->{if(callback(captured))minecraft.gui.setScreen(ValueReviewScreen.adventureDetails(this,tools.toolLines(id)));}).bounds(x,64,296,20).build());
        if(id.equals("movement-odometer")){
            record=addRenderableWidget(Button.builder(Component.literal("Kontrollpunkt prüfen"),b->{
                if(callback(captured) && tools.checkpointAllowed())minecraft.gui.setScreen(ValueReviewScreen.adventureCheckpoint(this,registry,tools,tools.checkpoints().prepare(tools.odometer(),false)));
            }).bounds(x,92,296,20).build());
            clear=addRenderableWidget(Button.builder(Component.literal("Kontrollpunkte leeren …"),b->{
                if(callback(captured) && tools.checkpointAllowed())minecraft.gui.setScreen(ValueReviewScreen.adventureCheckpoint(this,registry,tools,tools.checkpoints().prepare(tools.odometer(),true)));
            }).bounds(x,120,296,20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->{if(captured==generation && minecraft.gui.screen()==this)onClose();}).bounds(x,height-44,296,20).build());guard();
    }
    private void guard(){if(record!=null)record.active=current() && tools.checkpointAllowed();if(clear!=null)clear.active=current() && tools.checkpointAllowed() && !tools.checkpoints().entries().isEmpty();}
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / ABENTEUERWERKZEUGE",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(id+" · nur Sitzung · keine Aktivierung",width-24),12,36,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth("Kontrollpunkte: Odometer bewusst aktivieren · Details sind eingefroren",width-24),12,height-66,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
