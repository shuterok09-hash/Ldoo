/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.CivilianMaterializer;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.sim.Jobs;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.EventHooks;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.TradeSet;
import com.diego.recruitsvillages.mixin.AbstractVillagerTradeInvoker;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class WorkerMaterializer {
    private static final int COMMIT_XP = 1;

    @Nullable
    public static ResourceKey<VillagerProfession> professionFor(String buildingType) {
        return switch (buildingType) {
            case "farm" -> VillagerProfession.FARMER;
            case "butcher" -> VillagerProfession.BUTCHER;
            case "armoursmith" -> VillagerProfession.ARMORER;
            case "weaponsmith" -> VillagerProfession.WEAPONSMITH;
            case "mine" -> VillagerProfession.MASON;
            default -> null;
        };
    }

    @Nullable
    public static Villager spawn(ServerLevel level, FactionData faction, StructureSlot slot) {
        ResourceKey<VillagerProfession> profession = WorkerMaterializer.professionFor(slot.getType());
        if (profession == null) {
            return null;
        }
        Vec3 pos = StructurePlacer.doorstepOf(level, faction, slot);
        Entity entity = CivilianMaterializer.civilianType().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (!(entity instanceof Villager)) {
            if (entity != null) {
                entity.discard();
            }
            RecruitsVillages.LOGGER.warn("Civilian entity type is not a villager; '{}' cannot be staffed", (Object)slot.getType());
            return null;
        }
        Villager worker = (Villager)entity;
        worker.setPos(pos.x, pos.y, pos.z);
        worker.setYRot(level.getRandom().nextFloat() * 360.0f);
        worker.setXRot(0.0f);
        EventHooks.finalizeMobSpawn(worker, level, level.getCurrentDifficultyAt(BlockPos.containing((Position)pos)), EntitySpawnReason.MOB_SUMMONED, null);
        worker.setPersistenceRequired();
        worker.setCanPickUpLoot(false);
        WorkerMaterializer.applyRank(level, worker, profession, slot);
        WorkerMaterializer.stockAllEarnedTiers(level, worker, profession, Jobs.levelOf(slot));
        MaterializationManager.tagWorker((Entity)worker, faction.getId(), slot.getId());
        level.addFreshEntity((Entity)worker);
        return worker;
    }

    @Nullable
    public static Villager employ(ServerLevel level, FactionData faction, StructureSlot slot, Villager worker) {
        ResourceKey<VillagerProfession> profession = WorkerMaterializer.professionFor(slot.getType());
        if (profession == null || !worker.isAlive()) {
            return null;
        }
        worker.setPersistenceRequired();
        worker.setCanPickUpLoot(false);
        WorkerMaterializer.applyRank(level, worker, profession, slot);
        WorkerMaterializer.stockAllEarnedTiers(level, worker, profession, Jobs.levelOf(slot));
        MaterializationManager.tagWorker((Entity)worker, faction.getId(), slot.getId());
        Vec3 post = StructurePlacer.doorstepOf(level, faction, slot);
        worker.setPos(post.x, post.y, post.z);
        return worker;
    }

    public static void applyRank(ServerLevel level, Villager worker, ResourceKey<VillagerProfession> profession, StructureSlot slot) {
        int villagerLevel = Jobs.levelOf(slot);
        VillagerData data = worker.getVillagerData();
        Holder<VillagerProfession> professionHolder = level.registryAccess()
                .lookupOrThrow(Registries.VILLAGER_PROFESSION)
                .getOrThrow(profession);
        if (!data.profession().is(profession) || data.level() != villagerLevel) {
            worker.setVillagerData(data.withProfession(professionHolder).withLevel(villagerLevel));
        }
        if (worker.getVillagerXp() != 1) {
            worker.setVillagerXp(1);
        }
    }

    public static int shownLevel(Villager worker) {
        return worker.getVillagerData().level();
    }

    private static void stockAllEarnedTiers(ServerLevel level, Villager worker,
                                               ResourceKey<VillagerProfession> profession, int villagerLevel) {
        Holder<VillagerProfession> professionHolder = level.registryAccess()
                .lookupOrThrow(Registries.VILLAGER_PROFESSION)
                .getOrThrow(profession);
        MerchantOffers offers = worker.getOffers();
        offers.clear();
        for (int tier = 1; tier <= villagerLevel; tier++) {
            ResourceKey<TradeSet> tradeSet = professionHolder.value().getTrades(tier);
            if (tradeSet != null) {
                ((AbstractVillagerTradeInvoker) worker)
                        .recruitsvillages$addOffersFromTradeSet(level, offers, tradeSet);
            }
        }
        // Keep the original mod behavior: villager trade offers do not grant profession XP.
        for (int i = 0; i < offers.size(); i++) {
            offers.set(i, WorkerMaterializer.noProgress(offers.get(i)));
        }
    }

    private static MerchantOffer noProgress(MerchantOffer offer) {
        if (offer.getXp() == 0) {
            return offer;
        }
        MerchantOffer result = new MerchantOffer(
                offer.getItemCostA(),
                offer.getItemCostB(),
                offer.getResult().copy(),
                offer.getUses(),
                offer.getMaxUses(),
                0,
                offer.getPriceMultiplier(),
                offer.getDemand()
        );
        result.setSpecialPriceDiff(offer.getSpecialPriceDiff());
        return result;
    }

    private WorkerMaterializer() {
    }
}

