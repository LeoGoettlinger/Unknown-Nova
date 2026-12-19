package dev.unknownnova.fabric;

import dev.unknownnova.core.profiles.ProfileManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Two saved snapshots, not live settings and never a load/copy/migration shortcut. */
final class ProfileCompareScreen extends Screen {
    private final Screen back;
    private final ProfileManager profiles;
    private String left,right="",notice="Beide Dateien müssen strikt zum aktuellen Nova-Format passen.";
    ProfileCompareScreen(Screen back,ProfileManager profiles,String left){super(Component.literal("Nova · Profile vergleichen"));this.back=back;this.profiles=profiles;this.left=left;}
    @Override protected void init(){
        int x=Math.max(8,(width-300)/2);
        var first=addRenderableWidget(new EditBox(font,x,58,300,20,Component.literal("Linkes gespeichertes Profil")));first.setMaxLength(32);first.setValue(left);first.setResponder(v->left=v);
        var second=addRenderableWidget(new EditBox(font,x,100,300,20,Component.literal("Rechtes gespeichertes Profil")));second.setMaxLength(32);second.setValue(right);second.setResponder(v->right=v);
        addRenderableWidget(Button.builder(Component.literal("Vergleich erfassen"),b->{
            if(!minecraft.isWindowActive())return;
            try{minecraft.gui.setScreen(ValueReviewScreen.comparison(this,profiles.compareSaved(left,right)));}
            catch(java.io.IOException | IllegalArgumentException invalid){notice="Vergleich abgelehnt · Name/Datei/Version prüfen";}
        }).bounds(x,height-62,188,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(x+208,height-62,92,20).build());setInitialFocus(first);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);int x=Math.max(8,(width-300)/2);
        g.text(font,"UNKNOWN NOVA / PROFILVERGLEICH",x,16,NovaTheme.TEXT);
        g.text(font,"Links (bisheriger Wert)",x,44,NovaTheme.MUTED);g.text(font,"Rechts (Vergleichswert)",x,86,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
