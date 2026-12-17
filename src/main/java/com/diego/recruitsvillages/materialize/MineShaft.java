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
    private static final BlockState LADDER = (BlockState)Blocks.LADDER.defaultBlockState().setValue((Property)LadderBlock.FACING, (Comparable)Direction.NORTH);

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
            RecruitsVillages.LOGGER.warn("Faction '{}': no stair-ringed hole found in the mine at {} \u2014 no shaft dug", (Object)faction.getName(), (Object)origin.toShortString());
            return;
        }
        int rank = Math.max(1, Jobs.levelOf(slot));
        int depth = perLevel * rank;
        int floor = level.getMinBuildHeight() + 6;
        int bottom = Math.max(floor, head.getY() - depth);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = head.getY() - 1; y >= bottom; --y) {
            m.set(head.getX(), y, head.getZ());
            MineShaft.seal(level, (BlockPos)m);
            level.setBlock((BlockPos)m, Blocks.AIR.defaultBlockState(), 34);
            level.setBlock((BlockPos)m, LADDER, 34);
        }
        m.set(head.getX(), bottom - 1, head.getZ());
        MineShaft.fillIfOpen(level, (BlockPos)m);
        MineShaft.seal(level, (BlockPos)m);
        RecruitsVillages.LOGGER.info("Faction '{}': the mine's shaft is laddered {} blocks down (rank {})", new Object[]{faction.getName(), head.getY() - bottom, rank});
    }

    @Nullable
    private static BlockPos shaftHead(ServerLevel level, BlockPos origin, Vec3i size) {
        int reach = Math.min(6, Math.max(size.getX(), size.getZ()) / 2 + 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        int best = 0;
        for (int dy = size.getY(); dy >= -1; --dy) {
            for (int dx = -reach; dx <= reach; ++dx) {
                for (int dz = -reach; dz <= reach; ++dz) {
                    m.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.getBlockState((BlockPos)m).isAir()) continue;
                    int stairs = MineShaft.stairsAround(level, (BlockPos)m);
                    if (stairs == 8) {
                        return m.immutable();
                    }
                    if (stairs < 6 || stairs <= best) continue;
                    best = stairs;
                    nearest = m.immutable();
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
                m.set(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                if (!level.getBlockState((BlockPos)m).is(BlockTags.STAIRS)) continue;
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
                m.set(shaft.getX() + dx, shaft.getY(), shaft.getZ() + dz);
                MineShaft.fillIfOpen(level, (BlockPos)m);
            }
        }
    }

    private static void fillIfOpen(ServerLevel level, BlockPos pos) {
        boolean open;
        if (pos.getY() <= level.getMinBuildHeight()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.BEDROCK)) {
            return;
        }
        boolean bl = open = state.isAir() || !state.getFluidState().isEmpty() || state.canBeReplaced() || !state.isSolidRender((BlockGetter)level, pos);
        if (open) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 34);
        }
    }

    private MineShaft() {
    }
}

