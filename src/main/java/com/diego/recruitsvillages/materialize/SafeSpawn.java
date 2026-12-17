/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

public final class SafeSpawn {
    private static final int LAND_SEARCH_RADIUS = 6;
    private static final int OPEN_SEARCH_RADIUS = 12;

    public static Vec3 around(ServerLevel level, BlockPos center, int index, int total) {
        double radius = SafeSpawn.ringRadius(level, center);
        double angle = total <= 0 ? 0.0 : Math.PI * 2 * (double)index / (double)total;
        double r = radius + level.m_213780_().m_188500_() * 2.0;
        int x = center.m_123341_() + (int)Math.round(r * Math.cos(angle));
        int z = center.m_123343_() + (int)Math.round(r * Math.sin(angle));
        return SafeSpawn.groundSpot(level, x, z, center.m_123342_());
    }

    public static Vec3 onGround(ServerLevel level, int x, int z, int baseY) {
        return SafeSpawn.groundSpot(level, x, z, baseY);
    }

    public static Vec3 ring(ServerLevel level, BlockPos center, int index, int total, double radius, int baseY) {
        double angle = total <= 0 ? 0.0 : Math.PI * 2 * (double)index / (double)total;
        double r = radius + level.m_213780_().m_188500_() * 1.5;
        int x = center.m_123341_() + (int)Math.round(r * Math.cos(angle));
        int z = center.m_123343_() + (int)Math.round(r * Math.sin(angle));
        return SafeSpawn.groundSpot(level, x, z, baseY);
    }

    private static double ringRadius(ServerLevel level, BlockPos center) {
        Optional townHall = level.m_215082_().m_230407_(new ResourceLocation("recruitsvillages", "town_hall"));
        int half = 6;
        if (townHall.isPresent()) {
            Vec3i size = ((StructureTemplate)townHall.get()).m_163801_();
            half = Math.max(size.m_123341_(), size.m_123343_()) / 2 + 2;
        }
        return Math.max(half, 6);
    }

    public static Vec3 musterPoint(ServerLevel level, BlockPos start, BlockPos toward, int maxRise) {
        double dz;
        int refY = toward.m_123342_();
        double dx = toward.m_123341_() - start.m_123341_();
        double dist = Math.sqrt(dx * dx + (dz = (double)(toward.m_123343_() - start.m_123343_())) * dz);
        if (dist < 1.0) {
            return SafeSpawn.groundSpot(level, start.m_123341_(), start.m_123343_(), refY);
        }
        double ux = dx / dist;
        double uz = dz / dist;
        int steps = (int)Math.min(dist, 96.0);
        for (int s = 0; s <= steps; s += 3) {
            int z;
            int x = start.m_123341_() + (int)Math.round(ux * (double)s);
            int y = SafeSpawn.landStandY(level, x, z = start.m_123343_() + (int)Math.round(uz * (double)s), refY);
            if (y == Integer.MIN_VALUE || y > refY + maxRise) continue;
            return new Vec3((double)x + 0.5, (double)y, (double)z + 0.5);
        }
        return SafeSpawn.groundSpot(level, start.m_123341_(), start.m_123343_(), refY);
    }

