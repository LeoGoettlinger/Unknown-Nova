package net.spectre.client.module.impl.render.ore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.spectre.client.security.NovaPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Donor prediction adapter; real client world reads stay on the client thread, generation stays on one worker. */
public final class OrePredictionController implements AutoCloseable {
    public static final int MAX_PUBLISHED_MARKERS=8192;
    private static final Logger LOGGER=LoggerFactory.getLogger("Unknown Nova/Ore prediction");
    private final OrePredictionSettings settings;
    private final PredictionQueue<OreMarker> queue;
    private ClientLevel level;
    private long seed;
    private int centerX,centerZ,radius,filter,completed,total,refresh;
    private boolean active,closed;
    private Throwable reportedFailure;
    private List<OreMarker> markers=List.of();
    private String status="Disabled";

    public OrePredictionController(OrePredictionSettings settings) {
        this.settings=settings;
        queue=new PredictionQueue<>(value->new VanillaOreGenerator(value,NovaPaths.game(".cache/ore-prediction")));
    }
    public void tick(Minecraft mc) {
        if(closed)return;
        queue.poll();
        if(!settings.enabled||mc.level==null||mc.player==null){deactivate(settings.enabled?"Join a world to predict ores":"Disabled");return;}
        if(!mc.level.dimension().equals(Level.OVERWORLD)){deactivate("Overworld only");return;}
        if(!settings.emerald&&!settings.coal){deactivate("Select a predicted ore type");return;}
        long nextSeed;
        try{nextSeed=OrePredictionSettings.parseSeed(settings.seed);}catch(IllegalArgumentException error){deactivate(error.getMessage());return;}
        if(!active||mc.level!=level||nextSeed!=seed) {
            queue.reset();markers=List.of();level=mc.level;seed=nextSeed;active=true;refresh=0;reportedFailure=null;
        }
        var center=mc.player.chunkPosition();int nextFilter=(settings.emerald?1:0)|(settings.coal?2:0);
        if(center.x()!=centerX||center.z()!=centerZ||settings.radius!=radius||nextFilter!=filter)refresh=0;
        centerX=center.x();centerZ=center.z();radius=settings.radius;filter=nextFilter;
        total=ChunkPlan.total(centerX,centerZ,radius);
        if(--refresh<=0){publish(mc);refresh=10;}
        if(queue.failure()!=null) {
            if(reportedFailure!=queue.failure()){reportedFailure=queue.failure();LOGGER.error("Vanilla ore prediction failed; no substitute seed or generation algorithm used",reportedFailure);}
            status="Prediction failed; Rescan to retry (see latest.log)";return;
        }
        var next=ChunkPlan.next(centerX,centerZ,radius,queue.cachedChunks());
        if(!queue.busy()&&next!=null)queue.request(seed,next);
        status=total==0?"Outside supported world bounds":completed==total?"Original positions ready; not current-block proof":"Predicting original positions: "+completed+" / "+total;
    }
    private void publish(Minecraft mc) {
        var found=new ArrayList<OreMarker>();completed=0;
        for(var entry:queue.snapshot().entrySet()) {
            int x=(int)(long)entry.getKey(),z=(int)(entry.getKey()>>>32);
            if(Math.abs((long)x-centerX)>radius||Math.abs((long)z-centerZ)>radius)continue;
            completed++;
            for(var marker:entry.getValue())if(marker.kind()==OreMarker.Kind.EMERALD?settings.emerald:settings.coal)found.add(marker);
        }
        found.sort(Comparator.comparingDouble(marker->marker.pos().distToCenterSqr(mc.player.position())));
        if(found.size()>MAX_PUBLISHED_MARKERS)found.subList(MAX_PUBLISHED_MARKERS,found.size()).clear();
        // Never request a real chunk. Loaded air can rule a position out; solid substitutions are inconclusive.
        found.removeIf(marker->mc.level.hasChunkAt(marker.pos())&&mc.level.getBlockState(marker.pos()).isAir());
        markers=List.copyOf(found);
    }
    public List<OreMarker> snapshot(){return markers;}
    public String status(){return status;}
    public int completedChunks(){return completed;}
    public int totalChunks(){return total;}
    public void rescan(){if(!closed){queue.reset();active=false;level=null;markers=List.of();completed=total=0;status="Waiting to predict original positions";}}
    public void disconnect(){if(!closed)deactivate("Join a world to predict ores");}
    private void deactivate(String message) {
        if(active)queue.reset();active=false;level=null;markers=List.of();completed=total=0;status=message;
    }
    @Override public void close(){if(!closed){closed=true;active=false;level=null;markers=List.of();queue.close();}}
}
