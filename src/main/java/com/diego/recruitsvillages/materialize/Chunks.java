/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Chunks {
    public static boolean entitiesLoaded(ServerLevel level, int chunkX, int chunkZ) {
        return level.areEntitiesLoaded(ChunkPos.asLong((int)chunkX, (int)chunkZ));
    }

    public static boolean entitiesLoaded(ServerLevel level, BlockPos pos) {
        return Chunks.entitiesLoaded(level, pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean entitiesLoaded(ServerLevel level, Vec3 pos) {
        return Chunks.entitiesLoaded(level, Mth.floor((double)pos.x) >> 4, Mth.floor((double)pos.z) >> 4);
    }

    public static boolean entitiesLoaded(ServerLevel level, AABB box) {
        int minX = Mth.floor((double)box.minX) >> 4;
        int maxX = Mth.floor((double)box.maxX) >> 4;
        int minZ = Mth.floor((double)box.minZ) >> 4;
        int maxZ = Mth.floor((double)box.maxZ) >> 4;
        for (int cx = minX; cx <= maxX; ++cx) {
            for (int cz = minZ; cz <= maxZ; ++cz) {
                if (Chunks.entitiesLoaded(level, cx, cz)) continue;
                return false;
            }
        }
        return true;
    }

    private Chunks() {
    }
}