    public static Vec3 openGround(ServerLevel level, BlockPos desired, int baseY, int clearance) {
        if (clearance <= 0) {
            return SafeSpawn.groundSpot(level, desired.m_123341_(), desired.m_123343_(), baseY);
        }
        for (int r = 0; r <= 12; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    int nz;
                    int nx;
                    int y;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || (y = SafeSpawn.landStandY(level, nx = desired.m_123341_() + dx, nz = desired.m_123343_() + dz, baseY)) == Integer.MIN_VALUE || !SafeSpawn.isClear(level, nx, y, nz, clearance)) continue;
                    return new Vec3((double)nx + 0.5, (double)y, (double)nz + 0.5);
                }
            }
        }
        return SafeSpawn.groundSpot(level, desired.m_123341_(), desired.m_123343_(), baseY);
    }

    private static boolean isClear(ServerLevel level, int x, int y, int z, int clearance) {
        for (int dx = -clearance; dx <= clearance; ++dx) {
            for (int dz = -clearance; dz <= clearance; ++dz) {
                int ny;
                if (dx == 0 && dz == 0 || (ny = SafeSpawn.landStandY(level, x + dx, z + dz, y)) != Integer.MIN_VALUE && Math.abs(ny - y) <= 1) continue;
                return false;
            }
        }
        return true;
    }

    private static Vec3 groundSpot(ServerLevel level, int x, int z, int baseY) {
        for (int r = 0; r <= 6; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    int nz;
                    int nx;
                    int y;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || (y = SafeSpawn.landStandY(level, nx = x + dx, nz = z + dz, baseY)) == Integer.MIN_VALUE) continue;
                    return new Vec3((double)nx + 0.5, (double)y, (double)nz + 0.5);
                }
            }
        }
        return new Vec3((double)x + 0.5, (double)SafeSpawn.standY(level, x, z, baseY), (double)z + 0.5);
    }

    private static int landStandY(ServerLevel level, int x, int z, int baseY) {
        int minY = level.m_141937_() + 1;
        int maxY = level.m_151558_() - 2;
        int surface = level.m_6924_(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        boolean surfaceUsable = surface > level.m_141937_();
        int top = Math.min(maxY, Math.max(surfaceUsable ? surface : baseY, baseY) + 3);
        int bottom = Math.max(minY, Math.min(surfaceUsable ? surface : baseY, baseY) - 8);
        for (int y = top; y >= bottom; --y) {
            boolean land;
            BlockState below = level.m_8055_(new BlockPos(x, y - 1, z));
            boolean bl = land = !below.m_60795_() && below.m_60819_().m_76178_() && !below.m_204336_(BlockTags.f_13106_) && !below.m_204336_(BlockTags.f_13035_);
            if (!land || !SafeSpawn.passable(level.m_8055_(new BlockPos(x, y, z))) || !SafeSpawn.passable(level.m_8055_(new BlockPos(x, y + 1, z)))) continue;
            return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean passable(BlockState state) {
        return (state.m_60795_() || state.m_247087_()) && state.m_60819_().m_76178_();
    }

    private static int standY(ServerLevel level, int x, int z, int baseY) {
        int minY = level.m_141937_() + 1;
        int maxY = level.m_151558_() - 2;
        int surface = level.m_6924_(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        boolean surfaceUsable = surface > level.m_141937_();
        int top = Math.min(maxY, Math.max(surfaceUsable ? surface : baseY, baseY) + 3);
        int bottom = Math.max(minY, Math.min(surfaceUsable ? surface : baseY, baseY) - 6);
        for (int y = top; y >= bottom; --y) {
            boolean groundBelow = !level.m_8055_(new BlockPos(x, y - 1, z)).m_60795_();
            boolean feetClear = level.m_8055_(new BlockPos(x, y, z)).m_60795_();
            boolean headClear = level.m_8055_(new BlockPos(x, y + 1, z)).m_60795_();
            if (!groundBelow || !feetClear || !headClear) continue;
            return y;
        }
        return Mth.m_14045_((int)(surfaceUsable ? surface : baseY), (int)minY, (int)maxY);
    }

    public static Vec3 forType(ServerLevel level, Vec3 desired, int baseY, String type) {
        int clearance = SafeSpawn.clearanceFor(type);
        if (clearance <= 0) {
            return desired;
        }
        return SafeSpawn.openGround(level, BlockPos.m_274446_((Position)desired), baseY, clearance);
    }

    public static int clearanceFor(String type) {
        return ((List)RecruitsVillagesConfig.MOUNTED_TYPES.get()).contains(type) ? (Integer)RecruitsVillagesConfig.MOUNTED_CLEARANCE.get() : 0;
    }

    private SafeSpawn() {
    }
}

