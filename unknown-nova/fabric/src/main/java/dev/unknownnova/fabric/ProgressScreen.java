package dev.unknownnova.fabric;

import dev.unknownnova.core.features.timers.ProgressMilestones;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Own native manual progress editor; no donor widgets, shader, assets or disk state. */
final class ProgressScreen extends Screen {
    private final Screen back;
    private final ProgressTimerModule module;
    private String notice="Manuelle Werte · Profile separat speichern · keine Basiserkennung.";
    ProgressScreen(Screen back,ProgressTimerModule module){super(Component.literal("Unknown Nova · Fortschritt"));this.back=back;this.module=module;}
    @Override protected void init(){
        int x=Math.max(8,(width-300)/2),top=stageTop(),step=rowStep();
        for(int i=0;i<=ProgressMilestones.STAGES;i++){
            final int stage=i;
            addRenderableWidget(Button.builder(Component.literal(stage+" / 3"),b->{module.milestones().setCompleted(stage);notice="Fortschritt manuell: "+stage+" / 3. Timer unverändert.";}).bounds(x+i*76,top,72,20).build());
        }
        field(x,top+step,"Funde 0–999999",Integer.toString(module.milestones().bases()),value->module.milestones().setBases(Integer.parseInt(value)));
        field(x,top+2*step,"Position X %",Double.toString(module.milestones().xPercent()),value->module.milestones().setXPercent(Double.parseDouble(value)));
        field(x,top+3*step,"Position Y %",Double.toString(module.milestones().yPercent()),value->module.milestones().setYPercent(Double.parseDouble(value)));
        addRenderableWidget(Button.builder(Component.literal("Position zurücksetzen"),b->{module.milestones().resetPosition();rebuildWidgets();notice="HUD-Position zurückgesetzt, andere Werte unverändert.";}).bounds(x,top+4*step,200,20).build());
        addRenderableWidget(Button.builder(Component.literal("Vorschau"),b->minecraft.gui.setScreen(new Preview(this,module))).bounds(x+204,top+4*step,96,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(x,height-28,90,20).build());
    }
    private int stageTop(){return height<240?40:52;}
    private int rowStep(){return Math.max(20,Math.min(38,(height-stageTop()-76)/4));}
    private void field(int x,int y,String title,String value,java.util.function.Consumer<String> setter){
        EditBox field=addRenderableWidget(new EditBox(font,x+132,y,82,20,Component.literal(title)));
        field.setMaxLength(24);field.setValue(value);
        addRenderableWidget(Button.builder(Component.literal("Setzen"),b->{
            try{setter.accept(field.getValue());notice="Gesetzt: "+title+". Timer unverändert.";}
            catch(IllegalArgumentException error){notice="Ungültig: "+title+". Bisheriger Wert bleibt erhalten.";}
        }).bounds(x+218,y,82,20).build());
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        int x=Math.max(8,(width-300)/2),top=stageTop(),step=rowStep();
        g.text(font,"UNKNOWN NOVA / FORTSCHRITT",x,15,NovaTheme.TEXT);
        g.text(font,"Stufen: "+module.milestones().completed()+" / 3 · keine automatische Erkennung",x,top-14,NovaTheme.MUTED);
        g.text(font,"Funde 0–999999",x,top+step+6,NovaTheme.TEXT);g.text(font,"Position X 0–100 %",x,top+2*step+6,NovaTheme.TEXT);g.text(font,"Position Y 0–100 %",x,top+3*step+6,NovaTheme.TEXT);
        if(top+4*step+30<=height-42)g.text(font,font.plainSubstrByWidth(notice,width-16),8,height-42,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
    }
    @Override public void onClose(){minecraft.gui.setScreen(back);}
    @Override public boolean isPauseScreen(){return false;}
    static final class Preview extends Screen {
        private final Screen back;private final ProgressTimerModule module;
        Preview(Screen back,ProgressTimerModule module){super(Component.literal("Unknown Nova · HUD-Vorschau"));this.back=back;this.module=module;}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            g.fill(0,0,width,height,0xcc0e0d15);
            var bounds=module.milestones().layout(width,height);
            TimerHud.draw(g,module,bounds);
            // No automatic activation/start: this is a view of the current session state only.
            g.text(font,"VORSCHAU · Esc: zurück · Position im Editor ändern",8,bounds.y()+bounds.height()>height-24?8:height-12,NovaTheme.TEXT);
            super.extractRenderState(g,mx,my,delta);
        }
        @Override public void onClose(){minecraft.gui.setScreen(back);}
        @Override public boolean isPauseScreen(){return false;}
    }
}
