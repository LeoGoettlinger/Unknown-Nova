package dev.unknownnova.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Metadata-only bounded card/source chooser; stale row callbacks never navigate. */
final class HudCardPickerScreen extends Screen {
    private final Screen back;
    private final HudLayoutScreen layout;
    private final String exclude;
    private final Consumer<String> choose;
    private final List<Button> rows=new ArrayList<>();
    private String query="";
    private int page,count;
    private long generation;
    private Button previous,next;
    HudCardPickerScreen(Screen back,HudLayoutScreen layout,String title,String exclude,Consumer<String> choose){
        super(Component.literal(title));this.back=back;this.layout=layout;this.exclude=exclude;this.choose=choose;
    }
    private int size(){return Math.max(1,(height-122)/30);}
    private boolean live(long captured){return captured==generation && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    @Override protected void init(){
        generation++;rows.clear();var search=addRenderableWidget(new EditBox(font,12,46,Math.max(1,width-24),20,Component.literal("HUD-Karten suchen")));
        search.setMaxLength(64);search.setValue(query);search.setHint(Component.literal("ID / Titel · alle Wörter"));
        search.setResponder(text->{try{layout.tools().find(text);query=text;page=0;refresh();}catch(IllegalArgumentException invalid){/* Keep the last valid view. */}});
        long captured=generation;
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{if(live(captured)){page--;refresh();}}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{if(live(captured)){page++;refresh();}}).bounds(52,height-54,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->{if(live(captured))onClose();}).bounds(12,height-28,80,20).build());
        refresh();setInitialFocus(search);
    }
    private void refresh(){
        if(previous==null || next==null)return;
        for(var row:rows)removeWidget(row);rows.clear();
        var found=layout.tools().find(query).stream().filter(c->!c.id().equals(exclude)).toList();count=found.size();page=Math.max(0,Math.min(page,Math.max(0,(count-1)/size())));
        // Row identities must also change on query/page refresh, without invalidating paging controls.
        long captured=++rowGeneration,screen=generation;
        for(int i=page*size();i<Math.min(count,(page+1)*size());i++){
            var card=found.get(i);String label=card.title()+" ["+card.id()+"]";
            rows.add(addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(label,Math.max(1,width-34))),b->{
                if(live(screen) && captured==rowGeneration)choose.accept(card.id());
            }).bounds(12,78+(i%size())*30,Math.max(1,width-24),24).build()));
        }
        previous.active=page>0;next.active=(page+1)*size()<count;
    }
    private long rowGeneration;
    @Override public void removed(){generation++;rowGeneration++;super.removed();}
    @Override public void onClose(){generation++;rowGeneration++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xe00e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,font.plainSubstrByWidth("NOVA / "+title.getString(),Math.max(1,width-24)),12,16,NovaTheme.TEXT);
        g.text(font,"Nur Kartenmetadaten · keine Aktivierung",12,32,NovaTheme.MUTED);
        g.text(font,count+" Karten · Seite "+(page+1),100,height-48,NovaTheme.MUTED);
        if(count==0)g.text(font,"Keine passende Karte.",12,80,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
