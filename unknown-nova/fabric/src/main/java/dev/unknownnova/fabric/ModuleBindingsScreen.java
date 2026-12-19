package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Read-only overview. Actual assignment/persistence uses the ordinary Vanilla controls UI. */
final class ModuleBindingsScreen extends Screen {
    private final Screen back;private final ModuleRegistry modules;private final ModuleBindings bindings;
    private int page;
    private Button previous,next;
    ModuleBindingsScreen(Screen back,ModuleRegistry modules){super(Component.literal("Unknown Nova · Modul-Tasten"));this.back=back;this.modules=modules;bindings=ModuleBindings.current();}
    private int rows(){return Math.max(1,Math.min(10,(height-126)/28));}
    @Override protected void init(){
        addRenderableWidget(Button.builder(Component.literal("Vanilla-Steuerung"),b->minecraft.gui.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(this,minecraft.options))).bounds(12,42,180,20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;paging();}).bounds(12,height-52,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;paging();}).bounds(52,height-52,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-52,80,20).build());paging();
    }
    private void paging(){page=Math.max(0,Math.min(page,Math.max(0,(modules.definitions().size()-1)/rows())));previous.active=page>0;next.active=(page+1)*rows()<modules.definitions().size();}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / MODUL-TASTEN",12,16,NovaTheme.TEXT);
        var entries=modules.definitions();
        for(int i=page*rows();i<Math.min(entries.size(),(page+1)*rows());i++){
            var d=entries.get(i);int y=74+(i%rows())*28;boolean conflict=bindings.conflict(d.id());
            g.text(font,font.plainSubstrByWidth(d.title()+" · "+bindings.label(d.id()),width-24),12,y,NovaTheme.TEXT);
            g.text(font,conflict?"KONFLIKT · Umschalten blockiert":bindings.bound(d.id())?"Nur im Spiel · frischer Tastendruck":"Unbelegt (Standard)",12,y+11,conflict?0xffffca80:NovaTheme.MUTED);
        }
        g.text(font,font.plainSubstrByWidth("Vanilla speichert Belegung · nicht in Nova-Profilen · Seite "+(page+1),width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
