/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.compat;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.CorpseCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.talhanation.recruits.entities.AbstractInventoryEntity;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class CorpseScavenging {
    private static int counter;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!CorpseCompat.isAvailable() || !((Boolean)RecruitsVillagesConfig.CORPSE_LOOT_ENABLED.get()).booleanValue()) {
            return;
        }
        if (++counter < (Integer)RecruitsVillagesConfig.CORPSE_LOOT_INTERVAL_TICKS.get()) {
            return;
        }
        counter = 0;
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        double scan = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get();
        double range = (Double)RecruitsVillagesConfig.CORPSE_LOOT_RANGE.get();
        for (UUID factionId : MaterializationManager.activeFactionIds()) {
            FactionData faction;
            ServerLevel level = MaterializationManager.levelOf(factionId);
            if (level == null || (faction = LivingVillagesSavedData.get(level).getFaction(factionId)) == null) continue;
            try {
                CorpseScavenging.scavengeFor(level, faction, scan, range);
            }
            catch (Exception e) {
                RecruitsVillages.LOGGER.error("Corpse scavenging failed for faction '{}'", (Object)faction.getName(), (Object)e);
            }
        }
    }

    private static void scavengeFor(ServerLevel level, FactionData faction, double scan, double range) {
        ArrayList<AbstractRecruitEntity> recruits = new ArrayList<AbstractRecruitEntity>();
        for (UUID id : MaterializationManager.spawnedEntities(faction.getId())) {
            AbstractRecruitEntity r;
            Entity entity = level.getEntity(id);
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
            recruits.add(r);
        }
        if (recruits.isEmpty()) {
            return;
        }
        BlockPos c = faction.getCenterPos();
        List<Entity> corpses = CorpseCompat.corpsesIn(level, new AABB(c).inflate(scan));
        if (corpses.isEmpty()) {
            return;
        }
        double rangeSqr = range * range;
        block1: for (Entity corpse : corpses) {
            for (AbstractRecruitEntity recruit : recruits) {
                if (!(recruit.distanceToSqr(corpse) <= rangeSqr)) continue;
                CorpseScavenging.loot(recruit, corpse);
                continue block1;
            }
        }
    }

    private static void loot(AbstractRecruitEntity recruit, Entity corpse) {
        List<List<ItemStack>> lists = CorpseCompat.lootLists(corpse);
        if (lists == null) {
            return;
        }
        boolean hungry = recruit.needsToEat();
        for (List<ItemStack> list : lists) {
            for (int i = 0; i < list.size(); ++i) {
                ItemStack stack = list.get(i);
                if (stack == null || stack.isEmpty()) continue;
                if (recruit.canEatItemStack(stack)) {
                    if (!hungry) continue;
                    CorpseScavenging.takeFood(recruit, stack);
                    continue;
                }
                if (!CorpseScavenging.isGear(stack)) continue;
                CorpseScavenging.takeGear(recruit, stack);
            }
        }
    }

    private static void takeFood(AbstractRecruitEntity recruit, ItemStack corpseStack) {
        ItemStack leftover = recruit.getInventory().addItem(corpseStack.copy());
        int taken = corpseStack.getCount() - leftover.getCount();
        if (taken > 0) {
            corpseStack.shrink(taken);
            recruit.onInventoryChanged();
        }
    }

    private static void takeGear(AbstractRecruitEntity recruit, ItemStack corpseStack) {
        EquipmentSlot slot = AbstractInventoryEntity.getEquipmentSlotForItem((ItemStack)corpseStack);
        if (slot == EquipmentSlot.MAINHAND && CorpseScavenging.isRanged(recruit.getMainHandItem())) {
            return;
        }
        ItemStack one = corpseStack.copy();
        one.setCount(1);
        if (!recruit.canEquipItem(one)) {
            return;
        }
        recruit.equipItem(one);
        recruit.setDropChance(slot, 0.0f);
        corpseStack.shrink(1);
    }

    private static boolean isGear(ItemStack stack) {
        return stack.has(DataComponents.EQUIPPABLE)
                || stack.is(ItemTags.SWORDS)
                || stack.getItem() instanceof AxeItem
                || stack.getItem() instanceof ShieldItem;
    }

    private static boolean isRanged(ItemStack stack) {
        return stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem;
    }

    private CorpseScavenging() {
    }
}

