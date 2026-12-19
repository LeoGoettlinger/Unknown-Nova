package dev.unknownnova.fabric;

import dev.unknownnova.core.profiles.ProfileManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Explicit local profiles, same Nova styling. Confirmed save/load/delete, never auto-activate. */
final class ProfileScreen extends Screen {
    private final Screen back;
    private final ProfileManager profiles;
    private String draft="",armed="",notice="Lokale Profile · kein automatisches Laden oder Aktivieren.";
    private int page;
    private List<String> names=List.of();
    private EditBox name;
    ProfileScreen(Screen back,ProfileManager profiles){super(Component.literal("Unknown Nova · Profile"));this.back=back;this.profiles=profiles;refresh();}
    private void refresh(){try{names=profiles.list();}catch(Exception error){notice=error instanceof java.io.IOException io?ioNotice(io):"Profilordner nicht lesbar: "+error.getClass().getSimpleName();names=List.of();}}
    private int pageSize(){return Math.max(1,Math.min(5,(height-180)/24));}
    @Override protected void init(){
        armed="";refresh(); // Return from transfer/resize never retains an armed destructive action.
        int x=Math.max(8,(width-300)/2);
        name=addRenderableWidget(new EditBox(font,x,48,212,20,Component.literal("Profilname a-z, 0-9, _ oder -")));
        name.setMaxLength(32);name.setValue(draft);name.setResponder(value->{draft=value;armed="";});
        addRenderableWidget(Button.builder(Component.literal("Neu lesen"),b->{armed="";refresh();rebuildWidgets();}).bounds(x+216,48,84,20).build());
        page=Math.max(0,Math.min(page,Math.max(0,(names.size()-1)/pageSize())));
        for(int i=page*pageSize();i<Math.min(names.size(),(page+1)*pageSize());i++){
            String entry=names.get(i);
            addRenderableWidget(Button.builder(Component.literal(entry),b->name.setValue(entry)).bounds(x,80+(i%pageSize())*24,300,20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;armed="";rebuildWidgets();}).bounds(x,height-102,40,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;armed="";rebuildWidgets();}).bounds(x+260,height-102,40,20).build());
        String[] labels={"Speichern","Laden","Löschen","Alle aus"};
        for(int i=0;i<labels.length;i++){
            String action=labels[i];addRenderableWidget(Button.builder(Component.literal(action),b->action(action)).bounds(x+i*76,height-76,72,20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(x,height-28,90,20).build());
        addRenderableWidget(Button.builder(Component.literal("Transfer / Kopie"),b->minecraft.gui.setScreen(new ProfileTransferScreen(this,profiles,draft))).bounds(x+104,height-28,98,20).build());
        addRenderableWidget(Button.builder(Component.literal("Vergleichen"),b->minecraft.gui.setScreen(new ProfileCompareScreen(this,profiles,draft))).bounds(x+206,height-28,94,20).build());
        setInitialFocus(name);
    }
    private void action(String action){
        if(action.equals("Laden")){
            armed="";
            try{minecraft.gui.setScreen(new ProfileLoadScreen(this,profiles,profiles.prepareLoad(draft)));}
            catch(IllegalArgumentException invalid){notice="Profil ungültig/unpassend · nichts geladen";}
            catch(java.io.IOException error){notice=ioNotice(error);}
            return;
        }
        if(action.equals("Speichern") || action.equals("Löschen")){
            armed="";
            if(!minecraft.isWindowActive())return;
            try{minecraft.gui.setScreen(ValueReviewScreen.file(this,profiles,action.equals("Speichern")?profiles.prepareSave(draft):profiles.prepareDelete(draft)));}
            catch(IllegalArgumentException invalid){notice="Ungültiger Profilname/-werte · nichts geändert";}
            catch(java.io.IOException error){notice=ioNotice(error);}
            return;
        }
        String token=action+":"+draft;
        if(!armed.equals(token)){armed=token;notice="Nochmals "+action+": "+(action.equals("Alle aus")?"alle Module aus":draft)+(action.equals("Speichern")?" · ersetzt vorhandenes Profil":"");return;}
        armed="";
        try{
            switch(action){
                case "Alle aus" -> {profiles.disableAll();notice="Module ausgeschaltet. Fehler bleiben bis explizitem Reset erhalten.";}
                default -> throw new IllegalArgumentException("Unbekannte Aktion");
            }
            refresh();rebuildWidgets();
        }catch(IllegalStateException busy){notice="Laden nur mit allen Modulen aus/fehlerfrei und Timern pausiert.";}
        catch(IllegalArgumentException invalid){notice="Ungültiger Name oder unpassende/beschädigte Profilwerte.";}
    }
    @Override public void tick(){if(!minecraft.isWindowActive())armed="";super.tick();}
    @Override public void removed(){armed="";super.removed();}
    private static String ioNotice(java.io.IOException error){
        return error.getMessage()!=null && error.getMessage().contains("nicht unterstützt")
            ?"Profile hier nicht unterstützt: sicherer Dateizugriff fehlt."
            :"Dateizugriff abgelehnt/fehlgeschlagen: "+error.getClass().getSimpleName();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        int x=Math.max(8,(width-300)/2);
        g.text(font,"UNKNOWN NOVA / LOKALE PROFILE",x,15,NovaTheme.TEXT);
        g.text(font,"Laden: alle Module aus · Timer werden zurückgesetzt",x,32,NovaTheme.MUTED);
        g.text(font,names.size()+" / 32 Profile · Seite "+(page+1),x+48,height-96,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-16),8,height-44,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
}
