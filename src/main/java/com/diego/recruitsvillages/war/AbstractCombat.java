/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.war;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AbstractCombat {
    public static int committedCount(FactionData f) {
        return (int)Math.ceil((double)f.getRecruitCount() * (Double)RecruitsVillagesConfig.COMMITTED_FRACTION.get());
    }

    public static double effectivePower(FactionData f) {
        Map<String, Double> overrides = AbstractCombat.parseOverrides();
        double base = (Double)RecruitsVillagesConfig.BASE_POWER_DEFAULT.get();
        double levelCoeff = (Double)RecruitsVillagesConfig.LEVEL_COEFF.get();
        double gearPerTier = (Double)RecruitsVillagesConfig.GEAR_MULT_PER_TIER.get();
        int committed = AbstractCombat.committedCount(f);
        double power = 0.0;
        int i = 0;
        for (RecruitUnit u : f.getRoster()) {
            if (i++ >= committed) break;
            double basePower = overrides.getOrDefault(u.getType(), base);
            double gear = (double)(u.getArmourTier() + u.getWeaponTier()) / 2.0;
            power += basePower * (1.0 + (double)u.getLevel() * levelCoeff) * (1.0 + gear * gearPerTier);
        }
        return power;
    }

    private static Map<String, Double> parseOverrides() {
        HashMap<String, Double> map = new HashMap<String, Double>();
        for (String entry : (List<String>)RecruitsVillagesConfig.BASE_POWER_OVERRIDES.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0) continue;
            try {
                map.put(entry.substring(0, eq).trim(), Double.parseDouble(entry.substring(eq + 1).trim()));
            }
            catch (NumberFormatException numberFormatException) {}
        }
        return map;
    }

    private AbstractCombat() {
    }
}

