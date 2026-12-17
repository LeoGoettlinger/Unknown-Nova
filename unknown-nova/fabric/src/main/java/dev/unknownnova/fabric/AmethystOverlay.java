package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.AmethystMarkers;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Own bounded marker submitter. Extract immutable primitives; draw never reads world/player/registry.
 * Vanilla depth-tested lines, not hidden-block discovery, a custom shader or block-outline replacement.
 */
final class AmethystOverlay {
    private record Frame(long epoch,List<AmethystMarkers.Line> lines){}
    private static final Frame EMPTY=new Frame(-1,List.of());
    private static final RenderStateDataKey<Frame> KEY=RenderStateDataKey.create(()->"unknown-nova amethyst markers");
    private final ObservationModules observations;
    private volatile long epoch;
    private volatile boolean closed;
    private volatile int geometryCalls,lastVertices,submittedFrames;
    AmethystOverlay(ObservationModules observations){
        this.observations=observations;
        LevelExtractionEvents.END_EXTRACTION.register(context->{
            context.levelState().setData(KEY,EMPTY);
            var mc=Minecraft.getInstance();
            if(closed || mc.gui.hud.isHidden() || mc.player==null || mc.level==null || mc.level!=context.level() || !observations.showOutlines())return;
            var lines=observations.markerLines();
            if(!lines.isEmpty())context.levelState().setData(KEY,new Frame(epoch,lines));
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(context->{
            var frame=context.levelState().getData(KEY);
            if(closed || frame==null || frame.epoch()!=epoch || frame.lines().isEmpty())return;
            var camera=context.levelState().cameraRenderState.pos;
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(),RenderTypes.lines(),(pose,buffer)->{
                // An in-flight extraction must not resurrect disabled/cleared/world-replaced data.
                if(closed || frame.epoch()!=epoch)return;
                int vertices=0;
                for(var line:frame.lines()){
                    float nx=(float)(line.x2()-line.x1()),ny=(float)(line.y2()-line.y1()),nz=(float)(line.z2()-line.z1());
                    // Subtract in doubles BEFORE float conversion, preserving distant-world block precision.
                    buffer.addVertex(pose,(float)(line.x1()-camera.x),(float)(line.y1()-camera.y),(float)(line.z1()-camera.z)).setColor(line.color()).setNormal(pose,nx,ny,nz).setLineWidth(2);
                    buffer.addVertex(pose,(float)(line.x2()-camera.x),(float)(line.y2()-camera.y),(float)(line.z2()-camera.z)).setColor(line.color()).setNormal(pose,nx,ny,nz).setLineWidth(2);
                    vertices+=2;
                }
                lastVertices=vertices;geometryCalls++;
            });
            submittedFrames++;
        });
    }
    void invalidate(){epoch++;}
    void close(){closed=true;invalidate();}
    int geometryCalls(){return geometryCalls;}int lastVertices(){return lastVertices;}int submittedFrames(){return submittedFrames;}
}
