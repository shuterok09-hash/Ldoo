/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.FoodVisuals;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.MineWorks;
import com.diego.recruitsvillages.materialize.ResidencePlanner;
import com.diego.recruitsvillages.materialize.Smith;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.Workday;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;

public final class WorkerAI {
    private static final float SPEED = 0.5f;
    private static final Map<UUID, BlockPos> ISSUED = new HashMap<UUID, BlockPos>();
    private static final double TETHER_BUTCHER = 2.5;
    private static final double TETHER_FARM = 4.0;
    private static final double TETHER_SMITH = 1.0;
    private static final double TETHER_MINE = 2.0;
    private static final double TETHER_HOME = 3.0;

    public static void tick(MinecraftServer server) {
        if (MaterializationManager.activeCount() == 0) {
            ISSUED.clear();
            return;
        }
        LivingVillagesSavedData data = LivingVillagesSavedData.get(server);
        for (UUID factionId : MaterializationManager.activeFactionIds()) {
            ServerLevel level = MaterializationManager.levelOf(factionId);
            FactionData faction = data.getFaction(factionId);
            if (level == null || faction == null) continue;
            try {
                WorkerAI.tickFaction(level, faction);
            }
            catch (Exception e) {
                RecruitsVillages.LOGGER.error("WorkerAI failed for faction '{}'", (Object)faction.getName(), (Object)e);
            }
        }
    }

    private static void tickFaction(ServerLevel level, FactionData faction) {
        Entity entity;
        Map<UUID, UUID> workers = MaterializationManager.trackedWorkers(faction.getId());
        if (workers.isEmpty() && MaterializationManager.trackedVillagers(faction.getId()).isEmpty()) {
            return;
        }
        boolean threatened = Workday.underThreat(level, faction);
        boolean working = Workday.isWorking(level, faction);
        List<Vec3> houses = threatened ? ResidencePlanner.houseSlots(level, faction) : List.of();
        for (Map.Entry<UUID, UUID> e : workers.entrySet()) {
            StructureSlot slot;
            Mob worker;
            entity = level.m_8791_(e.getKey());
            if (!(entity instanceof Mob) || !(worker = (Mob)entity).m_6084_() || (slot = WorkerAI.slotOf(faction, e.getValue())) == null) continue;
            if (threatened) {
                WorkerAI.shelter(faction, houses, worker);
                continue;
            }
            if (!working) {
                WorkerAI.release(worker);
                continue;
            }
            WorkerAI.post(level, faction, slot, worker);
        }
        if (threatened) {
            for (UUID id : MaterializationManager.trackedVillagers(faction.getId())) {
                Mob villager;
                entity = level.m_8791_(id);
                if (!(entity instanceof Mob) || !(villager = (Mob)entity).m_6084_()) continue;
                WorkerAI.shelter(faction, houses, villager);
            }
        }
    }

    private static void post(ServerLevel level, FactionData faction, StructureSlot slot, Mob worker) {
        String type = slot.getType();
        if ("butcher".equals(type)) {
            BlockPos smoker = FoodVisuals.smokerOf(level, faction, slot);
            if (smoker != null) {
                WorkerAI.leash(worker, smoker, 2.5);
            }
        } else if ("farm".equals(type)) {
            BlockPos field = StructurePlacer.positionOf(faction, slot);
            if (field != null) {
                WorkerAI.leash(worker, field, 4.0);
            }
        } else if (Jobs.isSmith(type)) {
            BlockPos station = Smith.stationFor(level, faction, slot);
            if (station == null) {
                station = StructurePlacer.positionOf(faction, slot);
            }
            if (station != null) {
                WorkerAI.leash(worker, station, 1.0);
            }
        } else if ("mine".equals(type)) {
            BlockPos cutter = MineWorks.stonecutterOf(level, faction, slot);
            if (cutter == null) {
                cutter = StructurePlacer.positionOf(faction, slot);
            }
            if (cutter != null) {
                WorkerAI.leash(worker, cutter, 2.0);
            }
        }
    }

    private static void shelter(FactionData faction, List<Vec3> houses, Mob villager) {
        if (houses.isEmpty()) {
            WorkerAI.leash(villager, faction.getCenterPos(), 3.0);
            return;
        }
        Vec3 home = houses.get(Math.floorMod(villager.m_20148_().hashCode(), houses.size()));
        WorkerAI.leash(villager, BlockPos.m_274446_((Position)home), 3.0);
    }

    private static void leash(Mob villager, BlockPos post, double tether) {
        double dz;
        double dx = villager.m_20185_() - ((double)post.m_123341_() + 0.5);
        if (dx * dx + (dz = villager.m_20189_() - ((double)post.m_123343_() + 0.5)) * dz <= tether * tether) {
            WorkerAI.release(villager);
            return;
        }
        Brain brain = villager.m_6274_();
        Optional current = brain.m_21952_(MemoryModuleType.f_26370_);
        if (current.isPresent() && post.equals((Object)((WalkTarget)current.get()).m_26420_().m_6675_())) {
            ISSUED.put(villager.m_20148_(), post);
            return;
        }
        brain.m_21879_(MemoryModuleType.f_26370_, (Object)new WalkTarget(post, 0.5f, 0));
        ISSUED.put(villager.m_20148_(), post);
    }

    private static void release(Mob villager) {
        BlockPos ours = ISSUED.remove(villager.m_20148_());
        if (ours == null) {
            return;
        }
        Brain brain = villager.m_6274_();
        Optional current = brain.m_21952_(MemoryModuleType.f_26370_);
        if (current.isPresent() && ours.equals((Object)((WalkTarget)current.get()).m_26420_().m_6675_())) {
            brain.m_21936_(MemoryModuleType.f_26370_);
        }
    }

    @Nullable
    private static StructureSlot slotOf(FactionData faction, UUID slotId) {
        for (StructureSlot s : faction.getStructures()) {
            if (!s.getId().equals(slotId)) continue;
            return s;
        }
        return null;
    }

    private WorkerAI() {
    }
}

