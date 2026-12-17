/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.sim.FoodJobs;

public final class Jobs {
    public static final String ARMOURSMITH = "armoursmith";
    public static final String WEAPONSMITH = "weaponsmith";
    public static final String MINE = "mine";

    public static boolean isJobBuilding(String type) {
        return FoodJobs.isFoodBuilding(type) || ARMOURSMITH.equals(type) || WEAPONSMITH.equals(type) || MINE.equals(type);
    }

    public static boolean isSmith(String type) {
        return ARMOURSMITH.equals(type) || WEAPONSMITH.equals(type);
    }

    public static int levelOf(StructureSlot slot) {
        String type = slot.getType();
        if (Jobs.isSmith(type)) {
            return Jobs.armourerLevel(slot.getWorkerXp());
        }
        if (MINE.equals(type)) {
            return Jobs.minerLevel(slot.getWorkerXp());
        }
        return FoodJobs.levelFor(slot.getWorkerXp());
    }

    public static int xpForNextLevel(StructureSlot slot, int level) {
        String type = slot.getType();
        if (Jobs.isSmith(type)) {
            return Jobs.armourerNext(level);
        }
        if (MINE.equals(type)) {
            return Jobs.minerNext(level);
        }
        return FoodJobs.xpForNextLevel(level);
    }

    private static int minerLevel(int xp) {
        if (xp >= (Integer)RecruitsVillagesConfig.MINE_XP_MASTER.get()) {
            return 5;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.MINE_XP_EXPERT.get()) {
            return 4;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.MINE_XP_JOURNEYMAN.get()) {
            return 3;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.MINE_XP_APPRENTICE.get()) {
            return 2;
        }
        return 1;
    }

    private static int minerNext(int level) {
        return switch (level) {
            case 1 -> (Integer)RecruitsVillagesConfig.MINE_XP_APPRENTICE.get();
            case 2 -> (Integer)RecruitsVillagesConfig.MINE_XP_JOURNEYMAN.get();
            case 3 -> (Integer)RecruitsVillagesConfig.MINE_XP_EXPERT.get();
            case 4 -> (Integer)RecruitsVillagesConfig.MINE_XP_MASTER.get();
            default -> -1;
        };
    }

    private static int armourerLevel(int xp) {
        if (xp >= (Integer)RecruitsVillagesConfig.ARMOUR_XP_MASTER.get()) {
            return 5;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.ARMOUR_XP_EXPERT.get()) {
            return 4;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.ARMOUR_XP_JOURNEYMAN.get()) {
            return 3;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.ARMOUR_XP_APPRENTICE.get()) {
            return 2;
        }
        return 1;
    }

    private static int armourerNext(int level) {
        return switch (level) {
            case 1 -> (Integer)RecruitsVillagesConfig.ARMOUR_XP_APPRENTICE.get();
            case 2 -> (Integer)RecruitsVillagesConfig.ARMOUR_XP_JOURNEYMAN.get();
            case 3 -> (Integer)RecruitsVillagesConfig.ARMOUR_XP_EXPERT.get();
            case 4 -> (Integer)RecruitsVillagesConfig.ARMOUR_XP_MASTER.get();
            default -> -1;
        };
    }

    private Jobs() {
    }
}

