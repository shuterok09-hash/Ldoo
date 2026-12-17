/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.sim.Jobs;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class MineShaft {
    private static final int SEARCH_RADIUS = 6;
    private static final int WORLD_FLOOR_MARGIN = 6;
    private static final int FLAGS = 34;
    private static final BlockState LADDER = (BlockState)Blocks.f_50155_.m_49966_().m_61124_((Property)LadderBlock.f_54337_, (Comparable)Direction.NORTH);

    public static void dig(ServerLevel level, FactionData faction, StructureSlot slot, BlockPos origin, Vec3i size) {
        if (!"mine".equals(slot.getType())) {
            return;
        }
        int perLevel = (Integer)RecruitsVillagesConfig.MINE_SHAFT_DEPTH_PER_LEVEL.get();
        if (perLevel <= 0) {
            return;
        }
        BlockPos head = MineShaft.shaftHead(level, origin, size);
        if (head == null) {
            RecruitsVillages.LOGGER.warn("Faction '{}': no stair-ringed hole found in the mine at {} \u2014 no shaft dug", (Object)faction.getName(), (Object)origin.m_123344_());
            return;
        }
        int rank = Math.max(1, Jobs.levelOf(slot));
        int depth = perLevel * rank;
        int floor = level.m_141937_() + 6;
        int bottom = Math.max(floor, head.m_123342_() - depth);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = head.m_123342_() - 1; y >= bottom; --y) {
            m.m_122178_(head.m_123341_(), y, head.m_123343_());
            MineShaft.seal(level, (BlockPos)m);
            level.m_7731_((BlockPos)m, Blocks.f_50016_.m_49966_(), 34);
            level.m_7731_((BlockPos)m, LADDER, 34);
        }
        m.m_122178_(head.m_123341_(), bottom - 1, head.m_123343_());
        MineShaft.fillIfOpen(level, (BlockPos)m);
        MineShaft.seal(level, (BlockPos)m);
        RecruitsVillages.LOGGER.info("Faction '{}': the mine's shaft is laddered {} blocks down (rank {})", new Object[]{faction.getName(), head.m_123342_() - bottom, rank});
    }

    @Nullable
    private static BlockPos shaftHead(ServerLevel level, BlockPos origin, Vec3i size) {
        int reach = Math.min(6, Math.max(size.m_123341_(), size.m_123343_()) / 2 + 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        int best = 0;
        for (int dy = size.m_123342_(); dy >= -1; --dy) {
            for (int dx = -reach; dx <= reach; ++dx) {
                for (int dz = -reach; dz <= reach; ++dz) {
                    m.m_122178_(origin.m_123341_() + dx, origin.m_123342_() + dy, origin.m_123343_() + dz);
                    if (!level.m_8055_((BlockPos)m).m_60795_()) continue;
                    int stairs = MineShaft.stairsAround(level, (BlockPos)m);
                    if (stairs == 8) {
                        return m.m_7949_();
                    }
                    if (stairs < 6 || stairs <= best) continue;
                    best = stairs;
                    nearest = m.m_7949_();
                }
            }
        }
        return nearest;
    }

    private static int stairsAround(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int stairs = 0;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                if (dx == 0 && dz == 0) continue;
                m.m_122178_(pos.m_123341_() + dx, pos.m_123342_(), pos.m_123343_() + dz);
                if (!level.m_8055_((BlockPos)m).m_204336_(BlockTags.f_13030_)) continue;
                ++stairs;
            }
        }
        return stairs;
    }

    private static void seal(ServerLevel level, BlockPos shaft) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                if (dx == 0 && dz == 0) continue;
                m.m_122178_(shaft.m_123341_() + dx, shaft.m_123342_(), shaft.m_123343_() + dz);
                MineShaft.fillIfOpen(level, (BlockPos)m);
            }
        }
    }

    private static void fillIfOpen(ServerLevel level, BlockPos pos) {
        boolean open;
        if (pos.m_123342_() <= level.m_141937_()) {
            return;
        }
        BlockState state = level.m_8055_(pos);
        if (state.m_60713_(Blocks.f_50752_)) {
            return;
        }
        boolean bl = open = state.m_60795_() || !state.m_60819_().m_76178_() || state.m_247087_() || !state.m_60804_((BlockGetter)level, pos);
        if (open) {
            level.m_7731_(pos, Blocks.f_50069_.m_49966_(), 34);
        }
    }

    private MineShaft() {
    }
}

