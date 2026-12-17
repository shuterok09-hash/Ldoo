/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.Population;
import com.diego.recruitsvillages.sim.Stores;
import net.minecraft.server.level.ServerLevel;

public final class Taxes {
    public static int[] countByTier(FactionData f) {
        int[] counts = new int[6];
        counts[0] = Population.jobless(f);
        for (StructureSlot slot : f.getStructures()) {
            int level;
            if (!slot.isBuilt() || !slot.isWorkerAssigned() || !Jobs.isJobBuilding(slot.getType()) || (level = Jobs.levelOf(slot)) < 1 || level > 5) continue;
            int n = level;
            counts[n] = counts[n] + 1;
        }
        return counts;
    }

    public static int rate(int tier) {
        return switch (tier) {
            case 1 -> (Integer)RecruitsVillagesConfig.TAX_TIER1.get();
            case 2 -> (Integer)RecruitsVillagesConfig.TAX_TIER2.get();
            case 3 -> (Integer)RecruitsVillagesConfig.TAX_TIER3.get();
            case 4 -> (Integer)RecruitsVillagesConfig.TAX_TIER4.get();
            case 5 -> (Integer)RecruitsVillagesConfig.TAX_TIER5.get();
            default -> (Integer)RecruitsVillagesConfig.TAX_UNEMPLOYED.get();
        };
    }

    public static int dueNextCollection(FactionData f) {
        int[] counts = Taxes.countByTier(f);
        int total = 0;
        for (int tier = 0; tier <= 5; ++tier) {
            total += counts[tier] * Taxes.rate(tier);
        }
        return total;
    }

    public static void step(ServerLevel level, FactionData f) {
        if (Stores.treasuryFull(f)) {
            return;
        }
        int progress = f.getTaxStepProgress() + 1;
        if (progress < (Integer)RecruitsVillagesConfig.TAX_INTERVAL_STEPS.get()) {
            f.setTaxStepProgress(progress);
            return;
        }
        f.setTaxStepProgress(0);
        Taxes.collect(level, f);
    }

    private static void collect(ServerLevel level, FactionData f) {
        int due = Stores.credit(f, Taxes.dueNextCollection(f));
        if (due <= 0) {
            return;
        }
        if (MaterializationManager.isMaterialized(f.getId())) {
            LiveEffects.taxCollected(level, f.getCenterPos());
        }
        RecruitsVillages.LOGGER.info("Faction '{}' collected {} emeralds in tax (treasury {})", new Object[]{f.getName(), due, f.getEmeralds()});
    }

    private Taxes() {
    }
}

