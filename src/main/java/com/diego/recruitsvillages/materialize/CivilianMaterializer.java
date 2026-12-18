/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;


import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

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
            spawned.add(civilian.getUUID());
        }
        RecruitsVillages.LOGGER.info("Materialized {} civilian(s) for faction '{}'", (Object)spawned.size(), (Object)faction.getName());
        return spawned;
    }

    @Nullable
    public static Mob spawnAt(ServerLevel level, Vec3 pos) {
        EntityType<?> type = CivilianMaterializer.resolveType();
        Entity entity = type.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (!(entity instanceof Mob)) {
            if (entity != null) {
                entity.discard();
            }
            RecruitsVillages.LOGGER.warn("Configured civilianEntityType '{}' is not a mob; no civilian spawned", RecruitsVillagesConfig.CIVILIAN_ENTITY_TYPE.get());
            return null;
        }
        Mob civilian = (Mob)entity;
        civilian.setPos(pos.x, pos.y, pos.z);
        civilian.setYRot(level.getRandom().nextFloat() * 360.0f);
        civilian.setXRot(0.0f);
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(civilian, level, level.getCurrentDifficultyAt(BlockPos.containing((Position)pos)), EntitySpawnReason.MOB_SUMMONED, null);
        civilian.setPersistenceRequired();
        civilian.setCanPickUpLoot(false);
        level.addFreshEntity((Entity)civilian);
        return civilian;
    }

    public static EntityType<?> civilianType() {
        return CivilianMaterializer.resolveType();
    }

    public static void capture(ServerLevel level, FactionData faction, List<UUID> villagers) {
        int removed = 0;
        for (UUID id : villagers) {
            Entity entity = level.getEntity(id);
            if (entity == null || !entity.isAlive()) continue;
            ++removed;
            faction.forgetCivilianBody(id);
            entity.discard();
        }
        RecruitsVillages.LOGGER.info("Captured faction '{}' civilians: {} stood down, {} already out of range (model keeps {})", new Object[]{faction.getName(), removed, villagers.size() - removed, faction.getCivilianCount()});
    }

    public static void discard(ServerLevel level, List<UUID> villagers) {
        for (UUID id : villagers) {
            Entity entity = level.getEntity(id);
            if (entity == null) continue;
            entity.discard();
        }
    }

    private static EntityType<?> resolveType() {
        Identifier id = Identifier.tryParse((String)((String)RecruitsVillagesConfig.CIVILIAN_ENTITY_TYPE.get()));
        EntityType found = id == null ? null : BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null);
        return found != null ? found : BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse("minecraft:villager")).map(reference -> reference.value()).orElseThrow();
    }

    private CivilianMaterializer() {
    }
}

