/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;

public final class Leveling {
    private static final double CURVE_OFFSET = 5.5;

    public static int xpForNextLevel(int level) {
        return (int)Math.round((double)((Integer)RecruitsVillagesConfig.XP_BASE.get()).intValue() * ((double)level + 5.5));
    }

    public static int totalXpToReach(int level) {
        int total = 0;
        for (int l = 0; l < level; ++l) {
            total += Leveling.xpForNextLevel(l);
        }
        return total;
    }

    public static int award(RecruitUnit unit, int xp) {
        if (xp <= 0) {
            return 0;
        }
        int max = (Integer)RecruitsVillagesConfig.MAX_RECRUIT_LEVEL.get();
        if (unit.getLevel() >= max) {
            unit.setXp(0);
            return 0;
        }
        unit.addXp(xp);
        int gained = 0;
        while (unit.getLevel() < max) {
            int need = Leveling.xpForNextLevel(unit.getLevel());
            if (unit.getXp() < need) break;
            unit.setXp(unit.getXp() - need);
            unit.setLevel(unit.getLevel() + 1);
            ++gained;
        }
        if (unit.getLevel() >= max) {
            unit.setXp(0);
        }
        return gained;
    }

    public static void awardAll(FactionData faction, int xp) {
        if (xp <= 0) {
            return;
        }
        for (RecruitUnit u : faction.getRoster()) {
            Leveling.award(u, xp);
        }
    }

    private Leveling() {
    }
}

