/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;

public final class Beds {
    public static int clearStaleOccupancy(ServerLevel level, FactionData faction) {
        int freed = 0;
        for (StructureSlot slot : faction.getStructures()) {
            AABB box;
            if (!slot.isPlaced() || !slot.getType().equals("house") || (box = StructurePlacer.placedBox(level, faction, slot)) == null) continue;
            freed += Beds.clearIn(level, box);
        }
        if (freed > 0) {
            RecruitsVillages.LOGGER.info("Faction '{}': freed {} bed(s) that were marked occupied with nobody in them", (Object)faction.getName(), (Object)freed);
        }
        return freed;
    }

    public static int clearIn(ServerLevel level, AABB box) {
        HashSet sleptIn = new HashSet();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box.inflate(2.0), LivingEntity::isSleeping)) {
            e.getSleepingPos().ifPresent(sleptIn::add);
        }
        int freed = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = (int)Math.floor(box.minX); x <= (int)Math.floor(box.maxX); ++x) {
            for (int z = (int)Math.floor(box.minZ); z <= (int)Math.floor(box.maxZ); ++z) {
                for (int y = (int)Math.floor(box.minY); y <= (int)Math.floor(box.maxY); ++y) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState((BlockPos)cursor);
                    if (!state.is(BlockTags.BEDS) || !state.hasProperty((Property)BedBlock.OCCUPIED) || !((Boolean)state.getValue((Property)BedBlock.OCCUPIED)).booleanValue() || sleptIn.contains(cursor.immutable())) continue;
                    level.setBlock(cursor.immutable(), (BlockState)state.setValue((Property)BedBlock.OCCUPIED, (Comparable)Boolean.valueOf(false)), 35);
                    ++freed;
                }
            }
        }
        return freed;
    }

    private Beds() {
    }
}

