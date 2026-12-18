/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;


import net.minecraft.core.UUIDUtil;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.MusketCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.ArmourTrim;
import com.diego.recruitsvillages.materialize.Beds;
import com.diego.recruitsvillages.materialize.Chunks;
import com.diego.recruitsvillages.materialize.CivilianMaterializer;
import com.diego.recruitsvillages.materialize.FoodVisuals;
import com.diego.recruitsvillages.materialize.LeaderAI;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.Mounts;
import com.diego.recruitsvillages.materialize.Patrol;
import com.diego.recruitsvillages.materialize.RecruitMaterializer;
import com.diego.recruitsvillages.materialize.ResidencePlanner;
import com.diego.recruitsvillages.materialize.Shields;
import com.diego.recruitsvillages.materialize.Smith;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.materialize.TownHallLectern;
import com.diego.recruitsvillages.materialize.WorkerMaterializer;
import com.diego.recruitsvillages.sim.DeferredWork;
import com.diego.recruitsvillages.sim.FoodProduction;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.Parties;
import com.diego.recruitsvillages.sim.Population;
import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MaterializationManager {
    private static final Map<UUID, Active> ACTIVE = new HashMap<UUID, Active>();
    private static final Map<UUID, UUID> ENTITY_TO_FACTION = new HashMap<UUID, UUID>();
    private static final Map<UUID, UUID> VILLAGER_TO_FACTION = new HashMap<UUID, UUID>();
    private static final Map<UUID, UUID> WORKER_TO_FACTION = new HashMap<UUID, UUID>();
    private static final String VILLAGER_FACTION_TAG = "RVVillagerFaction";
    private static final String WORKER_SLOT_TAG = "RVWorkerSlot";
    private static final String UNIT_FACTION_TAG = "RVUnitFaction";
    private static final String UNIT_ID_TAG = "RVUnit";
    private static final int VERTICAL_REACH = 32;
    private static final Map<UUID, Long> LAST_HIRE = new HashMap<UUID, Long>();
    private static final long REHIRE_WARN_TICKS = 200L;

    /**
     * Drops transient per-world indexes after materialized villagers/recruits have been captured.
     * This prevents UUIDs and ServerLevel instances from one integrated-server world leaking
     * into the next world in the same client JVM.
     */
    public static void resetRuntimeState() {
        ACTIVE.clear();
        ENTITY_TO_FACTION.clear();
        VILLAGER_TO_FACTION.clear();
        WORKER_TO_FACTION.clear();
        LAST_HIRE.clear();
    }

    public static void tagUnit(Entity entity, UUID factionId, UUID unitId) {
        entity.getPersistentData().putIntArray(UNIT_FACTION_TAG, UUIDUtil.uuidToIntArray(factionId));
        entity.getPersistentData().putIntArray(UNIT_ID_TAG, UUIDUtil.uuidToIntArray(unitId));
    }

    @Nullable
    private static UUID taggedUnitOf(Entity entity, UUID factionId) {
        CompoundTag d = entity.getPersistentData();
        if (!d.getIntArray(UNIT_FACTION_TAG).isPresent() || !factionId.equals(UUIDUtil.uuidFromIntArray(d.getIntArray(UNIT_FACTION_TAG).orElse(new int[4])))) {
            return null;
        }
        return d.getIntArray(UNIT_ID_TAG).isPresent() ? UUIDUtil.uuidFromIntArray(d.getIntArray(UNIT_ID_TAG).orElse(new int[4])) : null;
    }

    public static void tagVillager(Entity entity, UUID factionId) {
        entity.getPersistentData().putIntArray(VILLAGER_FACTION_TAG, UUIDUtil.uuidToIntArray(factionId));
    }

    public static void tagWorker(Entity entity, UUID factionId, UUID slotId) {
        MaterializationManager.tagVillager(entity, factionId);
        entity.getPersistentData().putIntArray(WORKER_SLOT_TAG, UUIDUtil.uuidToIntArray(slotId));
    }

    private static boolean isTaggedVillagerOf(Entity entity, UUID factionId) {
        CompoundTag d = entity.getPersistentData();
        return d.getIntArray(VILLAGER_FACTION_TAG).isPresent() && factionId.equals(UUIDUtil.uuidFromIntArray(d.getIntArray(VILLAGER_FACTION_TAG).orElse(new int[4])));
    }

    @Nullable
    private static UUID workerSlotOf(Entity entity) {
        CompoundTag d = entity.getPersistentData();
        return d.getIntArray(WORKER_SLOT_TAG).isPresent() ? UUIDUtil.uuidFromIntArray(d.getIntArray(WORKER_SLOT_TAG).orElse(new int[4])) : null;
    }

    public static AABB villageBox(FactionData faction) {
        int half = Math.max(Math.max(((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8, (Integer)RecruitsVillagesConfig.PLOT_FLATTEN_RADIUS.get()), Math.max((Integer)RecruitsVillagesConfig.VILLAGE_BUILD_RADIUS.get(), (Integer)RecruitsVillagesConfig.LEADER_DEFENCE_RANGE.get())) + 16;
        BlockPos c = faction.getCenterPos();
        return new AABB((double)(c.getX() - half), (double)(c.getY() - 32), (double)(c.getZ() - half), (double)(c.getX() + half), (double)(c.getY() + 32), (double)(c.getZ() + half));
    }

    private static Census census(ServerLevel level, FactionData faction) {
        LinkedHashMap<UUID, List<Mob>> workers = new LinkedHashMap<UUID, List<Mob>>();
        ArrayList<Mob> jobless = new ArrayList<Mob>();
        UUID id = faction.getId();
        for (Mob m : level.getEntitiesOfClass(Mob.class, MaterializationManager.villageBox(faction), e -> e.isAlive() && MaterializationManager.isTaggedVillagerOf((Entity)e, id))) {
            UUID slot = MaterializationManager.workerSlotOf((Entity)m);
            if (slot != null) {
                workers.computeIfAbsent(slot, k -> new ArrayList()).add(m);
                continue;
            }
            jobless.add(m);
        }
        return new Census(workers, jobless);
    }

    private static void adopt(FactionData faction, Active active, Census census) {
        for (UUID old : active.villagers()) {
            VILLAGER_TO_FACTION.remove(old);
        }
        for (UUID old : active.workers().keySet()) {
            WORKER_TO_FACTION.remove(old);
        }
        active.villagers().clear();
        active.workers().clear();
        UUID factionId = faction.getId();
        for (Mob mob : census.jobless()) {
            active.villagers().add(mob.getUUID());
            VILLAGER_TO_FACTION.put(mob.getUUID(), factionId);
        }
        for (Map.Entry entry : census.workers().entrySet()) {
            for (Mob w : (List<Mob>)entry.getValue()) {
                active.workers().put(w.getUUID(), (UUID)entry.getKey());
                WORKER_TO_FACTION.put(w.getUUID(), factionId);
            }
        }
    }

    public static boolean isMaterialized(UUID factionId) {
        Active active = ACTIVE.get(factionId);
        return active != null && active.populated;
    }

    public static boolean isManaged(UUID factionId) {
        return ACTIVE.containsKey(factionId);
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    public static Collection<UUID> spawnedEntities(UUID factionId) {
        Active active = ACTIVE.get(factionId);
        return active == null ? List.of() : new ArrayList<UUID>(active.spawned().keySet());
    }

    public static Map<UUID, UUID> trackedWorkers(UUID factionId) {
        Active active = ACTIVE.get(factionId);
        return active == null ? Map.of() : new HashMap<UUID, UUID>(active.workers());
    }

    public static List<UUID> trackedVillagers(UUID factionId) {
        Active active = ACTIVE.get(factionId);
        return active == null ? List.of() : new ArrayList<UUID>(active.villagers());
    }

    public static Set<UUID> activeFactionIds() {
        return new HashSet<UUID>(ACTIVE.keySet());
    }

    @Nullable
    public static ServerLevel levelOf(UUID factionId) {
        Active active = ACTIVE.get(factionId);
        return active == null ? null : active.level();
    }

    @Nullable
    public static UUID entityIdForUnit(UUID factionId, @Nullable UUID unitId) {
        Active active = ACTIVE.get(factionId);
        if (active == null || unitId == null) {
            return null;
        }
        for (Map.Entry<UUID, UUID> e : active.spawned().entrySet()) {
            if (!e.getValue().equals(unitId)) continue;
            return e.getKey();
        }
        return null;
    }

    @Nullable
    public static UUID unitIdForEntity(UUID factionId, UUID entityId) {
        Active active = ACTIVE.get(factionId);
        return active == null ? null : active.spawned().get(entityId);
    }

    public static boolean adoptStray(ServerLevel level, FactionData faction, AbstractRecruitEntity recruit) {
        Active active = ACTIVE.get(faction.getId());
        if (active == null) {
            return false;
        }
        UUID unitId = MaterializationManager.taggedUnitOf((Entity)recruit, faction.getId());
        if (unitId == null) {
            return false;
        }
        if (active.spawned().containsValue(unitId)) {
            return false;
        }
        RecruitUnit unit = null;
        for (RecruitUnit u : faction.getRoster()) {
            if (!u.getId().equals(unitId)) continue;
            unit = u;
            break;
        }
        if (unit == null) {
            return false;
        }
        RecruitMaterializer.reenlist(level, faction, unit, recruit);
        active.spawned().put(recruit.getUUID(), unitId);
        ENTITY_TO_FACTION.put(recruit.getUUID(), faction.getId());
        return true;
    }

    public static boolean standDown(ServerLevel level, AbstractRecruitEntity recruit) {
        RecruitUnit unit;
        UUID entityId = recruit.getUUID();
        UUID factionId = ENTITY_TO_FACTION.get(entityId);
        if (factionId == null) {
            return false;
        }
        Active active = ACTIVE.get(factionId);
        FactionData faction = LivingVillagesSavedData.get(level).getFaction(factionId);
        RecruitUnit recruitUnit = unit = faction == null ? null : MaterializationManager.unitOf(faction, entityId);
        if (unit != null) {
            RecruitMaterializer.standDown(level, unit, recruit);
        } else {
            Mounts.discard(level, recruit);
            recruit.discard();
        }
        if (active != null) {
            active.spawned().remove(entityId);
        }
        ENTITY_TO_FACTION.remove(entityId);
        return true;
    }

    private static void forgetSoldierBody(FactionData faction, UUID entityId) {
        for (RecruitUnit u : faction.getRoster()) {
            if (!entityId.equals(u.getBodyId())) continue;
            u.clearBody();
            return;
        }
    }

    @Nullable
    public static UUID factionOf(UUID entityId) {
        return ENTITY_TO_FACTION.get(entityId);
    }

    @Nullable
    public static RecruitUnit unitOf(FactionData faction, UUID entityId) {
        UUID unitId = MaterializationManager.unitIdForEntity(faction.getId(), entityId);
        if (unitId == null) {
            return null;
        }
        for (RecruitUnit u : faction.getRoster()) {
            if (!u.getId().equals(unitId)) continue;
            return u;
        }
        return null;
    }

    @Nullable
    public static UUID transferEntity(UUID entityId, UUID fromFactionId, UUID toFactionId) {
        Active from = ACTIVE.get(fromFactionId);
        Active to = ACTIVE.get(toFactionId);
        if (from == null || to == null) {
            return null;
        }
        UUID unitId = from.spawned().remove(entityId);
        if (unitId == null) {
            return null;
        }
        to.spawned().put(entityId, unitId);
        ENTITY_TO_FACTION.put(entityId, toFactionId);
        return unitId;
    }

    public static void clearGarrison(FactionData faction) {
        Active active = ACTIVE.get(faction.getId());
        if (active != null) {
            for (UUID entityId : new ArrayList<UUID>(active.spawned().keySet())) {
                ENTITY_TO_FACTION.remove(entityId);
                Entity entity = active.level().getEntity(entityId);
                if (entity instanceof AbstractRecruitEntity) {
                    AbstractRecruitEntity r = (AbstractRecruitEntity)entity;
                    Mounts.discard(active.level(), r);
                }
                if (entity == null) continue;
                entity.discard();
            }
            active.spawned().clear();
        }
        faction.getRoster().clear();
    }

    public static void materialize(ServerLevel level, FactionData faction) {
        if (ACTIVE.containsKey(faction.getId())) {
            return;
        }
        if (faction.isPlayerFaction()) {
            return;
        }
        RecruitsFactionBridge.ensureFaction(level, faction);
        faction.setHouseLimit(-1);
        StructurePlacer.syncStructures(level, faction);
        if (DeferredWork.settle(level, faction)) {
            StructurePlacer.syncStructures(level, faction);
        }
        TownHallLectern.ensureBook(level, faction);
        ACTIVE.put(faction.getId(), new Active(level, new LinkedHashMap<UUID, UUID>(), new ArrayList<UUID>(), new HashMap<UUID, UUID>()));
        MaterializationManager.populate(level, faction);
    }

    private static void populate(ServerLevel level, FactionData faction) {
        Active active = ACTIVE.get(faction.getId());
        if (active == null || active.populated) {
            return;
        }
        if (!MaterializationManager.hallCanHoldPeople(level, faction)) {
            if (!active.deferred) {
                active.deferred = true;
                RecruitsVillages.LOGGER.debug("Village '{}' is built but its ground cannot account for entities yet \u2014 waiting to people it", (Object)faction.getName());
            }
            return;
        }
        if (active.deferred) {
            RecruitsVillages.LOGGER.info("Village '{}': ground readable, peopling it now", (Object)faction.getName());
        }
        Beds.clearStaleOccupancy(level, faction);
        Population.trimToCapacity(faction);
        Parties.assign(faction, WarManager.isAtWar(faction.getId()));
        int recruitsLive = Population.recruitsLive(faction);
        int guardCount = Math.min((Integer)RecruitsVillagesConfig.LEADER_RETINUE.get(), Math.max(0, recruitsLive - 1));
        List<Vec3> townHall = ResidencePlanner.townHallSlots(level, faction, 1 + guardCount);
        ArrayDeque<Vec3> houseQueue = new ArrayDeque<Vec3>(ResidencePlanner.houseSlots(level, faction));
        Map<UUID, UUID> spawned = active.spawned();
        spawned.putAll(MaterializationManager.adoptExistingGarrison(level, faction));
        RecruitMaterializer.spawn(level, faction, recruitsLive, townHall, houseQueue, spawned);
        for (UUID entityId : spawned.keySet()) {
            ENTITY_TO_FACTION.put(entityId, faction.getId());
        }
        Census census = MaterializationManager.census(level, faction);
        MaterializationManager.syncWorkers(level, faction, census, false);
        MaterializationManager.syncCivilianBodies(level, faction, census, false);
        MaterializationManager.adopt(faction, active, census);
        active.populated = true;
        FoodProduction.deliverPending(level, faction);
        FoodVisuals.clearStrayLivestock(level, faction);
        FoodVisuals.stockPaddocks(level, faction);
        Smith.restore(level, faction);
        Shields.refresh(level, faction);
        ArmourTrim.refresh(level, faction);
        MaterializationManager.reconcileGarrison(level, faction);
    }

    public static void liveSync(FactionData faction) {
        Active active = ACTIVE.get(faction.getId());
        if (active == null) {
            return;
        }
        ServerLevel level = active.level();
        MaterializationManager.trimSurplusVillagers(level, faction);
        if (!active.populated) {
            MaterializationManager.populate(level, faction);
            return;
        }
        if (WarManager.isAtWar(faction.getId())) {
            return;
        }
        StructurePlacer.syncStructures(level, faction, true);
        if (DeferredWork.settle(level, faction)) {
            StructurePlacer.syncStructures(level, faction, true);
        }
        Census census = MaterializationManager.census(level, faction);
        MaterializationManager.syncWorkers(level, faction, census, true);
        MaterializationManager.syncRecruits(level, faction, active, census);
        MaterializationManager.syncCivilianBodies(level, faction, census, true);
        MaterializationManager.adopt(faction, active, census);
        RecruitMaterializer.syncToModel(level, faction, active.spawned());
        Shields.refresh(level, faction);
        ArmourTrim.refresh(level, faction);
        MaterializationManager.rearmGunners(level, faction, active);
        Smith.claimDisplay(level, faction);
        // Retry food that did not fit into recruit inventories during earlier syncs.
        FoodProduction.deliverPending(level, faction);
    }

    private static void rearmGunners(ServerLevel level, FactionData faction, Active active) {
        for (Map.Entry<UUID, UUID> e : active.spawned().entrySet()) {
            RecruitUnit unit;
            AbstractRecruitEntity r;
            Entity entity = level.getEntity(e.getKey());
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive() || (unit = MaterializationManager.unitOf(faction, e.getKey())) == null) continue;
            MusketCompat.ensureArmed(r, unit.getType());
        }
    }

    private static void syncWorkers(ServerLevel level, FactionData faction, Census census, boolean live) {
        HashSet<UUID> staffed = new HashSet<UUID>();
        for (StructureSlot slot : faction.getStructures()) {
            Villager hired;
            ResourceKey<VillagerProfession> profession;
            if (!slot.isBuilt() || !slot.isWorkerAssigned() || !Jobs.isJobBuilding(slot.getType()) || (profession = WorkerMaterializer.professionFor(slot.getType())) == null) continue;
            staffed.add(slot.getId());
            List<Mob> atPost = census.workers().computeIfAbsent(slot.getId(), k -> new ArrayList<>());
            Villager holder = MaterializationManager.resolveHolder(level, slot, atPost);
            if (holder != null) {
                for (Mob other : new ArrayList<Mob>(atPost)) {
                    if (other == holder) continue;
                    atPost.remove(other);
                    other.discard();
                    RecruitsVillages.LOGGER.debug("Faction '{}': removed a duplicate {} worker", (Object)faction.getName(), (Object)slot.getType());
                }
                MaterializationManager.promoteIfNeeded(level, faction, slot, holder, profession, live, atPost);
                continue;
            }
            if (slot.getWorkerEntityId() != null && !MaterializationManager.doorstepLoaded(level, faction, slot)) continue;
            if (slot.getWorkerEntityId() != null) {
                RecruitsVillages.LOGGER.debug("Faction '{}': the {} post lost its holder", (Object)faction.getName(), (Object)slot.getType());
                slot.setWorkerEntityId(null);
            }
            if (!MaterializationManager.doorstepLoaded(level, faction, slot) || (hired = MaterializationManager.hire(level, faction, slot, profession, census, live)) == null) continue;
            atPost.add(hired);
        }
        census.workers().entrySet().removeIf(e -> {
            if (staffed.contains(e.getKey())) {
                return false;
            }
            for (Mob stray : (List<Mob>)e.getValue()) {
                stray.discard();
            }
            return true;
        });
    }

    @Nullable
    private static Villager resolveHolder(ServerLevel level, StructureSlot slot, List<Mob> atPost) {
        UUID recorded = slot.getWorkerEntityId();
        if (recorded != null) {
            for (Mob mob : atPost) {
                if (mob.getUUID().equals(recorded) && mob.isAlive() && mob instanceof Villager villager) {
                    return villager;
                }
            }
            Entity entity = level.getEntity(recorded);
            if (entity instanceof Villager villager && villager.isAlive()) {
                return villager;
            }
            return null;
        }
        for (Mob mob : atPost) {
            if (mob.isAlive() && mob instanceof Villager villager) {
                slot.setWorkerEntityId(villager.getUUID());
                return villager;
            }
        }
        return null;
    }

    private static boolean doorstepLoaded(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos pos = StructurePlacer.positionOf(faction, slot);
        if (pos == null) {
            pos = faction.getCenterPos();
        }
        return Chunks.entitiesLoaded(level, pos);
    }

    private static boolean chunkLoaded(ServerLevel level, Vec3 pos) {
        return Chunks.entitiesLoaded(level, pos);
    }

    @Nullable
    private static Villager hire(ServerLevel level, FactionData faction, StructureSlot slot, ResourceKey<VillagerProfession> profession, Census census, boolean live) {
        Mob spare;
        Villager hired = null;
        if (live && (spare = MaterializationManager.takeJobless(census)) instanceof Villager) {
            Villager v = (Villager)spare;
            faction.forgetCivilianBody(v.getUUID());
            hired = WorkerMaterializer.employ(level, faction, slot, v);
        }
        if (hired == null) {
            hired = WorkerMaterializer.spawn(level, faction, slot);
        }
        if (hired == null) {
            return null;
        }
        slot.setWorkerEntityId(hired.getUUID());
        if (live) {
            LiveEffects.workerHired(level, hired.position(), profession == VillagerProfession.FARMER);
            RecruitsVillages.LOGGER.info("Faction '{}': a villager took the {} job (level {})", new Object[]{faction.getName(), slot.getType(), Jobs.levelOf(slot)});
        }
        MaterializationManager.warnOnRepeatHire(level, faction, slot, census);
        return hired;
    }

    private static void warnOnRepeatHire(ServerLevel level, FactionData faction, StructureSlot slot, Census census) {
        long now = level.getGameTime();
        Long last = LAST_HIRE.put(slot.getId(), now);
        if (last == null || now - last > 200L) {
            return;
        }
        RecruitsVillages.LOGGER.warn("Faction '{}': the {} post was filled again after {} ticks \u2014 this should not happen. (holder={}, seen at post={}, doorstep chunk loaded={})", new Object[]{faction.getName(), slot.getType(), now - last, slot.getWorkerEntityId(), census.workers().getOrDefault(slot.getId(), List.of()).size(), MaterializationManager.doorstepLoaded(level, faction, slot)});
    }

    private static void promoteIfNeeded(ServerLevel level, FactionData faction, StructureSlot slot, Villager worker, ResourceKey<VillagerProfession> profession, boolean live, List<Mob> atPost) {
        int modelLevel = Jobs.levelOf(slot);
        if (WorkerMaterializer.shownLevel(worker) == modelLevel) {
            WorkerMaterializer.applyRank(level, worker, profession, slot);
            return;
        }
        Vec3 pos = worker.position();
        atPost.clear();
        worker.discard();
        slot.setWorkerEntityId(null);
        Villager promoted = WorkerMaterializer.spawn(level, faction, slot);
        if (promoted == null) {
            return;
        }
        atPost.add((Mob)promoted);
        slot.setWorkerEntityId(promoted.getUUID());
        if (live) {
            LiveEffects.workerLevelUp(level, pos);
        }
        RecruitsVillages.LOGGER.info("Faction '{}': {} worker is now level {}", new Object[]{faction.getName(), slot.getType(), modelLevel});
    }

    private static void syncRecruits(ServerLevel level, FactionData faction, Active active, Census census) {
        HashSet<UUID> tracked = new HashSet<UUID>(active.spawned().values());
        int cap = Population.recruitsLive(faction);
        if (tracked.size() >= cap) {
            return;
        }
        List<RecruitUnit> target = RecruitMaterializer.unitsToSpawn(faction, cap);
        int convertible = census.jobless().size() - Population.joblessLive(faction);
        int index = 0;
        int spawnedCount = 0;
        for (RecruitUnit unit : target) {
            AbstractRecruitEntity recruit;
            boolean converted;
            int slot = index++;
            if (tracked.contains(unit.getId()) || unit.getBodyId() != null) continue;
            Vec3 pos = null;
            if (convertible > 0 && (pos = MaterializationManager.consumeJobless(faction, census)) != null) {
                --convertible;
            }
            boolean bl = converted = pos != null;
            if (!converted) {
                Vec3 hs = ResidencePlanner.houseSlot(level, faction, slot);
                Vec3 vec3 = pos = hs != null ? hs : RecruitMaterializer.ringPos(level, faction.getCenterPos(), slot, target.size());
            }
            if (!MaterializationManager.chunkLoaded(level, pos) || (recruit = RecruitMaterializer.spawnUnitAt(level, faction, unit, pos)) == null) continue;
            active.spawned().put(recruit.getUUID(), unit.getId());
            ENTITY_TO_FACTION.put(recruit.getUUID(), faction.getId());
            ++spawnedCount;
            if (converted) {
                LiveEffects.civilianConverted(level, pos);
                continue;
            }
            LiveEffects.recruitSpawned(level, pos);
        }
        if (spawnedCount > 0) {
            RecruitsVillages.LOGGER.debug("Live-spawned {} new recruit(s) for faction '{}'", (Object)spawnedCount, (Object)faction.getName());
        }
    }

    @Nullable
    private static Mob takeJobless(Census census) {
        List<Mob> jobless = census.jobless();
        for (int i = 0; i < jobless.size(); ++i) {
            if (!jobless.get(i).isAlive()) continue;
            return jobless.remove(i);
        }
        return null;
    }

    @Nullable
    private static Vec3 consumeJobless(FactionData faction, Census census) {
        List<Mob> jobless = census.jobless();
        if (jobless.isEmpty()) {
            return null;
        }
        Mob villager = jobless.remove(0);
        Vec3 pos = villager.position();
        faction.forgetCivilianBody(villager.getUUID());
        VILLAGER_TO_FACTION.remove(villager.getUUID());
        villager.discard();
        return pos;
    }

    private static void trimSurplusVillagers(ServerLevel level, FactionData faction) {
        int surplus;
        Active active = ACTIVE.get(faction.getId());
        if (active == null) {
            return;
        }
        Census census = MaterializationManager.census(level, faction);
        int target = Population.joblessLive(faction);
        List<Mob> jobless = census.jobless();
        if (MaterializationManager.villageReadable(level, faction)) {
            MaterializationManager.adoptStrays(level, faction, jobless, target);
        }
        if ((surplus = jobless.size() - target) <= 0) {
            return;
        }
        for (int i = 0; i < surplus; ++i) {
            Mob extra = jobless.remove(jobless.size() - 1);
            VILLAGER_TO_FACTION.remove(extra.getUUID());
            active.villagers().remove(extra.getUUID());
            faction.forgetCivilianBody(extra.getUUID());
            extra.discard();
        }
        RecruitsVillages.LOGGER.info("Faction '{}': removed {} villager(s) the model does not have", (Object)faction.getName(), (Object)surplus);
    }

    private static void adoptStrays(ServerLevel level, FactionData faction, List<Mob> jobless, int target) {
        if (!((Boolean)RecruitsVillagesConfig.ADOPT_STRAY_VILLAGERS.get()).booleanValue()) {
            return;
        }
        UUID id = faction.getId();
        List<Mob> strays = level.getEntitiesOfClass(Mob.class, MaterializationManager.villageBox(faction), e -> e.isAlive() && !e.isBaby() && e.getType() == CivilianMaterializer.civilianType() && !e.getPersistentData().getIntArray(VILLAGER_FACTION_TAG).isPresent() && e.getCustomName() == null);
        if (strays.isEmpty()) {
            return;
        }
        int room = Math.max(0, target - jobless.size());
        int taken = 0;
        int removed = 0;
        for (Mob stray : strays) {
            if (taken < room) {
                MaterializationManager.tagVillager((Entity)stray, id);
                stray.setPersistenceRequired();
                faction.recordCivilianBody(stray.getUUID(), stray.blockPosition());
                jobless.add(stray);
                ++taken;
                continue;
            }
            stray.discard();
            ++removed;
        }
        RecruitsVillages.LOGGER.info("Faction '{}': {} villager(s) found on its ground with no owner - {} taken in, {} removed", new Object[]{faction.getName(), strays.size(), taken, removed});
    }

    private static void syncCivilianBodies(ServerLevel level, FactionData faction, Census census, boolean live) {
        Map<UUID, BlockPos> record = faction.getCivilianBodies();
        ArrayList<Mob> here = new ArrayList<Mob>();
        int unseen = 0;
        for (UUID bodyId : new ArrayList<UUID>(record.keySet())) {
            Mob m;
            BlockPos at = record.get(bodyId);
            Entity entity = level.getEntity(bodyId);
            if (entity instanceof Mob && (m = (Mob)entity).isAlive() && MaterializationManager.isTaggedVillagerOf((Entity)m, faction.getId())) {
                here.add(m);
                record.put(bodyId, m.blockPosition());
                continue;
            }
            if (at != null && !Chunks.entitiesLoaded(level, at)) {
                ++unseen;
                continue;
            }
            record.remove(bodyId);
        }
        for (Mob m : census.jobless()) {
            if (record.containsKey(m.getUUID())) continue;
            record.put(m.getUUID(), m.blockPosition());
            here.add(m);
        }
        int want = Population.joblessLive(faction);
        int have = here.size() + unseen;
        int removed = 0;
        while (have > want && !here.isEmpty()) {
            Mob extra = (Mob)here.remove(here.size() - 1);
            record.remove(extra.getUUID());
            VILLAGER_TO_FACTION.remove(extra.getUUID());
            extra.discard();
            --have;
            ++removed;
        }
        if (removed > 0) {
            RecruitsVillages.LOGGER.info("Faction '{}': removed {} villager(s) the model does not have", (Object)faction.getName(), (Object)removed);
        }
        while (have < want) {
            Mob civilian;
            Vec3 pos;
            Vec3 hs = ResidencePlanner.houseSlot(level, faction, here.size());
            Vec3 vec3 = pos = hs != null ? hs : RecruitMaterializer.ringPos(level, faction.getCenterPos(), here.size(), Math.max(1, want));
            if (!MaterializationManager.chunkLoaded(level, pos) || (civilian = CivilianMaterializer.spawnAt(level, pos)) == null) break;
            MaterializationManager.tagVillager((Entity)civilian, faction.getId());
            record.put(civilian.getUUID(), civilian.blockPosition());
            here.add(civilian);
            if (live) {
                LiveEffects.civilianSpawned(level, pos);
            }
            ++have;
        }
        census.jobless().clear();
        census.jobless().addAll(here);
    }

    public static Cleaned cleanup(ServerLevel level, FactionData faction) {
        int civiliansRemoved = 0;
        AABB box = MaterializationManager.villageBox(faction);
        for (int cx = (int)Math.floor(box.minX) >> 4; cx <= (int)Math.floor(box.maxX) >> 4; ++cx) {
            for (int cz = (int)Math.floor(box.minZ) >> 4; cz <= (int)Math.floor(box.maxZ) >> 4; ++cz) {
                level.getChunk(cx, cz);
            }
        }
        boolean loaded = MaterializationManager.villageReadable(level, faction);
        int soldiers = 0;
        Active active = ACTIVE.get(faction.getId());
        Set trackedSoldiers = active == null ? Set.of() : active.spawned().keySet();
        HashSet<UUID> rosterBodies = new HashSet<UUID>();
        for (RecruitUnit recruitUnit : faction.getRoster()) {
            if (recruitUnit.getBodyId() == null) continue;
            rosterBodies.add(recruitUnit.getBodyId());
        }
        String team = faction.getStringID();
        for (AbstractRecruitEntity r : level.getEntitiesOfClass(AbstractRecruitEntity.class, box, e -> !e.getIsOwned() && (e.getTeam() == null || team != null && team.equals(e.getTeam().getName())))) {
            UUID id = r.getUUID();
            if (trackedSoldiers.contains(id) || rosterBodies.contains(id) || ENTITY_TO_FACTION.containsKey(id) || MaterializationManager.adoptStray(level, faction, r)) continue;
            MaterializationManager.forgetSoldierBody(faction, id);
            Mounts.discard(level, r);
            r.discard();
            ++soldiers;
        }
        boolean bl = false;
        Map<UUID, BlockPos> record = faction.getCivilianBodies();
        int keep = Population.joblessLive(faction);
        ArrayList<Mob> ours = new ArrayList<Mob>();
        ArrayList<Mob> unowned = new ArrayList<Mob>();
        UUID id = faction.getId();
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, e -> e.isAlive() && !e.isBaby() && e.getType() == CivilianMaterializer.civilianType() && e.getCustomName() == null)) {
            if (MaterializationManager.isTaggedVillagerOf((Entity)m, id)) {
                if (MaterializationManager.workerSlotOf((Entity)m) != null) continue;
                ours.add(m);
                continue;
            }
            if (m.getPersistentData().getIntArray(VILLAGER_FACTION_TAG).isPresent()) continue;
            unowned.add(m);
        }
        for (Mob stray : unowned) {
            stray.discard();
            ++civiliansRemoved;
        }
        if (loaded) {
            while (ours.size() > keep) {
                Mob extra = (Mob)ours.remove(ours.size() - 1);
                record.remove(extra.getUUID());
                VILLAGER_TO_FACTION.remove(extra.getUUID());
                if (active != null) {
                    active.villagers().remove(extra.getUUID());
                }
                extra.discard();
                ++civiliansRemoved;
            }
            record.keySet().retainAll(ours.stream().map(Entity::getUUID).collect(Collectors.toSet()));
        }
        for (Mob m : ours) {
            record.put(m.getUUID(), m.blockPosition());
        }
        int livestock = FoodVisuals.clearStrayLivestock(level, faction);
        LivingVillagesSavedData.get(level).setDirty();
        RecruitsVillages.LOGGER.info("Cleanup '{}': removed {} villager(s), {} soldier(s), {} animal(s){}", new Object[]{faction.getName(), (int)civiliansRemoved, soldiers, livestock, loaded ? "" : " (village only partly readable)"});
        return new Cleaned((int)civiliansRemoved, soldiers, livestock, loaded);
    }

    public static boolean isTrackedVillager(UUID entityId) {
        return VILLAGER_TO_FACTION.containsKey(entityId);
    }

    public static boolean isTrackedRecruit(UUID entityId) {
        return ENTITY_TO_FACTION.containsKey(entityId);
    }

    public static List<AbstractRecruitEntity> liveRecruits(ServerLevel level, FactionData faction) {
        return level.getEntitiesOfClass(AbstractRecruitEntity.class, MaterializationManager.villageBox(faction), r -> r.isAlive() && faction.getId().equals(ENTITY_TO_FACTION.get(r.getUUID())));
    }

    public static boolean isOnVillageGrounds(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return false;
        }
        ServerLevel server = (ServerLevel)level;
        for (FactionData faction : LivingVillagesSavedData.get(server).getFactions()) {
            if (faction.isPlayerFaction() || !MaterializationManager.villageBox(faction).contains((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5)) continue;
            return true;
        }
        return false;
    }

    public static void onWorkerDeath(UUID entityId) {
        UUID factionId = WORKER_TO_FACTION.remove(entityId);
        if (factionId == null) {
            return;
        }
        Active active = ACTIVE.get(factionId);
        if (active == null) {
            return;
        }
        UUID slotId = active.workers().remove(entityId);
        FactionData faction = LivingVillagesSavedData.get(active.level()).getFaction(factionId);
        if (faction == null) {
            return;
        }
        faction.addCivilians(-1);
        for (StructureSlot slot : faction.getStructures()) {
            if (!slot.getId().equals(slotId)) continue;
            slot.setWorkerAssigned(false);
            RecruitsVillages.LOGGER.info("Faction '{}': the {} worker died; the post is vacant", (Object)faction.getName(), (Object)slot.getType());
            break;
        }
        LivingVillagesSavedData.get(active.level()).setDirty();
    }

    public static void onVillagerDeath(UUID entityId) {
        UUID factionId = VILLAGER_TO_FACTION.remove(entityId);
        if (factionId == null) {
            return;
        }
        Active active = ACTIVE.get(factionId);
        if (active == null) {
            return;
        }
        active.villagers().remove(entityId);
        FactionData faction = LivingVillagesSavedData.get(active.level()).getFaction(factionId);
        if (faction != null) {
            faction.forgetCivilianBody(entityId);
            faction.addCivilians(-1);
            LivingVillagesSavedData.get(active.level()).setDirty();
        }
    }

    private static Map<UUID, UUID> adoptExistingGarrison(ServerLevel level, FactionData faction) {
        LinkedHashMap<UUID, UUID> adopted = new LinkedHashMap<UUID, UUID>();
        LinkedHashMap<UUID, RecruitUnit> roster = new LinkedHashMap<UUID, RecruitUnit>();
        for (RecruitUnit u : faction.getRoster()) {
            roster.put(u.getId(), u);
        }
        HashSet<UUID> claimedUnits = new HashSet<UUID>();
        int discarded = 0;
        int unseen = 0;
        for (RecruitUnit unit : faction.getRoster()) {
            AbstractRecruitEntity r;
            UUID bodyId = unit.getBodyId();
            if (bodyId == null) continue;
            if (ENTITY_TO_FACTION.containsKey(bodyId)) {
                claimedUnits.add(unit.getId());
                continue;
            }
            Entity entity = level.getEntity(bodyId);
            if (entity instanceof AbstractRecruitEntity && (r = (AbstractRecruitEntity)entity).isAlive()) {
                RecruitMaterializer.reenlist(level, faction, unit, r);
                adopted.put(bodyId, unit.getId());
                claimedUnits.add(unit.getId());
                continue;
            }
            if (unit.getBodyPos() != null && !Chunks.entitiesLoaded(level, unit.getBodyPos())) {
                claimedUnits.add(unit.getId());
                ++unseen;
                continue;
            }
            unit.clearBody();
        }
        for (AbstractRecruitEntity r : level.getEntitiesOfClass(AbstractRecruitEntity.class, MaterializationManager.villageBox(faction))) {
            UUID unitId = MaterializationManager.taggedUnitOf((Entity)r, faction.getId());
            if (unitId == null || ENTITY_TO_FACTION.containsKey(r.getUUID()) || adopted.containsKey(r.getUUID())) continue;
            RecruitUnit unit = (RecruitUnit)roster.get(unitId);
            if (!r.isAlive() || unit == null || !claimedUnits.add(unitId)) {
                if (unit != null && r.getUUID().equals(unit.getBodyId())) {
                    unit.clearBody();
                }
                Mounts.discard(level, r);
                r.discard();
                ++discarded;
                continue;
            }
            RecruitMaterializer.reenlist(level, faction, unit, r);
            adopted.put(r.getUUID(), unitId);
        }
        if (!adopted.isEmpty() || discarded > 0 || unseen > 0) {
            RecruitsVillages.LOGGER.info("Materialize '{}': adopted {} existing soldier(s), {} still out of view, discarded {} duplicate(s)", new Object[]{faction.getName(), adopted.size(), unseen, discarded});
        }
        return adopted;
    }

    public static void reconcileGarrison(ServerLevel level, FactionData faction) {
        Active active = ACTIVE.get(faction.getId());
        if (active == null || !active.populated) {
            return;
        }
        String team = faction.getStringID();
        if (team == null || team.isEmpty()) {
            return;
        }
        AABB box = MaterializationManager.villageBox(faction);
        Set<UUID> tracked = active.spawned().keySet();
        int removed = 0;
        for (AbstractRecruitEntity r : level.getEntitiesOfClass(AbstractRecruitEntity.class, box, e -> !e.getIsOwned() && (e.getTeam() == null || team.equals(e.getTeam().getName())))) {
            UUID id = r.getUUID();
            if (tracked.contains(id) || ENTITY_TO_FACTION.containsKey(id) || MaterializationManager.adoptStray(level, faction, r)) continue;
            MaterializationManager.forgetSoldierBody(faction, id);
            Mounts.discard(level, r);
            r.discard();
            ++removed;
        }
        if (removed > 0) {
            RecruitsVillages.LOGGER.info("Reconcile: removed {} untracked stray recruit(s) from '{}'", (Object)removed, (Object)faction.getName());
        }
    }

    private static boolean hallCanHoldPeople(ServerLevel level, FactionData faction) {
        BlockPos hall = ResidencePlanner.townHallPos(faction);
        return Chunks.entitiesLoaded(level, hall != null ? hall : faction.getCenterPos());
    }

    public static boolean villageReadable(ServerLevel level, FactionData faction) {
        return Chunks.entitiesLoaded(level, MaterializationManager.villageBox(faction));
    }

    public static void dematerialize(FactionData faction) {
        Active active = ACTIVE.remove(faction.getId());
        if (active == null) {
            return;
        }
        Patrol.forget(faction.getId());
        RecruitMaterializer.capture(active.level(), faction, active.spawned());
        CivilianMaterializer.capture(active.level(), faction, active.villagers());
        for (UUID entityId : active.spawned().keySet()) {
            ENTITY_TO_FACTION.remove(entityId);
        }
        for (UUID villagerId : active.villagers()) {
            VILLAGER_TO_FACTION.remove(villagerId);
        }
        for (UUID workerId : active.workers().keySet()) {
            WORKER_TO_FACTION.remove(workerId);
            Entity worker = active.level().getEntity(workerId);
            if (worker == null) continue;
            worker.discard();
        }
        LivingVillagesSavedData.get(active.level()).setDirty();
    }

    public static void onRecruitDeath(UUID entityId) {
        UUID factionId = ENTITY_TO_FACTION.remove(entityId);
        if (factionId == null) {
            return;
        }
        Active active = ACTIVE.get(factionId);
        if (active == null) {
            return;
        }
        UUID unitId = active.spawned().remove(entityId);
        if (unitId == null) {
            return;
        }
        FactionData faction = LivingVillagesSavedData.get(active.level()).getFaction(factionId);
        if (faction != null) {
            faction.getRoster().removeIf(u -> u.getId().equals(unitId));
            if (unitId.equals(faction.getLeaderRef())) {
                if (WarManager.isAtWar(factionId)) {
                    faction.setLeaderRef(null);
                } else {
                    MaterializationManager.promoteNewLeader(active, faction);
                }
            }
            LivingVillagesSavedData.get(active.level()).setDirty();
        }
    }

    private static void promoteNewLeader(Active active, FactionData faction) {
        AbstractRecruitEntity e;
        Entity entity;
        UUID newLeaderUnit = faction.getRoster().isEmpty() ? null : faction.getRoster().get(0).getId();
        faction.setLeaderRef(newLeaderUnit);
        if (newLeaderUnit == null) {
            return;
        }
        UUID entityId = MaterializationManager.entityIdForUnit(faction.getId(), newLeaderUnit);
        AbstractRecruitEntity r = entityId != null && (entity = active.level().getEntity(entityId)) instanceof AbstractRecruitEntity ? (e = (AbstractRecruitEntity)entity) : null;
        LeaderAI.commission(faction, newLeaderUnit, r);
        if (r != null) {
            LeaderAI.dressLeader(r, faction);
        }
    }

    public static void absorb(FactionData faction) {
        Active active = ACTIVE.remove(faction.getId());
        if (active == null) {
            return;
        }
        Patrol.forget(faction.getId());
        for (UUID entityId : active.spawned().keySet()) {
            ENTITY_TO_FACTION.remove(entityId);
            Entity entity = active.level().getEntity(entityId);
            if (entity instanceof AbstractRecruitEntity) {
                AbstractRecruitEntity r = (AbstractRecruitEntity)entity;
                Mounts.discard(active.level(), r);
            }
            if (entity == null) continue;
            entity.discard();
        }
        CivilianMaterializer.discard(active.level(), active.villagers());
        for (UUID villagerId : active.villagers()) {
            VILLAGER_TO_FACTION.remove(villagerId);
        }
        CivilianMaterializer.discard(active.level(), new ArrayList<UUID>(active.workers().keySet()));
        for (UUID workerId : active.workers().keySet()) {
            WORKER_TO_FACTION.remove(workerId);
        }
    }

    public static void dematerializeAll() {
        for (UUID factionId : new ArrayList<UUID>(ACTIVE.keySet())) {
            Active active = ACTIVE.get(factionId);
            if (active == null) continue;
            FactionData faction = LivingVillagesSavedData.get(active.level()).getFaction(factionId);
            if (faction != null) {
                MaterializationManager.dematerialize(faction);
                continue;
            }
            ACTIVE.remove(factionId);
        }
    }

    private MaterializationManager() {
    }

    private record Census(Map<UUID, List<Mob>> workers, List<Mob> jobless) {
    }

    private static final class Active {
        private final ServerLevel level;
        private final Map<UUID, UUID> spawned;
        private final List<UUID> villagers;
        private final Map<UUID, UUID> workers;
        private boolean populated;
        private boolean deferred;

        Active(ServerLevel level, Map<UUID, UUID> spawned, List<UUID> villagers, Map<UUID, UUID> workers) {
            this.level = level;
            this.spawned = spawned;
            this.villagers = villagers;
            this.workers = workers;
        }

        ServerLevel level() {
            return this.level;
        }

        Map<UUID, UUID> spawned() {
            return this.spawned;
        }

        List<UUID> villagers() {
            return this.villagers;
        }

        Map<UUID, UUID> workers() {
            return this.workers;
        }
    }

    public record Cleaned(int villagers, int soldiers, int livestock, boolean loaded) {
        public int total() {
            return this.villagers + this.soldiers + this.livestock;
        }
    }
}

