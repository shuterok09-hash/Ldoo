/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;





import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.nbt.NbtOps;
import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.ArmourTrim;
import com.diego.recruitsvillages.materialize.Chunks;
import com.diego.recruitsvillages.materialize.LeaderAI;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.Mounts;
import com.diego.recruitsvillages.materialize.RecruitGear;
import com.diego.recruitsvillages.materialize.SafeSpawn;
import com.diego.recruitsvillages.materialize.Shields;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.ai.RestGoal;
import com.talhanation.recruits.init.ModEntityTypes;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class RecruitMaterializer {
    public static Map<UUID, UUID> spawn(ServerLevel level, FactionData faction, int limit, List<Vec3> townHall, Deque<Vec3> houseQueue, Map<UUID, UUID> spawned) {
        BlockPos center = faction.getCenterPos();
        List<RecruitUnit> toSpawn = RecruitMaterializer.unitsToSpawn(faction, limit);
        HashSet<UUID> alreadyEmbodied = new HashSet<UUID>(spawned.values());
        int guards = Math.min((Integer)RecruitsVillagesConfig.LEADER_RETINUE.get(), Math.max(0, toSpawn.size() - 1));
        for (int i = 0; i < toSpawn.size(); ++i) {
            AbstractRecruitEntity recruit;
            Vec3 pos;
            RecruitUnit unit = toSpawn.get(i);
            if (alreadyEmbodied.contains(unit.getId()) || unit.getBodyId() != null || !Chunks.entitiesLoaded(level, pos = i <= guards && !townHall.isEmpty() ? townHall.get(Math.min(i, townHall.size() - 1)) : (!houseQueue.isEmpty() ? houseQueue.poll() : RecruitMaterializer.ringPos(level, center, i, toSpawn.size()))) || (recruit = RecruitMaterializer.spawnUnitAt(level, faction, unit, pos)) == null) continue;
            spawned.put(recruit.getUUID(), unit.getId());
        }
        RecruitsVillages.LOGGER.info("Materialized {} of {} recruit(s) for faction '{}' (bed limit {})", new Object[]{spawned.size(), faction.getRoster().size(), faction.getName(), limit});
        return spawned;
    }

    public static Map<UUID, UUID> spawn(ServerLevel level, FactionData faction, int limit, List<Vec3> townHall, Deque<Vec3> houseQueue) {
        return RecruitMaterializer.spawn(level, faction, limit, townHall, houseQueue, new LinkedHashMap<UUID, UUID>());
    }

    public static List<RecruitUnit> unitsToSpawn(FactionData faction, int limit) {
        ArrayList<RecruitUnit> out = new ArrayList<RecruitUnit>();
        if (limit <= 0) {
            return out;
        }
        RecruitUnit leader = faction.getLeaderUnit();
        if (leader != null) {
            out.add(leader);
        }
        for (RecruitUnit u : faction.getRoster()) {
            if (out.size() >= limit) break;
            if (leader != null && u.getId().equals(leader.getId())) continue;
            out.add(u);
        }
        return out;
    }

    public static Vec3 ringPos(ServerLevel level, BlockPos center, int index, int total) {
        return SafeSpawn.around(level, center, index, Math.max(1, total));
    }

    @Nullable
    public static AbstractRecruitEntity spawnUnitAt(ServerLevel level, FactionData faction, RecruitUnit unit, Vec3 pos) {
        AbstractRecruitEntity recruit = RecruitMaterializer.createRecruit(level, unit.getType());
        if (recruit == null) {
            return null;
        }
        pos = SafeSpawn.forType(level, pos, faction.getCenterPos().getY(), unit.getType());
        recruit.setPos(pos.x, pos.y, pos.z);
        recruit.setYRot(level.getRandom().nextFloat() * 360.0f);
        recruit.setXRot(0.0f);
        unit.setBody(recruit.getUUID(), recruit.blockPosition());
        recruit.initSpawn();
        recruit.setXpLevel(unit.getLevel());
        recruit.setGroupUUID(faction.getId());
        RecruitMaterializer.forbidSleep(recruit);
        CompoundTag saved = unit.getInventoryTag();
        if (saved != null) {
            RecruitMaterializer.restoreState(recruit, saved);
            RecruitGear.applyArmourOnly(recruit, unit);
            RecruitGear.applyWeaponOnly(recruit, unit);
        } else {
            RecruitGear.apply(recruit, unit);
        }
        if (unit.getId().equals(faction.getLeaderRef())) {
            RecruitGear.commissionLeader(unit);
            RecruitGear.applyArmourOnly(recruit, unit);
            LeaderAI.dressLeader(recruit, faction);
        } else if (unit.getRole() == 2) {
            LeaderAI.dressGuard(recruit);
        }
        Shields.apply(recruit, unit, faction);
        ArmourTrim.dress(level, faction, recruit);
        MaterializationManager.tagUnit((Entity)recruit, faction.getId(), unit.getId());
        level.addFreshEntity((Entity)recruit);
        RecruitsFactionBridge.assignRecruit(level, faction, recruit);
        return recruit;
    }

    public static void reenlist(ServerLevel level, FactionData faction, RecruitUnit unit, AbstractRecruitEntity recruit) {
        unit.setBody(recruit.getUUID(), recruit.blockPosition());
        recruit.setXpLevel(unit.getLevel());
        recruit.setGroupUUID(faction.getId());
        RecruitMaterializer.forbidSleep(recruit);
        RecruitGear.applyArmourOnly(recruit, unit);
        RecruitGear.applyWeaponOnly(recruit, unit);
        if (unit.getId().equals(faction.getLeaderRef())) {
            LeaderAI.dressLeader(recruit, faction);
        } else if (unit.getRole() == 2) {
            LeaderAI.dressGuard(recruit);
        }
        Shields.apply(recruit, unit, faction);
        ArmourTrim.dress(level, faction, recruit);
        RecruitsFactionBridge.assignRecruit(level, faction, recruit);
    }

    public static void capture(ServerLevel level, FactionData faction, Map<UUID, UUID> spawned) {
        LinkedHashMap<UUID, RecruitUnit> byUnit = new LinkedHashMap<UUID, RecruitUnit>();
        for (RecruitUnit recruitUnit : faction.getRoster()) {
            byUnit.put(recruitUnit.getId(), recruitUnit);
        }
        int resolved = 0;
        for (Map.Entry<UUID, UUID> entry : spawned.entrySet()) {
            AbstractRecruitEntity recruit;
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof AbstractRecruitEntity) || !(recruit = (AbstractRecruitEntity)entity).isAlive()) continue;
            RecruitUnit unit = (RecruitUnit)byUnit.get(entry.getValue());
            if (unit != null) {
                unit.setLevel(recruit.getXpLevel());
                unit.setInventoryTag(RecruitMaterializer.saveState(recruit));
            }
            if (unit != null) {
                unit.clearBody();
            }
            Mounts.discard(level, recruit);
            recruit.discard();
            ++resolved;
        }
        int n = spawned.size() - resolved;
        RecruitsVillages.LOGGER.info("Captured faction '{}' back to model: {} recruit(s) stood down, {} already out of range (kept in the model), {} on the roster", new Object[]{faction.getName(), resolved, n, faction.getRecruitCount()});
    }

    public static void standDown(ServerLevel level, RecruitUnit unit, AbstractRecruitEntity recruit) {
        unit.setLevel(recruit.getXpLevel());
        unit.setInventoryTag(RecruitMaterializer.saveState(recruit));
        unit.clearBody();
        Mounts.discard(level, recruit);
        recruit.discard();
    }

    public static void syncToModel(ServerLevel level, FactionData faction, Map<UUID, UUID> spawned) {
        if (spawned.isEmpty()) {
            return;
        }
        LinkedHashMap<UUID, RecruitUnit> byUnit = new LinkedHashMap<UUID, RecruitUnit>();
        for (RecruitUnit recruitUnit : faction.getRoster()) {
            byUnit.put(recruitUnit.getId(), recruitUnit);
        }
        for (Map.Entry entry : spawned.entrySet()) {
            AbstractRecruitEntity r;
            Entity entity;
            RecruitUnit unit = (RecruitUnit)byUnit.get(entry.getValue());
            if (unit == null || !((entity = level.getEntity((UUID)entry.getKey())) instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
            unit.setLevel(r.getXpLevel());
            unit.setInventoryTag(RecruitMaterializer.saveState(r));
            unit.noteBodyAt(r.blockPosition());
        }
    }

    private static CompoundTag saveState(AbstractRecruitEntity recruit) {
        SimpleContainer inv = recruit.getInventory();
        ListTag items = new ListTag();
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            CompoundTag slot = new CompoundTag();
            slot.putByte("Slot", (byte)i);
            Tag encoded = ItemStack.CODEC.encodeStart(recruit.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack).result().orElse(null);
            if (!(encoded instanceof CompoundTag stackTag)) continue;
            slot.put("Stack", stackTag);
            items.add(slot);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Items", (Tag)items);
        tag.putFloat("Hunger", recruit.getHunger());
        return tag;
    }

    private static void restoreState(AbstractRecruitEntity recruit, CompoundTag tag) {
        SimpleContainer inv = recruit.getInventory();
        inv.clearContent();
        ListTag items = tag.getListOrEmpty("Items");
        for (int i = 0; i < items.size(); ++i) {
            CompoundTag slot = items.getCompoundOrEmpty(i);
            int idx = slot.getByte("Slot").orElse((byte)0) & 0xFF;
            if (idx >= inv.getContainerSize()) continue;
            CompoundTag stackTag = slot.getCompoundOrEmpty("Stack");
            inv.setItem(idx, ItemStack.CODEC.parse(recruit.registryAccess().createSerializationContext(NbtOps.INSTANCE), stackTag).result().orElse(ItemStack.EMPTY));
        }
        for (EquipmentSlot es : EquipmentSlot.values()) {
            int idx = recruit.getInventorySlotIndex(es);
            if (idx < 0 || idx >= inv.getContainerSize()) continue;
            recruit.setItemSlot(es, inv.getItem(idx));
        }
        recruit.onInventoryChanged();
        recruit.setHunger(tag.getFloatOr("Hunger", 0.0f));
    }

    public static void forbidSleep(AbstractRecruitEntity recruit) {
        recruit.setShouldRest(false);
        recruit.goalSelector.removeAllGoals(goal -> goal instanceof RestGoal);
    }

    @Nullable
    public static AbstractRecruitEntity createRecruit(ServerLevel level, String type) {
        AbstractRecruitEntity r;
        EntityType<?> entityType = RecruitMaterializer.resolveType(type);
        Entity entity = entityType.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (entity instanceof AbstractRecruitEntity) {
            AbstractRecruitEntity recruit = (AbstractRecruitEntity)entity;
            return recruit;
        }
        if (entity != null) {
            entity.discard();
        }
        RecruitsVillages.LOGGER.warn("Type '{}' is not a recruit; falling back to recruits:recruit", (Object)type);
        Entity fallback = ((EntityType)ModEntityTypes.RECRUIT.get()).create(level, EntitySpawnReason.MOB_SUMMONED);
        return fallback instanceof AbstractRecruitEntity ? (r = (AbstractRecruitEntity)fallback) : null;
    }

    private static EntityType<?> resolveType(String type) {
        EntityType found;
        Identifier id = Identifier.tryParse((String)type);
        if (id != null && (found = BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null)) != null) {
            return found;
        }
        return (EntityType)ModEntityTypes.RECRUIT.get();
    }

    private RecruitMaterializer() {
    }
}

