/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class MineWorks {
    private static final Map<UUID, BlockPos> CUTTERS = new HashMap<UUID, BlockPos>();

    @Nullable
    public static BlockPos stonecutterOf(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos cached = CUTTERS.get(slot.getId());
        if (cached != null && level.m_8055_(cached).m_60713_(Blocks.f_50679_)) {
            return cached;
        }
        BlockPos cell = StructurePlacer.positionOf(faction, slot);
        if (cell == null) {
            return null;
        }
        Vec3i size = StructurePlacer.footprintOf(level, slot.getType());
        int half = Math.max(size.m_123341_(), size.m_123343_()) / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.m_123342_() + 1; ++dy) {
            for (int dx = -half; dx <= half; ++dx) {
                for (int dz = -half; dz <= half; ++dz) {
                    m.m_122178_(cell.m_123341_() + dx, cell.m_123342_() + dy, cell.m_123343_() + dz);
                    if (!level.m_8055_((BlockPos)m).m_60713_(Blocks.f_50679_)) continue;
                    BlockPos found = m.m_7949_();
                    CUTTERS.put(slot.getId(), found);
                    return found;
                }
            }
        }
        return null;
    }

    public static void hauled(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos cutter = MineWorks.stonecutterOf(level, faction, slot);
        if (cutter == null) {
            return;
        }
        double x = (double)cutter.m_123341_() + 0.5;
        double y = (double)cutter.m_123342_() + 1.0;
        double z = (double)cutter.m_123343_() + 0.5;
        level.m_5594_(null, cutter, SoundEvents.f_12494_, SoundSource.BLOCKS, 0.9f, 1.0f);
        level.m_5594_(null, cutter, SoundEvents.f_12442_, SoundSource.BLOCKS, 0.7f, 0.8f);
        BlockState stone = Blocks.f_50069_.m_49966_();
        level.m_8767_((ParticleOptions)new BlockParticleOption(ParticleTypes.f_123794_, stone), x, y, z, 24, 0.3, 0.2, 0.3, 0.05);
        level.m_8767_((ParticleOptions)ParticleTypes.f_123796_, x, y, z, 6, 0.25, 0.1, 0.25, 0.01);
    }

    public static void forget(StructureSlot slot) {
        CUTTERS.remove(slot.getId());
    }

    private MineWorks() {
    }
}

