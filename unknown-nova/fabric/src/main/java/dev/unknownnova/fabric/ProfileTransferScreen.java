package dev.unknownnova.fabric;

import dev.unknownnova.core.profiles.ProfileCodec;
import dev.unknownnova.core.profiles.ProfileManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Explicit bounded Nova-text exchange only; no file picker, remote import or automatic apply. */
final class ProfileTransferScreen extends Screen {
    private final Screen back;
    private final ProfileManager profiles;
    private String sourceDraft,targetDraft="",stagedTarget="";
    private String notice="Nur neue Zieldateien · kein Laden/Aktivieren · kein Überschreiben.";
    private ProfileManager.Transfer pending;
    private Button confirm;
    private boolean upgrade;
    ProfileTransferScreen(Screen back,ProfileManager profiles,String source){
        super(Component.literal("Unknown Nova · Profiltransfer"));this.back=back;this.profiles=profiles;this.sourceDraft=source;
    }
    private void discard(){pending=null;stagedTarget="";if(confirm!=null)confirm.active=false;}
    private int top(){return height<220?38:48;}
    private int gap(){return height<220?22:28;}
    @Override protected void init(){
        discard();int x=Math.max(8,(width-300)/2),top=top(),gap=gap();
        var source=addRenderableWidget(new EditBox(font,x+104,top,196,20,Component.literal("Quellprofil für Export/Kopie")));
        source.setMaxLength(32);source.setValue(sourceDraft);source.setResponder(value->{sourceDraft=value;discard();});
        var target=addRenderableWidget(new EditBox(font,x+104,top+gap,196,20,Component.literal("Neues Zielprofil für Import/Kopie")));
        target.setMaxLength(32);target.setValue(targetDraft);target.setResponder(value->{targetDraft=value;discard();});
        addRenderableWidget(Button.builder(Component.literal("Export kopieren"),b->{
            discard();
            try{String text=profiles.exportText(sourceDraft);minecraft.keyboardHandler.setClipboard(text);notice="Gespeichertes Profil lokal kopiert · keine Cloud/Chatübertragung.";}
            catch(java.io.IOException | IllegalArgumentException failure){failed(failure);}
        }).bounds(x,top+2*gap+4,148,20).build());
        addRenderableWidget(Button.builder(Component.literal("Import prüfen"),b->stage(false)).bounds(x+152,top+2*gap+4,148,20).build());
        addRenderableWidget(Button.builder(Component.literal("Kopie prüfen"),b->stage(true)).bounds(x,top+3*gap+4,148,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            if(pending==null)return;
            var staged=pending;String targetName=stagedTarget;discard(); // one-shot even on IO failure
            try{profiles.writeTransfer(targetName,staged);notice="Neu gespeichert: "+targetName+" · nicht geladen oder aktiviert.";}
            catch(java.io.IOException | IllegalArgumentException failure){failed(failure);}
        }).bounds(x+152,top+3*gap+4,148,20).build());confirm.active=false;
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(x,height-28,90,20).build());
        addRenderableWidget(Button.builder(Component.literal(upgrade?"Nova ergänzen: AN":"Nova ergänzen: AUS"),b->{upgrade=!upgrade;discard();b.setMessage(Component.literal(upgrade?"Nova ergänzen: AN":"Nova ergänzen: AUS"));notice=upgrade?"Nur 12 bekannte neue Nova-Felder · Vorschau und neue Datei erforderlich":"Exakte Nova-Prüfung · keine Ergänzung";}).bounds(x+104,height-28,196,20).build());
        setInitialFocus(source);
    }
    private void stage(boolean copy){
        discard();
        try{
            String target=ProfileCodec.name(targetDraft);
            // Read clipboard only here, once per explicit Import-prüfen click. Never in render/tick/init.
            ProfileManager.Transfer value;
            if(copy)value=upgrade?profiles.prepareSavedUpgrade(sourceDraft):profiles.prepareCopy(sourceDraft);
            else{String text=minecraft.keyboardHandler.getClipboard();value=upgrade?profiles.prepareUpgrade(text):profiles.prepareImport(text);}
            if(upgrade){minecraft.gui.setScreen(new ProfileUpgradeScreen(this,profiles,target,value));return;}
            pending=value;stagedTarget=target;confirm.active=true;
            notice=(copy?"Kopie":"Import")+" geprüft · "+value.entries()+" Werte / "+value.size()+" Bytes · bestätigen.";
        }catch(java.io.IOException | IllegalArgumentException failure){failed(failure);}
    }
    private void failed(Exception failure){
        notice=failure instanceof java.nio.file.FileAlreadyExistsException?"Ziel existiert bereits. Anderen Namen wählen; nichts überschrieben.":
            failure instanceof java.io.IOException?"Dateizugriff fehlgeschlagen/nicht unterstützt; keine Aktivierung.":"Ungültig/unpassend oder keine bekannte Ergänzung nötig (max. 64 KiB).";
    }
    @Override public void tick(){
        if(pending!=null && !minecraft.isWindowActive()){discard();notice="Vorschau nach Fokusverlust verworfen; erneut prüfen.";}
        super.tick();
    }
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(pending!=null && !minecraft.isWindowActive())discard();
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        int x=Math.max(8,(width-300)/2),top=top(),gap=gap();
        g.text(font,"UNKNOWN NOVA / PROFILTRANSFER",x,15,NovaTheme.TEXT);
        if(height>=220)g.text(font,"Nur Nova-Text · gespeicherte Settings/Favoriten/Timerdauern",x,32,NovaTheme.MUTED);
        g.text(font,"Quelle",x,top+6,NovaTheme.TEXT);g.text(font,"Neues Ziel",x,top+gap+6,NovaTheme.TEXT);
        if(height>=220)g.text(font,font.plainSubstrByWidth(pending==null?"Keine geprüfte Übertragung vorgemerkt.":"Vorgemerktes Ziel: "+stagedTarget,width-16),8,height-64,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-16),8,height-44,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
