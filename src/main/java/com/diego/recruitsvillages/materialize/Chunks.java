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
        return level.m_143319_(ChunkPos.m_45589_((int)chunkX, (int)chunkZ));
    }

    public static boolean entitiesLoaded(ServerLevel level, BlockPos pos) {
        return Chunks.entitiesLoaded(level, pos.m_123341_() >> 4, pos.m_123343_() >> 4);
    }

    public static boolean entitiesLoaded(ServerLevel level, Vec3 pos) {
        return Chunks.entitiesLoaded(level, Mth.m_14107_((double)pos.f_82479_) >> 4, Mth.m_14107_((double)pos.f_82481_) >> 4);
    }

    public static boolean entitiesLoaded(ServerLevel level, AABB box) {
        int minX = Mth.m_14107_((double)box.f_82288_) >> 4;
        int maxX = Mth.m_14107_((double)box.f_82291_) >> 4;
        int minZ = Mth.m_14107_((double)box.f_82290_) >> 4;
        int maxZ = Mth.m_14107_((double)box.f_82293_) >> 4;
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

