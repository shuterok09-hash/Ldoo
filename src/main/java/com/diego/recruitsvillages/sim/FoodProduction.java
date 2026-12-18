/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;


import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.FoodVisuals;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.sim.FoodJobs;
import com.diego.recruitsvillages.sim.Stores;
import com.diego.recruitsvillages.sim.Workday;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class FoodProduction {
    public static void step(ServerLevel level, FactionData faction) {
        FoodProduction.step(level, faction, false);
    }

    public static void step(ServerLevel level, FactionData faction, boolean fastForward) {
        if (!Workday.isWorking(level, faction, fastForward)) {
            return;
        }
        int interval = Stores.scaledInterval(faction, (Integer)RecruitsVillagesConfig.FOOD_INTERVAL_STEPS.get());
        int progress = faction.getFoodStepProgress() + 1;
        if (progress < interval) {
            faction.setFoodStepProgress(progress);
            if (progress == interval / 3 || progress == 2 * interval / 3) {
                FoodVisuals.tendFarms(level, faction);
            }
            return;
        }
        faction.setFoodStepProgress(0);
        FoodProduction.harvest(level, faction);
    }

    private static void harvest(ServerLevel level, FactionData faction) {
        boolean visible = MaterializationManager.isMaterialized(faction.getId());
        for (StructureSlot slot : faction.getStructures()) {
            String id;
            int stored;
            FoodJobs.Output material;
            if (!slot.isBuilt() || !slot.isWorkerAssigned() || !FoodJobs.isFoodBuilding(slot.getType())) continue;
            int workerLevel = FoodJobs.levelFor(slot.getWorkerXp());
            FoodJobs.Output out = FoodJobs.output(slot.getType(), workerLevel);
            if (out == null) continue;
            faction.setFood(faction.getFood() + out.count());
            if (visible) {
                LiveEffects.foodProduced(level, StructurePlacer.doorstepOf(level, faction, slot));
            }
            if ((material = FoodJobs.materialOutput(slot.getType(), workerLevel)) != null && (stored = Stores.credit(faction, id = String.valueOf(BuiltInRegistries.ITEM.getKey(material.item())), material.count())) > 0) {
                RecruitsVillages.LOGGER.info("Faction '{}': master {} tanned {}x {}", new Object[]{faction.getName(), slot.getType(), stored, material.item()});
            }
            int fed = FoodProduction.deal(level, faction, out, visible);
            slot.addWorkerXp((double)fed * FoodJobs.xpWeight(out.item()));
            FoodVisuals.harvest(level, faction, slot, workerLevel);
            RecruitsVillages.LOGGER.info("Faction '{}': {} (level {}) produced {}x {} and fed {} recruit(s) [{} xp]", new Object[]{faction.getName(), slot.getType(), workerLevel, out.count(), out.item(), fed, slot.getWorkerXp()});
            int newLevel = FoodJobs.levelFor(slot.getWorkerXp());
            if (newLevel == workerLevel) continue;
            RecruitsVillages.LOGGER.info("Faction '{}': {} worker reached level {} ({} xp)", new Object[]{faction.getName(), slot.getType(), newLevel, slot.getWorkerXp()});
        }
    }

    private static int deal(ServerLevel level, FactionData faction, FoodJobs.Output out, boolean visible) {
        List<AbstractRecruitEntity> army = FoodProduction.liveArmy(level, faction);
        if (army.isEmpty()) {
            faction.addPendingFood(String.valueOf(BuiltInRegistries.ITEM.getKey(out.item())), out.count());
            return Math.min(out.count(), faction.getRecruitCount());
        }
        int undelivered = FoodProduction.dealStack(level, army, out.item(), out.count(), visible);
        int delivered = out.count() - undelivered;
        if (delivered > 0) {
            faction.setFood(Math.max(0, faction.getFood() - delivered));
        }
        if (undelivered > 0) {
            String itemId = String.valueOf(BuiltInRegistries.ITEM.getKey(out.item()));
            faction.addPendingFood(itemId, undelivered);
        }
        return delivered;
    }

    private static int dealStack(ServerLevel level, List<AbstractRecruitEntity> army, Item item, int count, boolean visible) {
        int each = count / army.size();
        int remainder = count % army.size();
        int undelivered = 0;
        for (int i = 0; i < army.size(); ++i) {
            int share = each + (i < remainder ? 1 : 0);
            if (share <= 0) continue;
            AbstractRecruitEntity recruit = army.get(i);
            ItemStack food = new ItemStack((ItemLike)item, share);
            ItemStack leftover = recruit.getInventory().addItem(food.copy());
            undelivered += leftover.getCount();
            recruit.onInventoryChanged();
            if (!visible) continue;
            LiveEffects.foodDelivered(level, recruit.position(), food);
        }
        return undelivered;
    }

    public static void deliverPending(ServerLevel level, FactionData faction) {
        if (faction.getPendingFood().isEmpty()) {
            return;
        }
        List<AbstractRecruitEntity> army = FoodProduction.liveArmy(level, faction);
        if (army.isEmpty()) {
            return;
        }
        int handedOver = 0;
        Iterator<Map.Entry<String, Integer>> it = faction.getPendingFood().entrySet().iterator();
        while (it.hasNext()) {
            Item item;
            Map.Entry<String, Integer> entry = it.next();
            Identifier id = Identifier.tryParse((String)entry.getKey());
            Item item2 = item = id == null ? null : BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null);
            if (item == null || item == Items.AIR) {
                it.remove();
                continue;
            }
            int queued = Math.min(entry.getValue(), Math.max(0, faction.getFood() - handedOver));
            if (queued <= 0) {
                break;
            }
            int undelivered = FoodProduction.dealStack(level, army, item, queued, true);
            int delivered = queued - undelivered;
            handedOver += delivered;
            int remaining = entry.getValue() - delivered;
            if (remaining <= 0) {
                it.remove();
                continue;
            }
            entry.setValue(remaining);
        }
        if (handedOver > 0) {
            faction.setFood(faction.getFood() - handedOver);
            RecruitsVillages.LOGGER.info("Faction '{}': handed out {} stored food to the army on arrival", (Object)faction.getName(), (Object)handedOver);
        }
    }

    private static List<AbstractRecruitEntity> liveArmy(ServerLevel level, FactionData faction) {
        ArrayList<AbstractRecruitEntity> army = new ArrayList<AbstractRecruitEntity>();
        for (UUID entityId : MaterializationManager.spawnedEntities(faction.getId())) {
            AbstractRecruitEntity r;
            Entity entity = level.getEntity(entityId);
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
            army.add(r);
        }
        return army;
    }

    private FoodProduction() {
    }
}

