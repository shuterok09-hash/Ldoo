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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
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
            case "farm" -> VillagerProfession.f_35590_;
            case "butcher" -> VillagerProfession.f_35587_;
            case "armoursmith" -> VillagerProfession.f_35586_;
            case "weaponsmith" -> VillagerProfession.f_35599_;
            case "mine" -> VillagerProfession.f_35595_;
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
        Entity entity = CivilianMaterializer.civilianType().m_20615_((Level)level);
        if (!(entity instanceof Villager)) {
            if (entity != null) {
                entity.m_146870_();
            }
            RecruitsVillages.LOGGER.warn("Civilian entity type is not a villager; '{}' cannot be staffed", (Object)slot.getType());
            return null;
        }
        Villager worker = (Villager)entity;
        worker.m_7678_(pos.f_82479_, pos.f_82480_, pos.f_82481_, level.m_213780_().m_188501_() * 360.0f, 0.0f);
        worker.m_6518_((ServerLevelAccessor)level, level.m_6436_(BlockPos.m_274446_((Position)pos)), MobSpawnType.MOB_SUMMONED, null, null);
        worker.m_21530_();
        worker.m_21553_(false);
        WorkerMaterializer.applyRank(worker, profession, slot);
        WorkerMaterializer.stockAllEarnedTiers(worker, profession, Jobs.levelOf(slot));
        MaterializationManager.tagWorker((Entity)worker, faction.getId(), slot.getId());
        level.m_7967_((Entity)worker);
        return worker;
    }

    @Nullable
    public static Villager employ(ServerLevel level, FactionData faction, StructureSlot slot, Villager worker) {
        VillagerProfession profession = WorkerMaterializer.professionFor(slot.getType());
        if (profession == null || !worker.m_6084_()) {
            return null;
        }
        worker.m_21530_();
        worker.m_21553_(false);
        WorkerMaterializer.applyRank(worker, profession, slot);
        WorkerMaterializer.stockAllEarnedTiers(worker, profession, Jobs.levelOf(slot));
        MaterializationManager.tagWorker((Entity)worker, faction.getId(), slot.getId());
        Vec3 post = StructurePlacer.doorstepOf(level, faction, slot);
        worker.m_7678_(post.f_82479_, post.f_82480_, post.f_82481_, worker.m_146908_(), worker.m_146909_());
        return worker;
    }

    public static void applyRank(Villager worker, VillagerProfession profession, StructureSlot slot) {
        int level = Jobs.levelOf(slot);
        VillagerData data = worker.m_7141_();
        if (data.m_35571_() != profession || data.m_35576_() != level) {
            worker.m_34375_(data.m_35565_(profession).m_35561_(level));
        }
        if (worker.m_7809_() != 1) {
            worker.m_35546_(1);
        }
    }

    public static int shownLevel(Villager worker) {
        return worker.m_7141_().m_35576_();
    }

    private static void stockAllEarnedTiers(Villager worker, VillagerProfession profession, int level) {
        Int2ObjectMap byTier = (Int2ObjectMap)VillagerTrades.f_35627_.get(profession);
        if (byTier == null || byTier.isEmpty()) {
            return;
        }
        MerchantOffers offers = worker.m_6616_();
        offers.clear();
        RandomSource random = worker.m_217043_();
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
            MerchantOffer offer = ((VillagerTrades.ItemListing)pool.remove(random.m_188503_(pool.size()))).m_213663_((Entity)worker, random);
            if (offer == null) continue;
            offers.add((Object)WorkerMaterializer.noProgress(offer));
            ++added;
        }
    }

    private static MerchantOffer noProgress(MerchantOffer offer) {
        if (offer.m_45379_() == 0) {
            return offer;
        }
        CompoundTag tag = offer.m_45384_();
        tag.m_128405_("xp", 0);
        return new MerchantOffer(tag);
    }

    private WorkerMaterializer() {
    }
}

