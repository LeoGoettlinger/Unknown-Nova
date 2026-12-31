package net.spectre.client.util;

import java.util.BitSet;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;

/** Typed packet accessor boundary. Exact 26.3 record names are applied only in generated target sources. */
public final class ChunkPackets {
    private ChunkPackets() { }
    public static int x(ClientboundLevelChunkWithLightPacket packet) { return packet.getX(); }
    public static int z(ClientboundLevelChunkWithLightPacket packet) { return packet.getZ(); }
    public static ClientboundLightUpdatePacketData lightData(ClientboundLevelChunkWithLightPacket packet) { return packet.getLightData(); }
    public static int x(ClientboundLightUpdatePacket packet) { return packet.getX(); }
    public static int z(ClientboundLightUpdatePacket packet) { return packet.getZ(); }
    public static ClientboundLightUpdatePacketData lightData(ClientboundLightUpdatePacket packet) { return packet.getLightData(); }
    public static ClientboundLevelChunkPacketData chunkData(ClientboundLevelChunkWithLightPacket packet) { return packet.getChunkData(); }
    public static BitSet skyYMask(ClientboundLightUpdatePacketData packet) { return packet.getSkyYMask(); }
    public static BitSet blockYMask(ClientboundLightUpdatePacketData packet) { return packet.getBlockYMask(); }
    public static BitSet emptySkyYMask(ClientboundLightUpdatePacketData packet) { return packet.getEmptySkyYMask(); }
    public static BitSet emptyBlockYMask(ClientboundLightUpdatePacketData packet) { return packet.getEmptyBlockYMask(); }
    public static List<byte[]> skyUpdates(ClientboundLightUpdatePacketData packet) { return packet.getSkyUpdates(); }
    public static List<byte[]> blockUpdates(ClientboundLightUpdatePacketData packet) { return packet.getBlockUpdates(); }
    public static void visitBlockEntities(ClientboundLevelChunkPacketData data, int x, int z, ClientboundLevelChunkPacketData.BlockEntityTagOutput output) { data.getBlockEntitiesTagsConsumer(x,z).accept(output); }
}
