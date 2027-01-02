package net.spectre.client.module.impl.render.ore;

import java.util.Set;

/** Nearest-first donor scheduling, independent of game registries, including negative/world-edge coordinates. */
public final class ChunkPlan {
    public static final int WORLD_CHUNK_EDGE=1_874_999;
    public record Chunk(int x,int z) { public long key(){return (x&0xffffffffL)|((z&0xffffffffL)<<32);} }
    private ChunkPlan() { }
    public static Chunk next(int centerX,int centerZ,int radius,Set<Long> cached) {
        radius=Math.clamp(radius,1,8);Chunk nearest=null;int distance=Integer.MAX_VALUE;
        for(int z=-radius;z<=radius;z++)for(int x=-radius;x<=radius;x++) {
            long cx=(long)centerX+x,cz=(long)centerZ+z;
            if(!valid(cx,cz))continue;
            var candidate=new Chunk((int)cx,(int)cz);int squared=x*x+z*z;
            if(!cached.contains(candidate.key())&&squared<distance){nearest=candidate;distance=squared;}
        }
        return nearest;
    }
    public static int total(int centerX,int centerZ,int radius) {
        radius=Math.clamp(radius,1,8);int total=0;
        for(int z=-radius;z<=radius;z++)for(int x=-radius;x<=radius;x++)if(valid((long)centerX+x,(long)centerZ+z))total++;
        return total;
    }
    private static boolean valid(long x,long z){return Math.abs(x)<=WORLD_CHUNK_EDGE&&Math.abs(z)<=WORLD_CHUNK_EDGE;}
}
