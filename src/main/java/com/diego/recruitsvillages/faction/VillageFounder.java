/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.faction;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.RecruitGear;
import com.diego.recruitsvillages.sim.Population;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class VillageFounder {
    private static final int[] ROMAN_VALUES = new int[]{1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] ROMAN_SYMBOLS = new String[]{"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    public static FactionData found(ServerLevel level, String name, BlockPos site) {
        return VillageFounder.found(level, name, site, false);
    }

    public static FactionData found(ServerLevel level, String name, BlockPos site, boolean terrainFit) {
        int beds;
        FactionData faction = FactionData.create(VillageFounder.uniqueName(level, name));
        faction.setCenterPos(site);
        faction.setTerrainFit(terrainFit);
        faction.setEmeralds((Integer)RecruitsVillagesConfig.FOUNDING_EMERALDS.get());
        faction.setFood(40);
        RecruitUnit leader = RecruitUnit.create("recruits:recruit", 1, 0, 1);
        faction.getRoster().add(leader);
        faction.setLeaderRef(leader.getId());
        RecruitGear.commissionLeader(leader);
        int rankAndFile = (Integer)RecruitsVillagesConfig.STARTING_RECRUITS.get() - 1;
        for (int i = 0; i < rankAndFile; ++i) {
            faction.getRoster().add(RecruitUnit.create("recruits:recruit", 1, 0, 1));
        }
        faction.setCivilianCount((Integer)RecruitsVillagesConfig.STARTING_CIVILIANS.get());
        faction.getStructures().add(VillageFounder.built("town_hall"));
        int houses = (Integer)RecruitsVillagesConfig.STARTING_HOUSES.get();
        for (int i = 0; i < houses; ++i) {
            faction.getStructures().add(VillageFounder.built("house"));
        }
        int startingPop = Population.total(faction);
        if (startingPop > (beds = Population.capacity(faction))) {
            RecruitsVillages.LOGGER.warn("Village '{}' founded over capacity ({} people, {} beds): check the founding config \u2014 startingCivilians + startingRecruits must fit startingHouses * bedsPerHouse.", new Object[]{name, startingPop, beds});
        }
        LivingVillagesSavedData.get(level).putFaction(faction);
        RecruitsFactionBridge.ensureFaction(level, faction);
        return faction;
    }

    private static String uniqueName(ServerLevel level, String base) {
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        if (!VillageFounder.nameExists(data, base)) {
            return base;
        }
        for (int i = 2; i < 4000; ++i) {
            String candidate = base + " " + VillageFounder.toRoman(i);
            if (VillageFounder.nameExists(data, candidate)) continue;
            return candidate;
        }
        return base + " " + UUID.randomUUID().toString().substring(0, 4);
    }

    private static boolean nameExists(LivingVillagesSavedData data, String name) {
        for (FactionData f : data.getFactions()) {
            if (!f.getName().equalsIgnoreCase(name)) continue;
            return true;
        }
        return false;
    }

    private static String toRoman(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ROMAN_VALUES.length && n > 0; ++i) {
            while (n >= ROMAN_VALUES[i]) {
                sb.append(ROMAN_SYMBOLS[i]);
                n -= ROMAN_VALUES[i];
            }
        }
        return sb.toString();
    }

    private static StructureSlot built(String type) {
        StructureSlot slot = StructureSlot.unbuilt(type);
        slot.setBuilt(true);
        slot.setConstructionPaid(true);
        return slot;
    }

    private VillageFounder() {
    }
}

