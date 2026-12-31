package net.spectre.client.module.impl.render.ore;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OreSettingsAndPlanTest {
    @Test void signedLongSeedsRoundTripWithoutDoublePrecisionLoss() {
        for(long seed:new long[]{Long.MIN_VALUE,Long.MAX_VALUE,6608149111735331168L,0,-1})assertEquals(seed,OrePredictionSettings.parseSeed(Long.toString(seed)));
    }
    @Test void malformedOrOverflowingSeedsAreRejectedWithoutFallback() {
        for(String text:new String[]{"","hello","1.5","1e9","+1","9223372036854775808","-9223372036854775809"})assertThrows(IllegalArgumentException.class,()->OrePredictionSettings.parseSeed(text));
        assertThrows(IllegalArgumentException.class,()->OrePredictionSettings.parseSeed(null));
    }
    @Test void sanitizationPreservesInvalidInputForAnExplicitError() {
        var settings=new OrePredictionSettings();settings.seed=" wrong world ";settings.radius=100;settings.opacity=-10;settings.coalColor=-1;settings.sanitize();
        assertEquals("wrong world",settings.seed);assertEquals(8,settings.radius);assertEquals(0,settings.opacity);assertEquals(0xffffff,settings.coalColor);assertThrows(IllegalArgumentException.class,()->OrePredictionSettings.parseSeed(settings.seed));
    }
    @Test void nearbySchedulingIsCompleteNearestFirstAndDuplicateFreeAtNegativeCoordinates() {
        var cached=new HashSet<Long>();int distance=-1;
        assertEquals(new ChunkPlan.Chunk(-123,-456),ChunkPlan.next(-123,-456,2,cached));
        for(int i=0;i<25;i++){var next=ChunkPlan.next(-123,-456,2,cached);assertNotNull(next);int dx=next.x()+123,dz=next.z()+456,nextDistance=dx*dx+dz*dz;assertTrue(nextDistance>=distance);distance=nextDistance;assertTrue(cached.add(next.key()));}
        assertNull(ChunkPlan.next(-123,-456,2,cached));assertEquals(25,ChunkPlan.total(-123,-456,2));
    }
    @Test void worldEdgeProgressCountsOnlySchedulableChunks() {
        int edge=ChunkPlan.WORLD_CHUNK_EDGE;var cached=new HashSet<Long>();assertEquals(9,ChunkPlan.total(edge,edge,2));
        while(true){var next=ChunkPlan.next(edge,edge,2,cached);if(next==null)break;assertTrue(next.x()<=edge&&next.z()<=edge);assertTrue(cached.add(next.key()));}
        assertEquals(9,cached.size());
    }
    @Test void extremeCoordinatesDoNotOverflowIntoTheSupportedWorld() {
        assertEquals(0,ChunkPlan.total(Integer.MAX_VALUE,Integer.MIN_VALUE,8));assertNull(ChunkPlan.next(Integer.MAX_VALUE,Integer.MIN_VALUE,8,java.util.Set.of()));
        assertEquals(289,ChunkPlan.total(0,0,Integer.MAX_VALUE));
    }
    @Test void chunkKeysKeepBothSignedCoordinatesWithoutCollisions() {
        var keys=new HashSet<Long>();for(int x:new int[]{-1,0,1,Integer.MIN_VALUE,Integer.MAX_VALUE})for(int z:new int[]{-1,0,1,Integer.MIN_VALUE,Integer.MAX_VALUE}){long key=new ChunkPlan.Chunk(x,z).key();assertTrue(keys.add(key));assertEquals(x,(int)key);assertEquals(z,(int)(key>>>32));}
    }
}
