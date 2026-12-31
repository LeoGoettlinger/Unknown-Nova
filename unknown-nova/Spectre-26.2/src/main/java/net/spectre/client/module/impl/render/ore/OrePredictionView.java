package net.spectre.client.module.impl.render.ore;

import imgui.ImDrawList;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.spectre.client.event.impl.Render3DEvent;
import net.spectre.client.gui.SpectreDraw;

/** Existing Spectre Gizmos/HUD surfaces; labels deliberately distinguish original prediction from received blocks. */
public final class OrePredictionView {
    private OrePredictionView() { }
    public static void world(Render3DEvent event,OrePredictionSettings settings,OrePredictionControls controls,OrePredictionController controller) {
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||!mc.level.dimension().equals(Level.OVERWORLD)||settings.opacity==0)return;
        int boxes=0,tracers=0;var camera=mc.gameRenderer.mainCamera();
        var forward=camera.forwardVector();
        Vec3 origin=camera.position().add(new Vec3(forward.x(),forward.y(),forward.z()).scale(.1));
        for(var marker:controller.snapshot()) {
            AABB bounds=new AABB(marker.pos()).inflate(.003);
            if(event.frustum!=null&&!event.frustum.isVisible(bounds))continue;
            int rgb=marker.kind()==OreMarker.Kind.EMERALD?settings.emeraldColor:settings.coalColor;
            int stroke=settings.opacity<<24|rgb,fill=Math.round(settings.opacity*.12f)<<24|rgb;
            Gizmos.cuboid(bounds,GizmoStyle.strokeAndFill(stroke,1.8f,fill)).setAlwaysOnTop();
            if(settings.tracers&&tracers++<controls.tracerLimit.getInt())Gizmos.line(origin,Vec3.atCenterOf(marker.pos()),stroke,1).setAlwaysOnTop();
            if(++boxes>=controls.renderLimit.getInt())break;
        }
    }
    public static void hud(ImDrawList dl,float width,float height,OrePredictionControls controls,OrePredictionController controller) {
        float w=Math.min(510,Math.max(0,width-16)),h=65;
        float x=Math.max(0,(width-w)*controls.hudX.get()),y=Math.max(0,(height-h)*controls.hudY.get());
        dl.addRectFilled(x,y,x+w,y+h,SpectreDraw.col(0xee21192f,1),7);
        dl.pushClipRect(x,y,x+w,y+h,true);
        try {
            dl.addText(x+9,y+8,SpectreDraw.col(0xffc4a9ef,1),"Block ESP · Original ore prediction (vanilla Overworld)");
            dl.addText(x+9,y+27,SpectreDraw.col(0xffeee8f6,1),controller.status());
            dl.addText(x+9,y+46,SpectreDraw.col(0xffb4a7c4,1),"Not current-block proof · nearest snapshot: "+controller.snapshot().size()+" / "+OrePredictionController.MAX_PUBLISHED_MARKERS+" max");
        }finally{dl.popClipRect();}
    }
}
