/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.materialize.Chunks;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.SafeSpawn;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class CivilianMaterializer {
    public static List<UUID> spawn(ServerLevel level, FactionData faction, int count, Deque<Vec3> houseQueue) {
        ArrayList<UUID> spawned = new ArrayList<UUID>();
        BlockPos center = faction.getCenterPos();
        for (int i = 0; i < count; ++i) {
            Mob civilian;
            Vec3 pos;
            Vec3 vec3 = pos = !houseQueue.isEmpty() ? houseQueue.poll() : SafeSpawn.around(level, center, i, Math.max(1, count));
            if (!Chunks.entitiesLoaded(level, pos) || (civilian = CivilianMaterializer.spawnAt(level, pos)) == null) continue;
            MaterializationManager.tagVillager((Entity)civilian, faction.getId());
            spawned.add(civilian.m_20148_());
        }
        RecruitsVillages.LOGGER.info("Materialized {} civilian(s) for faction '{}'", (Object)spawned.size(), (Object)faction.getName());
        return spawned;
    }

    @Nullable
    public static Mob spawnAt(ServerLevel level, Vec3 pos) {
        EntityType<?> type = CivilianMaterializer.resolveType();
        Entity entity = type.m_20615_((Level)level);
        if (!(entity instanceof Mob)) {
            if (entity != null) {
                entity.m_146870_();
            }
            RecruitsVillages.LOGGER.warn("Configured civilianEntityType '{}' is not a mob; no civilian spawned", RecruitsVillagesConfig.CIVILIAN_ENTITY_TYPE.get());
            return null;
        }
        Mob civilian = (Mob)entity;
        civilian.m_7678_(pos.f_82479_, pos.f_82480_, pos.f_82481_, level.m_213780_().m_188501_() * 360.0f, 0.0f);
        civilian.m_6518_((ServerLevelAccessor)level, level.m_6436_(BlockPos.m_274446_((Position)pos)), MobSpawnType.MOB_SUMMONED, null, null);
        civilian.m_21530_();
        civilian.m_21553_(false);
        level.m_7967_((Entity)civilian);
        return civilian;
    }

    public static EntityType<?> civilianType() {
        return CivilianMaterializer.resolveType();
    }

    public static void capture(ServerLevel level, FactionData faction, List<UUID> villagers) {
        int removed = 0;
        for (UUID id : villagers) {
            Entity entity = level.m_8791_(id);
            if (entity == null || !entity.m_6084_()) continue;
            ++removed;
            faction.forgetCivilianBody(id);
            entity.m_146870_();
        }
        RecruitsVillages.LOGGER.info("Captured faction '{}' civilians: {} stood down, {} already out of range (model keeps {})", new Object[]{faction.getName(), removed, villagers.size() - removed, faction.getCivilianCount()});
    }

    public static void discard(ServerLevel level, List<UUID> villagers) {
        for (UUID id : villagers) {
            Entity entity = level.m_8791_(id);
            if (entity == null) continue;
            entity.m_146870_();
        }
    }

    private static EntityType<?> resolveType() {
        ResourceLocation id = ResourceLocation.m_135820_((String)((String)RecruitsVillagesConfig.CIVILIAN_ENTITY_TYPE.get()));
        EntityType found = id == null ? null : (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(id);
        return found != null ? found : EntityType.f_20492_;
    }

    private CivilianMaterializer() {
    }
}

