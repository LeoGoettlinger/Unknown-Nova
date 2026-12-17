package dev.unknownnova.fabric;

import dev.unknownnova.core.profiles.ProfileManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Captured additive Nova-only preview. Create-only explicit confirmation, never apply/activate.
 * Moving away, resizing or losing focus invalidates pending bytes; returning never revives them.
 */
final class ProfileUpgradeScreen extends Screen {
    private final Screen back;
    private final ProfileManager profiles;
    private final String target;
    private final ProfileManager.Transfer preview;
    private ProfileManager.Transfer pending;
    private Button confirm,previous,next;
    private int page;
    private boolean initialized;
    private String notice="Nur Ergänzungen unten · bestehende Werte bleiben erhalten · keine Aktivierung";
    ProfileUpgradeScreen(Screen back,ProfileManager profiles,String target,ProfileManager.Transfer preview){
        super(Component.literal("Unknown Nova · Profil-Ergänzung"));
        if(preview.additions().isEmpty())throw new IllegalArgumentException("Keine Ergänzungsvorschau");
        this.back=back;this.profiles=profiles;this.target=dev.unknownnova.core.profiles.ProfileCodec.name(target);this.preview=preview;this.pending=preview;
    }
    private int rows(){return Math.max(1,Math.min(8,(height-148)/28));}
    private void discard(){pending=null;if(confirm!=null)confirm.active=false;}
    private void bounds(){page=Math.max(0,Math.min(page,(preview.additions().size()-1)/rows()));previous.active=page>0;next.active=(page+1)*rows()<preview.additions().size();}
    @Override protected void init(){
        if(initialized){discard();notice="Vorschau nach Größen-/Screenänderung verworfen; zurück und neu prüfen";}initialized=true;
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;bounds();}).bounds(12,height-82,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;bounds();}).bounds(52,height-82,36,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Neu speichern"),b->{
            if(pending==null)return;
            if(!minecraft.isWindowActive()){discard();notice="Fokus verloren; zurück und erneut prüfen";return;}
            var captured=pending;discard();
            try{profiles.writeTransfer(target,captured);notice="Neu gespeichert: "+target+" · nicht geladen/aktiviert; Quelle unverändert";}
            catch(java.nio.file.FileAlreadyExistsException exists){notice="Ziel existiert bereits; nichts überschrieben. Zurück und anderen Namen wählen";}
            catch(java.io.IOException | IllegalArgumentException failure){notice="Speichern abgelehnt/fehlgeschlagen; keine Aktivierung oder automatische Wiederholung";}
        }).bounds(12,height-54,Math.max(1,width-116),20).build());confirm.active=pending!=null;
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());bounds();
    }
    @Override public void tick(){if(pending!=null && !minecraft.isWindowActive()){discard();notice="Fokus verloren; zurück und erneut prüfen";}super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        if(pending!=null && !minecraft.isWindowActive())discard();
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,"UNKNOWN NOVA / PROFIL ERGÄNZEN",12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth("Neue Datei: "+target+" · "+preview.additions().size()+" eingebaute Standardwerte",width-24),12,34,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth("Keine automatische Migration oder Übernahme aktueller Sitzungswerte",width-24),12,52,0xffffca80);
        for(int i=page*rows();i<Math.min(preview.additions().size(),(page+1)*rows());i++){
            var entry=preview.additions().get(i);int y=74+(i%rows())*28;
            g.text(font,font.plainSubstrByWidth(entry.key(),width-24),12,y,NovaTheme.TEXT);
            g.text(font,"Standard: "+entry.encodedDefault(),12,y+11,NovaTheme.MUTED);
        }
        g.text(font,"Seite "+(page+1)+" / "+(((preview.additions().size()-1)/rows())+1),100,height-76,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
