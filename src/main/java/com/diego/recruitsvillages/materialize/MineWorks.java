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
        if (cached != null && level.getBlockState(cached).is(Blocks.STONECUTTER)) {
            return cached;
        }
        BlockPos cell = StructurePlacer.positionOf(faction, slot);
        if (cell == null) {
            return null;
        }
        Vec3i size = StructurePlacer.footprintOf(level, slot.getType());
        int half = Math.max(size.getX(), size.getZ()) / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.getY() + 1; ++dy) {
            for (int dx = -half; dx <= half; ++dx) {
                for (int dz = -half; dz <= half; ++dz) {
                    m.set(cell.getX() + dx, cell.getY() + dy, cell.getZ() + dz);
                    if (!level.getBlockState((BlockPos)m).is(Blocks.STONECUTTER)) continue;
                    BlockPos found = m.immutable();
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
        double x = (double)cutter.getX() + 0.5;
        double y = (double)cutter.getY() + 1.0;
        double z = (double)cutter.getZ() + 0.5;
        level.playSound(null, cutter, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.9f, 1.0f);
        level.playSound(null, cutter, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7f, 0.8f);
        BlockState stone = Blocks.STONE.defaultBlockState();
        level.sendParticles((ParticleOptions)new BlockParticleOption(ParticleTypes.BLOCK, stone), x, y, z, 24, 0.3, 0.2, 0.3, 0.05);
        level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, x, y, z, 6, 0.25, 0.1, 0.25, 0.01);
    }

    public static void forget(StructureSlot slot) {
        CUTTERS.remove(slot.getId());
    }

    private MineWorks() {
    }
}

