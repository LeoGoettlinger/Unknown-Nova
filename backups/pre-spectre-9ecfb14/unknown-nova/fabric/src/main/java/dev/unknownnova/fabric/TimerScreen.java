package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.features.timers.CountdownDuration;
import dev.unknownnova.core.features.timers.CountdownTimers;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Own native controls. No Donut/Spectre workspace, assets or widgets copied. */
final class TimerScreen extends Screen {
    private final ModuleRegistry modules;
    private final ProgressTimerModule feature;
    private final Screen back;
    private final String[] drafts = new String[CountdownTimers.COUNT];
    private Button toggle,confirm,clear;
    private enum Page { TIMERS, TOOLS, HISTORY }
    private Page page=Page.TIMERS;
    private int selected,historyPage;
    private CountdownTimers.DurationCopy pending;
    private long clearRevision=-1,contextRevision,viewGeneration;
    private net.minecraft.client.multiplayer.ClientLevel contextLevel;
    private net.minecraft.client.multiplayer.ClientPacketListener contextConnection;
    private void discard(){pending=null;clearRevision=-1;if(confirm!=null)confirm.active=false;if(clear!=null)clear.setMessage(Component.literal("Verlauf leeren"));}
    private void captureContext(){contextLevel=minecraft.level;contextConnection=minecraft.getConnection();contextRevision=modules.revision();}
    private boolean contextCurrent(){return minecraft.gui.screen()==this && minecraft.isWindowActive() && contextLevel==minecraft.level && contextConnection==minecraft.getConnection() && contextRevision==modules.revision();}
    private void guard(){if(pending!=null && (!contextCurrent() || !pending.current()) || clearRevision>=0 && (!contextCurrent() || clearRevision!=feature.timers().completionRevision())){discard();if(page==Page.HISTORY)clearButton(left(),-1);notice="Vorschau geändert/verlassen · erneut prüfen";}}
    private void show(Page next){discard();page=next;rebuildWidgets();}
    private int left(){return Math.max(8,(width-304)/2);}
    private int historyRows(){return Math.max(1,Math.min(6,(height-138)/22));}
    private java.util.List<CountdownTimers.Completion> history(){return feature.timers().completions().reversed();}
    private String notice = "Dauer ändern pausiert und setzt nur den gewählten Timer zurück.";
    TimerScreen(ModuleRegistry modules, ProgressTimerModule feature) {
        this(modules,feature,null);
    }
    TimerScreen(ModuleRegistry modules, ProgressTimerModule feature, Screen back) {
        super(Component.literal("Unknown Nova · Progress Timers")); this.modules = modules; this.feature = feature; this.back = back;
        for (int i = 0; i < drafts.length; i++) drafts[i] = CountdownDuration.format(feature.timers().durationSeconds(i));
    }
    @Override protected void init() {
        discard();viewGeneration++;confirm=null;clear=null;
        int x=left();
        if(page==Page.TOOLS){tools(x);navigation(x);return;}
        if(page==Page.HISTORY){historyControls(x);navigation(x);return;}
        toggle = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (modules.state(ProgressTimerModule.ID) == ModuleRegistry.State.FAULTED) { modules.resetFault(ProgressTimerModule.ID); notice = "Fehler zurückgesetzt. Erneut bewusst einschalten."; }
            else if (feature.active()) modules.disable(ProgressTimerModule.ID); else modules.enable(ProgressTimerModule.ID);
            label();
        }).bounds(x, 35, 200, 20).build());
        label();
        addRenderableWidget(Button.builder(Component.literal("Fortschritt"),b->minecraft.gui.setScreen(new ProgressScreen(this,feature))).bounds(x+204,35,96,20).build());
        for (int i = 0; i < CountdownTimers.COUNT; i++) {
            final int index = i; int y = 76 + i * 42;
            EditBox duration = addRenderableWidget(new EditBox(font, x, y, 78, 20, Component.literal("Timer " + (i + 1) + " Dauer HH:MM:SS")));
            duration.setMaxLength(8); duration.setValue(drafts[i]); duration.setResponder(v -> drafts[index] = v);
            addRenderableWidget(Button.builder(Component.literal("Setzen"), b -> {
                var parsed = CountdownDuration.parse(duration.getValue());
                if (parsed.isEmpty()) { notice = "Ungültige Dauer: HH:MM:SS, 00:00:01 bis 99:59:59."; return; }
                feature.timers().setDurationSeconds(index, parsed.getAsInt());
                duration.setValue(CountdownDuration.format(parsed.getAsInt())); notice = "Timer " + (index + 1) + " pausiert und zurückgesetzt.";
            }).bounds(x + 82, y, 52, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Start/Pause"), b -> {
                if (feature.timers().running(index)) feature.timers().pause(index);
                else if (feature.active()) feature.start(index);
                else notice = "Zuerst das Modul bewusst einschalten; kein automatischer Start.";
            }).bounds(x + 138, y, 96, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Reset"), b -> feature.timers().reset(index)).bounds(x + 238, y, 62, 20).build());
        }
        navigation(x);
    }
    private void navigation(int x){
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(x,height-32,90,20).build());
        addRenderableWidget(Button.builder(Component.literal(page==Page.TOOLS?"Timer":"Werkzeuge"),b->show(page==Page.TOOLS?Page.TIMERS:Page.TOOLS)).bounds(x+94,height-32,100,20).build());
        addRenderableWidget(Button.builder(Component.literal(page==Page.HISTORY?"Timer":"Verlauf"),b->show(page==Page.HISTORY?Page.TIMERS:Page.HISTORY)).bounds(x+198,height-32,102,20).build());
    }
    private void tools(int x){
        long generation=viewGeneration;int index=selected;
        addRenderableWidget(Button.builder(Component.literal("Timer wählen: "+(selected+1)),b->{discard();selected=(selected+1)%CountdownTimers.COUNT;rebuildWidgets();}).bounds(x,35,184,20).build());
        addRenderableWidget(Button.builder(Component.literal("Darstellung"),b->minecraft.gui.setScreen(new ProgressScreen.Appearance(this,feature))).bounds(x+188,35,112,20).build());
        for(int direction:new int[]{-1,1})addRenderableWidget(Button.builder(Component.literal(direction<0?"−60 s Restzeit":"+60 s Restzeit"),b->{
            if(generation!=viewGeneration || !minecraft.isWindowActive() || minecraft.gui.screen()!=this)return;discard();
            feature.timers().adjustRemainingSeconds(index,direction*60);notice="Nur Restzeit korrigiert · kein Start · Vorgabe unverändert";
        }).bounds(x+(direction<0?0:154),76,146,20).build());
        addRenderableWidget(Button.builder(Component.literal("Vorgabe auf andere prüfen"),b->{
            if(generation!=viewGeneration || !minecraft.isWindowActive() || minecraft.gui.screen()!=this)return;discard();
            try{pending=feature.timers().prepareDurationCopy(index);captureContext();copyConfirmation(x,pending);notice="Zwei pausierte Ziele zurücksetzen · Quelle bleibt unverändert";}
            catch(IllegalStateException busy){notice="Ziel-Timer zuerst selbst pausieren · nichts kopiert";}
        }).bounds(x,104,300,20).build());
        copyConfirmation(x,null);
    }
    private void copyConfirmation(int x,CountdownTimers.DurationCopy captured){
        if(confirm!=null)removeWidget(confirm);
        long generation=viewGeneration;
        confirm=addRenderableWidget(Button.builder(Component.literal("Kopie bestätigen"),b->{
            if(generation!=viewGeneration || pending!=captured || captured==null || confirm!=b)return;
            boolean valid=contextCurrent();discard();if(!valid)return;
            notice=feature.timers().apply(captured)?"Zwei Zielvorgaben kopiert und pausiert zurückgesetzt":"Timer geändert · nichts kopiert";
            for(int i=0;i<drafts.length;i++)drafts[i]=CountdownDuration.format(feature.timers().durationSeconds(i));
        }).bounds(x,164,300,20).build());confirm.active=captured!=null;
    }
    private void historyControls(int x){
        historyPage=Math.max(0,Math.min(historyPage,Math.max(0,(history().size()-1)/historyRows())));
        addRenderableWidget(Button.builder(Component.literal("<"),b->{discard();historyPage=Math.max(0,historyPage-1);rebuildWidgets();}).bounds(x,height-88,36,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->{discard();historyPage=Math.min(Math.max(0,(history().size()-1)/historyRows()),historyPage+1);rebuildWidgets();}).bounds(x+40,height-88,36,20).build());
        clearButton(x,-1);
    }
    private void clearButton(int x,long capturedRevision){
        if(clear!=null)removeWidget(clear);
        long generation=viewGeneration;
        clear=addRenderableWidget(Button.builder(Component.literal(capturedRevision<0?"Verlauf leeren":"Leeren bestätigen"),b->{
            if(generation!=viewGeneration || clear!=b || minecraft.gui.screen()!=this || !minecraft.isWindowActive())return;
            if(capturedRevision<0){
                discard();captureContext();clearRevision=feature.timers().completionRevision();clearButton(x,clearRevision);
            }else{
                if(clear!=b || clearRevision!=capturedRevision)return;
                boolean valid=contextCurrent() && capturedRevision==feature.timers().completionRevision();discard();
                if(valid){feature.timers().clearCompletions();historyPage=0;notice="Nur RAM-Verlauf geleert · Timer unverändert";}
                clearButton(x,-1);
            }
        }).bounds(x+80,height-88,220,20).build());clear.active=!history().isEmpty();
    }
    private void label() { toggle.setMessage(Component.literal("Progress Timers · " + modules.state(ProgressTimerModule.ID))); }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xcc0e0d15);
        NovaTheme.rounded(graphics,6,6,width-12,height-12,8,NovaTheme.PANEL);
        guard();int x=left();
        graphics.text(font, "UNKNOWN NOVA · PROGRESS TIMERS", x, 15, NovaTheme.TEXT);
        if(page==Page.TOOLS){
            graphics.text(font,"Timer "+(selected+1)+" · Rest "+feature.timers().formatted(selected)+" · "+(feature.timers().running(selected)?"läuft":"pausiert"),x,64,NovaTheme.MUTED);guard();
            if(pending!=null)for(int i=0;i<pending.targets().size();i++){var t=pending.targets().get(i);graphics.text(font,font.plainSubstrByWidth("T"+(t.timer()+1)+": "+CountdownDuration.format(t.configuredSeconds())+" → "+CountdownDuration.format(pending.seconds())+" · Rest reset",300),x,132+i*14,NovaTheme.MUTED);}
        }else if(page==Page.HISTORY){
            var entries=history();historyPage=Math.max(0,Math.min(historyPage,Math.max(0,(entries.size()-1)/historyRows())));
            graphics.text(font,"Lokal beobachtete Abläufe · "+entries.size()+" / 16 · Seite "+(historyPage+1),x,35,NovaTheme.MUTED);
            for(int i=historyPage*historyRows();i<Math.min(entries.size(),(historyPage+1)*historyRows());i++){var e=entries.get(i);graphics.text(font,font.plainSubstrByWidth("#"+e.id()+" · Timer "+(e.timer()+1)+" · Vorgabe "+CountdownDuration.format(e.configuredSeconds()),300),x,54+(i%historyRows())*22,NovaTheme.TEXT);}
            clear.active=!entries.isEmpty();
        }else for (int i = 0; i < CountdownTimers.COUNT; i++) graphics.text(font, "Timer " + (i + 1) + " · " + feature.timers().formatted(i) + (feature.timers().running(i) ? " · läuft" : " · pausiert"), x, 64 + i * 42, NovaTheme.MUTED);
        graphics.text(font, font.plainSubstrByWidth(notice, Math.max(1, width - 16)), 8, height - 47, NovaTheme.MUTED);
        NovaTheme.prepare(children());
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        NovaTheme.buttons(graphics,font,children());
    }
    @Override public void tick(){guard();super.tick();}
    @Override public void removed(){discard();super.removed();}
    @Override public void onClose(){discard();minecraft.gui.setScreen(back!=null?back:new NovaScreen(modules,feature));}
    @Override public boolean isPauseScreen() { return false; }
}
