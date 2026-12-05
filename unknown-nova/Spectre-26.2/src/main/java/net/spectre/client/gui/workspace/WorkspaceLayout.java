package net.spectre.client.gui.workspace;

/** Framebuffer-pixel geometry, independent of ImGui/Minecraft for boundary checks. */
public record WorkspaceLayout(float x, float y, float width, float height, float railWidth,
                              float bodyWidth, float detailsWidth, boolean compact) {
    public static boolean usable(float width, float height) {
        return Float.isFinite(width) && Float.isFinite(height) && width >= 640 && height >= 400;
    }

    public static WorkspaceLayout fit(float displayWidth, float displayHeight, float uiScale) {
        if (!usable(displayWidth, displayHeight)) {
            throw new IllegalArgumentException("Workspace needs at least 640 x 400 framebuffer pixels");
        }
        if (!Float.isFinite(uiScale) || uiScale <= 0) uiScale = 1;
        float scale = Math.min(Math.max(0.75F, uiScale), Math.min(displayWidth / 1000F, displayHeight / 620F));
        float width = Math.min(displayWidth - 32, 1320 * scale);
        float height = Math.min(displayHeight - 32, 830 * scale);
        float rail = Math.min(178, width * 0.17F);
        float available = width - rail - 44;
        boolean compact = available < 760;
        float details = compact ? available : Math.min(350, width * 0.32F);
        float body = compact ? available : available - details - 12;
        return new WorkspaceLayout((displayWidth - width) / 2, (displayHeight - height) / 2,
            width, height, rail, body, details, compact);
    }

    public float bodyX() { return x + railWidth + 28; }
    public float detailsX() { return compact ? bodyX() : bodyX() + bodyWidth + 12; }
    public float contentHeight() { return height - 122; }

    /** A selected editor stays pinned; hover is only a preview when nothing is selected. */
    public static <T> T displayed(T selected, T hovered, T previousPreview) {
        return selected != null ? selected : hovered != null ? hovered : previousPreview;
    }
}
