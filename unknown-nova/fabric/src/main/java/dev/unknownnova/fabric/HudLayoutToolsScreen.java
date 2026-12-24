package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.HudLayoutTools;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Local workflow tools for existing positions; mutation only through the shared journal/review. */
final class HudLayoutToolsScreen extends Screen {
    private final HudLayoutScreen layout;
    private String source;
    private HudLayoutTools.Axes axes=HudLayoutTools.Axes.XY;
    private long generation;
    HudLayoutToolsScreen(HudLayoutScreen layout){
        super(Component.literal("Nova · Layout-Werkzeuge"));this.layout=layout;
        source=layout.tools().find("").stream().filter(c->!c.id().equals(layout.selectedId())).findFirst().orElseThrow().id();
    }
    private boolean live(long captured){return generation==captured && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    private void button(String label,int x,int y,int width,Runnable action){
        long captured=generation;addRenderableWidget(Button.builder(Component.literal(label),b->{if(live(captured))action.run();}).bounds(x,y,width,20).build());
    }
    @Override protected void init(){
        generation++;int wide=Math.max(1,width-24),half=Math.max(1,(wide-4)/2);var definition=layout.selectedDefinition();
        button("Karte suchen",12,46,wide,()->minecraft.gui.setScreen(new HudCardPickerScreen(this,layout,"Karte auswählen",null,id->{layout.select(id);minecraft.gui.setScreen(layout);}))); 
        button(layout.selectedOnly()?"Vorschau: nur Auswahl":"Vorschau: alle Karten",12,70,wide,()->{layout.toggleFocus();rebuildWidgets();});
        button("X bearbeiten",12,94,half,()->minecraft.gui.setScreen(ModuleSettingsScreen.reveal(this,layout.modules(),definition,definition.id().equals("sound-detector")?"x-percent":"hud-x",null,null)));
        button("Y bearbeiten",16+half,94,half,()->minecraft.gui.setScreen(ModuleSettingsScreen.reveal(this,layout.modules(),definition,definition.id().equals("sound-detector")?"y-percent":"hud-y",null,null)));
        button("Quelle: "+source,12,118,wide,()->minecraft.gui.setScreen(new HudCardPickerScreen(this,layout,"Positionsquelle",layout.selectedId(),id->{source=id;minecraft.gui.setScreen(this);})));
        button("Achsen: "+axes,12,142,half,()->{axes=HudLayoutTools.Axes.values()[(axes.ordinal()+1)%3];rebuildWidgets();});
        button("Kopie prüfen",16+half,142,half,()->minecraft.gui.setScreen(ValueReviewScreen.hudPosition(this,layout.modules(),layout.tools(),layout.tools().copy(source,layout.selectedId(),axes))));
        button("Position-Standard prüfen",12,166,wide,()->minecraft.gui.setScreen(ValueReviewScreen.hudPosition(this,layout.modules(),layout.tools(),layout.tools().reset(layout.selectedId()))));
        button("Rückgängig",12,190,half,()->{layout.tools().undo();rebuildWidgets();});
        button("Wiederholen",16+half,190,half,()->{layout.redoEdit();rebuildWidgets();});
        button("Zurück",12,height-28,80,this::onClose);
    }
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(layout);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        layout.tools().sync();g.fill(0,0,width,height,0xe00e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"NOVA / LAYOUT-WERKZEUGE",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(layout.selectedDefinition().title()+" · Undo "+layout.tools().undoSize()+" / Redo "+layout.tools().redoSize(),Math.max(1,width-24)),12,32,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
