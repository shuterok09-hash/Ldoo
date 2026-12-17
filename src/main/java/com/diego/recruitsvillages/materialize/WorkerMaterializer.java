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
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.VillagerTrades;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

public final class WorkerMaterializer {
    private static final int COMMIT_XP = 1;

    @Nullable
    public static VillagerProfession professionFor(String buildingType) {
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
        VillagerProfession profession = WorkerMaterializer.professionFor(slot.getType());
        if (profession == null) {
            return null;
        }
        Vec3 pos = StructurePlacer.doorstepOf(level, faction, slot);
        Entity entity = CivilianMaterializer.civilianType().create((Level)level);
        if (!(entity instanceof Villager)) {
            if (entity != null) {
                entity.discard();
            }
            RecruitsVillages.LOGGER.warn("Civilian entity type is not a villager; '{}' cannot be staffed", (Object)slot.getType());
            return null;
        }
        Villager worker = (Villager)entity;
        worker.moveTo(pos.x, pos.y, pos.z, level.getRandom().nextFloat() * 360.0f, 0.0f);
        worker.finalizeSpawn((ServerLevelAccessor)level, level.getCurrentDifficultyAt(BlockPos.containing((Position)pos)), MobSpawnType.MOB_SUMMONED, null, null);
        worker.setPersistenceRequired();
        worker.setCanPickUpLoot(false);
        WorkerMaterializer.applyRank(worker, profession, slot);
        WorkerMaterializer.stockAllEarnedTiers(worker, profession, Jobs.levelOf(slot));
        MaterializationManager.tagWorker((Entity)worker, faction.getId(), slot.getId());
        level.addFreshEntity((Entity)worker);
        return worker;
    }

    @Nullable
    public static Villager employ(ServerLevel level, FactionData faction, StructureSlot slot, Villager worker) {
        VillagerProfession profession = WorkerMaterializer.professionFor(slot.getType());
        if (profession == null || !worker.isAlive()) {
            return null;
        }
        worker.setPersistenceRequired();
        worker.setCanPickUpLoot(false);
        WorkerMaterializer.applyRank(worker, profession, slot);
        WorkerMaterializer.stockAllEarnedTiers(worker, profession, Jobs.levelOf(slot));
        MaterializationManager.tagWorker((Entity)worker, faction.getId(), slot.getId());
        Vec3 post = StructurePlacer.doorstepOf(level, faction, slot);
        worker.moveTo(post.x, post.y, post.z, worker.getYRot(), worker.getXRot());
        return worker;
    }

    public static void applyRank(Villager worker, VillagerProfession profession, StructureSlot slot) {
        int level = Jobs.levelOf(slot);
        VillagerData data = worker.getVillagerData();
        if (data.getProfession() != profession || data.getLevel() != level) {
            worker.setVillagerData(data.setProfession(profession).setLevel(level));
        }
        if (worker.getVillagerXp() != 1) {
            worker.setVillagerXp(1);
        }
    }

    public static int shownLevel(Villager worker) {
        return worker.getVillagerData().getLevel();
    }

    private static void stockAllEarnedTiers(Villager worker, VillagerProfession profession, int level) {
        Int2ObjectMap byTier = (Int2ObjectMap)VillagerTrades.TRADES.get(profession);
        if (byTier == null || byTier.isEmpty()) {
            return;
        }
        MerchantOffers offers = worker.getOffers();
        offers.clear();
        RandomSource random = worker.getRandom();
        for (int tier = 1; tier <= level; ++tier) {
            VillagerTrades.ItemListing[] listings = (VillagerTrades.ItemListing[])byTier.get(tier);
            if (listings == null) continue;
            WorkerMaterializer.addTierOffers(offers, listings, random, worker);
        }
    }

    private static void addTierOffers(MerchantOffers offers, VillagerTrades.ItemListing[] listings, RandomSource random, Villager worker) {
        ArrayList<VillagerTrades.ItemListing> pool = new ArrayList<VillagerTrades.ItemListing>(List.of(listings));
        int added = 0;
        while (added < 2 && !pool.isEmpty()) {
            MerchantOffer offer = ((VillagerTrades.ItemListing)pool.remove(random.nextInt(pool.size()))).getOffer((Entity)worker, random);
            if (offer == null) continue;
            offers.add(WorkerMaterializer.noProgress(offer));
            ++added;
        }
    }

    private static MerchantOffer noProgress(MerchantOffer offer) {
        if (offer.getXp() == 0) {
            return offer;
        }
        CompoundTag tag = offer.createTag();
        tag.putInt("xp", 0);
        return new MerchantOffer(tag);
    }

    private WorkerMaterializer() {
    }
}

