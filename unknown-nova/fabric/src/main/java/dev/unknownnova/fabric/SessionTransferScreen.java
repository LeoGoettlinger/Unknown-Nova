package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Two explicit definition-only exchanges sharing one captured review, never a runtime framework.
 * Opening does not read clipboard; confirmation never reads it again. No activation or files.
 */
final class SessionTransferScreen extends Screen {
    private interface Source {
        String title();String warning();long revision();boolean empty();
        Capture imported(String text);Capture exported();
    }
    private record Capture(List<String> rows,String exportText,BooleanSupplier current,BooleanSupplier append){
        Capture{rows=List.copyOf(rows);}
    }
    static SessionTransferScreen sounds(Screen back,SoundDetectorModule module){
        var model=module.routes();
        return new SessionTransferScreen(back,new Source(){
            public String title(){return "Sound-Regeltransfer";}
            public String warning(){return "Reihenfolge zählt · neue Regeln hinten · keine Audiosteuerung";}
            public long revision(){return model.revision();}public boolean empty(){return model.rules().isEmpty();}
            public Capture imported(String text){var plan=model.prepareImport(SessionExchange.sounds(text));return new Capture(soundRows(plan.entries()),null,plan::current,()->model.append(plan));}
            public Capture exported(){long revision=model.revision();var entries=model.rules().stream().map(r->new SoundRoutes.Draft(r.pattern(),r.route(),r.cooldownMillis())).toList();return new Capture(soundRows(entries),SessionExchange.sounds(entries),()->model.revision()==revision,()->false);}
        });
    }
    static SessionTransferScreen watch(Screen back,ObservationModules module){
        var model=module.watch();
        return new SessionTransferScreen(back,new Source(){
            public String title(){return "Beobachtungslistentransfer";}
            public String warning(){return "Namen/UUIDs sichtbar · nur Eingaben, kein Staff-/Onlinebeweis";}
            public long revision(){return model.revision();}public boolean empty(){return model.members().isEmpty();}
            public Capture imported(String text){var plan=model.prepareImport(SessionExchange.watch(text));return new Capture(plan.entries(),null,plan::current,()->model.append(plan));}
            public Capture exported(){long revision=model.revision();var entries=model.inputs();return new Capture(entries,SessionExchange.watch(entries),()->model.revision()==revision,()->false);}
        });
    }
    private static List<String> soundRows(List<SoundRoutes.Draft> entries){var result=new ArrayList<String>();for(int i=0;i<entries.size();i++){var r=entries.get(i);result.add((i+1)+". "+r.pattern());result.add(r.route().label()+" · "+r.cooldownMillis()+" ms");}return result;}
    private final Screen back;private final Source source;
    private Capture pending;
    private net.minecraft.client.multiplayer.ClientLevel level;
    private net.minecraft.client.multiplayer.ClientPacketListener connection;
    private Button confirm,previous,next,importButton,exportButton;
    private int page;
    private String notice="Nova v1 · max. 8 KiB · RAM · Prüfen, dann separat bestätigen";
    private SessionTransferScreen(Screen back,Source source){super(Component.literal("Unknown Nova · "+source.title()));this.back=back;this.source=source;}
    private int rows(){return Math.max(1,Math.min(12,(height-166)/14));}
    private boolean ready(){return minecraft.level!=null && minecraft.player!=null && minecraft.getConnection()!=null;}
    private boolean current(){return pending!=null && ready() && minecraft.level==level && minecraft.getConnection()==connection && pending.current().getAsBoolean();}
    private void discard(){pending=null;level=null;connection=null;page=0;if(confirm!=null)confirm.active=false;}
    @Override protected void init(){
        discard();int third=Math.max(1,(width-32)/3);
        importButton=addRenderableWidget(Button.builder(Component.literal("Import prüfen"),b->prepare(true)).bounds(12,42,third,20).build());
        exportButton=addRenderableWidget(Button.builder(Component.literal("Export prüfen"),b->prepare(false)).bounds(16+third,42,third,20).build());
        confirm=addRenderableWidget(Button.builder(Component.literal("Bestätigen"),b->{
            var captured=pending;boolean valid=current() && minecraft.isWindowActive();discard();
            if(!valid){notice="Kontext geändert · erneut prüfen";paging();return;}
            try{
                if(captured.exportText()!=null){minecraft.keyboardHandler.setClipboard(captured.exportText());notice="Erfasste Eingaben kopiert · keine Aktivierung/Speicherung";}
                else notice=captured.append().getAsBoolean()?"Nur angehängt · Module unverändert · nur Sitzung":"Liste geändert · erneut prüfen";
            }catch(IllegalArgumentException unavailable){notice="Liste inzwischen unpassend · nichts angehängt";}
            paging();
        }).bounds(20+2*third,42,third,20).build());confirm.active=false;
        previous=addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;paging();}).bounds(12,height-54,36,20).build());
        next=addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;paging();}).bounds(52,height-54,36,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(width-92,height-54,80,20).build());guard();paging();
    }
    private void prepare(boolean importing){
        discard();if(!ready() || !minecraft.isWindowActive()){notice="Aktiver Spielkontext erforderlich";paging();return;}
        try{
            pending=importing?source.imported(minecraft.keyboardHandler.getClipboard()):source.exported();
            level=minecraft.level;connection=minecraft.getConnection();confirm.active=true;
            notice=importing?"Eingefrorene Eingaben · Anhängen bestätigen · kein Ersetzen":"Eingefrorener Export · Kopieren bestätigen";
        }catch(IllegalArgumentException invalid){discard();notice="Ungültig, doppelt, falscher Typ/Version oder Liste voll";}
        paging();
    }
    /** Wrap captured definitions by actual font width; never hide a long pattern suffix
     * behind clipping in a confirmation preview. Returned lines are immutable test/read data. */
    List<String> previewLines(){
        if(pending==null)return List.of();var result=new ArrayList<String>();
        for(String line:pending.rows()){
            while(!line.isEmpty()){
                String part=font.plainSubstrByWidth(line,Math.max(1,width-24));
                if(part.isEmpty())part=line.substring(0,1);
                result.add(part);line=line.substring(part.length());
            }
        }
        return List.copyOf(result);
    }
    private void paging(){if(previous==null)return;int size=previewLines().size();page=Math.max(0,Math.min(page,Math.max(0,(size-1)/rows())));previous.active=page>0;next.active=(page+1)*rows()<size;}
    private void guard(){
        if(pending!=null && (!current() || !minecraft.isWindowActive())){discard();notice="Vorschau verworfen · Welt/Liste/Fokus geändert";paging();}
        if(importButton!=null){importButton.active=ready();exportButton.active=ready() && !source.empty();}
    }
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        guard();g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        g.text(font,font.plainSubstrByWidth("UNKNOWN NOVA / "+source.title(),width-24),12,16,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(source.warning(),width-24),12,72,0xffffca80);
        var lines=previewLines();
        for(int i=page*rows();i<Math.min(lines.size(),(page+1)*rows());i++)g.text(font,font.plainSubstrByWidth(lines.get(i),width-24),12,90+(i%rows())*14,NovaTheme.TEXT);
        g.text(font,"Vorschauzeilen "+lines.size()+" · Seite "+(page+1),100,height-76,NovaTheme.MUTED);
        g.text(font,font.plainSubstrByWidth(notice,width-24),12,height-24,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
}
