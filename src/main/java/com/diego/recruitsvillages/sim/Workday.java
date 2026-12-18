/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.war.WarManager;
import net.minecraft.server.level.ServerLevel;

public final class Workday {
    public static boolean isWorking(ServerLevel level, FactionData faction) {
        return Workday.isWorking(level, faction, false);
    }

    public static boolean isWorking(ServerLevel level, FactionData faction, boolean fastForward) {
        if (Workday.underThreat(level, faction)) {
            return false;
        }
        return fastForward ? Workday.isDaylightStep(faction) : Math.floorMod(level.getOverworldClockTime(), 24000L) < 13000L;
    }

    private static boolean isDaylightStep(FactionData faction) {
        int share = (int)Math.round((Double)RecruitsVillagesConfig.DEFERRED_DUTY_CYCLE.get() * 100.0);
        if (share >= 100) {
            return true;
        }
        if (share <= 0) {
            return false;
        }
        return faction.getSimStep() % 100 < share;
    }

    public static boolean underThreat(ServerLevel level, FactionData faction) {
        return WarManager.isBesieged(faction.getId()) || level.isRaided(faction.getCenterPos());
    }

    private Workday() {
    }
}

