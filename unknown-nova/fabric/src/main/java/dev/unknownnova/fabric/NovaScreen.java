package dev.unknownnova.fabric;

import dev.unknownnova.core.Category;
import dev.unknownnova.core.ModuleDefinition;
import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.WorkspaceQuery;
import dev.unknownnova.core.features.timers.ProgressTimerModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Original native GUI: sidebar, bounded metadata search and paginated module cards.
 * No third-party renderer, textures, fonts, ghost artwork or copied workspace widgets.
 */
final class NovaScreen extends Screen {
    private final ModuleRegistry modules;
    private final ProgressTimerModule timers;
    private final SoundDetectorModule sounds;
    private final ObservationModules observations;
    private final dev.unknownnova.core.profiles.ProfileManager profiles;
    private final List<Button> rows = new ArrayList<>();
    private EditBox search;
    private Category category;
    private int page;
    // Explicit Nova profiles may snapshot these; no automatic save/load or donor imports.
    // Accessed exclusively by native screen callbacks on the client thread; bounded by registry IDs.
    private static final java.util.Set<String> favorites = new dev.unknownnova.core.RevisionSet<>();
    static java.util.Set<String> favoriteState() { return favorites; }
    private boolean favoritesOnly;
    private String query = "";
    private int resultCount;
    private WorkspaceQuery.Filter stateFilter=WorkspaceQuery.Filter.ALL;
    private WorkspaceQuery.Sort sort=WorkspaceQuery.Sort.REGISTRY;
    private java.util.Map<String,ModuleRegistry.State> shownStates=java.util.Map.of();
    private java.util.Set<String> shownFavorites=java.util.Set.of();
    private String filterTitle(){return "Status: "+new String[]{"alle","an","aus","Fehler"}[stateFilter.ordinal()];}
    private String sortTitle(){return "Sort: "+new String[]{"Liste","Name","★ zuerst"}[sort.ordinal()];}
    private java.util.Map<String,ModuleRegistry.State> states(){var values=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var d:modules.definitions())values.put(d.id(),modules.state(d.id()));return java.util.Map.copyOf(values);}
    private void sync(){if(!shownStates.equals(states()) || !shownFavorites.equals(favorites))refreshRows();}
    private Button previous, next,filterButton;
    private String notice = "[-] Öffnen · Details: Einstellungen · keine Bypass-Garantie";
    NovaScreen(ModuleRegistry modules) { this(modules, null); }
    NovaScreen(ModuleRegistry modules, ProgressTimerModule timers) { this(modules,timers,null); }
    NovaScreen(ModuleRegistry modules, ProgressTimerModule timers,dev.unknownnova.core.profiles.ProfileManager profiles) { this(modules,timers,profiles,null); }
    NovaScreen(ModuleRegistry modules, ProgressTimerModule timers,dev.unknownnova.core.profiles.ProfileManager profiles,SoundDetectorModule sounds) { this(modules,timers,profiles,sounds,null); }
    NovaScreen(ModuleRegistry modules, ProgressTimerModule timers,dev.unknownnova.core.profiles.ProfileManager profiles,SoundDetectorModule sounds,ObservationModules observations) { super(Component.literal("Unknown Nova")); this.modules = modules; this.timers = timers; this.profiles=profiles;this.sounds=sounds;this.observations=observations; }
    @Override protected void init() {
        rows.clear();
        int side = Math.min(154, Math.max(88, width / 4));
        search = addRenderableWidget(new EditBox(font, side + 12, 20, Math.max(40, width - side - 24), 20, Component.literal("Module durchsuchen")));
        search.setMaxLength(128);
        search.setValue(query);
        search.setHint(Component.literal("Suche: Modul, Kategorie, Einstellung …"));
        search.setResponder(value -> { query = value; page = 0; refreshRows(); });
        int step = Math.max(1, Math.min(24, (height - 156) / (Category.values().length + 2)));
        addRenderableWidget(Button.builder(Component.literal("Alle Module"), b -> { category = null; favoritesOnly = false; stateFilter=WorkspaceQuery.Filter.ALL; page = 0; refreshRows(); }).bounds(10, 50, side - 20, Math.max(1,step - 2)).build());
        addRenderableWidget(Button.builder(Component.literal("★ Favoriten"), b -> { favoritesOnly = !favoritesOnly; page = 0; refreshRows(); }).bounds(10, 50 + step, side - 20, Math.max(1,step - 2)).build());
        int y = 50 + step * 2;
        for (var item : Category.values()) {
            addRenderableWidget(Button.builder(Component.literal(item.name()), b -> { category = item; page = 0; refreshRows(); }).bounds(10, y, side - 20, Math.max(1,step - 2)).build()); y += step;
        }
        previous = addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> { if (page > 0) page--; refreshRows(); }).bounds(side + 12, height - 52, 72, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal("Weiter"), b -> { page++; refreshRows(); }).bounds(Math.max(side + 88, width - 84), height - 52, 72, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Wegpunkte"),b->minecraft.gui.setScreen(new WaypointScreen(this,WaypointService.current()))).bounds(10,height-100,side-20,20).build());
        addRenderableWidget(Button.builder(Component.literal("HUD Layout"),b->minecraft.gui.setScreen(new HudLayoutScreen(this,modules))).bounds(10,height-76,side-20,20).build());
        if(profiles!=null)addRenderableWidget(Button.builder(Component.literal("Profile"),b->minecraft.gui.setScreen(new ProfileScreen(this,profiles))).bounds(10,height-52,side-20,20).build());
        addRenderableWidget(Button.builder(Component.literal("Modul-Tasten"),b->minecraft.gui.setScreen(new ModuleBindingsScreen(this,modules))).bounds(10,height-28,side-20,20).build());
        int cell=Math.max(1,(width-side-28)/2);
        filterButton=addRenderableWidget(Button.builder(Component.literal(filterTitle()),b->{stateFilter=WorkspaceQuery.Filter.values()[(stateFilter.ordinal()+1)%WorkspaceQuery.Filter.values().length];b.setMessage(Component.literal(filterTitle()));page=0;refreshRows();}).bounds(side+12,46,cell,16).build());
        addRenderableWidget(Button.builder(Component.literal(sortTitle()),b->{sort=WorkspaceQuery.Sort.values()[(sort.ordinal()+1)%WorkspaceQuery.Sort.values().length];b.setMessage(Component.literal(sortTitle()));page=0;refreshRows();}).bounds(side+16+cell,46,cell,16).build());
        refreshRows();
        setInitialFocus(search);
    }
    private int pageSize() { return Math.max(1, (height - 130) / 30); }
    private void refreshRows() {
        if (search == null || previous == null || next == null) return;
        for (var row : rows) removeWidget(row);
        rows.clear();
        if(filterButton!=null)filterButton.setMessage(Component.literal(filterTitle()));
        shownStates=states();shownFavorites=java.util.Set.copyOf(favorites);
        List<ModuleDefinition> found = WorkspaceQuery.find(modules.definitions(), search.getValue(), category,favoritesOnly,shownFavorites,shownStates,stateFilter,sort);
        resultCount = found.size();
        int size = pageSize();
        page = Math.max(0, Math.min(page, Math.max(0, (found.size() - 1) / size)));
        int side = Math.min(154, Math.max(88, width / 4));
        for (int i = page * size; i < Math.min(found.size(), (page + 1) * size); i++) {
            var definition = found.get(i);
            boolean timerRow = timers != null && definition.id().equals(ProgressTimerModule.ID);
            boolean details = timerRow || !definition.settings().isEmpty();
            rows.add(addRenderableWidget(Button.builder(Component.literal(favorites.contains(definition.id()) ? "★" : "☆"), b -> { if (!favorites.add(definition.id())) favorites.remove(definition.id()); refreshRows(); }).bounds(side+12,66+(i%size)*30,22,24).build()));
            var row = Button.builder(Component.literal(definition.title() + " · " + modules.state(definition.id())), b -> {
                if (modules.state(definition.id()) == ModuleRegistry.State.FAULTED) { notice = "Modulfehler · expliziter Reset vor erneutem Einschalten nötig"; return; }
                if (modules.state(definition.id()) == ModuleRegistry.State.ENABLED) modules.disable(definition.id()); else modules.enable(definition.id());
                refreshRows();
            }).bounds(side + 38, 66 + (i % size) * 30, Math.max(40, width - side - 50 - (details ? 76 : 0)), 24).build();
            rows.add(addRenderableWidget(row));
            if (details) rows.add(addRenderableWidget(Button.builder(Component.literal("Details"), b -> minecraft.gui.setScreen(timerRow ? new TimerScreen(modules, timers, this) : new ModuleSettingsScreen(this,modules,definition,sounds,observations))).bounds(width - 84, 66 + (i % size) * 30, 72, 24).build()));
        }
        previous.active = page > 0;
        next.active = (page + 1) * size < found.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        sync();int side = Math.min(154, Math.max(88, width / 4));
        NovaTheme.frame(graphics,width,height,side);
        graphics.text(font, "UNKNOWN NOVA", 10, 20, NovaTheme.TEXT);
        graphics.text(font, resultCount + " Module · Seite " + (page + 1), side + 12, height-64, NovaTheme.MUTED);
        if (resultCount == 0) graphics.text(font, "Keine passenden Module für diese Suche.", side + 12, 72, NovaTheme.MUTED);
        graphics.text(font, font.plainSubstrByWidth(notice, Math.max(1, width-side-24)), side+12, height - 18, NovaTheme.MUTED);
        NovaTheme.prepare(children());
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        NovaTheme.buttons(graphics,font,children());
    }
    @Override public boolean isPauseScreen() { return false; }
}
