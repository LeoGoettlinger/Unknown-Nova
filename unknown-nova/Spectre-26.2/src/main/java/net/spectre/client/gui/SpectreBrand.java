package net.spectre.client.gui;

import imgui.ImDrawList;

/** Shared Unknown Nova artwork and colors for startup, menus and the gameplay HUD. */
public final class SpectreBrand {
    public static final String LOGO_RESOURCE = "/assets/unknownnova/logo.png";
    public static final String BACKDROP_RESOURCE = "/assets/unknownnova/backdrop.png";
    public static final int ACCENT = 0xffa478f2;
    public static final int TEXT = 0xfff2eafa;
    public static final int MUTED = 0xffad9bc6;
    private SpectreBrand() {}

    public static ThemeImages.Texture logo() { return SpectreDraw.texture(LOGO_RESOURCE); }

    public static void backdrop(ImDrawList dl, float w, float h, float time, float alpha) {
        float t = GuiPalette.animationSpeed() <= 0 ? 0 : time;
        dl.addRectFilledMultiColor(0, 0, w, h,
            SpectreDraw.col(0xff100d19, alpha), SpectreDraw.col(0xff21152f, alpha),
            SpectreDraw.col(0xff100c18, alpha), SpectreDraw.col(0xff291538, alpha));
        var backdrop=SpectreDraw.texture(BACKDROP_RESOURCE);
        if(backdrop!=null&&w>0&&h>0){
            float aspect=(float)backdrop.width()/backdrop.height(),screen=w/h;
            float u=screen<aspect?(1-screen/aspect)*.5f:0;
            float v=screen>aspect?(1-aspect/screen)*.5f:0;
            dl.addImage(backdrop.id(),0,0,w,h,u,v,1-u,1-v,SpectreDraw.col(0xffffffff,alpha));
        }
        // Sparse drifting lights, with no textures or per-frame allocations.
        for (int i = 0; i < 36; i++) {
            float x = w * ((i * .618034f) % 1f);
            float y = h * (1f - (i * .381966f + t * (.003f + (i % 3) * .001f)) % 1f);
            float a = .10f + .10f * (float)Math.sin(i + t * .4f);
            dl.addCircleFilled(x, y, 1f + i % 2, SpectreDraw.col(ACCENT, a * alpha), 8);
        }
    }

    public static void mark(ImDrawList dl, float cx, float cy, float size, float time, float alpha) {
        SpectreDraw.glow(dl, cx, cy, size * .66f, ACCENT, .12f * alpha);
        var image=logo();
        if(image!=null) dl.addImage(image.id(),cx-size*.5f,cy-size*.5f,cx+size*.5f,cy+size*.5f,
            0,0,1,1,SpectreDraw.col(0xffffffff,alpha));
    }
}
