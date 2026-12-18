/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.Smith;
import com.diego.recruitsvillages.sim.DeferredWork;
import com.diego.recruitsvillages.sim.Economy;
import com.diego.recruitsvillages.sim.FoodJobs;
import com.diego.recruitsvillages.sim.FoodProduction;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.Leveling;
import com.diego.recruitsvillages.sim.MineProduction;
import com.diego.recruitsvillages.sim.Parties;
import com.diego.recruitsvillages.sim.Population;
import com.diego.recruitsvillages.sim.Stores;
import com.diego.recruitsvillages.sim.Taxes;
import com.diego.recruitsvillages.war.WarManager;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;

public final class OfflineSimulation {
    private static final String UPGRADE_HOUSE = " upgrade_house";
    public static final String HOUSE_UPGRADE_COST_KEY = "house_upgrade";

    public static void advance(ServerLevel level, FactionData f) {
        OfflineSimulation.advance(level, f, false);
    }

    public static void advance(ServerLevel level, FactionData f, boolean fastForward) {
        f.advanceSimStep();
        OfflineSimulation.accrueResources(f);
        OfflineSimulation.staffFoodBuildings(f);
        OfflineSimulation.growPopulation(f);
        OfflineSimulation.expandVillage(f);
        boolean buildingCompleted = OfflineSimulation.progressStructures(f);
        if (buildingCompleted) {
            RecruitsFactionBridge.growClaimForDevelopment(level, f, f.getConstructedBuildings());
        }
        OfflineSimulation.levelUpRecruits(f);
        Parties.assign(f, WarManager.isAtWar(f.getId()));
        if (fastForward || !MaterializationManager.isMaterialized(f.getId())) {
            Smith.advance(level, f, (Integer)RecruitsVillagesConfig.SIM_INTERVAL_TICKS.get(), false, fastForward);
        }
        FoodProduction.step(level, f, fastForward);
        MineProduction.step(level, f, fastForward);
        Taxes.step(level, f);
        DeferredWork.accrue(f);
    }

    private static void staffFoodBuildings(FactionData f) {
        for (StructureSlot slot : f.getStructures()) {
            if (!slot.isBuilt() || slot.isWorkerAssigned() || !Jobs.isJobBuilding(slot.getType())) continue;
            if (Population.jobless(f) <= 0) {
                return;
            }
            slot.setWorkerAssigned(true);
        }
    }

    private static void expandVillage(FactionData f) {
        if (!((Boolean)RecruitsVillagesConfig.EXPANSION_ENABLED.get()).booleanValue()) {
            return;
        }
        boolean busy = f.getStructures().stream().anyMatch(s -> !s.isBuilt() || s.isUpgrading());
        if (busy) {
            return;
        }
        String next = OfflineSimulation.nextBuilding(f);
        if (next == null) {
            return;
        }
        if (UPGRADE_HOUSE.equals(next)) {
            StructureSlot house = OfflineSimulation.firstUpgradableHouse(f);
            if (house != null) {
                house.scheduleUpgrade();
            }
            return;
        }
        if (f.getStructures().size() >= (Integer)RecruitsVillagesConfig.MAX_STRUCTURES.get()) {
            return;
        }
        f.getStructures().add(StructureSlot.unbuilt(next));
    }

    @Nullable
    private static String nextBuilding(FactionData f) {
        boolean terrainFull;
        boolean hasFarm = OfflineSimulation.hasBuilding(f, "farm");
        boolean hasButcher = OfflineSimulation.hasBuilding(f, "butcher");
        if (!hasFarm && !hasButcher) {
            return OfflineSimulation.firstFoodBuilding(f);
        }
        if (!(hasFarm && hasButcher || FoodJobs.dailyFoodCount(f) >= f.getRecruitCount())) {
            return hasFarm ? "butcher" : "farm";
        }
        if (hasFarm && hasButcher && !OfflineSimulation.hasBuilding(f, "armoursmith") && OfflineSimulation.hasMasterButcher(f)) {
            return "armoursmith";
        }
        if (OfflineSimulation.hasBuilt(f, "armoursmith") && !OfflineSimulation.hasBuilding(f, "mine")) {
            return "mine";
        }
        if (OfflineSimulation.hasBuilt(f, "mine") && !OfflineSimulation.hasBuilding(f, "weaponsmith")) {
            return "weaponsmith";
        }
        if (!Population.isFull(f)) {
            return null;
        }
        int houses = Population.houses(f);
        int cap = (Integer)RecruitsVillagesConfig.HOUSE_CAP.get();
        boolean bl = terrainFull = f.getHouseLimit() >= 0 && houses >= f.getHouseLimit();
        if (houses < cap && !terrainFull) {
            return "house";
        }
        if (OfflineSimulation.firstUpgradableHouse(f) != null) {
            return UPGRADE_HOUSE;
        }
        if (houses < (Integer)RecruitsVillagesConfig.HOUSE_CAP_UPGRADED.get() && !terrainFull) {
            return "house";
        }
        return null;
    }

