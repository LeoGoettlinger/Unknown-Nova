package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleDefinition;
import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shared settings/reset surface instead of a copied settings tree per donor client. */
final class ModuleSettingsScreen extends Screen {
    private final Screen back;
    private final ModuleRegistry registry;
    private final ModuleDefinition definition;
    private final SoundDetectorModule sounds;
    private final ObservationModules observations;
    private int page;
    private String reveal;
    static ModuleSettingsScreen reveal(Screen back,ModuleRegistry registry,ModuleDefinition definition,String settingId,SoundDetectorModule sounds,ObservationModules observations){
        if(definition.settings().stream().noneMatch(s->s.id().equals(settingId)))throw new IllegalArgumentException("Unknown setting");
        var screen=new ModuleSettingsScreen(back,registry,definition,sounds,observations);screen.reveal=settingId;return screen;
    }
    private int rows(){return Math.max(1,(height-90-firstRow())/36);}
    private int pages(){return Math.max(1,(definition.settings().size()+rows()-1)/rows());}
    private java.util.List<Setting<?>> visible(){return definition.settings().subList(page*rows(),Math.min(definition.settings().size(),(page+1)*rows()));}
    private String notice="Ungültige Werte werden verworfen; keine automatische Aktivierung.";
    ModuleSettingsScreen(Screen back,ModuleRegistry registry,ModuleDefinition definition) {
        this(back,registry,definition,null);
    }
    ModuleSettingsScreen(Screen back,ModuleRegistry registry,ModuleDefinition definition,SoundDetectorModule sounds) {
        this(back,registry,definition,sounds,null);
    }
    ModuleSettingsScreen(Screen back,ModuleRegistry registry,ModuleDefinition definition,SoundDetectorModule sounds,ObservationModules observations) {
        super(Component.literal(definition.title()));this.back=back;this.registry=registry;this.definition=definition;this.sounds=sounds;this.observations=observations;
    }
    @Override protected void init() {
        if(reveal!=null)for(int i=0;i<definition.settings().size();i++)if(definition.settings().get(i).id().equals(reveal))page=i/rows();
        page=Math.max(0,Math.min(page,pages()-1));
        int x=Math.max(12,(width-296)/2);int y=firstRow();
        for(var setting:visible()) {
            final int row=y;
            if(!setting.choices().isEmpty()){
                var choice=addRenderableWidget(Button.builder(Component.literal(choiceLabel(setting)),b->{cycleChoice(setting);b.setMessage(Component.literal(choiceLabel(setting)));}).bounds(x,row,296,24).build());
                if(setting.id().equals(reveal))setInitialFocus(choice);
            } else if(setting.value() instanceof Boolean) {
                var toggle=addRenderableWidget(Button.builder(Component.literal(setting.title()+": "+setting.value()),b->{
                    setBoolean(setting);b.setMessage(Component.literal(setting.title()+": "+setting.value()));
                }).bounds(x,row,296,24).build());
                if(setting.id().equals(reveal))setInitialFocus(toggle);
            } else {
                EditBox field=addRenderableWidget(new EditBox(font,x+152,row,78,20,Component.literal(setting.title())));
                field.setMaxLength(setting.value() instanceof String?640:24);field.setValue(setting.value().toString());if(setting.id().equals(reveal))setInitialFocus(field);
                addRenderableWidget(Button.builder(Component.literal("Setzen"),b->{
                    try { setNumber(setting,field.getValue());field.setValue(setting.value().toString());notice="Gesetzt: "+setting.title(); }
                    catch(RuntimeException invalid) { notice="Ungültig oder außerhalb des erlaubten Bereichs: "+setting.title(); }
                }).bounds(x+234,row,62,20).build());
            }
            y+=36;
        }
        if(pages()>1){
            addRenderableWidget(Button.builder(Component.literal("<"),b->{reveal=null;page=Math.max(0,page-1);rebuildWidgets();}).bounds(x,height-84,40,20).build());
            addRenderableWidget(Button.builder(Component.literal(">"),b->{reveal=null;page=Math.min(pages()-1,page+1);rebuildWidgets();}).bounds(x+44,height-84,40,20).build());
        }
        if(UtilityHudModules.IDS.contains(definition.id()) && UtilityHudModules.forRegistry(registry)!=null){
            var utility=UtilityHudModules.forRegistry(registry);
            addRenderableWidget(Button.builder(Component.literal("Nutzwerkzeuge"),b->{if(minecraft.gui.screen()==this && minecraft.isWindowActive() && UtilityHudModules.forRegistry(registry)==utility)minecraft.gui.setScreen(new UtilityToolsScreen(this,registry,utility,definition.id()));}).bounds(x+156,height-84,140,20).build());
        }
        if(AdventureHudModules.IDS.contains(definition.id()) && AdventureHudModules.forRegistry(registry)!=null){
            var adventure=AdventureHudModules.forRegistry(registry);
            addRenderableWidget(Button.builder(Component.literal("Abenteuerwerkzeuge"),b->{if(minecraft.gui.screen()==this && AdventureHudModules.forRegistry(registry)==adventure)minecraft.gui.setScreen(new AdventureToolsScreen(this,registry,adventure,definition.id()));}).bounds(x+156,height-84,140,20).build());
        }
        if(FieldHudModules.IDS.contains(definition.id()) && FieldHudModules.forRegistry(registry)!=null){
            var field=FieldHudModules.forRegistry(registry);
            addRenderableWidget(Button.builder(Component.literal("Sitzungsdaten ansehen"),b->{if(minecraft.gui.screen()==this && FieldHudModules.forRegistry(registry)==field)minecraft.gui.setScreen(ValueReviewScreen.fieldSession(this,field.sessionLines(definition.id())));}).bounds(x+156,height-84,140,20).build());
        }
        if(definition.id().equals("auto-respawn"))addRenderableWidget(Button.builder(Component.literal("Respawn-Verlauf"),b->minecraft.gui.setScreen(new RespawnHistoryScreen(this,UtilityModules.currentRespawns()))).bounds(x+156,height-84,140,20).build());
        if(definition.id().equals("sound-detector") && sounds!=null)addRenderableWidget(Button.builder(Component.literal("Sound-Verlauf"),b->minecraft.gui.setScreen(new SoundHistoryScreen(this,sounds))).bounds(x+156,height-84,140,20).build());
        if(ObservationModules.IDS.contains(definition.id()) && observations!=null)addRenderableWidget(Button.builder(Component.literal("Beobachtungen"),b->minecraft.gui.setScreen(new ObservationScreen(this,observations,definition.id().equals("amethyst-scanner")?1:0))).bounds(x+156,height-84,140,20).build());
        addRenderableWidget(Button.builder(Component.literal("Modulfehler zurücksetzen"),b->{
            if(registry.state(definition.id())==ModuleRegistry.State.FAULTED) {registry.resetFault(definition.id());notice="Fehler zurückgesetzt; Modul bleibt aus.";}
            else notice="Kein Modulfehler vorhanden.";
        }).bounds(x,height-58,136,20).build());
        addRenderableWidget(Button.builder(Component.literal("Standards prüfen"),b->minecraft.gui.setScreen(ValueReviewScreen.reset(this,registry,definition.id()))).bounds(x+140,height-58,156,20).build());
        addRenderableWidget(Button.builder(Component.literal("Zurück"),b->minecraft.gui.setScreen(back)).bounds(x,height-32,80,20).build());
        addRenderableWidget(Button.builder(Component.literal("Werte finden"),b->minecraft.gui.setScreen(new SettingsBrowserScreen(this,registry,definition,sounds,observations))).bounds(x+84,height-32,212,20).build());
    }
    private static String choiceLabel(Setting<?> setting){return setting.title()+": "+setting.choices().get((Integer)setting.value());}
    @SuppressWarnings("unchecked") private static void cycleChoice(Setting<?> setting){((Setting<Integer>)setting).set(((Integer)setting.value()+1)%setting.choices().size());}
    @SuppressWarnings("unchecked") private static void setBoolean(Setting<?> setting) {((Setting<Boolean>)setting).set(!((Boolean)setting.value()));}
    @SuppressWarnings("unchecked") private static void setNumber(Setting<?> setting,String text) {
        if(setting.value() instanceof Double) ((Setting<Double>)setting).set(Double.parseDouble(text));
        else if(setting.value() instanceof Integer) ((Setting<Integer>)setting).set(Integer.parseInt(text));
        else if(setting.value() instanceof String)((Setting<String>)setting).set(setting.id().equals("friends")?dev.unknownnova.core.features.combined.CombatRules.cleanFriends(text):dev.unknownnova.core.features.combined.ToolRules.cleanIds(text));
        else throw new IllegalArgumentException("Unsupported setting");
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta) {
        g.fill(0,0,width,height,0xcc0e0d15);NovaTheme.rounded(g,6,6,width-12,height-12,8,NovaTheme.PANEL);
        int x=Math.max(12,(width-296)/2);g.text(font,"UNKNOWN NOVA / "+definition.title(),x,18,NovaTheme.TEXT);
        g.text(font,font.plainSubstrByWidth(definition.description(),width-24),12,36,NovaTheme.MUTED);
        if(definition.id().equals("hud-privacy")) g.text(font,"Kein Vollschutz: Welt-Namen / Hände / Screens sichtbar!",12,50,0xffffca80);
        if(definition.id().equals("world-info")) g.text(font,"Koordinaten sichtbar! HUD Privacy → Nova-HUD zum Ausblenden.",12,50,0xffffca80);
        if(definition.id().equals("auto-respawn"))g.text(font,font.plainSubstrByWidth("Verlauf = lokaler Versuch, keine Serverbestätigung · Koordinaten!",width-24),12,50,0xffffca80);
        if(definition.id().equals("auto-replenish"))g.text(font,font.plainSubstrByWidth("RAM-Vorlagen bei GUI/Fokusverlust weg · keine Ursachenerkennung",width-24),12,50,0xffffca80);
        if(definition.id().equals("amethyst-scanner"))g.text(font,font.plainSubstrByWidth("Geladene Stichprobe · kein Basis-/Serverdatenbeweis!",width-24),12,50,0xffffca80);
        if(definition.id().equals("sound-detector"))g.text(font,"Nur lokale Wiedergabe, kein Spieler-/Basisnachweis!",12,50,0xffffca80);
        if(pages()>1)g.text(font,"Seite "+(page+1)+" / "+pages(),x+88,height-78,NovaTheme.MUTED);
        int y=firstRow();for(var setting:visible()) {if(setting.choices().isEmpty() && !(setting.value() instanceof Boolean)) g.text(font,font.plainSubstrByWidth(setting.title(),148),x,y+6,NovaTheme.TEXT);y+=36;}
        g.text(font,font.plainSubstrByWidth(notice,296),x,height-96,NovaTheme.MUTED);
        NovaTheme.prepare(children());super.extractRenderState(g,mouseX,mouseY,delta);NovaTheme.buttons(g,font,children());
    }
    private int firstRow() { return definition.id().equals("hud-privacy") || definition.id().equals("world-info") || definition.id().equals("sound-detector") || definition.id().equals("amethyst-scanner") || definition.id().equals("auto-replenish") || definition.id().equals("auto-respawn") ? 70 : 58; }
    @Override public void onClose() { minecraft.gui.setScreen(back); }
    @Override public boolean isPauseScreen(){return false;}
}
