package dev.unknownnova.fabric;

import dev.unknownnova.core.BindingCatalog;
import dev.unknownnova.core.ModuleRegistry;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Binding metadata overview; assignment stays in Vanilla. Only separately reviewed one-key clearing writes options. */
final class ModuleBindingsScreen extends Screen {
    private final Screen back;private final ModuleRegistry modules;private final ModuleBindings bindings;
    private int page;private String query="";
    private BindingCatalog.Filter filter=BindingCatalog.Filter.ALL;
    private long shownRevision=-1,generation;
    private List<BindingCatalog.Entry> shown=List.of();
    private final List<Button> actions=new ArrayList<>();
    private Button previous,next;
    private String notice="Vanilla speichert Belegung · nicht in Nova-Profilen";
    ModuleBindingsScreen(Screen back,ModuleRegistry modules){super(Component.literal("Unknown Nova · Modul-Tasten"));this.back=back;this.modules=modules;bindings=ModuleBindings.current();}
    private int rows(){return Math.max(1,Math.min(10,(height-174)/28));}
    List<BindingCatalog.Entry> shownEntries(){sync();return shown;}
    @Override protected void init(){
        actions.clear();generation++;
        var search=addRenderableWidget(new EditBox(font,12,42,Math.max(1,width-144),20,Component.literal("Modul-Tasten suchen")));
        search.setMaxLength(128);search.setValue(query);search.setResponder(value->{query=value;page=0;refresh();});
        addRenderableWidget(Button.builder(Component.literal(filterLabel()),b->{filter=BindingCatalog.Filter.values()[(filter.ordinal()+1)%BindingCatalog.Filter.values().length];b.setMessage(Component.literal(filterLabel()));page=0;refresh();}).bounds(width-132,42,120,20).build());
        addRenderableWidget(Button.builder(Component.literal("Vanilla-Steuerung"),b->minecraft.gui.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(this,minecraft.options))).bounds(12,68,180,20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;refresh();}).bounds(12,height-52,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;refresh();}).bounds(52,height-52,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-52,80,20).build());refresh();
    }
    private String filterLabel(){return switch(filter){case ALL->"Alle";case CONFLICTS->"Konflikte";case BOUND->"Belegt";case UNBOUND->"Unbelegt";};}
    private boolean rowCurrent(long capturedGeneration,long revision,Object level,Object connection){
        return generation==capturedGeneration && minecraft.gui.screen()==this && minecraft.isWindowActive() && minecraft.level==level && minecraft.getConnection()==connection && bindings.snapshot().revision()==revision;
    }
    private void refresh(){
        if(previous==null)return;
        for(var button:actions)removeWidget(button);actions.clear();generation++;
        var catalog=bindings.snapshot();shownRevision=catalog.revision();
        try{shown=catalog.find(query,filter);}catch(IllegalArgumentException invalid){shown=List.of();notice="Ungültige Suche · keine Einträge geändert";}
        page=Math.max(0,Math.min(page,Math.max(0,(shown.size()-1)/rows())));
        long capturedGeneration=generation,revision=shownRevision;var level=minecraft.level;var connection=minecraft.getConnection();
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            final var selected=shown.get(i);int y=106+(i%rows())*28;
            actions.add(addRenderableWidget(Button.builder(Component.literal("Konflikte …"),b->{
                if(!rowCurrent(capturedGeneration,revision,level,connection))return;
                minecraft.gui.setScreen(ValueReviewScreen.bindingConflicts(this,selected,bindings.snapshot().conflicts(selected.moduleId())));
            }).bounds(width-192,y,88,20).build()));
            var clear=addRenderableWidget(Button.builder(Component.literal("Lösen …"),b->{
                if(!rowCurrent(capturedGeneration,revision,level,connection))return;
                minecraft.gui.setScreen(ValueReviewScreen.bindingClear(this,modules,bindings,bindings.prepareUnbind(selected.moduleId())));
            }).bounds(width-100,y,88,20).build());clear.active=selected.bound();actions.add(clear);
        }
        previous.active=page>0;next.active=(page+1)*rows()<shown.size();
    }
    private void sync(){if(shownRevision!=bindings.snapshot().revision())refresh();}
    @Override public void tick(){sync();super.tick();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        sync();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / MODUL-TASTEN",12,16,NovaTheme.TEXT);
        g.text(font,shown.size()+" / "+modules.definitions().size()+" · Seite "+(page+1),198,74,NovaTheme.MUTED);
        var catalog=bindings.snapshot();
        for(int i=page*rows();i<Math.min(shown.size(),(page+1)*rows());i++){
            var d=shown.get(i);int y=108+(i%rows())*28;boolean conflict=!catalog.conflicts(d.moduleId()).isEmpty();
            g.text(font,font.plainSubstrByWidth(d.title(),Math.max(1,width-216)),12,y,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth((conflict?"! ":"")+d.keyLabel(),Math.max(1,width-216)),12,y+11,conflict?0xffffca80:NovaTheme.MUTED);
        }
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void removed(){generation++;super.removed();}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
