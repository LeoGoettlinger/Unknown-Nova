package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Read-only metadata browser. Editing stays in the shared editor; resets use captured review. */
final class SettingsBrowserScreen extends Screen {
    private final Screen back;
    private final ModuleRegistry registry;
    private final ModuleDefinition definition;
    private final SoundDetectorModule sounds;
    private final ObservationModules observations;
    private final List<Button> rows=new ArrayList<>();
    private String query="",notice="Nur Metadaten suchen · Profile ausdrücklich speichern";
    private SettingsQuery.Filter filter=SettingsQuery.Filter.ALL;
    private int page,count;
    private long generation,lifecycle;
    private List<Long> revisions=List.of();
    private Button previous,next;
    SettingsBrowserScreen(Screen back,ModuleRegistry registry,ModuleDefinition definition,SoundDetectorModule sounds,ObservationModules observations){
        super(Component.literal("Nova · Einstellungen finden"));this.back=back;this.registry=registry;this.definition=definition;this.sounds=sounds;this.observations=observations;
    }
    private int size(){return Math.max(1,(height-146)/32);}
    private String filterTitle(){return filter==SettingsQuery.Filter.ALL?"Ansicht: alle":"Ansicht: geändert";}
    private List<Long> stamp(){return definition.settings().stream().map(Setting::revision).toList();}
    private void sync(){if(lifecycle!=registry.revision() || !revisions.equals(stamp()))refresh();}
    private boolean live(long captured){sync();return generation==captured && minecraft.gui.screen()==this && minecraft.isWindowActive();}
    @Override protected void init(){
        generation++;rows.clear();
        var search=addRenderableWidget(new EditBox(font,12,46,width-24,20,Component.literal("Einstellungen suchen")));
        search.setMaxLength(128);search.setValue(query);search.setHint(Component.literal("ID / Titel · mehrere Wörter"));
        search.setResponder(text->{try{SettingsQuery.find(definition,text,filter);query=text;page=0;refresh();}catch(IllegalArgumentException invalid){notice="Ungültige Suche · bisherige Ansicht bleibt";}});
        addRenderableWidget(Button.builder(Component.literal(filterTitle()),b->{filter=filter==SettingsQuery.Filter.ALL?SettingsQuery.Filter.CHANGED:SettingsQuery.Filter.ALL;page=0;b.setMessage(Component.literal(filterTitle()));refresh();}).bounds(12,70,width-24,20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-58,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-58,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(12,height-30,80,20).build());
        refresh();setInitialFocus(search);
    }
    private void refresh(){
        if(previous==null || next==null)return;
        generation++;for(var row:rows)removeWidget(row);rows.clear();lifecycle=registry.revision();revisions=stamp();
        var found=SettingsQuery.find(definition,query,filter);count=found.size();page=Math.max(0,Math.min(page,Math.max(0,(count-1)/size())));long captured=generation;
        for(int n=page*size();n<Math.min(count,(page+1)*size());n++){
            var setting=found.get(n);int y=98+(n%size())*32;
            String label=(Objects.equals(setting.value(),setting.initialValue())?"":"* ")+setting.title()+" ["+setting.id()+"]";
            rows.add(addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(label,Math.max(1,width-146))),b->{
                if(live(captured))minecraft.gui.setScreen(ModuleSettingsScreen.reveal(this,registry,definition,setting.id(),sounds,observations));
            }).bounds(12,y,Math.max(1,width-116),24).build()));
            rows.add(addRenderableWidget(Button.builder(Component.literal("Standard"),b->{
                if(live(captured))minecraft.gui.setScreen(ValueReviewScreen.settingReset(this,registry,definition,setting));
            }).bounds(width-100,y,88,24).build()));
        }
        previous.active=page>0;next.active=(page+1)*size()<count;
    }
    @Override public void tick(){sync();super.tick();}
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        sync();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,font.plainSubstrByWidth("NOVA / "+definition.title(),width-24),12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("ID/Titel · * = vom eingebauten Standard abweichend",width-24),12,32,NovaTheme.MUTED);
        if(count==0)g.text(font,"Keine passenden Einstellungen.",12,102,NovaTheme.MUTED);
        g.text(font,count+" Werte · Seite "+(page+1),100,height-52,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth("Bearbeiten im vorhandenen Editor · Standard separat prüfen",width-24),12,height-76,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,Math.max(1,width-112)),100,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
