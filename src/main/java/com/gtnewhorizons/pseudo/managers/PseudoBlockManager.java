package com.gtnewhorizons.pseudo.managers;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.function.IntToLongFunction;

import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.falsepattern.chunk.api.DataManager;
import com.falsepattern.chunk.internal.impl.CustomPacketBlockChange;
import com.falsepattern.endlessids.mixin.helpers.SubChunkBlockHook;
import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;
import com.gtnewhorizon.gtnhlib.util.data.BlockMeta;
import com.gtnewhorizons.pseudo.Pseudo;
import com.gtnewhorizons.pseudo.api.ClientBlockTransformerRegistry;

public class PseudoBlockManager implements DataManager.PacketDataManager, DataManager.BlockPacketDataManager {

    @Override
    public String domain() {
        return Pseudo.MODID;
    }

    @Override
    public String id() {
        return "blockmanager";
    }

    @Override
    public int maxPacketSize() {
        return 1;
    }

    @Override
    public void writeToBuffer(Chunk chunk, int subChunkMask, boolean forceUpdate, ByteBuffer buffer) {

    }

    @Override
    public void readFromBuffer(Chunk chunk, int subChunkMask, boolean forceUpdate, ByteBuffer buffer) {
        ExtendedBlockStorage[] ebs = chunk.getBlockStorageArray();
        int cx = chunk.xPosition * 16;
        int cz = chunk.zPosition * 16;

        for (int i = 0; i < ebs.length; i++) {
            if (ebs[i] == null || (subChunkMask & (1 << i)) == 0) {
                continue;
            }

            SubChunkBlockHook subchunk = (SubChunkBlockHook) ebs[i];

            byte[] b1 = subchunk.eid$getB1();
            NibbleArray b2low = subchunk.eid$getB2Low();
            NibbleArray b2high = subchunk.eid$getB2High();
            byte[] b3 = subchunk.eid$getB3();

            NibbleArray m1low = subchunk.eid$getM1Low();
            NibbleArray m1high = subchunk.eid$getM1High();
            byte[] m2 = subchunk.eid$getM2();

            int numValues = b1.length;
            IntBuffer blocks = IntBuffer.allocate(numValues);
            ShortBuffer metas = ShortBuffer.allocate(numValues);

            for (int j = 0; j < numValues; j++) {
                int nibbleIndex = j >> 1;
                int nibbleShift = (j & 1) == 0 ? 0 : 4;

                int bCombined = b1[j] & 0xFF;
                if (b2low != null) {
                    bCombined |= ((b2low.data[nibbleIndex] >> nibbleShift) & 0x0F) << 8;
                    if (b2high != null) {
                        bCombined |= ((b2high.data[nibbleIndex] >> nibbleShift) & 0x0F) << 12;
                        if (b3 != null) {
                            bCombined |= (b3[j] & 0xFF) << 16;
                        }
                    }
                }
                blocks.put(bCombined);

                int mCombined = (m1low.data[nibbleIndex] >> nibbleShift) & 0x0F;
                if (m1high != null) {
                    mCombined |= ((m1high.data[nibbleIndex] >> nibbleShift) & 0x0F) << 4;
                    if (m2 != null) {
                        mCombined |= (m2[j] & 0xFF) << 8;
                    }
                }
                metas.put((short) mCombined);
            }

            blocks.flip();
            metas.flip();

            int ebsY = ebs[i].getYLocation();

            IntToLongFunction coord = blockIndex -> {
                int x = blockIndex & 0x0F;
                int z = (blockIndex >> 4) & 0x0F;
                int y = (blockIndex >> 8) & 0xFF;

                return CoordinatePacker.pack(x + cx, y + ebsY, z + cz);
            };

            ClientBlockTransformerRegistry.transformBulk(chunk.worldObj, coord, blocks, metas);
            for (int j = 0; j < blocks.capacity(); j++) {
                int x = j & 0x0F;
                int z = (j >> 4) & 0x0F;
                int y = (j >> 8) & 0x0F;
                subchunk.eid$setID(x, y, z, blocks.get(j));
                subchunk.eid$setMetadata(x, y, z, metas.get(j));
            }
        }
    }

    @Override
    public void writeBlockToPacket(Chunk chunk, int x, int y, int z, S23PacketBlockChange packet) {
        BlockMeta bm = new BlockMeta(packet.field_148883_d, packet.field_148884_e);
        if (ClientBlockTransformerRegistry.transformBlock(chunk.worldObj, x, y, z, bm)) {
            packet.field_148883_d = bm.getBlock();
            packet.field_148884_e = bm.getBlockMeta();
        }
    }

    @Override
    public void readBlockFromPacket(Chunk chunk, int x, int y, int z, S23PacketBlockChange packet) {

    }

    @Override
    public void writeBlockPacketToBuffer(S23PacketBlockChange packet, PacketBuffer buffer) throws IOException {
        if (packet instanceof CustomPacketBlockChange customPacket) {
            BlockMeta bm = new BlockMeta(packet.field_148883_d, packet.field_148884_e);
            int x = customPacket.chunkapi$x();
            int z = customPacket.chunkapi$z();
            int y = customPacket.chunkapi$y();
            if (ClientBlockTransformerRegistry.transformBlock(null, x, y, z, bm)) {
                packet.field_148883_d = bm.getBlock();
                packet.field_148884_e = bm.getBlockMeta();
            }
        }
    }

    @Override
    public void readBlockPacketFromBuffer(S23PacketBlockChange packet, PacketBuffer buffer) throws IOException {

    }
}
