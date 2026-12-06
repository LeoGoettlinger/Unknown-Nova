/* Donut ProgressBarEditorScreen adaptation. Copyright (c) 2026 Donut Client contributors.
 * MIT; see LICENSE_donut. Nova uses its existing ImGui HUD and vanilla Screen input. */
package net.spectre.client.gui;

import imgui.ImGui;
import imgui.ImDrawList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.spectre.client.config.ModuleConfigStore;
import net.spectre.client.gui.progress.ProgressHudDrag;
import net.spectre.client.module.impl.client.ProgressHudModule;

/** Does not activate an ImGui input renderer: keys must reach vanilla Screen routing. */
public final class ProgressHudEditorScreen extends Screen {
    private final Screen parent;
    private final ProgressHudModule module;
    private final ProgressHudDrag drag = new ProgressHudDrag();
    private Button reset, done;

    public ProgressHudEditorScreen(Screen parent, ProgressHudModule module) {
        super(Component.literal("Progress HUD position")); this.parent = parent; this.module = module;
    }
    @Override protected void init() {
        finishDrag();
        int buttonWidth = Math.max(1, Math.min(100, (width - 12) / 2));
        int left = Math.max(0, (width - buttonWidth * 2 - 4) / 2);
        int top = Math.max(0, height - 26);
        reset = addRenderableWidget(Button.builder(Component.literal("Reset position"), b -> resetPosition()).bounds(left, top, buttonWidth, 20).build());
        done = addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(left + buttonWidth + 4, top, buttonWidth, 20).build());
    }
    private float pixelWidth() { return minecraft.getWindow().getWidth(); }
    private float pixelHeight() { return minecraft.getWindow().getHeight(); }
    private float px(double value) { return ProgressHudDrag.toPixels(value, width, pixelWidth()); }
    private float py(double value) { return ProgressHudDrag.toPixels(value, height, pixelHeight()); }
    private void finishDrag() {
        boolean wasDragging = drag.dragging();
        drag.cancel(); setDragging(false);
        if (wasDragging) save();
    }
    @Override public void tick() {
        super.tick();
        if (!minecraft.isWindowActive()) finishDrag();
    }
    private void resetPosition() { finishDrag(); module.setEditorPosition(.5F, .12F); save(); }
    private void save() { ModuleConfigStore.getInstance().save(); }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (!minecraft.isWindowActive()) { finishDrag(); return false; }
        if (super.mouseClicked(event, doubled)) return true; // Buttons always win over an overlapping panel.
        if (event.button() != 0 || event.y() < 38 || event.y() >= height - 32) return false;
        boolean grabbed = drag.begin(module.editorBounds(pixelWidth(), pixelHeight()), px(event.x()), py(event.y()), pixelWidth(), pixelHeight());
        if (grabbed) setDragging(true);
        return grabbed;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!minecraft.isWindowActive()) { finishDrag(); return false; }
        if (event.button() != 0 || !drag.dragging()) return super.mouseDragged(event, dx, dy);
        drag.move(module.editorBounds(pixelWidth(), pixelHeight()), px(event.x()), py(event.y()), pixelWidth(), pixelHeight(), module.editorX(), module.editorY())
                .ifPresent(p -> module.setEditorPosition(p.x(), p.y()));
        if (!drag.dragging()) setDragging(false);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && drag.dragging()) { finishDrag(); return true; }
        return super.mouseReleased(event);
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if (!minecraft.isWindowActive()) { finishDrag(); return false; }
        int key = event.key();
        if (key >= 262 && key <= 265) {
            finishDrag();
            float step = (event.modifiers() & 1) != 0 ? 10 : 1;
            var bounds = module.editorBounds(pixelWidth(), pixelHeight());
            var p = ProgressHudDrag.at(bounds, bounds.x() + (key == 262 ? step : key == 263 ? -step : 0),
                    bounds.y() + (key == 264 ? step : key == 265 ? -step : 0), pixelWidth(), pixelHeight(), module.editorX(), module.editorY());
            module.setEditorPosition(p.x(), p.y()); save(); return true;
        }
        return super.keyPressed(event); // Escape closes, Tab/Enter operate real vanilla buttons.
    }
    @Override public void onClose() { finishDrag(); save(); minecraft.gui.setScreen(parent); }
    @Override public void removed() { finishDrag(); save(); super.removed(); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float tick) { }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) { }

    /** Called only by the normal HUD renderer, even when this module/F1/world is off. */
    public void renderPreview() {
        var dl = ImGui.getBackgroundDrawList();
        float w = ImGui.getIO().getDisplaySizeX(), h = ImGui.getIO().getDisplaySizeY();
        dl.addRectFilled(0, 0, w, h, GuiPalette.abgr(0xA008101A));
        module.renderEditorPreview(dl, w, h);
        // Chrome follows the preview so a panel at the viewport edge never obscures controls.
        dl.addRectFilled(0, 0, w, py(38), GuiPalette.abgr(0xF018202C));
        dl.addRectFilled(0, py(height - 32), w, h, GuiPalette.abgr(0xF018202C));
        label(dl, 6, 5, "Progress HUD preview (no enable/start)");
        label(dl, 6, 21, "Drag | Arrows: 1px | Shift: 10px | Tab | Esc: done");
        button(dl, reset); button(dl, done);
    }
    private void button(ImDrawList dl, Button button) {
        boolean hovered = ImGui.getMousePosX() >= px(button.getX()) && ImGui.getMousePosX() < px(button.getX() + button.getWidth())
                && ImGui.getMousePosY() >= py(button.getY()) && ImGui.getMousePosY() < py(button.getY() + button.getHeight());
        int color = button.isFocused() || hovered ? 0xFF577B9E : 0xFF344B62;
        dl.addRectFilled(px(button.getX()), py(button.getY()), px(button.getX() + button.getWidth()), py(button.getY() + button.getHeight()), GuiPalette.abgr(color), 3);
        label(dl, button.getX() + 4, button.getY() + 4, button.getMessage().getString());
    }
    private void label(ImDrawList dl, int x, int y, String text) {
        dl.addText(ImGui.getFont(), Math.max(1, Math.round(py(11))), px(x), py(y), GuiPalette.abgr(0xFFE9ECF3), text);
    }
}
