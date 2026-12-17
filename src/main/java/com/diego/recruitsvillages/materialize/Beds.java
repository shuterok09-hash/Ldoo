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
        for (LivingEntity e : level.m_6443_(LivingEntity.class, box.m_82400_(2.0), LivingEntity::m_5803_)) {
            e.m_21257_().ifPresent(sleptIn::add);
        }
        int freed = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = (int)Math.floor(box.f_82288_); x <= (int)Math.floor(box.f_82291_); ++x) {
            for (int z = (int)Math.floor(box.f_82290_); z <= (int)Math.floor(box.f_82293_); ++z) {
                for (int y = (int)Math.floor(box.f_82289_); y <= (int)Math.floor(box.f_82292_); ++y) {
                    cursor.m_122178_(x, y, z);
                    BlockState state = level.m_8055_((BlockPos)cursor);
                    if (!state.m_204336_(BlockTags.f_13038_) || !state.m_61138_((Property)BedBlock.f_49441_) || !((Boolean)state.m_61143_((Property)BedBlock.f_49441_)).booleanValue() || sleptIn.contains(cursor.m_7949_())) continue;
                    level.m_7731_(cursor.m_7949_(), (BlockState)state.m_61124_((Property)BedBlock.f_49441_, (Comparable)Boolean.valueOf(false)), 35);
                    ++freed;
                }
            }
        }
        return freed;
    }

    private Beds() {
    }
}

