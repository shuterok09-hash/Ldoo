/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.sim.Jobs;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public final class Population {
    public static int houses(FactionData f) {
        int n = 0;
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.getType().equals("house")) continue;
            ++n;
        }
        return n;
    }

    public static int capacity(FactionData f) {
        int beds = 0;
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.getType().equals("house")) continue;
            beds += Population.bedsIn(s);
        }
        return beds;
    }

    public static int bedsIn(StructureSlot house) {
        return house.getTier() > 0 ? (Integer)RecruitsVillagesConfig.BEDS_PER_UPGRADED_HOUSE.get() : (Integer)RecruitsVillagesConfig.BEDS_PER_HOUSE.get();
    }

    public static int placedHouses(FactionData f) {
        int n = 0;
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.isPlaced() || !s.getType().equals("house")) continue;
            ++n;
        }
        return n;
    }

    public static int placedBeds(FactionData f) {
        int beds = 0;
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.isPlaced() || !s.getType().equals("house")) continue;
            beds += Population.bedsIn(s);
        }
        return beds;
    }

    public static int recruitsLive(FactionData f) {
        int cj;
        int avail = Math.max(0, Population.placedBeds(f) - Population.workers(f));
        int r = f.getRecruitCount();
        if (r + (cj = Population.jobless(f)) <= avail) {
            return r;
        }
        if (r == 0) {
            return 0;
        }
        int live = Math.round((float)avail * (float)r / (float)(r + cj));
        return Math.max(1, Math.min(r, live));
    }

    public static int joblessLive(FactionData f) {
        int avail = Math.max(0, Population.placedBeds(f) - Population.workers(f));
        int cj = Population.jobless(f);
        if (f.getRecruitCount() + cj <= avail) {
            return cj;
        }
        return Math.max(0, Math.min(cj, avail - Population.recruitsLive(f)));
    }

    public static int total(FactionData f) {
        return f.getCivilianCount() + f.getRecruitCount();
    }

    public static int workers(FactionData f) {
        int n = 0;
        for (StructureSlot s : f.getStructures()) {
            if (!s.isBuilt() || !s.isWorkerAssigned() || !Jobs.isJobBuilding(s.getType())) continue;
            ++n;
        }
        return n;
    }

    public static int jobless(FactionData f) {
        return Math.max(0, f.getCivilianCount() - Population.workers(f));
    }

    public static boolean isFull(FactionData f) {
        return Population.total(f) >= Population.capacity(f);
    }

    public static int civilianCap(FactionData f) {
        return (int)Math.round((double)Population.capacity(f) * (Double)RecruitsVillagesConfig.CIVILIAN_SHARE.get());
    }

    public static int recruitCap(FactionData f) {
        return Population.capacity(f) - Population.civilianCap(f);
    }

    public static void trimToCapacity(FactionData f) {
        int cap = Population.capacity(f);
        while (Population.total(f) > cap && Population.jobless(f) > 0) {
            f.addCivilians(-1);
        }
        if (Population.total(f) <= cap) {
            return;
        }
        List<RecruitUnit> roster = f.getRoster();
        roster.sort(Comparator.comparingInt(RecruitUnit::getLevel));
        Iterator<RecruitUnit> it = roster.iterator();
        while (Population.total(f) > cap && roster.size() > 1 && it.hasNext()) {
            RecruitUnit u = it.next();
            if (u.getId().equals(f.getLeaderRef())) continue;
            it.remove();
        }
    }

    private Population() {
    }
}

