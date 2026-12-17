/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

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
            spawned.put(recruit.m_20148_(), unit.getId());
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
        pos = SafeSpawn.forType(level, pos, faction.getCenterPos().m_123342_(), unit.getType());
        recruit.m_7678_(pos.f_82479_, pos.f_82480_, pos.f_82481_, level.m_213780_().m_188501_() * 360.0f, 0.0f);
        unit.setBody(recruit.m_20148_(), recruit.m_20183_());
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
        level.m_7967_((Entity)recruit);
        RecruitsFactionBridge.assignRecruit(level, faction, recruit);
        return recruit;
    }

    public static void reenlist(ServerLevel level, FactionData faction, RecruitUnit unit, AbstractRecruitEntity recruit) {
        unit.setBody(recruit.m_20148_(), recruit.m_20183_());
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
            Entity entity = level.m_8791_(entry.getKey());
            if (!(entity instanceof AbstractRecruitEntity) || !(recruit = (AbstractRecruitEntity)entity).m_6084_()) continue;
            RecruitUnit unit = (RecruitUnit)byUnit.get(entry.getValue());
            if (unit != null) {
                unit.setLevel(recruit.getXpLevel());
                unit.setInventoryTag(RecruitMaterializer.saveState(recruit));
            }
            if (unit != null) {
                unit.clearBody();
            }
            Mounts.discard(level, recruit);
            recruit.m_146870_();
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
        recruit.m_146870_();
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
            if (unit == null || !((entity = level.m_8791_((UUID)entry.getKey())) instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).m_6084_()) continue;
            unit.setLevel(r.getXpLevel());
            unit.setInventoryTag(RecruitMaterializer.saveState(r));
            unit.noteBodyAt(r.m_20183_());
        }
    }

    private static CompoundTag saveState(AbstractRecruitEntity recruit) {
        SimpleContainer inv = recruit.getInventory();
        ListTag items = new ListTag();
        for (int i = 0; i < inv.m_6643_(); ++i) {
            ItemStack stack = inv.m_8020_(i);
            if (stack.m_41619_()) continue;
            CompoundTag slot = new CompoundTag();
            slot.m_128344_("Slot", (byte)i);
            stack.m_41739_(slot);
            items.add((Object)slot);
        }
        CompoundTag tag = new CompoundTag();
        tag.m_128365_("Items", (Tag)items);
        tag.m_128350_("Hunger", recruit.getHunger());
        return tag;
    }

    private static void restoreState(AbstractRecruitEntity recruit, CompoundTag tag) {
        SimpleContainer inv = recruit.getInventory();
        inv.m_6211_();
        ListTag items = tag.m_128437_("Items", 10);
        for (int i = 0; i < items.size(); ++i) {
            CompoundTag slot = items.m_128728_(i);
            int idx = slot.m_128445_("Slot") & 0xFF;
            if (idx >= inv.m_6643_()) continue;
            inv.m_6836_(idx, ItemStack.m_41712_((CompoundTag)slot));
        }
        for (EquipmentSlot es : EquipmentSlot.values()) {
            int idx = recruit.getInventorySlotIndex(es);
            if (idx < 0 || idx >= inv.m_6643_()) continue;
            recruit.m_8061_(es, inv.m_8020_(idx));
        }
        recruit.onInventoryChanged();
        recruit.setHunger(tag.m_128457_("Hunger"));
    }

    public static void forbidSleep(AbstractRecruitEntity recruit) {
        recruit.setShouldRest(false);
        recruit.f_21345_.m_262460_(goal -> goal instanceof RestGoal);
    }

    @Nullable
    public static AbstractRecruitEntity createRecruit(ServerLevel level, String type) {
        AbstractRecruitEntity r;
        EntityType<?> entityType = RecruitMaterializer.resolveType(type);
        Entity entity = entityType.m_20615_((Level)level);
        if (entity instanceof AbstractRecruitEntity) {
            AbstractRecruitEntity recruit = (AbstractRecruitEntity)entity;
            return recruit;
        }
        if (entity != null) {
            entity.m_146870_();
        }
        RecruitsVillages.LOGGER.warn("Type '{}' is not a recruit; falling back to recruits:recruit", (Object)type);
        Entity fallback = ((EntityType)ModEntityTypes.RECRUIT.get()).m_20615_((Level)level);
        return fallback instanceof AbstractRecruitEntity ? (r = (AbstractRecruitEntity)fallback) : null;
    }

    private static EntityType<?> resolveType(String type) {
        EntityType found;
        ResourceLocation id = ResourceLocation.m_135820_((String)type);
        if (id != null && (found = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(id)) != null) {
            return found;
        }
        return (EntityType)ModEntityTypes.RECRUIT.get();
    }

    private RecruitMaterializer() {
    }
}