    @Nullable
    private static StructureSlot firstUpgradableHouse(FactionData f) {
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.getType().equals("house") || s.getTier() != 0 || s.isUpgrading()) continue;
            return s;
        }
        return null;
    }

    private static String firstFoodBuilding(FactionData f) {
        return new Random(f.getId().getMostSignificantBits()).nextBoolean() ? "farm" : "butcher";
    }

    private static boolean hasMasterButcher(FactionData f) {
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !"butcher".equals(s.getType()) || FoodJobs.levelFor(s.getWorkerXp()) < 5) continue;
            return true;
        }
        return false;
    }

    private static boolean hasBuilding(FactionData f, String type) {
        for (StructureSlot s : f.getStructures()) {
            if (!s.getType().equals(type)) continue;
            return true;
        }
        return false;
    }

    private static boolean hasBuilt(FactionData f, String type) {
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.getType().equals(type)) continue;
            return true;
        }
        return false;
    }

    private static void accrueResources(FactionData f) {
        Stores.credit(f, (Integer)RecruitsVillagesConfig.EMERALDS_PER_STEP.get());
        f.setFood(f.getFood() + (Integer)RecruitsVillagesConfig.FOOD_PER_STEP.get());
    }

    private static void growPopulation(FactionData f) {
        int interval = (Integer)RecruitsVillagesConfig.VILLAGER_INTERVAL_STEPS.get();
        int progress = f.getPopulationStepProgress() + 1;
        if (progress < interval) {
            f.setPopulationStepProgress(progress);
            return;
        }
        f.setPopulationStepProgress(0);
        for (int i = 0; i < (Integer)RecruitsVillagesConfig.VILLAGERS_PER_INTERVAL.get() && OfflineSimulation.hasRoomForCivilian(f); ++i) {
            f.addCivilians(1);
        }
        OfflineSimulation.staffFoodBuildings(f);
        List<String> bag = Economy.recruitBag();
        if (bag.isEmpty()) {
            return;
        }
        int max = Population.recruitCap(f);
        for (int converted = 0; converted < (Integer)RecruitsVillagesConfig.CONVERSIONS_PER_INTERVAL.get() && f.getRecruitCount() < max && Population.jobless(f) > 0; ++converted) {
            String type = bag.get(f.getRoster().size() % bag.size());
            int cost = Economy.recruitCost(type);
            if (f.getEmeralds() < cost) break;
            f.setEmeralds(f.getEmeralds() - cost);
            f.addCivilians(-1);
            f.getRoster().add(RecruitUnit.create(type, 1, 0, 1));
        }
    }

    private static boolean hasRoomForCivilian(FactionData f) {
        return !Population.isFull(f) && f.getCivilianCount() < Population.civilianCap(f);
    }

    private static boolean progressStructures(FactionData f) {
        StructureSlot slot = OfflineSimulation.firstUnbuilt(f);
        if (slot == null) {
            return OfflineSimulation.progressUpgrade(f);
        }
        if (!slot.isConstructionPaid()) {
            boolean freeLand = f.getConstructedBuildings() < (Integer)RecruitsVillagesConfig.FIRST_FREE_BUILDINGS.get();
            int landCost = freeLand ? 0 : (Integer)RecruitsVillagesConfig.LAND_COST_ESTIMATE.get();
            int cost = Economy.structureCost(slot.getType()) + landCost;
            if (f.getEmeralds() < cost) {
                return false;
            }
            f.setEmeralds(f.getEmeralds() - cost);
            slot.setConstructionPaid(true);
            slot.setLandCost(landCost);
            f.addConstructedBuilding();
        }
        int threshold = (Integer)RecruitsVillagesConfig.STRUCTURE_THRESHOLD.get();
        slot.addBuildProgress((Integer)RecruitsVillagesConfig.STRUCTURE_PROGRESS_PER_STEP.get());
        if (slot.getBuildProgress() >= threshold) {
            slot.setBuildProgress(threshold);
            slot.setBuilt(true);
            return true;
        }
        return false;
    }

    private static boolean progressUpgrade(FactionData f) {
        StructureSlot house = null;
        for (StructureSlot s : f.getStructures()) {
            if (!s.isUpgrading()) continue;
            house = s;
            break;
        }
        if (house == null) {
            return false;
        }
        if (!house.isUpgradePaid()) {
            int cost = Economy.structureCost(HOUSE_UPGRADE_COST_KEY);
            if (f.getEmeralds() < cost) {
                return false;
            }
            f.setEmeralds(f.getEmeralds() - cost);
            house.setUpgradePaid(true);
        }
        int threshold = (Integer)RecruitsVillagesConfig.STRUCTURE_THRESHOLD.get();
        house.setUpgradeProgress(house.getUpgradeProgress() + (Integer)RecruitsVillagesConfig.STRUCTURE_PROGRESS_PER_STEP.get());
        if (house.getUpgradeProgress() >= threshold) {
            house.completeUpgrade();
            return true;
        }
        return false;
    }

    private static void levelUpRecruits(FactionData f) {
        Leveling.awardAll(f, (Integer)RecruitsVillagesConfig.XP_PER_STEP.get());
    }

    @Nullable
    private static StructureSlot firstUnbuilt(FactionData f) {
        for (StructureSlot s : f.getStructures()) {
            if (s.isBuilt()) continue;
            return s;
        }
        return null;
    }

    @Nullable
    private static RecruitUnit lowestLevelBelow(FactionData f, int maxLevel) {
        RecruitUnit best = null;
        for (RecruitUnit u : f.getRoster()) {
            if (u.getLevel() >= maxLevel || best != null && u.getLevel() >= best.getLevel()) continue;
            best = u;
        }
        return best;
    }

    public static int maxLevel() {
        return (Integer)RecruitsVillagesConfig.MAX_RECRUIT_LEVEL.get();
    }

    private OfflineSimulation() {
    }
}

