package dev.unknownnova.fabric;

import dev.unknownnova.core.Category;
import dev.unknownnova.core.ModuleDefinition;
import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.ModuleSearch;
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
    private final List<Button> rows = new ArrayList<>();
    private EditBox search;
    private Category category;
    private int page;
    private String query = "";
    private int resultCount;
    private Button previous, next;
    private String notice = "Erster Einzelport: Progress Timers · keine Bypass-Garantie";
    NovaScreen(ModuleRegistry modules) { this(modules, null); }
    NovaScreen(ModuleRegistry modules, ProgressTimerModule timers) { super(Component.literal("Unknown Nova")); this.modules = modules; this.timers = timers; }
    @Override protected void init() {
        rows.clear();
        int side = Math.min(154, Math.max(88, width / 4));
        search = addRenderableWidget(new EditBox(font, side + 12, 20, Math.max(40, width - side - 24), 20, Component.literal("Module durchsuchen")));
        search.setMaxLength(128);
        search.setValue(query);
        search.setHint(Component.literal("Suche: Modul, Kategorie, Einstellung …"));
        search.setResponder(value -> { query = value; page = 0; refreshRows(); });
        int step = Math.max(14, Math.min(24, (height - 82) / (Category.values().length + 1)));
        addRenderableWidget(Button.builder(Component.literal("Alle Module"), b -> { category = null; page = 0; refreshRows(); }).bounds(10, 50, side - 20, step - 2).build());
        int y = 50 + step;
        for (var item : Category.values()) {
            addRenderableWidget(Button.builder(Component.literal(item.name()), b -> { category = item; page = 0; refreshRows(); }).bounds(10, y, side - 20, step - 2).build()); y += step;
        }
        previous = addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> { if (page > 0) page--; refreshRows(); }).bounds(side + 12, height - 52, 72, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal("Weiter"), b -> { page++; refreshRows(); }).bounds(Math.max(side + 88, width - 84), height - 52, 72, 20).build());
        refreshRows();
        setInitialFocus(search);
    }
    private int pageSize() { return Math.max(1, (height - 130) / 30); }
    private void refreshRows() {
        if (search == null || previous == null || next == null) return;
        for (var row : rows) removeWidget(row);
        rows.clear();
        List<ModuleDefinition> found = ModuleSearch.find(modules.definitions(), search.getValue(), category);
        resultCount = found.size();
        int size = pageSize();
        page = Math.max(0, Math.min(page, Math.max(0, (found.size() - 1) / size)));
        int side = Math.min(154, Math.max(88, width / 4));
        for (int i = page * size; i < Math.min(found.size(), (page + 1) * size); i++) {
            var definition = found.get(i);
            boolean timerRow = timers != null && definition.id().equals(ProgressTimerModule.ID);
            var row = Button.builder(Component.literal(definition.title() + " · " + modules.state(definition.id())), b -> {
                if (modules.state(definition.id()) == ModuleRegistry.State.FAULTED) { notice = "Modulfehler · expliziter Reset vor erneutem Einschalten nötig"; return; }
                if (modules.state(definition.id()) == ModuleRegistry.State.ENABLED) modules.disable(definition.id()); else modules.enable(definition.id());
                refreshRows();
            }).bounds(side + 12, 66 + (i % size) * 30, Math.max(40, width - side - 24 - (timerRow ? 76 : 0)), 24).build();
            rows.add(addRenderableWidget(row));
            if (timerRow) rows.add(addRenderableWidget(Button.builder(Component.literal("Details"), b -> minecraft.gui.setScreen(new TimerScreen(modules, timers))).bounds(width - 84, 66 + (i % size) * 30, 72, 24).build()));
        }
        previous.active = page > 0;
        next.active = (page + 1) * size < found.size();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int side = Math.min(154, Math.max(88, width / 4));
        graphics.fill(0, 0, width, height, 0xff10121b);
        graphics.fill(0, 0, side, height, 0xff181b28);
        graphics.fill(side, 0, side + 2, height, 0xffe879b9);
        graphics.text(font, "UNKNOWN NOVA", 10, 20, 0xfff5d7eb);
        graphics.text(font, resultCount + " Module · Seite " + (page + 1), side + 12, 50, 0xffb9bed4);
        if (resultCount == 0) graphics.text(font, "Keine passenden Module für diese Suche.", side + 12, 72, 0xffb9bed4);
        graphics.text(font, font.plainSubstrByWidth(notice, Math.max(1, width - 20)), 10, height - 18, 0xffb9bed4);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
    @Override public boolean isPauseScreen() { return false; }
}
