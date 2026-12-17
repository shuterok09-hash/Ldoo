/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;

public final class Stores {
    private static final int ARMOUR_PARTS = 8;
    private static final int CYCLE = 9;

    public static int maxTreasury() {
        return (Integer)RecruitsVillagesConfig.MAX_TREASURY.get();
    }

    public static int maxMaterial() {
        return (Integer)RecruitsVillagesConfig.MAX_MATERIALS.get();
    }

    public static boolean treasuryFull(FactionData f) {
        return f.getEmeralds() >= Stores.maxTreasury();
    }

    public static boolean materialFull(FactionData f, String material) {
        return f.getMaterial(material) >= Stores.maxMaterial(material);
    }

    public static int maxMaterial(String material) {
        return Stores.maxMaterial() * Math.max(1, EpicKnightsCompat.storeMultiplier(material));
    }

    public static int credit(FactionData f, int emeralds) {
        if (emeralds <= 0) {
            return 0;
        }
        int room = Math.max(0, Stores.maxTreasury() - f.getEmeralds());
        int taken = Math.min(room, emeralds);
        if (taken > 0) {
            f.setEmeralds(f.getEmeralds() + taken);
        }
        return taken;
    }

    public static int credit(FactionData f, String material, int count) {
        if (count <= 0) {
            return 0;
        }
        int room = Math.max(0, Stores.maxMaterial(material) - f.getMaterial(material));
        int stored = Math.min(room, count);
        if (stored <= 0) {
            return 0;
        }
        if ("minecraft:leather".equals(material)) {
            f.setArmourStock(material, f.getArmourStock(material) + stored);
            return stored;
        }
        int cycle = f.getSplitCycle(material);
        int toArmour = 0;
        int toWeapon = 0;
        for (int i = 0; i < stored; ++i) {
            if (cycle < 8) {
                ++toArmour;
            } else {
                ++toWeapon;
            }
            cycle = (cycle + 1) % 9;
        }
        if (toArmour > 0) {
            f.setArmourStock(material, f.getArmourStock(material) + toArmour);
        }
        if (toWeapon > 0) {
            f.setWeaponStock(material, f.getWeaponStock(material) + toWeapon);
        }
        f.setSplitCycle(material, cycle);
        return stored;
    }

    public static double workSpeed(FactionData f) {
        return Stores.treasuryFull(f) ? (Double)RecruitsVillagesConfig.TAX_FREE_WORK_BONUS.get() : 1.0;
    }

    public static int scaledInterval(FactionData f, int steps) {
        double speed = Stores.workSpeed(f);
        return speed <= 1.0 ? steps : Math.max(1, (int)Math.round((double)steps / speed));
    }

    private Stores() {
    }
}

