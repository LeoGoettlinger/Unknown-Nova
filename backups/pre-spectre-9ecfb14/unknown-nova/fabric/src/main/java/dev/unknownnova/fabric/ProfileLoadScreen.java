package dev.unknownnova.fabric;

import dev.unknownnova.core.profiles.ProfileManager;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Frozen strict diff before apply. Does not reread disk or force-disable modules/timers. */
final class ProfileLoadScreen extends Screen {
    private final Screen back;private final ProfileManager profiles;
    private ProfileManager.LoadReview review;
    private final List<ProfileManager.Difference> changes;
    private String notice="Erfasste Dateiwerte · alle Module aus, Timer pausiert · Laden setzt Timer zurück";
    private int page;
    private Button confirm,previous,next;
    private boolean initialized;
    ProfileLoadScreen(Screen back,ProfileManager profiles,ProfileManager.LoadReview review){super(Component.literal("Unknown Nova · Profil prüfen"));this.back=back;this.profiles=profiles;this.review=review;changes=review.differences();}
    private int rows(){return Math.max(1,Math.min(8,(height-126)/36));}
    private void discard(){review=null;if(confirm!=null)confirm.active=false;}
    @Override protected void init(){
        if(initialized)discard();initialized=true;
        confirm=addRenderableWidget(Button.builder(Component.literal("Erfasstes Profil laden"),b->{
            var captured=review;discard();if(captured==null || !minecraft.isWindowActive())return;
            try{notice=profiles.applyReview(captured)?"Erfasste Werte geladen · keine Aktivierung · Timer zurückgesetzt":"Sitzung geändert · neue Prüfung öffnen";}
            catch(IllegalStateException busy){notice="Nicht geladen · Module/Timer erst selbst ausschalten/pausieren";}
            catch(IllegalArgumentException invalid){notice="Nicht geladen · Profil inzwischen unpassend";}
        }).bounds(12,height-54,Math.min(188,width-112),20).build());
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;paging();}).bounds(12,42,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;paging();}).bounds(52,42,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());paging();guard();
    }
    private void paging(){page=Math.max(0,Math.min(page,Math.max(0,(changes.size()-1)/rows())));previous.active=page>0;next.active=(page+1)*rows()<changes.size();}
    private void guard(){
        if(review!=null && (!review.current() || !minecraft.isWindowActive())){discard();notice="Prüfung verworfen · aktuelle Werte/Fokus geändert";}
        if(confirm!=null)confirm.active=review!=null && profiles.canApply() && minecraft.isWindowActive();
    }
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / PROFIL-LADEPRÜFUNG",12,16,NovaTheme.TEXT);
        g.text(font,changes.size()+" Änderungen · Seite "+(page+1),100,48,NovaTheme.MUTED);
        for(int i=page*rows();i<Math.min(changes.size(),(page+1)*rows());i++){
            var d=changes.get(i);int y=74+(i%rows())*36;
            g.text(font,font.plainSubstrByWidth(d.key(),width-24),12,y,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth(d.before()+" → "+d.after(),width-24),12,y+12,NovaTheme.MUTED);
        }
        if(changes.isEmpty())g.text(font,"Keine Wertänderungen · Laden setzt dennoch Timer zurück",12,78,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
