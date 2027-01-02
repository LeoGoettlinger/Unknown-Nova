// Exact-variant case adapted from Donut Client; MIT, copyright 2026 Donut Client contributors.
// See LICENSE_donut-client.txt. No generation world or client session is started here.
package net.spectre.client.module.impl.render.ore;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OreMarkerTest {
    @BeforeAll static void bootstrap(){SharedConstants.tryDetectVersion();Bootstrap.bootStrap();}
    @Test void onlyExactDonorDeepslateVariantsAreSelected() {
        assertEquals(OreMarker.Kind.EMERALD,OreMarker.kind(Blocks.DEEPSLATE_EMERALD_ORE.defaultBlockState()));assertEquals(OreMarker.Kind.COAL,OreMarker.kind(Blocks.DEEPSLATE_COAL_ORE.defaultBlockState()));
        for(var block:new net.minecraft.world.level.block.Block[]{Blocks.EMERALD_ORE,Blocks.COAL_ORE,Blocks.DEEPSLATE_DIAMOND_ORE,Blocks.DEEPSLATE,Blocks.STONE,Blocks.AIR})assertNull(OreMarker.kind(block.defaultBlockState()));
    }
    @Test void markersSnapshotMutablePositionsBeforeCrossingThreads() {
        var position=new BlockPos.MutableBlockPos(1,2,3);var marker=new OreMarker(position,OreMarker.Kind.COAL);position.set(9,9,9);assertEquals(new BlockPos(1,2,3),marker.pos());
        assertThrows(NullPointerException.class,()->new OreMarker(null,OreMarker.Kind.COAL));assertThrows(NullPointerException.class,()->new OreMarker(BlockPos.ZERO,null));
    }
}
