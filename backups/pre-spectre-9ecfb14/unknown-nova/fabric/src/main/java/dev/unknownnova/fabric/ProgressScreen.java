package dev.unknownnova.fabric;

import dev.unknownnova.core.features.timers.ProgressMilestones;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;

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
        addRenderableWidget(Button.builder(Component.literal("Darstellung"),b->minecraft.gui.setScreen(new Appearance(this,module))).bounds(x+94,height-28,120,20).build());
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
    /** All appearance controls stay available while disabled; no activation or timer writes. */
    static final class Appearance extends Screen {
        private final Screen back;private final ProgressTimerModule module;
        private String notice="Nur Darstellung · Profile ausdrücklich speichern";
        Appearance(Screen back,ProgressTimerModule module){super(Component.literal("Unknown Nova · Progress Darstellung"));this.back=back;this.module=module;}
        private int left(){return Math.max(8,(width-300)/2);}
        private int top(){return height<240?40:58;}
        private String palette(){return "Palette: "+new String[]{"Nova","Ozean","Abend"}[module.milestones().appearance().palette()];}
        @Override protected void init(){
            int x=left(),y=top();var model=module.milestones();
            number(x,y,"HUD-Größe 50–200 %",model.appearance().scalePercent(),model::setScalePercent);
            addRenderableWidget(Button.builder(Component.literal(palette()),b->{model.setPalette((model.appearance().palette()+1)%3);b.setMessage(Component.literal(palette()));notice="Akzente geändert · Textfarbe bleibt unverändert";}).bounds(x+140,y+32,160,20).build());
            number(x,y+64,"Paneldeckkraft 0–100 %",model.appearance().opacityPercent(),model::setOpacityPercent);
            addRenderableWidget(Button.builder(Component.literal("Zurück"),b->onClose()).bounds(x,height-28,90,20).build());
            addRenderableWidget(Button.builder(Component.literal("Vorschau"),b->minecraft.gui.setScreen(new Preview(this,module))).bounds(x+204,height-28,96,20).build());
        }
        private void number(int x,int y,String title,int value,java.util.function.IntConsumer setter){
            EditBox box=addRenderableWidget(new EditBox(font,x+164,y,64,20,Component.literal(title)));box.setMaxLength(8);box.setValue(Integer.toString(value));
            addRenderableWidget(Button.builder(Component.literal("Setzen"),b->{try{setter.accept(Integer.parseInt(box.getValue()));notice="Darstellung geändert · Timer und Zähler unverändert";}catch(IllegalArgumentException invalid){notice="Ungültiger Wert · bisherige Darstellung bleibt";}}).bounds(x+232,y,68,20).build());
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
            int x=left(),y=top();g.text(font,"UNKNOWN NOVA / DARSTELLUNG",x,15,NovaTheme.TEXT);
            g.text(font,"HUD-Größe 50–200 %",x,y+6,NovaTheme.TEXT);g.text(font,"Akzentfarben",x,y+38,NovaTheme.TEXT);g.text(font,"Deckkraft 0–100 %",x,y+70,NovaTheme.TEXT);
            g.text(font,font.plainSubstrByWidth("Nur Panelhintergrund · Text und Balken bleiben lesbar",width-16),8,height-66,NovaTheme.MUTED);
            g.text(font,font.plainSubstrByWidth(notice,width-16),8,height-44,NovaTheme.MUTED);
            NovaTheme.prepare(children());super.extractRenderState(g,mx,my,delta);NovaTheme.buttons(g,font,children());
        }
        @Override public void onClose(){minecraft.gui.setScreen(back);}
        @Override public boolean isPauseScreen(){return false;}
    }
    static final class Preview extends Screen {
        private final Screen back;private final ProgressTimerModule module;
        private final ProgressMilestones.Drag drag;
        Preview(Screen back,ProgressTimerModule module){super(Component.literal("Unknown Nova · HUD-Vorschau"));this.back=back;this.module=module;drag=new ProgressMilestones.Drag(module.milestones());}
        @Override protected void init(){drag.cancel();} // resizing cancels only the unfinished gesture
        ProgressMilestones.Bounds previewBounds(){return drag.layout(width,height);}
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){
            if(!minecraft.isWindowActive()){drag.cancel();return false;}
            if(event.button()==0 && drag.begin(width,height,event.x(),event.y()))return true;
            return super.mouseClicked(event,doubled);
        }
        @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
            if(!minecraft.isWindowActive()){drag.cancel();return false;}
            if(event.button()==0 && drag.move(width,height,event.x(),event.y(),event.hasShiftDown()))return true;
            return super.mouseDragged(event,dx,dy);
        }
        @Override public boolean mouseReleased(MouseButtonEvent event){
            if(!minecraft.isWindowActive()){drag.cancel();return false;}
            if(event.button()==0 && drag.finish(width,height,event.x(),event.y(),event.hasShiftDown()))return true;
            return super.mouseReleased(event);
        }
        @Override public boolean keyPressed(KeyEvent event){
            if(!minecraft.isWindowActive()){drag.cancel();return false;}
            if(!event.hasControlDown() && !event.hasAltDown() && (event.isLeft() || event.isRight() || event.isUp() || event.isDown())){
                if(!drag.active()){
                    int step=event.hasShiftDown()?10:1;
                    module.milestones().nudge(width,height,event.isLeft()?-step:event.isRight()?step:0,event.isUp()?-step:event.isDown()?step:0);
                }
                return true; // never interleave a keyboard edit with an unfinished mouse gesture
            }
            return super.keyPressed(event);
        }
        @Override public void removed(){drag.cancel();super.removed();}
        @Override public void tick(){if(drag.active() && !minecraft.isWindowActive())drag.cancel();super.tick();}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            g.fill(0,0,width,height,0xcc0e0d15);
            if(drag.active() && !minecraft.isWindowActive())drag.cancel();
            var bounds=previewBounds();
            TimerHud.draw(g,module,bounds);
            boolean hover=mx>=bounds.x() && my>=bounds.y() && mx<bounds.x()+bounds.width() && my<bounds.y()+bounds.height();
            if(hover || drag.active()){
                int x=bounds.x(),y=bounds.y(),w=bounds.width(),h=bounds.height(),color=drag.active()?NovaTheme.TEXT:NovaTheme.ACCENT;
                g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);
                g.fill(x,y,x+1,y+h,color);g.fill(x+w-1,y,x+w,y+h,color);
            }
            // No automatic activation/start: this is a view of the current session state only.
            g.text(font,font.plainSubstrByWidth(drag.active()?"ZIEHEN · Shift: einrasten · Esc: abbrechen":"Pfeile: 1 px · Shift+Pfeile: 10 px · Shift+Ziehen: einrasten · Esc: zurück",Math.max(1,width-16)),8,bounds.y()+bounds.height()>height-24?8:height-12,NovaTheme.TEXT);
            super.extractRenderState(g,mx,my,delta);
        }
        @Override public void onClose(){drag.cancel();minecraft.gui.setScreen(back);}
        @Override public boolean isPauseScreen(){return false;}
    }
}
