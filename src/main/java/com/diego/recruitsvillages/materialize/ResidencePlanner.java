/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.SafeSpawn;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class ResidencePlanner {
    public static List<Vec3> houseSlots(ServerLevel level, FactionData faction) {
        ArrayList<Vec3> slots = new ArrayList<Vec3>();
        int beds = (Integer)RecruitsVillagesConfig.BEDS_PER_HOUSE.get();
        for (StructureSlot s : faction.getStructures()) {
            BlockPos pos;
            if (!s.isBuilt() || !s.isPlaced() || !s.getType().equals("house") || (pos = StructurePlacer.positionOf(faction, s)) == null) continue;
            Vec3i size = StructurePlacer.footprintOf(level, "house");
            double radius = (double)Math.max(size.m_123341_(), size.m_123343_()) / 2.0 + 2.0;
            for (int i = 0; i < beds; ++i) {
                slots.add(SafeSpawn.ring(level, pos, i, beds, radius, pos.m_123342_()));
            }
        }
        return slots;
    }

    public static List<Vec3> townHallSlots(ServerLevel level, FactionData faction, int count) {
        ArrayList<Vec3> slots = new ArrayList<Vec3>();
        if (count <= 0) {
            return slots;
        }
        BlockPos th = ResidencePlanner.townHallPos(faction);
        Vec3i size = StructurePlacer.footprintOf(level, "town_hall");
        double radius = (double)Math.max(size.m_123341_(), size.m_123343_()) / 2.0 + 3.0;
        for (int i = 0; i < count; ++i) {
            slots.add(SafeSpawn.ring(level, th, i, Math.max(count, 4), radius, th.m_123342_()));
        }
        return slots;
    }

    @Nullable
    public static Vec3 houseSlot(ServerLevel level, FactionData faction, int index) {
        List<Vec3> slots = ResidencePlanner.houseSlots(level, faction);
        return slots.isEmpty() ? null : slots.get(Math.floorMod(index, slots.size()));
    }

    public static BlockPos townHallPos(FactionData faction) {
        for (StructureSlot s : faction.getStructures()) {
            if (!s.getType().equals("town_hall") || !s.hasPlacedPos()) continue;
            return new BlockPos(s.getPlacedX(), s.getPlacedY(), s.getPlacedZ());
        }
        return faction.getCenterPos();
    }

    private ResidencePlanner() {
    }
}

